# Documentação Técnica Completa: Lentes, Sensores e Modo Noturno "Super-Binning ~3 MP" — Samsung Galaxy S25 Ultra

Este documento consolida todas as especificações ópticas, fotométricas e de cadeia de fornecimento das cinco câmeras do **Samsung Galaxy S25 Ultra**, seguidas pela análise técnica de *binning* (4-em-1 para 3 MP e 64-em-1 para 3.1 MP), arquitetura de um modo noturno especial e guia de implementação para desenvolvedores Android/NDK.

---

# Parte I — Documentação das Lentes e Sensores (Uma Página por Câmera)

## Página 1 — Câmera Principal (1x Wide): Samsung ISOCELL HP2

### Visão geral e identificação
* **Sensor:** Samsung ISOCELL HP2 (código S5KHP2)
* **Fabricante do sensor:** Samsung System LSI
* **Status geracional:** Hardware mantido do Galaxy S24 Ultra (utilizado desde o S23 Ultra), beneficiando do processamento de imagem do Snapdragon 8 Elite for Galaxy.
* **Função no sistema:** Câmera principal de referência em nitidez, gama dinâmica e captação de luz noturna (1x e recortes digitais em pouca luz).

### Dimensões físicas do sensor e arquitetura de píxeis
* **Formato óptico:** 1/1.3" (1/1.31" em algumas listagens)
* **Resolução nativa e matriz ativa:** 200 MP (16320 × 12240 px)
* **Dimensões lineares ativas:** 9.79 × 7.34 mm (diagonal de 12.24 mm)
* **Área física ativa:** 71.91 mm² (referência 100.0%)
* **Tamanho do píxel (nativo e binning Tetra²pixel):** 0.6 µm nativo (200 MP) · 1.2 µm em 4-em-1 (50 MP) · 2.4 µm em 16-em-1 (12.5 MP)
* **Tecnologias internas do sensor:**
  * **Dual Vertical Transfer Gate (D-VTG):** Duas portas de transferência verticais por píxel, elevando a capacidade máxima de carga (*full well capacity*) em 33% para evitar estouros de altas-luzes e melhorar cores em cenas brilhantes.
  * **Super QPD:** Todos os píxeis possuem capacidade de foco por detecção de fase (cada microlente cobre 4 píxeis adjacentes), detectando padrões horizontais e verticais mesmo em 1 lux.
  * **Dual Slope Gain (DSG):** Aplica dois ganhos de conversão simultâneos, viabilizando HDR em até 50 MP diretamente no sensor.
  * **Smart-ISO Pro (iDCG):** Combina leituras de ISO alto/médio e baixo numa única exposição, viabilizando HDR instantâneo em 12.5 MP e vídeo 4K a 60 fps.
  * **Conversão e saída:** ADC de 10-bit, saída RAW10 / RAW12 e obturador eletrônico *rolling shutter*.

### Parâmetros ópticos, foco e vídeo
* **Distância focal física real (EXIF / Camera2 API):** 6.30 mm
* **Fator de corte (*crop factor* vs. 35 mm Full Frame):** 3.53×
* **Distância focal equivalente em 35 mm:** 22.3 mm calculada · 22 mm na Camera2 API · 23 mm em EXIF Samsung/Smartprix · 24 mm na DXOMARK/PhoneArena (variação decorrente de correção retilínea e recorte nas bordas).
* **Abertura relativa e equivalente FF:** f/1.7 (equivalente Full Frame: f/6.0)
* **Diâmetro da pupila de entrada (`f / N`):** 3.71 mm
* **Campo de visão (FOV):** 85° oficial · 88.3° calculado e reportado pela Camera2 API
* **Distância mínima de foco:** ~8 cm (GSMArena / Samsung Photography Academy / Smartprix) a ~10 cm (SammyGuru)
* **Sistema de foco e estabilização:** PDAF multidirecional (Super QPD) + Laser AF + OIS (estabilização óptica)
* **Capacidades de vídeo:** 8K@24/30fps (modo 50 MP / ~33 MP), 4K@30/60/120fps, 1080p@240fps, 10-bit HDR (HLG) e perfil Log.

### Captação de luz (referência do sistema)
* **Área física vs. HP2:** 100.0%
* **Irradiância por unidade de área (`1 / N²`):** 100.0% (0.00 EV)
* **Luz total captada (`Área / N²`):** 100.0% (0.00 EV / 1.00×)
* **Captação por píxel (nativo 0.6 µm / binned 2.4 µm):** 100.0% / 100.0%

### Fabricantes de lentes e contexto evolutivo
* **Fabricantes ópticos associados:** A Samsung não divulga oficialmente o fornecedor por lote ou a contagem exata de elementos da objetiva. Relatórios de mercado apontam **Samsung Electro-Mechanics (SEMCO)**, **Largan Precision** e **Sunny Optical** como principais fornecedores de lentes e módulos.
* **Comparação com o sucessor (S26 Ultra):** O S26 Ultra abriu a abertura principal de f/1.7 para f/1.4, mas a distância mínima de foco aumentou de ~8 cm para ~18 cm.

---

## Página 2 — Câmera Ultrawide (0.6x): Samsung ISOCELL JN3

### Visão geral e identificação
* **Sensor:** Samsung ISOCELL JN3 (código S5KJN3)
* **Fabricante do sensor:** Samsung System LSI
* **Status geracional:** **Única atualização de hardware fotográfico** do Galaxy S25 Ultra face ao S24 Ultra, substituindo o Sony IMX564 de 12 MP (f/2.2) por 50 MP (f/1.9).
* **Função no sistema:** Paisagens ultra-angulares (0.6x), vídeo Super Steady e fotografia **macro automática** (*Focus Enhancer*).

### Dimensões físicas do sensor e arquitetura de píxeis
* **Formato óptico:** 1/2.5" nominal (algumas fontes citam 1/2.4")
* **Resolução nativa e matriz ativa:** 50 MP (8160 × 6144 px)
* **Dimensões lineares ativas:** 5.71 × 4.30 mm (diagonal de 7.15 mm)
* **Área física ativa:** 24.57 mm² (34.2% da área do HP2)
* **Tamanho do píxel (nativo e binning 4-em-1):** 0.7 µm nativo (50 MP) · 1.4 µm em *pixel binning* 4-em-1 (12.5 MP / 12 MP de saída padrão)

### Parâmetros ópticos, foco e vídeo
* **Distância focal física real (EXIF):** 2.20 mm
* **Fator de corte (*crop factor* vs. 35 mm FF):** 6.05×
* **Distância focal equivalente em 35 mm:** 13.3 mm calculada · 13 mm reportada
* **Abertura relativa e equivalente FF:** f/1.9 (equivalente Full Frame: f/11.5)
* **Diâmetro da pupila de entrada (`f / N`):** 1.16 mm
* **Campo de visão (FOV):** 120° oficial · 116.8° retilíneo calculado
* **Distância mínima de foco:** ~3 cm (SammyGuru); viabiliza o modo macro *Focus Enhancer*.
* **Sistema de foco e estabilização:** Dual Pixel PDAF, sem OIS (usa estabilização digital / *Super Steady video*).
* **Capacidades de vídeo:** Até 8K@30fps, 4K@30/60/120fps e modo *Super Steady*.

### Captação de luz em relação ao sensor principal (HP2, f/1.7)
* **Área física vs. HP2:** 34.2%
* **Irradiância por unidade de área vs. HP2:** 80.1% (−0.32 EV)
* **Luz total captada vs. HP2:** 27.3% (3.66× menos luz / −1.87 EV) — câmera secundária que mais capta luz.
* **Captação por píxel nativo (0.7 µm vs. 0.6 µm):** 109.0%
* **Captação por píxel padrão (1.4 µm binned vs. 2.4 µm binned):** 27.2%

### Fabricantes de lentes
* **Fabricantes ópticos associados:** Não especificados oficialmente por unidade; a cadeia envolve **SEMCO**, **Largan Precision** e **Sunny Optical** para lentes, e montadoras como **MCNEX** e **Namuga** para módulos auxiliares.

---

## Página 3 — Câmera Telefoto 3x: Sony IMX754

### Visão geral e identificação
* **Sensor:** Sony IMX754
* **Fabricante do sensor:** Sony Semiconductor Solutions
* **Correção comum em bases de dados:** Alguns agregadores atribuem incorretamente o sensor Samsung S5K3K1 (1/3.94") ao S25 Ultra, mas esse sensor pertence aos Galaxy S25 e S25+ base.
* **Função no sistema:** Retratos e enquadramentos de médio alcance (3x óptico).

### Dimensões físicas do sensor e arquitetura de píxeis
* **Formato óptico:** 1/3.52" nativo (12 MP completos)
* **Particularidade de recorte (*crop*):** Embora possua 12 MP nativos (4000 × 3000 px), a Samsung utiliza apenas um recorte central ativo de ~10 MP (3648 × 2736 px), reescalado para 12 MP na saída final.
* **Dimensões lineares ativas:** 4.09 × 3.06 mm (diag. 5.11 mm) no recorte de 10 MP · 4.48 × 3.36 mm (diag. 5.60 mm) nos 12 MP nativos.
* **Área física ativa:** 12.52 mm² no recorte 10 MP (17.4% do HP2) · 15.05 mm² nos 12 MP totais (20.9% do HP2).
* **Tamanho do píxel:** 1.12 µm nativo (sem *pixel binning*).

### Parâmetros ópticos, foco e vídeo
* **Distância focal física real (EXIF):** 7.90 mm
* **Fator de corte (*crop factor* vs. 35 mm FF):** 8.47× no recorte ativo de 10 MP · 7.73× no sensor nativo de 12 MP.
* **Distância focal equivalente em 35 mm:** 61.0 mm nos 12 MP nativos (Camera2 API) · 66.9 mm no recorte de 10 MP (DXOMARK/PhoneArena: 67 mm; Smartprix: 69 mm).
* **Abertura relativa e equivalente FF:** f/2.4 (equiv. FF: f/20.3 no recorte de 10 MP / f/18.5 no sensor completo)
* **Diâmetro da pupila de entrada (`f / N`):** 3.29 mm
* **Campo de visão (FOV):** 36° oficial · 35.8° calculado no recorte 10 MP (39.0° nos 12 MP totais)
* **Distância mínima de foco:** ~18 cm (SammyGuru; sem medição laboratorial independente)
* **Sistema de foco e estabilização:** PDAF + OIS
* **Capacidades de vídeo:** Até 4K@30/60fps

### Captação de luz em relação ao sensor principal (HP2, f/1.7)
* **Área física vs. HP2:** 17.4% (recorte 10 MP) · 20.9% (12 MP completo)
* **Irradiância por unidade de área vs. HP2:** 50.2% (−0.99 EV)
* **Luz total captada vs. HP2:** 8.7% (11.45× menos luz / −3.52 EV) no recorte de 10 MP · 10.5% (9.52× menos / −3.25 EV) nos 12 MP totais.
* **Captação por píxel nativo (1.12 µm vs. 0.6 µm):** 174.8%
* **Captação por píxel padrão (1.12 µm vs. 2.4 µm binned):** 10.9%
* **Impacto prático:** Em pouca luz, o app nativo frequentemente ativa o *Auto Lens Switching* e recorta o sensor principal (HP2) devido ao défice de −3.52 EV.

---

## Página 4 — Câmera Super-Telefoto 5x (Periscópio): Sony IMX854

### Visão geral e identificação
* **Sensor:** Sony IMX854
* **Fabricante do sensor:** Sony Semiconductor Solutions
* **Status geracional:** Hardware mantido do Galaxy S24 Ultra.
* **Função no sistema:** Fotografia à distância (5x óptico), zoom de recorte 10x em boa luz, até 100x *Space Zoom* digital e *telemacro*.

### Dimensões físicas do sensor e arquitetura de píxeis
* **Formato óptico:** 1/2.52"
* **Resolução nativa e matriz ativa:** 50 MP (8160 × 6120 px)
* **Dimensões lineares ativas:** 5.71 × 4.28 mm (diagonal de 7.14 mm)
* **Área física ativa:** 24.47 mm² (34.0% da área do HP2 — praticamente igual à ultrawide)
* **Tamanho do píxel (nativo e binning 4-em-1):** 0.7 µm nativo (50 MP) · 1.4 µm em *pixel binning* 4-em-1 (12.5 MP / 12 MP padrão)

### Parâmetros ópticos, foco e vídeo
* **Distância focal física real (EXIF):** 18.60 mm (projeto óptico dobrado / periscópio)
* **Fator de corte (*crop factor* vs. 35 mm FF):** 6.06×
* **Distância focal equivalente em 35 mm:** 112.7 mm calculada · 111 mm (DXOMARK/PhoneArena) · 113 mm (Camera2 API) · 115 mm (EXIF/Smartprix)
* **Abertura relativa e equivalente FF:** f/3.4 (equiv. FF: f/20.6)
* **Diâmetro da pupila de entrada (`f / N`):** 5.47 mm — a **maior pupila física** do Galaxy S25 Ultra.
* **Campo de visão (FOV):** 22° oficial · 21.7° calculado
* **Distância mínima de foco:** ~25 cm (SammyGuru) a ~30 cm (Samsung/GSMArena), excelente para *telemacro*.
* **Sistema de foco e estabilização:** PDAF + OIS (periscópio)
* **Capacidades de vídeo:** Até 8K@30fps e 4K@30/60fps

### Captação de luz em relação ao sensor principal (HP2, f/1.7)
* **Área física vs. HP2:** 34.0%
* **Irradiância por unidade de área vs. HP2:** 25.0% (−2.00 EV)
* **Luz total captada vs. HP2:** 8.5% (11.76× menos luz / −3.56 EV)
* **Captação por píxel nativo (0.7 µm vs. 0.6 µm):** 34.0%
* **Captação por píxel padrão (1.4 µm binned vs. 2.4 µm binned):** 8.5%

### Fabricantes de lentes e contexto evolutivo
* **Fornecedores relatados:** **SEMCO** e **Sunny Optical** para lentes e estrutura do módulo periscópico 50 MP 5x; relatos indicaram possível transferência parcial futura de volume da Sunny Optical para a **MCNEX**.
* **Construção típica do segmento:** 7 a 8 elementos híbridos vidro-plástico com alinhamento do prisma ≤ 5 µm.
* **Comparação com o sucessor (S26 Ultra):** O S26 Ultra ampliou a abertura 5x de f/3.4 para f/2.9, mas a distância mínima de foco subiu de ~30 cm para ~52 cm.

---

## Página 5 — Câmera Frontal (Selfie): Samsung ISOCELL 3LU

### Visão geral e identificação
* **Sensor:** Samsung ISOCELL 3LU (código S5K3LU)
* **Fabricante do sensor:** Samsung System LSI
* **Status geracional:** Compartilhado com os demais modelos da linha Galaxy S25 e gerações recentes da linha S Ultra.
* **Função no sistema:** Autorretratos, videochamadas e vlogs em 4K com foco automático.

### Dimensões físicas do sensor e arquitetura de píxeis
* **Formato óptico:** 1/3.2"
* **Resolução nativa e matriz ativa:** 12 MP (4000 × 3000 px na maioria das fichas; algumas fontes listam 4032 × 3024 px)
* **Dimensões lineares ativas:** 4.48 × 3.36 mm (diagonal de 5.60 mm)
* **Área física ativa:** 15.05 mm² (20.9% da área do HP2)
* **Tamanho do píxel:** 1.12 µm nativo (sem *pixel binning*)

### Parâmetros ópticos, foco e vídeo
* **Distância focal física real (EXIF):** 3.30 mm
* **Fator de corte (*crop factor* vs. 35 mm FF):** 7.73×
* **Distância focal equivalente em 35 mm:** 25.5 mm calculada · 25–26 mm reportada no modo 12 MP · 29 mm no modo padrão recortado de 8.6 MP
* **Abertura relativa e equivalente FF:** f/2.2 (equiv. FF: f/17.0)
* **Diâmetro da pupila de entrada (`f / N`):** 1.50 mm
* **Campo de visão (FOV):** 80° oficial · 80.6° calculado
* **Distância mínima de foco:** **Não documentada** oficialmente nem por medições laboratoriais independentes.
* **Sistema de foco e estabilização:** **Dual Pixel PDAF**, sem OIS (estabilização digital) e sem sensor ToF 3D.
* **Recursos e vídeo:** HDR, HDR10+, modo retrato, gravação em até **4K@30/60fps** e **1080p@30/60fps**.

### Captação de luz em relação ao sensor principal (HP2, f/1.7)
* **Área física vs. HP2:** 20.9%
* **Irradiância por unidade de área vs. HP2:** 59.7% (−0.74 EV)
* **Luz total captada vs. HP2:** 12.5% (8.00× menos luz / −3.00 EV)
* **Captação por píxel nativo (1.12 µm vs. 0.6 µm):** 208.1%
* **Captação por píxel padrão (1.12 µm vs. 2.4 µm binned):** 13.0%

---

## Página 6 — Visão Consolidada, Fotometria e Cadeia de Fornecimento

| Câmara | Sensor (Fabricante) | Formato e área (mm²) | Píxel (nativo / binning) | Focal real / equiv. 35 mm | Abertura (equiv. FF) | Pupila (mm) | FOV oficial (calc.) | Dist. mín. foco | Luz total vs. HP2 (EV) |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| **Principal (1x)** | ISOCELL HP2 (Samsung) | 1/1.3" · 71.91 | 0.6 µm / 2.4 µm | 6.30 mm / 22–24 mm | f/1.7 (f/6.0) | 3.71 | 85° (88.3°) | ~8–10 cm | 100.0% (0.00 EV) |
| **Ultrawide (0.6x)** | ISOCELL JN3 (Samsung) | 1/2.5" · 24.57 | 0.7 µm / 1.4 µm | 2.20 mm / 13 mm | f/1.9 (f/11.5) | 1.16 | 120° (116.8°) | ~3 cm | 27.3% (−1.87 EV) |
| **Telefoto 3x (crop 10 MP)** | Sony IMX754 (Sony) | 1/3.52" · 12.52* | 1.12 µm (sem bin.) | 7.90 mm / 61–69 mm | f/2.4 (f/20.3) | 3.29 | 36° (35.8°) | ~18 cm | 8.7% (−3.52 EV) |
| **Periscópio 5x** | Sony IMX854 (Sony) | 1/2.52" · 24.47 | 0.7 µm / 1.4 µm | 18.60 mm / 111–115 mm | f/3.4 (f/20.6) | 5.47 | 22° (21.7°) | ~25–30 cm | 8.5% (−3.56 EV) |
| **Frontal (Selfie)** | ISOCELL 3LU (Samsung) | 1/3.2" · 15.05 | 1.12 µm (sem bin.) | 3.30 mm / 25–26 mm** | f/2.2 (f/17.0) | 1.50 | 80° (80.6°) | Não doc. | 12.5% (−3.00 EV) |

*\*Área no recorte ativo de 10 MP (15.05 mm² e 10.5% / −3.25 EV nos 12 MP nativos).*  
*\*\*25–26 mm no modo 12 MP; 29 mm no modo padrão recortado de 8.6 MP.*

### Fórmulas fotométricas
$$\text{Luz total relativa} = \frac{\text{Área}_{\text{sensor}} / N_{\text{sensor}}^2}{\text{Área}_{\text{HP2}} / 1.7^2}, \qquad \Delta\text{EV} = \log_2(\text{Luz total relativa})$$

### Cadeia de fornecimento
| Subsistema | Fornecedores identificados |
| :--- | :--- |
| **Sensores CMOS (CIS)** | Samsung System LSI (HP2, JN3, S5K3LU) e Sony Semiconductor Solutions (IMX754, IMX854) |
| **Módulos principais / periscópio 5x** | Samsung Electro-Mechanics (SEMCO) e Sunny Optical (com possível transição parcial para MCNEX) |
| **Elementos ópticos (lentes)** | Largan Precision, Sunny Optical e SEMCO |
| **Módulos auxiliares e atuadores** | MCNEX, Namuga e Jahwa Electronics (atuadores OIS/AF) |

---

# Parte II — Análise de Binning: 12 MP → 3 MP (4-em-1) e 200 MP → 3.1 MP (64-em-1)

## 1. Como o binning já funciona nos RAWs do Galaxy S25 Ultra
* **Pro Mode (RAW/DNG):** entrega RAWs em **12 MP** (binning 16-em-1) ou **50 MP** (binning 4-em-1) com menos fusão computacional do que o modo automático.
* **Expert RAW:** entrega DNGs de 16 bits multi-frame (com processamento/fusão já aplicados), além do modo de 24 MP por fusão de IA. Mesmo o modo "RAW de 200 MP" já passa por compressão e processamento.

## 2. Viabilidade em hardware vs. software
* **Em hardware (nativo no S25 Ultra): Não.** O ISOCELL HP2 suporta apenas três saídas Tetra²pixel em hardware: **200 MP** (0.6 µm), **50 MP** (2×2 / 4-em-1, 1.2 µm) e **12.5 MP** (4×4 / 16-em-1, 2.4 µm). Não existe modo nativo **8×8 (64-em-1)** para 3.1 MP, nem **2×2 (4-em-1)** nos sensores de 12 MP (IMX754 / S5K3LU).
* **Em software (binning digital pós-ADC): Sim.** É totalmente viável agrupar blocos 2×2 de um RAW de 12 MP / 12.5 MP para gerar **3.00 MP (2000×1500)** ou **3.12 MP (2040×1530)**.

## 3. Comparativo matemático de resolução, píxel efetivo e SNR

| Sensor e modo de binning | Resolução (px / MP) | Pitch efetivo | Ganho SNR (*shot-noise*, $\sqrt{N}$) | Ganho ideal *read-noise* analógico ($N$) |
| :--- | :--- | :--- | :--- | :--- |
| **ISOCELL HP2 — Nativo (1×1)** | 16320×12240 (199.76 MP) | 0.6 µm | 1.0× (+0.00 EV / +0.0 dB) | 1× (+0.00 EV / +0.0 dB) |
| **ISOCELL HP2 — 4-em-1 (2×2)** | 8160×6120 (49.94 MP) | 1.2 µm | 2.0× (+1.00 EV / +6.0 dB) | 4× (+2.00 EV / +12.0 dB) |
| **ISOCELL HP2 — 16-em-1 (4×4)** | 4080×3060 (12.48 MP) | 2.4 µm | 4.0× (+2.00 EV / +12.0 dB) | 16× (+4.00 EV / +24.1 dB) |
| **ISOCELL HP2 — 64-em-1 (8×8, hipotético)** | 2040×1530 (3.12 MP) | 4.8 µm | 8.0× (+3.00 EV / +18.1 dB) | 64× (+6.00 EV / +36.1 dB) |
| **Sensor 12 MP (ex.: IMX754) — Nativo (1×1)** | 4000×3000 (12.00 MP) | 1.12 µm | 1.0× (+0.00 EV / +0.0 dB) | — |
| **Sensor 12 MP — 4-em-1 (2×2, digital)** | 2000×1500 (3.00 MP) | 2.24 µm | 2.0× (+1.00 EV / +6.0 dB) | — |

## 4. Efeito prático: "+1 EV de SNR" vs. "Reduzir o ISO pela metade"
* **Baixar o ISO pela metade na captura (ex.: 6400 → 3200):** reduz o brilho da imagem em 1 EV (exige obturador mais lento ou lente mais aberta para compensar).
* **Fazer binning 4-em-1 pós-captura (mantendo ISO 6400):** mantém o brilho e o tempo de exposição originais, mas suaviza o ruído aleatório pela média dos 4 pixels — resultando em uma imagem de **~3 MP** com aparência limpa equivalente a **ISO 3200** (+1.00 EV / +6.0 dB de SNR).

---

# Parte III — Modo Noturno Especial "Super-Binning ~3 MP" (Digital 2×2)

## 1. Viabilidade por sensor do Galaxy S25 Ultra

| Câmera | Sensor | Entrada RAW (Camera2) | Saída Pós-Binning 2×2 | Pitch Efetivo | Binning Total (vs. Nativo) | Viabilidade no Modo Noturno |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| **Principal (1x)** | ISOCELL HP2 | 4080×3060 (12.48 MP) | 2040×1530 (3.12 MP) | **4.80 µm** | 64-em-1 (8×8) | **Alta** — melhor candidato; Smart-ISO Pro + menor ruído base. |
| **Ultrawide (0.6x)** | ISOCELL JN3 | ~4080×3072 (12.5 MP) | ~2040×1536 (3.13 MP) | **2.80 µm** | 16-em-1 (4×4) | **Alta** — excelente para Via Láctea / céu noturno sem OIS. |
| **Telefoto 3x** | Sony IMX754 | 3648×2736 (10 MP) ou 12 MP* | 1824×1368 (2.5 MP) ou 3.0 MP | **2.24 µm** | 4-em-1 (2×2) | **Média** — requer travar o `cameraId` físico. |
| **Periscópio 5x** | Sony IMX854 | 4080×3060 (12.48 MP) | 2040×1530 (3.12 MP) | **2.80 µm** | 16-em-1 (4×4) | **Média/Alta** — compensa parcialmente f/3.4 em tripé. |
| **Frontal** | ISOCELL 3LU | 4000×3000 (12.0 MP) | 2000×1500 (3.00 MP) | **2.24 µm** | 4-em-1 (2×2) | **Baixa** — útil apenas para vlog noturno em 1080p. |

## 2. Modos de câmera onde faz sentido implementar
* **Foto Noturna "Raw 3MP" (Muito Alta):** disparo rápido, buffer 4× menor e arquivo DNG mais leve.
* **Astrofotografia / Stacking (Muito Alta):** alinhar e empilhar 20–60 quadros de ~3 MP consome 75% menos RAM e GPU.
* **Timelapse Noturno (Muito Alta):** intervalo alto entre quadros dá folga total para binning e gravação de DNG leve.
* **Vídeo Noturno 1080p / 2K (Média):** 2040×1530 px supera o Full HD (1920×1080 px).
* **Onde não faz sentido:** modo automático/retrato diurno (perda desnecessária de detalhe) e vídeo 4K/8K (4K exige ~8.3 MP).

## 3. Pipeline e abordagens de binning Bayer
```text
[Camera2 ImageFormat.RAW_SENSOR (16-bit container, linear)]
        │
        ▼
[1. Subtração de Black Level por canal (R, G1, G2, B)]
        │
        ▼
[2. Binning 2×2 por plano de cor (Bayer) OU Superpixel RGB]
        │
        ▼
[3. (Opcional) Temporal Stacking de N quadros alinhados em ~3 MP]
        │
        ▼
[4. Reempacotamento DNG (atualizar ActiveArea, DefaultCrop, WhiteLevel, BlackLevel)]
        │
        ▼
[Saída: Arquivo .DNG Linear de ~3.0–3.1 MP]
```

1. **Abordagem A — Superpixel RGB (Linear DNG):** cada bloco 2×2 `(R, G1, G2, B)` gera 1 pixel colorido `(R, (G1+G2)/2, B)`. Zero artefato de demosaicing e +0.5 EV extra no canal verde. Requer `PhotometricInterpretation = LinearRaw` (`34892`), `SamplesPerPixel = 3`.
2. **Abordagem B — Binning Bayer *Plane-by-Plane* (CFA nativo):** agrupa 4 pixels do mesmo canal de cor em blocos 4×4. Mantém compatibilidade total como arquivo Bayer genuíno no Lightroom/ACR, com +1.0 EV uniforme em R, G e B.

---

# Parte IV — Guia de Implementação para Desenvolvedores (Android / NDK)

## 1. Descoberta de Câmeras e Travamento do Sensor Físico
1. Itere `CameraManager.getCameraIdList()` e verifique `CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_RAW`.
2. Use `physicalCameraIds` e `OutputConfiguration.setPhysicalCameraId(physicalId)` para evitar *Auto Lens Switching*.
3. Consulte `SENSOR_INFO_ACTIVE_ARRAY_SIZE` e `SCALER_STREAM_CONFIGURATION_MAP.getOutputSizes(ImageFormat.RAW_SENSOR)`.

```kotlin
val requestBuilder = cameraDevice.createCaptureRequest(CameraDevice.TEMPLATE_MANUAL).apply {
    addTarget(rawImageReader.surface)

    set(CaptureRequest.CONTROL_MODE, CaptureRequest.CONTROL_MODE_OFF)
    set(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_OFF)
    set(CaptureRequest.SENSOR_SENSITIVITY, targetIso)
    set(CaptureRequest.SENSOR_EXPOSURE_TIME, targetExposureNs)

    set(CaptureRequest.NOISE_REDUCTION_MODE, CaptureRequest.NOISE_REDUCTION_MODE_OFF)
    set(CaptureRequest.EDGE_MODE, CaptureRequest.EDGE_MODE_OFF)
    set(CaptureRequest.TONEMAP_MODE, CaptureRequest.TONEMAP_MODE_FAST)
    set(CaptureRequest.HOT_PIXEL_MODE, CaptureRequest.HOT_PIXEL_MODE_OFF)
    set(CaptureRequest.STATISTICS_LENS_SHADING_MAP_MODE,
        CaptureRequest.STATISTICS_LENS_SHADING_MAP_MODE_ON)
}
```

## 2. Leitura do Buffer `RAW_SENSOR` e Stride
* **Nunca assuma `rowStride == width * 2`**, pois o HAL do Snapdragon pode inserir *padding* por linha.
* Obtenha `SENSOR_INFO_COLOR_FILTER_ARRANGEMENT` dinamicamente (`RGGB`, `GRBG`, `GBRG` ou `BGGR`).
* Use `SENSOR_DYNAMIC_BLACK_LEVEL` no `CaptureResult` (ou `SENSOR_BLACK_LEVEL_PATTERN`) e `SENSOR_INFO_WHITE_LEVEL`.

## 3. Kernel C++ / NDK — Binning Bayer *Plane-by-Plane* 2×2
```cpp
#include <cstdint>
#include <algorithm>

void binBayer2x2PlaneByPlane(
    const uint16_t* src,
    uint16_t* dst,
    int srcW,
    int srcH,
    int srcRowStridePx, // rowStride em bytes / 2
    int dstRowStridePx,
    const float blackLevel[4], // [c00, c01, c10, c11] na ordem CFA
    uint16_t maxOutVal         // WhiteLevel - max(blackLevel)
) {
    const int dstH = srcH / 2;
    const int dstW = srcW / 2;

    for (int y = 0; y < dstH; y += 2) {
        const int sy = y * 2;
        for (int x = 0; x < dstW; x += 2) {
            const int sx = x * 2;
            for (int dy = 0; dy < 2; ++dy) {
                for (int dx = 0; dx < 2; ++dx) {
                    const float bl = blackLevel[dy * 2 + dx];
                    const int r0 = sy + dy;
                    const int r1 = sy + dy + 2;
                    const int c0 = sx + dx;
                    const int c1 = sx + dx + 2;

                    float p0 = src[r0 * srcRowStridePx + c0] - bl;
                    float p1 = src[r0 * srcRowStridePx + c1] - bl;
                    float p2 = src[r1 * srcRowStridePx + c0] - bl;
                    float p3 = src[r1 * srcRowStridePx + c1] - bl;

                    float avg = 0.25f * (p0 + p1 + p2 + p3);
                    int out = static_cast<int>(avg + 0.5f);
                    out = std::clamp(out, 0, static_cast<int>(maxOutVal));

                    dst[(y + dy) * dstRowStridePx + (x + dx)] = static_cast<uint16_t>(out);
                }
            }
        }
    }
}
```

## 4. Gravando o DNG de ~3.1 MP
Como o `DngCreator` padrão do Android exige as dimensões de `SENSOR_INFO_ACTIVE_ARRAY_SIZE`, utilize um escritor DNG leve em C++ (como **TinyDNGWriter** ou TIFF/EP mínimo) e atualize:
* `ImageWidth` / `ImageLength`: `W/2` e `H/2` (múltiplos pares).
* `PhotometricInterpretation`: `32803` (`CFA`) ou `34892` (`LinearRaw`).
* `SamplesPerPixel`: `1` (CFA) ou `3` (LinearRaw); `BitsPerSample`: `16`.
* `BlackLevel`: `0` (já subtraído); `WhiteLevel`: `WhiteLevel_original - BlackLevel_original`.
* `ActiveArea`: `[0, 0, H/2, W/2]`; `DefaultCropOrigin` / `DefaultCropSize`: dividir por `2`.
* `ColorMatrix1/2`, `CalibrationIlluminant1/2` e `AsShotNeutral`: copiar do `CaptureResult` / `CameraCharacteristics`.
* **`OpcodeList2`:** não copie *gain maps* de resolução cheia sem reamostrar suas dimensões.

## 5. Concorrência, Memória e Vídeo
* **Pool de `ImageReader`:** `maxImages = 2–3` para foto única; `maxImages = 4` para *stacking*, copiando rapidamente para um buffer C++ pré-alocado (~6 MB em 16-bit) e chamando `image.close()`.
* **Threads:** `OnImageAvailableListener` em `HandlerThread` de alta prioridade; binning em *thread pool* NDK (4 *worker threads*).
* **Astrofotografia:** faça o *stacking* após o binning 2×2 para reduzir em ~75% a banda de memória e energia.
* **Vídeo noturno 1080p:** usar Vulkan Compute / OpenGL ES 3.1+ com `AHardwareBuffer` (`zero-copy`) direto para o `MediaCodec`.