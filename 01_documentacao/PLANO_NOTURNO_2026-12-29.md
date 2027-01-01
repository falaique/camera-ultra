## Plano do Noturno, próxima fase (leitura de código e documentos; nada testado agora)

**Achado que muda a ordem (lua no Foto, `Fx.java`, lido no código):** `noturnoNaMao`, a troca de vaga (`rawPhysList`) e a guarda de troca de lente só agem com `appMode 18`.
`nightPatch` (em `takePostProcessingPicture`) zera o modo noturno no Foto quando o sensor não é `"56"`. Se a lua passar por aí, fora da 1x sai um quadro só (não medido).
Regras por build: anotar na lista §0, chave `debug.clone.*`, CHANGELOG, fumaça em todas as lentes e na frontal.

### Etapa 0, sem build (APK atual)
- Lua no Foto, no escuro, por lente e na mão/apoiado: aparece? segundos anunciados x reais, número de quadros, foto preta?
- Noturno Auto/Máx por lente: tempo do botão x real (pendente desde a fix108).
- `debug.clone.noitequadros` 4/8/12: o driver obedece e o ruído muda?
- Logcat de um Noturno: procurar `onPictureTaken ... requestIndex` e os horários. Diz se os quadros chegam aos poucos.
- Ler as etiquetas de um DNG do Noturno.

### Viável, com gancho (um build cada)
| # | Muda | Arquivo/gancho, chave | Medir | Risco |
|---|---|---|---|---|
| 1 | Lua na 1x: tripé 0x51 vira 0x50 também no Foto (só se a etapa 0 mostrar falha) | `Fx.noturnoNaMao`; `debug.clone.luamao` | foto apoiada: brilho e log `noite: modo` | mexer em 0x140/0x141 no Foto quebraria o 2x: restringir a 0x51 |
| 2 | Lua fora da 1x: esconder (ou anunciar ~2 s; o dono escolhe) | `Fx.semLua` + `yc/q.smali`, ou `Fx.duracaoNoite`; `debug.clone.lua1x` | alternar as lentes: ícone e segundos corretos | `yc/q` pode não reavaliar ao trocar de lente |
| 3 | Tempo verdadeiro no botão (só onde a etapa 0 divergir) | `Fx.duracaoNoite` (`qd/f`, `p8/e0`); `debug.clone.noitetempo` | erro por lente abaixo de 2 s | tempo varia com a cena |
| 4 | Auto, Médio, Máx (só se `noitequadros` obedecer) | `NoiteSeletor.java`, `Fx.noturnoNaMao`; `debug.clone.noitemedio` | quadros, tempo e ruído nas 4 lentes | tempo anunciado errado; recusa de quadros |
| 5 | Toque na lua: desligar ou escolher duração, com controles nativos (depende de 2 e 4) | `yc/q.smali`; `debug.clone.luamenu` | alternar e disparar | XML com DataBinding |
| 6 | Registrar a chegada de cada quadro | `ProcessingPhotoMakerBase$MultiPictureCallback.onPictureTaken`; `debug.clone.quadrolog` | horários e índices contra a contagem | baixo; não reter o buffer |
| 7 | Revelação ao vivo, só se 6 mostrar quadros utilizáveis e espaçados: cópia reduzida, média em Java, camada sobre o visor | mesmo gancho; `debug.clone.revela` | filmar a tela; tempo da foto e memória | RAW pode exigir conversão; atraso ou queda |

`onProcessProgress` (`ProcessingPhotoMakerBase$2`) é vazio: não há gancho nosso ali.

### Motor próprio (depois; serve à revelação se 6 falhar, e ao astro)
| # | Muda | Arquivo/gancho, chave | Medir | Risco |
|---|---|---|---|---|
| P0 | Sem build: AEB de 7 quadros, passo 0,5, apoiado, fundido no PC | `Bkt` + `debug.clone.dngcomp 0` + `fusao_raw` | ruído x Noturno da Samsung, mesma cena | não há opção de 7 exposições iguais |
| P1 | Fusão no aparelho, só tripé | `Bkt.java`, `FusaoDng`; `debug.clone.juntahdr` | tempo, memória, abrir no Lightroom | estouro de memória |
| P2 | Rajada de exposição igual e média, com revelação | cópia enxuta do `Bkt`; `debug.clone.noiteb` | ruído e brilho por N | qualidade abaixo da Samsung |
| P3 | Alinhamento global (um build), depois anti-fantasma (outro) | `FusaoCalc`; mesma chave | na mão; pessoa passando | Java lento (não medido) |
| P4 | Tempo por quadro e número pelo giroscópio; espera = soma + 15 s | mesma tela; `debug.clone.noitegiro` | tripé x mão | quadro longo forçado já saiu escuro |
| P5 | Astro, 20 a 60 quadros, um por vez no acumulador | depende de P2 a P4 | 10 min: calor, bateria, memória | sem gancho hoje |

Noturno da Samsung continua o padrão. Uma lente por vez, sem streams paralelos.

### Inviável ou fora
- Quadro único de 30 s ou mais no Noturno: o serviço de câmera estoura em ~21 s (fix52, medido). Somar quadros.
- Câmera 20 da oficial: restrita ao sistema; na câmera 0, marcar o RAW como ela (`noiteopcao`) ainda deu 10 de 11 quadros recusados. Pacote `com.samsung.*` não foi testado.
- Prévia parcial de dentro da fusão da Samsung: nenhum gancho encontrado (não é prova de impossibilidade).
- Lanterna em níveis ou só em alguns quadros: um nível só, e "só nos quadros" não teve efeito. Flash em um quadro: não testado, fica para depois do P2.
- Reabrir a câmera a cada troca de lente no Foto para empilhar: possível, mas não recomendo (~1 s por troca).
- MFSR: fora desta fase.

Arquivos: `E:\Google Drive\Arquivos\Pessoal\Meu Drive\apks\CAMERA_ULTRA_PROJETO\02_codigo_fonte\jv\cam\src\br\clone\Fx.java` (e `Bkt.java`, `NoiteSeletor.java` na mesma pasta); `...\02_codigo_fonte\fusao_raw\LEIA.md`.

## Contraste duro na foto final do Noturno (feedback do dono, 29/12 04h07) — nada medido ainda
Objetivo: foto final com sombras menos duras, parecida com a prévia da revelação. Experimentos SEM build, mesma cena e tripé, um por vez:
0. Uma foto e `logcat -d` filtrando `noite|estilo:|lut:|perfis:|configureLocalTm` (filtro ligado? nitidez rodou ou P010? LocalTM entrou?).
1. Mesma cena na câmera oficial (se sair igual, o tom é da Samsung).
2. `debug.clone.noitenitidez` 0 / 0.6 / 1.2 (nitidez 5x5 no Y; é a única alteração nossa ligada por padrão). Voltar ao valor anterior.
3. `debug.clone.estilo 3` (Neutro, levanta um pouco as sombras; vale em todos os modos e grava XMP no DNG). Voltar com -1.
4. `debug.clone.heicnoite 0` (JPG), comparar no PC em SDR (hipótese HDR, a mais especulativa). Voltar.
5. `debug.clone.noiteforca` 80 contra 84. Voltar a 0. Não usar `noitemao=0` em tripé (sai preto).
Código, só depois do experimento: curva só no Y do Noturno em `Fx.noiteNitidez` antes do retorno P010, chave `debug.clone.noitetom` padrão 0 (`Tom.curva`, sombra ~+0,25, contraste ~-0,15). O pedido ao HAL não leva contraste/sombra/tonemap nossos.