from pathlib import Path
from typing import Optional
import chromadb
from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware
from pydantic import BaseModel

app = FastAPI(title="TaskFlow AI RAG Assistant")

app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)

# Initialize local ChromaDB (persists inside taskflow-rag/chroma_db)
BASE_DIR = Path(__file__).resolve().parent.parent
DB_PATH = BASE_DIR / "chroma_db"
DOCS_PATH = BASE_DIR / "knowledge_base" / "taskflow_docs.md"

client = chromadb.PersistentClient(path=str(DB_PATH))
collection = client.get_or_create_collection(name="taskflow_docs")


def index_knowledge_base() -> int:
    """Split markdown docs by section (##) and index into ChromaDB."""
    if not DOCS_PATH.exists():
        return 0

    text = DOCS_PATH.read_text(encoding="utf-8")
    sections = [s.strip() for s in text.split("## ") if s.strip()]

    ids, documents, metadatas = [], [], []
    for idx, section in enumerate(sections):
        lines = section.splitlines()
        title = lines[0].replace("#", "").strip()
        ids.append(f"section-{idx}")
        documents.append(f"## {section}")
        metadatas.append({"title": title})

    if ids:
        collection.upsert(ids=ids, documents=documents, metadatas=metadatas)
    return len(ids)


indexed_count = index_knowledge_base()


class AskRequest(BaseModel):
    question: str
    job_context: Optional[str] = None


@app.get("/health")
def health():
    return {"status": "ok", "indexed_sections": indexed_count}


@app.post("/ask")
def ask(req: AskRequest):
    query_text = req.question
    if req.job_context:
        query_text = f"{req.question} Context: {req.job_context}"

    results = collection.query(query_texts=[query_text], n_results=2)
    docs = results.get("documents", [[]])[0]
    metas = results.get("metadatas", [[]])[0]
    sources = [m.get("title", "General") for m in metas]

    summary_lines = []
    if req.job_context:
        ctx = req.job_context
        retries = ctx.count("Failed on ")
        if "DEAD_LETTER" in ctx:
            summary_lines.append(
                f"Summary: This job failed {retries} time(s) with exponential backoff and was moved to DEAD_LETTER after exhausting maxRetries."
            )
        elif "COMPLETED" in ctx:
            summary_lines.append(
                "Summary: This job was claimed by a worker and completed successfully without hitting DEAD_LETTER."
            )
        summary_lines.append(f"Job Log:\n{ctx}")

    doc_parts = [d.replace("## ", "").strip() for d in docs if d.strip()]
    answer = "\n\n---\n\n".join(summary_lines + doc_parts) if (summary_lines or doc_parts) else (
        "I couldn't find a matching section in the TaskFlow AI documentation."
    )

    return {"answer": answer, "sources": sources}