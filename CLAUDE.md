# ReseApoteket – projektets grundregler

> Packförslag för mediciner, kosttillskott och apoteksvaror inför resa.
> Android/Kotlin · Compose (Material 3 Expressive) · Navigation 3 · MVVM · Hilt · Firestore · Firebase Auth.
> Kravspecifikation: [KRAVLISTA.md](KRAVLISTA.md) · Arkitektur: [ARKITEKTUR.md](ARKITEKTUR.md) (ADR-001, väg C)

Filen gäller vid varje ändring. Detaljerna står i skills i `.claude/skills/` (i projekttrådar
`<namn>`, eller `ReseApoteket:<namn>` vid krock med ett annat repo) och i pluginen `android:`.

**Svarslängd:** håll chattsvar minimala – inga sammanfattningar, ingen upprepning av vad som gjordes, inga rubriker/listor om inte nödvändigt. Kod, commits och PR-beskrivningar skrivs normalt.

**Plan före kod bara för större ändringar** (nytt beteende, flera lager, datamodell, vägval): plan i
ett issue och Mats ok ("kör" eller `plan-godkänd`). Små fixar och dokument direkt till PR med raden
`Liten ändring: <varför>`. Osäker → större. Skill `android:arbetsregler`.

**Modellval:** skill `android:ai-model-choice` (enda källan).

## De fem icke-förhandlingsbara reglerna

Gå igenom alla fem innan arbetet är klart.

1. **Datasäkerhet – export/import får aldrig tappa data.** Allt i Firestore överlever en
   `tools/db export → import`-rundtur; appen tolererar okända fält och äldre `schemaVersion`. Nytt
   fält eller ny samling → default i `:core`-modellen, tolerant `DocCodec`, `firestore.rules`,
   `tools/db/lib/collections.mjs` och rundturstest i samma ändring. Skill **data-safety-backup**.
2. **Tester på alla nivåer.** `:core`, ViewModel (Fake + Turbine), Robolectric, Roborazzi, rules
   och rundtur mot emulatorn. Tester tas aldrig bort för att bli gröna; flaky tester är buggar.
   Skill **testing-strategy**.
3. **Kraven hålls aktuella.** Synligt beteende ändrat → [KRAVLISTA.md](KRAVLISTA.md) i samma PR
   (nytt ID, ändrat behåller sitt, borttaget stryks). Skill **requirements-kravlista**.
4. **Enhetligt och utan dubbelkod.** Varje elementtyp har exakt en komponent, varje
   interaktionsmönster finns en gång, ingen kopierad logik i något lager – inte heller i tester,
   byggfiler, CI-flöden och `tools/db`. Komposition (hjälpklasser, extensions, parametrar) före djupa
   basklasser. Feature-kod anropar aldrig
   Material 3 direkt och hårdkodar aldrig utseende; temat och android-ui ger färg, form, typografi och
   `Spacing`. Behövs en variant: en parameter vars default bevarar dagens utseende, aldrig en kopia.
   `UiConsistencyTest` och `cpdCheck` fäller bygget; undantag bara i `ui-allowlist.txt` med
   motivering och Mats ok. Tabellerna: skills **shared-ui-components**, **ui-style**,
   **firestore-data-layer**.
5. **CI-budget.** En PR kostar högst ~8 Actions-minuter, plus instrumenttesterna när PR:en rör koden
   de testar. Tester körs bara när deras kod ändrats. Inget lint eller release-bygge i PR-flödet utan
   beslut. Skill **ci-budget** (enda källan för vad som körs när).

## Mockup före ny GUI

Ny skärm, ny delad komponent eller tydligt ändrat utseende → mockup först och Mats ok innan kod.
Länken under **Design** i issuet, Roborazzi-skärmdumpar bredvid i PR:en. Skills **android:mockup**
och **android-projekt** (mallens länk, data).

## Innan du skriver ny kod

1. **Sök efter befintligt mönster** i `ui/components/`, `ui/common/`, `data/common/`,
   `data/firestore/` och `core/` – finns det, använd det.
2. **Följ arkitekturen:** MVVM, `StateFlow<UiState>`, sealed events, repository som enda sanning,
   Hilt, fel mappas i datalagret.
3. **Svenska** i allt användarvänt (`strings.xml`); kod och identifierare på engelska;
   commit-meddelanden får vara svenska.
4. **Integritet:** recept är hälsodata. Logga aldrig innehåll eller PII, checka aldrig in nycklar.
   Skill **data-privacy-security**.

## Innan du är klar

De fem reglerna och mockupen gås igenom; agenten `android:granskare` och `/code-review` körs på
diffen och igen på rättningarna (skill **android:arbetsflode** → Granska i rundor).

## PR-flöde

Stommen står i **android:arbetsflode**, Android-delen i **android:implement-issue**. PR:er mot
`master`, en i taget. En PR som ändrar appens beteende höjer versionen (`version.properties`,
README:s versionshistorik; **android:release** → Versionshöjning). Release bara på uttrycklig begäran.

## Bygg & test

```bash
./gradlew :core:test                    # domän, codecs, motor (sekunder, ingen Android SDK)
./gradlew :app:testDebugUnitTest        # ViewModel, Robolectric-UI, UiConsistencyTest
./gradlew :app:verifyRoborazziDebug     # jämför skärmdumpar mot referenser
./gradlew :app:recordRoborazziDebug     # spela in referenser (bara vid avsiktlig designändring)
./gradlew cpdCheck                      # copy-paste-detektor
./gradlew spotlessApply                 # kodstil, före push – inte i CI
./gradlew :app:compileDebugKotlin       # kompilera
node tools/db/stats.mjs                 # databasöversikt (kräver FIREBASE_SERVICE_ACCOUNT)
node tools/db/query.mjs persons         # läs en samling
```

Kör det du ändrat lokalt före varje push.

## Arkitektur i korthet

```
Compose → ViewModel (StateFlow<UiState>) → Repository → FirestoreCollection<T> → Firestore (offline-cache)
                                                         ↑ DocCodec<T> i :core
```

`:core` är ren Kotlin/JVM (modeller, codecs, `PackingEngine`); `:app` är appen. Paketträd, dataflöde
och datamodell: [ARKITEKTUR.md](ARKITEKTUR.md) (enda källan).

## Databasen

Läs med `tools/db` (skill **db-access**, agent **reseapoteket-db-inspektor**). Kräver
`FIREBASE_SERVICE_ACCOUNT` i miljön – be aldrig Mats klistra in en nyckel. Skrivningar bara på
uttrycklig begäran.

## Agenter och skills

Listade med när de används i [.claude/README.md](.claude/README.md). Agenterna svarar bara med
kortrapporten i sin fil.

**Lång session:** vid komprimering behålls ändrade filer, issue- och PR-nummer, körda
testkommandon med resultat och öppna ❌ från granskningen.
