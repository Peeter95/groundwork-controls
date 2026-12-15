# A button in the same row comes first

> The user's finding, 2026-12-15, on Iron Rainbow's customizer (#2629): the arrows "don't jump through the settings button". Since v0.1.3. Changes in part [groundwork-controls is its own library](2026-12-15-groundwork-controls-is-its-own-library.md) (the score, lifted from the customizer's gamepad navigator).

**What was wrong:** the next button was the one with the lowest score, distance along plus twice the distance sideways. From the Look panel's ✕, → went up to the header's Set ZIP (near, a little above) instead of across to the page's ⋮ in the same row.

**Decision:** moving left or right, the buttons sharing the highlight's row come first, however far; then the others. Up and down, its column. The score orders each group.

**Why:** a row is what a person sees and expects → to follow; a nearer button in another row is one ↑ or ↓ away.

**Instead of:**
- **a heavier sideways weight:** any weight loses to some layout; the row rule doesn't
