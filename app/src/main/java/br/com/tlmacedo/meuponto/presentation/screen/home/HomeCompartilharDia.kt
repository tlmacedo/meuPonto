// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/home/HomeCompartilharDia.kt
package br.com.tlmacedo.meuponto.presentation.screen.home

import br.com.tlmacedo.meuponto.domain.model.DadosCompartilhamentoDia
import br.com.tlmacedo.meuponto.domain.model.OpcoesCompartilhamentoDia
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.model.TurnoCompartilhamento
import br.com.tlmacedo.meuponto.domain.usecase.ponto.GerarTextoCompartilhamentoDiaUseCase
import br.com.tlmacedo.meuponto.util.ComprovanteImageStorage
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import timber.log.Timber

/** Pontos do dia na mesma base e ordem usadas pelos cartões da Home. */
private fun HomeUiState.pontosOrdenadosDoDia(): List<Ponto> =
    (resumoDiaCompleto?.pontos ?: pontosHoje).sortedBy { it.dataHora }

/**
 * Converte o estado da Home nos dados do texto compartilhado (CHM-20261110-DED31C20).
 *
 * Regra: os valores são os VISUAIS do card (`horasTrabalhadasDiaVisualMinutos`, `saldoDiaVisualMinutos`,
 * `bancoHorasVisualMinutos`), nunca os do `ResumoDia` legado, para o texto não divergir da tela.
 * É o mesmo mapeamento da prévia da folha e do envio, para os dois nunca saírem diferentes.
 */
internal fun HomeUiState.paraCompartilhamento(): DadosCompartilhamentoDia {
    // Turno = par entrada/saída em ordem real; ponto ímpar no fim = turno em andamento.
    val turnos = pontosOrdenadosDoDia().chunked(2).map { par ->
        val entrada = par[0]
        val saida = par.getOrNull(1)
        TurnoCompartilhamento(
            entrada = entrada.horaConsiderada,
            saida = saida?.horaConsiderada,
            // Mesma noção do "+N" do cartão do turno: saída batida após a meia-noite do dia de competência.
            saidaNoDiaSeguinte = (saida?.diasAposCompetencia ?: 0) > entrada.diasAposCompetencia
        )
    }
    return DadosCompartilhamentoDia(
        nomeUsuario = nomeUsuarioLogado,
        nomeEmpresa = empregoAtivo?.nomeExibicao,
        data = dataSelecionada,
        turnos = turnos,
        descricaoAusencia = resumoDia.tipoAusencia?.descricao,
        trabalhadoMinutos = horasTrabalhadasDiaVisualMinutos,
        saldoDiaMinutos = saldoDiaVisualMinutos,
        bancoHorasMinutos = bancoHorasVisualMinutos
    )
}

/** Quantidade de comprovantes (fotos) registrados nos pontos do dia, para a folha mostrar "(N fotos)". */
internal fun HomeUiState.quantidadeFotosDoDia(): Int =
    pontosOrdenadosDoDia().count { !it.fotoComprovantePath.isNullOrBlank() }

/**
 * Resolve os caminhos de foto em arquivos que realmente existem, mantendo a ordem.
 * Caminho nulo ou arquivo ausente é ignorado (o envio segue só com o que existe).
 */
internal fun selecionarArquivosDeFotos(caminhos: List<String?>, resolver: (String) -> File): List<File> =
    caminhos.filterNotNull().filter { it.isNotBlank() }.map(resolver).filter { it.exists() }

/**
 * "Compartilhar o dia": monta o texto e as fotos do dia selecionado e entrega à tela por um
 * [HomeUiEvent.CompartilharDia]; quem abre o seletor do Android é a tela (precisa de Context).
 */
internal class HomeCompartilharDia(
    private val _uiState: MutableStateFlow<HomeUiState>,
    private val _uiEvent: MutableSharedFlow<HomeUiEvent>,
    private val viewModelScope: CoroutineScope,
    private val comprovanteImageStorage: ComprovanteImageStorage,
    private val gerarTexto: GerarTextoCompartilhamentoDiaUseCase = GerarTextoCompartilhamentoDiaUseCase()
) {
    fun compartilhar(opcoes: OpcoesCompartilhamentoDia) {
        viewModelScope.launch {
            try {
                val estado = _uiState.value
                val texto = gerarTexto(estado.paraCompartilhamento(), opcoes)
                val fotos = if (opcoes.comprovantes) {
                    selecionarArquivosDeFotos(estado.pontosOrdenadosDoDia().map { it.fotoComprovantePath }) {
                        if (it.startsWith("/")) File(it) else comprovanteImageStorage.getAbsoluteFile(it)
                    }
                } else emptyList()
                Timber.i(
                    "evento=home_compartilhar_dia data=${estado.dataSelecionada} opcoes=$opcoes " +
                        "esperado_fotos=${if (opcoes.comprovantes) estado.quantidadeFotosDoDia() else 0} " +
                        "recebido_fotos=${fotos.size} tamanhoTexto=${texto.length}"
                )
                _uiEvent.emit(HomeUiEvent.CompartilharDia(texto = texto, fotos = fotos))
            } catch (e: Exception) {
                Timber.e(e, "evento=home_compartilhar_dia_falha")
                _uiEvent.emit(HomeUiEvent.MostrarErro("Não foi possível preparar o compartilhamento do dia."))
            }
        }
    }
}
