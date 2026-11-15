// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/home/HomeUiEvent.kt
package br.com.tlmacedo.meuponto.presentation.screen.home

/**
 * Eventos únicos emitidos pela HomeScreen.
 *
 * @author Thiago
 * @since 2.0.0
 */
sealed interface HomeUiEvent {

    data class MostrarMensagem(val mensagem: String) : HomeUiEvent
    data class MostrarErro(val mensagem: String) : HomeUiEvent

    data object NavegarParaHistorico : HomeUiEvent
    data object NavegarParaConfiguracoes : HomeUiEvent
    data object NavegarParaBackup : HomeUiEvent

    /** Navega para a tela de edição de ponto */
    data class NavegarParaEditarPonto(val pontoId: Long) : HomeUiEvent

    data class EmpregoTrocado(val nomeEmprego: String) : HomeUiEvent
    data object NavegarParaNovoEmprego : HomeUiEvent
    data class NavegarParaEditarEmprego(val empregoId: Long) : HomeUiEvent

    data object NavegarParaHistoricoCiclos : HomeUiEvent

    /** Abre o seletor do Android com o texto do dia (e as fotos, se marcadas). */
    data class CompartilharDia(val texto: String, val fotos: List<java.io.File>) : HomeUiEvent

    /** Atalho "Ver Gráficos" do card de ciclo encerrado; [data] é uma data dentro do ciclo. */
    data class NavegarParaGraficos(val data: String) : HomeUiEvent
    data object SolicitarPermissaoLocalizacao : HomeUiEvent
    data class NavegarParaEditarJornada(val empregoId: Long) : HomeUiEvent

    /** Navega para o editor universal de imagem (ponto ou ausência) */
    data class NavegarParaEditorImagemPonto(val pontoId: Long) : HomeUiEvent
    data class NavegarParaEditorImagemAusencia(val ausenciaId: Long) : HomeUiEvent

    data class NavegarParaNovaAusencia(val data: String) : HomeUiEvent
    data class NavegarParaNovoFeriado(val data: String) : HomeUiEvent
    data class NavegarParaEditarFeriado(val feriadoId: Long) : HomeUiEvent

    /** Navega para o hub de férias do emprego */
    data class NavegarParaFerias(val empregoId: Long) : HomeUiEvent

    /** Navega para a tela de edição de ausência */
    data class NavegarParaEditarAusencia(val ausenciaId: Long) : HomeUiEvent

    /** Solicita exibição do diálogo nativo de avaliação na Play Store */
    data object SolicitarReview : HomeUiEvent
}
