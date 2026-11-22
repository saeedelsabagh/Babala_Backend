$ErrorActionPreference='Stop'
$backendRoot=(Resolve-Path $PSScriptRoot).Path
$backendJar=Join-Path $backendRoot 'target/babala-backend-0.0.1-SNAPSHOT.jar'
if(-not(Test-Path -LiteralPath $backendJar)){throw 'Build the backend JAR first'}
if(-not $env:JWT_SECRET){throw 'JWT_SECRET is missing from your environment'}
$env:DB_URL='jdbc:mysql://localhost:3306/babala_db'
$env:PORT='8082'
$env:SPRING_PROFILES_ACTIVE='default'
$env:CORS_ALLOWED_ORIGINS='http://localhost:5174,http://127.0.0.1:5174,http://localhost:5173,http://127.0.0.1:5173'
$mailCredentialPath=Join-Path $backendRoot '.env.mail.credentials.local.xml'
$env:ACCOUNT_MAIL_ENABLED='false'
if(Test-Path -LiteralPath $mailCredentialPath){
 $mailCredential=Import-Clixml -LiteralPath $mailCredentialPath
 $senderPreference=Join-Path $backendRoot '.env.mail.sender.local.txt'
 $requestedSender=if(Test-Path -LiteralPath $senderPreference){(Get-Content -LiteralPath $senderPreference -Raw).Trim()}else{$mailCredential.UserName}
 if(-not [string]::Equals($requestedSender,$mailCredential.UserName,[StringComparison]::OrdinalIgnoreCase)){
  Write-Output 'The Gmail sender has changed. Run Configure-Mail.ps1 with the new account App Password to enable email.'
 }else{
 $env:MAIL_HOST='smtp.gmail.com';$env:MAIL_PORT='465';$env:MAIL_AUTH='true';$env:MAIL_STARTTLS='false';$env:MAIL_SSL='true'
 $env:MAIL_USERNAME=$mailCredential.UserName;$env:MAIL_FROM=$mailCredential.UserName
 $env:MAIL_PASSWORD=$mailCredential.GetNetworkCredential().Password.Replace(' ','')
 $env:ACCOUNT_MAIL_ENABLED='true'
 }
}
$listener=Get-NetTCPConnection -State Listen -LocalPort 8082 -ErrorAction SilentlyContinue
if($listener){
 $processInfo=Get-CimInstance Win32_Process -Filter "ProcessId = $($listener.OwningProcess)"
 if($processInfo.CommandLine -notlike "*$backendRoot*" -or $processInfo.CommandLine -notmatch 'babala-backend-0.0.1-SNAPSHOT.jar|com.babala.backend.BabalaBackendApplication'){throw 'Port 8082 belongs to another application'}
 Stop-Process -Id $listener.OwningProcess
}
$logDirectory=Join-Path $backendRoot 'target/logs'
New-Item -ItemType Directory -Path $logDirectory -Force | Out-Null
$java=(Get-Command java.exe).Source
$backendProcess=Start-Process -FilePath $java -ArgumentList @('-jar',('"'+$backendJar+'"')) -WorkingDirectory $backendRoot -WindowStyle Hidden -RedirectStandardOutput (Join-Path $logDirectory 'backend.log') -RedirectStandardError (Join-Path $logDirectory 'backend-error.log') -PassThru
Remove-Item Env:MAIL_PASSWORD -ErrorAction SilentlyContinue
$ready=$false
for($attempt=0;$attempt -lt 20;$attempt++){
 try{if((Invoke-WebRequest 'http://localhost:8082/api/health' -TimeoutSec 2).StatusCode -eq 200){$ready=$true;break}}catch{}
 Start-Sleep -Seconds 2
}
if(-not $ready){throw 'Backend did not become ready; inspect target/logs/backend.log'}
Write-Output "Backend ready on http://localhost:8082 (PID $($backendProcess.Id)); account mail enabled: $($env:ACCOUNT_MAIL_ENABLED)"
