# Moving through a page never changes a value

> The user's finding, 2026-12-15, on Iron Rainbow's customizer (#2629): the arrows "mean different things" in a quantity field, which only Tab could leave. Since v0.1.5.

**What was wrong:** a number field kept the arrows, and its ↑ ↓ step its value. A highlight walked down the Part panel landed in the quantity, stayed there, and each ↓ lowered the quantity: moving around changed the order.

**Decision:** a number field keeps no arrow. The arrows move the highlight past it, and never step it (navigation takes the key, so the browser doesn't). Typing digits still works, and the field's own − and + buttons. A slider (input type=range) keeps its arrows: stepping is what it is for.

**Instead of:** a number field keeping ↑ ↓: a walk through the page would edit it.
