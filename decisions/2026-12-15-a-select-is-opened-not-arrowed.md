# A closed select is opened with Space, not by the arrows

> The user's finding, 2026-12-15, on Iron Rainbow's customizer (#2629): "down arrow opens the render resolution select, only space should". Since v0.1.10.

**Decision:** a closed select keeps no arrow: the arrows move the highlight past it (and, taken by navigation, don't open it or change its value, which Chrome does on ↓ on Linux and Windows). Space or Enter opens it (the browser's own), and a pad's press opens it too (showPicker: a click doesn't open a select). An open select's list is the browser's own: its arrows stay there.

**Instead of:** a select keeping all four arrows: moving through a page opened every select on the way, or changed it.

**Since v0.1.11, sliders too** (the user, the same day: "can't quit slider"): a slider keeps only the two arrows along it, to step its value (← → lying flat, ↑ ↓ standing: aria-orientation vertical or taller than wide); the other two move the highlight on. A pad's d-pad steps it the same way.
