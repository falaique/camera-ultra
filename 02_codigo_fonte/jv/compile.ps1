# Compila os helpers Java (br.clone.*) e gera smali para colar nas arvores apktool.
# Uso: .\compile.ps1 cam|ast   -> gera out\<alvo>\smali\br\clone\*.smali
param([Parameter(Mandatory)][ValidateSet("cam","ast")][string]$Alvo)
$ErrorActionPreference = "Stop"
$root = $PSScriptRoot
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
$env:PATH = "$env:JAVA_HOME\bin;$env:PATH"
$sdk = "$env:LOCALAPPDATA\Android\Sdk"
$jar = "$sdk\platforms\android-37.0\android.jar"
$d8 = "$sdk\build-tools\36.0.0\d8.bat"
$apktool = "$env:LOCALAPPDATA\apktool\apktool.jar"
$w = "$root\$Alvo"
$o = "$root\out\$Alvo"
Remove-Item -Recurse -Force $o -ErrorAction SilentlyContinue
New-Item -ItemType Directory -Force "$o\stubcls", "$o\cls", "$o\dex" | Out-Null
$stubs = @(Get-ChildItem "$w\stubs" -Recurse -Filter *.java | % { $_.FullName })
& javac --release 17 -nowarn -cp $jar -d "$o\stubcls" @stubs
if ($LASTEXITCODE) { throw "javac stubs falhou" }
$src = @(Get-ChildItem "$w\src" -Recurse -Filter *.java | % { $_.FullName })
& javac --release 17 -nowarn -cp "$jar;$o\stubcls" -d "$o\cls" @src
if ($LASTEXITCODE) { throw "javac falhou" }
# empacota as classes num jar: com muitas classes internas a lista de arquivos estourava a linha de comando do d8
& jar cf "$o\cls.jar" -C "$o\cls" .
if ($LASTEXITCODE) { throw "jar falhou" }
& $d8 --release --min-api 34 --lib $jar --classpath "$o\stubcls" --output "$o\dex" "$o\cls.jar"
if ($LASTEXITCODE) { throw "d8 falhou" }
# apktool precisa de um apk: embrulha o classes.dex num zip
Compress-Archive -Path "$o\dex\classes.dex" -DestinationPath "$o\x.zip" -Force
Move-Item "$o\x.zip" "$o\x.apk"
& java -jar $apktool d -f -r --no-assets -o "$o\dec" "$o\x.apk" | Out-Null
Get-ChildItem "$o\dec\smali" -Recurse -Filter *.smali | % { $_.FullName.Replace("$o\dec\smali\", "") }
