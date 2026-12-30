// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/domain/model/ausencia/TipoAusencia.kt
package br.com.tlmacedo.meuponto.domain.model.ausencia

import br.com.tlmacedo.meuponto.domain.model.calculo.RegraAtestado
import br.com.tlmacedo.meuponto.domain.model.calculo.RegraCalculoSaldo
import br.com.tlmacedo.meuponto.domain.model.calculo.RegraDiaNormal
import br.com.tlmacedo.meuponto.domain.model.calculo.RegraFaltaInjustificada
import br.com.tlmacedo.meuponto.domain.model.calculo.RegraJornadaZerada
import br.com.tlmacedo.meuponto.domain.model.dia.ClassificacaoDia
import br.com.tlmacedo.meuponto.domain.texto.ChaveTexto
import br.com.tlmacedo.meuponto.domain.texto.textoTecnico

/**
 * Tipo de ausência. O tipo é a própria chave de texto (C-88): o rótulo que a pessoa vê sai de `rotuloRes()`
 * (telas) ou de `tipo.texto()` (frase ou documento), no idioma do app. Explicação, exemplo, rótulo e dica da
 * observação e o resumo do impacto também ficam em `core/texto/rotulos/RotulosAusencia.kt`.
 *
 * @property descricao Descrição padrão GRAVADA, em português fixo: é o valor que o app grava na coluna
 * `ausencias.descricao` quando a pessoa não escreve outra, e o que entra na auditoria e no log de importação.
 * As telas comparam o texto gravado com este valor para não repetir o título. Não muda com o idioma e não
 * pode mudar de valor (há dado gravado com ele). Não é rótulo de tela: para mostrar, use `rotuloRes()`.
 */
sealed class TipoAusencia(
    open val descricao: String,
    open val emoji: String,
    open val classificacaoDia: ClassificacaoDia,
    open val requerDocumento: Boolean = false,
    open val permiteAnexo: Boolean = false,
    open val isPlanejada: Boolean = false
) : ChaveTexto {

    /** Nome da chave (só para log): o mesmo identificador que [valueOf] aceita. */
    override val name: String
        get() = this::class.simpleName.orEmpty()

    abstract val regraCalculo: RegraCalculoSaldo

    open val bloqueiaRegistroPonto: Boolean = false
    open val usaIntervaloHoras: Boolean = false
    open val abonoCondicional: Boolean = false
    open val descontaDoBanco: Boolean = false
    open val limiteAnual: Int? = null
    open val exigeRegraAniversario: Boolean = false

    val usaPeriodo: Boolean
        get() = !usaIntervaloHoras

    val zeraJornada: Boolean
        get() = regraCalculo == RegraJornadaZerada

    val isDescanso: Boolean
        get() = classificacaoDia == ClassificacaoDia.DESCANSO

    val isAusencia: Boolean
        get() = classificacaoDia == ClassificacaoDia.AUSENCIA

    val isFolga: Boolean
        get() = classificacaoDia == ClassificacaoDia.FOLGA

    val isJustificada: Boolean
        get() = zeraJornada || this is Atestado || this is Falta.Justificada

    object Folga : TipoAusencia(
        descricao = "Folga semanal",
        emoji = "😴",
        classificacaoDia = ClassificacaoDia.FOLGA,
        isPlanejada = true
    ) {
        override val regraCalculo = RegraJornadaZerada
    }

    object Ferias : TipoAusencia(
        descricao = "Férias",
        emoji = "🏖️",
        classificacaoDia = ClassificacaoDia.DESCANSO,
        isPlanejada = true
    ) {
        override val regraCalculo = RegraJornadaZerada
        override val bloqueiaRegistroPonto = true
    }

    sealed class Feriado(
        override val descricao: String,
        override val emoji: String
    ) : TipoAusencia(
        descricao = descricao,
        emoji = emoji,
        classificacaoDia = ClassificacaoDia.DESCANSO,
        isPlanejada = true
    ) {
        override val regraCalculo = RegraJornadaZerada

        object Oficial : Feriado(
            descricao = "Feriado",
            emoji = "🎉"
        )

        object DiaPonte : Feriado(
            descricao = "Dia ponte",
            emoji = "🌉"
        )

        object Facultativo : Feriado(
            descricao = "Facultativo",
            emoji = "📌"
        )
    }

    object Atestado : TipoAusencia(
        descricao = "Atestado",
        emoji = "🏥",
        classificacaoDia = ClassificacaoDia.AUSENCIA,
        requerDocumento = true,
        permiteAnexo = true,
        isPlanejada = false
    ) {
        override val regraCalculo = RegraAtestado
        override val abonoCondicional = true
    }

    object Declaracao : TipoAusencia(
        descricao = "Declaração",
        emoji = "📄",
        classificacaoDia = ClassificacaoDia.AUSENCIA,
        requerDocumento = true,
        permiteAnexo = true,
        isPlanejada = false
    ) {
        override val regraCalculo = RegraDiaNormal
        override val usaIntervaloHoras = true
    }

    object Abono : TipoAusencia(
        descricao = "Abono",
        emoji = "🧾",
        classificacaoDia = ClassificacaoDia.AUSENCIA,
        requerDocumento = true,
        permiteAnexo = true,
        isPlanejada = false
    ) {
        /*
         * Abono é propositalmente equivalente à Declaração.
         * A diferença é apenas a identidade do tipo para separar lançamentos
         * médicos de abonos concedidos pela empresa.
         */
        override val regraCalculo = RegraDiaNormal
        override val usaIntervaloHoras = true
    }

    object DayOff : TipoAusencia(
        descricao = "Day off",
        emoji = "🏝️",
        classificacaoDia = ClassificacaoDia.AUSENCIA,
        requerDocumento = false,
        permiteAnexo = true,
        isPlanejada = true
    ) {
        override val regraCalculo = RegraJornadaZerada
        override val bloqueiaRegistroPonto = true
        override val limiteAnual = 1
        override val exigeRegraAniversario = true
    }

    /*
     * Regra de negócio (CHM-20260808-1E59B78A):
     * Cobre dias em que o colaborador precisa registrar o ponto normalmente
     * (ex: comprovação para RH), mas o tempo trabalhado não deve afetar o
     * banco de horas — nem como saldo positivo, nem negativo — porque o
     * pagamento é feito diretamente na folha (ex: treinamento). regraCalculo
     * aqui é apenas metadado; o cálculo real de saldo zero acontece em
     * ObterResumoDiaCompletoUseCase.calcularResultadoAusenciaDia, via
     * ComportamentoAusencia.JORNADA_NORMAL_NEUTRALIZA_BANCO.
     */
    object Treinamento : TipoAusencia(
        descricao = "Treinamento",
        emoji = "🎓",
        classificacaoDia = ClassificacaoDia.AUSENCIA,
        requerDocumento = false,
        permiteAnexo = true,
        isPlanejada = true
    ) {
        override val regraCalculo = RegraDiaNormal
    }

    object CompensacaoBanco : TipoAusencia(
        descricao = "Diminuir banco de horas",
        emoji = "⏳",
        classificacaoDia = ClassificacaoDia.AUSENCIA,
        requerDocumento = false,
        permiteAnexo = true,
        isPlanejada = true
    ) {
        override val regraCalculo = RegraDiaNormal
        override val descontaDoBanco = true
        override val bloqueiaRegistroPonto = true
    }

    sealed class Falta(
        override val descricao: String,
        override val emoji: String,
        override val requerDocumento: Boolean,
        override val permiteAnexo: Boolean,
        override val isPlanejada: Boolean
    ) : TipoAusencia(
        descricao = descricao,
        emoji = emoji,
        classificacaoDia = ClassificacaoDia.AUSENCIA,
        requerDocumento = requerDocumento,
        permiteAnexo = permiteAnexo,
        isPlanejada = isPlanejada
    ) {

        object Justificada : Falta(
            descricao = "Falta justificada",
            emoji = "🩺",
            requerDocumento = true,
            permiteAnexo = true,
            isPlanejada = true
        ) {
            override val regraCalculo = RegraJornadaZerada
            override val bloqueiaRegistroPonto = true
        }

        object Injustificada : Falta(
            descricao = "Falta injustificada",
            emoji = "❌",
            requerDocumento = false,
            permiteAnexo = true,
            isPlanejada = false
        ) {
            override val regraCalculo = RegraFaltaInjustificada
            override val descontaDoBanco = true
            override val bloqueiaRegistroPonto = true
        }
    }

    companion object {
        val todos: List<TipoAusencia> by lazy {
            listOf(
                Folga,
                Ferias,
                Feriado.Oficial,
                Feriado.DiaPonte,
                Feriado.Facultativo,
                Atestado,
                Declaracao,
                Abono,
                DayOff,
                CompensacaoBanco,
                Treinamento,
                Falta.Justificada,
                Falta.Injustificada
            )
        }

        val descansos: List<TipoAusencia> by lazy {
            listOf(
                Ferias,
                Feriado.Oficial,
                Feriado.DiaPonte,
                Feriado.Facultativo
            )
        }

        val ausencias: List<TipoAusencia> by lazy {
            listOf(
                Atestado,
                Declaracao,
                Abono,
                DayOff,
                CompensacaoBanco,
                Treinamento,
                Falta.Justificada,
                Falta.Injustificada
            )
        }

        fun valueOf(value: String): TipoAusencia {
            return todos.find { it::class.simpleName == value }
                ?: throw IllegalArgumentException(textoTecnico("No TipoAusencia with name $value"))
        }
    }
}