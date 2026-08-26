#!/usr/bin/env bash

# -------------------------------------------------
# build_release.sh - Atualiza versionCode/versionName,
# configuração de propaganda e gera o bundle (.aab).
#
# Regra de versão:
# version     = "1.2"
# versionCode = 2
# versionName = "1.2.2"
# -------------------------------------------------

set -euo pipefail

# Entra na pasta raiz do projeto
PROJECT_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$PROJECT_ROOT"

BUILD_GRADLE="app/build.gradle.kts"
WEAR_BUILD_GRADLE="wear/build.gradle.kts"
DATABASE_FILE="app/src/main/java/br/com/tlmacedo/meuponto/data/local/database/MeuPontoDatabase.kt"
BUNDLE_PATH="app/build/outputs/bundle/release/app-release.aab"
WEAR_BUNDLE_PATH="wear/build/outputs/bundle/release/wear-release.aab"
NOTES_ONLY=false

if [[ "${1:-}" == "--notes-only" || "${1:-}" == "-n" ]]; then
    NOTES_ONLY=true
elif [[ "${1:-}" == "--help" || "${1:-}" == "-h" ]]; then
    echo "Uso: $0 [--notes-only]"
    echo ""
    echo "  --notes-only, -n  Gera as informações e notas da versão sem alterar arquivos nem compilar."
    echo ""
    echo "Variáveis opcionais:"
    echo "  RELEASE_NOTES_BASE=tag-ou-commit  Define a base para gerar as notas."
    exit 0
elif [[ -n "${1:-}" ]]; then
    echo "❌ Opção desconhecida: $1"
    echo "Use --help para ver as opções disponíveis."
    exit 1
fi

APPLICATION_ID=""
ROOM_DATABASE_VERSION=""
RELEASE_NOTES_BASE_EFFECTIVE=""
RELEASE_NOTES_BASE_LABEL=""
RELEASE_NOTES_RANGE_LABEL=""
COMMITS_ANALYZED=0
FEATURE_ITEMS=()
FIX_ITEMS=()
TECH_ITEMS=()
OTHER_ITEMS=()
DOC_ITEMS=()

# Mesmos grupos acima, mas só para commits que tocaram o módulo :wear
# (ver collect_wear_release_notes).
WEAR_COMMITS_ANALYZED=0
WEAR_FEATURE_ITEMS=()
WEAR_FIX_ITEMS=()
WEAR_TECH_ITEMS=()
WEAR_OTHER_ITEMS=()
WEAR_DOC_ITEMS=()

read_gradle_string_value() {
    local key="$1"
    local file="${2:-$BUILD_GRADLE}"

    grep -E "^[[:space:]]*$key[[:space:]]*=" "$file" \
        | head -n 1 \
        | sed -E 's/^[[:space:]]*[^=]+=[[:space:]]*"([^"]+)".*/\1/'
}

read_gradle_number_value() {
    local key="$1"
    local file="${2:-$BUILD_GRADLE}"

    grep -E "^[[:space:]]*$key[[:space:]]*=" "$file" \
        | head -n 1 \
        | sed -E 's/^[[:space:]]*[^=]+=[[:space:]]*([0-9]+).*/\1/'
}

extract_application_id() {
    grep -E '^[[:space:]]*applicationId[[:space:]]*=' "$BUILD_GRADLE" \
        | head -n 1 \
        | sed -E 's/^[[:space:]]*applicationId[[:space:]]*=[[:space:]]*"([^"]+)".*/\1/'
}

extract_room_database_version() {
    if [[ ! -f "$DATABASE_FILE" ]]; then
        echo "não encontrado"
        return
    fi

    grep -E '^[[:space:]]*version[[:space:]]*=[[:space:]]*[0-9]+' "$DATABASE_FILE" \
        | head -n 1 \
        | sed -E 's/^[[:space:]]*version[[:space:]]*=[[:space:]]*([0-9]+).*/\1/'
}

git_value_or_default() {
    local default_value="$1"
    shift

    if git rev-parse --is-inside-work-tree >/dev/null 2>&1; then
        "$@" 2>/dev/null || echo "$default_value"
    else
        echo "$default_value"
    fi
}

ler_valor_secrets() {
    local chave="$1"

    [[ -f "secrets.properties" ]] || return 0

    grep -E "^[[:space:]]*$chave[[:space:]]*=" "secrets.properties" \
        | head -n 1 \
        | sed -E "s/^[[:space:]]*$chave[[:space:]]*=[[:space:]]*//"
}

# Publica a versão real (lida do próprio build.gradle.kts) no backend de
# suporte, eliminando a digitação manual na tela de Configurações do Desktop.
# Nunca falha o release: em caso de erro, apenas avisa e segue.
publicar_versao_no_backend() {
    local version_name="$1"
    local version_code="$2"

    local base_url
    base_url="$(ler_valor_secrets "CHAMADO_API_BASE_URL_RELEASE")"
    base_url="${base_url:-https://meuponto.tech}"

    local release_api_key
    release_api_key="$(ler_valor_secrets "RELEASE_API_KEY")"

    if [[ -z "$release_api_key" ]]; then
        echo "⚠️  RELEASE_API_KEY não configurada em secrets.properties."
        echo "   Atualize manualmente em Desktop → Configurações → Versão do App Mobile."
        return 0
    fi

    local http_status
    http_status="$(curl -s -o /dev/null -w "%{http_code}" --max-time 10 \
        -X PATCH "$base_url/api/v1/release/app-versao" \
        -H "Content-Type: application/json" \
        -H "X-Release-Api-Key: $release_api_key" \
        -d "{\"versionName\":\"$version_name\",\"versionCode\":$version_code}" \
        2>/dev/null || echo "000")"

    if [[ "$http_status" == "200" ]]; then
        echo "✅ Versão publicada no backend: $version_name (build $version_code)."
    else
        echo "⚠️  Falha ao publicar a versão no backend (HTTP $http_status)."
        echo "   Atualize manualmente em Desktop → Configurações → Versão do App Mobile."
    fi
}

git_has_uncommitted_changes() {
    if ! git rev-parse --is-inside-work-tree >/dev/null 2>&1; then
        echo "não disponível"
        return
    fi

    if [[ -n "$(git status --porcelain)" ]]; then
        echo "sim"
    else
        echo "não"
    fi
}

detect_release_notes_base() {
    RELEASE_NOTES_BASE_EFFECTIVE=""
    RELEASE_NOTES_BASE_LABEL="sem histórico Git disponível"
    RELEASE_NOTES_RANGE_LABEL="HEAD"

    if ! git rev-parse --is-inside-work-tree >/dev/null 2>&1; then
        return
    fi

    local manual_base="${RELEASE_NOTES_BASE:-}"
    if [[ -n "$manual_base" ]]; then
        if git rev-parse --verify --quiet "${manual_base}^{commit}" >/dev/null; then
            RELEASE_NOTES_BASE_EFFECTIVE="$manual_base"
            RELEASE_NOTES_BASE_LABEL="manual: $manual_base"
            RELEASE_NOTES_RANGE_LABEL="$manual_base..HEAD"
            return
        fi

        echo "⚠️  RELEASE_NOTES_BASE inválido: $manual_base"
        echo "   Usando detecção automática."
    fi

    local last_tag
    last_tag="$(git describe --tags --match 'v[0-9]*' --abbrev=0 2>/dev/null || true)"
    if [[ -n "$last_tag" ]]; then
        RELEASE_NOTES_BASE_EFFECTIVE="$last_tag"
        RELEASE_NOTES_BASE_LABEL="tag detectada: $last_tag"
        RELEASE_NOTES_RANGE_LABEL="$last_tag..HEAD"
        return
    fi

    if git rev-parse --verify --quiet HEAD~30 >/dev/null; then
        RELEASE_NOTES_BASE_EFFECTIVE="HEAD~30"
        RELEASE_NOTES_BASE_LABEL="fallback: desde HEAD~30"
        RELEASE_NOTES_RANGE_LABEL="HEAD~30..HEAD"
    else
        RELEASE_NOTES_BASE_EFFECTIVE=""
        RELEASE_NOTES_BASE_LABEL="fallback: histórico disponível"
        RELEASE_NOTES_RANGE_LABEL="HEAD"
    fi
}

humanize_commit_subject() {
    local subject="$1"

    subject="$(
        printf '%s' "$subject" \
            | sed -E 's/^[[:space:]]*(feat|feature|fix|bugfix|perf|refactor|build|chore|ci|test|docs)(\([^)]+\))?!?:[[:space:]]*//I' \
            | sed -E 's/[[:space:]]+/ /g' \
            | sed -E 's/[[:space:]]+$//'
    )"

    if [[ -z "$subject" ]]; then
        return
    fi

    printf '%s' "$subject" | awk '{ print toupper(substr($0, 1, 1)) substr($0, 2) }'
}

add_commit_to_release_notes() {
    local subject="$1"
    local subject_lower
    local item

    subject_lower="$(printf '%s' "$subject" | tr '[:upper:]' '[:lower:]')"
    item="$(humanize_commit_subject "$subject")"

    if [[ -z "$item" ]]; then
        return
    fi

    case "$subject_lower" in
        feat:*|feat\(*|feature:*|feature\(*)
            FEATURE_ITEMS+=("$item")
            ;;
        fix:*|fix\(*|bugfix:*|bugfix\(*)
            FIX_ITEMS+=("$item")
            ;;
        perf:*|perf\(*|refactor:*|refactor\(*|build:*|build\(*|chore:*|chore\(*|ci:*|ci\(*|test:*|test\(*)
            TECH_ITEMS+=("$item")
            ;;
        docs:*|docs\(*)
            DOC_ITEMS+=("$item")
            ;;
        *)
            OTHER_ITEMS+=("$item")
            ;;
    esac
}

collect_release_notes() {
    FEATURE_ITEMS=()
    FIX_ITEMS=()
    TECH_ITEMS=()
    OTHER_ITEMS=()
    DOC_ITEMS=()
    COMMITS_ANALYZED=0

    if ! git rev-parse --is-inside-work-tree >/dev/null 2>&1; then
        return
    fi

    local range_arg="HEAD"
    if [[ -n "$RELEASE_NOTES_BASE_EFFECTIVE" ]]; then
        range_arg="$RELEASE_NOTES_BASE_EFFECTIVE..HEAD"
    fi

    while IFS= read -r subject; do
        [[ -z "$subject" ]] && continue
        COMMITS_ANALYZED=$((COMMITS_ANALYZED + 1))
        add_commit_to_release_notes "$subject"
    done < <(git log --no-merges --pretty=format:'%s' "$range_arg" 2>/dev/null || true)

    if [[ ${#FEATURE_ITEMS[@]} -eq 0 && ${#FIX_ITEMS[@]} -eq 0 && ${#TECH_ITEMS[@]} -eq 0 ]]; then
        if [[ ${#OTHER_ITEMS[@]} -gt 0 ]]; then
            TECH_ITEMS=("${OTHER_ITEMS[@]}")
        elif [[ ${#DOC_ITEMS[@]} -gt 0 ]]; then
            TECH_ITEMS=("${DOC_ITEMS[@]}")
        fi
    fi
}

# Mesma categorização de add_commit_to_release_notes, só que alimentando os
# arrays WEAR_* em vez dos arrays do app.
add_commit_to_wear_release_notes() {
    local subject="$1"
    local subject_lower
    local item

    subject_lower="$(printf '%s' "$subject" | tr '[:upper:]' '[:lower:]')"
    item="$(humanize_commit_subject "$subject")"

    if [[ -z "$item" ]]; then
        return
    fi

    case "$subject_lower" in
        feat:*|feat\(*|feature:*|feature\(*)
            WEAR_FEATURE_ITEMS+=("$item")
            ;;
        fix:*|fix\(*|bugfix:*|bugfix\(*)
            WEAR_FIX_ITEMS+=("$item")
            ;;
        perf:*|perf\(*|refactor:*|refactor\(*|build:*|build\(*|chore:*|chore\(*|ci:*|ci\(*|test:*|test\(*)
            WEAR_TECH_ITEMS+=("$item")
            ;;
        docs:*|docs\(*)
            WEAR_DOC_ITEMS+=("$item")
            ;;
        *)
            WEAR_OTHER_ITEMS+=("$item")
            ;;
    esac
}

# Mesma lógica de collect_release_notes, mas restrita aos commits que
# tocaram arquivos dentro de wear/ — o wear tem seu próprio ciclo de
# versão (ver pergunta de versionCode do wear), então não faz sentido
# repetir no relatório dele tudo que mudou só no app.
collect_wear_release_notes() {
    WEAR_FEATURE_ITEMS=()
    WEAR_FIX_ITEMS=()
    WEAR_TECH_ITEMS=()
    WEAR_OTHER_ITEMS=()
    WEAR_DOC_ITEMS=()
    WEAR_COMMITS_ANALYZED=0

    if ! git rev-parse --is-inside-work-tree >/dev/null 2>&1; then
        return
    fi

    local range_arg="HEAD"
    if [[ -n "$RELEASE_NOTES_BASE_EFFECTIVE" ]]; then
        range_arg="$RELEASE_NOTES_BASE_EFFECTIVE..HEAD"
    fi

    while IFS= read -r subject; do
        [[ -z "$subject" ]] && continue
        WEAR_COMMITS_ANALYZED=$((WEAR_COMMITS_ANALYZED + 1))
        add_commit_to_wear_release_notes "$subject"
    done < <(git log --no-merges --pretty=format:'%s' "$range_arg" -- wear 2>/dev/null || true)

    if [[ ${#WEAR_FEATURE_ITEMS[@]} -eq 0 && ${#WEAR_FIX_ITEMS[@]} -eq 0 && ${#WEAR_TECH_ITEMS[@]} -eq 0 ]]; then
        if [[ ${#WEAR_OTHER_ITEMS[@]} -gt 0 ]]; then
            WEAR_TECH_ITEMS=("${WEAR_OTHER_ITEMS[@]}")
        elif [[ ${#WEAR_DOC_ITEMS[@]} -gt 0 ]]; then
            WEAR_TECH_ITEMS=("${WEAR_DOC_ITEMS[@]}")
        fi
    fi
}

print_release_notes_group() {
    local title="$1"
    local max_items="$2"
    shift 2

    if [[ $# -eq 0 ]]; then
        return
    fi

    local printed=0
    local lines=()
    local item
    local localized_item
    for item in "$@"; do
        [[ $printed -ge $max_items ]] && break
        localized_item="$(localize_release_note_item "$item")"
        if is_probably_english_note "$localized_item"; then
            continue
        fi

        localized_item="${localized_item%.}"
        lines+=("- $localized_item.")
        printed=$((printed + 1))
    done

    if [[ ${#lines[@]} -eq 0 ]]; then
        return
    fi

    echo "$title:"
    printf '%s\n' "${lines[@]}"
    PLAY_CONSOLE_BULLETS_PRINTED=$((PLAY_CONSOLE_BULLETS_PRINTED + printed))
}

localize_release_note_item() {
    local item="$1"

    case "$item" in
        "Implementar geração de pacote ZIP para chamados e fluxos de compartilhamento")
            echo "Novo pacote ZIP de chamados com relato, anexos e logs para compartilhamento"
            ;;
        "Importar AJUSTE_MANUAL e EVENTO_DESCONHECIDO como ausência declaração")
            echo "Melhoria na importação de ajustes manuais e eventos desconhecidos como declarações de ausência"
            ;;
        "Implementar notificações locais do dispositivo com tela de configuração")
            echo "Novas notificações locais do dispositivo com tela de configuração"
            ;;
        "Replace DurationInputField with digit-push time input")
            echo "Melhoria na digitação de duração e horários"
            ;;
        "Corrige bugs backlog e adiciona melhorias iterativas")
            echo "Correções diversas identificadas no backlog e melhorias de uso"
            ;;
        "Guardar areNotificationsEnabled() antes de notify()")
            echo "Correção no envio de notificações quando elas estão desabilitadas no dispositivo"
            ;;
        "Corrigir exibição de imagem de ausência e redesign do card")
            echo "Correção na exibição de imagens de ausência e melhoria visual do card"
            ;;
        "Use correct fields for auto-abono workload calculation")
            echo "Correção dos campos usados no cálculo automático de abono"
            ;;
        "Load jornadaPrevista on edit mode for Declaracao")
            echo "Correção do carregamento da jornada prevista ao editar declaração"
            ;;
        "Modernize absence screen + add auto-abono toggle")
            echo "Modernização da tela de ausências com novo controle de autoabono"
            ;;
        "Atualizar versão do banco de dados para 53 e corrigir valor padrão de localização")
            echo "Correção de compatibilidade do banco de dados para evitar falhas ao abrir o app"
            ;;
        "Documentar setup de OAuth do Google Drive e atualizar padrões de localização no banco de dados")
            echo "Ajustes internos na integração com Google Drive e nos padrões de localização automática"
            ;;
        "Aprimorar gestão de feriados e otimizar componentes de interface")
            echo "Melhorias na gestão de feriados e otimizações de interface"
            ;;
        *)
            echo "$item"
            ;;
    esac
}

is_probably_english_note() {
    local item_lower

    item_lower="$(printf '%s' "$1" | tr '[:upper:]' '[:lower:]')"

    case "$item_lower" in
        *" with "*|*" for "*|*" from "*|*" on "*|*" to "*|*" and "*|replace\ *|use\ *|load\ *|modernize\ *)
            return 0
            ;;
        *)
            return 1
            ;;
    esac
}

print_play_console_release_notes() {
    cat <<EOF
<pt-BR>
Versão $NEW_VERSION_NAME ($NEW_VERSION_CODE) do Meu Ponto.

Inclui:
EOF

    if [[ ${#FEATURE_ITEMS[@]} -eq 0 && ${#FIX_ITEMS[@]} -eq 0 && ${#TECH_ITEMS[@]} -eq 0 ]]; then
        cat <<EOF
- Melhorias gerais de estabilidade e desempenho.
- Ajustes internos para preparar novas evoluções do aplicativo.
EOF
    else
        PLAY_CONSOLE_BULLETS_PRINTED=0
        if [[ ${#FEATURE_ITEMS[@]} -gt 0 ]]; then
            print_release_notes_group "Melhorias" 4 "${FEATURE_ITEMS[@]}"
        fi
        if [[ ${#FIX_ITEMS[@]} -gt 0 ]]; then
            print_release_notes_group "Correções" 4 "${FIX_ITEMS[@]}"
        fi
        if [[ ${#TECH_ITEMS[@]} -gt 0 ]]; then
            print_release_notes_group "Estabilidade e manutenção" 3 "${TECH_ITEMS[@]}"
        fi
        if [[ $PLAY_CONSOLE_BULLETS_PRINTED -eq 0 ]]; then
            cat <<EOF
- Melhorias gerais de estabilidade e desempenho.
- Ajustes internos para preparar novas evoluções do aplicativo.
EOF
        fi
    fi

    cat <<EOF

Esta versão é destinada a testes internos.
</pt-BR>
EOF
}

# Mesma estrutura de print_play_console_release_notes, mas usa a versão e
# os grupos de commits do wear. Quando nenhum commit tocou wear/ no range
# analisado, avisa isso em vez de inventar um texto genérico de mudanças.
print_play_console_release_notes_wear() {
    cat <<EOF
<pt-BR>
Versão $NEW_WEAR_VERSION_NAME ($NEW_WEAR_VERSION_CODE) do Meu Ponto (Wear OS).

Inclui:
EOF

    if [[ $WEAR_COMMITS_ANALYZED -eq 0 ]]; then
        cat <<EOF
- Nenhuma mudança específica do módulo wear neste ciclo (apenas alinhamento
  de versão com o app).
EOF
    elif [[ ${#WEAR_FEATURE_ITEMS[@]} -eq 0 && ${#WEAR_FIX_ITEMS[@]} -eq 0 && ${#WEAR_TECH_ITEMS[@]} -eq 0 ]]; then
        cat <<EOF
- Melhorias gerais de estabilidade e desempenho no relógio.
EOF
    else
        PLAY_CONSOLE_BULLETS_PRINTED=0
        if [[ ${#WEAR_FEATURE_ITEMS[@]} -gt 0 ]]; then
            print_release_notes_group "Melhorias" 4 "${WEAR_FEATURE_ITEMS[@]}"
        fi
        if [[ ${#WEAR_FIX_ITEMS[@]} -gt 0 ]]; then
            print_release_notes_group "Correções" 4 "${WEAR_FIX_ITEMS[@]}"
        fi
        if [[ ${#WEAR_TECH_ITEMS[@]} -gt 0 ]]; then
            print_release_notes_group "Estabilidade e manutenção" 3 "${WEAR_TECH_ITEMS[@]}"
        fi
        if [[ $PLAY_CONSOLE_BULLETS_PRINTED -eq 0 ]]; then
            cat <<EOF
- Melhorias gerais de estabilidade e desempenho no relógio.
EOF
        fi
    fi

    cat <<EOF

Esta versão é destinada a testes internos.
</pt-BR>
EOF
}

print_internal_release_notes_group() {
    local title="$1"
    shift

    echo "$title"
    if [[ $# -eq 0 ]]; then
        echo "   - Nenhum item identificado."
        return
    fi

    local item
    for item in "$@"; do
        echo "   - ${item%.}."
    done
}

bundle_size_label() {
    local path="$1"

    if [[ -f "$path" ]]; then
        ls -lh "$path" | awk '{ print $5 }'
    else
        echo "não gerado"
    fi
}

echo "============================================================"
echo " MEUPONTO - BUILD RELEASE"
echo "============================================================"
echo ""

if [[ ! -f "$BUILD_GRADLE" ]]; then
    echo "❌ Arquivo não encontrado: $BUILD_GRADLE"
    exit 1
fi

if [[ ! -f "$WEAR_BUILD_GRADLE" ]]; then
    echo "❌ Arquivo não encontrado: $WEAR_BUILD_GRADLE"
    exit 1
fi

echo "🔍 Lendo configuração atual em $BUILD_GRADLE..."

# Extrai somente linhas no formato:
# version = "1.2"
# versionCode = 2
# versionName = "1.2.2"
CURRENT_VERSION="$(read_gradle_string_value "version")"
CURRENT_VERSION_CODE="$(read_gradle_number_value "versionCode")"
CURRENT_VERSION_NAME="$(read_gradle_string_value "versionName")"
APPLICATION_ID="$(extract_application_id)"
ROOM_DATABASE_VERSION="$(extract_room_database_version)"

# O wear segue exatamente o mesmo versionCode/versionName do app — Play
# Console exige assinatura igual entre os dois artefatos, e manter os
# números de versão sincronizados evita confusão entre phone e wear.
CURRENT_WEAR_VERSION_CODE="$(read_gradle_number_value "versionCode" "$WEAR_BUILD_GRADLE")"
CURRENT_WEAR_VERSION_NAME="$(read_gradle_string_value "versionName" "$WEAR_BUILD_GRADLE")"

# Pega o valor da propaganda apenas no defaultConfig (geralmente o primeiro que aparece)
CURRENT_ADS="$(
    grep "PROPAGANDA_HABILITADA" "$BUILD_GRADLE" \
    | head -n 1 \
    | sed -E 's/.*"([^"]+)".*/\1/'
)"

if [[ -z "$CURRENT_VERSION" ]]; then
    echo "❌ Não foi possível encontrar a linha:"
    echo '   version = "..."'
    exit 1
fi

echo ""
echo "------------------------------------------------------------"
echo "Configuração atual"
echo "------------------------------------------------------------"
echo "version               = \"$CURRENT_VERSION\""
echo "versionCode           = $CURRENT_VERSION_CODE"
echo "versionName           = \"$CURRENT_VERSION_NAME\""
echo "versionCode (wear)    = ${CURRENT_WEAR_VERSION_CODE:-não encontrado}"
echo "versionName (wear)    = \"${CURRENT_WEAR_VERSION_NAME:-não encontrado}\""
echo "Propaganda habilitada = \"$CURRENT_ADS\""
echo "applicationId         = \"${APPLICATION_ID:-não encontrado}\""
echo "Banco Room            = versão ${ROOM_DATABASE_VERSION:-não encontrada}"
echo "------------------------------------------------------------"
echo ""

if [[ "$NOTES_ONLY" == "true" ]]; then
    NEW_VERSION_CODE="$CURRENT_VERSION_CODE"
    NEW_VERSION_NAME="$CURRENT_VERSION_NAME"
    NEW_WEAR_VERSION_CODE="$CURRENT_WEAR_VERSION_CODE"
    NEW_WEAR_VERSION_NAME="$CURRENT_WEAR_VERSION_NAME"
    NEW_ADS="$CURRENT_ADS"
    detect_release_notes_base
    collect_release_notes
    collect_wear_release_notes
else
# 1. Pergunta sobre o Version Code
SUGGESTED_VERSION_CODE=$((CURRENT_VERSION_CODE + 1))
read -r -p "Informe o novo versionCode [Sugerido: $SUGGESTED_VERSION_CODE]: " NEW_VERSION_CODE
NEW_VERSION_CODE="${NEW_VERSION_CODE:-$SUGGESTED_VERSION_CODE}"

if ! [[ "$NEW_VERSION_CODE" =~ ^[0-9]+$ ]]; then
    echo "❌ versionCode inválido: $NEW_VERSION_CODE"
    exit 1
fi

NEW_VERSION_NAME="${CURRENT_VERSION}.${NEW_VERSION_CODE}"

# 1b. Pergunta sobre o Version Code do wear — sugerido com base no
# versionCode anterior do PRÓPRIO wear (não no do app), já que o wear tem
# seu próprio histórico de versões.
WEAR_VERSION_BASE="$(printf '%s' "$CURRENT_WEAR_VERSION_NAME" | sed -E 's/\.[0-9]+$//')"
if [[ -z "$WEAR_VERSION_BASE" || "$WEAR_VERSION_BASE" == "$CURRENT_WEAR_VERSION_NAME" ]]; then
    WEAR_VERSION_BASE="$CURRENT_WEAR_VERSION_NAME"
fi

SUGGESTED_WEAR_VERSION_CODE=$((CURRENT_WEAR_VERSION_CODE + 1))
read -r -p "Informe o novo versionCode do wear [Sugerido: $SUGGESTED_WEAR_VERSION_CODE]: " NEW_WEAR_VERSION_CODE
NEW_WEAR_VERSION_CODE="${NEW_WEAR_VERSION_CODE:-$SUGGESTED_WEAR_VERSION_CODE}"

if ! [[ "$NEW_WEAR_VERSION_CODE" =~ ^[0-9]+$ ]]; then
    echo "❌ versionCode do wear inválido: $NEW_WEAR_VERSION_CODE"
    exit 1
fi

NEW_WEAR_VERSION_NAME="${WEAR_VERSION_BASE}.${NEW_WEAR_VERSION_CODE}"

# 2. Pergunta sobre Propaganda
read -r -p "Habilitar propaganda (AdMob)? [Y/n]: " ADS_CHOICE
ADS_CHOICE=$(echo "$ADS_CHOICE" | tr '[:upper:]' '[:lower:]')
if [[ "$ADS_CHOICE" == "n" ]]; then
    NEW_ADS="false"
else
    NEW_ADS="true"
fi

detect_release_notes_base
read -r -p "Base para notas da versão [Auto: $RELEASE_NOTES_BASE_LABEL]: " CUSTOM_RELEASE_NOTES_BASE
if [[ -n "$CUSTOM_RELEASE_NOTES_BASE" ]]; then
    if git rev-parse --verify --quiet "${CUSTOM_RELEASE_NOTES_BASE}^{commit}" >/dev/null; then
        RELEASE_NOTES_BASE_EFFECTIVE="$CUSTOM_RELEASE_NOTES_BASE"
        RELEASE_NOTES_BASE_LABEL="manual: $CUSTOM_RELEASE_NOTES_BASE"
        RELEASE_NOTES_RANGE_LABEL="$CUSTOM_RELEASE_NOTES_BASE..HEAD"
    else
        echo "❌ Base inválida para notas da versão: $CUSTOM_RELEASE_NOTES_BASE"
        exit 1
    fi
fi
collect_release_notes
collect_wear_release_notes

echo ""
echo "------------------------------------------------------------"
echo "Nova configuração"
echo "------------------------------------------------------------"
echo "version               = \"$CURRENT_VERSION\""
echo "versionCode           = $NEW_VERSION_CODE"
echo "versionName           = \"$NEW_VERSION_NAME\""
echo "versionCode (wear)    = $NEW_WEAR_VERSION_CODE"
echo "versionName (wear)    = \"$NEW_WEAR_VERSION_NAME\""
echo "Propaganda habilitada = \"$NEW_ADS\""
echo "Base das notas        = $RELEASE_NOTES_BASE_LABEL"
echo "Commits analisados    = $COMMITS_ANALYZED"
echo "------------------------------------------------------------"
echo ""

read -r -p "Confirmar alteração e gerar release? [s/N]: " CONFIRM_BUILD

if [[ "$CONFIRM_BUILD" != "s" && "$CONFIRM_BUILD" != "S" ]]; then
    echo "🚫 Build cancelado."
    exit 0
fi

BACKUP_FILE="backup-build-release-$(date +%Y%m%d-%H%M%S).gradle.kts"
cp "$BUILD_GRADLE" "$BACKUP_FILE"

WEAR_BACKUP_FILE="backup-build-release-wear-$(date +%Y%m%d-%H%M%S).gradle.kts"
cp "$WEAR_BUILD_GRADLE" "$WEAR_BACKUP_FILE"

echo "💾 Backup criado: $BACKUP_FILE"
echo "💾 Backup criado (wear): $WEAR_BACKUP_FILE"
echo "📝 Atualizando $BUILD_GRADLE..."

# Atualiza versionCode e versionName
sed -i '' -E "s/^([[:space:]]*versionCode[[:space:]]*=[[:space:]]*)[0-9]+/\1$NEW_VERSION_CODE/" "$BUILD_GRADLE"
sed -i '' -E "s/^([[:space:]]*versionName[[:space:]]*=[[:space:]]*)\"[^\"]+\"/\1\"$NEW_VERSION_NAME\"/" "$BUILD_GRADLE"

# Atualiza PROPAGANDA_HABILITADA apenas no bloco defaultConfig (primeira ocorrência)
# No macOS sed, usamos uma abordagem mais segura para trocar a primeira ocorrência
sed -i '' -E "1,/PROPAGANDA_HABILITADA/ s/(PROPAGANDA_HABILITADA\", \")[^\"]+(\")/\1$NEW_ADS\2/" "$BUILD_GRADLE"

echo "✅ Arquivo atualizado."
echo ""

echo "📝 Atualizando $WEAR_BUILD_GRADLE..."

# versionCode/versionName do wear seguem o próprio histórico do wear
# (perguntado e sugerido acima com base no versionCode anterior do wear),
# não o versionCode/versionName do app.
sed -i '' -E "s/^([[:space:]]*versionCode[[:space:]]*=[[:space:]]*)[0-9]+/\1$NEW_WEAR_VERSION_CODE/" "$WEAR_BUILD_GRADLE"
sed -i '' -E "s/^([[:space:]]*versionName[[:space:]]*=[[:space:]]*)\"[^\"]+\"/\1\"$NEW_WEAR_VERSION_NAME\"/" "$WEAR_BUILD_GRADLE"

echo "✅ Arquivo atualizado (wear)."
echo ""

echo "🔐 Verificando configurações de assinatura..."
if [[ ! -f "secrets.properties" ]]; then
    echo "⚠️  AVISO: secrets.properties não encontrado!"
fi

echo "⏳ Limpando e gerando os App Bundles de Release (:app:bundleRelease e :wear:bundleRelease)..."
./gradlew clean :app:bundleRelease :wear:bundleRelease --stacktrace

echo ""
echo "📦 Verificando arquivo gerado (celular)..."

if [[ ! -f "$BUNDLE_PATH" ]]; then
    echo "❌ Erro: o arquivo .aab não foi encontrado em $BUNDLE_PATH"
    exit 1
fi

echo "✅ Release Bundle gerado com sucesso!"
ls -lh "$BUNDLE_PATH"

echo ""
echo "📦 Verificando arquivo gerado (Wear OS)..."

if [[ ! -f "$WEAR_BUNDLE_PATH" ]]; then
    echo "❌ Erro: o arquivo .aab do Wear OS não foi encontrado em $WEAR_BUNDLE_PATH"
    exit 1
fi

echo "✅ Release Bundle do Wear OS gerado com sucesso!"
ls -lh "$WEAR_BUNDLE_PATH"

echo ""
echo "🌐 Publicando versão no backend de suporte (Desktop/Configurações)..."
publicar_versao_no_backend "$NEW_VERSION_NAME" "$NEW_VERSION_CODE"
fi

echo ""
echo "----------------------------------------------------------------------"
echo "📝 INFORMAÇÕES PARA GOOGLE PLAY CONSOLE"
echo "----------------------------------------------------------------------"
echo "1. ARQUIVOS PARA UPLOAD:"
echo "   Celular (phone):"
if [[ "$NOTES_ONLY" == "true" ]]; then
    echo "     $([[ -f "$BUNDLE_PATH" ]] && echo "$(pwd)/$BUNDLE_PATH" || echo "não gerado no modo --notes-only")"
else
    echo "     $(pwd)/$BUNDLE_PATH"
fi
echo "     Tamanho do AAB: $(bundle_size_label "$BUNDLE_PATH")"
echo ""
echo "   Wear OS (relógio):"
if [[ "$NOTES_ONLY" == "true" ]]; then
    echo "     $([[ -f "$WEAR_BUNDLE_PATH" ]] && echo "$(pwd)/$WEAR_BUNDLE_PATH" || echo "não gerado no modo --notes-only")"
else
    echo "     $(pwd)/$WEAR_BUNDLE_PATH"
fi
echo "     Tamanho do AAB: $(bundle_size_label "$WEAR_BUNDLE_PATH")"
echo ""
echo "2. NOME DA VERSÃO:"
echo "   Celular: $NEW_VERSION_NAME (build $NEW_VERSION_CODE)"
echo "   Wear OS: $NEW_WEAR_VERSION_NAME (build $NEW_WEAR_VERSION_CODE)"
echo ""
echo "3. IDENTIFICAÇÃO DA RELEASE:"
echo "   Pacote: ${APPLICATION_ID:-não encontrado}"
echo "   Banco Room: versão ${ROOM_DATABASE_VERSION:-não encontrada}"
echo "   Branch: $(git_value_or_default "não disponível" git rev-parse --abbrev-ref HEAD)"
echo "   Commit: $(git_value_or_default "não disponível" git rev-parse --short HEAD)"
echo "   Data da geração: $(date '+%Y-%m-%d %H:%M:%S %Z')"
echo "   Propaganda: $([[ "$NEW_ADS" == "true" ]] && echo "HABILITADA" || echo "DESABILITADA")"
echo "   Alterações não commitadas: $(git_has_uncommitted_changes)"
echo ""
echo "4. NOTAS DA VERSÃO (CELULAR):"
print_play_console_release_notes
echo ""
echo "4b. NOTAS DA VERSÃO (WEAR):"
print_play_console_release_notes_wear
echo ""
echo "5. RESUMO INTERNO DOS COMMITS (CELULAR):"
echo "   Base usada: $RELEASE_NOTES_BASE_LABEL"
echo "   Range: $RELEASE_NOTES_RANGE_LABEL"
echo "   Commits analisados: $COMMITS_ANALYZED"
if [[ ${#FEATURE_ITEMS[@]} -eq 0 ]]; then
    print_internal_release_notes_group "   Melhorias e novidades:"
else
    print_internal_release_notes_group "   Melhorias e novidades:" "${FEATURE_ITEMS[@]}"
fi

if [[ ${#FIX_ITEMS[@]} -eq 0 ]]; then
    print_internal_release_notes_group "   Correções:"
else
    print_internal_release_notes_group "   Correções:" "${FIX_ITEMS[@]}"
fi

if [[ ${#TECH_ITEMS[@]} -eq 0 ]]; then
    print_internal_release_notes_group "   Estabilidade e manutenção:"
else
    print_internal_release_notes_group "   Estabilidade e manutenção:" "${TECH_ITEMS[@]}"
fi

if [[ ${#OTHER_ITEMS[@]} -gt 0 || ${#DOC_ITEMS[@]} -gt 0 ]]; then
    REVIEW_ONLY_ITEMS=()
    if [[ ${#OTHER_ITEMS[@]} -gt 0 ]]; then
        REVIEW_ONLY_ITEMS+=("${OTHER_ITEMS[@]}")
    fi
    if [[ ${#DOC_ITEMS[@]} -gt 0 ]]; then
        REVIEW_ONLY_ITEMS+=("${DOC_ITEMS[@]}")
    fi
    print_internal_release_notes_group "   Outros commits considerados apenas para revisão:" "${REVIEW_ONLY_ITEMS[@]}"
fi

echo ""
echo "5b. RESUMO INTERNO DOS COMMITS (WEAR):"
echo "   Base usada: $RELEASE_NOTES_BASE_LABEL (filtrado por commits em wear/)"
echo "   Range: $RELEASE_NOTES_RANGE_LABEL"
echo "   Commits analisados: $WEAR_COMMITS_ANALYZED"
if [[ ${#WEAR_FEATURE_ITEMS[@]} -eq 0 ]]; then
    print_internal_release_notes_group "   Melhorias e novidades:"
else
    print_internal_release_notes_group "   Melhorias e novidades:" "${WEAR_FEATURE_ITEMS[@]}"
fi

if [[ ${#WEAR_FIX_ITEMS[@]} -eq 0 ]]; then
    print_internal_release_notes_group "   Correções:"
else
    print_internal_release_notes_group "   Correções:" "${WEAR_FIX_ITEMS[@]}"
fi

if [[ ${#WEAR_TECH_ITEMS[@]} -eq 0 ]]; then
    print_internal_release_notes_group "   Estabilidade e manutenção:"
else
    print_internal_release_notes_group "   Estabilidade e manutenção:" "${WEAR_TECH_ITEMS[@]}"
fi

if [[ ${#WEAR_OTHER_ITEMS[@]} -gt 0 || ${#WEAR_DOC_ITEMS[@]} -gt 0 ]]; then
    WEAR_REVIEW_ONLY_ITEMS=()
    if [[ ${#WEAR_OTHER_ITEMS[@]} -gt 0 ]]; then
        WEAR_REVIEW_ONLY_ITEMS+=("${WEAR_OTHER_ITEMS[@]}")
    fi
    if [[ ${#WEAR_DOC_ITEMS[@]} -gt 0 ]]; then
        WEAR_REVIEW_ONLY_ITEMS+=("${WEAR_DOC_ITEMS[@]}")
    fi
    print_internal_release_notes_group "   Outros commits considerados apenas para revisão:" "${WEAR_REVIEW_ONLY_ITEMS[@]}"
fi
echo "----------------------------------------------------------------------"
echo "🚀 PRÓXIMOS PASSOS NO PLAY CONSOLE:"
echo "1. Arraste os dois arquivos .aab (celular e Wear OS) para a área 'Pacotes de"
echo "   apps' da mesma versão — o Play Console detecta o bundle do Wear OS"
echo "   automaticamente pela feature 'android.hardware.type.watch'."
echo "2. Preencha o Nome e Notas da versão conforme acima."
echo "3. Clique em 'Salvar' e depois em 'Revisar versão'."
echo "----------------------------------------------------------------------"
