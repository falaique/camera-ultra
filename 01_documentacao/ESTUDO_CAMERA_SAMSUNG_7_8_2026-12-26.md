# Câmera Samsung 7.5.86, 8.0.18.16 e 8.5.06.45: recursos que sumiram (26/12)

Estudo estático (jadx). Nada foi executado nem testado no aparelho. **[V]** visto nos APKs; **[S]** suposição ou conhecimento geral.
"Base atual" = APK do clone decompilado em 18/12; a ausência foi conferida por textos, não por uso. Para o item 4 e o 5 consultei também os textos das versões 9.0 e 10.0 (o estudo delas é outro documento).
Custo: **P** dias, **M** 1 a 2 semanas, **G** mais que isso.

## 1. Regra geral de implementação

- 7.5 e 8.0 não têm biblioteca de imagem própria: quase todo modo é pedido à HAL pela biblioteca de sistema `semcamera` (`SemCamera`, parâmetros `shot-mode`, `scene-mode`, listeners). **[V]** Esse caminho não serve para nós: depende de framework e HAL da época.
- A 8.5 já traz a camada `core2` (Camera2 com chaves `samsung.android.*`) e bibliotecas no APK. **[V]**
- Trazer de volta = **refazer a ideia** em Camera2 + nosso processamento. Sem copiar código nem arte.

## 2. Itens prioritários

### 2.1 Modo Esporte
- **Versões:** 7.5, 8.0, 8.5 (e 9.0/10.0 pelos textos). Fora da base atual. **[V]**
- **Como funciona:** modo de cena para assunto em movimento. A classe do modo quase só repassa o disparo; o trabalho é da HAL (`scene-mode`; na 8.5 há `CONTROL_SCENE_MODE_SPORTS = 13` e `SHOOTING_MODE_SPORTS = 15`). **[V]**
- **Volta:** viável. Camera2: prioridade de obturador (ex.: 1/1000 s com ISO automático feito por nós), AF contínuo, rajada. A cena padrão `CONTROL_SCENE_MODE_SPORTS` só vale se a HAL do S25 Ultra anunciar (não conferido). **Custo P a M.**

### 2.2 Tour virtual
- **Versões:** 7.5 referencia um modo externo (`virtualtour.VirtualTourActivity`), com ícone próprio. Na 7.5 a 9.0 há constantes SEF `VirtualTour_Info` e `VirtualTour_%03d`. **[V]**
- **Código de captura: não achado.** Era um modo baixável à parte, fora destes APKs. **[V]**
- **Como funcionava:** a pessoa anda pelo ambiente e o app grava uma sequência de fotos navegável como passeio; as fotos vão dentro do mesmo arquivo (SEF). Fluxo de captura **[S]**.
- **Volta:** ideia viável em Java: guiar passos e direção por sensores (ou ARCore), gravar as fotos e um índice, e fazer visualizador próprio. **Custo G.** A Galeria atual não deve abrir o formato antigo **[S]**.
- Não confundir com **Foto virtual** (`virtualshot`, 7.5 e 8.0): girar em volta de um objeto. A HAL recebia a orientação e montava. **[V]**

### 2.3 Super câmera lenta (super slow-mo)
- **Versões:** aparece na 8.0, segue na 8.5, 9.0 e 10.0. **O texto do modo ainda existe na base atual** (`SM_SUPER_SLOW_VIDEO`), então não dá para chamar de removido do app; se o modo aparece no S25 Ultra não foi conferido. **[V]**
- **Como funciona:** rajada curta em altíssima taxa gravada pela HAL/sensor (ajuda cita 0,4 s a 480 fps; máximo em HD de 200 ms). 8.0 e 8.5 têm disparo único ou vários, manual ou por detecção de movimento num quadrado (chaves `CONTROL_SUPER_SLOW_MOTION_*`). **[V]**
- **Volta:** 960 fps não (o projeto já registrou que o hardware não tem). Viável: 1080p240 ou 4K120 via sessão de alta velocidade + interpolação, e o **disparo por movimento** (diferença entre quadros da prévia) com buffer circular. **Custo M** (interpolação boa: **G**).

### 2.4 Desfoques diferentes no Retrato
| Versão | Opções (textos) |
|---|---|
| 7.5, 8.0, 8.5 | Foco dinâmico só com intensidade do desfoque; filtro "Mancha oval" (7.5 e 8.0); "Desfoque radial" do modo Comida |
| 9.0 | Desfoque, Ponto de cor, Mono, Luz lateral, Vintage, Giro, Zoom |
| 10.0 | os da 9.0 + Círculo grande, Glitch, Artify; a tabela interna também tem "bokeh lens" e "stage light" |
| Base atual | Desfocar, Círculo grande, Ponto de cor, Distorção (glitch), Mono alto e baixo, Girar, Zoom, Estúdio, Fundo |

Tudo **[V]**. Pelos textos, faltam na base atual: **Luz lateral, Vintage e Artify**.
- **Como funciona:** mapa de profundidade + efeito na HAL/biblioteca (`BOKEH_SPECIAL_EFFECT_*` na 10.0; `libsrib_outfocus` na 8.5). **[V]**
- **Volta:** shader próprio sobre segmentação/profundidade: disco, anéis, formas (coração, estrela), giro, zoom, luz lateral. Na prévia precisa de GPU. **Custo M** na foto, **G** na prévia e no vídeo.

### 2.5 Vídeo retrato com efeito Glitch
- **Versões:** nas minhas três, **não achado**. "Live Focus Video" aparece nos textos da 9.0 e 10.0; o texto de Glitch só na 10.0. A base atual tem Vídeo retrato e o texto "Distorção". **[V]**
- **Situação:** pelas notas do projeto, as chaves nativas de Glitch e Color Point não funcionam no nosso app. Ou seja, o recurso não sumiu do original: falta para o clone.
- **Volta:** máscara de pessoa por quadro + shader (deslocamento de canais RGB, fatias horizontais, ruído) só no fundo, na prévia e no encoder. **Custo M** (depende da máscara em tempo real já pronta; senão **G**).

### 2.6 Retrato de uma lente, só de perto: **Foco seletivo** (confirmado)
- **Versões:** 7.5, 8.0, 8.5 e, pelos textos, 9.0 e 10.0. Fora da base atual. **[V]**
- **Distância:** o texto manda tocar num objeto **a menos de 50 cm** e disparar. **[V]**
- **Fluxo [V]:** toque/AF, trava de AE/AWB, disparo pedindo saída para arquivo; a HAL informa o progresso da captura em **2 passos** (`MAX_IMAGE_COUNT = 2`) e depois o do processamento; aceita temporizador, gesto e sensor cardíaco; grava com dados SEF na pasta de Foco seletivo.
- **Erros tratados [V]:** assunto fora de foco, longe demais, sem assunto separável (segmentação), falha ao salvar.
- **Posições de foco:** quem escolhe é a HAL; não estão no APK. **[V]** Provável: uma no objeto e outra longe. **[S]** A Galeria oferecia foco perto, longe ou tudo nítido. **[S]**
- **Biblioteca de fusão:** **não achada** no APK (7.5 e 8.0 não têm nenhuma; o processamento é do sistema). **[V]**
- **Uma lente sem foco físico:** a 8.0 tem ainda `SelfieFocus`, `SelfieFocusLite` e `RearFocusLite` ("aponte para um rosto, à distância de um braço"), que são desfoque por software em rosto. **[V]**
- **Refazer com Camera2:**
  1. AF no toque; ler `LENS_FOCUS_DISTANCE` (dioptrias). Abaixo de 2 D (mais de 50 cm), avisar.
  2. Travar AE/AWB, `AF_MODE_OFF`, rajada: quadro A no objeto, B no fundo (perto de 0 D); opcional um C intermediário.
  3. Alinhar A e B corrigindo o "respiro" de foco (escala) e o tremor.
  4. Mapa de nitidez (Laplaciano) entre A e B = máscara do objeto, refinada pelas bordas.
  5. Saídas: foco perto (objeto de A + fundo de B desfocado mais forte), foco longe (B), tudo nítido (pixel mais nítido).
  6. Editor nosso para escolher e regular a força; guardar os quadros originais.
- **Riscos:** objeto em movimento, halo na borda, e se a lente realmente percorre o foco em manual (medir por lente; checar `LENS_INFO_MINIMUM_FOCUS_DISTANCE`). Aproveita a varredura do modo BETA e o estudo de empilhamento (RawFuse). **Custo M.**

## HDR antigo (o do Galaxy Tab S de 2016, provável Tab S2)

Não temos o APK do tablet; que o modo lembrado seja o **Tom rico** é **[S]**.

| Modo | Versões | O que era | Quadros e exposições |
|---|---|---|---|
| **HDR (Tom rico / Rich tone)** | 7.5, 8.0 (modo próprio; flags para traseira e frontal) | "Várias fotos em várias exposições, combinadas em cores suaves e ricas" **[V]** | **Não estão no APK** (a HAL decide) **[V]** |
| HDR automático "Lite" | 7.5, 8.0, 8.5 (flag) | No Foto, se a cena pede HDR, sem efeito e sem flash disparando: modo multiquadro 5 da HAL **[V]** | Não expostos |
| HDR em tempo real (RT HDR / Live HDR), o provável "HDR ao vivo" **[S]** | 7.5 a 8.5 | Chave desligado/automático/ligado aplicada na prévia; na 8.5 `LIVE_HDR_MODE` **[V]** | Feito no sensor/HAL **[S]** |
| HDR multiquadro ArcSoft (`MfHdr`) | 8.5 | Nó de processamento no caminho Camera2 **[V]** | **3 quadros: EV 0, -2, +1** **[V]** (unidade em EV: **[S]**) |
| HDR de pouca luz (`LlHdr`) | 8.5 | Idem **[V]** | **4 quadros: 0, 0, 0, -3** **[V]** |

- **Original junto:** sim, no Tom rico. Opção "Salvar como": só o HDR, ou HDR + original. **[V]**
- **Onde fundia (7.5/8.0):** na HAL. O app só liga `hdr-mode=1`, escolhe o que salvar (`setHdrSavingMode`) e recebe o progresso. **[V]** Na 8.5 há nós `ArcMfHdrNode` e `SribHdrNode`, mas a biblioteca nativa de HDR não está no APK. **[V]**
- **Por que podia parecer melhor [S]:** junta fotos inteiras com exposições diferentes, com mais tempo de processamento, em vez do ajuste em tempo real.
- **Reproduzir no app:** o algoritmo antigo não dá para copiar (está no sistema do tablet). Dá para fazer um modo "Tom rico": rajada 0 / -2 / +1 EV (ou RAW, aproveitando o bracketing em DNG do projeto), alinhar, remover fantasmas, fusão de exposições (Mertens, em Java/C++ ou GPU), curva suave com contraste local moderado, salvar HDR + original (e Ultra HDR opcional). **Custo M.** Para calibrar o visual, comparar com fotos antigas do tablet, se houver.

## 3. Outros recursos (fora da base atual, salvo indicação)

| Recurso | Versões | O que fazia / como | Volta | Custo |
|---|---|---|---|---|
| Som e foto | 7.5, 8.0 | Foto com som: "pré" (segundos anteriores) ou "pós"; `AudioRecord` no app, áudio dentro do JPEG (SEF) | Sim: buffer circular de áudio; salvar como faixa/anexo próprio | M |
| GIF animado (modo) | 7.5, 8.0 | Rajada e codificador nativo (Quram). A base atual já tem GIF pelo disparo | Modo com prévia, velocidade e vai-e-volta | P |
| Colagem de vídeo | 7.5, 8.0 | Grade ou série, 3 a 15 s, proporção 1:1 ou 4:3, desfazer; `MediaRecorder` | Sim | M a G |
| Selfie com a câmera traseira | 7.5, 8.0 | Detecta rosto, guia por bipe e dispara | Sim | P |
| Guia de voz de enquadramento | 7.5, 8.0 | "Incline para cima", "mova para a esquerda" | Sim (rosto + TTS), bom para acessibilidade | P |
| Selfie no espelho | 7.5, 8.0 | Usa a traseira no espelho, com aviso luminoso (Smart Glow: hardware) | Ideia sim, com aviso sonoro | P |
| Tocar na tela para tirar selfie | 7.5, 8.0 | Java | Sim; já há pedido parecido na lista | P |
| Sensor cardíaco como disparador | 7.5, 8.0 | Sensor traseiro | Inviável (hardware) | - |
| Temporizador que tira 3 fotos | 7.5, 8.0 | Java | Sim, com nº e intervalo | P |
| Detecção de falhas | 8.0, 8.5 | Avisa olho fechado, rosto borrado, contraluz, lente suja | Sim com rosto/nitidez; lente suja é chave da HAL (`lensDirtyDetect`) | M |
| Editor de tom (Suave, Vívido, Brisa, Nostálgico, Sereno) | 8.5 | Predefinições com temperatura, matiz, contraste, saturação, realce, sombra | Sim, como predefinições nossas (nomes e valores próprios) | M |
| Maquiagem e predefinições de selfie | 7.5 a 8.5 | Lábios, sobrancelha, cílios, contorno; bibliotecas nativas na 8.5 | Só com pontos faciais nossos | G |
| Desfoque radial do modo Comida | 7.5 a 8.5 (texto até 10.0) | Toque escolhe a região; HAL detecta o prato. O modo Comida continua na base atual | Sim: máscara circular ajustável em shader | P |
| Antinévoa | 7.5 a 8.5 | Remoção de névoa (nativa na 8.5) | Sim, algoritmo próprio (canal escuro) | M |
| Foto e mais (ShotAndMore) | 7.5, 8.0 | Uma rajada vira melhor foto, apagar, rosto, ação; HAL/Galeria | Já está no bloco Smart Burst da lista | G |
| Foto marcada (clima e local) | 7.5 a 8.5 | Selo de local e clima sobre a foto | Selo sim; clima exige rede | M |
| HDR "salvar como" (normal + HDR) | 7.5, 8.0 | HAL | Sim, temos os quadros | P a M |
| Selfie panorâmica / em movimento | 7.5 a 8.5 | HAL e bibliotecas. O projeto já tem panorâmica frontal | Só falta a variante com movimento | G |
| Aqua (subaquático) | 7.5 a 8.5 | Botões físicos para disparar | Pouco útil; volume já dispara | - |
| Cena manual no otimizador | 8.0, 8.5 | Escolher a cena à mão | Só como predefinições nossas | M |
| Surround shot (360) | 7.5 (modo externo) | **Código não achado** no APK | Via panorâmica + sensores | G |
| Molduras, selos, stickers/AR Emoji | 7.5 a 8.5 | Provedores Samsung | Molduras sim; provedores não | M |

**Já existem na base atual (não são remoções):** disparo flutuante, palma, comandos de voz, marca d'água, foto em movimento, salvar selfie como na prévia, teclas de volume, rastreamento AF.

## 4. Depende de HAL, hardware ou assinatura

`SemCamera` e seus modos (inclusive Foco seletivo e Foto virtual originais); chaves `samsung.android.*` que o projeto já viu não funcionarem (Glitch, Color Point); 960 fps; sensor cardíaco, Smart Glow; provedores de filtro, sticker e modos da Samsung (permissões próprias); início rápido pela tecla Ligar (configuração do sistema).

## 5. Ordem sugerida

1. Foco seletivo (M). 2. Esporte (P a M). 3. Desfoques extras no Retrato (M). 4. Glitch no vídeo retrato (M). 5. Super lenta por movimento + interpolação (M). 6. Som e foto (M). 7. Editor de tom (M). 8. Detecção de falhas (M). Tour virtual fica por último (G).
