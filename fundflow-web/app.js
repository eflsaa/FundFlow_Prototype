import { initializeApp } from "https://www.gstatic.com/firebasejs/10.14.1/firebase-app.js";
import {
  getAuth,
  GoogleAuthProvider,
  signInWithPopup,
  signOut,
  onAuthStateChanged,
} from "https://www.gstatic.com/firebasejs/10.14.1/firebase-auth.js";
import {
  getFirestore,
  collection,
  doc,
  getDoc,
  getDocs,
  setDoc,
  updateDoc,
  onSnapshot,
  query,
  where,
  writeBatch,
  serverTimestamp,
} from "https://www.gstatic.com/firebasejs/10.14.1/firebase-firestore.js";
import {
  firebaseConfig,
  DATABASE_ID,
  OFFICER_OFFICIAL_EMAIL,
  OFFICER_EMAILS,
  INACTIVITY_THRESHOLD_DAYS,
  MALAYSIAN_LICENSE_TYPES,
  MALAYSIAN_QUALIFICATIONS,
  APPLICATION_DOC_TYPES,
} from "./firebase-config.js";

// Initialize Firebase & connect to the EXACT named Firestore database used by the Android app
const app = initializeApp(firebaseConfig);
const auth = getAuth(app);
const db = getFirestore(app, DATABASE_ID);

// ---------- DOM & SVG Helpers (XSS-safe: always uses textContent / createElementNS, never raw innerHTML) ----------
function el(tag, attrs = {}, ...children) {
  const node = document.createElement(tag);
  for (const [k, v] of Object.entries(attrs || {})) {
    if (v === null || v === undefined || v === false) continue;
    if (k === "className") node.className = v;
    else if (k.startsWith("on") && typeof v === "function") node.addEventListener(k.slice(2).toLowerCase(), v);
    else if (k === "value") node.value = v;
    else if (k === "disabled") node.disabled = Boolean(v);
    else if (k === "checked") node.checked = Boolean(v);
    else node.setAttribute(k, String(v));
  }
  for (const child of children.flat()) {
    if (child === null || child === undefined || child === false) continue;
    node.appendChild(typeof child === "string" || typeof child === "number" ? document.createTextNode(String(child)) : child);
  }
  return node;
}

function svgEl(tag, attrs = {}, ...children) {
  const node = document.createElementNS("http://www.w3.org/2000/svg", tag);
  for (const [k, v] of Object.entries(attrs || {})) {
    if (v !== null && v !== undefined) node.setAttribute(k, String(v));
  }
  for (const child of children.flat()) {
    if (child) node.appendChild(child);
  }
  return node;
}

function clear(node) {
  while (node.firstChild) node.removeChild(node.firstChild);
}

function brandDots(large = false) {
  return el(
    "div",
    { className: `brand-dots ${large ? "lg" : ""}`, "aria-hidden": "true" },
    el("span", { className: "dot d1" }),
    el("span", { className: "dot d2" }),
    el("span", { className: "dot d3" }),
    el("span", { className: "dot d4" })
  );
}

function userIconSvg() {
  return svgEl(
    "svg",
    { width: "18", height: "18", viewBox: "0 0 24 24", fill: "none", stroke: "currentColor", "stroke-width": "1.9", "stroke-linecap": "round", "stroke-linejoin": "round" },
    svgEl("circle", { cx: "12", cy: "8", r: "4" }),
    svgEl("path", { d: "M4 20c1.5-4 14.5-4 16 0" })
  );
}

function lockIconSvg() {
  return svgEl(
    "svg",
    { width: "18", height: "18", viewBox: "0 0 24 24", fill: "none", stroke: "currentColor", "stroke-width": "1.9", "stroke-linecap": "round", "stroke-linejoin": "round" },
    svgEl("rect", { x: "5", y: "11", width: "14", height: "10", rx: "2" }),
    svgEl("path", { d: "M8 11V7a4 4 0 0 1 8 0v4" })
  );
}

// Strong password policy: min 8 chars, uppercase, lowercase, digit, special character
function evaluatePasswordPolicy(pw) {
  const s = String(pw || "");
  const minLen = s.length >= 8;
  const upper = /[A-Z]/.test(s);
  const lower = /[a-z]/.test(s);
  const digit = /[0-9]/.test(s);
  const special = /[^A-Za-z0-9\s]/.test(s);
  const score = [minLen, upper, lower, digit, special].filter(Boolean).length;
  return { minLen, upper, lower, digit, special, score, isStrong: score === 5 };
}

function docTypeLabel(type) {
  const found = APPLICATION_DOC_TYPES.find((d) => d.value === type);
  return found ? found.label : (type || "Verification Document");
}

function formatExpiryBadge(expiryMillis) {
  const ms = Number(expiryMillis || 0);
  if (!Number.isFinite(ms) || ms <= 0) return null;
  const active = ms > Date.now();
  const dateText = new Date(ms).toLocaleDateString("en-MY", {
    day: "2-digit",
    month: "short",
    year: "numeric",
  });
  return {
    active,
    dateText,
    label: active ? `Active until ${dateText}` : `Expired ${dateText}`,
    tone: active ? "approved" : "danger",
  };
}

function sharedDataLabel(raw) {
  const map = {
    CURRENT_BALANCE: "Current Balance",
    EXPENSE_RECORDS: "Expense Records",
    FINANCIAL_PLANS: "Financial Plans",
    BUDGETS: "Budgets",
    SAVINGS_GOALS: "Savings Goals",
    EXPENSE_FORECASTS: "Expense Forecasts",
  };
  return map[raw] || String(raw || "");
}

function renderSharedDataPreview(cons) {
  const items = Array.isArray(cons.shared_data) ? cons.shared_data : [];
  if (items.length === 0 && !cons.shared_data_summary) return null;
  return el(
    "div",
    { className: "snapshot-box", style: "margin-top:8px" },
    `Consented Shared Data (${items.length}): ${items.map(sharedDataLabel).join(", ") || "—"}` +
      (cons.consent_at ? `\nConsented at: ${formatDate(cons.consent_at)}` : "") +
      (cons.shared_data_summary ? `\n\n${cons.shared_data_summary}` : "")
  );
}

function isOfficerEmail(email) {
  if (!email) return false;
  const lower = email.trim().toLowerCase();
  return OFFICER_EMAILS.some((e) => e.toLowerCase() === lower);
}

// Bespoke vector illustration matching the reference login aesthetic (monitor + user badge + padlock + purple shield)
function buildLoginIllustration() {
  return svgEl(
    "svg",
    { class: "auth-illustration", viewBox: "0 0 340 270", fill: "none", role: "img", "aria-label": "Secure FundFlow staff portal illustration" },
    // Pastel backdrop blobs
    svgEl("circle", { cx: "185", cy: "128", r: "92", fill: "#EEF4FF" }),
    svgEl("circle", { cx: "112", cy: "194", r: "56", fill: "#FFF8E1" }),
    // Dashed orbital line
    svgEl("path", { d: "M74 138 C76 58, 178 44, 212 96", stroke: "#475569", "stroke-width": "1.5", "stroke-dasharray": "4 5", fill: "none" }),
    // Tiny confetti dots & pluses
    svgEl("circle", { cx: "62", cy: "160", r: "3.5", stroke: "#EF5350", "stroke-width": "1.6", fill: "none" }),
    svgEl("circle", { cx: "272", cy: "152", r: "4", fill: "#26C69C" }),
    svgEl("circle", { cx: "242", cy: "212", r: "3", fill: "#60A5FA" }),
    svgEl("circle", { cx: "178", cy: "36", r: "3", fill: "#7A4DFF" }),
    svgEl("path", { d: "M108 66 V76 M103 71 H113", stroke: "#F59E0B", "stroke-width": "2", "stroke-linecap": "round" }),
    svgEl("path", { d: "M272 78 L277 83 M277 78 L272 83", stroke: "#EF5350", "stroke-width": "1.8", "stroke-linecap": "round" }),
    // Monitor stand
    svgEl("rect", { x: "148", y: "194", width: "44", height: "20", fill: "#3B3F5C" }),
    svgEl("rect", { x: "130", y: "212", width: "80", height: "8", rx: "4", fill: "#2D3148" }),
    // Monitor outer frame
    svgEl("rect", { x: "78", y: "96", width: "184", height: "102", rx: "12", fill: "#FFFFFF", stroke: "#3B3F5C", "stroke-width": "2.4" }),
    // Mint bottom bar inside monitor
    svgEl("path", { d: "M79 166 H261 V186 C261 192 256 197 250 197 H90 C84 197 79 192 79 186 Z", fill: "#34E0A8" }),
    // Subtle UI lines inside monitor
    svgEl("rect", { x: "96", y: "122", width: "36", height: "6", rx: "3", fill: "#E5EAF5" }),
    svgEl("rect", { x: "96", y: "136", width: "26", height: "6", rx: "3", fill: "#EDE9FE" }),
    // User avatar circle (pink accent like reference)
    svgEl("circle", { cx: "168", cy: "138", r: "28", fill: "#FCE4EC", stroke: "#3B3F5C", "stroke-width": "2" }),
    svgEl("circle", { cx: "168", cy: "129", r: "9", fill: "#F8BBD0", stroke: "#3B3F5C", "stroke-width": "1.8" }),
    svgEl("path", { d: "M150 156 C153 143, 183 143, 186 156", fill: "#F48FB1", stroke: "#3B3F5C", "stroke-width": "1.8" }),
    // Yellow padlock badge
    svgEl("circle", { cx: "198", cy: "154", r: "16", fill: "#FFF3CD", stroke: "#3B3F5C", "stroke-width": "1.8" }),
    svgEl("path", { d: "M193 151 V147 C193 143.5 203 143.5 203 147 V151", stroke: "#3B3F5C", "stroke-width": "1.8", fill: "none" }),
    svgEl("rect", { x: "190", y: "150", width: "16", height: "12", rx: "2.5", fill: "#FFD54F", stroke: "#3B3F5C", "stroke-width": "1.6" }),
    svgEl("circle", { cx: "198", cy: "156", r: "1.8", fill: "#3B3F5C" }),
    // Purple verification shield with check
    svgEl("path", { d: "M246 58 L278 70 V98 C278 122 263 137 246 144 C229 137 214 122 214 98 V70 Z", fill: "#FFFFFF", stroke: "#3B3F5C", "stroke-width": "2.2" }),
    svgEl("path", { d: "M246 65 L271 74.5 V97 C271 116 259 129 246 135 C233 129 221 116 221 97 V74.5 Z", fill: "#A78BFA", opacity: "0.75" }),
    svgEl("path", { d: "M236 99 L243 106 L258 90", stroke: "#3B3F5C", "stroke-width": "3.2", "stroke-linecap": "round", "stroke-linejoin": "round", fill: "none" })
  );
}

function safeImageDataUrl(raw) {
  if (!raw || typeof raw !== "string") return null;
  const trimmed = raw.trim();
  if (trimmed.startsWith("data:image/")) return trimmed;
  if (/^[A-Za-z0-9+/=\s]+$/.test(trimmed) && trimmed.length > 50) {
    const clean = trimmed.replace(/\s+/g, "");
    const mime = clean.startsWith("iVBOR") ? "image/png" : "image/jpeg";
    return `data:${mime};base64,${clean}`;
  }
  return null;
}

function tsToDate(ts) {
  if (!ts) return null;
  if (typeof ts.toDate === "function") return ts.toDate();
  if (ts instanceof Date) return ts;
  if (typeof ts === "number") return new Date(ts);
  return null;
}

function formatDate(ts) {
  const d = tsToDate(ts);
  if (!d) return "—";
  return d.toLocaleString("en-MY", {
    day: "2-digit",
    month: "short",
    year: "numeric",
    hour: "2-digit",
    minute: "2-digit",
  });
}

function daysSince(ts) {
  const d = tsToDate(ts);
  if (!d) return null;
  return Math.max(0, Math.floor((Date.now() - d.getTime()) / (24 * 60 * 60 * 1000)));
}

function compressImageToBase64(file) {
  return new Promise((resolve, reject) => {
    const reader = new FileReader();
    reader.onerror = () => reject(new Error("Could not read selected file."));
    reader.onload = () => {
      const img = new Image();
      img.onerror = () => reject(new Error("Invalid image file."));
      img.onload = () => {
        const maxDim = 960;
        let { width, height } = img;
        if (width > maxDim || height > maxDim) {
          const ratio = Math.min(maxDim / width, maxDim / height);
          width = Math.round(width * ratio);
          height = Math.round(height * ratio);
        }
        const canvas = document.createElement("canvas");
        canvas.width = width;
        canvas.height = height;
        const ctx = canvas.getContext("2d");
        ctx.drawImage(img, 0, 0, width, height);
        const dataUrl = canvas.toDataURL("image/jpeg", 0.72);
        const base64Only = dataUrl.split(",")[1] || "";
        resolve({ fileName: file.name, base64Only });
      };
      img.src = String(reader.result);
    };
    reader.readAsDataURL(file);
  });
}

function toast(message, kind = "default") {
  const root = document.getElementById("toast-root");
  const item = el("div", { className: `toast ${kind}` }, message);
  root.appendChild(item);
  setTimeout(() => item.remove(), 3800);
}

function openInfoModal({ title, bodyLines }) {
  const modalRoot = document.getElementById("modal-root");
  clear(modalRoot);
  const close = () => clear(modalRoot);
  const backdrop = el(
    "div",
    { className: "modal-backdrop", onClick: (e) => { if (e.target === backdrop) close(); } },
    el(
      "div",
      { className: "modal" },
      el("h3", {}, title),
      ...bodyLines.map((line) => el("p", {}, line)),
      el("div", { className: "modal-actions" }, el("button", { className: "btn btn-primary", onClick: close }, "Got it"))
    )
  );
  modalRoot.appendChild(backdrop);
}

function openReasonModal({ title, description, label, placeholder, confirmText, confirmDanger, onConfirm }) {
  const modalRoot = document.getElementById("modal-root");
  clear(modalRoot);
  const input = el("textarea", { rows: "3", placeholder: placeholder || "", maxlength: "300" });
  const close = () => clear(modalRoot);
  const backdrop = el(
    "div",
    { className: "modal-backdrop", onClick: (e) => { if (e.target === backdrop) close(); } },
    el(
      "div",
      { className: "modal" },
      el("h3", {}, title),
      el("p", {}, description),
      el("div", { className: "field" }, el("label", {}, label), input),
      el(
        "div",
        { className: "modal-actions" },
        el("button", { className: "btn btn-secondary", onClick: close }, "Cancel"),
        el(
          "button",
          {
            className: `btn ${confirmDanger ? "btn-danger" : "btn-primary"}`,
            onClick: async () => {
              const val = input.value.trim();
              close();
              await onConfirm(val);
            },
          },
          confirmText
        )
      )
    )
  );
  modalRoot.appendChild(backdrop);
  setTimeout(() => input.focus(), 30);
}

// ---------- App State ----------
const state = {
  user: null,
  isOfficer: false,
  loginRole: "officer", // "officer" | "consultant"
  loginEmailHint: OFFICER_OFFICIAL_EMAIL,
  loginPassword: "",
  portal: "officer", // "officer" | "consultant"
  tab: "dashboard", // default landing view is ALWAYS a real Dashboard!
  unsubs: [],
  msgUnsub: null,

  // Data
  studentRequests: [],
  consultantApplications: [],
  appDocsByAppId: {},
  allConsultants: [],
  allConsultations: [],
  myConsultantDoc: null,
  myConsultantApp: null,
  openQueue: [],
  assignedSessions: [],
  skippedIds: new Set(),
  activeChatId: null,
  activeMessages: [],
  inactivityCheckRun: false,
};

function clearListeners() {
  state.unsubs.forEach((u) => {
    try { u(); } catch (_) {}
  });
  state.unsubs = [];
  if (state.msgUnsub) {
    try { state.msgUnsub(); } catch (_) {}
    state.msgUnsub = null;
  }
}

async function detectOfficer(user) {
  if (user.email && user.emailVerified && isOfficerEmail(user.email)) {
    return true;
  }
  try {
    const snap = await getDoc(doc(db, "operations_officers", user.uid));
    return snap.exists();
  } catch (_) {
    return false;
  }
}

async function loadApplicationDocuments(appId, force = false) {
  if (!appId) return;
  if (!force && state.appDocsByAppId[appId] !== undefined) return;
  try {
    const snap = await getDocs(collection(db, "consultant_applications", appId, "application_documents"));
    state.appDocsByAppId[appId] = snap.docs
      .map((d) => ({ id: d.id, ...d.data() }))
      .sort((a, b) => (tsToDate(b.uploaded_at)?.getTime() || 0) - (tsToDate(a.uploaded_at)?.getTime() || 0));
    render();
  } catch (_) {
    state.appDocsByAppId[appId] = [];
  }
}

function subscribeUserData(user) {
  clearListeners();

  state.unsubs.push(
    onSnapshot(doc(db, "consultant_applications", user.uid), (snap) => {
      state.myConsultantApp = snap.exists() ? snap.data() : null;
      if (state.myConsultantApp) {
        loadApplicationDocuments(user.uid, true);
      }
      render();
    }, (err) => console.error("consultant_applications err:", err))
  );

  state.unsubs.push(
    onSnapshot(doc(db, "financial_consultants", user.uid), (snap) => {
      const prevStatus = state.myConsultantDoc?.approval_status;
      state.myConsultantDoc = snap.exists() ? snap.data() : null;
      if (state.myConsultantDoc?.approval_status === "APPROVED" && prevStatus !== "APPROVED") {
        subscribeApprovedConsultantQueues(user.uid);
      }
      render();
    }, (err) => console.error("financial_consultants err:", err))
  );

  if (state.isOfficer) {
    state.unsubs.push(
      onSnapshot(collection(db, "student_subscription_requests"), (snap) => {
        state.studentRequests = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
        render();
      }, (err) => toast("Student queue error: " + err.message, "error"))
    );
    state.unsubs.push(
      onSnapshot(collection(db, "consultant_applications"), (snap) => {
        state.consultantApplications = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
        state.consultantApplications.forEach((a) => loadApplicationDocuments(a.id, true));
        render();
      }, (err) => toast("Applications error: " + err.message, "error"))
    );
    state.unsubs.push(
      onSnapshot(collection(db, "financial_consultants"), (snap) => {
        state.allConsultants = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
        render();
      }, (err) => toast("Consultants error: " + err.message, "error"))
    );
    state.unsubs.push(
      onSnapshot(collection(db, "consultations"), (snap) => {
        state.allConsultations = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
        render();
      }, (err) => console.error("consultations overview err:", err))
    );
  }
}

let consultantQueueSubscribedUid = null;
function subscribeApprovedConsultantQueues(uid) {
  if (consultantQueueSubscribedUid === uid) return;
  consultantQueueSubscribedUid = uid;

  state.unsubs.push(
    onSnapshot(query(collection(db, "consultations"), where("status", "==", "OPEN")), (snap) => {
      state.openQueue = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
      render();
    }, (err) => console.error("openQueue err:", err))
  );

  state.unsubs.push(
    onSnapshot(query(collection(db, "consultations"), where("consultant_id", "==", uid)), (snap) => {
      state.assignedSessions = snap.docs
        .map((d) => ({ id: d.id, ...d.data() }))
        .sort((a, b) => (tsToDate(b.updated_at)?.getTime() || 0) - (tsToDate(a.updated_at)?.getTime() || 0));
      render();
    }, (err) => console.error("assignedSessions err:", err))
  );
}

function selectChat(consultationId) {
  state.activeChatId = consultationId;
  state.activeMessages = [];
  if (state.msgUnsub) {
    try { state.msgUnsub(); } catch (_) {}
    state.msgUnsub = null;
  }
  if (!consultationId || !state.user) {
    render();
    return;
  }
  const q = query(
    collection(db, "consultations", consultationId, "chat_messages"),
    where("participant_uids", "array-contains", state.user.uid)
  );
  state.msgUnsub = onSnapshot(q, (snap) => {
    state.activeMessages = snap.docs
      .map((d) => ({ id: d.id, ...d.data() }))
      .sort((a, b) => (tsToDate(a.timestamp)?.getTime() || Infinity) - (tsToDate(b.timestamp)?.getTime() || Infinity));
    render();
    const scroller = document.querySelector(".chat-messages");
    if (scroller) scroller.scrollTop = scroller.scrollHeight;
  }, (err) => toast("Chat load error: " + err.message, "error"));
  render();
}

// ---------- Firestore Actions ----------
async function handleGoogleSignIn() {
  try {
    const provider = new GoogleAuthProvider();
    const hint = (state.loginEmailHint || "").trim();
    if (hint && hint.includes("@")) {
      provider.setCustomParameters({ login_hint: hint });
    }
    await signInWithPopup(auth, provider);
  } catch (err) {
    toast("Sign-in failed: " + (err.message || err.code), "error");
  }
}

async function handleSignOut() {
  clearListeners();
  consultantQueueSubscribedUid = null;
  await signOut(auth);
}

async function reviewStudentReq(req, approve, reason) {
  try {
    await updateDoc(doc(db, "student_subscription_requests", req.id), {
      status: approve ? "APPROVED" : "REJECTED",
      reviewed_by: state.user.uid,
      review_reason: reason || (approve ? "Enrolment proof verified." : "Unable to verify enrolment proof."),
      updated_at: serverTimestamp(),
    });
    toast(approve ? "Student request approved." : "Student request rejected.", "success");
  } catch (err) {
    toast("Action failed: " + err.message, "error");
  }
}

async function reviewConsultantApp(appDoc, approve, reason) {
  try {
    const batch = writeBatch(db);
    batch.update(doc(db, "consultant_applications", appDoc.id), {
      status: approve ? "APPROVED" : "REJECTED",
      reviewed_by: state.user.uid,
      review_reason: reason || (approve ? "Credentials verified and account activated." : "Credentials could not be verified."),
      updated_at: serverTimestamp(),
    });
    const uid = appDoc.user_id || appDoc.id;
    const fcRef = doc(db, "financial_consultants", uid);
    const parsedExp = Number.parseInt(String(appDoc.years_experience ?? 0), 10);
    const yearsExp = Number.isFinite(parsedExp) && parsedExp >= 0 && parsedExp <= 80 ? parsedExp : 0;
    const fcPayload = {
      consultant_id: uid,
      user_id: uid,
      application_id: appDoc.application_id || appDoc.id,
      full_name: (appDoc.full_name || "Financial Consultant").slice(0, 80),
      specialization: String(appDoc.specialization || "Personal Finance").slice(0, 80),
      bio: String(appDoc.bio || "").slice(0, 400),
      years_experience: yearsExp,
      approval_status: approve ? "APPROVED" : "REJECTED",
      updated_at: serverTimestamp(),
    };
    if (approve) {
      fcPayload.last_active_at = serverTimestamp();
      fcPayload.resignation_requested = false;
      fcPayload.resignation_reason = "";
      fcPayload.inactivity_notice_sent_at = null;
    }
    batch.set(fcRef, fcPayload);
    if (approve) {
      batch.set(doc(db, "user_roles", `${uid}_FINANCIAL_CONSULTANT`), {
        user_id: uid,
        role: "FINANCIAL_CONSULTANT",
        granted_at: serverTimestamp(),
      });
    }
    await batch.commit();
    toast(approve ? "Consultant approved and added to directory!" : "Application rejected.", "success");
  } catch (err) {
    toast("Action failed: " + err.message, "error");
  }
}

async function sendInactivityNotice(consultant) {
  try {
    await updateDoc(doc(db, "financial_consultants", consultant.id), {
      inactivity_notice_sent_at: serverTimestamp(),
      updated_at: serverTimestamp(),
    });
    toast(`Inactivity notice sent to ${consultant.full_name}.`, "success");
  } catch (err) {
    toast("Could not send notice: " + err.message, "error");
  }
}

async function removeConsultant(consultant, reason) {
  try {
    const batch = writeBatch(db);
    batch.update(doc(db, "financial_consultants", consultant.id), {
      approval_status: "REMOVED",
      removed_at: serverTimestamp(),
      removed_reason: reason || "Removed by Operations Officer.",
      updated_at: serverTimestamp(),
    });
    batch.delete(doc(db, "user_roles", `${consultant.user_id || consultant.id}_FINANCIAL_CONSULTANT`));
    await batch.commit();
    toast(`${consultant.full_name} removed from active consultants.`, "success");
  } catch (err) {
    toast("Removal failed: " + err.message, "error");
  }
}

async function confirmActive() {
  try {
    await updateDoc(doc(db, "financial_consultants", state.user.uid), {
      last_active_at: serverTimestamp(),
      inactivity_notice_sent_at: null,
      updated_at: serverTimestamp(),
    });
    toast("Activity confirmed! Your consultant account stays active.", "success");
  } catch (err) {
    toast("Update failed: " + err.message, "error");
  }
}

async function requestResignation(reason) {
  try {
    await updateDoc(doc(db, "financial_consultants", state.user.uid), {
      resignation_requested: true,
      resignation_reason: reason || "Consultant requested account resignation.",
      resignation_requested_at: serverTimestamp(),
      updated_at: serverTimestamp(),
    });
    toast("Resignation request sent to Operations Officer.", "success");
  } catch (err) {
    toast("Request failed: " + err.message, "error");
  }
}

async function submitConsultantApplication(form, isResubmit) {
  try {
    const batch = writeBatch(db);
    const appId = state.user.uid;
    const ref = doc(db, "consultant_applications", appId);
    const parsedExp = Number.parseInt(String(form.yearsExperience ?? 0), 10);
    const yearsExp = Number.isFinite(parsedExp) && parsedExp >= 0 && parsedExp <= 80 ? parsedExp : 0;
    const firstDoc = (form.documents && form.documents[0]) || null;

    const commonFields = {
      full_name: form.fullName,
      identity_no: form.identityNo || "",
      email: form.email || state.user.email || "",
      phone_number: form.phoneNumber || "",
      regulatory_category: form.regulatoryCategory || form.licenseType || "SC_CMSRL",
      license_no: form.licenseNumber,
      license_expiry_millis: Number(form.licenseExpiryMillis || 0),
      firm_name: form.principalFirm,
      qualifications: Array.isArray(form.qualifications) ? form.qualifications : [],
      fit_proper_declared: Boolean(form.fitProperDeclared),
      terms_accepted: Boolean(form.termsAccepted),
      accuracy_confirmed: Boolean(form.accuracyConfirmed),
      license_type: form.licenseType,
      license_number: form.licenseNumber,
      qualification: form.qualification,
      principal_firm: form.principalFirm,
      years_experience: yearsExp,
      credential_number: form.licenseNumber, // legacy alias for older Android builds
      specialization: form.specialization,
      bio: form.bio,
      status: "PENDING",
      updated_at: serverTimestamp(),
    };
    if (firstDoc) {
      commonFields.document_key = firstDoc.fileKey.slice(0, 160);
      if (firstDoc.fileData) {
        commonFields.verification_image_data = firstDoc.fileData;
      }
    }
    for (const docItem of form.documents || []) {
      if (docItem.docType === "PHOTO") {
        commonFields.photo_key = String(docItem.fileKey || "").slice(0, 160);
        if (docItem.fileData) commonFields.photo_data = docItem.fileData;
      } else if (docItem.docType === "ID_DOCUMENT") {
        commonFields.id_document_key = String(docItem.fileKey || "").slice(0, 160);
        if (docItem.fileData) commonFields.id_document_data = docItem.fileData;
      } else if (docItem.docType === "LICENSE_CERT") {
        commonFields.license_cert_key = String(docItem.fileKey || "").slice(0, 160);
        if (docItem.fileData) commonFields.license_cert_data = docItem.fileData;
      } else if (docItem.docType === "QUALIFICATION_CERT") {
        commonFields.qualification_doc_key = String(docItem.fileKey || "").slice(0, 160);
        if (docItem.fileData) commonFields.qualification_doc_data = docItem.fileData;
      }
    }

    if (isResubmit) {
      batch.update(ref, {
        ...commonFields,
        review_reason: "",
      });
    } else {
      batch.set(ref, {
        application_id: appId,
        user_id: appId,
        ...commonFields,
        submitted_at: serverTimestamp(),
      });
    }

    // Write each selected qualification into APPLICATION_QUALIFICATION child subcollection
    for (const qual of commonFields.qualifications) {
      const qRef = doc(db, "consultant_applications", appId, "application_qualifications", String(qual));
      batch.set(qRef, {
        application_id: appId,
        qualification: String(qual),
      });
    }

    // Write each separate upload into the APPLICATION_DOCUMENTS child subcollection
    for (const docItem of form.documents || []) {
      const docRef = doc(collection(db, "consultant_applications", appId, "application_documents"));
      const docPayload = {
        document_id: docRef.id,
        application_id: appId,
        doc_type: String(docItem.docType || "LICENSE_CERT").slice(0, 60),
        file_key: String(docItem.fileKey || "document").slice(0, 160),
        uploaded_at: serverTimestamp(),
      };
      if (docItem.fileData) {
        docPayload.file_data = docItem.fileData;
      }
      batch.set(docRef, docPayload);
    }

    await batch.commit();
    await loadApplicationDocuments(appId, true);
    toast("Application & documents submitted for Operations Officer review.", "success");
  } catch (err) {
    toast("Submission failed: " + err.message, "error");
  }
}

async function acceptConsultation(req) {
  try {
    const batch = writeBatch(db);
    batch.update(doc(db, "consultations", req.id), {
      consultant_id: state.user.uid,
      consultant_name: state.myConsultantDoc?.full_name || state.user.displayName || "Financial Consultant",
      status: "ACTIVE",
      updated_at: serverTimestamp(),
    });
    batch.update(doc(db, "financial_consultants", state.user.uid), {
      last_active_at: serverTimestamp(),
      inactivity_notice_sent_at: null,
      updated_at: serverTimestamp(),
    });
    await batch.commit();
    state.tab = "sessions";
    selectChat(req.id);
    toast("Consultation accepted. Live chat is open!", "success");
  } catch (err) {
    toast("Could not accept request: " + err.message, "error");
  }
}

async function sendChatMessage(consultation, content) {
  const clean = content.trim();
  if (!clean) return;
  try {
    const msgRef = doc(collection(db, "consultations", consultation.id, "chat_messages"));
    const participants = [consultation.holder_id];
    if (consultation.consultant_id && !participants.includes(consultation.consultant_id)) {
      participants.push(consultation.consultant_id);
    }
    await setDoc(msgRef, {
      message_id: msgRef.id,
      consultation_id: consultation.id,
      sender_id: state.user.uid,
      sender_name: state.myConsultantDoc?.full_name || state.user.displayName || "Financial Consultant",
      sender_role: "CONSULTANT",
      content: clean.slice(0, 1000),
      participant_uids: participants,
      timestamp: serverTimestamp(),
    });
    updateDoc(doc(db, "financial_consultants", state.user.uid), {
      last_active_at: serverTimestamp(),
      inactivity_notice_sent_at: null,
      updated_at: serverTimestamp(),
    }).catch(() => {});
  } catch (err) {
    toast("Send failed: " + err.message, "error");
  }
}

async function closeConsultationSession(consultationId) {
  try {
    await updateDoc(doc(db, "consultations", consultationId), {
      status: "CLOSED",
      updated_at: serverTimestamp(),
    });
    toast("Consultation session closed.", "success");
  } catch (err) {
    toast("Could not close session: " + err.message, "error");
  }
}

// ---------- Reusable Bar Chart Row ----------
function barRow(label, count, total, tone) {
  const pct = total > 0 ? Math.min(100, Math.round((count / total) * 100)) : 0;
  return el(
    "div",
    { className: "bar-row" },
    el("div", { className: "bar-row-head" }, el("span", {}, label), el("span", {}, `${count} (${pct}%)`)),
    el("div", { className: "bar-track" }, el("div", { className: `bar-fill ${tone}`, style: `width:${pct}%` }))
  );
}

// ---------- Redesigned Split Login Screen (matching reference image) ----------
function renderAuthView() {
  const isOfficerRole = state.loginRole === "officer";
  const emailInput = el("input", {
    type: "email",
    className: "pill-input",
    value: state.loginEmailHint,
    placeholder: isOfficerRole ? OFFICER_OFFICIAL_EMAIL : "consultant@email.com",
    onInput: (e) => {
      state.loginEmailHint = e.target.value;
    },
  });

  // Live password strength UI (policy check only — never stores or hardcodes credentials)
  const meterFill = el("div", { className: "pw-meter-fill weak", style: "width:0%" });
  const ruleLen = el("span", { className: "pw-rule" }, "8+ chars");
  const ruleUpper = el("span", { className: "pw-rule" }, "A-Z");
  const ruleLower = el("span", { className: "pw-rule" }, "a-z");
  const ruleDigit = el("span", { className: "pw-rule" }, "0-9");
  const ruleSpec = el("span", { className: "pw-rule" }, "Symbol");

  function syncPwMeter(val) {
    const p = evaluatePasswordPolicy(val);
    const pct = Math.round((p.score / 5) * 100);
    meterFill.style.width = `${pct}%`;
    meterFill.className = `pw-meter-fill ${p.isStrong ? "strong" : p.score >= 3 ? "fair" : "weak"}`;
    ruleLen.className = `pw-rule ${p.minLen ? "ok" : ""}`;
    ruleUpper.className = `pw-rule ${p.upper ? "ok" : ""}`;
    ruleLower.className = `pw-rule ${p.lower ? "ok" : ""}`;
    ruleDigit.className = `pw-rule ${p.digit ? "ok" : ""}`;
    ruleSpec.className = `pw-rule ${p.special ? "ok" : ""}`;
  }

  const passwordInput = el("input", {
    type: "password",
    className: "pill-input",
    value: state.loginPassword,
    placeholder: "Password (min. 8 strong chars)",
    autocomplete: "current-password",
    onInput: (e) => {
      state.loginPassword = e.target.value;
      syncPwMeter(state.loginPassword);
    },
  });
  syncPwMeter(state.loginPassword);

  return el(
    "div",
    { className: "auth-page" },
    el("div", { className: "auth-bg-purple", "aria-hidden": "true" }),
    el("div", { className: "auth-bg-mint", "aria-hidden": "true" }),
    el(
      "div",
      { className: "auth-header-brand" },
      brandDots(true),
      el("div", { className: "brand-label" }, "FundFlow")
    ),
    el(
      "div",
      { className: "auth-split-card" },
      // Left Visual Column
      el(
        "div",
        { className: "auth-visual-pane" },
        buildLoginIllustration(),
        el(
          "p",
          { className: "auth-visual-caption" },
          "Live operations & Malaysian advisory portal synced with your FundFlow Android app."
        )
      ),
      // Right Form Column
      el(
        "div",
        { className: "auth-form-pane" },
        el("div", { className: "auth-accent-bar" }),
        el(
          "h1",
          { className: "auth-title" },
          isOfficerRole ? "Login as Operations Officer" : "Login as Financial Consultant"
        ),
        el(
          "div",
          { className: "auth-role-picker", role: "tablist", "aria-label": "Select login role" },
          el(
            "button",
            {
              type: "button",
              className: `auth-role-option ${isOfficerRole ? "active" : ""}`,
              onClick: () => {
                state.loginRole = "officer";
                state.loginEmailHint = OFFICER_OFFICIAL_EMAIL;
                render();
              },
            },
            "Operations Officer"
          ),
          el(
            "button",
            {
              type: "button",
              className: `auth-role-option ${!isOfficerRole ? "active" : ""}`,
              onClick: () => {
                state.loginRole = "consultant";
                if (isOfficerEmail(state.loginEmailHint)) state.loginEmailHint = "";
                render();
              },
            },
            "Financial Consultant"
          )
        ),
        el(
          "form",
          {
            onSubmit: (e) => {
              e.preventDefault();
              if (state.loginPassword && !evaluatePasswordPolicy(state.loginPassword).isStrong) {
                toast("Password policy requires 8+ chars with uppercase, lowercase, number, and symbol.", "error");
                return;
              }
              handleGoogleSignIn();
            },
          },
          el(
            "div",
            { className: "pill-input-wrap" },
            emailInput,
            el("span", { className: "pill-input-icon" }, userIconSvg())
          ),
          el(
            "div",
            { className: "pill-input-wrap" },
            passwordInput,
            el("span", { className: "pill-input-icon" }, lockIconSvg())
          ),
          el(
            "div",
            { className: "pw-strength", "aria-live": "polite" },
            el("div", { className: "pw-meter-bar" }, meterFill),
            el("div", { className: "pw-rules" }, ruleLen, ruleUpper, ruleLower, ruleDigit, ruleSpec)
          ),
          el(
            "div",
            { className: "auth-role-note" },
            isOfficerRole
              ? `Official account: ${OFFICER_OFFICIAL_EMAIL} (no sign-up). Live login uses Google Sign-In until Email/Password is enabled in Firebase Console.`
              : "Sign in with Google to apply as a licensed Malaysian consultant or open your Consultant Dashboard."
          ),
          el(
            "button",
            { type: "submit", className: "btn-login-pill" },
            el("span", { className: "google-badge" }, "G"),
            el("span", {}, "LOGIN WITH GOOGLE")
          )
        ),
        el(
          "div",
          { className: "auth-links" },
          el(
            "button",
            {
              type: "button",
              className: "link-btn purple",
              onClick: () =>
                openInfoModal({
                  title: "Help Signing In & Password Policy",
                  bodyLines: [
                    `Official Operations Officer email: ${OFFICER_OFFICIAL_EMAIL}. Operations Officers own the system and do not register as normal users.`,
                    "Strong password policy (for Users, Consultants, and Officers): minimum 8 characters containing at least one uppercase letter, one lowercase letter, one number, and one symbol.",
                    "Live sign-in in this portal currently uses Google Sign-In via Firebase Auth. No passwords are stored in the source code.",
                    `To enable direct Email/Password sign-in for ${OFFICER_OFFICIAL_EMAIL}, open Firebase Console → Authentication → Sign-in method → enable Email/Password, create the user there with your chosen strong password, and add its UID to the operations_officers Firestore collection.`,
                  ],
                }),
            },
            "Get help signing in."
          )
        ),
        el(
          "div",
          { className: "auth-footer-links" },
          el(
            "button",
            {
              type: "button",
              className: "link-btn",
              onClick: () =>
                openInfoModal({
                  title: "Terms & Privacy",
                  bodyLines: [
                    "FundFlow staff access is strictly scoped by Firebase Firestore Security Rules.",
                    "Financial Consultants communicate with Personal Account Holders through private 1-on-1 consultation chats.",
                  ],
                }),
            },
            "Terms of use. Privacy policy"
          )
        )
      )
    ),
    el("div", { className: "auth-db-tag" }, `Connected to ${firebaseConfig.projectId} • DB: ${DATABASE_ID}`)
  );
}

// ---------- Operations Officer Dashboard & Tabs ----------
function renderOfficerDashboard() {
  const pendingStudents = state.studentRequests.filter((r) => r.status === "PENDING");
  const pendingApps = state.consultantApplications.filter((a) => a.status === "PENDING");
  const approvedConsultants = state.allConsultants.filter((c) => c.approval_status === "APPROVED");
  const inactiveConsultants = approvedConsultants.filter((c) => (daysSince(c.last_active_at) ?? 0) >= INACTIVITY_THRESHOLD_DAYS);
  const resigningConsultants = approvedConsultants.filter((c) => Boolean(c.resignation_requested));
  const removedConsultants = state.allConsultants.filter((c) => c.approval_status === "REMOVED");

  const openCons = state.allConsultations.filter((c) => c.status === "OPEN").length;
  const activeCons = state.allConsultations.filter((c) => c.status === "ACTIVE").length;
  const closedCons = state.allConsultations.filter((c) => c.status === "CLOSED").length;
  const totalCons = state.allConsultations.length;
  const totalFc = state.allConsultants.length;

  const actionItems = [
    ...resigningConsultants.map((c) => ({ title: `${c.full_name} requested resignation`, sub: c.resignation_reason || "Review & remove", pill: "RESIGN", tone: "danger", goTab: "consultants" })),
    ...inactiveConsultants.map((c) => ({ title: `${c.full_name} inactive (${daysSince(c.last_active_at)}d)`, sub: "Send inactivity notice or remove", pill: "INACTIVE", tone: "warning", goTab: "consultants" })),
    ...pendingApps.slice(0, 3).map((a) => ({ title: `Consultant app: ${a.full_name}`, sub: `${a.license_type || a.specialization || "—"} ${a.license_number || a.credential_number || ""}${a.principal_firm ? ` • ${a.principal_firm}` : ""}`, pill: "APP", tone: "pending", goTab: "consultant_apps" })),
    ...pendingStudents.slice(0, 3).map((s) => ({ title: `Student proof: ${s.applicant_name || "Applicant"}`, sub: s.institution_name || "Pending review", pill: "STUDENT", tone: "info", goTab: "student_reqs" })),
  ].slice(0, 6);

  return el(
    "div",
    {},
    el(
      "div",
      { className: "hero-banner" },
      el(
        "div",
        {},
        el("h2", {}, `Welcome back, ${state.user.displayName || "Operations Officer"}`),
        el("p", {}, "Live overview of student verifications, consultant health (UC-05), and active consultations.")
      ),
      el(
        "div",
        { className: "hero-actions" },
        el(
          "button",
          {
            className: "btn btn-white",
            onClick: () => {
              state.inactivityCheckRun = true;
              state.tab = "consultants";
              toast(
                inactiveConsultants.length > 0
                  ? `Found ${inactiveConsultants.length} inactive consultant(s) (60+ days).`
                  : "All approved consultants are active within the last 60 days.",
                inactiveConsultants.length > 0 ? "default" : "success"
              );
              render();
            },
          },
          "Run Inactivity Check"
        ),
        el(
          "button",
          { className: "btn btn-glass", onClick: () => { state.tab = "consultant_apps"; render(); } },
          "Review Applications"
        )
      )
    ),
    el(
      "div",
      { className: "stats-grid" },
      el(
        "button",
        { className: "stat-card", onClick: () => { state.tab = "student_reqs"; render(); } },
        el("div", { className: "label" }, "Pending Student Proofs"),
        el("div", { className: "value primary" }, String(pendingStudents.length)),
        el("div", { className: "hint" }, `${state.studentRequests.length} total submitted`)
      ),
      el(
        "button",
        { className: "stat-card", onClick: () => { state.tab = "consultant_apps"; render(); } },
        el("div", { className: "label" }, "Pending Consultant Apps"),
        el("div", { className: "value warn" }, String(pendingApps.length)),
        el("div", { className: "hint" }, `${state.consultantApplications.length} total applications`)
      ),
      el(
        "button",
        { className: "stat-card", onClick: () => { state.tab = "consultants"; render(); } },
        el("div", { className: "label" }, "Active Consultants"),
        el("div", { className: "value mint" }, String(approvedConsultants.length)),
        el("div", { className: "hint" }, `${removedConsultants.length} removed`)
      ),
      el(
        "button",
        { className: "stat-card", onClick: () => { state.tab = "consultants"; render(); } },
        el("div", { className: "label" }, "UC-05 Action Needed"),
        el("div", { className: "value danger" }, String(inactiveConsultants.length + resigningConsultants.length)),
        el("div", { className: "hint" }, `${resigningConsultants.length} resigning • ${inactiveConsultants.length} inactive 60d+`)
      )
    ),
    el(
      "div",
      { className: "dash-grid" },
      el(
        "div",
        { className: "card" },
        el("h3", { className: "card-title" }, "Consultant Health & Consultations"),
        el("p", { className: "card-sub" }, "Real-time distribution across Firestore"),
        el(
          "div",
          { className: "bar-group" },
          barRow("Active Consultants", approvedConsultants.length - inactiveConsultants.length - resigningConsultants.length < 0 ? 0 : approvedConsultants.length - inactiveConsultants.length - resigningConsultants.length, Math.max(1, totalFc), "mint"),
          barRow("Inactive (2+ Months)", inactiveConsultants.length, Math.max(1, totalFc), "warn"),
          barRow("Resignation Requests", resigningConsultants.length, Math.max(1, totalFc), "danger"),
          barRow("Removed Consultants", removedConsultants.length, Math.max(1, totalFc), "info")
        ),
        el("div", { style: "height:18px" }),
        el("h4", { className: "card-sub", style: "font-weight:700;color:#1e2433" }, `Consultation Pipeline (${totalCons} total)`),
        el(
          "div",
          { className: "bar-group" },
          barRow("Open (Waiting)", openCons, Math.max(1, totalCons), "warn"),
          barRow("Active Sessions", activeCons, Math.max(1, totalCons), "primary"),
          barRow("Closed Sessions", closedCons, Math.max(1, totalCons), "mint")
        )
      ),
      el(
        "div",
        { className: "card" },
        el("h3", { className: "card-title" }, "Action Queue"),
        el("p", { className: "card-sub" }, "Items waiting for your review"),
        actionItems.length === 0
          ? el("div", { className: "empty-state", style: "margin-top:14px;padding:24px" }, el("h3", {}, "All caught up!"), el("p", {}, "No pending approvals, resignations, or inactivity alerts."))
          : el(
              "div",
              { className: "mini-list" },
              actionItems.map((item) =>
                el(
                  "div",
                  { className: "mini-item" },
                  el("div", {}, el("strong", {}, item.title), el("span", {}, item.sub)),
                  el(
                    "div",
                    { className: "pill-row" },
                    el("span", { className: `pill ${item.tone}` }, item.pill),
                    el("button", { className: "btn btn-secondary", style: "padding:6px 10px;font-size:12px", onClick: () => { state.tab = item.goTab; render(); } }, "Open")
                  )
                )
              )
            )
      )
    )
  );
}

function renderOfficerContent() {
  if (state.tab === "dashboard") return renderOfficerDashboard();

  const pendingStudents = state.studentRequests.filter((r) => r.status === "PENDING").length;
  const pendingApps = state.consultantApplications.filter((a) => a.status === "PENDING").length;
  const inactiveCount = state.allConsultants.filter((c) => c.approval_status === "APPROVED" && (daysSince(c.last_active_at) ?? 0) >= INACTIVITY_THRESHOLD_DAYS).length;
  const resignCount = state.allConsultants.filter((c) => c.approval_status === "APPROVED" && c.resignation_requested).length;

  if (state.tab === "student_reqs") {
    return el(
      "div",
      {},
      el(
        "div",
        { className: "page-header" },
        el("div", {}, el("h1", {}, "Student Verification Requests"), el("p", {}, "Review enrolment proofs submitted from the FundFlow mobile app (UC-02).")),
        el("span", { className: "pill info" }, `${pendingStudents} pending`)
      ),
      state.studentRequests.length === 0
        ? el("div", { className: "empty-state" }, el("h3", {}, "No student requests"), el("p", {}, "New requests submitted by students in the Android app will appear here live."))
        : el(
            "div",
            { className: "card-list" },
            state.studentRequests.map((req) => {
              const imgUrl = safeImageDataUrl(req.proof_image_data);
              return el(
                "div",
                { className: "card" },
                el(
                  "div",
                  { className: "card-header" },
                  el(
                    "div",
                    {},
                    el("h3", { className: "card-title" }, req.applicant_name || "Student Applicant"),
                    el("p", { className: "card-sub" }, `${req.institution_name || "—"} • Matric ID: ${req.matric_id || req.student_id_number || "—"}`),
                    req.student_email ? el("p", { className: "muted" }, `Student Email: ${req.student_email}`) : null,
                    req.document_key ? el("p", { className: "muted" }, `Proof File: ${req.document_key}`) : null
                  ),
                  el("span", { className: `pill ${(req.status || "PENDING").toLowerCase()}` }, req.status || "PENDING")
                ),
                imgUrl ? el("img", { className: "proof-img", src: imgUrl, alt: "Student enrolment proof (PNG)" }) : null,
                req.review_reason ? el("p", { className: "muted" }, `Review note: ${req.review_reason}`) : null,
                req.status === "PENDING"
                  ? el(
                      "div",
                      { className: "card-actions" },
                      el("button", { className: "btn btn-mint", onClick: () => reviewStudentReq(req, true, "Enrolment verified") }, "Approve"),
                      el(
                        "button",
                        {
                          className: "btn btn-danger-outline",
                          onClick: () =>
                            openReasonModal({
                              title: "Reject Student Request",
                              description: `Provide a reason for rejecting ${req.applicant_name || "this student"}'s verification proof.`,
                              label: "Rejection reason",
                              placeholder: "e.g., Student card blurry or expired",
                              confirmText: "Reject Request",
                              confirmDanger: true,
                              onConfirm: (reason) => reviewStudentReq(req, false, reason),
                            }),
                        },
                        "Reject"
                      )
                    )
                  : null
              );
            })
          )
    );
  }

  if (state.tab === "consultant_apps") {
    return el(
      "div",
      {},
      el(
        "div",
        { className: "page-header" },
        el("div", {}, el("h1", {}, "Consultant Applications"), el("p", {}, "Review Malaysian regulatory credentials & uploaded APPLICATION_DOCUMENTS (UC-05).")),
        el("span", { className: "pill info" }, `${pendingApps} pending`)
      ),
      state.consultantApplications.length === 0
        ? el("div", { className: "empty-state" }, el("h3", {}, "No consultant applications"), el("p", {}, "Applications submitted from the website or Android app appear here."))
        : el(
            "div",
            { className: "card-list" },
            state.consultantApplications.map((appDoc) => {
              const childDocs = state.appDocsByAppId[appDoc.id] || [];
              const legacyImgUrl = childDocs.length === 0 ? safeImageDataUrl(appDoc.verification_image_data) : null;
              const licType = appDoc.regulatory_category || appDoc.license_type || "License";
              const licNum = appDoc.license_no || appDoc.license_number || appDoc.credential_number || "—";
              const expYears = appDoc.years_experience ?? 0;
              const expiry = formatExpiryBadge(appDoc.license_expiry_millis);
              const quals = Array.isArray(appDoc.qualifications) && appDoc.qualifications.length > 0
                ? appDoc.qualifications.join(", ")
                : (appDoc.qualification || "—");
              const inlineDocs = [
                { label: "Photo", data: appDoc.photo_data },
                { label: "ID Document", data: appDoc.id_document_data },
                { label: "License Certificate", data: appDoc.license_cert_data },
                { label: "Qualification Certificate", data: appDoc.qualification_doc_data },
              ].filter((d) => Boolean(safeImageDataUrl(d.data)));

              return el(
                "div",
                { className: "card" },
                el(
                  "div",
                  { className: "card-header" },
                  el(
                    "div",
                    {},
                    el("h3", { className: "card-title" }, appDoc.full_name || "Applicant"),
                    el("p", { className: "card-sub" }, `${appDoc.specialization || "—"} • ${expYears} yr(s) experience`),
                    (appDoc.identity_no || appDoc.email || appDoc.phone_number)
                      ? el("p", { className: "muted" }, [appDoc.identity_no ? `ID: ${appDoc.identity_no}` : null, appDoc.email, appDoc.phone_number].filter(Boolean).join(" • "))
                      : null
                  ),
                  el(
                    "div",
                    { className: "pill-row" },
                    expiry ? el("span", { className: `pill ${expiry.tone}` }, expiry.label) : null,
                    el("span", { className: `pill ${(appDoc.status || "PENDING").toLowerCase()}` }, appDoc.status || "PENDING")
                  )
                ),
                el(
                  "div",
                  { className: "snapshot-box" },
                  `License: ${licType} (${licNum})` +
                    `\nQualification(s): ${quals}` +
                    `\nPrincipal Firm: ${appDoc.firm_name || appDoc.principal_firm || "—"}` +
                    `\nDeclarations: Fit & Proper ${appDoc.fit_proper_declared ? "✓" : "—"} • Terms ${appDoc.terms_accepted ? "✓" : "—"} • Accuracy ${appDoc.accuracy_confirmed ? "✓" : "—"}`
                ),
                el("p", { className: "card-body", style: "margin-top:10px" }, appDoc.bio || ""),
                childDocs.length > 0
                  ? el(
                      "div",
                      {},
                      el("p", { className: "muted", style: "margin:10px 0 4px;font-weight:600" }, `Uploaded Verification Documents (${childDocs.length})`),
                      el(
                        "div",
                        { className: "doc-grid" },
                        childDocs.map((d) => {
                          const preview = safeImageDataUrl(d.file_data);
                          return el(
                            "div",
                            { className: "doc-preview-card" },
                            preview ? el("img", { src: preview, alt: docTypeLabel(d.doc_type) }) : null,
                            el("strong", {}, docTypeLabel(d.doc_type)),
                            el("span", {}, d.file_key || d.document_id)
                          );
                        })
                      )
                    )
                  : inlineDocs.length > 0
                  ? el(
                      "div",
                      { className: "doc-grid", style: "margin-top:10px" },
                      inlineDocs.map((d) =>
                        el(
                          "div",
                          { className: "doc-preview-card" },
                          el("img", { src: safeImageDataUrl(d.data), alt: d.label }),
                          el("strong", {}, d.label)
                        )
                      )
                    )
                  : legacyImgUrl
                  ? el("img", { className: "proof-img", src: legacyImgUrl, alt: "Verification certificate" })
                  : el("p", { className: "muted" }, appDoc.document_key ? `Document reference: ${appDoc.document_key}` : "No verification documents attached."),
                appDoc.review_reason ? el("p", { className: "muted" }, `Review note: ${appDoc.review_reason}`) : null,
                appDoc.status === "PENDING"
                  ? el(
                      "div",
                      { className: "card-actions" },
                      el("button", { className: "btn btn-mint", onClick: () => reviewConsultantApp(appDoc, true, "Malaysian credentials verified") }, "Approve & Activate"),
                      el(
                        "button",
                        {
                          className: "btn btn-danger-outline",
                          onClick: () =>
                            openReasonModal({
                              title: "Reject Consultant Application",
                              description: `Provide a reason for rejecting ${appDoc.full_name || "this applicant"}.`,
                              label: "Rejection reason",
                              placeholder: "e.g., SC/BNM license number invalid or document expired",
                              confirmText: "Reject Application",
                              confirmDanger: true,
                              onConfirm: (reason) => reviewConsultantApp(appDoc, false, reason),
                            }),
                        },
                        "Reject"
                      )
                    )
                  : null
              );
            })
          )
    );
  }

  if (state.tab === "consultations") {
    return el(
      "div",
      {},
      el(
        "div",
        { className: "page-header" },
        el("div", {}, el("h1", {}, "Consultations Overview"), el("p", {}, "Live oversight of open, active, and closed consultation sessions."))
      ),
      state.allConsultations.length === 0
        ? el("div", { className: "empty-state" }, el("h3", {}, "No consultations yet"), el("p", {}, "Requests from Personal Account Holders appear here."))
        : el(
            "div",
            { className: "card-list" },
            state.allConsultations.map((c) =>
              el(
                "div",
                { className: "card" },
                el(
                  "div",
                  { className: "card-header" },
                  el(
                    "div",
                    {},
                    el("h3", { className: "card-title" }, c.topic || "Consultation"),
                    el("p", { className: "card-sub" }, `Client: ${c.holder_name || "—"} • Consultant: ${c.consultant_name || "Unassigned"}`)
                  ),
                  el("span", { className: `pill ${(c.status || "OPEN").toLowerCase()}` }, c.status || "OPEN")
                ),
                el("p", { className: "card-body" }, c.question || ""),
                Array.isArray(c.shared_data) && c.shared_data.length > 0
                  ? el("p", { className: "muted", style: "margin-top:6px" }, `Consented data shared: ${c.shared_data.map(sharedDataLabel).join(", ")}`)
                  : null
              )
            )
          )
    );
  }

  // Financial Consultants Management (UC-05)
  const activeConsultants = state.allConsultants.filter((c) => c.approval_status === "APPROVED");
  return el(
    "div",
    {},
    el(
      "div",
      { className: "page-header" },
      el("div", {}, el("h1", {}, "Financial Consultants"), el("p", {}, "Monitor last_active_at, handle resignation requests, and run 2-month inactivity checks (UC-05).")),
      el(
        "button",
        {
          className: "btn btn-primary",
          onClick: () => {
            state.inactivityCheckRun = true;
            const found = activeConsultants.filter((c) => (daysSince(c.last_active_at) ?? 0) >= INACTIVITY_THRESHOLD_DAYS);
            toast(
              found.length > 0
                ? `Inactivity check found ${found.length} consultant(s) inactive for ${INACTIVITY_THRESHOLD_DAYS}+ days.`
                : `All active consultants have activity within the last ${INACTIVITY_THRESHOLD_DAYS} days.`,
              found.length > 0 ? "default" : "success"
            );
            render();
          },
        },
        "Run Inactivity Check (2+ Months)"
      )
    ),
    el(
      "div",
      { className: "stats-grid" },
      el("div", { className: "stat-card static" }, el("div", { className: "label" }, "Total Records"), el("div", { className: "value" }, String(state.allConsultants.length))),
      el("div", { className: "stat-card static" }, el("div", { className: "label" }, "Approved & Active"), el("div", { className: "value mint" }, String(activeConsultants.length))),
      el("div", { className: "stat-card static" }, el("div", { className: "label" }, "Inactive (60+ Days)"), el("div", { className: "value warn" }, String(inactiveCount))),
      el("div", { className: "stat-card static" }, el("div", { className: "label" }, "Resignation Requests"), el("div", { className: "value danger" }, String(resignCount)))
    ),
    state.inactivityCheckRun
      ? el(
          "div",
          { className: `banner ${inactiveCount > 0 ? "warning" : "info"}` },
          el(
            "div",
            {},
            el("strong", {}, "Scheduled Inactivity Job Result (:Website)"),
            el(
              "span",
              {},
              inactiveCount > 0
                ? `${inactiveCount} consultant(s) have last_active_at older than ${INACTIVITY_THRESHOLD_DAYS} days. Send an inactivity notice or remove unconfirmed accounts.`
                : "No consultants exceeded the 2-month inactivity threshold."
            )
          )
        )
      : null,
    state.allConsultants.length === 0
      ? el("div", { className: "empty-state" }, el("h3", {}, "No financial consultants yet"), el("p", {}, "Approve a consultant application first."))
      : el(
          "div",
          { className: "card-list" },
          state.allConsultants.map((c) => {
            const idleDays = daysSince(c.last_active_at);
            const isInactive = c.approval_status === "APPROVED" && idleDays !== null && idleDays >= INACTIVITY_THRESHOLD_DAYS;
            const hasNotice = Boolean(c.inactivity_notice_sent_at);
            const isResigning = c.approval_status === "APPROVED" && Boolean(c.resignation_requested);

            return el(
              "div",
              { className: "card" },
              el(
                "div",
                { className: "card-header" },
                el(
                  "div",
                  {},
                  el("h3", { className: "card-title" }, c.full_name || "Consultant"),
                  el("p", { className: "card-sub" }, `${c.specialization || "Personal Finance"} • ${c.years_experience ?? 0} yr(s) exp • Last active: ${formatDate(c.last_active_at)}${idleDays !== null ? ` (${idleDays}d ago)` : ""}`)
                ),
                el(
                  "div",
                  { className: "pill-row" },
                  isResigning ? el("span", { className: "pill danger" }, "Resignation Requested") : null,
                  isInactive ? el("span", { className: "pill warning" }, "Inactive 2+ mo") : null,
                  hasNotice ? el("span", { className: "pill warning" }, "Notice Sent") : null,
                  el("span", { className: `pill ${(c.approval_status || "PENDING").toLowerCase()}` }, c.approval_status || "PENDING")
                )
              ),
              c.bio ? el("p", { className: "card-body", style: "margin:4px 0 8px" }, c.bio) : null,
              isResigning
                ? el("div", { className: "snapshot-box" }, `Resignation reason: ${c.resignation_reason || "No reason provided."}\nRequested at: ${formatDate(c.resignation_requested_at)}`)
                : null,
              hasNotice ? el("p", { className: "muted" }, `Inactivity notice sent: ${formatDate(c.inactivity_notice_sent_at)}`) : null,
              c.approval_status === "REMOVED"
                ? el("p", { className: "muted" }, `Removed on ${formatDate(c.removed_at)} — ${c.removed_reason || "Removed by Operations Officer."}`)
                : null,
              c.approval_status === "APPROVED"
                ? el(
                    "div",
                    { className: "card-actions" },
                    isInactive && !hasNotice
                      ? el("button", { className: "btn btn-secondary", onClick: () => sendInactivityNotice(c) }, "Send Inactivity Notice")
                      : null,
                    el(
                      "button",
                      {
                        className: "btn btn-danger-outline",
                        onClick: () =>
                          openReasonModal({
                            title: "Remove Financial Consultant",
                            description: `Remove ${c.full_name} and revoke their FINANCIAL_CONSULTANT role?`,
                            label: "Removal reason",
                            placeholder: isResigning ? "Resignation approved" : "Inactive for 2+ months without confirmation",
                            confirmText: "Remove Consultant",
                            confirmDanger: true,
                            onConfirm: (reason) => removeConsultant(c, reason),
                          }),
                      },
                      isResigning ? "Approve Resignation & Remove" : "Remove Consultant"
                    )
                  )
                : null
            );
          })
        )
  );
}

// ---------- Financial Consultant Dashboard & Tabs ----------
function renderConsultantDashboard(fc, noticeBanner) {
  const openCount = state.openQueue.filter((c) => !state.skippedIds.has(c.id)).length;
  const activeSessions = state.assignedSessions.filter((s) => s.status === "ACTIVE");
  const closedSessions = state.assignedSessions.filter((s) => s.status === "CLOSED");
  const idleDays = daysSince(fc.last_active_at) ?? 0;

  return el(
    "div",
    {},
    el(
      "div",
      { className: "hero-banner" },
      el(
        "div",
        {},
        el("h2", {}, `Welcome, ${fc.full_name || state.user.displayName || "Consultant"}`),
        el("p", {}, `Verified Financial Consultant • Last active: ${formatDate(fc.last_active_at)}`)
      ),
      el(
        "div",
        { className: "hero-actions" },
        el("button", { className: "btn btn-white", onClick: confirmActive }, "Confirm Still Active"),
        el("button", { className: "btn btn-glass", onClick: () => { state.tab = "queue"; render(); } }, "View Open Queue")
      )
    ),
    noticeBanner,
    el(
      "div",
      { className: "stats-grid" },
      el(
        "button",
        { className: "stat-card", onClick: () => { state.tab = "queue"; render(); } },
        el("div", { className: "label" }, "Open Requests"),
        el("div", { className: "value warn" }, String(openCount)),
        el("div", { className: "hint" }, "Waiting for a consultant")
      ),
      el(
        "button",
        { className: "stat-card", onClick: () => { state.tab = "sessions"; render(); } },
        el("div", { className: "label" }, "My Active Sessions"),
        el("div", { className: "value primary" }, String(activeSessions.length)),
        el("div", { className: "hint" }, "Live chats in progress")
      ),
      el(
        "button",
        { className: "stat-card", onClick: () => { state.tab = "sessions"; render(); } },
        el("div", { className: "label" }, "Closed Sessions"),
        el("div", { className: "value mint" }, String(closedSessions.length)),
        el("div", { className: "hint" }, "Completed consultations")
      ),
      el(
        "button",
        { className: "stat-card", onClick: () => { state.tab = "status"; render(); } },
        el("div", { className: "label" }, "Days Since Active"),
        el("div", { className: `value ${idleDays >= INACTIVITY_THRESHOLD_DAYS ? "danger" : "mint"}` }, String(idleDays)),
        el("div", { className: "hint" }, `Threshold: ${INACTIVITY_THRESHOLD_DAYS} days (2 mo)`)
      )
    ),
    el(
      "div",
      { className: "dash-grid" },
      el(
        "div",
        { className: "card" },
        el("div", { className: "card-header" }, el("h3", { className: "card-title" }, "Open Queue Preview"), el("button", { className: "btn btn-secondary", style: "padding:6px 10px;font-size:12px", onClick: () => { state.tab = "queue"; render(); } }, "See all")),
        openCount === 0
          ? el("div", { className: "empty-state", style: "padding:24px" }, el("h3", {}, "Queue is clear"), el("p", {}, "New requests from Personal Account Holders appear here live."))
          : el(
              "div",
              { className: "mini-list" },
              state.openQueue
                .filter((c) => !state.skippedIds.has(c.id))
                .slice(0, 3)
                .map((req) =>
                  el(
                    "div",
                    { className: "mini-item" },
                    el("div", {}, el("strong", {}, req.topic || "Consultation"), el("span", {}, `From ${req.holder_name || "Account Holder"}`)),
                    el(
                      "button",
                      { className: "btn btn-primary", style: "padding:6px 12px;font-size:12px", disabled: Boolean(fc.resignation_requested), onClick: () => acceptConsultation(req) },
                      "Accept"
                    )
                  )
                )
            )
      ),
      el(
        "div",
        { className: "card" },
        el("div", { className: "card-header" }, el("h3", { className: "card-title" }, "Recent Sessions"), el("button", { className: "btn btn-secondary", style: "padding:6px 10px;font-size:12px", onClick: () => { state.tab = "sessions"; render(); } }, "Open chat")),
        state.assignedSessions.length === 0
          ? el("div", { className: "empty-state", style: "padding:24px" }, el("h3", {}, "No sessions yet"), el("p", {}, "Accept an open request to begin advising."))
          : el(
              "div",
              { className: "mini-list" },
              state.assignedSessions.slice(0, 4).map((s) =>
                el(
                  "div",
                  { className: "mini-item" },
                  el("div", {}, el("strong", {}, s.topic || "Consultation"), el("span", {}, `Client: ${s.holder_name || "—"}`)),
                  el(
                    "div",
                    { className: "pill-row" },
                    el("span", { className: `pill ${(s.status || "ACTIVE").toLowerCase()}` }, s.status),
                    el("button", { className: "btn btn-secondary", style: "padding:6px 10px;font-size:12px", onClick: () => { state.tab = "sessions"; selectChat(s.id); } }, "Chat")
                  )
                )
              )
            )
      )
    )
  );
}

function renderConsultantApplicationForm(existingApp, isRemoved) {
  const isPending = existingApp?.status === "PENDING";
  const isRejected = existingApp?.status === "REJECTED";
  const savedDocs = state.appDocsByAppId[state.user?.uid] || [];
  const queuedDocs = [];

  const fullNameInput = el("input", { type: "text", value: existingApp?.full_name || state.user.displayName || "", placeholder: "e.g., Dr. Amina Hassan", maxlength: "80" });
  const identityNoInput = el("input", { type: "text", value: existingApp?.identity_no || "", placeholder: "e.g., 950101-01-1234", maxlength: "40" });
  const emailInput = el("input", { type: "email", value: existingApp?.email || state.user.email || "", placeholder: "name@firm.my", maxlength: "160" });
  const phoneInput = el("input", { type: "tel", value: existingApp?.phone_number || "", placeholder: "+60123456789", maxlength: "24" });
  const licenseTypeSelect = el(
    "select",
    {},
    MALAYSIAN_LICENSE_TYPES.map((t) => el("option", { value: t, selected: (existingApp?.license_type || MALAYSIAN_LICENSE_TYPES[0]) === t ? "selected" : null }, t))
  );
  const licenseNumInput = el("input", { type: "text", value: existingApp?.license_no || existingApp?.license_number || existingApp?.credential_number || "", placeholder: "e.g., CMSRL/B1234/2026", maxlength: "60" });
  const defaultExpiryStr = existingApp?.license_expiry_millis
    ? new Date(Number(existingApp.license_expiry_millis)).toISOString().slice(0, 10)
    : "";
  const licenseExpiryInput = el("input", { type: "date", value: defaultExpiryStr });
  const qualSelect = el(
    "select",
    {},
    MALAYSIAN_QUALIFICATIONS.map((q) => el("option", { value: q, selected: (existingApp?.qualification || MALAYSIAN_QUALIFICATIONS[0]) === q ? "selected" : null }, q))
  );
  const qualSet = new Set(Array.isArray(existingApp?.qualifications) && existingApp.qualifications.length > 0 ? existingApp.qualifications : ["CFP"]);
  const firmInput = el("input", { type: "text", value: existingApp?.firm_name || existingApp?.principal_firm || "", placeholder: "e.g., Kenanga Investors Bhd", maxlength: "120" });
  const expInput = el("input", { type: "number", min: "0", max: "80", value: String(existingApp?.years_experience ?? 0), placeholder: "e.g., 5" });
  const specInput = el("input", { type: "text", value: existingApp?.specialization || "Personal Budgeting", placeholder: "e.g., Student Budgeting & Debt Management", maxlength: "80" });
  const bioInput = el("textarea", { rows: "3", placeholder: "Summarize your qualifications and advising experience (shown in FundFlow directory)." }, existingApp?.bio || "");
  const fitProperCb = el("input", { type: "checkbox", checked: Boolean(existingApp?.fit_proper_declared) });
  const termsCb = el("input", { type: "checkbox", checked: Boolean(existingApp?.terms_accepted) });
  const accuracyCb = el("input", { type: "checkbox", checked: Boolean(existingApp?.accuracy_confirmed) });
  const qualCodes = ["CFP", "IFP", "RFP", "SHARIAH_RFP", "CHFC", "CFA", "OTHER"];
  const qualChecks = qualCodes.map((code) => {
    const cb = el("input", {
      type: "checkbox",
      checked: qualSet.has(code),
      onChange: (e) => {
        if (e.target.checked) qualSet.add(code);
        else qualSet.delete(code);
      },
    });
    return el("label", { style: "display:inline-flex;align-items:center;gap:6px;margin-right:12px;font-weight:500;font-size:12.5px" }, cb, code);
  });

  // Child table APPLICATION_DOCUMENTS multi-upload builder
  const docTypeSelect = el(
    "select",
    {},
    APPLICATION_DOC_TYPES.map((d) => el("option", { value: d.value }, d.label))
  );
  const queuedListNode = el("div", { className: "doc-list" });

  function refreshQueuedList() {
    clear(queuedListNode);
    if (queuedDocs.length === 0) {
      queuedListNode.appendChild(el("p", { className: "muted", style: "margin:4px 0 0" }, "No new files queued yet."));
      return;
    }
    queuedDocs.forEach((item, idx) => {
      queuedListNode.appendChild(
        el(
          "div",
          { className: "doc-item" },
          el("div", {}, el("strong", {}, docTypeLabel(item.docType)), el("span", {}, `${item.fileKey}${item.fileData ? " • Preview attached" : " • Metadata reference"}`)),
          el(
            "button",
            {
              type: "button",
              className: "btn btn-secondary",
              style: "padding:4px 10px;font-size:11.5px",
              onClick: () => {
                queuedDocs.splice(idx, 1);
                refreshQueuedList();
              },
            },
            "Remove"
          )
        )
      );
    });
  }
  refreshQueuedList();

  const fileInput = el("input", {
    type: "file",
    accept: "image/*,application/pdf",
    onChange: async (e) => {
      const file = e.target.files?.[0];
      if (!file) return;
      try {
        let fileData = null;
        if (file.type.startsWith("image/")) {
          const res = await compressImageToBase64(file);
          fileData = res.base64Only;
        }
        queuedDocs.push({
          docType: docTypeSelect.value,
          fileKey: file.name.slice(0, 160),
          fileData,
        });
        e.target.value = "";
        refreshQueuedList();
        toast(`Added ${file.name} to upload queue.`, "success");
      } catch (err) {
        toast(err.message, "error");
      }
    },
  });

  return el(
    "div",
    {},
    el(
      "div",
      { className: "page-header" },
      el("div", {}, el("h1", {}, "Financial Consultant Application"), el("p", {}, "Submit your Malaysian licensing details & supporting documents for review (UC-05)."))
    ),
    isRemoved
      ? el(
          "div",
          { className: "banner danger" },
          el(
            "div",
            {},
            el("strong", {}, "Account Removed"),
            el("span", {}, `Your consultant role was removed on ${formatDate(state.myConsultantDoc?.removed_at)}. Reason: ${state.myConsultantDoc?.removed_reason || "Removed by Operations Officer."}`)
          )
        )
      : null,
    isPending
      ? el(
          "div",
          { className: "card" },
          el(
            "div",
            { className: "card-header" },
            el("h3", { className: "card-title" }, "Application Under Review"),
            el("span", { className: "pill pending" }, "PENDING")
          ),
          el(
            "div",
            { className: "snapshot-box" },
            `License: ${existingApp.license_type || "—"} (${existingApp.license_number || existingApp.credential_number || "—"})` +
              `\nQualification: ${existingApp.qualification || "—"}` +
              `\nPrincipal Firm: ${existingApp.principal_firm || "—"}` +
              `\nExperience: ${existingApp.years_experience ?? 0} year(s)`
          ),
          el("p", { className: "card-body", style: "margin-top:10px" }, "Once approved by an Operations Officer, you will unlock the Consultant Dashboard, Open Queue, and appear in the FundFlow in-app directory."),
          savedDocs.length > 0
            ? el(
                "div",
                { className: "doc-grid" },
                savedDocs.map((d) => {
                  const preview = safeImageDataUrl(d.file_data);
                  return el(
                    "div",
                    { className: "doc-preview-card" },
                    preview ? el("img", { src: preview, alt: docTypeLabel(d.doc_type) }) : null,
                    el("strong", {}, docTypeLabel(d.doc_type)),
                    el("span", {}, d.file_key || d.document_id)
                  );
                })
              )
            : null
        )
      : isRemoved
      ? null
      : el(
          "div",
          { className: "card" },
          isRejected
            ? el(
                "div",
                { className: "banner danger" },
                el("div", {}, el("strong", {}, "Application Rejected"), el("span", {}, `Reason: ${existingApp.review_reason || "Credentials could not be verified."} Update and resubmit below.`))
              )
            : null,
          el(
            "form",
            {
              className: "form-grid",
              onSubmit: async (e) => {
                e.preventDefault();
                if (!fullNameInput.value.trim() || !identityNoInput.value.trim() || !emailInput.value.trim() || !phoneInput.value.trim() || !licenseNumInput.value.trim() || !firmInput.value.trim() || !specInput.value.trim() || !bioInput.value.trim()) {
                  toast("Please fill in all required personal, license, and profile fields.", "error");
                  return;
                }
                const expiryMillis = licenseExpiryInput.value ? new Date(licenseExpiryInput.value + "T23:59:59Z").getTime() : 0;
                if (!Number.isFinite(expiryMillis) || expiryMillis <= Date.now()) {
                  toast("Please select a future license expiry date.", "error");
                  return;
                }
                if (qualSet.size === 0) {
                  toast("Select at least one professional qualification.", "error");
                  return;
                }
                if (!fitProperCb.checked || !termsCb.checked || !accuracyCb.checked) {
                  toast("Please accept all 3 required declarations.", "error");
                  return;
                }
                const yearsNum = Number.parseInt(expInput.value, 10);
                if (!Number.isFinite(yearsNum) || yearsNum < 0 || yearsNum > 80) {
                  toast("Years of experience must be between 0 and 80.", "error");
                  return;
                }
                const rawLic = String(licenseTypeSelect.value || "").toUpperCase();
                const regCat = rawLic.includes("BNM") && rawLic.includes("TAKAFUL")
                  ? "BNM_TAKAFUL_FA"
                  : rawLic.includes("BNM")
                  ? "BNM_FA"
                  : rawLic.includes("FIMM")
                  ? "FIMM_UTC"
                  : rawLic.includes("SC") || rawLic.includes("CMSRL")
                  ? "SC_CMSRL"
                  : "OTHER";
                await submitConsultantApplication(
                  {
                    fullName: fullNameInput.value.trim().slice(0, 80),
                    identityNo: identityNoInput.value.trim().slice(0, 40),
                    email: emailInput.value.trim().slice(0, 160),
                    phoneNumber: phoneInput.value.trim().slice(0, 24),
                    regulatoryCategory: regCat,
                    licenseType: licenseTypeSelect.value,
                    licenseNumber: licenseNumInput.value.trim().slice(0, 60),
                    licenseExpiryMillis: expiryMillis,
                    qualification: qualSelect.value,
                    qualifications: Array.from(qualSet),
                    principalFirm: firmInput.value.trim().slice(0, 120),
                    yearsExperience: yearsNum,
                    specialization: specInput.value.trim().slice(0, 80),
                    bio: bioInput.value.trim().slice(0, 400),
                    fitProperDeclared: fitProperCb.checked,
                    termsAccepted: termsCb.checked,
                    accuracyConfirmed: accuracyCb.checked,
                    documents: queuedDocs,
                  },
                  isRejected
                );
              },
            },
            el("div", { className: "field" }, el("label", {}, "Full Name (as per MyKad/Passport) *"), fullNameInput),
            el(
              "div",
              { className: "form-row-2" },
              el("div", { className: "field" }, el("label", {}, "Identity No. (MyKad / Passport) *"), identityNoInput),
              el("div", { className: "field" }, el("label", {}, "Phone Number *"), phoneInput)
            ),
            el("div", { className: "field" }, el("label", {}, "Contact Email *"), emailInput),
            el(
              "div",
              { className: "form-row-2" },
              el("div", { className: "field" }, el("label", {}, "Malaysian Regulatory Category *"), licenseTypeSelect),
              el("div", { className: "field" }, el("label", {}, "License Number *"), licenseNumInput)
            ),
            el(
              "div",
              { className: "form-row-2" },
              el("div", { className: "field" }, el("label", {}, "License Expiry Date *"), licenseExpiryInput),
              el("div", { className: "field" }, el("label", {}, "Years of Experience *"), expInput)
            ),
            el("div", { className: "field" }, el("label", {}, "Qualifications (APPLICATION_QUALIFICATION) *"), el("div", { style: "padding:6px 0" }, qualChecks)),
            el("div", { className: "field" }, el("label", {}, "Primary Qualification Label"), qualSelect),
            el("div", { className: "field" }, el("label", {}, "Principal Firm *"), firmInput),
            el("div", { className: "field" }, el("label", {}, "Specialization (App Directory) *"), specInput),
            el("div", { className: "field" }, el("label", {}, "Short Bio (App Directory) *"), bioInput),
            el(
              "div",
              { className: "field" },
              el("label", {}, "Required Declarations *"),
              el("div", { style: "display:flex;flex-direction:column;gap:8px;padding-top:4px;font-size:12.5px" },
                el("label", { style: "display:flex;align-items:center;gap:8px;font-weight:500" }, fitProperCb, "I declare that I am a fit and proper person under SC/BNM guidelines."),
                el("label", { style: "display:flex;align-items:center;gap:8px;font-weight:500" }, termsCb, "I accept the FundFlow Consultant Terms & Code of Conduct."),
                el("label", { style: "display:flex;align-items:center;gap:8px;font-weight:500" }, accuracyCb, "I confirm all submitted details and documents are accurate.")
              )
            ),
            el(
              "div",
              { className: "field" },
              el("label", {}, "Verification Documents (APPLICATION_DOCUMENTS)"),
              el(
                "div",
                { className: "doc-uploader" },
                el(
                  "div",
                  { className: "form-row-2" },
                  el("div", { className: "field" }, el("label", {}, "Document Type"), docTypeSelect),
                  el("div", { className: "field" }, el("label", {}, "Upload File (Image or PDF)"), fileInput)
                ),
                queuedListNode
              )
            ),
            savedDocs.length > 0
              ? el(
                  "div",
                  { className: "field" },
                  el("label", {}, `Previously Uploaded Documents (${savedDocs.length})`),
                  el(
                    "div",
                    { className: "doc-list" },
                    savedDocs.map((d) => el("div", { className: "doc-item" }, el("div", {}, el("strong", {}, docTypeLabel(d.doc_type)), el("span", {}, d.file_key || d.document_id))))
                  )
                )
              : null,
            el("button", { type: "submit", className: "btn btn-primary" }, isRejected ? "Resubmit Application" : "Submit Application")
          )
        )
  );
}

function renderConsultantContent() {
  const fc = state.myConsultantDoc;
  if (!fc || fc.approval_status !== "APPROVED") {
    return renderConsultantApplicationForm(state.myConsultantApp, fc?.approval_status === "REMOVED");
  }

  const idleDays = daysSince(fc.last_active_at);
  const needsConfirm = Boolean(fc.inactivity_notice_sent_at) || (idleDays !== null && idleDays >= INACTIVITY_THRESHOLD_DAYS);
  const noticeBanner = needsConfirm
    ? el(
        "div",
        { className: "banner warning" },
        el(
          "div",
          {},
          el("strong", {}, "Activity Confirmation Needed (UC-05)"),
          el(
            "span",
            {},
            fc.inactivity_notice_sent_at
              ? `An Operations Officer sent an inactivity notice on ${formatDate(fc.inactivity_notice_sent_at)}. Confirm you are still active to keep your account.`
              : `Your last recorded activity was ${idleDays} day(s) ago (2+ months).`
          )
        ),
        el("button", { className: "btn btn-primary", onClick: confirmActive }, "Confirm Still Active")
      )
    : null;

  if (state.tab === "dashboard") return renderConsultantDashboard(fc, noticeBanner);

  if (state.tab === "status") {
    return el(
      "div",
      {},
      el(
        "div",
        { className: "page-header" },
        el("div", {}, el("h1", {}, "Consultant Status & Resignation"), el("p", {}, "Manage your active status, last_active_at timestamp, and resignation request (UC-05)."))
      ),
      noticeBanner,
      el(
        "div",
        { className: "card-list" },
        el(
          "div",
          { className: "card" },
          el(
            "div",
            { className: "card-header" },
            el(
              "div",
              {},
              el("h3", { className: "card-title" }, fc.full_name || "Financial Consultant"),
              el("p", { className: "card-sub" }, `${fc.specialization || "Personal Finance"} • ${fc.years_experience ?? 0} yr(s) experience • Last active: ${formatDate(fc.last_active_at)}${idleDays !== null ? ` (${idleDays}d ago)` : ""}`)
            ),
            el(
              "div",
              { className: "pill-row" },
              fc.resignation_requested ? el("span", { className: "pill danger" }, "Resignation Pending") : null,
              el("span", { className: "pill approved" }, "APPROVED")
            )
          ),
          fc.bio ? el("div", { className: "snapshot-box" }, `Directory Bio:\n${fc.bio}`) : null,
          el("p", { className: "card-body", style: "margin-top:10px" }, "Consultants inactive for 2+ months receive an inactivity notice before removal by an Operations Officer. Accepting requests, replying in chat, or clicking Confirm Still Active updates your last_active_at."),
          el(
            "div",
            { className: "card-actions" },
            el("button", { className: "btn btn-mint", onClick: confirmActive }, "Confirm Still Active"),
            fc.resignation_requested
              ? null
              : el(
                  "button",
                  {
                    className: "btn btn-danger-outline",
                    onClick: () =>
                      openReasonModal({
                        title: "Request Resignation",
                        description: "Submit a resignation request to the Operations Officer for account removal.",
                        label: "Reason (optional)",
                        placeholder: "e.g., No longer available for advising",
                        confirmText: "Submit Resignation Request",
                        confirmDanger: true,
                        onConfirm: (reason) => requestResignation(reason),
                      }),
                  },
                  "Request Resignation"
                )
          ),
          fc.resignation_requested
            ? el("div", { className: "snapshot-box" }, `Resignation requested on ${formatDate(fc.resignation_requested_at)}\nReason: ${fc.resignation_reason || "—"}`)
            : null
        )
      )
    );
  }

  if (state.tab === "sessions") {
    const active = state.assignedSessions.find((s) => s.id === state.activeChatId) || null;
    const msgInput = el("input", { type: "text", placeholder: "Type your reply to the account holder…", maxlength: "1000" });

    return el(
      "div",
      {},
      el(
        "div",
        { className: "page-header" },
        el("div", {}, el("h1", {}, "My Consultation Sessions"), el("p", {}, "Real-time chat synced directly with the FundFlow Android app."))
      ),
      noticeBanner,
      state.assignedSessions.length === 0
        ? el("div", { className: "empty-state" }, el("h3", {}, "No assigned sessions yet"), el("p", {}, "Accept a request from the Open Queue to start advising."))
        : el(
            "div",
            { className: "chat-layout" },
            el(
              "div",
              { className: "chat-sessions" },
              state.assignedSessions.map((s) =>
                el(
                  "button",
                  { className: `session-item ${s.id === state.activeChatId ? "active" : ""}`, onClick: () => selectChat(s.id) },
                  el("div", { className: "card-header", style: "margin-bottom:4px" }, el("strong", {}, s.topic || "Consultation"), el("span", { className: `pill ${(s.status || "ACTIVE").toLowerCase()}` }, s.status)),
                  el("div", { className: "muted" }, s.holder_name || "Account Holder")
                )
              )
            ),
            active
              ? el(
                  "div",
                  { className: "chat-panel" },
                  el(
                    "div",
                    { className: "chat-panel-header" },
                    el("div", {}, el("strong", {}, active.topic), el("div", { className: "muted" }, `Client: ${active.holder_name} • ${active.status}`)),
                    active.status === "ACTIVE"
                      ? el("button", { className: "btn btn-secondary", onClick: () => closeConsultationSession(active.id) }, "End Session")
                      : null
                  ),
                  el(
                    "div",
                    { className: "chat-messages" },
                    el(
                      "div",
                      { className: "snapshot-box" },
                      `Question: ${active.question || ""}`
                    ),
                    renderSharedDataPreview(active),
                    state.activeMessages.length === 0
                      ? el("p", { className: "muted" }, "No messages yet. Say hello to start the session.")
                      : state.activeMessages.map((m) => {
                          const mine = m.sender_id === state.user.uid;
                          return el(
                            "div",
                            { className: `msg ${mine ? "mine" : "theirs"}` },
                            el("div", { className: "msg-meta" }, `${m.sender_name || m.sender_role} • ${formatDate(m.timestamp)}`),
                            el("div", {}, m.content || "")
                          );
                        })
                  ),
                  active.status === "ACTIVE"
                    ? el(
                        "form",
                        {
                          className: "chat-composer",
                          onSubmit: async (e) => {
                            e.preventDefault();
                            const text = msgInput.value;
                            if (!text.trim()) return;
                            msgInput.value = "";
                            await sendChatMessage(active, text);
                          },
                        },
                        msgInput,
                        el("button", { type: "submit", className: "btn btn-primary" }, "Send")
                      )
                    : null
                )
              : el("div", { className: "empty-state" }, el("h3", {}, "Select a session"), el("p", {}, "Choose a consultation on the left to view messages and reply."))
          )
    );
  }

  // Open Consultation Queue (UC-04 with Skip staying OPEN)
  const visibleOpen = state.openQueue.filter((c) => !state.skippedIds.has(c.id));
  const skippedCount = state.openQueue.filter((c) => state.skippedIds.has(c.id)).length;

  return el(
    "div",
    {},
    el(
      "div",
      { className: "page-header" },
      el("div", {}, el("h1", {}, `Open Consultation Queue (${visibleOpen.length})`), el("p", {}, "Accept a request to start chatting, or Skip to leave it OPEN for later or other consultants (UC-04).")),
      skippedCount > 0
        ? el("button", { className: "btn btn-secondary", onClick: () => { state.skippedIds.clear(); render(); } }, `Show skipped (${skippedCount})`)
        : null
    ),
    noticeBanner,
    fc.resignation_requested
      ? el("div", { className: "banner danger" }, el("div", {}, el("strong", {}, "Resignation Request Pending"), el("span", {}, "Your resignation request is waiting for the Operations Officer to remove your account.")))
      : null,
    visibleOpen.length === 0
      ? el(
          "div",
          { className: "empty-state" },
          el("h3", {}, skippedCount > 0 ? "All open requests skipped for now" : "No open requests"),
          el("p", {}, skippedCount > 0 ? "Skipped requests stay OPEN in Firestore. Click 'Show skipped' above to view them again." : "New consultation requests from account holders appear here live.")
        )
      : el(
          "div",
          { className: "card-list" },
          visibleOpen.map((req) => {
            return el(
              "div",
              { className: "card" },
              el(
                "div",
                { className: "card-header" },
                el("div", {}, el("h3", { className: "card-title" }, req.topic || "Consultation Request"), el("p", { className: "card-sub" }, `From: ${req.holder_name || "Account Holder"} • ${formatDate(req.created_at)}`)),
                el("span", { className: "pill open" }, "OPEN")
              ),
              el("p", { className: "card-body" }, req.question || ""),
              renderSharedDataPreview(req),
              el(
                "div",
                { className: "card-actions" },
                el("button", { className: "btn btn-primary", disabled: Boolean(fc.resignation_requested), onClick: () => acceptConsultation(req) }, "Accept & Open Chat"),
                el(
                  "button",
                  {
                    className: "btn btn-secondary",
                    onClick: () => {
                      state.skippedIds.add(req.id);
                      toast("Request skipped — remains OPEN in queue.");
                      render();
                    },
                  },
                  "Skip (Stay Open)"
                )
              )
            );
          })
        )
  );
}

function renderShell() {
  const isOfficerPortal = state.isOfficer && state.portal === "officer";
  const pendingStudents = state.studentRequests.filter((r) => r.status === "PENDING").length;
  const pendingApps = state.consultantApplications.filter((a) => a.status === "PENDING").length;
  const officerAlerts = state.allConsultants.filter(
    (c) => c.approval_status === "APPROVED" && (c.resignation_requested || (daysSince(c.last_active_at) ?? 0) >= INACTIVITY_THRESHOLD_DAYS)
  ).length;
  const openCount = state.openQueue.filter((c) => !state.skippedIds.has(c.id)).length;
  const activeSessionsCount = state.assignedSessions.filter((s) => s.status === "ACTIVE").length;

  const navItems = isOfficerPortal
    ? [
        { id: "dashboard", label: "Dashboard", badge: 0, tone: "" },
        { id: "consultants", label: "Financial Consultants", badge: officerAlerts, tone: "warn" },
        { id: "consultant_apps", label: "Consultant Apps", badge: pendingApps, tone: "" },
        { id: "student_reqs", label: "Student Requests", badge: pendingStudents, tone: "" },
        { id: "consultations", label: "Consultations", badge: 0, tone: "" },
      ]
    : [
        { id: "dashboard", label: "Dashboard", badge: 0, tone: "" },
        { id: "queue", label: "Open Queue", badge: openCount, tone: "" },
        { id: "sessions", label: "My Sessions & Chat", badge: activeSessionsCount, tone: "" },
        { id: "status", label: "Status & Resignation", badge: 0, tone: "" },
      ];

  return el(
    "div",
    { className: "shell" },
    el(
      "aside",
      { className: "sidebar" },
      el(
        "div",
        { className: "sidebar-brand" },
        el("div", { className: "brand-mark" }, "FF"),
        el("div", {}, el("strong", {}, "FundFlow"), el("span", {}, isOfficerPortal ? "Operations Officer" : "Financial Consultant"))
      ),
      state.isOfficer
        ? el(
            "div",
            { className: "role-switcher" },
            el(
              "button",
              { className: `role-btn ${state.portal === "officer" ? "active" : ""}`, onClick: () => { state.portal = "officer"; state.tab = "dashboard"; render(); } },
              "Officer"
            ),
            el(
              "button",
              { className: `role-btn ${state.portal === "consultant" ? "active" : ""}`, onClick: () => { state.portal = "consultant"; state.tab = "dashboard"; render(); } },
              "Consultant"
            )
          )
        : null,
      el(
        "nav",
        { className: "nav-list" },
        navItems.map((item) =>
          el(
            "button",
            { className: `nav-item ${state.tab === item.id ? "active" : ""}`, onClick: () => { state.tab = item.id; render(); } },
            el("span", {}, item.label),
            item.badge > 0 ? el("span", { className: `nav-badge ${item.tone}` }, String(item.badge)) : null
          )
        )
      ),
      el(
        "div",
        { className: "sidebar-footer" },
        el("div", { className: "user-chip" }, el("strong", {}, state.user.displayName || "FundFlow Staff"), el("span", {}, state.user.email || state.user.uid)),
        el("button", { className: "btn btn-secondary", onClick: handleSignOut }, "Sign Out")
      )
    ),
    el("main", { className: "main" }, isOfficerPortal ? renderOfficerContent() : renderConsultantContent())
  );
}

function render() {
  const root = document.getElementById("app");
  clear(root);
  if (!state.user) {
    root.appendChild(renderAuthView());
  } else {
    root.appendChild(renderShell());
  }
}

// ---------- Boot ----------
onAuthStateChanged(auth, async (user) => {
  state.user = user;
  if (!user) {
    state.isOfficer = false;
    clearListeners();
    consultantQueueSubscribedUid = null;
    render();
    return;
  }
  state.isOfficer = await detectOfficer(user);
  if (state.loginRole === "officer" && !state.isOfficer) {
    toast("Signed in account is not an Operations Officer — opened Financial Consultant portal.", "default");
  }
  state.portal = state.isOfficer && state.loginRole === "officer" ? "officer" : "consultant";
  state.tab = "dashboard";
  subscribeUserData(user);
  render();
});
