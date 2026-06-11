package br.com.tlmacedo.meuponto.presentation.screen.settings.backup.importacao

import br.com.tlmacedo.meuponto.domain.model.importacao.DecisaoPendenciaPontoFacil
import br.com.tlmacedo.meuponto.domain.model.importacao.DiaImportacaoAssistidaPontoFacil
import br.com.tlmacedo.meuponto.domain.model.importacao.PendenciaImportacaoAssistidaPontoFacil
import br.com.tlmacedo.meuponto.domain.model.importacao.StatusDiaImportacaoAssistida
import br.com.tlmacedo.meuponto.domain.model.importacao.TipoPendenciaImportacaoAssistida
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class ImportarPontoFacilScreenHelpersTest {

    @Test
    fun `sugerir aba usa decisao existente quando houver`() {
        val pendencia = pendencia(
            tipo = TipoPendenciaImportacaoAssistida.AJUSTE_MANUAL,
            decisao = DecisaoPendenciaPontoFacil.ConverterAjusteManualEmSaldoBanco(
                pendenciaId = "p-1",
                data = LocalDate.of(2026, 6, 10),
                minutos = 90,
                inferenciaAutomatica = true,
                observacao = "Credito",
            ),
        )

        val aba = sugerirAbaInicialResolucao(pendencia)

        assertThat(aba).isEqualTo(ResolucaoAba.SALDO)
    }

    @Test
    fun `sugerir aba prioriza ausencia quando ajuste manual tem duracao sugerida`() {
        val pendencia = pendencia(
            tipo = TipoPendenciaImportacaoAssistida.AJUSTE_MANUAL,
            descricao = "Ajuste manual 02:00",
            duracaoSugeridaMinutos = 120,
        )

        val aba = sugerirAbaInicialResolucao(pendencia)

        assertThat(aba).isEqualTo(ResolucaoAba.AUSENCIA)
    }

    @Test
    fun `sugerir aba usa saldo quando houver inferencia e nao houver duracao`() {
        val pendencia = pendencia(
            tipo = TipoPendenciaImportacaoAssistida.AJUSTE_MANUAL,
            descricao = "Credito banco 01:30",
            detalheOriginal = "Credito banco 01:30",
            duracaoSugeridaMinutos = null,
        )

        val aba = sugerirAbaInicialResolucao(pendencia)

        assertThat(aba).isEqualTo(ResolucaoAba.SALDO)
    }

    @Test
    fun `resolver saldo inicial usa valor salvo na decisao`() {
        val pendencia = pendencia(
            tipo = TipoPendenciaImportacaoAssistida.AJUSTE_MANUAL,
            decisao = DecisaoPendenciaPontoFacil.ConverterAjusteManualEmSaldoBanco(
                pendenciaId = "p-1",
                data = LocalDate.of(2026, 6, 10),
                minutos = -45,
                inferenciaAutomatica = false,
                observacao = "Debito",
            ),
        )

        val saldo = resolverSaldoInicial(pendencia)

        assertThat(saldo).isEqualTo(-45)
    }

    @Test
    fun `requer confirmacao para manter app somente quando ha dados a descartar`() {
        val diaComBatidas = DiaImportacaoAssistidaPontoFacil(
            data = LocalDate.of(2026, 6, 10),
            batidasArquivo = listOf(LocalTime.of(8, 0), LocalTime.of(12, 0)),
            eventosArquivo = emptyList(),
            status = StatusDiaImportacaoAssistida.COM_PENDENCIA,
        )
        val diaSemBatidas = diaComBatidas.copy(batidasArquivo = emptyList())

        assertThat(requerConfirmacaoAcao(ResolucaoAba.MANTER_APP, diaComBatidas)).isTrue()
        assertThat(requerConfirmacaoAcao(ResolucaoAba.MANTER_APP, diaSemBatidas)).isFalse()
    }

    @Test
    fun `requer confirmacao para remover ultima batida`() {
        assertThat(requerConfirmacaoAcao(ResolucaoAba.REMOVER_ULTIMA, null)).isTrue()
    }

    private fun pendencia(
        tipo: TipoPendenciaImportacaoAssistida,
        descricao: String = "Pendencia",
        detalheOriginal: String? = descricao,
        duracaoSugeridaMinutos: Long? = null,
        decisao: DecisaoPendenciaPontoFacil? = null,
    ): PendenciaImportacaoAssistidaPontoFacil =
        PendenciaImportacaoAssistidaPontoFacil(
            id = "p-1",
            data = LocalDate.of(2026, 6, 10),
            tipo = tipo,
            descricao = descricao,
            detalheOriginal = detalheOriginal,
            duracaoSugeridaMinutos = duracaoSugeridaMinutos,
            decisao = decisao,
        )
}
