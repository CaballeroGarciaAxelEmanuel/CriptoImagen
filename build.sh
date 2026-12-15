#!/bin/sh
set -e
cd "$(dirname "$0")"
rm -rf target/classes
mkdir -p target/classes
javac --release 21 -encoding UTF-8 -d target/classes $(find src/main/java -name '*.java')
jar --create --file target/CriptoImagen.jar --main-class criptoimagen.Aplicacion -C target/classes .
echo "Listo: target/CriptoImagen.jar"
echo "Para ejecutar: java -jar target/CriptoImagen.jar"
