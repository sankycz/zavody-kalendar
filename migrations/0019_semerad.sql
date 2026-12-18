-- Liqui Moly Racing Days (Semerád Rally Team): a winter series of seven amateur
-- races (no licence needed) on the closed circuit of Driving Camp Kooperativa
-- Sosnová u České Lípy, October 2026 to April 2027. Asked for by the owner on
-- 2026-12-18 (https://www.semeradrally.cz/racing-day, no robots.txt: 404).
-- The page draws itself in the browser: the dates are only in the site's
-- content API, so the source is that JSON (pipeline: jsonToText), not the page.
-- It names the next date ("Aktuální termín 16.1.2027"), the past ones and the
-- last race ("10.4.2026", a typo for 2027); the other dates come as the
-- organizer adds them. The same URL serves next season (rollover rule 1).
-- Season 2027: the races still ahead are in 2027 (2026 is within ±1 year).
-- Organizer's own calendar: priority next to the other series (22–30).
INSERT INTO sources (id, provider, name, url, season, kind, priority) VALUES
  ('semerad-2027', 'semerad', 'Liqui Moly Racing Days – Semerád Rally Team, okruh Driving Camp Kooperativa Sosnová (obec Sosnová, Liberecký kraj)',
   'https://www.semeradrally.cz/api/content', 2027, 'html', 28);
