// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/theme/Color.kt
package br.com.tlmacedo.meuponto.presentation.theme

import androidx.compose.ui.graphics.Color

// ============================================================================
// Cores Padrão (Default Material)
// ============================================================================
val DefaultPrimary = Color(0xFF6750A4)
val DefaultSecondary = Color(0xFF625B71)
val DefaultTertiary = Color(0xFF7D5260)

// ============================================================================
// Cores Primárias — Material 3 Moderno (visual padrão do MeuPonto)
//
// Nomes legados (SidiaBlue etc.) preservados por compatibilidade de código.
// Este é o acento único do app no visual padrão: um azul confiante, sem
// metáfora decorativa — a cor vive na hierarquia, não em um tema.
// O visual "Painel de Embarque" (opcional, em Aparência) usa sua própria
// paleta em PainelCaixa/PainelAmbar/etc., mais abaixo neste arquivo.
// ============================================================================
val SidiaBlue = Color(0xFF3059E3)      // Azul principal (ação primária, modo claro)
val SidiaGreen = Color(0xFF0F9D74)     // Verde (sucesso/saldo positivo)
val SidiaNavy = Color(0xFF181C25)      // Texto principal sobre superfícies claras
val SidiaMediumGray = Color(0xFF5B6472) // Cinza neutro (rótulos secundários)
val SidiaLightGray = Color(0xFFF7F8FA) // Fundo neutro claro

// Cores de Apoio
val SidiaDarkBlue = Color(0xFF1B2E73)      // Azul escuro (on-container)
val SidiaSoftGreen = Color(0xFFDCF3EA)     // Verde suave (container)
val SidiaDarkGreen = Color(0xFF0B4A38)     // Verde escuro (on-container)

val Primary = SidiaBlue
val OnPrimary = Color.White
val Secondary = SidiaGreen
val OnSecondary = Color.White

// ============================================================================
// Cores de Superfície
// ============================================================================
val Surface = Color(0xFFFFFFFF)
val SurfaceVariant = Color(0xFFEEF1F5)
val OnSurface = SidiaNavy
val OnSurfaceVariant = Color(0xFF5B6472)

// ============================================================================
// Cores de Background
// ============================================================================
val Background = SidiaLightGray
val OnBackground = SidiaNavy

// ============================================================================
// Cores Semânticas - Status
// ============================================================================
val Success = Color(0xFF28A745)
val SuccessLight = Color(0xFFD4EDDA)
val OnSuccess = Color.White

val Warning = Color(0xFFFFC107)
val WarningLight = Color(0xFFFFF3CD)
val OnWarning = Color(0xFF856404)

val Error = Color(0xFFDC3545)
val ErrorLight = Color(0xFFF8D7DA)
val OnError = Color.White

val Info = Color(0xFF3B82F6)
val InfoLight = Color(0xFFDBEAFE)
val OnInfo = Color.White

val PurpleFeriado = Color(0xFF9C27B0)
val Teal = Color(0xFF00897B)
val Cyan = Color(0xFF00BCD4)
val Rose = Color(0xFFE91E63)
val Amber = Color(0xFFFF9800)
val AmberDark = Color(0xFFFFA000)
val OrangeWarning = Color(0xFFE67E22)
val Indigo = Color(0xFF3949AB)
val IndigoContainer = Color(0xFFE8EAF6)
val MaterialBlue = Color(0xFF1976D2)
val MaterialGreen = Color(0xFF4CAF50)
val MaterialGreenDark = Color(0xFF388E3C)
val MaterialRed = Color(0xFFF44336)
val MaterialPurple = Color(0xFF7B1FA2)
val DeepPurple = Color(0xFF673AB7)
val MediumGray = Color(0xFF616161)

// Dark-mode semantic backgrounds for banners
val DarkGreenBg = Color(0xFF0D2B1A)
val DarkGreenContent = Color(0xFF4ADE80)
val DarkBlueBg = Color(0xFF0D1F3C)
val DarkBlueContent = Color(0xFF60A5FA)
val DarkRedBg = Color(0xFF2D0A0A)
val DarkRedContent = Color(0xFFF87171)

// ============================================================================
// Cores de Ponto
// ============================================================================
val EntradaColor = Color(0xFF10B981)      // Verde para entrada
val EntradaBg = Color(0xFFD1FAE5)         // Fundo verde claro
val SaidaColor = Color(0xFFEF4444)        // Vermelho para saída
val SaidaBg = Color(0xFFFEE2E2)           // Fundo vermelho claro

// ============================================================================
// Cores do Tema Escuro — Material 3 Moderno
// ============================================================================
val DarkPrimary = Color(0xFF7C94FF)    // Azul claro sobre fundo escuro
// Botão de bater ponto: fundos sólidos escuros o bastante para texto branco (contraste ≥ 4:1)
val BotaoEntradaFundo = Color(0xFF0D8A64)
val BotaoSaidaFundo = Color(0xFFD23B3B)

val DarkSecondary = Color(0xFF34D399)  // Verde vivo para Dark Mode
val DarkSurface = Color(0xFF171B24)
val DarkSurfaceVariant = Color(0xFF232834)
val DarkBackground = Color(0xFF10131A)
val DarkOnSurface = Color(0xFFF0F2F5)
val DarkOnSurfaceVariant = Color(0xFF9AA3B2)
val DarkOnBackground = Color(0xFFF0F2F5)

// Cores de Ponto - Tema Escuro (mais vibrantes)
val DarkEntradaColor = Color(0xFF34D399)   // Verde mais vibrante
val DarkEntradaBg = Color(0xFF064E3B)      // Fundo verde escuro
val DarkSaidaColor = Color(0xFFF87171)     // Vermelho mais vibrante
val DarkSaidaBg = Color(0xFF7F1D1D)        // Fundo vermelho escuro

// Cores de Status - Tema Escuro (mais vibrantes)
val DarkSuccess = Color(0xFF34D399)
val DarkSuccessLight = Color(0xFF065F46)
val DarkWarning = Color(0xFFFBBF24)
val DarkWarningLight = Color(0xFF78350F)
val DarkError = Color(0xFFF87171)
val DarkErrorLight = Color(0xFF7F1D1D)
val DarkInfo = Color(0xFF60A5FA)
val DarkInfoLight = Color(0xFF1E3A5F)

// ============================================================================
// Cores de Texto - Alto Contraste
// ============================================================================
val TextPrimary = Color(0xFFF1F5F9)        // Texto principal claro
val TextSecondary = Color(0xFFCBD5E1)      // Texto secundário com bom contraste
val TextTertiary = Color(0xFF94A3B8)       // Texto terciário
val TextMuted = Color(0xFF64748B)          // Texto apagado (usar com moderação)

// ============================================================================
// 🎯 SIDIA PREMIUM DARK
// ============================================================================

// 🌑 Fundo base (deep dark)
val SidiaPremiumBackground = Color(0xFF020617)

// 🧊 Superfícies (glass effect)
val SidiaPremiumSurface = Color(0xFF0B1120)
val SidiaPremiumSurfaceSoft = Color(0xFF0F172A)

// 🧱 Bordas suaves
val SidiaPremiumBorder = Color(0xFF1E293B)

// ✍️ Texto
val SidiaPremiumTextPrimary = Color(0xFFF8FAFC)
val SidiaPremiumTextSecondary = Color(0xFF94A3B8)

// 🔵 Azul principal (mais vibrante que o atual)
val SidiaPremiumBlue = Color(0xFF3B82F6)

// 🟢 Verde (sucesso/meta)
val SidiaPremiumGreen = Color(0xFF22C55E)

// 🔴 Vermelho (erro/falta)
val SidiaPremiumRed = Color(0xFFEF4444)

// 🟣 Destaque secundário
val SidiaPremiumPurple = Color(0xFFA855F7)

// 🟡 Warning
val SidiaPremiumOrange = Color(0xFFF59E0B)

// 🌈 Gradiente base (para usar nos componentes)
val SidiaPremiumGradientStart = Color(0xFF0B1F3A)
val SidiaPremiumGradientEnd = Color(0xFF050B18)

// ============================================================================
// Painel de Embarque — tokens do componente split-flap
//
// Independentes de tema claro/escuro: o painel é sempre a caixa escura do
// instrumento físico, para que a "linha de partida" continue reconhecível
// em qualquer modo. Usados por SplitFlapBoard e correlatos.
// ============================================================================
val PainelCaixa = Color(0xFF1C1E1F)         // Carcaça do painel (fundo do flap)
val PainelCaixaClara = Color(0xFF26282A)    // Painel mais próximo da câmera (linha ativa)
val PainelCostura = Color(0xFF3A3D40)       // Linha fina entre as réguas/flaps
val PainelMarfim = Color(0xFFF2E8D5)        // Caractere do flap (texto sobre a caixa)
val PainelMarfimApagado = Color(0xFF8A8577) // Caractere inativo/histórico
val PainelAmbar = Color(0xFFF0A93B)         // Sinalização/realce do painel
val PainelAmbarProfundo = Color(0xFFB36B12) // Âmbar para uso sobre fundos claros

// Verde/vermelho-sinal calibrados para textos sobre o fundo sempre-escuro do
// painel (contraste ≥4.5:1 em PainelCaixa, independente do tema claro/escuro
// do app) — mesmos valores de DarkEntradaColor/DarkSaidaColor, com nome que
// deixa clara a razão de uso.
val PainelVerde = DarkEntradaColor
val PainelVermelho = DarkSaidaColor

// ============================================================================
// Extrato Bancário — tokens do visual opcional "recibo"
//
// Adaptam claro/escuro (ao contrário do Painel): papel/tinta em modo claro,
// "extrato à luz de tela" em modo escuro. Números em monoespaçada do sistema.
// ============================================================================
val ExtratoPapelClaro = Color(0xFFFAF8F3)       // Papel térmico
val ExtratoTintaClaro = Color(0xFF1A1A1A)       // Tinta densa
val ExtratoTintaApagadaClaro = Color(0xFF6B6558) // Tinta secundária/carimbo apagado
val ExtratoLinhaClaro = Color(0xFFD8D2C2)       // Linha pontilhada do recibo

val ExtratoPapelEscuro = Color(0xFF1B1A17)
val ExtratoTintaEscuro = Color(0xFFEDE9DD)
val ExtratoTintaApagadaEscuro = Color(0xFF9C9585)
val ExtratoLinhaEscuro = Color(0xFF3A382F)

val ExtratoVerdeCedula = Color(0xFF1B7A3D)      // Saldo positivo (modo claro)
val ExtratoVerdeCedulaEscuro = Color(0xFF3FBE68)
val ExtratoVermelho = Color(0xFFB02E2E)         // Saldo negativo (modo claro)
val ExtratoVermelhoEscuro = Color(0xFFE5675F)

// ============================================================================
// Carteira de Trabalho (CTPS) — tokens do visual opcional "documento oficial"
//
// Papel kraft/creme, tinta de caneta azul, carimbos vermelho/verde só para
// status. Adaptam claro/escuro.
// ============================================================================
val CtpsKraftClaro = Color(0xFFF1E9D8)
val CtpsTintaCanetaClaro = Color(0xFF234B76)
val CtpsTintaApagadaClaro = Color(0xFF7A6F58)
val CtpsLinhaClaro = Color(0xFFD9CBA9)

val CtpsKraftEscuro = Color(0xFF221D16)
val CtpsTintaCanetaEscuro = Color(0xFFA9C6EA)
val CtpsTintaApagadaEscuro = Color(0xFFA79A7E)
val CtpsLinhaEscuro = Color(0xFF433A29)

val CtpsCarimboVerde = Color(0xFF2E7D4F)
val CtpsCarimboVerdeEscuro = Color(0xFF4FBE85)
val CtpsCarimboVermelho = Color(0xFFB23A2E)
val CtpsCarimboVermelhoEscuro = Color(0xFFE07A6B)
