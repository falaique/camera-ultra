# Especificação Técnica: Pipeline de Exposição e Foco (AE/AF) para Android (S25 Ultra)

## 1. Contexto e Problema Atual (Bug)
* **Sintoma:** Ao abrir o aplicativo de câmera em modo foto no Samsung Galaxy S25 Ultra, o preview inicia com a exposição travada (superexposto ou subexposto). A exposição só é corrigida após o primeiro toque do usuário na tela; depois disso, o comportamento de acompanhamento contínuo (idle) funciona normalmente.
* **Causa Raiz Provável (Camera2 / CameraX):**
  1. `CONTROL_AE_MODE` sendo inicializado em `OFF` ou com valores residuais manuais (`SENSOR_EXPOSURE_TIME` / `SENSOR_SENSITIVITY`) antes da primeira interação.
  2. `CONTROL_AE_LOCK` iniciando como `true` por engano.
  3. Ausência de um `MeteringRectangle` válido/zerado em `CONTROL_AE_REGIONS` na subida do `setRepeatingRequest()`, fazendo o HAL da Samsung aguardar o primeiro `trigger` de toque para iniciar o loop de Auto Exposure (3A).

---

## 2. Referência de Comportamento (Padrão iPhone / AVFoundation)
O objetivo é replicar a fluidez do sistema nativo do iPhone:
* **Fotômetro Padrão:** Medição **matricial inteligente (avaliativa / *multi-zone*)** em modo contínuo (`continuousAutoExposure`), ajustando suavemente em tempo real.
* **Toque Simples (*Tap to Expose/Focus*):** O fotômetro muda temporariamente para uma medição **ponderada ao ponto de interesse** (entre *spot* e *center-weighted*), priorizando uma região de **15% a 20%** centrada na coordenada `(x, y)` do toque.
* **Auto-Reset (*Subject Area Change*):** Após um toque simples, se o usuário movimentar o aparelho ou a luz da cena mudar bruscamente, o sistema limpa a região de interesse e retorna ao modo matricial contínuo.
* **Toque Longo (*Lock*):** Trava a exposição e/ou foco ignorando mudanças de cena, com suporte ao **desacoplamento de travamento (AE Lock / AF Lock independentes)** inspirado no Modo Pro da Samsung.

---

## 3. Máquina de Estados Expandida (Camera2 API)

O aplicativo deve manter duas flags independentes de estado: `isAeLocked: Boolean` e `isAfLocked: Boolean`, centralizadas em um único método `apply3AState()` que atualiza o `setRepeatingRequest()`.

| Estado / Ação | `CONTROL_AE_MODE` / `LOCK` | `CONTROL_AE_REGIONS` | `CONTROL_AF_MODE` / `TRIGGER` | Comportamento |
| :--- | :--- | :--- | :--- | :--- |
| **Idle (Abertura / Reset)** | `ON` / `false` | `MeteringRectangle(0,0,0,0,0)` ou `null` | `CONTINUOUS_PICTURE` / `IDLE` | **Matricial contínuo + AF contínuo.** Acompanha cena e movimento em tempo real. |
| **Tap to Expose/Focus (Toque simples)** | `ON` / `false` | Região de **15%–20%** no `(x, y)` (peso `1000`) | `AUTO` (one-shot `TRIGGER_START`, depois `IDLE`) | **Prioriza o ponto tocado** para luz e foco. Sujeito ao auto-reset por mudança de cena. |
| **AE/AF Lock (Toque longo padrão)** | `ON` / **`true`** | Região de **15%–20%** no `(x, y)` | `AUTO` (travado após `START`) / `IDLE` | **Travamento duplo.** Ignora mudanças de cena até novo toque/reset. |
| **Só AE Lock (Exposição travada)** | `ON` / **`true`** | Região de **15%–20%** no `(x, y)` | `CONTINUOUS_PICTURE` / `IDLE` | **Trava a luz**, mas o foco continua acompanhando objetos em movimento. |
| **Só AF Lock (Foco travado)** | `ON` / **`false`** | `MeteringRectangle(0,0,0,0,0)` (matricial) | `AUTO` (travado após `START`) / `IDLE` | **Trava a distância focal**, mas a exposição continua compensando mudanças de luz. |

---

## 4. Diretrizes de Implementação (Checklist Técnico)

### 4.1. Correção da Inicialização (`onConfigured`)
Garantir que o primeiro `CaptureRequest.Builder` de preview seja configurado de forma limpa antes de iniciar o `setRepeatingRequest()`:
* `CONTROL_MODE = CaptureRequest.CONTROL_MODE_AUTO`
* `CONTROL_AE_MODE = CaptureRequest.CONTROL_AE_MODE_ON`
* `CONTROL_AE_LOCK = false`
* `CONTROL_AE_EXPOSURE_COMPENSATION = 0`
* `CONTROL_AE_PRECAPTURE_TRIGGER = CaptureRequest.CONTROL_AE_PRECAPTURE_TRIGGER_IDLE` (nunca deixar `START` no repeating request; ele deve ser usado apenas em `capture()` único).
* `CONTROL_AE_REGIONS = arrayOf(MeteringRectangle(0, 0, 0, 0, 0))` (retângulo zerado com peso `0` é mais seguro no HAL da Samsung para forçar o reset matricial).
* **Verificação:** Garantir que parâmetros manuais (`SENSOR_EXPOSURE_TIME`, `SENSOR_SENSITIVITY`) não estejam sendo aplicados acidentalmente na inicialização.
* **Telemetria de Debug:** Monitorar `CONTROL_AE_STATE` no `TotalCaptureResult`. No boot, a transição esperada é `INACTIVE` $\rightarrow$ `SEARCHING` $\rightarrow$ `CONVERGED`.

### 4.2. Travamento Independente de AF (Detalhe Crítico do Camera2)
Diferente da exposição (`CONTROL_AE_LOCK`), não existe um booleano nativo `CONTROL_AF_LOCK`.
* **Para travar o AF:** Alterar `CONTROL_AF_MODE` para `CONTROL_AF_MODE_AUTO`, disparar um `capture()` único com `CONTROL_AF_TRIGGER_START`, e manter o repeating request com `CONTROL_AF_MODE_AUTO` e `CONTROL_AF_TRIGGER_IDLE`. A lente permanecerá fisicamente travada nessa distância focal.
* **Para destravar o AF:** Voltar `CONTROL_AF_MODE` para `CONTROL_AF_MODE_CONTINUOUS_PICTURE` e disparar um `capture()` único com `CONTROL_AF_TRIGGER_CANCEL`.

### 4.3. Mapeamento de Coordenadas (`MeteringRectangle`)
* Mapear as coordenadas `(x, y)` do toque da UI considerando o `SCALER_CROP_REGION` (e não o tamanho bruto da tela, evitando erros de *aspect ratio* entre 4:3 e 16:9).
* Definir o tamanho do retângulo entre **15% e 20%** da menor dimensão do `SCALER_CROP_REGION`.
* Aplicar `clamp()` em `left`, `top`, `width` e `height` para garantir que o retângulo nunca ultrapasse os limites do `SENSOR_INFO_ACTIVE_ARRAY_SIZE`.

### 4.4. Detector de Auto-Reset (*Subject Area Change*)
Como o Android não possui equivalente direto ao `AVCaptureDeviceSubjectAreaDidChange`, implementar um detector leve ativado **apenas quando não houver locks ativos** (`!isAeLocked && !isAfLocked` após toque simples):
* **Gatilho por Movimento (Giroscópio / Acelerômetro):** Se a rotação acumulada ultrapassar **$\sim 15^\circ - 20^\circ$** ou houver aceleração brusca por mais de **300 ms**, acionar reset.
* **Gatilho por Luminância:** No `onCaptureCompleted`, comparar o produto `SENSOR_EXPOSURE_TIME * SENSOR_SENSITIVITY` com o momento do toque. Se houver variação superior a **1.5 a 2.0 stops** sustentada por ~1 segundo, acionar reset.
* **Ação de Reset:** Retornar `CONTROL_AE_REGIONS` ao retângulo zerado, `CONTROL_AE_LOCK = false`, `CONTROL_AF_MODE = CONTINUOUS_PICTURE` e limpar os indicadores visuais da tela.

---

## 5. Especificação de UX (Controles de Lock Desacoplados)
1. **Toque Longo:** Abre o retângulo combinado `AE/AF LOCK`, travando ambos os eixos.
2. **Pílulas de Controle:** Exibir dois botões/cadeados clicáveis juntos ao retângulo: `[🔒 AE]` e `[🔒 AF]`.
   * Alternar o cadeado **`AE`** modifica apenas `isAeLocked` (se destravado, retorna `AE_REGIONS` ao matricial contínuo).
   * Alternar o cadeado **`AF`** modifica apenas `isAfLocked` (se destravado, retorna o foco ao `CONTINUOUS_PICTURE`).
3. **Regra do Auto-Reset:** Se pelo menos um dos eixos estiver travado (`isAeLocked || isAfLocked`), o auto-reset ignora completamente o eixo travado e mantém o comportamento contínuo apenas no eixo livre.