"""Has the local model draft spec'd logic classes plus tests into a module.
usage: local_draft.py PHASE_DIR MODULE PACKAGE_PATH Name [Name...]
  e.g. local_draft.py phase3 controller spdcoop/controller/logic StickMath HighlightNav
The lead then compiles, runs the tests and reviews; the local model never touches git."""
import re, sys, pathlib
sys.path.insert(0, "tools")
from ask import ask
phase, module, pkg, names = sys.argv[1], sys.argv[2], sys.argv[3], sys.argv[4:]
common = open(f"tools/tasks/{phase}/common.txt", encoding="utf-8").read()
root = pathlib.Path(module) / "src"
for name in names:
    spec = open(f"tools/tasks/{phase}/{name}.txt", encoding="utf-8").read()
    txt, u, stop, s = ask(common + "\n" + spec)
    blocks = re.findall(r"```java\n(.*?)```", txt, re.S)
    if len(blocks) != 2:
        print(name, "BAD OUTPUT", txt[:300]); continue
    for kind, body, suffix in (("main", blocks[0], ""), ("test", blocks[1], "Test")):
        p = root / kind / "java" / pkg / f"{name}{suffix}.java"
        p.parent.mkdir(parents=True, exist_ok=True)
        p.write_text(body, encoding="utf-8", newline="\n")
    print(f"{name} {s:.0f}s out={u.get('output_tokens')} stop={stop}")
