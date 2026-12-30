package br.com.tlmacedo.meuponto.presentation.screen.pendencias

import br.com.tlmacedo.meuponto.domain.texto.TextoDominio
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.TextoAusencia
import br.com.tlmacedo.meuponto.presentation.screen.home.recursosDeArquivo
import br.com.tlmacedo.meuponto.R
import android.content.Context
import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.model.Inconsistencia
import br.com.tlmacedo.meuponto.domain.model.InconsistenciaDetectada
import br.com.tlmacedo.meuponto.domain.model.PendenciaDia
import br.com.tlmacedo.meuponto.domain.usecase.backup.SincronizarBackupNuvemUseCase
import br.com.tlmacedo.meuponto.domain.usecase.emprego.ObterEmpregoAtivoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.pendencias.CalcularSaudeDoEmpregoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.pendencias.ListarPendenciasPontoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.pendencias.ListarPendenciasPontoUseCase.ResultadoPendencias
import br.com.tlmacedo.meuponto.domain.usecase.pendencias.ModoLote
import br.com.tlmacedo.meuponto.domain.usecase.pendencias.ResolverDiasEmLoteUseCase
import br.com.tlmacedo.meuponto.domain.usecase.pendencias.ResolverInconsistenciaUseCase
import br.com.tlmacedo.meuponto.domain.usecase.pendencias.ResultadoLote
import br.com.tlmacedo.meuponto.domain.usecase.pendencias.SugerirJustificativaUseCase
import br.com.tlmacedo.meuponto.util.MainDispatcherRule
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate
import br.com.tlmacedo.meuponto.core.texto.resolvedorDeTeste
import br.com.tlmacedo.meuponto.domain.usecase.pendencias.TextoPendencias
import br.com.tlmacedo.meuponto.domain.texto.texto

@OptIn(ExperimentalCoroutinesApi::class)
class PendenciasViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val data = LocalDate.of(2026, 10, 5)
    private val diaSemPonto = PendenciaDia(
        data = data,
        inconsistencias = listOf(InconsistenciaDetectada(Inconsistencia.FALTA_SEM_JUSTIFICATIVA)),
        quantidadePontos = 0
    )

    private val obterEmprego = mockk<ObterEmpregoAtivoUseCase>()
    private val listar = mockk<ListarPendenciasPontoUseCase>()
    private val sugerir = mockk<SugerirJustificativaUseCase>()
    private val resolver = mockk<ResolverInconsistenciaUseCase>()
    private val saude = mockk<CalcularSaudeDoEmpregoUseCase>(relaxed = true)
    private val sincronizar = mockk<SincronizarBackupNuvemUseCase>(relaxed = true)
    private val lote = mockk<ResolverDiasEmLoteUseCase>(relaxed = true)

    private val recursos = recursosDeArquivo()

    private fun criar(): PendenciasViewModel {
        every { obterEmprego.observar() } returns flowOf(Emprego(id = 7, nome = "Teste"))
        coEvery { listar(7, any(), any()) } returns ResultadoPendencias(
            bloqueados = emptyList(),
            pendentes = listOf(diaSemPonto),
            informativos = emptyList(),
            emAndamento = emptyList(),
            normais = emptyList()
        )
        every { sugerir(any()) } returns listOf(TextoPendencias.SUGESTAO_OUTRO_MOTIVO.texto())
        coEvery { resolver(any(), any(), any()) } returns ResolverInconsistenciaUseCase.Resultado.Sucesso(0)
        val contexto = mockk<Context> { every { resources } returns recursos }
        return PendenciasViewModel(
            contexto, obterEmprego, listar, sugerir, resolver, saude, sincronizar, lote, resolvedorDeTeste()
        )
    }

    @Test
    fun `dia sem ponto pendente aparece na lista de pendentes`() {
        val vm = criar()

        val dia = vm.uiState.value.resultado!!.pendentes.single()
        assertThat(dia.quantidadePontos).isEqualTo(0)
        assertThat(dia.data).isEqualTo(data)
    }

    @Test
    fun `confirmar com texto chama o caso de uso e recarrega`() {
        val vm = criar()

        vm.onEvent(PendenciasEvent.ConfirmarJustificativa(data, "Atestado"))

        coVerify { resolver(7, data, "Atestado") }
        coVerify(exactly = 2) { listar(7, any(), any()) }
        assertThat(vm.uiState.value.mensagemSucesso).isEqualTo("Justificativa salva com sucesso")
    }

    @Test
    fun `confirmar com texto em branco remove a justificativa`() {
        val vm = criar()

        vm.onEvent(PendenciasEvent.ConfirmarJustificativa(data, "   "))

        coVerify { resolver(7, data, "   ") }
        coVerify(exactly = 2) { listar(7, any(), any()) }
        assertThat(vm.uiState.value.mensagemSucesso).isEqualTo("Justificativa removida")
    }

    @Test
    fun `rotulo da acao do sheet alterna entre salvar e remover`() {
        assertThat(rotuloAcaoJustificativa(textoAtual = "Atestado", temJustificativa = true)).isEqualTo(R.string.btn_salvar)
        assertThat(rotuloAcaoJustificativa(textoAtual = "  ", temJustificativa = true))
            .isEqualTo(R.string.pend_remover_justificativa)
        assertThat(rotuloAcaoJustificativa(textoAtual = "", temJustificativa = false)).isEqualTo(R.string.btn_salvar)
    }

    @Test
    fun `acao do sheet so fica habilitada com texto ou para remover justificativa existente`() {
        assertThat(acaoJustificativaHabilitada(textoAtual = "", temJustificativa = false)).isFalse()
        assertThat(acaoJustificativaHabilitada(textoAtual = "x", temJustificativa = false)).isTrue()
        assertThat(acaoJustificativaHabilitada(textoAtual = " ", temJustificativa = true)).isTrue()
    }

    @Test
    fun `texto do card para dia sem ponto`() {
        assertThat(textoPontosDoDia(0)).isEqualTo(R.string.pend_sem_registro)
        assertThat(textoPontosDoDia(3)).isNull()
    }

    private val ini = LocalDate.of(2026, 10, 5)
    private val fim = LocalDate.of(2026, 10, 9)

    private fun PendenciasViewModel.prepararLote(modo: ModoLote = ModoLote.JUSTIFICATIVA, motivo: String = "Atestado") {
        onEvent(PendenciasEvent.AbrirLote)
        onEvent(PendenciasEvent.AlterarPeriodoLote(ini, fim))
        onEvent(PendenciasEvent.AlterarModoLote(modo))
        onEvent(PendenciasEvent.AlterarMotivoLote(motivo))
    }

    @Test
    fun `abrir e fechar o lote`() {
        val vm = criar()

        vm.onEvent(PendenciasEvent.AbrirLote)
        assertThat(vm.uiState.value.lote).isNotNull()
        vm.onEvent(PendenciasEvent.FecharLote)
        assertThat(vm.uiState.value.lote).isNull()
    }

    @Test
    fun `confirmar lote justifica o periodo, recarrega e guarda o ultimo lote`() {
        val vm = criar()
        val res = ResultadoLote(ModoLote.JUSTIFICATIVA, listOf(ini, fim), 3, emptyList())
        coEvery { lote.justificar(7, ini, fim, "Atestado") } returns res

        vm.prepararLote()
        vm.onEvent(PendenciasEvent.ConfirmarLote)

        coVerify { lote.justificar(7, ini, fim, "Atestado") }
        coVerify(exactly = 2) { listar(7, any(), any()) }
        val st = vm.uiState.value
        assertThat(st.mensagemSucesso).isEqualTo("2 dias resolvidos; 3 dias do período não precisavam de ação")
        assertThat(st.ultimoLote).isEqualTo(res)
        assertThat(st.lote).isNull()
        assertThat(st.isAplicandoLote).isFalse()
    }

    @Test
    fun `confirmar lote no modo ausencia chama registrarAusencia`() {
        val vm = criar()
        val res = ResultadoLote(ModoLote.AUSENCIA, listOf(ini), 0, listOf(9L))
        coEvery { lote.registrarAusencia(7, ini, fim, "Atestado") } returns res

        vm.prepararLote(ModoLote.AUSENCIA)
        vm.onEvent(PendenciasEvent.ConfirmarLote)

        coVerify { lote.registrarAusencia(7, ini, fim, "Atestado") }
        assertThat(vm.uiState.value.mensagemSucesso).isEqualTo("1 dia resolvido")
    }

    @Test
    fun `motivo em branco mostra erro e nada e gravado`() {
        val vm = criar()
        coEvery { lote.justificar(any(), any(), any(), any()) } returns
            ResultadoLote(
                ModoLote.JUSTIFICATIVA, emptyList(), 5, emptyList(), TextoPendencias.MOTIVO_DO_LOTE_OBRIGATORIO.texto()
            )

        vm.prepararLote(motivo = "  ")
        vm.onEvent(PendenciasEvent.ConfirmarLote)

        assertThat(vm.uiState.value.mensagemErro).isEqualTo("Informe o motivo para justificar os dias.")
        assertThat(vm.uiState.value.ultimoLote).isNull()
        coVerify(exactly = 1) { listar(7, any(), any()) }
    }

    @Test
    fun `excecao no lote vira mensagem de erro e libera a tela`() {
        val vm = criar()
        coEvery { lote.justificar(any(), any(), any(), any()) } throws IllegalStateException("boom")

        vm.prepararLote()
        vm.onEvent(PendenciasEvent.ConfirmarLote)

        val st = vm.uiState.value
        assertThat(st.mensagemErro).isEqualTo("Não foi possível resolver os dias. Tente novamente.")
        assertThat(st.isAplicandoLote).isFalse()
    }

    @Test
    fun `confirmar sem periodo nao faz nada`() {
        val vm = criar()

        vm.onEvent(PendenciasEvent.AbrirLote)
        vm.onEvent(PendenciasEvent.AlterarMotivoLote("x"))
        vm.onEvent(PendenciasEvent.ConfirmarLote)

        coVerify(exactly = 0) { lote.justificar(any(), any(), any(), any()) }
        coVerify(exactly = 0) { lote.registrarAusencia(any(), any(), any(), any()) }
    }

    @Test
    fun `desfazer lote chama desfazer e limpa o ultimo lote`() {
        val vm = criar()
        val res = ResultadoLote(ModoLote.JUSTIFICATIVA, listOf(ini), 0, emptyList())
        coEvery { lote.justificar(any(), any(), any(), any()) } returns res

        vm.prepararLote()
        vm.onEvent(PendenciasEvent.ConfirmarLote)
        vm.onEvent(PendenciasEvent.DesfazerLote)

        coVerify { lote.desfazer(7, res) }
        assertThat(vm.uiState.value.ultimoLote).isNull()
        coVerify(exactly = 3) { listar(7, any(), any()) }
    }

    @Test
    fun `botao de lote so aparece com pendente sem justificativa`() {
        val vm = criar()
        assertThat(vm.uiState.value.temDiaParaLote).isTrue()
        val justificado = diaSemPonto.copy(temJustificativa = true)
        val st = vm.uiState.value
        val r = st.resultado!!.copy(pendentes = listOf(justificado))
        assertThat(st.copy(resultado = r).temDiaParaLote).isFalse()
    }

    @Test
    fun `excecao no lote recarrega as pendencias e mantem a mensagem de erro`() {
        val vm = criar()
        coEvery { lote.justificar(any(), any(), any(), any()) } throws IllegalStateException("boom")

        vm.prepararLote()
        vm.onEvent(PendenciasEvent.ConfirmarLote)

        coVerify(exactly = 2) { listar(7, any(), any()) }
        assertThat(vm.uiState.value.mensagemErro).isEqualTo("Não foi possível resolver os dias. Tente novamente.")
        assertThat(vm.uiState.value.isAplicandoLote).isFalse()
    }

    @Test
    fun `ausencia recusada nao e descrita como dia sem necessidade de acao`() {
        val vm = criar()
        val res = ResultadoLote(
            ModoLote.AUSENCIA, emptyList(), 0, emptyList(), recusados = 2, motivoRecusa = TextoAusencia.SOBREPOSICAO.texto()
        )
        coEvery { lote.registrarAusencia(any(), any(), any(), any()) } returns res

        vm.prepararLote(ModoLote.AUSENCIA)
        vm.onEvent(PendenciasEvent.ConfirmarLote)

        val msg = vm.uiState.value.mensagemErro!!
        assertThat(msg).isEqualTo("2 dias não puderam receber a ausência: Já existe uma ausência registrada neste período")
        assertThat(msg).doesNotContain("precisava")
        assertThat(vm.uiState.value.mensagemSucesso).isNull()
    }

    @Test
    fun `desfazer que falha mantem o ultimo lote para nova tentativa`() {
        val vm = criar()
        val res = ResultadoLote(ModoLote.JUSTIFICATIVA, listOf(ini), 0, emptyList())
        coEvery { lote.justificar(any(), any(), any(), any()) } returns res
        coEvery { lote.desfazer(any(), any()) } throws IllegalStateException("boom")

        vm.prepararLote()
        vm.onEvent(PendenciasEvent.ConfirmarLote)
        vm.onEvent(PendenciasEvent.DesfazerLote)

        assertThat(vm.uiState.value.mensagemErro).isEqualTo("Não foi possível desfazer o lote. Tente novamente.")
        assertThat(vm.uiState.value.ultimoLote).isEqualTo(res)
    }

    @Test
    fun `recusa total do lote vira erro, mantem o sheet com o motivo e preserva o ultimo lote`() {
        val vm = criar()
        val anterior = ResultadoLote(ModoLote.JUSTIFICATIVA, listOf(ini), 0, emptyList())
        coEvery { lote.justificar(any(), any(), any(), any()) } returns anterior
        vm.prepararLote()
        vm.onEvent(PendenciasEvent.ConfirmarLote)
        val recusa = ResultadoLote(
            ModoLote.AUSENCIA, emptyList(), 0, emptyList(), recusados = 2, motivoRecusa = TextoAusencia.SOBREPOSICAO.texto()
        )
        coEvery { lote.registrarAusencia(any(), any(), any(), any()) } returns recusa

        vm.prepararLote(ModoLote.AUSENCIA, "Atestado")
        vm.onEvent(PendenciasEvent.ConfirmarLote)

        val st = vm.uiState.value
        assertThat(st.mensagemErro).isEqualTo("2 dias não puderam receber a ausência: Já existe uma ausência registrada neste período")
        assertThat(st.lote).isNotNull()
        assertThat(st.lote!!.motivo).isEqualTo("Atestado")
        assertThat(st.ultimoLote).isEqualTo(anterior)
        assertThat(st.isAplicandoLote).isFalse()
    }

    @Test
    fun `lote sem aplicados e sem recusa preserva o desfazer do lote anterior`() {
        val vm = criar()
        val anterior = ResultadoLote(ModoLote.JUSTIFICATIVA, listOf(ini), 0, emptyList())
        coEvery { lote.justificar(any(), any(), any(), any()) } returns anterior
        vm.prepararLote()
        vm.onEvent(PendenciasEvent.ConfirmarLote)
        val semAcao = ResultadoLote(ModoLote.AUSENCIA, emptyList(), 4, emptyList())
        coEvery { lote.registrarAusencia(any(), any(), any(), any()) } returns semAcao

        vm.prepararLote(ModoLote.AUSENCIA, "Atestado")
        vm.onEvent(PendenciasEvent.ConfirmarLote)

        val st = vm.uiState.value
        assertThat(st.ultimoLote).isEqualTo(anterior)
        assertThat(st.ultimoLoteEmpregoId).isEqualTo(7L)
        assertThat(st.lote).isNull()
    }

    @Test
    fun `lote parcial define o ultimo lote e o emprego do novo lote`() {
        val vm = criar()
        val parcial = ResultadoLote(
            ModoLote.JUSTIFICATIVA, listOf(ini), 0, emptyList(), recusados = 1, motivoRecusa = TextoAusencia.SOBREPOSICAO.texto()
        )
        coEvery { lote.justificar(any(), any(), any(), any()) } returns parcial

        vm.prepararLote()
        vm.onEvent(PendenciasEvent.ConfirmarLote)

        val st = vm.uiState.value
        assertThat(st.ultimoLote).isEqualTo(parcial)
        assertThat(st.ultimoLoteEmpregoId).isEqualTo(7L)
    }

    @Test
    fun `desfazer lote usa o emprego do lote e nao o emprego ativo atual`() {
        val vm = criar()
        val res = ResultadoLote(ModoLote.JUSTIFICATIVA, listOf(ini), 0, emptyList())
        coEvery { lote.justificar(any(), any(), any(), any()) } returns res
        vm.prepararLote()
        vm.onEvent(PendenciasEvent.ConfirmarLote)
        assertThat(vm.uiState.value.ultimoLoteEmpregoId).isEqualTo(7L)

        every { obterEmprego.observar() } returns flowOf(Emprego(id = 8, nome = "Outro"))
        coEvery { listar(8, any(), any()) } returns ResultadoPendencias(
            emptyList(), emptyList(), emptyList(), emptyList(), emptyList()
        )
        vm.onEvent(PendenciasEvent.Carregar)
        assertThat(vm.uiState.value.empregoId).isEqualTo(8L)
        vm.onEvent(PendenciasEvent.DesfazerLote)

        coVerify { lote.desfazer(7, res) }
        coVerify(exactly = 0) { lote.desfazer(8, any()) }
        assertThat(vm.uiState.value.ultimoLoteEmpregoId).isNull()
    }

    @Test
    fun `cancelamento ao carregar pendencias nao vira mensagem de erro`() {
        coEvery { sincronizar() } throws kotlin.coroutines.cancellation.CancellationException("cancelado")

        val vm = criar()

        assertThat(vm.uiState.value.mensagemErro).isNull()
    }

    @Test
    fun `desfazer sem ultimo lote nao faz nada`() {
        val vm = criar()

        vm.onEvent(PendenciasEvent.DesfazerLote)

        coVerify(exactly = 0) { lote.desfazer(any(), any()) }
        coVerify(exactly = 1) { listar(7, any(), any()) }
    }

    @Test
    fun `justificativa avulsa zera o ultimo lote`() {
        val vm = criar()
        val res = ResultadoLote(ModoLote.JUSTIFICATIVA, listOf(ini), 0, emptyList())
        coEvery { lote.justificar(any(), any(), any(), any()) } returns res

        vm.prepararLote()
        vm.onEvent(PendenciasEvent.ConfirmarLote)
        assertThat(vm.uiState.value.ultimoLote).isEqualTo(res)
        vm.onEvent(PendenciasEvent.ConfirmarJustificativa(data, "Atestado"))

        assertThat(vm.uiState.value.ultimoLote).isNull()
    }

    private fun lote(aplicados: Int, pulados: Int, recusados: Int = 0, motivo: TextoDominio? = null) = ResultadoLote(
        ModoLote.AUSENCIA, List(aplicados) { ini.plusDays(it.toLong()) }, pulados, emptyList(),
        recusados = recusados, motivoRecusa = motivo
    )

    @Test
    fun `texto do resultado do lote cobre todos os ramos`() {
        assertThat(textoResultadoLote(lote(0, 0), recursos, resolvedorDeTeste())).isEqualTo("Nenhum dia do período precisava de ação")
        assertThat(textoResultadoLote(lote(0, 3), recursos, resolvedorDeTeste())).isEqualTo("Nenhum dia do período precisava de ação")
        assertThat(textoResultadoLote(lote(2, 0), recursos, resolvedorDeTeste())).isEqualTo("2 dias resolvidos")
        assertThat(textoResultadoLote(lote(1, 1), recursos, resolvedorDeTeste()))
            .isEqualTo("1 dia resolvido; 1 dia do período não precisava de ação")
        assertThat(textoResultadoLote(lote(2, 3), recursos, resolvedorDeTeste()))
            .isEqualTo("2 dias resolvidos; 3 dias do período não precisavam de ação")
        assertThat(textoResultadoLote(lote(0, 0, 1, TextoAusencia.SOBREPOSICAO.texto()), recursos, resolvedorDeTeste()))
            .isEqualTo("1 dia não pôde receber a ausência: Já existe uma ausência registrada neste período")
        assertThat(textoResultadoLote(lote(2, 1, 2, TextoAusencia.SOBREPOSICAO.texto()), recursos, resolvedorDeTeste()))
            .isEqualTo("2 dias resolvidos; 2 dias não puderam receber a ausência: Já existe uma ausência registrada neste período; " +
                "1 dia do período não precisava de ação")
    }
}
