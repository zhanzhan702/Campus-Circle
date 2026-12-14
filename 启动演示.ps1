# 一键启动演示环境（后端 3100 + 前端 5181）
# 用法：双击项目根目录的「启动演示.bat」，或执行：
#   powershell -NoProfile -ExecutionPolicy Bypass -File .\启动演示.ps1

$ErrorActionPreference = 'Continue'
$root = $PSScriptRoot
$backendDir = Join-Path $root 'campus-server'
$frontendDir = Join-Path $root 'campus-community-uni'
$logDir = Join-Path $root '_logs'
New-Item -ItemType Directory -Force -Path $logDir | Out-Null

function Test-PortOpen([int]$port) {
    try {
        $conn = Get-NetTCPConnection -LocalPort $port -State Listen -ErrorAction SilentlyContinue
        return [bool]$conn
    } catch {
        return $false
    }
}

Write-Host '==============================================' -ForegroundColor Cyan
Write-Host ' 校园圈 - 演示环境启动' -ForegroundColor Cyan
Write-Host '==============================================' -ForegroundColor Cyan

# ---------- 1. 后端 ----------
if (Test-PortOpen 3100) {
    Write-Host '[跳过] 后端已在运行（3100）' -ForegroundColor Yellow
} else {
    $jar = Join-Path $backendDir 'target\campus-server.jar'
    if (-not (Test-Path -LiteralPath $jar)) {
        Write-Host '[错误] 未找到后端 jar: ' -ForegroundColor Red
        Write-Host $jar -ForegroundColor Red
        Write-Host '请先用 Maven 打包，或从提交包恢复 target\campus-server.jar' -ForegroundColor Red
    } else {
        Write-Host '[启动] 后端 Spring Boot（3100）...' -ForegroundColor Green
        $backendLog = Join-Path $logDir 'backend.log'
        $backendErr = Join-Path $logDir 'backend-error.log'
        Start-Process -FilePath 'java' -ArgumentList '-Dfile.encoding=UTF-8', '-jar', 'target\campus-server.jar' -WorkingDirectory $backendDir -WindowStyle Minimized -RedirectStandardOutput $backendLog -RedirectStandardError $backendErr
    }
}

# ---------- 2. 前端 ----------
if (Test-PortOpen 5181) {
    Write-Host '[跳过] 前端已在运行（5181）' -ForegroundColor Yellow
} else {
    if (-not (Test-Path -LiteralPath (Join-Path $frontendDir 'node_modules'))) {
        Write-Host '[提示] 未找到 node_modules，正在执行 npm install（可能较慢）...' -ForegroundColor Yellow
        Start-Process -FilePath 'cmd.exe' -ArgumentList '/c', 'npm install' -WorkingDirectory $frontendDir -WindowStyle Normal -Wait
    }
    Write-Host '[启动] 前端 H5 开发服务器（5181）...' -ForegroundColor Green
    Start-Process -FilePath 'cmd.exe' -ArgumentList '/c', 'npm run dev:h5' -WorkingDirectory $frontendDir -WindowStyle Minimized
}

# ---------- 3. 等待就绪 ----------
Write-Host '[等待] 正在等待服务就绪（最多 120 秒）...' -ForegroundColor Cyan
$deadline = (Get-Date).AddSeconds(120)
$okBackend = $false
$okFrontend = $false
while ((Get-Date) -lt $deadline) {
    if (-not $okBackend) {
        if (Test-PortOpen 3100) { $okBackend = $true; Write-Host '  [OK] 后端 3100 已就绪' -ForegroundColor Green }
    }
    if (-not $okFrontend) {
        if (Test-PortOpen 5181) { $okFrontend = $true; Write-Host '  [OK] 前端 5181 已就绪' -ForegroundColor Green }
    }
    if ($okBackend -and $okFrontend) { break }
    Start-Sleep -Seconds 2
}

if (-not ($okBackend -and $okFrontend)) {
    Write-Host '[警告] 部分服务未在 120 秒内就绪，请查看 _logs 目录下的日志。' -ForegroundColor Red
    Write-Host '       后端日志: _logs\backend.log' -ForegroundColor Red
    Write-Host '       前端日志: 前端最小化窗口（或任务栏）' -ForegroundColor Red
} else {
    Write-Host ''
    Write-Host '==============================================' -ForegroundColor Cyan
    Write-Host ' 启动完成，正在打开浏览器...' -ForegroundColor Cyan
    Write-Host ' 前端: http://localhost:5181' -ForegroundColor White
    Write-Host ' 后端: http://localhost:3100/api' -ForegroundColor White
    Write-Host ' 学生 20240101 / 123456（林晓雨）' -ForegroundColor White
    Write-Host ' 教师 teacher  / 123456（陈思远）' -ForegroundColor White
    Write-Host ' 管理员 admin  / 123456' -ForegroundColor White
    Write-Host '==============================================' -ForegroundColor Cyan
    Start-Sleep -Seconds 2
    Start-Process 'http://localhost:5181'
}
