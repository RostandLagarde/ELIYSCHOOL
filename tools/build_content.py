#!/usr/bin/env python3
"""Compile ELIYSCHOOL curriculum .txt files (simple tag format) into curriculum.json.
Usage: build_content.py <content_dir> <out_json>"""
import json, sys, glob, os, random, hashlib

COLORS = {"math":0xFF3B82F6,"english":0xFFF43F5E,"science":0xFF10B981,"french":0xFF0EA5E9,
          "history":0xFFF59E0B,"ict":0xFF14B8A6,"geo":0xFF84CC16,"phys":0xFF6366F1,
          "chem":0xFFA855F7,"bio":0xFF22C55E,"econ":0xFFEAB308,"lit":0xFFEC4899,
          "rel":0xFFF97316,"civic":0xFFEF4444,"commerce":0xFF06B6D4}
LEVELS = ["CLASS_1","CLASS_2","CLASS_3","CLASS_4","CLASS_5","CLASS_6","FORM_1","FORM_2","FORM_3",
          "FORM_4","FORM_5","LOWER_SIXTH","UPPER_SIXTH"]
BLOCK = {"CONCEPT","EXAMPLE"}
LINE = {"OBJ","KEY","MEM","PQ","PO","PA","PE","T","O","A","S","TIP"}

def fail(f, n, msg): sys.exit(f"{f}:{n}: {msg}")

def parse(path):
    subjects, lessons, questions = [], [], []
    subj = cur = None; block = None; kind = None
    def close():
        nonlocal cur, block
        if cur is None: return
        if kind == "L":
            for k in ("concept","example"): cur[k] = "\n".join(cur[k]).strip()
        if kind == "L":
            for k in ("conceptBody","workedExample"): pass
            need = ["title","concept","example","keys","pq","po","pa"]
            for k in need:
                if not cur.get(k) and cur.get(k) != 0: fail(path, cur["line"], f"lesson '{cur.get('title')}' missing {k}")
            if not (0 <= cur["pa"] < len(cur["po"])): fail(path, cur["line"], "PA out of range")
            lessons.append(cur)
        else:
            for k in ("t","o","a","s"):
                if not cur.get(k) and cur.get(k) != 0: fail(path, cur["line"], f"question missing {k}")
            if not (0 <= cur["a"] < len(cur["o"])): fail(path, cur["line"], "A out of range")
            questions.append(cur)
        cur = None; block = None
    with open(path, encoding="utf-8") as fh:
        for n, raw in enumerate(fh, 1):
            line = raw.rstrip("\n")
            s = line.strip()
            if s.startswith("#") and not s.startswith("#="): 
                if block is None: continue
            if s.startswith("@SUBJECT"):
                close()
                p = [x.strip() for x in s[len("@SUBJECT"):].split("|")]
                if len(p) != 6: fail(path, n, "SUBJECT needs 6 fields")
                sid, lvl, name, icon, desc, focus = p
                if lvl not in LEVELS: fail(path, n, f"bad level {lvl}")
                if icon not in COLORS: fail(path, n, f"bad icon {icon}")
                subj = dict(id=sid, classLevel=lvl, name=name, iconKey=icon, colorHex=COLORS[icon],
                            description=desc, examFocus=focus, _n=0, _q=0)
                subjects.append(subj); continue
            if s.startswith("@LESSON"):
                close(); kind = "L"
                p = [x.strip() for x in s[len("@LESSON"):].split("|")]
                subj["_n"] += 1
                cur = dict(line=n, id=f"{subj['id']}_l{subj['_n']}", subjectId=subj["id"], orderIndex=subj["_n"],
                           title=p[0], minutes=int(p[1]) if len(p) > 1 else 20, objs=[], concept=[], example=[],
                           keys=[], mems=[], pq="", po=[], pa=None, pe="")
                continue
            if s.startswith("@Q"):
                close(); kind = "Q"
                p = [x.strip() for x in s[2:].split("|")]
                subj["_q"] += 1
                cur = dict(line=n, id=f"{subj['id']}_q{subj['_q']}", subjectId=subj["id"], classLevel=subj["classLevel"],
                           board=p[0], year=p[1] if len(p) > 1 else "Practice", diff=p[2] if len(p) > 2 else "Standard",
                           t="", o=[], a=None, s=[], tip="")
                continue
            tag, sep, rest = s.partition(":")
            if sep and tag in BLOCK and cur is not None:
                block = tag.lower(); 
                if rest.strip(): cur[block].append(rest.strip())
                continue
            if sep and tag in LINE and cur is not None:
                block = None; v = rest.strip()
                m = {"OBJ":"objs","KEY":"keys","MEM":"mems","S":"s"}
                if tag in m: cur[m[tag]].append(v)
                elif tag in ("PO","O"): cur["po" if tag=="PO" else "o"] = [x.strip() for x in v.split("|")]
                elif tag in ("PA","A"): cur["pa" if tag=="PA" else "a"] = int(v)
                elif tag == "PQ": cur["pq"] = v
                elif tag == "PE": cur["pe"] = v
                elif tag == "T": cur["t"] = v
                elif tag == "TIP": cur["tip"] = v
                continue
            if block and cur is not None:
                cur[block].append(line.rstrip()); continue
            if s: fail(path, n, f"unexpected line: {s[:60]}")
    close()
    return subjects, lessons, questions

def shuffle(opts, correct, key):
    """Deterministically shuffle answer options so the correct answer isn't always in the same place."""
    rng = random.Random(int(hashlib.sha1(key.encode()).hexdigest()[:8], 16))
    order = list(range(len(opts)))
    rng.shuffle(order)
    return [opts[i] for i in order], order.index(correct)

def main():
    src, out = sys.argv[1], sys.argv[2]
    S, L, Q = [], [], []
    for f in sorted(glob.glob(os.path.join(src, "*.txt"))):
        s, l, q = parse(f); S += s; L += l; Q += q
    for x in L: x["po"], x["pa"] = shuffle(x["po"], x["pa"], x["id"])
    for x in Q: x["o"], x["a"] = shuffle(x["o"], x["a"], x["id"])
    ids = [x["id"] for x in S]
    dup = {i for i in ids if ids.count(i) > 1}
    if dup: sys.exit(f"duplicate subjects {dup}")
    data = {
      "subjects": [{k: v for k, v in x.items() if not k.startswith("_")} for x in S],
      "lessons": [dict(id=x["id"], subjectId=x["subjectId"], orderIndex=x["orderIndex"], title=x["title"],
                  durationMinutes=x["minutes"], objectives="\n".join(x["objs"]), conceptBody=x["concept"],
                  workedExample=x["example"], keyTakeaways="\n".join(x["keys"]), mustMemorise="\n".join(x["mems"]),
                  practicePrompt=x["pq"], practiceOptions="|||".join(x["po"]), practiceCorrectIndex=x["pa"],
                  practiceExplanation=x["pe"], xpReward=35) for x in L],
      "questions": [dict(id=x["id"], subjectId=x["subjectId"], classLevel=x["classLevel"], examBoard=x["board"],
                    yearLabel=x["year"], questionText=x["t"], options="|||".join(x["o"]), correctIndex=x["a"],
                    stepByStepSolution="\n".join(x["s"]), examinerTip=x["tip"], difficulty=x["diff"]) for x in Q],
    }
    no_l = [s["id"] for s in S if not any(l["subjectId"] == s["id"] for l in L)]
    no_q = [s["id"] for s in S if not any(q["subjectId"] == s["id"] for q in Q)]
    with open(out, "w", encoding="utf-8") as fh: json.dump(data, fh, ensure_ascii=False, separators=(",", ":"))
    print(f"subjects={len(S)} lessons={len(L)} questions={len(Q)} -> {out}")
    if no_l: print("WARN no lessons:", no_l)
    if no_q: print("WARN no questions:", no_q)

if __name__ == "__main__": main()
