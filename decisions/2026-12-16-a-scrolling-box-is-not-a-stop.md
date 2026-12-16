# A scrolling box that holds controls is not a stop

Date: 2026-12-16 (#2629)

Some scrolling boxes take the focus themselves, so the keyboard can scroll
them (Silk's ScrollView in IR's detail panels: tabindex 0, role region).
It held every field of the panel, and the highlight landed on the box and
stayed there: the move skips what is inside the highlighted element, so the
fields below were out of reach.

A focusable box that scrolls and holds controls is not a place the highlight
lands on. The highlight goes to the controls in it, and the box scrolls to
show each one (reveal). A scrolling box with nothing to press in it (a text
to read) stays a stop, so it can still be scrolled with the keys.
