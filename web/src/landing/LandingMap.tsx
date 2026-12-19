import { useEffect, useRef, useState } from "react";
import { DISCIPLINE_COLOR } from "../Badges.tsx";
import type { FeatureCollection } from "geojson";
import { createMap, type maplibregl } from "../maplibre.ts";
import type { LandingStats, LngLat } from "./stats.ts";

// The landing page's background: the upcoming races as coloured dots on a map of
// Czechia that flies to each section's place. Decoration only – it never takes
// touches or the wheel, scrolling the page always wins.

export interface MapTarget {
  center: LngLat;
  zoom: number;
  /** Fainter, behind text-heavy sections. */
  dim: boolean;
  /** Id of the section whose text panel the map keeps clear of. */
  section: string;
}

interface Props {
  points: LandingStats["points"];
  /** The race shown larger (section "Co appka umí"). */
  highlight: LngLat | null;
  target: MapTarget;
}

const SOURCE = "landing-races";
const HIGHLIGHT = "landing-next";

function reducedMotion(): boolean {
  return matchMedia("(prefers-reduced-motion: reduce)").matches;
}

/** From tablet width the text panel sits on the left: keep what the map shows to the right of it. */
function padding(el: HTMLElement, section: string): maplibregl.PaddingOptions {
  const w = el.clientWidth;
  const panel = document.getElementById(section)?.firstElementChild?.getBoundingClientRect();
  const left = w >= 768 && panel ? Math.min(panel.right + 16, w - 220) : 0;
  return { top: 60, bottom: 0, right: 0, left: Math.max(0, Math.round(left)) };
}

function colorExpression(): maplibregl.ExpressionSpecification {
  const pairs = Object.entries(DISCIPLINE_COLOR).flat();
  return ["match", ["get", "discipline"], ...pairs, "#64748b"] as unknown as maplibregl.ExpressionSpecification;
}

export default function LandingMap({ points, highlight, target }: Props) {
  const el = useRef<HTMLDivElement>(null);
  const map = useRef<maplibregl.Map | null>(null);
  const [failed, setFailed] = useState(false);
  const data = useRef({ points, highlight });
  data.current = { points, highlight };

  useEffect(() => {
    if (!el.current) return;
    const container = el.current;
    const made = createMap(
      container,
      { interactive: false, center: target.center, zoom: target.zoom },
      (m) => {
        m.addSource(SOURCE, { type: "geojson", data: collection(data.current.points) });
        m.addSource(HIGHLIGHT, { type: "geojson", data: highlightData(data.current.highlight) });
        m.addLayer({
          id: SOURCE,
          type: "circle",
          source: SOURCE,
          paint: { "circle-radius": ["interpolate", ["linear"], ["zoom"], 6, 5.5, 10, 9], "circle-color": colorExpression(), "circle-stroke-color": "#ffffff", "circle-stroke-width": 2, "circle-opacity": 0.95 },
        });
        m.addLayer({
          id: HIGHLIGHT,
          type: "circle",
          source: HIGHLIGHT,
          paint: { "circle-radius": 12, "circle-color": "rgba(225, 29, 46, 0.18)", "circle-stroke-color": "#e11d2e", "circle-stroke-width": 3 },
        });
      },
      "dark",
    );
    if (!made) {
      setFailed(true);
      return;
    }
    made.map.setPadding(padding(container, target.section));
    map.current = made.map;
    return () => {
      map.current = null;
      made.dispose();
    };
    // The map is made once; later changes go through the effects below.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  // Data arrives after the map (or changes): update the sources.
  useEffect(() => {
    const m = map.current;
    if (!m?.isStyleLoaded()) return;
    (m.getSource(SOURCE) as maplibregl.GeoJSONSource | undefined)?.setData(collection(points));
    (m.getSource(HIGHLIGHT) as maplibregl.GeoJSONSource | undefined)?.setData(highlightData(highlight));
  }, [points, highlight]);

  useEffect(() => {
    const m = map.current;
    if (!m || !el.current) return;
    m.easeTo({ center: target.center, zoom: target.zoom, padding: padding(el.current, target.section), duration: reducedMotion() ? 0 : 1400, essential: false });
  }, [target.center, target.zoom, target.section]);

  if (failed) {
    return <div aria-hidden className="fixed inset-0 -z-0 bg-gradient-to-br from-accent/15 via-transparent to-accent-2/10" />;
  }
  return (
    // MapLibre makes its container position: relative, so the fixed layer is a wrapper.
    <div aria-hidden className={`pointer-events-none fixed inset-0 transition-opacity duration-700 ${target.dim ? "opacity-35" : "opacity-100"}`}>
      <div ref={el} className="h-full w-full" />
    </div>
  );
}

function collection(points: LandingStats["points"]): FeatureCollection {
  return {
    type: "FeatureCollection",
    features: points.map((p) => ({ type: "Feature", properties: { discipline: p.discipline }, geometry: { type: "Point", coordinates: [p.lng, p.lat] } })),
  };
}

function highlightData(at: LngLat | null): FeatureCollection {
  return { type: "FeatureCollection", features: at ? [{ type: "Feature", properties: {}, geometry: { type: "Point", coordinates: at } }] : [] };
}
