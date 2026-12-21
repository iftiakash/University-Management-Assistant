from datetime import datetime
from typing import Dict, List
from zoneinfo import ZoneInfo

import firebase_admin
import numpy as np
import pandas as pd
from firebase_admin import firestore
from firebase_functions import scheduler_fn
from firebase_functions.logger import info, warning

firebase_admin.initialize_app()
db = firestore.client()


@scheduler_fn.on_schedule(
    schedule="0 0 * * *",
    timezone="Asia/Dhaka",
    region="asia-south1",
    memory=512,
    timeout_sec=540,
)
def nightly_ml_analytics(event: scheduler_fn.ScheduledEvent) -> None:
    lock_key = build_daily_lock_key("nightly_ml_analytics")
    if not try_acquire_daily_lock(lock_key):
        info("nightly_ml_analytics skipped: lock already exists", lock_key=lock_key)
        return

    rows = read_result_rows()
    if not rows:
        warning("No result rows found in Firestore collection 'results'.")
        return

    frame = pd.DataFrame(rows)
    if frame.empty:
        warning("Result frame empty after normalization.")
        return

    subject_stats = compute_subject_performance(frame)
    batch_stats = compute_batch_cgpa(frame)
    insights = compute_learning_insights(subject_stats)

    write_subject_performance(subject_stats)
    write_batch_cgpa(batch_stats)
    write_learning_insights(insights)
    info(
        "nightly_ml_analytics completed",
        subject_count=len(subject_stats),
        batch_count=len(batch_stats),
        insight_count=len(insights),
    )


def read_result_rows() -> List[Dict]:
    docs = db.collection("results").stream()
    rows: List[Dict] = []
    for doc in docs:
        data = doc.to_dict() or {}
        rows.append(
            {
                "studentId": data.get("studentId", ""),
                "batch": str(data.get("batch", "")),
                "subject": data.get("subject", ""),
                "score": float(data.get("score", data.get("marks", 0)) or 0),
                "cgpa": float(data.get("cgpa", 0) or 0),
            }
        )
    return rows


def compute_subject_performance(frame: pd.DataFrame) -> List[Dict]:
    grouped = (
        frame.groupby("subject", dropna=True)["score"]
        .mean()
        .reset_index(name="avg_score")
        .sort_values("avg_score", ascending=False)
    )
    global_avg = grouped["avg_score"].mean() if not grouped.empty else 0

    stats: List[Dict] = []
    for _, row in grouped.iterrows():
        score = int(round(float(row["avg_score"])))
        trend_delta = int(round(score - global_avg))
        stats.append(
            {
                "subject": str(row["subject"]),
                "score": max(0, min(100, score)),
                "trendDelta": trend_delta,
            }
        )
    return stats


def compute_batch_cgpa(frame: pd.DataFrame) -> List[Dict]:
    grouped = (
        frame.groupby("batch", dropna=True)
        .agg(avg_cgpa=("cgpa", "mean"), students=("studentId", "nunique"))
        .reset_index()
        .sort_values("avg_cgpa", ascending=False)
    )

    stats: List[Dict] = []
    for _, row in grouped.iterrows():
        stats.append(
            {
                "batch": str(row["batch"]),
                "avgCgpa": float(np.round(row["avg_cgpa"], 2)),
                "students": int(row["students"]),
            }
        )
    return stats


def compute_learning_insights(subject_stats: List[Dict]) -> List[Dict]:
    if not subject_stats:
        return []

    # Lowest-performing 3 subjects become risk insights.
    weakest = sorted(subject_stats, key=lambda x: x["score"])[:3]
    insights: List[Dict] = []
    for item in weakest:
        score = item["score"]
        if score < 60:
            risk = "High"
        elif score < 70:
            risk = "Medium"
        else:
            risk = "Low"
        insights.append(
            {
                "topic": item["subject"],
                "riskLevel": risk,
                "note": f"Average performance is {score}%. Prioritize remedial support and focused practice.",
            }
        )
    return insights


def write_subject_performance(rows: List[Dict]) -> None:
    batch = db.batch()
    for row in rows:
        doc_id = row["subject"].lower().replace(" ", "_")
        ref = db.collection("subject_performance").document(doc_id)
        payload = dict(row)
        payload["updatedAt"] = firestore.SERVER_TIMESTAMP
        batch.set(ref, payload, merge=True)
    batch.commit()


def write_batch_cgpa(rows: List[Dict]) -> None:
    batch = db.batch()
    for row in rows:
        doc_id = f"batch_{row['batch']}"
        ref = db.collection("batch_cgpa_stats").document(doc_id)
        payload = dict(row)
        payload["updatedAt"] = firestore.SERVER_TIMESTAMP
        batch.set(ref, payload, merge=True)
    batch.commit()


def write_learning_insights(rows: List[Dict]) -> None:
    batch = db.batch()
    for row in rows:
        doc_id = row["topic"].lower().replace(" ", "_")
        ref = db.collection("learning_insights").document(doc_id)
        payload = dict(row)
        payload["updatedAt"] = firestore.SERVER_TIMESTAMP
        batch.set(ref, payload, merge=True)
    batch.commit()


def build_daily_lock_key(job_name: str) -> str:
    day = datetime.now(ZoneInfo("Asia/Dhaka")).strftime("%Y-%m-%d")
    return f"{job_name}_{day}"


def try_acquire_daily_lock(lock_key: str) -> bool:
    ref = db.collection("_job_locks").document(lock_key)
    try:
        @firestore.transactional
        def tx_op(tx):
            snap = ref.get(transaction=tx)
            if snap.exists:
                raise RuntimeError("LOCK_EXISTS")
            tx.set(ref, {"createdAt": firestore.SERVER_TIMESTAMP})

        tx = db.transaction()
        tx_op(tx)
        return True
    except RuntimeError as exc:
        if "LOCK_EXISTS" in str(exc):
            return False
        raise
