# ReseApoteket – Android

Räknar ut hur mycket av familjens mediciner, kosttillskott och apoteksvaror som ska packas
inför en resa, och låter er pricka av det som plockats fram.

**Utvecklingsregler:** [CLAUDE.md](CLAUDE.md) · **Arkitektur:** [ARKITEKTUR.md](ARKITEKTUR.md) ·
**Plan:** [issues](https://github.com/Kodhast/ReseApoteket/issues)

> Projektet byggs i huvudsak med Claude Code, både från telefonen och i Android Studio.
> Läs [CLAUDE.md](CLAUDE.md) först – den samlar de fem icke-förhandlingsbara reglerna.
> Detaljer ligger som skills i [`.claude/skills/`](.claude/skills/) och agenter i
> [`.claude/agents/`](.claude/agents/).

> Koden är öppen, men appen och dess data är privata: varje hushåll har sin egen databas bakom
> inloggning, och all testdata i repot är påhittad.

---

## Funktioner

Kraven med ID:n står i [KRAVLISTA.md](KRAVLISTA.md); här är översikten.

**Finns i dag (0.4.1):**
- Inloggning med Google-konto; hushållet skapas automatiskt vid första inloggningen (AUTH, HUS).
- Data i Cloud Firestore som fungerar offline och synkas när nätet är tillbaka (ÖV-5).
- "Uppdatera appen" om hushållets data sparats av en nyare appversion (HUS-3).
- Krypterad backup på begäran och återställning med `tools/db` (BCK).
- Databasåtkomst från en Claude-session, bara läsning (TP-8).
- Tre flikar – Resor, Personer och Gemensamt – i en flytande verktygsrad med plusknapp för ny resa, person eller gemensam sak; Kodhästs sidhuvud med kontots avatar (profilfoto och anslutningsprick) som fäller ut kontomenyn: konto, Inställningar, Om ReseApoteket och Logga ut (NAV).
- Designsystemet: Material 3 Expressive med egen palett och Nunito, ljust, mörkt eller system (SET-1).
- Personer med recept och kosttillskott: dosering, förhandsvisning av vad som ska packas, pausade recept och snabbval (PER, REC, KOS).
- Nytt recept föreslår läkemedel ur Läkemedelsverkets lista medan man skriver och fyller i namn, styrka, form och enhet – listan är inbyggd och sökningen sker på telefonen (REC-6–7).
- Gemensamt: familjeartiklar på hushållsnivå, t.ex. solkräm och plåster, med mängdregler och exempel att börja från (FAM).
- Resor: skapa en resa som räknar fram packlistan från resans längd och vilka som åker med, och räkna om när resan ändras (RES).
- Packlistan: pricka av per sektion och person, ändra mängd, lägg till egna rader – en i taget eller en hel inklistrad lista under Övrigt (PAK-7) – dölj med svep och ångra, och konfetti när allt är packat (PAK).
- Inställningar: hushållets namn och marginaldagar, "Flytta avprickade sist", tema, och export av hushållet som JSON i samma format som backupen (SET).
- Påminnelser inför resan: ingen packlista än, dags att packa, dagen före och resedagens morgon – för de personer telefonen valt, med egna tider (PÅM).
- Packas på resedagen: det som används till sista morgonen samlas sist i packlistan och påminns om på resedagens morgon eller vid en egen tid (PAK-6).
- Komponentkatalogen och ramarna för listor och redigering; i debug-bygget visar kontomenyn → Komponentgalleri alla delar.

## Kom igång (Android Studio)

1. Android Studio (senaste stabila) med JDK 21 och Android SDK-plattform 37 (`compileSdk`).
2. Klona repot och öppna det. Utan `app/google-services.json` bygger appen ändå (debug får
   en stubbad Firebase-konfiguration mot demo-projektet), men inloggning fungerar inte – se
   [Firebase-setup](#firebase-setup).
3. Komponentbiblioteket [android-ui](https://github.com/Kodhast/android-ui) hämtas från GitHub
   Packages, som kräver inloggning även för läsning: sätt `GPR_USER` (GitHub-användaren) och
   `GPR_TOKEN` (classic token med bara `read:packages`) i miljön. CI läser med Actions-secreten `GPR_TOKEN`.
4. Byggkommandon och vilka tester som finns: [CLAUDE.md → Bygg & test](CLAUDE.md#bygg--test).
   Arkitektur och byggkonfiguration: [ARKITEKTUR.md](ARKITEKTUR.md).

---

## Utveckling via Claude

### Det som ligger i repot
- `CLAUDE.md`, skills och agenter i `.claude/` (översikt i [`.claude/README.md`](.claude/README.md)).
- `.claude/settings.json` förhandsgodkänner utan fråga:
  - läsning av PR:er, CI-status och jobbloggar, och bevakning av PR-aktivitet;
  - schemalagda check-ins och triggers (skapa, ändra, ta bort, köra) – samma val som i
    Dagboken, så att Claude kan följa upp PR:er utan att du behöver svara;
  - läsande databaskommandon (`tools/db` query, get, stats);
  - dokumentkontrollerna (`node --test` på `.github/scripts`, kört
    från repots rot med relativa sökvägar – i en session med flera repon frågar Claude först).
  Skrivande databaskommandon (`import`, `migrate`) kräver alltid bekräftelse.
- Samma fil hindrar Claude från att öppna nyckelfiler med läsverktyget (`google-services.json`, keystores,
  service accounts, `.env`) och sätter `LC_ALL=C.UTF-8`, så att svenska tecken i testnamn och
  skärmdumpar blir rätt i molnsessionen.
- Hooken `session-start.sh` installerar `tools/db` (utan livscykelskript) och talar om ifall
  databasnyckeln finns. Det gemensamma för Android-repona (SDK och `sdk.dir`, `GPR_TOKEN`, Maven
  Central-spegeln mot 429) gör pluginens hook `android-start` (claude-android #55).
- Pluginens hook `regel4-check` kontrollerar regel 4 direkt efter varje filändring, med samma
  mönster som bygget (`app/src/test/resources/ui-forbidden.txt`); repots scope och texter står i
  `.claude/regel4.json` (claude-android #57).
- Samma hook körs som Stop-hook innan Claude avslutar en tur: den går igenom alla filer som
  ändrats mot `origin/master` och ber Claude rätta en träff först (högst en gång i följd).
- Android SDK i molnsessionen installeras av miljöns setup-skript med claude-android
  `scripts/android-sdk.sh` (README där → Installation).
- Hookarna hittar repot både när det är sessionens projektrot och när sessionen har flera
  repon under en gemensam katalog; Stop-hooken kontrollerar då varje repo med dess egen hook.

### Det du ställer in i Claude-miljön (en gång)
Görs i Claude-appen: miljömenyn i sessionens titelrad → **Edit**. Nya inställningar gäller
från nästa session.

**Miljövariabler**

| Variabel | Innehåll | När |
|---|---|---|
| `FIREBASE_SERVICE_ACCOUNT` | service-account-JSON (rå eller base64) med rollen **Cloud Datastore Viewer** (läs) | för att läsa databasen från sessionen |
| `FIREBASE_SERVICE_ACCOUNT_RW` | samma, men rollen **Cloud Datastore User** | bara när du uttryckligen vill att Claude ska kunna importera/migrera |
| `FIREBASE_PROJECT_ID` | projekt-ID som nyckeln måste höra till | bara om det inte är `reseapoteket` |
| `GPR_USER` / `GPR_TOKEN` | GitHub-användaren och en classic token med bara `read:packages` | för att bygga appen (komponentbiblioteket android-ui från GitHub Packages) |

Nyckeln skapas i Google Cloud Console → IAM → Service accounts → Keys. Filens innehåll kan
läggas in som det är eller base64-kodat (`base64 -w0 nyckel.json`). **Klistra aldrig in en nyckel i chatten**, och checka aldrig in
den – den hör bara hemma i miljöns inställningar och i GitHub-secrets.

**Nätverk** – tillåt dessa värdar:
`firestore.googleapis.com`, `oauth2.googleapis.com`, `www.googleapis.com`,
`registry.npmjs.org`, `dl.google.com`, `maven.google.com`, `services.gradle.org`,
`plugins.gradle.org`, `maven-central.storage-download.googleapis.com`, `repo.maven.apache.org`, `maven.pkg.github.com`.

### Läsa databasen från sessionen
1. Skapa en läsnyckel (rollen **Cloud Datastore Viewer**, Firebase-setup steg 3) och lägg den
   som miljövariabeln `FIREBASE_SERVICE_ACCOUNT` (tabellen ovan).
2. Tillåt nätverksvärdarna ovan och starta en **ny** session – hooken installerar `tools/db`
   och talar om att nyckeln är satt.
3. Fråga Claude ("hur många recept har Anna?") – agenten `reseapoteket-db-inspektor` använder
   `tools/db` och visar bara det du frågat om. Själv kan du köra
   `node tools/db/stats.mjs`, `query.mjs <samling>` och `get.mjs <sökväg>` (alla har `--help`).

Verktygen läser bara och sparar inget på disk. Se skill
[`db-access`](.claude/skills/db-access/SKILL.md).

### Tester och CI
Claude kör testerna lokalt i sessionen före push; GitHub Actions bekräftar när en PR öppnas.
Bara det som berörs av ändringen körs; vad
som körs när, och vilka flöden som bara körs på begäran, står i skill
[`ci-budget`](.claude/skills/ci-budget/SKILL.md).

**Grenskydd (en gång, i GitHub):** Settings → Branches → `master` → kräv statuskontrollen
`ci-ok`. Gör inte `gradle` eller `rules` obligatoriska – hoppade jobb rapporterar ingen status.

Dokumentkontrollerna och regel 4-kontrollen kan köras lokalt (`<claude-android>` är klonen av
pluginens repo, i molnsessioner `/home/user/claude-android` eller `/opt/claude-android`):

```bash
node <claude-android>/plugins/android/checks/doc-checks.mjs .
node --test '.github/scripts/*.test.mjs'
node <claude-android>/plugins/android/hooks/regel4-check.mjs --verify .
```

---

## Firebase-setup

Görs en gång av dig i Firebase- och GitHub-konsolerna. Inga nycklar hör hemma i repot eller i
chatten (skill [`data-privacy-security`](.claude/skills/data-privacy-security/SKILL.md)).

1. **Projekt:** skapa Firebase-projektet `reseapoteket` (Spark-planen räcker). Aktivera
   **Authentication → Google** och **Firestore** i production mode, region `europe-north2` (Stockholm).
2. **Android-app:** lägg till appen med paketet (applicationId) `se.partee71.reseapoteket` och SHA-1 för både
   debug- och release-nyckeln. Ladda ner `google-services.json` till `app/` (git-ignorerad) och
   lägg innehållet som GitHub-secret `GOOGLE_SERVICES_JSON` (release-bygget skriver filen).
   Utan filen bygger appen ändå, men inloggning fungerar inte.
3. **Service accounts** (Google Cloud Console → IAM → Service accounts):
   - `reseapoteket-backup` med rollen **Cloud Datastore Viewer** (backupen läser bara) →
     nyckeln som GitHub-secret `FIREBASE_SERVICE_ACCOUNT` (backupen).
   - `reseapoteket-rules` med rollerna **Firebase Rules Admin** och **Service Usage Consumer**
     (får bara ändra security rules, inte läsa data) → nyckeln som GitHub-secret
     `FIREBASE_RULES_DEPLOYER`.
   - en läsnyckel med rollen **Cloud Datastore Viewer** → miljövariabeln
     `FIREBASE_SERVICE_ACCOUNT` i Claude-miljön (se ovan).

   Nyckelfilens innehåll läggs in som det är (eller base64-kodat). `tools/db` och deploysteget
   stoppar en nyckel som hör till ett annat projekt än `reseapoteket`.
4. **Security rules:** `firestore.rules` deployas av GitHub Actions, alltid efter rules-testerna
   mot emulatorn och aldrig från en PR:
   - **Actions → Rules → Run workflow** (`rules.yml`): provkör (`--dry-run`) som
     standard; kryssa i **deploy** för att deploya på riktigt (bara från `master`).
   - **Release** (`release.yml`) deployar rules före publiceringen när de ändrats sedan förra
     releasen, så att appen aldrig släpps före sina rules.

   Reservväg, och för `firestore.indexes.json` (deploynyckeln får inte ändra index): från din
   egen dator, inloggad med `npx --prefix tools/db firebase login`:
   ```bash
   npm ci --prefix tools/db
   npx --prefix tools/db firebase deploy --only firestore:rules,firestore:indexes --project reseapoteket
   ```

**Testa reglerna lokalt** (kräver Java 25; startar Firebase-emulatorn med ett demo-projekt och rör
aldrig den riktiga databasen):
```bash
npm ci --prefix tools/db
npx --prefix tools/db firebase emulators:exec --only firestore --project demo-reseapoteket "npm --prefix tools/db test"
```

## Backup och återställning

`backup.yml` exporterar all data på begäran (Actions → Backup → Run workflow), krypterar den
med gpg och sparar `backup.json.gpg` som artifact i 90 dagar. I ett publikt repo stoppar den
innan exporten, eftersom alla inloggade där kan ladda ner artifacts (#140). Den veckovisa
backupen är pausad (#94).

**Inställning (en gång):** skapa en lång lösenfras och lägg den som GitHub-secret
`BACKUP_PASSPHRASE` **och** i din lösenordshanterare – utan den går backupen inte att öppna.
`FIREBASE_SERVICE_ACCOUNT` enligt Firebase-setup ovan.

**Återställning** (från din dator eller en Claude-session med skrivnyckel):
1. Ladda ner artifact `backup-<nr>` från körningen och packa upp `backup.json.gpg`.
2. Dekryptera till den git-ignorerade katalogen `tools/db/` – lösenfrasen skriver du själv,
   aldrig i chatten:
   ```bash
   gpg --decrypt --output tools/db/backup.json backup.json.gpg
   ```
   gpg kontrollerar integriteten: en trasig eller ändrad fil ger fel i stället för fel data.
3. Kontrollera och skriv:
   ```bash
   node tools/db/import.mjs --in tools/db/backup.json --dry-run
   node tools/db/import.mjs --in tools/db/backup.json
   ```
   Importen kontrollerar hela filen innan något skrivs och vägrar hushåll med nyare
   `schemaVersion` än verktyget. Ett enda hushåll: `--household <hid>`. Utan `--replace` ligger
   dokument som tillkommit efter backupen kvar; med `--replace` blir hushållet exakt som i
   backupen (torrkörningen visar vad som skulle tas bort).
   Kör när appen inte används: importen skriver över dokument som ändrats under tiden.
4. Radera `tools/db/backup.json`.

---

## Versionshistorik

Versionen och raden nedan höjs och skrivs i funktions-PR:en; releasen görs via pluginens skill `android:release`
(repots delar: [`android-projekt`](.claude/skills/android-projekt/SKILL.md) → Release).

| Version | Innehåll |
|---|---|
| 0.1.0 | Skelett: byggsystem, CI, datamodell och datalager (#11–#15), inloggning och hushåll (#16), backup (#17), databasåtkomst från sessionen (#18). Aldrig publicerad. |
| 0.2.0 | Första releasen. Expressive-tema och navigering (#20); personer (#21), recept med dosering (#22), kosttillskott (#23) och familjeartiklar med mängdregler (#24); resor med packförslag (#25) och packlista med avprickning (#26); inställningar, konto och export (#27). Stabilare hushållssession, navigering och rules (#50–#52); rules deployas från Actions (#64). |
| 0.3.0 | Egen appikon – resväska med apotekskors, även som enfärgad temaikon (#70); textfälten börjar med stor bokstav (#70); APK:n heter `ReseApoteket-<version>-<tidsstämpel>.apk` (#69). |
| 0.4.0 | Påminnelser inför resan – ingen packlista än, dags att packa, dagen före och resedagens morgon, per telefon och person med egna tider (#78, PÅM); "Packas på resedagen" med egen sektion i packlistan och påminnelse på morgonen eller vid egen tid (#79, PAK-6); synkindikator när ändringar väntar eller nätet saknas (#75, NFR-6); nytt recept föreslår läkemedel ur Läkemedelsverkets lista och fyller i namn, styrka, form och enhet (#82, REC-6–7). |
| 0.4.1 | Säkerhetshärdning: storleksgränser och föräldrakontroll i databasreglerna, och textfälten med samma tak (#87); bara påminnelsens egen länk öppnar en resa, en resa som inte finns visar "Det finns inte längre", och en delad export rensas ur telefonen efter en timme (#88). |
| 0.4.2 | Buggfixar: "Skapa packlista" ger packlistan med recepten i stället för åtkomstfel och en tom lista (#95); resedagens notis visar antal (#93); uppdaterad läkemedelslista. |
| 0.5.0 | Klistra in en lista i packlistan: "Lägg till" → Lista lägger in en sak per rad under Övrigt, med antal, förhandsvisning och Ångra (#97, PAK-7); uppdaterad läkemedelslista. |
| 0.5.1 | Buggfix: en lång inklistrad lista går att lägga till – bladet scrollar, fältet visar högst 8 rader och knappen står direkt under fältet (#100). |
| 0.5.2 | Packlistan på telefon: Övrigt visas i en kolumn så att namnen får plats, och två kolumner bara där de ryms; ett långtryck på en kapad rad visar hela texten (#103, NFR-20); uppdaterad läkemedelslista. |
| 0.5.4 | Intern: coroutine-dispatchers injiceras från `di/DispatchersModule`, och bygget och hooken stoppar `Dispatchers.` utanför `di/`; listor och kartor i skärmtillstånden är oföränderliga och tillstånden märkta `@Immutable`, så att Compose hoppar över oförändrade delar, och listans rader har `contentType`; engångshändelser (formulärets klar och sparfel, konfettin, delningen av exporten) är fält i skärmtillståndet som skärmen kvitterar i stället för `Channel`, och bygget och hooken stoppar `Channel(` i `ui/`; appen riktar sig mot Android 16 (targetSdk 36); effekter anropar alltid den senaste callbacken, och en rad som arkiveras eller en chiprad som byter radbrytning behåller sitt tillstånd; Material 3 är uppgraderat från alfa till 1.5.0-beta01; temat och elva komponenter kommer från det gemensamma komponentbiblioteket android-ui 0.1.0 i stället för egna kopior (#126); fler komponenter (kort, fält, val, pills, stegare, tomt läge, läsfel, snackbars, tidsfält) och ramarnas tillstånd (list-, detalj- och formulärtillstånd, felen som `UiError`) kommer från android-ui 0.2.0, och `ApotekCard` heter `AppCard` (#129). Ingen synlig ändring. |
| 0.6.0 | Listrader, paneler, meny, dialoger, datumfält, emojival, verktygsraden och skärmramarna (lista, redigering, detalj) kommer från komponentbiblioteket android-ui 0.4.0 i stället för egna kopior (#131), sedan höjt till android-ui 0.5.0 (#133). Synligt: panelernas knapprad ("Klar", "Lägg till") står fast i botten ovanför tangentbordet (NFR-21); i formulären hamnar fältet man skriver i ovanför tangentbordet (NFR-2); den hopfällbara gruppen Dolda har en högre rubrik som läses som knapp och en fjädrande pil (NFR-1); emojivalet markerar den valda med samma ring som färgvalet (PER-2). |
| 0.6.1 | Komponentbiblioteket android-ui höjt till 0.9.2 (#141), med bibliotekets rättningar: Ångra får sina 5 sekunder från att meddelandet syns (NFR-3); formulärets meny visas först när uppgifterna är lästa (NFR-2); "Försök igen" under en pågående läsning visar inte läsfel; samma utseende som förut. Inställningar → Data & backup säger att en krypterad backup tas vid behov i stället för varje vecka, och backupen kan inte laddas upp som artifact om repot är publikt (#140, BCK-2, SET-5). |
| 0.6.2 | Nytt kodpaket `se.kodhast.reseapoteket` och android-ui 1.0.0 från Kodhast. Inget nytt för användaren: appens id är detsamma, så appen uppdateras ovanpå den gamla och ikonen ligger kvar. Påminnelser och "Senare" från före uppdateringen fungerar som förut (#156). Länkarna till källkoden och releaserna i Inställningar pekar på Kodhast/ReseApoteket. |
| 0.7.0 | Kodhäst-igenkänningen (#155, NFR-22): signaturen "En kodhäst-app" under versionen i Inställningar, två prickar i appikonen, ordmärket på startskärmen (Android 12+), hästen i tomma lägen och på inloggningen, och två hoppande prickar som laddning – i appens egna färger. android-ui 1.1.0. |
| 0.7.1 | Inloggningen visar resväskan igen i stället för Kodhästs häst (NFR-22). |
| 0.8.0 | **Djup och tryckkänsla** (NFR-23, android-ui 1.4.1): knappar, kort, valda chips och flikar, kryss, stegare, växlar, fältet i fokus, meddelanden, menyer och dialoger får en hårfin kant, ljuskant, svagt skimmer och mjuk koppartonad skugga (i mörkt bär den ljusa kanten djupet), och knappar sjunker in när de trycks. Färgerna är desamma. |
| 0.8.1 | Uppdaterad läkemedelslista (16 nov 2026). Listskriptet hittar Läkemedelsverkets fil även när sidan inte längre länkar till den (#167). |
| 0.9.0 | **Kodhästs sidhuvud och fot** (#169, android-ui 1.8.1): tre flikar – Resor, Personer och **Gemensamt** (hette Familjeartiklar) – och en plusknapp i verktygsraden med Ny resa, Ny person och Ny gemensam sak; listornas egna "Lägg till" är borta (NAV-1, NAV-6). Kontots avatar i sidhuvudet visar profilfotot (sparat på enheten) och en grön prick när appen är ansluten, och öppnar Inställningar (NAV-4, NAV-5, AUTH-5). Synken visas av prickarna i sidhuvudet i stället för "Väntar på synk" (NFR-6). Persondetaljens Recept och Kosttillskott är hopfällbara kort med en rund plusknapp i rubriken (PER-4). |
| 0.9.1 | Plusknappen i verktygsraden är blå (appens accentfärg) i stället för gråbrun, så att den skiljer sig från den valda fliken (NAV-6, android-ui 1.9.0). |
| 0.10.0 | **Packlistan med plus i sektionerna** (#172, android-ui 1.10.0): Mediciner, Kosttillskott, Övrigt och På resedagen är hopfällbara kort, med plus i rubriken på de tre första; arket frågar inte var, och Lista finns bara i Övrigt. Räkna om, Dölj packade och Visa dolda (N)/Göm dolda ligger i ⋮; dolda syns bara när de visas. Hopfällt läge och Visa dolda står kvar under appsessionen. Tom packlista visar sektionerna. Rubriker bryts mellan ord på två rader (PAK-1, PAK-4, PAK-7, NFR-1). |
| 0.11.0 | **Gemensamt med plus i kategorierna** (#173): Krämer & salvor, Hygien (ny) och Övrigt som hopfällbara kort med plus; plus öppnar "Ny gemensam sak" med kategorin vald. Plåster & förband och Verktyg är borttagna och visas under Övrigt. Exemplen är Solkräm, Tandkräm och Febertermometer. Hopfällt läge står kvar under appsessionen (FAM-1, FAM-2, FAM-4). Uppdaterad läkemedelslista (2026-11-18). |
| 0.11.1 | Intern: datumformat, skrivfel och delade flöden kommer från komponentbiblioteket android-ui 1.11.0 i stället för egna kopior, och personchipet bygger på bibliotekets valchip (#177, del 1). Enda synliga skillnaden: ett valt personchip får samma djup (skugga och skimmer) som appens andra valda chips (NFR-23). |
| 0.11.2 | Intern: navigationsramen (flikarnas back stackar, skärmbytena, ramen runt skärmarna och synkläget) kommer från komponentbiblioteket android-ui 1.12.0 (`ui-navigation`) i stället för en egen kopia (#177, del 2). Ingen synlig ändring. |
| 0.11.3 | Intern: inloggningen, "Uppdatera appen" och ramen som väljer mellan dem och appen kommer från komponentbiblioteket android-ui 1.13.0 i stället för egna kopior (#177, del 3). Ingen synlig ändring. |
| 0.12.0 | **Inställningarna från komponentbiblioteket** (#177, del 4, android-ui 1.16.1): kontoraden, Logga ut och Om-kortet är bibliotekets. Logga ut har utloggningsikonen och frågar likadant som i de andra apparna, med en vanlig knapp i appens färg i stället för röd. "Notiser är avstängda" är en banner ovanför Påminnelser, och hela bannern öppnar notisinställningarna (SET-4, PÅM-7). |
| 0.13.0 | **Packprogressen från komponentbiblioteket** (#177, del 5, android-ui 1.16.1: `AppProgress`) i den gemensamma formen (Mats val A): "9 av 14 packat" ovanför ett slätt spår i stället för vågen, det stora talet och resväskan; när allt är packat "14 av 14 · allt packat" med spåret i grönt, och kortet byter inte längre till grönt (konfettin är kvar). Resans rad i Resor har samma slätta spår med "4 / 10". |
| 0.13.1 | Intern: komponentgalleriet (debug) är bibliotekets `ComponentGallery` från android-ui 1.18.0 med ReseApotekets egna sektioner – personerna, doseringen och packningen – efter bibliotekets (#177, del 6). Ingen ändring för användaren. |
| 0.14.0 | **Samma utseende som Dagboken** (#184, android-ui 3.0.0): anteckningsfältet för recept och familjeartiklar är ett hopfällt kort; veckodagarna visas som "tors" (var "tor"); korthörnen är 22 dp (var 28); kalenderns valda dag, plusknappen och dess meny, flikar, segment, bottenark, pills och reglage har djup och krymper när de trycks; plusmenyns Stäng-knapp är blå. Intern: doserings- och mängdreglernas typer är `ChoiceChips`, stegarna `QuantityStepper`, förhandsvisningen `ValueTile`, Inställningarna bibliotekets sida och kort. |
| 0.15.0 | Versionen står litet efter appnamnet i flikarnas sidhuvud (NAV-4), som i de andra Kodhäst-apparna (android-ui #95). android-ui 3.0.0 → 3.3.0. |
| 0.16.0 | **Kontomenyn under avataren** (android-ui 3.8.0, samma i alla Kodhäst-appar): konto, Inställningar, Om ReseApoteket och Logga ut i en meny som fälls ut under avataren; Komponentgalleriet i debug-bygget. Inställningarna har inte längre kontokortet, Om-kortet eller Komponenter – Om är en egen vy (NAV-5, SET-4, SET-6). Oskärpa bakom dialoger och i sidhuvudet är på som standard i biblioteket. android-ui 3.3.0 → 3.8.0. |
| 0.19.0 | **Ny version finns** (NAV-7): en prick efter versionen i sidhuvudet när en nyare release finns, "Ny version X finns" under Om i kontomenyn och Hämta i Om. android-ui 3.12.0 → 3.14.0 (3.13.0: `SwipeToDelete` med frågan inbyggd, inget synligt ändrat). |
| 0.19.2 | **Pluppen på avataren** betyder inloggad och ansluten och är samma gröna i alla Kodhäst-appar, inte längre appens egen olivgröna; utan nät en grå ihålig ring, utloggad ingen plupp (NAV-5). **Ikonerna** kommer från android-ui:s gemensamma Lucide-uppsättning; appens 25 egna kopior är borta, bara domänikonerna (kräm, hygien, appikonen) är kvar (#208). android-ui 4.0.0 → 5.4.0. |
| 0.19.3 | Svepet Dölj i packlistan visar det överstrukna ögat i stället för arkivet (android-ui #140); personsidans svep på recept och kosttillskott använder bibliotekets `SwipeToDelete(delete)` med frågan inbyggd (inget synligt ändrat). |
| 0.20.0 | **Snackbar vid ny version** (android-ui #142): när en nyare release finns visar appen en snackbar "Ny version X finns" med åtgärden **Hämta**, en gång per version (NAV-7). android-ui 5.4.0 → 5.6.0. |
| 0.20.1 | **Lika kort överallt** (android-ui #145, 5.7.0): 16 dp mellan kort och grupper, radhörn 10 inuti kort; inställningarnas grupper är `SettingsGroup`. android-ui 5.6.0 → 5.7.0. |
| 0.20.2 | **android-ui 5.7.0 → 5.13.0** (#155, #156): långa meddelanden i bekräftelsedialoger rullar i stället för att klippas, och `StatPill` kortar ett långt värde med "…". Inga beteendeändringar i appen. |
| 0.19.1 | **En primär knapp per vy** (android-ui 4.0.0, D-3): packlistans ark och påminnelsearket behåller sina fyllda knappar uttryckligen; Hämta i Om blir tonad. Inga beteendeändringar. android-ui 3.14.0 → 4.0.0. |
| 0.18.3 | **android-ui 3.12.0**: tidsväljarens rullhjul visar talen i appens typsnitt med tabulära siffror och i storlekar som får plats (45 sp i mitten, 32 sp ovanför och under), och rubriken "Välj tid" har samma stil som övriga dialoger. Inga beteendeändringar. android-ui 3.11.1 → 3.12.0. |
| 0.18.2 | **android-ui 3.11.1**: mildare oskärpa under sidhuvudet (8 dp som tonar ut över 24 dp i stället för 16 dp över 32 dp), så raden under sidhuvudet går att läsa. Inga beteendeändringar. android-ui 3.11.0 → 3.11.1. |
| 0.18.1 | **android-ui 3.11.0**: menyer, dialoger och väljare får kant och tonad skugga som snackbaren; dialogerna blir 56 dp smalare. Inga beteendeändringar. android-ui 3.10.0 → 3.11.0. |
| 0.18.0 | **Mängden som segmentval** (android-ui #98): familjeartikelns mängdregel (Fast antal · Per resenär · Per N dagar) väljs med segmentval efter textens bredd i stället för chips, så att det valda inte klipps (FAM-3). android-ui 3.9.0 → 3.10.0. |
| 0.17.0 | **Samma radering överallt** (android-ui #118): ett recept eller kosttillskott raderas också med svep åt vänster på raden i persondetaljen – raden fjädrar tillbaka och samma dialog som formulärets Radera frågar (REC-5). android-ui 3.8.0 → 3.9.0. |
