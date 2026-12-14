$ErrorActionPreference='Stop'
$root=Split-Path -Parent $PSScriptRoot
& "D:\tools\apache-maven-3.9.16\bin\mvn.cmd" -B -ntp -f "$root\backend\pom.xml" test
& "$root\ai-engine\.venv\Scripts\python.exe" -m pytest -q "$root\ai-engine\tests"
Push-Location "$root\frontend"; npm.cmd run build; Pop-Location