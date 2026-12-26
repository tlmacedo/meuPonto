package br.com.tlmacedo.meuponto.data.service

import android.content.Context
import br.com.tlmacedo.meuponto.domain.model.ResultadoExclusaoConta
import dagger.hilt.android.qualifiers.ApplicationContext
import timber.log.Timber
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Situação gravada de uma exclusão de conta ainda não encerrada.
 *
 * @property bancoApagado `false`: o processo pode ter morrido antes de o banco ser apagado, então é
 * preciso conferir o banco antes de apagar qualquer outra coisa.
 * @property resultado pendências já apuradas; nulo se a exclusão não chegou ao fim.
 */
data class EstadoExclusaoConta(
    val bancoApagado: Boolean = false,
    val resultado: ResultadoExclusaoConta? = null
)

/**
 * Marcador persistente de "exclusão de conta em andamento": sobrevive à morte do processo.
 *
 * Fica em `noBackupFilesDir`, que a limpeza da exclusão não apaga e o backup do Android não copia.
 * A gravação é síncrona (arquivo temporário, `fsync` e troca de nome) e falha com [IOException].
 */
@Singleton
class MarcadorExclusaoConta @Inject constructor(
    @ApplicationContext context: Context
) {
    private val arquivo = File(context.noBackupFilesDir, NOME_ARQUIVO)

    /** Marcador encerrado que não pôde ser removido do disco conta como ausente. */
    fun existe(): Boolean = arquivo.exists() && primeiraLinha() != ENCERRADA

    fun marcarInicio() = gravar(INICIADA)

    fun registrarBancoApagado() = gravar(BANCO_APAGADO)

    fun registrarResultado(resultado: ResultadoExclusaoConta) =
        gravar("$RESULTADO\n${resultado.contaOnlinePendente}\n${resultado.limpezaIncompleta}")

    /**
     * Conteúdo ilegível ou incompleto vale como [INICIADA], o estado que menos afirma: um resultado
     * truncado não pode ser lido como "sem pendências".
     */
    fun ler(): EstadoExclusaoConta? {
        if (!arquivo.exists()) return null
        val linhas = lerLinhas()
        return when (linhas.firstOrNull()) {
            ENCERRADA -> null
            BANCO_APAGADO -> EstadoExclusaoConta(bancoApagado = true)
            RESULTADO -> {
                val contaOnlinePendente = linhas.getOrNull(1)?.toBooleanStrictOrNull()
                val limpezaIncompleta = linhas.getOrNull(2)?.toBooleanStrictOrNull()
                if (contaOnlinePendente == null || limpezaIncompleta == null) {
                    EstadoExclusaoConta()
                } else {
                    EstadoExclusaoConta(
                        bancoApagado = true,
                        resultado = ResultadoExclusaoConta(contaOnlinePendente, limpezaIncompleta)
                    )
                }
            }
            else -> EstadoExclusaoConta()
        }
    }

    /**
     * Encerra o marcador. Se o arquivo não puder ser removido, é sobrescrito como encerrado: um
     * marcador preso faria a retomada rodar a cada partida.
     *
     * @return `false` se o marcador continua valendo.
     */
    fun limpar(): Boolean {
        if (!arquivo.exists() || arquivo.delete()) return true
        return try {
            gravar(ENCERRADA)
            true
        } catch (e: IOException) {
            Timber.e(e, "Exclusão de conta: marcador não removido")
            false
        }
    }

    private fun primeiraLinha(): String? = lerLinhas().firstOrNull()

    private fun lerLinhas(): List<String> = try {
        arquivo.readLines()
    } catch (e: IOException) {
        Timber.e(e, "Exclusão de conta: marcador ilegível")
        emptyList()
    }

    private fun gravar(conteudo: String) {
        val temporario = File(arquivo.path + ".tmp")
        FileOutputStream(temporario).use { saida ->
            saida.write(conteudo.toByteArray())
            saida.fd.sync()
        }
        if (!temporario.renameTo(arquivo)) throw IOException("marcador_nao_gravado")
    }

    private companion object {
        const val NOME_ARQUIVO = "exclusao_conta_em_andamento"
        const val INICIADA = "iniciada"
        const val BANCO_APAGADO = "banco_apagado"
        const val RESULTADO = "resultado"
        const val ENCERRADA = "encerrada"
    }
}
