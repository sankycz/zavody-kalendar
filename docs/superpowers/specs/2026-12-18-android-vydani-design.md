# Android: první vydání APK a registrace u Googlu

Schváleno majitelem 18. 12. 2026.

## Proč
Appka Závody aut pro Android (krok 1 v `android/`) má jít k lidem jako podepsané APK z webu, stejně jako Klidná faktura a Football Diary. Google od roku 2027 vyžaduje ověřeného vývojáře i u APK mimo Google Play, takže balíček `cz.zavodyaut.app` se musí zaregistrovat v Play Console s naším podpisovým klíčem.

## Cíle
- Podepsané APK 1.0 (versionCode 10) ke stažení na `https://www.zavody-aut.cz/android`.
- Otisk certifikátu na stránce `/android`, v `assetlinks.json` (App Links) a v `web/src/apps.ts`.
- Appka založená v Play Console (účet „Ing. Jakub Sankot“), Play App Signing s naším klíčem (PEPK), jedno vydání v interním testování.

## Mimo rozsah
- Veřejné vydání v Google Play (záznam v obchodu, formuláře).
- Úvodní stránka appky (samostatný úkol hned potom).
- Kroky 2–4 appky (offline mapa, Živě ze závodu, widget).

## Nesmí se stát
- Ztráta klíče nebo hesla (bez něj nejde vydat aktualizaci). Heslo nikdy do repozitáře, konverzace ani paměti.
- Stránka `/android` slibuje funkce, které APK nemá.

## Postupy
1. **Jako Klidná faktura (zvoleno):** APK v R2 na našem webu, appka v Play Console jen kvůli registraci a interním testům, náš vlastní klíč v Play App Signing, takže APK z webu i z Play se navzájem aktualizují.
2. Jen APK bez Play Console: na certifikovaných telefonech přestane od roku 2027 jít nainstalovat. Nevyhovuje.
3. Rovnou veřejně na Google Play: majitel to teď nechce.

## Jak
- Klíč: `scripts/android-release.sh --create-key` → `~/zavody-kalendar-keys/zavodyaut-release.jks`, heslo v Klíčence (`zavodyaut-release-keystore`), záloha .jks na iCloud Drive (jako Football Diary).
- Build: `scripts/android-release.sh`, ověření podpisu, test v emulátoru `Medium_Phone_API_37.0`, pak `--upload` do R2.
- Vyplnit `ANDROID_CERT_SHA256` (`wrangler.jsonc`), verzi a otisk v `web/public/android.html`, `ANDROID_RELEASE` v `web/src/apps.ts`; seznam funkcí na `/android` srovnat s tím, co krok 1 opravdu umí. `npm test`, `npm run typecheck`, PR, po sloučení `npm run deploy`.
- Play Console klikání dělá majitel podle připraveného návodu; já připravím AAB (`./gradlew bundleRelease`) a zašifrovaný klíč z PEPK.

## Na builderovi
Velikost APK, přesné znění popisu funkcí na `/android`, záznam v `docs/ANDROID.md`.
