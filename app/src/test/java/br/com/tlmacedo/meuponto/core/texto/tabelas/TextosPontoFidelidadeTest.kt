package br.com.tlmacedo.meuponto.core.texto.tabelas

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.core.texto.ResolvedorTextos
import br.com.tlmacedo.meuponto.core.texto.rotulos.rotuloRes
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.model.TipoPonto
import br.com.tlmacedo.meuponto.domain.repository.PontoRepository
import br.com.tlmacedo.meuponto.domain.texto.comoArgumento
import br.com.tlmacedo.meuponto.domain.texto.texto
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ConflitoIntervalo
import br.com.tlmacedo.meuponto.domain.usecase.ponto.DeterminarProximoTipoPontoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ExcluirPontoPermanenteUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ExcluirPontoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ponto.IntervaloMinimoPontosRegra
import br.com.tlmacedo.meuponto.domain.usecase.ponto.RestauracaoEmConflito
import br.com.tlmacedo.meuponto.domain.usecase.ponto.RestaurarPontoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ponto.TextoPonto
import com.google.gson.Gson
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDateTime

/**
 * Fidelidade dos textos dos casos de uso de ponto (C-88, PR 17): cada frase resolvida é igual, caractere a
 * caractere, ao literal que estava em `domain/usecase/ponto/` antes da migração (copiados de
 * `tools/check_textos.sh --listar`). Os testes "pelo caminho" rodam o caso de uso de verdade e resolvem o que
 * ele devolve, como a tela faz.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "pt-rBR")
class TextosPontoFidelidadeTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    // A tabela dos tipos entra porque "registrada às" leva o tipo do ponto como texto aninhado.
    private val textos = ResolvedorTextos(context, setOf(TabelaTiposPonto, TabelaTextosPonto))

    private val dataHora = LocalDateTime.of(2026, 12, 10, 12, 46)

    private fun ponto(id: Long = 1, excluido: Boolean = false) = Ponto(
        id = id, empregoId = 1, dataHora = dataHora, horaConsiderada = dataHora.toLocalTime(), isDeleted = excluido
    )

    @Test
    fun `registrar - cada chave tem a frase que estava no dominio`() {
        // RegistrarPontoUseCase.kt:162-163 (um literal partido em dois)
        assertEquals(
            "A observação é obrigatória quando há horas extras acima de 30 min.",
            textos.de(TextoPonto.OBSERVACAO_OBRIGATORIA_HORA_EXTRA.texto(30))
        )
        assertEquals(
            "A observação é obrigatória quando há horas extras acima de 0 min.",
            textos.de(TextoPonto.OBSERVACAO_OBRIGATORIA_HORA_EXTRA.texto(0))
        )
        // RegistrarPontoUseCase.kt:213 ("$tipoDescricao registrada às ${hora}"), para os dois tipos
        assertEquals(
            "Entrada registrada às 08:00",
            textos.de(TextoPonto.REGISTRADA_AS.texto(TipoPonto.ENTRADA.texto(), "08:00"))
        )
        assertEquals(
            "Saída registrada às 17:03",
            textos.de(TextoPonto.REGISTRADA_AS.texto(TipoPonto.SAIDA.texto(), "17:03"))
        )
        // RegistrarPontoUseCase.kt:213 + :215 (" (considerado: ${horaConsiderada})")
        assertEquals(
            "Entrada registrada às 08:04 (considerado: 08:00)",
            textos.de(TextoPonto.REGISTRADA_AS_COM_CONSIDERADA.texto(TipoPonto.ENTRADA.texto(), "08:04", "08:00"))
        )
        assertEquals(
            "Saída registrada às 13:24 (considerado: 13:00)",
            textos.de(TextoPonto.REGISTRADA_AS_COM_CONSIDERADA.texto(TipoPonto.SAIDA.texto(), "13:24", "13:00"))
        )
        // RegistrarPontoUseCase.kt:222 ("Erro ao registrar ponto: ${e.message}"), inclusive sem mensagem
        assertEquals(
            "Erro ao registrar ponto: banco",
            textos.de(TextoPonto.REGISTRAR_FALHOU.texto(IllegalStateException("banco").comoArgumento()))
        )
        assertEquals(
            "Erro ao registrar ponto: null",
            textos.de(TextoPonto.REGISTRAR_FALHOU.texto(IllegalStateException().comoArgumento()))
        )
        // IntervaloMinimoPontosRegra.kt:12 (MENSAGEM_INTERVALO_MINIMO)
        assertEquals(
            "Ponto não registrado: já existe um a menos de 5 minutos.",
            textos.de(TextoPonto.INTERVALO_MINIMO.texto())
        )
    }

    @Test
    fun `excluir - cada chave tem a frase que estava no dominio`() {
        // ExcluirPontoUseCase.kt:59 e :63
        assertEquals("O motivo da exclusão é obrigatório", textos.de(TextoPonto.MOTIVO_EXCLUSAO_OBRIGATORIO.texto()))
        assertEquals("O motivo deve ter pelo menos 5 caracteres", textos.de(TextoPonto.MOTIVO_EXCLUSAO_CURTO.texto()))
        // ExcluirPontoUseCase.kt:131 ("Erro ao excluir ponto: ${e.message}"), inclusive sem mensagem
        assertEquals(
            "Erro ao excluir ponto: banco",
            textos.de(TextoPonto.EXCLUIR_FALHOU.texto(IllegalStateException("banco").comoArgumento()))
        )
        assertEquals(
            "Erro ao excluir ponto: null",
            textos.de(TextoPonto.EXCLUIR_FALHOU.texto(IllegalStateException().comoArgumento()))
        )
    }

    @Test
    fun `lixeira - cada chave tem a frase que estava no dominio`() {
        // ExcluirPontoPermanenteUseCase.kt:44 e RestaurarPontoUseCase.kt:59 ("Ponto não encontrado: $pontoId")
        assertEquals("Ponto não encontrado: 7", textos.de(TextoPonto.NAO_ENCONTRADO.texto(7L)))
        // Id grande sai sem separador de milhar, como na interpolação de antes.
        assertEquals("Ponto não encontrado: 1234567", textos.de(TextoPonto.NAO_ENCONTRADO.texto(1234567L)))
        // ExcluirPontoPermanenteUseCase.kt:47 e RestaurarPontoUseCase.kt:62
        assertEquals("Ponto não está na lixeira", textos.de(TextoPonto.NAO_ESTA_NA_LIXEIRA.texto()))
        // RestaurarPontoUseCase.kt:20-22 (um literal partido em dois; MINUTOS_MINIMOS é Long)
        assertEquals(
            "Não restaurado: já há um ponto às 12:46 (menos de 5 min).",
            textos.de(TextoPonto.RESTAURACAO_EM_CONFLITO.texto("12:46", IntervaloMinimoPontosRegra.MINUTOS_MINIMOS))
        )
        // RestaurarPontoUseCase.kt:81 (minúscula de propósito)
        assertEquals(
            "não foi possível recuperar a foto do comprovante.",
            textos.de(TextoPonto.FOTO_NAO_RECUPERADA.texto())
        )
    }

    @Test
    fun `pelo caminho - a excecao de conflito da restauracao carrega a frase de antes`() {
        val erro = RestauracaoEmConflito(ConflitoIntervalo(ponto(), TipoPonto.ENTRADA, 2))

        assertEquals("Não restaurado: já há um ponto às 12:46 (menos de 5 min).", textos.de(erro.texto))
    }

    @Test
    fun `pelo caminho - excluir sem motivo devolve as duas frases de validacao`() = runTest {
        val useCase = ExcluirPontoUseCase(
            mockk(relaxed = true), mockk(relaxed = true), mockk(relaxed = true), Gson(), mockk(relaxed = true)
        )

        val resultado = useCase(ExcluirPontoUseCase.Parametros(1, "")) as ExcluirPontoUseCase.Resultado.Validacao

        // Como a Home e a edição mostram: uma frase por linha.
        assertEquals(
            "O motivo da exclusão é obrigatório\nO motivo deve ter pelo menos 5 caracteres",
            resultado.erros.joinToString("\n") { textos.de(it) }
        )
    }

    @Test
    fun `pelo caminho - falha ao excluir mostra a causa`() = runTest {
        val pontos = mockk<PontoRepository>()
        coEvery { pontos.buscarPorId(1) } throws IllegalStateException("banco")
        val useCase = ExcluirPontoUseCase(pontos, mockk(relaxed = true), mockk(relaxed = true), Gson(), mockk(relaxed = true))

        val resultado = useCase(ExcluirPontoUseCase.Parametros(1, "engano")) as ExcluirPontoUseCase.Resultado.Erro

        assertEquals("Erro ao excluir ponto: banco", textos.de(resultado.texto))
    }

    @Test
    fun `pelo caminho - apagar de vez e restaurar mostram na Lixeira as frases de antes`() = runTest {
        val pontos = mockk<PontoRepository>(relaxed = true)
        coEvery { pontos.buscarPorIdIncluindoDeletados(7) } returns null
        coEvery { pontos.buscarPorIdIncluindoDeletados(8) } returns ponto(id = 8, excluido = false)
        val apagar = ExcluirPontoPermanenteUseCase(pontos, mockk(relaxed = true), mockk(relaxed = true), Gson())
        val restaurar = RestaurarPontoUseCase(
            pontos, mockk(relaxed = true), mockk(relaxed = true), Gson(), mockk(relaxed = true)
        )

        // A Lixeira monta "Erro ao excluir: …" e "Erro ao restaurar: …" com textos.deFalha.
        fun naLixeira(recurso: Int, resultado: Result<*>) =
            context.getString(recurso, textos.deFalha(resultado.exceptionOrNull()!!))

        assertEquals("Erro ao excluir: Ponto não encontrado: 7", naLixeira(R.string.lix_erro_excluir, apagar(7)))
        assertEquals("Erro ao excluir: Ponto não está na lixeira", naLixeira(R.string.lix_erro_excluir, apagar(8)))
        assertEquals("Erro ao restaurar: Ponto não encontrado: 7", naLixeira(R.string.lix_erro_restaurar, restaurar(7)))
        assertEquals("Erro ao restaurar: Ponto não está na lixeira", naLixeira(R.string.lix_erro_restaurar, restaurar(8)))
    }

    @Test
    fun `sobra do PR 18 - o tipo do proximo ponto e do conflito tem o rotulo que a frase fixa tinha`() {
        // Frase fixa que `ProximoPonto.descricao` e `proximoPontoDescricao` davam (apagados no PR 31, sem leitor):
        // literais copiados de TipoPonto.kt:73 antes de sair.
        fun fraseAntiga(quantidade: Int) = if (quantidade % 2 == 0) "Entrada" else "Saída"
        // Cartão do próximo ponto, barra e modal de registrar: antes ProximoPonto.descricao; agora o rótulo do tipo.
        (0..9).forEach { quantidade ->
            val proximo = DeterminarProximoTipoPontoUseCase()(List(quantidade) { ponto(id = it + 1L) })
            assertEquals(fraseAntiga(quantidade), context.getString(proximo.tipo.rotuloRes()))
            // Aviso de intervalo mínimo e mensagem de registro: antes proximoPontoDescricao(indice).
            assertEquals(fraseAntiga(quantidade), textos.de(TipoPonto.getTipoPorIndice(quantidade).texto()))
        }
    }
}
