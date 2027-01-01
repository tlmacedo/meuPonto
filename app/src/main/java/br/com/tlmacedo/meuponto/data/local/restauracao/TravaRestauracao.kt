package br.com.tlmacedo.meuponto.data.local.restauracao

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import javax.inject.Inject
import javax.inject.Singleton

/** Quem está restaurando agora. As telas observam para deixar o outro botão indisponível (P6). */
enum class EstadoDaTrava { LIVRE, LOCAL, NUVEM }

/**
 * Uma restauração de cada vez neste processo, local ou da nuvem (C-122, spec §10). Nada é gravado: o processo é único, e
 * um estado ativo no disco já implica portão fechado.
 */
@Singleton
class TravaRestauracao @Inject constructor() {

    private val mutex = Mutex()
    private val _estado = MutableStateFlow(EstadoDaTrava.LIVRE)
    val estado: StateFlow<EstadoDaTrava> = _estado.asStateFlow()

    /** Falha na hora, nunca espera: dois toques podem chegar antes de a tela atualizar. */
    fun tentarPegar(quem: EstadoDaTrava): Boolean {
        require(quem != EstadoDaTrava.LIVRE)
        if (!mutex.tryLock()) return false
        _estado.value = quem
        return true
    }

    /** Só quem pegou solta; lança se [quem] não está com a trava. */
    fun soltar(quem: EstadoDaTrava) {
        check(_estado.value == quem)
        _estado.value = EstadoDaTrava.LIVRE
        mutex.unlock()
    }
}
