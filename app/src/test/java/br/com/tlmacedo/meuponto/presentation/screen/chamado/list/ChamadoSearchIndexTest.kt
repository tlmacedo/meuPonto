package br.com.tlmacedo.meuponto.presentation.screen.chamado.list

import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.core.texto.resolvedorDeTeste
import br.com.tlmacedo.meuponto.domain.model.chamado.CategoriaChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.Chamado
import br.com.tlmacedo.meuponto.domain.model.chamado.HistoricoChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.PrioridadeChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.StatusChamado
import br.com.tlmacedo.meuponto.domain.texto.texto
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.LocalDateTime

class ChamadoSearchIndexTest {

    private val agora = LocalDateTime.of(2026, 7, 18, 0, 30, 15)

    // Rótulos reais do app em pt-BR (C-88): a busca casa com o texto que a pessoa vê.
    private val textos = resolvedorDeTeste()

    private fun pesquisar(
        chamados: List<Chamado>,
        historicos: Map<Long, List<HistoricoChamado>>,
        query: String,
    ) = pesquisarChamados(chamados, historicos, query) { textos.de(it.texto()) }

    @Test
    fun `normaliza acentos e encontra termos parciais em campos diferentes`() {
        val chamado = chamado(
            id = 1,
            titulo = "Ausência no histórico",
            descricao = "Falha ao consultar o espelho mensal",
        )

        val resultado = pesquisar(listOf(chamado), emptyMap(), "ausen hist mens")

        assertThat(resultado.map { it.chamado.id }).containsExactly(1L)
        assertThat(resultado.single().camposEncontrados).containsAtLeast(R.string.chamado_busca_campo_titulo, R.string.chamado_busca_campo_descricao)
    }

    @Test
    fun `prioriza identificador e titulo antes da descricao`() {
        val porId = chamado(id = 1, identificador = "CHM-BACKUP-001", titulo = "Outro")
        val porTitulo = chamado(id = 2, titulo = "Backup automático")
        val porDescricao = chamado(id = 3, titulo = "Outro", descricao = "Falha no backup")

        val resultado =
            pesquisar(listOf(porDescricao, porTitulo, porId), emptyMap(), "backup")

        assertThat(resultado.map { it.chamado.id }).containsExactly(1L, 2L, 3L).inOrder()
    }

    @Test
    fun `pesquisa resposta analise historico anexo status versao e solicitante`() {
        val chamado = chamado(
            id = 9,
            status = StatusChamado.RESOLVIDO_AGUARDANDO_VERSAO,
            resposta = "Correção liberada para homologação",
            analise = """{"causaRaiz":"cálculo de jornada","token":"nao-indexar-987"}""",
            anexos = arrayListOf("/dados/internos/evidencia-ferias.jpg"),
            versao = "1.2.25",
            usuarioNome = "Márcia Oliveira",
        )
        val historico = HistoricoChamado(
            chamadoId = 9,
            statusAnterior = StatusChamado.EM_ANALISE,
            statusNovo = StatusChamado.RESOLVIDO_AGUARDANDO_VERSAO,
            mensagem = "Validado pelo técnico João",
            autor = "suporte",
            criadoEm = agora,
        )

        assertEncontrado(chamado, historico, "homologacao")
        assertEncontrado(chamado, historico, "calculo jornada")
        assertEncontrado(chamado, historico, "tecnico joao")
        assertEncontrado(chamado, historico, "evidencia ferias")
        assertEncontrado(chamado, historico, "publicacao versao")
        assertEncontrado(chamado, historico, "1 2 25")
        assertEncontrado(chamado, historico, "marcia")
        assertThat(
            pesquisar(
                listOf(chamado),
                mapOf(9L to listOf(historico)),
                "nao indexar 987"
            )
        )
            .isEmpty()
    }

    @Test
    fun `json tecnico invalido nao interrompe a pesquisa`() {
        val chamado = chamado(id = 4, analise = "causa raiz: cache inconsistente {oops")

        val resultado = pesquisar(listOf(chamado), emptyMap(), "cache inconsistente")

        assertThat(resultado).hasSize(1)
        assertThat(resultado.single().camposEncontrados).contains(R.string.chamado_busca_campo_analise)
    }

    @Test
    fun `deduplica pelo id e usa desempate estavel por atualizacao e identificador`() {
        val duplicadoAntigo = chamado(id = 7, identificador = "CHM-007-A", titulo = "Backup")
        val duplicadoNovo = duplicadoAntigo.copy(
            identificador = "CHM-007-B",
            atualizadoEm = agora.plusHours(1),
        )
        val outro =
            chamado(id = 8, identificador = "CHM-008", titulo = "Backup", atualizadoEm = agora)

        val resultado =
            pesquisar(listOf(duplicadoAntigo, outro, duplicadoNovo), emptyMap(), "backup")

        assertThat(resultado.map { it.chamado.id }).containsExactly(7L, 8L)
        assertThat(resultado.first().chamado.identificador).isEqualTo("CHM-007-B")
    }

    @Test
    fun `filtros avancados restringem o conjunto antes da pesquisa`() {
        val bug = chamado(id = 1, titulo = "Backup", categoria = CategoriaChamado.BUG)
        val suporte = chamado(id = 2, titulo = "Backup", categoria = CategoriaChamado.SUPORTE)
        val filtrados = filtrarChamados(
            listOf(bug, suporte),
            ChamadoListFiltros(categorias = setOf(CategoriaChamado.BUG)),
            agora,
        )

        val resultado = pesquisar(filtrados, emptyMap(), "backup")

        assertThat(resultado.map { it.chamado.id }).containsExactly(1L)
    }

    private fun assertEncontrado(
        chamado: Chamado,
        historico: HistoricoChamado,
        query: String,
    ) {
        assertThat(
            pesquisar(
                listOf(chamado),
                mapOf(chamado.id to listOf(historico)),
                query
            )
        )
            .hasSize(1)
    }

    private fun chamado(
        id: Long,
        identificador: String = "CHM-20260718-$id",
        titulo: String = "Chamado de teste",
        descricao: String = "Descrição comum",
        categoria: CategoriaChamado = CategoriaChamado.SUGESTAO,
        status: StatusChamado = StatusChamado.ENVIADO_PARA_EQUIPE,
        resposta: String? = null,
        analise: String? = null,
        anexos: ArrayList<String>? = null,
        versao: String? = null,
        usuarioNome: String = "Usuário Teste",
        atualizadoEm: LocalDateTime = agora,
    ) = Chamado(
        id = id,
        identificador = identificador,
        titulo = titulo,
        descricao = descricao,
        categoria = categoria,
        prioridade = PrioridadeChamado.MEDIA,
        status = status,
        empregoId = null,
        usuarioEmail = "usuario@example.com",
        usuarioNome = usuarioNome,
        resposta = resposta,
        anexos = anexos,
        criadoEm = agora.minusDays(1),
        atualizadoEm = atualizadoEm,
        analiseTecnicaJson = analise,
        solucaoDisponivelVersionName = versao,
    )
}
