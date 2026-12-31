// FundFlow Web Portal — Firebase Configuration
// Connected to the SAME Firebase project and named Firestore database as the FundFlow Android app.
//
// NOTE: The apiKey below is a public Firebase client identifier (restricted by your Firebase Security Rules
// and authorized domains). If you register a dedicated Web App in Firebase Console -> Project Settings,
// you can optionally paste its appId below as well.

export const DATABASE_ID = "ai-studio-android-fundflow-275fb3e5-a6fc-4c81-9253-83b5673cfd52";
export const OFFICER_OFFICIAL_EMAIL = "ops@fundflow.my";
export const OFFICER_BOOTSTRAP_EMAIL = "s75412@ocean.umt.edu.my";
export const OFFICER_EMAILS = [OFFICER_OFFICIAL_EMAIL, OFFICER_BOOTSTRAP_EMAIL];
export const INACTIVITY_THRESHOLD_DAYS = 60; // 2 months (UC-05)

export const MALAYSIAN_LICENSE_TYPES = [
  "SC CMSRL",
  "BNM FA",
  "FIMM",
  "Other Malaysian License",
];

export const MALAYSIAN_QUALIFICATIONS = [
  "CFP",
  "IFP",
  "RFP",
  "ChFC",
  "Other",
];

export const APPLICATION_DOC_TYPES = [
  { value: "LICENSE_CERT", label: "Regulatory License Certificate (SC / BNM / FIMM)" },
  { value: "QUALIFICATION_CERT", label: "Qualification Certificate (CFP / IFP / RFP)" },
  { value: "PRINCIPAL_LETTER", label: "Principal Firm Authorisation Letter" },
  { value: "ID_VERIFICATION", label: "Identity Verification Document" },
];

export const firebaseConfig = {
  apiKey: "AIzaSyAwinb4io7puaLQ6f9vHubbWuRjUkLLH-c",
  authDomain: "gen-lang-client-0346897245.firebaseapp.com",
  projectId: "gen-lang-client-0346897245",
  storageBucket: "gen-lang-client-0346897245.firebasestorage.app",
  messagingSenderId: "591198398881",
  // Optional: fill in if you add a Web App in Firebase Console
  // appId: "1:591198398881:web:xxxxxxxxxxxxxxxx"
};
