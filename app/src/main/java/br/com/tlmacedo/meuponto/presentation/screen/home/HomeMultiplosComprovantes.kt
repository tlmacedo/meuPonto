// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/home/HomeMultiplosComprovantes.kt
package br.com.tlmacedo.meuponto.presentation.screen.home

import br.com.tlmacedo.meuponto.presentation.components.diaMes
import kotlin.coroutines.cancellation.CancellationException
import android.net.Uri
import br.com.tlmacedo.meuponto.data.local.database.dao.FotoComprovanteDao
import br.com.tlmacedo.meuponto.domain.extensions.isFaltaInjustificadaOrFalse
import br.com.tlmacedo.meuponto.domain.extensions.isFeriasOrFalse
import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.model.FotoOrigem
import br.com.tlmacedo.meuponto.domain.model.PontoOcrResult
import br.com.tlmacedo.meuponto.domain.usecase.notificacao.AgendarLembretesProximoEventoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ObterResumoDiaCompletoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ponto.RegistrarPontoUseCase
import br.com.tlmacedo.meuponto.util.foto.ImageHashCalculator
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import timber.log.Timber
import android.content.Context
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.presentation.util.formaPlural

/**
 * Registro de vários comprovantes lidos numa mesma imagem. Cada um entra na data que foi
 * lida nele; se alguma não é a da tela, o usuário confirma uma vez antes (C-60).
 */
internal class HomeMultiplosComprovantes(
    private val context: Context,
    private val _uiState: MutableStateFlow<HomeUiState>,
    private val _uiEvent: MutableSharedFlow<HomeUiEvent>,
    private val registrarPontoUseCase: RegistrarPontoUseCase,
    private val obterResumoDiaCompletoUseCase: ObterResumoDiaCompletoUseCase,
    private val fotoComprovanteDao: FotoComprovanteDao,
    private val imageHashCalculator: ImageHashCalculator,
    private val agendarLembretesProximoEventoUseCase: AgendarLembretesProximoEventoUseCase,
    private val compartilhado: HomeEstadoCompartilhado,
    private val carregarBancoHoras: () -> Unit,
    private val carregarPontosDoDia: () -> Unit,
    private val salvarFotoComprovante: suspend (Uri, Long, Long, LocalDateTime, FotoOrigem) -> Unit
) {
    private val dataDaTela: LocalDate
        get() = _uiState.value.registrarPontoModal?.dataCompetencia ?: _uiState.value.dataSelecionada

    private class Candidato(val parametros: RegistrarPontoUseCase.Parametros, val imagem: Uri?)

    /** Contagem do que ficou de fora, para o resumo dizer quantos e por quê. */
    private class Recusas {
        var divergencia = 0
        var proximos = 0
        var futuros = 0
        var diaSemRegistro = 0
        var semHora = 0
        var erros = 0
        var outros = 0

        fun texto(context: Context): String = listOf(
            divergencia to R.string.home_ignorados_por_divergencia_de_dados,
            proximos to R.string.home_a_menos_de_5_min_de_outro,
            futuros to R.string.home_com_data_no_futuro,
            diaSemRegistro to R.string.home_em_dia_sem_registro,
            semHora to R.string.home_sem_hora_legivel,
            erros to R.string.home_com_erro_ao_registrar,
            outros to R.string.home_recusados_por_outra_regra_do_ponto
        ).filter { it.first > 0 }.joinToString("") { " ${it.first} ${context.getString(it.second)}." }
    }

    /** Registra direto quando todas as datas são a da tela; senão pergunta uma vez. */
    internal suspend fun avaliar(resultados: List<PontoOcrResult>) {
        val tela = dataDaTela
        val diferentes = resultados.mapNotNull { it.data }
            .filter { it != tela && !it.isAfter(LocalDate.now()) }
            .distinct()
            .sorted()
        if (diferentes.isEmpty()) {
            registrar(resultados)
        } else {
            val aviso = AvisoRegistro.DatasNoLote(resultados, diferentes, tela)
            _uiState.update {
                it.copy(registrarPontoModal = it.registrarPontoModal?.copy(aviso = aviso, isProcessingOcr = false))
            }
        }
    }

    internal suspend fun registrar(resultados: List<PontoOcrResult>) {
        val tela = dataDaTela
        val emprego = _uiState.value.empregoAtivo ?: return
        val configuracao = _uiState.value.configuracaoEmprego ?: return
        _uiState.update { it.copy(registrarPontoModal = null) }

        val recusas = Recusas()
        val candidatos = mutableListOf<Candidato>()
        for (resultado in resultados) {
            // Uma falha de leitura não derruba o lote: conta e segue para o próximo.
            protegendo(recusas) {
                val data = resultado.data ?: tela
                val hora = resultado.hora
                when {
                    jaUsado(resultado) -> recusas.divergencia++
                    data.isAfter(LocalDate.now()) -> recusas.futuros++
                    configuracao.fotoValidarComprovante && !pertenceAoEmprego(resultado, emprego) ->
                        recusas.divergencia++
                    // No lote não há revisão: sem hora lida, não se inventa uma.
                    hora == null -> recusas.semHora++
                    // O dia da tela já é barrado pelo botão; os outros precisam ser conferidos aqui.
                    data != tela && diaSemRegistro(emprego.id, data) -> recusas.diaSemRegistro++
                    else -> {
                        val nsr = resultado.nsr?.replace(Regex("[^0-9]"), "")?.replaceFirst("^0+".toRegex(), "")
                        candidatos.add(
                            Candidato(
                                parametros = RegistrarPontoUseCase.Parametros(
                                    empregoId = emprego.id,
                                    dataHora = LocalDateTime.of(data, hora),
                                    nsr = if (configuracao.habilitarNsr) nsr else null
                                ),
                                imagem = resultado.imagemRecortadaPath?.let { Uri.fromFile(File(it)) }
                            )
                        )
                    }
                }
            }
        }

        val registrados = mutableListOf<LocalDateTime>()
        // Em ordem cronológica, para o índice de cada ponto (e a tolerância) sair certo.
        for (candidato in candidatos.sortedBy { it.parametros.dataHora }) {
            val dataHora = candidato.parametros.dataHora ?: continue
            protegendo(recusas) {
                when (val resultado = registrarPontoUseCase(candidato.parametros)) {
                    is RegistrarPontoUseCase.Resultado.Sucesso -> {
                        registrados.add(dataHora)
                        candidato.imagem?.let {
                            salvarFotoComprovante(it, resultado.pontoId, emprego.id, dataHora, FotoOrigem.GALERIA)
                        }
                    }

                    is RegistrarPontoUseCase.Resultado.IntervaloMinimo -> recusas.proximos++
                    else -> {
                        Timber.w("evento=home_lote_recusado dataHora=%s recebido=%s", dataHora, resultado)
                        recusas.outros++
                    }
                }
            }
        }

        avisarResumo(registrados, tela, recusas)
        if (candidatos.isEmpty()) return
        carregarPontosDoDia()
        carregarBancoHoras()

        // Reagenda notificações com base no horário real do último ponto de hoje.
        registrados.filter { it.toLocalDate() == LocalDate.now() }.maxOrNull()?.let {
            agendarLembretesProximoEventoUseCase(empregoId = emprego.id, dataHoraRegistrada = it)
        }
    }

    private inline fun protegendo(recusas: Recusas, bloco: () -> Unit) {
        try {
            bloco()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Timber.e(e, "evento=home_lote_falha")
            recusas.erros++
        }
    }

    private suspend fun avisarResumo(registrados: List<LocalDateTime>, tela: LocalDate, recusas: Recusas) {
        if (registrados.isEmpty()) {
            val soDivergencia = recusas.texto(context) == " ${recusas.divergencia} ${context.getString(R.string.home_ignorados_por_divergencia_de_dados)}."
            _uiEvent.emit(
                HomeUiEvent.MostrarErro(
                    if (soDivergencia) context.getString(R.string.home_nenhum_comprovante_valido_encontrado_na_imagem)
                    else context.getString(R.string.home_nenhum_ponto_registrado) + recusas.texto(context)
                )
            )
            return
        }
        val datas = registrados.map { it.toLocalDate() }.distinct().sorted()
        // Registrou fora do dia aberto: o resumo diz em quais dias.
        val emQuais = if (datas.all { it == tela }) "" else datas.joinToString(prefix = context.getString(R.string.home_prefixo_em)) { diaMes(it, LocalDate.now()) }
        val quantos = context.resources.getQuantityString(
            R.plurals.home_registrados_pontos, formaPlural(registrados.size), registrados.size
        )
        _uiEvent.emit(HomeUiEvent.MostrarMensagem("$quantos$emQuais.${recusas.texto(context)}"))
    }

    private suspend fun jaUsado(resultado: PontoOcrResult): Boolean {
        val caminho = resultado.imagemRecortadaPath ?: return false
        val hash = imageHashCalculator.calculateSha256(File(caminho)) ?: return false
        return fotoComprovanteDao.buscarPorHash(hash) != null
    }

    private suspend fun diaSemRegistro(empregoId: Long, data: LocalDate): Boolean {
        val tipo = obterResumoDiaCompletoUseCase.observar(empregoId, data).first().resumoDia.tipoAusencia
        return tipo.isFeriasOrFalse || tipo.isFaltaInjustificadaOrFalse
    }

    /** Mesmas conferências de trabalhador e empresa do comprovante único. */
    private fun pertenceAoEmprego(resultado: PontoOcrResult, emprego: Emprego): Boolean {
        val nomeUsuario = compartilhado.usuarioLogado?.nome ?: ""
        val nomeValido = resultado.nomeTrabalhador?.let {
            it.contains(nomeUsuario, ignoreCase = true) || nomeUsuario.contains(it, ignoreCase = true)
        } ?: true
        if (!nomeValido) return false

        val cnpjLido = resultado.cnpj
        if (cnpjLido != null && !emprego.cnpj.isNullOrBlank()) {
            return cnpjLido.replace(Regex("[^0-9]"), "") == emprego.cnpj.replace(Regex("[^0-9]"), "")
        }
        val empresaLida = resultado.nomeEmpresaOcr
        if (cnpjLido.isNullOrBlank() && !empresaLida.isNullOrBlank()) {
            val atual = (emprego.razaoSocial ?: emprego.nome).uppercase()
            val lida = empresaLida.uppercase()
            return lida.contains(atual.take(8), ignoreCase = true) || atual.contains(lida.take(8), ignoreCase = true)
        }
        return true
    }
}
