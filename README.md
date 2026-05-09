# MeuPonto

MeuPonto é um aplicativo Android para controle pessoal de jornada, registros de ponto, banco de horas, ausências, comprovantes e regras de trabalho.

O objetivo do app é ajudar o usuário a acompanhar sua rotina de trabalho com clareza, segurança e confiabilidade, mantendo o cálculo de horas consistente com as configurações de jornada, tolerâncias, ausências e feriados.

---

## Visão geral

O MeuPonto foi pensado para quem precisa registrar e acompanhar a própria jornada de forma prática, mas sem abrir mão de regras detalhadas.

Ele permite controlar:

- registros de entrada e saída;
- intervalos de almoço;
- turnos fechados e em andamento;
- saldo diário;
- banco de horas;
- ausências;
- feriados;
- comprovantes;
- inconsistências;
- múltiplos empregos;
- versões de jornada;
- regras de tolerância;
- comentários obrigatórios em hora extra;
- recursos premium em evolução.

---


### Gerenciador de comprovantes

O app possui uma área dedicada para gerenciar comprovantes de ponto. A rota `comprovantes_manager` deve permanecer registrada no grafo de navegação para evitar falhas ao acessar comprovantes pelas configurações ou atalhos internos.

---

## Principais recursos

### Registro de ponto

- Registro manual de ponto.
- Suporte a hora real e hora considerada.
- Cálculo com base na hora considerada.
- Comentário no ponto.
- Validação de hora extra quando configurada.
- Preparação para OCR de comprovantes.

### Jornada diária

- Cálculo de horas trabalhadas.
- Soma de turnos fechados.
- Consideração de turno em andamento no dia atual.
- Respeito à hora considerada.
- Tolerâncias aplicadas ao cálculo.
- Saldo diário positivo, neutro ou negativo.

### Intervalo de almoço

O intervalo de almoço diferencia o tempo real do tempo considerado.

- Tempo real: intervalo bruto entre saída e retorno.
- Tempo considerado: intervalo ajustado pela regra de tolerância.
- Quando houver tolerância aplicada, o app mostra o tempo real riscado e o tempo considerado em destaque.

Exemplo:

| Situação | Exibição |
|---|---|
| Sem tolerância aplicada | Almoço 01h 00min |
| Com tolerância aplicada | ~~01h 16min~~ Almoço 01h 00min |

Essa regra deixa claro que o intervalo real foi maior, mas que a jornada considerou o tempo ajustado pela tolerância configurada.

---

## Regra central de cálculo

O app separa a hora registrada da hora usada para cálculo.

| Conceito | Uso |
|---|---|
| Hora real | Auditoria, comprovante e histórico bruto. |
| Hora considerada | Cálculo de jornada, saldo, banco e relatórios. |

A hora considerada é a fonte oficial para cálculo.

Isso significa que, se uma tolerância ajustou um ponto de 13:05 para 13:00, o cálculo deve considerar 13:00.

---

## Arquitetura

O projeto segue uma organização inspirada em Clean Architecture.

Camadas principais:

| Camada | Responsabilidade |
|---|---|
| data | Banco local, DataStore, mappers, repositories concretos e integrações. |
| domain | Modelos, regras de negócio, use cases e contratos. |
| presentation | Telas, ViewModels, navegação, componentes e tema. |
| di | Injeção de dependência. |
| worker | Processos em background. |

Estrutura geral:

- app/src/main/java/br/com/tlmacedo/meuponto/data
- app/src/main/java/br/com/tlmacedo/meuponto/domain
- app/src/main/java/br/com/tlmacedo/meuponto/presentation
- app/src/main/java/br/com/tlmacedo/meuponto/di
- app/src/main/java/br/com/tlmacedo/meuponto/worker

---

## Stack técnica

- Kotlin
- Android
- Jetpack Compose
- Material Design
- Hilt
- Room
- DataStore
- Coroutines
- Flow
- WorkManager
- JUnit
- MockK
- kotlinx-coroutines-test
- OCR em evolução
- Google Play Billing em evolução

---

## Modelo Free e Premium

O projeto está sendo preparado para um modelo com plano gratuito e plano premium.

| Recurso | Free | Premium |
|---|---:|---:|
| Anúncios | Sim | Não |
| Empregos | 1 | Ilimitado |
| Registros de ponto | Limitado conforme regra do produto | Ilimitado |
| OCR de comprovante | Não | Sim |
| Auditoria avançada | Não | Sim |
| Temas premium | Não | Sim |

---

## Como rodar

Build debug:

    ./gradlew :app:assembleDebug

Testes unitários:

    ./gradlew :app:testDebugUnitTest

Com stacktrace:

    ./gradlew :app:testDebugUnitTest --stacktrace
    ./gradlew :app:assembleDebug --stacktrace

---

## Documentação do projeto

A documentação do plano e checkpoints fica em:

- docs/README.md
- docs/fase-1-integridade-calculos.md
- docs/fase-2-confiabilidade-testes.md
- docs/fase-3-limpeza-modernizacao.md
- docs/fase-4-completude-funcionalidades.md
- docs/fase-5-experiencia-usuario.md

---

## Qualidade e manutenção

Regras de trabalho do projeto:

- Toda regra crítica deve estar no domínio.
- A UI pode antecipar validações, mas o domínio é a fonte final de verdade.
- Configurações persistidas devem controlar comportamento real.
- Alterações importantes devem ter testes.
- Ao finalizar uma fase ou subfase, atualizar o documento correspondente em docs.
- Evitar código duplicado e campos sem uso.
- Preferir refactors pequenos, testáveis e rastreáveis.
- Preservar histórico bruto para auditoria.
- Usar hora considerada para cálculo.

---

## Estado atual

O MeuPonto está em fase de endurecimento técnico.

A base funcional já cobre regras importantes de cálculo, banco de horas, tolerância, ausências, feriados e inconsistências. O foco atual é aumentar a confiabilidade, ampliar testes e preparar o app para recursos premium, OCR, auditoria avançada e melhor experiência visual.

---

## Próximos focos

- Ampliar cobertura de testes dos cálculos críticos.
- Garantir que todos os tipos de ausência estejam cobertos.
- Melhorar exibição de intervalo real vs. intervalo considerado.
- Auditar migrations Room.
- Reduzir flags sem efeito.
- Conectar OCR aos toggles de configuração.
- Melhorar histórico e performance.
- Modernizar tema e componentes visuais.
- Preparar exportação completa de dados do usuário.

---

## Observação

O MeuPonto não é apenas um app para bater ponto. Ele busca ser uma ferramenta confiável para entender a jornada real, o saldo do dia e o banco de horas sem transformar regra trabalhista em planilha mal-assombrada.
