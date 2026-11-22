param([string]$Email)
$ErrorActionPreference='Stop'
$senderPreference=Join-Path $PSScriptRoot '.env.mail.sender.local.txt'
if([string]::IsNullOrWhiteSpace($Email) -and (Test-Path -LiteralPath $senderPreference)){$Email=(Get-Content -LiteralPath $senderPreference -Raw).Trim()}
if([string]::IsNullOrWhiteSpace($Email)){$Email=Read-Host 'Gmail sender address'}
if($Email -notmatch '^[^\s@]+@gmail\.com$'){throw 'Enter a valid Gmail address'}
$mailSecret=Read-Host 'Google App Password (hidden; do not use your normal Gmail password)' -AsSecureString
if($mailSecret.Length -eq 0){throw 'App Password is required'}
$mailCredential=[System.Management.Automation.PSCredential]::new($Email,$mailSecret)
# Windows DPAPI encrypts this credential for the current Windows user.
$mailCredential | Export-Clixml -LiteralPath (Join-Path $PSScriptRoot '.env.mail.credentials.local.xml')
Set-Content -LiteralPath $senderPreference -Value $Email -Encoding utf8
Write-Output 'Encrypted mail settings saved locally. Restarting the backend.'
& (Join-Path $PSScriptRoot 'Start-Local.ps1')
