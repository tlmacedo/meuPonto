package br.com.tlmacedo.meuponto.domain.usecase.seguranca

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.io.File

class CalcularHashComprovanteUseCaseTest {

    private val useCase = CalcularHashComprovanteUseCase()

    @Test
    fun `invoke deve retornar null quando arquivo nao existe`() {
        val resultado = useCase("/caminho/que/nao/existe/foto.jpg")

        assertThat(resultado).isNull()
    }

    @Test
    fun `invoke deve retornar hash SHA-256 estavel para o mesmo conteudo`() {
        val arquivo = File.createTempFile("comprovante", ".jpg")
        arquivo.writeBytes(byteArrayOf(1, 2, 3, 4, 5))

        try {
            val hash1 = useCase(arquivo.absolutePath)
            val hash2 = useCase(arquivo.absolutePath)

            assertThat(hash1).isNotNull()
            assertThat(hash1).hasLength(64) // SHA-256 em hexadecimal
            assertThat(hash1).isEqualTo(hash2)
        } finally {
            arquivo.delete()
        }
    }

    @Test
    fun `invoke deve retornar hashes diferentes para conteudos diferentes`() {
        val arquivoA = File.createTempFile("comprovanteA", ".jpg")
        val arquivoB = File.createTempFile("comprovanteB", ".jpg")
        arquivoA.writeBytes(byteArrayOf(1, 2, 3))
        arquivoB.writeBytes(byteArrayOf(4, 5, 6))

        try {
            val hashA = useCase(arquivoA.absolutePath)
            val hashB = useCase(arquivoB.absolutePath)

            assertThat(hashA).isNotEqualTo(hashB)
        } finally {
            arquivoA.delete()
            arquivoB.delete()
        }
    }
}
