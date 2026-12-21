# Campusly Admin Panel

This is a lightweight Firebase web admin panel for Campusly operations.

## Setup

1. Copy values from your Firebase Web App config into `firebase-config.js`.
2. Sign in using a user that has `TEACHER` or `ADMIN` role in Firestore `users/{uid}`.
3. Use quick forms or generic JSON writer to manage collections.

## Served by Firebase Hosting

`firebase.json` is configured with:

- `public`: `admin-panel`

Deploy:

```bash
firebase deploy --only hosting
```
