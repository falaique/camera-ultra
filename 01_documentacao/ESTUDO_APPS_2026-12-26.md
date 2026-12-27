# Estudo: apps pedidos em 26/12 (Rabbit Cam, ProCCD, LikeAPPro, Native Camera, Kinocamera, Rarevision, Secure Camera, DroidCam, Glow HDR)

26/12/2026. Leitura estática do código (apktool) por agentes pequenos, resposta curta; **nada foi testado no celular** e nem tudo foi conferido linha a linha. Código, LUTs e filtros de terceiros não entram no repositório.

## O que vale trazer, em ordem sugerida

1. **LUT `.cube` 3D aplicada em shader** na prévia e no vídeo (Rabbit Cam e Kinocamera fazem assim). É a base dos perfis de cor, do VHS e dos filtros analógicos. Custo médio-alto: exige nosso passo GL; o Rabbit perde 8K e 4K120 com LUT.
2. **Efeitos no mesmo shader:** grão, vinheta, aberração cromática, halação e VHS (ProCCD e LikeAPPro). Custo baixo depois do item 1.
3. **Carimbo de data e marca d'água por JSON** (ProCCD): só desenho em Canvas no salvamento. Custo baixo.
4. **Monitor de fone** (Rabbit Cam: `AudioRecord` para `AudioTrack` com o fone como saída). Custo baixo a médio; lapela em outro celular pela rede é cara.
5. **Gravação vertical + horizontal:** o Rabbit só faz em 1080p, com tudo automático; 8K + 4K não existe nele.
6. A parte de QR, documentos, DroidCam e Glow HDR ficou rasa (não se achou a biblioteca de QR nem o protocolo do DroidCam): refazer a leitura antes de implementar.

## Exposição por toque na frontal (pergunta feita a todos)

Rabbit Cam e Native Camera espelham o X na frontal e giram pelo ângulo do sensor, o mesmo mapeamento do nosso app; ProCCD deixa isso com o CameraX. Nenhum mostrou ajuste próprio de brilho do ponto. No aparelho, o ProShot obedece o toque em Foto. A nossa solução está no fix94 (`ToqueExpo.java`).

## com.rabbits.rabbitscam 1.2.31 (Rabbit Cam)

- **Toque na frontal:** focusAt guarda a fração do toque; meteringRegion faz x=1-x se frontal, gira por SENSOR_ORIENTATION (270: 1-y,1-x). Recorte 16:9 no vídeo. AF: lado largura/8; aeRegion recentra com largura/4; peso 1000. Só chaves padrão AF/AE_REGIONS (camera/CameraEngine.smali).
- LUT .cube 33³ em assets/Filtros (com .xmp) e assets/LUTsRabbit (709 e Apple Log 2); importa qualquer tamanho .cube e presets Lightroom.
- Aplicação em GPU: GLES3 sampler3D, LogPipeline.smali até o encoder (MediaCodec input surface). Opção 'só na tela'. Sem LUT em 8K, 4K120 e câmera lenta.
- DUAL CAM (DualCam.smali): modos TWO_FILES, TWO_SAME, FRONT_BACK; 2 câmeras físicas/concorrentes, 2 arquivos vertical+horizontal. Só 1080p 24/25/30, AE/AF/cor automáticos, estabilização travada. 8K+4K: não. Recorte exato por arquivo: não achado.
- Lapela: outro celular vira microfone na rede local (NsdManager _rabbitcam._tcp, sockets; remote/MicService, MicSender, RemoteClock), sincronizado, mono, funciona com tela bloqueada. Grava também lapela/fone ligado nele.
- Monitor de áudio: audio/HeadphoneMonitor.smali, AudioRecord para AudioTrack com setPreferredDevice no fone (fio, USB-C, Bluetooth).
- Modo monitor/controle remoto: outro aparelho vê a imagem (StreamEncoder/Decoder) e comanda; LUT só para visualizar. Também saída HDMI limpa.
- RB LOG: converte HLG 10 bits para curva Apple Log no shader, com tabela 1D de calibração por canal (RbLogCal).
- Outros: comando de voz, pré-gravação, guia 3D do caminho do sol, APV 422 HQ, gimbal Bluetooth.

Vale trazer:
- Frontal: conferir no nosso clone espelho em x + giro 270 e recorte 16:9 antes do MeteringRectangle. Custo baixo.
- Monitor de fone: AudioRecord para AudioTrack de baixa latência. Custo baixo a médio.
- LUT .cube 33³ em shader sampler3D na prévia/vídeo; custo médio-alto, exige pipeline GL e perde 8K.
- Celular como lapela pela rede local: custo alto (descoberta, relógio, reconexão).

## com.cerdillac.proccd (ProCCD, CameraX camera-pipe)

- **Toque na frontal:** CameraXView: DisplayOrientedMeteringPointFactory(display, cameraInfo, largura/altura do PreviewView).createPoint(x,y); FocusMeteringAction padrão (AF/AE/AWB), auto-cancela em 3 s. Espelho e rotação da frontal ficam com o CameraX; sem inversão manual vista no trecho. Chaves de fabricante: não achado.
- LUT 512x512 (grade 8x8, 64 níveis) em GLSL com intensity e ganho pow(2,EV) antes do LUT: assets/shader/camera/lut_fs.glsl.
- LUTs JPG para simular ISO e tempo de exposição (positivo/negativo), além de WB: assets/camera_res/render_res/lut/.
- Efeitos em shaders separados: grão, vinheta, film flare, bloom, halation, aberração, VHS (assets/shader/).
- Carimbo de data por JSON: formato, fonte, cor #FFA015, canto, margens e contorno: assets/timestamp/timestamp.json.
- Marca d'água por JSON com lista de câmeras aplicáveis e posição/tamanho em proporção (topRatio, widthRatio): assets/cameraWatermark/config/config.json.
- Molduras em zip por item (ex.: VCR1) descritas em assets/frame/config/frame_config.json.
- Estilo instax/SX70: papéis de impressão configurados em wideInstPrintingPaper/config e sx70PrintingPaper/config.
- Distância focal impressa na moldura: não achado. Slider de exposição no foco: callback existe; via EV de hardware ou shader, não confirmado.

Vale trazer:
- Carimbo de data configurável por JSON (cor âmbar, contorno, canto); custo baixo, só Canvas no salvamento.
- LUT 512x512 com intensidade e ganho EV no mesmo shader; custo médio (passo GL ou processamento do JPEG).

## com.likeappro.app (LikeApPro, CameraX + Compose)

- **Toque na frontal:** Não achado: na CameraScreen só vi CameraControl de zoom; nenhuma chamada startFocusAndMetering, MeteringRectangle próprio ou CONTROL_AE_REGIONS fora da biblioteca CameraX.
- 4 LUTs JPG 512x512 8x8 com GPUImageLookupFilter (Pontal, Barra Grande, Wild, Hot Summer), usadas em onboarding e edição de vídeo: assets/luts/README.md.
- Ajustes em shaders GLSL embutidos no smali: exposição pow(2,EV), sombras/realces/pretos/brancos, HSL 8 cores, split toning, vibrance, fade.
- Efeitos: grão (ruído em grade rotacionada), vinheta com formato/feather, bloom/glow preservando luzes, desfoque radial ou em faixa (tilt-shift), aura.
- Há marca d'água em res/drawable/watermark.webp; molduras instax e distância focal: não achado.

Vale trazer:
- Grão e vinheta paramétrica: um shader curto cada, custo baixo.
- Fade (levantar pretos) e split toning como controles de preset: custo baixo.

## Native Camera (com.rawcam.app, smali/j2.1/h.1.smali, G.smali)

- **Toque na frontal:** Frontal: x=1-x antes de rotacionar pelo ângulo (0/90/180/270); ajusta pela proporção do stream; mapeia no active array; quadrado de meio-lado 6% do menor lado, peso 999; aplica CONTROL_AE_REGIONS. Chaves de fabricante de medição: não achado.
- Toque: flags separadas af, ae e lock; sem lock, limpa a região após 5 s (h.1.smali, e.1.smali).
- RAW: RAW_SENSOR gravado em DNG; guarda por versão as lentes sem suporte e tenta de novo após atualizar (i2.1/I0.smali, p0.smali).
- Vídeo: shader com duas LUTs 1D, matriz 3x3 e HLG; preserva altas luzes com smoothstep 0.90-0.99 (j2.1, GLSL embutido).
- Estabilização própria por giroscópio (C2Engine-Gyro, j2.1/G.smali).
- Aviso quando o 10-bit não se aplica e queda para 8-bit; a selfie espelhada não vale no modo de compatibilidade 10-bit (j2.1/E.smali).

Vale trazer:
- Espelhar x na frontal antes da rotação: custo baixo; conferir nosso mapeamento com luz em um lado só.
- Toque com AE/AF separados e expiração de 5 s: custo baixo.
- Proteção de altas luzes ao aplicar LUT (smoothstep 0.90-0.99): custo baixo no shader.

## Kinocamera (com.apps.ai.video.luts.kinocamera, n50.smali, ee.smali)

- **Toque na frontal:** Toque normalizado multiplicado direto pelo SENSOR_INFO_ACTIVE_ARRAY_SIZE, quadrado de ±75 px, peso 1000; AF_REGIONS e AF_TRIGGER em ee.smali. Rotação e espelhamento não vistos nesse trecho. CONTROL_AE_REGIONS: não achado. Não serve de referência.
- 31 LUTs .cube 33x33x33 geradas no Resolve (res/raw), também em binário .blut (assets/luts_binary).
- LUT aplicada em shader GLES 3 com sampler3D sobre a textura externa da câmera (assets/fragment_shader.frag).
- Grão e artefatos VHS (aberração cromática e outros) como uniforms no mesmo shader, controlados por cada LUT.
- Caminho HDR/HLG com conversão EOTF/OETF antes e depois da LUT (fragment_shader.frag).

Vale trazer:
- LUT 3D .cube em sampler3D no preview e encoder: custo médio; usar LUTs próprias ou livres, não as do app.
- Grão e aberração cromática simples como opção no mesmo shader: custo baixo depois do pipeline GL.

## Rarevision VHS (com.rarevision.vhscamcorder, lib/arm64-v8a/libvhscam.so)

- **Toque na frontal:** Usa a API antiga android.hardware.Camera (smali/a2/i.smali). Só achei compensação de exposição min/max; setMeteringAreas e MeteringRectangle no caminho da câmera: não achado. Há rxFlopSelfie para inverter a selfie.
- Efeito feito em C++/OpenGL ES na libvhscam.so, chamado por JNI (Sview.rx*).
- Usa texturas e tabelas geradas: random_track_texture, random_texture2, sin_table; shader tracknoise_v.glsl e parâmetro u_noiseamt (ruído de tracking).
- Shaders fragment%d.glsl carregados por nome; o código deles não está legível no APK (não achado).
- Gravação com MediaCodec e createInputSurface (smali).
- Filtros, fontes, data e título em tela controlados pela lib nativa (rxChangeFilter, rxToggleDate, rxUpdateTitle).

Vale trazer:
- Ruído de tracking (deslocamento por linha com textura aleatória) e data na tela: custo médio, reimplementados do zero em GLSL.

## app.grapheneos.camera.play (Secure Camera)

- **Toque na frontal:** Toque para medir: cj0.smali (metodo E, ~linhas 1473-1570) recorta Rects, faz clamp com Lmq;->e(III)I e cria MeteringRectangle(rect, 1000) (peso maximo). af0.smali:632 e nk.smali:50 e qi.smali:352 gravam CaptureRequest.CONTROL_AE_REGIONS. Nao achado: logica de espelhamento/inversao de coordenadas para a frontal, uso de SENSOR_ORIENTATION no caminho do toque, e chaves de fabricante. Busca por mirror/FRONT nos arquivos de metering voltou vazia.
- QR: MainActivity usa QROverlay e o analisador 'QRCodeImageAnalyzer' (zw0.smali:695, 1397), provavelmente CameraX ImageAnalysis. Nao achado: a biblioteca de decodificacao (zxing/mlkit nao aparecem no smali).
- Documentos: nao achado.
- Metering para AE: CONTROL_AE_REGIONS em af0/nk/qi (smali/).

Vale trazer:
- Para a frontal: ler cj0.smali E() e af0.smali perto de 632 para ver o mapeamento de coordenadas; isso e o ponto de partida para comparar com o app do usuario.
- Se for usar a ideia de QR, o analisador CameraX ImageAnalysis e o caminho mais simples de replicar.

## com.dev47apps.obsdroidcam (DroidCam)

- **Toque na frontal:** Nao se aplica (nao achado no escopo pedido).
- Transmissao: nao achado protocolo, porta ou codec do app. Nao ha java.net.Socket/ServerSocket proprio no pacote; as ocorrencias de UDP sao da biblioteca androidx.media3 (UdpDataSource) e de TrafficStatsCompat, nao do app.
- Indicio de codec: DH.smali e CH.smali chamam MediaCodec (detachOutputSurface, subscribeToVendorParameters), sugerindo encoder com superficie de entrada, mas nao foi confirmado.
- Uma string 'https://%s/%s/%s' aparece em um smali ofuscado; nao verifiquei o contexto.
- Nenhum arquivo .so encontrado na pasta apps; a parte nativa, se existir, nao foi analisada.

Vale trazer:
- Para o lado do PC, o protocolo esta provavelmente em classes ofuscadas: seria preciso buscar strings de rede (nao feito por limite de chamadas).

## com.iunis.hdr.glow (Glow HDR)

- **Toque na frontal:** Nao se aplica.
- Ultra HDR via API do Android: com/iunis/hdr/glow/b.smali metodo W() (linhas ~2826-2859) cria new Gainmap(Bitmap) e chama Bitmap.setGainmap; tambem usa getGainmap, getGainmapContents, getRatioMin/Max, getGamma, getEpsilonSdr/Hdr, getDisplayRatioForFullHdr (linhas ~1221-1463) e salva 'gainmap.jpg' (linha 1221).
- Saida JPEG: Bitmap.compress(JPEG) em b.smali linhas 926 e 2108-2114; nao confirmei se o gain map e embutido pelo compress ou em arquivo separado.
- Requer API de Gainmap do Android 14 (API 34) ou superior, pelas classes usadas.

Vale trazer:
- Usar Bitmap.setGainmap/Gainmap do framework e o caminho mais simples para gerar Ultra HDR sem libs extras; checar a versao minima do app antes de adotar.
