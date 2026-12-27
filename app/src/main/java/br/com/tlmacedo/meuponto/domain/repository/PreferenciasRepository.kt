// file: app/src/main/java/br/com/tlmacedo/meuponto/domain/repository/PreferenciasRepository.kt
package br.com.tlmacedo.meuponto.domain.repository

import br.com.tlmacedo.meuponto.domain.model.privacidade.ConfiguracaoBloqueio
import br.com.tlmacedo.meuponto.domain.model.privacidade.ConfiguracaoVisibilidade
import br.com.tlmacedo.meuponto.domain.model.privacidade.TempoParaBloquear
import br.com.tlmacedo.meuponto.domain.model.OpcoesCompartilhamentoDia
import br.com.tlmacedo.meuponto.domain.model.ConfiguracaoNotificacoes
import kotlinx.coroutines.flow.Flow
import br.com.tlmacedo.meuponto.domain.model.notificacao.TomMensagensNotificacao

/**
 * Interface do repositório de preferências do usuário.
 *
 * Define o contrato para operações de leitura/escrita de preferências
 * persistentes usando DataStore, seguindo o princípio de inversão
 * de dependência (DIP).
 *
 * @author Thiago
 * @since 2.0.0
 * @updated 12.0.0 - Adicionadas preferências de Autenticação e Biometria
 */
interface PreferenciasRepository {

    // ========================================================================
    // Autenticação e Segurança (Fase 1)
    // ========================================================================

    /**
     * Verifica se o recurso de "Lembrar-me" está ativo.
     *
     * @return true se ativo
     */
    suspend fun isLembrarMeAtivo(): Boolean

    /**
     * Define o status do recurso "Lembrar-me".
     *
     * @param ativo Novo status
     */
    suspend fun definirLembrarMe(ativo: Boolean)

    /**
     * Observa o status do "Lembrar-me" de forma reativa.
     *
     * @return Flow com o status
     */
    fun observarLembrarMe(): Flow<Boolean>

    /**
     * Obtém o e-mail do último usuário logado (usado para preencher o campo de login).
     *
     * @return E-mail ou null
     */
    suspend fun obterUltimoEmailLogado(): String?

    /**
     * Define o e-mail do último usuário logado.
     *
     * @param email E-mail a ser salvo
     */
    suspend fun definirUltimoEmailLogado(email: String)

    // ------------------------------------------------------------------------
    // Bloqueio do app (C-100)
    // ------------------------------------------------------------------------

    /** Observa biometria, bloqueio automático e tempo; as duas chaves começam desligadas. */
    fun observarConfiguracaoBloqueio(): Flow<ConfiguracaoBloqueio>

    /**
     * Liga ou desliga o bloqueio por biometria; desligar também desliga o bloqueio automático.
     * Quem liga precisa antes ter confirmado a credencial do aparelho.
     */
    suspend fun definirBloqueioPorBiometria(habilitado: Boolean)

    /** Liga ou desliga o bloqueio automático. */
    suspend fun definirBloqueioAutomatico(habilitado: Boolean)

    /** Define depois de quanto tempo fora do app ele volta a bloquear. */
    suspend fun definirTempoParaBloquear(tempo: TempoParaBloquear)

    /** Indica se falta avisar que o bloqueio foi desligado por o aparelho não ter bloqueio de tela. */
    fun observarAvisoBloqueioDesligadoPendente(): Flow<Boolean>

    /** Marca ou limpa o aviso de bloqueio desligado. */
    suspend fun definirAvisoBloqueioDesligadoPendente(pendente: Boolean)

    // ------------------------------------------------------------------------
    // Visibilidade (C-100)
    // ------------------------------------------------------------------------

    /** Observa as duas chaves de visibilidade; ambas começam desligadas. */
    fun observarConfiguracaoVisibilidade(): Flow<ConfiguracaoVisibilidade>

    /** Liga ou desliga "Ocultar na tela de recentes". */
    suspend fun definirOcultarRecentes(habilitado: Boolean)

    /** Liga ou desliga "Bloquear captura de tela". */
    suspend fun definirBloquearCaptura(habilitado: Boolean)

    /**
     * Apaga as chaves antigas já substituídas; se alguma estava ligada, deixa o aviso pendente.
     * Idempotente.
     *
     * @return true se alguma chave antiga apagada agora estava ligada
     */
    suspend fun migrarChavesAntigasDePrivacidade(): Boolean

    /** Indica se ainda falta avisar que as opções antigas de privacidade voltaram desligadas. */
    fun observarAvisoChavesAntigasPendente(): Flow<Boolean>

    /** Registra que o aviso das chaves antigas já foi mostrado. */
    suspend fun marcarAvisoChavesAntigasVisto()

    // ========================================================================
    // Emprego Ativo
    // ========================================================================

    /**
     * Obtém o ID do emprego atualmente ativo.
     *
     * @return ID do emprego ativo ou null se nenhum foi selecionado
     */
    suspend fun obterEmpregoAtivoId(): Long?

    /**
     * Define o emprego ativo.
     *
     * @param empregoId ID do emprego a ser definido como ativo
     */
    suspend fun definirEmpregoAtivoId(empregoId: Long)

    /**
     * Observa o ID do emprego ativo de forma reativa.
     *
     * @return Flow que emite o ID sempre que houver mudanças
     */
    fun observarEmpregoAtivoId(): Flow<Long?>

    /**
     * Limpa o emprego ativo (desseleciona).
     */
    suspend fun limparEmpregoAtivo()

    // ========================================================================
    // Primeira Execução / Onboarding
    // ========================================================================

    /**
     * Verifica se é a primeira execução do app.
     *
     * @return true se é a primeira execução
     */
    suspend fun isPrimeiraExecucao(): Boolean

    /**
     * Marca que o onboarding foi concluído.
     */
    suspend fun marcarOnboardingConcluido()

    /**
     * Observa o status de primeira execução de forma reativa.
     *
     * @return Flow que emite true se é primeira execução
     */
    fun observarPrimeiraExecucao(): Flow<Boolean>

    // ========================================================================
    // Configurações Gerais do App
    // ========================================================================

    /**
     * Obtém o tema do app (claro, escuro, sistema).
     *
     * @return Tema configurado ("light", "dark", "system")
     */
    suspend fun obterTema(): String

    /**
     * Define o tema do app.
     *
     * @param tema Tema a ser aplicado
     */
    suspend fun definirTema(tema: String)

    /**
     * Observa o tema de forma reativa.
     *
     * @return Flow que emite o tema sempre que houver mudanças
     */
    fun observarTema(): Flow<String>

    /**
     * Obtém o estilo de visualização dos turnos na Home (linha do tempo, blocos).
     *
     * @return Estilo configurado ("timeline", "blocos")
     */
    suspend fun obterEstiloVisualizacaoTurno(): String

    /**
     * Define o estilo de visualização dos turnos na Home.
     *
     * @param estilo Estilo a ser aplicado
     */
    suspend fun definirEstiloVisualizacaoTurno(estilo: String)

    /**
     * Observa o estilo de visualização dos turnos de forma reativa.
     *
     * @return Flow que emite o estilo sempre que houver mudanças
     */
    fun observarEstiloVisualizacaoTurno(): Flow<String>

    /**
     * Obtém se as notificações estão habilitadas globalmente.
     *
     * @return true se notificações estão habilitadas
     */
    suspend fun isNotificacoesHabilitadas(): Boolean

    /**
     * Define se as notificações estão habilitadas.
     *
     * @param habilitadas Status das notificações
     */
    suspend fun definirNotificacoesHabilitadas(habilitadas: Boolean)

    /**
     * Observa o status das notificações de forma reativa.
     *
     * @return Flow que emite o status sempre que houver mudanças
     */
    fun observarNotificacoesHabilitadas(): Flow<Boolean>

    // ---- Preferências granulares de notificação ----

    suspend fun isLembreteEntradaHabilitado(): Boolean
    suspend fun definirLembreteEntrada(habilitado: Boolean)
    fun observarLembreteEntrada(): Flow<Boolean>

    suspend fun isLembreteSaidaHabilitado(): Boolean
    suspend fun definirLembreteSaida(habilitado: Boolean)
    fun observarLembreteSaida(): Flow<Boolean>

    suspend fun isLembreteIntervaloHabilitado(): Boolean
    suspend fun definirLembreteIntervalo(habilitado: Boolean)
    fun observarLembreteIntervalo(): Flow<Boolean>

    suspend fun isAlertaHoraExtraHabilitado(): Boolean
    suspend fun definirAlertaHoraExtra(habilitado: Boolean)
    fun observarAlertaHoraExtra(): Flow<Boolean>

    suspend fun isAlertaJornadaMaximaHabilitado(): Boolean
    suspend fun definirAlertaJornadaMaxima(habilitado: Boolean)
    fun observarAlertaJornadaMaxima(): Flow<Boolean>

    suspend fun isVibracaoHabilitada(): Boolean
    suspend fun definirVibracao(habilitado: Boolean)
    fun observarVibracao(): Flow<Boolean>

    /** Estilo das mensagens de lembrete (Sérias, Misturar, Engraçadas). Padrão: Misturar. */
    suspend fun obterTomMensagensNotificacao(): TomMensagensNotificacao
    fun observarTomMensagensNotificacao(): Flow<TomMensagensNotificacao>
    suspend fun definirTomMensagensNotificacao(tom: TomMensagensNotificacao)

    suspend fun isSomHabilitado(): Boolean
    suspend fun definirSom(habilitado: Boolean)
    fun observarSom(): Flow<Boolean>

    // ========================================================================
    // Configurações de Jornada (Padrões Globais)
    // ========================================================================

    /**
     * Obtém a carga horária diária padrão em minutos.
     * Valor default: 480 (8 horas).
     */
    suspend fun obterCargaHorariaPadrao(): Int

    /**
     * Define a carga horária diária padrão.
     */
    suspend fun definirCargaHorariaPadrao(minutos: Int)

    /**
     * Observa a carga horária padrão.
     */
    fun observarCargaHorariaPadrao(): Flow<Int>

    /**
     * Obtém o intervalo mínimo padrão em minutos.
     * Valor default: 60 (1 hora).
     */
    suspend fun obterIntervaloMinimoPadrao(): Int

    /**
     * Define o intervalo mínimo padrão.
     */
    suspend fun definirIntervaloMinimoPadrao(minutos: Int)

    /**
     * Observa o intervalo mínimo padrão.
     */
    fun observarIntervaloMinimoPadrao(): Flow<Int>

    /**
     * Obtém a tolerância geral padrão em minutos.
     * Valor default: 10 minutos.
     */
    suspend fun obterToleranciaGeralPadrao(): Int

    /**
     * Define a tolerância geral padrão.
     */
    suspend fun definirToleranciaGeralPadrao(minutos: Int)

    /**
     * Observa a tolerância geral padrão.
     */
    fun observarToleranciaGeralPadrao(): Flow<Int>

    // ========================================================================
    // Aparência — Material You (Cores Dinâmicas)
    // ========================================================================

    fun observarCorDinamica(): Flow<Boolean>
    suspend fun definirCorDinamica(enabled: Boolean)

    // ========================================================================
    // Preferências de UI da Home
    // ========================================================================

    /**
     * Obtém o estilo de exibição do card "Resumo do Dia" na Home
     * (expandido, compacto ou minimizado).
     *
     * @return Estilo configurado ("expandido", "compacto", "minimizado")
     */
    suspend fun obterEstiloResumoDia(): String

    /**
     * Define o estilo de exibição do card "Resumo do Dia" na Home.
     *
     * @param estilo Estilo a ser aplicado
     */
    suspend fun definirEstiloResumoDia(estilo: String)

    /**
     * Observa o estilo de exibição do card "Resumo do Dia" de forma reativa.
     *
     * @return Flow que emite o estilo sempre que houver mudanças
     */
    fun observarEstiloResumoDia(): Flow<String>

    /**
     * Obtém as caixas lembradas da folha "Compartilhar o dia" (horários, trabalhado, saldo,
     * banco de horas e comprovantes). Sem gravação anterior: só horários e trabalhado.
     */
    suspend fun obterOpcoesCompartilhamentoDia(): OpcoesCompartilhamentoDia

    /** Grava as caixas escolhidas para a próxima vez que o usuário compartilhar o dia. */
    suspend fun definirOpcoesCompartilhamentoDia(opcoes: OpcoesCompartilhamentoDia)

    suspend fun isManterResumoBotaoRegistroFixos(): Boolean
    suspend fun definirManterResumoBotaoRegistroFixos(fixo: Boolean)
    fun observarManterResumoBotaoRegistroFixos(): Flow<Boolean>
    suspend fun obterResumoPeriodoItensVisiveis(): Set<String>
    suspend fun definirResumoPeriodoItensVisiveis(itens: Set<String>)
    fun observarResumoPeriodoItensVisiveis(): Flow<Set<String>>
    suspend fun obterResumoPeriodoOrdemItens(): List<String>
    suspend fun definirResumoPeriodoOrdemItens(ordem: List<String>)
    fun observarResumoPeriodoOrdemItens(): Flow<List<String>>

    /**
     * Preferência visual do Histórico.
     *
     * true = calendário, false = lista.
     * O padrão é calendário para manter a tela mais visual na primeira abertura.
     */
    suspend fun isHistoricoVisualizacaoCalendario(): Boolean
    suspend fun definirHistoricoVisualizacaoCalendario(calendario: Boolean)
    fun observarHistoricoVisualizacaoCalendario(): Flow<Boolean>

    /**
     * Preferência do resumo do Histórico: true = resumo do ciclo do banco de horas,
     * false = mês de RH (padrão).
     */
    suspend fun isHistoricoResumoCiclo(): Boolean
    suspend fun definirHistoricoResumoCiclo(ciclo: Boolean)
    fun observarHistoricoResumoCiclo(): Flow<Boolean>

    // ---- Dicas e Onboarding ----
    suspend fun isDicaArrastarResumoVista(): Boolean
    suspend fun marcarDicaArrastarResumoVista()
    fun observarDicaArrastarResumoVista(): Flow<Boolean>

    // ========================================================================
    // Avaliação na Play Store
    // ========================================================================

    /** Incrementa o contador de pontos registrados e retorna o novo total. */
    suspend fun incrementarTotalPontosRegistrados(): Int

    /** Retorna true se o pedido de avaliação já foi exibido ao usuário. */
    suspend fun isAvaliacaoJaSolicitada(): Boolean

    /** Marca que o pedido de avaliação foi exibido. */
    suspend fun marcarAvaliacaoSolicitada()

    // ========================================================================
    // Utilitários
    // ========================================================================

    // ========================================================================
    // Perfil do Usuário
    // ========================================================================

    suspend fun obterApelidoUsuario(): String?
    suspend fun definirApelidoUsuario(apelido: String)
    fun observarApelidoUsuario(): Flow<String?>

    // ========================================================================
    // Configuração detalhada de notificações
    // ========================================================================

    fun observarConfiguracaoNotificacoes(): Flow<ConfiguracaoNotificacoes>
    fun observarConfiguracaoNotificacoes(empregoId: Long): Flow<ConfiguracaoNotificacoes>
    suspend fun obterConfiguracaoNotificacoes(): ConfiguracaoNotificacoes
    suspend fun obterConfiguracaoNotificacoes(empregoId: Long): ConfiguracaoNotificacoes
    suspend fun salvarConfiguracaoNotificacoes(config: ConfiguracaoNotificacoes)
    suspend fun salvarConfiguracaoNotificacoes(empregoId: Long, config: ConfiguracaoNotificacoes)

    // Rastreamento de alertas disparados (evita duplicatas no mesmo dia)
    suspend fun obterDataUltimoAlertaTurnoMaximo(): String?
    suspend fun definirDataUltimoAlertaTurnoMaximo(data: String)
    suspend fun obterDataUltimoAlertaJornadaMaxima(): String?
    suspend fun definirDataUltimoAlertaJornadaMaxima(data: String)
    suspend fun obterDataUltimoAlertaJornadaCompleta(): String?
    suspend fun definirDataUltimoAlertaJornadaCompleta(data: String)
    suspend fun obterDataUltimoAlertaSaldoPositivo(): String?
    suspend fun definirDataUltimoAlertaSaldoPositivo(data: String)
    suspend fun obterDataUltimoAlertaSaldoMensal(): String?
    suspend fun definirDataUltimoAlertaSaldoMensal(data: String)
    suspend fun obterDataUltimoAlertaBancoHoras(): String?
    suspend fun definirDataUltimoAlertaBancoHoras(data: String)
    suspend fun obterDataUltimoAlertaMetaSemanal(): String?
    suspend fun definirDataUltimoAlertaMetaSemanal(data: String)
    suspend fun obterDataUltimoAlertaMetaMensal(): String?
    suspend fun definirDataUltimoAlertaMetaMensal(data: String)

    /**
     * Limpa todas as preferências (reset do app).
     */
    suspend fun limparTudo()

}
