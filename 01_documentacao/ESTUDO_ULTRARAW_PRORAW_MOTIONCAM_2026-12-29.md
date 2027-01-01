# Ultra RAW: o que falta, à luz do ProRAW e do Motion Cam (29/12/2026)

Só pesquisa; nenhum código mudou. Levantado por três agentes; as fontes da web não foram relidas por mim.
"Confirmado" = há arquivo ou página que diz; "suposição" = ninguém conferiu.

## 1. Onde o nosso DNG fundido está (fix263/265)

Tem: fusão em mosaico Bayer, 16 bits em ponto flutuante, alinhamento (deslocamento + giro), pico pelo topo da cena,
prévia JPEG, mosaico em SubIFD, perfil "Camera Ultra HDR" (só o nome) e ajustes de sombras/realces no XMP.

Não tem (confirmado no código):
- tratamento de movimento na cena (sai com rastro);
- `ProfileGainTableMap` nem curva de perfil (o visual vem do XMP);
- `NoiseProfile` recalculado para a fusão (só é reescalado pelo pico; deve informar mais ruído do que há);
- alcance acima de 32× o branco da referência (5 EV): `FusaoCalc` corta. Em série de 5/7 quadros com lâmpada ou sol,
  pode perder alta luz que o quadro escuro registrou (suposição, não testado);
- JPEG XL (usa Deflate).

**Depois deste levantamento:** o anti-fantasma saiu na fix266; `NoiseProfile` medido e teto de 128x na fix267.

## 2. Apple ProRAW

Confirmado ([WWDC21 10160](https://developer.apple.com/videos/play/wwdc2021/10160/)): `BaselineExposure` varia com a
cena; `ProfileGainTableMap` ajusta claros e sombras localmente; `ProfileToneCurve` é a curva global; há prévia JPEG.
O ProRAW é RGB linear (já demosaicado); o nosso continua mosaico, o que dá arquivo menor e deixa o demosaico para o editor.

### ProfileGainTableMap (tag 52525), para implementar

[Especificação DNG 1.6](https://paulbourke.net/dataformats/dng/dng_spec_1_6_0_0.pdf) (p. 68–70, cópia em espelho):
- tipo UNDEFINED, no IFD do mosaico; tamanho 64 + 4·V·H·N bytes, na ordem de bytes do arquivo;
- `MapPointsV/H` (LONG), `MapSpacingV/H` e `MapOriginV/H` (DOUBLE), `MapPointsN` (LONG), 5 pesos (FLOAT), ganhos (FLOAT);
- cada célula é uma curva de ganho; a entrada é a soma ponderada de R, G, B, mínimo e máximo;
- aplica em RGB linear, depois do `BaselineExposure` e antes da curva de perfil.

Quem respeita: Adobe DNG SDK (relato); Lightroom Classic (relato de terceiros, com controle de intensidade, **não
testado por nós**); darktable ignora. Lightroom mobile e galeria do celular: sem fonte.
Cuidado relatado: curva de perfil sem o mapa calibrado deixa o arquivo escuro. Gravar os dois juntos ou nenhum.

## 3. Motion Cam

- App antigo ([cópia pública](https://github.com/f0enix/motioncam), **GPL-3.0**): alinhamento por fluxo óptico (OpenCV),
  fusão ponderada que reduz o peso onde há movimento, máscara de fantasmas no HDR (descarta o HDR se o erro passa de 3%),
  DNG com mapa de sombreamento e matrizes.
- [motioncam-decoder](https://github.com/mirsadm/motioncam-decoder) (Apache-2.0): só o formato `mcraw` e um DNG simples.
- O MotionCam Pro atual é fechado.

**Licença:** nosso repositório é público. Não copiar nem traduzir o código GPL; só usar as ideias.

## 4. Conflitos nos estudos anteriores

- `Estudo ExpertRAW.md` diz que o Expert RAW não usa `ProfileGainTableMap`; `ESTUDO_EXPERT_RAW_CAPTURA` mostra que a
  biblioteca da Samsung sabe gravá-la. Só abrindo um DNG do Expert RAW se resolve.
- Os três estudos "Estudo PRORAW", "PRORAW 2" e "ExpertRAW" não citam endereços; tratar números e datas deles como suposição.

## 5. Próximos passos, na ordem que eu faria

| # | Passo | Por quê | Tamanho |
|---|---|---|---|
| 1 | Anti-fantasma: onde a diferença passa do ruído esperado, usar só a referência | é o defeito que aparece com gente na cena | médio |
| 2 | `NoiseProfile` da fusão e teste do corte de 32× com lâmpada | corrige a redução de ruído no editor e perda de alta luz | pequeno |
| 3 | Protótipo de `ProfileGainTableMap` no PC, conferido no Lightroom antes de entrar no app | é o que mais aproxima do ProRAW | médio/grande |
| 4 | JPEG XL | arquivo menor | grande (NDK) |

## 6. Protótipo do mapa no PC, conferido no Photoshop 28.0 (29/12/2026)

Arquivo base: HDR de 3 quadros de uma cena parada. Gerador: `05_testes_e_evidencias/pgtm/PgtmProto.java`.
Medida: luminância média (0-255) do DNG aberto pelo Camera Raw do Photoshop.

| Variante | Média | Aplicou? |
|---|---|---|
| original | 139,7 | — |
| controle: `BaselineExposure` +1 | 177,3 | sim (o arquivo é relido) |
| mapa neutro, 2x, 0,5x/2x por metade, local | 139,7 | **não** |
| mapa 2x no IFD0; idem com versão de retrocompatibilidade 1.6 | 139,7 | **não** |
| mapa 2x com `ProcessVersion` 15.4; e sem XMP | 139,7 / 136,6 (igual ao original sem XMP) | **não** |
| curva de tom de perfil (`ProfileToneCurve`) sozinha | 112,9 | sim |
| curva + mapa | 112,9 | **não** o mapa |
| `ProfileGainTableMap2` (DNG 1.7) no IFD0 | 139,7 | **não** |

### Controle com amostras ProRAW (mesmo dia)

Amostras DNG de iPhone fornecidas pelo usuário: 151 de 163 têm a etiqueta 52525 no IFD do `LinearRaw`.

- **Atenção ao cache:** as variantes abertas depois da primeira saíram iguais entre si. O Camera Raw parece reaproveitar a
  leitura do mosaico, então as linhas "não aplicou" da tabela acima, sozinhas, **não provam nada**.
- **Teste válido:** em arquivo nunca aberto, abrir primeiro a variante com ganho fixo 0,02 (sairia quase preta se aplicada).
  Duas amostras ProRAW: médias 94,7 e 36,8, iguais às das variantes seguintes. Nosso HDR: 156,0, imagem normal.
- Nas amostras ProRAW o Camera Raw usa por padrão "Adobe Standard"; com o perfil embutido escolhido no XMP, a curva de tom é
  aplicada e o mapa continua sem efeito.

**Conclusão:** o Photoshop 28.0, aberto por script, não aplica o `ProfileGainTableMap`, nem o da Apple. Não é defeito específico
do nosso arquivo. Não testado: janela interativa do Camera Raw e Lightroom. O mapa não entra no app; as sombras e altas-luzes
continuam pelo XMP (`Shadows2012` / `Highlights2012`).
