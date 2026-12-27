# Estudo: Drive Sync (Autosync for Google Drive 8.0.14) e envio de fotos ao PC

Data: 2026-12-26. Análise estática (jadx) do `base.apk` de `com.ttxapps.drivesync`. Nada foi instalado, executado ou copiado. O app tem verificação de licença (pairip), que não foi tocada. Código ofuscado: **[V]** = visto no APK; **[P]** = conhecimento público sobre APIs; **[S]** = suposição, testar.

## 1. Como funciona

É um sincronizador de **pares de pastas** (pasta local x pasta do Drive), não um disco virtual como o Drive para desktop. Os arquivos ficam inteiros no aparelho. [V]

**Modos (por par):** duas vias; só enviar; enviar e apagar; espelhar envio; só baixar; baixar e apagar; espelhar download. [V]

**Gatilhos** [V]
- Serviço em primeiro plano `MonitoringService` (tipo `specialUse`) com `FileObserver` nas pastas (criar, fechar escrita, mover, apagar) e `ContentObserver` no MediaStore (imagens, vídeos, áudio).
- "Envio instantâneo": o arquivo novo entra numa fila e é enviado por um job curto (espera de cerca de 30 s; detalhe exato [S]).
- Sincronização completa periódica via WorkManager: padrão 2 h; de 5 min a 24 h ou horário personalizado (abaixo de 1 h é pago).
- Transferência em `SyncService` (`dataSync`); religa no boot; atalho "Sincronizar agora" e integração com Tasker.

**Condições** [V]: só Wi-Fi (padrão) ou qualquer rede; Wi-Fi tarifado; roaming; 2G; redes permitidas/bloqueadas (por isso pede localização); só carregando (padrão não); bateria mínima (padrão 50%).

**API do Drive** [V]
- Drive v3 REST, `supportsAllDrives=true`, pede `md5Checksum` dos arquivos.
- Escopo **`auth/drive` (acesso total, restrito)**, login Google.
- Upload retomável: `uploadType=resumable`, blocos de 20 MiB, trata `308`, grava o estado em disco e, ao retomar, pergunta ao servidor onde parou (`Content-Range: bytes */total`).
- Envios e downloads paralelos; após erro, espera 5 min e tenta 1 vez (ajustável).

**Conflitos** [V]: mesmo hash = falso conflito. Mudou dos dois lados: cria cópia com sufixo ` (conflict data)`. No envio instantâneo, conflito é pulado. Padrões de exclusão, arquivos ocultos, lixeira do Drive ou exclusão permanente, espera antes de apagar.

**Permissões principais** [V]: `MANAGE_EXTERNAL_STORAGE`, internet/estado da rede, `FOREGROUND_SERVICE_DATA_SYNC` e `SPECIAL_USE`, boot, wake lock, ignorar otimização de bateria, notificações, localização (inclusive em segundo plano), cobrança, ID de anúncios.

**Ajustes na interface** [V]: pares de pastas e método; agenda; bateria/rede; limite de tamanho separado para Wi-Fi e dados; paralelismo; novas tentativas; exclusões; notificações; bloqueio por senha; automação; backup dos ajustes; cartão SD.

**Grátis x pago** [V pelos textos e listas do app]
| Grátis | Pro (pagamento único) | Ultimate |
|---|---|---|
| 1 par de pastas, com anúncios | vários pares, sem anúncios | várias contas |
| arquivos até **20 MB** | arquivos grandes | Drives compartilhados |
| agenda mínima de 1 h | 5/15/30 min | |
| sem retomada | transferência retomável, senha, Drive inteiro | |

Se o envio instantâneo funciona na versão grátis: não confirmado [S]. **Na prática, o limite de 20 MB barra quase todo DNG e todo vídeo** (tamanhos dos nossos arquivos [S]), então para o nosso uso é o Pro.

## 2. Opções para o nosso caso

| Opção | Automático | Custo | Ponto principal |
|---|---|---|---|
| a) Gravar em pasta que o Drive Sync sincroniza | sim | **P** | nada de rede no nosso app |
| b) Envio próprio pela API do Drive | sim | **M** código + **G** burocracia | OAuth próprio e verificação |
| c) SMB / transferência local para o PC | sim, na mesma rede | **M** | direto ao Lightroom, sem nuvem |
| d) Compartilhar (intent) | não | **P** | manual |

### a) Só uma pasta
Depende apenas do item "salvar onde o usuário quiser". Cuidados:
- Usar método **"só enviar"**. Duas vias ou espelho podem apagar no celular quando o Lightroom mover o arquivo no PC.
- Testar se a sincronização completa reenvia o que o PC já tirou da pasta [S].
- Testar se o envio instantâneo percebe fotos publicadas via MediaStore (`IS_PENDING`) e não pega vídeo ainda sendo gravado [S].
- "Enviar e apagar" libera espaço, mas remove o original do celular: não recomendar como padrão.

### b) API do Drive própria
- Projeto no Google Cloud; cliente OAuth Android preso ao pacote + SHA-1 da assinatura. Quem reassinar o APK perde o login. [P]
- Usar **`drive.file`** (não sensível): só enxerga o que o app criou ou o usuário escolheu. Basta para "criar a pasta CameraUltra e enviar"; não grava numa pasta antiga sem o usuário escolhê-la no seletor. Dispensa a avaliação de segurança. [P]
- O `auth/drive` usado pelo Drive Sync é restrito: verificação rigorosa e possível avaliação de segurança periódica. Não usar. [P]
- App público: tela de consentimento em produção, com página, política de privacidade e verificação de marca (domínio próprio comprovado). Em "teste": até 100 usuários cadastrados e login expira em 7 dias. [P]
- Risco: por ser um APK de câmera modificado, a verificação pode ser negada por marca ou identidade [S]. O projeto OAuth fica ligado à conta de quem publica; suspensão afeta todos.
- Requer Play Services (já há no S25 Ultra). Upload retomável: blocos múltiplos de 256 KiB, sessão vale cerca de uma semana. [P]

### c) SMB ou transferência local
- O PC compartilha uma pasta; o app envia por biblioteca SMB (ex.: smbj, licença Apache 2.0). Alternativa: pequeno receptor HTTP no PC (mais um programa para manter). [P]
- Vantagens: sem nuvem, sem cota, sem OAuth, rápido para DNG e vídeo.
- Enviar com nome temporário fora da pasta observada e renomear para dentro dela no fim, para o Lightroom não ler arquivo pela metade.
- Desvantagens: só na rede local (ou VPN); usuário configura compartilhamento e senha (guardar no Android Keystore); versões novas do Android podem exigir permissão de rede local [S].
- Melhor no `br.camera.ultraassistant`, com fila persistente e WorkManager, sem mexer no app de câmera [S: depende do Assistant poder ler as mídias].

### d) Intent
`ACTION_SEND` / `ACTION_SEND_MULTIPLE` para Drive, Quick Share etc. Simples, sem permissão nova, mas exige toque a cada envio.

## 3. Lado do Lightroom Classic [P, confirmar na máquina]
- A "Importação automática" observa **uma pasta, sem subpastas**, e **move** o arquivo para o destino.
- Vídeo pode não ser importado pela importação automática [S].
- Com Drive para desktop, preferir pasta espelhada/offline ou um script que copie da pasta do Drive para a observada; arquivo ainda na nuvem pode confundir a importação [S].

## 4. Recomendação

1. **Agora (P): opção a.** Pasta de saída configurável no nosso app, "só enviar" no Drive Sync Pro, Drive para desktop no PC. Mais o botão Compartilhar (d, P). Antes, testar com um JPG, um HEIC, um DNG 50 MP e um vídeo longo.
2. **Depois, se quiser ser automático sem depender de app pago (M): opção c**, no Assistant, só envio, com fila, retomada, só Wi-Fi/carregando.
3. **Não fazer a b por enquanto.** Só se houver demanda de usuários do app público por Drive; então `drive.file`, só envio.

Não imitar a sincronização em duas vias: é onde estão o risco de perda de arquivos e quase toda a complexidade. Para câmera basta **fila de envio em mão única**, sem apagar nada no celular. Ideias a aproveitar (conceito, sem código): estado de retomada em disco, conferir hash/tamanho antes de marcar como enviado, condições de rede/bateria e histórico de envios.

## Correção (26/12)

A opção de enviar direto pela API do Drive foi avaliada com burocracia G. Pesquisa posterior: o escopo `drive.file` é classificado como não sensível,
então a verificação pesada de escopo não se aplica (confirmar na tela de consentimento do Google Cloud). O custo passa a ser principalmente de código (M).
