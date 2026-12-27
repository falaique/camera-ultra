# Perfis de cor: roteiro para o primeiro passo (preto e branco)

Levantamento feito por leitura do código em 26/12. **Nada foi compilado nem testado no aparelho.** Caminhos: `J` = `jv\cam\src\br\clone`, `U` = árvore `ultra_src`.

## O que já existe
- Nenhum preto e branco nem "picture style". `Tune` só mexe em ruído e nitidez; `Color` corrige ganho no 50 MP; `Lut` é um filtro só na prévia (LUTs do Samsung Log).
- Gancho do JPG: `SecImageCodecNodeBase.smali` (processPictureYuv) chama `Fx.noiteNitidez`, que recebe a imagem YUV antes do JPEG.
- DNG do app: `br.clone.Dng.write`; `Dng.smali` chama `Fx.dngBaselineEv(ifd0, result)`, onde dá para acrescentar as tags de perfil.
- `Dng$Ifd.put` só conhece os tipos 3, 4, 5 e 10; o tipo 11 (FLOAT, 4 bytes) precisa ser acrescentado, ou a contagem da tag sai 4 vezes errada.
- Prévia e gravação: `Fx.dualRearBuild` (usar `Fx.mset`/`manualPrev`, depois de `manualApply`). Foto parada: `Fx.stillApply`.
- DNG de bracketing usa o `DngCreator` do Android e não leva perfil.

## Plano (chave `debug.clone.pb`, desligada por padrão)
1. JPG: `Fx.pbFoto(img)` no começo de `noiteNitidez`: curva de tons em Y e cor neutra (128), respeitando o passo de linha.
2. DNG: tipo 11 no `Dng$Ifd.put`; tags no IFD0: ProfileName 0xC6F8, ProfileToneCurve 0xC6FC, ProfileEmbedPolicy 0xC6FD, ProfileLookTableDims 0xC725, ProfileLookTableData 0xC726. Saturação zero por uma tabela de matiz e saturação, para o cinza seguir os mesmos pesos do JPG. **Conferir as tags com o exiftool e o Lightroom** (os números vieram de memória).
3. Só medir, no vídeo, com chaves separadas: `debug.clone.pbcurve` (curva de tom forte), `pbefeito` (efeito MONO), `pbmatriz` (matriz de cor). Conferir num quadro do MP4, não pelo retorno da câmera.
4. Decidir o caminho do vídeo só depois do passo 3.

## Feito na fix97 (26/12)
- Passos 1 e 2 prontos (`PerfilCor.java`): JPG sem cor em 0,6x, 1x, 3x, 5x e frontal; DNG com o perfil e o XMP. Falta conferir no Lightroom.
- O DNG não usa curva de tom no perfil: a especificação pede a curva em luz linear, e sem ela o programa usa a padrão.
- O nome de preferência `clone_pb` já estava em uso (texto); usar `clone_foto_pb`.

## Passo 3 medido (26/12, fix98)
- **Efeito MONO** (`CONTROL_EFFECT_MODE`): aceito e ignorado.
- **Curva de tom** (`TONEMAP_MODE_CONTRAST_CURVE`): a câmera aceita e grava a imagem **preta** no vídeo HDR, mesmo com a gama incluída. Não testada em SDR.
- **Matriz de cor** (`COLOR_CORRECTION_TRANSFORM` com AWB desligado): **funciona**, prévia e arquivo, traseira e frontal, até 4K 120, sem custo de quadros. É o caminho para os próximos perfis (sépia, quente, frio, saturação, filtros de preto e branco): basta outra matriz em `PerfilCor`.
- **Matriz com o balanço no automático:** ignorada (testado: imagem colorida). O balanço fixo é obrigatório, então estilos coloridos no vídeo teriam cor errada quando a luz mudasse; para os seis estilos, o caminho bom é a foto (processar o YUV e o perfil do DNG).
- Contraste no vídeo continua sem caminho (depende da curva).

## Riscos
- JPG e DNG vão combinar só aproximadamente (o JPG tem o processamento local da Samsung).
- O Lightroom pode não aplicar o perfil sozinho.
- Nem todo JPG tem garantia de passar pelo gancho (50/200 MP, rajada): testar as cinco câmeras.
- Tag TIFF com tamanho errado corrompe o DNG: manter a chave desligada por padrão.
