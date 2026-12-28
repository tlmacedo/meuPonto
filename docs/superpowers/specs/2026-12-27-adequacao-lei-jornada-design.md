# Adequação do app à nova lei da jornada (desenho)

Status: aprovada pelo dono em 2026-12-27.
Base de código: `master` em `a76e4b04`, banco Room na versão 80.
Caminhos de código são relativos a `app/src/main/java/br/com/tlmacedo/meuponto/`.

## Decisões do dono (2026-12-27)

- **D1.** Abordagem A: tabela legal por data, como objeto de domínio puro, mais uma versão de jornada sugerida.
- **D2.** Esta spec só detecta, avisa e propõe. Hora extra semanal continua fora. O trabalho em dia de folga com
  fator vira uma frente separada, com spec própria (seção 12).
- **D3.** Início padrão da versão proposta: 16/12/2026, ou o início da versão atual se for posterior. Editável, com
  prévia do banco antes × depois.
- **D4.** O app propõe o limite semanal dividido pelos dias ativos. A pessoa confirma ou edita. A sugestão de 8h24
  traz as condições no texto e, fora delas, o app não sugere carga acima de 8 h.
- **D5.** O acréscimo diário de pontes conta na comparação com o limite semanal.
- **D6.** Divisor por data na Calculadora e na simulação, com a coluna `divisorPersonalizado` na versão de jornada
  (migração própria).
- **D7.** O saldo semanal do widget e o alerta de saldo passam a respeitar o dia desativado, em PR próprio antes do
  fluxo. A presunção de sábado e domingo fica registrada como dívida.
- **D8.** Cartão dispensável na Home. "Lembrar depois" volta em 7 dias. "Não se aplica" some de vez. Mockup
  aprovado pelo dono antes do código.
- **D9.** Tudo atrás de flag até validar a certidão do STF no portal e testar no aparelho. A correção do divisor
  da Calculadora pode sair antes.
- **D10.** A etapa 2 (16/12/2027) é avisada na data ou depois. O app não cria versão futura.
- **D11.** Os padrões de uma versão criada sem base não mudam (8h12 por dia, 12 min de pontes, 41 h no campo
  semanal). A consequência fica como item de acompanhamento (seção 13).

## 1. Intenção

Desde 16/12/2026 o limite semanal da jornada normal caiu de 44 h para 42 h e o repouso semanal passou a ser de dois
dias. Em 16/12/2027 o limite cai para 40 h. O app calcula o saldo de cada dia contra a jornada que a pessoa
configurou. Quem teve o horário reduzido pela empresa e não atualizou o app vê saldo e banco de horas errados desde
a data da mudança, sem aviso. A Calculadora ainda mostra o divisor 220, que deixou de valer.

A primeira data já passou. A solução para a etapa 1 é retroativa: ao aceitar a nova jornada, os dias desde o início
escolhido são recalculados. Isso é desejado, é mostrado antes e fica limitado a essa janela.

**Objetivos**

1. Quem teve a jornada alterada põe o app em dia em poucos toques. O app percebe que a jornada configurada não cabe
   na regra, explica e propõe uma nova versão que copia tudo da atual e muda só a carga dos dias.
2. Cada dia é calculado com a regra que valia naquele dia. Dias anteriores ao início da nova versão ficam idênticos,
   e isso é provado por teste.
3. **Quem não aceitar nada não vê saldo nem banco mudar.** Quem não foi afetado dispensa o aviso de uma vez.
4. Os valores da lei ficam num único arquivo, com data de início e origem. A etapa de 16/12/2027 entra em vigor sem
   nova versão do app.
5. O divisor mostrado ao usuário segue a data.
6. Tudo entra em PRs pequenos, sem atrapalhar a padronização de telas e os idiomas.

**Fora do escopo**

- Hora extra semanal, valor do repouso remunerado, reflexos e pagamento em dobro. O app não faz esses cálculos.
- Trabalho em dia de folga com fator no banco de horas (seção 12).
- Escalas que não fecham em sete dias (12x36, revezamento, folga móvel). O modelo não representa.
- Dizer se a empresa cumpre a lei. O app informa a regra geral e a pessoa decide.
- Mudar os padrões de versão criada sem base (D11).
- Módulo Wear, Desktop de chamados e formato do backup.
- Dívida anterior que não impede a adequação (seção 3.3).

**O que seria um fracasso**

1. Um dia anterior a 16/12/2026 mudar de saldo por causa desta entrega.
2. O saldo de um dia ou o banco mudar sem que a pessoa tenha aceitado uma nova jornada. Há duas mudanças
   intencionais fora dessa regra, declaradas aqui: o valor inicial do divisor na Calculadora (seção 5.4) e o saldo
   de dia desativado que guarda carga (D7, seção 5.4).
3. A pessoa precisar recriar horários, ciclo do banco, tolerâncias ou outra configuração que já tinha.
4. O app aplicar um valor de lei que depois se mostre errado e não haja como corrigir sem migração de dados.
5. O aviso insistir com quem já disse que não se aplica.
6. A configuração de 2027 valer antes de 16/12/2027 por causa da marca `vigente`.
7. Um ciclo de banco já fechado na janela retroativa mostrar um saldo que não bate com a Home.
8. Um PR desta frente conflitar com os PRs de padronização de telas.

## 2. Linhas da lei

Tabela única. É a fonte dos valores do código e o lugar a corrigir se a lei mudar. O resto do documento cita a linha
(L1, L2, ...). A coluna "Estado" traz o resultado da conferência independente das fontes, feita em 27/12/2026:

- **Primária:** confirmado em fonte primária ou oficial (Câmara, Planalto, DOU, gov.br).
- **Cópia local:** confirmado só numa cópia local da certidão de julgamento do STF. O portal do STF não abriu na
  conferência. Falta baixar a certidão pelo navegador (seção 10).
- **Aberto:** sem regra clara, com fontes divergentes ou dependente de interpretação.

| # | Regra | Valor | Início | Origem | Estado | Vira valor em código? |
| --- | --- | --- | --- | --- | --- | --- |
| L1 | Limite semanal da jornada normal, etapa 1 | 42 h (antes 44 h) | 16/12/2026 | EC 141/2026; Portaria MTE 2.041, art. 16, I | Primária | **Sim** |
| L2 | Limite semanal da jornada normal, etapa 2 | 40 h | 16/12/2027 | CF art. 7º, XIII; Portaria 2.041, art. 16, II | Primária | **Sim** |
| L3 | Limite diário normal | 8 h, sem mudança | | CF art. 7º, XIII | Primária. Distribuição desigual até 10 h só por negociação coletiva (STF, II.ii: cópia local) | Só como teto da sugestão |
| L4 | Repousos semanais | 2 dias, um de preferência no domingo (antes 1) | 16/12/2026 | CF art. 7º, XV; Portaria 2.041, art. 17, I | Primária | **Sim** |
| L5 | Cinco dias de até 8h24 sem adicional sobre os 24 min | Só com semana de 42 h, em cinco dias, sem autorização coletiva até 15/12/2026 | 16/12/2026 a 15/12/2027 | STF, mérito das ADIs, II.iii | Cópia local. Não é limite universal | Não. Só condição e texto da proposta |
| L6 | Divisor mensal da jornada cheia, etapa 1 | 210 (antes 220) | 16/12/2026 | Decreto 13.173, art. 5º, I; Portaria 2.041, art. 10, § 1º | Primária | **Sim** |
| L7 | Divisor mensal da jornada cheia, etapa 2 | 200 | 16/12/2027 | Decreto 13.173, art. 5º, II | Primária | **Sim** |
| L8 | Divisor com jornada contratual menor | Prevalece o mais favorável ao empregado | 16/12/2026 | Decreto 13.173, art. 5º, p. ú. | Primária para a regra. Aberto o valor para 36 h e 30 h | Não. A pessoa informa |
| L9 | Jornadas já iguais ou abaixo do limite | Não reduzem na proporção; ganham o segundo repouso | 16/12/2026 | STF, II.iv | Cópia local | Não. É comportamento da detecção |
| L10 | Trabalho em dia de repouso | Em dobro, sobre o valor do dia normal, salvo folga compensatória na mesma semana | 16/12/2026 | Portaria 2.041, art. 5º, § 6º | Primária para o texto. Aberto se o dobro inclui ou se soma à remuneração do repouso, e se vale para dia útil não trabalhado | Não (seção 12) |
| L11 | Remuneração dos repousos e reflexo das extras | Os dois dias valem, em conjunto, um dia; reflexo de 1/6 da semana | 16/12/2026 | Portaria 2.041, art. 11 | Primária | Não. O app não calcula valor de repouso |
| L12 | Banco de horas: saldo anterior | Saldo até 15/12/2026 segue o acordo antigo | 16/12/2026 | Portaria 2.041, art. 13, § 5º | Primária | Não. Texto de ajuda |
| L13 | Duas horas extras por dia, adicional de 50%, teto de 10 h, banco de seis meses | Sem mudança | | CLT, art. 59 | Primária | Não |
| L14 | Interjornada de 11 h, hora noturna, tolerância de 5 e 10 min, intervalos | Sem mudança | | CLT, arts. 58, 66, 71, 73 | Primária | Não |
| L15 | 12x36 | Mantida; excesso sobre a média mensal do limite semanal, nos termos de norma coletiva | 16/12/2026 | Decreto 13.173; Portaria 2.041 | Primária para a regra. Aberto o cálculo | Não. Só motivo de dispensa |
| L16 | Contratos públicos | Prazo de 180 dias contado da publicação da EC | 16/12/2026 | EC 141, art. 9º; STF, VIII | Prazo da EC: primária. Prazo de 180 dias: cópia local. Divisor no período: aberto | Não. Só motivo de dispensa |
| L17 | Domésticos | Horas e repouso novos; divisor indefinido (a LC 150 ainda diz 220) | 16/12/2026 | LC 150; Decreto 13.173, arts. 1º e 5º | Aberto quanto ao divisor | Não |
| L18 | Semana que cruza a data (14 a 20/12/2026) | Sem regra de transição | | | Aberto | Não |
| L19 | Semana para efeito do repouso | Segunda a domingo | 16/12/2026 | Portaria 2.041, art. 12 | Primária | Não |
| L20 | Teleatendimento | Cronograma próprio até 16/12/2028 | 16/12/2026 | Portaria MTE 2.141, arts. 11 e 12 | Cronograma: primária. Primeira fase: aberto (portaria e orientação do MTE divergem) | Não. Só motivo de dispensa |

Regras sobre a tabela:

1. Só viram valor em código as cinco linhas marcadas **Sim** (L1, L2, L4, L6, L7) e o limite diário de L3, usado
   apenas como teto da sugestão. Todas estão em fonte primária.
2. Linha em cópia local ou aberta nunca vira número fixo. L5 entra só como condição da sugestão e como texto, atrás
   da flag, e a liberação espera a certidão do STF (D9).
3. O app não trata o sétimo dia seguido de trabalho como irregularidade, nem compensa uma semana de 44 h com outra
   de 40 h pela média do mês. A conferência marcou os dois pontos como não utilizáveis.
4. Semana em quatro dias com 42 h não cabe no teto diário (10h30 por dia). O app não sugere esse arranjo.

## 3. O app hoje

### 3.1 O que já funciona

- **A jornada esperada do dia vem da versão de jornada que vale na data.** `VersaoJornadaDao.buscarPorEmpregoEData`
  (`data/local/database/dao/VersaoJornadaDao.kt:73–86`) escolhe a versão com `dataInicio <= data` e `dataFim` nulo
  ou `>= data`. O dia usa a carga do dia da semana em `horarios_dia_semana` mais o acréscimo de pontes.
- **Não há limite semanal no cálculo.** O saldo é "trabalhado menos esperado do dia". A queda de 44 h para 42 h não
  quebra nenhuma conta: basta a jornada esperada estar certa.
- **Dias de trabalho e de folga são livres.** Dois repousos em quaisquer dias já são representáveis.
- **Criar uma versão a partir de uma data já existe e copia tudo.** `VersaoJornadaRepositoryImpl.criarNovaVersao`
  (`data/repository/VersaoJornadaRepositoryImpl.kt:172–320`) encerra a anterior na véspera, copia limites,
  tolerâncias, período de RH, configuração do banco e os horários dos sete dias. Se existir versão posterior, a
  nova entra no meio.
- **O onboarding nasce com 8 h em cinco dias e sem acréscimo de pontes** (`OnboardingViewModel.kt:62–63`,
  `:110–111`). Cabe nas duas etapas.

Conclusão: para o saldo e o banco, a mudança da lei se resolve com uma nova versão de jornada a partir do dia em
que a empresa mudou o horário. O mecanismo existe. Falta o app perceber, avisar, propor e proteger o passado.

### 3.2 O que impede ou fragiliza a adequação

1. **Ninguém avisa nem conduz.** Criar a versão é manual, em Configurações. Não há detecção.
2. **Calculadora com divisor vencido.** `CalculadoraSalarioViewModel.kt:32` parte de 220 e
   `res/values/strings_calculadora.xml:7` diz "CLT padrão: 220h/mês (8h/dia × 5 dias × 5,5 semanas)". É o único
   ponto em que o divisor chega ao usuário da versão publicada.
3. **Simulação de pagamento com divisor fixo em 200** (`domain/model/LimitesSimulacao.kt:14`; campo
   `divisorHoraMensal` da versão). Só existe em depuração: `ConciliacaoSimulacao.kt:31` e
   `EditarVersaoSecaoExtras.kt:37`.
4. **A marca `vigente` não olha a data.** Em `criarNovaVersao` (`:203–208`) a versão nova vira `vigente` sempre que
   não há outra posterior, mesmo com início no futuro. `CalcularSaldoSemanalUseCase.kt:37`,
   `CalcularBancoHorasUseCase.kt:442` e `GerarRelatorioMensalUseCase.kt:73` leem `buscarVigente`. Por isso o app
   não cria versão com início futuro (D10).
5. **Retroatividade sem prévia.** Criar hoje uma versão com início em 16/12/2026 muda os dias desde então e todo
   ciclo de banco que os contenha, sem mostrar o efeito. O saldo gravado nos fechamentos (`saldoAnteriorMinutos`)
   é só exibido e é regravado por `RecalcularSaldosFechamentosBancoUseCase`, chamado a partir da Home.
6. **Dia desativado que guarda carga.** `CalcularSaldoDiaUseCase.kt:72–80` lê a carga do dia sem olhar `ativo`, e
   `:162–164` trata todo dia de segunda a sexta como dia útil. Quem passa a folgar numa terça e mantém a carga
   antiga na linha da terça é cobrado pela terça na semana do widget e no alerta. O banco de horas não tem o
   problema: olha `ativo` (`CalcularBancoHorasUseCase.kt:529–530`).
7. **Criação de versão sem transação.** `criarNovaVersao` faz várias gravações em sequência e o arquivo do
   repositório não abre transação. Uma falha no meio deixaria a versão anterior encerrada e a nova sem horários.
8. **Excluir uma versão não reabre a anterior.** `ExcluirVersaoJornadaUseCase.kt:44–67` passa a marca `vigente`
   para a versão mais recente que sobrar e não limpa o `dataFim` dela. Os dias a partir da data ficam sem versão
   pela consulta por data. O contexto do dia cai então na versão mais antiga
   (`ObterContextoJornadaDiaUseCase.kt:65–68`; a lista vem por início decrescente) e o banco escolhe a mais
   recente (`CalcularBancoHorasUseCase.kt:524`). O desfazer do fluxo novo não pode usar esse caminho.
9. **Não há como calcular o banco "como ficaria".** `CalcularBancoHorasUseCase` busca as versões no repositório
   (`:478`). A prévia precisa de um ponto de entrada novo.
10. **Duas versões não podem começar no mesmo dia.** `buscarVersaoAnterior` usa `dataInicio < data`
    (`VersaoJornadaDao.kt:128–137`). Se a versão de hoje começa na data escolhida, o fluxo edita essa versão.

### 3.3 Dívida anterior

| Dívida | Onde | Entra? |
| --- | --- | --- |
| Saldo do dia ignora `ativo` | `CalcularSaldoDiaUseCase.kt:72–80` | **Sim** (D7, PR 3) |
| Saldo do dia presume sábado e domingo de folga | `CalcularSaldoDiaUseCase.kt:162–164` | Não. Dívida registrada (seção 13) |
| Marca `vigente` sem data | `VersaoJornadaRepositoryImpl.kt:203–208`; `CriarVersaoJornadaUseCase.kt:51–63` | Não. O app não cria versão futura |
| Dois caminhos de criar versão | `CriarVersaoJornadaUseCase` e `criarNovaVersao` | Não. O fluxo novo usa só o do repositório, que copia horários |
| Excluir versão não reabre o `dataFim` da anterior | `ExcluirVersaoJornadaUseCase.kt:44–67` | Só no desfazer do fluxo, com caso de uso próprio. A exclusão comum fica como está |
| Banco escolhe a versão sem olhar `dataFim` | `CalcularBancoHorasUseCase.kt:524` | Não. Só erra se houver lacuna entre versões |
| `cargaHorariaSemanalMinutos` gravado e não usado em cálculo | modelo e entidade da versão | Não. A detecção usa a soma dos dias ativos, nunca esse campo |
| Divisor 220 na Calculadora e 200 na versão | `CalculadoraSalarioViewModel.kt:32`; `LimitesSimulacao.kt:14` | **Sim** (D6, PR 9) |
| Adicional de 50% fixo na Calculadora | `CalculadoraSalarioViewModel.kt:81` | Não. A lei não mudou o adicional (L13) |
| Padrões de versão criada sem base | `domain/model/HorarioDiaSemana.kt:23`, `:54`; `VersaoJornadaRepositoryImpl.kt:253–255` | Não (D11) |

## 4. Abordagens consideradas

- **A. Tabela legal por data mais versão sugerida (escolhida).** O saldo continua vindo só da versão de jornada. A
  tabela alimenta detecção, proposta, divisor e textos. Cobre as duas datas e mantém baixo o risco de mudar o saldo
  de quem não mudou de jornada.
- **B. Só orientar o usuário.** Um aviso leva à tela de versões. Rejeitada: a maioria não age e fica com o banco
  errado, não há prévia do efeito retroativo e a etapa 2 exige nova versão do app.
- **C. Parâmetros legais pelo catálogo remoto.** Rejeitada: põe regra de cálculo fora da revisão por spec e por
  teste, e um arquivo errado mudaria o cálculo de todos de uma vez. O catálogo remoto pode levar textos, não regra.

## 5. Desenho

### 5.1 Princípios (valem como critério de aceite)

- **P1.** A jornada esperada de um dia vem só da versão de jornada que vale naquele dia. A tabela legal nunca altera
  a jornada esperada.
- **P2.** Parâmetro legal é resolvido pela data do dia de trabalho, nunca pela data de hoje. A única exceção é o
  valor inicial da Calculadora, que não tem dia de trabalho e usa hoje.
- **P3.** Nada é reescrito sozinho. Não há migração de dados que recalcule histórico nem versão criada sem aceite.
- **P4.** Criar uma versão com início em D só muda dias de D em diante.
- **P5.** Avisos de adequação nunca bloqueiam.
- **P6.** O app não cria versão com início no futuro.

### 5.2 Modelo de dados

**Domínio, sem banco:**

- `ParametrosLegaisJornada`: `vigenteDesde`, `limiteSemanalMinutos`, `limiteDiarioMinutos`, `repousosSemanais`,
  `divisorJornadaCheia`. O limite diário (L3, 8 h nas três faixas) serve só de teto da sugestão.
- L5 não vira campo nem número: é uma condição com nome, no mesmo arquivo da tabela, que diz se a sugestão pode
  passar do limite diário (marco da etapa 1, cinco dias ativos, soma igual ao limite semanal). O valor de 8h24 sai
  da divisão, não de uma constante.
- `TabelaParametrosLegais`: três faixas (até 15/12/2026: 44 h, 1 repouso, 220; de 16/12/2026 a 15/12/2027: 42 h,
  2 repousos, 210; de 16/12/2027 em diante: 40 h, 2 repousos, 200), com `em(data)`. Cada valor traz em comentário a
  linha da seção 2. É o único arquivo com números de lei desta frente.
- `MarcoLegal`: identificador estável de cada transição (`EC141_ETAPA_1`, `EC141_ETAPA_2`), com a data.

**Banco, em duas migrações separadas.** O número de cada uma é atribuído na hora do PR, porque outras frentes
podem usar o próximo antes, e o PR do divisor pode sair antes do PR do estado do aviso.

- **Tabela `adequacoes_legais`** (PR 5): `id`, `empregoId` (chave estrangeira, apaga em cascata), `marco` (texto),
  `estado` (texto: `ACEITA`, `ADIADA`, `DISPENSADA`), `motivoDispensa` (texto opcional), `lembrarEm` (data
  opcional), `versaoJornadaId` (opcional; fica nulo se a versão for excluída), `horariosAnteriores` (texto opcional,
  usado só quando o aceite edita uma versão existente, para o desfazer) e `decididoEm`. Índice único em
  (`empregoId`, `marco`). Ausência de linha quer dizer "ainda não decidido".
- O estado fica no Room, e não em DataStore, para acompanhar o backup: restaurar um backup antigo traz as versões
  antigas e, sem a linha, o aviso volta.
- **Coluna `divisorPersonalizado`** em `versoes_jornada` (PR 9): inteiro 0 ou 1, padrão 0. Com 0, o divisor vem da
  tabela legal pela data. Com 1, vale `divisorHoraMensal`. As linhas existentes ficam com 0, porque o campo só é
  editável em depuração (`EditarVersaoSecaoExtras.kt:37`). Editar o divisor nessa tela grava 1.
- Cada migração segue a regra do projeto: `MIGRATION_X_Y`, registro em `MeuPontoDatabase.kt`, `<n>.json`, teste de
  migração na JVM no padrão de `Migration79To80Test`. A tabela nova é classificada como incluída em
  `ImpressaoDigitalDadosBackupTest` e entra em `ExportarDadosUseCase` (`domain/usecase/privacidade`).

Nenhuma coluna existente de `versoes_jornada` ou de `horarios_dia_semana` muda de significado.

### 5.3 Vigência por data

1. **Saldo e banco:** sem mudança de regra. Cada dia usa a versão que vale no dia (P1).
2. **Parâmetros legais:** `TabelaParametrosLegais.em(data)`. Um período que cruza uma data de início usa, para cada
   dia, a faixa daquele dia (P2).
3. **Passado:** todo dia anterior ao início da nova versão. Na etapa 1 há uma janela retroativa, do início escolhido
   até o aceite, que muda de propósito, com prévia e aceite.
4. **Etapa 2:** a detecção aponta pendência a partir de 16/12/2027, pela data do aparelho. Antes disso o app não
   mostra nada sobre a etapa 2 e não cria nada.

### 5.4 Cálculos

| Cálculo | Hoje | Depois |
| --- | --- | --- |
| Jornada semanal | Não é calculada como limite | **Novo, só para detecção.** Soma, nos dias ativos com carga maior que zero, de carga mais acréscimo de pontes (a mesma conta do banco de horas), comparada a L1 ou L2 (D5). Não gera hora extra |
| Segundo repouso | Não existe | **Novo, só para detecção.** Dias sem expediente na semana da versão; menos de dois gera aviso (L4). Não gera saldo nem valor |
| Trabalho em dia de folga | Tudo o que se trabalha vira saldo positivo, um para um | **Sem mudança** (seção 12) |
| Divisor | Calculadora: 220 fixo, editável. Simulação: `divisorHoraMensal`, padrão 200 | Calculadora: o valor inicial vem da tabela pela data de hoje, continua editável, e o texto de ajuda mostra o número e a data de início. Simulação: divisor da tabela pela data do dia simulado, salvo `divisorPersonalizado` |
| Horas extras e teto diário | Saldo positivo do dia; teto opcional com excedente retido | **Sem mudança.** L5 só orienta a proposta; não cria regra de adicional |
| Banco de horas | Soma dia a dia com a versão do dia; ciclos e fechamentos | **Sem mudança de regra.** Entra só um ponto de entrada para a prévia, que não altera resultado. Os fechamentos são regravados depois do aceite |
| Saldo do dia em `CalcularSaldoDiaUseCase` | Ignora `ativo` e presume sábado e domingo de folga | Dia desativado vale zero (D7). A presunção de sábado e domingo continua |
| Intervalos, interjornada, noturno, tolerâncias, férias | Campos da versão e regras próprias | **Sem mudança** (L13, L14) |

Alcance do D7: `CalcularSaldoDiaUseCase` tem dois chamadores de fato, a semana do widget
(`WidgetUpdateWorker.kt:153`, por `CalcularSaldoSemanalUseCase`) e o alerta (`AlertaJornadaESaldoWorker.kt:52`).
`CalcularSaldoPeriodoUseCase` também o usa, mas ninguém o chama, e `ListarEmpregosUseCase` só o injeta, sem chamar.
Só muda o número de quem tem dia de segunda a sexta desativado com carga guardada.

### 5.5 Detecção

Caso de uso puro `AvaliarAdequacaoLegalUseCase(empregoId, hoje)`, somente leitura:

1. Considera só o marco mais recente com data menor ou igual a hoje e a versão de jornada que vale hoje. Um marco
   anterior sem decisão fica superado: depois de 16/12/2027 ninguém é conduzido a 42 h. Emprego encerrado antes do
   marco é ignorado.
2. Se há linha em `adequacoes_legais` para o emprego e o marco, não há pendência. A exceção é `ADIADA` com
   `lembrarEm` vencido.
3. Calcula a soma semanal (seção 5.4) e o número de dias sem expediente.
4. Devolve `NadaAFazer`, `CargaAcimaDoLimite`, `MenosDeDoisRepousos` ou os dois. Quem já criou à mão uma versão
   dentro da regra cai em `NadaAFazer`.

A detecção olha a configuração, não as semanas trabalhadas. Não grava nada e não muda nenhum número da tela.

### 5.6 Aviso e condução

Toda tela ou componente novo passa por mockup aprovado pelo dono antes do código. Aqui fica só o comportamento.

1. **Cartão na Home** (D8), quando há pendência, com três saídas: "Ver o que muda para mim", "Lembrar depois" e
   "Não se aplica a mim". Enquanto a pessoa não decide, o cartão diz que o saldo segue a jornada antiga.
2. **Lembrar depois.** Grava `ADIADA` com `lembrarEm` em 7 dias. Nada muda no cálculo.
3. **Não se aplica.** Pergunta o motivo numa lista curta (norma coletiva, escala especial como 12x36, contrato com
   órgão público, já ajustei, outro) e grava `DISPENSADA`. O cartão não volta para esse marco, qualquer que seja o
   motivo. A etapa 2 é outro marco e gera novo cartão em 16/12/2027.
4. **Ver o que muda.** Uma tela explica a regra geral em linguagem simples, mostra a jornada atual (soma semanal e
   dias de folga) e o que não cabe na regra.
5. **Proposta** (D4). O app monta uma nova versão copiando tudo da atual e propõe só a carga dos dias:
   - com mais de cinco dias ativos, a pessoa escolhe qual dia vira folga. O app não escolhe por ela. Dia que vira
     folga grava `ativo` falso e carga zero;
   - com carga acima do limite, a carga proposta de cada dia é o limite semanal dividido pelos dias ativos, menos
     o acréscimo de pontes. Exemplos: 42 h em cinco dias dá 8h24 por dia; 40 h em cinco dias dá 8 h;
   - **teto da sugestão:** carga mais acréscimo nunca passa de 8 h por dia. A única exceção é o caso de L5: etapa
     1, cinco dias ativos, semana de 42 h. Nesse caso a sugestão chega a 8h24 e a tela traz as condições: vale só
     de 16/12/2026 a 15/12/2027, em cinco dias, com 42 h na semana e para quem não tinha autorização coletiva;
   - quando a conta passa do teto e o caso não é a exceção (por exemplo, 42 h em quatro dias, que daria 10h30), o
     app não sugere carga: mantém as cargas atuais na tela e pede que a pessoa informe as novas;
   - a proposta nunca aumenta a carga de um dia, salvo na passagem de seis para cinco dias, dentro do teto acima;
   - quem tem carga dentro do limite e menos de dois dias de folga recebe a mesma soma semanal redistribuída nos
     dias que sobram, dentro do teto;
   - a pessoa edita qualquer dia antes de aceitar. O app ajusta o horário ideal de saída pela nova carga e a
     pessoa confere.
6. **Data de início** (D3). Padrão: a data do marco (16/12/2026 na etapa 1, 16/12/2027 na etapa 2) ou o início da
   versão que vale hoje, se for posterior. A pessoa pode trocar, com duas travas:
   - nunca é futura (P6);
   - nunca é anterior ao início da versão que vale hoje. Sem essa trava a versão nova entraria antes da atual e
     nada mudaria de hoje em diante. O onboarding grava o dia 1 do mês como início (`OnboardingViewModel.kt:106`):
     quem instalou em janeiro de 2027 tem início em 01/01/2027.

   Quando a data escolhida é igual ao início da versão de hoje, o fluxo edita os horários dessa versão em vez de
   criar outra, com a mesma prévia e o mesmo aceite, e guarda os horários anteriores em `horariosAnteriores`.
7. **Prévia.** Antes de gravar, o app mostra o banco de horas de hoje antes × depois e quantos dias serão
   recalculados, e avisa se há ciclo fechado, ausência ou decisão de conciliação na janela. Mecanismo: um ponto de
   entrada em `CalcularBancoHorasUseCase` que recebe as versões e os horários por parâmetro, com o comportamento
   atual como padrão. Vai em PR próprio, sem mudança de resultado, coberto pelos testes de caracterização.
8. **Aceite.** Cria a versão pelo caminho único (`criarNovaVersao`, com cópia), ajusta os horários e grava `ACEITA`
   com o id da versão, tudo numa transação aberta na camada de dados por um método novo do repositório. Antes de
   confirmar, confere que o banco calculado é igual ao da prévia; se não for, desiste e avisa. Depois chama
   `RecalcularSaldosFechamentosBancoUseCase`.
9. **Desfazer.** Caso de uso próprio, disponível na entrada de Configurações: exclui a versão criada (ou devolve
   os horários anteriores, no caso da edição), reabre o `dataFim` da versão anterior, devolve a marca `vigente`,
   regrava os fechamentos e apaga a linha de `adequacoes_legais`. Não usa a exclusão comum de versão.
10. **Etapa 2** (D10). O mesmo fluxo, a partir de 16/12/2027. Quem ficou em 8h24 recebe proposta de 8 h.

Em nenhum caminho a pessoa redigita tolerâncias, ciclo do banco, período de RH ou horários que não mudaram.

### 5.7 Exemplo trabalhado

Emprego com 8h14 de segunda a sexta, sábado e domingo desativados, sem acréscimo de pontes.

- Soma semanal: 494 min × 5 = 2.470 min = 41h10. Dias sem expediente: 2.
- **Etapa 1 (limite de 42 h = 2.520 min):** 2.470 ≤ 2.520 e há dois repousos. Resultado `NadaAFazer`. O cartão não
  aparece e nenhum número muda.
- **Etapa 2 (limite de 40 h = 2.400 min), a partir de 16/12/2027:** 2.470 > 2.400. Resultado `CargaAcimaDoLimite`.
  O cartão aparece. A proposta é 2.400 / 5 = 480 min, ou 8 h por dia, com início padrão em 16/12/2027. Na prévia,
  cada dia trabalhado desde o início ganha 14 min de saldo, 1h10 por semana cheia.
- Se o mesmo emprego tivesse os 12 min de acréscimo de pontes, a soma seria 506 × 5 = 2.530 min = 42h10 e a etapa
  1 apontaria pendência (D5). A proposta seria 8h12 de carga mais 12 min, com as condições de L5 no texto. Quem
  não teve o horário alterado pela empresa responde "Não se aplica".

### 5.8 Telas, textos e relatórios

- **Novos:** cartão na Home; tela "O que muda"; passo de proposta e prévia; entrada em Configurações para rever ou
  desfazer a adequação. Textos em `strings*.xml`, na convenção da frente de idiomas (C-88).
- **Alterados:** `strings_calculadora.xml:7` passa a receber o número e a data da tabela; valor inicial de
  `CalculadoraSalarioUiState.horasContratadasTexto`.
- **Avisos não bloqueantes** nas telas de Horários e de versão de jornada quando a soma semanal passa do limite ou
  há menos de dois dias de folga. Entram depois que essas telas saírem da padronização em andamento.
- **Relatórios:** espelho PDF, relatório mensal, CSV e resumo de período somam dias, cada um com a versão do dia, e
  não mostram número de lei. Entra uma linha "Nova jornada a partir de dd/mm/aaaa" no espelho e no relatório
  mensal, só quando o período contém o início de uma versão.
- **Exportação de dados e backup:** incluem `adequacoes_legais`.
- **Não mudam:** textos de inconsistência, férias, intervalos, Wear. Não há notificação nesta frente, então o
  catálogo remoto não muda.
- **Flag:** constante `ADEQUACAO_LEGAL_HABILITADA`, igual a `BuildConfig.DEBUG`, no molde de `SIMULACAO_HABILITADA`
  (`presentation/screen/conciliacao/ConciliacaoSimulacao.kt:31`). Cobre o cartão, o fluxo, a entrada em
  Configurações, os avisos das telas de Horários e a linha nova dos relatórios. O divisor da Calculadora e a
  correção do D7 ficam fora da flag (D9).

## 6. Casos de borda

1. **Semana que cruza a data** (14 a 20/12/2026; 13 a 19/12/2027). Cada dia usa a sua versão. A semana do widget
   soma dias de versões diferentes, o que é correto. A detecção olha a configuração de hoje, então não precisa de
   regra de transição (L18).
2. **Mês com dois divisores** (dezembro de 2026 e de 2027). A Calculadora mostra um divisor só, o de hoje, com a
   data de início no texto. A simulação resolve o divisor pelo dia; o total do mês é a soma dos dias.
3. **Contrato com jornada menor** (36 h, tempo parcial). A carga não é reduzida (L9). Só o critério de dois
   repousos pode aparecer; nesse caso a proposta mantém a soma semanal, redistribuída nos dias que sobram, dentro
   do teto de 8 h. A Calculadora mostra o divisor da jornada cheia e deixa editar (L8).
4. **12x36, revezamento, teleatendimento, norma coletiva.** Uma configuração improvisada pode disparar o cartão. A
   saída é "Não se aplica", que encerra o assunto para o marco.
5. **Contrato com órgão público.** Mesma saída. O app não agenda a volta do aviso, porque o prazo (L16) não está
   em fonte primária. Quando o contrato for ajustado, a pessoa usa a entrada em Configurações.
6. **Restauração de backup antigo.** O Room migra e a tabela nova nasce vazia. As versões voltam ao estado do
   backup e a detecção aponta a pendência de novo. Backup feito depois do aceite traz a versão nova e a linha
   `ACEITA`. Nenhum estado desta frente fica em DataStore.
7. **A empresa mudou o horário em outra data.** A data de início é editável, desde que não seja futura nem
   anterior ao início da versão de hoje.
8. **A versão de hoje começou depois do marco.** Se cabe na regra, `NadaAFazer`. Se não cabe, o início proposto é o
   dela e o fluxo a edita. Corrigir o intervalo entre o marco e o início dela fica para a tela de versões.
9. **Vários empregos.** Avaliação e estado são por emprego. A Home mostra o cartão do emprego ativo.
10. **Ciclo de banco fechado na janela retroativa.** A prévia avisa. O saldo gravado no fechamento é só exibido e é
    regravado depois do aceite. Teste: Histórico de Ciclos igual à série do banco.
11. **Excedente retido e conciliação.** A nova carga muda o saldo do dia, não o teto. Decisões de conciliação já
    aplicadas na janela aparecem na prévia. O plano confere esse caminho antes do PR 7.
12. **Ausências e feriados na janela.** Uma ausência que zera a jornada ou debita o dia inteiro passa a usar a nova
    carga. É o comportamento certo e entra na prévia.
13. **Dia que vira folga e já tem ponto.** As horas viram saldo positivo, um para um. A prévia mostra.
14. **Relógio do aparelho adiantado.** A pessoa veria o cartão da etapa 2 antes. Como nada é gravado sem aceite e
    a data de início não pode ser futura pelo relógio do aparelho, o dano fica restrito a quem aceitar.
15. **A lei muda de novo** (embargos no STF, nova portaria). Corrige-se a tabela e publica-se versão. Versões já
    aceitas não são tocadas. Um marco novo gera novo cartão.
16. **Dois marcos pendentes** (quem abre o app pela primeira vez depois de 16/12/2027). Vale só a regra de hoje.
17. **Versão criada sem base depois de 16/12/2027.** Nasce com 8h12 mais 12 min em cinco dias, 42 h na semana,
    acima do limite, e dispara o cartão se o marco ainda não tiver decisão (D11, seção 13).

## 7. Testes

Automáticos, na JVM:

1. **Tabela legal:** valores em 15/12/2026, 16/12/2026, 15/12/2027, 16/12/2027 e antes de tudo.
2. **Regressão do passado (o mais importante).** Cenário sintético de outubro de 2026 a janeiro de 2027, com
   pontos, ausências, feriado, ajuste de saldo e um fechamento de ciclo. Grava-se antes de qualquer mudança o
   resumo de cada dia e a série do banco. Depois:
   - **sem aceite:** com todo o código novo presente, a série inteira é idêntica;
   - **com aceite em 16/12/2026:** todos os dias até 15/12/2026 são idênticos (resumo do dia, banco acumulado e
     fechamentos anteriores); os dias de 16/12 em diante mudam exatamente pela diferença de carga;
   - o mesmo para a etapa 2, com relógio injetado em dezembro de 2027.
3. **Detecção:** 44 h em seis dias, 44 h em cinco, 42 h em cinco, 8h12 com e sem os 12 min de pontes, o exemplo
   de 8h14 nas duas etapas, 40 h, 36 h em seis dias, emprego encerrado, versão manual já adequada, e os estados
   `ACEITA`, `ADIADA` vencida e não vencida, `DISPENSADA`.
4. **Proposta:** soma semanal nunca passa do limite; teto de 8 h fora da exceção de L5; 8h24 só na etapa 1 com
   cinco dias; quatro dias com 42 h não gera sugestão; dia que vira folga grava carga zero; os demais campos são
   idênticos aos da versão de origem, comparados campo a campo.
5. **Aceite:** atômico (falha no meio não deixa versão encerrada sem sucessora); nunca cria versão futura; nunca
   começa antes da versão de hoje; edita em vez de criar quando as datas coincidem; a marca `vigente` fica em uma
   só versão.
6. **Prévia e fechamentos:** o ponto de entrada novo devolve o mesmo que o atual quando recebe as versões
   gravadas; banco da prévia igual ao banco após o aceite; fechamentos regravados iguais à série.
7. **Desfazer:** versões, horários, série do banco e fechamentos voltam ao estado inicial, e toda data volta a ter
   versão pela consulta por data.
8. **Migrações**, impressão digital do backup e exportação de dados.
9. **Divisor:** Calculadora e simulação nas três faixas; divisor personalizado prevalece.
10. **Saldo do dia (D7):** dia de segunda a sexta desativado vale zero; os casos atuais de segunda a sexta não
    mudam; sábado ativo continua como hoje.
11. **Capturas Roborazzi** das telas novas a 360dp com fonte 2.0×, nos temas.

A suíte completa (`./gradlew :app:testDebugUnitTest`) roda em todo PR. PR que mexe em banco de dados ou em cálculo
passa também pela revisão adversarial.

No aparelho, sempre com backup antes e restauração depois, conferindo os hashes:

1. Instalar por cima; conferir `PRAGMA user_version` e que Home, Histórico e banco mostram os mesmos números de
   antes, sem aceite.
2. Percorrer o fluxo: prévia, aceite, banco depois igual ao da prévia, Histórico de dezembro com a troca na data,
   Histórico de Ciclos batendo com a Home.
3. Conferir que novembro de 2026 e os meses anteriores não mudaram.
4. "Não se aplica" e "Lembrar depois": o cartão some e volta como esperado.
5. Fazer backup, aceitar e restaurar: o cartão volta e os números voltam.
6. Telas novas a 360dp com fonte 2.0×. Widget (dia, semana, mês) antes e depois.
7. Etapa 2: não se muda a data do aparelho; vale o teste com relógio injetado.

## 8. Entregas

Cada PR deixa a `master` funcionando. Os de domínio não tocam arquivos das frentes em andamento
(`presentation/screen/settings/versoes`, onboarding, lote de idiomas).

| # | PR | Conteúdo | Visível ao usuário? | Depende de |
| --- | --- | --- | --- | --- |
| 0 | Documentos | Esta spec, o plano e o resumo no `PLANEJAMENTO.md` | Não | Aprovação do dono |
| 1 | Testes de caracterização | Cenário do item 2 dos testes, gravando o comportamento atual. Só testes | Não | |
| 2 | Tabela legal | `ParametrosLegaisJornada`, `TabelaParametrosLegais`, `MarcoLegal` e testes. Sem uso | Não | |
| 3 | Saldo do dia respeita `ativo` | Correção em `CalcularSaldoDiaUseCase`, com a lista de telas afetadas | Sim: quem tem dia útil desativado com carga guardada | |
| 4 | Detecção | `AvaliarAdequacaoLegalUseCase` e testes. Não grava | Não | 2 |
| 5 | Estado do aviso | Migração com a tabela `adequacoes_legais`, DAO, repositório, backup, exportação | Não | |
| 6 | Ponto de entrada da prévia | `CalcularBancoHorasUseCase` aceita versões e horários por parâmetro. Sem mudança de resultado | Não | 1 |
| 7 | Proposta, prévia, aceite e desfazer | Casos de uso de domínio e o método de repositório com transação. Testes de regressão do passado | Não. Ninguém chama ainda | 1, 4, 5, 6 |
| 8 | Aviso e fluxo | Cartão da Home, telas do fluxo, entrada em Configurações. Mockup aprovado antes | Só com a flag | 7 |
| 9 | Divisor por data | Calculadora (valor inicial e texto), simulação e migração com `divisorPersonalizado` | Sim: Calculadora | 2 |
| 10 | Avisos nas telas de Horários e de versão | Texto não bloqueante; linha "Nova jornada a partir de" nos relatórios | Só com a flag | 4; fim da padronização dessas telas |
| 11 | Liberação | Liga a flag, validação no aparelho, nota de lançamento | Sim | Seção 10; D9 |

- Os PRs 1, 2, 4 e 5 andam em qualquer ordem entre si e não têm efeito no app publicado.
- O PR 6 é o único que toca um arquivo de cálculo existente antes da liberação. Entra depois do PR 1, que prova que
  o resultado não muda.
- O PR 9 é independente do fluxo e pode sair cedo: corrige um número que já está errado na versão publicada.
- Passam pela revisão adversarial os PRs 3, 5, 6, 7 e 9.
- Não há PR para a etapa 2: a tabela do PR 2 já traz a faixa de 16/12/2027 e o fluxo é o mesmo.

## 9. Critérios de aceite

1. Com todo o código novo e sem aceite, a série do banco e o resumo de cada dia do cenário de caracterização são
   idênticos aos gravados no PR 1.
2. Com aceite em D, todos os dias anteriores a D são idênticos.
3. O banco depois do aceite é igual ao da prévia, e o Histórico de Ciclos bate com a Home.
4. Aceitar e desfazer devolve o estado inicial.
5. Quem responde "Não se aplica" não vê o cartão de novo para o mesmo marco.
6. O exemplo da seção 5.7 se comporta como descrito nas duas etapas.
7. Nenhum número de lei aparece fora do arquivo de `TabelaParametrosLegais` e dos textos que o leem.

## 10. Dependências jurídicas

A conferência das fontes confirmou em fonte primária tudo o que vira valor em código. Os PRs 2 e 9 não esperam
mais nada. Continuam abertos:

1. **Certidão do STF.** O mérito das ADIs foi lido só em cópia local. **Pendência antes do PR 11:** baixar a
   certidão de julgamento pelo navegador no portal do STF, ou validar o código de autenticação dela, e conferir o
   item II.iii (L5) e o item II.iv (L9). Se a certidão não confirmar L5, a exceção de 8h24 sai e a sugestão fica
   sempre no teto de 8 h.
2. **Acórdão e embargos.** O acórdão não foi publicado. Acompanhar até a liberação e de novo em novembro de 2027.
3. **Textos mostrados ao usuário.** Toda frase que cite número ou data de lei é revisada contra a seção 2 antes do
   PR 11.
4. **Folha mista de dezembro.** Divisor pela data do trabalho é leitura própria, sem orientação oficial. Afeta só
   a simulação, que existe apenas em depuração.
5. **Semana de 14 a 20/12/2026** (L18). Sem regra de transição. O desenho não depende dela.
6. **Divisor de jornadas de 36 h e 30 h e do doméstico** (L8, L17). O app não calcula; a pessoa edita.
7. **Acréscimo de pontes e limite semanal.** Contar o acréscimo é decisão de produto (D5), sem norma que trate do
   caso. O aviso é não bloqueante e a pessoa pode dispensar.
8. **Dobra no dia de repouso, remuneração do repouso, média mensal, sétimo dia seguido, 12x36, teleatendimento,
   contratos públicos.** Nenhum é usado nesta spec. Os dois primeiros voltam na frente seguinte (seção 12).

## 11. Riscos

- **Propor algo que a empresa não fez.** Nada é gravado sem aceite, a proposta é editável e há desfazer.
- **Mudar o passado.** Coberto pelos testes de caracterização e pela conferência de prévia igual ao resultado.
- **Conflito com a padronização de telas.** Os PRs 8 e 10 esperam as telas envolvidas saírem dessa frente.
- **Número de migração disputado.** Atribuído na hora de cada PR.

## 12. Frente seguinte: trabalho em dia de folga com fator

Nada desta seção é construído aqui. Ela registra a decisão do dono para a próxima spec, que mexe no cálculo do
banco de horas e por isso passa por brainstorming, spec e plano próprios.

**O caso.** Há empresas em que o dia a dia não mudou com a lei: a jornada já é de segunda a sexta, abaixo do limite
da etapa 1, com banco de horas. Nelas a regra nova só aparece quando alguém trabalha num dia de folga.

**O que o dono decidiu:**

- uma opção por emprego, "Trabalho em dia de folga", desligada por padrão;
- com a opção ligada, a pessoa escolhe o fator que a empresa aplica no banco: 1×, 1,5× ou 2×;
- quem não liga não vê nada mudar;
- quem liga tem o dia marcado como trabalho em dia de folga e as horas creditadas no banco com o fator;
- o fator é o que a empresa pratica, informado pela pessoa. O app não afirma que a lei manda esse fator;
- hora extra semanal continua fora.

**O que está em aberto para a próxima spec:**

1. Onde a opção mora: no emprego ou na versão de jornada. Na versão, o fator pode mudar no tempo e o passado fica
   protegido pela data.
2. O que conta como dia de folga: dia desativado na versão, feriado, sábado e domingo, ou uma combinação.
3. A partir de que data o fator vale e se dias já lançados são recalculados.
4. Interação com o fechamento de ciclo do banco e com o saldo gravado nos fechamentos.
5. Interação com o teto diário e com o excedente retido: o fator entra antes ou depois do teto.
6. Interação com a presunção de sábado e domingo em `CalcularSaldoDiaUseCase` (seção 13).
7. Base jurídica. A conferência não confirmou que a dobra possa ir para o banco de horas. O texto (L10) fala em
   pagamento em dobro, salvo folga compensatória na mesma semana, e não diz se o dobro inclui ou se soma à
   remuneração do repouso. O texto de ajuda da opção precisa dizer isso.
8. Como o dia marcado aparece no Histórico, no espelho e nos relatórios.

## 13. Itens de acompanhamento

1. **Padrões de versão criada sem base (D11).** Continuam em 8h12 por dia mais 12 min de pontes, com 41 h no campo
   semanal, que não é usado em cálculo. Pela conta do D5 isso dá 42 h: no limite da etapa 1 e acima do limite da
   etapa 2. A partir de 16/12/2027 uma versão nova criada sem base nasce acima do limite e dispara o aviso, se o
   emprego ainda não tiver decisão para o marco da etapa 2. Reavaliar em novembro de 2027.
2. **Novembro de 2027.** Reconferir L2 e L7 nas fontes, o acórdão do STF e rodar a validação da etapa 2 com relógio
   injetado.
3. **Presunção de sábado e domingo** em `CalcularSaldoDiaUseCase.kt:162–164`: dívida registrada. Quem trabalha
   sábado continua com a semana do widget e o alerta errados.
4. **Exclusão comum de versão** não reabre o `dataFim` da anterior (`ExcluirVersaoJornadaUseCase.kt:44–67`).
5. **Marca `vigente` sem data.** Corrigir antes de qualquer função que agende versão futura.
6. **Spec da frente seguinte** (seção 12), depois desta aprovada.

## Decisões complementares do dono (2026-12-27, depois do plano)

- **Proposta com cargas desiguais:** cada dia fica com o menor valor entre a carga atual e o limite dividido pelos
  dias ativos. O app nunca sugere aumentar a carga de um dia. Se a soma não fechar o limite, a pessoa ajusta na edição.
- **Exceção de 8h24:** só é sugerida quando a proposta final soma exatamente 42 h (2.520 min) em cinco dias. Fora
  disso o teto da sugestão é 8 h; se não couber, o app não sugere e pede que a pessoa informe.
- Escolhas do plano mantidas: sem sugestão quando a redistribuição passaria de 8 h por dia; a linha "Nova jornada a
  partir de" dos relatórios não vale para a primeira versão do emprego.
