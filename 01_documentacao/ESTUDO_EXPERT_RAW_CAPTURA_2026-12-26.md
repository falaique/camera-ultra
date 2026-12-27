# Estudo estático: como o Expert RAW 6.0.02.8 captura (26/12/2026)

Só leitura de código (jadx/smali). Nada foi executado. **[S]** = suposição/inferência.

Caminhos relativos a `estudo/expertraw/java/sources/com/samsung/android/app/galaxyraw/`. Abreviações: `ERPM` = `core2/maker/ExpertRawPhotoMaker.java`; `PPMB` = `core2/maker/ProcessingPhotoMakerBase.java`; `MPI` = `core2/node/mfrp/mpi/v1/MpiMfrpNode.java`.

## 0. Resumo

- O app **não calcula o bracketing**. Uma biblioteca nativa recebe o último resultado do preview e devolve a lista de quadros (EV, ISO, tempo, pixel mode, ZSL ou não).
- No disparo comum de 12 MP o app manda ao HAL só **contagem, lista de EV e modo**, numa rajada. ISO e tempo por quadro ficam com o HAL.
- A fusão é da Samsung (`libMultiFrameProcessing40`, modelo de IA de 3D ISP/redução de ruído nos assets). Ela devolve o RAW fundido e um bloco de metadados extras do DNG, incluindo BaselineExposure.
- A captura depende de chaves `samsung.android.*`, parâmetro privado de câmera e `OutputConfiguration.semCreateOutputConfiguration`.

`assets/variation/paradigm/pa3q/galaxyraw-feature.xml`: saídas 4000x3000 (l.7), 8160x6120 (l.10), 5712x4284 (l.12), 16320x12240 (l.15); labs de exposição múltipla (l.53), astro e ND (a seguir). O 200 MP é compatível com o S25 Ultra; a ligação `pa3q` = S25 Ultra é conhecimento externo **[S]**, o XML não diz o nome do aparelho.

## 1. Sessão e streams

- Sessão `SessionConfiguration` tipo **0 (regular)**, sem operation mode próprio; os parâmetros de sessão vêm do builder (`core2/device/CamDeviceImpl.java:1305`). Preview usa TEMPLATE 1 e foto TEMPLATE 2 (`core2/maker/PhotoMakerBase.java:872-873`).
- Chaves de sessão: mapa padrão em `core2/container/DeviceConfiguration.java:233-267` (streamType, flipMode, colorSpaceMode, recordingDrMode etc.), filtrado pelas chaves de sessão que a câmera anuncia (`core2/maker/MakerBase.java:1383`; `PhotoMakerBase.java:829`).
- `samsung.android.control.shootingMode` entra em todo builder (`MakerBase.java:537`). O modo do Expert RAW é **38** (`ERPM:866`).
- Parâmetro privado em string (`samsungcamera`, `shootingmode`, `vtmode`...) (`MakerBase.java:473`), aplicado por reflexão em `CustomInterfaceHelper.setSamsungParameter` do `/system/framework` (`core2/local/internal/PdkUtil.java:17`). `samsungcamera=true` só para pacotes de uma lista fixa da Samsung (`core2/PublicMetadata.java:14`).
- Streams: preview; callback YUV do preview (usado no gesto de palma, `ERPM:1294`); JPEG e YUV opcionais da 1ª imagem (`ERPM:1358-1365`); **até 5 streams RAW** (FIRST..FIFTH_RAW, `ERPM:1498-1512`); miniatura.
- Tamanhos e formatos RAW vêm da característica `samsung.android.scaler.availableExpertRawStreamConfigurations` (`ERPM:1381`), em quíntuplas (id de opção, largura, altura, sensor pixel mode, formato; 0 vira RAW_SENSOR) (`core2/CamCapabilityContainer.java:101-119`). São aceitos RAW10, RAW12, RAW_PRIVATE e RAW_SENSOR (`ERPM:153` e o filtro seguinte). Sem a característica, há fallback para um RAW só.
- Cada saída usa `semCreateOutputConfiguration(-1, surface, 0, opção)` + `setPhysicalCameraId` (`CamDeviceImpl.java:879-881`); opção = 2 no primeiro RAW e `2 | id<<16` nos demais (`ERPM:1506`).
- Os valores reais de tamanho/formato por lente **não estão no código** (vêm do HAL).

## 2. Quadros por disparo

### Quem decide (12 MP)
1. Cada resultado de preview é guardado no nó de fusão (`ERPM:1353-1355`).
2. No disparo, `updateEvList()` chama `getFrameRequestInfo(hdrMode, lowLightFusion, cameraId, shutter)` (`ERPM:1836-1853`).
3. O nó alimenta a lib com zoom, AEB, peso HDR, sol, calor, memória, brilho, sensibilidade WDR, ganho do sensor e tempo (`MPI:1173-1193`).
4. Volta `modo MFRP + FrameInfo[]`, cada um com `ev, iso, et, sensorPixelMode, inputMode (0=OIS, 1=ZSL)` (`core2/container/FrameInfo.java`, `MfrpFrameRequestInfo.java`).
5. A **quantidade é o tamanho dessa lista**, somada ao `dynamicShotHint` (`ERPM:1839-1845`, `1682-1700`).

### O que vai na rajada (`ERPM:1704-1813`)
- `dynamicShotHint` = (modo << 16) | N. Modo 176 quando o modo MFRP é ZSL; senão 170 (`ERPM:1855-1859`).
- `multiFrameEvList`: `byte[21]`, **só com os quadros não ZSL** (limite de 21). A unidade do byte não foi determinada.
- `expertRawCaptureInfo` = `[quadros não ZSL, 1 se referência curta]`.
- O ISO/`et` do `FrameInfo` **não** é repassado por este maker.
- N requests iguais, cada um com o alvo RAW principal; envio em rajada.

### Exceção de quadro único
AE manual/prioridade **e** obturador > 250 ms resulta em 1 quadro (`ERPM:81`, `ERPM:1348-1350`).

### ZSL
- Os modos ZSL são decididos pela lib (`inputMode`). Não achei anel de buffers RAW no app nem `CONTROL_ENABLE_ZSL`; os quadros ZSL parecem vir do buffer interno do HAL, sinalizado pelo modo 176 e por `expertRawCaptureInfo` **[S]**.
- `CONTROL_CAPTURE_INTENT = STILL_CAPTURE` nos modos ZSL e a partir do índice = nº de quadros ZSL (`ERPM:1762-1790`).

### Catálogo de modos
`core2/container/ExpertRawShotMode.java:129` em diante lista dezenas de modos por cena (externo, interno, baixa luz, ELL, AEB com referência curta, "single 12/50MP", "long exposure", 50/200 MP ArcSoft). O número do modo vem da lib.

### Alta resolução
`ArcHighResExpertRawPhotoMaker.java:286` pede a lista a outro nó (ArcSoft) e dispara `mRawRequestCount` RAWs (`:1962`), com `targetPictureSize` para a imagem auxiliar (`:1946`). `HighResExpertRawPhotoMaker.java:770-788` usa também o `sensorPixelMode` por quadro. Qual maker o aparelho usa em cada resolução não foi verificado.

## 3. Chaves no disparo RAW (12 MP)

| Chave | Valor | Onde |
|---|---|---|
| `samsung.android.control.dynamicShotHint` | (modo<<16)\|N | ERPM:1759 |
| `samsung.android.control.dynamicShotExtraInfo` | do resultado do preview | ERPM:1760 |
| `samsung.android.control.expertRawCaptureInfo` | int[2] | ERPM:1761 |
| `android.control.captureIntent` | 2 | ERPM:1763, 1789 |
| `samsung.android.control.dynamicShotDeviceInfo` | se suportada | ERPM:1766 |
| `samsung.android.control.capturePhysicalId` | id físico | ERPM:1768 |
| `samsung.android.control.multiFrameEvList` | byte[21] | ERPM:1769 |

As demais configurações (exposição, WB, foco) vêm do builder de foto. Declarações das chaves: `core2/local/vendorkey/SemCaptureRequest.java:148-216`.

Outros modos (não RAW de 12 MP) usam `CONTROL_AE_EXPOSURE_COMPENSATION` por quadro, com EVs de característica do fabricante, padrão {0, 0, 0, -3} (`PPMB:453-480`).

## 4. Fusão e DNG

- JNI genérico: `libnode-jni.so` (`core2/node/NativeNode.java`, bloco `static`), com comandos numerados. O MPI usa init(100), prepare(101), setInputData(102), process(109), getFrameRequestInfo(112), setAiModel(114) (`MPI:112-140`).
- Cadeia nativa **[S, por strings]**: `libnode-jni` → `libAIQSolution_MPI40` → `libMultiFrameProcessing40` (+ `...Tuning`, wrappers ArcSoft, SNAP).
- Modelo: `assets/GRAW_3DISP_AI_NR_V5_5_4_832X1072X3_e3188.pb` (`MPI:79`).
- Cada quadro entra como `BufferInfo` + `ExtraCaptureInfo` (`MPI:886-945`). Só ao chegar o último roda a fusão. O metadado representativo é o do quadro de referência.
- Entradas por sequência: modo HDR, compensação EV, modo AE/prioridade, área ativa, padrão Bayer, crop/zoom, calor, memória, AEB, face, flip, compressão (`MPI:856-884`).
- Metadados por quadro exigidos (anotação `@RequiredCaptureMetadata` em `MPI`): ganhos e matriz de cor, ponto neutro, preto dinâmico, mapa de lens shading, tempo, ISO, post-RAW boost, ganho total, captureEv, multiFrameEv, DRC, WDR (tempo/sensibilidade), rawSensorInfo, região válida, giroscópio, brilho, índice de ruído.
- Falta de quadros: **não há fusão parcial**, só erro (`MPI`, `processIncompleteMerge`).
- Saídas: buffer RAW fundido (`MPI:376`), metadados extras do DNG (`MPI:386-390`, anexados em `:732`/`:805`), miniatura, debug e tipo de compressão.
- DNG: escrito por `core2/node/DngManageNode.java:33-34` (nativo, `libdng_sdk`), com `DngMetadata` montado em `core2/util/DngUtils.java:89` (matrizes, forward, calibração, neutro, perfil de ruído, preto/branco, CFA, EXIF, `exposure_compensation` = compensação x passo, `:472`).
- Compressão linear: DEFAULT, NON_LINEAR_12BIT, LINEAR_12BIT, LINEAR_14BIT (`core2/PrivateMetadata.java:47-51`).
- `libMultiFrameProcessing40` tem `DNGMetaFill::getBaselineExposure` e escreve BaselineExposure, BaselineSharpness, LinearizationTable, NoiseProfile, ProfileGainTableMap, ProfileToneCurve e ProfileName. **A fórmula do BaselineExposure não foi analisada** (exigiria desmontar a lib).

## 5. Astro, exposição múltipla, ND

### Astrofoto (`core2/maker/AstroPhotoMaker.java`)
- As durações vêm da lib ArcSoft (`getCaptureDurationsList`, `:490`; wrapper `libAstrophotoWrapper`, símbolo `GetTotalCaptureDurations`). A UI tem curta/média/longa. **Os segundos não foram achados** no Java.
- `getEVList(duração)` devolve `[N, iso x5, et x5, ev x5]` (`:421-460`).
- Manda `multiSensorSensitivityList`, `multiExposureTimeList`, `multiFrameEvList`; N requests (`:386-395`). Se a câmera não faz isso sozinha, AE OFF + `SENSOR_SENSITIVITY`/`SENSOR_EXPOSURE_TIME` por quadro; do 5º em diante repete o 5º valor (`:397-410`). N, ISO e tempos reais só em execução.
- Astro retrato tem lista própria (`:1340-1380`). Há disparo de calibração (`:1294`).

### ND em software (`core2/maker/SwNdFilterPhotoMaker.java`)
- `getEVList(valorND, evComp)` devolve `[N, K, iso x K, et x K, ev x K]` (`:326-355`); o ciclo de K valores se repete até N.
- Manual por quadro usa `samsung.android.sensor.sensitivityInternal` e `exposureTimeInternal` (`:299-305`). Fusão RAW na lib ArcSoft (`libSWNDFilterWrapper`). Valores de N/ISO/tempo não estão no Java.

### Exposição múltipla (`core2/maker/MultiExposurePhotoMaker.java`)
- É manual: cada disparo captura **um** YUV + **um** RAW (`:1577-1595`); há modo burst com `burstShotFps = 10` (`:1491-1510`).
- A mistura é do nó Samsung (`libMultiExposureEngine`), com modo de blend e nº alvo de fotos (`SecMultiExposureNode.java:270, 501`). O padrão de quadros ao entrar no lab é 2 (`setting/labs/LabsSettingActivity.java:419`). Máximo não determinado.

## 6. O que dá para repetir

### Com Camera2 puro
- Rajada `captureBurst` de RAW_SENSOR por lente com AE OFF, ISO e tempo por quadro (nosso `Bkt.java` já faz a base).
- Receita inspirada: vários quadros curtos iguais + poucos mais escuros; referência curta em cena de alto contraste; quadro único acima de 250 ms em manual (o limiar é deles; a adequação ao nosso motor é **[S]**).
- Anel ZSL próprio com RAW no preview repetitivo (limitado por memória e stall do sensor) **[S]**.
- Guardar por quadro o `TotalCaptureResult` (preto/branco dinâmico, lens shading, perfil de ruído, ganhos, matriz) e usá-lo na fusão, como eles.
- Astro/ND/exposição múltipla: sequência longa com alinhamento e média próprios.
- DNG: `DngCreator` não expõe BaselineExposure. Para isso, escrever DNG próprio ou editar o tag depois.

### Depende de chave/biblioteca do fabricante
- `multiFrameEvList`, `dynamicShotHint`, `expertRawCaptureInfo`, listas de ISO/tempo, `capturePhysicalId`, streams `availableExpertRaw*` e opção de stream `sem*`.
- Ler/usar chave do fabricante de app comum **pode** funcionar se o HAL a anunciar ao nosso pacote **[S]**; conferir no aparelho com `getAvailableCaptureRequestKeys/SessionKeys`. O HAL pode filtrar por pacote, parâmetro `samsungcamera` ou assinatura **[S]**.

### Privilégio de sistema
- O manifest declara, entre outras, `android.permission.SYSTEM_CAMERA` (`decoded/AndroidManifest.xml`, XML binário). Quais IDs/streams exigem isso não foi determinado.
- As libs de fusão carregam dependências do sistema e do fornecedor. Reusá-las dentro do nosso APK não foi verificado; além disso há o modelo nativo e o contrato de metadados. Para o motor próprio, a recomendação é não depender delas.

### Sugestão para o motor próprio **[S]**
1. Planejador nosso: entrada = resultado do preview; saída = lista (EV, ISO, tempo), como o `FrameInfo`.
2. Rajada RAW manual com a mesma lente, referência escolhida explicitamente.
3. Fusão Bayer (alinhar, pesar pelo perfil de ruído, rejeitar movimento), sem merge parcial silencioso.
4. DNG com BaselineExposure = EV que subexpusemos.

## Não determinado
- Lógica interna do planejador (ISO, tempos, EV, contagem) e fórmula do BaselineExposure (nativos).
- Tamanhos/formatos reais por lente no S25 Ultra; duração do astro; tabelas do ND; máximo da exposição múltipla.
- Se o HAL aceita as chaves vindas de `br.camera.ultra`.
