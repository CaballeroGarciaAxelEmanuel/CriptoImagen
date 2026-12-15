@echo off
setlocal enabledelayedexpansion
cd /d "%~dp0"
if exist target\classes rmdir /s /q target\classes
mkdir target\classes
(for /r src\main\java %%f in (*.java) do (
  set "p=%%f"
  echo "!p:\=/!"
)) > target\sources.txt
javac --release 21 -encoding UTF-8 -d target\classes @target\sources.txt || exit /b 1
jar --create --file target\CriptoImagen.jar --main-class criptoimagen.Aplicacion -C target\classes . || exit /b 1
echo Listo: target\CriptoImagen.jar
echo Para ejecutar: java -jar target\CriptoImagen.jar
