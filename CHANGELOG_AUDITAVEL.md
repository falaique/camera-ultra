# Changelog Auditável — Projeto Câmera Ultra (`br.camera.ultra`)

**Dispositivo alvo:** Samsung Galaxy S25 Ultra (`SM-S938B`, Android 17 / API 37, sem root)  
**Pacotes ativos:** `br.camera.ultra` + `br.camera.ultraassistant` (assinados com `clone.jks`)  
**Regra de auditoria:** Cada versão registra data/hora, objetivo, arquivos Java/Smali alterados, backups criados, chave de desligamento (`debug.clone.*`), APK gerado e **status real de verificação no aparelho** (separando o que foi medido do que ainda não foi).

---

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
- **Limite:** o GitHub ainda abre commits antigos a quem tiver o endereço exato, até a limpeza automática dele.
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
- **Status:** Compilado e instalado em `<SERIAL>`; pendente teste do usuário clicando a foto com Aprimoramento de Foco ativo e verificação da luazinha (Noturno automático) em cena escura sem objeto próximo.

---

## v0.13-fix2-noite-fe — 21/12/2026 16:34 *(INSTALADO e verificado no aparelho)*
- **APK:** `04_apks_e_chave/camera_ultra_v013_fix2_noite_fe.apk` (= `camera_ultra_atual_instalado.apk`).
- **Objetivo:**
  1. Corrigir o Modo Noturno dedicado nas lentes não-1x (`0.6x`, `3x`, `5x`) no ponto real de chamada (`ProcessingPhotoMakerBase.takePostProcessingPicture`), já que o gancho anterior em `SuperNightPhotoMaker.takePicture` não era atingido durante captura noturna multi-quadros no escuro (`runningPhysicalId=58` causando `SIGSEGV` em `vendor.samsung.hardware.camera.provider-service_64`).
  2. Remover o bloqueio `0.6f` em `Fx.macroReq` para `focusEnhancerActive`, que estava causando `SIGABRT (out_of_range vector)` ao fotografar com Aprimoramento de Foco ativo e desabilitando a luazinha (Modo Noturno automático) em cenas escuras próximas (`availablePhotoNightZoomRatioRange = [1.0, 9.9]`).
- **Alterações:**
  - `smali_classes2/com/samsung/android/camera/core2/maker/ProcessingPhotoMakerBase.smali` (backup `02_codigo_fonte/smali_patches/ProcessingPhotoMakerBase.smali.antes_nightfix.smali`): adicionado `Fx.nightPatch(DynamicShotInfo)` antes de `takeProcessingPictureInternal` em `takePostProcessingPicture` (`linha 5644`). Quando `dsMode` está em `0x50..0x5F` (SuperNight) e `runningPhysicalId` (`e`) != `"56"` (`0.6x`/`3x`/`5x`), zera `a/b/c` (`dsMode = SINGLE`) para evitar `RAW_CAPTURE` `4000x3000` incompatível com os sensores secundários.
  - `02_codigo_fonte/jv/Fx.java`: removido o desvio `0.6f` / `SCALER_CROP_REGION` de `focusEnhancerActive` dentro de `Fx.macroReq`; adicionado `Fx.nightPatch(Object)`.
- **Verificado no aparelho (`<SERIAL>`):**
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
- **Verificado no aparelho (`<SERIAL>`):**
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
- **Verificado no aparelho (`<SERIAL>`):**
  - Ícone `PRO` (`Modo Pro @ 172,116`) visível no canto superior da barra do modo Foto; ao tocar, abre o modo Pro (`changeShootingMode: shootingModeId=3`).

---

## v0.13-autoraw-off-a20r — 21/12/2026 10:34 *(INSTALADO e verificado no aparelho)*
- **APK:** `04_apks_e_chave/camera_ultra_autoraw_off_a20r.apk` (= `camera_ultra_atual_instalado.apk`).
- **Objetivo:** Remover toda possibilidade de RAW no modo Foto automático (`Caps.appMode == 0`), deixando o RAW exclusivo do modo Pro.
- **Alterações:**
  - `02_codigo_fonte/jv/Fx.java`: removido `PICTURE_FORMAT_INDICATOR_MENU` / `PICTURE_FORMAT_INDICATOR` da barra superior e do `qsForceShow` em `Caps.appMode == 0` (traseira e frontal), zerando `PICTURE_FORMAT_INDICATOR = 0` se estivesse salvo como ativo; `rawPhysActive()` e `rawZoomMode()` desativados (`false`) para manter sempre a barra padrão `.6 | 1 | 1.5 | 2 | 3 | 5` e `BACK_SEAMLESS_ZOOM` em JPG.
  - `smali_classes6/br/clone/Raw.smali`: bloqueado o plano de captura RAW quando `Caps.auto` (`appMode == 0`) em `Raw.plan()`.
- **Verificado no aparelho (`<SERIAL>`):**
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
- **Verificado no aparelho (`<SERIAL>`):**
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
- **Verificado no aparelho (`<SERIAL>`):**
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
- **Verificado no aparelho (`<SERIAL>`):**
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
- **Verificado no S25 Ultra (`<SERIAL>`):**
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
- **Verificado no S25 Ultra (`<SERIAL>`):**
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
