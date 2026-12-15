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
                          :keys  {:keyboard [\"Mod+S\" \"Mod+K\"]          ; every key and button that does it
                                  :gamepad  [:north]}                    ; [] for none on a device
                          :event [:flex.spotlight/toggle] :hold nil     ; or :hold [:labs.scene/rotate], told true and false
                          :where :flex                                   ; :everywhere, an area or #{page names}
                          :group :shortcuts/general :text :shortcuts/search}]
        :navigation     {:up       {:keyboard [\"ArrowUp\"]    :gamepad [:up]}       ; move the highlight by position
                         :down     {:keyboard [\"ArrowDown\"]  :gamepad [:down]}
                         :left     {:keyboard [\"ArrowLeft\"]  :gamepad [:left]}
                         :right    {:keyboard [\"ArrowRight\"] :gamepad [:right]}
                         :next     {:keyboard [\"Tab\"]        :gamepad []}          ; the page's order; Tab is the browser's
                         :previous {:keyboard [\"Shift+Tab\"]  :gamepad []}
                         :press    {:keyboard [\"Enter\" \"Space\"] :gamepad [:south]}   ; Enter, Space: the browser's
                         :back     {:keyboard [\"Escape\"]     :gamepad [:east]}}        ; Escape: what is open hears it
        :platform       (controls/find-platform)                         ; :mac or :other
        :find-page-name (fn [db] (:name (screens/find-page db)))         ; where a shortcut works
        :zones          \"aside, nav, [data-controls-zone]\"               ; panels the highlight stays in until their edge; nil for none
        :gamepad        {:deadzone 0.5 :first-repeat-ms 380 :repeat-ms 140}}])   ; nil for no pads

     @(rf/subscribe [:groundwork-controls/shortcuts-of-page])
     ;=> the page's shortcuts in their order, each with :keyboard-shown [\"⌘S\" \"⌘K\"]
     ;   and :gamepad-shown [\"Y\"] ([\"△\"] on a PlayStation pad)
     @(rf/subscribe [:groundwork-controls/navigation])   ;=> {:up {:keyboard-shown [\"↑\"] :gamepad-shown [\"D-pad ↑\"]} …}
     @(rf/subscribe [:groundwork-controls/keys-of :flex/search])   ;=> \"⌘S\" (\"Y\" while a pad is used), nil where it doesn't work
     @(rf/subscribe [:groundwork-controls/device])   ;=> nil, {:kind :keyboard} or {:kind :gamepad :family :playstation}
     (controls/show-keys \"Mod+Shift+K\" :mac)       ;=> \"⇧⌘K\"
     (controls/show-button :south :playstation)     ;=> \"✕\"

   Refused at the start (:groundwork-controls/bad-settings, with every
   problem): keyboard keys that are no keys, a button no pad has, one id
   twice, a shortcut with no keys, an event and a hold both or neither,
   a key the browser keeps (Mod+W, Mod+T …), and one key or button bound
   twice where both work, shortcuts and navigation together (navigation
   works everywhere).

   While a key goes into a field only shortcuts with Mod or Alt run. The
   highlight is the browser's focus; while keys or a pad move it, <html>
   carries data-controls-device=\"keyboard\" or \"gamepad\" for the app's
   focus ring. An element that keeps its own arrows (a multi-line field,
   a select, a slider, a list box, a menu, a grid, a canvas,
   [data-controls-own-arrows]) keeps them; a one-line text field keeps ←
   and → while its cursor can still move that way: ↑ ↓, ← at its start
   and → at its end leave it. [data-controls-start] marks where a first
   move starts."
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
