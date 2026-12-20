# Especificação Técnica: Equalização e Preview WYSIWYG (Foto vs. Vídeo) no Android Camera2 API

Este documento consolida a análise técnica das divergências de cor, exposição e faixa dinâmica (HDR) observadas entre o preview do modo **Vídeo** e o preview do modo **Foto**, além das instruções exatas de implementação (chaves `Camera2`, perfis de faixa dinâmica e ajustes de calibração) para unificar os pipelines.

---

## 1. Diagnóstico Comparativo (Baseado nos Prints de Referência)

A análise lado a lado dos viewfinders mostra um comportamento clássico de pipelines separados no ISP (*Image Signal Processor*):

### 1.1. Câmera Frontal (Selfie)
* **Balanço de Branco (AWB) e Tint:** O preview de **Vídeo** (`HDR` ativo) mantém brancos mais neutros nas paredes e tons de pele mais naturais (leve viés neutro-oliva). O preview de **Foto** aplica um *shift* para **quente/magenta**, perceptível nos tons de pele.
* **Curva de Contraste e Altas Luzes:** O **Vídeo** entrega um *roll-off* suave nas altas luzes e preserva a profundidade das sombras (tecido preto). A **Foto** eleva os meios-tons e endurece o microcontraste.
* **Nitidez (*Sharpening*):** O modo **Foto** aplica *edge enhancement* mais agressivo nas texturas finas. O modo **Vídeo** mantém textura mais orgânica.

### 1.2. Câmera Traseira 1x (Lápis na Caneca — ambos em `+2.0 EV`)
* **Exposição Real vs. Slider:** Mesmo com ambos exibindo `+2.0`, o preview de **Vídeo** protege melhor os *highlights* no papel branco e no batente da janela. O preview de **Foto** sobe aproximadamente **+0.3 a +0.5 EV** a mais na cena inteira.
* **Saturação e Luminância de Cor:** A **Foto** acentua a vibrância dos **verdes** (suculenta e vegetação ao fundo) e dos **amarelos/laranjas** dos lápis. O **Vídeo** preserva maior densidade e fidelidade cromática.
* **Sombras e Microtextura:** Na caneca preta, o modo **Foto** aplica *shadow lifting* (levantamento de sombras) mais forte, lavando o preto para um tom acinzentado e ressaltando poeira/textura do plástico.

---

## 2. Por que o preview de Foto diverge do Vídeo (e da foto final)

1. **Templates de Captura Diferentes:** O modo Vídeo costuma operar com `TEMPLATE_RECORD` e `DynamicRangeProfiles.HLG10` (ou HDR contínuo em 10-bit) no próprio *stream* de preview. O modo Foto normalmente abre em `TEMPLATE_PREVIEW` SDR (8-bit) e só aplica o *multi-frame HDR* após o disparo.
2. **Descasamento de Exposição:** No modo Foto, o viewfinder aparece superexposto/estourado antes do clique e só é "salvo" no pós-processamento HDR. No modo Vídeo, o *tone mapping* de proteção de altas luzes já está ativo em tempo real (*WYSIWYG*).

---

## 3. Instruções de Implementação para o Desenvolvedor (Android / Camera2)

### 3.1. Ativar HDR / Dynamic Range Real no Surface de Preview (Foto)
Para que o preview do modo Foto tenha o mesmo *roll-off* de altas luzes do modo Vídeo (Android 13+ / API 33+):

* Configurar o perfil dinâmico no `OutputConfiguration` do `Surface` de preview da Foto para espelhar o do Vídeo:
  ```kotlin
  val dynamicRangeProfiles = characteristics.get(
      CameraCharacteristics.REQUEST_AVAILABLE_DYNAMIC_RANGE_PROFILES
  )
  if (dynamicRangeProfiles?.supportedProfiles?.contains(DynamicRangeProfiles.HLG10) == true) {
      previewOutputConfig.dynamicRangeProfile = DynamicRangeProfiles.HLG10
  }
  ```
* **Ponto de atenção (Ultra HDR / RAW):** Verificar via `StreamConfigurationMap` / `DynamicRangeProfiles.getProfileCaptureRequestConstraints(HLG10)` se o HAL do dispositivo permite uso simultâneo de `HLG10` no preview + captura `RAW_SENSOR` ou `JPEG_R` (Ultra HDR).
* **Fallback caso o HAL bloqueie `HLG10` + `RAW`:** Manter o preview SDR, mas forçar o `TONEMAP_MODE` e o *metering* de exposição do Vídeo dentro do `CaptureRequest` do preview de Foto (ou aplicar um shader GLSL/Vulkan de compressão de altas luzes).

### 3.2. Chaves do `CaptureRequest` para Equalização Direta
Aplicar no `CaptureRequest.Builder` do preview do modo Foto os mesmos valores/modos que já produzem o resultado desejado no modo Vídeo:

| Parâmetro | Chave `CaptureRequest` | Ação Recomendada no Preview de Foto |
| :--- | :--- | :--- |
| **Nitidez (Edges)** | `EDGE_MODE` | Reduzir de `HIGH_QUALITY` para `FAST` ou `OFF` (igualar à suavidade do vídeo). |
| **Redução de Ruído** | `NOISE_REDUCTION_MODE` | Alinhar com o vídeo (`FAST` ou `MINIMAL`) para evitar textura artificial no visor. |
| **Curva de Tone Map** | `TONEMAP_MODE` | Usar `TONEMAP_MODE_PRESET_CURVE` ou `CONTRAST_CURVE` / espelhar a curva do vídeo, evitando *shadow lifting* excessivo. |
| **Exposição / AE** | `CONTROL_AE_EXPOSURE_COMPENSATION` | Auditar se há offset oculto entre Foto e Vídeo quando o slider está no mesmo EV (`+2.0`). |
| **Balanço de Branco** | `CONTROL_AWB_MODE` / `COLOR_CORRECTION_GAINS` | Garantir que o modo AWB seja idêntico entre os streams; se necessário, compensar o viés magenta/quente. |
| **Matriz de Cor** | `COLOR_CORRECTION_TRANSFORM` | Espelhar a matriz CCM do modo Vídeo quando o processamento for manual (`COLOR_CORRECTION_MODE_TRANSFORM_MATRIX`). |
| **Modo de Cena** | `CONTROL_SCENE_MODE` | Desativar modos automáticos que forcem saturação extra no preview de foto. |

### 3.3. Ajuste Fino de Calibração (Shader / LUT no Preview de Foto)
Se mesmo igualando as chaves do `CaptureRequest` o HAL do fabricante aplicar processamento distinto no *stream* de Foto, aplicar uma correção leve no shader de renderização do viewfinder (OpenGL ES / Vulkan) do modo Foto:

* **Exposição:** `-0.3 EV` a `-0.5 EV` (ou compressão suave de *highlights* / *toe* mais denso nos pretos).
* **Tint (Verde ↔ Magenta):** `-2` a `-4` (deslocar sutilmente de **magenta para verde** para limpar os tons de pele).
* **Saturação Global / Seletiva:** Reduzir entre **8% e 12%**, com foco nos canais de **verde** e **vermelho/laranja**.
* **Sombras:** Reduzir o *shadow boost* para que o preto mantenha a mesma densidade vista no preview de Vídeo.

---

## 4. Checklist de Validação (Testes Práticos)

1. **Teste de Pele e Parede Neutra (Câmera Frontal):**
   * Alternar entre `FOTO` e `VÍDEO` no mesmo ambiente.
   * **Critério de aprovação:** Nenhuma mudança perceptível de *tint* (magenta/verde) nos tons de pele ou nas paredes claras ao fundo; textura fina com o mesmo nível de nitidez.
2. **Teste de Altas Luzes e Sombras (Câmera Traseira, `+2.0 EV`):**
   * Apontar para objetos escuros em primeiro plano (ex.: caneca preta) com fundo claro (janela/céu).
   * **Critério de aprovação:** As áreas brancas não devem estourar mais no modo Foto do que no modo Vídeo, e os pretos não devem ficar acinzentados/lavados.
3. **Teste WYSIWYG (Preview vs. Galeria):**
   * Capturar foto em alto contraste com HDR ativo.
   * **Critério de aprovação:** A exposição e a retenção de altas luzes vistas no visor antes do clique devem corresponder ao arquivo final salvo na galeria, assim como já ocorre no modo Vídeo.