// The website no longer offers the Android app's APK: the app is on Google Play.
// Old links to the APK lead to the Android page (web/public/android.html).

import { ANDROID_PAGE } from "../web/src/apps.ts";

export const DOWNLOAD_PREFIX = "/download/";

/** GET/HEAD /download/zavody-aut.apk redirects to the Android page, other names are 404. */
export function handleDownload(request: Request): Response {
  if (request.method !== "GET" && request.method !== "HEAD") {
    return new Response("Method Not Allowed", { status: 405, headers: { Allow: "GET, HEAD" } });
  }
  if (new URL(request.url).pathname !== `${DOWNLOAD_PREFIX}zavody-aut.apk`) {
    return new Response("Not Found", { status: 404, headers: { "Cache-Control": "no-store" } });
  }
  return new Response(null, { status: 302, headers: { Location: ANDROID_PAGE, "Cache-Control": "no-store" } });
}
