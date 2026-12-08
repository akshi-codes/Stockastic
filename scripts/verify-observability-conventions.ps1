[CmdletBinding()]
param()

$ErrorActionPreference = 'Stop'
$repoRoot = Split-Path -Parent $PSScriptRoot
$services = @(
    'api-gateway', 'service-registry', 'identity-service', 'market-data-service',
    'trading-service', 'portfolio-service', 'notification-service', 'market-ai-service'
)

foreach ($service in $services) {
    $configPath = Join-Path $repoRoot "services/$service/src/main/resources/application.yml"
    if (-not (Test-Path -LiteralPath $configPath)) { throw "Missing application config: $configPath" }
    $config = Get-Content -LiteralPath $configPath -Raw
    foreach ($required in @('health', 'info', 'metrics', 'probes', 'livenessstate', 'readinessstate', 'structured', 'LOG_REDACT_FIELDS')) {
        if ($config -notmatch [regex]::Escape($required)) { throw "$service is missing observability setting: $required" }
    }
}

$servletServices = @(
    'service-registry', 'identity-service', 'market-data-service', 'trading-service',
    'portfolio-service', 'notification-service', 'market-ai-service'
)
foreach ($service in $servletServices) {
    $filter = Get-ChildItem -LiteralPath (Join-Path $repoRoot "services/$service/src/main/java") -Recurse -Filter '*CorrelationIdFilter.java' -ErrorAction SilentlyContinue
    if (-not $filter) { throw "$service is missing a correlation ID filter" }
}

Write-Output "PLAT-010 observability conventions verified for $($services.Count) services."
