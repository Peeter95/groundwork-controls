(ns groundwork-controls.api
  "Controls: the keyboard and gamepads, for a re-frame app. Every
   shortcut is declared once, for every device; one listener for the
   keyboard and one loop for a pad dispatch them on the pages they work
   on; the arrow keys, the d-pad and the left stick move a highlight
   through the page by where things are on the screen. A list of the
   page's shortcuts (a ? sheet) and a hint beside a button read the same
   list, so they show only what runs, labelled for the device in use: ⌘K
   or Ctrl+K, A on an Xbox pad, ✕ on a PlayStation one.

     (rf/dispatch-sync
      [:groundwork-controls/start
       {:shortcuts      [{:id    :flex/search
                          :keys  {:keyboard \"Mod+S\" :gamepad :north}   ; one of them may be nil
                          :event [:flex.spotlight/toggle] :hold nil     ; or :hold [:labs.scene/rotate], told true and false
                          :where :flex                                   ; :everywhere, an area or #{page names}
                          :group :shortcuts/general :text :shortcuts/search}]
        :platform       (controls/find-platform)                         ; :mac or :other
        :find-page-name (fn [db] (:name (screens/find-page db)))         ; where a shortcut works
        :navigation     {:keyboard? true :gamepad? true}                 ; arrows, d-pad, stick move the highlight
        :gamepad        {:deadzone 0.5 :first-repeat-ms 380 :repeat-ms 140}}])   ; nil for no pads

     @(rf/subscribe [:groundwork-controls/shortcuts-of-page])
     ;=> the page's shortcuts in their order, each with :keyboard-shown \"⌘S\"
     ;   and :gamepad-shown \"Y\" (\"△\" on a PlayStation pad), nil without
     @(rf/subscribe [:groundwork-controls/keys-of :flex/search])   ;=> \"⌘S\" (or \"Y\" while a pad is used), nil where it doesn't work
     @(rf/subscribe [:groundwork-controls/device])   ;=> nil, {:kind :keyboard} or {:kind :gamepad :family :playstation}
     (controls/show-keys \"Mod+Shift+K\" :mac)       ;=> \"⇧⌘K\"
     (controls/show-button :south :playstation)     ;=> \"✕\"

   Refused at the start (:groundwork-controls/bad-settings, with every
   problem): keyboard keys that are no keys, a button no pad has, one id
   twice, a shortcut with neither device, an event and a hold both or
   neither, a key the browser keeps (Mod+W, Mod+T …), the arrows while
   navigation has the keyboard, the d-pad, :south or :east while it has
   pads, and two shortcuts on the same keys or button that can work on
   one page.

   While a key goes into a field only shortcuts with Mod or Alt run. The
   highlight is the browser's focus; while keys or a pad move it, <html>
   carries data-controls-device=\"keyboard\" or \"gamepad\" for the app's
   focus ring. An element that keeps its own arrows (a multi-line field,
   a select, a slider, a list box, a menu, a grid, a canvas,
   [data-controls-own-arrows]) keeps them; a one-line text field keeps ←
   and → for its cursor, and ↑ ↓ leave it. [data-controls-start] marks where a first move starts."
  (:require
   [groundwork-controls.events]
   [groundwork-controls.settings :as settings]
   [groundwork-controls.shortcuts :as shortcuts]
   [groundwork-controls.start]))

(def settings-shape ":groundwork-controls/start's settings (groundwork-controls.settings)." settings/settings-shape)

(def buttons "A gamepad's buttons, by name, in the standard layout's order." shortcuts/buttons)

(defn show-keys
  "Keyboard keys as the person's keyboard shows them: (show-keys
   \"Mod+Shift+K\" :mac) -> \"⇧⌘K\", on :other \"Ctrl+Shift+K\";
   \"ArrowLeft\" -> \"←\"."
  [keys-text platform]
  (shortcuts/show-keys keys-text platform))

(defn show-button
  "A gamepad button as a pad of this family labels it: (show-button
   :south :xbox) -> \"A\", :playstation \"✕\", :switch \"B\"."
  [button family]
  (shortcuts/show-button button family))

(defn find-platform
  "The browser's platform, for the start's :platform: :mac on a Mac, an
   iPhone or an iPad, :other elsewhere."
  []
  (let [platform (or (some-> js/navigator .-userAgentData .-platform) (.-platform js/navigator) "")]
    (if (re-find #"(?i)mac|iphone|ipad" platform) :mac :other)))
