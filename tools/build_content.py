#!/usr/bin/env python3
"""Compile ELIYSCHOOL curriculum .txt files (simple tag format) into curriculum.json.
Usage: build_content.py <content_dir> <out_json>"""
import json, sys, glob, os, random, hashlib

COLORS = {"math":0xFF3B82F6,"english":0xFFF43F5E,"science":0xFF10B981,"french":0xFF0EA5E9,
          "history":0xFFF59E0B,"ict":0xFF14B8A6,"geo":0xFF84CC16,"phys":0xFF6366F1,
          "chem":0xFFA855F7,"bio":0xFF22C55E,"econ":0xFFEAB308,"lit":0xFFEC4899,
          "rel":0xFFF97316,"civic":0xFFEF4444,"commerce":0xFF06B6D4,
          "voc":0xFFB45309,"art":0xFFD946EF,"sport":0xFF16A34A,"culture":0xFF7C3AED}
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


# ---------------------------------------------------------------------------
# Primary (Class 1-6) content keyed to the MINEDUB scheme in content/primary/curriculum_cm.csv.
# One file per class and subject: content/primary/CL1/MTH.txt, blocks:
#   @W <week>          C: concept          E: example (" / " = new line)
#   M: point to memorise (repeat)          X: exercise question >> answer (repeat)
#   Q: quiz question | correct | wrong | wrong | wrong
# Evaluation weeks are generated from the term's lessons.
# ---------------------------------------------------------------------------
import csv
PRIMARY_SUBJ = {"ENG":("eng","english"),"MTH":("math","math"),"SCT":("sci","science"),"FRA":("fr","french"),
                "SST":("soc","history"),"VOC":("voc","voc"),"ART":("art","art"),"PES":("pes","sport"),
                "NLC":("nlc","culture"),"ICT":("ict","ict")}
SUBJ_ORDER = ["ENG","MTH","SCT","FRA","SST","ICT","VOC","ART","PES","NLC"]
FOCUS = {1:"Primary Foundation",2:"Primary Foundation",3:"Primary Intermediate",4:"Primary Intermediate",5:"Pre-FSLC",6:"FSLC Exam Year"}

def parse_primary(path):
    out = {}; cur = None
    with open(path, encoding="utf-8") as fh:
        for n, raw in enumerate(fh, 1):
            s = raw.strip()
            if not s or s.startswith("#"): continue
            if s.startswith("@W"):
                w = int(s[2:].strip())
                if w in out: fail(path, n, f"week {w} twice")
                cur = out[w] = dict(line=n, c=[], e=[], m=[], x=[], q=None); continue
            tag, sep, rest = s.partition(":")
            rest = rest.strip()
            if cur is None or not sep or tag not in ("C","E","M","X","Q"): fail(path, n, f"unexpected line: {s[:60]}")
            if tag == "C": cur["c"].append(rest)
            elif tag == "E": cur["e"].append(rest.replace(" / ", "\n"))
            elif tag == "M": cur["m"].append(rest)
            elif tag == "X":
                if ">>" not in rest: fail(path, n, "X needs 'question >> answer'")
                if "|||" in rest: fail(path, n, "X must not contain '|||'")
                q, a = rest.split(">>", 1); cur["x"].append((q.strip(), a.strip()))
            elif tag == "Q":
                parts = [x.strip() for x in rest.split("|")]
                if any(not x for x in parts): fail(path, n, "Q has an empty part (a stray '|'?)")
                if len(parts) < 3: fail(path, n, "Q needs question | correct | wrong ...")
                cur["q"] = parts
    for w, b in out.items():
        for k in ("c","e","m","x","q"):
            if not b[k]: fail(path, b["line"], f"week {w} missing {k.upper()}")
    return out

SEC_LEVELS = {"F1":("FORM_1","f1"),"F2":("FORM_2","f2"),"F3":("FORM_3","f3"),"F4":("FORM_4","f4"),"F5":("FORM_5","f5"),
              "LS":("LOWER_SIXTH","l6"),"US":("UPPER_SIXTH","u6")}
SEC_SUBJ = {"ENG":"english","FRE":"french","MTH":"math","FMA":"math","PMM":"math","PMS":"math","BIO":"bio","CHE":"chem",
            "PHY":"phys","CSC":"ict","GEO":"geo","HIS":"history","LIT":"lit","CIT":"civic","REL":"rel","ECO":"econ"}
SEC_FOCUS = {"F1":"Secondary Foundation","F2":"Secondary Intermediate","F3":"Pre-O-Level","F4":"GCE O Level","F5":"GCE O Level Exam Year",
             "LS":"GCE A Level","US":"GCE A Level Exam Year"}
SEC_BOARD = {"F4":"GCE_O_LEVEL","F5":"GCE_O_LEVEL","LS":"GCE_A_LEVEL","US":"GCE_A_LEVEL"}

def build_scheme(csvp, root, levels):
    """levels: list of (level_code, classLevel, sid_prefix, subj_order or None, subj_info(code)->(short, icon), focus, board, diff)"""
    if not os.path.exists(csvp): return [], [], [], set()
    rows = list(csv.DictReader(open(csvp, encoding="utf-8")))
    S, L, Q, done = [], [], [], set()
    for code, cl, pre, order, sinfo, focus, board, diff in levels:
        d = os.path.join(root, code)
        if not os.path.isdir(d): continue
        done.add(cl)
        lrows = [r for r in rows if r["level_code"] == code]
        subj_codes = order or list(dict.fromkeys(r["subject_code"] for r in lrows))
        for sc in subj_codes:
            f = os.path.join(d, f"{sc}.txt")
            if not os.path.exists(f): sys.exit(f"missing {f}")
            body = parse_primary(f)
            sr = sorted([r for r in lrows if r["subject_code"] == sc], key=lambda r: int(r["week"]))
            short, icon = sinfo(sc); sid = f"{pre}_{short}"
            units = []
            for r in sr:
                if r["lesson_type"] == "Teaching" and r["unit_title"] not in units: units.append(r["unit_title"])
            S.append(dict(id=sid, classLevel=cl, name=sr[0]["subject_name"], iconKey=icon, colorHex=COLORS[icon],
                          description="; ".join(u.split(":")[0] for u in units), examFocus=focus))
            term_lessons, written = {}, set()
            for r in sr:
                w = int(r["week"]); lid = f"{sid}_w{w:02d}"
                info = [f"Term: {r['term']} · Week {w}", f"Unit: {r['unit_title']}", f"Strand: {r['strand']}",
                        f"Key words: {r['vocabulary']}", f"Assessment: {r['assessment']}"]
                ob = " " + r["objective"].rstrip(".") + " "
                for a, b in ((" themselves ", " myself "), (" their ", " my "), (" they ", " I "), (" them ", " them ")):
                    ob = ob.replace(a, b)
                objs = [f"I can {ob.strip()}."]
                if r["lesson_type"] in ("Teaching", "GCE Preparation"):
                    b = body.get(w)
                    if b is None: sys.exit(f"{f}: no content for week {w} ({r['lesson_title']})")
                    written.add(w)
                    q = b["q"]
                    les = dict(id=lid, subjectId=sid, orderIndex=w, title=r["lesson_title"], minutes=int(r["minutes_per_period"] or 40),
                               objs=objs, concept="\n".join(b["c"]), example="\n".join(b["e"]), keys=info, mems=b["m"],
                               ex=b["x"], pq=q[0], po=q[1:], pa=0, pe=f"The correct answer is: {q[1]}.")
                    term_lessons.setdefault(r["term"], []).append(les)
                    Q.append(dict(id=f"{sid}_q{w:02d}", lid=lid, subjectId=sid, classLevel=cl,
                                  board=board, year=f"{r['term']} · Wk {w}", diff=diff,
                                  t=q[0], o=q[1:], a=0, s=[f"Lesson: {r['lesson_title']}.", f"Answer: {q[1]}."], tip=b["m"][0]))
                else:
                    tl = term_lessons.get(r["term"], []) if r["lesson_type"] == "Evaluation" else [x for v in term_lessons.values() for x in v]
                    if not tl: sys.exit(f"{f}: {r['lesson_type']} week {w} has no lessons before it")
                    pick = tl if len(tl) <= 12 else tl[::max(1, len(tl) // 12)][:12]
                    first = pick[0]
                    les = dict(id=lid, subjectId=sid, orderIndex=w, title=r["lesson_title"], minutes=int(r["minutes_per_period"] or 40),
                               objs=objs, concept=("Revise every lesson of this term." if r["lesson_type"] == "Evaluation" else "Revise every lesson of the year.") + " Read the points to memorise aloud, then do the exercise without looking at your notes.\nLessons covered: " + ", ".join(x["title"] for x in tl) + ".",
                               example="\n".join(f"Week {x['orderIndex']} – {x['title']}: {x['mems'][0]}" for x in pick[:4]),
                               keys=info, mems=[x["mems"][0] for x in pick], ex=[x["ex"][0] for x in pick],
                               pq=first["pq"], po=list(first["po"]), pa=0, pe=first["pe"])
                L.append(les)
            extra = set(body) - written
            if extra: sys.exit(f"{f}: content for unknown weeks {sorted(extra)}")
    return S, L, Q, done

def build_primary(src):
    lv = [(f"CL{n}", f"CLASS_{n}", f"c{n}", SUBJ_ORDER, lambda sc: PRIMARY_SUBJ[sc], FOCUS[n],
           "FSLC" if n == 6 else "CLASS_QUIZ", "Easy" if n <= 2 else "Standard") for n in range(1, 7)]
    return build_scheme(os.path.join(src, "primary", "curriculum_cm.csv"), os.path.join(src, "primary"), lv)

def build_secondary(src):
    lv = [(c, cl, pre, None, lambda sc: (sc.lower(), SEC_SUBJ[sc]), SEC_FOCUS[c], SEC_BOARD.get(c, "CLASS_QUIZ"),
           "Hard" if c in ("LS", "US") else "Standard") for c, (cl, pre) in SEC_LEVELS.items()]
    return build_scheme(os.path.join(src, "secondary", "curriculum_secondary.csv"), os.path.join(src, "secondary"), lv)

def shuffle(opts, correct, key):
    """Deterministically shuffle answer options so the correct answer isn't always in the same place."""
    rng = random.Random(int(hashlib.sha1(key.encode()).hexdigest()[:8], 16))
    order = list(range(len(opts)))
    rng.shuffle(order)
    return [opts[i] for i in order], order.index(correct)

def main():
    # build_content.py <content dir> <full json for the server> [<index json for the app>]
    src, out = sys.argv[1], sys.argv[2]
    out_index = sys.argv[3] if len(sys.argv) > 3 else None
    S, L, Q, plevels = build_primary(src)
    s2, l2, q2, slevels = build_secondary(src)
    S += s2; L += l2; Q += q2; plevels |= slevels
    for f in sorted(glob.glob(os.path.join(src, "*.txt"))):
        s, l, q = parse(f)
        if s and all(x["classLevel"] in plevels for x in s): continue  # replaced by content/primary
        S += s; L += l; Q += q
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
                  exercise="\n".join(f"{a}|||{b}" for a, b in x.get("ex", [])),
                  practicePrompt=x["pq"], practiceOptions="|||".join(x["po"]), practiceCorrectIndex=x["pa"],
                  practiceExplanation=x["pe"], xpReward=35) for x in L],
      "questions": [dict(id=x["id"], subjectId=x["subjectId"], lessonId=x.get("lid"), classLevel=x["classLevel"], examBoard=x["board"],
                    yearLabel=x["year"], questionText=x["t"], options="|||".join(x["o"]), correctIndex=x["a"],
                    stepByStepSolution="\n".join(x["s"]), examinerTip=x["tip"], difficulty=x["diff"]) for x in Q],
    }
    for l in data["lessons"]:
        opts = [o for o in l["practiceOptions"].split("|||") if o.strip()]
        if len(opts) < 2 or not 0 <= l["practiceCorrectIndex"] < len(opts): sys.exit(f"bad practice question in {l['id']}")
        l["hash"] = hashlib.sha1(json.dumps(l, ensure_ascii=False, sort_keys=True).encode("utf-8")).hexdigest()
    for q in data["questions"]:
        opts = [o for o in q["options"].split("|||") if o.strip()]
        if len(opts) < 2 or not 0 <= q["correctIndex"] < len(opts): sys.exit(f"bad answer index in {q['id']}")
    if out_index:
        index = {"subjects": data["subjects"],
                 "lessons": [{k: l[k] for k in ("id", "subjectId", "orderIndex", "title", "durationMinutes", "hash")} for l in data["lessons"]]}
        with open(out_index, "w", encoding="utf-8") as fh: json.dump(index, fh, ensure_ascii=False, separators=(",", ":"))
    no_l = [s["id"] for s in S if not any(l["subjectId"] == s["id"] for l in L)]
    no_q = [s["id"] for s in S if not any(q["subjectId"] == s["id"] for q in Q)]
    os.makedirs(os.path.dirname(out) or ".", exist_ok=True)
    with open(out, "w", encoding="utf-8") as fh: json.dump(data, fh, ensure_ascii=False, separators=(",", ":"))
    print(f"subjects={len(S)} lessons={len(L)} questions={len(Q)} -> {out}")
    if no_l: print("WARN no lessons:", no_l)
    if no_q: print("WARN no questions:", no_q)

if __name__ == "__main__": main()
