#!/usr/bin/env node

/*
 * Firestore seeding utility using Firebase CLI stored credentials.
 * Reads the refresh token from ~/.config/configstore/firebase-tools.json
 * and initializes firebase-admin with Google OAuth2 credentials.
 *
 * Usage:
 *   node scripts/seed-with-cli-auth.js --file ./seed-data/image-extracted-seed.json
 *   node scripts/seed-with-cli-auth.js --file ./seed-data/image-extracted-seed.json --dry-run
 */

const fs = require("fs");
const path = require("path");
const os = require("os");
const admin = require("firebase-admin");
const { GoogleAuth } = require("google-auth-library");

const BATCH_LIMIT = 400;
const PROJECT_ID = "my-project-1588445621041";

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

function getFirebaseCliCredential() {
  const configPath = path.join(os.homedir(), ".config", "configstore", "firebase-tools.json");
  if (!fs.existsSync(configPath)) throw new Error("Firebase CLI not logged in. Run 'firebase login' first.");

  const config = JSON.parse(fs.readFileSync(configPath, "utf8"));

  let tokens;
  if (config.tokens) tokens = config.tokens;
  else if (config.user && config.user.tokens) tokens = config.user.tokens;

  if (!tokens || !tokens.refresh_token) throw new Error("No refresh token found in Firebase CLI config.");

  return admin.credential.refreshToken({
    type: "authorized_user",
    client_id: tokens.client_id || "563584335869-fgrhgmd47bqnekij5i8b5pr03ho849e6.apps.googleusercontent.com",
    client_secret: tokens.client_secret || "j9iVZfS8kkCEFUPaAeJV0sAi",
    refresh_token: tokens.refresh_token,
  });
}

function initFirestore() {
  if (!admin.apps.length) {
    const credential = getFirebaseCliCredential();
    admin.initializeApp({ projectId: PROJECT_ID, credential });
  }
  return admin.firestore();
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

async function writeCollection(db, collectionName, docs) {
  let writes = 0;
  for (let i = 0; i < docs.length; i += BATCH_LIMIT) {
    const chunk = docs.slice(i, i + BATCH_LIMIT);
    const batch = db.batch();
    for (const row of chunk) {
      if (!row || typeof row !== "object") continue;
      if (!row.id || typeof row.id !== "string") throw new Error(`Missing id in ${collectionName}`);
      batch.set(db.collection(collectionName).doc(row.id), row.data || {}, { merge: true });
      writes++;
    }
    await batch.commit();
  }
  return writes;
}

async function main() {
  const args = parseArgs(process.argv);
  if (!args.file) { console.error("Usage: --file <path>"); process.exit(1); }

  const seed = loadSeed(args.file);
  const { collections, total } = printPlan(seed, args.only);

  if (total === 0) { console.log("Nothing to seed."); return; }
  if (args.dryRun) { console.log("Dry run only. No writes performed."); return; }

  const db = initFirestore();
  console.log(`Seeding to project: ${PROJECT_ID}\n`);

  let totalWrites = 0;
  for (const collectionName of collections) {
    const docs = seed.collections[collectionName] || [];
    const count = await writeCollection(db, collectionName, docs);
    totalWrites += count;
    console.log(`✅ Seeded ${collectionName}: ${count} docs`);
  }
  console.log(`\n🎉 Completed. Total written: ${totalWrites}`);
}

main().catch(error => {
  console.error("❌ Seed failed:", error.message);
  process.exitCode = 1;
});
