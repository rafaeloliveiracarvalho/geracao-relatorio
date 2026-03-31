(ns backend.routes
  (:require [reitit.ring :as ring]
            [reitit.ring.middleware.muuntaja :as muuntaja]
            [reitit.ring.middleware.parameters :as parameters]
            [muuntaja.core :as m]
            [backend.handler :as h]
            [ring.middleware.cors :refer [wrap-cors]]))

(defn app [datasource]
  (ring/ring-handler
   (ring/router
    ["/api"
     ["/reports"
      {:post (h/create-report datasource)
       :get (h/list-reports datasource)}]
     ["/reports/:id/download"
      {:get (h/download-report datasource)}]]
    {:data {:muuntaja m/instance
            :middleware [parameters/parameters-middleware
                         muuntaja/format-middleware
                         #(wrap-cors %
                                     :access-control-allow-origin [#".*"]
                                     :access-control-allow-methods [:get :post :put :delete]
                                     :access-control-allow-headers ["content-type" "authorization"])]}})
   (ring/create-default-handler)))


