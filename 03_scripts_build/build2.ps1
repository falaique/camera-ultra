$w = "$env:USERPROFILE\AppData\Local\Temp\claude\s\269357473632\scratchpad"
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"; $env:PATH = "$env:JAVA_HOME\bin;$env:PATH"
$aj = "$env:LOCALAPPDATA\apktool\apktool.jar"; $bt = "$env:LOCALAPPDATA\Android\Sdk\build-tools\36.0.0"
$kd = "E:\Google Drive\Arquivos\Pessoal\Meu Drive\apks\PASTA_DA_CHAVE"
$pw = [regex]::Match((Get-Content "$kd\ARQUIVO_DA_SENHA" -Raw), 'key\):\s*(\S+)').Groups[1].Value
New-Item -ItemType Directory -Force "$w\out" | Out-Null
foreach ($nm in 'cam', 'ast') {
  Remove-Item "$w\out\$nm.*" -ErrorAction SilentlyContinue
  java -jar $aj b -f "$w\${nm}_src" -o "$w\out\${nm}_u.apk" 2>&1 | Select-String "Built|rror|Exception" | Select -First 5
  if (-not (Test-Path "$w\out\${nm}_u.apk")) { "FALHOU build $nm"; continue }
  & "$bt\zipalign.exe" -P 16 -f 4 "$w\out\${nm}_u.apk" "$w\out\${nm}_a.apk"
  & "$bt\apksigner.bat" sign --ks "$kd\clone.jks" --ks-pass "pass:$pw" --key-pass "pass:$pw" --out "$w\out\${nm}_signed.apk" "$w\out\${nm}_a.apk" 2>&1 | Select-String "rror|Exception" | Select -First 3
  "$nm : " + (Test-Path "$w\out\${nm}_signed.apk") + " " + $(if (Test-Path "$w\out\${nm}_signed.apk") { (Get-Item "$w\out\${nm}_signed.apk").Length })
}

