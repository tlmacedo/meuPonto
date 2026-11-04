# Onda 1B — Histórico unificado (Histórico + Calendário) — design

Data: 2026-10-25. Escopo: `MeusPontos/MeuPonto`, módulo `:app`, pacote `presentation`. Faz parte do plano mestre `docs/superpowers/plans/2026-10-24-fechamento-producao-plano-mestre.md` (Fase 2, Onda 1B) e da spec `docs/superpowers/specs/2026-10-24-fechamento-producao-design.md`, que valem aqui (direção visual A, padrão de fluxo de tela, regras de refatoração, critérios de pronto).

## Intenção e porquê

Hoje o app tem duas telas que mostram "os dias do mês": **Histórico** (`screen/history`, `HistoryScreen.kt` com 3.309 linhas, a maior do projeto) e **Calendário** (`screen/calendario`, 716 linhas no total). O dono quer **uma tela só**, "Histórico", bonita, rápida e fácil: abre no calendário do período atual, com a grade contínua para trás e para frente, e uma lista de dias como alternativa. Serve para **conferir o dia a dia** (horas, saldo e pendências do mês) e **abrir um dia para corrigir o ponto**.

## Decisões do dono (valem como dadas)

1. Uma tela só, "Histórico". Ela **substitui** `history` e `calendario`; a rota do Calendário deixa de existir.
2. Abre no **calendário contínuo**, posicionado no período/mês atual, rolando para trás e para frente. Seletor **Calendário | Lista**; o calendário é o padrão.
3. Dia em **célula rica**: mostra horas trabalhadas, saldo do dia e marca de pendência dentro da própria célula; feriados e ausências aparecem como marcas/cor na célula. Em fonte muito grande, a grade de 7 colunas aperta e o app passa sozinho para a lista.
4. **Toque no dia** abre um **painel inferior** com horas, intervalos, saldo e pendências do dia e o botão **Corrigir ponto**.
5. As **camadas** (dias letivos, feriados, ausências) e a **importação de feriados** do Calendário vêm para a tela única.
6. Direção visual **A** (claro e arejado, azul #3059E3, cartões grandes), modo escuro como variante; tablet e fonte 2.0× a 360 dp obrigatórios.
7. **Saldo por dia:** o dono prefere o saldo desde o início do período (rápido e seguro, respeitando ciclos de banco de horas), aceitando o saldo real desde o saldo inicial do emprego se não custar processamento. **Resolução:** manter o mecanismo que já existe, `calcularSaldoInicialDoPeriodo` (saldo real até a véspera do primeiro dia do trecho carregado, que já considera os ciclos) mais acumulação dia a dia (`MontarDiasHistoricoUseCase`, `saldoInicialCalendario`). Custo: uma consulta por trecho carregado, igual a hoje. Nenhuma regra de cálculo muda.
8. **Rolagem contínua independente de período (correção do dono):** o modo calendário do Histórico rola de forma contínua, para trás e para frente, **sem depender de período selecionado**. A seleção de períodos pertence aos **Relatórios** (Onda 3), não ao Histórico. Nos Relatórios o usuário escolhe um **mês de RH** (do dia de início do mês de RH até o dia anterior do mês seguinte; exemplo: mês atual de 11/10/2026 a 10/11/2026) ou um **período** (vários meses; exemplo: período atual de 11/08/2026 a 10/02/2027). Exportação CSV e o resumo por período ficam com os Relatórios. **Regras dos Relatórios (para a spec da Onda 3, não da 1B):** o usuário vê o **mês de RH** (pelo dia de início do mês cadastrado no emprego ativo) e o **período do ciclo de banco de horas**, se o emprego tiver ciclo cadastrado; **sem ciclo**, os Relatórios mostram só o mês de RH e o **período editável**, com data inicial e final livres.
9. **Um único controle de filtros:** as camadas (dias letivos, feriados, ausências) viram chips dentro do filtro do Histórico, junto de Incompletos, Ajustes pendentes etc.
10. **Visão inicial:** calendário na primeira vez; depois **lembra a última visão** escolhida (preferência `historicoVisualizacaoCalendario`, como hoje). A queda automática para Lista em fonte muito grande **não grava** a preferência.

## Goals, non-goals, anti-goals

**Goals**
- Uma tela "Histórico" no padrão de fluxo (`UiState`, `Action`, `UiEvent`, `ViewModel`, `Screen` só de composição, estados explícitos de carregando/vazio/erro/conteúdo, tokens do tema).
- `HistoryScreen.kt` (3.309) dividido em arquivos de ≤ 500 linhas por responsabilidade; `HistoryViewModel` (536) e `HistoryUiState` (700) também no limite.
- Nenhum recurso útil dos dois ecrãs se perde (ver "Inventário").
- Navegação sem links quebrados: todo caminho que levava ao Calendário leva ao Histórico.

**Non-goals**
- Mudar regras de negócio: cálculo de saldo, status do dia, pendências, tolerâncias, banco de horas (ficam em `MontarDiasHistoricoUseCase` e nos casos de uso do domínio, intocados).
- Redesenhar Registrar/Editar ponto (Onda 1C), Relatórios/Gráficos (Onda 3) ou Configurações (Onda 2). A tela de edição do ponto continua a que existe.
- Mudar o formato do CSV exportado ou o modelo de dados.

**Anti-goals (falha mesmo que "funcione")**
- Perder a ação de editar feriado/ausência pelo calendário, a importação de feriados ou a exportação CSV.
- A grade ficar ilegível ou cortada em fonte 2.0× / 360 dp.
- Rolagem contínua travando ao carregar meses (performance).
- Mudar números de saldo/horas mostrados em relação à tela atual (regressão de cálculo).

## Estado atual (levantado em 2026-10-25, branch `feat/fase0-base`)

- **Histórico:** `HistoryScreen` já tem um modo calendário (`visualizacaoCalendario`, alternado por `toggleVisualizacao`) que empilha blocos de mês usando `CalendarView`, **só dos meses dos períodos selecionados** (`uniqueMonths`, sem rolagem contínua; o toque no dia vai direto a `onNavigateToDay`). A rolagem contínua e a regra de toque vêm só do Calendário. O `HistoryViewModel` gira em torno de `periodosSelecionados`/`PeriodoHistorico` (período RH a partir do `diaInicio` do emprego, saldo inicial do período); o `CalendarioViewModel` usa meses civis e chama `MontarDiasHistoricoUseCase` com `saldoInicialPeriodo = 0`. O `CalendarView` **já mostra** horas trabalhadas e saldo do dia na célula (`horasTrabalhadasFormatadas`, `saldoDiaFormatado`, ~linhas 353–367): a "célula rica" é refino visual e de pendência, não recurso novo. A preferência de visualização é persistida (`historicoVisualizacaoCalendario`). O Histórico também tem um modo lista com `DiaCard` expansível com `DiaCard` expansível. Tem: seletor de períodos (`PeriodoHistorico`, vários selecionáveis), navegação de período anterior/próximo/atual, filtros em chips e bottom sheet (`FiltroHistorico`), resumo do período configurável (`ResumoPeriodoCardItem`/`ResumoPeriodoPreset`, grade "masonry", arrastável), cards de saldo/banco de horas, diálogos de ausências/descanso, exportação CSV (`csvParaExportar`), atalho para Gráficos, FAB com nova ausência/feriado. Parâmetros: `onNavigateToDay`, `onNovaAusenciaComData`, `onNovoFeriadoComData`, `onNavigateToGraficos`.
- **Calendário:** `CalendarioScreen`/`CalendarioViewModel` (carrega mês a mês: `carregarMesAnterior`/`carregarProximoMes`, rolagem contínua), camadas `CamadaCalendario` (DIAS_LETIVOS, FERIADOS, AUSENCIAS, TODOS) traduzidas para `FiltroHistorico`, modo lista (`CalendarioModoLista`), `ImportarFeriadosDialog` (`importarFeriadosNacionais`), ativar/desativar feriado (`toggleFeriadoAtivo`), FAB Novo feriado/Nova ausência, e **regra de toque**: dia sem itens → vai ao Home do dia (`homeComData`); 1 feriado → edita o feriado; 1 ausência → edita a ausência; vários itens → bottom sheet de escolha (`diaComEscolha`).
- **Componentes:** `CalendarView` (541 linhas) e `CalendarLegend` em `presentation/components/CalendarView.kt`, usados pelos dois ecrãs.
- **Entradas de navegação:** `HISTORY_BASE`/`HISTORY` (`history?filtro={filtro}`) na barra inferior (`BottomNavItem`) e na `MeuPontoNavHost`; `CALENDARIO_BASE` aberto por `onNavigateToCalendarioGeral`, que também aparece em `SettingsMainScreen` (linhas ~454 e ~1271, item de configurações com palavras-chave "calendário", "férias", "abono").
- **Testes existentes:** `CalendarioViewModelTest`, `InfoDiaHistoricoTest`, `MontarDiasHistoricoUseCaseTest`. Não há teste do `HistoryViewModel` nem capturas Roborazzi do Histórico/Calendário.

## Inventário de recursos a preservar (ou decidir explicitamente)

| Recurso | Hoje em | Destino na tela única |
| --- | --- | --- |
| Calendário contínuo, rolagem em ambos os sentidos | Calendário | Padrão da tela |
| Lista de dias com card expansível | Histórico | Visão "Lista" |
| Camadas dias letivos / feriados / ausências | Calendário | Filtro de camadas na tela única |
| Importar feriados nacionais | Calendário | Menu da tela |
| Ativar/desativar feriado | Calendário (lista) | Painel do dia / visão lista (a confirmar) |
| Novo feriado / Nova ausência (FAB) | ambos | FAB ou menu da tela |
| Editar feriado/ausência pelo toque no dia | Calendário | Painel inferior do dia (um item por feriado/ausência do dia) |
| Filtros por tipo (`FiltroHistorico`) | Histórico | Mantidos |
| Resumo do período e arranjo configurável | Histórico | Cabeçalho compacto (ver "Meus palpites") |
| Seleção de períodos e navegação anterior/próximo/atual | Histórico | A decidir com o calendário contínuo (ver "Meus palpites") |
| Exportar CSV | Histórico | **Move para os Relatórios (Onda 3)**; o botão atual do Histórico fica até a Onda 3 entregar a exportação, para o dono não ficar sem exportar |
| Atalho para Gráficos | Histórico | Menu da tela |
| Saldo acumulado do banco de horas por dia | Histórico (lista) | Visão lista e painel do dia |

## Meus palpites (a conferir; não foram decididos pelo dono)

1. **Resumo no cabeçalho:** compacto (`quieter`), fixo no topo, com Trabalhado, Saldo e Pendências do **mês de RH que contém o dia visível** (do dia de início do mês de RH até o dia anterior do mês seguinte). Detalhes (meta, tolerâncias, banco de horas, preset do resumo) abrem num painel ao tocar no cabeçalho.
2. **Sem seleção de períodos no Histórico:** o `HistoryViewModel` hoje gira em torno de `periodosSelecionados`/`PeriodoHistorico`; isso sai e o carregamento passa a ser por janela de meses ao redor do dia visível, crescendo para trás e para frente (mecanismo do `CalendarioViewModel`: `carregarMesAnterior`/`carregarProximoMes`), reaproveitando `MontarDiasHistoricoUseCase`. **Risco:** isso troca o eixo de carga do `HistoryViewModel`, o que tensiona a regra "mover sem reescrever"; a mitigação é testes de caracterização do `MontarDiasHistoricoUseCase` e do saldo acumulado antes de mexer, mantendo o cálculo.
3. **Fonte grande:** acima da escala de fonte do projeto (`ResponsiveLayout`, faixa ≥ 1,6×) ou largura útil < 360 dp, a visão cai para Lista automaticamente, e o seletor permanece disponível.
4. **Painel do dia:** bottom sheet (celular) e painel lateral só se couber de forma simples no tablet paisagem; senão, o mesmo bottom sheet.
5. **Dia sem pontos nem itens:** o painel mostra "Sem registros" e o botão "Registrar ponto neste dia"/Corrigir leva ao fluxo existente (`homeComData`), como o toque faz hoje.
6. **Rota:** a rota `calendario` é removida; `onNavigateToCalendarioGeral` (Configurações) passa a abrir `history`. `history?filtro={filtro}` continua funcionando.
7. **Nome:** "Histórico" na barra inferior e no título; o item de Configurações que levava ao Calendário passa a dizer "Histórico".

8. **Ações no painel do dia (minha decisão, mínima):** o toque no dia sempre abre o painel; dele saem: **Corrigir ponto** (tela de edição existente), **Editar feriado** e **Editar ausência** (telas existentes, um botão por item do dia) e **Registrar/Novo** quando o dia está vazio. **Ativar/desativar feriado** fica na visão Lista (como no Calendário atual), não no painel.
9. **`history?filtro=`:** o argumento continua aceito; os valores `CALENDARIO` e `LISTA` de `FiltroHistorico` passam a escolher a visão inicial. A construção deve conferir os chamadores de `HISTORY` com filtro (Home, atalhos, widget) antes de remover qualquer valor.

## Restrições herdadas (spec mestre e `CLAUDE.md`)

- Regras de negócio validadas intocáveis; refatoração = mover sem reescrever; suíte JVM verde após cada divisão (≈1.800 testes, 0 falhas); `compileDebugKotlin` → testes → capturas a cada passo; testes de caracterização do `HistoryViewModel` antes de dividir; capturas Roborazzi antes/depois; nenhuma alteração ou remoção de teste para passar.
- `tools/check_tokens.sh` e `tools/check_tamanho_arquivos.sh` não podem piorar; os arquivos da onda saem das allowlists quando chegarem ao limite.
- Cores e raios só por tokens do tema; textos em pt-BR; tablet e fonte 2.0× a 360 dp validados.
- Aparelho do dono tem dados reais: backup prévio e instalar por cima.
- `docs/`, `.superpowers/` e `.claude/worktrees/` são só locais.
- Trabalho em worktree `.claude/worktrees/onda-1b`, branch `feat/onda-1b-historico`, PR contra `master`. **Meu chamado:** a branch parte de `feat/fase0-base` (precisa da catraca de tamanho e do `DESIGN.md` novo) até o PR #90 ser mesclado; depois, rebase em `master`.

## Critérios de pronto da onda

1. Existe uma única tela Histórico; a rota `calendario` e os arquivos mortos de `screen/calendario` foram removidos; nenhum link do app, da barra inferior, de Configurações ou do Home quebra.
2. Todos os recursos do inventário estão presentes ou têm destino decidido e registrado.
3. Nenhum arquivo `.kt` da tela passa de 500 linhas; `HistoryScreen`, `HistoryViewModel` e `HistoryUiState` saem das allowlists de tamanho.
4. Padrão de fluxo aplicado: `HistoryUiState`, `HistoryAction`, `HistoryUiEvent`, `HistoryViewModel`, `HistoryScreen` só compõe; estados de carregando, vazio e erro em pt-BR.
5. Saldos, horas e status dos dias idênticos aos da versão anterior para os mesmos dados (provado por testes de caracterização e pelos testes existentes de `MontarDiasHistoricoUseCase` e `InfoDiaHistorico`).
6. Capturas Roborazzi do Histórico (calendário, lista, painel do dia, estados vazio/erro, escuro, tablet, fonte 2.0× a 360 dp) gravadas e verdes.
7. `check_tokens.sh` sem dívida nova nos arquivos da onda; suíte JVM com 0 falhas; validação no aparelho com backup prévio.
8. Comandos Impeccable aplicados e registrados: `critique` → `distill`/`layout` → `adapt` (tablet) → `quieter` → `polish`; `harden` (vazio/erro), `optimize` (recomposição da rolagem contínua).

## O que fica para quem for planejar

- A divisão exata de `HistoryScreen.kt` em arquivos e o desenho de `HistoryUiState`/`HistoryAction`/`HistoryUiEvent`.
- Como migrar o carregamento mês a mês do `CalendarioViewModel` para o `HistoryViewModel` sem mudar o cálculo (reaproveitar `MontarDiasHistoricoUseCase`).
- Valores de tipografia, espaçamento e a célula do dia em `CalendarView` (dentro dos tokens da direção A).
- Metas de desempenho da rolagem contínua e como medi-las.
- O limite exato de escala de fonte/largura para a troca automática para a lista.
