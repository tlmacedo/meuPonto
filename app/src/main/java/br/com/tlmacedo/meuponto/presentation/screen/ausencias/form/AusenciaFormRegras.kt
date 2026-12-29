package br.com.tlmacedo.meuponto.presentation.screen.ausencias.form

import android.content.res.Resources
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.core.texto.ResolvedorTextos
import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ferias.IntervaloFerias
import br.com.tlmacedo.meuponto.domain.usecase.ferias.CicloComSaldo
import br.com.tlmacedo.meuponto.domain.usecase.ferias.RegrasFerias
import br.com.tlmacedo.meuponto.domain.usecase.ferias.ResultadoRegistroFerias
import br.com.tlmacedo.meuponto.presentation.screen.ausencias.list.AusenciaFormUiState
import java.time.format.DateTimeFormatter
import br.com.tlmacedo.meuponto.presentation.util.formaPlural

// Regras puras do formulário de ausência, fora do ViewModel (ele está sob a catraca de tamanho).

/** Fracionamento (art. 134) do período do formulário junto das OUTRAS férias do ciclo, com direito e venda do ciclo. */
internal fun validarFracionamentoNoCiclo(textos: ResolvedorTextos, res: Resources, state: AusenciaFormUiState, ciclo: CicloComSaldo): String? {
    val outras = ciclo.ferias.filter { it.id != state.id }
    return validarIntervalos(textos, res, state, outras, ciclo.saldo.diasDeDireito, ciclo.ciclo.diasVendidos)
}

internal fun validarIntervalos(
    textos: ResolvedorTextos, res: Resources, state: AusenciaFormUiState, outras: List<Ausencia>, direito: Int, vendidos: Int
): String? {
    val intervalos = outras.map { IntervaloFerias(it.dataInicio, it.dataFim) } +
        IntervaloFerias(state.dataInicio, state.dataFimCalculada)
    val validacao = RegrasFerias.validarFracionamento(intervalos, direito, vendidos)
    return if (validacao.bloqueia) validacao.texto?.let(textos::de) ?: res.getString(R.string.ausencia_periodo_ferias_invalido) else null
}

/** Frase do registro de férias que não gravou (recusa da regra ou erro); nulo nos demais resultados. */
internal fun ResultadoRegistroFerias.mensagemDeErro(textos: ResolvedorTextos, res: Resources): String? = when (this) {
    is ResultadoRegistroFerias.Recusado -> validacao.texto?.let(textos::de) ?: res.getString(R.string.ausencia_falha_registro)
    is ResultadoRegistroFerias.Erro -> textos.de(texto)
    // A criação da ausência ainda devolve a frase pronta (C-88, PR 16).
    is ResultadoRegistroFerias.ErroDaAusencia -> mensagem
    is ResultadoRegistroFerias.Sucesso, is ResultadoRegistroFerias.ConfirmarInicioProximoDescanso -> null
}

/** Mesmo critério do AtualizarAusenciaUseCase: trocar só observação/foto não revalida as regras. */
internal fun mudouAlgoRelevanteParaFerias(antes: Ausencia?, depois: Ausencia): Boolean =
    antes == null || antes.dataInicio != depois.dataInicio || antes.dataFim != depois.dataFim ||
        antes.tipo != depois.tipo ||
        antes.dataInicioPeriodoAquisitivo != depois.dataInicioPeriodoAquisitivo ||
        antes.dataFimPeriodoAquisitivo != depois.dataFimPeriodoAquisitivo

private val formatoDataCiclo: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")

/** Rótulo do seletor de ciclos: "Ciclo N · {início} a {fim} · restam X dias" (datas do período aquisitivo). */
internal fun rotuloCicloFerias(res: Resources, ciclo: CicloComSaldo): String {
    val restante = ciclo.saldo.restante
    return res.getString(
        R.string.ausencia_rotulo_ciclo,
        ciclo.ciclo.numero,
        ciclo.ciclo.inicioAquisitivo.format(formatoDataCiclo),
        ciclo.ciclo.fimAquisitivo.format(formatoDataCiclo),
        res.getQuantityString(R.plurals.ausencia_dias, formaPlural(restante), restante)
    )
}
