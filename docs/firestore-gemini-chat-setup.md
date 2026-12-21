# Firestore + Gemini Chat Setup

## 1. Add Gemini API key
Set this in `~/.gradle/gradle.properties` (or project `gradle.properties`):

```properties
GEMINI_API_KEY=your_google_ai_studio_key
```

The app reads this value into `BuildConfig.GEMINI_API_KEY`.

## 2. Configure Firebase for Android app
1. Create Firebase project.
2. Register Android app package: `com.qubartech.campusly`.
3. Download `google-services.json` and place in `app/`.
4. Enable Firestore in Native mode.
5. Enable Firebase Authentication -> Email/Password provider.

## 3. Required Firestore collections

### `class_routines`
- `batch` (string) e.g. `99` or `99 Batch`
- `day` (string) e.g. `Friday`
- `time` (string)
- `courseCode` (string)
- `courseTitle` (string)
- `room` (string)

### `exam_schedules`
- `batch` (string) e.g. `99`
- `day` (string) e.g. `Friday`
- `date` (string) e.g. `2026-03-12`
- `time` (string)
- `courseCode` (string)
- `courseTitle` (string)
- `room` (string)

### `bus_schedules`
- `day` (string)
- `departure` (string)
- `route` (string)
- `pickupPoint` (string)

### `admission_contacts`
- `department` (string) e.g. `CSE`
- `email` (string)
- `phone` (string)
- `officeHour` (string)

### `faculty_profiles`
- `name` (string)
- `designation` (string)
- `department` (string)
- `email` (string)
- `phone` (string)

### `users`
- document id: Firebase `uid`
- `email` (string)
- `role` (string) -> `STUDENT` or `TEACHER`

### `knowledge_chunks`
- `text` (string)
- `sourceTitle` (string)
- `freshness` (string)
- `keywords` (array of strings)

### `subject_performance`
- `subject` (string)
- `score` (number, 0-100)
- `trendDelta` (number, positive/negative)

### `batch_cgpa_stats`
- `batch` (string)
- `avgCgpa` (number)
- `students` (number)

### `recent_notifications`
- `title` (string)
- `audience` (string) e.g. `Students`, `Teachers`, `All`
- `date` (string)

### `deadlines`
- `title` (string)
- `category` (string) e.g. `Exam`, `Finance`
- `date` (string)
- `status` (string) e.g. `open`, `upcoming`, `closed`
- `audience` (string) e.g. `Students`, `Teachers`, `All`
- `userId` (string, optional) for user-specific deadlines

### `learning_insights`
- `topic` (string)
- `riskLevel` (string) e.g. `High`, `Medium`, `Low`
- `note` (string)

### `results`
- `studentId` (string)
- `batch` (string)
- `subject` (string)
- `score` (number)
- `cgpa` (number)

### `club_activities`
- `platform` (string)
- `entityType` (string) -> `page` or `group`
- `entityId` (string)
- `postId` (string)
- `title` (string)
- `summary` (string)
- `date` (string)
- `sourceUrl` (string)

## 4. Behavior implemented
- Gemini detects `STRUCTURED` vs `UNSTRUCTURED` and extracts fields.
- If structured request misses required fields, assistant asks follow-up in plain language.
- Once fields are complete, app queries Firestore and returns results.
- Structured intents supported now: routine, exam schedule, bus, admission, faculty.
- Unstructured retrieval reads live Firestore collections: `recent_notifications`, `club_activities`, and `knowledge_chunks`.
- Login/Register supports email-password authentication.
- Register stores role in Firestore `users` collection.
- App access control:
  - `STUDENT`: Home + Assistant + Faculty
  - `TEACHER`: Home + Assistant + Faculty + Management
- Management analytics now consumes live Firestore data for subject performance, batch CGPA stats, and recent notifications.
- Firestore security rules are provided in root `firestore.rules`.

## 5. Seed and admin operations
- Production seed dataset and import script are available under `functions-node/seed-data` and `functions-node/scripts`.
- Simple web admin panel is available in `admin-panel/`.
- Full runbook: `docs/production-seed-and-admin-panel.md`.
