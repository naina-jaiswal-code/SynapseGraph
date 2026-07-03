"""
SynapseGraph ML Scoring — Training Pipeline
Trains an XGBoost model on historical assignment outcomes and exports to ONNX.

Usage:
    python train.py --db-url "postgresql://synapsegraph:synapsegraph_dev@localhost:5433/synapsegraph" --output ../../apps/ai-service/src/main/resources/models/gbdt_scoring.onnx

If no DB data available, generates synthetic training data from the rule-based
dimension scores to bootstrap the model.
"""

import argparse
import os
import sys
import numpy as np
import pandas as pd
import xgboost as xgb
from sklearn.model_selection import train_test_split
from sklearn.metrics import log_loss, accuracy_score, roc_auc_score

try:
    import onnxmltools
    from onnxmltools.convert.xgboost.operator_converters.XGBoost import convert_xgboost
    from onnxconverter_common.data_types import FloatTensorType
    ONNX_AVAILABLE = True
except ImportError:
    ONNX_AVAILABLE = False

sys.path.insert(0, os.path.dirname(__file__))
from features import extract_features, FEATURE_NAMES


def generate_synthetic_data(n_samples=5000, seed=42):
    """Generate synthetic training data when DB history is insufficient."""
    rng = np.random.default_rng(seed)
    data = []
    labels = []

    for _ in range(n_samples):
        skill_match = rng.uniform(0, 100)
        experience = rng.uniform(0, 100)
        interest = rng.uniform(0, 100)
        bandwidth = rng.uniform(0, 100)
        career_goal = rng.uniform(0, 100)
        historical = rng.uniform(0, 100)
        profile_completeness = rng.uniform(0, 100)
        num_required = rng.integers(1, 8)
        num_dev_skills = rng.integers(0, 20)
        task_complexity = rng.integers(0, 3)
        assignment_count = rng.integers(0, 20)
        avg_rating = rng.uniform(0, 5)
        skill_gap = max(0, num_required - rng.integers(0, num_required + 1))
        has_bandwidth = 1 if bandwidth > 20 else 0
        has_career_goals = rng.integers(0, 2)
        has_projects = rng.integers(0, 2)
        has_historical = 1 if assignment_count > 0 else 0
        skill_coverage = rng.uniform(0, 1)

        composite = (
            skill_match * 0.40
            + experience * 0.20
            + interest * 0.15
            + bandwidth * 0.10
            + career_goal * 0.10
            + historical * 0.05
        )

        noise = rng.normal(0, 8)
        actual_score = composite + noise

        non_linear_bonus = 0
        if skill_match > 80 and experience > 60:
            non_linear_bonus += 5
        if bandwidth < 30:
            non_linear_bonus -= 10
        if skill_gap > 2:
            non_linear_bonus -= 8
        if has_historical and avg_rating > 4:
            non_linear_bonus += 5

        actual_score = max(0, min(100, actual_score + non_linear_bonus))
        label = 1 if actual_score >= 60 else 0

        features = np.array([
            skill_match, experience, interest, bandwidth, career_goal,
            historical, profile_completeness, num_required, num_dev_skills,
            task_complexity, assignment_count, avg_rating, skill_gap,
            has_bandwidth, has_career_goals, has_projects, has_historical,
            skill_coverage
        ], dtype=np.float32)

        data.append(features)
        labels.append(label)

    return np.array(data), np.array(labels)


def load_db_data(db_url):
    """Load historical assignment data from PostgreSQL."""
    try:
        import psycopg2
        conn = psycopg2.connect(db_url)
        query = """
            SELECT
                a.developer_id, a.task_id, a.status, a.performance_rating,
                t.title, t.description, t.domain, t.complexity,
                t.start_date, t.deadline,
                u.first_name, u.last_name,
                p.title as profile_title, p.bio, p.location,
                p.completeness_pct,
                b.current_pct as bandwidth_pct
            FROM assignments a
            JOIN tasks t ON a.task_id = t.id
            JOIN users u ON a.developer_id = u.id
            LEFT JOIN profiles p ON p.user_id = u.id
            LEFT JOIN bandwidth b ON b.profile_id = p.id
            WHERE a.status IN ('COMPLETED', 'ACCEPTED', 'DECLINED', 'CANCELLED')
        """
        df = pd.read_sql(query, conn)
        conn.close()

        if df.empty:
            return None, None

        features = []
        labels = []
        for _, row in df.iterrows():
            developer = {
                "name": f"{row['first_name']} {row['last_name']}",
                "title": row.get("profile_title"),
                "skills": [],
                "interests": [],
                "projects": [],
                "careerGoals": [],
                "bandwidthPct": row.get("bandwidth_pct") or 0,
                "availabilityWindows": [],
                "avgRating": row.get("performance_rating"),
                "assignmentCount": 1,
            }
            task = {
                "title": row["title"],
                "description": row.get("description", ""),
                "domain": row.get("domain"),
                "complexity": row.get("complexity"),
                "requiredSkills": [],
                "startDate": str(row.get("start_date")) if row.get("start_date") else None,
                "deadline": str(row.get("deadline")) if row.get("deadline") else None,
            }
            feat = extract_features(developer, task)
            label = 1 if row["status"] == "COMPLETED" and (row.get("performance_rating") or 0) >= 3 else 0
            features.append(feat)
            labels.append(label)

        return np.array(features), np.array(labels)
    except Exception as e:
        print(f"DB load failed: {e}")
        return None, None


def train_model(X, y):
    X_train, X_test, y_train, y_test = train_test_split(X, y, test_size=0.2, random_state=42, stratify=y)

    model = xgb.XGBClassifier(
        n_estimators=200,
        max_depth=6,
        learning_rate=0.1,
        subsample=0.8,
        colsample_bytree=0.8,
        min_child_weight=3,
        reg_alpha=0.1,
        reg_lambda=1.0,
        random_state=42,
        eval_metric="logloss",
    )

    model.fit(X_train, y_train, eval_set=[(X_test, y_test)], verbose=False)

    y_pred = model.predict(X_test)
    y_prob = model.predict_proba(X_test)[:, 1]

    print(f"Training samples: {len(X_train)}, Test samples: {len(X_test)}")
    print(f"Accuracy: {accuracy_score(y_test, y_pred):.4f}")
    print(f"AUC-ROC: {roc_auc_score(y_test, y_prob):.4f}")
    print(f"Log Loss: {log_loss(y_test, y_prob):.4f}")

    importance = model.feature_importances_
    for name, imp in sorted(zip(FEATURE_NAMES, importance), key=lambda x: -x[1]):
        print(f"  {name}: {imp:.4f}")

    return model


def export_onnx(model, output_path, num_features=18):
    if not ONNX_AVAILABLE:
        print("onnxmltools not available — skipping ONNX export")
        model.save_model(output_path.replace(".onnx", ".json"))
        print(f"Saved XGBoost model to {output_path.replace('.onnx', '.json')}")
        return

    from onnxmltools.convert.common.data_types import FloatTensorType as OnnxFloatTensorType

    initial_type = [("input", OnnxFloatTensorType([None, num_features]))]
    onnx_model = onnxmltools.convert_xgboost(
        model.get_booster(),
        initial_types=initial_type,
        target_opset=15,
    )
    onnxmltools.utils.save_model(onnx_model, output_path)
    print(f"Exported ONNX model to {output_path}")


def main():
    parser = argparse.ArgumentParser(description="Train GBDT scoring model")
    parser.add_argument("--db-url", default=None, help="PostgreSQL connection string")
    parser.add_argument("--output", default="models/gbdt_scoring.onnx", help="Output model path")
    parser.add_argument("--synthetic-only", action="store_true", help="Skip DB, use synthetic data")
    args = parser.parse_args()

    X, y = None, None

    if not args.synthetic_only and args.db_url:
        print("Loading data from database...")
        X, y = load_db_data(args.db_url)

    if X is None or len(X) < 100:
        print("Insufficient DB data — generating synthetic training data...")
        X, y = generate_synthetic_data(n_samples=5000)

    os.makedirs(os.path.dirname(args.output) or ".", exist_ok=True)
    model = train_model(X, y)
    export_onnx(model, args.output, num_features=len(FEATURE_NAMES))
    print("Done!")


if __name__ == "__main__":
    main()
