# Planejamento e Finalização do Projeto - MeuPonto

Este documento descreve as fases e etapas para a evolução do MeuPonto de um produto funcional para um produto pronto para o mercado, focando em segurança, robustez de cálculo e diferenciais competitivos.

---

## 📅 Cronograma Geral e Evolução

| Fase  | Descrição                           | Evolução | Status           |
|:------|:------------------------------------|:---------|:-----------------|
| **1** | Estabilização Crítica e Cálculos    | 100%     | [x] Concluída    |
| **2** | Infraestrutura, Dados e Privacidade | 50%      | [~] Em andamento |
| **3** | Diferenciais Premium e OCR          | 25%      | [~] Em andamento |
| **4** | Sincronização e Operação            | 0%       | [ ] Aguardando   |
| **5** | UX Final e Lançamento               | 20%      | [~] Em andamento |

---

## Fase 1: Estabilização Crítica e Cálculos (Semanas 1-2)

### O que se espera desta fase:
Eliminar os riscos imediatos de segurança e navegação, além de blindar o "motor" de cálculos do app. Ao final desta fase, o app deve ser impossível de crashar em fluxos normais, não deve ter chaves expostas e o saldo de banco de horas deve ser 100% confiável.

### Etapa 1.1: Saneamento de Segurança e Navegação
*   **Passo 1: Remoção e Rotação de Segredos**
    *   *Esperado:* `secrets.properties` limpo de chaves reais, chaves movidas para variáveis de ambiente/CI e restringidas no console do Google por SHA-256.
    *   *Conclusão:* [ ]
    *   *Evolução:* 0%
*   **Passo 2: Auditoria de Rotas e Destinos**
    *   *Esperado:* Correção do crash em `comprovantes_manager`, centralização da navegação em `Sealed Classes` ou `Typed Routes` e garantia de que toda rota declarada possui destino no grafo.
    *   *Conclusão:* [ ]
    *   *Evolução:* 0%

### Etapa 1.2: Blindagem de Cálculos Críticos
*   **Passo 1: Bateria de Testes Unitários de Regras de Negócio**
    *   *Esperado:* Cobertura total de `AusenciaRegras`, `CalcularBancoHorasUseCase` e `ObterResumoDiaCompletoUseCase`.
    *   *Conclusão:* [ ]
    *   *Evolução:* 0%
*   **Passo 2: Validação de Hora Considerada e Tolerâncias**
    *   *Esperado:* Garantia de que cálculos de tolerância de intervalo e jornada máxima (ex: 10h) funcionam exatamente conforme a lei/configuração.
    *   *Conclusão:* [ ]
    *   *Evolução:* 0%

---

## Fase 2: Infraestrutura, Dados e Privacidade (Semanas 3-4)

### O que se espera desta fase:
Garantir que atualizações de banco de dados sejam seguras e que o app esteja em conformidade com normas de privacidade (LGPD). Ao final, o usuário terá controle total sobre seus dados e a segurança local será reforçada.

### Etapa 2.1: Robustez de Persistência (Room)
*   **Passo 1: Configuração de Testes de Migration**
    *   *Esperado:* `MigrationTestHelper` configurado, exportação de schemas ativa e validação rigorosa da migração `19 -> 20` (VersãoJornada).
    *   *Conclusão:* [ ]
    *   *Evolução:* 0%
*   **Passo 2: Auditoria de Índices e Performance**
    *   *Esperado:* Queries otimizadas para grandes volumes de dados de auditoria e logs.
    *   *Conclusão:* [ ]
    *   *Evolução:* 0%

### Etapa 2.2: Segurança e LGPD
*   **Passo 1: Criptografia e Biometria**
    *   *Esperado:* Implementação de `EncryptedSharedPreferences` para tokens e biometria real bloqueando o acesso a dados sensíveis.
    *   *Conclusão:* [ ]
    *   *Evolução:* 0%
*   **Passo 2: Exportação e Exclusão de Dados (LGPD)**
    *   *Esperado:* Funcionalidade para o usuário baixar todos os seus dados em JSON/CSV e apagar a conta permanentemente com limpeza de arquivos (comprovantes).
    *   *Conclusão:* [ ]
    *   *Evolução:* 0%

---

## Fase 3: Diferenciais Premium e OCR (Semanas 5-6)

### O que se espera desta fase:
Implementar os recursos que justificam a assinatura do app. O foco é automação e inteligência na gestão de comprovantes, elevando o MeuPonto acima dos concorrentes comuns.

### Etapa 3.1: OCR de Próxima Geração
*   **Passo 1: Extração com Bounding Boxes e Confiança**
    *   *Esperado:* OCR capturando Data, Hora, NSR e Nome, mostrando destaque visual ("Sparkles") nos campos preenchidos automaticamente.
    *   *Conclusão:* [ ]
    *   *Evolução:* 0%
*   **Passo 2: Validação Automática Comprovante vs Ponto**
    *   *Esperado:* Alerta visual caso os dados lidos no comprovante divirjam do registro de ponto manual.
    *   *Conclusão:* [ ]
    *   *Evolução:* 0%

### Etapa 3.2: Auditoria Antifraude e Editor
*   **Passo 1: Integridade de Imagem com SHA-256**
    *   *Esperado:* Migração de MD5 para SHA-256, registrando hashes da imagem original e da editada para auditoria.
    *   *Conclusão:* [ ]
    *   *Evolução:* 0%
*   **Passo 2: Editor de Imagem Nativo**
    *   *Esperado:* Ferramentas de Crop, Rotate e Zoom integradas ao fluxo de anexo de comprovante.
    *   *Conclusão:* [ ]
    *   *Evolução:* 0%

---

## Fase 4: Sincronização e Operação (Semanas 7-8)

### O que se espera desta fase:
Tornar o backup e a sincronização em nuvem inquebráveis. O app deve ser "offline-first", mas com uma nuvem que garanta a restauração perfeita em novos dispositivos.

### Etapa 4.1: Sincronização em Nuvem Robusta
*   **Passo 1: Fila de Sync Idempotente**
    *   *Esperado:* Uso de WorkManager com política de retry/backoff, garantindo que falhas de rede não gerem dados duplicados ou inconsistentes.
    *   *Conclusão:* [ ]
    *   *Evolução:* 0%
*   **Passo 2: Status Visual de Sincronização**
    *   *Esperado:* Indicadores claros na UI (Nuvem verde/azul/vermelha) informando ao usuário se seus dados estão protegidos.
    *   *Conclusão:* [ ]
    *   *Evolução:* 0%

### Etapa 4.2: Backup Incremental e Criptografia Cloud
*   **Passo 1: Backup por Entidade**
    *   *Esperado:* Upload apenas do que mudou (ponto, ausência, configuração), economizando dados e bateria.
    *   *Conclusão:* [ ]
    *   *Evolução:* 0%
*   **Passo 2: Criptografia de Ponta a Ponta**
    *   *Esperado:* Dados criptografados no dispositivo antes do envio para o Firebase/Cloud.
    *   *Conclusão:* [ ]
    *   *Evolução:* 0%

---

## Fase 5: UX Final e Lançamento (Semanas 9-10)

### O que se espera desta fase:
Polimento estético, dashboards de análise e preparação técnica para a Play Store. Ao final, o app terá cara de produto finalizado e pronto para milhares de usuários.

### Etapa 5.1: Inteligência e Explicabilidade
*   **Passo 1: Dashboard de Saúde da Jornada**
    *   *Esperado:* Gráficos de tendências de saldo, riscos de banco negativo e médias de entrada/saída.
    *   *Conclusão:* [ ]
    *   *Evolução:* 0%
*   **Passo 2: Explicabilidade de Cálculos**
    *   *Esperado:* Botão "Como esse saldo foi calculado?" detalhando cada minuto somado ou subtraído.
    *   *Conclusão:* [ ]
    *   *Evolução:* 0%
*   **Passo 3: Persistência de Configurações**
    *   *Esperado:* Garantir que todas as preferências do usuário (notificações, tema, biometria) sejam persistidas e sincronizadas com a UI.
    *   *Conclusão:* [x]
    *   *Evolução:* 100%

### Etapa 5.2: Monetização e Publicação
*   **Passo 1: Gates Free/Premium e Temas**
    *   *Esperado:* Bloqueio de recursos por plano no domínio, implementação de temas (Darkula, Premium) sem cores hardcoded.
    *   *Conclusão:* [ ]
    *   *Evolução:* 0%
*   **Passo 2: Checklist Play Store**
    *   *Esperado:* ProGuard/R8 configurado, Crashlytics limpo, Política de Privacidade atualizada e Screenshots de divulgação prontos.
    *   *Conclusão:* [ ]
    *   *Evolução:* 0%

---
*Última atualização: 2026-05-11 — Testes de borda e Analytics integrados*
