// Native apps of the calendar: where to get them. Filled in by hand at each release.
//
// Android (android/): a signed APK downloaded from our website (not on Google Play),
// page /android (web/public/android.html), file /download/zavody-aut.apk from R2
// (docs/ANDROID.md). At a release set version (versionName), sizeLabel (e.g. "18 MB"),
// url and certSha256 (the signing certificate's SHA-256, the same value as
// ANDROID_CERT_SHA256 in wrangler.jsonc). null = not released yet.
//
// iOS (ios/): set IOS_APP_STORE_URL to the App Store link (https://apps.apple.com/cz/app/…/id…)
// once the app is approved. null = the badge says "brzy v App Storu" and links nowhere.

export interface AndroidRelease {
  version: string;
  sizeLabel: string;
  url: string;
  certSha256: string;
}

export const ANDROID_RELEASE: AndroidRelease | null = null;

export const IOS_APP_STORE_URL: string | null = null;

/** The Android download page (static, not part of the SPA router). */
export const ANDROID_PAGE = "/android";
