# Cloud Functions Pipelines (Node + Python)

This project uses a mixed Cloud Functions setup:

- `functions-node`: nightly ingestion for recent notifications + Facebook club activities.
- `functions-python`: nightly ML analytics for subject performance, batch CGPA, and learning insights.

Both jobs run at midnight (`0 0 * * *`, `Asia/Dhaka`) and use Firestore `_job_locks` to avoid duplicate processing on retries.

## 1. Node functions

Path: `/Users/rafi/AndroidStudioProjects/Campusly/functions-node`

Function:
- `nightlyIngestion`
  - Ingests RSS notices into `recent_notifications`
  - Ingests Facebook page/group feeds into `club_activities`

Required env vars:
- `NOTICE_RSS_URLS` (comma-separated RSS URLs)
- `FB_ACCESS_TOKEN` (Meta Graph API token)
- `FB_PAGE_IDS` (comma-separated page IDs)
- `FB_GROUP_IDS` (comma-separated group IDs)
- `SCHEDULER_TIMEZONE` (optional, default `Asia/Dhaka`)

## 2. Python functions

Path: `/Users/rafi/AndroidStudioProjects/Campusly/functions-python`

Function:
- `nightly_ml_analytics`
  - Reads `results`
  - Writes:
    - `subject_performance`
    - `batch_cgpa_stats`
    - `learning_insights`

## 3. Deploy

From project root:

```bash
firebase deploy --only functions:node
firebase deploy --only functions:python
```

Or deploy both:

```bash
firebase deploy --only functions
```

## 4. Firestore collections produced nightly

- `_job_locks`
- `recent_notifications`
- `club_activities`
- `subject_performance`
- `batch_cgpa_stats`
- `learning_insights`
