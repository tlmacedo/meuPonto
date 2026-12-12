// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/navigation/MeuPontoDestinations.kt
package br.com.tlmacedo.meuponto.presentation.navigation

import android.net.Uri
import java.time.LocalDate

/**
 * Destinos de navegação do aplicativo.
 *
 * @updated 8.3.0 - Adicionadas rotas para Notificações e Privacidade
 * @updated 9.2.0 - Adicionada rota para Lixeira
 * @updated 11.0.0 - Adicionada rota para Auditoria
 * @updated 12.0.0 - Adicionadas rotas para Autenticação (Fase 1)
 * @updated 12.2.0 - Adicionado suporte a data em novos feriados e ausências
 */
object MeuPontoDestinations {
    // Telas principais
    const val HOME_BASE = "home"
    const val HOME = "home?data={data}"
    const val HISTORY_BASE = "history"
    const val HISTORY = "history?filtro={filtro}"
    const val HISTORICO_CICLOS = "historico_ciclos"
    const val GRAFICOS_BASE = "graficos"
    const val GRAFICOS = "graficos?data={data}"
    const val SETTINGS = "settings"
    const val COMPROVANTES_MANAGER = "comprovantes_manager"
    const val ONBOARDING = "onboarding"
    const val ASSINATURA = "assinatura"

    // Argumentos
    const val ARG_DATA = "data"
    const val ARG_PONTO_ID = "pontoId"
    const val ARG_EMPREGO_ID = "empregoId"
    const val ARG_CICLO_INICIO = "cicloInicio"
    const val ARG_FERIADO_ID = "feriadoId"
    const val ARG_AUSENCIA_ID = "ausenciaId"
    const val ARG_TIPO = "tipo"
    const val ARG_VERSAO_ID = "versaoId"
    const val ARG_VERSAO_ID_1 = "versaoId1"
    const val ARG_VERSAO_ID_2 = "versaoId2"
    const val ARG_CARGO_ID = "cargoId"
    const val ARG_CHAMADO_ID = "chamadoId"
    const val ARG_CHAMADO_ORIGEM_ID = "chamadoOrigemId"
    const val ARG_RESPOSTA_URI = "respostaUri"
    const val ARG_FILTRO = "filtro"
    const val ARG_SEARCH_TARGET = "searchTarget"
    const val ARG_AGUARDANDO_VALIDACAO = "aguardandoValidacao"

    // Chamados
    const val CHAMADOS_LIST = "chamados_list"
    const val CHAMADOS_LIST_ROUTE = "$CHAMADOS_LIST?aguardandoValidacao={$ARG_AGUARDANDO_VALIDACAO}"
    const val CHAMADO_DETAIL = "chamado_detail/{$ARG_CHAMADO_ID}?respostaUri={$ARG_RESPOSTA_URI}"
    const val CHAMADO_CREATE_BASE = "chamado_create"
    const val CHAMADO_CREATE = "chamado_create?chamadoOrigemId={$ARG_CHAMADO_ORIGEM_ID}"

    // Pontos
    const val EDIT_PONTO = "edit_ponto/{$ARG_PONTO_ID}"

    // Empregos
    const val GERENCIAR_EMPREGOS = "gerenciar_empregos"
    const val EDITAR_EMPREGO = "editar_emprego/{$ARG_EMPREGO_ID}"
    const val NOVO_EMPREGO = "editar_emprego/-1"
    const val EMPREGO_SETTINGS =
        "emprego/{$ARG_EMPREGO_ID}/settings?searchTarget={$ARG_SEARCH_TARGET}"
    const val OPCOES_REGISTRO = "emprego/{$ARG_EMPREGO_ID}/opcoes_registro"
    const val OPCOES_REGISTRO_ROUTE =
        "$OPCOES_REGISTRO?searchTarget={$ARG_SEARCH_TARGET}"
    const val LOCALIZACAO_TRABALHO = "emprego/{$ARG_EMPREGO_ID}/localizacao_trabalho"

    // Jornada (legacy - sem emprego específico)
    const val CONFIGURACAO_JORNADA = "configuracao_jornada"
    const val CONFIGURACAO_JORNADA_ROUTE =
        "$CONFIGURACAO_JORNADA?searchTarget={$ARG_SEARCH_TARGET}"
    const val HORARIOS_TRABALHO = "horarios_trabalho"

    // Jornada (por emprego)
    const val VERSOES_JORNADA_EMPREGO = "emprego/{$ARG_EMPREGO_ID}/versoes"
    const val EDITAR_VERSAO_EMPREGO = "emprego/{$ARG_EMPREGO_ID}/versoes/{$ARG_VERSAO_ID}"
    const val HORARIOS_VERSAO = "emprego/{$ARG_EMPREGO_ID}/versoes/{$ARG_VERSAO_ID}/horarios"
    const val COMPARAR_VERSOES =
        "emprego/{$ARG_EMPREGO_ID}/comparar/{$ARG_VERSAO_ID_1}/{$ARG_VERSAO_ID_2}"

    // Ajustes de saldo (por emprego)
    const val AJUSTES_SALDO_EMPREGO = "emprego/{$ARG_EMPREGO_ID}/ajustes"

    // Ausências (por emprego)
    const val AUSENCIAS_EMPREGO = "emprego/{$ARG_EMPREGO_ID}/ausencias"

    // Férias (por emprego)
    const val FERIAS_EMPREGO = "emprego/{$ARG_EMPREGO_ID}/ferias"
    const val CICLO_FERIAS = "emprego/{$ARG_EMPREGO_ID}/ferias/ciclo/{$ARG_CICLO_INICIO}"
    const val AJUSTES_FERIAS = "emprego/{$ARG_EMPREGO_ID}/ferias_ajustes"

    // Inícios de ciclo do banco de horas (por emprego)
    const val INICIOS_CICLO_EMPREGO = "emprego/{$ARG_EMPREGO_ID}/inicios_ciclo"

    // Cargos (por emprego)
    const val CARGOS_EMPREGO = "emprego/{$ARG_EMPREGO_ID}/cargos"
    const val NOVO_CARGO_EMPREGO = "emprego/{$ARG_EMPREGO_ID}/cargos/novo"
    const val EDITAR_CARGO_EMPREGO = "emprego/{$ARG_EMPREGO_ID}/cargos/{$ARG_CARGO_ID}"

    // Feriados
    const val NOVO_FERIADO_BASE = "novo_feriado"
    const val NOVO_FERIADO = "novo_feriado?data={$ARG_DATA}"
    const val EDITAR_FERIADO = "editar_feriado/{$ARG_FERIADO_ID}"

    // Ausências (globais)
    const val NOVA_AUSENCIA_BASE = "nova_ausencia"
    const val NOVA_AUSENCIA = "nova_ausencia?tipo={$ARG_TIPO}&data={$ARG_DATA}"
    const val EDITAR_AUSENCIA = "editar_ausencia/{$ARG_AUSENCIA_ID}"

    // Banco de horas (legacy)
    const val AJUSTES_BANCO_HORAS = "ajustes_banco_horas"

    // Personalização e Configurações
    const val MARCADORES = "marcadores"
    const val APARENCIA = "aparencia"
    const val APARENCIA_ROUTE = "$APARENCIA?searchTarget={$ARG_SEARCH_TARGET}"
    const val NOTIFICACOES = "notificacoes"
    const val NOTIFICACOES_ROUTE = "$NOTIFICACOES?searchTarget={$ARG_SEARCH_TARGET}"
    const val CONFIGURACAO_NOTIFICACOES = "configuracao_notificacoes"
    const val NOTIFICACOES_DIA = "notificacoes_dia"
    const val PRIVACIDADE = "privacidade"
    const val PRIVACIDADE_ROUTE = "$PRIVACIDADE?searchTarget={$ARG_SEARCH_TARGET}"
    const val BACKUP = "backup"
    const val BACKUP_ROUTE = "$BACKUP?searchTarget={$ARG_SEARCH_TARGET}"

    // Lixeira (Soft Delete)
    const val LIXEIRA = "lixeira"

    // Auditoria
    const val AUDITORIA = "auditoria"

    // Pendências
    const val PENDENCIAS = "pendencias"

    // Relatórios
    const val RELATORIOS = "relatorios"
    const val HORAS_EXTRAS = "horas_extras"

    // Configurações globais
    const val CONFIGURACOES_GLOBAIS = "configuracoes_globais"

    // Importação
    const val IMPORTAR_PONTO_FACIL = "importar_ponto_facil"

    // Banco de horas — explicação e calculadora
    const val EXPLICACAO_SALDO = "explicacao_saldo"
    const val CALCULADORA_SALARIO = "calculadora_salario"

    // Banco de horas — conciliação do excedente retido com o extrato oficial
    const val CONCILIACAO = "conciliacao"

    // Sobre e Ajuda
    const val SOBRE = "sobre"
    const val AJUDA = "ajuda"
    const val ATUALIZACAO_SOFTWARE = "atualizacao_software"
    const val HISTORICO_ALTERACOES = "historico_alteracoes"
    const val ARG_RECURSO_ID = "recursoId"
    const val GUIA_RECURSOS = "guia_recursos?recursoId={$ARG_RECURSO_ID}"

    // ===== Funções auxiliares =====

    fun guiaRecursos(recursoId: String? = null) =
        if (recursoId != null) "guia_recursos?recursoId=$recursoId" else "guia_recursos"

    fun homeComData(data: String) = "home?data=$data"
    fun graficosComData(data: String) = "$GRAFICOS_BASE?data=$data"
    fun editPonto(pontoId: Long) = "edit_ponto/$pontoId"
    fun editarEmprego(empregoId: Long) = "editar_emprego/$empregoId"
    fun editarFeriado(feriadoId: Long) = "editar_feriado/$feriadoId"
    fun novoFeriado(data: String? = null) =
        if (data == null) NOVO_FERIADO_BASE else "$NOVO_FERIADO_BASE?data=$data"

    fun editarAusencia(ausenciaId: Long) = "editar_ausencia/$ausenciaId"

    // Versão legacy (sem emprego)
    fun editarVersao(versaoId: Long) = "editar_versao/$versaoId"

    // Novas rotas por emprego
    fun empregoSettings(empregoId: Long) = "emprego/$empregoId/settings"
    fun empregoSettings(empregoId: Long, searchTarget: String?) =
        routeWithSearchTarget("emprego/$empregoId/settings", searchTarget)

    fun aparencia(searchTarget: String? = null) = routeWithSearchTarget(APARENCIA, searchTarget)
    fun notificacoes(searchTarget: String? = null) =
        routeWithSearchTarget(NOTIFICACOES, searchTarget)

    fun privacidade(searchTarget: String? = null) = routeWithSearchTarget(PRIVACIDADE, searchTarget)
    fun backup(searchTarget: String? = null) = routeWithSearchTarget(BACKUP, searchTarget)
    fun jornada(searchTarget: String? = null) =
        routeWithSearchTarget(CONFIGURACAO_JORNADA, searchTarget)

    private fun routeWithSearchTarget(base: String, searchTarget: String?): String =
        if (searchTarget.isNullOrBlank()) base
        else "$base?searchTarget=${Uri.encode(searchTarget)}"
    fun versoesJornada(empregoId: Long) = "emprego/$empregoId/versoes"

    fun editarVersaoEmprego(empregoId: Long, versaoId: Long) =
        "emprego/$empregoId/versoes/$versaoId"

    fun horariosVersao(empregoId: Long, versaoId: Long) =
        "emprego/$empregoId/versoes/$versaoId/horarios"

    fun compararVersoes(empregoId: Long, v1: Long, v2: Long) = "emprego/$empregoId/comparar/$v1/$v2"
    fun ajustesSaldo(empregoId: Long) = "emprego/$empregoId/ajustes"

    fun ausenciasEmprego(empregoId: Long) = "emprego/$empregoId/ausencias"
    fun feriasEmprego(empregoId: Long) = "emprego/$empregoId/ferias"
    fun cicloFerias(empregoId: Long, inicio: LocalDate) = "emprego/$empregoId/ferias/ciclo/$inicio"
    fun ajustesFerias(empregoId: Long) = "emprego/$empregoId/ferias_ajustes"
    fun iniciosCiclo(empregoId: Long) = "emprego/$empregoId/inicios_ciclo"

    fun cargosEmprego(empregoId: Long) = "emprego/$empregoId/cargos"

    fun novoCargoEmprego(empregoId: Long) = "emprego/$empregoId/cargos/novo"
    fun editarCargoEmprego(empregoId: Long, cargoId: Long) = "emprego/$empregoId/cargos/$cargoId"
    fun opcoesRegistro(empregoId: Long, searchTarget: String? = null) =
        routeWithSearchTarget("emprego/$empregoId/opcoes_registro", searchTarget)

    fun localizacaoTrabalho(empregoId: Long) = "emprego/$empregoId/localizacao_trabalho"

    fun chamadoDetail(chamadoId: Long, respostaUri: Uri? = null) =
        if (respostaUri == null) {
            "chamado_detail/$chamadoId"
        } else {
            "chamado_detail/$chamadoId?respostaUri=${Uri.encode(respostaUri.toString())}"
        }
    fun chamadoCreate(chamadoOrigemId: Long? = null) =
        if (chamadoOrigemId == null) CHAMADO_CREATE_BASE else "$CHAMADO_CREATE_BASE?chamadoOrigemId=$chamadoOrigemId"
    fun chamadosList(aguardandoValidacao: Boolean = false) =
        "$CHAMADOS_LIST?aguardandoValidacao=$aguardandoValidacao"

    /**
     * Rota da tela MeuPonto Premium / assinatura.
     */
    fun assinatura() = ASSINATURA

    fun novaAusencia(tipo: String? = null, data: String? = null): String {
        return buildString {
            append(NOVA_AUSENCIA_BASE)
            val params = mutableListOf<String>()
            tipo?.let { params.add("tipo=$it") }
            data?.let { params.add("data=$it") }
            if (params.isNotEmpty()) {
                append("?")
                append(params.joinToString("&"))
            }
        }
    }
}
