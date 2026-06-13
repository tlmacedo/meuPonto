package br.com.tlmacedo.meuponto.domain.usecase.importacao

import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.model.TipoAjusteSaldo
import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.importacao.DecisaoPendenciaPontoFacil
import br.com.tlmacedo.meuponto.domain.model.importacao.DiaImportacaoAssistidaPontoFacil
import br.com.tlmacedo.meuponto.domain.model.importacao.EstrategiaConflitoPonto
import br.com.tlmacedo.meuponto.domain.model.importacao.EventoEspecialPF
import br.com.tlmacedo.meuponto.domain.model.importacao.PontoFacilBatida
import br.com.tlmacedo.meuponto.domain.model.importacao.PontoFacilDia
import br.com.tlmacedo.meuponto.domain.model.importacao.SessaoImportacaoAssistidaPontoFacil
import br.com.tlmacedo.meuponto.domain.model.importacao.StatusDiaImportacaoAssistida
import br.com.tlmacedo.meuponto.domain.model.importacao.TipoPendenciaImportacaoAssistida
import br.com.tlmacedo.meuponto.domain.repository.AjusteSaldoRepository
import br.com.tlmacedo.meuponto.domain.repository.AusenciaRepository
import br.com.tlmacedo.meuponto.domain.repository.EventoBancoHorasRepository
import br.com.tlmacedo.meuponto.domain.repository.PontoRepository
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * Testes de consistência e integridade da importação assistida do Ponto Fácil.
 * 
 * Cobre a Fase 10 do plano de importação:
 * - Validação de duplicidades (NSR e Horário)
 * - Travas de segurança (Preservar ausências manuais no modo Sobrescrever)
 * - Resolução de pendências (Informativos, Ausências, Batidas ímpares)
 * - Integridade do motor de importação
 */
class ImportacaoAssistidaPontoFacilUseCasesTest {

    private lateinit var pontoRepository: PontoRepository
    private lateinit var ausenciaRepository: AusenciaRepository
    private lateinit var eventoBancoHorasRepository: EventoBancoHorasRepository
    private lateinit var ajusteSaldoRepository: AjusteSaldoRepository
    private lateinit var aplicarUseCase: AplicarImportacaoAssistidaPontoFacilUseCase

    private val empregoId = 1L
    private val dataFixa = LocalDate.of(2026, 3, 24)

    @Before
    fun setup() {
        pontoRepository = mockk(relaxed = true)
        ausenciaRepository = mockk(relaxed = true)
        eventoBancoHorasRepository = mockk(relaxed = true)
        ajusteSaldoRepository = mockk(relaxed = true)
        aplicarUseCase = AplicarImportacaoAssistidaPontoFacilUseCase(
            pontoRepository = pontoRepository,
            ausenciaRepository = ausenciaRepository,
            eventoBancoHorasRepository = eventoBancoHorasRepository,
            ajusteSaldoRepository = ajusteSaldoRepository,
        )
    }

    // --- TESTES DE CONSTRUÇÃO DE DIA (ENGINE) ---

    @Test
    fun `construirDia cria dia pronto automatico quando nao ha pendencias`() {
        val dia = PontoFacilDia(
            data = dataFixa,
            batidas = listOf(
                batida("08:00", true),
                batida("12:00", false),
                batida("13:00", true),
                batida("17:00", false),
            ),
        )

        val resultado = ImportacaoAssistidaPontoFacilEngine.construirDia(
            dia = dia,
            pontosExistentes = emptyList(),
            ausenciasExistentes = emptyList(),
            estrategia = EstrategiaConflitoPonto.MANTER_ADICIONANDO,
        )

        assertThat(resultado.status).isEqualTo(StatusDiaImportacaoAssistida.PRONTO_AUTOMATICO)
        assertThat(resultado.pendencias).isEmpty()
        assertThat(resultado.previa.batidasParaImportar).containsExactly(
            LocalTime.of(8, 0),
            LocalTime.of(12, 0),
            LocalTime.of(13, 0),
            LocalTime.of(17, 0),
        ).inOrder()
    }

    @Test
    fun `construirDia detecta banco zerado ajuste manual e batida impar`() {
        val dia = PontoFacilDia(
            data = dataFixa,
            batidas = listOf(
                batida("08:00", true),
                batida("12:00", false),
                batida("13:00", true),
            ),
            eventoEspecial = EventoEspecialPF.BancoZerado,
            eventosAdicionais = listOf(EventoEspecialPF.AjusteManual("Ajuste manual 02:00", 120)),
        )

        val resultado = ImportacaoAssistidaPontoFacilEngine.construirDia(
            dia = dia,
            pontosExistentes = emptyList(),
            ausenciasExistentes = emptyList(),
            estrategia = EstrategiaConflitoPonto.MANTER_ADICIONANDO,
        )

        assertThat(resultado.status).isEqualTo(StatusDiaImportacaoAssistida.COM_PENDENCIA)
        assertThat(resultado.pendencias.map { it.tipo }).containsAtLeast(
            TipoPendenciaImportacaoAssistida.BANCO_ZERADO,
            TipoPendenciaImportacaoAssistida.AJUSTE_MANUAL,
            TipoPendenciaImportacaoAssistida.BATIDA_IMPAR,
        )
    }

    @Test
    fun `construirDia detecta duplicatas proximas como pendencia`() {
        val existente = ponto(dataFixa.atTime(8, 2), "NSR1")
        val diaArquivo = PontoFacilDia(
            data = dataFixa,
            batidas = listOf(batida("08:00", true, "NSR2")) // 2 min de diferença
        )

        val resultado = ImportacaoAssistidaPontoFacilEngine.construirDia(
            dia = diaArquivo,
            pontosExistentes = listOf(existente),
            ausenciasExistentes = emptyList(),
            estrategia = EstrategiaConflitoPonto.MANTER_ADICIONANDO
        )

        assertThat(resultado.pendencias.any { it.tipo == TipoPendenciaImportacaoAssistida.DUPLICATA_PROVAVEL }).isTrue()
    }

    // --- TESTES DE APLICAÇÃO (USE CASE) ---

    @Test
    fun `aplicar importacao no modo manter nao deve duplicar batidas existentes por NSR`() =
        runTest {
            val pontoExistente = ponto(dataFixa.atTime(8, 0), "12345")
            coEvery { pontoRepository.buscarPorEmpregoEData(empregoId, dataFixa) } returns listOf(
                pontoExistente
            )

            val diaArquivo = PontoFacilDia(
                data = dataFixa,
                batidas = listOf(
                    batida("08:00", true, "12345"), // Duplicata exata (NSR)
                    batida("12:00", false, "12346"), // Nova
                )
        )

            val diaAssistido = ImportacaoAssistidaPontoFacilEngine.construirDia(
                dia = diaArquivo,
                pontosExistentes = listOf(pontoExistente),
            ausenciasExistentes = emptyList(),
                estrategia = EstrategiaConflitoPonto.MANTER_ADICIONANDO
            )

            val sessao =
                criarSessao(listOf(diaAssistido), EstrategiaConflitoPonto.MANTER_ADICIONANDO)
            val resultado = aplicarUseCase(sessao)

            // No modo MANTER_ADICIONANDO com duplicata exata no arquivo, o motor filtra a batida duplicada da prévia.
            // O resultado deve mostrar 1 ponto importado (o novo).
            assertThat(resultado.pontosImportados).isEqualTo(1)
            coVerify(exactly = 1) {
                pontoRepository.inserir(match {
                    it.hora == LocalTime.of(
                        12,
                        0
                    )
                })
            }
        }

    @Test
    fun `aplicar no modo sobrescrever deve remover pontos mas preservar ausencias manuais`() =
        runTest {
            val data = LocalDate.of(2026, 3, 24)
            val ausenciaManual =
                Ausencia.criarDeclaracao(empregoId, data, LocalTime.of(8, 0), 60, 60, "Médico")
                    .copy(id = 100L)
            val ausenciaImportada =
                Ausencia.criarAtestado(empregoId, data, data, "Atestado (Ponto Fácil)")
                    .copy(id = 200L)

            // Mocks necessários para o fluxo de sobrescrever
            coEvery { ausenciaRepository.buscarPorData(empregoId, data) } returns listOf(
                ausenciaManual,
                ausenciaImportada
            )
            coEvery { pontoRepository.excluirTodosPorEmpregoEData(any(), any()) } returns 1

            val diaArquivo = PontoFacilDia(data = data, batidas = emptyList())
            val diaAssistido = ImportacaoAssistidaPontoFacilEngine.construirDia(
                diaArquivo,
                emptyList(),
                listOf(ausenciaManual, ausenciaImportada),
                EstrategiaConflitoPonto.SOBRESCREVER_DIA
            )

            val sessao = criarSessao(listOf(diaAssistido), EstrategiaConflitoPonto.SOBRESCREVER_DIA)
            aplicarUseCase(sessao)

            // Verifica se tentou excluir pontos do dia
            coVerify(atLeast = 1) { pontoRepository.excluirTodosPorEmpregoEData(empregoId, data) }

            // Verifica se excluiu APENAS a ausência que tem "Ponto Fácil" na descrição/obs
            coVerify(exactly = 1) { ausenciaRepository.excluirPorId(ausenciaImportada.id) }
            coVerify(exactly = 0) { ausenciaRepository.excluirPorId(ausenciaManual.id) }
        }

    @Test
    fun `resolver batida impar removendo batida deve registrar acao na auditoria`() = runTest {
        val dia = PontoFacilDia(
            data = dataFixa,
            batidas = listOf(batida("08:00", true), batida("12:00", false), batida("13:00", true))
        )
        var diaAssistido = ImportacaoAssistidaPontoFacilEngine.construirDia(
            dia,
            emptyList(),
            emptyList(),
            EstrategiaConflitoPonto.MANTER_ADICIONANDO
        )

        val pendencia =
            diaAssistido.pendencias.first { it.tipo == TipoPendenciaImportacaoAssistida.BATIDA_IMPAR }
        diaAssistido = ImportacaoAssistidaPontoFacilEngine.aplicarDecisao(
            dia = diaAssistido,
            decisao = DecisaoPendenciaPontoFacil.CorrigirBatidaImparRemovendoBatida(
                pendenciaId = pendencia.id,
                data = dataFixa,
                horarioRemovido = LocalTime.of(13, 0),
                removerUltimaBatida = true
            ),
            estrategia = EstrategiaConflitoPonto.MANTER_ADICIONANDO
        )

        val sessao = criarSessao(listOf(diaAssistido))
        val resultado = aplicarUseCase(sessao)

        assertThat(resultado.pontosImportados).isEqualTo(2)
        assertThat(resultado.auditoria).hasSize(1)
        assertThat(resultado.auditoria.first().acao).isEqualTo("CorrigirBatidaImparRemovendoBatida")
        coVerify(exactly = 0) { pontoRepository.inserir(match { it.hora == LocalTime.of(13, 0) }) }
    }

    @Test
    fun `decisao de ajuste manual como ausencia deve persistir ausencia corretamente`() = runTest {
        val dia = PontoFacilDia(
            data = dataFixa,
            batidas = emptyList(),
            eventoEspecial = EventoEspecialPF.AjusteManual("Ajuste 1h", 60)
        )
        var diaAssistido = ImportacaoAssistidaPontoFacilEngine.construirDia(
            dia,
            emptyList(),
            emptyList(),
            EstrategiaConflitoPonto.MANTER_ADICIONANDO
        )

        val pendencia =
            diaAssistido.pendencias.first { it.tipo == TipoPendenciaImportacaoAssistida.AJUSTE_MANUAL }
        diaAssistido = ImportacaoAssistidaPontoFacilEngine.aplicarDecisao(
            dia = diaAssistido,
            decisao = DecisaoPendenciaPontoFacil.ConverterAjusteManualEmAusencia(
                pendenciaId = pendencia.id,
                tipoAusencia = br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia.Declaracao,
                dataInicio = dataFixa,
                dataFim = dataFixa,
                duracaoMinutos = 60,
                observacao = "Ajuste manual convertido"
            ),
            estrategia = EstrategiaConflitoPonto.MANTER_ADICIONANDO
        )

        val sessao = criarSessao(listOf(diaAssistido))
        aplicarUseCase(sessao)

        coVerify(exactly = 1) {
            ausenciaRepository.inserir(match {
                it.dataInicio == dataFixa && it.duracaoAbonoMinutos == 60 && it.observacao?.contains(
                    "Ajuste manual"
                ) == true
            })
        }
    }

    @Test
    fun `anotacao de banco zerado deve criar ajuste saldo informativo com 0 minutos`() = runTest {
        val dia = PontoFacilDia(
            data = dataFixa,
            batidas = emptyList(),
            eventoEspecial = EventoEspecialPF.BancoZerado
        )
        var diaAssistido = ImportacaoAssistidaPontoFacilEngine.construirDia(
            dia,
            emptyList(),
            emptyList(),
            EstrategiaConflitoPonto.MANTER_ADICIONANDO
        )

        val pendencia =
            diaAssistido.pendencias.first { it.tipo == TipoPendenciaImportacaoAssistida.BANCO_ZERADO }
        diaAssistido = ImportacaoAssistidaPontoFacilEngine.aplicarDecisao(
            dia = diaAssistido,
            decisao = DecisaoPendenciaPontoFacil.AprovarAnotacaoBancoZerado(
                pendencia.id,
                observacao = "Zerei"
            ),
            estrategia = EstrategiaConflitoPonto.MANTER_ADICIONANDO
        )

        val sessao = criarSessao(listOf(diaAssistido))
        aplicarUseCase(sessao)

        coVerify {
            ajusteSaldoRepository.inserir(match {
                it.minutos == 0 && it.tipo == TipoAjusteSaldo.INFORMATIVO && it.justificativa.contains(
                    "Zerei"
                )
            })
        }
    }

    // --- UTILITÁRIOS ---

    private fun batida(hora: String, isEntrada: Boolean, nsr: String? = null): PontoFacilBatida =
        PontoFacilBatida(
            hora = LocalTime.parse(hora),
            nsr = nsr ?: hora,
            latitude = null,
            longitude = null,
            isEntrada = isEntrada,
        )

    private fun ponto(dataHora: LocalDateTime, nsr: String? = null): Ponto =
        Ponto(
            id = (1..1000).random().toLong(),
            empregoId = empregoId,
            dataHora = dataHora,
            horaConsiderada = dataHora.toLocalTime(),
            nsr = nsr
        )

    private fun criarSessao(
        dias: List<DiaImportacaoAssistidaPontoFacil>,
        estrategia: EstrategiaConflitoPonto = EstrategiaConflitoPonto.MANTER_ADICIONANDO
    ) = SessaoImportacaoAssistidaPontoFacil(
        empregoId = empregoId,
        appOrigem = "PF",
        periodoInicio = dataFixa,
        periodoFim = dataFixa,
        geradoEm = LocalDateTime.now(),
        estrategia = estrategia,
        dias = dias
    )
}
