@echo off
echo ========================================================
echo  Setup GitHub Repository
echo  Repository: master-system-design-with-spring-boot
echo ========================================================

echo.
echo Step 1: Checking if Git is initialized...
if not exist ".git" (
    echo Initializing Git repository...
    git init
    echo ✅ Git initialized
) else (
    echo ✅ Git already initialized
)

echo.
echo Step 2: Setting up remote repository...
git remote remove origin 2>nul
git remote add origin https://github.com/Codes-tutorials/master-system-design-with-spring-boot.git
echo ✅ Remote repository configured

echo.
echo Step 3: Setting up main branch...
git branch -M main
echo ✅ Main branch configured

echo.
echo Step 4: Verifying configuration...
echo Remote URL:
git remote -v
echo.
echo Current branch:
git branch

echo.
echo ========================================================
echo ✅ Setup Complete!
echo ========================================================
echo.
echo Next steps:
echo 1. Make sure the repository exists on GitHub:
echo    https://github.com/Codes-tutorials/master-system-design-with-spring-boot
echo.
echo 2. Run: upload-all-projects.bat
echo.
pause