(ns groundwork-controls.settings
  "groundwork-controls's start settings, as a malli shape, checked before
   anything starts. Nothing has a default: every key is written out, nil
   where nothing applies, and a missing or unknown one refuses, named,
   with every other problem at once (:groundwork-controls/bad-settings)."
  (:require
   [groundwork-controls.shortcuts :as shortcuts]
   [malli.core :as malli]
   [malli.error :as malli-error]))

(def ^:private event-shape
  [:and vector? [:fn {:error/message "should be a re-frame event, [:its/name …]"} #(keyword? (first %))]])

(def shortcut-shape
  "One shortcut, every key written out:
   :id: its name, :flex/search.
   :keys: {:keyboard keys-or-nil :gamepad button-or-nil}, at least one:
   keyboard keys as text (\"Mod+K\", \"Shift+P\", \"?\"; Mod is Cmd on a
   Mac, Ctrl elsewhere), a gamepad button by where it sits (:south,
   :right-bumper, :menu …, groundwork-controls.shortcuts/buttons).
   :event: the event a press dispatches, or nil for a :hold.
   :hold: the event dispatched with true when the key or button goes
   down and false when it comes up (or the window loses focus), or nil
   for an :event.
   :where: :everywhere, an area (a keyword with no namespace: the
   namespace of the page names, :flex for :flex/orders) or a set of page
   names.
   :group: the text key of its heading in a list of shortcuts.
   :text: the text key of what it does."
  [:map {:closed true}
   [:id :qualified-keyword]
   [:keys [:map {:closed true}
           [:keyboard [:maybe :string]]
           [:gamepad [:maybe :keyword]]]]
   [:event [:maybe event-shape]]
   [:hold [:maybe event-shape]]
   [:where [:or [:= :everywhere]
                [:and :keyword [:fn {:error/message "should be an area, a keyword with no namespace"} #(nil? (namespace %))]]
                [:set :qualified-keyword]]]
   [:group :qualified-keyword]
   [:text :qualified-keyword]])

(def settings-shape
  ":groundwork-controls/start's settings, every key required:
   :shortcuts: every shortcut (shortcut-shape), [] for none, checked
   together (groundwork-controls.shortcuts/find-problems).
   :platform: :mac or :other: which key Mod is (Cmd or Ctrl) and how
   keys are shown; groundwork-controls.api/find-platform reads the
   browser's.
   :find-page-name: (fn [db]) -> the name of the page shown, or nil: where
   a shortcut works is read by it (groundwork's: groundwork-screens's
   page).
   :navigation: {:keyboard? :gamepad?}: whether the arrow keys, and the
   pad's d-pad, left stick, :south and :east, move and press the
   highlight (groundwork-controls.navigation).
   :gamepad: nil for no pads, or {:deadzone :first-repeat-ms :repeat-ms}:
   how far the left stick tilts before it counts as the d-pad (0 to 1),
   and how soon a held direction moves again, the first time and then."
  [:map {:closed true}
   [:shortcuts [:vector shortcut-shape]]
   [:platform [:enum :mac :other]]
   [:find-page-name fn?]
   [:navigation [:map {:closed true} [:keyboard? :boolean] [:gamepad? :boolean]]]
   [:gamepad [:maybe [:map {:closed true}
                      [:deadzone [:double {:min 0.0 :max 1.0}]]
                      [:first-repeat-ms [:int {:min 0}]]
                      [:repeat-ms [:int {:min 1}]]]]]])

(defn check-settings
  "Returns the settings; throws {:type :groundwork-controls/bad-settings
   :errors …} with every problem at once, the shortcuts' together under
   :shortcuts."
  [settings]
  (let [errors (if-let [explanation (malli/explain settings-shape settings)]
                 (malli-error/humanize explanation)
                 (when-let [problems (shortcuts/find-problems (:shortcuts settings) (:navigation settings))]
                   {:shortcuts problems}))]
    (when errors
      (throw (ex-info (str "The settings have problems: " (pr-str errors))
                      {:type :groundwork-controls/bad-settings :errors errors}))))
  settings)
