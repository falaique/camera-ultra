# Dossiê Técnico: Acesso aos 200MP / 50MP via Camera HAL da Samsung em Apps de Terceiros

> Pesquisa consolidada a partir dos Samsung Developer Forums, XDA Developers, Reddit (`r/androiddev`, `r/GCamPort`, `r/GalaxyS23Ultra`, `r/S24Ultra`, `r/MotionCamPro`), 4PDA, GitHub e análises de engenharia reversa do HAL da Samsung (incluindo *"Samsung's Camera Castle Has a Package-Name Drawbridge"* / `S24CAM-Public`, `OneiOS/s24u-firmware-mining.md` e gists de `SemCameraParameter` / `scamera_sdk_util.jar`).

---

## 1. Resumo Executivo (O Cenário Real)

* **Pelo caminho público (Camera2 / CameraX / Samsung Camera SDK), é impossível:** nenhum app de terceiros (GCam, OpenCamera, ProShot, FreeDCam, MotionCam Pro) consegue capturar 200MP (`16320 × 12240`) ou 50MP (`8160 × 6120`) nativos pela API pública padrão nos Galaxy Ultra (S23U, S24U, S25U).
  * O **Samsung Camera SDK / Camera2 Extensions** (`com.samsung.android.camerasdkservice`) expõe apenas efeitos (Night, HDR, Bokeh, Face Retouch, Auto) — **não** expõe remosaic/alta resolução.
  * Na API pública padrão, a Samsung limita o stream da câmera traseira (`ID 0`) ao pixel binning 16-em-1 (**12.5MP = `4080 × 3060`** ou **12MP = `4000 × 3000`**), omitindo ou bloqueando `REQUEST_AVAILABLE_CAPABILITIES_ULTRA_HIGH_RESOLUTION_SENSOR` / `SCALER_STREAM_CONFIGURATION_MAP_MAXIMUM_RESOLUTION` para pacotes comuns.
  * Qualquer XML de GCam que "gere" foto de 50MP/200MP em Samsung está apenas fazendo **upscale digital** do stream de 12MP.
* **Como a Samsung realmente faz (e como contornar):** a Samsung não esconde os 50MP/200MP apenas em criptografia — ela usa uma arquitetura de **multiplexador no HAL (`UniHal`) + dispositivos internos ocultos ("mode devices") + filtro de nome de pacote + método oculto `setParameters(String)` + vendor tags proprietárias**.

---

## 2. Arquitetura Interna do HAL da Samsung (`UniHal`)

Tanto nos modelos **Snapdragon (Ultra: S23U / S24U / S25U)** quanto nos **Exynos**, a Samsung coloca uma camada proprietária chamada **UniHal** entre o `CameraService` do Android (`libcameraservice.so`) e o HAL do SoC:

* **Snapdragon (S23U / S24U / S25U):**
  * Init: `/vendor/etc/init/camera.unihal.rc` com a propriedade `vendor.camera.unihal.enable=true`
  * Provider: `/vendor/bin/hw/vendor.samsung.hardware.camera.provider-service_64`
  * Bibliotecas: `/vendor/lib64/camx.provider-impl.so`, `/vendor/lib64/camx.device-impl.so` (Qualcomm CamX/CHI + camada UniHal da Samsung)
* **Exynos:** `/vendor/lib64/hw/camera.s5e9945.so` (e equivalentes por SoC) + UniHal.

### Os "Mode Devices" Ocultos
Atrás dos 4 IDs públicos expostos por `CameraManager.getCameraIdList()` (normalmente `0`, `1`, `2`, `3`), o `dumpsys media.camera` revela **11+ dispositivos internos no HAL** (por exemplo, IDs **`20`, `21`, `23`, `52`, `54`, `56`, `58`** e faixas **`60–63`** nos Ultra).
* Eles **não** são todos lentes físicas diferentes — vários são **"mode devices"** (front-ends alternativos da mesma lente física que carregam as tabelas de stream de alta resolução como `8160 × 6120`, `16320 × 12240`, `HighresRaw`, `ExpertRAW` e `Fusion`).
* Quando um app comum tenta abrir `openCamera("20", ...)` ou `openCamera("56", ...)`, o `CameraService`/HAL rejeita com `"Unknown camera ID"`.

---

## 3. As 3 Trancas do HAL (e Como Passar por Cada Uma)

### Tranca 1 — A "Ponte Levadiça" por Nome de Pacote (`Package-Name Drawbridge`)
Engenharia reversa do `libcameraservice.so` e do `UniHal` (documentada em `S24CAM-Public` / artigo de Ehsas Sethi no Medium em dez/2026 e validada na prática pela comunidade de GCam com `_scan3d`/`_ruler`) revelou:

* O HAL chama rotinas internas como `checkCameraClient()` e `setCameraClientAppIndex(package)` e avalia a flag `isSamsungCamera` (visível no logcat como `isSamsungCamera: this package is Samsung app: true/false`).
* O UniHal classifica o cliente em `DEFAULT`, `CameraX`, `SDK`, parceiros hardcoded (Snapchat, WhatsApp, TikTok) ou **app Samsung** (`com.sec.android.app.camera`, `com.samsung.android.app.galaxyraw`, `com.samsung.android.scan3d`, `com.samsung.android.ruler` e **prefixo `com.samsung.*`**).
* **Descoberta crucial (Sem Root):** na análise feita no Galaxy S24 (One UI / Exynos), a checagem era **por string do `applicationId` (nome do pacote), e NÃO por assinatura criptográfica do APK**:
  * O mesmo app de teste compilado como `com.opencode.cameraprobe` recebia `"Unknown camera ID 20"`.
  * Reempacotado como **`com.samsung.s24cam`** (um pacote `com.samsung.*` inventado, sem root e sem chave de plataforma da Samsung), o HAL abriu diretamente os mode devices `20`, `23`, `56` e `58`.
  * **Na prática para Snapdragon Ultra:** os pacotes historicamente aceitos pela whitelist da Samsung sem conflitar com apps pré-instalados são:
    1. Prefixo customizado **`com.samsung.<seunome>`** (testar primeiro — mais limpo e evita colisão)
    2. **`com.samsung.android.scan3d`** (usado por builds GCam Samsung para liberar IDs `52`/`54`/`56`/`58`)
    3. **`com.samsung.android.ruler`** (Quick Measure, também presente na whitelist histórica)

> **Atenção:** dependendo da versão do One UI (6/7/8) e do modelo Snapdragon, alguns IDs ou streams privilegiados podem exigir também `android.permission.SYSTEM_CAMERA` ou exatamente `com.sec.android.app.camera` / `com.samsung.android.app.galaxyraw` — nesse caso, só com root (Seção 4).

---

### Tranca 2 — O Método Oculto `CameraDevice.setParameters(String)` / `scamera_sdk_util.jar`
Passar pela Tranca 1 abre o mode device, mas **o sensor ainda inicia em 12.5MP (binned)** até receber a string de parâmetros proprietária da Samsung (classes `SemCameraParameter` e `MakerBase` dentro de `com.samsung.android.camera.core2`).

A Samsung injeta no framework um método não-público em `CameraDeviceImpl` / `ICameraDeviceUser`, também acessível via a jar de sistema **`/system/framework/scamera_sdk_util.jar`**:

```java
// Carregamento via reflection (usado em engenharia reversa do SemCamera/PdkUtil)
PathClassLoader cl = new PathClassLoader(
    "/system/framework/scamera_sdk_util.jar",
    Log.class.getClassLoader()
);
Class<?> helper = Class.forName(
    "com.samsung.android.sdk.camera.impl.internal.CustomInterfaceHelper",
    true, cl
);
Method setSamsungParameter = helper.getMethod(
    "setSamsungParameter", CameraDevice.class, String.class
);
setSamsungParameter.invoke(null, cameraDevice, paramString);
```

*(No Android 12+, se a restrição de Hidden API bloquear `CameraDeviceImpl.setParameters` ou `CustomInterfaceHelper`, use a biblioteca **`org.lsposed.hiddenapibypass:hiddenapibypass`**, que funciona **sem root** no processo do próprio app.)*

#### Strings exatas enviadas pelo app nativo da Samsung:
1. **Logo após `onOpened(CameraDevice)` (antes de criar a sessão):**
   ```text
   first-entrance=true;samsungcamera=true;factorytest=false;shootingmode=0;operation_mode=none;recording_dr_mode=sdr;
   ```
2. **Antes / na criação da `CaptureSession` para modo Alta Resolução (50MP / 200MP):**
   ```text
   first-entrance=false;samsungcamera=true;factorytest=false;shootingmode=39;operation_mode=none;recording_dr_mode=sdr;
   ```

#### Tabela conhecida de `shootingmode` (`CONTROL_SHOOTING_MODE`):
| Valor | Modo interno |
| :---: | :--- |
| `0` | None / Inicialização |
| `1` | Auto / Photo |
| `3` | Video |
| `5` | Pro |
| `21` | Portrait |
| `31` | SuperNight |
| `38` | ExpertRAW |
| **`39`** | **`AiHighRes` (Pipeline 50MP / 200MP com Remosaic)** |
| `43` | Astro |

Segundo a documentação `LOCKS.md` da pesquisa no UniHal, **uma vez passado o gate de nome de pacote, o HAL confia cegamente nessa string de `setParameters()` sem validar assinatura**.

---

### Tranca 3 — `SessionConfiguration`, Vendor Tags (`samsung.android.*`) e o Pipeline de Remosaic (Tetra²pixel)

Mesmo com a Tranca 1 e a Tranca 2 abertas, existem 3 armadilhas técnicas que fazem o HAL dar `ERROR_CAMERA_DEVICE` ou crashar em `GetStreamForHiResScaler` (`SIGSEGV`) se configuradas errado:

1. **Vendor Tags e `SessionParameters`:**
   A Samsung usa vendor tags dinâmicas (nunca faça hardcode de tag ID em hex; descubra em runtime via `characteristics.getKeys()`, `getAvailableSessionKeys()` e `getAvailableCaptureRequestKeys()`):
   * `samsung.android.control.shootingMode`
   * `samsung.android.control.captureHint`
   * `samsung.android.control.dsMode` (Dynamic Shot / multi-frame)
   * `samsung.android.control.remosaic`
   * `samsung.android.sensor.streamType`
   * `samsung.android.scaler.availableJpegStreamConfigurations` (e demais `samsung.android.scaler.*`)
   * Além das chaves padrão AOSP (se o mode device expuser `ULTRA_HIGH_RESOLUTION_SENSOR`):
     * `CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP_MAXIMUM_RESOLUTION`
     * `OutputConfiguration.addSensorPixelModeUsed(CameraMetadata.SENSOR_PIXEL_MODE_MAXIMUM_RESOLUTION)`
     * `CaptureRequest.SENSOR_PIXEL_MODE = CameraMetadata.SENSOR_PIXEL_MODE_MAXIMUM_RESOLUTION`
2. **`operationMode` na `SessionConfiguration` (especialmente em Snapdragon CamX/CHI):**
   * O `SessionConfiguration(sessionType, outputs, executor, callback)` aceita valores `sessionType >= 0x8000` (faixa reservada para modos de operação OEM). No CamX/CHI da Qualcomm, pipelines de Remosaic/QuadCFA usam `operation_mode` dedicados na faixa `0x8000+` definidos na topologia CHI da Samsung. **Você precisa capturar o inteiro exato no `dumpsys media.camera` do seu aparelho** (Seção 5).
3. **Combinação exata de `Surface`s e o problema do Remosaic Tetra²pixel:**
   * O sensor **ISOCELL HP2 (200MP)** usa matriz **Tetra²pixel (blocos 4×4 da mesma cor)**, não Bayer RGGB tradicional.
   * **Para JPEG / YUV 200MP (`16320 × 12240`):** o HAL exige `shootingmode=39` + o conjunto exato de surfaces que o `HighResolutionPhotoMaker` da Samsung cria (ex.: preview YUV + `ImageReader` JPEG/YUV `16320×12240`, às vezes com superfície auxiliar de thumbnail/callback) para acionar o nó `com.samsung.node.remosaic` / E2E AI Remosaic no ISP/NPU.
   * **Para RAW (`RAW_SENSOR`) 200MP:** na maioria das firmwares Samsung, o HAL **não** entrega RAW 200MP remosaicado single-frame para fora do app da Samsung/Expert RAW (e mesmo se entregar um buffer cru `16320 × 12240`, ele virá em padrão Tetra²pixel 4×4 — exigindo um algoritmo próprio de remosaic antes de salvar um DNG compatível com Lightroom).
   * **Memória:** um único frame YUV/RAW de 200MP ocupa ~300–400 MB em RAM; configure `android:largeHeap="true"` e `maxImages = 1` ou `2` no `ImageReader`.

---

## 4. Comparativo: O Que Tentar Sem Root vs. Com Root

| Estratégia | Precisa Root? | O que destrava | Limitações |
| :--- | :---: | :--- | :--- |
| **1. Package spoofing (`com.samsung.<x>` / `scan3d` / `ruler`) + `HiddenApiBypass` + `setParameters("...shootingmode=39...")`** | **Não** | Acesso a mode devices ocultos (`20`, `21`, `52`, `54`, `56`, `58`...) e injeção de `SemCameraParameter` | Varia conforme One UI (6/7/8) e SoC (Exynos vs Snapdragon); alguns IDs podem exigir `SYSTEM_CAMERA` |
| **2. Root + Magisk (`/system/priv-app` + `privapp-permissions.xml` com `SYSTEM_CAMERA`)** | Sim | Libera câmeras marcadas como `SYSTEM_CAMERA` no `CameraService` | Ainda precisa passar pelo `checkCameraClient` do UniHal (combine com `com.samsung.*` ou hook) |
| **3. Root + LSPosed / Frida / Zygisk hook em `libcameraservice.so` e/ou `UniHal`** | Sim | Spoof em runtime de `clientPackageName` → `"com.sec.android.app.camera"` e bypass de `isSamsungCamera` / `checkCameraClient` para **qualquer** app | Requer cuidado com SELinux e atualização a cada update do One UI |
| **4. Root + Patch binário em `libcameraservice.so` / `camera.*.so` via módulo Magisk** | Sim | Libera permanentemente o HAL sem depender de hook em runtime | Alto risco de quebra em updates OTA; requer análise no Ghidra/IDA |

*(Nota: projetos como `Locardium/scam-unlock` no GitHub são módulos LSPosed focados em destravar travas de UI do app nativo da Samsung — como flash na ultrawide — e não expõem 200MP para apps de terceiros.)*

---

## 5. Roteiro Direto para o Claude Executar no Seu Aparelho (via ADB)

Como os **IDs exatos de câmera**, o **`operationMode` inteiro** e os **parâmetros exatos de `setParameters()`** variam entre S23 Ultra / S24 Ultra / S25 Ultra e versão do One UI, a forma mais rápida e 100% determinística de o Claude conseguir fazer funcionar é **espionar o próprio app da Samsung tirando uma foto em 200MP no seu aparelho**:

### Passo 1 — Capturar a sessão exata de 200MP do app nativo via `dumpsys`
1. Abra o app nativo **Câmera da Samsung**, coloque no modo **Foto → 200M** (com o viewfinder aberto na tela).
2. Com o celular conectado via USB, execute:
   ```bash
   adb shell dumpsys media.camera > dump_200mp.txt
   ```
3. Peça ao Claude para procurar em `dump_200mp.txt`:
   * Qual **`Camera ID`** está aberto pelo cliente `com.sec.android.app.camera` (ex.: `0`, `20`, `56`, `60`...).
   * Qual o valor exato de **`Operation mode`** (`0x8...` ou decimal) e **`Session parameters`**.
   * A lista exata de **`Stream[i]`** (resolução `16320 x 12240`, `format` — ex. `BLOB`/`JPEG`, `YUV_420_888`, `RAW16`/`IMPLEMENTATION_DEFINED` — `usage`, `dataSpace`, `sensorPixelMode`).
   * A tabela `Available stream configurations` e as vendor keys `samsung.android.*` daquele `Camera ID`.

### Passo 2 — Capturar a string exata de `setParameters()` e logs do UniHal ao vivo
1. Limpe o logcat e filtre enquanto alterna de **12M → 200M** e aperta o disparador no app nativo:
   ```bash
   adb logcat -c
   adb logcat -v time | findstr /I "CameraService isSamsungCamera UniHal setParameters shootingmode 16320 remosaic HighRes operation_mode Maker"
   ```
2. Isso vai mostrar exatamente:
   * A string literal enviada em `setParameters(...)` (confirmando se no seu aparelho 200MP usa `shootingmode=39` ou outro número, mais quaisquer chaves extras como `picture_size` ou `high_res`).
   * Qual `cameraId` foi aberto e qual `dsMode` / `sensorStreamType` foi selecionado.

### Passo 3 — (Opcional) Extrair o APK da Câmera nativa para leitura no JADX
```bash
adb shell pm path com.sec.android.app.camera
# depois faça adb pull do base.apk retornado e decompile com jadx
```
Peça ao Claude para inspecionar dentro de `com.samsung.android.camera.core2`:
* `SemCameraParameter` (todas as chaves de string aceitas por `setParameters`)
* `MakerPrivateKey` / `MakerPublicKey` (todos os nomes exatos de vendor tags `samsung.android.*`)
* A classe `Maker` de alta resolução (`HighResolutionPhotoMaker` / `PhotoMaker`) para ver a **ordem exata** de `setParameters()` → `createCaptureSession(SessionConfiguration)` → `CaptureRequest`.

### Passo 4 — Protótipo de Validação (Sem Root Primeiro)
Peça ao Claude para montar um app mínimo Android (`Camera2`) seguindo esta ordem exata:
1. Definir `applicationId = "com.samsung.cam200probe"` no `build.gradle` (se o `CameraManager` ainda ocultar o ID do Passo 1, testar `com.samsung.android.scan3d` e `com.samsung.android.ruler`).
2. Adicionar `org.lsposed.hiddenapibypass:hiddenapibypass` e chamar `HiddenApiBypass.addHiddenApiExemptions("")` na inicialização.
3. Chamar `cameraManager.getCameraCharacteristics(targetId)` e logar todas as chaves de `getKeys()`, `getAvailableSessionKeys()` e ambos os mapas (`SCALER_STREAM_CONFIGURATION_MAP` e `SCALER_STREAM_CONFIGURATION_MAP_MAXIMUM_RESOLUTION`).
4. Abrir `targetId` → invocar `CustomInterfaceHelper.setSamsungParameter(device, openParams)` (string do Passo 2) → invocar novamente com `sessionParams` (`shootingmode=39` ou o capturado no Passo 2).
5. Criar a `SessionConfiguration` replicando **identicamente** o `operationMode`, as `OutputConfiguration` (mesmos formatos e tamanhos, incluindo `16320 × 12240`) e os `sessionParameters` vistos em `dump_200mp.txt`.
6. Se no Passo 4 o `logcat` mostrar `isSamsungCamera: false` ou `SecurityException` / `Unknown camera ID` mesmo com `com.samsung.*`, então a sua build específica do One UI exige o **Caminho com Root** (estratégias 2–4 da Seção 4: `SYSTEM_CAMERA` + hook LSPosed/Frida em `libcameraservice.so`/`UniHal`).
