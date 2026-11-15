# C-22 — Início e fim do período marcados no calendário (spec + plano)

## Pedido
O calendário deve marcar com clareza o início e o fim do **mês de RH** e do **ciclo do banco**.

## Decisões do dono (2026-11-14)
- **Quais:** só as fronteiras do modo escolhido (Mês de RH ou Ciclo do banco), de **cada** período visível: o fim do período
  anterior e o início do seguinte aparecem lado a lado; a linha de topo continua só no período destacado (o do cabeçalho).
- **Aparência:** moldura de fronteira reforçada. Sem selo de texto nem ícone dentro da célula.

## Desenho
- **Geometria** (`geometriaDaFaixa(marca)`): linha de topo em todo dia do período (como hoje); no primeiro dia, linha lateral
  esquerda **mais grossa (6 dp)** e linha de **base**; no último, lateral direita e base; período de um dia: as duas laterais e a base.
- **Cor própria:** mês de RH = `appColors.info` (azul, como hoje); ciclo do banco = `appColors.rose`. Nenhuma das duas repete as
  cores de categoria (feriado roxo, férias turquesa, falta âmbar). O mesmo tipo de período pinta a barra da Lista.
- **Legenda:** o item "Período" passa a dizer "Mês de RH" ou "Ciclo do banco", com o desenho da fronteira na cor do tipo.
- **Leitor de tela:** "início/fim do mês de RH" e "início/fim do ciclo do banco" no lugar de "primeiro/último dia do período".
- **Período de cada dia:** `HistoryUiState.periodoDoDiaNoModo(dia, memo)` (mês de RH por `mesRhDoDia`, ciclo por `periodoDoCicloBanco`),
  com `MemoPeriodosDoModo` guardando vários ciclos (o `MemoCicloVisivel` guarda só o último e travaria a rolagem).
- Sem mudança de cálculo, estado ou ViewModel: o tipo vem de `PeriodoHistorico.ehCiclo`.

## Plano
1. Testes primeiro: geometria por marca, frases, cor própria (distinta do azul e das categorias), `descreverDia` específico.
2. Implementar (`CalendarFronteiraPeriodo.kt`, `CalendarDia`, `CalendarView`, legenda, barra da Lista).
3. Regravar as capturas do calendário e da Lista; portão (testes de apresentação, `verifyRoborazziDebug`, `check_*`); aparelho.
