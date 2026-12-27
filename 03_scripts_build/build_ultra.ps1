# Camera Ultra (br.camera.ultra) + Camera Ultra Assistant (br.camera.ultraassistant).
# Copia o smali dos helpers Java (jv\out\cam) para ultra_src, troca br.clone.camer2 -> br.camera.ultra
# (mesmo tamanho, 15 letras: a .so tambem guarda o nome) e compila/assina as duas arvores. Nao instala.
param([string[]]$So = @('ultra', 'uast'))  # -So uast compila so o Assistant; -So ultra, so a camera
$w = "$env:USERPROFILE\AppData\Local\Temp\claude\s\269357473632\scratchpad"
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"; $env:PATH = "$env:JAVA_HOME\bin;$env:PATH"
$aj = "$env:LOCALAPPDATA\apktool\apktool.jar"; $bt = "$env:LOCALAPPDATA\Android\Sdk\build-tools\36.0.0"
$kd = "E:\Google Drive\Arquivos\Pessoal\Meu Drive\apks\PASTA_DA_CHAVE"
$pw = [regex]::Match((Get-Content "$kd\ARQUIVO_DA_SENHA" -Raw), 'key\):\s*(\S+)').Groups[1].Value
$js = "$w\jv\out\cam\dec\smali\br\clone"
if (Test-Path $js) { Copy-Item "$js\*.smali" "$w\ultra_src\smali_classes6\br\clone\" -Force }
$enc = New-Object Text.UTF8Encoding($false)
foreach ($f in Get-ChildItem "$w\ultra_src\smali_classes6\br\clone" -Filter *.smali) {
  $t = [IO.File]::ReadAllText($f.FullName)
  if ($t.Contains("br.clone.camer2")) { [IO.File]::WriteAllText($f.FullName, $t.Replace("br.clone.camer2", "br.camera.ultra"), $enc); "pacote trocado: " + $f.Name }
}
New-Item -ItemType Directory -Force "$w\out" | Out-Null
foreach ($nm in $So) {
  Remove-Item "$w\out\${nm}_*" -ErrorAction SilentlyContinue
  java -jar $aj b -f "$w\${nm}_src" -o "$w\out\${nm}_u.apk" 2>&1 | Select-String "Built|rror|Exception|W: " | Select -First 12
  if (-not (Test-Path "$w\out\${nm}_u.apk")) { "FALHOU build $nm"; continue }
  & "$bt\zipalign.exe" -P 16 -f 4 "$w\out\${nm}_u.apk" "$w\out\${nm}_a.apk"
  & "$bt\apksigner.bat" sign --ks "$kd\clone.jks" --ks-pass "pass:$pw" --key-pass "pass:$pw" --out "$w\out\${nm}_signed.apk" "$w\out\${nm}_a.apk" 2>&1 | Select-String "rror|Exception" | Select -First 3
  "$nm : " + (Test-Path "$w\out\${nm}_signed.apk") + " " + $(if (Test-Path "$w\out\${nm}_signed.apk") { (Get-Item "$w\out\${nm}_signed.apk").Length })
}
