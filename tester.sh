#!/usr/bin/env bash
# Teste le moteur sur un PC, sans téléphone.  sudo apt install default-jdk libandroid-json-org-java
set -euo pipefail
cd "$(dirname "$0")"
mkdir -p build/tests
CP=/usr/share/java/json-android.jar
javac -nowarn -encoding UTF-8 -cp $CP -d build/tests styles/${1:-forteresse}/src/ca/atelierdez/forteresse/Mots.java src/ca/atelierdez/forteresse/Moteur.java tests/TestMoteur.java
java -cp build/tests:$CP TestMoteur
