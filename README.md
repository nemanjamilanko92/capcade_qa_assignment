# Capcade QA Automation – DemoQA

Jedan Maven projekat sa odvojenim paketima za UI (Selenium WebDriver) i API
(REST Assured). TestNG je podešen za oba sloja.

## Pokretanje

Projekat je proveren uz JDK 25 i Maven 3.10.3. Kompajler cilja Java 17.
Za prvo pokretanje potreban je pristup Maven Central repozitorijumu.
Za proveru kvaliteta koda i kompajliranje pokreni `mvn clean test-compile` iz korena projekta.

Funkcionalni testovi još nisu dodati. Zbog podešavanja `failIfNoTests=true`, sledeće
komande prijavljuju grešku ako u izabranom skupu nema testova.

| Komanda         | Testovi |
| --------------- | ------- |
| `mvn test`      | FE i BE |
| `mvn test -Pfe` | Samo FE |
| `mvn test -Pbe` | Samo BE |

Maven Surefire traži klase čije se ime završava na `Test` u paketima
`fe.tests` i `be.tests` i njihovim potpaketima. Izveštaji su u
`target/surefire-reports/`.

## Životni ciklus UI testa

UI testovi u paketu `fe.tests` nasleđuju `fe.base.BaseTest`. API testovi se
pokreću nezavisno i ne nasleđuju ovu klasu.

1. Pre svakog poziva test metode `@BeforeMethod` otvara novu sesiju. Implicitno
   čekanje je isključeno. Učitavanje stranice ima limit od 60 sekundi, a skripte 30 sekundi.
2. U testu koristi `driver()` za pristup sesiji tekuće niti. Čuvaj Page Object
   instance lokalno u metodi kako ih paralelni pozivi ne bi delili.
3. Ako test padne, `@AfterMethod(alwaysRun = true)` pokušava da sačuva PNG u
   `target/screenshots/`. Svakai screenshot ima jedinstveno ime. Komanda `mvn clean`
   briše screenshot zajedno sa ostalim rezultatima.
4. U `finally` bloku `BaseTest` poziva `DriverFactory.quit()`. Fabrika uklanja
   referencu iz `ThreadLocal` čak i ako zatvaranje prijavi grešku. Test ne treba
   sam da zatvara sesiju.

Podrazumevano se otvara Chrome sa vidljivim prozorom. Podržane vrednosti za
`browser` su `chrome`, `edge` i `firefox`. Selenium Manager po potrebi preuzima
drajver. Primer za PowerShell nakon dodavanja UI testova je
`mvn test -Pfe "-Dbrowser=firefox" "-Dheadless=true"`.

Svaka nit može imati jednu aktivnu sesiju. Paralelno izvršavanje nije globalno uključeno.

## BasePage i eksplicitna čekanja

Page Object klase nasleđuju `fe.base.BasePage` i prosleđuju WebDriver konstruktoru
preko `super(driver)`. U test metodi kreiraj stranicu pomoću `driver()`.
Za elemente čuvaj `By` lokatore kako bi ih Selenium ponovo pronašao posle izmene DOM-a.

Podrazumevano čekanje je 10 sekundi. Možeš ga promeniti Maven argumentom
`"-Dui.waitSeconds=15"`. Vrednost mora biti pozitivan ceo broj.

| Metode | Ponašanje |
| --- | --- |
| `open`, `click`, `clear`, `type` | Otvaranje URL-a i interakcija sa elementima. `type` zamenjuje prethodni sadržaj polja. |
| `waitForPresence`, `waitForVisible`, `waitForClickable`, `waitForInvisible` | Čekanje na određeno stanje elementa. Prisutan element može biti sakriven. |
| `waitForText`, `waitUntil` | Čekanje na deo teksta ili prilagođeni Selenium uslov. Uslov može da se izvrši više puta, pa akcije kao što je klik drži van njega. |
| `getText`, `getTexts` | Tekst vidljivog elementa ili lista trenutno vidljivih tekstova. Pre čitanja dinamičke tabele sačekaj da se osveži jer je i prazna lista validan rezultat. |
| `getAttribute`, `getValue`, `getValidationMessage` | HTML atribut, trenutna vrednost polja i poruka ugrađene validacije browsera. Jezik poruke zavisi od browsera. |
| `isDisplayed`, `isEnabled` | Prva metoda odmah proverava vidljivost, a druga čeka vidljiv element i proverava da li je omogućen. |
| `uploadFile` | Proverava lokalnu putanju i šalje je direktno u polje za fajl, čak i kada je polje sakriveno. |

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

| Paket                     | Namena                                                              |
| ------------------------- | ------------------------------------------------------------------- |
| `config`                  | Zajednička podešavanja za FE i BE                                   |
| `fe.base`                 | TestNG životni ciklus, Selenium metode i eksplicitna čekanja        |
| `fe.driver`               | Kreiranje, izolacija i zatvaranje Chrome, Edge i Firefox sesija     |
| `fe.pages`, `fe.utils`    | Page Object klase i pomoćne metode za UI, uključujući snimke ekrana |
| `be.specs`                | Zajednička REST Assured specifikacija zahteva                       |
| `be.clients`, `be.models` | Predviđeni za API klijente i modele podataka                        |
| `fe.tests`, `be.tests`    | TestNG testovi po slojevima                                         |

Primer fajla za upload nalazi se u `src/test/resources/files/upload.txt`.

## Trenutni obim

Postavljeni su Maven profili, zavisnosti, Spotless, Checkstyle i upravljanje WebDriver sesijama.

Sledeći koraci su konkretne Page Object klase, API klijenti i funkcionalni scenariji za Web Tables,
Upload & Download i Book Store.
