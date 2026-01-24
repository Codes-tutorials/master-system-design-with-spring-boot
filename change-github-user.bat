@echo off
echo Changing GitHub User Configuration
echo ==================================

echo Step 1: Updating Git global configuration...
git config --global user.name "Codes-tutorials"
git config --global user.email "codes.tutorials@example.com"

echo Step 2: Clearing cached credentials...
REM Clear Windows Credential Manager for GitHub
cmdkey /delete:git:https://github.com 2>nul
cmdkey /delete:github.com 2>nul

echo Step 3: Setting credential helper...
git config --global credential.helper manager

echo Step 4: Checking current configuration...
echo Current Git configuration:
git config --global user.name
git config --global user.email

echo Step 5: Checking remote URLs...
echo Current remote URLs:
git remote -v

echo.
echo ✅ GitHub user configuration updated!
echo.
echo Next steps:
echo 1. When you next push to GitHub, you'll be prompted to authenticate
echo 2. Use your Codes-tutorials GitHub credentials
echo 3. Or use a Personal Access Token for the Codes-tutorials account
echo.
echo To test the configuration, try:
echo   git push origin main
echo.
pause