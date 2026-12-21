"""Has the local model draft spec'd logic classes plus tests into a module.
usage: local_draft.py PHASE_DIR MODULE PACKAGE_PATH Name [Name...] [--blocks=N] [--only=main|test]
                      [--common=NAME] [--reuse] [max_tokens]
  --common=NAME picks tools/tasks/PHASE_DIR/NAME.txt as the conventions block prepended to
  every spec; the default is common.txt, which is for the pure-Java net and logic modules.
  The server module needs common-server.txt, which allows reflection and the game jar.
  e.g. local_draft.py phase3 controller spdcoop/controller/logic StickMath HighlightNav
       local_draft.py phase4 net spdcoop/net CodecTest --blocks=1 --only=test 20000
The default is two blocks per name: the class, then its <Name>Test. --blocks=1 --only=test
asks for a single block and writes it as <Name>Test.java, for when the class under test was
drafted in an earlier call and only the test is left.
The raw reply is always kept at tools/tasks/PHASE_DIR/Name.raw.txt so a bad output can be
diagnosed instead of guessed at; --reuse extracts from that saved reply instead of asking the
model again, for when a good draft was written out but the call itself died afterwards.
The lead then compiles, runs the tests and reviews; the local model never touches git."""
import re, sys, pathlib
sys.path.insert(0, "tools")
from ask import ask

argv = sys.argv[1:]
blocks_wanted, only, common_name, reuse = 2, None, "common", False
positional = []
i = 0
while i < len(argv):
    a = argv[i]
    if a == "--reuse":
        reuse = True
    elif a.startswith("--blocks="):
        blocks_wanted = int(a.split("=", 1)[1])
    elif a.startswith("--only="):
        only = a.split("=", 1)[1]
    elif a.startswith("--common="):
        common_name = a.split("=", 1)[1]
    elif a == "--blocks" or a == "--only" or a == "--common":
        i += 1
        v = argv[i]
        if a == "--blocks":
            blocks_wanted = int(v)
        elif a == "--only":
            only = v
        else:
            common_name = v
    else:
        positional.append(a)
    i += 1

phase, module, pkg, names = positional[0], positional[1], positional[2], positional[3:]
max_tokens = 12000
if names and names[-1].isdigit():
    max_tokens = int(names[-1])
    names = names[:-1]

common = open(f"tools/tasks/{phase}/{common_name}.txt", encoding="utf-8").read()
root = pathlib.Path(module) / "src"
rawdir = pathlib.Path("tools/tasks") / phase
for name in names:
    rawdir.mkdir(parents=True, exist_ok=True)
    raw = rawdir / f"{name}.raw.txt"
    if reuse:
        txt = raw.read_text(encoding="utf-8")
    else:
        spec = open(f"tools/tasks/{phase}/{name}.txt", encoding="utf-8").read()
        txt, u, stop, s = ask(common + "\n" + spec, max_tokens)
        raw.write_text(txt, encoding="utf-8", newline="\n")
    blocks = re.findall(r"```java\n(.*?)```", txt, re.S)
    if len(blocks) != blocks_wanted:
        print(f"{name} BAD OUTPUT {len(blocks)} java block(s), wanted {blocks_wanted} -> {raw}")
        continue
    if only == "main" or blocks_wanted == 1:
        jobs = [("main", blocks[0], "")]
    elif only == "test":
        jobs = [("test", blocks[0], "" if name.endswith("Test") else "Test")]
    else:
        jobs = [("main", blocks[0], ""), ("test", blocks[1], "Test")]
    for kind, body, suffix in jobs:
        p = root / kind / "java" / pkg / f"{name}{suffix}.java"
        p.parent.mkdir(parents=True, exist_ok=True)
        p.write_text(body, encoding="utf-8", newline="\n")
    print(f"{name} reused={reuse} wrote {len(jobs)} file(s) -> {raw}")