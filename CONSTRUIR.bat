@echo off
cd /d "%~dp0"
echo Compilando The Shooting Star... (la primera vez tarda 5-15 minutos)
call gradlew.bat build
if errorlevel 1 (
  echo.
  echo ERROR al compilar. Revisa que tengas Java 17 instalado.
  pause
  exit /b 1
)
echo.
echo LISTO: copia el .jar de la carpeta que se abrira a tu carpeta mods
explorer build\libs
pause
