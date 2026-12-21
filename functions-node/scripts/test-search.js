#!/usr/bin/env node
/**
 * Test the searchKnowledge Cloud Function.
 * Usage: node scripts/test-search.js "query text"
 */
const https = require("https");
const fs = require("fs");
const path = require("path");
const os = require("os");

const query = process.argv[2] || "when does the bus leave on monday?";
console.log("Testing query:", query, "\n");

const configPath = path.join(os.homedir(), ".config", "configstore", "firebase-tools.json");
const config = JSON.parse(fs.readFileSync(configPath, "utf8"));
const refreshToken = config.tokens.refresh_token;

function getAccessToken() {
  return new Promise((resolve, reject) => {
    const postData = `grant_type=refresh_token&client_id=563584335869-fgrhgmd47bqnekij5i8b5pr03ho849e6.apps.googleusercontent.com&client_secret=j9iVZfS8kkCEFUPaAeJV0sAi&refresh_token=${refreshToken}`;
    const req = https.request({
      hostname: "oauth2.googleapis.com",
      path: "/token",
      method: "POST",
      headers: { "Content-Type": "application/x-www-form-urlencoded" },
    }, (res) => {
      let body = "";
      res.on("data", c => body += c);
      res.on("end", () => resolve(JSON.parse(body).access_token));
    });
    req.on("error", reject);
    req.write(postData);
    req.end();
  });
}

function getServiceUrl(accessToken) {
  return new Promise((resolve, reject) => {
    const req = https.request({
      hostname: "run.googleapis.com",
      path: "/v2/projects/my-project-1588445621041/locations/asia-south1/services/searchknowledge",
      method: "GET",
      headers: { "Authorization": "Bearer " + accessToken },
    }, (res) => {
      let body = "";
      res.on("data", c => body += c);
      res.on("end", () => {
        try {
          const data = JSON.parse(body);
          resolve(data.uri || null);
        } catch {
          resolve(null);
        }
      });
    });
    req.on("error", reject);
    req.end();
  });
}

function callFunction(serviceUrl) {
  return new Promise((resolve, reject) => {
    const url = new URL(serviceUrl);
    const body = JSON.stringify({ data: { query } });
    const req = https.request({
      hostname: url.hostname,
      path: "/",
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        "Content-Length": Buffer.byteLength(body),
      },
    }, (res) => {
      let data = "";
      res.on("data", c => data += c);
      res.on("end", () => {
        console.log("HTTP Status:", res.statusCode);
        try {
          resolve(JSON.parse(data));
        } catch {
          resolve(data);
        }
      });
    });
    req.on("error", reject);
    req.write(body);
    req.end();
  });
}

async function main() {
  const accessToken = await getAccessToken();
  
  // Get the Cloud Run service URL
  const serviceUrl = await getServiceUrl(accessToken);
  if (!serviceUrl) {
    console.log("Could not find Cloud Run service URL. Trying default...");
  }
  
  const url = serviceUrl || "https://searchknowledge-yv7rz5rdha-el.a.run.app";
  console.log("Service URL:", url);
  
  const result = await callFunction(url);
  if (typeof result === "string") {
    console.log("Response:", result.substring(0, 500));
    return;
  }
  
  if (result.result && result.result.results) {
    console.log(`\nFound ${result.result.results.length} results:\n`);
    result.result.results.forEach((r, i) => {
      console.log(`--- Result ${i + 1} ---`);
      console.log(`Category: ${r.category}`);
      console.log(`Text: ${r.text.substring(0, 150)}...\n`);
    });
  } else if (result.error) {
    console.log("Error:", JSON.stringify(result.error, null, 2));
  } else {
    console.log("Response:", JSON.stringify(result, null, 2).substring(0, 500));
  }
}

main().catch(err => console.error("Error:", err.message));
