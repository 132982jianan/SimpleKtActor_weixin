@echo off
chcp 65001 >nul
setlocal EnableExtensions

rem 所有路径相对脚本所在目录（%~dp0）解析，无本机绝对路径依赖
set "DEPLOY_DIR=%~dp0"
set "ROOT_DIR=%DEPLOY_DIR%.."
set "SERVER_DIR=%ROOT_DIR%\server"
set "DIST_DIR=%SERVER_DIR%\server\build\install\server"
set "TARGET_DIR=%DEPLOY_DIR%data\chatserver"

echo [1/4] 正在编译并打包服务端发行目录 (:server:installDist)...
pushd "%SERVER_DIR%"
call gradlew.bat :server:installDist
if errorlevel 1 (
    echo [ERROR] Gradle 编译打包失败
    popd
    goto :failed
)
popd

echo [2/4] 正在尝试关闭现有 Docker Compose 集群...
pushd "%DEPLOY_DIR%"
docker compose down --remove-orphans
if errorlevel 1 (
    echo [WARN] 关闭现有 Docker Compose 集群返回非零状态，将继续同步产物并启动...
)
popd

echo [3/4] 正在同步服务端产物与 Luban 配置至 deploy\data\chatserver...
if not exist "%TARGET_DIR%" mkdir "%TARGET_DIR%"
if not exist "%TARGET_DIR%\logs" mkdir "%TARGET_DIR%\logs"
if exist "%TARGET_DIR%\bin" rmdir /s /q "%TARGET_DIR%\bin"
if exist "%TARGET_DIR%\lib" rmdir /s /q "%TARGET_DIR%\lib"
xcopy /E /I /Y "%DIST_DIR%\*" "%TARGET_DIR%\" >nul
if errorlevel 1 (
    echo [ERROR] 同步产物失败
    goto :failed
)

if exist "%ROOT_DIR%\server\common\src\main\resources\config\json" (
    if not exist "%TARGET_DIR%\config\json" mkdir "%TARGET_DIR%\config\json"
    xcopy /E /I /Y "%ROOT_DIR%\server\common\src\main\resources\config\json\*" "%TARGET_DIR%\config\json\" >nul
)

if exist "%ROOT_DIR%\server\common\src\main\resources\application.yml" (
    if not exist "%TARGET_DIR%\config" mkdir "%TARGET_DIR%\config"
    copy /Y "%ROOT_DIR%\server\common\src\main\resources\application.yml" "%TARGET_DIR%\config\application.yml" >nul
)

echo [4/4] 正在启动 Docker Compose 全集群（nacos/mongodb/portal1/center1/chat1-3/game1-3）...
pushd "%DEPLOY_DIR%"
docker compose up -d --force-recreate --remove-orphans
if errorlevel 1 (
    echo [ERROR] Docker Compose 启动失败
    popd
    goto :failed
)
popd

echo.
echo [SUCCESS] 分布式聊天室集群启动完成！
echo   Portal  : http://127.0.0.1:8080/game  ^|  http://127.0.0.1:8080/health
echo   Game1~3 : ws://127.0.0.1:8081/ws  ^|  ws://127.0.0.1:8082/ws  ^|  ws://127.0.0.1:8083/ws
echo   Center1 : 127.0.0.1:9201
echo   Chat1~3 : 127.0.0.1:9001  ^|  127.0.0.1:9002  ^|  127.0.0.1:9003
echo   Nacos   : http://127.0.0.1:38080
echo   MongoDB : mongodb://127.0.0.1:37017
set "EXIT_CODE=0"
goto :finish

:failed
set "EXIT_CODE=1"

:finish
if /I "%CHATROOM_NO_PAUSE%"=="1" (
    endlocal & exit /b %EXIT_CODE%
)
echo.
echo 按任意键结束脚本 . . .
pause >nul
endlocal & exit /b %EXIT_CODE%
