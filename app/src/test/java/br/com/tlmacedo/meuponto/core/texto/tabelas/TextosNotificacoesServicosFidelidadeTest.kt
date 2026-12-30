package br.com.tlmacedo.meuponto.core.texto.tabelas

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import br.com.tlmacedo.meuponto.R
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Fidelidade dos textos das notificações montadas pelos serviços (C-88, PR 26): cada recurso é igual, caractere a
 * caractere, ao literal que estava no código antes da migração (copiado de `tools/check_textos.sh --listar`).
 * Esses arquivos leem o recurso direto com `context.getString`, sem chave; por isso não há tabela aqui.
 * São 49 literais em 46 recursos: três pares de literais viraram uma frase só e "Tudo bem" estava em dois arquivos.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "pt-rBR")
class TextosNotificacoesServicosFidelidadeTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    private fun texto(id: Int, vararg args: Any): String = context.getString(id, *args)

    @Test
    fun `SistemaNotificacaoService - canais`() {
        assertEquals("Alertas do Sistema", texto(R.string.dom_notificacoes_servicos_canal_sistema_nome))
        assertEquals(
            "Progresso do Backup na Nuvem",
            texto(R.string.dom_notificacoes_servicos_canal_backup_progresso_nome)
        )
        assertEquals(
            "Alertas críticos sobre o funcionamento do aplicativo",
            texto(R.string.dom_notificacoes_servicos_canal_sistema_descricao)
        )
        assertEquals(
            "Indica que um backup na nuvem está em andamento em segundo plano",
            texto(R.string.dom_notificacoes_servicos_canal_backup_progresso_descricao)
        )
    }

    @Test
    fun `SistemaNotificacaoService - backup e chamado`() {
        assertEquals("Meu Ponto", texto(R.string.dom_notificacoes_servicos_backup_progresso_titulo))
        val detalhes = "sem rede"
        assertEquals(
            "Não foi possível realizar o backup: $detalhes. Verifique sua conexão ou conta Google.",
            texto(R.string.dom_notificacoes_servicos_backup_erro_mensagem, detalhes)
        )
        assertEquals("Falha no Backup na Nuvem", texto(R.string.dom_notificacoes_servicos_backup_erro_titulo))
        val identificador = "CHM-1A2B3C4D"
        val statusAnterior = "ABERTO"
        val statusNovo = "EM_ANALISE"
        // Linha 117 ("Chamado $identificador: ") e a continuação sem letras ("$statusAnterior → $statusNovo").
        assertEquals(
            "Chamado $identificador: " + "$statusAnterior → $statusNovo",
            texto(
                R.string.dom_notificacoes_servicos_chamado_status_mensagem,
                identificador,
                statusAnterior,
                statusNovo
            )
        )
        assertEquals("Atualização de Chamado", texto(R.string.dom_notificacoes_servicos_chamado_status_titulo))
    }

    @Test
    fun `LembreteNotificacaoService - canais`() {
        assertEquals("Lembretes de Ponto", texto(R.string.dom_notificacoes_servicos_canal_lembretes_nome))
        assertEquals("Alertas de Jornada", texto(R.string.dom_notificacoes_servicos_canal_alertas_nome))
        assertEquals(
            "Lembretes para registrar ponto no horário certo",
            texto(R.string.dom_notificacoes_servicos_canal_lembretes_descricao)
        )
        assertEquals(
            "Alertas sobre jornada, saldo e metas",
            texto(R.string.dom_notificacoes_servicos_canal_alertas_descricao)
        )
    }

    @Test
    fun `LembreteNotificacaoService - lembretes de horario`() {
        val apelido = "Thi"
        assertEquals("Hora de começar", texto(R.string.dom_notificacoes_servicos_hora_comeca_titulo))
        assertEquals(
            "Bom dia $apelido, vamos começar a trabalhar!",
            texto(R.string.dom_notificacoes_servicos_hora_comeca_mensagem, apelido)
        )
        assertEquals("Hora do intervalo", texto(R.string.dom_notificacoes_servicos_hora_intervalo_titulo))
        assertEquals(
            "Olá $apelido, lembrando você, para não esquecer de se alimentar",
            texto(R.string.dom_notificacoes_servicos_hora_intervalo_mensagem, apelido)
        )
        assertEquals("Hora de retornar", texto(R.string.dom_notificacoes_servicos_hora_retornar_titulo))
        assertEquals(
            "Avise-me quando o tempo de intervalo estiver completo.",
            texto(R.string.dom_notificacoes_servicos_hora_retornar_mensagem)
        )
        assertEquals(
            "Você ultrapassou o horário previsto de saída. Não se esqueça de bater o ponto!",
            texto(R.string.dom_notificacoes_servicos_hora_ir_casa_atrasado)
        )
        assertEquals(
            "Avise-me quando a carga horária estiver completa.",
            texto(R.string.dom_notificacoes_servicos_hora_ir_casa_mensagem)
        )
        assertEquals("Hora de ir para casa", texto(R.string.dom_notificacoes_servicos_hora_ir_casa_titulo))
        // Estava em dois pontos (LembreteNotificacaoService 355 e AlertaJornadaESaldoWorker 55).
        assertEquals("Tudo bem", texto(R.string.dom_notificacoes_servicos_apelido_padrao))
    }

    @Test
    fun `LembreteNotificacaoService - saldo e metas`() {
        assertEquals("Saldo mensal positivo", texto(R.string.dom_notificacoes_servicos_saldo_mensal_titulo))
        assertEquals(
            "O saldo do mês ficou positivo — parabéns!",
            texto(R.string.dom_notificacoes_servicos_saldo_mensal_mensagem)
        )
        assertEquals("Meta semanal cumprida", texto(R.string.dom_notificacoes_servicos_meta_semanal_titulo))
        assertEquals(
            "Você atingiu a meta semanal de horas — ótimo trabalho!",
            texto(R.string.dom_notificacoes_servicos_meta_semanal_mensagem)
        )
        assertEquals("Meta mensal cumprida", texto(R.string.dom_notificacoes_servicos_meta_mensal_titulo))
        assertEquals(
            "Você atingiu a meta mensal de horas — parabéns!",
            texto(R.string.dom_notificacoes_servicos_meta_mensal_mensagem)
        )
    }

    @Test
    fun `LembreteNotificacaoService - reserva do catalogo de mensagens`() {
        assertEquals("Banco de horas positivo", texto(R.string.dom_notificacoes_servicos_banco_positivo_titulo))
        assertEquals(
            "O banco de horas ficou positivo.",
            texto(R.string.dom_notificacoes_servicos_banco_positivo_mensagem)
        )
        // Com 1 a frase continua "1 minutos", como antes: não é plural.
        for (minutosAntecedencia in listOf(1, 15)) {
            assertEquals(
                "Faltam $minutosAntecedencia minutos para atingir o turno máximo de trabalho.",
                texto(R.string.dom_notificacoes_servicos_turno_maximo_faltam, minutosAntecedencia)
            )
            assertEquals(
                "Faltam $minutosAntecedencia minutos para atingir a jornada máxima diária.",
                texto(R.string.dom_notificacoes_servicos_jornada_maxima_faltam, minutosAntecedencia)
            )
        }
        assertEquals(
            "O turno máximo de trabalho foi excedido.",
            texto(R.string.dom_notificacoes_servicos_turno_maximo_excedido)
        )
        assertEquals("Turno máximo de trabalho", texto(R.string.dom_notificacoes_servicos_turno_maximo_titulo))
        assertEquals(
            "A jornada máxima de trabalho foi excedida.",
            texto(R.string.dom_notificacoes_servicos_jornada_maxima_excedida)
        )
        assertEquals("Jornada máxima excedida", texto(R.string.dom_notificacoes_servicos_jornada_maxima_titulo))
    }

    @Test
    fun `NotificarTransicaoCicloUseCase - ciclo fechado`() {
        assertEquals("Ciclo do Banco de Horas", texto(R.string.dom_notificacoes_servicos_canal_ciclo_nome))
        assertEquals(
            "Notificações sobre fechamentos de ciclo do banco de horas",
            texto(R.string.dom_notificacoes_servicos_canal_ciclo_descricao)
        )
        assertEquals(
            "Ciclo do Banco de Horas Fechado",
            texto(R.string.dom_notificacoes_servicos_ciclo_fechado_titulo)
        )
        val quantidade = 3
        assertEquals(
            "$quantidade Ciclos do Banco de Horas Fechados",
            texto(R.string.dom_notificacoes_servicos_ciclos_fechados_titulo, quantidade)
        )
        val inicio = "01/01/2026"
        val fim = "30/06/2026"
        val saldo = "+05:30"
        // Linhas 82 e 88, que eram dois append seguidos.
        assertEquals(
            "Período: $inicio ~ $fim" + "\nSaldo final: $saldo",
            texto(R.string.dom_notificacoes_servicos_ciclo_fechado_mensagem, inicio, fim, saldo)
        )
        // Linhas 90 e 91, que eram dois append seguidos.
        assertEquals(
            "Foram realizados $quantidade fechamentos automáticos." + "\nToque para ver detalhes.",
            texto(R.string.dom_notificacoes_servicos_ciclos_fechados_mensagem, quantidade)
        )
    }

    @Test
    fun `MeuPontoFirebaseMessagingService - mensagens remotas`() {
        assertEquals("Atualizações de Chamados", texto(R.string.dom_notificacoes_servicos_canal_chamados_nome))
        assertEquals(
            "Notificações sobre atualizações de status de chamados",
            texto(R.string.dom_notificacoes_servicos_canal_chamados_descricao)
        )
        assertEquals("MeuPonto", texto(R.string.dom_notificacoes_servicos_remota_titulo_padrao))
    }
}
