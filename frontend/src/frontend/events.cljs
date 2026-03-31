(ns frontend.events
  (:require [re-frame.core :as rf]
            [frontend.db :refer [default-db]]))

(rf/reg-event-db :initialize-db (fn [_ _] default-db))

(rf/reg-event-db :set-form-field
 (fn [db [_ field value]]
   (assoc-in db [:form field] value)))

(rf/reg-event-fx :submit-report
 (fn [{:keys [db]} _]
   {:db (assoc db :loading? true)
    :http-post {:url "http://localhost:3000/api/reports"
                :params (:form db)
                :on-success :report-submitted
                :on-failure :report-error}}))

(rf/reg-event-db :report-submitted
 (fn [db [_ res]]
   (-> db
       (assoc :loading? false :message (str "Request created: " (:id res)))
       (update :reports conj {:id (:id res) :status "processing" :created_at "Just now"}))))

(rf/reg-event-db :report-error
 (fn [db [_ res]]
   (assoc db :loading? false :message (str "Error: " (get-in res [:response :error] "Unknown error")))))

(rf/reg-event-fx :fetch-reports
 (fn [_ _]
   {:http-get {:url "http://localhost:3000/api/reports"
               :on-success :set-reports}}))

(rf/reg-event-db :set-reports
  (fn [db [_ res]]
    (assoc db :reports res)))

(rf/reg-event-fx :get-download-url
  (fn [_ [_ id]]
    {:http-download {:url (str "http://localhost:3000/api/reports/" id "/download")
                    :filename "report.csv"
                    :on-failure :report-error}}))

(rf/reg-event-db :download-success
  (fn [db [_]]
    (assoc db :message "Download started")))
