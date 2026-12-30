package br.com.tlmacedo.meuponto.core.texto.rotulos

import android.content.Context
import android.content.res.Resources
import androidx.annotation.StringRes
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.core.texto.ResolvedorTextos
import br.com.tlmacedo.meuponto.core.texto.tabelas.TabelaTextosAusencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoFolga
import br.com.tlmacedo.meuponto.domain.texto.TextoDominio
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.ferias.FeriasCountdown

/**
 * Rótulo do tipo de ausência, no idioma do app (C-88): o domínio não conhece `R`. Em português é igual à
 * descrição padrão gravada (`TipoAusencia.descricao`); para comparar com texto gravado use sempre a gravada.
 */
@StringRes
fun TipoAusencia.rotuloRes(): Int = when (this) {
    TipoAusencia.Folga -> R.string.dom_ausencia_tipo_folga
    TipoAusencia.Ferias -> R.string.dom_ausencia_tipo_ferias
    TipoAusencia.Feriado.Oficial -> R.string.dom_ausencia_tipo_feriado
    TipoAusencia.Feriado.DiaPonte -> R.string.dom_ausencia_tipo_dia_ponte
    TipoAusencia.Feriado.Facultativo -> R.string.dom_ausencia_tipo_facultativo
    TipoAusencia.Atestado -> R.string.dom_ausencia_tipo_atestado
    TipoAusencia.Declaracao -> R.string.dom_ausencia_tipo_declaracao
    TipoAusencia.Abono -> R.string.dom_ausencia_tipo_abono
    TipoAusencia.DayOff -> R.string.dom_ausencia_tipo_day_off
    TipoAusencia.Treinamento -> R.string.dom_ausencia_tipo_treinamento
    TipoAusencia.CompensacaoBanco -> R.string.dom_ausencia_tipo_compensacao_banco
    TipoAusencia.Falta.Justificada -> R.string.dom_ausencia_tipo_falta_justificada
    TipoAusencia.Falta.Injustificada -> R.string.dom_ausencia_tipo_falta_injustificada
}

/** Resumo do impacto do tipo no saldo ("✅ Abonado", "❌ Débito" ou "⏱️ Normal"). Só as telas leem. */
@StringRes
fun TipoAusencia.impactoResumidoRes(): Int = when {
    zeraJornada -> R.string.dom_ausencia_impacto_abonado
    descontaDoBanco -> R.string.dom_ausencia_impacto_debito
    else -> R.string.dom_ausencia_impacto_normal
}

/** Explicação do impacto do tipo na jornada e no banco. Só as telas leem. */
@StringRes
fun TipoAusencia.explicacaoImpactoRes(): Int = when (this) {
    TipoAusencia.Folga -> R.string.dom_ausencia_explicacao_folga
    TipoAusencia.Ferias -> R.string.dom_ausencia_explicacao_ferias
    is TipoAusencia.Feriado -> R.string.dom_ausencia_explicacao_feriado
    TipoAusencia.Atestado -> R.string.dom_ausencia_explicacao_atestado
    TipoAusencia.Declaracao -> R.string.dom_ausencia_explicacao_declaracao
    TipoAusencia.Abono -> R.string.dom_ausencia_explicacao_abono
    TipoAusencia.DayOff -> R.string.dom_ausencia_explicacao_day_off
    TipoAusencia.Treinamento -> R.string.dom_ausencia_explicacao_treinamento
    TipoAusencia.CompensacaoBanco -> R.string.dom_ausencia_explicacao_compensacao_banco
    TipoAusencia.Falta.Justificada -> R.string.dom_ausencia_explicacao_falta_justificada
    TipoAusencia.Falta.Injustificada -> R.string.dom_ausencia_explicacao_falta_injustificada
}

/** Exemplo de quando usar o tipo. Só as telas leem. */
@StringRes
fun TipoAusencia.exemploUsoRes(): Int = when (this) {
    TipoAusencia.Folga -> R.string.dom_ausencia_exemplo_folga
    TipoAusencia.Ferias -> R.string.dom_ausencia_exemplo_ferias
    TipoAusencia.Feriado.Oficial -> R.string.dom_ausencia_exemplo_feriado
    TipoAusencia.Feriado.DiaPonte -> R.string.dom_ausencia_exemplo_dia_ponte
    TipoAusencia.Feriado.Facultativo -> R.string.dom_ausencia_exemplo_facultativo
    TipoAusencia.Atestado -> R.string.dom_ausencia_exemplo_atestado
    TipoAusencia.Declaracao -> R.string.dom_ausencia_exemplo_declaracao
    TipoAusencia.Abono -> R.string.dom_ausencia_exemplo_abono
    TipoAusencia.DayOff -> R.string.dom_ausencia_exemplo_day_off
    TipoAusencia.Treinamento -> R.string.dom_ausencia_exemplo_treinamento
    TipoAusencia.CompensacaoBanco -> R.string.dom_ausencia_exemplo_compensacao_banco
    TipoAusencia.Falta.Justificada -> R.string.dom_ausencia_exemplo_falta_justificada
    TipoAusencia.Falta.Injustificada -> R.string.dom_ausencia_exemplo_falta_injustificada
}

/** Rótulo do campo de observação do formulário, conforme o tipo. Só as telas leem. */
@StringRes
fun TipoAusencia.rotuloObservacaoRes(): Int = when (this) {
    TipoAusencia.Folga,
    TipoAusencia.Ferias,
    is TipoAusencia.Feriado,
    TipoAusencia.Treinamento,
    TipoAusencia.CompensacaoBanco -> R.string.dom_ausencia_observacao_rotulo
    TipoAusencia.Atestado -> R.string.dom_ausencia_observacao_rotulo_atestado
    TipoAusencia.Declaracao -> R.string.dom_ausencia_observacao_rotulo_declaracao
    TipoAusencia.Abono -> R.string.dom_ausencia_observacao_rotulo_abono
    TipoAusencia.DayOff -> R.string.dom_ausencia_observacao_rotulo_day_off
    TipoAusencia.Falta.Justificada -> R.string.dom_ausencia_observacao_rotulo_falta_justificada
    TipoAusencia.Falta.Injustificada -> R.string.dom_ausencia_observacao_rotulo_falta_injustificada
}

/** Dica (exemplo) do campo de observação do formulário, conforme o tipo. Só as telas leem. */
@StringRes
fun TipoAusencia.dicaObservacaoRes(): Int = when (this) {
    TipoAusencia.Folga -> R.string.dom_ausencia_observacao_dica_folga
    TipoAusencia.Ferias -> R.string.dom_ausencia_observacao_dica_ferias
    is TipoAusencia.Feriado -> R.string.dom_ausencia_observacao_dica_feriado
    TipoAusencia.Atestado -> R.string.dom_ausencia_observacao_dica_atestado
    TipoAusencia.Declaracao -> R.string.dom_ausencia_observacao_dica_declaracao
    TipoAusencia.Abono -> R.string.dom_ausencia_observacao_dica_abono
    TipoAusencia.DayOff -> R.string.dom_ausencia_observacao_dica_day_off
    TipoAusencia.Treinamento -> R.string.dom_ausencia_observacao_dica_treinamento
    TipoAusencia.CompensacaoBanco -> R.string.dom_ausencia_observacao_dica_compensacao_banco
    TipoAusencia.Falta.Justificada -> R.string.dom_ausencia_observacao_dica_falta_justificada
    TipoAusencia.Falta.Injustificada -> R.string.dom_ausencia_observacao_dica_falta_injustificada
}

/** Rótulo do subtipo de folga, no idioma do app (C-88). */
@StringRes
fun TipoFolga.rotuloRes(): Int = when (this) {
    TipoFolga.DAY_OFF -> R.string.dom_ausencia_folga_day_off
    TipoFolga.COMPENSACAO -> R.string.dom_ausencia_folga_compensacao
}

/** Nome curto do subtipo de folga, para compor "Folga (…)" na tela. */
@StringRes
fun TipoFolga.rotuloCurtoRes(): Int = when (this) {
    TipoFolga.DAY_OFF -> R.string.dom_ausencia_folga_day_off
    TipoFolga.COMPENSACAO -> R.string.dom_ausencia_folga_compensacao_curta
}

/** Explicação do subtipo de folga. Só as telas leem. */
@StringRes
fun TipoFolga.explicacaoRes(): Int = when (this) {
    TipoFolga.DAY_OFF -> R.string.dom_ausencia_folga_explicacao_day_off
    TipoFolga.COMPENSACAO -> R.string.dom_ausencia_folga_explicacao_compensacao
}

/**
 * Tipo da ausência como a tela mostra, no idioma do app: o rótulo do tipo ou, na folga com subtipo,
 * "Folga (Day-off)". É a versão de tela de `Ausencia.tipoDescricaoCompleta`, que fica em português fixo só
 * para comparar com o texto gravado.
 */
fun Ausencia.rotuloTipoCompleto(res: Resources): String {
    val subtipo = tipoFolga
    return if (tipo == TipoAusencia.Folga && subtipo != null) {
        res.getString(R.string.dom_ausencia_folga_com_subtipo, res.getString(subtipo.rotuloCurtoRes()))
    } else {
        res.getString(tipo.rotuloRes())
    }
}

/**
 * Textos do contador de férias, já como frase, para a Home e o widget, que só têm o [Context] (C-88).
 *
 * Todo texto do contador nasce em `selecionarProximaFeriasCountdown` com chave de `TextoAusencia`, por isso
 * basta a tabela das frases de ausência: a tela não depende de injeção e as capturas montam o composable direto.
 */
private fun TextoDominio.fraseDeAusencia(context: Context): String =
    ResolvedorTextos(context, setOf(TabelaTextosAusencia)).de(this)

/** Título do contador: "Férias começam amanhã" ou "Férias em N dias". */
fun FeriasCountdown.tituloTexto(context: Context): String = titulo.fraseDeAusencia(context)

/** Período das férias do contador: "início até fim". */
fun FeriasCountdown.periodoTexto(context: Context): String = periodo.fraseDeAusencia(context)

/** Período aquisitivo do contador: o texto gravado na ausência, como está; sem ele, "PA início a fim". */
fun FeriasCountdown.detalheTexto(context: Context): String? =
    periodoAquisitivoGravado ?: periodoAquisitivoCalculado?.fraseDeAusencia(context)
