package br.com.tlmacedo.meuponto.presentation.screen.ausencias.form

import com.google.common.truth.Truth.assertThat
import org.junit.Test

/**
 * Testes dos textos usados na seção de Período Aquisitivo e nos botões de data.
 *
 * Estes testes protegem o CHM-20260522-96DA697D contra regressões de layout:
 * datas não devem virar texto vertical, botões não devem receber texto com
 * espaços desnecessários e o seletor de ciclo deve exibir uma versão compacta
 * quando o ciclo vier acompanhado de status como "utilizado".
 */
class PeriodoAquisitivoNoBancoUiTextTest {

    @Test
    fun montarPeriodoAquisitivoNoBancoUiText_deveSepararInicioSeparadorEFim() {
        val resultado = montarPeriodoAquisitivoNoBancoUiText(
            dataInicioFormatada = "24/03/2025",
            dataFimFormatada = "23/03/2026"
        )

        assertThat(resultado.dataInicio).isEqualTo("24/03/2025")
        assertThat(resultado.separador).isEqualTo("até")
        assertThat(resultado.dataFim).isEqualTo("23/03/2026")
    }

    @Test
    fun montarPeriodoAquisitivoNoBancoUiText_deveRemoverEspacosExternos() {
        val resultado = montarPeriodoAquisitivoNoBancoUiText(
            dataInicioFormatada = " 24/03/2025 ",
            dataFimFormatada = " 23/03/2026 "
        )

        assertThat(resultado.dataInicio).isEqualTo("24/03/2025")
        assertThat(resultado.dataFim).isEqualTo("23/03/2026")
    }

    @Test
    fun montarPeriodoAquisitivoNoBancoUiText_deveEvitarSeparadorHorizontalComHifen() {
        val resultado = montarPeriodoAquisitivoNoBancoUiText(
            dataInicioFormatada = "24/03/2025",
            dataFimFormatada = "23/03/2026"
        )

        assertThat(resultado.separador).isNotEqualTo("-")
        assertThat(resultado.separador).isEqualTo("até")
    }

    @Test
    fun montarTextoCompactoBotaoDataHora_devePreservarDataCompleta() {
        val resultado = montarTextoCompactoBotaoDataHora("24/05/2026")

        assertThat(resultado).isEqualTo("24/05/2026")
    }

    @Test
    fun montarTextoCompactoBotaoDataHora_deveRemoverEspacosExternos() {
        val resultado = montarTextoCompactoBotaoDataHora(" 24/05/2026 ")

        assertThat(resultado).isEqualTo("24/05/2026")
    }

    @Test
    fun montarTextoCompactoCicloPeriodoAquisitivo_deveExibirApenasPeriodoQuandoHouverStatus() {
        val resultado = montarTextoCompactoCicloPeriodoAquisitivo("2021/2022 utilizado")

        assertThat(resultado).isEqualTo("2021/2022")
    }

    @Test
    fun montarTextoCompactoCicloPeriodoAquisitivo_devePreservarTextoQuandoNaoHouverPeriodo() {
        val resultado = montarTextoCompactoCicloPeriodoAquisitivo("Ciclo personalizado")

        assertThat(resultado).isEqualTo("Ciclo personalizado")
    }

    @Test
    fun montarTextoCompactoCicloPeriodoAquisitivo_deveRemoverEspacosExternos() {
        val resultado = montarTextoCompactoCicloPeriodoAquisitivo(" 2024/2025 disponível ")

        assertThat(resultado).isEqualTo("2024/2025")
    }
}
