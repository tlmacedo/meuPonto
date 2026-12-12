# Task 8 - segunda rodada de correção
Status: concluída. Suíte: 2723 testes, 1 ignorado, 0 falhas, 0 erros. compile, check_tokens e check_tamanho OK.
Commits: 9247dba3 (extrato multiset), 6e18a504 (enum desconhecido estrito), fef8bc29 (bloqueio de ajuste + reversão robusta + KDoc).
Decisões:
- Guarda `VerificarAjusteEditavelUseCase` (Result.failure pt-BR) usada em ExcluirAjusteUseCase, edição na tela de ajustes do emprego e editar/excluir na Home (a Home excluía direto pelo repositório). Consulta `existeMovimentoAtivoDoAjuste` (COUNT por ajusteSaldoId, revertidoEm nulo, independe de enums).
- Ajuste de conciliação com movimento revertido, e o ajuste inverso (sem movimento), continuam editáveis/excluíveis.
- Reversão com ajuste original inexistente: carimba sem inverso e Timber.w esperado x recebido.
- Enum desconhecido: `MovimentoConciliacaoDesconhecidoException`; leitura estrita em listarMovimentosDoDia, aplicarMovimentos e buscarMovimentoPorId; listarMovimentosPorPeriodo segue tolerante. previa/aplicar/divergência repassam a mensagem; reverter usa mensagem específica.
- Extrato: multiset (lote - gravado, mínimo 0).
- Ressalva: os 3 commits não compilam os testes isoladamente (o fake de teste é compartilhado); a árvore final está verde. Botões de editar/excluir na UI não foram ocultados, só recusam com mensagem.
