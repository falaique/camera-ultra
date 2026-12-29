# Estudo de Viabilidade: Óptica Virtual e Simulação de Lentes Maiores no Galaxy S25 Ultra (23mm → 46mm)

Este documento avalia a viabilidade técnica, física e computacional de introduzir características óticas de lentes maiores (como menor distorção geométrica, maior desfoque de fundo e *character* ótico) em lentes menores ao aplicar zoom digital — com foco na transição de **23mm (1x) para 46mm (2x)** no **Samsung Galaxy S25 Ultra** utilizando o pipeline de câmera próprio (`Camera2 API` + `Vulkan Compute Shaders` + `NPU` do Snapdragon 8 Elite).

---

## 1. Resumo Executivo

**Veredito: Parcialmente nativo e totalmente sintetizável em software — com alta viabilidade no Galaxy S25 Ultra.**

Ao contrário do que ocorre em câmeras de ação (como as lentes digitais *Linear* e *Narrow* da GoPro, que apenas corrigem distorção barril via remapeamento 2D), emular uma lente de **46mm** a partir de uma **23mm** no S25 Ultra envolve duas frentes distintas:
1. **Geometria e Perspectiva:** Já são resolvidas fisicamente pelo próprio recorte (*in-sensor crop* de 2x no sensor ISOCELL HP2 de 200 MP) combinado com correção trivial de distorção residual via shader.
2. **Profundidade de Campo (Bokeh), PSF e Oclusão:** Exigem síntese computacional baseada em **espaço linear (16-bit/FP16)**, mapas de profundidade densos multi-frame/disparidade e *rendering* físico de luzes especulares antes do *tone mapping*.

---

## 2. O que é Física vs. O que é Computacional (23mm → 46mm)

### 2.1. Compressão de Perspectiva (100% Real no Crop 2x)
* **Mito comum:** Acredita-se que a "compressão de fundo" e o achatamento facial de lentes 46mm/50mm/85mm sejam causados pelos elementos de vidro da lente.
* **Realidade ótica:** A perspectiva depende **exclusivamente da distância física entre a câmera e o sujeito**.
* **No S25 Ultra:** Se o fotógrafo permanecer no mesmo ponto em que usaria uma lente 46mm nativa e aplicar o recorte 2x na 23mm, a relação geométrica entre nariz, orelhas e plano de fundo será **idêntica** à de uma lente 46mm ótica.

### 2.2. Distorção Geométrica (Trivial — Estilo GoPro)
* As lentes digitais da GoPro aplicam uma malha de *de-warping* 2D usando a matriz de calibração intrínseca da lente (coeficientes radiais e tangenciais de Brown-Conrady) para retificar linhas curvas.
* No S25 Ultra, o crop central de 2x na lente 23mm já descarta os cantos extremos onde a distorção barril e a aberração cromática lateral são mais severas (usando o *sweet spot* do vidro).
* **Solução:** Um *fragment/compute shader* em Vulkan aplicando o inverso da distorção residual em tempo real tem custo desprezível (< 0,5 ms/frame em 4K).

### 2.3. Aberrações, Vinheta e *Character* da Lente (Simulação por PSF)
* Características como vinheta suave, queda de microcontraste nas bordas, aberração esférica e bokeh giratório (*swirl*) podem ser simuladas com alta fidelidade utilizando kernels de **PSF (*Point Spread Function*)**, que modelam exatamente como um ponto de luz se espalha em cada região do quadro de uma lente maior.

---

## 3. O Grande Desafio: Profundidade de Campo (DOF) e Bokeh Realista

Mesmo com o recorte 2x para 46mm, a física da lente principal do S25 Ultra permanece inalterada: abertura física **f/1.7** e distância focal real de **~6,3mm**. Isso mantém uma profundidade de campo muito profunda (quase tudo em foco), muito distante de uma 46mm/50mm f/1.8 em sensores APS-C ou Full Frame.

Para criar um desfoque convincente (longe do aspecto artificial de "recorte de papelão" do Modo Retrato tradicional), o pipeline precisa de **4 pilares**:

### Pilar 1: Mapa de Profundidade Métrico e Denso
Em vez de depender apenas de segmentação semântica de quadro único, o pipeline pode combinar:
* **Disparidade Estéreo Multi-Lente:** Captura sincronizada da lente principal (23mm) com uma lente auxiliar (ultrawide ou telefoto) para triangulação métrica de distância.
* **Dual Pixel / Super QPD:** Aproveitamento dos dados de diferença de fase do sensor ISOCELL HP2 para bordas próximas.
* **Estimativa Monocular Neural (Fallback/Refino):** Modelo leve quantizado em INT8 (ex.: *Depth Anything v2 Small* ou similar) rodando na NPU do Snapdragon 8 Elite para refinar bordas finas (fios de cabelo, óculos, folhagens).

### Pilar 2: Desfoque em Espaço Linear (Pré-Tone Mapping)
* **Regra de ouro:** O desfoque **nunca** deve ser aplicado sobre o YUV/JPEG final (já com curva gamma/sRGB e *tone mapping* comprimido).
* Quando aplicado em **RGB Linear (FP16)** antes do *tone mapping* / `ProfileGainTableMap`, os *specular highlights* (lâmpadas, reflexos solares, postes) mantêm sua energia radiométrica real (valores > 1.0), transformando-se em discos de bokeh luminosos e cremosos em vez de manchas cinzentas apagadas.

### Pilar 3: Renderização Baseada em Física (Discos de Bokeh)
* Substituir *Gaussian Blur* simples por kernels de convolução variáveis com a profundidade (*Circle of Confusion* - CoC calculado a partir da distância focal simulada de 46mm e abertura virtual ex.: f/1.4 ou f/1.8).
* Suporte a formatos de lâminas de diafragma (hexagonal, octogonal ou circular) e leve aberração esférica nas bordas do disco.

### Pilar 4: Inpainting de Oclusão (A Borda Perfeita)
* Uma lente maior possui pupila de entrada fisicamente mais larga, permitindo "enxergar" ligeiramente atrás das bordas do sujeito em primeiro plano (criando transição suave sem halos).
* No crop 2x da lente 23mm, a pupila é pequena. Modelos leves de *inpainting* de oclusão (ou *Light Field Synthesis* na NPU) estimam e preenchem os pixels ocultos logo atrás do contorno do sujeito antes da aplicação do bokeh, eliminando halos duros.

---

## 4. Integração com o Pipeline ProRAW / Linear DNG do S25 Ultra

Aproveitando os estudos anteriores do projeto (**ProRAW**, **Expert RAW** e **Modo Noite**), a óptica virtual se encaixa diretamente no estágio de pós-fusão em espaço linear:

1. **Entrada (ISOCELL HP2 — 200 MP):**
   * O modo 2x (46mm) utiliza o *in-sensor crop* de **50 MP** (ou saída *remosaic* limpa de **12,5 MP**), garantindo nitidez ótica nativa sem artefatos de *upscaling*.
2. **Alinhamento & Fusão Multi-Frame (Vulkan):**
   * Alinhamento subpixel e fusão HDR no domínio Bayer/Linear FP16 (evitando o *sharpening* e *denoise* destrutivos do Expert RAW).
3. **Estágio de Óptica Virtual (Antes do Empacotamento DNG):**
   * Correção de distorção geométrica residual (*de-warping*).
   * Aplicação do desfoque variável baseado no mapa de profundidade (com opção de **salvar apenas os metadados de profundidade no `SubIFD`**, mantendo o RGB linear puro para edição não destrutiva).
4. **Saída (DNG 1.7 + JPEG XL Lossless):**
   * `ProfileGainTableMap` (Tag `0xCD2D`) preservando o *tone mapping* reversível.
   * Mapa de profundidade/segmentação embutido como *Semantic Matte* / `SubIFD` para ajuste posterior da abertura virtual (f/1.4 a f/16) na pós-produção.

---

## 5. Viabilidade por Modo de Captura

| Recurso | Foto (ZSL / RAW+ / ProRAW) | Vídeo (4K 30/60fps) | Custo de Hardware no S25 Ultra |
| :--- | :--- | :--- | :--- |
| **Correção de Distorção (De-warping)** | **Totalmente viável** | **Totalmente viável** | Baixo (Shader GPU) |
| **Vinheta e *Character* (PSF leve)** | **Totalmente viável** | **Totalmente viável** | Baixo (Shader GPU) |
| **Perspectiva de 46mm (Crop 2x)** | **Nativo / Idêntico** | **Nativo / Idêntico** | Zero (Física do recorte) |
| **Bokeh Físico em Espaço Linear (FP16)** | **Totalmente viável** | **Viável (com otimização)** | Médio/Alto (Vulkan + NPU) |
| **Estabilidade Temporal do Desfoque** | N/A | **Desafio principal** | Alto (requer *Optical Flow* por hardware) |
| **Inpainting de Oclusão Neural** | **Viável (1–2s em background)** | **Inviável em tempo real hoje** | Muito Alto (NPU intensiva) |

### Nota sobre Vídeo (4K 60fps)
O maior gargalo em vídeo não é a potência bruta para borrar o fundo, mas a **consistência temporal** (evitar que as bordas do desfoque fiquem "piscando" ou respirando entre quadros). Para rodar travado a 60fps no S25 Ultra, a solução viável é combinar **Optical Flow** (fluxo óptico em GPU/Vulkan) para estabilizar o mapa de profundidade quadro a quadro.

---

## 6. Matriz de Conclusão e Roadmap de Implementação

* **Fase 1 (Custo Baixo / Alto Impacto):** Implementar perfil de *de-warping* 2D calibrado para o crop 2x (46mm) + simulação sutil de vinheta e queda de microcontraste via Vulkan Shader.
* **Fase 2 (Médio):** Integrar captura de mapa de profundidade (monocular INT8 na NPU ou estéreo entre lentes) + shader de bokeh físico operando em **FP16 Linear** antes do *tone mapping*.
* **Fase 3 (Avançado):** Embutir o mapa de profundidade como `SubIFD` dentro do **Linear DNG 1.7 (JPEG XL Lossless)**, permitindo alterar o ponto de foco e a abertura virtual de 46mm de forma 100% reversível.