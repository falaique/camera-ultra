param(
  [switch]$NoPush,
  [switch]$UploadRelease,
  [string]$RepoOwner = "",
  [string]$RepoName = "camera-ultra"
)

$ErrorActionPreference = "Stop"
$env:PATH = "C:\Program Files\Git\cmd;C:\Program Files\GitHub CLI;" + $env:PATH
$env:GIT_TERMINAL_PROMPT = "0"

function Resolve-Exe($name, $fallbacks) {
  $cmd = Get-Command $name -ErrorAction SilentlyContinue
  if ($cmd) { return $cmd.Source }
  foreach ($f in $fallbacks) {
    if (Test-Path $f) { return $f }
  }
  throw "$name nao encontrado. Instale antes de continuar."
}

$git = Resolve-Exe "git" @(
  "C:\Program Files\Git\cmd\git.exe",
  "C:\Program Files (x86)\Git\cmd\git.exe",
  "$env:LOCALAPPDATA\Programs\Git\cmd\git.exe"
)
$gh = Resolve-Exe "gh" @(
  "C:\Program Files\GitHub CLI\gh.exe",
  "$env:LOCALAPPDATA\Programs\GitHub CLI\gh.exe"
)

$srcRoot = "E:\Google Drive\Arquivos\Pessoal\Meu Drive\apks\CAMERA_ULTRA_PROJETO"
$dstRoot = "$env:USERPROFILE\.gemini\antigravity\scratch\camera-ultra-site"

if (-not (Test-Path $srcRoot)) { throw "Pasta fonte nao encontrada: $srcRoot" }
New-Item -ItemType Directory -Force -Path $dstRoot | Out-Null

# Limpa staging preservando .git
Get-ChildItem -Path $dstRoot -Force | Where-Object { $_.Name -ne ".git" } | Remove-Item -Recurse -Force

function Copy-Rel($relPath) {
  $src = Join-Path $srcRoot $relPath
  $dst = Join-Path $dstRoot $relPath
  if (-not (Test-Path $src)) { return }
  New-Item -ItemType Directory -Force -Path (Split-Path $dst -Parent) | Out-Null
  Copy-Item -Force $src $dst
}

# 1. Raiz
Copy-Rel "README.md"
Copy-Rel "CHANGELOG_AUDITAVEL.md"
Copy-Rel "AGENTS.md"
Copy-Rel "CLAUDE.md"
if (Test-Path (Join-Path $srcRoot "index.html")) {
  Copy-Rel "index.html"
}

# 2. 01_documentacao (.md), menos os diarios internos: tem rotina, computadores e contas, e nao servem ao publico.
$naoPublicar = @("CONTINUAR_HISTORICO.md", "HANDOFF_8K.md")
Get-ChildItem -Path (Join-Path $srcRoot "01_documentacao") -Recurse -File -Filter "*.md" | Where-Object { $_.Name -notin $naoPublicar } | ForEach-Object {
  $rel = $_.FullName.Substring($srcRoot.Length + 1)
  Copy-Rel $rel
}

# 3. 02_codigo_fonte/jv (.java e compile.ps1)
Get-ChildItem -Path (Join-Path $srcRoot "02_codigo_fonte\jv") -Recurse -File | Where-Object {
  $_.Extension -in @(".java", ".ps1")
} | ForEach-Object {
  $rel = $_.FullName.Substring($srcRoot.Length + 1)
  Copy-Rel $rel
}

# 4. 02_codigo_fonte/icone (.svg e .xml)
Get-ChildItem -Path (Join-Path $srcRoot "02_codigo_fonte\icone") -Recurse -File | Where-Object {
  $_.Extension -in @(".svg", ".xml")
} | ForEach-Object {
  $rel = $_.FullName.Substring($srcRoot.Length + 1)
  Copy-Rel $rel
}

# 5. 03_scripts_build (com redacao automatica de senhas)
$utf8NoBom = New-Object System.Text.UTF8Encoding($false)
Get-ChildItem -Path (Join-Path $srcRoot "03_scripts_build") -File -Filter "*.ps1" | ForEach-Object {
  $rel = $_.FullName.Substring($srcRoot.Length + 1)
  $dst = Join-Path $dstRoot $rel
  New-Item -ItemType Directory -Force -Path (Split-Path $dst -Parent) | Out-Null
  $txt = [System.IO.File]::ReadAllText($_.FullName, [System.Text.Encoding]::UTF8)
  $txt = [regex]::Replace($txt, '(ks-pass\s+pass:)([^\s"'']+)', '${1}<SENHA_REMOVIDA>')
  $txt = [regex]::Replace($txt, '(-storepass\s+)([^\s"'']+)', '${1}<SENHA_REMOVIDA>')
  $txt = [regex]::Replace($txt, '(-keypass\s+)([^\s"'']+)', '${1}<SENHA_REMOVIDA>')
  [System.IO.File]::WriteAllText($dst, $txt, $utf8NoBom)
}

# 6. 05_testes_e_evidencias (somente arquivos tecnicos da raiz, sem subpastas pessoais)
#    Nunca foto, video ou DNG do aparelho (guia, regra 5): so texto e tabelas.
$extMidia = @(".dng", ".jpg", ".jpeg", ".heic", ".png", ".tif", ".tiff", ".mp4", ".mov", ".webp", ".gif", ".zip")
Get-ChildItem -Path (Join-Path $srcRoot "05_testes_e_evidencias") -File | Where-Object { $_.Extension -notin $extMidia } | ForEach-Object {
  $rel = $_.FullName.Substring($srcRoot.Length + 1)
  Copy-Rel $rel
}

# 6b. Dados pessoais: so na copia publicada (a pasta oficial nao muda). Padroes genericos, sem escrever aqui o dado real.
#     Pasta do usuario do Windows -> variavel (os scripts continuam funcionando); serial de aparelho -> <SERIAL>.
$reUsuario = '(?i)C:([\\/]{1,2})Users[\\/]{1,2}(?!<)[^\\/"''`\r\n<>|*?]+'
$reSerial = '\bR(?=(?:[A-Z]*\d){3})[A-Z0-9]{10}\b'
#     Nomes proprios (PC, instituicao etc.) vem de um arquivo PRIVADO, uma linha por termo: "termo => troca".
$arqTermos = Join-Path $srcRoot "04_apks_e_chave\termos_privados.txt"
if (-not (Test-Path $arqTermos)) { throw "Falta a lista privada de termos: $arqTermos (ver 01_documentacao\PUBLICAR_NO_GITHUB.md)" }
$termos = @([System.IO.File]::ReadAllLines($arqTermos, [System.Text.Encoding]::UTF8) | Where-Object { $_ -match '\S' -and $_ -notmatch '^\s*#' } | ForEach-Object {
  $p = $_ -split '\s*=>\s*', 2
  [pscustomobject]@{ De = $p[0].Trim(); Para = $(if ($p.Count -gt 1) { $p[1].Trim() } else { "<REMOVIDO>" }) }
})
$extTexto = @(".ps1", ".md", ".txt", ".java", ".html", ".json", ".xml", ".svg", ".csv", ".log")
Get-ChildItem -Path $dstRoot -Recurse -File | Where-Object {
  $_.FullName -notlike "$dstRoot\.git\*" -and $_.Extension -in $extTexto
} | ForEach-Object {
  $orig = [System.IO.File]::ReadAllText($_.FullName, [System.Text.Encoding]::UTF8)
  $casa = if ($_.Extension -eq ".ps1") { '$$env:USERPROFILE' } else { '%USERPROFILE%' }
  $novo = [regex]::Replace($orig, $reUsuario, $casa)
  $novo = [regex]::Replace($novo, $reSerial, '<SERIAL>')
  foreach ($t in $termos) { $novo = [regex]::Replace($novo, [regex]::Escape($t.De), $t.Para.Replace('$', '$$'), 'IgnoreCase') }
  # Nome de foto ou video do aparelho: fica o dia, sai a hora.
  if ($_.Extension -eq ".md") { $novo = [regex]::Replace($novo, '(?<!\d)(20\d{6})_\d{6}(?!\d)', '${1}_HORA') }
  # .ps1 com acento precisa da marca UTF-8 (BOM), senao o PowerShell 5 le errado e o script publicado nao roda.
  $cod = if ($_.Extension -eq ".ps1") { New-Object System.Text.UTF8Encoding($true) } else { $utf8NoBom }
  if ($novo -cne $orig -or $_.Extension -eq ".ps1") { [System.IO.File]::WriteAllText($_.FullName, $novo, $cod) }
}

# 7. Trava anti-vazamento
$forbiddenFiles = Get-ChildItem -Path $dstRoot -Recurse -File | Where-Object {
  $_.FullName -notlike "$dstRoot\.git\*" -and (
    $_.Extension -in @(".apk", ".jks", ".keystore", ".dng", ".heic", ".mp4", ".mov") -or $_.Name -like "*chave*"
  )
}
if ($forbiddenFiles) {
  throw "TRAVA ANTI-VAZAMENTO: arquivo proibido no staging: $($forbiddenFiles[0].FullName)"
}
Get-ChildItem -Path $dstRoot -Recurse -File | Where-Object {
  $_.FullName -notlike "$dstRoot\.git\*" -and $_.Extension -in $extTexto
} | ForEach-Object {
  $raw = [System.IO.File]::ReadAllText($_.FullName, [System.Text.Encoding]::UTF8)
  if ($raw -match '(ks-pass\s+pass:|-(?:store|key)pass\s+)(?!<SENHA_REMOVIDA>)') {
    throw "TRAVA ANTI-VAZAMENTO: possivel senha encontrada em $($_.FullName)"
  }
  if ($raw -match $reSerial -or $raw -match $reUsuario -or $raw.Contains($env:USERNAME)) {
    throw "TRAVA ANTI-VAZAMENTO: dado pessoal (serial, usuario ou caminho) em $($_.FullName)"
  }
  foreach ($t in $termos) {
    if ($raw.IndexOf($t.De, [StringComparison]::OrdinalIgnoreCase) -ge 0) { throw "TRAVA ANTI-VAZAMENTO: termo privado em $($_.FullName)" }
  }
}

# 8. .nojekyll e .gitignore
[System.IO.File]::WriteAllText((Join-Path $dstRoot ".nojekyll"), "", $utf8NoBom)
$gitignore = @"
*.apk
*.jks
*.keystore
*chave*
04_apks_e_chave/
02_codigo_fonte/smali_patches/
"@
[System.IO.File]::WriteAllText((Join-Path $dstRoot ".gitignore"), $gitignore, $utf8NoBom)

# 9. Detecta owner/repo do remote origin (se existir)
if (-not $RepoOwner -and (Test-Path (Join-Path $dstRoot ".git"))) {
  $remoteUrl = & $git -C $dstRoot remote get-url origin 2>$null
  if ($remoteUrl -match 'github\.com[:/]([^/]+)/([^/.]+)') {
    $RepoOwner = $Matches[1]
    $RepoName = $Matches[2]
  }
}

$repoUrl = if ($RepoOwner) { "https://github.com/$RepoOwner/$RepoName" } else { "" }
$pagesUrl = if ($RepoOwner) { "https://$RepoOwner.github.io/$RepoName/" } else { "" }

# 10. Extrai latestVersion do CHANGELOG_AUDITAVEL.md
$changelogPath = Join-Path $srcRoot "CHANGELOG_AUDITAVEL.md"
$changelogTxt = [System.IO.File]::ReadAllText($changelogPath, [System.Text.Encoding]::UTF8)
$latestVersion = "v0.12-dualrear-a12"
if ($changelogTxt -match '(?m)^##\s+(v[^\s—]+)') {
  $latestVersion = $Matches[1]
}

function Format-Size($bytes) {
  if ($bytes -ge 1MB) { return "{0:N2} MB" -f ($bytes / 1MB) }
  if ($bytes -ge 1KB) { return "{0:N1} KB" -f ($bytes / 1KB) }
  return "$bytes B"
}

function Get-Icon($name) {
  if ($name -like "*.md") { return "📄" }
  if ($name -like "*.java") { return "⚡" }
  if ($name -like "*.ps1") { return "⚙️" }
  if ($name -like "*.svg" -or $name -like "*.png") { return "🖼️" }
  if ($name -like "*.xml") { return "🎨" }
  if ($name -like "*.csv") { return "📈" }
  if ($name -like "*.log") { return "🪵" }
  return "📄"
}

# 11. Downloads (GitHub Releases)
$latestApkFile = Get-ChildItem -Path (Join-Path $srcRoot "04_apks_e_chave") -File -Filter "camera_ultra_atual_instalado.apk" | Sort-Object LastWriteTime -Descending | Select-Object -First 1
$latestApkName = if ($latestApkFile) { $latestApkFile.Name } else { "camera_ultra_atual_instalado.apk" }
$apkDefs = @(
  @{ releaseName = "camera_ultra_atual.apk"; srcName = $latestApkName; label = "Câmera Ultra (Atual)"; desc = "Build principal mais recente ($latestVersion), para o Galaxy S25 Ultra. Novidades no CHANGELOG." },
  @{ releaseName = "assistente_ultra.apk"; srcName = "camera_ultra_assistant_v013_fix87.apk"; label = "Camera Ultra Assistant"; desc = "App companheiro (br.camera.ultraassistant) assinado com a mesma chave." },
  @{ releaseName = "camera_ultra_estavel_sq1088.apk"; srcName = "camera_ultra_estavel_sq1088.apk"; label = "Câmera Ultra Baseline (sq1088)"; desc = "Versão estável de referência (fallback seguro)." }
)
$downloads = @()
foreach ($a in $apkDefs) {
  $fp = Join-Path $srcRoot ("04_apks_e_chave\" + $a.srcName)
  $sz = if (Test-Path $fp) { (Get-Item $fp).Length } else { 0 }
  $url = if ($repoUrl) { "$repoUrl/releases/latest/download/$($a.releaseName)" } else { "" }
  $downloads += [ordered]@{
    name = $a.releaseName
    label = $a.label
    size = (Format-Size $sz)
    bytes = $sz
    url = $url
    description = $a.desc
  }
}

# 12. Monta tree dinamica do staging
$tree = @()
$tree += [ordered]@{
  id = "root-changelog"; type = "file"; name = "CHANGELOG_AUDITAVEL.md"; path = "./CHANGELOG_AUDITAVEL.md"
  icon = "📝"; category = "Raiz / Histórico"; tag = $latestVersion; tagColor = "amber"
  size = (Format-Size (Get-Item (Join-Path $dstRoot "CHANGELOG_AUDITAVEL.md")).Length)
  description = "Histórico cronológico versionado com arquivos tocados, chaves debug.clone.* e evidências reais no S25 Ultra."
}
$tree += [ordered]@{
  id = "root-readme"; type = "file"; name = "README.md"; path = "./README.md"
  icon = "📘"; category = "Raiz / Guia"; tag = "regras"; tagColor = "moss"
  size = (Format-Size (Get-Item (Join-Path $dstRoot "README.md")).Length)
  description = "Guia principal, estrutura da pasta e regras inegociáveis do projeto."
}

$folderSpecs = @(
  @{ id = "01_documentacao"; name = "01_documentacao/"; icon = "📚"; summary = "Especificações técnicas, prioridades, histórico e guias."; open = $true; cat = "Documentação" },
  @{ id = "02_codigo_fonte_jv"; name = "02_codigo_fonte/jv/"; icon = "☕"; summary = "Fontes Java dos ganchos e script de compilação."; open = $true; cat = "Código Java" },
  @{ id = "02_codigo_fonte_icone"; name = "02_codigo_fonte/icone/"; icon = "🎨"; summary = "SVGs originais e XMLs do ícone adaptativo."; open = $false; cat = "Assets / Ícone" },
  @{ id = "03_scripts_build"; name = "03_scripts_build/"; icon = "🛠️"; summary = "Scripts PowerShell de build e publicação (senhas redigidas)."; open = $false; cat = "Script Build" },
  @{ id = "05_testes_e_evidencias"; name = "05_testes_e_evidencias/"; icon = "📊"; summary = "CSVs, logs e recortes comparativos de teste."; open = $false; cat = "Evidência" }
)

foreach ($fs in $folderSpecs) {
  $dirPath = Join-Path $dstRoot ($fs.name.TrimEnd('/').Replace('/', '\'))
  if (-not (Test-Path $dirPath)) { continue }
  $children = @()
  Get-ChildItem -Path $dirPath -Recurse -File | Sort-Object FullName | ForEach-Object {
    $relUnix = "./" + $_.FullName.Substring($dstRoot.Length + 1).Replace('\', '/')
    $dispName = $_.FullName.Substring($dirPath.Length + 1).Replace('\', '/')
    $children += [ordered]@{
      name = $dispName
      path = $relUnix
      icon = (Get-Icon $_.Name)
      category = $fs.cat
      size = (Format-Size $_.Length)
      description = "$($fs.cat) — $dispName ($(Format-Size $_.Length))"
    }
  }
  $tree += [ordered]@{
    id = $fs.id; type = "folder"; name = $fs.name; path = "./" + $fs.name
    icon = $fs.icon; summary = $fs.summary; open = $fs.open; children = $children
  }
}

$manifest = [ordered]@{
  generatedAt = (Get-Date).ToString("yyyy-MM-ddTHH:mm:ssK")
  latestVersion = $latestVersion
  repoOwner = $RepoOwner
  repoName = $RepoName
  repoUrl = $repoUrl
  pagesUrl = $pagesUrl
  downloads = $downloads
  tree = $tree
}

$manifestJson = $manifest | ConvertTo-Json -Depth 6
[System.IO.File]::WriteAllText((Join-Path $dstRoot "manifest.json"), $manifestJson, $utf8NoBom)
Write-Host "manifest.json gerado: versao=$latestVersion"

# 13. Commit & Push
if (-not $NoPush -and (Test-Path (Join-Path $dstRoot ".git"))) {
  $hasOrigin = & $git -C $dstRoot remote get-url origin 2>$null
  if ($hasOrigin) {
    & $git -C $dstRoot add -A
    $status = & $git -C $dstRoot status --porcelain
    if ($status) {
      $dt = (Get-Date).ToString("yyyy-MM-dd HH:mm")
      & $git -C $dstRoot commit -m "docs/sync: $latestVersion ($dt)"
      & $git -C $dstRoot push origin main
      Write-Host "Git push concluido para origin/main."
    } else {
      Write-Host "Nenhuma alteracao para commit."
    }
  }
}

# 14. Upload Release
if ($UploadRelease -and $RepoOwner) {
  $tmpRel = Join-Path $env:TEMP "camera_ultra_release_tmp"
  if (Test-Path $tmpRel) { Remove-Item -Recurse -Force $tmpRel }
  New-Item -ItemType Directory -Force -Path $tmpRel | Out-Null
  $assetPaths = @()
  foreach ($a in $apkDefs) {
    $srcApk = Join-Path $srcRoot ("04_apks_e_chave\" + $a.srcName)
    if (Test-Path $srcApk) {
      $dstApk = Join-Path $tmpRel $a.releaseName
      Copy-Item -Force $srcApk $dstApk
      $assetPaths += $dstApk
    }
  }
  if ($assetPaths.Count -gt 0) {
    $prevEap = $ErrorActionPreference
    $ErrorActionPreference = "Continue"
    & $gh release view $latestVersion --repo "$RepoOwner/$RepoName" *> $null
    $relCode = $LASTEXITCODE
    $ErrorActionPreference = $prevEap
    if ($relCode -ne 0) {
      & $gh release create $latestVersion @assetPaths --repo "$RepoOwner/$RepoName" --title "Camera Ultra | Mod - S25 Ultra camera ($latestVersion)" --notes "Build $latestVersion (assinado com clone.jks). Veja o CHANGELOG_AUDITAVEL.md para detalhes."
    } else {
      & $gh release upload $latestVersion @assetPaths --repo "$RepoOwner/$RepoName" --clobber
    }
    Remove-Item -Recurse -Force $tmpRel
    Write-Host "Release $latestVersion publicada/atualizada no GitHub."
  }
}
