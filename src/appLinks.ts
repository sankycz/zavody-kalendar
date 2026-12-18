// Universal Links of the iOS app (ios/) and Android App Links of the Android app (android/):
// links to a race (/zavod/<id>, /zavod/<id>/zive) open in the app when it is installed,
// otherwise on the web as before.

/** Team ID + bundle ID of the app (ios/ZavodyAut.xcodeproj). */
export const IOS_APP_ID = "Z7H5MA4BBC.cz.zavodyaut.app";

export const APP_SITE_ASSOCIATION_PATH = "/.well-known/apple-app-site-association";

/** apple-app-site-association: served as JSON, on every host and without a redirect (Apple doesn't follow one). */
export function appSiteAssociation(): Response {
  const body = {
    applinks: {
      details: [{ appIDs: [IOS_APP_ID], components: [{ "/": "/zavod/*", comment: "Detail závodu a Živě ze závodu" }] }],
    },
  };
  return Response.json(body, { headers: { "Cache-Control": "public, max-age=3600" } });
}

/** Package name of the Android app (android/), the same as the iOS bundle ID. */
export const ANDROID_PACKAGE = "cz.zavodyaut.app";

export const ASSET_LINKS_PATH = "/.well-known/assetlinks.json";

const CERT_SHA256 = /^([0-9A-F]{2}:){31}[0-9A-F]{2}$/;

/** SHA-256 fingerprints of the app's signing certificates from the comma-separated env var; invalid ones are dropped. */
export function androidCertFingerprints(value: string | undefined): string[] {
  return (value ?? "")
    .split(",")
    .map((s) => s.trim().toUpperCase())
    .filter((s) => CERT_SHA256.test(s));
}

/**
 * Digital Asset Links for Android App Links (/zavod/* opens the app, the path filter is in
 * the app's manifest). JSON on every host and without a redirect (Android doesn't follow one).
 * No fingerprint configured: an empty list, so no app is verified.
 */
export function assetLinks(certSha256: string | undefined): Response {
  const fingerprints = androidCertFingerprints(certSha256);
  const body = fingerprints.length
    ? [
        {
          relation: ["delegate_permission/common.handle_all_urls"],
          target: { namespace: "android_app", package_name: ANDROID_PACKAGE, sha256_cert_fingerprints: fingerprints },
        },
      ]
    : [];
  return Response.json(body, { headers: { "Cache-Control": "public, max-age=3600" } });
}
