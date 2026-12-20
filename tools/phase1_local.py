import os
import re, sys, pathlib
sys.path.insert(0, "tools")
from ask import ask
common = open("tools/tasks/phase1/common.txt").read()
out = pathlib.Path("realtime/src"); log = []
for name in sys.argv[1:]:
    spec = open(f"tools/tasks/{os.environ.get('SPDCOOP_PHASE','phase1')}/{name}.txt").read()
    txt, u, stop, s = ask(common + "\n" + spec)
    blocks = re.findall(r"```java\n(.*?)```", txt, re.S)
    if len(blocks) != 2: print(name, "BAD OUTPUT", txt[:300]); continue
    (out / f"main/java/spdcoop/realtime/logic/{name}.java").write_text(blocks[0], newline="\n")
    (out / f"test/java/spdcoop/realtime/logic/{name}Test.java").write_text(blocks[1], newline="\n")
    print(name, f"{s:.0f}s out={u['output_tokens']}", flush=True)
