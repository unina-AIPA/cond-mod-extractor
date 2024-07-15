#!/bin/sh

rm experiments.zip
mvn clean compile assembly:single
mkdir experiments
cp run_tests.sh experiments/
cp target/owlapi-modularity-3.4.10-jar-with-dependencies.jar experiments/
cp README.md experiments/
zip -r experiments.zip experiments/
rm -r experiments/
