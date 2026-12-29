package br.com.tlmacedo.meuponto.core.texto.tabelas

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import br.com.tlmacedo.meuponto.core.texto.ResolvedorTextos
import br.com.tlmacedo.meuponto.core.texto.rotulos.rotuloRes
import br.com.tlmacedo.meuponto.domain.model.chamado.CategoriaChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.PrioridadeChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.StatusChamado
import br.com.tlmacedo.meuponto.domain.texto.ChaveTexto
import br.com.tlmacedo.meuponto.domain.texto.texto
import br.com.tlmacedo.meuponto.domain.usecase.chamado.TextoChamado
import br.com.tlmacedo.meuponto.domain.usecase.chamado.TextoChamadoDados
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Fidelidade dos textos de domínio do chamado (C-88): cada frase resolvida é igual, caractere a caractere, ao
 * literal que estava em `domain/` antes da migração (copiado de `tools/check_textos.sh --listar`). São 51
 * literais: 29 de frase (em 25 comparações, porque quatro frases eram dois literais concatenados) e 22 rótulos.
 * O comentário de cada asserção diz o arquivo e a linha de origem.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "pt-rBR")
class TextosChamadoFidelidadeTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val textos = ResolvedorTextos(
        context,
        setOf(
            TabelaTextosChamado,
            TabelaTextosChamadoDados,
            TabelaCategoriasChamado,
            TabelaPrioridadesChamado,
            TabelaStatusChamado,
        )
    )

    private fun frase(chave: ChaveTexto, vararg args: Any): String = textos.de(chave.texto(*args))

    @Test
    fun `gerar pacote`() {
        // ExportarPacoteChamadoUseCase.kt:21 (chave reaproveitada do PR 12)
        assertEquals("Chamado não encontrado.", frase(TextoChamadoDados.CHAMADO_NAO_ENCONTRADO))
        // ExportarPacoteChamadoUseCase.kt:23
        assertEquals("Nenhum usuário encontrado no aplicativo.", frase(TextoChamado.USUARIO_NAO_ENCONTRADO))
    }

    @Test
    fun `gerar resposta`() {
        // ExportarRespostaChamadoUseCase.kt:43 (chave reaproveitada do PR 12)
        assertEquals("Chamado não encontrado.", frase(TextoChamadoDados.CHAMADO_NAO_ENCONTRADO))
        // ExportarRespostaChamadoUseCase.kt:52 e :53 (dois literais concatenados; o status entra pelo rótulo)
        assertEquals(
            "Este chamado não permite resposta do usuário neste momento " +
                "(status atual: Resolvido, aguardando publicação da versão).",
            frase(TextoChamado.RESPOSTA_NAO_PERMITIDA, StatusChamado.RESOLVIDO_AGUARDANDO_VERSAO.texto())
        )
        // ExportarRespostaChamadoUseCase.kt:61 e :62
        assertEquals(
            "Este chamado não possui token de sincronização. " +
                "Pode ser um chamado antigo criado antes desta funcionalidade.",
            frase(TextoChamado.SEM_TOKEN_SINCRONIZACAO)
        )
        // ExportarRespostaChamadoUseCase.kt:68
        assertEquals("Nenhum usuário encontrado no aplicativo.", frase(TextoChamado.USUARIO_NAO_ENCONTRADO))
    }

    @Test
    fun `leitura do retorno no protocolo v2`() {
        // ImportarRespostaChamadoUseCase.kt:56
        assertEquals(
            "Este pacote é destinado ao aplicativo desktop da equipe técnica e não pode ser importado no Meu Ponto.",
            frase(TextoChamado.PACOTE_PARA_DESKTOP)
        )
        // ImportarRespostaChamadoUseCase.kt:63
        assertEquals(
            "Este pacote é destinado à equipe técnica e não pode ser importado no app Meu Ponto.",
            frase(TextoChamado.PACOTE_PARA_EQUIPE)
        )
        // ImportarRespostaChamadoUseCase.kt:67
        assertEquals("Tipo de pacote não suportado pelo Meu Ponto.", frase(TextoChamado.TIPO_PACOTE_NAO_SUPORTADO))
        // ImportarRespostaChamadoUseCase.kt:71
        assertEquals(
            "Este pacote é destinado à equipe técnica e não pode ser importado no app Meu Ponto.",
            frase(TextoChamado.PACOTE_PARA_EQUIPE)
        )
        // ImportarRespostaChamadoUseCase.kt:77
        assertEquals(
            "Arquivo de resposta corrompido ou incompleto. Solicite um novo envio à equipe de suporte.",
            frase(TextoChamado.RESPOSTA_CORROMPIDA)
        )
        // ImportarRespostaChamadoUseCase.kt:84
        assertEquals(
            "Arquivo de resposta corrompido ou incompleto. Solicite um novo envio à equipe de suporte.",
            frase(TextoChamado.RESPOSTA_CORROMPIDA)
        )
    }

    @Test
    fun `leitura do retorno no protocolo legado`() {
        // ImportarRespostaChamadoUseCase.kt:135
        assertEquals(
            "Arquivo de resposta corrompido ou incompleto. Solicite um novo envio à equipe de suporte.",
            frase(TextoChamado.RESPOSTA_CORROMPIDA)
        )
        // ImportarRespostaChamadoUseCase.kt:142 e :143
        assertEquals(
            "Tipo de documento inválido: este não é um arquivo de resposta do suporte. " +
                "Verifique se selecionou o arquivo correto.",
            frase(TextoChamado.TIPO_DOCUMENTO_INVALIDO)
        )
        // ImportarRespostaChamadoUseCase.kt:153 e :154
        assertEquals(
            "Versão do protocolo não suportada. Este arquivo de resposta requer uma versão mais recente do app. " +
                "Atualize o meuPonto e tente novamente.",
            frase(TextoChamado.VERSAO_PROTOCOLO_NAO_SUPORTADA)
        )
        // ImportarRespostaChamadoUseCase.kt:161
        assertEquals(
            "Arquivo de resposta corrompido: identificador ausente. Solicite um novo envio à equipe de suporte.",
            frase(TextoChamado.RESPOSTA_SEM_IDENTIFICADOR)
        )
        // ImportarRespostaChamadoUseCase.kt:163
        assertEquals(
            "Arquivo de resposta corrompido ou incompleto. Solicite um novo envio à equipe de suporte.",
            frase(TextoChamado.RESPOSTA_CORROMPIDA)
        )
        // ImportarRespostaChamadoUseCase.kt:165
        assertEquals(
            "Arquivo de resposta corrompido ou incompleto. Solicite um novo envio à equipe de suporte.",
            frase(TextoChamado.RESPOSTA_CORROMPIDA)
        )
        // ImportarRespostaChamadoUseCase.kt:170
        assertEquals(
            "Status inválido no arquivo de resposta. Solicite um novo envio à equipe de suporte.",
            frase(TextoChamado.STATUS_INVALIDO)
        )
    }

    @Test
    fun `aplicacao do retorno`() {
        val identificador = "CHM-20260523-92595894"
        // ImportarRespostaChamadoUseCase.kt:221
        assertEquals(
            "Este retorno pertence ao chamado ${identificador}, mas ele não existe neste aparelho.",
            frase(TextoChamado.RETORNO_DE_OUTRO_CHAMADO, identificador)
        )
        // ImportarRespostaChamadoUseCase.kt:233
        assertEquals(
            "Este retorno pertence ao chamado ${identificador}, mas ele não existe neste aparelho.",
            frase(TextoChamado.RETORNO_DE_OUTRO_CHAMADO, identificador)
        )
        // ImportarRespostaChamadoUseCase.kt:252
        assertEquals(
            "Este pacote não corresponde ao chamado original deste aparelho.",
            frase(TextoChamado.PACOTE_NAO_CORRESPONDE)
        )
        // ImportarRespostaChamadoUseCase.kt:267
        assertEquals(
            "Este pacote não corresponde ao chamado original deste aparelho.",
            frase(TextoChamado.PACOTE_NAO_CORRESPONDE)
        )
        // ImportarRespostaChamadoUseCase.kt:276
        assertEquals(
            "Este pacote já foi importado ou pertence a uma revisão anterior do chamado.",
            frase(TextoChamado.PACOTE_JA_IMPORTADO)
        )
        // ImportarRespostaChamadoUseCase.kt:283
        assertEquals(
            "Chamados fechados ou cancelados não aceitam novos retornos importados.",
            frase(TextoChamado.CHAMADO_FECHADO)
        )
    }

    @Test
    fun `rotulos da categoria`() {
        // Chamado.kt:83 a :89
        val esperado = mapOf(
            CategoriaChamado.BUG to "Erro / Bug",
            CategoriaChamado.SUGESTAO to "Sugestão",
            CategoriaChamado.SUPORTE to "Suporte",
            CategoriaChamado.DUVIDA to "Dúvida",
            CategoriaChamado.DESEMPENHO to "Desempenho",
            CategoriaChamado.OUTRO to "Outro",
            CategoriaChamado.SUPORTE_TECNICO to "Suporte Técnico",
        )
        assertEquals(CategoriaChamado.entries.toSet(), esperado.keys)
        esperado.forEach { (categoria, rotulo) ->
            assertEquals(rotulo, context.getString(categoria.rotuloRes()))
            assertEquals(rotulo, frase(categoria))
        }
    }

    @Test
    fun `rotulos da prioridade`() {
        // Chamado.kt:93 a :96
        val esperado = mapOf(
            PrioridadeChamado.BAIXA to "Baixa",
            PrioridadeChamado.MEDIA to "Média",
            PrioridadeChamado.ALTA to "Alta",
            PrioridadeChamado.CRITICA to "Crítica",
        )
        assertEquals(PrioridadeChamado.entries.toSet(), esperado.keys)
        esperado.forEach { (prioridade, rotulo) ->
            assertEquals(rotulo, context.getString(prioridade.rotuloRes()))
            assertEquals(rotulo, frase(prioridade))
        }
    }

    @Test
    fun `rotulos do status`() {
        // Chamado.kt:100 a :110
        val esperado = mapOf(
            StatusChamado.ABERTO to "Aberto",
            StatusChamado.PACOTE_EXPORTADO to "Pacote exportado",
            StatusChamado.ENVIADO_PARA_EQUIPE to "Enviado para equipe",
            StatusChamado.EM_ANALISE to "Em análise",
            StatusChamado.AGUARDANDO_USUARIO to "Aguardando usuário",
            StatusChamado.RESPONDIDO_PELO_USUARIO to "Respondido pelo usuário",
            StatusChamado.RESOLVIDO_AGUARDANDO_VERSAO to "Resolvido, aguardando publicação da versão",
            StatusChamado.AGUARDANDO_VALIDACAO_USUARIO to "Aguardando validação do usuário",
            StatusChamado.REABERTO to "Reaberto",
            StatusChamado.RESOLVIDO to "Resolvido",
            StatusChamado.CANCELADO to "Cancelado",
        )
        assertEquals(StatusChamado.entries.toSet(), esperado.keys)
        esperado.forEach { (status, rotulo) ->
            assertEquals(rotulo, context.getString(status.rotuloRes()))
            assertEquals(rotulo, frase(status))
        }
    }
}
