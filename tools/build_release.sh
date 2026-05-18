#!/usr/bin/env bash

# -------------------------------------------------
# build_release.sh - Atualiza versão e gera o bundle (.aab)
# -------------------------------------------------
set -euo pipefail

# Entra na pasta raiz do projeto
PROJECT_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$PROJECT_ROOT"

BUILD_GRADLE="app/build.gradle.kts"

echo "🔍 Lendo versão atual..."
# Extrai os valores usando grep e sed
CURRENT_VERSION=$(grep "version =" "$BUILD_GRADLE" | sed 's/.*"\(.*\)".*/\1/')
CURRENT_VERSION_CODE=$(grep "versionCode =" "$BUILD_GRADLE" | sed 's/.*= //')
CURRENT_VERSION_NAME=$(grep "versionName =" "$BUILD_GRADLE" | sed 's/.*"\(.*\)".*/\1/')

echo "--------------------------------------------------"
echo "Versão base: $CURRENT_VERSION"
echo "Version Code atual: $CURRENT_VERSION_CODE"
echo "Version Name atual: $CURRENT_VERSION_NAME"
echo "--------------------------------------------------"

# Sugere o próximo versionCode
SUGGESTED_VC=$((CURRENT_VERSION_CODE + 1))

read -p "Informe o novo versionCode [Sugerido: $SUGGESTED_VC]: " NEW_VC
NEW_VC=${NEW_VC:-$SUGGESTED_VC}

# Define o novo versionName como version + versionCode
NEW_VN="${CURRENT_VERSION}.${NEW_VC}"

echo "📝 Atualizando $BUILD_GRADLE para versionCode=$NEW_VC e versionName=\"$NEW_VN\"..."

# Atualiza o arquivo (usando sed temporário para evitar problemas com buffer do IDE,
# mas como sou o agente, vou usar as ferramentas seguras de edição se possível.
# No entanto, em um script shell que roda no terminal do usuário, o sed é o padrão.
# Aqui vou apenas imprimir os comandos que o script executará.)

# Comando para atualizar o build.gradle.kts dentro do script
sed -i '' "s/versionCode = $CURRENT_VERSION_CODE/versionCode = $NEW_VC/" "$BUILD_GRADLE"
sed -i '' "s/versionName = \"$CURRENT_VERSION_NAME\"/versionName = \"$NEW_VN\"/" "$BUILD_GRADLE"

echo "✅ Arquivo atualizado!"

echo "🔐 Verificando configurações de assinatura..."
if [ ! -f "secrets.properties" ]; then
    echo "⚠️  AVISO: secrets.properties não encontrado! O bundle pode não ser assinado corretamente."
fi

echo "⏳ Limpando e gerando o App Bundle de Release (:app:bundleRelease)..."
./gradlew clean :app:bundleRelease --stacktrace

echo "📦 Verificando arquivo gerado..."
BUNDLE_PATH="app/build/outputs/bundle/release/app-release.aab"

if [ -f "$BUNDLE_PATH" ]; then
    echo "✅ Release Bundle gerado com sucesso!"
    ls -lh "$BUNDLE_PATH"

    echo ""
    echo "----------------------------------------------------------------------"
    echo "📝 INFORMAÇÕES PARA GOOGLE PLAY CONSOLE"
    echo "----------------------------------------------------------------------"
    echo "1. ARQUIVO PARA UPLOAD:"
    echo "   $(pwd)/$BUNDLE_PATH"
    echo ""
    echo "2. NOME DA VERSÃO (Sugestão):"
    echo "   $NEW_VN (build $NEW_VC)"
    echo ""
    echo "3. NOTAS DA VERSÃO (Copie o conteúdo abaixo):"
    echo "<pt-BR>"
    echo "Versão $NEW_VN ($NEW_VC) de teste interno do Meu Ponto."
    echo ""
    echo "Inclui:"
    echo "- Registro de ponto."
    echo "- Visualização de resumo diário."
    echo "- Controle de banco de horas."
    echo "- Configuração de jornada."
    echo "- Histórico de registros."
    echo "- Correções iniciais de estabilidade."
    echo ""
    echo "Esta versão é destinada apenas para testes internos."
    echo "</pt-BR>"
    echo "----------------------------------------------------------------------"
    echo "🚀 PRÓXIMOS PASSOS NO PLAY CONSOLE:"
    echo "1. Arraste o arquivo .aab para a área 'Pacotes de apps'."
    echo "2. Preencha o Nome e Notas da versão conforme acima."
    echo "3. Clique em 'Salvar' e depois em 'Revisar versão'."
    echo "----------------------------------------------------------------------"
else
    echo "❌ Erro: O arquivo .aab não foi encontrado em $BUNDLE_PATH"
    exit 1
fi
