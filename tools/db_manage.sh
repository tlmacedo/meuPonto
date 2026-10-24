#!/bin/bash

# ═══════════════════════════════════════════════════════════════════════════════
#
#   📦 MeuPonto - Gerenciador de Backup (Debug & Release)
#
#   Realiza backup e restore do banco SQLite e imagens via ADB.
#   Suporta builds Debug (run-as) e Release com root (su).
#
#   Para builds Release sem root, instale a variante ReleaseDebug:
#     ./gradlew :app:assembleReleaseDebug
#     adb install -r app/build/outputs/apk/releaseDebug/app-releaseDebug.apk
#
#   Uso:
#     ./db_manage.sh backup              # Criar backup
#     ./db_manage.sh restore             # Restaurar (interativo)
#     ./db_manage.sh restore arquivo.db  # Restaurar arquivo específico
#     ./db_manage.sh list                # Listar backups
#
# ═══════════════════════════════════════════════════════════════════════════════

# ───────────────────────────────────────────────────────────────
# CONFIGURAÇÕES
# ───────────────────────────────────────────────────────────────

PACKAGE_BASE="br.com.tlmacedo.meuponto"
DB_NAME="meuponto.db"
IMAGES_PATH="files/comprovantes"
BACKUP_DIR="./docs/export_meu_ponto"
TIMESTAMP=$(date +%Y%m%d_%H%M%S)

# ───────────────────────────────────────────────────────────────
# CORES PARA OUTPUT
# ───────────────────────────────────────────────────────────────

RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
CYAN='\033[0;36m'
NC='\033[0m'

# ───────────────────────────────────────────────────────────────
# FUNÇÕES DE DETECÇÃO E ACESSO
# ───────────────────────────────────────────────────────────────

# Detecta qual variante do pacote está instalada (debug tem prioridade)
detect_package() {
    local debug_pkg="${PACKAGE_BASE}.debug"
    local release_pkg="${PACKAGE_BASE}"

    if adb shell pm list packages 2>/dev/null | grep -q "$debug_pkg"; then
        echo "$debug_pkg"
        return 0
    fi

    if adb shell pm list packages 2>/dev/null | grep -q "^package:${release_pkg}$"; then
        echo "$release_pkg"
        return 0
    fi

    return 1
}

# Detecta método de acesso: run-as (debuggable) ou su (root)
check_access_method() {
    local pkg=$1

    if adb shell "run-as $pkg ls > /dev/null 2>&1"; then
        echo "run-as"
        return 0
    fi

    if adb shell "su -c 'ls /data/data/$pkg' > /dev/null 2>&1"; then
        echo "su"
        return 0
    fi

    return 1
}

# ───────────────────────────────────────────────────────────────
# FUNÇÕES AUXILIARES DE ACESSO
# ───────────────────────────────────────────────────────────────

# Executa comando no contexto do app (sem retorno de dados)
run_cmd() {
    local cmd="$1"
    if [ "$METHOD" == "run-as" ]; then
        adb shell "run-as $PACKAGE $cmd"
    else
        adb shell "su -c 'cd /data/data/$PACKAGE && $cmd'"
    fi
}

# Lê arquivo do dispositivo para stdout local (use com redirecionamento >)
cat_file() {
    local relative_path="$1"
    if [ "$METHOD" == "run-as" ]; then
        adb shell "run-as $PACKAGE cat $relative_path"
    else
        adb shell "su -c 'cat /data/data/$PACKAGE/$relative_path'"
    fi
}

# Verifica existência de diretório no dispositivo
dir_exists() {
    local relative_path="$1"
    if [ "$METHOD" == "run-as" ]; then
        adb shell "run-as $PACKAGE [ -d $relative_path ]" 2>/dev/null
    else
        adb shell "su -c '[ -d /data/data/$PACKAGE/$relative_path ]'" 2>/dev/null
    fi
}

# Cria zip de um diretório do app e salva no caminho local fornecido
# Uso: zip_backup <path_relativo_no_app> <destino_local.zip>
zip_backup() {
    local path="$1"
    local output_zip="$2"
    local TEMP_DIR
    TEMP_DIR=$(mktemp -d)

    if [ "$METHOD" == "run-as" ]; then
        adb shell "run-as $PACKAGE tar -cz -C . $path 2>/dev/null" | tar -xz -C "$TEMP_DIR" 2>/dev/null
    else
        adb shell "su -c 'cd /data/data/$PACKAGE && tar -cz -C . $path 2>/dev/null'" | tar -xz -C "$TEMP_DIR" 2>/dev/null
    fi

    if [ -n "$(ls -A "$TEMP_DIR" 2>/dev/null)" ]; then
        (cd "$TEMP_DIR" && zip -r "$output_zip" . -x "*/.DS_Store" -x "__MACOSX/*") > /dev/null 2>&1
    fi

    rm -rf "$TEMP_DIR"
}

# Obtém UID do app no dispositivo (para chown via su)
get_app_uid() {
    adb shell "dumpsys package $PACKAGE" | grep "userId=" | head -n1 | cut -d= -f2 | tr -d '\r '
}

# ───────────────────────────────────────────────────────────────
# UTILITÁRIOS
# ───────────────────────────────────────────────────────────────

format_size() {
    local bytes=$1
    if [ $bytes -ge 1048576 ]; then
        echo "$(echo "scale=2; $bytes/1048576" | bc) MB"
    elif [ $bytes -ge 1024 ]; then
        echo "$(echo "scale=2; $bytes/1024" | bc) KB"
    else
        echo "$bytes bytes"
    fi
}

format_date() {
    local filename=$1
    if [[ $filename =~ ([0-9]{4})([0-9]{2})([0-9]{2})_([0-9]{2})([0-9]{2})([0-9]{2}) ]]; then
        echo "${BASH_REMATCH[3]}/${BASH_REMATCH[2]}/${BASH_REMATCH[1]} ${BASH_REMATCH[4]}:${BASH_REMATCH[5]}:${BASH_REMATCH[6]}"
    else
        echo "Data desconhecida"
    fi
}

show_backup_table() {
    BACKUP_FILES=($(ls -t "$BACKUP_DIR"/*.db 2>/dev/null))

    if [ ${#BACKUP_FILES[@]} -eq 0 ]; then
        echo "  Nenhum backup encontrado"
        return 1
    fi

    printf "  ${CYAN}%-4s %-28s %-20s %-10s %s${NC}\n" "#" "Arquivo" "Data" "Tamanho" "Imagens"
    printf "  %-4s %-28s %-20s %-10s %s\n" "────" "────────────────────────────" "────────────────────" "────────" "───────"

    local index=1
    for file in "${BACKUP_FILES[@]}"; do
        local filename=$(basename "$file")
        local size=$(stat -f%z "$file" 2>/dev/null || stat -c%s "$file" 2>/dev/null)
        local size_formatted=$(format_size $size)
        local date_formatted=$(format_date "$filename")
        local has_images="-"
        [ -f "${file%.db}_images.zip" ] && has_images="✓"

        printf "  %-4s %-28s %-20s %-10s %s\n" "[$index]" "$filename" "$date_formatted" "$size_formatted" "$has_images"
        ((index++))
    done

    return 0
}

# ───────────────────────────────────────────────────────────────
# VERIFICAÇÕES INICIAIS
# ───────────────────────────────────────────────────────────────

if ! command -v adb &> /dev/null; then
    echo -e "${RED}❌ ADB não encontrado. Instale o Android SDK.${NC}"
    exit 1
fi

if ! adb devices 2>/dev/null | grep -q "device$"; then
    echo -e "${RED}❌ Nenhum dispositivo conectado via ADB.${NC}"
    echo ""
    echo "   Verifique:"
    echo "   1. Dispositivo conectado via USB"
    echo "   2. Depuração USB ativada"
    echo "   3. Autorização de depuração aceita no dispositivo"
    echo ""
    exit 1
fi

PACKAGE=$(detect_package)

if [ -z "$PACKAGE" ] && [ "$1" != "list" ] && [ "$1" != "" ]; then
    echo -e "${RED}❌ Nenhum pacote MeuPonto encontrado no dispositivo.${NC}"
    echo "   Verifique se o app está instalado e execute-o pelo menos uma vez."
    exit 1
fi

METHOD=$(check_access_method "$PACKAGE")
if [ -z "$METHOD" ] && [ "$1" != "list" ] && [ "$1" != "" ]; then
    echo ""
    echo -e "${RED}❌ Acesso negado ao pacote '$PACKAGE'${NC}"
    echo ""
    echo "   O build de Release tem isDebuggable=false e o dispositivo não tem ROOT."
    echo ""
    echo "   Para backup/restore funcionar sem root, use o build ReleaseDebug:"
    echo ""
    echo -e "     ${YELLOW}./gradlew :app:assembleReleaseDebug${NC}"
    echo "     adb install -r app/build/outputs/apk/releaseDebug/app-releaseDebug.apk"
    echo ""
    echo "   O ReleaseDebug usa a mesma assinatura de produção mas permite"
    echo "   acesso via run-as (isDebuggable=true)."
    echo ""
    exit 1
fi

# ───────────────────────────────────────────────────────────────
# COMANDOS
# ───────────────────────────────────────────────────────────────

case "$1" in

    # ───────────────────────────────────────────────────────────
    # BACKUP
    # ───────────────────────────────────────────────────────────
    backup)
        mkdir -p "$BACKUP_DIR"
        BACKUP_FILE="$BACKUP_DIR/${DB_NAME%.db}_$TIMESTAMP.db"

        echo ""
        echo "╔═══════════════════════════════════════════════════════════╗"
        echo "║           📦 BACKUP DO BANCO DE DADOS (Debug/Release)     ║"
        echo "╚═══════════════════════════════════════════════════════════╝"
        echo ""
        echo "   Pacote:  $PACKAGE"
        echo "   Método:  $METHOD"
        echo "   Destino: $BACKUP_DIR"
        echo ""
        echo "═══════════════════════════════════════════════════════════════"
        echo ""

        # 1. Parar app
        echo "🛑 [1/7] Parando app para garantir consistência..."
        adb shell am force-stop "$PACKAGE"
        sleep 1

        # 2. Checkpoint WAL no dispositivo
        echo "⏳ [2/7] Tentando checkpoint WAL no dispositivo..."
        if [ "$METHOD" == "run-as" ]; then
            CHECKPOINT_RESULT=$(adb shell "run-as $PACKAGE sqlite3 databases/$DB_NAME 'PRAGMA wal_checkpoint(TRUNCATE);'" 2>&1)
        else
            CHECKPOINT_RESULT=$(adb shell "su -c 'sqlite3 /data/data/$PACKAGE/databases/$DB_NAME \"PRAGMA wal_checkpoint(TRUNCATE);\"'" 2>&1)
        fi

        if [[ "$CHECKPOINT_RESULT" == *"not found"* ]] || [[ "$CHECKPOINT_RESULT" == *"error"* ]] || \
           [[ "$CHECKPOINT_RESULT" == *"Error"* ]] || [[ "$CHECKPOINT_RESULT" == *"inaccessible"* ]]; then
            echo -e "   ${YELLOW}⚠️  sqlite3 não disponível no dispositivo${NC}"
            echo "   → Checkpoint será feito localmente após cópia"
            CHECKPOINT_REMOTE=false
        else
            echo "   ✓ WAL consolidado no dispositivo"
            CHECKPOINT_REMOTE=true
        fi
        sleep 1

        # 3. Verificar arquivos
        echo "📂 [3/7] Verificando arquivos no dispositivo..."
        if [ "$METHOD" == "run-as" ]; then
            adb shell "run-as $PACKAGE ls -la databases/" 2>/dev/null | grep -E "meuponto|\.db" | while read line; do
                echo "   $line"
            done
        else
            adb shell "su -c 'ls -la /data/data/$PACKAGE/databases/'" 2>/dev/null | grep -E "meuponto|\.db" | while read line; do
                echo "   $line"
            done
        fi

        # 4. Copiar banco + WAL + SHM
        echo "⏳ [4/7] Copiando banco de dados..."
        cat_file "databases/$DB_NAME" > "$BACKUP_FILE"

        WAL_FILE="${BACKUP_FILE}-wal"
        SHM_FILE="${BACKUP_FILE}-shm"
        cat_file "databases/${DB_NAME}-wal" > "$WAL_FILE" 2>/dev/null
        cat_file "databases/${DB_NAME}-shm" > "$SHM_FILE" 2>/dev/null

        # 5. Consolidar WAL localmente
        echo "🔄 [5/7] Consolidando WAL localmente..."
        WAL_SIZE=$(stat -f%z "$WAL_FILE" 2>/dev/null || stat -c%s "$WAL_FILE" 2>/dev/null || echo "0")

        if [ "$WAL_SIZE" -gt 0 ]; then
            echo "   📝 WAL encontrado ($WAL_SIZE bytes)"
            sqlite3 "$BACKUP_FILE" "PRAGMA wal_checkpoint(TRUNCATE);" 2>/dev/null
            if [ $? -eq 0 ]; then
                echo "   ✓ WAL consolidado com sucesso"
                rm -f "$WAL_FILE" "$SHM_FILE"
            else
                echo -e "   ${YELLOW}⚠️  Erro ao consolidar WAL — arquivos separados preservados${NC}"
            fi
        else
            echo "   ✓ WAL vazio ou já consolidado"
            rm -f "$WAL_FILE" "$SHM_FILE"
        fi

        # 6. Backup das imagens
        echo "📸 [6/7] Realizando backup das imagens..."
        IMAGES_BACKUP="${BACKUP_FILE%.db}_images.zip"

        if dir_exists "$IMAGES_PATH"; then
            zip_backup "$IMAGES_PATH" "$IMAGES_BACKUP"

            IMG_SIZE=$(stat -f%z "$IMAGES_BACKUP" 2>/dev/null || stat -c%s "$IMAGES_BACKUP" 2>/dev/null || echo "0")
            if [ "$IMG_SIZE" -le 64 ]; then
                rm -f "$IMAGES_BACKUP"
                echo "   ℹ️ Nenhuma imagem encontrada para backup"
            else
                echo "   ✓ Backup de imagens concluído ($(format_size $IMG_SIZE))"
            fi
        else
            echo "   ℹ️ Diretório de imagens não encontrado no dispositivo"
        fi

        # 7. Verificar resultado
        echo "🔍 [7/7] Verificando backup..."
        SIZE=$(stat -f%z "$BACKUP_FILE" 2>/dev/null || stat -c%s "$BACKUP_FILE" 2>/dev/null)

        if [ "$SIZE" -gt 1000 ]; then
            SIZE_FORMATTED=$(format_size "$SIZE")
            INTEGRITY=$(sqlite3 "$BACKUP_FILE" "PRAGMA integrity_check;" 2>/dev/null)

            if [ "$INTEGRITY" == "ok" ]; then
                PONTOS_COUNT=$(sqlite3 "$BACKUP_FILE" "SELECT COUNT(*) FROM pontos;" 2>/dev/null || echo "?")

                echo ""
                echo "   📋 Últimos 3 pontos no backup:"
                sqlite3 -separator " | " "$BACKUP_FILE" "SELECT id, data, hora FROM pontos ORDER BY id DESC LIMIT 3;" 2>/dev/null | while read line; do
                    echo "      $line"
                done

                echo ""
                echo "═══════════════════════════════════════════════════════════════"
                echo ""
                echo -e "${GREEN}✅ Backup concluído com sucesso!${NC}"
                echo ""
                echo "   📄 Arquivo:    $(basename "$BACKUP_FILE")"
                echo "   📊 Tamanho:    $SIZE_FORMATTED"
                echo "   📝 Registros:  $PONTOS_COUNT pontos"
                echo "   📁 Caminho:    $BACKUP_FILE"
                echo ""
            else
                echo ""
                echo -e "${YELLOW}⚠️  Backup criado, mas com possíveis problemas de integridade${NC}"
                echo "   Verifique: sqlite3 '$BACKUP_FILE' 'PRAGMA integrity_check;'"
                echo ""
            fi
        else
            echo ""
            echo -e "${RED}❌ Erro: arquivo muito pequeno ($SIZE bytes) — backup pode estar corrompido${NC}"
            rm -f "$BACKUP_FILE" "$WAL_FILE" "$SHM_FILE" "$IMAGES_BACKUP"
            exit 1
        fi
        ;;

    # ───────────────────────────────────────────────────────────
    # RESTORE
    # ───────────────────────────────────────────────────────────
    restore)
        echo ""
        echo "╔═══════════════════════════════════════════════════════════╗"
        echo "║       📥 RESTAURAÇÃO DO BANCO DE DADOS (Debug/Release)    ║"
        echo "╚═══════════════════════════════════════════════════════════╝"
        echo ""
        echo "   Pacote:  $PACKAGE"
        echo "   Método:  $METHOD"
        echo "   Origem:  $BACKUP_DIR"
        echo ""

        # Selecionar arquivo de backup
        if [ -n "$2" ]; then
            if [ -f "$2" ]; then
                SELECTED_FILE="$2"
                SELECTED_NAME=$(basename "$SELECTED_FILE")
                echo "📄 Arquivo especificado: $SELECTED_NAME"
            else
                echo -e "${RED}❌ Arquivo não encontrado: $2${NC}"
                exit 1
            fi
        else
            if ! ls "$BACKUP_DIR"/*.db 1>/dev/null 2>&1; then
                echo -e "${RED}❌ Nenhum backup encontrado em: $BACKUP_DIR${NC}"
                echo ""
                echo "   Execute primeiro: $0 backup"
                echo ""
                exit 1
            fi

            echo "📋 Backups disponíveis (mais recentes primeiro):"
            echo ""
            show_backup_table
            echo ""
            echo "  [0] Cancelar"
            echo ""

            read -p "👉 Digite o número do backup para restaurar: " CHOICE

            if [[ "$CHOICE" == "0" ]] || [[ -z "$CHOICE" ]]; then
                echo ""
                echo "❌ Operação cancelada"
                echo ""
                exit 0
            fi

            if ! [[ "$CHOICE" =~ ^[0-9]+$ ]]; then
                echo -e "${RED}❌ Opção inválida: $CHOICE${NC}"
                exit 1
            fi

            if [ "$CHOICE" -lt 1 ] || [ "$CHOICE" -gt "${#BACKUP_FILES[@]}" ]; then
                echo -e "${RED}❌ Opção fora do intervalo: $CHOICE (1–${#BACKUP_FILES[@]})${NC}"
                exit 1
            fi

            SELECTED_FILE="${BACKUP_FILES[$((CHOICE-1))]}"
            SELECTED_NAME=$(basename "$SELECTED_FILE")
        fi

        if [[ ! "$SELECTED_FILE" == *.db ]]; then
            echo -e "${RED}❌ Arquivo inválido: deve ser um arquivo .db${NC}"
            exit 1
        fi

        SELECTED_SIZE=$(stat -f%z "$SELECTED_FILE" 2>/dev/null || stat -c%s "$SELECTED_FILE" 2>/dev/null)
        SELECTED_SIZE_FORMATTED=$(format_size "$SELECTED_SIZE")
        SELECTED_DATE=$(format_date "$SELECTED_NAME")
        PONTOS_NO_BACKUP=$(sqlite3 "$SELECTED_FILE" "SELECT COUNT(*) FROM pontos;" 2>/dev/null || echo "?")
        IMAGES_BACKUP="${SELECTED_FILE%.db}_images.zip"
        HAS_IMAGES="Não"
        [ -f "$IMAGES_BACKUP" ] && HAS_IMAGES="Sim"

        echo ""
        echo "═══════════════════════════════════════════════════════════════"
        echo ""
        echo -e "${YELLOW}⚠️  ATENÇÃO: Esta operação irá SUBSTITUIR o banco atual!${NC}"
        echo ""
        echo "   📄 Arquivo:    $SELECTED_NAME"
        echo "   📅 Data:       $SELECTED_DATE"
        echo "   📊 Tamanho:    $SELECTED_SIZE_FORMATTED"
        echo "   📝 Registros:  $PONTOS_NO_BACKUP pontos"
        echo "   📸 Imagens:    $HAS_IMAGES"
        echo "   🔧 Método:     $METHOD"
        echo ""
        read -p "❓ Confirma a restauração? (s/n): " CONFIRM

        if [[ ! "$CONFIRM" =~ ^[Ss]$ ]]; then
            echo ""
            echo "❌ Operação cancelada"
            echo ""
            exit 0
        fi

        echo ""
        echo "═══════════════════════════════════════════════════════════════"
        echo ""

        # 1. Parar app
        echo "🛑 [1/8] Parando app..."
        adb shell am force-stop "$PACKAGE"
        sleep 1

        # 2. Limpar cache
        echo "🧹 [2/8] Limpando cache do app..."
        run_cmd "rm -rf cache/*" 2>/dev/null

        # 3. Enviar backup para o dispositivo
        echo "📤 [3/8] Enviando backup para o dispositivo..."
        adb push "$SELECTED_FILE" /data/local/tmp/restore.db

        # 4. Remover banco atual + WAL + SHM
        echo "🗑️  [4/8] Removendo banco atual e arquivos WAL..."
        run_cmd "rm -f databases/$DB_NAME databases/$DB_NAME-shm databases/$DB_NAME-wal"

        # 5. Restaurar banco de dados
        echo "📥 [5/8] Copiando banco restaurado..."
        if [ "$METHOD" == "run-as" ]; then
            adb shell "cat /data/local/tmp/restore.db | run-as $PACKAGE sh -c 'cat > databases/$DB_NAME'"
        else
            USER_ID=$(get_app_uid)
            adb shell "su -c 'cp /data/local/tmp/restore.db /data/data/$PACKAGE/databases/$DB_NAME'"
            adb shell "su -c 'chown $USER_ID:$USER_ID /data/data/$PACKAGE/databases/$DB_NAME'"
        fi

        # 6. Ajustar permissões
        echo "🔒 [6/8] Ajustando permissões..."
        if [ "$METHOD" == "run-as" ]; then
            adb shell "run-as $PACKAGE chmod 660 databases/$DB_NAME"
        else
            adb shell "su -c 'chmod 660 /data/data/$PACKAGE/databases/$DB_NAME'"
        fi

        # 7. Limpar temporários do DB
        echo "🧹 [7/8] Limpando temporários..."
        adb shell rm -f /data/local/tmp/restore.db

        # 8. Restaurar imagens
        if [ -f "$IMAGES_BACKUP" ]; then
            echo "📥 [8/8] Restaurando imagens..."
            run_cmd "rm -rf $IMAGES_PATH/*" 2>/dev/null
            run_cmd "mkdir -p $IMAGES_PATH" 2>/dev/null

            # Extrair zip para temp local e reenviar via tar pipe (funciona com run-as e su)
            TEMP_RESTORE=$(mktemp -d)
            unzip -q "$IMAGES_BACKUP" -d "$TEMP_RESTORE" 2>/dev/null

            if [ "$METHOD" == "run-as" ]; then
                (cd "$TEMP_RESTORE" && tar -cz .) | adb shell "run-as $PACKAGE tar -xz -C ."
            else
                (cd "$TEMP_RESTORE" && tar -cz .) | adb shell "su -c 'cd /data/data/$PACKAGE && tar -xz -C .'"
                USER_ID=$(get_app_uid)
                adb shell "su -c 'chown -R $USER_ID:$USER_ID /data/data/$PACKAGE/$IMAGES_PATH'" 2>/dev/null
            fi

            rm -rf "$TEMP_RESTORE"
            echo "   ✓ Imagens restauradas"
        else
            echo "ℹ️  [8/8] Nenhuma imagem para restaurar."
        fi

        # Verificar restauração
        echo ""
        echo "🔍 Verificando restauração..."
        if [ "$METHOD" == "run-as" ]; then
            PONTOS_RESTAURADOS=$(adb shell "run-as $PACKAGE sqlite3 databases/$DB_NAME 'SELECT COUNT(*) FROM pontos;'" 2>/dev/null | tr -d '\r\n')
        else
            PONTOS_RESTAURADOS=$(adb shell "su -c 'sqlite3 /data/data/$PACKAGE/databases/$DB_NAME \"SELECT COUNT(*) FROM pontos;\"'" 2>/dev/null | tr -d '\r\n')
        fi

        echo ""
        echo "═══════════════════════════════════════════════════════════════"
        echo ""

        if [ "$PONTOS_RESTAURADOS" == "$PONTOS_NO_BACKUP" ]; then
            echo -e "${GREEN}✅ Restauração concluída com sucesso!${NC}"
            echo ""
            echo "   📝 Pontos restaurados: $PONTOS_RESTAURADOS"
        else
            echo -e "${YELLOW}⚠️  Restauração concluída, mas verifique os dados${NC}"
            echo ""
            echo "   📝 Pontos no backup:     $PONTOS_NO_BACKUP"
            echo "   📝 Pontos restaurados:   $PONTOS_RESTAURADOS"
        fi

        echo ""
        read -p "🚀 Deseja abrir o app agora? (s/n): " OPEN_APP
        if [[ "$OPEN_APP" =~ ^[Ss]$ ]]; then
            echo ""
            echo "⏳ Iniciando app..."
            adb shell monkey -p "$PACKAGE" -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1
            echo -e "${GREEN}✅ App iniciado!${NC}"
        fi
        echo ""
        ;;

    # ───────────────────────────────────────────────────────────
    # LIST
    # ───────────────────────────────────────────────────────────
    list)
        echo ""
        echo "╔═══════════════════════════════════════════════════════════╗"
        echo "║              📋 BACKUPS DISPONÍVEIS                       ║"
        echo "╚═══════════════════════════════════════════════════════════╝"
        echo ""
        echo "   Diretório: $BACKUP_DIR"
        echo ""

        if ! ls "$BACKUP_DIR"/*.db 1>/dev/null 2>&1; then
            echo -e "   ${YELLOW}Nenhum backup encontrado${NC}"
            echo ""
            echo "   Execute: $0 backup"
            echo ""
            exit 0
        fi

        show_backup_table

        TOTAL_SIZE=0
        TOTAL_COUNT=0
        for file in "$BACKUP_DIR"/*.db; do
            size=$(stat -f%z "$file" 2>/dev/null || stat -c%s "$file" 2>/dev/null)
            TOTAL_SIZE=$((TOTAL_SIZE + size))
            img_file="${file%.db}_images.zip"
            if [ -f "$img_file" ]; then
                img_size=$(stat -f%z "$img_file" 2>/dev/null || stat -c%s "$img_file" 2>/dev/null)
                TOTAL_SIZE=$((TOTAL_SIZE + img_size))
            fi
            ((TOTAL_COUNT++))
        done

        echo ""
        echo "═══════════════════════════════════════════════════════════════"
        echo ""
        echo "   Total: $TOTAL_COUNT backup(s), $(format_size $TOTAL_SIZE)"
        echo ""
        ;;

    # ───────────────────────────────────────────────────────────
    # HELP (default)
    # ───────────────────────────────────────────────────────────
    *)
        echo ""
        echo "╔═══════════════════════════════════════════════════════════╗"
        echo "║     📦 MeuPonto - Gerenciador de Backup (Debug/Release)   ║"
        echo "╚═══════════════════════════════════════════════════════════╝"
        echo ""
        echo "   Uso: $0 <comando> [opções]"
        echo ""
        echo "   Comandos:"
        echo "     backup      Cria backup do banco de dados e imagens"
        echo "     restore     Restaura backup (menu interativo ou arquivo direto)"
        echo "     list        Lista todos os backups disponíveis"
        echo ""
        echo "   Métodos de acesso suportados:"
        echo "     run-as  → builds debug ou releaseDebug (isDebuggable=true)"
        echo "     su      → qualquer build em dispositivo com ROOT"
        echo ""
        echo "   Para usar com build Release sem root:"
        echo "     ./gradlew :app:assembleReleaseDebug"
        echo "     adb install -r app/build/outputs/apk/releaseDebug/app-releaseDebug.apk"
        echo ""
        exit 0
        ;;
esac
