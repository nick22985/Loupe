#!/usr/bin/env python3
import os
import re
import sys

root = sys.argv[1] if len(sys.argv) > 1 else os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
src = os.path.join(root, "src")
mods_dir = os.path.join(src, "main", "mods")
mods = sorted(d for d in os.listdir(mods_dir) if os.path.isfile(os.path.join(mods_dir, d, "mod.properties")))
declaration = re.compile(r"(?<![\w.])(class|interface|enum|record)\s+[A-Z]\w*")
anonymous = re.compile(r"(?<![\w.])new\s+[A-Za-z_][\w.]*\s*(<[^;(){}]*>)?\s*\(")
static_import = re.compile(r"^\s*import\s+static\s+[\w.]+\.([a-z]\w*|\*)\s*;", re.M)
package_line = re.compile(r"^\s*package\s+([\w.]+)\s*;", re.M)
import_line = re.compile(r"^\s*import\s+(?:static\s+)?([\w.]+)(?:\.\*)?\s*;", re.M)
qualified = re.compile(r"(?<![\w.])((?:net\.minecraft|com\.mojang|net\.fabricmc|com\.google|org\.apache|it\.unimi|io\.netty|org\.slf4j|org\.joml|org\.lwjgl|com\.terraformersmc|org\.spongepowered|com\.nick22985)\.[\w.]+)")
LIB = "com.nick22985.lib"
FABRIC = LIB + ".fabric"

module_packages = {}
for mod in mods:
    with open(os.path.join(mods_dir, mod, "mod.properties"), encoding="utf-8") as f:
        for line in f:
            key, _, value = line.partition("=")
            if key.strip().startswith("module.") and value.strip():
                module_packages[value.strip().rsplit(".", 1)[0]] = (mod, key.strip()[len("module."):])


def package_of(name):
    parts = []
    for part in name.split("."):
        if part[:1].isupper():
            break
        parts.append(part)
    return ".".join(parts)


def within(name, package):
    return name == package or name.startswith(package + ".")


def owner(package):
    if within(package, FABRIC):
        return ("lib", "fabric")
    if within(package, LIB):
        return ("lib", "core")
    for mod in mods:
        if within(package, "com.nick22985." + mod + ".api"):
            return (mod, "api")
    best = max((p for p in module_packages if within(package, p)), key=len, default=None)
    if best is not None:
        return module_packages[best]
    return None


def describe(who):
    if who[0] == "lib":
        return "lib/" + who[1]
    return who[0] + " " + ("api" if who[1] == "api" else "module " + who[1])


def allowed(source, target):
    if target == source or target == ("lib", "core"):
        return True
    return target == (source[0], "api") and source[0] != "lib"


def boundaries(source, code, test):
    found = []
    m = package_line.search(code)
    if not m:
        return found
    who = owner(m.group(1))
    if who is None:
        return [(1, "package %s is not lib, a mod's api or a module listed in src/main/mods/<mod>/mod.properties" % m.group(1))]
    if who == ("lib", "fabric"):
        return found
    names = [(n.group(1), n.start(1)) for n in import_line.finditer(code)]
    names += [(n.group(1), n.start(1)) for n in qualified.finditer(code) if not code[max(0, n.start() - 8):n.start()].rstrip().endswith(("import", "package", "static"))]
    for name, at in names:
        line = code.count("\n", 0, at) + 1
        if within(name, "com.nick22985"):
            target = owner(package_of(name))
            if target is None or not allowed(who, target):
                found.append((line, "%s can't use %s" % (describe(who), name if target is None else describe(target))))
        elif not (within(name, "java") or within(name, "javax") or (test and within(name, "org.junit"))):
            found.append((line, "%s can't use %s: only lib/fabric sees Minecraft, Fabric and other libraries" % (describe(who), name)))
    return found


def strip(source):
    out = []
    i = 0
    n = len(source)
    while i < n:
        c = source[i]
        if source.startswith("//", i):
            j = source.find("\n", i)
            i = n if j < 0 else j
        elif source.startswith("/*", i):
            j = source.find("*/", i + 2)
            i = n if j < 0 else j + 2
        elif source.startswith('"""', i):
            j = source.find('"""', i + 3)
            out.append('""')
            i = n if j < 0 else j + 3
        elif c == '"' or c == "'":
            j = i + 1
            while j < n and source[j] != c:
                j += 2 if source[j] == "\\" else 1
            out.append(c + c)
            i = j + 1
        else:
            out.append(c)
            i += 1
    return "".join(out)


def problems(path, test):
    source = open(path, encoding="utf-8").read()
    code = strip(source)
    found = []
    if not test:
        for m in static_import.finditer(source):
            found.append((source.count("\n", 0, m.start()) + 1, "static method import"))
    depth = 0
    depth_at = []
    for c in code:
        depth_at.append(depth)
        if c == "{":
            depth += 1
        elif c == "}":
            depth -= 1
    for m in declaration.finditer(code):
        if depth_at[m.start()] > 0:
            found.append((code.count("\n", 0, m.start()) + 1, "nested " + m.group(1)))
    for m in anonymous.finditer(code):
        j = m.end()
        level = 1
        while j < len(code) and level:
            if code[j] == "(":
                level += 1
            elif code[j] == ")":
                level -= 1
            j += 1
        rest = code[j:j + 64].lstrip()
        if rest.startswith("{"):
            found.append((code.count("\n", 0, m.start()) + 1, "anonymous class"))
    if not os.sep + "gametest" + os.sep in path and not os.sep + "smoke" + os.sep in path:
        found.extend(boundaries(source, code, test))
    return found


failed = False
for base in [src]:
    for directory, dirs, files in os.walk(base):
        dirs[:] = [d for d in dirs if d not in ("build", ".gradle")]
        for name in files:
            if not name.endswith(".java"):
                continue
            path = os.path.join(directory, name)
            test = os.sep + "test" + os.sep in path or os.sep + "gametest" + os.sep in path
            for line, message in problems(path, test):
                print("%s:%d: %s" % (os.path.relpath(path, root), line, message))
                failed = True
if failed:
    print("types must be top-level, static helpers must be called through their util class, and code can only use the lib, its own mod's api and its own module", file=sys.stderr)
    sys.exit(1)
print("structure ok")
