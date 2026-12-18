param([switch]$Firewall)
$ErrorActionPreference = 'SilentlyContinue'
try { [Console]::OutputEncoding = [Text.Encoding]::UTF8 } catch {}

Write-Host ''
Write-Host '  校园圈 · 手机局域网访问（同一 Wi-Fi）' -ForegroundColor Cyan
Write-Host '  ------------------------------------------------' -ForegroundColor DarkGray

# 1) 找到本机可用的局域网 IPv4（优先默认路由所在网卡）
$candidates = @()
foreach ($ip in (Get-NetIPAddress -AddressFamily IPv4)) {
    if ($ip.IPAddress -match '^(127\.|169\.254\.)') { continue }
    $adapter = Get-NetAdapter -InterfaceIndex $ip.InterfaceIndex
    $name = if ($adapter) { $adapter.Name } else { "接口 $($ip.InterfaceIndex)" }
    if ($name -match 'vEthernet|WSL|Hyper-V|Loopback|VirtualBox|VMware|TAP|Bluetooth') { continue }
    $metric = 9999
    $route = Get-NetRoute -DestinationPrefix '0.0.0.0/0' -InterfaceIndex $ip.InterfaceIndex | Sort-Object RouteMetric | Select-Object -First 1
    if ($route) { $metric = $route.RouteMetric }
    $candidates += [pscustomobject]@{ Adapter = $name; Ip = $ip.IPAddress; Metric = $metric }
}
$candidates = $candidates | Sort-Object Metric

if (-not $candidates -or $candidates.Count -eq 0) {
    Write-Host '  [x] 没有找到局域网 IPv4，请确认已连接 Wi-Fi / 网线。' -ForegroundColor Red
    exit 1
}

# 2) 检查两个端口是否在监听
$listen5181 = Get-NetTCPConnection -State Listen -LocalPort 5181 | Select-Object -First 1
$listen3100 = Get-NetTCPConnection -State Listen -LocalPort 3100 | Select-Object -First 1
if ($listen5181) { Write-Host "  [OK] 前端 H5 开发服务：5181 正在监听" -ForegroundColor Green }
else { Write-Host '  [!] 前端 5181 未启动：请先运行 启动演示.bat（或 cd campus-community-uni; npm run dev:h5）' -ForegroundColor Yellow }
if ($listen3100) { Write-Host "  [OK] 后端接口服务：3100 正在监听" -ForegroundColor Green }
else { Write-Host '  [!] 后端 3100 未启动：请先运行 启动演示.bat（或 cd campus-server; java -jar target\campus-server.jar）' -ForegroundColor Yellow }

# 3) 输出手机访问地址，并从本机经局域网 IP 自测
$first = $true
foreach ($c in $candidates) {
    $ip = $c.Ip
    $web = "http://$ip`:5181"
    $api = "http://$ip`:3100"
    Write-Host ''
    if ($first) { Write-Host "  手机浏览器打开： $web" -ForegroundColor Cyan -BackgroundColor DarkBlue }
    else { Write-Host "  手机浏览器打开： $web" -ForegroundColor Cyan }
    Write-Host "    网卡：$($c.Adapter)   接口地址：$api" -ForegroundColor DarkGray

    if ($listen5181) {
        try { $r = Invoke-WebRequest -UseBasicParsing -Uri $web -TimeoutSec 5; Write-Host "    本机经局域网地址访问前端：HTTP $($r.StatusCode)" -ForegroundColor Green }
        catch { Write-Host "    本机经局域网地址访问前端失败：$($_.Exception.Message)" -ForegroundColor Yellow }
    }
    if ($listen3100) {
        try {
            $body = '{"account":"20240101","password":"123456"}'
            $login = Invoke-RestMethod -Uri "$api/api/auth/login" -Method Post -ContentType 'application/json' -Body $body -TimeoutSec 6
            if ($login.token) { Write-Host "    本机经局域网地址访问后端：登录接口 OK" -ForegroundColor Green }
            else { Write-Host '    后端登录自测未返回 token' -ForegroundColor Yellow }
        } catch { Write-Host "    本机经局域网地址访问后端失败：$($_.Exception.Message)" -ForegroundColor Yellow }
    }
    $first = $false
}

Write-Host ''
Write-Host '  说明：' -ForegroundColor DarkGray
Write-Host '  1. 手机必须与电脑连接同一个 Wi-Fi/热点；不能用 http://localhost:5181（localhost 指手机自己）。' -ForegroundColor DarkGray
Write-Host '  2. 前端会按你打开页面的主机名自动把接口/图片指向同一 IP 的 3100 端口，无需修改代码。' -ForegroundColor DarkGray
Write-Host '  3. 手机打不开时：关闭手机/电脑的 VPN 与代理，确认路由器没有开启“AP 隔离/客户端隔离”，' -ForegroundColor DarkGray
Write-Host '     并允许 Windows 防火墙放行 node/java（专用网络）。' -ForegroundColor DarkGray

# 4) 防火墙（需要管理员；-Firewall 参数）
$isAdmin = ([Security.Principal.WindowsPrincipal][Security.Principal.WindowsIdentity]::GetCurrent()).IsInRole([Security.Principal.WindowsBuiltInRole]::Administrator)
if ($Firewall) {
    if (-not $isAdmin) {
        Write-Host ''
        Write-Host '  [x] 添加防火墙规则需要管理员权限：请右键“终端/PowerShell”选择“以管理员身份运行”，再执行：' -ForegroundColor Yellow
        Write-Host "      powershell -ExecutionPolicy Bypass -File `"$PSCommandPath`" -Firewall" -ForegroundColor White
    } else {
        foreach ($port in @(5181, 3100)) {
            $ruleName = "校园圈 LAN TCP $port"
            $exists = Get-NetFirewallRule -DisplayName $ruleName -ErrorAction SilentlyContinue
            if (-not $exists) {
                New-NetFirewallRule -DisplayName $ruleName -Direction Inbound -Protocol TCP -LocalPort $port -Action Allow -Profile Private | Out-Null
                Write-Host "  [OK] 已添加入站规则：$ruleName（仅专用网络）" -ForegroundColor Green
            } else {
                Write-Host "  [OK] 入站规则已存在：$ruleName" -ForegroundColor Green
            }
        }
    }
} else {
    Write-Host ''
    Write-Host '  如手机连不上（Windows 防火墙拦截）：以管理员身份运行本脚本并加 -Firewall 参数：' -ForegroundColor DarkGray
    Write-Host '     右键开始菜单 → 终端(管理员)，执行： .\局域网访问.bat -Firewall' -ForegroundColor DarkGray
}
Write-Host ''