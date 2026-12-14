@echo off
if not exist out mkdir out
dir /s /b src\*.java > sources.txt
javac -d out @sources.txt
del sources.txt
copy /y src\skillgap\web\style.css out\skillgap\web\ >nul
java -cp out skillgap.Main %1
