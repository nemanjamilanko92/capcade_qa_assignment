# Capcade QA Automation – DemoQA

Jedan Maven projekat sa odvojenim paketima za UI (Selenium WebDriver) i API
(REST Assured). TestNG je podešen za oba sloja.

## Pokretanje

Projekat je proveren uz JDK 25 i Maven 3.10.3. Kompajler cilja Java 17.
Za prvo pokretanje potreban je pristup Maven Central repozitorijumu.
Za proveru kvaliteta koda i kompajliranje pokreni `mvn clean test-compile` iz korena projekta.

| Komanda         | Testovi |
| --------------- | ------- |
| `mvn test`      | FE i BE |
| `mvn test -Pfe` | Samo FE |
| `mvn test -Pbe` | Samo BE |

Maven Surefire traži klase čije se ime završava na `Test` u paketima
`fe.tests` i `be.tests` i njihovim potpaketima. Izveštaji su u
`target/surefire-reports/`.

## Log4j 2 i Allure

Log4j 2 piše u konzolu i `target/logs/tests.log`. Svaki test dobija ID koji se
prikazuje uz ime niti i klase. Podešavanje `log.level` u `framework.properties`
kontroliše logove paketa `com.capcade.qa`. Podrazumevani nivo je `INFO`.
Za detaljniji izlaz dodaj `"-Dlog.level=DEBUG"`. Rotacija fajlova je podešena
u [log4j2-test.xml](src/test/resources/log4j2-test.xml) na 10 MB i do pet arhiva.

Maven automatski generiše samostalni HTML izveštaj po završetku TestNG testova,
čak i kada test padne. Za rezultate samo jednog pokretanja koristi `clean`.

```powershell
mvn clean test -Pfe
```

Pri lokalnom pokretanju sa vidljivim browserom izveštaj se automatski otvara
u podrazumevanom browseru sistema. Za isključivanje dodaj `"-Dallure.autoOpen=false"`
ili promeni `allure.autoOpen` u `framework.properties`. Kada je `headless=true`
ili je postavljena promenljiva okruženja `CI`, izveštaj se samo generiše.
Možeš ručno otvoriti [index.html](target/site/allure-maven-plugin/index.html).
Putanja se ispisuje i u konzoli. Maven preuzima Allure CLI u `.allure/` pre prvog
pokretanja. `AllureReportListener` generiše izveštaj kada sve TestNG niti završe.
Ako test padne, Maven i dalje vraća nenulti izlazni kod. Kada se build zaustavi
pre izvršavanja testova, na primer zbog Checkstyle greške, nema novog izveštaja.

Sirovi rezultati su u `target/allure-results/`. Bez `clean` direktorijum može sadržati
i prethodna pokretanja. Log generisanja je u `target/site/allure-generate.log`.

U Allure izveštaju otvori neuspešan UI test i izaberi prilog `Failure screenshot`
u rezultatu testa. Uspešni testovi i API testovi ne dobijaju screenshot ekrana.
REST Assured filter beleži metodu, putanju bez query parametara, HTTP status
i trajanje kao korak u izveštaju i kao unos u logu. Filter izostavlja zaglavlja
i tela zahteva i odgovora. Pre deljenja proveri da li snimci ekrana, parametri
testa i poruke asercija sadrže poverljive podatke.

### Logovanje i koraci

Testovi koji nasleđuju `BaseTest` ili `BaseApiTest` mogu direktno koristiti
`log.info("Preparing test data")`. Za opis koraka koristi
`Allure.step("Open web tables", () -> page.openTables())` uz import
`io.qameta.allure.Allure`.

## Centralna konfiguracija

Podrazumevane vrednosti za FE, BE i TestNG nalaze se u
[framework.properties](src/test/resources/framework.properties).
Za trajnu izmenu promeni vrednost u tom fajlu. Za jedno pokretanje prosledi
isto ime preko `-D`. Argument komandne linije ima prednost nad fajlom.

```powershell
mvn test "-Dapi.baseUrl=http://localhost:8080" "-Dtest.threads=1" "-Dheadless=true"
```

`FrameworkConfig` učitava fajl sa classpath-a jednom po JVM-u i proverava
vrednosti pri čitanju. Broj niti, dimenzije prozora i timeout vrednosti moraju
biti pozitivni celi brojevi. Za `headless` i `bidi` koristi `true` ili `false`.
API timeout je u milisekundama, a UI timeouti u sekundama.
Podrazumevane vrednosti ne sadrže tokene ni lozinke.

## Paralelno izvršavanje i cleanup

TestNG automatski učitava `ParallelSuite` preko fajla
`src/test/resources/META-INF/services/org.testng.ITestNGListener`.
Podrazumevano dve niti izvršavaju test metode iz oba sloja u istom skupu niti.
TestNG raspoređuje slobodne niti, pa obe mogu istovremeno pokrenuti i UI testove.
Pri izboru broja niti računaj na toliko istovremenih browser sesija.

| PowerShell komanda                              | Izvršavanje                         |
| ----------------------------------------------- | ----------------------------------- |
| `mvn test "-Dheadless=true"`                    | FE i BE paralelno sa dve niti       |
| `mvn test "-Dtest.threads=4" "-Dheadless=true"` | Do četiri niti za oba sloja zajedno |
| `mvn test -Pbe "-Dtest.threads=4"`              | Samo API testovi sa četiri niti     |
| `mvn test "-Dtest.threads=1"`                   | Serijski režim                      |

API testovi nasleđuju `be.base.BaseApiTest` i imaju pristup metodi `apiConfig()`.
UI testovi nasleđuju `fe.base.BaseTest`. Zajednička klasa `TestLifecycle`
pre svakog poziva metode kreira nov `TestContext`. Koristi `context().id()`
za jedinstvene test podatke. Klijente, tokene i Page Object instance čuvaj u lokalnim
promenljivama jer TestNG može paralelno izvršavati metode iste instance klase.

Čim test dobije identifikator kreiranog resursa, registruj operaciju brisanja.
Na primer, ako autentifikovani klijent ima metodu `deleteUser`, u oba sloja možeš koristiti

```java
onCleanup(() -> client.deleteUser(userId).then().spec(ApiSpecs.status(204)));
```

`@AfterMethod(alwaysRun = true)` izvršava registrovane akcije od poslednje do prve
i kada test padne. U UI sloju browser se zatvara pre ovih akcija, pa za brisanje
koristi API klijent. Ako jedna akcija prijavi grešku, preostale se i dalje izvršavaju,
a Maven prijavljuje neuspeh. Na kraju se referenca na kontekst uklanja iz niti.

## REST Assured klijenti u API i UI testovima

Klijenti u paketu `be.clients` nasleđuju `be.base.BaseApi`. Testovi kreiraju
klijente kao lokalne promenljive. UI test i dalje nasleđuje `BaseTest`, a
API klijent radi nezavisno od Selenium sesije i TestNG anotacija.

`ApiConfig.fromSystemProperties()` koristi `FrameworkConfig` za `api.baseUrl`
i `api.timeoutMillis` (povezivanje i čitanje).
Za lokalni server možeš proslediti i `new ApiConfig(uri, 5000)`.

Klijent za javne rute poziva `super()` ili `super(config)`, a za zaštićene
`super(config, token)`. Prosledi samo vrednost tokena bez prefiksa `Bearer`.
Svaki poziv dobija novu specifikaciju zahteva. Klijenti mogu da koriste
`get`, `post`, `put`, `delete`, `deleteWithBody` ili `request()` za dodatna
zaglavlja i query parametre. Jackson pretvara Java modele u JSON i obrnuto.

Ovako bi izgledao klijent koji oba sloja mogu da koriste za čitanje korisnika.

```java
public final class AccountClient extends BaseApi {
    public AccountClient(ApiConfig config, String token) {
        super(config, token);
    }

    public Response getUser(String id) {
        return get("/Account/v1/User/{id}", id);
    }
}
```

Klijent vraća REST Assured `Response`. U testu proveri status i tip sadržaja
pomoću `client.getUser(id).then().spec(ApiSpecs.json(200))`. Za odgovor bez tela
koristi `ApiSpecs.status(204)`. Provere konkretnih polja pripadaju scenariju.

Za pripremu UI testa kreiraj podatke kroz API, proveri odgovor pre otvaranja
stranice i registruj brisanje podataka pomoću `onCleanup`. Koristi isti server za oba
sloja. Bearer token API klijenta ne prijavljuje korisnika u browseru.

## Životni ciklus UI testa

UI testovi u paketu `fe.tests` nasleđuju `fe.base.BaseTest`. API testovi se
pokreću nezavisno i ne nasleđuju ovu klasu.

1. Pre svakog poziva test metode `@BeforeMethod` otvara novu sesiju. Implicitno
   čekanje je isključeno. Učitavanje stranice ima limit od 60 sekundi, a skripte 30 sekundi.
2. U testu koristi `driver()` za pristup sesiji tekuće niti. Čuvaj Page Object
   instance lokalno u metodi kako ih paralelni pozivi ne bi delili.
3. Ako test padne, `FailureScreenshot` pre zatvaranja browsera prilaže PNG
   direktno rezultatu testa u Allure izveštaju i čuva kopiju u
   direktorijumu `ui.screenshotDir`. Svaki screenshot ima jedinstveno ime.
   Komanda `mvn clean` briše snimke u podrazumevanom direktorijumu unutar `target/`.
4. U `@AfterMethod(alwaysRun = true)` klasa `BaseTest` poziva `DriverFactory.quit()`. Fabrika uklanja
   referencu iz `ThreadLocal` čak i ako zatvaranje prijavi grešku. Test ne treba
   sam da zatvara sesiju.

Podrazumevano se otvara Chrome sa vidljivim prozorom. Podržane vrednosti za
`browser` su `chrome`, `edge` i `firefox`. Selenium Manager po potrebi preuzima
drajver. Primer za PowerShell nakon dodavanja UI testova je
`mvn test -Pfe "-Dbrowser=firefox" "-Dheadless=true"`.

Svaka nit može imati jednu aktivnu WebDriver sesiju.

## BasePage i eksplicitna čekanja

Page Object klase nasleđuju `fe.base.BasePage` i prosleđuju WebDriver konstruktoru
preko `super(driver)`. U test metodi kreiraj stranicu pomoću `driver()`.
Za elemente čuvaj `By` lokatore kako bi ih Selenium ponovo pronašao posle izmene DOM-a.

Podrazumevano čekanje je 10 sekundi. Možeš ga promeniti Maven argumentom
`"-Dui.waitSeconds=15"`. Vrednost mora biti pozitivan ceo broj.

| Metode                                                                      | Ponašanje                                                                                                                                                 |
| --------------------------------------------------------------------------- | --------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `open`, `click`, `clear`, `type`                                            | Otvaranje URL-a i interakcija sa elementima. `type` zamenjuje prethodni sadržaj polja.                                                                    |
| `waitForPresence`, `waitForVisible`, `waitForClickable`, `waitForInvisible` | Čekanje na određeno stanje elementa. Prisutan element može biti sakriven.                                                                                 |
| `waitForText`, `waitUntil`                                                  | Čekanje na deo teksta ili prilagođeni Selenium uslov. Uslov može da se izvrši više puta, pa akcije kao što je klik drži van njega.                        |
| `getText`, `getTexts`                                                       | Tekst vidljivog elementa ili lista trenutno vidljivih tekstova. Pre čitanja dinamičke tabele sačekaj da se osveži jer je i prazna lista validan rezultat. |
| `getAttribute`, `getValue`, `getValidationMessage`                          | HTML atribut, trenutna vrednost polja i poruka ugrađene validacije browsera. Jezik poruke zavisi od browsera.                                             |
| `isDisplayed`, `isEnabled`                                                  | Prva metoda odmah proverava vidljivost, a druga čeka vidljiv element i proverava da li je omogućen.                                                       |
| `uploadFile`                                                                | Proverava lokalnu putanju i šalje je direktno u polje za fajl, čak i kada je polje sakriveno.                                                             |

## WebDriver BiDi i mrežni zahtevi

BiDi je podrazumevano isključen. Uključi ga pre pokretanja sesije argumentom
`"-Dbidi=true"`. Bez ovog argumenta mrežne metode prijavljuju grešku pre izvršavanja akcije.
Selenium 4.55.0 označava klase iz `bidi.protocol` kao interni API. Posle promene
verzije Selenium biblioteke proveri mrežne metode u sva tri browsera.

U Page Object klasi izaberi metodu prema događaju koji je bitan za test.

```java
public NetworkUtils.Response save(String endpoint) {
    return clickAndWaitForResponse(By.id("save"), "POST", endpoint);
}
```

- `clickAndWaitForRequest` vraća metapodatke prvog odgovarajućeg zahteva čim ga BiDi registruje.
- `clickAndWaitForResponse` čeka završetak odgovora za isti ID zahteva i isti korak preusmerenja. Proveri `response.status()` u testu. HTTP 4xx i 5xx su odgovori, dok mrežna greška prekida čekanje.
- `NetworkUtils.waitForRequest` i `NetworkUtils.waitForResponse` primaju i druge akcije preko `Runnable`, na primer `page::submit`. Prosledi driver, HTTP metodu, pun URL, `Duration` i akciju.
- `NetworkUtils.interceptRequest` aktivno presreće prvi odgovarajući zahtev. Poslednji argument je funkcija koja podešava parametre pre nastavka slanja. Izvršava se na Selenium niti, zato u njoj ne koristi `driver()`. Za obično čekanje koristi pasivne metode iznad.

Listeneri se registruju pre akcije i uklanjaju po završetku, uključujući grešku i
istek vremena. Akcija se izvršava jednom. URL mora da se poklopi u celosti,
uključujući query parametre. Ako i pozadinski saobraćaj šalje istu metodu na
isti URL, prvo poklapanje može pripadati tom saobraćaju. Biraj što precizniji URL.
Vreme čekanja na događaj nakon povratka iz klika određuje `ui.waitSeconds`.
Završetak odgovora ne garantuje da se DOM osvežio, pa po potrebi sačekaj i promenu na stranici.

## Provera kvaliteta koda

Maven u fazi `validate` proverava Java kod oba sloja, čak i kada je izabran
samo jedan test profil. Ako neka provera ne prođe, Maven se zaustavlja pre testova.

| Komanda                | Namena                                                                                                              |
| ---------------------- | ------------------------------------------------------------------------------------------------------------------- |
| `mvn validate`         | Pokreće obe provere bez testova                                                                                     |
| `mvn spotless:check`   | Proverava formatiranje bez izmene fajlova                                                                           |
| `mvn spotless:apply`   | Formatira Java fajlove pomoću Google Java Format u AOSP stilu (četiri razmaka, LF)                                  |
| `mvn checkstyle:check` | Proverava imenovanje, importe, vitičaste zagrade i ostala pravila iz [config/checkstyle.xml](config/checkstyle.xml) |

Posle automatskog formatiranja pokreni `mvn validate`. Preostale Checkstyle
greške ispravi ručno prema nazivu pravila i broju linije u Maven izlazu.

## Struktura

Paketi se nalaze u `src/test/java/com/capcade/qa/`.

| Paket                     | Namena                                                                |
| ------------------------- | --------------------------------------------------------------------- |
| `config`                  | Centralna podešavanja za FE, BE i paralelno izvršavanje TestNG metoda |
| `common`                  | Životni ciklus testa, kontekst i čišćenje kreiranih resursa           |
| `fe.base`                 | TestNG životni ciklus, Selenium metode i eksplicitna čekanja          |
| `fe.driver`               | Kreiranje, izolacija i zatvaranje Chrome, Edge i Firefox sesija       |
| `fe.pages`, `fe.utils`    | Page Object klase i pomoćne metode za UI, uključujući snimke ekrana   |
| `be.base`, `be.specs`     | HTTP metode i REST Assured specifikacije zahteva i odgovora           |
| `be.clients`, `be.models` | Predviđeni za API klijente i modele podataka                          |
| `fe.tests`, `be.tests`    | TestNG testovi po slojevima                                           |

Primer fajla za upload nalazi se u `src/test/resources/files/upload.txt`.

## Trenutni obim

Postavljeni su Maven profili, provere kvaliteta, WebDriver sesije, Page Object
za Web Tables i osnova za REST Assured klijente.

`WebTablesTest.shouldAddEmployeeThroughRegistrationForm` dodaje zaposlenog
preko Registration forme na `/webtables`. Za svako izvršavanje koristi jedinstvenu
email adresu, čeka zatvaranje forme i poredi svih šest vrednosti u pronađenom redu
sa unetim podacima. Test proverava zapis u tabeli i ne kreira Book Store nalog.

Preostaju negativni scenariji za Web Tables, Upload & Download i Book Store API testovi.
