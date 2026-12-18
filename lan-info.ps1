param([switch]$Firewall)
& (Join-Path $PSScriptRoot '局域网访问.ps1') -Firewall:$Firewall
