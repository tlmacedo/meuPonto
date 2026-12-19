# Controle de padronização das telas (C-80)

Fonte única para saber **qual tela já passou pelo padrão visual, qual está em andamento e qual falta**. Nenhuma
tela é refeita nem fica de fora: antes de começar uma tela, conferir aqui; ao terminar, marcar aqui no mesmo PR.

## Como cada tela passa pelo padrão (o mesmo roteiro para todas)

1. **Inventário:** campos, ações e textos da tela; marcar o que se repete em outra tela (mesma função ou requisito
   em dois lugares) e onde deve ficar. Remoções e mudanças de lugar vão ao dono como pergunta.
2. **Mockup** (skill de design), no Escuro 1 e no Claro, a 360dp e com fonte 2.0×; aprovação do dono.
3. **Implementação** só com os componentes padrão abaixo (nada de componente próprio quando existe o padrão).
4. Testes de tela (Roborazzi), suíte completa, revisão, PR.
5. Teste no aparelho com backup e restauração; antes e depois ao dono.
6. Marcar aqui: status `Concluída`, PR e data.

Status: `Pendente` → `Em andamento` → `Concluída`. `Revisar` = feita antes do padrão atual (Escuro 1, dez/2026);
passa de novo pelo roteiro, só no que divergir.

## Componentes padrão (usar em todas as telas)

| Componente | Regra | Estado |
| --- | --- | --- |
| Ícones | Catálogo `IconesApp`, conjunto **Phosphor** (escolhido em 2026-12-19); um ícone por conceito; 22dp em listas, 26dp em atalhos; cor por `acentoSecundario()` | Criado; aplicado em Configurações (C-86) |
| Campos (família) | **Um componente por tipo:** texto, número (só dígitos), moeda (digita só números; separadores e casas decimais conforme o idioma), hora, duração, data, período e seleção. Campo que abre algo é clicável em toda a área, inclusive o rótulo; o calendário é o mesmo em todo o app | Criado em `presentation/components/campos/` (C-87): `CampoTexto`, `CampoNumero`, `CampoMoeda`, `CampoPercentual`, `CampoHora`, `CampoDuracao`, `CampoData`, `CampoPeriodo`, `CampoSelecao` e `CalendarioPadrao`; aplicado em Cargo. Migrar o resto no C-80 |
| Lista em seções | Um só cartão, seções recolhíveis, linhas finas, resumo na seção fechada | Feito em Configurações (#199) |
| Subitens | Recuados sob o item pai (o ícone do subitem alinha com o texto do pai) | Feito em Configurações (#199, C-85) |
| Textos | Em `strings.xml` (pt-BR e en-US), nunca escritos direto na tela | A criar (C-88) |

## Telas

| Tela (rota) | Arquivo | Status | PR / data |
| --- | --- | --- | --- |
| Início (HOME) | `HomeScreen` | Concluída | Redesenho da Home, PRs 1–7 (2026-12-15) |
| Configurações (SETTINGS) | `SettingsMainScreen` | Concluída | #199 (2026-12-19) |
| Histórico (HISTORY) | `HistoryScreen` | Revisar | Onda visual do Histórico (2026-11-15) |
| Busca de Configurações | `SettingsSearchUi` | Pendente | ainda com os ícones antigos (`SettingsSearchIndex*`): trocar pelo `IconesApp` nesta vez |
| Chamados: lista | `ChamadoListScreen` | Pendente | |
| Chamados: detalhe | `ChamadoDetailScreen` | Pendente | |
| Chamados: novo | `ChamadoCreateScreen` | Pendente | |
| Histórico de ciclos | `HistoricoCiclosScreen` | Pendente | |
| Editar ponto | `EditPontoScreen` | Pendente | sem caminho na interface hoje (ver plano de correções) |
| Ausência: nova/editar | `AusenciaFormScreen` | Pendente | |
| Ausências do emprego | `AusenciasScreen` | Pendente | |
| Assinatura | `AssinaturaScreen` | Pendente | |
| Gerenciador de Comprovantes | `ComprovantesScreen` | Pendente | |
| Detalhes do emprego | `EmpregoSettingsDetailScreen` | Pendente | atenção: Empregos Ativos |
| Gerenciar Empregos | `GerenciarEmpregosScreen` | Pendente | atenção: Empregos Ativos |
| Editar emprego | `EditarEmpregoScreen` | Pendente | campos trocados pela família padrão (C-87, lote 1) |
| Opções de registro | `OpcoesRegistroScreen` | Pendente | |
| Local de trabalho | `LocalizacaoTrabalhoScreen` | Pendente | |
| Cargos | `CargosScreen` | Pendente | |
| Cargo: novo/editar | `EditarCargoScreen` | Pendente | campos já trocados pela família padrão (C-87); falta o roteiro completo (título "Reajustes e Premiações" quebra mal a 2.0×) |
| Versões de jornada | `VersoesJornadaScreen` | Pendente | |
| Editar versão | `EditarVersaoScreen` | Pendente | campos trocados pela família padrão (C-87, lote 1); sliders de duração e Dia do Mês RH seguem (CampoDuracao/CampoNumero não têm mín/máx) |
| Horários da versão | `HorariosScreen` | Pendente | campos trocados pela família padrão (C-87, lote 1) |
| Comparar versões | `CompararVersoesScreen` | Pendente | |
| Ajustes de saldo | `AjusteSaldoEmpregoScreen` | Pendente | campos trocados pela família padrão (C-87, lote 1) |
| Eventos de saldo (inícios de ciclo) | `IniciosCicloBancoScreen` | Pendente | campos trocados pela família padrão (C-87, lote 1); o seletor de tipo segue como estava |
| Férias | `FeriasHubScreen` | Pendente | |
| Ciclo de férias | `CicloFeriasScreen` | Pendente | |
| Ajustes de férias | `AjustesFeriasScreen` | Pendente | |
| Feriado: novo/editar | `EditarFeriadoScreen` | Pendente | |
| Configurações globais | `GlobalSettingsScreen` | Pendente | |
| Aparência | `AparenciaScreen` | Pendente | |
| Notificações | `NotificacoesScreen` | Pendente | |
| Notificações do dia | `NotificacoesDiaScreen` | Pendente | |
| Privacidade | `PrivacidadeScreen` | Pendente | |
| Configuração de jornada | `JornadaScreen` | Pendente | |
| Backup e dados | `BackupScreen` | Pendente | arquivo de ~3.250 linhas |
| Importar Ponto Fácil | `ImportarPontoFacilScreen` | Pendente | |
| Lixeira | `LixeiraScreen` | Pendente | |
| Auditoria | `AuditoriaScreen` | Pendente | |
| Painel de Pendências | `PendenciasScreen` | Pendente | |
| Espelho de Ponto (relatórios) | `RelatoriosScreen` | Pendente | |
| Gráficos do Ponto | (rota GRAFICOS) | Pendente | |
| Horas Extras | `HorasExtrasScreen` | Pendente | |
| Como o saldo foi calculado | `ExplicacaoSaldoScreen` | Pendente | |
| Conciliação | `ConciliacaoScreen` | Pendente | |
| Calculadora de Salário | `CalculadoraSalarioScreen` | Pendente | |
| Atualização de software | `AtualizacaoSoftwareScreen` | Pendente | |
| Informações do App | `SobreScreen` | Pendente | |
| Ajuda | `AjudaScreen` | Pendente | |
| Guia de recursos | `GuiaRecursosScreen` | Pendente | |
| Histórico de alterações | `HistoricoAlteracoesScreen` | Pendente | |
| Boas-vindas (onboarding) | `OnboardingScreen` | Pendente | |
| Placeholders (AJUSTES_BANCO_HORAS, HORARIOS_TRABALHO, MARCADORES) | `PlaceholderScreen` | Pendente | decidir: remover ou implementar |

### Modais e diálogos (mesmo roteiro)

| Modal | Arquivo | Status | PR / data |
| --- | --- | --- | --- |
| Registrar ponto | `RegistrarPontoModal` (Home) | Concluída | Redesenho da Home |
| Adicionar Comprovante (câmera/galeria) | `FotoSourceDialog` | Pendente | C-82: 3 botões → 2 |
| Avisos de registro | `AvisoRegistroDialog` | Revisar | |
| Trocar emprego ativo | `TrocarEmpregoBottomSheet` | Pendente | |
| Lote de pendências | `LoteBottomSheet` | Pendente | |
| Widget da tela inicial | `presentation/widget` | Pendente | ainda usa as cores antigas |
