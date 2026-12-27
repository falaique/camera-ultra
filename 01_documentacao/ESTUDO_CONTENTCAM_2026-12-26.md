# Estudo estático — ContentCam 3.0.2 (app.contentcam.android) — 2026-12-26

Só leitura (jadx). Nada executado nem instalado; a proteção de licença não foi tocada; nenhum código ou arte foi para o projeto.
Legenda: **[V]** visto no código/textos · **[S]** suposição · **[NA]** não achado. Nomes como `z61` são classes ofuscadas.

## Onde está a lógica
- **[V]** Kotlin + Jetpack Compose, um único `classes.dex`. Não é Flutter nem React Native.
- **[V]** `.so` só de apoio (CameraX, TensorFlow Lite para `selfie_segmenter.tflite`). Shaders em `assets/shaders` são do Media3 (função "Combine").
- **[V]** `ka0` tela e início da gravação · `z61` GL e gravação · `m75` codificador de vídeo · `h` áudio · `y25`/`z10` capacidades do aparelho · `q71`/`j71` frontal+traseira · `o42`/`dk`/`im0` sondagem de codificador.

## Câmera
- **[V]** CameraX com Camera2 interop. **Um** fluxo de uma lente, entregue a um `SurfaceTexture` próprio (`z61.u`); prévia, vídeos e foto saem dele.
- **[V]** 4:3: lista os tamanhos `SurfaceTexture`, filtra razão 1,333 e pega o de **maior área**. Se ele só fizer até 24 fps, pega o maior com 30 fps ou mais. fps vem de `getOutputMinFrameDuration` (`y25`). O tamanho entra no seletor de resolução do CameraX (`ka0.e2`).
- **[V]** Guarda contra quadro vazio (`fa1.d`, sonda FBO): se o maior tamanho entrega imagem vazia/de uma cor, baixa o tamanho e memoriza por câmera.
- **[V]** fps: faixa AE travada (`CONTROL_AE_TARGET_FPS_RANGE`), `CAPTURE_INTENT` de vídeo, redução de ruído/bordas ajustadas ("record tuning"), *stream use case* de vídeo quando a câmera declara.
- **[V]** Teleobjetiva por sublente física, com volta à principal se o bind falhar.

## Recorte
- **[V]** GLES no próprio app: recorte **central** 9:16 (`e1=0,5625`) e 16:9 (`f1=1,777`) sobre o quadro já girado (`ob1.w`/`ob1.P`, com meio pixel de margem). Cada saída vai à superfície de entrada de um codificador.
- **[V]** Há opção de travar a orientação do horizontal separadamente (`E()`, `d1`).
- **[S]** Fonte 4000x3000: com o celular de lado, horizontal = 4000x2250 e vertical = 1688x3000; o vertical "4K" (2160x3840) é ampliado ~1,28x. Em pé, inverte: o horizontal é o ampliado. O texto do app "nenhum vídeo é recorte do outro" é marketing: os dois são recortes do 4:3.
- **[V]** O usuário pode desligar a saída horizontal (`landscape_output_enabled`).

## Codificadores e arquivos
- **[V]** Dois `MediaCodec` por superfície + `MediaMuxer`: `rec_*_landscape.mp4` e `rec_*_portrait.mp4`.
- **[V]** HEVC ou H.264 (ajuste do usuário; H.264 se não houver HEVC). Quadro-chave a cada 1 s.

| Saída (SDR) | 4K | HD |
|---|---|---|
| Horizontal | 40 Mbps | 10 Mbps |
| Vertical | 30 Mbps | 8 Mbps |

- **[V]** Frontal+traseira: 8 Mbps; 10 Mbps quando a traseira grava na horizontal. HDR: bitrate x1,25, HEVC Main10.
- **[V]** Bitrate não varia com fps (30 ou 60).
- **[V]** Áudio AAC-LC 48 kHz, 128 kbps mono / 192 kbps estéreo (inclui microfone externo); um só áudio para os dois arquivos. Medidor de nível.
- **[V]** Foto: tirada do quadro GL (recortes vertical e horizontal, com EXIF); não usa captura de foto da câmera.

## Máximos e decisão por aparelho
- **[V]** Teto: **4K60** (3840x2160 / 2160x3840). Opções 24/30/60; 25/50 como "PAL".
- **[V]** 4K por saída (uma, a outra ou as duas), liberado só depois de testar o **codificador**: 3840x2160 e 2160x3840 separados (há aparelho que só aceita um sentido), 30 e 60 fps, um ou dois simultâneos.
- **[V]** E a **fonte**: se a lente só dá 4K/60 em 16:9 (não em 4:3), o app não oferece e explica. Há texto específico dizendo que a Samsung não dá 60 fps a apps de terceiros (não conferido no S25 Ultra).
- **[V]** Avisos por lente (4K/50/60 indisponíveis → cai para HD/30), aviso de calor, parada por temperatura, controle de espaço livre.

## 8K
- **[NA]** Nenhum caminho: não há 7680/4320 ligado a vídeo; saídas fixas em HD/4K; sonda para em 3840x2160; fonte presa a 4:3.

## Estabilização, HDR, log
- **[V]** Usa o melhor modo de estabilização de vídeo declarado (inclusive o de prévia, "extra-smooth"), confere no resultado da captura se foi aplicado; OIS controlável/detectado; há um teste de "pixel stabilisation".
- **[V]** HDR = **HLG10** BT.2020 quando a câmera e o GL (ES3 + `GL_EXT_YUV_target` + 10 bits) permitem. Faz ensaio dos codificadores antes, confere se o arquivo saiu marcado HDR e cai para SDR se falhar. SDR marcado BT.709 faixa limitada.
- **[NA]** Perfil log / LUT de câmera.

## Frontal + traseira
- **[V]** Câmeras concorrentes (Android 11+, pergunta ao sistema se o par com 4:3 é aceito; exclui aparelho de pouca RAM). Fonte até 1920x1440 por câmera (depois 1440x1080, 1280x960).
- **[V]** Só HD, até 30 fps, sem desfoque nem suavização de pele. Frontal sempre vertical; traseira vertical ou horizontal; 0,5x se o par permitir. Dois arquivos.
- **[V]** "Combine" depois da gravação: tela dividida (arrastar para reenquadrar, trocar) ou janela PiP (mover, redimensionar, cantos arredondados), exportado via Media3.

## Interface dos dois enquadramentos
- **[V]** Prévia em GL com um enquadramento principal e o outro em **janela PiP**; dá para trocar ("Swap preview views") e o tamanho da janela é guardado (`pip_size_fraction`, `preview_swapped`).
- **[NA]** Guias desenhadas sobre o 4:3 inteiro mostrando os dois recortes (busca não exaustiva; não foi visto em uso).
- **[V]** Tela "Device" lista o que o aparelho permite e **por que não** (câmera, codificador ou fabricante). Controle de qualidade por saída com aviso no próprio seletor.

## Outros recursos
**[V]** Manual (ISO, obturador, WB, EV), foco que segue o assunto e refoca, teleprompter que acompanha a voz, timelapse, controle remoto por outro aparelho (prévia HEVC de baixa latência), gravação direta em pendrive/SSD com recuperação, projetos/cenas/takes, cortar, desfoque de fundo e suavização de pele.

## Pago x grátis
- **[V]** Premium (mensal, anual com 7 dias de teste, ou vitalício) libera: 4K, 60 fps, frontal+traseira, manual, teleprompter, timelapse, foto, remoto, cortar e projetos sem limite.
- **[S]** Grátis = os dois formatos em HD 30 fps, com limite de projetos; há uma primeira gravação guiada.
- **[NA]** Preços (vêm da Play Store). Há verificação de licença e de assinatura de compra (não mexida).

## Comparação com o DualShot
| | DualShot | ContentCam |
|---|---|---|
| Fonte | um fluxo 16:9 ou 4:3 | um fluxo, **sempre 4:3** máximo |
| Codificadores | dois H.264 | dois HEVC ou H.264 |
| Máximo | 4K | 4K60 |
| 4K por saída | — | escolhido por saída, testado no codificador |
| HDR | — | HLG10 |

Do lado do DualShot vale o relatório `ESTUDO_DUALSHOT_2026-12-26.md`; "—" = não comparado.

## Para o nosso objetivo (S25 Ultra: 8K 16:9 → 8K horizontal + 2430x4320 vertical)
O ContentCam não ajuda no 8K em si; a estrutura (um fluxo, GL, dois codificadores, um áudio) serve.

Copiar como **ideia** (escrever do zero):
1. Ensaiar os dois codificadores nos tamanhos reais antes de oferecer o modo, incluindo os primeiros quadros; queda automática e explicada.
2. Guarda contra quadro vazio com memória por câmera.
3. Conferir no resultado se estabilização e HDR foram mesmo aplicados.
4. Avisos de calor, espaço e falha de escrita; abortar só após falhas repetidas.
5. Qualidade por saída (ex.: 8K horizontal + vertical 4K ou HD).
6. Prévia principal + PiP trocável; no nosso caso, também guia 9:16 sobre o 16:9.
7. Tela que diz o que o aparelho permite e o motivo.

Riscos a testar no aparelho (**[S]**):
- 7680x4320@30 ≈ 995 MP/s; o vertical 2430x4320 soma ≈ 315 MP/s. Pode passar do que o codificador de hardware sustenta. Planos B: vertical 2160x3840 ou 1080x1920, ou 8K24.
- 2430 não é múltiplo de 16: o codificador pode exigir outro alinhamento (ex.: 2432 com recorte).
- Passar o 8K inteiro pelo GL custa banda e calor; avaliar mandar o horizontal direto da câmera ao codificador, se a sessão aceitar esse segundo fluxo.
