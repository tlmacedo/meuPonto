# SDD ledger — plan: /Volumes/Development/apps/MeusPontos/MeuPonto/docs/superpowers/plans/2026-10-24-fechamento-producao-plano-mestre.md

Escopo desta execução: Fase 0 (Tasks 0.1–0.6). Worktree: .claude/worktrees/fase0-base, branch feat/fase0-base (base 2a9aa6fe). Spec: docs/superpowers/specs/2026-10-24-fechamento-producao-design.md (lida).
Arquivos locais copiados para o worktree: local.properties, secrets.properties, app/google-services.json.

## Pre-flight (tabela)
| Itens | Produz / consome | Achado |
| 0.1 × 0.3 | 0.1 mede arquivos >500 linhas; 0.3 gera allowlist | OK, independentes; 0.3 regera a lista por conta própria |
| 0.2 × 0.3 | 0.2 fixa limite 500; 0.3 usa 500 | OK, ordem 0.2 antes de 0.3 |
| 0.2 × 0.3 (CLAUDE.md) | 0.2 mexe DESIGN/PRODUCT; 0.3 mexe CLAUDE.md | OK, arquivos distintos |
| 0.4 × 0.5 | ambos mexem em screen/home | Sequencial (0.4 antes de 0.5), sem paralelo |
| 0.4 × 0.2 | 0.4 consome padrão do DESIGN.md | OK |
| 0.5 × 0.3 | 0.5 usa catraca de tamanho | OK |
| 0.1 (texto) | cria baseline em docs/superpowers/plans/ — docs é só local e o worktree não tem essa pasta | CONFLITO → Ruling 1 |
| 0.2 (texto) | Step 4 manda esperar aprovação do dono; execução contínua não para | CONFLITO → Ruling 2 |
| 0.2/0.4 (texto) | citam `impeccable document/init/extract` (skills interativas) | → Ruling 3 |
| 0.3 (texto) | step 3 pede arquivo temporário de 600 linhas e desfazer | OK, desde que não deixe resíduo |
| 0.4 (texto) | capturas Roborazzi: comando não especificado | implementer descobre o task Gradle do projeto (verifyRoborazziDebug) |
| 0.5 (texto) | step 1 manda "aprovar o corte com o dono" | CONFLITO → Ruling 2 (mesma natureza) |
| 0.6 | PR contra master = efeito externo (push) | NÃO fazer push/PR sem pedir ao dono |

## Rulings
Ruling 1: baseline da Task 0.1 vai para /Volumes/Development/apps/MeusPontos/MeuPonto/docs/superpowers/plans/baseline-2026-10-24.md (checkout principal, local) — docs é só local e não existe no worktree — custo se errado: nenhum, só localização do arquivo.
Ruling 2: pontos de "aprovação do dono" (0.2 step 4, 0.5 step 1) não param a execução; o corte da HomeViewModel e o diff de DESIGN/PRODUCT ficam registrados nos reports e vão para a revisão do dono junto com o PR — custo se errado: retrabalho de um corte de arquivo discordado, reversível por commits pequenos.
Ruling 3: impeccable document/init/extract são skills interativas; os subagentes derivam o conteúdo do código entregue manualmente (para DESIGN.md pode usar o agente impeccable-documenter) — custo se errado: DESIGN.md/PRODUCT.md menos fiéis ao estilo do Impeccable; o dono revisa.
Ruling 4: push e abertura de PR (Task 0.6 step 2) exigem confirmação do dono (efeito externo); esta execução para no commit local na branch e pede confirmação ao final.
Task 0.1: complete (sem commit, só medição; baseline em docs/superpowers/plans/baseline-2026-10-24.md). Achados: allowlist 48 arquivos/271 ocorrências (confere); 59 arquivos >500 linhas em presentation/; suíte 1706 testes, 1 falha real em master (ImpressaoDigitalDadosBackupTest: tabela documentos_ferias não classificada).
Ruling 5: a falha em master quebra o portão "suíte verde" de todas as tarefas seguintes, então vira Task 0.0b (corrigir classificação de documentos_ferias no backup) antes da 0.2 — não está no plano, mas é pré-requisito dele — custo se errado: classificação de backup trocada (incluída × excluída); o implementer segue o padrão das tabelas de férias vizinhas e o dono confere na revisão.
Task 0.0b: complete (commits 2a9aa6fe..6a217b9e, review clean; suíte 1706 testes 0 falhas; minor (deferred): KDoc de TABELAS_INCLUIDAS não cita documentos de férias; pendência do dono: backup/restauração real com documento de férias)
Task 0.2: implementado (commit 35a084a5), em revisão. Ruling 6: spec diz ~54 telas mas código tem 59 destinos navegáveis (PRODUCT.md usa 59); ajustar a spec/plano depois — custo se errado: nenhum, só número de planejamento.
Task 0.2: complete (commits 6a217b9e..35a084a5, review clean; minor (deferred): PRODUCT.md perdeu a seção própria 'Accessibility & Inclusion' (conteúdo mantido no princípio 6); revisão não leu DESIGN.md inteiro — dono deve conferir o diff, principalmente princípios 5 e 6 do PRODUCT.md)
Task 0.3: complete (commits 35a084a5..30307276, review clean; minors (deferred): LIMITE_LINHAS diferente do da geração da allowlist não está documentado; (c)/(d) usam a mesma mensagem)
Task 0.4: implementado (commits 30307276..214df7c5), em revisão. Ruling 7: extract ficou em 2 componentes (corpos idênticos em ≥2 usos); candidatos que exigiriam reescrever corpo foram descartados por contrariar 'mover sem reescrever' — custo se errado: menos reuso agora; as ondas seguintes extraem mais com Impeccable em cada tela. Capturas Roborazzi flutuaram por memória (OOM) em rodada conjunta; reproduzidas verdes isoladamente.
Task 0.4: complete (commits 30307276..214df7c5, review clean; minor (deferred): possíveis imports sem uso em CicloFeriasScreen/AjustesFeriasScreen)
Task 0.5: implementado (commits 214df7c5..68de91df; HomeViewModel 3245→373 linhas, 15 colaboradores, 95 testes de caracterização; suíte 1801 testes 0 falhas), em revisão.
Task 0.5: complete (commits 214df7c5..68de91df, review clean (opus); minors (deferred): tags de log Timber agora saem com nome dos colaboradores; HomeRegistroPontoModal.kt com exatamente 500 linhas; salvarFotoComprovante perdeu valor padrão de fotoOrigem na lambda; despachante recebe _uiState/_uiEvent/scope por causa de ramos inline)
Task 0.6 (portão): suíte JVM 1801 testes, 0 falhas, 1 ignorado; check_tokens OK; check_tamanho_arquivos OK; 23 commits sobre master.
Final review: 1 Important (DESIGN.md contradizia o PR) + minors; ONE fix dispatch (commits 68de91df..8d786456), re-review escopado em andamento.
Final re-review: todos os 8 itens ADDRESSED, sem novos problemas. Branch pronta.
