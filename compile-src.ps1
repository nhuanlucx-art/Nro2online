param(
    [Parameter(Mandatory = $true)]
    [string]$JavacPath
)

$ErrorActionPreference = 'Stop'

if (-not (Test-Path -LiteralPath $JavacPath -PathType Leaf)) {
    Write-Error "Khong tim thay javac: $JavacPath"
    exit 1
}

$root = $PSScriptRoot
$sourceRoot = Join-Path $root 'src'
$sourceFiles = @(Get-ChildItem -LiteralPath $sourceRoot -Filter '*.java' -Recurse -File)
$lombokJar = Join-Path $root 'lib\lombok-1.18.48.jar'
$runClasses = Join-Path $root 'build\run-classes'

if ($sourceFiles.Count -eq 0) {
    Write-Error "Khong tim thay ma nguon Java trong thu muc src."
    exit 1
}

if (-not (Test-Path -LiteralPath $lombokJar -PathType Leaf)) {
    Write-Error "Khong tim thay Lombok 1.18.48: $lombokJar"
    exit 1
}

New-Item -ItemType Directory -Force -Path $runClasses | Out-Null
$argumentFile = Join-Path $env:TEMP ('teamobi2026-javac-' + [guid]::NewGuid().ToString('N') + '.args')
# javac does not expand lib\* inside an @argument file.
$classpath = (Get-ChildItem -LiteralPath (Join-Path $root 'lib') -File -Filter '*.jar').FullName -join [IO.Path]::PathSeparator
$compilerArguments = @(
    '-encoding', 'UTF-8',
    '-cp', $classpath,
    '-processorpath', $lombokJar,
    '-d', $runClasses
)

$argumentLines = @($compilerArguments | ForEach-Object {
    '"' + $_.Replace('\', '\\') + '"'
})
$argumentLines += @($sourceFiles | ForEach-Object {
    '"' + $_.FullName.Replace('\', '\\') + '"'
})

try {
    [System.IO.File]::WriteAllLines(
        $argumentFile,
        [string[]]$argumentLines,
        (New-Object System.Text.UTF8Encoding($false))
    )

    & $JavacPath ('@' + $argumentFile)
    if ($LASTEXITCODE -ne 0) {
        exit $LASTEXITCODE
    }
}
finally {
    Remove-Item -LiteralPath $argumentFile -Force -ErrorAction SilentlyContinue
}

$classCount = (Get-ChildItem -LiteralPath $runClasses -Filter '*.class' -Recurse -File | Measure-Object).Count
Write-Output "Bien dich thanh cong $($sourceFiles.Count) file Java ($classCount class)."
