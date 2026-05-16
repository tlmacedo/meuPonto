package br.com.tlmacedo.meuponto.data.repository

import br.com.tlmacedo.meuponto.data.local.database.dao.UsuarioDao
import br.com.tlmacedo.meuponto.data.local.database.entity.UsuarioEntity
import br.com.tlmacedo.meuponto.util.security.SenhaHasher
import com.google.common.truth.Truth.assertThat
import io.mockk.any
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test

class AuthRepositoryImplTest {

    private lateinit var usuarioDao: UsuarioDao
    private lateinit var authRepository: AuthRepositoryImpl

    @Before
    fun setup() {
        usuarioDao = mockk(relaxed = true)
        authRepository = AuthRepositoryImpl(usuarioDao)
    }

    // ── Testes de login com hash (fluxo novo) ─────────────────────────────

    @Test
    fun `login deve retornar sucesso com senha hasheada corretamente`() = runTest {
        val email = "teste@teste.com"
        val senha = "minha_senha_segura"
        val salt = SenhaHasher.gerarSalt()
        val hash = SenhaHasher.hashSenha(senha, salt)

        val usuarioEntity = UsuarioEntity(
            id = "1", nome = "Teste", email = email,
            senhaHash = hash, senhaSalt = salt, biometriaHabilitada = false
        )
        coEvery { usuarioDao.buscarPorEmail(email) } returns usuarioEntity

        val resultado = authRepository.login(email, senha)

        assertThat(resultado.isSuccess).isTrue()
        assertThat(resultado.getOrNull()?.email).isEqualTo(email)
    }

    @Test
    fun `login deve retornar falha com senha errada contra hash`() = runTest {
        val email = "teste@teste.com"
        val salt = SenhaHasher.gerarSalt()
        val hash = SenhaHasher.hashSenha("senha_correta", salt)

        val usuarioEntity = UsuarioEntity(
            id = "1", nome = "Teste", email = email,
            senhaHash = hash, senhaSalt = salt, biometriaHabilitada = false
        )
        coEvery { usuarioDao.buscarPorEmail(email) } returns usuarioEntity

        val resultado = authRepository.login(email, "senha_errada")

        assertThat(resultado.isFailure).isTrue()
        assertThat(resultado.exceptionOrNull()?.message).isEqualTo("Senha incorreta.")
    }

    // ── Migração automática de usuários legados ───────────────────────────

    @Test
    fun `login deve migrar usuario legado para hash na primeira autenticacao`() = runTest {
        val email = "legado@teste.com"
        val senha = "123456"
        val entityLegada = UsuarioEntity(
            id = "1", nome = "Legado", email = email,
            senhaHash = senha, senhaSalt = "", biometriaHabilitada = false
        )
        coEvery { usuarioDao.buscarPorEmail(email) } returns entityLegada

        val entityInserida = slot<UsuarioEntity>()
        coEvery { usuarioDao.inserir(capture(entityInserida)) } returns Unit

        val resultado = authRepository.login(email, senha)

        assertThat(resultado.isSuccess).isTrue()
        // Verifica que a entidade salva agora tem salt e hash (não texto puro)
        assertThat(entityInserida.captured.senhaSalt).isNotEmpty()
        assertThat(entityInserida.captured.senhaHash).isNotEqualTo(senha)
        // Verifica que o hash salvo bate com a senha original
        assertThat(
            SenhaHasher.verificarSenha(
                senha,
                entityInserida.captured.senhaSalt,
                entityInserida.captured.senhaHash
            )
        ).isTrue()
    }

    // ── Registro de novo usuário ──────────────────────────────────────────

    @Test
    fun `register deve salvar senha como hash com salt`() = runTest {
        val nome = "Novo Usuario"
        val email = "novo@teste.com"
        val senha = "password123"

        coEvery { usuarioDao.buscarPorEmail(email) } returns null

        val entityInserida = slot<UsuarioEntity>()
        coEvery { usuarioDao.inserir(capture(entityInserida)) } returns Unit

        val resultado = authRepository.register(nome, email, senha)

        assertThat(resultado.isSuccess).isTrue()
        assertThat(resultado.getOrNull()?.nome).isEqualTo(nome)
        // Senha nunca deve ser armazenada em texto puro
        assertThat(entityInserida.captured.senhaHash).isNotEqualTo(senha)
        assertThat(entityInserida.captured.senhaSalt).isNotEmpty()
        // O hash deve verificar corretamente
        assertThat(
            SenhaHasher.verificarSenha(
                senha,
                entityInserida.captured.senhaSalt,
                entityInserida.captured.senhaHash
            )
        ).isTrue()
    }

    @Test
    fun `register deve retornar falha quando email ja esta em uso`() = runTest {
        val email = "existente@teste.com"
        coEvery { usuarioDao.buscarPorEmail(email) } returns UsuarioEntity(
            id = "1", nome = "Existente", email = email,
            senhaHash = "hash", senhaSalt = "salt", biometriaHabilitada = false
        )

        val resultado = authRepository.register("Nome", email, "senha")

        assertThat(resultado.isFailure).isTrue()
        assertThat(resultado.exceptionOrNull()?.message).isEqualTo("E-mail já cadastrado.")
    }

    // ── Casos de erro de infraestrutura ──────────────────────────────────

    @Test
    fun `login deve retornar falha quando usuario nao existe`() = runTest {
        val email = "naoexiste@teste.com"
        coEvery { usuarioDao.buscarPorEmail(email) } returns null

        val resultado = authRepository.login(email, "123456")

        assertThat(resultado.isFailure).isTrue()
        assertThat(resultado.exceptionOrNull()?.message).isEqualTo("Usuário não encontrado.")
    }
}
