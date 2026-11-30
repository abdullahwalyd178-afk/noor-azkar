# UI redesign, popup controls, azkar toggles (v14)

Branch: feature/ui-redesign-popup-controls (from main b1a9789). Not merged.

## Changed
- Home: top bar with settings gear, green next-prayer hero card with live countdown (stops when the screen is paused) and the five prayer times; daily wird card (5 groups: morning, evening, sleep, after prayer, ayat); quick tiles (morning, evening, hadith, search, Qibla, tasbeeh). Popup on/off and frequency moved to a card below. Older cards remain below.
- Themes: 4 new colour themes (amber, pink, sky blue, mushaf yellow) added to the 5 existing.
- Small popup (settings): width, height, vertical position, horizontal position, font size, opacity, duration, reset button, "try now".
- What the popup shows: switches for azkar, duas and "added by me". The dhikr/dua split is a display category by opening words (اللهم، رب، ربنا، يا مقلب، لا إله إلا أنت سبحانك). It never changes any text.
- Qibla screen: bearing and distance computed offline from the selected city or coordinates, live arrow if the phone has a rotation sensor (magnetic heading, approximate).

## Not changed
No religious text, grade or classification changed (test_ui_features checks the data files equal main). No INTERNET permission. Package, key, minSdk, targetSdk unchanged.

## Not done (needs internet, big data or a decision)
Full Quran reader, "Ask Islam" assistant, image studio, per-prayer notification switches list, user-defined wird groups.
