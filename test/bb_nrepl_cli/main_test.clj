(ns bb-nrepl-cli.main-test
    "Tests for CLI output formatting."
    (:require [clojure.test :refer [deftest is testing]]
              [clojure.edn :as edn]
              [bb-nrepl-cli.client :as client]
              [bb-nrepl-cli.client-test :refer [*test-port*]]
              [bb-nrepl-cli.main :as main]))

(def rich-value
     "Value exercising EDN types that JSON cannot represent faithfully."
     {:kw :some/keyword
      :set #{1 2 3}
      :sym 'a-symbol
      :ratio 1/3
      :uuid #uuid "0191f3a2-0000-7000-8000-000000000000"
      :inst #inst "2026-01-01T00:00:00.000-00:00"
      :nil nil
      :vec [1 "two" :three]})

(defn- full-output
  "Run output-result in :full mode on result, return what it printed."
  [result & {:keys [pprint]}]
  (with-out-str (main/output-result {:output :full :pprint pprint} result)))

(deftest test-full-output-is-edn
         (when *test-port*
           (let [result (client/eval! (pr-str (list 'quote rich-value)) :port *test-port*)]
             (testing "eval succeeded and value parsed"
                      (is (= "success" (:status result)))
                      (is (= rich-value (:value-parsed result))))

             (testing "full output reads back as the identical EDN map"
                      (let [read-back (edn/read-string (full-output result))]
                        (is (= result read-back))
                        (is (= rich-value (:value-parsed read-back)))))

             (testing "--pprint changes layout only, not data"
                      (is (= result (edn/read-string (full-output result :pprint true))))))))

(defn- edn-output
  "Eval code, run output-result in :edn mode, return what it printed."
  [code]
  (let [result (client/eval! code :port *test-port*)]
    (with-out-str (main/output-result {:output :edn} result))))

(deftest test-edn-output-falsy-values
         (when *test-port*
           (testing "nil and false print as EDN nil/false, not as strings"
                    ;; Regression: an `or` chain treated falsy values as missing
                    ;; and fell back to the raw string, printing "nil" / "false".
                    (is (= "nil\n" (edn-output "nil")))
                    (is (= "false\n" (edn-output "false")))
                    (is (nil? (edn/read-string (edn-output "nil"))))
                    (is (false? (edn/read-string (edn-output "false")))))

           (testing "ordinary values unchanged"
                    (is (= {:a #{1}} (edn/read-string (edn-output "{:a #{1}}")))))

           (testing "unreadable values fall back to the printed string"
                    (is (string? (edn/read-string (edn-output "(atom 1)")))))))
