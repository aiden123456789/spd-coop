"""Reads attack_cooldown and aggro_windup class defaults from the online version, following inheritance.
usage: extract_attack_speed.py <fork backend/app/engine dir> <original actors/mobs dir>"""
import ast, json, pathlib, sys
eng, mobs = map(pathlib.Path, sys.argv[1:3])
cls = {}
for f in list((eng / "entities").rglob("*.py")):
    for n in ast.parse(f.read_text(encoding="utf-8")).body:
        if not isinstance(n, ast.ClassDef): continue
        vals = {}
        for s in n.body:
            t = s.target if isinstance(s, ast.AnnAssign) else s.targets[0] if isinstance(s, ast.Assign) else None
            if isinstance(t, ast.Name) and t.id in ("attack_cooldown", "aggro_windup", "attack_delay") and isinstance(s.value, ast.Constant): vals[t.id] = float(s.value.value)
        cls[n.name] = ([b.id for b in n.bases if isinstance(b, ast.Name)], vals)
cls["MobEntity"] = cls["Mob"]
def get(c, k):
    if c not in cls: return None
    b, v = cls[c]
    if k in v: return v[k]
    for x in b:
        r = get(x, k)
        if r is not None: return r
def is_mob(c): return c in ("Mob", "MobEntity") or c in cls and any(is_mob(b) for b in cls[c][0])
base = get("Mob", "attack_cooldown"), get("Mob", "aggro_windup")
orig = {p.stem for p in mobs.rglob("*.java")}
out = {"default": base, "known": {}, "other": {}}
for c in sorted(cls):
    if c in ("Mob", "MobEntity") or not is_mob(c): continue
    v = get(c, "attack_cooldown"), get(c, "aggro_windup"), get(c, "attack_delay")
    if v[:2] != base or v[2] is not None: out["known" if c in orig else "other"][c] = v
out["mob_classes"] = sum(is_mob(c) for c in cls); out["missing_in_online"] = sorted(orig - set(cls))
print(json.dumps(out, indent=1))
