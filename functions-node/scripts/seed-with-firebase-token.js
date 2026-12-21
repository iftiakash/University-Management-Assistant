#!/usr/bin/env node

/*
 * Firestore seeding utility using Firebase CLI credentials.
 *
 * Usage:
 *   node scripts/seed-with-firebase-token.js --file ./seed-data/image-extracted-seed.json
 *   node scripts/seed-with-firebase-token.js --file ./seed-data/image-extracted-seed.json --dry-run
 *
 * Auth:
 *   Uses firebase-admin with ADC from the Firebase CLI token file
 */

const fs = require("fs");
const path = require("path");
const os = require("os");
const admin = require("firebase-admin");

const BATCH_LIMIT = 400;
const PROJECT_ID = "my-project-1588445621041";

function parseArgs(argv) {
  const args = {
    file: "./seed-data/image-extracted-seed.json",
    only: null,
    dryRun: false,
  };

  for (let i = 2; i < argv.length; i += 1) {
    const key = argv[i];
    const next = argv[i + 1];
    if (key === "--file" && next) {
      args.file = next;
      i += 1;
    } else if (key === "--only" && next) {
      args.only = new Set(next.split(",").map((x) => x.trim()).filter(Boolean));
      i += 1;
    } else if (key === "--dry-run") {
      args.dryRun = true;
    } else {
      throw new Error(`Unknown argument: ${key}`);
    }
  }

  return args;
}

function loadSeed(filePath) {
  const resolved = path.isAbsolute(filePath) ? filePath : path.resolve(process.cwd(), filePath);
  const raw = fs.readFileSync(resolved, "utf8");
  const parsed = JSON.parse(raw);
  if (!parsed.collections || typeof parsed.collections !== "object") {
    throw new Error("Invalid seed format: missing 'collections' object");
  }
  return parsed;
}

function getFirebaseToken() {
  // Try to read firebase config.json which contains the refresh token
  const configDir = path.join(os.homedir(), ".config", "configstore");
  const firebaseToolsPath = path.join(configDir, "firebase-tools.json");

  if (fs.existsSync(firebaseToolsPath)) {
    const config = JSON.parse(fs.readFileSync(firebaseToolsPath, "utf8"));
    if (config.tokens && config.tokens.refresh_token) {
      return config.tokens.refresh_token;
    }
    // Newer format
    if (config.user && config.user.tokens && config.user.tokens.refresh_token) {
      return config.user.tokens.refresh_token;
    }
  }
  return null;
}

function initFirestore() {
  if (!admin.apps.length) {
    // Try with project ID and let ADC / env handle it
    admin.initializeApp({
      projectId: PROJECT_ID,
      credential: admin.credential.applicationDefault(),
    });
  }
  return admin.firestore();
}

function printPlan(seed, only) {
  const collections = Object.keys(seed.collections)
    .filter((name) => (only ? only.has(name) : true))
    .sort();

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
      if (!row.id || typeof row.id !== "string") {
        throw new Error(`Collection '${collectionName}' contains a row without valid id`);
      }
      const data = row.data || {};
      const ref = db.collection(collectionName).doc(row.id);
      batch.set(ref, data, { merge: true });
      writes += 1;
    }
    await batch.commit();
  }
  return writes;
}

async function main() {
  const args = parseArgs(process.argv);
  const seed = loadSeed(args.file);
  const { collections, total } = printPlan(seed, args.only);

  if (total === 0) {
    console.log("Nothing to seed. Exiting.");
    return;
  }

  if (args.dryRun) {
    console.log("Dry run only. No writes performed.");
    return;
  }

  const db = initFirestore();

  console.log("Starting Firestore writes...\n");
  let totalWrites = 0;
  for (const collectionName of collections) {
    const docs = seed.collections[collectionName] || [];
    const count = await writeCollection(db, collectionName, docs);
    totalWrites += count;
    console.log(`✅ Seeded ${collectionName}: ${count} docs`);
  }

  console.log(`\n🎉 Completed. Total written: ${totalWrites}`);
}

main().catch((error) => {
  console.error("Seed failed:", error.message);
  process.exitCode = 1;
});
