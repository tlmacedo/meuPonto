package br.com.tlmacedo.meuponto.domain.usecase.importacao

import br.com.tlmacedo.meuponto.domain.model.importacao.DecisaoPendenciaPontoFacil
import br.com.tlmacedo.meuponto.domain.model.importacao.DiaImportacaoAssistidaPontoFacil
import br.com.tlmacedo.meuponto.domain.model.importacao.EstrategiaConflitoPonto
import br.com.tlmacedo.meuponto.domain.model.importacao.EventoEspecialPF
import br.com.tlmacedo.meuponto.domain.model.importacao.PontoFacilBatida
import br.com.tlmacedo.meuponto.domain.model.importacao.PontoFacilDia
import br.com.tlmacedo.meuponto.domain.model.importacao.StatusDiaImportacaoAssistida
import br.com.tlmacedo.meuponto.domain.model.importacao.TipoPendenciaImportacaoAssistida
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class ImportacaoAssistidaPontoFacilUseCasesTest {

    @Test
    fun `construirDia cria dia pronto automatico quando nao ha pendencias`() {
        val dia = PontoFacilDia(
            data = LocalDate.of(2026, 3, 24),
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
            data = LocalDate.of(2026, 3, 25),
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
    fun `aplicar decisao de ajuste manual como saldo cria evento previsto`() {
        val base = diaComPendenciaAjusteManual()

        val resolvido = ImportacaoAssistidaPontoFacilEngine.aplicarDecisao(
            dia = base,
            decisao = DecisaoPendenciaPontoFacil.ConverterAjusteManualEmSaldoBanco(
                pendenciaId = base.pendencias.first().id,
                data = base.data,
                minutos = 120,
                inferenciaAutomatica = true,
                observacao = "Crédito de 2h",
            ),
            estrategia = EstrategiaConflitoPonto.MANTER_ADICIONANDO,
        )

        assertThat(resolvido.temPendenciaAberta).isFalse()
        assertThat(resolvido.previa.eventosBancoParaCriar).hasSize(1)
        assertThat(resolvido.previa.eventosBancoParaCriar.first().deltaMinutos).isEqualTo(120)
    }

    @Test
    fun `inferir sinal saldo reconhece debito e credito`() {
        assertThat(ImportacaoAssistidaPontoFacilEngine.inferirSinalSaldo("Crédito banco 02:00")).isEqualTo(
            1
        )
        assertThat(ImportacaoAssistidaPontoFacilEngine.inferirSinalSaldo("Débito atraso 01:00")).isEqualTo(
            -1
        )
        assertThat(ImportacaoAssistidaPontoFacilEngine.inferirSinalSaldo("Ajuste manual 01:00")).isNull()
    }

    private fun diaComPendenciaAjusteManual(): DiaImportacaoAssistidaPontoFacil {
        val dia = PontoFacilDia(
            data = LocalDate.of(2026, 3, 26),
            batidas = emptyList(),
            eventoEspecial = EventoEspecialPF.AjusteManual("Crédito banco 02:00", 120),
        )

        return ImportacaoAssistidaPontoFacilEngine.construirDia(
            dia = dia,
            pontosExistentes = emptyList(),
            ausenciasExistentes = emptyList(),
            estrategia = EstrategiaConflitoPonto.MANTER_ADICIONANDO,
        )
    }

    private fun batida(hora: String, isEntrada: Boolean): PontoFacilBatida =
        PontoFacilBatida(
            hora = LocalTime.parse(hora),
            nsr = hora,
            latitude = null,
            longitude = null,
            isEntrada = isEntrada,
        )
}
