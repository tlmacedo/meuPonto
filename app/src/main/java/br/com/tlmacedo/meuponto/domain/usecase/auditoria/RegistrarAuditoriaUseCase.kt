package br.com.tlmacedo.meuponto.domain.usecase.auditoria

import br.com.tlmacedo.meuponto.domain.model.auditoria.AuditoriaEvento
import timber.log.Timber
import javax.inject.Inject

/**
 * Caso de uso central para registrar eventos de auditoria.
 *
 * Nesta primeira etapa, registra em log estruturado.
 * Depois pode ser ligado a uma tabela Room própria sem alterar as telas.
 */
class RegistrarAuditoriaUseCase @Inject constructor() {

    operator fun invoke(evento: AuditoriaEvento) {
        Timber.i(
            "AUDITORIA tipo=${evento.tipo} entidade=${evento.entidade} " +
                    "id=${evento.entidadeId} descricao=${evento.descricao}"
        )
    }
}

