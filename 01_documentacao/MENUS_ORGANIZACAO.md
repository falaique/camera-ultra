# Organização dos menus da câmera

Inventário das telas de ajustes, a ordem adotada em **Mais ajustes** e o que ainda falta.
`debug.clone.menus=0` volta as telas Mais ajustes e Ícones e modos ao desenho anterior (mudanças de texto em XML não têm chave).

## 1. Telas existentes

| Tela | Como se chega | Conteúdo |
|---|---|---|
| Configurações (Samsung) | engrenagem na câmera | Recursos inteligentes, Fotos, Vídeos, Geral, Mais ajustes, Privacidade, Redefinir/Sobre |
| Formato da foto, Otimizador de fotos, Fotos em movimento, Formato de vídeo, Opções de áudio, Métodos de disparo, Configurações a manter, Marca d'água | linhas da tela Samsung | telas nativas; Métodos de disparo tem os gestos do botão (`clone_gesto_*`) |
| Mais ajustes (`br.clone.Ajustes`) | linha "Mais ajustes" da tela Samsung | o que veio do Camera Ultra Assistant e os recursos próprios |
| Ícones e modos (`br.clone.Ocultos`) | Mais ajustes > Tela e modos | o que aparece na câmera e frases de voz |
| Ruído e nitidez (`br.clone.Tune`) | Mais ajustes > Fotos / Vídeos | ajuste fino por foto e vídeo |
| Grades e guias, Meus LUTs | tela Samsung / Mais ajustes | recursos próprios |

### Tela Samsung, ordem atual (não alterada)

- **Recursos inteligentes:** ler documentos, ler QR code, sugestões de disparo, otimizador de fotos, filtros personalizados.
- **Fotos:** formato da foto, marca d'água, cópias RAW, fotos em movimento.
- **Vídeos:** formato de vídeo, FPS automático, estabilizar vídeo, gravações duplas, opções de áudio, armazenamento externo.
- **Geral:** HDR automático, rastreamento de foco, grades e guias, marcas de localização, salvar selfies como visualizadas, deslizar a prévia, métodos de disparo, configurações a manter, armazenamento, início rápido, som de disparo, resposta por vibração, modo de exibição.
- **Mais ajustes** (antes "Camera Ultra Assistant").
- **Privacidade** e **Redefinir, Sobre, Fale conosco**.

Alguns itens somem conforme o aparelho (a câmera os remove ao abrir a tela).

## 2. Mais ajustes: ordem nova (fix154, aviso 15)

Uma página, um cartão por seção (medidas e cores lidas das Configurações da câmera; `debug.clone.cartoes=0` volta ao visual anterior). A linha inteira toca; o valor escolhido aparece em azul. Ao voltar para a tela ela relê os valores e mantém a rolagem.

| Seção | Itens |
|---|---|
| Foto | HDR automático, Suavização, Ruído e nitidez, Correção de distorção, Pixel adaptável, Velocidade mínima do obturador, ISO máximo, balanço de branco e exposição no Foto |
| Vídeo | OIS, Suavização, Ruído e nitidez, Preto e branco, Taxa de bits do vídeo, Monitoramento de áudio, Armazenamento externo, 8K ao espelhar (3D só com a chave de teste) |
| Durante a gravação | Travar balanço de branco, Borda vermelha, Tempo restante, Escurecer a tela, Não perturbe |
| Zoom e lentes | Visor de lente, Rótulos da barra de zoom (X / mm / Híbrido), Zoom ao abrir, Reforço no zoom, Otimizar zoom digital, Troca automática, Zoom no modo Flex |
| Atalhos de zoom | 1,5x, 2x, 2x com IA, 2x de recorte, 10x, 100x |
| Foco | Toque no Vídeo e no Vídeo Pro, Prioridade, Pico de foco (3), Velocidade e sensibilidade do AF (4) |
| Disparo | Toque rápido, Gravar no Foto, Arrastar o botão, Temporizador (2), Frases de voz |
| Câmera frontal | Visão espelhada e os dois dependentes |
| Foto em movimento | Aviso de oculto, Antes e Depois do clique, nota |
| Filtros e LUTs | Carregar LUT |
| Modos | Ícones e modos visíveis, Noturno, Gravação dupla, Visão do diretor, Predefinições no Pro |
| Tela | Brilho máximo, Limpar HDMI |
| Autor e direitos | Autor, Direitos autorais |
| Acessórios de lente | Adaptador DOF, Anamórfica, TILTA |
| Geral | Fechar a câmera parada e Tempo até fechar |
| Cópia e restauração | Exportar, Importar, Redefinir |
| Ainda no Assistant | só com o app instalado |

Ícones e modos ganhou a linha **Modo Single Take** (quebrado neste app; oculto por padrão).

- **Barra superior (fix160):** brilho máximo, grades e guias, e Controles Pro (mostra/esconde a barra manual) como ícones; os botões flutuantes saem quando o ícone cabe na barra.

- **Modos (fix165):** "Indicadores na barra" e "Predefinições do Pro" (antes só no Assistant; a conferir no aparelho).
- **Zoom e lentes (fix164):** submenu "Otimizar zoom digital" (Reforço no zoom e processamento da câmera).
- **Zoom e lentes (fix161/fix162):** "Distância focal padrão" (Foto, Frontal e Vídeo) e "Fusion Cam" (traseira e frontal).

## 3. Correções feitas

- Som da foto em movimento aparecia em dois lugares: saiu de Mais ajustes (fica em Fotos em movimento).
- Exportar/importar passou a incluir o ajuste fino de ruído e nitidez (`clone_tune`).
- "Restaurar ajustes" virou "Importar ajustes" (não confundir com Redefinir).
- Vídeo e Vídeo Pro usam os mesmos nomes para o toque na tela.
- Se a câmera não aceitar um valor, a tela avisa e mostra o valor real.
- Só em Mais ajustes: "x1.33" virou "1,33x".

## 4. Pendente

1. **Tela Samsung por tema** (proposta): Fotos (formato, marca d'água, fotos em movimento, otimizador, filtros, HDR, RAW), Vídeos, Foco (rastreamento), Disparo (métodos, som, vibração), Tela e modos (grades, selfies, deslizar, recursos inteligentes), Geral (manter, localização, armazenamento, início rápido), Privacidade.
2. Ícones e modos: reiniciar a câmera só ao voltar para ela, com aviso e transição (hoje o processo encerra ao sair da tela).
3. Reunir ali os modos que ficaram em Mais ajustes (Noturno, Gravação dupla, Visão do diretor).
4. Predefinições do Pro (criar e apagar) e "Personalizar indicadores" completo: só no Assistant; o formato de gravação não foi confirmado.
5. Opções de 24 MP do Assistant: deixadas de fora de propósito (a resolução foi removida).
6. O título da janela de Guias ("Grade e guia") difere de "Grades e guias".
7. Conferir no aparelho: o uso de `clone_mp_antes`/`clone_mp_depois`, `clone_autor` e `clone_direitos` na gravação é feito fora destas telas (ler como texto ou número, pois a câmera pode regravar como texto).
