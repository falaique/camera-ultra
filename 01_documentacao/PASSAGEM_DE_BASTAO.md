# Passagem de bastão — Camera Ultra (25/12/2026)

Ler nesta ordem: `CLAUDE.md` → `README.md` §2 (regras) → este arquivo → `lista_prioridades_camera_app.md` (§0) → topo do
`CHANGELOG_AUDITAVEL.md`. O §3 do README é de 20/12: o estado atual é este.

**Ordem do Ique (25/12, mais recente):** continuar pela lista sem esperar por ele; a ordem de trabalho está no §0 da lista.

## Estado
- Aparelho: `br.camera.ultra` = **fix86** (sha256 `1cb85ff2bfe749d0…`). Assistant não mudou.
- APK: `04_apks_e_chave\camera_ultra_v013_fix86_voz_leve.apk` e `camera_ultra_atual_instalado.apk` (igual; a anterior, fix85, é
  `…atual_instalado.antes_fix86.apk`). O `camera_ultra_atual_instalado.apk` da raiz é antigo (20/12).
- Teste de fumaça da fix86 (todas as lentes e frontal, com e sem RAW): **passou**, 0 fechamentos.
- GitHub: publicado em 25/12 (fix86, com Release `v0.13-fix86`) e histórico limpo de dados pessoais. Publicar só quando o Ique pedir,
  pelo `publicar.ps1`, seguindo `PUBLICAR_NO_GITHUB.md`. Pendente com o Ique: commits antigos ainda abrem pelo endereço exato.
- **Regra do Ique (25/12):** manter este arquivo, o §0 da lista e o CHANGELOG em dia a cada etapa, e **antes** de a sessão ou os
  tokens acabarem. Outra sessão continua dali.
- No aparelho ficaram arquivos de teste de voz meus em `/data/local/tmp/voz` (roteiros e áudios; podem ser apagados no fim).
- Últimas tarefas (CHANGELOG): lentes óticas a 120 (fix85); voz sem gastar CPU, frases à escolha e Câmera lenta escondida (fix86).
- Barra ISO/velocidade/EV/foco/WB (fix82): se sumir de novo, guardar `logcat -s CloneFix` antes de fechar o app.

## Construir
- Árvore de build: `%USERPROFILE%\AppData\Local\Temp\claude\s\269357473632\scratchpad` (`ultra_src` smali,
  `jv\cam` Java, `uast_src` Assistant). Está em **pasta temporária**; cópia em
  `02_codigo_fonte\arvore_build_fix82_2026-12-25.zip` (sem `build\` e `jv\out`). O zip é da fix82: para chegar à fix86, copiar também `smali_patches\smali_modosalvo\vc_j.smali` → `vc\j.smali` (em `smali_classes2`) e copiar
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
  `logcheck.ps1` foi executado). `fumaca.sh` (25/12) roda no próprio aparelho e é o mais rápido. `espera_livre.ps1` (aparelho ocioso) · `fumaca_fix81.ps1` (teste completo) ·
  `logcheck.ps1` (fechamentos) · `barra_final.ps1` (barra) · `estab_dim.ps1` · `oficial_zoom_video.ps1`.
- A câmera fecha sozinha após 2 min parada (não é erro).

## Próximos passos
1. **Começar aqui:** item 2 da "Ordem de trabalho" do §0 da lista (testes do que já está pronto, sem código); depois o item 3, perfis
   de cor, prioridade do Ique: JPG, RAW, vídeo, LOG com cópia já com o LUT, LUT próprio ou embutido.
2. Trocar de lente gravando a 120: `troca_gravando.ps1` está escrito, mas a leitura da tela falhou na primeira tentativa.
3. Perfis no RAW: `Fx.dngBaselineEv` recebe o cabeçalho principal do DNG; `Dng$Ifd.put` precisa aceitar o tipo 11 (float, 4 bytes).
4. Perfis no JPG: `SecImageCodecNodeBase` já chama `Fx.noiteNitidez` com a foto em YUV antes do JPEG.
5. **Trilha paralela de BAIXÍSSIMA PRIORIDADE — Repaginação Visual Canon EOS R-Series** (fazer **aos poucos**, só quando sobrar margem após ou entre os itens mais importantes; ler `01_documentacao\DIRETRIZES_UI_CANON.md` e `01_documentacao\mockups\canon_ui\README.md`):
   - **Fase A (após fechar fix84):** aplicar tema Canon (`#C4161C` / `#4AB8FF` / `#000000`) na barra Pro, pílula de lentes, anel L-Series do obturador e ícones em `res/drawable/`, além de repaginar o Assistant (`uast_src`, Tela 05 com 5 guias coloridas).
   - **Fases B–D:** HUD/Nível eletrônico/Grades + Gravação Dupla Canon (Telas 03–04) → Visor Limpo Moto X + Arcos Pro (Telas 01/06) → Editor Smart Burst 10Q (Tela 02). Sempre em builds separados das correções críticas de HAL.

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
