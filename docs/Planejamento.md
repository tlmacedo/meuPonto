
Plano de Implementação — MeuPonto
Visão Geral
O app tem uma base sólida: arquitetura limpa, 48 telas, grafo de navegação bem definido, domínio rico. O que falta é fechar a lacuna entre o que o banco de dados promete e o que o código entrega. 27 campos persistidos nunca são lidos, 5 flags não controlam nada, validações estão configuradas mas não aplicadas, e a cobertura de testes está em ~5%.

O plano está organizado em 5 fases. Cada fase tem pré-requisito da anterior. O critério de prioridade é: integridade primeiro, confiabilidade segundo, completude depois.

FASE 1 — Integridade de Cálculos
Objetivo: Garantir que o que o usuário configura realmente afeta os cálculos.

Duração estimada: 1 semana

1.1 — Mapear tolerância de intervalo corretamente
Problema: O usuário configura toleranciaVoltaIntervaloMinutos em VersaoJornada, mas ObterContextoJornadaDiaUseCase pode estar ignorando esse campo ao construir ContextoJornadaDia. Se estiver errado, toda tolerância de intervalo do app está zerada.

Ação:

Verificar o mapeamento em ObterContextoJornadaDiaUseCase — confirmar que ContextoJornadaDia.toleranciaVoltaIntervaloMinutos vem de VersaoJornada.toleranciaVoltaIntervaloMinutos
Criar teste unitário que configure tolerância de 10 min, registre retorno de 65 min (min=60), e valide que PontoIntervaloMapper aplica a tolerância
Indicador de sucesso: Teste verde, e toleranciaAplicada = true no IntervaloPonto com retorno dentro da janela.

1.2 — Corrigir CompensacaoBanco no banco de horas
Problema: Dias de compensação de banco sem ponto registrado são silenciosamente ignorados em CalcularBancoHorasUseCase. O débito de -jornadaDoDia nunca é somado ao saldo.

Status: Parcialmente corrigido nesta sessão (adicionado || resumoCompleto.resumoDia.isDiminuirBanco). Pendente: teste para confirmar.

Ação:

Adicionar caso de teste: dia com CompensacaoBanco, sem pontos — verificar que saldo acumula -480 minutos
Indicador de sucesso: Saldo do banco diminui corretamente após dia de compensação sem ponto.

1.3 — Definir fonte única de verdade para configurações de intervalo
Problema: toleranciaIntervaloMaisMinutos e intervaloMinimoMinutos existem em duplicata em HorarioDiaSemana e em VersaoJornada. Apenas os de VersaoJornada são lidos.

Ação:

Criar migration Room que remove toleranciaIntervaloMaisMinutos e intervaloMinimoMinutos de HorarioDiaSemanaEntity
Remover do modelo de domínio HorarioDiaSemana
Atualizar o mapper correspondente
Indicador de sucesso: Schema compilado sem os campos duplicados. Nenhum componente referencia os campos removidos.

1.4 — Ativar validação de comentário em hora extra
Problema: comentarioObrigatorioHoraExtra e limiteHoraExtraSemComentario estão em ConfiguracaoEmprego, têm UI parcial em OpcoesRegistroScreen, mas nenhum UseCase os consulta.

Ação:

Em RegistrarPontoUseCase (ou onde o ponto é salvo), após calcular o saldo do dia, verificar se:
minutosTrabalhados > jornadaPrevista + limiteHoraExtraSemComentario
comentarioObrigatorioHoraExtra == true
comentario.isNullOrBlank()
Se todas verdadeiras, retornar erro com mensagem clara
Adicionar campo de comentário obrigatório na tela de registro de ponto quando a condição for detectada
Indicador de sucesso: Ao tentar salvar ponto com hora extra sem comentário e flag ativada, o sistema bloqueia com mensagem.

1.5 — Completar filtro de feriados por UF
Problema: FeriadoEntity tem uf e municipio, VerificarDiaEspecialUseCase aceita os parâmetros, mas a query do FeriadoDao nunca filtra por eles.

Ação:

Atualizar buscarPorDataEEmprego no FeriadoDao para incluir filtro por uf quando disponível:

AND (uf IS NULL OR uf = :ufEmprego)
Garantir que EmpregoEntity tenha uf e que o UseCase o passe
Feriados municipais só aparecem para o município correto
Indicador de sucesso: Teste com 2 empregos em UFs diferentes mostra feriados estaduais diferentes para cada um.

FASE 2 — Confiabilidade e Testes
Objetivo: Cobrir os cálculos críticos com testes, eliminar falhas silenciosas.

Duração estimada: 2 semanas

2.1 — Cobertura mínima dos UseCases de cálculo
Os UseCases sem teste representam risco direto ao usuário — um bug de cálculo pode fazer o trabalhador perder horas sem perceber. Prioridade máxima:

UseCase	Cenários a testar
ObterResumoDiaCompletoUseCase	Dia normal, feriado, atestado, declaração, falta injustificada, dia com 3 turnos (6 pontos)
CalcularBancoHorasUseCase	Período simples, com CompensacaoBanco, com ajuste manual, com fechamento anterior
PontoIntervaloMapper	2 pontos, 4 pontos, 6 pontos, tolerância aplicada, tolerância não aplicada, intervalo exato no mínimo
AusenciaRegras	Cada tipo de ausência com e sem ponto
calcularResultadoAusenciaDia	Todos os comportamentos de ComportamentoAusencia
Indicador de sucesso: Cobertura dos UseCases acima ≥ 80%.

2.2 — Teste de migration do banco
Problema: MigrationTest.kt existe mas provavelmente não cobre todas as migrations recentes.

Ação:

Para cada migration nova (a partir da versão atual), adicionar teste que:
Abre banco na versão N
Roda a migration
Verifica schema na versão N+1
Verifica que dados existentes não foram corrompidos
Indicador de sucesso: Todos os testes de migration passam. Nenhuma migration usa fallbackToDestructiveMigration.

2.3 — Eliminar chamadas de banco na main thread
Problema: Apenas 5 instâncias de withContext(Dispatchers.IO) foram encontradas nos UseCases. Chamadas ao Room fora de IO thread causam StrictMode violations e potencial ANR.

Ação:

Auditar todos os UseCases que chamam repository.buscar*() diretamente
Garantir que toda chamada suspensa ao Room esteja ou em viewModelScope.launch(Dispatchers.IO) ou que o DAO seja declarado como suspend fun (Room garante IO internamente para funções suspend)
Room com suspend fun já roda em IO por padrão — confirmar que todos os DAOs usam suspend ou retornam Flow
Indicador de sucesso: Nenhum NetworkOnMainThreadException ou Room main-thread warning em StrictMode.

2.4 — Remover dead I/O no loop de banco de horas
Status: Parcialmente corrigido nesta sessão (removidas variáveis mortas de calcularBancoHorasInterno).

Pendente: calcularBancoHoras ainda busca pontos do repositório e passa para calcularBancoHorasInterno, que não usa mais a lista. Remover o parâmetro da cadeia pública (calcular, calcularBancoHoras) ou manter para derivar dataInicio (verificar qual uso resta).

Indicador de sucesso: Nenhuma busca dupla de VersaoJornada por dia no loop.

2.5 — Paginação na tela de histórico
Problema: HistoryScreen pode emitir centenas/milhares de pontos via Flow sem paginação. Com dados de anos, isso se torna lento.

Ação:

Migrar PontoDao queries de histórico para PagingSource com Pager
Atualizar HistoryViewModel para usar Flow<PagingData<Ponto>>
Usar LazyPagingItems no Compose
Indicador de sucesso: Histórico com 2000 pontos carrega em < 300ms no primeiro frame. Scroll suave sem jank.

FASE 3 — Limpeza e Modernização
Objetivo: Remover campos mortos, unificar configurações, deixar o schema limpo.

Duração estimada: 1 semana

3.1 — Decisão sobre campos de foto (7 campos)
Os campos fotoRegistrarPontoOcr, fotoValidarComprovante, fotoBackupNuvemHabilitado, fotoBackupApenasWifi, fotoApenasCamera, fotoIncluirLocalizacaoExif, fotoCorrecaoOrientacao estão configurados na UI mas não controlam nada.

Ação para cada campo:

Campo	Ação
fotoRegistrarPontoOcr	Implementar — OCR já existe, conectar o toggle para ativar/desativar sugestão automática
fotoValidarComprovante	Implementar — ao abrir foto salva, rodar OCR e verificar se NSR/data batem com o ponto
fotoBackupNuvemHabilitado	Manter — já há CloudBackupWorker, conectar ao toggle
fotoBackupApenasWifi	Manter — passar como constraint no WorkManager
fotoApenasCamera	Implementar — remover opção de galeria em CameraCaptureScreen quando ativo
fotoIncluirLocalizacaoExif	Implementar — ao salvar foto, escrever GPS nos metadados EXIF
fotoCorrecaoOrientacao	Implementar — usar ExifInterface para corrigir orientação antes de salvar
3.2 — Remover campo deprecated subTipoFolga
Ação:

Migration: copiar dados relevantes se necessário, depois remover a coluna (via recriação da tabela no SQLite)
Remover toda referência no código
Remover do enum TipoFolga se aplicável
3.3 — Consolidar configurações de banco de horas
Problema: bancoHorasHabilitado existe em ConfiguracaoEmprego (legacy) e VersaoJornada. Dois campos, mesma responsabilidade.

Ação:

Migration: remover bancoHorasHabilitado de ConfiguracaoEmprego
Atualizar todos os acessos para usar VersaoJornada.bancoHorasHabilitado
3.4 — Implementar ciclos de banco para todos os períodos
Problema: periodoBancoDias, periodoBancoSemanas, periodoBancoAnos nunca são lidos. Apenas meses funciona.

Ação:

Criar calcularDataFimCiclo() em VersaoJornada que lida com todos os 4 tipos
Atualizar VerificarCicloPendenteUseCase para usar a função genérica
Criar testes para cada tipo de período
3.5 — Tema: eliminar hardcoded colors restantes
Situação: 53 ocorrências de Color(0x...) fora do MaterialTheme. Os principais ofensores foram identificados como HistoryScreen, ResumoCard, CameraCaptureScreen, HistoricoCiclosScreen, PendenciasScreen, FeriadoCard.

Ação:

Para cada arquivo, substituir Color(0xFF22C55E) → MaterialTheme.colorScheme.primary (ou o token semântico correto)
Usar as extensões de tema já existentes no projeto (ThemedBackground, ThemedScaffold)
Para cores de estado (positivo/negativo), usar MaterialTheme.colorScheme.error e criar extensões de tema para as variantes premium
Indicador de sucesso: grep -rn "Color(0x" --include="*.kt" retorna 0 resultados fora de arquivos de tema.

FASE 4 — Completude de Funcionalidades
Objetivo: Fechar o que o domínio prometeu mas não entregou.

Duração estimada: 3 semanas

4.1 — Chamados/Suporte: completar os 3 TODOs
Situação: ChamadoRepositoryImpl tem 3 métodos com TODO:


override suspend fun atualizarStatus(...) = TODO()
override suspend fun salvarAvaliacao(...) = TODO()
override suspend fun sincronizarChamado(...) = TODO()
Ação:

Definir endpoint REST para cada operação (ou Firebase Firestore se já usado)
Implementar atualizarStatus com PATCH no backend
Implementar salvarAvaliacao com rating 1-5 e comentário
Implementar sincronizarChamado via CloudSyncQueueDao (já existe a infraestrutura)
Implementar EmailNotificacaoServiceImpl (2 TODOs: mudança de status, resolução)
4.2 — Biometria na tela de acesso
Situação: biometriaHabilitada existe em Usuario, mas não há UI ou lógica de biometria.

Ação:

Adicionar toggle em PrivacidadeScreen (já existe a tela)
Implementar BiometriaUseCase com BiometricPrompt (AndroidX Biometric)
Na abertura do app: se biometriaHabilitada == true, exibir prompt antes de mostrar dados
Persistir preferência em PreferenciasGlobaisDataStore
4.3 — OCR automático conectado ao toggle
Situação: OCR está totalmente implementado em OcrService. O campo fotoRegistrarPontoOcr não o ativa/desativa.

Ação:

Após captura de comprovante, se fotoRegistrarPontoOcr == true:
Rodar OCR
Extrair data, hora, NSR
Propor ao usuário: "Ponto detectado: 08:07 de 01/04. Registrar?"
Se confirmado, criar Ponto automaticamente
Se fotoRegistrarPontoOcr == false: apenas salvar foto, sem sugestão
4.4 — Validação de comprovante ao abrir foto
Situação: fotoValidarComprovante existe mas não aciona nenhuma validação.

Ação:

Em ComprovanteVisualizacaoScreen, ao carregar foto com ponto associado:
Se fotoValidarComprovante == true, rodar OCR em background
Comparar data/hora/NSR extraídos com o ponto associado
Exibir badge: ✓ Validado / ⚠️ Divergência detectada (com detalhes)
Persistir resultado da validação em FotoComprovanteEntity.validacaoOcr
4.5 — Sincronização em nuvem com fila
Situação: CloudSyncQueueDao existe. CloudBackupRepositoryImpl existe. Faltam Workers que drenom a fila.

Ação:

CloudSyncWorker: a cada mudança em Ponto, Ausencia, Feriado via Room → enfileirar em cloud_sync_queue
Worker periódico (15 min, apenas WiFi se fotoBackupApenasWifi) drena a fila em FIFO
Retry com exponential backoff para falhas de rede
Indicador visual na HomeScreen: ícone de sync (sincronizado / pendente / erro)
4.6 — Notificações de fecho de ciclo e banco negativo
Situação: NotificacoesScreen tem UI mas TODO na persistência de preferências.

Ação:

Persistir todas as preferências de notificação em PreferenciasGlobaisDataStore
BancoHorasNotificationWorker: se saldo < -60 min ao final do dia, notificar
FechamentoCicloNotificationWorker: diasUteisLembreteFechamento dias antes do fim do ciclo, notificar
Usar NotificationCompat com deep link para a tela relevante
4.7 — Zeramento de saldo semanal/por período RH
Situação: zerarSaldoSemanal e zerarSaldoPeriodoRH estão persistidos mas sem implementação.

Ação:

Em CalcularBancoHorasUseCase, ao calcular o período, verificar se há marcos de zeragem:
Se zerarSaldoSemanal == true: resetar acumulador a cada início de semana definido em primeiroDiaSemana
Se zerarSaldoPeriodoRH == true: resetar no diaInicioFechamentoRH
Alternativamente: criar FechamentoPeriodo automático nos marcos
FASE 5 — Experiência do Usuário
Objetivo: Tornar o app mais claro, responsivo e útil no dia a dia.

Duração estimada: 2 semanas

5.1 — Painel de configurações unificado
Problema: O usuário configura toleranciaVoltaIntervaloMinutos em EditarVersaoScreen, mas os campos de foto ficam em OpcoesRegistroScreen e os de localização em LocalizacaoTrabalhoScreen. Não há um painel único.

Ação:

Reorganizar SettingsMainScreen em 5 seções claras:
Jornada: carga horária, tolerâncias, intervalos
Registro: NSR, foto, câmera, OCR, localização
Banco de horas: ciclo, período, zeragem, lembrete
Notificações: lembretes, alertas, frequência
Segurança e privacidade: biometria, backup, exportação
Cada seção com toggle global e configurações expandíveis
Destacar visualmente quais configurações estão ativas vs. padrão
5.2 — Indicadores de status na HomeScreen
Ação:

Badge de sync na barra superior (sincronizado / N itens pendentes)
Card de alerta se banco de horas estiver negativo há mais de 3 dias
Destaque visual se o dia atual tem hora extra acima do limite configurado
Sugestão de comentário se comentarioObrigatorioHoraExtra está ativo e há hora extra
5.3 — ResumoCard com barra de progresso única
Status: Identificado como pendente desde a sessão anterior (Task C2).

Ação:

Substituir as 3 barras de progresso individuais por 1 barra horizontal na base do card
Barra representa % da jornada cumprida (0% a 100%, com overflow para hora extra)
Marcadores de hora na escala (ex: 4h, 6h, 8h)
Cor da barra muda por status: amarelo (< 80%), verde (completo), azul (hora extra)
5.4 — Tela de ausências exibida no dia correto
Status: Bug identificado na sessão anterior (Task C1). selecionarData() em HomeViewModel não limpa dados obsoletos.

Ação:

Em selecionarData(), antes de disparar o carregamento:

_uiState.update { it.copy(
pontosHoje = emptyList(),
ausenciasDoDia = emptyList(),
ausenciaDoDia = null,
feriadosDoDia = emptyList(),
resumoDiaCompleto = null
) }
Garantir que a lista de ausências sempre reflete o dia selecionado, não o anterior
5.5 — Exportação completa de dados do usuário (LGPD)
Situação: CSV/PDF parciais existem, mas sem exportação completa da conta.

Ação:

ExportarDadosContaUseCase: gera ZIP com:
Todos os pontos (CSV)
Todas as ausências (CSV)
Configurações do emprego (JSON)
Versões de jornada (JSON)
Comprovantes (imagens)
Disponível em PrivacidadeScreen → "Baixar meus dados"
Prazo máximo de geração: 30 segundos (progressão com WorkManager)
Cronograma Consolidado
Fase	Semana	Entregas
Fase 1	Sem 1	Tolerância mapeada, CompensacaoBanco corrigido, duplicação removida, validação hora extra, feriados por UF
Fase 2	Sem 2-3	Testes dos UseCases críticos, migration tests, paginação histórico, limpeza IO
Fase 3	Sem 4	Campos de foto conectados, subTipoFolga removido, banco de horas unificado, tema completo
Fase 4	Sem 5-7	Chamados completos, biometria, OCR automático, sync em nuvem, notificações, zeragem de saldo
Fase 5	Sem 8-9	Settings unificado, HomeScreen com indicadores, ResumoCard, ausências corrigidas, exportação LGPD
Indicadores Globais de Sucesso
Indicador	Meta
Campos mortos no schema	0
Flags sem efeito	0
Cobertura de testes (UseCases críticos)	≥ 80%
Hardcoded colors fora de arquivos de tema	0
TODOs em código de produção	0
Tempo de carregamento do histórico (2000 registros)	< 300ms
Saldo do banco após CompensacaoBanco sem ponto	Correto (débito aplicado)
Tolerância de intervalo respeitada conforme configuração	Confirmado por teste
Por onde quer começar? A Fase 1 tem o maior retorno imediato — especialmente o item 1.1 (tolerância de intervalo), que pode estar silenciosamente zerando um benefício que o usuário configurou.