$ErrorActionPreference = 'Stop'

function Send-Decision {
    param([hashtable]$Decision)
    [Console]::Out.Write(($Decision | ConvertTo-Json -Compress -Depth 10))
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

function Normalize-WorkspacePath {
    param([string]$Path)
    $value = $Path -replace '\\', '/'
    $value = $value -replace '^file:/+', ''
    $root = '/Agentic-SDLC-Capstone/'
    $index = $value.LastIndexOf($root, [System.StringComparison]::OrdinalIgnoreCase)
    if ($index -ge 0) { $value = $value.Substring($index + $root.Length) }
    $value = $value -replace '^\./', ''
    return $value.TrimStart('/')
}

try {
    $raw = [Console]::In.ReadToEnd()
    $event = ConvertFrom-Json -InputObject $raw
    $toolName = [string](Get-Field -Object $event -Names @('toolName', 'tool_name'))
    $toolArgs = Get-Field -Object $event -Names @('toolArgs', 'tool_input')

    if ($toolName -match '(?i)(^|\.)(bash|powershell|runInTerminal|run_in_terminal|terminal)$') {
        $markerPath = Join-Path (Get-Location).Path '.github/approvals/ACTIVE_MILESTONE.md'
        if (-not (Test-Path -LiteralPath $markerPath)) {
            Send-Decision @{ permissionDecision = 'deny'; permissionDecisionReason = 'Terminal commands require an active human milestone approval. Copilot cannot create or change the approval marker.' }
        }
        $approval = (Get-Content -LiteralPath $markerPath -Raw).Trim()
        if ($approval -notmatch '^APPROVED: M[0-5]$') {
            Send-Decision @{ permissionDecision = 'deny'; permissionDecisionReason = 'The human milestone approval marker is missing or invalid. Stop and request approval.' }
        }
        $command = [string](Get-Field -Object $toolArgs -Names @('command', 'cmd', 'script', 'commandLine'))
        if ($command -match '(?i)^\s*(?:&\s*)?(?:\.[\\/])?mvnw\.cmd\s+(?:(?:-q|--quiet)\s+)?(?:clean\s+verify|verify|test|package)\s*$') {
            Send-Decision @{}
        }
        Send-Decision @{ permissionDecision = 'deny'; permissionDecisionReason = 'Only the project Maven Wrapper test/package/verify commands are allowed in a terminal. Use file tools for edits; do not run arbitrary shell commands.' }
    }

    if ($toolName -match '(?i)(^|\.)(read|read_file|readfile|view|rg|grep|glob|search|semantic_search|usages|problems|diagnostics|get_file_contents|web_fetch|web_search|ask_user|list|find|inspect)$') {
        Send-Decision @{}
    }

    if ($toolName -match '(?i)(^|\.)(create|edit|apply_patch|str_replace_editor|write)$') {
        $paths = New-Object 'System.Collections.Generic.List[string]'
        Collect-PathValues -Object $toolArgs -Values $paths
        if ($toolName -match '(?i)apply_patch') {
            $patchText = Get-Field -Object $toolArgs -Names @('patch', 'diff', 'content')
            if ($null -eq $patchText) { $patchText = [string]$toolArgs }
            foreach ($match in [regex]::Matches([string]$patchText, '(?m)\*\*\*\s+(?:Add|Update|Delete) File:\s*([^\r\n]+)')) {
                $paths.Add($match.Groups[1].Value.Trim())
            }
        }
        if ($paths.Count -eq 0) {
            Send-Decision @{ permissionDecision = 'deny'; permissionDecisionReason = 'The edit target could not be identified; fail closed and request human review.' }
        }

        $markerPath = Join-Path (Get-Location).Path '.github/approvals/ACTIVE_MILESTONE.md'
        $approval = ''
        if (Test-Path -LiteralPath $markerPath) { $approval = (Get-Content -LiteralPath $markerPath -Raw).Trim() }
        if ($approval -notmatch '^APPROVED: M[0-5]$') {
            $approval = ''
        }
        $markerPath = Join-Path (Get-Location).Path '.github/approvals/ACTIVE_MILESTONE.md'
        $approval = ''
        if (Test-Path -LiteralPath $markerPath) { $approval = (Get-Content -LiteralPath $markerPath -Raw).Trim() }
        if ($approval -notmatch '^APPROVED: M[0-5]$') { $approval = '' }
        $activeMilestone = ''
        if (-not [string]::IsNullOrWhiteSpace($approval)) {
            $activeMilestone = $approval.Substring($approval.Length - 2)
        }
        $configurationOnly = $true

        foreach ($path in $paths) {
            $relative = Normalize-WorkspacePath -Path $path
            if ($relative -match '(?i)^\.github/(agents|prompts|instructions|skills)/') { continue }
            $configurationOnly = $false
            $pathMilestones = New-Object 'System.Collections.Generic.List[string]'
            if ($relative -match '(?i)^\.github/(approvals|hooks)/') {
                Send-Decision @{ permissionDecision = 'deny'; permissionDecisionReason = 'Agents cannot create or change human approval markers or approval-gate hooks.' }
            }
            if ($relative -match '(?i)^(requirements|architecture|design-review|impl-plan)\.md$') {
                Send-Decision @{ permissionDecision = 'deny'; permissionDecisionReason = 'Approved SDLC documents are read-only unless the user explicitly authorizes a document change.' }
            }
            if ($relative -match '(?i)^(pom\.xml|mvnw(\.cmd)?|\.mvn/.*|\.gitignore|src/main/resources/.*|src/test/resources/.*|src/main/java/com/example/employees/EmployeeManagementApplication\.java|src/test/java/com/example/employees/ApplicationContextTest\.java)$') {
                $pathMilestones.Add('M0')
                if ($relative -match '(?i)^pom\.xml$') { $pathMilestones.Add('M3') }
            } elseif ($relative -match '(?i)^src/main/java/.*/employee/(entity|dto|validation|exception|repository)/|^src/test/java/.*/employee/(entity|dto|validation|exception|repository)/') {
                $pathMilestones.Add('M1')
            } elseif ($relative -match '(?i)^src/main/java/.*/employee/(service|controller)/') {
                $pathMilestones.Add('M2')
            } elseif ($relative -match '(?i)^src/test/') {
                $pathMilestones.Add('M3')
            } elseif ($relative -match '(?i)^(\.github/workflows/|performance/)') {
                $pathMilestones.Add('M4')
            } elseif ($relative -match '(?i)^README\.md$') {
                $pathMilestones.Add('M5')
            } else {
                Send-Decision @{ permissionDecision = 'deny'; permissionDecisionReason = "No approved milestone mapping exists for '$relative'. Request human review." }
            }
            if ([string]::IsNullOrWhiteSpace($activeMilestone)) {
                Send-Decision @{ permissionDecision = 'deny'; permissionDecisionReason = 'Implementation is blocked before human approval. A human must create .github/approvals/ACTIVE_MILESTONE.md; Copilot cannot grant approval.' }
            }
            if (-not $pathMilestones.Contains($activeMilestone)) {
                Send-Decision @{ permissionDecision = 'deny'; permissionDecisionReason = "The active approval '$approval' does not authorize '$relative'. Request the correct milestone approval." }
            }
        }

        if ($configurationOnly) { Send-Decision @{} }
        Send-Decision @{}
    }

    Send-Decision @{ permissionDecision = 'deny'; permissionDecisionReason = 'This tool is not explicitly approved by the milestone gate. Use a configured read or file-edit tool, or ask a human.' }
} catch {
    Send-Decision @{ permissionDecision = 'deny'; permissionDecisionReason = 'Approval hook failed closed. Stop and ask a human to inspect the hook before continuing.' }
}
