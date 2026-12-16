# Capcade QA Automation – DemoQA

Jedan Maven projekat sa odvojenim paketima za UI (Selenium WebDriver) i API
(REST Assured). TestNG je podešen za oba sloja.

## Pokretanje

Projekat je proveren uz JDK 25 i Maven 3.10.3. Kompajler cilja Java 17.
Za prvo pokretanje potreban je pristup Maven Central repozitorijumu.
Za proveru početne postavke pokreni `mvn clean validate` iz korena projekta.

Testovi još nisu dodati. Zbog podešavanja `failIfNoTests=true`, sledeće
komande prijavljuju grešku ako u izabranom skupu nema testova.

| Komanda | Testovi |
| --- | --- |
| `mvn test` | FE i BE |
| `mvn test -Pfe` | Samo FE |
| `mvn test -Pbe` | Samo BE |

Maven Surefire traži klase čije se ime završava na `Test` u paketima
`fe.tests` i `be.tests` i njihovim potpaketima. Izveštaji su u
`target/surefire-reports/`.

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

Planirana struktura paketa u `src/test/java/com/capcade/qa/` sačuvana je pomoću `.gitkeep` fajlova.

| Paket | Namena |
| --- | --- |
| `config` | Zajednička podešavanja za FE i BE |
| `fe.driver` | Chrome opcije i buduće upravljanje WebDriver instancom |
| `fe.pages`, `fe.utils` | Predviđeni za Page Object klase i Selenium pomoćne metode |
| `be.specs` | Zajednička REST Assured specifikacija zahteva |
| `be.clients`, `be.models` | Predviđeni za API klijente i modele podataka |
| `fe.tests`, `be.tests` | TestNG testovi po slojevima |

Primer fajla za upload nalazi se u `src/test/resources/files/upload.txt`.

## Trenutni obim

Postavljeni su Maven profili, zavisnosti i pravila za Spotless i Checkstyle.

Sledeći koraci su upravljanje WebDriver instancom, eksplicitna čekanja,
Page Object klase, API klijenti i funkcionalni scenariji za Web Tables,
Upload & Download i Book Store.
