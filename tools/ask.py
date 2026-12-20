"""Send one bounded task to the local model. usage: ask.py PROMPT_FILE OUT_FILE [max_tokens]"""
import json,sys,time,urllib.request,os
def ask(prompt,max_tokens=12000):
    body={"model":"qwen4-35b-a3b","max_tokens":max_tokens,"temperature":0.2,"messages":[{"role":"user","content":prompt}]}
    r=urllib.request.Request("http://127.0.0.1:3647/v1/messages",json.dumps(body).encode(),{"content-type":"application/json","anthropic-version":"2023-06-01","x-api-key":os.environ.get("LOCAL_KEY","local")})
    t=time.time(); d=json.load(urllib.request.urlopen(r,timeout=540))
    return "".join(b.get("text","") for b in d["content"] if b["type"]=="text"),d["usage"],d.get("stop_reason"),time.time()-t
if __name__=="__main__":
    txt,u,stop,s=ask(open(sys.argv[1],encoding="utf-8").read(),int(sys.argv[3]) if len(sys.argv)>3 else 12000)
    open(sys.argv[2],"w",encoding="utf-8").write(txt); print(f"{s:.0f}s in={u.get('input_tokens')} out={u.get('output_tokens')} stop={stop}")
