# No jumping over what stands in front; a notes box lets go

Date: 2026-12-16 (#2629)

In a Flex detail panel, ↓ from the close button at the top corner went
straight to the notes box at the foot of the form: the notes box is wide and
lines up with the button, the phone field above it misses the button by one
pixel, and "in line first, however far" picked the notes box over the
fields in between. Then the highlight was stuck: a textarea kept all four
arrows, empty or not.

- A move goes to the one in line, unless something in the cone stands in
  front of it, in its own column (or row): then to that, nearest first.
  ✕ → ↓ lands on the first field below it.
- A textarea keeps ← and → only while its cursor can move that way, and ↑
  and ↓ only while there is a line above or below the cursor. An empty one
  keeps nothing, like a one-line field at its ends.
