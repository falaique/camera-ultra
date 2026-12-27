# Publicar no GitHub sem expor dados pessoais

Ler antes de qualquer commit, push ou Release. O repositório é **público** e o histórico também: apagar um arquivo hoje não
apaga o que já foi enviado em commits antigos.

## Regras
1. Publicar **só quando o Ique pedir**.
2. Usar **só** o `03_scripts_build\publicar.ps1`. Nunca copiar arquivos à mão para a pasta do repositório nem usar `git add` nela
   fora desse roteiro: é ele que limpa e confere.
3. A limpeza acontece **na cópia publicada**. Os documentos da pasta oficial ficam como estão.
4. Se a trava anti-vazamento parar o roteiro, corrigir a causa. Nunca afrouxar a trava para passar.
5. Não publicar capturas de tela, fotos, vídeos nem DNGs do aparelho, nem registros (`logcat`, `dumpsys`) sem ler por inteiro.

## Passo a passo
1. Documentar a entrega. O título no topo do `CHANGELOG_AUDITAVEL.md` tem de começar com a versão:
   `## v0.13-fixNN (AAAA-MM-DD) — título`. É dali que o roteiro tira a versão do site e o nome da Release.
2. Gerar a cópia sem enviar: `& ".\03_scripts_build\publicar.ps1" -NoPush`
3. Ler o que mudou: `git diff` na pasta do repositório (`$dstRoot` no roteiro). Procurar nomes, lugares, contas e aparelhos.
   Achou um termo novo: incluir em `04_apks_e_chave\termos_privados.txt` (`termo => troca`) e voltar ao passo 2.
4. Enviar: o mesmo comando sem `-NoPush`. Depois conferir com `git status -sb` que o ramo não está à frente do `origin`: o
   roteiro escreve "Git push concluido" mesmo quando o envio falha.
5. APK, se for o caso: `-UploadRelease`. Vão `camera_ultra_atual_instalado.apk`, `camera_ultra_assistant_v013_fix87.apk` e
   `camera_ultra_estavel_sq1088.apk`. Só depois do teste de fumaça completo.
6. Abrir o site e a Release e conferir a versão mostrada.

## O que nunca vai
| Dado | Como o roteiro trata |
| :--- | :--- |
| Senha e chave de assinatura (`clone.jks`, `ARQUIVO_DA_SENHA`) | não são copiadas; os roteiros leem a senha para uma variável |
| Pasta do usuário do Windows (tem o nome da pessoa) | vira `$env:USERPROFILE` nos `.ps1` e `%USERPROFILE%` nos textos |
| Número de série do aparelho | vira `<SERIAL>` |
| Nome de PC, instituição, colegas, contas | `termos_privados.txt` (privado, nunca publicado) |
| Hora no nome de fotos e vídeos do aparelho | fica só o dia (nos `.md`) |
| Diários internos (`CONTINUAR_HISTORICO.md`, `HANDOFF_8K.md`) | não são copiados: têm rotina, computadores e contas |
| `04_apks_e_chave\`, `smali_patches\`, subpastas de testes, zip da árvore | não são copiados |

## Para não quebrar quem instala o APK
- Manter o pacote (`br.camera.ultra`, `br.camera.ultraassistant`), a assinatura (`clone.jks`) e o `versionCode` igual ou maior:
  assim o novo entra por cima do antigo, sem desinstalar e sem perder ajustes.
- Conferir a assinatura: `apksigner verify --print-certs`; o SHA-256 do certificado é `029ff4b9…21402` nos três APKs.
- Publicar câmera e Assistente da mesma época. Não apagar Releases antigas: servem para voltar atrás.
- Limpar **texto**, nunca código: não trocar nomes de classe, chaves `debug.clone.*` nem nomes de pacote.

## Erros que já aconteceram (não repetir)
- 25/12: número de série, pasta do usuário, nomes de computadores e rotina estavam em documentos e roteiros publicados. A
  busca por padrões não achou tudo: os nomes só apareceram **lendo** os arquivos. Escrever documentos já sem esses dados. O histórico foi reescrito para
  tirá-los; o roteiro passou a limpar e a travar.
- 25/12: a versão do site ficou parada na "fix13", porque os títulos novos do CHANGELOG começavam pela data.
- 25/12: `-UploadRelease` escolhia um APK de 20/12 (`dualrear`) e o Assistente antigo.
- 25/12: os `.ps1` publicados perdiam a marca UTF-8 (BOM) e davam erro de sintaxe no PowerShell 5.
- 23/12: o envio falhou (erro 403) e o roteiro disse que tinha dado certo.

## Se algo sensível já tiver subido
1. Avisar o Ique e só mexer no histórico com o OK dele.
2. Guardar um `git bundle` de tudo, fora do Drive público.
3. Reescrever o histórico (`git filter-branch --tree-filter`, com `--tag-name-filter cat`) e enviar com `--force-with-lease`.
4. Conferir por `git log --all -S"termo"`. O GitHub ainda pode mostrar commits antigos a quem tiver o endereço exato, e quem
   clonou antes tem cópia. Se for **senha ou token, trocar**: apagar não basta.
