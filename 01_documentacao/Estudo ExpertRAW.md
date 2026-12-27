# Pesquisa Técnica: Samsung Expert RAW & Viabilidade de Pipeline ProRAW no Galaxy S25 Ultra

Este documento consolida o estudo técnico do pipeline do **Samsung Expert RAW** e toda a análise de engenharia realizada posteriormente sobre a viabilidade de implementar um pipeline equivalente ao **Apple ProRAW** no **Galaxy S25 Ultra** — tanto via Camera2 API padrão quanto com acesso direto à HAL original de 50 MP da Samsung.

---

## Parte 1: Síntese Técnica do Pipeline Samsung Expert RAW

O **Expert RAW** não é um aplicativo de câmera Bayer RAW tradicional. Ele funciona como um híbrido computacional que divide o pipeline de imagem do **ProVisual Engine** da Samsung:

* **Contêiner Final:** Arquivo **Linear DNG 1.7** (já demosaicizado, com 3 canais RGB por pixel) utilizando compressão **JPEG XL** (`Compression = 52546`).
* **Fusão Multi-Frame:** Executa captura em rajada (*burst*), alinhamento e fusão HDR/multi-frame diretamente no hardware do ISP/NPU antes de gravar o arquivo.
* **Onde o Expert RAW entrega menos que o Apple ProRAW:**
  1. **Tone mapping e nitidez destrutivos:** O sistema aplica redução de ruído (*denoise*) e *sharpening* agressivos diretamente nos pixels RGB lineares, em vez de separar o mapeamento tonal local em uma tag reversível como o `ProfileGainTableMap` (Tag `52525` / `0xCD2D`).
  2. **Compressão JPEG XL com perdas (*lossy*):** Na maioria dos modos e resoluções mais altas, o Expert RAW recorre a JPEG XL *lossy*, restringindo o modo explicitamente *lossless* ao fluxo de 12 MP.
  3. **Acesso fechado para terceiros:** A Samsung não expõe as *vendor tags* proprietárias da HAL3 para que aplicativos de terceiros acionem a fusão em hardware do ProVisual Engine.

---

## Parte 2: É possível implementar ProRAW no Galaxy S25 Ultra?

**Pergunta:** *Frente ao que você achou, acha possível implementar ProRAW no S25U?*

**Resposta:** **Sim, é tecnicamente possível implementar um pipeline estilo Apple ProRAW no Galaxy S25 Ultra**, mas com uma ressalva importante: **você não vai clonar o ProRAW nativo da Samsung/Apple via APIs fechadas do ISP, e sim construir o seu próprio pipeline computacional em espaço de usuário** (via Camera2 API + Vulkan/OpenCL + `libjxl`/DNG SDK), aproveitando que o S25 Ultra já possui hardware de sobra (Snapdragon 8 Elite) e sensores compatíveis.

Cruzando o estudo do **Expert RAW** com a arquitetura do **Apple ProRAW**, o cenário real para implementar isso no S25 Ultra se resume a **3 pontos-chave**:

### 1. O que você já ganha de graça no S25 Ultra vs. o que precisa construir
* **O que o Expert RAW já faz (igual ao ProRAW):** Captura *burst* multi-frame, faz alinhamento/fusão HDR no ProVisual Engine e salva um **Linear DNG 1.7 com compressão JPEG XL** (mesmo contêiner moderno do ProRAW do iPhone 16/17 Pro).
* **Onde o Expert RAW falha (e por que faz sentido criar o seu):**
  1. Ele "queima" *sharpening* e *denoise* agressivos direto nos pixels RGB lineares, sem separar o mapeamento tonal na tag **`ProfileGainTableMap`** (Tag `52525`).
  2. Ele usa **JPEG XL com perdas** na maioria dos modos (só libera *lossless* explícito em 12 MP).
  3. A Samsung não expõe as *vendor tags* proprietárias da HAL3 para aplicativos de terceiros acionarem a fusão de hardware do ProVisual Engine.

### 2. Como implementar na prática no S25 Ultra (Arquitetura Viável)
O caminho de engenharia é contornar o ISP da Samsung e rodar o pipeline na GPU/NPU do Snapdragon 8 Elite:

1. **Captura Bayer Pura (`ImageFormat.RAW_SENSOR`):**
   * Usar a `Camera2 API` requisitando streams `RAW_SENSOR` diretamente de cada lente física (desativando a troca automática de lentes).
   * Manter um buffer circular na RAM (*Zero Shutter Lag*) com ~6 a 8 frames base + rajada (`captureBurst`) com frames subexpostos (`-2 EV` / `-3 EV`) para segurar altas luzes.
2. **Alinhamento Subpixel e Fusão antes do Demosaic (Vulkan Compute Shaders):**
   * Aproveitando a GPU/NPU do Snapdragon 8 Elite, fazer o alinhamento por blocos (ex.: 16×16) e a fusão temporal diretamente nos dados Bayer ou logo após uma demosaicização limpa em **FP16**, **sem injetar nitidez artificial**.
3. **Empacotamento DNG 1.7 com `ProfileGainTableMap` + JXL Lossless:**
   * Calcular o mapa de ganho espacial 2D e gravá-lo na tag **`ProfileGainTableMap` (`0xCD2D`)**. Assim, o Lightroom ou qualquer editor compatível com DNG 1.6/1.7 abre a foto com o contraste HDR pronto, mas permite zerar ou modular esse ganho sem destruir os dados lineares.
   * Comprimir o Linear DNG usando **JPEG XL Lossless** (`Compression = 52546`, `JXLDistance = 0`) em *background* (via coroutines/C++ JNI).

### 3. O único gargalo real no S25 Ultra: Resolução na Camera2 API
O ponto doce para um sensor de 200 MP (ISOCELL HP2) seria receber o fluxo já em **50 MP (binning 4-em-1)** em boa luz e **12,5 MP (binning 16-em-1)** em baixa luz.

* **Na prática no Android / One UI:** A Samsung costuma restringir o fluxo `RAW_SENSOR` exposto para apps de terceiros no `StreamConfigurationMap` a **12 MP / 12,5 MP** (e 10 MP na teleobjetiva 3x), bloqueando o RAW Bayer de 50 MP/200 MP fora dos apps nativos (Expert RAW / Pro Mode).
* **O resultado:** Em **12,5 MP** (e 10 MP na 3x), o pipeline estilo ProRAW roda com folga total no S25 Ultra — com *Zero Shutter Lag*, fusão de 8+ frames em tempo real e arquivos JXL Lossless na casa de **15 MB a 25 MB**. Para chegar aos **50 MP** via app próprio, dependeria de acesso root/módulos de sistema para desbloquear os streams de alta resolução da HAL, ou *super-resolution* multi-frame a partir dos frames de 12,5 MP.

---

## Parte 3: E se eu tiver a HAL original da Samsung que libera 50 MP em DNG?

**Pergunta:** *Se eu tiver o hal original da samsung que libera 50mpx em dng?*

**Resposta:** **Aí o jogo vira completamente.** Se você já tem acesso ao stream de **50 MP** da HAL da Samsung (seja via pacote autorizado/assinatura de sistema, módulo Magisk/LSPosed ou *vendor stream* exposto no `StreamConfigurationMap`), você derrubou o único gargalo estrutural que faltava para replicar o ProRAW de 48 MP do iPhone no S25 Ultra.

Com esse acesso em mãos, o pipeline passa a operar exatamente no *sweet spot* do sensor **ISOCELL HP2** (com binning analógico 4-em-1) e dos sensores de 50 MP (ultrawide e tele 5x). Existem **4 detalhes críticos de engenharia** para manter estabilidade e desempenho:

### 1. O formato que a HAL entrega em 50 MP (Remosaic vs. Quad-Bayer)
Quando a HAL da Samsung libera um stream `RAW_SENSOR` (ou `RAW10` / `RAW12`) em 50 MP, verifique a tag **`CFAPattern`** nos metadados do `TotalCaptureResult`:
* **Cenário A — Quad-Bayer bruto (`R R G G / R R G G / G G B B / G G B B`):** O sensor entregou o binning 4-em-1 direto do ADC sem rearranjar os pixels. Antes de qualquer fusão ou demosaic padrão, o shader Vulkan precisará rodar um passo de **Remosaic** para converter para Bayer clássico (`R G / G B`), evitando artefatos de grade (*zipper/maze*).
* **Cenário B — Bayer já remosaicizado (`R G / G B`):** O próprio ISP da Samsung já fez o *remosaic* em hardware antes de entregar o buffer `RAW_SENSOR`. Isso poupa um estágio inteiro na GPU e permite enviar o frame direto para o motor de alinhamento subpixel.

### 2. O orçamento de RAM e o limite de frames no Buffer Circular
Cada frame RGB linear de 50 MP (12-bit/16-bit) ocupa **~225 MB a 300 MB** na memória, enquanto o frame Bayer cru `RAW10`/`RAW12` ocupa **~62,5 MB a 75 MB** por quadro.
* **Evite segurar 9 frames de 50 MP em RGB descomprimido na RAM:** Isso consumiria quase 2,5 GB só no buffer de captura e acionaria `OutOfMemoryError` ou o *Low Memory Killer* (LMK) do Android.
* **Arquitetura recomendada no S25 Ultra:**
  1. Manter o buffer circular ZSL (*Zero Shutter Lag*) com **3 a 4 frames Bayer crus** (~250 MB no total) em boa luz, e chavear automaticamente para **12,5 MP (8 frames, ~150 MB total)** quando o ISO/ganho do sensor passar de um limiar (ex.: > ISO 400 ou ambiente abaixo de ~50 lux).
  2. Executar o alinhamento e a fusão diretamente nos buffers Bayer em **Vulkan Compute Shaders** (usando *zero-copy* via `AHardwareBuffer` direto do `ImageReader`), evitando cópias entre CPU e GPU.

### 3. Separação do Tone Mapping via `ProfileGainTableMap` (Tag `0xCD2D`)
O pipeline deve gerar dois produtos a partir da fusão dos frames:
1. **A matriz RGB Linear limpa (12-bit ou 16-bit):** Resultante do *merge* dos frames alinhados + *demosaic* limpo, sem *sharpening* destrutivo.
2. **A grade 2D de ganho espacial (`ProfileGainTableMap`):** Calculada pela diferença de luminância entre a imagem linear e uma versão com *tone mapping* local (curva HDR suave para recuperar sombras e segurar altas luzes), salva na tag `52525` (`0xCD2D`) do DNG.

No Lightroom ou Camera Raw, o editor interpreta a `BaselineExposure` seguida da `ProfileGainTableMap`, entregando o visual HDR pronto, mas com o controle deslizante de **Intensidade** totalmente editável e não destrutivo.

### 4. Gravação Assíncrona em JPEG XL Lossless (DNG 1.7)
Em 50 MP, gravar DNG descomprimido gera arquivos de ~100–225 MB e trava o disparo contínuo.
* **Solução:** Assim que o shader Vulkan entregar a matriz RGB Linear + a tabela de ganho, libere a câmera imediatamente e envie o buffer para uma fila em *background* (C++ via JNI usando **`libjxl`** + **Adobe DNG SDK 1.7**).
* Com `Compression = 52546` e `JXLDistance = 0` (**JPEG XL Lossless**), cada DNG de 50 MP cai para a faixa de **45 MB a 50 MB** sem perder nenhum bit de informação — no mesmo patamar do ProRAW de 48 MP dos iPhones mais recentes.

---

## Resumo Comparativo Final

| Aspecto | Samsung Expert RAW | Pipeline Próprio (12,5 MP Camera2) | Pipeline Próprio (50 MP HAL Desbloqueada) |
| :--- | :--- | :--- | :--- |
| **Contêiner** | Linear DNG 1.7 (JPEG XL) | Linear DNG 1.7 (JPEG XL) | Linear DNG 1.7 (JPEG XL) |
| **Compressão** | Majoritariamente *lossy* | **Lossless** (`JXLDistance = 0`) | **Lossless** (`JXLDistance = 0`) |
| **Tone Mapping** | Queimado nos pixels | Reversível (`ProfileGainTableMap`) | Reversível (`ProfileGainTableMap`) |
| **Sharpening / Denoise** | Agressivo / Destrutivo | Limpo / Não destrutivo | Limpo / Não destrutivo |
| **Tamanho Médio / Foto** | Variável (lossy) | ~15 MB a 25 MB | ~45 MB a 50 MB |
| **Requisito de Acesso** | App nativo Samsung | Qualquer app Android (`Camera2`) | Acesso à HAL de 50 MP (`RAW_SENSOR`) |