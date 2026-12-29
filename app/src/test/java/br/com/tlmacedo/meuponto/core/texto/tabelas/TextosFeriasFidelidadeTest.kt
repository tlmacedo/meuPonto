package br.com.tlmacedo.meuponto.core.texto.tabelas

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.core.texto.ResolvedorTextos
import br.com.tlmacedo.meuponto.core.texto.rotulos.rotuloRes
import br.com.tlmacedo.meuponto.domain.model.ferias.IntervaloFerias
import br.com.tlmacedo.meuponto.domain.model.ferias.ResultadoValidacaoFerias
import br.com.tlmacedo.meuponto.domain.model.ferias.TipoDocumentoFerias
import br.com.tlmacedo.meuponto.domain.texto.FalhaDominio
import br.com.tlmacedo.meuponto.domain.texto.texto
import br.com.tlmacedo.meuponto.domain.usecase.ferias.RegrasFerias
import br.com.tlmacedo.meuponto.domain.usecase.ferias.TextoFerias
import br.com.tlmacedo.meuponto.domain.usecase.ferias.textoDeFalha
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

/**
 * Fidelidade dos textos de férias (C-88): cada frase resolvida é igual, caractere a caractere, ao literal que
 * estava no domínio antes da migração (copiado de `tools/check_textos.sh --listar`). Uma asserção por literal
 * listado (33); o comentário de cada uma diz o arquivo e a linha de origem.
 *
 * As frases com argumento das regras da CLT são geradas pelo próprio [RegrasFerias], para conferir também a
 * ordem dos argumentos no ponto de chamada.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "pt-rBR")
class TextosFeriasFidelidadeTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val textos = ResolvedorTextos(context, setOf(TabelaTextosFerias))

    private fun frase(chave: TextoFerias): String = textos.de(chave.texto())
    private fun frase(validacao: ResultadoValidacaoFerias): String = textos.de(validacao.texto!!)
    private fun dia(d: Int, mes: Int = 1): LocalDate = LocalDate.of(2024, mes, d)
    private fun periodo(inicio: Int, fim: Int, mes: Int = 1) = IntervaloFerias(dia(inicio, mes), dia(fim, mes))

    @Test
    fun `rotulos de TipoDocumentoFerias`() {
        // DocumentoFerias.kt:7–9
        assertEquals("Aviso de férias", context.getString(TipoDocumentoFerias.AVISO_FERIAS.rotuloRes()))
        assertEquals("Recibo de férias", context.getString(TipoDocumentoFerias.RECIBO_FERIAS.rotuloRes()))
        assertEquals("Outro", context.getString(TipoDocumentoFerias.OUTRO.rotuloRes()))
    }

    @Test
    fun `ciclo relido antes de gravar`() {
        // ResolverCicloAtual.kt:8
        assertEquals(
            "Este ciclo não existe mais (os dados podem ter sido restaurados). Atualize a tela e tente novamente.",
            frase(TextoFerias.CICLO_INEXISTENTE)
        )
        // ResolverCicloAtual.kt:10
        assertEquals("Este ciclo está ignorado. Reative-o para lançar férias.", frase(TextoFerias.CICLO_IGNORADO))
    }

    @Test
    fun `falha inesperada, uma frase por acao`() {
        val comMensagem = IllegalStateException("banco fechado")
        // AjustarCicloFeriasUseCases.kt:26 ("salvar o ciclo")
        assertEquals(
            "Não foi possível salvar o ciclo: banco fechado",
            textos.de(textoDeFalha(TextoFerias.FALHA_SALVAR_CICLO, comMensagem))
        )
        // AjustarCicloFeriasUseCases.kt:71 ("vincular as férias")
        assertEquals(
            "Não foi possível vincular as férias: banco fechado",
            textos.de(textoDeFalha(TextoFerias.FALHA_VINCULAR, comMensagem))
        )
        // DefinirDiasVendidosUseCase.kt:37 ("definir a venda de dias")
        assertEquals(
            "Não foi possível definir a venda de dias: banco fechado",
            textos.de(textoDeFalha(TextoFerias.FALHA_DEFINIR_VENDA, comMensagem))
        )
        // RegistrarFeriasNoCicloUseCase.kt:58 ("registrar as férias")
        assertEquals(
            "Não foi possível registrar as férias: banco fechado",
            textos.de(textoDeFalha(TextoFerias.FALHA_REGISTRAR, comMensagem))
        )
        // ResolverCicloAtual.kt:33 (o molde "Não foi possível $acao: ${e.message ?: "erro inesperado"}", sem mensagem)
        assertEquals(
            "Não foi possível registrar as férias: erro inesperado",
            textos.de(textoDeFalha(TextoFerias.FALHA_REGISTRAR, IllegalStateException()))
        )
        // ResolverCicloAtual.kt:33 ("erro inesperado")
        assertEquals("erro inesperado", frase(TextoFerias.ERRO_INESPERADO))
    }

    @Test
    fun `falha inesperada com FalhaDominio mostra a frase da causa, nao a chave`() {
        // Regra de fronteira (plano, seção 4, item 11): não faz parte da conta dos 33 literais.
        val causa = FalhaDominio(TextoFerias.CICLO_IGNORADO.texto())
        assertEquals(
            "Não foi possível salvar o ciclo: Este ciclo está ignorado. Reative-o para lançar férias.",
            textos.de(textoDeFalha(TextoFerias.FALHA_SALVAR_CICLO, causa))
        )
    }

    @Test
    fun `vinculo e registro de ferias no ciclo`() {
        // AjustarCicloFeriasUseCases.kt:76
        assertEquals("Ausência não encontrada.", frase(TextoFerias.AUSENCIA_NAO_ENCONTRADA))
        // AjustarCicloFeriasUseCases.kt:77
        assertEquals("Só é possível vincular ausências do tipo férias.", frase(TextoFerias.VINCULO_SO_FERIAS))
        // RegistrarFeriasNoCicloUseCase.kt:30 (pergunta lida direto pelas telas)
        assertEquals(
            "A CLT veda iniciar férias nos 2 dias antes de descanso/feriado. Registrar mesmo assim?",
            context.getString(R.string.dom_ferias_confirmar_inicio_proximo_descanso)
        )
        // RegistrarFeriasNoCicloUseCase.kt:90
        assertEquals(
            "Estas datas se sobrepõem a outras férias já registradas.",
            frase(TextoFerias.SOBREPOE_OUTRAS_FERIAS)
        )
    }

    @Test
    fun `regras do fracionamento`() {
        // RegrasFerias.kt:39
        assertEquals(
            "A data final não pode ser anterior à inicial.",
            frase(RegrasFerias.validarFracionamento(listOf(periodo(10, 5)), 30, 0))
        )
        // RegrasFerias.kt:43
        assertEquals(
            "Há períodos de férias que se sobrepõem.",
            frase(RegrasFerias.validarFracionamento(listOf(periodo(1, 10), periodo(5, 20)), 30, 0))
        )
        // RegrasFerias.kt:46
        assertEquals(
            "As férias podem ser divididas em no máximo 3 períodos.",
            frase(
                RegrasFerias.validarFracionamento(
                    listOf(periodo(1, 5), periodo(8, 12), periodo(15, 19), periodo(22, 26)), 30, 0
                )
            )
        )
        // RegrasFerias.kt:50
        assertEquals(
            "Gozados (25) + vendidos (10) passam dos 30 dias de direito.",
            frase(RegrasFerias.validarFracionamento(listOf(periodo(1, 25)), 30, 10))
        )
        // RegrasFerias.kt:59 (nada resta a gozar)
        assertEquals(
            "Com mais de um período, nenhum pode ter menos de 5 dias.",
            frase(RegrasFerias.validarFracionamento(listOf(periodo(1, 26), periodo(1, 4, mes = 2)), 30, 0))
        )
        // RegrasFerias.kt:60
        assertEquals(
            "Um dos períodos deve ter pelo menos 14 dias.",
            frase(RegrasFerias.validarFracionamento(listOf(periodo(1, 10), periodo(1, 10, mes = 2)), 30, 10))
        )
        // RegrasFerias.kt:68 (ainda restam dias)
        assertEquals(
            "Com mais de um período, nenhum pode ter menos de 5 dias.",
            frase(RegrasFerias.validarFracionamento(listOf(periodo(1, 4)), 30, 0))
        )
        // RegrasFerias.kt:77
        assertEquals(
            "Não é possível completar os 20 dias respeitando as regras (um período de pelo menos 14 dias e no máximo 3 períodos).",
            frase(RegrasFerias.validarFracionamento(listOf(periodo(1, 8), periodo(1, 8, mes = 2)), 30, 10))
        )
    }

    @Test
    fun `regras do inicio e da venda`() {
        // RegrasFerias.kt:83
        assertEquals(
            "As férias não podem começar nos 2 dias que antecedem feriado ou descanso semanal.",
            frase(RegrasFerias.validarInicio(dia(10)) { true })
        )
        // RegrasFerias.kt:95
        assertEquals(
            "Você pode vender de 0 a 10 dias (1/3 de 30).",
            frase(RegrasFerias.validarVenda(11, 30, null, dia(31, mes = 12)))
        )
        // RegrasFerias.kt:100
        assertEquals(
            "O pedido de venda deveria ser feito até 15 dias antes do fim do período aquisitivo; a venda passa a depender de acordo com a empresa.",
            frase(RegrasFerias.validarVenda(10, 30, dia(31, mes = 12), dia(31, mes = 12)))
        )
    }

    @Test
    fun `documentos das ferias`() {
        // DocumentosFeriasUseCases.kt:48 (falha ao buscar a férias)
        assertEquals(
            "Não foi possível salvar o documento. Tente de novo.",
            frase(TextoFerias.DOCUMENTO_SALVAR_FALHOU)
        )
        // DocumentosFeriasUseCases.kt:49
        assertEquals("Não encontramos essa férias.", frase(TextoFerias.DOCUMENTO_FERIAS_NAO_ENCONTRADA))
        // DocumentosFeriasUseCases.kt:51
        assertEquals("Só é possível anexar documentos a férias.", frase(TextoFerias.DOCUMENTO_SO_FERIAS))
        // DocumentosFeriasUseCases.kt:79 (falha ao gravar a linha; mesma frase da linha 48)
        assertEquals(
            "Não foi possível salvar o documento. Tente de novo.",
            textos.de(TextoFerias.DOCUMENTO_SALVAR_FALHOU.texto())
        )
        // DocumentosFeriasUseCases.kt:96 (falha ao buscar o documento)
        assertEquals("Não foi possível excluir o documento.", frase(TextoFerias.DOCUMENTO_EXCLUIR_FALHOU))
        // DocumentosFeriasUseCases.kt:97
        assertEquals("Documento não encontrado.", frase(TextoFerias.DOCUMENTO_NAO_ENCONTRADO))
        // DocumentosFeriasUseCases.kt:105 (falha ao excluir a linha; mesma frase da linha 96)
        assertEquals(
            "Não foi possível excluir o documento.",
            textos.de(TextoFerias.DOCUMENTO_EXCLUIR_FALHOU.texto())
        )
    }
}
