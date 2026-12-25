package br.com.tlmacedo.meuponto.presentation.screen.home

import br.com.tlmacedo.meuponto.presentation.components.diaMes
import br.com.tlmacedo.meuponto.domain.model.PontoOcrResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import android.content.Context
import br.com.tlmacedo.meuponto.R

/** C-60: respostas do usuário aos avisos sobre a data do comprovante. */
internal class HomeAvisoRegistro(
    private val context: Context,
    private val _uiState: MutableStateFlow<HomeUiState>,
    private val _uiEvent: MutableSharedFlow<HomeUiEvent>,
    private val viewModelScope: CoroutineScope,
    private val selecionarData: (LocalDate) -> Unit,
    private val confirmarRegistro: () -> Unit,
    private val registrarLote: suspend (List<PontoOcrResult>) -> Unit
) {
    private val dataDoComprovante: LocalDate?
        get() = when (val aviso = _uiState.value.registrarPontoModal?.aviso) {
            is AvisoRegistro.DataDivergente -> aviso.dataComprovante
            is AvisoRegistro.DiaSeguinte -> aviso.dataComprovante
            else -> null
        }

    private val horaDoComprovante: LocalTime?
        get() = when (val aviso = _uiState.value.registrarPontoModal?.aviso) {
            is AvisoRegistro.DataDivergente -> aviso.hora
            is AvisoRegistro.DiaSeguinte -> aviso.hora
            else -> null
        }

    /** Aplica a data confirmada e a hora lida; sem hora legível, fica a que já estava. */
    private fun RegistrarPontoModalState.comDataHora(data: LocalDate, horaLida: LocalTime?) = copy(
        dataHora = LocalDateTime.of(data, horaLida ?: dataHora.toLocalTime()),
        horaAutoFilled = horaLida != null
    )

    /**
     * Leva a Home para o dia do comprovante antes de registrar: as validações do
     * registro (horas extras, inconsistências, férias) precisam dos dados daquele dia.
     */
    internal fun registrarNaDataDoComprovante() {
        val lote = _uiState.value.registrarPontoModal?.aviso as? AvisoRegistro.DatasNoLote
        if (lote != null) {
            atualizarModal { it.copy(aviso = null) }
            viewModelScope.launch { registrarLote(lote.resultados) }
            return
        }
        val alvo = dataDoComprovante ?: return
        val horaLida = horaDoComprovante
        viewModelScope.launch {
            atualizarModal { it.copy(aviso = null) }
            selecionarData(alvo)
            val estado = _uiState.first { it.dataSelecionada == alvo && !it.isLoading }
            if (!estado.podeRegistrarPonto) {
                Timber.i("evento=home_comprovante_data_sem_registro data=%s", alvo)
                _uiState.update { it.copy(registrarPontoModal = null) }
                _uiEvent.emit(
                    HomeUiEvent.MostrarErro(context.getString(
                        R.string.home_nao_e_possivel_registrar_ponto_em, diaMes(alvo, LocalDate.now())
                    ))
                )
                return@launch
            }
            atualizarModal { it.copy(dataCompetencia = alvo).comDataHora(alvo, horaLida) }
            confirmarRegistro()
        }
    }

    internal fun registrarComoSaidaDoDiaSeguinte() {
        val dataReal = dataDoComprovante ?: return
        val horaLida = horaDoComprovante
        atualizarModal { it.copy(aviso = null).comDataHora(dataReal, horaLida) }
        confirmarRegistro()
    }

    /** Descarta a foto e o que o OCR preencheu a partir dela; a data do modal não muda. */
    internal fun descartarComprovante() {
        atualizarModal {
            it.copy(
                aviso = null, fotoUri = null, ocrSucesso = false,
                nsr = if (it.nsrAutoFilled) "" else it.nsr,
                nsrAutoFilled = false, horaAutoFilled = false, dataAutoFilled = false
            )
        }
    }

    private fun atualizarModal(mudanca: (RegistrarPontoModalState) -> RegistrarPontoModalState) {
        _uiState.update { it.copy(registrarPontoModal = it.registrarPontoModal?.let(mudanca)) }
    }
}
