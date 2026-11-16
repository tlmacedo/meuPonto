<div align="center">

<img src="app/src/main/res/drawable/logo_meu_ponto.png" alt="MeuPonto Logo" width="120" height="120" />

# MeuPonto

### Sua jornada de trabalho sob controle total

**Registro de ponto inteligente, banco de horas preciso e comprovantes auditáveis — tudo no seu Android.**

<br/>

[![Plataforma](https://img.shields.io/badge/Plataforma-Android%208.0%2B-3DDC84?style=flat-square&logo=android&logoColor=white)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.0-7F52FF?style=flat-square&logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
[![Licença](https://img.shields.io/badge/Licença-Proprietário-red?style=flat-square)](LICENSE)
[![Versão](https://img.shields.io/badge/Versão-1.2.40-blue?style=flat-square)](#)
[![CI](https://github.com/tlmacedo/meuponto/actions/workflows/ci.yml/badge.svg)](https://github.com/tlmacedo/meuponto/actions/workflows/ci.yml)

<br/>

[**Funcionalidades**](#-funcionalidades-principais) • [**Diferenciais Premium
**](#-diferenciais-e-recursos-premium) • [**Tecnologia**](#-stack-tecnológica) • [**Privacidade
**](#-privacidade-e-segurança-lgpd) • [**Desenvolvedores**](#-para-desenvolvedores)

</div>

---

## O que é o MeuPonto?

O **MeuPonto** é a solução definitiva para trabalhadores brasileiros que buscam clareza absoluta
sobre sua jornada. Indo muito além de um marcador de horários, o app é um **motor de cálculos
jurídico-trabalhistas** que interpreta regras da CLT, acordos coletivos e jornadas complexas para
entregar um saldo de banco de horas inquestionável.

> **Propósito:** Transformar registros manuais e comprovantes físicos em dados auditáveis,
> oferecendo transparência total sobre cada minuto trabalhado, tolerâncias aplicadas e previsões de
> saldo.

---

## ✨ Funcionalidades Principais

### ⏱️ Registro de Ponto Inteligente

- **Múltiplas Batidas:** Suporte a jornadas flexíveis com N entradas e saídas por dia.
- **Hora Real vs. Considerada:** Veja exatamente o que você registrou e como o app calculou com base
  nas tolerâncias configuradas.
- **Previsão de Saída:** Cálculo automático do horário ideal de saída para cumprir a jornada ou
  bater metas de banco.
- **Geofencing:** Alertas e registros automáticos baseados na localização do seu trabalho.

### 📊 Dashboard e Analytics (Saúde da Jornada)

- **5 Gráficos de Tendência:** visualize seu desempenho diário, semanal e mensal.
- **Análise de Horários:** Identifique padrões de atrasos ou horas extras recorrentes.
- **Resumo Financeiro:** Conversão integrada de horas em valores monetários (Calculadora de
  Salário).

### 📄 Gestão de Comprovantes com OCR v2

- **Scanner Inteligente:** Extração automática de Data, Hora e NSR via ML Kit.
- **Detecção de Divergências:** Alerta visual imediato se os dados do comprovante não baterem com o
  registro manual.
- **Integridade SHA-256:** Garantia de que a foto do comprovante não foi alterada após o anexo.

### 🏢 Gestão de Empregos e Jornadas

- **Múltiplos Vínculos:** Configure N empregos com regras totalmente independentes.
- **Versões de Jornada:** Histórico de mudanças de turno ou regime de trabalho ao longo do tempo.
- **Feriados Inteligentes:** Carga automática de feriados nacionais (BrasilAPI) + personalizados.

---

## 💎 Diferenciais e Recursos Premium

O MeuPonto oferece uma experiência completa no plano gratuito, com recursos avançados para usuários
que buscam o máximo de produtividade.

| Funcionalidade            |     Free     |                Premium                 |
|:--------------------------|:------------:|:--------------------------------------:|
| Registro e Banco de Horas |      ✅       |                   ✅                    |
| OCR de Comprovantes       |   ✅ Básico   |  ✅ Avançado (Destaque & Divergência)   |
| Multi-Cloud Sync          | Google Drive |          + Dropbox & OneDrive          |
| Dashboards                |    Básico    |    ✅ Completo (5 séries temporais)     |
| Auditoria Avançada        |    7 dias    |         ✅ Histórico Ilimitado          |
| Temas Exclusivos          |      ❌       | ✅ AMOLED, Darkula, Ocean, Material You |
| Anúncios                  |     Sim      |             ❌ Sem anúncios             |

---

## 🛠️ Stack Tecnológica

O projeto segue os mais altos padrões de engenharia de software Android moderna:

- **Linguagem:** Kotlin 2.0 (Coroutines + Flow)
- **UI:** Jetpack Compose com Material Design 3 e Cores Dinâmicas (Material You)
- **Arquitetura:** Clean Architecture (Domain / Data / Presentation) com MVVM + UDF
- **Persistência:** Room 2.6 (DB v76) com schemas versionados e migrações testadas na JVM
- **DI:** Hilt (Dagger)
- **Background:** WorkManager para sincronização idempotente
- **Inteligência:** ML Kit (Text Recognition) para OCR
- **Segurança:** Hashing PBKDF2WithHmacSHA256 para senhas e SHA-256 para arquivos

---

## 🏗️ Estrutura do Projeto

```
app/
├── data/               # Implementações: Room, Cloud (Drive/Dropbox/OneDrive), Billing
├── domain/             # Regras de negócio puras (160+ Use Cases, 120+ Modelos)
├── presentation/       # UI (Compose), ViewModels (43+), Navigation (30+ rotas)
├── di/                 # Módulos de Injeção de Dependência
└── worker/             # Tarefas agendadas e sincronização
```

---

## 👨‍💻 Para Desenvolvedores

### Pré-requisitos

- Android Studio Ladybug+
- JDK 21
- Android SDK API 35 (minSdk 26)

### Configuração Rápida

1. Clone o repositório.
2. Crie um arquivo `secrets.properties` na raiz (veja `local.defaults.properties`).
3. Adicione seu `google-services.json` na pasta `app/`.
4. Execute `./gradlew :app:assembleDebug`.

### Comandos Úteis

- **Testes Unitários:** `./gradlew :app:testDebugUnitTest`
- **Lint:** `./gradlew :app:lintDebug`
- **Migrações Room:** `./gradlew :app:connectedAndroidTest` (requer device)

---

## 🔒 Privacidade e Segurança (LGPD)

- **Offline-First:** Seus dados pertencem a você e ficam no seu dispositivo.
- **Criptografia Local:** Senhas protegidas com PBKDF2 e Salt aleatório.
- **Conformidade Art. 17 LGPD:** Função de "Excluir Conta" que remove permanentemente todos os
  registros, preferências e arquivos físicos (comprovantes) do dispositivo.
- **Exportação Transparente:** Baixe todos os seus dados em JSON a qualquer momento.

---

## 📄 Licença

Projeto **proprietário**. Todos os direitos reservados.
O código é disponibilizado para fins de avaliação técnica. Proibida a redistribuição ou uso
comercial sem autorização.

<div align="center">

Desenvolvido por **Thiago Macedo**

[![LinkedIn](https://img.shields.io/badge/LinkedIn-0077B5?style=flat-square&logo=linkedin&logoColor=white)](https://linkedin.com/in/tlmacedo)
[![GitHub](https://img.shields.io/badge/GitHub-181717?style=flat-square&logo=github&logoColor=white)](https://github.com/tlmacedo)

*"Cada minuto da sua jornada merece ser respeitado e auditável."*

</div>

### Resumo do Período

O card de `Resumo do Período` usa um grid invisível em duas colunas, com cards proporcionais por
altura:

- altura 3 para métricas principais, como Meta, Dias úteis e Trabalhado;
- altura 2 para métricas intermediárias, como Descanso, Ausências, Tolerâncias e Saldo;
- altura 1 para métricas compactas, como Banco de horas e Saldo inicial.

O usuário pode segurar e arrastar os cards para reorganizar a ordem. Ao soltar, os demais cards se
ajustam automaticamente aos espaços do grid e a nova ordem fica persistida.

### Timeline de registros de ponto

A timeline usa nós visuais com contraste reforçado, mantendo os ícones legíveis em tema claro,
escuro e variações escolhidas pelo usuário. Almoço, Café e Saída rápida aparecem como eventos
próprios, com ícones nítidos, fundo sólido, halo externo e borda semântica.

### Próximo ponto

O card de próximo ponto exibe a ação esperada, como `Registrar Entrada` ou `Registrar Saída`, junto
com o relógio em tempo real no formato `HH:mm:ss`.

Esse relógio ajuda o usuário a registrar o ponto com mais precisão visual, especialmente quando está
próximo do horário planejado.

### Relógios em tempo real

A Home exibe o próximo ponto com relógio no formato `HH:mm:ss`. Na timeline, turnos e intervalos em
andamento mostram contador vivo segundo a segundo, usando o formato `XXh XXmin XXsec`.

Esses contadores são visuais e usam os registros já existentes como referência, sem alterar as
regras de cálculo do domínio.

### Padrão de tempo na Home

A Home usa `HH:MM` como padrão para horários, tempos de turno fechado, intervalos finalizados e
previsões. O formato `HH:MM:SS` aparece somente no botão Registrar próximo ponto, no turno em
andamento e no intervalo em andamento.

Registros previstos aparecem com visual neutro e enfumaçado, deixando claro que são placeholders e
não pontos reais.

### Onboarding

O onboarding guia a configuração inicial do app com etapas para perfil, emprego, jornada, banco de
horas, registro, backup e privacidade. A tela inicial também permite restaurar um backup local pelo
botão de backup no topo.

### Restauração de backup

A restauração de backup local ou em nuvem reinicia o app automaticamente de forma controlada. Isso
garante que banco, estado da aplicação, ViewModels e fluxos reativos sejam recriados antes do uso da
Home.
