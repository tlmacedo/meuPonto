# Uso: npm pack @phosphor-icons/core@2.1.1 numa pasta vazia, extrair e rodar:
#   python3 -I tools/gerar_icones.py <pasta>/package/assets/regular app/src/main/java/br/com/tlmacedo/meuponto/presentation/theme/icones/IconesApp.kt
"""Gera IconesApp.kt a partir dos SVGs Phosphor Regular (viewBox 256, um <path> por ícone)."""
import re, sys
pasta_svg, destino = sys.argv[1], sys.argv[2]
# Conceito do app -> ícone Phosphor. Um ícone por conceito (padrão C-86).
MAPA = [
    ("Emprego", "briefcase", "Emprego / gestão de empregos"),
    ("Empresa", "buildings", "Empresa (lista de empregos, logo ausente)"),
    ("TrocarEmprego", "arrows-left-right", "Trocar o emprego ativo"),
    ("Calculadora", "calculator", "Calculadora de salário"),
    ("Calendario", "calendar-dots", "Calendário"),
    ("Historico", "clock-counter-clockwise", "Histórico de dias"),
    ("EventosSaldo", "arrow-counter-clockwise", "Eventos de saldo (inícios e reinícios do banco)"),
    ("Relatorios", "files", "Relatórios (seção)"),
    ("EspelhoPonto", "file-text", "Espelho de ponto (PDF/CSV)"),
    ("Graficos", "chart-bar", "Gráficos do ponto"),
    ("Pendencias", "warning-circle", "Pendências e inconsistências"),
    ("HorasExtras", "timer", "Horas extras"),
    ("ExplicacaoSaldo", "math-operations", "Como o saldo foi calculado"),
    ("Conciliacao", "scales", "Conciliação com o extrato da empresa"),
    ("Ajustes", "sliders-horizontal", "Configurações gerais"),
    ("Aparencia", "palette", "Aparência e tema"),
    ("Notificacoes", "bell", "Notificações e lembretes"),
    ("Privacidade", "lock", "Privacidade e biometria"),
    ("Jornada", "calendar-check", "Configuração de jornada"),
    ("BackupNuvem", "cloud-arrow-up", "Backups e dados (seção)"),
    ("Dados", "database", "Gerenciar dados"),
    ("Lixeira", "trash", "Excluir item / lixeira"),
    ("Auditoria", "list-checks", "Auditoria de alterações"),
    ("Comprovante", "receipt", "Comprovantes"),
    ("Informacao", "info", "Sobre / informação"),
    ("Chamados", "chat-circle-dots", "Suporte e chamados"),
    ("Ajuda", "question", "Ajuda"),
    ("Atualizacao", "download-simple", "Atualização de software"),
    ("App", "device-mobile", "Informações do app"),
    ("Novidades", "newspaper", "Histórico de alterações (novidades)"),
    ("Ponto", "clock", "Registro de ponto"),
    ("BancoHoras", "hourglass", "Banco de horas"),
    ("Ferias", "island", "Férias"),
    ("Camera", "camera", "Câmera"),
    ("Galeria", "images", "Galeria de imagens"),
    ("Ausencia", "calendar-x", "Ausência"),
    ("Avancar", "caret-right", "Seta de navegação (abrir)"),
    ("Expandir", "caret-down", "Expandir seção"),
    ("Recolher", "caret-up", "Recolher seção"),
    ("Limpar", "x-circle", "Limpar o conteúdo de um campo"),
    ("Anterior", "caret-left", "Seta de navegação (voltar; mês anterior)"),
    ("Regras", "shield-check", "Validação e regras"),
    ("Salvar", "check", "Salvar / confirmar (check simples)"),
    ("Noturno", "moon", "Hora noturna"),
    ("Cargo", "identification-badge", "Cargo e função"),
    ("Adicionar", "plus", "Adicionar / criar item"),
    ("Editar", "pencil-simple", "Editar item"),
    ("Local", "map-pin", "Local de trabalho (geofencing)"),
    ("Copiar", "copy", "Copiar / duplicar"),
    ("CargaHoraria", "clock-countdown", "Carga horária (jornada do dia/semana)"),
    ("Reiniciar", "arrows-clockwise", "Recalcular / reiniciar ciclo"),
    ("MaisAcoes", "dots-three-vertical", "Menu de mais ações do cartão (três pontos)"),
    ("Arquivar", "archive", "Arquivar item"),
    ("Restaurar", "arrow-u-up-left", "Restaurar item arquivado"),
    ("UsarItem", "check-circle", "Usar / concluído / confirmado (check em círculo)"),
    ("Alerta", "warning", "Alerta / divergência (cor de warning do tema)"),
    ("Fechar", "x", "Fechar / limpar seleção"),
    ("Comparar", "git-diff", "Comparar duas versões"),
    ("Filtro", "funnel-simple", "Filtrar uma lista"),
    ("VerImagem", "eye", "Ver / mostrar (imagem, comprovante, senha)"),
    # Conceitos acrescentados para cobrir todo o mapeamento Material -> IconesApp (docs/superpowers/plans/icones-mapeamento.md).
    ("Buscar", "magnifying-glass", "Buscar / pesquisar"),
    ("ZoomMais", "magnifying-glass-plus", "Aproximar (zoom)"),
    ("ZoomMenos", "magnifying-glass-minus", "Afastar (zoom)"),
    ("Compartilhar", "share-network", "Compartilhar"),
    ("Enviar", "paper-plane-tilt", "Enviar (direcional)"),
    ("AbrirExterno", "arrow-square-out", "Abrir em outro app ou tela externa (direcional)"),
    ("Voltar", "arrow-left", "Voltar (seta da barra superior; direcional)"),
    ("Seguir", "arrow-right", "Seta para a direita / seguir (direcional)"),
    ("SetaBaixo", "arrow-down", "Seta para baixo"),
    ("Entrada", "sign-in", "Entrada de ponto (direcional)"),
    ("Saida", "sign-out", "Saída de ponto (direcional)"),
    ("Inicio", "house", "Início / home"),
    ("Pessoa", "user", "Pessoa / perfil"),
    ("Desbloqueado", "lock-open", "Desbloqueado"),
    ("Biometria", "fingerprint", "Impressão digital / biometria"),
    ("Seguranca", "shield", "Segurança / proteção"),
    ("Verificado", "seal-check", "Verificado / autêntico"),
    ("Sugestao", "sparkle", "Sugestão automática / destaque (IA)"),
    ("LimparTudo", "broom", "Limpar tudo / esvaziar"),
    ("Recorrente", "repeat", "Recorrência / repetição"),
    ("Alarme", "alarm", "Alarme / lembrete agendado"),
    ("Erro", "warning-octagon", "Erro (mais grave que o Alerta)"),
    ("LocalDesligado", "map-pin-simple-line", "Local indisponível / localização desligada"),
    ("MinhaPosicao", "crosshair", "Minha posição (GPS)"),
    ("Mapa", "map-trifold", "Mapa"),
    ("AdicionarFoto", "camera-plus", "Adicionar foto"),
    ("VirarCamera", "camera-rotate", "Alternar câmera"),
    ("Flash", "lightning", "Flash ligado / raio"),
    ("FlashDesligado", "lightning-slash", "Flash desligado"),
    ("Imagem", "image", "Imagem / foto"),
    ("ImagemIndisponivel", "image-broken", "Imagem indisponível ou quebrada"),
    ("Recortar", "crop", "Recortar imagem"),
    ("GirarDireita", "arrow-arc-right", "Girar 90° para a direita"),
    ("GirarEsquerda", "arrow-arc-left", "Girar 90° para a esquerda"),
    ("Escanear", "scan", "Escanear documento"),
    ("Ocultar", "eye-slash", "Ocultar / esconder"),
    ("CapturaBloqueada", "camera-slash", "Bloquear captura de tela"),
    ("Temporizador", "clock-clockwise", "Bloquear depois de (tempo fora do app)"),
    ("Documento", "file", "Documento / arquivo genérico"),
    ("ImportarArquivo", "file-arrow-up", "Abrir / importar arquivo"),
    ("ExportarArquivo", "file-arrow-down", "Baixar / exportar arquivo"),
    ("Pdf", "file-pdf", "Arquivo PDF"),
    ("Anexo", "paperclip", "Anexo"),
    ("Pasta", "folder-open", "Pasta"),
    ("NuvemBaixar", "cloud-arrow-down", "Baixar da nuvem"),
    ("NuvemDesligada", "cloud-slash", "Nuvem indisponível / sem conexão"),
    ("NuvemSincronizada", "cloud-check", "Nuvem sincronizada"),
    ("Observacao", "chat-text", "Observação / comentário (direcional)"),
    ("Email", "envelope-simple", "E-mail"),
    ("Vibracao", "vibrate", "Vibração"),
    ("Som", "speaker-high", "Som"),
    ("Anuncio", "megaphone", "Anúncio / comunicado"),
    ("Celebracao", "confetti", "Celebração"),
    ("Claro", "sun", "Tema claro"),
    ("Contraste", "circle-half", "Contraste"),
    ("Grade", "squares-four", "Grade / módulos"),
    ("Lista", "list", "Lista (direcional)"),
    ("LinhaDoTempo", "rows", "Linha do tempo / layout em linhas"),
    ("GraficoLinha", "chart-line", "Gráfico de linha (evolução)"),
    ("Ordenar", "sort-ascending", "Ordenar"),
    ("Inverter", "arrows-down-up", "Inverter / trocar na vertical"),
    ("FiltroDesligado", "funnel-simple-x", "Remover filtro"),
    ("SelecionarTudo", "selection-all", "Selecionar tudo"),
    ("Arrastar", "dots-six", "Alça de arrastar"),
    ("Numero", "hash", "Número / código"),
    ("Fixar", "push-pin", "Fixar"),
    ("Dinheiro", "money", "Valor / pagamento"),
    ("Codigo", "code", "Código"),
    ("EmObras", "traffic-cone", "Em construção"),
    ("Remover", "minus", "Remover / diminuir"),
    ("RemoverItem", "minus-circle", "Remover um item"),
    ("TendenciaAlta", "trend-up", "Tendência de alta"),
    ("TendenciaBaixa", "trend-down", "Tendência de baixa"),
    ("TendenciaEstavel", "equals", "Tendência estável"),
    ("Iniciar", "play-circle", "Iniciar / reproduzir"),
    ("Pausar", "pause-circle", "Pausar"),
    ("Saude", "first-aid", "Saúde / atestado"),
    ("Refeicao", "fork-knife", "Refeição"),
    ("Cafe", "coffee", "Café / pausa"),
    ("Escola", "graduation-cap", "Escola / estudo"),
    ("Feriado", "flag", "Feriado / data comemorativa"),
    ("Circulo", "circle", "Opção não marcada"),
    ("Alvo", "target", "Alvo / ajuste fino"),
    ("Toque", "hand-pointing", "Toque / interação"),
    ("Caminhada", "person-simple-walk", "Caminhada / deslocamento"),
    ("Inativo", "prohibit-inset", "Inativo / desativado"),
    ("Obrigatorio", "asterisk", "Opção obrigatória"),
    ("SomDeNotificacao", "music-note", "Som de notificação"),
    ("NaoPerturbe", "bell-slash", "Ignorar o modo Não Perturbe"),
    ("BackupLocal", "floppy-disk", "Backup local no aparelho"),
    ("Cofrinho", "piggy-bank", "Habilitar o banco de horas (guardar saldo)"),
    ("CapturaAutomatica", "navigation-arrow", "Captura automática de localização"),
    ("EstiloSerio", "smiley-meh", "Estilo de mensagem sério"),
    ("EstiloMisturado", "shuffle", "Estilo de mensagem misturado"),
    ("EstiloEngracado", "smiley", "Estilo de mensagem engraçado"),
    ("EstiloSarcastico", "mask-happy", "Estilo de mensagem sarcástico"),
    ("SaldoInicial", "hourglass-high", "Saldo inicial do banco de horas"),
    ("Limite", "gauge", "Limite / teto (horas extras)"),
]
# Conceitos direcionais: espelham em idiomas da direita para a esquerda (equivalente ao AutoMirrored do Material).
ESPELHAR = {"Avancar", "Anterior", "Voltar", "Seguir", "Enviar", "AbrirExterno", "Entrada", "Saida", "Observacao", "Lista"}
saida = ['''// Arquivo gerado a partir dos ícones Phosphor (Regular, MIT, phosphoricons.com) — padrão de ícones C-86.
// Não editar à mão: acrescente o conceito no gerador e gere de novo. Um ícone por conceito do app.
package br.com.tlmacedo.meuponto.presentation.theme.icones

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/**
 * Catálogo de ícones do Meu Ponto. As telas usam estes nomes (o conceito), nunca o ícone direto: assim o mesmo
 * conceito tem sempre o mesmo ícone e trocar o desenho é mudar um lugar só. Tamanhos: 22dp em listas, 26dp em
 * atalhos; a cor vem do `tint` (em geral `acentoSecundario()`).
 */
object IconesApp {
''']
for nome, arquivo, doc in MAPA:
    svg = open(f"{pasta_svg}/{arquivo}.svg").read()
    caminhos = re.findall(r'<path d="([^"]+)"', svg)
    assert len(caminhos) == 1 and svg.count("<") == 3, f"formato inesperado: {arquivo}"
    d = caminhos[0]
    assert re.fullmatch(r"[MmLlHhVvCcSsQqTtAaZz0-9.,\- ]+", d), arquivo
    saida.append(f'''    /** {doc} (Phosphor `{arquivo}`). */
    val {nome}: ImageVector by lazy {{ icone("{nome}", "{d}", {"true" if nome in ESPELHAR else "false"}) }}
''')
saida.append('''
    private fun icone(nome: String, caminho: String, espelhar: Boolean): ImageVector =
        ImageVector.Builder(
            name = "IconesApp.$nome",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 256f,
            viewportHeight = 256f,
            autoMirror = espelhar,
        ).addPath(
            pathData = PathParser().parsePathString(caminho).toNodes(),
            fill = SolidColor(Color.Black),
        ).build()
}
''')
open(destino, "w").write("".join(saida))
print(len(MAPA), "ícones")
