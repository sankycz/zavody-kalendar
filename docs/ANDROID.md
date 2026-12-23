# Android aplikace

## Appka

Nativní Kotlin + Jetpack Compose v `android/` (Gradle projekt, otevřít v Android Studiu). Protějšek iOS appky v `ios/`: stejné Bundle/Application ID `cz.zavodyaut.app`, čte jen read-only API `https://www.zavody-aut.cz/api/*`. Změna tvaru odpovědi API smí jen přidávat pole.

### Struktura (`android/app/src/main/java/cz/zavodyaut/app/`)

- `model/`: datové třídy API (kotlinx.serialization, snake_case, neznámé hodnoty výčtů spadnou na výchozí), české formátování dat (`Fmt.kt`, pásmo Europe/Prague), barvy a ikony disciplín (`Labels.kt`), filtry, hledání bez diakritiky, oblíbené, vzdálenost, parsování odkazů (`Filtering.kt`).
- `data/`: `Api.kt` (OkHttp; úspěšná odpověď se uloží do `filesDir/api/`, bez sítě se použije uložená kopie), `AppModel.kt` (ViewModel, stav, nastavení v SharedPreferences), `Device.kt` (stav sítě, poloha, otevírání webu v Custom Tab, navigace, kalendář, sdílení).
- `ui/`: seznam (mřížka na tabletu), mapa (MapLibre + OpenFreeMap, pás karet jako v iOS: swipe přeletí na závod, v tmavém režimu volba „Jas mapy“), detail se swipem mezi závody, filtry, oblíbené. Na širokém displeji NavigationRail místo spodní lišty.
- Odkazy: App Links `https://www.zavody-aut.cz/zavod/<id>` (ověření přes `assetlinks.json`, viz níže) a schéma `zavodyaut://zavod/<id>` pro budoucí widget.
- Oprávnění: internet, stav sítě, přibližná poloha (jen pro „Nejblíž mně“, ptá se až při použití). Kalendář přes `ACTION_INSERT`, bez oprávnění.

### Build

Potřeba JDK 17+ (doporučeno 21) a Android SDK s platformou 37.1 (`ANDROID_HOME` nebo `android/local.properties` se `sdk.dir`).

```bash
cd android && ./gradlew testDebugUnitTest assembleDebug
```

Debug APK: `android/app/build/outputs/apk/debug/app-debug.apk` (`adb install -r …`). Release APK obsahuje jen ARM knihovny (telefony), debug i x86 pro emulátor.

### Podpis a vydání

Klíč ani heslo nejsou v repozitáři. Gradle je čte z proměnných `ZA_KEYSTORE_PATH`, `ZA_KEYSTORE_PASSWORD`, `ZA_KEY_ALIAS` (výchozí `zavodyaut`); bez nich vznikne nepodepsané APK. Na Macu to obstará skript:

```bash
scripts/android-release.sh --create-key
```

Jednou: vytvoří `~/zavody-kalendar-keys/zavodyaut-release.jks`, heslo uloží do Klíčenky a vypíše otisk SHA-256 (ten patří do `ANDROID_CERT_SHA256`). **Klíč zálohujte**, bez něj nejde vydat aktualizaci (Android odmítne APK s jiným podpisem).

```bash
scripts/android-release.sh --upload
```

Build podepsaného APK, kontrola podpisu a nahrání do R2. Před každým vydáním zvýšit `versionCode` (a `versionName`) v `android/app/build.gradle.kts`.

### Kroky

1. ✅ Seznam, hledání, filtry, detail, mapa, oblíbené, Nejblíž mně, kalendář, navigace, sdílení, App Links, offline cache odpovědí API.
2. Offline mapa a dokumenty uzavírek.
3. Živě ze závodu (počasí Open-Meteo, radar RainViewer, odkaz na výsledkový servis).
4. Widget na plochu, případně Google Play (App Bundle).

### Klíč a vydané verze

- Podpisový klíč: `~/zavody-kalendar-keys/zavodyaut-release.jks` (alias `zavodyaut`, platnost 100 let), heslo v Klíčence (`zavodyaut-release-keystore`, účet `zavodyaut-android`). Záloha .jks na iCloud Drive ve složce „Zavody aut - podpisovy klic Android“ (s README, bez hesla). Heslo nikdy do repozitáře.
- Otisk SHA-256 (veřejný): `89:08:C5:25:C9:E3:AB:19:C2:2E:87:AE:C1:78:7E:A9:8B:F9:CF:4C:2B:8A:7D:98:8F:75:A5:9C:0B:2E:75:D2`.
- **1.0** (versionCode 10), 18. 12. 2026: první APK na webu, 24 MB.
- **1.2** (versionCode 12), 19. 12. 2026: mapa s pásem karet a přeletem na závod, volba jasu mapy v tmavém režimu.
- **1.2.1** (versionCode 13), 19. 12. 2026: oprava čitelnosti seznamu v tmavém režimu, bez oprávnění k přesné poloze (přidávala ho MapLibre), odkaz „Soukromí a podpora“ ve filtrech.

### Ověření vývojáře u Googlu

Google zavádí povinné ověření vývojáře i pro APK mimo Google Play (celosvětově od roku 2027). Balíček `cz.zavodyaut.app` se proto registruje v Google Play Console, ve stejném účtu jako Football Diary a Klidná faktura („Ing. Jakub Sankot“), s naším klíčem v Play App Signing (nahraný přes PEPK). APK z webu a verze z Play se pak navzájem aktualizují. AAB pro Play se staví přes `./gradlew bundleRelease` se stejnými proměnnými jako release APK. Do registrace Play Protect při instalaci varuje, že aplikaci nezná.

**Stav 18. 12. 2026:** appka „Závody aut“ (`cz.zavodyaut.app`) založená v Play Console (ID aplikace 4973690233577327876), čeština, zdarma, automatická ochrana proti instalaci mimo Play vypnutá. Google při založení vygeneroval vlastní klíč (`5A:A9:…`), ten byl před prvním vydáním nahrazen naším přes PEPK; Play App Signing i klíč pro nahrávání mají otisk `89:08:C5:…:75:D2` (stejný jako APK na webu). Interní testování: vydání 10 (1.0), seznam testerů „Interní testeři“. Podklady (AAB, `pepk.jar`, šifrovací klíč Google, zašifrovaný klíč) jsou v `~/zavody-kalendar-keys/play/`. AAB má přes 10 MB, do Play Console ho nahrává člověk přetažením.

**Stav 19. 12. 2026:** 1.2.1 (13) je v interním testování a podaná ke kontrole pro veřejné vydání (Česko a Slovensko, řízené publikování vypnuté, po schválení se zveřejní sama). Formuláře v Obsahu aplikace i záznam v obchodu jsou vyplněné, grafika je v `marketing/play/`.

## Web a stahování

**Od 23. 12. 2026 se APK z webu nestahuje.** Aplikace je na Google Play, stránka `/android` vede tam a `/download/zavody-aut.apk` na ni přesměrovává. Soubor v R2 zůstává. Popis stahování a nahrávání APK níže je historický.

### Stránka `/android`

- Statická stránka `web/public/android.html` (servíruje se na `/android`, styl jako `/soukromi.html`): co appka umí, tlačítko ke stažení, postup instalace APK mimo Google Play, otisk certifikátu, odkaz na soukromí a na iPhone.
- Stránka sama pošle `HEAD /download/zavody-aut.apk`: při 200 ukáže tlačítko „Stáhnout APK“ s velikostí z `Content-Length`, jinak „Připravujeme, brzy ke stažení“. Po nahrání APK do R2 se tedy stránka přepne sama, bez buildu.
- Verze a otisk SHA-256 jsou v HTML jako ručně vyplňované hodnoty (komentáře `RELEASE:`): `<dd id="apk-version">` a `<code id="apk-sha256">`. Prázdné = řádek s verzí se skryje, místo otisku „zveřejníme s první verzí“.
- Odkaz ze SPA: blok „Aplikace“ v patičce (`web/src/AppBadges.tsx`). Odkaz na `/android` má `data-native`, aby ho router (`web/src/router.ts`) nechal na prohlížeči. Service worker (`web/sw/sw.ts`) `/download/*` nechává jít rovnou na síť.

### Konfigurace vydání: `web/src/apps.ts`

- `ANDROID_RELEASE`: `{ version, versionCode, sizeLabel, url, certSha256 }`, `null` = ještě nevydáno. `versionCode` = `versionCode` vydaného APK.

### Upozornění na novou verzi v appce

Appka po načtení závodů zavolá `GET /api/app/android` (`{ version, version_code, page }` z `ANDROID_RELEASE`, cache 1 h). Když je `version_code` vyšší než její vlastní, ukáže nahoře proužek „Je nová verze X – Stáhnout“ (otevře `/android`). Křížek ho skryje do další verze. Appka nainstalovaná z Google Play proužek neukazuje (aktualizuje ji Play). Bez oprávnění a bez běhu na pozadí, žádná systémová notifikace. Proto **při vydání nejdřív nahrát APK do R2, pak změnit `ANDROID_RELEASE` a nasadit web**, jinak by proužek vedl na starou verzi.
- `IOS_APP_STORE_URL`: odkaz do App Storu, `null` = odznak „iPhone a iPad · brzy v App Storu“ bez odkazu.

### Stažení APK: `/download/<name>.apk`

- Route ve Workeru (`src/downloads.ts`), `GET` i `HEAD`, jen názvy `^[a-z0-9-]+\.apk$`. Soubor z R2 bucketu `zavody-kalendar-downloads` (binding `DOWNLOADS`), `Content-Type: application/vnd.android.package-archive`, `Content-Disposition: attachment`, `Content-Length`, `ETag`, `Cache-Control: public, max-age=14400`. Bez bindingu nebo souboru 404.
- `/download/*` je v `run_worker_first` (`wrangler.jsonc`).
- Adresa ke stažení: `https://www.zavody-aut.cz/download/zavody-aut.apk`.

Bucket a binding `DOWNLOADS` ve `wrangler.jsonc` už existují (založeno 18. 12. 2026). Pro nový účet by se bucket zakládal takto:

```bash
npx wrangler r2 bucket create zavody-kalendar-downloads
```

```jsonc
"r2_buckets": [{ "binding": "DOWNLOADS", "bucket_name": "zavody-kalendar-downloads" }]
```

Nahrání nové verze (přepíše předchozí, stejný název souboru):

```bash
npx wrangler r2 object put zavody-kalendar-downloads/zavody-aut.apk --file <apk> --content-type application/vnd.android.package-archive --remote
```

Prohlížeče a CDN mohou mít starou verzi v cache až 4 hodiny (`max-age=14400`).

### Android App Links: `/.well-known/assetlinks.json`

- Worker servíruje Digital Asset Links (`src/appLinks.ts`) vedle `apple-app-site-association`: na všech adresách (i holá doména a workers.dev), bez přesměrování, `Cache-Control: public, max-age=3600`.
- Balíček `cz.zavodyaut.app`, relace `delegate_permission/common.handle_all_urls`. Odkazy `/zavod/*` otevře nainstalovaná appka (filtr cest je v manifestu appky).
- Otisky certifikátu z proměnné `ANDROID_CERT_SHA256` ve `vars` v `wrangler.jsonc`: SHA-256 podpisového certifikátu, velká písmena s dvojtečkami (`AB:CD:…`), víc otisků oddělit čárkou. Neplatné hodnoty se vynechají. Prázdná = `[]` (žádná appka není ověřená).
- Otisk zjistíte příkazem `keytool -list -v -keystore <keystore> -alias <alias>` nebo `apksigner verify --print-certs <apk>`.

### Při vydání verze

1. Nahrát APK do R2 (příkaz výše).
2. Při prvním vydání nebo změně klíče: `ANDROID_CERT_SHA256` ve `wrangler.jsonc` a `npm run deploy`.
3. Vyplnit verzi a otisk v `web/public/android.html` a `ANDROID_RELEASE` ve `web/src/apps.ts`, `npm run deploy`.
