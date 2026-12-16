(ns groundwork-controls.navigation-test
  "Which button is next, on rectangles: the nearest in the direction,
   one in the same row or column before a nearer one off to the side, and
   none behind. And a pad's frames: a press fires once, a held direction
   again after a wait, then faster."
  (:require
   [cljs.test :refer [deftest is testing]]
   [groundwork-controls.listeners :as listeners]
   [groundwork-controls.navigation :as navigation]))

(defn- box [left top] {:left left :top top :width 100 :height 40})

;; a sidebar of three buttons on the left, a row of two in the content
(def ^:private here (box 0 100))
(def ^:private page
  [(box 0 0)       ; 0 sidebar, above
   (box 0 200)     ; 1 sidebar, below
   (box 300 100)   ; 2 content, same row
   (box 300 400)   ; 3 content, well below and to the side
   (box 600 100)]) ; 4 content, same row, further

(deftest the-nearest-in-the-direction
  (is (= [2 4 3] (navigation/rank :right here page)) "the same row first, then further along it, then well off to the side")
  (is (= [2 4 3] (navigation/rank :right here (assoc page 3 (box 300 300))))
      "a button in the row, however far, before a near one off it")
  (testing "a panel's ✕ → the page's ⋮ in the same row, not the header above (Iron Rainbow's customizer)"
    (let [close {:left 704 :top 81 :width 24 :height 24}
          header-zip {:left 807 :top 22 :width 85 :height 27}
          more {:left 1377 :top 72 :width 38 :height 38}]
      (is (= [1 0] (navigation/rank :right close [header-zip more])))))
  (is (= [0] (navigation/rank :up here page)))
  (is (= [1 3] (navigation/rank :down here page)) "below in the same column before one off to the side")
  (is (= [] (navigation/rank :left here page)) "nothing behind")
  (testing "a list goes on below the fold before a button pinned under it (Iron Rainbow's Part panel)"
    (let [services {:left 21 :top 696 :width 314 :height 54}
          pinned   {:left 8 :top 764 :width 206 :height 48}
          next-row (assoc {:left 21 :top 790 :width 314 :height 54} :same-area? true)]
      (is (= [1 0] (navigation/rank :down (assoc services :same-area? true) [pinned next-row])))))
  (testing "← at a panel's left edge stays: a tile far up and a little left is not 'left' (Iron Rainbow's Choose Location → Downhill)"
    (let [choose  {:left 140 :top 935 :width 110 :height 28}
          downhill {:left 116 :top 405 :width 74 :height 70}]
      (is (= [] (navigation/rank :left choose [downhill])))))
  (testing "a wide tile under a button is not to its right"
    (is (= [] (navigation/rank :right here [{:left 0 :top 150 :width 800 :height 40}])))))

(deftest a-row-needs-a-real-overlap
  (let [models {:left 20 :top 471 :width 334 :height 54}
        tile   {:left 283 :top 405 :width 74 :height 70}       ; its bottom edge 4 px into Models
        beside {:left 400 :top 480 :width 80 :height 40}]
    (is (not (navigation/in-line? :right models tile)) "a tile touching the row is not in it")
    (is (navigation/in-line? :right models beside))))

(deftest where-a-move-starts-again
  (is (= 2 (navigation/nearest (box 280 110) page)) "the button nearest to where the highlight was")
  (is (nil? (navigation/nearest here []))))

(def ^:private timing {:deadzone 0.5 :first-repeat-ms 380 :repeat-ms 140})

(deftest a-pads-frames
  (let [{:keys [fire state]} (listeners/step {:held #{} :next-at {}} #{:south :right} 1000 timing)]
    (is (= #{:south :right} (set fire)) "pressed now: both fire")
    (let [{:keys [fire state]} (listeners/step state #{:south :right} 1200 timing)]
      (is (= [] fire) "held: neither again yet")
      (let [{:keys [fire state]} (listeners/step state #{:south :right} 1380 timing)]
        (is (= [:right] fire) "a held direction moves on after the first wait; a button doesn't")
        (let [{:keys [fire]} (listeners/step state #{:south :right} 1520 timing)]
          (is (= [:right] fire) "then every repeat-ms"))
        (let [{:keys [fire let-go]} (listeners/step state #{} 1400 timing)]
          (is (= [] fire))
          (is (= #{:south :right} (set let-go)) "let go: told"))))))

(deftest a-stick-is-a-d-pad
  (let [pad #js {:buttons (into-array (repeat 17 #js {:pressed false}))
                 :axes    #js [-0.9 0.2 0 0]}]
    (is (= #{:left} (listeners/buttons-down pad 0.5)))
    (aset (.-buttons pad) 0 #js {:pressed true})
    (aset (.-axes pad) 1 0.8)
    (is (= #{:left :down :south} (listeners/buttons-down pad 0.5)))))

(deftest a-move-does-not-jump-over-what-stands-in-front
  (let [close  {:left 470 :top 0 :width 24 :height 24}
        phone  {:left 250 :top 100 :width 219 :height 30}
        notes  {:left 0 :top 300 :width 490 :height 80}
        rects  [notes phone]]
    (testing "the notes box lines up with the close button, the phone field just misses"
      (is (navigation/in-line? :down close notes))
      (is (not (navigation/in-line? :down close phone))))
    (testing "the phone field stands in front of the notes box: ↓ goes there first"
      (is (= 1 (navigation/in-front :down close rects 0))))
    (testing "nothing in front of the phone field"
      (is (nil? (navigation/in-front :down close rects 1))))))
