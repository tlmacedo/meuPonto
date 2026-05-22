<div align="center">

<img src="docs/images/logo_meuponto.png" alt="MeuPonto Logo" width="120" height="120" />

# MeuPonto

### Sua jornada de trabalho sob controle total

**Registro de ponto inteligente, banco de horas preciso e comprovantes auditáveis — tudo no seu Android.**

<br/>

[![Plataforma](https://img.shields.io/badge/Plataforma-Android%2014%2B-3DDC84?style=flat-square&logo=android&logoColor=white)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.0-7F52FF?style=flat-square&logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
[![Licença](https://img.shields.io/badge/Licença-Proprietário-red?style=flat-square)](LICENSE)
[![Versão](https://img.shields.io/badge/Versão-1.0.0-blue?style=flat-square)](#)
[![CI](https://github.com/tlmacedo/meuponto/actions/workflows/ci.yml/badge.svg)](https://github.com/tlmacedo/meuponto/actions/workflows/ci.yml)

<br/>

[**Funcionalidades**](#-funcionalidades) • [**Free vs Premium**](#-planos) • [**Screenshots**](#-screenshots) • [**Tecnologia**](#%EF%B8%8F-stack-tecnológica) • [**Roadmap**](#-roadmap) • [**Desenvolvedores**](#-para-desenvolvedores)

</div>

---

## O que é o MeuPonto?

O **MeuPonto** é um aplicativo Android para trabalhadores brasileiros que querem ter clareza total sobre sua jornada de trabalho. Muito além de um simples marcador de horários, o app entende as regras da CLT, acordos coletivos e configurações individuais de cada emprego para calcular automaticamente banco de horas, tolerâncias, intervalos e saldo de horas — com transparência total sobre cada minuto contabilizado.

> **Para quem é:** Qualquer trabalhador com carteira assinada, CLT, regime de compensação de horas ou banco de horas que quer sair do Excel e ter um controle profissional, auditável e no bolso.

---

## ✨ Funcionalidades

### Registro de Ponto
- Registro manual de entrada, saída, início e volta do intervalo
- Suporte a múltiplas batidas por dia (jornadas especiais)
- **Hora Real vs. Hora Considerada** — veja exatamente o que foi registrado e o que será contabilizado, com transparência sobre tolerâncias aplicadas
- Previsão inteligente dos próximos pontos do dia com base no histórico

### Banco de Horas
- Cálculo automático de saldo diário, semanal e mensal
- Acúmulo e compensação por ciclo (semanal, mensal, anual)
- Ajustes manuais de saldo com justificativa e auditoria
- Histórico de fechamento de ciclos

### Jornada e Empregos
- Suporte a **múltiplos empregos** com configurações independentes
- Versões de jornada com controle de vigência (ex: mudança de turno em data específica)
- Configuração por dia da semana (segundas com jornada diferente, sextas reduzidas)
- Comparação entre versões de jornada
- Histórico de cargos e salários por emprego

### Ausências e Feriados
- Férias com cálculo de período aquisitivo e vencimento
- Atestado médico, faltas justificadas e não justificadas
- Feriados nacionais carregados automaticamente via API do Brasil
- Feriados estaduais, municipais e personalizados com recorrência anual
- Configuração de pontes e dias especiais

### Comprovantes
- Foto do comprovante associada a cada registro de ponto
- **OCR inteligente** — extrai data, hora e NSR automaticamente da foto
- Alerta automático quando o horário do comprovante diverge do registro manual
- Integridade verificada com hash SHA-256 (saiba se a imagem foi alterada)

### Backup e Sincronização
- Backup local em arquivo criptografado
- Sincronização com **Google Drive**
- Modo offline-first: o app funciona sem internet e sincroniza quando disponível

### Widgets e Wear OS
- 4 widgets para a tela inicial do dispositivo (saldo do dia, próximo registro, registros recentes, widget detalhado)
- Integração com **Wear OS** para registrar ponto e ver status pelo relógio

### Extras
- Lixeira com recuperação de dados excluídos
- Localização do trabalho com geofence (registro automático ao chegar/sair)
- Suporte técnico integrado via sistema de chamados
- Gráficos e relatórios de jornada
- Marcadores personalizados em registros

---

## 💎 Planos

O MeuPonto é **gratuito com funcionalidade completa**. Nenhuma funcionalidade essencial é bloqueada no plano Free.

| Funcionalidade | Free | Premium |
|:---|:---:|:---:|
| Registro de ponto e banco de horas | ✅ | ✅ |
| Múltiplos empregos | ✅ | ✅ |
| Ausências, feriados e jornadas | ✅ | ✅ |
| Comprovantes com OCR | ✅ | ✅ |
| Backup e sincronização Google Drive | ✅ | ✅ |
| Widgets e Wear OS | ✅ | ✅ |
| Relatórios e gráficos | ✅ | ✅ |
| Tema Claro e Escuro | ✅ | ✅ |
| **Anúncios** | Sim | ❌ Sem anúncios |
| **Temas Avançados** *(AMOLED, Darkula, Alto Contraste, Ocean Blue)* | ❌ | ✅ |
| **Auditoria Avançada** *(filtros, diff visual, exportação CSV/JSON)* | Últimos 7 dias | ✅ Completa |

> **Free:** Acesso completo com banners e anúncios não intrusivos em momentos oportunos.
> **Premium:** Experiência limpa, temas exclusivos e auditoria sem limites.

---

## 📸 Screenshots

<div align="center">

> *Screenshots serão adicionados com o lançamento da versão 1.0 na Play Store.*

| Home — Dia atual | Banco de Horas | Configurações de Jornada |
|:---:|:---:|:---:|
| *(em breve)* | *(em breve)* | *(em breve)* |

| Comprovante com OCR | Temas Premium | Widget na tela inicial |
|:---:|:---:|:---:|
| *(em breve)* | *(em breve)* | *(em breve)* |

</div>

---

## 🗺️ Roadmap

O app está em fase de **endurecimento técnico e preparação para publicação**. Veja o que está chegando:

### ✅ Já implementado
- Registro de ponto com cálculo de saldo e banco de horas
- Múltiplos empregos, versões de jornada e comparação de versões
- Ausências completas (férias, atestado, falta) com validações CLT
- Feriados nacionais automáticos + personalizados com recorrência
- Comprovantes com câmera, galeria e hash de integridade
- Backup local + Google Drive com sincronização por WorkManager
- Widgets (4 variantes) e integração Wear OS
- Auditoria de alterações com log completo
- Sistema de chamados/suporte integrado
- Lixeira com recuperação de dados
- Geofencing para localização do trabalho
- Autenticação com Firebase

### 🔄 Em andamento
- Estabilização de cálculos e cobertura de testes (meta: 70% nos use cases críticos)
- ProGuard/R8 habilitado para build de release
- Correção de rotas e navegação

### 📅 Próximas semanas
- **Anúncios AdMob** integrados (Free) e **Google Play Billing** completo (Premium)
- **OCR conectado ao fluxo de comprovante** — preenchimento automático no formulário
- **Temas Avançados Premium** — AMOLED, Darkula, Alto Contraste, Ocean Blue
- **Auditoria Avançada Premium** — filtros, diff visual, exportação CSV/JSON
- **CI/CD com GitHub Actions** — build e testes automáticos em PRs
- **Conformidade LGPD** — exportação e exclusão de dados
- **Publicação na Google Play Store** — versão 1.0.0

> Veja o planejamento detalhado em [`docs/roadmap_finalizacao.md`](docs/roadmap_finalizacao.md)

---

## 🛠️ Stack Tecnológica

<details>
<summary><strong>Ver stack completa</strong></summary>

<br/>

### Linguagem e UI
| Tecnologia | Uso |
|---|---|
| **Kotlin 2.0** | Linguagem principal |
| **Jetpack Compose** | UI declarativa 100% em Compose |
| **Material Design 3** | Design system com suporte a temas dinâmicos |
| **Coil** | Carregamento assíncrono de imagens |

### Arquitetura
| Padrão | Descrição |
|---|---|
| **Clean Architecture** | Separação em camadas Data / Domain / Presentation |
| **MVVM + UDF** | ViewModels com estado imutável e eventos unidirecionais |
| **Repository Pattern** | Abstração de fontes de dados |
| **Use Cases** | 124 use cases cobrindo toda a lógica de negócio |

### Persistência e Dados
| Tecnologia | Uso |
|---|---|
| **Room 2.6** | Banco de dados local SQLite com 19 entidades e 20 DAOs |
| **DataStore** | Preferências do usuário e estado da assinatura |
| **Google Drive API** | Backup e sincronização em nuvem |
| **Retrofit + OkHttp** | Comunicação com APIs externas (BrasilAPI, suporte) |

### Injeção de Dependência e Async
| Tecnologia | Uso |
|---|---|
| **Hilt** | Injeção de dependência em 10 módulos |
| **Coroutines + Flow** | Programação assíncrona reativa |
| **WorkManager** | Tarefas em background (backup, sync, limpeza) |

### Firebase e Google
| Tecnologia | Uso |
|---|---|
| **Firebase Auth** | Autenticação de usuários |
| **Firebase Crashlytics** | Monitoramento de crashes em produção |
| **Firebase Analytics** | Métricas de uso |
| **Google Play Billing** | Gerenciamento da assinatura Premium |
| **Google Maps + Geofencing** | Localização do trabalho |
| **ML Kit** | OCR e scanner de documentos |
| **CameraX** | Captura de foto de comprovante |
| **Wear OS** | Integração com relógios Android |

### Qualidade e Testes
| Tecnologia | Uso |
|---|---|
| **JUnit 4** | Testes unitários |
| **MockK** | Mocking de dependências |
| **Turbine** | Testes de Flow/coroutines |
| **Truth** | Assertions expressivas |
| **Hilt Testing** | Injeção de dependência em testes |
| **Espresso + ComposeTestRule** | Testes de UI |

</details>

---

## 🏗️ Arquitetura

```
app/
├── data/               # Implementações: Room, DataStore, Retrofit, Billing, Backup
│   ├── local/          # Entities, DAOs, Database, Migrations
│   ├── remote/         # APIs externas (BrasilAPI, Suporte)
│   ├── repository/     # 23 implementações de repositório
│   ├── billing/        # Google Play Billing DataSource
│   └── service/        # OCR, Email, Localização, Wear Sync
│
├── domain/             # Regras de negócio puras (sem Android)
│   ├── model/          # 92+ modelos de domínio
│   ├── repository/     # 22 contratos de repositório
│   ├── usecase/        # 124 use cases organizados por domínio
│   └── service/        # Contratos de serviços
│
├── presentation/       # UI e ViewModels
│   ├── screen/         # 18 módulos de tela (153 arquivos)
│   ├── viewmodel/      # 43 ViewModels
│   ├── components/     # Componentes Compose reutilizáveis
│   ├── navigation/     # NavHost e Destinations (30+ rotas)
│   ├── widget/         # 4 variantes de widget
│   └── theme/          # Material 3 theming
│
├── di/                 # 10 módulos Hilt
└── worker/             # 7 WorkManager workers
```

---

## 👨‍💻 Para Desenvolvedores

### Pré-requisitos

- **Android Studio** Ladybug (2024.2) ou superior
- **JDK 21**
- **Android SDK** com API Level 35+
- Conta Google com Firebase configurado (opcional para desenvolvimento local)

### Configuração

**1. Clone o repositório**
```bash
git clone https://github.com/tlmacedo/MeuPonto.git
cd MeuPonto
```

**2. Configure as chaves de API**

Crie o arquivo `secrets.properties` na raiz do projeto:
```properties
# Chave do Google Maps (restrita por SHA-256 no Google Cloud Console)
MAPS_API_KEY=sua_chave_aqui
```

> ⚠️ Nunca commite `secrets.properties`. Ele já está no `.gitignore`.

**3. Configure o Firebase**

Baixe o `google-services.json` do seu projeto Firebase e coloque em `app/`.
Para Google Drive, cadastre os packages/SHA do app e valide o arquivo local:

```bash
./gradlew :app:checkGoogleDriveOAuthConfig
```

Veja o passo a passo completo em [
`docs/security/google_drive_oauth_setup.md`](docs/security/google_drive_oauth_setup.md).

**4. Build e execução**
```bash
# Debug
./gradlew :app:assembleDebug

# Testes unitários
./gradlew :app:testDebugUnitTest

# Lint
./gradlew :app:lintDebug

# Release (requer keystore configurado)
./gradlew :app:bundleRelease
```

### Estrutura de branches

| Branch | Propósito |
|---|---|
| `master` | Produção estável |
| `develop` | Integração de features |
| `feature/*` | Novas funcionalidades |
| `fix/*` | Correções de bugs |
| `claude/*` | Branches de desenvolvimento assistido por IA |

### Documentação interna

| Documento | Conteúdo |
|---|---|
| [`docs/roadmap_finalizacao.md`](docs/roadmap_finalizacao.md) | Roadmap detalhado com fases, etapas e checklist de publicação |
| [`docs/planejamento_projeto.md`](docs/planejamento_projeto.md) | Planejamento técnico original |

---

## 🔒 Privacidade e Segurança

- **Dados armazenados localmente** no dispositivo com Room (SQLite)
- **Backup criptografado** antes de enviar ao Google Drive
- **Comprovantes protegidos** com hash SHA-256 para detecção de adulteração
- **Conformidade LGPD** — o usuário pode exportar e excluir todos os seus dados
- **Permissões declaradas com justificativa:** câmera (comprovantes), localização (geofence), notificações (lembretes de ponto)
- Nenhum dado de ponto é compartilhado com terceiros

---

## 📄 Licença

Este projeto é **proprietário**. Todos os direitos reservados.

O código-fonte é disponibilizado para fins de avaliação técnica. Não é permitida a redistribuição, uso comercial ou criação de produtos derivados sem autorização expressa do autor.

---

<div align="center">

Desenvolvido com dedicação por **Thiago Macedo**

[![LinkedIn](https://img.shields.io/badge/LinkedIn-0077B5?style=flat-square&logo=linkedin&logoColor=white)](https://linkedin.com/in/tlmacedo)
[![GitHub](https://img.shields.io/badge/GitHub-181717?style=flat-square&logo=github&logoColor=white)](https://github.com/tlmacedo)

*"Cada minuto da sua jornada merece ser respeitado e auditável."*

</div>
