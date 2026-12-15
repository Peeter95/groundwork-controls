(ns groundwork-controls.shortcuts
  "Shortcuts as data, for every device: what a shortcut's keys are on a
   keyboard and on a gamepad, where it works, the problems refused at the
   start, and the keys as a person reads them.

   Keyboard keys are text: modifiers, then the key, joined by +:
   \"Mod+K\", \"Shift+P\", \"?\", \"F\". Mod is Cmd on a Mac and Ctrl
   elsewhere. A letter matches whatever its case; a symbol (? / [) is the
   character typed, so the Shift that makes it is neither written nor
   compared.

   Gamepad buttons are named by where they sit on the standard layout
   every browser gives every pad, not by what is printed on them: the
   bottom face button is :south on an Xbox pad (A), a PlayStation pad (✕)
   and a Switch Pro (B) alike. show-button gives the label of the pad in
   the person's hands."
  (:require
   [clojure.string :as str]))

;; ─── keyboard keys ───────────────────────────────────────────────────────────

(def ^:private modifier-names {"mod" :mod "shift" :shift "alt" :alt})

(defn- symbol-key?
  "One character that is no letter and no digit: ? / [ . The character
   typed already says whether Shift was down."
  [k]
  (and (= 1 (count k)) (not (re-matches #"[a-z0-9]" k))))

(defn parse-keys
  "\"Mod+Shift+K\" -> {:mod true :shift true :alt false :key \"k\"}, nil
   for text that is no keys (an unknown modifier, one twice, no key). A
   symbol's :shift is nil: it is not compared."
  [text]
  (let [parts (str/split (str text) #"\+" -1)
        key   (str/lower-case (last parts))
        mods  (map str/lower-case (butlast parts))]
    (when (and (seq key) (every? modifier-names mods) (= (count mods) (count (distinct mods))))
      (let [held (set (map modifier-names mods))]
        {:mod   (contains? held :mod)
         :shift (if (symbol-key? key) nil (contains? held :shift))
         :alt   (contains? held :alt)
         :key   key}))))

(defn typed-key
  "The key of a keydown or keyup, lower case. With Alt down a Mac types
   another character (Alt+P is π): the physical letter or digit is read
   then."
  [^js e]
  (let [code (str (.-code e))]
    (if (and (.-altKey e) (re-matches #"(Key[A-Z]|Digit[0-9])" code))
      (str/lower-case (subs code (dec (count code))))
      (str/lower-case (str (.-key e))))))

(defn pressed
  "A keydown as parse-keys gives keys, on this platform: Mod is the Cmd
   key on :mac, Ctrl on :other."
  [^js e platform]
  (let [key (typed-key e)]
    {:mod   (boolean (if (= :mac platform) (.-metaKey e) (.-ctrlKey e)))
     :shift (if (symbol-key? key) nil (boolean (.-shiftKey e)))
     :alt   (boolean (.-altKey e))
     :key   key}))

;; ─── gamepad buttons ─────────────────────────────────────────────────────────

(def buttons
  "The standard layout's buttons, by index (the Gamepad API's standard
   mapping), each named by where it sits."
  [:south :east :west :north
   :left-bumper :right-bumper :left-trigger :right-trigger
   :view :menu :left-stick :right-stick
   :up :down :left :right
   :home])

(def button-names (set buttons))

(def ^:private labels
  {:xbox        {:south "A" :east "B" :west "X" :north "Y"
                 :left-bumper "LB" :right-bumper "RB" :left-trigger "LT" :right-trigger "RT"
                 :view "View" :menu "Menu" :left-stick "LS" :right-stick "RS" :home "Xbox"}
   :playstation {:south "✕" :east "○" :west "□" :north "△"
                 :left-bumper "L1" :right-bumper "R1" :left-trigger "L2" :right-trigger "R2"
                 :view "Create" :menu "Options" :left-stick "L3" :right-stick "R3" :home "PS"}
   :switch      {:south "B" :east "A" :west "Y" :north "X"
                 :left-bumper "L" :right-bumper "R" :left-trigger "ZL" :right-trigger "ZR"
                 :view "−" :menu "+" :left-stick "L-stick" :right-stick "R-stick" :home "Home"}})

(def ^:private directions {:up "D-pad ↑" :down "D-pad ↓" :left "D-pad ←" :right "D-pad →"})

(defn find-pad-family
  "The family of a pad, from the id the browser gives it: :xbox,
   :playstation or :switch; a pad it doesn't know is shown as an Xbox pad
   (the standard layout is Xbox's)."
  [pad-id]
  (let [id (str/lower-case (str pad-id))]
    (cond
      ;; Xbox first: its pad is an "Xbox Wireless Controller" too
      (re-find #"xbox|xinput|045e" id)                                         :xbox
      (re-find #"playstation|dualsense|dualshock|054c|wireless controller" id) :playstation
      (re-find #"nintendo|switch|pro controller|057e" id)                     :switch
      :else                                                                    :xbox)))

(defn show-button
  "A gamepad button as the pad in the person's hands labels it:
   (show-button :south :playstation) -> \"✕\"."
  [button family]
  (or (directions button) (get-in labels [family button]) (name button)))

;; ─── keyboard keys as people read them ───────────────────────────────────────

(def ^:private named-keys
  {"arrowleft" "←" "arrowright" "→" "arrowup" "↑" "arrowdown" "↓"
   "escape" "Esc" "enter" "Enter" " " "Space" "space" "Space" "tab" "Tab"
   "backspace" "Backspace" "delete" "Delete"})

(defn- show-key [k]
  (or (named-keys k)
      (if (= 1 (count k)) (str/upper-case k) (str (str/upper-case (subs k 0 1)) (subs k 1)))))

(defn show-keys
  "Keyboard keys as the person's keyboard shows them: \"Mod+Shift+K\" is
   \"⇧⌘K\" on :mac and \"Ctrl+Shift+K\" on :other; \"ArrowLeft\" is \"←\"."
  [text platform]
  (let [{:keys [mod shift alt key]} (parse-keys text)
        key (show-key key)]
    (if (= :mac platform)
      (str (when alt "⌥") (when shift "⇧") (when mod "⌘") key)
      (str/join "+" (cond-> [] mod (conj "Ctrl") alt (conj "Alt") shift (conj "Shift") true (conj key))))))

;; ─── where a shortcut works ──────────────────────────────────────────────────

(defn applies?
  "Does the shortcut work on the page named page-name (nil: no page)?
   :where is :everywhere, an area (a keyword with no namespace: the
   namespace of the page names, :flex for :flex/orders) or a set of page
   names."
  [{:keys [where]} page-name]
  (cond
    (= :everywhere where) true
    (nil? page-name)      false
    (set? where)          (contains? where page-name)
    :else                 (= (name where) (namespace page-name))))

(defn- areas-meet?
  "Can two :where work on one page?"
  [a b]
  (cond
    (or (= :everywhere a) (= :everywhere b)) true
    (and (set? a) (set? b))                  (boolean (some a b))
    (set? a)                                 (boolean (some #(= (name b) (namespace %)) a))
    (set? b)                                 (recur b a)
    :else                                    (= a b)))

(def browsers-own
  "Keyboard keys a page can't take: the browser or the system keeps them."
  #{"Mod+W" "Mod+T" "Mod+N" "Mod+Q" "Mod+Shift+T" "Mod+Shift+N" "Mod+Shift+W"})

(def navigation-keys
  "The keyboard keys moving the highlight takes (navigation's :keyboard?):
   the arrows. Enter, Space and Escape stay the browser's own: they press
   and close what is highlighted."
  #{"ArrowUp" "ArrowDown" "ArrowLeft" "ArrowRight"})

(def navigation-buttons
  "The gamepad buttons moving the highlight takes (navigation's
   :gamepad?): the d-pad, :south (press) and :east (back)."
  #{:up :down :left :right :south :east})

(defn- clashes [shortcuts device parse]
  (let [bound (for [s shortcuts :let [k (get-in s [:keys device])] :when (some? k)] [s (parse k)])]
    (for [[i [a ka]] (map-indexed vector bound)
          [b kb]     (drop (inc i) bound)
          :when (and ka (= ka kb) (areas-meet? (:where a) (:where b)))]
      (str (:id a) " and " (:id b) " are both " (get-in a [:keys device]) " where both work"))))

(defn find-problems
  "Problems with the shortcuts, by kind, nil for none: keyboard keys that
   are no keys or a gamepad button no pad has, one id twice, neither
   device, an event and a hold both or neither, a key the browser keeps,
   a key or button moving the highlight takes (when navigation has it),
   two shortcuts on the same keys or button that can work on one page."
  [shortcuts {:keys [keyboard? gamepad?]}]
  (let [no-keys  (for [s shortcuts
                       :let [k (get-in s [:keys :keyboard])]
                       :when (and (some? k) (nil? (parse-keys k)))]
                   (str (:id s) ": \"" k "\" is no keys"))
        no-btn   (for [s shortcuts
                       :let [b (get-in s [:keys :gamepad])]
                       :when (and (some? b) (not (button-names b)))]
                   (str (:id s) ": no pad has a " b " button"))
        neither  (for [s shortcuts :when (every? nil? (vals (:keys s)))]
                   (str (:id s) ": no keyboard keys and no gamepad button"))
        twice    (for [[id n] (frequencies (map :id shortcuts)) :when (< 1 n)] (str id " is declared " n " times"))
        one-act  (for [s shortcuts :when (= (nil? (:event s)) (nil? (:hold s)))]
                   (str (:id s) ": an :event or a :hold, one of them, the other nil"))
        owned    (set (keep parse-keys browsers-own))
        nav-keys (set (keep parse-keys navigation-keys))
        taken    (concat
                  (for [s shortcuts
                        :let [p (some-> (get-in s [:keys :keyboard]) parse-keys)]
                        :when (and p (contains? owned p))]
                    (str (:id s) ": the browser keeps " (get-in s [:keys :keyboard])))
                  (when keyboard?
                    (for [s shortcuts
                          :let [p (some-> (get-in s [:keys :keyboard]) parse-keys)]
                          :when (and p (contains? nav-keys p))]
                      (str (:id s) ": " (get-in s [:keys :keyboard]) " moves the highlight")))
                  (when gamepad?
                    (for [s shortcuts
                          :let [b (get-in s [:keys :gamepad])]
                          :when (contains? navigation-buttons b)]
                      (str (:id s) ": " b " moves or presses the highlight"))))
        clashing (concat (clashes shortcuts :keyboard parse-keys)
                         (clashes shortcuts :gamepad identity))
        problems (cond-> {}
                   (seq (concat no-keys no-btn)) (assoc :keys (vec (concat no-keys no-btn)))
                   (seq neither)                 (assoc :devices (vec neither))
                   (seq twice)                   (assoc :id (vec twice))
                   (seq one-act)                 (assoc :event (vec one-act))
                   (seq taken)                   (assoc :taken (vec taken))
                   (seq clashing)                (assoc :clashes (vec clashing)))]
    (not-empty problems)))

(defn find-by-keys
  "The shortcut for these pressed keyboard keys on the page named
   page-name, or nil. While typing in a field, only one with Mod or Alt."
  [shortcuts page-name keys typing?]
  (when-not (and typing? (not (:mod keys)) (not (:alt keys)))
    (some #(when-let [k (get-in % [:keys :keyboard])]
             (when (and (applies? % page-name) (= keys (parse-keys k))) %))
          shortcuts)))

(defn find-by-button
  "The shortcut for this gamepad button on the page named page-name, or
   nil."
  [shortcuts page-name button]
  (some #(when (and (= button (get-in % [:keys :gamepad])) (applies? % page-name)) %) shortcuts))
