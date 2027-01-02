# Telas de uso diário, lote 1: editar ponto, seletor de hora, localização, comprovante e excluir ponto

**Objetivo:** passar cinco superfícies de uso diário para o padrão visual do app e corrigir os defeitos já confirmados nelas, em PRs pequenos,
cada um deixando a master funcionando. São 11 PRs: o 11 foi separado do 10 por decisão do dono (01/01/2027, tarde), pelo motivo explicado nele.

**Base:** código lido na master `edff5df7` em 01/01/2027. Nada foi compilado nem executado para escrever este plano. As linhas citadas são
dessa versão: confira o trecho antes de editar.

**Desenhos aprovados:** ficam só na máquina do dono, fora do git, em `docs/mockups/uso_diario_1/` do checkout principal (`1_editar_ponto`,
`2_seletor_hora`, `3_localizacao`, `4_comprovante`, `5_excluir_ponto` e `INVENTARIO.md`). Do `2b_seletor_hora_limite` vale a
**alternativa B**, escolhida em 01/01/2027, **menos a posição do aviso**: a decisão de 01/01/2027 (noite) o põe sobre o título da janela, como na alternativa 1 do
`2d_aviso_limite_tela_baixa`. Os campos de duração com teto de até 1 hora seguem o `2c_duracao_com_teto`, com foco nos minutos. A seção 9 do `INVENTARIO.md`, que recomenda a A e
deixa a parada parcial em aberto, está superada.

Caminhos curtos: `P/` = `app/src/main/java/br/com/tlmacedo/meuponto/presentation/`; `D/` = `.../meuponto/domain/`; `T/` =
`app/src/test/java/br/com/tlmacedo/meuponto/`.

## 1. Visão geral

| PR | Conteúdo | Tipo | Depende de | Aparelho | Revisão |
| --- | --- | --- | --- | --- | --- |
| 1 | Excluir ponto grava o motivo digitado (C-138) | Comportamento, grava auditoria | nada | **Antes** do merge | Adversária |
| 2 | Excluir ponto e Localização no padrão | Visual; `ExclusaoModal` é compartilhado | 1 | Depois (rodada A) | Adversária |
| 3 | Seletor de hora: dividir os arquivos, sem mudar nada na tela | Refatoração, compartilhado | nada | Depois, junto do 4 (rodada A) | Adversária |
| 4 | Seletor de hora: novo visual, foco na primeira parte (nos minutos, em duração com teto de até 1 h), parada no limite do dia e botão sem efeito apagado | Visual e **comportamento**, compartilhado | 3 | Depois (rodada A) | Adversária |
| 5 | Seletor de hora: aviso passageiro em 00:00 e 23:59 | Comportamento, compartilhado | 4 (N3 respondida em 01/01/2027, à noite) | Depois (rodada B) | Adversária |
| 6 | Comprovante no padrão | Visual, compartilhado | nada | Depois, no teste do 7 | Adversária |
| 7 | Comprovante: "Sair sem salvar?" e aviso de falha (C-140, C-147) | Comportamento, grava foto | 6 | **Antes** do merge | Adversária |
| 8 | Editar ponto no padrão, com "Agora" só em ponto de hoje (e, no registro, no seletor de hora) | Visual e regra do "Agora" | 4 | Depois, no teste do 9 | Adversária |
| 9 | Editar ponto: observação conforme o emprego e só a última marca (C-141) | Comportamento, grava dado | 8 | **Antes** do merge | Adversária |
| 10 | Editar ponto: a leitura da foto preenche hora e NSR (C-139) | Comportamento, grava dado | 7 (estado dos modais) e 8. O 9 não é obrigatório: só evita conflito de edição no mesmo modal | **Antes** do merge | Adversária |
| 11 | Editar ponto: oferecer "do dia seguinte" quando a foto é do dia seguinte | Comportamento, muda o dia real e o saldo | **C-145 mesclada**, 10 e spec própria aprovada | **Antes** do merge | Adversária |

### Dependências e ordem

```
1 → 2
3 → 4 → 8 → 10 → 11 (o 9 sai do 8 e pode vir antes ou depois do 10)
    4 → 5
6 → 7 → 10
C-145 → 11
```

- **A N3 foi respondida em 01/01/2027, à noite, e não segura mais o PR 5.** O PR 8 não depende do 5: as duas frases do limite são criadas por quem chegar primeiro, e o outro reaproveita.
- **Ordem recomendada:** 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, C-145, 11.
- **Risco de conflito:** `SeletorTempoConteudo.kt` e `TimePickerDialog.kt` são editados pelos PRs 3, 4, 5 e 8: não fazer dois deles ao mesmo tempo. Se o
  5 ficar aberto enquanto o 8 é mesclado, refazer o 5 sobre a master e regravar as capturas. Mesmo cuidado com `HomeModaisPonto.kt` e `HomeDialogs.kt`
  nos PRs 1, 7, 8, 9 e 10.

**Onde cada decisão do dono entra:** 1, 2 e 3 no PR 8; 4 e 5 no PR 9; 6 no PR 10; 7 no PR 1; 8 no PR 4 (parar) e no PR 5 (avisar); 9 e 10 no PR 4; 11 nos
PRs 2, 6 e 8; 12 no PR 2; 13 e 14 no PR 7; 15 em todos.

**Decisões 9 e 11 não se contradizem.** A 11 ("só o X") vale onde já há X e a saída não tem outro botão: editar, localização e comprovante. Ali sai o
"Cancelar" ou "Fechar". No seletor vale a 9, que copia a moldura do calendário: o rodapé tem Cancelar e Confirmar, e sai o X, que repetia o Cancelar. Nos dois
casos sobra **um** botão de saída.

### Mudança de comportamento a validar no aparelho: foco na primeira parte, com uma exceção

O seletor passa a abrir com foco na **primeira parte** nos três modos, e − e + andam uma unidade dela: **1 hora** em hora e em duração, 1 minuto em
minutos:segundos. Hoje, ao abrir, andam 1 minuto (ou 1 segundo). É decisão do dono, avisado da consequência. Atinge os 25 pontos de uso; é o primeiro item da
rodada A.

**Exceção, decidida em 01/01/2027 (noite): "Nos minutos, só com teto de até 1 h".** Os campos de **duração** cujo teto é de até 1 hora abrem com foco nos **minutos**, e − e + andam 1 minuto.
Ela substitui, só nesses campos, a decisão da tarde ("Vale também para duração e minutos:segundos: abre com foco na primeira parte"). Todos os outros continuam na primeira
parte. A lista dos campos está no PR 4.

### Decisões do dono em 01/01/2027 (tarde; as três últimas linhas, à noite)

| Pergunta | Decisão | PR |
| --- | --- | --- |
| P1 | Foto de outra data ou com vários registros, na edição: não preencher, e avisar na janela por que a leitura não foi usada | 10 |
| P2 (mockup 2b) | Alternativa B: em 00:00 e 23:59 os botões continuam acesos, e o toque sem efeito mostra "Primeiro minuto do dia" ou "Último minuto do dia" por alguns segundos. A recomendada era a A. A posição do aviso no 2b foi trocada pela N3, abaixo | 5 |
| Parada parcial | Quando + ou − para antes do limite do dia por causa da parte em foco: só apagar o botão, sem frase | 4 |
| −5 e +5 no limite do dia | Também mostram o aviso passageiro, igual ao − e ao + | 5 |
| P3 | Ponto que só tem "[Editado: motivo]" não conta como já tendo observação. A marca segue gravada | 9 |
| P4 | O seletor abre com foco na hora (nos minutos, nos campos de duração com teto de até 1 h) e teclado numérico. Conferir no aparelho em tela baixa | 4 |
| Foco na primeira parte em tudo | Vale também para duração e minutos:segundos: abre com foco na primeira parte, e − e + andam uma unidade dela (1 hora em hora e em duração). Decidido com a consequência avisada. **Substituída em parte à noite:** ver "Foco com teto de até 1 h" | 4 |
| P5 | "Agora" só aparece em ponto de hoje. Nas outras telas que usam o seletor ele continua, menos no registro de outro dia (N1) | 8 |
| N1 | No registro de ponto de outro dia, esconder "Agora" também no seletor de hora. O cartão do registro fica como está, com a frase que ensina a marcar "Do dia seguinte" | 8 |
| N2 | Na edição, foto com hora lida e data ilegível: preencher hora e NSR e pedir para conferir, avisando que a data não foi lida. A recomendada era não preencher. A trava de 5 minutos e o "antes X" continuam | 10 |
| Madrugada, ponto sem a marca | Foto do dia seguinte ao dia real do ponto: a janela avisa e pergunta se ele é "do dia seguinte". Com o sim, corrige o dia real, mantém o dia da jornada e preenche hora e NSR. Com o não, não preenche e avisa. O dono pediu no PR 10 e depois aceitou separar no 11 (01/01/2027, tarde), pelo motivo escrito nele. Até o PR 11, esse caso só avisa | 11 |
| Foco com teto de até 1 h (mockup 2c) | **"Nos minutos, só com teto de até 1 h".** Exceção a "Foco na primeira parte em tudo", restrita à duração com teto de até 1 hora. Sobra o caso 1:00: − e + apagados, e só −5 e Zerar reduzem | 4 |
| N3 (mockup 2d) | **"Sobre o título da janela"**, em todas as telas, não só nas baixas. O título fica coberto por cerca de 4 segundos. Substitui a posição do 2b, entre o cartão e o teclado | 5 |
| T1 da restauração (C-122, outra frente) | **"Aceitar que role".** Não é deste lote: está na spec da C-122, P36 | PR 4 da C-122 |

**Leitura do plano, não decisão do dono:** num ponto já marcado "do dia seguinte", a foto é comparada com o dia **real** da batida, e a foto desse dia
preenche. É consequência da P1 ("foto de outra data") aplicada ao dia real (PR 10).

**Banco de dados: sem migração.** As colunas usadas já existem: `observacao`, `endereco`, `fotoOrigem`, `nsrAutoFilled` e `horaAutoFilled` em
`PontoEntity.kt:83-98`, e `motivo` em `AuditLogEntity.kt:41`. Se um PR precisar mudar entidade, pare e volte ao planejamento.

**Modelos:** Opus implementa e corrige; Sonnet faz inventários e conferências; Haiku testa no aparelho. O revisor é o Codex. Com ele no limite
de uso, a revisão é do Sonnet, com o mesmo ciclo, e isso fica registrado no PR.

## 2. Regras que valem para todo PR

1. **Sem texto fixo (C-88).** Frase de tela vai para `res/values/strings*.xml`. Não criar `values-en` neste lote (decisão 15: o inglês vem no fim; ver a seção 6).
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
| `P/components/TimePickerDialog.kt` | 748 | sim | PR 3 divide em quatro (contas no PR 3) |
| `P/components/input/TimeCompactField.kt` | 636 | sim | PR 3 divide em dois: cerca de 440 e 175 |
| `P/components/EdicaoPontoModal.kt` | 590 | sim | PR 8 separa as seções |
| `P/components/FotoPontoModal.kt` | 523 | sim | PR 6 separa as peças |
| `P/screen/home/HomeUiState.kt` | 864 | sim, não pode crescer | PR 7 tira os estados dos modais |
| `P/screen/home/HomeFotoOcrModais.kt` | 372 | não | PR 10 põe a regra em arquivo próprio |
| `P/screen/home/HomeModaisPonto.kt` | 352 | não | cabe |
| `P/screen/home/HomeDialogs.kt` | 275 | não | cabe |
| `P/screen/ausencias/list/AusenciasScreen.kt` | 464 | não | PR 7 mexe nele e só há 36 linhas de folga: tirar antes o bloco do comprovante (`:148-160`) para `AusenciasComprovante.kt`, na mesma pasta |
| `P/components/campos/CamposQueAbrem.kt` | 363 | não | PR 4 acrescenta a faixa; cabe |
| `P/components/LocalizacaoModal.kt`, `ExcluirPontoDialog.kt` | 288 e 180 | não | cabem |

## 3. Teste no aparelho (Haiku)

**Antes do merge, com o APK da branch (gravam dados): PRs 1, 7, 9, 10 e 11.** Sem aparelho, o PR fica aberto, salvo decisão do dono. **Depois do merge, em
rodada de acompanhamento: PRs 2, 3, 4, 5, 6 e 8.** Aparelho indisponível não segura o merge deles: registre a pendência com data.

| Quando | O que se testa |
| --- | --- |
| Antes do merge do 1 | Motivo digitado na Auditoria e restauração pela Lixeira |
| Rodada A, logo depois do merge do 4 (**não espera o 5**) | PR 2 (localização com e sem endereço, abrir o mapa, excluir com teclado); PRs 3 e 4: foco (inclusive nos minutos, com teto de até 1 h), teclado, − e + em hora, duração e min:seg, tetos |
| Rodada B, depois do merge do 5 | Só o aviso passageiro, sobre o título |
| Antes do merge do 7 | PR 7, mais o 6 (zoom, pinça, giro) |
| Antes do merge do 9 | PR 9, mais o 8 (folha, formas de sair, "Agora") |
| Antes do merge do 10 | PR 10 |
| Antes do merge do 11 | O que a spec definir, com o mínimo escrito no PR 11 |

Roteiro comum:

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
**Aparelho, antes do merge:** excluir um ponto de teste, conferir o motivo na Auditoria e restaurar pela Lixeira.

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
**Aparelho:** rodada A, depois do merge.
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

**Como trocar: de uma vez, por dentro.** As duas entradas públicas mantêm nome e parâmetros atuais, e só o conteúdo muda. O PR 4 acrescenta
parâmetros **opcionais** de faixa e edita só os campos de duração com teto próprio (tabela no PR 4); os outros chamadores não são tocados. Um
componente novo ao lado, com migração tela a tela, deixaria dois visuais no app por semanas e exigiria tocar as telas. Se der problema, basta
reverter o PR 4; a divisão do PR 3 fica.

**Tarefas:**
1. Base: teste de composição novo, `T/presentation/components/SeletorTempoInteracaoTest.kt`, com o comportamento atual: digitar `0830`; dígito único
   seguido de Confirmar; +/− com foco na hora, no minuto e sem foco; Zerar; limite de 4h59; Cancelar. Cada caso **define o foco antes de agir**
   (o "sem foco" limpa o foco de propósito), porque o PR 4 muda o foco inicial. Assim o teste passa antes e depois deste PR. No PR 4 só podem mudar os
   casos de volta no dia e de botão sem efeito.
2. Dividir `TimePickerDialog.kt` (748 linhas) em quatro, no mesmo pacote. Um arquivo só para conteúdo e botões nasceria com 437 linhas mais cerca de 50
   de imports, e os PRs 4, 5 e 8 ainda acrescentam. O que é `private` e passa a ser usado de outro arquivo vira `internal`.

   | Arquivo | Trecho de hoje | Linhas, com imports (estimativa) |
   | --- | --- | --- |
   | `SeletorTempoRegras.kt` | tipos `:57-71` e regras `:583-748` | 190 |
   | `SeletorTempoConteudo.kt` | miolo de `:145-433` | 310 |
   | `SeletorTempoBotoes.kt` | `:435-581` | 185 |
   | `TimePickerDialog.kt` | as duas entradas `:73-143` e a casca do `Dialog` | 130 |

   *Prova:* `TimePickerDialogTest` sem alteração e `tools/check_tamanho_arquivos.sh`.
3. Reserva para os próximos: no PR 4 o rodapé e a linha de ajuste rápido ficam em `SeletorTempoBotoes.kt`; no PR 5 o aviso nasce em `SeletorTempoAviso.kt`. Se
   `SeletorTempoConteudo.kt` passar de 400 linhas, dividir no próprio PR.
4. Mover as regras de `TimeCompactField.kt:468-636` para `P/components/input/TimeCompactFieldRegras.kt`, mesmo pacote. *Prova:*
   `TimeCompactFieldTest`.
5. A entrada de `TimeCompactField` com `LocalTime` (`:241`) não tem chamador: apagar.
6. Catracas: os dois saem da lista de tamanho. Cada raio fixo muda de arquivo junto com o código; o total não pode subir.

**Não entra:** mudança visual ou de regra. **Riscos:** baixo; preserve os comentários sobre o dígito pendente (`TimePickerDialog.kt:167-182`).
**Aparelho:** rodada A, junto do PR 4.

## PR 4. Seletor de hora: novo visual, foco e botão sem efeito apagado

**Tipo:** visual e **comportamento**, em componente compartilhado. **Objetivo:** mockup 2; decisões 8 (parar em 00:00 e 23:59), 9 e 10; P4, foco na primeira
parte com a exceção do teto de até 1 hora (mockup 2c) e parada parcial. Fazer em dois commits: visual; foco e regra dos botões.

**Arquivos:** `P/components/TimePickerDialog.kt`, `SeletorTempoConteudo.kt`, `SeletorTempoBotoes.kt`, `SeletorTempoRegras.kt`, `input/TimeCompactField.kt`,
`campos/CamposQueAbrem.kt`, `strings_componentes.xml`; para a faixa, `EditarVersaoSecaoJornada.kt`, `JornadaScreen.kt` e `AusenciaFormSecoes.kt`.
Testes em `T/presentation/components/`: `SeletorTempoCapturaTest`, `SeletorTempoFocoTest` e `SeletorTempoRegrasTest` (novos); `TimePickerDialogTest` e
`SeletorTempoInteracaoTest`; `campos/CamposInteracaoTest`.

### Visual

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

### Foco ao abrir

6. Abre com foco na **primeira parte** (hora; horas da duração; minutos do min:seg), conteúdo selecionado e teclado numérico. **Exceção:** duração com teto de até 1 hora abre
   com foco nos **minutos** (decisão de 01/01/2027, noite; substitui a da tarde só nesses campos).
   - **Regra da exceção:** modo duração e máximo da faixa (item 10) menor ou igual a 60 minutos, lido ao abrir. Usar o máximo da faixa, **não** `maxHoras`: com `maxHoras = 1` o
     seletor de hoje aceita 1:59, e um teto de 15 min também dá `maxHoras = 1` (`EditarVersaoSecaoJornada.kt:204`). Sem faixa passada, não há exceção. Função pura em `SeletorTempoRegras.kt`.
   - Min:seg fica fora: a primeira parte dele já são os minutos, e nada muda.
   - Os `FocusRequester` são privados em `TimeCompactField.kt:108-109`: criar um parâmetro opcional que diga a parte a focar ao abrir (nenhuma, primeira ou segunda; o padrão é nenhuma), ligado pelo seletor.
   - Pedir o foco uma vez por abertura. Ao girar o aparelho, voltar à parte que estava em foco. **Cuidado:** um evento inicial "sem foco" pode
     zerar `campoTempoFocado` (`TimePickerDialog.kt:303`) antes da leitura; guardar a parte antes.
   - **Consequência aceita pelo dono:** logo ao abrir, − e + andam 1 hora em hora e em duração (1 minuto em min:seg e, pela exceção, em duração com teto
     de até 1 hora). Para andar na outra parte, a pessoa toca nela. −5 e +5 seguem andando 5 minutos (ou segundos), sem depender do foco.
   - *Prova* (`SeletorTempoFocoTest`): hora 08:05 e + dá 09:05; duração 1:30, sem teto próprio, e + dá 2:30; min:seg 52:30 e + dá 53:30; tocar na segunda parte e + anda 1 nela,
     nos três modos; digitar `0930` logo ao abrir dá 09:30; recriar a tela com foco na segunda parte a mantém. O teclado subir só se prova no aparelho.
   - *Prova da exceção* (`SeletorTempoFocoTest`): com tetos de 30, 40 e 60 min, 0:15 e + dá 0:16, e − dá 0:14; com teto de 61 min, de 2h e sem faixa, o foco abre nas horas; min:seg com
     teto de 60 min abre nos minutos, como antes; tocar nas horas muda o foco; com teto de 60 min, recriar a tela com foco nas horas o mantém, sem voltar aos minutos; turno máximo
     abre nos minutos com carga de 1h e nas horas com carga de 1h01.

### Regra dos botões: toque que não muda o valor = botão apagado

Vale **inteira** já neste PR, para −, +, −5 e +5, nos três modos, e para Zerar. Assim a master nunca fica com botão aceso que não faz nada. "Agora" fica sempre aceso.

**Estado provisório, declarado:** entre este PR e o PR 5, em 00:00 e 23:59 o botão fica **apagado, sem aviso**. É a alternativa A do mockup 2b, que o dono
**não** escolheu; ele escolheu a B (aceso, com aviso passageiro), que chega no PR 5. O provisório dura até o merge do PR 5, que não espera mais a N3. Na rodada A, o esperado
nesses dois horários é botão apagado e nenhum aviso.

7. **Hora para no limite do dia.** Hoje −5, +5 e os botões sem foco dão a volta (`TimePickerDialog.kt:644-654, 684`): limitar a conta entre 0 e 1439 minutos.
   23:57 com +5 vai a 23:59. *Prova:* trocar, em `TimePickerDialogTest`, `ajustarHoraPorMinuto faz virada circular de dia` por: 00:00 −1 = 00:00;
   23:59 +1 = 23:59; 23:57 +5 = 23:59; 00:03 −5 = 00:00.
8. Função pura em `SeletorTempoRegras.kt`: recebe modo, valor, foco, faixa e botão; devolve o novo valor e um de três resultados: **anda**, **limite do dia** (só
   no modo hora) ou **parada**. Neste PR, limite do dia e parada apagam o botão. O PR 5 só troca o limite do dia por aceso com aviso. Alvo de 48dp também
   apagado, lido como desativado. *Prova:* `SeletorTempoRegrasTest`.
9. **Dígito pendente:** enquanto a pessoa digita a hora, o texto publicado ainda é o antigo (`devePublicarTempoCompacto`). Os botões usam o valor efetivo, o mesmo
   do Confirmar; se estiver incompleto, vale o último publicado. **Dois cuidados:** não ler `obterValorEfetivo` na composição, porque ele é regravado a cada
   recomposição e pode entrar em laço (publicar o texto efetivo como `String`); e o campo precisa se atualizar também quando o resultado é igual ao último
   publicado. *Prova* (`SeletorTempoInteracaoTest`): 23:59, digitar "1" e tocar + dá 02:59; 02:10, digitar "1" e tocar + mostra 02:10.

Hora, neste PR (o PR 5 troca só as células "limite do dia"):

| Hora e foco | − | + | −5 | +5 |
| --- | --- | --- | --- | --- |
| 00:00, foco na hora | apagado, limite do dia | 01:00 | apagado, limite do dia | 00:05 |
| 00:00, foco no minuto | apagado, limite do dia | 00:01 | apagado, limite do dia | 00:05 |
| 23:59, foco na hora | 22:59 | apagado, limite do dia | 23:54 | apagado, limite do dia |
| 23:59, foco no minuto | 23:58 | apagado, limite do dia | 23:54 | apagado, limite do dia |
| 23:10, foco na hora | 22:10 | apagado, parada | 23:05 | 23:15 |
| 00:30, foco na hora | apagado, parada | 01:30 | 00:25 | 00:35 |
| 08:59, foco no minuto | 08:58 | apagado, parada | 08:54 | 09:04 |
| 08:00, foco no minuto | apagado, parada | 08:01 | 07:55 | 08:05 |
| 23:57, qualquer foco | anda na parte em foco | na hora: apagado, parada; no minuto: 23:58 | 23:52 | 23:59 |
| 00:03, qualquer foco | na hora: apagado, parada; no minuto: 00:02 | anda na parte em foco | 00:00 | 00:08 |
| Sem foco, fora das pontas | 1 minuto | 1 minuto | 5 minutos | 5 minutos |
| Sem foco, 00:00 ou 23:59 | em 00:00 apagado, limite do dia | em 23:59 apagado, limite do dia | em 00:00 apagado, limite do dia | em 23:59 apagado, limite do dia |

O limite do dia é testado **antes** da parada: em 23:59 com foco na hora, o + também está preso pela parte, mas o resultado é "limite do dia".

### Duração com teto: nada é cortado nem recusado em silêncio

Hoje o seletor só conhece `maxHoras` e aceita até `maxHoras:59`. Com teto de 30 minutos ele aceita 1:59, e o `coerceIn` do chamador grava 30 sem dizer nada. Com − e
+ andando 1 hora, isso passaria a acontecer no primeiro toque.

10. **Faixa real no seletor:** parâmetros opcionais de mínimo e máximo na entrada de duração e em `CampoDuracao` e `CampoDuracaoSegundos`. Sem eles, vale o de
    hoje (0 a `maxHoras:59`). Os dois campos com teto próprio e os dois da ausência passam a faixa; `CampoDuracaoSegundos` passa de 1 a `maximoSegundos`.
11. **− e +:** se o passo inteiro sair da faixa, o botão fica apagado; não há corte. **−5 e +5:** andam até a ponta da faixa, à vista da pessoa, e apagam quando já
    estão nela, como em 23:57 (leitura do plano). **Zerar:** apagado em 0:00 e quando a faixa não aceita zero.
12. **Digitação fora da faixa** (0:50 com teto de 30 minutos): a linha de ajuda vira erro com a faixa ("Use de 0min a 30min", frase nova) e Confirmar fica
    apagado. É o mecanismo que já existe (`valorValido` e `errorText`, `TimePickerDialog.kt:191-196`).
    **O campo também corta sozinho, e isso tem de sair quando há faixa** (achado da revisão, lido no código): ele limita a hora digitada a `maxHoras`
    (`TimeCompactField.kt:468-545`) e o `confirmar()` envia o valor já cortado, sem revalidar (`TimePickerDialog.kt:185-190`, `TimeCompactField.kt:154-158`).
    Com teto de 30 ou 40 min, digitar "30" vira "03", o foco pula para o minuto, nada é publicado (`:592-623`), não aparece erro, Confirmar fica aceso e o
    chamador grava o teto. Com teto de 12h, digitar "15" vira 12 sem aviso. **Regra deste PR:** com faixa, o campo não corta a hora digitada; o valor
    **efetivo** (o mesmo do Confirmar) é validado contra a faixa a cada mudança, mostra o erro e apaga o Confirmar. Só quando esses caminhos estiverem cobertos
    pelos testes abaixo o `coerceIn` do chamador passa a ser só proteção.
    *Prova* (`SeletorTempoFaixaTest`, novo): teto de 30 min, com o foco posto nas horas antes de digitar (esses campos agora abrem nos minutos), digitar "30": erro à vista, Confirmar apagado, nada gravado; digitar `0030`: aceito;
    teto de 12h, digitar "15": erro, sem troca silenciosa para 12; teto de 40 min, digitar "0050": erro.
    **Com a exceção do foco, o teto de até 1 hora abre nos minutos, e a digitação ao abrir muda** (leitura do código, não decisão do dono): o segmento dos minutos aceita 2 dígitos e não tem
    o atalho de quatro, que só existe no das horas (`TimeCompactField.kt:191, 217`). Digitar "30" logo ao abrir passa a dar 0:30, direto. Mas `0030` logo ao abrir fica em 00 minutos, e não
    em 30: para digitar os quatro dígitos, a pessoa toca antes nas horas. **A confirmar na implementação:** se isso se repete no teste de composição. Se sim, mostrar ao dono no PR, sem
    criar atalho novo por conta própria.
    *Prova da exceção* (`SeletorTempoFaixaTest`): teto de 30 min, digitar "30" logo ao abrir: 0:30 aceito; "50": erro à vista, Confirmar apagado; teto de 40 min, "50": erro; teto de 60 min,
    em 1:00, digitar "30": 1:30, erro. Os casos da *Prova* acima com teto de 30 e 40 min **põem o foco nas horas antes de digitar**; o de 12h continua ao abrir.
13. **Valor já fora da faixa ao abrir** (ex.: turno máximo maior que a carga, depois de baixar a carga): abre com o erro à vista; o botão que aproxima da faixa
    fica aceso, e o que afasta, apagado. **Cuidado** (achado da revisão): hoje `formatarDuracaoDigitada` já abre o valor cortado (turno máximo de 6h com carga de 4h
    abre como 04:00, sem erro). Com faixa, abrir com o valor gravado, sem corte. *Prova* (`SeletorTempoFaixaTest`): turno máximo 6h com carga 4h abre mostrando 06:00
    e o erro. **Com teto de até 1 hora** (turno máximo de 6h com carga de 1h), o foco abre nos minutos, e em 06:00 o − fica apagado, porque os minutos já estão em 00; −5 e Zerar seguem acesos e
    aproximam. É leitura do plano: a decisão do dono não fala desse caso. Incluir no mesmo teste.

**Todos os chamadores de duração** (caminhos a partir de `P/screen/`, salvo indicação):

| Arquivo:linha | Campo e faixa | Hoje, fora da faixa | Depois do PR 4 |
| --- | --- | --- | --- |
| `settings/versoes/EditarVersaoSecaoJornada.kt:55` e `:105` | Carga diária e jornada máxima: 15 min a 12h | Corte em silêncio em `:200`: 12:59 vira 12:00, e 0:00 vira 15 min | Passa a faixa: botão apagado, erro ao digitar, Zerar apagado |
| idem `:73` | Intervalo de almoço: 15 min a 2h | Corte em silêncio | Igual à linha de cima |
| idem `:120` | Interjornada: 0 a 12h | Corte em silêncio acima de 12h | Botão apagado e erro ao digitar |
| idem `:63` | Acréscimo de dias ponte: 0 a 60 min | Corte em silêncio (1:59 vira 1:00) | **Abre nos minutos.** − e + andam 1 minuto; em 1:00 os dois apagam |
| idem `:80` | Intervalo de descanso: 0 a 30 min | Corte em silêncio (1:59 vira 0:30) | **Abre nos minutos.** − apaga em 0:00 e + em 0:30 |
| idem `:87` | Tolerância no retorno: 0 a 40 min | Corte em silêncio (1:59 vira 0:40) | **Abre nos minutos.** − apaga em 0:00 e + em 0:40 |
| idem `:128` | Turno máximo: 0 à carga diária (teto que muda) | Corte em silêncio | Faixa com o teto do momento; ver o item 13. **Abre nos minutos só se a carga for de até 1 hora** |
| `settings/jornada/JornadaScreen.kt:139, 148, 157` | 0 a 24h, 0 a 4h e 0 a 60 min | Recusa **com aviso**: não salva e mostra erro no campo (`:219-230`) | Barrado já no seletor; o erro do campo fica como proteção. **O de 60 min (`:157`) abre nos minutos**; os de 24h e 4h, nas horas |
| `ausencias/form/AusenciaFormSecoes.kt:181` | Declarado ou abono: 1 min a 12h | Corte em silêncio (`:184`), inclusive 0:00 vira 1 min | Passa a faixa: botão apagado, erro ao digitar, Zerar apagado |
| idem `:198` | Abonado: 0 a 12h | Corte em silêncio (`:201`); acima do declarado, erro no campo (`:206`) | Passa a faixa; o erro do declarado continua no campo |
| `settings/versoes/EditarVersaoSecaoExtras.kt:82` | Hora noturna: 1 s a 60 min | Aceita 60:59 e 0:00, **com erro** no campo (`EditarVersaoUiState.kt:198-199`) | Barrado já no seletor; o erro do campo fica. Foco nos minutos, que já são a primeira parte: não é a exceção |
| `settings/empregos/ajustes/AjusteSaldoEmpregoScreen.kt:284` e `home/HomeEventosSaldo.kt:94` | 0 a 4h59 | Igual ao limite do seletor: nada é cortado | Botão apagado nas pontas; chamador não muda |
| `settings/versoes/EditarVersaoSecoesSaldo.kt:177`, `settings/empregos/ciclos/NovoEventoSaldoDialog.kt:181`, `home/HomeEventosSaldo.kt:149` e `settings/backup/importacao/ImportarResolucaoSheet.kt:265` | 0 a 999h59 | Igual ao limite do seletor | Botão apagado nas pontas; chamador não muda |

**Mostrado ao dono antes do merge: cumprido em 01/01/2027, à noite** (mockup 2c, em HTML). Com foco nas horas, − e + ficariam apagados em quase todo valor desses campos. O texto anterior deste plano
dizia que o dono "manteve o foco na primeira parte" e que a captura decidiria; a decisão da noite, **"Nos minutos, só com teto de até 1 h"**, substitui isso.

**Quem cai na exceção** (teto efetivo de até 60 min, conferido no código da master `fbef1d43`; caminhos a partir de `P/screen/settings/`):

| Campo | Arquivo:linha | Teto |
| --- | --- | --- |
| Acréscimo de dias ponte | `versoes/EditarVersaoSecaoJornada.kt:63` (`maximo` em `:67`) | 60 min |
| Intervalo mínimo de descanso | idem `:80` (`:84`) | 30 min |
| Tolerância no retorno do almoço | idem `:87` (`:91`) | 40 min |
| Tolerância geral | `jornada/JornadaScreen.kt:157` (`maximoMin` em `:159`) | 60 min |
| Turno máximo | `versoes/EditarVersaoSecaoJornada.kt:128` (`:132`) | A carga diária, de 15 min a 12h: **só** quando ela for de até 1 hora |

Nenhum outro campo de duração tem teto de até 1 hora. O mínimo dos cinco é 0. O campo "Abonado" da ausência (`AusenciaFormSecoes.kt:198-206`) fica fora: o limite dele acompanha o declarado por erro no campo, e o teto do seletor continua em 12 h, então ele abre nas horas.

**Botões com foco nos minutos:**

| Valor e teto | − | + | −5 | +5 | Zerar |
| --- | --- | --- | --- | --- | --- |
| 0:00, qualquer teto | apagado | 0:01 | apagado | 0:05 | apagado |
| 0:15, teto de 30 | 0:14 | 0:16 | 0:10 | 0:20 | 0:00 |
| 0:30, teto de 30 | 0:29 | apagado | 0:25 | apagado | 0:00 |
| 0:59, teto de 60 | 0:58 | apagado, parada: os minutos vão só até 59 | 0:54 | 1:00 | 0:00 |
| **1:00, teto de 60** | **apagado, parada: os minutos já estão em 00** | **apagado, teto** | 0:55 | apagado | 0:00 |

**O caso 1:00 foi aceito na decisão:** − e + ficam apagados, e dos botões só −5 e Zerar reduzem. Não criar passagem de 1:00 para 0:59 pelo −. A linha de 0:59 é leitura da
mesma regra, não dita pelo dono.

14. *Prova* em `SeletorTempoRegrasTest` (JVM), com estes nomes:
    - `hora com foco na hora anda uma hora e apaga nas pontas`; `hora com foco no minuto anda um minuto e apaga em 00 e 59`; `hora sem foco anda um minuto e para
      no limite do dia`; `hora cinco minutos ignora o foco e para no limite do dia`; e a tabela acima, uma linha por caso.
    - `duracao com foco na hora anda uma hora`; `duracao com foco no minuto anda um minuto`; `duracao sem foco anda um minuto`.
    - `duracao com teto de 30, 40 e 60 minutos apaga o que passa do teto`; `duracao com minimo de 15 minutos apaga o que desce do minimo e o zerar`; `duracao cinco
      minutos anda ate a ponta da faixa e apaga nela`; `duracao de 4h59 e de 999h59 apaga nas pontas`; `duracao fora da faixa so acende o botao que aproxima`.
    - `duracao com teto de ate uma hora comeca nos minutos e com teto maior comeca nas horas`; `duracao em 1h com teto de 60 minutos e foco no minuto so reduz por menos cinco e zerar`;
      `duracao em 59 minutos com teto de 60 chega a 1h por mais cinco`; e a tabela da exceção acima, uma linha por caso.
    - `min seg com foco no minuto anda um minuto`; `min seg com foco no segundo anda um segundo`; `min seg com teto de 60 minutos apaga em 60 00`.

    Em `SeletorTempoInteracaoTest`: duração com teto de 60 min, ao abrir em 0:30, + dá 0:31 sem tocar em nada; em 1:00, − e + estão desativados, −5 dá 0:55 e, dali, − dá 0:54; Zerar em 1:00 dá
    0:00. Os casos do PR 3, que definem o foco antes de agir, não mudam por causa da exceção.
    Em `CamposInteracaoTest`: digitar 0:50 com teto de 30 minutos (abre nos minutos: "50") mostra a faixa, deixa Confirmar apagado e não chama o retorno.
15. Capturas: hora, duração de 3 dígitos, min:seg, com foco, com erro de faixa, teto de 30 minutos ao abrir (foco nos minutos, − e + acesos em 0:15), teto de 60 minutos em 1:00 e 23:59. Regravar as que mostrem o seletor, se houver. As
    dos campos fechados não podem mudar.

**Não entra:** aviso passageiro (PR 5); redesenhar o onboarding, que só recebe o seletor novo.
**Riscos:** muda em 25 pontos de uma vez. O teclado sobe em toda abertura, e a altura com ele aberto só foi desenhada no mockup 2d, com teclado suposto. Período noturno e horários que cruzam a
meia-noite perdem o atalho da volta; digitar continua funcionando. O + apagado ao abrir em 23:10 não tem explicação na tela, por decisão.
**360dp:** fonte 1,0×, 1,3× e 2,0×, com teclado. **Catracas:** tokens do seletor e do campo zeram.
**Aparelho, rodada A (não espera o PR 5), um caso por tipo de tela de origem:** registrar ponto (folha); horário por dia (`Dialog`); novo ajuste de saldo (diálogo);
ausência (tela); importação, se houver arquivo; hora noturna (segundos); saldo inicial (3 dígitos). Em cada um: o teclado sobe ao abrir, digitar, + e − logo ao abrir
(anda na primeira parte; nos campos da exceção, nos minutos) e depois de tocar na outra, Confirmar e Cancelar.
**Duração, na mesma rodada:** intervalo de descanso (30 min), tolerância no retorno (40 min) e tolerância geral (60 min): conferir que abrem com foco nos minutos, − e + de 1 em 1 minuto, 1:00 no de 60 min (só −5 e Zerar reduzem), +5 até o teto, digitar
acima do teto e ver o erro, digitar `0030` ao abrir e anotar o resultado (item 12), Confirmar e ver o valor gravado igual ao da tela; carga diária (mínimo de 15 min): Zerar apagado. **Hora:** 23:57 e +5; 23:59; 00:00;
23:10. Ver se fechar o teclado tira o foco. **Tela baixa:** repetir o primeiro caso a 360 x 640dp, com fonte 1,0× e 2,0×; título, dígitos e Confirmar ficam visíveis.

## PR 5. Seletor de hora: aviso passageiro no limite do dia

**Liberado para começar em 01/01/2027** (mockup 2b, alternativa B). **A condição de merge da N3 está cumprida desde 01/01/2027, à noite:** o dono viu o mockup 2d, em tela baixa com teclado e aviso (HTML, com
teclado suposto de 260dp; não é captura do app), e respondeu **"Sobre o título da janela"**. Vale para todas as telas, não só as baixas.

**Tipo:** comportamento. **Objetivo:** P2, N3 e aviso também em −5 e +5.

**Arquivos:** `SeletorTempoAviso.kt` (novo), `SeletorTempoConteudo.kt`, `SeletorTempoBotoes.kt`, `strings_componentes.xml`; em `T/presentation/components/`,
`SeletorTempoAvisoTest` (novo), `SeletorTempoRegrasTest` e `SeletorTempoCapturaTest`.

### O que muda em relação ao PR 4

**Uma coisa só, no modo hora:** em 00:00 e 23:59, o botão que o PR 4 deixa apagado por "limite do dia" passa a ficar **aceso**, e o toque mostra o aviso. Vale para −,
+, **−5 e +5** (decisão do dono) e com qualquer foco. As paradas seguem apagadas, sem frase.

| Hora | Botões que avisam | Frase |
| --- | --- | --- |
| 00:00 | − e −5 | "Primeiro minuto do dia" |
| 23:59 | + e +5 | "Último minuto do dia" |

O cartão do registro (`CartaoHorarioPonto.kt:59-60`) não tem foco, anda na hora inteira e apaga nas pontas. Não muda.

### Aviso passageiro: o que existe e o que usar

- **Não existe aviso pronto para usar dentro de diálogo.** O app usa `SnackbarHost` do Material só em `Scaffold` de tela (ex.: `HomeScreen.kt:406`),
  e esse aviso fica atrás do diálogo. Em `P/components/` há `MensagemErroAnunciada.kt:17`, que é fixa e vermelha, e o `Toast` de
  `FotoPontoModal.kt:154`, que enfileira, não segue o tema e não sai em captura. Nenhum serve.
- **Usar o mesmo mecanismo do app, sem componente novo:** um `SnackbarHostState` e um `SnackbarHost` próprios dentro do conteúdo do seletor, agora
  sobrepostos ao título fixo da janela.
- **Leitor de tela:** o `SnackbarHost` da versão em uso (material3 1.3.1) já marca o aviso como região viva educada e alonga o tempo conforme a
  acessibilidade do aparelho. Não somar `announceForAccessibility`, para não ler duas vezes.
- **Cor:** a padrão do `Snackbar`, `inverseSurface` e `inverseOnSurface`, neutra e igual à dos outros avisos do app. Os temas Claro e Escuro 1 não definem
  essas cores e usam as do Material, como no mockup; Darkula e AMOLED definem (`Theme.kt:177, 223`). Nunca `error` nem cor literal.
- **Lugar: sobre o título da janela, em todas as telas** (N3). O título fica coberto por cerca de 4 segundos e volta. **Não há espaço reservado**: o cartão não muda de altura nem de
  posição quando o aviso entra ou sai, e o meio não perde altura. O aviso não cobre os dígitos, − e +, a linha de −5, Agora e +5, nem Cancelar e Confirmar.
  - **O que isso substitui:** a decisão de 01/01/2027 (noite) troca a posição do mockup 2b e deste plano, que dizia "abaixo do cartão e com a largura dele, como no 2b, num espaço sempre
    reservado". Do 2b seguem valendo os botões acesos, as frases e o aviso passageiro.
  - **Por que a posição antiga não coube** (360 × 640dp, teclado suposto de 260dp): faltavam 27dp com fonte normal e 45dp com 1,3×. São medidas do HTML, não do app.
  - **A confirmar na implementação (técnico, não é decisão de produto):** (a) `SnackbarHost` sobreposto, alinhado ao alto da moldura, que é o que o desenho mostra e mantém o título na
    árvore do leitor de tela; ou (b) `SnackbarHost` no lugar do título enquanto o aviso dura, que exige fixar a altura do cabeçalho e tira o título do leitor por esse tempo. Confirmar também
    as margens: no desenho, 16dp dos lados e 4dp do alto, e o `Snackbar` pode trazer margem própria. Se o aviso, com fonte 1,3×, passar do cabeçalho e cobrir os dígitos, parar e
    relatar.

**Tarefas:**
1. Ligar o resultado "limite do dia" da função do PR 4 a botão aceso com aviso. *Prova:* em `SeletorTempoRegrasTest`, as células de 00:00 e 23:59 da tabela do PR 4; em
   `SeletorTempoAvisoTest`, os quatro botões avisam, e em 23:10 com foco na hora o + segue apagado, sem frase.
2. Com dígito pendente, não há aviso. *Prova:* 23:59, digitar "1" e tocar + dá 02:59, sem aviso.
3. Frases `comp_primeiro_minuto_do_dia` e `comp_ultimo_minuto_do_dia`: criar aqui, se o PR 8 ainda não criou. Não usar a do registro ("use Do dia seguinte"):
   essa opção não existe aqui. A linha "Formato HH:mm" não muda, e o erro segue nela.
4. Mostrar o aviso sobre o título, com duração curta (cerca de 4 s, mais longa se a acessibilidade do aparelho pedir). *Prova:* capturas em 00:00 e 23:59 com fonte 1,0× nos **quatro temas**: Claro, Escuro 1, Darkula e AMOLED. Os dois
   últimos definem outro `inverseSurface` (`Theme.kt:177, 223`). Claro Premium usa a mesma cor padrão do Claro, e Escuro Premium é o Escuro 1 (`Theme.kt:129`).
   Escuro 1 também em 2,0×. Teste de região viva.
5. **Sem fila.** `showSnackbar` enfileira: cinco toques dariam cinco avisos seguidos. Com o mesmo aviso na tela, ignorar o toque; com o outro, trocar na
   hora. Se a hora sair do limite (botão, "Agora" ou digitação), o aviso some. *Prova*, com relógio controlado: três toques mostram um aviso, que
   some e não volta; outro toque depois disso mostra de novo; − em 23:59 com aviso na tela apaga o aviso.
6. Posição, sem espaço reservado. *Prova* (`SeletorTempoAvisoTest`): os limites do cartão e do meio são iguais antes, durante e depois do aviso, e iguais aos do PR 4; os limites do aviso
   ficam dentro do cartão, sobre o título, e não cruzam os dos dígitos nem os de nenhum botão, com fonte 1,0× e 1,3× e com título de uma e de duas linhas; depois do aviso o título está à
   vista; tocar no aviso não fecha a janela. O mesmo numa tela alta (360 × 760dp): a posição não depende da altura.
   Capturas a 360 × 640dp na altura que sobra com o teclado, fontes 1,0× e 1,3×, antes e durante o aviso, com a linha de −5, Agora e +5 e o Confirmar visíveis.
   Sai o teste de tocar no espaço vazio abaixo do cartão: esse espaço não existe mais.
7. Duração e min:seg ficam como o PR 4 deixou: sem aviso. *Prova:* capturas iguais às do PR 4.

**Não entra:** mudar o cartão do registro, que segue apagando os botões nas pontas. Consequência: no limite do dia, o cartão apaga e o seletor avisa.
**Riscos:** o título some por cerca de 4 segundos, como aceito na N3. O encaixe em tela baixa foi medido no HTML com teclado suposto: cabe com teclado de até 289dp (1,0×) ou 277dp (1,3×). Com
um teclado mais alto, o meio rola.
**Aparelho, rodada B:** 23:59 e + três vezes seguidas; 23:59 e +5; 00:00 e −; 00:00 e −5; tudo com o teclado aberto, a 360 x 640dp e fonte 2,0×, e uma vez
na tela normal do aparelho. O aviso aparece sobre o título, não cobre dígito nem botão, e o título volta.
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
**Aparelho:** no teste do PR 7.
**360dp/2,0×:** título em duas linhas sem cobrir compartilhar e X. **Catracas:** tamanho.

## PR 7. Comprovante: "Sair sem salvar?" e aviso de falha (C-140, C-147)

**Tipo:** comportamento que grava foto. **Objetivo:** decisões 13 e 14; C-147, que está no mesmo caminho de gravação.

**Onde vive hoje:**
- Fechar descarta o giro: `FotoPontoModal.kt:178-180` e o X (`:205`).
- Falha ao gravar o arquivo só vai para o log (`:313-315`), e o retorno de `compress` é ignorado (`:301`).
- A janela chama `onSalvarFoto` e já fecha (`:311-312`), **antes** do banco. Três caminhos gravam depois: `HomeModaisPonto.salvarFotoModal`
  (`:314-351`), `HomeAusencias.salvarImagemEditadaAusencia` (`:105-135`) e `AusenciasViewModel.salvarFotoEditada` (`:326-336`). Esses avisam a
  falha, mas com a janela fechada e o giro perdido.

**"Falha ao salvar" neste plano cobre os dois casos:** arquivo e banco.

**Arquivos:** `FotoPontoModal.kt`; `HomeModaisState.kt` (novo, em `P/screen/home/`); `HomeUiState.kt`, `HomeModaisPonto.kt`, `HomeAusencias.kt`,
`HomeDialogs.kt`; `AusenciasViewModel.kt`, seu estado, `AusenciasScreen.kt` e `AusenciasComprovante.kt` (novo); `util/foto/GravadorFotoGirada.kt` (novo).
Testes novos: `T/util/foto/GravadorFotoGiradaTest`, `T/presentation/components/FotoPontoModalSaidaTest`, `T/presentation/screen/home/HomeViewModelFotoGiradaTest` e
`T/presentation/screen/ausencias/list/AusenciasViewModelFotoGiradaTest`; `FotoPontoCapturaTest` (do PR 6).

1. Mover `EdicaoModalState`, `ExclusaoModalState`, `LocalizacaoModalState` e `FotoModalState` (`HomeUiState.kt:102-161`) para
   `HomeModaisState.kt`, mesmo pacote. *Prova:* compila; tamanho cai e a lista é regravada.
2. Gravador da foto girada com resultado de sucesso ou falha, tratando `compress` falso e apagando só o arquivo parcial. *Prova:* teste com pasta
   inexistente, com `compress` falso e com sucesso (`GravadorFotoGiradaTest`).
3. Quem chama passa a informar "salvando" e "falhou", e fecha a janela só quando o banco confirma. *Prova:* um teste por caminho, sucesso e
   falha: ponto e ausência pela Home em `HomeViewModelFotoGiradaTest`; ausência pela lista em `AusenciasViewModelFotoGiradaTest`.
4. Falha: aviso na janela, "Não deu para salvar a foto. Tente de novo.", em cor de aviso; giro e botão Salvar continuam. *Prova:*
   `FotoPontoCapturaTest` e `FotoPontoModalSaidaTest`.
5. Tentar de novo usa o arquivo já gravado, se ele existir. **Não apagar o arquivo depois de entregá-lo ao banco:** o registro pode ter sido
   atualizado e só a auditoria ter falhado (`PontoRepositoryImpl.kt:177-186`). *Prova:* `HomeViewModelFotoGiradaTest`, falha
   seguida de nova tentativa.
6. X, voltar e tocar fora com giro por salvar abrem `DialogoSairSemSalvar` com quantidade 1. "Salvar e sair" só sai se salvar. *Prova:* `FotoPontoModalSaidaTest`,
   três caminhos e três botões. Giro completo de 360° conta como sem alteração.
7. Em só leitura, nada disso aparece. *Prova:* `FotoPontoModalSaidaTest`, sem `onSalvarFoto`.
8. **C-147:** `HomeAusencias.kt:111-117` grava só o nome do arquivo; gravar o caminho relativo a `comprovantes/`, como `salvarFotoModal` já faz (`HomeModaisPonto.kt:320-329`).
   Primeiro um teste que reproduz. *Prova:* `HomeViewModelFotoGiradaTest`, foto em `ausencias/emprego_…/ano/mês` girada e reaberta pela Home no caminho certo.

**Não entra:** C-146 e C-148; corrigir caminhos de ausência já gravados errados. **Riscos:** janela presa se o estado "salvando" não voltar: cobrir exceção e cancelamento.
**Aparelho, antes do merge:** girar e fechar; girar e salvar; reabrir; repetir em ausência pela Home e pela tela de Ausências. A falha fica provada por teste JVM.

## PR 8. Editar ponto no padrão

**Tipo:** visual (o campo Detalhes só muda quando aparece), mais a regra do "Agora" (P5 e N1). **Objetivo:** mockup 1; decisões 1, 2, 3 e 11; P5 e N1.
`EditPontoScreen` não é tocada.

**Arquivos:** `P/components/EdicaoPontoModal.kt`, `P/components/EdicaoPontoSecoes.kt` (novo), `EdicaoPontoAlteracoes.kt`,
`TimePickerDialog.kt`, `SeletorTempoConteudo.kt`, `RegistrarComprovanteCard.kt`, `RegistrarPontoModal.kt` (só a N1), `relogio/CartaoHorarioPonto.kt`, `relogio/OutroDia.kt`, `strings_componentes.xml`;
`T/presentation/screen/home/captura/EdicaoPontoModalCapturaTest.kt` e `T/presentation/components/EdicaoPontoModalTest.kt` (novos).

1. Base: gravar na master `RegistrarPontoModalCapturaTest`, `RegistroPontoCapturaTest` e `ComprovanteRegistroCapturaTest`. A folha de registro **não pode
   mudar**; só muda o seletor aberto por ela em outro dia (N1).
2. `CartaoHorarioPonto`: aceitar `valorAnterior` (ponto de não salvo e "antes 08:02") e o texto do limite. O texto atual manda usar "Do dia
   seguinte", que não existe na edição: usar `comp_primeiro_minuto_do_dia` e `comp_ultimo_minuto_do_dia`, criadas aqui se o PR 5
   ainda não foi mesclado. Os botões seguem apagando nas pontas, como no registro. Os padrões mantêm o registro igual. *Prova:* capturas do registro iguais à base.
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
     e `RegistrarPontoModal.kt:120`; os outros 23 pontos de uso não são editados neste PR. A entrada de duração, que tem Zerar, não muda.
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
**Aparelho:** no teste do PR 9.

## PR 9. Editar ponto: observação (C-141)

**Tipo:** comportamento que grava dado. **Objetivo:** decisões 4 e 5.

**Onde vive hoje:**
- `HomeDialogs.kt:110-132` não passa `comentarioHabilitado`, e o modal assume `true` (`EdicaoPontoModal.kt:111`).
- `HomeModaisPonto.kt:161-164` soma a marca à observação e corta em 500. O corte pode apagar a própria marca.
- A auditoria guarda a observação anterior e a nova de cada edição (`AuditedRepositoryBase.kt:76-88`; campo em `PontoRepositoryImpl.kt:50`).

**Arquivos:** `D/usecase/ponto/ObservacaoEdicaoPonto.kt` (novo, função pura, ao lado de `IntervaloMinimoPontosRegra`); `HomeModaisPonto.kt`,
`HomeDialogs.kt`, `EdicaoPontoModal.kt`. Testes: `T/domain/usecase/ponto/ObservacaoEdicaoPontoTest` e `T/presentation/components/EdicaoPontoObservacaoTest` (novos);
`EdicaoPontoAlteracoesTest`, `HomeViewModelModaisPontoCaracterizacaoTest` e `EdicaoPontoModalCapturaTest` (do PR 8).

1. Função que separa o texto da pessoa das marcas `[Editado: …]` e função que monta "texto | [Editado: último]". *Prova*
   (`ObservacaoEdicaoPontoTest`):
   - sem marca; uma marca; três marcas acumuladas; só a marca;
   - motivo com `]` ou quebra de linha no meio; marca antiga cortada em 500, sem `]`;
   - texto da pessoa depois da marca ou com colchetes próprios: **na dúvida, preservar**;
   - resultado com até 500, cortando o texto e nunca a marca nova; motivo enorme também limitado.
2. Usar a função em `salvarEdicaoModal`. A marca continua em português fixo, pois é dado gravado (`textosPtBr`). *Prova:* os testes atuais de
   observação em `HomeViewModelModaisPontoCaracterizacaoTest` seguem verdes; novo teste edita duas vezes e espera uma marca.
3. O campo mostra só o texto da pessoa, e `contarAlteracoesEdicaoPonto` compara com ele. *Prova:*
   `EdicaoPontoAlteracoesTest`, abrir e fechar sem mexer não acusa alteração.
4. Mostrar o campo se o emprego habilita **ou** se já há texto da pessoa. Ponto que só tem a marca **não conta** como já tendo observação (P3, decidida
   em 01/01/2027): com a observação desligada no emprego, o campo segue escondido e a marca segue gravada. *Prova:*
   `EdicaoPontoObservacaoTest`, ligado ou desligado no emprego,
   cruzado com sem observação, só a marca, só texto, e texto com marca.
5. Campo escondido nunca apaga dado: o que existe segue no salvar. Em ponto só com a marca, a nova edição troca a marca antiga pela última.
   *Prova:* os dois casos em `HomeViewModelModaisPontoCaracterizacaoTest`.
6. **Capturas** (`EdicaoPontoModalCapturaTest`), porque o campo passa a sumir: observação desligada sem texto (campo escondido); desligada com texto da pessoa (campo
   visível); ligada com texto e marca (só o texto aparece). Escuro 1 e Claro em 1,0×; Escuro 1 em 2,0×.

**Não entra:** limpar observações antigas em massa; elas se ajustam na próxima edição do ponto.
**Riscos:** apagar texto da pessoa. É o foco da revisão adversária. **Catracas:** textos de `HomeModaisPonto.kt` continua em 1: o começo
da marca (`[Editado: `) fica onde está e vai por parâmetro à função pura. Não usar `textoTecnico`, porque a pessoa lê a marca.
**Aparelho, antes do merge (cobre também o PR 8):** editar duas vezes, ver a observação e a Auditoria; desligar o campo no emprego e repetir; sair da folha pelas quatro
formas; "Agora" em ponto de hoje e de ontem.

## PR 10. Editar ponto: a leitura da foto preenche hora e NSR (C-139)

**Tipo:** comportamento que grava dado. **Objetivo:** decisão 6; P1 e N2. **Não muda em que dia a batida cai:** a hora lida entra pelo
mesmo caminho da hora digitada, e `dataHoraEditada` (C-62) continua mandando. Corrigir o dia é o PR 11.

**Onde vive hoje:**
- `P/screen/home/HomeFotoOcrModais.kt:95-115` põe hora e NSR lidos em `edicaoModal.ponto` e anuncia "Dados extraídos com sucesso!".
- O modal copiou os valores ao abrir, em `remember` sem chave (`EdicaoPontoModal.kt:116-128`), e não os atualiza.
- O salvar parte do ponto da lista do dia (`HomeModaisPonto.kt:108`) e dos valores da tela: o que foi lido se perde.
- Trava de 5 minutos: `HomeModaisPonto.kt:111-128`, quando a hora muda. Regra em `IntervaloMinimoPontosRegra`.

**Arquivos:** `HomeModaisState.kt`, `HomeFotoOcrModais.kt`, `HomeModaisPonto.kt`, `HomeDialogs.kt`, `EdicaoPontoModal.kt`; regra em
`P/screen/home/LeituraNaEdicao.kt` (novo). Testes: `T/presentation/screen/home/LeituraNaEdicaoTest` (regra, JVM), `HomeViewModelLeituraNaEdicaoTest` e
`T/presentation/components/EdicaoPontoLeituraTest` (novos); `HomeViewModelFotoOcrCaracterizacaoTest`, `DataDoPontoEditadoTest` (sem alteração) e `EdicaoPontoModalCapturaTest`.

1. Estado: `ponto` fica sempre como o original; a leitura entra em campo próprio, com identificador, hora e NSR; e `ocrFalhou`. Se `ponto` mudar,
   "antes X" mostra o valor novo. *Prova:* em `HomeViewModelFotoOcrCaracterizacaoTest`, ajustar
   `foto na edicao com OCR preenche o NSR do ponto`, que hoje confere `modal.ponto`.
2. A tela aplica cada leitura uma vez, sem desfazer o que a pessoa digitar depois. Só preenche o que foi lido; NSR só se o emprego usa. *Prova*
   (`EdicaoPontoLeituraTest`): ler, ver 08:07 e "antes 08:02", corrigir à mão, recompor e manter.
3. Durante a leitura, hora, NSR e Salvar ficam desligados. Leitura que chega depois de fechar o modal, abrir outro ponto ou trocar e remover a
   foto é descartada. *Prova:* `HomeViewModelLeituraNaEdicaoTest`, com leitura atrasada.
4. Salvar: `horaAutoFilled` e `nsrAutoFilled` ficam verdadeiros quando o valor salvo é o lido; digitado à mão, falsos. Hoje viram falsos sempre
   que o valor muda (`:158-159`). *Prova:* três casos em `HomeViewModelLeituraNaEdicaoTest`.
5. Trava de 5 minutos com hora vinda da leitura: aviso e nada gravado, nem a foto. *Prova:* `HomeViewModelLeituraNaEdicaoTest`, com
   `vizinhoAs`.
6. Mensagem honesta: sucesso só quando algo foi lido; sem dados, aviso de falha dentro do cartão da foto. *Prova:*
   `EdicaoPontoLeituraTest` e captura.
7. **Data da foto e vários registros (P1, N2 e madrugada).** Hoje a edição usa o primeiro resultado (`:89`) e não compara a data. Seguir esta tabela, com a
   primeira linha que servir. Exemplo: jornada de 15/10, com entrada de manhã e saída à 00:30.

   | Foto lida | Exemplo | No PR 10 | Depois do PR 11 |
   | --- | --- | --- | --- |
   | Nada lido, ou sem hora e sem NSR | | Não preenche; aviso de falha (item 6) | Igual |
   | Vários registros | Dois comprovantes na imagem, mesmo que todos da data certa | Não preenche e avisa | Igual |
   | Data ilegível | Hora 00:30 lida, data não | **Preenche e pede para conferir** (N2) | Igual |
   | Data futura | Foto de amanhã | Não preenche e avisa | Igual |
   | Data igual ao dia real, mas a regra atual levaria a hora lida para **outro dia** | Ponto marcado, 00:30 de 16/10; foto de 16/10 às 13:00. Por `dataHoraEditada`, 13:00 cairia em 15/10 | **Não preenche e avisa**; nada é gravado em outro dia | A decidir na spec do PR 11 |
   | Data igual ao dia real | Ponto de 15/10 com foto de 15/10; ou ponto marcado "do dia seguinte" (dia real 16/10) com foto de 16/10 | **Preenche** | Igual |
   | Dia seguinte ao dia real, ponto **sem** a marca | 00:30 gravado como 15/10, foto de 16/10 | Não preenche e avisa, como outra data | Pergunta se é "do dia seguinte" (decisão do dono; detalhes na spec) |
   | Outra data | Foto de 14/10; ponto marcado com foto de 15/10 (dia da jornada) ou de 17/10 | Não preenche e avisa | Igual |

   Em todo caso que preenche valem o "antes X", o NSR só se o emprego usa e a trava de 5 minutos ao salvar.
   - **Reaproveitar `decidirDataComprovante`** (`D/usecase/ocr/DecidirDataComprovante.kt:14`), passando `ponto.dataReal` no lugar da competência. Ela já olha
     a data futura antes do dia seguinte. **Dois cuidados:** data nula devolve `SEGUE`, igual a data certa, então o aviso da N2 precisa olhar o nulo antes;
     e `DIA_SEGUINTE` só é o caso da madrugada quando `diasAposCompetencia == 0`. Em ponto já marcado, é outra data.
   - **Hora lida que cairia em outro dia.** `dataHoraEditada` (`RegistroDataHora.kt:39-44`) devolve à véspera o ponto marcado quando a hora nova passa de 12 horas
     da original. O PR 10 **não muda essa regra**. Antes de preencher, compara `dataHoraEditada(ponto, horaLida).toLocalDate()` com a data lida: se forem diferentes,
     não preenche hora nem NSR e avisa com frase própria ("A hora da foto cairia em outro dia (dd/mm/aaaa). Hora e NSR não foram preenchidos."). Com data ilegível
     não há o que comparar: vale a N2, e a hora segue a regra da hora digitada, inclusive a volta à véspera. Esse caso também vai para a spec do PR 11.
     *Prova* (`LeituraNaEdicaoTest`): ponto de 16/10 00:30 marcado, foto de 16/10 às 13:00 não preenche; às 00:40 preenche e fica em 16/10.
   - Estado próprio para o motivo (outra data, vários registros, hora que cairia em outro dia), separado de `ocrFalhou`. Frases em `strings`: "A foto é de outra data (dd/mm/aaaa). Hora
     e NSR não foram preenchidos." e "A foto tem mais de um registro. Hora e NSR não foram preenchidos."
   - Data futura usa a frase de outra data.
   - Data ilegível (N2): "Não deu para ler a data da foto. Confira se ela é deste ponto antes de salvar." A frase não diz que os dois campos foram
     preenchidos, porque a foto pode trazer só um. Aqui há marca de leitura em hora e NSR, e `dataAutoFilled` fica falso.
   - Cor de aviso, não de erro, e região viva. Sem "Dados extraídos com sucesso!" em nenhum deles; sem marcas de leitura nos que não preenchem.
   - A foto escolhida continua anexada, **inteira**: com vários registros, não trocar pela imagem recortada do primeiro (`:92-93`).
   - O aviso some ao trocar ou remover a foto. A pessoa pode digitar e salvar normalmente.
   - *Prova:* `LeituraNaEdicaoTest`, um caso por linha da tabela, inclusive os três exemplos do ponto marcado (foto do dia real, do dia da jornada e do dia depois); em todos os
     recusados, hora, NSR, `horaAutoFilled` e `nsrAutoFilled` ficam como estavam. Captura dos quatro avisos em
     `EdicaoPontoModalCapturaTest`.

**Não entra:** mudar `dataHoraEditada` ou o dia real (PR 11); C-81; C-146 e C-148; validar CNPJ, nome e comprovante repetido na edição.
**Riscos:** hora errada gravada por leitura ruim ou, com a N2, por foto de outro dia com a data ilegível: por isso o aviso e o "antes X"; `horaConsiderada = hora` apaga a tolerância em toda edição (C-81).
Recomenda-se fazer a C-81 logo depois. **Aparelho, antes do merge:** ler foto real, conferir hora, NSR e "antes"; ler foto de outra data e conferir o aviso; forçar conflito de 5 minutos; conferir saldo do
dia, Auditoria e a marca de leitura; ponto "do dia seguinte" com a foto dele; repetir com fonte 2,0×.

## PR 11. Editar ponto: oferecer "do dia seguinte"

**Tipo:** comportamento que muda o dia real de um ponto e, com isso, o saldo. Correção C-139. **Depende de:** **C-145 mesclada antes**, PR 10 e spec própria.

**Objetivo (decisão do dono):** foto do dia seguinte em ponto sem a marca: a janela pergunta se ele é "do dia seguinte". Com o sim, corrige o dia real, mantém o dia da
jornada e preenche hora e NSR. Com o não, nada muda e a janela avisa.

**Fluxo:** é regra de cálculo, então segue o CLAUDE.md: brainstorming → spec aprovada → plano → execução. **As tarefas e os arquivos só são detalhados depois da
spec.** A janela de pergunta é nova: skill de desenho e mockup aprovado antes do código. A C-143 e a C-145 seguem o mesmo fluxo, cada uma com a sua spec.

**Por que não cabe no PR 10:** os cálculos já aceitam ponto depois da meia-noite, mas a edição de hoje não prepara o dia para essa troca:
- **A ordem do dia muda.** Tudo ordena por `dataHora`. Gravado no próprio dia, o ponto da madrugada é o **primeiro**, e a janela abre como "Editar entrada".
  Corrigido, vira o último, e entrada e saída trocam de lugar nos outros.
- **A edição não recalcula o dia.** `salvarEdicaoModal` grava só o ponto, com `horaConsiderada = hora` (`HomeModaisPonto.kt:151-168`). O
  `RecalcularPontosDiaUseCase` é chamado ao registrar, excluir e restaurar, não ao editar. Sem ele, a tolerância da volta do almoço fica a da ordem errada.
  É o mesmo terreno da C-81.
- **A trava de 5 minutos não roda** se a hora não muda (`:112`), e aqui pode mudar só o dia.
- **A auditoria não mostra a troca.** `PontoRepositoryImpl.kt:43-54` guarda o dia da jornada e a hora, não o dia real.

### Casos que a spec tem de decidir

1. **Foto contrariada pela regra C-62** (vem do PR 10): ponto **já marcado**, data da foto igual ao dia real, hora lida mais de 12 horas distante da original. Hoje
   `dataHoraEditada` o levaria para a véspera. Vale a data da foto ou a regra? E quando a data é ilegível?
2. Ponto sem a marca com foto do dia seguinte: o que conta como "não" (fechar a pergunta, trocar ou remover a foto) e o que volta atrás.
3. Resposta sim com foto sem hora legível: corrige só o dia?
4. Hora mudada à mão depois do sim: parte do ponto já corrigido ou do original?
5. Foto do dia seguinte num ponto do meio da jornada, ou com batidas depois dele: ainda se pergunta?

### O que a spec tem de responder

- Quando recalcular o dia da jornada, em que ordem com foto, tela, banco e widget, e o que fazer se o recálculo falhar; e a relação com a C-81.
- Como a trava de 5 minutos trata mudança só de dia, e o que não é gravado em conflito.
- O que a auditoria passa a mostrar.
- Que nada é gravado antes de Salvar, e como a correção conta como alteração na saída.
- O que reaproveitar. Lido no código: `montarDataHoraRegistro(ponto.data, hora, isDiaSeguinte = true)` (`RegistroDataHora.kt:14`) dá o novo dia real;
  `decidirDataComprovante` identifica o caso. **Não servem como estão:** `jornadaAposEdicao`, que em ponto sem a marca leva a jornada junto, e
  `AvisoRegistro.DiaSeguinte`, cujas respostas já gravam o registro (`HomeAvisoRegistro.kt:80-85`).

### Testes mínimos (escritos antes do código)

- `T/domain/usecase/ponto/CorrecaoDiaSeguinteCalculoTest` (novo; base em `RecalcularPontosDiaViradaMeiaNoiteTest`): dia fictício com 08:00, 12:00, 13:10 e 00:30,
  intervalo mínimo de 60 minutos, tolerância de volta de 15 e saída ideal para o almoço às 12:00. O "depois" tem de ser igual ao de registrar os quatro pontos já
  com a marca.

  | | Sem a marca (antes) | Corrigido (depois) |
  | --- | --- | --- |
  | Ordem | 00:30, 08:00, 12:00, 13:10 | 08:00, 12:00, 13:10, 00:30 do dia seguinte |
  | Turnos | 00:30 a 08:00 e 12:00 a 13:10 | 08:00 a 12:00 e 13:10 a 00:30 |
  | Intervalo | 4h (08:00 a 12:00) | 1h10, contado como 1h pela tolerância |
  | Trabalhado | 8h40 | 15h30 (15h20 sem a tolerância) |

  São contas feitas à mão: se o código der outro valor, pare e entenda antes de mudar o teste. Conferir também saldo do dia, retido, banco e descanso até a
  jornada seguinte.
- `T/presentation/screen/home/HomeViewModelDiaSeguinteNaEdicaoTest` (novo): sim, não e fechar; ponto já marcado não pergunta; o dia é recalculado depois de salvar; e um caso por decisão da lista acima. O que acontece com foto trocada
  e com conflito de 5 minutos quando só o dia muda é a spec que decide: o teste segue a spec.
- `T/data/repository/PontoRepositoryDiaRealAuditoriaTest` (novo): a troca de dia aparece na auditoria mesmo com a mesma hora.
- `EdicaoPontoModalCapturaTest`: a pergunta e a janela corrigida.

**Não entra:** marcar ou desmarcar "do dia seguinte" à mão na edição; procurar pontos antigos sem a marca; C-143 (registro); mudar fórmula de cálculo.
**Riscos:** saldo de dia passado muda depois do sim, o que é o objetivo. Sem a C-145, o saldo semanal do widget erraria nesses dias.
**Aparelho, antes do merge (mínimo):** com backup, criar o dia fictício com o último ponto sem a marca; anotar saldo, intervalo, ordem e banco; ler uma foto do dia
seguinte; responder não e conferir que nada mudou; repetir com o sim, salvar e comparar com a tabela; ver Histórico, Auditoria e widget; restaurar o backup.

---

## 4. Perguntas ao dono

**P1 a P5, N1 e N2: respondidas em 01/01/2027 (tarde).** As respostas estão na tabela de decisões da seção 1.

**Respondidas em 01/01/2027 (noite), com os mockups na mão.** Não há pergunta aberta neste plano.

| Pergunta | Opção escolhida | O que substitui |
| --- | --- | --- |
| **Foco nos campos de duração com teto de até 1 hora** (mockup 2c). Com foco nas horas, − e + ficam apagados em quase todo valor | **"Nos minutos, só com teto de até 1 h"** | Só nesses campos, a decisão da tarde: "Vale também para duração e minutos:segundos: abre com foco na primeira parte". PR 4 |
| **N3. Onde fica o aviso do limite do dia com o teclado aberto** (mockup 2d). Entre o cartão e o teclado não cabe em tela baixa | **"Sobre o título da janela"**, em todas as telas | A posição do 2b, entre o cartão e o teclado, que era a recomendada neste plano. PR 5 |
| **T1 da restauração com fonte 2,0×**, depois de tentar de novo e falhar (C-122, fora deste lote) | **"Aceitar que role"** | Registrada na spec da C-122, P36 e §14. Nada muda neste lote |

A decisão 8 (parar em 00:00 e 23:59 e avisar) continua inteira: a N3 só muda onde o aviso aparece.

## 5. Achados lidos no código

Lidos no código, não reproduzidos. Todos têm ID em `plano-correcoes.md`.

- **C-145. Saldo de turno que cruza a meia-noite pode sair negativo em `CalcularSaldoDiaUseCase`.** Ele subtrai só as horas, sem a data (`:176`; intervalos em `:193` e
  `:210`): de 13:00 a 00:30 dá −12h30. **Quem chama de verdade:** `CalcularSaldoSemanalUseCase.kt:49`, usado pelo saldo semanal do widget (`WidgetUpdateWorker.kt:157`), e
  `AlertaJornadaESaldoWorker.kt:53`. O saldo do dia na Home usa outro cálculo. Vale para ponto já marcado "do dia seguinte", sem relação com a edição. **Decisão do
  dono (01/01/2027, tarde): feita antes do PR 11**, com brainstorming → spec → plano → execução, teste que reproduz, PR próprio e revisão adversária.
- **C-146. Editar qualquer campo apaga a origem da foto.** O modal abre com `fotoOrigem = NENHUMA` (`HomeUiState.kt:108`; `HomeModaisPonto.kt:58-62` não
  copia a do ponto), e o salvar grava esse valor (`:156`, e `:172` no registro do comprovante). A planejar.
- **C-147. Foto de ausência girada pelo Início pode não ser mais encontrada.** `HomeAusencias.kt:111-117` grava só o nome do arquivo, mas a foto fica em
  `comprovantes/ausencias/emprego_…/ano/mês` (`AusenciaImageStorage.kt:36-37, 150-157`), e a Home a procura direto em `comprovantes/` (`HomeAusencias.kt:185-192`).
  **Entra no PR 7**, que já mexe nesse caminho e reabre a foto no roteiro.
- **C-148. Foto nova que falha ao gravar na edição passa sem aviso.** `saveFromUri` devolve nulo na falha (`ComprovanteImageStorage.kt:61-92`) e o salvar segue com a
  foto antiga e mensagem de sucesso (`HomeModaisPonto.kt:138-149, 177`). A planejar.

Também fora: C-142 (excluir ausência pergunta duas vezes), a planejar.

## 6. Ao terminar

Cada PR atualiza `telas-padronizacao.md` e o status da correção em `plano-correcoes.md`. Ao fim do lote:

1. **Inglês (decisão 15):** listar as chaves de texto criadas ou mudadas nos 11 PRs e registrar em `docs/PLANEJAMENTO.md`, na parte de idiomas (C-88, item 0.4.5), para
   entrarem no `values-en` quando ele for criado. Hoje só existe `res/values`.
2. **Próximos:** C-146 e C-148 (a planejar), C-142 e C-143.
3. Resumir o lote em `docs/PLANEJAMENTO.md` e apagar este plano.
