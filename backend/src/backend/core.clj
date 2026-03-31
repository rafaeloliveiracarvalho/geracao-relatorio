(ns backend.core
  (:require [backend.routes :as routes]
            [ring.adapter.jetty :as jetty]
            [integrant.core :as ig]
            [next.jdbc :as jdbc]
            [taoensso.timbre :as log])
  (:gen-class))

(log/set-config! {:min-level :info})

(def config
  {:adapter/jetty {:port 3000
                   :handler (ig/ref :handler/app)}
   :handler/app {:datasource (ig/ref :db/postgres)}
   :db/postgres {:dbtype "postgresql"
                 :dbname (or (System/getenv "DB_NAME") "postgres")
                 :user (or (System/getenv "DB_USER") "postgres")
                 :password (or (System/getenv "DB_PASSWORD") "password")
                 :host (or (System/getenv "DB_HOST") "localhost")
                 :port (or (System/getenv "DB_PORT") "5432")}})

(defmethod ig/init-key :db/postgres [_ spec]
  (log/info "Initializing database connection" {:host (:host spec) :db (:dbname spec)})
  (jdbc/get-datasource spec))

(defmethod ig/init-key :handler/app [_ {:keys [datasource]}]
  (log/info "Initializing application handler")
  (routes/app datasource))

(defmethod ig/init-key :adapter/jetty [_ {:keys [handler port]}]
  (log/info "Starting Jetty server" {:port port})
  (jetty/run-jetty handler {:port port :join? false}))

(defn -main [& _]
  (ig/init config))
