#Requires -RunAsAdministrator

$ErrorActionPreference = 'SilentlyContinue'
[Console]::OutputEncoding = [System.Text.Encoding]::UTF8
$OutputEncoding = [System.Text.Encoding]::UTF8

function Write-Step([string]$Message) {
    Write-Host $Message -ForegroundColor Cyan
}

function Write-Ok([string]$Message) {
    Write-Host "  [OK] $Message" -ForegroundColor Green
}

Write-Host ""
Write-Host "============================================" -ForegroundColor Yellow
Write-Host "  Valorant Network Fix (VAL 29)" -ForegroundColor Yellow
Write-Host "============================================" -ForegroundColor Yellow
Write-Host ""

Write-Step "[1/6] Stopping proxy processes..."
$proxyProcesses = @(
    'clash-verge',
    'clash-verge-service',
    'Clash for Windows',
    'v2rayN',
    'sing-box',
    'nekoray',
    'proxifier'
)
foreach ($name in $proxyProcesses) {
    Get-Process -Name $name -ErrorAction SilentlyContinue | Stop-Process -Force
}
Write-Ok "Done"
Write-Host ""

Write-Step "[2/6] Disabling system Internet proxy..."
$regPath = 'HKCU:\Software\Microsoft\Windows\CurrentVersion\Internet Settings'
Set-ItemProperty -Path $regPath -Name ProxyEnable -Value 0 -Type DWord -Force
Remove-ItemProperty -Path $regPath -Name AutoConfigURL -ErrorAction SilentlyContinue
Write-Ok "Done"
Write-Host ""

Write-Step "[3/6] Resetting WinHTTP proxy..."
& netsh winhttp reset proxy
Write-Host ""

Write-Step "[4/6] Flushing DNS cache..."
& ipconfig /flushdns | Out-Null
Write-Ok "Done"
Write-Host ""

Write-Step "[5/6] Resetting Winsock / TCP/IP..."
& netsh winsock reset | Out-Null
& netsh int ip reset | Out-Null
Write-Ok "Done"
Write-Host ""

Write-Step "[6/6] Renewing IP address..."
& ipconfig /release | Out-Null
Start-Sleep -Seconds 2
& ipconfig /renew | Out-Null
Write-Ok "Done"
Write-Host ""

Write-Host "============================================" -ForegroundColor Yellow
Write-Host "  Current WinHTTP proxy:" -ForegroundColor Yellow
Write-Host "============================================" -ForegroundColor Yellow
& netsh winhttp show proxy
Write-Host ""

Write-Host "============================================" -ForegroundColor Green
Write-Host "  Fix completed!" -ForegroundColor Green
Write-Host "============================================" -ForegroundColor Green
Write-Host ""
Write-Host "Please reboot your PC, then launch Valorant." -ForegroundColor White
Write-Host ""

$reboot = Read-Host "Reboot now? (Y/N)"
if ($reboot -eq 'Y' -or $reboot -eq 'y') {
    Write-Host "Rebooting in 10 seconds. Press Ctrl+C to cancel." -ForegroundColor Yellow
    & shutdown /r /t 10 /c "Valorant network fix completed."
} else {
    Write-Host "Please reboot manually for changes to take full effect." -ForegroundColor Yellow
    Read-Host "Press Enter to exit"
}
