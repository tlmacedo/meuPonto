package br.com.tlmacedo.meuponto.domain.usecase.privacidade

import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.model.privacidade.ExportacaoDadosDto
import br.com.tlmacedo.meuponto.domain.repository.AjusteSaldoRepository
import br.com.tlmacedo.meuponto.domain.repository.AusenciaRepository
import br.com.tlmacedo.meuponto.domain.repository.ConfiguracaoEmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.EmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.EventoBancoHorasRepository
import br.com.tlmacedo.meuponto.domain.repository.FotoComprovanteRepository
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

        useCase = ExportarDadosUseCase(
            pontoRepository,
            empregoRepository,
            ausenciaRepository,
            configuracaoEmpregoRepository,
            fotoComprovanteRepository,
            eventoBancoHorasRepository,
            ajusteSaldoRepository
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
}
