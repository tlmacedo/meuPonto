# Task 0.5 - Refatorar HomeViewModel - relatório

Branch `feat/fase0-base`. Refatoração pura: construtor `@Inject` e API pública do `HomeViewModel`
inalterados (`uiState`, `uiEvent`, `onAction`, `carregarPreviaDia`, `criarCameraUri`,
`getComprovantesDirectory`, `dismissarPopupInconsistencia`, `verificarDiaEspecialUseCase`,
`ausenciaRepository`). Nenhum módulo Hilt novo; o grafo de injeção não mudou.

## 1. Mapa de responsabilidades (HomeViewModel.kt original, 3.245 linhas) e divisão adotada

| Assunto | Linhas aprox. (original) | Destino |
| --- | --- | --- |
| Estado, eventos, init, onAction | 170-203, 616-857 | permanece no `HomeViewModel` (onAction delega) |
| Roteamento das ações (`when` do onAction) | 616-857 | `HomeDespachanteDeAcoes` |
| Saldo do banco de horas (carregarBancoHoras, cancelamento) | 2387-2442 | `HomeSaldoBancoHoras` |
| Ajustes de saldo (observar, formulário, salvar, editar, excluir) | 410-551 | `HomeAjustesSaldo` |
| Ciclo do banco de horas (verificar, fechar, garantia de zeramento, ciclo anterior, atalhos) | 374-408, 1996-2154, 2444-2460 | `HomeCicloBancoHoras` |
| Carga do dia (usuário, emprego, config, pontos/resumo, integridade, pendências gerais, widget) | 2187-2365, 2462-2465, 866-873, 2944-2950, 3221-3244 | `HomeCargaDoDia` |
| Observadores de estado (ausências, contador de férias, contagem de documentos, finalização do resumo, relógio) | 247-372, 2471-2504, 3125-3140 | `HomeObservadoresDaTela` |
| Preferências visuais e status de sincronização | 553-614 | `HomePreferenciasESincronizacao` |
| Navegação por data, prévia de dias, destaque vindo da busca, seletor de data | 2506-2619, 2936-2942 | `HomeNavegacaoPorData` |
| Menu/seletor de emprego e navegações simples | 2156-2181, 2621-2668, 2893-2930 | `HomeEmpregosENavegacao` |
| Modais de ponto (edição, exclusão, localização, foto) | 875-1258 (menos OCR) | `HomeModaisPonto` |
| Modal de registro de ponto (campos, localização, validações, confirmar) | 1260-1325, 1634-1990, 2674-2701 | `HomeRegistroPontoModal` |
| Foto e OCR dos modais (duplicidade por hash, validações, múltiplos comprovantes) | 901-1000, 1326-1632, 3204-3218 | `HomeFotoOcrModais` |
| Foto do comprovante (câmera, diálogos, gravação, snapshot/EXIF, fila de upload) | 2707-2887, 3036-3050 | `HomeFotoComprovante` |
| Ausências, feriados, anexos de ausência, documentos de férias na exclusão | 212-245, 2952-3202 (exceto 3036-3050) | `HomeAusencias` |
| Estado interno compartilhado (usuário logado, ponto pendente de destaque) | 180-183 | `HomeEstadoCompartilhado` |

Técnica: cada colaborador é uma classe `internal` do pacote da Home, recebendo por parâmetro
`_uiState`, `_uiEvent`, `viewModelScope` (o mesmo escopo do ViewModel), `uiState` e as dependências
com os mesmos nomes do construtor do ViewModel; as chamadas entre assuntos entram como lambdas com
o mesmo nome da função (por isso os corpos ficaram idênticos). A ordem do `init` foi preservada.


## 2. Testes de caracterização (escritos e verdes ANTES de extrair; commit 3de11d4a)

Montagem comum `HomeViewModelFixture` (mocks relaxed, eventos coletados em lista, `WorkManagerImpl`
estático mockado para o widget) mais 11 classes, 95 testes novos, todos sobre `uiState` e eventos:

- `HomeViewModelAjustesSaldoCaracterizacaoTest` (formulário, salvar sucesso/erro, editar, excluir, filtro do dia)
- `HomeViewModelCicloCaracterizacaoTest` (estadoCiclo por resultado, garantia de zeramento, fechar 1/N/reconhecido/nenhum/erro, atalhos, ciclo anterior)
- `HomeViewModelSaldoCaracterizacaoTest` (saldo até a data/ontem, erro, recarregar, sem emprego)
- `HomeViewModelCargaDoDiaCaracterizacaoTest` (emprego/config, resumo, Wear, integridade, pendências gerais, destaque por ponto)
- `HomeViewModelNavegacaoDataCaracterizacaoTest` (zerar dia, fechar modais, seletor, prévia ok/falha/sem emprego)
- `HomeViewModelEmpregosCaracterizacaoTest` (seletor/menu, trocar emprego, erros, navegações simples)
- `HomeViewModelModaisPontoCaracterizacaoTest` (edição, exclusão por resultado, localização, foto)
- `HomeViewModelRegistroPontoCaracterizacaoTest` (campos, dia seguinte, validações, sucesso, falhas, localização)
- `HomeViewModelFotoOcrCaracterizacaoTest` (diálogos, OCR vazio/único/inválido/múltiplo, edição)
- `HomeViewModelAusenciasCaracterizacaoTest` (anexos, remoção, feriado, navegação, recálculo por observação)
- `HomeViewModelPreferenciasSyncCaracterizacaoTest` (status de sincronização, preferências)

Os testes existentes (HomeViewModelTest, HomeViewModelPendenciasGeraisTest, HomeUiState*Test,
HomeCapturaTest etc.) não foram alterados.

## 3. Extrações (um commit cada, `compileDebugKotlin` + `*screen.home*` verdes depois de cada uma)

| Commit | Assunto |
| --- | --- |
| 3de11d4a | testes de caracterização |
| c86c2c8b | saldo do banco de horas |
| ff15489b | ajustes de saldo |
| b8ca979a | ciclo do banco de horas |
| 932aac7a | carga do dia |
| 6bdd3cb9 | observadores da tela |
| 432a8549 | preferências e sincronização |
| db96d7d0 | navegação por data |
| 0a57bac9 | empregos e navegações simples |
| 510f0efb | modais de ponto |
| f94f87a2 | foto do comprovante |
| a774e0e3 | foto e OCR dos modais |
| 44d01f56 | modal de registro de ponto |
| d578f2bb | ausências e feriados |
| a87d18b0 | roteamento de ações (`when` do onAction) |
| 23dbb0d1 | teste: libera mocks ao encerrar (heap da suíte) |
| 68de91df | tira HomeViewModel da allowlist de tamanho |

## 4. Tamanhos (linhas)

HomeViewModel.kt: 3.245 antes, 373 depois. Colaboradores: HomeRegistroPontoModal 500, HomeFotoOcrModais 472,
HomeModaisPonto 313, HomeAusencias 298, HomeCargaDoDia 284, HomeDespachanteDeAcoes 277, HomeCicloBancoHoras 259,
HomeFotoComprovante 244, HomeObservadoresDaTela 221, HomeAjustesSaldo 175, HomeNavegacaoPorData 146,
HomeEmpregosENavegacao 128, HomeSaldoBancoHoras 102, HomePreferenciasESincronizacao 92, HomeEstadoCompartilhado 19.
Todos <= 500. `tools/check_tamanho_arquivos.sh --gerar`: único diff na allowlist foi remover a linha do
HomeViewModel (nada cresceu). `tools/check_tokens.sh`: OK. HomeUiState (1.000) e HomeScreen (991) ficaram
como estão (dívida registrada).

## 5. Suíte

- `*screen.home*`: 213 testes, 0 falhas, depois de cada extração.
- Suíte completa no fim: `:app:testDebugUnitTest` 1.801 testes, 0 falhas (BUILD SUCCESSFUL, 3m18s).
  Uma rodada anterior teve 1 `OutOfMemoryError` em `DocumentoFeriasStorageTest` (PDF acima do limite,
  aloca arrays grandes); passou isolada e passou na rodada completa seguinte, depois de `clearAllMocks()`
  na montagem de testes. Possível pressão de heap (padrão da JVM de testes) agravada pelos 95 testes novos
  com ~50 mocks cada; vale ficar de olho, sem mexer na configuração do build aqui.
- `HomeCapturaTest`: 54 testes, 0 falhas; nenhuma imagem versionada alterada (git status limpo).

## 6. Desvios e observações

- Corpos movidos sem reescrita. Mudanças mecânicas: `private` virou `internal` nos membros chamados por
  outro colaborador/ViewModel; as chamadas entre assuntos viraram lambdas com o mesmo nome da função
  (`carregarBancoHoras: () -> Unit` etc.); `usuarioLogado` e `pontoIdPendenteDestaque` passaram para
  `HomeEstadoCompartilhado` (acesso por delegação de propriedade, mesmo texto nos corpos).
- Removido o campo morto `versaoJornadaCollectionJob` (declarado e nunca usado).
- Comentários: o KDoc de `observarMudancasAusenciasDoEmprego` estava colado por engano em cima de
  `editarFeriado`; voltou para a função certa. Cabeçalho do ViewModel unificado num só KDoc.
- `salvarFotoComprovante` perdeu o valor padrão do parâmetro `fotoOrigem` no lambda; todos os chamadores
  já passavam os 5 argumentos.
- `enfileirarUploadImagem` é chamada com argumentos nomeados por `HomeAusencias`, então esse colaborador
  recebe `HomeFotoComprovante` direto em vez de lambda.
- Os colaboradores novos ficam com `val` explícitos de tipo no ViewModel (evita ciclo de inferência).
- Nada precisou de mudança no grafo Hilt (construtor `@Inject` idêntico).
