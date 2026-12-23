import { IOS_APP_STORE_URL, PLAY_STORE_URL } from "./apps.ts";

// Store badges for the native apps: black, with the Apple and Google Play logos, the same on all
// our websites (zavody-aut.cz, footballdiary.eu, klidnafaktura.cz, jsvisuals.cz).

const BADGE = "flex h-12 items-center gap-2.5 rounded-xl border border-white/20 bg-black pr-4 pl-3 text-left text-white";

/** Google Play logo (four colours, as on the store's badge). */
function GooglePlayIcon() {
  return (
    <svg viewBox="0 0 24 26" aria-hidden className="h-6 w-[22px] shrink-0">
      <path fill="#00A0FF" d="M1.2 1.1 13.4 13 1.2 24.9C.9 24.6.8 24.1.8 23.6V2.4c0-.5.1-1 .4-1.3z" />
      <path fill="#00D962" d="M17.5 8.9 13.4 13 1.2 1.1c.5-.5 1.2-.5 2-.1l14.3 7.9z" />
      <path fill="#FF3A44" d="M17.5 17.1 3.2 25c-.8.4-1.5.4-2-.1L13.4 13l4.1 4.1z" />
      <path fill="#FFD500" d="m17.5 8.9 4.4 2.5c1.3.7 1.3 1.9 0 2.6l-4.4 2.5-4.1-3.5 4.1-4.1z" />
    </svg>
  );
}

/** Apple logo, for the App Store badge. */
function AppleIcon() {
  return (
    <svg viewBox="0 0 24 24" aria-hidden className="h-6 w-6 shrink-0 fill-white">
      <path d="M12.152 6.896c-.948 0-2.415-1.078-3.96-1.04-2.04.027-3.91 1.183-4.961 3.014-2.117 3.675-.546 9.103 1.519 12.09 1.013 1.454 2.208 3.09 3.792 3.039 1.52-.065 2.09-.987 3.935-.987 1.831 0 2.35.987 3.96.948 1.637-.026 2.676-1.48 3.676-2.948 1.156-1.688 1.636-3.325 1.662-3.415-.039-.013-3.182-1.221-3.22-4.857-.026-3.04 2.48-4.494 2.597-4.559-1.429-2.09-3.623-2.324-4.39-2.376-2-.156-3.675 1.09-4.61 1.09zM15.53 3.83c.843-1.012 1.4-2.427 1.245-3.83-1.207.052-2.662.805-3.532 1.818-.78.896-1.454 2.338-1.273 3.714 1.338.104 2.715-.688 3.559-1.701" />
    </svg>
  );
}

function Label({ small, big }: { small: string; big: string }) {
  return (
    <span className="flex flex-col leading-none">
      <span className="text-[0.65rem] font-medium opacity-85">{small}</span>
      <span className="mt-0.5 text-[1.05rem] font-semibold tracking-tight">{big}</span>
    </span>
  );
}

/** Black store badge: Závody aut on Google Play. */
export function AndroidBadge() {
  return (
    <a href={PLAY_STORE_URL} aria-label="Nyní na Google Play" data-native className={`${BADGE} press transition-opacity hover:opacity-85`}>
      <GooglePlayIcon />
      <Label small="Nyní na" big="Google Play" />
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
    <a href={IOS_APP_STORE_URL} target="_blank" rel="noopener" aria-label="Stáhnout v App Storu" className={`${BADGE} press transition-opacity hover:opacity-85`}>
      <AppleIcon />
      <Label small="Stáhnout v" big="App Storu" />
    </a>
  );
}

/** "Aplikace" block: Google Play and the App Store. */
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
      <p className="text-[0.65rem] text-muted">Google Play a logo Google Play jsou ochranné známky společnosti Google LLC. Apple a App Store jsou ochranné známky společnosti Apple Inc.</p>
    </section>
  );
}
