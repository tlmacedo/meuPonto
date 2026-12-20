# Mapeamento Material Icons para IconesApp

Regra do dono (2026-12-20): os ícones são padrão em todo o app. Telas usam só `IconesApp.<Conceito>` (Phosphor, gerado por `tools/gerar_icones.py`); nunca `Icons.*` do Material. Este documento é a tabela de migração das telas (feita em PRs seguintes) e vale para qualquer ícone novo. A catraca `tools/check_icones.sh` impede novos usos do Material.

Ícones Material sinônimos convergem ao mesmo conceito (um ícone por conceito). As variantes Default/Filled/Outlined/Rounded do mesmo nome contam como um só ícone. `WarningIcon` (HistoryDiaSecoes) é um alias de `Outlined.Warning`. Itens "AMBÍGUO" ou com unificação de sentido próximo devem ser conferidos na tela durante a migração. Os desenhos novos precisam da aprovação visual do dono antes de aparecerem em telas.

Conceitos direcionais (espelham em idiomas RTL, como o AutoMirrored): Avancar, Anterior, Voltar, Seguir, Enviar, AbrirExterno, Entrada, Saida, Observacao, Lista.

| Material | Conceito IconesApp | Observação |
|---|---|---|
| AccessTime | `Ponto` | Relógio; mesmo conceito de Schedule |
| AccountBalance | `BancoHoras` | Usado para saldo do banco de horas (Histórico); não é o banco financeiro |
| AccountBalanceWallet | `BancoHoras` | Saldo; unificado com AccountBalance |
| AccountCircle | `Pessoa` | Perfil; unificado com Person |
| Add | `Adicionar` |  |
| AddAPhoto | `AdicionarFoto` | Novo |
| Adjust | `Alvo` | Novo |
| Alarm | `Alarme` | Lembrete agendado (NotificacoesDiaScreen) |
| Analytics | `Graficos` | Unificado com BarChart |
| ArrowBack (AutoMirrored) | `Voltar` | Novo; direcional |
| ArrowBackIos (AutoMirrored) | `Anterior` | Seta de navegação (mês anterior); unificado com ChevronLeft/KeyboardArrowLeft |
| ArrowDownward | `SetaBaixo` | Novo (Auditoria) |
| ArrowForward (AutoMirrored) | `Seguir` | Novo; direcional |
| ArrowForwardIos (AutoMirrored) | `Avancar` | Unificado com ChevronRight/KeyboardArrowRight |
| AttachFile | `Anexo` | Novo |
| AutoAwesome | `Sugestao` | Novo; 17 usos, brilho de sugestão/IA |
| AutoFixHigh | `Sugestao` | Mesmo sentido de AutoAwesome (correção automática) |
| Autorenew | `Reiniciar` | Ciclo recalculado; unificado com Refresh |
| BarChart | `Graficos` |  |
| BeachAccess | `Ferias` |  |
| Bedtime | `Noturno` | Unificado com DarkMode/Brightness2 |
| Bolt | `Flash` | Novo; unificado com FlashOn |
| Brightness2 | `Noturno` | Lua |
| BrokenImage | `ImagemIndisponivel` | Novo |
| Brush | `Aparencia` |  |
| Business | `Empresa` |  |
| Calculate | `Calculadora` |  |
| CalendarMonth | `Calendario` |  |
| CalendarToday | `Calendario` | Unificado |
| CameraAlt | `Camera` |  |
| Campaign | `Anuncio` | Novo |
| Cancel | `Limpar` | x em círculo; unificado com Clear (campo) por ser o mesmo desenho |
| Celebration | `Celebracao` | Novo |
| Chat (AutoMirrored) | `Chamados` | Tela de chamado |
| ChatBubbleOutline | `Chamados` | Unificado com Chat/QuestionAnswer |
| Check | `Salvar` | Check simples = salvar/confirmar |
| CheckCircle | `UsarItem` | Concluído/confirmado; unificado com TaskAlt |
| ChevronLeft | `Anterior` |  |
| ChevronRight | `Avancar` |  |
| Clear | `Limpar` | Limpar campo; para fechar diálogo use Close |
| Close | `Fechar` |  |
| Cloud | `BackupNuvem` | Unificado |
| CloudDone | `NuvemSincronizada` | Novo |
| CloudDownload | `NuvemBaixar` | Novo |
| CloudOff | `NuvemDesligada` | Novo |
| CloudSync | `BackupNuvem` | Sem equivalente Phosphor claro; unificado |
| CloudUpload | `BackupNuvem` |  |
| Code | `Codigo` | Novo |
| Coffee | `Cafe` | Novo |
| Comment (AutoMirrored) | `Observacao` | Novo; observação do ponto |
| CompareArrows | `Conciliacao` | Maioria dos usos é conciliação; o uso do Histórico (comparação) pode pedir Comparar na migração |
| Construction | `EmObras` | Novo |
| ContentCopy | `Copiar` |  |
| Contrast | `Contraste` | Novo |
| Crop | `Recortar` | Novo |
| DarkMode | `Noturno` |  |
| Delete | `Lixeira` | Excluir item e Lixeira dividem o mesmo ícone |
| DeleteForever | `Lixeira` | Exclusão definitiva; unificado (o texto/cor da tela diferencia) |
| DeleteOutline | `Lixeira` |  |
| DeleteSweep | `LimparTudo` | Novo (vassoura) |
| Description | `Documento` | Novo |
| DirectionsWalk (AutoMirrored) | `Caminhada` | Novo |
| DocumentScanner | `Escanear` | Novo |
| DragHandle | `Arrastar` | Novo |
| Edit | `Editar` |  |
| EditNote | `Editar` |  |
| Email | `Email` | Novo |
| Error | `Erro` | Novo; mais grave que Alerta |
| ErrorOutline | `Erro` | Unificado com Error |
| Event | `Calendario` |  |
| EventBusy | `Ausencia` |  |
| EventRepeat | `Recorrente` | Novo |
| ExpandLess | `Recolher` |  |
| ExpandMore | `Expandir` |  |
| FileDownload | `ExportarArquivo` | Novo |
| FileOpen | `ImportarArquivo` | Novo |
| FilePresent | `Documento` | Unificado com InsertDriveFile/Description |
| FilterList | `Filtro` |  |
| FilterListOff | `FiltroDesligado` | Novo |
| Fingerprint | `Biometria` | Novo |
| Flag | `Feriado` | Novo |
| FlashOff | `FlashDesligado` | Novo |
| FlashOn | `Flash` | Novo |
| FlipCameraAndroid | `VirarCamera` | Novo |
| FolderOpen | `Pasta` | Novo |
| GpsFixed | `MinhaPosicao` | Novo |
| GpsNotFixed | `MinhaPosicao` | Unificado |
| GpsOff | `LocalDesligado` | Novo |
| HelpOutline (AutoMirrored) | `Ajuda` |  |
| HideImage | `ImagemIndisponivel` |  |
| History | `Historico` |  |
| HistoryToggleOff | `Historico` |  |
| Home | `Inicio` | Novo |
| HourglassEmpty | `BancoHoras` |  |
| Image | `Imagem` | Novo |
| Info | `Informacao` |  |
| InsertDriveFile | `Documento` |  |
| KeyboardArrowDown | `Expandir` |  |
| KeyboardArrowLeft (AutoMirrored) | `Anterior` |  |
| KeyboardArrowRight (AutoMirrored) | `Avancar` |  |
| KeyboardArrowUp | `Recolher` |  |
| Launch (AutoMirrored) | `AbrirExterno` | Novo |
| LightMode | `Claro` | Novo |
| List (AutoMirrored) | `Lista` | Novo |
| LocalHospital | `Saude` | Novo |
| LocationCity | `Empresa` |  |
| LocationOff | `LocalDesligado` | Novo |
| LocationOn | `Local` |  |
| Lock | `Privacidade` |  |
| LockOpen | `Desbloqueado` | Novo |
| Login (AutoMirrored) | `Entrada` | Novo; entrada de ponto |
| Logout (AutoMirrored) | `Saida` | Novo; saída de ponto |
| Loop | `Reiniciar` |  |
| Map | `Mapa` | Novo |
| MoreVert | `MaisAcoes` |  |
| MyLocation | `MinhaPosicao` |  |
| NewReleases | `Novidades` |  |
| NoteAlt | `Ausencia` | Usado em "Registrar ausência" |
| Notifications | `Notificacoes` |  |
| Numbers | `Numero` | Novo |
| OpenInNew | `AbrirExterno` |  |
| Palette | `Aparencia` |  |
| PauseCircle | `Pausar` | Novo |
| Payments | `Dinheiro` | Novo |
| Person | `Pessoa` | Novo |
| PhoneAndroid | `App` |  |
| Photo | `Imagem` |  |
| PhotoCamera | `Camera` |  |
| PhotoLibrary | `Galeria` |  |
| PictureAsPdf | `Pdf` | Novo |
| Pin | `Numero` | Código/NSR |
| PinDrop | `Local` |  |
| Place | `Local` |  |
| PlayArrow | `Iniciar` | Novo |
| PlayCircle | `Iniciar` |  |
| PunchClock | `Ponto` |  |
| PushPin | `Fixar` | Novo |
| QuestionAnswer | `Chamados` |  |
| RadioButtonUnchecked | `Circulo` | Novo |
| Receipt | `Comprovante` |  |
| Refresh | `Reiniciar` |  |
| Remove | `Remover` | Novo |
| RemoveCircleOutline | `RemoverItem` | Novo |
| RestartAlt | `Reiniciar` |  |
| Restaurant | `Refeicao` | Novo |
| Restore | `Restaurar` |  |
| RestoreFromTrash | `Restaurar` |  |
| Rotate90DegreesCcw | `GirarEsquerda` | Novo |
| Rotate90DegreesCw | `GirarDireita` | Novo |
| Save | `Salvar` |  |
| Schedule | `Ponto` | Relógio; unificado com AccessTime/PunchClock |
| School | `Escola` | Novo |
| Search | `Buscar` | Novo |
| Security | `Seguranca` | Telas de privacidade usam Privacidade (cadeado); escudo = segurança |
| SelectAll | `SelecionarTudo` | Novo |
| Send (AutoMirrored) | `Enviar` | Novo |
| Settings | `Ajustes` |  |
| Share | `Compartilhar` | Novo |
| Shield | `Seguranca` | Novo |
| Sort (AutoMirrored) | `Ordenar` | Novo |
| Storage | `Dados` |  |
| SwapHoriz | `TrocarEmprego` |  |
| SwapVert | `Inverter` | Novo |
| SystemUpdate | `Atualizacao` |  |
| TaskAlt | `UsarItem` |  |
| Timeline | `GraficoLinha` | Novo |
| Timer | `HorasExtras` | AMBÍGUO: usado também para intervalo/duração; a migração pode pedir conceito próprio |
| Today | `Calendario` |  |
| TouchApp | `Toque` | Novo |
| TrendingDown (AutoMirrored) | `TendenciaBaixa` | Novo |
| TrendingFlat (AutoMirrored) | `TendenciaEstavel` | Novo |
| TrendingUp (AutoMirrored) | `TendenciaAlta` | Novo |
| Tune | `Ajustes` |  |
| UnfoldLess | `Recolher` |  |
| Update | `Reiniciar` | "Atualizar para agora" no seletor de hora |
| Verified | `Verificado` | Novo |
| Vibration | `Vibracao` | Novo |
| ViewModule | `Grade` | Novo |
| ViewTimeline | `LinhaDoTempo` | Novo |
| Visibility | `VerImagem` | Ver/mostrar |
| VisibilityOff | `Ocultar` | Novo |
| VolumeUp | `Som` | Novo |
| Warning | `Alerta` |  |
| WarningAmber | `Alerta` |  |
| Work | `Emprego` |  |
| WorkHistory | `Emprego` |  |
| WorkOff | `Inativo` | Novo |
| WorkOutline | `Emprego` |  |
| ZoomIn | `ZoomMais` | Novo |
| ZoomOut | `ZoomMenos` | Novo |
