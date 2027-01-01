@echo off
REM Demarre le backend QuizMaster en mode developpement.
cd /d "%~dp0"

if not exist ".venv\Scripts\python.exe" (
    echo [1/3] Creation de l'environnement virtuel...
    python -m venv .venv
    if errorlevel 1 goto :error
)

if not exist ".venv\Scripts\python.exe" goto :error

echo [2/3] Installation des dependances...
.venv\Scripts\python.exe -m pip install --quiet -r requirements-dev.txt
if errorlevel 1 goto :error

if not exist ".env" (
    copy ".env.example" ".env" >nul
    echo [!] Fichier .env cree : remplacez SECRET_KEY avant la demonstration.
)

echo [3/3] Demarrage de l'API sur http://127.0.0.1:8000 (docs : /docs)
.venv\Scripts\python.exe -m uvicorn app.main:app --reload --host 0.0.0.0 --port 8000
goto :eof

:error
echo.
echo Echec du demarrage. Verifiez que Python 3.11+ est installe et accessible.
exit /b 1
