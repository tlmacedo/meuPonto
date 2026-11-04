# Regra de dias sem registro — design (issue #98, correção C-01 / item 3.7)

Data: 2026-11-01 · Dono: Thiago · Origem: observação no aparelho em 2026-10-26.
Documento local (`docs/*` não vai para o git). Resume-se no `PLANEJAMENTO.md` ao concluir.

## Por que (intenção)

O app é a prova auditável de jornada de um trabalhador CLT. Hoje um dia útil passado **sem ponto e sem ausência**
vale **−jornada** nas telas e nos relatórios. No Histórico do dono isso gera saldos mensais de −170h a −248h no início
do contrato (2021–2025), antes de ele usar o app, o que é falso e destrói a confiança. O dono não quer "falta
automática": quer que o app diga "faltou registro neste dia" e peça uma decisão, sem inventar horas negativas.

## Regra (decidida pelo dono)

1. **Horas só contam** com ponto no dia **ou** ausência que gera cálculo de horas.
2. Dia útil **depois da 1ª batida** do emprego, sem ponto e sem ausência, é uma **inconsistência a resolver**. As saídas:
   bater o ponto, registrar uma ausência ou **justificar** o dia.
3. **Justificar vale 0h**: tira o dia da lista de pendências e não soma nem subtrai horas.
4. Dia útil **antes da 1ª batida** é **neutro**: nem falta, nem pendência, nem horas.
5. **Nunca há saldo negativo automático** por dia sem registro.
6. **Enquanto não resolvido, só avisa** (Pendências, Histórico, Home); não bloqueia ciclo, zeramento, exportação nem nada.
7. **1ª batida** = menor data de ponto não excluído do emprego (consulta já existente `PontoDao.buscarPrimeiraData`,
   `SELECT MIN(data) FROM pontos WHERE empregoId=… AND is_deleted=0`), calculada na hora; sem campo novo. No banco do dono: 11/08/2025.
8. **Justificativa de dia** é guardada em **tabela nova** (migração 76→77), uma linha por dia.
9. **Resolução em lote por período**: na tela de Pendências o usuário escolhe um intervalo de dias e aplica uma ação
   única (justificar com um motivo, ou registrar uma ausência do período); por baixo, cada dia é resolvido individualmente.

## O que o código faz hoje (levantado em 2026-11-01)

- `ObterResumoDiaCompletoUseCase.calcularResultadoAusenciaDia` (≈592-697): sem ausência, jornada = `jornadaDoDiaMinutos`, saldo =
  `trabalhado + abonado − jornada` → −jornada para dia útil sem ponto. Só `isHojeSemPontoRegistrado` devolve 0. O use case não
  filtra o futuro; os chamadores (`GerarResumoPeriodoUseCase`, `MontarDiasHistoricoUseCase`, PDF/CSV) filtram cada um à sua maneira.
- `CalcularBancoHorasUseCase` (≈498-614) **já não debita** dia sem ponto: o portão `deveContabilizarSaldo` só soma dia com ponto,
  falta injustificada, `diminuirBanco`, declaração ou abono. O Histórico acumula `saldoDiaMinutos` sem esse portão; os dois só
  concordam porque o saldo inicial vem do banco. É por isso que o banco atual do dono não foi afetado (último zeramento 11/08/2026).
- Outros cálculos paralelos: `ResumoDia` (legado, status `SEM_REGISTRO`/`FALTA`), `CalcularSaldoDiaUseCase` (sem ausência nem feriado,
  usado por saldo semanal/período, `AlertaJornadaESaldoWorker`, `WidgetUpdateWorker`, `ListarEmpregosUseCase`), `GerarResumoPeriodoUseCase`
  (conta `diasFaltaInjustificada`, `isIncompleto`), PDF/CSV, gráficos, `ExplicacaoSaldoViewModel`, `CalendarDia`, `ReconciliarFotosUseCase`.
- `Inconsistencia.FALTA_SEM_JUSTIFICATIVA` (hoje severidade INFO) existe no enum e em `SugerirJustificativaUseCase`, **mas nada o produz**:
  `ValidarIntegridadeDiaUseCase` devolve `null` para dia sem ponto e para o futuro.
- A justificativa mora em `Ponto.justificativaInconsistencia`; `ResolverInconsistenciaUseCase` grava o texto em todos os pontos do dia e
  é **no-op** (`Sucesso(0)`) quando não há ponto. A tela de Pendências filtra por mês e justifica um dia por vez; não há lote.
- Banco em versão 76; última migração `MIGRATION_75_76` (criou `documentos_ferias`).

## Metas

- O Histórico, a Home, os relatórios (CSV/PDF), os gráficos e os saldos por período **não mostram mais saldo negativo por dia sem registro**.
- Uma **única fonte de verdade** de "situação do dia sem registro" no domínio, usada por todos os consumidores (no lugar das ≥3 definições
  de dia útil/falta e das exceções "hoje sem ponto" duplicadas).
- Dia útil depois da 1ª batida sem ponto/ausência **aparece em Pendências** com ação de resolver, individual e em lote.
- Banco de horas, ciclos e zeramentos automáticos **continuam com o mesmo resultado** de hoje (testes que o provem).

## Não-metas

- Não mudar a regra do banco de horas, dos ciclos nem dos zeramentos automáticos.
- Não bloquear fechamento de ciclo, zeramento ou exportação por pendência aberta.
- Não criar notificação push nova para o dia sem registro (aviso só dentro do app).
- Não recalcular nem apagar dados antigos: a mudança é de **leitura/exibição** e de uma tabela nova.
- Não limitar a rolagem do Histórico antes da admissão (assunto à parte, já registrado).
- Não implementar o seletor "Mês de RH | Ciclo" (#99), que vem depois.

## Anti-metas (seria falha mesmo que "funcione")

- Qualquer tela ou relatório continuar mostrando −jornada para dia sem registro.
- O Histórico e o banco de horas discordarem entre si sobre o mesmo dia.
- Justificar um dia alterar horas, saldo ou o resultado do banco.
- Perder ou corromper dados do usuário na migração 76→77, no backup ou na restauração.
- Milhares de pendências antigas (2021–2025) aparecerem: tudo antes da 1ª batida precisa ficar neutro.

## Comportamento por tipo de dia (suposições marcadas como "minha decisão")

| Dia | Situação | Horas |
| --- | --- | --- |
| Com ponto | como hoje | como hoje |
| Com ausência que gera horas | como hoje | como hoje |
| Dia útil, depois da 1ª batida, sem ponto e sem ausência, **não justificado** | inconsistência a resolver | 0h |
| O mesmo, **justificado** | resolvido (justificativa) | 0h |
| Dia útil antes da 1ª batida, sem ponto | neutro, sem pendência | 0h |
| Fim de semana/folga, feriado, férias, dia futuro, dia de hoje antes de haver ponto | neutro (**minha decisão**: igual a hoje) | 0h |

Regras de transição (**minha decisão**): bater ponto ou registrar ausência num dia pendente faz a pendência sumir (o dia passa a valer
pelas regras normais); a justificativa pode ser desfeita (o dia volta a pendente); ao bater ponto num dia justificado a justificativa fica
guardada, mas deixa de ter efeito. Dia justificado + ausência registrada depois: vale a ausência.

## Partes do como (decididas)

- **Banco:** nova tabela de justificativas de dia (`empregoId`, `data`, `motivo`, carimbos de criação), migração 76→77 com
  `MIGRATION_76_77`, registro na lista de `MeuPontoDatabase`, `77.json` gerado e **teste de migração na JVM** (padrão `Migration75To76Test`).
  Tabela classificada no backup (o teste que falha para tabela não classificada) e incluída na exportação LGPD; coluna de motivo tratada
  como dado do usuário.
- **Entrega em 3 PRs sequenciais, cada um com a master funcionando:**
  1. **Saldo neutro e fonte única**: sem banco de dados. Centraliza "situação do dia sem registro" no domínio e faz Histórico, Home,
     relatórios, gráficos e saldos por período usarem-na; elimina a divergência com o portão do banco. Corrige o −170h/−248h.
  2. **Tabela + inconsistência + justificar um dia**: migração 76→77, `FALTA_SEM_JUSTIFICATIVA` passa a ser produzida (severidade pendente, não
     informativa) e a justificativa de dia sem ponto passa a funcionar (hoje é no-op), com a tela de Pendências cobrindo meses sem ponto.
  3. **Lote + aviso na Home**: resolução em lote por período e aviso discreto na Home, sem notificação push.

## Restrições e padrões do projeto

- `CLAUDE.md`: toda mudança de entidade exige migração, `<n>.json` e teste de migração JVM; backup só roda com impressão digital alterada e há
  teste de tabela não classificada; correção de cálculo passa por spec → plano → execução por subagentes → revisão.
- Cores e raios só por tokens do tema (`tools/check_tokens.sh`); arquivos `.kt` de `presentation/` ≤ 500 linhas (`check_tamanho_arquivos.sh`).
- Telas novas ou alteradas validadas a **360dp com fonte 2.0×**; mensagens em **pt-BR**, tom sério.
- Aparelho do dono tem dados reais: **backup antes**, instalar por cima, nunca desinstalar; conferir `PRAGMA user_version` 77 depois da migração.
- Suíte JVM verde (esperado 0 falhas; `ValidarIntegridadeDiaUseCaseTest` perto da meia-noite é conhecido).

## Validação

- Testes JVM novos e atualizados (os que fixam o comportamento antigo — ex.: `ObterResumoDiaCompletoUseCaseTest` linha ≈170 — passam a afirmar a regra nova).
- Com o banco real do dono (admissão 10/11/2021, 1ª batida 11/08/2025, zeramentos automáticos desde 11/08/2021): o Histórico de 2021–2024 deixa de
  mostrar saldo negativo; o banco de horas atual e os ciclos ficam **idênticos**; só os dias úteis depois de 11/08/2025 sem ponto/ausência aparecem em Pendências.

## Decisões minhas (não vieram do dono; conferir ao ler)

Resolvem as dúvidas da checagem do construtor. Cada uma tem a razão ao lado; o dono pode trocar qualquer uma.

1. **Quando um dia vira pendência:** a partir do **dia seguinte** (qualquer dia útil passado, depois da 1ª batida). O dia de hoje fica neutro mesmo
   depois do expediente, como já é hoje (`isHojeSemPontoRegistrado`). Evita pendência "no mesmo dia" e ruído diário para quem bate ponto tarde.
2. **Definição canônica de dia útil:** a de `ResumoDiaCompleto.isDiaUtil` (sem feriado, sem férias, jornada do dia > 0, usando a jornada
   vigente da data), porque já cobre feriado, férias e folga. Os outros cálculos (`CalcularSaldoDiaUseCase`, `ResumoDia` legado) passam a
   delegar a ela. Quem tem vários empregos: a regra roda por `empregoId` (1ª batida e jornada de cada emprego).
3. **Ponto excluído e a 1ª batida:** aceito que a data se mova (a consulta ignora `is_deleted=1`); pendências podem surgir ou sumir
   retroativamente se o ponto mais antigo for apagado ou restaurado. Sem campo congelado (decisão do dono: calcular na hora).
4. **Que ausência resolve a pendência:** qualquer ausência **ativa** do tipo que `entraComoTipoPrincipalDoDia` (`AusenciaRegras`) resolve. Declaração
   e Abono (que nunca são tipo principal do dia) **não** resolvem sozinhos. As horas do dia continuam seguindo a regra de cada tipo (não muda).
5. **Relatórios no PR 1:** só zeram o saldo; não ganham colunas novas. Espelho de ponto (PDF) e CSV mostram "Sem registro" com 0h no lugar de
   −jornada. `diasFaltaInjustificada` continua contando só faltas injustificadas **registradas** como ausência. "Dias pendentes/justificados" como
   indicador entra no PR 2 ou 3, se o dono quiser.
6. **PR 1 e a visibilidade:** o PR 1 não cria pendência (não há tabela), mas o Histórico passa a mostrar o dia como **"Sem registro"** neutro (no lugar de
   −jornada). A pendência e a justificativa chegam no PR 2. Aceito o intervalo entre os dois PRs.
7. **Lote:** dias **não elegíveis** (fim de semana/folga, feriado, férias, futuros, anteriores à 1ª batida, já resolvidos, com ponto) são **pulados** em silêncio e o
   resultado informa quantos dias foram aplicados e quantos pulados. Justificar grava **uma linha por dia elegível**. Registrar ausência usa o modelo de
   ausência que já existe (período), **uma ausência por intervalo** aplicado; desfazer um lote de ausência = excluir essa ausência; desfazer
   justificativas = remover as linhas do intervalo.
8. **Backup e versões:** a tabela entra no backup e na exportação LGPD, classificada como "incluída" (o teste de classificação garante). Restaurar um backup de versão 76
   no app 77 deixa a tabela vazia (sem erro); o caminho inverso (backup 77 em app 76) não é suportado, como em qualquer migração anterior. Teste JVM cobrindo
   o restore de backup 76 em 77.

## O que fica com quem construir

- Nomes e estrutura do tipo/enum de "situação do dia sem registro" e onde ele mora no domínio.
- Como textos, ícones e layout da seleção de período e do diálogo de lote seguem o design system (usar `TelaAdaptativa` e tokens).
- Como consolidar os cálculos paralelos (`ResumoDia` legado, `CalcularSaldoDiaUseCase`) sem quebrar widgets, Wear e workers.
- Ordem interna das tarefas de cada PR e a cobertura de testes de caracterização antes de mexer no cálculo.
