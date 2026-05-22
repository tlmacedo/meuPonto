package br.com.tlmacedo.meuponto.data.service.chamado

import br.com.tlmacedo.meuponto.data.local.database.dao.UsuarioDao
import br.com.tlmacedo.meuponto.data.local.database.entity.UsuarioEntity
import br.com.tlmacedo.meuponto.domain.model.Usuario
import br.com.tlmacedo.meuponto.domain.repository.AuthRepository
import br.com.tlmacedo.meuponto.domain.repository.PreferenciasRepository
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test

class ChamadoUsuarioResolverTest {

    private lateinit var authRepository: AuthRepository
    private lateinit var preferenciasRepository: PreferenciasRepository
    private lateinit var usuarioDao: UsuarioDao
    private lateinit var resolver: ChamadoUsuarioResolver

    @Before
    fun setup() {
        authRepository = mockk()
        preferenciasRepository = mockk(relaxed = true)
        usuarioDao = mockk(relaxed = true)
        resolver = ChamadoUsuarioResolver(authRepository, preferenciasRepository, usuarioDao)
    }

    @Test
    fun `resolver deve usar usuario logado quando existir`() = runTest {
        val usuario = Usuario(id = "1", nome = "Maria", email = "maria@teste.com")
        coEvery { authRepository.observarUsuarioLogado() } returns flowOf(usuario)

        val resultado = resolver.resolver()

        assertThat(resultado).isEqualTo(usuario)
    }

    @Test
    fun `resolver deve usar ultimo email salvo quando sessao estiver vazia`() = runTest {
        coEvery { authRepository.observarUsuarioLogado() } returns flowOf(null)
        coEvery { preferenciasRepository.obterUltimoEmailLogado() } returns "joao@teste.com"
        coEvery { usuarioDao.buscarPorEmail("joao@teste.com") } returns usuarioEntity(
            nome = "João",
            email = "joao@teste.com"
        )

        val resultado = resolver.resolver()

        assertThat(resultado?.nome).isEqualTo("João")
        assertThat(resultado?.email).isEqualTo("joao@teste.com")
    }

    @Test
    fun `resolver deve usar primeiro usuario cadastrado quando ultimo email nao existir`() =
        runTest {
            coEvery { authRepository.observarUsuarioLogado() } returns flowOf(null)
            coEvery { preferenciasRepository.obterUltimoEmailLogado() } returns "ausente@teste.com"
            coEvery { usuarioDao.buscarPorEmail("ausente@teste.com") } returns null
            coEvery { usuarioDao.buscarPrimeiro() } returns usuarioEntity(
                nome = "Primeiro",
                email = "primeiro@teste.com"
            )

            val resultado = resolver.resolver()

            assertThat(resultado?.nome).isEqualTo("Primeiro")
            assertThat(resultado?.email).isEqualTo("primeiro@teste.com")
        }

    @Test
    fun `resolver deve retornar null quando nao houver usuario cadastrado`() = runTest {
        coEvery { authRepository.observarUsuarioLogado() } returns flowOf(null)
        coEvery { preferenciasRepository.obterUltimoEmailLogado() } returns null
        coEvery { usuarioDao.buscarPrimeiro() } returns null

        val resultado = resolver.resolver()

        assertThat(resultado).isNull()
    }

    private fun usuarioEntity(nome: String, email: String): UsuarioEntity =
        UsuarioEntity(
            id = email,
            nome = nome,
            email = email,
            senhaHash = "hash",
            senhaSalt = "salt",
            biometriaHabilitada = false
        )
}
