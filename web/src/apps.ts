// Native apps of the calendar: where to get them. Filled in by hand at each release.
//
// Android (android/): a signed APK downloaded from our website (not on Google Play),
// page /android (web/public/android.html), file /download/zavody-aut.apk from R2
// (docs/ANDROID.md). At a release set version (versionName), versionCode (the
// app's versionCode: the app shows "Je nová verze" when it is higher), sizeLabel (e.g. "18 MB"),
// url and certSha256 (the signing certificate's SHA-256, the same value as
// ANDROID_CERT_SHA256 in wrangler.jsonc). null = not released yet.
//
// iOS (ios/): set IOS_APP_STORE_URL to the App Store link (https://apps.apple.com/cz/app/…/id…)
// once the app is approved. null = the badge says "brzy v App Storu" and links nowhere.

export interface AndroidRelease {
  version: string;
  versionCode: number;
  sizeLabel: string;
  url: string;
  certSha256: string;
}

export const ANDROID_RELEASE: AndroidRelease | null = {
  version: "1.2.1",
  versionCode: 13,
  sizeLabel: "24 MB",
  url: "/download/zavody-aut.apk",
  certSha256: "89:08:C5:25:C9:E3:AB:19:C2:2E:87:AE:C1:78:7E:A9:8B:F9:CF:4C:2B:8A:7D:98:8F:75:A5:9C:0B:2E:75:D2",
};

export const IOS_APP_STORE_URL: string | null = "https://apps.apple.com/cz/app/z%C3%A1vody-aut/id6831540909?l=cs";

/** Závody aut on Google Play (the Android app is there since 22. 12. 2026). */
export const PLAY_STORE_URL = "https://play.google.com/store/apps/details?id=cz.zavodyaut.app";

/** The Android page (static, not part of the SPA router); the APK stays there for older installs. */
export const ANDROID_PAGE = "/android";
