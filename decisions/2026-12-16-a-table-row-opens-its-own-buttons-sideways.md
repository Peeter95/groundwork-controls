# A table row opens its own buttons sideways

Date: 2026-12-16 (#2629)

A highlighted table row (`tr`, `[role=row]`) can hold buttons of its own: a
delete at its end. The usual move skips everything inside the highlighted
element (a card's own parts are not its neighbours), so those buttons were
out of reach of the arrows and a pad.

In a row:

- right from the row goes to its first button;
- left and right from one of its buttons move along the row;
- left past the first goes back out to the row; right past the last stays.

Up and down stay the usual rule: they move between rows. Only rows get this:
a card with a menu inside keeps moving card to card, so a grid of looks is
walked the same as before.
