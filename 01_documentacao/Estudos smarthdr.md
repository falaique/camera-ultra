# Guia Técnico: Apple Smart HDR e Implementação de Pipeline HDR com Fusão DNG Bayer no Galaxy S25 Ultra

Este documento consolida a arquitetura do **Smart HDR da Apple**, as referências de sua **documentação oficial**, e o guia técnico de engenharia para replicar um pipeline equivalente de fotografia computacional no **Samsung Galaxy S25 Ultra (S25U)** utilizando captura e fusão de quadros **DNG Bayer** (RAW).

---

## Parte 1: Arquitetura do Apple Smart HDR

O **Smart HDR** da Apple é um pipeline de fotografia computacional em tempo real que opera no chip Apple Silicon (combinando o **ISP — Image Signal Processor** — e o **Neural Engine**) para capturar, alinhar e fundir múltiplas exposições em uma única imagem de alto alcance dinâmico (HDR), preservando detalhes tanto nas altas-luzes quanto nas sombras.

Diferente do HDR tradicional (que disparava 3 fotos apenas após o clique do obturador), o Smart HDR atua de forma contínua antes mesmo de você pressionar o botão.

### As 5 Etapas do Pipeline
1. **Zero Shutter Lag (ZSL) e Buffer Contínuo:** Assim que o app Câmera é aberto, o sensor grava continuamente um buffer circular de quadros subexpostos (*short exposures*) com diferentes tempos de obturador. No disparo, o sistema seleciona os melhores quadros já armazenados para congelar o movimento sem *motion blur*.
2. **Captura de Exposição Longa e Quadros Intermediários:** No instante do clique, o sensor captura um quadro de exposição mais longa para coletar informações limpas nas sombras e quadros intermediários (*interframes*) com ganho variado para mapear altas-luzes.
3. **Alinhamento Pixel a Pixel e Fusão Multi-Quadro:** O ISP executa o *demosaicing* inicial, correção de lente e alinhamento espacial de todos os quadros capturados, compensando tremor das mãos e movimento na cena antes de fundir os dados lineares em alta profundidade de bits (10 bits ou superior).
4. **Renderização Semântica (*Semantic Rendering*):** A partir do Smart HDR 3 até o Smart HDR 5, o Neural Engine executa redes neurais de segmentação semântica para identificar céu, folhagem, pele humana, cabelos e fontes de luz, aplicando *tone mapping*, contraste e nitidez locais independentes para cada máscara.
5. **Geração do Mapa de Ganho (*Apple HDR Gain Map*):** Para manter retrocompatibilidade com telas SDR sem perder o alcance dinâmico em telas XDR/EDR, o sistema salva uma imagem base SDR (8 bits) acompanhada de um mapa de ganho de luminância de 8 bits em canal único (armazenado como dado auxiliar em 1/4 da resolução). Em telas compatíveis, o sistema multiplica a imagem base pelo mapa de ganho para expandir o brilho real (*headroom*).

### Evolução das Versões do Smart HDR

| Versão | Geração de Hardware | Principais Avanços no Pipeline |
| :--- | :--- | :--- |
| **Smart HDR (1ª gen)** | iPhone XS / XR (A12 Bionic) | Buffer ZSL de 4 quadros + quadros intermediários e exposição longa. |
| **Smart HDR 2** | iPhone 11 (A13 Bionic) | Renderização Semântica (rostos/iluminação) e pipeline de 10 bits. |
| **Smart HDR 3** | iPhone 12 (A14 Bionic) | Segmentação expandida (céu, vegetação, água) e balanço de branco por zona. |
| **Smart HDR 4** | iPhone 13 e 14 (A15 / A16) | Ajustes individuais de contraste, iluminação e tom de pele para múltiplas pessoas. |
| **Smart HDR 5** | iPhone 15+ (A16 / A17 Pro+) | Captura simultânea de sujeito/fundo, maior *headroom* HDR, transição de realces natural e fusão nativa em 24 MP. |

### Onde Encontrar a Documentação Oficial (Apple Developer & WWDC)
A Apple não publica um *whitepaper* único dos algoritmos internos proprietários do ISP, mas documenta as APIs de captura, os metadados de *headroom* e a estrutura técnica do Gain Map:

* **Especificação do Mapa de Ganho:** *Applying Apple HDR effect to your photos* — detalha a estrutura matemática do HEIC/JPEG, a curva de transferência Rec.709 do dado auxiliar (`urn:com:apple:photo:2020:aux:hdrgainmap`) e a fórmula de multiplicação linear.
* **Cálculo de Headroom e Renderização:** *Enhancing high dynamic range image rendering* — documenta como o Core Graphics extrai `contentHeadroom` e `contentAverageLightLevel` para telas EDR.
* **Leitura e Edição (Core Image / UIKit):** *Supporting HDR images in your app* — uso da flag `CIImageOption.expandToHDR` e exportação em HEIC 10 bits.
* **API Image I/O:** Constante `kCGImageAuxiliaryDataTypeHDRGainMap` para acesso direto aos dados auxiliares de 8 bits.
* **Sessões da WWDC:**
  * **WWDC23 – Session 10181 (*Support HDR images in your app*):** Arquitetura híbrida SDR + Gain Map atingindo até 8x de *headroom*.
  * **WWDC24 – Session 10177 (*Use HDR for dynamic image experiences in your app*):** Transição para o *Adaptive HDR* (padrão **ISO 21496-1**).

---

## Parte 2: Implementando um Pipeline HDR com Fusão DNG Bayer no Galaxy S25 Ultra

**Sim, é perfeitamente viável implementar um pipeline equivalente (e até mais flexível para controle manual e pesquisa) no Samsung Galaxy S25 Ultra.** O hardware do S25U (processador **Snapdragon 8 Elite**, ISP Spectra e GPU Adreno/NPU Hexagon) aliado à API **Android Camera2** permite capturar múltiplos quadros RAW/DNG em *burst* ou *bracketing*, fundi-los no domínio linear Bayer e gerar um arquivo **DNG Linear** ou **Ultra HDR JPEG (com Gain Map ISO 21496-1)**.

### 1. Arquitetura do Pipeline no S25 Ultra

```text
[Sensor ISOCELL HP2 / IMX] 
       │ (Camera2 API: CaptureRequest.Builder + RAW_SENSOR)
       ▼
[1. Captura Multi-Quadro / ZSL Ring Buffer]
   ├── Frames Subexpostos (Short Exposures / EV-) → Protegem altas-luzes e congelam movimento
   └── Frames Normais/Longos (Base / EV0+) → Limpam sombras (alta relação sinal-ruído)
       │
       ▼
[2. Pré-processamento Linear (Domínio Bayer / Raw)]
   ├── Subtração de Black Level (DNG Tag 0xC61A) e normalização pelo White Level
   ├── Correção de Lens Shading Map (vinheta óptica)
   └── Ponderação por modelo de ruído (Noise Profile: Shot + Read Noise)
       │
       ▼
[3. Alinhamento Pixel a Pixel (Optical Flow / Tile-Based)]
   ├── Pirâmide Gaussiana sobre canais verdes (G1/G2) ou luminância sintética
   └── Alinhamento por blocos (ex: 16x16 ou 32x32) usando métrica L1/L2 (estilo HDR+ / Wiener)
       │
       ▼
[4. Fusão Robusta Multi-Quadro (Bayer Merge)]
   ├── Fusão temporal no domínio espacial ou frequência (DFT/Wiener filter)
   └── Rejeição de "ghosting" (pixels com alta divergência caem para o frame de referência)
       │
       ▼
[5. Demosaicing, Color Correction & Tone Mapping]
   ├── Demosaicing de alta qualidade (AHD, RCD ou rede neural leve)
   ├── Aplicação da ColorMatrix / ForwardMatrix para espaço linear (ACES / Rec.2020)
   └── Tone Mapping local (ex: Bilateral Grid / Laplacian Pyramid) + Segmentação Semântica opcional
       │
       ▼
[6. Codificação de Saída]
   ├── Opção A: DNG Linear (16-bit floating point ou integer) para edição profissional
   └── Opção B: Android Ultra HDR (JPEG + Gain Map ISO 21496-1) compatível com telas HDR e Apple/Google Photos
```

### 2. Etapas Técnicas e Ferramentas Recomendadas

#### A. Captura no Android (Camera2 API)
* **Formato:** Utilize `ImageFormat.RAW_SENSOR` (geralmente 10-bit ou 12-bit empacotado, ou 16-bit após extração).
* **ZSL / Bracketing:** Use `captureBurst()` no `CameraCaptureSession` configurando `CONTROL_AE_MODE_OFF` para travar ISO (`SENSOR_SENSITIVITY`) e alternar o tempo de exposição (`SENSOR_EXPOSURE_TIME`).
* **Metadados Críticos:** Para cada quadro, salve o `CaptureResult` correspondente, especialmente:
  * `SENSOR_BLACK_LEVEL_PATTERN`
  * `SENSOR_WHITE_LEVEL`
  * `SENSOR_NOISE_PROFILE` (essencial para ponderar corretamente o ruído durante a fusão)
  * `STATISTICS_LENS_SHADING_CORRECTION_MAP`

#### B. Aceleração no Snapdragon 8 Elite
* Para processamento em tempo real ou próximo do real diretamente no S25U:
  * **C++ via Android NDK** combinado com **Vulkan Compute Shaders** ou **OpenCL** (para alinhamento por blocos e fusão Bayer paralela na GPU Adreno).
  * **Hexagon NPU (via QNN / LiteRT)** caso deseje adicionar uma etapa de *Semantic Rendering* (segmentação de céu, pele e vegetação) análoga ao Smart HDR 3–5.

#### C. Saída em Formato Compatível (Ultra HDR / ISO 21496-1)
Para replicar o comportamento do **Apple HDR Gain Map**, o Android suporta nativamente o formato **Ultra HDR** (base SDR em JPEG + mapa de ganho em metadados XMP/ISO 21496-1):
* Você pode gerar a imagem base SDR (8 bits) com *tone mapping* conservador.
* Calcular o mapa de ganho em escala logarítmica:
  $$\text{GainMap}(x, y) = \log_2\left(\frac{L_{\text{HDR}}(x, y)}{L_{\text{SDR}}(x, y)}\right)$$
* Empacotar usando a biblioteca oficial **libultrahdr** do Google em C++ ou as APIs de `Gainmap` do Android SDK (API 34+).

### 3. Referências e Projetos Open-Source para Base de Código
Se você não quiser escrever o alinhamento e a fusão Bayer do zero, estes são os melhores pontos de partida:
* **Google HDR+ Pipeline (Paper Técnico):** *"Burst Photography for High Dynamic Range and Low-Light Imaging on Mobile Cameras"* (Hasinoff et al., SIGGRAPH Asia 2016) — a base matemática exata usada tanto pelo Pixel quanto como inspiração para pipelines modernos.
* **MotionCam (Open Source / Android):** Implementação real de captura contínua RAW/DNG em smartphones Android com fusão multi-quadro.
* **LibRaw / RawSpeed / DNG SDK (Adobe):** Para leitura e escrita robusta de arquivos DNG com tags corretas.
* **libultrahdr (Google):** Biblioteca em C++ para codificar e decodificar imagens JPEG + Gain Map no padrão ISO 21496-1 (lido nativamente pelo iOS, Android, macOS e Windows).