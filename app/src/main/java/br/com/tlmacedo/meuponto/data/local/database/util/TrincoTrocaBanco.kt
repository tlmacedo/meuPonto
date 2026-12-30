package br.com.tlmacedo.meuponto.data.local.database.util

import br.com.tlmacedo.meuponto.domain.texto.textoTecnico
import javax.inject.Inject
import javax.inject.Singleton

/**
 * O banco foi fechado para ter o arquivo trocado (restauração de backup) e não pode ser reaberto
 * neste processo: o app precisa reiniciar. Texto técnico, para log; não é frase para a pessoa.
 */
class BancoFechadoParaTrocaException : IllegalStateException(
    textoTecnico("Banco fechado para troca de arquivo: o acesso direto fica barrado até o app reiniciar")
)

/**
 * Estado "restauração em andamento" para quem acessa o banco por fora dos DAOs (C-122, spec §2.4.1).
 *
 * Depois de `database.close()`, uma consulta de DAO não termina, mas `database.openHelper` REABRE o
 * banco e, se o arquivo não estiver no caminho oficial, cria um banco novo vazio; o `-wal` dessa
 * conexão fica ao lado do banco restaurado e o encobre na próxima abertura. Quem usa `openHelper`
 * (hoje: [DatabaseCheckpointManager] e `ImpressaoDigitalDadosBackup`) abre o banco por
 * [seLiberado]; a restauração chama [armar] no instante em que vai fechar o banco.
 *
 * É um trinco de mão única: uma vez armado, só o reinício do app libera. Não existe "desarmar"
 * porque depois de fechar o banco a restauração sempre termina em reinício, com sucesso ou falha.
 * Quando o checkpoint diz que o banco está ocupado, nada é fechado e o trinco nem chega a ser armado.
 *
 * Não segura ninguém: com o trinco armado, [seLiberado] falha na hora com
 * [BancoFechadoParaTrocaException]. Fazer o chamador esperar seria a opção C da spec, descartada
 * pelo risco de travar o próprio fechamento do banco.
 *
 * Peça ainda não ligada: a ligação aos dois componentes e à restauração é do PR 3 da C-122.
 */
@Singleton
class TrincoTrocaBanco @Inject constructor() {

    private val trava = Any()

    @Volatile
    private var armado = false

    /** O banco já foi fechado para troca neste processo. Só para consulta e log; não substitui [seLiberado]. */
    val fechadoParaTroca: Boolean get() = armado

    /**
     * Roda [abrir] (a obtenção da conexão pelo `openHelper`) se o trinco não estiver armado.
     *
     * Conferir e abrir acontecem sob a mesma trava de [armar]: ou a abertura termina antes de o
     * trinco armar (com o banco ainda aberto, e a conexão morre no `close()` que vem a seguir), ou
     * nem começa. Um booleano solto deixaria passar a abertura que conferiu antes e abriu depois.
     *
     * [abrir] deve só obter a conexão; o uso dela fica fora, para não segurar a trava.
     *
     * @throws BancoFechadoParaTrocaException se o banco já foi fechado para troca.
     */
    fun <T> seLiberado(abrir: () -> T): T = synchronized(trava) {
        if (armado) throw BancoFechadoParaTrocaException()
        abrir()
    }

    /**
     * Barra as aberturas diretas daqui até o processo terminar. Espera uma abertura que esteja em
     * curso em [seLiberado] e só então devolve. Chamar de novo não muda nada.
     *
     * Deve ser chamado depois do checkpoint da própria restauração (que passa pelo
     * [DatabaseCheckpointManager] e seria barrado) e imediatamente antes de `database.close()`.
     */
    fun armar() {
        synchronized(trava) { armado = true }
    }
}
