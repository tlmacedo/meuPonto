package br.com.tlmacedo.meuponto.presentation.screen.home

import br.com.tlmacedo.meuponto.data.analytics.AnalyticsHelper
import br.com.tlmacedo.meuponto.data.local.database.entity.FotoComprovanteEntity
import br.com.tlmacedo.meuponto.domain.model.ConfiguracaoEmprego
import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.model.FonteLocalizacao
import br.com.tlmacedo.meuponto.domain.model.FotoOrigem
import br.com.tlmacedo.meuponto.domain.model.Localizacao
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.usecase.ponto.TextoPonto
import br.com.tlmacedo.meuponto.domain.texto.texto
import br.com.tlmacedo.meuponto.domain.model.TipoPonto
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ConflitoIntervalo
import br.com.tlmacedo.meuponto.domain.usecase.ponto.RegistrarPontoUseCase
import br.com.tlmacedo.meuponto.util.DateFormatters
import android.net.Uri
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.runs
import io.mockk.unmockkObject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/** Caracteriza o modal de registro de ponto: edição de campos, validações, localização e confirmação. */
@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelRegistroPontoCaracterizacaoTest {

    private val emprego = Emprego(id = 5, nome = "Empresa")
    private val hoje = LocalDate.now()
    private val oito = LocalDateTime.of(hoje, LocalTime.of(8, 0))

    private var fixture = HomeViewModelFixture(empregoAtivo = emprego, configuracao = ConfiguracaoEmprego(empregoId = 5))

    private fun comConfig(config: ConfiguracaoEmprego) {
        fixture = HomeViewModelFixture(empregoAtivo = emprego, configuracao = config)
    }

    @Before
    fun setUp() {
        mockkObject(AnalyticsHelper)
        every { AnalyticsHelper.logPontoRegistrado(any()) } just runs
    }

    @After
    fun tearDown() {
        fixture.encerrar()
        unmockkObject(AnalyticsHelper)
    }

    private fun abrirModal() {
        fixture.iniciar()
        fixture.agir(HomeAction.AbrirRegistrarPontoModal(oito))
    }

    /** O texto de sucesso do caso de uso; a Home monta a própria frase e só lê o tipo. */
    private fun textoRegistrada(tipo: TipoPonto) = TextoPonto.REGISTRADA_AS.texto(tipo.texto(), "08:00")

    private fun recusarPorIntervalo() {
        val existente = Ponto(id = 1, empregoId = 5, dataHora = oito.minusMinutes(3), horaConsiderada = oito.toLocalTime())
        coEvery { fixture.registrarPontoUseCase(any<RegistrarPontoUseCase.Parametros>()) } returns
                RegistrarPontoUseCase.Resultado.IntervaloMinimo(ConflitoIntervalo(existente, TipoPonto.ENTRADA, 3))
    }

    @Test
    fun `ponto perto de outro mantem o modal aberto com o aviso`() {
        abrirModal()
        recusarPorIntervalo()

        fixture.agir(HomeAction.ConfirmarRegistroPontoModal)

        val modal = fixture.estado.registrarPontoModal!!
        val aviso = modal.aviso as AvisoRegistro.IntervaloMinimo
        assertEquals(3L, aviso.conflito.minutos)
        assertEquals(oito, aviso.tentativa)
        assertFalse(modal.isSaving)
    }

    @Test
    fun `fechar o aviso mantem o modal`() {
        abrirModal()
        recusarPorIntervalo()
        fixture.agir(HomeAction.ConfirmarRegistroPontoModal)

        fixture.agir(HomeAction.FecharAvisoRegistro)

        assertNull(fixture.estado.registrarPontoModal!!.aviso)
    }

    @Test
    fun `registrar ponto manual abre o modal na data selecionada com a hora informada`() {
        fixture.iniciar()
        fixture.agir(HomeAction.RegistrarPontoManual(LocalTime.of(9, 15)))

        val modal = fixture.estado.registrarPontoModal
        assertNotNull(modal)
        assertEquals(LocalDateTime.of(hoje, LocalTime.of(9, 15)), modal!!.dataHora)
        assertEquals(hoje, modal.dataCompetencia)
        assertFalse(modal.isObservacaoObrigatoria)
    }

    @Test
    fun `ponto de entrada nao exige observacao mesmo com limite de hora extra minimo`() {
        // CHM-20261118-0DBE60C2: a UI exigia comentário em qualquer ponto quando o saldo do dia
        // passava do limite. Agora segue a regra única do domínio (ComentarioHoraExtraRegra,
        // coberta em ComentarioHoraExtraRegraTest): só um ponto que fecha par entrada/saída pode exigir.
        comConfig(
            ConfiguracaoEmprego(
                empregoId = 5,
                comentarioObrigatorioHoraExtra = true,
                limiteHoraExtraSemComentario = -1
            )
        )
        abrirModal()
        assertFalse(fixture.estado.registrarPontoModal!!.isObservacaoObrigatoria)

        fixture.agir(HomeAction.ConfirmarRegistroPontoModal)

        // Sem exigência de observação, a confirmação segue para o caso de uso de registro.
        coVerify(exactly = 1) { fixture.registrarPontoUseCase(any<RegistrarPontoUseCase.Parametros>()) }
    }

    @Test
    fun `campos do modal refletem NSR, observacao, dia seguinte, hora e seletor de hora`() {
        abrirModal()
        fixture.agir(HomeAction.AtualizarNsrRegistroModal("42"))
        fixture.agir(HomeAction.AtualizarObservacaoRegistroModal("nota"))
        fixture.agir(HomeAction.AbrirTimePickerRegistroModal)
        assertTrue(fixture.estado.registrarPontoModal!!.showTimePicker)

        fixture.agir(HomeAction.AtualizarHoraRegistroModal(LocalTime.of(23, 30)))
        fixture.agir(HomeAction.DefinirDiaSeguinteRegistroModal(true))

        val modal = fixture.estado.registrarPontoModal!!
        assertEquals("42", modal.nsr)
        assertEquals("nota", modal.observacao)
        assertFalse(modal.showTimePicker)
        assertEquals(LocalDateTime.of(hoje.plusDays(1), LocalTime.of(23, 30)), modal.dataHora)
        assertEquals(hoje, modal.dataCompetencia)

        fixture.agir(HomeAction.FecharRegistrarPontoModal)
        assertNull(fixture.estado.registrarPontoModal)
    }

    @Test
    fun `seletor de hora geral abre e fecha`() {
        fixture.iniciar()
        fixture.agir(HomeAction.AbrirTimePickerDialog)
        assertTrue(fixture.estado.showTimePickerDialog)
        fixture.agir(HomeAction.FecharTimePickerDialog)
        assertFalse(fixture.estado.showTimePickerDialog)
    }

    @Test
    fun `foto obrigatoria ausente bloqueia a confirmacao`() {
        comConfig(
            ConfiguracaoEmprego(empregoId = 5, fotoObrigatoria = true, habilitarNsr = true, nsrObrigatorio = true)
        )
        abrirModal()

        fixture.agir(HomeAction.ConfirmarRegistroPontoModal)
        assertEquals(
            listOf<HomeUiEvent>(HomeUiEvent.MostrarErro("A foto do comprovante é obrigatória.")),
            fixture.eventos
        )
        assertFalse(fixture.estado.registrarPontoModal!!.isSaving)
    }

    @Test
    fun `NSR obrigatorio em branco bloqueia a confirmacao`() {
        comConfig(ConfiguracaoEmprego(empregoId = 5, habilitarNsr = true, nsrObrigatorio = true))
        abrirModal()

        fixture.agir(HomeAction.ConfirmarRegistroPontoModal)

        assertEquals(listOf<HomeUiEvent>(HomeUiEvent.MostrarErro("O NSR é obrigatório.")), fixture.eventos)
        assertFalse(fixture.estado.registrarPontoModal!!.isSaving)
    }

    @Test
    fun `confirmar com sucesso registra, fecha o modal e reagenda lembretes`() {
        val registrado = Ponto(id = 70, empregoId = 5, dataHora = oito, horaConsiderada = oito.toLocalTime())
        coEvery { fixture.registrarPontoUseCase(any<RegistrarPontoUseCase.Parametros>()) } returns
            RegistrarPontoUseCase.Resultado.Sucesso(registrado, textoRegistrada(TipoPonto.ENTRADA), TipoPonto.ENTRADA)
        abrirModal()
        fixture.agir(HomeAction.AtualizarObservacaoRegistroModal("anotacao"))

        fixture.agir(HomeAction.ConfirmarRegistroPontoModal)

        coVerify {
            fixture.registrarPontoUseCase(
                match<RegistrarPontoUseCase.Parametros> {
                    it.empregoId == 5L && it.dataHora == oito && it.observacao == "anotacao" && it.nsr == null
                }
            )
        }
        assertNull(fixture.estado.registrarPontoModal)
        assertTrue(fixture.eventos.single() is HomeUiEvent.MostrarMensagem)
        assertTrue((fixture.eventos.single() as HomeUiEvent.MostrarMensagem).mensagem.endsWith(" registrada às 08:00"))
        coVerify { fixture.agendarLembretesProximoEventoUseCase(empregoId = 5, dataHoraRegistrada = oito) }
    }

    @Test
    fun `aviso usa o tipo do ponto gravado e nao o proximo da tela`() {
        val registrado = Ponto(id = 72, empregoId = 5, dataHora = oito, horaConsiderada = oito.toLocalTime())
        coEvery { fixture.registrarPontoUseCase(any<RegistrarPontoUseCase.Parametros>()) } returns
            RegistrarPontoUseCase.Resultado.Sucesso(registrado, textoRegistrada(TipoPonto.SAIDA), TipoPonto.SAIDA)
        abrirModal()

        fixture.agir(HomeAction.ConfirmarRegistroPontoModal)

        assertEquals(
            "Saída registrada às 08:00",
            (fixture.eventos.single() as HomeUiEvent.MostrarMensagem).mensagem
        )
    }

    @Test
    fun `resultados de falha liberam o modal e emitem a mensagem correspondente`() {
        coEvery { fixture.registrarPontoUseCase(any<RegistrarPontoUseCase.Parametros>()) } returnsMany listOf(
            RegistrarPontoUseCase.Resultado.LimiteAtingido(4),
            RegistrarPontoUseCase.Resultado.HorarioInvalido("hora ruim"),
            RegistrarPontoUseCase.Resultado.Validacao(
                listOf(TextoPonto.OBSERVACAO_OBRIGATORIA_HORA_EXTRA.texto(30), TextoPonto.INTERVALO_MINIMO.texto())
            ),
            RegistrarPontoUseCase.Resultado.Erro(TextoPonto.REGISTRAR_FALHOU.texto("falhou")),
            RegistrarPontoUseCase.Resultado.SemEmpregoAtivo
        )
        abrirModal()

        repeat(5) {
            fixture.agir(HomeAction.ConfirmarRegistroPontoModal)
            assertFalse(fixture.estado.registrarPontoModal!!.isSaving)
        }

        assertEquals(
            listOf<HomeUiEvent>(
                HomeUiEvent.MostrarErro("Limite de registros diários atingido."),
                HomeUiEvent.MostrarErro("hora ruim"),
                HomeUiEvent.MostrarErro(
                    "A observação é obrigatória quando há horas extras acima de 30 min.\n" +
                        "Ponto não registrado: já existe um a menos de 5 minutos."
                ),
                HomeUiEvent.MostrarErro("Erro ao registrar ponto: falhou"),
                HomeUiEvent.MostrarErro("Erro ao registrar ponto.")
            ),
            fixture.eventos
        )
    }

    @Test
    fun `comprovante duplicado e descartado ao anexar a foto`() {
        val uri = mockk<Uri>()
        val existente = mockk<FotoComprovanteEntity>(relaxed = true)
        every { existente.data } returns hoje.minusDays(2)
        every { fixture.imageHashCalculator.calculateSha256(any<Uri>()) } returns "hash"
        coEvery { fixture.fotoComprovanteDao.buscarPorHash("hash") } returns existente
        abrirModal()

        fixture.agir(HomeAction.AtualizarFotoRegistroModal(uri, FotoOrigem.GALERIA))

        val esperado = HomeUiEvent.MostrarErro(
            "COMPROVANTE DUPLICADO\n\nEste comprovante já foi registrado no dia " +
                "${hoje.minusDays(2).format(DateFormatters.DATA)} e não pode ser reutilizado."
        )
        assertEquals(listOf<HomeUiEvent>(esperado), fixture.eventos)
        assertNull(fixture.estado.registrarPontoModal!!.fotoUri)
    }

    @Test
    fun `confirmar com foto salva o comprovante e atualiza o ponto`() {
        val uri = mockk<Uri>()
        val registrado = Ponto(id = 71, empregoId = 5, dataHora = oito, horaConsiderada = oito.toLocalTime())
        coEvery { fixture.fotoComprovanteDao.buscarPorHash(any()) } returns null
        coEvery { fixture.registrarPontoUseCase(any<RegistrarPontoUseCase.Parametros>()) } returns
            RegistrarPontoUseCase.Resultado.Sucesso(registrado, textoRegistrada(TipoPonto.ENTRADA), TipoPonto.ENTRADA)
        coEvery { fixture.comprovanteImageStorage.saveFromUri(uri, 5L, 71L, oito) } returns "rel.jpg"
        abrirModal()
        fixture.agir(HomeAction.AtualizarFotoRegistroModal(uri, FotoOrigem.GALERIA))
        assertEquals(uri, fixture.estado.registrarPontoModal!!.fotoUri)

        fixture.agir(HomeAction.ConfirmarRegistroPontoModal)

        coVerify { fixture.pontoRepository.atualizarFotoComprovante(71, "rel.jpg", FotoOrigem.GALERIA) }
    }

    @Test
    fun `captura de localizacao sem permissao pede a permissao`() {
        comConfig(ConfiguracaoEmprego(empregoId = 5, habilitarLocalizacao = true, localizacaoAutomatica = false))
        every { fixture.locationService.hasLocationPermission() } returns false
        abrirModal()

        fixture.agir(HomeAction.CapturarLocalizacaoRegistroModal)

        val modal = fixture.estado.registrarPontoModal!!
        assertEquals("Permissão de localização negada", modal.erroLocalizacao)
        assertFalse(modal.isCapturingLocation)
        assertEquals(listOf<HomeUiEvent>(HomeUiEvent.SolicitarPermissaoLocalizacao), fixture.eventos)
    }

    @Test
    fun `captura de localizacao com permissao preenche coordenadas e endereco`() {
        comConfig(ConfiguracaoEmprego(empregoId = 5, habilitarLocalizacao = true, localizacaoAutomatica = false))
        every { fixture.locationService.hasLocationPermission() } returns true
        coEvery { fixture.locationService.getCurrentLocation() } returns
            Localizacao(latitude = -23.5, longitude = -46.6, fonte = FonteLocalizacao.GPS)
        coEvery { fixture.locationService.getAddressFromLocation(-23.5, -46.6) } returns "Rua A"
        abrirModal()

        fixture.agir(HomeAction.CapturarLocalizacaoRegistroModal)

        val modal = fixture.estado.registrarPontoModal!!
        assertEquals(-23.5, modal.latitude!!, 0.0)
        assertEquals(-46.6, modal.longitude!!, 0.0)
        assertEquals("Rua A", modal.endereco)
        assertFalse(modal.isCapturingLocation)
    }

    @Test
    fun `localizacao automatica captura ao abrir o modal e falha de GPS vira mensagem`() {
        comConfig(ConfiguracaoEmprego(empregoId = 5, habilitarLocalizacao = true, localizacaoAutomatica = true))
        every { fixture.locationService.hasLocationPermission() } returns true
        coEvery { fixture.locationService.getCurrentLocation() } returns null
        abrirModal()

        assertEquals(
            "Não foi possível obter a localização. Verifique se o GPS está ligado.",
            fixture.estado.registrarPontoModal!!.erroLocalizacao
        )
    }

    @Test
    fun `sem localizacao habilitada a captura nao faz nada`() {
        abrirModal()
        fixture.agir(HomeAction.CapturarLocalizacaoRegistroModal)
        assertNull(fixture.estado.registrarPontoModal!!.erroLocalizacao)
        assertFalse(fixture.estado.registrarPontoModal!!.isCapturingLocation)
    }
}
