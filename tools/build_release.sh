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
BUNDLE_PATH="app/build/outputs/bundle/release/app-release.aab"

echo "============================================================"
echo " MEUPONTO - BUILD RELEASE"
echo "============================================================"
echo ""

if [[ ! -f "$BUILD_GRADLE" ]]; then
    echo "❌ Arquivo não encontrado: $BUILD_GRADLE"
    exit 1
fi

echo "🔍 Lendo configuração atual em $BUILD_GRADLE..."

# Extrai somente linhas no formato:
# version = "1.2"
# versionCode = 2
# versionName = "1.2.2"
CURRENT_VERSION="$(
    grep -E '^[[:space:]]*version[[:space:]]*=' "$BUILD_GRADLE" \
    | head -n 1 \
    | sed -E 's/^[[:space:]]*version[[:space:]]*=[[:space:]]*"([^"]+)".*/\1/'
)"

CURRENT_VERSION_CODE="$(
    grep -E '^[[:space:]]*versionCode[[:space:]]*=' "$BUILD_GRADLE" \
    | head -n 1 \
    | sed -E 's/^[[:space:]]*versionCode[[:space:]]*=[[:space:]]*([0-9]+).*/\1/'
)"

CURRENT_VERSION_NAME="$(
    grep -E '^[[:space:]]*versionName[[:space:]]*=' "$BUILD_GRADLE" \
    | head -n 1 \
    | sed -E 's/^[[:space:]]*versionName[[:space:]]*=[[:space:]]*"([^"]+)".*/\1/'
)"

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
echo "Propaganda habilitada = \"$CURRENT_ADS\""
echo "------------------------------------------------------------"
echo ""

# 1. Pergunta sobre o Version Code
SUGGESTED_VERSION_CODE=$((CURRENT_VERSION_CODE + 1))
read -r -p "Informe o novo versionCode [Sugerido: $SUGGESTED_VERSION_CODE]: " NEW_VERSION_CODE
NEW_VERSION_CODE="${NEW_VERSION_CODE:-$SUGGESTED_VERSION_CODE}"

if ! [[ "$NEW_VERSION_CODE" =~ ^[0-9]+$ ]]; then
    echo "❌ versionCode inválido: $NEW_VERSION_CODE"
    exit 1
fi

NEW_VERSION_NAME="${CURRENT_VERSION}.${NEW_VERSION_CODE}"

# 2. Pergunta sobre Propaganda
read -r -p "Habilitar propaganda (AdMob)? [Y/n]: " ADS_CHOICE
ADS_CHOICE=$(echo "$ADS_CHOICE" | tr '[:upper:]' '[:lower:]')
if [[ "$ADS_CHOICE" == "n" ]]; then
    NEW_ADS="false"
else
    NEW_ADS="true"
fi

echo ""
echo "------------------------------------------------------------"
echo "Nova configuração"
echo "------------------------------------------------------------"
echo "version               = \"$CURRENT_VERSION\""
echo "versionCode           = $NEW_VERSION_CODE"
echo "versionName           = \"$NEW_VERSION_NAME\""
echo "Propaganda habilitada = \"$NEW_ADS\""
echo "------------------------------------------------------------"
echo ""

read -r -p "Confirmar alteração e gerar release? [s/N]: " CONFIRM_BUILD

if [[ "$CONFIRM_BUILD" != "s" && "$CONFIRM_BUILD" != "S" ]]; then
    echo "🚫 Build cancelado."
    exit 0
fi

BACKUP_FILE="backup-build-release-$(date +%Y%m%d-%H%M%S).gradle.kts"
cp "$BUILD_GRADLE" "$BACKUP_FILE"

echo "💾 Backup criado: $BACKUP_FILE"
echo "📝 Atualizando $BUILD_GRADLE..."

# Atualiza versionCode e versionName
sed -i '' -E "s/^([[:space:]]*versionCode[[:space:]]*=[[:space:]]*)[0-9]+/\1$NEW_VERSION_CODE/" "$BUILD_GRADLE"
sed -i '' -E "s/^([[:space:]]*versionName[[:space:]]*=[[:space:]]*)\"[^\"]+\"/\1\"$NEW_VERSION_NAME\"/" "$BUILD_GRADLE"

# Atualiza PROPAGANDA_HABILITADA apenas no bloco defaultConfig (primeira ocorrência)
# No macOS sed, usamos uma abordagem mais segura para trocar a primeira ocorrência
sed -i '' -E "1,/PROPAGANDA_HABILITADA/ s/(PROPAGANDA_HABILITADA\", \")[^\"]+(\")/\1$NEW_ADS\2/" "$BUILD_GRADLE"

echo "✅ Arquivo atualizado."
echo ""

echo "🔐 Verificando configurações de assinatura..."
if [[ ! -f "secrets.properties" ]]; then
    echo "⚠️  AVISO: secrets.properties não encontrado!"
fi

echo "⏳ Limpando e gerando o App Bundle de Release (:app:bundleRelease)..."
./gradlew clean :app:bundleRelease --stacktrace

echo ""
echo "📦 Verificando arquivo gerado..."

if [[ ! -f "$BUNDLE_PATH" ]]; then
    echo "❌ Erro: o arquivo .aab não foi encontrado em $BUNDLE_PATH"
    exit 1
fi

echo "✅ Release Bundle gerado com sucesso!"
ls -lh "$BUNDLE_PATH"

echo ""
echo "----------------------------------------------------------------------"
echo "📝 INFORMAÇÕES PARA GOOGLE PLAY CONSOLE"
echo "----------------------------------------------------------------------"
echo "1. ARQUIVO PARA UPLOAD:"
echo "   $(pwd)/$BUNDLE_PATH"
echo ""
echo "2. NOME DA VERSÃO:"
echo "   $NEW_VERSION_NAME (build $NEW_VERSION_CODE)"
echo ""
echo "3. PROPAGANDA:"
echo "   $([[ "$NEW_ADS" == "true" ]] && echo "✅ HABILITADA" || echo "❌ DESABILITADA")"
echo ""
echo "4. NOTAS DA VERSÃO:"
cat <<EOF
<pt-BR>
Versão $NEW_VERSION_NAME ($NEW_VERSION_CODE) de teste interno do Meu Ponto.

Inclui:
- Registro de ponto.
- Visualização de resumo diário.
- Controle de banco de horas.
- Configuração de jornada.
- Histórico de registros.
- Correções iniciais de estabilidade.

Esta versão é destinada apenas para testes internos.
</pt-BR>
EOF
echo "----------------------------------------------------------------------"
echo "🚀 PRÓXIMOS PASSOS NO PLAY CONSOLE:"
echo "1. Arraste o arquivo .aab para a área 'Pacotes de apps'."
echo "2. Preencha o Nome e Notas da versão conforme acima."
echo "3. Clique em 'Salvar' e depois em 'Revisar versão'."
echo "----------------------------------------------------------------------"
