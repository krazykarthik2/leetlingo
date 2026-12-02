@echo off
cd /d "%~dp0AIContentMachine"
echo Running AIContentMachine (Scrape -^> ministral-3:3b Generate -^> Judge -^> Submit)...
node src/pipeline.js --apply --submit
if errorlevel 1 (
  echo Pipeline failed. Ensure Ollama is running with ministral-3:3b.
  pause
  exit /b 1
)
echo Done!
pause
