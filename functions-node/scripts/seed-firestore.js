#!/usr/bin/env node

/*
 * Firestore seeding utility for Campusly.
 *
 * Usage:
 *   node scripts/seed-firestore.js --file ./seed-data/firestore-seed.json
 *   node scripts/seed-firestore.js --file ./seed-data/firestore-seed.json --dry-run
 *   node scripts/seed-firestore.js --file ./seed-data/firestore-seed.json --only class_routines,exam_schedules
 *
 * Auth:
 *   - Set GOOGLE_APPLICATION_CREDENTIALS to a Firebase service account JSON
 *   - or run within environment with application default credentials
 */

const fs = require("fs");
const path = require("path");
const admin = require("firebase-admin");

const BATCH_LIMIT = 400;

function parseArgs(argv) {
  const args = {
    file: "./seed-data/firestore-seed.json",
    only: null,
    dryRun: false,
    projectId: process.env.GCLOUD_PROJECT || process.env.FIREBASE_CONFIG_PROJECT_ID || "",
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
    } else if (key === "--project" && next) {
      args.projectId = next.trim();
      i += 1;
    } else if (key === "--dry-run") {
      args.dryRun = true;
    } else {
      throw new Error(`Unknown argument: ${key}`);
    }
  }

  return args;
}

function resolveSeedFile(inputPath) {
  if (path.isAbsolute(inputPath)) return inputPath;
  return path.resolve(process.cwd(), inputPath);
}

function loadSeed(filePath) {
  const raw = fs.readFileSync(filePath, "utf8");
  const parsed = JSON.parse(raw);
  if (!parsed.collections || typeof parsed.collections !== "object") {
    throw new Error("Invalid seed format: missing 'collections' object");
  }
  return parsed;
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

function initFirestore(projectId) {
  if (!admin.apps.length) {
    const config = {};
    if (projectId) config.projectId = projectId;
    admin.initializeApp(config);
  }
  return admin.firestore();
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
  const seedPath = resolveSeedFile(args.file);
  const seed = loadSeed(seedPath);
  const { collections, total } = printPlan(seed, args.only);

  if (total === 0) {
    console.log("Nothing to seed. Exiting.");
    return;
  }

  if (args.dryRun) {
    console.log("Dry run only. No writes performed.");
    return;
  }

  const db = initFirestore(args.projectId);

  console.log("Starting Firestore writes...\n");
  let totalWrites = 0;
  for (const collectionName of collections) {
    const docs = seed.collections[collectionName] || [];
    const count = await writeCollection(db, collectionName, docs);
    totalWrites += count;
    console.log(`Seeded ${collectionName}: ${count} docs`);
  }

  console.log(`\nCompleted. Total written: ${totalWrites}`);
}

main().catch((error) => {
  console.error("Seed failed:", error.message);
  process.exitCode = 1;
});
