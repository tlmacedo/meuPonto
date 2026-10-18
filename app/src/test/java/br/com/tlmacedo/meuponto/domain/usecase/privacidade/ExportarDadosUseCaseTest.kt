package br.com.tlmacedo.meuponto.domain.usecase.privacidade

import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.model.ferias.CicloFerias
import br.com.tlmacedo.meuponto.domain.model.ferias.ConfiguracaoFerias
import br.com.tlmacedo.meuponto.domain.model.ferias.OrigemCiclo
import br.com.tlmacedo.meuponto.domain.model.privacidade.ExportacaoDadosDto
import br.com.tlmacedo.meuponto.domain.repository.AjusteSaldoRepository
import br.com.tlmacedo.meuponto.domain.repository.AusenciaRepository
import br.com.tlmacedo.meuponto.domain.repository.ConfiguracaoEmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.ConfiguracaoFeriasRepository
import br.com.tlmacedo.meuponto.domain.repository.EmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.EventoBancoHorasRepository
import br.com.tlmacedo.meuponto.domain.repository.FotoComprovanteRepository
import br.com.tlmacedo.meuponto.domain.repository.PeriodoAquisitivoRepository
import br.com.tlmacedo.meuponto.domain.repository.PontoRepository
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Before
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

class ExportarDadosUseCaseTest {

    private lateinit var pontoRepository: PontoRepository
    private lateinit var empregoRepository: EmpregoRepository
    private lateinit var ausenciaRepository: AusenciaRepository
    private lateinit var configuracaoEmpregoRepository: ConfiguracaoEmpregoRepository
    private lateinit var fotoComprovanteRepository: FotoComprovanteRepository
    private lateinit var eventoBancoHorasRepository: EventoBancoHorasRepository
    private lateinit var ajusteSaldoRepository: AjusteSaldoRepository
    private lateinit var periodoAquisitivoRepository: PeriodoAquisitivoRepository
    private lateinit var configuracaoFeriasRepository: ConfiguracaoFeriasRepository
    private lateinit var useCase: ExportarDadosUseCase

    @Before
    fun setup() {
        pontoRepository = mockk()
        empregoRepository = mockk()
        ausenciaRepository = mockk()
        configuracaoEmpregoRepository = mockk()
        fotoComprovanteRepository = mockk()
        eventoBancoHorasRepository = mockk()
        ajusteSaldoRepository = mockk()
        periodoAquisitivoRepository = mockk()
        configuracaoFeriasRepository = mockk()
        coEvery { periodoAquisitivoRepository.listarTodos() } returns emptyList()
        coEvery { configuracaoFeriasRepository.listarTodas() } returns emptyList()

        useCase = ExportarDadosUseCase(
            pontoRepository,
            empregoRepository,
            ausenciaRepository,
            configuracaoEmpregoRepository,
            fotoComprovanteRepository,
            eventoBancoHorasRepository,
            ajusteSaldoRepository,
            periodoAquisitivoRepository,
            configuracaoFeriasRepository
        )
    }

    @Test
    fun `executar deve gerar JSON valido mesmo com aspas e quebras de linha na observacao`() = runTest {
        val emprego = Emprego(id = 1, nome = "Empresa \"Teste\"")
        val ponto = Ponto(
            id = 1,
            empregoId = 1,
            dataHora = LocalDateTime.of(2026, 8, 1, 8, 0),
            horaConsiderada = LocalTime.of(8, 0),
            observacao = "Cheguei atrasado, disse \"desculpa\"\ne fiquei até mais tarde."
        )

        every { empregoRepository.observarTodos() } returns flowOf(listOf(emprego))
        every { pontoRepository.listarTodos() } returns flowOf(listOf(ponto))
        coEvery { ausenciaRepository.buscarTodas() } returns emptyList()
        coEvery { configuracaoEmpregoRepository.listarTodas() } returns emptyList()
        every { fotoComprovanteRepository.listarPorEmprego(1) } returns flowOf(emptyList())
        coEvery { eventoBancoHorasRepository.buscarPorEmpregoId(1) } returns emptyList()
        coEvery { ajusteSaldoRepository.buscarPorEmprego(1) } returns emptyList()

        val stream = ByteArrayOutputStream()
        val resultado = useCase.executar(stream)

        assertThat(resultado.isSuccess).isTrue()

        // Prova o bug original: decodificar de volta só funciona se o encoder escapou
        // corretamente as aspas e a quebra de linha (a versão antiga, com concatenação
        // manual de strings, gerava um JSON quebrado nesse cenário).
        val json = stream.toString(Charsets.UTF_8.name())
        val decodificado = Json.decodeFromString(ExportacaoDadosDto.serializer(), json)

        assertThat(decodificado.pontos).hasSize(1)
        assertThat(decodificado.pontos.first().observacao).isEqualTo(ponto.observacao)
        assertThat(decodificado.empregos.first().nome).isEqualTo(emprego.nome)
        // Seções de férias aparecem no documento mesmo vazias (valores padrão são codificados)
        assertThat(json).contains("\"periodosAquisitivos\"")
        assertThat(json).contains("\"configuracoesFerias\"")
    }

    @Test
    fun `executar deve agregar fotos, eventos e ajustes de todos os empregos`() = runTest {
        val empregos = listOf(Emprego(id = 1, nome = "A"), Emprego(id = 2, nome = "B"))

        every { empregoRepository.observarTodos() } returns flowOf(empregos)
        every { pontoRepository.listarTodos() } returns flowOf(emptyList())
        coEvery { ausenciaRepository.buscarTodas() } returns emptyList()
        coEvery { configuracaoEmpregoRepository.listarTodas() } returns emptyList()
        every { fotoComprovanteRepository.listarPorEmprego(1) } returns flowOf(emptyList())
        every { fotoComprovanteRepository.listarPorEmprego(2) } returns flowOf(emptyList())
        coEvery { eventoBancoHorasRepository.buscarPorEmpregoId(1) } returns emptyList()
        coEvery { eventoBancoHorasRepository.buscarPorEmpregoId(2) } returns emptyList()
        coEvery { ajusteSaldoRepository.buscarPorEmprego(1) } returns emptyList()
        coEvery { ajusteSaldoRepository.buscarPorEmprego(2) } returns emptyList()

        val stream = ByteArrayOutputStream()
        val resultado = useCase.executar(stream)

        assertThat(resultado.isSuccess).isTrue()
        val json = stream.toString(Charsets.UTF_8.name())
        val decodificado = Json.decodeFromString(ExportacaoDadosDto.serializer(), json)
        assertThat(decodificado.empregos).hasSize(2)
    }

    @Test
    fun `executar deve exportar ciclos, configuracao de ferias e campos antes omitidos da ausencia`() = runTest {
        val emprego = Emprego(id = 1, nome = "A")
        val ciclo = CicloFerias(
            id = 7,
            empregoId = 1,
            numero = 0,
            inicioAquisitivo = LocalDate.of(2024, 3, 1),
            fimAquisitivo = LocalDate.of(2025, 2, 28),
            fimConcessivo = LocalDate.of(2026, 2, 28),
            faltasAjuste = 2,
            ignorado = true,
            motivoIgnorado = "anterior ao controle",
            origem = OrigemCiclo.MANUAL,
            diasVendidos = 10,
            vendaSolicitadaEm = LocalDate.of(2025, 1, 15),
            observacao = "abono de 10 dias"
        )
        val ferias = Ausencia(
            id = 3,
            empregoId = 1,
            tipo = TipoAusencia.Ferias,
            dataInicio = LocalDate.of(2025, 7, 1),
            dataFim = LocalDate.of(2025, 7, 20),
            periodoAquisitivo = "2024/2025",
            periodoAquisitivoId = 7,
            exibirContadorFerias = true,
            imagemUri = "file:///anexo.jpg"
        )
        val config = ConfiguracaoFerias(
            empregoId = 1,
            controlarAPartirDe = LocalDate.of(2024, 1, 1),
            avisoMarcarFerias = true,
            antecedenciaConcessivoDias = 60
        )

        every { empregoRepository.observarTodos() } returns flowOf(listOf(emprego))
        every { pontoRepository.listarTodos() } returns flowOf(emptyList())
        coEvery { ausenciaRepository.buscarTodas() } returns listOf(ferias)
        coEvery { configuracaoEmpregoRepository.listarTodas() } returns emptyList()
        every { fotoComprovanteRepository.listarPorEmprego(1) } returns flowOf(emptyList())
        coEvery { eventoBancoHorasRepository.buscarPorEmpregoId(1) } returns emptyList()
        coEvery { ajusteSaldoRepository.buscarPorEmprego(1) } returns emptyList()
        coEvery { periodoAquisitivoRepository.listarTodos() } returns listOf(ciclo)
        coEvery { configuracaoFeriasRepository.listarTodas() } returns listOf(config)

        val stream = ByteArrayOutputStream()
        assertThat(useCase.executar(stream).isSuccess).isTrue()
        val decodificado = Json.decodeFromString(
            ExportacaoDadosDto.serializer(),
            stream.toString(Charsets.UTF_8.name())
        )

        val aus = decodificado.ausencias.single()
        assertThat(aus.periodoAquisitivoId).isEqualTo(7L)
        assertThat(aus.periodoAquisitivo).isEqualTo("2024/2025")
        assertThat(aus.exibirContadorFerias).isTrue()
        assertThat(aus.imagemUri).isEqualTo("file:///anexo.jpg")

        val c = decodificado.periodosAquisitivos.single()
        assertThat(c.id).isEqualTo(7L)
        assertThat(c.dataInicio).isEqualTo("2024-03-01")
        assertThat(c.dataFim).isEqualTo("2025-02-28")
        assertThat(c.dataFimConcessivo).isEqualTo("2026-02-28")
        assertThat(c.diasVendidos).isEqualTo(10)
        assertThat(c.vendaSolicitadaEm).isEqualTo("2025-01-15")
        assertThat(c.origem).isEqualTo("MANUAL")
        assertThat(c.ignorado).isTrue()
        assertThat(c.faltasInjustificadasAjuste).isEqualTo(2)

        val cfg = decodificado.configuracoesFerias.single()
        assertThat(cfg.controlarAPartirDe).isEqualTo("2024-01-01")
        assertThat(cfg.avisoMarcarFerias).isTrue()
        assertThat(cfg.antecedenciaConcessivoDias).isEqualTo(60)
    }

    @Test
    fun `documento exportado antes das ferias continua decodificavel`() {
        val antigo = """
            {"exportadoEm":"2026-01-01T00:00:00","pontos":[],"empregos":[],
             "ausencias":[{"id":1,"empregoId":1,"tipo":"Ferias","tipoFolga":null,
               "dataInicio":"2025-01-01","dataFim":"2025-01-10","descricao":null,"observacao":null,
               "horaInicio":null,"duracaoDeclaracaoMinutos":null,"duracaoAbonoMinutos":null,
               "dataInicioPeriodoAquisitivo":null,"dataFimPeriodoAquisitivo":null,"ativo":true,
               "criadoEm":"2025-01-01T00:00","atualizadoEm":"2025-01-01T00:00"}],
             "configuracoesEmprego":[],"fotosComprovante":[],"eventosBancoHoras":[],"ajustesSaldo":[]}
        """.trimIndent()

        val d = Json.decodeFromString(ExportacaoDadosDto.serializer(), antigo)

        assertThat(d.ausencias.single().periodoAquisitivoId).isNull()
        assertThat(d.ausencias.single().exibirContadorFerias).isFalse()
        assertThat(d.periodosAquisitivos).isEmpty()
        assertThat(d.configuracoesFerias).isEmpty()
    }
}
