# Bật đăng nhập Google/Microsoft cho realm DMS qua Keycloak Admin REST. Chạy lại nhiều lần an toàn,
# dùng được cho cả realm mới và realm đã tồn tại (--import-realm bỏ qua realm đã có).
# Nguyên tắc: tài khoản Google/Microsoft CHƯA liên kết bị từ chối, không tự tạo người dùng.
# Người dùng đăng nhập bằng mật khẩu DMS rồi tự liên kết trong trang Hồ sơ.
# Cấu hình đọc lần lượt từ biến môi trường, DMS/.env, rồi file secret do start-local.ps1 tạo
# (backend/data/local-run/keycloak.env.local). Các file này không commit.

$ErrorActionPreference = 'Stop'
$projectDirectory = Split-Path -Parent $PSScriptRoot
$settingsFiles = @(
    (Join-Path $projectDirectory '.env'),
    (Join-Path $projectDirectory 'backend\data\local-run\keycloak.env.local'))

$settings = @{}
foreach ($file in $settingsFiles) {
    if (-not (Test-Path -LiteralPath $file)) { continue }
    foreach ($line in Get-Content -LiteralPath $file -Encoding UTF8) {
        # File đứng trước được ưu tiên; giá trị trống không che giá trị ở file sau.
        if ($line -match '^\s*([A-Za-z_][A-Za-z0-9_]*)\s*=(.*)$' -and -not $settings[$Matches[1]]) {
            $settings[$Matches[1]] = $Matches[2].Trim()
        }
    }
}

function Get-Setting([string] $Name, [string] $Default = '') {
    $value = [Environment]::GetEnvironmentVariable($Name)
    if (-not $value) { $value = $settings[$Name] }
    if (-not $value) { $value = $Default }
    return $value
}

$baseUrl = (Get-Setting 'DMS_KEYCLOAK_URL' 'http://localhost:8180').TrimEnd('/')
$realm = Get-Setting 'DMS_KEYCLOAK_REALM' 'dms'
$webClientId = Get-Setting 'DMS_KEYCLOAK_WEB_CLIENT_ID' 'dms-web'
$adminUser = Get-Setting 'KC_BOOTSTRAP_ADMIN_USERNAME' 'keycloak-admin'
$adminPassword = Get-Setting 'KC_BOOTSTRAP_ADMIN_PASSWORD'
$denyFlow = 'dms-social-no-signup'
# Khóa thông báo khai trong themes/dms/login/messages.
$denyMessageKey = 'dmsSocialNotLinked'

$providers = @()
foreach ($item in @(
        @{ alias = 'google'; name = 'Google'; prefix = 'DMS_GOOGLE' },
        @{ alias = 'microsoft'; name = 'Microsoft'; prefix = 'DMS_MICROSOFT' })) {
    $clientId = Get-Setting "$($item.prefix)_CLIENT_ID"
    $clientSecret = Get-Setting "$($item.prefix)_CLIENT_SECRET"
    if ($clientId -and $clientSecret) {
        $providers += @{ alias = $item.alias; name = $item.name; clientId = $clientId; clientSecret = $clientSecret }
    } elseif ($clientId -or $clientSecret) {
        throw "$($item.prefix)_CLIENT_ID and $($item.prefix)_CLIENT_SECRET must both be set."
    }
}
if ($providers.Count -eq 0) {
    throw 'Nothing to configure. Set DMS_GOOGLE_CLIENT_ID/SECRET or DMS_MICROSOFT_CLIENT_ID/SECRET in DMS/.env.'
}
if (-not $adminPassword) {
    throw 'KC_BOOTSTRAP_ADMIN_PASSWORD is missing.'
}

$token = (Invoke-RestMethod -Method Post -Uri "$baseUrl/realms/master/protocol/openid-connect/token" -Body @{
        grant_type = 'password'; client_id = 'admin-cli'; username = $adminUser; password = $adminPassword
    }).access_token
$admin = "$baseUrl/admin/realms/$realm"

function Invoke-Admin([string] $Method, [string] $Path, $Body = $null) {
    $request = @{ Method = $Method; Uri = "$admin$Path"; Headers = @{ Authorization = "Bearer $token" } }
    if ($null -ne $Body) {
        $json = ConvertTo-Json -InputObject $Body -Depth 10 -Compress
        $request.ContentType = 'application/json; charset=utf-8'
        $request.Body = [Text.Encoding]::UTF8.GetBytes($json)
    }
    $response = Invoke-RestMethod @request
    # PowerShell 5.1 trả mảng JSON như một đối tượng duy nhất; liệt kê để lọc được từng phần tử.
    $response | ForEach-Object { $_ }
}

# 1. Luồng "first broker login" chỉ có một bước từ chối: không tạo, không tự ghép tài khoản.
$flow = Invoke-Admin Get '/authentication/flows' | Where-Object { $_.alias -eq $denyFlow }
if (-not $flow) {
    Invoke-Admin Post '/authentication/flows' @{
        alias = $denyFlow; providerId = 'basic-flow'; topLevel = $true; builtIn = $false
        description = 'DMS: reject unlinked social accounts'
    } | Out-Null
}
$executions = @(Invoke-Admin Get "/authentication/flows/$denyFlow/executions")
if ($executions.Count -eq 0) {
    Invoke-Admin Post "/authentication/flows/$denyFlow/executions/execution" @{ provider = 'deny-access-authenticator' } | Out-Null
    $executions = @(Invoke-Admin Get "/authentication/flows/$denyFlow/executions")
}
if ($executions.Count -ne 1 -or $executions[0].providerId -ne 'deny-access-authenticator') {
    throw "Flow $denyFlow was changed manually. Delete it in Keycloak and run this script again."
}
$execution = $executions[0]
if ($execution.requirement -ne 'REQUIRED') {
    $execution.requirement = 'REQUIRED'
    Invoke-Admin Put "/authentication/flows/$denyFlow/executions" $execution | Out-Null
}
if (-not $execution.authenticationConfig) {
    Invoke-Admin Post "/authentication/executions/$($execution.id)/config" @{
        alias = "$denyFlow-message"; config = @{ denyErrorMessage = $denyMessageKey }
    } | Out-Null
}

# 2. Nhà cung cấp danh tính. Không đặt tenant cho Microsoft để dùng endpoint "common".
$existing = @(Invoke-Admin Get '/identity-provider/instances')
foreach ($provider in $providers) {
    $body = @{
        alias = $provider.alias; providerId = $provider.alias; displayName = $provider.name
        enabled = $true; trustEmail = $false; storeToken = $false; linkOnly = $false
        firstBrokerLoginFlowAlias = $denyFlow
        config = @{ clientId = $provider.clientId; clientSecret = $provider.clientSecret; syncMode = 'IMPORT' }
    }
    if ($existing | Where-Object { $_.alias -eq $provider.alias }) {
        Invoke-Admin Put "/identity-provider/instances/$($provider.alias)" $body | Out-Null
    } else {
        Invoke-Admin Post '/identity-provider/instances' $body | Out-Null
    }
    Write-Host "Configured $($provider.name). Redirect URI: $baseUrl/realms/$realm/broker/$($provider.alias)/endpoint"
}

# 3. Tự liên kết (kc_action=idp_link) cần dms-web được phép mang quyền account/manage-account-links.
$web = Invoke-Admin Get "/clients?clientId=$webClientId" | Select-Object -First 1
$account = Invoke-Admin Get '/clients?clientId=account' | Select-Object -First 1
if (-not $web -or -not $account) { throw "Client $webClientId or account not found in realm $realm." }
$linkRole = Invoke-Admin Get "/clients/$($account.id)/roles/manage-account-links"
Invoke-Admin Post "/clients/$($web.id)/scope-mappings/clients/$($account.id)" @($linkRole) | Out-Null

# 4. Required action idp_link phải được đăng ký và bật.
$linkAction = Invoke-Admin Get '/authentication/required-actions' | Where-Object { $_.alias -eq 'idp_link' }
if (-not $linkAction) {
    $unregistered = Invoke-Admin Get '/authentication/unregistered-required-actions' |
        Where-Object { $_.providerId -eq 'idp_link' }
    if (-not $unregistered) { throw 'This Keycloak version does not provide the idp_link action.' }
    Invoke-Admin Post '/authentication/register-required-action' @{
        providerId = 'idp_link'; name = $unregistered.name
    } | Out-Null
} elseif (-not $linkAction.enabled) {
    $linkAction.enabled = $true
    Invoke-Admin Put '/authentication/required-actions/idp_link' $linkAction | Out-Null
}

$aliases = ($providers | ForEach-Object { $_.alias }) -join ','
Write-Host "Done. Set VITE_KEYCLOAK_SOCIAL_PROVIDERS=$aliases in DMS/frontend/.env.local and restart the frontend."
