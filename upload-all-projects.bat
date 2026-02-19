@echo off
echo ========================================================
echo  Upload All Projects to GitHub
echo  Repository: master-system-design-with-spring-boot
echo  Organization: Codes-tutorials
echo ========================================================

echo.
echo Step 1: Checking Git status...
git status

echo.
echo Step 2: Adding all files...
git add .

echo.
echo Step 3: Creating commit...
git commit -m "🚀 Initial commit: Master System Design with Spring Boot

Complete collection of Spring Boot system design projects:

Projects included:
- spring-boot-rate-limiter: Advanced rate limiting with multiple algorithms
- spring-boot-url-shortener: URL shortening service with analytics
- spring-boot-redis-demo: Redis caching and LRU cache implementation
- spring-boot-stripe-payment: Payment integration with Stripe
- spring-boot-amazon-ivs: Live streaming with Amazon IVS
- spring-boot-kafka-demo: Event-driven architecture with Kafka
- spring-boot-jwt-demo: JWT authentication and authorization
- spring-boot-api-encryption: API data encryption/decryption
- spring-ai-customer-service: AI-powered customer service
- spring-aop-demo: Aspect-Oriented Programming examples
- agentic-browser: AI browser automation
- ivs-frontend-react: React frontend for IVS streaming
- crud-jpa-orphanremoval: JPA relationship management
- spring-boot-interview-questions: Comprehensive interview guide

All projects include:
✅ Complete source code
✅ Documentation and examples
✅ Docker support
✅ Production-ready configurations
✅ Testing frameworks"

echo.
echo Step 4: Verifying remote repository...
git remote -v

echo.
echo Step 5: Pushing to GitHub...
echo This will upload all projects to:
echo https://github.com/Codes-tutorials/master-system-design-with-spring-boot
echo.
set /p CONFIRM="Continue with upload? (y/N): "

if /i not "%CONFIRM%"=="y" (
    echo Upload cancelled.
    pause
    exit /b 0
)

echo.
echo Uploading to GitHub...
git push -u origin main

if errorlevel 1 (
    echo.
    echo ❌ Upload failed!
    echo.
    echo Possible solutions:
    echo 1. Make sure the repository exists on GitHub
    echo 2. Check your authentication credentials
    echo 3. Try: git push -u origin master (if main branch doesn't exist)
    echo.
    pause
    exit /b 1
)

echo.
echo ========================================================
echo ✅ Upload Successful!
echo ========================================================
echo.
echo Your projects are now available at:
echo https://github.com/Codes-tutorials/master-system-design-with-spring-boot
echo.
echo All projects are organized in the repository root.
echo.
pause