(ns backend.service
  (:require [backend.db :as db]
            [backend.s3 :as s3]
            [clojure.data.csv :as csv]
            [clojure.java.io :as io]
            [cheshire.core :as json]
            [taoensso.timbre :as log]))

(defn- flatten-json [json-data]
  (if (empty? json-data)
    []
    (let [rows (map #(json/parse-string (str (:evento %)) true) json-data)
          headers (distinct (mapcat keys rows))]
      (cons (map name headers)
            (map (fn [row] (map #(get row % "") headers)) rows)))))

(defn generate-csv! [id datasource params]
  (try
    (log/info "Starting report generation" {:id id :params params})
    (let [start-time (System/currentTimeMillis)
          events (db/get-events datasource params)
          _ (log/info "Events fetched from database" {:id id :event-count (count events)})
          csv-data (flatten-json events)
          s3-key (str "reports/report_" id ".csv")
          temp-file (str "/tmp/report_" id ".csv")]
      (with-open [writer (io/writer temp-file)]
        (csv/write-csv writer csv-data))
      (log/info "CSV file created" {:id id :temp-file temp-file :row-count (count csv-data)})
      (s3/ensure-bucket-exists (System/getenv "S3_BUCKET_NAME"))
      (log/info "Uploading to S3" {:id id :s3-key s3-key})
      (s3/upload-file (System/getenv "S3_BUCKET_NAME") temp-file s3-key)
      (io/delete-file temp-file)
      (let [end-time (System/currentTimeMillis)
            duration (- end-time start-time)]
        (db/update-report-status! datasource id "completed" s3-key duration)
        (log/info "Report completed successfully" {:id id :s3-key s3-key :duration-ms duration})))
    (catch Exception e
      (log/error "Report generation failed" {:id id :error (.getMessage e)})
      (db/update-report-status! datasource id "error" nil 0))))

(defn process-report-async! [id datasource params]
  (future (generate-csv! id datasource params)))
