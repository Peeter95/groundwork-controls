# One thing, many keys; navigation is declared in the same list

> The user's decision, 2026-12-15, after trying v0.1.1 on Iron Rainbow's customizer (#2629): "one thing can have multiple shortcuts", and Tab and Shift+Tab "should be among the shortcuts, so it's all handled in one place, nothing accidental". Since v0.1.2. Changes in part [groundwork-controls is its own library](2026-12-15-groundwork-controls-is-its-own-library.md).

**What was wrong:** a shortcut had one keyboard key and one button. Navigation was two switches (`{:keyboard? :gamepad?}`) with its keys written inside the library: the arrows, the d-pad, A and B; Tab, Enter and Escape worked because the browser does them, which nothing said. And a one-line text field kept ← and → for its cursor, so a highlight that landed in a search box in a row of buttons could leave it only with Tab.

**Decision:**

- **Every key and button a thing has:** `:keys {:keyboard [...] :gamepad [...]}`, `[]` for none on a device.
- **Navigation is declared**, every action written out with its keys and buttons: `:up :down :left :right :next :previous :press :back`. Tab, Shift+Tab, Enter, Space and Escape are declared with the actions the browser does with them (`:next`, `:previous`, `:press`, `:back`) and left to the browser; any other key or button bound to an action is the library's (a pad's button for `:next` moves through the page's order).
- **Checked together:** a key or button bound twice where both work is refused, a shortcut against navigation as against another shortcut.
- **Listed together:** `[:groundwork-controls/navigation]` gives navigation's keys as each device shows them, for a sheet's moving-around rows.
- **A one-line field lets go at its edges:** ← at the start and → at the end leave it, as ↑ and ↓ always do.

**Why:** what a key does should be read in one place, and a key nobody declared shouldn't do something nobody can see; the browser's own keys are part of how a page is used, so they are in the list too, without being done twice.

**Instead of:**
- **the library taking Tab over** (its own page order): the browser's is right, and a form's order is the browser's to keep
- **leaving the browser's keys out of the list:** they work, but nobody could see or check them
- **a field keeping ← → until Tab:** a row with a search box in it could not be crossed with the arrows
