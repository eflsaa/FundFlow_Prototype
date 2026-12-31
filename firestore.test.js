const { test, before, after, beforeEach } = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const {
  initializeTestEnvironment,
  assertSucceeds,
  assertFails,
} = require('@firebase/rules-unit-testing');

const PROJECT_ID = 'demo-no-project';
const DB_ID = 'ai-studio-android-fundflow-275fb3e5-a6fc-4c81-9253-83b5673cfd52';

let testEnv;

function pastDate() {
  return new Date(Date.now() - 1000);
}

before(async () => {
  const rules = fs.readFileSync(path.join(__dirname, 'firestore.rules'), 'utf8');
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: '127.0.0.1',
      port: 8085,
    },
  });
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  await testEnv.clearFirestore();
});

test('Unauthenticated access denied across ERD collections', async () => {
  const db = testEnv.unauthenticatedContext().firestore(DB_ID);
  await assertFails(db.collection('users').doc('u1').get());
  await assertFails(db.collection('consultations').get());
  await assertFails(db.collection('student_subscription_requests').get());
});

test('Personal Account Holder CRUD on User, SavingsBalance, ExpenseRecord, FinancialPlan/Budget/Goal', async () => {
  const holder = testEnv.authenticatedContext('holder1', { email: 'alice@example.com', email_verified: true }).firestore(DB_ID);
  const other = testEnv.authenticatedContext('holder2', { email: 'bob@example.com', email_verified: true }).firestore(DB_ID);
  const now = pastDate();

  await assertSucceeds(holder.collection('users').doc('holder1').set({
    user_id: 'holder1',
    username: 'alice_ff',
    name: 'Alice',
    email: 'alice@example.com',
    phone_number: '+60123456789',
    date_of_birth: '2002-05-14',
    gender: 'Female',
    currency: 'MYR',
    monthly_income_target: 2000,
    created_at: now,
    updated_at: now,
  }));

  await assertSucceeds(holder.collection('users').doc('holder1').update({
    name: 'Alice Tan',
    profile_photo_data: 'iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mP8z8BQDwAEhQGAhKmMIQAAAABJRU5ErkJggg==',
    updated_at: now,
  }));

  await assertSucceeds(holder.collection('user_roles').doc('holder1_PERSONAL_ACCOUNT_HOLDER').set({
    user_id: 'holder1',
    role: 'PERSONAL_ACCOUNT_HOLDER',
    granted_at: now,
  }));

  await assertSucceeds(holder.collection('personal_account_holders').doc('holder1').set({
    holder_id: 'holder1',
    user_id: 'holder1',
    created_at: now,
  }));

  await assertSucceeds(holder.collection('users').doc('holder1').collection('savings_balances').doc('holder1').set({
    balance_id: 'holder1',
    holder_id: 'holder1',
    amount: 1500.5,
    updated_at: now,
  }));

  await assertSucceeds(holder.collection('users').doc('holder1').collection('expense_records').doc('exp1').set({
    expense_id: 'exp1',
    holder_id: 'holder1',
    amount: 25.0,
    category: 'Food & Dining',
    payment_method: 'E-Wallet',
    expense_date_millis: Date.now(),
    created_at: now,
    updated_at: now,
  }));

  await assertSucceeds(holder.collection('users').doc('holder1').collection('financial_plans').doc('plan1').set({
    plan_id: 'plan1',
    holder_id: 'holder1',
    plan_type: 'BUDGET',
    title: 'Food Budget',
    start_date_millis: Date.now(),
    end_date_millis: Date.now() + 86400000,
    created_at: now,
    updated_at: now,
  }));

  await assertSucceeds(holder.collection('users').doc('holder1').collection('budgets').doc('plan1').set({
    plan_id: 'plan1',
    holder_id: 'holder1',
    category: 'Food & Dining',
    limit_amount: 500,
    period_key: '2026-12',
    updated_at: now,
  }));

  // Cross-user isolation
  await assertFails(other.collection('users').doc('holder1').get());
  await assertFails(other.collection('users').doc('holder1').collection('expense_records').doc('exp1').get());
});

test('Subscription & Payment records enforce owner isolation', async () => {
  const holder = testEnv.authenticatedContext('holder1').firestore(DB_ID);
  const now = pastDate();

  await assertSucceeds(holder.collection('users').doc('holder1').collection('subscriptions').doc('sub1').set({
    subscription_id: 'sub1',
    holder_id: 'holder1',
    plan_type: 'PRO',
    status: 'ACTIVE',
    start_date_millis: Date.now(),
    updated_at: now,
  }));

  await assertSucceeds(holder.collection('users').doc('holder1').collection('payments').doc('pay1').set({
    payment_id: 'pay1',
    subscription_id: 'sub1',
    holder_id: 'holder1',
    payment_reference: 'DEMO-PAY-001',
    amount: 19.9,
    status: 'SUCCESS',
    payment_date: now,
  }));

  // Payments are immutable
  await assertFails(holder.collection('users').doc('holder1').collection('payments').doc('pay1').update({
    status: 'FAILED',
  }));
});

test('Operations Officer reviews StudentSubscriptionRequest and ConsultantApplication', async () => {
  const holder = testEnv.authenticatedContext('holder1').firestore(DB_ID);
  const applicant = testEnv.authenticatedContext('c1').firestore(DB_ID);
  const officer = testEnv.authenticatedContext('off1', {
    email: 's75412@ocean.umt.edu.my',
    email_verified: true,
  }).firestore(DB_ID);
  const now = pastDate();

  await assertSucceeds(holder.collection('student_subscription_requests').doc('sr1').set({
    request_id: 'sr1',
    holder_id: 'holder1',
    applicant_name: 'Alice',
    institution_name: 'Universiti Malaysia Terengganu (UMT)',
    matric_id: 'S75412',
    student_id_number: 'S75412',
    student_email: 's75412@ocean.umt.edu.my',
    document_key: 'enrolment_proof.png',
    status: 'PENDING',
    submitted_at: now,
    updated_at: now,
  }));

  await assertFails(holder.collection('student_subscription_requests').doc('sr1').update({
    status: 'APPROVED',
    reviewed_by: 'holder1',
    review_reason: 'self',
    updated_at: now,
  }));

  await assertSucceeds(officer.collection('student_subscription_requests').doc('sr1').update({
    status: 'APPROVED',
    reviewed_by: 'off1',
    review_reason: 'Valid enrolment',
    updated_at: now,
  }));

  await assertSucceeds(applicant.collection('consultant_applications').doc('c1').set({
    application_id: 'c1',
    user_id: 'c1',
    full_name: 'Dr. Ali',
    credential_number: 'CFP-100',
    specialization: 'Budgeting',
    bio: 'Certified financial planner.',
    status: 'PENDING',
    submitted_at: now,
    updated_at: now,
  }));

  await assertSucceeds(officer.collection('consultant_applications').doc('c1').update({
    status: 'APPROVED',
    reviewed_by: 'off1',
    review_reason: 'Verified',
    updated_at: now,
  }));

  await assertSucceeds(officer.collection('financial_consultants').doc('c1').set({
    consultant_id: 'c1',
    user_id: 'c1',
    full_name: 'Dr. Ali',
    approval_status: 'APPROVED',
    updated_at: now,
  }));
});

test('Consultation + ChatMessage workflow (snapshots & reports removed)', async () => {
  const holder = testEnv.authenticatedContext('holder1').firestore(DB_ID);
  const consultant = testEnv.authenticatedContext('c1').firestore(DB_ID);
  const officer = testEnv.authenticatedContext('off1', {
    email: 's75412@ocean.umt.edu.my',
    email_verified: true,
  }).firestore(DB_ID);
  const now = pastDate();

  await officer.collection('financial_consultants').doc('c1').set({
    consultant_id: 'c1',
    user_id: 'c1',
    full_name: 'Dr. Ali',
    approval_status: 'APPROVED',
    updated_at: now,
  });

  await assertSucceeds(holder.collection('consultations').doc('con1').set({
    consultation_id: 'con1',
    holder_id: 'holder1',
    holder_name: 'Alice',
    topic: 'Savings Plan',
    question: 'How should I budget?',
    status: 'OPEN',
    created_at: now,
    updated_at: now,
  }));

  // Removed collections must be denied by global safety net
  await assertFails(holder.collection('consultations').doc('con1').collection('shared_financial_snapshots').doc('con1').set({
    snapshot_id: 'con1',
    consultation_id: 'con1',
    holder_id: 'holder1',
    data_reference: 'Savings: RM 1500',
    shared_categories: ['Savings Balance'],
    consent_at: now,
  }));

  await assertFails(holder.collection('users').doc('holder1').collection('financial_reports').doc('r1').set({
    report_id: 'r1',
    holder_id: 'holder1',
    period: '2026-12',
    total_expenses: 500,
    current_savings: 1000,
    generated_at: now,
  }));

  await assertSucceeds(consultant.collection('consultations').doc('con1').update({
    consultant_id: 'c1',
    consultant_name: 'Dr. Ali',
    status: 'ACTIVE',
    updated_at: now,
  }));

  await assertSucceeds(holder.collection('consultations').doc('con1').collection('chat_messages').doc('m1').set({
    message_id: 'm1',
    consultation_id: 'con1',
    sender_id: 'holder1',
    sender_name: 'Alice',
    sender_role: 'CLIENT',
    content: 'Hello doctor!',
    participant_uids: ['holder1', 'c1'],
    timestamp: now,
  }));

  await assertSucceeds(consultant.collection('consultations').doc('con1').collection('chat_messages').doc('m2').set({
    message_id: 'm2',
    consultation_id: 'con1',
    sender_id: 'c1',
    sender_name: 'Dr. Ali',
    sender_role: 'CONSULTANT',
    content: 'Happy to help you build a realistic budget!',
    participant_uids: ['holder1', 'c1'],
    timestamp: now,
  }));
});

test('UC-05 FinancialConsultant last_active_at, confirmActive, requestResignation, and removeConsultant', async () => {
  const consultant = testEnv.authenticatedContext('c1').firestore(DB_ID);
  const other = testEnv.authenticatedContext('c2').firestore(DB_ID);
  const officer = testEnv.authenticatedContext('off1', {
    email: 's75412@ocean.umt.edu.my',
    email_verified: true,
  }).firestore(DB_ID);
  const now = pastDate();

  await assertSucceeds(officer.collection('financial_consultants').doc('c1').set({
    consultant_id: 'c1',
    user_id: 'c1',
    full_name: 'Dr. Ali',
    approval_status: 'APPROVED',
    last_active_at: now,
    resignation_requested: false,
    updated_at: now,
  }));

  // Officer sends inactivity notice
  await assertSucceeds(officer.collection('financial_consultants').doc('c1').update({
    inactivity_notice_sent_at: now,
    updated_at: now,
  }));

  // Consultant confirms still active (clears inactivity notice & refreshes last_active_at)
  await assertSucceeds(consultant.collection('financial_consultants').doc('c1').update({
    last_active_at: now,
    inactivity_notice_sent_at: null,
    updated_at: now,
  }));

  // Other user cannot touch consultant doc
  await assertFails(other.collection('financial_consultants').doc('c1').update({
    last_active_at: now,
    updated_at: now,
  }));

  // Consultant cannot change approval_status directly
  await assertFails(consultant.collection('financial_consultants').doc('c1').update({
    approval_status: 'REMOVED',
    updated_at: now,
  }));

  // Consultant requests resignation
  await assertSucceeds(consultant.collection('financial_consultants').doc('c1').update({
    resignation_requested: true,
    resignation_reason: 'Moving abroad',
    resignation_requested_at: now,
    updated_at: now,
  }));

  // Officer removes consultant
  await assertSucceeds(officer.collection('financial_consultants').doc('c1').update({
    approval_status: 'REMOVED',
    removed_at: now,
    removed_reason: 'Resignation approved',
    updated_at: now,
  }));

  // Once REMOVED, consultant can no longer confirm active
  await assertFails(consultant.collection('financial_consultants').doc('c1').update({
    last_active_at: now,
    updated_at: now,
  }));
});

test('Official ops@fundflow.my officer access, Malaysian consultant application fields, and application_documents child table', async () => {
  const applicant = testEnv.authenticatedContext('c_my').firestore(DB_ID);
  const other = testEnv.authenticatedContext('stranger').firestore(DB_ID);
  const opsVerified = testEnv.authenticatedContext('ops_official', {
    email: 'ops@fundflow.my',
    email_verified: true,
  }).firestore(DB_ID);
  const opsUnverified = testEnv.authenticatedContext('ops_fake', {
    email: 'ops@fundflow.my',
    email_verified: false,
  }).firestore(DB_ID);
  const now = pastDate();

  // Applicant submits Malaysian license details
  await assertSucceeds(applicant.collection('consultant_applications').doc('c_my').set({
    application_id: 'c_my',
    user_id: 'c_my',
    full_name: 'Pn. Farah Nadia',
    license_type: 'SC CMSRL',
    license_number: 'CMSRL/B8821/2026',
    qualification: 'CFP',
    principal_firm: 'Kenanga Investors Bhd',
    years_experience: 7,
    credential_number: 'CMSRL/B8821/2026',
    specialization: 'Student Budgeting & Wealth Planning',
    bio: 'Licensed financial planner with 7 years of advisory experience.',
    status: 'PENDING',
    submitted_at: now,
    updated_at: now,
  }));

  // Child table: APPLICATION_DOCUMENTS
  const docRef = applicant.collection('consultant_applications').doc('c_my').collection('application_documents').doc('doc1');
  await assertSucceeds(docRef.set({
    document_id: 'doc1',
    application_id: 'c_my',
    doc_type: 'LICENSE_CERT',
    file_key: 'cmsrl_cert.pdf',
    uploaded_at: now,
  }));

  // Owner & verified ops@fundflow.my can read; unverified & stranger cannot
  await assertSucceeds(applicant.collection('consultant_applications').doc('c_my').collection('application_documents').doc('doc1').get());
  await assertSucceeds(opsVerified.collection('consultant_applications').doc('c_my').collection('application_documents').doc('doc1').get());
  await assertFails(opsUnverified.collection('consultant_applications').doc('c_my').collection('application_documents').doc('doc1').get());
  await assertFails(other.collection('consultant_applications').doc('c_my').collection('application_documents').doc('doc1').get());

  // Child documents are immutable (no update)
  await assertFails(docRef.update({ file_key: 'tampered.pdf' }));

  // Unverified officer email cannot approve
  await assertFails(opsUnverified.collection('consultant_applications').doc('c_my').update({
    status: 'APPROVED',
    reviewed_by: 'ops_fake',
    review_reason: 'spoof',
    updated_at: now,
  }));

  // Verified official officer approves and populates directory profile
  await assertSucceeds(opsVerified.collection('consultant_applications').doc('c_my').update({
    status: 'APPROVED',
    reviewed_by: 'ops_official',
    review_reason: 'Malaysian SC license verified',
    updated_at: now,
  }));

  await assertSucceeds(opsVerified.collection('financial_consultants').doc('c_my').set({
    consultant_id: 'c_my',
    user_id: 'c_my',
    full_name: 'Pn. Farah Nadia',
    specialization: 'Student Budgeting & Wealth Planning',
    bio: 'Licensed financial planner with 7 years of advisory experience.',
    years_experience: 7,
    approval_status: 'APPROVED',
    last_active_at: now,
    updated_at: now,
  }));

  // Any signed-in user can browse APPROVED consultants in directory
  await assertSucceeds(other.collection('financial_consultants').doc('c_my').get());

  // Pending/Removed consultant profiles remain hidden from unrelated users
  await assertSucceeds(opsVerified.collection('financial_consultants').doc('c_removed').set({
    consultant_id: 'c_removed',
    user_id: 'c_removed',
    full_name: 'Inactive Consultant',
    specialization: 'Retirement',
    bio: 'Retired advisor.',
    years_experience: 12,
    approval_status: 'REMOVED',
    updated_at: now,
  }));
  await assertFails(other.collection('financial_consultants').doc('c_removed').get());
});

test('EXPENSE_FORECASTS stores Gemini ai_summary and saving_tips with owner isolation', async () => {
  const holder = testEnv.authenticatedContext('holder1').firestore(DB_ID);
  const other = testEnv.authenticatedContext('holder2').firestore(DB_ID);
  const now = pastDate();

  await assertSucceeds(holder.collection('users').doc('holder1').collection('expense_forecasts').doc('fc1').set({
    forecast_id: 'fc1',
    holder_id: 'holder1',
    predicted_amount: 1250.75,
    period_start_millis: Date.now(),
    period_end_millis: Date.now() + 86400000 * 30,
    ai_summary: 'Based on your spending, food and transport are your biggest categories.',
    saving_tips: '1. Meal prep on weekdays.\n2. Cap e-wallet top-ups weekly.',
    generated_at: now,
  }));

  await assertSucceeds(holder.collection('users').doc('holder1').collection('expense_forecasts').doc('fc1').get());
  await assertFails(other.collection('users').doc('holder1').collection('expense_forecasts').doc('fc1').get());
});

test('Latest ERD: users display_name/full_name/profile_photo_key and current_balances isolation', async () => {
  const holder = testEnv.authenticatedContext('h_erd', { email: 'erd@example.com', email_verified: true }).firestore(DB_ID);
  const other = testEnv.authenticatedContext('h_other', { email: 'other@example.com', email_verified: true }).firestore(DB_ID);
  const now = pastDate();

  await assertSucceeds(holder.collection('users').doc('h_erd').set({
    user_id: 'h_erd',
    username: 'erd_user',
    full_name: 'Aina Sofea',
    display_name: 'Aina',
    name: 'Aina',
    email: 'erd@example.com',
    profile_photo_key: 'avatar_aina.jpg',
    currency: 'MYR',
    monthly_income_target: 1800,
    created_at: now,
    updated_at: now,
  }));

  await assertSucceeds(holder.collection('users').doc('h_erd').collection('current_balances').doc('h_erd').set({
    balance_id: 'h_erd',
    holder_id: 'h_erd',
    amount: 2450.25,
    updated_at: now,
  }));

  await assertSucceeds(holder.collection('users').doc('h_erd').collection('current_balances').doc('h_erd').get());
  await assertFails(other.collection('users').doc('h_erd').collection('current_balances').doc('h_erd').get());
  await assertFails(other.collection('users').doc('h_erd').collection('current_balances').doc('h_erd').set({
    balance_id: 'h_erd',
    holder_id: 'h_erd',
    amount: 0,
    updated_at: now,
  }));
});

test('Latest ERD: consultant_applications full schema, declarations, application_qualifications, and application_id FK', async () => {
  const applicant = testEnv.authenticatedContext('c_new').firestore(DB_ID);
  const other = testEnv.authenticatedContext('stranger').firestore(DB_ID);
  const officer = testEnv.authenticatedContext('ops_ok', {
    email: 'ops@fundflow.my',
    email_verified: true,
  }).firestore(DB_ID);
  const now = pastDate();
  const futureExpiry = Date.now() + 86400000 * 365;

  await assertSucceeds(applicant.collection('consultant_applications').doc('c_new').set({
    application_id: 'c_new',
    user_id: 'c_new',
    full_name: 'En. Hakim Rizal',
    identity_no: '920415-10-5541',
    email: 'hakim@firm.my',
    phone_number: '+60198887766',
    photo_key: 'hakim_photo.jpg',
    id_document_key: 'hakim_mykad.jpg',
    regulatory_category: 'SC_CMSRL',
    license_no: 'CMSRL/B9912/2026',
    license_expiry_millis: futureExpiry,
    firm_name: 'Maybank Asset Management',
    license_cert_key: 'cmsrl_cert.jpg',
    years_experience: 6,
    specialization: 'Student Budgeting',
    bio: 'Licensed planner helping university students manage cash flow.',
    qualifications: ['CFP', 'IFP'],
    qualification_doc_key: 'cfp_cert.jpg',
    fit_proper_declared: true,
    terms_accepted: true,
    accuracy_confirmed: true,
    status: 'PENDING',
    submitted_at: now,
    updated_at: now,
  }));

  await assertSucceeds(applicant.collection('consultant_applications').doc('c_new').collection('application_qualifications').doc('CFP').set({
    application_id: 'c_new',
    qualification: 'CFP',
  }));
  await assertSucceeds(officer.collection('consultant_applications').doc('c_new').collection('application_qualifications').doc('CFP').get());
  await assertFails(other.collection('consultant_applications').doc('c_new').collection('application_qualifications').doc('CFP').get());

  await assertSucceeds(officer.collection('financial_consultants').doc('c_new').set({
    consultant_id: 'c_new',
    user_id: 'c_new',
    application_id: 'c_new',
    full_name: 'En. Hakim Rizal',
    specialization: 'Student Budgeting',
    bio: 'Licensed planner helping university students manage cash flow.',
    years_experience: 6,
    approval_status: 'APPROVED',
    last_active_at: now,
    updated_at: now,
  }));
});

test('Latest ERD: batched consultation + consultation_shared_data with consent & cross-user denial', async () => {
  const holder = testEnv.authenticatedContext('h_share').firestore(DB_ID);
  const consultant = testEnv.authenticatedContext('c_share').firestore(DB_ID);
  const stranger = testEnv.authenticatedContext('stranger2').firestore(DB_ID);
  const officer = testEnv.authenticatedContext('ops_ok', {
    email: 'ops@fundflow.my',
    email_verified: true,
  }).firestore(DB_ID);
  const now = pastDate();

  await officer.collection('financial_consultants').doc('c_share').set({
    consultant_id: 'c_share',
    user_id: 'c_share',
    full_name: 'Dr. Mei Ling',
    approval_status: 'APPROVED',
    updated_at: now,
  });

  const conRef = holder.collection('consultations').doc('con_shared');
  const sdRef = conRef.collection('consultation_shared_data').doc('CURRENT_BALANCE');
  const batch = holder.batch();
  batch.set(conRef, {
    consultation_id: 'con_shared',
    holder_id: 'h_share',
    holder_name: 'Aina',
    topic: 'Emergency Fund',
    question: 'Is my balance enough for 3 months?',
    shared_data: ['CURRENT_BALANCE'],
    shared_data_summary: 'Current Balance: RM 2,450.25',
    consent_at: now,
    status: 'OPEN',
    created_at: now,
    updated_at: now,
  });
  batch.set(sdRef, {
    consultation_id: 'con_shared',
    data_type: 'CURRENT_BALANCE',
    consented_at: now,
  });
  await assertSucceeds(batch.commit());

  // Stranger cannot read consultation or shared data
  await assertFails(stranger.collection('consultations').doc('con_shared').collection('consultation_shared_data').doc('CURRENT_BALANCE').get());

  // Consultant accepts consultation and can then read consented shared data
  await assertSucceeds(consultant.collection('consultations').doc('con_shared').update({
    consultant_id: 'c_share',
    consultant_name: 'Dr. Mei Ling',
    status: 'ACTIVE',
    updated_at: now,
  }));
  await assertSucceeds(consultant.collection('consultations').doc('con_shared').collection('consultation_shared_data').doc('CURRENT_BALANCE').get());
});
