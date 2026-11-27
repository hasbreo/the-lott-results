# Run once on the owner's PC with Java keytool and authenticated GitHub CLI.
$ErrorActionPreference = 'Stop'
$repo = 'hasbreo/the-lott-results'
$vault = Join-Path ([Environment]::GetFolderPath('LocalApplicationData')) 'Hasbreo/LottRelease'
$key = Join-Path $vault 'lott-release.p12'
if (Test-Path $key) { throw "Signing identity already exists at $key. Restore its secrets instead of replacing it." }
Get-Command keytool, gh -ErrorAction Stop | Out-Null
gh auth status
if ($LASTEXITCODE -ne 0) { throw 'Sign in with gh auth login first.' }
New-Item -ItemType Directory -Force $vault | Out-Null
$bytes = New-Object byte[] 36
$rng = [Security.Cryptography.RandomNumberGenerator]::Create()
$rng.GetBytes($bytes)
$rng.Dispose()
$env:LOTT_LOCAL_PASS = [Convert]::ToBase64String($bytes)
try {
 keytool -genkeypair -alias lott -keyalg RSA -keysize 3072 -validity 10000 -storetype PKCS12 -keystore $key -storepass:env LOTT_LOCAL_PASS -dname 'CN=Hasbreo Lott Results'
 if ($LASTEXITCODE -ne 0) { throw 'Key creation failed.' }
 (ConvertTo-SecureString $env:LOTT_LOCAL_PASS -AsPlainText -Force | ConvertFrom-SecureString) | Set-Content (Join-Path $vault 'password.dpapi')
 $secrets = @{ LOTT_KEYSTORE_BASE64=[Convert]::ToBase64String([IO.File]::ReadAllBytes($key)); LOTT_KEY_ALIAS='lott'; LOTT_STORE_PASSWORD=$env:LOTT_LOCAL_PASS; LOTT_KEY_PASSWORD=$env:LOTT_LOCAL_PASS }
 foreach ($name in $secrets.Keys) {
   $secrets[$name] | gh secret set $name --repo $repo
   if ($LASTEXITCODE -ne 0) { throw "Failed setting $name. Preserve the existing key in $vault." }
 }
 gh workflow run release.yml --repo $repo --ref main
 if ($LASTEXITCODE -ne 0) { throw 'Secrets installed. Trigger Signed Android release in GitHub Actions.' }
 Write-Output "Release requested. Keep the keystore and a recoverable password backup. The DPAPI password copy is tied to this Windows login: $vault"
} finally { Remove-Item Env:LOTT_LOCAL_PASS }
