package br.com.tlmacedo.meuponto.data.local.restauracao

import android.content.Context
import android.text.format.Formatter
import br.com.tlmacedo.meuponto.BuildConfig
import br.com.tlmacedo.meuponto.data.local.database.MeuPontoDatabase
import br.com.tlmacedo.meuponto.data.local.restauracao.EstadoRestauracao.APLICADO
import br.com.tlmacedo.meuponto.data.local.restauracao.EstadoRestauracao.PREPARANDO
import br.com.tlmacedo.meuponto.data.local.restauracao.EstadoRestauracao.PRONTO
import br.com.tlmacedo.meuponto.data.repository.BackupRepositoryImpl
import br.com.tlmacedo.meuponto.data.repository.BancoDeVersaoMaisNovaException
import br.com.tlmacedo.meuponto.data.repository.destinoSeguro
import br.com.tlmacedo.meuponto.data.repository.normalizarStatusLegadosChamados
import br.com.tlmacedo.meuponto.data.repository.validarBancoSQLite
import br.com.tlmacedo.meuponto.data.repository.validarManifestoBackup
import br.com.tlmacedo.meuponto.data.repository.validarNomeEntradaZip
import br.com.tlmacedo.meuponto.data.service.MarcadorExclusaoConta
import br.com.tlmacedo.meuponto.domain.texto.FalhaDominio
import br.com.tlmacedo.meuponto.domain.texto.comoFalha
import br.com.tlmacedo.meuponto.domain.texto.texto
import br.com.tlmacedo.meuponto.domain.texto.textoTecnico
import br.com.tlmacedo.meuponto.domain.usecase.backup.ImpressaoDigitalDadosBackup
import br.com.tlmacedo.meuponto.domain.usecase.backup.TextoBackupLocal
import br.com.tlmacedo.meuponto.domain.usecase.backup.exigirNoBackup
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.EOFException
import java.io.File
import java.io.FilterInputStream
import java.io.IOException
import java.io.InputStream
import java.nio.file.Files
import java.nio.file.StandardOpenOption
import java.util.concurrent.atomic.AtomicBoolean
import java.util.zip.ZipException
import javax.inject.Inject
import javax.inject.Singleton

/** O que o começo do conteúdo diz que o arquivo é. O nome dele não conta (spec §6.3). */
internal enum class OrigemDoBackup(val tipo: TipoPacote) {
    PACOTE_ZIP(TipoPacote.COMPLETO),

    /** `.db` solto: não há como provar que está completo, e a confirmação avisa antes (P15). */
    BANCO_SOLTO(TipoPacote.SO_BANCO)
}

/** Lê só o começo de [entrada]. Lança [FalhaDominio] se o arquivo está vazio ou não é backup. Não cria nem apaga nada. */
internal fun reconhecerOrigem(entrada: InputStream): OrigemDoBackup {
    val inicio = lerInicio(entrada, CABECALHO_SQLITE.size)
    exigirNoBackup(inicio.isNotEmpty()) { TextoBackupLocal.ARQUIVO_VAZIO.texto() }
    return when {
        inicio.size < CABECALHO_SQLITE.size -> null
        inicio[0] == 'P'.code.toByte() && inicio[1] == 'K'.code.toByte() -> OrigemDoBackup.PACOTE_ZIP
        inicio.contentEquals(CABECALHO_SQLITE) -> OrigemDoBackup.BANCO_SOLTO
        else -> null
    } ?: throw FalhaDominio(TextoBackupLocal.ZIP_INVALIDO.texto())
}

private const val MB = 1024L * 1024
private const val BLOCO = 64 * 1024

/** Folga da checagem prévia, e o mínimo livre durante a extração (spec §11). */
private const val FOLGA_PREVIA = 100 * MB
private const val LIVRE_MINIMO = 50 * MB

/** O manifesto tem poucas linhas e é lido na memória: maior que isto não é o do app. */
private const val MAIOR_MANIFESTO = 64 * 1024

private val RAIZES_NO_ZIP = mapOf(
    BackupRepositoryImpl.ENTRY_COMPROVANTES_ROOT to ItemRestaurado.COMPROVANTES,
    BackupRepositoryImpl.ENTRY_LOGOS_ROOT to ItemRestaurado.LOGOS,
    BackupRepositoryImpl.ENTRY_CHAMADOS_ROOT to ItemRestaurado.CHAMADOS,
    BackupRepositoryImpl.ENTRY_DATASTORE_ROOT to ItemRestaurado.DATASTORE
)

/**
 * Prepara a restauração local com o app em uso (C-122, spec §6): extrai, migra e confere o pacote em
 * `no_backup/restauracao_local/preparando/`. Nada oficial é tocado e o banco em uso não é fechado. Quem troca os dados é
 * a abertura seguinte do app.
 *
 * Ainda não é chamado por ninguém: a ligação é do PR 5.
 *
 * @param espacoLivre bytes livres onde a pasta fica
 * @param conferirBanco abre, migra, confere e fecha o banco do caminho recebido
 */
@Singleton
class PreparoRestauracao internal constructor(
    private val context: Context,
    private val trava: TravaRestauracao,
    private val marcadorExclusao: MarcadorExclusaoConta,
    private val disco: OperacoesDisco,
    private val espacoLivre: (File) -> Long,
    private val conferirBanco: (File) -> ResultadoDaConferencia
) {
    @Inject
    constructor(
        @ApplicationContext context: Context,
        trava: TravaRestauracao,
        marcadorExclusao: MarcadorExclusaoConta
    ) : this(
        context, trava, marcadorExclusao, DiscoDoSistema(), File::getUsableSpace,
        { banco -> conferirBancoNovo(context, VERSAO_DO_BANCO, banco.absolutePath) }
    )

    private val pastas = PastasRestauracao.de(context)
    private val preparando = pastas.de(PREPARANDO)
    private val novo = pastas.novo(PREPARANDO)

    /** Há pacote conferido esperando [confirmar] ou [descartar]. Só um dos dois o leva, e só uma vez. */
    private val conferido = AtomicBoolean(false)

    /**
     * Passos 1 a 9 da spec §6. Falha ou cancelamento: nada mudou e a trava foi solta. Sucesso: a trava continua presa até
     * [confirmar] ou [descartar].
     *
     * Toda falha é uma [FalhaDominio]. Não fecha [origem].
     *
     * @param tamanho bytes do arquivo, ou nulo se não é conhecido
     */
    suspend fun preparar(origem: InputStream, tamanho: Long?, primeiroUso: Boolean): Result<Unit> {
        var comTrava = false
        var comPasta = false
        return try {
            withContext(Dispatchers.IO) {
                val contado = FluxoContado(origem)
                val fluxo = contado.buffered(BLOCO)
                fluxo.mark(CABECALHO_SQLITE.size)
                val tipo = reconhecerOrigem(fluxo).tipo
                fluxo.reset()

                exigirNoBackup(trava.tentarPegar(EstadoDaTrava.LOCAL)) { TextoBackupLocal.RESTAURACAO_EM_ANDAMENTO.texto() }
                comTrava = true
                liberarLugar()
                comPasta = true
                disco.criarPasta(novo)
                disco.criarPasta(File(pastas.antigo(PREPARANDO), ItemRestaurado.BANCO.pasta))

                val tamanhoConhecido = tamanho?.takeIf { it > 0 }
                exigirEspacoPrevio(tamanhoConhecido)
                val extracao = Extracao { (tamanhoConhecido ?: 0L) - contado.lidos }
                if (tipo == TipoPacote.COMPLETO) extracao.extrairZip(fluxo) else extracao.gravar(bancoDoPacote(), fluxo::read)

                currentCoroutineContext().ensureActive()
                validarBanco(bancoDoPacote())
                currentCoroutineContext().ensureActive()
                migrarBanco(bancoDoPacote())
                currentCoroutineContext().ensureActive()
                if (tipo == TipoPacote.COMPLETO) {
                    descartarImpressoesDigitais()
                    ItemRestaurado.PASTAS.forEach { disco.criarPasta(File(novo, it.pasta)) }
                }
                // Só agora: a lista vale para os bytes finais.
                gravarLista(tipo, primeiroUso)
                sincronizarPastas()
                conferido.set(true)
            }
            Result.success(Unit)
        } catch (e: Throwable) {
            // Inclusive falta de memória: nada oficial foi tocado, e o app segue em uso. O cancelamento pode chegar até
            // depois do último passo, na volta do `withContext`, e por isso a limpeza fica aqui fora.
            // Sem a trava não há o que limpar: o pacote conferido que existir é de outra chamada.
            if (comTrava) {
                conferido.set(false)
                encerrar(apagarPacote = comPasta)
            }
            if (e is CancellationException) throw e
            Timber.w(e, "Restauração local: o preparo falhou e nada mudou")
            Result.failure(comoFalhaDoPreparo(e))
        }
    }

    /**
     * Passo 10, só a renomeação, que não pode ser cancelada. Sucesso: a trava NÃO é solta; quem chama encerra o processo.
     * Sincronização recusada depois de renomear também é sucesso aqui: `pronto/` existe e a abertura decide (spec §6).
     *
     * Falha: o pacote foi apagado, a trava foi solta e nada mudou.
     */
    suspend fun confirmar(): Result<Unit> = semCancelar {
        if (!conferido.getAndSet(false)) return@semCancelar TextoBackupLocal.PREPARO_RECUSADO.texto().comoFalha<Unit>()
        try {
            disco.renomear(preparando, pastas.de(PRONTO))
            Result.success(Unit)
        } catch (e: Throwable) {
            // Quem decide é o disco: se `pronto/` pode existir, dizer que nada mudou seria mentira e o app não pode seguir.
            if (!comprovadamenteAusente(pastas.de(PRONTO))) {
                Timber.w(e, "Restauração local: pacote pronto sem confirmação da gravação")
                Result.success(Unit)
            } else {
                Timber.w(e, "Restauração local: o pacote não pôde ser confirmado e nada mudou")
                encerrar(apagarPacote = true)
                TextoBackupLocal.PREPARO_RECUSADO.texto().comoFalha(e)
            }
        }
    }

    /** Desiste do pacote conferido. Sem efeito se não há um: durante [preparar], quem desiste cancela a corrotina. */
    suspend fun descartar() {
        if (conferido.getAndSet(false)) encerrar(apagarPacote = true)
    }

    private suspend fun encerrar(apagarPacote: Boolean) = semCancelar {
        try {
            // O que sobrar não atrapalha: a abertura o ignora e o próximo preparo o apaga antes de começar.
            if (apagarPacote && !disco.apagarTudo(preparando)) Timber.w("Restauração local: sobrou parte do pacote descartado")
        } catch (e: Exception) {
            Timber.w(e, "Restauração local: o pacote descartado não pôde ser apagado")
        } finally {
            trava.soltar(EstadoDaTrava.LOCAL)
        }
    }

    /**
     * Dois níveis de propósito: a volta de um `withContext` que troca de dispatcher percebe o cancelamento de quem chamou
     * e perderia o resultado, com `pronto/` já no disco.
     */
    private suspend fun <R> semCancelar(bloco: suspend () -> R): R =
        withContext(NonCancellable) { withContext(Dispatchers.IO) { bloco() } }

    private fun bancoDoPacote() = File(novo, "${ItemRestaurado.BANCO.pasta}/${pastas.banco.name}")

    /** Passo 1, depois da trava: recusas, pastas oficiais que aceitam sincronização e sobra de antes apagada. */
    private fun liberarLugar() {
        exigirNoBackup(!marcadorExclusao.existe()) { TextoBackupLocal.PREPARO_RECUSADO.texto() }
        exigirNoBackup(existe(pastas.banco)) { TextoBackupLocal.ARQUIVO_DE_BANCO_NAO_ENCONTRADO.texto() }
        val sobras = if (existe(pastas.trabalho)) listar(pastas.trabalho) else emptyList()
        exigirSoSobraConhecida(sobras)

        // Um aparelho que nunca aceita sincronizar é descoberto aqui, e não depois do ponto sem volta.
        sincronizarOuRecusar(pastas.trabalho.absoluteFile.parentFile!!)
        sincronizarOuRecusar(pastas.arquivos)
        sincronizarOuRecusar(pastas.banco.absoluteFile.parentFile!!)

        for (sobra in sobras) {
            // `antigo/` só pode sumir com o nome já confirmado no disco (spec §5).
            sincronizarOuRecusar(pastas.trabalho)
            if (!disco.apagarTudo(sobra)) throw IOException(textoTecnico("a sobra em ${sobra.name} não pôde ser apagada"))
            sincronizarOuRecusar(pastas.trabalho)
        }
    }

    /** Só `preparando/` ou `aplicado/`, um de cada vez. O que o fluxo não produz não é apagado. */
    private fun exigirSoSobraConhecida(sobras: List<File>) {
        if (sobras.isEmpty()) return
        val estado = EstadoRestauracao.entries.find { it.pasta == sobras.singleOrNull()?.name }
        exigirNoBackup(estado?.ativo != true) { TextoBackupLocal.RESTAURACAO_EM_ANDAMENTO.texto() }
        val conhecida = (estado == PREPARANDO && antigoSemConteudo(pastas, PREPARANDO)) || estado == APLICADO
        if (!conhecida || !ehPasta(sobras.single())) throw IOException(textoTecnico("${sobras.size} nomes inesperados na pasta de trabalho"))
    }

    private fun sincronizarOuRecusar(pasta: File) {
        try {
            disco.sincronizarPasta(pasta)
        } catch (e: Exception) {
            throw FalhaDominio(TextoBackupLocal.GRAVACAO_NAO_CONFIRMADA.texto(), e)
        }
    }

    /** Estimativa: o ZIP não informa o tamanho extraído antes. Sem o tamanho, quem protege é a extração. */
    private fun exigirEspacoPrevio(tamanho: Long?) {
        if (tamanho == null) return
        val falta = tamanho + tamanho / 5 + FOLGA_PREVIA - espacoLivre(pastas.trabalho)
        if (falta > 0) throw semEspaco(falta)
    }

    private fun semEspaco(falta: Long, causa: Throwable? = null) =
        FalhaDominio(TextoBackupLocal.SEM_ESPACO.texto(Formatter.formatShortFileSize(context, falta)), causa)

    /** Passo 3. [restante] é o que falta ler do arquivo, ou negativo se o tamanho não é conhecido. */
    private inner class Extracao(private val restante: () -> Long) {

        suspend fun extrairZip(fluxo: InputStream) {
            val leitor = LeitorDeZipConferido(fluxo)
            var manifesto: ByteArray? = null
            var comBanco = false
            while (true) {
                currentCoroutineContext().ensureActive()
                val entrada = leitor.proxima() ?: break
                // A barra inicial fica: caminho absoluto é recusado pela validação, não corrigido.
                val nome = entrada.name.replace('\\', '/')
                validarNomeEntradaZip(nome)
                if (entrada.isDirectory) continue
                val raiz = RAIZES_NO_ZIP.keys.find { nome.startsWith("$it/") }
                when {
                    nome == BackupRepositoryImpl.ENTRY_MANIFEST -> manifesto = lerManifesto(leitor)
                    nome == BackupRepositoryImpl.ENTRY_DB -> {
                        gravar(bancoDoPacote(), leitor::ler)
                        comBanco = true
                    }
                    // Entrada desconhecida, inclusive um auxiliar do banco, é ignorada.
                    raiz != null -> gravar(
                        destinoSeguro(File(novo, RAIZES_NO_ZIP.getValue(raiz).pasta), nome.removePrefix("$raiz/")), leitor::ler
                    )
                }
            }
            val lido = manifesto ?: throw FalhaDominio(TextoBackupLocal.MANIFESTO_NAO_ENCONTRADO.texto())
            exigirNoBackup(comBanco) { TextoBackupLocal.BANCO_NAO_ENCONTRADO_NO_BACKUP.texto() }
            validarManifestoBackup(String(lido, Charsets.UTF_8).lines())
        }

        suspend fun gravar(destino: File, ler: (ByteArray) -> Int) {
            disco.criarPasta(destino.parentFile!!)
            val bloco = ByteArray(BLOCO)
            // `CREATE_NEW`: duas entradas com o mesmo nome não se substituem em silêncio.
            Files.newOutputStream(destino.toPath(), StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE).use { saida ->
                while (true) {
                    currentCoroutineContext().ensureActive()
                    val livre = espacoLivre(pastas.trabalho)
                    if (livre < LIVRE_MINIMO) throw semEspaco(maxOf(LIVRE_MINIMO, LIVRE_MINIMO - livre + restante()))
                    val lidos = ler(bloco)
                    if (lidos < 0) break
                    saida.write(bloco, 0, lidos)
                }
            }
            disco.sincronizarArquivo(destino)
        }

        private fun lerManifesto(leitor: LeitorDeZipConferido): ByteArray {
            val bloco = ByteArray(BLOCO)
            var lido = ByteArray(0)
            while (true) {
                val n = leitor.ler(bloco)
                if (n < 0) return lido
                lido += bloco.copyOf(n)
                exigirNoBackup(lido.size <= MAIOR_MANIFESTO) { TextoBackupLocal.TIPO_INCOMPATIVEL.texto() }
            }
        }
    }

    /** Passo 5. Versão maior é recusada aqui, antes de o Room abrir o arquivo. */
    private fun validarBanco(banco: File) = try {
        normalizarStatusLegadosChamados(banco)
        validarBancoSQLite(banco)
    } catch (e: FalhaDominio) {
        throw e
    } catch (e: BancoDeVersaoMaisNovaException) {
        throw FalhaDominio(TextoBackupLocal.BANCO_DE_VERSAO_MAIS_NOVA.texto(), e)
    } catch (e: Exception) {
        throw FalhaDominio(TextoBackupLocal.INTEGRIDADE_NAO_VERIFICADA.texto(), e)
    }

    /** Passos 6 e 7. Disco cheio não é defeito do backup, e a pessoa precisa saber que basta liberar espaço. */
    private fun migrarBanco(banco: File) {
        // A migração pede uma folga do tamanho do banco (spec §11).
        val folga = banco.length()
        try {
            migrarBancoDoPacote(banco, context.cacheDir, disco, conferirBanco)
        } catch (e: Exception) {
            throw if (faltouEspaco(e)) semEspaco(maxOf(LIVRE_MINIMO, folga), e) else e
        }
    }

    /** Passo 8: as impressões digitais do pacote são de outro momento. Ilegível, o arquivo segue como veio, como hoje. */
    private fun descartarImpressoesDigitais() {
        val arquivo = File(novo, "${ItemRestaurado.DATASTORE.pasta}/meuponto_preferencias_globais.preferences_pb")
        if (!existe(arquivo)) return
        try {
            ImpressaoDigitalDadosBackup.removerReferenciasDeBackupDoArquivo(arquivo)
        } catch (e: Exception) {
            Timber.w(e, "Não foi possível descartar as referências de backup do pacote")
        }
        disco.sincronizarArquivo(arquivo)
    }

    private fun gravarLista(tipo: TipoPacote, primeiroUso: Boolean) {
        val banco = bancoDoPacote()
        val lista = ListaDoPacote(
            tipo = tipo,
            app = BuildConfig.VERSION_CODE,
            banco = BancoDaLista(banco.length(), sha256Hex(banco), VERSAO_DO_BANCO),
            arquivos = if (tipo == TipoPacote.SO_BANCO) emptyMap() else ItemRestaurado.PASTAS.flatMap { item ->
                tamanhosEm(File(novo, item.pasta)).map { (caminho, bytes) -> "${item.pasta}/$caminho" to bytes }
            }.toMap(),
            aoConcluir = AcaoAoConcluir.entries.filter { if (it.soBanco) tipo == TipoPacote.SO_BANCO else primeiroUso }.toSet()
        )
        val arquivo = pastas.lista(PREPARANDO)
        arquivo.writeText(lista.comoTexto())
        disco.sincronizarArquivo(arquivo)
    }

    /** De dentro para fora, até `no_backup/`: os arquivos já foram, um a um. */
    private suspend fun sincronizarPastas() {
        for (pasta in preparando.walkBottomUp().filter { it.isDirectory }) {
            currentCoroutineContext().ensureActive()
            disco.sincronizarPasta(pasta)
        }
        disco.sincronizarPasta(pastas.trabalho)
        disco.sincronizarPasta(pastas.trabalho.absoluteFile.parentFile!!)
    }

    private companion object {
        val VERSAO_DO_BANCO = MeuPontoDatabase.MIGRATIONS.maxOf { it.endVersion }
    }
}

/** Nenhuma exceção crua sai do preparo: quem mostra o erro só resolve a chave. */
private fun comoFalhaDoPreparo(erro: Throwable): FalhaDominio = when (erro) {
    is FalhaDominio -> erro
    // Só a leitura do pacote lança estas duas: cortado no meio de uma entrada, ou CRC e formato errados.
    is EOFException -> FalhaDominio(TextoBackupLocal.PACOTE_CORTADO.texto(), erro)
    is ZipException -> FalhaDominio(TextoBackupLocal.ZIP_INVALIDO.texto(), erro)
    else -> FalhaDominio(TextoBackupLocal.PREPARO_RECUSADO.texto(), erro)
}

/** Quanto do arquivo já foi lido, para estimar o espaço que falta. */
private class FluxoContado(origem: InputStream) : FilterInputStream(origem) {
    var lidos = 0L
        private set

    override fun read(b: ByteArray, off: Int, len: Int): Int = super.read(b, off, len).also { if (it > 0) lidos += it }
}
