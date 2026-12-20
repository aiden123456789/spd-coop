"""Local-model task: list real-time timing values in the online version's enemy AI.
Every row must quote its source line; rows whose quote or number is not found are rejected.
usage: extract_timings.py <fork backend/app/engine dir> <out.json>"""
import json, re, sys, pathlib
from ask import ask

ROOT = pathlib.Path(sys.argv[1]); OUT = sys.argv[2]
PROMPT = """You extract timing values from Python game code that runs on a real-time clock (seconds).
Below are files with line numbers. List every NUMERIC LITERAL that is a duration, cooldown, delay, interval or wind-up, in seconds.
Skip damage, distances, hit points, probabilities, depths, and anything without a literal number on that line.
Output only a JSON array. Each object:
{"file": "name.py", "line": 12, "quote": "the exact source line, trimmed", "value": 1.5, "enemy": "who it belongs to", "meaning": "max 8 words"}
If a file has none, output nothing for it. Never invent a line.
"""
files = sorted((ROOT / "game").glob("ai_*.py"))
batches, cur, size = [], [], 0
for f in files:
    n = f.stat().st_size
    if cur and size + n > 32000: batches.append(cur); cur, size = [], 0
    cur.append(f); size += n
batches.append(cur)

def check(rows):
    good, bad = [], []
    for r in rows:
        try:
            lines = (ROOT / "game" / r["file"]).read_text(encoding="utf-8").splitlines()
            q = r["quote"].strip()
            hits = [i + 1 for i, l in enumerate(lines) if l.strip() == q]
            nums = [float(x) for x in re.findall(r"(?<![\w.])\d+(?:\.\d+)?", q)]
            assert hits, "quote not in file"; assert float(r["value"]) in nums, "value not in quote"
            r["line"] = min(hits, key=lambda h: abs(h - int(r["line"]))); good.append(r)
        except Exception as e: bad.append((r, str(e)))
    return good, bad

allrows, log = [], []
for b in batches:
    body = "".join(f"\n=== {f.name} ===\n" + "\n".join(f"{i+1}: {l}" for i, l in enumerate(f.read_text(encoding="utf-8").splitlines())) for f in b)
    prompt = PROMPT + body
    for attempt in (1, 2):
        txt, u, stop, s = ask(prompt)
        try: rows = json.loads(txt[txt.index("["):txt.rindex("]") + 1]); err = None
        except Exception as e: rows, err = [], str(e)
        good, bad = check(rows)
        print([f.name for f in b], f"try {attempt}: {len(good)} ok, {len(bad)} rejected, {s:.0f}s, in={u['input_tokens']}", err or "", [x[1] for x in bad][:3], flush=True)
        if not bad and not err: break
        prompt = PROMPT + body + "\nYour last answer had errors: " + (err or json.dumps([[x[0], x[1]] for x in bad][:10])) + "\nAnswer again in full."
    allrows += good
json.dump(allrows, open(OUT, "w", encoding="utf-8", newline="\n"), indent=1)
print("TOTAL", len(allrows))
