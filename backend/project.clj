(defproject relatorio-dados-pg "0.1.0-SNAPSHOT"
  :description "Trading report generator API"
  :dependencies [[org.clojure/clojure "1.11.1"]
                 [metosin/reitit "0.5.18"]
                 [metosin/ring-http-response "0.9.3"]
                 [ring/ring-jetty-adapter "1.9.5"]
                 [ring-cors "0.1.13"]
                 [com.github.seancorfield/next.jdbc "1.3.847"]
                 [org.postgresql/postgresql "42.5.1"]
                 [cheshire "5.11.0"]
                 [integrant "0.8.0"]
                 [org.clojure/data.csv "1.0.1"]
                 [software.amazon.awssdk/s3 "2.17.0"]
                 [software.amazon.awssdk/apache-client "2.17.0"]
                 [com.taoensso/timbre "6.0.0"]]
  :main backend.core
  :target-path "target/%s"
  :profiles {:uberjar {:aot :all
                       :jvm-opts ["-Dclojure.compiler.direct-linking=true"]}}
  :source-paths ["src"]
  :resource-paths ["resources"])
