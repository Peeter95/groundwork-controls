(ns groundwork-controls.shortcuts-test
  "Shortcuts as data: keyboard keys read and shown, gamepad buttons named
   and labelled per pad, where a shortcut works, and the problems the
   start refuses."
  (:require
   [cljs.test :refer [deftest is testing]]
   [groundwork-controls.api :as controls]
   [groundwork-controls.shortcuts :as shortcuts]))

(defn- shortcut [id keyboard gamepad where]
  {:id id :keys {:keyboard (if (string? keyboard) [keyboard] (vec keyboard))
                 :gamepad  (if (keyword? gamepad) [gamepad] (vec gamepad))}
   :event [:app/did id] :hold nil
   :where where :group :shortcuts/general :text :shortcuts/text})

(def navigation-on
  {:up    {:keyboard ["ArrowUp"] :gamepad [:up]}       :down     {:keyboard ["ArrowDown"] :gamepad [:down]}
   :left  {:keyboard ["ArrowLeft"] :gamepad [:left]}   :right    {:keyboard ["ArrowRight"] :gamepad [:right]}
   :next  {:keyboard ["Tab"] :gamepad []}              :previous {:keyboard ["Shift+Tab"] :gamepad []}
   :press {:keyboard ["Enter" "Space"] :gamepad [:south]} :back  {:keyboard ["Escape"] :gamepad [:east]}})

(def ^:private navigation-off
  (zipmap (keys navigation-on) (repeat {:keyboard [] :gamepad []})))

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
                                       navigation-off)))
    (is (nil? (shortcuts/find-problems [] navigation-on)) "navigation alone"))
  (let [problems (shortcuts/find-problems
                  [(shortcut :app/list ["?" "F1"] :view :everywhere)
                   (shortcut :flex/list "?" nil :flex)                         ; ? again where both work
                   (shortcut :flex/menu nil :view #{:flex/orders})             ; :view again on a Flex page
                   (shortcut :flex/close "Mod+W" nil :flex)                    ; the browser's
                   (shortcut :flex/weird "Hyper+Q" nil :flex)                  ; no keys
                   (shortcut :flex/odd nil :turbo :flex)                       ; no such button
                   (shortcut :flex/nothing nil nil :flex)                      ; neither device
                   (shortcut :flex/next "ArrowRight" :south :flex)             ; navigation's keys, both
                   (shortcut :flex/tab "Tab" nil :flex)                        ; navigation's Tab
                   (shortcut :app/list "Mod+J" nil :labs)                      ; the id again
                   (assoc (shortcut :flex/both "Mod+B" nil :flex) :hold [:app/held])]  ; an event and a hold
                  navigation-on)]
    (is (= #{:clashes :taken :keys :devices :id :event} (set (keys problems))))
    (is (= 5 (count (:clashes problems))) "?, :view, ArrowRight, :south, Tab")
    (is (some #(.includes % ":app/list and :flex/list") (:clashes problems)))
    (is (some #(.includes % ":app/list and :flex/menu") (:clashes problems)))
    (is (some #(.includes % ":flex/next and [:navigation :right]") (:clashes problems)))
    (is (some #(.includes % ":flex/tab and [:navigation :next]") (:clashes problems)))
    (is (= 1 (count (:taken problems))) "Mod+W")
    (is (= 2 (count (:keys problems))) "Hyper+Q and :turbo"))
  (testing "navigation's own keys are checked too"
    (is (= {:keys ["[:navigation :up]: \"Hyper+X\" is no keys"]}
           (shortcuts/find-problems [] (assoc-in navigation-off [:up :keyboard] ["Hyper+X"])))))
  (testing "one thing, several keys: each found"
    (let [s [(shortcut :flex/search ["Mod+S" "Mod+K"] [:north :menu] :flex)]]
      (is (= :flex/search (:id (shortcuts/find-by-keys s :flex/orders (shortcuts/parse-keys "Mod+K") false))))
      (is (= :flex/search (:id (shortcuts/find-by-button s :flex/orders :menu)))))
    (is (= :next (shortcuts/find-action navigation-on :keyboard (shortcuts/parse-keys "Tab"))))
    (is (= :press (shortcuts/find-action navigation-on :keyboard (shortcuts/parse-keys "Space"))))
    (is (shortcuts/browsers-own-action? :next "Tab"))
    (is (not (shortcuts/browsers-own-action? :next "N")))))
