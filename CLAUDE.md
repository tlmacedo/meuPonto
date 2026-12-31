# MeuPonto — guia para o Claude

App Android (Kotlin + Compose) de registro de ponto e banco de horas para trabalhadores CLT. Funciona
offline-first; o motor de cálculo aplica regras da CLT (tolerâncias, interjornada, férias, horas extras).
Contexto de produto em `PRODUCT.md`, visual em `DESIGN.md`, visão geral em `README.md`.

## Idioma e estilo

- Conversa, KDoc e comentários em **português do Brasil**. Nomes de domínio também (`Ausencia`, `CicloFerias`,
  `PeriodoAquisitivo`).
- **Texto mostrado à pessoa nunca é frase fixa no código.** O domínio devolve uma chave (`TextoDominio`; falha com
  `chave.texto().comoFalha()`), a frase fica em `res/values/strings*.xml` e é resolvida por `ResolvedorTextos`. Mensagem
  técnica (log, `require`, diagnóstico) fica em português, dentro de `textoTecnico("…")`.
- **`.message` de exceção em código novo não vira texto de tela** (`MensagemCruaTest` barra o acesso direto). O app
  ainda não cumpre isso por inteiro, e sai na frente "erros com código" (PLANEJAMENTO 0.4.4):
  `ResolvedorTextos.deFalha`/`mensagem` devolvem `erro.message` quando a exceção não é `FalhaDominio` (chega a tela e
  notificação, e a guarda não vê essas chamadas), e há usos diretos marcados `CHEGA_A_PESSOA` na lista do teste.
- Pacote raiz: `br.com.tlmacedo.meuponto`. Kotlin `official` code style.

## Módulos (`settings.gradle.kts`)

- `:app` — o aplicativo (≈950 arquivos `.kt` em main, ≈180 em test). `applicationId` de debug:
  `br.com.tlmacedo.meuponto.debug`.
- `:wear` — companion Wear OS (5 arquivos; fora do escopo de redesenho do app).
- `:uitests` — UI Automator, roda no aparelho via `tools/ui_tests.sh`.
- Irmãos fora deste repo (`../`): `MeuPontoChamados-Backend`, `MeuPontoChamados-Desktop`, `meuponto-splash`
  (catálogo JSON de mensagens remotas, publicado via Cloudflare). Repositórios git separados.

## Arquitetura (`app/src/main/java/br/com/tlmacedo/meuponto/`)

Clean Architecture + MVVM/UDF, injeção com Hilt:

- `domain/` — regras puras, sem Android: `model/` (≈127), `usecase/` (≈166, agrupados por assunto: `ferias`,
  `ponto`, `ausencia`, `backup`, `banco`, `cargo`, `jornada`, `saldo`, …), `repository/` (interfaces), `service/`.
  Casos de uso são classes `@Inject constructor` e devolvem `Result` quando podem falhar.
- `data/` — `local/` (Room: `database/MeuPontoDatabase.kt`, `entity`, `dao`, `migration`, `converter`, `datastore`,
  `preferences`), `repository/` (implementações), `remote/`, `service/` (nuvem: Drive/Dropbox/OneDrive, billing), `mapper/`.
- `core/texto/` — resolve as chaves de `domain/texto/` em frases: `ResolvedorTextos`, `tabelas/` (chave → `R.string`, por
  assunto) e `rotulos/` (`rotuloRes()` de enums).
- `presentation/` — `screen/<assunto>/` (Screen + ViewModel por tela), `components/` (≈96), `navigation/`,
  `theme/` (inclui `ResponsiveLayout.kt`), `widget/`.
- `di/` (módulos Hilt), `worker/` (WorkManager: backups, lembretes, sync de chamados), `receiver/`, `util/`.

## Banco de dados (Room)

- `exportSchema = true`; schemas versionados em `app/schemas/.../MeuPontoDatabase/<n>.json`. Versão atual: **80**
  (a 79 criou `extrato_oficial_evento` e `conciliacao_movimento`; a 78 acrescentou campos de excedente e hora noturna à versão de jornada; a 77 criou `justificativas_dia`; a 76 criou `documentos_ferias`).
- Toda mudança de entidade exige: nova `MIGRATION_X_Y` em `data/local/database/migration/`, registro na lista de
  migrations em `MeuPontoDatabase.kt`, `<n>.json` gerado e **teste de migração na JVM** (padrão `Migration75To76Test`;
  o `MigrationTest` de androidTest só é compilado, não rodado).
- O backup automático só roda se a impressão digital (SHA-256) do conteúdo mudou; há um teste que falha se uma tabela
  Room nova não for classificada como incluída ou excluída dela.
- Nunca versionar dumps `*.db` (podem ter dados reais). `secrets.properties` e `google-services.json` ficam fora do git.

## Comandos

Sempre com JDK 21:

```bash
export JAVA_HOME=/Library/Java/JavaVirtualMachines/jdk-21.jdk/Contents/Home
./gradlew :app:compileDebugKotlin        # verificação rápida de compilação
./gradlew :app:testDebugUnitTest         # suíte JVM (≈4.200 testes; esperado 0 falhas)
./gradlew :app:assembleDebug
./gradlew :app:lintDebug
tools/check_tokens.sh                    # catraca: barra novos Color(0x…) e RoundedCornerShape(N.dp) fora do tema
tools/check_tamanho_arquivos.sh          # catraca: barra .kt de presentation/ acima de 500 linhas (LIMITE_LINHAS) fora da allowlist ou que cresçam; --gerar regrava
tools/test_check_tamanho_arquivos.sh     # testa a catraca de tamanho em árvore sintética (LIMITE_LINHAS=5); sai 0 se tudo passar
tools/check_icones.sh                    # catraca: barra novos Icons.* do Material em presentation/ (allowlist por arquivo, só desce); --gerar regrava
tools/test_check_icones.sh               # testa a catraca de ícones em árvore sintética; sai 0 se tudo passar
tools/check_textos.sh                    # catraca: barra novos textos fixos visíveis em app/src/main/java (use strings*.xml); --gerar regrava, --listar <arquivo> mostra; literal dentro de textoTecnico("…") não conta
tools/test_check_textos.sh               # testa a catraca de textos em árvore sintética; sai 0 se tudo passar
tools/ui_tests.sh [serial]               # UI Automator no aparelho; capturas em build/ui-tests-telas/
tools/ui_tests_validacoes.sh [serial]   # validações pendentes no aparelho (fonte 2.0×, 360dp, teto 840dp, toque 48dp, jank de chamados); faz backup antes e restaura o aparelho depois
tools/db_manage.sh                       # backup/restauração do banco (debug e release) via adb
tools/zerar_db_test.sh                   # zera o banco de testes
```

- Capturas de tela de UI usam **Roborazzi** (testes JVM). Mudou visual → regrave as capturas.
- `ValidarIntegridadeDiaUseCaseTest` depende de `LocalTime.now()` e falha perto da meia-noite (conhecido, não é regressão).

## Regras de trabalho (aprendidas)

- **Correções indicadas pelo dono nunca se perdem nem entram sozinhas no PR corrente.** Toda correção ou ajuste que o dono
  apontar (ex.: algo visto no aparelho) é registrada em `docs/superpowers/plans/plano-correcoes.md` (local) com ID,
  descrição, origem, plano de destino e status (`Pendente` → `Implementada` → `Revisada` → `OK`), e, se for relevante,
  numa issue do GitHub. Ela vai para o plano futuro compatível (o mais próximo em módulo/funcionalidade) ou, se não houver,
  para o plano de correções, e é implementada assim que possível **entre um PR e outro**. Só vira `OK` depois de
  implementada **e revisada**. Só entra no plano e no PR correntes se o dono pedir expressamente para fazer logo.
  Correção que altera regra de cálculo passa por brainstorming → spec → plano antes de implementar.
- **Aparelho do usuário = app do dia a dia com dados reais.** Nunca desinstalar nem rodar testes instrumentados
  sem backup antes; instalar sempre *por cima* (`adb install -r`). Fluxo seguro: force-stop → `adb exec-out run-as
  <pkg> tar -cf - databases files` → instalar → logcat → conferir `PRAGMA user_version`. Perfis extras (users 10/150)
  não são acessíveis ao adb — ignorar. O `gradle.properties` mantém o APK instalado após testes instrumentados.
- **Cores e raios**: use tokens do tema; o `check_tokens.sh` barra literais novos. Em férias, evitar verde em avisos
  (estado neutro; aviso em cor de warning).
- **Ícones**: só `IconesApp` (catálogo Phosphor gerado por `tools/gerar_icones.py`); nunca `Icons.*` do Material em tela nova
  ou refeita. Conceito que falta: acrescente no gerador e gere de novo. Tabela Material → IconesApp em
  `docs/superpowers/plans/icones-mapeamento.md`; a `check_icones.sh` barra usos novos e o teto só desce.
- **Texto grande**: validar telas a 360dp com fonte 2.0×.
- Funcionalidade nova passa por brainstorming → spec → plano → execução por subagentes → revisão, com aprovação do
  usuário no desenho. Há **um único documento de planejamento**, `docs/PLANEJAMENTO.md` (a fazer + resumo do que já
  foi feito). Specs/planos grandes são temporários: ao concluir, resuma no PLANEJAMENTO e apague. **Vão para o
  GitHub** (versionados, por PR): `docs/PLANEJAMENTO.md`, `docs/superpowers/plans/` e `docs/superpowers/specs/`
  (decisão do dono em 2026-11-04). Seguem **só locais** (`.git/info/exclude`, não vão para a nuvem): o resto de `docs/`
  (dumps em `docs/export_meu_ponto`, `docs/security`), `.superpowers/` (ledger e relatórios do SDD) e
  `.claude/worktrees/`. Nunca versionar dados reais nem segredos em planos/specs.
- Trabalho em paralelo usa worktrees em `.claude/worktrees/<nome>` (branch `feat/…`); PRs contra `master`.
- Antes de afirmar estado de branches/PRs, rode `git fetch` e `gh pr list` — a memória do Claude é só um retrato.
- Mensagens de notificação: catálogo baixado primeiro, embutido como fallback (módulo de notificações remotas).

## Resolução de chamados (regra de projeto, vale para todo chamado)

O "Report IA Integrada" do Desktop (`../MeuPontoChamados-Desktop`) traz **só os dados do chamado** (ID, título,
categoria, descrição, passos, dispositivo, observações). O padrão de recebimento, resolução e retorno abaixo
**não** vem no report: é seguido a partir daqui. O report "IA externa" continua completo (IA sem acesso ao projeto).

- **Um chamado por sessão.** Título da sessão: `<ID> - <título>`. Projeto: Meu Ponto (este diretório).
- **Papel:** especialista Android do projeto (Kotlin, Compose, Coroutines/Flow, ViewModel, Room, Hilt, Gradle KTS,
  Clean Architecture). O código real é a fonte da verdade; não presumir estrutura de exemplos genéricos.
- **Diagnóstico antes de patch.** Investigar com evidências: onde o comportamento vive; classes, estados e eventos do
  fluxo; regras de negócio existentes; telas que consomem o resultado; implementação semelhante; risco de regressão;
  testes relacionados; persistência, migrações, serializações e contratos afetados; em qual camada está o problema
  (UI, ViewModel, domínio, repositório, banco, integração). Nunca "tentar um patch para ver se funciona". Hipótese só
  vale com evidência. Evitar respostas genéricas ("limpe o cache", "verifique o ViewModel").
- **Alterar direto nos arquivos** (sem scripts ZSH de patch). Confirmar o trecho real antes de editar; se divergir do
  esperado, parar e relatar. Backup é o git. Escopo mínimo: não misturar melhorias opcionais com a correção. Não criar
  classe/função sem checar se já existe equivalente; respeitar a arquitetura atual.
- **Comentários e logs:** código novo/alterado com comentário (pt-BR) sobre regra de negócio, decisão ou prevenção de
  regressão. Quando fizer sentido, registrar no log o que se esperava × o que foi recebido, para facilitar chamados
  futuros.
- **Validação:** compilar (`./gradlew :app:compileDebugKotlin`) e rodar os testes relacionados. Se a compilação falhar,
  analisar o erro antes de nova tentativa. Entregar lista curta de testes manuais (cenário corrigido, limites,
  regressões prováveis). Logs do aparelho via `adb logcat | grep ...` (ver "Aparelho do usuário"); não coletar
  senhas, tokens, bancos completos nem keystores.
- **Finalização só após teste no aparelho (regra do dono, 2026-11-21).** Um chamado só é dado como concluído (PR
  mesclado, relatório final, retorno gerado como resolvido) depois de instalar a build no aparelho e testar o cenário
  do chamado: `adb devices` → backup (ver "Aparelho do usuário") → `adb install -r` → testar pela UI (inclusive 360dp
  com fonte 2.0×, devolvendo o `font_scale` original) → restaurar o backup e conferir os hashes de `meuponto.db`/`-wal`.
  Registrar o teste no histórico `VALIDADO` do retorno. Aparelho indisponível: o chamado fica "aguardando teste no
  aparelho", sem ser dado como concluído.
- **Git:** pode ler status/diff; sem `reset`, `clean`, `commit` ou `push` automáticos fora do fluxo pós-desenvolvimento.
- **Resposta durante o chamado:** ANÁLISE ATUAL / INCERTEZA / PRÓXIMO DIAGNÓSTICO (falta info) ou DIAGNÓSTICO
  CONFIRMADO / PLANO / RISCOS / VALIDAÇÃO (antes de alterar). Manter o contexto; não pedir de novo o que já foi dado.
- **Relatório final:** chamado, causa confirmada, solução aplicada, validação (automática/manual), riscos e status.
- **Retorno do chamado:** ao resolver, gerar a sugestão de `PREENCHIMENTO_RETORNO_CHAMADO` (pacote final do tipo
  `RETORNO_CHAMADO`) com base em
  `../MeuPontoChamados-Desktop/src/main/resources/modelo_padrao_preenchimento_retorno_chamado.md` e no
  `../MeuPontoChamados-Desktop/docs/Documento Técnico — Integração do App Desktop de Chamados com o App Mobile Meu Ponto.md`:
  - `mensagemUsuario`: mensagem amigável ao usuário.
  - Faltou informação do usuário: criar `solicitacoes` com status `AGUARDANDO_USUARIO`.
  - Resolvido mas depende de nova versão: status `RESOLVIDO_AGUARDANDO_VERSAO`, com `fixedInVersionName` e
    `fixedInVersionCode` preenchidos (versão alvo = a da próxima publicação, ver memória do projeto).
- **Template de análise (preencher no retorno):** resumo, causa raiz, áreas afetadas, notas técnicas; tipo de
  resolução (correção de bug / configuração / orientação ao usuário / não reproduzido), passos da solução, versão alvo
  e arquivos alterados.

## Mapa rápido por assunto

| Assunto | Onde olhar |
| --- | --- |
| Férias (CLT arts. 129–153, ciclos, venda, documentos) | `domain/usecase/ferias`, `domain/model/ferias`, `presentation/screen/ferias` |
| Ponto e cálculo do dia | `domain/usecase/ponto`, `domain/usecase/saldo`, `domain/usecase/banco` |
| Ausências | `domain/usecase/ausencia`, `presentation/screen/ausencias` |
| Cargos e salários | `domain/usecase/cargo` (`ObterSalarioVigenteUseCase`) |
| Backup/nuvem | `domain/usecase/backup`, `worker/*BackupWorker`, `data/service` |
| Chamados (suporte) | `domain/usecase/chamado`, `worker/Chamado*`, `di/ChamadoModule.kt` |
| Home | `presentation/screen/home` |
| OCR de comprovantes | `domain/usecase/ocr`, `domain/usecase/foto`, `util/foto` |

## Estado de trabalho

Não registrado aqui (muda rápido): ver `docs/PLANEJAMENTO.md` e a memória do projeto em
`~/.claude/projects/-Volumes-Development-apps-MeusPontos/memory/`.
