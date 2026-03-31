(ns frontend.subs
  (:require [re-frame.core :as rf]))

(rf/reg-sub :reports (fn [db _] (:reports db)))
(rf/reg-sub :loading? (fn [db _] (:loading? db)))
(rf/reg-sub :form (fn [db _] (:form db)))
(rf/reg-sub :message (fn [db _] (:message db)))
