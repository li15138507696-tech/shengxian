[CmdletBinding()]
param(
    [string]$JdkPath='C:\Users\ADMIN\.jdks\jdk21-restored\jdk-21.0.13+9'
)
$ErrorActionPreference='Stop'
$root=Split-Path -Parent $PSScriptRoot
$fixture=Join-Path $root 'build/test-server-0.3.95'
$run=Join-Path $root ('build/acceptance-0.3.110-'+[Guid]::NewGuid().ToString('N'))
$utf8=[Text.UTF8Encoding]::new($false)
[void][IO.Directory]::CreateDirectory((Join-Path $run 'mods'))
[void](New-Item -ItemType Junction -Path (Join-Path $run 'libraries') -Target (Join-Path $fixture 'libraries'))
Get-ChildItem -LiteralPath (Join-Path $fixture 'mods') -File | Where-Object Name -NotLike 'shengxian-*' | ForEach-Object {
    Copy-Item -LiteralPath $_.FullName -Destination (Join-Path $run 'mods')
}
Copy-Item -LiteralPath (Join-Path $root 'build/libs/shengxian-0.3.110.jar') -Destination (Join-Path $run 'mods')
Copy-Item -LiteralPath (Join-Path $fixture 'eula.txt') -Destination $run
[IO.File]::WriteAllText((Join-Path $run 'server.properties'), @'
server-ip=127.0.0.1
server-port=33611
enable-rcon=false
online-mode=false
level-name=acceptance-world
level-type=minecraft:flat
generator-settings={"biome":"minecraft:plains","layers":[{"block":"minecraft:bedrock","height":1},{"block":"minecraft:dirt","height":2},{"block":"minecraft:grass_block","height":1}]}
view-distance=2
simulation-distance=2
spawn-protection=0
max-players=2
sync-chunk-writes=true
'@, $utf8)
$results=[Collections.Generic.List[string]]::new()
function Read-LiveLog([string]$path){
    if(-not [IO.File]::Exists($path)){return ''}
    $stream=[IO.File]::Open($path,[IO.FileMode]::Open,[IO.FileAccess]::Read,[IO.FileShare]::ReadWrite)
    $reader=[IO.StreamReader]::new($stream,$utf8)
    try { return $reader.ReadToEnd() } finally { $reader.Dispose() }
}
Write-Host "ACCEPTANCE_ROOT=$run"
foreach($round in 1..2){
    $liveLog=Join-Path $run 'logs/latest.log'
    if([IO.File]::Exists($liveLog)){
        Copy-Item -LiteralPath $liveLog -Destination (Join-Path $run ('before-round-'+$round+'.log'))
        [IO.File]::WriteAllText($liveLog,'',$utf8)
    }
    $start=[Diagnostics.ProcessStartInfo]::new()
    $start.FileName=Join-Path $JdkPath 'bin/java.exe'
    $start.Arguments='-Xms512M -Xmx3G -Dfile.encoding=UTF-8 @libraries/net/neoforged/neoforge/21.1.263/win_args.txt nogui'
    $start.WorkingDirectory=$run
    $start.UseShellExecute=$false
    $start.CreateNoWindow=$true
    $start.RedirectStandardInput=$true
    $start.RedirectStandardOutput=$true
    $start.RedirectStandardError=$true
    $process=[Diagnostics.Process]::new()
    $process.StartInfo=$start
    $out=$null; $err=$null
    try {
        [void]$process.Start()
        $out=[IO.File]::Open((Join-Path $run "round-$round.stdout.log"),[IO.FileMode]::Create,[IO.FileAccess]::Write,[IO.FileShare]::ReadWrite)
        $err=[IO.File]::Open((Join-Path $run "round-$round.stderr.log"),[IO.FileMode]::Create,[IO.FileAccess]::Write,[IO.FileShare]::ReadWrite)
        $outTask=$process.StandardOutput.BaseStream.CopyToAsync($out)
        $errTask=$process.StandardError.BaseStream.CopyToAsync($err)
        $deadline=[DateTime]::UtcNow.AddMinutes(4)
        $nextUpdate=[DateTime]::UtcNow.AddSeconds(20)
        $ready=$false
        while([DateTime]::UtcNow -lt $deadline -and -not $process.HasExited){
            $log=Read-LiveLog $liveLog
            if($log -match 'Done \('){$ready=$true;break}
            if([DateTime]::UtcNow -gt $nextUpdate){Write-Host "ROUND=$round waiting for startup"; $nextUpdate=[DateTime]::UtcNow.AddSeconds(20)}
            Start-Sleep -Milliseconds 500
        }
        if(-not $ready){throw "Round $round did not reach Done; inspect $run"}
        Write-Host "ROUND=$round SERVER_READY=YES"
        $results.Add("ROUND=$round SERVER_READY=YES")
        $marker="ACCEPTANCE_ROUND_${round}_COMMANDS_DONE"
        foreach($command in @('list','shengxiangu list','save-all flush',('say '+$marker))){
            $process.StandardInput.WriteLine($command)
        }
        $process.StandardInput.Flush()
        $commandDeadline=[DateTime]::UtcNow.AddSeconds(30)
        do {
            Start-Sleep -Milliseconds 200
            $log=Read-LiveLog $liveLog
        } while(-not $log.Contains($marker) -and [DateTime]::UtcNow -lt $commandDeadline -and -not $process.HasExited)
        if(-not $log.Contains($marker)){throw 'Console commands did not finish'}
        foreach($id in @('ding_xian_you','ren_ru_gu_immortal','jiang_shan_ru_gu')){
            if(-not $log.Contains($id)){throw "Missing catalog entry: $id"}
        }
        $results.Add("ROUND=$round CATALOG_AND_SAVE=YES")
        $process.StandardInput.WriteLine('stop'); $process.StandardInput.Flush()
        if(-not $process.WaitForExit(45000)){throw 'Graceful shutdown timed out'}
        $outTask.GetAwaiter().GetResult(); $errTask.GetAwaiter().GetResult()
        if($process.ExitCode -ne 0){throw "Server exit code $($process.ExitCode)"}
        $results.Add("ROUND=$round CLEAN_STOP=YES EXIT=0")
        Write-Host "ROUND=$round CLEAN_STOP=YES EXIT=0"
    } finally {
        if(-not $process.HasExited){$process.Kill(); $process.WaitForExit()}
        if($out){$out.Dispose()}; if($err){$err.Dispose()}
        $process.Dispose()
        [IO.File]::WriteAllLines((Join-Path $run 'results.txt'),$results,$utf8)
    }
}
Write-Host 'SERVER_SMOKE=PASS; no player, GUI, or gameplay acceptance is implied'
