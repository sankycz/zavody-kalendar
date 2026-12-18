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

/** On wide screens the text sits on the left: keep what the map shows to the right of it. */
function padding(el: HTMLElement): maplibregl.PaddingOptions {
  const wide = el.clientWidth >= 1024;
  return { top: 0, bottom: 0, right: 0, left: wide ? Math.round(el.clientWidth * 0.45) : 0 };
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
          paint: { "circle-radius": ["interpolate", ["linear"], ["zoom"], 6, 4, 10, 7], "circle-color": colorExpression(), "circle-stroke-color": "#ffffff", "circle-stroke-width": 1.5, "circle-opacity": 0.95 },
        });
        m.addLayer({
          id: HIGHLIGHT,
          type: "circle",
          source: HIGHLIGHT,
          paint: { "circle-radius": 12, "circle-color": "rgba(225, 29, 46, 0.18)", "circle-stroke-color": "#e11d2e", "circle-stroke-width": 3 },
        });
      },
    );
    if (!made) {
      setFailed(true);
      return;
    }
    made.map.setPadding(padding(container));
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
    m.easeTo({ center: target.center, zoom: target.zoom, padding: padding(el.current), duration: reducedMotion() ? 0 : 1400, essential: false });
  }, [target.center, target.zoom]);

  if (failed) {
    return <div aria-hidden className="fixed inset-0 -z-0 bg-gradient-to-br from-accent/15 via-transparent to-accent-2/10" />;
  }
  return (
    <div
      ref={el}
      aria-hidden
      className={`pointer-events-none fixed inset-0 transition-opacity duration-700 ${target.dim ? "opacity-35" : "opacity-100"}`}
    />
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
