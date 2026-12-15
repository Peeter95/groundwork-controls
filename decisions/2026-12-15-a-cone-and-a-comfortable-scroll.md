# Off to the side only within a cone; the highlight scrolls to the middle

> The user's findings, 2026-12-15, watching a tour on Iron Rainbow's customizer (#2629). Since v0.1.6.

**What was wrong:** ← from a button at a panel's left edge (Choose Location) jumped far up to a tile a little to its left (Downhill): with nothing in its row, any button whose right edge was left of its middle counted, however far up. And a highlight moved into a list's hidden part was scrolled just into sight, flush at the edge: it hardly looked like scrolling, with a pad least of all.

**Decision:**
- A button off the highlight's row (or column) counts only within a cone: at most twice as far sideways as along the direction (about 63°). Nothing in it: the highlight stays.
- A highlighted button out of its list's view, or nearer its edge than 64 px, is scrolled to the middle of the list, smoothly.

**Instead of:** scrolling only to the nearest edge (the browser's default): the next step's button stays hidden until it is reached.
