# Plano de Implementação e Validação - MeuPonto

Este documento detalha o plano de ação para implementar as melhorias e correções identificadas na
análise técnica do projeto MeuPonto, priorizando segurança, qualidade de código e viabilidade de
mercado.

---

## 1. Cronograma de Prioridades

### Fase 1: Bloqueadores de Release e Segurança Crítica (Alta Prioridade)

| #   | Item                      | Esforço | Objetivo                                     |
|-----|---------------------------|---------|----------------------------------------------|
| 1.1 | Hash de senha com salt    | Médio   | Eliminar senhas em texto puro no DB.         | [ ]     |
| 1.2 | minSdk 35 → 26            | Baixo   | Expandir mercado para 97% dos dispositivos.  | [ ]     |
| 1.3 | Configurações de Produção | Baixo   | Preencher IDs reais de AdMob e chaves OAuth. | [ ]     |

### Fase 2: Qualidade de Código e Limpeza (Média Prioridade)

| #   | Item                       | Esforço | Objetivo                                                | Status |
|-----|----------------------------|---------|---------------------------------------------------------|--------|
| 2.1 | Singleton `DateFormatters` | Baixo   | Eliminar duplicação de instâncias de DateTimeFormatter. | [x]    |
| 2.2 | Refatoração de Mappers     | Médio   | Usar TypeConverters para serialização de dados.         | [ ]    |
| 2.3 | Remoção de Legados         | Mínimo  | Remover `libs.versions.toml` da raiz.                   | [ ]    |

### Fase 3: Funcionalidades e UX Moderna (Baixa Prioridade / Pós-v1)

| #   | Item               | Esforço | Objetivo                                                      | Status |
|-----|--------------------|---------|---------------------------------------------------------------|--------|
| 3.1 | CloudSync completo | Médio   | Garantir que a fila de sync seja processada pelo WorkManager. | [x]    |
| 3.2 | Material You       | Baixo   | Suporte a cores dinâmicas do Android 12+.                     | [ ]    |
| 3.3 | App Review Prompt  | Baixo   | Aumentar conversão e avaliações na Play Store.                | [ ]    |

---

## 2. Detalhamento das Ações Técnicas

### 2.1 Segurança: Hash de Senha (Argon2 ou SHA-256 + Salt)

- **Ação:** Modificar `UsuarioEntity` para incluir `senhaSalt`.
- **Implementação:** Refatorar `AuthRepositoryImpl` para usar uma função de derivação de chave (
  KDF).
- **Validação:**
    1. Criar novo usuário.
    2. Inspecionar o banco via *App Inspection*.
    3. Confirmar que `senhaHash` não coincide com a senha digitada e que cada usuário possui um
       `senhaSalt` diferente.

### 2.2 Compatibilidade: Redução de minSdk

- **Ação:** Alterar `minSdk = 26` no `app/build.gradle.kts`.
- **Validação:**
    1. Executar `./gradlew lint`.
    2. Testar instalação e funcionalidades básicas em um emulador com Android 8.0 (API 26).

### 2.3 Qualidade: Singleton DateFormatters

- **Ação:** Criar `br.com.tlmacedo.meuponto.util.DateFormatters`.
- **Implementação:** Centralizar padrões como `dd/MM/yyyy` e `HH:mm`.
- **Status:** [x] Concluído. Arquivo criado e integrado em `BackupScreen.kt`.
- **Validação:** `grep` por `ofPattern` no projeto deve apontar apenas para o singleton ou mappers
  específicos.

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

- [ ] O arquivo `libs.versions.toml` na raiz foi removido/renomeado.
- [ ] `build.gradle.kts` não contém strings "SEU_..." ou campos vazios em release.
- [ ] O tamanho do APK/Bundle está otimizado (ProGuard ativo).

---

## 4. Próximos Passos (Backlog de Evolução)

1. **Calculadora de Salário:** Implementar lógica de conversão de horas trabalhadas em valores
   monetários.
2. **Dashboard de Saúde:** Gráficos de tendências de atrasos e horas extras.
3. **Criptografia DataStore:** Proteção de tokens OAuth em repouso.
