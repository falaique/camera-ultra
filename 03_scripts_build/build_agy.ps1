# Igual a jv\compile.ps1 cam + build_ultra.ps1, mas com o apktool.jar do LocalCache do Claude
# (o Antigravity nao enxerga %LOCALAPPDATA%\apktool, que e virtualizado para o app do Claude).
# Compila Fx/Voice/... -> smali, copia para ultra_src, troca o pacote, builda, alinha e assina com clone.jks. Nao instala.
param([string]$Saida = "")
$ErrorActionPreference = "Stop"
$w = "$env:USERPROFILE\AppData\Local\Temp\claude\s\269357473632\scratchpad"
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"; $env:PATH = "$env:JAVA_HOME\bin;$env:PATH"
$aj = "$env:LOCALAPPDATA\Packages\Claude_pzs8sxrjxfjjc\LocalCache\Local\apktool\apktool.jar"
$sdk = "$env:LOCALAPPDATA\Android\Sdk"; $bt = "$sdk\build-tools\36.0.0"; $jar = "$sdk\platforms\android-37.0\android.jar"
$kd = "E:\Google Drive\Arquivos\Pessoal\Meu Drive\apks\PASTA_DA_CHAVE"
# --- Java -> smali ---
$src = "$w\jv\cam"; $o = "$w\jv\out\cam"
Remove-Item -Recurse -Force $o -ErrorAction SilentlyContinue
New-Item -ItemType Directory -Force "$o\stubcls", "$o\cls", "$o\dex" | Out-Null
& javac --release 17 -nowarn -cp $jar -d "$o\stubcls" @(Get-ChildItem "$src\stubs" -Recurse -Filter *.java | % { $_.FullName })
if ($LASTEXITCODE) { throw "javac stubs falhou" }
& javac --release 17 -nowarn -cp "$jar;$o\stubcls" -d "$o\cls" @(Get-ChildItem "$src\src" -Recurse -Filter *.java | % { $_.FullName })
if ($LASTEXITCODE) { throw "javac falhou" }
& jar cf "$o\cls.jar" -C "$o\cls" .
if ($LASTEXITCODE) { throw "jar falhou" }
& "$bt\d8.bat" --release --min-api 34 --lib $jar --classpath "$o\stubcls" --output "$o\dex" "$o\cls.jar"
if ($LASTEXITCODE) { throw "d8 falhou" }
Compress-Archive -Path "$o\dex\classes.dex" -DestinationPath "$o\x.zip" -Force; Move-Item "$o\x.zip" "$o\x.apk"
& java -jar $aj d -f -r --no-assets -o "$o\dec" "$o\x.apk" | Out-Null
"java ok: " + (Get-ChildItem "$o\dec\smali\br\clone" -Filter *.smali).Count + " smali"
# --- copiar para a arvore e trocar pacote ---
Copy-Item "$o\dec\smali\br\clone\*.smali" "$w\ultra_src\smali_classes6\br\clone\" -Force
$enc = New-Object Text.UTF8Encoding($false)
foreach ($f in Get-ChildItem "$w\ultra_src\smali_classes6\br\clone" -Filter *.smali) {
  $t = [IO.File]::ReadAllText($f.FullName)
  if ($t.Contains("br.clone.camer2")) { [IO.File]::WriteAllText($f.FullName, $t.Replace("br.clone.camer2", "br.camera.ultra"), $enc) }
}
# --- build + assinatura (senha lida do ARQUIVO_DA_SENHA, nunca impressa) ---
$pw = [regex]::Match((Get-Content "$kd\ARQUIVO_DA_SENHA" -Raw), 'key\):\s*(\S+)').Groups[1].Value
$ErrorActionPreference = "Continue"
Remove-Item "$w\out\ultra_*" -ErrorAction SilentlyContinue
java -jar $aj b -f "$w\ultra_src" -o "$w\out\ultra_u.apk" 2>&1 | Select-String "Built|rror|Exception" | Select -First 12
if (-not (Test-Path "$w\out\ultra_u.apk")) { throw "FALHOU build" }
& "$bt\zipalign.exe" -P 16 -f 4 "$w\out\ultra_u.apk" "$w\out\ultra_a.apk"
& "$bt\apksigner.bat" sign --ks "$kd\clone.jks" --ks-pass "pass:$pw" --key-pass "pass:$pw" --out "$w\out\ultra_signed.apk" "$w\out\ultra_a.apk" 2>&1 | Select-String "rror|Exception" | Select -First 3
if (-not (Test-Path "$w\out\ultra_signed.apk")) { throw "FALHOU assinatura" }
if ($Saida) { Copy-Item "$w\out\ultra_signed.apk" $Saida -Force; "salvo: $Saida" }
"ultra_signed.apk: " + (Get-Item "$w\out\ultra_signed.apk").Length
