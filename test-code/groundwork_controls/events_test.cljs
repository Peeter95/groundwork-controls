(ns groundwork-controls.events-test
  "A key and a button through the events the listeners dispatch: the
   page's shortcut runs, a hold is told down and up, a field keeps plain
   keys, the arrows and the pad's d-pad, :south and :east move, press and
   go back when navigation has them, and the lists read the same
   shortcuts for the device in use."
  (:require
   [cljs.test :refer [async deftest is testing]]
   [groundwork-controls.api]
   [groundwork-controls.shortcuts :as shortcuts]
   [groundwork-controls.shortcuts-test :refer [navigation-on]]
   [re-frame.core :as rf]
   [re-frame.db :as rf-db]))

(rf/set-loggers! {:warn (fn [& args]
                          (when-not (some #(and (string? %) (.includes % "outside of a reactive context")) args)
                            (apply js/console.warn args)))})

(def ^:private heard (atom []))
(def ^:private navigated (atom []))

(rf/reg-event-db :controls-test/heard (fn [db [_ & more]] (swap! heard conj (vec more)) db))

;; the DOM's side of navigation, heard instead of done
(rf/reg-fx :groundwork-controls/-navigate (fn [step] (swap! navigated conj step)))
(rf/reg-fx :groundwork-controls/-listen (fn [_]))

(defn- shortcut [id keyboard gamepad where & {:keys [hold]}]
  {:id id :keys {:keyboard (if (some? keyboard) (if (string? keyboard) [keyboard] (vec keyboard)) [])
                 :gamepad  (if (some? gamepad) (if (keyword? gamepad) [gamepad] (vec gamepad)) [])}
   :event (when-not hold [:controls-test/heard id]) :hold (when hold [:controls-test/heard id])
   :where where :group :shortcuts/general :text (keyword "shortcuts" (name id))})

(defn- thrown-data [f] (try (f) nil (catch :default e (ex-data e))))

(defn- start! [shortcuts page-name platform]
  (reset! rf-db/app-db {:page page-name})
  (reset! heard [])
  (reset! navigated [])
  (rf/dispatch-sync [:groundwork-controls/start {:shortcuts      shortcuts
                                                 :platform       platform
                                                 :find-page-name (fn [db] (:page db))
                                                 :zones          "aside, nav, [data-controls-zone]"
                                                 :navigation     navigation-on
                                                 :gamepad        {:deadzone 0.5 :first-repeat-ms 380 :repeat-ms 140}}]))

(defn- key! [text & {:keys [typing? owned repeat?]}]
  (rf/dispatch-sync [:groundwork-controls/-key-down {:keys (shortcuts/parse-keys text) :repeat? (boolean repeat?)
                                                     :typing? (boolean typing?) :owned (or owned #{})
                                                     :event nil}]))

(defn- button! [button family] (rf/dispatch-sync [:groundwork-controls/-button-down button family]))

(defn- after-ms [ms f] (js/setTimeout f ms))

(defn- steps
  "Each step, then re-frame's queue run, then the next: a shortcut's
   event is dispatched, not run inside the key's."
  [done & fs]
  (if-let [[f & more] (seq fs)]
    (do (f) (after-ms 10 #(apply steps done more)))
    (done)))

(def ^:private flex-and-labs
  [(shortcut :app/list "?" :view :everywhere)
   (shortcut :flex/search "Mod+S" :north :flex)
   (shortcut :labs/fullscreen "F" nil #{:labs/looks-editor})])

(deftest the-settings-are-required-and-checked
  (reset! rf-db/app-db {})
  (let [{:keys [type errors]} (thrown-data #(rf/dispatch-sync [:groundwork-controls/start {:shortcuts []}]))]
    (is (= :groundwork-controls/bad-settings type))
    (is (= #{:platform :find-page-name :navigation :gamepad :zones} (set (keys errors)))))
  (let [{:keys [type errors]} (thrown-data #(start! [(shortcut :a/tab "Tab" nil :everywhere)] nil :mac))]
    (is (= :groundwork-controls/bad-settings type) "a shortcut on navigation's Tab")
    (is (contains? (:shortcuts errors) :clashes)))
  (let [{:keys [type errors]} (thrown-data #(start! [(shortcut :a/one "?" nil :everywhere) (shortcut :a/two "?" nil :a)] nil :mac))]
    (is (= :groundwork-controls/bad-settings type))
    (is (contains? (:shortcuts errors) :clashes))))

(deftest a-key-runs-the-pages-shortcut
  (async done
    (steps done
           (fn []
             (start! flex-and-labs :flex/orders :mac)
             (key! "Mod+S") (key! "?") (key! "F"))
           (fn []
             (is (= [[:flex/search] [:app/list]] @heard) "F is Labs' own: nothing on a Flex page")
             (reset! heard [])
             (key! "?" :typing? true) (key! "Mod+S" :typing? true) (key! "Mod+S" :repeat? true))
           (fn []
             (is (= [[:flex/search]] @heard) "in a field only Mod shortcuts; a key held down runs it once")
             (reset! heard [])
             (swap! rf-db/app-db assoc :page :labs/looks-editor)
             (key! "Mod+S") (key! "F"))
           (fn []
             (is (= [[:labs/fullscreen]] @heard) "another page, another set")))))

(deftest a-button-runs-the-pages-shortcut-and-navigation-has-the-rest
  (async done
    (steps done
           (fn []
             (start! flex-and-labs :flex/orders :mac)
             (button! :north :playstation) (button! :view :playstation))
           (fn []
             (is (= [[:flex/search] [:app/list]] @heard))
             (is (= {:kind :gamepad :family :playstation} @(rf/subscribe [:groundwork-controls/device])))
             (button! :right :playstation) (button! :south :playstation) (button! :east :playstation))
           (fn []
             (is (= [[:right :gamepad] [:press :gamepad] [:back :gamepad]] @navigated) "the d-pad moves, :south presses, :east goes back")))))

(deftest the-arrows-move-the-highlight-unless-something-keeps-them
  (start! flex-and-labs :flex/orders :other)
  (key! "ArrowDown")
  (key! "ArrowDown" :repeat? true)
  (key! "ArrowLeft" :owned #{:up :down :left :right})
  (key! "ArrowLeft" :typing? true :owned #{:left :right})
  (key! "Shift+ArrowLeft")
  (is (= [[:down :keyboard] [:down :keyboard]] @navigated)
      "held, it moves on; a list box, a field's cursor or Shift keeps the arrow")
  (reset! navigated [])
  (key! "ArrowDown" :typing? true :owned #{:left :right})
  (key! "ArrowRight" :typing? true :owned #{:left})
  (is (= [[:down :keyboard] [:right :keyboard]] @navigated)
      "↓ leaves a one-line field, and → once its cursor is at the end: never stuck, in a column or a row"))

(deftest tab-is-declared-and-left-to-the-browser
  (start! flex-and-labs :flex/orders :other)
  (key! "Tab")
  (key! "Shift+Tab" :typing? true)
  (key! "Enter")
  (is (= [[:shown :keyboard] [:shown :keyboard] [:shown :keyboard]] @navigated)
      "the browser moves and presses; only the focus ring is told")
  (testing "a pad's button for next moves in the page's order itself"
    (reset! navigated [])
    (start! flex-and-labs :flex/orders :other)
    (swap! rf-db/app-db assoc-in [:groundwork-controls :started :navigation :next :gamepad] [:right-bumper])
    (button! :right-bumper :xbox)
    (is (= [[:next :gamepad]] @navigated))))

(deftest a-hold-is-told-down-and-up
  (async done
    (steps done
           (fn []
             (start! [(shortcut :labs.scene/rotate "W" :right-bumper #{:labs/models} :hold true)] :labs/models :other)
             (key! "W"))
           (fn []
             (is (= [[:labs.scene/rotate true]] @heard))
             (rf/dispatch-sync [:groundwork-controls/-key-up "w"]))
           (fn []
             (is (= [[:labs.scene/rotate true] [:labs.scene/rotate false]] @heard))
             (reset! heard [])
             (button! :right-bumper :xbox)
             (rf/dispatch-sync [:groundwork-controls/-let-go-of-everything])
             (rf/dispatch-sync [:groundwork-controls/-button-up :right-bumper]))
           (fn []
             (is (= [[:labs.scene/rotate true] [:labs.scene/rotate false]] @heard)
                 "a pad's button too; let go once when the window loses focus")))))

(deftest the-lists-read-the-same-shortcuts-for-the-device-in-use
  (start! flex-and-labs :flex/orders :mac)
  (is (= [[:app/list ["?"] ["View"]] [:flex/search ["⌘S"] ["Y"]]]
         (map (juxt :id :keyboard-shown :gamepad-shown) @(rf/subscribe [:groundwork-controls/shortcuts-of-page]))))
  (is (= {:keyboard-shown ["Tab"] :gamepad-shown []} (:next @(rf/subscribe [:groundwork-controls/navigation])))
      "navigation's keys, listed like a shortcut's")
  (is (= "⌘S" @(rf/subscribe [:groundwork-controls/keys-of :flex/search])))
  (is (nil? @(rf/subscribe [:groundwork-controls/keys-of :labs/fullscreen])) "nothing where it doesn't work")
  (button! :south :playstation)
  (is (= [[:app/list ["?"] ["Create"]] [:flex/search ["⌘S"] ["△"]]]
         (map (juxt :id :keyboard-shown :gamepad-shown) @(rf/subscribe [:groundwork-controls/shortcuts-of-page])))
      "the pad in use labels them")
  (is (= "△" @(rf/subscribe [:groundwork-controls/keys-of :flex/search])) "a hint shows the pad's button while a pad is used"))
