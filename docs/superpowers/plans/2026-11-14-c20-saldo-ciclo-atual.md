# C-20 — Saldo do ciclo atual igual ao Banco da Home (spec + plano)

## Problema
A tela **Histórico de Ciclos** mostra no "Ciclo Atual" o saldo do **mês de RH** em vez do saldo do **ciclo do banco**.
Evidência no aparelho (2026-11-14): Home "Banco" +11h42; Histórico no modo "Ciclo do banco" (11/08/26 a 10/02/27) +11h42;
Histórico no modo "Mês de RH" (11/11 a 10/12) +01h18; Histórico de Ciclos → Ciclo Atual **+01:18** (errado).
Causa: `HistoricoCiclosViewModel.calcularCicloAtual` usa `calcularAteData`, que aplica o zeramento por período de RH
(`zerarSaldoPeriodoRH`, dia 11) e por isso soma só desde o dia 11 mais recente. A Home usa `calcularBancoHistoricoAteData`
(sem resets intermediários).

## Regra decidida pelo dono (2026-11-14)
O saldo exibido reflete o **período visto**:
- **Mês de RH:** do dia de fechamento do RH até o dia anterior no mês seguinte (ex.: 11/11 a 10/12). Já correto no Histórico.
- **Ciclo do banco:** pela quantidade de meses do ciclo (aqui 6 meses: 11/08/2026 a 10/02/2027). É o que a tela Histórico de
  Ciclos deve mostrar para o ciclo atual: o banco acumulado desde o início do ciclo até hoje, sem zerar nos dias de RH.

## Desenho
- O ciclo atual passa a usar `calcularSerieBancoHistoricoNoIntervalo(emprego, inícioDoCiclo, min(fimDoCiclo, hoje))` e o último
  valor da série: a mesma rotina que a tela já usa nos ciclos fechados e cujo valor do dia "bate exatamente com a Home".
- Sem criar função nova no motor; `calcularAteData` continua para os demais usos.
- Log (`Timber`) do início, fim e saldo calculado do ciclo atual, para chamados futuros.

## Plano
1. Testes primeiro: (a) motor: série do ciclo atravessando o dia de RH com `zerarSaldoPeriodoRH = true` não zera e o último valor
   é igual a `calcularBancoHistoricoAteData` (paridade com a Home); (b) ViewModel: o ciclo atual usa a série, não `calcularAteData`.
2. Trocar a chamada em `calcularCicloAtual`.
3. Gate: testes de Histórico/Home/ponto, `tools/check_*`, aparelho (Ciclo Atual = +11h42).
