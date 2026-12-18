# CLAUDE.md — Kalendář závodů aut v ČR

Kompletní zadání je v `docs/SPEC.md`. Čti ho před každou změnou.

## Nemenná pravidla
- Jen automobilové disciplíny, žádné moto. Bez uživatelských účtů, výsledků, přihlášek a notifikací ve v1. Výsledky nestahujeme ani neukládáme; v živém přehledu („Živě ze závodu“) jen odkaz na výsledkový servis nebo web pořadatele.
- Extrakce dat přes LLM s pevným JSON schématem, žádné ruční parsery pro jednotlivé weby. Backend podle env `EXTRACTOR`: `workers-ai` (výchozí, Cloudflare Workers AI, model z `WORKERS_AI_MODEL`) nebo `claude` (Claude API, model z `CLAUDE_MODEL`). Oba jdou přes `src/pipeline/llm.ts`.
- `ANTHROPIC_API_KEY` (jen pro `EXTRACTOR=claude`) jen ve Worker secrets, nikdy ve frontendu.
- Výstup modelu validuj zod; nevalidní položky zaloguj a přeskoč.
- Dedupe: normalizované místo + datum začátku + disciplína. Při konfliktu vyhrává Autoklub ČR. Zmizelé závody nemazat.
- Geokódování přes Open-Meteo Geocoding API (Nominatim má v robots.txt zakázané `/search`), max. 1 req/s, cache v `locations`. Scraping: robots.txt, vlastní User-Agent s kontaktem, max. 1 req / pár sekund na doménu.
- Neukládat osobní údaje jezdců (Edda Cup seznamy jezdců nestahovat).
- URL zdrojů podle sezóny v tabulce `sources`, nový rok bez změny kódu.
- Vše na Cloudflare: D1 (`zavody-kalendar`, binding `DB`, `wrangler.jsonc`), jeden Worker = stahování (Cron Trigger) + read-only API `/api/*` + frontend jako static assets (`dist/`, build z `web/`).
- Schéma měň jen novou migrací v `migrations/NNNN_*.sql` (`wrangler d1 migrations apply`), aplikované migrace neupravuj. Data jako ISO text `YYYY-MM-DD`.
- D1 není veřejná: frontend jen přes read-only API, zapisuje jen ingest Worker; admin endpoint chráněný tokenem ze secrets.
- Frontend: Vite + React + TypeScript strict + Tailwind + MapLibre GL (vektorové dlaždice OpenFreeMap, `web/src/basemap.ts`). Česky, mobile-first, světlý/tmavý režim, filtry v URL.
- Pro každý zdroj fixture v `fixtures/` a test normalizace + deduplikace bez volání API.
- iOS / iPadOS / Mac appka: nativní SwiftUI v `ios/` (Xcode projekt `ios/ZavodyAut.xcodeproj` se synchronizovanou složkou `ios/ZavodyAut/`, Bundle ID `cz.zavodyaut.app`), čte jen read-only API. Viz `docs/IOS.md`. Změna tvaru odpovědi API smí jen přidávat pole (vydané verze appky). Nové animace jen v appce, web se kvůli nim nemění.
- Android appka: nativní Kotlin + Jetpack Compose v `android/` (Application ID `cz.zavodyaut.app`), čte jen read-only API, APK ke stažení z webu (`/android`, R2). Viz `docs/ANDROID.md`. Podpisový klíč nikdy do repozitáře.

## Příkazy
`npm test` (vitest, D1 nahrazená node:sqlite nad `migrations/`), `npm run typecheck`, `npm run build`, `npm run deploy`, `npm run fixtures:fetch`. Před commitem musí projít test i typecheck.

## Postup
Pracuj po krocích z `docs/SPEC.md` („Pořadí práce“). Po každém kroku se zastav a ukaž výsledek.
