# Campusly DIU: Free-Tier Production Architecture

## Chosen stack
- App client: Android (Kotlin + Compose)
- Structured data: Firebase Firestore (free Spark plan to start)
- Auth: Firebase Authentication (email/password or Google sign-in)
- File storage: Firebase Storage (syllabus PDFs, images)
- Unstructured retrieval: Qdrant Cloud free tier
- LLM and orchestration: lightweight backend (Cloud Run or Render free tier)

## Why Firebase over Postgres for v1
- Faster mobile-first delivery with zero-ops setup.
- Real-time listeners for notices and schedules.
- Tight integration with auth, storage, and security rules.
- Easy migration path later to Postgres if analytics become heavy.

## Data split
- Firestore collections (structured):
  - `departments`
  - `admission_contacts`
  - `class_routines`
  - `bus_schedules`
  - `teachers_staff`
  - `competitions`
  - `student_stats`
  - `notices_metadata`
- Qdrant collections (unstructured):
  - `notices_chunks`
  - `syllabus_chunks`
  - `policy_chunks`
  - `club_posts_chunks`

## Chat request flow
1. Android sends query to backend `/chat`.
2. Backend classifies intent:
   - `structured` -> Firestore queries
   - `unstructured` -> embedding + Qdrant search
   - `mixed` -> both
3. Backend merges context and asks LLM.
4. Backend returns answer + sources.

## Minimal API contract
- `POST /chat`
  - request: `{ "message": "...", "history": [...] }`
  - response: `{ "answer": "...", "sources": [...] }`
- `POST /ingest/notices`
- `POST /ingest/club-posts`
- `POST /ingest/pdfs`

## Management UI responsibilities
- Manual sync triggers for notices, club feeds, and documents.
- Data freshness indicators per source.
- CRUD entry points for routine, bus schedule, departments, and staff.
- Audit log of last successful ingestion and errors.
