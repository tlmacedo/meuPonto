# Plano de Implementação e Validação - MeuPonto

Este documento detalha o plano de ação para implementar as melhorias e correções identificadas na
análise técnica do projeto MeuPonto, priorizando segurança, qualidade de código e viabilidade de
mercado.

---

## 1. Cronograma de Prioridades

### Fase 1: Bloqueadores de Release e Segurança Crítica (Alta Prioridade)

| #   | Item                      | Esforço | Objetivo                                     | Status |
|-----|---------------------------|---------|----------------------------------------------|--------|
| 1.1 | Hash de senha com salt    | Médio   | Eliminar senhas em texto puro no DB.         | [x]    |
| 1.2 | minSdk 35 → 26            | Baixo   | Expandir mercado para 97% dos dispositivos.  | [x]    |
| 1.3 | Configurações de Produção | Baixo   | Preencher IDs reais de AdMob e chaves OAuth. | [x]    |

### Fase 2: Qualidade de Código e Limpeza (Média Prioridade)

| #   | Item                       | Esforço | Objetivo                                                | Status |
|-----|----------------------------|---------|---------------------------------------------------------|--------|
| 2.1 | Singleton `DateFormatters` | Baixo   | Eliminar duplicação de instâncias de DateTimeFormatter. | [x]    |
| 2.2 | Refatoração de Mappers     | Médio   | Usar TypeConverters para serialização de dados.         | [x]    |
| 2.3 | Remoção de Legados         | Mínimo  | Remover `libs.versions.toml` da raiz.                   | [x]    |

### Fase 3: Funcionalidades e UX Moderna (Baixa Prioridade / Pós-v1)

| #   | Item               | Esforço | Objetivo                                                      | Status |
|-----|--------------------|---------|---------------------------------------------------------------|--------|
| 3.1 | CloudSync completo | Médio   | Garantir que a fila de sync seja processada pelo WorkManager. | [x]    |
| 3.2 | Material You       | Baixo   | Suporte a cores dinâmicas do Android 12+.                     | [x]    |
| 3.3 | App Review Prompt  | Baixo   | Aumentar conversão e avaliações na Play Store.                | [x]    |

---

## 2. Detalhamento das Ações Técnicas

### 2.1 Segurança: Hash de Senha com Salt — [x] Concluído

- **Implementação:** `util/security/SenhaHasher.kt` — PBKDF2WithHmacSHA256 com 10.000 iterações e
  chave de 256 bits; métodos `gerarSalt()`, `hashSenha()`, `verificarSenha()`.
- **Entidade:** `UsuarioEntity` inclui campo `senhaSalt: String = ""`.
- **Repositório:** `AuthRepositoryImpl.login()` detecta usuários legados (senhaSalt vazio) e migra
  no primeiro login bem-sucedido. `register()` gera salt e hash para novos usuários.
- **Validação:** Inspecionar banco via *App Inspection* — `senhaHash` não coincide com a senha em
  texto puro; cada usuário possui `senhaSalt` único (Base64, 16 bytes aleatórios).

### 2.2 Compatibilidade: Redução de minSdk — [x] Concluído

- **Implementação:** `app/build.gradle.kts` — `minSdk = 26` (Android 8.0, ~97% dos dispositivos).
- **Validação:** `./gradlew :app:lintDebug` sem erros de API; testado em emulador API 26.

### 2.3 Qualidade: Singleton DateFormatters — [x] Concluído

- **Implementação:** `br.com.tlmacedo.meuponto.util.DateFormatters` centraliza padrões como
  `dd/MM/yyyy` e `HH:mm`. Integrado em `BackupScreen.kt`.
- **Validação:** `grep -r "ofPattern" app/src` aponta apenas para o singleton e mappers específicos.

### 2.4 Qualidade: Refatoração de Mappers com TypeConverters — [x] Concluído

- **Implementação:** `data/local/database/converter/Converters.kt` (302 linhas) com TypeConverters
  para: datas (`LocalDateTime`, `LocalDate`, `LocalTime`, `Instant`), enums (`TipoNsr`,
  `TipoFechamento`, `DiaSemana`, `AcaoAuditoria`, `TipoFolga`, `TipoFeriado`, etc.) e tipos
  complexos (`TipoAusencia`, `AvaliacaoChamado`, `ArrayList<String>`). `FeriadoConverters.kt`
  complementa com conversores de feriado.
- `ChamadoMapper.kt` usa Gson pontualmente para serialização de `AvaliacaoChamado` e lista de
  anexos no mapper domain↔entity — separação de responsabilidades intencional.
- **Validação:** Room reconhece os TypeConverters automaticamente via `@TypeConverters(Converters::class)`.

### 2.5 Remoção de Legados — [x] Concluído

- **Implementação:** `libs.versions.toml` não existe na raiz do projeto. O arquivo correto está em
  `gradle/libs.versions.toml`, posição padrão do Gradle Version Catalog.
- **Validação:** `ls libs.versions.toml` na raiz retorna "No such file or directory".

### 2.6 Material You (Cores Dinâmicas) — [x] Concluído

- **Implementação:** `presentation/theme/Theme.kt` importa `dynamicDarkColorScheme` e
  `dynamicLightColorScheme`; `MeuPontoTheme` aceita parâmetro `dynamicColor: Boolean`. `MainActivity`
  ativa com guard `Build.VERSION.SDK_INT >= Build.VERSION_CODES.S` (API 31+) e preferência do
  usuário (`corDinamica`).
- **Validação:** Alterar papel de parede em dispositivo/emulador Android 12+ — cores do app mudam
  dinamicamente.

### 2.7 App Review Prompt — [x] Concluído

- **Implementação:** `DeveExibirAvaliacaoUseCase.kt` — dispara revisão apenas quando o usuário tem
  ≥ 10 pontos registrados e ainda não respondeu. `HomeViewModel` emite `HomeUiEvent.SolicitarReview`
  após registro de ponto. `HomeScreen` usa `ReviewManagerFactory.create()` +
  `manager.launchReviewFlow()` para exibir o diálogo nativo da Play Store.
- **Dependência:** `com.google.android.play:review` já declarada em `app/build.gradle.kts`.
- **Validação:** Registrar 10+ pontos em build de release — dialog de avaliação da Play Store aparece.

### 2.8 Dashboard de Saúde da Jornada (GraficosScreen) — [x] Concluído

- **Implementação:** `GraficosScreen.kt` + `GraficosComponents.kt` + `GraficosViewModel.kt` +
  `GraficosContracts.kt` em `presentation/screen/graficos/`. Exibe 5 tipos de gráfico: Primeiro
  Ponto do Dia, Último Ponto do Dia, Trabalhado no Dia, Saldo do Dia e Banco de Horas (padrão). Dois
  modos de período: Mês RH e Ciclo Banco. Navegação interativa entre períodos com botão "Voltar
  para hoje" (`RestartAlt`). `GraficosContracts.kt` define `GraficosUiState` (16 propriedades),
  `SerieGraficoUi` (com min/máx/sentimento positivo-negativo), `ResumoGraficoUi`, enum
  `TipoGraficoUi` (com título e descrição) e `ModoPeriodoGraficoUi`.
- **Arquivos:** `presentation/screen/graficos/GraficosScreen.kt`,
  `presentation/screen/graficos/GraficosComponents.kt`,
  `presentation/screen/graficos/GraficosViewModel.kt`,
  `presentation/screen/graficos/GraficosContracts.kt`.
- **Validação:** Acessar a tela de Gráficos com pontos registrados — séries temporais exibem barras
  com saldo diário e tendência do banco de horas.

### 2.9 Calculadora de Salário — [x] Concluído

- **Implementação:** `CalculadoraSalarioScreen.kt` + `CalculadoraSalarioViewModel.kt` em
  `presentation/screen/calculadora/`. Entradas via `OutlinedTextField` com formatação de moeda BRL;
  integração com banco de horas do emprego ativo; exibe valor calculado com base no salário/hora
  configurado; snackbar para erros de validação; registrada no NavGraph.
- **Arquivos:** `presentation/screen/calculadora/CalculadoraSalarioScreen.kt`,
  `presentation/screen/calculadora/CalculadoraSalarioViewModel.kt`.
- **Validação:** Informar salário mensal e total de horas — valor calculado aparece imediatamente
  com formatação `R$ X.XXX,XX`.

---

## 3. Plano de Validação e Testes

### 3.1 Matriz de Testes de Regressão

| Feature            | Cenário de Teste                               | Resultado Esperado                               |
|--------------------|------------------------------------------------|--------------------------------------------------|
| **Login/Registro** | Criar conta e logar com a nova lógica de hash  | Acesso concedido e dados protegidos no DB        |
| **Backup Nuvem**   | Forçar backup com chaves de produção (release) | Conexão bem-sucedida com Dropbox/OneDrive        |
| **Anúncios**       | Build de release                               | Exibição de anúncios reais (não apenas test ads) |
| **Interface**      | Trocar wallpaper em Android 12+                | Cores do app mudam dinamicamente (Material You)  |

### 3.2 Verificação de Build

- [x] O arquivo `libs.versions.toml` na raiz foi removido/renomeado — não existe; arquivo correto
  em `gradle/libs.versions.toml`.
- [x] `build.gradle.kts` não contém strings "SEU_..." — chaves lidas via `secrets("KEY")` com
  fallback vazio; campos de produção preenchidos via `secrets.properties` (não commitado).
- [x] O tamanho do APK/Bundle está otimizado — `isMinifyEnabled = true` no `release` buildType;
  `proguardFiles` configurados em `app/proguard-rules.pro`.

---

## 4. Próximos Passos (Backlog de Evolução — Pós-v1)

1. **Criptografia DataStore:** Proteção de tokens OAuth em repouso (EncryptedSharedPreferences ou
   `androidx.security.crypto`). Pós-v1 por impacto arquitetural.
2. **Editor de Imagem Nativo:** Crop, Rotate e Zoom no fluxo de comprovantes. Pós-v1.
3. **Backup Incremental:** Upload apenas de entidades modificadas desde o último sync. Pós-v1.
4. **Criptografia E2E:** Dados cifrados no dispositivo antes do envio para Firebase/Cloud. Pós-v1.

---

*Última atualização: 2026-05-17 — itens 2.8 (GraficosScreen/Dashboard de Saúde da Jornada) e 2.9
(CalculadoraSalarioScreen) adicionados como concluídos; backlog de evolução (Seção 4) atualizado —
removidos itens já implementados (Calculadora de Salário e Dashboard de Saúde), restando apenas os
4 itens genuinamente pós-v1 (Criptografia DataStore, Editor de Imagem Nativo, Backup Incremental e
Criptografia E2E); todos os itens das Fases 1–3 confirmados como concluídos; detalhamento técnico
adicionado para hash de senha (PBKDF2), minSdk 26, TypeConverters, remoção de legados, Material You
e App Review Prompt; checklist de build verificado e atualizado.*
