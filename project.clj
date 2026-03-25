(defproject footmouse "0.1.0-SNAPSHOT"
  :description "FIXME: write description"
  :url "https://example.com/FIXME"
  :license {:name "EPL-2.0 OR GPL-2.0-or-later WITH Classpath-exception-2.0"
            :url "https://www.eclipse.org/legal/epl-2.0/"}
  :dependencies [[org.clojure/clojure "1.12.2"]
                 [jarohen/chime "0.3.3"]
                 [cljfx "1.10.6"]
                 ;; Source: https://mvnrepository.com/artifact/org.hid4java/hid4java
                 [org.hid4java/hid4java "0.8.0"]]
  :repl-options {:init-ns footmouse.core})
