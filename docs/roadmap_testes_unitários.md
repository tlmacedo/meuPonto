# Roadmap de Testes Unitários — MeuPonto

> Última atualização: 2026-05-10
> Escopo: testes unitários, regressões e validações automatizadas locais.

## Objetivo

Centralizar os testes unitários que precisam existir para proteger as regras críticas do MeuPonto.

Bug corrigido sem teste vira bug de estimação: volta, ganha nome e ainda pede café.

## Critérios gerais

- Todo caso de uso com regra de negócio deve ter teste unitário.
- Toda correção de bug crítico deve gerar teste de regressão.
- Todo cálculo de saldo, banco de horas, jornada, ausência, feriado, ponte e declaração deve ter teste explícito.
- ViewModels críticos devem validar UiState, eventos e tratamento de erro.
- Repositories e mappers devem validar persistência/conversão quando houver regra além de simples CRUD.
- Testes devem rodar com: ./gradlew :app:testDebugUnitTest --stacktrace

## Prioridades

| Prioridade | Significado |
|---|---|
| Alta | Regras de jornada, banco de horas, saldo, ausência, segurança e release |
| Média | Fluxos de ViewModel, filtros, ordenação, estados e persistência |
| Baixa | Helpers simples, formatação visual e código sem regra de negócio |

## Checklist de regressões obrigatórias

| Status | Prioridade | Caso | Cenário obrigatório |
|---|---|---|---|
| `[x]` | Alta | Banco de horas por ciclo | Banco deve ser somatória do saldo do dia desde o início do ciclo ativo; regressões cobrem ciclo, feriado, declaração, férias e ajuste manual |
| `[ ]` | Alta | Declaração/abono além da jornada | Declaração deve abonar período informado e permitir exceder jornada + acréscimos de ponte |
| `[ ]` | Alta | Saldo do dia com turnos + ausência | Horas trabalhadas devem somar turnos e abonos aplicáveis |
| `[x]` | Alta | Feriado/facultativo/ponte | Dias especiais devem aplicar jornada, acréscimos, folga ou zerar jornada; feriado sem ponto, feriado trabalhado e sobreposição com ausência cobertos no banco |
| `[ ]` | Alta | Ticker Home | Ticker global da Home só deve atualizar por segundo com turno aberto hoje |
| `[ ]` | Alta | Logs release | CrashlyticsTree deve ignorar VERBOSE/DEBUG/INFO e não enviar dados sensíveis |
| `[ ]` | Alta | Secrets | Arquivos sensíveis não podem estar versionados |
| `[ ]` | Alta | R8/minify release | Release deve compilar com minify/shrink habilitados |
| `[x]` | Alta | Hora considerada, tolerâncias e jornada máxima | Entrada/saída não recebem ajuste; retorno de intervalo aplica tolerância 0/5/10min; jornada máxima diária é validada |

## UseCases — Domain

| Status | Prioridade | Arquivo | Teste sugerido | Observação |
|---|---|---|---|---|
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/ajuste/ExcluirAjusteUseCase.kt` | `ExcluirAjusteUseCaseTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/ajuste/ListarAjustesUseCase.kt` | `ListarAjustesUseCaseTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/ajuste/RegistrarAjusteSaldoUseCase.kt` | `RegistrarAjusteSaldoUseCaseTest` | Criar teste unitário |
| `[x]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/assinatura/CarregarProdutosAssinaturaUseCase.kt` | `CarregarProdutosAssinaturaUseCaseTest` | Teste criado — valida conexão antes do carregamento de produtos |
| `[x]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/assinatura/ComprarAssinaturaUseCase.kt` | `ComprarAssinaturaUseCaseTest` | Teste criado — valida retorno semântico `ResultadoCompraAssinatura` do repository |
| `[x]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/assinatura/ObservarAssinaturaUseCase.kt` | `ObservarAssinaturaUseCaseTest` | Teste criado — valida repasse do `Flow<AssinaturaUsuario>` |
| `[x]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/assinatura/ObservarProdutosAssinaturaUseCase.kt` | `ObservarProdutosAssinaturaUseCaseTest` | Teste criado — valida repasse do `Flow<List<ProdutoAssinatura>>` |
| `[x]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/assinatura/RestaurarComprasUseCase.kt` | `RestaurarComprasUseCaseTest` | Teste criado — valida chamada de restauração no repository |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/auditoria/RegistrarAuditoriaUseCase.kt` | `RegistrarAuditoriaUseCaseTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/ausencia/consulta/BuscarAusenciaPorDataUseCase.kt` | `BuscarAusenciaPorDataUseCaseTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/ausencia/consulta/FiltrarAusenciasUseCase.kt` | `FiltrarAusenciasUseCaseTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/ausencia/consulta/ListarAusenciasUseCase.kt` | `ListarAusenciasUseCaseTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/ausencia/consulta/MontarCalendarioAusenciasUseCase.kt` | `MontarCalendarioAusenciasUseCaseTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/ausencia/criacao/AtualizarAusenciaUseCase.kt` | `AtualizarAusenciaUseCaseTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/ausencia/criacao/CriarAusenciaUseCase.kt` | `CriarAusenciaUseCaseTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/ausencia/exclusao/ExcluirAusenciaUseCase.kt` | `ExcluirAusenciaUseCaseTest` | Criar teste unitário |
| `[x]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/ausencia/ferias/CalcularMetadataFeriasUseCase.kt` | `CalcularMetadataFeriasUseCaseTest` | Já existe teste detectado |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/ausencia/validacao/ValidarDayOffUseCase.kt` | `ValidarDayOffUseCaseTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/ausencia/validacao/ValidarDeclaracaoUseCase.kt` | `ValidarDeclaracaoUseCaseTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/ausencia/validacao/ValidarSobreposicaoAusenciaUseCase.kt` | `ValidarSobreposicaoAusenciaUseCaseTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/auth/ValidarLoginUseCase.kt` | `ValidarLoginUseCaseTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/backup/RestaurarBackupComIntegridadeUseCase.kt` | `RestaurarBackupComIntegridadeUseCaseTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/backup/SincronizarBackupNuvemUseCase.kt` | `SincronizarBackupNuvemUseCaseTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/backup/TestarIntegridadeBackupUseCase.kt` | `TestarIntegridadeBackupUseCaseTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/backup/VerificarBackupSaudavelUseCase.kt` | `VerificarBackupSaudavelUseCaseTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/banco/FecharCicloUseCase.kt` | `FecharCicloUseCaseTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/banco/GerenciarCicloBancoHorasUseCase.kt` | `GerenciarCicloBancoHorasUseCaseTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/banco/InicializarCiclosRetroativosUseCase.kt` | `InicializarCiclosRetroativosUseCaseTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/banco/NotificarTransicaoCicloUseCase.kt` | `NotificarTransicaoCicloUseCaseTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/banco/ReverterFechamentoIncorretoUseCase.kt` | `ReverterFechamentoIncorretoUseCaseTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/banco/VerificarCicloPendenteUseCase.kt` | `VerificarCicloPendenteUseCaseTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/configuracao/ObterToleranciasEfetivasUseCase.kt` | `ObterToleranciasEfetivasUseCaseTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/configuracao/ObterToleranciasUseCase.kt` | `ObterToleranciasUseCaseTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/emprego/ArquivarEmpregoUseCase.kt` | `ArquivarEmpregoUseCaseTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/emprego/AtualizarEmpregoUseCase.kt` | `AtualizarEmpregoUseCaseTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/emprego/CopiarConfiguracaoEmpregoUseCase.kt` | `CopiarConfiguracaoEmpregoUseCaseTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/emprego/CriarEmpregoUseCase.kt` | `CriarEmpregoUseCaseTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/emprego/DesativarEmpregoUseCase.kt` | `DesativarEmpregoUseCaseTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/emprego/ExcluirEmpregoUseCase.kt` | `ExcluirEmpregoUseCaseTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/emprego/GerenciarConfiguracaoEmpregoUseCase.kt` | `GerenciarConfiguracaoEmpregoUseCaseTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/emprego/ListarEmpregosUseCase.kt` | `ListarEmpregosUseCaseTest` | Criar teste unitário |
| `[x]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/emprego/ObterEmpregoAtivoUseCase.kt` | `ObterEmpregoAtivoUseCaseTest` | Criado — cobre seleção, fallback, emprego invisível e observação reativa |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/emprego/ObterEmpregoComConfiguracaoUseCase.kt` | `ObterEmpregoComConfiguracaoUseCaseTest` | Criar teste unitário |
| `[x]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/emprego/TrocarEmpregoAtivoUseCase.kt` | `TrocarEmpregoAtivoUseCaseTest` | Criado — cobre troca, bloqueio de inativo/arquivado e não encontrado |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/feriado/CalcularDistribuicaoPontesUseCase.kt` | `CalcularDistribuicaoPontesUseCaseTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/feriado/ImportarFeriadosNacionaisUseCase.kt` | `ImportarFeriadosNacionaisUseCaseTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/feriado/ObterFeriadosDaDataUseCase.kt` | `ObterFeriadosDaDataUseCaseTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/feriado/VerificarDiaEspecialUseCase.kt` | `VerificarDiaEspecialUseCaseTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/foto/CreateTempImageFileUseCase.kt` | `CreateTempImageFileUseCaseTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/foto/DeleteComprovanteImageUseCase.kt` | `DeleteComprovanteImageUseCaseTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/foto/GetComprovanteStorageStatsUseCase.kt` | `GetComprovanteStorageStatsUseCaseTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/foto/LoadComprovanteImageUseCase.kt` | `LoadComprovanteImageUseCaseTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/foto/ReconciliarFotosUseCase.kt` | `ReconciliarFotosUseCaseTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/foto/SalvarImagemAusenciaUseCase.kt` | `SalvarImagemAusenciaUseCaseTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/foto/SalvarImagemEditadaUseCase.kt` | `SalvarImagemEditadaUseCaseTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/foto/SaveComprovanteImageUseCase.kt` | `SaveComprovanteImageUseCaseTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/foto/ValidateImageUseCase.kt` | `ValidateImageUseCaseTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/jornada/ObterConfiguracaoJornadaUseCase.kt` | `ObterConfiguracaoJornadaUseCaseTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/jornada/ObterContextoJornadaDiaUseCase.kt` | `ObterContextoJornadaDiaUseCaseTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/jornada/SalvarConfiguracaoJornadaUseCase.kt` | `SalvarConfiguracaoJornadaUseCaseTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/lixeira/ExcluirPermanenteUseCase.kt` | `ExcluirPermanenteUseCaseTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/lixeira/LimparLixeiraExpiradaUseCase.kt` | `LimparLixeiraExpiradaUseCaseTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/lixeira/MoverParaLixeiraUseCase.kt` | `MoverParaLixeiraUseCaseTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/lixeira/ObservarLixeiraUseCase.kt` | `ObservarLixeiraUseCaseTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/lixeira/RestaurarDaLixeiraUseCase.kt` | `RestaurarDaLixeiraUseCaseTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/ocr/ExtrairCamposOcrUseCase.kt` | `ExtrairCamposOcrUseCaseTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/ocr/NormalizarTextoOcrUseCase.kt` | `NormalizarTextoOcrUseCaseTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/ocr/ProcessarOcrUseCase.kt` | `ProcessarOcrUseCaseTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/pendencias/CalcularSaudeDoEmpregoUseCase.kt` | `CalcularSaudeDoEmpregoUseCaseTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/pendencias/ListarPendenciasPontoUseCase.kt` | `ListarPendenciasPontoUseCaseTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/pendencias/ResolverInconsistenciaUseCase.kt` | `ResolverInconsistenciaUseCaseTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/pendencias/SugerirJustificativaUseCase.kt` | `SugerirJustificativaUseCaseTest` | Criar teste unitário |
| `[x]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/pendencias/ValidarIntegridadeDiaUseCase.kt` | `ValidarIntegridadeDiaUseCaseTest` | Já existe teste detectado |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/ponto/AplicarToleranciaIntervaloUseCase.kt` | `AplicarToleranciaIntervaloUseCaseTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/ponto/AtualizarPontoUseCase.kt` | `AtualizarPontoUseCaseTest` | Criar teste unitário |
| `[x]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/ponto/CalcularBancoHorasUseCase.kt` | `CalcularBancoHorasUseCaseTest` | Já existe teste detectado |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/ponto/CalcularHoraConsideradaUseCase.kt` | `CalcularHoraConsideradaUseCaseTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/ponto/CalcularPrevisaoPontosUseCase.kt` | `CalcularPrevisaoPontosUseCaseTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/ponto/CalcularProximoPontoUseCase.kt` | `CalcularProximoPontoUseCaseTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/ponto/CalcularResumoDiaUseCase.kt` | `CalcularResumoDiaUseCaseTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/ponto/DeletarPontoUseCase.kt` | `DeletarPontoUseCaseTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/ponto/DeterminarProximoTipoPontoUseCase.kt` | `DeterminarProximoTipoPontoUseCaseTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/ponto/EditarPontoUseCase.kt` | `EditarPontoUseCaseTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/ponto/ExcluirPontoPermanenteUseCase.kt` | `ExcluirPontoPermanenteUseCaseTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/ponto/ExcluirPontoUseCase.kt` | `ExcluirPontoUseCaseTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/ponto/ListarPontosPorDataUseCase.kt` | `ListarPontosPorDataUseCaseTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/ponto/ListarPontosUseCase.kt` | `ListarPontosUseCaseTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/ponto/ObterPontoPorIdUseCase.kt` | `ObterPontoPorIdUseCaseTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/ponto/ObterPontoUseCase.kt` | `ObterPontoUseCaseTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/ponto/ObterPontosDoDiaUseCase.kt` | `ObterPontosDoDiaUseCaseTest` | Criar teste unitário |
| `[x]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/ponto/ObterResumoDiaCompletoUseCase.kt` | `ObterResumoDiaCompletoUseCaseTest` | Já existe teste detectado |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/ponto/RecalcularHoraConsideradaPontosDiaUseCase.kt` | `RecalcularHoraConsideradaPontosDiaUseCaseTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/ponto/RecalcularToleranciasPontosUseCase.kt` | `RecalcularToleranciasPontosUseCaseTest` | Criar teste unitário |
| `[x]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/ponto/RegistrarPontoUseCase.kt` | `RegistrarPontoUseCaseTest` | Já existe teste detectado |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/ponto/RestaurarPontoUseCase.kt` | `RestaurarPontoUseCaseTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/preferencias/ObterPreferenciasGlobaisUseCase.kt` | `ObterPreferenciasGlobaisUseCaseTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/preferencias/SalvarPreferenciasGlobaisUseCase.kt` | `SalvarPreferenciasGlobaisUseCaseTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/relatorio/ExportarRelatorioCsvUseCase.kt` | `ExportarRelatorioCsvUseCaseTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/relatorio/GerarEspelhoPontoPdfUseCase.kt` | `GerarEspelhoPontoPdfUseCaseTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/relatorio/GerarRelatorioMensalUseCase.kt` | `GerarRelatorioMensalUseCaseTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/relatorio/GerarRelatorioPeriodoUseCase.kt` | `GerarRelatorioPeriodoUseCaseTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/relatorio/GerarResumoPeriodoUseCase.kt` | `GerarResumoPeriodoUseCaseTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/relatorio/ObterResumoPeriodoCompletoUseCase.kt` | `ObterResumoPeriodoCompletoUseCaseTest` | Criar teste unitário |
| `[x]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/saldo/CalcularSaldoDiaUseCase.kt` | `CalcularSaldoDiaUseCaseTest` | Já existe teste detectado |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/saldo/CalcularSaldoMensalUseCase.kt` | `CalcularSaldoMensalUseCaseTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/saldo/CalcularSaldoPeriodoUseCase.kt` | `CalcularSaldoPeriodoUseCaseTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/saldo/CalcularSaldoSemanalUseCase.kt` | `CalcularSaldoSemanalUseCaseTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/seguranca/CalcularHashComprovanteUseCase.kt` | `CalcularHashComprovanteUseCaseTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/seguranca/ValidarComprovantePontoUseCase.kt` | `ValidarComprovantePontoUseCaseTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/validacao/ValidarConfiguracaoEmpregoUseCase.kt` | `ValidarConfiguracaoEmpregoUseCaseTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/validacao/ValidarEmpregoUseCase.kt` | `ValidarEmpregoUseCaseTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/validacao/ValidarHorarioPontoUseCase.kt` | `ValidarHorarioPontoUseCaseTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/validacao/ValidarJornadaDiariaUseCase.kt` | `ValidarJornadaDiariaUseCaseTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/validacao/ValidarPontoCompletoUseCase.kt` | `ValidarPontoCompletoUseCaseTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/validacao/ValidarRegistroPontoUseCase.kt` | `ValidarRegistroPontoUseCaseTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/validacao/ValidarSequenciaPontoUseCase.kt` | `ValidarSequenciaPontoUseCaseTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/validacao/ValidarVersaoJornadaUseCase.kt` | `ValidarVersaoJornadaUseCaseTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/versaojornada/AtualizarVersaoJornadaUseCase.kt` | `AtualizarVersaoJornadaUseCaseTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/versaojornada/CriarVersaoJornadaUseCase.kt` | `CriarVersaoJornadaUseCaseTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/versaojornada/ExcluirVersaoJornadaUseCase.kt` | `ExcluirVersaoJornadaUseCaseTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/versaojornada/ObterVersaoJornadaUseCase.kt` | `ObterVersaoJornadaUseCaseTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/versaojornada/VersaoJornadaException.kt` | `VersaoJornadaExceptionTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/versaojornada/VersaoJornadaUseCases.kt` | `VersaoJornadaUseCasesTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/wear/SyncPontoStatusWithWearUseCase.kt` | `SyncPontoStatusWithWearUseCaseTest` | Criar teste unitário |

## Repositories — Domain/Data

| Status | Prioridade | Arquivo | Teste sugerido | Observação |
|---|---|---|---|---|
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/domain/repository/AjusteSaldoRepository.kt` | `AjusteSaldoRepositoryTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/domain/repository/AssinaturaRepository.kt` | `AssinaturaRepositoryTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/domain/repository/AuditLogRepository.kt` | `AuditLogRepositoryTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/domain/repository/AusenciaRepository.kt` | `AusenciaRepositoryTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/domain/repository/AuthRepository.kt` | `AuthRepositoryTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/domain/repository/BackupRepository.kt` | `BackupRepositoryTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/domain/repository/ChamadoRepository.kt` | `ChamadoRepositoryTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/domain/repository/CloudBackupRepository.kt` | `CloudBackupRepositoryTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/domain/repository/ConfiguracaoEmpregoRepository.kt` | `ConfiguracaoEmpregoRepositoryTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/domain/repository/EmpregoRepository.kt` | `EmpregoRepositoryTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/domain/repository/FechamentoPeriodoRepository.kt` | `FechamentoPeriodoRepositoryTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/domain/repository/FeriadoRepository.kt` | `FeriadoRepositoryTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/domain/repository/FotoComprovanteRepository.kt` | `FotoComprovanteRepositoryTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/domain/repository/HistoricoCargoRepository.kt` | `HistoricoCargoRepositoryTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/domain/repository/HorarioDiaSemanaRepository.kt` | `HorarioDiaSemanaRepositoryTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/domain/repository/HorarioPadraoRepository.kt` | `HorarioPadraoRepositoryTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/domain/repository/LixeiraRepository.kt` | `LixeiraRepositoryTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/domain/repository/MarcadorRepository.kt` | `MarcadorRepositoryTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/domain/repository/PontoRepository.kt` | `PontoRepositoryTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/domain/repository/PreferenciasRepository.kt` | `PreferenciasRepositoryTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/domain/repository/UsuarioRepository.kt` | `UsuarioRepositoryTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/domain/repository/VersaoJornadaRepository.kt` | `VersaoJornadaRepositoryTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/data/repository/AjusteSaldoRepositoryImpl.kt` | `AjusteSaldoRepositoryImplTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/data/repository/AssinaturaRepositoryImpl.kt` | `AssinaturaRepositoryImplTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/data/repository/AuditLogRepositoryImpl.kt` | `AuditLogRepositoryImplTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/data/repository/AuditedRepositoryBase.kt` | `AuditedRepositoryBaseTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/data/repository/AusenciaRepositoryImpl.kt` | `AusenciaRepositoryImplTest` | Criar teste unitário |
| `[x]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/data/repository/AuthRepositoryImpl.kt` | `AuthRepositoryImplTest` | Já existe teste detectado |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/data/repository/BackupRepositoryImpl.kt` | `BackupRepositoryImplTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/data/repository/ChamadoRepositoryImpl.kt` | `ChamadoRepositoryImplTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/data/repository/CloudBackupRepositoryImpl.kt` | `CloudBackupRepositoryImplTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/data/repository/ConfiguracaoEmpregoRepositoryImpl.kt` | `ConfiguracaoEmpregoRepositoryImplTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/data/repository/EmpregoRepositoryImpl.kt` | `EmpregoRepositoryImplTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/data/repository/FechamentoPeriodoRepositoryImpl.kt` | `FechamentoPeriodoRepositoryImplTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/data/repository/FeriadoRepositoryImpl.kt` | `FeriadoRepositoryImplTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/data/repository/FotoComprovanteRepositoryImpl.kt` | `FotoComprovanteRepositoryImplTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/data/repository/HistoricoCargoRepositoryImpl.kt` | `HistoricoCargoRepositoryImplTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/data/repository/HorarioDiaSemanaRepositoryImpl.kt` | `HorarioDiaSemanaRepositoryImplTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/data/repository/HorarioPadraoRepositoryImpl.kt` | `HorarioPadraoRepositoryImplTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/data/repository/LixeiraRepositoryImpl.kt` | `LixeiraRepositoryImplTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/data/repository/MarcadorRepositoryImpl.kt` | `MarcadorRepositoryImplTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/data/repository/PontoRepositoryImpl.kt` | `PontoRepositoryImplTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/data/repository/PreferenciasRepositoryImpl.kt` | `PreferenciasRepositoryImplTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/data/repository/UsuarioRepositoryImpl.kt` | `UsuarioRepositoryImplTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/data/repository/VersaoJornadaRepositoryImpl.kt` | `VersaoJornadaRepositoryImplTest` | Criar teste unitário |

## Mappers — Data

| Status | Prioridade | Arquivo | Teste sugerido | Observação |
|---|---|---|---|---|
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/data/mapper/AusenciaMapper.kt` | `AusenciaMapperTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/data/mapper/ChamadoMapper.kt` | `ChamadoMapperTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/data/mapper/UsuarioMapper.kt` | `UsuarioMapperTest` | Criar teste unitário |

## DAOs — Room

| Status | Prioridade | Arquivo | Teste sugerido | Observação |
|---|---|---|---|---|
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/data/local/database/dao/AjusteSalarialDao.kt` | `AjusteSalarialDaoTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/data/local/database/dao/AjusteSaldoDao.kt` | `AjusteSaldoDaoTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/data/local/database/dao/AuditLogDao.kt` | `AuditLogDaoTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/data/local/database/dao/AusenciaDao.kt` | `AusenciaDaoTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/data/local/database/dao/ChamadoDao.kt` | `ChamadoDaoTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/data/local/database/dao/CloudSyncQueueDao.kt` | `CloudSyncQueueDaoTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/data/local/database/dao/ConfiguracaoEmpregoDao.kt` | `ConfiguracaoEmpregoDaoTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/data/local/database/dao/ConfiguracaoPontesAnoDao.kt` | `ConfiguracaoPontesAnoDaoTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/data/local/database/dao/EmpregoDao.kt` | `EmpregoDaoTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/data/local/database/dao/FechamentoPeriodoDao.kt` | `FechamentoPeriodoDaoTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/data/local/database/dao/FeriadoDao.kt` | `FeriadoDaoTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/data/local/database/dao/FotoComprovanteDao.kt` | `FotoComprovanteDaoTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/data/local/database/dao/GeocodificacaoCacheDao.kt` | `GeocodificacaoCacheDaoTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/data/local/database/dao/HistoricoCargoDao.kt` | `HistoricoCargoDaoTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/data/local/database/dao/HistoricoChamadoDao.kt` | `HistoricoChamadoDaoTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/data/local/database/dao/HorarioDiaSemanaDao.kt` | `HorarioDiaSemanaDaoTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/data/local/database/dao/MarcadorDao.kt` | `MarcadorDaoTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/data/local/database/dao/PontoDao.kt` | `PontoDaoTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/data/local/database/dao/UsuarioDao.kt` | `UsuarioDaoTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/data/local/database/dao/VersaoJornadaDao.kt` | `VersaoJornadaDaoTest` | Criar teste unitário |

## Entities — Room

| Status | Prioridade | Arquivo | Teste sugerido | Observação |
|---|---|---|---|---|
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/data/local/database/entity/AjusteSaldoEntity.kt` | `AjusteSaldoEntityTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/data/local/database/entity/AuditLogEntity.kt` | `AuditLogEntityTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/data/local/database/entity/AusenciaEntity.kt` | `AusenciaEntityTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/data/local/database/entity/ChamadoEntity.kt` | `ChamadoEntityTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/data/local/database/entity/CloudSyncQueueEntity.kt` | `CloudSyncQueueEntityTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/data/local/database/entity/ConfiguracaoEmpregoEntity.kt` | `ConfiguracaoEmpregoEntityTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/data/local/database/entity/ConfiguracaoPontesAnoEntity.kt` | `ConfiguracaoPontesAnoEntityTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/data/local/database/entity/EmpregoEntity.kt` | `EmpregoEntityTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/data/local/database/entity/FechamentoPeriodoEntity.kt` | `FechamentoPeriodoEntityTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/data/local/database/entity/FeriadoEntity.kt` | `FeriadoEntityTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/data/local/database/entity/FotoComprovanteEntity.kt` | `FotoComprovanteEntityTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/data/local/database/entity/GeocodificacaoCacheEntity.kt` | `GeocodificacaoCacheEntityTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/data/local/database/entity/HistoricoCargoEntity.kt` | `HistoricoCargoEntityTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/data/local/database/entity/HistoricoChamadoEntity.kt` | `HistoricoChamadoEntityTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/data/local/database/entity/HorarioDiaSemanaEntity.kt` | `HorarioDiaSemanaEntityTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/data/local/database/entity/MarcadorEntity.kt` | `MarcadorEntityTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/data/local/database/entity/PontoEntity.kt` | `PontoEntityTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/data/local/database/entity/UsuarioEntity.kt` | `UsuarioEntityTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/data/local/database/entity/VersaoJornadaEntity.kt` | `VersaoJornadaEntityTest` | Criar teste unitário |

## ViewModels — Presentation

| Status | Prioridade | Arquivo | Teste sugerido | Observação |
|---|---|---|---|---|
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/presentation/MainViewModel.kt` | `MainViewModelTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/presentation/components/topbar/EmpregoTopBarViewModel.kt` | `EmpregoTopBarViewModelTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/presentation/navigation/RootViewModel.kt` | `RootViewModelTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/assinatura/AssinaturaViewModel.kt` | `AssinaturaViewModelTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/auditoria/AuditoriaViewModel.kt` | `AuditoriaViewModelTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/ausencias/form/AusenciaFormViewModel.kt` | `AusenciaFormViewModelTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/ausencias/list/AusenciasViewModel.kt` | `AusenciasViewModelTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/auth/forgotpassword/ForgotPasswordViewModel.kt` | `ForgotPasswordViewModelTest` | Criar teste unitário |
| `[x]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/auth/login/LoginViewModel.kt` | `LoginViewModelTest` | Já existe teste detectado |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/auth/register/RegisterViewModel.kt` | `RegisterViewModelTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/chamado/ChamadoViewModel.kt` | `ChamadoViewModelTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/chamado/detail/ChamadoDetailViewModel.kt` | `ChamadoDetailViewModelTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/chamado/list/ChamadoListViewModel.kt` | `ChamadoListViewModelTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/comprovante/ComprovanteVisualizacaoViewModel.kt` | `ComprovanteVisualizacaoViewModelTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/editponto/EditPontoViewModel.kt` | `EditPontoViewModelTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/graficos/GraficosViewModel.kt` | `GraficosViewModelTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/historicociclos/HistoricoCiclosViewModel.kt` | `HistoricoCiclosViewModelTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/history/HistoryViewModel.kt` | `HistoryViewModelTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/home/HomeViewModel.kt` | `HomeViewModelTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/lixeira/LixeiraViewModel.kt` | `LixeiraViewModelTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/onboarding/OnboardingViewModel.kt` | `OnboardingViewModelTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/pendencias/PendenciasViewModel.kt` | `PendenciasViewModelTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/relatorios/RelatoriosViewModel.kt` | `RelatoriosViewModelTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/settings/backup/BackupViewModel.kt` | `BackupViewModelTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/settings/comprovantes/ComprovantesViewModel.kt` | `ComprovantesViewModelTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/settings/design/AparenciaViewModel.kt` | `AparenciaViewModelTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/settings/design/NotificacoesViewModel.kt` | `NotificacoesViewModelTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/settings/design/PrivacidadeViewModel.kt` | `PrivacidadeViewModelTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/settings/empregos/EmpregoSettingsDetailViewModel.kt` | `EmpregoSettingsDetailViewModelTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/settings/empregos/GerenciarEmpregosViewModel.kt` | `GerenciarEmpregosViewModelTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/settings/empregos/cargos/CargosViewModel.kt` | `CargosViewModelTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/settings/empregos/cargos/EditarCargoViewModel.kt` | `EditarCargoViewModelTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/settings/empregos/configuracoes/LocalizacaoTrabalhoViewModel.kt` | `LocalizacaoTrabalhoViewModelTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/settings/empregos/configuracoes/OpcoesRegistroViewModel.kt` | `OpcoesRegistroViewModelTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/settings/empregos/editar/EditarEmpregoViewModel.kt` | `EditarEmpregoViewModelTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/settings/empregos/versoes/VersoesJornadaViewModel.kt` | `VersoesJornadaViewModelTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/settings/feriados/editar/EditarFeriadoViewModel.kt` | `EditarFeriadoViewModelTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/settings/feriados/lista/FeriadosListViewModel.kt` | `FeriadosListViewModelTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/settings/global/GlobalSettingsViewModel.kt` | `GlobalSettingsViewModelTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/settings/horarios/HorariosViewModel.kt` | `HorariosViewModelTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/settings/jornada/JornadaViewModel.kt` | `JornadaViewModelTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/settings/main/SettingsMainViewModel.kt` | `SettingsMainViewModelTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/settings/sobre/SobreViewModel.kt` | `SobreViewModelTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/settings/versoes/EditarVersaoViewModel.kt` | `EditarVersaoViewModelTest` | Criar teste unitário |
| `[ ]` | Alta | `app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/settings/versoes/VersoesJornadaViewModel.kt` | `VersoesJornadaViewModelTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/settings/versoes/comparar/CompararVersoesViewModel.kt` | `CompararVersoesViewModelTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/presentation/viewmodel/AssinaturaViewModel.kt` | `AssinaturaViewModelTest` | Criar teste unitário |
| `[ ]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/presentation/viewmodel/FotoViewModel.kt` | `FotoViewModelTest` | Criar teste unitário |

## Testes existentes detectados

| Teste | Caminho |
|---|---|
| `AuthRepositoryImplTest.kt` | `app/src/test/java/br/com/tlmacedo/meuponto/data/repository/AuthRepositoryImplTest.kt` |
| `AusenciaRegrasTest.kt` | `app/src/test/java/br/com/tlmacedo/meuponto/domain/extensions/AusenciaRegrasTest.kt` |
| `PontoIntervaloMapperTest.kt` | `app/src/test/java/br/com/tlmacedo/meuponto/domain/mapper/PontoIntervaloMapperTest.kt` |
| `FeriadoAplicabilidadeTest.kt` | `app/src/test/java/br/com/tlmacedo/meuponto/domain/model/feriado/FeriadoAplicabilidadeTest.kt` |
| `CalcularMetadataFeriasUseCaseTest.kt` | `app/src/test/java/br/com/tlmacedo/meuponto/domain/usecase/ausencia/CalcularMetadataFeriasUseCaseTest.kt` |
| `ValidarIntegridadeDiaUseCaseTest.kt` | `app/src/test/java/br/com/tlmacedo/meuponto/domain/usecase/pendencias/ValidarIntegridadeDiaUseCaseTest.kt` |
| `CalcularBancoHorasUseCaseTest.kt` | `app/src/test/java/br/com/tlmacedo/meuponto/domain/usecase/ponto/CalcularBancoHorasUseCaseTest.kt` |
| `ObterResumoDiaCompletoUseCaseTest.kt` | `app/src/test/java/br/com/tlmacedo/meuponto/domain/usecase/ponto/ObterResumoDiaCompletoUseCaseTest.kt` |
| `RegistrarPontoUseCaseTest.kt` | `app/src/test/java/br/com/tlmacedo/meuponto/domain/usecase/ponto/RegistrarPontoUseCaseTest.kt` |
| `CalcularSaldoDiaUseCaseTest.kt` | `app/src/test/java/br/com/tlmacedo/meuponto/domain/usecase/saldo/CalcularSaldoDiaUseCaseTest.kt` |
| `LoginViewModelTest.kt` | `app/src/test/java/br/com/tlmacedo/meuponto/presentation/screen/auth/login/LoginViewModelTest.kt` |
| `MinutosExtensionsTest.kt` | `app/src/test/java/br/com/tlmacedo/meuponto/util/MinutosExtensionsTest.kt` |

## Pacotes prioritários para cobertura

### 1. Cálculos de ponto

Casos mínimos:
- saldo positivo, negativo e zerado;
- turno aberto em andamento;
- intervalo real versus intervalo considerado;
- ausência com abono parcial;
- ausência tipo declaração excedendo jornada;
- feriado com jornada zerada;
- dia ponte com acréscimo;
- troca de versão de jornada;
- ciclo de banco de horas;
- virada de mês e virada de ciclo;
- múltiplos empregos: concluído — domínio cobre seleção, fallback, troca e registro por emprego selecionado; workers de geofence e widget usam o emprego selecionado nas preferências.

### 2. Banco de horas

Casos mínimos:
- banco soma saldos desde o início do ciclo ativo;
- banco não deve usar apenas o saldo do dia atual;
- saldo anterior positivo + dia negativo;
- saldo anterior negativo + dia positivo;
- início de novo ciclo;
- ciclo sem registros;
- registros excluídos/lixeira não devem entrar no cálculo.

### 3. Ausências

Casos mínimos:
- ausência integral;
- ausência parcial;
- declaração com período abonado;
- declaração além da jornada;
- sobreposição de ausências;
- ausência em feriado;
- ausência em ponte;
- ausência em dia sem jornada;
- exibição de tempo além da jornada.

### 4. Feriados e dias especiais

Casos mínimos:
- feriado nacional;
- feriado customizado;
- ponto facultativo;
- ponte;
- regras por emprego;
- conflito entre ausência e dia especial;
- mudança de versão de jornada.

### 5. Segurança/release

Casos mínimos:
- CrashlyticsTree ignora VERBOSE, DEBUG e INFO;
- CrashlyticsTree envia WARN/ERROR;
- mensagens sensíveis não carregam URI/path/e-mail/documentos;
- busca por arquivos sensíveis versionados retorna vazio;
- release compila com R8/minify/shrink.

### 6. Backup

Casos mínimos:
- integridade de backup local;
- hash/validação de arquivo;
- falha ao restaurar backup inválido;
- Google Drive desconectado;
- usuário sem emprego ativo;
- retenção de backups antigos.

### 7. ViewModels críticos

Casos mínimos:
- carregamento inicial;
- loading/success/error;
- eventos de navegação;
- tratamento de exceções;
- atualização de UiState;
- fluxos com StateFlow;
- recomposição/ticker quando aplicável.

## Política de atualização

Sempre que uma fase ou patch criar/corrigir regra crítica:

1. adicionar item neste documento;
2. criar ou atualizar teste;
3. rodar ./gradlew :app:testDebugUnitTest --stacktrace;
4. marcar o item como concluído somente após build verde;
5. commitar documentação e teste juntos quando possível.

## Próximas ações recomendadas

1. Criar testes de regressão para banco de horas por ciclo.
2. Criar testes de declaração/abono excedendo jornada.
3. Cobrir cálculo de saldo do dia com turnos + abonos.
4. Cobrir feriado/facultativo/ponte.
5. Cobrir CrashlyticsTree.
6. Cobrir build/release com verificação automatizada de secrets/minify.
7. Aumentar cobertura dos ViewModels críticos sem testar detalhe visual de Compose.


| `[x]` | Média | `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/ads/PodeExibirAnunciosUseCase.kt` | `PodeExibirAnunciosUseCaseTest` | Teste criado — valida Free, Premium ativo, Premium expirado e emissões distintas |
