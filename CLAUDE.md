# Instruções do Projeto — Camera Ultra | Mod - S25 Ultra camera

- **Pasta oficial:** `E:\Google Drive\Arquivos\Pessoal\Meu Drive\apks\CAMERA_ULTRA_PROJETO\`
- **Repositório / Site público:** `https://github.com/falaique/camera-ultra` | `https://falaique.github.io/camera-ultra/`
- **Regra obrigatória após qualquer modificação:**
  - Atualizar os arquivos na pasta oficial (`02_codigo_fonte\`, `04_apks_e_chave\`, etc.) e registrar em `CHANGELOG_AUDITAVEL.md`.
- **Antes de começar uma modificação**, anotar em "0. Em andamento" de `01_documentacao\lista_prioridades_camera_app.md` o que vai fazer, os arquivos e a chave `debug.clone.*`; atualizar a cada passo (se a sessão for interrompida, outra continua dali). Manter também `01_documentacao\PASSAGEM_DE_BASTAO.md` e o CHANGELOG em dia a cada etapa concluída, **antes** de a sessão ou os tokens acabarem.
- **Repaginação Visual & UX (Padrão Canon EOS R-Series — BAIXÍSSIMA PRIORIDADE):** item estritamente secundário e incremental, para ser feito **aos poucos** sem atrasar nem competir com correções e recursos funcionais mais importantes (`fix84`, estabilidade, vídeo manual, RAW/bracketing, etc.). Quando for mexer em interface, cores, ícones ou telas novas no `br.camera.ultra` e `br.camera.ultraassistant`, seguir `01_documentacao\DIRETRIZES_UI_CANON.md`:
  - Usar somente os tokens Canon (`#000000` OLED, `#080808` trilho, `#141414` superfície, `#C4161C` vermelho L-Series, `#4AB8FF` ciano técnico, `#34D058` verde, e as 5 guias coloridas) e os ícones de `01_documentacao\mockups\canon_ui\icons\` + `E:\Google Drive\Arquivos\Pessoal\Meu Drive\apks\Canon\canon-samsung-skin\`.
  - **Não** alterar hierarquia/IDs de XMLs Samsung com DataBinding (trocar só drawables/cores pelo mesmo nome ou criar views/overlays em Java `br.clone.*` com `debug.clone.canonui` de fallback).
  - Desenvolver a repaginação visual em builds separados das correções críticas de HAL/sessão (ex.: `fix84`) e sempre validar todas as 5 câmeras + Assistant após o build.
- **Publicar no GitHub:** só quando o usuário pedir, e só pelo `03_scripts_build\publicar.ps1`, seguindo `01_documentacao\PUBLICAR_NO_GITHUB.md` (o repositório é público: nada de serial, nome, pasta do usuário, senha ou capturas). Título do CHANGELOG sempre `## v0.13-fixNN (data) — título`.
- Leia `README.md` para as regras completas (assinatura `clone.jks`, sem root, backups `.antes_*.smali`, verificação no aparelho).
