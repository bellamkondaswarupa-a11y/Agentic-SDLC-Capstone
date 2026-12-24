$ErrorActionPreference = 'Stop'

function Send-Context {
    param([string]$Message)
    [Console]::Out.Write((@{ additionalContext = $Message } | ConvertTo-Json -Compress))
    exit 0
}

function Send-Empty {
    [Console]::Out.Write('{}')
    exit 0
}

function Get-Field {
    param($Object, [string[]]$Names)
    if ($null -eq $Object) { return $null }
    foreach ($name in $Names) {
        $property = $Object.PSObject.Properties[$name]
        if ($null -ne $property) { return $property.Value }
    }
    return $null
}

function Collect-PathValues {
    param($Object, [System.Collections.Generic.List[string]]$Values)
    if ($null -eq $Object) { return }
    if ($Object -is [System.Collections.IDictionary]) {
        foreach ($key in $Object.Keys) {
            $value = $Object[$key]
            if ([string]$key -match '(?i)(path|file|uri|target|destination)' -and $value -is [string]) {
                $Values.Add($value)
            } else {
                Collect-PathValues -Object $value -Values $Values
            }
        }
        return
    }
    if ($Object -is [System.Array]) {
        foreach ($item in $Object) { Collect-PathValues -Object $item -Values $Values }
        return
    }
    if ($Object -is [string]) { return }
    foreach ($property in $Object.PSObject.Properties) {
        if ($property.Name -match '(?i)(path|file|uri|target|destination)' -and $property.Value -is [string]) {
            $Values.Add([string]$property.Value)
        } else {
            Collect-PathValues -Object $property.Value -Values $Values
        }
    }
}

try {
    $raw = [Console]::In.ReadToEnd()
    $event = ConvertFrom-Json -InputObject $raw
    $toolArgs = $event.toolArgs
    if ($null -eq $toolArgs) { $toolArgs = $event.tool_input }
    $paths = New-Object 'System.Collections.Generic.List[string]'
    Collect-PathValues -Object $toolArgs -Values $paths
    if ($event.toolName -match '(?i)apply_patch') {
        $patchText = Get-Field -Object $toolArgs -Names @('patch', 'diff', 'content')
        if ($null -eq $patchText) { $patchText = [string]$toolArgs }
        foreach ($match in [regex]::Matches([string]$patchText, '(?m)\*\*\*\s+(?:Add|Update|Delete) File:\s*([^\r\n]+)')) {
            $paths.Add($match.Groups[1].Value.Trim())
        }
    }
    $normalizedPaths = foreach ($path in $paths) { $path -replace '\\', '/' }
    $pathText = $normalizedPaths -join "`n"

    if ($pathText -notmatch '(?i)(src[/\\].*\.java|pom\.xml|src/main/resources/.*|src/test/resources/.*|\.github[/\\]hooks[/\\].*\.json)') {
        Send-Empty
    }

    if ($pathText -match '(?i)\.github[/\\]hooks[/\\][^\r\n]+\.json') {
        foreach ($path in $paths) {
            if ($path -match '(?i)\.github[/\\]hooks[/\\].+\.json$') {
                $candidate = $path -replace '\\', '/'
                if (Test-Path -LiteralPath $candidate) {
                    Get-Content -LiteralPath $candidate -Raw | ConvertFrom-Json | Out-Null
                }
            }
        }
    }

    if ($pathText -notmatch '(?i)(src[/\\].*\.java|pom\.xml|src/main/resources/.*|src/test/resources/.*)') {
        Send-Context 'Copilot hook JSON parsed successfully. Runtime discovery still requires a trusted workspace and an installed Copilot harness.'
    }

    $wrapper = Join-Path (Get-Location).Path 'mvnw.cmd'
    if (-not (Test-Path -LiteralPath $wrapper)) {
        Send-Context 'Automated Maven verification was not run because mvnw.cmd is not present yet. Run mvnw.cmd verify after TASK-001 establishes the wrapper.'
    }

    $null = & $wrapper -q verify 2>&1
    $exitCode = $LASTEXITCODE
    if ($exitCode -ne 0) {
        Send-Context "Automated Maven verification FAILED with exit code $exitCode. Inspect the Maven/Surefire/Failsafe/JaCoCo output and fix the failure; do not weaken the 80% coverage gate."
    }
    Send-Context 'Automated Maven verification passed, including available unit tests, integration tests, and the JaCoCo line-coverage check.'
} catch {
    Send-Context 'Automated validation hook encountered an error. Review the hook/runtime and run the prescribed verification manually; do not treat this edit as validated.'
}
