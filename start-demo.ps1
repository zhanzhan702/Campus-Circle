# 一键启动演示环境的 ASCII 文件名入口（供 .bat 调用，避免 cmd 处理中文文件名）
# 实际逻辑在本目录的 启动演示.ps1 中
$target = Join-Path $PSScriptRoot '启动演示.ps1'
if (-not (Test-Path -LiteralPath $target)) {
    Write-Host '[错误] 未找到 启动演示.ps1' -ForegroundColor Red
    exit 1
}
& $target
