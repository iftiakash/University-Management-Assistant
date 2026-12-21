const crypto = require("crypto");
const axios = require("axios");
const Parser = require("rss-parser");
const {onSchedule} = require("firebase-functions/v2/scheduler");
const {onCall, HttpsError} = require("firebase-functions/v2/https");
const {defineSecret} = require("firebase-functions/params");
const {logger} = require("firebase-functions");
const {FieldValue} = require("firebase-admin/firestore");
const admin = require("firebase-admin");

admin.initializeApp();
const db = admin.firestore();
const parser = new Parser();

const TZ = process.env.SCHEDULER_TIMEZONE || "Asia/Dhaka";
const openaiApiKey = defineSecret("OPENAI_API_KEY");

// ─── searchKnowledge: Callable function for vector search ───
exports.searchKnowledge = onCall(
  {
    region: "asia-south1",
    memory: "256MiB",
    timeoutSeconds: 30,
    secrets: [openaiApiKey],
  },
  async (request) => {
    const query = (request.data?.query || "").trim();
    if (!query) {
      throw new HttpsError("invalid-argument", "Missing 'query' field");
    }

    const limit = Math.min(request.data?.limit || 5, 10);

    try {
      // 1. Generate query embedding via OpenAI
      const embeddingResponse = await axios.post(
        "https://api.openai.com/v1/embeddings",
        {model: "text-embedding-3-small", input: query},
        {
          headers: {
            "Authorization": `Bearer ${openaiApiKey.value()}`,
            "Content-Type": "application/json",
          },
          timeout: 10000,
        }
      );
      const queryVector = embeddingResponse.data.data[0].embedding;

      // 2. Run Firestore vector nearest-neighbor search
      const collection = db.collection("knowledge_chunks");
      const vectorQuery = collection.findNearest({
        vectorField: "embedding",
        queryVector: FieldValue.vector(queryVector),
        limit,
        distanceMeasure: "COSINE",
      });

      const snapshot = await vectorQuery.get();
      const results = [];
      snapshot.forEach((doc) => {
        const data = doc.data();
        results.push({
          id: doc.id,
          text: data.text || "",
          category: data.category || "",
          keywords: data.keywords || [],
          freshness: data.freshness || "",
          sourceTitle: data.sourceTitle || "Knowledge Base",
        });
      });

      logger.info("searchKnowledge", {query, resultsCount: results.length});
      return {results};
    } catch (err) {
      logger.error("searchKnowledge failed", {error: String(err), query});
      throw new HttpsError("internal", "Knowledge search failed: " + err.message);
    }
  }
);
// ─── searchDirectory: Callable function for directory vector search ───
exports.searchDirectory = onCall(
  {
    region: "asia-south1",
    memory: "256MiB",
    timeoutSeconds: 30,
    secrets: [openaiApiKey],
  },
  async (request) => {
    const query = (request.data?.query || "").trim();
    if (!query) {
      throw new HttpsError("invalid-argument", "Missing 'query' field");
    }

    const limit = Math.min(request.data?.limit || 5, 20);

    try {
      // 1. Generate query embedding via OpenAI
      const embeddingResponse = await axios.post(
        "https://api.openai.com/v1/embeddings",
        {model: "text-embedding-3-small", input: query},
        {
          headers: {
            "Authorization": `Bearer ${openaiApiKey.value()}`,
            "Content-Type": "application/json",
          },
          timeout: 10000,
        }
      );
      const queryVector = embeddingResponse.data.data[0].embedding;

      // 2. Run Firestore vector nearest-neighbor search
      const collection = db.collection("directory_members");
      const vectorQuery = collection.findNearest({
        vectorField: "embedding",
        queryVector: FieldValue.vector(queryVector),
        limit,
        distanceMeasure: "COSINE",
      });

      const snapshot = await vectorQuery.get();
      const results = [];
      snapshot.forEach((doc) => {
        const data = doc.data();
        results.push({
          id: doc.id,
          name: data.name || "",
          slugName: data.slugName || "",
          designation: data.designation || "",
          department: data.department || "",
          email: data.email || "",
          phone: data.phone || "",
          profilePhotoUrl: data.profilePhotoUrl || "",
          type: data.type || ""
        });
      });

      logger.info("searchDirectory", {query, resultsCount: results.length});
      return {results};
    } catch (err) {
      logger.error("searchDirectory failed", {error: String(err), query});
      throw new HttpsError("internal", "Directory search failed: " + err.message);
    }
  }
);
exports.nightlyIngestion = onSchedule(
  {
    schedule: "0 0 * * *",
    timeZone: TZ,
    region: "asia-south1",
    memory: "512MiB",
    timeoutSeconds: 540,
  },
  async () => {
    const lockKey = buildDailyLockKey("nightly_ingestion");
    const acquired = await tryAcquireDailyLock(lockKey);
    if (!acquired) {
      logger.info("nightlyIngestion skipped: lock exists", {lockKey});
      return;
    }

    const noticeCount = await ingestRecentNotifications();
    const clubCount = await ingestClubActivities();

    logger.info("nightlyIngestion completed", {
      notificationsWritten: noticeCount,
      clubActivitiesWritten: clubCount,
    });
  }
);

async function ingestRecentNotifications() {
  const feedUrls = (process.env.NOTICE_RSS_URLS || "")
    .split(",")
    .map((x) => x.trim())
    .filter(Boolean);

  if (!feedUrls.length) {
    logger.warn("No NOTICE_RSS_URLS configured; skipping notification ingestion.");
    return 0;
  }

  let writes = 0;
  for (const url of feedUrls) {
    try {
      const feed = await parser.parseURL(url);
      const items = (feed.items || []).slice(0, 12);
      for (const item of items) {
        const title = (item.title || "").trim();
        if (!title) continue;

        const link = (item.link || "").trim();
        const id = stableId(`notice:${url}:${link || title}`);
        const payload = {
          title,
          audience: "All",
          date: normalizeDate(item.isoDate || item.pubDate),
          source: feed.title || "RSS",
          sourceUrl: link || null,
          ingestedAt: admin.firestore.FieldValue.serverTimestamp(),
        };
        await db.collection("recent_notifications").doc(id).set(payload, {merge: true});
        writes += 1;
      }
    } catch (err) {
      logger.error("Failed notification feed ingest", {url, error: String(err)});
    }
  }
  return writes;
}

async function ingestClubActivities() {
  const fbToken = process.env.FB_ACCESS_TOKEN || "";
  const pageIds = parseCsv(process.env.FB_PAGE_IDS);
  const groupIds = parseCsv(process.env.FB_GROUP_IDS);

  if (!fbToken || (!pageIds.length && !groupIds.length)) {
    logger.warn("Missing FB_ACCESS_TOKEN and/or FB_PAGE_IDS/FB_GROUP_IDS; skipping club ingestion.");
    return 0;
  }

  let writes = 0;
  for (const pageId of pageIds) {
    writes += await ingestFacebookFeed({entityId: pageId, entityType: "page", token: fbToken});
  }
  for (const groupId of groupIds) {
    writes += await ingestFacebookFeed({entityId: groupId, entityType: "group", token: fbToken});
  }
  return writes;
}

async function ingestFacebookFeed({entityId, entityType, token}) {
  const base = `https://graph.facebook.com/v20.0/${entityId}/feed`;
  const fields = "id,message,created_time,permalink_url";
  const url = `${base}?fields=${encodeURIComponent(fields)}&limit=20&access_token=${encodeURIComponent(token)}`;

  try {
    const response = await axios.get(url, {timeout: 30000});
    const rows = response.data?.data || [];
    let writes = 0;

    for (const row of rows) {
      const text = (row.message || "").trim();
      if (!text) continue;

      const id = stableId(`fb:${entityType}:${entityId}:${row.id}`);
      const payload = {
        platform: "facebook",
        entityType,
        entityId,
        postId: row.id,
        title: text.slice(0, 120),
        summary: text.slice(0, 500),
        date: normalizeDate(row.created_time),
        sourceUrl: row.permalink_url || null,
        ingestedAt: admin.firestore.FieldValue.serverTimestamp(),
      };
      await db.collection("club_activities").doc(id).set(payload, {merge: true});
      writes += 1;
    }

    return writes;
  } catch (err) {
    logger.error("Facebook ingestion failed", {entityId, entityType, error: String(err)});
    return 0;
  }
}

function parseCsv(input) {
  return (input || "")
    .split(",")
    .map((x) => x.trim())
    .filter(Boolean);
}

function normalizeDate(rawDate) {
  const d = rawDate ? new Date(rawDate) : new Date();
  if (Number.isNaN(d.getTime())) return new Date().toISOString().slice(0, 10);
  return d.toISOString().slice(0, 10);
}

function stableId(seed) {
  return crypto.createHash("sha1").update(seed).digest("hex");
}

function buildDailyLockKey(jobName) {
  const day = new Intl.DateTimeFormat("en-CA", {
    timeZone: TZ,
    year: "numeric",
    month: "2-digit",
    day: "2-digit",
  }).format(new Date());
  return `${jobName}_${day}`;
}

async function tryAcquireDailyLock(lockKey) {
  const lockRef = db.collection("_job_locks").doc(lockKey);
  try {
    await db.runTransaction(async (tx) => {
      const snap = await tx.get(lockRef);
      if (snap.exists) {
        throw new Error("LOCK_EXISTS");
      }
      tx.set(lockRef, {
        createdAt: admin.firestore.FieldValue.serverTimestamp(),
      });
    });
    return true;
  } catch (err) {
    if (String(err.message || err).includes("LOCK_EXISTS")) {
      return false;
    }
    throw err;
  }
}
