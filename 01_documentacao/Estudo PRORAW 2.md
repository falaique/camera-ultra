# Conversa Completa: Arquitetura Apple ProRAW, Especificações Oficiais e Engenharia para Sensores de 50 MP / 200 MP

Este documento reúne todo o conteúdo técnico discutido na conversa, organizado em sequência cronológica e temática.

---

## 1. Fundamentos: O Que É o Apple ProRAW e Como Funciona o Deep Fusion

O **Apple ProRAW** é um formato de contêiner **Linear DNG (Digital Negative 1.6)** que armazena dados de imagem já submetidos à demosaicização e à fusão computacional multi-frame (como o Deep Fusion, Smart HDR e Photonic Engine), preservando a profundidade de cor de 12 bits e o espaço de cor linear para pós-produção.

Diferente de um arquivo Bayer RAW tradicional (que grava a matriz mosaico crua de um único disparo antes da interpolação de cores), o ProRAW divide o pipeline de imagem da Apple ao meio: executa a etapa computacional de redução de ruído e detalhamento no momento do clique, mas retém o mapeamento de tons final (*tone mapping*) e os ajustes de cor como metadados editáveis.

### Como funciona o Deep Fusion no pipeline
O Deep Fusion é um motor de processamento neural voltado para cenários de iluminação média a baixa, atuando pixel a pixel antes mesmo da geração do arquivo final:

1. **Buffer contínuo (Zero Shutter Lag):** Antes de o obturador ser pressionado, o sensor captura continuamente quadros com exposições curtas e padrão em um buffer circular na memória.
2. **Disparo de longa exposição:** No exato instante do clique, o sensor captura um quadro adicional de exposição mais longa para registrar detalhes nas áreas de sombra.
3. **Seleção e alinhamento:** O ISP (*Image Signal Processor*) e a CPU/GPU selecionam os melhores quadros curtos (para congelar movimento) e o quadro longo, alinhando-os em nível de subpixel para compensar tremores de mão ou movimentação na cena.
4. **Fusão neural pixel a pixel:** O Neural Engine analisa os quadros selecionados em quatro estágios de frequência espacial (das texturas mais finas às transições de luz suaves) e sintetiza um único quadro composto, maximizando a nitidez de microtexturas (tecidos, pele, folhagens) e suprimindo ruído de crominância e luminância.

### Arquitetura e Pipeline Técnico do Apple ProRAW

#### Etapa A: Fusão e Demosaicização Antecipada
* **Fusão Multi-Frame:** O sistema executa o Smart HDR (para alcance dinâmico) ou o Deep Fusion / Modo Noite (para textura e baixa luz) diretamente sobre os dados brutos do sensor.
* **Demosaicização no ISP:** Algoritmos de fusão multi-frame exigem alinhamento espacial de subpixel, o que obriga a interpolação dos filtros Bayer/Quad-Bayer durante o empilhamento. Por isso, o ProRAW já é gravado como um DNG Linear demosaicizado (cada pixel já possui valores RGB definidos, sem mosaico Bayer).

#### Etapa B: Separação de Metadados (Padrão DNG 1.6)
Em parceria com a Adobe, a Apple introduziu tags específicas na especificação DNG 1.6 para impedir que a curva de contraste da Apple fique "queimada" (irreversível) nos pixels:

* **Dados Lineares de 12 bits:** Os pixels são armazenados em espaço linear com codificação sem perdas (*lossless*) de 12 bits (4.096 níveis por canal RGB), entregando até cerca de 14 pontos (*stops*) de alcance dinâmico.
* **Profile Gain Table Map (PGTM):** Em vez de aplicar o *tone mapping* local do Smart HDR diretamente nos valores RGB, o pipeline salva esse mapa de ganho dinâmico em uma tag separada dentro do DNG. Softwares compatíveis (como Lightroom, Capture One ou o app Fotos) leem essa tabela para exibir a foto inicialmente com o visual padrão da Apple, mas permitem reduzir ou zerar a intensidade desse mapeamento durante a edição.
* **Mapas de Segmentação Semântica (*Semantic Mattes*):** O Neural Engine gera máscaras em escala de cinza identificando elementos específicos da cena (pele, cabelos, céu, vegetação) e as embute como camadas auxiliares no DNG. Isso permite aplicar nitidez ou ajustes tonais seletivos sem afetar tons de pele.

### Comparativo: Bayer RAW vs. Apple ProRAW vs. HEIF/JPEG

| Característica | Bayer RAW (Puro) | Apple ProRAW | HEIF / JPEG Padrão |
| :--- | :--- | :--- | :--- |
| **Estrutura dos Dados** | Mosaico Bayer bruto (1 frame) | Linear DNG demosaicizado (multi-frame) | Raster comprimido finalizado |
| **Profundidade de Cor** | 10 a 12 bits | 12 bits (codificação sem perdas) | 8 bits (JPEG) ou 10 bits (HEIF) |
| **Deep Fusion / Smart HDR** | Não aplicado | Aplicado na captura (reversível via PGTM) | Aplicado e fixado nos pixels |
| **Ruído em Baixa Luz** | Alto (limitação física do sensor pequeno) | Baixo (reduzido pela fusão neural) | Baixo |
| **Controle de Demosaicização** | Total no editor | Nenhuma (já demosaicizado) | Nenhuma |
| **Tamanho Médio (12 MP / 48 MP)** | ~15 MB / ~50 MB | ~25 MB / ~75 MB | ~2 MB a 5 MB |

### Implicações Práticas na Pós-Produção
* **Recuperação de altas luzes e sombras:** Como os dados base permanecem lineares e com ganho separado pelo `Profile Gain Table Map`, você consegue recuperar altas luzes estouradas ou abrir sombras sem os artefatos de compressão e sem o ruído cromático típico de um RAW de quadro único.
* **Limitação de nitidez nativa:** Como o Deep Fusion atua antes da gravação do DNG, o microcontraste e a redução de ruído já estão consolidados nos pixels — algo que não pode ser totalmente desfeito se a cena tiver excesso de processamento neural.
* **Compatibilidade com LUTs e perfis de cor:** Ao abrir um ProRAW em editores que ignoram a tag `Profile Gain Table Map`, a imagem parecerá inicialmente muito escura e com baixo contraste, pois estará exibindo os dados lineares puros sem a curva de ganho da Apple.

---

## 2. Documentação Técnica Oficial e Engenharia do Apple ProRAW

O detalhamento técnico oficial sobre o Apple ProRAW não se encontra reunido num único *whitepaper*, mas distribuído por dois pilares complementares: a documentação de engenharia da Apple (sessões da WWDC, referência de APIs do *Core Image* e do *AVFoundation*, e notas de suporte) e as especificações abertas Adobe Digital Negative (**DNG 1.6** e **DNG 1.7**), acompanhadas pelo código de referência do Adobe DNG SDK. A Apple documenta a estrutura do contentor, os controlos de captura em alta resolução e as APIs para manipular os dados lineares e o mapeamento de tons, mas mantém os pesos das redes neurais e a arquitetura interna exata do Deep Fusion e do Photonic Engine como propriedade intelectual não publicada.

Desde a introdução do ProRAW com base no padrão DNG 1.6 em dezembro de 2020 (iOS 14.3), duas evoluções técnicas alteraram significativamente o ecossistema e tornaram indispensável consultar fontes mais recentes. Primeiro, a partir do iPhone 16 Pro, a Apple passou a oferecer compressão **JPEG XL** ao abrigo do padrão **DNG 1.7**, reduzindo substancialmente o tamanho dos ficheiros de 48 MP. Segundo, na WWDC26, a Apple introduziu o pipeline **RAW 9** (para iOS 27, iPadOS 27, macOS 27 e visionOS 27), que unifica demosaicização e redução de ruído num modelo Core ML em mosaico (*tiled*) executado no Apple Neural Engine.

### Fontes Oficiais da Apple: WWDC e Documentação de API

| Fonte Oficial | Referência / Identificador | Foco Técnico Principal |
| :--- | :--- | :--- |
| **Sessão WWDC21** | *Capture and process ProRAW images* (Sessão 10160) | Arquitetura base do formato ProRAW, pipeline de captura e máscaras de segmentação semântica (*Semantic Mattes*). |
| **Sessão WWDC26** | *Implement high resolution photo capture* (Sessão 304) | Captura de 24 MP e 48 MP via `AVFoundation`, priorização de qualidade e distinção entre captura de quadro único e fusão multi-frame. |
| **Sessão WWDC26** | *Enhance RAW image processing with Core Image* (Sessão 305) | Pipeline **RAW 9** baseado em Core ML no Neural Engine, integração via `CIImageProcessorKernel` e alterações na API `CIRAWFilter`. |
| **Documentação Core Image** | Classe `CIRAWFilter` | Propriedades de descodificação e ajuste em espaço linear (`localToneMapAmount`, `isLocalToneMapSupported`, `linearSpaceFilter`, `baselineExposure`). |
| **Apple Support** | *About Apple ProRAW* (Artigo 119916, rev. abril de 2024) | Limites operacionais (sem Live Photos, Modo Retrato ou vídeo), tamanhos de ficheiro padrão (~25 MB a 12 MP; ~75 MB a 48 MP) e regras de exportação (`.dng` original vs. `.jpg` editado). |

Na captura de alta resolução documentada na sessão **WWDC26 304**, a Apple explicita que `AVCaptureSession` requer o *preset* `.photo` para suportar 24 MP e 48 MP, e que `maxPhotoDimensions` (definido a partir de `activeFormat.supportedMaxPhotoDimensions`, introduzido no iOS 16) funciona como um pedido ao sistema, não como uma garantia absoluta — as dimensões reais dependem da luz ambiente e dos recursos disponíveis, sendo reportadas em `AVCaptureResolvedSettings`. A sessão esclarece ainda uma diferença estrutural fundamental entre resoluções: 12 MP está disponível em todos os níveis de `photoQualityPrioritization` (`speed`, `balanced`, `quality`); **48 MP** requer `balanced` ou `quality` por se tratar de uma captura de quadro único; já as capturas fundidas multi-frame de **18 MP** (câmara frontal Center Stage no iPhone 17) e **24 MP** exigem estritamente priorização `quality`.

Na camada de processamento, os guias da Apple e notas técnicas da sessão **WWDC26 305** indicam que o pipeline **RAW 9** combina as etapas tradicionalmente separadas de demosaicização e redução de ruído num único modelo Core ML executado localmente em blocos (*tiles*) sobre o Apple Neural Engine. Por defeito, o RAW 9 não está ativo: o programador deve optar explicitamente através de `CIRAWFilter` verificando se `supportedDecoderVersions` inclui `.version9`.

### Especificação Aberta Adobe DNG 1.6, 1.7 e DNG SDK

Como o Apple ProRAW é um ficheiro Linear DNG construído sobre a extensão TIFF 6.0 / TIFF-EP (ISO 12234-2), a estrutura binária exata das *tags* que separam o *tone mapping* dos dados lineares encontra-se documentada publicamente pela Adobe. A especificação **DNG 1.6** (anunciada em dezembro de 2020 e finalizada em dezembro de 2021) introduziu suporte para BigTIFF (>4 GB), máscaras semânticas (`PhotometricMask` em sub-imagens DNG) e a *tag* `ProfileGainTableMap`. Posteriormente, a especificação **DNG 1.7 / 1.7.1.0** (junho de 2023) acrescentou colorimetria HDR, a variante `ProfileGainTableMap2` e suporte nativo para compressão **JPEG XL**.

#### Estrutura e Ordem de Aplicação do ProfileGainTableMap
A *tag* `ProfileGainTableMap` (**Tag 52525 / 0xCD2D**, tipo `UNDEFINED`) armazena uma grelha bidimensional de ganhos espaciais utilizada para representar o mapeamento de tons local do Smart HDR / Deep Fusion sem o fixar de forma irreversível nos píxeis RGB lineares. Segundo as especificações DNG 1.6 e 1.7, esta *tag* declara os parâmetros `MapPointsV` (`LONG`), `MapPointsH` (`LONG`), `MapSpacingV` (`DOUBLE`), `MapSpacingH` (`DOUBLE`), `MapOriginV` (`DOUBLE`), `MapOriginH` (`DOUBLE`), `MapPointsN` (`LONG`), os pesos `MapInputWeights` e a matriz de valores de ganho (cujo tamanho de referência segue a expressão `64 + (4 * MapPointsV * MapPointsH * MapPointsN)`).

A especificação estabelece que o `ProfileGainTableMap` deve ser aplicado **após** o ajuste de `BaselineExposure`. O **Adobe DNG SDK 1.7.1** em C++ serve como referência de implementação em `dng_render.cpp` e `dng_ifd.cpp`.

#### Evolução para DNG 1.7 e Compressão JPEG XL

| Opção de Formato ProRAW (48 MP) | Compressão / Padrão DNG | Tamanho Médio Estimado | Notas Técnicas e Compatibilidade |
| :--- | :--- | :--- | :--- |
| **Most Compatible** | JPEG Lossless (ITU-T T.81 SOF3, `Compression = 7`) | ~75 MB (estimativa oficial Apple) | Compatibilidade mais ampla com editores antigos; a 12 MP ocupa cerca de 25 MB. |
| **JPEG-XL Lossless** | JPEG XL (`Compression = 52546`, `JXLDistance = 0`) | ~46 MB (reportado pela imprensa especializada) | Preserva todos os dados com cerca de 40% menos espaço face ao JPEG Lossless. |
| **JPEG-XL Lossy** | JPEG XL (`Compression = 52546`, `JXLDistance > 0`) | ~20 MB (reportado pela imprensa especializada) | Descarta dados, mas mantém flexibilidade de edição em menor espaço. |

### Inspeção Prática de Ficheiros ProRAW via Linha de Comando

#### Auditoria de Tags e SubIFDs com ExifTool
1. **Mapear a árvore de IFDs e SubIFDs:**
   ```bash
   exiftool -a -G1 foto.dng | egrep 'Subfile Type|Image Width|Image Height|Photometric|Compression'
   ```
2. **Inspecionar nomes reais das tags DNG, software e `ProfileGainTableMap`:**
   ```bash
   exiftool -a -G1 -s -Software -CreatorTool -ProfileGainTableMap -Compression -BitsPerSample foto.dng
   ```
3. **Listar e extrair pré-visualizações JPEG embutidas:**
   ```bash
   exiftool -G1 -a -s -Preview:all foto.dng
   exiftool -b -PreviewImage -w _preview.jpg foto.dng
   ```
4. **Análise estrutural de baixo nível (dump hexadecimal e offsets):**
   ```bash
   exiftool -v3 foto.dng
   ```

#### Validação de Conformidade e Opcodes com `dng_validate`
```bash
dng_validate -v foto.dng
```

### Extração Linear e Controlo do Tone Mapping em Swift com CIRAWFilter

```swift
import CoreImage
import Foundation

func loadLinearProRAW(from url: URL) -> CIImage? {
    guard let rawFilter = CIRAWFilter(imageURL: url) else {
        return nil
    }

    // Opt-in explícito para o pipeline RAW 9 (iOS/iPadOS/macOS/visionOS 27+)
    if rawFilter.supportedDecoderVersions.contains(.version9) {
        rawFilter.decoderVersion = .version9
    }

    // Remove o ganho espacial/tone mapping local da Apple se o ficheiro o suportar
    if rawFilter.isLocalToneMapSupported {
        rawFilter.localToneMapAmount = 0.0
    }

    // Exemplo de propriedades ativas calibradas
    rawFilter.exposure = 0.0
    rawFilter.luminanceNoiseReductionAmount = 0.0
    rawFilter.sharpnessAmount = 0.0

    return rawFilter.outputImage
}

// Configuração recomendada na WWDC26 305 para exportação ou processamento em lote
let exportContext = CIContext(options: [
    .cacheIntermediate: false,
    .memoryLimit: 512
])
```

---

## 3. Análise de Viabilidade: ProRAW em Sensores de 50 MP e 200 MP

**Pergunta:** *Sobre esse estudo, como ficaria o ProRAW em um sensor de 200 MP Bayer? E em um de 50 MP Bayer? Seria viável?*

**Resposta:** **50 MP é totalmente viável e já segue a lógica atual do ProRAW (como os 48 MP do iPhone), enquanto 200 MP em um pipeline estilo ProRAW (Linear DNG de 12 bits) esbarra em gargalos pesados de largura de banda, memória e tamanho de arquivo — exigindo compromissos sérios.**

Como o ProRAW não é um RAW mosaico bruto, mas um **Linear DNG já demosaicizado (3 canais RGB por pixel)** combinado com fusão multi-frame, o impacto de subir a resolução escala rapidamente (pixels × 3 canais × profundidade de bits × frames no buffer).

### 1. Sensor de 50 MP (Bayer / Quad-Bayer / Tetra²pixel)
* **Veredito:** Totalmente viável (é o padrão prático atual).
* **Tamanho do arquivo (Linear DNG RGB):**
  * JPEG Lossless (DNG 1.6): ~75 MB a 80 MB por foto.
  * JPEG-XL Lossless (DNG 1.7): ~45 MB a 50 MB (cerca de 40% menor).
  * JPEG-XL Lossy: ~20 MB a 22 MB.
* **Pipeline de captura:** Em 50 MP completos, fazer alinhamento subpixel de 9 frames no Neural Engine exige muita RAM e gera atraso de obturador (*shutter lag*). Por isso, geralmente recorre-se a captura de **quadro único** em boa luz, caindo para *pixel binning* de 12,5 MP em baixa luz.
* **Velocidade de leitura (*Readout*):** ~15–20 ms, mantendo o *Zero Shutter Lag* (ZSL) funcional.

### 2. Sensor de 200 MP (ex: ISOCELL HP2 / HP9)
* **Veredito:** Tecnicamente possível, mas inviável para uso contínuo sem cortes severos no pipeline.
* **Explosão no tamanho do arquivo:**
  * Dados descomprimidos (12 bits RGB linear):
    $$200.000.000 \text{ pixels} \times 3 \text{ canais} \times 1,5 \text{ bytes (12 bits)} = \mathbf{900\text{ MB por foto}}$$
  * JPEG Lossless (DNG 1.6): **300 MB a 350 MB por foto**.
  * JPEG-XL Lossless (DNG 1.7): **180 MB a 210 MB**.
  * JPEG-XL Lossy: **75 MB a 90 MB**.
* **Gargalo de RAM e Buffer Circular (ZSL):** Manter 8 a 10 frames de 200 MP em 12/14 bits na RAM exigiria **3 GB a 4 GB de memória dedicada apenas para o buffer da câmera**.
* **Tempo de Readout e *Shutter Lag*:** O *readout* completo de 200 MP gira em torno de **50 ms a 100+ ms**, inviabilizando o *Zero Shutter Lag*.

### Resumo Comparativo

| Parâmetro (Estimativa) | 12 MP (Binning) | 50 MP (Quad-Bayer) | 200 MP (16-in-1 Bayer) |
| :--- | :--- | :--- | :--- |
| **Dados RGB Lineares (12-bit)** | ~54 MB | ~225 MB | ~900 MB |
| **DNG JPEG Lossless** | ~25 MB | ~75–80 MB | ~300–350 MB |
| **DNG JPEG-XL Lossless** | ~15 MB | ~45–50 MB | ~180–210 MB |
| **Fusão Multi-frame (Deep Fusion)** | Completa (8–9 frames) | Parcial / Single-frame | Inviável em tempo real (1–2 frames) |
| **Zero Shutter Lag (ZSL)** | Sim | Sim (com restrições) | Não (atraso perceptível) |
| **Viabilidade Prática** | Ideal para dia a dia / baixa luz | Viável (padrão atual de topo) | Apenas para paisagem/estúdio com luz boa |

---

## 4. Usando o Binning 4-em-1 (50 MP) como Entrada Padrão do Sensor de 200 MP

**Pergunta:** *O sensor de 200 já entrega nativamente RAW de 50 com binning 4-1; poderia ser esse 50 MP o sensor já padrão que entra no pipeline do ProRAW?*

**Resposta:** **Sim, perfeitamente.** Usar o modo **50 MP (binning 4-em-1)** como a entrada base para um pipeline estilo ProRAW não só é viável, como é **a arquitetura mais inteligente** para um sensor de 200 MP (como o ISOCELL HP2/HP9).

* No modo **50 MP (4-em-1)**, o circuito analógico do sensor soma as cargas de grupos de **2×2 pixels** da mesma cor *antes* da conversão analógico-digital (ADC).
* O resultado que sai pela interface MIPI CSI-2 para o ISP já é um fluxo **Quad-Bayer de 50 MP** com **4× menos largura de banda** e **4× mais área de captação por superpixel** (reduzindo o ruído de leitura e aumentando o alcance dinâmico nativo).
* **Regime automático ideal (sweet spot):**
  * **Boa luz / Luz moderada:** Entra em **50 MP (binning 4-em-1)** no pipeline ProRAW.
  * **Baixa luz severa / Movimento rápido:** O sensor chaveia o *binning* para **12,5 MP (16-em-1)** para empilhar 9+ quadros com *Zero Shutter Lag* instantâneo.

---

## 5. Projeto de Pipeline ProRAW para as Lentes do Galaxy S25 Ultra

**Pergunta:** *Se você fosse fazer o pipeline das lentes do S25 Ultra para ter ProRAW, como faria?*

**Resposta:** A estratégia ideal usa a API `Camera2` (`ImageFormat.RAW_SENSOR`) unificando a saída das lentes em torno do ponto doce de cada sensor:

### 1. Mapeamento de Entrada por Lente
* **Principal (200 MP, ISOCELL HP2):**
  * *Boa luz:* **50 MP (binning 4-em-1)**.
  * *Baixa luz / Movimento:* **12,5 MP (binning 16-em-1)**.
* **Ultrawide (50 MP) e Telefoto 5x (50 MP):**
  * *Boa luz:* **50 MP nativos** (ou 12,5 MP em *binning* 4-em-1 abaixo de ~50 lux).
  * *Baixa luz:* **12,5 MP (4-em-1)**.
* **Telefoto 3x (10 MP):**
  * Sempre em **10 MP nativos** (sem *binning*, dependendo 100% da fusão multi-frame).

### 2. Os 4 Estágios do Pipeline (Android / Snapdragon 8 Elite)
1. **Estágio A — Captura com Buffer Circular (`RAW_SENSOR`):** `ImageReader` contínuo em `RAW_SENSOR` mantendo de 6 a 8 frames base na RAM + `captureBurst` assíncrono com quadros subexpostos (-2 EV / -3 EV) e, se escuro, um quadro longo.
2. **Estágio B — Alinhamento Subpixel e Fusão (Antes do Demosaic):** Processamento em Vulkan/OpenCL ou TFLite/SNPE com alinhamento por blocos (16×16 pixels) e média ponderada para eliminar ruído sem gerar *ghosting*.
3. **Estágio C — Demosaicização e Espaço Linear (12-bit RGB):** *Remosaic + demosaic* gerando matriz **RGB Linear** mantida em FP16 durante o processamento e quantizada para **12 bits** na saída.
4. **Estágio D — Separação de Metadados (Empacotamento DNG 1.6 / 1.7):**
   * Gravar o mapa de ganho 2D na tag `ProfileGainTableMap` (Tag 52525).
   * Embutir *Semantic Mattes* em baixa resolução (ex: 1024 px com *upscale* bilinear) como `SubIFD`.
   * Comprimir usando **JPEG-XL Lossless** (`Compression = 52546`, `JXLDistance = 0`), mantendo arquivos de 50 MP na faixa de **45–50 MB**.

### 3. Limitações Práticas no Android e Contornos
* **Trava de 50 MP / 200 MP na Camera2 API:** Quando a Samsung expõe o `RAW_SENSOR` para apps de terceiros apenas em 12 MP no `StreamConfigurationMap`, o mesmo pipeline pode ser rodado em 12 MP com excelente alcance dinâmico e ruído.
* **Gravação em lote assíncrona:** A compressão JPEG-XL e a montagem do `.dng` devem rodar em fila em *background* (coroutines / `WorkManager`), liberando o obturador assim que os quadros `RAW_SENSOR` estiverem na RAM.