# Dossiê Técnico: Modo Vídeo Retrato (Portrait Video / Video Bokeh) e Desfoque no HAL da Samsung

> Pesquisa consolidada a partir do **Samsung CamCyclopedia**, papers da **Samsung Research** (CVPR/ICCV), engenharia reversa de `com.samsung.android.camera.core2` / `UniHAL`, **XDA Developers**, **GitHub** e **Reddit**.

A descoberta central é que a Samsung **não tem um, mas DOIS motores diferentes de desfoque em vídeo** rodando no HAL — e o segundo deles (`UniHAL`) possui **vendor tags exclusivas criadas justamente para entregar desfoque de vídeo a apps de terceiros**.

---

## 1. Como o Desfoque (Bokeh) Realmente Funciona por Baixo dos Panos

O Modo Vídeo Retrato (*Portrait Video*, antigo *Live Focus Video*) **não é um filtro Gaussian Blur simples sobre um recorte binário**. Nos Galaxy S22/S23/S24/S25, o pipeline em tempo real (até **4K@30fps**) executa **4 etapas simultâneas** distribuídas entre **ISP + NPU + GPU**:

### Etapa 1 — Estimativa de Profundidade (Sem sensor ToF)
A Samsung abandonou o sensor físico ToF desde a linha S21. Hoje a profundidade vem de duas fontes, dependendo da lente:
* **Câmera Traseira (1x / 3x nos modelos flagship/Ultra) — *AI Stereo Depth Map*:**
  * Segundo o *Samsung CamCyclopedia*, o aparelho abre **duas lentes simultaneamente** (ex.: Wide + Ultrawide ou Telefoto 3x + Wide) para calcular **disparidade estéreo (paralaxe)** pixel a pixel: objetos mais próximos deslocam-se mais entre os dois sensores do que objetos distantes.
  * Esses dados geométricos são fundidos com **Dual Pixel PDAF** (diferença de fase nos fotodiodos) e refinados por uma rede neural na **NPU** (baseada em pesquisas da Samsung Research como a *Wavelet Synthesis Net*, CVPR 2020, que usa Transformada Wavelet Discreta — DWT — para separar sub-bandas de baixa e alta frequência e não "borrar" bordas finas no mapa de disparidade).
* **Câmera Frontal (Selfie) ou modos single-lens:**
  * Como há apenas um sensor, a profundidade é **100% estimativa monocular + segmentação semântica por IA na NPU** (auxiliada por Dual Pixel AF quando presente).

### Etapa 2 — Segmentação Semântica → Seed Map / Tri-Map → Alpha Matting
O mapa de disparidade estéreo sozinho gera bordas "serrilhadas" em cabelo, óculos e tecidos. Por isso, a NPU roda em paralelo:
1. **Segmentação semântica:** classifica cada pixel (*humano, pet, roupa, primeiro plano, fundo*).
2. **Geração de Seed Map e Tri-Map:** divide o frame em 3 zonas — *100% sujeito (foco)*, *100% fundo* e *zona incerta (transição de borda)*.
3. **Alpha Matting:** calcula uma transparência contínua ($0.0$ a $1.0$) na zona incerta para preservar fios de cabelo soltos e armações finas sem efeito de "recorte colado" ou halo.

### Etapa 3 — Coerência Temporal (Anti-Flicker em Vídeo)
Em foto estática, cada clique é independente. Em vídeo a 24/30fps, pequenas variações na máscara entre frames causam **flicker** (o desfoque "piscando" no cabelo ou ombros).
* O pipeline aplica **filtragem temporal entre frames consecutivos** no mapa de profundidade e na máscara de matting para estabilizar as bordas.
* O *AI Stereo Depth Map* também calcula **profundidade à frente do plano focal (foreground blur)**, desfocando objetos entre a câmera e o sujeito, não apenas o que está atrás.

### Etapa 4 — Renderização Óptica do Desfoque (GPU: OpenGL ES / OpenCL / Vulkan)
Em vez de um blur uniforme, a GPU converte o mapa de profundidade/disparidade em um raio de **Círculo de Confusão (CoC)** progressivo por plano Z — simulando a *Point Spread Function (PSF)* de lentes físicas de grande abertura estudadas pela Samsung Research:
* **`Blur` (Desfoque padrão):** convolução espacial dependente da distância (objetos logo atrás do sujeito recebem blur leve; fundo distante recebe blur pesado) com composição guiada pelo alpha matte para evitar vazamento de cor (*color bleeding*) do sujeito para o fundo.
* **`Big Circle` (Círculo Grande):** aplica um kernel de convolução não-linear em formato de disco sobre picos de luminância (altas luzes / lâmpadas) no fundo, transformando pontos de luz em discos de bokeh ampliados. O slider de intensidade altera o raio do kernel.
* **`Color Point` (Ponto de Cor):** usa o alpha matte como stencil; tudo fora da máscara é convertido para luminância ($Y = 0.299R + 0.587G + 0.114B$), preservando o RGB colorido apenas no sujeito com *feathering* nas bordas.
* **`Glitch`:** shader procedural na GPU restrito à máscara de fundo — aplica aberração cromática (deslocamento horizontal dos canais R/G/B), deslocamento pseudo-aleatório de blocos e *scanlines*.

### Limitação estrutural importante (vs. Foto Retrato e iPhone Cinematic)
* **Na Foto Retrato**, a Samsung embute a foto limpa + mapa de profundidade no arquivo (permitindo editar foco e desfoque depois na Galeria).
* **No Vídeo Retrato (S23 / S24 / S25)**, **o desfoque é renderizado em tempo real e "assado" (*baked-in*) no stream de vídeo antes da codificação H.264/HEVC (`MediaCodec`/`MediaRecorder`)**. **Nenhum mapa de profundidade é gravado no MP4** — por isso não é possível reajustar o blur ou o ponto de foco depois da gravação.

---

## 2. Por Que as APIs Padrão do Android Falham em Apps de Terceiros na Samsung

Antes de ir para o HAL proprietário, vale saber o que **não** funciona pelas APIs públicas nos Galaxy S23/S24/S25:
1. **`CONTROL_EXTENDED_SCENE_MODE_BOKEH_CONTINUOUS` (Camera2 AOSP, API 30+):** projetado pelo Google justamente para bokeh contínuo em vídeo. Na prática, ao consultar `CONTROL_AVAILABLE_EXTENDED_SCENE_MODE_CAPABILITIES` em aparelhos Samsung, **a maioria dos IDs retorna `null` ou apenas `DISABLED`**.
2. **CameraX / Camera2 Extensions (`EXTENSION_BOKEH`):** por design do Android e implementação da Samsung, a extensão `BOKEH` funciona **apenas para `Preview` e `ImageCapture` (foto)** — ela **não suporta `VideoCapture`**.

---

## 3. Os DOIS Motores Proprietários da Samsung no HAL

### Motor A — Pipeline Nativo do App de Câmera (`BokehVideoMaker`, `shootingmode=28`)
É o motor de **alta qualidade (4K, AI Stereo Depth Map, efeitos Big Circle/Color Point/Glitch)** usado pelo `com.sec.android.app.camera`:

* **Classe interna (`com.samsung.android.camera.core2`):** `BokehVideoMaker` (comparado a `DualBokehPhotoMaker` e `SingleBokehPhotoMaker` para fotos).
* **Nós nativos e bibliotecas:** `SecDualBokehNode` / `SecVideoBokehNode` + bibliotecas em `/vendor/lib64/` como `libsec_bokeh.so`, `libvideobokeh.so`, `liblivefocus.so`, `libportrait.so` (e `libarcsoft_video_bokeh.so` em linhas que licenciam ArcSoft), acionando o driver ML (`persist.vendor.camera.enableMlDriver`) e shaders OpenCL/OpenGL ES.
* **`shootingmode` exato (`SemCameraParameter` / `samsung.android.control.shootingMode`):**
  * `21` → `DUAL_BOKEH` (`DualBokehPhotoMaker`)
  * `25` → `SINGLE_BOKEH` (`SingleBokehPhotoMaker`)
  * **`28` → `BOKEH_VIDEO` (`BokehVideoMaker`)**
* **Vendor Tags de Controle (`SemCaptureRequest`):**
  * `samsung.android.control.shootingMode` (`Integer` = `28`)
  * `samsung.android.control.bokehBlurStrength` (`Integer` — intensidade do desfoque, ex.: escala `0..7` ou `0..100` dependendo da build)
  * `samsung.android.control.bokehSpecialEffect` / `samsung.android.control.bokehSpecialEffectInfo` (tipo de efeito: Blur, Big Circle, Color Point, Glitch)
  * `samsung.android.control.bokehState` (estado do lock de profundidade/distância no `CaptureResult`)
  * `samsung.android.control.bokehRelightLevel`
  * `samsung.android.control.dofMultiInfo` / `samsung.android.control.dofMultiData` (metadados de profundidade/DoF)
* **Como a superfície funciona:** o HAL recebe a `Surface` do `MediaRecorder` / `MediaCodec` + preview e entrega o stream **já desfocado** diretamente do pipeline ISP/NPU/GPU. Exige passar pela mesma tranca de pacote (`com.samsung.*`) + `setParameters("...samsungcamera=true;shootingmode=28...")` (via `scamera_sdk_util.jar` / `HiddenApiBypass`).

---

### Motor B — Pipeline `UniHAL+` & Video Call Effects (`unihal_main.so`)
A partir da geração S24 (e One UI moderno), a Samsung criou um segundo mecanismo de desfoque de vídeo **inteiramente dentro do `UniHAL`** (`/vendor/lib64/unihal_main.so` / `camera.unihal.default.so` / `libuni_cameracommon.so`) com duas finalidades:
1. Alimentar apps parceiros (Instagram, TikTok, Snapchat, WhatsApp) com efeitos nativos acelerados por NPU.
2. Alimentar o **Video Call Effects** (`com.samsung.android.vtcamerasettings`), cujo serviço `ObserveCameraStateService` detecta quando Zoom/WhatsApp/Meet abrem a câmera via `CameraManager`, sinaliza o `libcameraservice` + `UniHAL`, e o próprio HAL roda segmentação na NPU + blur/substituição de fundo na GPU, devolvendo buffers `YUV_420_888` **já desfocados** ao app terceiro de forma transparente.

#### Vendor Tags exatas descobertas no namespace `samsung.android.unihal.*`:
| Vendor Tag (`CaptureRequest.Key`) | Tipo | Função |
| :--- | :---: | :--- |
| `samsung.android.unihal.videoBokehMode` | `Integer` | Liga/escolhe o modo de bokeh de vídeo no UniHAL |
| `samsung.android.unihal.videoBokehLevel` | `Integer` | Intensidade do desfoque de bokeh |
| `samsung.android.unihal.videoSegmentationMode` | `Integer` | Ativa segmentação de pessoa/fundo (blur ou troca de fundo) |
| `samsung.android.unihal.videoSegmentationBlurLevel` | `Integer` | Intensidade do desfoque por segmentação |
| `samsung.android.unihal.videoSegmentationRgbValue` | `int[]` | Cor RGB sólida para substituição de fundo |
| `samsung.android.unihal.videoBeautyLevel` | `Integer` | Suavização facial em vídeo |
| `samsung.android.unihal.videoAutoFramingMode` | `Integer` | Enquadramento automático (estilo Center Stage) |
| `samsung.android.unihal.videoVdisMode` | `Integer` | Estabilização eletrônica VDIS no UniHAL |

> **Por que o Motor B é mais fácil de acionar que o Motor A:** enquanto o **Motor A (`shootingmode=28`)** frequentemente exige abrir um *mode device* multi-câmera/estéreo com combinação exata de surfaces e `operationMode` igual ao `BokehVideoMaker`, o **Motor B (`samsung.android.unihal.*`)** foi projetado para rodar em **stream único de vídeo padrão** via `Camera2`, precisando apenas passar o gate de cliente (`isSamsungCamera` / pacote whitelisted no `checkCameraClient`) e injetar as vendor tags `samsung.android.unihal.*` (ou via `CustomInterfaceHelper.setSamsungParameter`).

---

## 4. Roteiro Direto via ADB para Espionar o Modo Vídeo Retrato no Aparelho

Você (e o Claude) podem descobrir em poucos minutos **exatamente qual `Camera ID`, qual `operationMode`, quais duas lentes físicas e quais vendor tags** o seu Galaxy usa no Modo Vídeo Retrato:

### Passo 1 — Capturar o `dumpsys` com o Modo Vídeo Retrato aberto (testar 1x e 3x)
1. Abra a **Câmera Samsung → Mais → Vídeo Retrato** (deixe em **1x** e depois repita em **3x**).
2. Execute via ADB:
   ```bash
   adb shell dumpsys media.camera > dump_portrait_video_1x.txt
   ```
3. Inspecione no dump:
   * Qual **`Camera ID`** foi aberto (verifique se abre um ID lógico multi-câmera como `20`, `21`, `23` ou `0`, e se aparecem **dois sensores físicos ativos** simultaneamente para disparidade estéreo).
   * O valor de **`Operation mode`**, **`Session parameters`** e a lista exata de **`Stream[i]`** (resoluções, formatos `IMPLEMENTATION_DEFINED` / `YUV_420_888`, `usage` de vídeo).
   * Todas as chaves com prefixo **`samsung.android.unihal.`** e **`samsung.android.control.bokeh`** listadas nas características da câmera.

### Passo 2 — Capturar ao vivo `setParameters()` e mudanças ao mexer no slider de desfoque
Limpe o logcat, entre no Vídeo Retrato, arraste o **slider de intensidade do desfoque** e troque entre **Blur → Big Circle → Color Point → Glitch**:
```bash
adb logcat -c
adb logcat -v time | findstr /I "BokehVideoMaker shootingmode unihal videoBokeh videoSegmentation bokehBlurStrength bokehSpecialEffect bokehState DualBokeh SingleBokeh isSamsungCamera setParameters"
```
Isso mostra literalmente:
* O `shootingmode` exato da sua One UI (confirmando `28` ou variante).
* Os inteiros exatos que correspondem a cada nível do slider (`bokehBlurStrength` / `videoBokehLevel`) e a cada efeito (`Blur`, `Big Circle`, `Color Point`, `Glitch`).

### Passo 3 — Comparar com o `Video Call Effects` (para pegar os enums do Motor B / `UniHAL`)
1. Abra o WhatsApp ou Google Meet em chamada/preview com **Efeitos de videochamada → Desfoque de fundo** ligado.
2. Rode novamente `adb shell dumpsys media.camera > dump_vt_blur.txt` e o `logcat` acima filtrando por `unihal|vtcamera|videoSegmentation`.
3. O dump vai mostrar exatamente quais chaves `samsung.android.unihal.*` e valores inteiros o sistema injetou no `CaptureRequest` para ligar o desfoque acelerado por NPU/GPU em um app terceiro.
