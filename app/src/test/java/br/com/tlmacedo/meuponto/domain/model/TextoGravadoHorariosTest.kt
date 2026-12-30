package br.com.tlmacedo.meuponto.domain.model

import br.com.tlmacedo.meuponto.data.local.database.dao.HorarioDiaSemanaDao
import br.com.tlmacedo.meuponto.data.repository.HorarioDiaSemanaRepositoryImpl
import br.com.tlmacedo.meuponto.domain.repository.AuditLogRepository
import br.com.tlmacedo.meuponto.domain.service.AuditService
import br.com.tlmacedo.meuponto.domain.usecase.saldo.ParametrosClassificacao
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.LocalTime

/**
 * Trava dos textos GRAVADOS de horários (C-88, PR 24): ficam em português fixo, no próprio código, e não podem
 * virar recurso nem mudar um caractere enquanto o plano dos gravados não chegar.
 *
 * - [DiaSemana.descricao]: entra nos motivos e nos dados de auditoria dos horários do dia
 *   (`HorarioDiaSemanaRepositoryImpl`). A tela usa `rotuloRes()`, que segue o idioma.
 * - Sobra: o onboarding ainda mostra [DiaSemana.descricao] e [DiaSemana.descricaoCurta] (o arquivo está no teto de
 *   tamanho e fora do plano de textos do domínio). As guardas contam as leituras para nenhuma tela nova entrar.
 * - Os textos dos `require` de horário e da classificação de horas são técnicos (só vão para log) e não mudam.
 *
 * Os valores esperados são literais copiados do código de antes da migração.
 */
class TextoGravadoHorariosTest {

    private val raiz = File("src/main/java/br/com/tlmacedo/meuponto")
    private val fontes: List<File> by lazy { raiz.walkTopDown().filter { it.extension == "kt" }.toList() }

    private fun caminho(arquivo: File): String = arquivo.relativeTo(raiz).invariantSeparatorsPath

    /** Linhas de código (fora de comentário) de cada arquivo que casam com a leitura. */
    private fun leitores(leitura: Regex): Map<String, Int> {
        assertTrue("fontes não encontradas: o caminho do teste mudou?", fontes.size > 100)
        return fontes
            .filter { it.readText().contains("DiaSemana") }
            .associate { arquivo ->
                caminho(arquivo) to arquivo.readLines().count { linha ->
                    val texto = linha.trim()
                    leitura.containsMatchIn(texto) &&
                        !texto.startsWith("*") && !texto.startsWith("//") && !texto.startsWith("/*")
                }
            }
            .filterValues { it > 0 }
    }

    @Test
    fun `a descricao gravada do dia da semana continua igual`() {
        assertEquals(
            listOf(
                "DOMINGO" to "Domingo", "SEGUNDA" to "Segunda-feira", "TERCA" to "Terça-feira",
                "QUARTA" to "Quarta-feira", "QUINTA" to "Quinta-feira", "SEXTA" to "Sexta-feira",
                "SABADO" to "Sábado",
            ),
            DiaSemana.entries.map { it.name to it.descricao }
        )
    }

    @Test
    fun `a abreviacao em portugues fixo do dia da semana continua igual`() {
        assertEquals(
            listOf("Dom", "Seg", "Ter", "Qua", "Qui", "Sex", "Sáb"),
            DiaSemana.entries.map { it.descricaoCurta }
        )
    }

    @Test
    fun `motivos e dados de auditoria dos horarios nao mudam`() = runTest {
        val logs = mutableListOf<AuditLog>()
        val auditoria = mockk<AuditLogRepository>()
        coEvery { auditoria.inserir(capture(logs)) } returns 1L
        val dao = mockk<HorarioDiaSemanaDao>(relaxed = true)
        coEvery { dao.inserir(any()) } returns 5L
        coEvery { dao.inserirTodos(any()) } returns listOf(6L, 7L)
        coEvery { dao.buscarPorId(any()) } returns null
        val repositorio = HorarioDiaSemanaRepositoryImpl(dao, AuditService(auditoria))
        val segunda = HorarioDiaSemana(
            id = 5, empregoId = 7, versaoJornadaId = 3, diaSemana = DiaSemana.SEGUNDA,
            entradaIdeal = LocalTime.of(8, 0), saidaIdeal = LocalTime.of(17, 0)
        )
        val sabado = segunda.copy(id = 0, diaSemana = DiaSemana.SABADO, ativo = false, cargaHorariaMinutos = 0)

        repositorio.inserir(segunda)
        repositorio.atualizar(segunda.copy(diaSemana = DiaSemana.TERCA))
        repositorio.excluir(sabado)
        repositorio.inserirTodos(listOf(segunda, sabado))
        repositorio.excluirPorEmprego(7)
        repositorio.excluirPorVersaoJornada(3)

        assertEquals(
            listOf(
                "Horário criado para Segunda-feira",
                "Horário atualizado para Terça-feira",
                "Horário excluído para Sábado",
                "Horários criados em lote: 2 dias configurados",
                "Todos os horários do emprego 7 foram excluídos",
                "Todos os horários da versão de jornada 3 foram excluídos",
            ),
            logs.map { it.motivo }
        )
        assertEquals(
            "{id=5, empregoId=7, versaoJornadaId=3, diaSemana=SEGUNDA, diaSemanaDescricao=Segunda-feira, " +
                "ativo=true, cargaHorariaMinutos=492, entradaIdeal=08:00, saidaIntervaloIdeal=null, " +
                "voltaIntervaloIdeal=null, saidaIdeal=17:00}",
            logs[0].dadosNovos
        )
        assertEquals("[Segunda-feira, Sábado]", logs[3].dadosNovos)
    }

    @Test
    fun `descricao gravada do dia da semana so e lida nos arquivos conhecidos`() {
        // Arquivo → quantas linhas podem ler a descrição em português fixo. Uma linha a mais (ou arquivo novo)
        // falha o teste: tela nova usa rotuloRes().
        val permitidos = mapOf(
            // Gravam: mapa de auditoria (diaSemanaDescricao), três motivos e a lista do lote.
            "data/repository/HorarioDiaSemanaRepositoryImpl.kt" to 5,
            // SOBRA: o onboarding ainda mostra o nome do dia (arquivo no teto de tamanho, sem `R` nem
            // stringResource). Sai quando o onboarding for migrado (PR 31 do C-88 lista a sobra).
            "presentation/screen/onboarding/OnboardingScreen.kt" to 4,
        )
        val leitura = Regex("""[dD]iaSemana\.descricao\b|\b(dia|diaOrigem)\.descricao\b|DiaSemana(\.\w+)+\.descricao\b""")

        assertEquals("Leitura de DiaSemana.descricao (texto GRAVADO; para tela, use rotuloRes())", permitidos, leitores(leitura))
    }

    @Test
    fun `abreviacao em portugues fixo do dia da semana so e lida pelo onboarding`() {
        val leitura = Regex("""[dD]iaSemana\.descricaoCurta\b|\bdia\.descricaoCurta\b|DiaSemana(\.\w+)+\.descricaoCurta\b""")

        assertEquals(
            "Leitura de DiaSemana.descricaoCurta (sobra do onboarding; para tela, use rotuloCurtoRes())",
            mapOf("presentation/screen/onboarding/OnboardingScreen.kt" to 5),
            leitores(leitura)
        )
    }

    @Test
    fun `os textos tecnicos de horario e da classificacao de horas continuam iguais`() {
        fun mensagem(bloco: () -> Unit): String? =
            assertThrows(IllegalArgumentException::class.java) { bloco() }.message

        assertEquals(
            "Dia da semana deve estar entre 1 (Segunda) e 7 (Domingo)",
            mensagem { HorarioPadrao(empregoId = 1, diaSemana = 8) }
        )
        assertEquals(
            "Jornada não pode ser negativa",
            mensagem { HorarioPadrao(empregoId = 1, diaSemana = 1, jornadaMinutos = -1) }
        )
        fun parametros(carga: Int = 480, noturnoInicio: Int = 1320, horaNoturna: Int = 3150) = ParametrosClassificacao(
            cargaMin = carga, limiteDiarioMin = 600, modo = ModoLimiteExcedente.GLOBAL,
            noturnoInicioMin = noturnoInicio, horaNoturnaSegundos = horaNoturna
        )
        assertEquals(
            "A duração da hora noturna deve ser maior que zero.",
            mensagem { parametros(horaNoturna = 0) }
        )
        assertEquals(
            "A carga e o limite diário não podem ser negativos.",
            mensagem { parametros(carga = -1) }
        )
        assertEquals(
            "O início e o fim do período noturno devem estar entre 0 e 1439 minutos.",
            mensagem { parametros(noturnoInicio = 1440) }
        )
    }
}
