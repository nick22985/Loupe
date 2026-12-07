# Translating

NBT Editor is available in English, German, Polish, Spanish, French, Italian, Brazilian Portuguese, Russian, Simplified Chinese, Japanese and Korean. Everything after Polish is machine translated and nobody has checked it yet, so corrections are very welcome. Your name goes into `/get credits`.

Each translation is one file in `lang/`, named after its Minecraft locale code.

```json
{
  "@language": "Deutsch",
  "@translators": ["Your name"],
  "name": "NBT Editor",
  "potion.add": "Effekt hinzufügen"
}
```

`@language` is the language's own name for itself. Everyone in `@translators` shows up in `/get credits`. You don't have to finish a file. Anything missing falls back to English.

To start a new language:

1. Run `./gradlew checkLang`. It writes every English string to `build/lang/en_us.json` in the format above.
2. Copy that to `lang/<locale>.json`, fill in the two `@` fields and translate the values.
3. Run `./gradlew checkLang` again to see how far along you are.

The check fails on keys English doesn't have, on bad `@` fields and on placeholders that don't match the English. Reordering them, like `%2$s` before `%1$s`, is fine. When English gets new strings, `python3 tools/check-lang.py . --missing <locale>` prints what's missing with the English text, ready to paste in.

The English strings live in `src/main/lang/`. Each module has its own file at `src/main/lang/<mod>/<module id>.json`, and the lib's strings are in `src/main/lang/nick22985lib.json`. Keys there are short because the build adds the prefix. `"add"` in `src/main/lang/nbteditor/potion.json` becomes `nbteditor.potion.add`. A module's `module.name` is what the settings call it, and `config.<setting>` (plus `.desc`) labels its settings. Keys starting with `key.` are keybind names and categories, and the build leaves them as they are.
