# Estudo estático do Snapseed 4.2.6 (para o futuro Editor/Galeria Ultra)

Método: textos pt-BR, manifesto, assets, jadx (303 erros de descompilação) e strings da lib nativa. O app **não foi executado**: tudo sobre tela, gesto e toques é deduzido dos textos.
Marcas: **[V]** visto no pacote, **[S]** suposição.

## 0. Achado principal
**Esta versão já tem o que faltava.** [V]
- **HSL por canal**, ferramenta "Cor": Vermelho, Laranja, Amarelo, Verde, Ciano, Azul, Roxo, Rosa, mais cores personalizadas. Cada cor tem Matiz, Saturação, Luminância, Intervalo e Extensão (os três primeiros confirmados nos nomes internos). Cinza não é ajustável.
- **Curvas**: Luminância, RGB, R, G, B; toque cria ponto; estilos prontos (Neutro, Contraste suave/forte, Iluminar, Escurecer, Esmaecido).
- **Importa predefinições `.xmp` (Lightroom) e LUTs `.cube`/`.png`**, inclusive em ZIP. Avisa quando alguns ajustes não podem ser importados. Quanto do XMP é convertido: **não medido** [S: exposição, curva, HSL e tabelas de cor]. Testar com presets reais.

Antes de construir, vale o dono atualizar o Snapseed e testar. Este pacote traz só `armeabi-v7a` (32 bits) [V]; no S25 Ultra é preciso a variante arm64 [S].

## 1. Ferramentas e ajustes [V]
| Grupo | Ferramentas |
|---|---|
| Base | Ajustar imagem, Detalhes, Curvas, Cor (HSL), Gradação de cores (roda), Balanço de branco, Revelar (RAW), Automático, Cortar, Perspectiva, Expandir |
| Local | Seletivo (pontos de controle), Pincel, Máscara, Correção (remover objetos) |
| Ótica/limpeza | Desembaçar, Remover granulação, Efeito foco, Desfoque de movimento, Vinheta, Olho de peixe, Aberração cromática |
| Estilo | Drama, Grunge, Vintage, Retrolux, Granulado (filme), Noir, Preto e branco, Brilho de glamour, Iluminação, Halo, HDR Scape, Contraste de tons, LUT |
| Outros | Retrato, Pose da cabeça, Dupla exposição, Molduras, Texto, Layouts/colagem, câmera própria (JPG/DNG) |

Parâmetros recorrentes: brilho, contraste, saturação, atmosfera, altas luzes, sombras, calor, tonalidade, estrutura, nitidez, textura, intensidade.

## 2. Interação
- **Gesto central** [V]: deslizar vertical escolhe o parâmetro, horizontal muda o valor. Toque duplo redefine.
- **Ponto de controle** [V]: toque na imagem cria; pinça define o raio; toque no ponto copia, cola, exclui ou redefine.
- **Máscaras** [V]: pincel manual, pincel automático (objetos), linear, radial, assunto, fundo; adicionar, sobrepor, inverter (no lugar ou como cópia), renomear.
- **Pilha** ("Camada de edições") [V]: reabrir etapa, aplicar máscara nela, salvar como estilo; desfazer/refazer; comparar com o original ou com o filtro anterior.
- **Estilos** [V]: abas Meus estilos, Descobrir, Itens importados, Clássicos, Comunidade; favoritos; reordenar; compartilhar por QR; emulações de filme; 21 estilos em `assets/presets/discover`.
- **Copiar edições / Copiar e Colar estilo; edição em lote** [V].
- **RAW** [V]: exposição (EV), temperatura (K), tonalidade, predefinições de branco; a câmera guarda o DNG original e um JPEG editado; remoção de ruído opcional ao salvar.
- **Galeria** [V]: seleção múltipla por toque longo; deslizar para dar nota ou curtir na revisão.

## 3. Por que parece leve
- Foto grande, poucas telas: abrir, aba Ferramentas/Estilos, ferramenta, ajustar, confirmar [S].
- Um ajuste típico pede **cerca de 3 toques + 1 ou 2 gestos** [S, não cronometrado].
- Um parâmetro por vez, sem parede de controles deslizantes; o polegar trabalha sobre a foto.
- Favoritos fixáveis, estilo aplicado em um toque, dicas curtas na primeira vez.
- Peso real: não é pequeno. `base.apk` 120 MB e lib nativa 50 MB [V]. A leveza é de interface, não de tamanho.

## 4. Formatos [V]
- **Entrada:** JPEG, PNG, WebP, HEIC/HEIF, DNG (o SDK de DNG está na lib). Outros RAW proprietários: não confirmado.
- **Saída:** JPG (80, 95, 100%) ou PNG; tamanho máximo pela borda longa; EXIF selecionável (tudo, câmera, GPS, nada).
- **Exportar em HEIC, TIFF ou AVIF: não achado.** Manter HDR/Ultra HDR na saída: não confirmado.
- Integração: recebe `EDIT`, `VIEW`, `SEND`, `SEND_MULTIPLE`. `minSdk` 32.

## 5. Arquitetura
- Kotlin/Compose na interface; processamento em `libsnapseed_native.so` (C++) [V].
- **GPU por shaders GLSL** (um `.fsh` por filtro: curvas, mixer de cor, HSL, seletivo, máscara, RAW, LUT 3D etc.) [V]. Manifesto pede GLES 2.0; há shaders 3.x.
- Também na lib: OpenCV, Halide, Skia, DNG SDK, TFLite/MediaPipe (rosto, assunto, preenchimento) [V]. Modelos vêm em `assets`.
- **Não destrutivo** [V]: banco local `image_edits(imageId, editListData, timestamp)` guarda a lista de edições. "Salvar" mantém reversível; "Exportar" cria cópia definitiva. Se o original sumir, não há reversão. Formato binário (protobuf [S]).

## 6. O que aproveitar e o que falta (só ideias, implementação própria)
| Item | Custo | Observação |
|---|---|---|
| Gesto vertical/horizontal + toque duplo redefine + segurar para comparar | P | núcleo da leveza |
| Ajustes básicos em shader GLES 3 (exposição, contraste, sombras, altas, branco, saturação) | M | |
| HSL 8 canais (matiz, saturação, luminância) | P/M | um shader, pesos por faixa de matiz; intervalo/extensão depois |
| Curvas RGB + luminância | P/M | tabela 1D |
| Pilha não destrutiva (JSON próprio), desfazer/refazer, copiar/colar | M | desenhar desde o início |
| Presets próprios + importar `.cube` | P/M | |
| Importar `.xmp` do Lightroom (subconjunto) | M | fidelidade nunca será igual: motor de cor diferente |
| Pontos de controle e máscaras linear/radial/pincel | M | pontos por cor + distância, algoritmo próprio |
| Máscara por IA, remover objetos, retrato | G | deixar de fora na v1 |
| Revelar DNG (editor RAW próprio) | G | v1: usar o decodificador do Android, com controle limitado [S] |
| Galeria (MediaStore, seleção múltipla, lote) | M | |
| Saída HEIC e preservar gain map (Ultra HDR) | M | **falta no Snapseed**; diferencial junto à nossa câmera |

**v1 sugerida:** abrir pela galeria, gesto, ajustes básicos, HSL, curvas, presets/`.cube`, pilha e exportar JPG/HEIC. Visual conforme `DIRETRIZES_UI_CANON.md`. Baixa prioridade frente às correções da câmera.

**Não achado / em aberto:** fidelidade da importação `.xmp`, desempenho em foto de 50/200 MP, profundidade de bits interna, preservação de HDR.
