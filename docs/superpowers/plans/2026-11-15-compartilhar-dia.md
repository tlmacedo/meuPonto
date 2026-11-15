# Compartilhar horários e resumo do dia — Plano de implementação

> **Para agentes:** SUB-SKILL OBRIGATÓRIA: use superpowers:subagent-driven-development (recomendado) ou superpowers:executing-plans. Os passos usam caixas `- [ ]`.

**Objetivo:** botão no card Resumo do Dia que abre uma folha de opções e compartilha, por texto (com fotos opcionais), os horários e o resumo do dia pelo seletor do Android (WhatsApp, Teams).

**Arquitetura:** gerador de texto puro no domínio (testável na JVM), opções salvas no DataStore via `PreferenciasRepository`, folha em Compose na Home, intent de envio em `ComprovanteShareUtils`. O texto e as fotos são montados na camada da Home e entregues à tela por um `HomeUiEvent`, como os demais eventos únicos.

**Stack:** Kotlin, Compose, Hilt, DataStore, JUnit/MockK/Robolectric/Roborazzi.

**Spec:** `docs/superpowers/specs/2026-11-15-compartilhar-dia-design.md` (CHM-20261110-DED31C20).

## Restrições globais

- Comentários e KDoc em pt-BR; eventos Timber com ação, resultado esperado e recebido (regra do chamado).
- Nenhum cálculo de jornada/saldo/banco é alterado. O texto usa os valores **visuais** que o card já mostra: `uiState.horasTrabalhadasDiaVisualMinutos`, `saldoDiaVisualMinutos`, `bancoHorasVisualMinutos` (+ `tempoAbonadoMinutos`), nunca o bruto de `ResumoDia`.
- Formatação de tempo igual à do card: `formatarMinutos` ("04h 32min") e `formatarSaldo` ("-03h 40min"), hoje `internal` em `presentation/components/ResumoCardComum.kt`.
- Catracas: `tools/check_tokens.sh` (sem `Color(0x…)` nem `RoundedCornerShape(N.dp)` novos) e `tools/check_tamanho_arquivos.sh` (arquivo de `presentation/` ≤ 500 linhas; `HomeScreen.kt` 958 e outros da allowlist não podem crescer). Não colocar lógica nova em `HomeViewModel`/`HomeScreen`/`HomeUiState`; usar classes e arquivos novos.
- JDK 21: `export JAVA_HOME=/Library/Java/JavaVirtualMachines/jdk-21.jdk/Contents/Home`.
- Trabalhar em worktree `.claude/worktrees/compartilhar-dia`, branch `feat/compartilhar-dia`, PR contra `master`.
- Teste a 360dp com fonte 2.0× para a folha; aparelho: backup antes e restaurar depois.

## Revisão: pontos que a spec implica e nenhum teste óbvio cobre

1. WhatsApp pode ignorar `EXTRA_TEXT` em `ACTION_SEND_MULTIPLE`: com 2+ fotos o texto some. Tratar e validar no aparelho (Task 4).
2. Dia sem registro e sem ausência: não enviar texto vazio; mostrar só cabeçalho e "Sem registros".
3. Turno aberto no dia anterior atravessando a meia-noite: "(+1)" na saída; entrada sem saída vira "em andamento".
4. Dia futuro: botão presente, mas texto sem valores calculados (só cabeçalho e "Sem registros").
5. Fonte 2.0× / 360dp: folha rolável, botão sempre visível.

---

### Task 1: Gerador de texto e modelos (domínio)

**Files:**
- Create: `app/src/main/java/br/com/tlmacedo/meuponto/domain/model/CompartilhamentoDia.kt`
- Create: `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/ponto/GerarTextoCompartilhamentoDiaUseCase.kt`
- Test: `app/src/test/java/br/com/tlmacedo/meuponto/domain/usecase/ponto/GerarTextoCompartilhamentoDiaUseCaseTest.kt`

**Interfaces:**
- Produces:
  - `data class OpcoesCompartilhamentoDia(val horarios: Boolean = true, val trabalhado: Boolean = true, val saldoDia: Boolean = false, val bancoHoras: Boolean = false, val comprovantes: Boolean = false)`
  - `data class TurnoCompartilhamento(val entrada: LocalTime, val saida: LocalTime?, val saidaNoDiaSeguinte: Boolean)` (saída nula = em andamento)
  - `data class DadosCompartilhamentoDia(val nomeUsuario: String?, val nomeEmpresa: String?, val data: LocalDate, val turnos: List<TurnoCompartilhamento>, val descricaoAusencia: String?, val trabalhadoMinutos: Int, val saldoDiaMinutos: Int, val bancoHorasMinutos: Int)`
  - `class GerarTextoCompartilhamentoDiaUseCase @Inject constructor() { operator fun invoke(dados: DadosCompartilhamentoDia, opcoes: OpcoesCompartilhamentoDia): String }`

- [ ] **Step 1: Escrever os testes (falhando)** em `GerarTextoCompartilhamentoDiaUseCaseTest`, um por linha, com o texto exato da spec (pt-BR, `Locale("pt","BR")`):
  - `dia completo com tudo marcado` → linhas: `Thiago — Ponto de 10/11/2026 (terça) — SIDIA`, `Horários: 08:18 - 12:29 | 13:40 - 18:05`, `Trabalhado: 08h 12min`, `Saldo do dia: 00h 00min`, `Banco de horas: +06h 17min`
  - `turno em andamento` → `Horários: 08:18 - 12:29 | 13:40 - em andamento`
  - `turno que cruza meia-noite` → `Horários: 22:00 - 06:00 (+1)`
  - `ausência` → `Dia: Férias` e demais itens marcados (sem linha de horários quando não há turnos)
  - `sem nome e sem empresa` → cabeçalho `Ponto de 10/11/2026 (terça)` (sem travessões soltos)
  - `só horários` → nenhuma linha de Trabalhado/Saldo/Banco
  - `dia sem registro e sem ausência` → cabeçalho e `Sem registros` (nunca texto vazio)
  - `saldo negativo` → `Saldo do dia: -03h 40min`
- [ ] **Step 2: Rodar e ver falhar** — `./gradlew :app:testDebugUnitTest --tests '*GerarTextoCompartilhamentoDiaUseCaseTest'` → FAIL (classe inexistente).
- [ ] **Step 3: Implementar** os modelos e o `invoke`. A formatação de minutos precisa ser a mesma do card: mover `formatarMinutos`/`formatarSaldo` de `ResumoCardComum.kt` para um arquivo de util do domínio **sem Android** (ex.: `domain/util/FormatacaoTempo.kt`) e fazer o card usar a nova função, para não haver duas versões; manter o comportamento atual (negativo vira 0 em `formatarMinutos`).
- [ ] **Step 4: Rodar e ver passar** — mesmo comando → PASS; rodar também os testes do card/captura que usem o formatador: `./gradlew :app:testDebugUnitTest --tests '*Resumo*'`.
- [ ] **Step 5: Commit** — `feat(compartilhar-dia): gerador de texto do dia (CHM-20261110-DED31C20)`.

---

### Task 2: Preferência das caixas (DataStore)

**Files:**
- Modify: `domain/repository/PreferenciasRepository.kt` (perto de `observarEstiloResumoDia`, ~linha 383)
- Modify: `data/repository/PreferenciasRepositoryImpl.kt` (chaves em `PreferencesKeys` ~linha 121; funções perto da linha 650)
- Test: `app/src/test/java/br/com/tlmacedo/meuponto/data/repository/PreferenciasRepositoryCompartilharDiaTest.kt` (seguir o padrão de `PreferenciasRepositoryResumoCicloTest`)

**Interfaces:**
- Consumes: `OpcoesCompartilhamentoDia` (Task 1).
- Produces: `suspend fun obterOpcoesCompartilhamentoDia(): OpcoesCompartilhamentoDia`, `suspend fun definirOpcoesCompartilhamentoDia(opcoes: OpcoesCompartilhamentoDia)`.

- [ ] **Step 1: Teste falhando**: `padrão quando nunca gravado` (horarios=true, trabalhado=true, demais false); `grava e lê de volta cada combinação`; `gravar não altera o estilo do resumo`.
- [ ] **Step 2: Rodar** `./gradlew :app:testDebugUnitTest --tests '*PreferenciasRepositoryCompartilharDiaTest'` → FAIL.
- [ ] **Step 3: Implementar** com 5 chaves booleanas `booleanPreferencesKey("compartilhar_dia_*")`. Antes, buscar implementações reais de `PreferenciasRepository` em `test/` e `androidTest/` (mocks MockK não precisam de ajuste; classes fake precisam dos dois métodos).
- [ ] **Step 4: Rodar** o teste novo e `./gradlew :app:testDebugUnitTest --tests '*PreferenciasRepository*'` → PASS. Verificar o teste de backup/impressão digital: as chaves de preferência não são tabela Room, então nada a classificar; conferir que a suíte de backup continua verde.
- [ ] **Step 5: Commit** — `feat(compartilhar-dia): salvar opções de compartilhamento`.

---

### Task 3: Intent de envio (texto + fotos)

**Files:**
- Modify: `presentation/util/ComprovanteShareUtils.kt` (arquivo de 96 linhas; adicionar função)
- Test: `app/src/test/java/br/com/tlmacedo/meuponto/presentation/util/ComprovanteShareUtilsDiaTest.kt` (padrão de `ComprovanteShareUtilsDocumentoTest`)

**Interfaces:**
- Produces: `fun criarIntentCompartilhamentoDia(context: Context, texto: String, fotos: List<File>): Intent`
  - 0 fotos: `ACTION_SEND`, `type = "text/plain"`, `EXTRA_TEXT`.
  - 1 foto: `ACTION_SEND`, `type = "image/*"`, `EXTRA_STREAM` + `EXTRA_TEXT`, `clipData`, `FLAG_GRANT_READ_URI_PERMISSION`.
  - 2+ fotos: `ACTION_SEND_MULTIPLE`, `type = "image/*"`, `EXTRA_STREAM` (lista) + `EXTRA_TEXT`, flags iguais.

- [ ] **Step 1: Testes falhando**: um por quantidade de fotos, conferindo `action`, `type`, `EXTRA_TEXT` e quantidade de URIs; `ação nunca usa caminho interno (URI começa com content://)`.
- [ ] **Step 2: Rodar** `--tests '*ComprovanteShareUtilsDiaTest'` → FAIL.
- [ ] **Step 3: Implementar** reaproveitando `uriParaArquivo` (privada no mesmo arquivo); não duplicar `criarIntentCompartilhamentoMultiplo`.
- [ ] **Step 4: Rodar** → PASS.
- [ ] **Step 5: Commit** — `feat(compartilhar-dia): intent de envio de texto com fotos`.

---

### Task 4: Folha, ícone no card, evento e ligação na Home

**Files:**
- Create: `presentation/screen/home/components/CompartilharDiaSheet.kt` (folha pura: recebe dados e callbacks)
- Create: `presentation/screen/home/HomeCompartilharDia.kt` (classe `internal`, no estilo de `HomeFotoComprovante`: monta texto e fotos)
- Modify: `presentation/components/ResumoCardMinimizado.kt` (`ResumoHeader`, ~linhas 33-110) e `presentation/components/ResumoCard.kt` (assinatura, ~linha 42): novo parâmetro `onCompartilhar: (() -> Unit)? = null`; ícone `Icons.Default.Share` (descrição "Compartilhar o dia") entre o alfinete/título e o botão de recolher, visível nos três estilos; `null` esconde.
- Modify: `presentation/screen/home/HomeAction.kt` (nova `data class CompartilharDia(val opcoes: OpcoesCompartilhamentoDia)`), `HomeDespachanteDeAcoes.kt` (~linha 153, tratar a ação), `HomeUiEvent.kt` (novo `data class CompartilharDia(val texto: String, val fotos: List<java.io.File>)`), `HomeScreen.kt` (tratar o evento ao lado dos demais, ~linha 246-261, usando `criarIntentCompartilhamentoDia` e `Intent.createChooser`; `context` já existe na linha 180), `HomeResumoEAcao.kt` (as duas chamadas de `ResumoCard`, linhas 32 e 120: passar `onCompartilhar` que abre a folha; a visibilidade da folha é `rememberSaveable` local, sem estado no ViewModel).
- Modify: `HomeUiState.kt`: um campo `nomeUsuarioLogado: String? = null`, preenchido onde `compartilhado.usuarioLogado` é definido; se a catraca de tamanho barrar, compactar sem remover comportamento.
- Test: `app/src/test/java/br/com/tlmacedo/meuponto/presentation/screen/home/HomeCompartilharDiaTest.kt`; captura Roborazzi da folha em `.../home/captura/` (padrão de `HomeCapturaTest`).

**Interfaces:**
- Consumes: Tasks 1–3; `ObterResumoDiaCompletoUseCase`/`uiState.resumoDiaCompleto.pontos` (cada `Ponto` tem `horaConsiderada`, `dataHora`, `fotoComprovantePath`), `ComprovanteImageStorage.getAbsoluteFile(relativePath: String): File`, `uiState.empregoAtivo?.nomeExibicao`.
- Produces: `internal fun HomeUiState.paraCompartilhamento(): DadosCompartilhamentoDia` (mapper usado pela prévia e pelo envio; o mesmo código nos dois, para a prévia nunca divergir do texto enviado).
  - Turno = par entrada/saída em ordem de `dataHora`; saída em dia posterior à entrada marca `saidaNoDiaSeguinte`.
  - Fotos = arquivos existentes dos pontos do dia, na ordem dos pontos; arquivo ausente é ignorado e registrado em log.

- [ ] **Step 1: Testes falhando** (`HomeCompartilharDiaTest`): mapper com turno aberto → `saida = null`; meia-noite → `saidaNoDiaSeguinte = true`; usa os valores **visuais** (`horasTrabalhadasDiaVisualMinutos`, etc.), não os de `ResumoDia`; dia sem fotos com `comprovantes = true` → lista vazia e texto sem erro; arquivo de foto inexistente é ignorado.
- [ ] **Step 2: Rodar** `--tests '*HomeCompartilharDiaTest'` → FAIL.
- [ ] **Step 3: Implementar** mapper, `HomeCompartilharDia` (salva as opções via `definirOpcoesCompartilhamentoDia`, gera o texto, emite o evento; log Timber com ação, quantidade de turnos/fotos e tamanho do texto) e a folha: título "Compartilhar o dia" + data, caixas (Horários batidos, Trabalhado, Saldo do dia, Banco de horas, Comprovantes "(N fotos)", desativada com "(sem fotos)" se N = 0), prévia do texto (chama o mesmo caso de uso), botão "Compartilhar"; conteúdo rolável com o botão fixo no rodapé; só tokens do tema. Dia futuro: texto sem valores calculados. Estado inicial das caixas vem de `obterOpcoesCompartilhamentoDia()`.
- [ ] **Step 4: Rodar** `./gradlew :app:testDebugUnitTest --tests '*Home*' --tests '*Resumo*'`; regravar capturas que mudaram (o ícone novo altera o card): `./gradlew :app:recordRoborazziDebug` e conferir o diff visual; depois `tools/check_tokens.sh` e `tools/check_tamanho_arquivos.sh` → ambos OK.
- [ ] **Step 5: Commit** — `feat(compartilhar-dia): folha de opções e ícone no resumo do dia`.

---

### Task 5: Validação final e entrega

- [ ] **Step 1:** `./gradlew :app:compileDebugKotlin` e `./gradlew :app:testDebugUnitTest` → 0 falhas (a suíte atual tem ≈2504 testes; `ValidarIntegridadeDiaUseCaseTest` falha perto da meia-noite, é conhecido).
- [ ] **Step 2: Backup do aparelho** (fluxo do CLAUDE.md: force-stop → `adb exec-out run-as … tar` → verificar o tar), instalar por cima com `adb install -r`, conferir `PRAGMA user_version` = 77.
- [ ] **Step 3: Teste manual no aparelho** (lista curta):
  1. Hoje com turno em andamento: texto mostra "em andamento"; Trabalhado igual ao card.
  2. Com "Comprovantes" e 1 foto: WhatsApp recebe foto com o texto como legenda.
  3. Com 2+ fotos: conferir se o texto chega no WhatsApp e no Teams. **Se o WhatsApp descartar o texto**, copiar o texto para a área de transferência antes de abrir o seletor e avisar com um aviso curto na tela ("Texto copiado, cole na conversa"); registrar a decisão no PR.
  4. Dia de férias/folga/sem registro e dia futuro: texto coerente, sem travar.
  5. Fonte 2.0× a 360dp: folha rolável, botão visível.
  6. Fechar e reabrir a folha: as caixas lembram a última escolha.
- [ ] **Step 4:** restaurar o backup do aparelho; revisão `/code-review:code-review` (PR pequeno, sem banco nem cálculo); corrigir o que achar.
- [ ] **Step 5:** `/commit-commands:commit-push-pr`; mesclar na master após revisão e testes verdes; voltar à master, `git pull`, rodar testes, remover branch e worktree. Notas de lançamento só quando o dono avisar que vai publicar (1.2.39 acumula #122, #123 e este).
