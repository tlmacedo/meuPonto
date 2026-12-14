# Excluir para a Lixeira (C-68) — plano

**Spec:** `docs/superpowers/specs/2026-12-13-excluir-para-lixeira-design.md`. Execução inline, TDD, sem migração.

1. **Leituras ignoram excluídos** — `LixeiraConsultasRoomTest` (Room em memória): pontos e galeria de fotos; hash de
   ponto excluído não conta. `FotoComprovanteDao`: listagens da galeria e `buscarPorHash` com `is_deleted = 0` do ponto.
2. **Excluir** — `ExcluirPontoUseCase` usa `pontoRepository.softDelete`, recalcula o dia e devolve a foto se a
   gravação falhar. `softDelete` do repositório deixa de auditar (o caso de uso audita com o motivo).
3. **Restaurar e apagar de vez** — `RestaurarPontoUseCase` e `ExcluirPontoPermanenteUseCase` acham a foto por
   `findByPontoId`; restaurar recalcula o dia. Ida e volta testada com arquivos reais.
4. **30 dias** — `LimparPontosExpiradosDaLixeiraUseCase`, chamado pelo `TrashCleanupWorker`.
5. **Telas** — `ExclusaoModal` com os textos aprovados; a tela de edição usa o mesmo diálogo e o mesmo caso de uso.
6. **Fecho** — suíte, lint, catracas, capturas antes × depois, revisão, aparelho com backup, PLANEJAMENTO.

**Fora:** fotos da lixeira não entram no backup (pontos excluídos voltam sem foto após restaurar um backup); registrar.
