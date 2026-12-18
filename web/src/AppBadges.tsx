import { ANDROID_PAGE, ANDROID_RELEASE, IOS_APP_STORE_URL } from "./apps.ts";

// Store-style badges for the native apps (black, rounded, like the store badges).
// No Google Play badge: the Android app is a download from our website, not on Google Play.
// The iOS badge carries the Apple logo, in the same black style as the Android one.

const BADGE = "flex h-12 items-center gap-2.5 rounded-xl border border-white/20 bg-black pr-4 pl-3 text-left text-white";

/** Material "android" glyph (the Android robot is reproduced from work created and shared by Google, CC BY 3.0). */
function AndroidIcon() {
  return (
    <svg viewBox="0 0 24 24" aria-hidden className="h-7 w-7 shrink-0 fill-[#3ddc84]">
      <path d="M17.6 9.48l1.84-3.18c.16-.31.04-.69-.26-.85-.29-.15-.65-.06-.83.22l-1.88 3.24c-2.86-1.21-6.08-1.21-8.94 0L5.65 5.67c-.19-.29-.58-.38-.87-.2-.28.18-.37.54-.22.83L6.4 9.48C3.3 11.25 1.28 14.44 1 18h22c-.28-3.56-2.3-6.75-5.4-8.52zM7 15.25c-.69 0-1.25-.56-1.25-1.25s.56-1.25 1.25-1.25 1.25.56 1.25 1.25-.56 1.25-1.25 1.25zm10 0c-.69 0-1.25-.56-1.25-1.25s.56-1.25 1.25-1.25 1.25.56 1.25 1.25-.56 1.25-1.25 1.25z" />
    </svg>
  );
}

/** Apple logo, for the App Store badge. */
function AppleIcon() {
  return (
    <svg viewBox="0 0 24 24" aria-hidden className="h-7 w-7 shrink-0 fill-white">
      <path d="M18.71 19.5c-.83 1.24-1.71 2.45-3.05 2.47-1.34.03-1.77-.79-3.29-.79-1.53 0-2 .77-3.27.82-1.31.05-2.3-1.32-3.14-2.53C4.25 17 2.94 12.45 4.7 9.39c.87-1.52 2.43-2.48 4.12-2.51 1.28-.02 2.5.87 3.29.87.78 0 2.26-1.07 3.81-.91.65.03 2.47.26 3.64 1.98-.09.06-2.17 1.28-2.15 3.81.03 3.02 2.65 4.03 2.68 4.04-.03.07-.42 1.44-1.38 2.83M13 3.5c.73-.83 1.94-1.46 2.94-1.5.13 1.17-.34 2.35-1.04 3.19-.69.85-1.83 1.51-2.95 1.42-.15-1.15.41-2.35 1.05-3.11z" />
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

/** Black store-style badge: the Android download page (static, outside the SPA router). */
export function AndroidBadge() {
  return (
    <a
      href={ANDROID_PAGE}
      data-native
      className={`${BADGE} press transition-opacity hover:opacity-85`}
      {...(ANDROID_RELEASE ? { title: `Verze ${ANDROID_RELEASE.version}, ${ANDROID_RELEASE.sizeLabel}` } : {})}
    >
      <AndroidIcon />
      <Label small="Stáhnout pro" big="Android" />
    </a>
  );
}

/** Black store-style badge: iPhone, iPad and Mac in the App Store (or "soon"). */
export function AppStoreBadge() {
  if (!IOS_APP_STORE_URL) {
    return (
      <span className={`${BADGE} opacity-55`}>
        <AppleIcon />
        <Label small="iPhone a iPad" big="brzy v App Storu" />
      </span>
    );
  }
  return (
    <a href={IOS_APP_STORE_URL} target="_blank" rel="noopener" className={`${BADGE} press transition-opacity hover:opacity-85`}>
      <AppleIcon />
      <Label small="Stáhnout v" big="App Store" />
    </a>
  );
}

/** "Aplikace" block: Android download page and the App Store. */
export function AppBadges() {
  return (
    <section aria-labelledby="app-badges" className="flex flex-col items-center gap-3">
      <h2 id="app-badges" className="text-xs font-semibold tracking-wide text-muted uppercase">
        Aplikace
      </h2>
      <div className="flex flex-wrap justify-center gap-3">
        <AndroidBadge />
        <AppStoreBadge />
      </div>
      <p className="text-[0.65rem] text-muted">Robot Android je dílem Googlu, licence CC BY 3.0. Apple a App Store jsou ochranné známky společnosti Apple Inc.</p>
    </section>
  );
}
