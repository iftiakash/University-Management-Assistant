require("dotenv").config({ path: "../local.properties" });
const fs = require("fs");
const path = require("path");
const os = require("os");
const https = require("https");

const OPENAI_API_KEY = process.env.OPENAI_API_KEY;
if (!OPENAI_API_KEY) {
  console.error("Missing OPENAI_API_KEY. Please set it in local.properties");
  process.exit(1);
}

const PROJECT_ID = "my-project-1588445621041";
const COLLECTION = "directory_members";

const TYPES = ["faculty", "staff", "officers", "executive"];
const BASE_URL = "https://api.diu.ac/public";

const NAME_KEYS = ["name", "full_name", "faculty_name", "teacher_name", "employee_name"];
const DESIGNATION_KEYS = ["designation", "title", "position", "job_title"];
const DEPARTMENT_KEYS = ["department", "department_name", "dept", "dept_name", "faculty"];
const EMAIL_KEYS = ["email", "mail", "office_email", "university_email"];
const PHONE_KEYS = ["phone_no", "phone", "mobile", "contact", "contact_no", "phone_number"];
const SLUG_KEYS = ["slug_name", "slugName"];
const PHOTO_KEYS = ["profile_photo_file", "profilePhotoFile", "profile_photo", "photo"];

function readAny(obj, keys) {
  for (const k of keys) {
    if (obj[k] != null) {
      const val = String(obj[k]).trim();
      if (val !== "" && val !== "null") return val;
    }
  }
  const nested = obj.personalInformation || obj.personal_information || obj.contact;
  if (nested) {
    for (const k of keys) {
      if (nested[k] != null) {
        const val = String(nested[k]).trim();
        if (val !== "" && val !== "null") return val;
      }
    }
  }
  return "";
}

function findArrays(obj, depth = 0, sink = []) {
  if (depth > 3 || !obj) return sink;
  if (Array.isArray(obj)) {
    if (obj.length > 0 && typeof obj[0] === "object") sink.push(obj);
  } else if (typeof obj === "object") {
    if (obj.data && Array.isArray(obj.data)) {
      if (obj.data.length > 0 && typeof obj.data[0] === "object") sink.push(obj.data);
    }
    for (const key of Object.keys(obj)) {
      findArrays(obj[key], depth + 1, sink);
    }
  }
  return sink;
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
        try {
            resolve(JSON.parse(data));
        } catch {
            resolve(data);
        }
      });
    });
    req.on("error", reject);
    if (body) req.write(JSON.stringify(body));
    req.end();
  });
}

function fetchJson(url) {
    return httpsRequest("GET", url, {});
}

async function getEmbedding(text) {
  const data = await httpsRequest("POST", "https://api.openai.com/v1/embeddings", {
    Authorization: `Bearer ${OPENAI_API_KEY}`,
  }, {
    model: "text-embedding-3-small",
    input: text,
  });
  return data.data[0].embedding;
}

function slugify(name) {
  return name.toLowerCase().replace(/[^a-z0-9]+/g, ".").replace(/^\.+|\.+$/g, "");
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

function toFirestoreVectorValue(embedding) {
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

function toFirestoreString(val) {
   return { stringValue: val };
}

async function writeDocument(docId, record, embedding, accessToken) {
  const url = `https://firestore.googleapis.com/v1/projects/${PROJECT_ID}/databases/(default)/documents/${COLLECTION}?documentId=${docId}`;
  
  const fields = {
      name: toFirestoreString(record.name),
      slugName: toFirestoreString(record.slugName),
      designation: toFirestoreString(record.designation),
      department: toFirestoreString(record.department),
      email: toFirestoreString(record.email),
      phone: toFirestoreString(record.phone),
      profilePhotoUrl: toFirestoreString(record.profilePhotoUrl),
      type: toFirestoreString(record.type),
      embedding: toFirestoreVectorValue(embedding)
  };
  
  const body = { fields };
  
  // POST creates it, or PATCH to update
  // Since we might overwrite, let's just PATCH by full URL
  const patchUrl = `https://firestore.googleapis.com/v1/projects/${PROJECT_ID}/databases/(default)/documents/${COLLECTION}/${docId}`;
  
  try {
      await httpsRequest("PATCH", patchUrl, { Authorization: `Bearer ${accessToken}` }, body);
  } catch(e) {
      // If NOT_FOUND, then POST to create
      if(e.message.includes("404")) {
          await httpsRequest("POST", url, { Authorization: `Bearer ${accessToken}` }, body);
      } else {
          throw e;
      }
  }
}

async function main() {
  const isDryRun = process.argv.includes("--dry-run");
  let totalRecords = 0;
  
  console.log("Authenticating with Firebase CLI...");
  const accessToken = await getFirebaseAccessToken();
  console.log("✅ Authenticated\n");
  
  for (const type of TYPES) {
    console.log(`\nFetching ${type} from ${BASE_URL}/${type}...`);
    const json = await fetchJson(`${BASE_URL}/${type}`);
    if (!json) {
      console.log(`Failed to fetch or parse ${type}`);
      continue;
    }
    
    let arrays = findArrays(json);
    let rawRecords = [];
    arrays.forEach(arr => rawRecords.push(...arr));
    
    const seenIds = new Set();
    const batchData = [];
    
    for (const item of rawRecords) {
      const name = readAny(item, NAME_KEYS);
      if (!name) continue;
      
      let slug = readAny(item, SLUG_KEYS);
      if (!slug) slug = slugify(name);
      
      const docId = `${type}_${slug}`; 
      if (seenIds.has(docId)) continue;
      seenIds.add(docId);
      
      const designation = readAny(item, DESIGNATION_KEYS);
      const department = readAny(item, DEPARTMENT_KEYS);
      const email = readAny(item, EMAIL_KEYS);
      const phone = readAny(item, PHONE_KEYS);
      let profilePhotoUrl = readAny(item, PHOTO_KEYS);
      
      if (profilePhotoUrl && !profilePhotoUrl.startsWith("http")) {
        profilePhotoUrl = `https://api.diu.ac/${profilePhotoUrl.replace(/^\//, "")}`;
      }
      
      const record = {
        name,
        slugName: slug,
        designation,
        department,
        email,
        phone,
        profilePhotoUrl,
        type
      };
      
      const parts = [`Employee Type: ${type}`, `Name: ${name}`];
      if (designation) parts.push(`Designation: ${designation}`);
      if (department) parts.push(`Department: ${department}`);
      if (phone) parts.push(`Phone: ${phone}`);
      if (email) parts.push(`Email: ${email}`);
      const searchText = parts.join(". ");
      
      batchData.push({ id: docId, record, searchText });
    }
    
    console.log(`Found ${batchData.length} unique records for ${type}. Generating embeddings...`);
    
    for (let i = 0; i < batchData.length; i++) {
        const data = batchData[i];
        if (i > 0 && i % 50 === 0) console.log(`Processed ${i}/${batchData.length}...`);
        
        try {
            const vector = await getEmbedding(data.searchText);
            
            if (!isDryRun) {
                await writeDocument(data.id, data.record, vector, accessToken);
            }
        } catch (e) {
            console.error(`Failed to embed ${data.id}:`, e.message);
        }
        await new Promise(r => setTimeout(r, 100)); // sleep briefly to avoid ratelimit
    }
    totalRecords += batchData.length;
    console.log(`Completed ${type}.`);
  }
  
  if (isDryRun) {
      console.log(`\nDry run completed! Would have written ${totalRecords} records.`);
  } else {
      console.log(`\nSuccessfully ingested ${totalRecords} directory members into Firestore!`);
  }
}

main().catch(console.error);
