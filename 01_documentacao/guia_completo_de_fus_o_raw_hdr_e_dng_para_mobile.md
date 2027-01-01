# Guia Técnico: Fusão RAW HDR, Arquitetura DNG e Implementação Mobile

Este documento consolida a arquitetura do pipeline de fusão HDR (estilo Adobe Camera Raw / Lightroom), a comparação com pipelines computacionais móveis (Google HDR+ / Apple Deep Fusion) e as melhores práticas e bibliotecas open-source para implementação de alta performance em **Android e iOS**.

---

## 1. Arquitetura do Pipeline de Fusão (Merge to HDR)

O algoritmo executa cinco etapas principais para converter múltiplos arquivos RAW (`.CR3`, `.NEF`, `.ARW`, etc.) em um único arquivo **DNG HDR** de ponto flutuante, preservando a latitude dinâmica sem compressão tonal destrutiva.

### 1.1. Pré-processamento Linear e Normalização de Exposição
* **Leitura dos dados brutos:** Extração dos valores lineares do sensor (subtraindo o *black level* e escalando pelo *white level*) e leitura dos metadados EXIF (`ExposureTime`, `FNumber`, `ISO`) e tags DNG (`BaselineExposure`) para calcular a diferença exata de EV (*Exposure Value*) entre cada quadro.
* **Demosaicing (Pré vs. Pós):**
  * *Pipeline Adobe (ACR/Lightroom):* Executa o demosaicing de cada frame RAW individualmente no espaço de cor linear nativo da câmera antes da fusão, pois o alinhamento sub-pixel e a detecção de movimento exigem informações cromáticas completas. *(Nota: por já estar demosaicado, o DNG resultante não aceita recursos que exigem mosaico Bayer puro, como o Enhance / AI Denoise).*
  * *Pipelines Modernos / Open-Source:* Realizam a fusão diretamente no mosaico Bayer/X-Trans (pré-demosaicing) para economizar memória, evitar artefatos de cor nas bordas e gerar um DNG mosaico genuíno.
* **Normalização fotométrica:** Os valores lineares de cada quadro são multiplicados pelo fator de ganho inverso ao seu EV relativo (ex.: um quadro capturado a `-2 EV` tem seus valores multiplicados por $2^2 = 4$) para alinhar todos os quadros na mesma escala radiométrica de luminância da cena.

### 1.2. Alinhamento Geométrico (Auto Align)
* **Registro baseado em características / Fluxo Óptico:** Para disparos feitos sem tripé (ou pequenas vibrações mesmo em tripés), o algoritmo detecta pontos-chave de alto contraste ou utiliza uma pirâmide gaussiana (análise de baixa para alta resolução) para calcular o deslocamento sub-pixel.
* **Transformação Homográfica:** As imagens são deformadas (*warped*) geometricamente para corrigir translação, rotação e pequenas variações de escala (*focus breathing*).

### 1.3. Detecção e Correção de Fantasmas (Deghosting)
* **Seleção de quadro de referência:** O algoritmo elege automaticamente o quadro com melhor distribuição tonal (geralmente o de exposição intermediária `0 EV`, com menor saturação de altas luzes e bom sinal nas sombras) como base estrutural.
* **Análise de consistência temporal:** Comparando a luminância normalizada pixel a pixel entre o quadro de referência e os demais quadros, o algoritmo identifica discrepâncias causadas por objetos em movimento (nuvens, água, folhagem, pessoas).
* **Substituição por patch / Máscara de confiança:** Nas regiões onde a diferença excede o limiar de ruído esperado (configurável em níveis *Low*, *Medium* ou *High*), uma máscara suave descarta os quadros secundários e preenche a área exclusivamente com os dados do quadro de referência, evitando dupla exposição ou transparência.

### 1.4. Ponderação por Relação Sinal-Ruído (SNR Weighting)
* **Função de Peso (*Weighting Function*):** Cada pixel recebe um peso baseado na sua confiabilidade estatística:
  * Pixels próximos ao *clipping* (saturação no branco) recebem peso zero nos quadros mais claros, dependendo exclusivamente dos quadros subexpostos (`-2 EV`, `-4 EV`).
  * Pixels muito escuros (próximos ao piso de ruído de leitura / *read noise*) recebem peso muito baixo.
  * Pixels na zona média-alta da curva linear (onde a relação sinal-ruído / SNR é máxima) e nas regiões escuras dos quadros superexpostos (`+2 EV`, `+4 EV`) recebem peso dominante.
* **Média Ponderada em Ponto Flutuante (Irradiância):** Os valores de irradiância de cada exposição são divididos pelo seu ganho relativo e somados com base nos pesos:

$$E(x,y) = \frac{\sum_{i=1}^{N} w_i(x,y) \cdot \frac{I_i(x,y)}{\Delta t_i \cdot g_i}}{\sum_{i=1}^{N} w_i(x,y)}$$

Onde:
* $I_i$ é o sinal linear do pixel;
* $\Delta t_i$ é o tempo de exposição;
* $g_i$ é o ganho ISO;
* $w_i$ é o peso estatístico calculado.

### 1.5. Empacotamento em DNG Linear de Ponto Flutuante
* **Codificação:** Como os valores resultantes ultrapassam o limite tradicional de 16 bits inteiros ($65.535$), o mapa de radiância é gravado em um contêiner DNG usando ponto flutuante de 16 bits (*Half-Float*) ou 32 bits (`SampleFormat = 3`).
* **Preservação de Perfil e Desenvolvimento Não Destrutivo:** O arquivo mantém os perfis de calibração da câmera (`ColorMatrix`, `ForwardMatrix`), balanço de branco original (`AsShotNeutral`) e perfis de lente. Somente após a gravação é que o revelador RAW aplica o mapeamento de tons (*Auto Tone* ou sliders com alcance estendido de `-10` a `+10 EV`), entregando de 16 a 20+ *stops* de alcance dinâmico.

---

## 2. Comparação Técnica: Adobe Merge to HDR vs. Pipelines Computacionais

| Característica | Adobe Camera Raw / Lightroom (AEB Merge) | Pipelines de Burst Móvel (Google HDR+ / Apple Deep Fusion) |
| :--- | :--- | :--- |
| **Tipo de Captura** | Bracketing de exposição (EVs variados, ex: `-2`, `0`, `+2`) | Rajada (*burst*) de múltiplos quadros subexpostos com EV fixo |
| **Domínio de Fusão** | RGB Linear (pós-demosaicing individual) | Mosaico Bayer bruto (pré-demosaicing) |
| **Alinhamento** | Homografia global / warping geométrico | Alinhamento hierárquico por blocos (*tiles*) + fluxo óptico |
| **Foco Principal** | Expansão extrema de faixa dinâmica (*highlight recovery*) | Redução de ruído temporal e preservação de detalhes em movimento |
| **Saída** | DNG linear de 16/32 bits em ponto flutuante | DNG processado (ProRAW) ou HEIF/AVIF com Gain Map |

---

## 3. Referências Open-Source (Desktop e Mobile)

### 3.1. Projetos Gerais (Para Estudo ou Integração Desktop/CLI)

| Projeto | Linguagem / Stack | Velocidade | Pontos Fortes |
| :--- | :--- | :--- | :--- |
| **`jcelaya/hdrmerge`** | C++ / LibRaw / OpenMP | Alta (CPU multi-thread) | Padrão-ouro open-source. Alinhamento translacional rápido, fusão pré-demosaicing e exportação DNG 1.4 float (16/24/32-bit). Possui modo CLI. |
| **`martin-marek/hdr-plus-pytorch`** | Python / PyTorch (CUDA) | Muito Alta (~200 ms/frame na GPU) | Implementação vetorizada do algoritmo HDR+ do Google. Alinhamento de blocos (*tiles*) no espaço de Fourier com suporte a GPU. |
| **`colour-science/colour-hdri`** | Python / NumPy | Baixa (Científico) | Excelente para validar a matemática de ponderação e curvas de resposta da câmera com precisão absoluta. |
| **`wjakob/hdrmerge`** | C++ / RawSpeed / OpenMP | Alta | Focado em radiância linear pura usando `RawSpeed`. Exporta OpenEXR em vez de DNG, mas possui núcleo de fusão extremamente limpo. |

> **Nota de segurança:** Evite repositórios recentes chamados *"hdrmerge-offline-installer"* que pedem para desativar o antivírus. Utilize sempre o repositório original de `jcelaya` ou forks oficiais (como o do RawTherapee).

### 3.2. Melhores Referências Open-Source para Mobile (Android / iOS)

| Projeto | Stack / Aceleração | Por que usar no Mobile |
| :--- | :--- | :--- |
| **`timothybrooks/hdr-plus`** | C++ / Halide | Implementação limpa do pipeline HDR+ (pirâmide de blocos + fusão temporal/espacial). Excelente "planta baixa" para portar kernels para Metal e Vulkan. |
| **`matthew777777/RawLens`** | C++ / Vulkan (Android) | Projeto moderno de reconstrução multi-frame RAW para smartphones. Implementa fusão com kernels adaptativos (Wronski et al.) e rejeição de movimento em Vulkan. |
| **`f0enix/motioncam`** | C++ / Halide / OpenCL | Versão open-source do MotionCam para Android. Demonstra como separar o mosaico Bayer em 4 canais (`R, G1, G2, B`), calcular fluxo óptico denso e fundir na GPU. |

---

## 4. O que Torna um Algoritmo "Bom e Rápido"

Se for escrever ou adaptar um algoritmo próprio, foque nestas três decisões de arquitetura:

1. **Fusão no domínio Bayer/X-Trans (Pré-Demosaicing):** Fundir os canais crus (`R`, `G1`, `G2`, `B`) economiza **3x de memória**, evita artefatos de cor em bordas de alto contraste e gera um DNG mosaico genuíno.
2. **Alinhamento por Pirâmide de Blocos (*Tile Alignment*):** Em vez de fluxo óptico denso (lento), divida a imagem em blocos (`16×16` ou `32×32`) e calcule o deslocamento usando **FFT** (Transformada Rápida de Fourier) ou **SAD** (Soma das Diferenças Absolutas / $L_1$) em uma pirâmide gaussiana. Isso roda em milissegundos na GPU.
3. **Escrita Rápida com `TinyDNGWriter`:** Em vez de bibliotecas pesadas, utilize a biblioteca *header-only* em C++ `TinyDNGWriter` para gravar o buffer fundido diretamente como **Half-Float (16-bit)** com compressão Lossless JPEG.

---

## 5. Arquitetura Recomendada para Apps Mobile (Android + iOS)

Para rodar fusão RAW/DNG em smartphones com alta velocidade e sem *throttling* térmico, utilize um **núcleo compartilhado em C++ com aceleração por GPU** (**Metal** no iOS e **Vulkan** no Android), evitando processamento pesado na CPU ou em Kotlin/Swift.

### Camada 1: Captura (Nativa)
* **Android:** Use a `Camera2 API` com `ImageFormat.RAW_SENSOR`.
* **iOS:** Use `AVFoundation` (`AVCapturePhotoOutput`) entregando `kCVPixelFormatType_14Bayer_RGGB` ou DNG em memória.
* Capture o *burst* com exposição travada ou bracketing de exposição rápido.

### Camada 2: Núcleo de Fusão (C++ / Shaders)
Use **Metal Compute Shaders** (iOS) e **Vulkan Compute Shaders** (Android), ou **Halide** (que compila automaticamente para ambos):
* **Passo A (Alinhamento):** Reduza os 4 canais Bayer (`R, G1, G2, B`) em uma pirâmide gaussiana de 3 ou 4 níveis e faça busca de blocos (`16×16`) usando diferença absoluta ($L_1$) para achar o vetor de deslocamento sub-pixel.
* **Passo B (Fusão e De-ghosting):** Normalize os valores pelo ganho (`ISO × Tempo de Exposição`) e aplique a média ponderada descartando pixels estourados (*clipping*) ou que divergem da luminosidade esperada do quadro base (movimento).

### Camada 3: Empacotamento DNG (I/O Rápido)
* Use o `TinyDNGWriter` para gravar o buffer fundido em **16-bit Half-Float**, copiando as tags obrigatórias (`ColorMatrix1/2`, `AsShotNeutral`) do quadro base.

### Armadilhas de Performance no Mobile
* **Evite cópias de memória (Zero-Copy):**
  * No **iOS**, mapeie o `CVPixelBuffer` direto para uma textura Metal via `CVMetalTextureCache`.
  * No **Android**, use `AHardwareBuffer` compartilhado com Vulkan para evitar copiar 40–60 MB de dados RAW entre CPU e GPU a cada quadro.
* **Limite o tamanho do Burst:** Em sensores de 12 MP a 50 MP, fundir **3 a 5 quadros** (ex.: `-2 EV`, `0 EV`, `+2 EV`, ou 1 base + 2 subexpostos) entrega o melhor equilíbrio entre alcance dinâmico e tempo de processamento (**< 300 ms** em chips modernos).
* **Use Half-Float (FP16) na GPU:** GPUs mobile (Apple A/M-series, Adreno, Mali) têm o **dobro de vazão matemática em `float16`** em comparação a `float32`, com precisão mais que suficiente para dados lineares de sensor.