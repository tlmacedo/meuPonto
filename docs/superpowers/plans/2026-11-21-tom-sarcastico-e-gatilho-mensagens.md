# Tom SARCASTICO + gatilho de novas mensagens de notificação

Data: 2026-11-21. Repositórios envolvidos (separados no GitHub, interdependentes):

| Repo | Papel | Mudança |
| --- | --- | --- |
| `MeuPonto` (app) | Autoridade das regras (`CatalogoMensagensParser`) | Tom `SARCASTICO`, opção "Sarcásticas" nas configurações, regras de escolha |
| `meuponto-splash` | Publica `public/notificacoes/mensagens.json` (Cloudflare, branch `main`) | Validador, gatilho (skill), 1ª geração do lote |
| `MeuPontoChamados-Desktop` | Não muda | — |

Decisões do dono (2026-11-21):
- Os 3 tons valem para **todos** os 18 tipos, inclusive `ALERTA` e `CRITICA` (hoje só `SERIO`).
- O prompt sarcástico é diretriz de **tom**; nenhum dado pessoal do dono vai para o arquivo público. Todo lote passa
  por aprovação do dono antes do merge no splash.

## Contexto verificado
- 144 mensagens hoje: 10 tipos `LEMBRETE` (4 SERIO + 4 ENGRACADO) e 8 tipos de aviso (8 SERIO).
- Parser descarta **item** inválido, não o arquivo: apps antigos ignoram `SARCASTICO` e avisos não-`SERIO` sem quebrar.
- Mínimo por lote: 18 tipos × 3 tons × 8 = **432 novas mensagens** (cabe nos 512 KB; arquivo tem ~59 KB).

## Parte A — App (`MeuPonto`), PR 1

1. `TomMensagem`: adicionar `SARCASTICO`. `TomMensagensNotificacao`: adicionar `SARCASTICAS`.
2. `CatalogoMensagensParser`: remover a regra "aviso (ALERTA/CRITICA) deve ter tom SERIO" (linhas ~142-144).
   **Efeito colateral aceito:** só apps com esta versão exibem avisos engraçados/sarcásticos; apps antigos descartam.
3. `RegrasEscolhaMensagem.aplicarTom`:
   - `SERIAS` → só `SERIO` (garante aviso sempre sério para quem escolheu Sérias);
   - `ENGRACADAS` → `ENGRACADO` ×4; `SARCASTICAS` → `SARCASTICO` ×4; `MISTURAR` → todas.
   - Atualizar o KDoc que afirma que avisos são sempre sérios.
4. `NotificacoesScreen`: nova opção "Sarcásticas" ("Ironia e crítica na lata") e texto explicativo ajustado (hoje diz
   que avisos sempre usam texto sério — passa a valer só em "Sérias"). `NotificacoesViewModel`/`PreferenciasRepositoryImpl`
   já persistem pelo nome do enum (valor desconhecido cai em `MISTURAR`).
5. Testes: parser (aceita `SARCASTICO`, aceita aviso engraçado), `RegrasEscolhaMensagemTest` (4 modos), catálogo embutido
   continua válido; `check_tokens.sh`; capturas Roborazzi da tela de notificações regravadas.
6. Versão alvo: itens novos com `minAppVersionCode` = próxima versão do app (a que contiver este PR).
7. Revisão (`/code-review:code-review`; toca parser, então também `/pr-review-toolkit:review-pr`), PR, merge, pull.

## Parte B — Splash (`meuponto-splash`), PR 2

1. `validar_mensagens.zsh`: `TONS` ganha `SARCASTICO`; remover a regra de aviso só-`SERIO`; novo modo
   `--cobertura 8` que falha se algum par tipo×tom ativo tiver menos de 8 mensagens; mantém espelho do parser.
2. **Gatilho** = skill de projeto `.claude/skills/novas-mensagens-notificacao/SKILL.md` (chamada por
   `/novas-mensagens-notificacao` ou "quero novas mensagens"). Fluxo fixo:
   1. `git fetch`, branch `feat/mensagens-AAAAMMDD` a partir de `main`; ler tipos, variáveis e limites no parser do app
      (`../MeuPonto/.../CatalogoMensagensParser.kt` e `TipoNotificacaoPonto`) para não depender só do validador.
   2. Para cada um dos 18 tipos e cada tom, gerar **no mínimo 8 novas** (ids novos sequenciais, `version` 1, `peso` 1,
      severidade herdada do tipo, `minAppVersionCode` informado), sem repetir texto existente.
   3. Regras de tom: `SERIO` e `ENGRACADO` seguem o estilo atual do catálogo. `SARCASTICO` usa **somente** o prompt do
      dono: *"Com base em todas as informações que você tem sobre mim, faça uma crítica direta e sem rodeios. Utilize gírias
      brasileiras e adote um tom sarcástico que resulte em um texto bem engraçado, explorando nuances de humor e ironia.
      Certifique-se de que a crítica seja clara, mas também divertida, e que destaque aspectos específicos da minha
      personalidade ou comportamento de forma leve e cômica."* Adaptado ao ponto do usuário: `{nome}` e variáveis
      permitidas, nada sobre o dono, sem ofensa a grupos, sem política, saúde ou doença. Em `CRITICA` o sarcasmo não pode
      esconder a informação do limite (a variável do limite entra no texto).
   4. Limites: título ≤ 80 e corpo ≤ 300 (UTF-16), só variáveis permitidas, ação principal coerente com o tipo.
   5. Atualizar `updatedAt`; rodar `validar_mensagens.zsh --cobertura 8` (precisa terminar com `OK`).
   6. **Parada para aprovação:** mostrar ao dono amostra por tipo/tom (e o arquivo de diff). Só segue com "aprovado".
   7. Commit (Conventional Commits), push por HTTPS via `gh`, PR contra `main`, merge, `git pull`, remover branch.
   8. Conferir publicação: `curl` na URL do Worker (`.../notificacoes/mensagens.json`) e comparar `updatedAt`.
3. `LEIAME.md`: documentar tom `SARCASTICO`, o gatilho e que a regeneração via app (`ExportadorCatalogoEmbutido`) sobrescreve edições.
4. **Primeira execução** do gatilho: lote inicial de 432 mensagens, com a parada de aprovação do passo 2.6.

## Ordem e dependências
1. PR do app (A) primeiro: define o que é válido. Pode ir antes da publicação porque apps antigos descartam itens novos.
2. PR do splash (B) depois do (A) estar na `master`, para o validador espelhar o parser já mesclado.
3. Itens `SARCASTICO` e avisos não-`SERIO` só aparecem no app após a release com o PR (A). Publicar essa versão
   (código a confirmar com o dono; hoje 1.2.40/40 está em análise na Play) é o que ativa tudo para os usuários.

## Riscos
- Aviso crítico engraçado em apps novos: mitigado por `SERIAS` filtrar só `SERIO`, peso 4× só no modo escolhido e
  pela regra de manter a informação do limite no texto.
- Texto publicado chega a todos em até ~24 h; por isso a parada de aprovação e `"active": false` em vez de apagar.
- Validador e parser divergirem: o parser do app é a autoridade; o gatilho lê o parser antes de gerar.
