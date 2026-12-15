(ns groundwork-controls.events
  "What a key or a button does, as re-frame events, and the lists a view
   reads. Kept in the db under :groundwork-controls: the start's settings
   (:started), the device used last (:device) and the holds held now
   (:held).

   A keyboard key, then a gamepad button: the page's shortcut for it,
   if there is one, dispatches its event (a :hold, its event with true,
   and with false when let go); else, when navigation has that device,
   an arrow, the d-pad or the left stick moves the highlight, the pad's
   :south presses it and :east goes back (groundwork-controls.navigation)."
  (:require
   [groundwork-controls.navigation :as navigation]
   [groundwork-controls.shortcuts :as shortcuts]
   [re-frame.core :as rf]))

(def ^:private arrow-directions {"arrowup" :up "arrowdown" :down "arrowleft" :left "arrowright" :right})

(defn- page-name [db]
  ((get-in db [:groundwork-controls :started :find-page-name]) db))

(rf/reg-fx :groundwork-controls/-prevent-default (fn [^js e] (when e (.preventDefault e))))

(rf/reg-fx :groundwork-controls/-navigate
           (fn [[action dir device]]
             (case action
               :move  (navigation/move! dir device)
               :press (navigation/press!)
               :back  (navigation/back!))))

(defn- use-device [db device]
  (cond-> db (not= device (get-in db [:groundwork-controls :device])) (assoc-in [:groundwork-controls :device] device)))

(defn- run-shortcut
  "The effects of a shortcut found, and the db holding it while held."
  [db {:keys [id event hold]} held-by e]
  (if hold
    {:db (assoc-in db [:groundwork-controls :held id] {:by held-by :hold hold})
     :fx [[:groundwork-controls/-prevent-default e] [:dispatch (conj hold true)]]}
    {:db db
     :fx [[:groundwork-controls/-prevent-default e] [:dispatch event]]}))

(rf/reg-event-fx :groundwork-controls/-key-down
                 ;; a key held down repeats: the highlight moves on, a shortcut runs once
                 (fn [{:keys [db]} [_ {:keys [keys repeat? typing? owned event]}]]
                   (let [started (get-in db [:groundwork-controls :started])
                         db      (use-device db {:kind :keyboard})]
                     (if-let [shortcut (shortcuts/find-by-keys (:shortcuts started) (page-name db) keys typing?)]
                       (if repeat?
                         {:db db :fx [[:groundwork-controls/-prevent-default event]]}
                         (run-shortcut db shortcut [:key (:key keys)] event))
                       (let [dir (arrow-directions (:key keys))]
                         ;; typing in a one-line field: ← → move its cursor, ↑ ↓ leave it
                         (if (and dir (get-in started [:navigation :keyboard?])
                                  (not (contains? owned dir))
                                  (not (:mod keys)) (not (:alt keys)) (not (:shift keys)))
                           {:db db :fx [[:groundwork-controls/-prevent-default event]
                                        [:groundwork-controls/-navigate [:move dir :keyboard]]]}
                           {:db db}))))))

(rf/reg-event-fx :groundwork-controls/-button-down
                 (fn [{:keys [db]} [_ button family]]
                   (let [started (get-in db [:groundwork-controls :started])
                         db      (use-device db {:kind :gamepad :family family})]
                     (if (and (get-in started [:navigation :gamepad?]) (contains? shortcuts/navigation-buttons button))
                       {:db db :fx [[:groundwork-controls/-navigate (case button
                                                                      :south [:press]
                                                                      :east  [:back]
                                                                      [:move button :gamepad])]]}
                       (if-let [shortcut (shortcuts/find-by-button (:shortcuts started) (page-name db) button)]
                         (run-shortcut db shortcut [:button button] nil)
                         {:db db})))))

(defn- let-go
  "The holds that pass let-go? let go: the db without them, their events
   with false."
  [db let-go?]
  (let [held  (get-in db [:groundwork-controls :held])
        going (filter (comp let-go? val) held)]
    {:db (update-in db [:groundwork-controls :held] #(apply dissoc % (map key going)))
     :fx (vec (for [[_ {:keys [hold]}] going] [:dispatch (conj hold false)]))}))

(rf/reg-event-fx :groundwork-controls/-key-up
                 (fn [{:keys [db]} [_ key]] (let-go db #(= [:key key] (:by %)))))

(rf/reg-event-fx :groundwork-controls/-button-up
                 (fn [{:keys [db]} [_ button]] (let-go db #(= [:button button] (:by %)))))

(rf/reg-event-fx :groundwork-controls/-let-go-of-everything
                 (fn [{:keys [db]} _] (let-go db (constantly true))))

;; ─── the lists ───────────────────────────────────────────────────────────────

(defn- shown
  "A shortcut with its keys as each device shows them: :keyboard-shown
   (\"⌘K\", \"Ctrl+K\") and :gamepad-shown (the pad in use's label, an
   Xbox pad's when none is), each nil without keys for that device."
  [{{:keys [keyboard gamepad]} :keys :as shortcut} platform family]
  (assoc shortcut
         :keyboard-shown (some-> keyboard (shortcuts/show-keys platform))
         :gamepad-shown  (some-> gamepad (shortcuts/show-button (or family :xbox)))))

(rf/reg-sub :groundwork-controls/device
            (fn [db _] (get-in db [:groundwork-controls :device])))

(rf/reg-sub :groundwork-controls/shortcuts-of-page
            (fn [db _]
              (let [{:keys [started device]} (:groundwork-controls db)
                    page (when started (page-name db))]
                (into [] (comp (filter #(shortcuts/applies? % page))
                               (map #(shown % (:platform started) (:family device))))
                      (:shortcuts started)))))

(rf/reg-sub :groundwork-controls/keys-of
            (fn [db [_ id]]
              (let [{:keys [started device]} (:groundwork-controls db)
                    page (when started (page-name db))]
                (some #(when (and (= id (:id %)) (shortcuts/applies? % page))
                         (let [s (shown % (:platform started) (:family device))]
                           (if (= :gamepad (:kind device))
                             (or (:gamepad-shown s) (:keyboard-shown s))
                             (or (:keyboard-shown s) (:gamepad-shown s)))))
                      (:shortcuts started)))))
