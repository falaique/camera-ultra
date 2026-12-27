# Documentação Técnica Oficial e Engenharia do Apple ProRAW

O detalhamento técnico oficial sobre o Apple ProRAW não se encontra reunido num único *whitepaper*, mas distribuído por dois pilares complementares: a documentação de engenharia da Apple (sessões da WWDC, referência de APIs do *Core Image* e do *AVFoundation*, e notas de suporte) e as especificações abertas Adobe Digital Negative (**DNG 1.6** e **DNG 1.7**), acompanhadas pelo código de referência do Adobe DNG SDK. A Apple documenta a estrutura do contentor, os controlos de captura em alta resolução e as APIs para manipular os dados lineares e o mapeamento de tons, mas mantém os pesos das redes neurais e a arquitetura interna exata do Deep Fusion e do Photonic Engine como propriedade intelectual não publicada.

Desde a introdução do ProRAW com base no padrão DNG 1.6 em dezembro de 2020 (iOS 14.3), duas evoluções técnicas alteraram significativamente o ecossistema e tornaram indispensável consultar fontes mais recentes. Primeiro, a partir do iPhone 16 Pro, a Apple passou a oferecer compressão **JPEG XL** ao abrigo do padrão **DNG 1.7**, reduzindo substancialmente o tamanho dos ficheiros de 48 MP. Segundo, na WWDC26, a Apple introduziu o pipeline **RAW 9** (para iOS 27, iPadOS 27, macOS 27 e visionOS 27), que unifica demosaicização e redução de ruído num modelo Core ML em mosaico (*tiled*) executado no Apple Neural Engine.

Este relatório consolida as fontes oficiais disponíveis até ao final de 2026, detalha a estrutura binária das *tags* DNG críticas para o ProRAW e apresenta procedimentos práticos para inspecionar ficheiros `.dng` via linha de comando (`exiftool` e `dng_validate`) e desativar o *tone mapping* local em Swift através de `CIRAWFilter`.

## Fontes Oficiais da Apple: WWDC e Documentação de API

Para engenheiros de imagem e programadores, o ponto de partida oficial divide-se entre as sessões técnicas da Apple Developer e a documentação de referência dos frameworks `CoreImage` e `AVFoundation`. As fontes principais organizam-se conforme o nível de abstração pretendido:

| Fonte Oficial | Referência / Identificador | Foco Técnico Principal |
| :--- | :--- | :--- |
| Sessão WWDC21 | *Capture and process ProRAW images* (Sessão 10160) | Arquitetura base do formato ProRAW, pipeline de captura e máscaras de segmentação semântica (*Semantic Mattes*). |
| Sessão WWDC26 | *Implement high resolution photo capture* (Sessão 304) | Captura de 24 MP e 48 MP via `AVFoundation`, priorização de qualidade e distinção entre captura de quadro único e fusão multi-frame. |
| Sessão WWDC26 | *Enhance RAW image processing with Core Image* (Sessão 305) | Pipeline **RAW 9** baseado em Core ML no Neural Engine, integração via `CIImageProcessorKernel` e alterações na API `CIRAWFilter`. |
| Documentação Core Image | Classe `CIRAWFilter` | Propriedades de descodificação e ajuste em espaço linear (`localToneMapAmount`, `isLocalToneMapSupported`, `linearSpaceFilter`, `baselineExposure`). |
| Apple Support | *About Apple ProRAW* (Artigo 119916, rev. abril de 2024) | Limites operacionais (sem Live Photos, Modo Retrato ou vídeo), tamanhos de ficheiro padrão (~25 MB a 12 MP; ~75 MB a 48 MP) e regras de exportação (`.dng` original vs. `.jpg` editado). |

Na captura de alta resolução documentada na sessão **WWDC26 304**, a Apple explicita que `AVCaptureSession` requer o *preset* `.photo` para suportar 24 MP e 48 MP, e que `maxPhotoDimensions` (definido a partir de `activeFormat.supportedMaxPhotoDimensions`, introduzido no iOS 16) funciona como um pedido ao sistema, não como uma garantia absoluta — as dimensões reais dependem da luz ambiente e dos recursos disponíveis, sendo reportadas em `AVCaptureResolvedSettings`. A sessão esclarece ainda uma diferença estrutural fundamental entre resoluções: 12 MP está disponível em todos os níveis de `photoQualityPrioritization` (`speed`, `balanced`, `quality`); **48 MP** requer `balanced` ou `quality` por se tratar de uma captura de quadro único; já as capturas fundidas multi-frame de **18 MP** (câmara frontal Center Stage no iPhone 17) e **24 MP** exigem estritamente priorização `quality`.

Na camada de processamento, os guias da Apple e notas técnicas da sessão **WWDC26 305** indicam que o pipeline **RAW 9** combina as etapas tradicionalmente separadas de demosaicização e redução de ruído num único modelo Core ML executado localmente em blocos (*tiles*) sobre o Apple Neural Engine. Este modelo exige centenas de execuções por imagem e requer buffers temporários para converter entre o formato planar do Core ML e os buffers intercalados do Core Image. Por defeito, o RAW 9 não está ativo: o programador deve optar explicitamente através de `CIRAWFilter` verificando se `supportedDecoderVersions` inclui `.version9`. Dispositivos que gravam DNG nativamente, como o iPhone em ProRAW, ficam automaticamente suportados pelo RAW 9 sem necessidade de calibração individual de câmara. Importa registar uma ressalva prática: em setembro de 2026, relatos nos fóruns oficiais da Apple Developer indicavam inconsistências nas versões beta de desenvolvimento do iOS 27 ao tentar ativar o descodificador RAW 9 com o código de exemplo apresentado na WWDC26.

## Especificação Aberta Adobe DNG 1.6, 1.7 e DNG SDK

Como o Apple ProRAW é um ficheiro Linear DNG construído sobre a extensão TIFF 6.0 / TIFF-EP (ISO 12234-2), a estrutura binária exata das *tags* que separam o *tone mapping* dos dados lineares encontra-se documentada publicamente pela Adobe. A especificação **DNG 1.6** (anunciada em dezembro de 2020 e finalizada em dezembro de 2021) introduziu suporte para BigTIFF (>4 GB), máscaras semânticas (`PhotometricMask` em sub-imagens DNG) e a *tag* `ProfileGainTableMap`. Posteriormente, a especificação **DNG 1.7 / 1.7.1.0** (junho de 2023) acrescentou colorimetria HDR, a variante `ProfileGainTableMap2` e suporte nativo para compressão **JPEG XL**.

### Estrutura e Ordem de Aplicação do ProfileGainTableMap

A *tag* `ProfileGainTableMap` (**Tag 52525 / 0xCD2D**, tipo `UNDEFINED`) armazena uma grelha bidimensional de ganhos espaciais utilizada para representar o mapeamento de tons local do Smart HDR / Deep Fusion sem o fixar de forma irreversível nos píxeis RGB lineares. Segundo as especificações DNG 1.6 e 1.7, esta *tag* declara os parâmetros `MapPointsV` (`LONG`), `MapPointsH` (`LONG`), `MapSpacingV` (`DOUBLE`), `MapSpacingH` (`DOUBLE`), `MapOriginV` (`DOUBLE`), `MapOriginH` (`DOUBLE`), `MapPointsN` (`LONG`), os pesos `MapInputWeights` e a matriz de valores de ganho (cujo tamanho de referência indicado na especificação segue a expressão `64 + (4 * MapPointsV * MapPointsH * MapPointsN)`).

Quanto à matemática do pipeline, a especificação estabelece que o `ProfileGainTableMap` deve ser aplicado **após** o ajuste de `BaselineExposure`, assumindo que os valores de `MapInputWeights` operam já sobre a imagem ajustada por essa exposição base. Existe ainda uma nuance de implementação documentada no ecossistema DNG relativamente ao local de armazenamento: embora a intenção original da especificação DNG 1.6 fosse colocar a *tag* 52525 no `IFD 0`, na prática ela surge frequentemente no Raw IFD / `SubIFD`, enquanto a especificação DNG 1.7 formalizou a *tag* `ProfileGainTableMap2` (**Tag 52544**) no `IFD 0`. O **Adobe DNG SDK 1.7.1** em C++ serve como referência de implementação, demonstrando em `dng_render.cpp` e `dng_ifd.cpp` a precedência exata entre a tabela do perfil, `ProfileGainTableMap2` e `ProfileGainTableMap`.

### Evolução para DNG 1.7 e Compressão JPEG XL

A partir da linha iPhone 16 Pro (e mantida no iPhone 17 Pro, onde análises de final de 2026 registam câmaras triplas de 48 MP em 0.5x, 1x e 4x, sendo 2x e 8x recortes de 12 MP), a Apple passou a oferecer compressão **JPEG XL** (`Compression = 52546 / 0xCD42`) dentro do contentor ProRAW. O padrão DNG 1.7 suporta codificação sem perdas e com perdas por *tile* ou *strip*, controlada por *tags* específicas no `IFD 0`:

| Opção de Formato ProRAW (48 MP) | Compressão / Padrão DNG | Tamanho Médio Estimado | Notas Técnicas e Compatibilidade |
| :--- | :--- | :--- | :--- |
| Most Compatible | JPEG Lossless (ITU-T T.81 SOF3, `Compression = 7`) | ~75 MB (estimativa oficial Apple) | Compatibilidade mais ampla com editores antigos; a 12 MP ocupa cerca de 25 MB. |
| JPEG-XL Lossless | JPEG XL (`Compression = 52546`, `JXLDistance = 0`) | ~46 MB (reportado pela imprensa especializada) | Preserva todos os dados com cerca de 40% menos espaço face ao JPEG Lossless. |
| JPEG-XL Lossy | JPEG XL (`Compression = 52546`, `JXLDistance > 0`) | ~20 MB (reportado pela imprensa especializada) | Descarta dados, mas mantém flexibilidade de edição em menor espaço. |

Na especificação DNG 1.7, `JXLDistance` (**Tag 52553**, `FLOAT`, `IFD 0`) com valor igual ou inferior a `0` indica codificação sem perdas, enquanto `JXLEffort` (**Tag 52554**, 1–9) e `JXLDecodeSpeed` (**Tag 52555**, 1–4) funcionam apenas como sugestões ao codificador e podem ser ignoradas na leitura. Para ficheiros com perdas gerados pelas ferramentas da Adobe, é ainda obrigatório aplicar o *opcode* `MapPolynomial` contido em `OpcodeList2` para reverter a curva de codificação e recuperar valores lineares.

Importa também registar uma discrepância empírica relevante para quem analisa ficheiros reais: embora a documentação de referência e o material da Apple caracterizem o ProRAW como um Linear DNG de **12 bits**, um relato da comunidade obtido ao inspecionar um ficheiro ProRAW comprimido com JPEG XL via `exiftool` reportou `Bits Per Sample = 10 10 10`. Ao construir pipelines de processamento automatizados, convém ler efetivamente a *tag* `BitsPerSample` do `SubIFD` principal em vez de assumir sempre 12 bits fixos.

## O Que Não É Documentado Oficialmente: Deep Fusion e Photonic Engine

Não existe documentação técnica oficial aberta, código-fonte ou artigo académico da Apple que revele a topologia das redes neurais, os pesos treinados ou os critérios exatos de seleção de quadros do **Deep Fusion** (introduzido no iOS 13.2 e descrito em publicações secundárias como a fusão de nove exposições ao nível do píxel) ou do **Photonic Engine** (introduzido em 2022 na gama iPhone 14 para aplicar o Deep Fusion mais cedo sobre dados de sensor não comprimidos). As análises mais detalhadas sobre o comportamento prático do pipeline provêm de programadores de aplicações de câmara de terceiros — como a **Lux Optics**, criadora do **Halide**, cuja arquitetura *Process Zero* contorna o processamento neural computacional da Apple através das APIs de baixo nível do `AVFoundation` para gravar Bayer RAW puro de 12 bits limitado a 12 MP — e de comunidades de software livre (como `LibRaw`, `Darktable`, `RawTherapee` e `Immich`).

Esta opacidade e a evolução do formato têm consequências concretas na interoperabilidade fora do ecossistema Apple:

1. **Omissão de `ProfileGainTableMap`:** Leitoras baseadas em versões de `LibRaw` ou `Sharp` que ignoram a *tag* `ProfileGainTableMap` exibem ficheiros ProRAW como imagens subexpostas, escuras e com baixo contraste, porque renderizam os dados lineares sem a curva de ganho esperada.
2. **Incompatibilidade com DNG 1.7 / JPEG XL:** Compilações padrão de `LibRaw` (mesmo a versão 0.22.0) que não sejam compiladas com `USE_DNGSDK` e que não invoquem `LibRaw::set_dng_host()` falham ao abrir ficheiros ProRAW JPEG XL de iPhones recentes.

## Inspeção Prática de Ficheiros ProRAW via Linha de Comando

Para auditar a estrutura real de um ficheiro `.dng` ProRAW — incluindo hierarquia de `SubIFD`, esquema de compressão, *tags* de ganho e pré-visualizações JPEG embutidas —, as duas ferramentas padrão da indústria são o **ExifTool** e o utilitário **`dng_validate`** do Adobe DNG SDK.

### Auditoria de Tags e SubIFDs com ExifTool

Execute os comandos abaixo no terminal para inspecionar um ficheiro `foto.dng`:

1. **Mapear a árvore de IFDs e SubIFDs (resolução, tipo de subficheiro, fotometria e compressão):**
   ```bash
   exiftool -a -G1 foto.dng | egrep 'Subfile Type|Image Width|Image Height|Photometric|Compression'
   ```
   O indicador `-G1` identifica o grupo exato (`IFD0`, `SubIFD`, `SubIFD1`, etc.) onde cada entrada reside, permitindo distinguir rapidamente a imagem linear principal das máscaras auxiliares e das miniaturas.

2. **Inspecionar nomes reais das *tags* DNG, software e presença de `ProfileGainTableMap`:**
   ```bash
   exiftool -a -G1 -s -Software -CreatorTool -ProfileGainTableMap -Compression -BitsPerSample foto.dng
   ```
   A opção `-s` devolve os nomes técnicos das *tags* em vez das descrições legíveis. Para listar absolutamente todos os metadados com o respetivo grupo, utilize `exiftool -a -G1 -s foto.dng`.

3. **Listar e extrair as pré-visualizações JPEG embutidas** (úteis para comparar o aspeto pretendido pela Apple com a descodificação linear pura):
   ```bash
   exiftool -G1 -a -s -Preview:all foto.dng
   exiftool -b -PreviewImage -w _preview.jpg foto.dng
   ```
   Para extrair todas as pré-visualizações de uma só vez mantendo o nome do ficheiro de origem, pode recorrer a `exiftool -a -b -W %d%f_%t%-c.%s -preview:all foto.dng`.

4. **Análise estrutural de baixo nível (dump hexadecimal e offsets):**
   ```bash
   exiftool -v3 foto.dng
   ```
   O modo `-v3` (`-verbose3`) detalha a organização binária dos blocos TIFF/IFD; combinando `-v` e `-h` (`-htmlDump`) obtém um relatório HTML com *hex dump* dos metadados.

### Validação de Conformidade e Opcodes com `dng_validate`

O utilitário de linha de comando **`dng_validate`**, incluído no Adobe DNG SDK, verifica a conformidade estrutural de um ficheiro perante a especificação DNG, descodifica os estágios internos da imagem e lista todas as listas de *opcodes* (`OpcodeList1`, `OpcodeList2`, `OpcodeList3`) com os respetivos parâmetros.

Em Linux ou Windows, o DNG SDK 1.7.1 pode ser compilado com CMake (utilizando projetos como `DNG-CMake`) ligando às bibliotecas de sistema `libjpeg`, `libjxl` e `zlib`, com as opções `-DBUILD_DNG_VALIDATE=ON` e `-DDNG_WITH_JXL=ON`. Uma vez compilado, execute:

```bash
dng_validate -v foto.dng
```

As opções principais documentadas em `dng_validate.cpp` incluem `-v` (modo verboso), `-d <limite>` (limite de linhas de *dump*, implica `-v`), `-b4` (interpolação Bayer de quatro cores), `-size`, `-min`, `-max`, `-proxy` e seleção do espaço de cor de saída de `-cs1` (`sRGB`, predefinição) até `-cs6` (`ProPhoto RGB` em `-cs3`, `Gray Gamma 2.2` em `-cs6`). Em scripts de automação, tenha em conta que o `dng_validate` mapeia erros internos do SDK através da fórmula `error_code - 100000 + 100` para evitar colisões com o código de saída `1` do AddressSanitizer.

## Extração Linear e Controlo do Tone Mapping em Swift com CIRAWFilter

Para desativar a curva de ganho local da Apple (derivada do `ProfileGainTableMap`) e trabalhar sobre a imagem ProRAW em espaço linear através do Core Image, utiliza-se a classe `CIRAWFilter`. O exemplo seguinte demonstra como verificar o suporte a *tone mapping* local, zerar `localToneMapAmount`, opcionalmente ativar o descodificador **RAW 9** (quando disponível no sistema operativo) e configurar um `CIContext` otimizado para exportação sem *caching* intermédio:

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

    // Nota: em RAW 9, colorNoiseReductionAmount deixa de ter efeito;
    // detailAmount e moireReductionAmount deixam de ser necessários/suportados.
    // É possível intervir diretamente em espaço linear via `rawFilter.linearSpaceFilter`.

    return rawFilter.outputImage
}

// Configuração recomendada na WWDC26 305 para exportação ou processamento em lote
let exportContext = CIContext(options: [
    .cacheIntermediate: false,
    .memoryLimit: 512
])
```

Ao integrar este fluxo em aplicações de produção com **RAW 9**, considere três boas práticas extraídas das notas da sessão WWDC26 305:

- **Validação dinâmica de controlos:** Consulte sempre `isSupported` antes de expor *sliders* na interface do utilizador, pois propriedades como `colorNoiseReductionAmount` (gerida automaticamente pelo modelo Core ML), `detailAmount` e `moireReductionAmount` deixam de atuar ou de ser suportadas no RAW 9.
- **Desempenho e memória em mosaicos (*tiling*):** Em implementações personalizadas de `CIImageProcessorKernel`, controle explicitamente o tamanho dos blocos com `apply(withTiledExtent:inputs:arguments:)` (por exemplo, blocos de 512 × 512 píxeis) e reutilize buffers de trabalho recicláveis via `output.temporaryPixelBuffer(identifier:format:width:height:pixelBufferAttributes:)` utilizando `kCVPixelFormatType_64RGBAHalf` para evitar alocações repetidas por bloco.
- **Injeção de filtros lineares:** A propriedade `linearSpaceFilter: CIFilter?` (disponível desde o iOS 15) permite inserir transformações personalizadas de cor ou matrizes de calibração diretamente enquanto a imagem ProRAW permanece em espaço linear, antes da renderização final.