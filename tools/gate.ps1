# goo quality gate. FleetView starts it through the gate field of .fleetview.json:
#   pwsh -NoProfile -File tools/gate.ps1 -Scope <ChangedFixtures|ChangedWholeProject|Everything> [-Legs a,b [-Filter p]]
#   pwsh -NoProfile -File tools/gate.ps1 -ListLegs | -SlotCount | -ListSlotted
# -ListLegs prints the leg names gate_run accepts, -SlotCount the project's slots FleetView's daemon holds, and
# -ListSlotted the commands FleetView's shell gate sends to its dev-run verb, one per line; each runs no leg.
# Decision gate-binds-its-params-and-lists-its-legs
# Decision gate-lists-gradlew-slotted-in-four-slots
# For a run, FleetView reads one line per leg, "gate: {name} {PASS|FAIL} {seconds}s whole", plus the
# exit code: 0 green, 1 red. The gradle leg also says "gate: gradle check WAITING 0.0s whole"
# while it waits for a build slot and "gate: gradle check RUNNING 0.0s whole" once it holds one.
#
# Two legs. "python tests" runs the unittest suites under tools/, and "gradle check"
# runs the Gradle check lifecycle, whose finalizer writes build/reports/digest.txt.
# A changed scope runs the legs the changed paths feed: a tools/*.py, tools/build-slots.ps1 or tools/gate.ps1
# edit feeds the python leg, a Java, resource, config or Gradle edit feeds the gradle leg, and a gradlew or
# gradlew.bat edit feeds both. Everything,
# the scope a merge fires, runs both. -Filter narrows each leg -Legs names to the tests its pattern matches: the
# python leg runs unittest -k, and the gradle leg runs test --tests alone, with no check or sca.
# Decision gate-hands-its-filter-to-gradle-tests
#
# The legs run one after another and none of them stops the run, so one run names
# every red leg. A leg that found nothing to run is red: a leg grading nothing gates
# nothing.
#
# CmdletBinding refuses a parameter the script does not take, where a bare param block hands it to $args and runs
# the whole gate, so FleetView runs the script for a listing switch only where the text holds it.
[CmdletBinding()]
param(
    [ValidateSet('ChangedFixtures', 'ChangedWholeProject', 'Everything')]
    [string] $Scope = 'Everything',
    [string] $Legs,
    [string] $Filter,
    [switch] $ListLegs,
    [switch] $SlotCount,
    [switch] $ListSlotted
)

$ErrorActionPreference = 'Stop'

$repo = Split-Path -Parent $PSScriptRoot
$legOrder = @('python tests', 'gradle check')

if ($ListLegs) {
    Write-Output $legOrder
    exit 0
}
if ($SlotCount) {
    Write-Output 4
    exit 0
}
# FleetView's shell gate strips a command's path and its .bat extension, so gradlew covers both wrappers.
if ($ListSlotted) {
    Write-Output 'gradlew'
    exit 0
}

# The working tree first, because that is what a session in the middle of a change
# asks about, untracked files included; a clean tree falls back to what this branch
# carries over the integration branch .fleetview.json names.
function Get-ChangedPaths {
    $held = @(git -C $repo status --porcelain --untracked-files=all |
        ForEach-Object { $_.Substring(3).Trim('"') })
    if ($held.Count -gt 0) { return $held }

    $config = Get-Content (Find-FleetConfig) -Raw | ConvertFrom-Json
    $base = (git -C $repo merge-base HEAD "origin/$($config.integrationBranch)" 2>$null)
    if (-not $base) { return @() }
    @(git -C $repo diff --name-only $base HEAD)
}

# .fleetview.json is gitignored, so a worktree holds none of its own: the main checkout's copy, found through git's
# common directory, names the integration branch for every worktree.
function Find-FleetConfig {
    $own = Join-Path $repo '.fleetview.json'
    if (Test-Path $own) { return $own }
    $common = (git -C $repo rev-parse --path-format=absolute --git-common-dir 2>$null)
    if ($common) {
        $main = Join-Path (Split-Path -Parent $common) '.fleetview.json'
        if (Test-Path $main) { return $main }
    }
    throw "no .fleetview.json in $repo or its main checkout, so the gate cannot name the integration branch"
}

function Get-FedLegs([string[]] $changed) {
    $fed = foreach ($path in $changed) {
        $p = $path -replace '\\', '/'
        # tools/test_gate_waiting.py drives this script, so an edit here feeds the python leg.
        if ($p -match '^tools/(.*\.py|build-slots\.ps1|gate\.ps1)$') { 'python tests' }
        elseif ($p -match '^(src|config|gradle)/' -or $p -match '^(build\.gradle|settings\.gradle|gradle\.properties|gradlew(\.bat)?)$') {
            'gradle check'
            # The wrappers take each run's build slot, and the python tests prove it.
            if ($p -match '^gradlew(\.bat)?$') { 'python tests' }
        }
    }
    @($fed | Select-Object -Unique)
}

function Split-LegNames([string] $legs) {
    if ([string]::IsNullOrWhiteSpace($legs)) { return @() }
    @($legs -split ',' | ForEach-Object { $_.Trim() } | Where-Object { $_ })
}

function Get-WantedLegs {
    $named = Split-LegNames $Legs
    if ($Scope -eq 'Everything') {
        $wanted = if ($named.Count -gt 0) { $named } else { $legOrder }
    }
    else {
        $wanted = if ($named.Count -gt 0) { $named } else { Get-FedLegs (Get-ChangedPaths) }
    }
    @($legOrder | Where-Object { $wanted -contains $_ })
}

# Zero discovered tests is a failure, not a pass: a suite that ran nothing graded nothing.
function Invoke-PythonTests {
    $discover = @('-m', 'unittest', 'discover', '-s', 'tools', '-p', 'test_*.py')
    if ($Filter) { $discover += @('-k', $Filter) }
    $said = @(& python @discover 2>&1 | ForEach-Object { [string]$_ })
    $green = $LASTEXITCODE -eq 0 -and -not ($said -match '^Ran 0 tests')
    [pscustomobject]@{ Green = $green; Output = $said }
}

# The leg's state goes to the gate's output and to the run's report as it changes, so a reader timing the run can
# tell the wait for a slot from the run itself. A report the reporter refuses costs the leg nothing.
# Decision gate-prints-waiting-then-running-for-its-gradle-leg
function Send-GradleLegState([string] $verdict) {
    $leg = [pscustomobject]@{ Name = 'gradle check'; Verdict = $verdict; Seconds = 0; Rung = 'whole' }
    Write-Host ('gate: {0} {1} {2:n1}s {3}' -f $leg.Name, $leg.Verdict, $leg.Seconds, $leg.Rung)
    if (-not $reports) { return }
    try {
        Send-GateRun -RunId $runId -Script 'tools/gate.ps1' -Cwd $repo -Status 'running' -Legs @($leg) `
            -Commit $commit -RunScope $Scope -RunLegs $Legs | Out-Null
    }
    catch {
        Write-Host ('gate: the reporter refused the gradle check leg reading {0}: {1}' -f $verdict, $_)
    }
}

# The gate holds the leg's build slot itself, under its own process id, and reads the reserve's lines as they arrive:
# inside gradlew the wait happens where the gate cannot see it. The reserve is its own short process, so Gradle still
# starts with none of the gate's handles.
# Decision gate-prints-waiting-then-running-for-its-gradle-leg
function Wait-BuildSlot {
    $start = [Diagnostics.ProcessStartInfo]::new('pwsh')
    $arguments = @('-NoProfile', '-File', (Join-Path $PSScriptRoot 'build-slots.ps1'), 'reserve',
        '-HolderPid', [string]$PID, '-Runs', 'tools/gate.ps1 gradle check')
    foreach ($argument in $arguments) { $start.ArgumentList.Add($argument) }
    $start.WorkingDirectory = $repo
    $start.UseShellExecute = $false
    $start.RedirectStandardOutput = $true
    $start.RedirectStandardError = $true
    $reserve = [Diagnostics.Process]::Start($start)
    $refusal = $reserve.StandardError.ReadToEndAsync()
    $said = [Collections.Generic.List[string]]::new()
    $waiting = $false
    while ($null -ne ($line = $reserve.StandardOutput.ReadLine())) {
        $said.Add($line)
        if ($line -like 'waiting for a build slot*' -and -not $waiting) {
            Send-GradleLegState 'WAITING'
            $waiting = $true
        }
        elseif ($line -like 'holding build slot*') { Send-GradleLegState 'RUNNING' }
    }
    $reserve.WaitForExit()
    if ($reserve.ExitCode -ne 0) {
        throw ('the build slot reserve failed: {0} {1}' -f ($said -join '; '), $refusal.Result)
    }
}

function Exit-BuildSlot {
    try { & pwsh -NoProfile -File (Join-Path $PSScriptRoot 'build-slots.ps1') release -HolderPid $PID | Out-Null }
    catch { Write-Host ('gate: the build slot release failed, and the slot frees when the gate ends: {0}' -f $_) }
}

function Invoke-GradleCheck {
    $gradlew = Join-Path $repo $(if ($IsWindows) { 'gradlew.bat' } else { 'gradlew' })
    # The run builds in the worktree's daemon, which dies idle (decisions daemon-back-on, idle-daemon-dies-in-minutes).
    # sca carries the analysis check no longer runs, so the digest still counts it (decision analysis-runs-at-the-gate-only).
    # Gradle starts with none of the gate's handles and writes to files of this run's own: a daemon the build starts
    # inherits every handle its launcher holds and outlives it, and holding the caller's pipe it kept the gate's output
    # open until it died idle, so a caller reading the gate to its end waited minutes past the verdict. A process
    # started through the shell inherits no handle, so the hidden cmd redirects Gradle to the spool files itself
    # (operator ruling: a gate run never jams the flow of work).
    $spool = Join-Path ([IO.Path]::GetTempPath()) ('goo-gate-' + [guid]::NewGuid().ToString('n'))
    $outFile = "$spool.out"
    $errFile = "$spool.err"
    try {
        Wait-BuildSlot
        # The wrappers reserve under the holder BUILD_SLOT_HOLDER names, so the run takes the slot the gate holds.
        $env:BUILD_SLOT_HOLDER = [string]$PID
        # A filtered run runs the matching unit tests alone; Gradle fails a pattern that matches none.
        $tasks = if ($Filter) { 'test --tests "{0}"' -f $Filter } else { 'check sca' }
        $command = '/d /c ""{0}" {1} --console=plain > "{2}" 2> "{3}""' -f $gradlew, $tasks, $outFile, $errFile
        $gradle = Start-Process -FilePath 'cmd.exe' -ArgumentList $command -WorkingDirectory $repo `
            -WindowStyle Hidden -PassThru
        $null = $gradle.Handle
        $gradle.WaitForExit()
        $said = @(Get-Content $outFile, $errFile -ErrorAction SilentlyContinue | ForEach-Object { [string]$_ })
        [pscustomobject]@{ Green = $gradle.ExitCode -eq 0; Output = $said }
    }
    finally {
        Remove-Item Env:BUILD_SLOT_HOLDER -ErrorAction SilentlyContinue
        Exit-BuildSlot
        # A daemon still holding a spool file keeps it until it dies; the temp folder takes it then.
        Remove-Item $outFile, $errFile -ErrorAction SilentlyContinue
    }
}

function Invoke-Leg([string] $name) {
    Push-Location $repo
    $watch = [Diagnostics.Stopwatch]::StartNew()
    try {
        $ran = switch ($name) {
            'python tests' { Invoke-PythonTests }
            'gradle check' { Invoke-GradleCheck }
        }
    }
    catch {
        $ran = [pscustomobject]@{ Green = $false; Output = @([string]$_) }
    }
    finally {
        $watch.Stop()
        Pop-Location
    }
    [pscustomobject]@{
        Name    = $name
        Verdict = if ($ran.Green) { 'PASS' } else { 'FAIL' }
        Seconds = [math]::Round($watch.Elapsed.TotalSeconds, 2)
        Rung    = 'whole'
        Output  = $ran.Output
    }
}

# The tail rather than the head: a runner writes its refusal or its summary last.
function Write-Replay([object] $result) {
    $tail = @($result.Output | Select-Object -Last 60)
    Write-Host ('gate: {0} said {1} lines, the last {2} of them below' -f $result.Name, $result.Output.Count, $tail.Count)
    foreach ($line in $tail) {
        $text = "  $line"
        Write-Host $(if ($text.Length -le 500) { $text } else { $text.Substring(0, 497) + '...' })
    }
}

# The run says itself to the daemon where the fleet's reporter is on the box, so the
# gate tab draws this run beside the ones a merge fired. A box holding no fleet, or a
# session FleetView did not spawn, reports nothing and the verdict is still the run's own.
$fleetRoot = if ($env:FLEET) { $env:FLEET } else { Join-Path $HOME '.fleet' }
$reporter = Join-Path $fleetRoot 'src\gatereport.ps1'
$reports = Test-Path $reporter
if ($reports) { . $reporter }
$runId = [guid]::NewGuid().ToString('n')
$commit = (& git -C $repo rev-parse --short HEAD 2>$null)
if (-not $commit) { $commit = 'unknown' }

# A run that reported itself running always reports its end: every path below sets the verdict and leaves through the
# finally, and a throw anywhere reads red with its cause, so no failure can leave the gate holding a run that never
# ends (operator ruling: a failed gate run never jams the flow of work).
$status = 'red'
$exitCode = 1
$ranLegs = $null
try {
    if ($reports) {
        Send-GateRun -RunId $runId -Script 'tools/gate.ps1' -Cwd $repo -Status 'running' -Commit $commit | Out-Null
    }
    # A named leg the gate does not hold grades nothing, so the run is red rather than empty.
    $unknownLegs = @(Split-LegNames $Legs | Where-Object { $legOrder -notcontains $_ })
    if ($unknownLegs.Count -gt 0) {
        Write-Host ('gate: FAILED, no leg is named {0}; the legs are {1}' -f ($unknownLegs -join ', '),
            ($legOrder -join ', '))
    }
    elseif ($Filter -and (Split-LegNames $Legs).Count -eq 0) {
        Write-Host 'gate: FAILED, -Filter needs -Legs naming the leg it narrows'
    }
    else {
        $wantedLegs = Get-WantedLegs
        if ($wantedLegs.Count -eq 0) {
            Write-Host 'gate: no leg ran, because nothing this change touched feeds one'
            $status = 'green'
            $exitCode = 0
        }
        else {
            $results = @(foreach ($name in $wantedLegs) { Invoke-Leg $name })
            $ranLegs = $results
            foreach ($result in $results) {
                Write-Host ('gate: {0} {1} {2:n1}s {3}' -f $result.Name, $result.Verdict, $result.Seconds, $result.Rung)
            }
            $failed = @($results | Where-Object { $_.Verdict -ne 'PASS' })
            foreach ($result in $failed | Where-Object { $_.Output.Count -gt 0 }) { Write-Replay $result }
            if ($failed.Count -eq 0) {
                Write-Host 'gate: all green'
                $status = 'green'
                $exitCode = 0
            }
            else {
                Write-Host ('gate: FAILED {0}' -f (($failed | ForEach-Object { $_.Name }) -join ', '))
            }
        }
    }
}
catch {
    Write-Host ('gate: FAILED, the gate threw before its verdict: {0}' -f $_)
    $status = 'red'
    $exitCode = 1
}
finally {
    if ($reports) {
        try {
            $ended = @{ RunId = $runId; Script = 'tools/gate.ps1'; Cwd = $repo; Status = $status; Commit = $commit }
            if ($ranLegs) { $ended.Legs = $ranLegs }
            Send-GateRun @ended | Out-Null
        }
        catch {
            Write-Host ('gate: the run ended {0} but the reporter refused its end: {1}' -f $status, $_)
        }
    }
}
exit $exitCode
