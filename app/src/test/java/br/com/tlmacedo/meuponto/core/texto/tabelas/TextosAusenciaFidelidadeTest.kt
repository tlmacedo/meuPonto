package br.com.tlmacedo.meuponto.core.texto.tabelas

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import br.com.tlmacedo.meuponto.core.texto.ResolvedorTextos
import br.com.tlmacedo.meuponto.core.texto.rotulos.dicaObservacaoRes
import br.com.tlmacedo.meuponto.core.texto.rotulos.exemploUsoRes
import br.com.tlmacedo.meuponto.core.texto.rotulos.explicacaoImpactoRes
import br.com.tlmacedo.meuponto.core.texto.rotulos.explicacaoRes
import br.com.tlmacedo.meuponto.core.texto.rotulos.impactoResumidoRes
import br.com.tlmacedo.meuponto.core.texto.rotulos.rotuloCurtoRes
import br.com.tlmacedo.meuponto.core.texto.rotulos.rotuloObservacaoRes
import br.com.tlmacedo.meuponto.core.texto.rotulos.rotuloRes
import br.com.tlmacedo.meuponto.core.texto.rotulos.rotuloTipoCompleto
import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoFolga
import br.com.tlmacedo.meuponto.domain.texto.paraLog
import br.com.tlmacedo.meuponto.domain.texto.texto
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

/**
 * Fidelidade dos textos de ausência (C-88, PR 15): cada texto resolvido é igual, caractere a caractere, ao
 * literal que estava no domínio antes da migração (`TipoAusencia.kt` e `TipoFolga.kt`, copiados de
 * `tools/check_textos.sh --listar`). O comentário de cada grupo diz a propriedade de origem.
 *
 * O rótulo do tipo (`rotuloRes()`) é o que a tela mostra; a descrição padrão GRAVADA continua no domínio
 * (`TipoAusencia.descricao`) e é travada em `TextoGravadoAusenciaTest`. Aqui se confere que, em português, as
 * duas são iguais.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "pt-rBR")
class TextosAusenciaFidelidadeTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val textos = ResolvedorTextos(context, setOf(TabelaTiposAusencia))

    private fun frase(recurso: Int): String = context.getString(recurso)

    @Test
    fun `rotulo de cada tipo de ausencia`() {
        // TipoAusencia.descricao (o que a tela mostrava)
        assertEquals("Folga semanal", frase(TipoAusencia.Folga.rotuloRes()))
        assertEquals("Férias", frase(TipoAusencia.Ferias.rotuloRes()))
        assertEquals("Feriado", frase(TipoAusencia.Feriado.Oficial.rotuloRes()))
        assertEquals("Dia ponte", frase(TipoAusencia.Feriado.DiaPonte.rotuloRes()))
        assertEquals("Facultativo", frase(TipoAusencia.Feriado.Facultativo.rotuloRes()))
        assertEquals("Atestado", frase(TipoAusencia.Atestado.rotuloRes()))
        assertEquals("Declaração", frase(TipoAusencia.Declaracao.rotuloRes()))
        assertEquals("Abono", frase(TipoAusencia.Abono.rotuloRes()))
        assertEquals("Day off", frase(TipoAusencia.DayOff.rotuloRes()))
        assertEquals("Treinamento", frase(TipoAusencia.Treinamento.rotuloRes()))
        assertEquals("Diminuir banco de horas", frase(TipoAusencia.CompensacaoBanco.rotuloRes()))
        assertEquals("Falta justificada", frase(TipoAusencia.Falta.Justificada.rotuloRes()))
        assertEquals("Falta injustificada", frase(TipoAusencia.Falta.Injustificada.rotuloRes()))
        assertEquals(13, TipoAusencia.todos.size)
    }

    @Test
    fun `em portugues o rotulo de tela e igual a descricao padrao gravada`() {
        // Amarração: o que a tela mostra não pode se afastar do que está gravado em ausencias.descricao.
        TipoAusencia.todos.forEach { assertEquals(it.descricao, frase(it.rotuloRes())) }
    }

    @Test
    fun `tipo de ausencia resolve como chave, igual ao rotulo da tela`() {
        // É por aqui que o rótulo entra na frase da situação do dia (ResumoDia.descricaoTipoDia).
        TipoAusencia.todos.forEach { assertEquals(frase(it.rotuloRes()), textos.de(it.texto())) }
        // O nome da chave (só para log) é o identificador que TipoAusencia.valueOf aceita.
        TipoAusencia.todos.forEach { assertEquals(it, TipoAusencia.valueOf(it.name)) }
        assertEquals("Ferias.Ferias[]", TipoAusencia.Ferias.texto().paraLog())
    }

    @Test
    fun `resumo do impacto`() {
        // TipoAusencia.impactoResumido
        assertEquals("✅ Abonado", frase(TipoAusencia.Ferias.impactoResumidoRes()))
        assertEquals("❌ Débito", frase(TipoAusencia.Falta.Injustificada.impactoResumidoRes()))
        assertEquals("❌ Débito", frase(TipoAusencia.CompensacaoBanco.impactoResumidoRes()))
        assertEquals("⏱️ Normal", frase(TipoAusencia.Declaracao.impactoResumidoRes()))
        // A escolha continua a mesma regra: zera a jornada, senão desconta do banco, senão normal.
        val esperado = mapOf(
            TipoAusencia.Folga to "✅ Abonado",
            TipoAusencia.Ferias to "✅ Abonado",
            TipoAusencia.Feriado.Oficial to "✅ Abonado",
            TipoAusencia.Feriado.DiaPonte to "✅ Abonado",
            TipoAusencia.Feriado.Facultativo to "✅ Abonado",
            TipoAusencia.Atestado to "⏱️ Normal",
            TipoAusencia.Declaracao to "⏱️ Normal",
            TipoAusencia.Abono to "⏱️ Normal",
            TipoAusencia.DayOff to "✅ Abonado",
            TipoAusencia.Treinamento to "⏱️ Normal",
            TipoAusencia.CompensacaoBanco to "❌ Débito",
            TipoAusencia.Falta.Justificada to "✅ Abonado",
            TipoAusencia.Falta.Injustificada to "❌ Débito",
        )
        TipoAusencia.todos.forEach { assertEquals(it.name, esperado.getValue(it), frase(it.impactoResumidoRes())) }
    }

    @Test
    fun `explicacao do impacto de cada tipo`() {
        // TipoAusencia.explicacaoImpacto
        val feriado = "Jornada zerada. Se houver trabalho, pode gerar hora extra."
        val esperado = mapOf(
            TipoAusencia.Folga to "Dia sem jornada prevista. Se houver trabalho, pode gerar hora extra.",
            TipoAusencia.Ferias to "Jornada zerada durante o período de férias.",
            TipoAusencia.Feriado.Oficial to feriado,
            TipoAusencia.Feriado.DiaPonte to feriado,
            TipoAusencia.Feriado.Facultativo to feriado,
            TipoAusencia.Atestado to "Usado para repouso médico de dia inteiro. Pode abonar a jornada.",
            TipoAusencia.Declaracao to "Abona apenas minutos ou horas da jornada, nunca acima da jornada total.",
            TipoAusencia.Abono to "Abona apenas minutos ou horas da jornada, com o mesmo comportamento de uma declaração.",
            TipoAusencia.DayOff to "Dia abonado concedido pela empresa. Jornada zerada, ponto bloqueado e banco não altera.",
            TipoAusencia.Treinamento to "Ponto registrado normalmente, mas o tempo trabalhado não altera " +
                "o banco de horas (nem soma, nem desconta) — pago diretamente na folha.",
            TipoAusencia.CompensacaoBanco to "Compensação planejada que usa saldo positivo do banco de horas e abate a jornada do dia.",
            TipoAusencia.Falta.Justificada to "Falta aceita mediante documento obrigatório. Jornada zerada e banco não altera.",
            TipoAusencia.Falta.Injustificada to "Falta sem justificativa. Mantém a jornada normal e gera débito integral no banco de horas.",
        )
        assertEquals(TipoAusencia.todos.toSet(), esperado.keys)
        TipoAusencia.todos.forEach { assertEquals(it.name, esperado.getValue(it), frase(it.explicacaoImpactoRes())) }
    }

    @Test
    fun `exemplo de uso de cada tipo`() {
        // TipoAusencia.exemploUso
        val esperado = mapOf(
            TipoAusencia.Folga to "Sábado, domingo ou folga semanal sem expediente.",
            TipoAusencia.Ferias to "Férias anuais, férias coletivas ou recesso remunerado.",
            TipoAusencia.Feriado.Oficial to "Feriado nacional, estadual ou municipal.",
            TipoAusencia.Feriado.DiaPonte to "Emenda entre feriado e fim de semana.",
            TipoAusencia.Feriado.Facultativo to "Ponto facultativo definido pela empresa ou calendário.",
            TipoAusencia.Atestado to "Doença, emergência médica ou afastamento médico.",
            TipoAusencia.Declaracao to "Consulta médica, exame, audiência, cartório ou reunião escolar.",
            TipoAusencia.Abono to "Abono de horas, dia ou período concedido pela empresa.",
            TipoAusencia.DayOff to "Day off de aniversário.",
            TipoAusencia.Treinamento to "Treinamento, capacitação ou evento remunerado fora do banco de horas.",
            TipoAusencia.CompensacaoBanco to "Compensação usando saldo positivo do banco.",
            TipoAusencia.Falta.Justificada to "Casamento, doação de sangue, nascimento de filho ou justificativa aceita.",
            TipoAusencia.Falta.Injustificada to "Falta sem aviso ou justificativa recusada.",
        )
        assertEquals(TipoAusencia.todos.toSet(), esperado.keys)
        TipoAusencia.todos.forEach { assertEquals(it.name, esperado.getValue(it), frase(it.exemploUsoRes())) }
    }

    @Test
    fun `rotulo do campo de observacao de cada tipo`() {
        // TipoAusencia.labelObservacao
        val esperado = mapOf(
            TipoAusencia.Folga to "Observação",
            TipoAusencia.Ferias to "Observação",
            TipoAusencia.Feriado.Oficial to "Observação",
            TipoAusencia.Feriado.DiaPonte to "Observação",
            TipoAusencia.Feriado.Facultativo to "Observação",
            TipoAusencia.Atestado to "Motivo do atestado",
            TipoAusencia.Declaracao to "Motivo da declaração",
            TipoAusencia.Abono to "Motivo do abono",
            TipoAusencia.DayOff to "Motivo do day off",
            TipoAusencia.Treinamento to "Observação",
            TipoAusencia.CompensacaoBanco to "Observação",
            TipoAusencia.Falta.Justificada to "Motivo da falta",
            TipoAusencia.Falta.Injustificada to "Motivo",
        )
        assertEquals(TipoAusencia.todos.toSet(), esperado.keys)
        TipoAusencia.todos.forEach { assertEquals(it.name, esperado.getValue(it), frase(it.rotuloObservacaoRes())) }
    }

    @Test
    fun `dica do campo de observacao de cada tipo`() {
        // TipoAusencia.placeholderObservacao
        val feriado = "Ex: Nome do feriado ou observação"
        val esperado = mapOf(
            TipoAusencia.Folga to "Ex: Folga semanal",
            TipoAusencia.Ferias to "Ex: Período aquisitivo 2024/2025",
            TipoAusencia.Feriado.Oficial to feriado,
            TipoAusencia.Feriado.DiaPonte to feriado,
            TipoAusencia.Feriado.Facultativo to feriado,
            TipoAusencia.Atestado to "Ex: Repouso médico",
            TipoAusencia.Declaracao to "Ex: Consulta médica das 14h às 16h",
            TipoAusencia.Abono to "Ex: Abono concedido pela empresa das 14h às 16h",
            TipoAusencia.DayOff to "Ex: Day off de aniversário",
            TipoAusencia.Treinamento to "Ex: Treinamento de integração",
            TipoAusencia.CompensacaoBanco to "Ex: Compensação de banco",
            TipoAusencia.Falta.Justificada to "Ex: Casamento, doação de sangue",
            TipoAusencia.Falta.Injustificada to "Informe o motivo, se desejar",
        )
        assertEquals(TipoAusencia.todos.toSet(), esperado.keys)
        TipoAusencia.todos.forEach { assertEquals(it.name, esperado.getValue(it), frase(it.dicaObservacaoRes())) }
    }

    @Test
    fun `rotulo e explicacao do subtipo de folga`() {
        // TipoFolga.descricao
        assertEquals("Day-off", frase(TipoFolga.DAY_OFF.rotuloRes()))
        assertEquals("Compensação de banco", frase(TipoFolga.COMPENSACAO.rotuloRes()))
        // TipoFolga.descricaoCurta
        assertEquals("Day-off", frase(TipoFolga.DAY_OFF.rotuloCurtoRes()))
        assertEquals("Compensação", frase(TipoFolga.COMPENSACAO.rotuloCurtoRes()))
        // TipoFolga.explicacao
        assertEquals("Folga concedida pela empresa. Não desconta do banco de horas.", frase(TipoFolga.DAY_OFF.explicacaoRes()))
        assertEquals("Desconta as horas do banco. Use para reduzir saldo positivo.", frase(TipoFolga.COMPENSACAO.explicacaoRes()))
        assertEquals(2, TipoFolga.entries.size)
    }

    @Test
    fun `tipo completo na tela e igual ao que o dominio dizia`() {
        // Ausencia.tipoDescricaoCompleta: "Folga (${tipoFolga.descricaoCurta})" ou a descrição do tipo.
        val dia = LocalDate.of(2026, 3, 2)
        fun ausencia(tipo: TipoAusencia, folga: TipoFolga? = null) =
            Ausencia(empregoId = 1, tipo = tipo, tipoFolga = folga, dataInicio = dia)

        assertEquals("Folga (Day-off)", ausencia(TipoAusencia.Folga, TipoFolga.DAY_OFF).rotuloTipoCompleto(context.resources))
        assertEquals("Folga (Compensação)", ausencia(TipoAusencia.Folga, TipoFolga.COMPENSACAO).rotuloTipoCompleto(context.resources))
        assertEquals("Folga semanal", ausencia(TipoAusencia.Folga).rotuloTipoCompleto(context.resources))
        // O subtipo só entra na Folga, como antes.
        assertEquals("Day off", ausencia(TipoAusencia.DayOff, TipoFolga.DAY_OFF).rotuloTipoCompleto(context.resources))
        val todas = TipoAusencia.todos.map { ausencia(it) } +
            TipoFolga.entries.map { ausencia(TipoAusencia.Folga, it) }
        todas.forEach { assertEquals(it.tipoDescricaoCompleta, it.rotuloTipoCompleto(context.resources)) }
    }
}
