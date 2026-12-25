# Passagem de bastão — Camera Ultra (25/12/2026)

Ler nesta ordem: `CLAUDE.md` → `README.md` §2 (regras) → este arquivo → `lista_prioridades_camera_app.md` (§0) → topo do
`CHANGELOG_AUDITAVEL.md`. O §3 do README é de 20/12: o estado atual é este.

**Ordem do Ique (25/12):** depois desta entrega, **esperar ele mandar continuar**. Não avançar sozinho.

## Estado
- Aparelho: `br.camera.ultra` = **fix85** (sha256 `6e3a6897406e25cb…`, conferido no aparelho). Assistant não mudou.
- APK: `04_apks_e_chave\camera_ultra_v013_fix85_lentes_reais.apk` e `camera_ultra_atual_instalado.apk` (igual; o anterior,
  fix82, é `…atual_instalado.antes_fix85.apk`). O `camera_ultra_atual_instalado.apk` da raiz é antigo (20/12).
- Teste de fumaça da fix85 (todas as lentes e frontal, com e sem RAW): **passou**, 0 fechamentos. Nada rodando.
- Últimas tarefas (CHANGELOG fix83 a fix85): estabilização digital apagada no 240; 120 quadros/s com lentes óticas; no 240 só
  1x, 1,5x e 2x.
- Barra ISO/velocidade/EV/foco/WB (fix82): se sumir de novo, guardar `logcat -s CloneFix` antes de fechar o app.

## Construir
- Árvore de build: `%USERPROFILE%\AppData\Local\Temp\claude\s\269357473632\scratchpad` (`ultra_src` smali,
  `jv\cam` Java, `uast_src` Assistant). Está em **pasta temporária**; cópia em
  `02_codigo_fonte\arvore_build_fix82_2026-12-25.zip` (sem `build\` e `jv\out`). O zip é da fix82: para chegar à fix85, copiar
  por cima `02_codigo_fonte\jv\cam\src` e `smali_patches\smali_otico\` (`re_q.smali` → `re\q.smali`, `p8_n1.smali` → `p8\n1.smali`).
  Se a temporária sumir: extrair o zip e trocar `$w` na linha 6 de `03_scripts_build\build_agy.ps1`.
- Build (não instala, ~3 min):
  `$env:JAVA_HOME="C:\Program Files\Android\Android Studio\jbr"; & ".\03_scripts_build\build_agy.ps1" -Saida <apk>`
  Assina com `apks\clone.jks` (o script lê a senha; nunca imprimir).
- Java: editar em `jv\cam\src\br\clone\` da árvore e copiar para `02_codigo_fonte\jv\cam\src\br\clone\` (hoje iguais).
- O build não apaga classes `br.clone` antigas de `ultra_src\smali_classes6` (sobras; sem efeito visto).
- A linha 8 do script aponta para o `apktool.jar` guardado na pasta do app Claude, um caminho real no disco que outros
  agentes também enxergam (o script foi feito para o Antigravity). Só trocar se o arquivo não existir.

## Testar no aparelho (S25 Ultra, `<SERIAL>`)
- adb: `%LOCALAPPDATA%\Android\Sdk\platform-tools\adb.exe`.
- Câmera: `am start -n br.camera.ultra/com.sec.android.app.camera.Camera`. Oficial:
  `com.sec.android.app.camera/com.sec.android.app.camera.Camera`. Ícones e modos: `br.camera.ultra/br.clone.Ocultos`.
- Scripts: `05_testes_e_evidencias\scripts_2026-12-25\` (cópias; capturas vão para `%TEMP%\camera_testes`; de lá só o
  `logcheck.ps1` foi executado). `espera_livre.ps1` (aparelho ocioso) · `fumaca_fix81.ps1` (teste completo) ·
  `logcheck.ps1` (fechamentos) · `barra_final.ps1` (barra) · `estab_dim.ps1` · `oficial_zoom_video.ps1`.
- A câmera fecha sozinha após 2 min parada (não é erro).

## Próximos passos (quando o Ique mandar)
1. **Comando de voz** gastando ~48% de um núcleo (§1 da lista; prioridade pedida pelo Ique em 25/12).
2. **Câmera lenta:** o Ique pensa em tirar o modo; falta ele confirmar (esconder em `Fx.MODE_HIDE` + `Ocultos`, §15).
3. Conferir os limites do Assistant ("Nenhum") e a troca de lente durante a gravação a 120.
4. Depois: §1 (estabilização/4K120, >1 s sem RAW), decisões do Ique (câmera lenta 3x/5x, comando de voz), §3 (velocidade
   mínima com flash/24 MP; matriz de WB da frontal, opcional), §4 RAW, §5 Noturno, §6 panorama, §7 vídeo, §14.

## Regras do Ique
- Chamar de **Ique**, responder em português, direto e com evidência (separar escrito, compilado e verificado). No
  Claude, toda resposta começa com a linha `<marca>`.
- Todo teste em todas as lentes/câmeras; na dúvida, ver como a câmera oficial faz; prévia no máximo 1/1.
- Tocar na tela só com a câmera na frente e o aparelho ocioso; apagar capturas (a frontal mostra o rosto).
- Nunca desinstalar; não mexer em `br.clone.camera`, `br.clone.camer2` nem na câmera oficial; não publicar no GitHub sem
  pedido; não apagar fotos de teste sem OK (há fotos de teste e ~1 GB de DNGs de bracketing); nunca tocar em "Liberar" no
  Google Fotos; não relatar conteúdo de outros apps. Não perguntar de novo se pode apagar os testes (§15).
- No `E:` (Google Drive): não acrescentar no fim de arquivo (reescrever ou editar); apagar é bloqueado (mover).
- Props atuais no aparelho (somem ao reiniciar): `debug.clone.` flush=1, histo=1, medicao=1, monitor=1,
  noitenitidez=1.2, noitesanear=1, peakcor=4, peakint=2, probar=1.
