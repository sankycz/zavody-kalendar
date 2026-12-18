import { StrictMode } from "react";
import { createRoot } from "react-dom/client";
import { App } from "./App.tsx";
import { entryRedirect } from "../../src/shared/routes.ts";
import { isStandalone, registerServiceWorker } from "./offline/client.ts";
import { todayInPrague } from "./offline/plan.ts";
import { getPrefs, pruneFavorites } from "./prefs.ts";
import "./index.css";

// "/" is the landing page on the first visit; later, and in the app added to the home
// screen, the calendar as the visitor left it. Old "/?<filters>" links go to the calendar.
const entry = entryRedirect(window.location.pathname, window.location.search, { ...getPrefs(), standalone: isStandalone() });
if (entry) window.history.replaceState(window.history.state, "", entry);
pruneFavorites(todayInPrague());

createRoot(document.getElementById("root")!).render(
  <StrictMode>
    <App />
  </StrictMode>,
);

registerServiceWorker();
