import { initializeApp } from "https://www.gstatic.com/firebasejs/12.0.0/firebase-app.js";
import {
  getAuth,
  signInWithEmailAndPassword,
  signOut,
  onAuthStateChanged,
} from "https://www.gstatic.com/firebasejs/12.0.0/firebase-auth.js";
import {
  getFirestore,
  doc,
  getDoc,
  setDoc,
  serverTimestamp,
  collection,
  getDocs,
  limit,
  query,
} from "https://www.gstatic.com/firebasejs/12.0.0/firebase-firestore.js";
import { firebaseConfig } from "./firebase-config.js";

const app = initializeApp(firebaseConfig);
const auth = getAuth(app);
const db = getFirestore(app);

const authCard = document.getElementById("auth-card");
const adminCard = document.getElementById("admin-card");
const viewerCard = document.getElementById("viewer-card");
const authMessage = document.getElementById("auth-message");
const adminMessage = document.getElementById("admin-message");
const sessionInfo = document.getElementById("session-info");

const tabs = document.querySelectorAll("#tabs button");
const tabContents = document.querySelectorAll(".tab-content");

tabs.forEach((btn) => {
  btn.addEventListener("click", () => {
    tabs.forEach((b) => b.classList.remove("active"));
    btn.classList.add("active");
    const tab = btn.dataset.tab;
    tabContents.forEach((pane) => {
      pane.classList.toggle("active", pane.id === `tab-${tab}`);
    });
  });
});

function showMessage(node, text, isError = false) {
  node.textContent = text;
  node.classList.toggle("error", isError);
}

function normalizeId(value) {
  return value
    .toLowerCase()
    .trim()
    .replace(/[^a-z0-9]+/g, "_")
    .replace(/^_+|_+$/g, "");
}

async function requireStaffRole(user) {
  const snap = await getDoc(doc(db, "users", user.uid));
  const role = (snap.data()?.role || "STUDENT").toUpperCase();
  return role === "TEACHER" || role === "ADMIN";
}

document.getElementById("login-form").addEventListener("submit", async (e) => {
  e.preventDefault();
  showMessage(authMessage, "Signing in...");

  const email = document.getElementById("email").value.trim();
  const password = document.getElementById("password").value;

  try {
    await signInWithEmailAndPassword(auth, email, password);
  } catch (error) {
    showMessage(authMessage, error.message, true);
  }
});

document.getElementById("logout-btn").addEventListener("click", async () => {
  await signOut(auth);
});

onAuthStateChanged(auth, async (user) => {
  if (!user) {
    authCard.classList.remove("hidden");
    adminCard.classList.add("hidden");
    viewerCard.classList.add("hidden");
    sessionInfo.textContent = "Not signed in";
    showMessage(authMessage, "");
    return;
  }

  try {
    const allowed = await requireStaffRole(user);
    if (!allowed) {
      showMessage(authMessage, "Access denied. This panel requires TEACHER or ADMIN role.", true);
      await signOut(auth);
      return;
    }

    authCard.classList.add("hidden");
    adminCard.classList.remove("hidden");
    viewerCard.classList.remove("hidden");
    sessionInfo.textContent = `${user.email} signed in`;
    showMessage(authMessage, "Authenticated successfully.");
    await refreshViewer();
  } catch (error) {
    showMessage(authMessage, error.message, true);
  }
});

async function saveDocument(collectionName, docId, payload) {
  const data = {
    ...payload,
    updatedAt: serverTimestamp(),
  };
  await setDoc(doc(db, collectionName, docId), data, { merge: true });
  showMessage(adminMessage, `Saved ${collectionName}/${docId}`);
  await refreshViewer();
}

function wireSimpleForm(formId, builder) {
  const form = document.getElementById(formId);
  form.addEventListener("submit", async (e) => {
    e.preventDefault();
    try {
      const { collectionName, docId, data } = builder();
      await saveDocument(collectionName, docId, data);
      form.reset();
    } catch (error) {
      showMessage(adminMessage, error.message, true);
    }
  });
}

wireSimpleForm("notice-form", () => {
  const title = document.getElementById("notice-title").value.trim();
  const audience = document.getElementById("notice-audience").value;
  const date = document.getElementById("notice-date").value;
  const source = document.getElementById("notice-source").value.trim();
  const sourceUrl = document.getElementById("notice-url").value.trim();
  const docId = `notice_${date.replaceAll("-", "")}_${normalizeId(title).slice(0, 24)}`;

  return {
    collectionName: "recent_notifications",
    docId,
    data: {
      title,
      audience,
      date,
      source,
      sourceUrl,
      verified: true,
      ingestedAt: serverTimestamp(),
    },
  };
});

wireSimpleForm("deadline-form", () => {
  const title = document.getElementById("deadline-title").value.trim();
  const category = document.getElementById("deadline-category").value.trim();
  const date = document.getElementById("deadline-date").value;
  const status = document.getElementById("deadline-status").value;
  const audience = document.getElementById("deadline-audience").value;
  const docId = `dl_${date.replaceAll("-", "")}_${normalizeId(title).slice(0, 22)}`;

  return {
    collectionName: "deadlines",
    docId,
    data: {
      title,
      category,
      date,
      status,
      audience,
      reminderDays: [7, 3, 1],
      priority: "medium",
      userId: "",
    },
  };
});

wireSimpleForm("routine-form", () => {
  const department = document.getElementById("routine-dept").value.trim().toUpperCase();
  const batch = document.getElementById("routine-batch").value.trim();
  const section = document.getElementById("routine-section").value.trim() || "A";
  const day = document.getElementById("routine-day").value.trim();
  const time = document.getElementById("routine-time").value.trim();
  const courseCode = document.getElementById("routine-code").value.trim().toUpperCase();
  const courseTitle = document.getElementById("routine-title").value.trim();
  const room = document.getElementById("routine-room").value.trim();
  const docId = `${normalizeId(department)}_${normalizeId(batch)}_${normalizeId(day)}_${normalizeId(courseCode)}`;

  return {
    collectionName: "class_routines",
    docId,
    data: { department, batch, section, day, time, courseCode, courseTitle, room },
  };
});

wireSimpleForm("exam-form", () => {
  const term = document.getElementById("exam-term").value.trim();
  const examType = document.getElementById("exam-type").value.trim();
  const batch = document.getElementById("exam-batch").value.trim();
  const day = document.getElementById("exam-day").value.trim();
  const date = document.getElementById("exam-date").value;
  const time = document.getElementById("exam-time").value.trim();
  const courseCode = document.getElementById("exam-code").value.trim().toUpperCase();
  const courseTitle = document.getElementById("exam-title").value.trim();
  const room = document.getElementById("exam-room").value.trim();
  const docId = `${normalizeId(batch)}_${normalizeId(courseCode)}_${date.replaceAll("-", "")}`;

  return {
    collectionName: "exam_schedules",
    docId,
    data: { term, examType, batch, day, date, time, courseCode, courseTitle, room },
  };
});

wireSimpleForm("bus-form", () => {
  const day = document.getElementById("bus-day").value.trim();
  const departure = document.getElementById("bus-departure").value.trim();
  const route = document.getElementById("bus-route").value.trim();
  const pickupPoint = document.getElementById("bus-pickup").value.trim();
  const destination = document.getElementById("bus-destination").value.trim();
  const busNo = document.getElementById("bus-no").value.trim();
  const docId = `${normalizeId(day)}_${normalizeId(route)}_${normalizeId(departure)}`;

  return {
    collectionName: "bus_schedules",
    docId,
    data: { day, departure, route, pickupPoint, destination, busNo },
  };
});

wireSimpleForm("faculty-form", () => {
  const name = document.getElementById("faculty-name").value.trim();
  const designation = document.getElementById("faculty-designation").value.trim();
  const department = document.getElementById("faculty-dept").value.trim();
  const email = document.getElementById("faculty-email").value.trim();
  const phone = document.getElementById("faculty-phone").value.trim();
  const officeRoom = document.getElementById("faculty-room").value.trim();
  const profileUrl = document.getElementById("faculty-url").value.trim();
  const docId = normalizeId(name) || `faculty_${Date.now()}`;

  return {
    collectionName: "faculty_profiles",
    docId,
    data: {
      name,
      designation,
      department,
      email,
      phone,
      officeRoom,
      profileUrl,
      biography: "",
      personalInformation: {},
      education: [],
      researchInterests: [],
      publications: [],
      status: "active",
    },
  };
});

wireSimpleForm("ticket-form", () => {
  const ticketNo = document.getElementById("ticket-no").value.trim();
  const studentId = document.getElementById("ticket-student").value.trim();
  const title = document.getElementById("ticket-title").value.trim();
  const department = document.getElementById("ticket-dept").value.trim();
  const category = document.getElementById("ticket-category").value.trim();
  const status = document.getElementById("ticket-status").value;
  const etaDate = document.getElementById("ticket-eta").value;
  const docId = `srv_${Date.now()}`;

  return {
    collectionName: "service_tickets",
    docId,
    data: {
      ticketNo,
      studentId,
      title,
      department,
      category,
      status,
      priority: "medium",
      etaDate,
      createdAt: serverTimestamp(),
    },
  };
});

wireSimpleForm("json-form", () => {
  const collectionName = document.getElementById("json-collection").value.trim();
  const docId = document.getElementById("json-doc-id").value.trim();
  const raw = document.getElementById("json-body").value.trim();
  let data = {};
  try {
    data = JSON.parse(raw);
  } catch (error) {
    throw new Error("Invalid JSON body.");
  }
  return { collectionName, docId, data };
});

const viewerCollection = document.getElementById("viewer-collection");
const viewerOutput = document.getElementById("viewer-output");

document.getElementById("refresh-viewer").addEventListener("click", refreshViewer);
viewerCollection.addEventListener("change", refreshViewer);

async function refreshViewer() {
  if (!auth.currentUser) return;
  const target = viewerCollection.value;
  viewerOutput.textContent = `Loading ${target} ...`;

  try {
    const snapshot = await getDocs(query(collection(db, target), limit(20)));
    const rows = snapshot.docs.map((d) => ({ id: d.id, ...d.data() }));
    viewerOutput.textContent = JSON.stringify(rows, null, 2);
  } catch (error) {
    viewerOutput.textContent = error.message;
  }
}
