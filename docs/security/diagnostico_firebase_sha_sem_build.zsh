#!/bin/zsh
set -e

echo "ApplicationId / namespace:"
grep -n "namespace\\|applicationId" app/build.gradle.kts || true

echo ""
echo "Arquivos sensíveis versionados:"
git ls-files | grep -Ei 'google-services\.json|secrets\.properties|local\.properties|\.jks$|\.keystore$|\.p12$|\.pem$|\.key$|service-account|firebase.*json|credentials|oauth|client_secret' || true

echo ""
echo "Arquivos sensíveis locais:"
find . -maxdepth 6 -type f \( -name 'google-services.json' -o -name 'secrets.properties' -o -name 'local.properties' -o -name '*.jks' -o -name '*.keystore' -o -name '*.p12' -o -name '*.pem' -o -name '*.key' \) | sort

echo ""
echo "SHA debug:"
DEBUG_KEYSTORE="$HOME/.android/debug.keystore"
if [[ -f "$DEBUG_KEYSTORE" ]]; then
  keytool -list -v -keystore "$DEBUG_KEYSTORE" -alias androiddebugkey -storepass android -keypass android | grep -E "Alias name|SHA1:|SHA256:"
else
  echo "Debug keystore não encontrado: $DEBUG_KEYSTORE"
fi

echo ""
echo "SHA via Gradle signingReport:"
./gradlew :app:signingReport --stacktrace
