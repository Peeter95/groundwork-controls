(ns groundwork-controls.shortcuts-test
  "Shortcuts as data: keyboard keys read and shown, gamepad buttons named
   and labelled per pad, where a shortcut works, and the problems the
   start refuses."
  (:require
   [cljs.test :refer [deftest is testing]]
   [groundwork-controls.api :as controls]
   [groundwork-controls.shortcuts :as shortcuts]))

(defn- shortcut [id keyboard gamepad where]
  {:id id :keys {:keyboard keyboard :gamepad gamepad} :event [:app/did id] :hold nil
   :where where :group :shortcuts/general :text :shortcuts/text})

(def ^:private navigation-on {:keyboard? true :gamepad? true})
(def ^:private navigation-off {:keyboard? false :gamepad? false})

(deftest keyboard-keys-are-read-from-text
  (is (= {:mod true :shift true :alt false :key "k"} (shortcuts/parse-keys "Mod+Shift+K")))
  (is (= {:mod false :shift false :alt false :key "f"} (shortcuts/parse-keys "F")))
  (testing "a symbol is the character typed: its Shift is not compared"
    (is (= {:mod false :shift nil :alt false :key "?"} (shortcuts/parse-keys "?"))))
  (testing "text that is no keys"
    (is (nil? (shortcuts/parse-keys "Hyper+K")))
    (is (nil? (shortcuts/parse-keys "Mod+")))
    (is (nil? (shortcuts/parse-keys "Mod+Mod+K")))))

(deftest keys-are-shown-as-the-device-shows-them
  (is (= "⌘K" (controls/show-keys "Mod+K" :mac)))
  (is (= "Ctrl+K" (controls/show-keys "Mod+K" :other)))
  (is (= "⇧⌘K" (controls/show-keys "Mod+Shift+K" :mac)))
  (is (= "Ctrl+Shift+K" (controls/show-keys "Mod+Shift+K" :other)))
  (is (= "?" (controls/show-keys "?" :mac)))
  (is (= "←" (controls/show-keys "ArrowLeft" :other)))
  (testing "one button, each pad's own label"
    (is (= ["A" "✕" "B"] (map #(controls/show-button :south %) [:xbox :playstation :switch])))
    (is (= ["RB" "R1" "R"] (map #(controls/show-button :right-bumper %) [:xbox :playstation :switch])))
    (is (= ["Menu" "Options" "+"] (map #(controls/show-button :menu %) [:xbox :playstation :switch])))
    (is (= "D-pad ←" (controls/show-button :left :playstation)))))

(deftest a-pad-is-told-by-its-id
  (is (= :xbox (shortcuts/find-pad-family "Xbox Wireless Controller (STANDARD GAMEPAD Vendor: 045e Product: 0b13)")))
  (is (= :playstation (shortcuts/find-pad-family "DualSense Wireless Controller (STANDARD GAMEPAD Vendor: 054c Product: 0ce6)")))
  (is (= :switch (shortcuts/find-pad-family "Pro Controller (STANDARD GAMEPAD Vendor: 057e Product: 2009)")))
  (is (= :xbox (shortcuts/find-pad-family "8BitDo SN30 Pro")) "one it doesn't know: the standard layout's labels"))

(deftest a-shortcut-works-where-it-says
  (let [everywhere (shortcut :app/list "?" :view :everywhere)
        flex       (shortcut :flex/search "Mod+S" nil :flex)
        two-pages  (shortcut :labs/fullscreen "F" nil #{:labs/looks-editor :labs/looks-editor-id})]
    (is (shortcuts/applies? everywhere :flex/orders))
    (is (shortcuts/applies? everywhere nil))
    (is (shortcuts/applies? flex :flex/orders))
    (is (not (shortcuts/applies? flex :labs/looks)))
    (is (not (shortcuts/applies? flex nil)))
    (is (shortcuts/applies? two-pages :labs/looks-editor))
    (is (not (shortcuts/applies? two-pages :labs/looks)))))

(deftest problems-are-found-together
  (testing "fine: one key in two areas that never meet; the arrows when navigation has no keyboard"
    (is (nil? (shortcuts/find-problems [(shortcut :flex/search "Mod+S" :north :flex)
                                        (shortcut :labs/save "Mod+S" :north :labs)
                                        (shortcut :customizer/next "ArrowRight" :right :customizer)]
                                       navigation-off))))
  (let [problems (shortcuts/find-problems
                  [(shortcut :app/list "?" :view :everywhere)
                   (shortcut :flex/list "?" nil :flex)                         ; ? again where both work
                   (shortcut :flex/menu nil :view #{:flex/orders})             ; :view again on a Flex page
                   (shortcut :flex/close "Mod+W" nil :flex)                    ; the browser's
                   (shortcut :flex/weird "Hyper+Q" nil :flex)                  ; no keys
                   (shortcut :flex/odd nil :turbo :flex)                       ; no such button
                   (shortcut :flex/nothing nil nil :flex)                      ; neither device
                   (shortcut :flex/next "ArrowRight" :south :flex)             ; navigation's, both
                   (shortcut :app/list "Mod+J" nil :labs)                      ; the id again
                   (assoc (shortcut :flex/both "Mod+B" nil :flex) :hold [:app/held])]  ; an event and a hold
                  navigation-on)]
    (is (= #{:clashes :taken :keys :devices :id :event} (set (keys problems))))
    (is (= 2 (count (:clashes problems))))
    (is (some #(.includes % ":app/list and :flex/list") (:clashes problems)))
    (is (some #(.includes % ":app/list and :flex/menu") (:clashes problems)))
    (is (= 3 (count (:taken problems))) "Mod+W, ArrowRight and :south")
    (is (= 2 (count (:keys problems))) "Hyper+Q and :turbo")))
