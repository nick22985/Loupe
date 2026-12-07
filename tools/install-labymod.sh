#!/usr/bin/env bash
set -euo pipefail

MC_VERSION="${MC_VERSION:-26.3}"
CACHE_DIR="${CACHE_DIR:-.gradle-install}"
MODS_DIR="${MODS_DIR:-$HOME/.var/app/net.labymod.LabyMod/data/LabyMod/instances/0406140e-dce3-439b-8d4d-05fba677c9ee/loader/fabric/$MC_VERSION/mods}"
BACKUP_DIR="$MODS_DIR/../nbteditor-backup"

cd "$(dirname "$0")/.."

if [ ! -d "$MODS_DIR" ]; then
	echo "Mods folder not found: $MODS_DIR" >&2
	exit 1
fi

if [ ! -d "versions/$MC_VERSION" ]; then
	echo "Unknown Minecraft version: $MC_VERSION" >&2
	exit 1
fi

property() {
	grep -E "^\s*$1\s*=" stonecutter.properties.toml | head -n1 | cut -d= -f2 | tr -d '[:space:]"'
}

MOD_ID="$(property mod.id)"
VERSION="$(property mod.version)"

chmod +x ./gradlew
if command -v mise >/dev/null 2>&1; then
	mise exec java@25 -- ./gradlew --project-cache-dir "$CACHE_DIR" ":$MC_VERSION:build"
else
	./gradlew --project-cache-dir "$CACHE_DIR" ":$MC_VERSION:build"
fi

JARS=()
MOD_GROUPS=()
for group in src/main/mods/*/mod.properties; do
	MOD_GROUPS+=("$(basename "$(dirname "$group")")")
	JAR="versions/$MC_VERSION/build/libs/${MOD_GROUPS[-1]}-$VERSION+$MC_VERSION.jar"
	if [ ! -f "$JAR" ]; then
		echo "Built jar not found: $JAR" >&2
		exit 1
	fi
	JARS+=("$JAR")
done

shopt -s nullglob nocaseglob
OLD_JARS=("$MODS_DIR"/*nbt*edit*.jar "$MODS_DIR"/"$MOD_ID"-*.jar)
for group in "${MOD_GROUPS[@]}"; do
	OLD_JARS+=("$MODS_DIR"/"$group"-*.jar)
done
shopt -u nullglob nocaseglob
if [ ${#OLD_JARS[@]} -gt 0 ]; then
	mkdir -p "$BACKUP_DIR"
	for old in "${OLD_JARS[@]}"; do
		[ -f "$old" ] || continue
		echo "Moving old jar to backup: $(basename "$old")"
		mv -f "$old" "$BACKUP_DIR/"
	done
fi

for jar in "${JARS[@]}"; do
	cp "$jar" "$MODS_DIR/"
	echo "Installed $(basename "$jar") to $MODS_DIR"
done
