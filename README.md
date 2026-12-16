# Capcade QA Automation – DemoQA

Jedan Maven projekat sa odvojenim paketima za UI (Selenium WebDriver) i API
(REST Assured). TestNG je podešen za oba sloja.

## Pokretanje

Projekat je proveren uz JDK 25 i Maven 3.10.3. Kompajler cilja Java 17.
Za prvo pokretanje potreban je pristup Maven Central repozitorijumu.
Za proveru kvaliteta koda i kompajliranje pokreni `mvn clean test-compile` iz korena projekta.

Projekat trenutno nema testove. Zbog podešavanja `failIfNoTests=true`, sledeće
komande prijavljuju grešku ako u izabranom skupu nema testova.

| Komanda | Testovi |
| --- | --- |
| `mvn test` | FE i BE |
| `mvn test -Pfe` | Samo FE |
| `mvn test -Pbe` | Samo BE |

Maven Surefire traži klase čije se ime završava na `Test` u paketima
`fe.tests` i `be.tests` i njihovim potpaketima. Izveštaji su u
`target/surefire-reports/`.

## WebDriver i paralelno izvršavanje

`DriverFactory.start(browser, headless)` pokreće Chrome, Edge ili Firefox.
Prvi argument je `"chrome"`, `"edge"` ili `"firefox"`, a drugi je `true` za rad bez prozora.
Selenium Manager po potrebi preuzima drajver.

`DriverFactory.getDriver()` vraća sesiju tekuće niti. Svaka nit može imati najviše
jednu aktivnu sesiju. TestNG još ne pokreće i ne zatvara sesije automatski.
Posle uspešnog pokretanja pozovi `DriverFactory.quit()` u `finally` bloku
na istoj niti. Metoda uklanja referencu iz `ThreadLocal` čak i ako zatvaranje prijavi grešku.

## Provera kvaliteta koda

Maven u fazi `validate` proverava Java kod oba sloja, čak i kada je izabran
samo jedan test profil. Ako neka provera ne prođe, Maven se zaustavlja pre testova.

| Komanda | Namena |
| --- | --- |
| `mvn validate` | Pokreće obe provere bez testova |
| `mvn spotless:check` | Proverava formatiranje bez izmene fajlova |
| `mvn spotless:apply` | Formatira Java fajlove pomoću Google Java Format u AOSP stilu (četiri razmaka, LF) |
| `mvn checkstyle:check` | Proverava imenovanje, importe, vitičaste zagrade i ostala pravila iz [config/checkstyle.xml](config/checkstyle.xml) |

Posle automatskog formatiranja pokreni `mvn validate`. Preostale Checkstyle
greške ispravi ručno prema nazivu pravila i broju linije u Maven izlazu.

## Struktura

Paketi se nalaze u `src/test/java/com/capcade/qa/`.

| Paket | Namena |
| --- | --- |
| `config` | Zajednička podešavanja za FE i BE |
| `fe.driver` | Kreiranje, izolacija i zatvaranje Chrome, Edge i Firefox sesija |
| `fe.pages`, `fe.utils` | Predviđeni za Page Object klase i Selenium pomoćne metode |
| `be.specs` | Zajednička REST Assured specifikacija zahteva |
| `be.clients`, `be.models` | Predviđeni za API klijente i modele podataka |
| `fe.tests`, `be.tests` | TestNG testovi po slojevima |

Primer fajla za upload nalazi se u `src/test/resources/files/upload.txt`.

## Trenutni obim

Postavljeni su Maven profili, zavisnosti, Spotless, Checkstyle i upravljanje WebDriver sesijama.

Sledeći koraci su eksplicitna čekanja,
Page Object klase, API klijenti i funkcionalni scenariji za Web Tables,
Upload & Download i Book Store.
