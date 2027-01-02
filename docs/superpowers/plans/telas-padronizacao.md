# Controle de padronização das telas (C-80)

Fonte única para saber **qual tela já passou pelo padrão visual, qual está em andamento e qual falta**. Nenhuma
tela é refeita nem fica de fora: antes de começar uma tela, conferir aqui; ao terminar, marcar aqui no mesmo PR.

## Conferência no código em 2027-01-01

Conferido na master `be10fba2`, só por leitura de trechos e busca de sinais (nada em execução): **nem tudo está no
padrão**. O onboarding não foi feito, várias superfícies nunca entraram neste controle e parte das `Concluída` tem
sobras (agora `Revisar`, marca que passa a cobrir também sobra achada na conferência). A partir daqui, `Concluída` só
vale sem nenhuma anotação `Sobras (data):` na coluna final. Caminhos curtos abaixo partem de
`app/src/main/java/br/com/tlmacedo/meuponto/presentation/`.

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

## Ordem das próximas telas (decisão do dono em 2027-01-01)

As tabelas abaixo são o controle: ao terminar uma tela, marcar aqui no mesmo PR.

A frente das telas segue **em paralelo com a C-122**. Ordem:

1. **Uso diário:** modal Editar ponto, seletor de hora e duração, localização do ponto, comprovante; depois as sobras de
   Início e Histórico.
2. **Demais sobras e diálogos.**
3. **Widgets** (configuração e prévias) e **câmera**.
4. **Boas-vindas (onboarding), por último.**

### Ordem anterior (2026-12-20), histórico: cumprida só até onde foi

Itens 1, 2 e 4: as telas têm PR ou data na tabela, e parte voltou a `Revisar`. Item 3 (C-88): textos de domínio e
dados concluídos (`docs/PLANEJAMENTO.md` 0.4); restam 449 textos fixos nas telas e não existe `values-en`. A ordem de
2027-01-01 não dá posição à C-88. Item 5 (onboarding): não feito.

Depois do PR 5 do C-92 (Ausências, Férias, Ajustes de saldo):

1. **Telas de uso diário:** Histórico (revisar), Painel de Pendências, Horas Extras, Conciliação, Editar ponto.
2. **Configurações globais:** Aparência, Notificações, Notificações do dia, Privacidade, Jornada, Global e Busca de Configurações.
3. **Idiomas pt-BR e en-US (C-88):** ~518 textos para `strings.xml`.
4. **Todas as demais telas** que ainda estiverem `Pendente` nesta tabela (nenhuma fica de fora).
5. **Boas-vindas (onboarding), por último.**

## Telas

| Tela (rota) | Arquivo | Status | PR / data e sobras |
| --- | --- | --- | --- |
| Início (HOME) | `HomeScreen` | Revisar | Redesenho da Home, PRs 1–7 (2026-12-15) **Sobras (2027-01-01):** `ThemedDatePickerDialog`, seletor de data antigo (`screen/home/HomeDialogs.kt:54`); emoji como ícone (`screen/home/HomeEventosSaldo.kt:318`, `screen/home/search/DiaSearchIndex.kt:298`); cartão colorido por tipo, 12 cores, e `AlertDialog` cru (`components/AusenciaBanner.kt:114-115, 397, 964-978`); `components/CicloBanner.kt:89, 176`; `components/FeriadoBanner.kt:72`; `DialogoObservacao` cru (`components/LinhaDoTempo.kt:381`); `BasicTextField` (`screen/home/HomeBuscaDia.kt:176`). |
| Configurações (SETTINGS) | `SettingsMainScreen` | Concluída | #199 (2026-12-19) |
| Histórico (HISTORY) | `HistoryScreen` | Revisar | 2026-12-20: cartões neutros e etiquetas de aviso na lista, calendário sem contornos do ciclo, resumo com setas de período, detalhe do dia no padrão; testado no aparelho **Sobras (2027-01-01):** emoji em `screen/history/HistoryFiltros.kt:190-302`, `HistoryDialogs.kt:65-149`, `HistoryDiaSecoes.kt:100, 129-135`, `HistoryDiaDetalhes.kt:82`; cores por tipo em `HistoryDialogs`, `HistoryDiaSecoes`, `HistoryResumoPeriodo`; `Switch` cru (`HistoryFeriados.kt:118`); `ModalBottomSheet` cru (`HistoryLegendaSheet.kt:32`); cartão de feriado usado aqui (`HistoryFeriados.kt:216`): `screen/settings/feriados/components/FeriadoCard.kt` com `Card` próprio (78), emoji (102), `Switch` (181) e 5 cores. |
| Busca de Configurações | `SettingsSearchUi` | Revisar | PR 7a (2026-12-24): cartões neutros por grupo, campo no padrão, ícones conferidos; falta ver no aparelho **Sobras (2027-01-01):** `BasicTextField` próprio (`screen/settings/main/components/SettingsSearchTopBar.kt:97`). |
| Chamados: lista | `ChamadoListScreen` | Revisar | PR G2c (2026-12-25); falta ver no aparelho **Sobras (2027-01-01):** `AlertDialog` cru (`screen/chamado/list/ChamadoListScreen.kt:72`); busca própria (`screen/chamado/list/ChamadoListBusca.kt:90`). |
| Chamados: detalhe | `ChamadoDetailScreen` | Concluída | PR G2c (2026-12-25); falta ver no aparelho |
| Chamados: novo | `ChamadoCreateScreen` | Concluída | PR G2-visual1 (2026-12-24); falta ver no aparelho |
| Histórico de ciclos | `HistoricoCiclosScreen` | Revisar | PR 7b (2026-12-24); falta ver no aparelho **Sobras (2027-01-01):** cópia local do `CartaoNeutro` (`screen/historicociclos/HistoricoCiclosScreen.kt:136`). |
| Editar ponto | `EditPontoScreen` | Revisar | 2026-12-20: campos padrão (Data, Hora, Observação; emprego não se altera na edição), comprovante em cartão neutro com OCR secundário e avisos em etiquetas; falta ver no aparelho **Sobras (2027-01-01):** **sem caminho na interface**: `HomeAction.EditarPonto` nunca é disparada e `navegarParaEdicao` (`screen/home/HomeEmpregosENavegacao.kt:99`) não tem chamador. A edição real é o modal `EdicaoPontoModal` (ver Modais e diálogos). **2027-01-02:** reconferido, continua inalcançável; a parte da C-149 nesta tela fica coberta só por teste JVM e não entra na pendência de aparelho. Remover a tela ou religar a navegação: C-153. |
| Ausência: nova/editar | `AusenciaFormScreen` | Revisar | PR 5a, 2026-12-24: um cartão por assunto (tipo, período, declaração, ciclo de férias, motivo e comprovante); período em um campo só no calendário padrão (início e fim marcados juntos); campos padrão de data, hora, duração, quantidade e texto; seletor neutro no lugar dos chips; "antes" da C-92 nos campos; datas empilhadas (meia largura quebrava a data a 360dp); falta ver no aparelho **Sobras (2027-01-01):** emoji (`screen/ausencias/components/TipoAusenciaSelector.kt:196`); usa o `AusenciaBanner` (`screen/ausencias/form/AusenciaFormSecoes.kt:80`), com as sobras listadas em Início. |
| Ausências do emprego | `AusenciasScreen` | Revisar | PR 5b (2026-12-24): um cartão por ano recolhível, ícone Phosphor por tipo, etiqueta neutra de duração; falta ver no aparelho. Calendário mantém as células do `CalendarView` compartilhado com o Histórico (decisão do dono pendente) **Sobras (2027-01-01):** emoji no filtro (`screen/ausencias/components/AusenciaFilterBottomSheet.kt:77`). |
| Assinatura | `AssinaturaScreen` | Revisar | PR 7b (2026-12-24); falta ver no aparelho **Sobras (2027-01-01):** cópia local do `CartaoNeutro` (`screen/assinatura/AssinaturaCorpo.kt:37`). |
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
| Horários da versão | `HorariosScreen` | Revisar | #205, 2026-12-19 **Sobras (2027-01-01):** `Dialog` cru (`screen/settings/horarios/HorariosDialogs.kt:88`); cartões próprios (`HorariosScreen.kt:200, 252`); `Switch` cru (`HorariosScreen.kt:298`). |
| Comparar versões | `CompararVersoesScreen` | Revisar | PR 7b (2026-12-24); falta ver no aparelho **Sobras (2027-01-01):** cópia local do `CartaoNeutro` (`screen/settings/versoes/comparar/CompararVersoesComponentes.kt:91`). |
| Ajustes de saldo | `AjusteSaldoEmpregoScreen` | Revisar | #205, 2026-12-19 **Sobras (2027-01-01):** `FilterChip` (`screen/settings/empregos/ajustes/AjusteSaldoEmpregoScreen.kt:267, 273`); emoji (297, 299). |
| Eventos de saldo (inícios de ciclo) | `IniciosCicloBancoScreen` | Revisar | #205, 2026-12-19 (o seletor de tipo segue como estava) **Sobras (2027-01-01):** `screen/settings/empregos/ciclos/NovoEventoSaldoDialog.kt` com `FilterChip` e emoji (o `AlertDialog` cru saiu na C-155, 2027-01-02: janela padrão, corpo rola); cartão próprio (`IniciosCicloBancoScreen.kt:180`). |
| Férias | `FeriasHubScreen` | Concluída | PR 5c (2026-12-24); falta ver no aparelho |
| Ciclo de férias | `CicloFeriasScreen` | Concluída | PR 5c (2026-12-24): CampoData, CampoNumero, calendário de período padrão; falta ver no aparelho |
| Ajustes de férias | `AjustesFeriasScreen` | Revisar | PR 5c (2026-12-24): CampoSelecao, LinhaSwitch; falta ver no aparelho **Sobras (2027-01-01):** cópia local do `CartaoNeutro` (`screen/ferias/ajustes/AjustesFeriasScreen.kt:200`). |
| Feriado: novo/editar | `EditarFeriadoScreen` | Revisar | #210, 2026-12-20: campos padrão e barra de salvar/criar (caminho: botão Adicionar da Home > Registrar feriado) **Sobras (2027-01-01):** emoji (`screen/settings/feriados/editar/EditarFeriadoScreen.kt:273, 275`; `screen/settings/feriados/components/EmpregoSelectorDialog.kt:54`; `ImportarFeriadosDialog.kt:90, 103`, este aberto pelo Histórico). |
| Configurações globais | `GlobalSettingsScreen` | Concluída | PR 6a (2026-12-24): tela órfã (sem rota de entrada, itens sem ação) removida, com a rota |
| Aparência | `AparenciaScreen` | Concluída | PR 6b (2026-12-24): cartão único com seções recolhíveis, seletor de tema com amostras, LinhaSwitch, CampoTexto; falta ver no aparelho |
| Notificações | `NotificacoesScreen` | Concluída | PR 6b (2026-12-24): seções recolhíveis, CampoSelecao, LinhaSwitch, aviso em warning; falta ver no aparelho |
| Notificações do dia | `NotificacoesDiaScreen` | Revisar | PR 6a (2026-12-24): cartão neutro, status só por ícone; falta ver no aparelho **Sobras (2027-01-01):** cópia local do `CartaoNeutro` (`screen/notificacoes/NotificacoesDiaScreen.kt:134`). |
| Privacidade | `PrivacidadeScreen` | Revisar | PR 6a (2026-12-24): 3 seções recolhíveis, LinhaSwitch, CampoTexto no diálogo; falta ver no aparelho **Sobras (2027-01-01):** cópia local do `CartaoNeutro` (`screen/settings/design/PrivacidadeSecoes.kt:33`). |
| Configuração de jornada | `JornadaScreen` | Concluída | PR 6a (2026-12-24): CampoDuracao no lugar dos sliders; falta ver no aparelho |
| Backup e dados | `BackupScreen` | Concluída | #251 (2026-12-25): cartão do último backup, 6 seções recolhíveis, seletor neutro e menu ⋮; falta ver no aparelho |
| Importar Ponto Fácil | `ImportarPontoFacilScreen` | Revisar | PR 7c (2026-12-24); falta ver no aparelho com arquivo .xlsx real (backup antes, restaurar depois) **Sobras (2027-01-01):** cópia local do `CartaoNeutro` (`screen/settings/backup/importacao/ImportarRevisao.kt:175`). |
| Lixeira | `LixeiraScreen` | Concluída | PR 7a (2026-12-24): dividida em 4 arquivos, cartão neutro; falta ver no aparelho |
| Auditoria | `AuditoriaScreen` | Revisar | PR 7a (2026-12-24): dividida em 5 arquivos, sem cor por tipo; falta ver no aparelho **Sobras (2027-01-01):** chips com texto fixo (`screen/auditoria/AuditoriaFiltros.kt:31, 82-84`). |
| Painel de Pendências | `PendenciasScreen` | Concluída | 2026-12-20: um cartão com seções recolhíveis, saúde e mês no padrão; testado no aparelho |
| Espelho de Ponto (relatórios) | `RelatoriosScreen` | Concluída | PR G4a (2026-12-24); falta ver no aparelho |
| Gráficos do Ponto | (rota GRAFICOS) | Concluída | PR G4c (2026-12-25); falta ver no aparelho; pendência: a 2× no Claro rótulos do eixo e balão se sobrepõem (canvas) |
| Horas Extras | `HorasExtrasScreen` | Concluída | 2026-12-20: seletor e cartão de resumo do Histórico, dia em cartão neutro; falta ver no aparelho |
| Como o saldo foi calculado | `ExplicacaoSaldoScreen` | Concluída | PR G4a (2026-12-24); falta ver no aparelho |
| Conciliação | `ConciliacaoScreen` | Revisar | 2026-12-20: lista com mês no padrão, dia em cartão neutro, detalhe em um cartão com seções, campos padrão (moeda, data, texto); só visual; falta ver no aparelho **Sobras (2027-01-01):** `AlertDialog` cru (`screen/conciliacao/ConciliacaoPrevia.kt:168`); `Card` direto (`screen/conciliacao/ConciliacaoFormularios.kt:94, 188`). |
| Calculadora de Salário | `CalculadoraSalarioScreen` | Concluída | PR G4a (2026-12-24); falta ver no aparelho |
| Atualização de software | `AtualizacaoSoftwareScreen` | Concluída | PR G2-visual1 (2026-12-24); falta ver no aparelho |
| Informações do App | `SobreScreen` | Concluída | PR G4b (2026-12-24); falta ver no aparelho |
| Ajuda | `AjudaScreen` | Concluída | PR G4b (2026-12-24); falta ver no aparelho |
| Guia de recursos | `GuiaRecursosScreen` | Concluída | PR G4b (2026-12-24); falta ver no aparelho |
| Histórico de alterações | `HistoricoAlteracoesScreen` | Concluída | PR G4b (2026-12-24); falta ver no aparelho |
| Boas-vindas (onboarding) | `OnboardingScreen` | Pendente | Conferência de 2027-01-01 (`screen/onboarding/OnboardingScreen.kt`, 2.900 linhas): 0 `stringResource`, 246 textos fixos (+34 no ViewModel); 7 `OutlinedTextField` (1047–1393); 5 `OutlinedDatePicker` (1159, 1165, 1412, 1418, 2115); `Switch` (1755, 2812, 2821); `Checkbox` (1822, 2630); `RadioButton` (2512, 2867); `FilterChip` (2047, 2190, 2195); sliders; `Dialog` cru (1475); 19 cores/raios fixos; cartões próprios. |
| Placeholders (AJUSTES_BANCO_HORAS, HORARIOS_TRABALHO, MARCADORES) | `PlaceholderScreen` | Concluída | Removida (2026-12-25): nenhuma tela navegava para as três rotas |

### Modais e diálogos (mesmo roteiro)

| Modal | Arquivo | Status | PR / data e sobras |
| --- | --- | --- | --- |
| Registrar ponto | modal | Concluída | 2026-12-20: cartão Comprovante, NSR e Observação em campos padrão, cartões neutros; falta ver no aparelho |
| Adicionar Comprovante (câmera/galeria) | folha | Concluída | 2026-12-20: folha com só Escanear documento e Galeria; falta ver no aparelho |
| Avisos de registro | `AvisoRegistroDialog` | Concluída | Conferido em 2026-12-25 contra o padrão atual (28dp, ícone do catálogo, um só botão cheio, fonte 2.0×): sem mudança de código; falta ver no aparelho |
| Trocar emprego ativo | folha | Concluída | 2026-12-20: lista em cartão neutro, "Ativo" em pílula, Gerenciar empregos secundário; falta ver no aparelho |
| Lote de pendências | folha | Concluída | 2026-12-20: período em campo padrão, modos em seletor, Resolver dias único verde; falta ver no aparelho |
| Widget da tela inicial | widget (8 tipos) | Revisar (falta ver no aparelho) | 2026-12-20: paleta Escuro 1 por padrão (claro/AMOLED na mesma lógica); cor personalizável e degradê salvo preservados; APK debug instalado, aparelho travado: conferir contraste dos 8 widgets nos 3 temas **Sobras (2027-01-01):** cor fixa (`widget/MeuPontoWidget.kt:69, 777`). |
| Editar ponto (modal da Home; a edição que a pessoa abre) | `components/EdicaoPontoModal.kt` | Pendente | Nunca entrou no controle: `Dialog` cru (185), `CleanOutlinedTextField` (432, 463, 555), `OutlinedTextField` com menu próprio (494), 7 raios fixos. **Mockup aprovado em 2027-01-01** (lote 1, PRs 8 a 10; o PR 11 pede spec própria e mockup da pergunta "do dia seguinte") |
| Localização do ponto | `components/LocalizacaoModal.kt` | Revisar | 2027-01-01 (lote 1, PR 2): folha padrão, cartão neutro, endereço quando gravado, um só botão. Botão em pílula (`BotaoPrincipal`), e não o raio 20 do mockup: aceito como está por decisão do dono em 2027-01-01. Falta ver no aparelho |
| Visualizador/edição de comprovante | `components/FotoPontoModal.kt` | Pendente | `Dialog` e `Card` crus (177, 187). **Mockup aprovado em 2027-01-01** (lote 1, PRs 6 e 7) |
| Seletor de hora e duração (base de `CampoHora`/`CampoDuracao`) | `components/TimePickerDialog.kt`, `components/input/TimeCompactField.kt` | Pendente | `Dialog` cru (198), sombra 18dp (210; `DESIGN.md` limita a 2dp), 5 raios fixos. **Mockup aprovado em 2027-01-01** (lote 1, PRs 3 a 5; aviso de limite do dia: mockup 2b, alternativa B, no PR 5). Foco na primeira parte nos três modos: decisão do dono, a validar no aparelho depois do PR 4 |
| Excluir ponto | `components/ExcluirPontoDialog.kt` | Revisar | 2027-01-01 (lote 1, PRs 1 e 2): sem ícone nem vermelho no cartão, `CampoTexto`, `BotaoPerigo`. Decisões do dono em 2027-01-01: o campo do motivo segue a altura do mockup (`linhasMinimas = 3` no `CampoTexto`, cerca de 83dp; o mockup tem 84), corrigido no PR 2; durante a exclusão os botões só desligam, sem indicador, aceito como está. Girar mantém a janela e o motivo também na tela de edição (C-149), hoje inalcançável pela interface (C-153) e coberta só por teste JVM. Falta ver no aparelho, pela janela do Início (360dp, fonte 2,0×, teclado) |
| Diálogos de abertura (splash, registro rápido) | `MainActivity.kt` | Pendente | `AlertDialog` cru (127, 163) |
| Nova versão, chamados na versão, retorno não importado | `navigation/RootNavGraph.kt` | Revisar | Parcial (trecho 235-420) |
| Documentos de férias e visualizador de PDF | `screen/ferias/documentos/` | Revisar | Parcial: `DocumentosFeriasContent.kt:426` (`OutlinedTextField`), `DocumentoPdfPreview.kt:93` (`Dialog`) |
| Reprocessamento | `screen/conciliacao/ReprocessamentoTela.kt` | Revisar | Sinais: nada encontrado, não lida por inteiro |
| Compartilhar o dia | `screen/home/components/CompartilharDiaSheet.kt` | Revisar | Sinais: nada encontrado, não lida por inteiro |
| Fechamento de ciclo | `screen/home/components/FechamentoCicloDialog.kt` | Revisar | Sinais: nada encontrado, não lido por inteiro |
| Detalhe de comprovante | `screen/settings/comprovantes/ComprovanteDetalhe.kt` | Revisar | Sinais: nada encontrado, não lido por inteiro |
| Folha de justificativa | `screen/pendencias/JustificativaBottomSheet.kt` | Revisar | Sinais: nada encontrado, não lida por inteiro |
| Folha de faltas do ciclo | `screen/ferias/ciclo/FaltasDoCicloSheet.kt` | Revisar | Sinais: nada encontrado, não lida por inteiro |

### Outras superfícies

| Superfície | Arquivo | Status | Evidência (conferência de 2027-01-01) |
| --- | --- | --- | --- |
| Configuração de widget | `widget/WidgetConfigActivity.kt` | Pendente | `Switch` cru (317), 8 botões crus, nenhum componente padrão |
| Prévias dos widgets no seletor do Android | `app/src/main/res/layout/widget_preview_*.xml`, `res/drawable/widget_preview_bg.xml` | Pendente | Paleta antiga roxa (`#C7B8DA`, fundo `#080814`); `widget_preview_5x2_geral.xml` sem uso |
| Câmera | `screen/camera/CameraCaptureScreen.kt` | Pendente | Sinais: `MaterialGreen`, `MaterialRed` |
| Bloqueio (biometria/senha) e avisos de privacidade | `bloqueio/` | Concluída | No padrão |
| Splash condicional | `startup/ConditionalSplashScreen.kt` | — | Imagem/vídeo; só a descrição é fixa (173) |
| Notificações (6) | layout do Android | — | Desenho não verificado |
| Relógio (2) | módulo `:wear` | — | Fora do app mobile |

## Sobras transversais (2027-01-01)

- **7 cópias locais do `CartaoNeutro`:** `screen/assinatura/AssinaturaCorpo.kt:37`,
  `screen/notificacoes/NotificacoesDiaScreen.kt:134`, `screen/ferias/ajustes/AjustesFeriasScreen.kt:200`,
  `screen/historicociclos/HistoricoCiclosScreen.kt:136`,
  `screen/settings/versoes/comparar/CompararVersoesComponentes.kt:91`,
  `screen/settings/backup/importacao/ImportarRevisao.kt:175`, `screen/settings/design/PrivacidadeSecoes.kt:33`.
- **Campo de texto fora da família `Campo*`:** onboarding 7, `EdicaoPontoModal` 4,
  `DocumentosFeriasContent`, 3 buscas, `TimeCompactField`.
- **`Switch` cru:** 7 em 5 arquivos (`WidgetConfigActivity`, `FeriadoCard`, `HorariosScreen`, `HistoryFeriados`,
  `OnboardingScreen`). **Seletor de data antigo:** 6 (onboarding 5, `HomeDialogs` 1).
- **Catracas:** cores/raios fixos 100 em 27 arquivos; textos fixos 449 em 47 arquivos (onboarding 281).
  `Icons.*` do Material: 0 em `app/src/main`.
- **Emoji como ícone** em várias telas; 6 strings com emoji (`res/values/strings_dom_ausencia.xml:21-23`,
  `res/values/strings_home.xml:221, 223, 225`).
- **Não existe `res/values-en`:** nenhuma tela pronta em en-US.
- **Estados vazios duplicados:** `EmptyStateCargos` e `EmptyStateVersoes` convivem com `EmptyState`.
- **Provável código morto:** `components/CamposCargo.kt`. **Rota órfã:** `CONFIGURACAO_NOTIFICACOES`.

## Pendências de conferência

- Diálogos, folhas e menus inventariados no código em 2027-01-01 (master `edff5df7`, só leitura): **123** (102 diálogos e
  folhas, 21 menus). **46** no padrão, **57** com sobras e **20** fora do padrão, 12 deles de uso diário. Falta vê-los em
  execução.
- Lote 1 de uso diário (Editar ponto, seletor de hora, localização, comprovante e Excluir ponto): mockup aprovado em
  2027-01-01, inclusive o aviso de limite do dia do seletor (2b, alternativa B). O status só muda quando o código começar. Plano:
  `2027-01-01-telas-lote1-uso-diario.md`.
- As 31 telas "sem sobra encontrada" (as que seguem `Concluída` na tabela Telas, fora as duas removidas) foram conferidas só por busca de sinais,
  não lidas por inteiro; cartões e seções próprios feitos com `Surface` dentro delas não foram abertos.
- Também não verificado: aparência em execução (contraste, fonte 2.0× a 360dp, Claro e AMOLED), telas do sistema, `dp`
  fora dos tokens, interior de cada fase do Importar Ponto Fácil, desenho das notificações e cores dos `Switch` crus.
