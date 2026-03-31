(ns backend.handler
  (:require [backend.db :as db]
            [backend.service :as svc]
            [backend.s3 :as s3]
            [ring.util.http-response :as response]
            [ring.util.io]
            [taoensso.timbre :as log])
  (:import [java.io ByteArrayInputStream]))

(defn create-report [datasource]
  (fn [{{:keys [id_negociador tipo_evento data] :as params} :body-params}]
    (if (and id_negociador tipo_evento data)
      (let [id (db/create-report-request! datasource params)]
        (log/info "Report request received" {:id id :id_negociador id_negociador :tipo_evento tipo_evento :data data})
        (svc/process-report-async! id datasource params)
        (response/ok {:id id}))
      (do
        (log/warn "Report request missing required fields" {:params params})
        (response/bad-request {:error "Missing required filters"})))))

(defn list-reports [datasource]
  (fn [_]
    (log/debug "Fetching all reports")
    (response/ok (db/fetch-all-reports datasource))))

(defn download-report [datasource]
  (fn [{{:keys [id]} :path-params}]
    (let [report (db/get-report-by-id datasource id)]
      (if (and report (= (:status report) "completed"))
        (let [s3-key (:file_path report)
              bucket-name (System/getenv "S3_BUCKET_NAME")
              _ (log/info "Download requested" {:id id :s3-key s3-key})
              file-bytes (s3/get-object-bytes bucket-name s3-key)
              filename (last (clojure.string/split s3-key #"/"))
              stream (ByteArrayInputStream. file-bytes)]
          (-> (response/ok stream)
              (response/header "Content-Type" "text/csv")
              (response/header "Content-Disposition" (str "attachment; filename=\"" filename "\""))))
        (do
          (log/warn "Download failed - report not ready or not found" {:id id})
          (response/not-found {:error "Report not ready or not found"}))))))
