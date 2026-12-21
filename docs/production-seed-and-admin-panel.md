# Production Seed + Admin Panel Guide

This package gives you:

1. A production-oriented Firestore seed dataset for university assistant and management workflows.
2. A simple web admin panel to add/update data in key collections.

## 1) Seed dataset location

- Seed file: `/Users/rafi/AndroidStudioProjects/Campusly/functions-node/seed-data/firestore-seed.json`
- Seed script: `/Users/rafi/AndroidStudioProjects/Campusly/functions-node/scripts/seed-firestore.js`

The dataset includes realistic structures for:

- `departments`
- `notice_sources`
- `admission_contacts`
- `class_routines`
- `exam_schedules`
- `bus_schedules`
- `faculty_profiles`
- `recent_notifications`
- `club_activities`
- `knowledge_chunks`
- `deadlines`
- `results`
- `subject_performance`
- `batch_cgpa_stats`
- `learning_insights`
- `student_term_stats`
- `service_tickets`
- `attendance_daily`
- `risk_alerts`
- `roles_permissions`
- `users` (template IDs for admin/teacher role mapping)

## 2) Seed import commands

From project root:

```bash
cd functions-node
npm install
npm run seed:dry
npm run seed:firestore
```

If you need a custom file:

```bash
node scripts/seed-firestore.js --file ./seed-data/firestore-seed.json
```

If you need only selected collections:

```bash
node scripts/seed-firestore.js --file ./seed-data/firestore-seed.json --only class_routines,exam_schedules,bus_schedules
```

## 3) Important user role step

In `users` collection seed, these IDs are placeholders:

- `replace_with_admin_uid`
- `replace_with_teacher_uid`

After real users register in Firebase Auth, set actual Auth UIDs in `users/{uid}` docs with roles:

- `ADMIN`
- `TEACHER`
- `STUDENT`

## 4) Admin web panel

Panel files:

- `/Users/rafi/AndroidStudioProjects/Campusly/admin-panel/index.html`
- `/Users/rafi/AndroidStudioProjects/Campusly/admin-panel/app.js`
- `/Users/rafi/AndroidStudioProjects/Campusly/admin-panel/styles.css`
- `/Users/rafi/AndroidStudioProjects/Campusly/admin-panel/firebase-config.js`
- `/Users/rafi/AndroidStudioProjects/Campusly/admin-panel/firebase-config.example.js`

### Configure Firebase web config

Replace values in:

- `/Users/rafi/AndroidStudioProjects/Campusly/admin-panel/firebase-config.js`

### Deploy panel (Firebase Hosting)

```bash
firebase deploy --only hosting
```

`firebase.json` is already configured to serve `admin-panel/`.

## 5) Security rules

Rules are updated in:

- `/Users/rafi/AndroidStudioProjects/Campusly/firestore.rules`

Highlights:

- Signed-in users can read operational collections.
- Teacher/Admin can write core academic and content data.
- Admin can manage all user-role docs.
- Ticketing supports create by signed-in users and staff workflow updates.

Deploy rules:

```bash
firebase deploy --only firestore:rules
```

## 6) Recommended production operation flow

1. Seed baseline collections once.
2. Register real staff/admin users.
3. Update `users/{uid}.role` to correct roles.
4. Use admin panel for daily operations.
5. Keep nightly Cloud Functions enabled for sync and analytics updates.
