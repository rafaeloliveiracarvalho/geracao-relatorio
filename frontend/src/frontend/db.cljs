(ns frontend.db)

(def default-db
  {:reports []
   :loading? false
   :form {:id_negociador ""
          :tipo_evento "ordem"
          :data ""}
   :message nil})
