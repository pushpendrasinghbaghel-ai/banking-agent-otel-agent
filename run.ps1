# Run Banking Agent with OpenTelemetry Java Agent
# This script starts the application with the OTel Java Agent attached

param(
    [int]$Port = 8080,
    [switch]$DownloadAgent
)

$ErrorActionPreference = "Stop"
$ScriptRoot = Split-Path -Parent $MyInvocation.MyCommand.Path
$AgentPath = "$ScriptRoot\agents\opentelemetry-javaagent.jar"
$JarPath = "$ScriptRoot\target\banking-agent-0.0.1-SNAPSHOT.jar"

Write-Host "================================================" -ForegroundColor Cyan
Write-Host "  Banking Agent - OTel Java Agent Version" -ForegroundColor Cyan
Write-Host "================================================" -ForegroundColor Cyan

# Download agent if needed
if ($DownloadAgent -or -not (Test-Path $AgentPath)) {
    Write-Host "`nDownloading OpenTelemetry Java Agent..." -ForegroundColor Yellow
    New-Item -ItemType Directory -Path "$ScriptRoot\agents" -Force | Out-Null
    Invoke-WebRequest -Uri "https://github.com/open-telemetry/opentelemetry-java-instrumentation/releases/latest/download/opentelemetry-javaagent.jar" `
        -OutFile $AgentPath
    Write-Host "Downloaded to: $AgentPath" -ForegroundColor Green
}

# Build if JAR doesn't exist
if (-not (Test-Path $JarPath)) {
    Write-Host "`nBuilding application..." -ForegroundColor Yellow
    Push-Location $ScriptRoot
    mvn clean package -DskipTests -q
    Pop-Location
    Write-Host "Build complete" -ForegroundColor Green
}

# Load .env if exists
if (Test-Path "$ScriptRoot\.env") {
    Get-Content "$ScriptRoot\.env" | ForEach-Object {
        if ($_ -match '^([^#][^=]+)=(.*)$') {
            [Environment]::SetEnvironmentVariable($matches[1].Trim(), $matches[2].Trim(), "Process")
        }
    }
    Write-Host "Loaded .env file" -ForegroundColor Green
}

# Configure OTel Agent
$env:OTEL_SERVICE_NAME = "banking-agent-otel-agent"
$env:OTEL_TRACES_EXPORTER = "otlp"
$env:OTEL_METRICS_EXPORTER = "otlp"
$env:OTEL_LOGS_EXPORTER = "otlp"

# Check for Dynatrace config
if ($env:DYNATRACE_OTLP_ENDPOINT) {
    $env:OTEL_EXPORTER_OTLP_ENDPOINT = $env:DYNATRACE_OTLP_ENDPOINT
    Write-Host "OTLP Endpoint: $($env:OTEL_EXPORTER_OTLP_ENDPOINT)" -ForegroundColor Gray
}

if ($env:DYNATRACE_API_TOKEN) {
    $env:OTEL_EXPORTER_OTLP_HEADERS = "Authorization=$($env:DYNATRACE_API_TOKEN)"
    Write-Host "Auth: Configured" -ForegroundColor Gray
}

Write-Host "`nStarting on port $Port..." -ForegroundColor Yellow
Write-Host "Agent: $AgentPath" -ForegroundColor Gray
Write-Host ""

# Run with agent
java -javaagent:$AgentPath -jar $JarPath --server.port=$Port
