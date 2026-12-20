package br.com.tlmacedo.meuponto.presentation.screen.settings.empregos.configuracoes

import br.com.tlmacedo.meuponto.domain.model.ConfiguracaoEmprego
import br.com.tlmacedo.meuponto.domain.model.TipoNsr

/**
 * Valores editáveis das Opções de registro (os 15 campos que a tela grava). O estado guarda o valor atual e o
 * valor SALVO ([OpcoesRegistroUiState.salvo]); a diferença entre os dois é o que a barra de salvar conta (C-92).
 * Os padrões são os mesmos que a tela usava quando o emprego ainda não tinha configuração.
 */
data class OpcoesRegistroValores(
    val habilitarNsr: Boolean = false,
    val tipoNsr: TipoNsr = TipoNsr.NUMERICO,
    val nsrObrigatorio: Boolean = false,
    val habilitarLocalizacao: Boolean = false,
    val localizacaoAutomatica: Boolean = false,
    val exibirLocalizacaoDetalhes: Boolean = false,
    val localizacaoObrigatoria: Boolean = false,
    val fotoHabilitada: Boolean = false,
    val fotoObrigatoria: Boolean = false,
    val fotoValidarComprovante: Boolean = false,
    val comentarioHabilitado: Boolean = false,
    val comentarioObrigatorioHoraExtra: Boolean = false,
    val limiteHoraExtraSemComentario: Int = 0,
    val exibirDuracaoTurno: Boolean = true,
    val exibirDuracaoIntervalo: Boolean = true,
)

/** Os valores editáveis lidos de uma configuração gravada (sem configuração, os padrões da tela). */
fun ConfiguracaoEmprego?.paraValores(): OpcoesRegistroValores = if (this == null) OpcoesRegistroValores() else
    OpcoesRegistroValores(
        habilitarNsr = habilitarNsr,
        tipoNsr = tipoNsr,
        nsrObrigatorio = nsrObrigatorio,
        habilitarLocalizacao = habilitarLocalizacao,
        localizacaoAutomatica = localizacaoAutomatica,
        exibirLocalizacaoDetalhes = exibirLocalizacaoDetalhes,
        localizacaoObrigatoria = localizacaoObrigatoria,
        fotoHabilitada = fotoHabilitada,
        fotoObrigatoria = fotoObrigatoria,
        fotoValidarComprovante = fotoValidarComprovante,
        comentarioHabilitado = comentarioHabilitado,
        comentarioObrigatorioHoraExtra = comentarioObrigatorioHoraExtra,
        limiteHoraExtraSemComentario = limiteHoraExtraSemComentario,
        exibirDuracaoTurno = exibirDuracaoTurno,
        exibirDuracaoIntervalo = exibirDuracaoIntervalo,
    )

/** Copia só os campos EDITÁVIS sobre a configuração gravada; latitude, longitude e raio nunca são tocados aqui. */
fun ConfiguracaoEmprego.comValores(v: OpcoesRegistroValores): ConfiguracaoEmprego = copy(
    habilitarNsr = v.habilitarNsr,
    tipoNsr = v.tipoNsr,
    nsrObrigatorio = v.nsrObrigatorio,
    habilitarLocalizacao = v.habilitarLocalizacao,
    localizacaoAutomatica = v.localizacaoAutomatica,
    exibirLocalizacaoDetalhes = v.exibirLocalizacaoDetalhes,
    localizacaoObrigatoria = v.localizacaoObrigatoria,
    fotoHabilitada = v.fotoHabilitada,
    fotoObrigatoria = v.fotoObrigatoria,
    fotoValidarComprovante = v.fotoValidarComprovante,
    comentarioHabilitado = v.comentarioHabilitado,
    comentarioObrigatorioHoraExtra = v.comentarioObrigatorioHoraExtra,
    limiteHoraExtraSemComentario = v.limiteHoraExtraSemComentario,
    exibirDuracaoTurno = v.exibirDuracaoTurno,
    exibirDuracaoIntervalo = v.exibirDuracaoIntervalo,
)

/**
 * Traz para os valores atuais uma mudança feita FORA desta tela (ex.: "Local de trabalho" liga a localização ao
 * confirmar): campo que o usuário não mexeu ([antigoSalvo] igual ao atual) segue o [novoSalvo]; campo que ele já
 * mexeu fica como está, para não perder a edição pendente.
 */
fun OpcoesRegistroValores.mesclar(antigoSalvo: OpcoesRegistroValores, novoSalvo: OpcoesRegistroValores) =
    OpcoesRegistroValores(
        habilitarNsr = segue(habilitarNsr, antigoSalvo.habilitarNsr, novoSalvo.habilitarNsr),
        tipoNsr = segue(tipoNsr, antigoSalvo.tipoNsr, novoSalvo.tipoNsr),
        nsrObrigatorio = segue(nsrObrigatorio, antigoSalvo.nsrObrigatorio, novoSalvo.nsrObrigatorio),
        habilitarLocalizacao = segue(habilitarLocalizacao, antigoSalvo.habilitarLocalizacao, novoSalvo.habilitarLocalizacao),
        localizacaoAutomatica = segue(localizacaoAutomatica, antigoSalvo.localizacaoAutomatica, novoSalvo.localizacaoAutomatica),
        exibirLocalizacaoDetalhes = segue(exibirLocalizacaoDetalhes, antigoSalvo.exibirLocalizacaoDetalhes, novoSalvo.exibirLocalizacaoDetalhes),
        localizacaoObrigatoria = segue(localizacaoObrigatoria, antigoSalvo.localizacaoObrigatoria, novoSalvo.localizacaoObrigatoria),
        fotoHabilitada = segue(fotoHabilitada, antigoSalvo.fotoHabilitada, novoSalvo.fotoHabilitada),
        fotoObrigatoria = segue(fotoObrigatoria, antigoSalvo.fotoObrigatoria, novoSalvo.fotoObrigatoria),
        fotoValidarComprovante = segue(fotoValidarComprovante, antigoSalvo.fotoValidarComprovante, novoSalvo.fotoValidarComprovante),
        comentarioHabilitado = segue(comentarioHabilitado, antigoSalvo.comentarioHabilitado, novoSalvo.comentarioHabilitado),
        comentarioObrigatorioHoraExtra = segue(comentarioObrigatorioHoraExtra, antigoSalvo.comentarioObrigatorioHoraExtra, novoSalvo.comentarioObrigatorioHoraExtra),
        limiteHoraExtraSemComentario = segue(limiteHoraExtraSemComentario, antigoSalvo.limiteHoraExtraSemComentario, novoSalvo.limiteHoraExtraSemComentario),
        exibirDuracaoTurno = segue(exibirDuracaoTurno, antigoSalvo.exibirDuracaoTurno, novoSalvo.exibirDuracaoTurno),
        exibirDuracaoIntervalo = segue(exibirDuracaoIntervalo, antigoSalvo.exibirDuracaoIntervalo, novoSalvo.exibirDuracaoIntervalo),
    )

private fun <T> segue(atual: T, antigoSalvo: T, novoSalvo: T): T = if (atual == antigoSalvo) novoSalvo else atual

/** Os grupos (cartões) da tela, na ordem em que aparecem; a ordem é a mesma dos alvos da busca das Configurações. */
enum class SecaoOpcoes { NSR, LOCALIZACAO, FOTO, COMENTARIOS, EXIBICAO }

/** Maior tolerância de hora extra sem justificativa: o mesmo teto do controle deslizante que existia antes. */
const val LIMITE_MAXIMO_TOLERANCIA_MINUTOS = 120

data class OpcoesRegistroUiState(
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val nomeEmprego: String = "",
    val apelidoEmprego: String? = null,
    val logoEmprego: String? = null,
    /** Valores na tela (com as edições pendentes). */
    val valores: OpcoesRegistroValores = OpcoesRegistroValores(),
    /** Valores gravados: o que o descartar restaura e contra o que a contagem compara. */
    val salvo: OpcoesRegistroValores = OpcoesRegistroValores(),
    /** Local de trabalho (editado na própria tela de mapa, que grava na hora; aqui só aparece no resumo). */
    val latitude: Double? = null,
    val longitude: Double? = null,
    val raioGeofencing: Int = 200,
    val secoesAbertas: Set<SecaoOpcoes> = emptySet(),
) {
    val localDefinido: Boolean get() = latitude != null && longitude != null
}

sealed interface OpcoesRegistroAction {
    data class AlterarHabilitarNsr(val habilitar: Boolean) : OpcoesRegistroAction
    data class AlterarTipoNsr(val tipo: TipoNsr) : OpcoesRegistroAction
    data class AlterarNsrObrigatorio(val obrigatorio: Boolean) : OpcoesRegistroAction
    data class AlterarHabilitarLocalizacao(val habilitar: Boolean) : OpcoesRegistroAction
    data class AlterarLocalizacaoObrigatoria(val obrigatoria: Boolean) : OpcoesRegistroAction
    data class AlterarLocalizacaoAutomatica(val automatica: Boolean) : OpcoesRegistroAction
    data class AlterarExibirLocalizacaoDetalhes(val exibir: Boolean) : OpcoesRegistroAction
    data class AlterarFotoHabilitada(val habilitada: Boolean) : OpcoesRegistroAction
    data class AlterarFotoObrigatoria(val obrigatoria: Boolean) : OpcoesRegistroAction
    data class AlterarFotoValidarComprovante(val validar: Boolean) : OpcoesRegistroAction
    data class AlterarComentarioHabilitado(val habilitado: Boolean) : OpcoesRegistroAction
    data class AlterarComentarioObrigatorioHoraExtra(val obrigatorio: Boolean) : OpcoesRegistroAction
    data class AlterarLimiteHoraExtraSemComentario(val limite: Int) : OpcoesRegistroAction
    data class AlterarExibirDuracaoTurno(val exibir: Boolean) : OpcoesRegistroAction
    data class AlterarExibirDuracaoIntervalo(val exibir: Boolean) : OpcoesRegistroAction
    data class AlternarSecao(val secao: SecaoOpcoes) : OpcoesRegistroAction
    data class AbrirSecao(val secao: SecaoOpcoes) : OpcoesRegistroAction
    data object Salvar : OpcoesRegistroAction
    data object SalvarESair : OpcoesRegistroAction
    data object Descartar : OpcoesRegistroAction
    data object Voltar : OpcoesRegistroAction
    data object ConfigurarLocalizacao : OpcoesRegistroAction
}

sealed interface OpcoesRegistroEvent {
    data class SalvoComSucesso(val mensagem: String) : OpcoesRegistroEvent
    data class MostrarErro(val mensagem: String) : OpcoesRegistroEvent
    data object Voltar : OpcoesRegistroEvent
    data class NavegarParaLocalizacao(val empregoId: Long) : OpcoesRegistroEvent
}
