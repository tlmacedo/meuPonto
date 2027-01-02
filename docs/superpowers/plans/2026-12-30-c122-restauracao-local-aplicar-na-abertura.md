# Restauração local: preparar com o app aberto, aplicar na abertura (C-122, plano)

**Objetivo:** restaurar um backup local termina sempre no estado antigo inteiro ou no novo inteiro, ou para sem apagar
nada e sem abrir os dados.

**Arquitetura:** o preparo monta, migra e confere o pacote em `no_backup/restauracao_local/preparando/`; uma renomeação
para `pronto/` decide; o processo termina; `MeuPontoApplication.attachBaseContext` troca item a item, abre e confere o
banco novo e só então libera o app; um portão impede qualquer leitura enquanto houver aplicação parada.

**Spec:** `docs/superpowers/specs/2026-12-30-c122-restauracao-local-aplicar-na-abertura-design.md` (revisão 16), citada como
"spec §n"; decisões como P1 a P42, medições como M1 a M12, suposições como S1 a S28 (S16
retirada), resíduos como R1 a R20.

**Substitui** `2026-12-29-c122-restauracao-local-segura.md`. O PR 1 daquele plano (caracterização) já está na master e
continua valendo; os PRs 2 a 4 dele não serão feitos.

**A condição do PR 1 está atendida desde 31/12/2026:** spec aprovada pelo dono; M1, M2 e M4 medidas no aparelho dele (P14); e a decisão de seguir
com o tempo medido (P17). As outras medições no aparelho são exigidas antes do PR 5, que é o que liga. P11 e P13 estão na Tarefa 1.3,
P12 na Tarefa 4.3, P14 na Tarefa 0.2, P15 nas Tarefas 2.2, 4.0 e 5.3, P16 (confirmação do `.db` solto no primeiro uso) nas
Tarefas 4.0 e 5.3 e P17 na Tarefa 5.4: o código da P15 e da P16 nasce no PR 5. Os mockups foram aprovados em 01/01/2027, à tarde, com 13 respostas:
P23, P35 e a parte de T2 e T3 na Tarefa 4.1; P24 a P27 na 4.2, com a P36 (fonte 2,0×, respondida à noite); P28 e P29 na 4.3; P30 a P34 na 5.3. O ícone das notificações (P29) é a C-144, fora da C-122.
Da revisão do PR 3, em 01/01/2027: P37 (relógio) na Tarefa 3.4, com a cor na C-152, fora da C-122; P38 (publicação) no Mapa dos PRs; P39 (processo antes do desbloqueio) no PR 3; P40 (falta antes do reparo) na Tarefa 3.3; P41 (erro inesperado) na Tarefa 3.2.

**Decisão de produto tomada, medição curta feita.** As duas primeiras medições da P18 atingiram o critério de parada, e em 01/01/2027 o dono trocou a regra duas vezes. Vale a última:
**reparar uma vez por processo, na primeira abertura de tela, com um pequeno atraso** (spec §2 e §8.6). O reparo das cinco periódicas entra no PR 3 (Tarefa 3.3) e a troca das
duas filas avulsas, sem mudança, no PR 4 (Tarefa 4.1). A **medição curta** da Tarefa 0.1 foi feita em 01/01/2027 (PR #340) e não atingiu o critério
da spec §15.1. O dono decidiu começar o PR 3: ele está liberado. A P19 (backups automáticos e consulta de chamados) está fechada: é a **C-137**, em PR próprio, fora da C-122.
As P20 a P22 também, em 01/01/2027, à tarde: interrompida com trabalho só se registra, o empurrão da API 36 pode ser usado e anotado, e a colisão no fim da espera é medida fora do critério. Ela não foi reproduzida, e a frequência de perda segue não medida (spec §15.2).

O que só o emulador mostrou é **evidência preliminar** e não libera o PR 5.

| Antes de | O que precisa estar pronto | Estado em 01/01/2027 |
| --- | --- | --- |
| PR 1 | Spec aprovada pelo dono | **Atendida** |
| PR 1 | M1, M2 e M4 no aparelho (P14) e decisão do dono sobre o tempo (P17) | **Atendida.** API 37. Troca fria sem migração: até 1.004 ms por dentro e 1.810 ms até a tela. Com migração na abertura: até 4.283 ms por dentro e **5.099 ms até a tela**, n = 2. Acima de 5 s, voltou ao dono, que decidiu seguir |
| PR 1 | M3, M6, M10, M11 e S15 no emulador | Medidas, API 36 e 26; a M3 também no aparelho. As outras no aparelho ficam para antes do PR 5 |
| PR 3 | M9 no emulador, com o caso em que nenhum trabalho sobrevive | Medida, API 36 e 26. **Contrariou o esperado:** enfileirar outra tarefa não devolve o trabalho das antigas |
| PR 3 | Resposta do dono à P18 | **Atendida, revista duas vezes em 01/01/2027:** reparar uma vez por processo, na primeira abertura de tela, com um pequeno atraso |
| PR 3 | Primeira medição da P18, APIs 36 e 26 (Tarefa 0.1) | Feita. `UPDATE` e `REPLACE` devolvem o trabalho, 6 de 6 por API. **Critério de parada atingido:** `UPDATE` na partida da própria tarefa a perdeu em 2 de 10 voltas (26) e 2 de 9 (36) |
| PR 3 | Segunda medição da P18, reparo sempre que o app vem para a frente, sem espera (Tarefa 0.1) | Feita em 01/01/2027. Partida sem tela: 20 de 20 por API. **Critério de parada atingido na instalação nova:** perda em 3 de 10 (26) e 2 de 13 (36), reparadas na abertura seguinte |
| PR 3 | **Medição curta** da P18, uma vez por processo e com espera, APIs 36 e 26 (Tarefa 0.1) | **Feita em 01/01/2027 (PR #340). Critério de parada não atingido:** 0 perdas em (f) e (b) nas duas APIs; o controle de (f) perdeu 8 de 20 (26) e 9 de 20 (36). Colisão de (i) não reproduzida, frequência de perda não medida. O dono decidiu começar o PR 3 |
| PR 4 | PR 3 mesclado, com a medição curta da P18; M12 no emulador; mockup aprovado | M12: medida, API 36 e 26. Mockup: **aprovado** em 01/01/2027 |
| **Publicar qualquer versão a partir da master**, depois de mesclado o PR 3 | PR 4 mesclado (P38) | **Falta** |
| PR 5 | Todas no aparelho, inclusive a M7 | **Falta** a rodada B |
| Merge do PR 5 | Partida real por lembrete sem ANR (S13) | **Falta** (Tarefa 5.4) |

**Hoje:** o PR 1 está mesclado (#331). O PR 2 está mesclado (#333). O PR 3 está mesclado (#344). O PR 4 está implementado na branch `feat/c122-pr4-telas`, sem PR aberto. **Nada é publicado até ele ser mesclado** (P38).

Caminhos de produção são relativos a `app/src/main/java/br/com/tlmacedo/meuponto/`; os de teste, a
`app/src/test/java/br/com/tlmacedo/meuponto/`. Linhas citadas valem para `3efdd2f2`; cada tarefa confere o trecho antes
de editar e, se divergir, para e relata.

## Restrições globais

- JDK 21: `export JAVA_HOME=/Library/Java/JavaVirtualMachines/jdk-21.jdk/Contents/Home`.
- Suíte completa em todo PR: `./gradlew :app:testDebugUnitTest`, 0 falhas. Falha instável conhecida (C-116, meia-noite):
  repetir isolada e registrar no PR, sem mascarar.
- **Sem mudança de esquema.** Banco na versão 80; nenhuma entidade, DAO ou migração é tocada.
- **Formato do backup intocado:** manifesto, nomes de entrada e constantes `ENTRY_*`.
- **Nuvem intocada:** `git diff origin/master -- <SubstituicaoSeguraBanco.kt> <SubstituicaoSeguraBancoTest.kt>` vazio em
  todo PR.
- **Revisão em todo PR de código:** `/codex:review` **e** `/codex:adversarial-review`, com a spec §4 colada no pedido.
  Achado fora do modelo vira resíduo na spec §13 e não bloqueia. Codex no limite: revisor Sonnet, registrado no PR.
- **Critério de parada:** defeito alto dentro do modelo em duas rodadas seguidas no mesmo PR: parar e perguntar ao dono.
- **Regra de corte:** estado, pasta, arquivo de controle ou contador que não esteja na spec §5 não entra no código. Se um
  apontamento parecer pedir mais um, parar e rever a spec antes.
- Testes com arquivos reais (`TemporaryFolder` ou contexto do Robolectric), `application = android.app.Application::class`
  quando o teste monta o próprio Room, toda thread com `join` limitado, nenhum dado real.
- Texto para a pessoa só em `strings*.xml`; falha de domínio por chave (`TextoBackupLocal`); técnico em `textoTecnico`.
- Catracas quando tocar `presentation/` ou texto: `check_tamanho_arquivos.sh`, `check_textos.sh`, `check_tokens.sh`,
  `check_icones.sh`. `BackupViewModel.kt` (1.278 linhas) e `OnboardingViewModel.kt` (928) **não podem crescer**.
- Um commit por tarefa, `tipo(backup): … (C-122)`.

## Mapa dos PRs

| PR | Conteúdo | Ligado ao app? | Adversária | Mockup | Aparelho | Depende de |
| --- | --- | --- | --- | --- | --- | --- |
| Docs | Spec e este plano (#329) | — | — | — | — | — |
| 0 | Medições M1 a M12; resultado escrito na spec | Sem código de produção | — | — | Rodada A feita (M1 a M4, 31/12/2026); rodada B antes do PR 5 | — |
| 1 | Aplicação na abertura: estados, lista, etapas do banco e das pastas, conferência do banco novo | Não | **Sim** | Não | Não | 0, rodada A (feita) |
| 2 | Preparo: extração, conferência, migração na cópia, `pronto/`; trava; limpeza na exclusão de conta | Só a limpeza na exclusão | **Sim** | Não | Não | 1 |
| 3 | Partida, portão, WorkManager, reparo das periódicas (P18), receptores, serviço do relógio e widgets | Portão ligado e **inerte** quanto à restauração: nada cria `pronto/`. Pode fechar sem ela em dois ramos (P38, abaixo). **O reparo muda o uso normal**, na primeira abertura de tela de cada processo | **Sim** | Não | Sim, uso normal | 1 e a **medição curta da P18** (feita, #340) |
| 4 | Tela de parada, notificação, avisos, fim da restauração | Ligado e inerte | **Sim** | **Sim, antes do código** (T1 a T6) | Sim, uso normal | 3 e mockup |
| 5 | Restauração local passa a usar o preparo; reinício; trava com a nuvem; voltar bloqueado | **Sim** | **Sim** | T5 e T6 aprovados junto com o 4 | **Sim, roteiro completo** | 2 e 4 |

**Cinco PRs de código.** Eram seis: o PR do "Voltar ao estado antigo" saiu com a decisão do dono de 30/12/2026 (P2). Não há
flag: até o PR 5, nenhum código de produção cria `pronto/`.

Ordem de mesclagem: 0, 1, depois 2 e 3 em paralelo, 4, 5. O PR 0 fecha em duas partes: a primeira liberou o PR 1, a segunda libera o PR 5. A medição curta da
P18 está feita (#340), e o PR 3 pode começar.

**Nenhuma versão vai para a loja a partir da master entre o PR 3 e o PR 4 (P38).** As duas revisões do PR 3 apontaram que o portão pode fechar sem haver restauração, em dois ramos de
`MeuPontoApplication.attachBaseContext`: aparelho ainda não desbloqueado e `catch (Throwable)` ou pasta ilegível. Depois da P41, o erro inesperado sem a pasta de trabalho abre o app; continuam
fechando o aparelho não desbloqueado e a pasta que existe mas não pode ser lida, ou que não dá para saber se existe (spec §7.1). A decisão abaixo continua valendo. Sem a tela de parada e o reinício do PR 4, a `MainActivity` seguiria, e o primeiro
acesso ao banco lançaria `BancoBloqueadoException` (leitura de código, não executado). Resposta do dono, em 01/01/2027: "Mesclar o PR 3 e não publicar até o PR 4" (spec §8.3).

---

## O que se aproveita do PR #320

Branch `feat/c122-pr2-pecas-troca-segura`, a partir de `be2fc2a6`. Os commits misturam peças que ficam e que saem, então
**não há `cherry-pick`**: copia-se com `git show feat/c122-pr2-pecas-troca-segura:<caminho>` e adapta-se.

| Arquivo no #320 | Destino | Como |
| --- | --- | --- |
| `data/repository/RestauracaoLocalSegura.kt`: `LocaisRestauracao` | PR 1, `PastasRestauracao.kt` | Cópia adaptada: caem marca, guarda, descarte, diário e marcadores; entram os cinco nomes |
| Idem: `copiarParaODisco`, `sincronizarPastaNoDisco`, `OperacoesArquivo` | PR 1, `OperacoesDisco.kt` | Cópia adaptada: renomeação passa a `Files.move(ATOMIC_MOVE)` e guarda o motivo da recusa; sincronização por `FileChannel.force`, aceita na M1, e recusa vira erro, nunca só registro |
| Idem: `conferirPacote`, `exigirSemAuxiliarComDados` | PR 1 e PR 2 | Reescrita curta, com a mesma ideia |
| Idem: diário, fases, `trocarEstadoLocal`, `desfazerTroca`, marcadores, `recuperarRestauracaoInterrompida` | — | Não se aproveita |
| `data/repository/SubstituicaoSeguraBanco.kt`: `comprovadamenteAusente`, `tamanhoComprovado`, `comprovadamenteSemDados` | PR 1, `OperacoesDisco.kt` | **Copiar só as três funções**, trocando o log. O arquivo ainda traz o endurecimento da nuvem e não pode vir inteiro (decisão 5) |
| Idem: `fecharBancoParaTroca` e o resto do diff | C-132 | Fica na branch: aqui o banco nunca é fechado com o app vivo |
| `data/local/database/util/TrincoTrocaBanco.kt` e teste | — | Não se aproveita: o portão decide na partida. Da ideia fica "falhar na hora, nunca esperar" |
| `CenarioRestauracaoLocal.kt` (teste) | PR 1 | Cópia adaptada: retrato por hash, bancos reais, `-wal` órfão real |
| `TrocaEstadoLocalTest.kt`, `ProvaPositivaRestauracaoTest.kt`, `RecuperacaoRestauracaoTest.kt` | PR 1 e PR 2 | Reescrita: aproveitam-se as varreduras "queda em cada operação" e "operação que mente" e os casos de pacote inválido |
| `DiarioRestauracaoTest.kt` | PR 1, `ListaDoPacoteTest.kt` | Só os casos de arquivo truncado, com lixo e pasta no lugar do arquivo |
| `DevolucaoPastaNoDesfazerTest.kt` | — | Não se aproveita |
| `FechamentoBancoParaTrocaTest.kt`, `TransacaoDepoisDeFecharTest.kt`, mudança em `SubstituicaoSeguraBancoTest.kt` | C-132 | Ficam na branch |
| `2026-12-30-c122-revisao-de-desenho.md` | PR 0 | Copiar para a master: a spec nova a cita |

**Destino do #320:** fechar sem mesclar quando o dono aprovar a spec, com link para ela. **A branch fica**: a C-132
aponta para o commit `a570176d`, que só existe ali. Só é apagada depois da C-132 e com confirmação do dono.

**Destino da spec e do plano antigos:** levam no topo o aviso de substituídos (feito junto com este plano). Continuam no
repositório até o PR 5, porque registram o que o PR 1 mediu (`-wal` órfão, Room depois de fechar). No fechamento, o
resumo vai para o `PLANEJAMENTO.md` e os quatro documentos são apagados.

---

## PR 0 — Medições

Decisões P8 e P14: emulador já; aparelho com M1, M2 e M4 antes do PR 1 (feito) e o resto antes do PR 5. A rodada do
emulador é feita em branch e worktree próprios, com o app de medição
em `tools/medicao-c122/`, fora do build do app. O diretório é apagado no fechamento (Tarefa 5.5).

### Tarefa 0.1: emulador

Feito em 30 e 31/12/2026, no PR #330 (branch `chore/c122-medicoes`). Números em `tools/medicao-c122/RESULTADOS.md`; resumo na
spec §15.2 e o que eles acionam na §15.3.

- [x] API 36: M1 a M6, M8 e M10 a M12, com troca fria e quente da M4 e da M11, mais uma série extra de cada.
- [x] API 26: M1, M2, M3, M6, M10 e M12; M4 e M11 com troca fria e quente. Na M6, com os provedores das bibliotecas.
- [x] M9: portão nas duas APIs (2 rodadas limpas na 36, 1 ciclo por estado na 26) e `corrida` nas duas.
- [x] S15 com o embrulho completo da spec §7.4: 20 casos, nas duas APIs.
- [x] S15, banco de versão 99: com a opção de rebaixamento, é esvaziado mesmo com o embrulho completo; sem ela, a abertura falha e o arquivo
  fica intacto. Nas duas APIs.
- [x] S7 e S8, com telas do app de medição: a tela de parada não cria arquivo do app nem abre banco. As telas reais são da Tarefa 4.2.
- [x] M9, nenhum trabalho sobrevive, nas duas APIs. **O esperado não se confirmou:** com o portão aberto e uma tarefa nova enfileirada, nenhuma
  das antigas voltou a ter trabalho no `JobScheduler`; elas só rodaram com o processo vivo até o prazo. Uma partida que termina em Parada não
  enfileira nada, como esperado. Levado ao dono como P18 (spec §8.2 e §8.6).
- [x] **Primeira medição da P18, nas duas APIs** (31/12/2026 e 01/01/2027; números na spec §15.2). `UPDATE` e `REPLACE` devolvem o trabalho, `KEEP` não, e o prazo
  não mudou. Parou no caso 4 em espera: o `UPDATE` na partida da própria tarefa a deixou sem trabalho. Casos 4 sadio, 5 e 6 só na API 26, com período
  encurtado. O dono trocou a regra.
- [x] **Segunda medição da P18, nas duas APIs** (01/01/2027; números na spec §15.2): reparo em todo `ON_START`, sem espera. Partida sem tela boa em 20 de 20 por API, trabalho devolvido em 6 de 6
  (26) e 9 de 9 (36), contagem certa em 10 de 10. **Parou na (f), instalação nova:** perda em 3 de 10 (26) e 2 de 13 (36), e mais 6 execuções interrompidas com trabalho em cada. Na API 36, (b2), a (d)
  produzida e parte dos reparos de (f) são medidas "com empurrão", aceitas pelo dono com a ressalva. O dono trocou a regra de novo.

**Medição curta da P18, APIs 36 e 26, antes do PR 3: feita em 01/01/2027, no PR #340. Critério de parada não atingido.** Números e limites na spec §15.2. O detalhe de cada etapa está na spec §15.1, que vale em caso de dúvida. As etapas (a) e (c) não se repetem.

| Etapa | O que mede | n por API | Vale o critério de parada? | Empurrão na API 36 (P21) |
| --- | --- | --- | --- | --- |
| f | Instalação nova, com a espera | 20, e 20 do controle sem espera | Sim: qualquer perda | Só depois da primeira execução, para a conclusão, salvo se ela não sair sem ele |
| b | Entrega logo depois de o processo nascer pela tela (b1) e pouco antes de abrir a tela (b2) | 10 de b1 e 10 de b2 | Sim: qualquer perda | b2 precisou dele na segunda medição; b1 não |
| e | Uma vez por processo | 10 | Sim: prazo que muda | Não precisou |
| g | Reabrir com o prazo já vencido | 10, e 10 do controle só com `KEEP` | Sim: a que não fica boa | Se o sistema não soltar |
| h | Processo morto durante a espera | 3, e 3 do controle só com `KEEP` | Sim: a segunda abertura não repara | Se o sistema não soltar |
| d | Toda perda de (f), (b), (g) e (i), reaberta uma vez | Todas | Sim: a que não é reparada | Se o sistema não soltar |
| i | Colisão provocada perto do fim dos 10 s (P22) | 20 | **Não**, salvo perda que (d) não repara. Resíduo registrado; o número volta ao dono **antes do PR 3** | Só depois da primeira execução, salvo se ela não sair sem ele |

- [x] App de medição: `KEEP` em `Application.onCreate`; `UPDATE` só no primeiro `ON_START` do processo, 10 s depois (S26). Gravar a hora do `ON_START`, a do pedido, a da entrega e a do início e do fim da tarefa.
  Cópias de controle: a regra anterior, sem espera, para (f); só com `KEEP`, sem reparo, para (g) e (h); e a cópia sem agendamento de (b), como na spec §15.1.
- [x] Roteiro: `p18_revista.py` mata 8 s depois do pedido e conta 1, 0, 1 e 1 em (e). Passa a matar 15 s depois de o pedido da tela estar gravado e a contar 1, 0, 0 e 1. Feito em `p18_curta.py`.
- [x] (e) primeiro, por ser barata: uma vez por processo, não na rotação nem ao sair e voltar, e de novo num processo novo. Errou: rever o ponto do código antes do resto. **10 de 10 por API.** Na API 26, a coleta válida
  foi refeita depois da (i), porque a primeira foi abortada.
- [x] (f) Alternada com o controle, que tem de perder ao menos uma vez. **0 perdas em 20 por API;** o controle perdeu 8 de 20 (26) e 9 de 20 (36).
- [x] (b) Só conta a volta com a entrega a no máximo 4 s do `ON_START`. Uma perda fora disso também vale. **0 perdas nas duas APIs.** A (b2) da API 36 é toda com empurrão.
- [x] (g) Uma volta do controle antes das outras: com o processo vivo e o prazo vencido, ele pode rodar sozinho (spec §8.2), e então a etapa não prova o reparo. Depois, (g) e (h) completas. **(g): 10 de 10 por API,
  controle 0 de 11 (26) e 0 de 10 (36). (h): 6 de 6 (26) e 3 de 3 (36), controle 0 de 5 e 0 de 3.** O `RESULTADOS.md` não registra a volta isolada do controle de (g).
- [x] (i) Por último, à parte. Só conta a volta com a entrega ou o início a no máximo 2 s do pedido. Uma perda fora dessa janela não é a colisão provocada: vale como perda de (f) e para o PR 3 (spec §15.1). **20 voltas contadas por API, e a
  colisão não foi reproduzida: nenhum pedido pegou uma execução em andamento. Frequência de perda não medida.** Na API 26, a (e) válida e um complemento de (g) vieram depois dela.
- [x] (d) Toda perda: reparada em uma abertura. **Sem caso:** nenhuma perda com a regra nova.
- [x] API 36: primeiro sem empurrão; se o sistema não soltar, usar e anotar, por volta, em que momento estava ligado. Célula que não chega ao n nem assim é "não medida". **Usado na (b2)
  inteira e na conclusão de (h).**
- [x] **Critério (spec §15.1): NÃO foi atingido na medição, e por isso o PR 3 começa.** O texto a seguir é a regra que valia para a medição. Perda que (d) não repara, (g) ou (h) que não fica boa, prazo que muda ou célula "não medida": **parar e voltar ao dono. O PR 3 não começa.** Em (i), só a perda reparada **dentro da janela provocada** fica fora do critério: perda de (i) que (d) não repara, ou fora da janela, também para; e o número de (i), ou a falta dele, vai ao dono antes do PR 3. **Qualquer perda em (b) ou (f),
  mesmo reparada, também volta ao dono.** A única exceção é a colisão provocada de (i), por decisão dele (P22). Execução interrompida com trabalho só se conta (P20). Não aumentar a espera por conta própria.
- [x] Escrever o resultado em `RESULTADOS.md` e na spec §15.2, §16 (S25 e S26), §8.6, R12 e §18, e levar ao dono o número de (i). Spec revisão 13. Levado ao dono em 01/01/2027: **o PR 3 começa**, e a colisão fica
  registrada como não reproduzida, frequência de perda não medida.

Tarefa de biblioteca e descarte do `GeofenceWorker` não estão na M9: ficam na Tarefa 3.3.

### Tarefa 0.2: aparelho do dono

Duas rodadas, com o mesmo cuidado. **Rodada A, antes do PR 1 (P14): M1, M2 e M4. Feita em 31/12/2026**, com a M3, no SM-S948B (API 37). **Rodada B,
antes do PR 5: as outras, inclusive a M7.** O app de medição não toca nos dados do Meu Ponto.

Rodada A:

- [x] Backup antes, app de medição instalado e depois desinstalado, só ele.
- [x] M1, M2 e M3: como no emulador. M4: quente até 598 ms; fria na tabela da spec §15.3, com 2 voltas por caso (a spec pedia 5).
- [x] Uma volta passou de 5 s até a tela: levado ao dono, que decidiu seguir (P17).
- [x] `meuponto.db` e `-wal` do Meu Ponto com os mesmos hashes de antes; o backup não precisou ser restaurado.

Rodada B, antes do PR 5:

- [ ] `adb devices`; confirmar com o dono; espaço livre de pelo menos 2 GB.
- [ ] Backup, com o app parado: `adb shell am force-stop <pacote>` e depois
  `adb exec-out run-as <pacote> tar -cf - databases files no_backup > <arquivo>`; conferir o tar e anotar os hashes de
  `meuponto.db` e `-wal`. `<pacote>` é o da instalação do dia a dia (debug: `br.com.tlmacedo.meuponto.debug`).
- [ ] Instalar o app de medição, rodar as medições que faltam, trazer o resultado e desinstalar **só ele**.
- [ ] M7, só leitura. Forçar parada e abrir o app muda arquivos dele por uso normal; anotar. Já visto na rodada A: depois de reiniciar o
  aparelho, o app subiu sozinho e mexeu em `files/datastore`, em arquivos do Firebase e no `-shm`.
- [ ] Conferir que o Meu Ponto abre, com o mesmo `user_version`. Restaurar só se algo mudou fora do uso normal.

### Tarefa 0.3: resultado

- [ ] Ler o manifesto mesclado de **release** e comparar provedores e componentes com a spec §7.1 e §8.4 (S5).
- [x] Preencher a spec §15.2 e atualizar a §16 com o emulador (revisões 4 e 5).
- [x] Escrever a rodada A na spec §15.2 e §15.3 (revisão 8). O PR 1 está liberado.
- [ ] Completar as duas com a medição curta da P18 e com a rodada B. As três medições da P18 já estão lá (revisões 10, 11 e 13); falta a rodada B. Copiar a revisão de desenho para a master.
- [ ] M1, M2, M4, M6, M9, M10 ou M11 derrubadas: **parar** e levar ao dono com a mudança prevista na spec §15.1. Já aconteceu com a M4 (P17) e com
  a M9 (P18).

---

## PR 1 — Aplicação na abertura (não ligada)

Branch `feat/c122-aplicacao-na-abertura`. Pacote novo `data/local/restauracao/`. Nada é chamado pelo app. O código não
usa Hilt, Timber nem DataStore; só `ConferenciaDoBanco.kt` usa SQLite (spec §7.1).

**Criar:** `PastasRestauracao.kt`, `OperacoesDisco.kt`, `ListaDoPacote.kt`, `AplicacaoNaAbertura.kt`, `TrocaDoBanco.kt`,
`TrocaDePasta.kt`, `ConferenciaDoBanco.kt`, `AberturaConservadora.kt`.
**Alterar:** `di/DatabaseModule.kt`, só para extrair a montagem comum do `MeuPontoDatabase`, sem mudar comportamento.
**Criar (teste):** `CenarioRestauracao.kt`, `OperacoesDiscoTest.kt`, `ListaDoPacoteTest.kt`, `DecisaoNaAberturaTest.kt`,
`TrocaDoBancoTest.kt`, `TrocaDePastaTest.kt`, `ConferenciaDoBancoTest.kt`, `QuedaNaAplicacaoTest.kt`.

### Tarefa 1.1: pastas e operações de disco

```kotlin
/** O nome da pasta de trabalho é o estado (spec §5). [ativo]: o portão não abre enquanto ele existir. */
internal enum class EstadoRestauracao(val pasta: String, val ativo: Boolean) {
    PREPARANDO("preparando", false), PRONTO("pronto", true), APLICANDO("aplicando", true), CONFERINDO("conferindo", true),
    APLICADO("aplicado", false)
}

internal class PastasRestauracao(val banco: File, val arquivos: File, val trabalho: File) {
    fun de(estado: EstadoRestauracao): File
    /** Não usa applicationContext: em attachBaseContext ele é nulo (spec §7.1). */
    companion object { fun de(context: Context): PastasRestauracao }
}

/** Trocável nos testes: cada operação é um ponto de queda e de recusa. */
internal interface OperacoesDisco {
    /**
     * Atômica; nunca copia. Recusa qualquer destino que já exista, porque o sistema o substituiria sem erro (spec §7.3).
     * Depois sincroniza destino e origem. Lança com o motivo; [SincronizacaoRecusadaException] diz que a renomeação já
     * aconteceu e só a sincronização foi recusada.
     */
    fun renomear(origem: File, destino: File)
    fun criarPasta(pasta: File)
    fun apagarTudo(alvo: File): Boolean
    fun sincronizarArquivo(arquivo: File)
    fun sincronizarPasta(pasta: File)
}
```

- [ ] Testes: renomeia arquivo e pasta; recusa **qualquer** destino existente (arquivo, pasta vazia, pasta com arquivos) e nada
  muda; origem ausente lança; "não dá para ver" não é "não existe"; falha ao sincronizar **lança**
  `SincronizacaoRecusadaException`, com a renomeação já visível no disco.
- [ ] Falham → implementar → passam → commit.

### Tarefa 1.2: lista do pacote

```kotlin
internal data class ListaDoPacote(
    val tipo: TipoPacote,                      // COMPLETO, SO_BANCO
    val app: Int,
    val banco: BancoDaLista,                   // tamanho, sha256, userVersion
    val arquivos: Map<String, Long>,           // "comprovantes/2026/a.jpg" -> tamanho
    val aoConcluir: Set<AcaoAoConcluir>        // ONBOARDING_CONCLUIDO, LIMPAR_REFERENCIAS, REFAZER_RECALCULOS
)
internal sealed interface LeituraDaLista { data class Lida(val lista: ListaDoPacote) : LeituraDaLista; data class Ilegivel(val motivo: String) : LeituraDaLista }
```

- [ ] Testes: ida e volta; nome com espaço, acento, `;`, `%` e quebra de linha; cortada em **cada** byte é ilegível;
  linha trocada é ilegível; `formato` desconhecido; `total` errado; caminho com `..`, absoluto ou fora das quatro pastas
  é recusado; arquivo ausente; pasta no lugar do arquivo.
- [ ] Implementar → commit.

### Tarefa 1.3: decisão pelo nome

```kotlin
internal sealed interface ResultadoDaPartida {
    data object NadaAFazer : ResultadoDaPartida
    data object Aplicada : ResultadoDaPartida       // só depois de o banco novo abrir e passar
    data object NaoConcluida : ResultadoDaPartida   // `preparando/`: interrompido ou recusado
    data class Parada(
        val motivo: MotivoParada, val estado: EstadoRestauracao?, val item: ItemRestaurado?, val detalhe: String
    ) : ResultadoDaPartida
}

/** Nunca lança: todo Throwable vira resultado (spec §7.4). [codigoDoApp]: versionCode; [versaoDoBanco]: a deste app. */
internal fun aplicarRestauracaoPendente(
    pastas: PastasRestauracao, codigoDoApp: Int, versaoDoBanco: Int, disco: OperacoesDisco,
    conferirBanco: () -> ResultadoDaConferencia
): ResultadoDaPartida
```

- [ ] `DecisaoNaAberturaTest`: a tabela da spec §7.2 escrita à mão, com as 32 combinações dos cinco nomes. Dois nomes, nome
  desconhecido, ou conteúdo em `antigo/` com `preparando/` ou `pronto/`: Parada, sem nada movido nem apagado (retrato por
  hash). `antigo/` **vazia** não é contradição.
- [ ] `pronto/` recusado por: lista ilegível, foto a menos, a mais ou cortada, hash do banco, auxiliar ao lado, versão do
  banco maior **ou menor** que a do app, ou `app` da lista diferente do instalado, mesmo com a mesma versão do banco (P11).
  Todos: `preparando/`, estado antigo idêntico.
- [ ] Recusa ao renomear `pronto/` para `preparando/` é **Parada**, não abertura. Pasta de trabalho que não pode ser listada
  também. `OutOfMemoryError` numa operação é Parada na mesma chamada. Ressalva (P41, spec §7.1): antes de identificar o estado e sem a pasta
  de trabalho, o app abre, com o erro no log.
- [ ] A partida sincroniza `restauracao_local/` antes de agir com `preparando/`, `pronto/`, `aplicando/` e `conferindo/`; em
  `aplicando/`, também as seis pastas das renomeações (spec §7.3). Recusa: Parada, nada movido. Vale também para
  `preparando/`, com as pastas oficiais intactas (P13). Em `aplicado/` a recusa não fecha o portão.
- [ ] Sem pasta de trabalho: nenhuma criação de arquivo.
- [ ] Implementar → commit.

### Tarefa 1.4: o banco, em etapas

```kotlin
/** Deduzida do disco, nunca gravada (spec §7.3). */
internal sealed interface EtapaDoBanco {
    data object Intacto : EtapaDoBanco                             // B0
    data class Saindo(val proximo: String) : EtapaDoBanco          // B1: auxiliar antigo ainda no lugar, esperado
    data object Vazio : EtapaDoBanco                               // B2
    data object Trocado : EtapaDoBanco                             // B3
    data class ForaDaSequencia(val detalhe: String) : EtapaDoBanco // todo o resto: Parada, nada é movido
}
```

- [ ] `TrocaDoBancoTest`: as 8 combinações de `meuponto.db` × subconjuntos de auxiliares no lugar oficial e em `antigo/`. As
  válidas (B0 a B3) são escritas à mão; **todas as outras** dão `ForaDaSequencia`, com o disco idêntico. Inclui auxiliar
  posterior já em `antigo/` com um anterior ainda no lugar.
- [ ] Ordem: `meuponto.db`, `-wal`, `-journal`, `-shm`, novo. Um teste observa o disco **entre** as renomeações e falha se o
  `meuponto.db` antigo aparecer no lugar oficial sem um auxiliar que já saiu.
- [ ] A tabela de queda da spec §7.3, linha a linha, com `-wal` real com dados (imagem copiada com a conexão aberta): o
  banco antigo abre de `antigo/banco/` com esses dados. Repetir com um `-journal` real.
- [ ] Banco recriado com o portão fechado, e banco antigo ausente dos dois lados: Parada, nada movido.
- [ ] Implementar → commit.

### Tarefa 1.5: as pastas

- [ ] `TrocaDePastaTest`: as 12 combinações para cada pasta, também com pasta **vazia** no lugar oficial e em `antigo/`
  (conta como existente), e a tabela de queda da spec §7.3. As fora da tabela são Parada, com o disco idêntico. Item
  trocado, ou guardado, com o anterior por trocar: Parada.
- [ ] Casos próprios: pasta que não existia; arquivo no lugar de pasta vai para `antigo/`; `SO_BANCO` não toca nas pastas;
  `datastore` com arquivo regravado e arquivo a mais é aceita; foto cortada é Parada.
- [ ] **`datastore` recriada:** recusa em "pôr a nova", pasta recriada, nova partida: a recriada vai para
  `antigo/datastore-recriada-1` e a troca conclui. O mesmo quadro em `comprovantes` é Parada.
- [ ] **Zero, uma e várias recriadas** (tabela da spec §7.3, linha a linha, com `k` = 0, 1 e 3). Duas recriações seguidas: a segunda vai
  para `datastore-recriada-2`, a troca conclui e as duas continuam em `antigo/`, com o conteúdo intacto. Queda antes e depois de mover:
  a retomada escolhe o mesmo nome ou o seguinte, sem substituir nada. Mover sem sincronização, com nova recriação: as quatro
  combinações depois da queda de energia concluem.
- [ ] Recriada sem `antigo/datastore`, em `SO_BANCO`, ou com nome fora do padrão (`-0`, `-01`, `-x`): Parada, com o disco idêntico.
- [ ] Implementar → commit.

### Tarefa 1.6: conferência do banco novo

- [ ] `ConferenciaDoBancoTest`, com o Room real: banco bom passa; banco de versão menor migra; danificado, sem versão,
  ausente, vazio, de versão maior e migração que lança **não passam**, e em nenhum deles um arquivo é apagado ou criado
  (S15). Antes, um teste mostra que a abertura comum **esvazia** o banco danificado na mesma abertura e ainda responde "ok".
- [ ] Repetir no código do app o que a medição mostrou no app à parte: folha de tabela e folha de índice danificadas, com o esquema
  bom (abre, o `quick_check` acusa, arquivo intacto); `onCreate` que lança num banco sem versão, com e sem dados;
  `allowDataLossOnRecovery` falso.
- [ ] **Banco de versão maior pela montagem real** (spec §7.4, S15): um banco com linhas e versão 99, aberto pela abertura conservadora feita com
  a função comum. A abertura falha, as linhas continuam lá e o arquivo é o mesmo por hash. Controle: o mesmo banco, com
  `fallbackToDestructiveMigrationOnDowngrade`, é esvaziado mesmo com o embrulho. A opção só pode aparecer em `DatabaseModule`, nunca na
  função comum: é ela, e não o embrulho, que decide.
- [ ] Banco ausente ou de 0 byte é recusado **antes** de abrir: nenhum arquivo nasce. Um arquivo de 12.288 bytes sem versão, posto no
  lugar oficial em `conferindo/`, é Parada em duas partidas seguidas e não muda (spec §7.4).
- [ ] Os quatro bancos errados da spec §7.4: em `pronto/` e em B3, texto trocado, índice incoerente e `-wal` ao lado são recusados
  pelo hash ou pelo auxiliar. `-wal` estragado em `conferindo/`: as linhas do pacote continuam todas lá.
- [ ] Falha ao abrir é tentada duas vezes pela biblioteca, com 500 ms entre elas (spec §15.3): a migração que lança roda duas
  vezes e a cópia continua na versão anterior.
- [ ] `getApplicationContext()` nulo no contexto recebido: continua funcionando.
- [ ] Queda antes de abrir, no meio da migração (imagem copiada com a transação aberta), depois de migrar e antes da
  renomeação: a abertura seguinte conclui.
- [ ] Em `conferindo/`, hash diferente da lista e `-wal` ao lado não são falha. Em `aplicando/`, são.
- [ ] Implementar → commit.

### Tarefa 1.7: queda e recusa em todos os pontos

- [ ] `QuedaNaAplicacaoTest`: conta as operações de uma aplicação inteira, inclusive a conferência, e, para cada uma, cai
  **antes** e **depois**; chama de novo; exige estado novo inteiro e estado antigo inteiro em `aplicado/antigo/`.
- [ ] Queda dupla em todos os pares. Recusa em cada operação: Parada ou pacote recusado, nada apagado; sem a recusa, conclui.
- [ ] Recusa em cada **sincronização**, e queda entre renomear e sincronizar: Parada na mesma partida (na queda, processo
  encerrado); a partida seguinte sincroniza **antes** da primeira renomeação e conclui. Em `conferindo/` para `aplicado/`, a
  primeira partida fica fechada e a seguinte abre.
- [ ] **Uma renomeação a menos** (spec §7.3): depois de cada recusa de sincronização, devolver o disco ao estado de antes daquela
  renomeação, como numa queda de energia, e abrir de novo. Sempre conclui, ou, em `preparando/`, abre com o estado antigo.
- [ ] Repetir em `COMPLETO`, `SO_BANCO` e sem pastas antigas.
- [ ] Suíte completa → commit → PR.

**Aceite:** enumerações verdes; `rg "aplicarRestauracaoPendente" app/src/main` só acha a definição.

---

## PR 2 — Preparo (não ligado) e limpeza na exclusão de conta

Branch `feat/c122-preparo`.

**Criar:** `data/local/restauracao/LeitorDeZipConferido.kt`, `PreparoRestauracao.kt`, `MigracaoDoPacote.kt`,
`TravaRestauracao.kt`.
**Alterar:** `data/repository/BackupRepositoryImpl.kt` (extrair, sem mudar comportamento, validação de nome e manifesto e
`normalizarStatusLegadosChamados`), `data/service/LimpezaDadosUsuario.kt`, `domain/usecase/backup/TextoBackupLocal.kt`,
a tabela de textos do assunto, `res/values/strings_dom_backup_local.xml` e `res/values/strings_backup.xml` (só a chave da P15).
**Criar (teste):** `LeitorDeZipConferidoTest.kt`, `PreparoRestauracaoTest.kt`, `QuedaNoPreparoTest.kt`,
`MigracaoDoPacoteTest.kt`, `TravaRestauracaoTest.kt`. **Alterar (teste):** `LimpezaDadosUsuarioTest.kt`.

### Tarefa 2.1: ZIP cortado

- [ ] Caracterizar (S10): ZIP cortado em cada fronteira de entrada lido por `ZipInputStream`. Se o corte **for**
  percebido, relatar e dispensar o leitor.
- [ ] Testes do leitor: inteiro; cortado em cada fronteira, no índice e no registro final; com comentário; quantidade
  divergente; ZIP64.
- [ ] Implementar → commit.

### Tarefa 2.2: extração direta e espaço

- [ ] **Que arquivo é este** (spec §6.3), numa função só, que a tela usa no PR 5: ZIP, `.db` solto ou inválido, pelo começo do
  conteúdo. Texto, imagem, arquivo menor que o cabeçalho e arquivo vazio são recusados com `ZIP_INVALIDO` ou `ARQUIVO_VAZIO`,
  **sem criar `preparando/`**, sem apagar uma sobra que já existia e com a trava livre. `.db` com nome `.zip`, e o contrário, seguem o
  conteúdo. Começo certo e resto ruim: falha do preparo, `preparando/` apagada.
- [ ] A chave do aviso do `.db` solto (P15) nasce aqui, em `res/values/strings_backup.xml`; a redação final sai na Tarefa 4.0 e o uso é
  do PR 5.
- [ ] Testes: banco e fotos chegam idênticos; nenhuma cópia do pacote em `cache/` ou na pasta de trabalho; caminho
  inseguro, manifesto errado, vazio, sem banco; byte trocado dentro de uma entrada (CRC); entrada `-wal` no ZIP é ignorada; `.db` solto vira `SO_BANCO`; pouco espaço antes e durante; cancelamento no
  meio apaga `preparando/`. Em todos os erros, hashes oficiais iguais e **banco ainda aberto e consultável**.
- [ ] Implementar; `ensureActive()` no laço de cópia → commit.

### Tarefa 2.3: migração do banco do pacote, na cópia (P3)

- [ ] `integrity_check` continua no passo 5: índice que não combina com a tabela é "backup inválido". Versão de banco maior que a do
  app é recusada antes de o Room abrir o arquivo.
- [ ] Provar S6: a abertura conservadora do PR 1, com caminho absoluto, abre, migra e não toca em `databases/meuponto.db`,
  que está aberto pelo Room do app. Remove o `.lck` que a biblioteca cria em `cache/`.
- [ ] Testes: banco de versões antigas com schema versionado chega à 80; migração que falha é falha do preparo; depois de
  fechar não há auxiliar com dados; instância do pacote e instância do app abertas juntas não se misturam.
- [ ] **Não confiar no fechamento** (spec §6, passo 7): com um `-wal` de 0 byte e um `-shm` postos ao lado do banco do pacote depois de fechar, como
  ficou no aparelho, o preparo remove os dois e `pronto/` passa na conferência. `-wal` ou `-journal` com dados é falha do preparo.
- [ ] Falha de migração: hashes oficiais iguais, `preparando/` apagada, trava solta, app em uso, mensagem própria.
- [ ] App atualizado depois de `pronto/`: pacote recusado, estado antigo idêntico. App atualizado com `aplicando/`: o banco é
  trocado e migrado em `conferindo/`; se falhar, Parada com `antigo/` inteira (cenário com o PR 1) → commit.

### Tarefa 2.4: lista, confirmação e queda

```kotlin
@Singleton
class PreparoRestauracao @Inject constructor(...) {
    /** Passos 1 a 9 da spec §6. Falha: nada mudou e a trava foi solta. */
    suspend fun preparar(origem: InputStream, tamanho: Long?, primeiroUso: Boolean): Result<Unit>
    /**
     * Passo 10, só a renomeação. Sucesso: a trava NÃO é solta; quem chama encerra o processo. Sincronização recusada depois
     * de renomear também é sucesso aqui: `pronto/` existe e a abertura decide (spec §6).
     */
    suspend fun confirmar(): Result<Unit>
    suspend fun descartar()
}
```

- [ ] Testes: lista bate com os bytes finais; impressões digitais saem antes da lista; `aoConcluir` conforme tipo e
  primeiro uso; pasta ausente vira vazia; recusa com cada estado ativo, com exclusão de conta em andamento e sem
  `databases/meuponto.db` (S19: no primeiro uso ele existe); `antigo/banco/` nasce vazia; `preparando/` e `aplicado/` que
  sobraram são apagadas antes, **depois** de sincronizar `restauracao_local/`; a recusa em sincronizar ou apagar impede o começo.
- [ ] Sincronização recusada: no passo 1, falha com a mensagem própria do aparelho que não confirma a gravação (spec §14; a redação
  final sai na Tarefa 4.0); até o passo 9, falha do preparo, `preparando/` apagada e nada mudou; no passo 10, com
  `pronto/` já no disco, o processo é encerrado.
- [ ] `QuedaNoPreparoTest`: queda antes e depois de cada operação, seguida de `aplicarRestauracaoPendente` (PR 1): antigo
  inteiro até `pronto/`, novo inteiro depois.
- [ ] Implementar → commit.

### Tarefa 2.5: trava e exclusão de conta

- [ ] `TravaRestauracaoTest`: segunda falha na hora; confirmação bem-sucedida não solta; falha e cancelamento soltam; o
  estado observável (`LIVRE`, `LOCAL`, `NUVEM`) acompanha.
- [ ] `LimpezaDadosUsuarioTest`: `preparando/` e `aplicado/` somem; falha ao apagar entra nas essenciais; pasta ausente não é
  falha; `exclusao_conta_em_andamento` continua lá; com `conferindo/` no lugar de
  `aplicado/` e as tabelas vazias, a partida abre o app e a retomada termina.
- [ ] `apagarDados()` ganha o passo `pasta:restauracao_local`. É a única parte em uso neste PR → commit.
- [ ] Suíte completa → PR.

---

## PR 3 — Partida, portão e entradas em segundo plano

Branch `feat/c122-portao`. O portão fica ligado e inerte: enquanto nada cria `pronto/`, ele não fecha por restauração. Pode fechar sem ela em dois ramos da partida, e por isso
**nada é publicado entre este PR e o PR 4** (P38, Mapa dos PRs). Sem tela.
**O reparo da P18 vale já no uso normal:** na primeira abertura de tela de cada processo, 10 s depois, as cinco periódicas são reenfileiradas com `UPDATE`.

**Não começa sem a medição curta da P18** (Tarefa 0.1) feita e dentro do critério. **Cumprido em 01/01/2027 (PR #340); o dono decidiu começar este PR.**

**Processo que nasce antes do desbloqueio (P39): não reproduzido.** O dono pediu para reproduzir no emulador antes de decidir. Na API 36 o processo não nasceu com o aparelho bloqueado, e o `BOOT_COMPLETED`
criou um processo novo, com o portão aberto. Não foram tentados root nem push real de FCM. Fica o risco R14, sem mudança de código; a correção preventiva sugerida pela revisão não foi adotada nem
decidida (spec §7.1).

**Criar:** `data/local/restauracao/PortaoDaPartida.kt`, `PortaoDoBanco.kt`, `FabricaConformePortao.kt`.
**Alterar:** `MeuPontoApplication.kt`, `di/DatabaseModule.kt:50-58`, `presentation/widget/MeuPontoWidget.kt` (os 8
receptores), `presentation/widget/WidgetRegistrarPontoActionCallback.kt`, `data/service/wear/WearSyncListenerService.kt`,
`data/receiver/GeofenceBroadcastReceiver.kt`, `receiver/LembreteAlarmReceiver.kt`, `receiver/ReagendarLembretesReceiver.kt`,
os dois receptores de debug, `worker/AgendadorTarefasApp.kt` e `worker/TrashCleanupWorker.kt` (P18). `data/service/MeuPontoFirebaseMessagingService.kt` ganha só um teste que fixa que não muda.

### Tarefa 3.1: portão

```kotlin
/** Decidido uma vez por processo, em attachBaseContext. Sem Hilt: existe antes dele. */
object PortaoDaPartida {
    val estado: EstadoDoPortao                 // Aberto, Fechado(motivo)
    internal fun decidir(resultado: ResultadoDaPartida)
    @VisibleForTesting internal fun redefinir()
}
class BancoBloqueadoException : IllegalStateException(...)
internal class FabricaComPortao(private val real: SupportSQLiteOpenHelper.Factory) : SupportSQLiteOpenHelper.Factory
```

- [ ] Antes de `decidir`, o estado é **fechado**: uma ordem de partida inesperada falha para o lado seguro.
- [ ] Testes com Room real e portão fechado: DAO, `withTransaction`, `Flow`, `DatabaseCheckpointManager` e
  `ImpressaoDigitalDadosBackup` falham em até 5 s e nenhum arquivo nasce em `databases/`. Portão aberto: Room igual ao de
  hoje (modo WAL, migrações e downgrade).
- [ ] Os testes existentes que montam o Room do app passam a abrir o portão num ponto só → implementar → commit.

### Tarefa 3.2: partida

- [ ] Testes com a `MeuPontoApplication` real no Robolectric: `pronto/` montado antes de criar a aplicação termina
  `aplicado/`, com o portão aberto **só depois** da conferência; banco novo que não abre fecha o portão e mantém `antigo/`;
  `aplicando/` impossível fecha; com o portão fechado, `super.onCreate()` não roda (S7) e `files/` não ganha arquivo;
  aparelho bloqueado fecha com `AGUARDANDO_DESBLOQUEIO`; exceção inesperada não derruba o processo: sem a pasta de trabalho o app abre; com ela, ou
  sem dar para saber, fecha com `ERRO_INESPERADO` (P41, spec §7.1).
- [ ] `attachBaseContext`: desbloqueio → `aplicarRestauracaoPendente` → `PortaoDaPartida.decidir`. `onCreate`: portão
  fechado retorna, com `@SuppressLint("MissingSuperCall")` e o motivo em comentário.
- [ ] Motivo da Parada em memória e em `android.util.Log`; nenhum arquivo de registro → commit.

### Tarefa 3.3: WorkManager (apontamento 1 do Codex)

```kotlin
/** Escolhe ao criar cada tarefa. A configuração é lida uma vez por processo, às vezes antes da injeção. */
internal class FabricaConformePortao(
    private val portao: () -> EstadoDoPortao,
    private val fabricaDoHilt: () -> WorkerFactory?      // nulo enquanto o lateinit não foi preenchido
) : WorkerFactory()
```

- [ ] **Primeiro, o teste que falha hoje:** `MeuPontoApplication` com o portão fechado, `onCreate` sem `super`, e leitura de
  `workManagerConfiguration`. Um caso com `pronto/` que não pode ser aplicado nem recusado, outro com `aplicando/`
  parado. Deve lançar `UninitializedPropertyAccessException` com o código atual.
- [ ] Partida simulada: `WorkManager.getInstance(app)` com o portão fechado inicia sem lançar.
- [ ] Fábrica: portão fechado, classe do app ou de biblioteca → `retry`; `GeofenceWorker` → `failure`, sem ponto criado
  depois (P9); aberto e sem injeção → `retry`; aberto e injetado → `HiltWorkerFactory`, inclusive quando ela devolve nulo.
  Uma configuração lida antes da injeção serve depois dela.
- [ ] **Parada resolvida:** partida com o portão aberto chama `scheduleNow`, que redesenha os widgets e avisa o relógio. **Ele não resgata as outras
  tarefas** (medido, spec §8.2); quem as repara é a primeira abertura de tela do processo, no item da P18, abaixo. A chamada no passo 4 da spec §7.6 só entra no PR 4: aqui o teste a faz direto.
- [ ] **Partida que termina em Parada:** o app não enfileira nada. É o esperado, e o teste o fixa (R5, R12).
- [ ] **Reparo das periódicas (P18, spec §8.6), em commit próprio.** Primeiro os testes. Em `AgendadorTarefasAppTest`, `verificarPeriodicos` aceita qualquer política:
  passa a exigir `KEEP` nas cinco em `agendar`, com e sem `dadosPreservados`. Este passa com o código de hoje e fixa que a partida não repara. O teste novo, que falha
  hoje: `repararPeriodicas()` enfileira as mesmas cinco com `UPDATE`, nada além delas, e uma falha em uma não impede as outras.
- [ ] `AgendadorTarefasApp.repararPeriodicas()`: os mesmos pedidos de `agendar`, montados num lugar só, com a política por parâmetro. `TrashCleanupWorker.schedule` tem o
  `KEEP` embutido: recebe a política, com `KEEP` como padrão, e o KDoc passa a explicar as duas. Nomes, períodos e condições não mudam.
- [ ] Chamada em `MeuPontoApplication.acompanharSegundoPlano`, no `onStart` do observador que já existe (esboço na spec §8.6): um booleano em memória, marcado no primeiro `onStart`; depois, no
  `applicationScope` (fora da thread principal), a espera de 10 s, a guarda e o pedido. **`marcadorExclusao.existe()` é lido depois da espera**, logo antes do pedido: a exclusão cancela as tarefas e as
  recoloca no fim. Nada em `MainActivity`, nada em disco. O valor da espera é 10 s: a medição curta o confirmou só na amostra dela, com tarefa vazia (S26).
- [ ] O comentário do código diz por que a espera existe. O KDoc da classe registra a retirada de um `delay(1000)` na 12.0.0, por outro motivo: sem a explicação, ela parece sobra.
- [ ] A espera é só a constante privada `ESPERA_DO_REPARO`, sem campo para teste. O `applicationScope` é `private val`, criado na própria classe com `Dispatchers.IO`, sem injeção: o relógio virtual não o alcança sozinho.
  O teste o troca por reflexão, depois de criar a aplicação e antes de abrir a tela, por um escopo com `StandardTestDispatcher`, e avança 10 s. Nada muda no código do app. **Não experimentado no Robolectric.** Os testes Robolectric que não trocam a `application` já criam a `MeuPontoApplication` real, e várias a trocam (14 classes em 01/01/2027, 5 delas citando a C-116)
  por uma vazia porque a real abre o Room em segundo plano (C-116, por exemplo `BackupSimulacaoVersaoTest`): o teste novo precisa isolar isso. Se não funcionar, voltar à spec §8.6 antes de acrescentar campo ou injeção.
- [ ] Teste de **partida sem tela:** a `MeuPontoApplication` criada no Robolectric, sem Activity, chama `agendar` uma vez e `repararPeriodicas` nenhuma. O mesmo na partida que
  vem de uma Parada resolvida em segundo plano.
- [ ] Teste de **abertura:** a primeira tela do processo chama `repararPeriodicas` uma vez, e só depois da espera. **Não repetem:** recriar a tela (rotação), outra tela do app por cima, e sair e voltar com o
  processo vivo. Abrir com estado salvo num processo novo repara. Com o portão fechado, nenhuma chamada.
- [ ] Teste da **guarda depois da espera:** exclusão de conta pendente já na abertura, e exclusão marcada durante a espera: nenhuma chamada nos dois casos.
- [ ] Teste: `agendar` e `repararPeriodicas`, em qualquer ordem, deixam uma tarefa de cada nome.
- [ ] As filas de chamados e de fotos continuam em `KEEP` neste PR. A troca delas é do PR 4, passo 4.
- [x] Que o trabalho volte de verdade ao `JobScheduler` é matéria das medições da Tarefa 0.1, por amostra. **Conferência deste PR, no emulador (APIs 36 e 26), com o
  app de verdade:** depois de abrir uma tela com o portão aberto e de passar a espera, `dumpsys jobscheduler` mostra trabalho para cada uma das cinco periódicas (spec §8.6). **Incluir a instalação nova**,
  com as cinco juntas: a medição usou uma tarefa só, vazia, e a espera pode ser curta para as de verdade. Se alguma se perder: parar e levar ao dono. Interrompida com trabalho: registrar quantas (P20; o dono confirmou em 01/01/2027, à tarde, que vale também aqui, no app real). Fica
  registrada no PR; não é teste automatizado.
  **Feita em 01/01/2027, APK do commit `1be7a909`** (números e limites na spec §15.2). Emulador, instalação nova, 5 voltas por API: aos 30 s as cinco tinham trabalho em 5 de 5, nas duas APIs; reparo uma vez por
  processo; nenhum `FATAL EXCEPTION`. **Antes do reparo faltava trabalho** em periódicas `ENQUEUED`: aos ~4 s, em 1 de 4 voltas legíveis (API 36) e em 4 de 5 (API 26); em mais 5 voltas na API 26, com retrato
  logo antes do reparo, nas 5. Não foi observado se voltariam sem ele. Este registro não traz quantas execuções foram interrompidas com trabalho (P20).
  **Levado ao dono em 01/01/2027 (P40):** "Não conta; seguir".
- [ ] O projeto não tem `work-testing`: testar as tarefas direto e deixar a repetição real para a M9 e o aparelho (S9).
- [ ] Implementar → commit.

### Tarefa 3.4: receptores, serviço e widgets

- [ ] Um teste por linha da tabela da spec §8.3 (as telas ficam no PR 4), cada um conferindo que nada foi criado em `files/`
  e `databases/`.
- [ ] Os quatro receptores e `WearSyncListenerService` trocam `@AndroidEntryPoint` por `EntryPointAccessors`, depois de
  conferir o portão. Antes da troca, fixar em teste o comportamento de hoje com o portão aberto.
- [ ] Os 8 receptores de widget conferem em `onReceive`, antes de `super`, numa classe base comum: `onUpdate` sozinho não
  cobre remoção nem mudança de tamanho.
- [ ] `GeofenceBroadcastReceiver` não enfileira. O relógio recebe a resposta sem passar pelo caso de uso que lê o banco.
  A resposta leva `--:--` (`VALOR_SEM_DADO`) em `trabalhado`, `saldo_dia` e `saldo_atual`, e `em_expediente` fica ausente (P37, spec §8.3). Os saldos saem em vermelho no relógio até a **C-152**, que exige versão nova do app dele.
- [ ] Suíte completa → PR.

**Aparelho (PR 3):** backup; instalar por cima; o app abre normal; widget, relógio, lembrete e uma tarefa em segundo plano
com o app fechado (`cmd jobscheduler run`) funcionam. Abrir o app, esperar mais de 10 s e conferir; repetir com o processo morto e com o processo vivo: as cinco periódicas têm trabalho no
`JobScheduler` (`dumpsys jobscheduler`) (P18). Com o app fechado, o alerta de jornada roda e continua com trabalho para o período seguinte. Restaurar e conferir hashes.

**Feito no aparelho em 01/01/2027, em parte** (APK do commit `1be7a909`): backup, instalação por cima e restauração com hashes iguais; o app abriu normal, com o portão aberto; as cinco periódicas `ENQUEUED`,
com `generation` 1 e um trabalho no sistema cada; sair e voltar no mesmo processo não repetiu o reparo; nenhuma queda. **Acompanhamento, pendente desde 01/01/2027:** widget, lembrete com o app fechado,
reinício e relógio.

---

## PR 4 — Tela de parada, notificação e avisos

Branch `feat/c122-telas`. Ligado e inerte quanto à restauração. **É este PR que libera a publicação** (P38): traz a tela de parada e o reinício que faltam nos dois ramos em que o portão fecha sem restauração.

### Tarefa 4.0: mockup (antes de qualquer código deste PR)

- [x] T1 a T6 desenhadas juntas e **aprovadas pelo dono em 01/01/2027**, com as respostas P23 a P35. Valem os textos finais da spec §14. Este PR traz
  T1 a T4; T5 e T6 são do PR 5.
- [x] **Antes do código da T1**, mostrar ao dono (mockup) a T1 com "Tentamos agora e ainda não deu certo.". **Cumprida em 01/01/2027, à noite:** ele viu o Claro com fonte
  normal e 2,0×; o Escuro 1 já existia, com fonte normal. Resposta sobre a fonte 2,0×: **"Aceitar que role"** (P36, spec §14). O código da T1 não espera mais nada do dono.

**Criar:** `data/local/restauracao/ConclusaoDaRestauracao.kt`, `DiagnosticoRestauracao.kt`, `NotificacaoDeParada.kt`;
`presentation/restauracao/RestauracaoParadaActivity.kt`, `RestauracaoParadaConteudo.kt`, `AvisoRestauracao.kt`.
**Alterar:** `MeuPontoApplication.kt`, `domain/service/MigracaoManager.kt` (desmarcar), `AndroidManifest.xml`,
`presentation/MainActivity.kt`, `presentation/bloqueio/BloqueioActivity.kt`, `presentation/widget/WidgetConfigActivity.kt`,
`presentation/util/AppRestartHelper.kt` (função nova; a atual não muda), `worker/ChamadoSyncScheduler.kt` e
`worker/CloudImageSyncScheduler.kt` (troca com `REPLACE`, P18), `res/values/strings_backup.xml`,
`presentation/components/botoes/Botoes.kt` (`BotaoPrincipal` com `ocupado`), `presentation/util/ChamadoShareUtils.kt` (`SUPORTE_EMAIL` visível no módulo).

Textos só em `strings_backup.xml`, com chaves novas: `backup_restauracao_nao_concluida` já existe e é da nuvem. "Entendi" reaproveita `backup_entendi`.

### Tarefa 4.1: depois de aplicar

- [x] **Bifurcação pelo estado da partida** (tabela da spec §7.6), escrita num lugar só. Passos 1 e 2 só com `aplicado/`. Com
  `preparando/` ou pasta vazia, só o passo 4; `executarMigracoesPendentes()` roda como em qualquer partida normal.
- [x] **Teste de `preparando/` com `pacote.lista` completa**, com as três ações na lista. As marcas de `files/datastore/migracoes`
  já estão feitas, para a partida normal não ter recálculo próprio a rodar. Depois da partida: `meuponto.db` e auxiliares byte a
  byte iguais; marca do primeiro uso, referências de backup e marcas de migração iguais; nenhuma ação chamada; `preparando/`
  idêntica por hash; `scheduleNow` chamado uma vez. Depois do "Entendi": `preparando/` apagada, sem esperar ação nenhuma, e o
  banco ainda igual. Repetir com o pacote recusado de `pronto/`.
- [x] No mesmo cenário, com uma marca de migração faltando: ela roda uma vez, como numa partida sem `restauracao_local/`, e nenhuma
  outra marca é desfeita.
- [x] `ConclusaoDaRestauracaoTest`, com `aplicado/`: ordem da spec §7.6 numa corrotina só; `executarMigracoesPendentes()` espera
  as ações; em `SO_BANCO` os recálculos de ponto rodam de novo e o apelido do backup não muda; repetir as ações duas vezes dá o
  mesmo resultado; `pacote.lista` só some com todas feitas; `conferindo/` sem a lista conclui; `scheduleNow` roda também com
  `preparando/`, com a pasta de trabalho vazia (que é removida depois) e quando um passo anterior falha; não roda com o portão
  fechado; falha numa ação a repete na próxima partida; sem a lista, nada é refeito (S20).
- [x] **Passo 4, filas avulsas (P18).** Testes primeiro: a partida que encontrou `restauracao_local/` troca chamados imediato e fila de fotos com `REPLACE`, uma vez
  cada; sem a pasta, nenhuma troca; com chamados desabilitados, backup desligado ou exclusão de conta pendente, a fila correspondente não é trocada.
- [x] A troca é uma chamada à parte, usada só no passo 4. `agendarSyncImediato` e `enqueue` continuam em `KEEP`, com teste que o fixa: o `REPLACE` no uso normal cortaria
  envios em andamento. O resultado é o mesmo se `AgendadorTarefasApp.agendar` rodar antes ou depois do passo 4.
- [x] **Conferência no emulador, com o app de verdade (spec §8.6):** depois de uma restauração, `dumpsys jobscheduler` mostra trabalho para as duas filas que
  tinham item a enviar. Incluir uma partida iniciada pelo trabalho da própria fila com `restauracao_local/` no disco, caso não medido (spec §8.6): se a fila ficar sem
  trabalho, parar e levar ao dono. Registrada no PR; não é teste automatizado. **Feita em 02/01/2027, API 36, numa volta só:** a troca funcionou com a partida iniciada pela própria fila.
- [x] O "Entendi" também espera essa troca. Se ela falhar ao enfileirar, a pasta fica e a partida seguinte repete. As periódicas não entram aqui: são
  reparadas na primeira abertura de tela do processo (PR 3), e o passo 4 em segundo plano não as repara.
- [x] `antigo/` só sai em `aplicado/`, depois de `restauracao_local/` ser sincronizada; se o sistema recusar, fica para a
  próxima partida e o app abre; limpeza que falha não impede a abertura.
- [x] `preparando/` encontrada na partida só é apagada no "Entendi"; o diálogo não fecha de outro jeito (voltar, toque fora), e o
  "Entendi" espera os passos do estado (só o 4 com `preparando/`; 1 a 4 com `aplicado/`). Apaga só a pasta do estado encontrado.
  Queda antes de enfileirar: a pasta ainda existe e a partida seguinte enfileira.
- [x] Aviso: decidido na partida; concluída só com `aplicado/`, não concluída só com `preparando/`, as duas sem data do backup (P23), nenhum
  com a pasta vazia; mostrado na primeira tela mesmo se a aplicação foi em segundo plano; some com "Entendi"; preparo em curso não
  o dispara; queda durante a limpeza final pode repeti-lo, sem outro efeito.
- [x] `BotaoPrincipal` ganha `ocupado = false` (spec §14). Testes: ocupado não aceita toque e mostra o indicador; sem o parâmetro, as capturas de hoje não mudam.
- [x] **"Concluindo…" (P35).** Testes, em T2 e T3: aparece no toque e fica até os passos terminarem; o segundo toque não faz nada; passo ou limpeza que
  falha também fecha o diálogo, e a pasta fica para a próxima partida.
- [x] Capturas Roborazzi de T2 e T3, antes e depois do toque: claro, escuro e 360dp com fonte 2,0×.
- [x] Implementar → commit.

### Tarefa 4.2: tela de parada

- [x] T1 com "Tentar de novo" e "Enviar diagnóstico", no molde de `BloqueioScreen`, com capturas Roborazzi (claro, escuro, 360dp a 2,0×). O TalkBack (S28) é do emulador, abaixo.
- [x] Teste: o texto é o mesmo nos oito motivos de `MotivoParada` (P24) e traz "Anote seus horários para registrar depois." (P25).
- [x] **Nova tentativa que falhou (P26, spec §9).** Testes: "Tentar de novo" põe o extra no `Intent`, e o reinício depois do preparo não; a `MainActivity` com o
  portão fechado o repassa; com ele a T1 mostra a frase, sem ele não; com o portão aberto é ignorado; nada é gravado em disco; **giro de tela e volta pelos recentes sem processo novo** não mostram a frase fora de hora (spec §9: se mostrarem e não houver saída sem estado novo, volta ao dono). Capturas: claro, escuro e 2,0×.
- [x] **Aceite da T1 a 360dp com fonte 2,0× (P36).** *Com a frase:* o aviso "Não desinstale o app nem limpe os dados dele." pode precisar de rolagem. Duas capturas: ao abrir, com os dois
  botões à vista e nenhum texto cortado na lateral; e rolada, com o cartão inteiro à vista ou alcançado. Quanto do aviso aparece ao abrir não é critério (critério deste plano, não frase do dono): "só a primeira linha" é medida
  do HTML. *Sem a frase:* vale a regra de antes, o aviso inteiro visível sem rolar, e a captura ao abrir o prova. Não criar variante da tela para 2,0×.
- [x] No **emulador**, com uma Parada forçada: tocar em "Tentar de novo" e ver a frase depois do reinício (S27; se não chegar, a P26 volta ao dono antes do merge), e ouvi-la no TalkBack (S28). Se não for anunciada,
  fazê-la entrar depois do primeiro desenho. **Feito em 02/01/2027, API 36:** a frase volta com o PID novo, e o TalkBack a lê depois do título. No giro e nos recentes ela continua, só depois de uma tentativa (spec §9).
- [x] "Tentar de novo" reinicia por `reiniciarParaAplicar()` (spec §9); não chama a aplicação no processo atual. Encerramento
  injetável no teste; é chamado mesmo se abrir a tela lançar.
- [x] Abrir, tentar e enviar diagnóstico não apagam nem movem nada: retrato por hash de `antigo/` e do pacote.
- [x] "Tentar de novo" que dá certo: a partida nova abre o portão e passa pelo passo 4 da spec §7.6, partindo de cada estado que
  pode sair da Parada (`preparando/`, `pronto/`, `aplicando/`, `conferindo/`, `aplicado/` e pasta que não podia ser listada).
- [x] Aberta com o portão aberto, segue para a `MainActivity`.
- [x] As três telas do app vão para ela com o portão fechado, inclusive quando recriadas com estado salvo; com
  `AGUARDANDO_DESBLOQUEIO`, reiniciam o processo. S8: criá-las não
  cria arquivo nem abre o banco. Se criar, achar o `init` responsável e injetá-lo com `Lazy`.
- [x] `MainActivity` ignora o estado salvo quando a partida encontrou ou produziu `aplicado/`, só enquanto a T2 espera o "Entendi": ignorá-lo na partida inteira perderia a
  navegação a cada giro (ajuste de revisão do PR 4, 02/01/2027; spec §7.6). Com `preparando/`, usa-o como hoje.
- [x] Diagnóstico (P27): `ACTION_SEND` de texto, com `SUPORTE_EMAIL` em `EXTRA_EMAIL`, sem nova cópia do endereço. Testes: o destinatário está preenchido; o
  **texto** falha se trouxer nome de arquivo, emprego, e-mail ou caminho de foto → commit.

### Tarefa 4.3: notificação (P4, P9)

- [x] Testes com a `Application` sem `super.onCreate()`: canal criado, descrição do canal e texto dos recursos (spec §14), com "Toque para resolver."
  no começo (P28) e `BigTextStyle`; ícone `R.drawable.ic_launcher_foreground`, o de hoje (P29: a troca é da C-144);
  toque para a T1; nada com `AGUARDANDO_DESBLOQUEIO`; segunda partida atualiza a mesma notificação, sem outra, e a mostra de
  novo se foi dispensada (P12); sem permissão não lança; a T1 e a partida com o portão aberto a cancelam.
- [x] Implementar → commit. Catracas, suíte completa → PR (o PR ainda não foi aberto).

**Estado em 02/01/2027:** Tarefas 4.1 a 4.3 implementadas na branch `feat/c122-pr4-telas`, sem PR, com as rodadas 1 e 2 da revisão e as provas no emulador feitas (abaixo). Falta o uso normal no aparelho.

**Revisão do PR 4, rodada 1 (02/01/2027).** Revisores: subagentes Sonnet, comum e adversária, porque o Codex está no limite de uso. Ajustes só em testes e documentos:

- [x] Testes que pegam aviso trocado ou ausente, conclusão não chamada na partida e diálogo fora da `MainActivity`, cada um provado por mutação; e dois de caracterização: lista ilegível em
  `aplicado/` e queda no meio do apagar do "Entendi" (spec §17).
- [x] Decisão do dono sobre a lista ilegível: P42, fica como está. Estado salvo: texto ajustado ao código. Resíduos R16 a R19 na spec §13, a rever no PR 5.
- [x] **Importante da adversária: provas no emulador.** Feitas em 02/01/2027, API 36, APK do `04f36a89`: T1 e notificação, diagnóstico, S27, S28, parada resolvida (pasta vazia e ausente), T3,
  T2 com pacote montado à mão (prova a aplicação e a T2, **não o preparo**, que é do PR 5) e troca das filas com a partida iniciada pela própria fila, numa volta. Resultados na spec §20.
- **Não cobertos no emulador:** "Concluindo…" na gravação (só há a captura do teste de tela); uso normal com giro e bloqueio, que fica para o aparelho; tema escuro; T1 e T2 com fonte 2,0×.
- Descartes e observações aceitas sem mudança, com o motivo de cada um: spec §20.

**Revisão do PR 4, rodada 2 (02/01/2027).** Subagente Sonnet. Sem bloqueante; um importante, o texto da P42. Ajustes só em testes e documentos:

- [x] P42: o texto dizia "nada é apagado", e `antigo/` sai no passo 1. Corrigido; o dono confirmou, já sabendo disso: "Manter e corrigir o texto (Recomendada)".
- [x] R19 completado e R20 novo (a T2 não leva ao suporte), a rever no PR 5.
- [x] Testes: a conclusão é uma instância só; `dialogoDaActivityAberto` com e sem aviso. Cada um provado por mutação.

**Aparelho (PR 4):** só uso normal, com backup e restauração. T1, notificação e diálogos são forçados em **emulador**.

---

## PR 5 — Ligação

Branch `feat/c122-liga-restauracao`.

**Alterar:** `domain/repository/BackupRepository.kt`, `data/repository/BackupRepositoryImpl.kt`,
`domain/usecase/backup/RestaurarBackupComIntegridadeUseCase.kt`, `presentation/screen/settings/backup/BackupViewModel.kt`
(importar, restaurar da lista e a trava em `restaurarDaNuvem`), `BackupScreen.kt`, `BackupTopo.kt`, `BackupEfeitos.kt`,
`BackupDialogosTela.kt`,
`presentation/screen/onboarding/OnboardingViewModel.kt:664-710`, `OnboardingScreen.kt`,
`data/repository/AuthRepositoryImpl.kt`. Para a T5: `BackupCorpo.kt`, `BackupNuvem.kt`, `BackupNuvemProvedor.kt`, `BackupLocal.kt`, `BackupLocalLista.kt`,
`BackupLinhas.kt`, `BackupDetalhes.kt`, `BackupMigracaoManutencao.kt` e `presentation/components/CartaoComMenu.kt`. Textos: `res/values/strings_backup.xml`.
**Criar:** `presentation/screen/settings/backup/RestauracaoLocalFluxo.kt`, para os ViewModels não crescerem, e
`ConfirmacaoImportarBackup.kt`, no mesmo pacote, com a confirmação usada em "Importar", na lista e no primeiro uso (P15, P16).
**Alterar (teste):** `BackupDocumentosFeriasTest`, `BackupSimulacaoVersaoTest`, `BackupJustificativasDiaTest`,
`RestauracaoLocalJanelaTest`, `RestaurarBackupComIntegridadeUseCaseTest`, `AuthRepositoryImplTest`.

### Tarefa 5.1: repositório

- [ ] Rever o R15 (spec §13): o preparo cancelado ou com falha apaga só `preparando/` e deixa `restauracao_local/` vazia, e com ela um erro passageiro na
  partida vira Parada. A partir do PR 4, a partida seguinte com o portão aberto a remove depois do passo 4 (spec §7.6); a janela do risco vai da falha ou do
  cancelamento do preparo até essa remoção. Apontado na rodada 3 da revisão do PR 3; levar ao dono, como pergunta, se e como tratar.
- [ ] Rever os R16 a R20 (spec §13), da revisão do PR 4, e levá-los ao dono como perguntas: `Error` num passo da conclusão; foto que pode subir duas vezes com o `REPLACE`; falha
  permanente que repete a T2 e, conforme a ação, os recálculos; **preparo novo sobre `aplicado/pacote.lista`**: recusar, o que na P42 tira a saída de dentro do app, ou aceitar por escrito; e
  a T2 que se repete na P42 sem caminho para o suporte (R20).
- [ ] Inverter primeiro os testes de `RestauracaoLocalJanelaTest`: durante o preparo, o caminho oficial tem banco, o DAO
  responde e uma queda deixa tudo igual. Falham com o código atual.
- [ ] Os outros três testes passam a fazer preparo, confirmação, aplicação e **só então** abrir o Room. Extrair um
  auxiliar de teste único. Não afrouxar asserção.
- [ ] `importarBanco` e `restaurarBackupLocal` passam a significar "preparado", com nome e KDoc que digam isso. Apagar
  `aplicarStaging`, `restaurarSnapshot`, `criarSnapshotAtual` e `limparDestinosAtuais`.
- [ ] `realizarBackupLocal` e `exportarBanco` esperam a trava → commit.

### Tarefa 5.2: confirmação e reinício

- [ ] Testes: mensagem e espera **antes** da renomeação; recusa ao renomear não reinicia e diz que nada mudou; depois de
  `pronto/` o encerramento é chamado mesmo se abrir a tela lançar ou não houver tela inicial; escopo cancelado depois da
  renomeação ainda encerra.
- [ ] A mensagem é "Backup conferido. O app vai reabrir para concluir a restauração.", em **chave nova**, nos três caminhos locais; no primeiro uso a frase de
  hoje é fixa no código (`OnboardingViewModel.kt:686`) e sai. `backup_backup_restaurado_com_sucesso_reabrindo` continua, sem edição, para a nuvem.
- [ ] Usar `reiniciarParaAplicar()`, do PR 4, sem o extra de nova tentativa → commit.

### Tarefa 5.3: três chamadores, trava e voltar

- [ ] Primeiro uso: não chama mais `marcarOnboardingConcluido()`; passa `primeiroUso = true`. Teste: pacote sem a
  preferência abre na Home depois de aplicado; pacote recusado continua no primeiro uso.
- [ ] Voltar (seta e gesto) bloqueado durante a restauração local, com a mesma aparência. Na nuvem **não** muda: C-132 (P7).
- [ ] Trava no chamador da nuvem (P6), nos dois sentidos, e em `AuthRepositoryImpl.executarExclusao`. Conferir se há outro
  chamador além de `restaurarDaNuvem`. A nuvem só solta se falhar com o banco ainda aberto.
- [ ] **Falhas do preparo (P34):** só a mensagem, em "Importar" e na lista (a lista é leitura da spec §14; o dono nomeou só "Importar"). Testes: sem "Erro ao importar pacote completo: " nem "Erro na restauração: " nos
  caminhos locais; as mensagens da nuvem iguais às de hoje. Apagar a chave que ficar sem uso; não editar a que a nuvem usa.
- [ ] **T6, confirmação comum:** a de "Importar" e a da lista, hoje em `BackupDialogosTela.kt:170` e `:195`, saem para `ConfirmacaoImportarBackup.kt`, com a
  mesma aparência e **rolagem no texto**. `ThemedAlertDialog` não muda (spec §14).
- [ ] **T6 em "Importar" e na lista (P15, P32):** a tela lê o começo do arquivo antes de abrir a confirmação. `.db` solto: pergunta, aviso
  (`backup_restauracao_db_solto_aviso`, que já existe), efeito corrigido e "NÃO pode ser desfeita". ZIP: textos de hoje. Cancelar não cria nada. Teste de cada caso.
- [ ] **T6 no primeiro uso (P16, P33):** a mesma leitura depois da escolha. `.db` solto abre a confirmação só com a pergunta e o aviso, e só o "Importar" dela
  inicia o preparo; cancelar volta à mesma tela, sem criar nada. ZIP começa direto, sem confirmação, como hoje. Arquivo inválido é recusado sem
  confirmação. `OnboardingScreen.kt` está no teto da catraca (2.900 linhas) e não pode crescer.
- [ ] **T5, acréscimos (spec §14):** `habilitado` em `ItemMenuAcao` e em `LinhaAcaoBackup`; `AvisoVerificando` visível no módulo. Testes: desabilitado não aceita
  toque, o leitor de tela o diz indisponível, e texto e ícone se apagam; com o valor padrão, as capturas de hoje não mudam.
- [ ] **T5, indisponível (P6, P30):** as entradas da tabela da spec §14 observam a trava, com a linha fixa na seção e dentro de "Ver todos" e de "Detalhes do
  backup". Testes: cada entrada nos três estados da trava; toque simultâneo nos dois lados inicia só um.
- [ ] **T5, andamento pela lista (P31):** com `restaurar_local` em curso, a linha fixa em "Neste aparelho" mostra a data do backup escolhido. A data é estado de
  tela, em `RestauracaoLocalFluxo.kt`. Testes: aparece ao confirmar, some na falha, não aparece em "Importar" nem na nuvem.
- [ ] Capturas Roborazzi de T5 (nuvem, aparelho, "Ver todos", "Detalhes do backup", andamento) e de T6 (três lugares): claro, escuro e 360dp com fonte 2,0×. Na T6
  a 2,0×, uma captura rolada até o fim prova que o texto inteiro é alcançável.
- [ ] Catracas, suíte completa → commit.

### Tarefa 5.4: aparelho (obrigatória antes do merge)

- [ ] `am force-stop` e só então backup por adb de `databases files no_backup`, hashes anotados. Backup do próprio app
  guardado **fora** do aparelho.
- [ ] Instalar por cima (`adb install -r`), `PRAGMA user_version` = 80.
- [ ] Restaurar um backup real da lista e um por "Importar": conferir contagens, fotos, logo, preferências e aviso.
- [ ] `am force-stop` durante o preparo: dados antigos e aviso.
- [ ] `am force-stop` logo depois da confirmação e, se possível, durante a aplicação: conclui ao abrir.
- [ ] Partida por lembrete com `pronto/` no disco: medir o tempo, procurar ANR no logcat, aviso na tela seguinte (S13). É o teste que
  cobre o risco aceito na P17: repetir com o banco em versão anterior em `aplicando/`, o caso que levou 5.099 ms até a tela.
- [ ] Rodada B das medições do aparelho (Tarefa 0.2) já feita antes deste roteiro.
- [ ] Backup antigo que exige migração; `.db` solto avisa antes e preserva fotos; um arquivo qualquer é recusado e nada muda.
- [ ] Widget, relógio e backup automático depois de restaurar. Depois de uma Parada **resolvida**, com várias tarefas adiadas, **abrir o app, deixá-lo aberto por mais de 10 s** (sem tela as periódicas não são reparadas) e anotar
  se as cinco periódicas e as duas filas avulsas, com as condições atendidas, têm trabalho no `JobScheduler` ou já rodaram (P18; exceções no R12). Uma periódica
  pode ainda esperar até 5 h para rodar, contadas da última tentativa: é o esperado. Repetir uma restauração da nuvem, sem mudança.
- [ ] `no_backup/restauracao_local/` ausente no fim. **Devolver o backup do aparelho** com o app parado, removendo antes
  essa pasta se existir, e conferir hashes.

### Tarefa 5.5: fechamento

- [ ] `plano-correcoes.md`: C-122 `Implementada` → `Revisada` → `OK`. C-116: repetir a suíte sob carga e registrar.
- [ ] Resumo no `PLANEJAMENTO.md`; apagar as duas specs, os dois planos, a revisão de desenho e `tools/medicao-c122/`.
- [ ] Levar à C-132 o que ficou na branch do #320.

---

## Foco de revisão

| # | Caso | Por que escapa | Onde é provado |
| --- | --- | --- | --- |
| F1 | Aplicação chamada em `onCreate`, depois do Firebase | O teste JVM não inicia os provedores | 3.2, M6 |
| F2 | Pacote recusado que fica em `pronto/` e é aceito depois, por cima de pontos novos | A recusa parece inofensiva | 1.3 |
| F3 | `datastore` recriada por biblioteca depois de uma Parada bloqueia para sempre, ou é apagada | Só aparece na segunda tentativa | 1.5 |
| F4 | Portão que derruba a tela de parada | Lançar na criação do Room parece mais simples | 3.1, 4.2 |
| F5 | Lista calculada antes de migrar ou limpar preferências | O preparo passa e toda abertura recusa | 2.4 |
| F6 | App vivo depois de `pronto/` | O reinício de hoje retorna sem encerrar | 4.2, 5.2 |
| F7 | Primeiro uso marcado como concluído sem dados | A gravação vai para o estado errado | 5.3 |
| F8 | Conta excluída e cópia dos dados em `aplicado/antigo/` | A pasta é nova e está fora de `files/` | 2.5 |
| F9 | Teste de queda que fecha a conexão com educação | Fechar incorpora o `-wal` | 1.4, imagem copiada com conexão aberta |
| F10 | Mudança acidental na nuvem | O arquivo do #320 traz o endurecimento junto | Restrição global |
| F11 | Configuração do WorkManager lida antes da injeção | Só quebra em partida em segundo plano | 3.3, M9 |
| F12 | Auxiliar antigo ainda no lugar tratado como defeito | Só aparece numa queda entre duas renomeações do banco | 1.4 |
| F13 | Banco danificado apagado pela própria conferência, que na mesma abertura cria um vazio e passa | O apagamento está dentro da biblioteca | 1.6 |
| F14 | Hash da lista exigido depois de o banco novo ter sido aberto | O teste sem migração passa | 1.6 |
| F17 | Tarefa de geofence repetida horas depois | `retry` parece sempre seguro | 3.3 |
| F18 | Combinação fora da sequência "consertada" em vez de parar | Parece ajudar, e é a dedução do passado voltando | 1.3 a 1.5 |
| F19 | Limpeza da partida apagando o preparo que acabou de começar | Os dois usam `preparando/`; a guarda é o diálogo que não se dispensa | 4.1 |
| F20 | Sincronização recusada, ou queda antes dela, esquecida na partida seguinte | O disco já mostra a renomeação feita | 1.3, 1.7 |
| F21 | Destino existente substituído em silêncio | O nome `ATOMIC_MOVE` sugere que o sistema recusa | 1.1 |
| F22 | `antigo/` apagada com o nome `aplicado/` ainda sem confirmação | O app já abriu e parece tudo pronto | 2.4, 4.1 |
| F23 | `scheduleNow` tomado por resgate das outras tarefas | Elas seguem na lista do WorkManager e parecem vivas, mas não têm trabalho no sistema | 0.1, 3.3, 4.1, 4.2 |
| F24 | `.db` solto tratado como se tivesse a mesma prova do ZIP | Passa em todas as conferências | 2.2, 5.3 |
| F25 | Ações da `pacote.lista` executadas com `preparando/`, ou a lista presente segurando a limpeza dele | A lista está completa e parece aprovada | 4.1 |
| F26 | Opção de rebaixamento posta na função comum da montagem do banco | O embrulho parece proteger de tudo, e a conferência passa com o banco vazio | 1.6 |
| F27 | Reparo com `UPDATE` posto de volta na partida do processo (`agendar` ou `onCreate`) | Parece mais completo, e abrir o app à mão não mostra o defeito: ele cancela o trabalho que acabou de acordar o processo. Medido: 2 perdas em 10 (API 26) e 2 em 9 (API 36) | Segunda medição (a), 3.3 |
| F28 | `REPLACE` das filas avulsas posto nas chamadas do uso normal | Parece o mesmo reparo, e corta o envio em andamento a cada volta ao app | 3.3, 4.1 |
| F29 | Trabalho entregue perto do fim da espera, cerca de 10 s depois da abertura | Parece raro, e a tarefa segue `ENQUEUED`. Resíduo da spec §8.6, fora do critério (P22): não reproduzido em 40 tentativas, frequência de perda não medida | 0.1 (i) |
| F30 | Reparo preso a `savedInstanceState` nulo na `MainActivity` | Funciona pelo ícone; falha na volta pelos recentes com o processo morto | 0.1 (e), 3.3 |
| F31 | Espera retirada, ou reparo de volta a todo `ON_START` | A espera parece sobra, e reparar mais vezes parece mais seguro. Medido sem espera: 3 perdas em 10 (API 26) e 2 em 13 (API 36) na instalação nova | 0.1 (f), 3.3 |
| F32 | Exclusão de conta conferida no `ON_START`, antes da espera | Passa no teste com a exclusão já pendente, e não vê a que começa nos 10 s | 3.3 |

F15 e F16 saíram na revisão 3, com a volta e o contador de quedas.
