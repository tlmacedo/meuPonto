package br.com.tlmacedo.meuponto.domain.usecase.chamado

import br.com.tlmacedo.meuponto.data.local.database.dao.ChamadoDao
import br.com.tlmacedo.meuponto.data.local.database.entity.HistoricoChamadoEntity
import br.com.tlmacedo.meuponto.data.local.seed.ChamadoSeedData
//import br.com.tlmacedo.meuponto.data.local.seed.ChamadoSeedData
import timber.log.Timber
import javax.inject.Inject

class PopularChamadosInicialUseCase @Inject constructor(
    private val chamadoDao: ChamadoDao
) {

    data class Resultado(
        val inseridos: Int,
        val ignorados: Int
    )

    suspend operator fun invoke(): Resultado {
        var inseridos = 0
        var ignorados = 0

        for (entity in ChamadoSeedData.chamados) {
            val existente = chamadoDao.buscarPorIdentificador(entity.identificador)
            if (existente != null) {
                ignorados++
                continue
            }

            val id = chamadoDao.inserir(entity)

            chamadoDao.inserirHistorico(
                HistoricoChamadoEntity(
                    chamadoId = id,
                    chamadoIdentificador = entity.identificador,
                    statusAnterior = null,
                    statusNovo = "ABERTO",
                    mensagem = "Chamado aberto pelo usuário",
                    autor = entity.usuarioNome,
                    criadoEm = entity.criadoEm
                )
            )

            inseridos++
            Timber.d("Chamado seed inserido: ${entity.identificador}")
        }

        return Resultado(inseridos = inseridos, ignorados = ignorados)
    }
}
