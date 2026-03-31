(ns frontend.views
  (:require [re-frame.core :as rf]))

(defn report-form []
  (let [form @(rf/subscribe [:form])
        loading? @(rf/subscribe [:loading?])
        msg @(rf/subscribe [:message])]
    [:div.section
     [:h2 "Request Report"]
     (when msg [:p.notification.is-info msg])
     [:div.field
      [:label "Negotiator UUID"]
      [:input.input {:type "text" :value (:id_negociador form)
                     :placeholder "Enter UUID"
                     :on-change #(rf/dispatch [:set-form-field :id_negociador (-> % .-target .-value)])}]]
     [:div.field
      [:label "Type"]
      [:select.select {:value (:tipo_evento form)
                       :on-change #(rf/dispatch [:set-form-field :tipo_evento (-> % .-target .-value)])}
       [:option {:value "ordem"} "Ordem"]
       [:option {:value "negocio"} "Negocio"]]]
     [:div.field
      [:label "Date"]
      [:input.input {:type "date" :value (:data form)
                     :on-change #(rf/dispatch [:set-form-field :data (-> % .-target .-value)])}]]
     [:button.button.is-primary {:on-click #(rf/dispatch [:submit-report]) :disabled loading?} 
      (if loading? "Processing..." "Submit")]]))

(defn report-list []
  (let [reports @(rf/subscribe [:reports])]
    [:div.section
     [:h2 "Reports History"]
     [:button.button {:on-click #(rf/dispatch [:fetch-reports])} "Refresh List"]
     [:table.table.is-fullwidth
      [:thead [:tr [:th "ID"] [:th "Status"] [:th "Date"] [:th "Duration (ms)"] [:th "Action"]]]
      [:tbody
       (for [r (sort-by :created_at > reports)]
         [:tr {:key (:id r)}
          [:td (str (:id r))]
          [:td (:status r)]
          [:td (str (:created_at r))]
          [:td (or (:generation_time_ms r) "-")]
          [:td (if (= (:status r) "completed")
                 [:button.button.is-small.is-link
                  {:on-click #(rf/dispatch [:get-download-url (:id r)])} "Download CSV"]
                 [:button.button.is-small {:disabled true} "Processing"])]])]]]))

(defn main-panel []
  [:div.container
   [:h1.title "Trading Report System"]
   [report-form]
   [:hr]
   [report-list]])
