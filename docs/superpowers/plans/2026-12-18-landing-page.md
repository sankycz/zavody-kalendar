# Landing page Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** A landing page on `/` that explains Závody aut and offers the web, Android and iPhone versions. The calendar moves to `/kalendar`.

**Architecture:** The pure routing rules go in a new `src/shared/routes.ts`, used by both the Worker and the web app: which URL is the calendar, whether `/` should redirect, and which query strings are old filter links. The Worker does three things: a 301 from old `/?filters` links, landing SEO HTML on `/`, and the old list SEO on `/kalendar`. The web app does the same redirect synchronously in `main.tsx` before first render. It renders a lazily loaded `Landing` on `/`, with a MapLibre map of upcoming races behind five scroll sections.

**Tech Stack:** Vite + React 19 + TypeScript strict, Tailwind 4 (tokens in `web/src/index.css`), MapLibre GL (`web/src/maplibre.ts`), Cloudflare Worker (`src/index.ts`), vitest.

**Spec:** `docs/superpowers/specs/2026-12-18-landing-page-design.md`

## Global Constraints

- Czech copy throughout, mobile-first, light and dark theme. No movement under `prefers-reduced-motion: reduce`.
- Existing look only: tokens from `web/src/index.css` (`glass`, `glass-strong`, `bg-racing`, `text-muted`, `text-accent`) and Inter. No shadcn, no `tw-animate-css`, no new npm dependency.
- API responses unchanged (the iOS and Android apps read them). The apps' links (`/zavod/*`, `.well-known/*`) unchanged.
- `/zavod/<id>` and `/zavod/<id>/zive` keep working exactly as today.
- Promise only what web and Android 1.0 really do. iPhone is "brzy v App Storu" while `IOS_APP_STORE_URL` is `null` (`web/src/apps.ts`).
- Contact for organizers: `https://jsvisuals.cz` (the same as `/soukromi.html`).
- `npm test` and `npm run typecheck` pass before every commit. Commit with `git -c user.name=sankycz -c user.email=j.sankot@gmail.com commit`. Work on branch `landing-page`.

## Review Focus

1. **Tracking parameters on a bare home link** (`/?fbclid=…`, `/?utm_source=…`, `/?gclid=…`). These are a landing visit, not an old filter link. No 301, and the landing shows on a first visit. Covered by a test in Task 1.
2. **Installed PWA opened on `/`** (old installs have `start_url: "/"`). It goes straight to the calendar, even with `landingSeen` unset. Covered in Task 1.
3. **Offline on the landing.** The landing renders from the service-worker shell with no API. It shows the headline without a count, a fallback gradient instead of the map, and working buttons. Covered by the `landingStats([])` test in Task 4 and the browser check in Task 5.
4. **No WebGL** (`createMap` returns null). Decorative gradient only, sections still scroll. Checked in Task 5.
5. **`/?uvod` combined with filters** (`/?uvod&discipline=rally`). Forced landing wins, no 301. Covered in Task 1.

---

### Task 1: Shared routing rules and the calendar address

**Files:**
- Create: `src/shared/routes.ts`
- Modify: `web/src/filters.ts:66-69` (`listHref`)
- Modify: `web/src/prefs.ts` (`landingSeen`)
- Modify: `web/src/main.tsx:11-13`
- Modify: `web/src/App.tsx` (logo `href`, error link `href="/"`, `listHref(filters) !== "/"`), `web/src/EventDetail.tsx:284-306`, `web/src/Search.tsx` (only if it hard-codes `/`)
- Modify: `web/public/manifest.webmanifest` (`start_url`), `web/public/android.html` and `web/public/soukromi.html` ("Zpět na kalendář" links → `/kalendar`)
- Test: `test/routes.test.ts` (new), `test/web.test.ts` (update `listHref` expectations from `/?…` to `/kalendar?…`)

**Interfaces:**
- Produces, in `src/shared/routes.ts`:
  - `export const CALENDAR_PATH = "/kalendar"`
  - `export const LANDING_FORCE = "uvod"` (query key)
  - `export function isLegacyListQuery(search: URLSearchParams): boolean`. True when any key other than `uvod`, `fbclid`, `gclid`, `msclkid` or `utm_*` is present.
  - `export function legacyListRedirect(url: URL): string | null`. Returns `CALENDAR_PATH + url.search` when `url.pathname === "/"`, `!search.has("uvod")` and `isLegacyListQuery(search)`; otherwise null.
  - `export function entryRedirect(pathname: string, search: string, s: { landingSeen: boolean; standalone: boolean; lastList: string }): string | null`. The client-side decision for `/`:
    - legacy query → `/kalendar` + same search;
    - `uvod` present → null;
    - seen or standalone → `/kalendar` + (`?lastList` if non-empty);
    - else null.
    - `/kalendar` with an empty search and a non-empty `lastList` → `/kalendar?lastList`. This restores the last filters, as `main.tsx` does today on `/`, and covers the PWA's new `start_url`.
    - Any other pathname → null.
- Produces, in `web/src/prefs.ts`: `Prefs.landingSeen: boolean` (read defensively like the other fields, default `false`) and `export function markLandingSeen(): void`.
- `listHref(f)` returns `/kalendar?…` or `/kalendar`.

- [ ] **Step 1: Write the failing tests** in `test/routes.test.ts`

```ts
const seen = { landingSeen: true, standalone: false, lastList: "" };
const fresh = { landingSeen: false, standalone: false, lastList: "" };
it("old filter links go to the calendar", () => {
  expect(legacyListRedirect(new URL("https://x.cz/?discipline=rally&view=map"))).toBe("/kalendar?discipline=rally&view=map");
  expect(legacyListRedirect(new URL("https://x.cz/"))).toBeNull();
  expect(legacyListRedirect(new URL("https://x.cz/?fbclid=abc&utm_source=ig"))).toBeNull();
  expect(legacyListRedirect(new URL("https://x.cz/?uvod&discipline=rally"))).toBeNull();
  expect(legacyListRedirect(new URL("https://x.cz/zavod/" + "a".repeat(32) + "?x=1"))).toBeNull();
});
it("landing once, then the calendar", () => {
  expect(entryRedirect("/", "", fresh)).toBeNull();
  expect(entryRedirect("/", "", seen)).toBe("/kalendar");
  expect(entryRedirect("/", "", { ...seen, lastList: "discipline=rally" })).toBe("/kalendar?discipline=rally");
  expect(entryRedirect("/", "", { ...fresh, standalone: true })).toBe("/kalendar");
  expect(entryRedirect("/", "?uvod", seen)).toBeNull();
  expect(entryRedirect("/", "?fbclid=1", fresh)).toBeNull();
  expect(entryRedirect("/", "?q=", fresh)).toBe("/kalendar?q=");
  expect(entryRedirect("/kalendar", "", fresh)).toBeNull();
  expect(entryRedirect("/kalendar", "", { ...fresh, lastList: "view=map" })).toBe("/kalendar?view=map");
  expect(entryRedirect("/kalendar", "?q=", { ...fresh, lastList: "view=map" })).toBeNull();
});
```

In `test/web.test.ts`, change the existing expectations to `"/kalendar?view=map&sort=near"` and `"/kalendar?q="`.

- [ ] **Step 2: Run them and see them fail**

Run: `npx vitest run test/routes.test.ts test/web.test.ts`
Expected: FAIL. The module is not found, and `listHref` still returns `/?…`.

- [ ] **Step 3: Implement it.** Write `src/shared/routes.ts`, then change `listHref`. Add `landingSeen` and `markLandingSeen` to `prefs.ts`. In `main.tsx`, replace the `lastList` block with one call:

```ts
const to = entryRedirect(location.pathname, location.search, { ...getPrefs(), standalone: isStandalone() });
if (to) history.replaceState(history.state, "", to);
```

`isStandalone` comes from `./offline/client.ts`. Point the in-app "to the list" links at `CALENDAR_PATH`: `App.tsx` error link and its comparison, `EventDetail.tsx` back link and buttons. Do not change the header logo yet (Task 4 sets it). Set `start_url` in the manifest to `/kalendar`. Change the static pages' "Zpět na kalendář" `href` to `/kalendar`.

- [ ] **Step 4: Run all tests and the typecheck**

Run: `npm test && npm run typecheck`
Expected: all pass. `test/offline.test.ts` still passes, because the service worker serves the `/` shell for every navigation.

- [ ] **Step 5: Commit** with the message `Kalendář na /kalendar, pravidla přesměrování z /`.

---

### Task 2: Worker serves the landing and the calendar

**Files:**
- Modify: `src/index.ts` (before `homePage`: legacy 301; `/` → `landingPage`; `/kalendar` → `calendarPage`, today's `homePage` body)
- Modify: `src/seo.ts` (`homeSeoHtml` → `calendarSeoHtml` with canonical `/kalendar`; new `landingSeoHtml`; `sitemapXml` adds `/kalendar` and `/android`)
- Modify: `wrangler.jsonc:16` (`run_worker_first` adds `"/kalendar"`)
- Test: `test/seo.test.ts`

**Interfaces:**
- Consumes: `legacyListRedirect`, `CALENDAR_PATH` from `src/shared/routes.ts`.
- Produces:
  - `calendarSeoHtml(html: string, events: SeoListEvent[], origin: string): string`. Today's `homeSeoHtml`, renamed, with canonical `${origin}/kalendar`.
  - `landingSeoHtml(html: string, origin: string, upcoming: number): string`. Inserts into `#root`:
    - an `<h1>` "Závody aut v ČR – všechny závody aut v Česku na jednom místě";
    - a paragraph, plus `${upcoming} nadcházejících závodů` when `upcoming > 0`;
    - links `/kalendar`, `/android` and `https://jsvisuals.cz`;
    - in the head: canonical `${origin}/` and JSON-LD `WebSite` plus `MobileApplication` (`operatingSystem: "Android"`, `applicationCategory: "SportsApplication"`, `offers.price: "0"`, `downloadUrl: ${origin}/android`).
- In `fetch`, insert right after the canonical redirect: `const legacy = legacyListRedirect(url); if (legacy) return Response.redirect(origin + legacy, 301);`. The `/` and `/kalendar` handlers both fetch the asset `/` (`new Request(new URL("/", request.url), request)`): the SPA shell is `index.html`, and `/kalendar` has no file of its own.
- The landing count is one SQL query: `SELECT COUNT(*) AS n FROM events WHERE COALESCE(date_to, date_from) >= ? AND status != 'cancelled'`.

- [ ] **Step 1: Write the failing tests** in `test/seo.test.ts`
  - Rename the "home page" test to the calendar. Expect canonical `${ORIGIN}/kalendar` and the race link.
  - Add "landing page": `landingSeoHtml(html, ORIGIN, 142)` contains:
    - `<link rel="canonical" href="${ORIGIN}/" />`
    - `href="/kalendar"`
    - `href="/android"`
    - `142 nadcházejících závodů`
    - a JSON-LD object with `"@type": "MobileApplication"`
  - `landingSeoHtml(html, ORIGIN, 0)` does not contain `nadcházejících`.
  - Sitemap contains `<loc>${ORIGIN}/kalendar</loc>` and `<loc>${ORIGIN}/android</loc>`.

- [ ] **Step 2: Run them and see them fail**

Run: `npx vitest run test/seo.test.ts`
Expected: FAIL, with `landingSeoHtml` / `calendarSeoHtml` not exported.

- [ ] **Step 3: Implement it** in `src/seo.ts` and `src/index.ts`, and add `"/kalendar"` to `run_worker_first`. The `jsonLd` helper takes one object. Emit two `<script type="application/ld+json">` tags. `ldOf` in the test reads the first, so put `WebSite` first and check `MobileApplication` with `toContain`.

- [ ] **Step 4: Run tests and typecheck.** Then build and check locally:

Run: `npm test && npm run typecheck && npm run build`
Then: `npx wrangler dev`, with these checks:
- `curl -sI 'http://localhost:8787/?discipline=rally'` → `301` with `location: …/kalendar?discipline=rally`
- `curl -s http://localhost:8787/ | grep -c MobileApplication` → `1`
- `curl -s http://localhost:8787/kalendar | grep -c 'rel="canonical" href=".*/kalendar"'` → `1`

- [ ] **Step 5: Commit** with the message `Worker: landing na /, kalendář na /kalendar, 301 ze starých odkazů`.

---

### Task 3: Landing data (pure)

**Files:**
- Create: `web/src/landing/stats.ts`
- Test: `test/landing.test.ts`

**Interfaces:**
- Produces `landingStats(events: EventListItem[], today: string): LandingStats`, where:

```ts
interface LandingStats {
  count: number;                       // events whose (date_to ?? date_from) >= today and status !== "cancelled"
  points: { lng: number; lat: number; discipline: Discipline }[]; // those with lat/lng, for the map dots
  topRegion: { name: string; center: [number, number] } | null;   // region (CZ only) with most counted events; center = mean lng/lat of its points
  next: { id: string; name: string; date_from: string; center: [number, number] } | null; // earliest counted event with lat/lng (by date_from, then name)
  disciplines: Discipline[];           // distinct disciplines among counted events, ordered by DISCIPLINE_LABEL key order, "jiny" omitted
}
```

- Also produces `CZ_VIEW = { center: [15.4, 49.8] as [number, number], zoom: 6.3 }`.

- [ ] **Step 1: Write the failing test.** Use four fixture events:
  - Rally in Zlínský kraj, 2027-03-10, with coordinates.
  - Rally in Zlínský kraj, 2027-04-01, with coordinates.
  - Vrch in Jihomoravský kraj, 2027-03-05, without coordinates.
  - Cancelled okruh, 2027-02-01.

Assertions, with today 2027-01-01:
- `count` is 3.
- `points.length` is 2.
- `topRegion.name` is "Zlínský kraj", and its center is the mean of the two rally coordinates.
- `next.date_from` is "2027-03-10" (the earlier vrch has no coordinates, so it is skipped).
- `disciplines` is `["rally","vrch"]`.

`landingStats([], "2027-01-01")` returns count 0, with `topRegion` and `next` null.

- [ ] **Step 2: Run it.** `npx vitest run test/landing.test.ts` should FAIL.
- [ ] **Step 3: Implement `landingStats`.**
- [ ] **Step 4: Run** `npx vitest run test/landing.test.ts && npm run typecheck`. Expected: PASS.
- [ ] **Step 5: Commit** with the message `Landing: výpočet čísel a bodů pro mapu`.

---

### Task 4: Landing UI

**Files:**
- Create: `web/src/landing/Landing.tsx` (sections, nav dots, progress bar, buttons)
- Create: `web/src/landing/LandingMap.tsx` (background map)
- Modify: `web/src/App.tsx`:
  - `App()` renders `<Suspense><Landing/></Suspense>` (lazy) when `loc.pathname === "/"`, with no `Orbs`, `Intro`, app header or footer.
  - Header logo `href` becomes `/?uvod`.
  - Footer gets an "O aplikaci" link to `/?uvod` next to "Soukromí".
- Modify: `web/src/index.css` (only if a keyframe is needed; prefer Tailwind transitions)

**Interfaces:**
- Consumes:
  - `landingStats`, `CZ_VIEW` (Task 3)
  - `CALENDAR_PATH` (Task 1)
  - `markLandingSeen` (Task 1)
  - `useJson<EventsResponse>("/api/events")` (existing)
  - `todayInPrague` (`web/src/offline/plan.ts`)
  - `ANDROID_PAGE`, `ANDROID_RELEASE`, `IOS_APP_STORE_URL` (`web/src/apps.ts`)
  - `DISCIPLINE_LABEL`, `LEVEL_LABEL` (`web/src/labels.ts`)
  - `DISCIPLINE_COLOR` (`web/src/Badges.tsx`)
  - `createMap`, `maplibregl` (`web/src/maplibre.ts`)
  - `logoDataUrl` (`web/src/logo.ts`)
  - `ThemeToggle`
- Produces:
  - `export function Landing(): JSX.Element` (default-exported too, for `lazy`).
  - `LandingMap({ points, view }: { points: LandingStats["points"]; view: { center: [number, number]; zoom: number; dim: boolean } })`.

**Behavior (what the spec fixes):**
- On mount, `markLandingSeen()`, and set `document.title` to "Závody aut v ČR – kalendář automobilových závodů".
- A small top bar: logo and "Závody aut v ČR" on the left, `ThemeToggle` and an "Otevřít kalendář" link on the right.
- Five `<section id=…>`, each `min-h-svh`. Text sits in a `glass` panel so it reads over the map. Ids, and the map view each one sets:

| id | label (dot tooltip) | map view |
|---|---|---|
| `uvod` | Úvod | `CZ_VIEW` |
| `zavody` | Co najdeš | `topRegion` center, zoom 8 (fallback `CZ_VIEW`) |
| `funkce` | Co appka umí | `next` center, zoom 10, its dot enlarged (fallback `CZ_VIEW`) |
| `stahnout` | Stáhni si to | `CZ_VIEW`, `dim: true` |
| `poradatele` | Pro pořadatele | `CZ_VIEW`, `dim: true` |

- **Section `uvod`:**
  - h1 "Všechny závody aut v Česku na jednom místě".
  - Line "{count} nadcházejících závodů", only when count > 0 (Czech plural via the same rule as `count()` in `App.tsx`: 1 závod / 2–4 závody / 5+ závodů, with "nadcházející" agreeing).
  - Buttons: primary "Otevřít kalendář" (`CALENDAR_PATH`, `bg-racing`). "Android" goes to `ANDROID_PAGE` with `data-native`. "iPhone a iPad": an `<a>` to `IOS_APP_STORE_URL` when set, otherwise a disabled-looking `<span aria-disabled="true">` "iPhone a iPad · brzy v App Storu".
- **Section `zavody`:**
  - Chips for `stats.disciplines`, coloured by `DISCIPLINE_COLOR`.
  - One sentence on levels using `LEVEL_LABEL` `mcr`, `pohar` and `regionalni`.
  - When `topRegion` exists: "Nejvíc závodů teď hlásí {topRegion.name}."
- **Section `funkce`:** five cards:
  - "Filtry a hledání"
  - "Mapa a Nejblíž mně"
  - "Oblíbené" ("hvězdičkou, bez registrace")
  - "Navigace k trati a do kalendáře"
  - "Bez signálu" ("naposledy načtený kalendář zůstane v telefonu")

  When `next` exists, a line "Nejbližší: {name}, {date}" links to `/zavod/{id}`.
- **Section `stahnout`:** three cards:
  - **Web**: "hned v prohlížeči, můžeš si ho přidat na plochu", linking to `/kalendar`.
  - **Android**: "APK {ANDROID_RELEASE.version}, {sizeLabel}, s návodem", linking to `/android` (`data-native`).
  - **iPhone a iPad**: the App Store link, or "brzy v App Storu".
- **Section `poradatele`:** "Chybí tu váš závod nebo je špatně termín? Ozvěte se." with a link to `https://jsvisuals.cz` (`target=_blank rel=noopener`). Below it a small footer:
  - a "Soukromí" link to `/soukromi.html` (`data-native`);
  - "Robot Android je dílem Googlu (CC BY 3.0)".
- **Navigation:**
  - A thin fixed progress bar at the top (`bg-racing`, width = scroll fraction, via a passive scroll listener with `requestAnimationFrame`).
  - Dots fixed at the right from `sm` up. Clicking one runs `scrollIntoView({ behavior: reduced ? "auto" : "smooth" })`. The active dot shows its label.
  - The active section comes from one `IntersectionObserver` (threshold 0.5).
- **`LandingMap`:**
  - `position: fixed; inset: 0; z-index: 0; pointer-events: none`.
  - `createMap(el, { interactive: false, center: CZ_VIEW.center, zoom: CZ_VIEW.zoom })`.
  - On every style load, add a GeoJSON source `landing-races` and a `circle` layer: radius 5 (8 for `next`), colour from `["match", ["get","discipline"], …DISCIPLINE_COLOR…, "#64748b"]`, a white 1.5px stroke.
  - On `view` change: `map.easeTo({ center, zoom, duration: reduced ? 0 : 1200 })`. When `dim` is true, the container gets `opacity-40`.
  - If `createMap` returns null, render a static gradient `div` (`bg-gradient-to-br from-accent/20 to-accent-2/10`).
- **Lazy loading:** `App.tsx` uses `lazy(() => import("./landing/Landing.tsx"))`. Inside `Landing`, `LandingMap` is lazy too, mounted after the first `requestAnimationFrame`. The hero text paints before MapLibre loads.

- [ ] **Step 1: Write the components** to the interfaces and behavior above.
- [ ] **Step 2: Typecheck and build**

Run: `npm run typecheck && npm run build`
Expected: PASS. The `dist/assets` list shows a separate landing chunk.

- [ ] **Step 3: Run all tests.** `npm test` should PASS.
- [ ] **Step 4: Commit** with the message `Landing page: pět sekcí s mapou závodů`.

---

### Task 5: Check in the browser and hand over

**Files:** none (fixes found here go back into the owning file).

- [ ] **Step 1:** `npm run build && npx wrangler dev`, then open `http://localhost:8787/` in the built-in browser.
- [ ] **Step 2:** Check each case and take screenshots for the owner:
  1. Fresh profile (clear `localStorage`) at desktop width, light and dark. Scroll all five sections. The map moves between Czechia → region → next race → dimmed. The dots and progress bar follow.
  2. Mobile preset: the text is readable over the map, and scrolling the page is never captured by the map.
  3. Reload `/`: it goes to `/kalendar` (`landingSeen`). Open `/?uvod`: the landing shows. The logo in the calendar leads to `/?uvod`.
  4. `/?discipline=rally` → 301 → `/kalendar?discipline=rally` with the filter applied.
  5. `/zavod/<some id>` opens the detail. Its back link goes to `/kalendar`.
  6. Reduced motion (`matchMedia` emulation, or the CSS check in DevTools): no smooth scroll, and the map jumps.
  7. Offline (DevTools offline after the first load): `/` shows the landing without a count and without errors.
  8. No WebGL (`--disable-webgl`, or force `createMap` to return null temporarily): the gradient shows and nothing crashes.
- [ ] **Step 3:** `npm test && npm run typecheck`, then push the branch `landing-page` and open a PR. Do not deploy: the owner sees the screenshots and approves `npm run deploy` first.
