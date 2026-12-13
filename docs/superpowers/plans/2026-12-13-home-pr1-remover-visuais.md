# Home, PR 1 de 6: remover os três visuais alternativos

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** deixar só o visual Material 3, sem mudar nada do que o usuário do Material 3 vê.

**Architecture:** primeiro os componentes perdem as variantes (o enum ainda existe e compila); depois sai a
escolha do visual, da tela de Aparência até o `Theme`; por fim cores, documentação e catracas. Só há remoção.

**Tech Stack:** Kotlin, Compose/Material 3, DataStore, Hilt, Roborazzi (JVM).

**Spec:** `docs/superpowers/specs/2026-12-13-redesenho-home-design.md` (seção "Remoção dos outros visuais").
Os PRs 2 a 6 ganham plano próprio depois que o anterior estiver na master.

## Global Constraints

- "o Material 3 não muda": nenhuma captura `*material3*` nem captura sem estilo no nome pode mudar. Não regravar.
- Ficam para o PR 2: `components/painel/SplitFlap.kt` (inclui `PainelBox`), cores `Painel*`, fonte Archivo
  (`PainelDigitFontFamily`, `res/font/archivo_variable.ttf`). O modal de registro e as boas-vindas os usam.
- "Quem tinha um deles escolhido passa a ver o Material 3, sem aviso e sem migração de banco."
- `PainelListaDetalhe`, `ModoPainelHome` e as capturas `painel_dia_*` são sobre dois painéis: **não mexer**.
- Nada muda em `EstiloVisualizacaoTurno` (linha do tempo × blocos) nem em `EstiloResumoDia`.
- Comentários em pt-BR; sem literais novos de cor ou raio.
- `export JAVA_HOME=/Library/Java/JavaVirtualMachines/jdk-21.jdk/Contents/Home`

## Review Focus

1. Aparelho com `estilo_visual = painel_aeroporto` (ou extrato/carteira) salvo: abre no Material 3, sem travar
   (teste no aparelho, Task 3).
2. Aparência sem a seção "Visual do app": as outras seções continuam e a busca das configurações ainda rola e
   destaca "Visualização de turnos" (teste no aparelho, Task 3).
3. Resumo nos três tamanhos com saldo negativo e banco positivo mantém as cores que eram do ramo não-Painel
   (capturas `resumo_*_material3_telefone`, Task 1).
4. Fonte 2.0×: nenhum componente muda de tamanho ou quebra (capturas `*_fonte2x`, Tasks 1 e 2).
5. `SplitFlap` no modal de registro e nas boas-vindas continua igual (teste no aparelho, Task 3).

---

### Task 1: Componentes só com a variante Material 3

**Files** (base `app/src/main/java/br/com/tlmacedo/meuponto/presentation/components/`):
- Delete: `PontoItem.kt` (sem nenhum chamador)
- Modify: `ProximoPontoCard.kt`, `ResumoCard.kt`, `ResumoCardExpandido.kt`, `ResumoCardResumido.kt`
- Modify: `app/src/test/java/br/com/tlmacedo/meuponto/presentation/screen/home/captura/HomeCapturaTest.kt`
- Delete: em `app/src/test/snapshots/home/`, os oito `resumo_*_{extrato,ctps,painel}_telefone.png`

**Interfaces:**
- Produces: as assinaturas públicas de `ProximoPontoCard`, `ResumoCard`, `ExpandedMetricCardsRow` e
  `CompactMetricRow` **não mudam**; nenhum arquivo de `components/` referencia `LocalVisualStyle`.

- [ ] **Step 1: criar o worktree e medir a base**

```bash
cd /Volumes/Development/apps/MeusPontos/MeuPonto
git worktree add .claude/worktrees/home-so-material3 -b feat/home-so-material3 master
cp -n local.properties secrets.properties .claude/worktrees/home-so-material3/ 2>/dev/null
cp -n app/google-services.json .claude/worktrees/home-so-material3/app/ 2>/dev/null
mv docs/superpowers/plans/2026-12-13-home-pr1-remover-visuais.md .claude/worktrees/home-so-material3/docs/superpowers/plans/
cd .claude/worktrees/home-so-material3
git add docs/superpowers/plans && git commit -m "docs(plan): PR 1 do redesenho da Home"
./gradlew :app:verifyRoborazziDebug
```
Expected: BUILD SUCCESSFUL. Se só `DocumentosFeriasCapturaTest > previa_fonte2x` falhar (C-47, instável),
rodar essa classe sozinha e seguir se passar. Qualquer outra falha: parar e relatar.

- [ ] **Step 2: tirar as capturas e testes dos visuais removidos** em `HomeCapturaTest.kt`: apagar
  `diaNormal_painelEmbarque_telefone` (com o `@Ignore` e o comentário), os oito `resumo*_extrato/_ctps/_painel`,
  o parâmetro `pele` de `resumo(nome, modo)` e o parâmetro `estilo` de `capturar(...)`; chamar
  `MeuPontoTheme(temaForcado = tema, estiloVisualForcado = "material3")`. Apagar os oito PNGs.

- [ ] **Step 3: remover as variantes.** Cada `when (LocalVisualStyle.current)` vira o corpo do ramo
  `MATERIAL3`, renomeado sem o sufixo quando o invólucro fica vazio (`ProximoPontoCard`, `MetricMiniCard`,
  `CompactMetricLine`). Apagar as funções `*Painel`, `*Extrato`, `*Ctps` e `RotuloProximoPonto` se ficar sem
  uso. Em `ResumoCard.kt`, apagar `isPainel` e manter em cada cor o lado `else`. Atualizar o KDoc de
  `ProximoPontoCard` e apagar `PontoItem.kt`.

- [ ] **Step 4: verificar que nada do Material 3 mudou**

Run: `./gradlew :app:verifyRoborazziDebug`
Expected: BUILD SUCCESSFUL, `git status app/src/test/snapshots` mostra só as oito remoções.

- [ ] **Step 5: commit** — `refactor(home): remove variantes visuais dos componentes`

---

### Task 2: Remover a escolha do visual

**Files** (base `app/src/main/java/br/com/tlmacedo/meuponto/`):
- Delete: `presentation/theme/AppVisualStyle.kt`
- Modify: `presentation/theme/Theme.kt` (parâmetro `estiloVisualForcado` e `LocalVisualStyle provides`)
- Modify: `presentation/MainActivity.kt`, `presentation/MainViewModel.kt` (`estiloVisual`)
- Modify: `presentation/screen/settings/design/AparenciaScreen.kt` (item "Visual do app", `EstiloVisualOption`,
  imports que sobrarem), `AparenciaViewModel.kt` (`estiloVisualSelecionado`, `SelecionarEstiloVisual`,
  `observarEstiloVisual`, `selecionarEstiloVisual`)
- Modify: `domain/repository/PreferenciasRepository.kt` e `data/repository/PreferenciasRepositoryImpl.kt`
  (`obterEstiloVisual`, `definirEstiloVisual`, `observarEstiloVisual`, chave e padrão `ESTILO_VISUAL`)
- Modify (tirar o argumento `estiloVisualForcado`): `HomeCapturaTest.kt`, `CompartilharDiaContentTest.kt`,
  `ConciliacaoCapturaTest.kt`, `FeriasCapturaTest.kt`, `DocumentosFeriasCapturaTest.kt`

**Interfaces:**
- Produces: `MeuPontoTheme` sem o parâmetro `estiloVisualForcado`; `PreferenciasRepository` sem os três métodos.
  As funções de `EstiloVisualizacaoTurno` permanecem.

- [ ] **Step 1: apagar na ordem tela → ViewModel → repositório → tema → enum → testes** (lista acima).
  A chave `estilo_visual` que ficar no DataStore do aparelho é ignorada; não escrever limpeza.

- [ ] **Step 2: confirmar que não sobrou referência**

Run: `grep -rnE "AppVisualStyle|LocalVisualStyle|EstiloVisual\(|estiloVisualForcado|ESTILO_VISUAL\b|SelecionarEstiloVisual\b" app/src`
Expected: nenhuma linha.

- [ ] **Step 3: testes e capturas**

Run: `./gradlew :app:verifyRoborazziDebug`
Expected: BUILD SUCCESSFUL, sem PNG alterado.

- [ ] **Step 4: commit** — `refactor(aparencia): remove a escolha de visual do app`

---

### Task 3: Cores, documentação, catracas e aparelho

**Files:**
- Modify: `presentation/theme/Color.kt` (apagar todas as `Extrato*` e `Ctps*` e seus comentários)
- Modify: `DESIGN.md` (descrição no topo, parágrafo da linha 95, "Do's and Don'ts" e a seção "Visual
  alternativo": o Painel não é mais um visual selecionável; `SplitFlap` e Archivo seguem só no modal de
  registro e nas boas-vindas até o PR 2)
- Modify: `tools/tamanho_allowlist.txt` (regerado)
- Modify: `docs/PLANEJAMENTO.md` (PR 1 do redesenho feito)

- [ ] **Step 1: apagar as cores e conferir**

Run: `grep -rnE "\b(Extrato(Papel|Tinta|Linha|Verde|Vermelho)|Ctps[A-Za-z]+)\b" app/src/main`
Expected: nenhuma linha. (Nomes como `ExtratoOficialEvento` são da conciliação e ficam.)

- [ ] **Step 2: documentos e catracas**

Run: `tools/check_tamanho_arquivos.sh --gerar && tools/check_tamanho_arquivos.sh && tools/check_tokens.sh`
Expected: as duas passam; no diff da allowlist só há linhas que saem ou diminuem.

- [ ] **Step 3: build e lint**

Run: `./gradlew :app:assembleDebug :app:lintDebug`
Expected: BUILD SUCCESSFUL, sem erro de recurso ou import novo.

- [ ] **Step 4: aparelho** (ver "Aparelho do usuário" no CLAUDE.md): `adb devices`; `am force-stop`; backup com
  `adb exec-out run-as br.com.tlmacedo.meuponto.debug tar -cf - databases files > docs/export_meu_ponto/<nome>.tar`
  (no checkout principal); `adb install -r`. Conferir: Home nos três tamanhos de resumo; modal de registro
  (abrir e fechar sem confirmar); Aparência sem "Visual do app" e busca levando a "Visualização de turnos";
  logcat sem FATAL. Restaurar com `cat $B | adb shell -T run-as <pkg> tar -xf -` após force-stop e comparar os
  hashes de `meuponto.db` e `-wal`.
  Não gravar estilo antigo no aparelho à força: se o DataStore do dono já tiver outro valor, só confirmar que
  abriu no Material 3; senão, registrar que o item 1 do Review Focus ficou coberto apenas pela remoção do código.

- [ ] **Step 5: commit** — `chore(design): remove cores e documentação dos visuais removidos`

- [ ] **Step 6: fluxo pós-desenvolvimento:** revisão (`/code-review:code-review` e, por serem muitos arquivos,
  `/pr-review-toolkit:review-pr`, subagentes Sonnet), PR, merge, `git pull` na master, testes, remover branch e
  worktree.
