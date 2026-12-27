# Estudo estático do RawFuse 1.5.0 — fusão de DNG (2026-12-26)

Só leitura de arquivos: Java via jadx e `librawfuse.so` (arm64) lida com um desmontador mínimo feito para este estudo (sem NDK). Nada foi executado no aparelho. A proteção de licença foi ignorada. Nenhum código deles vai para o projeto; abaixo só há ideias e números.

Marcas: **[V]** visto no código · **[S]** suposição/interpretação minha · **[NA]** não achado.
Endereços `+0x...` são de `librawfuse.so`; os nomes de função vêm das cadeias do OpenMP que sobraram no binário.

## 1. Fluxo

1. **[V]** O Java escolhe os arquivos, calcula os stops pelo EXIF e chama `JniEngine.merge` (`h8/v.java:420-470`). Opções: referência (-1 = automática), alinhamento `OFF/TRANSLATION/FULL` (padrão FULL), deghost 0-3 (padrão 2), exclusões (`h8/c0.java`).
2. **[V]** `stops[i] = EV(0) - EV(i)`, com `EV = log2(N²/t) - log2(ISO/100)`; sem tempo de exposição, usa `-exposureBias` (`v7/c.java:161-199`).
3. **[V]** Decodificação com LibRaw (`raw_decoder.cpp: rs::decodeLinear`, `open_buffer`, `unpack`, `dcraw_process`). A fusão trabalha em **RGB já demosaicado e linear**, não em Bayer. Há um `decodeLinearLow` sem `dcraw_process` para medição e prévia. Algoritmo de demosaico: **[NA]**.
4. **[V]** `rawPlateauGain` (+0x59da8, +0x59ff4): procura, em cada canal CFA, um platô de saturação **abaixo** do branco declarado (máximo entre 60% e 99,2% da faixa, com muitos pixels colados nele) e reescala para que o corte real seja 1,0.
5. **[V]** DNG em JPEG XL é convertido antes (`jxl_dng.cpp: rs::transcodeJxlDng`, libjxl embutida). Nikon HE é recusado.
6. **[V]** Passagem 1 (medir: alinhamento, ganho, máscaras) e passagem 2 (acumular), com estado salvo em arquivo temporário e retomada ("pass 1 resumed").

**Detecção de brackets:** **[NA]** para HDR. Há níveis de confiança HIGH/MEDIUM/LOW (`p7/b.java`), mas não localizei quem decide. O que achei é o detector de *focus stack*: intervalo ≤ 30 s, 3-255 quadros, diferença ≤ 0,34 EV, mesma lente/dimensões, semelhança de cena ≥ 0,5 (`z7/m.java:155-200`, `p7/c.java`).

## 2. Assinaturas JNI (`engine/JniEngine.java`) — [V]

- `merge(int[] fds, double[] stops, int ref, boolean align, boolean full, int deghost, int ?, long memBytes, String cacheDir, String ?, long cancelToken, NativeProgress)` → handle. Os nomes dos parâmetros são **[S]**, deduzidos do chamador.
- `focusStack(int[] fds, int ref, boolean align, boolean full, int ?, long memBytes, long cancelToken, NativeProgress)` → handle.
- `writeDng(handle, caminho, str, byte[] jpeg/miniatura..., dimensões..., NativeProgress)`; `openHdrDng`, `openRaw`, `readInfo`, `mergeReport` (JSON), `ghostMask(handle, int[])`, `readStrip`, `readStripAffine`, `buildPreview`, `applyDetail`, `newCancelToken/cancelToken/freeCancelToken`, `release`, `lastError`.

## 3. Alinhamento (+0x70330, +0x72aac, +0x6fdc4, +0x6f730)

- **Planos de medição [V]:** `log2(0,25R+0,5G+0,25B)`, piso 1e-5, com peso = rampa suave de entrada na sombra (lum ~0,0008→0,004) × saída no estouro (canal máximo ~0,85→0,95).
- **Pirâmide [V]:** reduz pela metade enquanto a largura for ≥ 97 px.
- **Grosso [V]:** MTB (Ward): bit = pixel > mediana; ignora pixels a menos de 0,15 stop da mediana; busca ±3 no nível mais grosso e ±1 nos demais.
- **Fino [V]:** Gauss-Newton com amortecimento (diag×1,01 + 1e-6), Huber k = 0,2 (em log2), parada em 1e-4. Parâmetros: deslocamento (+ matriz 2×2 no modo FULL) **e o ganho de exposição juntos**. Até 8 iterações no nível fino (amostrando 1 a cada 2 px, **[S]**) e 15 nos outros.
- **Ganho inicial [V]:** mediana das diferenças de log2 entre pixels válidos nos dois quadros, depois do MTB.
- **Aceitação [V]:** matriz a menos de 0,05 da identidade, desvio do resultado grosso < 3 px, ganho a menos de 1,5 stop do inicial; senão fica só o MTB e o ganho inicial. O relatório traz `shiftX/Y`, `rotationDeg`, `residual`, `alignOk`, afim de 6 termos.
- Cada quadro é alinhado **direto contra a referência**; **[NA]** encadeamento por vizinhos.
- Deformação na acumulação: afim + interpolação bilinear no RGB [V]. Sem homografia nem fluxo óptico.

## 4. Exposição, pesos, estouro e ruído

- **Razão de exposição [V]:** o ganho **medido** (`2^g`) substitui o do EXIF; o EXIF é só ponto de partida e reserva.
- **Referência [V]:** a escolhida ou, em automático, o quadro do meio na ordem de claridade. Com stops EXIF praticamente iguais (espalhamento < 0,1), mede a mediana de luminância.
- **Mapa de saturação [V]** (`saturationWeights` +0x6d9e8, `filterU8` +0x6db90): `m` = maior canal, 1,0 = corte.
  1. rampa de m = 0,598 a 0,996, em 8 bits;
  2. dilatação (máximo, raio 1);
  3. LUT `peso = 1 - smoothstep(0,797, 0,946, m)`;
  4. média em caixa de raio 2 e **mínimo** com o original (suaviza a borda sem nunca aumentar o peso).
- **Peso final [V]** (`accumulate` +0x6ee34):
  `w = peso_sat × t_rel / max(razão, 1)`; `HDR = Σ w·(pixel / t_rel) / Σ w`.
  `razão` por quadro em relação a um valor base é **[S]** o ISO (penaliza ISO mais alto).
- **Piso de peso [V]:** quadro mais escuro 1e-4, referência 1e-9. Assim, pixel estourado em todos cai no mais escuro, sem divisão por zero.
- **Ruído [V]:** não há modelo com `NoiseProfile` nem corte de sombra no peso; o peso proporcional ao tempo já é o estimador ótimo para ruído de fótons **[S]**. Denoise por quadro: **[NA]**.
- **Relatório [V]:** faixa dinâmica = log2 do percentil 99,9 / percentil 0,1; fração estourada no quadro mais escuro = canal máximo ≥ 0,95.

## 5. Deghost (+0x661d8, +0x65f70)

- **[V]** Compara cada quadro alinhado com a referência em radiância (pixel/exposição), em log2. Limiar por nível: **0,70 / 0,45 / 0,30 stop** (baixo / médio / alto; tabela em +0xe770).
- **[V]** Trata à parte os casos perto do preto (< 0,004) e do corte (≥ 0,898).
- **[V]** Limpeza da máscara: caixa r=1 → binariza em 0,5 → dilata raio `max(2, lado/800)` (o "lado" é **[S]**) → caixa 2r → ×1,5 limitado a 1.
- **[V]** Na acumulação, os outros quadros perdem peso `(1 - máscara)`; a referência ganha piso (+1e-4×máscara). Ou seja, a região com movimento sai só da referência.
- **[V]** Referência estourada dentro da região tem tratamento próprio; há regiões nomeadas "motion" e "clipped" no relatório, com área mínima de 0,1% **[S]**.

## 6. Memória, blocos e threads

- **[V]** Orçamento no Java: `(availMem - threshold) × 0,85` (`g8/f.java:~149`). O serviço é *foreground* e trata o limite de tempo (`MergeService`).
- **[V]** O nativo planeja (+0x655a4) nível `full`, `half` ou `preview`; se o `full` direto não cabe, usa 2 a 4 faixas com arquivo temporário; se a passagem em faixas falha, cai para meia resolução; sem memória, erro "needs X MB, Y MB available".
- **[S]** Fórmula aproximada do `full`: `pixels × (24 + extra) B + threads × 28 MiB + 128 MiB`.
- **[V]** OpenMP. Decodifica até 3 quadros em paralelo (menos se faltar memória) e divide os núcleos entre eles. Acumulação com escalonamento dinâmico.

## 7. Saída DNG (`dng.cpp: rs::writeHdrDng`)

- **[V]** RAW em **LinearRaw (34892)**, 3 canais, **16 bits float** (`SampleFormat=3`), ladrilhos 256×256, **Deflate** (8, `compress2` nível 3) com **preditor de ponto flutuante** (3).
- **[V]** Valores limitados a 0..1 (normalizados pelo pico), `WhiteLevel = 1`; **`BaselineExposure = log2(pico) + BaselineExposure de origem`**.
- **[V]** `ColorMatrix1`, `CalibrationIlluminant1`, `AsShotNeutral`, câmera/marca, EXIF e prévias (miniatura RGB + JPEG em SubIFD). Metadados próprios `cbe=...;cm=...` para reabrir.
- **[V]** Limite de 4 GB; `NoiseProfile` na saída: **[NA]**.

## 8. Focus stacking (`focus_stack.cpp: rs::accumulateFocus`)

- **[V]** Três passos: nitidez por pixel (energia suavizada 3×3, raiz), variação local (diferença ao quadrado) e mistura ponderada.
- **[V]** `peso = (nitidez + 1e-9)^4 × exp(-0,5·((z - profundidade)/σ)²)`, em que `profundidade` é um mapa suavizado do índice do quadro mais nítido (mapa e σ: **[S]**).
- **[V]** Alinha com o mesmo motor (há razões em log2/exp2 e `hypot`, **[S]** para compensar *focus breathing*).

## 9. O que vale copiar como ideia (e o custo)

Custo = tamanho do trabalho no nosso motor e peso em execução. Estimativas minhas.

| # | Ideia | Ganho | Custo |
|---|---|---|---|
| 1 | Peso `t_rel × (1 - smoothstep)` no canal máximo, com dilatação r=1 e "mínimo com a média" | Fusão limpa nas altas luzes; pouco código | **Baixo.** Uma passada linear + 1 byte/px |
| 2 | Pisos de peso: mais escuro e referência | Sem buracos nem divisão por zero | **Trivial** |
| 3 | Medir o ganho real (mediana em log2 nos pixels válidos) e usar o EXIF só como reserva | Sem degraus de tom entre quadros | **Baixo** |
| 4 | DNG float16 LinearRaw + Deflate + preditor 3 + `BaselineExposure` | Abre no Lightroom; arquivo menor | **Médio.** `java.util.zip.Deflater` serve; preditor e TIFF à mão |
| 5 | Detectar corte real abaixo do `WhiteLevel` | Evita magenta em altas luzes | **Baixo** (histograma por canal CFA); conferir se o nosso HAL precisa |
| 6 | MTB em pirâmide (deslocamento) | Resolve tripé frouxo e mão | **Baixo/médio** |
| 7 | Refino afim + ganho (Gauss-Newton com Huber) | Rotação e subpixel | **Médio/alto**; pede C++ (NDK) |
| 8 | Deghost por diferença em stops + morfologia + "só referência" | Movimento sem fantasma | **Médio** |
| 9 | Faixas com orçamento de memória e queda para meia resolução | Sem estouro em 50 MP ou 7 quadros | **Médio** |

**Adaptações para o nosso AEB (3/5/7 quadros, passos 3/3/2,5 EV) — [S]:**
- Com 5 ou 7 quadros, os extremos ficam a 6-7,5 EV do meio; alinhar direto na referência pode não ter sobreposição útil. Alinhar **por vizinhos** e compor as transformações e ganhos.
- Temos `Camera2` na captura: passar tempo e ISO reais (do `CaptureResult`), black/white dinâmicos e `NoiseProfile`, que o RawFuse não usa no peso.
- Fundir **em Bayer** (antes do demosaico) gasta 1/3 da memória e deixa o demosaico para o Lightroom; exige deslocamento em passos de 2 px ou alinhamento por plano CFA. Vale avaliar antes de copiar o RGB deles.
- Ordem sugerida: 1, 2, 3, 4 (versão Java, tripé) → 6 → 8 → 7.

## 10. Não determinado

Quem decide o bracket HDR; algoritmo de demosaico e parâmetros do LibRaw; escala exata dos planos de medição; detalhes do caso "referência estourada"; nomes reais de alguns parâmetros JNI; comportamento em execução (nada foi rodado). Constantes lidas por desmontagem própria devem ser conferidas antes de virarem requisito.
