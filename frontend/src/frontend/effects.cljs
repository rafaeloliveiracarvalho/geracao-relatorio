(ns frontend.effects
  (:require [re-frame.core :as rf]
            [ajax.core :as ajax]))

(rf/reg-fx
 :http-post
 (fn [{:keys [url params on-success on-failure]}]
   (ajax/POST url
     {:params params
      :format :json
      :response-format :json
      :keywords? true
      :handler #(rf/dispatch [on-success %])
      :error-handler #(rf/dispatch [on-failure %])})))

(rf/reg-fx
 :http-get
 (fn [{:keys [url on-success]}]
   (ajax/GET url
     {:response-format :json
      :keywords? true
      :handler #(rf/dispatch [on-success %])})))

(rf/reg-fx
 :http-download
 (fn [{:keys [url filename on-failure]}]
   (-> (js/fetch url)
       (.then #(.blob %))
       (.then (fn [blob]
                (let [url-obj (js/URL.createObjectURL blob)
                      link (js/document.createElement "a")]
                  (set! (.-href link) url-obj)
                  (set! (.-download link) filename)
                  (.appendChild js/document.body link)
                  (.click link)
                  (.removeChild js/document.body link)
                  (js/URL.revokeObjectURL url-obj))))
       (.catch (fn [err]
                 (rf/dispatch [on-failure err]))))))
