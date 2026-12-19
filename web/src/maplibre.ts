import maplibregl from "maplibre-gl";
import "maplibre-gl/dist/maplibre-gl.css";
import { mapStyle, showsPlaceName, type MapTone } from "./basemap.ts";
import { getPrefs, subscribePrefs } from "./prefs.ts";

// MapLibre set-up shared by the maps (EventMap, RadarMap): the style follows the
// app's light / dark theme and the brightness chosen for dark mode, natively – no CSS filter over the tiles.

export { maplibregl };

function isDark(): boolean {
  return document.documentElement.classList.contains("dark");
}

/** Place names in Czech ("Praha", "Česko"), the local name where no Czech one exists; road numbers stay. */
function czechLabels(m: maplibregl.Map): void {
  for (const layer of m.getStyle().layers) {
    if (layer.type !== "symbol" || !showsPlaceName(layer.layout?.["text-field"])) continue;
    m.setLayoutProperty(layer.id, "text-field", ["coalesce", ["get", "name:cs"], ["get", "name:latin"], ["get", "name"]]);
  }
}

/**
 * A map in `container`, or null where WebGL is missing. Switches style when the
 * theme or the chosen brightness changes (HTML markers stay; layers added by the caller are re-added in
 * `onStyle`, called after every style load). `tone`: fixed brightness in dark
 * mode instead of the visitor's choice (the landing page's background).
 */
export function createMap(
  container: HTMLElement,
  options: Omit<maplibregl.MapOptions, "container" | "style">,
  onStyle?: (m: maplibregl.Map) => void,
  tone?: MapTone,
): { map: maplibregl.Map; dispose: () => void } | null {
  const styleUrl = () => mapStyle(isDark(), tone ?? getPrefs().mapTone);
  let shown = styleUrl();
  let map: maplibregl.Map;
  try {
    map = new maplibregl.Map({ container, style: shown, attributionControl: false, ...options });
  } catch {
    return null;
  }
  map.on("style.load", () => {
    czechLabels(map);
    onStyle?.(map);
  });
  const refresh = () => {
    if (styleUrl() === shown) return;
    shown = styleUrl();
    map.setStyle(shown);
  };
  const observer = new MutationObserver(refresh);
  observer.observe(document.documentElement, { attributes: true, attributeFilter: ["class"] });
  const unsubscribe = subscribePrefs(refresh);
  return {
    map,
    dispose: () => {
      observer.disconnect();
      unsubscribe();
      map.remove();
    },
  };
}
