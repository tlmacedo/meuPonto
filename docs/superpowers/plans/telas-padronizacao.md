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

## Ordem das próximas telas (definida pelo dono em 2026-12-20)

Depois do PR 5 do C-92 (Ausências, Férias, Ajustes de saldo):

1. **Telas de uso diário:** Histórico (revisar), Painel de Pendências, Horas Extras, Conciliação, Editar ponto.
2. **Configurações globais:** Aparência, Notificações, Notificações do dia, Privacidade, Jornada, Global e Busca de Configurações.
3. **Idiomas pt-BR e en-US (C-88):** ~518 textos para `strings.xml`.
4. **Todas as demais telas** que ainda estiverem `Pendente` nesta tabela (nenhuma fica de fora).
5. **Boas-vindas (onboarding), por último.**

Esta tabela é o controle: ao terminar uma tela, marcar aqui no mesmo PR.

## Telas

| Tela (rota) | Arquivo | Status | PR / data |
| --- | --- | --- | --- |
| Início (HOME) | `HomeScreen` | Concluída | Redesenho da Home, PRs 1–7 (2026-12-15) |
| Configurações (SETTINGS) | `SettingsMainScreen` | Concluída | #199 (2026-12-19) |
| Histórico (HISTORY) | `HistoryScreen` | Concluída | 2026-12-20: cartões neutros e etiquetas de aviso na lista, calendário sem contornos do ciclo, resumo com setas de período, detalhe do dia no padrão; testado no aparelho |
| Busca de Configurações | `SettingsSearchUi` | Concluída | PR 7a (2026-12-24): cartões neutros por grupo, campo no padrão, ícones conferidos; falta ver no aparelho |
| Chamados: lista | `ChamadoListScreen` | Concluída | PR G2c (2026-12-25); falta ver no aparelho |
| Chamados: detalhe | `ChamadoDetailScreen` | Concluída | PR G2c (2026-12-25); falta ver no aparelho |
| Chamados: novo | `ChamadoCreateScreen` | Concluída | PR G2-visual1 (2026-12-24); falta ver no aparelho |
| Histórico de ciclos | `HistoricoCiclosScreen` | Concluída | PR 7b (2026-12-24); falta ver no aparelho |
| Editar ponto | `EditPontoScreen` | Concluída | 2026-12-20: campos padrão (Data, Hora, Observação; emprego não se altera na edição), comprovante em cartão neutro com OCR secundário e avisos em etiquetas; falta ver no aparelho |
| Ausência: nova/editar | `AusenciaFormScreen` | Concluída | PR 5a, 2026-12-24: um cartão por assunto (tipo, período, declaração, ciclo de férias, motivo e comprovante); período em um campo só no calendário padrão (início e fim marcados juntos); campos padrão de data, hora, duração, quantidade e texto; seletor neutro no lugar dos chips; "antes" da C-92 nos campos; datas empilhadas (meia largura quebrava a data a 360dp); falta ver no aparelho |
| Ausências do emprego | `AusenciasScreen` | Concluída | PR 5b (2026-12-24): um cartão por ano recolhível, ícone Phosphor por tipo, etiqueta neutra de duração; falta ver no aparelho. Calendário mantém as células do `CalendarView` compartilhado com o Histórico (decisão do dono pendente) |
| Assinatura | `AssinaturaScreen` | Concluída | PR 7b (2026-12-24); falta ver no aparelho |
| Gerenciador de Comprovantes | `ComprovantesScreen` | Concluída | PR 7b (2026-12-24); falta ver no aparelho |
| Detalhes do emprego | `EmpregoSettingsDetailScreen` | Concluída | #208, 2026-12-19: um cartão com Empresa / Ponto e jornada / Afastamentos e saldo; Editar emprego virou "Dados da empresa" |
| Gerenciar Empregos | `GerenciarEmpregosScreen` | Concluída | #207, 2026-12-19; atenção: Empregos Ativos; redesenho aprovado em 2026-12-19: sem arrastar, toque no cartão abre a edição, menu ⋮ (Usar este emprego / Editar / Arquivar), cartão neutro com borda, chip "Em uso" em Pergaminho, verde só no "Novo emprego" |
| Editar emprego | `EditarEmpregoScreen` | Concluída | #205, 2026-12-19; barra de salvar C-92 em 2026-12-19 |
| Opções de registro | `OpcoesRegistroScreen` | Concluída | #210, 2026-12-20: cartões por grupo, switches padrão, barra de salvar |
| Local de trabalho | `LocalizacaoTrabalhoScreen` | Concluída | #210, 2026-12-20: barra de salvar; o mapa demorou a carregar no teste (rede/chave, fora do PR) |
| Cargos | `CargosScreen` | Concluída | #212 mesclado (2026-12-20): cartões neutros e menu ⋮; falta teste no aparelho |
| Cargo: novo/editar | `EditarCargoScreen` | Concluída | PR 7b (2026-12-24); falta ver no aparelho |
| Versões de jornada | `VersoesJornadaScreen` | Concluída | #212 mesclado (2026-12-20); falta teste no aparelho |
| Editar versão | `EditarVersaoScreen` | Concluída | #205, 2026-12-19: durações em CampoDuracao, subitens recuados, Horas extras e noturno no padrão; barra de salvar C-92 em 2026-12-19 |
| Horários da versão | `HorariosScreen` | Concluída | #205, 2026-12-19 |
| Comparar versões | `CompararVersoesScreen` | Concluída | PR 7b (2026-12-24); falta ver no aparelho |
| Ajustes de saldo | `AjusteSaldoEmpregoScreen` | Concluída | #205, 2026-12-19 |
| Eventos de saldo (inícios de ciclo) | `IniciosCicloBancoScreen` | Concluída | #205, 2026-12-19 (o seletor de tipo segue como estava) |
| Férias | `FeriasHubScreen` | Concluída | PR 5c (2026-12-24); falta ver no aparelho |
| Ciclo de férias | `CicloFeriasScreen` | Concluída | PR 5c (2026-12-24): CampoData, CampoNumero, calendário de período padrão; falta ver no aparelho |
| Ajustes de férias | `AjustesFeriasScreen` | Concluída | PR 5c (2026-12-24): CampoSelecao, LinhaSwitch; falta ver no aparelho |
| Feriado: novo/editar | `EditarFeriadoScreen` | Concluída | #210, 2026-12-20: campos padrão e barra de salvar/criar (caminho: botão Adicionar da Home > Registrar feriado) |
| Configurações globais | `GlobalSettingsScreen` | Concluída | PR 6a (2026-12-24): tela órfã (sem rota de entrada, itens sem ação) removida, com a rota |
| Aparência | `AparenciaScreen` | Concluída | PR 6b (2026-12-24): cartão único com seções recolhíveis, seletor de tema com amostras, LinhaSwitch, CampoTexto; falta ver no aparelho |
| Notificações | `NotificacoesScreen` | Concluída | PR 6b (2026-12-24): seções recolhíveis, CampoSelecao, LinhaSwitch, aviso em warning; falta ver no aparelho |
| Notificações do dia | `NotificacoesDiaScreen` | Concluída | PR 6a (2026-12-24): cartão neutro, status só por ícone; falta ver no aparelho |
| Privacidade | `PrivacidadeScreen` | Concluída | PR 6a (2026-12-24): 3 seções recolhíveis, LinhaSwitch, CampoTexto no diálogo; falta ver no aparelho |
| Configuração de jornada | `JornadaScreen` | Concluída | PR 6a (2026-12-24): CampoDuracao no lugar dos sliders; falta ver no aparelho |
| Backup e dados | `BackupScreen` | Concluída | PR a abrir (2026-12-25): cartão do último backup, 6 seções recolhíveis, seletor neutro e menu ⋮; falta ver no aparelho |
| Importar Ponto Fácil | `ImportarPontoFacilScreen` | Concluída | PR 7c (2026-12-24); falta ver no aparelho com arquivo .xlsx real (backup antes, restaurar depois) |
| Lixeira | `LixeiraScreen` | Concluída | PR 7a (2026-12-24): dividida em 4 arquivos, cartão neutro; falta ver no aparelho |
| Auditoria | `AuditoriaScreen` | Concluída | PR 7a (2026-12-24): dividida em 5 arquivos, sem cor por tipo; falta ver no aparelho |
| Painel de Pendências | `PendenciasScreen` | Concluída | 2026-12-20: um cartão com seções recolhíveis, saúde e mês no padrão; testado no aparelho |
| Espelho de Ponto (relatórios) | `RelatoriosScreen` | Concluída | PR G4a (2026-12-24); falta ver no aparelho |
| Gráficos do Ponto | (rota GRAFICOS) | Concluída | PR G4c (2026-12-25); falta ver no aparelho; pendência: a 2× no Claro rótulos do eixo e balão se sobrepõem (canvas) |
| Horas Extras | `HorasExtrasScreen` | Concluída | 2026-12-20: seletor e cartão de resumo do Histórico, dia em cartão neutro; falta ver no aparelho |
| Como o saldo foi calculado | `ExplicacaoSaldoScreen` | Concluída | PR G4a (2026-12-24); falta ver no aparelho |
| Conciliação | `ConciliacaoScreen` | Concluída | 2026-12-20: lista com mês no padrão, dia em cartão neutro, detalhe em um cartão com seções, campos padrão (moeda, data, texto); só visual; falta ver no aparelho |
| Calculadora de Salário | `CalculadoraSalarioScreen` | Concluída | PR G4a (2026-12-24); falta ver no aparelho |
| Atualização de software | `AtualizacaoSoftwareScreen` | Concluída | PR G2-visual1 (2026-12-24); falta ver no aparelho |
| Informações do App | `SobreScreen` | Concluída | PR G4b (2026-12-24); falta ver no aparelho |
| Ajuda | `AjudaScreen` | Concluída | PR G4b (2026-12-24); falta ver no aparelho |
| Guia de recursos | `GuiaRecursosScreen` | Concluída | PR G4b (2026-12-24); falta ver no aparelho |
| Histórico de alterações | `HistoricoAlteracoesScreen` | Concluída | PR G4b (2026-12-24); falta ver no aparelho |
| Boas-vindas (onboarding) | `OnboardingScreen` | Pendente | |
| Placeholders (AJUSTES_BANCO_HORAS, HORARIOS_TRABALHO, MARCADORES) | `PlaceholderScreen` | Concluída | Removida (2026-12-25): nenhuma tela navegava para as três rotas |

### Modais e diálogos (mesmo roteiro)

| Modal | Arquivo | Status | PR / data |
| --- | --- | --- | --- |
| Registrar ponto | modal | Concluída | 2026-12-20: cartão Comprovante, NSR e Observação em campos padrão, cartões neutros; falta ver no aparelho |
| Adicionar Comprovante (câmera/galeria) | folha | Concluída | 2026-12-20: folha com só Escanear documento e Galeria; falta ver no aparelho |
| Avisos de registro | `AvisoRegistroDialog` | Concluída | Conferido em 2026-12-25 contra o padrão atual (28dp, ícone do catálogo, um só botão cheio, fonte 2.0×): sem mudança de código; falta ver no aparelho |
| Trocar emprego ativo | folha | Concluída | 2026-12-20: lista em cartão neutro, "Ativo" em pílula, Gerenciar empregos secundário; falta ver no aparelho |
| Lote de pendências | folha | Concluída | 2026-12-20: período em campo padrão, modos em seletor, Resolver dias único verde; falta ver no aparelho |
| Widget da tela inicial | widget (8 tipos) | Concluída (falta ver no aparelho) | 2026-12-20: paleta Escuro 1 por padrão (claro/AMOLED na mesma lógica); cor personalizável e degradê salvo preservados; APK debug instalado, aparelho travado: conferir contraste dos 8 widgets nos 3 temas |
