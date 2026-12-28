# Trabalho em dia de folga e em feriado com fator no banco de horas (desenho)

Status: aprovada nas decisões pelo dono em 2026-12-28; texto final aguardando leitura do dono.
Base de código: `master` em `d2ba234b`, banco Room na versão 80. Nenhum PR da frente "adequação à lei" está na
master ainda (não existem `domain/usecase/legal` nem `domain/model/legal`).
Caminhos de código são relativos a `app/src/main/java/br/com/tlmacedo/meuponto/`. Toda referência `arquivo:linha`
foi conferida nessa base.
Origem: seção 12 da spec `docs/superpowers/specs/2026-12-27-adequacao-lei-jornada-design.md` ("spec da lei").

## Decisões do dono (2026-12-28)

São definitivas. O que o planejador decidiu sem o dono está na seção 14.

- **D1.** A opção e o fator ficam na **versão de jornada** (valem por data), com atalho na tela do emprego. A cópia
  campo a campo, ao criar versão nova, precisa levar os campos novos.
- **D2.** "Dia de folga" é o dia sem jornada na versão que vale no dia: dia desativado ou com carga zero.
- **D3.** Feriado trabalhado entra, com chave e fator **próprios**, separados do dia de folga e também desligados
  por padrão. Antes disso é preciso corrigir a diferença entre o banco e a tela do dia na leitura de feriados.
- **D4.** Ponte e ponto facultativo não recebem fator. Só feriado de verdade (nacional, estadual, municipal).
- **D5.** Início: por padrão, a data em que a pessoa liga. Pode recuar até 16/12/2026, sempre com prévia do banco
  antes × depois. Dias anteriores a 16/12/2026 nunca mudam.
- **D6.** O fator entra **depois** do teto diário. O teto corta as horas reais (o excedente fica retido como hoje,
  em horas reais) e o fator multiplica só o que entrou no banco.
- **D7.** Arredondamento: meio minuto para cima.
- **D8.** Dia com day off, férias ou falta justificada lançada não recebe fator (fica um por um).
- **D9.** Turno que vira a meia-noite segue o dia a que o turno pertence pela regra que já existe. O turno não é
  dividido.
- **D10.** Semana do widget e alerta de limite semanal: só horas reais, sem bônus.
- **D11.** Folga compensatória: a folga é **ligada** ao dia de folga trabalhado, e o bônus daquele dia é anulado.
  Entra como **segunda etapa** desta spec. O fator sai primeiro; até lá a compensatória é lançada como hoje.
- **D12.** Exibição: horas reais mais uma linha separada "Bônus de dia de folga" (resumo do dia, Histórico,
  relatórios). O bônus é derivado (crédito × (fator − 1)) e guardado em campo próprio do resumo do dia.
- **D13.** Spec e plano agora. Código só depois dos PRs 1 a 7 da adequação à lei e só com novo pedido do dono.
- **D14.** Cartão da Home, widget e relógio calculam o saldo do dia por um caminho que ignora o teto diário.
  Isso é unificado com o cálculo do banco num PR **anterior** ao fator.
- **Fatores oferecidos:** 1×, 1,5× e 2×. Tudo desligado por padrão.

## 1. Intenção

Há empresas em que o dia a dia não mudou com a lei nova: a jornada já é de segunda a sexta, com banco de horas. Nelas
a regra nova só aparece quando alguém trabalha num dia de folga ou num feriado, e a empresa credita essas horas no
banco com um fator (uma vez e meia, em dobro). Hoje o app credita um por um, e o banco do app fica menor que o
extrato da empresa.

**Objetivos**

1. A pessoa informa o fator que a empresa pratica e o app passa a creditar as horas desses dias com o fator.
2. **Quem não liga não vê nada mudar.** As duas exceções declaradas são correções anteriores ao fator (D14 e D3),
   descritas na seção 3.2.
3. As horas reais continuam à vista. O bônus aparece numa linha própria e nunca se mistura com o trabalhado.
4. Nada do passado muda sem a pessoa ver antes: a regra vale a partir de uma data, com prévia.
5. Nenhum dia anterior a 16/12/2026 muda, por nenhum caminho.
6. Home, widget, relógio, Histórico, relatórios e banco mostram o mesmo saldo do dia em todo dia com ponto ou
   ausência lançada.
7. Tudo entra em PRs pequenos, com a parte visível atrás de flag até a liberação.

**Fora do escopo**

- Dinheiro. O app não calcula pagamento em dobro, valor de repouso nem reflexos.
- Hora extra semanal.
- Dizer qual fator a lei manda, ou se a empresa cumpre a lei.
- Escalas que não fecham em sete dias (12x36, folga móvel). O modelo não representa.
- Fator em ponte, ponto facultativo, day off, férias ou falta justificada (D4, D8).
- Fator na semana do widget e no alerta de saldo (D10).
- Saldo de folgas separado do banco de horas.
- Outros fatores além de 1×, 1,5× e 2×.

**O que seria um fracasso**

1. Um dia anterior a 16/12/2026 mudar de saldo.
2. O saldo de um dia ou o banco mudar para quem não ligou nenhuma chave, fora das duas exceções da seção 3.2.
3. O cartão do dia mostrar um saldo e o banco somar outro.
4. A opção se perder quando o app cria uma versão de jornada nova (por exemplo, no aceite da adequação à lei).
5. O bônus ser somado duas vezes (dia de folga e feriado no mesmo dia).
6. O app afirmar que a lei manda o fator.
7. Um ciclo de banco já fechado na janela retroativa mostrar um saldo diferente do banco.

## 2. Contexto legal (só contexto; nada vira regra fixa)

Linhas da tabela da spec da lei, seção 2:

- **L10.** Trabalho em dia de repouso é pago em dobro, sobre o valor do dia normal, salvo folga compensatória na mesma
  semana (Portaria MTE 2.041, art. 5º, § 6º). Fonte primária para o texto. Está **em aberto** se a dobra pode virar
  crédito de banco de horas, se inclui ou se soma à remuneração do repouso e se vale para o dia útil não trabalhado.
- Feriado trabalhado é pago em dobro, salvo outro dia de folga (Lei 605/1949).
- **L12.** O saldo de banco acumulado até 15/12/2026 segue o acordo antigo (Portaria 2.041, art. 13, § 5º). É a
  origem do piso de 16/12/2026 (D5).

Consequência para o desenho: o fator é sempre informado pela pessoa, nenhum valor vem pronto como "o da lei", tudo
nasce desligado e o app não detecta nem acusa descumprimento.

**Os textos não podem dizer:** "a lei manda", "você tem direito a", "hora extra 100%", "pagamento em dobro" como
afirmação do app; que o banco substitui a folga ou o pagamento; que o bônus é valor a receber; que 2× é o padrão ou
o fator correto; que o sábado é repouso remunerado.

**Os textos dizem** (redação sujeita à aprovação do dono, junto com o mockup): "Fator que a sua empresa aplica no
banco de horas quando você trabalha em dia de folga. Confira no acordo ou com o RH. O app não avalia se a empresa
cumpre a lei."

## 3. O app hoje

### 3.1 Onde cada coisa é decidida

| Assunto | Onde | O que faz hoje |
| --- | --- | --- |
| Jornada esperada do dia | `domain/usecase/jornada/ObterContextoJornadaDiaUseCase.kt:93–103` | Carga do dia da semana só se `ativo`; soma o acréscimo de pontes se a carga for maior que zero. Dia desativado ou com carga zero dá jornada 0 |
| A mesma regra, em mais três cópias | `domain/usecase/ponto/CalcularBancoHorasUseCase.kt:529–532`; `domain/usecase/jornada/ContextoJornadaDiaBuilder.kt:27–32`; `domain/usecase/relatorio/ObterResumoPeriodoCompletoUseCase.kt:192–202` | Os quatro lugares montam `ContextoJornadaDia` e levam a `versaoJornada` inteira dentro dele |
| Dia sem jornada | `domain/model/ContextoJornadaDia.kt:71–72` (`isDiaSemJornada`) | `jornadaDoDiaMinutos == 0`. É o predicado desta spec (D2) |
| **Saldo do dia (ponto único)** | `domain/usecase/ponto/ObterResumoDiaCompletoUseCase.kt:720–827` (`calcularResultadoAusenciaDia`) | Sem ausência principal: jornada considerada 0 se há feriado, senão a jornada do dia (`:734–739`); saldo = trabalhado + abonado − jornada considerada (`:755`). Em folga ou feriado, o saldo é o trabalhado, um por um |
| Feriado | `:735`; `domain/model/feriado/TipoFeriado.kt` | Qualquer feriado ativo no dia zera a jornada: nacional, estadual, municipal, facultativo e ponte |
| Ausências | `domain/extensions/AusenciaRegras.kt:116–222` | Folga simples: jornada 0, ponto permitido (`:138–144`). Day off, férias e falta justificada: jornada 0, "ponto bloqueado" (`:121–127`, `:148–154`, `:181–187`, `:197–203`). Há dois jeitos de lançar day off: `Folga` com `TipoFolga.DAY_OFF` e `TipoAusencia.DayOff`. Treinamento: saldo sempre 0. Falta injustificada e compensação: débito integral |
| Ausência com ponto no dia | `ObterResumoDiaCompletoUseCase.kt:759–826` | Para day off, férias e falta justificada com ponto gravado, a conta credita o trabalhado. A trava é só de tela (`presentation/screen/home/HomeUiState.kt:527–532`) |
| Teto diário | `ObterResumoDiaCompletoUseCase.kt:497–574` | Só com `excedenteJornadaNaoContabilizaBanco` ligado: vai ao banco `min(bruto, teto)` e o resto vira "retido" (`:516–522`). Em dia de folga a carga é 0, então tudo até o teto é crédito |
| Campos derivados do dia | `ObterResumoDiaCompletoUseCase.kt:92–95` | `horasTrabalhadasParaSaldoMinutosCalculado`, `retidoMinutosCalculado`, `limiteParaSaldoMinutos`. É o molde do campo do bônus |
| Banco de horas | `CalcularBancoHorasUseCase.kt:562–608` | Soma `resumoCompleto.saldoDia` de cada dia (`:607`). Escolhe a versão por `dataInicio <= dia` (`:524`) |
| Fechamento de ciclo | `domain/usecase/banco/FecharCicloUseCase.kt:81–87`; `domain/usecase/banco/RecalcularSaldosFechamentosBancoUseCase.kt:27–44` | O saldo gravado no fechamento é só exibido. **Não é regravado sozinho:** a chamada da Home roda uma única vez por instalação (`presentation/screen/home/HomeCicloBancoHoras.kt:67–71`) |
| Virada de meia-noite | `domain/model/Ponto.kt:70–77` | O ponto pertence ao dia de competência (`data`). O turno inteiro fica no dia em que começou |
| Arredondamento que já existe | `domain/usecase/saldo/ClassificarHorasDiaUseCase.kt:50` | Hora noturna reduzida arredonda meio para cima. É o mesmo critério da D7 |

### 3.2 O que precisa ser corrigido antes do fator

**a) Três telas calculam o saldo do dia por fora do ponto único (D14).**
`domain/usecase/ponto/CalculoResumoVisualDiaUseCase.kt:134–150` refaz `trabalhado + abono − carga`. É o que mostram o
cartão do dia da Home (`HomeUiState.kt:748–761`), o widget (`presentation/widget/WidgetUpdateWorker.kt:114–122`) e o
relógio (`domain/usecase/wear/SyncPontoStatusWithWearUseCase.kt:55–61`). Nenhum dos três lê `saldoDiaMinutos`.

- A Home passa o trabalhado já com o teto (`HomeUiState.kt:757`). O widget e o relógio passam o trabalhado
  bruto e não passam o teto (`WidgetUpdateWorker.kt:118`; `SyncPontoStatusWithWearUseCase.kt:58`). Em dia com teto
  atingido, widget e relógio mostram um saldo maior que o da Home e o do banco.
- Essa conta não conhece os casos em que o saldo não depende do trabalhado (treinamento, débito integral:
  `ObterResumoDiaCompletoUseCase.kt:772–798`) nem o dia sem registro, que vale zero no banco (`:153–165`). Pela
  leitura do código, nesses dias o cartão também pode divergir do banco. O plano mede isso por teste antes de mudar.
- Sem a correção, o bônus entraria no banco e não no cartão.

Efeito da correção em quem não liga nada: o saldo do dia do widget e do relógio passa a respeitar o teto, e os três
passam a mostrar o saldo do banco nos dias com treinamento ou débito integral. É a **primeira exceção** a "nada
muda". O PR lista cada caso com o número antes × depois e mostra a lista ao dono antes do merge.

O dia sem registro (sem ponto e sem ausência) fica **fora** da correção: cartão, widget e relógio continuam mostrando
a carga do dia como débito até a primeira batida, como hoje, e o banco continua contando zero. Mudar isso alteraria
o widget de todo mundo no começo de cada dia e não tem relação com o fator. Fica como item de acompanhamento.

**b) O banco e a tela do dia leem feriados de jeitos diferentes (D3).**

| Caminho | Como lê | Filtra o emprego? | Quantos feriados por dia |
| --- | --- | --- | --- |
| Tela do dia | `ObterResumoDiaCompletoUseCase.kt:371`, por `data/local/database/dao/FeriadoDao.kt:174–193` | Sim | Todos, em ordem de tipo |
| Banco | `CalcularBancoHorasUseCase.kt:173`, `:293` e `:349`, por `FeriadoDao.kt:222–235` | **Não** | **Um só** (`:458` guarda o último da data; `:567`) |
| Histórico | `presentation/screen/history/HistoryCarga.kt:106` e `:167`; `MontarDiasHistoricoUseCase.kt:58–64`, `:118` | **Não** | **Um só** |
| Pendências e busca da Home | `domain/usecase/pendencias/ListarPendenciasPontoUseCase.kt:97–103`, `:138` | Sim (na busca da Home) | **Um só** |
| Relatórios por período | `ObterResumoPeriodoCompletoUseCase.kt:67–68`, `:114–115`, `:238–242` | Sim, em memória | Todos |

Hoje isso só pesa em dois casos: feriado específico de outro emprego (zera a jornada do dia no banco e no Histórico
deste emprego, e não na tela do dia) e dois feriados na mesma data. Com a D4 o **tipo** do feriado passa a decidir o
fator: se a data tem uma ponte e um feriado nacional, o banco pode ficar só com a ponte e a tela do dia com os dois.

Efeito da correção em quem não liga nada: feriado específico de outro emprego deixa de zerar a jornada no banco e
no Histórico deste emprego. É a **segunda exceção** a "nada muda". Quem tem um emprego só não vê diferença.

**c) O saldo dos fechamentos não se atualiza sozinho.** Mudar a regra com data no passado altera dias de ciclos já
fechados. O fluxo novo chama `RecalcularSaldosFechamentosBancoUseCase` depois de gravar.

**d) Dois predicados de "folga" divergem.** O contexto usa `ativo` e carga. `isFolgaSemanal` e `isDiaUtil`
(`ObterResumoDiaCompletoUseCase.kt:240–241`, `:294–295`) olham só a carga. Um dia desativado que guarda carga tem
jornada 0 e não é "folga semanal" para o Histórico. A regra nova usa só o predicado do contexto. O rótulo do
Histórico não muda nesta frente (item de acompanhamento).

### 3.3 O que já existe parecido com "fator"

Nenhum multiplicador entra hoje no saldo. O teto diário com excedente retido é o precedente de forma: um número
derivado do dia, com campo próprio no resumo e linha própria nas telas
(`presentation/components/RetidoAguardandoConciliacao.kt`). Os adicionais de hora extra e noturno
(`domain/model/VersaoJornada.kt:55–59`) só servem à simulação de pagamento, que existe apenas em depuração; o
percentual inteiro (`adicionalHoraExtraPercentual`) é o precedente para guardar o fator.

## 4. Regras

### 4.1 Quando o dia recebe bônus

O dia recebe bônus quando **todas** as condições valem:

1. A data é 16/12/2026 ou posterior. Vale no cálculo, e não só na tela: uma versão que começa antes e tem a chave
   ligada não dá bônus aos dias anteriores.
2. Não há ausência principal lançada no dia (D8). Declaração e abono não contam como ausência principal.
3. O saldo do dia depende do trabalhado (não é treinamento nem débito integral).
4. Na versão de jornada que vale no dia, pelo menos uma das duas situações:
   - **Dia de folga:** a chave "Trabalho em dia de folga" está ligada e o dia não tem jornada na versão (D2);
   - **Feriado:** a chave "Feriado trabalhado" está ligada e o dia tem pelo menos um feriado nacional, estadual ou
     municipal que vale para o emprego (D3, D4).
5. O dia não está ligado a uma folga compensatória (segunda etapa, seção 8).

Feriado que cai em dia de folga (escolha do planejador, seção 14):

| Chave do dia de folga | Chave do feriado | Fator aplicado |
| --- | --- | --- |
| Ligada | Ligada | O maior dos dois. Nunca os dois somados |
| Ligada | Desligada | O do dia de folga |
| Desligada | Ligada | O do feriado |
| Desligada | Desligada | Nenhum |

Ponte e ponto facultativo nunca dão fator por serem ponte ou facultativo (D4). Se caem num dia que já é de folga
na versão, o dia continua valendo como dia de folga (escolha do planejador).

### 4.2 A conta

```
base  = minutos trabalhados que entraram no saldo do dia (depois do teto diário)
bônus = arredonda(base × (fator − 100) / 100)        meio minuto para cima
saldo do dia = saldo de hoje (um por um) + bônus
```

- O fator é guardado em percentual inteiro: 100, 150 ou 200.
- Abono e declaração não entram na base (escolha do planejador).
- O retido continua em minutos reais. A restituição pela conciliação gera ajuste em minutos reais, sem fator.
- O fator 1× marca o dia e não muda nenhum número.
- Com as chaves desligadas o código novo não roda: bônus 0 e nenhuma marca.

### 4.3 Exemplos

Versão de jornada de segunda a sexta, sábado e domingo sem jornada, chave do dia de folga ligada desde 16/12/2026.

| # | Caso | Horas reais | Vai ao banco (1:1) | Bônus | Saldo do dia |
| --- | --- | --- | --- | --- | --- |
| 1 | Sábado, 08:00 às 14:00, fator 1,5× | 6h00 | 360 min | 360 × 0,5 = 180 | +9h00 |
| 2 | O mesmo sábado, fator 2× | 6h00 | 360 | 360 × 1 = 360 | +12h00 |
| 3 | O mesmo sábado, fator 1× | 6h00 | 360 | 0 | +6h00, dia marcado |
| 4 | Sábado com teto diário de 10 h, 11 h trabalhadas, 1,5× | 11h00 | 600; retido 60 | 600 × 0,5 = 300 | +15h00; 1h00 retida |
| 5 | O mesmo, 2× | 11h00 | 600; retido 60 | 600 | +20h00; 1h00 retida |
| 6 | Sábado, 45 min, 1,5× | 0h45 | 45 | 22,5 → 23 | +1h08 |
| 7 | Sábado 12/12/2026, 4 h, 1,5× (antes do piso) | 4h00 | 240 | 0 | +4h00 |
| 8 | Sexta comum com 1 h extra | 9h00 | saldo +60 | 0 | +1h00 |

No caso 4, se a conciliação devolver ao banco a hora retida, o ajuste é de +60 min, sem fator.

Feriado (chave do feriado ligada, fator 2×; chave do dia de folga a 1,5×):

| # | Caso | Vai ao banco | Bônus | Saldo |
| --- | --- | --- | --- | --- |
| 9 | Feriado nacional numa sexta com jornada, 4 h trabalhadas | 240 (a jornada do feriado já é 0) | 240 (fator do feriado) | +8h00 |
| 10 | O mesmo, só com a chave do dia de folga ligada | 240 | 0 (a sexta tem jornada na versão) | +4h00 |
| 11 | Feriado municipal num sábado, 2 h, as duas chaves ligadas | 120 | 120 (vale o maior: 2×) | +4h00 |
| 12 | O mesmo, só a chave do dia de folga ligada | 120 | 60 (1,5×) | +3h00 |
| 13 | Ponte numa sexta, dia trabalhado normalmente | como hoje | 0 | como hoje |
| 14 | Ponto facultativo numa segunda, 4 h | 240 | 0 | +4h00 |

O caso 11 é "escolha do planejador": o dono não decidiu qual fator vale quando o feriado cai em dia de folga.

Turno com virada (D9), fator 1,5×:

| # | Caso | Dia a que pertence | Bônus |
| --- | --- | --- | --- |
| 15 | Entrada sexta às 23:30, saída sábado à 00:30 | Sexta (dia com jornada) | 0. A hora conta na sexta, como hoje |
| 16 | Entrada sábado às 20:00, saída domingo à 01:00 | Sábado, as 5 h inteiras | 300 × 0,5 = 150; saldo do sábado +7h30 |

Ausências (D8): sábado com day off lançado e 2 h de ponto credita +2h00, sem bônus. O mesmo vale para férias e
falta justificada com ponto no dia.

### 4.4 A partir de quando vale

- A regra (as duas chaves e os dois fatores) vale **de uma data em diante**. A data padrão é hoje.
- A pessoa pode recuar a data até 16/12/2026. A data nunca é futura.
- O app mostra a prévia antes de gravar: banco de hoje antes × depois, quantos dias mudam, a lista desses dias com
  horas e bônus, e avisos de ciclo fechado, de decisão de conciliação e de ajuste manual positivo nesses dias.
  Com início em hoje a prévia diz que nenhum dia muda.
- Ao confirmar, o app aplica a regra a **todas as versões de jornada da data em diante**. Se a data cai no meio de
  uma versão, ele cria uma versão nova a partir da data, copiando tudo, e muda só a regra. Tudo numa transação,
  conferindo o banco contra a prévia antes de confirmar. Depois regrava o saldo dos fechamentos.
- Trocar o fator ou desligar usa o mesmo caminho, com data e prévia.
- Dias anteriores a 16/12/2026 não mudam em nenhum caso (condição 1 da seção 4.1).

### 4.5 O que não muda

- Horas reais do dia, em todo lugar onde aparecem.
- Tolerâncias, intervalo, interjornada, teto e retido.
- Semana do widget e alerta de saldo (D10): continuam em `CalcularSaldoDiaUseCase`, sem bônus.
- Simulação de pagamento de horas extras (só depuração).
- Dia sem as chaves ligadas na versão do dia.

## 5. Modelo de dados

**Etapa 1. Quatro colunas em `versoes_jornada`** (uma migração; número atribuído na hora do PR):

| Coluna | Tipo | Padrão | Significado |
| --- | --- | --- | --- |
| `trabalhoDiaFolgaHabilitado` | INTEGER NOT NULL | 0 | Chave do dia de folga |
| `fatorDiaFolgaPercentual` | INTEGER NOT NULL | 100 | 100, 150 ou 200 |
| `feriadoTrabalhadoHabilitado` | INTEGER NOT NULL | 0 | Chave do feriado |
| `fatorFeriadoPercentual` | INTEGER NOT NULL | 100 | 100, 150 ou 200 |

- Linhas existentes ficam desligadas. Nenhuma coluna existente muda de significado.
- Valor fora de 100, 150 e 200 (banco corrompido, backup de versão futura) é lido como 100.
- `versoes_jornada` já está na impressão digital do backup
  (`domain/usecase/backup/ImpressaoDigitalDadosBackup.kt:245`). A exportação de dados
  (`domain/model/privacidade/ExportacaoDados.kt`) não leva versões de jornada; não muda.

**Campos derivados no resumo do dia** (`ResumoDiaCompleto`, ao lado do retido; nada gravado):

- `bonusBancoMinutosCalculado` (0 sem bônus);
- `motivoBonusBanco` (`DIA_DE_FOLGA`, `FERIADO` ou nulo). Preenchido também com fator 1×: é a marca do dia;
- `fatorBonusPercentual` (100 sem bônus).

`saldoDiaMinutosCalculado` passa a incluir o bônus. O resumo ganha `saldoDiaSemBonusMinutos` para quem precisa das
horas reais.

**Resultado do banco** (`CalcularBancoHorasUseCase.ResultadoBancoHoras`, `:98–110`): `bonusTotalMinutos` e a lista
dos dias com bônus. Com o bônus, "trabalhado − esperado" deixa de fechar com o saldo; o total explica a diferença e
alimenta a prévia e os relatórios.

**Etapa 2. Uma coluna em `ausencias`:** `compensaDiaTrabalhado` (data, opcional). Seção 8.

**Flag:** `BONUS_BANCO_HABILITADO = BuildConfig.DEBUG`, no molde de `SIMULACAO_HABILITADA`
(`presentation/screen/conciliacao/ConciliacaoSimulacao.kt:31`). Cobre só as telas que ligam a regra. O cálculo não
precisa de flag: sem chave gravada, não roda.

## 6. Pontos do código afetados (conferidos)

### 6.1 Cálculo

| Onde | O que muda |
| --- | --- |
| `ObterResumoDiaCompletoUseCase.kt:418` (`invokeComDados`), depois do segundo `calcularResultadoAusenciaDia` (`:576–581`) | Avalia as condições da seção 4.1 com `contextoJornadaDia.versaoJornada`, calcula o bônus sobre `minutosTrabalhados` (já com o teto) e preenche os campos novos. Sem contexto (parâmetro opcional, `:443`) não há bônus |
| `ObterResumoDiaCompletoUseCase.kt:720–827` | `ResultadoCalculoAusenciaDia` passa a dizer se há ausência principal, para a condição 2 |
| `CalcularBancoHorasUseCase.kt:600–608` e `:625–637` | Soma o bônus total e a lista de dias. O saldo já vem com o bônus por `resumoCompleto.saldoDia` |
| `CalculoResumoVisualDiaUseCase.kt:134–150` | Depois do PR de unificação: dia fechado lê o saldo do resumo; turno aberto projeta com a mesma função do bônus |
| `domain/usecase/saldo/CalcularSaldoDiaUseCase.kt`, `CalcularSaldoSemanalUseCase.kt` | **Não mudam** (D10) |
| `domain/usecase/saldo/CalcularSaldoMensalUseCase.kt:51–58` | Não muda de código: o mês do widget lê o saldo do banco e passa a incluir o bônus |

Como o fator é lido de `contexto.versaoJornada`, os quatro lugares que montam o contexto (seção 3.1) não mudam.

### 6.2 Quem lê `saldoDiaMinutos`

| Leitor | Onde | Fica com bônus? |
| --- | --- | --- |
| Banco de horas | `CalcularBancoHorasUseCase.kt:607` | Sim |
| Histórico (acumulado, painel, célula) | `presentation/screen/history/MontarDiasHistoricoUseCase.kt:192`; `HistoryPainelDia.kt:158–159`; `presentation/components/CalendarDia.kt:254–258` | Sim, com a linha do bônus à parte |
| Espelho PDF | `domain/usecase/relatorio/GerarEspelhoPontoPdfUseCase.kt:75`, `:383`, `:412`, `:442`, `:636` | Sim no saldo; horas reais na coluna de trabalhado; linha e total do bônus |
| CSV | `domain/usecase/relatorio/ExportarRelatorioCsvUseCase.kt:58`, `:103`, `:170` | Sim no saldo; coluna nova do bônus |
| Resumo de período | `domain/usecase/relatorio/GerarResumoPeriodoUseCase.kt:134` | Sim, com o total do bônus |
| Explicação do saldo | `presentation/screen/bancohoras/ExplicacaoSaldoViewModel.kt:73–85` | Sim, com linha do fator (senão "6 h trabalhadas, 0 h previstas, +9 h" fica sem explicação) |
| Gráficos | `presentation/screen/graficos/GraficosViewModel.kt:507–555` | Sim (segue o banco) |
| Busca e navegação da Home | `presentation/screen/home/HomeNavegacaoPorData.kt:126`; `HomeBuscaDia.kt:129` | Sim |
| Notificações (`{saldoDia}`) | `domain/usecase/notificacao/OrquestrarLembretesDiaUseCase.kt:478` | Sim (é o saldo do dia) |
| Conciliação | `domain/usecase/conciliacao/CalcularDivergenciaDiaUseCase.kt:67`; `ContextoConciliacaoProvider.kt:56` | Sim. A divergência é "extrato oficial − saldo do app"; se a empresa credita com fator, a regra ligada reduz a divergência |
| Retrato no comprovante por foto | `domain/usecase/foto/ReconciliarFotosUseCase.kt:135`; `presentation/screen/home/HomeFotoComprovante.kt:135` | Sim. É um retrato gravado; fotos antigas não mudam |
| Lista de dias com hora extra | `domain/usecase/relatorio/ListarDiasComHoraExtraUseCase.kt:46`, `:53` | **Não.** O limiar e o valor usam o saldo sem bônus, para o bônus não criar "hora extra" (escolha do planejador) |
| Inconsistências | `domain/usecase/pendencias/ValidarIntegridadeDiaUseCase.kt:259–262` | Sem efeito: só olha saldo negativo |
| Modelo antigo `ResumoDia.saldoDiaMinutos` | `domain/model/ResumoDia.kt:187–203`; usado em `presentation/components/ResumoCard.kt:63` e no caminho de espera da Home (`HomeUiState.kt:750–751`) | Não recebe bônus. O PR de unificação tira o uso do `ResumoCard` ou prova por teste que ele não aparece com o resumo completo carregado |

`GerarRelatorioPeriodoUseCase` (`domain/usecase/relatorio/`) tem conta própria e não tem nenhum uso no app nem nos
testes. Não recebe fator.

### 6.3 Onde uma versão de jornada é criada, copiada ou gravada

| Caminho | Onde | O que fazer |
| --- | --- | --- |
| Cópia ao criar versão nova | `data/repository/VersaoJornadaRepositoryImpl.kt:228–270` (`criarNovaVersao`) | Copiar os quatro campos de `base`. Campo esquecido aqui desligaria a regra quando o aceite da adequação à lei criasse uma versão |
| Auditoria | `VersaoJornadaRepositoryImpl.kt:56` (`toAuditMap`) | Incluir os quatro campos |
| Entidade e mapeadores | `data/local/database/entity/VersaoJornadaEntity.kt:186` e `:238` | Campos e conversão |
| Edição | `domain/usecase/versaojornada/AtualizarVersaoJornadaUseCase.kt:76` (parte de `versaoExistente.copy`); `Params` em `:143` | Quatro parâmetros opcionais; nulo mantém o valor da versão, como já é feito com `divisorHoraMensal` (`:161`) |
| Criação pela tela de versões | `domain/usecase/versaojornada/CriarVersaoJornadaUseCase.kt:66` (monta campo a campo) | Parâmetros com padrão desligado. A tela passa a levar a regra da versão anterior (PR das telas) |
| Primeiro emprego e onboarding | `domain/usecase/emprego/CriarEmpregoUseCase.kt:148`; `presentation/screen/onboarding/OnboardingViewModel.kt:781` | Nascem com o padrão (desligado). Sem mudança de código, só teste |
| Comparação e marca de alteração | `presentation/screen/settings/versoes/EditarVersaoAlteracoes.kt:24` (`CampoVersao`); `presentation/screen/settings/versoes/comparar/` | Entram no PR das telas |

### 6.4 Leitura de feriados

Uma função pura de domínio devolve os feriados de um dia para um emprego, com o mesmo critério da consulta da tela
do dia (`FeriadoDao.kt:174–193`): ativo, ocorre na data, global ou do próprio emprego, em ordem de tipo. Banco,
Histórico, pendências e relatórios por período passam a usá-la e a entregar **a lista inteira** do dia.

Detalhe a conferir no PR: o banco decide a data do feriado único por `anoReferencia`
(`domain/model/feriado/Feriado.kt:58–65`) e a tela do dia por `dataEspecifica` (`:73–83`).

## 7. Exibição e telas

Toda tela ou componente novo passa por mockup aprovado pelo dono antes do código. Aqui fica só o comportamento.

| Lugar | Hoje | Com a regra ligada, em dia com bônus |
| --- | --- | --- |
| Home, cartão do dia | Trabalhado e saldo | Marca do dia, horas reais, linha "Bônus de dia de folga" com a conta ("6h00 × 1,5") e saldo com o bônus. Reusa o padrão da linha do retido |
| Histórico (cartão e painel do dia) | "Descanso semanal" ou feriado, com os pontos | Mesma marca e mesma linha |
| Explicação do saldo | Trabalhado, previsto, saldo | Linha do bônus com o fator |
| Espelho PDF | Rótulo do dia, horas, saldo | Horas reais sem mudança; linha do bônus no dia; total do bônus no resumo |
| CSV | Colunas atuais | Coluna do bônus; saldo com o bônus |
| Compartilhar o dia | Linhas do dia | Uma linha do bônus (`domain/usecase/ponto/GerarTextoCompartilhamentoDiaUseCase.kt:36–42`) |
| Lista de dias com hora extra | Saldo do dia | Saldo sem bônus |
| Widget | Dia, semana, mês, banco | Dia e banco com bônus; mês com bônus; semana sem bônus (D10). Sem mudança de desenho |
| Relógio | Trabalhado, saldo do dia, banco | Só os números |

Em feriado o rótulo é "Bônus de feriado trabalhado" (escolha do planejador). Com fator 1× aparece a marca do dia e
não aparece a linha do bônus.

**Telas novas ou alteradas (mockup antes do código):**

1. **Tela do emprego, atalho novo** na seção "Ponto e jornada"
   (`presentation/screen/settings/empregos/EmpregoSettingsDetailScreen.kt:281–344`), como `ItemDeGrupo`. O resumo
   mostra o estado ("Desligado", "Dia de folga 1,5× · Feriado 2×").
2. **Tela da regra:** duas chaves (`ItemDeChave`), cada uma com seletor de fator (1×, 1,5×, 2×), o texto de ajuda
   da seção 2, "vale desde dd/mm/aaaa" e o aviso sobre folga compensatória (até a etapa 2).
3. **Passo de data e prévia:** data de início, banco antes × depois, dias que mudam, avisos, confirmar e cancelar.
4. **Edição e comparação de versão de jornada:** mostrar a regra da versão, para conferir e comparar.
5. **Etapa 2:** campo no formulário de ausência e indicação no dia (seção 8).

**Textos.** Todo texto novo visível fica em recursos, em pt-BR e en-US. Hoje só existe `res/values`; a pasta do
inglês nasce na frente de idiomas (C-88). Texto novo que nasce no domínio (PDF, CSV, compartilhar) usa o mecanismo
da C-88 (`TextoDominio` resolvido fora do domínio) e não vira frase fixa em Kotlin. Nada é gravado no banco como
frase: o motivo do bônus é um código (`DIA_DE_FOLGA`, `FERIADO`), traduzido ao mostrar.

## 8. Etapa 2: folga compensatória ligada ao dia trabalhado (D11)

Sai depois da liberação do fator. Até lá a compensatória é lançada como hoje, e o dia trabalhado continua com
bônus; a tela da regra avisa isso.

**Comportamento.** Ao lançar uma folga, a pessoa pode dizer que ela **compensa** um dia de folga (ou feriado)
trabalhado. O bônus daquele dia é anulado. As horas reais continuam creditadas um por um. O dia trabalhado mostra
"Compensado com folga em dd/mm" no lugar da linha do bônus. Apagar ou desativar a folga devolve o bônus.

**Modelo.** Coluna `compensaDiaTrabalhado` (data, opcional) em `ausencias`, com migração própria, schema e teste de
migração. O campo entra no `AusenciaExportDto` (`domain/model/privacidade/ExportacaoDados.kt:79`). A tabela já
está na impressão digital do backup.

**Regras (escolhas do planejador, seção 14):**

- o vínculo é oferecido em ausências que zeram a jornada sem debitar o banco: `Folga` (simples ou day off) e
  `DayOff`. Não em compensação de banco;
- a folga ligada tem um dia só;
- o dia trabalhado precisa ter ponto e receber bônus pela regra da seção 4.1;
- cada dia trabalhado aceita uma folga ligada;
- vale também para feriado trabalhado;
- o bônus é anulado inteiro, qualquer que seja a duração do trabalho;
- o app não exige que a folga caia na mesma semana.

**Cálculo.** O cálculo do dia só recebe as ausências do próprio dia, e a folga ligada está em outro. Entra um
parâmetro novo, "data da folga que compensa este dia", em todos os caminhos: leitura por dia e observação
(`ObterResumoDiaCompletoUseCase.kt:362`, `:616`), carga em lote (`:398`, `:418`) e os quatro que carregam períodos
(banco, Histórico, pendências, relatórios). A consulta nova busca pelas datas compensadas, porque a folga pode estar
fora do período carregado.

## 9. Casos de borda

1. **Dia desativado que guarda carga.** Jornada 0 pelo contexto: recebe bônus e a marca nova. O rótulo de "folga
   semanal" do Histórico continua como hoje (seção 3.2, item d; item de acompanhamento).
2. **Jornada que muda no meio do mês.** Cada dia usa a regra da sua versão.
3. **Versão antiga com sábado ativo e nova com sábado de folga.** Só os sábados da versão nova recebem bônus.
4. **Adequação à lei depois da regra ligada.** A versão criada pelo aceite copia a regra. Teste obrigatório.
5. **Regra ligada à mão numa versão que começa antes de 16/12/2026.** Os dias anteriores ao piso não mudam.
6. **Várias versões depois da data escolhida.** Todas recebem a regra.
7. **Data escolhida anterior à primeira versão do emprego.** Todas as versões recebem a regra; nada é criado.
8. **Desligar.** Mesmo fluxo, com data. Desligar na mesma data em que ligou devolve o banco ao valor anterior. A
   versão criada na divisão continua existindo, igual à anterior (escolha do planejador: não há "desfazer").
9. **Fator 1×.** Só marca o dia.
10. **Turno aberto em dia com bônus.** O cartão projeta o bônus em tempo real, parando no teto (escolha do
    planejador).
11. **Hora noturna no modo `POR_CATEGORIA`** (hipótese não confirmada, tela só em depuração). O fator multiplicaria
    minutos já convertidos. O plano trava o caso com teste e não promete regra.
12. **Dois feriados na mesma data.** Basta um deles ser nacional, estadual ou municipal para a chave do feriado
    valer (escolha do planejador).
13. **Feriado específico de outro emprego.** Não vale para este emprego (seção 3.2, item b).
14. **Ajuste manual antigo para o mesmo fim.** Quem lançava o bônus à mão fica com os dois. A prévia lista ajustes
    manuais positivos em dias que passam a ter bônus.
15. **Importação.** Sábado importado dentro da vigência recebe o fator. Se a pessoa também lançar o saldo da
    empresa como ajuste, conta em dobro: o texto de ajuda avisa.
16. **Backup e restauração.** A regra viaja no banco. Restaurar backup antigo migra as colunas desligadas e o banco
    volta ao um por um, sem resíduo.
17. **Ciclo fechado na janela retroativa.** A prévia avisa e o saldo do fechamento é regravado depois de confirmar.
18. **Lacuna entre versões.** O banco escolhe a versão sem olhar `dataFim` (`CalcularBancoHorasUseCase.kt:524`) e
    a tela do dia cai na última da lista (`ObterContextoJornadaDiaUseCase.kt:65–68`). Numa lacuna os dois podem
    aplicar regras diferentes. É dívida já listada na spec da lei (seção 3.3). O fluxo novo não cria lacunas.
19. **Vários empregos.** A regra é de cada emprego.

## 10. Testes

Automáticos, na JVM, com relógio fixo como no plano da lei.

1. **Quem não liga não muda nada (o mais importante).** Cenário próprio desta frente, com sábado trabalhado,
   feriado trabalhado, ponte, day off com ponto, dia com teto e retido, e turno com virada. Grava-se o resumo de
   cada dia, a série do banco e os fechamentos antes de qualquer mudança. Com todo o código novo e as chaves
   desligadas, tudo é idêntico. Os arquivos-ouro da frente da lei também ficam idênticos e não são regravados.
2. **A conta.** Os exemplos da seção 4.3, um teste por linha.
3. **Arredondamento.** 1 min a 1,5× dá 1; 3 min dão 2; 45 min dão 23; fator 2× nunca arredonda.
4. **Piso.** Versão desde outubro de 2026 com a regra ligada: todos os dias até 15/12/2026 idênticos.
5. **Só o que qualifica.** Ponte, facultativo, day off (nos dois jeitos de lançar), férias, falta justificada,
   treinamento e dia útil com hora extra não recebem bônus.
6. **Feriado em dia de folga.** As quatro linhas da tabela da seção 4.1.
7. **Cópia.** `criarNovaVersao` a partir de versão com a regra ligada mantém as quatro colunas; os demais campos,
   comparados um a um.
8. **Teto.** Bônus sobre o que foi ao banco; retido sem mudança; restituição da conciliação sem fator.
9. **Paridade das telas.** Para o mesmo dia fechado, Home, widget e relógio mostram `saldoDiaMinutos`, com e sem
   bônus. Com turno aberto a projeção converge para o valor fechado.
10. **Feriados.** Banco, Histórico, pendências e relatórios recebem os mesmos feriados da tela do dia.
11. **Prévia e fechamentos.** Banco da prévia igual ao banco depois de gravar; fechamentos regravados iguais à
    série; desligar na mesma data devolve o banco.
12. **Migrações**, no padrão de `Migration79To80Test`.
13. **Etapa 2.** Folga ligada anula o bônus; apagar a folga devolve; uma folga por dia trabalhado.
14. **Capturas Roborazzi** das telas alteradas a 360dp com fonte 2.0×, nos temas.

A suíte completa roda em todo PR. PR que mexe em banco de dados ou em cálculo passa pela revisão adversarial.

No aparelho, com backup antes e restauração depois, conferindo os hashes: instalar por cima e conferir
`PRAGMA user_version` e os mesmos números de antes; ligar a regra com início em hoje e ver "nenhum dia muda";
registrar um sábado de teste e conferir Home, Histórico, explicação, espelho, CSV, widget e relógio; recuar a data e
conferir a prévia contra o resultado; desligar e ver o banco voltar.

## 11. Entregas

Todo PR de código espera os PRs 1 a 7 da adequação à lei e um novo pedido do dono (D13).

| # | PR | Conteúdo | Visível ao usuário? | Depende de |
| --- | --- | --- | --- | --- |
| 0 | Documentos | Esta spec, o plano e a entrada no `PLANEJAMENTO.md` | Não | — |
| 1 | Saldo do dia único | Cenário e arquivo-ouro desta frente; cartão, widget e relógio leem o saldo do resumo (D14) | Sim: exceção (a) da seção 3.2 | Lei 1 a 7 |
| 2 | Leitura única de feriados | Banco, Histórico, pendências e relatórios leem como a tela do dia (D3) | Sim: exceção (b) | 1 |
| 3 | Modelo e migração | Quatro colunas, modelo, cópia, auditoria, parâmetros | Não | Lei 7; o número da migração vem depois das migrações dos PRs 5 e 9 da lei que já estiverem na master |
| 4 | Cálculo | Bônus no resumo do dia e no resultado do banco; projeção do turno aberto. Sem tela para ligar | Não | 1, 2, 3; lei 2 |
| 5 | Exibição nas telas | Home, Histórico, explicação, lista de horas extras | Só em dia com bônus | 4; mockup |
| 6 | Exibição nos documentos | Espelho PDF, CSV, compartilhar, resumo de período | Só em dia com bônus | 4; mockup; C-88 |
| 7 | Regra por data | Comando, prévia e gravação em transação (domínio e dados) | Não. Ninguém chama ainda | 4; lei 6 e 7 |
| 8 | Telas da regra | Atalho no emprego, tela da regra, data e prévia, edição e comparação de versão. Atrás da flag | Só com a flag | 5, 6, 7; mockup |
| 9 | Liberação da etapa 1 | Liga a flag, roteiro completo no aparelho, revisão dos textos | Sim | 8 |
| 10 | Etapa 2: modelo e cálculo | Coluna em `ausencias`, consulta e parâmetro novo no cálculo do dia | Não | 9 |
| 11 | Etapa 2: telas | Campo no formulário de ausência e indicação no dia | Sim | 10; mockup |

Passam pela revisão adversarial os PRs 1, 2, 3, 4, 6, 7 e 10.

## 12. Critérios de aceite

1. Com todo o código novo e as chaves desligadas, o resumo de cada dia, a série do banco e os fechamentos do
   cenário desta frente são idênticos aos gravados no PR 1, e os arquivos-ouro da frente da lei não mudam.
2. Nenhum dia anterior a 16/12/2026 muda, com a regra ligada em qualquer versão.
3. Os exemplos da seção 4.3 se comportam como descrito.
4. Para o mesmo dia fechado, Home, widget, relógio, Histórico, espelho e banco mostram o mesmo saldo.
5. O banco depois de confirmar é igual ao da prévia, e o Histórico de Ciclos bate com a Home.
6. Uma versão criada pelo app a partir de outra mantém a regra.
7. Nenhuma frase do app diz que a lei manda o fator.

## 13. Riscos

- **Mexer no ponto único do saldo.** Coberto pelo arquivo-ouro do PR 1 e pela revisão adversarial dos PRs 1, 2 e 4.
- **As duas exceções a "nada muda".** São correções, vão em PRs próprios, com número antes × depois mostrado ao
  dono e teste no aparelho.
- **Campo esquecido na cópia da versão.** Teste que compara campo a campo; teste do aceite da lei com a regra ligada.
- **Bônus em dobro** (ajuste manual antigo, importação). A prévia lista e o texto de ajuda avisa.
- **Benefício em dobro até a etapa 2** (folga compensatória mais bônus). A tela da regra avisa.
- **Número de migração disputado** com os PRs 5 e 9 da lei. Atribuído na hora.
- **Conflito com a padronização de telas e com a C-88.** Os PRs 5, 6 e 8 esperam as telas e os arquivos saírem
  dessas frentes.
- **Base jurídica em aberto** (seção 2). O app só reproduz a prática informada pela pessoa.

## 14. Escolhas do planejador (a confirmar com o dono)

Cada item traz o que foi adotado e a alternativa. **Confirmados pelo dono em 2026-12-28** (o adotado vale como
decisão): itens 1, 4, 6, 7, 10, 18 (inclusive o dia sem registro ficar como hoje), 19 e 21. Os demais seguem sem
decisão do dono.

1. **Feriado que cai em dia de folga, com as duas chaves ligadas:** vale o maior dos dois fatores, nunca a soma.
   Alternativas: valer sempre o do feriado, ou sempre o do dia de folga.
2. **Ponte ou facultativo em dia que já é de folga na versão:** o dia continua valendo como dia de folga.
   Alternativa: a ponte ou o facultativo tirar o fator.
3. **Dois feriados na mesma data:** basta um ser nacional, estadual ou municipal.
4. **Outras ausências lançadas no dia.** A D8 citou day off, férias e falta justificada. Foi adotado: qualquer
   ausência principal lançada tira o fator (também folga simples, atestado, treinamento, compensação e falta
   injustificada). Declaração e abono não tiram. Alternativa: só as três da D8.
5. **Abono e declaração não entram na base do bônus.** Só o trabalhado é multiplicado.
6. **Turno aberto:** o cartão projeta o bônus em tempo real. Alternativa: horas reais até fechar o turno, com um
   salto do saldo na saída.
7. **Mês do widget:** inclui o bônus, porque lê o banco. Alternativa: mês só com horas reais, o que exige mudar a
   conta do mês.
8. **Lista de dias com hora extra:** limiar e valor sem bônus.
9. **Rótulo do feriado:** "Bônus de feriado trabalhado" (a D12 só nomeou "Bônus de dia de folga").
10. **A data vale para todas as versões dela em diante,** dividindo a versão em que a data cai. É o que permite
    recuar até 16/12/2026 mesmo quando a versão de hoje começou depois. Alternativa: limitar o recuo ao início da
    versão de hoje, como no fluxo da lei.
11. **Não há botão de desfazer.** Desligar na mesma data devolve os números; a versão criada na divisão fica.
    Alternativa: desfazer próprio, com tabela de estado, como na frente da lei.
12. **A prévia avisa** ciclo fechado, decisão de conciliação e ajuste manual positivo nos dias afetados.
13. **Valor de fator desconhecido no banco é lido como 1×.**
14. **Hora noturna no modo `POR_CATEGORIA`:** sem regra prometida; só teste que trava o comportamento.
15. **Nomes:** chaves "Trabalho em dia de folga" e "Feriado trabalhado"; flag `BONUS_BANCO_HABILITADO`.
16. **Ordem das entregas:** exibição dividida em telas (PR 5) e documentos (PR 6); liberação da etapa 1 (PR 9)
    antes da etapa 2.
17. **Etapa 2:** vínculo em `Folga` (simples ou day off) e `DayOff`; folga de um dia só; uma folga por dia
    trabalhado; vale para feriado; anula o bônus inteiro; sem exigir a mesma semana; guardado como coluna em
    `ausencias`.
18. **O PR de unificação também alinha treinamento e débito integral,** se o teste de caracterização confirmar a
    divergência. A D14 citou só o teto. O dia sem registro fica como hoje nas três telas (seção 3.2, item a).
    Alternativa: alinhar também o dia sem registro, o que faria o widget mostrar zero antes da primeira batida.
19. **Colunas e linhas novas nos documentos só aparecem quando o período tem bônus.** Sem bônus, o PDF e o CSV saem
    iguais aos de hoje. Alternativa: coluna sempre presente, com zero.
20. **A marca "Trabalho em dia de folga" ou "Feriado trabalhado" aparece também com fator 1×,** sem linha de bônus.
    Alternativa: não mostrar nada quando o fator é 1×.
21. **Versão criada pela tela de nova versão herda a regra** da versão que vale na véspera da data de início.
    Alternativa: nascer desligada e a pessoa ligar de novo.

## 15. Itens de acompanhamento

1. **Semana do widget e alerta de saldo** continuam num motor próprio, que presume sábado e domingo de folga e não
   conhece feriado nem ausência (`CalcularSaldoDiaUseCase.kt:162–164`). O sábado trabalhado aparece um por um na
   semana e com fator no banco. Dívida já registrada na spec da lei (seção 13).
2. **Base jurídica.** Reconferir L10 quando o acórdão do STF for publicado.
3. **Regra da empresa do dono para turno com virada** (C-23 do plano de correções) segue aguardando a empresa e não
   é tratada aqui.
4. **`GerarRelatorioPeriodoUseCase`** sem uso: candidato a remoção, fora desta frente.
5. **Dia sem registro:** cartão, widget e relógio mostram a carga do dia como débito e o banco conta zero. Decidir
   se as três telas devem mostrar zero.
6. **Rótulo de "folga semanal" do Histórico** olha só a carga e não o dia desativado (seção 3.2, item d).
