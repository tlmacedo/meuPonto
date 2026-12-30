package br.com.tlmacedo.meuponto.core.texto

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Guardas de fonte dos textos do domínio (C-88). Leem `src/main/java`, sem compilar nada: pegam o esquecimento
 * que o compilador não vê (chave sem tabela registrada, ponte pt-BR fora do lugar, Android em `domain/texto/`).
 */
class GuardasTextoTest {

    private val raiz = File("src/main/java/br/com/tlmacedo/meuponto")
    private val fontes: List<File> by lazy { raiz.walkTopDown().filter { it.extension == "kt" }.toList() }

    private fun caminho(arquivo: File): String = arquivo.relativeTo(raiz).invariantSeparatorsPath

    @Test
    fun `todo tipo que implementa ChaveTexto tem tabela registrada com IntoSet em core texto tabelas`() {
        assertTrue("fontes não encontradas: o caminho do teste mudou?", fontes.size > 100)
        val chaves = fontes.flatMap { tiposQueImplementamChaveTexto(it.readText()) }.toSet()
        val tabelas = fontes
            .filter { caminho(it).startsWith("core/texto/tabelas/") }
            .flatMap { tiposComTabelaRegistrada(it.readText()) }
            .toSet()

        assertEquals("Tipos ChaveTexto sem TabelaTextos com @IntoSet", emptySet<String>(), chaves - tabelas)
    }

    @Test
    fun `os leitores de fonte reconhecem a declaracao de chave e a tabela registrada`() {
        val chave = """
            enum class TextoExemplo : ChaveTexto { A, B }
            enum class TipoExemplo(
                val emoji: String
            ) : Outra, ChaveTexto {
                A("x")
            }
            class NaoChave : Outra { val x: ChaveTexto? = null }
        """.trimIndent()
        assertEquals(listOf("TextoExemplo", "TipoExemplo"), tiposQueImplementamChaveTexto(chave))

        val registrada = """
            object TabelaTextosExemplo : TabelaTextos<TextoExemplo>(TextoExemplo::class) { }
            object TabelaSolta : TabelaTextos<TipoExemplo>(TipoExemplo::class) { }
            @Module
            object TabelaTextosExemploModule {
                @Provides @IntoSet
                fun tabela(): TabelaTextos<*> = TabelaTextosExemplo
            }
        """.trimIndent()
        assertEquals(listOf("TextoExemplo"), tiposComTabelaRegistrada(registrada))
    }

    @Test
    fun `PtBrFixo so aparece em data, di e domain texto`() {
        // Ponte temporária para registro gravado. Exceção entra aqui com o motivo ao lado.
        // Arquivo → quantas vezes a anotação pode aparecer nele. Um uso a mais falha o teste.
        val permitidosForaDaRegra = mapOf(
            // Uma injeção: grava a mensagem do erro na coluna ultimoErro da fila de sincronização (registro gravado).
            "worker/CloudSyncQueueWorker.kt" to 1,
            // Uma injeção: o motivo da edição entra na observação gravada do ponto ("[Editado: …]"), montada na Home.
            "presentation/screen/home/HomeViewModel.kt" to 1,
        )
        val foraDoLugar = fontes
            .map { caminho(it) to Regex("@PtBrFixo\\b").findAll(it.readText()).count() }
            .filter { (_, vezes) -> vezes > 0 }
            .filterNot { (arquivo, _) ->
                arquivo.startsWith("data/") || arquivo.startsWith("di/") || arquivo.startsWith("domain/texto/")
            }
            .filter { (arquivo, vezes) -> vezes > (permitidosForaDaRegra[arquivo] ?: 0) }
            .map { (arquivo, vezes) -> "$arquivo ($vezes)" }

        assertEquals("@PtBrFixo fora de data/, di/ e domain/texto/", emptyList<String>(), foraDoLugar)
    }

    @Test
    fun `descricao gravada da ausencia so e lida nos arquivos conhecidos`() {
        // TipoAusencia.descricao (e Ausencia.tipoDescricao / tipoDescricaoCompleta) é texto GRAVADO, em português
        // fixo: serve para gravar e para comparar com o gravado. Tela nova usa rotuloRes() / rotuloTipoCompleto().
        // Arquivo → quantas linhas podem ler a descrição gravada. Uma linha a mais (ou arquivo novo) falha o teste.
        val permitidos = mapOf(
            // Gravam: motivos e JSON de auditoria; fábricas e as duas propriedades derivadas; coluna descricao.
            "data/repository/AusenciaRepositoryImpl.kt" to 6,
            "domain/model/ausencia/Ausencia.kt" to 8,
            "domain/usecase/ausencia/criacao/CriarAusenciaUseCase.kt" to 1,
            "presentation/screen/ausencias/form/AusenciaFormViewModel.kt" to 1,
            "presentation/screen/ausencias/list/AusenciasUiState.kt" to 1,
            // Coluna descricao (:921) e log de importação (:746).
            "domain/usecase/importacao/ImportacaoAssistidaPontoFacilUseCases.kt" to 2,
            // Comparam o gravado com a descrição do tipo, para não repetir o título.
            "presentation/components/AusenciaBanner.kt" to 1,
            "presentation/screen/ausencias/components/LinhaDaAusencia.kt" to 2,
            "presentation/screen/settings/backup/importacao/ImportarFormatacao.kt" to 1,
            // Uma comparação com o gravado; as outras duas linhas são do tipo de FERIADO (outro enum).
            "presentation/screen/home/search/DiaSearchIndex.kt" to 3,
            // Chave técnica (detecta mudança na lista) e chave de ordenação: não são texto mostrado.
            "presentation/screen/home/HomeObservadoresDaTela.kt" to 1,
            "presentation/screen/settings/backup/importacao/ImportarRevisaoDia.kt" to 1,
            // SOBRAS: ainda mostram a descrição gravada (igual ao rótulo em português). Saem nos PRs 16, 17 e 28
            // do C-88 e na migração das frases fixas da Home.
            "domain/usecase/ausencia/validacao/ValidarSobreposicaoAusenciaUseCase.kt" to 1,
            "domain/usecase/ponto/ObterResumoDiaCompletoUseCase.kt" to 1,
            "presentation/screen/home/HomeCompartilharDia.kt" to 1,
            "presentation/screen/home/HomeUiState.kt" to 4,
            // Não são de ausência (o leitor de fonte não distingue): tipo de feriado e tipo de ponto.
            "presentation/components/CalendarDia.kt" to 1,
            "presentation/screen/history/HistoryDiaSecoes.kt" to 1,
            "presentation/screen/home/HomeRegistroPontoModal.kt" to 1,
        )
        val leitura = Regex(
            """\.tipoDescricao(Completa)?\b|[tT]ipoAusencia\??\.descricao\b|TipoAusencia(\.\w+)+\.descricao\b|\btipo\.descricao\b"""
        )
        val encontrados = fontes
            .filter { it.readText().contains("usencia") }
            .associate { arquivo ->
                caminho(arquivo) to arquivo.readLines().count { linha ->
                    val texto = linha.trim()
                    leitura.containsMatchIn(texto) && !texto.startsWith("*") && !texto.startsWith("//") && !texto.startsWith("/*")
                }
            }
            .filterValues { it > 0 }
        val aMais = encontrados
            .filter { (arquivo, vezes) -> vezes > (permitidos[arquivo] ?: 0) }
            .map { (arquivo, vezes) -> "$arquivo ($vezes)" }

        assertEquals("Leitura nova da descrição GRAVADA da ausência (para tela, use rotuloRes())", emptyList<String>(), aMais)
    }

    @Test
    fun `nenhum arquivo de domain texto importa Android`() {
        val arquivos = fontes.filter { caminho(it).startsWith("domain/texto/") }
        assertTrue("domain/texto/ não encontrado", arquivos.isNotEmpty())
        val comAndroid = arquivos
            .filter { f -> f.readLines().any { IMPORT_ANDROID.containsMatchIn(it) } }
            .map(::caminho)

        assertEquals("domain/texto/ precisa continuar puro", emptyList<String>(), comAndroid)
    }

    private companion object {
        // Supertipos: do ":" até a "{" do corpo, sem atravessar outra declaração.
        val DECLARACAO = Regex(
            """(?:enum\s+class|class|object)\s+(\w+)\s*(?:\([^)]*\))?\s*:\s*((?:(?!\b(?:fun|class|object|val|var)\b)[^{])*)\{"""
        )
        val TABELA = Regex("""object\s+(\w+)\s*:\s*TabelaTextos<(\w+)>""")
        val IMPORT_ANDROID = Regex("""^\s*import\s+(android|androidx)\.""")

        /** Nomes dos tipos cuja lista de supertipos cita `ChaveTexto`. */
        fun tiposQueImplementamChaveTexto(fonte: String): List<String> =
            DECLARACAO.findAll(fonte)
                .filter { Regex("""\bChaveTexto\b""").containsMatchIn(it.groupValues[2]) }
                .map { it.groupValues[1] }
                .toList()

        /** Tipos de chave com `object X : TabelaTextos<Tipo>` devolvido por uma função `@IntoSet` do arquivo. */
        fun tiposComTabelaRegistrada(fonte: String): List<String> =
            TABELA.findAll(fonte)
                .filter { Regex("""@IntoSet[^=]*=\s*${it.groupValues[1]}\b""").containsMatchIn(fonte) }
                .map { it.groupValues[2] }
                .toList()
    }
}
