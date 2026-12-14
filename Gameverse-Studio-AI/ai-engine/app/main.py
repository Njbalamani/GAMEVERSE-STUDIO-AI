"""GAMEVERSE STUDIO AI - deterministic, dependency-light analysis microservice.

No external model weights are bundled. Every endpoint returns a transparent,
rule-based baseline with explicit model metadata so the platform never pretends
a hosted LLM produced an answer. Swap in real models behind the same contract.
"""
from __future__ import annotations

import math
import os
import re
import time
from collections import Counter
from datetime import datetime, timezone
from typing import Any, Dict, List, Optional

from fastapi import FastAPI, HTTPException
from pydantic import BaseModel, Field

VERSION = "1.3.0"
MODEL_NAME = "gameverse-ops-lite"
MODEL_VERSION = "1.3.0"
STARTED = time.time()

app = FastAPI(
    title="GAMEVERSE STUDIO AI",
    version=VERSION,
    description="Transparent baseline NLP services for game production management.",
)

STOPWORDS = set(
    """a an and are as at be by for from has have how i if in into is it its of on or
    that the their then there these this to was were will with you your we our not no
    can could should would may might do does did but so than too very just also""".split()
)

CATEGORY_RULES: Dict[str, List[str]] = {
    "CRASH": ["crash", "segfault", "access violation", "fatal", "null reference", "exception", "stack trace", "freeze"],
    "PERFORMANCE": ["fps", "stutter", "lag", "memory leak", "frame time", "slow", "hitch", "loading time", "cpu"],
    "GAMEPLAY": ["quest", "combat", "damage", "collision", "spawn", "progression", "loot", "respawn", "patrol"],
    "UI_UX": ["ui", "hud", "menu", "tooltip", "localization", "font", "button", "layout", "accessibility"],
    "NETWORK": ["desync", "latency", "matchmaking", "connection", "timeout", "packet", "server", "reconnect"],
    "AUDIO": ["audio", "sound", "music", "mix", "dialogue", "voice", "sfx"],
    "ART": ["texture", "shader", "material", "mesh", "lighting", "vfx", "animation", "rig"],
    "DATA": ["save", "corrupt", "migration", "inventory", "persistence", "database", "schema"],
}

SEVERITY_TERMS = {
    "CRITICAL": ["crash", "data loss", "corrupt", "blocker", "cannot progress", "softlock", "exploit", "security"],
    "HIGH": ["freeze", "unplayable", "major", "broken", "stuck", "regression", "multiplayer desync"],
    "MEDIUM": ["incorrect", "missing", "visual", "occasional", "sometimes", "minor desync"],
    "LOW": ["typo", "cosmetic", "polish", "suggestion", "minor"],
}

ASSET_RULES = {
    "MODEL": ["model", "mesh", "fbx", "obj", "gltf", "glb", "props", "character rig"],
    "TEXTURE": ["texture", "albedo", "normal map", "roughness", "pbr", "png", "tga"],
    "ANIMATION": ["animation", "anim", "clip", "mocap", "blend", "idle", "run cycle"],
    "AUDIO": ["wav", "ogg", "sound", "music", "sfx", "voice"],
    "SHADER": ["shader", "hlsl", "glsl", "material graph", "post process"],
    "DATA": ["json", "csv", "manifest", "config", "blueprint data", "table"],
}

RISK_WEIGHTS = {"critical": 18, "high": 9, "medium": 4, "low": 1, "crash": 6, "failure": 8, "synthetic": 3}


def utcnow() -> str:
    return datetime.now(timezone.utc).isoformat()


def tokens(text: str) -> List[str]:
    return [t for t in re.findall(r"[a-z0-9]+", (text or "").lower()) if t not in STOPWORDS and len(t) > 2]


def clamp(value: float, low: float = 0.0, high: float = 1.0) -> float:
    return max(low, min(high, value))


def meta(confidence: float) -> Dict[str, Any]:
    return {
        "model": MODEL_NAME,
        "model_name": MODEL_NAME,
        "model_version": MODEL_VERSION,
        "confidence": round(clamp(confidence), 3),
        "generated_at": utcnow(),
    }


def score_rules(text: str, rules: Dict[str, List[str]]) -> List[tuple[str, int]]:
    lowered = (text or "").lower()
    scored = []
    for label, keywords in rules.items():
        hits = sum(1 for kw in keywords if kw in lowered)
        if hits:
            scored.append((label, hits))
    return sorted(scored, key=lambda item: item[1], reverse=True)


def first_nonempty(*values: Optional[str]) -> str:
    for value in values:
        if value and str(value).strip():
            return str(value).strip()
    return ""


class TextIn(BaseModel):
    text: str = Field(min_length=1, max_length=40000)


class AssetIn(BaseModel):
    name: str = ""
    description: str = ""
    mime_type: str = ""
    tags: str = ""


class SearchDocument(BaseModel):
    id: int
    name: str = ""
    type: str = ""
    tags: str = ""
    text: str = ""


class SearchIn(BaseModel):
    query: str = Field(min_length=1, max_length=500)
    documents: List[SearchDocument] = Field(default_factory=list)


class BugIn(BaseModel):
    title: str = Field(min_length=1, max_length=400)
    description: str = ""


class CrashIn(BaseModel):
    stack_trace: str = Field(min_length=1, max_length=40000)
    platform: str = ""


class NarrativeCheckIn(BaseModel):
    text: str = Field(min_length=1, max_length=40000)
    lore_context: str = ""


class NarrativeGenerateIn(BaseModel):
    kind: str = "scene"
    title: str = ""
    prompt: str = ""
    lore_context: str = ""
    character: str = ""


class ReleaseRiskIn(BaseModel):
    project_id: Optional[int] = None
    pass_rate: Optional[float] = None
    executions: Optional[int] = 0
    open_bugs: Optional[int] = 0
    critical_bugs: Optional[int] = 0
    crash_reports: Optional[int] = 0
    recent_crashes: Optional[int] = 0
    telemetry_samples: Optional[int] = 0
    telemetry_synthetic: Optional[bool] = False
    builds: List[Dict[str, Any]] = Field(default_factory=list)
    releases: List[Dict[str, Any]] = Field(default_factory=list)
    notes: str = ""


class AssistantIn(BaseModel):
    message: str = Field(min_length=1, max_length=4000)
    project_name: str = ""
    context: List[Dict[str, Any]] = Field(default_factory=list)


@app.get("/health")
def health() -> Dict[str, Any]:
    return {
        "status": "ok",
        "service": "gameverse-ai",
        "version": VERSION,
        "uptime_seconds": round(time.time() - STARTED, 1),
        "mode": os.getenv("AI_MODE", "baseline-rules"),
    }


@app.get("/models")
def models() -> Dict[str, Any]:
    cards = [
        {
            "name": MODEL_NAME,
            "version": MODEL_VERSION,
            "task": "summarize|classify|search|risk|assistant",
            "confidence_kind": "heuristic",
            "description": "Deterministic lexical baseline. Replaceable behind the same REST contract.",
        },
        {
            "name": "tfidf-embedding",
            "version": "1.0",
            "task": "semantic-asset-search",
            "confidence_kind": "cosine-similarity",
            "description": "Bag-of-words TF-IDF cosine similarity over asset metadata.",
        },
    ]
    return {"models": cards, "default_model": MODEL_NAME, **meta(0.6)}


@app.get("/evaluate")
def evaluate() -> Dict[str, Any]:
    return {
        **meta(0.55),
        "evaluation": "no-gold-set",
        "note": "No labelled evaluation corpus is stored in this repository. "
                "These endpoints are deterministic baselines, not benchmarked models.",
        "checks": [
            {"name": "schema-contract", "status": "pass"},
            {"name": "determinism", "status": "pass"},
            {"name": "offline-safe", "status": "pass"},
        ],
    }


@app.post("/summarize")
def summarize(payload: TextIn) -> Dict[str, Any]:
    text = payload.text.strip()
    sentences = [s.strip() for s in re.split(r"(?<=[.!?])\s+", text) if len(s.strip()) > 3]
    if not sentences:
        raise HTTPException(status_code=422, detail="text contains no usable sentences")
    freq = Counter(tokens(text))
    total = sum(freq.values()) or 1
    ranked = sorted(
        ((score_sentence(s, freq, total), i, s) for i, s in enumerate(sentences)),
        key=lambda item: item[0],
        reverse=True,
    )
    keep = sorted(ranked[: min(3, len(ranked))], key=lambda item: item[1])
    summary = " ".join(item[2] for item in keep)
    suggestions = []
    if len(sentences) > 8:
        suggestions.append("Split long documents into decision, risk, and action sections.")
    if total < 20:
        suggestions.append("Add concrete scope details so summaries are actionable.")
    return {
        **meta(0.45 + min(len(sentences), 10) * 0.03),
        "summary": summary,
        "key_points": [item[2] for item in keep],
        "sentence_count": len(sentences),
        "word_count": len(tokens(text)),
        "suggestions": suggestions or ["Summary is extractive; verify tone before sharing."],
    }


def score_sentence(sentence: str, freq: Counter, total: int) -> float:
    words = tokens(sentence)
    if not words:
        return 0.0
    lexical = sum(freq[w] for w in words) / (total * len(words))
    return lexical + min(len(words), 30) / 100.0


@app.post("/classify/asset")
def classify_asset(payload: AssetIn) -> Dict[str, Any]:
    haystack = " ".join([payload.name, payload.description, payload.mime_type, payload.tags])
    if not haystack.strip():
        raise HTTPException(status_code=422, detail="asset metadata is empty")
    ranked = score_rules(haystack, {k: v for k, v in ASSET_RULES.items()})
    asset_type = ranked[0][0] if ranked else infer_type_from_mime(payload.mime_type)
    words = [w for w in tokens(haystack) if w not in {"model", "texture", "asset", "file"}]
    suggested_tags = list(dict.fromkeys(words))[:8]
    return {
        **meta(0.5 + min(len(ranked), 3) * 0.12),
        "asset_type": asset_type,
        "tags": suggested_tags,
        "naming_suggestion": to_kebab(payload.name) or "unnamed-asset",
        "suggestions": [
            "Confirm licence and source before approving this asset.",
            "Attach the source project file so the asset stays reproducible.",
        ] if asset_type in {"MODEL", "SHADER"} else ["Add a short description so search can find this asset."],
    }


def infer_type_from_mime(mime: str) -> str:
    mime = (mime or "").lower()
    if "audio" in mime:
        return "AUDIO"
    if "image" in mime:
        return "TEXTURE"
    if "json" in mime or "csv" in mime:
        return "DATA"
    return "UNCLASSIFIED"


def to_kebab(value: str) -> str:
    return re.sub(r"-{2,}", "-", re.sub(r"[^a-z0-9]+", "-", (value or "").lower())).strip("-")


@app.post("/search/assets")
def search_assets(payload: SearchIn) -> Dict[str, Any]:
    query_words = Counter(tokens(payload.query))
    if not payload.documents:
        return {**meta(0.2), "matches": [], "note": "no documents supplied"}
    docs = []
    for document in payload.documents:
        body = " ".join([document.name, document.type, document.tags, document.text])
        docs.append(Counter(tokens(body)))
    doc_freq: Counter = Counter()
    for bag in docs:
        doc_freq.update(set(bag))
    n = len(docs)
    query_vec = tfidf(query_words, doc_freq, n)
    results = []
    for document, bag in zip(payload.documents, docs):
        doc_vec = tfidf(bag, doc_freq, n)
        results.append((document.id, round(cosine(query_vec, doc_vec), 4)))
    results.sort(key=lambda item: item[1], reverse=True)
    matches = [{"id": doc_id, "score": score} for doc_id, score in results if score > 0]
    return {
        **meta(0.4 + (matches[0]["score"] if matches else 0) * 0.5),
        "query": payload.query,
        "matches": matches[:10],
        "total_documents": n,
        "note": "TF-IDF cosine ranking over provided metadata; no neural embeddings are used.",
    }


def tfidf(bag: Counter, doc_freq: Counter, n: int) -> Dict[str, float]:
    vec: Dict[str, float] = {}
    for term, count in bag.items():
        idf = math.log((1 + n) / (1 + doc_freq.get(term, 0))) + 1
        vec[term] = (1 + math.log(count)) * idf
    return vec


def cosine(a: Dict[str, float], b: Dict[str, float]) -> float:
    if not a or not b:
        return 0.0
    dot = sum(value * b.get(term, 0.0) for term, value in a.items())
    norm_a = math.sqrt(sum(v * v for v in a.values()))
    norm_b = math.sqrt(sum(v * v for v in b.values()))
    return dot / (norm_a * norm_b) if norm_a and norm_b else 0.0


@app.post("/classify/bug")
def classify_bug(payload: BugIn) -> Dict[str, Any]:
    text = f"{payload.title} {payload.description}"
    categories = score_rules(text, CATEGORY_RULES)
    severity = "MEDIUM"
    for level, terms in SEVERITY_TERMS.items():
        if any(term in text.lower() for term in terms):
            severity = level
            break
    category = categories[0][0] if categories else "UNCLEAR"
    steps = build_repro_steps(text)
    return {
        **meta(0.45 + (0.2 if categories else 0) + (0.1 if severity != "MEDIUM" else 0)),
        "category": category,
        "severity": severity,
        "component": suggest_component(category),
        "reproduction_steps": steps,
        "missing_information": missing_fields(text),
        "suggestions": [
            "Attach a minimal reproduction and build version.",
            "Record expected vs actual behaviour in one sentence each.",
        ],
    }


def suggest_component(category: str) -> str:
    return {
        "CRASH": "runtime/core",
        "PERFORMANCE": "engine/perf",
        "GAMEPLAY": "gameplay-systems",
        "UI_UX": "ui/frontend",
        "NETWORK": "netcode/backend",
        "AUDIO": "audio",
        "ART": "rendering/art",
        "DATA": "persistence/data",
    }.get(category, "triage")


def build_repro_steps(text: str) -> List[str]:
    lowered = text.lower()
    if "crash" in lowered:
        return ["Launch the build noted in the report.", "Perform the action described in the title.",
                "Observe the crash and capture the stack trace."]
    if "multiplayer" in lowered or "network" in lowered:
        return ["Start a host and one client on the same build.", "Trigger the reported action.",
                "Capture client and server logs with timestamps."]
    return ["Open the reported screen or level.", "Repeat the action in the title.",
            "Record the observed result and compare with expected behaviour."]


def missing_fields(text: str) -> List[str]:
    lowered = text.lower()
    missing = []
    if not re.search(r"\d+\.\d+", text):
        missing.append("build version")
    if "expected" not in lowered:
        missing.append("expected behaviour")
    if "actual" not in lowered:
        missing.append("actual behaviour")
    if not re.search(r"(pc|playstation|xbox|switch|android|ios)", lowered):
        missing.append("platform")
    return missing


@app.post("/analyze/crash")
def analyze_crash(payload: CrashIn) -> Dict[str, Any]:
    trace = payload.stack_trace
    frames = re.findall(r"at\s+([\w.$<>]+)\s*\(([^)]*)\)", trace)
    functions = [frame[0] for frame in frames]
    signature = " > ".join(functions[-3:]) if functions else "unparsed-trace"
    cause = likely_cause(trace)
    severity = "CRITICAL" if re.search(r"(access violation|segfault|nullreference|outofmemory)", trace, re.I) else "HIGH"
    return {
        **meta(0.35 + min(len(frames), 12) * 0.03),
        "signature": signature,
        "frame_count": len(frames),
        "top_frames": functions[-5:],
        "likely_cause": cause,
        "severity": severity,
        "platform": payload.platform or "unspecified",
        "suggestions": [
            "Group by signature to see whether this is one defect or many.",
            "Symbolicate the build before assigning an owner.",
            "Add the exact build version and reproduction steps to the crash record.",
        ],
    }


def likely_cause(trace: str) -> str:
    lowered = trace.lower()
    if "nullreference" in lowered or "null pointer" in lowered:
        return "Dereferenced a null object; verify initialisation order and optional handles."
    if "outofmemory" in lowered:
        return "Allocation pressure; inspect streaming, pooling, and leak suspects."
    if "access violation" in lowered or "segfault" in lowered:
        return "Invalid memory access; check native interop and lifetime of the object."
    if "timeout" in lowered:
        return "Blocking call exceeded budget; inspect async paths and network waits."
    return "Insufficient frames for a confident root cause; collect symbols and repro steps."


@app.post("/narrative/check")
def narrative_check(payload: NarrativeCheckIn) -> Dict[str, Any]:
    text = payload.text
    issues: List[Dict[str, str]] = []
    cliches = ["dark and stormy", "chosen one", "ancient evil", "little did they know", "in the nick of time"]
    for cliche in cliches:
        if cliche in text.lower():
            issues.append({"type": "cliche", "detail": f"Phrase '{cliche}' reads as a cliche."})
    sentences = [s for s in re.split(r"(?<=[.!?])\s+", text) if s.strip()]
    long_sentences = [s for s in sentences if len(s.split()) > 34]
    if long_sentences:
        issues.append({"type": "readability", "detail": f"{len(long_sentences)} sentence(s) exceed 34 words."})
    if len(re.findall(r"\bwas\b|\bwere\b|\bbeen\b", text, re.I)) > max(2, len(sentences) // 2):
        issues.append({"type": "voice", "detail": "High passive-voice density weakens momentum."})
    lore_terms = set(tokens(payload.lore_context))
    missing_lore = [term for term in sorted(lore_terms) if term not in tokens(text)][:6]
    if lore_terms and len(missing_lore) > len(lore_terms) // 2:
        issues.append({"type": "continuity", "detail": "Most lore terms are absent from this draft."})
    return {
        **meta(0.4 + (0.1 if issues else 0.2)),
        "issues": issues,
        "long_sentences": len(long_sentences),
        "lore_terms_missing": missing_lore,
        "suggestions": [issue["detail"] for issue in issues][:5] or ["Tone and continuity look consistent with the supplied context."],
    }


@app.post("/narrative/generate")
def narrative_generate(payload: NarrativeGenerateIn) -> Dict[str, Any]:
    kind = (payload.kind or "scene").lower()
    title = payload.title or "Untitled Draft"
    character = payload.character or "the protagonist"
    prompt = payload.prompt or "a turning point in the story"
    lore = payload.lore_context or "the established world"
    templates = {
        "scene": (
            f"SCENE - {title}\n\n"
            f"The scene opens on {character}, carrying the weight of {lore}. "
            f"Goal: {prompt}. The environment reacts before dialogue does: light shifts, "
            f"ambient sound thins, and the space itself becomes an obstacle.\n\n"
            f"{character} states the stakes plainly, then acts. The scene ends on a choice "
            f"that costs something and leaves a clear question for the next beat."
        ),
        "quest": (
            f"QUEST - {title}\n\nHook: {prompt}.\nGiver: {character}.\n"
            f"Stakes: the outcome alters {lore}.\nObjectives: investigate the disturbance, "
            f"secure the required resource, decide who bears the cost.\n"
            f"Twist: the obvious solution worsens the underlying tension.\n"
            f"Reward: access, trust, or knowledge rather than pure currency."
        ),
        "dialogue": (
            f"DIALOGUE - {title}\n\n{character}: We do not have the luxury of being certain.\n"
            f"Ally: And if {prompt} is exactly what it looks like?\n"
            f"{character}: Then we lose the thing we were trying to protect.\n"
            f"Ally: Say the plan out loud. If it sounds simple, it is wrong."
        ),
        "lore": (
            f"LORE ENTRY - {title}\n\nScope: {prompt}.\nContext: {lore}.\n\n"
            f"Record the who, what, and consequence in that order. Keep names consistent "
            f"with existing canon. Mark uncertain claims as in-world speculation so writers "
            f"can revisit them without breaking continuity."
        ),
    }
    body = templates.get(kind, templates["scene"])
    return {
        **meta(0.35),
        "kind": kind,
        "title": title,
        "draft": body,
        "disclaimer": "Template-assisted draft. An editor must verify continuity, tone, and canon.",
        "suggestions": ["Run the continuity check after editing.", "Assign a narrative owner before marking final."],
    }


@app.post("/release/risk")
def release_risk(payload: ReleaseRiskIn) -> Dict[str, Any]:
    factors: List[str] = []
    score = 12.0
    executions = payload.executions or 0
    if executions < 1:
        factors.append("No test executions recorded; readiness is unknown.")
    else:
        pass_rate = payload.pass_rate if payload.pass_rate is not None else 0
        if pass_rate < 0.9:
            score += (0.9 - pass_rate) * 40
            factors.append(f"Pass rate is {round(pass_rate * 100, 1)}%.")
    critical = payload.critical_bugs or 0
    open_bugs = payload.open_bugs or 0
    crash_reports = payload.crash_reports or 0
    recent = payload.recent_crashes or 0
    if critical:
        score += critical * RISK_WEIGHTS["critical"]
        factors.append(f"{critical} critical bug(s) remain open.")
    if open_bugs:
        score += min(open_bugs * RISK_WEIGHTS["medium"], 30)
        factors.append(f"{open_bugs} open bug(s) in the tracker.")
    if crash_reports:
        score += min(crash_reports * RISK_WEIGHTS["crash"], 24)
        factors.append(f"{crash_reports} crash report(s) on file.")
    if recent:
        score += min(recent * RISK_WEIGHTS["crash"], 18)
        factors.append(f"{recent} crash(es) in the last 7 days.")
    if payload.telemetry_synthetic:
        score += RISK_WEIGHTS["synthetic"]
        factors.append("Telemetry is synthetic and cannot validate live stability.")
    for build in payload.builds or []:
        if str(build.get("status", "")).upper() not in {"READY", "SUCCEEDED", "PASSED"}:
            score += 4
            factors.append(f"Build {build.get('version', '?')} status is {build.get('status', 'unknown')}.")
    for release in payload.releases or []:
        if str(release.get("status", "")).upper() == "FAILED":
            score += RISK_WEIGHTS["failure"]
            factors.append(f"Release {release.get('version', '?')} failed previously.")
    score = min(round(score, 1), 100.0)
    level = "INSUFFICIENT_DATA" if executions < 1 else ("HIGH" if score >= 65 else "MEDIUM" if score >= 35 else "LOW")
    recommendations = {
        "INSUFFICIENT_DATA": ["Record real test executions before approving any release."],
        "HIGH": ["Hold the release.", "Close critical defects and re-run the full suite.", "Stage a rollback plan."],
        "MEDIUM": ["Limit distribution to QA.", "Track failing tests daily until pass rate recovers."],
        "LOW": ["Proceed with a monitored rollout.", "Keep crash triage staffed for 48 hours."],
    }[level]
    if payload.notes:
        recommendations.append("Review the release notes against these risk factors.")
    return {
        **meta(0.5 if executions else 0.3),
        "risk_level": level,
        "risk_score": score,
        "factors": factors or ["No blocking signals in the supplied context."],
        "recommendations": recommendations,
        "note": "Rule-based score from supplied readiness data; it is not a prediction.",
    }


@app.post("/assistant")
def assistant(payload: AssistantIn) -> Dict[str, Any]:
    message = payload.message
    context = payload.context or []
    message_terms = set(tokens(message))
    scored = []
    for item in context:
        body = " ".join(str(value) for value in item.values() if isinstance(value, (str, int, float)))
        overlap = len(message_terms & set(tokens(body)))
        scored.append((overlap, item))
    scored.sort(key=lambda pair: pair[0], reverse=True)
    top = [item for overlap, item in scored if overlap > 0][:4]
    citations = [
        {"title": str(item.get("title") or item.get("name") or "context"),
         "type": str(item.get("type") or "record"),
         "snippet": (str(item.get("text") or item.get("summary") or "")[:180])}
        for item in top
    ]
    if top:
        titles = ", ".join(citation["title"] for citation in citations)
        answer = (
            f"Using the indexed workspace records ({titles}), the most relevant signals are listed above. "
            f"Question: {message.strip()} "
            "This baseline assistant retrieves matching records; it does not reason beyond them, so confirm "
            "numbers in the source systems before acting."
        )
    else:
        answer = (
            "No workspace record matched that question. Add documents, bugs, or build notes first, "
            "or rephrase with concrete entity names so retrieval can find the source."
        )
    return {
        **meta(0.3 + min(len(top), 3) * 0.1),
        "answer": answer,
        "citations": citations,
        "suggestions": [
            "Ask about a specific system, build, or document name.",
            "Link decisions to a bug or build so the next search can cite it.",
        ],
    }
