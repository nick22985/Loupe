#!/usr/bin/env bash
set -euo pipefail

MC_VERSION="${MC_VERSION:-26.3}"
MODS_DIR="${MODS_DIR:-$HOME/.var/app/net.labymod.LabyMod/data/LabyMod/instances/0406140e-dce3-439b-8d4d-05fba677c9ee/loader/fabric/$MC_VERSION/mods}"
BACKUP_DIR="$MODS_DIR/../nbteditor-backup"

cd "$(dirname "$0")/.."

if [ ! -d "$MODS_DIR" ]; then
	echo "Mods folder not found: $MODS_DIR" >&2
	exit 1
fi

MOD_ID="$(grep -E '^\s*mod.id\s*=' stonecutter.properties.toml | head -n1 | cut -d= -f2 | tr -d '[:space:]"')"

shopt -s nullglob nocaseglob
OLD_JARS=("$MODS_DIR"/*nbt*edit*.jar "$MODS_DIR"/"$MOD_ID"-*.jar "$MODS_DIR"/loupe-*.jar)
for group in src/main/mods/*/mod.properties; do
	OLD_JARS+=("$MODS_DIR"/"$(basename "$(dirname "$group")")"-*.jar)
done
shopt -u nullglob nocaseglob

removed=0
mkdir -p "$BACKUP_DIR"
for old in "${OLD_JARS[@]}"; do
	[ -f "$old" ] || continue
	echo "Removed $(basename "$old")"
	mv -f "$old" "$BACKUP_DIR/"
	removed=$((removed + 1))
done

if [ "$removed" -eq 0 ]; then
	echo "No Loupe jars in $MODS_DIR"
else
	echo "Moved $removed jars to $(cd "$BACKUP_DIR" && pwd)"
fi
