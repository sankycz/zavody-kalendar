import { lazy, Suspense, useEffect, useMemo, useRef, useState, type ReactNode } from "react";
import type { EventsResponse } from "../../../src/shared/types.ts";
import { upcomingRaces } from "../../../src/shared/czech.ts";
import { CALENDAR_PATH } from "../../../src/shared/routes.ts";
import { ANDROID_PAGE, ANDROID_RELEASE, IOS_APP_STORE_URL } from "../apps.ts";
import { DISCIPLINE_COLOR } from "../Badges.tsx";
import { formatDate } from "../format.ts";
import { DISCIPLINE_LABEL } from "../labels.ts";
import { logoDataUrl } from "../logo.ts";
import { todayInPrague } from "../offline/plan.ts";
import { markLandingSeen } from "../prefs.ts";
import { ThemeToggle } from "../ThemeToggle.tsx";
import { useJson } from "../useJson.ts";
import type { MapTarget } from "./LandingMap.tsx";
import { CZ_VIEW, landingStats } from "./stats.ts";

// The landing page on "/": what Závody aut is, and the web calendar and the apps.
// Five full-height sections over a map of the coming races, which moves to each
// section's place; dots on the right and a bar at the top show where you are.

const LandingMap = lazy(() => import("./LandingMap.tsx"));
const LOGO = logoDataUrl();

type SectionId = "uvod" | "zavody" | "funkce" | "stahnout" | "poradatele";
const SECTIONS: { id: SectionId; label: string }[] = [
  { id: "uvod", label: "Úvod" },
  { id: "zavody", label: "Co najdeš" },
  { id: "funkce", label: "Co appka umí" },
  { id: "stahnout", label: "Stáhni si to" },
  { id: "poradatele", label: "Pro pořadatele" },
];

const reduced = () => matchMedia("(prefers-reduced-motion: reduce)").matches;

const PRIMARY = "press inline-flex min-h-12 items-center justify-center rounded-2xl bg-racing px-6 font-semibold text-white shadow-lg shadow-accent/30";
const SECONDARY = "press inline-flex min-h-12 items-center justify-center gap-2 rounded-2xl glass px-5 font-semibold";

function AndroidGlyph() {
  return (
    <svg viewBox="0 0 24 24" aria-hidden className="h-5 w-5 fill-[#3ddc84]">
      <path d="M17.6 9.48l1.84-3.18c.16-.31.04-.69-.26-.85-.29-.15-.65-.06-.83.22l-1.88 3.24c-2.86-1.21-6.08-1.21-8.94 0L5.65 5.67c-.19-.29-.58-.38-.87-.2-.28.18-.37.54-.22.83L6.4 9.48C3.3 11.25 1.28 14.44 1 18h22c-.28-3.56-2.3-6.75-5.4-8.52zM7 15.25c-.69 0-1.25-.56-1.25-1.25s.56-1.25 1.25-1.25 1.25.56 1.25 1.25-.56 1.25-1.25 1.25zm10 0c-.69 0-1.25-.56-1.25-1.25s.56-1.25 1.25-1.25 1.25.56 1.25 1.25-.56 1.25-1.25 1.25z" />
    </svg>
  );
}

/** iPhone and iPad: the App Store when the app is out, "soon" until then. */
function IosLink({ className }: { className: string }) {
  if (IOS_APP_STORE_URL) {
    return (
      <a href={IOS_APP_STORE_URL} target="_blank" rel="noopener" className={className}>
        iPhone a iPad
      </a>
    );
  }
  return (
    <span aria-disabled="true" className={`${className} cursor-default opacity-60`}>
      iPhone a iPad: brzy v App Storu
    </span>
  );
}

function Section({ id, label, children, wide }: { id: SectionId; label: string; children: ReactNode; wide?: boolean }) {
  return (
    <section id={id} aria-label={label} data-landing-section className="flex min-h-svh items-center px-4 py-24 sm:px-8 lg:px-16">
      <div className={`glass-strong w-full rounded-3xl p-6 sm:p-9 ${wide ? "max-w-3xl" : "max-w-xl"}`}>{children}</div>
    </section>
  );
}

const H2 = "text-3xl leading-tight font-extrabold tracking-tight sm:text-4xl";
const LEAD = "mt-3 text-lg text-muted";

const FEATURES: { title: string; text: string }[] = [
  { title: "Filtry a hledání", text: "Disciplína, úroveň, kraj, celá sezóna. Výběr zůstane v adrese, takže ho můžeš poslat dál." },
  { title: "Mapa a Nejblíž mně", text: "Závody na mapě a seřazené podle vzdálenosti od tebe." },
  { title: "Oblíbené", text: "Hvězdičkou si označíš závody, které nechceš minout. Bez registrace." },
  { title: "Navigace a kalendář", text: "Jedním klepnutím navigace k trati nebo zápis do kalendáře v telefonu." },
  { title: "Bez signálu", text: "Naposledy načtený kalendář zůstane v telefonu i tam, kde u trati nejde data." },
];

export default function Landing() {
  const state = useJson<EventsResponse>("/api/events");
  const stats = useMemo(() => landingStats(state.kind === "ready" ? state.data.events : [], todayInPrague()), [state]);
  const [active, setActive] = useState<SectionId>("uvod");
  const [mapOn, setMapOn] = useState(false);
  const bar = useRef<HTMLDivElement>(null);

  useEffect(() => {
    markLandingSeen();
    document.title = "Závody aut v ČR – kalendář automobilových závodů";
    // The text first, the map (MapLibre is large) right after the first paint.
    const raf = requestAnimationFrame(() => setMapOn(true));
    return () => cancelAnimationFrame(raf);
  }, []);

  // Which section is on screen.
  useEffect(() => {
    const io = new IntersectionObserver(
      (entries) => {
        for (const e of entries) if (e.isIntersecting) setActive(e.target.id as SectionId);
      },
      { rootMargin: "-45% 0px -45% 0px" },
    );
    for (const s of document.querySelectorAll("[data-landing-section]")) io.observe(s);
    return () => io.disconnect();
  }, []);

  // Progress bar: one frame per scroll burst, no re-render.
  useEffect(() => {
    let frame = 0;
    const draw = () => {
      frame = 0;
      const max = document.documentElement.scrollHeight - innerHeight;
      if (bar.current) bar.current.style.transform = `scaleX(${max > 0 ? Math.min(1, scrollY / max) : 0})`;
    };
    const onScroll = () => {
      if (!frame) frame = requestAnimationFrame(draw);
    };
    draw();
    addEventListener("scroll", onScroll, { passive: true });
    return () => {
      removeEventListener("scroll", onScroll);
      cancelAnimationFrame(frame);
    };
  }, []);

  const target: MapTarget = useMemo(() => {
    switch (active) {
      case "zavody":
        return stats.topRegion ? { center: stats.topRegion.center, zoom: 8, dim: false } : { ...CZ_VIEW, dim: false };
      case "funkce":
        return stats.next ? { center: stats.next.center, zoom: 10, dim: false } : { ...CZ_VIEW, dim: false };
      case "stahnout":
      case "poradatele":
        return { ...CZ_VIEW, dim: true };
      default:
        return { ...CZ_VIEW, dim: false };
    }
  }, [active, stats]);

  const go = (id: SectionId) => document.getElementById(id)?.scrollIntoView({ behavior: reduced() ? "auto" : "smooth" });

  return (
    <div className="relative min-h-dvh">
      {mapOn && (
        <Suspense fallback={null}>
          <LandingMap points={stats.points} highlight={active === "funkce" ? (stats.next?.center ?? null) : null} target={target} />
        </Suspense>
      )}

      <div className="fixed inset-x-0 top-0 z-40 h-1 origin-left bg-racing" ref={bar} style={{ transform: "scaleX(0)" }} aria-hidden />

      <header className="fixed inset-x-0 top-0 z-30 px-3 pt-[max(0.75rem,env(safe-area-inset-top))]">
        <div className="glass-strong mx-auto flex h-14 max-w-6xl items-center justify-between rounded-2xl pr-2 pl-4">
          <a href="/?uvod" className="flex items-center gap-2.5 font-bold tracking-tight">
            <img src={LOGO} alt="" className="h-8 w-8 rounded-xl shadow-md shadow-black/25" />
            Závody aut v ČR
          </a>
          <div className="flex items-center gap-1">
            <ThemeToggle />
            <a href={CALENDAR_PATH} className="press ml-1 hidden min-h-10 items-center rounded-xl bg-racing px-4 text-sm font-semibold text-white sm:inline-flex">
              Otevřít kalendář
            </a>
          </div>
        </div>
      </header>

      <nav aria-label="Sekce" className="fixed top-1/2 right-4 z-30 hidden -translate-y-1/2 flex-col items-end gap-3 sm:flex">
        {SECTIONS.map((s) => (
          <button
            key={s.id}
            type="button"
            onClick={() => go(s.id)}
            aria-current={active === s.id ? "true" : undefined}
            className="group flex items-center gap-2"
          >
            <span className={`glass rounded-lg px-2 py-0.5 text-xs font-semibold transition-opacity ${active === s.id ? "opacity-100" : "opacity-0 group-hover:opacity-100 group-focus-visible:opacity-100"}`}>
              {s.label}
            </span>
            <span className={`block rounded-full transition-all ${active === s.id ? "h-3 w-3 bg-racing" : "h-2 w-2 bg-fg/30 group-hover:bg-fg/60"}`} />
          </button>
        ))}
      </nav>

      <main className="relative z-10">
        <Section id="uvod" label="Úvod">
          <h1 className="text-4xl leading-[1.05] font-extrabold tracking-tight text-balance sm:text-6xl">Všechny závody aut v Česku na jednom místě</h1>
          <p className={LEAD}>
            Rally, vrchy, autokros, autoslalom, okruhy a drift. Termíny, místa na mapě a odkazy na pořadatele.
            {stats.count > 0 && <> V kalendáři je teď {upcomingRaces(stats.count)}.</>}
          </p>
          <div className="mt-7 flex flex-wrap gap-3">
            <a href={CALENDAR_PATH} className={PRIMARY}>
              Otevřít kalendář
            </a>
            <a href={ANDROID_PAGE} data-native className={SECONDARY}>
              <AndroidGlyph />
              Android
            </a>
            <IosLink className={SECONDARY} />
          </div>
        </Section>

        <Section id="zavody" label="Co najdeš">
          <h2 className={H2}>Od rally po drift</h2>
          <p className={LEAD}>
            Mistrovství republiky, poháry i regionální závody z kalendářů Autoklubu ČR a pořadatelů. Každá disciplína má na mapě svou barvu.
          </p>
          {stats.disciplines.length > 0 && (
            <ul className="mt-6 flex flex-wrap gap-2">
              {stats.disciplines.map((d) => (
                <li key={d} className="glass flex items-center gap-2 rounded-full px-3.5 py-1.5 text-sm font-semibold">
                  <span className="h-2.5 w-2.5 rounded-full" style={{ background: DISCIPLINE_COLOR[d] }} aria-hidden />
                  {DISCIPLINE_LABEL[d]}
                </li>
              ))}
            </ul>
          )}
          {stats.topRegion && <p className="mt-6 text-muted">Nejvíc závodů teď hlásí {stats.topRegion.name}.</p>}
        </Section>

        <Section id="funkce" label="Co appka umí" wide>
          <h2 className={H2}>Co umí</h2>
          <dl className="mt-6 grid gap-x-8 gap-y-5 sm:grid-cols-2">
            {FEATURES.map((f) => (
              <div key={f.title}>
                <dt className="font-bold">{f.title}</dt>
                <dd className="mt-1 text-muted">{f.text}</dd>
              </div>
            ))}
          </dl>
          {stats.next && (
            <p className="mt-7 border-t border-border pt-5">
              Nejbližší závod:{" "}
              <a href={`/zavod/${stats.next.id}`} className="font-semibold text-accent hover:underline">
                {stats.next.name}
              </a>
              , {formatDate(stats.next.date_from)}
            </p>
          )}
        </Section>

        <Section id="stahnout" label="Stáhni si to" wide>
          <h2 className={H2}>Na webu, v Androidu i na iPhonu</h2>
          <div className="mt-7 grid gap-3 sm:grid-cols-3">
            <a href={CALENDAR_PATH} className="press glass flex flex-col rounded-2xl p-5 transition-opacity hover:opacity-90">
              <span className="text-lg font-bold">Web</span>
              <span className="mt-1 text-sm text-muted">Hned v prohlížeči, bez instalace. Můžeš si ho přidat na plochu telefonu.</span>
              <span className="mt-4 font-semibold text-accent">Otevřít kalendář</span>
            </a>
            <a href={ANDROID_PAGE} data-native className="press glass flex flex-col rounded-2xl p-5 transition-opacity hover:opacity-90">
              <span className="flex items-center gap-2 text-lg font-bold">
                <AndroidGlyph />
                Android
              </span>
              <span className="mt-1 text-sm text-muted">
                {ANDROID_RELEASE ? `Aplikace ke stažení, verze ${ANDROID_RELEASE.version}, ${ANDROID_RELEASE.sizeLabel}.` : "Aplikace ke stažení."} Návod k instalaci je u ní.
              </span>
              <span className="mt-4 font-semibold text-accent">Stáhnout pro Android</span>
            </a>
            <div className="glass flex flex-col rounded-2xl p-5">
              <span className="text-lg font-bold">iPhone a iPad</span>
              <span className="mt-1 text-sm text-muted">
                {IOS_APP_STORE_URL ? "Aplikace v App Storu." : "Aplikace je na cestě do App Storu. Do té doby funguje web přidaný na plochu."}
              </span>
              {IOS_APP_STORE_URL && (
                <a href={IOS_APP_STORE_URL} target="_blank" rel="noopener" className="mt-4 font-semibold text-accent">
                  Otevřít App Store
                </a>
              )}
            </div>
          </div>
        </Section>

        <Section id="poradatele" label="Pro pořadatele">
          <h2 className={H2}>Pořádáte závod?</h2>
          <p className={LEAD}>Chybí tu váš závod nebo je u něj špatně termín? Napište nám a opravíme to.</p>
          <a href="https://jsvisuals.cz" target="_blank" rel="noopener" className={`${PRIMARY} mt-6`}>
            Napsat přes jsvisuals.cz
          </a>
          <p className="mt-10 text-xs text-muted">
            <a href="/soukromi.html" data-native className="hover:text-fg">
              Soukromí
            </a>
            <span className="mx-2">/</span>
            Designed by JS Visuals
            <span className="mx-2">/</span>
            Robot Android je dílem Googlu (CC BY 3.0)
          </p>
        </Section>
      </main>
    </div>
  );
}
