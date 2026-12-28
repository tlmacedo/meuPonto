# C-88 — Textos de domínio e dados (plano de implementação)

**Objetivo:** tirar de `domain/`, `data/`, `worker/`, `receiver/` e `util/` os textos que a pessoa vê, levando-os para
`strings*.xml`, sem mudar um caractere do que aparece hoje em português. O que fica em português por decisão (gravado
no banco, enviado para fora, relatório, técnico) passa a ser marcado no código e sai da contagem da catraca.

**Arquitetura:** o domínio passa a devolver uma chave com argumentos (`TextoDominio`), nunca a frase. A frase é
resolvida fora do domínio por um `ResolvedorTextos`, que usa uma tabela por assunto (chave → `R.string`). Rótulos de
enum viram funções `rotuloRes()` fora do domínio. Textos que não se traduzem são embrulhados em `textoGravado`,
`textoRelatorio` ou `textoTecnico`, funções puras que a catraca passa a ignorar.

**Tecnologias:** Kotlin, Hilt (multibinding `@IntoSet`, ainda não usado no projeto), JUnit 4 + Robolectric + MockK + Truth, Roborazzi, Python
(`tools/contar_textos.py`).

**Spec:** `docs/superpowers/specs/2026-12-25-idiomas-c88-design.md`, entrega 3 ("Descrições e erros do domínio"). A
spec ainda está como "aguardando aprovação do dono": a aprovação é a decisão D1 e vem antes do PR 1.

**Nada deste plano é implementado sem novo pedido do dono.**

Caminhos de produção são relativos a `app/src/main/java/br/com/tlmacedo/meuponto/`; os de teste, a
`app/src/test/java/br/com/tlmacedo/meuponto/`.

---

## 1. Medição

### 1.1 Como foi medido

- **Medido pela catraca** (`tools/check_textos.sh`, master `ed951d02`): 2.400 textos em 262 arquivos; 1.805 fora de
  `presentation/`, em 211 arquivos. Os totais por pasta da tabela abaixo também são da catraca.
- **Estimado:** a divisão por tipo. Cada ocorrência foi lida pelo próprio leitor da catraca, com a pilha de chamadas
  e o argumento em que o literal está; 1.283 foram classificadas por regra (nome da chamada, argumento, pasta) e 522
  por leitura, arquivo a arquivo. A fronteira entre "erro mostrado" e "técnico" não é léxica: a apresentação mostra
  `e.message` em 141 pontos de 49 arquivos, então uma `IllegalStateException` pode ou não chegar à tela. Cada PR
  confere a classificação dos seus arquivos antes de mexer (receita, passo 2).
- Os 595 textos restantes de `presentation/` (onboarding e sobras) não são deste plano.

### 1.2 Tipos

| Tipo | O que é | Destino neste plano |
| --- | --- | --- |
| (a) | Erro, validação ou aviso mostrado à pessoa | `strings*.xml`, por chave |
| (b) | Rótulo ou descrição de enum/modelo e texto de tela calculado no domínio | `strings*.xml` |
| (c) | Relatório, CSV, texto de compartilhamento, pacote exportado | fica em pt-BR, marcado `textoRelatorio` |
| (d) | Gravado no banco/preferências/EXIF ou enviado para fora (suporte, nuvem, relógio) | fica em pt-BR, marcado `textoGravado` |
| (e) | `require`/`check`, exceção interna, diagnóstico, consulta, nome próprio | fica como está, marcado `textoTecnico` |
| (f) | Código sem uso | candidato a apagar (decisão D6) |
| (g) | Notificação: canais, títulos, motivos de lembrete e o catálogo embutido | `strings*.xml`; o catálogo depende de D2 |
| (h) | Formato de duração, moeda e plural montado à mão | entrega 4 da spec, fora deste plano |

### 1.3 Contagem por pasta e tipo (totais medidos; divisão estimada)

| Pasta | (a) | (b) | (c) | (d) | (e) | (g) | (h) | Total |
| --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| `domain/model` | 8 | 405 | 1 | 1 | 6 | 316 | 10 | 747 |
| `domain/usecase` | 264 | 147 | 38 | 52 | 15 | 40 | 6 | 562 |
| `data/repository` | 125 | 0 | 2 | 138 | 20 | 0 | 0 | 285 |
| `data/service` | 9 | 1 | 0 | 20 | 8 | 3 | 0 | 41 |
| `util` | 2 | 1 | 0 | 3 | 15 | 0 | 16 | 37 |
| `domain/service` | 14 | 0 | 0 | 0 | 0 | 23 | 0 | 37 |
| `data/notificacao` | 0 | 0 | 0 | 0 | 33 | 0 | 0 | 33 |
| `worker` | 3 | 0 | 0 | 5 | 5 | 1 | 1 | 15 |
| `data/update` | 8 | 0 | 0 | 3 | 4 | 0 | 0 | 15 |
| `domain/extensions` | 0 | 13 | 0 | 0 | 0 | 0 | 0 | 13 |
| outras (`data/local`, `data/remote`, `domain/repository`, `core`, `receiver`, `domain/util`) | 1 | 0 | 0 | 8 | 9 | 0 | 2 | 20 |
| **Total** | **434** | **567** | **41** | **230** | **115** | **383** | **35** | **1.805** |

Dos 383 de (g), 288 são um arquivo só: `domain/model/notificacao/CatalogoMensagensNotificacao.kt`.

### 1.4 Exemplos reais

- (a) `domain/usecase/ajuste/RegistrarAjusteSaldoUseCase.kt:99` ("O ajuste não pode ser zero");
  `data/repository/DropboxBackupRepositoryImpl.kt:437` (`Result.failure(Exception("Não autenticado"))`);
  `domain/usecase/versaojornada/VersaoJornadaException.kt:28` (frase com dois argumentos, em duas partes).
- (b) `domain/model/TipoAjusteSaldo.kt:33` (`ZERAR_BANCO_AUTOMATICO("Zerar Banco Automático", …)`);
  `domain/model/ausencia/TipoAusencia.kt:143` (`explicacaoImpacto`);
  `domain/usecase/banco/VerificarCicloPendenteUseCase.kt:167` ("Ciclo encerra hoje").
- (c) `domain/usecase/relatorio/ExportarRelatorioCsvUseCase.kt:131` (cabeçalho do CSV);
  `domain/usecase/ponto/GerarTextoCompartilhamentoDiaUseCase.kt:53` ("Ponto de $data ($diaSemana)").
- (d) `data/repository/PontoRepositoryImpl.kt:61` (motivo de auditoria);
  `domain/usecase/importacao/ImportarPontoFacilUseCase.kt:198` (`observacao = "Importado do Ponto Fácil"`);
  `data/repository/ChamadoRepositoryImpl.kt:540` (histórico do chamado, com prefixo de protocolo);
  `util/foto/ExifDataWriter.kt:17`; `data/repository/GoogleDriveBackupRepositoryImpl.kt:53` (nome da pasta na nuvem).
- (e) `domain/model/HorarioPadrao.kt:95` (`require`); `data/notificacao/CatalogoMensagensParser.kt:133`
  (motivo de descarte); `data/repository/GoogleDriveBackupRepositoryImpl.kt:752` (consulta do Drive).
- (g) `domain/service/LembreteNotificacaoService.kt:75` ("Hora de começar");
  `domain/model/notificacao/NotificacaoDia.kt:12`.
- (h) `util/helper/MinutosExtensions.kt:42` (`"%02dh %02dmin"`).

### 1.5 Outros números que moldam o plano

- **Sem uso (f), só candidatos:** 20 arquivos (89 textos, já contados nos tipos acima) não têm nenhuma declaração de
  topo citada em outro arquivo de `main/java`. Exemplos: `domain/usecase/ponto/EditarPontoUseCase.kt` (6),
  `domain/usecase/importacao/ImportarPontoFacilUseCase.kt` (17), `domain/usecase/validacao/ValidarPontoCompletoUseCase.kt`
  (13), `domain/usecase/foto/ValidateImageUseCase.kt` (7). A busca não olhou testes, manifesto nem reflexão;
  `MeuPontoFirebaseMessagingService` apareceu e foi descartado por estar no manifesto.
- **Comparação por texto em testes (piso):** 156 literais de produção com trecho fixo de 12 caracteres ou mais
  aparecem em `app/src/test` (58 de (a), 56 de (b)). Não pega comparação por constante (ex.:
  `ExcluirAjusteUseCase.MENSAGEM_FALHA`). Mais citados: `ConciliarExcedenteUseCase` (8), `OrquestrarLembretesDiaUseCase` (8).
- **Comparação por texto na lógica:** `ImportacaoAssistidaPontoFacilUseCases.kt:718` e
  `ImportarPontoFacilUseCase.kt:418` procuram "Ponto Fácil" numa observação gravada.
- **Rótulos lidos fora da tela:** `.descricao`, `.label`, `.rotulo` e parecidos aparecem em 36 arquivos fora de
  `presentation/` e `domain/model` (teto: inclui campos digitados pela pessoa). Casos confirmados: JSON de auditoria
  (`domain/model/AjusteSaldo.kt:126`, `"tipoDescricao" to tipo.descricao`), PDF
  (`domain/usecase/relatorio/GerarEspelhoPontoPdfUseCase.kt:266`), pacote do chamado
  (`data/service/chamado/ChamadoPackageService.kt:186`), motivos de auditoria (`data/repository/AusenciaRepositoryImpl.kt:62`).
- **Propriedades só de tela:** `exemploUso`, `explicacaoImpacto`, `labelObservacao` e `placeholderObservacao` de
  `TipoAusencia` (47 literais) só são lidas em `presentation/`.
- **`pluralizar` fora da apresentação:** 12 chamadas.
- **`.message` de exceção fora da apresentação (teto, por busca):** `domain/` 47, `data/` 61, `worker/` 34,
  `util/` 14. Parte só vai para log; parte vira frase (`domain/usecase/ponto/ExcluirPontoUseCase.kt:131`), vai para
  notificação (`worker/GoogleDriveBackupWorker.kt:78`), para a tela por `WorkData`
  (`worker/OAuthTokenExchangeWorker.kt:77`) ou é gravada/enviada (`data/repository/ChamadoSyncRepositoryImpl.kt:569`,
  `data/service/chamado/ChamadoPackageService.kt:342`).

---

## 2. O que o projeto já tem

- **Não existe** `UiText`, `TextoUi` nem wrapper de texto. Existe `presentation/util/Plurais.kt` (`formaPlural`).
- **ViewModel com contexto é o padrão:** 50 de 58 ViewModels recebem `@ApplicationContext` e 48 já usam `R.string`
  (`context.getString(...)`). Erro do domínio chega como `e.message ?: context.getString(...)`
  (ex.: `presentation/screen/settings/versoes/VersoesJornadaViewModel.kt:115`).
- **Rótulo de enum nos PRs anteriores do C-88:** enum da apresentação com `@StringRes`
  (`presentation/screen/lixeira/LixeiraUiState.kt:102`) e função de extensão para enum do domínio
  (`presentation/screen/ferias/hub/FeriasHubScreen.kt:270`, `EstadoCiclo.rotulo(): Int`).
- **Resultados selados com texto:** cerca de 50 `sealed class Resultado…` no domínio, quase todos com
  `Erro(val mensagem: String)`. Três validadores já carregam código: `ErroValidacao(val mensagem: String, val codigo: String)`
  (`domain/usecase/validacao/ValidarVersaoJornadaUseCase.kt:27`). Uma exceção selada: `VersaoJornadaException`.
- **O domínio não é todo puro hoje:** 24 arquivos de `domain/` importam Android e 3 importam `R`
  (`domain/service/LembreteNotificacaoService.kt`, `domain/service/SistemaNotificacaoService.kt`,
  `domain/usecase/banco/NotificarTransicaoCicloUseCase.kt`). Este plano não aumenta essa lista.
- **A catraca já ignora** geradores de PDF, `data/local/database/` e `OcrService.kt`, além de log, anotação, SQL e
  as chamadas de `CHAMADAS_FORA` (vale só para a chamada imediatamente em volta do literal).

---

## 3. Abordagens

### A. Chave com argumentos no domínio; tabela por assunto fora dele (recomendada)

O domínio devolve `TextoDominio(chave, args)`. Fora do domínio, cada assunto tem um `when` exaustivo chave → recurso.

- A favor: domínio sem `R`; frase resolvida na hora de mostrar (troca de idioma e contexto embrulhado num lugar só);
  teste de domínio compara a chave, sem Robolectric; `when` exaustivo acusa chave sem recurso na compilação.
- Custo: três arquivos novos por assunto (enum de chaves, tabela, XML); argumentos posicionais sem tipo; os 141
  pontos de `e.message` precisam passar por um funil antes (PR 2).

### B. `@StringRes Int` direto no domínio

O erro carrega o id do recurso (`Erro(@StringRes val mensagem: Int, val args: List<Any>)`).

- A favor: menos arquivos, nenhuma tabela.
- Custo: `domain/` passa a importar `R` em mais de 150 arquivos, contra a spec ("`domain/` não passa a conhecer
  `R`"); enum do domínio com `@StringRes` não serve para PDF e auditoria, que ficam em pt-BR.

### C. Provedor de textos injetado

Porta `Textos` no domínio, implementada em `data/` com o contexto; o caso de uso continua devolvendo `String`.

- A favor: assinaturas e ViewModels não mudam.
- Custo: enum e modelo não recebem injeção, então (b), 567 textos, fica sem solução; a frase é resolvida na criação,
  e um texto gravado passaria a depender do idioma por acidente; os 137 arquivos de teste do domínio precisam de um
  falso ou de Robolectric; o domínio continua decidindo a frase.

### Recomendação: A

O código real pesa a favor: os ViewModels já resolvem recurso com contexto, os PRs anteriores já mapearam enum do
domínio por função de extensão, e três validadores já têm código ao lado da mensagem. A spec pede exatamente isso.

**Diferença em relação à spec:** a spec diz que a mensagem em português fica como reserva até tudo migrar. Um literal
de reserva no `.kt` não baixa a catraca. Aqui a migração é atômica por assunto: no mesmo PR saem o literal, entram a
chave, os consumidores e os testes. Assunto ainda não migrado continua como está, e o texto dele é a reserva. Como
isso muda uma frase da spec, é a decisão D10.

### 3.1 Tipos novos (assinaturas exatas)

`domain/texto/ChaveTexto.kt` (puro):

```kotlin
/** Identifica um texto mostrado à pessoa. Cada assunto declara o seu `enum class … : ChaveTexto`. */
interface ChaveTexto { val name: String }
```

`domain/texto/TextoDominio.kt` (puro):

```kotlin
/** [args]: String, Int, Long ou outro TextoDominio. [quantidade] preenchida pede plural. */
data class TextoDominio(val chave: ChaveTexto, val args: List<Any> = emptyList(), val quantidade: Int? = null)

fun ChaveTexto.texto(vararg args: Any): TextoDominio
fun ChaveTexto.plural(quantidade: Int, vararg args: Any): TextoDominio
/** Para log: "TextoAjuste.EXCLUSAO_FALHOU[5]". Nunca vai para a tela. */
fun TextoDominio.paraLog(): String
```

`domain/texto/FalhaDominio.kt` (puro):

```kotlin
class FalhaDominio(val texto: TextoDominio, cause: Throwable? = null) : Exception(texto.paraLog(), cause)

fun <T> TextoDominio.comoFalha(causa: Throwable? = null): Result<T>
/** Argumento para frases do tipo "Não foi possível X: <causa>": o texto da falha ou a mensagem crua. */
fun Throwable.comoArgumento(): Any
```

`domain/texto/TextosPtBr.kt` (puro; porta para quem grava ou envia a frase de uma chave):

```kotlin
/** Frase em português fixo, qualquer que seja o idioma do app. Só para texto gravado, enviado ou de relatório. */
interface TextosPtBr {
    fun de(texto: TextoDominio): String
    /** FalhaDominio: frase em português. Outra exceção: a mensagem dela, ou nulo. */
    fun deFalha(erro: Throwable): String?
}
```

`domain/texto/TextoFixo.kt` (puro; a catraca ignora o literal dentro destas chamadas):

```kotlin
/** Gravado no banco, em preferências, EXIF, ou enviado para fora. Fica em português. */
inline fun textoGravado(texto: String): String = texto
/** Relatório, CSV, compartilhamento, pacote exportado. Fica em português. */
inline fun textoRelatorio(texto: String): String = texto
/** require/check, exceção interna, diagnóstico, consulta, nome próprio. Não chega à tela. */
inline fun textoTecnico(texto: String): String = texto
```

`core/texto/TabelaTextos.kt` (Android):

```kotlin
abstract class TabelaTextos<C>(val tipo: Class<C>) where C : Enum<C>, C : ChaveTexto {
    /** `@StringRes` ou `@PluralsRes`. `when` exaustivo, sem `else`. */
    abstract fun recurso(chave: C): Int
}
```

`core/texto/ResolvedorTextos.kt` (Android):

```kotlin
@Singleton
class ResolvedorTextos @Inject constructor(
    @ApplicationContext private val context: Context,
    tabelas: Set<@JvmSuppressWildcards TabelaTextos<*>>,
) {
    fun resolver(texto: TextoDominio): String
    /** FalhaDominio: frase da chave. Outra exceção: `erro.message ?: getString(reserva)`, igual a hoje. */
    fun mensagem(erro: Throwable, @StringRes reserva: Int): String
    fun mensagemOuNulo(erro: Throwable): String?
    /** Implementação de [TextosPtBr]: recursos com `Locale("pt", "BR")` fixo. */
    val ptBr: TextosPtBr
}
```

Regras do resolvedor: argumento `TextoDominio` é resolvido antes de entrar no formato; `quantidade` usa
`getQuantityString(recurso, formaPlural(quantidade), …)`; chave sem tabela registra `Timber.e` e devolve
`texto.paraLog()` (não derruba o app; o teste da Tarefa 1.4 impede que aconteça).

Por assunto (um arquivo de cada, nenhum compartilhado):

- `domain/usecase/<assunto>/Texto<Assunto>.kt`: `enum class Texto<Assunto> : ChaveTexto { … }`.
- `core/texto/tabelas/TabelaTextos<Assunto>.kt`: `object TabelaTextos<Assunto> : TabelaTextos<Texto<Assunto>>(…)` e,
  no mesmo arquivo, o módulo Hilt `@Provides @IntoSet fun tabela(): TabelaTextos<*>`.
- `core/texto/rotulos/Rotulos<Assunto>.kt`: `@StringRes fun <Enum>.rotuloRes(): Int` (e `explicacaoRes()` etc.).
- `res/values/strings_dom_<assunto>.xml`, ids com prefixo `dom_<assunto>_`.

### 3.2 Antes × depois (assunto piloto: ajuste de saldo)

Caso de uso, hoje (`domain/usecase/ajuste/ExcluirAjusteUseCase.kt`):

```kotlin
companion object { const val MENSAGEM_FALHA = "Não foi possível excluir o ajuste. Tente novamente." }
sealed class Resultado {
    object Sucesso : Resultado()
    data class Erro(val mensagem: String) : Resultado()
    data class NaoEncontrado(val ajusteId: Long) : Resultado()
}
// …
verificarAjusteEditavel.motivoDoBloqueio(ajuste)?.let { return Resultado.Erro(it) }
// …
Resultado.Erro(MENSAGEM_FALHA)
```

Depois:

```kotlin
// domain/usecase/ajuste/TextoAjuste.kt
enum class TextoAjuste : ChaveTexto {
    EXCLUSAO_FALHOU, VERIFICACAO_INDISPONIVEL, BLOQUEADO_POR_CONCILIACAO,
    VALOR_ZERO, JUSTIFICATIVA_OBRIGATORIA, JUSTIFICATIVA_CURTA, JUSTIFICATIVA_LONGA, DATA_FUTURA, VALOR_ACIMA_DO_LIMITE,
}

// ExcluirAjusteUseCase.kt
sealed class Resultado {
    object Sucesso : Resultado()
    data class Erro(val texto: TextoDominio) : Resultado()
    data class NaoEncontrado(val ajusteId: Long) : Resultado()
}
// …
verificarAjusteEditavel.motivoDoBloqueio(ajuste)?.let { return Resultado.Erro(it) }   // agora TextoDominio?
// …
Resultado.Erro(TextoAjuste.EXCLUSAO_FALHOU.texto())
```

`RegistrarAjusteSaldoUseCase.validar` passa de `String?` para `TextoDominio?`; a linha 107 vira
`TextoAjuste.JUSTIFICATIVA_CURTA.texto(MIN_JUSTIFICATIVA_LENGTH)`.

ViewModel, hoje (`presentation/screen/settings/empregos/ajustes/AjusteSaldoEmpregoViewModel.kt:195`):

```kotlin
is ExcluirAjusteUseCase.Resultado.Erro ->
    _eventos.emit(AjusteSaldoEmpregoEvent.MostrarMensagem(resultado.mensagem))
```

Depois (o construtor ganha `private val textos: ResolvedorTextos`; evento e estado continuam `String`):

```kotlin
is ExcluirAjusteUseCase.Resultado.Erro ->
    _eventos.emit(AjusteSaldoEmpregoEvent.MostrarMensagem(textos.resolver(resultado.texto)))
```

Rótulo, hoje: `enum class TipoAjusteSaldo(val descricao: String, val emoji: String)` e, na tela,
`"${it.emoji} ${it.descricao}"`. Depois: a tela usa `stringResource(it.rotuloRes())`. Como `AjusteSaldo.kt:126` grava
a descrição no JSON de auditoria, o enum mantém o texto com outro nome e marcado:
`enum class TipoAjusteSaldo(val descricaoPtBr: String, val emoji: String) { MANUAL(textoGravado("Ajuste Manual"), "✏️"), … }`.
O nome novo faz o compilador apontar cada uso antigo.

Teste, hoje (`domain/usecase/ajuste/VerificarAjusteEditavelUseCaseTest.kt:52`):
`assertTrue(r.mensagem.contains("Reverta a conciliação"))`. Depois:
`assertEquals(TextoAjuste.BLOQUEADO_POR_CONCILIACAO, r.texto.chave)`. A frase passa a ser conferida no teste de
fidelidade (receita, passo 6).

---

## 4. Casos difíceis

1. **Mensagem comparada por texto em teste.** O teste passa a comparar a chave (e os argumentos). A frase em
   português é conferida uma vez, no teste de fidelidade do assunto. Constante pública de mensagem
   (`MENSAGEM_FALHA`) some; o teste usa a chave.
2. **Mensagem comparada por texto na lógica.** As duas buscas por "Ponto Fácil" (1.5) leem uma observação gravada:
   o texto vira `textoGravado` e nunca vai para recurso. Regra geral: texto que alguma lógica compara é (d) ou (e).
3. **Texto gravado no banco ou enviado.** Motivos de auditoria, histórico do chamado (com prefixo de protocolo como
   `PACOTE_EQUIPE_IMPORTADO:`), observações automáticas, justificativa de ajuste automático, EXIF, rótulo salvo em
   preferências, mensagens para o relógio e a pasta "Meu Ponto" na nuvem (mudar o nome perde os backups antigos):
   `textoGravado`. Quem lê esses registros em inglês vê português (decisão D3).
4. **Rótulo de enum lido por PDF, auditoria ou pacote.** O enum mantém só a propriedade que esses caminhos leem,
   renomeada para `…PtBr` e marcada com `textoGravado`. A tela usa `rotuloRes()`. O teste de fidelidade confere que
   os dois são iguais em pt-BR. Um teste de fonte (Tarefa 1.4) proíbe `PtBr` em `presentation/`.
5. **Worker, receiver e notificação (sem tela).** Recebem `ResolvedorTextos` por Hilt (os workers já são
   `@HiltWorker`). É o único ponto a embrulhar quando o idioma for trocável (entrega 5 da spec). Nome de canal é
   recriado com o texto novo no mesmo lugar em que o canal é criado hoje.
6. **PDF e relatório.** Geradores de PDF já estão fora da catraca. CSV, texto de compartilhamento e títulos de
   relatório ficam com `textoRelatorio` (decisão D4). Exceções de `GerarRelatorioMensalUseCase.kt:103–119` são (a) e
   vão para chave.
7. **Enum persistido pelo nome.** Nenhuma constante de enum é renomeada; só a propriedade de texto muda. Não há busca
   por descrição (`fromDescricao` não existe). Nome de `ChaveTexto` nunca é gravado nem enviado.
8. **Frase concatenada.** Vira um recurso só, com `%1$s`/`%1$d`. Pedaço condicional
   (`domain/repository/ConciliacaoRepository.kt:22`, "exige"/"não admite") vira duas chaves. Frase montada com verbo
   (`mensagemDeFalha("registrar as férias", e)` em `domain/usecase/ferias/ResolverCicloAtual.kt:33`) vira uma chave
   por ação, com a causa como argumento (`e.comoArgumento()`).
9. **Plural.** `pluralizar(n, "ciclo retroativo", "ciclos retroativos")` vira `<plurals>` e
   `chave.plural(n)`; itens `one` e `other`, como nos PRs anteriores. "s" opcional montado à mão é (h).
10. **Erro que atravessa camadas.** `Result.failure(Exception("…"))` em `data/` vira
    `chave.texto().comoFalha()`; o enum de chaves fica em `domain/` para a apresentação enxergar. Mensagem que
    carrega código HTTP (`"OneDrive: ${resp.code}"`) leva o código como argumento.
11. **Exceção que vira texto (regra de fronteira).** Depois que um caso de uso passa a lançar `FalhaDominio`,
    um `e.message` esquecido mostraria `TextoAjuste.X[…]`. A `FalhaDominio` é resolvida no primeiro ponto em que
    vira `String`, e cada destino tem a sua forma:
    - tela (ViewModel, Composable): `textos.mensagem(e, reserva)`;
    - notificação e `WorkData` de worker ou receiver: `textos.mensagem(e, reserva)` antes de montar a notificação
      ou o `Data`;
    - outra frase do domínio ("Erro ao excluir ponto: …"): `e.comoArgumento()` como argumento da chave, nunca
      `e.message` dentro de template;
    - gravado ou enviado (histórico do chamado, pacote, auditoria): `textosPtBr.deFalha(e)`, injetado; em `data/` é
      o `ResolvedorTextos.ptBr`;
    - log (`Timber`): `e` ou `e.message`, como hoje.

    O PR 2 leva para essa regra, antes de qualquer assunto migrar, todos os pontos de `presentation/` (141) e de
    `worker/` (34). Os de `domain/`, `data/` e `util/` são tratados pelo PR dono do arquivo (receita, passo 4).
    Testes de fonte impedem `.message` novo fora de log em `presentation/` e `worker/` (PR 2) e, ao fim, nas
    demais pastas (PR 30).
12. **`const val` com texto fixo.** Função não cabe em `const`: vira `val`. Onde `const` é obrigatório (argumento de
    anotação), o literal fica e o arquivo segue na allowlist, anotado no PR 30.

---

## 5. Restrições globais

- **O texto mostrado em português não muda nem um caractere** (pontuação, maiúsculas, espaços, emoji, quebra de
  linha). Erro de digitação ou frase ruim que aparecer vai para `docs/superpowers/plans/plano-correcoes.md`, não
  para o PR.
- Nenhuma regra de cálculo, migração de banco, formato de backup ou contrato com o backend muda. Versão do banco
  continua 80.
- `domain/` não ganha import de Android nem de `R`.
- Nenhuma constante de enum é renomeada, removida ou reordenada.
- Um PR por assunto. Arquivos novos de um assunto têm o nome do assunto; nenhum PR acrescenta linha em arquivo
  novo de outro PR. Arquivo comum permitido: `tools/textos_allowlist.txt` (e `tools/tamanho_allowlist.txt`, se a
  catraca de tamanho pedir).
- Ids de recurso: `dom_<assunto>_<descricao_curta>`, em `res/values/strings_dom_<assunto>.xml`.
- JDK 21: `export JAVA_HOME=/Library/Java/JavaVirtualMachines/jdk-21.jdk/Contents/Home`. Um Gradle por worktree,
  com `--no-build-cache`; no máximo dois agentes rodando a suíte ao mesmo tempo.
- Suíte completa antes de cada PR: `./gradlew :app:testDebugUnitTest`, 0 falhas (`ValidarIntegridadeDiaUseCaseTest`
  falha perto da meia-noite; C-89 é intermitente: repetir o teste sozinho).
- Catracas em todo PR: `tools/check_textos.sh`, `tools/check_tokens.sh`, `tools/check_tamanho_arquivos.sh`,
  `tools/check_icones.sh`.
- Revisão pelo Codex (`/codex:review`); adversarial onde a tabela da seção 7 marca. Com o Codex no limite, Sonnet.
- Conversa, KDoc e comentários em português do Brasil.

**Foco de revisão (todo PR da série):**

1. Fidelidade: cada frase resolvida é igual, caractere a caractere, à de antes.
2. Classificação: nada que chega à tela foi marcado como `textoTecnico`; nada gravado ou comparado foi para recurso.
3. Consumidores: todo uso do campo antigo foi trocado, inclusive fora do diff (`@StringRes Int` passado a template
   compila e mostra um número; já aconteceu no #259).
4. Argumentos: ordem e tipo batem com `%1$s`/`%2$d`; plural com `one` e `other`.
5. Pureza: nenhum import novo de Android em `domain/`.
6. Escopo: nenhuma mudança de comportamento, cálculo ou gravação.

---

## 6. Receita por tarefa (vale para os PRs 3 a 29)

O implementador é um subagente Sonnet, num worktree próprio (`.claude/worktrees/c88-dom-<assunto>`, branch
`refactor/c88-dom-<assunto>`), com `app/google-services.json`, `secrets.properties` e `local.properties` copiados do
repositório principal.

1. **Antes.** Rodar `./gradlew :app:verifyRoborazziDebug --no-build-cache` na base e guardar a lista de capturas
   que já diferem (há capturas que dependem da data); elas não contam contra o PR. Para cada arquivo do PR:
   `tools/check_textos.sh --listar <arquivo> > /tmp/c88-<assunto>/antes-<nome>.txt`. Guardar também
   `git rev-parse HEAD`.
2. **Classificar** cada linha da listagem em (a), (b), (c), (d), (e), (g) ou (h). Para decidir entre (a) e (e),
   seguir o texto até quem o consome: se algum caminho o mostra (snackbar, diálogo, campo de erro, notificação), é
   (a). Na dúvida, é (a). Texto que alguma lógica ou teste de protocolo compara é (d) ou (e).
3. **Conferir os consumidores** antes de editar: `grep -rn "<Tipo>\|<propriedade>" app/src`. Se aparecer arquivo
   que pertence a outro PR aberto (`gh pr list` e `gh pr diff <n> --name-only`), parar e relatar.
4. **Migrar** o assunto inteiro:
   - (a), (b), (g): criar `Texto<Assunto>`, `TabelaTextos<Assunto>`, `Rotulos<Assunto>` (se houver rótulo) e
     `strings_dom_<assunto>.xml`; trocar o literal pela chave; trocar `mensagem: String` por `texto: TextoDominio`;
     nos consumidores, `textos.resolver(…)` ou `stringResource(x.rotuloRes())`.
   - (c), (d), (e): embrulhar o literal em `textoRelatorio`, `textoGravado` ou `textoTecnico`, sem mudar o texto.
   - (h): não tocar.
   - `.message` e `exceptionOrNull()` nos arquivos do PR (`grep -n "\.message\b\|exceptionOrNull" <arquivos>`):
     cada ponto segue a regra de fronteira (seção 4, item 11). O relatório lista os pontos e o destino de cada um.
   - Rótulo lido por caminho (c) ou (d): manter a propriedade como `…PtBr` com `textoGravado`.
5. **Cuidados do XML:** espaço no começo ou no fim exige aspas (`"\u0020- Copiada da v%1$d"` ou o valor entre
   aspas duplas); apóstrofo vira `\'`; `%` literal em texto com argumento vira `%%`; `\n` continua `\n`; `@` ou `?`
   no começo levam `\`; `&` e `<` viram entidade. Argumentos sempre posicionais.
6. **Teste de fidelidade** (`core/texto/tabelas/Textos<Assunto>FidelidadeTest.kt`, Robolectric,
   `@Config(qualifiers = "pt-rBR")`): uma linha por texto migrado, com o literal copiado da listagem do passo 1 e
   argumentos de exemplo: `assertEquals("<literal antigo já interpolado>", textos.resolver(<chave>.texto(<args>)))`.
   Para rótulo: `assertEquals("<literal antigo>", context.getString(X.rotuloRes()))` e, se houver `…PtBr`,
   `assertEquals(X.descricaoPtBr, context.getString(X.rotuloRes()))` para todas as constantes. O número de linhas do
   teste é igual ao número de textos (a), (b) e (g) do passo 2.
7. **Testes existentes:** trocar comparação de frase por comparação de chave e argumentos. Não apagar teste.
8. **Verificar:**
   ```bash
   ./gradlew :app:compileDebugKotlin --no-build-cache
   ./gradlew :app:testDebugUnitTest --no-build-cache --tests "*.<assunto>.*" --tests "*Textos<Assunto>FidelidadeTest"
   ./gradlew :app:testDebugUnitTest --no-build-cache          # suíte inteira, na vez do agente
   ./gradlew :app:verifyRoborazziDebug --no-build-cache       # nenhuma diferença além das que a base já tinha
   ./gradlew :app:lintDebug --no-build-cache                  # sem UnusedResources/StringFormat novos
   tools/check_textos.sh --gerar && git diff tools/textos_allowlist.txt   # só linhas que desceram ou sumiram
   tools/check_textos.sh && tools/check_tokens.sh && tools/check_tamanho_arquivos.sh && tools/check_icones.sh
   ```
9. **Provar que o texto não mudou:** (i) teste de fidelidade verde; (ii) `verifyRoborazziDebug` sem diferença;
   (iii) para cada arquivo, `tools/check_textos.sh --listar` de depois só contém linhas (h) da listagem de antes;
   (iv) a soma do relatório fecha: textos de antes = recursos criados + marcados + (h) restantes. O relatório do
   agente traz essa conta por arquivo.
10. **PR:** `refactor(idiomas): textos de <assunto> saem do domínio (C-88)`. Corpo: contagem antes e depois,
    conta do passo 9, apontamentos descartados da revisão com o motivo. Mesclar um PR por vez; no seguinte,
    `git merge master`, `tools/check_textos.sh --gerar` de novo e conferir que o teto só desceu.
11. **Aparelho:** um teste por onda, não por PR (backup antes, `adb install -r`, abrir as telas dos assuntos da
    onda e provocar um erro de cada, restaurar e conferir os hashes). Pendência registrada com data não segura o PR.

---

## 7. Série de PRs

"Redução" é a queda esperada em `tools/textos_allowlist.txt` (total do PR menos os (h), que ficam). Contagens são
estimativas da seção 1; "testes" é o número de arquivos de teste na pasta do assunto.

| PR | Assunto | Onda | Textos | Redução | Testes | Revisão adversarial |
| ---: | --- | --- | ---: | ---: | ---: | --- |
| 0 | Apagar código sem uso (se D6 = apagar) | antes | 89 | até 89 | os dos arquivos apagados | não |
| 1 | Infraestrutura + piloto "ajuste de saldo" | base | 29 | 28 | 4 + novos | sim (componente compartilhado, banco) |
| 2 | Funil de erro: apresentação (141 pontos) e workers (34) | base | 0 | 0 | ViewModels tocados | sim (várias telas) |
| 3 | Jornada e versões | fila | 51 | 50 | 2 | sim (versão de jornada afeta cálculo) |
| 4 | Conciliação | 1 | 47 | 47 | 10 | sim (cálculo) |
| 5 | Backup local | 1 | 46 | 46 | 5 | sim (backup) |
| 6 | Chamado (domínio) | 2 | 61 | 61 | 3 | não |
| 7 | Banco de horas | 3 | 49 | 46 | 3 | sim (banco) |
| 8 | Importação Ponto Fácil | 1 | 75 | 75 | 1 | sim (grava no banco) |
| 9 | Férias | 1 | 33 | 33 | 12 | não |
| 10 | Nuvem (três repositórios) | 3 | 84 | 84 | testes dos repositórios | sim (backup) |
| 11 | Login, OAuth e fila da nuvem | 2 | 27 | 27 | 1 | sim (backup) |
| 12 | Chamado (dados) | 3 | 106 | 106 | testes de sync | sim (protocolo e integridade) |
| 13 | Auditoria (motivos gravados) | 4 | 111 | 111 | testes de repositório | sim (banco) |
| 14 | Técnicos diversos | 1 | 76 | 76 | parser do catálogo | não |
| 15 | Ausência (rótulos) | fila | 90 | 88 | Roborazzi das telas | sim (várias telas) |
| 16 | Ausência (casos de uso) | fila | 21 | 21 | 10 | não |
| 17 | Ponto (casos de uso) | fila | 65 | 62 | 16 | sim (várias telas) |
| 18 | Ponto (rótulos) | 2 | 27 | 27 | Roborazzi | sim (várias telas) |
| 19 | Validação de ponto | 4 | 67 | 67 | 7 | sim (várias telas) |
| 20 | Pendências | 4, depois do 19 | 58 | 58 | 5 | não |
| 21 | Situação do dia | 3 | 57 | 57 | Roborazzi | sim (várias telas) |
| 22 | Emprego, cargo e feriado | fila | 37 | 36 | 9 | sim (várias telas) |
| 23 | Fotos e comprovantes | fila | 35 | 34 | 2 | não |
| 24 | Semana, horários e preferências | fila | 69 | 69 | Roborazzi | sim (várias telas) |
| 25 | Assinatura | 1 | 27 | 27 | testes de assinatura | sim (cobrança) |
| 26 | Notificações (serviços e canais) | 4 | 51 | 50 | testes de lembrete | não |
| 27 | Notificações (orquestração) | 2 | 61 | 57 | 4 | não |
| 28 | Relatórios e compartilhamento | 2 (depois de D4) | 39 | 39 | 3 | não |
| 29 | Sobras achadas pelos PRs anteriores | fim | — | — | — | conforme o conteúdo |
| 30 | Fechamento: catraca, documentos | fim | 0 | 0 | `tools/test_check_textos.sh` | não |

Soma dos PRs 1 a 28: 1.499 textos, redução de 1.482. Ficam na catraca, fora de `presentation/`: os 288 do catálogo
embutido (D2) e os 35 de formato (entrega 4). Dos 1.482, cerca de 1.100 vão para recurso e cerca de 385 saem por
marcação. Teto esperado ao fim: 2.400 − 1.482 = 918 (595 de `presentation/`, 288, 35), ou menos conforme D2 e D6.

### 7.1 Arquivos e particularidades de cada PR

Cada PR também cria os arquivos do seu assunto (3.1) e mexe nos consumidores que o compilador apontar.

- **PR 0.** Só se D6 = apagar. Para cada candidato de 1.5: confirmar com `grep -rn` em `app/src` (main, test,
  androidTest), `AndroidManifest.xml` e `di/`; apagar com o teste dele; compilar e rodar a suíte. Um commit por
  arquivo apagado, para reverter um só se preciso.
- **PR 1.** Detalhado na seção 8.
- **PR 2.** `presentation/` e `worker/{GoogleDrive,Dropbox,OneDrive,Local}BackupWorker.kt`,
  `worker/{OAuthTokenExchange,CloudSyncQueue,ChamadoSync}Worker.kt` (só os pontos de `.message`; os textos desses
  workers saem nos PRs 11 e 12). Cada `x.message ?: context.getString(R.string.y)` vira
  `textos.mensagem(x, R.string.y)`; cada `getString(R.string.z, e.message)` vira
  `getString(R.string.z, textos.mensagemOuNulo(e))`. Não entram: `presentation/components/ads/*` (erro da biblioteca
  de anúncios) e `presentation/screen/home/HomeSaldoBancoHoras.kt:34–42` (comparação de cancelamento). Novo teste de
  fonte `MensagemCruaTest`: nenhum `.message` de exceção fora de `Timber` em `presentation/` e `worker/`, salvo uma
  lista fixa. Nenhum texto muda: sem `FalhaDominio`, o resultado é o de hoje.
- **PR 3.** `domain/usecase/versaojornada/*`, `domain/usecase/validacao/ValidarVersaoJornadaUseCase.kt`,
  `domain/usecase/jornada/*`, `domain/usecase/configuracao/*`, `domain/model/{VersaoJornada,TipoJornadaDia,ToleranciasDia,LimitesSimulacao}.kt`.
  `VersaoJornadaException` vira `FalhaDominio` com chave; `ErroValidacao(mensagem, codigo)` perde `mensagem` e
  `codigo` passa a ser a chave. `DataInicioInvalida(motivo)` recebe hoje uma frase pronta: o motivo vira
  `TextoDominio`. Conflita com o plano da lei da jornada (D8).
- **PR 4.** `domain/usecase/conciliacao/*`, `domain/model/{ConciliacaoMovimento,ChaveConciliacao,MovimentoConciliacaoDesconhecidoException}.kt`,
  `domain/repository/ConciliacaoRepository.kt`. Os `require` de `ConciliarExcedenteUseCase.kt:34–37` e de
  `SimularPagamentoHorasExtrasUseCase.kt:43–45` têm frase de usuário: conferir se chegam à tela; os de
  `ConciliacaoMovimento.kt:69–70` são invariantes (`textoTecnico`). Pelo menos 20 literais deste assunto aparecem em testes.
- **PR 5.** `domain/usecase/backup/*`, `data/repository/BackupRepositoryImpl.kt`. As frases de integridade
  repetem-se entre `TestarIntegridadeBackupUseCase` e `BackupRepositoryImpl` (ex.: "Manifesto do backup não
  encontrado"): uma chave só. Caminho `"Meu Ponto/$hashEmprego/backups"` é `textoGravado`.
- **PR 6.** `domain/usecase/chamado/*`, `domain/model/chamado/*`. Rótulos de categoria, prioridade e status vão ao
  suporte no pacote: manter `labelPtBr`. Textos de `ExportarRespostaChamadoUseCase.kt:79–110` e
  `ImportarRespostaChamadoUseCase.kt:89–196` são gravados ou enviados.
- **PR 7.** `domain/usecase/banco/*` (menos `NotificarTransicaoCicloUseCase.kt`, do PR 26),
  `domain/model/{TipoFechamento,TipoEventoBancoHoras,SaldoHoras}.kt`. Observações e justificativas automáticas
  (`FecharCicloUseCase.kt:106–140`, `GerenciarCicloBancoHorasUseCase.kt:113–307`) são gravadas.
- **PR 8.** `domain/usecase/importacao/*`, `domain/model/importacao/*`, `data/remote/dto/FeriadoNacionalDto.kt`.
  Observações "Importado do Ponto Fácil" são gravadas e comparadas; listas de palavras
  (`ImportacaoAssistidaPontoFacilUseCases.kt:691–693`) e marcadores do extrato são `textoTecnico`. Descrições de
  pendência mostradas na revisão vão para chave. `ImportarPontoFacilUseCase.kt` é candidato a sem uso (D6).
- **PR 9.** `domain/usecase/ferias/**`, `domain/model/ferias/*`. `mensagemDeFalha(acao, e)` vira uma chave por ação.
- **PR 10.** `data/repository/{GoogleDrive,Dropbox,OneDrive}BackupRepositoryImpl.kt`,
  `domain/repository/BackupNuvemProvider.kt`; enum de chaves em `domain/usecase/backup/TextoBackupNuvem.kt`. As
  mesmas frases repetem-se nos três ("Não autenticado" aparece 21 vezes): uma chave só. Nome de pasta e
  consultas do Drive não mudam. Nome do provedor é nome próprio (`textoTecnico`).
- **PR 11.** `util/oauth/*`, `worker/{OAuthTokenExchangeWorker,CloudSyncQueueWorker}.kt`,
  `data/repository/AuthRepositoryImpl.kt`, `domain/usecase/auth/*`. "OAuth falhou: ${code}" chega à tela de Backup
  pelo worker: chave com o código como argumento. "…não configurado em secrets.properties" é técnico.
- **PR 12.** `data/repository/Chamado*RepositoryImpl.kt`, `data/service/chamado/*`,
  `data/service/ChamadoIdentificadorServiceImpl.kt`, `data/remote/api/*`, `worker/ChamadoSyncWorker.kt`. Quase tudo
  é histórico gravado ou pacote enviado: `textoGravado`. Não mudar nada que entre em hash, manifesto ou contrato v2
  (`ChamadoIntegridadeV2.kt`). Limite de anexo (`ChamadoRepositoryImpl.kt:99–114`) chega à tela: chave.
- **PR 13.** Os demais `data/repository/*RepositoryImpl.kt` e `AuditedRepositoryBase.kt`,
  `domain/model/{EntidadeAuditoria,AcaoAuditoria,AuditLog}.kt`. Só marcação: motivos e nomes de entidade gravados.
  `AcaoAuditoria` é mostrado na tela de Auditoria: ganha `rotuloRes()`.
- **PR 14.** `data/notificacao/*`, `data/update/*`, `data/local/datastore/update/*`,
  `worker/{CheckAppUpdateWorker,GeofenceWorker}.kt`, `data/service/wear/*`, `util/foto/*`, `util/logging/*`. Quase
  tudo marcação. Mensagens para o relógio dependem de D7.
- **PR 15.** `domain/model/ausencia/*`, `domain/extensions/AusenciaRegras.kt`. `TipoAusencia` é classe selada com
  cinco propriedades de texto; quatro só a tela lê (saem do domínio); `descricao` também é gravada (fica `descricaoPtBr`).
- **PR 16.** `domain/usecase/ausencia/**`. `ValidarSobreposicaoAusenciaUseCase.kt:60` põe o rótulo do tipo dentro
  da frase: o argumento é o `TextoDominio` do rótulo.
- **PR 17.** `domain/usecase/ponto/*` (menos `GerarTextoCompartilhamentoDiaUseCase.kt`, do PR 28),
  `domain/model/{Ponto,IntervaloPonto}.kt`. "Lembretes bloqueados: …" (`ObterResumoDiaCompletoUseCase.kt:274–288`)
  é motivo de lembrete: conferir onde aparece antes de classificar.
- **PR 18.** `domain/model/{TipoPonto,MotivoEdicao,TipoPausa,StatusDiaPonto}.kt`.
- **PR 19.** `domain/usecase/validacao/*` (menos `ValidarVersaoJornadaUseCase.kt`),
  `domain/model/{Inconsistencia,ResultadoValidacao}.kt`. `detalhes` de inconsistência leva números: argumentos.
- **PR 20.** `domain/usecase/pendencias/*`. 50 dos 58 são as sugestões de `SugerirJustificativaUseCase.kt` (D5).
- **PR 21.** `domain/model/inconsistencia/*`, `domain/model/{StatusDia,ResumoDia}.kt`, `domain/model/dia/*`,
  `domain/model/confiabilidade/*`.
- **PR 22.** `domain/usecase/emprego/*`, `domain/usecase/feriado/*`, `domain/model/HistoricoCargo.kt`,
  `domain/model/feriado/*`.
- **PR 23.** `domain/usecase/foto/*`, `domain/usecase/seguranca/*`, `domain/model/{FotoComprovante,FotoOrigem}.kt`.
  Três casos de uso de foto são candidatos a sem uso (D6).
- **PR 24.** `domain/model/{DiaSemana,HorarioPadrao,HorarioDiaSemana,PreferenciasGlobais,TipoNsr,AntecedenciaNotificacao}.kt`,
  `domain/usecase/saldo/ClassificarHorasDiaUseCase.kt`. `DiaSemana.descricao` entra em motivos de auditoria: `descricaoPtBr`.
- **PR 25.** `domain/model/assinatura/*`.
- **PR 26.** `domain/service/*`, `domain/usecase/banco/NotificarTransicaoCicloUseCase.kt`,
  `data/service/MeuPontoFirebaseMessagingService.kt`, `worker/AlertaJornadaESaldoWorker.kt`, `receiver/*`. Esses
  arquivos já importam `R`: usam `context.getString` direto, sem chave. Texto reserva do catálogo
  (`mensagem?.titulo ?: "…"`) vai para recurso.
- **PR 27.** `domain/usecase/notificacao/OrquestrarLembretesDiaUseCase.kt`, `domain/model/notificacao/NotificacaoDia.kt`.
  Conferir se os motivos de não agendamento são gravados (então `textoGravado`) ou só mostrados. O primeiro
  argumento das constantes de `NotificacaoDia` é identificador, não texto.
- **PR 28.** `domain/usecase/relatorio/*`, `domain/usecase/ponto/GerarTextoCompartilhamentoDiaUseCase.kt`,
  `domain/model/privacidade/*`. Conforme D4: marcação (recomendado) ou extração do texto de compartilhamento.
- **PR 29.** O que os PRs anteriores registrarem como sobra (arquivo que mudou de dono, `const` obrigatório).
- **PR 30.** Seção 8, Tarefa 30.

### 7.2 O que pode andar em paralelo

**Como foi medido.** Para cada PR, o teto de arquivos que ele pode tocar: os seus próprios e todo arquivo de
`app/src` (main e test) que cita um tipo de topo com texto de tela desse PR. Dois PRs só ficam na mesma onda se
essa lista não tem **nenhum** arquivo em comum. É um teto (citar o tipo não quer dizer ler o texto), então a
divisão é conservadora. Arquivos novos têm o nome do assunto e não entram em conflito.

Os PRs 0, 1 e 2 são em série e vêm antes de tudo. Depois, uma onda por vez, na ordem:

| Onda | PRs em paralelo | Observação |
| --- | --- | --- |
| 1 | 4 conciliação, 5 backup local, 8 importação, 9 férias, 14 técnicos diversos, 25 assinatura | |
| 2 | 6 chamado (domínio), 11 login e OAuth, 18 ponto (rótulos), 27 notificações (orquestração), 28 relatórios | 11 vem depois do 5 (mesma tela de Backup) |
| 3 | 7 banco de horas, 10 nuvem, 12 chamado (dados), 21 situação do dia | 10 depois do 5 e do 11; 12 depois do 6 |
| 4 | 13 auditoria, 19 validação de ponto, 26 notificações (serviços) | 20 pendências entra quando o 19 mesclar |
| fila | 3, 15, 16, 17, 22, 23, 24, um por vez, nessa ordem | cada um cita arquivos de todos os outros da fila |

- A fila é em série porque `TipoAusencia`, `DiaSemana`, `Emprego`, `Ponto` e `VersaoJornada` são citados em dezenas
  de arquivos (teto de 163, 107, 141, 267 e 127 arquivos). O PR 3 pode trocar de lugar na fila conforme D8.
- Quando um PR da fila renomeia uma propriedade para `…PtBr`, ele edita a linha em arquivo que foi de outro PR já
  mesclado (ex.: `data/repository/AusenciaRepositoryImpl.kt:62`, do PR 13; `domain/usecase/configuracao/ObterToleranciasEfetivasUseCase.kt:80`,
  do PR 3). Por isso a fila vem depois das ondas.
- Dentro de uma onda, o único arquivo comum é `tools/textos_allowlist.txt` (e `tools/tamanho_allowlist.txt`, se a
  catraca de tamanho pedir). O passo 3 da receita confere de novo antes de editar; se achar cruzamento, o PR sai da
  onda e vai para o fim dela.

Orçamento por leva: um subagente Sonnet por PR (implementação), Codex para revisão; no máximo dois rodando a suíte.

---

## 8. Tarefas do PR 1 e do PR 30

### PR 1 — Infraestrutura e piloto

**Tarefa 1.1 — Tipos puros.**
Arquivos: `domain/texto/{ChaveTexto,TextoDominio,FalhaDominio,TextosPtBr,TextoFixo}.kt` (assinaturas em 3.1).
Teste `domain/texto/TextoDominioTest.kt`: `texto()` guarda os argumentos na ordem; `plural(3)` guarda a quantidade;
`paraLog()` não contém espaço nem acento vindos de recurso; `comoFalha()` devolve `Result.failure` com
`FalhaDominio` e a causa; `comoArgumento()` devolve o `TextoDominio` de uma `FalhaDominio` e a mensagem das demais;
as três funções de `TextoFixo` devolvem a entrada.

**Tarefa 1.2 — Catraca.**
Arquivos: `tools/contar_textos.py` (acrescentar `textoGravado`, `textoRelatorio`, `textoTecnico` a `CHAMADAS_FORA`
e uma linha no cabeçalho), `tools/test_check_textos.sh`, `CLAUDE.md` (linha da catraca de textos).
Casos novos em `test_check_textos.sh`: literal dentro de cada uma das três funções não conta; o mesmo literal fora
conta; literal dentro de `${…}` de um texto marcado e dentro de outra chamada continua contando.

**Tarefa 1.3 — Resolvedor.**
Arquivos: `core/texto/{TabelaTextos,ResolvedorTextos}.kt`, `di/TextosModule.kt` (declara o conjunto vazio com
`@Multibinds`). Teste `core/texto/ResolvedorTextosTest.kt` (Robolectric, pt-BR, com tabela e recursos de teste):
resolve texto sem argumento; com dois argumentos na ordem; com `TextoDominio` aninhado; plural 1 e 2; chave sem
tabela devolve `paraLog()` e não lança; `mensagem(FalhaDominio)` resolve a chave; `mensagem(Exception("x"), reserva)`
devolve "x"; `mensagem(Exception(), reserva)` devolve o recurso de reserva; `ptBr.de(…)` devolve a frase de
`values/` mesmo com o aparelho em inglês; `ptBr.deFalha(Exception("x"))` devolve "x". O módulo também liga
`TextosPtBr` a `ResolvedorTextos.ptBr`.

**Tarefa 1.4 — Guardas de fonte.**
Arquivo: `core/texto/GuardasTextoTest.kt` (lê `src/main/java`). Três testes: todo `enum class … : ChaveTexto` tem
um `TabelaTextos<…>` com `@IntoSet` em `core/texto/tabelas/`; nenhum arquivo de `presentation/` cita propriedade
terminada em `PtBr`; nenhum arquivo de `domain/texto/` importa `android` ou `androidx`.

**Tarefa 1.5 — Piloto "ajuste de saldo".**
Arquivos: `domain/usecase/ajuste/{TextoAjuste,RegistrarAjusteSaldoUseCase,ExcluirAjusteUseCase,VerificarAjusteEditavelUseCase,DefinirSaldoInicialUseCase}.kt`,
`domain/model/{TipoAjusteSaldo,AjusteSaldo}.kt`, `data/repository/AjusteSaldoRepositoryImpl.kt:54` (lê `descricaoPtBr`),
`core/texto/tabelas/TabelaTextosAjuste.kt`, `core/texto/rotulos/RotulosAjuste.kt`,
`res/values/strings_dom_ajuste.xml`, e os consumidores: `presentation/screen/settings/empregos/ajustes/*`,
`presentation/screen/settings/empregos/ciclos/*`, `presentation/screen/home/search/DiaSearchIndex.kt:294`,
`presentation/screen/settings/versoes/EditarVersaoViewModel.kt`.
Interfaces: as do antes × depois (3.2). `DefinirSaldoInicialUseCase.kt:93` é justificativa gravada (`textoGravado`).
`AjusteSaldo.descricaoResumida` (`AjusteSaldo.kt:92`) entra em motivo de auditoria: continua no domínio, lendo
`descricaoPtBr`; a tela monta o seu próprio texto com `rotuloRes()`.
Testes: os quatro de `domain/usecase/ajuste/` passam a comparar chave;
`core/texto/tabelas/TextosAjusteFidelidadeTest.kt` conforme o passo 6 da receita;
`AjusteSaldoEmpregoViewModelGuardaTest` continua verde com o `ResolvedorTextos` real.
Critério: `verifyRoborazziDebug` sem diferença; allowlist desce 28.

### PR 30 — Fechamento

**Tarefa 30.1.** `tools/check_textos.sh --gerar`; conferir que fora de `presentation/` restam só o catálogo (se D2
adiar), os (h) e os `const` obrigatórios, cada um anotado no PR.
**Tarefa 30.1b.** Estender `MensagemCruaTest` a `domain/`, `data/` e `util/`: `.message` de exceção só em log, em
`comoArgumento()` ou numa lista fixa anotada.
**Tarefa 30.2.** `docs/PLANEJAMENTO.md` e `docs/superpowers/plans/plano-correcoes.md`: registrar a entrega 3 do
C-88 como concluída, com o teto final; apagar este plano depois de resumido.
**Tarefa 30.3.** `CLAUDE.md`: trocar "mensagens de erro de `Result.failure` em português" pela regra nova (chave no
domínio, frase em recurso, três marcadores) e acrescentar `core/texto/` à seção de arquitetura.

---

## 9. Decisões do dono

**D1. A spec do C-88 está aprovada?** (`docs/superpowers/specs/2026-12-25-idiomas-c88-design.md` consta como
"aguardando aprovação".)
- **Aprovar como está (Recomendada).** O PR 1 pode começar; as entregas 4 e 5 seguem a mesma spec.
- Aprovar com ajustes. Este plano é revisto nos pontos ajustados antes do PR 1.
- Adiar. Nada desta série começa; a catraca fica em 2.400.

**D2. O catálogo embutido de mensagens de notificação (288 textos) entra agora?** É a reserva do catálogo remoto
(`meuponto-splash`); a spec deixou a pergunta para o último PR.
- **Adiar para o último PR, como a spec prevê (Recomendada).** O arquivo fica na allowlist com teto 288; nenhuma
  mensagem muda agora; a decisão sai junto com a do catálogo remoto.
- Levar só o embutido para recursos agora. A catraca desce 288, mas o catálogo remoto continua só em português e
  as duas fontes passam a ter formatos diferentes.
- Traduzir os dois. Exige mudar o formato do catálogo remoto e o repositório `meuponto-splash`; é um plano próprio.

**D3. Textos gravados (auditoria, histórico do chamado, observações e justificativas automáticas) continuam em
português?**
- **Sim, gravados em português como hoje (Recomendada).** É o que a spec diz; nada muda no banco nem no backup.
  Quem usar o app em inglês verá essas linhas em português.
- Gravar um código com argumentos e traduzir ao mostrar. Pede migração do banco, mudança no formato do backup e
  revisão adversarial; os registros antigos continuam em português. Vira outro plano.

**D4. Texto de compartilhamento do dia e CSV seguem o PDF (português) ou o idioma do app?**
- **Ficam em português, como o PDF (Recomendada).** Vão para empresa e RH no Brasil; o cabeçalho do CSV não muda
  para quem já importa a planilha. O PR 28 só marca os 39 textos.
- Compartilhamento segue o idioma do app; CSV fica em português. O PR 28 extrai 11 textos; quem usa em inglês envia
  o resumo em inglês.
- Os dois seguem o idioma do app. Cabeçalhos do CSV mudam conforme o idioma; planilhas que dependem dos nomes das
  colunas podem quebrar.

**D5. As sugestões de justificativa (50 frases prontas em Pendências) são traduzidas?**
- **Sim, seguem o idioma do app (Recomendada).** A frase escolhida é gravada no idioma em que foi escolhida, como
  qualquer texto digitado. Em português nada muda.
- Não, ficam em português. Quem usa em inglês vê sugestões em português numa tela em inglês.

**D6. O que fazer com os 20 arquivos candidatos a código sem uso (89 textos)?**
- **Conferir um a um e apagar num PR antes da série (Recomendada).** Menos texto para migrar e revisar; cada
  arquivo sai num commit próprio, com compilação e suíte; o que tiver uso real fica.
- Migrar tudo sem conferir. Nenhum risco de apagar algo usado; gasta trabalho e revisão em código morto.
- Não migrar nem apagar. Os 89 textos ficam na allowlist e a catraca não zera fora da apresentação.

**D7. As seis mensagens enviadas ao relógio (`WearSyncListenerService`) ficam em português?**
- **Sim (Recomendada).** O módulo `:wear` está fora do C-88; o relógio continua mostrando o que mostra hoje.
- Traduzir no celular antes de enviar. O relógio passa a mostrar o idioma do celular; precisa de teste no relógio.

**D8. Ordem em relação ao plano da nova lei da jornada**
(`docs/superpowers/plans/2026-12-27-adequacao-lei-jornada.md`), que mexe em versão de jornada e validação.
- **A lei da jornada vai primeiro nesses arquivos; o PR 3 fica para o fim da fila (Recomendada).** Evita refazer
  o PR 3 e conflito em arquivos de cálculo; o resto da série não espera.
- C-88 primeiro. O plano da lei nasce já com chaves, mas espera os PRs 1 a 3.
- Os dois ao mesmo tempo. Conflito certo em `domain/usecase/versaojornada/` e nos ViewModels de versões.

**D9. Erro inesperado sem frase própria (hoje a tela mostra o texto cru da exceção em vários pontos).**
- **Manter como hoje nesta série e decidir na entrega 5 (Recomendada).** O português não muda um caractere; em
  inglês, esses pontos ainda podem mostrar texto técnico até a decisão.
- Trocar já por uma frase genérica e mandar o detalhe para o log. Muda texto visível em português agora; precisa
  de aprovação da frase e de mockup dos pontos afetados.

**D10. A frase em português fica no código como reserva enquanto o assunto migra?** A spec diz que sim, "até todas
serem migradas".
- **Não: cada assunto migra inteiro num PR, sem frase de reserva no código (Recomendada).** A catraca desce a cada
  PR e não há duas fontes da mesma frase. Assunto não migrado continua igual a hoje. Se uma chave ficar sem
  recurso, a tela mostra o nome técnico da chave; os testes de fonte e de fidelidade existem para isso não chegar
  à master.
- Sim: a chave carrega também a frase em português, e só no fim os literais saem. Mais seguro contra chave sem
  recurso, mas a catraca só desce no último PR, a frase existe em dois lugares enquanto a série durar e é preciso
  um PR final para apagar cerca de 1.100 literais.

**D11. Como os textos que ficam em português (cerca de 385) saem da conta da catraca?**
- **Marcados no código com `textoGravado`, `textoRelatorio` e `textoTecnico`, que a catraca ignora (Recomendada).**
  A catraca passa a medir só o que falta traduzir e pode chegar perto de zero; cada texto que fica em português
  tem o motivo escrito ao lado. Custo: cerca de 385 linhas mudam só para ganhar o marcador, e um marcador usado
  errado esconde um texto de tela (o foco de revisão 2 cobre isso).
- Ficam como estão, numa allowlist permanente. Nenhuma linha muda por isso, mas o teto nunca desce abaixo de cerca
  de 385 e um texto novo de tela num desses arquivos passa sem ser notado se outro sair no mesmo PR.
- A catraca passa a ignorar pastas inteiras (`data/repository`, relatórios). Simples, mas esconde também os erros
  de tela que nascem nessas pastas (125 em `data/repository`, pela estimativa).

---

## 10. O que fica fora e riscos

**Fora:**

- Os 595 textos de `presentation/` (onboarding e sobras): outra frente do C-88.
- Formatos de duração, moeda, data e plural montado à mão (tipo (h), 35 textos; `Locale` fixo; `pluralizar` da
  apresentação): entrega 4 da spec.
- `values-en`, seletor de idioma e embrulho de contexto: entrega 5.
- Catálogo embutido e remoto de notificações, até D2.
- Tradução de textos gravados, até D3.
- Módulo `:wear`, PDFs, padrões de OCR, formato de backup e contrato com o backend de chamados.
- Correção de qualquer frase em português.

**Riscos:**

- **Frase técnica na tela.** `e.message` esquecido depois da migração mostraria o nome da chave. Mitigação: PR 2
  antes de tudo, teste de fonte, e o resolvedor nunca lança.
- **Texto mudado sem querer no XML** (espaço, apóstrofo, `%`). Mitigação: teste de fidelidade linha a linha, com o
  literal copiado da listagem de antes.
- **Argumentos trocados ou de tipo errado** (lista sem tipo). Mitigação: o teste de fidelidade usa argumentos
  diferentes entre si; `lintDebug` acusa formato inválido.
- **Classificação errada.** Texto gravado indo para recurso muda o banco conforme o idioma; texto de tela marcado
  como técnico fica em português para sempre. Mitigação: passo 2 da receita, foco de revisão 2, revisão adversarial
  nos PRs de banco.
- **Rótulo duplicado** (recurso e `…PtBr`) divergir no futuro. Mitigação: o teste de fidelidade compara os dois; a
  divergência passa a ser uma escolha consciente.
- **Conflito entre agentes.** Mitigação: arquivos por assunto, ondas da seção 7.2, conferência de consumidores
  antes de editar, um merge por vez.
- **Divisão por tipo é estimativa.** Um PR pode achar mais (a) do que o previsto. Mitigação: o PR relata a conta
  real; passou de 120 textos, divide em dois.
- **Idioma em ViewModel.** O resolvedor usa o contexto da aplicação; abaixo do Android 13, trocar o idioma dentro
  do app pode manter o anterior até reiniciar. Já é assim hoje; resolve-se na entrega 5, num ponto só.
- **Tempo de suíte.** Cada assunto ganha um teste Robolectric. São testes de recurso, sem tela.
