// Addresses of the landing page and the calendar, shared by the Worker (301 from old
// links) and the web app (first visit: landing; later and in the installed app: calendar).

export const CALENDAR_PATH = "/kalendar";
/** Query key that shows the landing even to someone who has seen it (logo, "O aplikaci"). */
export const LANDING_FORCE = "uvod";

const TRACKING = new Set(["fbclid", "gclid", "msclkid"]);

/** Old calendar links were "/?<filters>": any key that isn't the landing switch or link tracking. */
export function isLegacyListQuery(search: URLSearchParams): boolean {
  for (const key of search.keys()) {
    if (key === LANDING_FORCE || TRACKING.has(key) || key.startsWith("utm_")) continue;
    return true;
  }
  return false;
}

/** "/?<filters>" → "/kalendar?<filters>", for the Worker's 301; null otherwise. */
export function legacyListRedirect(url: URL): string | null {
  if (url.pathname !== "/" || url.searchParams.has(LANDING_FORCE)) return null;
  return isLegacyListQuery(url.searchParams) ? CALENDAR_PATH + url.search : null;
}

export interface EntryState {
  landingSeen: boolean;
  /** Running as the app added to the home screen. */
  standalone: boolean;
  /** Query string of the last list filters (prefs). */
  lastList: string;
}

/** Where the web app should replace the current address before its first render (null = stay). */
export function entryRedirect(pathname: string, search: string, s: EntryState): string | null {
  const params = new URLSearchParams(search);
  const calendar = CALENDAR_PATH + (s.lastList ? `?${s.lastList}` : "");
  if (pathname === "/") {
    if (params.has(LANDING_FORCE)) return null;
    if (isLegacyListQuery(params)) return CALENDAR_PATH + search;
    return s.landingSeen || s.standalone ? calendar : null;
  }
  if (pathname === CALENDAR_PATH && !search && s.lastList) return calendar;
  return null;
}
