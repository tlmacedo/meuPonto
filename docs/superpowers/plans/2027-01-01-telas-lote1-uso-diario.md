# Telas de uso diário, lote 1: editar ponto, seletor de hora, localização, comprovante e excluir ponto

**Objetivo:** passar cinco superfícies de uso diário para o padrão visual do app e corrigir os defeitos já confirmados nelas, em PRs pequenos,
cada um deixando a master funcionando.

**Base:** código lido na master `edff5df7` em 01/01/2027. Nada foi compilado nem executado para escrever este plano. As linhas citadas são
dessa versão: confira o trecho antes de editar.

**Desenhos aprovados:** ficam só na máquina do dono, fora do git, em `docs/mockups/uso_diario_1/` do checkout principal (`1_editar_ponto`,
`2_seletor_hora`, `3_localizacao`, `4_comprovante`, `5_excluir_ponto` e `INVENTARIO.md`). O `2b_seletor_hora_limite` ainda **espera aprovação**.

Caminhos curtos: `P/` = `app/src/main/java/br/com/tlmacedo/meuponto/presentation/`; `D/` = `.../meuponto/domain/`; `T/` =
`app/src/test/java/br/com/tlmacedo/meuponto/`.

## 1. Visão geral

| PR | Conteúdo | Tipo | Depende de | Revisão |
| --- | --- | --- | --- | --- |
| 1 | Excluir ponto grava o motivo digitado (C-138) | Comportamento, auditoria | nada | Adversária |
| 2 | Excluir ponto e Localização no padrão | Visual | 1 | Normal |
| 3 | Seletor de hora: dividir os arquivos, sem mudar nada na tela | Refatoração | nada | Normal |
| 4 | Seletor de hora: novo visual em todas as telas | Visual, compartilhado | 3 | Adversária |
| 5 | Seletor de hora: parar em 00:00 e 23:59, com aviso | Comportamento, compartilhado | 4 e aprovação do 2b | Adversária |
| 6 | Comprovante no padrão | Visual, compartilhado | nada | Adversária |
| 7 | Comprovante: "Sair sem salvar?" e aviso de falha (C-140) | Comportamento, grava foto | 6 | Adversária |
| 8 | Editar ponto no padrão | Visual | 4 | Adversária (toca cartões do registro) |
| 9 | Editar ponto: observação conforme o emprego e só a última marca (C-141) | Comportamento, grava dado | 8 | Adversária |
| 10 | Editar ponto: a leitura da foto preenche hora e NSR (C-139) | Comportamento, grava dado | 7 (estado dos modais) e 8; melhor depois do 9 | Adversária |

A ordem vai do menor risco ao maior. O PR 5 não segura os outros: se o 2b demorar, siga para o 6.

**Onde cada decisão do dono entra:** 1, 2 e 3 no PR 8; 4 e 5 no PR 9; 6 no PR 10; 7 no PR 1; 8 no PR 5; 9 e 10 no PR 4; 11 nos PRs 2, 6 e 8;
12 no PR 2; 13 e 14 no PR 7; 15 em todos.

**Banco de dados: sem migração.** As colunas usadas já existem: `observacao`, `endereco`, `fotoOrigem`, `nsrAutoFilled` e `horaAutoFilled` em
`PontoEntity.kt:83-98`, e `motivo` em `AuditLogEntity.kt:41`. Se um PR precisar mudar entidade, pare e volte ao planejamento.

**Modelos:** Opus implementa e corrige; Sonnet faz inventários e conferências; Haiku testa no aparelho. O revisor é o Codex. Com ele no limite
de uso, a revisão é do Sonnet, com o mesmo ciclo, e isso fica registrado no PR.

## 2. Regras que valem para todo PR

1. **Sem texto fixo (C-88).** Frase de tela vai para `res/values/strings*.xml`. Não criar `values-en` neste lote.
2. **Não reaproveitar chave que outra tela usa.** `comp_editar` também serve a `P/components/AusenciaBanner.kt:509`: crie chave nova. Para "da
   entrada" e "da saída", use uma frase inteira por tipo, sem montar com `lowercase()`.
3. **Captura sem janela.** `Dialog` e folha ganham um `…Conteudo` interno, como `CalendarioConteudo`
   (`P/components/campos/CalendarioPadrao.kt:158`). Nenhuma das cinco superfícies tem captura hoje.
4. **Capturas de cada superfície:** Escuro 1 e Claro com fonte 1,0×; Escuro 1 com fonte 2,0×; sempre a 360dp. No seletor, a de 2,0× prova o teto
   de 1,3×.
5. **Capturas defasadas (C-114).** A master tem 75 capturas que não conferem. Antes de mudar um componente já capturado, grave a classe na master
   e guarde a base fora do git; compare com ela. Regrave só as classes do PR e liste no PR os PNG que mudaram.
6. **Catracas:** rodar as quatro. Elas também falham quando a dívida **diminui**: depois de conferir que só caiu, rode `--gerar` e versione.

```bash
export JAVA_HOME=/Library/Java/JavaVirtualMachines/jdk-21.jdk/Contents/Home
./gradlew :app:compileDebugKotlin
./gradlew :app:testDebugUnitTest --tests '<classe do PR>'
./gradlew :app:testDebugUnitTest --tests '<classe de captura>' -Proborazzi.test.record=true   # grava
./gradlew :app:testDebugUnitTest          # suíte completa antes do PR
tools/check_tokens.sh; tools/check_icones.sh; tools/check_textos.sh; tools/check_tamanho_arquivos.sh
```

Tamanho atual e teto (limite de 500 linhas por arquivo de `presentation/`):

| Arquivo | Linhas | Na lista de exceções | Plano |
| --- | --- | --- | --- |
| `P/components/TimePickerDialog.kt` | 748 | sim | PR 3 divide em três |
| `P/components/input/TimeCompactField.kt` | 636 | sim | PR 3 divide em dois |
| `P/components/EdicaoPontoModal.kt` | 590 | sim | PR 8 separa as seções |
| `P/components/FotoPontoModal.kt` | 523 | sim | PR 6 separa as peças |
| `P/screen/home/HomeUiState.kt` | 864 | sim, não pode crescer | PR 7 tira os estados dos modais |
| `P/screen/home/HomeFotoOcrModais.kt` | 372 | não | PR 10 põe a regra em arquivo próprio |
| `P/screen/home/HomeModaisPonto.kt` | 352 | não | cabe |
| `P/screen/home/HomeDialogs.kt` | 275 | não | cabe |
| `P/components/LocalizacaoModal.kt`, `ExcluirPontoDialog.kt` | 288 e 180 | não | cabem |

## 3. Teste no aparelho (Haiku)

Três rodadas: depois do PR 5, ou do 4 se o 5 estiver parado (cobre os PRs 1 a 5); do PR 7 (cobre o 6, inclusive zoom e giro, e o 7); e do PR 10
(cobre o 8, o 9 e o 10). No PR 2, conferir a localização com e sem endereço e abrir o mapa. Aparelho indisponível não segura o merge de PR visual: registre
a pendência com data. **Os PRs 7, 9 e 10 gravam dados e só são mesclados depois do teste**, salvo decisão do dono: teste o APK da branch de cada um antes do merge.

1. `adb devices`; `force-stop`; backup com `adb exec-out run-as br.com.tlmacedo.meuponto.debug tar -cf - databases files`, e hash do arquivo.
2. Instalar por cima (`adb install -r`), nunca desinstalar. Olhar o `adb logcat` na abertura e conferir `PRAGMA user_version` = 80.
3. Testar o roteiro do PR com fonte normal e a 360dp com fonte 2,0×, com o teclado aberto onde houver campo. Devolver o `font_scale` original.
4. Restaurar o backup e conferir os hashes de `meuponto.db` e `-wal`.

---

## PR 1. Excluir ponto grava o motivo digitado (C-138)

**Tipo:** comportamento. **Objetivo:** a auditoria guardar o motivo que a pessoa escreveu (decisão 7).

**Onde vive hoje:**
- A janela entrega o motivo: `P/components/ExcluirPontoDialog.kt:148`.
- **Defeito:** `P/screen/home/HomeDialogs.kt:169-176` ignora o valor e envia "Removido pelo usuário".
- `P/screen/home/HomeModaisPonto.kt:210-218` repassa o que recebe, e `D/usecase/ponto/ExcluirPontoUseCase.kt:61-67` valida e grava o motivo na
  auditoria (`:83`) e na lixeira da imagem (`:100`). Os dois estão certos.

**Arquivos:** `HomeDialogs.kt`; `T/presentation/screen/home/HomeDialogoExclusaoTest.kt` (novo); `HomeViewModelModaisPontoCaracterizacaoTest.kt`;
`tools/textos_allowlist.txt`.

1. Extrair a chamada da exclusão para uma função interna que recebe `ExclusaoModalState` e `onAction`. *Prova:* compila; suíte da Home verde.
2. Teste de composição que falha hoje: digitar "Registro em duplicidade", tocar em Mover e esperar
   `ConfirmarExclusaoModal(id, "Registro em duplicidade")`.
3. Repassar o motivo recebido. *Prova:* o teste 2 passa.
4. No teste `exclusao com sucesso fecha o modal e recarrega`, conferir também que o caso de uso recebeu `motivo = "duplicado"`.
5. Catraca de textos: `HomeDialogs.kt` cai de 2 para 1 (sobra "Fechamento de ciclo"). Rodar `--gerar`.

**Não entra:** visual; corrigir motivos já gravados; a tela `EditPontoScreen`, que já grava o motivo certo.
**Riscos:** baixo. O texto livre passa a aparecer na auditoria.
**Aparelho:** excluir um ponto de teste, conferir o motivo na Auditoria e restaurar pela Lixeira.

## PR 2. Excluir ponto e Localização no padrão

**Tipo:** só visual (o endereço é leitura de dado já gravado). **Objetivo:** mockups 3 e 5; decisões 11 e 12.

**Arquivos:** `P/components/ExcluirPontoDialog.kt`, `P/components/LocalizacaoModal.kt`, `strings_componentes.xml`;
`T/presentation/components/ExcluirPontoCapturaTest.kt` e `LocalizacaoCapturaTest.kt` (novos); listas de tokens e textos.

Excluir ponto:
1. Separar `ExclusaoConteudo` e gravar as capturas vazio, motivo curto e motivo preenchido.
2. Título "Mover para a Lixeira?", sem ícone. `CartaoNeutro` com tipo, data e hora. `CampoTexto` no motivo, com ajuda "Obrigatório, mínimo de 5
   caracteres" e erro "Mínimo de 5 caracteres (n/5)". `BotaoTexto` Cancelar e `BotaoPerigo` Mover. *Prova:* capturas.
3. Manter: mínimo de 5 letras depois do `trim`; nada fecha durante a exclusão. *Prova:* teste de Mover desligado com 4 letras e ligado com 5, e
   desligado em `isDeleting`.

Localização:
4. Folha `ThemedModalBottomSheet` com `FolhaInferiorContainer`, `IconeEmCirculo(Local)`, título "Localização da entrada" ou "da saída" e X. Sai o
   botão Fechar.
5. `CartaoNeutro` com Endereço (só se não for vazio), Latitude e Longitude. *Prova:* capturas com e sem endereço; teste de que endereço nulo ou em
   branco some.
6. `BotaoPrincipal` "Abrir no Google Maps", com a mesma regra de hoje (`LocalizacaoModal.kt:215-231`). O rótulo fixo "Ponto" do mapa (`:217`) vai
   para `strings` e entra na URI com `Uri.encode`. *Prova:* teste da URI.
7. Números: hoje `"%.6f".format(...)` segue o idioma do aparelho e mostra vírgula em pt-BR; o mockup mostra ponto. Usar `Locale.ROOT`. *Prova:*
   teste com `Locale("pt","BR")`.
8. Manter o estado "Localização não disponível", ainda que a Home não o abra.

**Não entra:** mapa embutido; buscar endereço de ponto antigo.
**Riscos:** `ExclusaoModal` também é usada por `P/screen/editponto/EditPontoScreen.kt:114`, que muda junto. Com teclado e fonte 2,0×, o campo
precisa continuar visível.
**360dp/2,0×:** o meio rola e os botões não cortam. **Catracas:** tokens de Localização de 1 para 0; textos de 1 para 0.

## PR 3. Seletor de hora: dividir os arquivos

**Tipo:** refatoração, sem mudança na tela. **Objetivo:** tirar os dois arquivos da lista de exceções antes de mexer no visual.

### Quem usa o seletor (busca refeita no código)

`TimePickerDialog` tem duas entradas públicas: hora (`P/components/TimePickerDialog.kt:83`) e duração (`:113`), com `emSegundos` para minutos e
segundos. `TimeCompactField` só é usado por ele (`:293`).

**7 chamadas diretas:**

| Arquivo:linha | Modo |
| --- | --- |
| `P/components/RegistrarPontoModal.kt:120` | hora |
| `P/components/EdicaoPontoModal.kt:145` | hora |
| `P/screen/home/HomeEventosSaldo.kt:149` (editar evento de saldo) | duração até 999h |
| `P/screen/onboarding/OnboardingScreen.kt:1461` | hora |
| `P/components/campos/CamposQueAbrem.kt:77` (`CampoHora`) | hora |
| `P/components/campos/CamposQueAbrem.kt:117` (`CampoDuracao`) | duração |
| `P/components/campos/CamposQueAbrem.kt:161` (`CampoDuracaoSegundos`) | min:seg |

**21 usos pelos campos** (11 de hora, 9 de duração, 1 de segundos):

| Arquivo:linha (a partir de `P/screen/`) | Campo | Observação |
| --- | --- | --- |
| `editponto/EditPontoContent.kt:109` | hora | tela sem caminho na interface |
| `ausencias/form/AusenciaFormSecoes.kt:168` | hora | |
| `ausencias/form/AusenciaFormSecoes.kt:181, 198` | duração | até 12h, com limite próprio ao receber |
| `settings/horarios/HorariosDialogs.kt:269, 273, 280, 284` | hora | abre por cima de um `Dialog` |
| `settings/versoes/EditarVersaoSecaoExtras.kt:66, 74` | hora | período noturno, que cruza a meia-noite |
| `settings/versoes/EditarVersaoSecaoExtras.kt:82` | segundos | hora noturna |
| `settings/versoes/EditarVersaoSecaoJornada.kt:198` | duração | dentro de `CampoDuracaoMinutos` (`:188`), usado 8 vezes no arquivo |
| `settings/versoes/EditarVersaoSecoesSaldo.kt:177` | duração | até 999h (3 dígitos) |
| `settings/jornada/JornadaScreen.kt:217` | duração | dentro de `CampoDuracaoComFaixa`, usado 3 vezes (24h, 4h e 1h) |
| `settings/empregos/ajustes/AjusteSaldoEmpregoScreen.kt:284` | duração | até 4h59 |
| `settings/empregos/ciclos/NovoEventoSaldoDialog.kt:181` | duração | até 999h, por cima de um diálogo |
| `home/HomeEventosSaldo.kt:94` | duração | até 4h59, por cima de um diálogo |
| `settings/backup/BackupAgendamento.kt:56` | hora | |
| `settings/backup/importacao/ImportarResolucaoSheet.kt:256, 289` | hora | dentro de folha |
| `settings/backup/importacao/ImportarResolucaoSheet.kt:265` | duração | dentro de folha |

Somando as 4 chamadas diretas de tela, são **25 pontos de uso**. Nos testes, os campos aparecem em `CamposExemplo.kt:45-46` e
`BarraSalvarCapturaTest.kt:164`.

**Como trocar: de uma vez, por dentro.** As duas entradas públicas mantêm nome e parâmetros, e só o conteúdo muda. Nenhum chamador é editado. Um
componente novo ao lado, com migração tela a tela, deixaria dois visuais no app por semanas e exigiria tocar as telas. Se der problema, basta
reverter o PR 4; a divisão do PR 3 fica.

**Tarefas:**
1. Base: teste de composição novo, `T/presentation/components/SeletorTempoInteracaoTest.kt`, com o comportamento atual: digitar `0830`; dígito único
   seguido de Confirmar; +/− na parte com foco e sem foco; Zerar; limite de 4h59; Cancelar. Ele deve passar antes e depois deste PR e do PR 4.
2. Mover as regras (`TimePickerDialog.kt:583-748` e os tipos de `:57-71`) para `P/components/SeletorTempoRegras.kt`, mesmo pacote. *Prova:*
   `TimePickerDialogTest` sem alteração.
3. Mover conteúdo e botões para `P/components/SeletorTempoConteudo.kt`; em `TimePickerDialog.kt` ficam as duas entradas e o `Dialog`.
4. Mover as regras de `TimeCompactField.kt:468-636` para `P/components/input/TimeCompactFieldRegras.kt`, mesmo pacote. *Prova:*
   `TimeCompactFieldTest`.
5. A entrada de `TimeCompactField` com `LocalTime` (`:241`) não tem chamador: apagar.
6. Catracas: os dois saem da lista de tamanho. Cada raio fixo muda de arquivo junto com o código; o total não pode subir.

**Não entra:** mudança visual ou de regra. **Riscos:** baixo; preserve os comentários sobre o dígito pendente (`TimePickerDialog.kt:167-182`).
**Aparelho:** junto do PR 4.

## PR 4. Seletor de hora: novo visual

**Tipo:** só visual, em componente compartilhado. **Objetivo:** mockup 2; decisões 9 e 10.

**Arquivos:** `P/components/TimePickerDialog.kt`, `SeletorTempoConteudo.kt`, `input/TimeCompactField.kt`, `strings_componentes.xml`;
`T/presentation/components/SeletorTempoCapturaTest.kt` (novo).

1. Moldura igual à do calendário (`CalendarioPadrao.kt:183-196`): `surfaceContainerHigh`, `shapes.extraLarge`, até 420dp, sem sombra, conteúdo
   que rola. Saem o X, o relógio do topo e `adaptiveDialogSize`. Voltar e tocar fora seguem cancelando.
2. Teto de 1,3×: um só limite para calendário e seletor (hoje `LIMITE_FONTE_CALENDARIO`, privado em `CalendarioPadrao.kt:288`). **Cuidado:**
   `isLargeFont` e `isVeryLargeFont` leem a fonte do aparelho (`P/theme/ResponsiveLayout.kt:43-44, 152`), não o teto. O conteúdo novo não pode
   usar essas marcas, ou continuará empilhando os botões em 2,0×. *Prova:* capturas a 1,3× e 2,0× iguais.
3. − e + contornados de 48dp; −5, Agora ou Zerar e +5 com no mínimo 48dp, sem ícone. Os rótulos montados no código (`TimePickerDialog.kt:353, 380`)
   viram `comp_5_min`, `comp_5_min_2` e duas chaves novas para segundos; `unidadeAjuste` vira marca booleana. Os "min" e "s" fixos somem.
4. Caixas com `shapes.small`, borda de 1dp, e de 2dp com foco ou erro. Largura por peso: com 92 + 78dp fixos, três dígitos não cabem com folga a
   360dp. *Prova:* captura com `125:30` a 2,0×.
5. Rodapé: Cancelar em texto e Confirmar cheio, à direita, numa linha só.
6. **Foco ao abrir:** hoje o seletor abre sem foco e sem teclado, e − e + andam 1 minuto. O mockup mostra a hora com foco. **Até a resposta da P4**,
   manter a abertura sem foco; o desenho com foco vale depois do toque. *Prova:* abrir e tocar + em 08:05 dá 08:06.
7. Capturas: hora, duração de 3 dígitos, min:seg, com foco e com erro. O erro entra por parâmetro do conteúdo: pelo código, digitar fora da faixa é
   ajustado ao limite (`normalizarSegmentoCompleto`), e a mensagem de erro dificilmente aparece. Não mudar isso aqui.
8. Regravar as capturas que mostrem o seletor, se houver. As dos campos fechados não podem mudar.

**Não entra:** parar na virada do dia (PR 5); redesenhar o onboarding, que só recebe o seletor novo.
**Riscos:** muda em 25 pontos de uma vez. A altura com teclado aberto não foi desenhada.
**360dp:** fonte 1,0×, 1,3× e 2,0×, com teclado. **Catracas:** tokens do seletor e do campo zeram.
**Aparelho, um caso por tipo de tela de origem:** registrar ponto (folha); horário por dia (`Dialog`); novo ajuste de saldo (diálogo); ausência
(tela); importação, se houver arquivo; hora noturna (segundos); saldo inicial (3 dígitos). Em cada um: digitar, + e −, Confirmar e Cancelar.

## PR 5. Seletor de hora: parar no limite do dia, com aviso

> **BLOQUEADO: não começar antes de o dono aprovar o mockup 2b.** A forma do aviso é "conforme o mockup 2b aprovado".

**Tipo:** comportamento. **Objetivo:** decisão 8: + e − (e −5 e +5) param em 00:00 e 23:59, e o app avisa.

**Onde vive hoje:** `ajustarHoraPorMinuto` (`TimePickerDialog.kt:684`) usa `plusMinutes` e dá a volta. É usada sem foco (`:604`) e por −5 e +5
(`:653`). Com foco, `ajustarCampoHora` e `ajustarCampoMinuto` já param. O cartão do registro já para (`P/screen/home/AjusteHora.kt:18-29`).

1. Trocar o teste `ajustarHoraPorMinuto faz virada circular de dia` (`TimePickerDialogTest`) por: 00:00 −1 = 00:00; 23:59 +1 = 23:59; 23:57 +5 =
   23:59; 00:03 −5 = 00:00.
2. Limitar a conta entre 0 e 1439 minutos. *Prova:* teste 1.
3. Aviso **conforme o mockup 2b aprovado**, só no modo hora, lido pelo leitor de tela. O erro tem prioridade na mesma linha. Não usar a frase "Do
   dia seguinte" do registro: essa opção não existe aqui. *Prova:* captura em 00:00 e 23:59 e teste de semântica.
4. Duração e min:seg já param nas pontas e seguem sem aviso. *Prova:* teste de que nada muda.
5. Com foco em uma parte, − e + param antes do limite do dia (23:10 com foco na hora). "Último minuto do dia" ali seria falso: depende da
   pergunta P2.

**Não entra:** mudar o cartão do registro. **Riscos:** período noturno e horários que cruzam a meia-noite perdem o atalho da volta; digitar continua
funcionando. **Aparelho:** hora em 23:57 e +5; hora em 00:00 e −; TalkBack no limite.

## PR 6. Comprovante no padrão

**Tipo:** só visual, em componente compartilhado. **Objetivo:** mockup 4; decisão 11.

**Chamadores:** `P/screen/home/HomeDialogs.kt:191` (ponto) e `:202` (ausência); `P/screen/ausencias/list/AusenciasScreen.kt:151`;
`P/screen/ferias/documentos/DocumentosFeriasSheet.kt:143` (só leitura, sem `onSalvarFoto`).

**Arquivos:** `P/components/FotoPontoModal.kt`, `P/components/FotoPontoPecas.kt` (novo: cabeçalho, barra, imagem, estados), `HomeDialogs.kt`,
`strings_componentes.xml`, `T/presentation/components/FotoPontoCapturaTest.kt` (novo).

1. Separar as peças sem mudar o visual. *Prova:* compila e `FotoPontoModal.kt` fica abaixo de 500 linhas.
2. Moldura neutra sem sombra, mesma área; `IconeEmCirculo` com `Comprovante`, ou `Documento` nas férias; compartilhar e X. Sai o "Fechar".
3. Fundo da imagem: `surfaceContainerLowest` no escuro e `surfaceVariant` no claro. Saem `Color.Black` e `Color.White`.
4. Barra de 48dp no rodapé com zoom −, zoom +, girar e voltar ao original. O ícone passa a `GirarDireita`: o giro já é para a direita (`:102`). Em
   só leitura o botão de girar some (hoje fica desligado).
5. `BotaoPrincipal` "Salvar" só com giro por salvar. *Prova:* captura antes e depois de girar.
6. Estado "Abrindo a imagem…": hoje, enquanto decodifica, aparece "Imagem não disponível" (`:210, 267`). Separar abrindo, aberta e indisponível,
   inclusive quando o arquivo existe e não abre. *Prova:* teste dos três estados.
7. Título "Comprovante da entrada" ou "da saída". **Cuidado:** `tipoDescricao` também vai para a descrição EXIF da foto compartilhada
   (`:126-128`). Separar o título da tela da descrição e manter a descrição atual. *Prova:* teste da descrição.
8. `e.message` no aviso de compartilhamento (`:154`): trocar por frase sem a mensagem da exceção e tirar a entrada de `MensagemCruaTest`. Abate
   um item da C-131.

**Não entra:** perguntas ao sair e falha (PR 7); acento no EXIF (C-129); apagar a foto antiga depois de girar.
**Riscos:** quatro chamadores. Gestos de zoom não aparecem em captura: testar no aparelho.
**360dp/2,0×:** título em duas linhas sem cobrir compartilhar e X. **Catracas:** tamanho.

## PR 7. Comprovante: "Sair sem salvar?" e aviso de falha (C-140)

**Tipo:** comportamento que grava foto. **Objetivo:** decisões 13 e 14.

**Onde vive hoje:**
- Fechar descarta o giro: `FotoPontoModal.kt:178-180` e o X (`:205`).
- Falha ao gravar o arquivo só vai para o log (`:313-315`), e o retorno de `compress` é ignorado (`:301`).
- A janela chama `onSalvarFoto` e já fecha (`:311-312`), **antes** do banco. Três caminhos gravam depois: `HomeModaisPonto.salvarFotoModal`
  (`:314-351`), `HomeAusencias.salvarImagemEditadaAusencia` (`:105-135`) e `AusenciasViewModel.salvarFotoEditada` (`:326-336`). Esses avisam a
  falha, mas com a janela fechada e o giro perdido.

**"Falha ao salvar" neste plano cobre os dois casos:** arquivo e banco.

**Arquivos:** `FotoPontoModal.kt`; `HomeModaisState.kt` (novo, em `P/screen/home/`); `HomeUiState.kt`, `HomeModaisPonto.kt`, `HomeAusencias.kt`,
`HomeDialogs.kt`; `AusenciasViewModel.kt`, seu estado e `AusenciasScreen.kt`; um gravador em `util/foto/`; testes.

1. Mover `EdicaoModalState`, `ExclusaoModalState`, `LocalizacaoModalState` e `FotoModalState` (`HomeUiState.kt:102-161`) para
   `HomeModaisState.kt`, mesmo pacote. *Prova:* compila; tamanho cai e a lista é regravada.
2. Gravador da foto girada com resultado de sucesso ou falha, tratando `compress` falso e apagando só o arquivo parcial. *Prova:* teste com pasta
   inexistente e com sucesso.
3. Quem chama passa a informar "salvando" e "falhou", e fecha a janela só quando o banco confirma. *Prova:* um teste por caminho, sucesso e falha.
4. Falha: aviso na janela, "Não deu para salvar a foto. Tente de novo.", em cor de aviso; giro e botão Salvar continuam. *Prova:* captura e teste.
5. Tentar de novo usa o arquivo já gravado, se ele existir. **Não apagar o arquivo depois de entregá-lo ao banco:** o registro pode ter sido
   atualizado e só a auditoria ter falhado (`PontoRepositoryImpl.kt:177-186`).
6. X, voltar e tocar fora com giro por salvar abrem `DialogoSairSemSalvar` com quantidade 1. "Salvar e sair" só sai se salvar. *Prova:* testes
   dos três caminhos e dos três botões. Giro completo de 360° conta como sem alteração.
7. Em só leitura, nada disso aparece. *Prova:* teste sem `onSalvarFoto`.

**Não entra:** os achados da seção 5. **Riscos:** janela presa se o estado "salvando" não voltar: cobrir exceção e cancelamento.
**Aparelho:** girar e fechar; girar e salvar; reabrir; repetir em ausência pela Home e pela tela de Ausências. A falha fica provada por teste JVM.

## PR 8. Editar ponto no padrão

**Tipo:** só visual (o campo Detalhes só muda quando aparece). **Objetivo:** mockup 1; decisões 1, 2, 3 e 11. `EditPontoScreen` não é tocada.

**Arquivos:** `P/components/EdicaoPontoModal.kt`, `P/components/EdicaoPontoSecoes.kt` (novo), `EdicaoPontoAlteracoes.kt`,
`RegistrarComprovanteCard.kt`, `relogio/CartaoHorarioPonto.kt`, `relogio/OutroDia.kt`, `strings_componentes.xml`;
`T/presentation/screen/home/captura/EdicaoPontoModalCapturaTest.kt` e `T/presentation/components/EdicaoPontoModalTest.kt` (novos).

1. Base: gravar na master `RegistrarPontoModalCapturaTest`, `RegistroPontoCapturaTest` e `ComprovanteRegistroCapturaTest`. O registro **não pode
   mudar**.
2. `CartaoHorarioPonto`: aceitar `valorAnterior` (ponto de não salvo e "antes 08:02") e o texto do limite. O texto atual manda usar "Do dia
   seguinte", que não existe na edição. Os padrões mantêm o registro igual. *Prova:* capturas do registro iguais à base.
3. `RegistrarPhotoPickerCard`: hoje só aceita `Uri`. Aceitar também a foto gravada, mantendo a chave de cache por data do arquivo
   (`EdicaoPontoModal.kt:327-334`), para não mostrar foto antiga depois de girar. Os dois cartões ficam onde estão: já são visíveis no módulo.
4. Folha com cabeçalho fixo (`IconeEmCirculo(Editar)`, "Editar entrada" ou "Editar saída", data com o ano **sempre**, X) e rodapé com "Salvar".
   `diaPorExtenso` (`OutroDia.kt:44`) omite o ano corrente: criar variação. *Prova:* teste com ano corrente e passado.
5. Hora: − e +, −5 e +5 e toque para digitar. Reaproveitar `aplicarAjuste`. "Agora" só quando a data **real** do ponto é hoje, até a
   resposta da P5 (o mockup mostra o botão ativo num dia antigo). *Prova:* teste com
   ponto de ontem e ponto depois da meia-noite.
6. `CampoNumero` ou `CampoTexto` no NSR conforme `tipoNsr`; `CampoTexto` em Observação e Detalhes; `CampoSelecao` no Motivo, no fim. O que mudou
   mostra `valorAnterior`. O aviso "requer detalhamento" do menu antigo sai: o campo aparece ao escolher.
7. Detalhes só com motivo escolhido que exija. `MotivoEdicao.NENHUM` tem `requerDetalhes = true` (`D/model/MotivoEdicao.kt:18`); tratar na tela,
   sem mudar o enum. *Prova:* NENHUM não mostra; OUTRO mostra e exige 5 letras; ESQUECI_REGISTRAR não mostra.
8. Saída: X, voltar, tocar fora e **arrastar a folha** perguntam se há alterações; nada fecha durante a gravação.
   `RegistrarPontoModal.kt:130-134` só bloqueia ao salvar e não há folha no app que pergunte ao ser arrastada: fazer primeiro um teste desse
   caso. *Prova:* um teste por forma de sair.
9. Manter: NSR obrigatório se habilitado; observação visível como hoje (muda no PR 9); trava de 5 minutos no salvar.
10. Capturas: como abre, com alterações, sem foto com "Outro motivo", lendo e salvando; fonte 2,0×.

**Não entra:** aviso de falha de leitura, que precisa de estado novo (PR 10); mudar a data; C-81 (`horaConsiderada = hora`,
`HomeModaisPonto.kt:153`).
**Riscos:** regressão no registro; folha fechar perdendo dados; rascunho perdido ao girar o aparelho, como hoje.
**360dp/2,0×:** cabeçalho e Salvar fixos, meio rolando, com teclado. **Catracas:** tokens de 7 para 0; tamanho.
**Aparelho:** na rodada do PR 10.

## PR 9. Editar ponto: observação (C-141)

**Tipo:** comportamento que grava dado. **Objetivo:** decisões 4 e 5.

**Onde vive hoje:**
- `HomeDialogs.kt:110-132` não passa `comentarioHabilitado`, e o modal assume `true` (`EdicaoPontoModal.kt:111`).
- `HomeModaisPonto.kt:161-164` soma a marca à observação e corta em 500. O corte pode apagar a própria marca.
- A auditoria guarda a observação anterior e a nova de cada edição (`AuditedRepositoryBase.kt:76-88`; campo em `PontoRepositoryImpl.kt:50`).

**Arquivos:** `D/usecase/ponto/ObservacaoEdicaoPonto.kt` (novo, função pura, ao lado de `IntervaloMinimoPontosRegra`); `HomeModaisPonto.kt`,
`HomeDialogs.kt`, `EdicaoPontoModal.kt`; testes.

1. Função que separa o texto da pessoa das marcas `[Editado: …]` e função que monta "texto | [Editado: último]". *Prova*, em teste JVM:
   - sem marca; uma marca; três marcas acumuladas; só a marca;
   - motivo com `]` ou quebra de linha no meio; marca antiga cortada em 500, sem `]`;
   - texto da pessoa depois da marca ou com colchetes próprios: **na dúvida, preservar**;
   - resultado com até 500, cortando o texto e nunca a marca nova; motivo enorme também limitado.
2. Usar a função em `salvarEdicaoModal`. A marca continua em português fixo, pois é dado gravado (`textosPtBr`). *Prova:* os testes atuais de
   observação em `HomeViewModelModaisPontoCaracterizacaoTest` seguem verdes; novo teste edita duas vezes e espera uma marca.
3. O campo mostra só o texto da pessoa, e `contarAlteracoesEdicaoPonto` compara com ele. *Prova:* abrir e fechar sem mexer não acusa alteração.
4. Mostrar o campo se o emprego habilita **ou** se já há texto da pessoa. Ponto que só tem a marca conta como sem observação (pergunta P3): do
   contrário, a exceção valeria para todo ponto já editado. *Prova:* quatro combinações.
5. Campo escondido nunca apaga dado: o texto existente segue no salvar. *Prova:* teste.

**Não entra:** limpar observações antigas em massa; elas se ajustam na próxima edição do ponto.
**Riscos:** apagar texto da pessoa. É o foco da revisão adversária. **Catracas:** textos de `HomeModaisPonto.kt` continua em 1: o começo
da marca (`[Editado: `) fica onde está e vai por parâmetro à função pura. Não usar `textoTecnico`, porque a pessoa lê a marca.
**Aparelho:** editar duas vezes, ver a observação e a Auditoria; desligar o campo no emprego e repetir.

## PR 10. Editar ponto: a leitura da foto preenche hora e NSR (C-139)

**Tipo:** comportamento que grava dado. **Objetivo:** decisão 6.

**Onde vive hoje:**
- `P/screen/home/HomeFotoOcrModais.kt:95-115` põe hora e NSR lidos em `edicaoModal.ponto` e anuncia "Dados extraídos com sucesso!".
- O modal copiou os valores ao abrir, em `remember` sem chave (`EdicaoPontoModal.kt:116-128`), e não os atualiza.
- O salvar parte do ponto da lista do dia (`HomeModaisPonto.kt:108`) e dos valores da tela: o que foi lido se perde.
- Trava de 5 minutos: `HomeModaisPonto.kt:112-131`, quando a hora muda. Regra em `IntervaloMinimoPontosRegra`.

**Arquivos:** `HomeModaisState.kt`, `HomeFotoOcrModais.kt`, `HomeModaisPonto.kt`, `HomeDialogs.kt`, `EdicaoPontoModal.kt`; regra em
`P/screen/home/LeituraNaEdicao.kt` (novo); `HomeViewModelFotoOcrCaracterizacaoTest` e testes novos.

1. Estado: `ponto` fica sempre como o original; a leitura entra em campo próprio, com identificador, hora e NSR; e `ocrFalhou`. Se `ponto` mudar,
   "antes X" mostra o valor novo. *Prova:* ajustar `foto na edicao com OCR preenche o NSR do ponto`, que hoje confere `modal.ponto`.
2. A tela aplica cada leitura uma vez, sem desfazer o que a pessoa digitar depois. Só preenche o que foi lido; NSR só se o emprego usa. *Prova:*
   teste de composição: ler, ver 08:07 e "antes 08:02", corrigir à mão, recompor e manter.
3. Durante a leitura, hora, NSR e Salvar ficam desligados. Leitura que chega depois de fechar o modal, abrir outro ponto ou trocar e remover a
   foto é descartada. *Prova:* teste com leitura atrasada.
4. Salvar: `horaAutoFilled` e `nsrAutoFilled` ficam verdadeiros quando o valor salvo é o lido; digitado à mão, falsos. Hoje viram falsos sempre
   que o valor muda (`:158-159`). *Prova:* três testes.
5. Trava de 5 minutos com hora vinda da leitura: aviso e nada gravado, nem a foto. *Prova:* teste com `vizinhoAs`.
6. Mensagem honesta: sucesso só quando algo foi lido; sem dados, aviso de falha dentro do cartão da foto. *Prova:* teste e captura.
7. Comprovante de outra data ou com mais de um registro: depende da pergunta P1. **Até a resposta, não preencher** nesses casos e avisar no cartão.
   Hoje a edição usa o primeiro resultado (`:89`) e ignora a data. *Prova:* teste dos dois casos.

**Não entra:** C-81; validar CNPJ, nome e comprovante repetido na edição.
**Riscos:** hora errada gravada por leitura ruim, e por isso o "antes X"; `horaConsiderada = hora` apaga a tolerância em toda edição (C-81).
Recomenda-se fazer a C-81 logo depois. **Aparelho:** ler foto real, conferir hora, NSR e "antes"; forçar conflito de 5 minutos; conferir saldo do
dia, Auditoria e a marca de leitura; repetir com fonte 2,0×.

---

## 4. Perguntas ao dono

- **P1 (PR 10). Na edição, se a foto for de outra data ou tiver mais de um registro?**
  - Não preencher e avisar (Recomendada): evita gravar hora de outro dia. Custo: a pessoa digita à mão.
  - Preencher e avisar: mais rápido, com risco de salvar hora errada.
- **P2 (PR 5). Forma do aviso do limite do dia (mockup 2b), e o que fazer quando só uma parte está com foco (23:10, foco na hora)?**
  - Botão desligado com mensagem sob o campo; com foco em uma parte, só desligar o botão (Recomendada): igual ao cartão do registro e nunca diz
    algo falso.
  - Aviso passageiro: botões sempre ligados, mas o aviso some sozinho.
- **P3 (PR 9). Ponto que só tem "[Editado: …]" conta como "já tem observação"?**
  - Não (Recomendada): com o campo desligado no emprego, ele some também nos pontos já editados.
  - Sim: o campo reaparece em todo ponto que já foi editado uma vez.
- **P4 (PR 4). O mockup do seletor mostra a hora já com foco. Hoje ele abre sem foco e sem teclado. Como abrir?**
  - Sem foco, como hoje (Recomendada): − e + andam 1 minuto logo ao abrir, e o teclado não cobre a tela.
  - Com foco na hora, como no desenho: dá para digitar direto, mas o teclado abre sempre, e − e + passam a andar 1 hora.
- **P5 (PR 8). O mockup de Editar ponto mostra "Agora" ativo num ponto de dia antigo. Manter assim?**
  - Só em ponto de hoje (Recomendada): igual ao registro; evita pôr a hora atual num dia passado.
  - Sempre ativo: segue o desenho, com risco de trocar a hora certa por engano.

## 5. Achados fora do lote

Lidos no código, não reproduzidos e ainda **sem ID**. Não entram nos PRs sem pedido do dono.

- **Editar qualquer campo apaga a origem da foto.** O modal abre com `fotoOrigem = NENHUMA` (`HomeUiState.kt:108`; `HomeModaisPonto.kt:57-64` não
  copia a do ponto), e o salvar grava esse valor (`:156`, e `:172` no registro do comprovante).
- **Foto de ausência girada pela Home pode sumir.** `HomeAusencias.kt:111-117` grava só o nome do arquivo, mas a foto fica em
  `comprovantes/ausencias/emprego_…/ano/mês` (`AusenciaImageStorage.kt:36-37, 150-157`), e a Home a procura direto em `comprovantes/` (`:185-192`).
- **Foto nova que não grava na edição passa em silêncio.** `saveFromUri` devolve nulo na falha e o salvar segue com a foto antiga
  (`HomeModaisPonto.kt:138-149`).

Também fora: C-142 (excluir ausência pergunta duas vezes), a planejar.

## 6. Ao terminar

Cada PR atualiza `telas-padronizacao.md` e o status da correção em `plano-correcoes.md`. Ao fim do lote, resumir em `docs/PLANEJAMENTO.md` e
apagar este plano.
