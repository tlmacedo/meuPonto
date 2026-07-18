package br.com.tlmacedo.meuponto.util

import br.com.tlmacedo.meuponto.data.local.database.entity.HistoricoChamadoEntity
import br.com.tlmacedo.meuponto.data.mapper.toDomainOrNull
import br.com.tlmacedo.meuponto.domain.model.chamado.StatusChamado
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class ChamadoStatusParserTest {

    @Test
    fun `aceita status canonicos com caixa e espacos diferentes`() {
        assertThat(ChamadoStatusParser.parse("  em análise  "))
            .isEqualTo(StatusChamado.EM_ANALISE)
        assertThat(ChamadoStatusParser.parse("aguardando-validacao-usuario"))
            .isEqualTo(StatusChamado.AGUARDANDO_VALIDACAO_USUARIO)
    }

    @Test
    fun `mapeia todos os aliases historicos para status canonicos`() {
        val aliases = mapOf(
            "FECHADO" to StatusChamado.RESOLVIDO,
            "SOLUCAO_INSTALADA_AGUARDANDO_TESTE" to StatusChamado.AGUARDANDO_VALIDACAO_USUARIO,
            "AGUARDANDO_VALIDACAO" to StatusChamado.AGUARDANDO_VALIDACAO_USUARIO,
            "CORRIGIDO_AGUARDANDO_RELEASE" to StatusChamado.RESOLVIDO_AGUARDANDO_VERSAO,
            "RESOLVIDO_AGUARDANDO_PUBLICACAO_VERSAO" to StatusChamado.RESOLVIDO_AGUARDANDO_VERSAO,
            "RETORNO_DISPONIVEL" to StatusChamado.RESOLVIDO_AGUARDANDO_VERSAO,
            "RECEBIDO" to StatusChamado.ENVIADO_PARA_EQUIPE,
            "EM_TRIAGEM" to StatusChamado.ENVIADO_PARA_EQUIPE,
        )

        aliases.forEach { (raw, esperado) ->
            assertThat(ChamadoStatusParser.parse("  ${raw.lowercase()}  ")).isEqualTo(esperado)
            assertThat(ChamadoStatusParser.canonicalName(raw)).isEqualTo(esperado.name)
        }
    }

    @Test
    fun `nulo vazio e desconhecido nao recebem status incorreto`() {
        assertThat(ChamadoStatusParser.parse(null)).isNull()
        assertThat(ChamadoStatusParser.parse("  ")).isNull()
        assertThat(ChamadoStatusParser.parse("STATUS_QUE_NAO_EXISTE")).isNull()
    }

    @Test
    fun `historico fechado vira resolvido preservando os demais dados`() {
        val entity = HistoricoChamadoEntity(
            id = 91,
            chamadoId = 12,
            chamadoIdentificador = "CHM-12",
            statusAnterior = "RESOLVIDO",
            statusNovo = "FECHADO",
            mensagem = "Chamado fechado pelo usuário.",
            autor = "Sistema",
            criadoEm = "2026-05-25T14:35:47.588784",
        )

        val result = entity.toDomainOrNull()

        assertThat(result).isNotNull()
        assertThat(result!!.id).isEqualTo(91)
        assertThat(result.chamadoId).isEqualTo(12)
        assertThat(result.statusAnterior).isEqualTo(StatusChamado.RESOLVIDO)
        assertThat(result.statusNovo).isEqualTo(StatusChamado.RESOLVIDO)
        assertThat(result.mensagem).isEqualTo("Chamado fechado pelo usuário.")
        assertThat(result.autor).isEqualTo("Sistema")
        assertThat(result.criadoEm.toString()).isEqualTo("2026-05-25T14:35:47.588784")
    }

    @Test
    fun `historico realmente desconhecido fica fora apenas da projecao`() {
        val entity = HistoricoChamadoEntity(
            id = 92,
            chamadoId = 12,
            chamadoIdentificador = "CHM-12",
            statusNovo = "STATUS_FUTURO_NAO_SUPORTADO",
            mensagem = "Registro bruto deve permanecer no banco.",
            autor = "Sistema",
            criadoEm = "2026-05-25T14:35:47",
        )

        assertThat(entity.toDomainOrNull()).isNull()
        assertThat(entity.statusNovo).isEqualTo("STATUS_FUTURO_NAO_SUPORTADO")
    }
}
