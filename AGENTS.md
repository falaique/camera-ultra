# Instruções do Projeto — Camera Ultra | Mod - S25 Ultra camera

- **Pasta oficial:** `E:\Google Drive\Arquivos\Pessoal\Meu Drive\apks\CAMERA_ULTRA_PROJETO\`
- **Repositório / Site público:** `https://github.com/falaique/camera-ultra` | `https://falaique.github.io/camera-ultra/`
- **Regra obrigatória após qualquer modificação:**
  1. Atualizar os arquivos na pasta oficial (`02_codigo_fonte\`, `04_apks_e_chave\`, etc.) e registrar em `CHANGELOG_AUDITAVEL.md`.
  2. Executar `& "E:\Google Drive\Arquivos\Pessoal\Meu Drive\apks\CAMERA_ULTRA_PROJETO\03_scripts_build\publicar.ps1"` (faz `manifest.json` + `git commit` + `git push origin main` no repo `%USERPROFILE%\.gemini\antigravity\scratch\camera-ultra-site\`).
  3. Se houver novo APK final/verificado, executar com `-UploadRelease` para atualizar os APKs na GitHub Release.
- Leia `README.md` para as regras completas (assinatura `clone.jks`, sem root, backups `.antes_*.smali`, verificação no aparelho).
