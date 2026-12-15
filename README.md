# groundwork-controls

The keyboard and gamepads, for a re-frame app: like a game's **Controls** screen, every shortcut declared once for every device, in one list. One listener for the keyboard and one loop for a pad dispatch them on the pages they work on; the arrow keys, the d-pad and the left stick move a highlight through the page by where things are on the screen. A list of the page's shortcuts (a `?` sheet) and a hint beside a button read the same list, so they show only what runs, labelled for the device in the person's hands: `⌘K` or `Ctrl+K`, **A** on an Xbox pad, **✕** on a PlayStation one, **B** on a Switch Pro.

Browser only, ClojureScript. One of the [groundwork](https://github.com/p4ulcristian/groundwork) libraries; groundwork starts it for its apps (`start-app!`'s `:controls`), any re-frame app can start it itself.

```clojure
io.github.p4ulcristian/groundwork-controls {:git/tag "v0.1.1" :git/sha "29f27d8"}
```

## A shortcut

```clojure
{:id    :flex/search                               ; its name
 :keys  {:keyboard "Mod+S"                         ; Mod is Cmd on a Mac, Ctrl elsewhere; nil for none
         :gamepad  :north}                         ; a button by where it sits; nil for none
 :event [:flex.spotlight/toggle]                   ; dispatched once per press
 :hold  nil                                        ; or the event told true down and false up (instead of :event)
 :where :flex                                      ; :everywhere, an area (the namespace of page names) or #{page names}
 :group :shortcuts/general                         ; its heading's text key in a list
 :text  :shortcuts/search}                         ; what it does, a text key
```

Keyboard keys are text, modifiers then the key: `"Mod+K"`, `"Shift+P"`, `"?"`, `"F"`. A letter matches whatever its case; a symbol (`?`, `/`) is the character typed, so its Shift is neither written nor compared. Gamepad buttons are named by **where they sit** on the standard layout every browser gives every pad, so one binding works on every pad: `:south :east :west :north :left-bumper :right-bumper :left-trigger :right-trigger :view :menu :left-stick :right-stick :up :down :left :right :home`.

## The api

| name | does |
|---|---|
| `[:groundwork-controls/start settings]` | every setting required (`settings-shape`): `:shortcuts` (`[]` for none), `:platform` (`(controls/find-platform)`: `:mac` or `:other`), `:find-page-name` (`(fn [db])` -> the page shown's name, or nil), `:navigation` `{:keyboard? :gamepad?}`, `:gamepad` (nil for no pads, or `{:deadzone 0.5 :first-repeat-ms 380 :repeat-ms 140}`). Checked first, the shortcuts together: refused with every problem (`:groundwork-controls/bad-settings`) for keys that are no keys, a button no pad has, one id twice, a shortcut with neither device, an event and a hold both or neither, a key the browser keeps (`Mod+W`, `Mod+T` …), the arrows while navigation has the keyboard, the d-pad, `:south` or `:east` while it has pads, two shortcuts on the same keys or button that can work on one page. A second start replaces the first, its listeners, and lets go of its holds. |
| `[:groundwork-controls/shortcuts-of-page]` (sub) | the page's shortcuts in their order, each with `:keyboard-shown` (`"⌘S"`, `"Ctrl+S"`) and `:gamepad-shown` (the pad in use's label, an Xbox pad's when none is), nil without keys for that device: what a `?` sheet draws |
| `[:groundwork-controls/keys-of id]` (sub) | one shortcut's keys as shown for the device used last (the pad's while a pad is used), nil where it doesn't work: a hint beside a button |
| `[:groundwork-controls/device]` (sub) | nil, `{:kind :keyboard}` or `{:kind :gamepad :family :xbox}` (`:playstation`, `:switch`): the device used last |
| `show-keys`, `show-button` | `(controls/show-keys "Mod+Shift+K" :mac)` -> `"⇧⌘K"`; `(controls/show-button :south :playstation)` -> `"✕"` |
| `find-platform`, `buttons`, `settings-shape` | the browser's platform; the pad's buttons by name; the start's settings |

## Keys, pads and the highlight

- A press dispatches its shortcut's `:event` once (a key held down doesn't repeat it) and prevents the browser's own action. A `:hold` is told `true` when the key or button goes down and `false` when it comes up, or when the window loses focus while it is held.
- While a key goes into a field (an input, a textarea, a select, an editable element) only a shortcut with Mod or Alt runs: a plain `?` is text there.
- **The highlight** is the browser's focus, moved by where things are on the screen, not by tab order: the nearest button in the direction, one in the same row or column before one off to the side. A panel that disappears or content that changes needs no wiring: the next move starts at the button nearest to where the highlight was, else at `[data-controls-start]`, else at the first. While a dialog is open only its buttons count. With `:navigation {:keyboard? true}` the arrows move it (held, it moves on) and the browser's own Enter, Space and Escape press and close; with `{:gamepad? true}` the d-pad and the left stick move it, `:south` presses, `:east` goes back (closes the dialog). An element that keeps its own arrows keeps them: a multi-line field, a select, a slider, a list box, a menu, a grid, a canvas, anything inside `[data-controls-own-arrows]`; a one-line text field keeps ← and → for its cursor, and ↑ ↓ leave it, so a highlight that lands in one is never stuck.
- While keys or a pad move the highlight, `<html>` carries `data-controls-device="keyboard"` or `"gamepad"`; a pointer clears it. The focus ring is the app's stylesheet's: `[data-controls-device] :focus { … }`.

## Tests

`npm install && npx shadow-cljs compile test` (node).

Why each part is as it is: [`decisions/`](decisions/README.md).
