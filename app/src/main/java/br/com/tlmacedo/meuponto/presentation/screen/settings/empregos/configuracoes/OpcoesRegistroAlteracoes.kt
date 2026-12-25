package br.com.tlmacedo.meuponto.presentation.screen.settings.empregos.configuracoes

import android.content.res.Resources
import br.com.tlmacedo.meuponto.domain.model.TipoNsr
import br.com.tlmacedo.meuponto.R

/*
 * Alterações não salvas das Opções de registro (padrão de salvar, C-92): quais campos mudaram em relação ao valor
 * salvo, quantas alterações há por grupo e no total, o valor anterior e o descartar. Cada campo conta UMA alteração,
 * mas só enquanto está visível: um subcampo escondido porque o interruptor-mãe foi desligado não conta (o desligar
 * da mãe já conta), embora o valor dele também seja gravado, como sempre foi.
 */

/** Campos da tela, cada um com o grupo a que pertence. */
enum class CampoOpcao(val secao: SecaoOpcoes) {
    NSR_HABILITAR(SecaoOpcoes.NSR),
    NSR_OBRIGATORIO(SecaoOpcoes.NSR),
    NSR_TIPO(SecaoOpcoes.NSR),
    LOC_HABILITAR(SecaoOpcoes.LOCALIZACAO),
    LOC_OBRIGATORIA(SecaoOpcoes.LOCALIZACAO),
    LOC_AUTOMATICA(SecaoOpcoes.LOCALIZACAO),
    LOC_DETALHES(SecaoOpcoes.LOCALIZACAO),
    FOTO_HABILITAR(SecaoOpcoes.FOTO),
    FOTO_OBRIGATORIA(SecaoOpcoes.FOTO),
    FOTO_VALIDAR(SecaoOpcoes.FOTO),
    COM_HABILITAR(SecaoOpcoes.COMENTARIOS),
    COM_OBRIGATORIO_HORA_EXTRA(SecaoOpcoes.COMENTARIOS),
    COM_TOLERANCIA(SecaoOpcoes.COMENTARIOS),
    EXIB_TURNO(SecaoOpcoes.EXIBICAO),
    EXIB_INTERVALO(SecaoOpcoes.EXIBICAO),
}

/** O campo está na tela? Os subcampos só aparecem com o interruptor-mãe ligado. */
fun OpcoesRegistroValores.visivel(campo: CampoOpcao): Boolean = when (campo) {
    CampoOpcao.NSR_OBRIGATORIO, CampoOpcao.NSR_TIPO -> habilitarNsr
    CampoOpcao.LOC_OBRIGATORIA, CampoOpcao.LOC_AUTOMATICA, CampoOpcao.LOC_DETALHES -> habilitarLocalizacao
    CampoOpcao.FOTO_OBRIGATORIA, CampoOpcao.FOTO_VALIDAR -> fotoHabilitada
    CampoOpcao.COM_OBRIGATORIO_HORA_EXTRA -> comentarioHabilitado
    CampoOpcao.COM_TOLERANCIA -> comentarioHabilitado && comentarioObrigatorioHoraExtra
    else -> true
}

private fun OpcoesRegistroValores.de(campo: CampoOpcao): Any = when (campo) {
    CampoOpcao.NSR_HABILITAR -> habilitarNsr
    CampoOpcao.NSR_OBRIGATORIO -> nsrObrigatorio
    CampoOpcao.NSR_TIPO -> tipoNsr
    CampoOpcao.LOC_HABILITAR -> habilitarLocalizacao
    CampoOpcao.LOC_OBRIGATORIA -> localizacaoObrigatoria
    CampoOpcao.LOC_AUTOMATICA -> localizacaoAutomatica
    CampoOpcao.LOC_DETALHES -> exibirLocalizacaoDetalhes
    CampoOpcao.FOTO_HABILITAR -> fotoHabilitada
    CampoOpcao.FOTO_OBRIGATORIA -> fotoObrigatoria
    CampoOpcao.FOTO_VALIDAR -> fotoValidarComprovante
    CampoOpcao.COM_HABILITAR -> comentarioHabilitado
    CampoOpcao.COM_OBRIGATORIO_HORA_EXTRA -> comentarioObrigatorioHoraExtra
    CampoOpcao.COM_TOLERANCIA -> limiteHoraExtraSemComentario
    CampoOpcao.EXIB_TURNO -> exibirDuracaoTurno
    CampoOpcao.EXIB_INTERVALO -> exibirDuracaoIntervalo
}

/** Verdadeiro se o [campo] está visível e difere do valor salvo. */
fun OpcoesRegistroUiState.alterado(campo: CampoOpcao): Boolean =
    valores.visivel(campo) && valores.de(campo) != salvo.de(campo)

/** Total de alterações não salvas da tela. */
val OpcoesRegistroUiState.totalAlteracoes: Int get() = CampoOpcao.entries.count { alterado(it) }

/** Alterações não salvas de um grupo (aparece no cabeçalho do cartão, aberto ou fechado). */
fun OpcoesRegistroUiState.alteracoesDa(secao: SecaoOpcoes): Int =
    CampoOpcao.entries.count { it.secao == secao && alterado(it) }

/** Valor SALVO do [campo] como a tela o exibe ("antes X"); nulo se não foi alterado. */
fun OpcoesRegistroUiState.valorAnterior(resources: Resources, campo: CampoOpcao): String? {
    if (!alterado(campo)) return null
    return when (val anterior = salvo.de(campo)) {
        is Boolean -> resources.getString(if (anterior) R.string.config_ligado_minusculo else R.string.config_desligado_minusculo)
        is TipoNsr -> rotuloTipoNsr(resources, anterior)
        is Int -> if (anterior == 0) resources.getString(R.string.config_0_min) else resources.getString(R.string.config_min, anterior)
        else -> anterior.toString()
    }
}

fun rotuloTipoNsr(resources: Resources, tipo: TipoNsr): String = when (tipo) {
    TipoNsr.NUMERICO -> resources.getString(R.string.config_numerico)
    TipoNsr.ALFANUMERICO -> resources.getString(R.string.config_alfanumerico)
}

/** Descartar: volta os valores ao salvo. Não mexe nos grupos abertos nem no resumo do local. */
fun OpcoesRegistroUiState.descartado(): OpcoesRegistroUiState = copy(valores = salvo)

/** Resumo do grupo fechado: "N de M ativas" (quantos interruptores do grupo estão ligados). */
fun OpcoesRegistroValores.resumo(resources: Resources, secao: SecaoOpcoes): String {
    val chaves = when (secao) {
        SecaoOpcoes.NSR -> listOf(habilitarNsr, nsrObrigatorio)
        SecaoOpcoes.LOCALIZACAO ->
            listOf(habilitarLocalizacao, localizacaoObrigatoria, localizacaoAutomatica, exibirLocalizacaoDetalhes)
        SecaoOpcoes.FOTO -> listOf(fotoHabilitada, fotoObrigatoria, fotoValidarComprovante)
        SecaoOpcoes.COMENTARIOS -> listOf(comentarioHabilitado, comentarioObrigatorioHoraExtra)
        SecaoOpcoes.EXIBICAO -> listOf(exibirDuracaoTurno, exibirDuracaoIntervalo)
    }
    return resources.getString(R.string.config_de_ativas, chaves.count { it }, chaves.size)
}
