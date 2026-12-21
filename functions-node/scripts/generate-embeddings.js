#!/usr/bin/env node

/**
 * Generate vector embeddings for all knowledge_chunks in Firestore
 * using OpenAI text-embedding-3-small (1536 dimensions).
 *
 * Usage:
 *   OPENAI_API_KEY=sk-... node scripts/generate-embeddings.js
 *   OPENAI_API_KEY=sk-... node scripts/generate-embeddings.js --dry-run
 *
 * Reads the API key from:
 *   1. OPENAI_API_KEY env var
 *   2. ../../local.properties file (OPENAI_API_KEY=...)
 */

const fs = require("fs");
const path = require("path");
const os = require("os");
const https = require("https");

const PROJECT_ID = "my-project-1588445621041";
const COLLECTION = "knowledge_chunks";
const MODEL = "text-embedding-3-small"; // 1536 dimensions
const FIRESTORE_BASE = `https://firestore.googleapis.com/v1/projects/${PROJECT_ID}/databases/(default)/documents`;
const DRY_RUN = process.argv.includes("--dry-run");

function getOpenAiKey() {
  if (process.env.OPENAI_API_KEY) return process.env.OPENAI_API_KEY;
  // Try reading from local.properties
  const localPropsPath = path.join(__dirname, "..", "..", "local.properties");
  if (fs.existsSync(localPropsPath)) {
    const content = fs.readFileSync(localPropsPath, "utf8");
    const match = content.match(/OPENAI_API_KEY\s*=\s*(.+)/);
    if (match) return match[1].trim();
  }
  throw new Error("No OPENAI_API_KEY found");
}

function getFirebaseAccessToken() {
  const configPath = path.join(os.homedir(), ".config", "configstore", "firebase-tools.json");
  if (!fs.existsSync(configPath)) throw new Error("Firebase CLI not logged in.");
  const config = JSON.parse(fs.readFileSync(configPath, "utf8"));
  const tokens = config.tokens || {};

  if (tokens.access_token && tokens.expires_at && tokens.expires_at > Date.now() + 300000) {
    return Promise.resolve(tokens.access_token);
  }

  if (!tokens.refresh_token) throw new Error("No refresh token found.");
  const clientId = "563584335869-fgrhgmd47bqnekij5i8b5pr03ho849e6.apps.googleusercontent.com";
  const clientSecret = "j9iVZfS8kkCEFUPaAeJV0sAi";

  return new Promise((resolve, reject) => {
    const postData = `grant_type=refresh_token&client_id=${clientId}&client_secret=${clientSecret}&refresh_token=${tokens.refresh_token}`;
    const req = https.request({
      hostname: "oauth2.googleapis.com",
      path: "/token",
      method: "POST",
      headers: { "Content-Type": "application/x-www-form-urlencoded", "Content-Length": Buffer.byteLength(postData) },
    }, (res) => {
      let body = "";
      res.on("data", c => body += c);
      res.on("end", () => {
        if (res.statusCode !== 200) return reject(new Error(`Token refresh failed: ${body}`));
        resolve(JSON.parse(body).access_token);
      });
    });
    req.on("error", reject);
    req.write(postData);
    req.end();
  });
}

function httpsRequest(method, url, headers, body = null) {
  return new Promise((resolve, reject) => {
    const u = new URL(url);
    const opts = {
      hostname: u.hostname,
      path: u.pathname + u.search,
      method,
      headers: { "Content-Type": "application/json", ...headers },
    };
    const req = https.request(opts, (res) => {
      let data = "";
      res.on("data", c => data += c);
      res.on("end", () => {
        if (res.statusCode >= 400) return reject(new Error(`HTTP ${res.statusCode}: ${data.substring(0, 500)}`));
        resolve(JSON.parse(data));
      });
    });
    req.on("error", reject);
    if (body) req.write(JSON.stringify(body));
    req.end();
  });
}

async function listKnowledgeChunks(accessToken) {
  const url = `${FIRESTORE_BASE}/${COLLECTION}?pageSize=100`;
  const data = await httpsRequest("GET", url, { Authorization: `Bearer ${accessToken}` });
  return (data.documents || []).map(doc => {
    const name = doc.name;
    const id = name.split("/").pop();
    const text = doc.fields?.text?.stringValue || "";
    const category = doc.fields?.category?.stringValue || "";
    const hasEmbedding = !!doc.fields?.embedding;
    return { name, id, text, category, hasEmbedding };
  });
}

async function generateEmbedding(text, openAiKey) {
  const data = await httpsRequest("POST", "https://api.openai.com/v1/embeddings", {
    Authorization: `Bearer ${openAiKey}`,
  }, {
    model: MODEL,
    input: text,
  });
  return data.data[0].embedding; // Array of 1536 floats
}

function toFirestoreVectorValue(embedding) {
  // Firestore Vector type: mapValue with __type__ = "__vector__" and value as array of doubleValues
  return {
    mapValue: {
      fields: {
        __type__: { stringValue: "__vector__" },
        value: {
          arrayValue: {
            values: embedding.map(v => ({ doubleValue: v }))
          }
        }
      }
    }
  };
}

async function updateDocumentEmbedding(docName, embedding, accessToken) {
  const url = `https://firestore.googleapis.com/v1/${docName}?updateMask.fieldPaths=embedding`;
  const body = {
    name: docName,
    fields: {
      embedding: toFirestoreVectorValue(embedding),
    }
  };
  return httpsRequest("PATCH", url, { Authorization: `Bearer ${accessToken}` }, body);
}

async function main() {
  const openAiKey = getOpenAiKey();
  console.log(`📋 Model: ${MODEL} (1536 dimensions)`);
  console.log(`📋 Collection: ${COLLECTION}`);
  console.log(`📋 Project: ${PROJECT_ID}`);
  if (DRY_RUN) console.log("🔍 DRY RUN — no writes will be made\n");

  console.log("\nAuthenticating with Firebase CLI...");
  const accessToken = await getFirebaseAccessToken();
  console.log("✅ Authenticated\n");

  console.log("Fetching knowledge chunks...");
  const chunks = await listKnowledgeChunks(accessToken);
  console.log(`Found ${chunks.length} chunks\n`);

  if (chunks.length === 0) {
    console.log("No chunks to process.");
    return;
  }

  let processed = 0;
  let skipped = 0;

  for (const chunk of chunks) {
    if (chunk.hasEmbedding) {
      console.log(`⏭️  ${chunk.id} — already has embedding, skipping`);
      skipped++;
      continue;
    }

    if (!chunk.text || chunk.text.trim().length === 0) {
      console.log(`⚠️  ${chunk.id} — empty text, skipping`);
      skipped++;
      continue;
    }

    console.log(`🔄 ${chunk.id} — generating embedding (${chunk.text.substring(0, 60)}...)`);

    if (DRY_RUN) {
      processed++;
      continue;
    }

    try {
      const embedding = await generateEmbedding(chunk.text, openAiKey);
      console.log(`   → Got ${embedding.length}-dim vector`);

      await updateDocumentEmbedding(chunk.name, embedding, accessToken);
      console.log(`   ✅ Written to Firestore`);
      processed++;

      // Small delay to avoid rate limiting
      await new Promise(r => setTimeout(r, 200));
    } catch (err) {
      console.error(`   ❌ Failed: ${err.message}`);
    }
  }

  console.log(`\n🎉 Done! Processed: ${processed}, Skipped: ${skipped}`);
}

main().catch(err => {
  console.error("❌ Fatal:", err.message);
  process.exitCode = 1;
});
