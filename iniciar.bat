@echo off
chcp 65001 >nul
cd /d "%~dp0"
where java >nul 2>&1
if errorlevel 1 (
    echo Instale o JDK 17 ou superior e configure o PATH.
    pause
    exit /b 1
)
echo Acesse http://localhost:8080 no navegador.
java -Dfile.encoding=UTF-8 --add-modules jdk.httpserver ConsumoLavadora.java
pause
