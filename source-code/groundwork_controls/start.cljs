(ns groundwork-controls.start
  "The start: the settings checked, kept in the db, the window listened
   to. A second start (a hot reload) replaces the first, its listeners
   and its holds with it."
  (:require
   [groundwork-controls.listeners]
   [groundwork-controls.settings :as settings]
   [re-frame.core :as rf]))

(rf/reg-event-fx :groundwork-controls/start
                 (fn [{:keys [db]} [_ start-settings]]
                   (let [started (settings/check-settings start-settings)
                         ;; a hold the first start was holding is let go, told false
                         let-go  (for [[_ {:keys [hold]}] (get-in db [:groundwork-controls :held])] [:dispatch (conj hold false)])]
                     {:db (assoc db :groundwork-controls {:started started :device nil :held {}})
                      :fx (into [[:groundwork-controls/-listen (select-keys started [:platform :gamepad :zones])]] let-go)})))
