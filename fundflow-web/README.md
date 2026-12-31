# FundFlow Web Portal (Operations Officer & Financial Consultant)

This standalone website connects directly to the **exact same Firebase project and named Firestore database** as your FundFlow Android app:

- **Project ID:** `gen-lang-client-0346897245`
- **Firestore Database ID:** `ai-studio-android-fundflow-275fb3e5-a6fc-4c81-9253-83b5673cfd52`
- **Bootstrap Operations Officer:** `s75412@ocean.umt.edu.my`

## How to open and run in VS Code

No build step or `npm install` is required — it uses standard HTML, CSS, and ES Modules with the Firebase Web SDK v10 CDN.

### Option 1: VS Code Live Server (Recommended)
1. Open the **`fundflow-web`** folder in VS Code.
2. Install the **Live Server** extension (by Ritwick Dey) if you don't already have it.
3. Right-click **`index.html`** and select **Open with Live Server**.
4. It opens in your browser (e.g., `http://127.0.0.1:5500/index.html`).

### Option 2: Built-in terminal
```bash
npx serve fundflow-web
```

## Firebase Console checklist (one-time)
1. **Authorized domains for Google Sign-In:**  
   In Firebase Console → **Authentication → Settings → Authorized domains**, ensure `localhost` and `127.0.0.1` are listed (required for `signInWithPopup` when running via Live Server).
2. **Optional Web App ID:**  
   `firebase-config.js` already contains your project's public client settings and named database ID. If you register a dedicated Web App under Firebase Console → Project Settings, you can paste its `appId` into `firebase-config.js`.

## Supported Workflows
### Operations Officer
- **Financial Consultants (UC-05):** view `last_active_at`, run the **2+ month inactivity check**, send inactivity notices (`inactivity_notice_sent_at`), review resignation requests, and **Remove Consultant** (`approval_status = "REMOVED"`, revokes `FINANCIAL_CONSULTANT` role).
- **Consultant Applications (UC-05):** inspect verification certificates and Approve (sets `last_active_at` and grants role) or Reject with a reason.
- **Student Requests (UC-02):** inspect enrolment proof images and Approve or Reject with a reason.
- **Consultations Overview:** read-only status list of open/active/closed consultations.

### Financial Consultant
- **Open Queue (UC-04):** view open consultation requests; **Accept & Open Chat** or **Skip (Stay Open)** (keeps the request `OPEN` in Firestore with a **Show skipped** button).
- **My Sessions & Live Chat:** real-time messaging synced directly with Personal Account Holders on the Android app, plus **End Session**.
- **Status & Resignation (UC-05):** shows `last_active_at` and inactivity notices, with **Confirm Still Active** (`confirmActive()`) and **Request Resignation** (`requestResignation()`).
- **Application Form:** non-approved users can submit or resubmit consultant credentials with a verification image.
