import { ANDROID_PAGE, ANDROID_RELEASE, IOS_APP_STORE_URL } from "./apps.ts";

// Store-style badges for the native apps (black, rounded, like the store badges).
// No Google Play badge: the Android app is a download from our website, not on Google Play.
// No Apple logo either: when IOS_APP_STORE_URL is set, swap the iOS badge for Apple's
// official "Download on the App Store" artwork.

const BADGE = "flex h-12 items-center gap-2.5 rounded-xl border border-white/20 bg-black pr-4 pl-3 text-left text-white";

/** Material "android" glyph (the Android robot is reproduced from work created and shared by Google, CC BY 3.0). */
function AndroidIcon() {
  return (
    <svg viewBox="0 0 24 24" aria-hidden className="h-7 w-7 shrink-0 fill-[#3ddc84]">
      <path d="M17.6 9.48l1.84-3.18c.16-.31.04-.69-.26-.85-.29-.15-.65-.06-.83.22l-1.88 3.24c-2.86-1.21-6.08-1.21-8.94 0L5.65 5.67c-.19-.29-.58-.38-.87-.2-.28.18-.37.54-.22.83L6.4 9.48C3.3 11.25 1.28 14.44 1 18h22c-.28-3.56-2.3-6.75-5.4-8.52zM7 15.25c-.69 0-1.25-.56-1.25-1.25s.56-1.25 1.25-1.25 1.25.56 1.25 1.25-.56 1.25-1.25 1.25zm10 0c-.69 0-1.25-.56-1.25-1.25s.56-1.25 1.25-1.25 1.25.56 1.25 1.25-.56 1.25-1.25 1.25z" />
    </svg>
  );
}

/** A phone next to a tablet (no Apple logo). */
function DevicesIcon() {
  return (
    <svg viewBox="0 0 24 24" aria-hidden fill="none" stroke="currentColor" strokeWidth="1.6" className="h-7 w-7 shrink-0">
      <rect x="9" y="3" width="13" height="18" rx="2" />
      <rect x="2" y="8" width="7.5" height="13" rx="1.6" className="fill-black" />
      <path d="M4.75 18.5h2M14.5 18.5h2" strokeLinecap="round" />
    </svg>
  );
}

function Label({ small, big }: { small: string; big: string }) {
  return (
    <span className="flex flex-col leading-none">
      <span className="text-[0.65rem] font-medium">{small}</span>
      <span className="mt-0.5 text-[1.05rem] font-semibold tracking-tight">{big}</span>
    </span>
  );
}

/** "Aplikace" block: Android download page, iPhone/iPad in the App Store (or "soon"). */
export function AppBadges() {
  return (
    <section aria-labelledby="app-badges" className="flex flex-col items-center gap-3">
      <h2 id="app-badges" className="text-xs font-semibold tracking-wide text-muted uppercase">
        Aplikace
      </h2>
      <div className="flex flex-wrap justify-center gap-3">
        {/* Static page outside the SPA: data-native makes the router leave the click to the browser. */}
        <a
          href={ANDROID_PAGE}
          data-native
          className={`${BADGE} press transition-opacity hover:opacity-85`}
          {...(ANDROID_RELEASE ? { title: `Verze ${ANDROID_RELEASE.version}, ${ANDROID_RELEASE.sizeLabel}` } : {})}
        >
          <AndroidIcon />
          <Label small="Stáhnout pro" big="Android" />
        </a>
        {IOS_APP_STORE_URL ? (
          <a href={IOS_APP_STORE_URL} target="_blank" rel="noopener" className={`${BADGE} press transition-opacity hover:opacity-85`}>
            <DevicesIcon />
            <Label small="iPhone a iPad" big="App Store" />
          </a>
        ) : (
          <span className={`${BADGE} opacity-55`}>
            <DevicesIcon />
            <Label small="iPhone a iPad" big="brzy v App Storu" />
          </span>
        )}
      </div>
      <p className="text-[0.65rem] text-muted">Robot Android je dílem Googlu, licence CC BY 3.0.</p>
    </section>
  );
}
