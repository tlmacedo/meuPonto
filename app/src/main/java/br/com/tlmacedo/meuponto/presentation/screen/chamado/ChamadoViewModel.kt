// app/src/main/java/br/com/tlmacedo/meuponto/presentation/chamado/ChamadoViewModel.kt
package br.com.tlmacedo.meuponto.presentation.screen.chamado

import android.content.Context
import android.net.Uri
import android.os.Build
import androidx.annotation.StringRes
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.tlmacedo.meuponto.BuildConfig
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.core.texto.ResolvedorTextos
import br.com.tlmacedo.meuponto.data.local.preferences.ChamadoSyncPreferences
import br.com.tlmacedo.meuponto.data.service.chamado.ChamadoPackageParams
import br.com.tlmacedo.meuponto.data.service.chamado.ChamadoPackageResult
import br.com.tlmacedo.meuponto.data.service.chamado.ChamadoPackageService
import br.com.tlmacedo.meuponto.data.service.chamado.ChamadoUsuarioResolver
import br.com.tlmacedo.meuponto.domain.model.chamado.AvaliacaoChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.CategoriaChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.Chamado
import br.com.tlmacedo.meuponto.domain.model.chamado.PrioridadeChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.StatusChamado
import br.com.tlmacedo.meuponto.domain.repository.ChamadoRepository
import br.com.tlmacedo.meuponto.domain.repository.ChamadoSyncRepository
import br.com.tlmacedo.meuponto.domain.service.ChamadoIdentificadorService
import br.com.tlmacedo.meuponto.presentation.navigation.MeuPontoDestinations
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDateTime
import javax.inject.Inject

@HiltViewModel
class ChamadoViewModel @Inject constructor(
    private val chamadoRepository: ChamadoRepository,
    private val chamadoIdentificadorService: ChamadoIdentificadorService,
    private val chamadoUsuarioResolver: ChamadoUsuarioResolver,
    private val chamadoPackageService: ChamadoPackageService,
    private val chamadoSyncRepository: ChamadoSyncRepository,
    private val chamadoSyncPreferences: ChamadoSyncPreferences,
    @ApplicationContext private val context: Context,
    private val textos: ResolvedorTextos,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val _uiState = MutableStateFlow(ChamadoUiState())
    val uiState: StateFlow<ChamadoUiState> = _uiState.asStateFlow()

    init {
        _uiState.update { it.copy(envioAutomatico = chamadoSyncRepository.habilitado) }
        verificarLimiteAguardandoValidacao()

        val chamadoOrigemId = savedStateHandle.get<Long>(MeuPontoDestinations.ARG_CHAMADO_ORIGEM_ID)
            ?.takeIf { it > 0L }
        if (chamadoOrigemId != null) carregarChamadoOrigem(chamadoOrigemId)
    }

    private fun verificarLimiteAguardandoValidacao() {
        viewModelScope.launch {
            val total = withContext(Dispatchers.IO) {
                chamadoRepository.contarAguardandoFechamento()
            }
            if (total >= LIMITE_CHAMADOS_AGUARDANDO_FECHAMENTO) {
                _uiState.update {
                    it.copy(
                        erro = texto(R.string.chamado_limite_aguardando, total),
                        aguardandoValidacao = total,
                        limiteAguardandoValidacaoAtingido = true,
                    )
                }
            }
        }
    }

    private fun carregarChamadoOrigem(chamadoOrigemId: Long) {
        viewModelScope.launch {
            chamadoRepository.buscarPorId(chamadoOrigemId)?.let { chamado ->
                // Título e descrição viram conteúdo do chamado enviado ao suporte: ficam literais.
                _uiState.update {
                    it.copy(
                        chamadoOrigemId = chamado.id,
                        tituloInicial = "Retorno: ${chamado.titulo}",
                        descricaoInicial = buildString {
                            append("Estou reabrindo a análise do chamado ${chamado.identificador}.")
                            append("\n\nProblema original:\n")
                            append(chamado.descricao)
                            append("\n\nO que aconteceu após testar novamente:\n")
                        },
                        categoriaInicial = chamado.categoria,
                        prioridadeInicial = chamado.prioridade
                    )
                }
            }
        }
    }

    fun criarChamado(
        titulo: String,
        descricao: String,
        passosParaReproduzir: String? = null,
        categoria: CategoriaChamado,
        prioridade: PrioridadeChamado,
        anexos: List<Uri>
    ) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    erro = null,
                    sucesso = null,
                    pacote = null,
                    aguardandoValidacao = 0,
                    limiteAguardandoValidacaoAtingido = false,
                )
            }

            // Segurança: no máximo 2 chamados resolvidos pela equipe podem ficar
            // aguardando o usuário testar/fechar ao mesmo tempo — evita acúmulo
            // indefinido de retornos sem confirmação. O backend também aplica esse
            // limite (defesa em profundidade), mas o bloqueio local evita a viagem
            // de rede e dá feedback imediato.
            val pendentesFechamento = withContext(Dispatchers.IO) {
                chamadoRepository.contarAguardandoFechamento()
            }
            if (pendentesFechamento >= LIMITE_CHAMADOS_AGUARDANDO_FECHAMENTO) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        erro = texto(R.string.chamado_limite_aguardando, pendentesFechamento),
                        aguardandoValidacao = pendentesFechamento,
                        limiteAguardandoValidacaoAtingido = true,
                    )
                }
                return@launch
            }

            val usuario = withContext(Dispatchers.IO) {
                chamadoUsuarioResolver.resolver()
            }
            if (usuario == null) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        erro = texto(R.string.chamado_criar_retorno_origem_erro_usuario)
                    )
                }
                return@launch
            }

            val deviceInfo = """
                App: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})
                Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})
                Device: ${Build.MANUFACTURER} ${Build.MODEL}
            """.trimIndent()

            val deviceModel = "${Build.MANUFACTURER} ${Build.MODEL}".trim()
            val identificador = withContext(Dispatchers.IO) {
                gerarIdentificadorUnico(
                    usuarioEmail = usuario.email,
                    deviceModel = deviceModel,
                    installationId = chamadoSyncPreferences.installationId,
                )
            }
            val criadoEm = LocalDateTime.now()

            val chamado = Chamado(
                id = 0L,
                identificador = identificador,
                titulo = titulo,
                descricao = descricao,
                passosParaReproduzir = passosParaReproduzir,
                deviceInfo = deviceInfo,
                categoria = categoria,
                prioridade = prioridade,
                status = StatusChamado.ABERTO,
                empregoId = null,
                usuarioEmail = usuario.email,
                usuarioNome = usuario.nome,
                criadoEm = criadoEm,
                atualizadoEm = criadoEm,
                resposta = null,
                anexos = null,
                resolvidoEm = null,
                avaliacaoNota = null,
                avaliacaoComentario = null,
                avaliadoEm = null
            )

            chamadoRepository.criar(chamado, anexos)
                .onSuccess { chamadoCriado ->
                    // Fluxo online: o chamado já entrou na outbox dentro de criar()
                    // e será enviado automaticamente — nada de gerar/compartilhar ZIP.
                    if (chamadoSyncRepository.habilitado) {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                sucesso = texto(
                                    R.string.chamado_criado_envio_automatico,
                                    chamadoCriado.identificador,
                                ),
                                pacote = null,
                                chamadoCriadoId = chamadoCriado.id
                            )
                        }
                        return@onSuccess
                    }

                    val historico = withContext(Dispatchers.IO) {
                        chamadoRepository.buscarHistorico(chamadoCriado.id)
                    }
                    val pacote = withContext(Dispatchers.IO) {
                        chamadoPackageService.criarPacote(
                            ChamadoPackageParams(
                                identificador = chamadoCriado.identificador,
                                titulo = titulo,
                                descricao = descricao,
                                passosParaReproduzir = passosParaReproduzir,
                                categoria = categoria,
                                prioridade = prioridade,
                                usuario = usuario,
                                anexos = anexos,
                                criadoEm = chamadoCriado.criadoEm,
                                tokenSync = chamadoCriado.tokenSync,
                                sequencia = 1,
                                historico = historico
                            )
                        )
                    }
                    withContext(Dispatchers.IO) {
                        chamadoRepository.atualizarStatus(
                            chamadoId = chamadoCriado.id,
                            novoStatus = StatusChamado.PACOTE_EXPORTADO,
                            mensagem = "PACOTE_EXPORTADO: pacote inicial do chamado gerado para envio à equipe."
                        )
                    }
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            sucesso = texto(R.string.chamado_criado_pacote_pronto, chamadoCriado.identificador),
                            pacote = pacote,
                            chamadoCriadoId = chamadoCriado.id
                        )
                    }
                }
                .onFailure { e ->
                    _uiState.update {
                        it.copy(isLoading = false, erro = textos.deFalha(e))
                    }
                }
        }
    }

    private suspend fun gerarIdentificadorUnico(
        usuarioEmail: String,
        deviceModel: String,
        installationId: String,
    ): String {
        repeat(5) {
            val candidato = chamadoIdentificadorService.gerar(
                usuarioEmail = usuarioEmail,
                deviceModel = deviceModel,
                installationId = installationId,
            )
            if (chamadoRepository.buscarPorIdentificador(candidato) == null) {
                return candidato
            }
        }

        error(texto(R.string.chamado_erro_identificador_unico))
    }

    /**
     * Marca o chamado como enviado quando o pacote é entregue ao fluxo de
     * compartilhamento do WhatsApp.
     *
     * O Android não informa se a mensagem foi lida ou entregue ao contato;
     * o registro representa o início bem-sucedido do compartilhamento.
     */
    fun onCompartilhamentoWhatsAppIniciado(chamadoId: Long) {
        viewModelScope.launch {
            val chamado = withContext(Dispatchers.IO) {
                chamadoRepository.buscarPorId(chamadoId)
            } ?: return@launch

            if (
                chamado.status == StatusChamado.ENVIADO_PARA_EQUIPE ||
                chamado.status != StatusChamado.PACOTE_EXPORTADO
            ) {
                return@launch
            }

            val resultado = withContext(Dispatchers.IO) {
                chamadoRepository.atualizarStatus(
                    chamadoId = chamadoId,
                    novoStatus = StatusChamado.ENVIADO_PARA_EQUIPE,
                    mensagem = "PACOTE_ENVIADO_PARA_EQUIPE: " +
                            "compartilhamento iniciado pelo WhatsApp."
                )
            }

            resultado
                .onSuccess {
                    _uiState.update { state ->
                        state.copy(
                            sucesso = texto(R.string.chamado_whatsapp_enviado)
                        )
                    }
                }
                .onFailure { erro ->
                    _uiState.update { state ->
                        state.copy(
                            erro = textos.deFalha(erro)
                                ?: texto(R.string.chamado_whatsapp_falha)
                        )
                    }
                }
        }
    }

    fun avaliarChamado(chamadoId: Long, nota: Int, comentario: String?) {
        viewModelScope.launch {
            val avaliacao = AvaliacaoChamado(
                nota = nota,
                comentario = comentario,
                avaliadoEm = LocalDateTime.now()
            )
            chamadoRepository.salvarAvaliacao(chamadoId, avaliacao)
        }
    }

    private fun texto(@StringRes id: Int, vararg args: Any): String =
        if (args.isEmpty()) context.resources.getString(id) else context.resources.getString(id, *args)

    fun limparMensagens() {
        _uiState.update { it.copy(sucesso = null, erro = null) }
    }

    companion object {
        /** Máximo de chamados resolvidos pela equipe aguardando fechamento simultaneamente. */
        const val LIMITE_CHAMADOS_AGUARDANDO_FECHAMENTO = 2
    }
}

data class ChamadoUiState(
    val isLoading: Boolean = false,
    /** true quando o backend de chamados está configurado: criar = envio automático, sem ZIP. */
    val envioAutomatico: Boolean = false,
    val sucesso: String? = null,
    val erro: String? = null,
    val pacote: ChamadoPackageResult? = null,
    val chamadoCriadoId: Long? = null,
    val chamadoOrigemId: Long? = null,
    val tituloInicial: String = "",
    val descricaoInicial: String = "",
    val categoriaInicial: CategoriaChamado = CategoriaChamado.SUPORTE,
    val prioridadeInicial: PrioridadeChamado = PrioridadeChamado.MEDIA,
    val aguardandoValidacao: Int = 0,
    val limiteAguardandoValidacaoAtingido: Boolean = false,
)
