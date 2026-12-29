# Super-Resolução Multiframe (MFSR) no Samsung Galaxy S25 Ultra

Este documento consolida a pesquisa técnica sobre a viabilidade de executar algoritmos de **Super-Resolução Multiframe (MFSR)** e **Fusão RAW Bayer** a partir de rajadas (*bursts*) de 12MP no hardware do **Samsung Galaxy S25 Ultra**, visando gerar imagens finais de alta resolução e nível de detalhe superior (equivalente ou superior ao modo nativo de 50MP/200MP sem artefatos de *demosaicing* excessivo).

---

## 1. Fundamentos Técnicos: O Que é MFSR em Domínio Bayer?

Diferente do *upscaling* tradicional baseado apenas em interpolação espacial ou IA generativa em uma única imagem JPEG, a **Super-Resolução Multiframe (MFSR)** em domínio RAW (sem *demosaicing* prévio) utiliza o movimento natural das mãos (*micro-tremor* / *handheld jitter*) durante a captura de uma rajada rápida de imagens.

* **Amostragem Sub-pixel:** Como cada quadro da rajada está deslocado em frações de pixel em relação ao quadro de referência, os filtros de cor Bayer (RGGB) acabam capturando informações de luminância e crominância (R, G, B) exatamente nos "espaços vazios" onde os outros quadros não tinham amostragem.
* **Reconstrução Direta (Sem Demosaicing Tradicional):** Em vez de interpolar cores em cada foto separadamente, os dados brutos de múltiplos frames são alinhados e fundidos em uma única grade de resolução mais alta (ex: 2x linear = 48MP a partir de frames de 12MP).
* **Ganho de Relação Sinal-Ruído (SNR):** A fusão de $N$ quadros reduz o ruído aleatório de leitura e de disparo por um fator de aproximadamente $\sqrt{N}$, permitindo recuperar texturas finas em baixa luz e sombras profundas.

---

## 2. Capacidade de Hardware do Galaxy S25 Ultra

O Galaxy S25 Ultra oferece uma plataforma computacional extremamente favorável para esse tipo de pipeline:

1. **Processador (SoC):** Equipado com o **Snapdragon 8 Elite for Galaxy**, que traz núcleos Oryon de altíssimo desempenho em *single-core* e *multi-core*, além de uma GPU Adreno significativamente mais rápida para computação paralela via **OpenCL / Vulkan**.
2. **NPU (Hexagon):** Ideal para acelerar redes neurais de alinhamento óptico (*Optical Flow*) e etapas finais de *denoising* / reconstrução neural sem drenar a bateria excessivamente.
3. **Sensores e Binning (12MP RAW):**
   * O sensor principal de 200MP (ISOCELL HP2) opera nativamente com *pixel binning* 16-em-1 para gerar arquivos de **12.5MP**.
   * Ao capturar múltiplos quadros DNG (RAW) em 12MP através da API **Camera2** (ou via Expert RAW), o tempo de leitura (*readout speed*) do sensor é muito rápido, minimizando distorções de *rolling shutter* e facilitando o alinhamento entre quadros.

---

## 3. Viabilidade de Execução e Pipeline Proposto

A execução é **totalmente viável** no S25 Ultra, tanto em nível de protótipo (via Termux/Python/C++ ou aplicativos dedicados) quanto como um aplicativo Android nativo utilizando **NDK (C++) + Vulkan/OpenCL**.

### Etapas do Pipeline de Processamento

| Etapa | Descrição Técnica | Onde Executar no S25 Ultra |
| :--- | :--- | :--- |
| **1. Captura do Burst** | Captura rápida de 8 a 15 quadros em formato `.DNG` (12MP, exposição travada e foco fixo). | Camera2 API (Sensor principal HP2) |
| **2. Seleção do Quadro Base** | Identificação do quadro mais nítido da rajada (usando variância do Laplaciano) como referência. | CPU (Oryon) |
| **3. Alinhamento Sub-pixel** | Cálculo de fluxo óptico denso ou *block matching* hierárquico para compensar o tremor da mão e objetos em movimento. | GPU (Vulkan Compute) ou NPU |
| **4. Rejeição de Fantasmas (*Ghosting*)** | Comparação de consistência fotométrica para descartar regiões com movimento independente (folhas, pessoas, carros). | GPU (OpenCL/Vulkan) |
| **5. Fusão e *Upscaling* Bayer** | Projeção dos pixels desalinhados em uma grade $2\times$ maior (ex: ~48MP) usando ponderação por *kernel* (ex: *anisotropic kernels*, similar ao método do Google Handheld Multi-Frame Super-Resolution). | GPU (Shaders Vulkan) |
| **6. Pós-processamento** | Aplicação de *tone mapping*, correção de balanço de branco, curva de contraste e nitidez sutil. | ISP / GPU |

---

## 4. Desafios e Gargalos no Android

Apesar da potência do hardware, existem desafios práticos impostos pelo ecossistema Android e pela Samsung:

* **Acesso ao RAW Puro:** A Samsung limita a taxa de quadros por segundo (FPS) contínua ao capturar DNGs de forma desbloqueada na API Camera2 padrão em alguns modos. Pode ser necessário otimizar o buffer de `ImageReader` para evitar queda de quadros.
* **Movimento de Cena vs. Movimento de Câmera:** Enquanto o tremor da mão é benéfico para a super-resolução, o movimento de objetos na cena causa *motion blur* ou fantasmas (*ghosting*) se a etapa de rejeição não for robusta.
* **Consumo de Memória RAM:** Manter 12 a 15 frames de 12MP (16-bit) em memória simultaneamente e projetá-los em uma matriz de saída de 48MP (RGB em ponto flutuante) exige gerenciamento cuidadoso de *tiling* (processamento por blocos) para evitar estouro de memória e *thermal throttling*.

---

## 5. Conclusão

Executar **Super-Resolução Multiframe em domínio Bayer a partir de rajadas de 12MP no Galaxy S25 Ultra** não apenas é viável, como tem potencial para entregar **qualidade fotográfica superior ao modo de 50MP/200MP nativo** em cenários de luz média e baixa. O resultado final combina a altíssima eficiência de captação de luz do *pixel binning* de 12MP com a resolução espacial real e livre de ruído gerada pela fusão geométrica dos múltiplos quadros.