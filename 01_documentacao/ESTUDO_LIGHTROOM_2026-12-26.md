# Estudo: Lightroom mobile 12.1.03 (para o futuro Editor/Galeria Ultra)

Data: 2026-12-26. Só análise estática (layouts, textos, assets, nomes de símbolos). Nada foi executado, instalado ou copiado para o projeto.
Marcação: **[V]** visto no pacote; **[S]** suposição ou conhecimento público; **[NA]** não achado.
Custo: **P** = dias; **M** = 1 a 3 semanas; **G** = mais de um mês (estimativa grosseira, **[S]**).

## 1. Visão geral

- **[V]** Motor de revelação nativo (biblioteca principal de cerca de 76 MB), com pipeline de RAW/DNG, tabelas de perfil e desfoque de lente; OpenCV e LiteRT à parte. Os shaders soltos em `assets` são de composição e tonemapping local, não do HSL.
- Conclusão: não há o que reaproveitar. O que serve é o desenho da interface e o modelo de dados.

## 2. Color Mixer / HSL

- **[V]** 8 canais, escolhidos por bolinhas: Red, Orange, Yellow, Green, Aqua, Blue, Purple, Magenta.
- **[V]** Para o canal escolhido, 3 sliders: matiz, saturação, luminância (24 valores no total).
- **[V]** Ferramenta de alvo: botão no cabeçalho; o usuário arrasta sobre a foto e ajusta a faixa da cor que está sob o dedo.
- **[V]** P&B usa outro conjunto de 8 valores (`GrayMixer*`).
- **[S]** Sliders de -100 a +100. **[NA]** Centros e larguras das faixas e a curva de transição (ficam no código nativo).

### Point Color
- **[V]** Existe como ferramenta separada ("Point color"), também por máscara (`LocalPointColors`); o campo salvo é `PointColors`; o motor tem rampas próprias de matiz/saturação e de luminância.
- **[NA]** Layout e rótulos dos sliders.
- **[S]** Pela documentação pública: conta-gotas, várias amostras, deslocamento de H/S/L e controle da largura de cada faixa.

### Color grading
- **[V]** 4 regiões: sombras, meios, realces e global. Roda de matiz/saturação por região, mais luminância; "Blending" e "Balance". Há vista em rodas e em sliders.
- **[V]** Menu: zerar região, zerar tudo, copiar e colar ajustes da região.
- **[V]** Campos: `ColorGrade{Shadow,Midtone,Highlight,Global}{Hue,Sat,Lum}`, `ColorGradeBlending`, `ColorGradeBalance`; o motor ainda conhece os antigos `SplitToning*`.

## 3. Curvas

- **[V]** Canais RGB, R, G, B e curva paramétrica. Paramétrica: sombras, escuros, claros, realces e 3 divisores.
- **[V]** Curva de pontos: lista de pares de 0 a 255 (`ToneCurvePV2012`, `...Red`, `...Green`, `...Blue`). Toque cria ou move ponto; toque duplo apaga.
- **[V]** Há também `CurveRefineSaturation`.
- **[V]** Curvas prontas: achatada, sombras levantadas, S forte, processo cruzado.

## 4. Presets

### Formato
- **[V]** `.xmp` é XML/RDF, namespace `http://ns.adobe.com/camera-raw-settings/1.0/`, prefixo `crs:`. Valores simples vêm como atributos; nomes em `rdf:Alt` (por idioma); curvas em `rdf:Seq` com itens "x, y".
- **[V]** Metadados: `PresetType`, `Cluster`, `UUID`, `Name`, `ShortName`, `SortName`, `Group`, `Description`, `SupportsAmount`, `SupportsColor`, `SupportsMonochrome`, `Supports{High,Normal}DynamicRange`, `Supports{Scene,Output}Referred`, `CameraModelRestriction`, `ProcessVersion`, `HasSettings`.
- **[V]** Um preset é parcial: só traz os campos que altera. Pode apontar um perfil no bloco `Look` (nome, `Amount`, UUID).
- **[V]** Perfis também são `.xmp`, com tabelas embutidas codificadas (`LookTable`, `RGBTable`, `Table_<hash>`, `RGBTableAmount`).
- **[V]** O app traz ainda o formato antigo `.lrtemplate` (texto em tabela Lua, mesmos nomes de campo) e sabe importá-lo.

### Importar, exportar, intensidade
- **[V]** Importa XMP e `.lrtemplate`; há referência a zip; importação grande roda em segundo plano; informa duplicados e inválidos.
- **[V]** Criar preset: nome, grupo e escolha do que incluir (com subitens e avisos para máscaras de IA). Grupos podem ser gerenciados e presets movidos.
- **[V]** Intensidade: slider único ("Preset Amount"), só quando o preset permite. **[S]** Faixa de 0 a 200.
- **[NA]** Exportar preset do usuário como arquivo nesta versão móvel.

## 5. Galeria e organização

- **[V]** Álbuns e pastas; álbuns compartilhados; fotos do aparelho por pasta.
- **[V]** Filtro: todas / sem marca / escolhidas / rejeitadas, com contagem, e estrelas com comparador (maior, igual, menor).
- **[V]** Ordenação: relevância, captura, importação, modificação, nome, nota, personalizada (arrastar) e qualidade. Grade segmentada.
- **[V]** Busca (inclusive por IA), pessoas, lixeira, versões nomeadas e automáticas.

## 6. Exportação

- **[V]** Opções na tela: JPEG (qualidade), AVIF (qualidade), DNG (prévia, carga rápida, compressão com perda, RAW original embutido), TIFF (bits, compressão, transparência) e Original.
- **[V]** Extras: saída HDR, tamanho (lado maior), nitidez de saída (modo e intensidade), espaço de cor, metadados (câmera, local), nome de arquivo com numeração, marca d'água, borda, credenciais de conteúdo (C2PA).
- **[V]** Espaços citados no pacote: sRGB, Display P3, Adobe RGB, ProPhoto. **[S]** Quais aparecem no menu.
- **[NA]** Exportar em HEIC: não há opção nem função de geração para HEIC (há mensagem de que original HEIC não é suportado na nuvem). JXL: biblioteca presente, mas sem opção de exportação vista.

## 7. O que é pago

- **[V]** Lista do paywall: presets premium (o app fala em mais de 170), Remover generativo, Desfoque de lente e máscaras, câmera pro e álbuns, RAW e edição em lote, armazenamento. Editar RAW pede Premium. Créditos generativos à parte.
- **[V]** Edição básica é grátis, e um texto promocional diz que o Color Mix não exige assinatura. Geometria e máscaras têm tela de venda; há teste em que a edição premium não é salva sem assinar.
- **[NA]** Se Point Color e Color grading são pagos na conta gratuita.

## 8. Como implementar por nós (conhecimento público, **[S]**)

### Pipeline
1. Decodificar em ponto flutuante de 16 bits (FP16), mantendo o espaço da origem (Display P3 nas fotos do aparelho).
2. Linearizar; exposição e balanço de branco em linear.
3. Tom (contraste, realces, sombras) e curvas, em espaço codificado (tipo gama sRGB).
4. HSL, Point Color e color grading em OKLab/OKLCh (espaço público, perceptual).
5. Converter para a saída, com mapeamento de gama que preserve o matiz.

GPU: OpenGL ES 3.x, ou AGSL (`RuntimeShader`, Android 13+) para a prévia. Prévia em resolução de tela; exportação em blocos com o mesmo shader. Para HSL + grading, assar uma LUT 3D (33 ou 65 pontos) a cada mudança de slider: custo fixo por pixel e resultado igual na prévia e na exportação.

### HSL de 8 canais
- Centros iniciais em matiz OKLCh (graus, aproximados pelas cores puras sRGB): vermelho 29, laranja 55, amarelo 105, verde 142, água 195, azul 264, roxo 295, magenta 328. Calibrar no olho com fotos reais (pele, céu, folhagem).
- Interpolação: achar os dois centros vizinhos `a` e `b` (circular), `t = (h - a)/(b - a)`, `w = t*t*(3 - 2t)`; ajuste = `mix(adj_a, adj_b, w)`. Os pesos somam 1: sem buracos nem degraus.
- Proteção dos neutros: multiplicar o ajuste por `smoothstep(0.02, 0.08, C)` para não tingir cinza nem amplificar ruído.
- Matiz: `h += dH`, limitado a cerca de 30 graus em 100. Saturação: `C *= 1 + dS` (dS de -1 a +1). Luminância: `L += dL * k * proteção`, com `k` perto de 0,2; suavizar o peso em áreas com ruído.

```glsl
// bands[8] = (dHue em radianos, dSat, dLum); centers[] em radianos, crescentes
vec3 hsl8(vec3 lch) {
  float h = lch.z; int i = 7;
  for (int k = 0; k < 8; k++) if (h >= centers[k]) i = k;
  int j = (i + 1) % 8;
  float span = mod(centers[j] - centers[i], 6.2831853);
  float t = mod(h - centers[i], 6.2831853) / span;
  vec3 a = mix(bands[i], bands[j], t * t * (3.0 - 2.0 * t));
  a *= smoothstep(0.02, 0.08, lch.y);
  return vec3(lch.x + a.z * 0.2, max(lch.y * (1.0 + a.y), 0.0), h + a.x);
}
```

- Ferramenta de alvo (**P**): ler o matiz médio de uma janela pequena sob o dedo (na imagem anterior ao HSL), distribuir o arraste vertical entre os dois canais vizinhos com os mesmos pesos; botões para escolher H, S ou L.
- Point Color (**M**): até N amostras (L, C, h) com raio por eixo e peso com queda suave; mostrar a máscara da faixa.
- Curvas (**P**): spline cúbica monotônica para textura 1D de 1024 posições, por canal.
- Color grading (**P/M**): máscaras suaves de sombra, meio e realce pela luminância, com balanço e mistura; somar vetor (a, b) e delta de L.

## 9. Dá para ler os `.xmp` do usuário?

**Sim, ler dá** (XML de texto). Reproduzir igual ao Lightroom, **não**: os algoritmos são fechados e não foram vistos. Só se aplica a presets que o usuário traga; não embarcar presets nem perfis da Adobe.

| Grupo de campos | Fidelidade esperada |
|---|---|
| Curva de pontos RGB/R/G/B | Alta (mesmos pontos; spline e espaço podem diferir um pouco) |
| Curva paramétrica | Média |
| HSL (24 valores), GrayMixer | Média: direção certa, intensidade e faixas diferentes |
| Color grading / split toning | Média |
| Exposição | Média a alta em RAW; em JPEG, aproximada |
| Contraste, realces, sombras, brancos, pretos, vibração, saturação | Média a baixa (no original são adaptativos) |
| Temperatura/matiz | Absolutos só fazem sentido em RAW; `Incremental*` em JPEG, aproximados |
| Claridade, textura, desembaçar, nitidez, ruído, grão, vinheta | Baixa a média (imitação) |
| Perfis (`Look`, `LookTable`, `RGBTable`, `CameraProfile`) | Não reproduzir |
| Máscaras de IA, desfoque de lente, correção de lente, calibração | Ignorar |

Regras do importador (**M**): aplicar o que entende; listar o que ignorou ("preset parcialmente compatível"); converter `.lrtemplate` para o mesmo modelo interno; intensidade = interpolar cada parâmetro entre neutro e valor do preset (curvas: entre identidade e a curva), de 0 a 100 %, com extrapolação opcional até 200 % e limite por campo.

## 10. Proposta e custos

| Item | Custo |
|---|---|
| Núcleo GPU com FP16, P3, prévia e exportação | M |
| HSL de 8 canais | P/M |
| Ferramenta de alvo | P |
| Curvas de pontos | P |
| Color grading | P/M |
| Point Color | M |
| Presets próprios (JSON) com intensidade, grupos, copiar/colar | P |
| Importar `.xmp`/`.lrtemplate` (aproximado) | M |
| Paridade visual com o Lightroom | G, e não garantida |
| Galeria (MediaStore, favoritos, notas, filtros, ordenação, álbuns) | M |
| Exportar JPEG e HEIC | P/M |
| Preservar Ultra HDR (gain map) ao editar | M |
| Editar RAW/DNG (revelação própria) | G |

- **Ordem sugerida:** núcleo, HSL + alvo, curvas, presets próprios, importação de `.xmp`, grading, Point Color.
- **Para manter a leveza:** uma tela por ferramenta, gesto na foto, sem conta nem nuvem, edição não destrutiva (original intacto + receita ao lado).
- **HEIC:** podemos oferecer mesmo o Lightroom não mostrando (codificador do aparelho / `HeifWriter`). **DNG editado:** não vale a pena; manter o DNG original e a receita ao lado.
