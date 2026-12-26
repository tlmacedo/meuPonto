package br.com.tlmacedo.meuponto.presentation.screen.ferias.ciclo

import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.presentation.screen.home.recursosDeArquivo
import br.com.tlmacedo.meuponto.domain.model.ferias.CicloFerias
import br.com.tlmacedo.meuponto.domain.model.ferias.FaltaDoCiclo
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.LocalDate

class TextosFaltasCicloTest {

    private val res = recursosDeArquivo()

    private val unica = FaltaDoCiclo(1, LocalDate.of(2026, 4, 21), LocalDate.of(2026, 4, 21), 1, "Falta abater e usar banco de horas")
    private val tres = FaltaDoCiclo(2, LocalDate.of(2026, 4, 21), LocalDate.of(2026, 4, 23), 3, null)

    @Test fun `titulo e subtitulo trazem o periodo aquisitivo`() {
        val c = CicloFerias(
            id = 1, empregoId = 1, numero = 1, inicioAquisitivo = LocalDate.of(2025, 11, 10),
            fimAquisitivo = LocalDate.of(2026, 11, 9), fimConcessivo = LocalDate.of(2027, 11, 9)
        )
        assertThat(res.getString(R.string.ferias_faltas_titulo)).isEqualTo("Faltas do período aquisitivo")
        assertThat(TextosFaltasCiclo.subtitulo(res, c)).isEqualTo("10/11/2025 a 09/11/2026 · só faltas injustificadas contam")
    }

    @Test fun `linha de um dia mostra data e dia da semana em portugues`() {
        assertThat(TextosFaltasCiclo.rotulo(res, unica)).isEqualTo("21/04/2026 · terça-feira")
    }

    @Test fun `linha de varios dias mostra o intervalo e a quantidade`() {
        assertThat(TextosFaltasCiclo.rotulo(res, tres)).isEqualTo("21/04 a 23/04 · 3 dias")
    }

    @Test fun `descricao de acessibilidade usa o primeiro dia`() {
        assertThat(TextosFaltasCiclo.descricaoAbrir(res, tres)).isEqualTo("Abrir o dia 21/04/2026")
    }

    @Test fun `total usa singular e plural`() {
        assertThat(TextosFaltasCiclo.total(res, 1)).isEqualTo("Total: 1 dia")
        assertThat(TextosFaltasCiclo.total(res, 4)).isEqualTo("Total: 4 dias")
    }

    @Test fun `aviso de ajuste manual so existe com ajuste`() {
        assertThat(TextosFaltasCiclo.avisoAjuste(res, null)).isNull()
        assertThat(TextosFaltasCiclo.avisoAjuste(res, 5))
            .isEqualTo("Você ajustou a contagem manualmente para 5; esse número vale no lugar da lista.")
    }
}
