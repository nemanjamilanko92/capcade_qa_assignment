package com.capcade.qa.fe.utils;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import org.openqa.selenium.HasCapabilities;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebDriverException;
import org.openqa.selenium.bidi.Event;
import org.openqa.selenium.bidi.protocol.module.Network;
import org.openqa.selenium.bidi.protocol.network.AddInterceptParameters;
import org.openqa.selenium.bidi.protocol.network.BeforeRequestSentParameters;
import org.openqa.selenium.bidi.protocol.network.ContinueRequestParameters;
import org.openqa.selenium.bidi.protocol.network.FetchErrorParameters;
import org.openqa.selenium.bidi.protocol.network.InterceptPhase;
import org.openqa.selenium.bidi.protocol.network.RemoveInterceptParameters;
import org.openqa.selenium.bidi.protocol.network.RequestData;
import org.openqa.selenium.bidi.protocol.network.ResponseCompletedParameters;
import org.openqa.selenium.bidi.protocol.network.UrlPatternString;

public final class NetworkUtils {
    private NetworkUtils() {}

    public record Request(String id, String method, String url, long redirectCount) {
        private boolean matches(RequestData data, long redirects) {
            return id.equals(data.getRequest()) && redirectCount == redirects;
        }
    }

    public record Response(Request request, long status) {}

    public static Request waitForRequest(
            WebDriver driver, String method, String url, Duration timeout, Runnable action) {
        Network network = network(driver);
        Exchange exchange = new Exchange(method, url, timeout);
        try (var listener = subscribe(network, Network.BEFORE_REQUEST_SENT, exchange::sent)) {
            exchange.trigger(action);
            return await(exchange.request, timeout, "request", method, url);
        }
    }

    public static Response waitForResponse(
            WebDriver driver, String method, String url, Duration timeout, Runnable action) {
        Network network = network(driver);
        Exchange exchange = new Exchange(method, url, timeout);
        try (var completed = subscribe(network, Network.RESPONSE_COMPLETED, exchange::completed);
                var failed = subscribe(network, Network.FETCH_ERROR, exchange::failed);
                var listener = subscribe(network, Network.BEFORE_REQUEST_SENT, exchange::sent)) {
            exchange.trigger(action);
            return await(exchange.response, timeout, "response", method, url);
        }
    }

    // Modify only the first matching request. All other methods on the URL must resume too.
    public static Request interceptRequest(
            WebDriver driver,
            String method,
            String url,
            Duration timeout,
            Runnable action,
            Consumer<ContinueRequestParameters> modify) {
        Network network = network(driver);
        Exchange exchange = new Exchange(method, url, timeout);
        AtomicBoolean claimed = new AtomicBoolean();
        AtomicReference<String> interceptId = new AtomicReference<>();
        AddInterceptParameters params =
                new AddInterceptParameters(List.of(InterceptPhase.BEFOREREQUESTSENT))
                        .setUrlPatterns(List.of(new UrlPatternString("string", url)));
        Consumer<BeforeRequestSentParameters> handler =
                event -> {
                    String active = interceptId.get();
                    if (!event.getIsBlocked()
                            || active == null
                            || !event.getIntercepts().orElse(List.of()).contains(active)) {
                        return;
                    }
                    RequestData data = event.getRequest();
                    String id = data.getRequest();
                    ContinueRequestParameters next = new ContinueRequestParameters(id);
                    boolean selected = exchange.matches(data) && claimed.compareAndSet(false, true);
                    try {
                        if (selected) {
                            modify.accept(next);
                        }
                        network.continueRequest(next);
                        if (selected) {
                            exchange.sent(event);
                        }
                    } catch (RuntimeException | AssertionError failure) {
                        try {
                            network.continueRequest(new ContinueRequestParameters(id));
                        } catch (RuntimeException resumeFailure) {
                            failure.addSuppressed(resumeFailure);
                        }
                        exchange.request.completeExceptionally(failure);
                    }
                };
        try (var listener = subscribe(network, Network.BEFORE_REQUEST_SENT, handler);
                var intercept = intercept(network, params, interceptId)) {
            exchange.trigger(action);
            return await(exchange.request, timeout, "intercept", method, url);
        }
    }

    private static Subscription intercept(
            Network network, AddInterceptParameters params, AtomicReference<String> interceptId) {
        String id = network.addIntercept(params).getIntercept();
        interceptId.set(id);
        return () -> network.removeIntercept(new RemoveInterceptParameters(id));
    }

    private static Network network(WebDriver driver) {
        if (!(driver instanceof HasCapabilities capabilities)
                || !(capabilities.getCapabilities().getCapability("webSocketUrl")
                        instanceof String)) {
            throw new IllegalStateException(
                    "Network waits require WebDriver BiDi. Run with -Dbidi=true");
        }
        return new Network(driver);
    }

    // One exchange per action. Callbacks run on Selenium threads, not the test thread.
    private static final class Exchange {
        private final String method;
        private final String url;
        private final CompletableFuture<Request> request = new CompletableFuture<>();
        private final CompletableFuture<Response> response = new CompletableFuture<>();
        private volatile boolean armed;

        Exchange(String method, String url, Duration timeout) {
            if (method.isBlank() || url.isBlank() || timeout.isNegative() || timeout.isZero()) {
                throw new IllegalArgumentException("Provide a method, URL and positive timeout");
            }
            this.method = method;
            this.url = url;
        }

        void trigger(Runnable action) {
            armed = true;
            action.run();
        }

        private boolean matches(RequestData data) {
            return armed && data.getMethod().equalsIgnoreCase(method) && data.getUrl().equals(url);
        }

        void sent(BeforeRequestSentParameters event) {
            RequestData data = event.getRequest();
            if (matches(data)) {
                request.complete(
                        new Request(
                                data.getRequest(),
                                data.getMethod(),
                                data.getUrl(),
                                event.getRedirectCount()));
            }
        }

        void completed(ResponseCompletedParameters event) {
            long status = event.getResponse().getStatus();
            onMatchingRequest(
                    event.getRequest(),
                    event.getRedirectCount(),
                    sent -> response.complete(new Response(sent, status)));
        }

        void failed(FetchErrorParameters event) {
            String error = event.getErrorText();
            onMatchingRequest(
                    event.getRequest(),
                    event.getRedirectCount(),
                    sent -> response.completeExceptionally(new WebDriverException(error)));
        }

        // Completion can arrive on a different thread before the request callback finishes.
        private void onMatchingRequest(RequestData data, long redirects, Consumer<Request> finish) {
            if (matches(data)) {
                request.thenAccept(
                        sent -> {
                            if (sent.matches(data, redirects)) {
                                finish.accept(sent);
                            }
                        });
            }
        }
    }

    private static <T> T await(
            CompletableFuture<T> result,
            Duration timeout,
            String phase,
            String method,
            String url) {
        String description = phase + " for " + method + " " + url.split("[?]", 2)[0];
        try {
            return result.get(timeout.toMillis(), TimeUnit.MILLISECONDS);
        } catch (TimeoutException e) {
            throw new org.openqa.selenium.TimeoutException(
                    "Timed out after " + timeout + " waiting for " + description, e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new WebDriverException("Interrupted waiting for " + description, e);
        } catch (ExecutionException e) {
            throw new WebDriverException("Failed waiting for " + description, e.getCause());
        }
    }

    private static <T> Subscription subscribe(
            Network network, Event<T> event, Consumer<T> handler) {
        String id = network.subscribe(event, handler);
        return () -> network.unsubscribe(id);
    }

    private interface Subscription extends AutoCloseable {
        @Override
        void close();
    }
}
