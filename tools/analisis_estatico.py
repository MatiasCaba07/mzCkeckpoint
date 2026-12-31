#!/usr/bin/env python3
"""Analisis estatico del proyecto sin compilar ni iniciar Minecraft.

Uso: python3 tools/analisis_estatico.py [raiz]     (requiere: pip install tree_sitter tree_sitter_java)

Comprueba SOLO lo que se puede demostrar leyendo el codigo del proyecto:
  sintaxis, imports propios, tipos propios usados sin importar, llamadas y constructores propios (existencia y aridad),
  campos y constantes propios, acceso a miembros private, clases de cliente usadas desde codigo comun, payloads sin registrar,
  ids de registro repetidos, fichas de la Enciclopedia.
NO comprueba firmas de Minecraft/Fabric ni tipos de expresiones: un resultado limpio no significa que compile.
"""
import collections
import os
import re
import sys

import tree_sitter_java
from tree_sitter import Language, Parser

ROOT = sys.argv[1] if len(sys.argv) > 1 else "."
SRC = os.path.join(ROOT, "src", "main", "java")
PKG = "com.mzcheckpoint"
PARSER = Parser(Language(tree_sitter_java.language()))
TYPE_NODES = ("class_declaration", "interface_declaration", "enum_declaration", "record_declaration", "annotation_type_declaration")
problems = []


def text(n):
    return n.text.decode("utf-8")


def walk(n):
    stack = [n]
    while stack:
        x = stack.pop()
        yield x
        stack.extend(reversed(x.children))


class Type:
    def __init__(self, qname, file, node):
        self.qname, self.file, self.node = qname, file, node
        self.name = qname.rsplit(".", 1)[-1]
        self.kind = node.type
        self.methods = collections.defaultdict(list)   # name -> [(min_args, varargs, private)]
        self.ctors = []
        self.fields = {}                               # name -> private
        self.supers = []
        self.nested = {}


class Unit:
    def __init__(self, path, tree):
        self.path, self.root = path, tree.root_node
        self.package, self.imports, self.static_imports, self.wild = "", {}, {}, []
        self.types = []
        for c in self.root.children:
            if c.type == "package_declaration":
                self.package = text(c.children[1])
            elif c.type == "import_declaration":
                static = any(k.type == "static" for k in c.children)
                star = any(k.type == "asterisk" for k in c.children)
                name = next(text(k) for k in c.children if k.type in ("scoped_identifier", "identifier"))
                line = c.start_point[0] + 1
                if static:
                    self.static_imports["*" + name if star else name.rsplit(".", 1)[-1]] = (name, line)
                elif star:
                    self.wild.append(name)
                else:
                    self.imports[name.rsplit(".", 1)[-1]] = (name, line)


types = {}        # qualified name -> Type
units = []


def params(node):
    p = node.child_by_field_name("parameters")
    if p is None:
        return 0, False
    ps = [c for c in p.named_children if c.type in ("formal_parameter", "spread_parameter")]
    var = any(c.type == "spread_parameter" for c in ps)
    return len(ps) - (1 if var else 0), var


def is_private(node):
    return any(c.type == "modifiers" and "private" in text(c).split() for c in node.children)


def collect(unit, node, prefix, outer=None):
    name = text(node.child_by_field_name("name"))
    t = Type(prefix + "." + name, unit, node)
    types[t.qname] = t
    unit.types.append(t)
    if outer:
        outer.nested[name] = t
    for field in ("superclass", "interfaces"):
        s = node.child_by_field_name(field)
        if s is not None:
            t.supers += [text(x) for x in walk(s) if x.type == "type_identifier"]
    for c in node.children:
        if c.type == "extends_interfaces":
            t.supers += [text(x) for x in walk(c) if x.type == "type_identifier"]
    body = node.child_by_field_name("body")
    if node.type == "record_declaration":
        p = node.child_by_field_name("parameters")
        comps = [c for c in p.named_children if c.type in ("formal_parameter", "spread_parameter")]
        for c in comps:
            n = c.child_by_field_name("name")
            if n is not None:
                t.fields[text(n)] = True
                t.methods[text(n)].append((0, False, False))
        t.ctors.append((len(comps), False, False))
    members = []
    for c in body.named_children:
        members += c.named_children if c.type == "enum_body_declarations" else [c]
    for c in members:
        if c.type in TYPE_NODES:
            collect(unit, c, t.qname, t)
        elif c.type == "method_declaration":
            n, var = params(c)
            t.methods[text(c.child_by_field_name("name"))].append((n, var, is_private(c)))
        elif c.type == "constructor_declaration":
            n, var = params(c)
            t.ctors.append((n, var, is_private(c)))
        elif c.type in ("field_declaration", "constant_declaration"):
            for d in c.named_children:
                if d.type == "variable_declarator":
                    t.fields[text(d.child_by_field_name("name"))] = is_private(c)
        elif c.type == "enum_constant":
            t.fields[text(c.child_by_field_name("name"))] = False


def report(unit, node, msg):
    line = node if isinstance(node, int) else node.start_point[0] + 1
    problems.append(f"{os.path.relpath(unit.path, ROOT)}:{line}: {msg}")


for dp, _, files in os.walk(SRC):
    for f in sorted(files):
        if not f.endswith(".java"):
            continue
        path = os.path.join(dp, f)
        with open(path, "rb") as fh:
            u = Unit(path, PARSER.parse(fh.read()))
        units.append(u)
        if u.root.has_error:
            bad = next((n for n in walk(u.root) if n.type == "ERROR" or n.is_missing), u.root)
            report(u, bad, "error de sintaxis")
        for c in u.root.named_children:
            if c.type in TYPE_NODES:
                collect(u, c, u.package)

by_simple = collections.defaultdict(list)
for t in types.values():
    by_simple[t.name].append(t)


def enclosing_types(unit, node):
    out, n = [], node
    while n is not None:
        if n.type in TYPE_NODES:
            out += [t for t in unit.types if t.node.start_byte == n.start_byte and t.node.type == n.type]
        n = n.parent
    return out


def resolve(unit, name, node=None):
    """Tipo propio al que se refiere un nombre simple en este punto, o None."""
    chain = enclosing_types(unit, node) if node is not None else []
    for t in chain:
        if t.name == name:
            return t
        found = member_type(t, name)
        if found:
            return found
    for t in unit.types:
        if t.qname == unit.package + "." + name:
            return t
    if name in unit.imports:
        return types.get(unit.imports[name][0])
    return types.get(unit.package + "." + name)


_supers_cache = {}


def supers_of(t):
    if t.qname not in _supers_cache:
        _supers_cache[t.qname] = _supers_of(t)
    return _supers_cache[t.qname]


def _supers_of(t):
    """Supertipos propios (None = externo). Se resuelven sin mirar herencia, para no entrar en ciclos."""
    out = []
    u = t.file
    for name in t.supers:
        if name in MARKER_SUPERS:
            continue                                                    # interfaces externas que no aportan miembros
        found = None
        prefix = t.qname.rsplit(".", 1)[0]
        while found is None and prefix != u.package and "." in prefix:
            found = types.get(prefix + "." + name)
            prefix = prefix.rsplit(".", 1)[0]
        if found is None and name in u.imports:
            found = types.get(u.imports[name][0])
        if found is None:
            found = types.get(u.package + "." + name) or next((x for x in u.types if x.name == name and x is not t), None)
        out.append(found if found is not t else None)
    return out


def member_type(t, name, seen=None):
    seen = seen or set()
    if t.qname in seen:
        return None
    seen.add(t.qname)
    if name in t.nested:
        return t.nested[name]
    for s in supers_of(t):
        if s:
            r = member_type(s, name, seen)
            if r:
                return r
    return None


def lookup(t, table, name, seen=None):
    """-> (lista o valor encontrado, tipo que lo declara, hay_supertipo_externo)"""
    seen = seen if seen is not None else set()
    if t.qname in seen:
        return [], False
    seen.add(t.qname)
    found = []
    values = getattr(t, table)
    if name in values:
        found.append((values[name], t))
    external = t.kind in ("enum_declaration", "record_declaration")     # Enum / Record / Object
    if t.kind == "class_declaration" and not t.node.child_by_field_name("superclass"):
        external_object = True
    else:
        external_object = False
    for s in supers_of(t):
        if s is None:
            external = True
        else:
            f, e = lookup(s, table, name, seen)
            found += f
            external = external or e
    return found, external or (external_object and name in OBJECT_METHODS)


MARKER_SUPERS = {"ModInitializer", "ClientModInitializer", "DedicatedServerModInitializer", "Runnable", "AutoCloseable"}
OBJECT_METHODS = {"equals", "hashCode", "toString", "getClass", "notify", "notifyAll", "wait", "clone", "finalize"}
ENUM_METHODS = {"values", "valueOf", "ordinal", "name", "compareTo", "getDeclaringClass"}


def arity_ok(sigs, n):
    return any(n == m or (var and n >= m) for m, var, _ in sigs)


DECLS = ("variable_declarator", "formal_parameter", "catch_formal_parameter", "enhanced_for_statement", "resource", "instanceof_expression", "type_pattern")
_decl_cache = {}


def declared_in(path, scope):
    """nombre -> primera posicion en que se declara dentro de este ambito (se calcula una vez)."""
    key = (path, scope.start_byte, scope.end_byte, scope.type)
    if key not in _decl_cache:
        names = {}
        for x in walk(scope):
            if x.type in DECLS:
                nm = x.child_by_field_name("name")
                if nm is not None:
                    k = text(nm)
                    names[k] = min(names.get(k, x.start_byte), x.start_byte)
            elif x.type == "lambda_expression":
                ps = x.child_by_field_name("parameters")
                if ps is not None:
                    for k in ([ps] if ps.type == "identifier" else [c for c in ps.named_children if c.type == "identifier"]):
                        names[text(k)] = min(names.get(text(k), x.start_byte), x.start_byte)
        _decl_cache[key] = names
    return _decl_cache[key]


def locals_named(unit, node, name):
    """True si 'name' es una variable local, parametro o campo visible (entonces no es un tipo)."""
    n = node
    while n is not None:
        if n.type in ("method_declaration", "constructor_declaration", "static_initializer", "field_declaration", "compact_constructor_declaration"):
            first = declared_in(unit.path, n).get(name)
            if first is not None and first <= node.start_byte:
                return True
        n = n.parent
    for t in enclosing_types(unit, node):
        if lookup(t, "fields", name)[0]:
            return True
    return False


def check_member(unit, node, owner, name, argc):
    table = "fields" if argc is None else "methods"
    found, external = lookup(owner, table, name)
    if owner.kind == "enum_declaration" and name in ENUM_METHODS:
        return
    if not found:
        if argc is None and (member_type(owner, name) or name in ("length",)):
            return
        if not external or (argc is None and owner.kind in ("enum_declaration", "record_declaration")):
            report(unit, node, f"{owner.name}.{name}{'()' if argc is not None else ''} no existe")
        return
    if argc is not None:
        sigs = [s for lst, _ in found for s in lst]
        if not arity_ok(sigs, argc) and not external:
            report(unit, node, f"{owner.name}.{name}: ninguna version recibe {argc} argumentos")
        private = all(s[2] for s in sigs)
    else:
        private = all(v for v, _ in found)
    if private:
        here = enclosing_types(unit, node)
        top = here[-1] if here else None
        decl = found[0][1]
        if top and not (decl.qname == top.qname or decl.qname.startswith(top.qname + ".")):
            report(unit, node, f"acceso a miembro private {decl.name}.{name}")


def client_only_users(u):
    """True si todo lo que menciona a las clases de este archivo vive en codigo de cliente o mixins."""
    names = [t.qname.rsplit(".", 1)[-1] for t in types.values() if t.unit is u] if hasattr(Type, "unit") else [u.path.rsplit("/", 1)[-1][:-5]]
    pat = re.compile(r"\b(" + "|".join(map(re.escape, names)) + r")\b")
    users = [o for o in units if o is not u and pat.search(text(o.root))]
    return bool(users) and all(".client" in o.package or ".mixin" in o.package for o in users)


for u in units:
    for name, (full, line) in u.imports.items():
        if full.startswith(PKG + ".") and full not in types:
            report(u, line, f"import inexistente: {full}")
    client_file = ".client" in u.package or ".mixin" in u.package
    if not client_file and not client_only_users(u):
        for name, (full, line) in u.imports.items():
            if full.startswith((PKG + ".client.", "net.minecraft.client.", "net.fabricmc.fabric.api.client.", "software.bernie.geckolib.renderer")):
                report(u, line, f"codigo comun importa una clase de cliente (riesgo en servidor dedicado): {full}")
    for n in walk(u.root):
        if n.type == "type_identifier":
            p = n.parent
            if p.type == "scoped_type_identifier" and p.children[0].id != n.id:
                continue
            nm = text(n)
            if nm in by_simple and nm not in u.imports and not u.wild and resolve(u, nm, n) is None:
                if not hasattr(u, "generics"):
                    u.generics = {text(k).split()[0] for x in walk(u.root) if x.type == "type_parameters" for k in x.named_children}
                generic = nm in u.generics
                external_super = any(None in supers_of(t) for t in enclosing_types(u, n))
                if not generic and not external_super:
                    report(u, n, f"tipo propio '{nm}' usado sin importar")
        elif n.type == "method_invocation":
            obj, name = n.child_by_field_name("object"), text(n.child_by_field_name("name"))
            argc = len([a for a in n.child_by_field_name("arguments").named_children if a.type not in ("line_comment", "block_comment")])
            if obj is None:
                chain = enclosing_types(u, n)
                found, external = False, False
                for t in chain:
                    f, e = lookup(t, "methods", name)
                    external = external or e
                    if f:
                        found = True
                        if not arity_ok([s for lst, _ in f for s in lst], argc) and not e:
                            report(u, n, f"{name}: ninguna version recibe {argc} argumentos")
                        break
                if not found and not external and name not in u.static_imports and not any(k.startswith("*") for k in u.static_imports):
                    q = n.parent
                    in_anon = False
                    while q is not None:
                        if q.type == "class_body" and q.parent.type == "object_creation_expression":
                            in_anon = True
                        q = q.parent
                    if not in_anon:
                        report(u, n, f"metodo {name}() no existe en esta clase")
            elif obj.type == "identifier":
                if not locals_named(u, obj, text(obj)):
                    owner = resolve(u, text(obj), n)
                    if owner:
                        check_member(u, n, owner, name, argc)
                    elif text(obj) in by_simple and text(obj) not in u.imports and not u.wild:
                        report(u, n, f"'{text(obj)}' usado sin importar")
        elif n.type == "field_access":
            obj, fld = n.child_by_field_name("object"), n.child_by_field_name("field")
            if obj is not None and obj.type == "identifier" and fld.type == "identifier" and not locals_named(u, obj, text(obj)):
                owner = resolve(u, text(obj), n)
                if owner:
                    check_member(u, n, owner, text(fld), None)
        elif n.type == "object_creation_expression":
            ty = n.child_by_field_name("type")
            if ty.type == "type_identifier" and not any(c.type == "class_body" for c in n.children):
                owner = resolve(u, text(ty), n)
                if owner and owner.kind in ("class_declaration", "record_declaration"):
                    argc = len([a for a in n.child_by_field_name("arguments").named_children if a.type not in ("line_comment", "block_comment")])
                    if owner.ctors:
                        if not arity_ok(owner.ctors, argc):
                            report(u, n, f"new {owner.name}: ningun constructor recibe {argc} argumentos")
                    elif argc:
                        report(u, n, f"new {owner.name}: no declara constructor con {argc} argumentos")

# ---------------------------------------------------------------- registros, payloads y Enciclopedia
sources = {u.path: u.root.text.decode("utf-8") for u in units}
alltext = "\n".join(sources.values())
registered = set(re.findall(r"(?:playS2C|playC2S)\(\)\s*\.register\(\s*([\w.]+)\.(?:TYPE|ID)\b", alltext))
registered = {r.rsplit(".", 1)[-1] for r in registered}
declared = {t.name for t in types.values() if "CustomPacketPayload" in t.supers}
for name in sorted(declared - registered):
    problems.append(f"payload {name}: no se encontro su registro en PayloadTypeRegistry")
attachments = re.findall(r"AttachmentRegistry\.create\w*\(\s*Identifier\.\w+\([^,]+,\s*\"([^\"]+)\"", alltext)
for name, n in collections.Counter(attachments).items():
    if n > 1:
        problems.append(f"attachment repetido: {name}")

cat = next((v for k, v in sources.items() if k.endswith("EncyclopediaCatalog.java")), "")
sheets = "\n".join(v for k, v in sources.items() if k.endswith(("EncyclopediaSheets.java", "BeastSheets.java")))
# las fichas de la fauna se arman en tiempo de ejecucion (FaunaLore): se toman las especies del enum
fauna = next((v for k, v in sources.items() if k.endswith("fauna/Species.java")), "")
sheets += "".join(f'\nput("bestiary/{i}"' for i in re.findall(r'^\s*[A-Z_]+\("([a-z_]+)",', fauna, re.M))
if cat and sheets:
    put = {"put": "bestiary", "putItem": "item", "putPlace": "place", "putMagic": "magic", "putHistory": "history", "putRecipe": "recipe"}
    have = []
    for kind, ident in re.findall(r"^\s*(?:EncyclopediaSheets\.)?(put\w*)\(\"([^\"]+)\"", sheets, re.M):
        have.append(ident if "/" in ident else put.get(kind, "?") + "/" + ident)
    ids = set(have)
    ids_cat = set(re.findall(r"new Entry\(\"(recipe/[^\"]+)\"", cat))
    for block, prefix in re.findall(r"new String\[\]\[\] \{(.*?)\}\s*\)\s*l\.add\(new Entry\(\"(\w+)/", cat, re.S):
        ids_cat |= {prefix + "/" + x for x in re.findall(r"\{\"([^\"]+)\"\s*,", block)}
    for i in sorted(ids_cat - ids):
        problems.append(f"Enciclopedia: {i} esta en el catalogo y no tiene ficha")
    for i in sorted(ids - ids_cat):
        problems.append(f"Enciclopedia: {i} tiene ficha y no esta en el catalogo")
    for i, c in collections.Counter(have).items():
        if c > 1:
            problems.append(f"Enciclopedia: ficha repetida {i}")
    used = set(re.findall(r"discover\([^;\n]*?\"((?:bestiary|item|place|magic|history|recipe)/\w+)\"", alltext))
    obs = next((v for k, v in sources.items() if k.endswith("SoulObservation.java")), "")
    used |= set(re.findall(r"\"((?:magic|history)/\w+)\"", obs))
    for i in sorted(used - ids_cat):
        problems.append(f"Enciclopedia: se desbloquea {i}, que no existe")

for p in sorted(set(problems)):
    print(p)

# ---- limites de texto que exigen las simulaciones puras (EncyclopediaSim: pestanas 11..699; EchidnaSim: lineas <= 230)
def literal(n):
    if n.type == "string_literal":
        return text(n)[1:-1].replace('\\"', '"').replace("\\n", "\n")
    if n.type == "binary_expression":
        a, b = literal(n.child_by_field_name("left")), literal(n.child_by_field_name("right"))
        return None if a is None or b is None else a + b
    return literal(n.named_children[0]) if n.type == "parenthesized_expression" else None


FIRST_TAB = {"put": 3, "putItem": 2, "putPlace": 2, "putMagic": 2, "putHistory": 2, "putRecipe": 2}
for u in units:
    sheets = u.path.endswith("EncyclopediaSheets.java")
    if not sheets and not u.path.endswith(("EchidnaDialogue.java", "SoulInvestigation.java")):
        continue
    for n in walk(u.root):
        if n.type != "method_invocation":
            continue
        nm = text(n.child_by_field_name("name"))
        args = n.child_by_field_name("arguments").named_children
        if sheets and nm in FIRST_TAB and (nm != "put" or len(args) == 8):
            for v in map(literal, args[FIRST_TAB[nm]:]):
                if v is not None and not 10 < len(v) < 700:
                    report(u, n, f"texto de ficha fuera de rango ({len(v)} caracteres): {v!r}")
        elif not sheets and nm in ("n", "me", "act"):
            for v in map(literal, args):
                if v is not None and len(v) > 230:
                    report(u, n, f"linea de dialogo demasiado larga ({len(v)} caracteres)")


# ---- todo inicializador tiene que figurar en fabric.mod.json (un merge puede borrar la linea y nada falla al compilar)
import json
with open(os.path.join(ROOT, "src/main/resources/fabric.mod.json"), encoding="utf-8") as fh:
    listed = {e if isinstance(e, str) else e.get("value") for v in json.load(fh)["entrypoints"].values() for e in v}
for u in units:
    m = re.search(r"^(?:public\s+)?(?:final\s+)?class\s+(\w+)[^{]*\bimplements\b[^{]*\b(?:Client|DedicatedServer)?(?:Mod)Initializer\b", text(u.root), re.M)
    if m and u.package + "." + m.group(1) not in listed:
        report(u, u.root, f"{m.group(1)} implementa un inicializador pero no esta en fabric.mod.json")

print(f"\n{len(units)} archivos, {len(types)} tipos, {len(set(problems))} hallazgos")
sys.exit(1 if problems else 0)
