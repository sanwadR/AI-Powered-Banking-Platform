"""
Phase 6 — ML Fraud Scoring Sidecar API (FastAPI)

Exposes:
  GET  /health  → service & model readiness check
  POST /score   → returns fraud_probability (0.0–1.0), ml_score (0–100), model_version
"""

from contextlib import asynccontextmanager
from pathlib import Path
import joblib
import pandas as pd
from fastapi import FastAPI, HTTPException
from pydantic import BaseModel, Field

MODEL_PATH = Path(__file__).parent / "model" / "fraud_model.pkl"

model_artifact = {}


@asynccontextmanager
async def lifespan(_: FastAPI):
    if not MODEL_PATH.exists():
        raise RuntimeError(
            f"Model artifact not found at {MODEL_PATH}. Run 'python train_model.py' first."
        )
    loaded = joblib.load(MODEL_PATH)
    model_artifact.update(loaded)
    yield
    model_artifact.clear()


app = FastAPI(
    title="Banking ML Fraud Scoring Service",
    description="Sidecar REST API serving a scikit-learn RandomForest fraud detection model.",
    version="1.0.0",
    lifespan=lifespan,
)


class ScoreRequest(BaseModel):
    amount_zscore: float = Field(..., description="Z-score of transaction amount vs user history")
    hour_of_day: int = Field(..., ge=0, le=23, description="Hour of day (0-23)")
    is_weekend: int = Field(..., ge=0, le=1, description="1 if weekend, 0 otherwise")
    account_age_days: int = Field(..., ge=0, description="Source account age in days")
    txn_count_1h: int = Field(..., ge=0, description="Transactions from source account in last 1 hour")
    txn_count_24h: int = Field(..., ge=0, description="Transactions from source account in last 24 hours")
    amount_vs_avg: float = Field(..., ge=0.0, description="Ratio of amount to user's average amount")
    recipient_seen_before: int = Field(..., ge=0, le=1, description="1 if recipient seen before, 0 otherwise")


class ScoreResponse(BaseModel):
    fraud_probability: float
    ml_score: int
    model_version: str


@app.get("/health")
def health():
    return {
        "status": "UP" if "model" in model_artifact else "DOWN",
        "model_version": model_artifact.get("model_version", "unknown"),
    }


@app.post("/score", response_model=ScoreResponse)
def score_transaction(payload: ScoreRequest):
    if "model" not in model_artifact:
        raise HTTPException(status_code=503, detail="ML model is not loaded")

    features = model_artifact["features"]
    model = model_artifact["model"]
    model_version = model_artifact["model_version"]

    row = pd.DataFrame([[getattr(payload, f) for f in features]], columns=features)
    probability = float(model.predict_proba(row)[0][1])
    ml_score = int(round(min(max(probability * 100.0, 0.0), 100.0)))

    return ScoreResponse(
        fraud_probability=round(probability, 4),
        ml_score=ml_score,
        model_version=model_version,
    )
