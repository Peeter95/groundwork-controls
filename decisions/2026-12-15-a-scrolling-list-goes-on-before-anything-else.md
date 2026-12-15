# A scrolling list goes on before anything else

> The user's finding, 2026-12-15, on Iron Rainbow's customizer (#2629): ↓ didn't go on down the Part panel. Since v0.1.4.

**What was wrong:** only buttons on screen took part. In a panel that scrolls, the rest of the list is below the fold, so ↓ from its last visible row jumped to a button pinned at the bottom of the window (Confirm your ZIP) instead of going on down the list.

**Decision:** a button scrolled out of sight inside a scrolling area that is itself on screen takes part; focusing it scrolls it into view. Buttons in the highlight's own scrolling area come first, before the row rule: a list is walked to its end, then the highlight leaves it.

**Instead of:** scrolling the list first and moving on the next press: two presses for one step, and the pinned button would still win the first.
