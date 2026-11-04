# Correções do review do PR #90

Commits: 265ae925 (testes do despachante, 20 testes), 0815a5e9 (catraca + teste bash + CLAUDE.md), cc080ad1 (Gradle checkTamanhoArquivos no check).
Suíte completa: 1.821 testes, 0 falhas, 1 ignorado. Teste bash: 14 verificações ok (também em /bin/bash 3.2).
Preocupação: cameraUri não é preenchido por nenhuma ação; os testes de ConfirmarFotoCamera o definem por reflexão em _uiState. Pontos com LocalTime.now() permanecem só onde o código de produção o usa (RegistrarPontoAgora, AtualizarHora).
