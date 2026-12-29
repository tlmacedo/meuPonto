package br.com.tlmacedo.meuponto.data.repository

import br.com.tlmacedo.meuponto.data.local.database.dao.PeriodoAquisitivoDao
import br.com.tlmacedo.meuponto.data.mapper.toDomain
import br.com.tlmacedo.meuponto.data.mapper.toEntity
import br.com.tlmacedo.meuponto.domain.model.ferias.CicloFerias
import br.com.tlmacedo.meuponto.domain.repository.PeriodoAquisitivoRepository
import br.com.tlmacedo.meuponto.domain.texto.FalhaDominio
import br.com.tlmacedo.meuponto.domain.texto.texto
import br.com.tlmacedo.meuponto.domain.usecase.auditoria.TextoAuditoria
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PeriodoAquisitivoRepositoryImpl @Inject constructor(
    private val dao: PeriodoAquisitivoDao
) : PeriodoAquisitivoRepository {

    /**
     * Insere (id nulo) ou atualiza. Na atualização, preserva da linha gravada o que o domínio não carrega
     * (valores recebidos da Fase 2, `ativo` e `criadoEm`), pois o @Update regrava a linha inteira.
     * Id informado sem linha correspondente é erro de programação: lança [FalhaDominio] em vez de
     * inserir, para não ressuscitar/criar ciclo com chave arbitrária. A frase chega à tela como causa de
     * "Não foi possível salvar o ciclo: …", por isso é chave de texto e não mensagem fixa (C-88).
     */
    override suspend fun salvar(ciclo: CicloFerias): CicloFerias {
        val entity = ciclo.toEntity()
        val id = ciclo.id
        if (id == null) return ciclo.copy(id = dao.inserir(entity))

        val atual = dao.buscarPorId(id)
            ?: throw FalhaDominio(TextoAuditoria.CICLO_FERIAS_INEXISTENTE_AO_ATUALIZAR.texto(id))
        dao.atualizar(
            entity.copy(
                baseRemuneracao = atual.baseRemuneracao,
                feriasValorBrutoRecebido = atual.feriasValorBrutoRecebido,
                abonoValorBrutoRecebido = atual.abonoValorBrutoRecebido,
                ativo = atual.ativo,
                criadoEm = atual.criadoEm
            )
        )
        return ciclo
    }

    override suspend fun buscarPorInicio(empregoId: Long, inicio: LocalDate): CicloFerias? =
        dao.buscarPorInicio(empregoId, inicio)?.toDomain()

    override suspend fun listar(empregoId: Long): List<CicloFerias> =
        dao.buscarAtivosPorEmprego(empregoId).map { it.toDomain() }

    override suspend fun listarTodos(): List<CicloFerias> =
        dao.buscarTodos().filter { it.ativo }.map { it.toDomain() }

    override fun observar(empregoId: Long): Flow<List<CicloFerias>> =
        dao.observarAtivosPorEmprego(empregoId).map { lista -> lista.map { it.toDomain() } }
}
