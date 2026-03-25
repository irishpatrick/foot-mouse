(ns footmouse.core
  (:import (java.awt Robot)
           (java.awt.event InputEvent)
           (java.time Duration Instant)
           (org.hid4java HidDevice HidManager HidServicesListener HidServicesSpecification))
  (:require [chime.core :as ch]
            [cljfx.api :as fx]))

(def vec-vendorid 0x5f3)
(def vec-footpedal-productid 0xff)
(def vec-footpedal-left 0x1)
(def vec-footpedal-middle 0x2)
(def vec-footpedal-right 0x4)

(defn list-devices []
  (let [listener (reify HidServicesListener)
        hid-service-spec (doto (HidServicesSpecification.) (.setAutoStart false))
        hid-services (doto (HidManager/getHidServices hid-service-spec) (.addHidServicesListener listener) (.start))]
    (seq (.getAttachedHidDevices hid-services))))

(defn get-device [devices vid pid]
  (first (filter #(and (= (.getVendorId %) vid) (= (.getProductId %) pid)) devices)))

(defn build-action-list [old-state new-state]
  (filter (fn [[key value]] (not= value (get old-state key))) (vec new-state)))

(def mousePress (memfn mousePress mask))
(def mouseRelease (memfn mouseRelease mask))
(defn exec-action-list [actions robot]
  (let [button-lookup {:left 1 :right 3 :middle 2}
        action-lookup {false (partial mouseRelease (:controller robot)) true (partial mousePress (:controller robot))}]
    (vec (map (fn [[button state]] ((get action-lookup (> state 0)) (InputEvent/getMaskForButton (get button-lookup button)))) actions))))

(defn process-footpedal-event [event robot]
  (when (some? event)
    (let [dev-state (first event)
          left (bit-and dev-state vec-footpedal-left)
          middle (bit-and dev-state vec-footpedal-middle)
          right (bit-and dev-state vec-footpedal-right)
          state {:left left :middle middle :right right}]

      (exec-action-list (build-action-list {:state robot} state) robot)
      (assoc robot :state state))))

(defn dev-poller [dev robot]
  (fn [time]
    (process-footpedal-event (seq (.read dev)) robot)))

(defn connect-device [dev]
  (if-not (.open dev)
    (println "error!" (.getLastErrorMessage dev))
    (do
      (.setNonBlocking dev true)
      (let [robot {:controller (Robot.) :state {:left 0 :middle 0 :right 0}}]
        {:dev dev
         :robot robot
         :poll (ch/chime-at (ch/periodic-seq (Instant/now) (Duration/ofMillis 10)) (dev-poller dev robot))}))))

; ui
(def *state (atom {:title "Title" :connected false}))

(defn connect-button [{:keys [connected]}]
  {:fx/type :button
   :text (if connected "Disconnect" "Connect")
   :on-action (fn [_]
                (when (not connected) (connect-device (get-device (list-devices) vec-vendorid vec-footpedal-productid)))
                (swap! *state assoc :connected (not connected)))})

(defn root [{:keys [connected]}]
  {:fx/type :stage :showing true :title "title" :width 300 :height 100 :scene 
    {:fx/type :scene :root 
      {:fx/type :v-box :alignment :center :children 
        [
         {:fx/type connect-button :connected connected}
        ]}}})

(def renderer (fx/create-renderer :middleware (fx/wrap-map-desc assoc :fx/type root)))

(defn -main [& args]
  (System/setProperty "java.awt.headless" "false")
  (fx/mount-renderer *state renderer))
