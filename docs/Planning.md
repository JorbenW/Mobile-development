# Planning SaveBite

Presentatie: **woensdag 6 januari 2027**. Alles (Musts én Shoulds) is af tegen **woensdag 16 december**, de laatste schoolwoensdag voor de kerstvakantie.

## Woensdag 18 november: opzet en account

- Android-project (Empty Activity) en Firebase-project met Authentication en Firestore
- Security rules (alleen ingelogde gebruikers, eigen profiel)
- Navigatie-skelet en basis-huisstijl
- Registreren met rol, inloggen, uitloggen, startscherm per rol
- Foutmeldingen: verkeerd wachtwoord, e-mail in gebruik, geen internet
- Wachtwoord vergeten
- Testdata in de Firebase-console

## Woensdag 25 november: handelaar

- Mijn winkel: pin op de kaart, adres automatisch via Nominatim
- Adrescache in Room
- Pakket aanmaken met foto uit de galerij
- Mijn pakketten met aantal gereserveerd, realtime
- Pakket aanpassen of offline halen

## Woensdag 2 december: klant ontdekken

- Locatiepermissie (en pin kiezen bij weigering)
- "Pakketten in de buurt van {gemeente}"
- Lijst met beschikbare pakketten, gesorteerd op afstand
- Kaart met eigen locatie en winkelmarkers
- Lijst en kaart realtime

## Woensdag 9 december: reserveren

- Pakketdetail met kleine kaart
- Reserveren met transactie en ophaalcode
- Bestellingen, ook offline via Room
- Reservatie annuleren
- Handelaar: ophaalcode controleren en als opgehaald markeren

## Woensdag 16 december: alles af

- Favorieten-tab
- Filters op afstand en categorie
- Extra, als er tijd over is: kaarticonen per winkelcategorie (bakker = brood …)
- Extra, als er tijd over is: QR-code bij de ophaalcode, handelaar scant die met de camera
- Andere talen: Engels, Frans en Duits naast Nederlands, elk met een eigen `strings.xml`
- Eigen huisstijl, app-icoon, dark mode
- Geen crashes: geen internet, geen locatie, lege lijsten, ongeldige invoer
- Laadindicatoren bij netwerkacties
- Eindtest van de hele app op een echt toestel

## Woensdag 6 januari: presentatie

- Maandag 4 en dinsdag 5 januari: code samen overlopen, zodat we elk alles kunnen uitleggen
- Presentatie
