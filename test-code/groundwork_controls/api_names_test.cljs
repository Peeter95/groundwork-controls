(ns groundwork-controls.api-names-test
  "The public names of groundwork-controls's api, its functions and its
   events and subscriptions. Adding or removing one fails here, so the
   api changes on purpose."
  (:require
   [cljs.test :refer [deftest is]]
   [groundwork-controls.api]
   [re-frame.registrar :as registrar]))

(deftest the-function-names
  (is (= '#{settings-shape buttons show-keys show-button find-platform}
         (set (keys (ns-publics 'groundwork-controls.api))))))

(defn- public-names [kind]
  (into #{} (filter #(and (= "groundwork-controls" (namespace %)) (not (.startsWith (name %) "-"))))
        (keys (get @registrar/kind->id->handler kind))))

(deftest the-event-and-subscription-names
  (is (= #{:groundwork-controls/start} (public-names :event)))
  (is (= #{:groundwork-controls/device :groundwork-controls/shortcuts-of-page :groundwork-controls/navigation :groundwork-controls/keys-of}
         (public-names :sub))))
