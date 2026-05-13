# Guia de Publicação Operacional — MeuPonto

> Este documento cobre todas as ações operacionais externas ao código necessárias para publicar
> o MeuPonto na Google Play Store. Siga as seções **na ordem apresentada**, pois há dependências
> entre elas.
>
> **Referência:** cada seção indica o(s) item(ns) correspondente(s) no `roadmap_finalizacao.md`.

---

## 0. Pré-requisitos

Antes de iniciar qualquer seção, confirme:

- [ ] Conta Google Play Developer ativa (taxa única de USD 25 em play.google.com/console)
- [ ] Firebase project com `app/google-services.json` real (não o do `.gitignore`) disponível
  localmente
- [ ] Conta AdMob vinculada ao Firebase (console.admob.com)
- [ ] `secrets.properties` local com keystore de produção configurado:
  ```
  RELEASE_STORE_FILE=../meuponto-release.jks
  RELEASE_STORE_PASSWORD=sua_senha
  RELEASE_KEY_ALIAS=meuponto
  RELEASE_KEY_PASSWORD=sua_senha
  ```
- [ ] `adb` disponível no PATH (`brew install android-platform-tools` no macOS)
- [ ] Android Studio instalado (para captura de screenshots e Image Asset)
- [ ] Dispositivo físico Android conectado OU emulador Pixel 6 (API 31+) configurado

---

## 1. AdMob — Completar IDs de produção

**Roadmap:** 2.1.2 / 2.1.5

### Situação atual

O projeto já tem os IDs separados por build type em `app/build.gradle.kts`:

- **Debug:** IDs oficiais de teste do Google (nenhuma alteração necessária)
- **Release:** App ID real e Banner ID real já configurados; **Interstitial ID em branco** (
  pendente)

### Passos

**1.1 Criar bloco Interstitial no AdMob Console**

1. Acessar [console.admob.com](https://admob.google.com)
2. Aplicativos → selecionar **MeuPonto** (já cadastrado com App ID
   `ca-app-pub-2005237227434961~2354725857`)
3. Blocos de anúncio → Criar bloco de anúncio → **Intersticial**
4. Nome: "Interstitial Release" → Criar
5. Copiar o ID gerado (formato `ca-app-pub-2005237227434961/XXXXXXXXXX`)

**1.2 Preencher o ID no código**

Arquivo: [app/build.gradle.kts](../app/build.gradle.kts) — linha 74

```kotlin
// Antes (em branco):
buildConfigField("String", "ADMOB_INTERSTITIAL_ID", "\"\"")

// Depois (ID real):
buildConfigField("String", "ADMOB_INTERSTITIAL_ID", "\"ca-app-pub-2005237227434961/SEU_ID_AQUI\"")
```

**1.3 Validar em dispositivo**

1. Gerar build release: `./gradlew :app:assembleRelease`
2. Instalar: `adb install -r app/build/outputs/apk/release/app-release.apk`
3. Verificar:
    - [ ] Banner aparece no rodapé para usuário Free
    - [ ] Banner NÃO aparece para usuário Premium
    - [ ] Interstitial dispara após exportar relatório PDF/CSV
    - [ ] Interstitial dispara após backup bem-sucedido
    - [ ] Interstitial NÃO dispara durante registro de ponto
    - [ ] Interstitial respeita limite de 1 por 30 minutos

---

## 2. Google Play Billing — Criar produtos de assinatura

**Roadmap:** 2.2.2 / 2.2.3 / 2.2.6

### Passos

**2.1 Criar conta no Google Play Console**

1. Acessar [play.google.com/console](https://play.google.com/console)
2. Criar conta de desenvolvedor (USD 25 — pagamento único)
3. Preencher dados da conta (nome, endereço, contato)

**2.2 Criar o app no Play Console**

1. Criar aplicativo → Android → Nome: "MeuPonto"
2. Idioma padrão: Português (Brasil)
3. App ou jogo: Aplicativo
4. Grátis ou pago: Grátis (monetização via assinatura/anúncios)

**2.3 Criar produtos de assinatura**

1. Play Console → App → Monetização → Produtos → Assinaturas → Criar assinatura

**Produto 1 — Mensal:**

- ID do produto: `premium_monthly`
- Nome: "MeuPonto Premium Mensal"
- Período de faturamento: Mensal (1 mês)
- Período de teste gratuito: 7 dias
- Preço base sugerido: R$ 9,90/mês
- Salvar → Ativar

**Produto 2 — Anual:**

- ID do produto: `premium_annual`
- Nome: "MeuPonto Premium Anual"
- Período de faturamento: Anual (12 meses)
- Período de teste gratuito: 7 dias
- Preço base sugerido: R$ 79,90/ano (≈ R$ 6,65/mês, 33% de desconto)
- Salvar → Ativar

> **Sobre 2.2.3 — Verificação server-side:** a implementação atual em
> `GooglePlayBillingDataSource` usa `BillingClient.queryPurchasesAsync()` para verificar
> compras localmente, o que é suficiente para v1. Um backend externo só será necessário
> se houver requisito de validação independente do dispositivo (ex: prevenção de fraude
> avançada). Considerar para versão futura.

**2.4 Configurar testadores internos**

1. Play Console → Configurações → Testadores de licenciamento
2. Adicionar e-mail(s) da conta Google que será usada para testes
3. Esses usuários podem comprar sem cobrança real e cancelar a qualquer momento

**2.5 Validar fluxo de compra**

1. Instalar APK release no dispositivo com a conta de testador
2. Abrir app → Configurações → Premium → Assinar
3. Verificar:
    - [ ] Preços carregados dinamicamente do BillingClient
    - [ ] Fluxo de compra abre Google Play normalmente
    - [ ] Após compra, recursos Premium desbloqueados imediatamente
    - [ ] Temas Premium acessíveis
    - [ ] Anúncios ocultos
    - [ ] Auditoria sem limite de 7 dias

**2.6 Validar restauração de compras**

1. Desinstalar app → Reinstalar APK release
2. Abrir app → verificar se Premium foi restaurado automaticamente
   (`AssinaturaSyncManager` executa no startup e ao voltar do background)

---

## 3. Firebase Crashlytics — Validar em build release

**Roadmap:** 5.3.2

### Passos

**3.1 Preparar ambiente**

1. Confirmar que `app/google-services.json` real está presente (não versionado)
2. Confirmar que `secrets.properties` com keystore está configurado

**3.2 Gerar e instalar build release**

```bash
./gradlew :app:assembleRelease
adb install -r app/build/outputs/apk/release/app-release.apk
```

**3.3 Forçar crash de teste**

Adicionar temporariamente em qualquer tela acessível (ex: `SettingsMainScreen`):

```kotlin
// REMOVER ANTES DE PUBLICAR — apenas para teste de Crashlytics
Button(onClick = { FirebaseCrashlytics.getInstance().crash() }) {
    Text("Testar Crashlytics")
}
```

Recompilar, instalar, tocar no botão.

**3.4 Verificar no Firebase Console**

1. Aguardar ~2 minutos após o crash
2. [console.firebase.google.com](https://console.firebase.google.com) → Projeto → Crashlytics
3. Confirmar que o crash aparece com:
    - Stack trace completo
    - Versão do app (1.0.0)
    - Dispositivo e versão Android
4. Remover o botão de teste do código

---

## 4. Firebase Console — Alertas de crash rate

**Roadmap:** 5.3.4

### Passos (após Crashlytics validado — seção 3)

1. [console.firebase.google.com](https://console.firebase.google.com) → Projeto → Crashlytics
2. Clicar no ícone de sino (🔔) no canto superior direito da tela do Crashlytics
3. Configurar:
    - [ ] **Alerta de crash rate:** acima de 1% em qualquer versão → enviar email
    - [ ] **Novo problema detectado:** qualquer crash novo → enviar email imediatamente
    - [ ] **Regressão:** problema que estava resolvido voltou → enviar email
4. E-mail de destino: tl.macedo@hotmail.com
5. Salvar configurações

> **Alternativa via Firebase CLI:**
> ```bash
> firebase alerts:channels:create email --email tl.macedo@hotmail.com
> ```

---

## 5. Política de Privacidade — Publicar em URL pública

**Roadmap:** 6.1.1

### Passos — GitHub Pages (recomendado, gratuito)

**5.1 Criar repositório público**

1. GitHub → New repository → Nome: `meuponto-privacy`
2. Visibilidade: **Public** (obrigatório para GitHub Pages)
3. Inicializar com README

**5.2 Criar arquivo da política**

Criar `index.html` ou `privacy_policy.md` no repositório com o conteúdo abaixo.

**Conteúdo mínimo da Política de Privacidade:**

```markdown
# Política de Privacidade — MeuPonto

**Última atualização:** [DATA]

## 1. Dados coletados

O MeuPonto coleta os seguintes dados:

- **Registros de ponto** (data, hora, tipo): armazenados localmente no dispositivo
- **Localização GPS** (opt-in): coletada apenas no momento do registro, se permitida pelo usuário
- **Fotos de comprovantes** (opt-in): armazenadas localmente e opcionalmente no Google Drive
- **E-mail** (via Firebase Auth): usado para autenticação e backup em nuvem

## 2. Finalidade

Os dados são usados exclusivamente para:
- Controle de jornada de trabalho do próprio usuário
- Cálculo de banco de horas e saldo
- Backup opcional em nuvem (Google Drive)

## 3. Armazenamento e segurança

- Dados armazenados **localmente** no dispositivo (banco Room/SQLite)
- Backup em nuvem via **Google Drive** (opt-in, criptografado em trânsito)
- Nenhum servidor próprio armazena dados do usuário
- Nenhum dado é vendido ou compartilhado com terceiros para fins comerciais

## 4. Terceiros

O app integra com os seguintes serviços de terceiros:
- **Firebase Analytics/Crashlytics** (Google): análise de uso e monitoramento de erros
- **Google AdMob**: exibição de anúncios para usuários do plano gratuito
- **Google Drive API**: backup opcional de dados

Cada serviço possui sua própria política de privacidade.

## 5. Direitos do usuário (LGPD — Lei 13.709/2018)

Conforme a LGPD, você tem direito a:
- **Acesso:** visualizar todos os seus dados no app
- **Exportação:** baixar seus dados em formato JSON (Configurações → Privacidade → Exportar meus dados)
- **Exclusão:** solicitar exclusão de todos os dados via e-mail abaixo
- **Retificação:** editar qualquer registro diretamente no app

## 6. Contato

Para exercer seus direitos ou tirar dúvidas:
**E-mail:** tl.macedo@hotmail.com

---
*Este documento está em conformidade com a Lei Geral de Proteção de Dados (LGPD — Lei 13.709/2018).*
```

**5.3 Ativar GitHub Pages**

1. Repositório → Settings → Pages
2. Source: Deploy from branch → branch `main` → pasta `/ (root)`
3. Salvar
4. URL gerada: `https://tlmacedo.github.io/meuponto-privacy/`
5. Aguardar ~2 minutos → testar a URL no browser

**5.4 Adicionar URL ao app**

No `OnboardingScreen`, atualizar o texto da `PrivacidadePage` para incluir link clicável
para a URL publicada (opcional para v1 — Play Console exige apenas a URL).

---

## 6. Google Play Console — Conformidade

**Roadmap:** 6.1.2 / 6.1.3 / 6.1.4

> Estas etapas só estão disponíveis após criar o app no Play Console (seção 2.1).
> Acesse: Play Console → App → Conteúdo do app

### 6.1 Declarar permissões sensíveis (6.1.2)

1. Play Console → **Conteúdo do app → Permissões sensíveis**
2. Adicionar declaração para cada permissão sensível:

| Permissão              | Justificativa                                            |
|------------------------|----------------------------------------------------------|
| `CAMERA`               | Captura de fotos de comprovantes de ponto pelo usuário   |
| `ACCESS_FINE_LOCATION` | Registro opcional de localização GPS no momento do ponto |
| `READ_MEDIA_IMAGES`    | Seleção de fotos da galeria como comprovante             |

3. Salvar e enviar para revisão

### 6.2 Classificação de conteúdo — IARC (6.1.3)

1. Play Console → **Conteúdo do app → Classificação de conteúdo**
2. Clicar em "Preencher questionário"
3. Categoria: **Produtividade**
4. Responder ao questionário:
    - Violência: Não
    - Conteúdo sexual: Não
    - Linguagem ofensiva: Não
    - Substâncias controladas: Não
    - Compras no app: Sim (assinaturas Premium)
5. Resultado esperado: **Livre (L) / Classificação para todos**
6. Aplicar classificação

### 6.3 Segurança de dados — Data Safety (6.1.4)

1. Play Console → **Conteúdo do app → Segurança de dados**
2. Preencher formulário declarando:

**Dados coletados:**
| Tipo | Dado | Obrigatório? | Compartilhado? | Finalidade |
|------|------|-------------|----------------|------------|
| Localização | Localização aproximada | Não (opt-in) | Não | Registro de ponto |
| Fotos | Fotos/vídeos | Não (opt-in) | Não | Comprovantes de ponto |
| Informações pessoais | E-mail | Sim | Não | Autenticação |
| Atividade do app | Interações no app | Sim | Sim (Firebase Analytics) | Análise de uso |
| Diagnóstico | Logs de crash | Sim | Sim (Firebase Crashlytics) | Diagnóstico de erros |

**Práticas de segurança:**

- Dados criptografados em trânsito: **Sim** (HTTPS/TLS)
- Usuário pode solicitar exclusão de dados: **Sim** (via e-mail de contato)

3. Adicionar URL da Política de Privacidade: `https://tlmacedo.github.io/meuponto-privacy/`
4. Salvar → Enviar para revisão

---

## 7. Assets da Loja

**Roadmap:** 6.3.1 / 6.3.2 / 6.3.3 / 6.3.4

### 7.1 Ícone adaptativo 512×512 (6.3.1)

**Verificar formato adaptativo:**

1. Android Studio → `app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml`
2. Deve conter `<foreground>` e `<background>` separados

**Exportar PNG 512×512:**

1. Android Studio → File → New → Image Asset
2. Icon Type: Launcher Icons (Adaptive and Legacy)
3. Foreground Layer: selecionar o arquivo SVG/PNG atual do ícone
4. Background Layer: definir cor de fundo sólida
5. Verificar preview: conteúdo dentro do círculo (safe zone)
6. OU: usar ferramenta online — [makeappicon.com](https://makeappicon.com/) — upload SVG → baixar
   512×512

**Upload:**

- Play Console → Presença na loja → Ícone principal → Upload PNG 512×512

### 7.2 Screenshots (6.3.2)

**Configurar emulador:**

1. Android Studio → Device Manager → Create Device
2. Modelo: **Pixel 6** → API **34** (Android 14) → Finish

**Instalar app:**

```bash
./gradlew :app:installDebug
```

**Capturar screenshots:**

- Android Studio → Running Devices → ícone de câmera (📷)
- OU via adb:
  ```bash
  adb exec-out screencap -p > screenshot_home.png
  ```

**Lista de 8 screenshots recomendadas:**

| # | Tela                            | Preparação                                           |
|---|---------------------------------|------------------------------------------------------|
| 1 | Home — dia com pontos e saldo   | Registrar 4 pontos, saldo positivo visível           |
| 2 | Histórico mensal                | Mês com vários dias registrados                      |
| 3 | Banco de horas                  | Semana com saldo acumulado positivo                  |
| 4 | Configurações de jornada        | Tela de horários com dias da semana configurados     |
| 5 | Tela Premium (AssinaturaScreen) | Planos mensal/anual com preços e benefícios          |
| 6 | Auditoria com diff visual       | Log mostrando edição de ponto com antes/depois       |
| 7 | Widget na tela inicial          | Widget MeuPonto adicionado à tela inicial do Android |
| 8 | Modo escuro (AMOLED)            | Home com tema AMOLED Dark ativo                      |

**Formato aceito pelo Play Store:**

- JPG ou PNG
- Mínimo 320px em qualquer dimensão
- Máximo 3840px em qualquer dimensão
- Proporção 16:9 (portrait: 1080×1920 ou 1080×2340)

**Upload:**

- Play Console → Presença na loja → Screenshots para telefones → Upload

### 7.3 Descrição da loja (6.3.3)

**Descrição curta (≤ 80 caracteres):**

```
Registre seu ponto com precisão. Banco de horas, comprovantes e LGPD.
```

*(70 caracteres)*

**Descrição longa (≤ 4000 caracteres):**

```
O MeuPonto é o app de controle de jornada de trabalho que você precisava.
Simples de usar, poderoso nos detalhes e 100% em conformidade com a LGPD.

📍 REGISTRO DE PONTO COMPLETO
• Registre entrada, saída e intervalos com um toque
• Foto do comprovante diretamente pelo app
• Localização GPS opcional no momento do registro
• NSR (Número Sequencial de Registro) suportado
• Funciona 100% offline — seus dados ficam no dispositivo

⏱️ BANCO DE HORAS AUTOMÁTICO
• Saldo diário, semanal e mensal calculado automaticamente
• Suporte a feriados, férias e ausências justificadas
• Tolerâncias configuráveis (entrada, saída, intervalo)
• Jornada máxima diária respeitada no cálculo

🏢 MÚLTIPLOS EMPREGOS
• Gerencie mais de um emprego no mesmo app
• Troque de emprego ativo com um toque
• Configurações independentes de jornada por emprego

📊 RELATÓRIOS E EXPORTAÇÃO
• Histórico completo de pontos por período
• Exportação em PDF e CSV
• Exportação dos seus dados em JSON (LGPD Art. 18)

⭐ PREMIUM — SEM ANÚNCIOS + RECURSOS EXCLUSIVOS
• Temas avançados: AMOLED Dark, Darkula, paletas exclusivas
• Auditoria completa: histórico ilimitado de alterações com diff visual
• Exportação de auditoria em CSV
• Sem nenhum anúncio

🔒 PRIVACIDADE POR PADRÃO
• Todos os dados armazenados localmente no dispositivo
• Backup opcional criptografado no Google Drive
• Nenhum servidor próprio armazena seus dados
• Exportação e exclusão de dados conforme a LGPD

🔐 PROTEÇÃO DO APP
• Bloqueio por biometria (impressão digital ou Face ID)
• Bloqueio automático ao sair do app
• Ocultar conteúdo na tela de recentes

Baixe agora e tenha o controle total da sua jornada de trabalho.
```

**Upload:** Play Console → Presença na loja → Descrição completa e Descrição curta

### 7.4 Feature Graphic 1024×500 (6.3.4)

**Especificações:**

- Dimensões exatas: 1024 × 500 px
- Formato: JPG ou PNG 24-bit (sem transparência)
- Conteúdo sugerido: logo + nome "MeuPonto" + tagline + paleta de cores do tema principal

**Ferramentas gratuitas:**

- [Canva](https://canva.com) → Criar design → Tamanho personalizado → 1024×500
- [Figma](https://figma.com) → New frame → tamanho personalizado

**Upload:** Play Console → Presença na loja → Feature graphic

---

## 8. Build Final AAB

**Roadmap:** 6.4.2

### Pré-condições

- [ ] `secrets.properties` configurado com keystore de produção (seção 0)
- [ ] ID do AdMob Interstitial preenchido (seção 1)
- [ ] Todos os testes unitários passando: `./gradlew :app:testDebugUnitTest`

### Passos

```bash
# 1. Limpar cache de build
./gradlew clean

# 2. Gerar AAB release assinado
./gradlew :app:bundleRelease

# 3. Verificar arquivo gerado
ls -lh app/build/outputs/bundle/release/app-release.aab
# Esperado: < 150 MB (limite do Play Store)

# 4. Verificar warnings do ProGuard (não deve ter referências não-resolvidas)
grep -i "warning\|can't find" app/build/outputs/mapping/release/mapping.txt | head -20

# 5. Opcional: verificar assinatura do AAB
bundletool validate --bundle=app/build/outputs/bundle/release/app-release.aab
```

> **Instalar bundletool** (se necessário):
> ```bash
> brew install bundletool
> ```

---

## 9. Testes em dispositivos físicos

**Roadmap:** 6.4.3

### Matriz de testes mínima

| Android | API | Pontos de atenção específicos                                   |
|---------|-----|-----------------------------------------------------------------|
| 12      | 31  | `SCHEDULE_EXACT_ALARM`, notificações (novo modelo de permissão) |
| 13      | 33  | `READ_MEDIA_IMAGES` em vez de `READ_EXTERNAL_STORAGE`           |
| 14      | 34  | Restrições de background, `FOREGROUND_SERVICE_TYPE` obrigatório |
| 15      | 35  | Edge-to-edge obrigatório, predictive back gesture               |

### Fluxo de teste por versão Android

Para cada versão da matriz, executar:

**Instalação:**

```bash
# APK release (para teste de crash/anúncio) OU
adb install -r app/build/outputs/apk/release/app-release.apk

# APK debug (para facilitar limpeza de dados entre testes)
./gradlew :app:installDebug
```

**Checklist de fluxo:**

- [ ] Onboarding completo (novo usuário, aceitar LGPD)
- [ ] Registrar ponto: entrada → saída intervalo → volta → saída
- [ ] Verificar saldo no histórico do dia
- [ ] Abrir calendário mensal no Histórico
- [ ] Exportar relatório PDF/CSV → verificar interstitial
- [ ] Exportar dados LGPD em JSON → verificar arquivo gerado
- [ ] Adicionar widget à tela inicial → verificar atualização
- [ ] Testar em modo avião (offline): registrar ponto funciona?
- [ ] Backup → restauração completa
- [ ] Bloqueio por biometria (ativar e testar)
- [ ] Verificar anúncios Free vs Premium (sem anúncios para Premium)

**Firebase Test Lab (alternativa sem dispositivo físico):**

1. [console.firebase.google.com](https://console.firebase.google.com) → Test Lab → Run a test
2. Selecionar: **Robo test**
3. Upload do APK release
4. Selecionar dispositivos: Pixel 4 (API 31), Pixel 6 (API 33), Pixel 7 (API 34)
5. Executar → analisar relatório de crashes, screenshots geradas e cobertura de tela

---

## 10. Upload e Publicação no Play Console

**Roadmap:** 6.4.4

### Etapa recomendada: Teste Interno primeiro

**10.1 Preparar a versão**

1. Play Console → App → Teste → Teste interno → Criar nova versão
2. Uplodar `app-release.aab`
3. Notas da versão (PT-BR):
   ```
   Versão 1.0.0 — Lançamento inicial do MeuPonto
   ```
4. Revisão: verificar se há avisos de conformidade pendentes
5. Salvar → Começar lançamento para Teste interno

**10.2 Aguardar aprovação**

- A revisão leva de algumas horas a 1 dia útil
- Acompanhar em: Play Console → Política → Status da política do app

**10.3 Instalar via link de teste**

1. Play Console → Teste interno → link de opt-in
2. Enviar link para testadores cadastrados
3. Instalar na conta Google correta (a mesma cadastrada como testador)

**10.4 Validar compras reais**
Com a conta de testador (seção 2.4), confirmar:

- [ ] Compra `premium_monthly` funciona
- [ ] Compra `premium_annual` funciona
- [ ] Cancelamento funciona
- [ ] Restauração após reinstalação funciona
- [ ] Anúncios somem imediatamente após compra

**10.5 Promover para Produção**
Após pelo menos 1 semana de teste interno e sem crashes críticos:

1. Play Console → Lançamento → Produção → Criar nova versão
2. Copiar AAB do Teste Interno (sem precisar resuplodar)
3. Usar **rollout gradual** (recomendado para v1):
    - Iniciar com 10% dos usuários → aguardar 48h → verificar Crashlytics
    - Aumentar para 50% → aguardar 48h → verificar Crashlytics
    - Aumentar para 100%
4. Monitorar Crashlytics e Analytics após cada expansão de rollout

---

## Checklist final antes da publicação

### Técnico

- [ ] `ADMOB_INTERSTITIAL_ID` preenchido em release (seção 1)
- [ ] Crashlytics recebendo dados de release (seção 3)
- [ ] Alertas de crash configurados no Firebase (seção 4)
- [ ] Build AAB sem warnings do ProGuard (seção 8)
- [ ] Testes em Android 12–15 passando (seção 9)

### Conformidade legal

- [ ] Política de Privacidade publicada em URL pública (seção 5)
- [ ] Data Safety preenchida no Play Console (seção 6.3)
- [ ] IARC questionário respondido (seção 6.2)
- [ ] Permissões sensíveis declaradas (seção 6.1)

### Assets da loja

- [ ] Ícone 512×512 PNG enviado (seção 7.1)
- [ ] Mínimo 2 screenshots (recomendado 8) enviadas (seção 7.2)
- [ ] Descrição curta e longa preenchidas (seção 7.3)
- [ ] Feature graphic 1024×500 enviado (seção 7.4)

### Monetização

- [ ] SKUs `premium_monthly` e `premium_annual` ativos (seção 2.3)
- [ ] Fluxo de compra validado com conta de teste (seção 2.5)
- [ ] Restauração de compras validada (seção 2.6)
- [ ] Banner e Interstitial com IDs reais em release (seção 1)

---

*Gerado em: 2026-05-12*
*Referência: `docs/roadmap_finalizacao.md`*
