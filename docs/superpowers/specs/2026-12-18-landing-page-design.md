# Landing page na www.zavody-aut.cz

Návrh z 18. 12. 2026, ke schválení majitelem.

## Proč
Závody aut jsou teď web, iPhone/iPad appka (čeká na App Store) a Android APK. Návštěvník, který přijde poprvé, má na první pohled pochopit, k čemu to je, a vybrat si: otevřít kalendář na webu, stáhnout appku pro Android, nebo appku pro iPhone. Pořadatelé mají vědět, jak nahlásit chybějící závod.

## Cíle
- Úvodní stránka na `/` ve stylu majitelova promptu: celoobrazovkové sekce střídané scrollem, objekt v pozadí, který se mezi sekcemi přesouvá a zvětšuje, tečky navigace vpravo, tenký proužek průběhu nahoře.
- Objektem v pozadí je **mapa Česka** (MapLibre, stejné dlaždice jako kalendář) se **skutečnými nadcházejícími závody** jako tečkami v barvách disciplín, ne zeměkoule z promptu.
- Kalendář se přestěhuje na `/kalendar`. Landing vidí návštěvník jen poprvé, potom jde `/` rovnou do kalendáře.
- Česky, mobile-first, světlý i tmavý režim, bez pohybu při `prefers-reduced-motion`.

## Mimo rozsah
- Registrace a účty (pravidlo v1 v CLAUDE.md platí). „Můj kalendář“ (odběr oblíbených do kalendáře) je samostatný další úkol.
- Změny v iOS a Android appce (čtou jen API a `/zavod/*`, landing se jich netýká).
- Knihovna shadcn, `tw-animate-css` a komponenta z promptu jako taková.

## Nesmí se stát
- Rozbité sdílené odkazy: `/?…` (filtry) a `/zavod/…` musí dál vést tam, kam vedly.
- Návštěvník, který landing už viděl, nebo web přidaný na plochu (PWA) uvízne na landingu místo kalendáře.
- Landing slibuje funkce, které appky nemají (např. widget nebo Živě ze závodu na Androidu).
- Pomalý první dojem: nadpis a tlačítka musí být vidět dřív, než se načte mapa.
- Text pro vyhledávače zmizí: Google i Seznam musí na `/` dostat popis appky a odkazy na závody.

## Postupy
- **A) Landing jako stránka v React appce (zvoleno majitelem).** Sdílí vzhled (tokeny v `web/src/index.css`, `glass`, `bg-racing`, Inter, tmavý režim), mapu (`web/src/maplibre.ts`) a data (`/api/events`). Plynulý přechod do kalendáře bez načítání. Mapa se načte líně, až po textu.
- B) Statická HTML stránka jako `/android`: rychlejší první načtení, ale druhá kopie vzhledu i mapy a horší animace. Zamítnuto.
- C) Komponenta z promptu doslova (shadcn, Globe): chybí `Globe`, cizí knihovna a druhý styl na webu. Zamítnuto.

## Rozhodnuto majitelem
- Landing na hlavní adrese `/`, kalendář na `/kalendar`.
- Landing jen při první návštěvě; po spuštění ho jednou uvidí i dosavadní uživatelé. Zpět na něj logo a odkaz „O aplikaci“.
- Pět sekcí včetně sekce pro pořadatele.
- Postup A.

## Návrh

### Adresy a přesměrování (web/src/router.ts, filters.ts, main.tsx)
- `/` = landing. `/kalendar` = dosavadní seznam (filtry v query stringu jako dnes, `listHref` vrací `/kalendar?…`).
- **Staré odkazy:** `/` s query stringem s filtry → Worker 301 na `/kalendar?<stejný query>` (viz SEO); klient pro jistotu (stránka z cache service workeru) udělá totéž přes `replaceState`. Výjimka: `/?uvod` (viz níže).
- **Kdo jde rovnou do kalendáře:** landing uvidí **každý jednou, i dosavadní uživatelé** (rozhodnutí majitele: po spuštění je to reklama na novou appku). Na `/` bez query klient (v `main.tsx`, před prvním renderem, synchronně) přesměruje `replaceState` na `/kalendar[?lastList]`, když v `prefs` je značka `landingSeen`, nebo když běží jako nainstalovaná PWA (`matchMedia('(display-mode: standalone)')` nebo `navigator.standalone`). Jinak zobrazí landing a hned nastaví `landingSeen`. Stávající `lastList` se na `/kalendar` obnovuje jako dnes na `/`.
- **Zpět na landing:** logo v hlavičce kalendáře vede na `/?uvod` (query `uvod` vynutí landing a neprovede přesměrování). Odkaz „O aplikaci“ v patičce kalendáře (u bloku Aplikace) taky na `/?uvod`.
- Všechna místa, která dnes vedou na `/` jako „na seznam“ (`App.tsx` logo a chybová hláška, `EventDetail.tsx` zpět, `Search.tsx`, statické stránky `android.html` a `soukromi.html` „Zpět na kalendář“), vedou na `/kalendar`.
- `manifest.webmanifest`: `start_url` → `/kalendar`.
- Service worker (`web/sw/sw.ts`): navigace na `/kalendar` i `/` dostanou stejný app shell (`/` z cache), offline tedy funguje obojí.

### SEO (src/index.ts, src/seo.ts, sitemap)
- Worker: `GET /` vloží do HTML text landingu (nadpis, popis, odkazy na web/Android/iPhone, sekce pro pořadatele) a `WebSite` + `MobileApplication`/`SoftwareApplication` strukturovaná data; canonical `/`.
- Worker: `GET /kalendar` dostane dosavadní `homeSeoHtml` (seznam nadcházejících závodů s odkazy), canonical `/kalendar`. `/kalendar` musí být v `run_worker_first` (jako `/`).
- `sitemap.xml`: přidat `/kalendar` (a `/android`, pokud tam není).
- `/` s query (staré odkazy): Worker vrátí 301 na `/kalendar?<query>`, aby roboti i lidé bez JS skončili správně (klientské přesměrování výše je pojistka pro cache/PWA).

### Landing (nový `web/src/Landing.tsx`, lazy import, mapa v `web/src/LandingMap.tsx`)
Pět sekcí, každá `min-h-svh`, obsah vlevo/na střed podle promptu, na mobilu text nahoře a mapa jako pozadí s průhledností, aby text byl čitelný (glass panel pod textem).

1. **Úvod** – „Všechny závody aut v Česku na jednom místě“. Pod tím živé číslo z API: „N nadcházejících závodů“ (z `/api/events` bez filtrů; při chybě/offline věta bez čísla). Tlačítka: **Otevřít kalendář** (primární, `/kalendar`), **Android** (`/android`, data-native), **iPhone a iPad** (podle `IOS_APP_STORE_URL`; `null` = neaktivní „brzy v App Storu“). Mapa: celé Česko.
2. **Co najdeš** – disciplíny jako čipy v barvách a ikonách appky (`web/src/labels.ts`): rally, vrchy, autokros, autoslalom, okruhy, drift, regularity, historická vozidla. Krátká věta o úrovních (MČR, pohár, regionální). Mapa: přiblížení na kraj s nejvíc nadcházejícími závody.
3. **Co appka umí** – karty: Filtry a hledání; Mapa a Nejblíž mně; Oblíbené; Navigace k trati a přidání do kalendáře; Bez signálu (naposledy načtený kalendář). Bez slibů nad rámec webu a Androidu 1.0 (widget a Živě ze závodu jen tam, kde opravdu jsou: Živě ze závodu má web; uvést jako webovou funkci nebo vynechat). Mapa: najede na nejbližší nadcházející závod **podle data** (ne podle polohy, landing se na polohu neptá) a zvýrazní ho.
4. **Stáhni si to** – tři karty: **Web** (hned v prohlížeči, lze přidat na plochu), **Android** (APK 1.0, velikost z `ANDROID_RELEASE`, odkaz na `/android` s návodem), **iPhone a iPad** (App Store / brzy). Mapa: tlumené pozadí na střed.
5. **Pro pořadatele** – „Chybí tu váš závod nebo je špatně termín? Ozvěte se“ + odkaz na jsvisuals.cz (stejný kontakt jako `/soukromi.html`). Pod tím drobná patička: soukromí, verze, „Robot Android je dílem Googlu (CC BY 3.0)“.

Ovládání podle promptu: tečky vpravo (od `sm`), štítek aktivní sekce, proužek průběhu nahoře (`bg-racing`). Aktivní sekce přes `IntersectionObserver` (ne výpočty v každém scrollu). Přesun mapy: CSS transform kontejneru mapy (posun + měřítko) s přechodem ~1,2 s, plus `map.easeTo` na cíl sekce; při `prefers-reduced-motion` mapa stojí a mění se bez animace.

Mapa: nesmí brát dotyky (posouvání stránky má přednost), `interactive: false`; tečky jako GeoJSON vrstva `circle` s barvou disciplíny; bez WebGL (createMap vrátí null) jen dekorativní gradient. Načíst až po prvním vykreslení textu (lazy import MapLibre).

### Co zůstává
- `Intro.tsx` (startovní světla) se na landingu nehraje, jen při otevření kalendáře jako dnes.
- `AppBadges` v patičce kalendáře zůstávají, přibude odkaz „O aplikaci“.

## Na builderovi
Přesné texty (v duchu výše, česky, bez marketingových frází), rozložení na tabletu a desktopu, cílové body mapy pro sekce, test přesměrování (`/`, `/?filtry`, `/?uvod`, PWA, `seenCalendar`) a SEO výstupu ve vitestu, kontrola v prohlížeči (mobil, desktop, světlý/tmavý, reduced motion) a screenshoty pro majitele.
