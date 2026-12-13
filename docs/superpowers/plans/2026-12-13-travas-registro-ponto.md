# Travas de registro de ponto (C-60, C-61) — plano de implementação

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** impedir ponto a menos de 5 minutos de outro e registrar o comprovante no dia certo.

**Architecture:** uma regra pura no domínio, consultada por todo caminho que grava ponto; a decisão sobre a data do
comprovante é outra função pura. A Home mostra um único tipo de aviso (`AvisoRegistro`) em diálogo.

**Tech Stack:** Kotlin, Compose, Hilt, JUnit + MockK + coroutines-test, Roborazzi.

**Spec:** `docs/superpowers/specs/2026-12-13-travas-registro-ponto-design.md`

## Global Constraints

- Bloqueia com **menos de 5 minutos**; exatamente 5 passa. Compara `dataHora` real, sem segundos, do mesmo emprego,
  sem excluídos, buscando competência de D−1 a D+1.
- Fora da regra: importação, restauração (lixeira e backup) e pontos já gravados.
- Sem migração de banco. Textos em pt-BR. Cores e raios só por tokens do tema.
- Catraca de tamanho: `HomeUiState.kt` (999) e `HomeScreen.kt` (925) não podem crescer; `HomeRegistroPontoModal.kt`
  (496) e `HomeFotoOcrModais.kt` (472) têm teto de 500.
- Testes novos não dependem de `LocalDate.now()` na função testada (`hoje` é parâmetro).
- `export JAVA_HOME=/Library/Java/JavaVirtualMachines/jdk-21.jdk/Contents/Home`.
- Caminhos abaixo relativos a `app/src/main/java/br/com/tlmacedo/meuponto/` (testes: `app/src/test/java/…` espelhado).

## Review Focus

1. Ponto às 00:02 com outro às 23:58 da véspera (competências diferentes): bloqueia. (T1)
2. Editar só NSR ou observação de um par antigo já próximo: salva. (T4)
3. Dois comprovantes iguais ou próximos na mesma foto: o segundo é recusado e o resumo diz por quê. (T6)
4. "Registrar em <dia>" quando o dia é de férias ou falta: não registra e avisa. (T5)
5. Dois toques seguidos no widget: avisa o motivo, sem abrir o modal em laço. (T2)

---

### Task 1: regra de intervalo mínimo e registro

**Files:**
- Create: `domain/usecase/ponto/IntervaloMinimoPontosRegra.kt`
- Modify: `domain/usecase/ponto/RegistrarPontoUseCase.kt`
- Test: `domain/usecase/ponto/IntervaloMinimoPontosRegraTest.kt` (novo), `RegistrarPontoUseCaseTest.kt`

**Interfaces — Produces:**
```kotlin
data class ConflitoIntervalo(val ponto: Ponto, val descricao: String, val minutos: Long)
object IntervaloMinimoPontosRegra {
    const val MINUTOS_MINIMOS = 5L
    fun conflito(novaDataHora: LocalDateTime, vizinhos: List<Ponto>, ignorarPontoId: Long? = null): ConflitoIntervalo?
    suspend fun buscarConflito(repository: PontoRepository, empregoId: Long, novaDataHora: LocalDateTime,
        ignorarPontoId: Long? = null): ConflitoIntervalo?
}
// RegistrarPontoUseCase.Resultado
data class IntervaloMinimo(val conflito: ConflitoIntervalo) : Resultado()
```
`descricao` é `proximoPontoDescricao(posição do ponto entre os de mesma competência)`. `buscarConflito` usa
`buscarPorEmpregoEPeriodo(empregoId, data − 1, data + 1)`. Havendo vários, vale o mais próximo.

- [ ] **Step 1: testes da regra** — `mesmoMinuto_conflita` (minutos 0), `quatroMinutos_antesEDepois_conflita`,
  `cincoMinutos_passa`, `viradaDaMeiaNoite_2358e0002_conflita`, `ignoraOProprioPonto`,
  `descricaoDoConflito_segundaBatidaEhSaida`, `buscarConflito_consultaDMenos1aDMais1DoEmprego` (coVerify).
- [ ] **Step 2: testes do caso de uso** — `pontoProximo_devolveIntervaloMinimo_eNaoInsere` (`coVerify(exactly = 0)`
  em `inserir`), `pontoACincoMinutos_insere`. Stub explícito de `buscarPorEmpregoEPeriodo`.
- [ ] **Step 3:** `./gradlew :app:testDebugUnitTest --tests '*IntervaloMinimoPontosRegraTest' --tests '*RegistrarPontoUseCaseTest'`
  — Expected: falha de compilação (regra e resultado não existem).
- [ ] **Step 4:** implementar; no caso de uso a verificação entra depois do limite de pontos e antes da tolerância.
  Ramos mínimos nos `when` exaustivos para compilar (a Home usa `MostrarErro` até a Task 3).
- [ ] **Step 5:** mesmo comando — Expected: PASS. Commit `feat(ponto): intervalo mínimo de 5 minutos no registro`.

### Task 2: widget, relógio, registro rápido e localização

**Files:**
- Modify: `domain/usecase/ponto/RegistrarPontoSemUiUseCase.kt`, `data/service/wear/WearSyncListenerService.kt`,
  `presentation/widget/WidgetRegistrarPontoActionCallback.kt`, `presentation/MainViewModel.kt`, `worker/GeofenceWorker.kt`
- Test: `domain/usecase/ponto/RegistrarPontoSemUiUseCaseTest.kt`, `worker/GeofenceWorkerTest.kt` (novos)

**Interfaces — Produces:** `RegistrarPontoSemUiUseCase.Motivo.INTERVALO_MINIMO`.

- [ ] **Step 1: testes** — `intervaloMinimo_pedeAbrirAppComMotivo`;
  `geofence_comPontoProximo_naoInsere_eDevolveSuccess`, `geofence_semConflito_insere` (worker construído com mocks).
- [ ] **Step 2:** rodar `--tests '*RegistrarPontoSemUiUseCaseTest' --tests '*GeofenceWorkerTest'` — Expected: FAIL.
- [ ] **Step 3:** implementar. Relógio: "Já existe um ponto a menos de 5 minutos: complete pelo celular".
  Widget e registro rápido: `Toast` "Ponto não registrado: já existe um a menos de 5 minutos." e **não** abrir o
  modal. Geofence: `Timber.w` com horário pretendido e do conflito; `Result.success()` (retry entraria em laço).
- [ ] **Step 4:** rodar — Expected: PASS. Commit `feat(ponto): trava de 5 minutos no widget, relógio e localização`.

### Task 3: diálogo "Ponto não registrado"

**Files:**
- Create: `presentation/screen/home/RegistrarPontoModalState.kt` (mover a classe de `HomeUiState.kt`),
  `presentation/screen/home/AvisoRegistro.kt`, `presentation/components/AvisoRegistroDialog.kt`
- Modify: `HomeUiState.kt` (`EdicaoModalState.aviso`), `HomeAction.kt` (`FecharAvisoRegistro`),
  `HomeDespachanteDeAcoes.kt`, `HomeDialogs.kt`, `HomeRegistroPontoModal.kt`, `tools/tamanho_allowlist.txt`
- Test: `presentation/screen/home/HomeViewModelRegistroPontoCaracterizacaoTest.kt`,
  `presentation/screen/home/captura/AvisoRegistroCapturaTest.kt` (novo)

**Interfaces — Produces:**
```kotlin
sealed interface AvisoRegistro {
    data class IntervaloMinimo(val conflito: ConflitoIntervalo, val tentativa: LocalDateTime) : AvisoRegistro
}
// RegistrarPontoModalState.aviso: AvisoRegistro? = null ; EdicaoModalState.aviso: AvisoRegistro? = null
@Composable fun AvisoRegistroDialog(aviso: AvisoRegistro, onPrincipal: () -> Unit, onSecundario: () -> Unit, onCancelar: () -> Unit)
```
Textos: título "Ponto não registrado"; "Já existe {descrição} às HH:mm em {EEE, dd/MM}. O novo horário, HH:mm, fica
a N min dele." (N = 0: "no mesmo minuto dele"); "São necessários pelo menos 5 minutos entre dois pontos.";
botões "Mudar o horário" (fecha o aviso e, no registro, abre o seletor de hora) e "Cancelar" (fecha o modal).

- [ ] **Step 1: testes** — `intervaloMinimo_mantemModalAbertoComAviso`, `fecharAviso_limpaSoOAviso`; capturas do
  diálogo normal e com fonte 2.0× em 360dp.
- [ ] **Step 2:** rodar — Expected: FAIL.
- [ ] **Step 3:** implementar conforme o mockup aprovado; gravar capturas
  (`recordRoborazziDebug --tests '*AvisoRegistroCapturaTest'`) e olhar as imagens.
- [ ] **Step 4:** rodar testes e `tools/check_tamanho_arquivos.sh --gerar && tools/check_tamanho_arquivos.sh &&
  tools/check_tokens.sh` — Expected: PASS, `HomeUiState.kt` menor. Commit `feat(home): aviso de ponto muito próximo`.

### Task 4: trava na edição

**Files:**
- Modify: `presentation/screen/home/HomeModaisPonto.kt`, `presentation/screen/editponto/EditPontoViewModel.kt`
- Test: `HomeViewModelModaisPontoCaracterizacaoTest.kt`, `editponto/EditPontoViewModelTest.kt`

**Interfaces — Consumes:** `IntervaloMinimoPontosRegra.buscarConflito` (T1), `AvisoRegistro.IntervaloMinimo` (T3).

- [ ] **Step 1: testes** — modal da Home: `mudarHoraParaPertoDeOutro_naoSalva_eMostraAviso`,
  `editarSoNsrDeParProximo_salva`; tela de edição: `mudarData_paraPertoDeOutro_naoSalva`,
  `mudarEmprego_conflitaNoDestino_naoSalva`, `editarSoObservacao_salva`.
- [ ] **Step 2:** rodar — Expected: FAIL.
- [ ] **Step 3:** implementar. A verificação vem **antes** de qualquer efeito em foto. Candidato = a mesma expressão
  que será salva. Home: só quando `hora != pontoAtual.hora`. Tela: só quando data, hora ou emprego mudaram; usar o
  emprego de destino; erro no `erro` da tela com o mesmo texto do diálogo.
- [ ] **Step 4:** rodar — Expected: PASS. Commit `feat(ponto): trava de 5 minutos na edição`.

### Task 5: data do comprovante (um comprovante)

**Files:**
- Create: `domain/usecase/ocr/DecidirDataComprovante.kt`, `presentation/screen/home/HomeAvisoRegistro.kt`
- Modify: `AvisoRegistro.kt`, `AvisoRegistroDialog.kt`, `HomeAction.kt`, `HomeDespachanteDeAcoes.kt`,
  `HomeViewModel.kt`, `HomeFotoOcrModais.kt`, `HomeRegistroPontoModal.kt`
- Test: `domain/usecase/ocr/DecidirDataComprovanteTest.kt` (novo), `HomeViewModelFotoOcrCaracterizacaoTest.kt`,
  `AvisoRegistroCapturaTest.kt`

**Interfaces — Produces:**
```kotlin
enum class DecisaoDataComprovante { SEGUE, DIVERGENTE, DIA_SEGUINTE, FUTURA }
fun decidirDataComprovante(dataLida: LocalDate?, dataCompetencia: LocalDate, hoje: LocalDate): DecisaoDataComprovante
// AvisoRegistro
data class DataDivergente(val dataComprovante: LocalDate, val dataTela: LocalDate, val hora: LocalTime?)
data class DiaSeguinte(val dataComprovante: LocalDate, val dataTela: LocalDate, val hora: LocalTime?)
data class DataFutura(val dataComprovante: LocalDate)
// HomeAction: ConfirmarDataComprovante, ConfirmarSaidaDiaSeguinte
```
Ordem da decisão: nula ou igual → SEGUE; depois de hoje → FUTURA; competência + 1 → DIA_SEGUINTE; resto → DIVERGENTE.

- [ ] **Step 1: testes da decisão** — os cinco casos, mais `diaSeguinteQueAindaNaoChegou_eFutura`.
- [ ] **Step 2: testes da Home** — `dataDiferente_abreAviso_eNaoMudaOModal` (com validar comprovante ligado e
  desligado), `confirmar_vaiParaODiaERegistraNele`, `confirmar_emDiaDeFerias_naoRegistra`,
  `saidaDaJornada_registraComoDiaSeguinte`, `dataFutura_descartaAFoto`. Ajustar o teste antigo que espera a recusa
  "não corresponde ao dia selecionado".
- [ ] **Step 3:** rodar — Expected: FAIL.
- [ ] **Step 4:** implementar. "Registrar em <dia>": `selecionarData`, aguardar
  `_uiState.first { it.dataSelecionada == alvo && !it.isLoading }` (as validações precisam dos pontos daquele dia);
  se `!podeRegistrarPonto`, fechar o modal e `MostrarErro("Não é possível registrar ponto em dd/MM.")`; senão ajustar
  competência e `dataHora` e chamar `confirmarRegistroPontoModal()`. "Cancelar": descarta a foto, mantém o modal.
  Textos como no mockup `travas-registro.png`; a mensagem de sucesso ganha " em dd/MM" quando não é hoje.
- [ ] **Step 5:** rodar, gravar capturas dos dois diálogos novos, catraca de tamanho — Expected: PASS.
  Commit `feat(home): registra o comprovante no dia lido, com confirmação`.

### Task 6: vários comprovantes

**Files:**
- Create: `presentation/screen/home/HomeMultiplosComprovantes.kt` (extrair `processarMultiplosComprovantes`)
- Modify: `HomeFotoOcrModais.kt`, `HomeAvisoRegistro.kt`, `AvisoRegistro.kt`, `AvisoRegistroDialog.kt`
- Test: `HomeViewModelFotoOcrCaracterizacaoTest.kt`

**Interfaces — Produces:** `AvisoRegistro.DatasNoLote(resultados: List<PontoOcrResult>, datas: List<LocalDate>)`.

- [ ] **Step 1: testes** — `loteComDataDiferente_pedeUmaConfirmacao_eRegistraCadaUmNaSuaData`,
  `loteCancelado_naoRegistra`, `loteComDoisProximos_resumoContaORecusado`, `loteComDataFutura_ignoraEConta`.
- [ ] **Step 2:** rodar — Expected: FAIL.
- [ ] **Step 3:** implementar. Todas as datas iguais à da tela: registra direto. Senão o modal fica aberto com o
  aviso "Datas diferentes nos comprovantes" (lista as datas; "Registrar nas datas lidas" / "Cancelar"). A recusa por
  data some. Resumo: "Registrados N pontos." + " M ignorados por divergência de dados." + " K a menos de 5 min de
  outro." + " J com data no futuro." (só as partes com valor > 0).
- [ ] **Step 4:** rodar e catraca — Expected: PASS. Commit `feat(home): vários comprovantes nas datas lidas`.

### Task 7: fechamento

- [ ] **Step 1:** C-60 e C-61 para `Implementada` em `plano-correcoes.md`; resumir em `docs/PLANEJAMENTO.md`.
- [ ] **Step 2:** `./gradlew :app:verifyRoborazziDebug :app:assembleDebug :app:lintDebug` e as duas catracas —
  Expected: BUILD SUCCESSFUL (instável conhecido: `previa_tabletPaisagem`, rodar de novo).
- [ ] **Step 3:** aparelho com backup (fluxo do `CLAUDE.md`): ponto a menos de 5 min bloqueado; comprovante de outro
  dia pede confirmação. Restaurar e conferir hashes.
- [ ] **Step 4:** `/code-review:code-review` e `/pr-review-toolkit:review-pr` (Sonnet), PR, merge, apagar o plano,
  `git pull`, remover branch e worktree.
