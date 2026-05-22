package br.com.tlmacedo.meuponto.data.service.chamado

import br.com.tlmacedo.meuponto.data.local.database.dao.UsuarioDao
import br.com.tlmacedo.meuponto.data.mapper.toDomain
import br.com.tlmacedo.meuponto.domain.model.Usuario
import br.com.tlmacedo.meuponto.domain.repository.AuthRepository
import br.com.tlmacedo.meuponto.domain.repository.PreferenciasRepository
import kotlinx.coroutines.flow.firstOrNull
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ChamadoUsuarioResolver @Inject constructor(
    private val authRepository: AuthRepository,
    private val preferenciasRepository: PreferenciasRepository,
    private val usuarioDao: UsuarioDao
) {
    suspend fun resolver(): Usuario? {
        authRepository.observarUsuarioLogado().firstOrNull()?.let { return it }

        val ultimoEmail = preferenciasRepository.obterUltimoEmailLogado()
        if (!ultimoEmail.isNullOrBlank()) {
            usuarioDao.buscarPorEmail(ultimoEmail)?.let { return it.toDomain() }
        }

        return usuarioDao.buscarPrimeiro()?.toDomain()
    }
}
