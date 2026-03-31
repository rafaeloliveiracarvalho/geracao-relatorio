(ns backend.db
  (:require [next.jdbc :as jdbc]
            [next.jdbc.result-set :as rs]
            [cheshire.core :as json]))

(defn get-events [datasource {:keys [id_negociador tipo_evento data]}]
  (let [sql (if (= tipo_evento "ordem")
              ["SELECT evento FROM evento 
                WHERE data = ? 
                AND evento->>'tipo_evento' = 'ordem' 
                AND evento->>'id_negociador' = ?" 
               (java.sql.Date/valueOf data) id_negociador]
              ["SELECT evento FROM evento 
                WHERE data = ? 
                AND evento->>'tipo_evento' = 'negocio' 
                AND (evento->>'id_negociador_compra' = ? OR evento->>'id_negociador_venda' = ?)"
               (java.sql.Date/valueOf data) id_negociador id_negociador])]
    (jdbc/execute! datasource sql {:builder-fn rs/as-unqualified-maps})))

(defn create-report-request! [datasource params]
  (let [id (java.util.UUID/randomUUID)]
    (jdbc/execute! datasource
      ["INSERT INTO report_request (id, id_negociador, tipo_evento, data, status) 
        VALUES (?, ?, ?, ?, ?)"
       id (java.util.UUID/fromString (:id_negociador params))
       (:tipo_evento params) (java.sql.Date/valueOf (:data params)) "processing"])
    id))

(defn update-report-status! [datasource id status file-path generation-time-ms]
  (jdbc/execute! datasource
    ["UPDATE report_request SET status = ?, file_path = ?, generation_time_ms = ? WHERE id = ?"
     status file-path generation-time-ms id]))

(defn fetch-all-reports [datasource]
  (jdbc/execute! datasource
    ["SELECT id, id_negociador, tipo_evento, data, status, created_at, generation_time_ms
      FROM report_request ORDER BY created_at DESC"]
    {:builder-fn rs/as-unqualified-maps}))

(defn get-report-by-id [datasource id]
  (jdbc/execute-one! datasource
    ["SELECT * FROM report_request WHERE id = ?" (java.util.UUID/fromString id)]
    {:builder-fn rs/as-unqualified-maps}))
