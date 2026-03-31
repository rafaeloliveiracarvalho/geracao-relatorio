(ns backend.s3
  (:require [clojure.java.io :as io]
            [taoensso.timbre :as log])
  (:import [software.amazon.awssdk.services.s3 S3Client]
           [software.amazon.awssdk.auth.credentials StaticCredentialsProvider AwsBasicCredentials]
           [software.amazon.awssdk.regions Region]
           [software.amazon.awssdk.core.sync RequestBody]
           [java.net URI]))

(def s3-client (atom nil))

(defn- get-env
  ([key]
   (get-env key nil))
  ([key default]
   (or (System/getenv key) default)))

(defn init-s3-client []
  (let [endpoint (get-env "AWS_ENDPOINT" "http://localhost:4566")
        region (get-env "AWS_REGION" "us-east-1")
        access-key (get-env "AWS_ACCESS_KEY_ID" "test")
        secret-key (get-env "AWS_SECRET_ACCESS_KEY" "test")

        creds (-> (AwsBasicCredentials/create access-key secret-key)
                  (StaticCredentialsProvider/create))

        builder (doto (S3Client/builder)
                   (.credentialsProvider creds)
                   (.region (Region/of region))
                   (.endpointOverride (URI. endpoint)))]

    (reset! s3-client (.build builder))))

(defn ensure-bucket-exists [bucket-name]
  (when-not @s3-client
    (init-s3-client))
  (try
    (.headBucket @s3-client (-> (software.amazon.awssdk.services.s3.model.HeadBucketRequest/builder)
                                (.bucket bucket-name)
                                .build))
    (log/debug "S3 bucket already exists" {:bucket bucket-name})
    (catch Exception _
      (.createBucket @s3-client (-> (software.amazon.awssdk.services.s3.model.CreateBucketRequest/builder)
                                    (.bucket bucket-name)
                                    .build))
      (log/info "S3 bucket created" {:bucket bucket-name}))))

(defn upload-file [bucket-name local-file-path s3-key]
  (when-not @s3-client
    (init-s3-client))
  (let [file (io/file local-file-path)
        put-request (-> (software.amazon.awssdk.services.s3.model.PutObjectRequest/builder)
                        (.bucket bucket-name)
                        (.key s3-key)
                        (.contentType "text/csv")
                        .build)]
    (log/info "S3 upload started" {:bucket bucket-name :key s3-key :file-size (.length file)})
    (-> @s3-client
        (.putObject put-request (RequestBody/fromFile file)))
    (log/info "S3 upload completed" {:bucket bucket-name :key s3-key}))
  (str bucket-name "/" s3-key))

(defn get-object-bytes [bucket-name s3-key]
  (when-not @s3-client
    (init-s3-client))
  (log/debug "Fetching object from S3" {:bucket bucket-name :key s3-key})
  (let [request (-> (software.amazon.awssdk.services.s3.model.GetObjectRequest/builder)
                    (.bucket bucket-name)
                    (.key s3-key)
                    .build)
        input-stream (.getObject @s3-client request)
        baos (java.io.ByteArrayOutputStream.)
        buffer (byte-array 8192)]
    (loop [len (.read input-stream buffer)]
      (when (pos? len)
        (.write baos buffer 0 len)
        (recur (.read input-stream buffer))))
    (.close input-stream)
    (let [result (.toByteArray baos)]
      (log/debug "Object fetched from S3" {:bucket bucket-name :key s3-key :size (count result)})
      result)))
