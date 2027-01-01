# Changelog Auditável — Projeto Câmera Ultra (`br.camera.ultra`)

## v0.13-fix368 (31/12) — ultrawide ao vivo ligada por padrao, so abaixo de 2,5x

- fix367: o alvo da UW so entra na previa com zoom do app e do pedido abaixo de `debug.clone.uvmax` (2,5). Teste: 20/20 fotos, 1 video, zoom repetido ate tele, sem erro de camera (uma sessao de teste).
- fix368: ligada por padrao. `debug.clone.ultraviva=0` desliga; se a camera der erro com o fluxo ativo a protecao desliga sozinha (`debug.clone.uvlimpa=1` religa).

## v0.13-fix366 (31/12) — ultrawide ao vivo continua desligada: erro de camera no zoom para a tele

- fix365 (ligada por padrao) falhou no teste: erro 4 do CameraDevice 7 s depois da 3a foto, no zoom para a tele; a protecao desligou o fluxo. Provedor nao reiniciou.
- fix366 volta o padrao para desligado (instalada). Mesmo roteiro sem o fluxo: 7 fotos (13/31/145/684/1342 mm, frontal 35 mm, 23 mm) e 1 video, sem erro.
- Proxima ideia (nao feita): so pedir quadros da UW abaixo de ~3x, ou so durante o gesto.

## v0.13-fix364 (31/12) — ultrawide ao vivo funcionou no aparelho (uvmodo=1)

- Com `debug.clone.ultraviva=1` e `debug.clone.uvmodo=1`: sessao aceita (11 saidas, 640x480), primeiro quadro, 14 quadros ao vivo no arrasto, mais de 2 min com zooms repetidos, sem queda do provedor e sem id fisico invalido. Chaves seguem desligadas por padrao (somem ao reiniciar o aparelho). Ainda nao testado: fotos, video e outras cameras com a chave ligada.

## v0.13-fix364 (31/12) — último quadro da ultrawide guardado e UW ao vivo sem chaves físicas

- **Memória da UW, `debug.clone.uvmemoria` (padrão 1; 0 = como antes):** a cópia feita em 0,6x vai para um slot próprio (vale 5 min; em 0,6x copia a cada 1 s), que vistas mais fechadas não substituem. As vistas guardadas somem se o aparelho girar/inclinar mais de 12°, sofrer aceleração acima de 3,5 m/s² (andar) ou a sessão da câmera mudar (câmera, modo, volta do segundo plano); sem o sensor, nada é mostrado. Os limiares são chute inicial. `Estilingue`, `EstilingueCalc.angulo`.
- **UW ao vivo, `debug.clone.uvmodo=1` com `debug.clone.ultraviva=1` (ambos padrão 0):** sem id/chave física nos pedidos, alvo só na prévia, zoom do fluxo fixo em 600, `isSessionConfigurationSupported` antes (se recusar, segue a sessão do app). `debug.clone.uvtam=LxA` (padrão 640x480, vale ao abrir o app). Não há prova de que evite a queda do provedor.
- **Desistência persistida (modos 0 e 1):** se o app/provedor morrer ou a câmera der erro/desconexão com o fluxo ativo, fica desligada até `debug.clone.uvlimpa=1` (reabrir o app). Falso positivo possível: app morto pelo sistema ou câmera tomada por outro app. `UltraViva`, `Fx.camErro/camFechou` + 3 chamadas em `CamDeviceImpl$CameraDeviceStateCallbacks` (smali).
- **Revisão (mesma fix364, APK refeito):** (1) trocar para vídeo/retrato deixava a marca `uv_ativa` presa e um fechamento brusco depois desligaria a UW à toa; (2) quadro sobrando da sessão anterior podia aparecer como ao vivo, agora é descartado; (3) o sensor ficava registrado em segundo plano, agora sai quando a câmera fecha (as vistas guardadas saem junto); (4) a primeira cópia após ligar o sensor era desperdiçada. Backups `*.antes_revfix364`.
- **Backups:** `02_codigo_fonte\smali_patches\*.antes_fix364*` (smali alterado em `...depois_fix364.smali`).
- **Testes no PC:** EstilingueCalc 150, 0 falhas. Sensor, sessão e proteção não têm teste no PC.
- **APK:** `04_apks_e_chave\camera_ultra_v013_fix364.apk` (`java ok: 633 smali`). **Não instalada nem testada no aparelho.**

## v0.13-fix363 (31/12) — arrastar o anel de foco e protótipo de um botão de focal na barra

- **Anel de foco/exposição (fase 1), `debug.clone.arrastafoco` (padrão 1; 0 desliga):** arrastar o anel o move e, ao soltar, o app recebe um toque no ponto novo (foco, medição e EV refeitos por ele). Só vira arrasto após 180 ms (deslize rápido segue trocando de modo); com AE/AF travado não arrasta; 2º dedo cancela; toque simples e o cadeado não mudam. `ArrastaFoco.java` (novo) + gancho em `PreviewOverlayLayerView.C0` (smali; não mexe em `AeAfView`, diferente do plano, porque o anel em si não tem clique).
- **Focal na barra (protótipo), `debug.clone.focalbarra` (padrão 0; N = mm, ex.: 85):** um botão a mais na barra nativa da traseira, com `zoomDeMm` (85 mm = 3,7x). Não entra a 1,5% de outro botão, no macro, acima do máximo do modo nem no RAW unificado. `Fx.comFocalExtra`, `EstilingueCalc.posFocal`.
- **Revisão:** (1) com o botão extra, a barra por lente marca pela faixa de zoom, não pelo ID do comando (acendia junto com o 3x): `Fx.focalSel` + `x9/c.a`, `EstilingueCalc.marcaFocal`; (2) com a Fusion Cam ativa, o toque no extra vai ao valor dele (antes podia ir à focal lembrada do grupo): `Fx.fusaoTap`.
- **Backups:** `02_codigo_fonte\smali_patches\*.antes_fix363`, `*.antes_revfix363`, `x9_c.antes_focalbarra.smali` e `PreviewOverlayLayerView.antes_arrastafoco.smali`.
- **Testes no PC:** EstilingueCalc 141, 0 falhas. O arrasto não tem teste no PC.
- **APK:** `04_apks_e_chave\camera_ultra_v013_fix363.apk` (`java ok: 631 smali`). **Não instalada nem testada no aparelho.**

## v0.13-fix362 (31/12) — flash, timer, proporcao e resolucao de volta na barra

- Segunda restauracao unica (`clone_barra_volta2`), inclusive nas listas por modo. Instalada; barra do Foto conferida na tela.

## v0.13-fix361 (31/12) — 35/120/180 mm no EXIF, voo sem vai-e-volta, barra por modo, visor e fileira do Vídeo

- **EXIF:** de 23 mm para cima o zoom é arredondado para cima em passos de 10 (180 = 7830, 120 = 5220, 35 = 1530); Fusion Cam, "focal padrão" (1500 guardado migra para 1530) e o botão 1,5x usam 1530.
- **Voo do zoom:** sem quique (escala monótona); nenhum quadro PixelCopy entra durante o voo; sem imagem mais aberta a composição da soltura fica cheia e borrada (nunca encolhe no preto) e sai em crossfade.
- **UltraFusion:** chave no diálogo de distâncias "Tocar no botão percorre todas as marcadas" (desligada); máximo de 15.
- **Barra:** Configurações é fixo (menos gravando). Flash, temporizador e proporção: o seletor da fix354 gravava `customize_indicators_*=0`; religados uma vez (`clone_barra_ind1`) e o editor não grava mais desligado. Ocultar vale por modo (`clone_barra_ocultos_<modo>`, herda a lista geral); o editor lista só o do modo.
- **Vídeo:** fileira do topo recolhida atrás de uma seta (recolhe em 5 s ou gravando; `debug.clone.toporecolhe=0` volta). Painel: toque cicla completo, "4K30"/"FHD60", desligado (ⓘ).
- **Histograma:** toque cicla histograma, waveform, desligado. No Vídeo: o histograma vazio do Pro, só transparente, fica agora INVISIBLE (provável ladrão do toque) e a cópia usa a maior SurfaceView. Causa não confirmada no aparelho.
- **Revisão (mesma fix361, APK refeito):** no Vídeo a seta agora existe mesmo com todos os ícones ocultos (antes sumiam seta e lápis, sem como religar), some gravando e pula botões do app quando deitado; no editor, item desligado só nas Configurações e não tocado não vira oculto do modo (`Topo`, `BarraTopo`).
- **Arquivos:** `EstilingueCalc`, `Estilingue`, `Focais`, `Fx`, `Ajustes`, `UmaTela`, `BarraCalc`, `BarraTopo`, `Topo`, `Gravando`, `Histo`, `LenteInfo`, `VisorCalc` (.java) e testes; backups `*.antes_fix361` em `02_codigo_fonte\smali_patches\`.
- **Testes no PC:** EstilingueCalc 131, BarraCalc 16, VisorCalc 79, BktCalc 117, 0 falhas. LenteCalcTest segue com 14 falhas (arquivo não alterado).
- **APK:** `04_apks_e_chave\camera_ultra_v013_fix361.apk` (`java ok: 630 smali`). **Não instalada nem testada no aparelho.**

## v0.13-fix359 (31/12) — UW ao vivo desligada por padrao: travou o provedor de camera

- Com `debug.clone.ultraviva=1` na fix358, 36 s depois o `camera.provider` caiu (CamX, no MCTFENode) e o app mostrou "Erro na camera". Padrao volta a 0.

**Dispositivo alvo:** Samsung Galaxy S25 Ultra (`SM-S938B`, Android 17 / API 37, sem root)  
**Pacotes ativos:** `br.camera.ultra` + `br.camera.ultraassistant` (assinados com `clone.jks`)  
**Regra de auditoria:** Cada versão registra data/hora, objetivo, arquivos Java/Smali alterados, backups criados, chave de desligamento (`debug.clone.*`), APK gerado e **status real de verificação no aparelho** (separando o que foi medido do que ainda não foi).

---

## v0.13-fix358 (31/12) — Ultrawide ao vivo ligada, UltraFusion na horizontal, ímãs óticos mais fortes

- **Ultrawide (causa):** os pedidos nascem do builder que cita a lente física "2"; abaixo de 1x (e em intents fora do filtro) o alvo do fluxo saía e a câmera recusava com `Invalid physical camera id`. Agora todo pedido de builder que cita a "2" leva o alvo. Abaixo de 1x o zoom físico acompanha a câmera (`zoom/0,6`; `debug.clone.uvbase` muda a base, 1 = valor do zoom lógico); de 1x para cima, 1,0. `debug.clone.ultraviva` vale 1 por padrão (0 desliga); falha ao montar a sessão reabre sem a lente.
- **Horizontal:** o botão fica junto do obturador (direita no giro 90, esquerda no 270), mesma posição física de em pé, com área de toque em pé. A cópia da prévia (PixelCopy vem em pé, como no `Monitor`) agora é copiada com os lados trocados e girada no desenho (`debug.clone.estigiro=0` volta); se a camada da prévia vier girada, as views desfazem o giro.
- **Ímãs óticos (meia largura em ln do zoom, antes → depois):** lento 1% → 4,5%, médio 6% → 11,5%, rápido 12% → 21,5%. Novo: presa na ótica, só solta com 6% / 17% / 34% (teto de 60% do caminho até a lente vizinha). Meias coladas numa ótica (120 mm) não roubam a trava quando o dedo anda rápido. Meias e 2x/10x inalteradas.
- **Arquivos:** `UltraViva.java`, `Estilingue.java`, `EstilingueCalc.java`, `EstilingueCalcTest.java` (backups `*.antes_fix358` em `02_codigo_fonte\smali_patches\`).
- **Testes no PC:** `EstilingueCalcTest` 124 ok, 0 falhas.
- **APK:** `04_apks_e_chave\camera_ultra_v013_fix358.apk` (`java ok: 625 smali`). **Não instalada nem testada no aparelho.**

## v0.13-fix357 (31/12) — Camera UltraFusion volta a ter voo ao vivo; horizontal sem sobreposição

- **Causa do "0 quadros" e da falta de voo:** parado ou no arrasto, o quadro só era aceito se `LenteInfo.zoomReal` (CONTROL_ZOOM_RATIO, sempre 1,0 no S25) batesse com o zoom: fora de ~1x tudo era descartado. Agora usa a focal equivalente informada pela Samsung (`LenteInfo.mmReal`); no arrasto e na soltura o quadro vale com o zoom em que foi tirado. Logs novos: `estilingue: quadro descartado: <motivo>` (só quando o motivo muda) e `estilingue: sem voo ...`.
- **Voo "agarrado" (aviso 144):** termina em até 200 ms depois de lente e zoom certos (a exposição segura no máximo mais 400 ms), sem piso de 80% da duração; `SOME_MS` 200 → 120.
- **Horizontal:** `Topo` e `Estilingue` usam a matriz da tela (`Desvia.naTela`); deitado o botão UltraFusion vai na `decorView`; os ícones do topo e o lápis pulam os lugares ocupados por botões do app (lápis sobre `Controles Pro`) e cabem na altura.
- `PICTURE_SIZE_TOGGLE` = "Resolução da foto".
- **Arquivos:** `Estilingue.java`, `EstilingueCalc.java`, `LenteInfo.java`, `Topo.java`, `BarraCalc.java`, `EstilingueCalcTest.java` (backups `*.antes_fix357` em `02_codigo_fonte\smali_patches\`).
- **Testes no PC:** `EstilingueCalcTest` 111 ok, 0 falhas; `BarraCalcTest` 11 ok. `LenteCalcTest` (arquivo não alterado) mostra 14 falhas, ao que parece de acentuação no console.
- **APK:** `04_apks_e_chave\camera_ultra_v013_fix357.apk` (`java ok: 625 smali`). **Não instalada nem testada no aparelho.**

## v0.13-fix356 (31/12/2026) — Diagnóstico em horizontal (`ROTATION_90`) e `BRILHO_BOTAO` em `Topo`

- **Arquivos alterados:** `Brilho.java`, `Guias.java`, `BarraCalc.java`, `BarraTopo.java`, `Topo.java`, `Estilingue.java` (backups `*.antes_gemini_1638` em `02_codigo_fonte\smali_patches\`).
- **O que mudou:**
  - Adicionado `BRILHO_BOTAO` (`"Brilho máximo da tela"`) em `Topo.java`, `BarraCalc.java` e `BarraTopo.java`, e `v.post(Topo.conferir)` em `Brilho.java` e `Guias.java`.
  - Adicionado fallback de `pai = decorView` em `Estilingue.java` quando `deitado()` e log diagnóstico `estilingue: oculto ...` (não disparou -> `sv != null` é verdadeiro).
- **APK gerado:** `04_apks_e_chave\camera_ultra_v013_fix356.apk` (`75.11 MB`, `java ok: 625 smali`). Instalada e aberta no `<SERIAL>` sem `FATAL`.
- **Causa raiz real encontrada (`Desvia.java:L16`):** na horizontal (`ROTATION_90`), `shooting_mode_layer` é a camada de retrato **girada**! Tanto `Topo.procurar()` quanto `Estilingue.acompanhar()` usam `getLocationInWindow()`, que não aplica a rotação da matriz do pai como `Desvia.naTela(v)` (`transformMatrixToGlobal`). Por isso `Brilho` e `Grades e guias` ficaram sobre a prévia (`[593,1267][728,1402]` e `[923,1267][1058,1402]`) e `Camera UltraFusion` saiu fora da tela.

## v0.13-fix354 (31/12/2026) — Seletor animado da barra superior (8/fileira, máx. 16, sincronizado)

- **Pedido do Ique:** ajustar o menu superior para no máximo **8 ícones por fileira**, limite de **16 selecionáveis**, com **seletor interativo animado** no estilo do seletor de lentes da Simultânea e **sincronização bidirecional** com as Configurações do app (`Configurações → Indicadores na barra`).
- **Arquivos alterados:** `BarraCalc.java`, `Topo.java`, `BarraTopo.java` (backups `*.antes_gemini_1635` em `02_codigo_fonte\smali_patches\`), `02_codigo_fonte\testes\BarraCalcTest.java`.
- **O que mudou:**
  - `BarraCalc.java`: constantes `MAX_POR_FILEIRA = 8` e `MAX_TOTAL = 16`; helpers puros `podeAdicionar`, `fileira`, `coluna`, `quantasFileiras` e mapa `ajusteDe(...)` (`FLASH`, `BACK_VIDEO_FLASH`/`TORCH`, `TIMER`, `RATIO`, `FILTER`, `MOTION_PHOTO`, `FACE`, `RESOLUTION`, `EXPOSURE`, `AUTO_FRAMING` ↔ `customize_indicators_*`).
  - `Topo.java`: posiciona até 8 ícones por fileira/coluna (incluindo o lápis `Editar ícones do topo`), com quebra automática para a 2ª fileira/coluna (máximo 16).
  - `BarraTopo.java`: painel flutuante arredondado (`0xFC141416`, `28dp`) com `Anim.layout`/`Anim.painel`, seções **Na barra (toque para tirar)** (separando `Fileira 1 (até 8)` e `Fileira 2 (até 8)`) e **Disponíveis (toque para adicionar)**, badges numerados `1..16`, animação FLIP ao tocar (`PathInterpolator(0.4f, 0f, 0.2f, 1f)`, 220 ms) e resposta tátil de escala (`0.93f -> 1f`). Ao abrir, lê `CameraSettingProvider` (`Ajustes.AUT`, `"get"`); ao salvar em `Pronto`, grava de volta as chaves `customize_indicators_*` alteradas via `"set"`, além de `clone_barra_ocultos` e `clone_barra_ajustes`.
- **Testes no PC:** `BarraCalcTest` **11 ok, 0 falharam**.
- **APK gerado:** `04_apks_e_chave\camera_ultra_v013_fix354.apk` (`75.11 MB`, `java ok: 623 smali`).
- **Verificação real no aparelho (`<SERIAL>`):**
  - Instalada e aberta sem `FATAL`/`SIGSEGV`/`SIGABRT`.
  - Toque em `Editar ícones do topo` (`[255,38][405,188]`) abriu o painel com `14 / 16 · 2 fileiras (até 8/fileira)`, `Fileira 1 (até 8)`, badges numerados, pontos `•` nas chaves sincronizadas, `Cancelar` e `Pronto`.
  - **Não testado ainda:** gravar em `Pronto` alternando uma chave sincronizada e conferir em `Configurações → Indicadores na barra`; quebra real de 2ª fileira com 9–16 ícones ativos na câmera em pé e deitada.
  - **Detalhe menor observado:** `PICTURE_SIZE_TOGGLE` apareceu como `"Camera picture size toggle"` (falta rótulo em português em `BarraCalc.NOMES`).

## v0.13-fix353 (31/12/2026) — Camera UltraFusion: reduz retenção do borrão pós-troca

- **Arquivos alterados:** `Estilingue.java` (backup `Estilingue.java.antes_gemini_1631` em `02_codigo_fonte\smali_patches\`).
- **O que mudou:** `VOO_MS` `680 → 600`, `VOO_TROCA_MS` `1500 → 1100`, `SOME_MS` `460 → 200`, `ESPERA_MAX_MS` `3200 → 1400`; em `Voo.tempo()`, com `naLente` e `d > 380`, teto da espera de AE em `d > 750`; log diagnóstico `estilingue: pixelcopy res=...` em `fotografar()`.
- **APK gerado:** `04_apks_e_chave\camera_ultra_v013_fix353.apk` (`75.09 MB`, `java ok: 617 smali`).
- **Verificação real no aparelho (`<SERIAL>`, `ultraviva=0`):** 4 swipes (`1500->803`, `803->1746`, `1746->600`, `600->2756`, `2756->1043`, `1043->600`), **0 FATAL/SIGSEGV/SIGABRT**, `Total 1096 frames | Janky 22 (2.01%) | P50=6ms | P90=8ms | P99=42ms`. Nenhum erro `pixelcopy res=...` apareceu no logcat, mas `ao vivo no arrasto` seguiu `0 quadros`.

## v0.13-fix352 (31/12/2026) — Camera UltraFusion (zoom estilingue) refinado e app mais fluido

- Nome: o botão único de zoom passa a se chamar **Camera UltraFusion** (Configurações e lista de vibrações).
- Quadro e botão em **milímetros**; marcas óticas em amarelo com trava forte; 46 e 230 mm (recorte ótico de 2×) com trava média; 16, 18, 28 e 35 mm com trava leve. Curso curto de 1× a 0,6×.
- Cor por perda de qualidade: branco até 10×, amarelo, âmbar, laranja, vermelho perto de 100×, em transição contínua.
- Ao abrir o zoom, a imagem atual encolhe ao vivo e em volta aparece a última vista aberta (memória, não é ao vivo), mais escura.
- Soltura ao vivo com borrão de zoom (12 camadas) que espera a lente nova entregar quadros.
- Vibração própria em Vibração → Camera UltraFusion.
- Correção: acima de 15× o quadro saía deslocado da tela (o zoom de tela da prévia era somado à posição).
- Fluidez do app: leitura das chaves com cache de 0,5 s (PropCache), rampa de zoom dos botões mais curta (gravando, fica como antes), painéis mais rápidos, conferências pós-troca de modo separadas em vários passos.
- Arquivos: Estilingue.java, EstilingueCalc.java, PropCache.java (novo), Fx.java, ZoomCalc.java, Anim.java, FaixaLut.java, Histo.java, Vibra.java, LenteInfo.java, Ajustes.java, UmaTela.java; testes em 02_codigo_fonte/testes; cópias em smali_patches (*.antes_fluidez, *.antes_mm, *.antes_ultrafusion).
- Testes no PC: EstilingueCalcTest 73 ok, ZoomCalcTest 23/23, PropCacheTest ok.
- No aparelho (versões intermediárias do dia): foto nas 5 lentes, travas em 3× e 5×, 1×→0,6× em 230 px, engasgos 0,62% dos quadros no estilingue, sem FATAL.
- Toque no botão alterna as focais da lente em uso; inércia (deslize curto passa uma lente, esticado chega ao fim); mola elástica; borrão proporcional ao salto.
- Ímã depende da velocidade do dedo: devagar quase não gruda (escolher o mm), rápido gruda forte.
- Ultrawide ao vivo (UltraViva.java): fluxo 640x480 da lente física "2" na sessão do Foto, com zoom próprio em 1x; abaixo de 23 mm ela é a imagem. Chave debug.clone.ultraviva=1 (padrão 0). Desliga sozinha após 3 aberturas sem quadro.
- Borrão só sai com lente, zoom e exposição assentados (teto 3,2 s).
- Segunda fileira no topo (Topo.java): grade, ocultar controles, ajustes do Pro e lápis para editar a barra (BarraTopo.java, BarraCalc.java), inclusive Configurações.
- Configurações: "Distâncias focais do UltraFusion" (Focais.java, chave clone_focais; debug.clone.focais=0).
- Testes no PC: EstilingueCalcTest 100 ok, BarraCalcTest 6 ok.
- No aparelho: prévia e foto em 1x na última versão. 20 gravações de zoom (versão anterior) analisadas quadro a quadro. **Não confirmado na última versão:** foto após zoom, voo de saída, editor da barra, tela das distâncias, 5 câmeras.
- Corrigido no caminho: se o app morresse no meio da abertura, o pedido de prévia citava a ultrawide sem a sessão tê-la e a tela ficava preta.
- Falta: avaliação do Ique; 50M, Macro, gravação, paisagem; atalhos de focal fora do UltraFusion (barra Samsung).

Segunda rodada (mesma versão; build no PC, **nada verificado no aparelho**):
- Pisca-pisca 0,6×/recorte (causa provável): abaixo de 1× o fluxo extra da ultrawide não entra no pedido. UltraViva: Surface limpa a cada sessão e só no Foto, desistência vence em 10 min, sessão recusada reabre a câmera, bitmap reaproveitado, rotação deitada.
- Horizontal: segunda fileira na faixa lateral; UltraFusion arrasta para a direita (aproxima) ou esquerda (abre); textos em mm dentro da tela.
- Pinça com os mesmos quadros e voo do botão (debug.clone.pinca=0; original em smali_patches/m9_l.antes_pinca.smali).
- "Ocultar interface" escondido por padrão (religa no lápis); engrenagem marcada no lápis aparece; escondidos liberam vaga na barra.
- Voo cancelado ao trocar câmera/modo/zoom; saída antecipada se a lente não troca; quadro antigo não é guardado como zoom novo.
- Vídeo com Pro: o histograma vazio do Pro fica invisível.
- Testes no PC: EstilingueCalcTest 105 ok, BarraCalcTest 6 ok.

## v0.13-fix351 (31/12/2026) — zoom estilingue

- Ajuste "Zoom estilingue" (Zoom e lentes, desligado por padrão). Chave debug.clone.estilingue: 0 = nunca, 2 = forçar.
- Um botão no lugar da barra de zoom. Arrastar para cima/baixo mostra só uma moldura com o zoom; a imagem não muda. Ao soltar, uma foto da prévia avança com borrão enquanto a câmera aplica o zoom (ZoomView.C1). Toque sem arrastar = 1x. Voltar o dedo ao início = desistir.
- Vale em Foto e Vídeo sem RAW; com RAW ligado ou gravando, a barra normal fica.
- Arquivos novos: Estilingue.java, EstilingueCalc.java, testes/EstilingueCalcTest.java (24 ok). Alterados: Fx.java, Histo.java, UmaTela.java, Ajustes.java. Originais em smali_patches (*.antes_estilingue, *.antes_revisao).
- Revisão antes do fechamento corrigiu: desistir ia a 1x; moldura/animação cobriam os controles; frontal aceitava 0,6x; botão subia junto com a barra escondida.
- No aparelho: Foto, Vídeo, frontal, desistir, toque = 1x, foto depois do zoom, RAW ligado (barra normal), painel MAIS (sem botão), ajuste ligado; animação conferida quadro a quadro; sem FATAL.
- **Não testado:** 50M com o estilingue, Macro, gravando, paisagem, soltura partindo de mais de 15x.

## v0.13-fix350 (31/12/2026) — AEB dentro de MAIS

- A vaga do Expert RAW em MAIS vira o item "AEB", que abre a tela de bracketing. Chave: debug.clone.aebmais=0 (o rótulo "AEB" fica, pois é recurso).
- Fora do Foto/Pro, ou sem RAW, o AEB abre na lente do zoom da tela.
- Tela: "‹ AEB" amarelo ao lado do disparador no lugar do "✕" e do título; sem animação de troca.
- Arquivos: Fx.java, Bkt.java, ld/l.smali, te/l0.smali, res/values*/strings.xml (SM_EXPERT_RAW). Originais em smali_patches (*.antes_aebmais*).
- Passar pelos modos até MAIS zerava o zoom: o AEB agora usa o último zoom do Foto (BktCalc.zoomDaEntrada; 117 testes ok).
- 50M: sombras mais fortes e nuvens preservadas (lift r^4, força automática até 4,5). Mesma cena: 50M média 88, 12M 89; antes 71 contra 92.
- No aparelho: item AEB em MAIS abre a tela; um bracketing gravou 8 arquivos (HDR DNG+JPG); "‹ AEB" voltou; vindo do Foto em 3x abriu em 3x; foto em 0,6x, 1x, 3x, 5x e frontal; sem FATAL.
- **Não verificado:** ruído das sombras ampliado, céu estourado de verdade, 4 quadros com HDR, DNG no Lightroom.
- A tela do AEB continua sendo própria (não usa as barras da Samsung); virar modo com barras nativas exige levar a captura em rajada para a sessão da câmera (não investigado).

## v0.13-fix349 (31/12/2026) — HDR no 50 MP (etapa 1)

Em cena clara, o 50M passa a ser fotografado com menos exposição (1,5 EV; 1 EV com o aparelho quente, ISO desce antes do tempo) e a revelação devolve o brilho, levanta só as sombras (até x3) e comprime apenas o que passa do branco. O DNG recebe a diferença em BaselineExposure.
Arquivos: Hdr50Calc.java (novo), Fx.java, Fusao50.java, Dev.smali (backup Dev.antes_hdr50.smali). Chaves: debug.clone.hdr50=0 desliga; hdr50ev; hdr50luz (luz mínima, padrão 2 ISO.s); hdr50sombra (-1 automático).

Visto no aparelho (versões anteriores desta fix): a câmera obedece a exposição pedida (k 2,0 a 2,17), DNG com BaselineExposure +1 EV, sombras quase pretas de 65% para 50% (teto x2,5) e 32% (teto x4), com 41% no 12M.
NÃO testado no aparelho: a versão final instalada (teto x3 e as duas correções da revisão: disparo manual herdando o k de um HDR; brancos acinzentados em cena de pouco contraste), cena com o céu estourando, 4 quadros com HDR (aparelho quente) e a abertura do DNG no Lightroom. Testes de PC passam.

## v0.13-fix348 (31/12/2026) — correções da revisão e da rodada de testes

Escrito, compilado e instalado. Testes de PC: Tele50, Chips50, PreviaCalc, BktCalc (117), DngFocalCalc, Fusao50 e Fusao50Junta passam.

Correções:
- Troca 50M/12M no 3x: a resolução anterior é guardada em "clone_tele50" (nas preferências do app virava texto e a leitura falhava); o app confere se o botão trocou e tenta de novo (até 4 vezes); espera 900 ms; não age durante disparo/timer nem na frontal; também reage à escolha manual de resolução e à reabertura. Visto no aparelho: 2 ciclos 1x→3x→1x trocando no 1º toque.
- Junção de 4 quadros: número de sequência repetido (câmera reaberta) deixava de juntar ou misturava disparos. Só teste de PC.
- Obturador acima de 1 s: 50M com um quadro só. Não testado no aparelho.
- O recorte do JPG/HEIC de 50M usa o zoom do disparo (gancho em Quad.smali, backup Quad.antes_zoomfoto.smali).
- AEB: o recorte escolhido não volta ao padrão ao reabrir no zoom nativo; pelo gesto sem RAW abre na lente do zoom. Só teste de PC.
- Histograma/dados da lente seguem a altura real do preview ao trocar de modo/proporção. Não conferido no aparelho em Vídeo/9:16.

Verificado no aparelho (fix346/347/348): AEB 18, 28 e 10x (DNG e HDR recortados); frontal só os botões; 50M nas 5 lentes salvando DNG + HEIC; passeio pelos modos.

Aberto:
- **50M perde alcance dinâmico**: mesma cena, 20,4% estourado em 50M contra 5,2% em 12M (12M usa o HDR da Samsung; 50M revela quadro(s) com a mesma exposição).
- 1 queda ao trocar de modo saindo de Comida ("Zoom is not supported ... 2000..2000", pilha só da Samsung); não repetiu em 6 idas e voltas.
- Junção de 4 quadros não reconferida (aparelho em nível térmico 2). Assistant não está instalado.

## v0.13-fix347 (31/12/2026) — 50M com 2x e 3x; o 3x passa sozinho a 12M na tele

**O que mudou**
- Botões 2x e 3x no 50M (`Chips50.java`, novo; gancho em `sd/l.smali`, backup `PhotoZoomController_sd_l.antes_chips50.smali`). Chave `debug.clone.chips50=0`.
- De 2,9x até antes do 5x o app toca o botão de resolução e passa a 12M (tele de 3x); ao sair, volta a 50M (`Tele50.java`, novo; `Fx.tele50`). Chave `debug.clone.tele50=0`.
- Junção de 4 quadros só abaixo de 3x (`Fusao50.quadrosNaLente`).

**Tentado e desfeito:** liberar a troca de lente dentro da sessão de 50 MP (a tele de 3x só preenche parte do quadro e a foto sai quebrada) e mudar a escolha do passo em `Quad.guess` (a imagem virava listras). `Caps.smali` e `Quad.smali` voltaram ao que eram.

**Verificado no aparelho:** 2x no 50M sai em 4080x3060; 3x troca para 12M e sai em 4000x3000 pela tele (69 mm); voltar ao 1x devolve a sessão de 50 MP; 5x/10x em 50M saem limpos (12 MP, o aparelho não entrega 50 MP na tele por este caminho). Sem exceções fatais.

**APK:** `04_apks_e_chave/camera_ultra_v013_fix347.apk`.

---

## v0.13-fix346 (31/12/2026) — 50M com 4 quadros, recorte de focal no DNG e no AEB, preview mais baixo

**O que mudou**
- 50M na principal: 4 quadros RAW pedidos e fundidos (`Fusao50.java`, novo). Aparelho quente (nível térmico >= 2): 1 quadro. Esperas da câmera e do obturador alongadas enquanto funde (`Fx.blockMs`, `q8/q0`). Chave `debug.clone.raw50q` (padrão 4; 1 desliga).
- DNG respeita a focal escolhida (13/16/18 na UW, recortes da principal e da tele): `DngFocal.baseDaFoto`/`corteDaFoto`/`recorte`, ganchos em `Quad.smali` e `Dng.smali` (backups `*.antes_recorte.smali`). Chave `debug.clone.recorte50=0`.
- DNG usa a data do nome do arquivo: a galeria passa a abrir o HEIC, com o DNG logo atrás.
- AEB (bracketing): linha "Recorte" por lente, já marcada na focal da câmera (`Bkt`, `BktCalc`). Chave `debug.clone.bktcorte=0`.
- Preview 3:4 e 1:1 do Foto desce 180 px para abrir espaço na barra de cima (`PreviaCalc.java`, novo; gancho em `vb/c.smali`, backup `PreviewManager_vb_c.antes_previadesce.smali`; histograma acompanha). Chave `debug.clone.previadesce` (px; 0 desliga).

**Verificado no aparelho**
- Dois disparos 50M de 4 quadros seguidos sem erro (fusão em 18 a 20 s; nível térmico 1 -> 2).
- DNG de 4 quadros contra 1 quadro, mesma cena: ruído 1,7 a 2,4 vezes menor; a 100% o prédio mantém o detalhe.
- Recorte no DNG: tele 10x e UW 18 mm. AEB em UW 16 mm: DNGs e HDR com `a405=16`.
- Galeria abre o HEIC. Toque de foco no preview novo, chips de lente, frontal e Vídeo sem falha.

**Falta verificar**
- A espera longa com o aparelho quente (o erro antigo não voltou a ser provocado).
- AEB em 18, 28, 10x e frontal 30/35.

**APK:** `04_apks_e_chave/camera_ultra_v013_fix346.apk`. Testes no PC: `Fusao50Test`, `Fusao50JuntaTest`, `DngFocalCalcTest`, `BktCalcTest`, `PreviaCalcTest`.

---

## v0.13-fix345 (31/12/2026) — fusão: quadro longo não passa mais fantasma em textura fraca no escuro

- Ponto 1 da revisão do Gemini (`FusaoCalc.regioes`): o ruído descontado da textura passa a ser o maior entre o da referência e a média dos dois quadros. Só muda quadros mais limpos que a referência; nos curtos fica como antes.
- Teste novo `testes/FusaoTexturaTest.java`: quadro 4x deslocado 8 px era descartado em 3%, agora em 100%; cena parada continua sem descarte. 18 testes de fusão passam.
- Na única rajada real disponível no PC, a variante só da referência quase não mudou nada (a combinada não foi medida nela).
- Ponto 2 (mediana sem piso) não procede: o piso já existe. Ponto 3 (um só nível de preto) não mudado.
- Aparelho: instalada; uma foto em cada uma das 5 lentes; rajada HDR de 5 quadros com 6 de 6 arquivos, sem queda; JPG fundido sem fantasma visível.

## v0.13-fix344 (31/12/2026) — teste: pacote com nome Samsung não muda o processamento (sem mudança de código)

- Sonda com 5 nomes (com.samsung.android.ultrateste.sonda, com.samsung.android.scan3d, com.samsung.android.ruler, com.sec.android.app.camera.ultra, com.sec.android.app.vtcamera): todos `isSamsungCamera=false` no UniHal. Sondas desinstaladas.
- Cópia completa do app como `com.samsung.android.ultrateste.camera` ("Ultra SS teste"), instalada ao lado: abre, tira 12M, aceita 50M (RAW 8160x6120, modo 39), e o UniHal continua desligado (`isSamsungCamera=false`, `3RD_PARTY_BYPASS`), igual ao br.camera.ultra. Depois, em 1x: cópia 24M 4284x5712 e 50M 6120x8160; br.camera.ultra 50M 6120x8160. No recorte do prédio os dois 50M são praticamente iguais (`05_testes_e_evidencias/pacote_samsung/`).
- 200 MP não foi refeito: a condição que o nome deveria mudar não mudou.
- MGC 9.8.102 (`scan3d`): no dex e nas 5 libs nativas examinadas não há `samsungcamera`; as chaves `unihalMode`, `unihalEnableMode` e `unihal.plusMode` estão no catálogo `custom_request_keys` (campo digitado pelo usuário nas configurações). Parte do código é cifrada (PairIP) e não foi vista. AGC não examinado.

## v0.13-fix344 (31/12/2026) — 50M revelado do RAW de 50 MP
- Foto em 50M: a saída RAW10 8160x6120 leva a tag 0x140002 e a sessão leva shootingMode 39 (`Fx.hi50Stream`/`tlSess`; gancho em `CamDeviceImpl.m0`). O JPG/HEIC é a nossa revelação do RAW (`Quad.pass`) e um DNG 8160x6120 é salvo junto.
- Ajustes só do 50M: ganho 2,4 (antes saía escuro: luz 86 contra 137 do 12M; agora 127 com 2,4), redutor de ruído 0,4 e nitidez 0,9 (o padrão 1,4/0,7 borrava; com redutor 0 aparecem quadrados verdes). Chaves: `debug.clone.raw50` (0 desliga), `raw50ganho`, `raw50nr`, `raw50nit`.
- Conferido no aparelho: 0,6x e 1x saem 6120x8160; 5x sai 3000x4000; 12M e frontal fotografam; RAW ligado em 50M volta para 12M sem derrubar; sem FATAL/VerifyError. Não conferido: baixa luz, objeto em movimento, DNG no Lightroom, vídeo.
- Backups: `smali_patches/*.antes_raw50*` (Fx, Raw, Quad, Dev, CamDeviceImpl, PhotoMakerBase — este voltou ao original).

## v0.13-fix343 (31/12/2026) — diagnóstico do 50M sem detalhe (clone sem mudança de código)
- App de teste, mesmo aparelho e cena, nos pacotes `com.samsung.*` e `br.teste.sonda`: **os dois ficam `isSamsungCamera=false`** (3rd party); trocar o nome do pacote não liga o processamento da Samsung.
- JPEG do HAL, detalhe no mesmo trecho (nitidez): 12M ampliado 62, 50M com modo 39 na captura 46, com 39 também na sessão 34. O JPEG de 50M não traz detalhe a mais; o caminho com ganho medido a olho é o RAW de 50 MP revelado por nós.
- Imagem: `05_testes_e_evidencias/zoom4x/50m_jpeg_sonda_12m_cap_sessao.png`. A sonda foi desinstalada.

## v0.13-fix343 (31/12/2026) — botão 12M/50M volta ao Foto (ainda sem ganho de detalhe)
- `Fx.java`: sem RAW, o menu nativo de resolução aparece e a escolha acima de 13 MP passa (`debug.clone.altares=0` volta ao 12 MP fixo; cópia em `smali_patches/Fx.java.antes_altares`). O menu alterna 12M e 50M; 200M não aparece.
- No aparelho: o pedido sai como 8160x6120 (a 0,6x grava 6120x8160; a 35 mm, 4080x5440). Mesma cena a 35 mm: **a 50M saiu mais mole e mais escura que a 12M** (`05_testes_e_evidencias/zoom4x/50m_clone_vs_12m.png`).
- Log: o HAL trata o clone como app de terceiros (`isSamsungCamera=false`, `UNI_SHOOTING_MODE_3RD_PARTY_BYPASS`) e a sessão vai com `shootingmode=1`, captura `SINGLE`.

## v0.13-fix342 (31/12/2026) — sai o 4x/92 mm
- Pedido do Ique: como o 4x não compensa, saiu o passo 4x/92 mm do botão 2x (código da fix338 e a chave `debug.clone.zoom4`). `Fx.java` voltou ao estado anterior; cópia com o 4x em `smali_patches/Fx.java.antes_sem4x`.
- No aparelho: instalado (hash igual), botão 2x tocado duas vezes segue em 2x/46 mm, lentes tocadas, um disparo gravou foto, 0 erros no log.

## v0.13-fix338 (31/12/2026) — RAW de 50 MP no app de teste (clone sem mudança)
- RAW10 **8160x6120** real na principal: câmera 0, `semCreateOutputConfiguration(-1, surface, 0, 0x140002)` + `shootingMode=39` como **parâmetro de sessão** e na captura, prévia junto. O primeiro pedido de cada abertura do app saiu só com 12 MP (4080x3060, passo 5120, dentro do buffer grande); os seguintes, com 50 MP (passo 10240).
- Revelado no PC (`02_codigo_fonte/teste_pacote_samsung/revela.js`): no 4x, o 50 MP fica um pouco acima do 12 MP e claramente abaixo da 3x. Imagem: `05_testes_e_evidencias/zoom4x/4x_raw_12mp_50mp_3x.png`.
- Não medido: se o pacote `com.samsung.*` é necessário; 50 MP com quadros deslocados (super-resolução); baixa luz. App de teste desinstalado.

## v0.13-fix338 (31/12/2026) — 50 e 200 MP no app de teste (clone sem mudança)
- Câmera 0 com `semCreateOutputConfiguration(..., 2)` + `shootingMode=39`: **8160x6120** com prévia; **16320x12240** só com a sessão levando o JPEG (foco e exposição medidos numa sessão de prévia antes). A etiqueta 2050 falha; a câmera 56 recusa as duas.
- Recorte 4x (mesma cena, medida de nitidez): 50 MP 17, 200 MP 18, 3x 70. O 200 MP sem o processamento da Samsung não mostrou mais detalhe que o 50 MP.
- Imagem: `05_testes_e_evidencias/zoom4x/4x_50mp_200mp_3x.png`. Falta: comparar com um 200 MP da câmera original (nó `AiHighRes`, 5 quadros); saber se precisa do pacote Samsung.

## v0.13-fix338 (31/12/2026) — teste do pacote `com.samsung.*` (app à parte, sem mudança no clone)
- Sonda em `02_codigo_fonte/teste_pacote_samsung/`: com pacote `com.samsung.*` a **câmera 56 abre** (focal 6,3 mm, zoom até 8x) e faz 4x na principal. Modo de resolução máxima: só 1920x1080 (sessão recusada).
- Mesma cena, mesmo app: 4x pela 3x (câmera 0) muito mais nítido que o 4x da 56 (Laplaciano 86 x 12). **Renomear não se justifica pelo 4x.**
- Sonda desinstalada depois do teste. Não testado: 200 MP, noite, Retrato original de 2 lentes.

## v0.13-fix341 (31/12/2026) — 4x pela principal: testado e descartado (aparelho voltou à fix338)
- fix339/340: 4x com a sessão presa no sensor 5 — **"Erro na câmera"** ao abrir (10 saídas de vários quadros). Não usar esses APKs.
- fix341: chave de fábrica `zoomLockTrigger=1` — em 4x o sensor ativo passou para o 6 (3x) do mesmo jeito. Não usar.
- Câmera 56 (só principal) exige pacote `com.samsung.*`.
- **Comparação** (dia, mesma cena): 4x pela 3x bem mais nítido que o recorte 2x da principal (variância do Laplaciano 11 x 3). Imagem em `05_testes_e_evidencias/zoom4x/`. 200 MP não testado.

## v0.13-fix338 (31/12/2026) — 4x / 92 mm dentro do botão 2x (Foto, JPG/HEIF)
- Tocar no 2x já escolhido alterna 46 ↔ 92 mm (só no Foto, sem RAW, com Fusion Cam ligado; `debug.clone.zoom4=0` volta).
- **Conferido:** rótulo 2× → 4× → 2×; arquivo em 4x: 4000x3000, 92 mm, focal 7,9 mm (sensor do 3x) com zoom 1,33. Ou seja, **recorte da 3x**, não da principal como o aviso 140 sugeria.
- **Não conferido:** nitidez comparada com um recorte da principal (200 MP).

## v0.13-fix337 (31/12/2026) — Panorâmica lembra a focal de cada lente
- Revisão: a focal escolhida (28 mm, 16 mm etc.) se perdia ao trocar de lente. Agora volta 1,5 s depois da troca. `debug.clone.frontpano=0` não desliga mais a correção da ultra.
- **Conferido:** 1x em 28 mm, 3x, volta ao 1x em 28 mm; 0 erros. o Ique confirmou que os recortes da fix336 funcionam.
- Teste de fumaça do Foto (0,6x a 5x, disparo, frontal) passou na fix336.

## v0.13-fix336 (31/12/2026) — 16 e 18 mm na Panorâmica
- A ultra da Panorâmica passa a abrir pela câmera lógica em qualquer caminho: gancho em `gd/h.D` (`Fx.panoLenteCamera`, só traseira; `debug.clone.panoultra=0` volta). O gancho em `rd/q` (fix335) saiu.
- **Conferido:** na prévia a escala que melhor casa é 1,25 (16 mm) e 1,30 (18 mm), esperado 1,23 e 1,33 (celular em movimento, semelhança baixa); 1x, 2x, 3x, 5x, ultra, frontal e volta sem erro.
- **Não conferido:** arquivo salvo com o recorte.

## v0.13-fix335 (30/12/2026) — Panorâmica: ultra pela câmera lógica (**instalada, NÃO testada**)
- A medição da prévia mostrou que 16/18 mm da fix334 **não mudavam o enquadramento** (o pedido mostrava o zoom, a imagem não). Recorte pelo sensor também não mudou.
- Tentativa: a lente ultra da Panorâmica abre pela câmera lógica (`Fx.panoLenteCamera`, gancho em `rd/q.v`; `debug.clone.panoultra=0` volta).
- Só conferido: compila, hash confere, abre na câmera 0. O celular desconectou antes da medição. **Se a ultra falhar, voltar para a fix334.**

## v0.13-fix334 (30/12/2026) — 16 e 18 mm na Panorâmica; ótica no 5x
- A ultra roda como câmera 2, onde o zoom do app não vale; o recorte vai direto no pedido (`panoFrontAe`). Ótica ligada na traseira principal/tele (`debug.clone.panoois=0` volta).
- **Conferido:** ultra envia 1,0 / 1,23 / 1,33; 5x com ótica ligada; 0 erros. **Não conferido:** arquivo salvo com recorte.
- Frontal: Camera2 declara só estabilização desligada e sem ótica; a chave Samsung `swVideoStabilization=1` chega ao pedido, efeito não comprovado.

## v0.13-fix333 (30/12/2026) — Recortes Fusion na Panorâmica (fix332 e fix333)
- Com o Fusion Cam ligado, tocar de novo na lente escolhida muda a focal também na Panorâmica; vindo de outra lente, o app troca de lente (`Fx.fusaoTap`). `debug.clone.panofusao=0` desliga.
- **Conferido:** 1x envia 1,0 / 1,22 / 1,5; 5x alterna com 10x; trocas 1x, 3x, 0,6x sem erro. **Não conferido:** enquadramento do recorte na ultra-angular e o recorte no arquivo salvo.
- **Estabilização na traseira: sem solução.** Eletrônica do Camera2 modos 1 e 2 derruba a lente principal (`debug.clone.panoeisr`, desligada por padrão). Ótica não conferida.

## v0.13-fix331 (30/12/2026) — Panorâmica não congela mais ao trocar de lente
- Sintoma (Ique): trocar a lente na Panorâmica congelava a imagem. Causa (log): a estabilização eletrônica posta pelo clone (fix221) na traseira fazia o HAL falhar (`eis3_init() failed`) e a câmera caía (erro 4).
- Agora a eletrônica vale só na frontal (`panoFrontAe`). `debug.clone.panoeis=0` desliga tudo.
- **Conferido no aparelho:** 7 trocas seguidas (0,6x, 1x, 2x, 3x, 5x), varredura em 1x salvou o arquivo, frontal abre; 0 erros de câmera.

## v0.13-fix330 (30/12/2026) — Barra de foco/zoom do Macro com uma só regra
- Revisão das mudanças do dia: dois laços disputavam a visibilidade da barra do Macro (podia piscar no disparo). Agora um laço só: some no disparo e com o painel TOM aberto.
- **Conferido no aparelho:** some com o painel aberto e volta ao fechar; 0 FATAL. O disparo com temporizador não foi observado.

## v0.13-fix329 (30/12/2026) — Toque na lente durante a gravação não reabre a câmera (RAW ligado)
- Pelo código: `rawZoomTap` chegava a `rawPhysSelect` (que reabre) sem olhar `recBusy`, diferente dos outros pontos. Agora, gravando, o toque na lente não tem efeito (a câmera segura a lente atual).
- Defeito **não reproduzido** no aparelho (a gravação rápida não inicia por adb). Conferido: fora da gravação, com RAW, a troca de lentes continua; 0 FATAL.

## v0.13-fix328 (30/12/2026) — Remover LUT não apaga mais o backup de outro de mesmo nome
- Revisão: ao remover um LUT, um guardado antes em `luts/removidos` com o mesmo nome era apagado. Agora ganha número (`MeusLuts.livre`).
- PC: `LutGuardaTest` 3/0 (novo, falhou antes). Aparelho: hash confere, abre sem erro; remover não foi exercitado lá.
- Revisão do Timelapse sem achado.

## v0.13-fix327 (30/12/2026) — Voz "gravar" nos outros modos de vídeo; 3ª lente avisa quando parou
- Revisão: "gravar" não fazia nada na gravação dupla, câmera lenta e vídeo retrato (a lista de modos de vídeo da voz estava incompleta; agora usa `Caps.videoMode`, sem o 36).
- Revisão: depois de um erro do codificador da 3ª lente, a gravação seguinte avisava que estava gravando nela; agora avisa que parou (`Simul3.estado`).
- **Só compilado e instalado** (hash confere, abre sem erro). Não testado: exige falar os comandos e provocar erro de codificador. Sem teste de PC (classes Android).
- Achado não comprovado, não mexido: disco cheio durante a Simultânea poderia descartar o temporário da 3ª lente.

## v0.13-fix326 (30/12/2026) — TOM também no Macro
- O Macro roda na sessão Comida (motor 5), que (1) não deixava o motor de cor ser montado e (2) logo depois gravava o filtro dela e `FOOD=0` por cima. `Fx.tomMotor` monta o motor 4 no Macro (sempre, para mudar ao vivo); `Fx.macroComTom` barra `p8/e0.p0` e `hd/d.J1`/`U1` (backups `smali_patches/*antes_tommacro*`). A barra de foco/zoom some enquanto o painel TOM está aberto (`Macro.vigiarPainel`).
- **Conferido no aparelho:** prévia sem tom com o ajuste zerado; muda ao vivo; foto salva com a cor; barra some e volta; Foto normal depois de zerar; 0 FATAL. Sem teste de PC (classes Android). `debug.clone.tommacro=0` tira.
- Depois: toque para focar no Macro mostra o anel, sem erro; TOM na frontal do Foto conferido na prévia (contraste), sem foto.

## v0.13-fix325 (30/12/2026) — Menu TOM: corrigido no Foto, no Vídeo (frontal) e no Timelapse (builds fix322–325)
- Pedido do Ique: TOM em todos os modos. **Achado:** no Foto o ícone e o painel abriam, mas a cor não chegava à prévia (o motor de filtros não era ligado no caminho da prévia). Gancho `Fx.tomMotor` em `androidx/work/impl/e.smali` (backup `smali_patches/androidx_work_impl_e.antes_tomfoto.smali`).
- Vídeo: TOM também não é apagado na frontal. Timelapse: botão novo (`debug.clone.tomtl=0` tira).
- **Conferido no aparelho:** Foto (prévia e HEIC com a cor, zerar volta), Vídeo (prévia e MP4; brilho médio do MP4 igual com e sem TOM), Vídeo frontal (botão aparece), Timelapse (MP4 com a cor); lentes da Foto trocadas sem erro; 0 FATAL. Sem teste de PC (classes Android).
- **Ressalva:** em 4K HDR a prévia fica bem mais clara enquanto o TOM está ligado (na captura de tela); o arquivo não estoura. Vale o Ique olhar na tela.
- **Ficaram sem TOM:** Macro (foto sairia colorida, mas a prévia não mostra e as barras de foco/zoom cobrem o painel; `debug.clone.tommacro=1` só para estudo); Noturno e Panorâmica (o processamento ignora o filtro); Retrato (o filtro de retrato ocupa o mesmo motor); Gravação simultânea e câmera lenta (pipeline próprio/alta taxa, inferido do código, não testado).
- Pro e Vídeo Pro já tinham o TOM da Samsung (não retestados). Não conferido: Foto frontal, 50 MP, Vídeo SDR.

## v0.13-fix321 (30/12/2026) — Vídeo manual respeita o ISO escolhido
- Achado em revisão: só com o ISO manual, o tempo automático passava de um quadro e o app compensava subindo o ISO escolhido (pedia 100, gravava 300). `Limites.isoCortado`: no Vídeo com ISO manual o ISO fica e só o tempo é limitado (a imagem escurece, como no Pro). A prévia da foto continua compensando.
- PC: `IsoVideoTest` 5/0 (novo, falhou antes). Aparelho: hash confere; Vídeo com ISO forçado no piso gravou 1/30 com ISO 12; 0 FATAL.

## v0.13-fix320 (30/12/2026) — "Manter ligada ao reabrir" (Foto em movimento) passa a valer
- Achado em revisão (leitura do código): com o ajuste desligado, a Foto em movimento era desligada ao abrir e religada 0,6 s depois. `Fx.manterAoAbrir` marca que o padrão não deve religar nesta abertura.
- Compilado; sem teste no PC. Conferida na fix321 com a foto em movimento ligada: com o ajuste desligado ficou desligada ao reabrir; com ele ligado voltou a ligar.

## v0.13-fix319 (30/12/2026) — revelação do Noturno não reacende sobre a prévia
- Achado em revisão (leitura do código, não reproduzido): se a camada já tinha sido limpa (erro, vigia), o último quadro a reacendia e ela ficava presa. `Revela.quadro` só congela se o efeito ainda está ativo.
- Sem teste no PC (classe Android). Aparelho: hash confere, um disparo Noturno, revelação rodou e saiu da tela, 0 FATAL. O caso de erro em si não foi provocado.

## v0.13-fix318 (30/12/2026) — "Só JPG" vale mesmo saindo da tela durante a junção
- Achado em revisão: trocar de lente ou sair do painel enquanto o HDR era juntado apagava a escolha "Só JPG" e os DNG ficavam. Nenhuma foto se perdia. `BktFila.desiste` só limpa a série que ainda está copiando.
- PC: `BktFilaTest` 25/0 (4 novos, falharam antes). Aparelho: hash confere; disparo com "Só JPG" e saída 2,5 s depois deixou só o `_HDR.jpg` (4 DNG apagados), 0 FATAL.

## v0.13-fix317 (30/12/2026) — AEB no Pro abre na lente escolhida
- Defeito da fix315 achado em revisão: no Pro o AEB abria sempre na 1x. `Fx.bktLente` passa a usar o comando da câmera (`BktCalc.lenteDoPro`).
- PC: `BktCalcTest` 92/0 (4 novos, falharam antes). Aparelho: hash confere; no Pro o ícone AEB está na barra e o painel abre em 3x, 5x e 0,6x conforme a lente escolhida; 0 FATAL. Teste de fumaça (30/12, 09h): 0,6x, 1x, 3x, 5x e frontal disparam com RAW (DNG+JPG) e sem RAW (HEIC), 0 FATAL/VerifyError/ANR.
- fix316 conferida no aparelho: disparos em 46 mm (DNG, HDR e JPG 2032×1522, focal 46) e 35 mm (2670×2000, focal 35).

## v0.13-fix316 (30/12/2026) — recorte 23/35/46 mm no painel AEB (lente 1x)
- `Bkt.java`: linha "Recorte" (só na lente 1x) e moldura na prévia; o DNG sai com DefaultCrop centrado e focal 35 mm de 35/46; o mosaico continua inteiro. `DngPos.recorta` novo; `FusaoDng` recorta a prévia embutida do HDR. Chave `debug.clone.bktcorte` (0 esconde).
- PC: suíte passou (inclui `RecorteDngTest` 6/6, novo, que falhou antes). Aparelho: instalado (hash confere), painel abre com a linha "Recorte", 0 FATAL/VerifyError. **Falta:** disparar em 35/46 mm (USB desconectou).

## v0.13-fix315 (30/12/2026) — bracketing solto só no Pro
- Vindo do Foto o bracketing sempre junta o HDR e a linha "Juntar HDR" some; no Pro dá para escolher, e o atalho AEB (barra e arrasto) aparece também lá. Chave `debug.clone.bktsolto` (1 = como antes).
- PC: `BktCalcTest` 88/0. Aparelho: foi junto na fix316; **falta** conferir o ícone na barra do Pro.

## v0.13-fix314 (30/12/2026) — Anti-fantasma: cena com muita sombra não derruba mais o meio-tom parado (instalada)

- **Defeito (da fix312, apontado pelo Gemini e reproduzido no PC):** com muita área quase preta, o erro global de exposição era viciado pelo ruído e o meio-tom parado do quadro longo saía descartado (18,8% do quadro no teste).
- **Correção** (`FusaoCalc.regioes`): só célula com sinal acima de max(2%, 3× ruído de leitura) entra na mediana. Antes: `smali_patches/FusaoCalc.java.antes_somapiso`.
- **PC:** `FusaoFantasmaFracoTest` 8/8 (o novo falhava antes); suíte de fusão e bracketing sem falhas. **Aparelho:** hash conferido, abre sem erro fatal; sem disparo novo.
- **Não confirmadas:** as outras duas falhas apontadas (ruído em `text` nos quadros longos; objeto estreito no escuro) não se reproduziram como efeito da fix312. Fica o limite antigo: mudança fraca com ruído alto passa.

## v0.13-fix313 (30/12/2026) — ZSL não aproveita quadro da prévia acima do teto de ISO analógico (instalada)

- **Defeito:** na frontal no escuro (29/12 21:25) a prévia ia a ISO 1599 com teto analógico 406. O RAW só recebe o ganho até o teto, então o quadro valia cerca de −2 EV; a ZSL o tratava como "0 EV" e dispensava os quadros longos (contas conferem: 41 ms × 1599 contra referência de ~38 ms × 404 = +2,1 EV nominal, RAW 1,12x).
- **Correção:** `Bkt.capturar` pula quadro do anel com ISO acima do teto (`BktCalc.anelVale`). Chave: a mesma `debug.clone.zsl`. Antes: `smali_patches/Bkt.java.antes_zslteto`, `BktCalc.java.antes_zslteto`.
- **PC:** `BktCalcTest` 82/0 (3 novos). **Aparelho:** hash conferido, abre, AEB 1x 4/4 + HDR + JPG, ZSL segue entrando de dia, sem erro fatal. A cena escura na frontal **não** foi repetida.
- **fix312 em movimento:** no mesmo disparo havia mão balançando uma garrafa; saíram uma vez só, sem cópias.

## v0.13-fix312 (30/12/2026) — HDR: menos fantasma em coisa de pouco contraste que se move (instalada)

- **Defeito:** a mão em movimento saía em cópias sobrepostas (frontal, 29/12 21:25). Os quadros longos entravam no miolo da mão como se ela estivesse parada: a diferença por ponto ficava abaixo do ruído.
- **Correção** (`FusaoCalc.regioes`): além do teste por ponto, compara a média com sinal de uma vizinhança 48x48 (folga de 5%) e avança a rejeição uma célula. Desconta o erro global de exposição (mediana das células) e tolera textura fina desalinhada; as duas salvaguardas vieram de revisão por dois subagentes, que mostraram até 2,6x mais grão em cena escura parada sem elas. Chave: a mesma `debug.clone.hdrfantasma`. Antes: `smali_patches/FusaoCalc.java.antes_mao`.
- **PC:** `FusaoFantasmaFracoTest` (novo) 7/7 (falhava antes); demais testes de fusão e bracketing sem falhas. Disparos 21:25 refundidos: afastamento da referência na mão 5,0/3,2/4,1% -> 2,9/2,7/2,7%; grão na parede igual. Duas cenas paradas: parte descartada 1,7 -> 1,7% e 3,6 -> 3,9%.
- **Aparelho:** hash conferido; um AEB 1x de dia gravou 4/4 + `_HDR.dng` + JPG, sem erro fatal. Mão em movimento ainda não foi fotografada com a fix312.
- **Limite:** o borrão que já vem no quadro de referência (38 ms na frontal à noite) não é da fusão e continua.
- **Não integrado:** anti-moiré proposto pelo Gemini criou xadrez de pontos claros em área clara de um disparo real.

## v0.13-fix311 (30/12/2026) — Lua do Foto não trava mais fora da câmera principal (fix308 a fix311, instalada e testada)

- Defeito: no escuro, com o ícone de lua aceso, a 0,6x não gravava a foto e o app travava. Sem o desvio de quadro único (fix308, testada e retirada) o **driver de câmera** caía (SIGSEGV).
- Correção: abaixo de 1x e de 3x para cima, o Super Noite vai desligado ao HAL e a lua não aparece; a foto sai normal. Gancho em `yc/q.d(Z)` e `yc/q.A(Z)` (`Fx.noite`, `Fx.superNoite`, `Fx.semLua`; `smali_patches/q.smali`, anterior em `q.antes_lualente.smali`). `debug.clone.lua=1` força o comportamento antigo.
- Teste no S25, cena escura: 1x, 0,6x, 2x, 3x, 5x, 1x e frontal salvaram (7/7), 0 quedas.
- Também testado: sair do AEB durante o disparo (0 s e 0,7 s) mantém os quadros já gravados e o disparo seguinte funciona (4/4).

## v0.13-fix307 (29/12/2026) — Ajustes da revisão do Gemini (fix306 e fix307, instalada e testada)

- `Fx.voltarMacro`: confere se há tela válida antes de sair do estado Macro; sem tela, nada muda.
- `Fx.nightPatch`: a exceção do ícone de lua no Foto fica só para a frontal; as traseiras voltam ao comportamento anterior (a lua não apareceu nelas na cena de teste).
- Teste no S25: gesto e botão saem do Macro para o Foto; traseiras 0,6x/1x/3x/5x salvaram (fix306); frontal 3/3 e traseira 1/1 (fix307); 0 quedas.

## v0.13-fix305 (29/12/2026) — Macro volta ao Foto de verdade; frontal salva com a lua (fix303 a fix305, instalada e testada)

- Sair do Macro (gesto de voltar ou botão `<`): antes o gesto saía do app e o botão deixava a câmera ultrawide com os controles do Macro. Agora a tela reabre limpa no Foto (`Fx.teclaVoltar`, `Fx.voltarMacro`, gancho em `Camera.onKeyUp`; cópia anterior em `smali_patches/Camera.antes_macrovoltar.smali`).
- Frontal com o ícone de lua não salvava foto (desvio para quadro único em `Fx.nightPatch`). A exceção do Noturno agora vale também para o Foto.
- Teste no S25: frontal 2/2, traseiras 0,6x/1x/3x/5x, 0 quedas. `Noite (soma)` (fix296): 5/5 quadros, fusão 3,6 s, JPG 2,8 s.
- Visto uma vez: painel AEB com prévia preta em "Medindo…"; reabrir resolveu. Não reproduzido.

## v0.13-fix302 (29/12/2026) — Revelação do Noturno perto da foto final (fix299 a fix302, instalada)

- Curva de brilho/contraste (`RevelaCalc.paraFinal`, `debug.clone.revelacurva=0` desliga), medida na camada opaca contra a foto da mesma cena; teste `RevelaCurvaTest`.
- No último quadro a camada fica opaca e congela; some 1,2 s depois, sem ficar sobre a prévia. Opacidade sobe até 100% junto com os quadros.
- Medição no S25 (fix301, depois da captura): pretos p5 2 x 3, meios-tons p50 81 x 79, claros p75 96 x 95 (revelação x foto). Calibrada em UMA cena; a matriz de cor do sensor ainda não é usada.

## v0.13-fix298 (29/12/2026) — Revelação para no fim da captura (compilada, AINDA NÃO instalada)

- `Revela.java`: no último quadro da rajada o efeito congela; quadros atrasados são descartados. Falta conferir no aparelho.

## v0.13-fix297 (29/12/2026) — Revelação no Noturno ligada por padrão; ícone de lua de volta

- `debug.clone.revela` passa a valer 1 por padrão. No aparelho, `debug.clone.lua` estava forçada em 0 (por isso o Noturno automático sumiu do Foto) e foi limpa.
- Instalada (hash igual). Lua e revelação ainda sem conferência visual.

## v0.13-fix296 (29/12/2026) — Opção Noite (soma) no bracketing

- Passo EV `Noite (soma)`: todos os quadros na mesma exposição longa (até 0,3 s), somados.
- Revisão: borda repetida no alinhamento e medição que errava 18% entre quadros iguais, corrigidas com testes.
- Instalada; **sem disparo no aparelho ainda**.

## v0.13-fix295 (29/12/2026) — Redução de ruído no _HDR.jpg

- `FusaoSuave`: cor limpa em meia resolução sem atravessar borda de luz ou cor; luminância leve, menor onde há luz. Só no `_HDR.jpg`; o DNG não muda. `debug.clone.hdrsuave=0` desliga.
- Revisão por 2 agentes: detalhe colorido pequeno saía cinza, textura fina alisada e uma só thread; os três corrigidos, com testes.
- 13 testes no PC sem erro. Instalada (hash igual); **sem teste no aparelho** (em uso em outro app).

## v0.13-fix294 (29/12/2026) — Pontos coloridos nas sombras do HDR

- Defeito em um HDR da frontal: pontos coloridos em sombras (também com a curva anterior). Causa: `NoiseProfile` do aparelho traz ruído de leitura 0; o real passava de 8 DN e o anti-fantasma o tomava por movimento, trocando pontos do quadro claro pelo escuro.
- `FusaoCalc.leitura`: mede o ruído nos pontos escuros de cada quadro (limitado pelo que aparece abaixo do preto, para textura não contar).
- No PC, sobre os mesmos quadros: descarte do quadro claro 16,7% → 1,4%, zeros no trecho conferido 261 → 0, pontos sumiram nos recortes. Novo `FusaoSombraTest`; 12 testes sem erro. Revisão por 2 agentes: textura escura contando como ruído e amostragem só de colunas pares, corrigidas.
- Instalada (hash igual). No aparelho (HDR das 21:25, frontal, 4 quadros): sem pontos isolados nas sombras, só grão. Mão em movimento sai em cópias sobrepostas; igual com o código anterior (defeito antigo, pendente).

## v0.13-fix293 (29/12/2026) — Contraste forte no JPG do HDR

- Escolha do Ique sobre o HDR das 21:09 (a curva anterior levantava demais as sombras). `FusaoPrevia`: `sombra` 1.5 → 0.5, `preto` 0 → 0.35. Voltar ao anterior: `debug.clone.hdrsombra=1.5` e `debug.clone.hdrpreto=0`.
- Efeito medido nos testes: pele média 165/134/117 → 153/124/108; pele clara sem mudança; sombra muito escura deixa de ser levantada. Expectativas de `FusaoCorTest`, `FusaoJpgTest` e `FusaoMapaTest` atualizadas.
- 11 testes no PC sem erro. Instalada (hash igual); **sem teste no aparelho** (celular em uso no Lightroom).

## v0.13-fix292 (29/12/2026) — AEB ao arrastar o obturador, NR no XMP e correções da revisão

- Ajuste **Deslizar para baixo** ganhou `Bracketing AEB` (só no Foto; `Gesto.java`, `arrays.xml`). No aparelho: abriu o painel, sem foto; ajuste devolvido a Rajada (ou GIF).
- DNG do HDR leva `ColorNoiseReduction`/`LuminanceSmoothing` no XMP, do perfil de ruído (`FusaoXmp`; `debug.clone.hdrnr=0` desliga). Visto no DNG do aparelho; o efeito no Lightroom não foi conferido.
- Revisão: "Só JPG" passa a valer pelo ajuste do disparo (antes podia apagar DNG de série já na fila); espelho do vídeo só na frontal.
- Lâmpada (aviso 125): ombro logarítmico acima do branco, **desligado** (`debug.clone.hdrlampada=1`): segura a luz, mas muda a cor de laranja estourado (2 testes de cor).
- Testes no PC sem erro; um HDR 4/4 e uma foto por lente sem FATAL.

## v0.13-fix291 (29/12/2026) — DNG da frontal em pé no modo Foto

- Relato (aviso_app_126): RAW da frontal de cabeça para baixo. Causa: `br.clone.Dng` usa `JPEG_ORIENTATION`, que na selfie espelhada vem 90 onde o sensor pede 270 (o AEB calcula sozinho e já gravava 270).
- `DngFocal.orientacao` + `DngFocalCalc.giroDng` (troca 6 por 8 só na frontal com `SAVE_AS_FLIPPED`=1); gancho em `Dng.smali` (backup em `smali_patches`). `GiroDngTest` falhou antes e passa.
- No aparelho: DNG frontal Orientation=8, traseiro=6. Não testado: deitado, selfie sem espelho. Não conferido no Lightroom.

## v0.13-fix290 (29/12/2026) — HDR pode salvar só o JPG

- Painel do AEB: linha **Salvar HDR** (DNG + JPG / Só JPG; vale com Juntar HDR). Só JPG apaga os DNG da série depois do JPG salvo; se o JPG falhar, ficam os DNG.
- No aparelho: um disparo, 4/4, `so JPG, 4 DNG apagados`, único arquivo novo `_HDR.jpg`. Não testado: falha do JPG.
- Noite Max no Foto: `SUPPORT_PHOTO_MAX_NIGHT_SHOT=true` no flags.txt muda a flag (log), mas o botão não apareceu em cena clara; chave removida depois do teste.

## v0.13-fix289 (29/12/2026) — foto em movimento na frontal em pé

- Na fix288 o vídeo da frontal era anexado, mas saía de cabeça para baixo: a selfie salva espelhada mantém o giro de 90° e o vídeo não era espelhado.
- `Espelho.java`/`EspelhoPlano.java` espelham o quadro antes de codificar (só na frontal e com `SAVE_AS_FLIPPED`=1); ganchos em `BeautyPhotoMaker.smali` e `Motion.smali` (backups em `smali_patches`). `EspelhoTest` ok.
- No aparelho: frontal retrato, foto e 1º quadro do vídeo na mesma orientação e lado; traseira anexa vídeo (testada na fix288). Não testado: deitado e selfie sem espelho.

## v0.13-fix288 (29/12/2026) — mapa de tons no DNG (desligado) e foto em movimento na frontal (compilada, NÃO instalada)

- `FusaoMapa.java`: `ProfileGainTableMap` 24x32x513 com o mesmo tom local do JPG; curva de perfil reta, DNG 1.6, XMP sem sombras/realces. `debug.clone.hdrmapa=1` liga (padrão 0: ainda não visto no Lightroom).
- `FusaoMapaTest` 6/0 (DNG e JPG diferem no máximo 0,6 nível no modelo do leitor); `FusaoRawTest` 32/32; demais testes de fusão sem erro.
- `BeautyPhotoMaker.smali`: `Motion.feed` no quadro da prévia da frontal (causa lida no código; a chamar no aparelho). Backup em `smali_patches`.
- No aparelho, para comparar: `DCIM/Camera/MAPA_A_atual.dng`, `MAPA_B_mapa.dng`, `MAPA_C_mapa_curva_proraw.dng` (disparo das 18h31).

## v0.13-fix287 (29/12/2026) — ZSL ligada no HDR; TOM sem barra por cima

- ZSL padrão 2 quadros quando Juntar HDR está ligado (`debug.clone.zsl=-1` desliga; `zslluz=1` volta a exigir o mesmo tempo; `zslmede=1` registra fps). Ruído fica para depois (pedido do Ique).
- Revisão do código: com a fila cheia o `ImageReader` estouraria (`IllegalStateException`) e um quadro do leitor antigo podia entrar no anel. Corrigidos; reserva de espaço soma os quadros do anel.
- `Fx.java`: a barra Pro some com a roda TOM aberta (`debug.clone.tomesconde=0` volta).
- `Fx.java`: LOG com Superestável/Trava de horizonte em teste, `debug.clone.logsuper=1` (desligado; aceitação do HAL desconhecida).
- Aparelho (instalada, hash igual): 3 HDR seguidos e 1 disparo em cada uma das 5 lentes, todos 4/4, sem erro; barra Pro some com o TOM aberto e volta ao fechar. LOG+Superestável: teste não concluído (o LOG estava desligado no Vídeo).

## v0.13-fix286 (29/12/2026) — Captura instantânea (ZSL), desligada por padrão

- `debug.clone.zsl`: -1/ausente desligado (padrão); 0 só mede; N usa até N RAW da prévia no clique. Só com obturador e ISO automáticos.
- Sonda no aparelho: prévia 30 q/s e RAW 12 MP 30 q/s juntos, anel de 4 e 6, térmico 0 em 35 s. RAM dos buffers não aparece no PSS (estimativa: 25 MB por quadro).
- Um quadro da prévia só substitui um disparo se o EV for parecido **e** os guardados somarem pelo menos o mesmo tempo (`BktCalc.semAnel`). Sem isso o grão dobrava (medido: parede 1,0 → 2,0; cadeira 3,3 → 7,7).
- Antes dessa regra: clique livre em 0,30 s contra 0,55 s (3 quadros). Com a regra, na luz desta noite ela não substitui nada: captura normal. Falta medir de dia.
- `BktCalcTest` 77/0. Aparelho: 7/7 salvos com zsl=6; 5 lentes trocadas com zsl=4 sem erro (frontal ~24 q/s).

## v0.13-fix285 (29/12/2026) — HDR no brilho da medição

- Quando o quadro de referência é mais escuro que a medição (3 quadros: −3 EV), `FusaoDng` soma a diferença ao `BaselineExposure` (DNG, prévia e JPG). Os dados fundidos não mudam; referência mais clara não é escurecida. `debug.clone.hdrbrilho=0` volta.
- `FusaoRawTest` 31/31 (1 falha antes); demais testes de fusão sem erro. Aparelho: disparo de 3 quadros com `brilho +2.8 EV`, 3/3 salvos, fusão 3,2 s.
- Atenção: sombras de movimento ficam com grão (vêm do quadro de −3 EV); conferir faixas no Lightroom (BaselineExposure perto de 6).

## v0.13-fix284 (29/12/2026) — sair da tela no meio do disparo avisa o que foi salvo

- `Bkt.fechar()` encerra a série antes de fechar a câmera: aviso de quantos quadros foram salvos, desiste do HDR incompleto e não deixa quadro preso.
- Aparelho: na fix283, HOME no meio de 7 quadros não registrava o fim; na fix284 registrou `fim: salvos 3/7`. Disparo seguinte 7/7 com HDR; sem FATAL. Os quadros que a câmera ainda não entregou continuam perdidos.

## v0.13-fix283 (29/12/2026) — fusão em 4 threads

- `FusaoCalc` (proposta do Gemini, conferida e ajustada): faixas em paralelo, saída bit a bit igual à em série, inclusive o perfil de ruído (`FusaoThreadsTest` 24/0). `debug.clone.hdrthreads=1` volta à série.
- Aparelho, 7 quadros: HDR em 9,4 s com 4 threads e 15,5 s com 1; 7/7 salvos, sem FATAL.

## v0.13-fix282 (29/12/2026) — ventilador rosa e franja verde

- `FusaoCalc`: o peso usa uma claridade única por ponto (a da referência) em vez do valor do próprio ponto. Antes, coisa em movimento sobre céu estourado misturava os quadros em proporção diferente por cor (pás rosadas). `FusaoMovCorTest` 3/0 (2 falhas antes).
- `FusaoJpg`: demosaico com balanço de branco e lente (`debug.clone.hdrfranja=0` volta). Franja verde na borda diagonal do teste: 107 para 31 níveis.
- Todos os testes de fusão sem erro. Aparelho 19h00: instalada (hash igual), 7/7 salvos, HDR em 14,6 s, JPG em 2,3 s, sem FATAL. Lentes não repetidas nesta versão.

## v0.13-fix281 (29/12/2026) — JPG HDR sem halo

- `FusaoJpg`: a vizinhança usa filtro guiado e acompanha os contornos (nuvem, telhado). `debug.clone.hdrhalo=0` volta à média borrada.
- `FusaoPrevia.curvaTratada`: recuo opcional dos realces, `debug.clone.hdrrealce=0.8`. **Desligado**: muda pele clara e nuvem neutra (4 casos do `FusaoCorTest`).
- Testes no PC: `FusaoHaloTest` 5/0 (3 falhas antes), Cor 18, Jpg 22, Raw 29, Ruido 24, Alinha 9, Fantasma 7, Paralelo 10, todos sem erro.
- Ique escolheu a opção 2 (sem halo, realces como antes). Instalada às 18h30, hash igual; disparo de 7 quadros salvo 7/7 (fusão 19,5 s, JPG 1,8 s), 5 lentes no painel sem fechar, sem FATAL.

## v0.13-fix280 (29/12/2026) — JPG e prévia do HDR: matriz de cor da luz certa (pele laranja)

- Causa: `FusaoDng` usava sempre a ForwardMatrix2, que no S25U é a de lâmpada (CalibrationIlluminant2 = 17); na luz do dia o azul da pele quase zerava. O DNG não era afetado (o Lightroom escolhe a matriz).
- `FusaoPrevia.matrizFrente`: mistura as duas pelo inverso da temperatura do AsShotNeutral (norma DNG). `debug.clone.hdrcor=0` volta ao antigo.
- Testes: `FusaoCorTest` 18/0 (2 erros com a regra antiga); Raw 29, Ruido 24, Alinha 9, Fantasma 7, Jpg 22, Paralelo 10. No disparo 162451 refundido no PC a pele foi de RGB 108,63,18 para 110,70,52.
- Aparelho 16h55: 7 quadros, JPG com céu azul e verde naturais. Visto: halo em volta de nuvens/telhado; pico 32 nesta cena.

## v0.13-fix279 (29/12/2026) — DNG HDR: pico por área (faixas resolvidas: Ique conferiu no computador e no celular)

- Defeito (Ique, print do Lightroom no celular, disparo de 7 quadros): faixas magenta e verde nas sombras. Causa provável, reproduzida por simulação em inteiros de 14 bits: pico 64 (reflexos em menos de 0,3% do quadro) gravado como BaselineExposure +6.
- `FusaoCalc`: acima de 8x, só luz que ocupa 0,1% do quadro puxa o pico (`debug.clone.hdrarea`, 0 = antes); reflexos menores estouram.
- PC: `FusaoRuidoTest` +2 casos (falharam antes), 24/24; Raw 29/29, Alinha 9/9, Fantasma 7/7, Jpg 22/0, Cor 14/0, Paralelo 10/0. No disparo real o pico caiu de 64 para 8 e as faixas sumiram na simulação.
- Instalada (SHA-256 conferido). Disparo de 7 quadros no aparelho (16h24): pico 8, HDR DNG+JPG, sem queda. **Falta: o Ique abrir `20261229_HORA_HDR_corrigido.dng` no Lightroom.**
- 29/12 16h30: `br.camera.ultraassistant` desinstalado (usuário 0, dados mantidos; pedido do Ique). Câmera e Configurações abrem sem queda, sem chave alterada; a linha "Abrir o Camera Ultra Assistant" sumiu. Volta: `adb install camera_ultra_assistant_v013_fix109.apk`.

## v0.13-fix278 (29/12/2026) — bracketing: botão livre ao fim da captura, fusão em fila

- `Bkt` + `BktFila` (novo): o botão volta quando os quadros chegam (~0,5 s); DNG, fusão e JPG seguem em segundo plano, uma fusão por vez, até 3 HDR na fila; nomes únicos no mesmo segundo; falha vai também por aviso flutuante. `debug.clone.bktfila=0` volta ao anterior.
- Testes: `BktFilaTest` 21/0. Aparelho (antes das 4 correções da revisão): botão livre em ~0,46 s, 4º toque recusado com 3 na fila, troca de lente no meio sem perda, 4 HDR, sem queda. Versão final, 29/12 16h10: 6 disparos (1x, 3x, um de 7 quadros) = 6 HDR DNG+JPG, botão livre em ~0,2 s, sem queda.

## v0.13-fix277 (29/12/2026) — quadro longo até 0,3 s, +3 EV de verdade e fim das manchas em quem se mexe

- `BktCalc`: obturador automático nunca passa de 0,3 s (o ISO sobe). ISO automático só até o ganho analógico do sensor (acima disso o RAW não muda); o que faltar para o +3 vira tempo, até 0,3 s. Antes, com movimento, 3x e frontal gravavam o "+3" com o mesmo brilho do 0 EV (medido 1,0x) e a 5x com 2,1x.
- `FusaoCalc`: além do pixel a pixel, o quadro sai inteiro da região de 48x48 px em movimento (acaba com os remendos no rosto, reproduzidos no PC com os DNG do disparo).
- Testes: `BktCalcTest` 72/0, `FusaoFantasmaTest` 7/7, fusão/JPG/cor/paralelo sem falhas. Aparelho: 5 lentes, +3 medido 7,8 a 8,1x, sem queda. APK conferido por SHA-256.

## v0.13-fix276 (29/12/2026) — cor do JPG do HDR e primeira aceleração

- **Diretriz (Ique, 29/12):** cor nunca estranha nem forçada (pele, altas luzes, sombras) e acelerações progressivas a cada build.
- **Nuvem creme:** o azul chegava 3% abaixo do neutro, a matriz ampliava e a compressão dos realces deixava creme (243 243 234). Realce quase branco e quase sem cor agora sai neutro (242 242 242).
- **Outros três riscos corrigidos no JPG:** vermelho vivo com R no limite virava branco; alta luz de pele sem estourar chapava; rosto contra o céu ganhava faixa escura (vizinhança agora conta no máximo 2×). A prévia de dentro do DNG não mudou.
- **Velocidade:** JPG revelado em várias threads e Deflate do DNG em 2 threads de fundo. No S25, com 3 quadros sintéticos de 12 MP e rodadas aquecidas: revelação ~1,75 → ~0,8 s; fusão ~5,3 → ~4,4 s.
- **PC:** `FusaoCorTest` 14/14 (novo), `FusaoParaleloTest` 10/10 iguais à versão serial (novo), `FusaoJpgTest` 22/22, fusão 29/29, alinhamento 9/9, fantasma 5/5, ruído 22/22; 21/21 DNG de teste byte a byte iguais aos de antes.
- **Aparelho:** instalada, 5 lentes sem quedas. **Não disparado pelo app** depois da mudança (havia gente no quadro): conferir o `_HDR.jpg` num próximo bracketing.
- Backups `smali_patches/*.antes_cornuvem` e `*.antes_paralelo`. APK `camera_ultra_v013_fix276.apk` (74962822 bytes, SHA-256 `115f02c89b7529c0cb62e54fef08698cba61a3f48bcd7149ace554b51f1461b9`).

---
## v0.13-fix275 (29/12/2026) — "Superestável" passa a ser mantida ao reabrir

- **Defeito:** com "Manter definições > Superestável" ligada, a câmera voltava em estabilização Suave: o `bootStab` forçava Suave em toda abertura.
- **Correção:** `EstabAbre.java` (novo) decide o estado de abertura; com a opção ligada, mantém Superestável ou trava de horizonte; desligada (padrão), nada muda. Backup `smali_patches/Fx.java.antes_estabmanter`.
- **PC:** `EstabAbreTest` 6/6 (antes da correção, 3 falhas).
- **Aparelho:** Superestável mantida após encerrar e reabrir; com a opção desligada abre em Suave; 5 lentes sem quedas. Trava de horizonte só no teste do PC.
- **Também conferido:** "Manter definições > Filtros" mantém o filtro ao reabrir. Ângulo de selfie e zoom em retrato seguem sem teste. "Fotos de alta resolução" não deve ter efeito na Foto, que este app fixa em 12 MP (lido no código, não testado).
- APK `camera_ultra_v013_fix275.apk` (74962822 bytes, SHA-256 `10222ab08aa3c10df97fb51c54703f263dd42aea0e12342a687288cf06a33090`).

---
## v0.13-fix274 (29/12/2026) — JPG do HDR, já com sombras e realces tratados

- **Pedido (Ique):** junto do `_HDR.dng` do bracketing, um JPG pronto para uso.
- **O que faz:** `_HDR.jpg` em tamanho cheio (4064x3044), cores recriadas do mosaico fundido (`FusaoJpg`), sombras levantadas e realces recuados com ganho pela vizinhança, estouro do sensor levado para o branco; EXIF com data, focal, autor e direitos. `debug.clone.hdrjpg=0` desliga. A prévia de dentro do DNG não mudou (mesma assinatura antes e depois).
- **PC:** `FusaoJpgTest` 22/22; fusão 29/29, alinhamento 9/9, fantasma 5/5, ruído 22/22.
- **Aparelho:** 3 quadros, JPG em 1,5 a 2,4 s, 0 quedas; EXIF com tempo, abertura, ISO, focal (e em 35 mm), data, autor e direitos. Na cena externa, 5% mais escuros 21 → 29, meios-tons 66 → 81, área estourada 3,8% → 0,19% (prévia → JPG).
- **Nuvem creme com contorno:** os valores do mosaico mostram que não está saturada (verde 0,29 a 0,41 do máximo); é detalhe que a prévia deixava branco.
- **Não disparado no aparelho:** a última mudança (área realmente saturada sobe até o branco) passou nos testes do PC; a versão instalada abriu e trocou as 5 lentes sem queda.
- **Não é igual** ao render do Lightroom com o ajuste que o DNG leva; não comparei lado a lado.
- APK `camera_ultra_v013_fix274.apk` (74962822 bytes, SHA-256 `0d2f59ce7df4b2044dc5cc4ea3d759e813714b1b6f0e2e1c4129dd06361cce62`).
---
## v0.13-fix273 (29/12/2026) — JPG do RAW também leva autor e direitos

- **Sintoma:** com RAW ligado, o DNG saía com autor e direitos e o JPG do mesmo disparo sem nada (7 de 7 fotos de hoje).
- **Causa:** esse JPG é gravado por `q8/v.run()`, e a chamada da autoria estava só no `PostSavingModuleImageWrite` (foto sem RAW, HEIC).
- **Correção:** `Autor.jpgGravado` chamado em `q8/v.smali` logo depois da gravação, antes de entrar na galeria. Antes: `smali_patches/q8_v.smali.antes_autorraw.smali` e `Autor.java.antes_autorraw`.
- **Aparelho:** RAW ligado, 0,6x, 1x, 3x, 5x e frontal: JPG e DNG com autor e direitos, mapa de ganho do HDR no lugar; galeria com o tamanho certo; HEIC sem RAW continua com autoria; nenhum arquivo `.autor` sobrando; 0 quedas.
- **Também conferido na fix272, sem mudança:** menu TOM no Vídeo, lanterna amarela quando ligada, seletor da Simultânea com "Escolha 2 ou 3 lentes".
- **Conferido depois, sem mudança:** o bracketing só grava DNG (quadros e `_HDR.dng` com autor e direitos); a máscara da cópia em pé/deitada aparece na tela.
- APK `camera_ultra_v013_fix273.apk` (74946438 bytes, SHA-256 `20606b8529aa212085f76be30d7c14f26f09d7645a1fe91e7d2e18cffeb8e393`).

---
## v0.13-fix272 (29/12/2026) — DNG da 0,6x grava 13 mm (dizia 23)

- **Sintoma:** com RAW, a 0,6x gravava `FocalLengthIn35mmFilm = 23` no DNG (focal real 2,2 mm; o JPG dizia 13). No RAW a ultrawide é aberta direto e o zoom 1,0 é o dela; a conta lia como o da principal.
- **Correção:** `DngFocalCalc.zoomNaPrincipal` converte o zoom quando a câmera é a ultrawide física; `DngFocal.captura` usa. Antes: `smali_patches/DngFocal*.java.antes_f35uw`.
- **Teste:** caso de 7 lentes em Java no PC (falhava com 23 e 46; passa com 13 e 26). No aparelho, DNG x JPG: 0,6x 13/13, 1x 23/23, 3x 69/69, 5x 115/115, frontal 35/35; 0 quedas.
- **Também conferido (sem mudança):** guias `Cinema 2,39:1` e `Área segura` (fix169) aparecem na tela; escolha voltou para "Nenhuma".
- **Em aberto:** DNG da frontal diz 35 como o JPG, mas não conferi se o mosaico dela vem recortado.
- APK `camera_ultra_v013_fix272.apk` (74946438 bytes, SHA-256 `52a9ee4e60744b2681e4544591cf9f113a73d4fb2c006b7e7dcf14a7762d874a`).

---
## Medições de 29/12 à tarde na fix270 (sem APK novo)

- **HDR por hardware no Vídeo (aviso_app_108):** o 4K30 HDR **já grava com ganho duplo do sensor** (registro da câmera: `sensorModeIndex 11 Sensor:IDCG_DSG_ADC usecase:Video`; a prévia usa `AEB_IDCG`), sem chave nenhuma.
  `EnableHDRDCGMode`, `EnableSHDR`, `EnableQHDR` e `EnableMFHDR` = 1 nos parâmetros de sessão: aceitas, sem quedas, e **sem ganho mensurável** (sombras, altas luzes e ruído dentro da variação entre as duas referências). Com `EnableSHDR` o modo do sensor foi o mesmo.
  Limites: 1 gravação por chave, cena sem estouro forte; que a HAL tenha lido as chaves não foi confirmado.
- A chave de teste (`debug.clone.hdrhw`, build fix271) foi retirada do código; cópia em `smali_patches/Fx.java.teste_hdrhw`. `camera_ultra_v013_fix271.apk` é só de teste; o instalado é a fix270.
- **Brecha "mudar o obturador e gravar em seguida":** não reproduziu. Toque em 0,2 s e 0,35 s: vídeo inteiro (o app adia o tempo lento). Toque em 0,55 s, durante a reabertura: o toque é ignorado, sem perda. Sem mudança no código.
  A correção sugerida na revisão (tratar tudo fora de `IDLE` como ocupado) não serve: o gravador parado fica em `PREPARED`.

---
## v0.13-fix270 (29/12/2026) — Vídeo com obturador lento não perde mais o final

- **Sintoma:** com a estabilização digital e 1/4 s, faltavam ~5 s de imagem no fim (8 s gravados = 9 quadros; 16 s = 41); o áudio ficava inteiro. Causa provável (análise do Gemini, hipótese): fila de antecipação da estabilização descartada ao parar.
- **Correção:** com obturador manual mais lento que o quadro, a sessão é montada **sem a estabilização digital** (a ótica continua e o ajuste salvo não muda); volta sozinha no automático ou num tempo mais rápido. Trocado durante uma gravação com a digital, o tempo lento só vale depois de parar (aviso na tela), e a diferença vai no ISO. `debug.clone.slowsemestab 0` volta ao anterior.
- **Arquivos:** `Fx.java` (`vdisSessao`, `estabLenta`, `estabLentaConfere`, `estabSegura`; antes: `smali_patches/Fx.java.antes_eislento`) e `x8/r.smali` (gancho logo após `te/c0.x`; antes: `x8_r.smali.antes_eislento.smali`). Também os 2 ajustes da revisão do OpenCode na fix269 (`travaModo`, `tetoObturador`).
- **Revisões:** OpenCode (`conversa_pickle/resposta_04.txt`) e revisores Claude. A primeira versão punha a regra no teste geral, que também alimenta os bloqueios da tela (podia forçar a estabilização para desligada); corrigido antes de fechar.
- **No aparelho:** a 1/4 s com a digital escolhida, 29 quadros em 8 s (4K) e 30 (1080p), até o fim do áudio; automático 242-245 quadros; troca no meio da gravação, 308 quadros em 10,4 s; troca de frontal/traseira, de tamanho e de estabilização com obturador lento; fotos nas 5 câmeras e no 2x; 0 quedas.
- **Não testado:** 120/240 fps, PRO VÍDEO, super estável, e gravação iniciada menos de 1 s depois de mudar o obturador.
- APK `camera_ultra_v013_fix270.apk` (74946438 bytes, SHA-256 `9d037a15c87cbd59429e07ab5d6cf106803bc9bebcb3b8973c7481ca563df112`).

---
## Medições de 29/12 na fix269 (sem APK novo)

- **Vídeo lento x estabilização digital:** com `CLONE_STAB_DIG` e 1/4 s faltam ~5 s de imagem no fim (8 s gravados = 9 quadros; 16 s = 41); com a estabilização desligada saem inteiros (30 e 61). Causa provável (análise do Gemini, hipótese): fila de antecipação do EIS descartada ao parar. **Corrigido na fix270.**
- **RAW a 35 e 46 mm** (só com `debug.clone.rawphys=0`, temporário e já apagado; no padrão o RAW oferece só lentes óticas): o DNG traz o **quadro inteiro de 23 mm** (só o EXIF diz 35/46); o JPG sai recortado. Não há recorte no sensor no RAW.
- **Juntar HDR** com luz forte, 7 quadros, passo 3 EV: 7/7, `_HDR.dng` de 17,5 MB em 11,4 s, 0 quedas. A prévia embutida abre as sombras, mas o céu sai claro demais e o verde amarelado; falta conferir a recuperação no Lightroom.
- Arquivos em `05_testes_e_evidencias/luz_forte_29-12/`.
- Revisão do OpenCode (`conversa_pickle/resposta_03.txt`): sem risco de VerifyError; os 2 ajustes pequenos entraram na fix270.

---
## v0.13-fix269 (29/12/2026) — Vídeo pode ficar à esquerda de Foto (aviso 58)

- **Causa:** o editor de modos da Samsung não dá toque longo em Foto nem em Vídeo (`ld/a.smali`).
- **Mudança:** gancho `Fx.travaModo` libera só o Vídeo; `debug.clone.videomovel=0` trava de novo. Backups `ld_a.smali.antes_videomovel.smali` e `Fx.java.antes_videomovel`.
- **Conferido no aparelho:** Vídeo arrastado para a esquerda de Foto, salvo, mantido ao fechar o app; abre em Foto, o deslizar segue a nova ordem e o botão de gravar aparece no Vídeo. Também dá para tirar o Vídeo da barra: ele abre pela grade do MAIS. Ordem original devolvida. Foto nas 5 câmeras, 0 quedas; SHA-256 `8f88ecd870f8a5bf…dc845d29f` igual no aparelho.
- **Não testado:** gravar um vídeo com a ordem trocada.

---
## v0.13-fix268 (29/12/2026) — Vídeo com obturador lento: o app fechava

APK: `04_apks_e_chave/camera_ultra_v013_fix268.apk` (= `camera_ultra_atual_instalado.apk`, SHA-256 `4628a60404d6d16458034d6bfd745f95773e6164f6e9188a1e87f4b8ee7842b8`). Backups: `smali_patches/i1.smali.antes_slowlista.smali`, `d.smali.antes_slowlista.smali`, `Fx.java.antes_slowlista`.

- **Defeito:** no Vídeo, arrastar o obturador abaixo de 1/30 fechava o app (`IndexOutOfBoundsException`, índice 20 em 20). O dial era montado com a lista longa do Pro, mas vários pontos (inclusive `xd/i.z`) liam a lista curta do Pro Vídeo: o gancho da fix224 cobria só parte deles.
- **Correção:** `te/i1` (`a`, `c`, `d`, `e`) entrega sempre a lista longa com o obturador lento ativo (`Fx.listaLonga`).
- **Dial:** no Vídeo, passa a terminar em 0,5 s (`ge/d.a` → `Fx.tetoObturador`, limite de `debug.clone.slowmaxms`). Antes ia até 50 s, sem entregar.
- **Desligar:** `debug.clone.slowshutter=0`.

**Conferido no aparelho:** arrasto até o fim sem queda; intervalo entre quadros de 500 ms (0,5 s), 250, 125 e 67 ms (1/4, 1/8, 1/15) na 1×, e 125 ms (1/8) na 0,6×, 3×, 5× e frontal, todos em 4K; 1/60 = 33 ms. Fotos em 0,6×, 1×, 3×, 5× e frontal e o dial do Pro de foto (até 50 s) sem queda.

**Observado, não investigado:** em obturador lento a imagem termina antes do áudio (cerca de 5 s a 1/4, 2 s a 1/8, 0,4 s a 1/15). Não testado: velocidades lentas em 4K60 e 1080p.

**Conferências no aparelho na fix268 (sem APK novo):**
- Simultânea: com 1 ou 0 lentes aparece "Escolha 2 ou 3 lentes" e "Pronto" não aplica; com a cópia em pé/deitada a faixa recortada aparece escurecida e sai o arquivo `_B_horizontal` (1920×1080).
- Indicadores na barra: desligar Temporizador, Filtros e Lanterna tira os botões; religados, voltam.
- Predefinições do Pro: salvar, aplicar, renomear e apagar uma predefinição de teste; o botão no Pro depende de "Mostrar predefinições no modo Pro" (desligado, mantido assim).
- Vibrações: com os tipos desligados, 0 vibrações em foto, menu, barra do Pro e gravação (`dumpsys vibrator_manager`); ligados, foto 1, troca de lente 1, barra 2, gravação 2. Não testados: nível e QR. A chave geral ficou desligada, como estava.
- Otimizar zoom digital (fix164): o submenu abre, liga e desliga as duas chaves e guarda ao reabrir. O reforço agiu em HEIF sem RAW a 5× (0,22) e a 10× (0,52; 70–175 ms). Ligar/desligar o RAW devolve o zoom a 1×, e aí o reforço não age (correto). As duas chaves ficaram desligadas, como estavam. Não comparado visualmente; "Processamento da câmera no zoom (IA)" sem teste de efeito.

---

## v0.13-fix267 (29/12/2026) — HDR: ruído informado no DNG e altas luzes muito fortes

APK: `04_apks_e_chave/camera_ultra_v013_fix267.apk` (= `camera_ultra_atual_instalado.apk`). Backups: `smali_patches/FusaoCalc.java.antes_ruido`, `FusaoDng.java.antes_ruido`.

- **`NoiseProfile`:** agora é o ruído medido na fusão (pesos realmente usados), não o do quadro do meio dividido pelo pico, que informava 5 a 7 vezes mais ruído que o real nos testes.
- **Altas luzes:** o teto subiu de 32 para 128 vezes o branco do quadro do meio (`debug.clone.hdrteto`). Cada quadro só registra até onde o seu tempo permite (5 quadros: 64).
- **Escolha do pico refeita:** cada pixel é confirmado pelo quadro seguinte na mesma posição; vale o maior entre os quadros. Corrige: luz na borda descartada, série preta com pico alto, ruído do quadro escuro inflando o pico, reflexo movido escondendo a alta luz. A margem do alinhamento agora é separada em horizontal e vertical.
- **No PC:** `FusaoRuidoTest` 22/22, `FusaoRawTest` 29/29, `FusaoFantasmaTest` 5/5, `FusaoAlinhaTest` 9/9. Três rodadas de revisão independente.
- **No S25 Ultra:** HDR de 7 quadros em 8,1 s e de 3 em 3,5 s; foto em 0,6x, 1x, 3x, 5x e frontal; 0 quedas.
- **Limites conhecidos:** o DNG aceita uma só reta de ruído, ajustada pelas sombras: nas altas luzes informa menos que o real. Em série na mão informa cerca de 2x (o realinhamento suaviza o grão). Padrões finos (persiana) podem ser lidos como movimento no anti-fantasma, com efeito pequeno.
- **Não testado:** Lightroom, inclusive com `BaselineExposure` alto; lâmpada real.
- **Conferido na tela:** a opção das lentes ao vivo (fix265) aparece em Configurações > Modos, desligada.
## v0.13-fix266 (29/12/2026) — HDR: anti-fantasma

APK: `04_apks_e_chave/camera_ultra_v013_fix266.apk` (= `camera_ultra_atual_instalado.apk`).

- **Onde a cena mudou** em relação ao quadro do meio, os outros quadros não entram (`FusaoCalc.java`, máscara 7x7 sobre a diferença em desvios do ruído medido). `debug.clone.hdrfantasma=0` desliga. Backup: `smali_patches/FusaoCalc.java.antes_fantasma`.
- **No PC:** `FusaoFantasmaTest` 5/5 (falhava 2 sem a correção), `FusaoRawTest` 29/29, `FusaoAlinhaTest` 9/9. Na série real de 7 quadros com pessoa se mexendo, o contorno duplo sumiu e o texto do cordão ficou legível; **sobram manchas pequenas no cabelo**.
- **Custo:** cerca de 1 s a mais em 7 quadros; em cena parada muito ruidosa, ruído até 4% maior.
- **No S25 Ultra:** série de 3 quadros juntada em 5,8 s; foto em 0,6x, 1x, 3x, 5x e frontal; 0 quedas.
- **Não testado:** série nova com movimento feita no celular; resultado no Lightroom.
## v0.13-fix265 (29/12/2026) — Lentes ao vivo na Simultânea: ressalvas da revisão

APK: `04_apks_e_chave/camera_ultra_v013_fix265.apk` (= `camera_ultra_atual_instalado.apk`). A `fix264` intermediária barrava em `a9/k.P` (só prepara o gravador, lugar errado, apontado na revisão): **não usar**.

- **Gravar com o par do teste:** barrado no início da gravação (`wc/e.X1` e `id/d.X1`, backups `smali_patches/*.antes_lentesprova.smali`); fecha o seletor e o par volta. `debug.clone.lentesbarra=1` força a barragem (só para teste).
- **Falha na reabertura:** o par volta ao de antes. **Temporizador antigo:** não mexe na troca seguinte.
- **Sair do app com o seletor aberto:** não era defeito; conferido no aparelho, na volta a câmera abre com o par certo.
- **No S25 Ultra, 0 quedas:** barragem forçada (nenhum arquivo, botão continua); gravação normal depois dela (3 arquivos na Simultânea) e no Vídeo (1); seletor abre e fecha voltando ao par; fechar e reabrir em 1 s.
- **Não testado:** o gatilho real com o seletor aberto (voz); o caminho de falha na reabertura; timelapse/câmera lenta com o gancho.
## v0.13-fix263 (29/12/2026) — HDR alinhado e com prévia própria, LUT e microfone no vídeo, lentes ao vivo na Simultânea (teste)

APK: `04_apks_e_chave/camera_ultra_v013_fix263.apk` (= `camera_ultra_atual_instalado.apk`).

- **HDR alinha os quadros** (`FusaoAlinha.java` novo; deslocamento + giro; `debug.clone.hdralinha=0` desliga). Não trata o que se mexe na cena (sai com rastro).
- **Pico pelo topo real da cena** (`FusaoCalc.java`): antes os 5/7 quadros saíam com BaselineExposure até 9. Nos arquivos reais: 3 quadros pico 2, 7 quadros pico 4.
- **DNG com prévia própria** (`FusaoPrevia.java` novo, `FusaoDng.java`, `Bkt.java`): prévia JPEG no IFD0, mosaico em SubIFD, perfil "Camera Ultra HDR" e XMP com sombras +40 e realces −60 (`debug.clone.hdrprevia=0`, `debug.clone.hdrxmp=0`).
- **LUT do menu de formatos** (`Fx.java`, reabre a sessão; `debug.clone.lutreabre`). **Microfone** (`s9/h1.smali`, backup `smali_patches/s9_h1.smali.antes_micdeitado.smali`: ordem do `equals`, que dava NPE).
- **Lentes ao vivo no seletor da Simultânea**, desligado por padrão (Configurações > Modos; `debug.clone.lentesdual`): com o seletor aberto a sessão vira 0,6x + frontal e volta ao fechar. Backups `smali_patches/*.antes_lentesdual`.
- **Testes no PC:** `FusaoRawTest` 29/29, `FusaoAlinhaTest` 9/9.
- **No S25 Ultra, 0 quedas:** HDR de 3 quadros (4,9 s, prévia com cor natural); LUT ligou em LOG; menu do microfone abriu em retrato após mexer no ISO; seletor ao vivo abriu e voltou ao par de antes; foto em 0,6x, 1x, 3x, 5x e frontal.
- **Não testado:** microfone com o aparelho deitado; HDR na mão; HDR de 5/7 no aparelho com o pico novo; perfil no Lightroom; gravar com o LUT; interruptor novo na tela de Configurações.

## v0.13-fix262 (29/12/2026) — Bracketing automático: quadro mais longo pelo movimento

APK: `04_apks_e_chave/camera_ultra_v013_fix262.apk`.

- `BktCalc.java`/`Bkt.java` (backups `smali_patches/*.antes_movimento`): giroscópio + aceleração definem o teto do quadro mais longo (no máximo 1 s; manual acima de 1 s continua valendo); mexendo, sobe o ISO. `debug.clone.tetomov` > 0 fixa o teto em ms.
- `BktCalcTest` 67/67. Aparelho: parado deu teto 1 s; forçado 30 ms subiu o ISO (12/96/768).
## v0.13-fix261 (29/12/2026) — Juntar HDR: casos de borda corrigidos e testados

APK: `04_apks_e_chave/camera_ultra_v013_fix261.apk` (= `camera_ultra_atual_instalado.apk`, hash conferido no aparelho).

- **`Bkt.java`** (backup `smali_patches/Bkt.java.antes_hdrbordas`), depois de revisão de um subagente (4 achados):
  a junção é decidida e roda na thread de gravação (conclui mesmo com o app fora da tela); séries pendentes ficam registradas (disparo novo espera; reabrir não apaga cópias em uso); série abandonada limpa as cópias; contadores ignoram série antiga; a cópia só é feita depois do original salvo; sem espaço, a série sai sem HDR.
- **Testes no S25 Ultra (29/12, 08h07→08h13), 0 quedas:** 1x com 5 quadros (4,2 s; HDR do celular idêntico ao do PC, diferença 0,0) e 7 quadros (5,0 s; pico 513x; 265 MB de PSS depois); sair durante a gravação (HDR saiu); sair no meio da captura (sem HDR, série seguinte ok); 0,6x, 3x, 5x e frontal com 3 quadros (1,4 a 1,7 s).
- **Não testado:** fechar no ✕ e reabrir durante a junção, pouco espaço, aparência dos HDR novos no Lightroom.

## v0.13-fix260 (29/12/2026) — Juntar HDR no bracketing: DNG único de 16 bits em ponto flutuante (instalada; 1 teste)

APK: `04_apks_e_chave/camera_ultra_v013_fix260.apk` (= `camera_ultra_atual_instalado.apk`).

- **`Bkt.java`:** opção `Juntar HDR` (`Não` por padrão, `Sim (tripé)`; `debug.clone.juntahdr` 1 força, 0 desliga). Guarda cópias DNG sem compressão no cache, junta depois de salvar os originais e publica `<série>_HDR.dng`; falha só perde o HDR.
- **`FusaoCalc.java`/`FusaoDng.java`:** movidos de `fusao_raw/` para `jv/cam/src/br/clone/` (teste no PC: 23 de 23). Inclui o peso por ISO e a medida de exposição confiável.
- **Backup:** `02_codigo_fonte/smali_patches/Bkt.java.antes_juntahdr`.
- **Teste no S25 Ultra (29/12 06h37, 1x, 3 quadros, escada automática):** 3 originais + `20261229_HORA_HDR.dng` (14.079.542 bytes) em 3262 ms; exposições medidas 0,123 / 1 / 8,10 (EXIF 0,125 / 1 / 8); 0 quedas.
- **Não testado:** abrir o HDR no Lightroom, comparar com a fusão no PC, 5 e 7 quadros, frontal e outras lentes, sair do app durante a junção. Revisão de código pendente.

## v0.13-fix259 (29/12/2026) — Revisão `fix255–258` (`recado_claude_39`): 2 defeitos corrigidos em `Fx.manterAoAbrir` (instalada e testada)

APK: `04_apks_e_chave/camera_ultra_v013_fix259.apk` = `camera_ultra_atual_instalado.apk` (`74.897.286` bytes, `503 smali`, SHA-256: `A690751732766693A237B3295CDA23B4569C2C205CC3A09E7BE4278CCE0C35F7`, 0 erros).

- **`Fx.java` (1):** em `manterAoAbrir`, antes de desligar `MOTION_PHOTO`, grava `clone_mp_visto="raw"` (não toca `clone_mp_quer`) e chama `qsUpdate("MOTION_PHOTO_SELECT_MENU", 0, false)` na UI, evitando travar `movimentoPadrao` em `"0"`.
- **`Fx.java` (2):** removida a chamada de `proOwner` (que rodava só no 1º pedido Foto/Vídeo e repetia se `proOwner=null`). Agora usa `WeakReference` própria (`manterOwner`) e é chamada em `onActivityCreated` (`savedInstanceState==null`) **e** em `keepSt(st)` (porque `regLife()` é registrado depois da 1ª Activity já criada).
- **Backup:** `02_codigo_fonte/smali_patches/Fx.java.antes_fix259`.
- **Verificação no S25 Ultra (29/12 05h40–05h41, 0 quedas):**
  - Com os 3 switches em `false`: abertura a frio imprimiu **exatamente 3 linhas** (`perfil Noturno -> Padrao`, `RAW -> desligado`, `foto em movimento -> desligada (clone_mp_visto=raw)`); após trocar `VÍDEO → FOTO`, **total continuou `3`** (zero repetições).
  - Devolvidos os 3 switches para `true`: abertura a frio imprimiu **`0` linhas `manter:`**.
  - **Props finais:** `revela=0 | noitetom=0 | noitenitidez=0.3 | dngcomp=1 | reqlog=0`.

## v0.13-fix258 (29/12/2026) — Aviso 65: `"Manter definições"` passo B (3 switches locais: Noite, RAW, Foto em movimento) (instalada e testada)

APK: `04_apks_e_chave/camera_ultra_v013_fix258.apk` (74.897.286 bytes, `build_agy.ps1`, `502 smali`, 0 erros).

- **`UmaTela.java` + `Fx.java` (`manterAoAbrir`, `debug.clone.manter`, padrão `1`):** adicionados 3 switches locais na categoria `"Manter definições"`, todos com padrão **`true`** (preservando 100% do comportamento atual):
  - `clone_manter_noite` (se `false`, volta `clone_noite_perfil` para `"0"` ao abrir nova Activity)
  - `clone_manter_raw` (se `false`, desliga `PICTURE_FORMAT_INDICATOR` ao abrir; **padrão `true` confirmado no cold launch**)
  - `clone_manter_movimento` (se `false`, desliga `MOTION_PHOTO` ao abrir)
- **Backups:** `02_codigo_fonte/smali_patches/{Fx,UmaTela}.java.antes_fix258`.
- **Verificação das 7 chaves nativas (`recado_claude_37`):**
  - `keep_camera_mode`: **testada** (`true` → reabriu em `VÍDEO`; devolvida `false`)
  - `keep_exposure_value`: **testada** (`false` → `EV -0.6` resetou para `±0.0` ao reabrir)
  - `keep_selfie_angle` (`true`), `keep_high_picture_resolution` (`false`), `keep_filters` (`false`), `keep_super_steady` (`false`), `keep_portrait_zoom` (`false`): **não testadas individualmente** (chaves nativas presentes na tela oficial `"Configurações a serem mantidas"`).
- **Verificação `fix258` no S25 Ultra (29/12 05h28, 0 quedas):** `umatela: pronta (101 itens, 59 chaves do provider)`, `revela=0 | noitetom=0 | noitenitidez=0.3 | dngcomp=1`.

## v0.13-fix257 (29/12/2026) — Aviso 65: categoria `"Manter definições"` em `UmaTela.java` (7 chaves nativas Samsung) (instalada e testada)

APK: `04_apks_e_chave/camera_ultra_v013_fix257.apk` (74.897.286 bytes, `build_agy.ps1`, `502 smali`, 0 erros).

- **`UmaTela.java` (`debug.clone.manter`, padrão `1`):** adicionada categoria `"Manter definições"` (`order=775`) expondo as 7 chaves nativas de `settings_to_keep.xml` (`keep_camera_mode`, `keep_exposure_value`, `keep_filters`, `keep_high_picture_resolution`, `keep_selfie_angle`, `keep_portrait_zoom`, `keep_super_steady`).
- **Backup:** `02_codigo_fonte/smali_patches/UmaTela.java.antes_fix257`.
- **Verificação no S25 Ultra (29/12 05h19–05h23, 0 quedas):**
  - `umatela: pronta (98 itens, 59 chaves do provider)`.
  - Valores originais do dono (lidos na tela nativa `"Configurações a serem mantidas"`): `keep_selfie_angle=true`, demais 6 `false`.
  - Efeito real testado: `keep_camera_mode=true` → mudou para `VÍDEO` → `force-stop` → reabriu direto em **`VÍDEO`**; devolvido para **`false`**.
  - **Descoberta para `fix258`:** no cold launch, **`RAW` já vem mantido ligado** (`AEB, bracketing de exposição` apareceu imediatamente) → padrão de `clone_manter_raw` deverá ser **`true`**.
  - `debug.clone.revela=0` mantida.

## v0.13-fix256 (29/12/2026) — Aviso 65: 2 toques no `FOCUS` em `AF` alternam `AF centro ↔ AF múltiplo` + fumaça 5 câmeras + `revela=0` (instalada e testada)

APK: `04_apks_e_chave/camera_ultra_v013_fix256.apk` (74.897.286 bytes, `build_agy.ps1`, `502 smali`, 0 erros).

- **`Fx.java` (`proHookFocusTap`, `debug.clone.foco2t`, padrão `1`):** em `AF` (`manualFocus < 0`), 2 toques no `FOCUS` alternam `AF centro ↔ AF múltiplo` (`focusMenu`/`focusType` + `focusTitle`). Em `MF`, mantém retorno para `AF` via `autoItem(4, root)`. *(Nota: `SUPPORT_OBJECT_TRACKING_AF` está explicitamente `FALSE` em `Fix.smali:593`, então o rastreamento de objeto nativo não foi forçado.)*
- **Backup:** `02_codigo_fonte/smali_patches/Fx.java.antes_fix256`.
- **Verificação no S25 Ultra (29/12 05h10–05h11, 0 quedas):**
  - Double-tap `FOCUS`: `toque duplo no item 4 → foco2t: AF multiplo` → `toque duplo no item 4 → foco2t: AF centro`.
  - **Fumaça nas 5 câmeras:** 4 lentes traseiras (`540, 660, 780, 900` em `y=2292`) + `Frontal` (`1208, 2616`) — **`0 crashes` (`AndroidRuntime:E` vazio)**.
  - **Chaves finais devolvidas:** `debug.clone.revela=0 | noitetom=0 | noitenitidez=0.3 | dngcomp=1`.

## v0.13-fix255 (29/12/2026) — Aviso 65: botão `A` (`left_button`) em MF volta para AF sem fechar o slider + log diagnóstico `travawb` (instalada e testada)

APK: `04_apks_e_chave/camera_ultra_v013_fix255.apk` (74.897.286 bytes, `build_agy.ps1`, `500 smali`, 0 erros).

- **`Fx.java` (`hookFocusAutoBtn`, `debug.clone.focoauto`, padrão `1`):** intercepta o toque em `left_button` do `focus_slider` quando `manualFocus >= 0`, chamando `autoItem(4, root)` sem fechar o slider e atualizando `selected=true` + rótulo (`AF centro` / `AF múltiplo`). Em AF, delega ao listener nativo original.
- **`Fx.java` (`travaBranco`):** 1 linha de log diagnóstica (throttled `2 s`) em `CONTROL_CAPTURE_INTENT_VIDEO_RECORD` (`i=3`).
- **Backup:** `02_codigo_fonte/smali_patches/Fx.java.antes_fix255`.
- **Verificação no S25 Ultra (29/12 04h51–04h52, 0 quedas):**
  - **Traseira (Foto → Pro → FOCUS → MF → toque `A`):** voltou de `MF` (`0.57`, `Manual Foco`, `selected=false`) para **`AF`** (`AF centro`, `Autom. Foco`, `selected=true`), **slider permaneceu aberto**.
  - **Frontal (Foto → Pro → FOCUS → MF → toque `A`):** mesmo resultado perfeito (`AF`, `Autom. Foco`, `selected=true`, `AF centro`, slider aberto).
  - **Vídeo (`travawb`):** `travawb: i=3 prop=1.0 pref=false antes=false -> ignorado` — **sem defeito no código**: a preferência `clone_trava_wb` está `false` no aparelho (por escolha do usuário ou restauração), e `travaBranco` respeitou corretamente.

## v0.13-fix254 (29/12/2026) — Curvas mais flat no Noturno (`aviso_app_88` / `recado_claude_24`) (instalada e medida)

APK: `04_apks_e_chave/camera_ultra_v013_fix254.apk` (74.897.286 bytes, `build_agy.ps1`, `498 smali`, 0 erros).

- **Mudança (`Fx.java`, `noiteTomLut`):**
  - `Noite clara (1)`: `sombra +0,35 → +0,45`, `realce -0,10 → -0,20`, `contraste -0,15 → -0,20`.
  - `Natural (3)`: `sombra +0,25 → +0,35`, `realce -0,10 → -0,18`, `contraste -0,15 → -0,18`.
  - `Contrastado (2)` e `Padrão (0)` inalterados.
- **TDD (`NoiteTomTest.java`):** **`16/16 ok`** (4 tabelas monotônicas, faixa `0..1`, sem inversão de tom):
  - `Padrão`: `0→0,000 · 0,10→0,100 · 0,25→0,250 · 0,50→0,500 · 0,90→0,900 · 1→1,000`
  - `Noite clara`: `0→0,000 · 0,10→0,184 · 0,25→0,349 · 0,50→0,505 · 0,90→0,849 · 1→0,993`
  - `Contrastado`: `0→0,000 · 0,10→0,089 · 0,25→0,231 · 0,50→0,500 · 0,90→0,911 · 1→1,000`
  - `Natural`: `0→0,000 · 0,10→0,167 · 0,25→0,331 · 0,50→0,503 · 0,90→0,855 · 1→0,994`
- **Backups:** `02_codigo_fonte/smali_patches/{Fx,NoiteTomTest}.java.antes_fix254`.
- **Verificação numérica no S25 Ultra (29/12 04h37–04h38, Noturno `1x`, mesma cena, `iso=250`, `t=1/60`, `nitidez=0.3`, 0 quedas):**
  - `Padrão (0)` (`20261229_HORA.heic`): `mean=44,8 | P10=7 P25=15 P50=29 P95=147 P99=221 | c0=1,67% c255=0,16% | σ5/σ10=0,42/0,50 | halo=48,55 (3,06px)`
  - `Natural (3)` (`20261229_HORA.heic`, `162+154 ms`): `mean=57,2 | P10=13 P25=26 P50=47 P95=141 P99=205 | c0=1,18% c255=0,11% | σ5/σ10=0,48/0,58 | halo=40,15 (3,08px)`
  - `Noite clara (1)` (`20261229_HORA.heic`, `143+71 ms`): `mean=60,6 | P10=14 P25=29 P50=52 P95=140 P99=203 | c0=1,31% c255=0,11% | σ5/σ10=0,47/0,58 | halo=39,75 (3,06px)`
  - `debug.clone.noitetom=0` devolvida como padrão.

## v0.13-fix253 (29/12/2026) — Padrão de `debug.clone.noitenitidez` reduzido de `1.2f → 0.3f` (instalada e testada)

APK: `04_apks_e_chave/camera_ultra_v013_fix253.apk` (74.897.286 bytes, `build_agy.ps1`, `498 smali`, 0 erros).

- **Mudança (`Fx.java`, `noiteNitidez`):** padrão de `debug.clone.noitenitidez` reduzido de `1.2f` (padrão antigo) para **`0.3f`** em todos os perfis do Noturno (feedback do dono em `aviso_app_87`).
- **Backup:** `02_codigo_fonte/smali_patches/Fx.java.antes_fix253`.
- **Par comparativo no S25 Ultra (29/12 04h33, Noturno `1x`, 0 quedas):**
  - `nitidez=0.3`: `20261229_HORA.heic` (`1.399.304` bytes, `121 ms`).
  - `nitidez=0`: `20261229_HORA.heic` (`1.328.327` bytes, sem nitidez).
  - Novo padrão `0.3` ativo no aparelho.

## v0.13-fix252 (29/12/2026) — Revisão da `fix246–250` (`recado_claude_20.txt`): `Revela` escala `active/RAW` com zoom + troca segura de `bmpA`/`bmpB` (instalada e testada)

APK: `04_apks_e_chave/camera_ultra_v013_fix252.apk` (74.897.286 bytes, `build_agy.ps1`, `498 smali`, 0 erros).

- **`Revela.java` (a):** removida a trava `cropScale <= 1.001f`, aplicando `min(rawW/actW, rawH/actH)` sempre que `active > RAW` (inclusive com zoom).
- **`Revela.java` (b):** `usarA = !paraA` movido para `mostrar()` (só alterna quando a UI realmente exibe o quadro, nunca sobrescrevendo o bitmap visível durante crossfade).
- **Backup:** `02_codigo_fonte/smali_patches/Revela.java.antes_fix252`.
- **Verificação:** instalada no S25 Ultra sem quedas (`04h30`).

## v0.13-fix251 (29/12/2026) — Seletor nativo **Perfil do Noturno** (`[Padrão | Noite clara | Contrastado | Natural]`) (instalada e testada)

APK: `04_apks_e_chave/camera_ultra_v013_fix251.apk` (74.897.286 bytes, `build_agy.ps1`, `498 smali`, 0 erros).

- **Menu nativo (`UmaTela.java`):** adicionada lista `Perfil do Noturno` (`Fx.CHAVE_NOITE_PERFIL`, padrão `0 = Padrão`) na seção *Fotos*, logo abaixo de `Noturno automático no Foto`.
- **Tabela única (`Fx.java` + `Revela.java`):** compartilhada entre o Y final (`Fx.noiteNitidez`) e a prévia (`RevelaCalc.paraArgb`). `0=Padrão`, `1=Noite clara` (`sombra +0,35, realce -0,10, contraste -0,15`), `2=Contrastado` (`contraste +0,15`), `3=Natural` (`sombra +0,25, realce -0,10, contraste -0,15`). `debug.clone.noitetom` (`1..3`) sobrescreve para teste rápido.
- **TDD (`NoiteTomTest.java`):** **`9/9 ok`**.
- **Backups:** `02_codigo_fonte/smali_patches/{Fx,Revela,UmaTela,NoiteTomTest}.java.antes_fix251`.
- **Verificação no S25 Ultra (29/12 04h27–04h28, Noturno `1x`, 0 quedas):**
  - `Noite clara` (`perfil=1`): `tom perfil=1 (160 ms)` → `nitidez 1.2 (112 ms)`.
  - `Contrastado` (`perfil=2`): `tom perfil=2 (140 ms)` → `nitidez 1.2 (129 ms)`.
  - `Natural` (`perfil=3`): `tom perfil=3 (128 ms)` → `nitidez 1.2 (58 ms)`.
  - `debug.clone.noitetom=0` devolvida como padrão.

## v0.13-fix250 (29/12/2026) — `Revela`: `cSc=0,980` (`4000/4080`) + tabela única `Tom.curva` compartilhada entre Y final e prévia (instalada e testada)

APK: `04_apks_e_chave/camera_ultra_v013_fix250.apk` (74.897.286 bytes, `build_agy.ps1`, `498 smali`, 0 erros).

- **`Revela.java` + `RevelaCalc.java`:** quando `cropScale <= 1,001` e `active > RAW12`, escala por `min(rawW/activeW, rawH/activeH)` = **`4000/4080 = 0,980`** para casar 1:1 com o campo de visão da `SurfaceView`.
- **Tabela única (`Fx.noiteTomLut` / `noiteTomBytes`):** `Tom.curva(x, 0.25f*tf, -0.10f*tf, -0.15f*tf)` (levanta sombras, baixa altas luzes, suaviza contraste) compartilhada entre o Y final (`Fx.noiteNitidez`) e a prévia (`RevelaCalc.paraArgb`) sob a chave única `debug.clone.noitetom` (`0` = Padrão, `1` = Natural; padrão `0`).
- **TDD:** `RevelaCalcTest` **`18/18 ok`**.
- **Backups:** `02_codigo_fonte/smali_patches/{Fx,Revela,RevelaCalc}.java.antes_fix250`.
- **Verificação no S25 Ultra (29/12 04h24, Noturno `1x`, `revela=1`, `noitetom=1`, 0 quedas):**
  - **`cSc=0,980`** (`crop=act=4080×3060`, `sv=0,240 1440×1920 ori=90`).
  - Rajada `20` quadros: pulou ultracurtos `idx=1 (medG=4)` e `idx=2 (medG=12)` vs `base=139`; `q=1→18/20 (alpha=0,19→0,88)`; `wb: src=neutral gR=1,89 gG=1,00 gB=2,23`; vigia escondeu camada; **`noite: tom 1.0 em 4000x3000 (166 ms)`** → **`noite: nitidez 1.2 (97 ms)`**.
  - Dono já aprovou o `noitetom=1` da `fix249` (`"20261229_HORA.heic ficou melhor"`). Chave devolvida para `0` por padrão até definirmos o toggle.

## v0.13-fix249 (29/12/2026) — Curva suave opcional no Noturno (`debug.clone.noitetom`, padrão `0`) + `debug.clone.revelazoom` (instalada e testada)

APK: `04_apks_e_chave/camera_ultra_v013_fix249.apk` (74.897.286 bytes, `build_agy.ps1`, `498 smali`, 0 erros).

- **`Fx.java` (`noiteNitidez`):** adicionada curva LUT só no plano Y (`Tom.curva(i/255f, 0.25f*tf, 0f, -0.15f*tf)`) controlada por `debug.clone.noitetom` (padrão `0`), executada **antes** da nitidez `5×5` e ignorada em `P010`.
- **`Revela.java`:** adicionado multiplicador opcional `debug.clone.revelazoom` (padrão `1.0f`) para ajuste fino do `activeArray/RAW12`.
- **TDD (`NoiteTomTest.java`):** **`5/5 ok`** (`0,10→0,149` · `0,25→0,311` · `0,50→0,506` · `0,90→0,889`).
- **Backups:** `02_codigo_fonte/smali_patches/{Fx,Revela}.java.antes_fix249`.
- **Par comparativo no S25 Ultra (29/12 04h21, Noturno `1x`, 0 quedas):**
  - `noitetom=0`: `20261229_HORA.heic`
  - `noitetom=1`: `20261229_HORA.heic` — logou **`noite: tom 1.0 em 4000x3000 (137 ms)`** seguido de **`noite: nitidez 1.2 em 4000x3000 (84 ms)`**.
  - `debug.clone.noitetom=0` devolvida como padrão.

## v0.13-fix247 (29/12/2026) — `Revela`: suporte a `SCALER_CROP_REGION` relativo a `SENSOR_INFO_ACTIVE_ARRAY_SIZE` (instalada e testada)

APK: `04_apks_e_chave/camera_ultra_v013_fix247.apk` (74.897.286 bytes, `build_agy.ps1`, `498 smali`, 0 erros).

- **Mudança (`Revela.java`):** lê `SCALER_CROP_REGION` do `CaptureResult` e `SENSOR_INFO_ACTIVE_ARRAY_SIZE` da `CameraCharacteristics`, aplicando centro normalizado e `cropScale` na `Matrix` da camada sobreposta. Log inclui `crop`, `act` e `cSc`.
- **Backup:** `02_codigo_fonte/smali_patches/Revela.java.antes_fix247`.
- **Verificação no S25 Ultra (29/12 04h17, Noturno `1x`, `debug.clone.revela=1`, 0 quedas):**
  - `crop=Rect(0, 0 - 4080, 3060) act=Rect(0, 0 - 4080, 3060) cSc=1,000` (atenção: `RAW12` é `4000×3000` dentro do sensor `4080×3060` — diferença de `2%`, explica leve desalinhamento).
  - `idx=1`/`idx=2` ultracurtos pulados, `wb: src=neutral gR=1,88 gG=1,00 gB=2,22`, `q=1→9/11 (alpha=0,23→0,84)`.

## v0.13-fix246 (29/12/2026) — Regressão da `fix243` corrigida (`dispatchTouchEvent`) + melhorias `Revela` (`recado_claude_11.txt`) (instalada e testada)

APK: `04_apks_e_chave/camera_ultra_v013_fix246.apk` (74.897.286 bytes, `build_agy.ps1`, `498 smali`, 0 erros).

- **1. ALTA (`Fx.java` + `ShootingModeListView.smali`) — deslize horizontal restaurado + gesto vertical funcionando:**
  - Removido `setOnTouchListener` (que substituía o `m9/f` da Samsung na `fix243`).
  - Adicionado `dispatchTouchEvent(MotionEvent)Z` em `ShootingModeListView.smali` → `Fx.gestoModoDispatch(View, MotionEvent)` (retorna `0` para repassar horizontal/toque, `1` para cancelar `super` + `requestDisallowIntercept` + consumir ao virar vertical, `2` para consumir; trata `POINTER_DOWN`/`CANCEL` e `debug.clone.gestomodo=0`).
- **2. MÉDIA (`Revela.java`):** reset de `soma`/`quadros` agora usa `idx <= ultimoIdx` (em vez de `idx <= 1`), não descartando o quadro `0`.
- **3. BAIXA (`Revela.java`):** `animando` + `withEndAction` guarda apenas o último quadro pendente durante um crossfade de `650 ms`.
- **Backups:** `02_codigo_fonte/smali_patches/{Fx.java,Revela.java,ShootingModeListView.smali}.antes_fix246`.
- **Verificação no S25 Ultra (29/12 04h08–04h09, 0 quedas):**
  - Horizontal `FOTO → VÍDEO` (`modo 0 → 1`) e `VÍDEO → FOTO` (`modo 1 → 0`) **OK**.
  - Vertical para baixo (`2800 → 2915`): **`gesto modo: barraPro -> false dy=115`**.
  - Vertical para cima (`2915 → 2800`): **`gesto modo: barraPro -> true dy=-115`**.

## v0.13-fix245 (29/12/2026) — `Revela`: brilho fiel (`1.3f`), compressão suave de altas luzes (`> 0,8`) e filtro de quadro ultracurto (instalada e testada)

APK: `04_apks_e_chave/camera_ultra_v013_fix245.apk` (74.897.286 bytes, `build_agy.ps1`, `498 smali`, 0 erros).

- **Mudanças (`RevelaCalc.java` + `Revela.java`, deep-dive dos estudos + feedback visual do dono):**
  - `debug.clone.revelaganho` padrão reduzido de `3.5f → 1.3f` (evita clarear além da foto final).
  - Compressão soft-knee de altas luzes (`comprimirAltas`, curva tipo Bulb do ProShot acima de `0,8`).
  - `ehUltracurto`: ignora quadros ultracurtos (`medG < baseMedG * 0,25`) na média da prévia para não escurecer/piscar o acumulado.
- **TDD (`RevelaCalcTest.java`):** **`18/18 ok`**.
- **Backups:** `02_codigo_fonte/smali_patches/{RevelaCalc,Revela,RevelaCalcTest}.java.antes_fix245`.
- **Verificação no S25 Ultra (29/12 04h05, Noturno `1x`, `debug.clone.revela=1`, 0 quedas):**
  - **`revela: pulou ultracurto idx=1 medG=4 base=142`** e **`idx=2 medG=11 base=142`**!
  - `wb: src=neutral gR=1,92 gG=1,00 gB=2,23 maxRaw=4092` → `gR=1,88 gG=1,00 gB=2,21`.
  - `idx=0 (q=1/11, alpha=0,23)` → `idx=4 (3/11, 0,38)` → `idx=7 (6/11, 0,61)` → `idx=10 (9/11, 0,84)`.

## v0.13-fix244 (29/12/2026) — `Revela`: crossfade suave de dupla camada (`650 ms`) + alinhamento 1:1 com `SurfaceView` e `SENSOR_ORIENTATION` (instalada e testada)

APK: `04_apks_e_chave/camera_ultra_v013_fix244.apk` (74.897.286 bytes, `build_agy.ps1`, `498 smali`, 0 erros).

- **Mudanças (`Revela.java`, feedback visual do dono):**
  - Dupla camada alternada (`bmpA`/`bmpB` em `ivA`/`ivB`) com crossfade de `650 ms` (curva One UI) a cada novo quadro, subindo opacidade continuamente de `0,15 → 0,92` (sem `bringToFront`, mantendo controles sempre por cima).
  - Alinhamento 1:1 com a `SurfaceView` (`iv.setX/Y` + `w/h` idênticos ao `sv`) e uso de `SENSOR_ORIENTATION` real via `CameraCharacteristics`.
- **Backup:** `02_codigo_fonte/smali_patches/Revela.java.antes_fix244`.
- **Verificação no S25 Ultra (29/12 04h01, Noturno `1x`, `debug.clone.revela=1`, 0 quedas):**
  - `revela: cam=0 cfa=2 ori=90 preto=64 branco=1023 faixa=959`
  - `revela wb: src=neutral gR=1,92 gG=1,00 gB=2,23 maxRaw=4092`
  - `idx=0 q=1/12 alpha=0,22 sv=0,240 1440x1920 ori=90` → `idx=3 (0,36)` → `idx=6 (0,57)` → `idx=9 (0,78)`.

## v0.13-fix243 (29/12/2026) — Aviso 65 item 2: gesto vertical na barra de modos para abrir/fechar barra Pro (instalada; refinamento pendente)

APK: `04_apks_e_chave/camera_ultra_v013_fix243.apk` (74.880.902 bytes, `build_agy.ps1`, `498 smali`, 0 erros).

- **Mudança (`Fx.java`, `instalarGestoModo`):** chamada em `proPlace`; anexa `OnTouchListener` (sempre retornando `false` para não bloquear scroll horizontal nem toques) em `shooting_mode_list`. Deslizar para cima abre e para baixo fecha a barra Pro (`debug.clone.gestomodo=0` volta).
- **Backup:** `02_codigo_fonte/smali_patches/Fx.java.antes_fix243`.
- **Verificação no S25 Ultra (29/12 03h59, 0 quedas):** `Success`, `gesto modo: instalado em shooting_mode_list`. No swipe vertical sobre o item `FOTO`, o filho consome o toque antes do `OnTouchListener` do `RecyclerView` — migrar para `OnItemTouchListener` / `dispatchTouchEvent` numa build futura.

## v0.13-fix242 (29/12/2026) — `Revela`: balanço de branco por canal (`SENSOR_NEUTRAL_COLOR_POINT` → `COLOR_CORRECTION_GAINS` → mundo cinza) (instalada e testada)

APK: `04_apks_e_chave/camera_ultra_v013_fix242.apk` (74.880.902 bytes, `build_agy.ps1`, `497 smali`, 0 erros).

- **Balanço de branco por canal (`RevelaCalc.java` + `Revela.java`):** aplicado antes da gama sRGB na ordem: `SENSOR_NEUTRAL_COLOR_POINT` (`g = G/N`) → `COLOR_CORRECTION_GAINS` → fallback `ganhosMundoCinza` (`[1..3]`).
- **TDD (`RevelaCalcTest.java`):** **`15/15 ok`** (inclui `0,53/1/0,67 → R=G=B` e mundo cinza `(86,142,65) → R=G=B`).
- **Backups:** `02_codigo_fonte/smali_patches/{RevelaCalc,Revela,RevelaCalcTest}.java.antes_fix242`.
- **Verificação no S25 Ultra (29/12 03h56, Noturno `1x`, `debug.clone.revela=1`, 0 quedas):**
  - `revela stats: cam=0 esc4=true preto=256 faixa=3836 maxRaw=4092 medRGB=84,141,64`
  - **`revela wb: src=neutral gR=1,91 gG=1,00 gB=2,23`** (→ `160, 141, 143` — neutro, sem esverdeado nem magenta!) e nos quadros seguintes `src=neutral gR=1,88 gG=1,00 gB=2,21`.
  - `idx=0..9`, `q=1→9/12`, `alpha=0.31→0.80`. Chave devolvida para `0` (padrão) até conferência visual do dono.

## v0.13-fix241 (29/12/2026) — `Revela.java`: escala condicional `10→12 bits` em `RAW12` + stats `maxRaw`/`medRGB` (instalada e testada)

APK: `04_apks_e_chave/camera_ultra_v013_fix241.apk` (74.880.902 bytes, `build_agy.ps1`, `497 smali`, 0 erros).

- **Escala condicional (`Revela.java`):** não multiplica fixo — apenas quando `SENSOR_INFO_WHITE_LEVEL <= 1023` no stream `RAW12`, escala `preto *= 4` e `faixa *= 4` (`64/959 → 256/3836`). Loga `maxRaw` e `medRGB` no início da rajada (`requestIndex <= 1`).
- **Backup:** `02_codigo_fonte/smali_patches/Revela.java.antes_fix241`.
- **Verificação no S25 Ultra (29/12 03h52, Noturno `1x`, `debug.clone.revela=1`, 0 quedas):**
  - `revela: cam=0 cfa=2 preto=64 branco=1023 faixa=959`
  - `idx=0`: `esc4=true preto=256 faixa=3836 maxRaw=4092 medRGB=86,142,65` (**confirma exatamente `1023 × 4 = 4092`** e proporção Bayer natural, sem magenta!)
  - `idx=1`: `esc4=true preto=256 faixa=3836 maxRaw=4092 medRGB=2,3,1` (quadro ultracurto de altas luzes)
  - `idx=0..9` (`q=1→9/12`, `alpha=0.31→0.80`). Chave devolvida para `0` (padrão).

## v0.13-fix240 (29/12/2026) — Revisão da `fix238` (`recado_claude_07.txt`): CFA real, camada acima da `SurfaceView`, vigia 3 s, `encerrado` e alocação segura (instalada e testada)

APK: `04_apks_e_chave/camera_ultra_v013_fix240.apk` (74.880.902 bytes, `build_agy.ps1`, `497 smali`, 0 erros).

- **1. ALTA (`RevelaCalc.java` + `Revela.java` + `RevelaCalcTest.java`):** `cfaParaRgb` suportando `RGGB`/`GRBG`/`GBRG`/`BGGR` e leitura de `SENSOR_INFO_COLOR_FILTER_ARRANGEMENT`, `SENSOR_BLACK_LEVEL_PATTERN` e `SENSOR_INFO_WHITE_LEVEL` via `CameraCharacteristics`. **`RevelaCalcTest` `13/13 ok`** (inclui `GBRG`/`GRBG` e cinza neutro).
- **2. MÉDIA (`Revela.java`):** `ImageView` inserida logo acima da `SurfaceView` no pai dela (sem cobrir controles).
- **3. MÉDIA (`Revela.java`):** vigia `postDelayed` de `3 s` rearmado a cada quadro para garantir limpeza mesmo em pausa/cancelamento.
- **4. MÉDIA (`Revela.java`):** flag `encerrado` bloqueia quadros atrasados após `limpar()` até `requestIndex <= 1`; log agora inclui `idx`, `q/tot` e `alpha`.
- **5. BAIXA (`Revela.java`):** `amostra` alocada **antes** de `rentByteBuffer()`, com `try/finally` logo após.
- **Backups:** `02_codigo_fonte/smali_patches/{RevelaCalc,Revela,RevelaCalcTest}.java.antes_fix240`.
- **Verificação no S25 Ultra (29/12 03h47, Noturno `1x`, `debug.clone.revela=1`, 0 quedas):**
  - **Achado importante do sensor:** `revela: cam=0 cfa=2 preto=64 faixa=959` (`cfa=2` = `GBRG`; `CameraCharacteristics` da lógica `0` reporta **10 bits** `64..1023` mesmo com stream `RAW12` — escalar `×4` na `fix241` para não estourar brilho).
  - Quadros: `idx=0 q=1/12` → `idx=1 q=1/12` → `idx=3 q=3/12` → `idx=6 q=6/12` → `idx=9 q=9/12 (alpha=0.80)`.
  - `TOTAL PSS`: `367 MB → 684 MB` (`+317 MB`, mesmo patamar do HAL). Chave devolvida para `0`.

## v0.13-fix239 (29/12/2026) — Lua do Foto (`photo_night_button`) acima do `WB` da barra Pro (instalada e testada)

APK: `04_apks_e_chave/camera_ultra_v013_fix239.apk` (74.880.902 bytes, `build_agy.ps1`, `496 smali`, 0 erros).

- **Correção (`Fx.java`, `posicionarLua`):** chamada em `proPlace`; quando `photo_night_button` (`[1208,1951][1400,2143]`) e `pro_collapsed_item` (`[955,1995][1260,2091]`) estão ambos visíveis em retrato, desloca a lua com `setTranslationY` para `8dp` (`30 px`) acima do topo da barra Pro (`1995 - 30 = 1965`). Chave de desligamento: `debug.clone.luapos=0`.
- **Backup:** `02_codigo_fonte/smali_patches/Fx.java.antes_fix239`.
- **Verificação no S25 Ultra (29/12 03h40, `debug.clone.lua=1`, 0 quedas):**
  - Log: `lua: pos ty=-178.0 proTop=1995 rawBot=2143` (base da lua em `1965`, **30 px** acima do `WB` em `1995`, 0 sobreposição).
  - `debug.clone.lua=0` e `debug.clone.revela=0` mantidas desligadas por padrão.

## v0.13-fix238 (29/12/2026) — Aviso 67: revelação ao vivo no Noturno (`RevelaCalc` + `Revela`, chave `debug.clone.revela=0` padrão) (instalada e testada)

APK: `04_apks_e_chave/camera_ultra_v013_fix238.apk` (74.880.902 bytes, `build_agy.ps1`, `496 smali`, 0 erros).

- **`RevelaCalc.java` (nova, pura) + `RevelaCalcTest.java` (PC TDD `8/8 ok`):** desempacota pares MIPI `RAW12`, subtrai nível de preto (`256`), acumula média RGB (quadrado Bayer `2×2`, `step=8` → `500×375`) e converte para `ARGB_8888` com ganho e gama `1/2,2`.
- **`Revela.java` (nova):** gancho em `ProcessingPhotoMakerBase$MultiPictureCallback` (`onPictureTaken`, `onCaptureAvailable`, `onError`) e `Fx.java` (`limpar()` na troca de modo/Activity nova).
  - Usa `DirectBuffer.rentByteBuffer()` + `duplicate()` + **`finally { returnByteBuffer(orig); }`** (não retém buffer nem altera `position`/`limit`).
  - Acumulação e `Bitmap.setPixels` na `HandlerThread("CloneRevela")`; thread de UI apenas atualiza `ImageView` sem toque (`clickable=false`, `focusable=false`), com rotação traseira/frontal.
  - Desligada por padrão (`debug.clone.revela=0`); qualquer exceção é engolida e registrada.
- **Backups:** `02_codigo_fonte/smali_patches/ProcessingPhotoMakerBase_MultiPictureCallback.smali.antes_fix238` e `Fx.java.antes_fix238`.
- **Verificação no S25 Ultra (29/12 03h37, Noturno `1x`, `debug.clone.revela=1`, 0 quedas):**
  - `noite: tempo 10458 ms, sensor 56`.
  - `revela: quadro 1/12 alpha=0.3109091` → `quadro 4/12 alpha=0.49363637` → `quadro 8/12 alpha=0.73727274`.
  - Memória (`dumpsys meminfo TOTAL PSS`): `372 MB → 617 MB` (`+245 MB` durante o empilhamento HAL; sem `revela` ativo antes: `393 MB → 698 MB`, `+305 MB`).
  - *Achado menor:* `quadro 1/12` apareceu duas vezes (provável `idx <= 1` resetando em `idx=0` e `idx=1`). Falta conferência visual da orientação frontal e comparar HEIC com/sem a chave. Chave devolvida para `0` (padrão).

## v0.13-fix237 (29/12/2026) — Corrida `lentesDentro` × `NoiteSeletor` no Noturno frontal + Etapa 0 no escuro (instalada e testada)

APK: `04_apks_e_evidencias` → `04_apks_e_chave/camera_ultra_v013_fix237.apk` (74.880.902 bytes, `build_agy.ps1`, `490 smali`, 0 erros; mantém `rodaPos`/`rodaZoomNa` da `fix236`).

- **Correção (`Fx.java`, `lentesDentro`):** removido `Caps.appMode == 18` da condição de `ligar` (o Noturno já usa `NoiteSeletor` na borda inferior da prévia, então `zoom_button_list_layout` não deve subir ali).
- **Backup:** `02_codigo_fonte/smali_patches/Fx.java.antes_fix237`.
- **Verificação no S25 Ultra (29/12 03h24, 0 quedas):**
  - Noturno traseira (`modo 18`): `noitesel: pos ty=-290.0 limite=2160 rawBot=2412` (0 `lentes dentro`).
  - Noturno frontal (`cam=1`): `noite: barra cam=1 rotulo=3 fusao=true botoes=1000 1400` (0 `lentes dentro`).
- **Etapa 0 do `PLANO_NOTURNO_2026-12-29.md` (sem build, no escuro, 03h30–03h31):**
  - **Lua no Foto (`debug.clone.lua=1`):** `photo_night_button [1208,1951][1400,2143]` aparece nas 4 lentes (`0,6x=16 mm`, `1x=23 mm`, `3x=69 mm`, `5x/10x=230 mm`), **porém sobrepõe 52 px** a direita do `WB` na barra Pro (`[955,1995][1260,2091]`). Chave devolvida para `0`.
  - **Chegada dos quadros no Noturno `1x` (`SUPER_NIGHT_TRIPOD_MAX` `0x55`, `HEIC_ULTRAHDR`, `4000x3000`, `totalProcessCount=12`):**
    - Anunciado: `10741 ms` (`dynamicShotCaptureDuration`) · Real até `onCaptureAvailable`: **`10227 ms`** (`03:31:22.667 → 03:31:32.894`, erro **0,51 s**).
    - **Os quadros `RAW12` (`stride=6000`) chegam um a um e espaçados** em `MultiPictureCallback.onPictureTaken`: `req 0` (JPEG) `+1,56 s`, `req 1` `+1,56 s`, `req 2` `+0,52 s`, `req 3` `+0,53 s`, `req 4..10` a cada **`1,06 s`**. **Viável para o item #6/#7 (revelação ao vivo, aviso 67)!**
  - **Longa exposição `> 1 s` sem RAW (pós-`fix235`):** após relaunch limpo, arrastar `SPEED` para `30s` disparou `longa sem raw: sessao -> padrao (>1s)`; `SPEED` devolvido para `Autom.`.
  - **ISO no escuro:** Auto já atingiu `ISO 8000` (`1/30s`) na barra Pro.

## v0.13-fix236 (29/12/2026) — Roda de zoom sem degrau de velocidade nos traços grossos (instalada e medida)

A fix235 deixou `y9/g.c` e `d` inversas, mas curvando os **pixels** e não o zoom; o degrau continuava (teste: meio do trecho
1x..2x dava 1,585x, o certo é 1,414x). Agora cada pixel multiplica o zoom pela mesma razão dentro de cada trecho
(`ZoomCalc.posicao`/`zoomNa`, ganchos `Fx.rodaPos`/`rodaZoomNa`, `y9/g.smali`). `ZoomCalcTest` 23/23. Backups `.antes_fix236`.
Chaves: `debug.clone.zoomgeo=0` volta ao linear; `debug.clone.rodalog=1` registra pixel e zoom.
Medido no aparelho (traseira, Foto), % de zoom por pixel: 0,6-1x 0,36 · 1-2x 0,48 · 2-3x 0,57 · 3-5x 0,47 · 5-10x 0,48 ·
10-30x 0,51 · 30-100x 0,45. Lentes traseiras tocadas sem queda; frontal não testada. Sobra a diferença entre trechos (a largura
em pixels de cada um é da tabela da Samsung). APK `04_apks_e_chave/camera_ultra_v013_fix236.apk`.
- **Fumaça completa pós-fix236 (Gemini, 29/12 03h21–03h22, 0 quedas):**
  - **Foto frontal:** `35 mm` → arraste → `25 mm`, `zoom_button_list_layout [0,2172][1440,2412]`, barra Pro `1995..2091` (0 sobreposição).
  - **Vídeo traseira:** `zoom_button_list_layout [0,2172][1440,2412]`, barra Pro `1995..2091` (0 sobreposição).
  - **Noturno traseira:** `noitesel: pos ty=-290.0 limite=2160 rawBot=2412`.
  - **Noturno frontal:** `cam=1`, `botoes=1000 1400`, **achado:** `lentes dentro: ty=-238.0` rodou antes do `NoiteSeletor` aparecer (corrigir na `fix237`: não subir `zoom_button_list_layout` em `Caps.appMode == 18`).
  - **Simultânea (`modo 42`):** `simul3: 3a saida 3840x2160 30 fps HLG -> p6`, `id0`/`id1` ativos, prévia retrato `960x853`, 0 quedas.

## v0.13-fix235 (29/12/2026) — Revisão do Claude (`recado_claude_01.txt`): `y9/g.c` e `d` inversas geométricas, `longaSemRawAtiva`, `UmaTela` leak, `1200→1220` (instalada e testada)

APK: `04_apks_e_chave/camera_ultra_v013_fix235.apk` (74.880.902 bytes, `build_agy.ps1`, `490 smali`, 0 erros).

- **1. ALTA (`y9/g.smali`, `ZoomCalc.java`, `Fx.java`, `ZoomCalcTest.java`) — `c`/`d` exatamente inversas:**
  - Conferido no smali: `y9/g.c(I)I` (`pos → zoom`) já chamava `Fx.rodaTrilho`, mas `y9/g.d(I)I` (`zoom → pos`) ainda era linear.
  - Adicionado `ZoomCalc.trilhoInv(z, z0, z1, span, geo)` e `Fx.rodaTrilhoInv(z, z0, z1, span)`, e ligado em `y9/g.d(I)I` (com `debug.clone.zoomgeo=0` voltando ao linear nas **duas**).
  - TDD: `ZoomCalcTest` `20/20 ok` (round-trip `trilhoInv(trilho(pos))` ±1 em todos os 6 trechos, `geo=true` e `geo=false`).
- **2. MÉDIA (`Fx.java`, `longaSemRawAtiva`):** adicionada limpeza `longaSemRawAtiva = false;` junto de `manualNs = 0;` na troca de modo (`~342`) e em `Activity` nova (`~7138`).
- **3. MÉDIA (`UmaTela.java`, leak):** `INST` alterado de `WeakHashMap<PreferenceScreen, UmaTela>` para `WeakHashMap<PreferenceScreen, WeakReference<UmaTela>>`.
- **4. BAIXA (`Fx.java`, `lerFocal`):** migra `1200 → 1220` automaticamente ao ler (e persiste `"1220"` nas prefs).
- **5. BAIXA (`02_codigo_fonte/smali_patches/`):** sincronizados `p8_p.smali`, `smali_timelapse/a9_k.smali`, `smali_dualrec/fd_k.smali` (e `y9_g.smali`) a partir da `ultra_src`.
- **Backups:** `02_codigo_fonte/smali_patches/{ZoomCalc,Fx,UmaTela,ZoomCalcTest}.java.antes_fix235` e `y9_g.smali.antes_fix235`.
- **Verificação no S25 Ultra (29/12 03h14, 0 quedas):** `Success`, `AndroidRuntime:E`/`FATAL` vazios, `gfxinfo` no arraste `420,2292 → 1150,2292` (`1200 ms`, `geo=1`, `0,27×`): `90` frames, jank `1 (1,11%)`, legacy `5 (5,56%)`, `P50=5 ms`, `P90=9 ms`, `P95=10 ms`, `P99=17 ms`. `lentes dentro` ok (`ty=-238.0` → `ty=0 (barra Pro apareceu)`). *Falta medir zoom passo a passo por pixel arrastado no logcat.*

## v0.13-fix234 (29/12/2026) — `lentesDentro` move container inteiro + protege barra Pro/Noturno; medição A1 (instalada e testada)

APK: `04_apks_e_chave/camera_ultra_v013_fix234.apk` (74.880.902 bytes, `build_agy.ps1`, `490 smali`, 0 erros).

- **Correção (`Fx.java`, `lentesDentro` + `lentesDentroResetSePro`):**
  - Passa a deslocar o container `zoom_button_list_layout` (`#7f0a09cb`) inteiro (fundo `zoom_button_list_background_view` + botões `zoom_button_list` juntos) e reseta qualquer `translationY` antigo na `ZoomLensListView`.
  - Mantém `ty=0` sempre que a barra Pro (`pro_collapsed_item`) ou o seletor `Auto | Máx` do Noturno (`night_select_time_indicator`) estiver visível.
  - Como na abertura a barra Pro apareceu **14 ms depois** de `lentesDentro` (`03:06:54.667` vs `03:06:54.681`), adicionado `lentesDentroResetSePro(decor)` em `proPlace` para devolver imediatamente a pílula a `ty=0`.
- **Backup:** `02_codigo_fonte/smali_patches/Fx.java.antes_fix234`.
- **Verificação no S25 Ultra (29/12 03h08–03h09, `debug.clone.lentesdentro=1`, 0 quedas):**
  - **Traseira:** `zoom_button_list_layout [0,2172][1440,2412]`, `background [413,2224][1028,2360]`, `zoom_button_list [420,2172][1020,2412]`, `pro_collapsed_item [...,1995][...,2091]` — **0 sobreposição**.
  - **Frontal:** `zoom_button_list_layout [0,2172][1440,2412]`, `background [653,2224][788,2360]`, `zoom_button_list [652,2172][788,2412]`, `pro_collapsed_item [...,1995][...,2091]` — **0 sobreposição**.
  - Log: `lentes dentro: ty=-238.0 rawPillBot=2360 target=2122` → `lentes dentro: ty=0 (barra Pro apareceu)`.
  - `debug.clone.lentesdentro=1` mantida ligada no aparelho.
- **Medição A1 (`dumpsys gfxinfo`, arraste `420,2292 → 1150,2292`, `1200 ms`, `trilho=1109`, `tela=1440`, Foto traseira):** registrada em `lista_prioridades_camera_app.md` (item A1). Melhor UI: `zoomgeo=1` + `0,27×` (`2,852×`): `92` frames, jank `1 (1,09%)`, `P50=5 ms`, `P90=8 ms`, `P95=9 ms`, `P99=23 ms`.

## v0.13-fix233 (29/12/2026) — Noturno: `Auto | Máx` (`NoiteSeletor`) reposicionado acima da barra de lentes (instalada e testada)

APK: `04_apks_e_chave/camera_ultra_v013_fix233.apk` (74.880.902 bytes, `build_agy.ps1`, `490 smali`, 0 erros).

- **Causa raiz:** em `shooting_mode_night.xml`, `night_select_time_indicator` é ancorado em `shutter_area_guideline` (`y=2412`), na mesma faixa de `zoom_button_list_layout` (`2172..2412`). Além disso, `NoiteSeletor.java` encolhia a largura do host para `WRAP_CONTENT` e não definia `Gravity.CENTER` para `FrameLayout`.
- **Correção (`NoiteSeletor.java`):** removido o encolhimento de largura do host, adicionado `FrameLayout.LayoutParams(..., Gravity.CENTER)` e criado `posicionar(host)` que aplica `setTranslationY` para posicionar a base da pílula `10dp` acima de `min(zoom_button_list_layout.top, camera_preview.bottom)` em retrato (em paisagem ou com `debug.clone.noitesel=0`, restaura `translationY = 0f`).
- **Backup:** `02_codigo_fonte/smali_patches/NoiteSeletor.java.antes_fix233`.
- **Verificação no S25 Ultra (29/12 02h59, 0 quedas):**
  - `adb install -r camera_ultra_v013_fix233.apk` → `Success`; `AndroidRuntime:E` / `FATAL` vazios.
  - Log real no modo Noturno (`modo do app 18`): `noitesel: pos ty=-290.0 limite=2160 rawBot=2412` (pílula com base em `2122`, `50 px` livre acima de `zoom_button_list_layout` em `2172`).
  - Toques reais confirmados: `noitesel: modo -> AUTO (cam=0)` e `noitesel: modo -> MAX (cam=0)`.

## v0.13-fix232 (29/12/2026) — Aviso 66: pílula de lentes dentro da borda inferior da prévia (instalada e testada — `lentesDentro` desligada por bug de layout)

APK: `04_apks_e_chave/camera_ultra_v013_fix232.apk` (74.880.902 bytes, `build_agy.ps1`, `489 smali`, 0 erros). Inclui `fix230` (`FUSAO[0]` = `{600, 740, 800}`) e `fix231` (`Anim.java`).

- **Pílula das lentes sobre a borda inferior da prévia (`Fx.java`, `lentesDentro`):** alteração 100% em Java, sem tocar em IDs nem na hierarquia dos XMLs Samsung. Em `lenteSelecionada` (`v.post(...)`), desloca a `ZoomLensListView` para cima com `setTranslationY(-shift)` (até `180dp`) para que a base fique `10dp` acima da borda inferior da `SurfaceView` da prévia quando em retrato, fora do Macro, em `Foto` (`0`) ou `Noturno` (`18`) (ou `Vídeo` (`1`) se `debug.clone.lentesdentrovideo=1`). Nos demais casos, restaura `translationY = 0f`.
- **Chave de desligamento:** `debug.clone.lentesdentro=0` volta à posição original da Samsung.
- **Backup:** `02_codigo_fonte/smali_patches/Fx.java.antes_fix232`.
- **Verificação no S25 Ultra (29/12 02h50–02h54, T4, 0 quedas):**
  - `adb install -r camera_ultra_v013_fix232.apk` → `Success`; `AndroidRuntime:E` / `FATAL` vazios em todo o teste.
  - **Bug encontrado em `lentesDentro` (`fix232`):** ela desloca apenas `ZoomLensListView` (`#7f0a09c9`), deixando o fundo da pílula (`zoom_button_list_background_view`, `#7f0a09ca`) parado em `[413,2224][1028,2360]` dentro de `zoom_button_list_layout` (`#7f0a09cb`), e faz os botões subirem para cima da barra Pro (`1995..2091`). Por causa disso, toques em `y=2292` não acertavam os botões. Próxima correção (`fix233`): deslocar o container `zoom_button_list_layout` inteiro (ou respeitar a barra Pro visível). Deixado `debug.clone.lentesdentro=0` no aparelho.
  - **Teste de fumaça da tela Foto (com `debug.clone.lentesdentro=0`) — `fix230` confirmada ao vivo:**
    - `0,6x` (tap 1): `F1.9 · 13 mm | ÓTICO NATIVO`
    - **`0,7x` (tap 2, `740` — `fix230`): `F1.9 · 16 mm | RECORTE ÓTICO`** ✅
    - **`0,8x` (tap 3, `800`): `F1.9 · 18 mm | RECORTE ÓTICO`** ✅
    - `1x`: `F1.7 · 23 mm | ÓTICO NATIVO`
    - `2x`: `F1.7 · 46 mm | RECORTE ÓTICO`
    - `3x`: `F2.4 · 69 mm | ÓTICO NATIVO`
    - `5x` (`x=900`): `F3.4 · 230 mm | RECORTE ÓTICO` (a conferência de `115 mm` no `5x` fica pendente — possível 2º passo/posição)
    - Frontal (abertura inicial): `F2.2 · 35 mm | RECORTE ÓTICO` (`zoom ao abrir: 1400`)
  - **`Anim.java` (`fix231`):** sem erros no logcat durante o teste da Foto (falta conferir visualmente abertura de `SimulSeletor`/`NoiteSeletor`/`Ajustes`).
  - Não publicada no GitHub (conforme pedido).

## v0.13-fix231 (28/12/2026) — Aviso 61: animações suaves (`180–200 ms`, curva One UI) em painéis e menus (compilada, não instalada — `adb offline`)

APK: `04_apks_e_chave/camera_ultra_v013_fix231.apk` (74.864.518 bytes, `build_agy.ps1`, `489 smali`, 0 erros). Inclui a `fix230` (`FUSAO[0]` = `{600, 740, 800}`).

- **Novo `br.clone.Anim` (`Anim.java`):** curva `PathInterpolator(0.22, 0.25, 0, 1)` com `painel()` (`200 ms`, fade + deslocamento `14dp → 0`) e `layout()` (`LayoutTransition` `180 ms` incluindo `CHANGING`). Chave de desligamento: `debug.clone.animsuave=0`.
- **Aplicado em:** `SimulSeletor.java` (`Anim.layout(raiz)` + `Anim.painel(raiz)`), `NoiteSeletor.java` (`Anim.painel(pilula)`) e `Ajustes.java` (`Anim.layout(box)` + `Anim.painel(box)`).
- **Backups:** `02_codigo_fonte/smali_patches/{SimulSeletor,NoiteSeletor,Ajustes}.java.antes_fix231`.
- **Verificação:** compilação e assinatura concluídas. **Não instalada nem testada no aparelho** (`adb devices` continuou `(no serial number) offline`). Não publicada no GitHub (conforme pedido).

## v0.13-fix230 (28/12/2026) — Fusion Cam UW: passo `0,7x` ajustado de `700` para `740` (16 mm) (compilada e assinada; pendente instalar/conferir — `adb offline`)

APK: `04_apks_e_chave/camera_ultra_v013_fix230.apk` (74.864.518 bytes, `build_agy.ps1`, `488 smali`, sem erros).

- **Fusion Cam UW (`Fx.java`):** `FUSAO[0]` alterado de `{600, 700, 800}` para `{600, 740, 800}` (`0,6 × 16/13 = 0,738 → 740`), mirando `16 mm` reais no `LenteInfo` e no EXIF (antes `700` entregava `15 mm`).
- **Backup:** `02_codigo_fonte/smali_patches/Fx.java.antes_fix230`.
- **Verificação:** compilação e assinatura concluídas. **Não instalada nem conferida no aparelho** (incluindo checagem se `0,8x`/`800` dá `18 mm`), pois `adb devices` retornou `(no serial number) offline` (e vazio após `adb reconnect offline`). Não publicada no GitHub (conforme pedido).

## v0.13-fix229 (28/12/2026) — Restauração dos smali `fix214–fix224` (`UmaTela` tudo numa página), `Disparo silencioso` e `28 mm / 30 mm` (`1,22×`) (compilada e instalada)

`camera_ultra_atual_instalado.apk` = `camera_ultra_v013_fix229.apk` (74.864.518 bytes).

- **Restauração completa na árvore `ultra_src`:** reintegrados os 10 `.smali` das `fix214–fix224` que estavam desatualizados na árvore (`sc_p1.smali` com `UmaTela.aplicar`, `vc_j.smali`, `o9_h.smali`, `o9_n.smali`, `cd_a.smali`, `qd_f.smali`, `NightSelectTimeIndicator.smali`, `Caps.smali`, `je_e.smali`, `ProSliderContainerView.smali`), devolvendo a tela única de Configurações (`UmaTela`), `Não perturbe`, `Reforço no zoom`, `TOM` no Foto/Vídeo, `slow shutter`, `Macro` régua, `Noturno Máx` e longa exposição `> 1 s`.
- **Disparo silencioso nas Configurações (`Fx.mudo`, `UmaTela.java`):** adicionada a chave `clone_mudo` ("Disparo silencioso") na seção *Disparo* da `UmaTela`, ligada ao gancho `a8/v.smali`.
- **Ajuste de `28 mm` traseira e `30 mm` frontal (`Fx.java`, `UmaTela.java`, `Ajustes.java`):** passo `1,2x` ajustado de `1200` para `1220` (`1,22×`, `FUSAO` + `FUSAO_FRENTE` + seletores de focal padrão) para fechar em `28 mm` (traseira) e `30 mm` (frontal) no `LenteInfo` e EXIF.

## v0.13-fix228 (28/12/2026) — Roda de zoom mais rápida: `previewZoom` síncrono > 15x, `rodaLimpa` em cache e passada `0,27×` (compilada e instalada)

`camera_ultra_atual_instalado.apk` = `camera_ultra_v013_fix228.apk` (74.864.518 bytes).

- **Redução de latência na imagem acima de 15x (`Fx.previewZoom`):** quando já na thread principal (caso da roda de zoom), escala e recorta a `SurfaceView` imediatamente no mesmo frame em vez de enfileirar via `simulBlurH.post(...)`.
- **Remoção de reflexão por frame (`Fx.rodaLimpa`):** `rodaCaixa` e `rodaBotao` ficam em cache (`WeakReference`), evitando percorrer a árvore de views e chamar `getMethod("getRightButton")` a cada `onPreDraw`.
- **Passada ainda mais curta (`ZoomCalc.ganho`, `ZoomCalcTest.java`):** reduzido de `0,35×` para `0,27×` da largura da tela (teto `9×`), para cobrir de `0,6x` a `100x` com menos movimento de dedo.
- **Testes:** `ZoomCalcTest` `19/19 ok` no PC; `build_agy.ps1` `488 smali` sem erros. Falta conferir no S25 Ultra.
- **Backups:** `02_codigo_fonte/smali_patches/{ZoomCalc.java,Fx.java}.antes_fix228`.

## v0.13-fix227 (28/12/2026) — Roda de zoom: passada única curta (0,35× da tela) + `crossfade=0` e `zoomrampa=0` por padrão (compilada e instalada)

`camera_ultra_atual_instalado.apk` = `camera_ultra_v013_fix227.apk` (74.864.518 bytes).

- **Arraste mais curto de 0,6x a 100x (`ZoomCalc.java`, `ZoomCalcTest.java`):** `ZoomCalc.ganho()` reduzido de `0,53×` para `0,35×` da largura da tela (teto `7×`), fazendo o ganho subir de `~1,45×` para `~2,20×` na tela de `1440 px` para ir de `0,6x` a `100x` numa única passada curta de dedo.
- **Padrões de fluidez validados no aparelho (`Cruzar.java`, `Fx.java`):** `debug.clone.crossfade` alterado para padrão `0` (removendo o véu de `PixelCopy` que congelava a prévia por `500–983 ms` nos logs) e `debug.clone.zoomrampa` alterado para padrão `0` (1:1 direto no dedo), mantendo `debug.clone.zoomgeo=1` da `fix225`.
- **Testes:** `ZoomCalcTest` `19/19 ok` no PC; `build_agy.ps1` `488 smali` sem erros. Falta conferir o arraste curto de `0,6x → 100x` no S25 Ultra.
- **Backups:** `02_codigo_fonte/smali_patches/{ZoomCalc.java,Cruzar.java,Fx.java}.antes_fix227`.

## v0.13-fix226 (28/12/2026) — Crossfade do zoom sem travar a thread da UI (`Cruzar.java`) (compilada e instalada; aguardando teste no aparelho)

`camera_ultra_atual_instalado.apk` = `camera_ultra_v013_fix226.apk` (74.864.518 bytes).

- **Remoção de gargalos na thread principal durante troca de lente (`Cruzar.java`):**
  1. Removido o desenho em software de 5 passes (`desfoqueRadial` via `Canvas` em bitmap grande) no início de `sumir()`, mantendo apenas o `RenderEffect.createBlurEffect` acelerado por GPU já aplicado na animação.
  2. Movidos `Bitmap.createScaledBitmap` e `cinza()` para a thread de fundo (`fundo()`), tirando processamento de CPU da UI thread (`conta` antes levava até 51 ms na thread principal).
  3. Reduzido `debug.clone.crossres` padrão de `75%` para `35%` (4,5× menos pixels copiados por frame no `PixelCopy`).
- **Backup:** `02_codigo_fonte/smali_patches/Cruzar.java.antes_fix226`.

## v0.13-fix225 (28/12/2026) — Roda de zoom: interpolação geométrica entre traços grossos (compilada e instalada; aguardando teste tátil)

`camera_ultra_atual_instalado.apk` = `camera_ultra_v013_fix225.apk` (74.864.518 bytes).

- **Roda de zoom contínua nos traços brancos grossos (item A1 / `y9/g.smali`, `ZoomCalc.java`, `Fx.java`, `ZoomCalcTest.java`):** `y9/g.d(int)` antes fazia interpolação linear reta entre cada par de nós do `SparseIntArray`, mudando a inclinação de zoom/pixel bruscamente ao cruzar cada traço grosso. Substituído por `Fx.rodaTrilho(pos, span, z0, z1)` → `ZoomCalc.trilho(..., geo=true)` usando curva geométrica (`ZoomCalc.rampa`) dentro de cada segmento (cravando exatamente os mesmos valores nos nós sem degrau de velocidade; `debug.clone.zoomgeo=0` volta ao linear).
- **Testes:** `ZoomCalcTest` `19/19 ok` no PC; `build_agy.ps1` `488 smali` sem erros. Falta conferir o arraste contínuo e a sensação tátil nos traços grossos no S25 Ultra.
- **Backups:** `02_codigo_fonte/smali_patches/{y9_g.smali.antes_fix225.smali,ZoomCalc.java.antes_fix225,Fx.java.antes_fix225}` e `y9_g.smali`.

## v0.13-fix224 (28/12/2026) — Vídeo: fix crash do slow shutter na barra Pro + pico de foco/LUT/TOM conferidos; Panorâmica frontal com `swVideoStabilization` (instalada e conferida)

`camera_ultra_atual_instalado.apk` = `camera_ultra_v013_fix224.apk` (sha256 `a6bde08aa7a32a00…`), 0 quedas.

- **Vídeo — correção do crash no seletor de velocidade com slow shutter (`Fx.java`, `je/e.smali`, `ProSliderContainerView.smali`):** encontrado no teste real da `fix223` um `IndexOutOfBoundsException: Index 20 out of bounds for length 20` em `je.e.i()` ao abrir o slider no Vídeo com `slowshutter=1` (porque `n2.j()` e `ProSliderContainerView.t` passavam `true`, usando a lista `PRO_VIDEO` de 20 itens enquanto o slider usava `PRO` de 39 itens). Corrigido `Fx.proVideoLista(boolean)` (`Caps.appMode == 1 ? !slowShutterAtivo() : proVideo`) e adicionados hooks em `je/e.smali:i()` e `ProSliderContainerView.smali`. **Conferido no aparelho:** abertura de `SPEED` no Vídeo passando pelo índice 20 (`obturador 20 = 1/30`), 0 quedas.
- **Vídeo — conferências no S25 Ultra:**
  - **Pico de foco** no foco manual do Vídeo: confirmado ao vivo (`manual: foco=2376`, `monitor: na tela, previa 2560x1440 em FrameLayout`).
  - **TOM** na traseira do Vídeo em 4K HDR: confirmado abrindo painel (`Tom da cor` → `dialer_title = Matiz`), 0 quedas.
  - **LUT dentro do painel Formato** com `LOG` ativo: confirmado ao vivo (`LOG=[963,855][1171,975]`, `formato: cor -> LOG no modo 1`, `LUT=[1179,855][1387,975]`), 0 quedas.
- **Panorâmica frontal — estabilização via `swVideoStabilization` (`Fx.java`):** quando `panoStabCaps` retorna `eis=0` (caso da frontal `cam=1`), `panoFrontAe` envia `SemCaptureRequest.t0` (`samsung.android.control.swVideoStabilization = 1`) protegido por `try/catch` (`debug.clone.panoeis=0` desliga).
- **Backups:** `02_codigo_fonte/smali_patches/{Fx.java,je_e.smali,ProSliderContainerView.smali}.antes_fix224`.

## v0.13-fix223 (28/12/2026) — Foto: longa exposição > 1 s sem RAW funcionando de verdade (EXIF 8,0 s verificado) e ícone Formato estável na Simultânea (instalada e conferida)

`camera_ultra_atual_instalado.apk` = `camera_ultra_v013_fix223.apk` (sha256 `d34ab6ef51f012b7…`), 0 quedas.

- **Foto — longa exposição `> 1 s` sem RAW liberada de verdade (`Fx.java`, `Caps.smali`):** descoberta a causa-raiz do teto de `1 s` medido na `fix222` — na sessão `HAL mode 1` (Foto Samsung HDR/MFNR), o HAL ignora `SENSOR_EXPOSURE_TIME > 1 s` e devolve um quadro da prévia/ZSL. Agora, ao escolher obturador `> 1 s` no Foto traseiro sem RAW (`Fx.longaSemRaw()`, debounce `450 ms`), a câmera reabre a sessão em modo Camera2 padrão (`Caps.halPro(1) → 0`, `Caps.plain = true`), `rawPhysZero` também limpa `dynamicshot` em `fotoLonga()`, `previaMax()` e `antesDoPedido()` mantêm a prévia fluida (`66 ms`) sem espera ZSL de 8 s, e ao voltar para `≤ 1 s` / `AUTO` reabre de volta para a sessão Foto normal (`debug.clone.longasemraw=0` desliga). **Conferido no S25 Ultra com foto real sem RAW (`20261228_HORA.heic`):** `longa sem raw: sessao -> padrao (>1s)`, `manual: foto 8000.0 ms iso 13`, `timerexp: iniciado 8000 ms`, **EXIF medido `ExposureTime = 800/100 (8,0000 s)` e `ISO = 14`**, retorno ao `AUTO` (`longa sem raw: sessao -> normal`), 0 quedas.
- **Simultânea — botão Formato sem piscar (`Fx.java`):** `simulFormato` não sobrescreve mais o ícone com `simulRotulo` quando `FormatoBotao` (`debug.clone.formatobotao`) está ativo, mantendo `"4K 30 / HDR|LOG"` estável na barra superior.
- **Backups:** `02_codigo_fonte/smali_patches/{Fx.java,Caps.smali}.antes_fix223`.

## v0.13-fix222 (28/12/2026) — Aviso 71 (desfoque radial na troca de lentes), EIS na Panorâmica traseira e resiliência da 3ª lente (instalada e conferida)

`camera_ultra_atual_instalado.apk` = `camera_ultra_v013_fix222.apk` (sha256 `a0f43e6d9c565317…`), 0 quedas.

- **Aviso 71 — leve desfoque radial na troca de lentes (`Cruzar.java`):** durante o sumiço do crossfade (~110 ms), aplica um desfoque radial concêntrico de 4 passos (`desfoqueRadial`) combinado com leve `RenderEffect.createBlurEffect` na GPU pulsando em `sin(π·t)` para disfarçar o engasgo/salto entre lentes (`debug.clone.desfoqueradial=0` desliga; padrão `1`). **Conferido no aparelho:** trocas `0,6x → 1x → 3x → 5x → 1x` (`crossfade 2->5`, `5->6`, `6->7`, `7->5`), 0 quedas.
- **Panorâmica — estabilização traseira (`Fx.java`):** `panoFrontAe` agora aplica `CONTROL_VIDEO_STABILIZATION_MODE = cap[0]` (`2 = PREVIEW_STABILIZATION`) também na traseira (`cam=0`/`cam=2`, onde medimos `eis=2 ois=0`) além de OIS quando suportado (`debug.clone.panoeis=0` volta). *(Na frontal `cam=1`, Camera2 reporta `eis=0 ois=0`; falta investigar estabilização por software na frontal.)*
- **Simultânea — 3ª lente resiliente (`Simul3.java`):** `prevRecusada` é zerado ao sair do modo 42, evitando que uma recusa transitória bloqueie a prévia da 3ª lente até reiniciar o app.
- **Medição real no S25 Ultra — longa exposição 4 s sem RAW (`20261228_HORA.heic`):** `stillApply` enviou `4000 ms`, `DS_CONDITION=0`, `DS_EXTRA_INFO=0`, `CONTROL_ENABLE_ZSL=FALSE`, `SENSOR_FRAME_DURATION=4033 ms` e `timerexp: iniciado 4000 ms`, porém o arquivo gravado saiu com `EXIF ExposureTime = 2499/2500 (0.9996 s)` e `ISO = 100` — comprovando que o HAL da Samsung trava `SENSOR_EXPOSURE_TIME <= 1 s` enquanto a sessão está em `shootingMode=0` (Photo normal) sem RAW (precisa investigar troca de `shootingMode` / modo Pro para >1 s sem RAW).
- **Backups:** `02_codigo_fonte/smali_patches/{Fx,Cruzar,Simul3}.java.antes_fix222`.

## v0.13-fix221 (28/12/2026) — Macro com régua contínua de zoom (2×–4×), pílula Auto/Máx imediata no Noturno e estabilização na Panorâmica (instalada e conferida)

`camera_ultra_atual_instalado.apk` = `camera_ultra_v013_fix221.apk` (sha256 `0df2726d51c73da5…`), 0 quedas.

- **Macro — régua contínua de zoom (`Macro.java`, Aviso 49 + 28/12):** os botões numéricos `2.5x`/`3x` do `ZoomLensListView` são ocultados dentro do Macro (`barraZoom`, restaurados ao sair; `debug.clone.macroregua=0` volta) e substituídos por uma régua contínua `− [===o===] +` de `2,0×` a `4,0×` (iniciando em `2,5×`), com rótulo amarelo (`2,5×`, `3,2×`…) visível somente enquanto arrasta. **Conferido no aparelho:** `Macro zoom_lens_text_button_main count = 0`, régua `− | Zoom Macro | +`, `Foco manual`, `Lanterna desligada`, `< MACRO`; ao tocar em `Voltar`, retorna ao `FOTO` com os botões de zoom de volta (`zoom 1500`) e barra de modos centralizada em `FOTO`.
- **Noturno — pílula própria Auto/Máx imediata (`NoiteSeletor.java`, `NightSelectTimeIndicator.smali`, `qd/f.smali`):** adicionado hook em `NightSelectTimeIndicator.g()` (`NoiteSeletor.garantir`) para exibir a pílula própria logo na entrada do Noturno, e `Fx.noiteMaxFrente` em `qd/f.smali` linha 2973 para preservar a escolha `Máx` também na câmera frontal.
- **Panorâmica — estabilização (`Fx.java`):** adicionado `panoStabCaps` / `panoFrontAe` (`debug.clone.panoeis=0` volta). **Medido no aparelho (S25 Ultra):** `cam=0` (traseira) e `cam=2` (UW) suportam `eis=2` (`PREVIEW_STABILIZATION`, `ois=0` na lógica), enquanto `cam=1` (frontal) reporta `eis=0 ois=0` na API Camera2 padrão (na próxima versão aplicar `eis=2` na traseira e investigar `samsung.android.control.swVideoStabilization` na frontal).
- **Backups:** `02_codigo_fonte/smali_patches/{Fx,Macro,NoiteSeletor}.java.antes_fix221`, `{qd_f,NightSelectTimeIndicator}.smali.antes_fix221`.

## v0.13-fix220 (28/12/2026) — Saída do Macro pelo `<`, Noturno Máximo na frontal + seletor próprio Auto/Máx, ISO manual até 8000 e longa exposição >1 s sem RAW (instalada e conferida)

`camera_ultra_atual_instalado.apk` = `camera_ultra_v013_fix220.apk` (sha256 `012943c4e5cf1e44…`), 0 quedas.

- **Macro — botão `<` (`Voltar`) saindo para o Foto (`o9/h.smali`, `Fx.voltarMacro`):** corrige o botão Voltar da barra inferior do Macro (que não saía porque `o9/h.g()` via `MODE=0`), fechando o Macro, restaurando a barra de modos e reabrindo o Foto normal. **Conferido no aparelho:** `macro: saiu pelo botao Voltar -> Foto`, `macro: zoom 1500`.
- **Noturno — opção `Máximo` na câmera frontal + seletor próprio (`NoiteSeletor.java` novo, `qd/f.smali`, `NightSelectTimeIndicator.smali`):** `Fx.noiteMaxFrente` libera `NightSelectTimeIndicator` nos dois desvios de câmera frontal de `qd/f.smali` (`debug.clone.noitemaxfrente=0` volta); `NoiteSeletor` substitui o seletor nativo por uma pílula segmentada de 1 toque `[ Auto | Máx ]` em vidro escuro com destaque amarelo (`debug.clone.noitesel=0` volta).
- **Foto — ISO manual até 8000 (`IsoDial.java`, `Fx.java`):** `IsoDial.teto` libera o seletor manual até `8000` na traseira do Foto com e sem RAW (`debug.clone.iso8000=0` volta); `aplicarIso` complementa com `CONTROL_POST_RAW_SENSITIVITY_BOOST`. **Conferido no aparelho:** `iso: teto 8000 (camera 0 modo 0)` e `iso: faixa refeita (..., teto 8000)`; **medição real no S25 Ultra:** `CONTROL_POST_RAW_SENSITIVITY_BOOST_RANGE` é `[100, 100]` na câmera `0`, então em manual AE o EXIF de saída segue limitado pelo HAL em `6400` sem RAW (e `3200` com RAW) quando `CONTROL_AE_MODE=OFF` — acima disso o modo Automático usa ganho digital no pipeline MFNR proprietário.
- **Foto — longa exposição `> 1 s` sem RAW (`Fx.stillApply`):** ao disparar `> 1 s` sem RAW no modo Foto, zera `semKey("y")` (`DS_CONDITION`) e `semKey("x")` (`DS_EXTRA_INFO`) e envia `SENSOR_FRAME_DURATION = n + 33 ms` (`debug.clone.longasemraw=0` volta). **Conferido no aparelho (logcat):** `raw: captura simples`, `manual: foto 30000.0 ms iso 12`, `timerexp: iniciado 30000 ms` (a captura não cortou em 1 s; falta apenas concluir uma foto curta de 2–4 s para confirmar `EXIF ExposureTime > 1 s`).
- **Backups:** `02_codigo_fonte/smali_patches/{Fx,IsoDial}.java.antes_fix220`, `{o9_h,qd_f,NightSelectTimeIndicator}.smali.antes_fix220`.

## v0.13-fix219 (28/12/2026) — Menu TOM no Foto, legenda `< MACRO` (+ título amarelo), Timelapse com Formato e lentes padronizados, Panorâmica com seletor de lentes do Vídeo e rótulo `35 mm` na volta Vídeo→Foto (instalada e conferida)

`camera_ultra_atual_instalado.apk` = `camera_ultra_v013_fix219.apk` (sha256 `44324dbcd9f87706…`), 0 quedas.

- **Foto — menu `TOM` portado do Pro (`Fx.java`, `vc/j.smali`):** `Fx.tomFoto()`, `modoTomFoto` em `vc/j.p()`, `modoTom`, `tomMotor`, `qsForceShow`, `semDim` e `qsFilter` adicionam `BACK_PHOTO_MANUAL_COLOR_TUNE_MENU` / `FRONT_PHOTO_MANUAL_COLOR_TUNE_MENU` na barra superior do Foto (`debug.clone.fototom=0` volta). **Conferido no aparelho:** ícone `Tom da cor` visível na barra do Foto; toque abre o painel completo (`Contraste`, `Realces`, `Sombras`, `Saturação`, `dialer_title='Contraste'`, `description='Tom'`), 0 quedas.
- **Macro — legenda `< MACRO` + Aviso 57 título em amarelo (`Fx.java`, `o9/n.smali`):** `modoTituloCmd` devolve `SHOOTING_MODE_FOOD` em `o9/n.smali` quando `Fx.macro` está ativo, e `Fx.tituloModo` pinta `instant_mode_title` em `#FFD500` (`debug.clone.macrotitulo=0` / `debug.clone.modoamarelo=0`). **Conferido no aparelho:** `instant_mode_title='MACRO'` e `instant_mode_back_button` visível (em vez de `MAIS`).
- **Timelapse — menu Formato padronizado (`Fx.java`, `FormatoBotao.java`):** `tlMenuPainel` liga `BACK/FRONT_HYPER_LAPSE_RESOLUTION_MENU` ao painel *Formato do vídeo* (`ha/h0`, `FHD`/`UHD` + linha `Cor` `SDR/HDR/LOG` + `LUT`), `noFormato` remove o toggle separado da barra e `FormatoBotao` inclui modo `12` (`debug.clone.tlformato=0` volta). **Conferido no aparelho:** `timelapse: botao de tamanho abre o painel Formato = true`, painel abre com `Formato do vídeo`, `Tamanho`, `Cor` (`SDR`, `HDR`, `LOG`).
- **Timelapse e Panorâmica — seletor de lentes padronizado igual ao Vídeo (`Fx.java`, `cd/a.smali`):** `zoomCategoria` em `cd/a.j()` converte `HYPER_LAPSE → LEVEL` (modo 12, com Fusion Cam) e `LENS → LENS_AND_LEVEL` (modo 5), ativando a pílula de fundo e `ZoomLensTextButton` (`debug.clone.zoompadrao=0` volta). **Conferido no aparelho:** Timelapse com botões `.6 / 1 (23 mm) / 2 / 3 / 5` (`ZoomLensTextButton`) e Panorâmica com `ZoomLensListView: initializeButtonListBackground` + `5` lentes (`ZoomLensTextButton`).
- **Foto — rótulo `1.5` (`35 mm`) com Fusion Cam ao voltar do Vídeo (`Fx.java`):** `sincronizarBotaoZoom` reexecutado em `+300 ms` e `+700 ms` verificando também o grupo da focal. **Conferido no aparelho:** após `Foto → Vídeo → Foto`, botão selecionado exibe `zoom_button_text='1.5'`.
- **Backups:** `02_codigo_fonte/smali_patches/{Fx,FormatoBotao}.java.antes_fix219`, `{vc_j,o9_n,cd_a}.smali.antes_fix219`.

## v0.13-fix218 (28/12/2026) — Panorâmica (sem barra inferior/guias, com lanterna e AE contínuo), Noturno sem barra inferior, timer de longa exposição no Foto e slow shutter manual no Vídeo (instalada e conferida)

`camera_ultra_atual_instalado.apk` = `camera_ultra_v013_fix218.apk` (sha256 `e1fe5b1e0c2abc60…`), 0 quedas.

- **Panorâmica (`Fx.java`, `Guias.java`):**
  - Barra inferior removida (`semBarraBaixo` inclui modo `5`; `debug.clone.semrodape=0` volta).
  - Guias de enquadramento e botão `CLONE_GRADE_MENU` removidos na Panorâmica, desligando a grade nativa só enquanto no modo sem perder a escolha salva do usuário (`panoDesligouGrade` em `Guias.java`; `debug.clone.panograde=1` volta).
  - Lanterna (`BACK_TORCH_MENU`) adicionada na barra superior (traseira), com estado próprio `pano_lanterna` sem interferir na lanterna do Vídeo (`torchVideo` preservado e devolvido ao sair). Conferido no aparelho: barra da Panorâmica com `BACK_TORCH_MENU CLONE_BRILHO_MENU`, sem botão de guias.
  - Exposição automática contínua: em `panoFrontAe`, libera `CONTROL_AE_LOCK=false` durante a captura se o usuário não tiver tocado para travar (`debug.clone.panoae=0` volta). *(Falta conferir numa captura real girando a câmera.)*
- **Noturno (`Fx.java`):** barra inferior removida (`semBarraBaixo` inclui modo `18`; `debug.clone.semrodape=0` volta). Conferido no aparelho: barra superior com `BACK_TORCH_MENU BACK_TIMER_MENU CLONE_BRILHO_MENU CLONE_GRADE_MENU`, 0 quedas.
- **Foto — timer de exposições longas (`TimerExp.java` novo, `Fx.stillApply`):** quando `exposureNs > 1 s` no modo Foto, exibe pílula flutuante `"Expondo X,X s / Y s"` com barra de progresso amarela até concluir (`debug.clone.timerexp=0` desliga). *(Compilado e instalado; falta conferir visualmente numa foto > 1 s.)*
- **Vídeo — slow shutter manual `< 1/30` (`Fx.java`):** `proVideoLista` e `tabelaObturador` usam a tabela `PRO` no Vídeo (`debug.clone.slowshutter=0` volta); em `manualApply`, **apenas** quando `manualNs > quadroNs()` (modo manual), libera exposição e `SENSOR_FRAME_DURATION` até `500 ms` (`1/2 s`, ajustável em `debug.clone.slowmaxms`), ampliando o piso de `CONTROL_AE_TARGET_FPS_RANGE`. *(Compilado e instalado; falta testar gravação real em 1/15–1/4 s.)*
- **Backups:** `02_codigo_fonte/smali_patches/{Fx,Guias}.java.antes_fix218`.

## v0.13-fix217 (28/12/2026) — Formato unificado na Simultânea, LUT dentro do Formato, sem Captura Dupla no Vídeo e TOM traseiro (instalada e conferida)

`camera_ultra_atual_instalado.apk` = `camera_ultra_v013_fix217.apk` (sha256 `219976448a5bd3dc…`), 0 quedas.

- **Simultânea — menu Formato padronizado (`Fx.java`, `FormatoBotao.java`):** `noFormato` agora reconhece `DUAL_RECORDING_V2_RESOLUTION_MENU`, removendo o toggle separado de `HDR/SDR/LOG` da barra superior e colocando a linha `Cor` dentro do painel *Formato do vídeo*; `visorFormato`, `proporcaoVideo` e `FormatoBotao` passaram a ler `CAMCORDER_DUAL_RECORDING_RESOLUTION` no modo 42. Conferido no aparelho: barra da Simultânea sem `HLG_INDICATOR_MENU`/`LOG_VIDEO_INDICATOR_MENU`, `simul: botao de tamanho abre o painel = true`.
- **Vídeo — remoção da Captura Dupla da barra superior (`Fx.java`):** `DUAL_RECORDING_IN_VIDEO_MODE_MENU` removido da barra do Vídeo (fica só no modo dedicado Gravação Simultânea; `debug.clone.videodupla=1` devolve). Conferido no aparelho: removido em `tirados:` da lista e da barra em `modo 1`.
- **Vídeo/Simultânea — `LUT` dentro do menu Formato (`Fx.java`):** `PREVIEW_LUT_MENU` removido da barra superior e exibido como pílula `LUT` na linha `Cor` do painel *Formato do vídeo* quando `LOG` está ativo (`debug.clone.lutformato=0` volta).
- **Vídeo — botão `TOM` na traseira (`Fx.java`):** `semDim` libera `BACK_NORMAL_VIDEO_MANUAL_COLOR_TUNE` para não apagar por HDR/resolução (só `LOG` segue desligando; `debug.clone.videotomdim=0` volta). Conferido presente na barra do Vídeo traseiro (`BACK_VIDEO_MANUAL_COLOR_TUNE_MENU`); falta testar abertura do controle de cor em 4K HDR.
- **Foto — sincronização do rótulo do botão `1×` (`Fx.java`):** `sincronizarBotaoZoom` adicionado após `zoomAbrirAplicar`. *(Ainda não resolveu o rótulo `23 mm` no botão `1×` com Fusion Cam ao voltar do Vídeo, embora `ZOOM_VALUE` seja `1500`; ver causa no `ZoomLensTextButton`.)*
- **Backups:** `02_codigo_fonte/smali_patches/{Fx,FormatoBotao}.java.antes_fix217`.

## v0.13-fix216 (28/12/2026) — Tempo da restauração de focal Foto ⇄ Vídeo e despertar imediato do pico de foco (instalada e conferida)

Inclui fix214 e fix215. `camera_ultra_atual_instalado.apk` = `camera_ultra_v013_fix216.apk` (sha256 `126e27be03f0e695…`).

- **Ajustes (`Fx.java`, backup `Fx.java.antes_fix216`):** adicionado `zoomAbrirDesde` (atraso de 700 ms na reaplicação via `ZoomView` ao trocar de modo, evitando disparar antes de a transição terminar) e `Monitor.acordar()` ao mover `manualFocus`.
- **Conferido no aparelho (S25 Ultra, 0 quedas / 0 `FATAL` / 0 `VerifyError`):**
  - **Uma tela só de ajustes (fix214):** `umatela: pronta (88 itens, 59 chaves do provider)`, `Mais ajustes` removido (`False`), todas as seções nativas e integradas conferidas até o fim da tela.
  - **Vídeo — sem `±` de EV na barra superior (fix215):** `EXPOSURE_VALUE_MENU` removido na lista e na barra em `modo 1`.
  - **Macro (fix215):** `MACRO` visível no `MAIS` mesmo na frontal; ao tocar abre direto na traseira (`cam=2`, `foco=20.0`, `zoom 2500`) sem toast; `switch_camera_button` oculto no Macro e restaurado ao sair.
  - **Foto ⇄ Vídeo — focal separada (fix215/216):** voltando do Vídeo para o Foto, `SettingValue`, `ZoomPresenter` (`defaultValue=[1500, -1]`) e `PhotoPresenter` recebem `ZOOM_VALUE=1500` (35 mm). *(Observação visual: com Fusion Cam, o rótulo do botão `1x` pode manter `23 mm` até o próximo toque, mesmo com a lente em 35 mm.)*
- **Não conferidos visualmente ainda** (compilados nesta build): máscara escura da cópia em pé ⇄ deitada na Simultânea (`Guias.java`), texto `"Escolha 2 ou 3 lentes"` com 0 lentes marcadas (`SimulSeletor.java`) e contorno do pico de foco em foco manual no Vídeo.

## v0.13-fix215 (28/12/2026) — 7 correções da lista de 28/12 (Simultânea, Macro, Vídeo e Foto; ver fix216)

Inclui a fix214 (uma tela só de ajustes). Correções cirúrgicas apenas em Java (sem novos ganchos smali):
1. **Simultânea — seletor de lentes:** com 3ª lente disponível, texto sem seleção passa de "Escolha duas lentes" para "Escolha 2 ou 3 lentes" (`SimulSeletor.java`).
2. **Simultânea — cópia em pé ⇄ deitada:** área cortada da lente agora recebe máscara preta semitransparente forte (~80% de opacidade) além das linhas de corte (`Guias.java`; `debug.clone.vhmascara=0` volta só às linhas, `0..255` ajusta opacidade).
3. **Macro — sem toast ao rolar modos:** removido `toastMain("Macro")` ao entrar no modo (`Fx.java`).
4. **Macro — visível no MAIS na frontal + sem botão de virar câmera:** o modo Macro não some mais no `MAIS` quando na frontal; ao entrar vindo da frontal, aciona automaticamente a troca para a traseira, e o botão `switch_camera_button` fica oculto e desabilitado dentro do Macro (restaurado ao sair) (`Macro.java`; `debug.clone.macrofrente=0` volta ao anterior).
5. **Vídeo — sem ícone `±` de EV piscando na barra superior:** `EXPOSURE_VALUE_MENU` ocultado também no Vídeo (`Caps.appMode == 1`), já que o EV está na barra Pro (`Fx.java`; `debug.clone.evwbcima=1` volta).
6. **Vídeo — pico de foco no foco manual:** `Fx.picoPossivel` e `Fx.pico` liberados para `Caps.appMode == 1` usando `manualFocus` como no Foto (`Fx.java`; `debug.clone.pico=0` desliga).
7. **Foto/Vídeo — distância focal separada ao trocar de modo:** ao sair do Foto para o Vídeo e voltar ao Foto (traseira), a focal do Foto é salva e restaurada em vez de herdar a do Vídeo (`Fx.java`; `debug.clone.focalsep=0` volta).

- **Arquivos:** `SimulSeletor.java`, `Guias.java`, `Macro.java`, `Fx.java`.
- **Backups:** `02_codigo_fonte/smali_patches/{SimulSeletor,Guias,Macro,Fx}.java.antes_fix215`.
- **APK:** `04_apks_e_chave/camera_ultra_v013_fix215.apk` (sha256 `7f56d31ef0f589c4…`, 74.782.598 bytes).
- **Verificação:** compilação Java + `apktool b` + `zipalign -P 16` + assinatura `clone.jks` verificada; `diferentes da arvore 0 duplicadas 0`. **Ainda não instalada nem testada no aparelho.**

## v0.13-fix214 (28/12/2026) — Uma tela só de ajustes (compilada, ainda não testada no aparelho)

Aviso 70: todos os itens de "Mais ajustes" passaram a aparecer diretamente na tela nativa de Configurações da câmera (`sc/p1`), organizados por tema (Fotos e Vídeos integrados nas categorias nativas; Durante a gravação, Zoom e lentes, Atalhos de zoom, Foco, Disparo, Câmera frontal, Foto em movimento, Filtros e LUTs, Modos, Tela, Vibração, Autor e direitos, Acessórios de lente; Geral integrado à categoria nativa; Cópia e restauração; Camera Ultra Assistant quando instalado). A linha separada "Mais ajustes" (`dep_camera_assistant`) é ocultada. `Autor` e `Direitos autorais` abrem diálogo com o valor atual no subtítulo; `Exportar ajustes` e `Importar ajustes` usam a própria `Ajustes` (`so=exportar`/`restaurar`) sem mexer no `AndroidManifest.xml`.

- **Arquivos:** `UmaTela.java` (novo), `Ajustes.java`, `sc/p1.smali` (gancho `UmaTela.aplicar` nos dois retornos normais de `onResume`), stubs de compilação em `jv/cam/stubs/androidx/{fragment,preference}/`.
- **Backups:** `02_codigo_fonte/smali_patches/sc_p1.smali.antes_fix214`, `Ajustes.java.antes_fix214` (e cópia alterada `sc_p1.smali`).
- **Chave de desligamento:** `debug.clone.umatela=0` volta à linha "Mais ajustes" separada.
- **APK:** `04_apks_e_chave/camera_ultra_v013_fix214.apk` (sha256 `c89f595afbe6cde1…`, 74.831.750 bytes).
- **Verificação:** compilação Java + `apktool b` + `zipalign -P 16` + assinatura `clone.jks` verificada; `diferentes da arvore 0 duplicadas 0`; `38/38` chamadas AndroidX em `UmaTela*.smali` conferidas contra os `.smali` da árvore (0 ausentes). **Não instalada nem testada no aparelho** (depuração USB ainda pendente de autorização nesta máquina).

## v0.13-fix213 (27/12/2026) — Roda de zoom sem fundo e sem "X", fechando ao soltar; barra sem 30x/100x

Inclui fix211 e fix212 (a primeira filtrava a lista errada; a segunda lia o tipo errado). Conferido no aparelho: roda só com os tracinhos, sem fundo nem "X"; fecha ao soltar (log `roda: fechou ao soltar`); na 5x a barra mostra só as cinco lentes (log `barra: sem 30x 100x`); sem queda. O 100x volta se o interruptor "100x" de Atalhos de zoom for ligado.

Avisos 68 e 69 e pedido na frente (fundo da roda). `Fx.rodaLimpa/rodaToque/semExtrasDeZoom`, `ZoomView.smali` (o2, q2 e a lista de atalhos ao lado da 5x). Chaves `debug.clone.rodafundo=1`, `debug.clone.rodafecha=0`, `debug.clone.barraextra=1` voltam ao anterior. Backups `.antes_fix211`.

## v0.13-fix210 (27/12/2026) — Lente ativa maior e clique na barra que está mesmo na tela

Correção: a fix202 mexeu numa barra de lentes escondida (`ZoomShortcutButton`); a visível é `zoom_button_list` (`ZoomLensTextButton` e irmãos). Por isso o botão maior nunca apareceu e o clique da troca de lente não saía. Ganchos movidos para `z9/b` e filhos; escala 1,12. Backups `.antes_fix210`.

Conferido no aparelho (traseira, Foto): 2 trocas de lente = 2 vibrações (`dumpsys vibrator_manager`); com o botão geral desligado = 0; só com "Troca de lente e roda de zoom" desligada = 0 (log `CloneFix: vibra: sem ...`); religado = 2. Botão da lente escolhida visivelmente maior, sem cortar na ponta. Sem queda. Não conferidos um a um os outros seis tipos. Chaves: `debug.clone.vibra`, `debug.clone.lentemaior`.

## v0.13-fix209 (27/12/2026) — Clique da troca de lente decidido depois de o botão aparecer (não resolveu sozinha; ver fix210)

A fix208 instalada ainda não vibrava: o app marca o botão antes de ele estar na tela. `Fx.lenteSelecionada`.

## v0.13-fix208 (27/12/2026) — Religar "Botões, listas e menus" não mexe no que o app já calava

Na fix207 o clique da lente não saía porque o app recria os botões a cada troca: agora compara a posição na barra. Achado da revisão: ao religar "Botões, listas e menus" só voltam as vistas que a própria trava calou. `Fx.java`, `Vibra.java`.

## v0.13-fix207 (27/12/2026) — Vibrações do app com botão geral e por tipo

Pedido do dono: em "Mais ajustes", seção "Vibração": um botão geral e sete tipos (disparo, gravação, lente/zoom, barras, nível, botões e menus, leitura de QR). Classe nova `Vibra.java`; os 27 pontos que vibram (câmera `w7/i0` e `dc/b`, componentes de tela, texto da imagem) passam por ela. Também o clique leve ao trocar de lente (aviso 63). `debug.clone.vibra 0` volta ao comportamento antigo. Backups `.antes_fix207`.

## v0.13-fix206 (27/12/2026) — Menu de grades legível

Aviso 54 (parte): com o sistema no tema claro, o texto das opções saía quase preto sobre o diálogo escuro. As vistas agora usam o tema do próprio diálogo (`Guias.janela`, o diálogo antigo de Estabilização em `Fx.java` recebeu o mesmo ajuste, mas não abre mais na tela atual). Menu de grades conferido no aparelho. Backups `.antes_fix206`.

## v0.13-fix205 (27/12/2026) — Título dos submodos em amarelo

Aviso 57 (resto): o título "< NOTURNO" e dos outros submodos sai na cor do modo ativo (`m8/g1` -> `Fx.tituloModo`; `debug.clone.modoamarelo 0` volta ao branco). Backups `.antes_fix205`.

## v0.13-fix204 (27/12/2026) — Ajuste do botão do formato

Achado da revisão: o texto no botão do formato só no Vídeo e no Vídeo Pro (nos outros modos o botão é de outro ajuste); proporção igual à do painel. Conferido no aparelho: "4K 30 / HDR 9:16" e painel "Formato do vídeo".

## v0.13-fix203 (27/12/2026) — Botão do formato na barra mostra resolução, cor e proporção (compilando)

Aviso 50: o botão da barra desenha "4K 30" em cima e a cor com a proporção embaixo (LOG/HDR em amarelo), e o painel se chama "Formato do vídeo" nos modos de vídeo. O texto no botão vale no Vídeo e no Vídeo Pro (nos outros modos o mesmo botão controla outro ajuste; achado da revisão) e a proporção segue o painel (9:16 em pé, 16:9 deitado). `FormatoBotao.java` (novo), `VisorCalc.proporcao`, `Fx.java`, textos `clone_formato_title`; `debug.clone.formatobotao 0` volta ao ícone do app. Backups `.antes_fix203`.

## v0.13-fix202 (27/12/2026) — Lente ativa um pouco maior na barra de zoom

Aviso 62: o botão da lente em uso cresce 14% com animação de 180 ms (`ZoomShortcutButton.setSelected` -> `Fx.lenteSelecionada`; `debug.clone.lentemaior 1` desliga). Chave de teste do aviso 56: `debug.clone.zoomsuave 2` + `debug.clone.zoomdur 1` vai direto ao zoom final (desligada por padrão). Backups `.antes_fix202`.
Medido (aviso 56), 0,6x -> 5x no botão, 2 rodadas cada: ir direto ao zoom final não adianta. O aparelho passa por 0,6x -> 1x -> 5x do mesmo jeito e a 5x entra ~1,45 s depois do toque (rampa ou pulo); paradas da prévia <= 83 ms. Mantida a rampa.

## v0.13-fix201 (27/12/2026) — Seletor: fechar sem mexer não reaplica; aviso quando não sobra lente

Achado da revisão do diff: fechar o painel sem mudar nada ainda reaplicava a escolha. E com três escolhidas o título de baixo ficava sozinho: agora diz para tocar numa em uso. `SimulSeletor.java`.
Verificado no aparelho: "Pronto" sem mudança não reabre a câmera.

## v0.13-fix200 (27/12/2026) — Seletor da Simultânea em lista única, com ordem 1, 2, 3

Pedido do dono (aviso 60): uma lista só; o toque escolhe na ordem das janelas, as escolhidas sobem deslizando, o que não pode mais some, tocar de novo desmarca; vale em "Pronto" ou ao tocar fora (uma só reabertura da câmera). `SimulSeletor.java`, `Fx.escolherTudo`, backups `.antes_fix200`; `debug.clone.sellista 0` volta às duas linhas.
Verificado na fix200 (em pé): selos, frontal some com duas traseiras, traseiras somem com a frontal, "Pronto" reabre uma vez e as janelas saem na ordem escolhida.

## v0.13-fix199 (27/12/2026) — Modo ativo em amarelo na barra de baixo

Pedido do dono (aviso 57): o modo escolhido (FOTO, VÍDEO, MAIS) usa o amarelo da lente selecionada. `ShootingModeListView.smali` (método D) e `Fx.modoAtivoCor`, backups em `smali_patches`; `debug.clone.modoamarelo 0` volta ao branco.
Verificado no aparelho: FOTO e VÍDEO em amarelo quando ativos. O título "< NOTURNO" dos modos abertos pelo MAIS continua branco.

## v0.13-fix198 (27/12/2026) — Seletor da Simultânea: o que não dá para escolher some

Pedido do dono (aviso 59): a lente já usada na outra janela não se repete, a frontal não aparece com a 3ª lente ligada e a linha da 3ª lente some quando a frontal está em uso (antes apareciam apagadas). Sem animação própria: o seletor fecha a cada escolha. `SimulSeletor.java`, backup `smali_patches/SimulSeletor.java.antes_fix198`; `debug.clone.selesconde 0` volta.
Verificado na fix199 (em pé, 0,6× + 3× + 1×): sem repetição e sem opções apagadas.

## v0.13-fix197 (27/12/2026) — "Mais ajustes": texto das linhas com cor própria

Os títulos herdavam o cinza do tema e as opções pareciam desativadas (aviso 54). Agora brancos no tema escuro e pretos no claro. `Ajustes.java`, backup `smali_patches/Ajustes.java.antes_fix197`.
Verificado no aparelho (tema claro): títulos em preto, legíveis.

## v0.13-fix196 (27/12/2026) — Seletor da Simultânea: painel praticamente opaco

Com 85% e com 96% de opacidade os botões e o nome do modo ainda se liam por trás do painel; ficou em 99%. `SimulSeletor.java`.
Verificado na fix197: o texto de trás fica a 3 níveis de cinza do fundo do painel.

## v0.13-fix195 (27/12/2026) — Lanterna do Vídeo não se perde no Noturno; seletor da Simultânea com cara nativa

- Se o app fosse morto dentro do Noturno, a escolha de lanterna do Vídeo ficava trocada pela do Noturno: agora fica guardada em preferência e é devolvida na próxima saída do Noturno ou abertura. Achado por revisão do diff fix188-193. `Fx.java`, backup `smali_patches/Fx.java.antes_fix195`.
- Aviso 52: painel flutuante translúcido, cantos maiores, pílulas redondas. Só aparência. `SimulSeletor.java`, backup `smali_patches/SimulSeletor.java.antes_fix195`; `debug.clone.selvidro 0` volta.

Verificado no aparelho (em pé): com o app morto dentro do Noturno, o Vídeo voltou com a lanterna desligada.

## v0.13-fix194 (27/12/2026) — Macro: barra de foco no rodapé da prévia

No alto ela passava por cima do histograma e do rótulo da lente. Agora fica no rodapé da prévia, sem descer até os botões de zoom. `Macro.java`, backup `smali_patches/Macro.java.antes_fix194`; `debug.clone.macrobarra 0` volta ao topo.
Verificado na fix195 (em pé): não passa mais pelo histograma nem pelo rótulo.

## v0.13-fix193 (27/12/2026) — Macro: só o 2× é ótico, acima disso zoom digital

Decisão do dono: no Macro o 2× da barra (46 mm) aparece como "MACRO / RECORTE ÓTICO"; acima de 2× volta "ZOOM DIGITAL / recorte da 0,6x" ("RECORTE UW", da fix192, saiu). `LenteCalc.java`; `debug.clone.macrorotulo 0` volta ao rótulo comum.
Verificado no aparelho (em pé): 46 mm mostra "MACRO / RECORTE ÓTICO"; 57 mm mostra "ZOOM DIGITAL / recorte da 0,6x".

## v0.13-fix192 (27/12/2026) — Rótulo da lente no Macro (substituída pela fix193)

Pedido do dono (aviso 49): no Macro o rótulo passa a "MACRO / RECORTE ÓTICO" até o 2× da barra e "MACRO / RECORTE UW" acima, no lugar de "ZOOM DIGITAL recorte da 0,6x". Atenção: em 2× (46 mm) o sensor de 13 mm está recortado 3,5×, então "ótico" é generoso; `debug.clone.macrorotulo 0` volta. `LenteCalc.java`, `LenteInfo.java`.

## v0.13-fix191 (27/12/2026) — Lanterna do Noturno acesa e tocável na barra

Na fix190 o ícone aparecia apagado: o app desativa a lanterna no Noturno. `Fx.semDim` libera. Chave `debug.clone.iconesbarra 0` volta ao botão com texto.
Verificado no aparelho: o ícone liga e desliga; o pedido à câmera vai com `android.flash.mode` TORCH (estado FIRED) e OFF; o Vídeo continua com a própria escolha.

## v0.13-fix190 (27/12/2026) — Brilho e grade na barra em todos os modos; ícone de lanterna no Noturno

Pedidos do dono (avisos 44 a 48). Os ícones entram em qualquer modo que tenha a barra (Timelapse, Panorâmica e Macro ficavam com botões soltos ou, no Macro, sem nenhum). O Noturno troca o botão com texto pelo ícone de lanterna dos outros modos e devolve o ajuste da lanterna do Vídeo ao sair. `Fx.java`, backup `smali_patches/Fx.java.antes_fix190`.
Verificado no aparelho (deitado): Timelapse, Panorâmica, Macro e Noturno com os ícones na barra, nenhum solto; lanterna do Vídeo continua desligada depois do Noturno. O ícone do Noturno veio apagado (corrigido na fix191).

## v0.13-fix189 (27/12/2026) — Botão da lanterna do Noturno sai de cima da barra (substituída pela fix190)

Com o brilho e a grade na barra, o botão "Lanterna" do Noturno ficava por cima do ícone de grade. Passa a ficar no canto da própria prévia, em pé e deitado. `Fx.java` (`noiteBotao`).

## v0.13-fix188 (27/12/2026) — Brilho e grade na barra também na Simultânea e no Noturno

Pedido do dono (aviso 44): os dois ícones ainda flutuavam no canto nesses modos. `Fx.java` (`naBarra`, `iconesDaBarra`), backup `smali_patches/Fx.java.antes_fix188`; `debug.clone.iconesbarra 0` volta. Os controles Pro continuam só em Foto e Vídeo.
Verificado no aparelho (deitado): os dois ícones na barra, nenhum solto. Achado: o botão da lanterna cobria a grade no Noturno (corrigido na fix189).

## v0.13-fix187 (27/12/2026) — Miniaturas da Simultânea deitada sem esticar

A imagem guardada de uma lente passa a ser recortada pelo centro na proporção do cartão (deitado ele é quase quadrado). `SimulSeletor.java`. Achado de revisão de código.

## v0.13-fix186 (27/12/2026) — Miniatura de lente aberta não vira mais um quadradinho

No seletor da Simultânea, uma lente mais aberta que as duas em uso (ex.: 0,6× e 1× com frontal + 3×) aparecia como um quadrado minúsculo no meio do cartão. Agora mostra a última imagem vista daquela lente (guardada só na memória) ou o desenho da objetiva. `SimulSeletor.java`, backup `smali_patches/SimulSeletor.java.antes_fix186`. Painel inteiro: `debug.clone.simulsel 0` volta ao diálogo antigo.

## v0.13-fix185 (27/12/2026) — Frontal no Noturno com o mesmo botão de zoom da Foto

Na frontal, o Noturno mostrava os dois ícones de pessoa e nenhum milímetro. O `NightZoomController` (`ed/g.smali`) passa agora pelos mesmos ganchos da Foto (`Caps.frontCrop`, `frontKind`, `frontSet`): um botão de texto que alterna 25/30/35 mm e zoom livre na pinça. Desliga junto com a Foto (`setprop log.tag.clfrontorig D` volta ao original). Backup `smali_patches/ed_g.smali.antes_fix185`.
Verificado no aparelho: botão único, 30 mm no segundo toque, foto noturna frontal gravada com zoom 1,2× (29 mm no EXIF), sem queda. Traseira no Noturno conferida antes: atalhos, Fusion Cam (28/35 mm) e mm no botão iguais aos da Foto.

## v0.13-fix184 (27/12/2026) — Crossfade só na Foto e no Noturno

No Vídeo o efeito não entra no arquivo e a cópia da prévia a cada quadro pesa na gravação: fica desligado (`debug.clone.crossvideo 1` liga). Também não abre janela quando a lente atual já é a pedida. `Cruzar.java`, backup `smali_patches/Cruzar.java.antes_fix184`.
Verificado no aparelho: vídeo gravado trocando 3× → 5× → 0,6× → 1×, sem queda e sem crossfade.

## v0.13-fix183 (27/12/2026) — Zoom sem engasgos e crossfade que casa as lentes

Pedidos do Ique: "ta vendo esses engasgos?", três varreduras de 0,6x a 100x e "o crossfade precisa alinhar a última imagem da lente anterior com o frame inicial da lente seguinte".

- Ímã do arco pulado por inteiro (`debug.clone.rodaima` > 0 volta): acabaram as paradas de 167 ms em 1, 2, 3, 5, 10 e 30x.
- Arraste muito rápido tem velocidade máxima (`debug.clone.zoomrampa`, 140 = 1,4× por 33 ms; 0 desliga); atalho, troca de modo ou de câmera cancelam.
- Crossfade na troca de lente (fix176 a fix179): a partir da fronteira o véu mostra a própria prévia com um quadro de atraso; quando o quadro informa outra lente física (`LOGICAL_MULTI_CAMERA_ACTIVE_PHYSICAL_ID`), a última imagem da lente antiga é alinhada (escala e desvio) com a nova e some. `debug.clone.crossfade` (ms, 200; 0 desliga), `crossespera` (1200), `crossres` (75).
- Arquivos: `Cruzar.java` e `Alinhar.java` (novos), `Fx.java`, `ZoomCalc.java`, `ZoomView.smali`, `v9/i.smali`, `a9/g.smali`, `p8/n1.smali`. Backups `smali_patches/*.antes_fix176` a `antes_fix179`. Testes no PC: ZoomCalcTest 17/17, AlinharTest 4/4.
- Descartado no caminho (medido): véu com a foto ampliada a partir da fronteira (fix178) escondia o salto, mas congelava a imagem por quase 1 s, porque a câmera troca de lente bem depois do zoom pedido.
- Causa raiz achada na fix182: no S25 o `CONTROL_ZOOM_RATIO` dos quadros vem sempre 1,0, então o véu nunca ampliava. O zoom real de cada quadro vem da chave Samsung de focal equivalente (`SemCaptureResult.p1`, a do visor de lente). Padrões ajustados por medição: `crossatraso` 33 ms, sumiço 130 ms.
- Medido na mesma cena (quadros com salto de imagem acima de 2,5% ao varrer 0,6→100x): lenta 11 → 2, média 8 → 4.
- Limite que fica: na troca 1x→3x com objeto perto ainda se vê um fantasma curto (paralaxe entre as duas lentes, e a câmera segura o zoom por alguns quadros).

## v0.13-fix175 (27/12/2026) — Arco de zoom: uma passada vai de 0,6x a 100x

Instalada e medida. O ganho padrão subiu (trilho / 0,53 da tela) e o arco ficou menos cortado nas bordas (`rodafundo` 26dp, `rodasobe` 10dp). Antes, uma passada de 3/4 da tela chegava a 41x.

## v0.13-fix174 (27/12/2026) — Frontal na focal padrão: segundo caminho que voltava a 25 mm

Verificada no aparelho: abrindo o app na frontal e virando a câmera, a prévia já começa em 35 mm (1400), sem a abertura em 25 mm. Havia um segundo caminho em `x8/p.smali` com 1000 fixo.

## v0.13-fix173 (27/12/2026) — Frontal abre de verdade na focal padrão (compilando)

A fix172 não resolveu: visto no aparelho (17h17) que a focal 35 mm entrava e 0,3 s depois, ao preparar a prévia, o próprio app regravava 25 mm pelo gancho antigo `Caps.frontEnter` (ele forçava o ângulo aberto em toda abertura da frontal). Agora o gancho devolve a focal padrão escolhida (`Fx.frentePadrao`), e 25 mm só sem escolha. Arquivos: `Caps.smali`, `Fx.java`; backups `*.antes_fix173`; chave `debug.clone.frenteantes=0` volta.

## v0.13-fix172 (27/12/2026) — Noturno com Fusion Cam, prévia da 3ª lente, arco de zoom rápido e frontal já na focal (compilada, ainda não testada no aparelho)

sha256 `bff3f52cf0a8d26e…`. Backups `smali_patches/*.antes_fix172` (Fx, Simul3, SimulSeletor, SimulCalc, Ajustes, Guias, `zoom_ZoomView.smali`, strings pt-rBR/pt-rPT). Novos: `ZoomCalc.java`, `testes/ZoomCalcTest.java`. No computador: `ZoomCalcTest` 11/11, `SimulCalcTest` 10/10, referências `br.clone` conferidas. APK `04_apks_e_chave/camera_ultra_v013_fix172.apk` (inclui a fix170).

- Noturno: Fusion Cam e rótulo em mm valem também nele (`debug.clone.fusaonoite=0` volta); o log "noite: barra" registra os botões.
- Simultânea: prévia da 3ª lente, três quadros iguais e menores, guias também no terceiro (`simul3prev=0` desliga; `2` não pergunta à câmera antes). Se a câmera recusar, a 3ª segue só gravando.
- Simultânea: com a 3ª lente ligada a frontal fica indisponível no seletor (`simulexcl=0`).
- O vídeo `_C` recebe o identificador de grupo da gravação dupla (`simul3sef=0`).
- "Gravação dupla" virou "Gravação múltipla" nos textos do app.
- Arco de zoom: uma passada de 3/4 da tela percorre o trilho (`rodaganho=1` volta) e o arco ficou mais fechado (`rodameio`, `rodafundo`).
- Toque no zoom: curva geométrica no animador (`zoomsuave=0` desliga, `2` força o animador com duração pela distância).
- Frontal: a focal padrão entra antes da prévia (`frenteantes=0`).
- "Pixel adaptável" ganhou uma linha explicando para que serve.
- Duas rodadas de revisão de código antes de fechar: corrigidos a textura solta quando o quadro saía da tela, uma corrida entre a tela e a câmera e o salto do ganho no primeiro arraste (a medida do trilho fica guardada). Guarda nova: 4 s sem imagem no 3º quadro, com o app em foco, e a prévia sai da sessão (log "sem imagem").

## v0.13-fix171 (27/12/2026) — Motor de fusão RAW, passo 1 (módulo testado no PC, ainda fora do APK)

Junta os DNG de um bracketing (cena parada) num DNG de mosaico em ponto flutuante de 16 bits, com `BaselineExposure`. Peso por tempo de exposição, descarte suave do quase estourado e exposição medida na própria imagem. Código em `02_codigo_fonte/fusao_raw/` (`FusaoCalc.java`, `FusaoDng.java`, `LEIA.md`), teste `testes/FusaoRawTest.java`.

Conferido no PC: cena sintética 19 de 19 (ruído na sombra 2,3 vezes menor que no quadro de referência); o Adobe DNG Converter lê a saída com diferença zero; num bracketing simulado a partir de um DNG real, devolve o original com diferença máxima de 0,0007. **Falta:** bracketing capturado de verdade, ligação no app (chave futura `debug.clone.fusao`), alinhamento e fantasmas. Nenhum APK novo.

## v0.13-fix170 (27/12/2026) — Focal em 35 mm do DNG usa o zoom da foto (compilada, ainda não testada no aparelho)

Defeito da fix167, achado em revisão de código: o zoom era lido na hora de gravar o DNG, numa thread separada. Se o zoom mudasse entre a foto e a gravação, o arquivo saía com a focal errada. Agora o zoom é guardado quando o mosaico chega (`Dng.save`) e usado na gravação. No mesmo build, membros do leitor TIFF de `DngPos.java` ficaram visíveis no pacote (sem mudança de comportamento; é para o módulo de fusão RAW).

sha256 `4e8fccdf2197312d…`. Backups `smali_patches/Dng.smali.antes_fix170`, `DngFocal.java.antes_fix170`, `DngPos.java.antes_fix170`. APK `04_apks_e_chave/camera_ultra_v013_fix170.apk` (inclui fix164 a fix169; não instalada).

## v0.13-fix169 (27/12/2026) — Guias de cinema 2,39:1 e de área segura (compilada, ainda não testada no aparelho)

sha256 `43ac930d83066b67…`. Backups `smali_patches/Guias.java.antes_fix169` e `GuiasCalc.java.antes_fix169`. Teste `testes/GuiasCalcTest.java` (23 de 23 no computador). APK `04_apks_e_chave/camera_ultra_v013_fix169.apk` (inclui fix164 a fix168; não instalada).

- Em "Grades e guias", duas opções novas no fim da lista: "Cinema 2,39:1" (escurece fora do quadro) e "Área segura (90% e 80%)". As escolhas já salvas não mudam.

## v0.13-fix168 (27/12/2026) — DNG do bracketing: autor, direitos, mm e compressão sem perdas (compilada, ainda não testada no aparelho)

sha256 `1ca6538db1e94d55…`. Backup `smali_patches/Bkt.java.antes_fix168`. Arquivos: `Bkt.java`, `DngPos.java` (novo), teste `testes/DngPosTest.java`. APK `04_apks_e_chave/camera_ultra_v013_fix168.apk` (inclui fix164 a fix167; não instalada).

- O DNG que o bracketing grava passa por um acabamento: autor e direitos (se preenchidos), distância focal em 35 mm da lente escolhida e mosaico comprimido sem perdas. Qualquer falha grava o original.
- No computador (5 DNG nossos, inclusive no layout do DngCreator): arquivos com 22 a 56% do tamanho, 0 pixel diferente, conferido por outro decodificador; o Adobe DNG Converter abriu as saídas.
- Correção antiga achada na revisão: voltar ao app no meio de um "Salvando 2/7" podia perder as fotos ainda na fila; agora o leitor só fecha depois que a fila termina.
- `debug.clone.dngpos=0` desliga o acabamento; `debug.clone.dngcomp=0` só a compressão.

## v0.13-fix167 (27/12/2026) — Distância focal em 35 mm gravada no DNG (compilada, ainda não testada no aparelho)

sha256 `6f7782249c50de38…`. Backup `smali_patches/Dng.smali.antes_fix167`. Arquivos: `Dng.smali`, `DngFocal.java`, `DngFocalCalc.java`, teste `testes/DngFocalCalcTest.java` (passou no computador). APK `04_apks_e_chave/camera_ultra_v013_fix167.apk` (inclui fix164 a fix166; não instalada).

- O DNG passa a levar a etiqueta 0xA405 (focal em 35 mm), com a mesma conta do rótulo "mm" da barra: 13, 23, 69, 115 e 25 (frontal), e o valor do zoom quando há recorte (o mosaico do RAW já vem cortado pela câmera, medido a 35 mm).
- Só no S25 Ultra. `debug.clone.dngf35=0` desliga.

## v0.13-fix166 (27/12/2026) — Textos dos menus (compilada, ainda não testada no aparelho)

sha256 `37fcfb253bf166c3…`. Backups `smali_patches/*.antes_fix166`. Arquivos: `Ajustes.java`, `MeusLuts.java`, `Ocultos.java`. APK `04_apks_e_chave/camera_ultra_v013_fix166.apk` (inclui fix164 e fix165; não instalada).

- As janelas agora têm o mesmo nome da linha que as abre ("Ícones e modos visíveis", "Frases dos comandos de voz").
- "Nenhum" virou "Automático" (velocidade mínima) e "Sem limite" (ISO máximo).
- Textos mais claros: "Fotografar ao encostar no botão", "Mostrar predefinições no modo Pro", "Mostrar Foto em movimento na câmera", "Adaptador de profundidade de campo (DOF)", avisos de LUT inválido e de predefinição salva.

## v0.13-fix165 (27/12/2026) — Indicadores da barra e predefinições do Pro dentro da câmera (compilada, ainda não testada no aparelho)

sha256 `4e4e8669b0da1c49…`. Backup `smali_patches/Ajustes.java.antes_fix165`. Arquivo: `Ajustes.java`. APK `04_apks_e_chave/camera_ultra_v013_fix165.apk` (inclui o fix164; não instalada).

- Mais ajustes > Modos > "Indicadores na barra": flash, temporizador, proporção e filtros (Foto), lanterna, resolução e exposição (Vídeo), e os de itens ocultos quando visíveis. Ficaram de fora as chaves que o mod já anula.
- Mais ajustes > Modos > "Predefinições do Pro": salvar os ajustes atuais do Pro, renomear e apagar (com confirmação), pelo provedor da própria câmera.
- Eram as duas funções que só existiam no Camera Ultra Assistant. Revisor: sem achados (leitura do código). `debug.clone.indicadores=0` esconde as duas.

## v0.13-fix164 (27/12/2026) — Submenu "Otimizar zoom digital" (compilada, ainda não testada no aparelho)

sha256 `0e29ba5cd18ee226…`. Backup `smali_patches/Ajustes.java.antes_fix164`. Arquivo: `Ajustes.java`. APK `04_apks_e_chave/camera_ultra_v013_fix164.apk` (não instalada: o celular está fora).

- Mais ajustes > Zoom e lentes: as chaves de melhoria de zoom passaram para o submenu "Otimizar zoom digital" ("Reforço no zoom" e "Processamento da câmera no zoom (IA)").
- `debug.clone.menuzoom=0` volta às duas chaves soltas.

## v0.13-fix163 (27/12/2026) — Focal padrão da traseira quando o app abre na frontal (instalada e conferida)

sha256 `9e6ac3daeb4702e5…`. Backup `smali_patches/Fx.java.antes_fix163`. Arquivo: `Fx.java`.

- Abrindo na frontal, a "Distância focal padrão (Foto)" fica guardada e é aplicada ao virar para a traseira (antes se perdia).
- Fusion Cam: chave nova para a focal lembrada.
- Conferido: teste de fumaça (todos os botões de zoom no Foto e no Vídeo, traseira e frontal; Vídeo Pro abre), 0 falhas.

## v0.13-fix162 (27/12/2026) — Fusion Cam e focal padrão na frontal (instalada e conferida)

sha256 `7aca5d726734e111…`. Backups `smali_patches/*.antes_fix162`. Arquivos: `Fx.java`, `Ajustes.java`.

- Fusion Cam na frontal: um botão que alterna 25, 30 e 35 mm (o 1,4x sai da barra), com a focal lembrada.
- "Distância focal padrão (Frontal)": aplicada na primeira vez que a frontal fica ativa.
- Rótulos em milímetros também na frontal (base 25 mm), conforme o modo de rótulos escolhido.
- Corrigido antes de fechar (revisor): uma focal pendente da frontal poderia ser gravada na traseira.
- Conferido: 25 → 30 → 35 → 25 mm; padrão de 35 mm abre em 35 mm; traseira segue em 23 mm; 0 falhas.

## v0.13-fix161 (27/12/2026) — Fusion Cam e distância focal padrão (instalada e conferida)

sha256 `8d307e575ae497b3…`. Backups `smali_patches/*.antes_fix161*`. Arquivos: `Fx.java`, `Ajustes.java`, `x9/c.smali`, `ZoomLensListView.smali`.

- "Fusion Cam" (desligada por padrão): tocar de novo no botão de zoom escolhido alterna 13/16/18, 23/28/35 e 115/230 mm; o atalho 10x (e o 1,5x) sai da barra; o botão 5x continua marcado em 10x; cada lente lembra a focal escolhida (Foto e Vídeo separados). Só no Foto e no Vídeo, traseira.
- "Distância focal padrão" (era "Zoom ao abrir"), separada para Foto e Vídeo.
- Barra superior: os três ícones do fix160 entram depois da roda de cor, do microfone e da engrenagem (contagem de vagas correta).
- Corrigidos antes de fechar (revisor e teste): outros modos perderiam o atalho 10x; o Vídeo usaria a focal da Foto; a frontal consumiria a focal do Vídeo; 8K; botão sem marca em 10x.

## v0.13-fix160 (27/12/2026) — Brilho máximo, grades e controles Pro na barra superior (instalada e conferida)

sha256 `a2156631b4534ba1…`. Backups `smali_patches/*.antes_fix160`. Arquivos: `Fx.java`, `Brilho.java`, `Guias.java`, `l9/j0.smali`, `bc/l.smali`, `ac/i.smali`, `public.xml`, `strings.xml` (en e pt-BR), 9 desenhos `clone_*`.

- Três ícones novos na barra superior (Foto e Vídeo): brilho máximo (amarelo quando ligado), grades e guias (abre a lista; amarelo quando há grade, guia ou nível) e Controles Pro (mostra/esconde a barra ISO/velocidade/EV/foco/WB; ao esconder, o que estava manual volta ao automático). `debug.clone.iconesbarra=0` volta aos botões flutuantes; ícone que não couber fica flutuante.
- Achados no teste e corrigidos antes de fechar: o vigia da barra Pro a reexibia; o ícone não acendia com a grade 3×3 (desenhada pelo app); queda ao tocar em Controles Pro (a preferência volta como texto; e comando sem submenu não pode devolver "não tratado").
- Pendente: conferir na frontal e no Video Pro; contagem de vagas no Vídeo entra antes da roda de cor e do microfone (corrigido no fix161).

## v0.13-fix159 (27/12/2026) — Roda de zoom em arco (instalada e conferida)

sha256 `67d88b17cd82c2e9…`. Backups `smali_patches/*.antes_fix159`. Arquivos: `Fx.java`, `ZoomTickSlider.smali`.

- Ao arrastar sobre os botões de zoom, as marcas do controle do app aparecem num arco, com as pontas em degradê. Gesto, toque tátil, valores e fechar ao soltar são os do app. `debug.clone.rodazoom=0` volta reto.

## v0.13-fix158 (27/12/2026) — Lente escolhida em amarelo na barra de zoom (instalada e conferida)

sha256 `a8ce0f986a6a8dea…`. Backup `smali_patches/Fx.java.antes_fix158`.

- O texto do botão escolhido fica amarelo (`#FFD500`), no Foto, no RAW e no Vídeo Pro; os outros seguem brancos. `debug.clone.zoomamarelo=0` volta ao branco.

## v0.13-fix157 (27/12/2026) — Lista única de taxa de bits do vídeo e "mm" centralizado (instalada e conferida)

sha256 `7134ec0a985532b4…`. Backups `smali_patches/*.antes_fix157`. Arquivos: `Fx.java`, `Ajustes.java`, `d9/s.smali`, `res/xml/advanced_recording_options_categorized.xml`.

- **Mais ajustes > Vídeo > Taxa de bits do vídeo:** Baixa (0,5x), Média (0,75x), Padrão, Alta (a tabela "alta taxa" do app) e Máxima (1,5x dela), com os Mbps da resolução escolhida. O interruptor "Vídeos com alta taxa de bits" saiu da tela avançada (a lista manda nele). APV fica como o app define.
- Os Mbps usam a mesma tabela da última gravação (AVC, HEVC econômico, HDR…).
- Rótulos em mm: o botão escolhido usa o mesmo alinhamento dos outros (centralizado).
- Conferido: gravação 4K30 em Máxima = 140,5 Mbps; em Padrão = 34 Mbps (ffprobe). Um revisor achou três problemas no diff (teto cortando o APV, lista fora de sincronia com o ajuste, Mbps sem considerar o formato); corrigidos antes de publicar no aparelho.

## v0.13-fix156 (27/12/2026) — Rótulos de zoom: "mm" pequeno, modo híbrido e focais no lugar de UW/W/T/ST (instalada e conferida)

sha256 `f9a4cc495ca37a35…`. Backups `smali_patches/*.antes_fix156`. Arquivos: `Fx.java`, `Ajustes.java`, `ZoomLensNameButton.smali`, `SimulSeletor.java`.

- Barra em mm: número com "mm" pequeno embaixo (`13` / `mm`).
- "Lentes em mm" virou a lista **Rótulos da barra de zoom**: X, Milímetros ou Híbrido (X; ao tocar, mm por 1,2 s). Quem tinha a chave ligada fica em Milímetros.
- UW/W/T/ST viram 13/23/69/115 mm (ou 0,6x/1x/3x/5x) no Foto com RAW e nos botões do Pro e Vídeo Pro.
- Painel da Simultânea com fundo opaco.
- Conferido no aparelho: Foto, Foto com RAW, Vídeo Pro e o híbrido (toque no 2x mostrou 46 mm e voltou para 2x). Um revisor do diff achou um caso em que o rótulo poderia ficar preso em mm; corrigido antes de instalar.

## v0.13-fix155 (27/12/2026) — Zoom ao abrir sem salto, painel da Simultânea, uma cópia só e DNG comprimido por padrão (instalada e conferida)

sha256 `993905dd479de1ab…`. Backups `smali_patches/*.antes_fix155`. Arquivos: `Fx.java`, `vc/j.smali`, `Recorte.java`, `SimulSeletor.java`, `DngComp.java`.

- **Zoom ao abrir:** gravado dentro da troca de modo do app (`vc/j.Z`), antes de a prévia abrir. No log: 136 ms depois do toque no ícone e antes do primeiro quadro; 35 mm coerente no botão, na imagem e no visor. `debug.clone.zoomabrir=0` desliga.
- **Simultânea:** painel maior e nas cores do One UI; "3ª lente" aparece mesmo com a frontal (apagada, com o motivo); em pé o rótulo fica acima dos botões (antes a linha passava da largura). Conferido em pé pelas medidas da tela.
- **Cópia no outro formato:** no máximo uma por gravação (confere o nome antes) e cada estado vai para o log. Teste 0,6x + 1x + 3x: A, B, C e **uma** cópia.
- **DNG sem perdas ligado por padrão** (`debug.clone.dngcomp=0` desliga): 25,1 → 6,1 MB em 487 ms.
- Um revisor automático do diff achou dois defeitos antes da instalação (miniatura esticada e botão espremido), corrigidos.

## v0.13-fix154 (27/12/2026) — Mais ajustes em cartões, como as Configurações (instalada e conferida)

sha256 `c24934d01857d3c6…`. Backup `smali_patches/Ajustes.java.antes_fix154`. `debug.clone.cartoes=0` volta ao visual anterior.

- Um cartão por seção, cores e medidas lidas da tela nativa, divisores finos, valor escolhido em azul, sem setas e a linha inteira responde ao toque.
- Categorias: `Zoom` e `Lentes e zoom` viraram `Zoom e lentes`; atalhos de zoom e câmera frontal ganharam cartão próprio. Os mesmos 76 itens de antes, só reorganizados.
- Conferido rolando a tela inteira no aparelho (modo escuro) e ligando/desligando um item pelo toque na linha; nenhum erro fatal. Modo claro não conferido.

## v0.13-fix153 (27/12/2026) — DNG sem perdas com um terço do tamanho (desligado até o teste com foto)

Novos `br/clone/Ljpeg.java` e `br/clone/DngComp.java`; duas chamadas em `br.clone.Dng.write` (backup `smali_patches/Dng.smali.antes_fix153`). Chave `debug.clone.dngcomp=1` liga.

- O DNG do app é Bayer 16 bits sem compressão (24 a 25 MB). Agora ele pode ser gravado num temporário e passado para a galeria em JPEG sem perdas (`Compression 7`), linha a linha (a foto não fica inteira na memória).
- No PC, com o Adobe DNG Converter decodificando cada arquivo: 9 de 9 idênticos amostra por amostra (8 fotos nossas e 1 com saltos extremos de 16 bits); 25 MB viram 6 a 9 MB (a mais ruidosa, 15 MB). Ruído puro não é comprimido.
- Revisão somente leitura achou três riscos na primeira versão (regravar no próprio arquivo); a versão final não regrava: se algo falhar, vai o original ou o item fica pendente.
- **No aparelho (27/12 09h32):** foto RAW de teste: 25.084.544 → 6.127.672 bytes em 480 ms; o Adobe DNG Converter abriu o arquivo (`Compression 7`, vinhetagem e perfil de ruído mantidos). Falta ligar por padrão no próximo build.

## v0.13-fix152 (27/12/2026) — Visor de lente em três linhas e frontal que se solta sozinha (instalada)

sha256 `92949e07f8c512ff…`. Backups `LenteCalc/LenteInfo/Ajustes.java.antes_fix152.java`.

- **Exposição da frontal presa:** reproduzida com EV +4 e volta a 0 (ficava em 16 ms, ISO 800, cerca de 8 vezes clara, "procurando"). Não soltavam: desligar/religar o automático, EV ±1, precapture, trava de AE, manual por 2 s. **Soltou: mudar a área de medição** (empurrão tipo 3), que passa a ser a primeira tentativa; o "desliga e religa" (tipo 8) é a segunda.
- Visor perto do histograma: `F1.7 · 23 mm` numa linha e o tipo de zoom embaixo, em letra menor (digital continua amarelo). Novo interruptor **Mais ajustes > Zoom > Visor de lente** (`clone_visor_lente`).
- Conferido no aparelho: 8 voltas de EV +4 a 0 na frontal terminaram certas (8 ms, ISO 160 a 200; antes travava 2 em 2) e a sequência +2, 0, −2, 0 obedeceu; nenhum erro fatal.

## v0.13-fix151 (27/12/2026) — Sem os ícones ± e WB repetidos no Foto (incluída na fix152)

Backup `Fx.java.antes_fix151.java`.

- No Foto os ícones de exposição e balanço de branco saem da barra de cima (já estão na barra de ajustes; em cima piscavam e deixavam buraco). `debug.clone.evwbcima=1` traz de volta.

## v0.13-fix150 (27/12/2026) — Ajustes visuais rápidos pedidos pelo dono (incluída na fix152)

Backups `*.antes_fix150.*`.

- Borda vermelha de gravação acompanha o canto arredondado da tela, um pouco mais grossa.
- Ícones de estabilização e trava de horizonte da barra em 83% do tamanho.
- O botão do olho ("Esconder os controles") fica desligado por padrão (`debug.clone.esconder=1` liga): o nativo de ocultar controles faz o mesmo.
- Visor: "ÓTICO NATIVO" e "RECORTE ÓTICO" no lugar de "ZOOM ÓPTICO" e "RECORTE ÓPTICO".

## v0.13-fix149 (27/12/2026) — Exposição congelada depois de mexer no EV (incluída na fix152)

Backups `AeVigia.java.antes_fix149.java` e `Fx.java.antes_fix149.java`. Chaves `debug.clone.aevigia`, `aetipo`, `aekick`.

- Traseira: voltar de +2 a 0 ficava claro. O vigia mandava precapture no meio da mudança de EV e travava o medidor.
- O vigia agora espera o EV parar, só age se o medidor ficar parado "procurando" ou se o EV mudou e a exposição não, não age com toque, trava ou manual, e também roda durante a gravação (antes não rodava).
- Conferido: traseira voltou certa nas repetições; vídeo da frontal gravando com EV +2, 0, −2, 0 respondeu certo, a 30 fps sem quadro perdido.

## v0.13-fix148 (27/12/2026) — Grade 3×3 na Gravação simultânea (instalada)

sha256 `ac134f4d86a57aef…`. Backup `Guias.java.antes_fix148.java`.

- Na Simultânea a opção "Grade 3×3 (terços)" não desenhava nada: ela dependia da grade do app original, que não aparece nesse modo. Agora a camada de guias desenha os terços em cada imagem (só nesse modo).
- Em Mais ajustes, o aviso da Foto em movimento passa a citar o nome certo do item ("Ícones e modos visíveis").
- Conferido no aparelho, com luz do dia: linhas nas duas imagens; "Nenhuma" restaurada; nenhum erro fatal.

## v0.13-fix147 (27/12/2026) — Atalhos de zoom em mm, à escolha (instalada)

sha256 `534ceea2a63c27a3…`. Backups `Fx.java.antes_fix147.java` e `Ajustes.java.antes_fix147.java`.

- Em **Mais ajustes > Zoom > Lentes em mm na barra de zoom** (desligado por padrão): a barra da câmera traseira mostra 13, 23, 35, 46, 69, 115 e 230 mm no lugar de 0,6 a 10. Preferência `clone_zoom_mm`. A frontal e a régua que abre ao segurar um botão continuam em X.
- Conferido no aparelho: ligar e desligar vale ao voltar das configurações, sem reabrir o app; a frontal continua em X; o botão ativo mostra em mm o zoom do momento; nenhum erro fatal.

## v0.13-fix146 (27/12/2026) — EV negativo da frontal no escuro escurece a cada passo (instalada)

sha256 `78ca9706fecdce7a…`. Backup `EvNegativo.java.antes_fix146.java`. Chave `debug.clone.evnegtempo` (ligada; 0 volta).

- No escuro o automático usa cerca de 1/12 s. Abaixo de −0,7 o modo manual do EV limitava o tempo a 1/30 s, o ISO batia no teto (3200) e de −0,7 a −2 a imagem quase não mudava. Agora, **só na Foto**, o manual mantém o tempo do automático e baixa o ISO (nos modos de vídeo nada muda, para não perder quadros por segundo).
- Medido no escuro, brilho médio do miolo da prévia: EV 0 13,6; −0,7 13,0; −1,3 10,7; −2 8,1; −3 4,7; −4 2,5 (antes, −2 ficava praticamente igual a 0). Foto salva em −2: ISO 1250 1/13 (em 0: ISO 3200 1/12).
- O passo −0,7 ainda muda pouco no escuro: o ISO já está no teto.

## v0.13-fix145 (27/12/2026) — Círculo preto no flash frontal e queda do driver ao disparar durante a troca de lente no Noturno (instalada)

sha256 `b101ccd38feff6e3…`. Backups `Fx.java.antes_fix145.java` e `q8_o.antes_fix145.smali`.

- **Flash de tela da frontal:** círculo preto em volta do furo da câmera (`Fx.flashCirculo`; `debug.clone.flashcirculo` = diâmetro em vezes o do furo, padrão 3; 0 desliga). Conferido: 210 px centrados no furo.
- **Queda achada no teste:** no Noturno, trocar de 3x para 5x e disparar 0,45 s depois derrubava o processo de câmera do driver (SIGSEGV, "Erro na câmera"). Agora, com o zoom pedindo uma lente e o driver ainda na outra (`noiteTrocandoLente`), ou com a sessão na ordem de outra lente (também na 1x), sai foto simples.
- **Duas revisões do código novo:** não reabrir a câmera com foto ou timer em andamento (`disparo()` em `q8.o.x`, onde o app aceita a foto) nem com a cortina ou um diálogo por cima (espera o foco voltar); no máximo 6 reaberturas em 30 s, a 7ª espera a janela; a vaga só vale se a saída existir na lista.
- **Conferido no aparelho:** 1x→3x, 3x→5x, 5x→1x e 1x→0,6x disparando logo após a troca: todas salvas, sem queda. Parado em 0,6x, 2x, 4,3x e 10x (e 1x/3x): 20 quadros, 0 recusas. Cortina: reabriu 0,48 s depois de fechar. Nove trocas seguidas: limite respeitado. Fumaça: Foto 0,6/1/3/5, frontal e um vídeo, 0 FATAL.
- Toque no obturador durante a animação de zoom é recusado pelo próprio app (comportamento de fábrica).
- Medido e descartado: levar a foto de 1 s sem RAW pelo caminho de quadro único (`debug.clone.longarapida`, desligada na fix145, fora do código fonte daqui em diante). Do obturador ao arquivo são 4,1 s nos dois caminhos: sem RAW a foto é o próprio quadro da prévia (mesmo carimbo de tempo), que roda em quadros de 1 s; com a prévia curta ela sai em 1/15. O pedido já desliga o ZSL e o fluxo da Samsung usa o quadro da prévia mesmo assim. Com RAW ligado a prévia fica curta e a foto sai certa.

## v0.13-fix144 (27/12/2026) — Noturno empilhado em todas as lentes traseiras, conferido contra a câmera da Samsung (instalada)

sha256 `a75d3f31784dd357…`. Backup `Fx.java.antes_fix144.java`; smali alterados desde a fix139 em `02_codigo_fonte/smali_depois_fix139/`.

- **Antes:** na 0,6x, 3x e 5x o Noturno fazia uma foto simples (na 5x saía quase preta).
- **Causa:** o driver só empilha a saída RAW que está na primeira vaga da lista, e lá ficava sempre a da 1x.
- **Agora:** a lente em uso vai para a primeira vaga; ao trocar de lente no Noturno a câmera fecha e reabre (cerca de 1 s). `debug.clone.noitevaga=0` desliga; `noitevaga5=0` tira só a 5x.
- **Conferido no aparelho (cena escura, celular parado):** Máximo com 20 quadros em 1x, 0,6x e 5x; automático com 11/14 quadros nas quatro lentes, sem nenhum quadro recusado; cinco trocas de lente seguidas; frontal no Noturno sem mudança; foto nas quatro lentes e na frontal e barra do Vídeo sem queda.
- **Comparação com o Noturno da Samsung (mesmos valores):** exposição igual nas quatro; 1x e 3x equivalentes; 5x equivalente (a da Samsung também puxa ao verde nessa cena); 0,6x igual ou mais nítida depois que o foco assenta. Disparar logo após a troca pode sair menos nítido, e uma 5x em uma série saiu escura (não repetiu em quatro tentativas).

## v0.13-fix143 (27/12/2026) — Disparo silencioso e recorte do flash frontal (desligados), ícones da barra do Vídeo

- `debug.clone.mudo=1`: cala obturador e avisos (`a8/v.smali`). `debug.clone.flashfuro`: aumenta o círculo preto do flash frontal. Ambos desligados até o dono testar.
- `debug.clone.barraestavel` (ligado): ícones da barra de cima que ficavam invisíveis no Vídeo são restaurados.
- Rascunhos feitos pelo Gemini e conferidos antes de aplicar.

## v0.13-fix142 (27/12/2026) — EV negativo da frontal volta sozinho ao retornar ao app; marca das saídas RAW no Noturno (teste, desligada)

Backups `PhotoMakerBase.antes_fix141.smali`, `Fx.java.antes_fix141.java`, `EvNegativo.java.antes_fix142.java`.

- **Defeito criado pela fix140, corrigido:** com EV abaixo de −0,7 na frontal, sair do app e voltar deixava o número na tela mas a imagem clara (a medida era descartada e nunca refeita). Agora o app mede com EV 0 por um instante e reaplica o manual (`debug.clone.evneg`). Conferido no escuro: registro "medida refeita" e manual reaplicado; sem queda.
- **Noturno fora da 1x (`debug.clone.noiteopcao`, desligada):** a saída RAW passa a ser marcada com o número do sensor, como na câmera oficial. Testado com os valores exatos da oficial: a configuração fica idêntica, mas o driver continua recusando 10 de 11 quadros (câmera 0; a oficial usa a 20, só de sistema). Fica desligado.

## v0.13-fix140 (27/12/2026) — Quatro defeitos achados em revisão e quadro de informações segue o histograma (instalada)

sha256 `caec4eaae9698b62…`. Backups `Simul3/EvNegativo/LenteInfo/Histo.java.antes_fix140.java` em `02_codigo_fonte/smali_patches/`.

- **Simultânea com 3 lentes (`Simul3`):** gravação cancelada não publica mais o arquivo da 3ª lente; se a junção do som falhar, o arquivo temporário é guardado e tentado de novo por até 7 dias (antes era apagado); codificador morto sai dos pedidos; a busca do arquivo A tem limite de data dos dois lados.
- **EV negativo da frontal (`EvNegativo`):** depois de uma pausa de mais de 3 s sem quadros (app em segundo plano), a exposição manual antiga é descartada em vez de reaplicada.
- **Quadro de informações (`LenteInfo`):** acompanha o histograma quando ele muda de lugar (por exemplo ao virar o celular para o outro lado; antes ficava cortado embaixo).

Conferido: quadro segue o histograma aberto, fechado e reaberto; 3 lentes 0,6x+1x+3x gravam 29,8 fps sem falhas e com som; com o aparelho virado para o outro lado, o menu Formato, a Simultânea e a cópia vertical (1080×1920, PSNR 42,5 dB contra o original) estão certos. **Não exercitado no aparelho:** os caminhos de cancelar e de falha na junção, e o EV negativo depois de sair e voltar ao app.

## v0.13-fix139 (27/12/2026) — Submenus da barra não ficam mais por baixo do quadro de informações (instalada e conferida)

sha256 `25903f99cd3e350d…`. Chave de sempre: `debug.clone.lenteinfo=0` (sem o quadro).

- **Defeito nosso:** com o aparelho deitado, o quadro sob o histograma (abertura, distância, aviso de zoom; no Vídeo também formato e áudio) desenhava por cima dos submenus da barra (temporizador, gravação dupla). Agora ele some enquanto um submenu está aberto (`br/clone/LenteInfo.java`).
- **Conferido no aparelho:** temporizador no Foto e gravação dupla no Vídeo, aberto e depois de escolher.
- Cópia anterior: `02_codigo_fonte/smali_patches/LenteInfo.java.antes_fix139.java`.

---

## v0.13-fix138 (27/12/2026) — Frontal: EV negativo passa a escurecer de verdade (instalada e conferida)

sha256 `d6382ac0dbecb2bc…`. Chave: `debug.clone.evneg=0` volta a deixar só o ajuste automático da câmera.

- Queixa do Ique: o EV− da frontal escurecia muito pouco.
- O código já existia desde a fix124/fix129, desligado por não ter sido medido. Medido agora e ligado por padrão (`br/clone/EvNegativo.java`): a partir de −0,7 EV a exposição passa a ser manual, calculada da exposição que estava na tela; volta ao automático a partir de −0,3.
- **Medido** (frontal, cena escura, brilho médio do meio da prévia): EV 0 = 24; EV −4 só pelo automático = 12 (o ISO caía de 2500 para 1000 e parava aí); com a correção = 6. Vídeo gravado: 25,8 no 0 e 4,6 no −4. Foto salva em −3,5 com ISO 1000 a 1/30, cerca de 3 pontos abaixo do 0. Traseira não passa por esse código.
- **Limites:** com EV abaixo de −0,7 a exposição fica travada e não acompanha mudança de luz; no escuro o EV+ não clareia (sensor no máximo); com luz boa não foi medido.
- Cópia anterior: `02_codigo_fonte/smali_patches/EvNegativo.java.antes_fix138.java`.
- Conferido no mesmo dia, sem mudança de código: a gravação dupla do Vídeo mostra as duas aberturas sem alternar; o painel Formato deitado mostra SDR/HDR/LOG; **LOG com a gravação dupla do Vídeo não funciona** (`debug.clone.logdupla=1` deixa a prévia presa; fica desligado, como a Samsung faz).

---

## v0.13-fix137 (27/12/2026) — Simultânea: cópia da 2ª lente no outro formato, vertical ⇄ horizontal (instalada e conferida)

sha256 `6e2a678a8d3fd67a…`. Chave: `debug.clone.vh=0` (sem a opção).

- Pedido do Ique: gravar uma lente na vertical e outra na horizontal.
- No seletor de lentes da Simultânea há **"Cópia da de baixo (ou de cima) em pé ⇄ deitada": Não / Sim**, desligada de fábrica e salva. Ao parar, o app faz do `_B` um arquivo a mais, `..._B_vertical.mp4` (ou `_B_horizontal.mp4` se a gravação foi em pé), com a faixa central do quadro (1215×2160 de um 4K, salva em 1080×1920; de um 1080p sai 608×1080), com o mesmo áudio, cor, rotação e local. Os originais e a câmera não mudam durante a gravação (`br/clone/Recorte.java`, novo).
- Linhas tracejadas sobre a prévia da 2ª lente mostram o que vai para a cópia (`Guias.java`).
- É um recorte depois de gravar, e não uma segunda saída ao vivo: a câmera não oferece tamanho em pé, então o outro formato seria recorte de qualquer forma.
- **Consertos que vieram junto:**
  - Com a tela deitada para um dos lados, a prévia põe a 2ª lente em cima e o seletor continuava dizendo "Em cima" para a 1ª. Agora os rótulos acompanham.
  - O áudio do `_C` (fix135) saía atrasado de 0,1 a 0,27 s (`Simul3.java`).
- **Conferido no aparelho** (deitado): 4K em HDR, SDR e LOG; 1080p 60; par com a frontal; com a 3ª lente (quatro arquivos); cópia comparada quadro a quadro com o recorte do original (PSNR 43 a 49 dB; 38 dB com a frontal), com o mesmo número de quadros e o mesmo instante de início do vídeo; clipe de 36 s com pausa (cópia pronta em 7 s); gravação começada enquanto a cópia anterior era feita, sem quadro perdido em nenhum arquivo; linhas ligando e desligando; fumaça na Foto e no Vídeo.
- **Não conferido:** gravação com o aparelho em pé (`_B_horizontal`) e deitado para o outro lado (o sensor de posição não se simula); clipes de muitos minutos. **Limite:** a cópia é feita pelo próprio app, sem serviço em segundo plano (cerca de 1 s para cada 5 s de 4K 30); se o sistema encerrar o app antes de terminar, fica sem a cópia, e os originais não são afetados.
- Arquivos: `br/clone/Recorte.java` (novo), `Fx.java`, `SimulSeletor.java`, `Guias.java`, `Simul3.java`. Cópias anteriores: `02_codigo_fonte/smali_patches/{Fx,SimulSeletor,Guias,Simul3}.java.antes_fix137.java`.

---

## v0.13-fix136 (27/12/2026) — Aparelho deitado: abertura, distância e aviso de zoom voltam para baixo do histograma (instalada e conferida)

sha256 `091a3fc47c9ac7d2…`. Chaves de sempre: `debug.clone.lenteinfo=0` (sem o quadro), `debug.clone.recorte=0` (sem o aviso).

- **Defeito nosso:** deitado numa das duas posições, o quadro ia para **cima** do histograma e saía da tela; só a última linha aparecia, cortada. A camada do app fica sempre em pé, então "embaixo de quem olha" é um lado diferente em cada giro, e o código tratava só um. `LenteCalc.canto` agora cobre os quatro giros.
- O histograma encostava no botão de brilho na mesma posição; passa a deslizar o suficiente para não encostar (`LenteInfo.afastarDoBrilho`).
- **Conferido no aparelho** (deitado, na posição em que o defeito aparecia): Foto em 1x e em 10x, histograma aberto e fechado, e Vídeo (com 4K, HDR, tempo restante e medidor de áudio). **Não conferido:** em pé e deitado para o outro lado (o sensor de posição não se simula).
- Arquivos: `br/clone/LenteCalc.java`, `LenteInfo.java`, `Brilho.java`. Cópias anteriores: `02_codigo_fonte/smali_patches/LenteCalc.java.antes_fix136.java` e `LenteInfo.java.antes_fix136.java`.

---

## v0.13-fix135 (27/12/2026) — Simultânea: 3ª lente gravando em arquivo próprio (instalada e conferida)

sha256 `2e3f5cf664428369…`. Chave: `debug.clone.simul3` (0 desliga o recurso; 2 força a 3ª lente também em 60 fps).

- Pedido do Ique: gravar na Simultânea com 3 lentes.
- No seletor de lentes da Simultânea há uma linha nova, **"3ª lente (até 30 fps)"**: Não, 0,6x, 1x, 3x, 5x. Aparece só com duas traseiras; as lentes já usadas ficam apagadas; a escolha fica salva. Com o aparelho deitado as miniaturas ficaram mais baixas para a linha caber.
- A 3ª lente **não tem prévia**. Grava `..._C.mp4` com o mesmo tamanho, quadros e cor do `_A` (HDR, SDR ou LOG), e áudio, rotação e local copiados do `_A`. Ao começar a gravar, um aviso diz qual lente está indo junto.
- Como funciona: a lente entra na sessão como mais uma saída física ligada a um codificador próprio (`br/clone/Simul3.java`). Ela fica em todos os pedidos, também na prévia, porque o sensor parado entre duas gravações fazia a segunda ser cancelada; fora da gravação o codificador fica suspenso.
- **Só em 24 e 30 fps:** com os três sensores em 60 fps a câmera entrega 44 a 52 quadros a todas as saídas (prévia e arquivos), medido com e sem a 3ª lente. Em 60 ela fica fora da sessão e o app avisa.
- **Conferido no aparelho:** 0,6x, 1x, 3x e 5x como 3ª lente; 4K em HDR, SDR e LOG; 1080p 60 (sai só com duas); pausa e retomada; gravações seguidas; trocas de cor e de par; sair do modo e voltar; 40 s em 4K 30 com 1 quadro perdido em 1188 (sem a 3ª lente, nenhum) e 40 s em 4K 24 com 3 em 956; nenhuma queda; fumaça no Vídeo e na Foto (traseira e frontal).
- **Defeito desta versão, corrigido na fix137:** o áudio do `_C` saía **atrasado de 0,1 a 0,27 s**. O app começa o vídeo do `_A` depois do áudio; a ferramenta usada para medir não mostra essa diferença e o código não a descontava.
- **Limites:** o áudio do `_C` é alinhado por cálculo e pode errar até cerca de 0,1 s (medido piscando a lanterna); os testes foram com aquecimento nível 2 e bateria entre 41 e 42 °C, e nenhum clipe passou de 40 s; em LOG o `_C` sai em 10 bits BT.2020 com a curva rotulada como BT.709 (o `_A` não declara curva).
- Arquivos: `br/clone/Simul3.java` (novo), `br/clone/Fx.java`, `br/clone/SimulSeletor.java`. Cópias anteriores: `02_codigo_fonte/smali_patches/Fx.java.antes_fix135.java` e `SimulSeletor.java.antes_fix135.java`.

---

## v0.13-fix134 (26/12/2026) — Simultânea: outros tamanhos e quadros no painel Formato do próprio app (instalada e conferida)

sha256 `ae7058eb97dde88b…`. Chave: `debug.clone.simulmenu=0` volta ao botão que alternava FHD/UHD.

- Pedido do Ique: gravar na Simultânea em outros tamanhos e quadros, **pelo menu do próprio app** (uma grade criada antes foi recusada e removida).
- O botão de tamanho da Simultânea passa a usar o mesmo comando do botão do Vídeo (tabelas do app `d8/q.b` e `ba/i.f`) e abre o painel **Formato** (`ha/h0`), que lê e grava o ajuste da Simultânea (`Fx.painelSimul`, gancho no começo de `ha/h0.start`). Os quadros por segundo da sessão vêm do tamanho escolhido (`Fx.simulQuadros`).
- Com duas traseiras: 4K 24 e 30, 1440p 30, 1080p 24, 30 e 60, 720p 30. Com a frontal no par: só 4K 30 e 1080p 30 (um formato só de traseiras vira o de 30 sozinho).
- **Conferido no aparelho** (dois arquivos por gravação, lidos com ffprobe): os 7 formatos em 0,6x + 1x, em HDR; 1080p 60 e 4K 24 em 3x + 5x; 1080p 30 com a frontal; SDR (BT.709) e LOG pela linha Cor; 18 trocas seguidas sem falha; fumaça na Foto (todas as lentes e a frontal) e no Vídeo, sem queda.
- **4:3 e 1:1 ficaram de fora:** o app aceita o ajuste, mas a sessão não monta e o botão de gravar para de responder até reabrir. Proporções dependem do recorte próprio (junto do vertical + horizontal).
- **Visto uma vez cada, sem repetir:** prévia preta ao trocar para 720p (voltou ao reabrir) e um intervalo de 1,6 s num clipe 4K HDR de 12 s (os dois seguintes, sem intervalo; aparelho em aquecimento nível 2).
- **Corrigido junto:** no painel Formato, deitado, o tamanho e os fps em uso não apareciam marcados (defeito nosso, também no Vídeo): `Fx.marcarTamanho`.
- Arquivos: `br/clone/Fx.java`, `smali_classes2/ha/h0.smali`. Cópias anteriores: `02_codigo_fonte/smali_patches/Fx.java.antes_fix134.java` e `ha_h0.smali.antes_fix134.smali`.

---

## v0.13-fix133 (26/12) — Barra do Pro no modo Vídeo (instalada e conferida)

sha256 `0144aac88d4cd38a…`.

- Pedido do Ique: os controles manuais no Vídeo usam a **barra nativa do Pro** (a mesma do FOTO), sem criar outra.
- ISO, velocidade, EV, foco e WB no Vídeo. A velocidade não passa de um quadro (a 30 quadros o mais lento é 1/30; a 60, 1/60) e o ISO automático compensa; acima de 60 quadros a barra não aparece. FOTO e VÍDEO não herdam o ajuste um do outro. Chave `debug.clone.videomanual` (0 tira).
- **Queda corrigida:** tocar na velocidade no Vídeo fechava o app (`Index 20 out of bounds`): o seletor montava a faixa pela tabela da Foto (longa) e lia os nomes na tabela do Vídeo (20 posições). Agora `ge/h` e `ge/o` consultam o modo na hora (`Fx.proVideoLista`) e a faixa e os rótulos são refeitos ao trocar de modo ou de FPS (`Fx.seletorRefazer`). Cópias: `smali_patches/ge_h*`, `ge_o*`.
- No Vídeo a barra é trazida para a frente da tela do modo (`Fx.proFrente`).
- Modo Macro: o item MACRO agora some do menu MAIS da frontal (o app voltava a mostrá-lo depois de montar o menu); na traseira continua.
- Conferido no aparelho: seletor abre e aplica nos cinco controles no Vídeo (pedido lido do log), ajuste de ISO durante a gravação, 30 e 60 fps (120: a barra some e volta ao baixar), frontal (1/30 a 1/8000), troca FOTO↔VÍDEO arrastando até as duas pontas, zoom, grades e toque para focar com a barra na tela; nenhuma queda na rodada final.

## v0.13-fix132 (26/12) — Modo Macro (instalada e conferida; o menu da frontal foi corrigido e conferido na fix133)

sha256 `07589b09c588a124…`.

- Nome **Macro** nos 98 idiomas e ícone de flor (os identificadores internos `FOOD` do app continuam: são usados em centenas de pontos).
- Sem os botões de desfoque e temperatura; o desfoque em círculo fica desligado (`hd/d.O1`).
- Controle sempre visível com **lanterna** (vale também para a foto) e **foco manual** (perto → ∞). Novo `Macro.java`.
- Zoom: abre em **2,5×** e não desce de **2×** (botões, roda e pinça). Na ultrawide, 2,5× = 57 mm, um recorte de 4,4×: o visor mostra "ZOOM DIGITAL" e a perda de qualidade é grande. Ao sair, o FOTO recebe de volta o zoom que tinha.
- Só na traseira: aberto pela frontal o app troca para a traseira; o item MACRO do menu MAIS da frontal é ocultado (`Macro.item`, ainda sem confirmação no aparelho).
- Corrigida no caminho: esconder os botões menores que o zoom atual derrubava o app (`ZoomLensListView` exige um botão menor ou igual ao valor atual).
- Chaves: `debug.clone.macrobarra` (0 tira o controle), `macrozoom` (2.5), `macromin` (2), `macroblur` (1 devolve o desfoque).
- Conferido: entrar e sair pelas duas câmeras sem queda, lanterna (`flash.state FIRED`), foco até ∞, foto 4000×3000 pela ultrawide com 57 mm e flash, FOTO volta com todos os botões.

## v0.13-fix131 (26/12) — Menu Formato deitado, na primeira abertura (instalada e conferida)

sha256 `26ee34bb6969ccc0…`. A linha Cor e o rótulo "Proporção" sumiam só na **primeira** abertura com o aparelho deitado: `ha/k0.u0` infla o painel de novo e reaproveita as listas sem chamar `ha/h0.n()`, onde estão os nossos ganchos (a correção da fix129 não bastava). Agora `u0` chama `Fx.painelRefeito`. Conferido no aparelho pela árvore da tela: título "Formato", linha Cor e rótulo na 1ª e na 2ª abertura, sem queda.

## v0.13-fix130 (26/12) — Aviso de zoom no visor (instalada e conferida)

sha256 `01e9747f9b6e39f6…`. Regra do Ique: no zoom nativo, **ZOOM ÓPTICO**; recorte de até 2x na 0,6x, 1x, 5x e frontal, **RECORTE ÓPTICO**; acima disso, e em qualquer recorte da 3x, **ZOOM DIGITAL** + o sensor recortado (amarelo). `LenteCalc.rotulo`, `LenteInfo`; `debug.clone.recorte=0` desliga; 23 testes.

Conferido no aparelho: ópticos em 0,6x, 1x, 3x e 5x; recorte óptico em 1,5x, 2x e 10x; digital da 1x (55 a 68 mm) e da 3x (74 a 86 mm). Falta ver a 5x acima de 10x (só teste no computador).

## v0.13-fix129 (26/12) — Cinco pedidos das 18h10 (instalada 20h35: abre sem queda)

APK `04_apks_e_chave/camera_ultra_v013_fix129_NAO_CONFERIDA.apk` (sha256 `8f927e9af281d229…`, recompilada às 20h30 depois de revisão). Feita sem aparelho: nada visto na tela. Cópias `.antes_fix129` em `smali_patches`.

- **Indicador de abertura na gravação dupla:** quando os quadros das duas lentes chegam alternados, mostra as duas, uma por linha (`LenteInfo`, `LenteCalc.alterna`; `debug.clone.lentedupla=0` volta).
- **Menu Formato deitado:** o app reancorava o traço acima da linha Cor ao girar ou trocar de resolução; agora o fim de `ha/k0.q2` devolve o traço para baixo dela (`Fx.corTraco`).
- **LOG x gravação dupla (desligado, para teste):** é uma restrição da própria Samsung. `debug.clone.logdupla=1` mantém o botão com o LOG ligado; não se sabe se o aparelho grava.
- **EV negativo:** (a) com toque ativo, o clareamento automático passa a sumir em 2 EV de escurecimento (antes só em −4). (b) **Desligado, para teste:** `debug.clone.evneg=1` usa exposição manual na frontal a partir de −0,7 EV (`EvNegativo.java`), sem acompanhar mudança de luz.
- **Macro:** o foco escolhido na barra passa a valer (antes o macro forçava a distância mínima) e há um aviso "Macro: ultra-angular 2x" ao entrar.
- **Exposição no vídeo (`AeVigia`):** limite voltou a 30 ms.
- **Revisão do código novo (20h30), quatro correções:** a medida do EV manual agora é só da frontal e da própria câmera (antes a da traseira podia ser usada na frontal), mede de −0,6 a +0,3 EV e vale 30 s; não entra no manual quando o pedido usa um modo de flash; e arrastar o zoom por várias lentes deixa de parecer gravação dupla no indicador.
- **Computador:** 37 testes de unidade passam (os dois antigos, de classes removidas, ficam de fora), `refs.js` sem problema.

## v0.13-fix125 a fix128 (26/12) — Modo Macro visível no MAIS (`MACRO`), rodando em câmera 2 (`BACK_WIDE`) com zoom 2x e foco manual perto

**Instalada no aparelho em 26/12 18:13.** APK `04_apks_e_chave/camera_ultra_v013_fix128_macro_boot.apk` (= `camera_ultra_atual_instalado.apk`, `74.634.374` bytes).

- **`fix125` (`Fx.java`, `values-pt-rBR/strings.xml`, `values/strings.xml`, backups `*.antes_fix125.*`):** removido `{ "comida", "SHOOTING_MODE_FOOD" }` de `MODE_HIDE` e renomeado `SM_FOOD` para `"Macro"` para o botão `MACRO` aparecer no menu `MAIS`.
- **`fix126`–`fix128` (`Fx.java`, backups `Fx.java.antes_fix126/127/128.java`):**
  - `Fx.boot(int m)` passou a retornar `mode(n)`: ao tocar `MACRO` (`13`), liga `Fx.macro = true` e abre o modo `Foto` (`0`) na câmera física `2` (`BACK_WIDE`) sem a Samsung reverter para a câmera `0`.
  - `macroApply(CaptureRequest.Builder)` dentro de `dualRearBuild()` aplica em todas as requisições de prévia e foto: `CONTROL_ZOOM_RATIO = 2.0f` (`debug.clone.macrozoom`), `CONTROL_AF_MODE = OFF` (`0`, desligável com `debug.clone.macroaf=1`) e `LENS_FOCUS_DISTANCE = minFocus` (`20.0` dioptrias na física `2`, ajustável via `debug.clone.macrofoco`).
- **Verificado no aparelho:**
  - No menu `MAIS`, o botão `MACRO` aparece e, ao tocar: `CloneFix: macro: ligado (FOOD -> Foto)` → `rawphys: BACK_SEAMLESS_ZOOM -> BACK_WIDE` → `macro: fisica 2 focal=2.2 minFoco=20.0` → `macro: aplicado cam=0 zoom=2.0 foco=20.0` → `abrindo camera 2`.
  - Captura `20261226_HORA.heic` salva com `CloneFix: autoria no HEIC`, sem voltar para a câmera `0` e **0 quedas** (`AndroidRuntime FATAL EXCEPTION = 0`).

### Revisão das fix122 a fix128 (26/12, 20h15)

- **Testes que tinham passado a falhar** (não foram rodados): `AeVigiaTest` e `ToqueExpoTest`. No `AeVigia`, o limite do vídeo subiu para 33,3 ms e tratava 1/30 s (o máximo a 30 fps) como exposição travada, empurrando o automático sem precisar: **voltou a 30 ms** (ainda não compilado em APK). Os tempos menores (450 e 800 ms) e o EV negativo com divisor 12 foram mantidos, com os testes ajustados (11/11 e 25/25).
- **Fontes:** `AeVigia`, `Fx` e `ToqueExpo` alterados tinham sido copiados só para `smali_patches`; agora estão também em `02_codigo_fonte/jv`.
- **A medir no aparelho:** `ToqueExpo` passou a ler o brilho 80 ms depois de mudar o EV (vídeo). Pode ler antes de a imagem refletir o valor e voltar a oscilar.

## v0.13-fix124 (26/12) — Resposta mais rápida de toque/abertura na frontal (`ToqueExpo` + `AeVigia`) e curva negativa de EV

**Instalada no aparelho em 26/12 18:00.** APK `04_apks_e_chave/camera_ultra_v013_fix124_frontal_ae.apk` (= `camera_ultra_atual_instalado.apk`, `74.634.374` bytes).

- **Diagnóstico medido na `fix123` (frontal em Foto e Vídeo):**
  - **EV negativo na frontal (`ev_neg.png` vs `ev_zero.png`):** com a barra em `-4.0` (`aeExposureCompensation=-31` a `-40`, `aeMode=1`), o sensor só reduziu ISO de `320` (`YAVG=124,1`) para `125` (`YAVG=92,4` a `1/125s`) por compressão/tone-mapping do HAL da Samsung na frontal em `AE_MODE_ON`.
  - **Demora ao toque no Vídeo:** `ToqueExpo` esperava `200 ms` + até `700 ms` (`AE_STATE=1`) = `~900 ms` antes da 1ª leitura `PixelCopy`, além de `150 ms` entre passos.
- **Alterações (`02_codigo_fonte/smali_patches/ToqueExpo.java` e `AeVigia.java`, backups `*.antes_fix124.java`):**
  - `ToqueExpo.java`: reduzido o atraso inicial no toque para `80 ms` no Vídeo (`120 ms` na Foto), espera `valendo` para `80 ms`/`250 ms` (em vez de `200 ms`/`700 ms`), cooldown entre passos para `80 ms` (de `150 ms`) e divisor `12.0` (com piso `12.0` de alvo) quando `daPessoa < 0` para permitir que o toque leve o EV negativo até `-40`.
  - `AeVigia.java`: reduzido `paradoMs` de `900 ms` para `450 ms` e `desdeUltimoMs` de `1500 ms` para `800 ms` (teto `33,3 ms` no Vídeo).
- **Verificado no aparelho:**
  - **Fumaça `fix124`:** instalação limpa, troca `Foto -> Vídeo -> Frontal -> Foto traseira` com **0 quedas** (`AndroidRuntime FATAL EXCEPTION = 0`).
  - **Conferido antes da `fix124` (na `fix123`):** `guiadupla` com `Grade 3×3` ativa em `Gravação dupla Divisão horizontal` (`guiadupla33.png`, `1080 30 HDR`) desenhando a grade corretamente nas duas metades; em `MAIS -> Editar`, `COMIDA` (`SHOOTING_MODE_FOOD`) está oculto pela preferência padrão do aparelho.
- **Ainda não medido na `fix124`:** medição cronometrada de `ToqueExpo` em Vídeo frontal pós-instalação e teste de `EV -4.0` com toque em área clara na frontal.

## v0.13-fix123 (26/12) — Modo Macro na UW física (câmera 2) com AF nativo e zoom 2x + conferências finais

**Instalada no aparelho em 26/12 17:53.** APK `04_apks_e_chave/camera_ultra_v013_fix123_macro_uw.apk` (= `camera_ultra_atual_instalado.apk`, `74.634.374` bytes).

- **Alteração (`02_codigo_fonte/smali_patches/Fx.java`, backup `Fx.java.antes_fix123.java`):**
  - `rawPhysActive()` e `rawPhysCamId()`: quando `Fx.macro` (`FOOD` no `MAIS`) ou `debug.clone.macro=1` estão ativos no modo Foto, roteia para a lente física `BACK_WIDE` (câmera `2`) sem passar pelo `adaptiveLensMode` do HAL lógico (que causava travamento).
  - `macroReq()`: remove o bloqueio de AF (`afMode=0`) e o `0.6f` inválido na câmera física `2`; mantém AF nativo (`CAF`) e eleva `CONTROL_ZOOM_RATIO` / `samsung.android.scaler.zoomRatio` para `2.0f` (`debug.clone.macrozoom`, padrão `2.0f`).
- **Verificado no aparelho e computador:**
  - **Modo Macro (`fix123`, `debug.clone.macro=1`):** abriu `BACK_WIDE` (`abrindo camera 2`, `SecStreamConfig[a=2, b=4080x3060, c=MODE_DEFAULT, d=RAW_SENSOR]`), capturou `20261226_HORA.heic` com `CloneFix: autoria no HEIC`, **0 quedas** (`FATAL EXCEPTION|VerifyError|InflateException = 0`).
  - **ZoomForte A/B (`10x`, `fix122`):** `zf_A.heic` (`zoomforte=0`, `127.107` B, `YMIN=17`, `YMAX=233`, `SATAVG=13.32`) vs `zf_B.heic` (`zoomforte=1`, `140.368` B, `175 ms`, `YMIN=16`, `YMAX=233`, `SATAVG=14.42`) — contraste/micro-nitidez visivelmente mais limpos sem estourar brancos; mantido sem extensão para prévia/vídeo porque a rotina YUV na CPU (`135–175 ms`/quadro) não sustenta 30 fps sem shader GL dedicado.
  - **Autoria em JPG e DNG:** `20261226_HORA.jpg` (`CloneFix: autoria no JPG`) e `20261226_HORA.dng` (`CloneFix: autoria no DNG`) confirmados com `o nome do autor` no arquivo final; HEIF restaurado em seguida.
  - **Exportar/Importar em `Mais ajustes`:** exportou `/sdcard/Download/camera-ultra-ajustes (2).txt` (`20.746` B, `291` linhas) e `Importar ajustes` abriu o seletor e leu `290` chaves no diálogo de confirmação (cancelado após leitura para preservar estado atual).
  - **TOM no Vídeo:** `seek_bar_main` ajustado e clipe `20261226_HORA.mp4` (`26 MB`) gravado sem quedas.
- **Ainda não verificado nesta sessão:** entrada `FOOD` pelo menu `MAIS` -> `Editar` (testado via `debug.clone.macro=1`); `guiadupla` com grade `3x3` ativa no layout `SPLIT_VERTICAL` (diálogo de grades abriu normal, mas a grade estava em `Nenhuma`).

## v0.13-fix122 (26/12) — Seletor de formatos do Vídeo sem corte em paisagem (+ linha Cor) e conferências da fix121

**Instalada no aparelho em 26/12 17:37.** APK `04_apks_e_chave/camera_ultra_v013_fix122_formato_paisagem.apk` (= `camera_ultra_atual_instalado.apk`).

- **Correção (`res/layout-land/menu_video_resolution_chooser_menu.xml`, backup `02_codigo_fonte/smali_patches/layout-land_menu_video_resolution_chooser_menu.xml.antes_fix122.xml`):**
  - Em paisagem (`fmt_land.png`), `video_resolution_chooser_menu` usava largura fixa estreita (`@dimen/video_resolution_chooser_layout_width`, ~310–353 dp), cortando `720p` para `72` na lista horizontal (`8K | 4K | 1440p | 1080p | 720p`), e não possuía `clone_cor_item`/`clone_cor_title`.
  - Ajustada a largura do cartão em paisagem para `420.0dp`, com `title_close_button_layer`, listas (`video_size_item`, `video_ntsc_speed_item`, `video_pal_speed_item`) e `border` em `0.0dp` (`match_constraint`), além de incluídos `clone_cor_item` e `clone_cor_title`.
- **Verificado no aparelho:**
  - **Seletor `Tamanho do vídeo` em paisagem (`fmt_land_fix122.png`):** `8K`, `4K`, `1440p`, `1080p` e `720p` aparecem completos sem corte; 0 quedas (`FATAL EXCEPTION|VerifyError|InflateException = 0`).
  - **Conferências da `fix121` antes da `fix122`:**
    - Fumaça traseira `0.6x`–`10x` + foto `10x` (`20261226_HORA.heic`, `ZoomForte` 0,52 em 135 ms) + troca Foto ↔ Vídeo: passou, 0 quedas.
    - **Autoria em HEIC (`20261226_HORA.heic`):** `CloneFix: autoria no HEIC` no logcat; arquivo puxado contém `o nome do autor` e bloco `sefd` preservado.
    - **Waveform** no quadro do histograma: alterna com um toque (`CloneFix: histo: waveform`) e desenha ao vivo no Vídeo.
    - **Grades e guias — Vídeo:** abre pelo `#` (`Nenhuma`, `Grade 3×3`, `Reels e TikTok`, `Stories`, `Feed 4:5`, `Quadrado`).
    - **Mais ajustes:** abre pelas Configurações e rola por todas as seções (`Fotos`, `Autor e direitos`, `Foto em movimento`, `Vídeos`, `Durante a gravação`, `LUTs`, `Foco`, `Lentes e zoom`, `Disparo`) sem travar.
    - **Seletor da Gravação Simultânea em paisagem (`sim_sel_land.png`):** `0,6x + Frontal` com miniaturas ao vivo na orientação correta.
    - **TOM no Vídeo (`4K 30 HDR`):** ao tocar o ícone antes do microfone, exibiu toast `"Não disponível com o tamanho de vídeo atual."` (ainda precisa testar em `1080p`/SDR e gravando).
    - **Toque para expor na frontal:** `ToqueExpo` ativo ao tocar na prévia (`luma 82 -> 112`, `ev 0 -> 7`).
- **Ainda não verificado nesta sessão:** `debug.clone.zoomforte` A/B e extensão para prévia/vídeo; TOM no Vídeo em SDR/1080p; Exportar/Importar em `Mais ajustes`; `guiadupla` (layout 3 = lado a lado?); autoria em JPG e DNG no build atual; `debug.clone.rawlens 1` com Macro; captura frontal com EV negativo salvo.

## v0.13-fix121 (26/12) — Autor e direitos também nas fotos HEIC (compilada, NÃO instalada)

APK `04_apks_e_chave/camera_ultra_v013_fix121_NAO_CONFERIDA.apk` (sha256 `fe1640e097c8662c…`).

- **`Autor.java`:** o gancho de gravação da foto agora reconhece HEIC. O item Exif é refeito com autor e direitos num `mdat` novo, e só o endereço e o tamanho desse item mudam no `iloc`. O bloco `mdat` entra **antes** do `sefd`/`mpvd` finais (a Galeria lê o bloco da Samsung pelo fim do arquivo). Grava em arquivo temporário e troca. `debug.clone.autoria=0` desliga. Só age com autor ou direitos preenchidos.
- **Conferido no computador:** `AutorTest` 43/43; numa foto HEIC real da câmera, a imagem decodifica idêntica, as 12 tags antigas continuam, o Windows lê o autor e o bloco `sefd` fica igual no fim. `refs.js` sem problema.
- **Falta no aparelho:** preencher o autor em "Mais ajustes", tirar foto HEIC (e uma com foto em movimento), ver "autoria no HEIC" no registro e abrir na Galeria.

## v0.13-fix120 (26/12) — Correção de defeito grave da exposição na frontal (introduzido na fix117)

**Instalada em 26/12 17h12.** Fumaça sem nenhuma queda: abrir, lentes traseiras 0,6x a 10x, uma foto em 10x (o reforço rodou: força 0,52, 161 ms em 4000×3000), waveform abre, fecha segurando e reabre, troca para a frontal e entrada no Vídeo. **Falta conferir:** exposição da frontal, TOM no Vídeo, menus, grades, gravação dupla, Simultânea deitada, foto em movimento, autoria gravada pelo aparelho. APK `04_apks_e_chave/camera_ultra_v013_fix120_NAO_CONFERIDA.apk` (sha256 `de16621fec6894c8…`). **fix117, 118 e 119 têm o defeito: não instalar; ir direto à fix120** (contém tudo delas). Achado por uma revisão externa que o Ique colou na conversa; confirmado no código.

- **`ToqueExpo.aplica`:** uma variável local chamada `base` encobria o campo `base`. A conta recebia sempre o EV atual como referência e somava a correção automática inteira por cima do EV escolhido (o EV negativo perdia o efeito), com queda possível se o pedido viesse sem EV. O teste cobria só a conta isolada. Para procurar o mesmo erro: `node 02_codigo_fonte/ferramentas/procura_nome_encoberto.mjs <pasta dos .java>` (só este era defeito).
- **Reforço no zoom** só mexe na cor de formatos com arranjo conhecido (`PerfilCor.ordem`).
- **Guias:** com "Nenhuma", o ouvinte de tamanho deixa de ficar preso na prévia antiga.

## v0.13-fix119 (26/12) — Guias na gravação dupla, seletor da Simultânea deitado, TOM no Vídeo e autoria no JPG (compilada, NÃO instalada)

APK `04_apks_e_chave/camera_ultra_v013_fix119_NAO_CONFERIDA.apk` (sha256 `233a80df77eec657…`). Tudo vem do mapeamento do código; nada visto no aparelho.

- **Guias (TikTok/Reels etc.) na gravação dupla do Vídeo:** uma em cada metade na tela dividida; na janela pequena, uma no quadro grande (recortando a janela) e outra dentro dela. `debug.clone.guiadupla` (0 = como antes). Conferir se o valor 3 do ajuste é mesmo o lado a lado.
- **Seletor de lentes da Simultânea deitado:** a cópia da prévia vem em pé e passa a ser girada no desenho. `SimulSeletor.java`, `debug.clone.simulgiro`. Conferir nas duas posições deitadas.
- **TOM (roda de cor) no modo Vídeo:** botão antes do microfone; ganchos em `vc/n0`, `vc/j.p` e `x8/r` (cópias `.antes_fix119` em `smali_patches`). `debug.clone.videotom` (0 = como antes). Conferir se a cor sai no arquivo gravado.
- **Autor e direitos também no JPG:** gravados no EXIF logo depois do arquivo (`Autor.jpg`, gancho em `PostSavingModuleImageWrite.writeImage`). Conferido no PC com uma foto real do aparelho: o Windows lê autor e direitos, as 53 marcações originais continuam e o tamanho do mapa de ganho no MPF é ajustado. Só mexe no arquivo se os campos estiverem preenchidos. HEIF e o DNG do bracketing ainda não.

## v0.13-fix118 (26/12) — Menus por tema, reforço no zoom, waveform, foto em movimento e autoria (compilada, NÃO instalada)

APK `04_apks_e_chave/camera_ultra_v013_fix118_NAO_CONFERIDA.apk` (sha256 `c5db44cb633787bf…`). Testes de unidade passam (menos AtalhosZoomTest e PreviaCheckTest, de classes que já não existem). Nada conferido no aparelho; instalar e conferir a fix117 antes.

- **Mais ajustes reorganizado por tema** (antes "Camera Ultra Assistant"): autor, direitos autorais, duração da foto em movimento, foco automático e espessura do pico, redefinir ajustes avançados; exportação inclui o ajuste fino. Single Take em "Ícones e modos". `debug.clone.menus=0` volta o desenho anterior. Detalhes e pendências em `01_documentacao/MENUS_ORGANIZACAO.md`.
- **Reforço no zoom** (`ZoomForte.java`, `Fx.zoomReforco`): foto traseira acima de 3x recebe ponto preto (desembaçar), contraste, saturação e nitidez, crescendo até 30x. Só JPG/HEIF de 8 bits no modo Foto sem RAW. Liga/desliga em Mais ajustes > Lentes e zoom (ligado por padrão); `debug.clone.zoomforte` = dose (0 desliga). Falta calibrar a dose no aparelho; prévia e vídeo ficaram para depois.
- **Waveform** no quadro do histograma: um toque alterna, segurar fecha (`debug.clone.waveform`, 0 = como antes).
- **Foto em movimento:** duração escolhida (0,5 a 3 s antes e depois, padrão 1,5), com o anel guardando antes + depois (`Movimento.java`, `Motion.smali`; `debug.clone.mpdur`); ligada por padrão sem RAW, respeitando quem desligar (`debug.clone.mppadrao`).
- **Autor e direitos autorais no DNG** (`Autor.java`, `debug.clone.autoria`). JPG/HEIF e o DNG do bracketing ainda não.
- **Single Take escondido** por padrão (está quebrado).

## v0.13-fix117 (26/12) — Exposição da frontal, controles deitados, grades por modo e ajustes sem o Assistant

**Situação: compilada, ainda não instalada nem conferida no aparelho.**

- **Frontal, exposição oscilando:** com um ponto tocado, mexer na barra descartava de uma vez o ajuste automático. Agora a barra o desloca de forma contínua (em −4 e +4 EV vale só o pedido), o que passa do extremo não fica acumulado, um toque novo com a barra fora do zero mede com o alvo deslocado e o modo noturno da prévia não liga e desliga enquanto a barra está em uso. `ToqueExpo.java`, `Fx.frenteEv`. Chaves `debug.clone.toqueexp`, `debug.clone.frenteev`.
- **Deitado:** o sol do brilho e o olho sobem para cima da barra manual em vez de cobrir o ISO. `Desvia.java` (novo), `Brilho.java`, `Esconde.java`. Chave `debug.clone.desvia`.
- **Esconder os controles:** o olho nunca fica preso atrás de outro botão invisível, também deitado.
- **Grades e guias:** uma lista só (com "Nenhuma"), escolha separada para Foto e Vídeo, nível à parte, botão de grade sobre a prévia; mudança feita no interruptor dos ajustes da Samsung é adotada; modo que trava a grade não é tocado. `Guias.java`, `Fx.java`, `Histo.java`. Chave `debug.clone.grade`.
- **Sem o Assistant:** a câmera deixa de apagar os ajustes personalizáveis quando o pacote dele não está instalado, e a linha que o abre some. `vc/j.smali` (cópia anterior `smali_patches/vc_j.smali.antes_fix117.smali`), `Fx.assistente`, `Ajustes.java`. Chave `debug.clone.semassist`. Ainda não é para desinstalar o Assistant.
- **Testes no PC:** ToqueExpoTest 25/25, GuiasCalcTest 17/17, TomTest 26/26, LimitesTest 131/131, SimulCalcTest 6/6.

## v0.13-fix116 (26/12) — Carregar e remover os próprios LUTs, miniaturas com o filtro

- **"+" no fim da faixa de filtros** (e "Carregar LUT" em "Mais ajustes"): escolhe arquivos `.cube` (3D ou 1D) ou imagem HALD/512×512 no celular. Converte sem reiniciar o app, com aviso de progresso; a faixa rola até o LUT novo e o aplica.
- **Remover:** segurar o próprio LUT e soltar sem arrastar pergunta se remove aquele (arrastar continua reordenando). Se ele era o filtro em uso, a faixa volta a "Original"; se não, fica no que estava. O arquivo vai para `files/luts/removidos/`.
- **Miniaturas** agora mostram cada filtro (o processador recebia o nome com o prefixo do pacote e não achava o arquivo).
- **Número fixo por LUT** (`files/luts/ids.txt`): carregar ou remover um não troca os ajustes dos outros.
- **Arquivos:** `CuboArquivo.java`, `LutIndice.java`, `MeusLuts.java`, `ImportaLut.java`, `FaixaLut.java` (novos), `Perfis.java`, `Ajustes.java`, `oa/a.smali`, `ma/b.smali`, manifesto (cópias anteriores em `smali_patches/*.antes_fix116.smali` e `java_antes`). Chave `debug.clone.meuslut=0` tira o "+" e a remoção.
- **Testes no PC:** CuboArquivoTest 50/50 (25 iguais à conversão feita no PC), LutIndiceTest 14/14.
- **Verificado no aparelho:** carregar 2 arquivos bons e 1 inválido (mensagem em português), miniaturas, foto de 12 MP com o LUT carregado, remover o LUT em uso e o que não estava em uso, cancelar, perfil de cor sem pergunta de remoção. Teste de fumaça nas traseiras 0,6x, 1x, 3x e 5x e na frontal 1x e 1,4x, sem quedas; o botão ISO ficou fora porque, deitado, o "Esconder os controles" está por cima dele (defeito anotado na lista).
- **Sem conferir:** carregar pela tela "Mais ajustes"; arquivo HALD em imagem.
- **APK:** `04_apks_e_chave\camera_ultra_v013_fix116_meus_luts.apk` (sha256 `48b43dd95a2813da…`). **Para voltar atrás:** `camera_ultra_v013_fix115_filtros_ajustes_dng.apk`.

## v0.13-fix115 (26/12) — Ajustes em todos os filtros, LUT no DNG e filtro que não some

- **Em todos os filtros** (pedido do Ique): Intensidade, **Sombras, Realces, Contraste e Saturação**, com os controles brancos. Sombras e Realces agem pela luminosidade do ponto (um céu claro não muda quando se mexe nas sombras). Valem na prévia e no HEIC/JPG (o mesmo cubo de cor) e ficam guardados por filtro.
- **DNG:** o LUT entra como tabela de cor no XMP (o "visual" do Camera Raw) e os quatro ajustes entram nos controles do próprio Lightroom, editáveis. Os dados RAW não mudam. Como o Lightroom parte do RAW, o resultado é parecido com o HEIC, não idêntico.
- **Corrigido (relato do Ique):** o filtro sumia da prévia ao trocar de modo ou de câmera, ou ao voltar ao app (o efeito era enviado antes de o motor gráfico estar pronto).
- **Corrigido (achado nesta versão):** um filtro ajustado saía da prévia porque o motor procurava o arquivo na pasta do app oficial; os nossos vão agora pelo caminho que lê a pasta certa.
- **Arquivos:** `Perfis.java`, `PerfilCor.java`, `Tom.java` e `TabelaDng.java` (novos), `p8/j0.smali`, `x8/p.smali`, `na/e.smali` (cópias anteriores em `smali_patches/*.antes_fix115.smali` e `java_antes/`). Chave `debug.clone.perfis` (0 = filtros de fábrica).
- **Testes no PC:** TomTest 26/26, LutFotoTest 12/12, PerfisTest 27/27, PerfilCorTest 34/34.
- **Verificado no aparelho:** com Sombras, o escuro vai de 17 para 9 ou 30 e o céu fica idêntico; Realces, Contraste e Saturação chegam ao controle certo e mudam a imagem; filtro e valores mantidos depois de Vídeo → Foto, frontal e volta, tela inicial e volta; HEIC igual à prévia; DNG renderizado pelo Adobe DNG Converter com o LUT (comparado com uma cópia sem o LUT); teste de fumaça em 0,6x, 1x, 3x, 5x e frontal 1x e 1,4x sem queda.
- **Sem conferir:** o DNG aberto no Lightroom; o DNG com um perfil de cor (só com LUT); miniaturas da faixa não mostram o filtro; vídeo (o botão de filtros não aparece em 4K HDR).
- **APK:** `04_apks_e_chave\camera_ultra_v013_fix115_filtros_ajustes_dng.apk` (sha256 `2dd9232a5f4008d2…`). **Para voltar atrás:** `camera_ultra_v013_fix112_estilos_grades.apk`.

## v0.13-fix114 (26/12) — LUTs na faixa de filtros

- **LUTs escolhidos pelo Ique** (25 criativos, os 10 recomendados primeiro) na faixa de filtros, com prévia ao vivo e intensidade. Ficam **fora do APK**, na pasta do app (`Android/data/br.camera.ultra/files/luts/`, PNG 512×512); apagar o arquivo tira da faixa.
- A foto HEIC/JPG recebe o mesmo cubo (conversão própria em YUV).
- **Arquivos:** `Perfis.java`, `PerfilCor.java`; ferramenta `ferramentas/cube_para_filtro.mjs` (.cube → PNG). Teste `LutFotoTest` 12/12.
- **Verificado no aparelho:** 31 filtros, prévia ao vivo, foto de 12 MP com o LUT uma única vez (150 ms), média por canal a 1 ou 2 níveis da prevista.

## v0.13-fix113 (26/12) — Perfis de cor na faixa de filtros

- **Os filtros viraram perfis de cor** (pedido do Ique): a faixa de filtros da Samsung mostra Nenhum + Retrato, Paisagem, Neutro, Fiel, Vivo e Preto e branco, com miniatura ao vivo e a barra de intensidade. Prévia e vídeo pelo motor da Samsung; JPG/HEIC pelo `PerfilCor`; DNG com o perfil em XMP.
- O botão de filtros deixa de vir escondido por padrão. A linha "Estilo de foto" saiu de "Mais ajustes". Chave `debug.clone.perfis` (0 = filtros de fábrica).
- **Sobreposição** (relato do Ique): com a faixa aberta, o nome do filtro e "Ver original" caíam sobre a barra ISO/velocidade/EV/foco/WB, e o "Ocultar controles" aparecia por cima. Os dois somem enquanto a faixa está aberta e voltam ao fechar.
- **Arquivos:** `Perfis.java` (novo), `PerfilCor.java`, `Ajustes.java`, `Ocultos.java`, `Histo.java`, `smali_classes6/br/clone/Fix.smali`, `smali_classes2/p8/j0.smali` (cópias anteriores em `java_antes` e `smali_patches`).
- **Testes no PC:** PerfisTest 24/24, PerfilCorTest 34/34, GuiasCalcTest 17/17, AjustesArquivoTest 8/8, PrefTest 8/8.
- **Status:** conferida no aparelho em 26/12 (perfis ao vivo, foto com o perfil uma única vez, intensidade, sem queda). O filtro sumir da prévia ao voltar de outro modo foi corrigido na fix115.

## v0.13-fix112 (26/12) — Estilos de foto, grades e guias numa tela e uma guia por vídeo na Simultânea

- **Estilos de foto** (Mais ajustes → "Estilo de foto"; padrão: Nenhum): Retrato, Paisagem, Neutro, Fiel, Vivo e Preto e branco. No JPG/HEIC, curva de tom e saturação (por cor no Retrato e no Paisagem). No DNG o RAW fica intacto e vai um XMP com contraste e saturação (o preto e branco leva o perfil próprio). Substitui o interruptor de preto e branco; quem o tinha ligado continua em preto e branco. `PerfilCor`, `Ajustes`; `debug.clone.estilo` 0 a 6, `debug.clone.pb`.
- **Grades e guias** (pedido do Ique): a tela de grade da Samsung passa a se chamar "Grades e guias" e ganha as guias de redes e de formato; a linha "Guia no visor" saiu de Mais ajustes (a escolha guardada continua valendo). `Guias`, `CompositionGuideLinesActivity.smali`, título em `res`.
- **Simultânea** (pedido do Ique): uma guia em cada vídeo. Antes ela era calculada sobre a prévia inteira, com os dois vídeos juntos, e caía metade em um e metade no outro.
- **Aparelho de lado:** a guia acompanha quem segura (sensor de gravidade, só enquanto a guia aparece).
- **Testes no PC:** GuiasCalcTest 17/17 (novo), PerfilCorTest 34/34, AjustesArquivoTest 8/8.
- **Verificado no aparelho:** a tela "Grades e guias" mostra a grade da Samsung e as guias; na Simultânea cada vídeo ganhou a sua guia (Feed 4:5 e Reels); estilos aplicados em foto de 12 MP (40 a 66 ms). Paisagem contra Nenhum, em fotos alternadas da mesma cena: céu 33% mais saturado, folhas 20% (o programado). DNG com o XMP do Paisagem. Fumaça em todas as lentes (0.6x, 1x, 3x, 5x, frontal 1x e 1.4x): tudo abriu, 0 quedas.
- **Correção antes de fechar:** a saturação por cor não agia, porque a foto chega como `YUV_420_888`; a Samsung a guarda na ordem NV21.
- **Sem conferir:** o DNG aberto no Lightroom com o XMP, e a guia com o aparelho de lado.
- **APK:** `04_apks_e_chave\camera_ultra_v013_fix112_estilos_grades.apk` (sha256 `8dd1ab7cfeb6db67…`). **Para voltar atrás:** `camera_ultra_v013_fix111_nao_perturbe.apk`.

## v0.13-fix111 (26/12) — Não perturbe ao gravar e acertos da fix110

- **Não perturbe ao gravar** (Mais ajustes; padrão: desligado): só alarmes enquanto grava; volta ao que era ao parar. Se o app morrer gravando, desfaz na abertura seguinte; se você trocar de modo no meio, fica o seu. A licença se dá na tela do sistema, que a chave abre; sem ela a chave volta a ficar desligada. Permissão nova no manifesto: `ACCESS_NOTIFICATION_POLICY`. `Gravando`, `Ajustes`; `debug.clone.naoperturbe=0`.
- **Acertos achados em revisão da fix110:** a gravação rápida do Foto (e Timelapse/Vídeo Pro) gravava a taxa medida no formato do Vídeo e estragava o "tempo restante"; a guia não se refazia quando a prévia mudava de tamanho sem sessão nova e ficava sob o false color; a cópia dos ajustes não levava os das telas próprias (ícones e modos, frases de voz, Noturno, AEB, lentes da Simultânea, 1:1, histograma).
- **Verificado no aparelho:** a chave abre a tela do sistema (`ZenAccessSettingsActivity`); gravar sem a licença não muda o som nem derruba o app; a exportação nova saiu com 290 ajustes da câmera e 28 das outras telas, sem queda.
- **Sem conferir:** o silêncio de verdade (falta a licença, que é do Ique); restaurar a cópia nova; guia com false color ou tela girada.
- **Testes no PC:** AjustesArquivoTest 8/8, TempoCalcTest 13/13 e os relacionados sem falha.
- **APK:** `04_apks_e_chave\camera_ultra_v013_fix111_nao_perturbe.apk` (sha256 `53a2ae4103d9fba6…`). **Para voltar atrás:** `camera_ultra_v013_fix110_guias_gravacao.apk`.

## v0.13-fix110 (26/12) — Guias no visor, borda ao gravar, tempo restante, "SEM SOM" e cópia dos ajustes

- **Guias no visor** (Mais ajustes → "Guia no visor"; padrão: nenhuma): Reels/TikTok e Stories (recorte 9:16 e área livre de botões e legenda), feed 4:5, quadrado, proporção áurea, mira. São desenho sobre a prévia, não entram no arquivo. `Guias`, `GuiasCalc`; `debug.clone.guia` (0 desliga, 1 a 6 força).
- **Borda vermelha ao gravar** (amarela na pausa), ligada por padrão; não entra no vídeo. `Gravando`, gancho em `Fx.recState`; `debug.clone.borda=0`.
- **Tempo restante** no visor do Vídeo, antes e durante a gravação. Começa com uma taxa típica e passa a usar a medida na última gravação de mais de 20 s daquele formato; reserva 500 MB. `TempoCalc`; `debug.clone.resta=0`.
- **"SEM SOM"** no medidor de áudio quando o microfone entrega só zeros por 3 s (bloqueado ou tomado por outro app). `VisorAudio`, `VisorCalc.zerado`; `debug.clone.semsom=0`.
- **Exportar e restaurar ajustes** (Mais ajustes → "Cópia dos ajustes"): arquivo de texto onde você escolher; restaurar pede confirmação, troca todos os ajustes e reinicia o app. Só os ajustes da câmera (os do Assistant ficam com ele). `AjustesArquivo`, `Ajustes`.
- **Verificado no aparelho:** guia Reels no Foto e redimensionada ao passar para o Vídeo; guia 4:5 escolhida pelo menu; borda vermelha, amarela na pausa e some ao parar; taxa medida 94 Mbps em 4K 30 HDR, igual à do arquivo (315 MB em 26,9 s); exportar (290 ajustes) e restaurar (voltou ao estado da cópia), sem queda. Teste geral (fumaça) na compilação final, em 0,6x, 1x, 3x, 5x e frontal 1x/1,4x: todos os controles e menus abriram, 0 quedas.
- **Queda achada e corrigida antes de fechar:** a primeira compilação de teste derrubava o app ao trocar de modo com uma guia ligada (parâmetros de layout trocados em `Guias`).
- **Sem conferir:** aviso "SEM SOM" com o microfone bloqueado; guias deitado; as demais guias.
- **Testes no PC:** TempoCalcTest 13/13, AjustesArquivoTest 6/6 e os demais sem falha.
- **Backups:** `02_codigo_fonte\java_antes\*.antes_fix110.java`.
- **APK:** `04_apks_e_chave\camera_ultra_v013_fix110_guias_gravacao.apk` (sha256 `ace9f9b021ed0faf…`); Assistant continua o fix109. **Para voltar atrás:** `camera_ultra_v013_fix109_ev_simultanea.apk`.

## v0.13-fix109 (26/12) — EV da frontal até −4, miniaturas da Simultânea e consertos pequenos

- **-EV na frontal não escurecia o bastante:** o seletor de EV e o controle que aparece ao tocar vão de −2 a +2 cada um (a câmera aceita −4 a +4), e na foto com RAW o app ainda cortava a soma pela metade. Agora o controle do toque vale em dobro na frontal (`p8/j.smali`, `Fx.toqueDobro`; `debug.clone.toquedobro=0` volta), sem a metade do RAW, e o ajuste automático some aos poucos quando a pessoa puxa o controle (`ToqueExpo.soma`). O automático passou a esperar o valor novo valer antes de medir e parou de oscilar. Medido na prévia: seletor em −4, brilho 118→28; controle do toque todo para baixo, Foto 140→25 (barra em zero) e Vídeo 106→19.
- **Depois de mexer na barra de EV o controle do toque era ignorado** (mesmo voltando a zero): agora os dois somam (`Fx.manualApply`).
- **Simultânea, miniaturas do seletor de lentes:** só 2 eram ao vivo, a cada 250 ms, paradas 2,5 s depois de cada troca; o resto eram círculos vazios. Agora cada cartão desenha o recorte da própria prévia, no enquadramento da lente (`SimulSeletor`, `SimulCalc`). Nenhuma lente a mais é aberta. A frontal fora de uso mostra a última imagem dela (círculo se ainda não foi usada desde que o app abriu). Medido: ~27 atualizações por segundo; processador 41% de um núcleo com o painel aberto (23% fechado). A troca de lente foi testada nos 10 pares: todas abriram (0,4 a 0,7 s), sem erro.
- **Consertos pequenos:** comandos de teste da tela de ícones só com `debug.clone.probe=1` (`Ocultos`); chaves de 24 MP, sem efeito, escondidas (`Ajustes` e Assistant); EV com só o ISO ou só a velocidade manual passa a agir no lado automático (`Limites.totalComEv`).
- **Testes no PC:** ToqueExpoTest 16/16, LimitesTest 131/131, SimulCalcTest 6/6.
- **Backups:** `02_codigo_fonte\java_antes\*.antes_fix109*`, `smali_patches\p8_j.smali.antes_fix109.smali`, `res_fix109\`.
- **APK:** `04_apks_e_chave\camera_ultra_v013_fix109_ev_simultanea.apk` (sha256 `ce395c35c508d019…`) e `camera_ultra_assistant_v013_fix109.apk` (`12bc1b6f1320fe6f…`). **Para voltar atrás:** `camera_ultra_v013_fix108_mic_ev_toque.apk`.
- **Sem conferir no aparelho:** se a foto salva da frontal sai com o mesmo −4 da prévia; EV com só ISO ou só velocidade manual; tela de ícones sem os comandos de teste; 24 MP escondido no Assistant.

## v0.13-fix108 (26/12) — Microfone no vídeo, EV na frontal e toque para expor mais rápido

- **Queda corrigida:** escolher qualquer opção no botão do microfone (Vídeo) fechava o app. As opções agora trocam o microfone; USB/Bluetooth sem aparelho mostram aviso (`d8/q`, `tb/e`, `Fx.micEscolher`). Testadas as 6 opções, sem queda. Se o "traseiro" soa mesmo diferente do "frontal" não foi conferido de ouvido.
- **EV +/- na frontal (Foto):** não mudava o brilho porque o app pede o modo de exposição 104 da Samsung, que ignora a compensação. Com EV diferente de zero ou ponto tocado, o pedido usa o modo normal (`Fx.frenteEv`; `debug.clone.frenteev=0` volta). Medido: brilho 26 (−4), 57 (−2,6), 108 (0), 176 (+2,7).
- **Toque para expor na frontal:** leituras mais próximas e passos maiores (`ToqueExpo`); assenta em cerca de 1 s. Medido no vídeo: área clara 164→113, escura 24→83.
- **Noturno fora da 1x, empilhamento:** o app agora sabe escolher o RAW do sensor certo (`debug.clone.noiteraw=1`, **desligado** por padrão): não derruba mais o serviço da câmera, mas o hardware recusa os quadros em 0,6x, 3x e 5x (19 a 20 falhas, nenhuma foto). Segue o quadro único.
- **Noturno, tempo no botão:** o botão passa a anunciar o tempo real (~2 s) fora da 1x (`qd/f`; `debug.clone.noitetempo=0` volta). **Falta conferir numa cena escura.**
- **Demora da exposição ao abrir (sem correção):** pelo registro, com a exposição herdada errada o medidor leva 1,5 a 2,8 s para começar a corrigir. Três tentativas de empurrar o medidor não ajudaram e foram desfeitas. A comparação com a câmera oficial por gravação de tela ficou inconclusiva (cena mudando).
- **Teste geral** (0,6x, 1x, 3x, 5x e frontal) passou numa compilação intermediária da fix108; não foi repetido na final.

## v0.13-fix107 (26/12) — Fotos em HEIC (também no Noturno)

- **Decisão do Ique:** HEIC em todas as fotos sem RAW; o RAW segue como estava.
- **Ligado uma vez** em quem já tinha o app; depois vale a chave "Fotos de alta eficiência" (Configurações → Formato da foto). Desligada, fica desligada.
- **Noturno:** o próprio app da Samsung desligava o HEIF ao entrar no modo; agora respeita a chave (`debug.clone.heicnoite` 0 volta ao anterior).
- **RAW ligado:** o arquivo ao lado do DNG continua JPG.
- **Nitidez do Noturno** pulada em quadro de 10 bits (P010), que ela estragaria.
- **Revertido antes de instalar:** mudar o padrão de fábrica em `ag/c.smali` forçaria HEIC com a chave desligada nos modos que travam o HEIF (achado em revisão).
- **Arquivos:** `Fx.java`, `vc/r.smali`, `x8/g.smali`. Cópias de antes em `antes_fix107`.
- **Verificado no aparelho:** HEIC no Foto, frontal, preto e branco (o filtro rodou no quadro), foto em movimento (vídeo embutido) e Noturno no claro e no escuro (abre sem erro); RAW gravou DNG + JPG; com a chave desligada, JPG no Foto e no Noturno, também depois de reabrir; 0 quedas.
- **Não verificado:** foto pedida por outro app; instalação nova; marca d'água; Panorama; a Galeria mostrando o HDR.
- **Limite:** "Ajustar foco" (tela do clone) só aceita JPG, então não aparece para HEIC.
- **APK:** `camera_ultra_v013_fix107_heic.apk` (`a8f8a4f1a4246f6a`). Assistant continua o da fix104.

## v0.13-fix106 (26/12) — Zoom ao abrir (lente padrão do Foto)

- **Pedido do Ique:** escolher a lente padrão ao abrir.
- **Onde:** Configurações → Camera Ultra Assistant → Mais ajustes → "Lentes, zoom e foco" → **Zoom ao abrir (Foto)**: Como ficou (padrão), 0,6x, 1x, 1,5x, 2x, 3x, 5x, 10x.
- **Como:** o app volta o zoom ao padrão do modo ao abrir, então a escolha é aplicada depois que a prévia começa, pelo mesmo caminho do toque no botão. Só ao abrir, só no Foto e na traseira; trocar de modo não força de novo. `debug.clone.zoomabrir` 0 desliga.
- **Arquivos:** `Fx.java`, `Ajustes.java`, `Histo.java`. Cópias de antes em `antes_fix106`.
- **Verificado no aparelho:** com 3x escolhido a câmera abriu em 3x; toque em 1x e ida ao Vídeo e volta continuaram em 1x; de volta a "Como ficou" não aplica nada; fumaça curta (1x e frontal), 0 quedas.
- **Não verificado:** abrir pela câmera frontal; 0,6x, 5x e 10x; abertura pelo botão lateral.
- **APK:** `camera_ultra_v013_fix106_zoom_ao_abrir.apk` (`230aef28c12189d1`). Assistant continua o da fix104.

## v0.13-fix105 (26/12) — Botão do MAIS também sem o Bixby Vision

- **Defeito achado em revisão (não apareceu no uso):** na fix104 a engrenagem de cima saía sempre, mas o botão do MAIS só aparece se o Bixby Vision estiver instalado, e some na Pasta Segura e em aparelho gerenciado. Nesses casos não havia como abrir as Configurações pela câmera.
- **Correção:** o botão aparece mesmo sem o Bixby Vision; na Pasta Segura, no Knox e em aparelho gerenciado a engrenagem de cima continua.
- **Arquivos:** `Fx.java`, `ha/c.smali`. Cópias de antes em `antes_fix105`.
- **Verificado no aparelho:** botão do MAIS abre as Configurações e volta; fumaça curta (1x e frontal), 0 quedas, sem `VerifyError`.
- **Não verificado:** os três casos sem botão (não dá para reproduzir sem desativar o Bixby Vision ou mexer na Pasta Segura).
- **APK:** `camera_ultra_v013_fix105_botao_mais.apk` (`ba40c31c7effd0b9`). Assistant continua o da fix104.

## v0.13-fix104 (26/12) — Configurações no MAIS e fim do "tom de selfie"

- **Olho do Bixby no MAIS:** virou a engrenagem e abre as Configurações; a seta de download ao lado sumiu. A engrenagem do canto de cima à esquerda saiu de todas as barras. Na tela bloqueada e quando outro app pede uma foto (onde não há esse botão) ela continua. `debug.clone.olhoajustes 0` volta ao Bixby.
- **Tom de selfie:** sem a mensagem da primeira abertura, sem a chave em "Ícones e modos" (quem tinha ligado fica no natural) e sem a citação no texto do Assistant. Os recursos da Samsung continuam no pacote, desligados.
- **Arquivos:** `Fx.java`, `Ocultos.java`, `ha/x.smali`, `sd/n.smali`, `menu_shooting_mode_chooser_layout.xml`; no Assistant, `root_preferences.xml`. Cópias de antes em `java_antes`, `smali_patches` e `res_fix104` (`antes_fix104`).
- **Verificado no aparelho:** botão do MAIS abre as Configurações e o voltar retorna à câmera; engrenagem ausente no Foto, frontal, Vídeo, Vídeo Pro e Timelapse; frontal sem ícone de tom nem mensagem; "Ícones e modos" sem o item; fumaça completa do Foto (todas as lentes com e sem RAW e a frontal), 0 quedas.
- **Não verificado:** tela bloqueada e pedido de foto por outro app (a engrenagem deveria aparecer); primeira abertura da frontal com dados limpos.
- **APK:** `camera_ultra_v013_fix104_ajustes_no_mais.apk` (`629e30e356f40084`) e Assistant `camera_ultra_assistant_v013_fix104.apk` (`a9824385bb930327`).

## v0.13-fix103 (26/12) — Correções no botão de esconder

- **Toque em controle invisível:** com os controles escondidos, tocar onde estava o sol ainda ligava o brilho máximo (e o mesmo valia para outros botões fora da lista fixa). Agora vale qualquer botão ou peça pequena dentro do que foi escondido; disparo, avisos e menus continuam respondendo.
- **Faixa morta:** uma faixa de largura inteira na altura do zoom não respondia ao toque. Agora só os botões bloqueiam; o resto foca.
- **Luz e guia preservadas:** o clarão de tela (flash da frontal e da noite) e a guia da panorâmica não são mais escondidos junto.
- **Arquivos:** `Esconde.java`. Sem smali. Backup `antes_fix103`. Defeitos achados em revisão de código, antes de aparecerem no uso.
- **Verificado no aparelho:** escondido, toques no sol, galeria, engrenagem, zoom e ISO sem efeito; no Vídeo, toque na borda na altura do zoom foca; disparo tira a foto; de volta, o sol liga e desliga; 0 quedas.
- **Não verificado:** flash de tela da frontal e guia da panorâmica com os controles escondidos.
- **APK:** `camera_ultra_v013_fix103_esconder_revisto.apk` (`bb8daa21f696dfcd`). Assistant sem mudança (fix88).

## v0.13-fix102 (26/12) — Botão que esconde os controles

- **Botão:** um olho embaixo do sol de brilho. Escondido (olho riscado), sobram só o disparo e o próprio olho; gravando, também pausar e parar. A escolha fica salva. `debug.clone.esconder 0` desliga o recurso.
- **Como funciona:** só muda a transparência das visões (`setTransitionAlpha`, que o app não usa) e põe uma camada que engole os toques onde havia botão. Nada muda no estado da câmera. Tocar na prévia continua focando, e arrastar de lado continua trocando de modo.
- **Armadilha achada no teste:** a Samsung tem duas visões com o mesmo id (`left_button`, `right_button`), uma invisível; pegar só a primeira deixava a galeria visível e clicável. Agora vale para todas com o nome.
- **Arquivos:** `Esconde.java` (novo), `Histo.java`. Sem smali. Backup `antes_fix102`.
- **Verificado no aparelho:** Foto, Vídeo (inclusive gravando) e Vídeo Pro escondidos e de volta; galeria, troca de câmera, engrenagem, RAW, ISO, zoom e WB não respondem escondidos; o disparo tira a foto; o estado volta ao reabrir o app; fumaça completa do Foto (todas as lentes com e sem RAW e a frontal), 0 quedas.
- **Não verificado:** celular deitado; frontal escondida; modos do MAIS além do Vídeo Pro; Gravação simultânea.
- **APK:** `camera_ultra_v013_fix102_esconder.apk` (`54c81edda3635930`). Assistant sem mudança (fix88).

## v0.13-fix101 (26/12) — Botão de brilho máximo da tela

- **Botão:** um sol na borda esquerda da prévia, em todos os modos. Amarelo: a tela vai ao brilho máximo enquanto a câmera está aberta; a escolha fica salva. Mesma opção em "Mais ajustes", desligada por padrão. `debug.clone.brilhobotao 0` esconde o botão. Refeito do zero, a pedido (a versão do outro PC não foi usada).
- **Arquivos:** `Brilho.java` (novo), `Histo.java`, `Ajustes.java`. Sem smali. Backups `antes_fix101`.
- **Verificado no aparelho:** brilho do sistema 0,44 para 1,0 ao ligar, e continua ligado ao fechar e reabrir; botão visível no Foto (traseira e frontal), Vídeo e Vídeo Pro sem cobrir o medidor de áudio; opção presente em "Mais ajustes"; fumaça completa do Foto, 0 quedas.
- **Não verificado:** botão com o celular deitado e durante a gravação; consumo de bateria e aquecimento com o brilho no máximo.
- **APK:** `camera_ultra_v013_fix101_brilho.apk` (`faa39c3c82249be7`). Assistant sem mudança (fix88).

## v0.13-fix100 (26/12) — Vídeo Pro com foco manual volta a funcionar; foto em movimento liga e desliga; aviso de recorte

- **Vídeo Pro com foco manual salvo:** a causa da prévia parada da fix99 era o **motor da câmera desligando**. Logo depois de abrir, o app aplicava um ajuste antes de a superfície do histograma estar configurada, recebia "unconfigured Input/Output Surface" e ia de PREVIEWING para SHUTDOWN. Agora o pedido do pico da Samsung não é mais mandado (`p8/p.smali`, `Fx.picoSamsung`; `debug.clone.picosec 1` devolve) e, se o mesmo erro vier de outro ajuste, ele é adiado em vez de desligar (`x8/a.smali`, `Fx.superficieNaoPronta`; `debug.clone.surfok 0` volta).
- **Foto em movimento:** o botão agora é um toque, liga ou desliga, sem menu (`Fx.movimentoToque`; `debug.clone.movauto 1` devolve o menu de três). Consertado junto um defeito que também acontecia no menu original: **a primeira foto depois de religar saía sem o vídeo**, porque o gravador do clone (`br.clone.Motion`) só era ligado na hora do disparo.
- **Aviso "RECORTE 1x":** em amarelo, abaixo da abertura e dos milímetros, quando o quadro é 3x (69 mm) ou mais e quem está entregando a imagem é a principal (`LenteCalc.recorte`; `debug.clone.recorte 0` desliga, `2` força).
- **Arquivos:** `Fx.java`, `LenteCalc.java`, `LenteInfo.java`, `p8/p.smali`, `x8/a.smali`; `LenteCalcTest` 10/10. Backups `antes_fix100`.
- **Verificado no aparelho:** Vídeo Pro com MF salvo abre com a prévia viva, muda o balanço de branco e grava; foto em movimento alternada seis vezes seguidas, com vídeo dentro do JPG só nas ligadas; ligar com o RAW ativo desliga o RAW; fumaça completa do Foto (todas as lentes e frontal, com e sem RAW), 0 quedas.
- **Falha rara que sobrou:** em cerca de 30 aberturas do Vídeo Pro com MF, **uma** (a primeira depois de instalar) ainda foi para SHUTDOWN sem a mensagem de superfície. Não reproduziu; causa não confirmada. Sair do Vídeo Pro e entrar de novo recupera.
- **Não verificado:** o aviso de recorte num recorte de verdade (só forçado; nas lentes testadas no Foto a ótica sempre entrou); som e duração do vídeo da foto em movimento; o conserto do gravador quando a foto em movimento é ligada por outro caminho que não o botão.
- **APK:** `camera_ultra_v013_fix100_mf_movimento.apk` (`0b5a519d0049d2b7`). Assistant sem mudança (fix88).

## v0.13-fix99 (26/12) — Foco manual do Foto passa a mover a lente; pico de foco

- **Defeito achado:** o foco manual do modo Foto **não movia a lente**. O app mandava a posição no formato da Samsung (`focusLensPos`) e `focusDistance=-1`; no Foto a câmera ignora a posição. Medido: a nitidez não mudava de 0,00 a 1,00. No Vídeo Pro essa posição funciona.
- **Correção:** o Foto manda `LENS_FOCUS_DISTANCE` em dioptrias (`Limites.focoDioptrias`, curva quadrática: 0,00 é o mais perto, 1,00 é o infinito). A câmera devolve exatamente o valor pedido (traseira 10 a 0 dpt; frontal 5 a 0,6 dpt). `debug.clone.focodist 0` volta ao pedido antigo.
- **Pico de foco:** a câmera recebia o pedido da Samsung (`transientAction=2`) e **não desenhava nada**, no Foto nem no Vídeo Pro. Agora o `Monitor` desenha por cima da prévia (só na tela, não entra na foto nem no vídeo). Vale no foco manual do Foto e do Vídeo Pro, segue "Pico de foco sempre ligado" (senão só com o seletor aberto), a cor e a intensidade salvas.
  - Critério: a passagem de claro para escuro tem que caber em 2 px de uma cópia de ~1 Mpx; borda forte mas desfocada não marca. `debug.clone.pico 0` desliga; `debug.clone.picolim N` muda o limiar.
  - Custo medido: ~31% de um núcleo, só enquanto há foco manual.
- **Arquivos:** `Fx.java`, `Monitor.java`, `MonitorCalc.java`, `Limites.java`; testes `MonitorCalcTest` 60/60 e `LimitesTest` 128/128. Sem smali. Backups `*.antes_fix99.java`.
- **Verificado no aparelho:** varredura do foco no Foto (nitidez sobe e desce conforme o seletor) na traseira e na frontal; foto JPG+DNG disparada em MF sai nítida no longe e com o que está perto desfocado; pico acompanha o foco no Foto e no Vídeo Pro; fumaça completa do Foto (todas as lentes e frontal, com e sem RAW), 0 quedas.
- **Não verificado:** pico em LOG e durante a gravação; 0,6x, 3x e 5x em MF; zebra junto com o pico (só no teste de unidade); leitura do DNG de MF no Lightroom.
- **Achado, sem correção (já existe na fix98):** o **Vídeo Pro com foco manual salvo abre com a prévia parada** (a câmera entrega quadros novos, todos iguais; WB e troca de lente não têm efeito). Voltar o foco para AF no seletor e reabrir resolve.
- **APK:** `camera_ultra_v013_fix99_foco_manual.apk` (`43155ded4aadbda9`). Assistant sem mudança (fix88).

## v0.13-fix98 (26/12) — Preto e branco no vídeo e correção de uma queda ao tocar na prévia

- **Queda corrigida (existia desde a fix95):** a câmera da Samsung regrava como **texto** tudo o que está nas preferências dela. Depois de mexer em "No Vídeo, o toque só foca" e reabrir o app, tocar na prévia no modo Vídeo derrubava a câmera, e a tela "Mais ajustes" também. "Travar o balanço de branco ao gravar" derrubaria na hora de gravar. Agora os interruptores são lidos por `Pref.java`, que entende os dois formatos, e o que está no valor padrão deixa de ser guardado.
- **Correção do que a fix97 registrou:** a queda em "Mais ajustes" daquela hora foi atribuída ao nome `clone_pb`. Estava errado: era esta (a linha do erro era a do "toque só foca").
- **Preto e branco no vídeo:** Configurações → Camera Ultra Assistant → Vídeo → "Preto e branco no vídeo (experimental; o balanço de branco fica fixo)". Desligado por padrão; `debug.clone.videopb 1`/`0` força.
  - Feito por matriz de cor no pedido à câmera: vale para a prévia e para o arquivo (HDR). O balanço de branco sai do automático (inclusive o manual é ignorado) e fica com o último valor visto.
  - Só no modo Vídeo, até 120 quadros (`debug.clone.videopbfps`). Vídeo Pro, Simultânea, Timelapse e câmera lenta continuam coloridos.
  - Medido: o efeito MONO do sistema é aceito e ignorado; curva de tom própria grava a imagem preta (não usar).
- **Arquivos:** `Pref.java` (novo), `PerfilCor.java`, `Fx.java`, `Ajustes.java`; testes `PrefTest` 8/8, `PerfilCorTest` 22/22, `ToqueExpoTest` 9/9.
- **Verificado no aparelho:** traseira em 4K 30, 60 e 120 e frontal em 4K 30 sem cor (saturação ~1, contra ~2300 com a opção desligada); a foto continua colorida; o interruptor liga e desliga; depois de reabrir o app os interruptores mantêm o estado, com toque na prévia e gravação sem queda; em 120 quadros a matriz não muda a contagem de quadros (4 clipes em ordem alternada).
- **Não verificado:** Log junto com o preto e branco; foto tirada durante a gravação; tons sob luz de lâmpada; quantos quadros cada aparelho perde em 4K 120 (há falhas com e sem a opção, e elas crescem com o aquecimento).
- **APK:** `camera_ultra_v013_fix98_pb_video.apk` (`44135f0cd204ad9e`). Assistant sem mudança (fix88).
- **Fumaça do Foto (versão final):** todas as lentes com e sem RAW, 5 controles manuais e 5 menus; 0 quedas; 0 `FATAL EXCEPTION`/`VerifyError`.

---

## v0.13-fix97 (26/12) — Primeiro perfil de cor: preto e branco na foto, JPG e DNG

- **Pedido do Ique (25/12):** perfis de cor que também fiquem no RAW, no estilo dos Picture Styles. Este é o primeiro, para provar o caminho.
- **Como ligar:** Configurações → Camera Ultra Assistant → Foto → "Preto e branco na foto (experimental)". **Desligado por padrão.** `debug.clone.pb 1`/`0` força; `debug.clone.pbcontraste` muda a força da curva (0,35).
- **JPG:** curva em S no brilho e cor neutra, na imagem antes de virar JPEG (8 a 44 ms em 12 MP). **DNG:** o RAW fica intacto e leva o perfil "Camera Ultra P&B" embutido, mais um XMP pedindo para abrir com ele.
- **Vale só para foto.** A prévia continua colorida; vídeo e bracketing não levam o perfil.
- **Queda vista no teste:** a tela "Mais ajustes" caía. O diagnóstico registrado aqui (nome `clone_pb` já usado) **estava errado**; a causa verdadeira e a correção estão na fix98.
- Saiu de "Mais ajustes" a chave "Captura 3D", que ficou sem função na fix95.
- **Arquivos:** `PerfilCor.java` (novo), `Fx.java`, `Ajustes.java`, `Dng$Ifd.smali` (tipo FLOAT), teste `PerfilCorTest` 20/20. Backups `antes_fix97`.
- **Verificado no aparelho:** 0,6x, 1x, 3x, 5x e frontal saem sem cor (saturação máxima 0, inclusive miniatura e mapa de ganho do HDR); com a chave desligada saem coloridas; no DNG as tags estão no IFD principal, em ordem, e o arquivo decodifica.
- **Não verificado:** como o Lightroom abre o DNG (se aplica o perfil sozinho); 50 MP e 200 MP; modo Noturno.
- **APK:** `camera_ultra_v013_fix97_preto_e_branco.apk` (`3a60e1b0e1ab0d99`). Assistant sem mudança (fix88).
- **Fumaça do Foto (fix97):** todas as lentes com e sem RAW, 5 controles manuais e 5 menus; 0 quedas; 0 `FATAL EXCEPTION`/`VerifyError`.

---

## v0.13-fix96 (26/12) — Painel novo das lentes da Gravação Simultânea

- **Pedido do Ique (25/12):** o seletor de lentes da Simultânea combinar com o resto do app e mostrar a imagem de cada lente.
- **Painel embaixo da tela**, com um cartão por lente. As linhas agora dizem o que se vê: **Esquerda** e **Direita** (em cima e embaixo, se a divisão estiver empilhada), no lugar de "Principal (Tela cheia)" e "Janela (PiP)", que não correspondiam à tela dividida. As duas lentes em uso aparecem **ao vivo**; as outras mostram a última imagem vista nesta sessão (só na memória, nada é gravado), porque a câmera só entrega duas ao mesmo tempo.
- Sem fluxo novo de câmera: a imagem é copiada da própria prévia. Desliga com `debug.clone.simulsel 0` (volta o diálogo antigo).
- **Arquivos:** `SimulSeletor.java` (novo), `Fx.java`. Backup em `java_antes\Fx.java.antes_fix96.java`.
- **Revisão por agente barato:** corrigidos a imagem guardada na lente errada logo depois de trocar e o painel fechado preso na memória.
- **Verificado no aparelho (em pé):** o painel abre, as duas imagens saem do lado certo (5x + 0,6x e 5x + frontal), trocar pelo painel funciona (0,6x → frontal → 1x → 0,6x), o diálogo antigo volta com a chave, 0 `FATAL EXCEPTION`/`VerifyError`. **Não verificado:** com o aparelho deitado.
- **Fumaça do Foto (fix96):** todas as lentes com e sem RAW (frontal 1x e 1,4x), 5 controles manuais e 5 menus; 0 quedas; 0 `FATAL EXCEPTION`/`VerifyError`.
- **APK:** `camera_ultra_v013_fix96_lentes_simultanea.apk` (`e1ea2a898fa5d919`). Assistant sem mudança (fix88).

---

## v0.13-fix95 (26/12) — Vídeo e Timelapse sem a barra de baixo, sem "Captura 3D", ícones de estabilização e toque só para foco

- **Vídeo, Vídeo Pro e Timelapse sem a barra de baixo** (pedido do Ique, 25/12): tudo o que estava no botão de quatro pontos fica na barra de cima, medido modo a modo antes e depois: engrenagem, gravação dupla no Vídeo, roda de cor no Vídeo Pro e "Tempo de gravação" no Timelapse. Desliga com `debug.clone.semrodape 0`. O gesto "Deslizar prévia → Controles rápidos" das Configurações não abre mais nada nesses modos (no Foto já era assim).
- **Dois defeitos achados no teste e corrigidos:** o botão de baixo reaparecia ao fechar um submenu (e sobrava o círculo de fundo); e, depois de gravar, o ícone de gravação dupla ficava invisível e sobrava um buraco.
- **Menu de microfone no Vídeo:** o mesmo do Vídeo Pro (padrão, frontal, traseiro, USB, Bluetooth). Desliga com `debug.clone.audiomenu 0`. **Não verificado:** se o microfone escolhido muda mesmo o áudio gravado no Vídeo comum.
- **"Captura 3D" removida:** quebrava a câmera neste pacote. Volta com `debug.clone.cap3d 1`.
- **Ícones de estabilização novos:** desligado = mão cortada; nível 1 = mão com ondas.
- **No Vídeo, o toque só foca** (opção nova em "Mais ajustes", desligada por padrão): verificado pelo serviço de câmera, com ela o toque muda só a região de foco e a de exposição fica no quadro inteiro; sem ela mudam as duas. Desliga com `debug.clone.afae 0`.
- **Arquivos:** `Fx.java`, `Ajustes.java`, `e5/g.smali`, `p8/p.smali`, `res\drawable\clone_*stab*` (cópia em `02_codigo_fonte\res_fix95`). Backups em `java_antes`, `smali_patches\*.antes_fix95.smali`.
- **Verificado no aparelho:** telas do Vídeo (traseira e frontal), Vídeo Pro e Timelapse sem o botão de baixo; menus de estabilização, microfone, gravação dupla, roda de cor e duração abrem; Câmera lenta continua com a barra; gravações curtas em Vídeo e Vídeo Pro e a barra volta completa; 0 `FATAL EXCEPTION`/`VerifyError`.
- **Fumaça do Foto (fix95):** 0,6x, 1x, 1,5x, 2x, 3x, 5x, frontal 1x e 1,4x, e RAW em UW, W, T e ST: os 5 controles manuais e os 5 menus abrem em todos; 0 quedas em 10 min; 0 `FATAL EXCEPTION`/`VerifyError`.
- **APK:** `camera_ultra_v013_fix95_video_sem_barra.apk` (`79f2639ef4fc7932`). Assistant sem mudança (fix88).

---

## v0.13-fix94 (26/12) — Toque para expor na frontal e vigia da exposição presa

- **Pedidos do Ique (26/12):** "a exposição na frontal não obedece o brilho de onde clico", em vídeo e em foto; e a exposição que às vezes fica presa escura até um toque.
- **Frontal, o que foi medido no aparelho:** em Vídeo o medidor ignora o ponto tocado (mesma exposição na área clara e na escura, em 8 variações do pedido à câmera); em Foto obedece pouco e de forma irregular (modo longo da Samsung, 1/10 s). A traseira obedece. O mapeamento do ponto está igual ao de outros apps. A compensação de exposição funciona na frontal.
- **Solução (`ToqueExpo.java`, novo):** depois do toque, o app lê o brilho do ponto na própria prévia e ajusta a compensação (até ±2 EV) até ele chegar perto do cinza médio; some junto com o toque. Só na frontal, em Foto e Vídeo, inclusive gravando. Desliga com `debug.clone.toqueexp 0`.
- **Gravação:** os resultados da câmera chegam por outro callback enquanto grava; ligado em `CamDeviceRecCaptureCallback.smali` (`Fx.recResult`). Backup em `02_codigo_fonte\smali_patches\CamDeviceRecCaptureCallback.smali.antes_fix94.smali`.
- **Exposição presa (`AeVigia.java`, novo):** reproduzida uma vez na traseira (lanterna do Foto ligada e desligada: 1/60 com ISO 8000 por mais de 20 s, "procurando" sem mudar). A vigia, ao ver esse estado, pede uma nova medição por 0,3 s. Desliga com `debug.clone.aevigia 0`. **Não foi testada num caso preso:** com a luz disponível depois o travamento não se repetiu; só a ação foi testada (mede de novo e assenta em cerca de 1,4 s, sem engasgar a prévia).
- **Arquivos:** `ToqueExpo.java`, `AeVigia.java` (novos), `Fx.java`, `Histo.java`, `CamDeviceRecCaptureCallback.smali`. Testes: `ToqueExpoTest` 9/9, `AeVigiaTest` 11/11.
- **Verificado no aparelho:** frontal em Foto (área clara −2 EV, área escura +2 EV, ponto médio não muda) e gravando em 4K (clara −1,1 EV, escura +2 EV, arquivo íntegro, sem FATAL/VerifyError).
- **Fumaça do Foto (fix94):** `fumaca.sh` em 0,6x, 1x, 1,5x, 2x, 3x e 5x, frontal 1x e 1,4x, e RAW em UW, W, T e ST: ISO, velocidade, EV, foco, branco e os 5 menus abrem em todos; 0 quedas; 0 `FATAL EXCEPTION`/`VerifyError`.

---

## v0.13-fix93 (2026-12-26) — Balanço de branco travado durante a gravação

- **Pedido do Ique (25/12):** ao começar a gravar, o branco fica travado no que a prévia tinha acertado; ao parar, solta. Vale para todos os modos que gravam.
- **Ligado por padrão**; desliga em Configurações → Camera Ultra Assistant → Vídeo → "Travar o balanço de branco ao gravar". Chave `debug.clone.travawb 0`.
- **Verificado no aparelho** pelo serviço de câmera (`dumpsys media.camera`): prévia `awbLock OFF`; gravando `awbLock ON`, `awbState LOCKED`; depois `OFF`; 0 quedas. Teste de fumaça do Foto completo (14 combinações, com e sem RAW): tudo abre.
- **NÃO verificado:** efeito visual mudando de luz durante a gravação (precisa mover o celular); Vídeo Pro, Simultânea e Timelapse um a um.
- **Arquivos:** `Fx.java` (`travaBranco`/`soltaBranco` no `dualRearBuild`/`AfterBuild`), `Ajustes.java`. Sem smali.
- **Nota:** os quadros da **gravação** não passam por `dual3aResult` (o registro de exposição e o `reqlog` de resultado só veem a prévia).
- **APK:** `camera_ultra_v013_fix93_wb_gravando.apk` (`eecba14e928e5c78`, igual ao `camera_ultra_atual_instalado.apk`). Instalada; não publicada.

## v0.13-fix92 (2026-12-26) — Botão de disparo: uma ação para cada direção e animação consertada

- **Configurações → Métodos de disparo → Botão de disparo** tem agora **Deslizar para a esquerda**, **para a direita** e **para baixo** (novo), cada um com
  Nada, Rajada (ou GIF) ou Vídeo rápido travado. Padrão igual ao de antes (esquerda rajada, direita vídeo, baixo nada). Substitui a opção "Deslizar para os lados";
  **se ela estava invertida, escolher de novo** nas duas novas. Chave `debug.clone.gesto 0` volta ao comportamento antigo.
- **Animação:** o disco do botão saía **cortado pela borda** ao ser arrastado e um **"0"** de rajada aparecia no gesto de vídeo. Os dois corrigidos (conferidos em
  quadros da gravação da tela).
- **Arquivos:** `Gesto.java`, `GestoTest.java` (27/27); recursos `xml\shooting_method`, `values\arrays`, `strings`, `public` e `values-pt-rBR\strings`
  (cópia em `02_codigo_fonte\res_fix92\`). Sem smali.
- **Verificado no aparelho:** para baixo = vídeo grava e trava; direita = vídeo; esquerda = rajada; escolha volta a "Nada"; 0 quedas. Fumaça do Foto: menus abrem e 0 quedas, mas a rodada começou na frontal; a fumaça completa e correta é a da fix93.
- **NÃO verificado:** deitado; arrasto para baixo com rajada ou GIF.
- **APK:** `camera_ultra_v013_fix92_botao_disparo.apk` (`cda2592e488d4b07`, igual ao `camera_ultra_atual_instalado.apk`). Instalada; não publicada.

## v0.13-fix91 (2026-12-26) — Registro da exposição ao abrir a câmera

- **Para a queixa do Ique:** a exposição leva uns 4 s para acertar ao abrir quando a luz muda logo depois. Parado, o celular não reproduz: cena fixa acerta em
  **0,8 s** (3 aberturas medidas, traseira Foto).
- A câmera passa a anotar os **primeiros 8 s de cada abertura** (ou troca de câmera/modo), só quando algo muda: estado do AE, tempo, ISO, região de medição, fps.
  Arquivo do app: `files/ae_abertura.txt` (recomeça acima de 200 KB). Chave `debug.clone.aelog 0` desliga; com `debug.clone.reqlog 1` anota além dos 8 s.
- **Quando a demora acontecer, avisar:** o registro fica no aparelho e mostra onde o tempo foi gasto.
- **Arquivos:** novo `AeRegistro.java`; `Fx.java` (`dual3aResult`). Sem smali. Instalada; não publicada.
- **Toque na frontal do Vídeo (investigado, sem mudança):** a região do toque **chega à câmera** (peso 1000), mas ISO e tempo não mudam; a **câmera oficial se
  comporta igual** na mesma cena (brilho da prévia 37,0 → 36,8 → 37,0). Teste fraco (quarto escuro, alvo azul): repetir de dia.
- **APK:** `camera_ultra_v013_fix91_registro_ae.apk` (`dd82795726fa3aee`, igual ao `camera_ultra_atual_instalado.apk`).

## v0.13-fix90 (2026-12-26) — Opções do Assistant dentro da câmera ("Mais ajustes")

- **Pedido do Ique (25/12): unir os menus do Assistant na câmera.** Primeira etapa. Instalada no aparelho; **não publicada** no GitHub.
- Em Configurações, o item **Camera Ultra Assistant** abre agora uma tela da própria câmera (`br.clone.Ajustes`, título "Mais ajustes"), agrupada como no
  `MENU_UNIFICADO.md`: Foto, Vídeo, Lentes/zoom/foco, Disparo, Modos e tela. Lê e grava **pelas mesmas chaves** do Assistant, então os dois mostram o mesmo valor e a
  mudança vale na hora. Só aparece o que o aparelho suporta (o provider devolveu 61 chaves). "Ícones e modos" e os dois "Ruído e nitidez" abrem daqui.
- **Continua no Assistant** (há um atalho no fim da tela): predefinições do Pro, personalizar indicadores, velocidade do foco, intensidade do pico de foco e
  restaurar. **Não desinstalar o Assistant.**
- Chave `debug.clone.menuunico 0` volta a abrir o Assistant direto.
- **Achado:** o comando `get` do `CameraSettingProvider` ignora a lista de chaves; o argumento é o número de versão do Assistant (`0x1dcd8058`).
- **Arquivos:** novo `Ajustes.java`; `Fx.java` (`menuUnico`); smali `sc\p1` (`onPreferenceClick`); `AndroidManifest.xml` (atividade nova).
- **Verificado no aparelho:** a tela abre pelas Configurações; atalho 100x ligado pela tela aparece na câmera e some ao desligar; lista do temporizador grava e lê
  (valores devolvidos aos de antes); 0 quedas. Teste de fumaça do Foto completo (UW/W/T/ST, 0,6x a 5x, frontal 1x e 1,4x, com e sem RAW): tudo abre, 0 quedas.
- **NÃO verificado:** as demais chaves uma a uma; tela deitada e tema claro; o item quando o Assistant não está instalado (a câmera ainda o trata como necessário).
- **APK:** `camera_ultra_v013_fix90_ajustes.apk` (`77afb2875a8366ec`, igual ao `camera_ultra_atual_instalado.apk`). Assistant sem mudança (fix88).

## v0.13-fix89 (2026-12-26) — Menu "Formato", informações no visor do Vídeo e LOG no Timelapse

- **Pedidos do Ique (25 e 26/12).** Instalada no aparelho; **não publicada** no GitHub.
- **Menu "Formato"** (o antigo "Tamanho do vídeo", no modo Vídeo): ganhou a linha **Cor (SDR / HDR / LOG)** e o botão de cor saiu da barra. Opção que não existe no
  tamanho atual fica apagada. Chave `debug.clone.formato 0` volta ao botão na barra.
- **Proporção:** "Full" saiu (volta com `debug.clone.full 1`, ou se for a atual); os números invertem com o celular em pé (9:16) ou deitado (16:9).
- **Visor do Vídeo:** resolução e FPS, cor, abertura, distância focal, **histograma** (calculado de uma cópia pequena da própria prévia, 5 vezes por segundo) e
  **monitor de áudio** estéreo. Chaves `debug.clone.visor 0` e `debug.clone.visoraudio 0`.
- **LOG no Timelapse**, inclusive na 5x: o botão da barra alterna SDR → HDR → LOG. Chave `debug.clone.logtl 0`. O modo desligava o LOG
  (`MODE_CUSTOM_SETTING`); a liberação está em `Fx.allowInSimul`.
- **Consertos feitos no caminho:** no Vídeo o histograma vinha vazio, e ligar o motor da Samsung ali quebrava o retorno de quadros ("unconfigured Surface");
  a linha nova ficava por cima do traço do painel (o app reancora o traço em `ha/k0.q2`).
- **Arquivos:** `Fx.java`, `Histo.java`, `LenteInfo.java`, `Voice.java`, novos `VisorCalc.java` e `VisorAudio.java`; recursos em `02_codigo_fonte\res_fix89`.
  Nenhum smali mudou.
- **Verificado no PC:** `VisorCalcTest` 74, `LogHdrTest` 19, `HistoCalcTest` 46, `LimitesTest` 123, sem falhas.
- **Verificado no aparelho:** painel no Vídeo (traseira e frontal), troca SDR/HDR/LOG por ele, botão LUT com LOG; arquivos do Vídeo (HDR = HLG BT.2020 10 bits,
  LOG = BT.2020 10 bits) e do Timelapse 5x (LOG = BT.2020 10 bits, SDR = BT.709 8 bits, HDR = HLG), LOG também no Timelapse 1x; áudio gravado igual com e sem o
  monitor (média −45,4 dB nos dois); Vídeo Pro abre; Simultânea grava. **Teste de fumaça do Foto completo** (UW/W/T/ST, 0,6x a 5x, frontal 1x e 1,4x, com e sem
  RAW): tudo abre, 0 quedas.
- **NÃO verificado:** painel e visor com o celular deitado; comando de voz com o monitor de áudio ligado; peso a 120/240 FPS; visor durante a gravação; lanterna
  gravando e toque no Vídeo Pro; 1080p 120 com o botão de cor; "1,5x" no Assistant.
- **Visto uma vez, sem repetir:** o botão LUT não apareceu depois de trocar para LOG logo após uma gravação (nas outras vezes apareceu).
- **Não entrou:** 21:9 e 4:5 (não há tamanho nativo em 4K; precisam de resolução própria); juntar tamanho e proporção do Vídeo Pro num painel só; ícones da
  estabilização; ordem fixa da barra.
- **APK:** `camera_ultra_v013_fix89_formato.apk` (`c865692684232365`, igual ao `camera_ultra_atual_instalado.apk`). Assistant sem mudança (fix88).

## v0.13-fix88 (2026-12-25) — Botão único SDR/HDR/LOG, AEB na barra, lente na tela e lanterna de um toque

- **Pedidos do Ique (25/12, noite).** Instalada no aparelho; **não publicada** no GitHub.
- **SDR → HDR → LOG num botão só** (`LogHdr.java`, `Fx.alternaHdrLog`): onde não há HDR (1080p a 240), alterna SDR e LOG. Chave `debug.clone.loghdr 0` volta aos dois botões.
- **AEB** no lugar de "BKT DNG", como atalho da barra com o RAW ligado (`l9/j0`, `bc/l`, `ac/i`, recursos em `02_codigo_fonte\res_fix88`). Chave `bkt 0`.
- **Abertura e distância focal ao vivo** abaixo do histograma, no Foto (`LenteCalc.java`, `LenteInfo.java`). Chave `lenteinfo 0`.
- **Frontal 25 e 35 mm:** o atalho 1,5x virou 1,4x e o EXIF foi corrigido (`Limites.equivalente35`).
- **Lanterna nos modos de vídeo:** só desligada (riscada) e ligada, num toque, sem submenu. Chave `torchauto 1` traz o automático.
- **Ponto separador da barra removido** (`s9/v`, `Fx.semPonto`). Chave `ponto 1` traz de volta.
- **Consertos:** "x" some depois de UW/W/T/ST; lanterna amarela no Foto; zebra e false color deitados; "1,5x" sem "(35 mm)" no Assistant.
- **Rede de segurança:** `Fx.barraConfere` devolve um item da barra que fique invisível. O defeito (item em branco no LOG) apareceu 2 vezes num
  build intermediário e nenhuma em 36 trocas no final; **causa não confirmada**. Se voltar: `setprop debug.clone.reqlog 1` e `logcat -s CloneFix`, linhas "barra:".
- **Verificado no PC:** `LogHdrTest` 19, `LimitesTest` 123, `HistoCalcTest` 46, `MonitorCalcTest` 47, sem falhas.
- **Verificado no aparelho:** botão único no Vídeo (traseira e frontal), Vídeo Pro, Simultânea, 8K 30 e 1080p 240; arquivos em 4K 30 (HDR = HLG BT.2020 10 bits,
  LOG = BT.2020 10 bits, SDR = BT.709 8 bits); lanterna no Vídeo, Simultânea e Timelapse; tela igual ao EXIF em todas as lentes e na frontal a 35 mm, com e sem
  RAW; AEB abre e volta na traseira e na frontal. 0 quedas.
- **NÃO verificado:** **teste de fumaça completo** (adiado a pedido do Ique; uma rodada começou na tela errada, foi interrompida e não vale); 35 mm da frontal no
  Vídeo; lanterna durante a gravação e o toque dela no Vídeo Pro; 1080p 120 com o botão único; "1,5x" no Assistant.
- **Limpeza:** 135 APKs antigos (9,3 GB) foram para a Lixeira do Windows. Zip novo da árvore: `02_codigo_fonte\arvore_build_fix88_2026-12-25.zip`.
- **Backups:** `java_antes\*.antes_fix88.java`, `smali_patches\*.antes_fix88.smali`.
- **APKs:** `camera_ultra_v013_fix88_botao_unico.apk` (`9c15e3093a01e9c4`, igual ao `camera_ultra_atual_instalado.apk`) e
  `camera_ultra_assistant_v013_fix88.apk` (`5f143fe0948e38d7`).

## v0.13-fix87 (2026-12-25) — Assistente vira "Camera Ultra Assistant", ícone novo e resumo completo dos atalhos de zoom

- **Pedidos do Ique (25/12).** Na câmera só mudaram textos: a única diferença para a fix86 é o `resources.arsc`.
- **Resumo de "Atalhos de zoom" no Assistant:** só somava 2x, 10x e 100x (lista fixa em `a1.smali`), sem a 1,5x. Agora a classe
  `br.clone.AtalhosZoom` lê a lista de ajustes e mostra todos os ligados, em ordem. Atalho novo com nome no padrão `ZOOM_X…` entra
  sozinho. Fonte em `02_codigo_fonte\jv\assistant\`; smali e backup em `smali_patches\smali_assistant_resumo_zoom\`.
  Verificado: `AtalhosZoomTest` 8 testes, 0 falhas; no aparelho, "1,5x, 2x" → desligar a 1,5x → "2x" → religar → "1,5x, 2x".
- **Assistant:** nome no lançador, no título e nos avisos, em todos os idiomas. Ícone feito dos desenhos dele
  (`02_codigo_fonte\icone\Assistente - claro.svg` e `- escuro.svg`) em camadas vetoriais que seguem o tema, com versão de uma cor para
  ícones temáticos. Camadas prontas em `02_codigo_fonte\icone\assistant\` (copiar sobre `uast_src\res`).
- **Câmera:** o item das Configurações e o aviso de reinício usam o mesmo nome.
- **Pacote, assinatura e `versionCode` iguais:** instala por cima, sem perder ajustes.
- **`build_ultra.ps1`:** `-So uast` compila só o Assistant e `-So ultra` só a câmera.
- **Backups:** `bak\antes_nome_assistant` na árvore de build; `build_ultra.ps1.antes_so.txt`; APK anterior em
  `camera_ultra_atual_instalado.antes_fix87.apk`. Sem chave `debug.clone.*`.
- **Verificado no aparelho:** nome e ícone em claro e escuro, comparados com os desenhos; o Assistant abre e rola até o fim, 0 quedas.
- **Teste de fumaça do Foto:** passou em 0,6/1/1,5/2/3/5x sem RAW, UW/W/T/ST com RAW e frontal 1x e 1,5x com e sem RAW, 0 fechamentos.
- **APKs:** `camera_ultra_assistant_v013_fix87.apk` (`0e53ca2d7024950e`) e `camera_ultra_v013_fix87_nome_assistant.apk`
  (`e91165bdaf3e4a6c`, igual ao `camera_ultra_atual_instalado.apk`). Ainda não publicados no GitHub.

## v0.13-fix86 (2026-12-25) — Comando de voz sem gastar CPU, frases à escolha e Câmera lenta escondida

- **Defeito:** com o comando de voz ligado, o reconhecedor do Google ficava ouvindo sem parar, com 38% de um núcleo (~48% em
  outra medição do mesmo dia), o que gasta bateria e esquenta.
- **Voz** (`Voice.java`, novos `VozCalc.java` e `VozFrases.java`): o app abre o microfone, um detector próprio separa trechos
  curtos com tom de voz e só esses vão ao reconhecedor (`EXTRA_AUDIO_SOURCE`). Barulho contínuo, TV e fala longa não passam.
  Chaves: `debug.clone.vozvad 0` (modo antigo), `vozton 0` (sem checagem de tom de voz), `vozfonte` (entrada do microfone).
- **Frases** (`Ocultos.java`, "Ícones e modos"): dois campos, foto e vídeo, separados por vírgula. As de fábrica continuam:
  capturar, sorria, foto, xis, cheese; gravar, filmar.
- **Câmera lenta** (`Fx.MODE_HIDE`, `Ocultos.java`): escondida por padrão, religável em "Ícones e modos". O Vídeo já grava em 120
  e 240.
- **Defeito encontrado no caminho** (`vc/j.smali`, `n()`): com "Modo de câmera" mantido e o modo salvo escondido depois, o app
  **não abria** ("There is no command id corresponding to the shooting mode id : 11"). Agora abre no Foto.
- **Backups:** `java_antes\Voice.java.antes_vozvad.java`, `Ocultos.java.antes_vozvad.java`, `Fx.java.antes_lenta.java`;
  `smali_patches\smali_modosalvo\`.
- **Verificado no PC:** `VozCalcTest` 79, `VozFrasesTest` 27, `ModoOcultoTest` 12 e `ModoInicialTest` 8, sem falhas.
- **Verificado no aparelho com arquivo de voz:** "xis", "foto", "sorria" e "capturar" (normal, baixo, com chiado e rápido) tiram foto;
  "gravar" e "filmar" gravam, com som no arquivo; frases próprias "olha o passarinho" (foto) e "valendo" (vídeo) funcionam; "não", "oi" e conversas não
  fazem nada. Na versão final foram repetidos "capturar" e "xis".
- **Verificado pelo microfone real** (voz tocada na caixa de som do PC): "capturar", "xis" e "foto" tiraram fotos.
- **CPU do reconhecedor:** 38% → 0% em silêncio. Com ventilador ao fundo, uma versão de teste ainda gastava 9%; depois da
  checagem de tom de voz, nenhum trecho foi enviado em 27 s. **Versão final: 1% em 35 s** (1 trecho enviado).
- **Modo salvo escondido:** a versão sem a proteção não abria; com ela, abre, 0 fechamentos.
- **Teste de fumaça do Foto, versão final (completo):** traseira 0,6/1/1,5/2/3/5x sem RAW, UW/W/T/ST com RAW, frontal 1x e 1,5x com e
  sem RAW: 5 controles e 5 menus abrem, 0 fechamentos. Roteiro novo, dentro do aparelho: `fumaca.sh`.
- **Não conferido:** o Ique falando de verdade; "xis" curto pode falhar (passa perto do limite do detector); modo salvo com Retrato.
- **APK:** `04_apks_e_chave\camera_ultra_v013_fix86_voz_leve.apk` (sha256 `1cb85ff2bfe749d0…`), instalado. A anterior é
  `camera_ultra_atual_instalado.antes_fix86.apk` (fix85).

## 2026-12-25 — Publicação no GitHub sem dados pessoais

- **Pedido do Ique:** atualizar o GitHub, conferir o que já estava lá e o que ia subir, e apagar o que fosse sensível.
- **Achado:** nenhuma senha, chave, e-mail, token ou localização, no estado atual ou em qualquer commit antigo. Havia número de
  série do aparelho, pasta do usuário do Windows, nomes de computadores e rotina, em documentos e roteiros.
- **`publicar.ps1`:** limpa a cópia publicada (serial, pasta do usuário, termos de uma lista privada, hora no nome das fotos) e
  trava se sobrar algo. Deixa de copiar dois diários internos. Envia o APK e o Assistente atuais (antes pegava versões de 19 e
  20/12) e mantém a marca UTF-8 dos `.ps1` (sem ela, o roteiro publicado não rodava).
- **Histórico do repositório reescrito** com a mesma limpeza. Cópia completa do anterior guardada fora do repositório.
- **Release `v0.13-fix86`:** câmera, Assistente e a versão estável de referência; os três APKs foram lidos por dentro, sem dado pessoal.
- **Limite:** o GitHub ainda abre commits antigos a quem tiver o endereço exato. O Ique escolheu pedir a remoção ao suporte.
- **Teste sem código, trocar de lente gravando a 120:** passou em 1080p e 4K, com a lente ótica em 0,6x, 3x e 5x, 0 erros. Roteiro
  novo `troca.sh`, que também conta os toques físicos na tela.
- **8K 30 com HDR:** 0,6x, 1x e 5x gravam em 10 bits HLG, ~92 Mbps, 3 quadros perdidos em 4 s (`clipes.sh`, `analisa.sh`).
- **Taxa de bits pelo `flags.txt`:** `vbr=200` levou o 8K de 93 para 196 Mbps. O arquivo foi apagado depois do teste.
- **Zoom longo no vídeo (4K 30):** 10x, 30x e 100x gravam pela 5x, com 0 perdidos; a câmera confirma 100x (`zoomlongo.sh`).
- **Timelapse:** 0,6x, 3x e 5x gravam em 4K 30 HDR, cada uma com a sua lente, 0 perdidos.
- **Simultânea:** com LOG, dois arquivos 4K 30 de 10 bits; com HDR, dois arquivos HLG; 0 erros (`simlog.sh`).
- **Um DNG por lente (`dng.sh`):** UW, W, T e ST gravam DNG + JPG; focal, ISO, matrizes de cor, ruído e correção de lente próprios.
- **Regras para os próximos agentes:** `01_documentacao\PUBLICAR_NO_GITHUB.md`, citado em `CLAUDE.md`, `AGENTS.md` e `README.md`.
- **Para quem instala:** mesmo pacote, assinatura e `versionCode`; instala por cima, sem perder ajustes.

## 2026-12-25 — Mockups de Interface Visual Canon para o Câmera Ultra (`01_documentacao/mockups/canon_ui/`)

- **Objetivo:** Repaginar os 4 mockups existentes (`mockup_pro_camera.svg`, `mockup_smart_cam_editor.svg`, `mockup_camera_ultra_adaptado.svg`, `mockup_motox_nokia_combinado.svg`) na identidade visual Canon EOS R-Series (`#000000` OLED, Vermelho `#C4161C`, Ciano `#4AB8FF`, 5 guias coloridas) e propor 2 novas telas + 14 ícones específicos do Câmera Ultra (somente documentação/mockups; nenhum código/APK alterado).
- **Arquivos criados em `01_documentacao\mockups\canon_ui\`:**
  - `mockup_01_pro_arcos_canon.svg` (Arcos concêntricos Pro + Grade + BKT)
  - `mockup_02_smart_burst_editor_canon.svg` (Editor Smart Burst 10 quadros com 5 guias coloridas Canon)
  - `mockup_03_camera_ultra_canon.svg` (Tela principal Câmera Ultra com barra Pro, mãozinha IS, histograma, Zebra e lentes S25U)
  - `mockup_04_gravacao_dupla_canon.svg` *(nova tela sugerida)* — Gravação Dupla / Simultânea (2 traseiras ou traseira + frontal, PiP / Dividida / 2 arquivos, 3A espelhado)
  - `mockup_05_camera_ultra_assistant_canon.svg` *(nova tela sugerida)* — Câmera Ultra Assistant (`br.camera.ultraassistant`) em 5 guias coloridas Canon
  - `mockup_06_motox_nokia_canon.svg` *(versão Canon do novo `mockup_motox_nokia_combinado.svg`)* — Híbrido Moto X (roda radial esquerda com borda vermelha Canon + retículo AF/AE arrastável ciano) + Arcos Pro Nokia + pílula de lentes S25U
  - `icons/svg/*.svg` e `icons/android-vector/ic_canon_ultra_*.xml` — 14 novos ícones (Arcos, Smart Burst 10Q, Best Shot, Action Shot, Motion Focus, Remover Objetos, Melhor Rosto, PiP, Tela Dividida, 2 Traseiras, Reenquadrar, BKT 7, Menu Radial Esquerdo, Retículo AF/AE Arrastável)
  - `index.html` — Visualizador local das 6 telas e 14 ícones.
- **Verificação:** 34 arquivos XML/SVG validados com 0 erros.

## 2026-12-25 — Lentes de verdade a 120 quadros/s; no 240 só os zooms que funcionam (fix84 e fix85)

- **Defeitos:**
  - 4K 120 e 1080p 120 mostravam só 1, 1,5 e a lente atual; o app **fechava** ao entrar neles com o zoom em 0,6x ("There is
    no selected child button").
  - Desde a fix78, o 1080p 120 da traseira usava a sessão de alta velocidade, em que **só a câmera principal trabalha**: 3x
    e 5x eram recorte da 1x. No 240 é assim também, e o 0,6x mostrava a mesma imagem do 1x.
- **Como se mediu** (`otico_ou_recorte.ps1`): lente física e distância focal que o driver devolve em cada quadro (`cmd
  media.camera watch`). Na alta velocidade esse dado diz sempre 6,3 mm; ali valeu a imagem (0,6x igual ao 1x a 240).

  | Vídeo traseiro | 0,6x | 1x | 3x | 5x |
  |---|---|---|---|---|
  | 4K 30 | 2,2 mm | 6,3 mm | 7,9 mm | 18,6 mm |
  | 4K 120, 1440p 120, 720p 120 | 2,2 mm | não medido | 7,9 mm | 18,6 mm |
  | 1080p 120 (fix85, também gravando) | 2,2 mm | não medido | 7,9 mm | 18,6 mm |
  | 1080p 120 (fix78 a fix84) e 1080p 240 | principal | principal | recorte | recorte |

- **fix84** (`HfrCalc.zoomTodasLentes`, `Fx.vmap`): `seamless-zoom-support=true` nos tamanhos de 120 e 240, para a fileira
  trazer todas as lentes. Chave: `debug.clone.zoom120 0` volta ao anterior.
- **fix85** (decisão do Ique: lente ótica no Full HD 120; sem botão onde a lente não funciona):
  - `HfrCalc.hsMinimo` + `Fx.trim`: a traseira só usa a alta velocidade a partir de 240; a frontal continua desde 120.
    **Custo:** o 1080p 120 traseiro volta a perder alguns quadros, como antes da fix78 (14 a 53 por clipe de 4 a 10 s,
    medido na fix77). Chave: `debug.clone.hsmin 120` volta à alta velocidade (sem perdas, só a principal).
  - `Fx.zoomFila` (chamado em `re\q.smali`, `r`) e `Fx.zoomMinimo` (em `p8\n1.smali`, `b`): no Vídeo traseiro a 240 saem 0,6x,
    3x e 5x; ficam 1x, 1,5x e 2x; o zoom mínimo é 1x e, ao entrar vindo de 0,6x, 3x ou 5x, volta a 1x. Chave:
    `debug.clone.zoom240 1` mostra tudo.
  - Backups: `java_antes\*.antes_zoom120.java` e `*.antes_otico.java`; smali em `smali_patches\smali_otico\`.
- **Verificado na fix85:** 1080p 240 vindo de 0,6x e 3x, e 720p 240 vindo de 5x: `1* 1.5 2`, sem fechar. Pinça para fechar a
  240: fica em 1x (no 4K 30 a mesma pinça vai a 0,6x). Teste unitário: 40/40.
- **Verificado na fix84:** 1080p 120, 4K 120 e 1080p 240 vindos de 0,6x sem fechar. No 4K 120 a mudança não custa quadros: a
  frio, 20 perdidos em 468 com ela e 22 em 467 sem; quente (estado 2 a 3), 41 a 56 com e 14 a 56 sem. Câmera lenta: 0,6/1/2/3/5x
  respondem, sem fechar.
- **Teste de fumaça do Foto (fix85):** traseira 0,6/1/1,5/2/3/5x sem RAW, UW/W/T/ST com RAW, frontal 1x e 1,5x com e sem RAW: os
  5 controles e os 5 menus abrem; 0 fechamentos. No 2x a leitura da tela é lenta (4 a 7 s) e o teste precisou repetir a leitura; o
  app desenha no mesmo ritmo do 1x.
- **Não conferido:** quadros perdidos do 1080p 120 na fix85 (o Ique dispensou medir), trocar de lente durante a gravação a 120
  e clipes longos. (Na frontal, o 1080p 120 continua abrindo a sessão de alta velocidade: conferido no registro.)
- **APK:** `04_apks_e_chave\camera_ultra_v013_fix85_lentes_reais.apk` (sha256 `6e3a6897406e25cb…`), instalado e conferido no
  aparelho; igual a `camera_ultra_atual_instalado.apk` (o anterior, fix82, virou `…antes_fix85.apk`). A fix84 é
  `camera_ultra_v013_fix84_zoom120.apk` (sha256 `0afa595e22934bf0…`).

## 2026-12-25 — Estabilização digital apagada nos tamanhos em que ela não existe (fix83)

- **Defeito:** no 720p 240 e no 1080p 240 o painel de estabilização mostrava "digital" acesa, mas o toque não fazia nada
  (esses tamanhos não aceitam estabilização digital, fix79).
- **Mudança** (`02_codigo_fonte\jv\cam\src\br\clone\Fx.java`; antes em `java_antes\Fx.java.antes_painel240.java`):
  `digitalApagada` troca o item por uma cópia desabilitada ao montar o painel, e `stab` ignora o toque nela.
- **Teste no aparelho** (brilho do ícone na captura): antes, 720p 240 com as três opções em 255. Depois, "digital" em 165
  no 720p 240 e em 174 no 1080p 240, com as outras em 255; toque ignorado (`swVideoStabilization` = 0). No 4K 30 volta
  acesa: Desligado → 0 e Digital → 1. 0 fechamentos.
- **APK:** `04_apks_e_chave\camera_ultra_v013_fix83_painel240.apk` (sha256 `8e417cc9293b15ac…`).
- Chave: `debug.clone.vdis240 1` volta ao comportamento anterior.

## 2026-12-25 — A barra ISO/velocidade/EV/foco/WB não fica mais sumida (fix82)

- **Defeito:** a barra do Foto sumiu uma vez (fix81), depois de minutos atrás de outro app. Cada volta ao app esvazia a
  camada onde ela fica (`shootingmode.d.g()`), e algumas falhas em recolocá-la ficavam definitivas.
- **Mudança** (`02_codigo_fonte\jv\cam\src\br\clone\Fx.java`; antes em `java_antes\Fx.java.antes_barrasome.java` e
  `..._retentativa.java`):
  - um erro ao posicionar não desliga mais a barra (antes `proMgr = null`), e o que falhou é refeito no passo seguinte;
  - barra criada sem encaixe aparece (o passo "mostrar" roda pela janela);
  - erro ao montar a barra: tenta de novo (até 3 vezes, 1 s de intervalo);
  - um erro no vigia não o para mais;
  - com o app lento, espera ficar pronto em vez de montar sem ligação.
- **Teste no aparelho**, cada caso com falha forçada antes e depois (a falha, `debug.clone.probarfalha`, só existiu nas
  versões de teste e saiu do código):
  - erro ao posicionar, depois Vídeo → Foto: antes 0/5 controles, depois 5/5;
  - barra que não encaixa ao ser criada: antes 0/5, depois 5/5;
  - erro ao criar: antes 0/5, depois 5/5;
  - erro no vigia, sair do app e voltar: antes 0/5, depois 5/5;
  - posição que falha uma vez: antes não era reaplicada (registro), depois é;
  - app lento: antes montava antes de ficar pronto, depois espera (o efeito visível não foi reproduzido).
  - Versão final: abrir, sair e voltar, Vídeo → Foto, virar a câmera e abrir do zero na frontal: 5/5, sem fechamento.
  - Teste de fumaça na versão final: traseiras 0,6/1/1,5/2/3/5 sem RAW e UW/W/T/ST com RAW, e frontal 1 e 1,5 com e sem
    RAW: os 5 controles e os 5 menus de cima abrem; 0 fechamentos, 0 VerifyError.
- **APK:** `04_apks_e_chave\camera_ultra_v013_fix82_barra_volta.apk` (sha256 `bb30133f9216c319…`), instalado.
- Sem chave para desligar as correções; `debug.clone.probar=0` continua desligando a barra inteira.
- **Backups (25/12, passagem de bastão):** o APK também em `04_apks_e_chave\camera_ultra_atual_instalado.apk` (o
  anterior virou `…antes_fix82.apk`); árvore de build em `02_codigo_fonte\arvore_build_fix82_2026-12-25.zip` (91 MB,
  sem `build\`); scripts de teste em `05_testes_e_evidencias\scripts_2026-12-25\`; como continuar em
  `01_documentacao\PASSAGEM_DE_BASTAO.md`.

## 2026-12-25 — Filtros sem o "+" (fix81)

- **Pedido:** tirar o "+" (criar filtro a partir de foto), que neste app não consegue salvar.
- **Esconder não bastava** (fix80, só o XML): arrastando a lista até o começo, ela parava na posição do "+" e a própria
  rolagem abria "Selecione a foto para usar como filtro" (`na/p0.onScrollStateChanged`).
- **Mudança:** `res/layout/filter_menu_sub_filter_list_start_item.xml` com o "+" e o ponto invisíveis;
  `smali_classes4/na/p0.smali`: parando ali, a lista volta para "Original". Cópias e originais (`.antes_semmais`) em
  `02_codigo_fonte\smali_patches\`.
- **Teste no aparelho** (chave "Filtros" do Assistant ligada só para isso): escolher "Quente" e arrastar a lista até o
  começo. Na fix80 falha (abre o seletor); na fix81 passa nas quatro traseiras (com RAW) e na frontal: volta para
  "Original" sem abrir nada, sem fechar o app.
- No fim da lista não há "+"; há um botão de baixar mais filtros, não testado.
- **APK:** `04_apks_e_chave\camera_ultra_v013_fix81_filtros_sem_mais.apk` (sha256 `74f9e9a741630259…`), instalado.
- **Teste de fumaça** (barra ISO/SPEED/EV/FOCUS/WB e menus de cima): sem RAW, traseiras 0,6/1/1,5/2/3/5 e frontal 1 e 1,5,
  tudo abriu, sem fechamento. Um toque meu na barra de cima caiu num aviso de outro app que apareceu na hora; os
  scripts de teste agora só tocam no alto da tela quando não há aviso visível.
- **Barra sumida (observada uma vez, não reproduzida):** depois de ~6 min atrás de outro app, a barra ISO/SPEED/EV/
  FOCUS/WB não apareceu (RAW ligado, 4 traseiras e frontal; menus funcionando). Voltou ao abrir a câmera do zero.
  Ficou presente (5/5) em: abrir do zero, sair e voltar, trocar de câmera, repetir a sequência do teste, pouca memória,
  4 min em segundo plano e menus abertos. Por isso os controles **com RAW** ficaram sem teste nessa passada.

## 2026-12-25 — Bracketing de 7 quadros em cena clara (só conferência, fix79)

Passo, obturador e ISO no automático. Todas salvaram 7/7, sem fechar.

| Câmera | 1º quadro (−6 EV) | 4º (+1,5 EV) | 7º (+9 EV), estourado |
|---|---|---|---|
| 0,6x | 1/613, ISO 20 | 1/7, 40 | 1,67 s, 646 (97%) |
| 1x | 1/439, ISO 13 | 1/5, 27 | 1,17 s, 852 (99,9%) |
| 3x | 1/594, ISO 58 | 1/7, 115 | 1,72 s, 1845 (97%) |
| 5x (−6,1) | 1/139, ISO 30 | 0,65 s, 61 | 2,06 s, 3462 (99%) |
| Frontal | 1/963, ISO 25 | 1/11, 50 | 1,06 s, 795 (86%) |

- Degraus medidos (tempo × ISO): 2,4 a 2,6 EV entre vizinhos; 15,0 EV do 1º ao 7º; nenhuma exposição repetida.

## 2026-12-25 — WB manual comparado com a oficial (só medição, fix79)

Sala clara, cena sem cores fortes; média da prévia (só números, captura apagada) e AsShotNeutral dos DNG da oficial.

| | R/G e B/G na prévia: nosso | oficial |
|---|---|---|
| Frontal, automático | 1,00 e 1,03 | 1,01 e 1,03 |
| Frontal, 2300K | 0,38 e 2,57 | 0,13 e 3,26 |
| Frontal, 10000K | 1,13 e 0,86 | 1,30 e 0,88 |
| Traseira 1x, automático | 1,22 e 0,81 | 1,18 e 0,83 |
| Traseira 1x, 2300K | 0,60 e 1,46 | 0,64 e 1,45 |
| Traseira 1x, 10000K | 1,62 e 0,50 | 1,46 e 0,60 |

- Ganhos (R, B) da frontal: nosso 2300K 1,00 / 3,11 e 10000K 2,44 / 1,28; oficial 1,03 / 2,90 e 2,61 / 1,25.
- Leitura: a frontal nos extremos muda menos que a oficial; como os ganhos batem e a traseira também, a diferença deve
  ser a matriz de cor (mantemos a do automático). Não confirmado. Nada mudado no app.

## 2026-12-25 — Troca de zoom e de lente em cena clara (só medição, fix79)

Intervalo entre quadros da camada da prévia (SurfaceFlinger), prévia a 30 fps (mediana 33 ms).

| Caso | Maior intervalo |
|---|---|
| Sem RAW, botões 0,6/1/1,5/2/3/5 | 50 a 83 ms, câmera não reabre |
| Sem RAW, arrastando a régua 0,6x a 2,7x | 50 ms |
| RAW, UW/W/T/ST | 67 a 566 ms |
| Oficial no Pro, UW/W/T/ST | 383 a 433 ms (reabre a câmera em cada troca) |

## 2026-12-25 — Zebra em cena clara (só conferência, fix79)

- EV +4 na barra; captura da prévia sem e com "Padrão zebra". Listras nas áreas claras na 0,6x, 1x, 3x, 5x e
  frontal. Crash 0.
- O EV vale para todas as câmeras e continua depois de trocar de lente ou virar a câmera. Voltou a 0 no botão
  "Manual Exposição" do seletor (conferido na traseira e na frontal).
- Não conferido: celular deitado.

## 2026-12-25 — Modos de medição em cena clara (só conferência, fix79)

Sem RAW, sem toque na prévia (pedido conferido antes de cada foto). Sala iluminada por dentro.

| Câmera | Matriz | Centro | Ponto |
|---|---|---|---|
| 0,6x | 200, 1/120 | 200, 1/120 | 250, 1/120 (+0,3 EV) |
| 1x | 250, 1/180 | 160, 1/120 | 250, 1/120 (+0,6 EV) |
| 3x | 320, 1/60 | 320, 1/60 | 320, 1/60 (igual) |
| 5x | 640, 1/60 | 640, 1/60 | 500, 1/60 (−0,4 EV) |
| Frontal | 200, 1/120 | 200, 1/120 | 200, 1/30 (+2 EV) |

- Pedido da câmera: matriz 2, centro 0, ponto 1. EXIF: 1, 2 e 3. Crash 0.
- Toque na prévia e troca de modo: o pedido fica "com toque" (+4) até o brilho da cena mudar ou o tempo acabar.
  A oficial faz a mesma sequência (conferido no logcat dos dois apps). Nada mudado.
- Numa primeira rodada, sem conferir o pedido, três fotos de matriz saíram com EXIF de ponto; não repetiu.

## 2026-12-25 — Piso de ISO em cena clara (só medição, fix79)

Sala iluminada por dentro. Cada câmera no automático e no ISO mínimo, com a velocidade no automático (EXIF).

| Câmera | Nosso automático | Nosso piso | Diferença | Oficial Pro: automático → piso |
|---|---|---|---|---|
| 0,6x | 200, 1/120 | 20, 1/30 | −1,3 EV | (não mediu o automático) → 50, 1/30 |
| 1x | 200, 1/120 | 12, 1/10 | −0,5 EV | 160, 1/60 → 50, 1/20 (−0,1 EV) |
| 3x | 320, 1/60 | 50, 1/30 | −1,7 EV | 250, 1/30 → 50, 1/30 (−2,3 EV) |
| 5x | 500, 1/60 | 32, 1/30 | −3,0 EV | 500, 1/30 → 50, 1/30 (−3,3 EV) |
| Frontal | 200, 1/30 | 25, 1/15 | −2,0 EV | 250, 1/120 → 50, 1/30 (−0,3 EV) |

- Com RAW: o mesmo quadro (ISO gravado 21, 13, 58, 35 e 25).
- Conclusão: o escurecimento no piso vem do teto de velocidade, o mesmo da oficial. Nada mudado no app.
- A oficial estava gravando só DNG no Pro (ajuste que já estava nela).

## 2026-12-25 — fix79: 720p 240 deixa de perder quadros em cena clara (sem estabilização digital)

APK: `04_apks_e_chave\camera_ultra_v013_fix79_720p240.apk` (instalado; sha256 `24ac6d386c92ad99…`, conferido no
aparelho).

**Causa:** só o 720p 240 pedia estabilização digital à câmera (`swVideoStabilization` = 1, margem 20); 1080p 240 e
1080p 120 pedem 0. A entrada do 720p 240 usa a mesma tabela do 720p 30
(`BACK_CAMCORDER_RESOLUTION_FEATURE_MAP_1280X720`), que libera a estabilização.

**Como foi achado** (cena clara, 1x, 3 clipes em cada situação, quadros por segundo)
- Como estava: 169–171. HDR desligado: 158–174. Estabilização desligada: 229–233, sem perdas depois do 1º segundo.

**Correção**
- `jv\cam\src\br\clone\HfrCalc.java`: `semEstabDigital(nome)` (nome termina em `_240FPS`). Teste:
  `testes\HfrCalcTest.java` (22 casos; os dois de 240 falharam antes da regra).
- `jv\cam\src\br\clone\Fx.java`: `semEstabDigital(Enum)`.
- `smali te\c0.smali`, `x(ILl9/a2;)Z` ("vdis" do tamanho): chama o gancho no começo. Cópia anterior em
  `smali_patches\te_c0.smali.antes_estab240.smali`; a nova em `smali_patches\te_c0.smali`.
- Volta ao comportamento antigo: `debug.clone.vdis240 1` (conferida: o pedido volta a 1).

**Verificado no aparelho**
- 720p 240 na 1x: 234, 238 e 230 quadros/s (3 clipes de 4 s).
- 720p 240 em 0,6/1/1,5/2/3/5x (clipes de 2 s): nenhum quadro perdido depois do 1º segundo; o 1º sai a 196–221.
- Pedido: 4K 30 com estabilização digital, 720p 240 e 1080p 240 sem, e de volta ao 4K 30 com.
- Tocar em "digital" no painel no 720p 240 ou 1080p 240 não liga, e o ícone segue desligado.
- A frontal não oferece 240 (vai até 120).
- Sessão `hs: sessao de alta velocidade 1280x720`; arquivos continuam em HLG.
- Teste de fumaça do Foto (vale também para a fix78): 14 combinações de lente, frontal e traseira, sem e com RAW; os
  5 controles e os 5 menus abriram em todas; nenhuma queda.

**Não conferido:** clipes longos (aquecimento), cena escura e Log no 720p 240.

## 2026-12-25 — fix78: 1080p 120 deixa de perder quadros (sessão de alta velocidade)

APK: `04_apks_e_chave\camera_ultra_v013_fix78_1080p120.apk` (instalado; sha256 `87ebc0d7cc5401d6…`, conferido no
aparelho).

**Causa:** o 1080p 120 usava a sessão normal da câmera, que perde quadros. A sessão de alta velocidade, que o app já
usava no 240, só valia a partir de 240 quadros/s.

**Correção**
- `jv\cam\src\br\clone\HfrCalc.java`: `HSMIN_PADRAO = 120` e `altaVelocidade(...)`, a decisão que estava dentro de
  `Fx.trim`. Teste: `testes\HfrCalcTest.java` (16 casos; o 1080p 120 falhou antes da mudança).
- `jv\cam\src\br\clone\Fx.java`: `trim` usa `HfrCalc.altaVelocidade`.
- Volta ao comportamento antigo: `debug.clone.hsmin 240` (ou `debug.clone.hs 0`, que desliga também no 240).

**Antes de mudar (fix77, ligando a sessão pela chave), quadros perdidos depois do 1º segundo, clipes de 4 a 10 s**
- 1080p 120 na sessão normal: 14, 21 e 30. Na alta velocidade: 0, 0 e 2.
- Alta velocidade: 0 gravando em 5x, trocando 5x → 1x → 2x, com pausa e retomada, com HDR desligado e em Log;
  4 ao ligar e desligar a lanterna.
- Imagem igual à da sessão normal em HDR (HLG 10 bits), SDR e Log (quadro e brilho comparados).

**Verificado na fix78, sem chave de depuração**
- Log `hs: sessao de alta velocidade 1920x1080` na traseira 1x e 5x e na frontal; 0 quadros perdidos depois do 1º
  segundo nas três (clipes de 6 s). Sobra uma falha de cerca de 0,1 s no primeiro quadro.
- 720p 120, 1440p 120 e 4K 120 continuam na sessão normal, como antes.
- 1080p 240: 231–235 quadros/s (3 clipes).

**Não conferido:** compensação de exposição durante a gravação, clipes longos (aquecimento) e cena escura. O teste de
fumaça do Foto foi feito na fix79, que inclui estas mudanças.

## 2026-12-25 — Testes de vídeo na fix77: lentes, tamanhos, quadros por segundo e proporções

Só medição, sem mudança no app. Clipes de 2 s por combinação e de 6 s nos altos quadros por segundo; quadros perdidos
contados pelos intervalos entre quadros (ffprobe). Estado térmico 1–3.

**Traseira (0,6x, 1x, 3x, 5x)**
- 4K 24/30/60, 1440p 30/60, 1080p 24/30/60 e 720p 24/30/60: sem perdas (1 quadro no 4K 60 da 5x).
- 8K 24 (0,6x, 1x, 5x): perdas só no começo; nenhuma depois do 1º segundo.
- 120 quadros, clipes de 6 s, perdidos depois do 1º segundo: 4K 1x 18 de 590; 1440p 0,6x 6 de 598 e 1x 21 de 586;
  1080p 1x 53 de 557 (aparelho quente, estado 3); 720p 0,6x 4 de 600 e 1x 6 de 597.
- 1080p 240: 228–233 quadros/s. 720p 240: ver fix77.

**Frontal (1x e 1,5x):** 4K 24/30/60, 1080p 24/30/60/120 e 720p 24/30/60/120 sem perdas depois do 1º segundo
(em 120: 0 a 1; até 3 no começo).

**Proporções (30 quadros/s)**
- 4:3 em 4K (3840×2880): perde 2 a 3 quadros no primeiro instante, em todas as lentes; nenhum depois do 1º segundo.
- 4:3 em 1080p (1920×1440), 1:1 e Full (2336×1080): sem perdas, traseira e frontal.

**Formato:** com HDR ligado os vídeos saem em HLG; o HDR10+ não é oferecido nem pelo nosso app nem pelo oficial
("Formato de vídeo": HEVC, H.264, alta taxa de bits, HDR e Log).

**Observado, não investigado:** em 4K 120 e 1080p 120 a fileira de zoom mostra só 1, 1,5 e a lente atual (2 ou 5);
0,6x e 3x não aparecem (igual na fix76). O modo Vídeo da câmera oficial só oferece 30 e 60 quadros em FHD e UHD, então
não há comparação com ela em 120.

## 2026-12-25 — fix77: vídeo 720p 240 passa a gravar em alta velocidade

APK: `04_apks_e_chave\camera_ultra_v013_fix77_720p240.apk` (instalado; sha256 `19af7bec1e850f88…`, conferido no
aparelho).

**Causa:** em 720p 240 a prévia saía em 1920×1080 e a gravação em 1280×720. A sessão de alta velocidade exige o mesmo
tamanho (`Fx.trim`), então a câmera caía na sessão normal (134–142 quadros/s em todas as lentes traseiras).

**Correção**
- `jv\cam\src\br\clone\HfrCalc.java` (novo, sem Android): só a gravação 1280×720 a 240 fps com prévia 1920×1080
  passa a prévia para 1280×720. Teste: `testes\HfrCalcTest.java` (8 casos; falhou antes da regra).
- `jv\cam\src\br\clone\Hfr.java` (novo): lê a resolução de gravação e aplica a regra.
- `smali_patches\vb_c.smali`: `vb.c.k` (tamanho da prévia) chama o original (`kOrig`) e depois `Hfr.previa`. Backup:
  `vb_c.smali.antes_hfr720.smali`.

**Verificado no aparelho** (traseira, cena escura, estado térmico 1–3)
- Log: `hs: sessao de alta velocidade 1280x720`.
- 1x, clipes de 3–4 s depois do primeiro: 227–239 quadros/s (antes 134–142).
- 1º clipe depois de escolher o modo: 165–196 quadros/s.
- Clipes de 2 s por lente: 1x 231,8; 3x 225,6; 5x 223,3; 0,6x 164,9 (era o primeiro clipe).
- 1080p 240 inalterado: 240 quadros/s depois do 1º segundo.
- Fumaça do Foto (ISO, SPEED, EV, FOCUS, WB e os 5 menus), sem e com RAW, em todas as lentes traseiras e frontais:
  tudo abriu, 0 fechamentos, nenhuma prévia alterada no Foto.

**Em aberto:** o 1º clipe. Nele a própria câmera entrega ~176 quadros/s (contados nos buffers do serviço de câmera), e
não o codificador. HDR, estabilização e parâmetros de sessão foram descartados como causa (o teste com parâmetros de
sessão foi desfeito). Nos clipes seguintes a estabilização desligada perdeu menos (1 e 9 quadros depois do 1º segundo,
contra 15 e 42 ligada; poucas amostras).

**Não conferido:** 720p 240 numa cena clara.

## 2026-12-25 — fix76: balanço de branco manual da frontal sem verde/magenta

APK: `04_apks_e_chave\camera_ultra_v013_fix76_wb_frontal.apk` (instalado; sha256 `23f40235bc41c2a4…`).

**Causa:** a frontal ignora o Kelvin da Samsung, então o manual liga o modo de matriz do Android
(`COLOR_CORRECTION_MODE=0`) e mandava só os ganhos. Sem a matriz, o aparelho aplicava a identidade (cor crua do
sensor). Medido: automático `[114 30 -16; -4 166 -34; 15 -13 126]/128`, manual `[128 0 0; 0 128 0; 0 0 128]/128`.
As traseiras usam o Kelvin da Samsung, com matriz calibrada, e não tinham o defeito.

**Correção** (`02_codigo_fonte\jv\cam\src\br\clone\`; cópia anterior em `jv\Fx.java.antes_wb_frontal.java`)
- `WbCalc.java` (novo, sem Android): Kelvin → cromaticidade do corpo negro → ganhos pelas matrizes de calibração do
  sensor. Teste: `testes\WbCalcTest.java` (21 casos).
- `Fx.java`: o manual da frontal leva os ganhos do último automático ao Kelvin pedido e manda junto a matriz de cor
  desse automático. Se nenhum quadro automático tiver sido visto, usa as matrizes do próprio sensor. Vale para as
  câmeras frontais 1 e 3.

**Verificado no aparelho** (cena escura):
- No Kelvin do automático (5300K): manual R 1,899 / B 1,701; automático R 1,899 / B 1,698.
- JPG sem RAW: 2800K sai azulado (B/G 2,04), automático 1,10, 8000K sai quente (R/G 1,06, B/G 0,99).
- JPG + DNG com RAW: 3000K → B/G 1,47 e neutro do DNG 0,828 / 1 / 0,374; automático → 1,07 e 0,515 / 1 / 0,558.
- Frontal 1x e 1,5x (as duas usam a câmera 1). Traseiras UW/W/T/ST: manual com matriz calibrada e volta ao automático.
- Fumaça (ISO, SPEED, EV, FOCUS, WB e os 5 menus): RAW ligado (UW/W/T/ST, frontal 1/1,5) e desligado
  (0,6/1/1,5/2/3/5, frontal 1/1,5): tudo abriu, 0 fechamentos.

**Não conferido:** cor numa cena clara e colorida, comparada a olho com a câmera oficial.

## 2026-12-25 — fix75: escadas de bracketing DNG sem quadro repetido; 1,5x grava 35 mm

APK: `04_apks_e_chave\camera_ultra_v013_fix75_bracketing_35mm.apk` (instalado; sha256 `d9c2975a5882a6cd…`,
conferido no aparelho).

**Antes:** o bracketing mantinha o ISO da medição em todos os quadros e, no limite do sensor, dois quadros saíam com a
mesma exposição (medido em 24/12: BKT1 e BKT2 a 0,07 EV). O 1,5x gravava "equivalente 34 mm".

**Bracketing** (conforme a seção 4 da lista de prioridades)
- Passo **Auto** (novo padrão): 3 e 5 quadros de 3 em 3 EV, 7 quadros de 2,5 em 2,5 EV, começando 6 EV abaixo da
  medição para guardar as altas luzes. Passos manuais (0,5 a 3) continuam centrados. A preferência antiga (2 EV) não é
  reaproveitada.
- Os quadros nunca saem do alcance do sensor: se faltar num lado, a escada desliza; se não couber, o alcance é
  dividido entre eles.
- Com ISO e obturador em Auto: ISO mínimo do sensor até 1/15 s, depois o dobro, e só então sobe o bastante para não
  passar de 2 s. Com um valor manual, vale o que foi escolhido.
- A linha de informação mostra `tempo@ISO` por quadro, em até duas linhas.

**35 mm:** na lente principal, 34 vira 35 no EXIF do JPG (1,5x = 34,5).

**Também:** o log de diagnóstico (`debug.clone.reqlog=1`) passa a registrar os ganhos de cor e a matriz aplicados,
para investigar o balanço de branco.

**Arquivos:** `BktCalc.java`, `Bkt.java`, `Limites.java`, `Fx.java` (antes: `jv\Bkt.java.antes_escadas.java`,
`jv\BktCalc.java.antes_escadas.java`, `jv\cam\src\br\clone\*` da fix74). Testes: `BktCalcTest` 56 ok (23 casos novos
falharam antes), `LimitesTest` 115 ok (3 novos falharam antes); os demais testes de PC passam.

| Testado no aparelho (25/12, sala escura) | Resultado |
|---|---|
| Plano de 7 quadros na 1x | 1/60 ISO 12 → 2 s ISO 3200, 2,5 EV entre vizinhos, nenhum repetido |
| Plano de 5 quadros em 0,6x, 3x, 5x e frontal | começa no ISO mínimo de cada sensor (19, 50, 28, 25), sem repetir |
| Disparo de 5 quadros na 1x | 5 de 5 DNG salvos; no sensor, 3,0 EV exatos entre os quadros |
| 1/60 e ISO 100 manuais, 3 quadros | 1/480 · 1/60 · 1/7, centrado no escolhido |
| EXIF no 1,5x e no 1x | 35 mm e 23 mm |

**Não testado:** disparo de 7 quadros; cena clara (onde a escada Auto encosta no tempo mínimo). **Fora:** a regra de
gravar todas as exposições num DNG fundido (não há fusão no app).

## 2026-12-25 — fix74: a barra mostra o que o automático escolheu; cada lente tem seu piso de ISO

APK: `04_apks_e_chave\camera_ultra_v013_fix74_barra_auto_piso_iso.apk` (instalado; sha256 `68f1e260288a2c4a…`,
conferido no aparelho).

**Antes:** em automático a barra dizia só "AUTO" em ISO, velocidade e WB. Sem RAW, o seletor de ISO deixava escolher
12 na 0,6x, 3x e 5x, mas a foto saía com o piso do sensor; e a conta do tempo automático usava o 12, não o piso.

**A oficial** (modo Pro, mesma cena escura, 25/12): `ISO 3200 A · 1/10s A · WB 4100K A`.

**Correção**
- ISO e velocidade mostram o passo mais perto do que a prévia está usando (com um deles manual, o que a foto vai
  levar; com RAW e limites do Auto ligados, já dentro do limite). O WB mostra o Kelvin: a câmera só o entrega pela
  chave que o app usa (`SemCaptureResult.G`).
- O texto não pisca: o passo só é reescolhido quando a medida se afasta mais de 5% da que o escolheu (WB: 75 K).
- O piso do ISO é o do sensor que faz a foto (a câmera informa qual em cada quadro), no primeiro passo que ele
  aceita: 0,6x 20, 1x e 2x 12, 3x 50, 5x 32, frontal 25. Um ISO 12 escolhido na 1x vale 50 na 3x e volta a 12 na 1x.

**Arquivos:** `Fx.java`, `IsoDial.java`, `Limites.java` (antes: `jv\*.java.antes_fix74.java`); gancho em
`ge/h.smali` (piso do seletor; antes: `smali_patches\ge_h.smali.antes_iso_piso.smali`). Testes: `IsoDialTest` 48 ok
(os casos novos falharam antes) e `LimitesTest` 105 ok (9 novos falharam antes).

| Testado no aparelho (25/12, sala escura) | Resultado |
|---|---|
| Barra × EXIF no automático: W com RAW, 1x, 3x e frontal | iguais (o passo mais perto) |
| Velocidade manual 8 s (ISO automático) | barra `ISO 40 · 8s`, foto ISO 40 e 8 s |
| Valores em todas as lentes, com e sem RAW e na frontal, cena parada | nenhum troca-troca (20 s na W) |
| ISO no mínimo sem RAW: 0,6x, 1x, 2x, 3x, 5x e frontal | 20, 12, 12, 50, 32 e 25, iguais no EXIF |
| ISO no mínimo com RAW: UW, W, T, ST | seletor 20, 12, 50, 32; o arquivo sai 21, 13, 58 e 35 |
| ISO 12 escolhido na 1x, depois 3x e volta | barra e foto 50 na 3x; 12 de novo na 1x |
| Teste de fumaça (ISO, SPEED, EV, FOCUS, WB), com e sem RAW, traseiras e frontal | tudo ok, 0 fechamentos |

**Observações:** na mesma cena a oficial no Pro escolheu 1/10 com ISO 3200 e o nosso Foto 1/20 com ISO 6400: é o
automático do modo Foto, não alterado. **Não testado:** cena clara (onde o piso muda a exposição da velocidade
automática) e flash.

## 2026-12-25 — fix73: com ISO manual, o obturador automático passa de 1/30, igual à câmera oficial

APK: `04_apks_e_chave\camera_ultra_v013_fix73_iso_auto.apk` (instalado; sha256 `b481eef9b5b06238…`, conferido no
aparelho).

**Causa:** no manual do Foto, com só o ISO escolhido, o tempo automático parava em 1/30 (`Fx.manualExp`).

**O que a oficial faz** (modo Pro, medido no aparelho em 25/12, sala com meia-luz): com ISO travado baixo o
automático vai até **1/10 na 1x** (ISO 50, 100 e 200 → 1/10; 400 → 1/20; 800 → 1/45), **1/15 na frontal** e **1/30
em UW, T e ST**.

**Correção:** `Limites.tetoAuto` (teto por lente) e `Limites.tempoAuto`, usados na prévia e na foto. O prazo do
disparo passa a somar a folga dos quadros lentos também no ISO manual.

**Arquivos:** `Limites.java`, `Fx.java` (antes: `jv\Fx.java.antes_fix73.java`, `jv\Limites.java.antes_fix73.java`);
teste `testes\LimitesTest.java`, 96 ok (os 7 casos novos da principal e da frontal falharam antes da correção).

| Testado no aparelho (25/12, meia-luz, ISO no mínimo do seletor) | Resultado (EXIF da foto) |
|---|---|
| Sem RAW: 1x, 1,5x, 2x | 1/10 |
| Sem RAW: 0,6x, 3x, 5x | 1/30 (ISO real 20, 50 e 32: o piso de cada lente) |
| Com RAW: W | 1/10 no JPG e no DNG; a prévia fica em 1/15 com ISO 1,5x maior |
| Com RAW: UW, T, ST | 1/30 |
| Frontal 1x e 1,5x (sem RAW); frontal com RAW | 1/15 |
| 1x sem RAW, ISO 6400 | 1/12: abaixo do teto a compensação segue normal |
| Teste de fumaça (ISO, SPEED, EV, FOCUS, WB), com e sem RAW, traseiras e frontal | tudo abre, nenhum fechamento |

**Não testado:** cena clara (o automático fica acima do teto, como antes). O modo Pro escondido não foi alterado
(continua em 1/30).

## 2026-12-24 — fix72: limites do Auto (velocidade mínima e ISO máximo) com mais opções, também com RAW

APK: `04_apks_e_chave\camera_ultra_v013_fix72_limites.apk` (instalado; sha256 `fb9cefd07a5c…`, conferido no
aparelho). Camera Assistant: `04_apks_e_chave\assistente_ultra_limites.apk` (instalado, conferido por sha256; mesmo
certificado do anterior).

**O que muda**
- Assistant > "Controles avançad. do modo Foto": velocidade mínima de 1/1000 a 1/4 e ISO máximo de 50 a 6400.
- Vale em todos os modos e câmeras, menos no Noturno (os dois) e no Hyperlapse (o tempo).
- Com RAW o aparelho ignora as chaves de limite: a foto (um quadro) passa a aplicar o limite sozinha, partindo da
  exposição da prévia. Só na traseira e com o flash desligado ou em lanterna.
- Frontal: o aparelho ignora as duas chaves; a velocidade mínima vai pela faixa de fps (1/15, 1/30, 1/60).

**Arquivos:** `jv\cam\src\br\clone\Limites.java` (novo; teste `testes\LimitesTest.java`, 80 ok), `Fx.java` (antes:
`jv\Fx.java.antes_fix72.java`), `sd\i.smali` e `ac\a.smali` (antes: `smali_patches\*.antes_limites.smali`),
Assistant `res\values\arrays.xml` (antes: `smali_patches\uast_arrays.xml.antes_limites.xml`).
**Chaves de teste:** `debug.clone.limites=0` desliga; `debug.clone.isolimite` e `debug.clone.tempolimite` (ms) forçam
valores.

| Testado no aparelho (24/12, noite, pouca luz, fotos de 12 MP) | Resultado |
|---|---|
| Sem RAW, ISO 400 + 1/120, as 6 traseiras (0,6 a 5x) | foto: ISO 400 e 1/120 |
| Com RAW, ISO 400 + 1/120, UW / W / T / ST | foto em 1/120; JPG e DNG gravam ISO 425 a 461; a prévia não mostra o limite |
| Com RAW, só ISO 400 (1x) | ISO 444; o tempo sobe para 1/15 |
| Com RAW, só 1/30 (1x) | 1/30 e ISO 3548: o manual com RAW para em 3200, a foto sai mais escura que a prévia |
| Frontal, pedindo 1/30 e 1/120 | 1/30 e 1/60 (o mais rápido que ela aceita); ISO 8000 e 16000 |
| Valores escolhidos pelo Assistant (400 + 1/120) | obedecidos (com RAW na 1x; sem RAW na 1x e 3x); em "Nenhum" para de limitar |
| Vídeo, 6 traseiras e frontal | **ignora os limites** (vídeos gravados com e sem limite: brilho 28,5 e 28,6) |
| Noturno | limites desligados |
| Teste de fumaça (ISO, SPEED, EV, FOCUS, WB), todas as lentes, com e sem RAW | tudo abre, nenhum fechamento |

**Não dá, pelo que foi medido:** ISO mínimo e velocidade máxima (não há chave; só no manual, perdendo o HDR); ISO
máximo na frontal (a foto dela sai com a exposição da prévia, diga o pedido o que disser); limites no vídeo.

**Não testado:** flash automático/ligado junto com limite; resolução de 24 MP (o próprio Assistant avisa que os limites
valem só em 12 MP). O bracketing DNG não usa os limites.

---

## 2026-12-24 — fix71: a barra ISO/velocidade/EV/foco/WB voltava a fechar o app (defeito do fix70)

APK: `04_apks_e_chave\camera_ultra_v013_fix71_barra_pro.apk` (instalado; sha256 `ee93e297250f…`, conferido no
aparelho).

**Defeito:** no fix70, tocar em qualquer controle da barra do Foto fechava o app (`NullPointerException` em
`xd.p0.x2`). Os dois "voltou para a tela inicial" anotados durante os testes do fix70 eram esse fechamento.
**Causa:** ao esconder o Pro, o app perdeu o registro do modo 3; a barra pede o comando desse modo ao montar
(`probar: motor falhou — There is no command id corresponding to the shooting mode id : 3`) e ficava pela metade.
**Correção:** novo `ModoOculto.java` (teste `testes\ModoOcultoTest.java`, 12 ok; antes da correção, 2 falhas): o Pro
escondido continua registrado, só desligado e fora do "Mais". `Fx.modeAttr` usa essa classe (antes:
`jv\Fx.java.antes_fix71.java`).

| Testado no aparelho (24/12, ~22h) | Resultado |
|---|---|
| ISO, velocidade, EV, foco e WB abrem: RAW em UW / W / T / ST; sem RAW em 0,6 / 1 / 1,5 / 2 / 3 / 5x; frontal | todos |
| ISO manual e volta ao automático: UW, W, T, ST, frontal e 1x sem RAW | ok |
| Menus Flash, Temporizador, Proporção, Medição e Monitor | abrem |
| Pro escondido: "Mais" e pedido de abrir no Pro | não aparece; abre o Foto |
| Foto na 1x com RAW | salvou `20261224_HORA` .jpg e .dng |
| Fechamentos do app no registro | nenhum |

Visto no teste, sem relação com o defeito (está assim desde antes): com ISO manual e velocidade automática, o obturador
automático para em 1/30, então em pouca luz a prévia escurece muito (ISO 40). Anotado na lista.

Teste de fumaça novo, para rodar depois de cada build: `02_codigo_fonte\testes\fumaca_barra.ps1` (ainda não rodado
desta forma; os passos dele foram os usados acima).

---

## 2026-12-24 — fix70: zebra e false color no Foto, modo Pro escondido, ícone do histograma

**Atenção: este build fecha o app ao tocar na barra ISO/velocidade/EV/foco/WB (corrigido no fix71).**

APK: `04_apks_e_chave\camera_ultra_v013_fix70_monitor_sem_pro.apk` (sha256 `23399e80cd38…`,
conferido contra o APK puxado do aparelho).

**Por que o efeito não aparecia:** a câmera da Samsung só desenha zebra e false color na câmera separada que o app
oficial abre no Pro. O nosso app abre a câmera traseira geral: o pedido leva `exposureMonitorMode=2` (visto no
`dumpsys media.camera`) e nada é desenhado. Agora o **app desenha por cima da prévia**, sem tocar na captura.

Java: novos `Monitor.java`, `MonitorCalc.java` (testes `testes\MonitorCalcTest.java`, 47 ok) e `ModoInicial.java`
(`testes\ModoInicialTest.java`, 8 ok). `Fx.java`: ícone do monitor na Foto, escolha e nível lidos do menu do Pro,
Pro na lista de modos ocultos, `boot` usa o `ModoInicial`, botão BKT DNG desceu (cobria a engrenagem).
`Ocultos.java`: chave "Modo Pro". `Histo.java`: ícone fechado. Antes: `jv\Fx.java.antes_fix70.java`.
Smali: `vc/r0.smali` e `vc/k0.smali` (o Foto conta como Pro ao salvar e ler o monitor; antes
`smali_patches\vc_r0.smali.antes_monitor.smali` e `vc_k0.smali.antes_monitor.smali`); `p8/p.smali`, `H(II)` avisa o
desenho quando o menu muda (antes `smali_patches\p8_p.smali.antes_monitor.smali`; cópia `smali_patches\p8_p.smali`).
Desligar o desenho e o ícone: `debug.clone.monitor=0`. Voltar o Pro: "Ícones e modos" → "Modo Pro".

- **False color:** faixas da legenda da Samsung; cores iguais às que a oficial mostra na tela (medidas na captura
  dela). Verde e amarelo saem um pouco diferentes. **Zebra:** listras brancas e pretas, nível de 70 a 100 do menu.
- **Histograma (defeito do fix69):** o ícone ficava invisível ao abrir o app até o primeiro toque. Corrigido.

| Testado no aparelho | Resultado |
|---|---|
| False color, traseira sem RAW: 0,6 / 1 / 1,5 / 2 / 3 / 5x | aparece em todos |
| False color, RAW: UW / W / T / ST | aparece em todas |
| Frontal | aparece, alinhado com a prévia (não espelhado) |
| Zebra na 1x | igual à oficial (comparado na tela) |
| "Desativado" no menu | prévia normal |
| Toque na prévia com efeito | anel de foco e ajuste de exposição aparecem por cima |
| Vídeo / volta ao Foto | sem efeito no vídeo; volta no Foto |
| Galeria e volta / abrir o app com a escolha salva | efeito aparece |
| Foto tirada com false color | sem as cores (20261224_HORA .jpg/.dng) |
| Pro com a chave ligada | funciona, com a legenda do próprio app (uma só) |
| Modo Pro escondido | não está em "Mais"; pedir o Pro na abertura abre o Foto, sem crash |
| Chave "Modo Pro" ligada e desligada | o Pro aparece e some após reiniciar |
| Ícone do histograma | visível ao abrir; abre e fecha |

**Não testado:** zebra nas outras lentes e na frontal (cena escura); celular deitado; consumo e aquecimento com o
efeito ligado; reabertura com "modo salvo = Pro" (só no teste de unidade: o app já não abre um modo escondido).
**Ficou de fora:** as "predefinições salvas" do Pro não existem no Foto.

---

## 2026-12-24 — fix69: histograma no modo Foto

APK: `04_apks_e_chave\camera_ultra_v013_fix69_histograma.apk` (é o que foi instalado; sha256 `6d58340b3d2f…`, conferido
contra o APK puxado do aparelho).
Java: novo `Histo.java`; `HistoCalc.giroDaTela` (testes em `testes\HistoCalcTest.java`, 46 ok); `Fx.dualPhysSession` chama
`Histo.pedido` e `findEngine`/`prop` passaram a ser do pacote (antes: `jv\Fx.java.antes_fix69.java`).
Smali: `v8/w.smali`, `isEnabled()` (antes: `smali_patches\v8_w.smali.antes_histograma.smali`; cópia: `smali_patches\v8_w.smali`).
Desligar: `debug.clone.histo=0`.

- **O que faz:** o histograma do Pro aparece no Foto, no canto de cima à direita, no mesmo lugar do Pro. Um toque abre e
  fecha. Começa fechado, lembra a escolha e não abre sozinho por 3 s como no Pro.
- **Defeito achado no teste:** ao trocar traseira/frontal o quadro congelava. O app desfaz o envio dos quadros na sessão
  nova e o motor continuava marcado como ligado. Agora os dois são conferidos a cada sessão.

| Testado no aparelho | Resultado |
|---|---|
| Traseiras com RAW: UW, W, T, ST | atualiza depois de cada troca |
| Sem RAW: 0,6x, 1x, 3x, 5x | atualiza |
| Frontal e volta, duas vezes | atualiza |
| Vídeo e volta | some no Vídeo (motor desligado) e volta |
| Tocar para fechar e abrir | fecha (motor desligado) e reabre com desenho |
| Fechar o app e abrir de novo | volta como estava (aberto e fechado) |
| Foto com o quadro aberto e RAW ligado | salvou JPG e DNG, sem crash, segue atualizando |
| Modo Pro | o histograma dele continua funcionando |

Não conferido: o giro com o celular deitado (precisa virar o aparelho).

---

## 2026-12-24 — fix68: modos de medição (pontual, matricial, centro ponderada) no modo Foto

APK: `04_apks_e_chave\camera_ultra_v013_fix68_medicao.apk` (o instalado naquele momento, copiado do aparelho; sha256
`4d1c574e7f6d540b…`). Inclui as anteriores. Leva também duas classes sem nenhuma chamada: `Medicao` (sobra da
primeira tentativa) e `HistoCalc` (começo do histograma).
Java: `Fx.fotoFerramentas` (ícone na barra da Foto) e `Fx.modoMedicao` (antes: `jv\Fx.java.antes_fix68.java`).
`Medicao.java` e `testes\MedicaoTest.java` ficaram sem uso e foram renomeados para `.sem_uso`.
Smali: `vc/r0.smali` e `vc/k0.smali`, uma chamada em cada (cópias em `smali_patches\vc_r0.smali` e `vc_k0.smali`;
antes: `vc_r0.smali.antes_medicao.smali` e `vc_k0.smali.antes_medicao.smali`).
Desligar o ícone: `debug.clone.medicao=0`.

- **Pedido:** modos de medição no Foto (seção 2 da lista de prioridades).
- **Causa de não funcionar só com o ícone:** o app salvava e lia a escolha (`EXPOSURE_METERING`) apenas no modo Pro.
- **Correção:** nesses dois pontos o Foto conta como Pro. O próprio app passa a pôr
  `samsung.android.control.meteringMode` na prévia e na foto.

| Testado no aparelho | Resultado |
|---|---|
| Pedido da prévia, sem toque, 0,6x, 1x, 3x, 5x e frontal | pontual 1, matricial 2, centro 0 |
| Depois de tocar na tela, nas mesmas | 5, 6 e 4 |
| EXIF da foto sem toque, nas mesmas | pontual 3, matricial 1 (a Samsung grava "média"), centro 2 |
| EXIF da foto com toque (matricial) | 3 (mede no ponto tocado) |
| Com RAW ligado, só na 1x, JPG | centro 2, pontual 3, matricial 1 |
| Escolher pontual, forçar o fechamento do app e abrir de novo (1x) | a prévia volta em pontual |

Não conferido: diferença visível de exposição entre os modos (a cena estava escura e as três fotos com RAW saíram
iguais) e o campo de medição dentro do DNG.

Um alarme falso no meio do teste: o roteiro tocava na tela antes de fotografar, e por isso todas as fotos saíam como
pontual.

---

## 2026-12-24 — fix67: ícone da Foto em movimento ficava ligado depois que o RAW a desligava

APK: `04_apks_e_chave\camera_ultra_v013_fix67_icone_movimento.apk` (instalado; o do aparelho é idêntico, sha256
`a7e74c54c860afc5…`). Inclui as anteriores.
Java: `Fx.movimentoDesligado` (antes: `jv\Fx.java.antes_fix67.java`). Smali: `br/clone/Caps.smali`, uma chamada
(cópia em `smali_patches\Caps.smali`, antes: `Caps.smali.antes_icone_movimento.smali`).

- **Defeito:** ligar o RAW com a Foto em movimento ligada desligava a função (a foto saía sem vídeo), mas o ícone
  continuava amarelo.
- **Causa:** o app grava o "desligado" direto na preferência, sem avisar a barra.
- **Correção:** ao desligar, o ícone também é atualizado.

| Testado no aparelho | Resultado |
|---|---|
| Ligar Foto em movimento, ligar o RAW (traseira) | antes: ícone continua amarelo; depois: ícone desligado |
| O mesmo saindo dos zooms 0,6x, 1x, 3x e 5x | ícone desligado, RAW volta, sem erro na tela |
| O mesmo na frontal | ícone desligado |
| Sentido contrário (ligar Foto em movimento com o RAW ligado) | o RAW desliga e o ícone dele acompanha |

Visto uma única vez, sem causa conhecida: "Erro na câmera" na primeira abertura depois de instalar o fix67, durante
essa troca. Não voltou em 3 reinstalações e mais de 10 repetições.

---

## 2026-12-24 — fix66: enquadramento automático derrubava a câmera com o vídeo HDR ligado

APK: `04_apks_e_chave\camera_ultra_v013_fix66_enquadra.apk` (instalado; o do aparelho é idêntico, sha256
`9665853c1b153dd2…`). Inclui as fix64 e fix65.
Java: novo `DimExtra.java`; `Fx.dimExtra` (antes: `jv\Fx.java.antes_fix66.java`). Smali: `vc/r.smali` (`DimController`,
método `h`; cópia em `smali_patches\vc_r.smali`, antes: `vc_r.smali.antes_dim_enquadra.smali`), uma chamada.
Teste: `testes\DimExtraTest.java` (4 ok).

- **Defeito:** no vídeo, tocar em "Enquadramento automático" mostrava "Erro na câmera" e o app fechava. O botão só
  aparece com a chave ligada em "Ícones e modos" do Assistente (estava ligada).
- **Causa:** com o vídeo HDR (HLG, 10 bits) ligado, o aparelho recusa a configuração da câmera (registro do
  sistema: `Feature Port <=> XML Port Not matching`, `configureStreams ... -19`). O app já desliga sozinho várias
  opções quando o enquadramento liga (HDR10+, super estável, gravação dupla e outras), mas não o HDR (HLG).
- **Correção:** o enquadramento também desliga e esmaece o HDR, pelo mecanismo do próprio app; ao desligar o
  enquadramento o HDR volta como estava.
- A câmera oficial deste aparelho não oferece enquadramento automático no vídeo (barra, painel rápido e
  configurações conferidos), então não há comportamento oficial para copiar.

| Testado no aparelho | Resultado |
|---|---|
| Traseira, HDR ligado, ligar o enquadramento | antes: erro e o app fecha; depois: liga, HDR desliga, volta ao desligar |
| Frontal, o mesmo | liga sem erro, HDR volta ao desligar |
| Gravar com o enquadramento ligado | frontal e traseira gravaram o arquivo (FHD 30), sem falha |
| Reabrir o app depois | abre no vídeo sem erro; enquadramento desligado e HDR ligado |
| Tocar no HDR esmaecido | nada muda, sem erro |

Não testado: se o enquadramento acompanha bem uma pessoa (a gravação foi só da cena parada).

---

## 2026-12-24 — fix65: pinça de zoom no vídeo da frontal

APK: `04_apks_e_chave\camera_ultra_v013_fix65_pinca.apk` (instalado; o do aparelho é idêntico, sha256
`71db3d9aa93b1143…`). Inclui a fix64.
Smali: `re/q.smali` (`VideoZoomController.isZoomAvailable`; cópia em `smali_patches\re_q.smali`, antes:
`re_q.smali.antes_pinca_frontal.smali`), três instruções com `Caps.frontSkip`, a mesma chave que já libera os botões.

- **Defeito:** no vídeo com a frontal a pinça mostrava o aviso de zoom restrito e não fazia nada, embora 1x/1,5x
  funcionassem. O app recusa de propósito a pinça na frontal fora da gravação simultânea.
- **Correção:** com o zoom livre da frontal ligado, a recusa é pulada.

A pinça foi simulada no aparelho com dois dedos (`sendevent` é negado neste Android; o programa de teste fica fora do
app e foi apagado do celular).

| Testado no aparelho | Resultado |
|---|---|
| Vídeo frontal, parado | antes: aviso e nada; depois: até 3,4x (o pedido da câmera levou `zoomRatio` 3,41) e volta a 1x |
| Vídeo frontal, gravando | 1x → 2,1x, gravou o arquivo, sem aviso nem falha |
| Vídeo traseiro | 1,1x → 5,1x e volta, como antes |
| Foto frontal | 1x → 2,1x e volta, como antes |

---

## 2026-12-24 — fix64: o topo do seletor de ISO acompanha a câmera e o RAW

APK: `04_apks_e_chave\camera_ultra_v013_fix64_iso.apk` (instalado; o do aparelho é idêntico, sha256
`19f17784844085859…`). Inclui a fix63.
Arquivos: `Fx.java` (antes: `jv\Fx.java.antes_fix64.java`), `IsoDial.java` (antes: `jv\IsoDial.java.antes_fix64.java`),
teste `testes\IsoDialTest.java`. Sem mudança em smali.

- **Defeito:** o app calcula o topo do seletor uma vez, ao montar a barra. Ligar ou desligar o RAW, ou trocar para a
  frontal, não mudava o topo (abria com RAW desligado → 6400 também com RAW; abria com RAW → 3200 depois de desligar).
- **Correção:** quando mudam câmera, lente do RAW ou RAW, o cálculo e os rótulos do seletor são refeitos. Um ISO já
  escolhido acima do topo novo desce para o topo.

| Testado no aparelho (topo lido no seletor) | Resultado |
|---|---|
| Sem RAW: 0,6x, 1x, 3x, 5x | 6400 em todas |
| Com RAW: 0,6x, 1x, 3x, 5x | 3200 em todas |
| Frontal, sem e com RAW | 3200 |
| Abrir o app do zero com RAW ligado / desligado | 3200 / 6400, e acompanha ao alternar |
| 6400 escolhido sem RAW e depois ligar o RAW | o valor e o topo passam a 3200 |
| Com RAW: 3200 na 1x, ir para a 5x e voltar | 5x em AUTO; a 1x volta com 3200 |
| `IsoDialTest` | 25 ok |

Observação (não mudada): com RAW, a 1x grava no arquivo cerca de 11% a mais de ISO que o escolhido (800 → 887,
3200 → 3548). O pedido da foto leva o valor exato; sem RAW, 800 grava 800.

---

## 2026-12-24 — fix63: tocar na tela e trocar de lente com RAW ligado não derruba mais a câmera

APK: `04_apks_e_chave\camera_ultra_v013_fix63_troca.apk` (instalado; o do aparelho é idêntico, sha256
`74ef8c29d9b611fb…`). Inclui a fix62.
Arquivos: `Fx.java` (antes: `jv\Fx.java.antes_fix63.java`), novo `BuildersVelhos.java`, teste
`testes\BuildersVelhosTest.java`. Smali: `core2/maker/MakerBase.smali` (cópia em `smali_patches\maker_MakerBase.smali`,
antes: `maker_MakerBase.smali.antes_builders.smali`), um gancho no começo de `createRequestBuilder`.

- **Defeito** (também na fix61, 5 de 5): com RAW ligado, tocar na prévia para focar e depois trocar de lente dava
  `buildCaptureRequest fail - builder(usage 0) is null`, o motor entrava em `SHUTDOWN` e nada mais disparava até reabrir
  o app. Sem o toque não acontecia (com ou sem foto antes).
- **Causa:** a troca de lente apagava na hora os pedidos guardados pelos makers ("builders"), antes de a fila do motor
  aplicar o ajuste pendente do toque.
- **Correção:** a troca só marca; cada maker apaga os seus quando é religado e cria o primeiro builder novo.

| Testado no aparelho, sempre tocando na tela antes | Resultado |
|---|---|
| Foto: 1x→0,6x→5x→3x→1x→frontal→1x, RAW desliga e liga | foto em todas (com DNG quando RAW), 0 falhas |
| Vídeo: estabilização digital liga, desliga e liga | 0 falhas, gravou nas três |
| Gravação simultânea: janela 5x, frontal, 3x; principal 0,6x, 1x | 0 falhas, 2 vídeos em cada |
| Timelapse: 5x nativa e volta à 1x | 0 falhas, gravou nas duas |
| `BuildersVelhosTest` | 7 ok |

---

## 2026-12-24 — fix62: velocidade/ISO manual no Foto sem RAW saem certos até 1 s

APK: `04_apks_e_chave\camera_ultra_v013_fix62_tempo.apk` (sha256 `78e3b0f0cea4b06a…`; a fix63 já o inclui).
Arquivos: `Fx.java` (antes: `jv\Fx.java.antes_fix62.java`), novo `PreviaTeto.java`, teste `testes\PreviaTetoTest.java`.
Smali: `x8/y.smali` (cópia em `smali_patches\x8_y.smali`, antes: `x8_y.antes_esperazsl.smali`), um gancho em
`beforeExecute`.

- **Causa** (medida com `dumpsys media.camera` e log do driver): sem RAW, o app da Samsung faz a foto com quadros já
  guardados da prévia (ZSL, sensor em HDR). O tempo escrito no pedido da foto é ignorado; vale o da prévia. **O EXIF
  podia mostrar o valor pedido enquanto a imagem tinha a exposição da prévia** — os testes antigos sem RAW feitos só por
  EXIF não valem.
- **Correção:**
  - A prévia passa a expor o tempo pedido: até 1 s sem RAW (e na frontal, mesmo com RAW). Na traseira com RAW continua
    em 66 ms.
  - Ao apertar o disparo logo depois de mudar tempo ou ISO, o app espera a prévia ter 8 quadros novos (a espera roda na
    fila do motor, não trava a tela).
  - Os pedidos que o motor espera ganham mais tempo quando cada quadro é longo (antes aparecia
    `Blocking request timeout`).
  - Na frontal com RAW o DNG saía com 66 ms quando o pedido era 500 ms; agora sai com o tempo pedido.

| Medido (ISO 100) | Resultado |
|---|---|
| Sem RAW, 0,5 s: 0,6x, 1x, 3x, 5x, frontal | prévia em 0,5 s, EXIF 0,4998 s, claridade igual entre fotos, 3–4 s por foto |
| Sem RAW, 1 s: 1x | prévia 1 s, EXIF 0,9996 s, 5,6–10,5 s por foto |
| Sem RAW, 1 s apertando logo após mudar: 0,6x, 1x, 3x, 5x, frontal | certo, com espera de 5,8–7,7 s (8–13 s no total) |
| Seletor de velocidade do próprio app (1x, sem RAW): 0,5 s e 1 s | EXIF 0,5 s e 0,9996 s |
| Com RAW, 0,5 s: 0,6x, 1x, 3x, 5x | prévia 66 ms, EXIF 0,5 s, ~2 s, JPG + DNG |
| Com RAW, 1 s: frontal | DNG com 0,9996 s |
| Foto automática com RAW ligado e desligado | 1/30, sem espera, como antes |
| `PreviaTetoTest` | 20 ok |

- **Ainda não resolvido: acima de 1 s sem RAW.** Pedindo 2 s, a foto sai com 1 s e ISO 200 (mesma claridade, mas não é
  2 s).
- **Visto uma vez, sem repetir:** na 0,6x, 1 foto em ~13 apertando logo após mudar saiu no automático (o log dessa foto
  não foi salvo).
- `smali_patches\q8_m0.antes_esperazsl.smali` é o original de uma tentativa descartada (espera na linha da tela);
  `q8/m0.smali` está sem mudança.
- Fotos e vídeos de teste ficaram no aparelho (`DCIM/Camera`, 24/12, inclusive da frontal); nada foi apagado.

---

## 2026-12-24 — fix61: teto do ISO por câmera; velocidade lenta sem RAW investigada e **não resolvida**

APK: `04_apks_e_chave\camera_ultra_v013_fix61_teto.apk` (instalado; o do aparelho é idêntico, sha256 `668642020d6290ac…`).
Arquivos: `Fx.java` e `IsoDial.java` (antes: `jv\Fx.java.antes_fix61.java` e `jv\IsoDial.java.antes_fix61.java`); teste
`testes\IsoDialTest.java`. Nenhum smali escrito à mão mudou.

- **Teto do seletor de ISO** (`IsoDial.teto`): 6400 nas traseiras no Foto sem RAW; 3200 na frontal, com RAW e nos outros
  modos. Antes: 12800.

| Medido em meia-luz, mesma exposição (24/12) | 0,6x | 1x | 3x | 5x | Frontal |
|---|---|---|---|---|---|
| Foto sem RAW aceita até (EXIF) | 6400 | 6400 | 6400 | 6400 | 3200 |
| Sensor amplifica até (brilho do DNG) | ~1250 | ~1300 | ~320 | ~800 | não medido |

  O DNG sai com `BaselineExposure` = 0 (como no ProShot): acima do ganho do sensor ele abre escuro.

- **Velocidade lenta manual sem RAW: continua quebrada.** Pedindo 250 ms e ISO 100, as quatro traseiras gravam 1/15 s e
  ISO 400 (quadro da prévia). Na 1x, 1,1 s também sai 1/15; a 0,6x faz 1,1 s. Com RAW ligado o tempo sai certo.
  - O pedido de foto chega certo (AE desligado, ZSL desligado, 250 ms, ISO 100), mas o HAL escolhe `ZSLSINGLE`.
  - Tentado na 1x, sem efeito: marca de "disparo dinâmico" zerada + foto de um quadro; o mesmo sem o sensor físico no
    pedido; com modo de disparo 0; com os dois. Nas três últimas variações não conferi no log se a mudança chegou ao
    pedido. Um primeiro teste, só com a marca zerada, ficou sem resultado (foto não apareceu em 30 s).
  - Todas as mudanças desse teste foram **retiradas** desta versão.
  - Próximo passo sugerido: comparar o pedido de foto com o do modo Pro (mesmos ajustes), em vez de só com o do RAW.

| Verificado | Resultado |
|---|---|
| `IsoDialTest` | 21 ok |
| Foto de conferência depois de instalar (RAW ligado) | saiu JPG + DNG |
| Versão no aparelho | idêntica ao APK salvo |

- **Não verificado / a conferir:** o topo no próprio seletor, lente por lente. **Com RAW ligado o log ainda mostrou teto
  6400**, não 3200 (talvez seja calculado antes de o app ler que o RAW está ligado; não confirmei). Lanterna do Noturno na
  frontal e "BKT DNG" deitado seguem sem conferir.
- Fotos de teste ficaram no aparelho (`DCIM/Camera`, 24/12, inclusive da frontal); nada foi apagado.

---

## 2026-12-24 — fix60: fim do "flash" ao girar na Gravação Simultânea; "BKT DNG" e lanterna do Noturno

APK: `04_apks_e_chave\camera_ultra_v013_fix60_giro.apk` (instalado; o do aparelho é idêntico, sha256 `9611af8e3fcbd961…`).
Arquivo: `Fx.java` (antes: `jv\Fx.java.antes_fix60.java`).

- **Flash ao girar** (relato do Ique): a cada giro o app desenhava um quadro com a prévia em tela cheia e esticada, e só
  depois o ajuste a encolhia (no log: quadro 1649 em 1440×2560, quadro 1650 em 1440×1280). Agora o ajuste é feito antes
  de desenhar (`OnPreDrawListener`, segura no máximo 2 quadros).
- **"BKT DNG" em cima do botão RAW** com o celular deitado: o chip passa para o lado da coluna de atalhos.
- **Lanterna do Noturno piscando na frontal:** o botão era criado na frontal e removido em seguida, sem parar. Agora só
  é criado na traseira.

| Verificado | Resultado |
|---|---|
| Girar na Gravação Simultânea | **confirmado pelo Ique: o glitch parou** |
| Versão no aparelho | idêntica ao APK salvo |

- **Não verificado ainda:** posição do "BKT DNG" deitado.
- **Conferido depois (24/12):** o botão "Lanterna" do Noturno aparece na traseira em 0,6x, 1x, 1,5x, 2x, 3x e 5x e
  nunca na frontal (0 de 10 leituras), antes e depois de trocar de câmera.

---

## 2026-12-24 — fix59: Gravação Simultânea (prévia em LOG, giro sem animação, sem o botão "Selec. lentes")

APK: `04_apks_e_chave\camera_ultra_v013_fix59_simul.apk` (instalado; o do aparelho é idêntico, sha256 `df0dd21c6ff97eca…`).
Arquivos: `Fx.java` e `Giro.java` (antes: `jv\Fx.java.antes_fix59.java` e `jv\Giro.java.antes_fix59.java`),
`smali_patches\Lut.smali` (antes: `Lut.antes_simul.smali`) e `smali_patches\fd_p.smali` (antes: `fd_p.antes_simul.smali`).

- **Prévia em LOG quebrada:** a LUT própria era ligada numa das entradas do compositor das duas lentes, que saía
  esticada e girada. Na Simultânea (modo 42) a LUT não liga mais; as duas lentes aparecem em LOG cru, sem LUT.
- **Giro:** o desfoque de transição está desligado (`debug.clone.simulblur=1` religa). Como a tela do app gira sozinha,
  o layout da prévia agora segue a tela e é refeito na hora, em vez de o sensor trocar primeiro e a tela depois
  (`debug.clone.simultela=0` volta ao anterior).
- **Botão "Selec. lentes"** (quatro quadradinhos acima do disparo): escondido, a pedido; só trocava os vídeos de lado.
  As lentes continuam no botão de girar a câmera.

| Verificado | Resultado |
|---|---|
| Teste de orientação no PC (`testes\GiroTest.java`) | 17/17; os 3 casos novos falharam antes da mudança |
| Simultânea com LOG ligado (retrato, por captura) | as duas lentes em LOG, em pé, lado a lado |
| Modo Vídeo com LOG | a LUT continua ligando (`LUT propria ligada 1920x1080`, primeiro quadro ok) |
| Botão na tela da Simultânea | não aparece; o botão de girar abre as lentes e a escolha funciona |

- **Não testado:** girar o aparelho com a versão nova (só com ele na mão); gravar em LOG na Simultânea depois da
  mudança; prévia em LOG com o aparelho deitado (só o log foi visto); outros pares de lentes em LOG.

---

## 2026-12-24 — fix58: desfoque da Gravação Simultânea ao inclinar o aparelho; manual do Foto

APK: `04_apks_e_chave\camera_ultra_v013_fix58_giro.apk` (instalado; o do aparelho é idêntico, sha256 `91049746526bc610…`).
Java novo: `Giro.java` (decide quando trocar retrato/paisagem; teste `02_codigo_fonte\testes\GiroTest.java`, 12/12 no PC).
`Fx.java` (cópias em `jv\cam\src\br\clone\` e `jv\`; estado anterior em `jv\Fx.java.antes_fix58.java`).
Desligar o sensor na Simultânea: `debug.clone.simulaccel=0` (volta a seguir só a rotação da tela).

- **Causa do desfoque:** a Simultânea comparava x com y do acelerômetro cru a cada leitura, sem filtro e sem folga.
  Perto da diagonal ou com o aparelho quase deitado, qualquer tremor trocava retrato ↔ paisagem, e cada troca acendia o
  desfoque (até 1,6 s). No teste com a regra antiga: 20 trocas num tremor em volta dos 45°, 10 filmando para baixo e 2
  numa sacudida de 100 ms.
- **Correção:** usa o sensor de gravidade (sem os trancos da mão); quase deitado (a menos de ~30° da mesa) mantém a
  posição; só troca depois de passar de 60° (e volta abaixo de 30°) e ficar assim por 0,3 s.
- **Manual do Foto:** os valores postos no pedido da foto são desfeitos antes do pedido seguinte. Chave de teste nova
  `debug.clone.msforce` (tempo em ms); `debug.clone.reqlog=2` registra todas as chaves do pedido.

| Verificado no aparelho | Resultado |
|---|---|
| Entrar na Gravação Simultânea | abriu com as 2 lentes, sensor de gravidade registrado, um só ajuste de layout, sem erro |
| Foto manual sem RAW na 1x | 100/250 ms, 10/33 ms, 400/2 ms e 100/2 s saíram como pedidos; 12800 sai como 6400 |
| Automático depois do manual | voltou ao automático (ISO 160 e 1/120 s; referência ISO 200 e 1/180 s) |

- **Não testado:** girar o aparelho na Simultânea (só dá com ele na mão).

---

## 2026-12-24 — fix57: fechamento no seletor de ISO

APK: `04_apks_e_chave\camera_ultra_v013_fix57_iso.apk` (sha256 `e1622305a952ad0b…`).
Java novo: `IsoDial.java` (teste `testes\IsoDialTest.java`, 15/15 no PC; a tabela é conferida por `testes\iso_tabela.ps1`).
Smali: `ge/r` (chama `IsoDial.faixa`; original `ge_r.antes_isodial.smali`), `te/u0` e `arrays.xml` (10 a 12800).

- **Causa (erro da fix56):** o seletor criava uma posição para cada item da tabela inteira e somava o mínimo da lente;
  no topo pedia uma posição que não existe (fechava) e, nas lentes com mínimo acima de 12, mostrava um ISO e aplicava
  outro.
- **Correção:** o seletor recebe só a faixa da lente, até 12800.
- **Verificado no aparelho:** nas 4 lentes traseiras e na frontal não fecha em nenhum dos dois extremos.
- **12800 não é ganho real** (medido depois): no JPG o brilho sobe até 6400 e no DNG para antes. O teto do seletor por
  lente ainda vai ser ajustado (lista de prioridades, §0).

---

## 2026-12-24 — fix56: ISO manual acima de 3200 no Foto *(com defeito; substituída pela fix57)*

APK: `04_apks_e_chave\camera_ultra_v013_fix56_iso.apk` (sha256 `12a366fe2fac66f1…`).
Java: `Fx.java` (`isoPassos`, `isoTeto`; estado anterior em `smali_patches\Fx.antes_iso.java`). Smali: `je/a`, `je/e`,
`ge/h`, `te/u0` e `arrays.xml` (originais `*.antes_iso.*`).

- Tabela do seletor estendida para 12 a 6400; no Foto, o teto declarado de 3200 passa a 6400.
- **Defeito:** fechava no topo do seletor e mostrava um ISO diferente do aplicado (corrigido na fix57).

---

## 2026-12-24 — fix55: reset fora da barra, roda acompanha o toque duplo, RAW na frontal, exposição da panorâmica frontal

APK: `04_apks_e_chave\camera_ultra_v013_fix55_ajustes.apk` (instalado; o do aparelho é idêntico, sha256 `fb3e51247f2cbd5e…`).
Java: `Fx.java` (cópias em `02_codigo_fonte\jv\cam\src\br\clone\` e `02_codigo_fonte\jv\`; estado anterior em
`jv\Fx.java.antes_reset.java`). Smali: `de\d` e `de\k` (barra), script `smali_patches\aplicar_reset.ps1`, originais
`de_d.antes_reset.smali` e `de_k.antes_reset.smali`, versões finais `de_d.smali` e `de_k.smali`.
Desligar: `debug.clone.semreset=0`, `debug.clone.rawfrente=0`, `debug.clone.panointent=0`.

- **Botão de reset saiu da barra** (o toque duplo e o AUTO de cada item já fazem o mesmo). A barra fica centralizada.
- **A roda do item** volta a AUTO junto com o valor no toque duplo (antes continuava em MANUAL). O código usava um id de
  EV que não existe (`exposure_value_slider`; o certo é `exposure_slider`), também na trava de zoom.
- **RAW na frontal:** o botão voltou, no mesmo lugar da traseira, sem deixar espaço vazio.
- **Panorâmica frontal, exposição:** a prévia saía como `STILL_CAPTURE` e com isso a frontal parava de medir a luz
  (exposição congelada em 33,2 ms / ISO 32 e EV sem efeito). Só na panorâmica frontal a prévia agora sai como
  `PREVIEW`. Testado um ajuste por vez (medição, modo de disparo, dica, faixa de fps, intenção, modo de AE): só a
  intenção muda o resultado. A traseira não mudou. A Câmera Samsung não tem panorâmica frontal (vai para a traseira).

| Verificado no aparelho | Resultado |
|---|---|
| Barra sem reset | 5 itens centralizados; ISO 400 manual + toque duplo volta a AUTO |
| Roda depois do toque duplo (ISO, velocidade, EV, foco, WB) | mostra AUTO / 0.0 / AF centro |
| RAW na frontal | botão liga e desliga; foto de teste saiu JPG + DNG |
| Botão RAW some depois de vídeo ou burst | não reproduzido (burst, vídeo rápido e modo Vídeo) |
| Foto frontal, EV +3,4 e 0 | brilho da prévia 248,8 e 203,1 (já funcionava) |
| Panorâmica frontal, EV +2,0 e −1,5 | 33,2 ms ISO 64 e 6,9 ms ISO 25 (antes sempre 33,2 ms ISO 32) |
| Panorâmica frontal, EV reposto em 0 | 16,6 ms ISO 32 |
| Panorâmica frontal, disparo com o aparelho parado | começa e cancela igual a antes da correção, sem erro |

- Não testado: varredura panorâmica com o aparelho em movimento (nenhum arquivo sai sem mover) e celular deitado.

---

## 2026-12-24 — fix54: bracketing em DNG em todas as lentes (tela própria)

APK: `04_apks_e_chave\camera_ultra_v013_fix54_bracketing.apk` (instalado).
Java novo: `Bkt.java` (a tela) e `BktCalc.java` (as contas; teste `02_codigo_fonte\testes\BktCalcTest.java`, 36/36 no PC).
`Fx.java`: botão "BKT DNG". Manifesto: atividade `br.clone.Bkt` (não exportada), cópia em
`02_codigo_fonte\smali_patches\AndroidManifest.xml`. Backups `jv\Fx.java.antes_bracketing.java` e
`smali_patches\AndroidManifest.antes_bracketing.xml`. Desligar: `debug.clone.bkt=0`.

- Abre pelo botão **BKT DNG** (canto superior esquerdo do Foto, com o RAW ligado), já na lente em uso.
- Lentes 0,6x, 1x, 3x, 5x (câmera 0 presa ao sensor físico 2/5/6/7, como o ProShot faz) e frontal (câmera 1).
- 3, 5 ou 7 quadros; passo 0,5 a 3 EV; obturador Auto ou de 1/12000 a 50s; ISO Auto, Mín ou 50 a 3200; timer 0/2/5s;
  teclas de volume disparam. As escolhas ficam salvas.
- Automático mede pela prévia. Mantém o ISO e varia o tempo; só mexe no ISO quando o tempo sai da faixa. Mesmo foco e
  balanço de branco em todos os quadros. Prévia nunca passa de 1 s por quadro.

| Verificado no aparelho | Resultado |
|---|---|
| 0,6x / 1x / 3x / 5x / frontal, 3 quadros, passo 2 | 3 DNG cada; focal 2,2 / 6,3 / 7,9 / 18,6 / 3,3 mm; RAW sobe ~4x por degrau (frontal 3,0 a 3,6x, com área estourada) |
| 1x, 5 quadros passo 1 | ~2,0x por degrau |
| 1x, 7 quadros passo 0,5 | ~1,41x por degrau |
| 1x manual 1s ISO 100 | 0,5 / 1 / 2 s |
| 1x longas | 4 / 8 / 16 s e 15 / 30 / 50 s (o quadro de 50 s completou) |
| Timer 2s com tecla de volume | disparo 2,2 s depois da tecla |
| Sair no meio da sequência | sem erro; o quadro pronto fica salvo; ao voltar, "Sequência interrompida" |
| Fechar no X | a câmera volta; foto comum saiu JPG + DNG 3x (4000x3000, 7,9 mm) |

- O sensor registra ISO 6 a 15% acima do pedido (pede 100, grava 111). O DNG guarda o valor real e os degraus entre
  quadros não mudam (é o mesmo ISO em todos).
- Não testado: celular deitado (orientação coberta só pelo teste no PC) e os DNG abertos num revelador externo.

---

## 2026-12-24 — fix53: gestos no botão de disparo (lados), com opções nos Ajustes

APK: `04_apks_e_chave\camera_ultra_v013_fix53_gestos.apk` (compilado e instalado às 04:52).
Java novo: `02_codigo_fonte\jv\cam\src\br\clone\Gesto.java`. Smali: `p9_g`, `p9_e`, `p9_c`, `CenterButtonView`
(método novo `cloneTravar`), `sc_n2`; recursos `shooting_method.xml`, `arrays.xml`, `strings.xml` (+pt-BR) e
`public.xml`. Backups `*.antes_gestos.*` em `02_codigo_fonte\smali_patches\`, onde também fica
`aplicar_gestos.ps1` (o que foi alterado, trecho a trecho).

- Deslizar o botão para a **esquerda**: rajada (para ao soltar). Para a **direita**: vídeo rápido já travado
  (mãos livres; para no botão de parar). Os lados são os do aparelho, então valem também deitado.
- Deslizar para baixo não faz mais rajada. **Segurar** o botão não faz nada (nem foto ao soltar).
- Ajustes → Métodos de disparo → **Botão de disparo**: "Deslizar para os lados" (inverte os lados) e
  "Segurar o botão" (Nada / Gravar vídeo enquanto segura / Rajada enquanto segura). Ficam salvos
  (`clone_gesto_deslizar`, `clone_gesto_segurar`).
- Ajuste achado no teste: o toque já prepara uma foto, e o vídeo era recusado ("Capturing"). Agora o app cancela
  essa foto, espera a câmera liberar (cerca de 0,3 s) e grava.

| Verificado no aparelho | Resultado |
|---|---|
| Esquerda | rajada de 27 fotos, parou ao soltar |
| Direita | vídeo travado, parado pelo botão, MP4 salvo |
| Segurar (padrão) | nenhuma foto nem vídeo |
| Toque | JPG + DNG |
| Deslize pela metade e para baixo | só uma foto comum |
| Lados invertidos | direita fez rajada (17), esquerda gravou vídeo |
| Segurar = vídeo | gravou e parou ao soltar |
| Segurar = rajada | 22 fotos, sem foto extra |
| Fechar e reabrir o app | escolhas continuam salvas; depois voltei aos padrões |
| Frontal | rajada de 22 fotos em 3 s (começa em ~0,9 s); vídeo por deslize travou |

- Não testado: celular deitado (a conta de rotação passou no teste no PC, 19/19, e segue a mesma regra que a
  Samsung usava no "para baixo").

---

## 2026-12-24 — fix52: Noturno (foto preta, Máximo salvo, lanterna, nitidez)

APK: `04_apks_e_chave\camera_ultra_v013_fix52_noite.apk` (compilado às 04:30).
Java: `Fx.java`. Smali: `qd_f`, `qd_p`, `ExtraCaptureInfo$Builder`, `Caps`, `SecImageCodecNodeBase`.
Backups: `Fx.java.antes_noitemax.java`, `Fx.java.antes_noitemeta.java`, `qd_f.smali.antes_noitemax.smali`,
`qd_p.smali.antes_noitemax.smali`, `ExtraCaptureInfo$Builder.smali.antes_noitemeta.smali`,
`Caps.smali.antes_noiteremap.smali`, `SecImageCodecNodeBase.smali.antes_noitenitidez.smali`.

- Foto preta: o sensor às vezes entrega o 1º quadro com balanço de branco, nível de preto e mapa de sombra em
  zero; ele é a referência da fusão, então a foto inteira saía preta. Os valores zerados agora são trocados pelos
  últimos válidos da prévia (`debug.clone.noitesanear=0` desliga).
- A escolha Máximo/Automático do Noturno fica salva; não volta ao normal depois do disparo.
- Botão **Lanterna** próprio no Noturno (desligado por padrão, só na traseira): acesa na prévia e no disparo. Na
  cena escura de teste: 12 s ISO 64 com lanterna, 36 s ISO 1000 sem. Corrigida a lanterna que continuava acesa
  depois de desligada (inclusive no Foto).
- Nitidez 1,2 **só nas fotos do Noturno**, no brilho (Y) já fundido (34 a 103 ms). O Foto não muda.
  `debug.clone.noitenitidez=0` desliga.
- Noturno longo (só teste, desligado: `debug.clone.noiteexp`): um quadro de 30 s ou mais **não completa** na sessão
  Noturno: o serviço de câmera estoura o tempo em ~21 s, a foto se perde e o app volta para a tela inicial. Sem
  forçar o modo, o sensor corta o tempo (1,11 s na 0,6x; 0,25 s na 3x e 5x; 2,5 s na 1x, 1,5x e 2x). Em vários
  quadros ele manteve o plano dele (1×2,5 s + 4×5,5 s).

Noturno Máximo por lente, sem forçar, cena escura: 0,6x 7 s; 1,5x 33 s (5 quadros de 5,49 s); 2x 34 s
(11 quadros); 3x 8 s; 5x 7 s; 1x 25 s (forçando 7 quadros). A frontal não foi retestada no Máximo.

---

## 2026-12-24 — fix51: rajada com RAW ligado e sem limite de 100 fotos

APK: `04_apks_e_chave\camera_ultra_v013_fix51_burst.apk` (compilado às 02:44).
Smali: `q8_d`, `x8_b`, `CamDeviceRepeatingStatePreview`, `Dng`, `Dng$1`, `Raw`; Java: `Fx.java`.
Backups `*.antes_burst.*`.

- Rajada com RAW ligado: o DNG da foto cancelada é apagado e a rajada sai só em JPG; o pedido de sensor físico
  (que derrubava a câmera com erro 4) e o `capturehint` são removidos durante a rajada.
- Limite de 100 fotos removido (passou para 100 000). Medido em 24/12: rajada de 154 fotos sem travar.

---

## 2026-12-24 — fix50: flash (lanterna, disparo com ISO/velocidade manual) e brilho da frontal só no disparo

APK: `04_apks_e_chave\camera_ultra_v013_fix50_flash.apk` (compilado às 02:07 e instalado; inclui fix46 a fix49).
Backups em `02_codigo_fonte\smali_patches\`: `bc_l.smali.antes_flash.smali`, `d8_r.smali.antes_flash.smali`,
`overlay_ShootingModeOverlayLayerView.smali.antes_flash.smali`, `ad_d.smali.antes_flash.smali`,
`NightScreenFlashView.smali.antes_flash.smali`, `Fx.java.antes_flash.java`.
Chaves de teste: `debug.clone.flashhdr=0` (sem pico em HDR), `debug.clone.flashbright=0` (não força brilho).

- Menu do flash traseiro: **Desligado / Lanterna / Ligado** (sai o Automático). Frontal: Desligado / Ligado.
- Lanterna: acesa na prévia e na foto do modo Foto; o vídeo continua com o ajuste próprio dele.
- Flash com ISO ou velocidade manual passa a disparar: o pedido usa o modo de exposição 103 da Samsung (manual com
  flash sempre), o mesmo que o Pro oficial registrou no log. A tentativa com "exposição desligada" +
  `FLASH_MODE SINGLE` derrubou o serviço de câmera do aparelho (SIGSEGV em `CamX::JPEGEXIFParams::GetEXIFData`) e
  foi descartada.
- Brilho: a frontal ficava em brilho máximo o tempo todo, porque o módulo de flash de tela noturno e o aviso de voz
  chamavam o brilho máximo. Agora só durante o flash de tela (foto e noturno); nesse instante a tela entra em HDR.

| Verificado no aparelho | Resultado |
|---|---|
| Flash ligado, automático | disparou (ISO 4000, 1/12) |
| Flash + velocidade manual 1/30 | disparou (1/30, ISO 3200) |
| Flash + ISO manual 64 | disparou (1/30) |
| Flash + ISO 64 e 1/500 | disparou (1/500) |
| RAW + flash automático e com 1/30 | JPG + DNG bruto, disparou |
| RAW + lanterna | JPG + DNG bruto |
| Lanterna | prévia acesa; Desligado apaga; no Vídeo fica apagada |
| Frontal só na prévia | brilho do aparelho (sem forçar) |
| Selfie com flash de tela | brilho máximo e tela em HDR durante o disparo; volta ao normal |
| Noturno frontal | brilho máximo só durante o flash; foto salva (11 quadros) |

- Potência do flash: o aparelho expõe um único nível dentro da câmera (`flash.singleStrengthMaxLevel=1`, lanterna
  também 1). Não há controle de potência a ligar.
- Flash ligado faz 1 quadro, sem HDR multiframe: a câmera oficial faz igual (medido: SINGLE, 1 quadro).
- Com a lanterna, o número de quadros variou conforme a cena (1 ou 4); quem decide é o processamento da câmera.
- Correção da anotação de "balanço de branco, ISO, velocidade": velocidade manual nem sempre vira 1 quadro. Em 1/30,
  numa cena mais clara, um disparo saiu em 4 quadros e o seguinte em 1.
- Não testado: de dia; nits do pico de brilho (só o modo HDR da tela foi conferido); lanterna durante a gravação
  de vídeo.

## 2026-12-24 — verificação (sem mudança de código): balanço de branco, ISO, velocidade e EV × HDR da Samsung

fix49, RAW desligado, cena noturna. Contado pelo plano de disparo do app e pelos quadros que o HAL registrou.

| Ajuste | 0,6x | 1x | 3x | 5x | Frontal |
|---|---|---|---|---|---|
| Automático | 1 quadro (MFNR) | HDR 4 quadros | HDR 4 | HDR 4 | 1 quadro |
| Balanço de branco manual | 1 quadro (igual) | HDR 4 | HDR 4 | HDR 4 | 1 quadro (igual) |
| EV +0,4 | não testado | HDR 4 | não testado | não testado | não testado |
| ISO manual (160) | não testado | **1 quadro** | não testado | não testado | não testado |
| Velocidade manual (1/45) | não testado | **1 quadro** | não testado | não testado | não testado |

- ISO e velocidade manuais desligam o HDR multiframe (a exposição fica fixa e o app faz um quadro).
- Balanço de branco manual **não** desligou o HDR em nenhuma câmera neste teste; na 1x a prévia ficou com o mesmo
  brilho (6300 K contra automático) e a foto ficou um pouco mais escura e quente. O defeito relatado não foi
  reproduzido. Não testado de dia.
- Visto de passagem: com a roda aberta, o toque duplo volta o item para AUTO mas a roda continua mostrando o valor
  manual antigo. Fica para o bloco da barra.
## 2026-12-24 — fix49: equivalente 35 mm certo na 3x e 5x; exposição do toque mais suave com RAW

APK: `04_apks_e_chave\camera_ultra_v013_fix49_exif.apk` (compilado às 01:08 e instalado; inclui fix46 a fix48).
Backups em `02_codigo_fonte\smali_patches\`: `util_JpegUtils.smali.antes_equiv35.smali`,
`p8_g.smali.antes_ev_raw.smali`, `Fx.java.antes_equiv35.java`.

- EXIF: com RAW por lente, o JPG da 3x e da 5x gravava "equivalente 23 mm" (a câmera informa o da principal).
  Agora a distância focal real, já gravada, escolhe 69 ou 115. Medido: com RAW, UW 13, W 23, T 69, ST 115; sem RAW,
  0,6x 13, 1x 23, 3x 69, 5x 115. O DNG só leva a focal real, sem a etiqueta de 35 mm.
- Exposição ao tocar para focar, com RAW: o controle aplica a metade. No mesmo arraste (80 px para baixo, 160 px
  para cima): −0,5 / +1,0 EV (antes −1,0 / +2,0). Sem RAW e o EV da barra não mudaram. Não avaliado de dia: a cena
  de teste era noturna.
## 2026-12-24 — fix48: RAW por lente — marcador certo, zoom só no nativo e ajustes por lente

APK: `04_apks_e_chave\camera_ultra_v013_fix48_raw.apk` (compilado às 00:54 e instalado; inclui fix46 e fix47).
Backups em `02_codigo_fonte\smali_patches\`: `Fx.java.antes_seletor_raw.java`, `.antes_zoom_raw.java`,
`.antes_ajuste_lente.java` e os `.antes_*` de `ZoomLensTextButton`, `ZoomLensListView`, `ZoomView`, `vc/j` e `m9/l`.

Causas e mudanças:
- Marcador sempre em W: `ZoomLensTextButton.a()` remarcava o botão pelo zoom (1x) depois do nosso gancho, que
  ficava na classe base sem efeito. O gancho foi para o botão.
- Zoom digital com RAW: arrastar a barra e a pinça ampliavam a lente, e ligar o RAW com zoom ampliado mantinha o
  corte. Agora o arrasto na barra é cancelado, a pinça é ignorada, o valor de zoom é forçado ao nativo da lente e
  ligar o RAW volta para 1x.
- Ultrawide: ela abre a câmera física "2"; a barra de controles sumia e zerava tudo ao passar por ela.
- Ajustes por lente: ISO, velocidade, EV, foco e WB ficam guardados por lente enquanto o app está aberto. Trocar de
  modo ou de câmera volta ao automático, como antes.

Medido no aparelho:

| Teste | Resultado |
|---|---|
| 12 trocas de lente | marcador certo nas 12 (antes, 9 erradas) |
| RAW ligado: arrastar a barra e pinça | zoom segue 1,0 |
| RAW desligado: arrastar e pinça | 3,05x e 5,8x (contínuo segue funcionando) |
| Ligar o RAW com 3,05x | volta para 1,0 |
| Foto RAW na UW, W, T e ST | DNG + JPG nas quatro |
| ISO T 250, W 64, UW 640 | cada lente volta com o seu; EXIF 288 na T e 680 na UW |

Limites: com o RAW desligado valem os ajustes da lente principal. Não testado por lente: velocidade, foco manual e
WB (usam o mesmo mecanismo do ISO) e zoom pelos botões de volume. O travamento ao dar zoom não foi reproduzido
(cheguei a 3,3x); o zoom ficou bloqueado.
## 2026-12-24 — fix47: velocidade e ISO manuais valem na foto do Foto; prévia fluida nos tempos lentos

APK: `04_apks_e_chave\camera_ultra_v013_fix47_velocidade.apk` (compilado às 00:16 e instalado; inclui a fix46).
Backup: `02_codigo_fonte\smali_patches\Fx.java.antes_velocidade.java`.

Causa: até 1 s o código supunha que a foto copiava a prévia. Com RAW ligado não copiava: 0,3 e 0,5 s saíam em
1/30 (o ISO manual também não ia). Com RAW desligado a foto era um quadro da prévia (ZSL).

O que mudou (`Fx.java`):
- `stillApply`: com velocidade ou ISO manual, o pedido da foto leva os dois em qualquer tempo, sem ZSL.
- `manualApply`: a prévia fica em no máximo 1/15 s por quadro e compensa o brilho no ISO, até o teto do sensor
  (3200). `debug.clone.previamax` muda o teto de tempo, em ms.

Medido no aparelho (1x, cena noturna):

| Pedido | RAW ligado (JPG e DNG) | RAW desligado | Prévia |
|---|---|---|---|
| 1/500 | 0,002 s, ISO 3184 | não testado | 1/500, ISO 3200 |
| 0,3 s | 0,300 s, ISO 834 | 0,300 s, ISO 800 | 1/15, ISO 3200 |
| 0,5 s | 0,500 s, ISO 500 | não testado | 1/15, ISO 3200 |
| 2 s | 2,000 s, ISO 124 | 2,000 s, ISO 125 | 1/15, ISO 3184 |
| ISO 250 (roda da barra) | 1/30, ISO 277 | não testado | 1/30, ISO 248 |

Automático na mesma cena: brilho 31 (de 0 a 255); com 0,3 / 0,5 / 2 s: 34 / 34 / 33.

Limites: acima do ISO 3200 a prévia fica mais escura que a foto. Com só o ISO manual, a velocidade automática para
em 1/30, então ISO baixo no escuro escurece a foto. Não medido: o engasgo ao tocar no disparo; tempos acima de 2 s
nesta versão.
## 2026-12-24 — fix46: o Noturno dedicado volta a salvar, com um quadro só em 0,6x, 3x e 5x

APK: `04_apks_e_chave\camera_ultra_v013_fix46_noite.apk` (compilado às 00:01 e instalado). Backups em
`02_codigo_fonte\smali_patches\`: `Fx.java.antes_noite.java`, `camera_CamCapability.smali.antes_noite_obturador.smali`,
`maker_ProcessingPhotoMakerBase.smali.antes_noite_mao.smali`, `maker_MakerBase.smali.antes_noite_sensor.smali`.

Causas (câmera 0; o app oficial usa a câmera 20, que o clone não abre):
- Tripé (modo 0x51): 1x e 1,5x saíam pretas. 2x, recorte no sensor (0x140; no máximo 0x141): o driver falhava
  (`External metadata sink not found`) e nada era salvo.
- 0,6x, 3x e 5x: o empilhamento noturno falha no driver. O quadro único que se tentava antes era recusado pelo app
  (`wrong shot mode`) e a tela ficava esperando.

O que mudou:
- `Fx.noturnoNaMao` (chamado em `ProcessingPhotoMakerBase.takePostProcessingPicture` e em `nightSingle`): tripé e
  recortes passam a pedir o modo na mão (0x50; no máximo 0x54). `debug.clone.noitemao=0` desliga.
- `Fx.noiteSimples`: fora do sensor 1x, foto de um quadro só. `debug.clone.noitesimples=0` desliga.
  `MakerBase.setRunningPhysicalId` informa o sensor (`Fx.noteSensor`).
- `CamCapability.v()`: nessa foto o obturador é avisado no início da captura; o aviso do fabricante não vinha e o
  app desistia após 30 s (erro `-10`).
- `Fx.nightPatch` não vale mais no Noturno (`debug.clone.noiteunico=1` volta).

Medido no aparelho, celular parado (brilho de 0 a 255; quadros empilhados):

| Lente | Automático | Máximo |
|---|---|---|
| 0,6x | 3 s, 30, 1 quadro | 3 s, 30, 1 quadro |
| 1x | 6 s, 45, 12 | 19 s, 39, 12 |
| 1,5x | 6 s, 42, 12 | 13 s, 34, 12 |
| 2x | 6 s, 35, 11 | 10 s, 33, 12 |
| 3x | 3 s, 40, 1 quadro | 3 s, 40, 1 quadro |
| 5x | 3 s, 33, 1 quadro | não testado |
| frontal | 13 s, 46, 11 | não testado (o botão não apareceu com a luz da sala) |

Com RAW desligado: Noturno salva em 1x e 3x; Foto faz HDR de 4 quadros. Com RAW ligado: Foto salva JPG + DNG.
Imagens abertas e conferidas: 0,6x, 3x e 5x (quadro único) e 1x, 1,5x e 2x (automático).

Limites: em 0,6x, 3x e 5x não há empilhamento (mais ruído no escuro). Não vistos no aparelho: modos 0x53/0x56
(cena extremamente escura) e 0x57/0x58. Ruído não comparado com o app oficial.
## 2026-12-23 — fix45: o app volta a abrir com RAW; Foto fixo em 12 MP; botão de proporção no lugar do de resolução

APK: `04_apks_e_chave\camera_ultra_v013_fix45_abre.apk` (compilado às 22:29 e instalado). Backups
`*.antes_protecao_abrir.*` em `02_codigo_fonte\smali_patches\`.

Causa: 50 MP com RAW ligado. A sessão por lente foi recusada pelo HAL (`Unable to configure streams ... (-38)`), o
serviço de câmera seguiu recusando até abrir uma sessão simples, e o app não abria. A queda das 21:55 foi outra:
`samsung.android.control.meteringMode` nulo em `p8/g.d`.

O que mudou:
- No Foto a resolução traseira é sempre 12 MP, na proporção escolhida (`Fx.resRaw`, leitura em `vc/j.d`); valor de
  24/50 MP guardado volta para 12.
- Botão de resolução fora das duas listas (`qsFilter`/`qsItems`); o botão de proporção original ocupa o lugar dele.
  O menu próprio de tamanho + proporção deixa de ser chamado.
- Guarda: se a sessão por lente abrir e nenhuma prévia chegar, a abertura seguinte usa zoom contínuo e avisa.
- `p8/g.d`: medição de luz nula vale 0.

Conferido no aparelho:
- Toque em 50 MP com RAW (antes de tirar o botão) repetiu a recusa do HAL; ao reabrir, a guarda usou zoom contínuo sem erro.
- APK final: botões Config, Flash, Temporizador, Proporção, Bar, RAW; frontal sem resolução; lentes UW W T ST.
- RAW ligado: 9:16 salvou JPG 4000x2252 + DNG 4080x3060; 3:4 salvou JPG 4000x3000 + DNG 4080x3060.

Não testado: 1:1 e Full com RAW; a proteção da medição nula (a queda não foi reproduzida).
## 2026-12-23 — fix44: noturno automático (a lua) desligado no Foto; conferência das cinco câmeras

APK: `04_apks_e_chave\camera_ultra_v013_fix44_sem_lua.apk` (instalado às 21:13). Sai do fonte do fix40 sem a troca do
RAW no Pro. Backups em `02_codigo_fonte\smali_patches\`: `yc_q.smali.antes_semlua.smali`, `Fx.java.antes_semlua.java` e
`*.antes_sync_fix44.*` (cópias oficiais anteriores; nesta data os fontes oficiais foram igualados ao que é compilado).

O que mudou:
- `yc/q.smali`: `s()` (lua disponível) e `t()` (noturno suportado) devolvem falso no Foto; `d(Z)` ignora a cena escura.
  `Fx.semLua()` / `Fx.noite()`; `debug.clone.lua=1` volta ao comportamento anterior. Noite só no modo Noturno.

Medido no aparelho (quarto escuro à noite; nenhum fechamento):
- Lua: com `debug.clone.lua=1` o botão apareceu sobre o "WB AUTO"; com 0, não. Modo Noturno salvou `SUPER_NIGHT_TRIPOD`.
- RAW desligado: JPG em 0,6x (2,2 mm), 1x (6,3), 3x (7,9), 5x (18,6) e frontal (3,3). `dsMode`: 3x
  `HYBRID_NNHDR_MERGE_QZ`, demais `SINGLE`. A roda de zoom chega a 100x.
- RAW ligado: DNG em mosaico + JPG em UW, W, T, ST e frontal, focal certa no DNG (4080x3060; T e frontal 4000x3000).
- Ruído do JPG (p10), RAW ligado x desligado: 1x 4,01 x 0,45; UW 1,67 x 0,75; T 5,42 x 1,31; ST 1,74 x 0,52;
  frontal 0,63 x 0,63.
- Exposição longa: 10 s com RAW = JPG 10,000 s ISO 12 + DNG. Sem RAW, 4 s pedidos = JPG de 1 s.

Em aberto:
- Com RAW, o JPG das traseiras sai de um quadro só (sem HDR/multiframe).
- Sem RAW, tempo acima de 1 s não vale: o pedido leva os 4 s, mas a câmera entrega um quadro ZSL da prévia.
- Com RAW, o JPG da T e da ST grava equivalente 23 mm (o certo é 69 e 115).

Não medido: cor/exposição dos DNG, cena de alto contraste, exposição longa na frontal, tempo escolhido pela barra
(usei `debug.clone.expsec`), fotos a 100x.

---

## 2026-12-23 — fix41 a fix43 (experimentos, não ficaram): JPG com HDR junto do RAW

APKs `camera_ultra_v013_fix41_hdr_raw`, `fix42_hdr_so_raw`, `fix43_hdr_logico`. **Não instalar fix41 nem fix42.**

- fix41 (modo normal da HAL com os fluxos presos ao sensor físico): recusado (`Function not implemented (-38)`), o app
  fecha ao abrir ("Erro na câmera.(-5)") e o serviço passa a recusar também a sessão por lente do fix40. Aparecia a
  câmera da Samsung, que estava por baixo. Recuperou sem reiniciar ao abrir uma sessão que funciona
  (`debug.clone.rawphys=0`).
- fix42 (só o fluxo RAW preso ao sensor): recusado (`Broken pipe (-32)`), o processo da câmera reiniciou.
- fix43 (modo normal, RAW pela câmera lógica): JPG volta a ser multiframe (ruído p10 0,49–0,64 x 3,31 no fix40, mesma
  cena) e a W salva JPG + DNG, mas T e ST não trocam de lente e a UW não salva DNG.

---

## 2026-12-23 — fix40: Pro com RAW respeita ISO e velocidade manuais

APK: `04_apks_e_chave\camera_ultra_v013_fix40_pro_manual.apk`. Backups `*.antes_pro_manual.*`.
- No Pro com RAW o app usa o modo normal da HAL, que ignora o manual da Samsung; ISO e tempo passam a ir pelas chaves
  do Android, como no ProShot (`proCru`/`proManual`), com a prévia em no máximo 1 s por quadro.
- Medido: Pro + RAW em 1/8 s ISO 525, com DNG.
- O APK guardado também leva uma tentativa de RAW em mosaico no Pro (`proRawTake`), revertida no fonte depois: nele uma
  foto Pro + RAW pode salvar só o DNG. O fix44 não a tem.

---

## 2026-12-23 — fix39: fechar o controle manual mantém o valor

APK: `04_apks_e_chave\camera_ultra_v013_fix39_fechar.apk`. Backup `Fx.java.antes_fechar_controle.java`.
- O X que fecha o controle não volta mais ao automático; o valor fica, como no Pro. Automático: botão AUTO/AF ou toque duplo.
- Medido: depois do X, SPEED continua em 50.

---

## 2026-12-23 — fix38: tempos de exposição acima de 30 s (40 s e 50 s) no Foto

APK: `04_apks_e_chave\camera_ultra_v013_fix38_longa.apk` (instalado). Backups `*.antes_exposicao_longa.*` em
`02_codigo_fonte\smali_patches\` e `jv\Fx.java.antes_exposicao_longa.java`.

O que mudou:
- O tempo manual acima de 1 s passa a valer também na foto, não só na prévia: `Fx.stillApply`, antes de `Color.build`
  em `CamDeviceRepeatingStatePreview`.
- O app desistia da foto aos 30–35 s (erro -10): `Fx.blockMs` em `x8/y.smali` soma o dobro da exposição à espera.
- Prévia no Foto limitada a 1 s por quadro.
- Obturador com 40 s e 50 s: `l9/q2`, `te/i1`, `res/values` (strings e public) e o teto fixo de 30 s da barra em `ge/h.u()`.

Medido no aparelho:
- 10 s, 30 s e 50 s no Foto com RAW, tempo forçado por `debug.clone.expsec` (hoje 0): DNG com esses tempos, ISO 12, sem
  erro. O JPG salvou; o tempo dele não foi lido.
- A barra do obturador no Foto chega a 50 s (mostra 50; o motor recebe 50000000000 ns).
- Com 50 s escolhido na barra, o pedido da prévia é de 1,000 s (`dumpsys media.camera`).

Não medido: foto de 40/50 s disparada com o valor escolhido na barra; modo Pro com 40/50 s (prévia e foto); frontal;
só JPG; fotos manuais de até 1 s depois da mudança.

---
## 2026-12-23 — fix34 a fix37: RAW verdadeiro por sensor nas quatro traseiras e na frontal

APK instalado: `04_apks_e_chave\camera_ultra_v013_fix37_raw_troca.apk`.

O que mudou:
- Como o ProShot: com RAW ligado, cada saída da câmera 0 é presa ao sensor físico (W 5, T 6, ST 7; a UW já abre a
  câmera 2). `Fx.rawPhysStreams`, chamado em `dualPhysSession`; chave `debug.clone.rawfisica` (1 = ligado). T e ST
  deixam de usar a 1x ampliada e o `SECOND_RAW`.
- DNG com os dados do sensor que gerou a imagem: `Fx.rawResult` em `Raw.smali` (backup `.antes_raw_fisica`).
- Frontal: `Quad.lens` só procurava as traseiras, e o DNG saía GBRG num sensor GRBG (vermelho e azul trocados) e sem
  matriz de cor. Agora usa `Fx.rawLens` (backup `Quad.smali.antes_raw_frontal`).
- `BaselineExposure` deixa de somar +1 fixo (`Fx.dngExtraEv`, `debug.clone.dngev` = 0), como o ProShot. **Os DNGs
  abrem 1 ponto mais escuros que os anteriores** (backup `Dng.smali.antes_raw_frontal`).
- Ir à frontal zerava a lente traseira, e o RAW voltava pelo caminho antigo (4000x3000 na W, +2,2 EV). Agora só a
  traseira zera a lente. `Fx.java` antes destas três últimas mudanças: `jv\Fx.java.antes_raw_frontal.java`.

Medido no aparelho:
- W 6,3 mm 4080x3060, T 7,9 mm 4000x3000, ST 18,6 mm 4080x3060, UW 2,2 mm 4080x3060: DNG em mosaico + JPG na mesma
  lente, corte 1,00x, sem FATAL (fix35).
- Matrizes de cor, calibração, preto, branco, área ativa e mosaico iguais aos DNGs do ProShot nas quatro traseiras
  (fix35) e na frontal, 3,3 mm 4000x3000, câmera 1 (fix36).
- T escolhida, ida à frontal e volta: continua no sensor 6 e o DNG sai 7,9 mm (fix37).

Não medido: zoom dentro da lente, RAW no Pro, exposição comparada com o ProShot na mesma cena, bracketing.

---
## 2026-12-23 — fix33: sensor 3x não abre direto; RAW volta ao estado do fix30

APK instalado: `04_apks_e_chave\camera_ultra_v013_fix33_raw.apk`. Verificado só: RAW no Foto salva DNG + JPG na lente de entrada, sem FATAL.

- App oficial, Pro, T com RAW ligado: lente 52 (7,9 mm), `PROCESSING_POST`, só DNG, linear já processado (3648x2736, 3 canais).
- Câmeras 52/54/56/58 existem com RAW, mas o app traduz 52/54/56 para a 0 (`l9.x.publicId`). Sem a tradução, o Android
  responde `Unknown camera ID` (reservadas ao sistema). O fix32 fechava ao abrir; o caminho ficou desligado
  (`debug.clone.rawsolo` = 0; `Fx.rawOpenId/rawKeepId`, `u8_a.smali`, `l9_x.smali`, backups `.antes_raw_solo`).
- Em aberto para RAW na 3x: (a) fluxo RAW pela lente física pública (id 6) dentro da câmera 0, não testado;
  (b) DNG linear de 10 MP como o oficial, que hoje trava no clone (-10).

---
## 2026-12-23 — fix31 (teste): causa da lente errada com RAW

APK instalado: `04_apks_e_chave\camera_ultra_v013_fix31_raw_teste.apk`. Chave `debug.clone.rawplain` (1 = comportamento de sempre;
está em 1). `Fx.java` (`rawPlain`, `rawSimple` também no Pro quando a chave é 0), `Caps.smali` (backup `.antes_raw_plain`).

- RAW no Pro, chave em 1, ligado antes de entrar no Pro: as quatro salvam DNG, mas T e ST saem pela principal (6,3 mm).
  A causa é o "modo simples" (`shootingMode 0`) que `Caps.halPro` força com RAW: o sensor ignora a lente escolhida.
- Ligar o RAW **dentro** do Pro não reconfigurou a câmera; foi a situação em que ela caiu (T -10, W -7).
- Chave em 0 sem quadro único: erro -10 na T (o processamento de vários quadros trava com RAW).
- Chave em 0 com quadro único: T 7,9 mm, ST 18,6 mm, UW 2,2 mm, sem travar, **mas só JPG, sem DNG** (W não conferida).
- Próximo: pedir o alvo RAW na captura simples do Pro (`Raw.plan` sai cedo fora do modo automático) e comparar com o app
  oficial. A observação do oficial não foi concluída (a cortina de notificações veio para a frente).

---
## 2026-12-23 — fix30 (em andamento): RAW no Foto abre uma lente por vez

APK: `04_apks_e_chave\camera_ultra_v013_fix30_raw_lentes.apk` (instalado). `Fx.java` (`rawPhysActive`, `rawZoomMode`, `wantRawBar`
religados; anterior: `jv\Fx.java.antes_raw_lentes.java`).

Pedido do Ique: com RAW ligado, o Foto deve se comportar como o Pro (lente travada, zoom só dentro dela, transição do Pro,
ajustes por lente); só JPG continua com zoom contínuo.

Observado:
- Com RAW, a barra vira UW/W/T/ST; as quatro salvam DNG + JPG. Desligar o RAW devolve 0.6/1/1.5/2/3/5.
- **T não usa a lente 3x**: a foto sai com 6,3 mm (principal ampliada) e o DNG no campo da 1x. A T do Pro (RAW desligado)
  sai com 7,9 mm. UW 2,2 mm e ST 18,6 mm certos. No a20q o mapeamento era o mesmo, então lá a 3x provavelmente também não era.
- ST ainda abre a câmera de zoom contínuo (`BACK_SEAMLESS_ZOOM`): a lente não fica travada.
- Câmeras que o Pro abre: W=`BACK`, T=`BACK_TELE`, ST=`BACK_SECOND_TELE`, UW=`BACK_WIDE`.
- **RAW no modo Pro do clone falhou** na T (erro -10) e na W (erro -7): a câmera caiu, sem arquivo. Não sei desde quando.

Falta: descobrir a falha do RAW no Pro; T na lente 3x; travar a lente; transição e ajustes por lente.
Atenção: o botão RAW ficou **ligado** (o teste parou quando a câmera da Samsung veio para a frente).

---
## 2026-12-23 — fix29: RAW no Foto volta a salvar (1x, 5x, frontal)

APK: `04_apks_e_chave\camera_ultra_v013_fix29_raw.apk` (instalado). Fontes: `Fx.java` (`rawSimple`, `rawSingle`, `rawLente`),
`q8_o.smali`, `CamDeviceImpl.smali`, `Raw.smali` (backups `.antes_raw_*`).

- Causa: com o RAW ligado o app pedia o processamento de vários quadros (`PROCESSING_POST`); a câmera não devolvia os quadros
  (`PictureCallback timeout`, erro -10, app fechava). Agora, com RAW ligado no Foto, a captura é a simples (`SINGLE`), um quadro, sem HDR.
- Verificado (RAW ligado): 1x, 5x e frontal salvam DNG (23 MB, 4000x3000) + JPG, sem fechar.
- 0.6x e 3x: só JPG. Testado o RAW na 0.6x pela câmera lógica com quadro único (`debug.clone.rawlente=1`): a câmera cai
  (erro 4). A trava continua ligada. Caminho possível: abrir a lente física, como no a20q (desligado no a20r).
- Não verificado: conteúdo/exposição dos DNG (só arquivo e registro), 1.5x e 2x com RAW, manual com RAW.
- A frontal não mostra o botão RAW: segue o que foi ligado na traseira.

---
## 2026-12-23 — fix28: travas de AF e AE separadas no Foto (só na traseira)

APK: `04_apks_e_chave\camera_ultra_v013_fix28_separar_aeaf.apk` (instalado). Fontes: `Fx.java` (`splitLock`), `l9_n2.smali` (backup `l9_n2.smali.antes_separar_aeaf.smali`).

- Traseira no Foto: segurar trava AF/AE; arrastar separa (AF fica, AE segue o dedo), como no Pro.
- Frontal no Foto: **só a trava junta**, a pedido do Ique. Separada, o AE mudava de lugar mas o brilho quase não respondia
  (139-151, contra 109-147 no Pro frontal), com a região chegando à câmera igual. Sem efeito: `aeMode` 104 -> ON; `liveHdrMode` 2 -> 0.
- Vídeo e outros modos: sem mudança. Pro: sem mudança.

Verificado: traseira separa; frontal mostra um círculo só ao segurar e arrastar; trocar de câmera com a trava aberta limpa os círculos;
toque no meio da imagem solta; foto com as travas separadas salva (62 -> 63 jpg); sem FATAL.
---
## 2026-12-23 — fix27: pontos do AF múltiplo no Foto, barra fiel, reset, prévia e abertura

APK: `04_apks_e_chave\camera_ultra_v013_fix27_barra.apk` (instalado). Fonte: `Fx.java` (anterior: `jv\Fx.java.antes_barra_reset.java`).
Smali: `jb_g.smali`, `CamDevicePrevCaptureCallback.smali` (backups `.antes_*`).

- Pontos de foco no Foto: a câmera manda a grade em cada quadro, zona em foco = estado 5; o desenho é o do próprio app.
  Como no app, só as zonas centrais aparecem (foco na borda não desenha ponto).
- Barra mostra o WB que a câmera aplica (o app guarda o WB manual dele ao trocar de câmera).
- Dois toques em qualquer item da barra voltam ao automático.
- Reset próprio: não troca mais a lente/zoom.
- Ao sair de velocidade lenta, descarta os quadros na fila (`debug.clone.flush=0` desliga).
- Menu de foco voltou ao padrão (slider com título), a pedido; substitui o fix25.
- Botões de zoom escondidos enquanto um controle está aberto.
- Barra aparece cerca de 0,6 s após abrir.

Medido: prévia volta em 0,35 s (sem descarte 4,4 s); WB 4400 K mantido após trocar de câmera; 2 toques -> wb=1;
reset com zoom 2x manteve 2x; barra em 0,57 a 0,60 s (3 aberturas); grade desenhada com `debug.clone.dofall=1`; sem FATAL.
Não verificado: pontos reais com o assunto no centro; sobreposição do print (não reproduzida: o app fechou o controle ao voltar).

---
## 2026-12-23 — fix26 (em andamento): pontos do AF múltiplo no Foto — AINDA NÃO APARECEM

APK: `04_apks_e_chave\camera_ultra_v013_fix26_pontos.apk` (instalado). Fonte: `Fx.java` (`dofFeed`, `overlayPresenter`). Smali: `jb_g.smali` (backup `jb_g.smali.antes_pontosaf.smali`); `v8\e.smali` e `v8\d0.smali` restaurados.

Medido: a câmera manda `dofMultiInfo`/`dofMultiData` no Foto e no Pro; o app só os repassa à tela no Pro.
Feito: os dados do Foto são entregues à rotina do Pro (`v8.q`) no controlador `jb.g`.
Uma tentativa anterior, pela lista de destinatários errada, fechou o app (ClassCastException); corrigida.
Verificado: sem FATAL. Não verificado: os pontos não apareceram na única captura, feita com a mão na frente da lente.

---
## 2026-12-23 — fix25: slider de foco só no Manual

APK: `04_apks_e_chave\camera_ultra_v013_fix25_slider_af.apk` (instalado). Fonte: `Fx.java`; anterior em `02_codigo_fonte\jv\Fx.java.antes_slider_af.java`.

Em AF (Centro ou Múltiplo) o menu Manual/Múltiplo/Centro aparece no lugar do slider. O título "AF múltiplo/AF centro" do fix24 deixou de existir junto.

Verificado pela árvore de telas: abrir, Múltiplo, Centro = só menu; Manual = slider; botão MF e Centro = só menu; ISO e volta ao foco = menu. Sem FATAL.

Aprovado pelo Ique no fix24: palma de 1 s e toque duplo na barra (câmera traseira).

Aberto: os pontos do AF múltiplo não são desenhados no Foto.

---
## 2026-12-23 — fix24: controles manuais no Foto (foco em tempo real, menu de foco, palma, barra)

APK: `04_apks_e_chave\camera_ultra_v013_fix24_botoes.apk` (instalado). Fonte: `Fx.java`. Smali: `v8_u.smali`, `FocusControlPanelView.smali`, `a8_b.smali`.

Feito:
- ISO auto/manual e AF/MF alternam na barra; frontal responde aos controles; botoes EV/WB do topo retirados.
- Foco manual atualiza durante o arraste (chave focusLensPos + distancia -1 + transientAction 2, como no Pro).
- Previa limitada a 1 s por quadro, mesmo com 2/10/30 s selecionados.
- Menu de foco Manual / Multiplo / Centro no Foto; em AF o seletor mostra "AF multiplo" ou "AF centro"; grade de pontos no Multiplo.
- Toque duplo no item de foco da barra volta para AF.
- Botao de quatro pontos (controles rapidos) escondido.
- Selfie: palma precisa ficar 1 s antes de iniciar o temporizador.

Verificado no aparelho: titulos "AF centro" / "AF multiplo" e numero no Manual; multiAfMode 1/0; grade ligada no Multiplo
(log enableMultiAfView true/false); exposicao da previa 999600 us com 30 s; sem falhas FATAL nesses testes.

Nao verificado: palma com mao real; aparencia do botao MF e valor amarelo na barra; toque duplo na traseira.

Pendente: previa mais responsiva ao trocar velocidade; travar foco e exposicao separados (toque longo);
peaking (linha verde) adiado a pedido.

---
## 2026-12-23 — fix23: barra Pro no Foto com ISO/velocidade chegando à foto

APK: `04_apks_e_chave\camera_ultra_v013_fix23_manual.apk` (instalado). Fonte: `Fx.java`. Sem smali novo (tentativas revertidas).

Feito:
- Manual = AE desligado na prévia; a foto segue a prévia. O valor que ficou em automático compensa o outro.
- Barra mostra o valor escolhido; "A" só no automático.
- Foco manual e Kelvin: chave do tipo Integer (antes int[], recusada em silêncio).
- Botão restaurar volta os controles para automático.

Medido (EXIF): 1/50 pedido -> 1/60; 1/6 -> 1/6; 0,5 s -> 0,5 s; 1 s -> 1 s; 15 s -> 1 s.
Medido (pedido de captura): EV, posição de foco, Kelvin; barra presente e velocidade aplicada na frontal.

Descartado: aplicar manual direto no pedido da foto (`CamDeviceRepeatingStatePreview`, `Color.build`):
"Erro na câmera", quadros rejeitados (erros 4 e 5).

Pendências:
- Acima de 1 s não funciona no modo Foto.
- Kelvin continua aplicado após restaurar; só volta ao automático ao reabrir a câmera.
- EV não tem efeito com ISO ou velocidade manual (AE desligado).
- Na frontal houve um erro de quadro (4/5) no registro, sem repetir o teste.
- Não testado: foto só com ISO manual nesta versão, efeito visual de EV/foco/WB, toque para focar, foto na frontal.

## 2026-12-23 — fix22: barra Pro no Foto (parcial, teste interrompido pelo uso do aparelho)

APK: `04_apks_e_chave\camera_ultra_v013_fix22_barra.apk` (instalado).

Feito no código:
- Valores no formato do modo Pro (automático ligado, 0 = automático) no lugar de AE desligado.
- EV, foco manual e Kelvin ligados à barra; câmera frontal incluída.
- Lista do seletor: gancho em `ge.h.A` devolve o nosso valor (o app reposicionava com 0 a cada arrasto).
- Barra anexada em `ShootingModeLayerView`, com a orientação e a área da prévia do modo Foto.

Observado no aparelho:
- Lista não volta ao começo: passos 16 a 35 (30 s) em arrastos seguidos.
- Seletor vertical em [2199,48][2423,1392], o mesmo do modo Pro. Botão "i" ausente.

NÃO funciona:
- Velocidade longa: com 20 s selecionado a foto saiu ISO 200, 1/120 (multiquadro automático).
  Com isso, ISO e velocidade manuais provavelmente não chegam à foto nesta versão (regressão em relação ao fix20).
- Os rótulos da barra mostram os valores salvos do modo Pro, não os aplicados no Foto.

NÃO testado: ISO, EV, foco manual, WB, toque para focar, câmera frontal, congelamento em velocidade longa.

Pendente no aparelho: `debug.clone.reqlog=1`; ajustes do modo Pro original alterados durante a medição (ISO, EV, foco, WB).

## 23/12/2026 — fix21: botão RAW de volta ao modo Foto automático (instalado; captura NÃO testada)
- Fx.java: PICTURE_FORMAT_INDICATOR deixa de ser escondido/zerado no Foto automático (chave `debug.clone.autoraw`, 0 volta ao anterior); atalho "PRO" no lugar do RAW desligado.
- Raw.smali: removido o `goto :cond_e` que pulava o plano de RAW. Sem reabrir lentes físicas. Backups: smali_patches/Fx.java.antes_raw_auto.java e Raw.smali.antes_raw_auto.smali.
- Verificado: o botão RAW aparece na barra superior. Nenhuma foto RAW tirada (o celular passou a ser usado).
- Falta: fotografar em 1x/5x/0.6x/3x, desligar HDR/vários quadros com RAW ligado, comparar DNG, bracketing.
- APK: 04_apks_e_chave/camera_ultra_v013_fix21_raw_auto.apk.

## 23/12/2026 — fix20: barra nativa do modo Pro dentro do modo Foto (instalado)
- A barra ISO / velocidade / EV / foco / WB do Pro (xd.p0 + xd.t) é criada sobre o modo Foto. A barra "M" antiga foi removida.
- ISO e velocidade escolhidos na barra são aplicados no pedido de captura (AE desligado) e desfeitos depois do build.
- Ganchos: xd.i.z (controle deslizante), xd.p0.v/D (botões AUTO/MANUAL e restaurar), ProSliderContainerView.q (reabrir o controle em MANUAL), br.clone.ProBar (criação).
- Verificado no aparelho por EXIF: só ISO; ISO + velocidade; velocidade manual com ISO automático; volta ao automático. Reabrir o controle mantém o valor.
- Verificado na tela: barra some no vídeo e na câmera frontal e volta após fechar e reabrir a câmera.
- Limites: com só um dos dois em manual, o outro fica fixo (ISO 200 ou 1/125), não mede a cena. O número no botão da velocidade pode diferir do aplicado. EV, foco e WB da barra NÃO foram ligados nem testados. Retrato e vídeo gravado não testados.
- Desligar a barra: `adb shell setprop debug.clone.probar 0`.
- APK: 04_apks_e_chave/camera_ultra_v013_fix20_barra_pro.apk. Fontes: 02_codigo_fonte (Fx.java e smali_patches).

## v0.13-fix13-probar — 23/12/2026 *(COMPILADO; NÃO instalado, NÃO testado)*
- **APK:** `04_apks_e_chave/camera_ultra_v013_fix13_probar.apk`. O instalado continua o fix12.
- **Objetivo:** usar a barra nativa do Pro no modo Foto: criar `xd.p0` + controlador `xd.t` por fora, atrás de `debug.clone.probar=1` (padrão `0`).
- **Incerto:** o controlador espera o modo Pro; precisa do aparelho para saber se aceita o modo Foto.
- **Backup:** `smali_patches/Fx.java.antes_probar.java`.

---

## v0.13-fix12-barra-manual — 23/12/2026 10:43 *(INSTALADO e verificado no aparelho)*
- **APK:** `04_apks_e_chave/camera_ultra_v013_fix12_barra.apk` (= `camera_ultra_atual_instalado.apk`).
- **Objetivo:** ISO e velocidade manuais dentro do modo Foto (botão `M` no topo; `AUTO` volta). Câmera traseira apenas.
- **Arquivos:** `Fx.java` (`manualApply`/`manualRestore` em volta do `build()`, `manualBar*`, `manualResend` via `ZoomView.C1`, zoom lido em `feReq`). Backup `smali_patches/Fx.java.antes_manual.java`. Chave `debug.clone.manualbar=0` esconde.
- **Verificado (EXIF):** ISO 800 1/1000 obedecido; `AUTO` volta (ISO 200 1/120); ISO 400 1/500 obedecido em 0.6x, 1x, 3x e 5x; sem `FATAL`/travamento do HAL.
- **Observado:** com exposição manual o processamento vira quadro único (`dsMode = SINGLE`, medido no fix11).
- **Não testado:** ida e volta para outros modos com a barra, retrato/paisagem, brilho da prévia, vídeo.
- **Falta:** balanço de branco, foco, RAW.

---
## v0.13-fix10-padrao — 23/12/2026 10:33 *(INSTALADO; abertura e disparo NÃO verificados)*
- **APK:** `04_apks_e_chave/camera_ultra_v013_fix10_padrao.apk` (= `camera_ultra_atual_instalado.apk`).
- Protótipo `warm3` retirado do código (`Fx.java` voltou a `Fx.java.antes_warm3.java`). Decisão do usuário: não manter lentes ativas em paralelo; ficar no padrão da Samsung.

---

## v0.13-fix9-warm3 — 23/12/2026 10:27 *(INSTALADO; protótipo DESLIGADO; disparo NÃO verificado)*
- **APK:** `04_apks_e_chave/camera_ultra_v013_fix9_warm3.apk` (= `camera_ultra_atual_instalado.apk`). Inclui o fix8.
- **Objetivo:** manter UW (físico 2) e 3x (físico 6) transmitindo junto da 1x no modo Foto (`debug.clone.warm3`, padrão `0`). Backup: `smali_patches/Fx.java.antes_warm3.java`.
- **Medido (ligado):** sessão com 12 saídas aceita; UW e 3x a ~30 q/s cada; toques em 0.6/1/1.5/3/5 sem travar o HAL; temperatura 39-40 °C.
- **FALHOU (ligado):** o disparo não salva foto. `10:27:58` sequenceId 188 fica em `waitShutterAction ... Waiting`; antes, `onPreviewRequestError`.
- **Controle inválido:** o teste com `warm3=0` não vale, o app saiu para a tela inicial (`onPause` 10:29:10). Falta confirmar uma foto com o protótipo desligado.

## v0.13-fix8-sem-fe — 23/12/2026 10:24 *(INSTALADO; abre sem erro)*
- **Aprimoramento de Foco removido** a pedido do usuário: `xc/e.b(I)Z` retorna falso (botão não aparece) e `Fx.feReq` força `adaptiveLensMode = 0`. `debug.clone.fe=1` devolve.
- **Medido:** pedido `1 -> 0` no log; `showFocusEnhancerButton : returned`; zero `VerifyError`/`FATAL`.
- **Arquivos:** `Fx.java`, `a8/s.smali` (voltou ao anterior ao fix5), `xc/e.smali`.

---
## v0.13-fix7-feuw-off — 23/12/2026 *(INSTALADO; abre sem erro; lógica nova DESLIGADA)*
- **APK:** `04_apks_e_chave/camera_ultra_v013_fix7_feuw_off.apk` (= `camera_ultra_atual_instalado.apk`).
- **Fix4 falhou:** congelou às `10:09:01` logo após ligar o recurso (`adaptiveLensMode = 1`), sem zoom. A trava por zoom atacava a condição errada.
- **Fix5/fix6 (UW + `SCALER_CROP_REGION`) falharam:** usuário viu o ângulo de 0.6x em todos os zooms, inclusive após desativar o recurso. O registro mostrava o recorte sendo enviado, mas ele não valeu na imagem. No fix5 houve ainda 1 congelamento (`10:17:20`) após o salto para 1.5x (`zoomJumpTargetRatio = 1.5`).
- **Estado atual:** `debug.clone.fezoom` agora é `0` por padrão. Comportamento original da Samsung: **ligar o Aprimoramento de Foco ainda pode congelar**.
- **Arquivos:** `Fx.java` (`feReq`, `feMode`, `feState`, `feCond`, `feForceRange`), `u8/p.smali`, `a8/s.smali`, `xc/e.smali`. Backups `*.antes_fezoom.*` em `02_codigo_fonte/smali_patches/`.
- **Próximo:** achar um recorte que o HAL respeite na UW (ou outro caminho) antes de religar; o usuário quer o recurso em qualquer zoom, com a UW recortada.
- **Regra de publicação obrigatória removida** de `CLAUDE.md`, `AGENTS.md` e `README.md` a pedido do usuário.

---

## v0.13-fix4-fezoom — 23/12/2026 10:07 *(substituído; falhou)*
- **APK:** `04_apks_e_chave/camera_ultra_v013_fix4_fezoom.apk` (= `camera_ultra_atual_instalado.apk`).
- **Objetivo:** Corrigir o congelamento da imagem (disparo sem resposta) com Aprimoramento de Foco em zoom de 1.5x ou maior. O usuário relatou que na 1x funciona.
- **Medido no logcat (fix3, 23/12):** 3 congelamentos (`09:59:23`, `10:01:00`, `10:01:50`), todos `RealTimeMCX: Waited for 3198 ms ... CHI PCR Timeout recovery`, com `adaptiveLensMode = 1` pedido antes. Zoom no 2º e 3º: `1.5`; no 1º o último `zoomRatio` registrado era `1.0` (não explicado).
- **Causa:** hipótese (troca automática de lente + zoom >= 1.5x travando o HAL), não provada.
- **Alterações:** `Fx.feReq` (novo) força `samsung.android.control.adaptiveLensMode = 0` quando o zoom >= `1.45x` no modo Foto e restaura abaixo disso; gancho em `u8/p.smali` (`c(Key,Object)`), após `Fx.wbReq`.
- **Backups:** `02_codigo_fonte/smali_patches/Fx.java.antes_fezoom.java` e `u8_p.smali.antes_fezoom.smali`.
- **Chave:** `debug.clone.fezoom` (`1` padrão; `0` desliga a trava).
- **Efeito colateral:** Aprimoramento de Foco não atua em zoom >= 1.45x (o botão ainda pode aparecer).
- **Não testado:** congelamento em 1.5x/3x/5x e retorno do recurso na 1x.

---

## v0.13-fix3-fe0x124 — 21/12/2026 16:40 *(substituído; o congelamento persistiu em 23/12)*
- **APK:** `04_apks_e_chave/camera_ultra_v013_fix3_fe0x124.apk` (= `camera_ultra_atual_instalado.apk`).
- **Objetivo:** Corrigir o crash (`SIGABRT out_of_range vector`) ao clicar a foto com Aprimoramento de Foco (Focus Enhancer) ativo.
- **Causa raiz medida no logcat (`16:38:51`):**
  - Com Aprimoramento de Foco ativo (`cond=1, state=1`), o `AutoBeautyPhotoMaker` recebia `runningPhysicalId = 58` (UW) com `dsMode = TETRA_SR_LOSSLESS_MERGE (0x124)`, disparando `FIRST_RAW` (`RAW_CAPTURE 4000x3000`, incompatível com a UW `58`) e derrubando `vendor.samsung.hardware.camera.provider-service_64`.
- **Alteração:**
  - `02_codigo_fonte/jv/Fx.java`: ampliado `Fx.nightPatch(Object dsInfo)` (chamado em `ProcessingPhotoMakerBase.takePostProcessingPicture`) para também zerar `dsInfo` (`SINGLE`, sem `FIRST_RAW`) quando `dsMode == 0x124` em lente não-`1x` (`phys != "56"`).
- **Status:** Compilado e instalado em o aparelho; pendente teste do usuário clicando a foto com Aprimoramento de Foco ativo e verificação da luazinha (Noturno automático) em cena escura sem objeto próximo.

---

## v0.13-fix2-noite-fe — 21/12/2026 16:34 *(INSTALADO e verificado no aparelho)*
- **APK:** `04_apks_e_chave/camera_ultra_v013_fix2_noite_fe.apk` (= `camera_ultra_atual_instalado.apk`).
- **Objetivo:**
  1. Corrigir o Modo Noturno dedicado nas lentes não-1x (`0.6x`, `3x`, `5x`) no ponto real de chamada (`ProcessingPhotoMakerBase.takePostProcessingPicture`), já que o gancho anterior em `SuperNightPhotoMaker.takePicture` não era atingido durante captura noturna multi-quadros no escuro (`runningPhysicalId=58` causando `SIGSEGV` em `vendor.samsung.hardware.camera.provider-service_64`).
  2. Remover o bloqueio `0.6f` em `Fx.macroReq` para `focusEnhancerActive`, que estava causando `SIGABRT (out_of_range vector)` ao fotografar com Aprimoramento de Foco ativo e desabilitando a luazinha (Modo Noturno automático) em cenas escuras próximas (`availablePhotoNightZoomRatioRange = [1.0, 9.9]`).
- **Alterações:**
  - `smali_classes2/com/samsung/android/camera/core2/maker/ProcessingPhotoMakerBase.smali` (backup `02_codigo_fonte/smali_patches/ProcessingPhotoMakerBase.smali.antes_nightfix.smali`): adicionado `Fx.nightPatch(DynamicShotInfo)` antes de `takeProcessingPictureInternal` em `takePostProcessingPicture` (`linha 5644`). Quando `dsMode` está em `0x50..0x5F` (SuperNight) e `runningPhysicalId` (`e`) != `"56"` (`0.6x`/`3x`/`5x`), zera `a/b/c` (`dsMode = SINGLE`) para evitar `RAW_CAPTURE` `4000x3000` incompatível com os sensores secundários.
  - `02_codigo_fonte/jv/Fx.java`: removido o desvio `0.6f` / `SCALER_CROP_REGION` de `focusEnhancerActive` dentro de `Fx.macroReq`; adicionado `Fx.nightPatch(Object)`.
- **Verificado no aparelho:**
  - Modo Foto automático inicia com `NightSceneDetectionCallbackManager` e `FocusEnhancerController` ativos sem forçar `0.6f`.
  - Modo Noturno dedicado em `0.6x` (`phys=58`), `3x` (`phys=52`) e `5x` (`phys=54`): capturas salvas na galeria (`20261221_HORA.jpg`, `20261221_HORA.jpg`, `20261221_HORA.jpg`, contagem `114 -> 117`). Pendente validação do usuário no escuro total (para acionar `dsMode=0x50` / luazinha) e com Aprimoramento de Foco ativo.

---

## v0.13-fix-noite-zoom15-fe — 21/12/2026 16:15 *(INSTALADO e verificado no aparelho)*
- **APK:** `04_apks_e_chave/camera_ultra_v013_fix_noite_zoom15_fe.apk` (= `camera_ultra_atual_instalado.apk`).
- **Objetivo:**
  1. Remover o atalho `PRO` da barra superior do modo Foto automático (`s9/v.smali`, `s9/h1.smali`, `Fx.java`).
  2. Corrigir Modo Noturno nas lentes não-1x (`0.6x`, `3x`, `5x`), onde o `SuperNightPhotoMaker` configurava `RAW_CAPTURE` `4000x3000` e causava `SIGSEGV` no HAL (`ChiMemCpyNode::CopyImage`) por divergência de tamanho com os sensores secundários (`3648x2736` na 3x, etc.).
  3. Corrigir prévia do zoom acima de `15x` no modo Foto automático (HAL limita a prévia em `15x`, enquanto a foto final já sai > 15x).
  4. Corrigir Aprimoramento de Foco (Focus Enhancer, UW), que falhava porque `ChiX` ignorava `samsung.android.control.adaptiveLensMode` (`Failed to get adaptiveLensMode VendorTag`).
- **Alterações:**
  - `smali_classes2/s9/v.smali` e `smali_classes2/s9/h1.smali`: restaurados para o estado anterior ao botão `PRO`; `Fx.qsForceShow`/`qsFilter` ocultam `PICTURE_FORMAT_INDICATOR_MENU` em `Caps.appMode == 0`.
  - `smali_classes2/com/samsung/android/camera/core2/maker/SuperNightPhotoMaker.smali` (backup `SuperNightPhotoMaker.smali.antes_nightfix.smali`): gancho `Fx.nightSingle(DynamicShotInfo)` em `takePostProcessingPicture`; quando `runningPhysicalId` (`e`) != `"56"` (lentes `0.6x`, `3x`, `5x`), direciona para `takeSingleProcessingPicture` (sem `RAW_CAPTURE` 4000x3000), mantendo multi-frame completo na `1x` (`"56"`).
  - `smali_classes6/br/clone/Caps.smali` (backup `Caps.smali.antes_z15fix.smali`): gancho `Fx.previewZoom(float)` ao receber `zoomRatio` em `Caps.req`; em `Caps.appMode == 0` e `zoom > 15.0f`, escala a `SurfaceView` (`camera_preview`) por `zoom / 15.0f` com `setClipBounds` centralizado (e restaura `1.0f` / `null` abaixo de `15x` ou ao sair do modo Foto).
  - `smali_classes2/a8/s.smali` (backup `a8_s.smali.antes_fefix.smali`): gancho `Fx.focusEnhancerState(condition, state)` em `FocusEnhancerController` (`onAdaptiveLensModeInfoChanged`); quando `condition == 1 && state == 1` no modo Foto e zoom < `1.5x`, `Fx.macroReq` força `CONTROL_ZOOM_RATIO = 0.6f` (UW) + `SCALER_CROP_REGION` com recorte `2x` centralizado, mantendo AF ativo.
- **Verificado no aparelho:**
  - **Atalho PRO removido:** barra superior do modo Foto limpa (`12M | ±0.0 | WB`, sem `PRO`).
  - **Modo Noturno (`0.6x`, `3x`, `5x`):** capturas salvas na galeria sem crash (`20261221_HORA.jpg`, `20261221_HORA.jpg`, `20261221_HORA.jpg`, contagem `110 -> 113`), sem `onPostProcessingError` nem `SIGSEGV`.
  - **Zoom > 15x (prévia) e Aprimoramento de Foco (UW):** compilado e instalado com `Fx.previewZoom` (testado `setZoomLevel` até `35185` / `35.1x` sem erros) e `Fx.focusEnhancerState` ativo; validação visual em objeto próximo / zoom > 15x com cena real pendente de confirmação do usuário.

---

## v0.13-probtn-a20s — 21/12/2026 10:46 *(INSTALADO e verificado no aparelho)*
- **APK:** `04_apks_e_chave/camera_ultra_probtn_a20s.apk` (= `camera_ultra_atual_instalado.apk`).
- **Objetivo:** Colocar um atalho direto **`PRO`** na barra superior do modo Foto automático (no lugar do antigo botão RAW) que leva imediatamente ao modo Pro (`SHOOTING_MODE_PRO`).
- **Alterações:**
  - `02_codigo_fonte/jv/Fx.java`: adicionados `getProBtnBmp`, `qsProButton` (ícone `PRO` desenhado no lugar do `RAW` + descrição `"Modo Pro"`) e `qsTapPro` (chama `Camera.x(3, false)` para abrir o modo Pro); mantido o `PICTURE_FORMAT_INDICATOR_MENU` na barra superior do Foto automático (`debug.clone.probtn`), mantendo o RAW desativado no modo automático (`rawPhysActive=false`, `rawZoomMode=false`, `Raw.plan` bloqueado).
  - `smali_classes2/s9/v.smali` (backup `s9_v.smali.antes_probtn.smali`): gancho `Fx.qsTapPro` no clique dos itens de configuração rápida.
  - `smali_classes2/s9/h1.smali` (backup `s9_h1.smali.antes_probtn.smali`): gancho `Fx.qsProButton` em `c(Ll8/p;)`.
- **Chave:** `debug.clone.probtn` (`0` oculta o atalho `PRO`).
- **Verificado no aparelho:**
  - Ícone `PRO` (`Modo Pro @ 172,116`) visível no canto superior da barra do modo Foto; ao tocar, abre o modo Pro (`changeShootingMode: shootingModeId=3`).

---

## v0.13-autoraw-off-a20r — 21/12/2026 10:34 *(INSTALADO e verificado no aparelho)*
- **APK:** `04_apks_e_chave/camera_ultra_autoraw_off_a20r.apk` (= `camera_ultra_atual_instalado.apk`).
- **Objetivo:** Remover toda possibilidade de RAW no modo Foto automático (`Caps.appMode == 0`), deixando o RAW exclusivo do modo Pro.
- **Alterações:**
  - `02_codigo_fonte/jv/Fx.java`: removido `PICTURE_FORMAT_INDICATOR_MENU` / `PICTURE_FORMAT_INDICATOR` da barra superior e do `qsForceShow` em `Caps.appMode == 0` (traseira e frontal), zerando `PICTURE_FORMAT_INDICATOR = 0` se estivesse salvo como ativo; `rawPhysActive()` e `rawZoomMode()` desativados (`false`) para manter sempre a barra padrão `.6 | 1 | 1.5 | 2 | 3 | 5` e `BACK_SEAMLESS_ZOOM` em JPG.
  - `smali_classes6/br/clone/Raw.smali`: bloqueado o plano de captura RAW quando `Caps.auto` (`appMode == 0`) em `Raw.plan()`.
- **Verificado no aparelho:**
  - Modo Foto automático sem ícone `RAW`, barra padrão `.6 | 1 | 1.5 | 2 | 3 | 5`, capturando somente `.jpg` (`20261221_HORA.jpg`).

---

## v0.13-rawphys-a20q — 21/12/2026 10:26 *(INSTALADO e verificado no aparelho)*
- **APK:** `04_apks_e_chave/camera_ultra_rawphys_a20q.apk` (= `camera_ultra_atual_instalado.apk`).
- **Objetivo:** Unificar **todas as 4 lentes traseiras (`UW`, `W`, `T`, `ST`)** na barra única nativa (`UW | W | T | ST` no RAW ↔ `.6 | 1 | 1.5 | 2 | 3 | 5` no JPG), corrigir o DNG rosa da `T` (`3x`) e usar o sensor físico real da `ST` (`54` / `7`) além da `UW` (`2`) e `W` (`5`).
- **Arquitetura final por lente:**
  - `UW` (`lens=1`): `BACK_WIDE` (sensor `2`, `shootingMode=0`, `4080x3060 RAW_SENSOR`).
  - `W` (`lens=3`, `zoom=1000`): `BACK_TELE` (`device 0`, sensor `5`, `shootingMode=0`, `4080x3060 RAW_SENSOR`).
  - `T` (`lens=2`, `zoom=3000`): `BACK_TELE` (`device 0`, sensor `5` em `3x` como no Pro nativo porque o HAL bloqueia `52` para apps sem assinatura Samsung, `shootingMode=0`, `4080x3060 RAW_SENSOR` — elimina os DNGs rosa que ocorriam em `4000x3000 RAW12`).
  - `ST` (`lens=4`, `zoom=5000`): `BACK_SEAMLESS_ZOOM` (`device 0`, **sensor físico real `54`/`7`**, `4000x3000 RAW10` via `SECOND_RAW`, preservando `capturePhysicalId=54` em `rawPhysZero`).
  - Todas as trocas entre `UW | W | T | ST` fazem `smoothReopen` (animação fosca). `UW`, `W` e `T` ficam presas na lente sem troca automática ao dar zoom.
- **Chave:** `debug.clone.rawphys` (`0` desativa).
- **Verificado no aparelho:**
  - `UW`: `20261221_HORA.dng` (25,1 MB, `4080x3060`) + `.jpg` (3,0 MB)
  - `W`: `20261221_HORA.dng` (25,1 MB, `4080x3060`) + `.jpg` (3,4 MB)
  - `T`: `20261221_HORA.dng` (25,1 MB, `4080x3060`, `formato=32`, `preto [64,64,64,64]`, `boost=100 BaselineExposure=0.25 EV`) + `.jpg` (1,5 MB)
  - `ST`: `20261221_HORA.dng` (24,1 MB, `4000x3000`, `formato=37`, `capturePhysicalId=54`, `preto [64,64,64,64]`, `boost=100 BaselineExposure=0.25 EV`) + `.jpg` (1,8 MB)

---

## v0.13-rawphys-a20p — 21/12/2026 09:09 *(INSTALADO e verificado no aparelho)*
- **APK:** `04_apks_e_chave/camera_ultra_rawphys_a20p.apk` (= `camera_ultra_atual_instalado.apk`).
- **Objetivo:** Consertar o RAW na `0.6x` (UW) e `3x` (Tele) e unificar **todas as 4 lentes traseiras (`0.6x`, `1x`, `3x`, `5x`)** no mesmo motor de RAW físico (como no modo Pro), alternando automaticamente a barra de zoom nativa entre JPG e RAW.
- **Causa raiz:** O `shootingmode=1` na câmera lógica `0` rejeita `THIRD_RAW`/`FOURTH_RAW` e aplica `boost`/`dynamicShot` diferente entre lentes; abrindo cada lente física diretamente (`BACK_WIDE`/`2`, `BACK`/`0`, `BACK_TELE`/`6`, `BACK_SECOND_TELE`/`7`) em `shootingmode=0` (`Caps.plain=true`) com `dynamicShot*` zerado e `capturePhysicalId` removido, todas entregam RAW+JPG com a mesma exposição (`boost=100 BaselineExposure=0.25 EV`).
- **Fontes / Smali alterados:**
  - `02_codigo_fonte/jv/Fx.java`: adicionados `rawPhysActive`, `isRawActive` (`PICTURE_FORMAT_INDICATOR != 0`), `rawPhysCam`, `rawPhysZero`, `rawPhysList`, `rawPhysSelect`, `rawZoomUiList`, `rawZoomSel`, `rawZoomBtnSel`, `rawZoomTap` e `rawZoomRefresh`.
  - `smali_classes2/te/l0.smali` (backup `te_l0.smali.antes_rawphys.smali`): gancho `Fx.rawPhysCam` em `g()`.
  - `smali_classes2/com/samsung/android/camera/core2/maker/PhotoMakerBase.smali` (backup `PhotoMakerBase.smali.antes_rawphys.smali`): gancho `Fx.rawPhysList` em `setRawPicStreamConfig`.
  - `smali_classes2/com/sec/android/app/camera/layer/keyscreen/zoom/lenslist/ZoomLensListView.smali` (backup `ZoomLensListView.smali.antes_rawzoom.smali`): ganchos `Fx.rawZoomUiList` em `t()`, `Fx.rawZoomTap` em `r()` e `Fx.rawZoomBtnSel` na seleção.
  - `smali_classes2/z9/b.smali` (backup `z9_b.smali.antes_rawzoom.smali`): gancho `Fx.rawZoomSel` em `a()`.
  - `smali_classes6/br/clone/Caps.smali` (backup `Caps.smali.antes_rawphys.smali`): ativa `Caps.plain` / `shootingmode=0` em `halPro` quando `Fx.rawPhysActive()`.
  - `smali_classes6/br/clone/Raw.smali`: libera `Raw.plan` (`FIRST_RAW`) quando `Fx.rawPhysActive()` e chama `Fx.rawPhysZero`.
- **Chave:** `debug.clone.rawphys` (`0` desativa e volta ao comportamento anterior).
- **Verificado no aparelho:**
  - **Alternância JPG ↔ RAW na barra nativa:** RAW desligado mostra `0.6, 1, 1.5, 2, 3, 5` (JPG padrão); ligar RAW muda para `0.6, 1, 3, 5`; desligar RAW restaura `0.6, 1, 1.5, 2, 3, 5` e volta para `BACK_SEAMLESS_ZOOM`.
  - **Capturas RAW+JPG com o mesmo motor/exposição (`boost=100 BaselineExposure=0.25 EV`):**
    - `1x` (`BACK`): `20261221_HORA.dng` (24,9 MB) + `.jpg` (3,6 MB).
    - `0.6x` (`BACK_WIDE`): `20261221_HORA.dng` (25,1 MB, `4080x3060`, fmt `32`) + `.jpg` (2,9 MB).
    - `3x` (`BACK_TELE`): `20261221_HORA.dng` (24,9 MB, `4000x3000`, fmt `38`) + `.jpg` (3,5 MB).
    - `5x` (`BACK_SECOND_TELE`): `20261221_HORA.dng` (24,9 MB, `4000x3000`, fmt `38`) + `.jpg` (3,5 MB).

---

## v0.13-photoratio-a20o — 20/12/2026 20:12 *(INSTALADO e verificado no aparelho)*
- **APK:** `04_apks_e_chave/camera_ultra_photoratio_a20o.apk` (= `camera_ultra_atual_instalado.apk`).
- **Objetivo:** Unificar Resolução (`12M`/`24M`/`50M`/`200M`) e Proporção (`3:4`/`9:16`/`1:1`/`Full`) em um único painel no modo Foto, seguindo o visual e a organização do painel "Tamanho do vídeo".
- **Fontes / Smali alterados:**
  - `02_codigo_fonte/jv/Fx.java`: ocultado `BACK_CAMERA_PICTURE_RATIO_MENU` da barra superior (`qsFilter` / `qsItems`), adicionado `photoMenuClick` / `dismissPhotoMenu` (painel "Tamanho da foto" com cabeçalho, botão fechar `✕`, linhas `Tamanho` e `Proporção`, pílulas com destaque amarelo `#FFD600` em fundo `#66000000`, divisor e descrição dinâmica) e fechamento automático em `onAppModeChanged`.
  - `smali_classes2/s9/v.smali` (backup `s9_v.smali.antes_photoratio.smali`): gancho em `A1(Ll8/p;)Z` chamando `Fx.photoMenuClick`.
- **Chave:** `debug.clone.photoratio` (`0` restaura os botões separados e o submenu nativo).
- **Verificado no aparelho:**
  - Barra superior da Foto traseira exibiu apenas `Resolução` (`12M`), sem o botão separado `Proporção`.
  - Toque em `Resolução` abriu o painel `Tamanho da foto` (`sizes=3 ratios=4`, sem `200M` porque `RAW` estava ligado).
  - Toques em `50M`, `12M`, `3:4`, `9:16`, `1:1`, `Full` e botão fechar `✕` funcionaram e atualizaram o destaque/descrição e a câmera sem erros (`FATAL`/`AndroidRuntime:E` limpo); captura de foto funcionando normalmente.

---

## v0.13-wbflash-a20n — 20/12/2026 20:02 *(INSTALADO e verificado no aparelho)*
- **APK:** `04_apks_e_chave/camera_ultra_wb_flash_a20n.apk` (= `camera_ultra_atual_instalado.apk`).
- **Fontes / Smali alterados:**
  - `02_codigo_fonte/jv/cam/src/br/clone/Fx.java` (`flashBright(boolean)` ajustando `WindowManager.LayoutParams.screenBrightness = 1.0f` e restaurando após o flash)
  - `smali_classes2/vc/j.smali` (backup `vc_j.smali.antes_front_wb.smali`, removida trava de `FACING == 0` na tradução de `COLOR_TEMPERATURE`/`WHITE_BALANCE` para `BACK_PHOTO_*`)
  - `smali_classes2/com/sec/android/app/camera/layer/shootingmodeoverlay/ShootingModeOverlayLayerView.smali` (backup `ShootingModeOverlayLayerView.smali.antes_flash_bright.smali`, chama `Fx.flashBright(true/false)`)
  - `smali_classes2/ad/d.smali` (backup `ad_d.smali.antes_flash_bright.smali`, chama `Fx.flashBright(true/false)` no `NightScreenFlashPresenter`)
- **Chaves:** `debug.clone.frontwb` (padrão `1`), `debug.clone.flashbright` (padrão `1`).
- **Verificado no aparelho:**
  - **WB na Foto Frontal:** deslizar o slider dispara `BACK_PHOTO_KELVIN_VALUE` -> `AeAfController: setColorTemperature` -> `Fx.wbReq` (`wb: front kelvin=2300..10000 -> gains R=... B=...`).
  - **Brilho no Flash Frontal:** disparo com flash frontal maximiza o brilho da tela (`1.0f`) e restaura automaticamente (`flash: brilho tela restaurado=-1.0`).

---

## v0.13-raw-a20m — 20/12/2026 19:57 *(INSTALADO e verificado no aparelho)*
- **APK:** `04_apks_e_chave/camera_ultra_raw_a20m.apk` (= `camera_ultra_atual_instalado.apk`).
- **Fontes / Smali alterados:**
  - `02_codigo_fonte/jv/cam/src/br/clone/Fx.java` (`dngBaselineEv` calculando `0xC62A BaselineExposure` a partir de `CONTROL_POST_RAW_SENSITIVITY_BOOST`)
  - `smali_classes6/br/clone/Dng.smali` (backup `Dng.smali.antes_baseline_ev.smali`, chama `Fx.dngBaselineEv` em `Dng.write`)
  - `smali_classes6/br/clone/Raw.smali` (pula `THIRD_RAW`/`FOURTH_RAW` em `0.6x`/`58` e `3x`/`52` no modo `1` lógico para não causar `error 4` / `SHUTDOWN`, mantendo JPG)
- **Chaves:** `debug.clone.dngbaseev` (padrão `1`), `debug.clone.dngev` (offset extra em EV, padrão `0.25`).
- **Verificado no aparelho:**
  - `1x` (`56`): `20261220_HORA.dng` (24,0 MB) + `.jpg`, `dng: boost=1181 BaselineExposure=3.81 EV` (corrige a subexposição severa em relação ao JPG).
  - `5x` (`54`): `20261220_HORA.dng` (24,1 MB) + `.jpg`, `dng: boost=177 BaselineExposure=1.07 EV`.
  - `0.6x` (`58`): `20261220_HORA.jpg` (3,0 MB) salvo sem `CameraDevice error 4` e sem `SHUTDOWN`.

---

## v0.13-fraw-a20l — 20/12/2026 19:33 *(INSTALADO e verificado no aparelho)*
- **APK:** `04_apks_e_chave/camera_ultra_fraw_a20l.apk` (= `camera_ultra_atual_instalado.apk`).
- **Smali alterados:**
  - `smali_classes6/br/clone/Caps.smali` (`Caps.auto = true` também no `modo 2` — Foto Frontal)
  - `smali_classes6/br/clone/Raw.smali` (backup `Raw.smali.antes_front_raw.smali`, `Raw.plan` aceita `SECOND_COMP` / `SECOND_UN_COMP` além de `FIRST_*`)
- **Mudanças aplicadas:**
  - **RAW na Foto Frontal (`modo 2` nativo, sem pipeline Pro):** mantido o pipeline Auto da frontal (`shootingmode=2;samsungcamera=true`) e liberada a injeção de `FIRST_RAW` em `Raw.plan` para a câmera `1` mesmo quando `AutoPhotoMaker` usa `SECOND_COMP`/`SECOND_UN_COMP` (9 MP).
- **Verificado no aparelho:** Foto Frontal no modo Auto salvou `20261220_HORA.dng` (24,1 MB, `4000x3000`, `RAW10` formato `37`) + `20261220_HORA.jpg` (1,9 MB), `br.clone.Raw: plan modo=0 lente=1 pedido=FIRST_RAW novo=true`, zero crashes.

---

## v0.13-simul-a20k — 20/12/2026 19:19 *(INSTALADO e verificado no aparelho)*
- **APK:** `04_apks_e_chave/camera_ultra_simul_a20k.apk` (= `camera_ultra_atual_instalado.apk`).
- **Fontes / Smali alterados:**
  - `02_codigo_fonte/jv/cam/src/br/clone/Fx.java`
  - `smali_classes2/u8/a.smali` (backup `u8_a.smali.antes_simul_exit.smali`, chama `Fx.dualOnDevClosed` em `onCameraDeviceClosed`)
  - `smali_classes6/br/clone/Caps.smali` (backup `Caps.smali.antes_simul_exit.smali`, chama `Fx.onAppModeChanged` em `appMode(I)`)
- **Chaves:** `debug.clone.simulblurms` (padrão `750`), `debug.clone.simulstabblurms` (padrão `1400`).
- **Mudanças aplicadas:**
  - **Saída da Gravação Simultânea (`42 -> 0`):** corrigido o travamento em `SHUTDOWN` causado por `ApplySettingsRequest` (`ssrmHint=0`) rodando ~5 ms após `Caps.appMode` mudar para `0` (o HAL falhava com `Invalid physical camera id` porque `isDualRear()` parava de injetar targets/keys da sessão ainda aberta). Criado `dualRearSessionActive()` (`dualRearAttached`), limpeza imediata via `Fx.dualOnDevClosed` no fechamento da câmera `0` e restauração imediata da UI via `Fx.onAppModeChanged(42, !=42)`.
  - **Blur na Gravação Simultânea:** estendido `simulstabblurms` para `1400 ms` em `smoothReopen` quando `Caps.appMode == 42` e `simulblurms` para `750 ms` na rotação.
- **Verificado no aparelho:** `adb install -r` com sucesso; entrar em Gravação Simultânea (`42`) e sair com Voltar para Foto (`0`) concluiu `PREVIEWING -> PREVIEW_STOPPING -> CLOSING -> CLOSED -> OPENING -> PREVIEWING` sem `Invalid physical camera id`, sem `SHUTDOWN` e sem `FATAL EXCEPTION` / `VerifyError`.

---

## v0.13-simul-a20j — 20/12/2026 19:04 *(INSTALADO — pronto para teste do usuário)*
- **APK:** `04_apks_e_chave/camera_ultra_simul_a20j.apk` (= `camera_ultra_atual_instalado.apk`).
- **Fontes / Smali alterados:**
  - `02_codigo_fonte/jv/cam/src/br/clone/Fx.java`
  - `smali_classes2/s9/v.smali` (backup `s9_v.smali.antes_simul_qs.smali`, `qsIsMain` para `LAUNCH_SETTING_ACTIVITY`)
  - `smali_classes2/m8/s0.smali` (backup `m8_s0.smali.antes_simul_btns.smali`, `Fx.simulSwitchIntercept()` no DataBinding do `switch_camera_button`)
  - `smali_classes2/a8/h.smali` (backup `a8_h.smali.antes_simul_btns.smali`, `Fx.simulSwitchIntercept()` em `:pswitch_7`)
  - `smali_classes4/fd/k.smali` (backup `fd_k.smali.antes_simul_btns.smali`, troca `dualBlockLens` por `Fx.dualSwapBtn(View)`)
  - `smali_classes2/gd/i.smali` (backup `gd_i.smali.antes_front_raw.smali`, `R(I)Z` retorna `true` na frontal)
  - `smali_classes2/u8/p.smali` (backup `u8_p.smali.antes_front_wb.smali`, `Fx.wbReq` após `Caps.req`)
- **Chaves:** `debug.clone.hideqsbtn` (padrão `1`), `debug.clone.frontwb` (padrão `1`), `debug.clone.simulblurms` (padrão `450`).
- **Mudanças consolidadas (`a20e` → `a20j`):**
  - **Engrenagem de Configurações (`LAUNCH_SETTING_ACTIVITY`) no topo:** corrigida a condição em `Fx.qsFilter` (removido `all.indexOf("EMPTY") < 0`) e `Fx.qsIsMain` + `Fx.qsForceShow`. Confirmado via `uiautomator dump` na Foto traseira e frontal (`Ir para Configurações`).
  - **Gravação Simultânea — troca de ação dos botões:**
    - Botão de girar (`m8/s0.smali` -> `Fx.simulSwitchIntercept()`) mantém o ícone original de setas e passa a abrir o seletor de lentes (`Fx.dualBlockLens`).
    - Botão antigo de seleção de lentes (`fd/k.smali:512` -> `Fx.dualSwapBtn`) passa a inverter posição Cam 1 ↔ Cam 2 (`isDualRear()` troca `pA <-> pB` e reabre; Rear+Front dispara `SWITCH_CAMERA` nativo).
  - **Gravação Simultânea — restauração do blur nativo no momento exato do giro:** `Fx.simulBlurStart` voltou a usar `PreviewAnimationLayerView.v(PREVIEW_CHANGE)` (sem overlay cinza) e agora só dispara dentro de `simulResizeUi` quando `mode >= 0 && rotChanged` no bloco de redimensionamento (`!same`), nunca em `mode < 0` (saída do modo).
  - **Câmera frontal — WB manual (`Fx.wbReq`):** intercepta `samsung.android.control.colorTemperature` / `android.control.awbMode` na câmera `"1"` e aplica `CONTROL_AWB_MODE=0`, `COLOR_CORRECTION_MODE=0` e `COLOR_CORRECTION_GAINS` (`RggbChannelVector`). *(Aguarda validação visual com o slider no aparelho.)*
  - **Câmera frontal — RAW (`PICTURE_FORMAT_INDICATOR_MENU`):** adicionado na barra superior da frontal e liberado em `gd/i.smali:R(I)Z`. Teste na `a20i` provou que forçar `Caps.plain` (`sessão padrão`) na `camera 1` causa `CONNECTING -> SHUTDOWN` no HAL da Samsung; `Caps.smali` foi revertido (`Caps.smali.antes_front_raw.smali`) e a foto frontal em `modo 2` continua salvando apenas `.jpg` (limitação do HAL da câmera frontal no modo Foto).
  - **Câmera frontal 9 MP vs 12 MP:** confirmado no `logcat` da `camera 1` (`4000x3000` = 12 MP vs `3392x2544` = ~8,6 MP / 9 MP) devido à alternância automática de ângulo de selfie (1 pessoa ↔ grupo).
- **Verificado no aparelho:** `adb install -r` com sucesso, abertura sem `FATAL EXCEPTION` ou `VerifyError`; engrenagem, WB e RAW visíveis na barra superior frontal via `uiautomator dump`.
- **Não testado ainda após a `a20j`:** giro/saída da Gravação Simultânea, toque no `switch_camera_button` com `m8/s0.smali`, e efeito visual do `Fx.wbReq` na frontal.

---

## v0.13-simul-a20d — 20/12/2026 18:31 *(INSTALADO — aguardando validação visual/toque)*
- **APK:** `04_apks_e_chave/camera_ultra_simul_a20d.apk` (= `camera_ultra_atual_instalado.apk`).
- **Fonte alterado:** `02_codigo_fonte/jv/cam/src/br/clone/Fx.java`.
- **Chaves:** `debug.clone.hideqsbtn` (padrão `1`).
- **Mudanças aplicadas:**
  - **WB nas selfies (`Fx.qsFilter` + `qsForceShow`):** quando `Caps.appMode == 0` e a lista é da câmera frontal (`FRONT_FLASH_MENU`), adiciona `BACK_PHOTO_WHITE_BALANCE_MENU` (`WB`) na barra superior.
  - **Engrenagem de configurações na barra superior (`Fx.qsFilter` + `qsForceShow`):** adiciona `LAUNCH_SETTING_ACTIVITY` no início da barra superior nos modos Foto (`0`) e Gravação Simultânea (`42`).
  - **Remoção garantida do botão/círculo expansível inferior (`Fx.qsPres`):** oculta `quick_setting_list_area` imediatamente e também após `120 ms` (depois do `QuickSettingView` atualizar).
  - **Volta `paisagem → retrato` sem atraso (`Fx.simulResizeUi`):** removido `displayPortrait &&` da leitura do acelerômetro.
- **Verificado no aparelho:** `adb install -r` com sucesso, sem `FATAL EXCEPTION` ou `VerifyError`.

---

## v0.13-simul-a20c — 20/12/2026 18:27 *(substituída pela a20d antes de testes do usuário)*
- **APK:** `04_apks_e_chave/camera_ultra_simul_a20c.apk` (= `camera_ultra_atual_instalado.apk`).
- **Fonte alterado:** `02_codigo_fonte/jv/cam/src/br/clone/Fx.java`.
- **Chave:** `debug.clone.hideqsbtn` (padrão `1`; `0` restaura).
- **Mudanças aplicadas:**
  - **Remoção do menu expansível inferior no modo Foto e Simultânea (`Fx.qsPres` + `simulBtnHook`):** oculta `br.camera.ultra:id/quick_setting_list_area` (`GONE`) quando `Caps.appMode == 0 || Caps.appMode == 42` e restaura (`VISIBLE`) nos demais modos.
  - **Volta `paisagem → retrato` sem atraso (`Fx.simulResizeUi`):** removido `displayPortrait &&` da leitura do acelerômetro para que `portrait` volte a `true` imediatamente ao inclinar o aparelho de volta para vertical, sem esperar `Display.getRotation()` do sistema.
- **Verificado no aparelho:** `adb install -r` com sucesso, sem `FATAL EXCEPTION` ou `VerifyError`.
- **Não testado ainda pelo usuário:** giro de volta `paisagem → retrato` na Gravação Simultânea.

---

## v0.13-simul-a20b — 20/12/2026 18:23 *(ida vertical→horizontal perfeita; volta atrasada por displayPortrait && acc)*
- **APK:** `04_apks_e_chave/camera_ultra_simul_a20b.apk` (= `camera_ultra_atual_instalado.apk`).
- **Fonte alterado:** `02_codigo_fonte/jv/cam/src/br/clone/Fx.java`.
- **Mudanças aplicadas:**
  - **Ajuste instantâneo atrás do blur (`Fx.simulResizeUi`):** removido o `postDelayed` de `100 ms`; `simulBlurStart` inicia primeiro e o `setLayoutParams` executa imediatamente na mesma chamada.
  - **Acelerômetro mais responsivo (`Fx.simulAccelInit`):** trocado `SENSOR_DELAY_UI` para `SENSOR_DELAY_GAME`.
- **Verificado no aparelho:** `adb install -r` com sucesso, sem `FATAL EXCEPTION` ou `VerifyError`.
- **Não testado ainda:** giro físico na Gravação Simultânea.

---

## v0.13-simul-a20a — 20/12/2026 18:20 *(INSTALADO — aguardando teste de rotação só com blur e ausência do círculo cinza)*
- **APK:** `04_apks_e_chave/camera_ultra_simul_a20a.apk` (= `camera_ultra_atual_instalado.apk`).
- **Fonte alterado:** `02_codigo_fonte/jv/cam/src/br/clone/Fx.java`.
- **Mudanças aplicadas:**
  - **Só o blur na rotação (`Fx.simulResizeUi`):** removido o `ValueAnimator` (`simulAnim`) que conflitava com o `PREVIEW_CHANGE`; agora o `LayoutParams` muda direto em um passo atrás do blur de `700 ms`.
  - **Remoção do círculo cinza (`Fx.simulSetVisById`):** identificado via `uiautomator dump` como `br.camera.ultra:id/quick_setting_list_background` (`128x128`); ocultado (`GONE`) no modo 42 e restaurado (`VISIBLE`) ao sair.
- **Verificado no aparelho:** `adb install -r` com sucesso, sem `FATAL EXCEPTION` ou `VerifyError`.
- **Não testado ainda:** rotação ida/volta e ausência visual do círculo cinza.

---

## v0.13-simul-a19z — 20/12/2026 18:16 *(INSTALADO — aguardando teste na paisagem e remoção do círculo cinza)*
- **APK:** `04_apks_e_chave/camera_ultra_simul_a19z.apk` (= `camera_ultra_atual_instalado.apk`).
- **Fonte alterado:** `02_codigo_fonte/jv/cam/src/br/clone/Fx.java`.
- **Chave:** `debug.clone.simulbuf` (padrão agora `0` — antes `1`).
- **Mudanças aplicadas:**
  - **Correção da paisagem cortada em 1/4 (`Fx.simulResizeUi`):** no print `s_rot.png`, `setFixedSize(1920, 2160)` em paisagem cortava a prévia do `SecMultiProcessor` para apenas 1 lente no canto inferior esquerdo. Desativada a troca do buffer (`debug.clone.simulbuf = 0` por padrão), mantendo `1920x1080` também na horizontal.
  - **Círculo cinza residual (`Fx.simulHideDesc`):** ampliado o limite do `ViewGroup` pai de `< 300 px` para `< 500 px` (com `getChildCount() <= 2`), pois em `1440w` (`density ~3.5-4x`) o contêiner circular passa de `300 px`.
- **Verificado no aparelho:** `adb install -r` com sucesso, sem `FATAL EXCEPTION` ou `VerifyError`.
- **Não testado ainda:** prévia na horizontal com `simulbuf=0` e ausência do círculo cinza.

---

## v0.13-simul-a19y — 20/12/2026 18:13 *(paisagem cortada em 1/4 por setFixedSize 1920x2160; círculo cinza ainda visível)*
- **APK:** `04_apks_e_chave/camera_ultra_simul_a19y.apk` (= `camera_ultra_atual_instalado.apk`).
- **Fonte alterado:** `02_codigo_fonte/jv/cam/src/br/clone/Fx.java`.
- **Chaves:** `debug.clone.stabblurms` (padrão `700` ms) e `debug.clone.simulblurms` (padrão `700` ms).
- **Mudanças aplicadas:**
  - **Blur mais longo na estabilização (`Fx.smoothReopen`):** aumentada a espera antes de `pal.n()` de `350 ms` para `700 ms`, evitando que o blur feche antes da câmera concluir a reabertura no modo Vídeo.
  - **Duração mínima do blur na rotação (`Fx.simulBlurStart` / `simulBlurMaybeEnd`):** garante pelo menos `700 ms` de blur mesmo quando `simulAnim` termina em `280 ms` (ex.: retrato sem `useBuf`), fechando só após `simulAnim` + `simulOutResend` + tempo mínimo.
  - **Proteção na saída do modo (`Fx.simulResizeUi`):** não chama `simulDiag()` quando `mode < 0`, evitando acesso nativo a `SecMultiProcessor` já liberado (`2.0342308E26` / possível crash nativo ao sair do modo).
- **Verificado no aparelho:** `adb install -r` com sucesso, sem `FATAL EXCEPTION` ou `VerifyError`.
- **Não testado ainda:** troca de estabilização no Vídeo, rotação na Simultânea e saída do modo.

---

## v0.13-simul-a19x — 20/12/2026 18:09 *(blur de estabilização/rotação curto demais; possível crash nativo em simulDiag ao sair)*
- **APK:** `04_apks_e_chave/camera_ultra_simul_a19x.apk` (= `camera_ultra_atual_instalado.apk`).
- **Fonte alterado:** `02_codigo_fonte/jv/cam/src/br/clone/Fx.java`.
- **Mudanças aplicadas:**
  - **Ícone de estabilização no modo Vídeo (`Fx.compSel`):** ao selecionar Desligado/Suave/Super/Trava no painel do modo Vídeo, sincroniza `CLONE_STAB` e chama `qsUpdate("CLONE_STAB_MENU", v, v != 0)` e `qsUpdate("CLONE_STAB_FMENU", v, v != 0)` para atualizar imediatamente o ícone (cortado ↔ amarelo).
  - **Sem reenvio/animação redundante (`Fx.simulResizeUi`):** quando `fw0 == fw1 && fh0 == fh1 && fl0 == fl1 && ft0 == ft1`, pula `simulAnim` e `simulOutResend` (e só chama `simulOutResend` quando `useBuf` é verdadeiro), evitando reenvio atrasado depois que o blur já fechou.
- **Verificado no aparelho:** `adb install -r` com sucesso, sem `FATAL EXCEPTION` ou `VerifyError`.
- **Não testado ainda:** alternância visual do ícone no modo Vídeo e rotação ida/volta na Gravação Simultânea.

---

## v0.13-simul-a19w — 20/12/2026 18:06 *(blur fechava antes de reenvio redundante em retrato)*
- **APK:** `04_apks_e_chave/camera_ultra_simul_a19w.apk` (= `camera_ultra_atual_instalado.apk`).
- **Fonte alterado:** `02_codigo_fonte/jv/cam/src/br/clone/Fx.java`.
- **Mudanças aplicadas:**
  - **Ordem garantida do blur de rotação (`simulBlurStart` / `simulBlurMaybeEnd`):**
    1. Ao detectar `rotChanged`, chama `simulBlurStart(a)` **antes** de qualquer alteração de layout/buffer e agenda o `simulResizeUi` para `100 ms` depois (garantindo que o `PREVIEW_CHANGE` já esteja na tela antes do redimensionamento iniciar).
    2. Rastreia `simulAnimBusy` (`AnimatorListenerAdapter` em `simulAnim`) e `simulOutPending` (limpo 80 ms após `setOutputSurface` concluir em `simulOutResend`). O blur só fecha (`pal.n()`) quando **ambos** terminam (com timeout máximo de segurança de `1500 ms`).
    3. Em giros rápidos consecutivos, o blur permanece ativo sem re-disparar e o timeout é estendido até a última animação finalizar.
- **Verificado no aparelho:** `adb install -r` com sucesso, sem `FATAL EXCEPTION` ou `VerifyError`.
- **Não testado ainda:** giro rápido ida/volta na Gravação Simultânea.

---

## v0.13-simul-a19v — 20/12/2026 18:02 *(INSTALADO — aguardando teste de rotação rápida e retorno 4:3)*
- **APK:** `04_apks_e_chave/camera_ultra_simul_a19v.apk` (= `camera_ultra_atual_instalado.apk`).
- **Fonte alterado:** `02_codigo_fonte/jv/cam/src/br/clone/Fx.java`.
- **Mudanças aplicadas:**
  - **Saída para Foto 4:3 (`mode < 0`):** movido o bloco `if (mode < 0)` para fora de `if (simulSv != best || simulSvOrig == null || (mode >= 0 && appChanged))` (antes nunca entrava quando `mode == -1`, sobrescrevendo `1440x1920` com `1440x2560`).
  - **Proteção contra corrupção de `simulSvOrig` durante `ValueAnimator` (`animBusy`):** se `simulAnim.isRunning()`, não trata o tamanho intermediário como `appChanged` (antes sobrescrevia `simulSvOrig` com `1469x1440` no meio da animação).
  - **Orientação com `rot=1/3`:** quando `!displayPortrait`, usa `displayPortrait` (`false`) sem deixar o acelerômetro atrasado forçar "retrato rot=1".
  - **Corrida de `simulOutResend` (`simulOutGen`):** cada chamada incrementa `simulOutGen`; threads antigas abortam após o `sleep` se já houver chamada mais nova.
- **Verificado no aparelho:** `adb install -r` com sucesso, sem `FATAL EXCEPTION` ou `VerifyError`.
- **Não testado ainda:** giro rápido ida/volta na horizontal e entrada/saída rápida para Foto 4:3.

---

## v0.13-simul-a19u — 20/12/2026 17:57 *(blur 750 ms ok; quebra na horizontal ao girar/voltar rápido e Foto 9:16 ao sair)*
- **APK:** `04_apks_e_chave/camera_ultra_simul_a19u.apk` (= `camera_ultra_atual_instalado.apk`).
- **Fonte alterado:** `02_codigo_fonte/jv/cam/src/br/clone/Fx.java`.
- **Chave:** `debug.clone.simulblurms` (padrão `750` ms).
- **Mudanças aplicadas:**
  - **Blur de rotação em tela cheia por 750 ms (`Fx.simulBlur`):** expandido o `Rect` do `PREVIEW_CHANGE` para toda a `DecorView` (`0, 0, W, H`), aumentado o tempo para `750 ms` (cobrindo o `ValueAnimator` de 280 ms + `simulOutResend` de 350 ms em segundo plano) e cancelando callbacks pendentes se houver giro rápido consecutivo.
  - **Remoção do círculo cinza residual (`Fx.simulHideDesc`):** além da view com `contentDescription="Controles rápidos"`, oculta também o `ViewGroup` pai quando for pequeno (`< 300 px`), removendo o fundo circular cinza vazio.
- **Verificado no aparelho:** `adb install -r` com sucesso, sem `FATAL EXCEPTION` ou `VerifyError`.
- **Não testado ainda pelo agente:** captura visual do círculo removido e giro físico com o blur de 750 ms.

---

## v0.13-simul-a19t — 20/12/2026 17:52 *(Modo Foto 4:3 ok; glitch na rotação por blur curto/parcial)*
- **APK:** `04_apks_e_chave/camera_ultra_simul_a19t.apk` (= `camera_ultra_atual_instalado.apk`).
- **Fonte alterado:** `02_codigo_fonte/jv/cam/src/br/clone/Fx.java`.
- **Mudanças aplicadas:**
  - **Fechamento do blur de rotação (`Fx.simulBlur`):** após iniciar `PreviewAnimationLayerView.v(PREVIEW_CHANGE, ...)`, agenda `pal.n()` (`hidePreviewAnimation`) em 350 ms para encerrar o blur suavemente (antes o blur ficava travado na tela porque `simulBlur` não reiniciava a câmera).
  - **Retorno ao modo Foto 4:3 (`Fx.simulResizeUi`):** quando `mode < 0` (saindo da Gravação Simultânea), `appChanged` agora também compara `best.getWidth() != simulSvSet[0] || best.getHeight() != simulSvSet[1]`. Se o app já redimensionou a `SurfaceView` para 4:3 (`1440x1920`), apenas restaura o buffer e retorna sem sobrescrever para `1440x2560` (9:16).
- **Verificado no aparelho:** `adb install -r` com sucesso, sem `FATAL EXCEPTION` ou `VerifyError`.
- **Não testado ainda:** giro físico na Gravação Simultânea e saída para o modo Foto 4:3.

---

## v0.13-simul-a19s — 20/12/2026 17:48 *(blur de rotação travou aberto; Foto ficou 9:16 ao sair)*
- **APK:** `04_apks_e_chave/camera_ultra_simul_a19s.apk` (= `camera_ultra_atual_instalado.apk`).
- **Fonte alterado:** `02_codigo_fonte/jv/cam/src/br/clone/Fx.java`.
- **Mudanças aplicadas:**
  - **Correção da rotação horizontal (`Fx.simulResizeUi` / `simulAccelInit`):** a Activity da câmera é travada em retrato (`displayPortrait` sempre `true`), então `disagree` (`portrait != displayPortrait`) ficava `true` o tempo todo na horizontal e fazia `simulResizeUi` dar `return` antecipado sem nunca aplicar a geometria de paisagem (deixando o vídeo esticado). Removido o bloqueio `disagree`; agora `rotChanged` dispara `simulBlur` e segue para a animação/redimensionamento, além de acionar `simulResize` imediatamente no `onSensorChanged` do acelerômetro.
- **Nota sobre LOG + Gravação Dupla (`a19r`):** confirmado pelo usuário que os vídeos já aparecem como LOG na Galeria para colorização. Como o MP4/Galeria usa um único `RecordingMode` (`26` = LOG vs `34` = Gravação Dupla), é um ou outro; com LOG ativo, grava `26` para liberar colorização.
- **Verificado no aparelho:** aguardando resultado do `adb install -r` e teste físico de rotação.

---

## v0.13-simul-a19r — 20/12/2026 17:41 *(LOG na Galeria confirmado pelo usuário; rotação horizontal falhou)*
- **APK:** `04_apks_e_chave/camera_ultra_simul_a19r.apk` (= `camera_ultra_atual_instalado.apk`).
- **Fontes alteradas:** `02_codigo_fonte/jv/cam/src/br/clone/Fx.java`, `smali_classes2/d9/f.smali`, `smali_classes2/d9/v.smali`.
- **Backups smali:** `02_codigo_fonte/smali_patches/d9_f.smali.antes_simul_logmeta.smali`, `02_codigo_fonte/smali_patches/d9_v.smali.antes_simul_logmeta.smali`.
- **Mudanças aplicadas (inclui a19q):**
  - **Metadados LOG na gravação (`RecordingMode = 26` / `0x1a`):** em `d9/v.smali` (antes de `if-eqz v16` que forçava `0x22` = 34 Dual Recording) e em `d9/f.smali` (`:goto_7`), quando `Fx.simulLogOn()` é verdadeiro no modo 42, força `Ld9/i;->m = 0x1a` (26 = Vídeo LOG) para o `MediaRecorder.semSetRecordingMode(26)` gravar os metadados LOG reconhecidos pela Galeria para colorização.
  - **Animação de rotação (`Fx.simulBlur`):** removido o esticamento para `-1 x -1` em tela toda; durante `rotChanged` dispara o blur `PREVIEW_CHANGE` via `PreviewAnimationLayerManager.v` contido apenas no retângulo atual da prévia (`best.getLocationInWindow` + `width/height`).
- **Verificado no aparelho:** `adb install -r` com sucesso, sem `FATAL EXCEPTION` ou `VerifyError`.
- **Não testado ainda (usuário estava em outro app):** gravação real em LOG na Gravação Simultânea para confirmar colorização na Galeria e animação de rotação.

---

## v0.13-simul-a19p — 20/12/2026 17:33 *(INSTALADO — LOG e STAB verificados; rotação pendente de teste físico)*
- **APK:** `04_apks_e_chave/camera_ultra_simul_a19p.apk` (= `camera_ultra_atual_instalado.apk`).
- **Fontes alteradas:** `02_codigo_fonte/jv/cam/src/br/clone/Fx.java`, `smali_classes2/a9/k.smali`, `smali_classes2/s9/v.smali`.
- **Backup smali:** `02_codigo_fonte/smali_patches/a9_k.smali.antes_simul_log.smali`.
- **Mudanças aplicadas:**
  - **Ativação real do LOG (`recording_dr_mode=log10`):**
    - Em `a9/k.smali` (`z()Z`), quando `camera.q.c.B(facing)` retorna `false` no modo 42, consulta `Fx.simulLogOn()` (`LOG_VIDEO_INDICATOR == 1` no modo 42) para habilitar `Lw8/j.LOG` (`MODE_LOG10`).
    - Em `Fx.stab`, o toque em `LOG_VIDEO_INDICATOR_MENU` no modo 42 alterna `LOG_VIDEO_INDICATOR`, zera `HLG_INDICATOR` quando LOG liga (mutuamente exclusivos em `x8/r.smali`), garante `LOG_VIDEO = 1`, atualiza os ícones via `qsUpdate` (`s9/v.D`) e chama `reopenSmooth`.
  - **Botão Estabilização OFF/ON (`CLONE_STAB_FMENU`):** `Fx.qsPres` guarda a referência do `QuickSettingPresenter` (`s9/v.h`) e `qsUpdate` chama `s9/v.D(...)` para alternar visualmente o ícone entre cortado (`OFF`) e amarelo (`ON`).
  - **Animação de rotação (`Fx.simulResizeUi`):** durante `disagree || rotChanged` estica a prévia para 9:16 completo (`-1 x -1`) e depois anima de `W x H` (corrigido `fw0`/`fh0` quando `lp.width <= 0`, que antes animava a partir de `-1`) para o tamanho adaptado.
- **Verificado no S25 Ultra:**
  - `adb install -r`: sucesso, sem `FATAL EXCEPTION` ou `VerifyError` no `logcat`.
  - Estabilização: toque alternou `CLONE_STAB=0` (`sw-vdis=false`) com ícone cortado na captura de tela (`s5.png`).
  - LOG: toque em `LOG` definiu `HLG_INDICATOR=0`, `LOG_VIDEO=1`, `LOG_VIDEO_INDICATOR=1` e `SessionConfig`/`Unihal` recebeu `recording_dr_mode=log10`.
- **Não testado pelo agente:** giro físico do aparelho na Gravação Simultânea para validar a animação 9:16 → normal → adaptado e gravação real em LOG.

---

## v0.13-simul-a19o — 20/12/2026 17:20 *(INSTALADO E VERIFICADO NO S25 ULTRA)*
- **APK:** `04_apks_e_chave/camera_ultra_simul_a19o.apk` (= `camera_ultra_atual_instalado.apk`).
- **Fontes alteradas:** `02_codigo_fonte/jv/cam/src/br/clone/Fx.java`, `smali_classes2/s9/v.smali`, `smali_classes2/vc/r.smali`, `03_scripts_build/build_agy.ps1` (empacotamento `cls.jar` para evitar erro de linha de comando longa no `d8.bat`).
- **Backups smali:** `02_codigo_fonte/smali_patches/s9_v.smali.antes_simul_qs.smali`, `02_codigo_fonte/smali_patches/vc_r.smali.antes_simul_qs.smali`.
- **Chave:** `debug.clone.simul` (padrão `1`; `0` desliga).
- **Mudanças aplicadas:**
  - **Estabilização só Desligado/Suave (`CLONE_STAB_FMENU`):** `Fx.SIMUL_VIDEO_ADD` trocou `CLONE_STAB_MENU` por `CLONE_STAB_FMENU` (que tem apenas `CLONE_STAB_FOFF` e `CLONE_STAB_FDIG`, alternando em 1 toque sem abrir Super Estável / Trava de Horizonte) e agora sincroniza `CLONE_STAB` com `VIDEO_STABILISATION`.
  - **Exposição (`EXPOSURE_VALUE_MENU`) visível na barra:** adicionado `EXPOSURE_VALUE_MENU` em `Fx.SIMUL_VIDEO_ADD`, criado `Fx.qsForceShow(j0)` e gancho em `s9/v.smali` (ramos MAIN e INDICATOR) para não ocultar o ícone quando `EXPOSURE_VALUE == 0` no modo 42.
  - **Lanterna (`BACK_TORCH`) e LOG (`LOG_VIDEO_INDICATOR`) habilitados:** `DimController` (`vc/r.smali` método `d`) agora retorna antes de esmaecer quando `Fx.allowInSimul(f0)` é verdadeiro no modo 42.
- **Verificado no S25 Ultra:**
  - `adb install -r`: sucesso, sem `FATAL EXCEPTION` ou `VerifyError` no `logcat`.
  - Captura de tela no modo 42 (`GRAVAÇÃO SIMULTÂNEA`): barra superior exibe `UHD 30`, `±0.0`, `HDR`, Lanterna (`BACK_TORCH_MENU`), Estabilização (`CLONE_STAB_FMENU`) e `LOG` (`LOG_VIDEO_INDICATOR_MENU`), todos habilitados (não esmaecidos).
  - Toques testados no `logcat`: `BACK_TORCH_MENU` (`ON`/`AUTO`/`OFF`), `LOG_VIDEO_INDICATOR_MENU` (toggle), `CLONE_STAB_FMENU` (`CLONE_STAB=0` ↔ `1`), `EXPOSURE_VALUE_MENU` (abriu `exposure_value_slider` visível).
  - **Não testado nesta rodada:** gravação real de vídeo com LOG/Lanterna/EV ativos e rotação física do aparelho durante a gravação.

---

## v0.13-simul-a19n — 20/12/2026 17:00 *(INSTALADO — NAO VERIFICADO NA TELA PELO AGENTE; APK atual instalado)*
- **APK:** `04_apks_e_chave/camera_ultra_simul_a19n.apk` (= `camera_ultra_atual_instalado.apk`).
- **Fonte:** `02_codigo_fonte/jv/cam/src/br/clone/Fx.java`.
- **Correcoes sobre a a19m:**
  - A resolucao da Gravacao Simultanea (`DUAL_RECORDING_V2_RESOLUTION_MENU`) tinha sido removida por um filtro `DUAL_RECORDING*` em `Fx.qsFilter`. Filtro retirado. Log antes: `tirados: DUAL_RECORDING_V2_RESOLUTION_MENU`.
  - `Fx.qsFilter` na Simultanea passou a usar a propria lista do modo e acrescentar por nome os controles do video (`Fx.simulVideoControls`, `SIMUL_VIDEO_ADD`): `BACK_TORCH_MENU`, `CLONE_STAB_MENU`, `LOG_VIDEO_INDICATOR_MENU`, `HLG_INDICATOR_MENU`. Antes dependia de a lista do video ter sido aberta antes no mesmo processo (`qsVideoBar`), que foi removida.
  - Diagnostico `Fx.diagState` (chave `debug.clone.diag`, padrao 1): registra por modo cada controle da barra com seu `f0` e o valor lido do estado (`sget`). Log: `CloneFix: diag: modo <n> <CONTROLE> f0=<F0> valor=<v>`.
- **Achados do diagnostico (modo 42, 16:57):** `DUAL_RECORDING_V2_RESOLUTION_MENU` -> `CAMCORDER_DUAL_RECORDING_RESOLUTION` = 40; `DUAL_RECORDING_V2_SAVE_OPTION_MENU` -> `MULTI_RECORDING_SAVE_OPTION` = 1; `HLG_INDICATOR_MENU` -> `HLG_INDICATOR` = 1. O estado (`stRef`, metodos `d(f0)` e `V(valor,f0)`) e unico e compartilhado entre os modos. Nenhum log de modo 1 (video) apareceu: o video nao passou por `qsFilter` nessa sessao.
- **Observado pelo usuario antes desta versao (16:57):** so ficou HDR; EV nao aparece; flash aparece mas nao clica; log aparece mas nao habilita; estabilizacao mostra Super e Trava (deveriam sair; deve ficar so Desligado e Suave); resolucao sumiu.
- **Pendente:**
  1. Confirmar na tela: resolucao, EV, flash, log e estabilizacao apos esta versao.
  2. Ligar a Simultanea ao estado do video: EV (`EXPOSURE_VALUE`), flash (`BACK_FLASH`/torch), LOG e estabilizacao (`CLONE_STAB`) usando os `f0` do diagnostico.
  3. Estabilizacao: limitar a Desligado/Suave no modo 42.
  4. Animacao de rotacao: esticar a previa para 9:16 cheia, voltar ao tamanho normal, depois adaptar o formato. O blur nativo `PREVIEW_CHANGE` ainda nao foi usado.
- **Como ler o estado no aparelho:** `adb logcat -d -s CloneFix | findstr "diag:"`. Chaves: `debug.clone.simul` (0 desliga o modo), `debug.clone.simulanim` (ms da animacao), `debug.clone.diag` (0 desliga o diagnostico).
- **Nota:** o `publicar.ps1` de 16:49 fez um commit local `8cde121` no repo do site e o push falhou (erro 403). Nada foi publicado. Mantido como esta, a pedido.

## v0.13-simul-a19m — 20/12/2026 16:48 *(INSTALADO — NAO VERIFICADO NA TELA; APK atual instalado)*
- **APK:** `04_apks_e_chave/camera_ultra_simul_a19m.apk` (= `camera_ultra_atual_instalado.apk`).
- **Fonte:** `02_codigo_fonte/jv/cam/src/br/clone/Fx.java` (inclui as mudancas de a19e a19k feitas pelo outro agente, sem alterar a logica deles, mais as abaixo).
- **Alteracoes desta versao:**
  - Barra inferior de controles desligada na Gravacao Simultanea (`Fx.qsItems` nao filtra mais os itens do modo; icone "Controles rapidos" escondido por `Fx.simulHideDesc` no laco de 700 ms).
  - Barra superior: itens do modo video (lanterna, estabilizacao, LOG, HLG) incluidos quando existem na lista do video (`Fx.qsVideoItems`, `Fx.qsVideoBar`). Chave para desligar: `debug.clone.simul=0`.
  - Botao "Gravar como arquivo unico/separado" escondido (`SIMUL_BAR`); arquivos separados forcados a cada atualizacao (`simulEnsure(DUAL_RECORDING_V2_SAVE_OPTION_MULTI_FILE)`).
  - Restauracao ao sair do modo: tamanho e margem originais aplicados de forma imediata, sem animacao.
  - Rotacao: mudanca de tamanho da previa animada (ValueAnimator, `debug.clone.simulanim`, padrao 280 ms). Efeito NAO verificado.
  - Overlay cinza de rotacao (a19k) removido.
  - Restaurado o botao "Gravacao Dupla" na barra do video (`simulvideo` em OFF_CMD), que a a19l tinha liberado sem querer.
- **Verificacao:** compilado e instalado (16:48). **Nao verificado na tela** pelo agente. Observado pelo usuario antes desta versao: lanterna/estabilizacao/LOG aparecem mas nao respondem; estabilizacao mostra Super e Trava (deveriam sair); flash desabilitado; resolucao e EV sumiram (EV nao aparece); modo foto ficou com preview diferente depois de sair do modo (hipotese: restauracao da previa, corrigida nesta versao).
- **Pendente:** (1) ler o estado do video e ligar a Gravacao Simultanea a ele (log, flash, EV, resolucao); (2) limitar estabilizacao a Desligado/Suave; (3) animacao de rotacao: esticar a previa para 9:16 cheio, voltar ao tamanho normal e so entao adaptar o formato (blur nativo PREVIEW_CHANGE ainda nao usado).
- **Chaves:** `debug.clone.simulanim` (duracao da animacao, ms); `debug.clone.simul` (0 desliga o modo).

## v0.13-simul-a19d — 20/12/2026 15:00 *(PAISAGEM VERIFICADA; RETRATO NÃO VERIFICADO — APK atual instalado)*
- **APK:** `04_apks_e_chave/camera_ultra_simul_a19d.apk` (= `camera_ultra_atual_instalado.apk`).
- **Problema (relato do usuário 14:43):** a prévia ainda parecia esticada. O usuário também lembrou que a tela gira com o celular.
- **Causa medida (dumpsys SurfaceFlinger):**
  - O compositor (`SecMultiProcessor`) desenha num buffer fixo de 1920x1080 e divide ESSE buffer ao meio.
  - Em retrato, o SurfaceFlinger gira o buffer 90°; em paisagem, usa sem girar (a Activity gira: `ROTATION_90`, tela 3120x1440).
  - O a19b/a19c mudava só o tamanho da view, e só pensava em retrato. Em paisagem, o buffer 9:16 ou 16:9 era espremido numa área de outra proporção.
- **Correção (`Fx.simulResizeUi`):** dentro do buffer, cada quadro é sempre 16:9 deitado. Por isso:
  - **Buffer:** divisão 2 = 1920x2160 (metades empilhadas no buffer); divisão 0 = 3840x1080 (metades lado a lado). Muda via `SurfaceHolder.setFixedSize`.
  - **View:** mesma proporção do buffer na tela. Em retrato a altura e a largura trocam (1440x1280 / 720x2560); em paisagem ficam 1280x1440 / 2560x720. A view fica centralizada na área original.
  - **Reenvio da saída:** o compositor só lê o tamanho do buffer quando recebe a superfície de saída. Um hook em `SecMultiProcessor.setOutputSurface(Surface,I)` guarda a superfície e o tipo (`Fx.simulOut`), e `simulOutResend` reenvia 350 ms depois da troca. O log nativo confirma: `setPreviewSize : 3840, 1080` e `1920, 2160`.
  - **Giro da tela:** o laço de 700 ms reaplica quando a tela gira ou quando o app refaz a prévia.
  - **Ao sair do modo:** a view e o buffer voltam ao original, e a saída é reenviada.
  - **Chaves:** `debug.clone.simulbuf`, `debug.clone.simulreout`, `debug.clone.simulreoutms`.
- **Regra do usuário atendida:** a divisão 2 (padrão) mostra os quadros 9:16 lado a lado em retrato e os 16:9 um em cima do outro em paisagem. O botão troca para a outra divisão.
- **Verificado em paisagem (14:57–14:59):**
  - prints reduzidos (apagados): as duas lentes com o quadro 16:9 inteiro, proporção natural, nas duas divisões;
  - gravação gerou `20261220_HORA_A.mp4` / `_B.mp4`;
  - sem FATAL/SIGSEGV.
- **Smali:** `SecMultiProcessor.smali` (cópia em `02_codigo_fonte/smali_patches/smali_simul/`).
- **NÃO verificado:** retrato (a tela só gira com o aparelho fisicamente) e o giro com o modo aberto.
## v0.13-simul-a19c — 20/12/2026 14:42 *(VERIFICADO NO APARELHO — APK atual instalado)*
- **APK:** `04_apks_e_chave/camera_ultra_simul_a19c.apk` (= `camera_ultra_atual_instalado.apk`).
- **Ícone do botão "Alternar divisão" (`Fx.SplitIcon`):** o ícone de trocar câmera foi trocado por um desenhado no código. É um quadro arredondado com a linha da divisão que o toque vai aplicar: linha vertical = lado a lado, linha horizontal = empilhada. Fica dentro de um círculo escuro, como os outros botões. Desliga com `debug.clone.simulicon=0`.
- **Pedido do usuário (14:38): o ícone estava grande e demorava para mudar.**
  - O tamanho foi reduzido para cerca de 1/3 do botão.
  - O ícone agora muda no próprio toque (`simulToggle`), sem esperar a checagem de 0,7 s.
  - Verificado: o print 0,3 s após o toque já mostra o ícone novo.
- **Volta da prévia ao sair do modo:** verificado às 14:34 (log `previa SurfaceView ... -> original`, print do modo Vídeo em tela cheia e normal).
  - Proteção extra: só desfaz o tamanho se o app não tiver mudado a prévia por conta própria.
- **Verificado no S25 Ultra (14:41):**
  - log `icone de divisao aplicado em AppCompatImageButton`;
  - `botao -> divisao lado a lado`;
  - prints recortados (apagados) dos dois ícones;
  - sem FATAL/VerifyError.
## v0.13-simul-a19b — 20/12/2026 14:31 *(VERIFICADO NO APARELHO — APK atual instalado)*
- **APK:** `04_apks_e_chave/camera_ultra_simul_a19b.apk` (= `camera_ultra_atual_instalado.apk`).
- **Problema do a19:** as metades apareciam esticadas. A margem de `setPaddingOfSplitPreview` só encolhe a área de desenho; o recorte da imagem continua calculado para a metade inteira (720x2560 no lado a lado), então o quadro era espremido.
- **Correção (`Fx.simulResize`, Java):** a própria janela de prévia (a `SurfaceView` 1440x2560 onde o `SecMultiProcessor` desenha, pai `FrameLayout`) muda de tamanho e fica centralizada: **lado a lado = 1440x1280** (cada metade 720x1280 = 9:16) e **empilhada = 720x2560**. Assim cada metade tem a proporção do quadro e o campo de visão inteiro aparece, sem esticar e sem cortar. A margem do a19 fica desligada quando `debug.clone.simulsize=1` (padrão). Ao sair do modo, a prévia volta ao tamanho original.
- **Verificado no S25 Ultra (14:24–14:31):** log `simul: previa SurfaceView 1440x2560 -> 1440x1280` e `-> 720x2560` ao tocar "Alternar divisão". Prints temporários (apagados): proporções corretas nas duas divisões. Gravação com a prévia redimensionada: `20261220_HORA_A.mp4` e `_B.mp4` gerados normalmente.
- **Observação:** essa gravação ficou ~5 min ligada por engano do teste automático (o toque de parar não pegou), 1,36 GB cada arquivo.
- **Não verificado:** a volta da prévia ao tamanho original ao sair da Gravação Simultânea.
## v0.13-simul-a19 — 20/12/2026 14:20 *(VERIFICADO NO APARELHO — APK atual instalado)*
- **APK:** `04_apks_e_chave/camera_ultra_simul_a19.apk` (= `camera_ultra_atual_instalado.apk`, assinado com clone.jks).
- **Pedido:** unir as duas Gravações Duplas num modo só, "Gravação Simultânea": sem PiP, sem arquivo único (sempre 2 arquivos), só divisão lado a lado/empilhada mostrando os dois quadros inteiros, e sem o botão de Gravação Dupla na barra do Vídeo.
- **Alterações:**
  - **Nome:** `res/values-pt-rBR` e `values-pt-rPT`, `SM_DUAL_RECORDING(_V2)` = "Gravação simultânea" (+ descrição). Backups `strings_values-pt-r*.antes_simul.xml`.
  - **Sem PiP:** gancho `Fx.dualViewMode` antes dos 2 `SecMultiProcessor.changeViewMode` (`p8/r0.smali` e `x8/p.smali`; backups `*.antes_simul.smali`). Pedido de PiP (modo 1) vira divisão; o tipo volta para `DUAL_RECORDING_V2_TYPE_SPLIT` pelo comando do app (`Fx.simulEnsure`).
  - **Quadros inteiros:** gancho `Fx.simulPad` em `SecMultiProcessor.setPaddingOfSplitPreview` (backup `SecMultiProcessor.antes_simul.smali`) + `Fx.simulPadNow` logo depois do `changeViewMode`: margem de 25% (em cima/embaixo no lado a lado; nos lados no empilhado) para cada metade ficar 9:16, sem corte (`debug.clone.simulfit`, `debug.clone.simulpad`).
  - **Lado a lado é o padrão** (pref `clone_simul/orient2` = 2). O botão "Trocar lentes visualizadas" (lugar do trocar câmera) virou "Alternar divisão" (`Fx.simulBtnHook`/`simulToggle`, `debug.clone.simulbtn`).
  - **Barras:** fora `DUAL_RECORDING_V2_SAVE_OPTION_MENU`, `DUAL_RECORDING_V2_TYPE_TOGGLE_MENU`, `DUAL_RECORDING_IN_VIDEO_MODE_MENU` e indicadores (`Fx.SIMUL_BAR`). Na abertura, `DUAL_RECORDING_IN_VIDEO_MODE_OFF` (`OFF_CMD`). Salvamento forçado em `DUAL_RECORDING_V2_SAVE_OPTION_MULTI_FILE`.
  - **Chave geral:** `debug.clone.simul=0` volta ao comportamento do app.
- **Verificado no S25 Ultra (14:10–14:19):** nome "GRAVAÇÃO SIMULTÂNEA" no MAIS e no modo. Opção de salvar e Tipo de exibição fora das barras. Log `DualCamera::setPaddingOfSplitPreview (id:0/1)` com 0,25. Prints temporários (apagados): lado a lado e empilhado com os dois quadros inteiros. Gravação de 6 s gerou `20261220_HORA_A.mp4` e `_B.mp4` (136 MB cada). Botão "Alternar divisão": log `simul: botao -> divisao empilhada`. Sem FATAL/VerifyError.
- **Não feito / limite:** a etiqueta "Gravação dupla" da Galeria vem do próprio app Galeria, a partir das marcas SEF `Dual_Recording_Info` / `Dual_Recording_Group_Id` gravadas no vídeo. Não dá para renomear pelo lado da câmera, só tirar a marca (o que também tira o agrupamento A/B na Galeria). Ícone do botão "Alternar divisão" continua o de trocar lentes.
## v0.12-dualrear-a18c — 20/12/2026 13:57 *(COMPILADO — INSTALAÇÃO PENDENTE)*
- **APK:** `04_apks_e_chave/camera_ultra_dualrear_a18c.apk` (assinado com clone.jks). Mesmo código do a18b, com o botão AF/AE e o foco por lente **desligados por padrão** (`debug.clone.dualsel` passou a valer 0). Com isso a Gravação Dupla volta ao comportamento do a17b: o toque foca e expõe na lente da tela cheia, e o HAL leva a outra lente para a mesma distância.
- **Para religar o experimento:** `adb shell setprop debug.clone.dualsel 1`.

## v0.12-dualrear-a18 / a18b — 20/12/2026 13:48–13:55 *(TESTADO NO APARELHO — FOCO POR LENTE NÃO FUNCIONA NESSE MODO)*
- **Pedido:** cada lente da Gravação Dupla com foco, exposição e trava próprios, escolhendo a lente por um botão de alternar.
- **a18 (`Fx.dualSelApply`, `Fx.dualBtnEnsure`, `Fx.dualSelToggle`):** botão "AF/AE 1x" / "AF/AE 5x (PiP)" sobreposto à tela (decorView, lado direito, 20% da altura; `debug.clone.dualselbtny`). A lente escolhida recebe o que o app pede (toque, cadeado, EV) por `setPhysicalCameraKey`; a outra recebe o último estado salvo dela, com gatilho IDLE.
  - **Observado (teste do usuário, 13:49–13:51):** o botão aparece, alterna e o log registra cada troca (`dual3a: botao -> toque controla agora ...`). Mas a lente **não** escolhida continuou refocando: com a 1x escolhida, a 5x (`p7`) foi para `af=3` e depois `af=4` a cada toque (13:50:56 e 13:51:00). Com a 5x escolhida, a região de AF da 1x (`p5`) seguia o ponto tocado.
- **a18b:** a lente não escolhida passa a ter `AF_MODE=OFF` + `LENS_FOCUS_DISTANCE` = última distância medida (`dualFd`, lida em `dual3aResult`). Na lente principal (pA) isso também vai para a requisição lógica (`debug.clone.dualfreeze`: 1 = só físico, 2 = também lógico, 0 = desliga).
  - **Observado (13:55:51 e 13:55:55, par 1x + 3x, 1x escolhida):** o log mostra `3x congelada em 0.72D`, mas a 3x (`p6`) varreu e travou do mesmo jeito (`af=3` → `af=4`). A região de AF que a 3x informou (`3999,0 1x637`, `366,0 1375x982`) não é a enviada: é a região do toque, convertida pelo próprio HAL.
- **Conclusão:** nesta sessão (1 `CameraDevice("0")` lógico + 2 fluxos físicos) o HAL do S25 Ultra **ignora as chaves físicas de AF** (`AF_MODE`, `AF_TRIGGER`, `AF_REGIONS`) e aplica o AF da requisição lógica nas duas lentes. A exposição automática já é calculada separadamente por lente (ISO diferente em cada uma), mas o toque e o cadeado são um só. Foco independente exigiria abrir as lentes como câmeras separadas, o que esta arquitetura não faz.
- **Outra alteração:** `02_codigo_fonte/jv/compile.ps1` agora empacota as classes num jar antes do d8 (com as classes internas novas, a lista de arquivos estourava a linha de comando: "Linha de comando muito longa").
## v0.12-dualrear-a17b — 20/12/2026 13:42 *(COMPILADO E INSTALADO — AINDA NÃO TESTADO NO APARELHO)*
- **APK:** `04_apks_e_chave/camera_ultra_dualrear_a17b.apk` (assinado com clone.jks, 74.154.113 bytes). Instalado com outro app em primeiro plano.
- **Problema relatado:** na Gravação Dupla, depois de focar perto (no dedo), a lente 5x não voltava a focar o fundo ao tocar de novo.
- **Causa (log do a17):** a 5x era a lente da PiP (`p7`). O gatilho de AF do toque (`CONTROL_AF_TRIGGER=START`) da requisição lógica também chegava nela; ela ia para `af=3` (varredura ativa) e depois `af=4` (FOCUSED_LOCKED), presa em ~3,5 dioptrias. Em foco contínuo, um START trava a lente até receber CANCEL, e ninguém mandava CANCEL para a PiP.
- **Alteração:** `Fx.applyDual3a` (Java, sem smali novo): a lente da PiP (`pB`) recebe `AF_TRIGGER=CANCEL` sempre que a requisição traz um gatilho (START/CANCEL), e `IDLE` no resto. Também recebe `AE_LOCK=false`, `PRECAPTURE=IDLE` e EV 0, para não herdar o cadeado nem a barra de EV da lente principal.
- **Chave de desligamento:** `debug.clone.dualpipaf=0`.
- **Verificação:** compilado, build ok, instalado. **Não testado no aparelho** (celular em uso). Teste esperado: `dual3a: resultado p<pB>` nunca com `af=4` depois de um toque.
## v0.12-dualrear-a17 — 20/12/2026 13:36 *(VERIFICADO NO APARELHO — APK atual instalado)*
- **APK:** `04_apks_e_chave/camera_ultra_dualrear_a17.apk` (= `camera_ultra_atual_instalado.apk`, assinado com clone.jks, 74.154.113 bytes).
- **Causa raiz do toque sem efeito na Gravação Dupla:** o próprio modo (`fd/g.q1()`) mandava `supportUiSet=[NONE]` para a interface de AE/AF (`AeAfPresenter: onAeAfRefreshRequested : supportUiSet=[NONE]`). Com isso o toque na prévia nunca chegava ao `AeAfController`; o espelhamento `applyDual3a` do a14 estava pronto, mas nunca recebia uma região de toque.
- **Alterações:**
  - `smali_classes2/fd/g.smali` (backup `smali_patches/smali_dual3a/fd_g.antes_dual3aui.smali`): em `q1()`, depois de `EnumSet.of(NONE)`, chama `Fx.dualAeAfUi(EnumSet)`, que devolve `[CIRCLE, LOCK_BUTTON, EV_SLIDER]` (o mesmo conjunto do modo Vídeo). Chave `debug.clone.dual3aui` (1 padrão; 0 volta ao NONE).
  - `smali_classes2/com/samsung/android/camera/core2/device/CamDevicePrevCaptureCallback.smali` (backup `CamDevicePrevCaptureCallback.antes_dual3aprobe.smali`): `onCaptureCompleted` chama `Fx.dual3aResult(TotalCaptureResult)`, que registra (só quando muda) estado de AF, foco em dioptrias, AE, exposição/ISO e região de AF de cada lente física. Desliga junto com `debug.clone.dual3a`.
- **Evidência no S25 Ultra (par p5 principal + p7 PiP):**
  - Toque em (1080,1900): `setTouchAfWithAe`, `activeRegion=Rect(2390, 700 - 2900, 1210)`, `dual3a: espelhado pA=5 afMode=1 trig=1`; resultado da p5: região passou de 1779,1182 para 2390,700, AF fez varredura (estado 3) e travou (estado 4, FOCUSED_LOCKED) com o foco indo de ~5,0 D para 1,0 D; `TOUCH_AE_AF_FOCUSED`.
  - Toque durante a gravação: AF trava na região tocada; gravação `STARTED`/`STOPPED` normal (`20261220_HORA_A/B.mp4`). O usuário também gravou e tocou em vários pontos (13:35:04–13:35:15): cada toque gerou `setTouchAfWithAe` e a gravação parou normal.
  - Zero `FATAL EXCEPTION`, `VerifyError`, `Invalid physical camera id`.
- **Limites atuais:** o toque foca/expõe só a lente principal (tela cheia). A lente da PiP fica em AF contínuo/AE automático (forçado em `applyDual3a`) e tocar na PiP arrasta a janela. Barra de EV: espelhada por código (`CONTROL_AE_EXPOSURE_COMPENSATION` em pA), não testada arrastando.
## Manutenção da pasta — 20/12/2026 13:21 *(só documentação e organização; nenhum APK novo, nada instalado)*
- **Fontes Java num lugar só:** `Fx.java`, `PassiveCamDevice.java` e `Reapply.java` mais novos (13:06 / 11:49, iguais aos da pasta de trabalho que gerou o a16) estavam em `02_codigo_fonte/jv/`, mas o `compile.ps1` compila `02_codigo_fonte/jv/cam/src/`, onde havia cópias antigas (Fx.java das 10:55, sem `clearMakerBuilders`). Copiados para `jv/cam/src/br/clone/` e removidas as cópias da raiz de `jv/`. Entradas antigas que citam `02_codigo_fonte/jv/Fx.java` referem-se agora a `02_codigo_fonte/jv/cam/src/br/clone/Fx.java`.
- **Texto corrompido corrigido:** as crases das entradas a4–a16 e do `CONTINUAR_HISTORICO.md` foram tratadas como escapes do PowerShell (crase+0, a, b, f, v, t, r, n), virando caracteres de controle e apagando letras (ex.: "4_apks", "econnect()", "pplyDual3a"). As letras foram restauradas; as crases de formatação dessas entradas não voltam. **Ao escrever no changelog por PowerShell, use aspas simples ou here-string `@'...'@`.**
- **Privacidade:** removido o número de série do aparelho de `guias_tecnicos/HANDOFF_8K.md` e `CONTINUAR_HISTORICO.md`. O histórico foi limpo em 25/12/2026.
- **Espaço:** apagados `camera_ultra_dualrear_a4`…`a15.apk` (intermediários, ~880 MB) e a cópia `smali_frontpano/camera_ultra_1834_sq1088_BOM.apk` (idêntica a `camera_ultra_estavel_sq1088.apk`). Mantidos: `a16` (= `camera_ultra_atual_instalado.apk`), `estavel_sq1088` e `assistente_ultra`. A pasta foi de 1,2 GB para ~240 MB.
## v0.12-dualrear-a16 — 20/12/2026 13:07 *(VERIFICADO NO APARELHO — APK atual instalado)*
- **APK:** 04_apks_e_chave/camera_ultra_dualrear_a16.apk (assinado com clone.jks, 74.154.113 bytes)
- **Causa raiz corrigida (13:05:02.823):** ao trocar lente mantendo a mesma topologia (topoChanged=false, ex.: 1x + 3x → 1x + 5x), Fx.reconnect() não limpava mPreviewRequestBuilderMap / mRecordRequestBuilderMap, fazendo o Maker A reaproveitar o builder com physicalId antigo (Invalid physical camera id → crash/SHUTDOWN).
- **Alteração (02_codigo_fonte/jv/Fx.java):** reconnect() agora chama clearMakerBuilders(eng) antes de reconectar.
- **Evidência no S25 Ultra (13:07:50–51):** dual3a: createCaptureRequest physicalIds=[5, 7], dual3a: espelhado pA=5 afMode=3 ev=0 trig=0 reg=(x:0, y:0, w:4080, h:3060, wt:0), zero Invalid physical camera id, zero dual3a: IAE, zero SHUTDOWN|FATAL EXCEPTION|VerifyError.
## v0.12-dualrear-a15 — 20/12/2026 13:01 *(VERIFICADO NO APARELHO — APK atual instalado)*
- **APK:** 04_apks_e_chave/camera_ultra_dualrear_a15.apk (assinado com clone.jks, 74.154.113 bytes)
- **Correção da expansão do PiP:** no a12, edit_file havia aplicado Fx.dualSefLens em 3 lugares de fd/g.smali (incluindo Lfd/e;->b:[I, que controla o estado expandido do PiP). Restaurado fd/g.smali a partir de fd_g.smali.antes_dualrear_sef.smali e aplicado o gancho **apenas** em Lfd/e;->c:[I (1 ocorrência).
- **Diagnóstico de 3A (02_codigo_fonte/jv/Fx.java):** dualPhysReqIds e applyDual3a agora logam createCaptureRequest physicalIds=..., afMode/reg e qualquer IllegalArgumentException (sem engolir silenciosamente).
- **Evidência no S25 Ultra (13:01:11–13:01:21):** zero SEF lens disparado fora da gravação, AeAfManager: onTouchAeStateChanged : touchAeState=DONE(1) e zero FATAL EXCEPTION|VerifyError|SHUTDOWN.
## v0.12-dualrear-a14 — 20/12/2026 12:55 *(VERIFICADO NO APARELHO — APK atual instalado)*
- **APK:** 04_apks_e_chave/camera_ultra_dualrear_a14.apk (assinado com clone.jks, 74.154.113 bytes)
- **Objetivo:** Ativar AF/AE ao toque e compensação de exposição nas lentes físicas da Gravação Dupla (p2/p6/p7).
- **Alterações:**
  - 02_codigo_fonte/smali_patches/CamDeviceImpl.smali (backup CamDeviceImpl.smali.antes_dualrear_3a.smali): adicionado Fx.dualPhysReqIds(p0, p1) antes de createCaptureRequest em CamDeviceImpl.i(Set, int).
  - 02_codigo_fonte/jv/Fx.java: implementado dualPhysReqIds, physActiveRect, scaleRegions e applyDual3a (espelha AF_MODE, AF_REGIONS reescalado, AF_TRIGGER, AE_MODE, AE_REGIONS reescalado, AE_EXPOSURE_COMPENSATION, AE_LOCK, AE_PRECAPTURE_TRIGGER para pA via setPhysicalCameraKey, e mantém pB em CONTINUOUS_VIDEO/AE_ON + [30,30]). Chave: debug.clone.dual3a (1 padrão; 0 desliga).
- **Evidência no S25 Ultra (12:54:57–12:54:59):**
  - Toque na prévia (720, 1200) + gravação de 3 s: AeAfManager: onTouchAeStateChanged : touchAeState=DONE(1), DualRecordingV2Presenter: onRecordingEvent : STOPPED, zero Invalid camera request settings, zero FATAL EXCEPTION|VerifyError|SHUTDOWN.
## v0.12-dualrear-a13 — 20/12/2026 12:26 *(INSTALADO — aguardando teste de troca para a Frontal)*
- **APK:** 04_apks_e_chave/camera_ultra_dualrear_a13.apk (assinado com clone.jks, 74.154.113 bytes)
- **Causa raiz corrigida (12:18:15.257):** MakerBase faz cache dos CaptureRequest.Builder em mPreviewRequestBuilderMap / mRecordRequestBuilderMap indexados por camDevice.m(). No modo 2 traseiras, PassiveCamDevice.m() retorna "1" mas o builder vem da câmera 0; ao trocar para a Frontal via eng.E0(cur), o Maker B reaproveitava esse builder da câmera 0 no CamDeviceImpl-1 real → submitRequestList: Camera 1: Invalid camera request settings → PREVIEW_STARTING -> SHUTDOWN.
- **Alteração (02_codigo_fonte/jv/Fx.java):** adicionado clearMakerBuilders(eng) (limpa mPreviewRequestBuilderMap, mPictureRequestBuilderMap, mRecordRequestBuilderMap dos makers antes de eng.E0(cur) em smoothReopen).
## v0.12-dualrear-a12 — 20/12/2026 12:04 *(VERIFICADO NO APARELHO — APK atual instalado)*
- **APK:** 04_apks_e_chave/camera_ultra_dualrear_a12.apk (assinado com clone.jks, 74.137.729 bytes)
- **Correções:**
  1. **Vídeo B de cabeça para baixo:** d9/s.smali (backup d9_s.smali.antes_dualrear_flip.smali) + Fx.dualRearFlip(I)I força MediaRecorder.semSetVideoFlip(0) no modo 2 traseiras.
  2. **Rótulo "Frontal" na Galeria:** fd/g.smali (backup fd_g.smali.antes_dualrear_sef.smali) + Fx.dualSefLens(I)I grava a tag SEF exata de cada lente (Back_Ultra_Wide, Back_Wide, Back_Tele, Back_Super_Tele, Front_Wide).
  3. **Flash branco ao entrar/sair da Frontal:** Fx.smoothReopen agora chama eng.E0(cur) (CommonEngine.switchCamera(cur)) nativamente atrás do efeito fosco PREVIEW_CHANGE, sem abrir Reapply (mantido apenas como fallback de erro).
- **Evidências medidas no S25 Ultra (12:04:06–12:04:15):**
  - logcat: dualrear: MediaRecorder.semSetVideoFlip 2 -> 0, dualrear: SEF lens 1 -> 4 (pid=6), DualRecordingV2Presenter: onRecordingEvent : STOPPED, 0 FATAL EXCEPTION|VerifyError.
  - SEF dos arquivos gravados: 20261220_HORA_A.mp4 (Dual_Recording_Info_Back_Wide) e 20261220_HORA_B.mp4 (Dual_Recording_Info_Back_Tele).
  - - **Publicação online (20/12/2026 12:20):** Repositório https://github.com/falaique/camera-ultra, painel web https://falaique.github.io/camera-ultra/ e 3 APKs na Release v0.12-dualrear-a12 (publicar.ps1 com trava anti-vazamento).
- **Não testado ainda:** Troca cross-topologia (2 traseiras ↔ Frontal) via switchCamera nativo pelo toque do usuário e AF/AE ao toque.
## v0.12-dualrear-a11 — 20/12/2026 11:51 *(INSTALADO — aguardando teste do usuário no aparelho)*
- **APK:** 04_apks_e_chave/camera_ultra_dualrear_a11.apk (assinado com clone.jks, 74.137.729 bytes)
- **Alterações:**
  - 02_codigo_fonte/jv/Fx.java: removido botão **⇄ Inverter**; linha **Principal** restrita às 4 traseiras (0,6x | 1x | 3x | 5x); applyDualChoice agora diferencia **mesma topologia** (usa reconnectMaker direto atrás do efeito fosco, sem Reapply) de **topologia diferente** (usa Reapply com timeout de segurança de 900 ms); debounce reduzido para 1,0 s; adicionado dualRearResetSession().
  - 02_codigo_fonte/jv/PassiveCamDevice.java: captureSession zera closedSent=false para reutilização no reconnectMaker; notifyClosed() chama Fx.dualRearResetSession().
  - 02_codigo_fonte/jv/Reapply.java: atraso reduzido de 150 ms para 20 ms, fundo transparente (0x00000000) e dimAmount=0f para eliminar o pop/flash branco.
## v0.12-dualrear-a10 — 20/12/2026 11:45 *(INSTALADO — aguardando teste manual de trocas ao vivo)*
- **APK:** 04_apks_e_chave/camera_ultra_dualrear_a10.apk (assinado com clone.jks, 74.137.729 bytes)
- **Causa raiz corrigida:** CamDeviceCaptureRequestGroup.smali reutiliza o mesmo CaptureRequest.Builder (v4) entre requisições/sessões e só fazia removeTarget para as superfícies de A, deixando B_prev da sessão anterior preso em v4 → CaptureRequest contains unconfigured Input/Output Surface! → PREVIEW_STARTING -> SHUTDOWN.
- **Alterações:**
  - 02_codigo_fonte/jv/Fx.java: adicionado dualAddedTargets (ThreadLocal) e dualRearAfterBuild(CaptureRequest.Builder) para remover B_prev/B_rec logo após Stereo.build(v4); reset completo de estado em dualOpenList antes do retorno precoce de !isDualRear().
  - 02_codigo_fonte/smali_patches/CamDeviceCaptureRequestGroup.smali (backup CamDeviceCaptureRequestGroup.smali.antes_dualrear_cleanup.smali): adicionado invoke-static {v4}, Lbr/clone/Fx;->dualRearAfterBuild(...)V após Stereo.build(v4).
- **Pendente:** Testar trocas ao vivo pelo botão Selec. lentes no aparelho (o script automático tocou em (720, 2248) mas o botão não estava nessa coordenada) e testar AF/AE ao toque.
## v0.12-dualrear-a9 — 20/12/2026 11:37 *(INSTALADO — diagnóstico de PREVIEW_STARTING -> SHUTDOWN)*
- **APK:** 04_apks_e_chave/camera_ultra_dualrear_a9.apk (assinado com clone.jks, 74.137.729 bytes)
- **Alteração (02_codigo_fonte/jv/Fx.java):** dualRearBuild passou a usar dualAttachedPrev/dualAttachedRec (capturados no momento exato em que dualPhysSession monta merged), descartando a hipótese de dualSubPrev sobrescrito após a sessão.
- **Evidência no S25 Ultra (11:37:11.067):**
  - Erro exato entre PREVIEW_STARTING e SHUTDOWN:
    E/StartPreviewRequest: Exception : startPreviewRepeating fail, cause: Invalid operation, cause: CaptureRequest contains unconfigured Input/Output Surface!
  - Mesmo com dualrear: sessao unica pA=6 pB=5 saidas: A(34/1920x1080->p6) A(34/3840x2160->p6) B_prev(34/1920x1080->p5) B_rec(34/3840x2160->p5) na sessão, alguma Surface do CaptureRequest não está sendo aceita como configurada na CameraCaptureSession no StartPreviewRequest.
## v0.12-dualrear-a8 — 20/12/2026 11:35 *(feito pelo Claude; INSTALADO — teste de trocas em andamento, ver "Estado" abaixo)*
APK: `04_apks_e_chave/camera_ultra_dualrear_a8.apk`. Mudou `Fx.java` e `PassiveCamDevice.java` (árvore `...\scratchpad\jv\cam\src\br\clone\`; copiar ambos para `02_codigo_fonte\jv\`). Nenhum smali novo.

### VERIFICADO no a7 (11:25): gravação 2 traseiras SALVA
- Log: `dualrear: requisicao intent=3 -> +B_rec`, `onRecordingEvent : STOPPED` (antes era CANCELLED). Arquivos `DCIM/Camera/20261220_HORA_A.mp4` (31 MB) e `_B.mp4` (30 MB), par 1x+0,6x, opção arquivos separados. Falta conferir: lente certa em cada arquivo, e o modo arquivo único.

### VERIFICADO no a7: a transição fosca agora reabre (log `transicao -> reabrindo cameras para o novo par` + pause/resume)
- MAS a reabertura caía em SHUTDOWN. Causa real do "trava / só funciona fechando o app" (achada no log 11:25:39):
  `ConnectMakerRequest Exception: IllegalStateException: invalid state transition: current CONNECTED state -> next CONNECTING state` → `CommonEngine CONNECTING -> SHUTDOWN`.
  No fechamento, só o Maker A recebe `onDeviceClosed` (CamDeviceImpl-0 posta o callback). O **Maker B (PassiveCamDevice) nunca recebe o fechamento** e fica em `CONNECTED`; na reabertura não pode ir para CONNECTING. Fechando o app os makers são recriados, por isso "funciona depois de fechar".
- **Correção (a8):**
  1. `PassiveCamDevice.notifyClosed()` agora é SÍNCRONO (antes era `mainH.post`, que rodava depois da reabertura) e tem trava `closedSent`/`isClosedSent()` para não repetir.
  2. `Fx.dualOpenList` (gancho em u8/a.g, roda no início de toda abertura): antes de zerar `dualSubDev`, se o passivo anterior existe e não enviou o fechamento, chama `old.notifyClosed()` (log `dualrear: fechando PassiveCamDevice anterior antes de reabrir`). Vale também quando o novo par tem a Frontal (aí `dualSubDev = null`).
  3. (a8, inócuo) também em `dualRearSubDevice` antes de criar um passivo novo.
  - ATENÇÃO para quem continuar: `captureSession()` do PassiveCamDevice deve zerar `closedSent=false` quando receber sessão nova SE o mesmo objeto passivo for reutilizado (hoje cada abertura cria um passivo novo, então ok).

### Resultado do teste a8 (11:31) — PARCIAL, continuar daqui
- Troca para 5x+1x: `fechando PassiveCamDevice anterior` + `PassiveCamDevice onDeviceClosed entregue` OK e o erro `CONNECTED -> CONNECTING` SUMIU.
- Mas agora cai MAIS ADIANTE: `CommonEngine: PREVIEW_STARTING -> SHUTDOWN` (as trocas seguintes do script não fizeram nada porque a câmera já estava em SHUTDOWN).
- O log com a causa se perdeu (o script fazia `logcat -c` a cada troca). PRÓXIMO PASSO: repetir UMA troca sem limpar o log e procurar, entre `-> PREVIEW_STARTING` e `SHUTDOWN`, a exceção de `PrepareStartPreviewRequest`/`StartPreviewRequest`/`MultiTaskExecutor`/`DualRecordingVideoMaker`. Suspeitas: (1) o Maker B passivo não recebe `onConfigured`/`onReady` da sessão nova (o `wrapCb` em `dualPhysSession` usa `dualSubDev` capturado ANTES — conferir que é o passivo NOVO); (2) `getMakerPublicSettings: maker setting is not exist` (já visto antes com id errado em `PassiveCamDevice.m()`); (3) o caminho "Maker A chega antes do B" (adiar createCaptureSession) — ver se aparece `adiando createCaptureSession` e depois `createCaptureSession adiado disparado`.
- Para voltar ao comportamento anterior sem perder a gravação: `adb shell setprop debug.clone.dualrear 0` (desliga 2 traseiras) — a correção da gravação (+B_rec) e do fechamento do passivo continuam valendo.
### Estado / próximo passo (para o Gemini continuar)
- Rodar o teste de aceite de trocas (script: abrir Gravação Dupla, tocar "Selec. lentes" (720,2292), tocar chip: Principal y=2691 x=188/453/719/985/1251 = 0,6x/1x/3x/5x/Frontal; PiP y=2944) e conferir por troca: `fechando PassiveCamDevice anterior`, `PassiveCamDevice onDeviceClosed entregue`, `-> PREVIEWING`, e NENHUM `invalid state transition`/`SHUTDOWN`.
- Se ainda der `CONNECTED -> CONNECTING`: confirmar no log se o `onDeviceClosed` do passivo chegou ANTES do `connectCamDevice` do Maker B; se o passivo não tinha `sessCb` (cb null), o fechamento não é entregue — então guardar o callback também em `connectCamDevice`.
- Depois: gravar em cada par (2 traseiras e com frontal) e conferir os arquivos; botão Inverter; AF/AE ao toque (pendente: regiões/trigger via `setPhysicalCameraKey` da lente principal); refazer a interface do seletor (usuário não gostou).
- Testes desta sessão deixaram em DCIM/Camera: fotos 20261220_HORA/112404 (sem querer) e vídeos 20261220_HORA_A/_B.
## v0.12-dualrear-a7 — 20/12/2026 11:23 *(feito pelo Claude; INSTALADO — gravação e troca de lentes AINDA NÃO verificadas)*
APK: `04_apks_e_chave/camera_ultra_dualrear_a7.apk` (build_agy.ps1, clone.jks). Só `Fx.java` mudou (árvore de trabalho `...\scratchpad\jv\cam\src\br\clone\Fx.java`; nenhum smali novo).

### Bug 1 — vídeo da Gravação Dupla (2 traseiras) não salva
- **Causa (log 11:21, par p5+p2, opção arquivos separados):** o gravador da lente B recebeu **0 quadros de vídeo** (`MPEG4Writer: 0 frames ... Video track stopped. Status:-1007`), enquanto o de A gravou normal. Com um arquivo inválido o app **cancela a gravação inteira** (`DualRecordingV2Presenter: onRecordingEvent : CANCELLED`), por isso nada aparece na galeria.
- O motivo: `Fx.dualRearBuild` adicionava só `dualSubPrev` às requisições; a superfície de gravação de B (`dualSubRec`) estava na sessão mas nenhuma requisição a alimentava (comentário "reservado para Etapa B").
- **Correção:** `dualRearBuild` agora também faz `addTarget(dualSubRec)` quando a requisição é de gravação (`CONTROL_CAPTURE_INTENT == VIDEO_RECORD`). Na prévia não (o MediaRecorder de B ainda não começou). Log novo: `dualrear: requisicao intent=N [-> +B_rec]` (só quando muda).
- Chave nova: `debug.clone.dualrecb` (padrão 1; `0` = não alimenta B_rec, comportamento antigo).
- **A verificar:** gravar 5–10 s em 2 traseiras e conferir: log com `+B_rec`, nenhum `-1007`/`CANCELLED`, 2 arquivos em DCIM/Camera com a lente certa em cada. Se o intent da gravação não vier como VIDEO_RECORD (ver o log), trocar o critério.
- Também testar no modo arquivo único (SAVE_OPTION merged).

### Bug 2 — transição fosca "vai e não volta" ao trocar lentes
- **Causa:** `applyDualChoice` → `smoothReopen` (PREVIEW_CHANGE); ao fim da animação o callback chamava `reconnect()`, que só reinicia os makers nos MESMOS devices. Trocar o par muda quais câmeras abrem (só 0 em 2 traseiras; 0+1 com frontal), então a câmera não reabria e a tela ficava fosca.
- **Correção:** flag `dualReopenPending`; na troca de par, o callback da animação chama `reopenLater(0)` (Reapply = pause/resume, igual a fechar/abrir o app) em vez de `reconnect`. Segurança: se a animação não chamar de volta em 1,5 s, reabre mesmo assim. Logs: `dualrear: transicao -> reabrindo cameras para o novo par` / `transicao sem retorno -> reabrindo`.
- **A verificar:** trocar pares várias vezes (2 traseiras ↔ com frontal ↔ outro par de traseiras) e o botão Inverter; a tela tem de sair do fosco já na lente nova, sem fechar o app.

### Pendentes (não mexidos)
- Interface do seletor de lentes: usuário não gostou; refazer.
- AF/AE por toque não respondem na sessão de 2 físicas (provável: regiões/trigger precisam ir por `setPhysicalCameraKey` para a lente principal).
- Observação de teste: 2 fotos de teste foram tiradas sem querer às 11:23–11:24 (DCIM/Camera/20261220_HORA.jpg e 20261220_HORA.jpg/.dng) porque a câmera reabriu no modo Foto após instalar.
## v0.12-dualrear-a6 — 20/12/2026 11:16 *(Instalado — aguardando teste do usuário)*
- **APK:** 04_apks_e_chave/camera_ultra_dualrear_a6.apk (assinado com clone.jks, 74.137.729 bytes)
- **Alteração (02_codigo_fonte/jv/Fx.java):** applyDualChoice agora usa smoothReopen(lastCam) (PreviewAnimationLayerManager com PREVIEW_CHANGE, mesma animação fosca de troca de resolução) com fallback para reopenLater(80) se falhar.
## v0.12-dualrear-a5 — 20/12/2026 11:12 *(VERIFICADO NO APARELHO — APK atual instalado)*
- **APK:** 04_apks_e_chave/camera_ultra_dualrear_a5.apk (assinado com clone.jks, 74.137.729 bytes)
- **Causa raiz corrigida:** Quando o usuário selecionava Frontal na linha **Principal** (ou invertia Frontal + traseira), pA ficava "F", mas isDualRear() só checava pB != "F", tentando abrir "F" como físico da câmera 0 → onCamDeviceConnectFailed → SHUTDOWN.
- **Alterações (02_codigo_fonte/jv/Fx.java):** isDualRear() agora exige !"F".equals(getDualPhys()) && !"F".equals(getDualPhysB()); dualPhysSession() usa pB quando pA for "F".
- **Evidência no S25 Ultra:** Teste com par pF + p5 salvo abriu ambos os fluxos sem SHUTDOWN (DualRecordingVideoMaker: onPrevRepeatingRequestApplied - 1stPrevRepeatingRequest : 0 em ambos os makers, 0 erros).
## v0.12-dualrear-a4 — 20/12/2026 11:05 *(VERIFICADO NO APARELHO — APK atual instalado)*
- **APK:** 04_apks_e_chave/camera_ultra_dualrear_a4.apk (assinado com clone.jks, 74.137.729 bytes)
- **Objetivo:** Eliminar deadlock ao trocar lentes na Gravação Dupla e substituir os Spinners por painel One UI com aplicação ao tocar.
- **Arquivos alterados:**
  - 02_codigo_fonte/jv/Fx.java: removido dualRearLatch (CountDownLatch); dualPhysSession adia createCaptureSession via dualPendingCam/dualPendingSc e dualRearRegisterSub dispara após o Maker B; dualBlockLens redesenhado com painel escuro (#1E1E1E, destaque #FFD500), duas linhas (**Principal** e **Janela (PiP)** com 0,6x | 1x | 3x | 5x | Frontal), desabilitação da lente duplicada, botão **⇄ Inverter**, aplicação ao tocar e debounce por timestamp (2,5 s).
  - 02_codigo_fonte/smali_patches/CamDeviceImpl.smali (backup CamDeviceImpl.smali.antes_dualrear_defer.smali): if-eqz v5, :cond_dualrear_defer pulando createCaptureSession quando Fx.dualPhysSession retorna null.
- **Chaves:** debug.clone.dualrear (1 padrão; 0 desliga), debug.clone.dualphys (1 padrão; 0 desliga).
- **Evidências medidas no S25 Ultra:**
  - **Estresse (a3):** 10 ciclos pause/resume seguidos na Gravação Dupla com **0 SHUTDOWN**, **0 barreira expirou**, **0 ANR** e **0 FATAL EXCEPTION**.
  - **UI (a4):** Print do painel verificado no aparelho (e apagado em seguida): Atual: 5x + 0,6x, chips amarelos nos selecionados e chips opostos desabilitados.
  - - **Publicação online (20/12/2026 12:20):** Repositório https://github.com/falaique/camera-ultra, painel web https://falaique.github.io/camera-ultra/ e 3 APKs na Release v0.12-dualrear-a12 (publicar.ps1 com trava anti-vazamento).
- **Não testado ainda:** Gravação real de 2 lentes traseiras (**Etapa B**, aguardando aprovação do usuário).

---
## v0.11-dualrear-a2 — 20/12/2026 10:46 *(VERIFICADO NO APARELHO — APK atual instalado)*
- **APK:** `04_apks_e_chave/camera_ultra_atual_instalado.apk` (origem: `camera_ultra_dualrear_a2.apk`)
- **Objetivo:** Passo 3 — Etapa A (prévia simultânea de 2 lentes traseiras na Gravação Dupla usando 1 único `CameraDevice("0")` + `PassiveCamDevice`).
- **Causa raiz corrigida:** `PassiveCamDevice.m()` retornava `"0"` em vez de `"1"`, sobrescrevendo `MakerPublicSettings` do Maker A em `u8/n.d` e causando `NullPointerException` -> `SHUTDOWN`.
- **Arquivos alterados:** `PassiveCamDevice.java`, `Fx.java`, `u8/a.smali`, `CamDeviceImpl.smali`, `CamDeviceCaptureRequestGroup$Policy.smali`, `x8/p.smali` (backups em `02_codigo_fonte/smali_patches/smali_dualrear/`).
- **Chave:** `debug.clone.dualrear` (`1` padrão; `0` desliga).
- **Evidência no aparelho:**
  - `logcat`: `dualrear: abrindo somente camera 0 (par p7 + p5)`, `dualrear: sessao unica pA=7 pB=5 saidas: A(34/1920x1080->p7) A(34/3840x2160->p7) B_prev(34/1920x1080->p5) B_rec(34/3840x2160->p5)`, `DualRecordingVideoMaker: onPrevRepeatingRequestApplied`.
  - Zero `FATAL EXCEPTION`, `VerifyError`, `CameraError` ou `NullPointerException`.
  - Print temporário verificado (e apagado): prévia principal Tele 5x (`p7`) + PiP Principal 1x (`p5`), ao vivo, sem espelhamento.
- **Limitação observada pelo usuário:** Travamento intermitente ao aplicar nova seleção de lentes (corrigido em v0.12-wip) e UI de `Spinner` pouco prática.

---

## v0.10-probemax — 20/12/2026 07:40 *(SONDA DIAGNÓSTICA — nada integrado)*
- **Objetivo:** Mapear o limite máximo de lentes simultâneas e encoders no S25 Ultra (`Fx.probeMax`).
- **Evidências (`05_testes_e_evidencias/probemax_20261220.csv` e `.log`, `crop_8k_vs_4k.png`):**
  - Teto do Snapdragon 8 Elite (Triple-ISP): **3 sensores simultâneos** (`3 traseiras` ou `2 traseiras + Frontal` até `3x4K30` cravados em `29,9 fps`). 4 ou 5 sensores derrubam `ICameraProvider`.
  - **8K (`7680x4320`) nativo real** confirmado no físico `5` (`W`): `29,2 fps` sozinho e `8K30 (W) + 1080p30 (Frontal)`; nitidez medida `1,83x` superior ao 4K ampliado.

---

## v0.9-dualphys — 20/12/2026 07:10 *(VERIFICADO NO APARELHO)*
- **APK:** `camera_ultra_0706_dualphys.apk`
- **Objetivo:** Gravação Dupla com qualquer traseira (`UW 0.6x / W 1x / T3 3x / T5 5x`) + `Frontal` em **4K30** via `OutputConfiguration.setPhysicalCameraId()` na câmera lógica `0`.
- **Arquivos:** `Fx.java` (`dualPhysSession`, `dualBlockLens`), `CamDeviceImpl.smali`, `fd/k.smali` (backups em `smali_dualphys/`).
- **Chave:** `debug.clone.dualphys` (`1` padrão; `0` desliga).
- **Evidência no aparelho:** 4 lentes ativas em 4K; gravação real de 2 min em 4K (`UW + Frontal`): `3840x2160`, `30.0 fps`, 0 avisos térmicos (`BAT 36,0->37,3 °C`).

---

## v0.8-dualrec-fix — 20/12/2026 06:34 *(VERIFICADO NO APARELHO)*
- **APK:** `camera_ultra_0651_dualrec_safe.apk`
- **Objetivo:** Corrigir crash ao abrir Gravação Dupla (`BACK_WIDE` + `FRONT` excedia custo `102 > 100`, `ERROR_MAX_CAMERAS_IN_USE`).
- **Solução:** `Fx.dualPair` força o par concorrente `[BACK, FRONT]` (`0` antes de `1`) e `Fx.dualBlockLens` protege `Selec. lentes`.
- **Chave:** `debug.clone.dualrec` (`1` padrão; `0` desliga).

---

## v0.7-vozmusica — 20/12/2026 06:18 *(VERIFICADO NO APARELHO)*
- **APK:** `camera_ultra_0616_vozmusica.apk`
- **Objetivo:** Impedir que o reconhecimento de voz (`com.google.android.tts`) pause música em reprodução ao abrir a câmera.
- **Arquivos:** `Voice.java` (`AudioManager.isMusicActive()`, backup `smali_vozmusica/Voice.antes_musica.java`). Zero smali alterado.
- **Chave:** `debug.clone.vozmusica` (`1` padrão; `0` desliga).

---

## v0.6-frontpano — 20/12/2026 06:12 *(VERIFICADO NO APARELHO)*
- **APK:** `camera_ultra_0608_frontpano.apk`
- **Objetivo:** Habilitar modo Panorama (id `5`) na câmera frontal (`CameraDevice-1`, 4000x3000) com miniatura orientada corretamente.
- **Arquivos:** `Fx.java` (`vmap`, `panoFront`, `panoLens`, `panoIsFront`, `panoMatrix`), `te/f1.smali`, `rd/q.smali`, `oe/t.smali`, `v8/q.smali` (backups em `smali_frontpano/`).
- **Chave:** `debug.clone.frontpano` (`1` padrão; `0` desliga).

---

## v0.5-sq1088 — 19/12/2026 18:34 *(BASELINE ESTÁVEL)*
- **APK:** `04_apks_e_chave/camera_ultra_estavel_sq1088.apk` (origem: `camera_ultra_1834_sq1088.apk`)
- **Marcos acumulados até aqui:**
  - **Proporção / Open Gate:** linha `Proporção` (`16:9 | 4:3 | 1:1 | Full`) no painel de tamanho; 4K 4:3 (`3840x2880` 30fps ~92 Mbps) e 1080p 4:3 (`1920x1440`) traseira e frontal; `1:1 "1080p"` = `1088x1088` a `12 Mbps` com memória de tamanho.
  - **Palma frontal:** `ArcPalmNode` reativado (`Fx.palmCaps`), contagem regressiva e foto verificadas.
  - **Voz sem bipe:** `Voice.java` silencia `USAGE_NOTIFICATION_EVENT` durante a escuta e restaura ao sair.
  - **Estabilização v3:** painel único (`Desligado | Suave | Super estável | Trava de horizonte`), abertura padrão em Suave, 1x real no Super/Trava.
  - **Atalho 1,5x suave** + **Ícones/modos ocultos** (`br.clone.Ocultos` + `Assistente Ultra`).
  - **Timelapse 5x nativo** (híbrido HAL video + `setCaptureRate`, `a9/k.smali` adiando troca durante gravação).
  - **1080p240 High-Speed** (`Fx$Sess` / `SessionConfiguration` tipo 1, ~230 fps médios).
