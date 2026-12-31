"""
Phase 6 — Fraud Detection ML Model Training Script

Generates realistic synthetic account-to-account banking transfer data matching
the exact 8 features produced by Java's FeatureEngineeringService, trains a
RandomForestClassifier, prints evaluation metrics, and saves model/fraud_model.pkl.
"""

from pathlib import Path
import joblib
import numpy as np
import pandas as pd
from sklearn.ensemble import RandomForestClassifier
from sklearn.metrics import classification_report, roc_auc_score
from sklearn.model_selection import train_test_split

MODEL_VERSION = "rf-v1"

# Feature order MUST match app.py when building the input matrix for inference
FEATURES = [
    "amount_zscore",
    "hour_of_day",
    "is_weekend",
    "account_age_days",
    "txn_count_1h",
    "txn_count_24h",
    "amount_vs_avg",
    "recipient_seen_before",
]


def generate_synthetic_data(n_samples: int = 12_000, fraud_ratio: float = 0.05) -> pd.DataFrame:
    """Generate labeled legitimate (0) and fraudulent (1) transfer records."""
    rng = np.random.default_rng(42)
    n_fraud = int(n_samples * fraud_ratio)
    n_legit = n_samples - n_fraud

    # Legitimate transactions (~95%)
    legit = pd.DataFrame({
        "amount_zscore":         rng.normal(0.0, 0.9, n_legit).clip(-2.5, 3.5),
        "hour_of_day":           rng.integers(7, 23, n_legit),
        "is_weekend":            rng.binomial(1, 0.28, n_legit),
        "account_age_days":      rng.integers(15, 1500, n_legit),
        "txn_count_1h":          rng.poisson(0.6, n_legit).clip(0, 5),
        "txn_count_24h":         rng.poisson(2.5, n_legit).clip(0, 12),
        "amount_vs_avg":         rng.lognormal(0.0, 0.45, n_legit).clip(0.05, 5.0),
        "recipient_seen_before": rng.binomial(1, 0.72, n_legit),
        "is_fraud":              0,
    })

    # Add a small slice of benign odd-hour/new-account transfers so the model
    # does not overfit on a single feature (reduces false positives).
    n_edge_legit = max(1, int(n_legit * 0.05))
    edge_idx = rng.choice(legit.index, size=n_edge_legit, replace=False)
    legit.loc[edge_idx, "hour_of_day"] = rng.integers(0, 6, n_edge_legit)
    legit.loc[edge_idx, "recipient_seen_before"] = 0

    # Fraudulent transactions (~5%)
    fraud = pd.DataFrame({
        "amount_zscore":         rng.normal(3.2, 1.3, n_fraud).clip(1.0, 9.0),
        "hour_of_day":           rng.integers(0, 6, n_fraud),
        "is_weekend":            rng.binomial(1, 0.45, n_fraud),
        "account_age_days":      rng.integers(0, 60, n_fraud),
        "txn_count_1h":          rng.poisson(4.5, n_fraud).clip(1, 20),
        "txn_count_24h":         rng.poisson(11.0, n_fraud).clip(3, 40),
        "amount_vs_avg":         rng.uniform(3.5, 20.0, n_fraud),
        "recipient_seen_before": rng.binomial(1, 0.15, n_fraud),
        "is_fraud":              1,
    })

    # Some daytime fraud cases (high velocity + amount spike) for generalization
    n_day_fraud = max(1, int(n_fraud * 0.25))
    day_idx = rng.choice(fraud.index, size=n_day_fraud, replace=False)
    fraud.loc[day_idx, "hour_of_day"] = rng.integers(8, 21, n_day_fraud)

    df = pd.concat([legit, fraud], ignore_index=True)
    return df.sample(frac=1, random_state=42).reset_index(drop=True)


def main() -> None:
    print("Generating synthetic banking transaction dataset...")
    df = generate_synthetic_data()
    X = df[FEATURES]
    y = df["is_fraud"]

    X_train, X_test, y_train, y_test = train_test_split(
        X, y, test_size=0.2, stratify=y, random_state=42
    )

    print(f"Training RandomForestClassifier ({MODEL_VERSION}) on {len(X_train)} samples...")
    model = RandomForestClassifier(
        n_estimators=150,
        max_depth=12,
        min_samples_leaf=4,
        class_weight="balanced",
        random_state=42,
        n_jobs=-1,
    )
    model.fit(X_train, y_train)

    y_pred = model.predict(X_test)
    y_proba = model.predict_proba(X_test)[:, 1]
    print("\n=== Test Set Evaluation ===")
    print(classification_report(y_test, y_pred, target_names=["LEGIT", "FRAUD"]))
    print(f"ROC-AUC: {roc_auc_score(y_test, y_proba):.4f}")

    model_dir = Path(__file__).parent / "model"
    model_dir.mkdir(parents=True, exist_ok=True)
    model_path = model_dir / "fraud_model.pkl"

    artifact = {
        "model": model,
        "features": FEATURES,
        "model_version": MODEL_VERSION,
    }
    joblib.dump(artifact, model_path)
    print(f"\nSaved model artifact to: {model_path}")


if __name__ == "__main__":
    main()
