# Lista do Histórico com categoria, descrição e período (PR d) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Cada cartão de dia da Lista do Histórico mostra a cor da categoria (feriado roxo, férias turquesa, falta âmbar), a descrição ("Feriado · Tiradentes", "Férias · 3/20 dias") com a sigla do feriado e uma barra lateral para os dias que entram no período do resumo, consistente com o calendário (PRs b e c).

**Architecture:** Reaproveita as funções do PR (c) (`categoriaDoDia`, `nomeCurtoDoFeriado`, `descricaoDiasDeFerias`, `siglaDoFeriado`, `corDaCategoria`, `fundoTingidoDaCategoria`, `corTextoDaCategoria`, `descricaoDaCategoria`, `ausenciaDaCategoria`) e do PR (b) (`marcaDoDiaNoPeriodo`, `periodoDestacadoDoCalendario`). `DiaCard` ganha `categoria` e `marcaPeriodo` por parâmetro; o período chega de `HistoryCorpo` por `DiaListaComFeriado`. Sem mexer em `HistoryViewModel.kt`/`HistoryUiState.kt` nem no cálculo.

**Tech Stack:** Kotlin, Compose Material3, Robolectric/Roborazzi (JVM), `appColors`.

**Spec:** `docs/superpowers/specs/2026-11-02-onda-visual-historico-design.md` (decisões 2, 4, 5 e 6: "cada cartão de dia da Lista ganha a cor da categoria, a sigla/bandeira do tipo do feriado e uma marca do período (ex.: barra lateral); consistente em qualquer tamanho de fonte"). Rulings e minors do PR (c): `docs/superpowers/plans/RETOMAR-2026-11-04.md`.

## Global Constraints

- Só tokens do tema; nenhum `Color(0x…)`/`RoundedCornerShape(N.dp)` novo (`tools/check_tokens.sh`). `presentation/*.kt` ≤ 500 linhas (`tools/check_tamanho_arquivos.sh`; `HistoryDiaCard.kt` tem 201). `HistoryViewModel.kt` (494) e `HistoryUiState.kt` (483) NÃO crescem.
- Cores de categoria: "Feriado: roxo · Férias: turquesa · Falta: âmbar. Nunca verde/vermelho para categorias." Precedência Feriado > Férias > Falta (a de `categoriaDoDia`). Feriado desativado continua fora (item próprio `FeriadoInativo`, sem cor/sigla).
- Fundo da categoria = cor do tema translúcida (mesma conta de `fundoTingidoDaCategoria`, alpha 0,34 sobre a superfície); borda 2 dp cor cheia só no calendário (na Lista: sem borda, o cartão já tem forma; avaliar na captura); texto em cor de contraste: tipo/descrição ≥ 7:1 e demais textos do cartão ≥ 4,5:1 sobre o fundo composto, nos dois temas, provado por teste.
- Não depender só de cor: tipo e descrição em texto, bandeira no feriado, barra do período + frase do leitor de tela ("dentro do período do resumo").
- Consistente em qualquer fonte: a Lista é a visão forçada com `fontScale >= 1,6` ou largura < 360 dp (`deveForcarLista`); a 2,0× nada pode cortar (texto quebra em mais linhas, não trunca). O dono usa fonte 0,8.
- Comentários e textos em pt-BR. A tela de Ausências e o calendário não mudam.

## Rulings do plano

- **Descrição na Lista** mostra o nome COMPLETO do feriado e a sigla ("Feriado · Tiradentes (Nac.)"), pois há espaço; nome curto só se faltar largura. Férias: "Férias · 3/20 dias". Falta: "Falta" (+ "justificada" quando for). Substitui `descricaoCurta` só quando houver categoria e ela repetir a mesma informação; pendência continua visível (marca/selo existente).
- **Barra do período:** faixa lateral esquerda de 4 dp na cor `appColors.info` (a mesma do calendário) para todo dia com `marcaDoDiaNoPeriodo != NENHUMA`; primeiro/último dia do período sem marca extra (a lista é contínua).
- **Período usado:** `periodoDestacadoDoCalendario(uiState)` (= `periodoResumoVisivel`), o mesmo do calendário.
- Custo se errado: ajuste de texto/constantes, sem efeito em dados.

## Review Focus

1. Dia com feriado E pontos na Lista: mostra horas/turnos e a categoria sem perder a seta e o selo de pendência. → Task 1.
2. Fonte 2,0× e 360 dp: texto longo ("Nossa Senhora Aparecida", "Proclamação da República") quebra, nunca corta. → Task 1/2 (captura `lista_fonte2x`).
3. Feriado desativado, dia sem categoria e dia fora do período: cartão idêntico ao de hoje. → Task 1.
4. Contraste do texto do cartão (data, dia da semana, horas, turnos, selo) sobre o fundo da categoria nos temas claro e escuro. → Task 1.
5. Barra do período some em dia fora do período e no modo sem período (null). → Task 1.

---

### Task 1: Cartão de dia com categoria, descrição e barra do período

**Files:**
- Modify: `app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/history/HistoryDiaCard.kt` (parâmetros `categoria: CategoriaDia?`, `marcaPeriodo: MarcaPeriodo`)
- Create: `app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/history/HistoryDiaCategoria.kt` (composables e funções puras da categoria no cartão, para manter `HistoryDiaCard.kt` enxuto)
- Test: `app/src/test/java/br/com/tlmacedo/meuponto/presentation/screen/history/HistoryDiaCardCategoriaTest.kt` (novo)

**Interfaces:**
- Consumes: `categoriaDoDia(info)`, `corDaCategoria`, `fundoTingidoDaCategoria`, `corTextoDaCategoria` (`components/CalendarDiaCategoria.kt`), `ausenciaDaCategoria`, `descricaoDaCategoria` (`components/CalendarDiaDescricao.kt`), `nomeCurtoDoFeriado`, `descricaoDiasDeFerias`, `falaDiasDeFerias`, `siglaDoFeriado` (`HistoryCelulaDescricao.kt`/`HistoryCelulaCategoria.kt`), `MarcaPeriodo`, `corDoPeriodo()`.
- Produces:
  - `DiaCard(infoDia, onAbrirDia, modifier, marcaPeriodo: MarcaPeriodo = MarcaPeriodo.NENHUMA)` (a categoria sai de `categoriaDoDia(infoDia)` dentro do cartão)
  - `fun textoDaCategoriaNaLista(info: InfoDiaHistorico, categoria: CategoriaDia): String` (pura: "Feriado · Tiradentes (Nac.)", "Férias · 3/20 dias", "Falta", "Falta justificada")
  - `fun descreverDiaDaLista(info: InfoDiaHistorico, categoria: CategoriaDia?, marcaPeriodo: MarcaPeriodo): String` (frase do leitor: categoria, nome do feriado, "dia X de Y de férias", "dentro do período do resumo")

- [ ] **Step 1: Escrever os testes que falham** em `HistoryDiaCardCategoriaTest`: (a) `textoDaCategoriaNaLista` para feriado nacional "Tiradentes" → "Feriado · Tiradentes (Nac.)", municipal, feriado sem objeto `Feriado` → "Feriado", férias no dia do meio de 20 → "Férias · 3/20 dias", falta injustificada → "Falta", justificada → "Falta justificada"; (b) Robolectric: `DiaCard` de feriado com pontos mostra o texto da categoria e as horas, de feriado sem pontos mostra o texto, de dia sem categoria NÃO mostra nenhum texto de categoria (regressão: mesma árvore de textos de antes); (c) com `marcaPeriodo = DENTRO` existe o marcador semântico/`testTag` da barra do período e com `NENHUMA` não; (d) contraste: para as três categorias e os temas claro e escuro, `onSurface` e `onSurfaceVariant` sobre `fundoTingidoDaCategoria` ≥ 4,5:1 e `corTextoDaCategoria` ≥ 7:1 (reusar a função de contraste de `CalendarDiaContraste.kt` e o padrão de `CalendarDiaContrasteTest`); (e) `descreverDiaDaLista` com férias não duplica "Férias".
- [ ] **Step 2: Rodar** `./gradlew :app:testDebugUnitTest --tests "*HistoryDiaCardCategoriaTest*"` — esperado: FALHA de compilação (símbolos inexistentes).
- [ ] **Step 3: Implementar** `HistoryDiaCategoria.kt` (funções puras + composables `LinhaCategoriaDoDia` com bandeira no feriado e `BarraPeriodoDoDia` de 4 dp em `corDoPeriodo()`) e integrar em `DiaCard`: `containerColor` = `fundoTingidoDaCategoria` quando há categoria (senão `colorScheme.surface` como hoje); texto da categoria na cor `corTextoDaCategoria`; cores dos demais textos ajustadas até 4,5:1 com a função de contraste se `onSurfaceVariant` não bastar (como o PR c fez para saldo/banco); barra do período à esquerda do cartão (dentro do `Card`, sem mudar o `shape`); `semantics` do cartão com a frase de `descreverDiaDaLista` (o `Card` clicável já é um botão; usar `contentDescription`/`stateDescription` sem duplicar a leitura dos filhos, como `clearAndSetSemantics` na célula); na fonte grande (`isLargeFont`) a linha da categoria pode quebrar em várias linhas.
- [ ] **Step 4: Rodar o mesmo comando** — esperado: PASS; rodar também `*HistoryFeriadosInativosTest*` e `*HistoryCelulaDiaTest*` (inalterados).
- [ ] **Step 5: Commit** `feat(historico): cartão da Lista com cor de categoria, descrição e barra do período`.

### Task 2: Ligar o período à Lista e regravar capturas

**Files:**
- Modify: `app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/history/HistoryFeriados.kt` (`DiaListaComFeriado` recebe `periodoDestacado: PeriodoHistorico?` e calcula `marcaDoDiaNoPeriodo(info.data, periodo)`)
- Modify: `app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/history/HistoryCorpo.kt` (passa `periodoDestacadoDoCalendario(uiState)` na chamada da Lista)
- Modify: `app/src/test/java/br/com/tlmacedo/meuponto/presentation/screen/history/captura/HistoricoFixtures.kt` (fixture `lista()` com feriado com e sem pontos, férias, falta, falta justificada, nome longo, e dias dentro/fora do período)
- Test: `HistoryCorpoListaPeriodoTest` (Robolectric) + capturas `lista_*` em `app/src/test/snapshots/historico/`

**Interfaces:**
- Consumes: Task 1 (`DiaCard(..., marcaPeriodo)`), `marcaDoDiaNoPeriodo(data, periodo)`, `periodoDestacadoDoCalendario(uiState)`.
- Produces: `DiaListaComFeriado(infoDia, onAbrirDia, onAlternarFeriado, periodoDestacado: PeriodoHistorico? = null)`.

- [ ] **Step 1: Testes que falham** (`HistoryCorpoListaPeriodoTest`): com `periodoResumoVisivel` cobrindo parte dos dias, só os dias dentro têm a barra; período nulo → nenhuma barra; o dia de feriado desativado (`FeriadoInativo`) não tem barra nem cor.
- [ ] **Step 2: Rodar** `./gradlew :app:testDebugUnitTest --tests "*HistoryCorpoListaPeriodoTest*"` — esperado: FALHA.
- [ ] **Step 3: Implementar** o repasse em `DiaListaComFeriado`/`HistoryCorpo`; ampliar a fixture `lista()` com os casos acima (sem mudar `calendario()`).
- [ ] **Step 4: Rodar** o teste — PASS. Regravar SÓ as capturas da Lista (`./gradlew :app:recordRoborazziDebug --tests "*HistoricoCapturaTest*"`), reverter com `git checkout -- <png>` qualquer PNG que não seja de Lista (calendário e Ausências ficam sem diff) e **abrir as capturas** `lista_telefone`, `lista_escuro`, `lista_fonte2x`, `lista_tablet_paisagem`, `lista_feriados_*`: texto nunca cortado a 2,0×, categoria reconhecível nos dois temas, barra do período visível.
- [ ] **Step 5: Commit** `feat(historico): período e categoria na Lista (capturas regravadas)`.

### Task 3: Portão, revisão ampla e aparelho

**Files:** nenhum código novo (correções de revisão entram como commits próprios).

- [ ] **Step 1:** `./gradlew --stop`; em segundo plano `./gradlew :app:testDebugUnitTest :app:lintDebug --continue`, depois `:app:verifyRoborazziDebug`, `tools/check_tokens.sh`, `tools/check_tamanho_arquivos.sh`. Esperado: 0 falhas (há flakes de captura sob carga: repetir o teste isolado antes de concluir que é regressão; se a JVM cair com SIGSEGV, parar daemons e repetir).
- [ ] **Step 2:** Revisão ampla da branch (sem Critical/Important); corrigir.
- [ ] **Step 3: Aparelho** (`adb devices -l`; backup `tools/db_manage.sh backup`; `adb install -r`): forçar a Lista com `adb shell settings put system font_scale 2.0` (voltar para 0,8 no fim) e conferir: cartões de feriado (roxo, bandeira, nome, sigla), férias e falta se houver, barra do período nos dias do período, nada cortado, hoje intacto; Ausências e calendário (fonte 0,8) inalterados.
- [ ] **Step 4:** PR `feat(historico): Lista com cor de categoria, descrição e marca do período (onda visual, PR d)`; pedir confirmação do dono para mesclar; atualizar `plano-correcoes.md`, `PLANEJAMENTO.md`, RETOMAR e a memória por PR de docs.
