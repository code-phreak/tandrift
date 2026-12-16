$ErrorActionPreference='Stop'
Set-Location $PSScriptRoot
$dir=Join-Path $env:LOCALAPPDATA 'TandriftSigning'
$env:TANDRIFT_KEY=Join-Path $dir 'upload.p12'
$secret=Join-Path $dir 'password.dpapi'
if (!(Test-Path $dir)) {
 New-Item -ItemType Directory $dir | Out-Null
 $sid=[System.Security.Principal.WindowsIdentity]::GetCurrent().User.Value
 icacls.exe $dir /inheritance:r /grant:r "*$($sid):(OI)(CI)F" | Out-Null
 if($LASTEXITCODE){throw 'ACL setup failed'}
 $bytes=New-Object byte[] 36
 [Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($bytes)
 ConvertTo-SecureString ([Convert]::ToBase64String($bytes)) -AsPlainText -Force | ConvertFrom-SecureString | Set-Content $secret
}
try {
 $secure=Get-Content $secret | ConvertTo-SecureString
 $env:TANDRIFT_PASS=[System.Net.NetworkCredential]::new('',$secure).Password
 if(!(Test-Path $env:TANDRIFT_KEY)){
  $keytool=(Get-ChildItem '.tools/java/jdk*/bin/keytool.exe')[0].FullName
  & $keytool -genkeypair -alias tandrift -keyalg RSA -keysize 4096 -validity 15000 -dname 'CN=Tandrift' -storetype PKCS12 -keystore $env:TANDRIFT_KEY -storepass:env TANDRIFT_PASS
  if($LASTEXITCODE){throw 'Key creation failed'}
 }
 python build.py release
 if($LASTEXITCODE){throw 'Release failed'}
} finally {Remove-Item Env:TANDRIFT_PASS -ErrorAction SilentlyContinue}
