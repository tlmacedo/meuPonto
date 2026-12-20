package br.com.tlmacedo.meuponto.presentation.screen.settings.empregos.configuracoes

import com.google.android.gms.maps.model.LatLng

data class LocalizacaoTrabalhoUiState(
    val isLoading: Boolean = false,
    /** Gravando: a tela (e o mapa) continua visível; só o Salvar fica ocupado. */
    val isSaving: Boolean = false,
    val nomeEmprego: String = "",
    val localizacaoInicial: LatLng? = null,
    val localizacaoSelecionada: LatLng? = null,
    val localizacaoSalva: LatLng? = null,
    val raioMetros: Int = 200,
    val raioSalvo: Int = 200,
    val enderecoAproximado: String? = null
) {
    /**
     * Alterações não salvas (padrão de salvar, C-92): o ponto no mapa e o raio contam uma cada. O raio só conta
     * com um ponto escolhido, pois sem ponto não há o que gravar.
     */
    val totalAlteracoes: Int
        get() = (if (localizacaoSelecionada != localizacaoSalva) 1 else 0) +
            (if (localizacaoSelecionada != null && raioMetros != raioSalvo) 1 else 0)

    val houveMudanca: Boolean get() = totalAlteracoes > 0

    /** Só dá para gravar com um ponto escolhido no mapa. */
    val podeSalvar: Boolean get() = localizacaoSelecionada != null && !isSaving
}

sealed interface LocalizacaoTrabalhoAction {
    data class SelecionarLocalizacao(val latLng: LatLng) : LocalizacaoTrabalhoAction
    data class AlterarRaio(val raio: Int) : LocalizacaoTrabalhoAction
    data object SolicitarLocalizacaoAtual : LocalizacaoTrabalhoAction

    /** Salva e fica na tela (a barra de salvar some). */
    data object Salvar : LocalizacaoTrabalhoAction

    /** Salva e, só se gravar, volta à tela anterior (do aviso ao sair). */
    data object SalvarESair : LocalizacaoTrabalhoAction

    /** Volta o ponto e o raio ao salvo. */
    data object Descartar : LocalizacaoTrabalhoAction
    data object Voltar : LocalizacaoTrabalhoAction
}

sealed interface LocalizacaoTrabalhoEvent {
    data class Confirmado(val latitude: Double, val longitude: Double, val raio: Int) :
        LocalizacaoTrabalhoEvent

    /** Gravou e continua na tela. */
    data class Salvo(val mensagem: String) : LocalizacaoTrabalhoEvent
    data class MostrarErro(val mensagem: String) : LocalizacaoTrabalhoEvent

    data class LocalizacaoAtualObtida(val latLng: LatLng) : LocalizacaoTrabalhoEvent

    data object Voltar : LocalizacaoTrabalhoEvent
}
