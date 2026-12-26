package br.com.tlmacedo.meuponto.data.remote.firebase

import com.google.common.truth.Truth.assertThat
import com.google.firebase.auth.FirebaseAuth
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Test

class FirebaseAuthBridgeImplTest {

    // Sem sessão não significa sem conta: ela pode ter sido criada em outra instalação.
    @Test
    fun `excluir sem sessao nao conta como conta excluida`() = runTest {
        val auth = mockk<FirebaseAuth> { every { currentUser } returns null }

        assertThat(FirebaseAuthBridgeImpl(auth).excluirUsuarioAtual().isFailure).isTrue()
    }
}
