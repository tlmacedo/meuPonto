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
    ("Lixeira", "trash", "Lixeira"),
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
    ("Salvar", "check", "Salvar uma seção ou formulário"),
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
    ("UsarItem", "check-circle", "Usar / definir como em uso"),
    ("Alerta", "warning", "Alerta / divergência (cor de warning do tema)"),
    ("Fechar", "x", "Fechar / limpar seleção"),
    ("Comparar", "git-diff", "Comparar duas versões"),
    ("Filtro", "funnel-simple", "Filtrar uma lista"),
    ("VerImagem", "eye", "Ver a imagem / comprovante anexado"),
]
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
    val {nome}: ImageVector by lazy {{ icone("{nome}", "{d}") }}

''')
saida.append('''    private fun icone(nome: String, caminho: String): ImageVector =
        ImageVector.Builder(
            name = "IconesApp.$nome",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 256f,
            viewportHeight = 256f,
        ).addPath(
            pathData = PathParser().parsePathString(caminho).toNodes(),
            fill = SolidColor(Color.Black),
        ).build()
}
''')
open(destino, "w").write("".join(saida))
print(len(MAPA), "ícones")
