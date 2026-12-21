#!/usr/bin/env node

/*
 * Firestore seeding utility using Firebase CLI stored access token + REST API.
 *
 * Usage:
 *   node scripts/seed-rest.js --file ./seed-data/image-extracted-seed.json
 *   node scripts/seed-rest.js --file ./seed-data/image-extracted-seed.json --dry-run
 */

const fs = require("fs");
const path = require("path");
const os = require("os");
const https = require("https");

const PROJECT_ID = "my-project-1588445621041";
const FIRESTORE_BASE = `https://firestore.googleapis.com/v1/projects/${PROJECT_ID}/databases/(default)/documents`;

function parseArgs(argv) {
  const args = { file: null, only: null, dryRun: false };
  for (let i = 2; i < argv.length; i++) {
    const key = argv[i];
    const next = argv[i + 1];
    if (key === "--file" && next) { args.file = next; i++; }
    else if (key === "--only" && next) { args.only = new Set(next.split(",").map(x => x.trim()).filter(Boolean)); i++; }
    else if (key === "--dry-run") { args.dryRun = true; }
  }
  return args;
}

function loadSeed(filePath) {
  const resolved = path.isAbsolute(filePath) ? filePath : path.resolve(process.cwd(), filePath);
  const raw = fs.readFileSync(resolved, "utf8");
  const parsed = JSON.parse(raw);
  if (!parsed.collections || typeof parsed.collections !== "object") throw new Error("Invalid seed format");
  return parsed;
}

function getAccessToken() {
  const configPath = path.join(os.homedir(), ".config", "configstore", "firebase-tools.json");
  if (!fs.existsSync(configPath)) throw new Error("Firebase CLI not logged in.");
  const config = JSON.parse(fs.readFileSync(configPath, "utf8"));
  const tokens = config.tokens || {};

  // Check if access token is still valid (with 5 min buffer)
  if (tokens.access_token && tokens.expires_at && tokens.expires_at > Date.now() + 300000) {
    return Promise.resolve(tokens.access_token);
  }

  // Refresh the token
  if (!tokens.refresh_token) throw new Error("No refresh token found.");

  const clientId = "563584335869-fgrhgmd47bqnekij5i8b5pr03ho849e6.apps.googleusercontent.com";
  const clientSecret = "j9iVZfS8kkCEFUPaAeJV0sAi";

  return new Promise((resolve, reject) => {
    const postData = `grant_type=refresh_token&client_id=${clientId}&client_secret=${clientSecret}&refresh_token=${tokens.refresh_token}`;
    const req = https.request({
      hostname: "oauth2.googleapis.com",
      path: "/token",
      method: "POST",
      headers: {
        "Content-Type": "application/x-www-form-urlencoded",
        "Content-Length": Buffer.byteLength(postData),
      },
    }, (res) => {
      let body = "";
      res.on("data", (chunk) => body += chunk);
      res.on("end", () => {
        if (res.statusCode !== 200) return reject(new Error(`Token refresh failed: ${body}`));
        const data = JSON.parse(body);
        resolve(data.access_token);
      });
    });
    req.on("error", reject);
    req.write(postData);
    req.end();
  });
}

function toFirestoreValue(val) {
  if (val === null || val === undefined) return { nullValue: null };
  if (typeof val === "string") return { stringValue: val };
  if (typeof val === "number") {
    if (Number.isInteger(val)) return { integerValue: String(val) };
    return { doubleValue: val };
  }
  if (typeof val === "boolean") return { booleanValue: val };
  if (Array.isArray(val)) {
    return { arrayValue: { values: val.map(v => toFirestoreValue(v)) } };
  }
  if (typeof val === "object") {
    const fields = {};
    for (const [k, v] of Object.entries(val)) {
      fields[k] = toFirestoreValue(v);
    }
    return { mapValue: { fields } };
  }
  return { stringValue: String(val) };
}

function toFirestoreDoc(collectionName, docId, data) {
  const fields = {};
  for (const [key, value] of Object.entries(data)) {
    fields[key] = toFirestoreValue(value);
  }
  return {
    name: `projects/${PROJECT_ID}/databases/(default)/documents/${collectionName}/${docId}`,
    fields,
  };
}

function firestoreRequest(method, urlPath, accessToken, body = null) {
  return new Promise((resolve, reject) => {
    const url = new URL(urlPath.startsWith("http") ? urlPath : FIRESTORE_BASE + urlPath);
    const options = {
      hostname: url.hostname,
      path: url.pathname + url.search,
      method,
      headers: {
        Authorization: `Bearer ${accessToken}`,
        "Content-Type": "application/json",
      },
    };

    const req = https.request(options, (res) => {
      let body = "";
      res.on("data", (chunk) => body += chunk);
      res.on("end", () => {
        if (res.statusCode >= 400) {
          return reject(new Error(`HTTP ${res.statusCode}: ${body.substring(0, 300)}`));
        }
        resolve(body ? JSON.parse(body) : {});
      });
    });
    req.on("error", reject);
    if (body) req.write(JSON.stringify(body));
    req.end();
  });
}

async function batchWrite(accessToken, writes) {
  // Firestore batch write API: max 500 operations
  const CHUNK_SIZE = 500;
  for (let i = 0; i < writes.length; i += CHUNK_SIZE) {
    const chunk = writes.slice(i, i + CHUNK_SIZE);
    const body = { writes: chunk };
    await firestoreRequest(
      "POST",
      `https://firestore.googleapis.com/v1/projects/${PROJECT_ID}/databases/(default)/documents:batchWrite`,
      accessToken,
      body
    );
  }
}

function printPlan(seed, only) {
  const collections = Object.keys(seed.collections).filter(n => only ? only.has(n) : true).sort();
  let total = 0;
  console.log("\nSeed plan");
  console.log("---------");
  for (const name of collections) {
    const rows = seed.collections[name] || [];
    total += rows.length;
    console.log(`${name.padEnd(24)} ${String(rows.length).padStart(4)} docs`);
  }
  console.log("---------");
  console.log(`Total documents: ${total}\n`);
  return { collections, total };
}

async function main() {
  const args = parseArgs(process.argv);
  if (!args.file) { console.error("Usage: --file <path>"); process.exit(1); }

  const seed = loadSeed(args.file);
  const { collections, total } = printPlan(seed, args.only);

  if (total === 0) { console.log("Nothing to seed."); return; }
  if (args.dryRun) { console.log("Dry run only. No writes performed."); return; }

  console.log("Authenticating with Firebase CLI credentials...");
  const accessToken = await getAccessToken();
  console.log("✅ Authenticated successfully\n");

  console.log(`Seeding to project: ${PROJECT_ID}\n`);

  let totalWrites = 0;
  for (const collectionName of collections) {
    const docs = seed.collections[collectionName] || [];

    const writes = docs.map(row => ({
      update: toFirestoreDoc(collectionName, row.id, row.data || {}),
    }));

    await batchWrite(accessToken, writes);
    totalWrites += docs.length;
    console.log(`✅ Seeded ${collectionName}: ${docs.length} docs`);
  }

  console.log(`\n🎉 Completed. Total written: ${totalWrites}`);
}

main().catch(error => {
  console.error("❌ Seed failed:", error.message);
  process.exitCode = 1;
});
