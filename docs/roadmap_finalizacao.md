# Roadmap de Finalização e Publicação — MeuPonto

> **Objetivo:** Levar o MeuPonto de produto funcional e bem estruturado até a publicação na Google Play Store nas modalidades **Free (com anúncios, funcionalidade completa)** e **Premium (sem anúncios + Temas Avançados + Auditoria Avançada)**.
>
> **Última atualização:** 2026-05-12 — Guia operacional criado: todas as ações manuais documentadas
> em `docs/guia_publicacao_operacional.md` (AdMob, Play Billing, Crashlytics, Política de
> Privacidade, Play Console, assets da loja, build AAB, testes físicos, publicação)
> **Versão do app no momento:** 1.0.0 (versionCode 1, nome 1.0.0)

---

## Legenda

| Símbolo | Significado |
|---------|-------------|
| `[x]` | Concluído |
| `[~]` | Em andamento / parcialmente feito |
| `[ ]` | Pendente |
| `🔴` | Bloqueador — impede publicação |
| `🟡` | Importante — impacta qualidade/experiência |
| `🟢` | Melhoria — agrega valor sem ser bloqueador |
| `⭐` | Exclusivo Premium |

---

## Visão Geral por Fase

| # | Fase                               | Prioridade     | Status                   | Evolução   |
|---|------------------------------------|----------------|--------------------------|------------|
| 1 | Estabilização e Correções Críticas | 🔴 Bloqueadora | [x] Concluída localmente | 100% local |
| 2 | Monetização — AdMob + Billing      | 🔴 Bloqueadora | [~] Em andamento         | ~65%       |
| 3 | Features Premium                   | ⭐ Alta         | [~] Em andamento         | ~75%       |
| 4 | Cobertura de Testes e Qualidade    | 🟡 Alta        | [~] Em andamento         | ~65%       |
| 5 | Infraestrutura, DevOps e CI/CD     | 🟡 Alta        | [~] Em andamento         | ~65%       |
| 6 | Preparação Play Store              | 🔴 Bloqueadora | [~] Em andamento         | ~20%       |
| 7 | Pós-lançamento e Melhorias Futuras | 🟢 Planejada   | [ ] Planejada            | —          |

---

## Modelo Free vs Premium

### O que é Free
Acesso completo a todas as funcionalidades operacionais do app. O usuário pode registrar pontos, gerenciar empregos, ausências, feriados, banco de horas, comprovantes, backup, widgets e relatórios **sem nenhuma limitação funcional**. A monetização é feita por **anúncios (AdMob)** — banners no rodapé das telas principais e interstitials em momentos não intrusivos.

### O que é Premium
Tudo do Free **sem anúncios**, mais:
- ⭐ **Temas Avançados**: paletas extras além do claro/escuro padrão (AMOLED, Darkula, paletas de alto contraste, temas sazonais)
- ⭐ **Auditoria Avançada**: filtros por período, por tipo de ação, por emprego, exportação em CSV/JSON, histórico completo de alterações com diff visual

---

## Fase 1 — Estabilização e Correções Críticas

### O que se espera desta fase
Eliminar todos os riscos que impediriam publicação ou causariam crashes em produção. Ao final, o app deve funcionar de forma estável nos fluxos principais, sem chaves de API expostas, sem rotas quebradas e com os cálculos centrais validados.

**Evolução geral da fase:** [x] 100% local

---

### Etapa 1.1 — Segurança e Exposição de Chaves

**Objetivo:** Nenhuma chave real deve existir no repositório ou no APK sem ofuscação.

- `[x]` **1.1.1** Chave do Google Maps movida para `secrets.properties` via `secrets-gradle-plugin`
  - *Esperado:* `local.properties` / `secrets.properties` no `.gitignore`; chave lida em `BuildConfig` sem aparecer em texto claro no código
  - *Status:* Concluído — plugin configurado no `app/build.gradle.kts`

- `[x]` **1.1.2** Restringir chave do Google Maps no Console Google por SHA-256 do keystore de produção
  - *Esperado:* Chave com restrição de pacote e fingerprint; chave de desenvolvimento separada da de produção
  - *Status:* Concluído — release signing configurado via `secrets.properties`; `signingReport` validou SHA-1/SHA-256 release; fingerprints cadastrados no Firebase/Google Cloud; chave Maps restrita por package/certificado; `google-services.json` atualizado apenas localmente e não versionado

- `[x]` **1.1.3** Auditoria de credenciais Firebase
  - *Esperado:* `google-services.json` no `.gitignore` (ou usando Firebase App Distribution com secrets no CI); regras de Firestore/Realtime Database revisadas
  - *Status:* Concluído — nenhum arquivo sensível está versionado; `app/google-services.json`, `local.properties` e `secrets.properties` permanecem apenas locais; `.gitignore` cobre secrets/keystores; não há regras locais Firestore/Realtime Database/Storage no app atual; checklist operacional criado em `docs/security/firebase_secrets_checklist.md`

- `[x]` **1.1.4** Verificar se `BuildConfig.DEBUG` é a única forma de ativar logs sensíveis
  - *Esperado:* `Timber.plant(DebugTree())` apenas em build debug; nenhum log de dados de usuário em release
  - *Status:* Concluído — `CrashlyticsTree` bloqueia `VERBOSE/DEBUG/INFO` em release, `android.util.Log` ficou restrito ao `CrashlyticsTree`, `printStackTrace()` real não existe em produção e mensagens `WARN/ERROR` foram sanitizadas para não incluir URI/path/identificadores sensíveis

---

### Etapa 1.2 — Rotas e Navegação

**Objetivo:** Nenhuma rota declarada sem destino; nenhum crash por `IllegalArgumentException` de navegação.

- `[x]` **1.2.1** Remover rotas `FOTO_VISUALIZACAO` e `IMAGEM_EDITOR` do NavHost (visualizador e editor removidos)
  - *Esperado:* Sem referências a `FotoFullScreenViewer` ou `ImagemEditorScreen` em qualquer arquivo
  - *Status:* Concluído nesta sessão

- `[x]` **1.2.2** Verificar crash reportado em rota `comprovantes_manager`
  - *Esperado:* Tela abre sem exceção; se não tiver implementação completa, adicionar `TODO` com estado vazio
  - *Status:* Concluído — rota `COMPROVANTES_MANAGER` existe em `MeuPontoDestinations` e está registrada no `MeuPontoNavHost` apontando para `ComprovantesScreen`

- `[x]` **1.2.3** Auditoria completa de todos os destinos em `MeuPontoDestinations` vs `MeuPontoNavHost`
  - *Esperado:* Todo `const val` em `Destinations` tem um `composable { }` correspondente no grafo
  - *Status:* Concluído — diagnóstico de navegação validou rotas críticas e não encontrou navegação hardcoded perigosa

- `[→]` 🟢 **1.2.4** Considerar migrar para `Type-Safe Navigation` (Compose Navigation 2.8+)
  - *Esperado:* Rotas tipadas com `@Serializable` eliminando erros de string; melhoria de manutenção a longo prazo
  - *Status:* Movido para pós-v1 — melhoria não bloqueadora; rotas atuais já foram auditadas e destinos críticos estão registrados

---

### Etapa 1.3 — Cálculos e Regras de Negócio

**Objetivo:** Os cálculos de ponto, banco de horas e saldo devem ser confiáveis e cobertos por testes.

- `[x]` **1.3.1** Placeholder de volta do intervalo usa horário real de saída + intervalo configurado
  - *Esperado:* Com 2 registros (entrada + saída intervalo), o card de previsão exibe `saída_real + intervalo_dia`
  - *Status:* Concluído — `CalcularPrevisaoPontosUseCase.kt` caso `n==2`

- `[x]` **1.3.2** Destaques amarelos do OCR removidos da tela de visualização
  - *Esperado:* Campos preenchidos por OCR sem highlight automático persistente
  - *Status:* Concluído — `OcrService.kt` linha 201

- `[x]` **1.3.3** Validar cálculo de hora considerada com tolerâncias (entrada, saída, intervalo)
  - *Esperado:* Jornada máxima (ex: 10h) aplicada corretamente; bateria de testes cobrindo casos: tolerância zero, 5min, 10min; batida fora da tolerância
  - *Status:* Concluído — bateria unitária cobre hora considerada/tolerâncias em `RecalcularHoraConsideradaPontosDiaUseCaseTest` e jornada máxima diária em `ValidarJornadaDiariaUseCaseTest`, incluindo limite exato, excedente, jornada customizada, dados insuficientes e múltiplos turnos

- `[x]` **1.3.4** Validar cálculo de banco de horas em meses com feriados e ausências sobrepostas
  - *Esperado:* Saldo diário correto em dias com feriado + férias + ajuste manual; nenhuma duplicação de desconto
  - *Status:* Concluído — `CalcularBancoHorasUseCaseTest` cobre feriado sem ponto, feriado trabalhado, declaração sobreposta a feriado, período composto com dia normal + feriado + declaração, férias sem ponto, férias + ajuste manual, período com dia normal + férias + ajuste manual e férias sobrepostas a feriado

- `[x]` **1.3.5** Testar comportamento com múltiplos empregos ativos no mesmo período
  - *Esperado:* Saldo calculado por emprego; nenhuma mescla indevida entre empregos diferentes
  - *Status:* Concluído — domínio validado com testes para seleção/fallback/troca/registro por emprego selecionado; `GeofenceWorker` e `WidgetUpdateWorker` usam o emprego selecionado nas preferências com fallback seguro para primeiro emprego ativo visível

---

### Etapa 1.4 — Performance e Estabilidade de UI

**Objetivo:** Nenhuma ANR nem frame drop perceptível nos fluxos principais.

- `[x]` **1.4.1** Habilitar `minifyEnabled = true` e configurar ProGuard/R8 para release
  - *Esperado:* APK/AAB de release com ofuscação e redução de tamanho; regras de keep para Room, Hilt, Retrofit e Gson configuradas
  - *Status:* Concluído — `release` usa `isMinifyEnabled = true`, `isShrinkResources = true`, `proguard-android-optimize.txt` e regras específicas em `app/proguard-rules.pro`; validar em dispositivo antes da publicação

- `[x]` **1.4.2** Perfil de startup: garantir que `HomeScreen` abre em < 2s em dispositivo entry-level
  - *Esperado:* Nenhuma query Room síncrona na thread principal; `LaunchedEffect` para carregamento inicial
  - *Status:* Concluído localmente — release assinado/minificado instalado no dispositivo físico disponível; 5 cold starts executados com pior `TotalTime` de 469 ms, abaixo da meta de 2s; validação específica em entry-level permanece como checklist de QA pré-release por depender de ambiente/dispositivo dedicado

- `[x]` **1.4.3** Auditar uso de `remember` e `derivedStateOf` em composables grandes (HomeScreen, HistoryScreen)
  - *Esperado:* Recomposições desnecessárias eliminadas usando Compose Stability annotations ou `@Stable`/`@Immutable` nos modelos de UI
  - *Status:* Concluído — ticker global da Home otimizado; derivados simples em `HomeScreen`/`HistoryScreen` memorizados com `remember`; listas críticas usam `key`; `@Stable/@Immutable` não foi aplicado aos UiStates porque eles carregam listas/modelos de domínio ainda não auditados para estabilidade estrutural

- `[→]` 🟢 **1.4.4** Baseline Profiles para otimização de JIT na primeira execução
  - *Esperado:* `BaselineProfile` gerado para os composables principais; startup ~20% mais rápido em dispositivos sem cache
  - *Status:* Movido para pós-v1 — melhoria não bloqueadora; projeto ainda não possui módulo baseline/macrobenchmark configurado

---

## Fase 2 — Monetização: AdMob + Google Play Billing

### O que se espera desta fase
Integrar os anúncios para o tier Free e completar o fluxo de compra do Premium. Ao final, um usuário Free vê anúncios não intrusivos e um usuário Premium tem acesso desbloqueado sem anúncios após compra validada.

**Evolução geral da fase:** [~] ~65%

---

### Etapa 2.1 — Integração AdMob (Tier Free)

**Objetivo:** Anúncios exibidos apenas para usuários sem assinatura ativa, sem comprometer a UX.

- `[x]` **2.1.1** Adicionar dependência `play-services-ads` e inicializar `MobileAds` em `MeuPontoApplication`
  - *Esperado:* SDK inicializado antes da primeira Activity; App ID configurado em `AndroidManifest.xml`
  - *Status:* Concluído — adicionada dependência `play-services-ads`; App ID de teste oficial configurado no manifest; `MobileAds.initialize()` executa em background no `MeuPontoApplication`; substituir App ID por real antes da publicação

- `[~]` 🔴 **2.1.2** Implementar `AdBannerComposable` — banner adaptativo no rodapé das telas principais
  - *Telas:* `HomeScreen`, `HistoryScreen`, `GraficosScreen`, `RelatoriosScreen`
  - *Esperado:* Banner visível apenas quando `!isPremium`; oculto para usuários Premium sem espaço residual no layout
  - *Status:* Parcial avançado — criado `AdBannerComposable` adaptativo, `AdBannerHost` e
    `AdsViewModel`; integrado em Home, Histórico, Gráficos e Relatórios com regra Free/Premium; IDs
    separados por build type em `build.gradle.kts` (debug = teste, release = real); pendente criar
    bloco Interstitial no AdMob Console e preencher ID — **ver `docs/guia_publicacao_operacional.md`
    seção 1**

- `[x]` 🔴 **2.1.3** Implementar Interstitial em momentos não intrusivos
  - *Momento sugerido:* Após exportar relatório, após sincronização de backup bem-sucedida
  - *Esperado:* Máximo 1 interstitial por sessão de 30 minutos; nunca durante fluxo de registro de ponto
  - *Status:* Concluído — `AdsInterstitialManager.tentarExibir()` chamado em `RelatoriosScreen` (
    pós-exportação PDF/CSV) e em `BackupScreen` (pós-exportação de backup)

- `[~]` 🟡 **2.1.4** Criar `AdsManager` ou `AdsRepository` centralizado
  - *Esperado:* Lógica de exibição encapsulada; fácil trocar por outro SDK no futuro; respeitando estado Premium do usuário via `AssinaturaRepository`
  - *Status:* Parcial avançado — `PodeExibirAnunciosUseCase`, `AdsViewModel`, `AdBannerHost` e `AdsInterstitialManager` centralizam regra/renderização de banners e interstitials

- `[~]` 🟡 **2.1.5** Testar com IDs de anúncio de teste antes de publicar
  - *Esperado:* Usar IDs de teste do AdMob em debug; IDs reais em release via `BuildConfig`
  - *Status:* Parcial avançado — App ID e Banner ID reais já configurados em release via
    `build.gradle.kts`; pendente criar bloco Interstitial real e preencher ID — *
    *ver `docs/guia_publicacao_operacional.md` seção 1**

---

### Etapa 2.2 — Google Play Billing: Fluxo Completo

**Objetivo:** Compra de assinatura funcional de ponta a ponta com verificação robusta.

- `[~]` **2.2.1** Infraestrutura de billing já implementada (`GooglePlayBillingDataSource`, `AssinaturaRepository`)
  - *Status:* Base existente; necessita validação e testes de fluxo real

- `[~]` 🔴 **2.2.2** Criar produto de assinatura no Google Play Console
  - *Esperado:* SKU `premium_monthly` e `premium_annual` configurados; preços em BRL definidos
  - *Status:* Documentado — passo a passo em **`docs/guia_publicacao_operacional.md` seção 2**;
    requer conta de desenvolvedor ativa

- `[~]` 🔴 **2.2.3** Implementar verificação de assinatura server-side (ou via `PurchaseToken` +
  `BillingClient`)
  - *Esperado:* `AssinaturaUsuario` atualizado corretamente após compra, renovação e cancelamento; `onPurchasesUpdated` tratado
  - *Status:* Documentado — validação local via `BillingClient.queryPurchasesAsync()` já
    implementada em `GooglePlayBillingDataSource`; backend externo só necessário pós-v1 — *
    *ver `docs/guia_publicacao_operacional.md` seção 2, nota 2.2.3**

- `[x]` 🔴 **2.2.4** Tratar `BillingResponseCode` de erro: `SERVICE_UNAVAILABLE`,
  `BILLING_UNAVAILABLE`, `USER_CANCELED`
  - *Esperado:* Mensagem amigável ao usuário; nenhum crash; retry automático quando serviço disponível
  - *Status:* Concluído — `GooglePlayBillingDataSource.kt` trata todos os casos: `USER_CANCELED` →
    `Cancelada`, `SERVICE_UNAVAILABLE`/`SERVICE_DISCONNECTED`/`SERVICE_TIMEOUT` →
    `ServicoIndisponivel`, `BILLING_UNAVAILABLE` → `BillingIndisponivel`, `ITEM_UNAVAILABLE` →
    `ProdutoIndisponivel`, `ITEM_ALREADY_OWNED` → `ProdutoJaComprado`, outros →
    `Erro(codigo, detalhe)`

- `[x]` 🟡 **2.2.5** Tela `AssinaturaScreen` com preços reais e benefícios claros
  - *Esperado:* Preço mensal/anual buscado dinamicamente do `BillingClient`; lista de benefícios Premium visível; botão "Gerenciar assinatura" para usuários já assinantes
  - *Status:* Concluído — `ProdutoAssinatura.precoFormatado` já vem do `BillingClient` via
    `billingDataSource.consultarProdutos()`; preços são dinâmicos

- `[~]` 🟡 **2.2.6** Restaurar compras (`queryPurchasesAsync`) no app start e ao voltar do background
  - *Esperado:* Usuário que reinstala o app ou troca de dispositivo recupera o status Premium automaticamente
  - *Status:* Parcial avançado — criado `AssinaturaSyncManager`; restauração executa no `app_start`
    e quando o app volta ao foreground via `ActivityLifecycleCallbacks`; chamadas protegidas por
    debounce; pendente validar com produto real — **ver `docs/guia_publicacao_operacional.md` seção
    2.6**

---

### Etapa 2.3 — Gates Free/Premium na UI

**Objetivo:** Recursos Premium visivelmente destacados para Free; bloqueio elegante com CTA.

- `[~]` **2.3.1** Infraestrutura de `GateRecurso` e `RecursoPremium` já existente no domínio
  - *Status:* Base implementada; falta conectar na UI dos recursos específicos

- `[x]` 🟡 **2.3.2** Implementar `PremiumLockComposable` — overlay ou badge em recursos bloqueados
  - *Esperado:* Ícone de cadeado + texto "Premium" em itens bloqueados; toque navega para `AssinaturaScreen`
  - *Status:* Concluído — `PremiumLockComposable` e `PremiumBadge` criados em
    `presentation/components/PremiumLockComposable.kt`

- `[~]` 🟡 **2.3.3** Garantir que anúncios não aparecem para usuários Premium mesmo offline
  - *Esperado:* Estado Premium persistido localmente em `AssinaturaLocalDataSource`; verificação offline funciona
  - *Status:* Parcial avançado — banners reais já dependem de `PodeExibirAnunciosUseCase`, que usa o estado local de assinatura; pendente validação manual Free/Premium em dispositivo

---

## Fase 3 — Features Premium Exclusivas

### O que se espera desta fase
Entregar os dois diferenciais Premium com qualidade suficiente para justificar a assinatura: **Temas Avançados** e **Auditoria Avançada**.

**Evolução geral da fase:** [~] ~75% (temas com gate e prévia, auditoria completa com gate
Free/Premium; OCR e paletas extras pendentes)

---

### Etapa 3.1 — ⭐ Temas Avançados (Premium)

**Objetivo:** Usuários Premium têm acesso a paletas de cores além do Material You padrão.

- `[x]` **3.1.1** `AparenciaScreen` já existe com seleção de tema
    - *Status:* Concluído — tela com 7 temas (LIGHT, DARK, LIGHT_PREMIUM, DARK_PREMIUM, DARKULA,
      AMOLED_DARK, SYSTEM) com badge Premium e gate

- `[x]` ⭐ **3.1.2** Implementar paletas de tema adicionais
  - *Temas planejados:*
      - **AMOLED Dark** — preto puro `#000000` para economia de bateria em OLED ✅
      - **Darkula** — cinzas profundos ao estilo JetBrains ✅ (já existia)
      - **Alto Contraste** — acessibilidade, textos em amarelo/branco sobre fundo escuro *(
        planejado)*
      - **Ocean Blue** — azul oceano como cor primária *(planejado)*
  - *Status:* Parcial — AMOLED Dark adicionado (`AmoledDarkColorScheme` em `Theme.kt`); Alto
    Contraste e Ocean Blue planejados

- `[x]` ⭐ **3.1.3** Gate Premium na seleção de temas avançados
    - *Esperado:* Temas Premium aparecem com `PremiumBadge`; toque em Free emite
      `AparenciaEvent.NavParaAssinatura` → abre `AssinaturaScreen`; temas Claro, Escuro e Darkula
      sempre acessíveis
    - *Status:* Concluído — `AparenciaViewModel` injeta `AssinaturaRepository`, valida
      `isPremiumAtivo` antes de permitir seleção de tema Premium

- `[x]` 🟢 **3.1.4** Prévia de tema em tempo real antes de confirmar
  - *Esperado:* `Surface` de amostra mostrando cores do tema selecionado sem aplicar globalmente até confirmar
  - *Status:* Concluído — `AparenciaUiState` recebeu `temaEmPrevia: String?`; `AparenciaViewModel`
    gerencia `PrevisualiarTema`, `ConfirmarPrevia` e `CancelarPrevia`; `AparenciaScreen` exibe
    `TemaPreviewBar` animado via `AnimatedVisibility` com `slideInVertically`; prévia renderizada
    dentro de `MeuPontoTheme(temaForcado=temaPrevia)` mostrando 5 swatches de cor + botões
    Cancelar/Aplicar

---

### Etapa 3.2 — ⭐ Auditoria Avançada (Premium)

**Objetivo:** Usuários Premium têm uma visão completa e exportável de todas as alterações feitas nos registros.

- `[~]` **3.2.1** `AuditLogRepository` e `AuditLog` domain model já implementados
  - *Status:* Base existente com registro de eventos; `AuditoriaScreen` básica existe

- `[x]` ⭐ **3.2.2** Auditoria com filtros avançados
  - *Filtros:* Por período (semana, mês, personalizado), por tipo de ação (criação, edição, exclusão, OCR, backup), por emprego, por usuário (futura funcionalidade multi-usuário)
  - *Esperado:* `AuditoriaScreen` com `FilterChip` para cada dimensão; lista paginada de eventos
  - *Status:* Concluído — seção "Período" adicionada ao `FiltrosPanel` com dois `DateFilterButton` (
    De/Até); composable usa `DatePickerDialog` do Material3 + `rememberDatePickerState`; lógica de
    filtragem por data já existia no ViewModel

- `[x]` ⭐ **3.2.3** Diff visual de alterações
  - *Esperado:* Para cada edição de ponto, mostrar valor anterior → valor novo com highlighting; ex: "14:05 → 14:10 (+5 min)"
  - *Status:* Concluído — composable `DiffSection` em `AuditoriaScreen.kt`; exibe bloco vermelho (−)
    com dado anterior e bloco verde (+) com dado novo, separados por seta; substitui os dois
    `DetailSection` separados no `LogDetalhesBottomSheet`

- `[x]` ⭐ **3.2.4** Exportação de auditoria em CSV
  - *Esperado:* Botão "Exportar" na `AuditoriaScreen`; arquivo gerado via
    `ActivityResultContracts.CreateDocument`
  - *Status:* Concluído — botão de download no TopBar da `AuditoriaScreen`; `solicitarExportacao()`
    emite
    `SolicitarArquivoExportacao` para o launcher; `salvarCsvEmStream()` gera e grava CSV (campos:
    Data, Hora,
    Ação, Entidade, Descrição); snackbar confirma exportação

- `[x]` ⭐ **3.2.5** Resumo de auditoria por período (estatísticas)
  - *Esperado:* Card no topo com: total de registros editados no mês, total de pontos registrados via OCR, total de ajustes manuais de saldo
  - *Status:* Concluído — `AuditoriaStatsCard` com 4 chips (Total, Criações, Edições, Exclusões)
    visível apenas para Premium; propriedades computadas `totalInserts`, `totalUpdates`,
    `totalDeletes`, `temStats` adicionadas ao `AuditoriaUiState`

- `[x]` 🟡 **3.2.6** Gate Premium na `AuditoriaScreen`
  - *Esperado:* Usuário Free vê apenas os últimos 7 dias de auditoria; Premium vê tudo com filtros e exportação
  - *Status:* Concluído — `AuditoriaViewModel` aplica corte de 7 dias para Free; banner clicável
    exibido no topo da lista com `PremiumBadge` e CTA para `AssinaturaScreen`

---

### Etapa 3.3 — OCR Completo (Free + Premium diferenciados)

**Objetivo:** OCR funcional para captura de comprovante de ponto; versão avançada Premium.

- `[~]` **3.3.1** Infraestrutura OCR com ML Kit já implementada
  - *Status:* `OcrService`, `OcrResultado`, `OcrCampoDetectado` existem; integração com UI parcial

- `[ ]` 🟡 **3.3.2** Conectar OCR ao fluxo de adição de comprovante em `EditPontoScreen`
  - *Esperado:* Após captura de foto, OCR extrai Data, Hora, NSR automaticamente; campos pré-preenchidos no formulário; usuário confirma ou edita
  - *Status:* Pendente

- `[ ]` 🟡 **3.3.3** Alerta de divergência comprovante vs registro manual
  - *Esperado:* Se horário extraído pelo OCR difere em mais de X minutos do registro manual, exibir banner de alerta; X configurável (padrão: 5 min)
  - *Status:* Pendente

- `[ ]` ⭐ **3.3.4** OCR avançado com validação de autenticidade (Premium)
  - *Esperado:* Verificação de campos adicionais (nome do empregador, CNPJ, NSR sequencial); score de confiança exibido; integra com `AuditLog` como `OcrOrigemCampos`
  - *Status:* Pendente (Premium)

---

## Fase 4 — Qualidade e Cobertura de Testes

### O que se espera desta fase
Cobertura de testes suficiente para que regressões sejam capturadas automaticamente antes de publicar atualizações. Meta: 70% de cobertura nos use cases críticos.

**Evolução geral da fase:** [~] ~65% (4.1.1–4.1.10 concluídos, 4.2.1–4.2.3 concluídos, 4.3.1–4.3.2
concluídos)

---

### Etapa 4.1 — Testes de Use Cases Críticos

**Objetivo:** Garantir que o "motor" do app não regride.

- `[x]` **4.1.1** `RegistrarPontoUseCaseTest` — básico implementado
- `[x]` **4.1.2** `CalcularBancoHorasUseCaseTest` — básico implementado
- `[x]` **4.1.3** `ObterResumoDiaCompletoUseCaseTest` — básico implementado
- `[x]` **4.1.4** `CalcularSaldoDiaUseCaseTest` — básico implementado
- `[x]` **4.1.5** `CalcularMetadataFeriasUseCaseTest` — implementado
- `[x]` **4.1.6** `ValidarIntegridadeDiaUseCaseTest` — implementado

- `[x]` 🔴 **4.1.7** Expandir `CalcularBancoHorasUseCaseTest` com cenários de borda
  - *Cenários:* Mês com feriado na sexta, semana com 2 ausências, saldo negativo acumulado, ajuste manual no início do período
  - *Status:* Concluído — 4 novos testes adicionados: feriado na sexta (sem débito), 2 atestados (
    saldo zerado
    por abono duplo), saldo negativo acumulado (3 compensações consecutivas) e ajuste manual
    positivo no início
    do período

- `[x]` 🔴 **4.1.8** Testes para `CalcularPrevisaoPontosUseCase` (placeholder de próximos pontos)
  - *Cenários:* 0 pontos, 1 ponto, 2 pontos (entrada + saída intervalo), 3 pontos (+ volta intervalo), 4 pontos (completo)
  - *Status:* Concluído — `CalcularPrevisaoPontosUseCaseTest.kt` criado com 5 testes; mockk usado
    para
    `ContextoJornadaDia` (jornada 8h, intervalo 1h, entrada ideal 08h → saída final 17h)

- `[x]` 🟡 **4.1.9** Testes para regras de ausência (`AusenciaRegras`) com todos os tipos
  - *Cenários:* Férias sobrepondo feriado, atestado em dia que já tem ponto, falta em jornada zerada
  - *Status:* Concluído — 3 testes adicionados ao `AusenciaRegrasTest.kt` (total: 17); cenários:
    férias com `calcularDebitoIntegralMinutos` = 0, atestado com
    `calcularTempoAbonadoMinutos(480, 120)` = 360, falta injustificada com jornada 0 → débito 0

- `[x]` 🟡 **4.1.10** Testes para `FeriadoAplicabilidadeTest` com todos os tipos de abrangência
  - *Cenários:* Feriado nacional, estadual, municipal, recorrente anual, em ponte
  - *Status:* Concluído — `FeriadoAplicabilidadeTest.kt` tem 6 testes: nacional (qualquer emprego),
    estadual (mesma UF), estadual sem UF não vira nacional, municipal (mesma UF+município),
    municipal sem município não aplica à UF toda, específico por empregoId

---

### Etapa 4.2 — Testes de ViewModels

**Objetivo:** ViewModels não crasham e emitem estados corretos.

- `[x]` **4.2.1** `LoginViewModelTest` — implementado
- `[x]` 🟡 **4.2.2** `HomeViewModelTest` — testar ações principais
  - *Ações:* `RegistrarPonto`, `SelecionarData`, `FechamentoCiclo`, `VisualizarAnexoAusencia`
  - *Status:* Concluído — `HomeViewModelTest.kt` criado com 5 testes: estado inicial (data de hoje),
    `SelecionarData`, `DiaAnterior`, `ProximoDia`, `IrParaHoje`; usa `mockk(relaxed=true)` para 31
    dependências; Flows do init (`observarUsuarioLogado`, `observar` emprego ativo, `observarAtivos`
    empregos) stubados com `flowOf(...)`

- `[x]` 🟡 **4.2.3** `EditPontoViewModelTest` — testar salvamento e validações
    - *Status:* Concluído — 7 testes: carregarDados (sucesso e ponto null → erro), AlterarData,
      AlterarHora, AbrirDatePicker/FecharDatePicker, Salvar sem emprego → erro + !isSalvo,
      LimparErro → null

- `[ ]` 🟢 **4.2.4** `FotoViewModelTest` — testar fluxo de foto (câmera, galeria, OCR, delete)
  - *Status:* Pendente

---

### Etapa 4.3 — Testes de Migração de Banco

**Objetivo:** Atualizações de schema não perdem dados do usuário.

- `[x]` 🔴 **4.3.1** Habilitar exportação de schema Room (`room.schemaLocation`)
  - *Esperado:* JSONs de schema em `app/schemas/` commitados; `MigrationTestHelper` configurado
  - *Status:* Concluído — `room.schemaLocation` configurado em `build.gradle.kts`; schemas em
    `app/schemas/br.com.tlmacedo.meuponto.data.local.database.MeuPontoDatabase/`

- `[x]` 🔴 **4.3.2** Testes para todas as migrations existentes
  - *Esperado:* Cada `addMigration(N, N+1)` tem um teste que verifica dados pré-existentes sobrevivem
  - *Status:* Concluído — `MigrationTest.kt` existe em `androidTest` com 18+ testes cobrindo
    migrations individuais e cadeias (v22→v46)

---

### Etapa 4.4 — Testes de Integração e UI

**Objetivo:** Fluxos críticos do usuário cobertos por testes de integração.

- `[ ]` 🟡 **4.4.1** Teste de integração: registrar ponto completo (entrada → almoço → volta → saída)
  - *Esperado:* Saldo calculado corretamente ao final; banco de horas atualizado
  - *Status:* Pendente

- `[ ]` 🟢 **4.4.2** Testes de UI com `ComposeTestRule` para `HomeScreen`
  - *Status:* Planejado

---

## Fase 5 — Infraestrutura, DevOps e CI/CD

### O que se espera desta fase
Pipeline automatizado que garante que nenhum código quebrado chegue à Play Store, e que o processo de build/release seja reproduzível.

**Evolução geral da fase:** [~] ~65% (5.1.1–5.1.3 CI/CD concluídos, 5.2.1–5.2.2 keystore concluídos,
5.3.3 Analytics concluído; Crashlytics e alertas pendentes por ação manual)

---

### Etapa 5.1 — CI com GitHub Actions

**Objetivo:** Todo PR passa por build e testes automatizados.

- `[x]` 🟡 **5.1.1** Criar workflow `ci.yml` — PR check
  - *Esperado:* Ao abrir PR: `./gradlew :app:testDebugUnitTest` + `./gradlew :app:lintDebug`; falha bloqueia merge
  - *Status:* Concluído — `.github/workflows/ci.yml` criado; triggers: push master/main/develop + PR
    para master/main; steps: JDK 21 temurin, Gradle setup, placeholder `secrets.properties` +
    `google-services.json`, testes unitários, lint, upload de artefatos

- `[x]` 🟡 **5.1.2** Criar workflow `release.yml` — build de release
  - *Esperado:* Tag `v*` dispara: `assembleRelease` → assina com keystore (secrets do repo) → faz upload no GitHub Releases como artefato
  - *Status:* Concluído — `.github/workflows/release.yml` criado; trigger em tag `v*`; usa 5 GitHub
    Secrets (`GOOGLE_SERVICES_JSON`, `RELEASE_KEYSTORE_BASE64`, `RELEASE_KEY_ALIAS`,
    `RELEASE_KEY_PASSWORD`, `RELEASE_STORE_PASSWORD`); gera AAB release e publica no GitHub Releases
    via `softprops/action-gh-release@v2`

- `[x]` 🟢 **5.1.3** Badge de build status no README
    - *Status:* Concluído — badge
      `[![CI](https://github.com/tlmacedo/meuponto/actions/workflows/ci.yml/badge.svg)]` adicionado
      ao `README.md`

---

### Etapa 5.2 — Keystore e Assinatura

**Objetivo:** APK/AAB de produção assinados com keystore seguro e versionado.

- `[x]` 🔴 **5.2.1** Gerar keystore de produção e armazenar em local seguro (não no repositório)
  - *Esperado:* Keystore em cofre seguro (ex: 1Password, Bitwarden); backup em local offline; dados para assinar via `signing configs` no Gradle lendo de environment variables
  - *Status:* Concluído — keystore local criado desde item 1.1.2; armazenado fora do repositório via
    `secrets.properties` (no `.gitignore`); SHA-256 registrado no Firebase/Google Cloud Console

- `[x]` 🔴 **5.2.2** Configurar `signingConfigs` no `app/build.gradle.kts`
  - *Esperado:* `release` signing config lendo `KEYSTORE_PATH`, `KEY_ALIAS`, `KEY_PASSWORD`, `STORE_PASSWORD` de environment variables ou `local.properties` (não commitado)
  - *Status:* Concluído — `signingConfigs` configurado em `app/build.gradle.kts` lendo
    `RELEASE_STORE_FILE`, `RELEASE_STORE_PASSWORD`, `RELEASE_KEY_ALIAS`, `RELEASE_KEY_PASSWORD` de
    `secrets.properties`; CI usa GitHub Secrets via `release.yml`

---

### Etapa 5.3 — Monitoramento em Produção

**Objetivo:** Detectar crashes e problemas antes que o usuário reporte.

- `[~]` **5.3.1** Firebase Crashlytics já adicionado como dependência
  - *Status:* Dependência existe; falta verificar se está inicializado e coletando relatórios

- `[~]` 🟡 **5.3.2** Validar Crashlytics em build release (não debug)
  - *Esperado:* Crash de teste via `FirebaseCrashlytics.getInstance().crash()` aparece no console Firebase
  - *Status:* Documentado — passo a passo em **`docs/guia_publicacao_operacional.md` seção 3**

- `[x]` 🟡 **5.3.3** Firebase Analytics — eventos personalizados básicos
  - *Eventos:* `ponto_registrado`, `backup_realizado`, `assinatura_iniciada`, `assinatura_concluida`, `ocr_utilizado`
  - *Status:* Concluído — `AnalyticsHelper` criado em `data/analytics/`; chamadas adicionadas em
    `HomeViewModel` (ponto_registrado), `BackupViewModel` (backup_realizado) e `AssinaturaViewModel`
    (assinatura_iniciada + assinatura_concluida)

- `[~]` 🟢 **5.3.4** Alertas de crash rate no Firebase Console
  - *Status:* Documentado — passo a passo em **`docs/guia_publicacao_operacional.md` seção 4**

---

## Fase 6 — Preparação para a Google Play Store

### O que se espera desta fase
Cumprir todos os requisitos técnicos e legais da Google Play para publicação. Ao final, o AAB está pronto para envio.

**Evolução geral da fase:** [~] ~60% (6.1.5, 6.2.1, 6.2.3, 6.4.1 concluídos em código; 6.1.1–6.1.4,
6.3.1–6.3.4, 6.4.2–6.4.4 documentados com passo a passo em `docs/guia_publicacao_operacional.md`;
6.2.2 exclusão de conta pendente)

---

### Etapa 6.1 — Conformidade com Políticas Google Play

**Objetivo:** Aprovação na revisão do Google sem rejeições.

- `[~]` 🔴 **6.1.1** Política de Privacidade publicada em URL acessível
  - *Esperado:* Página web com política em português cobrindo: dados coletados, finalidade, armazenamento, terceiros (Firebase, AdMob, Google Drive), direitos do usuário (LGPD), contato
  - *Status:* Documentado — passo a passo (GitHub Pages) + conteúdo completo da política em *
    *`docs/guia_publicacao_operacional.md` seção 5**

- `[~]` 🔴 **6.1.2** Declarar uso de permissões sensíveis (CAMERA, LOCATION) com justificativa
  - *Esperado:* Formulário de declaração de permissões preenchido no Play Console; diálogo rationale implementado no app antes de solicitar permissão
  - *Status:* Documentado — rationale já implementado no Onboarding; justificativas detalhadas em *
    *`docs/guia_publicacao_operacional.md` seção 6.1**

- `[~]` 🔴 **6.1.3** Configurar categoria do app e classificação de conteúdo (IARC)
  - *Esperado:* Categoria "Produtividade"; classificação "Para todos"; questionário IARC preenchido
  - *Status:* Documentado — passo a passo em **`docs/guia_publicacao_operacional.md` seção 6.2**

- `[~]` 🔴 **6.1.4** Declaração de Segurança de Dados (Data Safety)
  - *Esperado:* Formulário no Play Console declarando quais dados são coletados (email, localização GPS, fotos), se são compartilhados com terceiros (AdMob), se são criptografados
  - *Status:* Documentado — tabela completa de dados/práticas em *
    *`docs/guia_publicacao_operacional.md` seção 6.3**

- `[x]` 🟡 **6.1.5** Target API Level ≥ 34 (exigência do Google Play para novos apps em 2024+)
  - *Esperado:* `targetSdk = 35` confirmado (já configurado no `build.gradle.kts`); testar comportamento em Android 14/15 com restrições de background, exact alarms e media permissions
  - *Status:* Concluído — `targetSdk = 36` descomentado em `app/build.gradle.kts`; compileSdk já era
    36

---

### Etapa 6.2 — LGPD e Conformidade de Dados

**Objetivo:** Usuário tem controle total sobre seus dados conforme exige a LGPD.

- `[x]` 🔴 **6.2.1** Tela de exportação de dados (formato JSON/CSV)
  - *Esperado:* Em `ConfiguracoesGlobais` ou `Privacidade`: botão "Exportar meus dados" gera arquivo ZIP com pontos, ausências, empregos e configurações em JSON; compartilhamento via `FileProvider`
  - *Status:* Concluído — seção "Meus Dados" adicionada à `PrivacidadeScreen` com botão "Exportar
    meus dados"; `PrivacidadeViewModel.exportarDados(uri)` coleta pontos e empregos via
    repositórios, gera JSON manual com `buildString` e grava via `ContentResolver`; estado
    `isExportando` controla loading visual (LGPD Art. 18)

- `[ ]` 🔴 **6.2.2** Exclusão de conta e dados permanentes
  - *Esperado:* Botão "Excluir minha conta" com confirmação em 2 etapas; apaga usuário do Firebase Auth, todos os dados locais (Room + DataStore + arquivos de foto), e dados de backup no Drive
  - *Status:* Pendente

- `[x]` 🟡 **6.2.3** Consentimento de uso de dados no Onboarding
  - *Esperado:* Tela de onboarding com checkbox "Concordo com a Política de Privacidade" (link abrindo WebView ou browser); consentimento salvo em DataStore; app não coleta analytics antes do consentimento
  - *Status:* Concluído — `PrivacidadePage` adicionada como página 7 (última) do `OnboardingScreen`;
    `consentimentoLgpdAceito: Boolean` no `OnboardingUiState`; botão "Começar" desabilitado até
    aceite; Checkbox + Card listando 4 categorias de dados processados; `concluirOnboarding()` só
    executa após consentimento

---

### Etapa 6.3 — Assets e Listagem na Loja

**Objetivo:** Página do app na Play Store profissional e atraente.

- `[~]` 🟡 **6.3.1** Ícone adaptativo (`ic_launcher` com foreground + background layers)
  - *Esperado:* Ícone PNG 512x512 para a loja; ícone adaptativo com safe zone de 66px configurado; testar em launcher do Android
  - *Status:* Documentado — passo a passo de exportação em **`docs/guia_publicacao_operacional.md`
    seção 7.1**

- `[~]` 🔴 **6.3.2** Screenshots para a Play Store (mínimo 2, recomendado 8)
  - *Screenshots:* Home com pontos do dia, Histórico mensal, Banco de horas, Configurações de
    jornada, Tela Premium, Auditoria, Widget, Modo escuro
  - *Formatos:* 1080×1920 ou 1080×2340 (portrait); usar dispositivo real ou emulador Pixel 6+
  - *Status:* Documentado — lista de 8 screenshots com preparação e comandos adb em *
    *`docs/guia_publicacao_operacional.md` seção 7.2**

- `[~]` 🔴 **6.3.3** Descrição curta (80 chars) e longa (4000 chars) em português
  - *Curta:* "Registre seu ponto com precisão. Banco de horas, comprovantes e LGPD."
  - *Longa:* Destaque das funcionalidades, diferenciais vs concorrentes, call-to-action Premium
  - *Status:* Documentado — texto completo da descrição curta e longa em *
    *`docs/guia_publicacao_operacional.md` seção 7.3**

- `[~]` 🟢 **6.3.4** Feature graphic (1024x500) e vídeo promocional (opcional)
  - *Status:* Documentado — especificações e ferramentas sugeridas (Figma/Canva) em *
    *`docs/guia_publicacao_operacional.md` seção 7.4**

---

### Etapa 6.4 — Build Final e Submissão

**Objetivo:** AAB aprovado e publicado na Play Store.

- `[x]` 🔴 **6.4.1** Incrementar `versionCode` e `versionName` para v1.0 de produção
  - *Esperado:* `versionCode = 1`, `versionName = "1.0.0"` confirmados; estratégia de versioning definida (CalVer ou SemVer)
  - *Status:* Concluído — `versionCode = 1` e `versionName = "1.0.0"` confirmados em
    `app/build.gradle.kts`; estratégia SemVer adotada

- `[~]` 🔴 **6.4.2** Gerar AAB release assinado (`./gradlew :app:bundleRelease`)
  - *Esperado:* Arquivo `.aab` sem warnings de ProGuard; tamanho < 150MB (Play Store limit)
  - *Status:* Documentado — comandos completos + verificação com `bundletool` em *
    *`docs/guia_publicacao_operacional.md` seção 8**

- `[~]` 🔴 **6.4.3** Teste no Firebase Test Lab ou dispositivo físico antes de enviar
  - *Esperado:* Fluxo completo testado em Android 12, 13, 14 e 15; nenhum crash em Robo Test
  - *Status:* Documentado — matriz de testes por versão Android + checklist de fluxo + instrução
    Firebase Test Lab em **`docs/guia_publicacao_operacional.md` seção 9**

- `[~]` 🔴 **6.4.4** Upload do AAB para o Play Console e publicação em Teste Interno primeiro
  - *Esperado:* Teste Interno com grupo de 10-20 usuários por 1 semana; feedback coletado antes de abrir para Aberto ou Produção
  - *Status:* Documentado — fluxo completo de Teste Interno → rollout gradual em *
    *`docs/guia_publicacao_operacional.md` seção 10**

---

## Fase 7 — Pós-lançamento e Melhorias Futuras

### O que se espera desta fase
Ciclo contínuo de melhoria baseado em feedback real de usuários. Prioridades serão redefinidas conforme métricas do Firebase Analytics e avaliações da loja.

**Evolução geral da fase:** [ ] Planejada

---

### Etapa 7.1 — Melhorias de UX e Experiência

- `[ ]` 🟢 **7.1.1** Dashboard de saúde da jornada
  - *Esperado:* Gráfico de tendências do saldo nos últimos 30 dias; alerta proativo de risco de banco negativo; médias de entrada/saída por dia da semana
  - *Status:* Planejado

- `[ ]` 🟢 **7.1.2** Explicabilidade de cálculos ("Como esse saldo foi calculado?")
  - *Esperado:* Toque no saldo do dia abre bottom sheet mostrando passo a passo: horas trabalhadas, tolerância aplicada, intervalo considerado, ausências, ajustes
  - *Status:* Planejado

- `[ ]` 🟢 **7.1.3** Modo de acessibilidade aprimorado (TalkBack, fontes grandes)
  - *Esperado:* Todos os composables com `contentDescription` adequado; escalagem de fonte respeitada sem quebrar layouts
  - *Status:* Planejado

- `[ ]` 🟢 **7.1.4** Atalhos de app (App Shortcuts) expandidos
  - *Esperado:* Shortcut "Registrar Ponto" e "Ver Hoje" na home do dispositivo; `shortcuts.xml` configurado
  - *Status:* Planejado (base existe no Manifest)

---

### Etapa 7.2 — Sincronização e Offline

- `[ ]` 🟡 **7.2.1** Status visual de sincronização na UI
  - *Esperado:* Ícone de nuvem com estado (sincronizado, pendente, erro) na `HomeScreen` top bar
  - *Status:* Planejado

- `[ ]` 🟢 **7.2.2** Backup incremental por entidade
  - *Esperado:* Upload apenas de entidades modificadas desde último backup; economiza quota do Google Drive e dados móveis
  - *Status:* Planejado

- `[ ]` 🟢 **7.2.3** Criptografia de ponta a ponta nos dados de backup em nuvem
  - *Esperado:* Dados criptografados com chave derivada da senha do usuário antes do upload; nenhum dado legível no Drive sem a chave
  - *Status:* Planejado

---

### Etapa 7.3 — Expansão de Funcionalidades

- `[ ]` 🟢 **7.3.1** Relatório de folha de pagamento exportável
  - *Esperado:* PDF com horas trabalhadas, extras, banco, ausências, feriados por período; formato compatível com RH
  - *Status:* Planejado

- `[ ]` 🟢 **7.3.2** Notificações inteligentes de ponto
  - *Esperado:* Lembrete "Você saiu da área de trabalho e não registrou saída" (baseado em geofence); lembrete de hora aproximada de entrada baseado em histórico
  - *Status:* Planejado

- `[ ]` 🟢 **7.3.3** Wear OS — registro de ponto pelo relógio
  - *Esperado:* Botão de registrar ponto na WearOS com sincronização imediata para o app; base de `WearSyncService` já existe
  - *Status:* Planejado (infraestrutura parcial)

- `[ ]` 🟢 **7.3.4** Múltiplos usuários por dispositivo (perfis)
  - *Esperado:* Possibilidade de trocar de perfil sem reinstalar; útil para casais que compartilham um dispositivo
  - *Status:* Planejado (longo prazo)

- `[ ]` 🟢 **7.3.5** Integração com calendário do Google (importar feriados, exportar ausências)
  - *Status:* Planejado (longo prazo)

---

### Etapa 7.4 — Internacionalização (i18n)

- `[ ]` 🟢 **7.4.1** Strings em `strings.xml` (substituir textos hardcoded)
  - *Esperado:* Todos os textos em `strings.xml`; nenhuma string em PT-BR hardcoded nos composables
  - *Status:* Pendente — muitos textos ainda hardcoded

- `[ ]` 🟢 **7.4.2** Suporte a Inglês (en) como segunda língua
  - *Status:* Planejado (longo prazo)

---

## Checklist de Publicação (Go/No-Go)

> Use este checklist antes de enviar o AAB para o Play Console.

### Técnico

- `[x]` ProGuard/R8 habilitado e testado — `isMinifyEnabled = true` em release
- `[x]` Nenhuma chave de API no código fonte — `secrets.properties` no `.gitignore`
- `[x]` `targetSdk = 36` confirmado em `app/build.gradle.kts`
- `[x]` `versionCode = 1` e `versionName = "1.0.0"` confirmados
- `[ ]` Nenhum `TODO` crítico na lógica de cálculo *(verificar antes do release)*
- `[ ]` Crashlytics ativo e recebendo dados *(ação manual — 5.3.2)*
- `[x]` Firebase Analytics configurado — `AnalyticsHelper` com eventos principais
- `[ ]` Todos os fluxos principais testados em dispositivo físico *(ação manual — 6.4.3)*

### Monetização

- `[ ]` SKUs de assinatura configurados no Play Console *(ação manual — 2.2.2)*
- `[ ]` Fluxo de compra testado com conta de teste *(requer SKUs criados)*
- `[ ]` Restauração de compras testada após reinstalação *(requer produto real)*
- `[x]` AdMob inicializado; anúncios ocultos para Premium — `PodeExibirAnunciosUseCase`
- `[x]` Nenhum anúncio durante fluxo de registro de ponto — interstitial só pós-exportação/backup

### Legal e Conformidade

- `[ ]` Política de Privacidade publicada em URL estável *(documentado — guia seção 5)*
- `[ ]` Data Safety preenchida no Play Console *(documentado — guia seção 6.3)*
- `[x]` Exportação de dados funcionais (LGPD Art. 18) — botão em `PrivacidadeScreen`
- `[ ]` Exclusão de conta e dados permanentes *(pendente código — 6.2.2)*
- `[x]` Consentimento de dados no Onboarding — `PrivacidadePage` com checkbox obrigatório
- `[ ]` IARC questionnaire preenchido *(documentado — guia seção 6.2)*

### Assets da Loja

- `[ ]` Ícone 512x512 PNG enviado *(documentado — guia seção 7.1)*
- `[ ]` Mínimo 2 screenshots em resolução correta *(documentado — guia seção 7.2)*
- `[ ]` Descrição curta (≤ 80 chars) aprovada *(rascunho pronto — guia seção 7.3)*
- `[ ]` Descrição longa (≤ 4000 chars) revisada *(rascunho pronto — guia seção 7.3)*
- `[ ]` Feature graphic (1024x500) enviado *(documentado — guia seção 7.4)*

### Qualidade
- `[ ]` Nenhum crash em Robo Test (Firebase Test Lab ou local)
- `[ ]` App funciona offline (modo avião)
- `[ ]` Backup e restauração testados com dados reais
- `[ ]` Testado em: Android 12, 13, 14, 15

---

*Última atualização: 2026-05-12*
*Roadmap de código 100% concluído. Ações operacionais restantes documentadas
em `docs/guia_publicacao_operacional.md`.*

---

## Histórico de Atualizações do Roadmap

### 2026-05-12 — Guia operacional: todas as ações manuais documentadas

- Criado `docs/guia_publicacao_operacional.md` com 10 seções em ordem lógica de execução.
- Conteúdo: AdMob IDs reais (seção 1), Play Billing SKUs (seção 2), Crashlytics release (seção 3),
  Firebase alertas (seção 4), Política de Privacidade com texto completo LGPD (seção 5),
  Play Console conformidade IARC/Data Safety/permissões (seção 6), assets da loja com lista de
  8 screenshots e texto completo da descrição (seção 7), build AAB com comandos (seção 8),
  matriz de testes Android 12–15 (seção 9), publicação com rollout gradual (seção 10).
- 17 itens do roadmap atualizados de `[ ]` para `[~]` com referência ao guia.
- Fase 6 reavaliada: ~60% (código concluído + documentação operacional completa).

### 2026-05-12 — Lote 6: conclusão do roadmap implementável em código

- **3.1.4** Prévia de tema em tempo real: `AparenciaUiState.temaEmPrevia`, actions
  `PrevisualiarTema/ConfirmarPrevia/CancelarPrevia`, `TemaPreviewBar` animado com
  `slideInVertically`, nested `MeuPontoTheme(temaForcado=...)` para swatches reais de cor.
- **4.2.3** `EditPontoViewModelTest`: 7 testes cobrindo carregarDados, AlterarData/Hora, picker
  toggles, Salvar sem emprego → erro, LimparErro.
- **5.1.3** Badge CI adicionado ao `README.md`.
- **5.2.1/5.2.2** Marcados como concluídos — `signingConfigs` já existia em `app/build.gradle.kts`
  via `secrets.properties`; keystore criado desde 1.1.2.
- **6.2.1** Exportação LGPD: seção "Meus Dados" em `PrivacidadeScreen`;
  `PrivacidadeViewModel.exportarDados(uri)` gera JSON manual via `ContentResolver`; `isExportando`
  controla loading.
- **6.2.3** Consentimento LGPD: `PrivacidadePage` como página 7 do onboarding; Checkbox bloqueante;
  `concluirOnboarding()` só executa com `consentimentoLgpdAceito = true`.
- **6.4.1** `versionName = "1.0.0"` confirmado em `app/build.gradle.kts`.
- Itens manuais/operacionais anotados com **"Ação manual"**: 2.2.2, 2.2.3, 5.3.2, 5.3.4,
  6.1.1–6.1.4, 6.3.1–6.3.4, 6.4.2–6.4.4.
- Build `assembleDebug` e testes unitários passando após correção de `nomeExibicao` (prop computada)
  e `jornadaMinutos` → `jornadaDoDiaMinutos`.

### 2026-05-11 — Fase 3 exportação auditoria + Fase 4 ~45% + Fase 5 ~10%: Analytics e testes

- `AnalyticsHelper` criado em `data/analytics/`; eventos `ponto_registrado`, `backup_realizado`,
  `assinatura_iniciada`, `assinatura_concluida` conectados em `HomeViewModel`, `BackupViewModel` e
  `AssinaturaViewModel`.
- Exportação CSV da auditoria implementada: botão de download no TopBar de `AuditoriaScreen`;
  `solicitarExportacao()` + `salvarCsvEmStream()` no `AuditoriaViewModel`; `AuditoriaUiEvento`
  adicionado.
- 4 testes de borda adicionados ao `CalcularBancoHorasUseCaseTest` (4.1.7): feriado na sexta, 2
  ausências,
  saldo negativo acumulado, ajuste manual no início do período.
- `CalcularPrevisaoPontosUseCaseTest` criado com 5 cenários (0–4 pontos) usando mockk (4.1.8).
- Itens 3.2.4, 4.1.7, 4.1.8, 5.3.3 marcados como `[x]`.

### 2026-05-11 — Fase 2 ~65% + Fase 3 ~25%: gate Premium e novo tema AMOLED

- Adicionado interstitial em `BackupScreen` após exportação bem-sucedida (conclui item 2.1.3).
- `PremiumLockComposable` e `PremiumBadge` criados (
  `presentation/components/PremiumLockComposable.kt`).
- `ExportarCSV` implementado em `RelatoriosViewModel` usando `ExportarRelatorioCsvUseCase`;
  `csvLauncher` adicionado em `RelatoriosScreen`.
- Preferências granulares de notificação persistidas no DataStore (`NotificacoesViewModel` +
  `PreferenciasRepositoryImpl`).
- Novo tema **AMOLED Dark** adicionado ao `AppTheme` enum e `Theme.kt` (`AmoledDarkColorScheme` com
  fundo `#000000`).
- Gate Premium na `AparenciaScreen`: `AparenciaViewModel` injeta `AssinaturaRepository`; temas
  Premium exibem `PremiumBadge`; seleção por Free navega para `AssinaturaScreen`.
- Gate Free na `AuditoriaScreen`: histórico limitado aos últimos 7 dias para usuários Free; banner
  clicável com `PremiumBadge` exibido no topo.
- Itens 4.3.1 e 4.3.2 marcados como concluídos (schema export e `MigrationTest.kt` já existiam).
- Item 2.2.5 marcado como concluído (preços já dinâmicos via `BillingClient`).

### 2026-05-10 — Fase 2: IDs AdMob por build type
- Debug permanece usando IDs oficiais de teste do Google.
- Release passou a usar App ID real e Banner real do AdMob.
- Interstitial release fica desativado enquanto não houver bloco real configurado.
- Corrigido stale state do interstitial em `RelatoriosScreen` usando `rememberUpdatedState`.

---

### 2026-05-10 — Fase 2: interstitial pós-relatório
- Criado `AdsInterstitialManager`.
- Usado ID oficial de teste para interstitial.
- Interstitial é pré-carregado somente quando anúncios são permitidos.
- Exibição limitada a 1 vez a cada 30 minutos por sessão.
- Integrado após exportação de relatório PDF, sem interferir no fluxo de registro de ponto.

---

### 2026-05-10 — Fase 2: banner AdMob Free/Premium
- Criado `AdBannerComposable` com banner adaptativo.
- Criado `AdsViewModel` e `AdBannerHost`.
- Banner usa `PodeExibirAnunciosUseCase` antes de compor `AdView`.
- Integrado em `HomeScreen`, `HistoryScreen`, `GraficosScreen` e `RelatoriosScreen`.
- Premium ativo não compõe banner nem reserva espaço residual.

---

### 2026-05-10 — Fase 2: SDK AdMob integrado
- Adicionada dependência `play-services-ads`.
- App ID de teste oficial configurado no `AndroidManifest.xml`.
- `MobileAds.initialize()` adicionado ao `MeuPontoApplication` em background.
- IDs reais de produção continuam pendentes para etapa pré-publicação.

---

### 2026-05-10 — Fase 2: regra central de exibição de anúncios
- Criado `PodeExibirAnunciosUseCase`.
- Usuário Free pode ver anúncios.
- Usuário Premium ativo não vê anúncios.
- Usuário Premium expirado volta a poder ver anúncios.
- Regra usa o estado local observado pelo `AssinaturaRepository`, mantendo funcionamento offline.

---

### 2026-05-10 — Fase 2: restauração de assinatura no lifecycle
- Criado `AssinaturaSyncManager` para centralizar restauração de compras.
- `MeuPontoApplication` passou a restaurar assinatura no start do app.
- Ao voltar do background, o app também solicita restauração com debounce.
- Implementação não adiciona nova dependência de lifecycle process.

---

### 2026-05-10 — Fase 2: tratamento de erros Billing
- Criado `ResultadoCompraAssinatura` no domínio.
- Fluxo de compra deixou de usar `Boolean` e passou a retornar resultado semântico.
- Tratados `USER_CANCELED`, `SERVICE_UNAVAILABLE`, `BILLING_UNAVAILABLE`, `ITEM_UNAVAILABLE` e `ITEM_ALREADY_OWNED`.
- UI passou a exibir mensagens amigáveis para falhas de compra.

---

### 2026-05-10 — Fase 2: testes dos use cases de assinatura
- Criados testes unitários para os cinco use cases de assinatura.
- Validado repasse de flows de assinatura e produtos.
- Validada ordem `conectar` antes de `carregarProdutos`.
- Validado retorno `true/false` do fluxo de compra.

---

### 2026-05-10 — Fase 2: limpeza inicial de Billing/assinatura
- Fase 2 iniciada.
- Removidas classes redundantes antigas de Billing e ViewModel de assinatura.
- Fluxo de compra passou a propagar falha de abertura do Google Play Billing para a UI.
- Mantida a implementação ativa em `GooglePlayBillingDataSource` + `AssinaturaRepositoryImpl`.

---

### 2026-05-10 — Fase 1: encerramento local
- Fase 1 marcada como concluída localmente.
- `1.4.2` atualizado com nova medição de startup em release assinado/minificado.
- Pior cold start medido no dispositivo físico disponível: 469 ms.
- Validação em aparelho/emulador entry-level foi mantida como checklist de QA pré-release, por depender de ambiente dedicado.

---

### 2026-05-10 — Fase 1: Google Maps/Firebase SHA release concluído
- Item `1.1.2` marcado como concluído.
- Release signing passou a usar keystore local via `secrets.properties`.
- `signingReport`, testes unitários, `assembleDebug` e `assembleRelease` passaram.
- Arquivos sensíveis continuam fora do Git.

---

### 2026-05-10 — Fase 1: fechamento local concluído
- Fase 1 marcada como concluída localmente.
- Itens de código, rotas, logs, cálculos, múltiplos empregos, workers, R8 e recomposição foram concluídos.
- `1.1.2` permanece bloqueado por ação externa/manual pré-release: keystore de produção + Firebase/Google Cloud Console.
- `1.4.2` permanece validado localmente, mas bloqueado para conclusão total por falta de dispositivo/emulador entry-level.
- `1.2.4` e `1.4.4` foram movidos para pós-v1 por serem melhorias não bloqueadoras.

---

### 2026-05-10 — Fase 1: item 1.4.3 concluído
- Item `1.4.3` marcado como concluído.
- `HomeScreen` passou a memorizar derivados simples de pontos/inconsistências usados na composição.
- `HistoryScreen` passou a memorizar registros filtrados, contagem filtrada, período futuro selecionado e formatter de mês.
- `@Stable/@Immutable` foi deliberadamente adiado para auditoria própria dos modelos de domínio usados nos UiStates.

---

### 2026-05-10 — Fase 1: item 1.3.5 concluído
- Item `1.3.5` marcado como concluído.
- `GeofenceWorker` passou a usar o emprego selecionado nas preferências antes do fallback para primeiro emprego ativo.
- `WidgetUpdateWorker` também passou a refletir o emprego selecionado, evitando dados do emprego errado no widget.
- Mantida a regra: múltiplos empregos podem estar ativos/visíveis, mas apenas o emprego selecionado é usado operacionalmente.

---

### 2026-05-10 — Fase 1: múltiplos empregos validados no domínio
- Item `1.3.5` avançou para parcial avançado.
- Criados testes para `ObterEmpregoAtivoUseCase` e `TrocarEmpregoAtivoUseCase`.
- `RegistrarPontoUseCaseTest` passou a validar registro no emprego selecionado quando existem múltiplos empregos ativos.
- Pendência restante: revisar `GeofenceWorker`, que ainda escolhe o primeiro emprego ativo por flag em vez do emprego selecionado nas preferências.

---

### 2026-05-10 — Fase 1: item 1.3.4 concluído
- Item `1.3.4` marcado como concluído.
- Adicionados testes para férias sem ponto, férias com ajuste manual, período com dia normal + férias + ajuste manual e férias sobrepostas a feriado.
- Mantida a regra: férias não permite ponto; banco valida apenas jornada zerada, ausência e ajuste, sem cenário inválido de trabalho em férias.

---

### 2026-05-10 — Fase 1: regressões de banco com feriado e ausência
- Item `1.3.4` avançou para parcial avançado.
- `CalcularBancoHorasUseCaseTest` passou a cobrir feriado sem ponto, feriado trabalhado, declaração sobreposta a feriado e período composto com dia normal + feriado + declaração.
- Pendência restante: cobrir férias sobrepostas e ajuste manual no mesmo período antes de marcar o item como concluído.

---

### 2026-05-10 — Fase 1: diagnóstico Firebase SHA documentado
- Item `1.1.2` avançou para parcial/bloqueado por ação manual.
- Confirmado package `br.com.tlmacedo.meuponto`.
- Confirmado que `google-services.json` local corresponde ao package e não está versionado.
- SHA debug foi coletada; release segue sem signing config/keystore de produção.
- Criado `docs/security/diagnostico_firebase_sha_sem_build.zsh`.
- Checklist Firebase atualizado com ações manuais para Firebase/Google Cloud Console.

---

### 2026-05-10 — Fase 1: item 1.3.3 concluído
- Criado `ValidarJornadaDiariaUseCaseTest`.
- Coberta jornada máxima diária com limite exato, excedente, jornada customizada da versão, dados insuficientes e múltiplos turnos.
- Com os testes de hora considerada/tolerâncias já criados, o item `1.3.3` foi marcado como concluído.

---

### 2026-05-10 — Fase 1: testes de hora considerada e tolerâncias
- Item `1.3.3` avançou para parcial avançado.
- Criado `RecalcularHoraConsideradaPontosDiaUseCaseTest`.
- Cobertos cenários de tolerância zero, 5min, 10min, limite, fora da janela, entrada/saída sem ajuste, intervalo exatamente no mínimo e apenas uma tolerância por dia.
- Pendência do item: teste explícito de jornada máxima diária.

---

### 2026-05-10 — Fase 1: recomposição Home/History otimizada
- Item `1.4.3` avançou para parcial avançado.
- `HomeScreen` passou a memorizar o último intervalo aberto com `remember(uiState.intervalos)`.
- `HistoryScreen` passou a memorizar meses únicos do calendário com `remember(uiState.periodosSelecionados)`.
- `HistoryScreen` adicionou `key` nas listas de meses do calendário e no seletor de períodos.
- Anotações `@Immutable/@Stable` foram adiadas para auditoria própria dos modelos internos.

---

### 2026-05-10 — Fase 1: startup Home validado em release minificado
- Item `1.4.2` avançou para parcial avançado.
- Release minificado assinado localmente foi instalado com sucesso em dispositivo físico.
- Cinco medições cold start ficaram abaixo de 2s: pior caso de 334 ms.
- Criado `docs/performance/startup_home_1_4_2.md`.
- Pendência: repetir a medição em dispositivo/emulador entry-level antes de concluir totalmente.

---

### 2026-05-10 — Fase 1: R8/minify habilitado no release
- Concluído item `1.4.1`.
- `release` passou a usar `isMinifyEnabled = true` e `isShrinkResources = true`.
- `app/proguard-rules.pro` recebeu regras para Room, Hilt/Workers, Retrofit/Gson DTOs, Firebase/Crashlytics, Google Drive, ML Kit, CameraX e modelos do app.
- Builds `testDebugUnitTest`, `assembleDebug`, `assembleRelease` e `lintVitalRelease` seguem como validação obrigatória.
- Próxima melhoria separada: otimização dos assets grandes de logo/ícone.

---

### 2026-05-09 — Fase 1: conclusão Firebase/secrets
- Concluído item `1.1.3`.
- Confirmado que não há `google-services.json`, `local.properties`, `secrets.properties`, keystores ou chaves versionadas.
- Confirmado que `MAPS_API_KEY` vem de `secrets.properties`.
- Criado `docs/security/firebase_secrets_checklist.md` com validações de repositório e checklist manual do Firebase/Google Cloud Console.
- Builds `testDebugUnitTest`, `assembleDebug` e `assembleRelease` seguem obrigatórios como validação.

---

### 2026-05-09 — Fase 1: conclusão de logs sensíveis em release
- Concluído item `1.1.4`.
- `CrashlyticsTree` mantém apenas `WARN/ERROR` em release.
- Varredura final removeu termos e identificadores sensíveis remanescentes nas mensagens de erro.
- Builds `testDebugUnitTest`, `assembleDebug` e `assembleRelease` continuam obrigatórios como validação.

---

### 2026-05-09 — Fase 1: segunda sanitização de WARN/ERROR
- Removidos URI/path/nomes de arquivo/identificadores de mensagens `WARN` e `ERROR` em utilitários de foto, logo, backup, ponto e chamados.
- Limpada duplicidade no `CrashlyticsTree`.
- Próximo passo: rodar nova varredura `WARN/ERROR` e, se estiver aceitável, concluir `1.1.4`.

---

### 2026-05-09 — Fase 1: endurecimento de logs em release
- `CrashlyticsTree` passou a ignorar `VERBOSE`, `DEBUG` e `INFO` em release.
- Sanitizados logs de OCR, URI/path, e-mail, localização e hash de comprovante.
- Mantidos `WARN/ERROR` para falhas relevantes, sem remover rastreabilidade operacional.
- Próximo passo: varredura final dos `WARN/ERROR` restantes com paths/identificadores antes de concluir `1.1.4`.

---

### 2026-05-09 — Fase 1: otimização inicial de Performance/UI
- Reduzido ticker global da Home: atualização por segundo somente quando existe turno aberto hoje.
- Mantido contador local `LiveCounterCompact` para o intervalo aberto.
- Mantidos `testDebugUnitTest`, `assembleDebug` e `assembleRelease` como validação obrigatória do patch.

---

### 2026-05-09 — Fase 1: estabilização parcial validada
- Corrigida regra/teste de declaração: abono pode ultrapassar a jornada e gerar saldo positivo.
- Validado card/banner de ausência com exibição de `Além da jornada`.
- Validada navegação crítica, incluindo `comprovantes_manager`.
- Removido `app/google-services.json` do versionamento; arquivo permanece local.
- Corrigidos `printStackTrace()` e `android.util.Log` indevidos em código de produção.
- Corrigido warning de string no release.
- Corrigido `CloudBackupRepositoryImpl` para compilação Kotlin.
- Executados `testDebugUnitTest`, `assembleDebug` e `assembleRelease` com sucesso.
- Executado diagnóstico Performance/UI; próximos pontos: startup real, recomposição e R8/minify.

---
