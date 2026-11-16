// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/settings/sobre/HistoricoAlteracoesData.kt
package br.com.tlmacedo.meuponto.presentation.screen.settings.sobre

import br.com.tlmacedo.meuponto.presentation.screen.settings.sobre.HistoricoAlteracoesData.versoes


/**
 * Uma nota de uma versão no Histórico de alterações.
 *
 * @param guiaRecursoId quando informado, a nota vira um item clicável que abre direto o
 *   [GuiaRecurso] correspondente (por [GuiaRecurso.id]) em vez de só texto — usar quando a
 *   funcionalidade descrita tiver um guia visual disponível.
 */
data class NotaVersao(
    val texto: String,
    val guiaRecursoId: String? = null
)

/**
 * Uma versão publicada do app e suas notas de lançamento.
 */
data class VersaoHistorico(
    val versionName: String,
    val data: String,
    val notas: List<NotaVersao>
)

/**
 * Fonte de dados do histórico de alterações exibido em [HistoricoAlteracoesScreen].
 *
 * Lista mantida manualmente: a cada nova versão publicada, adicione uma nova entrada no topo
 * de [versoes] com as notas reais daquela versão. As notas são curadas a partir do `git log`
 * de cada release (só itens relevantes para o usuário final — não é um espelho de commits),
 * não geradas automaticamente. Se a funcionalidade tiver um guia em [GuiaRecursosData], marque
 * a nota com o [NotaVersao.guiaRecursoId] correspondente.
 */
object HistoricoAlteracoesData {
    val versoes: List<VersaoHistorico> = listOf(
        VersaoHistorico(
            versionName = "1.2.40",
            data = "15/11/2026",
            notas = listOf(
                NotaVersao(
                    "Novo: compartilhe os horários ou o resumo do dia (trabalhado, saldo do dia " +
                            "e banco de horas) pelo WhatsApp, Teams ou outro app, com a opção de " +
                            "anexar o comprovante."
                ),
                NotaVersao(
                    "Novo: Histórico e Calendário agora são uma tela só, com calendário contínuo, " +
                            "lista alternativa, célula do dia com banco e cores por categoria, " +
                            "painel do dia com ações e marcação do início e do fim do período."
                ),
                NotaVersao(
                    "Novo: Férias com ciclos, saldo, venda de dias, faltas do período aquisitivo, " +
                            "descanso de cada férias e janela de documentos (com visualizador de PDF)."
                ),
                NotaVersao(
                    "Novo: dias úteis sem registro viram pendência, que você pode justificar ou " +
                            "desfazer em lote. Eles não geram saldo negativo."
                ),
                NotaVersao(
                    "Novo: Horas Extras abre no mês do RH, com atalhos de período e botões " +
                            "para o período anterior e o próximo."
                ),
                NotaVersao(
                    "Novo: cargos com reajuste, ajuste, premiação e dissídio por percentual, " +
                            "mostrando o salário vigente em cada data."
                ),
                NotaVersao(
                    "Melhoria: o logo e o nome do emprego atual aparecem na barra superior " +
                            "das telas."
                ),
                NotaVersao(
                    "Melhoria: o backup automático só roda quando algo mudou, e os lembretes " +
                            "do início do dia respeitam o intervalo mínimo entre jornadas."
                ),
                NotaVersao(
                    "Correção: turno que cruza a meia-noite agora é somado corretamente no " +
                            "Trabalhado da Home, no widget e no relógio.",
                    guiaRecursoId = "wearos_registro_ponto"
                ),
                NotaVersao(
                    "Correção: o contador do intervalo aparece também no 2º e no 3º intervalo, " +
                            "e o app volta ao dia atual ao ser reaberto."
                ),
                NotaVersao(
                    "Correção: o saldo do ciclo atual passa a ser igual ao Banco da Home."
                )
            )
        ),
        VersaoHistorico(
            versionName = "1.2.38",
            data = "11/10/2026",
            notas = listOf(
                NotaVersao(
                    "Novo: escolha o estilo das mensagens de notificação (sérias, misturar ou " +
                            "engraçadas) em Configurações → Notificações. Avisos importantes continuam sempre sérios."
                ),
                NotaVersao(
                    "Melhoria: todas as mensagens das notificações foram reescritas. As sérias " +
                            "ficaram mais diretas, e as engraçadas ganharam um toque de sarcasmo."
                ),
                NotaVersao(
                    "Melhoria: as mensagens das notificações agora podem ser atualizadas sem " +
                            "precisar baixar uma nova versão do app."
                )
            )
        ),
        VersaoHistorico(
            versionName = "1.2.35",
            data = "25/08/2026",
            notas = listOf(
                NotaVersao(
                    "Correção: cartões de intervalo não quebram mais o layout nem cortam " +
                            "texto em telas estreitas (como capas de dobráveis)."
                )
            )
        ),
        VersaoHistorico(
            versionName = "1.2.34",
            data = "23/08/2026",
            notas = listOf(
                NotaVersao(
                    "Novo: recursos Premium liberados gratuitamente para todos os usuários " +
                            "durante toda a série 1.2.x."
                ),
                NotaVersao("Melhoria: ajustes de fonte e espaçamento nos widgets, evitando textos sobrepostos ou cortados.")
            )
        ),
        VersaoHistorico(
            versionName = "1.2.33",
            data = "23/08/2026",
            notas = listOf(
                NotaVersao(
                    texto = "Novo: registro rápido pelo widget da tela inicial — marque o " +
                            "ponto instantaneamente sem abrir o app, com confirmação na " +
                            "primeira vez quando seu emprego exige foto ou NSR.",
                    guiaRecursoId = "widget_registro_rapido"
                ),
                NotaVersao(
                    texto = "Novo: suporte a Wear OS — registre o ponto e acompanhe horas " +
                            "trabalhadas, saldo do dia e banco de horas direto do relógio.",
                    guiaRecursoId = "wearos_registro_ponto"
                ),
                NotaVersao(
                    "Melhoria: configuração inicial agora permite copiar os horários de um dia " +
                            "da semana para os demais dias."
                ),
                NotaVersao(
                    "Melhoria: telas de configuração inicial e de horários mais resistentes a " +
                            "fontes e zoom grandes, sem textos cortados ou sobrepostos."
                ),
                NotaVersao("Correção: espaçamento do card de data na tela inicial ajustado.")
            )
        ),
        VersaoHistorico(
            versionName = "1.2.32",
            data = "18/08/2026",
            notas = listOf(
                NotaVersao("Novo: tela de Histórico de alterações, com as novidades de cada versão."),
                NotaVersao(
                    "Novo: Guia de Recursos na Ajuda, com exemplos visuais reais de como usar " +
                            "cada funcionalidade do app."
                ),
                NotaVersao("Melhoria: menu Ajuda agora acessível direto pela seção Sobre das configurações."),
                NotaVersao(
                    "Melhoria: espaçamento da tela inicial mais compacto, aproximando a TopBar do " +
                            "card de datas e padronizando os cards da home."
                )
            )
        ),
        VersaoHistorico(
            versionName = "1.2.31",
            data = "17/08/2026",
            notas = listOf(
                NotaVersao(
                    "Novo: resumo do dia na tela inicial pode ser exibido em três estilos — " +
                            "expandido, compacto ou minimizado."
                ),
                NotaVersao(
                    "Melhoria: busca das configurações mais abrangente, e justificativa " +
                            "obrigatória ao registrar débito de saldo."
                ),
                NotaVersao(
                    "Correção: porcentagem de progresso do widget não arredonda mais para " +
                            "100% antes da jornada terminar."
                ),
                NotaVersao("Correção: diversos ajustes de estabilidade e confiabilidade.")
            )
        ),
        VersaoHistorico(
            versionName = "1.2.30",
            data = "12/08/2026",
            notas = listOf(
                NotaVersao(
                    texto = "Novo: opção para escolher como os turnos são exibidos na tela " +
                            "inicial — linha do tempo ou blocos (Configurações > Aparência).",
                    guiaRecursoId = "aparencia_turnos"
                ),
                NotaVersao(
                    "Novo: navegue entre os dias na tela inicial arrastando a tela (swipe), " +
                            "sem precisar tocar nas setas."
                ),
                NotaVersao("Novo: tipo de ausência \"Treinamento\", que não afeta o banco de horas."),
                NotaVersao(
                    "Novo: compartilhamento de comprovantes com metadados de localização/data " +
                            "e dados da empresa."
                ),
                NotaVersao(
                    "Melhoria: motor de cálculo do banco de horas unificado, com melhor " +
                            "detalhamento do histórico de ciclos."
                ),
                NotaVersao(
                    "Melhoria: busca da tela inicial aprimorada, com destaque dos resultados " +
                            "e ajuste manual de saldo."
                ),
                NotaVersao("Correção: ausências com tempo de abono zerado agora podem ser registradas.")
            )
        ),
        VersaoHistorico(
            versionName = "1.2.29",
            data = "26/07/2026",
            notas = listOf(
                NotaVersao(
                    "Novo: backup na nuvem com login mais seguro (PKCE) e sincronização mais " +
                            "confiável no Google Drive."
                ),
                NotaVersao(
                    "Novo: controle de excedente de jornada com flexibilização de tolerância " +
                            "nas configurações de banco de horas."
                ),
                NotaVersao(
                    "Melhoria: exportação de relatórios com mais compatibilidade com Excel e " +
                            "mais detalhes no CSV."
                ),
                NotaVersao("Melhoria: configuração de localização de trabalho e geofencing com interface mais clara."),
                NotaVersao("Melhoria: chamados de suporte agora exibem métricas de andamento e SLA."),
                NotaVersao("Correção: sessão de backup na nuvem não é mais reaproveitada indevidamente após logout.")
            )
        ),
        VersaoHistorico(
            versionName = "1.2.28",
            data = "22/07/2026",
            notas = listOf(
                NotaVersao("Novo: opção de ajustar manualmente o tamanho da fonte dos widgets."),
                NotaVersao(
                    "Novo: widgets podem ser reconfigurados e personalizados diretamente pela " +
                            "tela de configurações."
                ),
                NotaVersao(
                    "Melhoria: card de férias na tela inicial ganhou ações rápidas e rótulos " +
                            "mais claros para ausências."
                )
            )
        ),
        VersaoHistorico(
            versionName = "1.2.27",
            data = "21/07/2026",
            notas = listOf(
                NotaVersao(
                    "Novo: contagem regressiva para o início das férias, disponível também no " +
                            "widget da tela inicial."
                ),
                NotaVersao(
                    "Novo: layout \"Premium\" para o widget de resumo do dia, com suporte a " +
                            "logo da empresa."
                ),
                NotaVersao("Melhoria: widgets redesenhados para melhor legibilidade e suporte a redimensionamento."),
                NotaVersao("Melhoria: feriados recorrentes não incluem mais \"dias de ponte\" automaticamente."),
                NotaVersao("Correção: tela de Pendências protegida contra falhas de inicialização.")
            )
        ),
        VersaoHistorico(
            versionName = "1.2.26",
            data = "19/07/2026",
            notas = listOf(
                NotaVersao(
                    "Melhoria: acompanhamento de chamados de suporte atualiza automaticamente " +
                            "enquanto houver um chamado em aberto."
                ),
                NotaVersao("Correção: vínculo de chamados de suporte mais confiável entre o app e o servidor.")
            )
        )
    )
}
