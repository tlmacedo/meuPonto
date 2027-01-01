# Telas de uso diário, lote 1: editar ponto, seletor de hora, localização, comprovante e excluir ponto

**Objetivo:** passar cinco superfícies de uso diário para o padrão visual do app e corrigir os defeitos já confirmados nelas, em PRs pequenos,
cada um deixando a master funcionando. São 11 PRs: o 11 foi separado do 10 por decisão do dono (01/01/2027, tarde), pelo motivo explicado nele.

**Base:** código lido na master `edff5df7` em 01/01/2027. Nada foi compilado nem executado para escrever este plano. As linhas citadas são
dessa versão: confira o trecho antes de editar.

**Desenhos aprovados:** ficam só na máquina do dono, fora do git, em `docs/mockups/uso_diario_1/` do checkout principal (`1_editar_ponto`,
`2_seletor_hora`, `3_localizacao`, `4_comprovante`, `5_excluir_ponto` e `INVENTARIO.md`). Do `2b_seletor_hora_limite` vale a
**alternativa B**, escolhida em 01/01/2027. A seção 9 do `INVENTARIO.md`, que recomenda a A e deixa a parada parcial em aberto, está superada.

Caminhos curtos: `P/` = `app/src/main/java/br/com/tlmacedo/meuponto/presentation/`; `D/` = `.../meuponto/domain/`; `T/` =
`app/src/test/java/br/com/tlmacedo/meuponto/`.

## 1. Visão geral

| PR | Conteúdo | Tipo | Depende de | Revisão |
| --- | --- | --- | --- | --- |
| 1 | Excluir ponto grava o motivo digitado (C-138) | Comportamento, auditoria | nada | Adversária |
| 2 | Excluir ponto e Localização no padrão | Visual | 1 | Normal |
| 3 | Seletor de hora: dividir os arquivos, sem mudar nada na tela | Refatoração | nada | Normal |
| 4 | Seletor de hora: novo visual em todas as telas, aberto com foco na primeira parte | Visual e foco ao abrir, compartilhado | 3 | Adversária |
| 5 | Seletor de hora: parar em 00:00 e 23:59, com aviso passageiro | Comportamento, compartilhado | 4; **merge só com a resposta da N3** | Adversária |
| 6 | Comprovante no padrão | Visual, compartilhado | nada | Adversária |
| 7 | Comprovante: "Sair sem salvar?" e aviso de falha (C-140) | Comportamento, grava foto | 6 | Adversária |
| 8 | Editar ponto no padrão, com "Agora" só em ponto de hoje (e, no registro, no seletor de hora) | Visual e regra do "Agora" | 4 e 5 (frases do limite) | Adversária (toca cartões do registro) |
| 9 | Editar ponto: observação conforme o emprego e só a última marca (C-141) | Comportamento, grava dado | 8 | Adversária |
| 10 | Editar ponto: a leitura da foto preenche hora e NSR (C-139) | Comportamento, grava dado | 7 (estado dos modais) e 8; melhor depois do 9 | Adversária |
| 11 | Editar ponto: oferecer "do dia seguinte" quando a foto é do dia seguinte | Comportamento, muda o dia real e o saldo | 10; spec curta e mockup da janela | Adversária |

A ordem vai do menor risco ao maior e não mudou com as respostas de 01/01/2027 (tarde); o PR 11 entrou no fim. O PR 5 está
**liberado para começar**, e o merge dele espera a N3 (seção 4). Como o 8 usa as frases
do 5, os PRs 8 a 11 também esperam; 1 a 4, 6 e 7 seguem livres.

**Onde cada decisão do dono entra:** 1, 2 e 3 no PR 8; 4 e 5 no PR 9; 6 no PR 10; 7 no PR 1; 8 no PR 5; 9 e 10 no PR 4; 11 nos PRs 2, 6 e 8;
12 no PR 2; 13 e 14 no PR 7; 15 em todos.

### Decisões do dono em 01/01/2027 (tarde)

| Pergunta | Decisão | PR |
| --- | --- | --- |
| P1 | Foto de outra data ou com vários registros, na edição: não preencher, e avisar na janela por que a leitura não foi usada | 10 |
| P2 (mockup 2b) | Alternativa B: em 00:00 e 23:59 os botões continuam acesos, e o toque sem efeito mostra "Primeiro minuto do dia" ou "Último minuto do dia" por alguns segundos. A recomendada era a A | 5 |
| Parada parcial | Quando + ou − para antes do limite do dia por causa da parte em foco: só apagar o botão, sem frase | 5 |
| P3 | Ponto que só tem "[Editado: motivo]" não conta como já tendo observação. A marca segue gravada | 9 |
| P4 | O seletor abre com foco na hora e teclado numérico. Conferir no aparelho em tela baixa | 4 |
| P5 | "Agora" só aparece em ponto de hoje. Nas outras telas que usam o seletor ele continua, menos no registro de outro dia (N1) | 8 |
| N1 | No registro de ponto de outro dia, esconder "Agora" também no seletor de hora. O cartão do registro fica como está, com a frase que ensina a marcar "Do dia seguinte" | 8 |
| N2 | Na edição, foto com hora lida e data ilegível: preencher hora e NSR e pedir para conferir, avisando que a data não foi lida. A recomendada era não preencher. A trava de 5 minutos e o "antes X" continuam | 10 |
| Madrugada, ponto marcado | A foto é comparada com o dia real da batida: ponto "do dia seguinte" com foto desse dia preenche | 10 |
| Madrugada, ponto sem a marca | Foto do dia seguinte ao dia real do ponto: a janela avisa e pergunta se ele é "do dia seguinte". Com o sim, corrige o dia real, mantém o dia da jornada e preenche hora e NSR. Com o não, não preenche e avisa. O dono pediu no PR 10 e depois aceitou separar no 11 (01/01/2027, tarde), pelo motivo escrito nele. Até o PR 11, esse caso só avisa | 11 |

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

Três rodadas: depois do PR 5 (cobre os PRs 1 a 5); do PR 7 (cobre o 6, inclusive zoom e giro, e o 7); e do PR 10
(cobre o 8, o 9 e o 10). O PR 11 tem teste próprio, antes do merge. No PR 2, conferir a localização com e sem endereço e abrir o mapa. Aparelho indisponível não segura o merge de PR visual: registre
a pendência com data. **Os PRs 7, 9, 10 e 11 gravam dados e só são mesclados depois do teste**, salvo decisão do dono: teste o APK da branch de cada um antes do merge.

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
   seguido de Confirmar; +/− com foco na hora, no minuto e sem foco; Zerar; limite de 4h59; Cancelar. Cada caso **define o foco antes de agir**
   (o "sem foco" limpa o foco de propósito), porque o PR 4 muda o foco inicial. Assim o teste passa antes e depois deste PR e do PR 4.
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

**Tipo:** visual, mais o foco ao abrir (P4), em componente compartilhado. **Objetivo:** mockup 2; decisões 9 e 10; P4.

**Arquivos:** `P/components/TimePickerDialog.kt`, `SeletorTempoConteudo.kt`, `input/TimeCompactField.kt`, `strings_componentes.xml`;
`T/presentation/components/SeletorTempoCapturaTest.kt` (novo).

1. Moldura igual à do calendário (`CalendarioPadrao.kt:183-196`): `surfaceContainerHigh`, `shapes.extraLarge`, até 420dp, sem sombra, conteúdo
   que rola. Saem o X, o relógio do topo e `adaptiveDialogSize`. Voltar e tocar fora seguem cancelando. **Diferenças para o calendário:** manter o
   tratamento de teclado de `safeDialogBounds` (`P/components/theme/ThemedDialogs.kt:38-51`), que o calendário não tem, e rolar só o meio, com título
   e rodapé fixos, porque o teclado agora abre junto. *Prova:* captura a 360dp com a altura que sobra com o teclado, com Confirmar visível.
2. Teto de 1,3×: um só limite para calendário e seletor (hoje `LIMITE_FONTE_CALENDARIO`, privado em `CalendarioPadrao.kt:288`). **Cuidado:**
   `isLargeFont` e `isVeryLargeFont` leem a fonte do aparelho (`P/theme/ResponsiveLayout.kt:43-44, 152`), não o teto. O conteúdo novo não pode
   usar essas marcas, ou continuará empilhando os botões em 2,0×. *Prova:* capturas a 1,3× e 2,0× iguais.
3. − e + contornados de 48dp; −5, Agora ou Zerar e +5 com no mínimo 48dp, sem ícone. Os rótulos montados no código (`TimePickerDialog.kt:353, 380`)
   viram `comp_5_min`, `comp_5_min_2` e duas chaves novas para segundos; `unidadeAjuste` vira marca booleana. Os "min" e "s" fixos somem.
4. Caixas com `shapes.small`, borda de 1dp, e de 2dp com foco ou erro. Largura por peso: com 92 + 78dp fixos, três dígitos não cabem com folga a
   360dp. *Prova:* captura com `125:30` a 2,0×.
5. Rodapé: Cancelar em texto e Confirmar cheio, à direita, numa linha só.
6. **Foco ao abrir (P4):** a hora abre com foco, conteúdo selecionado e teclado numérico.
   - Os `FocusRequester` são privados em `TimeCompactField.kt:108-109`: criar `focarAoAbrir: Boolean = false`, ligado pelo seletor.
   - Vale para os três modos, como no mockup 2: em duração o foco vai para as horas; em min:seg, para os minutos.
   - Pedir o foco uma vez por abertura. Ao girar o aparelho, voltar à parte que estava em foco. **Cuidado:** um evento inicial "sem foco" pode
     zerar `campoTempoFocado` (`TimePickerDialog.kt:303`) antes da leitura; guardar a parte antes.
   - **Consequência aceita:** logo ao abrir, − e + andam 1 hora, e não mais 1 minuto. Para andar 1 minuto, a pessoa toca no minuto. −5 e +5 não mudam.
   - *Prova:* abrir em 08:05 e tocar + dá 09:05; tocar no minuto e + dá 08:06; digitar `0930` logo ao abrir dá 09:30; recriar a tela com foco no
     minuto mantém o minuto. O teclado subir só se prova no aparelho.
7. Capturas: hora, duração de 3 dígitos, min:seg, com foco e com erro. O erro entra por parâmetro do conteúdo: pelo código, digitar fora da faixa é
   ajustado ao limite (`normalizarSegmentoCompleto`), e a mensagem de erro dificilmente aparece. Não mudar isso aqui.
8. Regravar as capturas que mostrem o seletor, se houver. As dos campos fechados não podem mudar.

**Não entra:** parar na virada do dia (PR 5); redesenhar o onboarding, que só recebe o seletor novo.
**Riscos:** muda em 25 pontos de uma vez. O teclado sobe em toda abertura, e a altura com ele aberto não foi desenhada.
**360dp:** fonte 1,0×, 1,3× e 2,0×, com teclado. **Catracas:** tokens do seletor e do campo zeram.
**Aparelho, um caso por tipo de tela de origem:** registrar ponto (folha); horário por dia (`Dialog`); novo ajuste de saldo (diálogo); ausência
(tela); importação, se houver arquivo; hora noturna (segundos); saldo inicial (3 dígitos). Em cada um: o teclado sobe ao abrir, digitar, + e −,
Confirmar e Cancelar. **Tela baixa:** repetir o primeiro caso a 360 x 640dp, com fonte 1,0× e 2,0×; título, dígitos e Confirmar ficam visíveis.

## PR 5. Seletor de hora: parar no limite do dia, com aviso passageiro

**Liberado para começar em 01/01/2027** (mockup 2b, alternativa B). **Condição de merge:** mostrar ao dono a captura em tela baixa, com teclado e aviso, e
ter a resposta da N3 (seção 4). Até lá o PR fica aberto.

**Tipo:** comportamento. **Objetivo:** decisão 8, P2 e parada parcial.

**Arquivos:** `SeletorTempoRegras.kt`, `SeletorTempoConteudo.kt`, `TimePickerDialog.kt`, `input/TimeCompactField.kt`, `strings_componentes.xml`;
`TimePickerDialogTest`, `SeletorTempoInteracaoTest` e `SeletorTempoCapturaTest`.

**Como é hoje** (`TimePickerDialog.kt`):
- − e + seguem o foco (`:583-607`): na hora andam 1 hora, no minuto andam 1 minuto, e os dois param na ponta da própria parte, sem passar para a
  outra (`:687-699`). Sem foco, andam 1 minuto na hora inteira e **dão a volta no dia** (`:684`).
- −5 e +5 ignoram o foco, andam 5 minutos na hora inteira e também dão a volta (`:644-654`).
- Tocar nesses botões não tira o foco do campo (`:167-171`). Nenhum botão apaga.
- O cartão do registro (`CartaoHorarioPonto.kt:59-60`) não tem foco: sempre anda na hora inteira, para e apaga nas pontas. Não muda.

### Regra do botão aceso ou apagado (só no modo hora)

Para cada botão, nesta ordem:
1. **Anda:** o toque muda a hora. Aceso, sem aviso, mesmo que ande menos que o pedido (23:57 com +5).
2. **Limite do dia:** não muda, e a hora é 23:59 (+ e +5) ou 00:00 (− e −5). **Aceso**; o toque mostra o aviso. Vale com qualquer foco.
3. **Parada parcial:** não muda, mas ainda não é o limite do dia. **Apagado**, sem frase. Só acontece com − e +, por causa do foco.

O limite do dia vem antes da parada parcial. É isso que separa os dois casos: em 23:59 com foco na hora, o + também está preso pela parte em foco, mas
fica aceso e avisa, porque ali a frase é verdadeira.

| Hora e foco | − | + | −5 | +5 |
| --- | --- | --- | --- | --- |
| 00:00, foco na hora | aceso, avisa "Primeiro minuto do dia" | 01:00 | aceso, avisa | 00:05 |
| 00:00, foco no minuto | aceso, avisa | 00:01 | aceso, avisa | 00:05 |
| 23:59, foco na hora | 22:59 | aceso, avisa "Último minuto do dia" | 23:54 | aceso, avisa |
| 23:59, foco no minuto | 23:58 | aceso, avisa | 23:54 | aceso, avisa |
| 23:10, foco na hora | 22:10 | **apagado** | 23:05 | 23:15 |
| 00:30, foco na hora | **apagado** | 01:30 | 00:25 | 00:35 |
| 08:59, foco no minuto | 08:58 | **apagado** | 08:54 | 09:04 |
| 08:00, foco no minuto | **apagado** | 08:01 | 07:55 | 08:05 |
| 23:57, qualquer foco | anda na parte em foco | na hora: **apagado**; no minuto: 23:58 | 23:52 | 23:59, sem aviso |
| 00:03, qualquer foco | na hora: **apagado**; no minuto: 00:02 | anda na parte em foco | 00:00, sem aviso | 00:08 |
| Sem foco, fora das pontas | 1 minuto | 1 minuto | 5 minutos | 5 minutos |
| Sem foco, 00:00 ou 23:59 | em 00:00 avisa | em 23:59 avisa | em 00:00 avisa | em 23:59 avisa |
| Duração e min:seg | como hoje | como hoje | como hoje | como hoje |

Com a P4, o caso mais comum é abrir com foco na hora: das 23:00 às 23:58 o + já abre apagado, e das 00:01 às 00:59 é o − que abre apagado. Depois do
PR 4, o estado "sem foco" fica raro. Não foi verificado se fechar o teclado tira o foco: conferir no aparelho.

### Aviso passageiro: o que existe e o que usar

- **Não existe aviso pronto para usar dentro de diálogo.** O app usa `SnackbarHost` do Material só em `Scaffold` de tela (ex.: `HomeScreen.kt:406`),
  e esse aviso fica atrás do diálogo. Em `P/components/` há `MensagemErroAnunciada.kt:17`, que é fixa e vermelha, e o `Toast` de
  `FotoPontoModal.kt:154`, que enfileira, não segue o tema e não sai em captura. Nenhum serve.
- **Usar o mesmo mecanismo do app, sem componente novo:** um `SnackbarHostState` e um `SnackbarHost` próprios dentro do conteúdo do seletor.
- **Leitor de tela:** o `SnackbarHost` da versão em uso (material3 1.3.1) já marca o aviso como região viva educada e alonga o tempo conforme a
  acessibilidade do aparelho. Não somar `announceForAccessibility`, para não ler duas vezes.
- **Cor:** a padrão do `Snackbar`, `inverseSurface` e `inverseOnSurface`, neutra e igual à dos outros avisos do app. Os temas Claro e Escuro 1 não definem
  essas cores e usam as do Material, como no mockup; Darkula e AMOLED definem (`Theme.kt:177, 223`). Nunca `error` nem cor literal.
- **Lugar:** abaixo do cartão e com a largura dele, como no 2b, num espaço **sempre reservado** no modo hora. O `SnackbarHost` fica dentro da área de
  `safeDialogBounds`, acima do teclado. O cartão não muda de altura nem de posição quando o aviso entra ou sai. Custo: cerca de 56dp a menos para o
  meio, que rola. A combinação de aviso e teclado não foi desenhada: a N3 está aberta e segura o merge.

**Tarefas:**
1. Trocar o teste `ajustarHoraPorMinuto faz virada circular de dia` por: 00:00 −1 = 00:00; 23:59 +1 = 23:59; 23:57 +5 = 23:59; 00:03 −5 = 00:00.
   Limitar a conta entre 0 e 1439 minutos. *Prova:* o teste novo.
2. Função pura em `SeletorTempoRegras.kt` que recebe hora, foco e botão e devolve a nova hora e um de três resultados: anda, limite do dia, parada
   parcial. Botões e aviso usam só ela. *Prova:* a tabela acima vira teste JVM, uma linha por caso.
3. Ligar os botões: apagado só na parada parcial, com alvo de 48dp e lido como desativado. *Prova:* teste de composição em 23:10 com foco na hora (+
   desligado, nenhuma frase) e, depois de tocar no minuto, + ligado.
4. Dígito pendente: enquanto a pessoa digita a hora, o texto publicado ainda é o antigo (`devePublicarTempoCompacto`). Com "23:59" publicado e "1"
   na tela, o aviso diria algo falso. Regra, botões e aviso usam o valor efetivo, o mesmo do Confirmar; se ele estiver incompleto, vale o último
   publicado e não há aviso. **Dois cuidados:** não ler `obterValorEfetivo` na composição, porque ele é regravado a cada recomposição e pode entrar
   em laço (publicar o texto efetivo como `String`); e o campo precisa se atualizar também quando o resultado é igual ao último publicado.
   *Prova:* 23:59, digitar "1" e tocar + dá 02:59, sem aviso; 02:10, digitar "1" e tocar + mostra 02:10.
5. Frases novas `comp_primeiro_minuto_do_dia` e `comp_ultimo_minuto_do_dia`. Não usar a do registro ("use Do dia seguinte"): essa opção não existe aqui.
   A linha "Formato HH:mm" não muda, e o erro segue nela.
6. Mostrar o aviso com duração curta (4 s). *Prova:* captura em 00:00 e 23:59, Escuro 1 e Claro, 1,0× e 2,0×; teste de região viva.
7. **Sem fila.** `showSnackbar` enfileira: cinco toques dariam cinco avisos seguidos. Com o mesmo aviso na tela, ignorar o toque; com o outro, trocar na
   hora. Se a hora sair do limite (botão, "Agora" ou digitação), o aviso some. *Prova*, com relógio controlado: três toques mostram um aviso, que
   some e não volta; outro toque depois disso mostra de novo; − em 23:59 com aviso na tela apaga o aviso.
8. Espaço reservado. *Prova:* os limites do cartão são iguais antes, durante e depois do aviso; captura a 360dp na altura que sobra com o teclado, com
   aviso e Confirmar visíveis. Tocar no espaço vazio cancela, como tocar fora. *Prova:* teste.
9. Duração e min:seg já param nas pontas: sem aviso, sem apagar botão e sem espaço reservado. *Prova:* teste de que nada muda.

**Não entra:** mudar o cartão do registro, que segue apagando os botões nas pontas. A diferença foi aceita na escolha da B.
**Riscos:** período noturno e horários que cruzam a meia-noite perdem o atalho da volta; digitar continua funcionando. O + apagado ao abrir em 23:10 não
tem explicação na tela, por decisão.
**Tamanho:** cresce em relação ao plano anterior (regra de três resultados, aviso e dígito pendente), mas continua um PR só.
**Aparelho:** 23:57 e +5; 23:59 e + três vezes seguidas; 00:00 e −; 23:10 com foco na hora; tudo com o teclado aberto, a 360 x 640dp e fonte 2,0×.
TalkBack: o aviso é lido uma vez, e o botão apagado é lido como desativado.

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

**Tipo:** visual (o campo Detalhes só muda quando aparece), mais a regra do "Agora" (P5 e N1). **Objetivo:** mockup 1; decisões 1, 2, 3 e 11; P5 e N1.
`EditPontoScreen` não é tocada.

**Arquivos:** `P/components/EdicaoPontoModal.kt`, `P/components/EdicaoPontoSecoes.kt` (novo), `EdicaoPontoAlteracoes.kt`,
`TimePickerDialog.kt`, `SeletorTempoConteudo.kt`, `RegistrarComprovanteCard.kt`, `RegistrarPontoModal.kt` (só a N1), `relogio/CartaoHorarioPonto.kt`, `relogio/OutroDia.kt`, `strings_componentes.xml`;
`T/presentation/screen/home/captura/EdicaoPontoModalCapturaTest.kt` e `T/presentation/components/EdicaoPontoModalTest.kt` (novos).

1. Base: gravar na master `RegistrarPontoModalCapturaTest`, `RegistroPontoCapturaTest` e `ComprovanteRegistroCapturaTest`. A folha de registro **não pode
   mudar**; só muda o seletor aberto por ela em outro dia (N1).
2. `CartaoHorarioPonto`: aceitar `valorAnterior` (ponto de não salvo e "antes 08:02") e o texto do limite. O texto atual manda usar "Do dia
   seguinte", que não existe na edição: usar as frases do PR 5. Os botões seguem apagando nas pontas, como no registro. Os padrões mantêm o registro igual. *Prova:* capturas do registro iguais à base.
3. `RegistrarPhotoPickerCard`: hoje só aceita `Uri`. Aceitar também a foto gravada, mantendo a chave de cache por data do arquivo
   (`EdicaoPontoModal.kt:327-334`), para não mostrar foto antiga depois de girar. Os dois cartões ficam onde estão: já são visíveis no módulo.
4. Folha com cabeçalho fixo (`IconeEmCirculo(Editar)`, "Editar entrada" ou "Editar saída", data com o ano **sempre**, X) e rodapé com "Salvar".
   `diaPorExtenso` (`OutroDia.kt:44`) omite o ano corrente: criar variação. *Prova:* teste com ano corrente e passado.
5. Hora: − e +, −5 e +5 e toque para digitar. Reaproveitar `aplicarAjuste`.
   **"Agora" só em ponto de hoje (P5):** em outro dia ele **não aparece**, nem no cartão nem no seletor aberto por ele. Hoje é o dia **real** do ponto
   (`Ponto.dataReal`), não o dia de competência; a data atual entra por parâmetro, para o teste.
   - `CartaoHorarioPonto`: hoje, com `agoraDisponivel = false`, ele só desliga o botão e mostra a frase "Agora é de outro dia" (`:130, 136`). Criar
     `mostrarAgora: Boolean = true`; com `false`, somem o botão e a frase. O registro não passa nada e fica igual.
   - `TimePickerDialog`, só na entrada de hora (`:83`): criar `mostrarAgora: Boolean = true`. Passam valor `EdicaoPontoModal.kt:145`
     e `RegistrarPontoModal.kt:120`; os outros 23 pontos de uso não são editados. A entrada de duração, que tem Zerar, não muda.
   - **Registro (N1):** o seletor usa a mesma condição que já desliga o "Agora" do cartão, `state.dataHora.toLocalDate() == hoje`
     (`RegistrarPontoModal.kt:173`). Assim, com "Do dia seguinte" marcado e o dia real sendo hoje, ele aparece. O cartão não muda.
   - Sem o "Agora", −5 e +5 dividem a linha em duas metades. Essa variante não está no mockup: mostrar a captura ao dono no PR.
   - *Prova:* ponto de hoje mostra; ponto de ontem não mostra, no cartão e no seletor; ponto depois da meia-noite, com competência de ontem e dia real
     de hoje, mostra; seletor sem o parâmetro mostra. No registro: dia de hoje mostra; ontem não mostra no seletor e mantém a frase no
     cartão; ontem com "Do dia seguinte" marcado mostra. Capturas do registro e dos outros seletores iguais à base.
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
4. Mostrar o campo se o emprego habilita **ou** se já há texto da pessoa. Ponto que só tem a marca **não conta** como já tendo observação (P3, decidida
   em 01/01/2027): com a observação desligada no emprego, o campo segue escondido e a marca segue gravada. *Prova:* ligado ou desligado no emprego,
   cruzado com sem observação, só a marca, só texto, e texto com marca.
5. Campo escondido nunca apaga dado: o que existe segue no salvar. Em ponto só com a marca, a nova edição troca a marca antiga pela última.
   *Prova:* teste dos dois casos.

**Não entra:** limpar observações antigas em massa; elas se ajustam na próxima edição do ponto.
**Riscos:** apagar texto da pessoa. É o foco da revisão adversária. **Catracas:** textos de `HomeModaisPonto.kt` continua em 1: o começo
da marca (`[Editado: `) fica onde está e vai por parâmetro à função pura. Não usar `textoTecnico`, porque a pessoa lê a marca.
**Aparelho:** editar duas vezes, ver a observação e a Auditoria; desligar o campo no emprego e repetir.

## PR 10. Editar ponto: a leitura da foto preenche hora e NSR (C-139)

**Tipo:** comportamento que grava dado. **Objetivo:** decisão 6; P1, N2 e ponto da madrugada já marcado. A correção do ponto sem a marca é o PR 11.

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
7. **Data da foto e vários registros (P1, N2 e madrugada).** Hoje a edição usa o primeiro resultado (`:89`) e ignora a data. Seguir esta tabela, com a
   primeira linha que servir. Exemplo: jornada de 15/10, com entrada de manhã e saída à 00:30.

   | Foto lida | Exemplo | No PR 10 | Depois do PR 11 |
   | --- | --- | --- | --- |
   | Nada lido, ou sem hora e sem NSR | | Não preenche; aviso de falha (item 6) | Igual |
   | Vários registros | Dois comprovantes na imagem, mesmo que todos da data certa | Não preenche e avisa | Igual |
   | Data ilegível | Hora 00:30 lida, data não | **Preenche e pede para conferir** (N2) | Igual |
   | Data futura | Foto de amanhã | Não preenche e avisa | Igual |
   | Data igual ao dia real | Ponto de 15/10 com foto de 15/10; ou ponto marcado "do dia seguinte" (dia real 16/10) com foto de 16/10 | **Preenche** | Igual |
   | Dia seguinte ao dia real, ponto **sem** a marca | 00:30 gravado como 15/10, foto de 16/10 | Não preenche e avisa, como outra data | **Pergunta se é "do dia seguinte"**: sim corrige e preenche; não deixa como está e avisa |
   | Outra data | Foto de 14/10; ponto marcado com foto de 15/10 (dia da jornada) ou de 17/10 | Não preenche e avisa | Igual |

   Em todo caso que preenche valem o "antes X", o NSR só se o emprego usa e a trava de 5 minutos ao salvar.
   - **Reaproveitar `decidirDataComprovante`** (`D/usecase/ocr/DecidirDataComprovante.kt:14`), passando `ponto.dataReal` no lugar da competência. Ela já olha
     a data futura antes do dia seguinte. **Dois cuidados:** data nula devolve `SEGUE`, igual a data certa, então o aviso da N2 precisa olhar o nulo antes;
     e `DIA_SEGUINTE` só é o caso da madrugada quando `diasAposCompetencia == 0`. Em ponto já marcado, é outra data.
   - **Hora com data confirmada:** `dataHoraEditada` (`RegistroDataHora.kt:39`) devolve o ponto marcado para a véspera quando a hora nova passa de 12 horas da
     original. Com a data lida na foto, isso contraria a foto (00:30 corrigido para 13:00 iria para 15/10). Se a hora salva é a lida e a data conferiu,
     gravar dia real + hora lida. Hora digitada ou com data ilegível segue em `dataHoraEditada`. A trava e o nome da foto usam o mesmo valor.
     *Prova:* teste dos dois lados.
   - Estado próprio para o motivo (outra data, vários registros), separado de `ocrFalhou`. Frases em `strings`: "A foto é de outra data (dd/mm/aaaa). Hora
     e NSR não foram preenchidos." e "A foto tem mais de um registro. Hora e NSR não foram preenchidos."
   - Data futura usa a frase de outra data.
   - Data ilegível (N2): "Não deu para ler a data da foto. Confira se ela é deste ponto antes de salvar." A frase não diz que os dois campos foram
     preenchidos, porque a foto pode trazer só um. Aqui há marca de leitura em hora e NSR, e `dataAutoFilled` fica falso.
   - Cor de aviso, não de erro, e região viva. Sem "Dados extraídos com sucesso!" em nenhum deles; sem marcas de leitura nos que não preenchem.
   - A foto escolhida continua anexada, **inteira**: com vários registros, não trocar pela imagem recortada do primeiro (`:93-94`).
   - O aviso some ao trocar ou remover a foto. A pessoa pode digitar e salvar normalmente.
   - *Prova:* um teste por linha da tabela, inclusive os três exemplos do ponto marcado (foto do dia real, do dia da jornada e do dia depois); em todos os
     recusados, hora, NSR, `horaAutoFilled` e `nsrAutoFilled` ficam como estavam. Captura dos três avisos.

**Não entra:** corrigir o dia real (PR 11); C-81; validar CNPJ, nome e comprovante repetido na edição.
**Riscos:** hora errada gravada por leitura ruim ou, com a N2, por foto de outro dia com a data ilegível: por isso o aviso e o "antes X"; `horaConsiderada = hora` apaga a tolerância em toda edição (C-81).
Recomenda-se fazer a C-81 logo depois. **Aparelho:** ler foto real, conferir hora, NSR e "antes"; ler foto de outra data e conferir o aviso; forçar conflito de 5 minutos; conferir saldo do
dia, Auditoria e a marca de leitura; ponto "do dia seguinte" com a foto dele; repetir com fonte 2,0×.

## PR 11. Editar ponto: oferecer "do dia seguinte"

**Tipo:** comportamento que muda o dia real de um ponto e, com isso, o saldo. **Objetivo:** decisão da madrugada, ponto sem a marca. Correção C-139.

**Por que não cabe no PR 10:** os cálculos já aceitam ponto depois da meia-noite, mas a edição de hoje não prepara o dia para essa troca:
- **A ordem do dia muda.** Tudo ordena por `dataHora`. Gravado no próprio dia, o ponto da madrugada é o **primeiro**, e a janela abre como "Editar entrada".
  Corrigido, vira o último, e entrada e saída trocam de lugar nos outros.
- **A edição não recalcula o dia.** `salvarEdicaoModal` grava só o ponto, com `horaConsiderada = hora` (`HomeModaisPonto.kt:151-168`). O
  `RecalcularPontosDiaUseCase` é chamado ao registrar, excluir e restaurar, não ao editar. Sem ele, a tolerância da volta do almoço fica a da ordem errada.
  É o mesmo terreno da C-81, que é regra de cálculo.
- **A trava de 5 minutos não roda** se a hora não muda (`:112`), e aqui pode mudar só o dia.
- **A auditoria não mostra a troca.** `PontoRepositoryImpl.kt:43-54` guarda o dia da jornada e a hora, não o dia real.
- **A janela de pergunta é nova** e precisa de mockup.

**Antes do código:** spec curta aprovada, mockup da pergunta aprovado pelo dono (skill de desenho antes) e testes de regra escritos.

**O que reaproveitar, e o que não serve:**
- `montarDataHoraRegistro(ponto.data, horaLida, isDiaSeguinte = true)` (`RegistroDataHora.kt:14`) dá o novo dia real. `data` não muda.
- **`jornadaAposEdicao` não serve:** em ponto sem a marca ela leva a jornada junto para o dia seguinte. Só `EditPontoViewModel.kt:298` a usa.
- **`AvisoRegistro.DiaSeguinte` não serve como está:** as respostas dele só mexem no registro e já gravam (`HomeAvisoRegistro.kt:80-85`), e as opções falam
  em registrar. Criar um aviso próprio da edição no mesmo `AvisoRegistroDialog`.

**Arquivos:** `HomeModaisState.kt`, `LeituraNaEdicao.kt`, `HomeFotoOcrModais.kt`, `HomeModaisPonto.kt`, `HomeDialogs.kt`, `HomeAction.kt`,
`HomeDespachanteDeAcoes.kt`, `HomeViewModel.kt`, `AvisoRegistro.kt`, `AvisoRegistroDialog.kt`, `EdicaoPontoModal.kt`, `PontoRepositoryImpl.kt`; testes.

1. Testes de regra primeiro, com repositório em memória e os cálculos reais. Dia fictício: 08:00, 12:00, 13:10 e 00:30, intervalo mínimo de 60 minutos,
   tolerância de volta de 15 e saída ideal para o almoço às 12:00. Base: `RecalcularPontosDiaViradaMeiaNoiteTest`.

   | | Sem a marca (antes) | Corrigido (depois) |
   | --- | --- | --- |
   | Ordem | 00:30, 08:00, 12:00, 13:10 | 08:00, 12:00, 13:10, 00:30 do dia seguinte |
   | Turnos | 00:30 a 08:00 e 12:00 a 13:10 | 08:00 a 12:00 e 13:10 a 00:30 |
   | Intervalo | 4h (08:00 a 12:00) | 1h10, contado como 1h pela tolerância |
   | Trabalhado | 8h40 | 15h30 (15h20 sem a tolerância) |

   Conferir também saldo do dia, retido acima do limite diário, banco de horas e descanso até a jornada seguinte. São contas feitas à mão: se o código der
   outro valor, pare e entenda antes de mudar o teste. O "depois" tem de ser igual ao de registrar os mesmos quatro pontos já com a marca.
2. Pergunta quando `decidirDataComprovante` devolve `DIA_SEGUINTE` e `diasAposCompetencia == 0`: "A foto é de dd/mm, o dia seguinte ao deste ponto. Este
   ponto é do dia seguinte?". Fechar a pergunta vale como não. *Prova:* sim, não, fechar, e ponto já marcado, que não pergunta.
3. Com o sim, a correção fica no rascunho: a janela mostra hora, NSR e "do dia seguinte", com o "antes". **Nada é gravado até Salvar**; conta como
   alteração na saída. Se a foto for trocada ou removida, a correção da data sai junto. Mudar a hora à mão depois parte do ponto já corrigido, com
   `dataHoraEditada`. *Prova:* um teste por caso.
4. Sem hora legível e com o sim: corrige o dia, mantém a hora do ponto e preenche o NSR lido. *Prova:* teste.
5. Salvar: trava de 5 minutos quando muda a hora **ou o dia real**; nada gravado em conflito, nem a foto. *Prova:* mesma hora, com vizinho no dia seguinte.
6. Depois de gravar, chamar `RecalcularPontosDiaUseCase` para o dia da jornada, só neste caminho, e só então o registro da foto, a tela, o banco e o widget.
   Ele devolve erro sem lançar exceção: registrar no log, como em `RegistrarPontoUseCase.kt:197`. *Prova:* a tolerância da volta do almoço do item 1.
7. Auditoria: incluir o dia real no antes e depois. *Prova:* teste de que a troca aparece mesmo com a mesma hora. Conferir a tela de Auditoria.
8. Com o não: hora, NSR e dia ficam como estavam, com o aviso de outra data do PR 10; a foto continua anexada. *Prova:* teste.
9. Capturas da pergunta e da janela corrigida: Escuro 1 e Claro, 1,0×; Escuro 1 com 2,0×.

**Relação com a C-81:** independentes. Se a C-81 vier antes e já recalcular o dia na edição, o item 6 usa a mesma chamada.
**Não entra:** marcar ou desmarcar "do dia seguinte" à mão na edição; procurar pontos antigos sem a marca; C-143 (registro); mudar fórmula de cálculo.
**Riscos:** saldo de dia passado muda depois do sim, o que é o objetivo. Resumo semanal e alerta de jornada podem errar em turno que cruza a meia-noite: ver
seção 5 e conferir antes de começar.
**Aparelho, antes do merge:** com backup, criar o dia fictício com o último ponto sem a marca; anotar saldo, intervalo, ordem e banco; ler uma foto do dia
seguinte; responder não e conferir que nada mudou; repetir com o sim, salvar e comparar com a tabela; ver Histórico, Auditoria e widget; restaurar o backup.

---

## 4. Perguntas ao dono

**P1 a P5, N1 e N2: respondidas em 01/01/2027 (tarde).** As respostas estão na tabela de decisões da seção 1.

**Aberta:**

- **N3 (condição de merge do PR 5). O aviso com o teclado aberto pode ficar entre o cartão e o teclado?** O 2b foi desenhado sem teclado, e com a P4
  ele abre sempre. O PR 5 pode começar, mas **só é mesclado depois da resposta**, pedida com a captura em tela baixa na mão.
  - Entre o cartão e o teclado (Recomendada): segue o 2b e não cobre botão. Custo: em tela baixa, o meio da janela pode precisar rolar.
  - Sobre o título da janela: sobra mais espaço, mas difere do 2b e cobre o título por alguns segundos.

## 5. Achados fora do lote

Lidos no código, não reproduzidos e ainda **sem ID**. Não entram nos PRs sem pedido do dono.

- **Saldo de turno que cruza a meia-noite pode sair negativo em `CalcularSaldoDiaUseCase`.** Ele subtrai só as horas, sem a data (`:176`; intervalos em `:193` e
  `:210`): de 13:00 a 00:30 dá −12h30. É usado pelo saldo semanal do widget, pelo alerta de jornada e pela lista de empregos. O saldo do dia na Home usa outro
  cálculo. Vale para ponto já marcado "do dia seguinte", sem relação com a edição. **Decisão do dono (01/01/2027, tarde): vira a C-145, feita antes do PR 11**
  (teste que reproduz, spec curta por ser regra de cálculo, PR próprio, revisão adversária).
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
