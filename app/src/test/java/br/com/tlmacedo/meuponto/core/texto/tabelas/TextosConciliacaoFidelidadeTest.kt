package br.com.tlmacedo.meuponto.core.texto.tabelas

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import br.com.tlmacedo.meuponto.core.texto.ResolvedorTextos
import br.com.tlmacedo.meuponto.domain.texto.TextoDominio
import br.com.tlmacedo.meuponto.domain.texto.texto
import br.com.tlmacedo.meuponto.domain.usecase.conciliacao.TextoConciliacao
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Fidelidade dos textos da conciliação (C-88): cada frase resolvida é igual, caractere a caractere, ao
 * literal que estava no domínio antes da migração (copiado de `tools/check_textos.sh --listar`). Uma
 * verificação por literal antigo (39); os comentários dizem o arquivo e a linha de origem.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "pt-rBR")
class TextosConciliacaoFidelidadeTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val textos = ResolvedorTextos(context, setOf(TabelaTextosConciliacao))

    private fun confere(esperado: String, texto: TextoDominio) = assertEquals(esperado, textos.de(texto))

    @Test
    fun `CalcularDivergenciaDiaUseCase`() {
        // 85
        confere("Não foi possível calcular a divergência do dia.", TextoConciliacao.DIVERGENCIA_FALHOU.texto())
    }

    @Test
    fun `ConciliarExcedenteUseCase`() {
        // 34
        confere("Os minutos da decisão devem ser maiores que zero.", TextoConciliacao.DECISAO_MINUTOS_INVALIDOS.texto())
        // 35
        confere("Informe a justificativa da decisão.", TextoConciliacao.DECISAO_SEM_JUSTIFICATIVA.texto())
        // 36
        confere("A competência informada é inválida.", TextoConciliacao.COMPETENCIA_INVALIDA.texto())
        // 37
        confere(
            "A tolerância revertida só vale para a categoria de tolerância.",
            TextoConciliacao.TOLERANCIA_FORA_DA_CATEGORIA.texto()
        )
        // 135
        confere("Não foi possível calcular a prévia da conciliação.", TextoConciliacao.PREVIA_FALHOU.texto())
        // 160
        confere("A prévia mistura empregos ou dias diferentes.", TextoConciliacao.PREVIA_MISTURADA.texto())
        // 186
        confere("Não foi possível aplicar a conciliação.", TextoConciliacao.APLICAR_FALHOU.texto())
        // 212
        confere(
            "Já existe tolerância revertida para este dia; reverta a anterior antes.",
            TextoConciliacao.TOLERANCIA_JA_REVERTIDA.texto()
        )
        // 222: "A decisão ($pedido min) é maior que o excedente pendente do dia ($pendente min)."
        confere(
            "A decisão (101 min) é maior que o excedente pendente do dia (100 min).",
            TextoConciliacao.DECISAO_ACIMA_DO_PENDENTE.texto(101, 100)
        )
    }

    @Test
    fun `ListarDiasParaConciliacaoUseCase`() {
        // 53
        confere("O período é inválido: o fim vem antes do início.", TextoConciliacao.PERIODO_INVALIDO.texto())
        // 74
        confere("Não foi possível listar os dias para conciliação.", TextoConciliacao.LISTAGEM_FALHOU.texto())
        // 117: "Não foi possível calcular o dia ${data.format(FORMATO_DIA)}: " seguido da causa
        confere(
            "Não foi possível calcular o dia 15/10: Não foi possível calcular a divergência do dia.",
            TextoConciliacao.DIA_FALHOU.texto("15/10", TextoConciliacao.DIVERGENCIA_FALHOU.texto())
        )
        // 120 (junto do prefixo, como era montado)
        confere(
            "Não foi possível calcular o dia 03/10: erro inesperado.",
            TextoConciliacao.DIA_FALHOU.texto("03/10", TextoConciliacao.ERRO_INESPERADO.texto())
        )
    }

    @Test
    fun `PreverReprocessamentoUseCase`() {
        // 85
        confere("O período é inválido: o fim vem antes do início.", TextoConciliacao.PERIODO_INVALIDO.texto())
        // 88: "O período é longo demais: escolha no máximo $LIMITE_DIAS dias."
        confere("O período é longo demais: escolha no máximo 366 dias.", TextoConciliacao.PERIODO_LONGO.texto(366L))
        // 111
        confere(
            "Não foi possível calcular a prévia do reprocessamento.",
            TextoConciliacao.REPROCESSAMENTO_FALHOU.texto()
        )
        // 130: "${prefixo(data)}erro inesperado."
        confere(
            "Não foi possível reprocessar o dia 14/10: erro inesperado.",
            TextoConciliacao.REPROCESSAMENTO_DIA_FALHOU.texto("14/10", TextoConciliacao.ERRO_INESPERADO.texto())
        )
        // 138: "Não foi possível reprocessar o dia ${data.format(FORMATO_DIA)}: " seguido da causa
        confere(
            "Não foi possível reprocessar o dia 15/10: Há movimentos de conciliação desta data criados por uma versão " +
                "mais nova do app; atualize o app antes de conciliar.",
            TextoConciliacao.REPROCESSAMENTO_DIA_FALHOU.texto("15/10", TextoConciliacao.MOVIMENTO_DE_VERSAO_NOVA.texto())
        )
    }

    @Test
    fun `RegistrarExtratoOficialUseCase`() {
        // 25: "Evento ${i + 1} do extrato: …"
        confere(
            "Evento 1 do extrato: os minutos de crédito e débito não podem ser negativos.",
            TextoConciliacao.EXTRATO_MINUTOS_NEGATIVOS.texto(1)
        )
        // 26
        confere("Evento 2 do extrato: informe o código do evento.", TextoConciliacao.EXTRATO_SEM_CODIGO.texto(2))
        // 27
        confere("Evento 3 do extrato: informe a descrição do evento.", TextoConciliacao.EXTRATO_SEM_DESCRICAO.texto(3))
        // 60
        confere("Não foi possível gravar o extrato oficial.", TextoConciliacao.EXTRATO_FALHOU.texto())
    }

    @Test
    fun `ReverterConciliacaoUseCase`() {
        // 34
        confere("Informe a justificativa da reversão.", TextoConciliacao.REVERSAO_SEM_JUSTIFICATIVA.texto())
        // 51
        confere("Movimento de conciliação não encontrado.", TextoConciliacao.MOVIMENTO_NAO_ENCONTRADO.texto())
        // 61
        confere("Não foi possível reverter a conciliação.", TextoConciliacao.REVERSAO_FALHOU.texto())
    }

    @Test
    fun `SimularPagamentoHorasExtrasUseCase`() {
        // 113
        confere("Os minutos da simulação não podem ser negativos.", TextoConciliacao.SIMULACAO_MINUTOS_NEGATIVOS.texto())
        // 116
        confere("Informe um salário maior que zero para simular.", TextoConciliacao.SIMULACAO_SALARIO_INVALIDO.texto())
        // 121: "…para ${data.dayOfMonth}/${data.monthValue}/${data.year}." (sem zero à esquerda, como era)
        confere(
            "Informe o salário para simular: não há cargo cadastrado para 5/3/2026.",
            TextoConciliacao.SIMULACAO_SEM_CARGO.texto(5, 3, 2026)
        )
        // 124
        confere(
            "Informe o salário para simular: o salário do cargo está zerado.",
            TextoConciliacao.SIMULACAO_SALARIO_ZERADO.texto()
        )
        // 128
        confere(
            "Não há versão de jornada vigente nesta data para simular o pagamento.",
            TextoConciliacao.SIMULACAO_SEM_JORNADA.texto()
        )
        // 131
        confere(
            "O divisor da hora mensal da jornada deve ser maior que zero.",
            TextoConciliacao.SIMULACAO_DIVISOR_INVALIDO.texto()
        )
        // 135
        confere(
            "Os adicionais de hora extra e noturno da jornada não podem ser negativos.",
            TextoConciliacao.SIMULACAO_ADICIONAIS_NEGATIVOS.texto()
        )
        // 156
        confere("Não foi possível simular o pagamento.", TextoConciliacao.SIMULACAO_FALHOU.texto())
    }

    @Test
    fun `MovimentoConciliacaoDesconhecidoException`() {
        // 14
        confere(
            "Há movimentos de conciliação desta data criados por uma versão mais nova do app; atualize o app antes de conciliar.",
            TextoConciliacao.MOVIMENTO_DE_VERSAO_NOVA.texto()
        )
        // 16
        confere(
            "Este movimento de conciliação foi criado por uma versão mais nova do app; atualize o app antes de revertê-lo.",
            TextoConciliacao.MOVIMENTO_DE_VERSAO_NOVA_REVERSAO.texto()
        )
    }

    @Test
    fun `ConciliacaoRepository MovimentoParaAplicar`() {
        // 22, ramo "exige": "Movimento ${movimento.tipo} exige ajuste de saldo."
        confere("Movimento RESTITUIDO exige ajuste de saldo.", TextoConciliacao.MOVIMENTO_EXIGE_AJUSTE.texto("RESTITUIDO"))
        // 22, ramo "não admite"
        confere("Movimento PAGO não admite ajuste de saldo.", TextoConciliacao.MOVIMENTO_NAO_ADMITE_AJUSTE.texto("PAGO"))
        // 26: "O ajuste do movimento ${movimento.tipo} deve ser CONCILIACAO_EXCEDENTE de $delta min."
        confere(
            "O ajuste do movimento TOLERANCIA_REVERTIDA deve ser CONCILIACAO_EXCEDENTE de -10 min.",
            TextoConciliacao.AJUSTE_DO_MOVIMENTO_INVALIDO.texto("TOLERANCIA_REVERTIDA", -10)
        )
    }

    @Test
    fun `toda chave de TextoConciliacao tem frase propria`() {
        val frases = TextoConciliacao.entries.map { context.getString(TabelaTextosConciliacao.recurso(it)) }
        assertEquals(TextoConciliacao.entries.size, frases.toSet().size)
    }
}
