package br.com.tlmacedo.meuponto.domain.usecase.notificacao

import br.com.tlmacedo.meuponto.data.notificacao.CatalogoMensagensEmbutidoProvider
import br.com.tlmacedo.meuponto.domain.model.notificacao.CatalogoMensagensNotificacao
import br.com.tlmacedo.meuponto.domain.model.notificacao.TipoNotificacaoDia
import br.com.tlmacedo.meuponto.domain.model.notificacao.TipoNotificacaoPonto
import br.com.tlmacedo.meuponto.domain.model.notificacao.TomMensagensNotificacao
import br.com.tlmacedo.meuponto.domain.model.notificacao.VariaveisMensagemNotificacao
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.LocalDate
import kotlin.random.Random

class SelecionarMensagemNotificacaoUseCaseTest {

    private val useCase = SelecionarMensagemNotificacaoUseCase(CatalogoMensagensEmbutidoProvider)
    private val variaveis = VariaveisMensagemNotificacao(
        nome = "Thiago",
        horarioEntrada = "08:00",
        horarioSaidaIntervalo = "12:00",
        horarioVoltaIntervalo = "13:00",
        horarioSaida = "17:12",
        minutos = "10 minutos",
        saldoDia = "+00h 12min",
        saldoBanco = "00h 00min",
        tempoTrabalhado = "08h 12min",
        tempoRestante = "20 minutos",
        tempoIntervalo = "1h",
        limiteTurnoSemIntervalo = "6h",
        limiteJornadaDia = "10h",
        tempoDescansoEntreJornadas = "11h",
        proximaEntradaPermitida = "08:00",
        empresaApelido = "Meu Ponto"
    )

    @Test
    fun `todos os tipos possuem pelo menos oito mensagens completas`() {
        TipoNotificacaoPonto.entries.forEach { tipo ->
            val mensagens = CatalogoMensagensNotificacao.porTipo(tipo)

            assertThat(mensagens).hasSize(8)
            assertThat(mensagens.all { it.titulo.isNotBlank() }).isTrue()
            assertThat(mensagens.all { it.corpo.isNotBlank() }).isTrue()
            // O rótulo da ação saiu do domínio (C-88, PR 27): toda ação tem rótulo por construção (`when`
            // exaustivo em rotuloRes()) e o texto é conferido em TextosNotificacoesOrquestracaoFidelidadeTest.
        }
    }

    @Test
    fun `renderizacao substitui placeholders conhecidos`() {
        TipoNotificacaoPonto.entries.forEach { tipo ->
            val mensagem = useCase.selecionarEstavel(
                tipo = tipo,
                variaveis = variaveis,
                chave = "teste-$tipo"
            )

            assertThat(mensagem.titulo).doesNotContain("{")
            assertThat(mensagem.corpo).doesNotContain("{")
            assertThat(mensagem.titulo + mensagem.corpo).doesNotContain("}")
        }
    }

    @Test
    fun `variaveis ausentes usam fallback legivel`() {
        val mensagem = useCase.selecionarEstavel(
            tipo = TipoNotificacaoPonto.ENTRADA_NO_HORARIO,
            variaveis = VariaveisMensagemNotificacao(),
            chave = "fallback"
        )

        assertThat(mensagem.titulo).doesNotContain("{")
        assertThat(mensagem.corpo).doesNotContain("{")
        assertThat(mensagem.titulo).isNotEmpty()
        assertThat(mensagem.corpo).isNotEmpty()
    }

    @Test
    fun `selecao estavel nao muda para mesma chave`() {
        val primeira = useCase.selecionarEstavel(
            tipo = TipoNotificacaoPonto.SAIDA_CASA_ANTES,
            variaveis = variaveis,
            chave = useCase.chaveEstavel(
                LocalDate.of(2026, 5, 5),
                TipoNotificacaoPonto.SAIDA_CASA_ANTES,
                -10
            )
        )
        val segunda = useCase.selecionarEstavel(
            tipo = TipoNotificacaoPonto.SAIDA_CASA_ANTES,
            variaveis = variaveis,
            chave = useCase.chaveEstavel(
                LocalDate.of(2026, 5, 5),
                TipoNotificacaoPonto.SAIDA_CASA_ANTES,
                -10
            )
        )

        assertThat(segunda).isEqualTo(primeira)
    }

    @Test
    fun `selecao aleatoria e testavel com seed`() {
        val primeira = useCase.selecionarAleatoria(
            tipo = TipoNotificacaoPonto.SALDO_POSITIVO,
            variaveis = variaveis,
            random = Random(7)
        )
        val segunda = useCase.selecionarAleatoria(
            tipo = TipoNotificacaoPonto.SALDO_POSITIVO,
            variaveis = variaveis,
            random = Random(7)
        )

        assertThat(segunda).isEqualTo(primeira)
    }

    @Test
    fun `offset negativo zero e positivo mapeiam momento correto`() {
        assertThat(useCase.tipoParaLembrete(TipoNotificacaoDia.INICIO, -5))
            .isEqualTo(TipoNotificacaoPonto.ENTRADA_ANTES)
        assertThat(useCase.tipoParaLembrete(TipoNotificacaoDia.INICIO, 0))
            .isEqualTo(TipoNotificacaoPonto.ENTRADA_NO_HORARIO)
        assertThat(useCase.tipoParaLembrete(TipoNotificacaoDia.INICIO, 5))
            .isEqualTo(TipoNotificacaoPonto.ENTRADA_DEPOIS)

        assertThat(useCase.tipoParaLembrete(TipoNotificacaoDia.INTERVALO, -5))
            .isEqualTo(TipoNotificacaoPonto.SAIDA_INTERVALO_ANTES)
        assertThat(useCase.tipoParaLembrete(TipoNotificacaoDia.RETORNO, 0))
            .isEqualTo(TipoNotificacaoPonto.VOLTA_INTERVALO_NO_HORARIO)
        assertThat(useCase.tipoParaLembrete(TipoNotificacaoDia.SAIDA, 5))
            .isEqualTo(TipoNotificacaoPonto.SAIDA_CASA_DEPOIS)
    }

    @Test
    fun `aviso de descanso entre jornadas mapeia sempre para ENTRE_JORNADAS`() {
        listOf(-5, 0, 5).forEach { offset ->
            assertThat(useCase.tipoParaLembrete(TipoNotificacaoDia.ENTRE_JORNADAS, offset))
                .isEqualTo(TipoNotificacaoPonto.ENTRE_JORNADAS)
        }
    }

    @Test
    fun `modo serias nunca devolve mensagem engracada do catalogo embutido`() {
        val engracadas = CatalogoMensagensNotificacao.modelos
            .filter { it.tom == br.com.tlmacedo.meuponto.domain.model.notificacao.TomMensagem.ENGRACADO }
            .map { it.titulo }
            .toSet()
        TipoNotificacaoPonto.entries.forEach { tipo ->
            repeat(30) { i ->
                val m = useCase.selecionarEstavel(tipo, variaveis, "k$i", TomMensagensNotificacao.SERIAS)
                assertThat(engracadas.map { t -> t.replace("{nome}", "Thiago") })
                    .doesNotContain(m.titulo)
            }
        }
    }

    @Test
    fun `todo tipo continua devolvendo mensagem em qualquer preferencia de tom`() {
        TomMensagensNotificacao.entries.forEach { tom ->
            TipoNotificacaoPonto.entries.forEach { tipo ->
                val m = useCase.selecionarAleatoria(tipo, variaveis, Random(1), tom)
                assertThat(m.titulo).isNotEmpty()
                assertThat(m.corpo).isNotEmpty()
            }
        }
    }
}
