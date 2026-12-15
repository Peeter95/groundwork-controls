# groundwork-controls is its own library: every device's shortcuts in one list

> The user's decision, 2026-12-15 (Iron Rainbow #2629: "a keyboard shortcuts module"; then "groundwork should have the gamepad too, PlayStation and Xbox, in every app I build"). Since v0.1.0.

**What was wrong:** an app had no place for keyboard shortcuts or gamepads. Iron Rainbow grew seventeen `keydown` listeners on the window, each in its own component, and a gamepad navigator for its customizer only; nothing listed them, two could take the same keys unnoticed, and a hand-written list of shortcuts advertised keys no code handled.

**Decision:** a library of its own, `groundwork-controls`, browser only, over re-frame:

- **One list for every device.** A shortcut is a map with every key written out: `:id`, `:keys {:keyboard :gamepad}`, `:event` or `:hold`, `:where`, `:group`, `:text`. One listener for the keyboard, one frame loop for a pad.
- **A pad's button is named by where it sits**, on the standard layout every browser gives every pad (`:south` is A on Xbox, ✕ on PlayStation, B on a Switch Pro). One binding works on every pad; the label shown is the pad in the person's hands'.
- **Navigation by position**, lifted from Iron Rainbow's gamepad navigator, which worked: the arrows, the d-pad and the left stick move the browser's focus to the nearest button in the direction, by where things are on the screen, not by tab order. A panel that disappears or content that changes needs no wiring.
- **Checked at the start, together**: keys that are no keys, a button no pad has, an id twice, neither device, an event and a hold both or neither, a browser's key, navigation's keys, two shortcuts on the same keys where both work.
- **The page shown is handed in** (`:find-page-name`, a function of the db), as groundwork-screens is handed its store: groundwork-controls requires no other groundwork library.

**Why:** keyboard and pads are one job, "what does this input do here", for every app Paul builds; together with navigation it is some 800 lines, too big and too separate to live inside groundwork-screens, which only had to tell it the page.

**Instead of:**
- **inside groundwork-screens** (where the keyboard part first went, in v0.10.2): it grew past what screens is for; screens v0.10.3 gives it back and keeps only `find-page`
- **an Xbox list and a PlayStation list:** the same buttons twice, drifting apart; the labels already say "A" or "✕"
- **regions and tab order for navigation:** they must be declared and kept right as panels come and go; position needs nothing
- **a person's own keys now:** nobody asked yet; an event that swaps the keys, checked the same way, adds it later
