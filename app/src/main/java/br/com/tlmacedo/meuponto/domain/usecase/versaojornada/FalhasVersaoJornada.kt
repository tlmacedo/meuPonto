// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/versaojornada/FalhasVersaoJornada.kt
package br.com.tlmacedo.meuponto.domain.usecase.versaojornada

import br.com.tlmacedo.meuponto.domain.model.VersaoJornada
import br.com.tlmacedo.meuponto.domain.texto.FalhaDominio
import br.com.tlmacedo.meuponto.domain.texto.TextoDominio
import br.com.tlmacedo.meuponto.domain.texto.comoFalha
import br.com.tlmacedo.meuponto.domain.texto.texto
import br.com.tlmacedo.meuponto.domain.usecase.jornada.TextoJornada
import java.time.LocalDate

/**
 * Texto da falha inesperada de um caso de uso de versão de jornada (antes: `VersaoJornadaException.ErroInterno`).
 *
 * Mesma frase de antes: a mensagem crua da exceção ou, sem ela, "Erro desconhecido". A [FalhaDominio] leva a
 * própria frase (a mensagem dela é só a chave técnica, para log).
 */
internal fun Throwable.textoDeErroInterno(): TextoDominio = when {
    this is FalhaDominio -> texto
    else -> message?.let { TextoJornada.ERRO_COM_MENSAGEM.texto(it) } ?: TextoJornada.ERRO_DESCONHECIDO.texto()
}

/** Falha de período sobreposto: "O período informado conflita com a versão N (período)." */
internal fun <T> falhaDeSobreposicao(versaoConflitante: VersaoJornada): Result<T> =
    TextoJornada.SOBREPOSICAO_DATAS.texto(versaoConflitante.numeroVersao, versaoConflitante.textoPeriodo).comoFalha()

/**
 * Verifica se há sobreposição de datas entre versões.
 *
 * @param dataInicio Data de início da nova versão/atualização
 * @param dataFim Data de fim (null = sem fim)
 * @param versoesExistentes Lista de versões a verificar
 * @param versaoIdIgnorar ID da versão a ignorar (para atualização)
 * @return VersaoJornada conflitante ou null
 */
fun verificarSobreposicao(
    dataInicio: LocalDate,
    dataFim: LocalDate?,
    versoesExistentes: List<VersaoJornada>,
    versaoIdIgnorar: Long?
): VersaoJornada? {
    return versoesExistentes
        .filter { versaoIdIgnorar == null || it.id != versaoIdIgnorar }
        .firstOrNull { versao ->
            periodosSeOverpoem(
                inicio1 = dataInicio,
                fim1 = dataFim,
                inicio2 = versao.dataInicio,
                fim2 = versao.dataFim
            )
        }
}

/**
 * Verifica se dois períodos se sobrepõem.
 */
private fun periodosSeOverpoem(
    inicio1: LocalDate,
    fim1: LocalDate?,
    inicio2: LocalDate,
    fim2: LocalDate?
): Boolean {
    // Se ambos têm fim definido
    if (fim1 != null && fim2 != null) {
        return inicio1 <= fim2 && inicio2 <= fim1
    }

    // Se apenas o primeiro tem fim
    if (fim1 != null && fim2 == null) {
        return inicio2 <= fim1
    }

    // Se apenas o segundo tem fim
    if (fim1 == null && fim2 != null) {
        return inicio1 <= fim2
    }

    // Se nenhum tem fim (ambos vigentes)
    return true
}
