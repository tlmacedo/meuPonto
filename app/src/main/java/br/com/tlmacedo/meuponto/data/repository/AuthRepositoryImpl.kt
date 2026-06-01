// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/data/repository/AuthRepositoryImpl.kt
package br.com.tlmacedo.meuponto.data.repository

import br.com.tlmacedo.meuponto.data.local.database.dao.UsuarioDao
import br.com.tlmacedo.meuponto.data.local.database.entity.UsuarioEntity
import br.com.tlmacedo.meuponto.domain.model.Usuario
import br.com.tlmacedo.meuponto.domain.repository.AuthRepository
import br.com.tlmacedo.meuponto.util.security.SenhaHasher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepositoryImpl @Inject constructor(
    private val usuarioDao: UsuarioDao
) : AuthRepository {

    private val _usuarioLogado = MutableStateFlow<Usuario?>(null)

    override suspend fun login(email: String, senha: String): Result<Usuario> {
        return try {
            val entity = usuarioDao.buscarPorEmail(email)
                ?: return Result.failure(Exception("Usuário não encontrado."))

            val senhaValida = if (entity.senhaSalt.isEmpty()) {
                // Usuário legado (sem salt): comparação direta e migração automática
                entity.senhaHash == senha
            } else {
                SenhaHasher.verificarSenha(senha, entity.senhaSalt, entity.senhaHash)
            }
            if (!senhaValida) {
                return Result.failure(Exception("Senha incorreta."))
            }
            // Migrar usuário legado para hash com salt na primeira autenticação bem-sucedida
            if (entity.senhaSalt.isEmpty()) {
                val novoSalt = SenhaHasher.gerarSalt()
                val novoHash = SenhaHasher.hashSenha(senha, novoSalt)
                usuarioDao.inserir(entity.copy(senhaHash = novoHash, senhaSalt = novoSalt))
            }

            val usuario = Usuario(
                id = entity.id,
                nome = entity.nome,
                email = entity.email,
                apelido = entity.apelido,
                biometriaHabilitada = entity.biometriaHabilitada
            )
            _usuarioLogado.value = usuario
            Result.success(usuario)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun loginPorEmail(email: String): Result<Usuario> {
        return try {
            val entity = usuarioDao.buscarPorEmail(email)
                ?: return Result.failure(Exception("Usuário não encontrado."))

            val usuario = Usuario(
                id = entity.id,
                nome = entity.nome,
                email = entity.email,
                apelido = entity.apelido,
                biometriaHabilitada = entity.biometriaHabilitada
            )
            _usuarioLogado.value = usuario
            Result.success(usuario)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun register(
        nome: String,
        email: String,
        senha: String,
        apelido: String?
    ): Result<Usuario> {
        return try {
            val existente = usuarioDao.buscarPorEmail(email)
            if (existente != null) {
                return Result.failure(Exception("E-mail já cadastrado."))
            }

            val novoId = UUID.randomUUID().toString()
            val salt = SenhaHasher.gerarSalt()
            val entity = UsuarioEntity(
                id = novoId,
                nome = nome,
                email = email,
                apelido = apelido,
                senhaHash = SenhaHasher.hashSenha(senha, salt),
                senhaSalt = salt,
                biometriaHabilitada = false
            )
            usuarioDao.inserir(entity)

            val usuario = Usuario(
                id = novoId,
                nome = nome,
                email = email,
                apelido = apelido,
                biometriaHabilitada = false
            )
            _usuarioLogado.value = usuario
            Result.success(usuario)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun recuperarSenha(email: String): Result<Unit> {
        return Result.success(Unit)
    }

    override suspend fun logout() {
        _usuarioLogado.value = null
    }

    override fun observarUsuarioLogado(): Flow<Usuario?> = _usuarioLogado.asStateFlow()

    override suspend fun isUsuarioLogado(): Boolean = _usuarioLogado.value != null

    override suspend fun atualizarApelido(apelido: String): Result<Unit> {
        return try {
            val usuario =
                _usuarioLogado.value ?: return Result.failure(Exception("Nenhum usuário logado."))
            usuarioDao.atualizarApelido(usuario.id, apelido)
            _usuarioLogado.value = usuario.copy(apelido = apelido)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun obterApelidoUltimoUsuario(): String? {
        val loggedInApelido = _usuarioLogado.value?.apelido
        if (loggedInApelido != null) return loggedInApelido

        return usuarioDao.buscarPrimeiro()?.apelido
    }
}
