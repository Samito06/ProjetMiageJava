# Compile les sources puis lance le point d'entree Java.
$ErrorActionPreference = 'Stop'
Push-Location $PSScriptRoot

try {
    $sourcesJava = @(Get-ChildItem -LiteralPath 'src' -Recurse -Filter '*.java' |
        ForEach-Object { Resolve-Path -Relative -LiteralPath $_.FullName })

    if ($sourcesJava.Count -eq 0) {
        throw 'Aucun fichier Java trouve dans src.'
    }

    New-Item -ItemType Directory -Force -Path 'out' | Out-Null
    & javac -encoding UTF-8 -d out $sourcesJava
    if ($LASTEXITCODE -ne 0) {
        throw 'La compilation a echoue. Corrigez les erreurs indiquees avant de relancer.'
    }

    & java -cp out Main
    if ($LASTEXITCODE -ne 0) {
        throw "L'application Java s'est terminee avec une erreur."
    }
}
finally {
    Pop-Location
}
