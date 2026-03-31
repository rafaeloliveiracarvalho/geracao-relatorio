(ns frontend.core
  (:require [reagent.dom :as rdom]
            [re-frame.core :as rf]
            [frontend.events]
            [frontend.subs]
            [frontend.effects]
            [frontend.views :as views]))

(defn ^:export init []
  (rf/dispatch-sync [:initialize-db])
  (rf/dispatch [:fetch-reports])
  (rdom/render [views/main-panel]
               (.getElementById js/document "app")))
