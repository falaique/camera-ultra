# Dossiê Técnico: Efeitos Removidos do Vídeo Retrato (`Glitch` e `Color Point`) na Samsung

> Investigação sobre o sumiço do efeito **Glitch** (desfoque/aberração cromática azul e vermelho) e do **Color Point** (fundo preto e branco com sujeito colorido) no Modo Vídeo Retrato da Samsung — incluindo **por que saíram**, **o que ainda existe no código-fonte/HAL** e **como trazer de volta ou recriar**.

---

## 1. Quando e Por Que a Samsung Removeu o `Glitch` e o `Color Point`

### A linha do tempo
* **Note 10 / S10 até a linha S24 (One UI 6.x):** o Modo Vídeo Retrato (*Live Focus Video* / *Portrait Video*) tinha os 4 efeitos clássicos: **Blur**, **Big Circle**, **Color Point** (sujeito colorido + fundo P&B) e **Glitch** (aberração cromática azul/vermelho + distorção horizontal no fundo).
* **One UI 7 (estreia no S25 e update para S24/S23) e One UI 8 / 8.5:** a Samsung enxugou drasticamente o menu de efeitos do **Vídeo Retrato**, deixando basicamente apenas o **Blur** padrão (e em builds do One UI 8.5 há relatos na comunidade Samsung e no Reddit de a gaveta de efeitos de vídeo aparecer quase vazia, enquanto no **Modo Retrato de Foto** o *Color Point*, *Studio* e *Mono* continuam lá).

### Por que a Samsung tirou?
A Samsung **nunca publicou um changelog oficial** justificando a remoção específica do *Glitch* e do *Color Point* (no Samsung Members, moderadores frequentemente dão respostas genéricas ou até contraditórias). Cruzando discussões do Samsung Members Coreia, Reddit, GadgetHacks e Android Authority, os motivos técnicos e de produto são 4:

1. **Reestruturação e simplificação de UI no One UI 7+:** na reforma da câmera do One UI 7, a Samsung declarou oficialmente que removeu recursos de baixo uso (nicho) para "despoluir" a interface. *Glitch* e *Color Point* tinham uso muito menor que o *Blur* padrão.
2. **Custo de manter shaders extras no novo pipeline 4K@30fps:** ao migrar o Vídeo Retrato para 4K com o novo motor *AI Stereo Depth Map* / *ProVisual* / *UniHAL+*, manter efeitos procedurais em tempo real (aberração cromática + jitter temporal + dessaturação seletiva com feathering sem flicker) sem superaquecer e sem queda de FPS exige validação por chipset e por lente. A Samsung cortou os efeitos secundários para focar estabilidade no desfoque óptico.
3. **Mudança de filosofia para pós-produção:** a estratégia recente da Samsung na câmera é gravar vídeo limpo (ou Log/LUT) e empurrar estilizações para pós-edição (Samsung Studio / Galeria / Galaxy AI).
4. **Regressões silenciosas no One UI 8/8.5:** em algumas atualizações recentes, filtros de vídeo desapareceram inclusive de modos onde existiam sem aviso nenhum, sendo tratados pela comunidade como regressão ou corte silencioso.

---

## 2. Pelo Código-Fonte, Eles Ainda Estão Lá?

A resposta técnica depende de **qual das 3 camadas do Android/One UI** você olha — e **no HAL eles costumam sobreviver muito mais tempo do que na interface do app**:

### Camada 1 — `camera-feature.xml` (`/system/cameradata/camera-feature.xml`)
* Esse XML é o "painel de disjuntores" do app da Samsung (`SHOOTING_MODE_LIVE_FOCUS_VIDEO`, `SUPPORT_LIVE_FOCUS_VIDEO_*`, `SUPPORT_SINGLE_BOKEH_EFFECT`, `SUPPORT_DUAL_BOKEH_EFFECT`).
* A Samsung historicamente escondia/liberava efeitos por modelo usando flags nesse arquivo. Porém, **no One UI 7/8**, se a Samsung removeu os botões de *Glitch* / *Color Point* do próprio `SamsungCamera.apk`, religar uma flag no XML sozinho pode não fazer o botão reaparecer.

### Camada 2 — O APK `com.sec.android.app.camera`
* Até o One UI 6.x, as constantes (`live_focus_video`, `big_circle`, `color_point`, `glitch`) ficavam declaradas nos enums de efeito, `strings.xml` e controladores ligados ao `BokehVideoMaker`.
* No One UI 7/8, parte dos nomes e referências legadas (`color_point`, etc.) ainda aparece no APK (porque o *Portrait Photo* compartilha recursos e enums), mas os gatilhos de interface ligados ao *Portrait Video* foram removidos ou travados.

### Camada 3 — O HAL e as Bibliotecas Nativas (`/vendor/lib64/`) ★ Onde Eles Costumam Continuar Vivos
* Os efeitos de Vídeo Retrato **não são desenhados pelo código Java do app** — eles são executados dentro das bibliotecas nativas de bokeh do HAL (`/vendor/lib64/libvideobokeh.so`, `libsec_bokeh.so`, `liblivefocus.so`, `libarcsoft_video_bokeh.so` ou nós CHI/UniHAL).
* O app só envia ao HAL o modo **`shootingmode=28`** (`BOKEH_VIDEO`) + a vendor tag **`samsung.android.control.bokehSpecialEffect`** (com um inteiro selecionando o efeito — normalmente `0 = Off`, `1 = Blur`, e `2/3/4+ = Big Circle / Color Point / Glitch`), enquanto o HAL anuncia quais inteiros aceita no array **`samsung.android.control.bokehSpecialEffectInfo`**.
* Especialmente em aparelhos lançados **antes** do One UI 7 (como S22, S23, S24) que receberam update de sistema, a partição `/vendor` frequentemente **mantém o código nativo/shaders de `Glitch` e `Color Point` intactos**, mesmo depois que o app de câmera novo escondeu os botões.

### Como checar em 1 minuto no aparelho (comandos para rodar via ADB)
```bash
# 1. Ver flags de Vídeo Retrato no camera-feature.xml
adb shell grep -iE "live_focus|portrait_video|bokeh|glitch|color_point|big_circle" /system/cameradata/camera-feature.xml

# 2. Ver quais inteiros de efeito o HAL ainda declara em bokehSpecialEffectInfo (com a câmera aberta em Vídeo Retrato)
adb shell dumpsys media.camera | findstr /I "bokehSpecialEffect bokeh videoBokeh videoSegmentation"

# 3. Extrair o APK da câmera para procurar por "GLITCH" / "COLOR_POINT" / "BIG_CIRCLE" no JADX
adb shell pm path com.sec.android.app.camera
```
*(Com root, também dá para rodar `strings /vendor/lib64/*bokeh*.so | grep -iE "glitch|color.?point|big.?circle"` e confirmar na hora se o shader ainda está compilado no binário do HAL.)*

---

## 3. Tem Como Trazer de Volta? (Os 4 Caminhos Possíveis)

### Caminho 1 — Truque sem root no app nativo (só para `Color Point`, limitado)
* Como o **Color Point** ainda existe no **Modo Retrato de Foto**, alguns usuários selecionam o efeito lá e **seguram o botão de disparo** (QuickTake) para gravar um vídeo curto.
* **Limitações:** resolução/qualidade bem inferiores ao Vídeo Retrato nativo, e **não traz o `Glitch`**, porque o `Glitch` sempre foi exclusivo do modo de vídeo.

### Caminho 2 — Acionar direto pelo HAL via Camera2 no seu próprio app (Sem Root, se o shader ainda estiver no `/vendor`)
* Usando exatamente a mesma técnica das pesquisas anteriores (**pacote `com.samsung.*`** + `HiddenApiBypass` + `CustomInterfaceHelper.setSamsungParameter` com `shootingmode=28`), é possível:
  1. Ler `CameraCharacteristics` para `samsung.android.control.bokehSpecialEffectInfo` (para descobrir todos os códigos inteiros aceitos pelo HAL).
  2. Enviar cada código inteiro (`0, 1, 2, 3, 4...`) na chave `samsung.android.control.bokehSpecialEffect` (junto com `samsung.android.control.bokehBlurStrength`).
* **Se o shader ainda estiver compilado no `/vendor` do aparelho**, o próprio HAL volta a renderizar o **Glitch** e o **Color Point** nativamente em tempo real, ignorando o fato de o app da Samsung ter escondido os botões.

### Caminho 3 — Com Root (`camera-feature.xml` / Magisk / Patch de APK)
* Se a inspeção no APK mostrar que os botões só estão escondidos por flag XML, um módulo Magisk fazendo overlay em `/system/cameradata/camera-feature.xml` (como o padrão do *Camera-Enchantment-Samsung*) devolve na hora.
* Se o One UI 7/8 realmente apagou o código de UI do APK, editar o XML não resolve — e fazer downgrade do `SamsungCamera.apk` para o do One UI 6 geralmente quebra por assinatura e mudanças nas bibliotecas do framework.

### Caminho 4 — O Mais Garantido (Recriar `Glitch` e `Color Point` idênticos via Shader GPU no app)
Mesmo que a Samsung tenha apagado o shader do `/vendor` no modelo (ex.: S25 Ultra nativo em One UI 7/8), **a matemática desses dois efeitos é super leve e direta de recriar em um Fragment Shader OpenGL ES / Vulkan** rodando antes do `MediaCodec`:

1. **Máscara de sujeito (`alpha` de `0.0` a `1.0`):** obtida em tempo real via segmentação na NPU/GPU (MediaPipe Selfie Segmentation / ML Kit / modelo leve em LiteRT/ONNX) — ou combinada com a própria saída do HAL.
2. **Efeito `Color Point` (preto e branco no fundo):**
   ```glsl
   vec3 color = texture(uCameraTex, vUv).rgb;
   float luma = dot(color, vec3(0.299, 0.587, 0.114));
   vec3 finalRgb = mix(vec3(luma), color, subjectAlpha);
   ```
3. **Efeito `Glitch` (o desfoque azul e vermelho da Samsung):**
   * Aplicado **somente onde `subjectAlpha < 1.0`** (fundo):
   * **Deslocamento horizontal pseudo-aleatório de faixas (*slice jitter*)** baseado no tempo `uTime` e na coordenada `vUv.y`;
   * **Separação RGB (aberração cromática azul/vermelho):** lê o canal **Vermelho (`R`)** deslocado para um lado (`vUv + vec2(offset, 0.0)`), o **Verde (`G`)** no centro (ou levemente borrado) e o **Azul (`B`)** deslocado para o lado oposto (`vUv - vec2(offset, 0.0)`), somado a um leve blur horizontal e *scanlines* sutis;
   * Por fim, compõe o sujeito nítido por cima usando `mix(glitchedBg, sharpSubject, subjectAlpha)`.
* **Vantagem gigante:** funciona em qualquer Samsung (e qualquer Android), não quebra em updates do One UI, permite controlar a intensidade da separação azul/vermelho ao vivo e roda tranquilamente a **4K 30/60fps** na GPU.
