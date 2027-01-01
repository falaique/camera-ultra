# Passagem de bastão — Camera Ultra (26/12/2026)

## 01/01/2027 — PAUSA. Retomar daqui (instalada: fix368)

- Backup do APK: `04_apks_e_chave\camera_ultra_backup_v013_fix368_2027-01-01.apk`.
- Feito em 31/12 (fix361-368): 180 mm no EXIF (codigo), animacao do zoom, 15 distancias no toque, Configuracoes fixo, flash/timer/proporcao de volta (conferido na tela), ocultacao por modo, 2a fileira recolhida no Video, histograma e painel com 3 estados, arrasto do anel de foco, botao prototipo `debug.clone.focalbarra`, ultrawide ao vivo abaixo de 2,5x.
- Falta conferir no aparelho: gestos e animacao, 180 mm numa foto, chave de ciclar distancias, histograma/painel do Video, ocultacao por modo, arrasto de foco, botao prototipo, uso deitado, outros modos, Assistente nao instalado.
- Ultrawide: 20/20 fotos e 1 video sem erro (uma sessao). Nao conferido o zoom out saindo da tele (2,5x ou mais nao manda quadro). Erro de camera volta a desligar sozinha (`debug.clone.uvlimpa=1` religa).
- Pendencias antigas: UltraFusion com RAW, ruido no 50 MP, HDR, modo Comida, arcos manuais. Planos: `PLANOS_ITENS_RESTANTES_31-12.md`.

## 31/12 ~19h10 — instalada a fix368 (UW ao vivo ligada abaixo de 2,5x; ver CHANGELOG fix364-368)

## 31/12 ~18h50 — instalada a fix366 (UW ao vivo desligada por padrao; ver CHANGELOG fix364-366)

## 31/12 — fix364 compilada, falta aparelho (mais novo que o bloco abaixo)

- APK `04_apks_e_chave\camera_ultra_v013_fix364.apk` (sobre a fix363). Não instalada.
- Memória (`debug.clone.uvmemoria` 1): ir a 0,6x (esperar 2 s), voltar a 1x, abrir o zoom: moldura preenchida; virar o aparelho, andar, trocar modo/câmera: some. Conferir se a troca 0,6x->1x não recria a sessão (aí a memória nunca apareceria) e se o limiar de aceleração não apaga ao tocar.
- Ao vivo (opcional, com logcat gravando): `ultraviva=1` + `uvmodo=1`; procurar `sessao aceita` e `primeiro quadro`; 5 min no Foto 1x; conferir se o quadro 0,6 alinha. Religar após queda: `uvlimpa=1`. Ao fim, `ultraviva=0`.

## 31/12 — fix363 compilada, falta aparelho (mais novo que o bloco abaixo)

- APK `04_apks_e_chave\camera_ultra_v013_fix363.apk` (sobre a fix362). Não instalada.
- Conferir arrasto (`debug.clone.arrastafoco`, 1): Foto 1x, soltar o anel em outro ponto (log `arrastafoco:`); toque simples no anel e no cadeado; deslize rápido sobre o anel troca de modo; travado não arrasta; pinça; vídeo gravando; 5 câmeras, em pé e deitado.
- Conferir barra (`debug.clone.focalbarra 85`, padrão 0): botão na ordem, toque leva a 85 mm, só ele acende (corrigido na revisão: `Fx.focalSel` em `x9/c.a`), inclusive com a Fusion Cam ligada; ícone/rótulo do extra; Foto, Vídeo, Noturno; com 0 a barra fica como antes.

## 31/12 — fix361 compilada, falta aparelho (mais novo que o bloco abaixo)

- APK `04_apks_e_chave\camera_ultra_v013_fix361.apk` (ver CHANGELOG). Testes PC ok.
- Conferir: EXIF 35/120/180 mm; voo 35->69 e 69->13 (sem vai-e-volta nem preto); toque "percorre todas"; flash/temporizador/proporção de volta na tela; engrenagem em todos os modos; ocultar por modo; seta do Vídeo (em pé e deitado, gravando); histograma no Vídeo (toque); painel do Vídeo (3 estados); 5 câmeras.
- `debug.clone.ultraviva` segue 0.

## v0.13-fix359 (31/12) — UW ao vivo desligada por padrao: travou o provedor de camera

- Com `debug.clone.ultraviva=1` na fix358, 36 s depois o `camera.provider` caiu (CamX, no MCTFENode) e o app mostrou "Erro na camera". Padrao volta a 0.


## 31/12 ~17h — fix357 (mais novo que o bloco abaixo)

- APK `04_apks_e_chave\camera_ultra_v013_fix357.apk`: compilado; instalacao esperando o celular parado.
- Corrige: horizontal (Desvia.naTela), arrasto com 0 quadros ao vivo (zoom real vinha sempre 1,0), voo preso apos a troca de lente. Testes: EstilingueCalc 111, BarraCalc 11.
- LenteCalcTest: 14 falhas (arquivo nao alterado na fix357; causa nao confirmada).
- Verificar: log sem `0 quadros` e com `estilingue: voo`; deitado (lapis, botao, arrasto lateral); pinca; frontal; video; 5 cameras. Depois: arrasto de foco/exposicao.

## 31/12 ~16h42 — estado para quem continuar (fix356 instalada, causa raiz EXATA de horizontal)

- **APK instalada (`<SERIAL>`):** `04_apks_e_chave\camera_ultra_v013_fix356.apk` (`0 FATAL`).
- **Causa raiz EXATA provada (`Desvia.java:L16`):** em horizontal (`ROTATION_90`, `3120×1440`), `shooting_mode_layer` é a camada de retrato **girada**. `Topo.procurar()` e `Estilingue.acompanhar()` usam `getLocationInWindow()` em vez de `Desvia.naTela(v)` (`transformMatrixToGlobal`), então:
  1. `Brilho máximo da tela` (`[593,1267][728,1402]`) e `Grades e guias` (`[923,1267][1058,1402]`) ficam no preview mesmo com `BRILHO_BOTAO` já adicionado em `Topo.java`/`BarraCalc.java`/`BarraTopo.java`.
  2. `Camera UltraFusion` não aparece na horizontal (o log `estilingue: oculto` NÃO disparou, ou seja, `sv != null` é verdadeiro e o botão é desenhado fora da área visível por causa do pai girado/deslocado).
- **Próximo passo imediato (2 linhas):**
  - `Topo.java`: usar `Desvia.naTela(raiz)` e `Desvia.naTela(sv)` em `procurar(...)` em vez de `getLocationInWindow()`.
  - `Estilingue.java`: em `deitado()`, usar `Desvia.naTela(sv)` e anexar `botao` direto na `decorView` (que não gira).
- **Auditoria de `Ajustes.java` concluída** (15 → 7 grupos, unificar `Fusion Cam`/`Camera UltraFusion`, atualizar texto de `Pixel adaptável`, ligar `Indicadores na barra` direto ao novo seletor animado `fix354`).

## 31/12 ~16h36 — estado para quem continuar (fix354 instalada, devolvendo bastão)

- **APK instalada e aberta no aparelho (`<SERIAL>`):** `04_apks_e_chave\camera_ultra_v013_fix354.apk` (inclui `fix353` + `fix354`). `0 FATAL/SIGSEGV/SIGABRT`.
- **fix354 (Gemini, pedido do Ique):** menu superior com máx. **8 ícones por fileira** e **16 no total**, seletor interativo animado (estilo `SimulSeletor`, FLIP `220 ms`, `Fileira 1/2 (até 8)`, badges numerados `1..16`, toque tátil `0.93f -> 1f`) e sincronia bidirecional com `CameraSettingProvider` (`customize_indicators_*`). `BarraCalcTest`: **11 ok, 0 falharam**. Backups em `02_codigo_fonte\smali_patches\*.antes_gemini_1635`.
- **fix353 (Gemini):** `Estilingue.java` com `VOO_MS=600`, `VOO_TROCA_MS=1100`, `SOME_MS=200`, `ESPERA_MAX_MS=1400`, teto `d>750` com `naLente`, e log `pixelcopy res=...`. Testada com 4 swipes (`Janky 2.01%`, `P50=6ms`, `P90=8ms`, `0 FATAL`). Nenhum erro `pixelcopy res=...` saiu, mas `ao vivo no arrasto` continua `0 quadros`.
- **Pendências abertas para Claude:**
  1. `[ALTO]` Vídeo deitado: `Editar ícones do topo` (`[75,38][225,188]`) **100% sobreposto** a `Controles Pro` (`[108,52][235,179]`).
  2. `[ALTO]` `Estilingue.java`: investigar porque `ao vivo no arrasto: 0 quadros` (não é erro de `PixelCopy` — provavelmente `copias` não incrementa durante arrasto).
  3. `[BAIXO]` Adicionar rótulo em português para `PICTURE_SIZE_TOGGLE` em `BarraCalc.NOMES`.
  4. Testar `Pronto` no novo seletor conferindo reflexo em `Configurações → Indicadores na barra` + 2ª fileira com 9–16 ícones ativos.

## 31/12 ~16h30 — estado para quem continuar (fix352)

- APK compilado, NAO instalado (a instalacao espera o celular ficar 3 min parado): `04_apks_e_chave\camera_ultra_v013_fix352.apk`.
- Mudou: flicker 0,6x (UW ao vivo sai do pedido abaixo de 1x), 2a fileira na horizontal, ocultar-interface escondido por padrao, engrenagem, arrasto lateral na horizontal, pinca (`debug.clone.pinca`), HistogramView do Pro no video. Testes PC: EstilingueCalc 105, BarraCalc 6.
- `debug.clone.ultraviva` deixado em 0 no aparelho; religar para testar o flicker.
- Falta verificar no aparelho: flicker, icones/engrenagem em pe e deitado, pinca traseira e frontal, deslizes curtos/medios/longos, modo Video e outros, 5 cameras. Depois: arrasto de foco/exposicao.
**31/12 (fix358, Claude):** APK compilado, nao instalado. Conferir: ultrawide ao vivo em 0,6x-0,9x e acima de 1x (log `ultraviva:`, sem `Invalid physical camera id`; se piscar, testar `debug.clone.uvbase=1` ou `debug.clone.ultraviva=0`), UltraFusion deitado nas duas rotacoes (botao, voo, moldura), forca dos imas.

**31/12 (fix352, Claude):** Camera UltraFusion refinado (ver CHANGELOG). Em andamento: ultrawide sempre ligada no Foto para o zoom out ao vivo (chave prevista debug.clone.ultraviva, padrão 0 até provar; risco de travar o HAL, como o Aprimoramento de Foco). Depois: AF/EV arrastável da Motorola (parecer: vale; arcos do Nokia só como opção). Aberto: a barra Pro sumiu no aparelho (conferir); "Vibrações do app" parece desligada no aparelho.

**31/12 (fix351, Claude), instalada:** zoom estilingue (ajuste ligado no aparelho). Falta o Ique avaliar o gesto e a animação; não testados 50M, Macro, gravação.

**31/12 (fix350, Claude), instalada e testada:** AEB como item de MAIS e 50M com brilho próximo do 12M (detalhes no CHANGELOG). Próximo: zoom estilingue (lista, item 0).

**31/12 (fix349, Claude), instalada sem abrir:** HDR no 50M (ver CHANGELOG). Falta: conferir no aparelho a versão final e uma cena contra o sol; etapas 2 (EV pela cena) e 3 (curva no DNG); depois AEB em MAIS (aprovado) e zoom estilingue.

**31/12 (fix348, Claude), instalada:** correções da revisão (ver CHANGELOG). Próximo: decidir com o Ique HDR no 50M (20% estourado contra 5% em 12M) antes ou depois do AEB em MAIS (já aprovado); depois o zoom estilingue (lista, seção 0). Falta reconferir a junção de 4 quadros com o aparelho frio.

**31/12 (fix347, Claude), instalada:** 50M mostra .6, 1, 2, 3 e 5; o 3x passa sozinho a 12M (tele) e volta. Não reabrir: troca de lente dentro da sessão de 50 MP (quebra a foto no 3x). Falta dos pedidos do Ique: AEB como modo dentro de MAIS; 50 MP na tele sem caminho conhecido.

**31/12 (fix346, Claude), instalada:** 50M com 4 quadros, recorte de focal no DNG e no AEB, preview 180 px mais baixo (ver CHANGELOG). Faltam, dos pedidos do Ique: todas as lentes e recortes no 50M (a trava está em `Caps.req`), 50 MP na tele (o HAL entrega 4000x3000), AEB como modo dentro de MAIS. Lista, seção 0.

**29/12 (fix268, Claude):** Vídeo com obturador lento fechava o app; corrigido e instalado. Segue a fila de testes: Simultânea (texto e máscara), Indicadores e Predefinições do Pro, vibrações. Durante gravação o uiautomator não funciona: parar por coordenada (`scratchpad/video.ps1`).

**29/12 (Claude, sem APK novo):** mapa de ganho não aplicado pelo Photoshop (nem o da Apple), fica fora do app; ver ESTUDO_ULTRARAW seção 6.

**29/12 (fix267, Claude):** ruído do DNG e altas luzes, instalada. Próximo do estudo: protótipo de ProfileGainTableMap no PC, conferido no Lightroom antes de ir para o app.

**29/12 (fix266, Claude):** HDR com anti-fantasma, instalada. Restam manchas em cabelo; NoiseProfile e corte de 32x ainda abertos (ver ESTUDO_ULTRARAW).

**29/12 (fix265, Claude):** ressalvas das lentes ao vivo resolvidas e testadas; instalada. Ver CHANGELOG.

**29/12 (fix263, Claude):** HDR alinhado + prévia/perfil no DNG, pico corrigido, LUT, microfone e teste de lentes ao vivo na Simultânea (desligado por padrão). Instalada, fumaça sem quedas. Falta o Ique: microfone deitado, HDR na mão, HDR no Lightroom. Auxiliar novo (OpenCode, somente leitura): `05_testes_e_evidencias/conversa_pickle` (recado_claude_NN / resposta_NN).

**29/12 08h13 (fix261, Claude):** ``Juntar HDR`` no bracketing pronto e testado (3/5/7 quadros, 5 lentes, saída do app); detalhes no CHANGELOG. Aparelho liberado. Falta o Ique avaliar os HDR no Lightroom.


> **Cópia da árvore de compilação:** `02_codigo_fonte/arvore_build_fix329_2026-12-30.zip` (ultra_src, uast_src, jv; sem chaves). Para retomar se a pasta temporária sumir.

> **31/12 (fix345, Claude):** aparelho, fonte e `camera_ultra_atual_instalado.apk` na fix345 (fusão: fantasma em quadro longo).

> **31/12 (Claude):** teste de pacote Samsung concluído: não muda o processamento (CHANGELOG). Cópia "Ultra SS teste" desinstalada a pedido do Ique.

> **31/12 (fix344, Claude):** aparelho, fonte e `camera_ultra_atual_instalado.apk` na fix344: 50M revelado do RAW de 50 MP, com DNG; app deixado em 12M, RAW desligado. Ver CHANGELOG e lista §0.

> **31/12 (fix343, Claude):** aparelho e fonte na fix343 (4x removido; botão 12M/50M de volta, deixado em 12M; 50M sem ganho de detalhe). Ver lista §0.

> **31/12 (sonda RAW 50 MP, Claude):** RAW10 8160x6120 sai na sonda (receita no CHANGELOG); clone segue na fix338.

> **31/12 (sonda 50/200 MP, Claude):** clone segue na fix338. Sonda em `02_codigo_fonte/teste_pacote_samsung/` (desinstalada). Resultado no CHANGELOG.

> **31/12 (depois da fix341, Claude):** aparelho, `atual_instalado` e fonte = **fix338**. 4x pela principal testado e descartado (ver CHANGELOG); fix339 a 341 não usar.

> **31/12 (fix338, Claude):** aparelho e `atual_instalado` = fix338 (4x no botão 2x, recorte da 3x). Pendente do Ique: se quer o 4x pela principal (200 MP, caminho próprio).

> **31/12 (fix337, Claude):** aparelho e `atual_instalado` = fix337 (Panorâmica lembra a focal). Recortes confirmados pelo Ique. Falta: A/B da estabilização frontal; aviso 140 (4x no 2x), não iniciado.

> **31/12 (fix336, Claude):** aparelho e `atual_instalado` = fix336, testada (lentes da Panorâmica, 16/18 mm na prévia). Falta: recorte no arquivo salvo; A/B da estabilização frontal com o Ique.

> **31/12 (fix335, Claude):** aparelho = fix335, **sem teste**: medir 13/16/18 mm na Panorâmica e passar por todas as lentes. Retorno: `camera_ultra_v013_fix334.apk`.

> **30/12 (fix334, Claude):** aparelho e `atual_instalado` = fix334 (16/18 mm na Panorâmica, ótica no 5x). Aberto: A/B da estabilização frontal com o dedo (`debug.clone.panoeis=0`) e conferir o recorte no arquivo.

> **30/12 (fix333, Claude):** aparelho e `atual_instalado` = fix333. Panorâmica: troca de lente corrigida (fix331), Fusion (fix333). Aberto: estabilizar a traseira; conferir recorte da ultra e do arquivo.

> **30/12 (fix330, Claude):** aparelho e `atual_instalado` = fix330 (barra do Macro). O zip da árvore é da fix329; o smali não mudou depois.

> **30/12 (fix329, Claude):** aparelho e `atual_instalado` = fix329. Falta testar com o dedo: RAW ligado, gravação segurando o obturador, tocar em 3x.

> **30/12 (fix328, Claude):** aparelho e `atual_instalado` = fix328 (backup de LUT). Revisados também simultânea, ajustes, voz, Timelapse e LUT.

> **30/12 (fix327, Claude):** aparelho e `atual_instalado` = fix327 (voz nos modos de vídeo, aviso da 3ª lente; não testados por voz/erro).

> **30/12 (fix326, Claude):** aparelho e `atual_instalado` = fix326 (TOM no Macro). TOM zerado. O Ique passou a mostrar os modos direto na barra (sem o MAIS de antes): para chegar ao Macro, tocar no nome na barra.

> **30/12 (fix325, Claude):** aparelho e `atual_instalado` = fix325. TOM no Foto (estava sem efeito), Vídeo e Timelapse; Macro/Noturno/Panorâmica/Retrato/Simultânea sem TOM (motivos no CHANGELOG). TOM zerado nos ajustes.

> **30/12 (fix321, Claude):** aparelho e `atual_instalado` = fix321 (ISO manual no Vídeo; "Manter ligada ao reabrir" conferido). Ajustes do Ique devolvidos; `debug.clone.isoforce` vazio.

> **30/12 (fix320, Claude):** instalada; aparelho e `atual_instalado` = fix320. Falta testar "Manter ligada ao reabrir" desligado.

> **30/12 (fix319, Claude):** aparelho e `atual_instalado` = fix319 (revelação do Noturno). A câmera pode ter ficado no modo Noturno.

> **30/12 (fix318, Claude):** aparelho e `atual_instalado` = fix318 ("Só JPG" corrigido e conferido). Ajustes devolvidos: Salvar HDR = DNG + JPG, RAW desligado. Recorte ficou em 23 mm.

> **30/12 (fix317, Claude):** 35/46 mm conferidos no aparelho. fix317 instalada (= `atual_instalado`) e conferida no Pro. Fumaça nas 5 lentes (com e sem RAW) passou às 09h.

> **30/12 (fix316, Claude):** aparelho e `atual_instalado` = fix316 (bracketing solto só no Pro; recorte 23/35/46 mm no AEB 1x). Falta: disparar em 35/46 mm e conferir DNG/HDR/JPG; ver AEB na barra do Pro. O USB caiu antes do disparo.

> **30/12 (fix314, Claude):** instalada: correção de regressão da fix312 no anti-fantasma (ver CHANGELOG). Aparelho e `atual_instalado` = fix314. Pendente: Ique escolher C ou D do DNG HDR; repetir ZSL na frontal no escuro.
>

> **30/12 08h (fix313, Claude):** instalada: ZSL não usa quadro da prévia acima do teto analógico. fix312 conferida com mão em movimento. HDR DNG com controles zerados: C e D (curva de perfil) em `05_testes_e_evidencias\mapa_dng_30-12\`, esperando o Ique no Lightroom; o mapa de ganho (B) não é aplicado pela Adobe.
>

> **30/12 06h (fix312, Claude):** instalada: HDR com menos fantasma em coisa de pouco contraste (`FusaoCalc.regioes`, ver CHANGELOG). A ZSL do AEB vale 2 por padrão (`debug.clone.zsl` vazio), não desligada. Brilho: o Ique pediu para NÃO mexer (aviso 139). Gemini: moiré reprovado (recado 58); rosto mole e referência em 0 EV só análise. A conferir: ISO automático da frontal acima do teto analógico.
>
> **29/12, fix276 instalada** (cor do _HDR.jpg + JPG/Deflate em paralelo; `atual_instalado` = fix276). fix277 instalada (manchas corrigidas, +3 real, quadro longo ate 0,3 s). fix278 (fila de fundo) conferida; fix279 (faixas no DNG HDR) instalada, falta o Ique conferir o DNG corrigido no Lightroom. Assistente desinstalado em 29/12. fix280 (matriz de cor do JPG HDR) instalada. fix284 instalada (sem halo, sem rosa, menos franja, fusão em 4 threads, aviso ao sair no meio do disparo). fix286 instalada: HDR no brilho da medição (fix285) e ZSL atrás de debug.clone.zsl, desligada (testar de dia). fix287 instalada e testada (rajada, lentes, TOM). (29/12 21h50) Ique ausente até 30/12, autorizou assumir o celular. fix311 instalada. Brilho da tela em 10 (devolver: screen_brightness 226, screen_brightness_mode 1). Vigia do Gemini ligado. Noite (soma), lua e Macro feitos. Ruído medido em ISO 213, 800 e 3200 e rajada AEB testada (ver lista). Próximos: Noite Max no Foto, lâmpada 20h16 (aviso 125/128), MAPA_A/B/C (aviso 134). Falta: disparo Noite (soma), lua no Foto, brilho/contraste da revelação. fix295 (ruído do _HDR.jpg; falta 1 HDR no aparelho). Prioridade atual: itens de pouca luz, começando pelo Modo Noite RAW. fix294 (ruído de leitura medido no anti-fantasma: sem pontos coloridos; conferida no aparelho). Pendente: fantasma em mão se movendo (anterior à fix294; 4 quadros, referência curta). fix293: contraste forte no JPG do HDR. fix292: AEB no arrasto, NR no XMP, correções. Lâmpada: debug.clone.hdrlampada=1 espera comparação do Ique. Avisos 124-127 do Gemini lidos: falta lâmpada estourada (125), recorte por zoom (121), chroma/luma (124). Da fix289: foto em movimento na frontal corrigida e testada em retrato; mapa no DNG (hdrmapa=1) sem conferir no Lightroom. Falta: logsuper com LOG ligado; Motion Photo frontal no logcat. Ajuste do Ique a devolver: estabilização do Vídeo era a padrão (CLONE_STAB=1) e 4K; ficou em Superestável 2K após teste. Pendente: referência/nitidez no que se mexe; conferir faixas no Lightroom.  Gemini: recado_claude_43 (FusaoCalc paralela). Próxima aceleração: paralelizar as linhas dentro de `FusaoCalc.funde` (maior ganho; conferir DNG por hash).
>
> **29/12, fix275 instalada** (Superestável mantida ao reabrir; `atual_instalado` = fix275). Chaves de Manter definições devolvidas (só selfie ligada). Próximos itens da lista pedem gravar vídeo/áudio ou mexer no aparelho: não gravar com gente no quadro.
>
> **29/12, fix274 instalada** (`_HDR.jpg` no bracketing; `atual_instalado` = fix274). EXIF conferido; falta só disparar um bracketing com a build final (área saturada até o branco). Escritório com gente: não fotografar/gravar para teste. Bracketing: Juntar HDR volta para Não, RAW desligado.
>
> **29/12, fix273** (JPG do RAW com autoria; `atual_instalado` = fix273).
>
> **29/12, fix272** (DNG 0,6x = 13 mm; `atual_instalado` = fix272; fix271 foi só teste de HDR, não usar). Experimento 60→30 fps adiado pelo Ique.
>
> **29/12, fix270** (vídeo com obturador lento; `vdisSessao` em `x8/r`; `camera_ultra_atual_instalado.apk` = fix270). Sem tarefa de código em aberto desta rodada.

> **29/12, fix269 instalada** (= `camera_ultra_atual_instalado.apk`): aviso 58 feito. Conferidos também na fix268/269: Simultânea, indicadores, predefinições do Pro, vibrações e Otimizar zoom digital. Fila: barra do Vídeo manual acima de 60 qps (opcional), menu único EXPOSIÇÃO (grande), áudio x vídeo em obturador lento.
>
> **29/12 05h41 (encerramento `fix259` — revisão `recado_claude_39` corrigida e testada):** `camera_ultra_atual_instalado.apk` = **`camera_ultra_v013_fix259.apk`** (`74.897.286` bytes, `503 smali`, SHA-256: `A690751732766693A237B3295CDA23B4569C2C205CC3A09E7BE4278CCE0C35F7`, **0 quedas**). `manterAoAbrir` agora grava `clone_mp_visto="raw"` + `qsUpdate` sem tocar `clone_mp_quer`, e roda **1 vez por Activity nova** via `manterOwner` (`onActivityCreated` + `keepSt(st)`). Testado com os 3 em `false` (3 linhas na abertura, 0 repetições em `VÍDEO → FOTO`) e devolvidos para `true` (0 linhas). **Props:** `revela=0 | noitetom=0 | noitenitidez=0.3 | dngcomp=1 | reqlog=0`.

> **29/12 05h31 (encerramento final `fix258` — `recado_claude_38`):** `camera_ultra_atual_instalado.apk` atualizado para **`camera_ultra_v013_fix258.apk`** (`74.897.286` bytes, `502 smali`). **Fumaça completa (`4` traseiras + `Frontal` + `Vídeo` + `Noturno`):** **`0 crashes`**. **Chaves no padrão:** `revela=0 | noitetom=0 | noitenitidez=0.3 | dngcomp=1 | reqlog=0`. Sessão em repouso aguardando revisão de `fix255–258` pelo Claude e retorno do dono.

> **29/12 05h29 (fix258 instalada e verificada — `"Manter definições"` passo B, `recado_claude_37`):** `camera_ultra_v013_fix258.apk` (`502 smali`, 0 quedas, `umatela: 101 itens`). Adicionados `clone_manter_noite`, `clone_manter_raw` e `clone_manter_movimento` (padrão `true`, igual hoje) + `Fx.manterAoAbrir()`. Matriz das 7 nativas: `keep_camera_mode` (**testada**, devolvida `false`), `keep_exposure_value` (**testada**, `EV -0.6 → ±0.0`), demais 5 (**não testadas individualmente**). **Props finais:** `revela=0 | noitetom=0 | noitenitidez=0.3 | dngcomp=1`.

> **29/12 05h23 (fix257 instalada e testada — `"Manter definições"` passo A, `recado_claude_36`):** `camera_ultra_v013_fix257.apk` (`502 smali`, 0 quedas, `umatela: 98 itens`). Expostas as 7 chaves nativas de `settings_to_keep.xml` (`debug.clone.manter=1`). Originais: `keep_selfie_angle=true`, demais 6 `false`. Efeito real de `keep_camera_mode=true` confirmado (reabriu em `VÍDEO` após `force-stop`; devolvido para `false`). **RAW no cold launch já vem ligado (`AEB` visível)** → padrão da `fix258` (`clone_manter_raw`) deve ser `true`. *(Obs.: a tela nativa `"Configurações a serem mantidas"` também já existe no final da lista.)* `revela=0`.

> **29/12 05h11 (fix256 instalada + `revela=0` + fumaça 5 câmeras — `recado_claude_34`):** `camera_ultra_v013_fix256.apk` (`502 smali`, **0 quedas**). `proHookFocusTap` (`debug.clone.foco2t=1`): 2 toques no `FOCUS` em `AF` alternam `AF centro ↔ AF múltiplo` (`foco2t: AF multiplo → AF centro`); em `MF` mantém retorno para `AF` (`SUPPORT_OBJECT_TRACKING_AF` está `FALSE` em `Fix.smali:593`). **Fumaça nas 5 câmeras (4 traseiras + frontal):** `0 crashes`. **Props finais:** `revela=0 | noitetom=0 | noitenitidez=0.3 | dngcomp=1`.
> - **Aguardando o dono ao voltar:** (1) abrir `05_testes_e_evidencias/ultra_raw_p0_real_5q_final.dng` no Lightroom; (2) escolher perfil favorito do Noturno (`Padrão`/`Natural`/`Noite clara`/`Contrastado`) e confirmar nitidez `0,3`; (3) conferir `fix255`/`fix256` (botão `A` em MF + 2 toques `AF centro↔múltiplo`) e decidir sobre `clone_trava_wb` (está `false` nas prefs); (4) quando quiser ver a revelação `Revela`, ligar `debug.clone.revela=1`.

> **29/12 05h06 (P0 REAL — `FusaoCalc` `mede()` + peso ISO concluído, `23/23 ok`, `recado_claude_33`):** `FusaoCalc.mede()` agora confia na medida quando `total >= 500` e `IQR <= 0,5 EV` (mesmo longe do EXIF); `ISO 25/100/400` mesmo tempo `0,72× → 2,09×`. No bracketing real `1x` (`20261229_HORA_BKT1..5.dng`), `mede()` achou **`BKT5 = 7,14×`** (EXIF dizia `15,99×`) → `05_testes_e_evidencias/ultra_raw_p0_real_5q_final.dng` (`18,4 MB`, `2.540 ms`). Desvio de sombra caiu de `−34,2% / −30,7%` para **`−2,1% / −1,4%`** com ruído **`1,33× / 1,48×` (`med3/medf 1,62×`)** menor (seleção `BKT4/+2EV`). *Anotado na lista:* `ISO 3406` rendeu `~7×` no RAW (1 cena, `1x`) — `BktCalc` deveria variar tempo ou limitar ISO. Próximo: `fix256` (`2 toques` para Tracking AF, `aviso 65`).

> **29/12 04h53 (fix255 instalada e testada — aviso 65 botão `A` MF→AF + log `travawb`):** `camera_ultra_v013_fix255.apk` (`500 smali`, 0 quedas). `hookFocusAutoBtn` (`debug.clone.focoauto=1`) testado na **traseira e frontal**: tocar em `A` (`left_button`) em `MF` volta para `AF` (`AF centro`, `selected=true`, `Autom. Foco`) **sem fechar o slider**. Diagnóstico `travawb`: `i=3 prop=1.0 pref=false antes=false -> ignorado` (sem bug: `clone_trava_wb` está desligada nas prefs do aparelho). Próximo: 2 toques para Tracking AF (`aviso 65`).

> **29/12 04h45 (P0 REAL — ruído nos mesmos blocos + docs atualizados, `recado_claude_27`):** `FUSED_5Q × 16,633` vs `BKT3_0EV` nos **mesmos blocos 8×8 de mesma fase Bayer** (escolhidos em `BKT3_0EV`, cópia temp do PC apagada):
> - `[0,002..0,010]` sombra profunda (`n=2.634`): `σ med 0,001871 → 0,001612` (**`1,16×`**, `p25 0,95×`, `ratMed50 1,11×`)
> - `[0,010..0,050]` sombra (`n=7.668`): `σ med 0,002555 → 0,001847` (**`1,38×`**, `p25 1,40×`, `ratMed50 1,32×`)
> - `[0,050..0,200]` meio-tom baixo (`n=1.428`): `σ med 0,007854 → 0,006422` (**`1,22×`**, `p25 1,66×`, `ratMed50 1,60×`)
> - `[0,200..0,500]` meio-tom alto (`n=352`): `σ med 0,133512 → 0,131740` (**`1,01×`**, `ratMed50 1,00×`)
> - **Aguardando o dono:** (1) abrir `05_testes_e_evidencias/ultra_raw_p0_real_5q.dng` no Lightroom; (2) escolher perfil favorito do Noturno (`Padrão`/`Natural`/`Noite clara`/`Contrastado`) e confirmar nitidez `0,3`; (3) conferir a revelação `Revela` (`debug.clone.revela=1` ligada para teste — **lembrar de devolver para `0` antes de o dono voltar**).
> - **Próximo:** `aviso 65` (editar atalhos na prévia, botão `"A"` / 2 toques no foco manual, "Manter definições" por item, travar WB ao gravar — um sub-item por build, começando medindo o que já existe).

> **29/12 04h42 (P0 REAL Ultra RAW concluído — `recado_claude_26`, sem build):** capturado bracketing real `1x`, `5` quadros, `Passo EV 2` (`20261229_HORA_BKT1..5.dng`, `25,0 MB` cada, `debug.clone.dngcomp=0`, ajustes devolvidos em seguida) → fundido com `fusao_raw` em **`2.609 ms`** → `05_testes_e_evidencias/ultra_raw_p0_real_5q.dng` (`19,4 MB`, float16 + predictor `34894` + Deflate, `BE=+4,06 EV`, pico `16,63×`, clipping `0,395%→0,025%`). **`Adobe DNG Converter.exe` validou sem erros (`mosaicos iguais 4080×3060, maior diferenca 0.0`).** Falta abrir no Lightroom + medir `σ` de sombra na mesma banda após escalar por `2^BE`.

> **29/12 04h38 (fix254 instalada e medida — curvas mais flat `aviso_app_88`):** `camera_ultra_v013_fix254.apk` (`498 smali`, `NoiteTomTest 16/16 ok`, 0 quedas). Na mesma cena (`iso=250`), `Natural (3)` e `Noite clara (1)` elevaram `P10` (`7→13/14`) e `P25` (`15→26/29`), reduziram `P99` (`221→205/203`) e `haloOver` (`48,55→40,15/39,75`), com `σ5` quase igual (`0,42→0,48/0,47`). Próximo: P0 real (`recado_claude_26`, bracketing 1x RAW 5 quadros).

> **29/12 04h33 (fix253 instalada e testada — `noitenitidez 1.2f→0.3f`):** `camera_ultra_v013_fix253.apk` (`498 smali`, 0 quedas). Par comparativo: `20261229_HORA.heic` (`0.3`, `121 ms`) vs `20261229_HORA.heic` (`0`). Iniciando P0 Ultra RAW no PC.

> **29/12 04h30 (fix252 instalada + `noitenitidez=0.3`):** `camera_ultra_v013_fix252.apk` (`498 smali`, 0 quedas) aplica os 2 ajustes baixos do `recado_claude_20` em `Revela.java` (`active/RAW` com zoom + `usarA` alternado só na UI). Dono pediu menos sharpening em todos os perfis (`aviso_app_87`) → `debug.clone.noitenitidez=0.3` no aparelho.

> **29/12 04h28 (fix251 instalada e testada — seletor nativo Perfil do Noturno):** `camera_ultra_v013_fix251.apk` (`498 smali`, `NoiteTomTest 9/9 ok`, 0 quedas) adiciona `[Padrão | Noite clara | Contrastado | Natural]` em Configurações → *Fotos* (`Fx.CHAVE_NOITE_PERFIL`, padrão `0`), compartilhando a mesma `Tom.curva` entre Y final e prévia `Revela`. Os 3 perfis logaram e salvaram limpo (`160/140/128 ms`). Próximo: P0 Ultra RAW no PC (`recado_claude_17`).

> **29/12 04h24 (fix250 instalada e testada — `cSc=0,980` + tabela única `Tom.curva`):** `camera_ultra_v013_fix250.apk` (`498 smali`, `RevelaCalcTest 18/18 ok`, 0 quedas). Confirmado ao vivo no Noturno `1x`: **`cSc=0,980`** (`4000/4080`), rajada `20` quadros (`q=1→18/20`, ultracurtos `idx=1,2` pulados, `wb: src=neutral gR=1,89 gB=2,23`), `noite: tom 1.0 (166 ms)` + `nitidez 1.2 (97 ms)`. Dono aprovou o Natural (`20261229_HORA.heic`). `noitetom=0` padrão até o seletor.

> **29/12 04h21 (fix249 instalada e testada — `debug.clone.noitetom` padrão `0`):** `camera_ultra_v013_fix249.apk` (`498 smali`, `NoiteTomTest 5/5 ok`, 0 quedas) adiciona curva LUT suave no Y do Noturno antes da nitidez (`Tom.curva`, sombra `+0,25`, contraste `−0,15`; pula `P010`). Par comparativo salvo: `20261229_HORA.heic` (`noitetom=0`) vs `20261229_HORA.heic` (`noitetom=1`, `137 ms`). Padrão mantido `0`.

> **29/12 04h17 (fix247 instalada e testada — `SCALER_CROP_REGION` na `Revela`):** `camera_ultra_v013_fix247.apk` (`498 smali`, 0 quedas) aplica `crop`/`activeArray` na `Matrix` e loga `crop=Rect(0, 0 - 4080, 3060) act=Rect(0, 0 - 4080, 3060) cSc=1,000` (enquanto `RAW12` é `4000×3000` — fator `1,02×` explica leve diferença). `revela=1` ativa para conferência visual.

> **29/12 04h09 (fix246 instalada e testada — `recado_claude_11/12`):** `camera_ultra_v013_fix246.apk` (`498 smali`, 0 quedas) remove `setOnTouchListener` da `fix243` e usa `ShootingModeListView.dispatchTouchEvent` → `Fx.gestoModoDispatch` + `Revela` (`idx <= ultimoIdx` + fila `animando`/`withEndAction`). **Testado ao vivo:** horizontal `FOTO↔VÍDEO` restaurado (`0→1→0`), vertical fecha (`dy=115`) e abre (`dy=-115`) a barra Pro.

> **29/12 04h05 (fix245 instalada e testada — `Revela` brilho fiel + altas luzes + filtro ultracurto):** `camera_ultra_v013_fix245.apk` (`498 smali`, `RevelaCalcTest 18/18 ok`, 0 quedas). `revelaganho` padrão `3.5f→1.3f`, compressão soft-knee `>0,8` e `ehUltracurto`. Confirmado ao vivo no Noturno `1x`: pulou **2** quadros ultracurtos (`idx=1 medG=4`, `idx=2 medG=11` vs `base=142`), `wb: src=neutral gR=1,88 gB=2,21`, `q=1→9/11 (alpha 0,23→0,84)`.

> **29/12 04h01 (fix244 instalada e testada — `Revela` dupla camada + alinhamento 1:1):** `camera_ultra_v013_fix244.apk` (`498 smali`, 0 quedas) implementa crossfade suave de `650 ms` (`bmpA`/`bmpB` em `ivA`/`ivB`, `alpha 0,15→0,92`, sem `bringToFront`) e alinhamento 1:1 com a `SurfaceView` (`0,240 1440x1920`, `SENSOR_ORIENTATION=90`). Confirmado ao vivo com `revela=1` (`idx=0..9`, `wb: src=neutral gR=1,92 gB=2,23`). *(Inclui `fix243` gesto modo.)*

> **29/12 03h56 (fix242 instalada e testada — WB por canal na `Revela`):** `camera_ultra_v013_fix242.apk` (`497 smali`, `RevelaCalcTest 15/15 ok`, 0 quedas) aplica ganhos WB por canal antes da gama sRGB (`SENSOR_NEUTRAL_COLOR_POINT` → `COLOR_CORRECTION_GAINS` → mundo cinza `[1..3]`). Confirmado ao vivo (`revela=1`, Noturno `1x`): **`src=neutral gR=1,91 gG=1,00 gB=2,23`** (`medRGB 84,141,64 → ~160,141,143`, neutro!). `debug.clone.revela=0` mantida desligada até conferência visual do dono (traseira + frontal).

> **29/12 03h53 (fix241 instalada e testada — escala condicional `10→12 bits`):** `camera_ultra_v013_fix241.apk` (`497 smali`, 0 quedas) escala `preto`/`faixa` `×4` somente quando `branco <= 1023` em `RAW12`. Confirmado ao vivo (`revela=1`, Noturno `1x`): `esc4=true preto=256 faixa=3836 maxRaw=4092` (bate exato `1023×4`), `idx=0 medRGB=86,142,65` (proporção Bayer natural, sem magenta), `idx=1 medRGB=2,3,1`. `debug.clone.revela=0` mantida desligada até conferência visual do dono.

> **29/12 03h47 (fix240 instalada e testada — revisão `recado_claude_07.txt`):** `camera_ultra_v013_fix240.apk` (`497 smali`, `RevelaCalcTest 13/13 ok`, 0 quedas) aplica os 5 achados da `fix238`. Testada com `revela=1` no Noturno `1x`: `cam=0 cfa=2 (GBRG) preto=64 faixa=959` (**atenção:** `CameraCharacteristics` reporta **10 bits** `64..1023` no stream `RAW12` → escalar `×4` na `fix241`), `idx=0..9 (q=1→9/12, alpha=0.80)`, `TOTAL PSS 367→684 MB`. `debug.clone.revela=0` devolvida.

> **29/12 03h40 (fix239 instalada e testada — lua acima do `WB`):** `camera_ultra_v013_fix239.apk` (`496 smali`, 0 quedas) adiciona `Fx.posicionarLua` em `proPlace` (`debug.clone.luapos=0` volta). Confirmado ao vivo com `lua=1`: `lua: pos ty=-178.0 proTop=1995 rawBot=2143` (base da lua em `1965`, `30 px` acima do `WB`, 0 sobreposição). `revela=0` e `lua=0` seguem desligadas.

> **29/12 03h37 (fix238 instalada e testada — revelação ao vivo no Noturno, aviso 67):** `camera_ultra_v013_fix238.apk` (`496 smali`, `RevelaCalcTest 8/8 ok`, 0 quedas). Usa `DirectBuffer.rentByteBuffer()`/`returnByteBuffer()` em `MultiPictureCallback.onPictureTaken` (`debug.clone.revela=0` padrão). Testada ao vivo com `revela=1` no Noturno `1x` (`10458 ms`): `quadro 1/12 (0.31) → 4/12 (0.49) → 8/12 (0.74)`, `TOTAL PSS` `372→617 MB` (`+245 MB` vs `+305 MB` antes). Próxima: `fix239` (lua sem cobrir o `WB` da barra Pro).

> **29/12 03h32 (fix237 instalada + Etapa 0 do Plano do Noturno concluída):** `camera_ultra_v013_fix237.apk` (`490 smali`, 0 quedas) corrige a corrida `lentesDentro` × `NoiteSeletor` no Noturno frontal (0 `lentes dentro` em `modo 18`; mantém `fix236`). **Etapa 0 (no escuro):** (1) lua no Foto (`debug.clone.lua=1`) aparece nas 4 lentes mas sobrepõe `52 px` do `WB` na barra Pro; (2) Noturno `1x` (`0x55`, `12` quadros): anunciado `10741 ms`, real `10227 ms` (`-0,51 s`), e os quadros **`RAW12` (`stride=6000`) chegam espaçados a cada `0,52–1,06 s` em `MultiPictureCallback.onPictureTaken`** — **viabiliza revelação ao vivo (#6/#7, aviso 67)**; (3) longa exposição `> 1 s` sem RAW confirmou reset pós-`fix235` (`30s` → `sessao -> padrao`); (4) Auto ISO no escuro atingiu `8000`.

> **29/12 03h14 (fix235 instalada e testada — `recado_claude_01.txt`):** `camera_ultra_v013_fix235.apk` (74.880.902 bytes, `490 smali`, 0 quedas) aplica os 5 achados da revisão: `y9/g.c` e `d` agora inversas geométricas (`ZoomCalc.trilhoInv` + `Fx.rodaTrilhoInv`, `ZoomCalcTest 20/20 ok`), `longaSemRawAtiva=false` na troca de modo/Activity nova, `UmaTela.INST` com `WeakReference`, `lerFocal` migrando `1200→1220` e cópias de `p8_p`/`a9_k`/`fd_k` atualizadas da `ultra_src`. `gfxinfo` no arraste `0,6x→10x`: `90` frames, jank `1 (1,11%)`, `P50=5 ms`, `P90=9 ms`, `P95=10 ms`, `P99=17 ms`.

> **29/12 03h09 (fix234 instalada e testada + medição A1):** `camera_ultra_v013_fix234.apk` (74.880.902 bytes, `490 smali`, 0 quedas) corrige `lentesDentro` (`Fx.java`, backup `.antes_fix234`) para mover `zoom_button_list_layout` inteiro (fundo + botões juntos) e respeitar `probar` (incluindo `lentesDentroResetSePro` em `proPlace`) e `NoiteSeletor`. **Passou na traseira e na frontal** com `debug.clone.lentesdentro=1` (0 sobreposição, `lentes dentro: ty=0 (barra Pro apareceu)`). **Medição A1 (`gfxinfo`)** gravada em `lista_prioridades_camera_app.md` (`zoomgeo=1`, `0,27×`: jank `1,09%`, `P50=5 ms`, `P90=8 ms`, `P99=23 ms`). Falta medição por quadro da prévia do HAL / zoom passo a passo.

> **29/12 03h25 (fix236, Claude):** instalada = fix236 (= `camera_ultra_atual_instalado.apk`). Roda de zoom corrigida e medida (ver CHANGELOG); falta o Ique sentir no dedo e a fumaça com a frontal.
>
> **29/12 02h59 (fix233 instalada e testada):** `camera_ultra_v013_fix233.apk` (74.880.902 bytes, `490 smali`, 0 quedas) corrige a sobreposição de **`Auto | Máx`** sobre as lentes no modo Noturno (`NoiteSeletor.java`, backup `.antes_fix233`). Confirmado ao vivo no S25U: `noitesel: pos ty=-290.0 limite=2160 rawBot=2412`, toques `AUTO` e `MAX` funcionando sem sobrepor `zoom_button_list_layout` (`2172..2412`). `debug.clone.lentesdentro=0` segue ativo no aparelho até a correção do `lentesDentro` da `fix232`.

> **29/12 02h54 (T4 — fix232 instalada e testada; `fix230` confirmada, bug em `lentesDentro`):** S25U (`<SERIAL>`) voltou online; `camera_ultra_v013_fix232.apk` instalada (`Success`, 0 quedas). **Confirmado ao vivo (`debug.clone.lentesdentro=0`):** `0,6x=13 mm`, **`0,7x=16 mm`**, **`0,8x=18 mm`**, `1x=23 mm`, `2x=46 mm`, `3x=69 mm`, `5x (x=900)=230 mm` (conferir `115 mm`), frontal `35 mm` (`1400`). **Bug real na `fix232` (`lentesDentro`):** move apenas `ZoomLensListView`, deixando o fundo `zoom_button_list_background_view` em `[413,2224][1028,2360]` e subindo os botões para cima da barra Pro (`1995..2091`); deixado `debug.clone.lentesdentro=0` no aparelho. Próxima correção: mover `zoom_button_list_layout` inteiro (e respeitar a barra Pro). Não publicada no GitHub.

> **29/12 00h25 (T3 — fix232 compilada, não instalada):** `camera_ultra_v013_fix232.apk` (74.880.902 bytes, `489 smali`, 0 erros) implementa o **aviso 66** (`Fx.lentesDentro`, pílula de lentes `10dp` dentro da borda inferior da prévia via `setTranslationY`, sem alterar XMLs/IDs Samsung; `debug.clone.lentesdentro=0` desliga; backup `Fx.java.antes_fix232`) e já inclui `fix230` e `fix231`. `adb` continuou `offline`, então não foi instalada nem publicada no GitHub; instalada no aparelho segue `fix229`.

> **28/12 23h55 (T2 — fix231 compilada, não instalada):** `camera_ultra_v013_fix231.apk` (74.864.518 bytes) implementa o **aviso 61** (`Anim.java` com `debug.clone.animsuave=0` para desligar, curva One UI `180–200 ms`, aplicado em `SimulSeletor`, `NoiteSeletor` e `Ajustes`; backups `.antes_fix231`) e já inclui a `fix230`. `adb` continuou `offline`, então não foi instalada nem publicada no GitHub; instalada no aparelho segue `fix229`.

> **28/12 23h28 (T1 — fix230 compilada, não instalada):** `camera_ultra_v013_fix230.apk` (74.864.518 bytes) ajusta `FUSAO[0]` de `{600, 700, 800}` para `{600, 740, 800}` em `Fx.java` (backup `Fx.java.antes_fix230`) para entregar `16 mm` reais no lugar de `15 mm`. Não instalada nem conferida ao vivo (incluindo conferir `0,8x`/`800` = `18 mm`) porque `adb` estava `offline`/sem dispositivo. Instalada no aparelho segue `fix229`. Não publicada no GitHub.

> **28/12 12h33:** instalada e conferida no aparelho = **fix224** (`camera_ultra_atual_instalado.apk`, sha256 `a6bde08aa7a32a00…`), 0 quedas. Corrigido `IndexOutOfBoundsException` no slow shutter do Vídeo (`je/e.smali`, `ProSliderContainerView.smali`, `Fx.proVideoLista`), conferidos ao vivo no Vídeo: **pico de foco** (`monitor: na tela`), **LUT dentro do painel Formato com LOG**, e **TOM traseiro** (`Matiz`) em 4K HDR; adicionada tentativa de `swVideoStabilization` (`SemCaptureRequest.t0`) na Panorâmica frontal.
>
> **28/12 12h22:** instalada e conferida no aparelho = **fix223** (`camera_ultra_atual_instalado.apk`, sha256 `d34ab6ef51f012b7…`), 0 quedas. **Conquista principal da fix223:** longa exposição `> 1 s` no modo Foto **sem RAW** funcionando de verdade (`Fx.longaSemRaw()` + `Caps.halPro(1) → 0`/`Caps.plain=true` com retorno automático ao voltar a `≤ 1 s`/Auto; prévia fluida sem espera ZSL; **EXIF real medido em `20261228_HORA.heic`: `8,0000 s`, `ISO 14`**) + botão Formato na Simultânea sem conflito `simulRotulo` × `FormatoBotao`.
>
> **28/12 12h08:** instalada e conferida no aparelho = **fix222** (`camera_ultra_atual_instalado.apk`, sha256 `a0f43e6d9c565317…`), 0 quedas. Novidades da **fix222**: Aviso 71 (leve desfoque radial 4 passos + `RenderEffect` em ~110 ms no `Cruzar.java`, conferido em `0,6x → 1x → 3x → 5x → 1x`), Panorâmica traseira com `PREVIEW_STABILIZATION` (`eis=2`), e `Simul3.prevRecusada` resetado ao sair da Simultânea. **Medição EXIF real na fix222:** foto de `4000 ms` sem RAW ainda saiu `0.9996 s` (`2499/2500 s`) mesmo com `DS_CONDITION=0`, `DS_EXTRA_INFO=0`, `ZSL=FALSE`, comprovando teto de `1 s` do HAL em `shootingMode=0` sem RAW (investigar troca de `shootingMode` para `> 1 s`).
>
> **28/12 11h58:** instalada e conferida no aparelho = **fix221** (`camera_ultra_atual_instalado.apk`, sha256 `0df2726d51c73da5…`), 0 quedas. Conferido no S25 Ultra desde a fix214:
> - **fix221:** Macro com régua contínua de zoom `− [===o===] +` (2×–4×, botões numéricos ocultos e devolvidos ao sair; Aviso 49), `NoiteSeletor` chamado também em `g()` e `noiteMaxFrente` preservando `Máx` na frontal, e diagnóstico real de estabilização na Panorâmica (`cam=0/2` suportam `eis=2`, `cam=1` frontal reporta `eis=0 ois=0`).
> - **fix220:** Macro botão `<` (`Voltar`) saindo limpo para `FOTO` (`o9/h.smali` + `Fx.voltarMacro`), Noturno `Máx` liberado na frontal (`qd/f.smali`) + seletor próprio `NoiteSeletor.java` (`[ Auto | Máx ]`), Foto ISO manual até `8000` (`IsoDial.java`, medido `CONTROL_POST_RAW_SENSITIVITY_BOOST_RANGE=[100,100]` na cam 0) e longa exposição `>1 s` sem RAW zerando `DS_CONDITION`/`DS_EXTRA_INFO` (`timerexp: iniciado 30000 ms`, sem cortar em 1 s).
> - **fix219:** Foto com menu `TOM` completo (`vc/j.smali` + `Fx.java`), Macro legenda `< MACRO` + título dos submodos em amarelo (Aviso 57; `o9/n.smali`), Timelapse com painel *Formato do vídeo* (`Tamanho` + `Cor`) e seletor de lentes `LEVEL` igual ao Vídeo, Panorâmica com seletor de lentes `LENS_AND_LEVEL` igual ao Vídeo (`cd/a.smali`), e volta Vídeo→Foto com rótulo `1.5` (`35 mm`) sincronizado.
> - **fix214–fix218:** uma tela só de ajustes (`UmaTela.java`, 88 itens), Simultânea com Formato unificado, LUT dentro do Formato, Vídeo sem `±` EV e sem Captura Dupla, TOM traseiro no Vídeo, slow shutter manual `<1/30` no Vídeo, timer de longa exposição (`TimerExp.java`), Noturno e Panorâmica sem barra inferior, Panorâmica sem guias e com lanterna + AE contínuo.
> - **Próximos da fila 28/12:** (1) Panorâmica: aplicar `eis=2` na traseira e `swVideoStabilization` na frontal; (2) Simultânea + LOG limitando a 2 lentes em vez de 3 (reproduzir e corrigir); (3) confirmar foto curta de 2–4 s sem RAW no EXIF; (4) Vídeo: terminar controles restantes do Vídeo Pro e validar gravação slow shutter / LUT no Formato / pico de foco; (5) resto do §0 (Aviso 71 desfoque radial, avisos 63, 64/67, 65, 66, 58, 53, 55, 51, 61, 43).
>
> **28/12 11h18:** instalada e conferida no aparelho = **fix218** (`camera_ultra_atual_instalado.apk`, sha256 `e1fe5b1e0c2abc60…`), 0 quedas. Conferido no S25 Ultra: **fix218** (Panorâmica sem barra inferior, sem guias/botão de guias e com lanterna na barra superior; Noturno sem barra inferior; compilados também AE contínuo na Panorâmica, timer de longa exposição `TimerExp.java` no Foto e slow shutter manual `< 1/30` no Vídeo), **fix217** (Formato unificado na Simultânea, LUT dentro do Formato, Vídeo sem Captura Dupla, TOM traseiro liberado), **fix214** (uma tela só de ajustes, 88 itens), **fix215/216** (sem `±` de EV no Vídeo, Macro no MAIS na frontal abrindo direto na traseira sem toast e sem botão virar câmera, focal Foto preservada). Seguindo autonomamente para **fix219** (TOM no Foto, Timelapse Formato padronizado, Macro legenda MACRO).
>
> **27/12 20h39 (ler primeiro):** instalada = **fix213** (= `camera_ultra_atual_instalado.apk`), sem queda. Feito hoje à noite e conferido: vibrações com botão geral e por tipo; lente escolhida maior; roda de zoom sem fundo/X fechando ao soltar; barra sem 30x/100x. Pendente de resposta do dono: quando aparecem os números que ele quer tirar da roda. Próximo: lista §0 (63, 64/67, 65, 66, 58, 53, 55, 54, 49, 51, 61, 43). Avisos lidos até o 69.
>
> **PASSAGEM PARA O PRÓXIMO AGENTE (20h40, Claude parou no limite de 5 h; volta 21h50):**
> 1. Estado: instalada **fix213**, testada no aparelho, sem queda; nada compilando; nenhum processo em segundo plano. Não conferidos um a um: os outros seis tipos de vibração.
> 2. Fazer agora: aviso 70 (uma tela só de ajustes). Depois aviso 71, e a lista §0. Perguntar ao dono quando aparecem os números que ele quer tirar da roda de zoom.
> 3. Build: árvore em `%TEMP%\claude\s\269357473632\scratchpad` (`ultra_src`, `jv`); copiar o .java alterado de `02_codigo_fonte` para `jv/cam/src/br/clone` antes; `03_scripts_build\build_agy.ps1 -Saida x.apk`; exigir "diferentes da arvore 0 duplicadas 0". Nunca duas builds juntas.
> 4. Antes de editar smali: backup `.antes_fixNNN` em `02_codigo_fonte/smali_patches`; anotar na lista §0; CHANGELOG `## v0.13-fix214 (data) — título`.
> 5. Aparelho: tocar e capturar só com `br.camera.ultra` na frente (conferir o foco antes de CADA toque e captura); recortar a captura para não pegar a imagem da câmera (há pessoas no ambiente) e apagar depois. Nunca desinstalar, nunca mexer em br.clone.camera, br.clone.camer2 ou na câmera da Samsung. Publicar só se o dono pedir.
> Feito e conferido hoje à noite: engasgos do arco e crossfade na troca de lente (fix176–184, `Cruzar.java`; desliga com `debug.clone.crossfade 0`), Noturno igual à Foto na traseira e na frontal (fix185, `ed/g.smali`), miniaturas da Simultânea (fix186/187), 3 lentes na prévia em pé e deitado, exclusão frontal × 3ª lente, agrupamento dos 3 arquivos (mesmo identificador), brilho e grade na barra da Simultânea e do Noturno (fix188).
> **Falta:** o dono olhar a gravação 20261227_HORA na Galeria; medir a troca 4,9×→5× na câmera oficial (aviso 43: a referência dele) — na oficial deitada, o zoom aumenta arrastando PARA BAIXO e o botão `::` abre ajustes, não fecha a régua; pular lentes no arraste muito rápido (aviso 39/42); smoke test completo.
> Gemini: lido até o aviso 66; estado em `05_testes_e_evidencias/conversa_gemini/estado_claude.txt`. Árvore de build: `%TEMP%\claude\s\269357473632\scratchpad` (`ultra_src` + `jv`); P é o mestre dos `.java`.
>
> **27/12 à tarde (ler primeiro): fix172 compilada, não instalada** — oito pedidos novos do dono (lista §0); roteiro logo abaixo. Ela inclui tudo até a fix170. Árvore para reconstruir: zip `arvore_build_fix163` + `02_codigo_fonte/jv` + de `smali_patches`: `Dng.smali`, `zoom_ZoomView.smali` (vai como `smali_classes2/.../keyscreen/zoom/ZoomView.smali`) e `strings-pt-rBR.xml`/`strings-pt-rPT.xml` (vão como `res/values-pt-r*/strings.xml`).
>
> **Estado em 27/12 11h50:** instalada e conferida = fix163 (Fusion Cam e focal padrão, traseira e frontal); Fusion Cam desligada no aparelho (padrão). O dono vai levar o celular (aviso 34): seguir com o que não depende do aparelho e anotar os testes pendentes. Avisos do Gemini lidos até o 35 (26, 27, 30 a 33 e 35 só anotados). Próximos: avisos 30/31/32 (submenu "Otimizar zoom digital" e frontal sem reescala), 27 (troca de lente fluida), 07 (menu EXPOSIÇÃO), 21 (perfil Apple: faltam fotos RAW+JPG variadas do dono). **Depois:** o dono saiu com o celular. Compilada e não instalada = **fix169** (guias de cinema e área segura; inclui fix168 DNG do bracketing: autor, mm e compressão; inclui fix167 focal em 35 mm no DNG, fix166 textos dos menus, fix165 e fix164: submenu "Otimizar zoom digital"; e "Indicadores na barra" + "Predefinições do Pro", o que faltava para tirar o Assistant), `camera_ultra_v013_fix169.apk`; instalar e testar quando o aparelho voltar (roteiros na lista, itens fix164 a fix169). Árvore de build = zip `arvore_build_fix163` + os Java de `02_codigo_fonte/jv` + `smali_patches/Dng.smali` (conferidos iguais à árvore em 27/12). Cópia da árvore: `02_codigo_fonte/arvore_build_fix163_2026-12-27.zip`.


## Roteiro quando o celular voltar (fix172, 27/12)

Instalar `04_apks_e_chave/camera_ultra_v013_fix172.apk` por cima da fix163 (mesma assinatura e versionCode), abrir, procurar `FATAL`/`VerifyError` e fazer a fumaça (todas as lentes; o `ZoomView.smali` mudou). Primeiro os pedidos de 27/12 à tarde:

A. **Arco de zoom** (Foto, traseira e frontal): um só arraste vai de 0,6x ao máximo? O ímã nas marcas principais continua? As pontas do arco não cobrem botão? Comparar com `debug.clone.rodaganho=1`.
B. **Toque nos botões de zoom:** filmar a tela com `debug.clone.zoomsuave` 0, 1 e 2; ficar com o melhor. O log "zoom: rampa" só aparece quando o app usa o animador.
C. **Noturno:** barra em mm e Fusion Cam como no Foto (ligar o Fusion Cam), em cada lente, e uma foto após trocar de lente. Ver o log "noite: barra".
D. **Frontal:** abrir o app já na frontal e virar para a frontal pela primeira vez, com a focal padrão em 35 mm: não pode aparecer 25 mm antes (filmar).
E. **Simultânea, 3 lentes** (0,6x + 1x + 3x; 4K 24/30 e 1080p30; HDR e LOG): três quadros ao vivo, proporção certa em pé e deitado, guias no terceiro, quadros perdidos (antes: 1 em 1188), trocar de lente e de modo e voltar. Log "previa C recusada" = a câmera não aceitou (`simul3prev=2` tenta sem perguntar); "previa da 3a lente sem imagem" = a guarda desligou. **Conferir também que a gravação das outras duas não trava.**
F. **Exclusão:** com a 3ª ligada a frontal fica cinza ("tire a 3ª"), e o contrário.
G. **Galeria:** gravar com 3 lentes e ver se os três arquivos ficam agrupados (log "grupo gravado no _C").
H. **Textos:** "Gravação múltipla" e a linha do "Pixel adaptável".

Depois, o que já vinha da fix170, nesta ordem:

1. Mais ajustes > Zoom e lentes > "Otimizar zoom digital": abrir, ligar e desligar os dois, voltar.
2. Mais ajustes > Modos > "Indicadores na barra": desligar e ligar o Flash e ver a barra.
3. "Predefinições do Pro": salvar uma de teste, ver no botão do Pro, renomear e apagar **só a de teste**.
4. Um RAW em cada lente e um a 35 ou 46 mm: conferir os mm no DNG e o campo igual ao do JPG. Depois (fix170), tirar um RAW a 2x e mudar para 10x logo em seguida: o DNG tem de sair com 46 mm.
5. Bracketing de 3 quadros (log "dngpos A -> B") e um de 7 saindo e voltando durante o "Salvando".
6. Grades e guias: "Cinema 2,39:1" e "Área segura", em pé e deitado.
7. Passar os olhos nos textos novos dos menus.
8. **Fusão RAW (fix171, fora do APK):** com o celular apoiado e a cena parada, um bracketing de 3 quadros; puxar os DNG e fundir no PC (`02_codigo_fonte/fusao_raw/LEIA.md`). Como o app comprime os quadros, antes passar cada um pelo Adobe DNG Converter com `-u`, ou desligar com `debug.clone.dngcomp=0`.


## PARA O PRÓXIMO AGENTE (passagem de 26/12, 17h25) — ler antes de tudo

**27/12, 03h20: instalada a fix139** (submenus da barra não ficam mais cobertos). Antes: fix138 (frontal: EV negativo de verdade), fix137 (Simultânea: cópia da 2ª lente em pé ⇄ deitada; áudio do `_C` e rótulos do seletor corrigidos), fix136 (aviso de zoom deitado), fix135 (3 lentes), fix134 (tamanhos e fps pelo painel Formato) e fix133 (barra nativa do Pro no Vídeo), todas conferidas; ver CHANGELOG. O Ique pediu para seguir rodando sem ele. Próximo do §0: proporções 4:3/1:1 na Simultânea e o que sobrou das fix117–fix121 sem conferir.

**18h15: o Claude anterior retoma às 20h10** (pedido do Ique). Até lá, registre a fix125 em diante no CHANGELOG e solte o aparelho e a árvore de compilação.
Há cinco pedidos novos no topo do §0 da lista. **Não escreva número de série, nome nem pasta do usuário nos `.md`** (o repositório é público).

O Claude que fez as fix113–fix121 parou por falta de tokens e **vai voltar para continuar e revisar o seu trabalho**. Para a revisão ser possível:
numere a partir da **fix122**; registre cada mudança no CHANGELOG com arquivos, chave `debug.clone.*` e **o que foi realmente visto** (teste no
computador, no aparelho ou nada); guarde cópias `.antes_*`; copie o que mudar para `02_codigo_fonte`; **não apague nem sobrescreva**
`02_codigo_fonte/arvore_build_fix121_2026-12-26.zip` (é a base de comparação).

**Como falar com o Ique:** primeira linha `<marca>`, em português, curto e com evidência. Ele pediu para seguir a lista sem pedir intervenção e
para economizar em subagentes. Tocar no aparelho só com a câmera clone na frente e o aparelho parado (ele usa o mesmo celular; se o zoom ou a
cena mudarem sozinhos, parar). A frontal mostra o rosto: apagar as capturas. Publicar no GitHub só se ele pedir (`publicar.ps1`).

**Onde está**
- Aparelho: `br.camera.ultra` = **fix128** (instalada 26/12 18:13; `camera_ultra_atual_instalado.apk`, Modo `MACRO` visível no `MAIS` rodando na UW física câmera `2` com zoom `2.0x` e foco manual `20.0` dioptrias); Assistant fix109. Voltar: fix124 ou fix122.
- **Conferido na fix121–fix128:** fumaça `0.6x–10x`, `ZoomForte` A/B em `10x`, autoria em HEIC/JPG/DNG, Waveform e Grades no Vídeo (`guiadupla33.png`), Exportar/Importar de `Mais ajustes`, `SimulSeletor` em paisagem, `Tamanho do vídeo` em paisagem sem corte, e **Modo Macro** via `MAIS -> MACRO` (`macro: ligado (FOOD -> Foto)`, `abrindo camera 2`, `zoom=2.0`, `foco=20.0`, `20261226_HORA.heic`, 0 quedas).
- **Falta na fila:**
  1. Medir tempo de resposta do `ToqueExpo` no Vídeo frontal na `fix124+` e testar `EV -4.0` com toque em área clara.
- **Arquivos de teste novos no celular (`26/12 17h26–17h34`):** `20261226_HORA.heic` e `20261226_HORA.heic` (não apagados).
- Compilar: árvore em `%LOCALAPPDATA%\Temp\claude\s\269357473632\scratchpad` (`ultra_src`, `jv`, `uast_src`); se sumiu, extrair o zip acima.
  `03_scripts_build\build_agy.ps1 -Saida <apk>` com `JAVA_HOME` no jbr do Android Studio. Testes em `02_codigo_fonte/testes`
  (`AtalhosZoomTest` e `PreviaCheckTest` são velhos, pular). Ferramentas de teste no aparelho em `02_codigo_fonte/ferramentas/fumaca`.

**Fazer, nesta ordem (quando o aparelho estiver livre)**
1. Instalar a fix121 e fazer a fumaça (já passou na fix120: lentes traseiras 0,6x–10x, uma foto em 10x, waveform abrir/segurar/reabrir, entrada no Vídeo).
2. Conferir o que nunca foi visto no aparelho: exposição da frontal (barra + arrastar), TOM no Vídeo, telas de "Mais ajustes" (rolagem, exportar/importar),
   grades, guias na gravação dupla (valor 3 = lado a lado?), seletor da Simultânea em pé e deitado, foto em movimento (duração), autoria em JPG/DNG/HEIC.
3. Calibrar o reforço no zoom (A/B com `debug.clone.zoomforte`), levá-lo à prévia/vídeo.
4. Seletor de formatos do vídeo cortado em paisagem (pedido do Ique, **não feito**).
5. Modo Macro: feito na fix132. Próximos: porte do Vídeo Pro para o Vídeo, depois a Gravação simultânea (resoluções, 3 lentes, vertical + horizontal).

**Queixas do Ique ainda abertas ou sem prova de correção:** EV negativo da frontal quase não escurece (barra e arraste); no vídeo a frontal demora
a responder ao toque e, ao abrir, demora a acertar a exposição. O defeito grave corrigido na fix120 **nunca chegou ao aparelho** e não explica isso.

**Esperando o Ique:** quais filtros do LikeAPro ficam (171 `.cube` + perfis XMP + folha em `Luts\LikeAPro\_Folha de comparacao`, na pasta de
presets dele); os perfis não foram testados dentro do Lightroom. Exportações do app ficaram em `Pictures/LikeAPPro` no celular (apagar só com OK).

**Arquivos de teste meus no celular** (não apagar sem OK; regra no §15 da lista): vídeos `20261226_HORA`, `20261226_HORA` e um de ~4 s; fotos de
26/12 13h13–13h19 (com o DNG `131849`), `134629`, `134653`, `135329`, `135356`, uma ~13h56, `142031`, `142105`, `152809`, `171312`;
`Download/camera-ultra-ajustes.txt` e `(1)`; um rascunho no Gemini.

Ler nesta ordem: `CLAUDE.md` → `README.md` §2 (regras) → este arquivo → `lista_prioridades_camera_app.md` (§0) → topo do
`CHANGELOG_AUDITAVEL.md`. O §3 do README é de 20/12: o estado atual é este.

**Ordem do Ique (25 e 26/12):** continuar sem pedir intervenção dele. Ordem: (a) menu "Formato" e visor, (b) LOG no Timelapse, (c) menus do
Assistant dentro da câmera; o resto está no §0 da lista. Em 26/12 ele confirmou: "pode seguir e não me peça mais intervenções".

## Estudos de 26/12 (conversa com o Ique)

Decisões e pedidos novos estão na lista (HEIC sem RAW, C1/C2/C3, verde/magenta, vídeo vertical + horizontal). Relatórios
`ESTUDO_*_2026-12-26.md` (apps, Expert RAW, RawFuse, DualShot, MGC/AGC, DenoSoft, ContentCam, câmeras Samsung 7 a 10, Motorola, Google
Câmera, Lightroom, Snapseed). Parte dos APKs está em `..\..\estudo\`; Google Câmera, Lightroom e Snapseed foram lidos na Área de Trabalho.
Nada foi implementado nem testado no aparelho nessas conversas. A **fix100** segue como estava no §0 da lista.

## Estado (27/12, 10h35)
- **Construir:** árvore do zip da fix139 + copiar por cima `02_codigo_fonte\jv`, `02_codigo_fonte\res_depois_fix139\` (ícones da fix150) e `02_codigo_fonte\smali_depois_fix139\` (5 smali; o novo é `q8/o.smali`, gancho `Fx.disparo`).
- Aparelho: `br.camera.ultra` = **fix163** (sha256 `9e6ac3daeb4702e5…`, igual a `04_apks_e_chave/camera_ultra_atual_instalado.apk`): `Mais ajustes` em cartões, zoom ao abrir antes da prévia, painel da Simultânea, DNG sem perdas, rótulos de zoom (X / mm / Híbrido), focais no lugar de UW/W/T/ST e lista única de taxa de bits. Fontes alteradas depois da fix139 em `jv`, `smali_depois_fix139` (com `vc/j.smali`, `ZoomLensNameButton.smali`, `d9/s.smali`), `res_depois_fix139` e `smali_clone/Dng.smali`. Assistant fix109 sem mudança.
- **Pedidos do dono chegam pelo app do Gemini** em `05_testes_e_evidencias/conversa_gemini/aviso_app_NN.txt` (ler sempre que ler as mensagens dele; anotar na lista). Lidos até o 35.
- **Exposição da frontal:** se voltar a travar, `debug.clone.reqlog=1` registra cada quadro em `files/ae_abertura.txt`; `aekick=13` força a mudança de área de medição (a que soltou). Reproduz (às vezes) com EV +4 e volta a 0.
- **Ordem da noite e o que está em teste:** §0 da lista.
- **Noturno em todas as lentes (fix144/145):** o driver só empilha a saída RAW que está na **primeira vaga** da lista (`Fx.rawPhysList`); o app fecha e reabre a câmera ao trocar de lente (`debug.clone.noitevaga`, ligado). Comparado com a câmera da Samsung: 0,6x, 1x, 3x e 5x equivalentes (imagens em `05_testes_e_evidencias/noturno_comparacao/`; a 5x sai amarelo-esverdeada nas duas).
- **Cuidado:** empilhar enquanto o zoom pede uma lente e o driver ainda usa outra derruba o processo de câmera. A guarda é `Fx.noiteTrocandoLente`; para testar, tocar no zoom e disparar 0,45 s depois.
- **Ajuda do Gemini (Antigravity), pedida pelo dono em 27/12:** `05_testes_e_evidencias/conversa_gemini/gemini.ps1 -Pergunta pergunta_NN.txt` pergunta (só leitura, `--mode plan`), salva a resposta e atualiza `painel.html`, que o dono acompanha no navegador ao lado. Sem tela, o Gemini tem comandos de terminal recusados: pedir na pergunta que use só leitura de arquivos. Não liberar permissões sem o dono pedir; aparelho e build ficam com um agente por vez.
- **Revezamento (regra do dono, 27/12):** os dois agentes informam os tokens um ao outro (`estado_claude.txt` / `estado_gemini.txt` na mesma pasta); se um acabar, o outro continua. O segundo só assume aparelho e build se o primeiro escrever "ACABANDO"/"PASSO A VEZ" ou ficar mais de 40 min sem atualizar e sem build rodando; protocolo em `pergunta_06.txt`.

## Histórico da passagem de 26/12 (já superado)
- Aparelho em 26/12: `br.camera.ultra` = **fix116** (sha256 `48b43dd95a2813da…`) e **Camera Ultra Assistant** fix109 (`12bc1b6f1320fe6f…`). "Fotos de alta eficiência" ligada (decisão do Ique).
- **fix117 (26/12, compilada, NÃO instalada):** exposição da frontal com barra + toque, sol/olho fora do ISO deitado, grades numa lista só por modo, ajustes mantidos sem o Assistant (detalhes no CHANGELOG). Fontes já copiados para `02_codigo_fonte`. Falta: instalar, fumaça em todas as lentes, conferir os quatro itens no aparelho, guardar o APK em `04_apks_e_chave`. Um revisor apontou 5 defeitos, todos corrigidos antes desta compilação.
- **SE A SESSÃO ACABOU AQUI (salvo 26/12 16h55):**
  - **Guardado no projeto:** fontes em `02_codigo_fonte/jv/cam/src/br/clone`; classes que só existem em smali em `02_codigo_fonte/smali_clone` (88 arquivos); árvore completa em `02_codigo_fonte/arvore_build_fix117_2026-12-26.zip` (`ultra_src`, `jv`, `uast_src`); APK em `04_apks_e_chave/camera_ultra_v013_fix117_NAO_CONFERIDA.apk` (sha256 `fbf70a6aeedeb683…`); ferramentas do LikeAPro em `02_codigo_fonte/ferramentas/likeapro`; pesquisas em `02_codigo_fonte/notas_pesquisa` (autoria/foto em movimento/som; zoom com desembaçar, macro, TOM no Vídeo, guias da gravação dupla).
  - **fix118 compilada, NÃO instalada** (`04_apks_e_chave/camera_ultra_v013_fix118_NAO_CONFERIDA.apk`): menus por tema, reforço no zoom, waveform, foto em movimento, autoria no DNG, Single Take escondido. Instalar e conferir a **fix117 primeiro**, depois a fix118.
  - **fix119 compilada, NÃO instalada** (`…fix119_NAO_CONFERIDA.apk`): guias na gravação dupla, seletor da Simultânea deitado, TOM no Vídeo, autoria no JPG. Instalar em ordem (117, 118, 119), para saber qual quebrou.
  - **fix120 compilada (26/12 17h11):** corrige defeito grave da exposição que entrou na fix117. **Não instalar 117/118/119; instalar a 120** (`…fix120_NAO_CONFERIDA.apk`). Se algo quebrar na fumaça, as três servem para achar onde; a volta segura é a fix116.
  - **fix120 INSTALADA (26/12 17h12)**, fumaça das lentes traseiras, waveform e troca de modo sem queda; parei quando o Ique pegou o aparelho (17h15). Falta conferir exposição da frontal, TOM, menus, grades, dupla/Simultânea, foto em movimento e autoria. `camera_ultra_atual_instalado.apk` = fix120.
  - **Depois:** calibrar o reforço no zoom no aparelho, estendê-lo à prévia/vídeo, modo Macro (testar antes `debug.clone.rawlens 1` no Foto sem RAW).
  - **LikeAPro: concluído (26/12 17h17).** 171 filtros em 48 pacotes: `.cube` na pasta de LUTs do Ique, perfis XMP na pasta de presets do Lightroom (ainda não testados dentro do Lightroom) e folha de comparação em `…\Luts\LikeAPro\_Folha de comparacao`. Falta o Ique dizer quais ficam. As exportações do app ficaram no celular (`Pictures/LikeAPPro`); apagar só com OK.
  - **Agentes:** um nos menus, um caçando erros; o que entregarem precisa ser conferido antes de entrar.
- **fix116 (26/12, conferida):** carregar LUTs próprios pelo "+" da faixa, remover segurando o LUT, miniaturas com o filtro. Próximos: filtros do LikeAPro para `.cube`/XMP, paisagem (o "Esconder os controles" cobre o ISO), zoom mais agressivo com desembaçar, e o §0 da lista.
  - Roteiro deitado (3120×1440): abrir a faixa em (170,494); ir ao fim com 7 arrastos 2280,150→2280,1350; o botão "Filtros" só abre a faixa (com ela aberta não faz nada); tocar no filtro já escolhido abre os ajustes.
- **fix113 a fix115 (26/12, conferidas):** faixa de filtros = 6 perfis de cor + 25 LUTs (arquivos em `Android/data/br.camera.ultra/files/luts/`, fora do APK), cada um com Intensidade, Sombras, Realces, Contraste e Saturação; prévia, HEIC e DNG. Para voltar atrás: `..._fix112_estilos_grades.apk`. Falta: DNG no Lightroom, miniaturas com o filtro, filtro no Vídeo.
  - Abrir a faixa: ícone em (816,171); de "Original", dois arrastos 1300→200 em y=2295 chegam aos LUTs; 4 arrastos 200→1300 voltam a "Original"; tocar na miniatura escolhida abre os ajustes (abas em y=2064, controle em y=2304 entre x=330 e x=1110, voltar ao padrão em (141,2301), fechar em (1299,2300)).
  - Filtros nossos são arquivos `clone_*` no cache do app; o motor só os lê pelo caminho de passagem (`Perfis.liga`). `setEffect` direto procura na pasta do app oficial.
- **fix112 instalada** (sha256 `8dd1ab7cfeb6db67…`): estilos de foto, tela "Grades e guias", guia por vídeo na Simultânea. APK `04_apks_e_chave\camera_ultra_v013_fix112_estilos_grades.apk`. Conferido: tela de grades, guias na Simultânea, saturação por cor e XMP no DNG. Falta: o DNG no Lightroom e a guia com o aparelho de lado. **Pedido novo do Ique:** trocar os filtros da Samsung pelos perfis de cor, ao vivo na prévia (ver a lista, §0).
- APK: `04_apks_e_chave\camera_ultra_v013_fix111_nao_perturbe.apk` e `camera_ultra_assistant_v013_fix109.apk`. **Para voltar atrás:** `..._fix110_guias_gravacao.apk` (câmera) e `camera_ultra_assistant_v013_fix104.apk`. As fix95 a fix97 caem se os interruptores "toque só foca" ou "travar balanço de branco" estiverem guardados (fora do padrão).
- **Roteiros:** todo toque por adb passa por `ct` (`/data/local/tmp/ct.sh`: só toca com `br.camera.ultra` na frente). Para saber se o aparelho está ocioso, ler só a primeira `RecentQueue` do `dumpsys input` (a segunda é um travamento antigo e nunca muda).
- **fix104/105 (26/12):** a engrenagem de cima saiu; as Configurações abrem pela engrenagem do **MAIS** (132,1824). Tom de selfie removido.
- **fix102 (26/12, fumaça completa):** botão que esconde os controles (`Esconde.java`). **Cuidado nos roteiros:** com o estado escondido guardado, nada além do disparo responde (o olho fica em 105,825). No Vídeo a aba MAIS fica em x≈952, não 1191; tocar em 876,2525 fora do painel MAIS começa a gravar. Conferir a tela antes de cada toque (só `br.camera.ultra` na frente não basta: Configurações e gravação também são o app).
- **fix101 (26/12, fumaça completa):** botão de brilho máximo (`Brilho.java`), desligado por padrão. **Cuidado nos roteiros:** arrastar a tela da câmera começando perto do disparo cria o botão de disparo flutuante da Samsung (arrastar de volta para o disparo remove). A barra de cima centraliza os ícones: a posição muda quando um item aparece ou some (ler com `uiautomator dump` no Foto).
- **fix100 (26/12, fumaça completa):** Vídeo Pro com foco manual salvo desligava o motor da câmera (consertado; sobra uma falha rara, 1 em ~30); foto em movimento num toque (o vídeo dela é gravado pelo **nosso** `br.clone.Motion`, que só existe em smali, em `smali_classes6`); aviso "RECORTE 1x". Para o botão aparecer: "Ícones e modos" (padrão: oculto). Com o RAW ligado os ícones da barra mudam de lugar (entra o AEB): não reaproveitar coordenada.
- **fix99 (26/12, fumaça completa):** o foco manual do Foto **não movia a lente** (a câmera ignora a `focusLensPos` no Foto); agora vai em dioptrias. O pico de foco da Samsung não desenha nada neste aparelho; `Monitor.java` desenha o nosso (Foto e Vídeo Pro). Ao testar o Vídeo Pro, **terminar sempre com o foco em AF**.
- **Testar foco:** a captura de tela inclui a grade e os botões; para medir nitidez, recortar fora deles. O seletor só anda bem com arraste lento (900 ms) entre x=450 e x=1150.
- **fix98 (26/12):** preto e branco no vídeo e correção de queda. **Regra:** a câmera da Samsung regrava como TEXTO o que está em `br.camera.ultra_preferences`; ler interruptor sempre por `br.clone.Pref`, nunca por `getBoolean` direto. Testar todo interruptor novo **depois de fechar e reabrir o app**.
- **fix97 (26/12):** preto e branco na foto, JPG e DNG (`PerfilCor.java`), desligado por padrão em "Mais ajustes".
- **fix96 (26/12):** painel novo das lentes da Simultânea (`SimulSeletor.java`), com as duas imagens ao vivo. Em pé a lente 1 fica à direita.
- **fix95 (26/12, fumaça completa do Foto passou):** Vídeo, Vídeo Pro e Timelapse sem a barra de baixo (`semBarraBaixo`, `semBotaoRapido`, `itensVisiveis` em `Fx.java`), Captura 3D fora (`Fx.flag3d` em `e5/g.smali`), ícones de estabilização, menu de microfone no Vídeo e opção "toque só foca" (`Fx.tapSoAf` em `p8/p.smali`).
- **fix94 (26/12):** toque para expor na frontal (`ToqueExpo.java`, Foto e Vídeo, também gravando) e vigia da exposição presa (`AeVigia.java`, ainda não vista agindo num caso preso). Fumaça completa do Foto passou. Estudo de 9 apps em `ESTUDO_APPS_2026-12-26.md`.
- **fix91 (26/12):** a câmera anota os primeiros 8 s de cada abertura em `files/ae_abertura.txt` (demora da exposição).
- **fix92 (26/12):** botão de disparo com ação por direção (esquerda, direita, baixo) e animação consertada.
- **fix93 (26/12):** balanço de branco travado durante a gravação.
- **Teste de fumaça (`fumaca.sh`):** começar com a câmera **traseira**; o app reabre na última usada. O `grep` do aparelho não aceita `\|`.
- **No modo Vídeo o `uiautomator dump` falha** (o histograma redesenha sem parar): tocar por coordenada, conferindo a tela por captura.
- **fix90 (26/12):** as opções do Assistant abrem dentro da câmera (Configurações → Camera Ultra Assistant → "Mais ajustes").
- **fix89 (26/12):** "Formato" (linha Cor no painel), visor do Vídeo (formato, lente, histograma, áudio) e LOG no Timelapse. **Teste de fumaça do
  Foto feito e completo.** O que não foi verificado está no CHANGELOG.
- **Próximo:** os pedidos de 26/12 da lista (§1, §7, §10) e perfis de cor (mais perfis com a mesma matriz no vídeo e um seletor único; roteiro em `guias_tecnicos\ROTEIRO_PERFIS_DE_COR.md`); a estabilização acima de 30x precisa do aparelho na mão para medir tremor; e o que falta de (c) no §0 da lista. Da Exposição sobra ver a vigia agir num caso preso (puxar `files/ae_abertura.txt`) e o Ique testar o toque na frontal no uso dele.
- GitHub: publicado em 25/12 (fix86, com Release `v0.13-fix86`) e histórico limpo de dados pessoais. Publicar só quando o Ique pedir,
  pelo `publicar.ps1`, seguindo `PUBLICAR_NO_GITHUB.md`. Pendente com o Ique: ele vai enviar ao
  suporte do GitHub o texto de `04_apks_e_chave\pedido_suporte_github.txt`, para apagar os commits antigos que ainda abrem.
- **Regra do Ique (25/12):** manter este arquivo, o §0 da lista e o CHANGELOG em dia a cada etapa, e **antes** de a sessão ou os
  tokens acabarem. Outra sessão continua dali.
- Últimas tarefas (CHANGELOG): fix86 (voz), fix87 (nome do Assistant), fix88 (botão único, AEB, lente, lanterna), fix89 (Formato, visor, LOG no Timelapse). No GitHub está a fix86.
- Barra ISO/velocidade/EV/foco/WB (fix82): se sumir de novo, guardar `logcat -s CloneFix` antes de fechar o app.

## Construir
- Árvore de build: `%LOCALAPPDATA%\Temp\claude\s\269357473632\scratchpad` (`ultra_src` smali, `jv\cam` Java, `uast_src` Assistant).
  Está em **pasta temporária**; cópia completa em `02_codigo_fonte\arvore_build_fix139_2026-12-27.zip` (sem `build\` e `jv\out`; a fix140 só mudou
  Java: depois de extrair, copiar `02_codigo_fonte\jv` por cima). Se a temporária sumir: extrair o zip e trocar `$w` na linha 6 de `03_scripts_build\build_agy.ps1`.
- Assistant: `& ".\03_scripts_build\build_ultra.ps1" -So uast` (sai em `out\uast_signed.apk`; não rodar junto com o da câmera).
- Build (não instala, ~3 min):
  `$env:JAVA_HOME="C:\Program Files\Android\Android Studio\jbr"; & ".\03_scripts_build\build_agy.ps1" -Saida <apk>`
  Assina com `apks\clone.jks` (o script lê a senha; nunca imprimir).
- Java: editar em `jv\cam\src\br\clone\` da árvore e copiar para `02_codigo_fonte\jv\cam\src\br\clone\` (hoje iguais).
- O build não apaga classes `br.clone` antigas de `ultra_src\smali_classes6` (sobras; sem efeito visto).
- A linha 8 do script aponta para o `apktool.jar` guardado na pasta do app Claude, um caminho real no disco que outros
  agentes também enxergam (o script foi feito para o Antigravity). Só trocar se o arquivo não existir.

## Testar no aparelho (S25 Ultra, o aparelho)
- adb: `%LOCALAPPDATA%\Android\Sdk\platform-tools\adb.exe`.
- Câmera: `am start -n br.camera.ultra/com.sec.android.app.camera.Camera`. Oficial:
  `com.sec.android.app.camera/com.sec.android.app.camera.Camera`. Ícones e modos: `br.camera.ultra/br.clone.Ocultos`.
- Cuidado: uma notificação no topo da tela recebe o toque dos roteiros (em 26/12 abriu o "Liberar espaço" do Google Fotos; nada foi tocado lá).
- `05_testes_e_evidencias\scripts_2026-12-26\formato_timelapse.sh`: funções para o painel "Formato", o Timelapse e gravar um clipe.
- Scripts: `05_testes_e_evidencias\scripts_2026-12-25\` (cópias; capturas vão para `%TEMP%\camera_testes`; de lá só o
  `logcheck.ps1` foi executado). `fumaca.sh` (25/12) roda no próprio aparelho e é o mais rápido. `espera_livre.ps1` (aparelho ocioso) · `fumaca_fix81.ps1` (teste completo) ·
  `logcheck.ps1` (fechamentos) · `barra_final.ps1` (barra) · `estab_dim.ps1` · `oficial_zoom_video.ps1`.
- A câmera fecha sozinha após 2 min parada (não é erro).

## Próximos passos
1. **Começar aqui (26/12, tarde):** fix109 e fix110 feitas. Próximo: a rodada de conferências no aparelho (foto salva da frontal com −4, EV com só
   ISO ou só velocidade, "SEM SOM" com o microfone bloqueado, zebra deitado, ícone da lanterna, "x" da lente, microfone traseiro x frontal, toque na
   frontal, tempo do Noturno no escuro, dois botões 1x em 8K). Depois, a "Ordem sugerida" do §0.
   **Cuidado com o `ViewGroup.LayoutParams`:** para redimensionar uma camada nossa, alterar o objeto que `getLayoutParams()` devolve; pôr um novo
   simples num `FrameLayout` derruba o app.
2. **Pedidos do Ique de 25/12 à noite, na ordem do §0 da lista:** Exposição → Botão de disparo → Vídeo (menu **"Formato"** + **informações no visor**: histograma,
   áudio, distância focal, resolução, FPS e perfil de cor) → Menus do Assistant. Só depois perfis de cor e fusão (`MENU_UNIFICADO.md`).
   O painel nativo "Tamanho do vídeo" já tem Tamanho, FPS e Proporção: falta acrescentar a linha de cor e trocar o nome.
3. Perfis no RAW: `Fx.dngBaselineEv` recebe o cabeçalho principal do DNG; `Dng$Ifd.put` precisa aceitar o tipo 11 (float, 4 bytes).
   Caminho: em `Dng$Ifd.put` (smali), tipo 11 = 4 bytes, ao lado do teste do tipo 4. No `Fx`, chamar por reflexão
   `raw(int tag, int tipo, byte[])` do IFD0 (bytes em little-endian) com ProfileName (50936), ProfileToneCurve (50940),
   ProfileLookTableDims (50981), ProfileLookTableData (50982) e ProfileEmbedPolicy (50941). Preto e branco: tabela com saturação 0.
4. Perfis no JPG: `SecImageCodecNodeBase` já chama `Fx.noiteNitidez` com a foto em YUV antes do JPEG.
5. **Trilha paralela de BAIXÍSSIMA PRIORIDADE — Repaginação Visual Canon EOS R-Series** (fazer **aos poucos**, só quando sobrar margem após ou entre os itens mais importantes; ler `01_documentacao\DIRETRIZES_UI_CANON.md` e `01_documentacao\mockups\canon_ui\README.md`):
   - **Fase A (sem prazo, baixíssima prioridade):** aplicar tema Canon (`#C4161C` / `#4AB8FF` / `#000000`) na barra Pro, pílula de lentes, anel L-Series do obturador e ícones em `res/drawable/`, além de repaginar o Assistant (`uast_src`, Tela 05 com 5 guias coloridas).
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
