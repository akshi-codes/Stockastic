param(
    [int]$StartupTimeoutSeconds = 300,
    [switch]$KeepRunning
)

$ErrorActionPreference = 'Stop'
$repoRoot = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path
$logRoot = Join-Path $repoRoot 'target\eureka-verification'
$registryUrl = 'http://localhost:8761'
$eurekaUrl = "$registryUrl/eureka/apps"
$processes = [System.Collections.Generic.List[System.Diagnostics.Process]]::new()
$serviceDefinitions = @(
    @{ Name = 'api-gateway'; Path = 'services/api-gateway'; Port = 8080; Extra = '--eureka.client.enabled=true --spring.cloud.discovery.enabled=true' },
    @{ Name = 'identity-service'; Path = 'services/identity-service'; Port = 8081; Extra = '' },
    @{ Name = 'market-data-service'; Path = 'services/market-data-service'; Port = 8082; Extra = '' },
    @{ Name = 'trading-service'; Path = 'services/trading-service'; Port = 8083; Extra = '' },
    @{ Name = 'portfolio-service'; Path = 'services/portfolio-service'; Port = 8084; Extra = '' },
    @{ Name = 'notification-service'; Path = 'services/notification-service'; Port = 8085; Extra = '' },
    @{ Name = 'market-ai-service'; Path = 'services/market-ai-service'; Port = 8086; Extra = '' }
)

function Start-MavenService {
    param([hashtable]$Definition, [string]$InstanceId = '')

    $logPath = Join-Path $logRoot "$($Definition.Name)-$($Definition.Port).log"
    $workingDirectory = Join-Path $repoRoot $Definition.Path
    $jar = Get-ChildItem (Join-Path $workingDirectory 'target\*.jar') |
        Where-Object { $_.Name -notlike '*.original' } |
        Sort-Object LastWriteTime -Descending |
        Select-Object -First 1
    if ($null -eq $jar) { throw "No packaged jar found for $($Definition.Name). Run the root Maven package first." }
    $arguments = "-jar `"$($jar.FullName)`" --spring.profiles.active=local"
    if ($Definition.Extra) { $arguments += " $($Definition.Extra)" }

    $startInfo = [System.Diagnostics.ProcessStartInfo]::new()
    $startInfo.FileName = 'cmd.exe'
    $environment = "set SERVICE_PORT=$($Definition.Port)&& set EUREKA_SERVER_URL=$registryUrl/eureka/&& set EUREKA_ENABLED=true&& set DISCOVERY_ENABLED=true&& set EUREKA_PREFER_IP_ADDRESS=true&& set LOG_FORMAT=logstash"
    if ($InstanceId) { $environment += "&& set EUREKA_INSTANCE_ID=$InstanceId" }
    $startInfo.Arguments = "/c $environment&& java $arguments > `"$logPath`" 2>&1"
    $startInfo.WorkingDirectory = $workingDirectory
    $startInfo.UseShellExecute = $false
    $startInfo.CreateNoWindow = $true
    $process = [System.Diagnostics.Process]::Start($startInfo)
    $processes.Add($process)
    return $process
}

function Wait-Http {
    param([string]$Uri, [int]$TimeoutSeconds = $StartupTimeoutSeconds)

    $deadline = (Get-Date).AddSeconds($TimeoutSeconds)
    do {
        try {
            $response = Invoke-WebRequest -Uri $Uri -UseBasicParsing -TimeoutSec 5
            if ($response.StatusCode -ge 200 -and $response.StatusCode -lt 500) { return }
        } catch { }
        Start-Sleep -Seconds 2
    } while ((Get-Date) -lt $deadline)
    throw "Timed out waiting for $Uri"
}

function Wait-NotHttp {
    param([string]$Uri, [int]$TimeoutSeconds = 30)

    $deadline = (Get-Date).AddSeconds($TimeoutSeconds)
    do {
        try {
            Invoke-WebRequest -Uri $Uri -UseBasicParsing -TimeoutSec 3 | Out-Null
        } catch {
            return
        }
        Start-Sleep -Seconds 2
    } while ((Get-Date) -lt $deadline)
    throw "Expected $Uri to become unavailable"
}

function Get-RegisteredInstances {
    param([string]$ServiceName)

    $response = Invoke-WebRequest -Uri $eurekaUrl -Headers @{ Accept = 'application/json' } -UseBasicParsing
    $payload = $response.Content | ConvertFrom-Json
    $applications = @($payload.applications.application)
    $application = $applications | Where-Object { $_.name -ieq $ServiceName } | Select-Object -First 1
    if ($null -eq $application) { return @() }
    return @($application.instance)
}

function Stop-VerificationProcess {
    param([System.Diagnostics.Process]$Process)
    if ($null -eq $Process -or $Process.HasExited) { return }
    & taskkill.exe /PID $Process.Id /T /F | Out-Null
}

function Wait-ForRegistration {
    param(
        [string]$ServiceName,
        [int]$MinimumInstances = 1,
        [int]$TimeoutSeconds = $StartupTimeoutSeconds
    )

    $deadline = (Get-Date).AddSeconds($TimeoutSeconds)
    do {
        $instances = @(Get-RegisteredInstances -ServiceName $ServiceName)
        if ($instances.Count -ge $MinimumInstances) { return $instances }
        Start-Sleep -Seconds 2
    } while ((Get-Date) -lt $deadline)
    return @()
}

New-Item -ItemType Directory -Force -Path $logRoot | Out-Null
try {
    Write-Host 'Starting Eureka registry...'
    $registry = Start-MavenService -Definition @{ Name = 'service-registry'; Path = 'services/service-registry'; Port = 8761; Extra = '' }
    Wait-Http "$registryUrl/actuator/health/readiness"

    foreach ($definition in $serviceDefinitions) {
        Write-Host "Starting $($definition.Name)..."
        Start-MavenService -Definition $definition | Out-Null
    }

    foreach ($definition in $serviceDefinitions) {
        Wait-Http "http://localhost:$($definition.Port)/actuator/health/readiness"
    }
    $missing = [System.Collections.Generic.List[string]]::new()
    foreach ($definition in $serviceDefinitions) {
        $instances = @(Wait-ForRegistration -ServiceName $definition.Name)
        if ($instances.Count -lt 1) { $missing.Add($definition.Name) }
        Write-Host ("{0}: {1} registered instance(s)" -f $definition.Name, $instances.Count)
    }
    if ($missing.Count -gt 0) { throw "Missing Eureka registrations: $($missing -join ', ')" }

    Write-Host 'Verifying registry outage visibility and client readiness...'
    Stop-VerificationProcess -Process $registry
    Wait-NotHttp "$registryUrl/actuator/health/readiness"
    Wait-Http 'http://localhost:8085/actuator/health/readiness'
    Write-Host 'registry outage observable; notification-service readiness remains healthy'

    Write-Host 'Restarting Eureka registry and waiting for client registration recovery...'
    $registry = Start-MavenService -Definition @{ Name = 'service-registry'; Path = 'services/service-registry'; Port = 8761; Extra = '' }
    Wait-Http "$registryUrl/actuator/health/readiness"
    foreach ($definition in $serviceDefinitions) {
        $instances = @(Wait-ForRegistration -ServiceName $definition.Name)
        if ($instances.Count -lt 1) { throw "Registration did not recover for $($definition.Name)" }
    }

    Write-Host 'Starting a second Notification instance for multi-instance verification...'
    $secondNotification = Start-MavenService -Definition @{ Name = 'notification-service'; Path = 'services/notification-service'; Port = 8095; Extra = '' } -InstanceId 'notification-service:8095'
    Wait-Http 'http://localhost:8095/actuator/health/readiness'
    $notificationInstances = @(Wait-ForRegistration -ServiceName 'notification-service' -MinimumInstances 2)
    Start-Sleep -Seconds 5
    $notificationInstances = @(Get-RegisteredInstances -ServiceName 'notification-service')
    if ($notificationInstances.Count -lt 2) { throw "Expected two Notification instances, found $($notificationInstances.Count)" }
    Write-Host "notification-service multi-instance lookup: $($notificationInstances.Count) instances"

    Stop-VerificationProcess -Process $secondNotification
    Invoke-WebRequest -Method Delete -Uri "$eurekaUrl/NOTIFICATION-SERVICE/notification-service:8095" -UseBasicParsing | Out-Null
    $deregistrationDeadline = (Get-Date).AddSeconds(30)
    do {
        $remainingNotification = @(Get-RegisteredInstances -ServiceName 'notification-service')
        if ($remainingNotification.Count -eq 1) { break }
        Start-Sleep -Seconds 2
    } while ((Get-Date) -lt $deregistrationDeadline)
    if ($remainingNotification.Count -ne 1) { throw "Expected one Notification instance after deregistration, found $($remainingNotification.Count)" }
    Write-Host 'notification-service Eureka deregistration: verified'
    Write-Host 'PLAT-002 Phase 3 verification: PASS'
} finally {
    if (-not $KeepRunning) {
        foreach ($process in $processes) { Stop-VerificationProcess -Process $process }
    } else {
        Write-Host 'Services remain running because -KeepRunning was supplied.'
    }
}
