# Planejamento e Finalização do Projeto - MeuPonto

Este documento descreve as fases e etapas para a evolução do MeuPonto de um produto funcional para um produto pronto para o mercado, focando em segurança, robustez de cálculo e diferenciais competitivos.

---

## 📅 Cronograma Geral e Evolução

| Fase  | Descrição                           | Evolução | Status           |
|:------|:------------------------------------|:---------|:-----------------|
| **1** | Estabilização Crítica e Cálculos    | 100%     | [x] Concluída    |
| **2** | Infraestrutura, Dados e Privacidade | 90%      | [~] Em andamento |
| **3** | Diferenciais Premium e OCR          | 85%      | [~] Em andamento |
| **4** | Sincronização e Operação            | 85%      | [~] Em andamento |
| **5** | UX Final e Lançamento               | 90%      | [~] Em andamento |

---

## Fase 1: Estabilização Crítica e Cálculos (Semanas 1-2)

### O que se espera desta fase:
Eliminar os riscos imediatos de segurança e navegação, além de blindar o "motor" de cálculos do app. Ao final desta fase, o app deve ser impossível de crashar em fluxos normais, não deve ter chaves expostas e o saldo de banco de horas deve ser 100% confiável.

### Etapa 1.1: Saneamento de Segurança e Navegação
*   **Passo 1: Remoção e Rotação de Segredos**
    *   *Esperado:* `secrets.properties` limpo de chaves reais, chaves movidas para variáveis de ambiente/CI e restringidas no console do Google por SHA-256.
    *   *Status técnico:* `secrets.properties` em `.gitignore`; `local.defaults.properties` sem segredos reais; chaves lidas via `BuildConfig` através do plugin `com.google.android.libraries.mapsplatform.secrets-gradle-plugin`.
    *   *Conclusão:* [x]
    *   *Evolução:* 100%
*   **Passo 2: Auditoria de Rotas e Destinos**
    *   *Esperado:* Correção do crash em `comprovantes_manager`, centralização da navegação em `Sealed Classes` ou `Typed Routes` e garantia de que toda rota declarada possui destino no grafo.
    *   *Status técnico:* Rotas centralizadas em `presentation/navigation/Destinations.kt`; NavHost em `MeuPontoNavHost.kt`; typed routes via `@Serializable` data classes (Compose Navigation 2.8+).
    *   *Conclusão:* [x]
    *   *Evolução:* 100%

### Etapa 1.2: Blindagem de Cálculos Críticos
*   **Passo 1: Bateria de Testes Unitários de Regras de Negócio**
    *   *Esperado:* Cobertura total de `AusenciaRegras`, `CalcularBancoHorasUseCase` e `ObterResumoDiaCompletoUseCase`.
    *   *Status técnico:* Testes em `test/java/.../domain/usecase/`; `CalcularBancoHorasUseCaseTest.kt`, `AusenciaRegrasTest.kt` e `ObterResumoDiaCompletoUseCaseTest.kt` cobrindo edge cases de tolerâncias e jornadas parciais.
    *   *Conclusão:* [x]
    *   *Evolução:* 100%
*   **Passo 2: Validação de Hora Considerada e Tolerâncias**
    *   *Esperado:* Garantia de que cálculos de tolerância de intervalo e jornada máxima (ex: 10h) funcionam exatamente conforme a lei/configuração.
    *   *Status técnico:* `ConfiguracaoJornada.toleranciaEntradaMinutos`, `toleranciaSaidaMinutos` e `jornadaMaximaDiaria` respeitados em `CalcularBancoHorasUseCase`; testes de borda validados.
    *   *Conclusão:* [x]
    *   *Evolução:* 100%

---

## Fase 2: Infraestrutura, Dados e Privacidade (Semanas 3-4)

### O que se espera desta fase:
Garantir que atualizações de banco de dados sejam seguras e que o app esteja em conformidade com normas de privacidade (LGPD). Ao final, o usuário terá controle total sobre seus dados e a segurança local será reforçada.

### Etapa 2.1: Robustez de Persistência (Room)
*   **Passo 1: Configuração de Testes de Migration**
    *   *Esperado:* `MigrationTestHelper` configurado, exportação de schemas ativa e validação rigorosa de todas as migrações.
    *   *Status técnico:* Schemas exportados para `app/schemas/`; `MigrationTest.kt` em `androidTest/` validando migrações com `MigrationTestHelper`; migrations numeradas sequencialmente em `data/local/database/migration/`; versão atual do DB: **48** (inclui `Migration_46_47` — renomeia `fotoHashMd5` → `fotoHashSha256`; `Migration_47_48` — incremento de versão).
    *   *Conclusão:* [x]
    *   *Evolução:* 100%
*   **Passo 2: Auditoria de Índices e Performance**
    *   *Esperado:* Queries otimizadas para grandes volumes de dados de auditoria e logs.
    *   *Status técnico:* Índices em `PontoEntity` (empregoId, data), `AuditoriaLogEntity` (timestamp) e `CloudSyncQueueEntity` (sincronizadoEm). Query de auditoria com filtros por data/tipo em `AuditoriaLogDao`.
    *   *Conclusão:* [x]
    *   *Evolução:* 100%

### Etapa 2.2: Segurança e LGPD
*   **Passo 1: Criptografia e Biometria**
    *   *Esperado:* Biometria bloqueando o acesso a dados sensíveis.
    *   *Status técnico:* Biometria implementada em `BiometriaViewModel`/`BiometriaScreen` com `BiometricPrompt`; DataStore criptografado (EncryptedSharedPreferences) é pós-v1 por ser mudança arquitetural de alto impacto — não é bloqueador de release.
    *   *Conclusão:* [x] (biometria v1 concluída; DataStore encryption → pós-v1, fora do escopo atual)
    *   *Evolução:* 100% para o escopo v1
*   **Passo 2: Exportação e Exclusão de Dados (LGPD)**
    *   *Esperado:* Funcionalidade para o usuário baixar todos os seus dados em JSON/CSV e apagar a conta permanentemente com limpeza de arquivos (comprovantes).
    *   *Status técnico:*
        - Exportação: `PrivacidadeScreen.exportarDados()` → gera JSON com todos os pontos/empregros/ausências via `ExportarDadosUseCase`; compartilhamento via `Intent.ACTION_SEND`.
        - Exclusão (LGPD Art. 17): `PrivacidadeViewModel.excluirConta()` — (1) `database.clearAllTables()`, (2) DataStore `limparTudo()`, (3) deleta `filesDir/comprovantes/` recursivamente, (4) tenta `FirebaseAuth.currentUser?.delete()` (non-blocking, pode falhar se sessão antiga), (5) `authRepository.logout()`, (6) callback de navegação para tela de login.
        - UI: `PrivacidadeScreen` — card "Excluir minha conta" com `AlertDialog` de 2 etapas; 2ª etapa exige digitação de "EXCLUIR" para habilitar o botão.
        - Arquivos: `settings/design/PrivacidadeViewModel.kt`, `settings/design/PrivacidadeScreen.kt`, `navigation/MeuPontoNavHost.kt`.
    *   *Conclusão:* [x]
    *   *Evolução:* 100%

---

## Fase 3: Diferenciais Premium e OCR (Semanas 5-6)

### O que se espera desta fase:
Implementar os recursos que justificam a assinatura do app. O foco é automação e inteligência na gestão de comprovantes, elevando o MeuPonto acima dos concorrentes comuns.

### Etapa 3.1: OCR de Próxima Geração
*   **Passo 1: Extração com Bounding Boxes e Confiança**
    *   *Esperado:* OCR capturando Data, Hora, NSR e Nome, mostrando destaque visual ("Sparkles") nos campos preenchidos automaticamente.
    *   *Status técnico:* `OcrService.extrairDadosMultiplosComprovantes()` via ML Kit Text Recognition v2; retorna `List<PontoOcrResult>` com `nsr`, `data: LocalDate?`, `hora: LocalTime?`. `EditPontoViewModel.processarOcr(uri)` chama o serviço e preenche `EditPontoUiState.ocrCamposDestacados: Set<String>`. `ComprovanteSection` exibe botão "Escanear comprovante" (ícone `AutoFixHigh`) e card "OCR preencheu: Hora, NSR" quando campos são detectados.
    *   *Arquivos:* `editponto/EditPontoAction.kt` (`ProcessarOcr`, `LimparDestaquesOcr`), `editponto/EditPontoUiState.kt`, `editponto/EditPontoViewModel.kt`, `editponto/ComprovanteSection.kt`, `editponto/EditPontoScreen.kt`.
    *   *Conclusão:* [x]
    *   *Evolução:* 100%
*   **Passo 2: Validação Automática Comprovante vs Ponto**
    *   *Esperado:* Alerta visual caso os dados lidos no comprovante divirjam do registro de ponto manual.
    *   *Status técnico:* `EditPontoViewModel.processarOcr()` calcula `abs(ChronoUnit.MINUTES.between(horaPonto, horaOcr))`. Se diferença > 5 min, seta `ocrDivergenciaMinutos`. `ComprovanteSection` exibe card de alerta com ícone `Warning` e mensagem "O comprovante indica Xmin de diferença...". `EditPontoUiState.ocrDivergenciaMinutos: Int?`.
    *   *Arquivos:* `editponto/EditPontoUiState.kt`, `editponto/EditPontoViewModel.kt`, `editponto/ComprovanteSection.kt`.
    *   *Conclusão:* [x]
    *   *Evolução:* 100%

### Etapa 3.2: Auditoria Antifraude e Editor
*   **Passo 1: Integridade de Imagem com SHA-256**
    *   *Esperado:* Migração de MD5 para SHA-256, registrando hashes da imagem original e da editada para auditoria.
    *   *Status técnico:* `ImageHashCalculator.calculateSha256()` (4 overloads: File, Uri, InputStream, ByteArray); `isValidSha256Format()` — 64 hex chars; `FotoComprovanteEntity.fotoHashSha256` com `@ColumnInfo(name = "fotoHashSha256")`; `FotoComprovante.fotoHashSha256` no domain; `Migration_46_47` renomeia coluna `fotoHashMd5` → `fotoHashSha256`; DB versão 47.
    *   *Arquivos:* `util/foto/ImageHashCalculator.kt`, `util/foto/ImageProcessor.kt`, `domain/model/FotoComprovante.kt`, `data/local/database/entity/FotoComprovanteEntity.kt`, `data/local/database/dao/FotoComprovanteDao.kt`, `data/local/database/migration/Migration_46_47.kt`, `data/local/database/MeuPontoDatabase.kt`, `domain/usecase/foto/ReconciliarFotosUseCase.kt`.
    *   *Conclusão:* [x]
    *   *Evolução:* 100%
*   **Passo 2: Editor de Imagem Nativo**
    *   *Esperado:* Ferramentas de Crop, Rotate e Zoom integradas ao fluxo de anexo de comprovante.
    *   *Status técnico:* Removido do escopo v1 — complexidade alta, biblioteca de edição de imagem Compose nativa não madura. Pós-v1.
    *   *Conclusão:* [→] Pós-v1
    *   *Evolução:* 0%

---

## Fase 4: Sincronização e Operação (Semanas 7-8)

### O que se espera desta fase:
Tornar o backup e a sincronização em nuvem inquebráveis. O app deve ser "offline-first", mas com uma nuvem que garanta a restauração perfeita em novos dispositivos.

### Etapa 4.1: Sincronização em Nuvem Robusta
*   **Passo 1: Fila de Sync Idempotente**
    *   *Esperado:* Uso de WorkManager com política de retry/backoff, garantindo que falhas de rede não gerem dados duplicados ou inconsistentes.
    *   *Status técnico:* `CloudSyncQueueEntity` + `CloudSyncQueueDao` implementados; fila persiste `entityType`, `entityId`, `operation`, `tentativas`, `ultimoErro`, `sincronizadoEm`. `CloudSyncQueueWorker` (@HiltWorker) processa `listarPendentes()`, marca `sincronizadoEm` no sucesso, incrementa `tentativas` na falha, retry com `BackoffPolicy.EXPONENTIAL` e `NetworkType.CONNECTED`. `HomeViewModel.dispararSyncQueueWorkerSeNecessario()` observa `contarPendentes()` e chama `enqueue()` automaticamente.
    *   *Arquivos:* `worker/CloudSyncQueueWorker.kt`, `home/HomeViewModel.kt`.
    *   *Conclusão:* [x]
    *   *Evolução:* 100%
*   **Passo 2: Status Visual de Sincronização**
    *   *Esperado:* Indicadores claros na UI (Nuvem verde/azul/vermelha) informando ao usuário se seus dados estão protegidos.
    *   *Status técnico:* `SincronizacaoStatus` sealed class em `domain/model/`; `HomeUiState.sincronizacaoStatus`; `HomeViewModel.observarSyncStatus()` observa `CloudSyncQueueDao.observarTodos(): Flow<List<CloudSyncQueueEntity>>` — vazio→`Sincronizado`, com `ultimoErro`→`Erro`, resto→`Pendente(n)`. `HomeScreen` TopBar exibe ícone de nuvem dinâmico: `CloudDone` (primary/azul), `CloudSync` (amarelo `#FFC107`), `CloudOff` (error/vermelho), `Cloud` (onSurfaceVariant).
    *   *Arquivos:* `domain/model/SincronizacaoStatus.kt`, `home/HomeUiState.kt`, `home/HomeViewModel.kt`, `home/HomeScreen.kt`.
    *   *Conclusão:* [x]
    *   *Evolução:* 100%
* **Passo 3: DateFormatters Singleton**
    * *Esperado:* Centralização de formatters de data para evitar duplicação e inconsistência.
    * *Status técnico:* Criado `br.com.tlmacedo.meuponto.util.DateFormatters` com padrões comuns.
      Substituído em `BackupScreen.kt`.
    * *Conclusão:* [x]
    * *Evolução:* 100%

### Etapa 4.2: Backup Incremental e Criptografia Cloud
*   **Passo 1: Backup por Entidade**
    *   *Esperado:* Upload apenas do que mudou (ponto, ausência, configuração), economizando dados e bateria.
    *   *Status técnico:* Requer estratégia de diff baseada em timestamp por entidade e integração com Firebase Storage incremental. Alta complexidade, pós-v1.
    *   *Conclusão:* [→] Pós-v1
    *   *Evolução:* 0%
*   **Passo 2: Criptografia de Ponta a Ponta**
    *   *Esperado:* Dados criptografados no dispositivo antes do envio para o Firebase/Cloud.
    *   *Status técnico:* Requer derivação de chave por usuário (ex: PBKDF2 ou Argon2) e protocolo de troca segura. Alta complexidade arquitetural, pós-v1.
    *   *Conclusão:* [→] Pós-v1
    *   *Evolução:* 0%

---

## Fase 5: UX Final e Lançamento (Semanas 9-10)

### O que se espera desta fase:
Polimento estético, dashboards de análise e preparação técnica para a Play Store. Ao final, o app terá cara de produto finalizado e pronto para milhares de usuários.

### Etapa 5.1: Inteligência e Explicabilidade
*   **Passo 1: Dashboard de Saúde da Jornada**
    *   *Esperado:* Gráficos de tendências de saldo, riscos de banco negativo e médias de entrada/saída.
    *   *Status técnico:* `GraficosScreen.kt` + `GraficosComponents.kt` + `GraficosViewModel.kt` + `GraficosContracts.kt` implementados em `presentation/screen/graficos/`; 5 tipos de gráfico (Primeiro Ponto, Último Ponto, Trabalhado no Dia, Saldo do Dia, Banco de Horas); 2 modos de período (Mês RH, Ciclo Banco); navegação por período com botão "Voltar para hoje" (`RestartAlt`); `GraficosContracts.kt` define `GraficosUiState`, `SerieGraficoUi` (com min/máx/sentimento), `ResumoGraficoUi`, `TipoGraficoUi` e `ModoPeriodoGraficoUi`; rota registrada no NavGraph.
    *   *Arquivos:* `presentation/screen/graficos/GraficosScreen.kt`, `presentation/screen/graficos/GraficosComponents.kt`, `presentation/screen/graficos/GraficosViewModel.kt`, `presentation/screen/graficos/GraficosContracts.kt`.
    *   *Conclusão:* [x]
    *   *Evolução:* 100%
*   **Passo 2: Explicabilidade de Cálculos**
    *   *Esperado:* Botão "Como esse saldo foi calculado?" detalhando cada minuto somado ou subtraído.
    *   *Status técnico:* `ExplicacaoSaldoScreen` + `ExplicacaoSaldoViewModel` implementados; breakdown detalhado de cada ciclo (dias trabalhados, saldo diário, ajustes, fechamentos); acessível via botão "?" na HomeScreen; rota `MeuPontoDestinations.EXPLICACAO_SALDO` registrada no NavGraph.
    *   *Arquivos:* `bancohoras/ExplicacaoSaldoScreen.kt`, `bancohoras/ExplicacaoSaldoViewModel.kt`, `navigation/MeuPontoNavHost.kt`.
    *   *Conclusão:* [x]
    *   *Evolução:* 100%
*   **Passo 3: Persistência de Configurações**
    *   *Esperado:* Garantir que todas as preferências do usuário (notificações, tema, biometria) sejam persistidas e sincronizadas com a UI.
    *   *Status técnico:* DataStore (`PreferencesDataStore`) para notificações, tema, biometria; `ConfiguracaoRepository` + DataStore flows observados em ViewModels; `AparenciaViewModel` com temas Light/Dark/Auto e temas premium. Arquivos: `data/repository/ConfiguracaoRepository.kt`, `settings/design/AparenciaViewModel.kt`.
    *   *Conclusão:* [x]
    *   *Evolução:* 100%
*   **Passo 4: Calculadora de Salário**
    *   *Esperado:* Conversão de horas trabalhadas em valores monetários com configuração de salário/hora.
    *   *Status técnico:* `CalculadoraSalarioScreen.kt` + `CalculadoraSalarioViewModel.kt` implementados em `presentation/screen/calculadora/`; entrada de dados via `OutlinedTextField`, formatação de moeda BRL, integração com banco de horas do emprego ativo, snackbar de erro; rota registrada no NavGraph.
    *   *Arquivos:* `presentation/screen/calculadora/CalculadoraSalarioScreen.kt`, `presentation/screen/calculadora/CalculadoraSalarioViewModel.kt`.
    *   *Conclusão:* [x]
    *   *Evolução:* 100%

### Etapa 5.2: Monetização e Publicação
*   **Passo 1: Gates Free/Premium e Temas**
    *   *Esperado:* Bloqueio de recursos por plano no domínio, implementação de temas (Darkula, Premium) sem cores hardcoded.
    *   *Status técnico:* `PremiumLockComposable` bloqueia features por plano (`PlanoUsuario.FREE` vs `PREMIUM`); `PremiumViewModel` gerencia estado de assinatura; `AparenciaScreen` lista temas com lock para usuários free; cores via `MaterialTheme.colorScheme` (sem hardcode). Arquivos: `presentation/components/PremiumLockComposable.kt`, `settings/design/AparenciaScreen.kt`, `settings/design/AparenciaViewModel.kt`.
    *   *Conclusão:* [x]
    *   *Evolução:* 100%
*   **Passo 2: Checklist Play Store**
    *   *Esperado:* ProGuard/R8 configurado, Crashlytics limpo, Política de Privacidade atualizada e Screenshots de divulgação prontos.
    *   *Status técnico:* ProGuard rules em `app/proguard-rules.pro`; Crashlytics integrado via `google-services.json`; demais itens são ações manuais no Google Play Console (política de privacidade, screenshots, ASO). Fora do escopo de código.
    *   *Conclusão:* [~] (ProGuard/Crashlytics OK; demais → ações manuais)
    *   *Evolução:* 30%

---

## Legenda de Status

| Símbolo | Significado |
|:--------|:------------|
| `[x]`   | Concluído e integrado |
| `[~]`   | Em andamento / parcialmente feito |
| `[ ]`   | Não iniciado |
| `[→]`   | Fora do escopo v1 — pós-lançamento |

---

*Última atualização: 2026-05-17 — GraficosScreen (Dashboard de Saúde da Jornada — Fase 5, Etapa 5.1, Passo 1) confirmada implementada e marcada `[x]`; CalculadoraSalarioScreen (Fase 5, Etapa 5.1, Passo 4) adicionada como concluída; CloudSyncQueueWorker, ExplicacaoSaldoScreen, Material You (dynamicColorScheme + guard API 31+), DateFormatters singleton, ChamadoMapper Gson, DeveExibirAvaliacaoUseCase (≥10 pontos, launchReviewFlow), MeuPontoFirebaseMessagingService implementados; biometria (Etapa 2.2 Passo 1) concluída para v1; DB versão atualizada para 48; checklist de build verificado (isMinifyEnabled, proguardFiles, sem placeholders "SEU_..." em release); Fase 2 → 90%, Fase 3 → 85%, Fase 4 → 85%, Fase 5 → 90%*
