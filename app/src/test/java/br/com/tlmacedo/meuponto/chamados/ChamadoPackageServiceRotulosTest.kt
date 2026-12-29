package br.com.tlmacedo.meuponto.chamados

import android.content.Context
import br.com.tlmacedo.meuponto.core.texto.resolvedorDeTeste
import br.com.tlmacedo.meuponto.data.service.chamado.ChamadoDeviceInfoCollector
import br.com.tlmacedo.meuponto.data.service.chamado.ChamadoPackageParams
import br.com.tlmacedo.meuponto.data.service.chamado.ChamadoPackageService
import br.com.tlmacedo.meuponto.domain.model.Usuario
import br.com.tlmacedo.meuponto.domain.model.chamado.CategoriaChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.PrioridadeChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.RelatoSaida
import br.com.tlmacedo.meuponto.util.logging.AppLogCollector
import br.com.tlmacedo.meuponto.util.security.ChamadoSyncHasher
import com.google.common.truth.Truth.assertThat
import io.mockk.mockk
import org.junit.Test
import java.time.LocalDateTime

/**
 * O pacote do chamado é lido pelo Desktop e pelo backend: os rótulos de categoria e prioridade que entram
 * nele (chamado.md e relato) têm de sair em pt-BR, iguais aos de antes da C-88, para toda constante.
 * Os rótulos esperados são os literais que estavam em `Chamado.kt`.
 */
class ChamadoPackageServiceRotulosTest {

    private val service = ChamadoPackageService(
        context = mockk<Context>(relaxed = true),
        syncHasher = mockk<ChamadoSyncHasher>(relaxed = true),
        appLogCollector = mockk<AppLogCollector>(relaxed = true),
        deviceInfoCollector = mockk<ChamadoDeviceInfoCollector>(relaxed = true),
        textosPtBr = resolvedorDeTeste()
    )

    private val categorias = mapOf(
        CategoriaChamado.BUG to "Erro / Bug",
        CategoriaChamado.SUGESTAO to "Sugestão",
        CategoriaChamado.SUPORTE to "Suporte",
        CategoriaChamado.DUVIDA to "Dúvida",
        CategoriaChamado.DESEMPENHO to "Desempenho",
        CategoriaChamado.OUTRO to "Outro",
        CategoriaChamado.SUPORTE_TECNICO to "Suporte Técnico",
    )

    private val prioridades = mapOf(
        PrioridadeChamado.BAIXA to "Baixa",
        PrioridadeChamado.MEDIA to "Média",
        PrioridadeChamado.ALTA to "Alta",
        PrioridadeChamado.CRITICA to "Crítica",
    )

    @Test
    fun `chamado md traz as linhas de categoria e prioridade inteiras em pt-BR`() {
        assertThat(categorias.keys).containsExactlyElementsIn(CategoriaChamado.entries)
        assertThat(prioridades.keys).containsExactlyElementsIn(PrioridadeChamado.entries)

        categorias.forEach { (categoria, rotuloCategoria) ->
            prioridades.forEach { (prioridade, rotuloPrioridade) ->
                val linhas = invocar<String>("criarChamadoMd", params(categoria, prioridade)).lines()

                assertThat(linhas.subList(0, 9)).containsExactly(
                    "# Chamado: CHM-20260523-92595894",
                    "",
                    "## Informações Gerais",
                    "- **Título**: play store não atualiza",
                    "- **Categoria**: $rotuloCategoria",
                    "- **Prioridade**: $rotuloPrioridade",
                    "- **Status Atual**: CHAMADO_USUARIO",
                    "- **Criado em**: 2026-05-23T10:15",
                    "",
                ).inOrder()
            }
        }
    }

    @Test
    fun `relato traz os rotulos de categoria e prioridade em pt-BR ao lado do nome da constante`() {
        categorias.forEach { (categoria, rotuloCategoria) ->
            prioridades.forEach { (prioridade, rotuloPrioridade) ->
                val relato = invocar<RelatoSaida>("criarRelato", params(categoria, prioridade)).chamado

                assertThat(relato.categoria).isEqualTo(categoria.name)
                assertThat(relato.categoriaLabel).isEqualTo(rotuloCategoria)
                assertThat(relato.prioridade).isEqualTo(prioridade.name)
                assertThat(relato.prioridadeLabel).isEqualTo(rotuloPrioridade)
            }
        }
    }

    private fun params(categoria: CategoriaChamado, prioridade: PrioridadeChamado) = ChamadoPackageParams(
        identificador = "CHM-20260523-92595894",
        titulo = "play store não atualiza",
        descricao = "A loja não oferece a versão nova.",
        passosParaReproduzir = null,
        categoria = categoria,
        prioridade = prioridade,
        usuario = Usuario(id = "u1", nome = "Pessoa de Teste", email = "pessoa@exemplo.com"),
        anexos = emptyList(),
        criadoEm = LocalDateTime.of(2026, 5, 23, 10, 15),
    )

    @Suppress("UNCHECKED_CAST")
    private fun <T> invocar(nome: String, params: ChamadoPackageParams): T {
        val metodo = service::class.java.getDeclaredMethod(nome, ChamadoPackageParams::class.java)
        metodo.isAccessible = true
        return metodo.invoke(service, params) as T
    }
}
