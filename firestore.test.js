const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const assert = require("node:assert/strict");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

const SUPER_UID = "super_uid_1";
const KETUA_UID = "ketua_uid_2";
const WAKIL_UID = "wakil_uid_7";
const SEKRE_UID = "sekre_uid_3";
const BENDA_UID = "benda_uid_4";
const BENDA_RT_UID = "benda_rt_uid_6";
const ANGGOTA_UID = "anggota_uid_5";

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

async function seedRoles() {
  const now = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("system_meta").doc("bootstrap").set({
      initialized: true,
      superAdminUid: SUPER_UID,
      initializedAt: now,
    });
    const users = [
      [SUPER_UID, "superadmin", "Super Admin BAMPER", "SUPER_ADMIN", false],
      [KETUA_UID, "ketua08", "Ketua Umum", "KETUA", false],
      [WAKIL_UID, "wakilketua08", "Wakil Ketua", "WAKIL_KETUA", false],
      [SEKRE_UID, "sekretaris08", "Sekretaris Organisasi", "SEKRETARIS", false],
      [BENDA_UID, "bendahara08", "Bendahara Kas", "BENDAHARA", false],
      [BENDA_RT_UID, "bendaharart08", "Bendahara RT 01", "BENDAHARA_RT", false],
      [ANGGOTA_UID, "anggota08", "Anggota Aktif", "ANGGOTA", true],
    ];
    for (const [uid, username, fullName, role, mustChange] of users) {
      await db.collection("users").doc(uid).set({
        username,
        fullName,
        role,
        mustChangePassword: mustChange,
        active: true,
        createdAt: now,
        updatedAt: now,
      });
      await db.collection("usernames").doc(username).set({
        uid,
        active: true,
        createdAt: now,
      });
    }
  });
}

test("First-run Super Admin bootstrap batch succeeds once, enables all 7 reads, and locks afterwards", async () => {
  const now = new Date(Date.now() - 2000);
  const superDb = testEnv.authenticatedContext(SUPER_UID).firestore();

  const batch = superDb.batch();
  batch.set(superDb.collection("users").doc(SUPER_UID), {
    username: "alfy",
    fullName: "Alfy Super Admin",
    role: "SUPER_ADMIN",
    mustChangePassword: false,
    active: true,
    createdAt: now,
    updatedAt: now,
  });
  batch.set(superDb.collection("usernames").doc("alfy"), {
    uid: SUPER_UID,
    active: true,
    createdAt: now,
  });
  batch.set(superDb.collection("system_meta").doc("bootstrap"), {
    initialized: true,
    superAdminUid: SUPER_UID,
    initializedAt: now,
  });
  await assertSucceeds(batch.commit());

  // Immediately verify all 7 reads queried by MainFeatureViewModel
  await assertSucceeds(superDb.collection("finance_summary").doc("overview").get());
  await assertSucceeds(superDb.collection("transactions").get());
  await assertSucceeds(superDb.collection("agendas").get());
  await assertSucceeds(superDb.collection("polls").get());
  await assertSucceeds(superDb.collection("notifications").get());
  await assertSucceeds(superDb.collection("audit_logs").get());
  await assertSucceeds(superDb.collection("users").get());

  // Second bootstrap attempt by another user must fail
  const rogueDb = testEnv.authenticatedContext("rogue_1").firestore();
  await assertFails(
    rogueDb.collection("users").doc("rogue_1").set({
      username: "rogue",
      fullName: "Rogue Admin",
      role: "SUPER_ADMIN",
      mustChangePassword: false,
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("RBAC User management: only Super Admin can create/change roles; Anggota can clear mustChangePassword only", async () => {
  await seedRoles();
  const now = new Date(Date.now() - 2000);

  const superDb = testEnv.authenticatedContext(SUPER_UID).firestore();
  const anggotaDb = testEnv.authenticatedContext(ANGGOTA_UID).firestore();
  const sekreDb = testEnv.authenticatedContext(SEKRE_UID).firestore();

  // Super Admin creates a new member
  await assertSucceeds(
    superDb.collection("users").doc("new_member_1").set({
      username: "budi08",
      fullName: "Budi Santoso",
      role: "ANGGOTA",
      mustChangePassword: true,
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Anggota updates own mustChangePassword from true -> false
  await assertSucceeds(
    anggotaDb.collection("users").doc(ANGGOTA_UID).update({
      mustChangePassword: false,
      updatedAt: now,
    })
  );

  // Anggota cannot escalate role
  await assertFails(
    anggotaDb.collection("users").doc(ANGGOTA_UID).update({
      role: "SUPER_ADMIN",
      updatedAt: now,
    })
  );

  // Sekretaris cannot create users or change roles
  await assertFails(
    sekreDb.collection("users").doc(ANGGOTA_UID).update({
      role: "BENDAHARA",
      updatedAt: now,
    })
  );
});

test("Finance RBAC: Bendahara & Super Admin can write; Sekretaris/Ketua/Anggota are read-only", async () => {
  await seedRoles();
  const now = new Date(Date.now() - 2000);

  const bendaDb = testEnv.authenticatedContext(BENDA_UID).firestore();
  const superDb = testEnv.authenticatedContext(SUPER_UID).firestore();
  const sekreDb = testEnv.authenticatedContext(SEKRE_UID).firestore();
  const anggotaDb = testEnv.authenticatedContext(ANGGOTA_UID).firestore();

  const txPayload = {
    type: "INCOME",
    amount: 150000,
    category: "Iuran Kas",
    title: "Kas Rutin Desember",
    notes: "Setoran rapat bulanan",
    transactionDate: now,
    monthKey: "2026-12",
    recordedByUid: BENDA_UID,
    recordedByName: "Bendahara Kas",
    createdAt: now,
    updatedAt: now,
  };

  await assertSucceeds(bendaDb.collection("transactions").doc("tx_1").set(txPayload));
  await assertSucceeds(
    superDb.collection("transactions").doc("tx_2").set({
      ...txPayload,
      recordedByUid: SUPER_UID,
      recordedByName: "Super Admin BAMPER",
    })
  );

  // Anggota & Sekretaris can read transparently
  await assertSucceeds(anggotaDb.collection("transactions").get());
  await assertSucceeds(sekreDb.collection("transactions").get());

  // Anggota & Sekretaris cannot write transactions
  await assertFails(
    sekreDb.collection("transactions").doc("tx_3").set({
      ...txPayload,
      recordedByUid: SEKRE_UID,
    })
  );
  await assertFails(
    anggotaDb.collection("transactions").doc("tx_4").set({
      ...txPayload,
      recordedByUid: ANGGOTA_UID,
    })
  );
});

test("QR Attendance & Manual Edit by Sekretaris: member scans QR once; Sekretaris edits manually", async () => {
  await seedRoles();
  const now = new Date(Date.now() - 2000);

  const sekreDb = testEnv.authenticatedContext(SEKRE_UID).firestore();
  const anggotaDb = testEnv.authenticatedContext(ANGGOTA_UID).firestore();
  const bendaDb = testEnv.authenticatedContext(BENDA_UID).firestore();

  // Sekretaris creates agenda
  await assertSucceeds(
    sekreDb.collection("agendas").doc("ag_1").set({
      title: "Rapat Rutin BAMPER 08",
      description: "Pembahasan program bakti sosial",
      locationName: "Balai RW 08",
      eventAt: new Date(Date.now() + 86400000),
      qrToken: "TOKEN12345",
      qrActive: true,
      attendanceCount: 0,
      createdByUid: SEKRE_UID,
      createdByName: "Sekretaris Organisasi",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bendahara cannot create agendas
  await assertFails(
    bendaDb.collection("agendas").doc("ag_2").set({
      title: "Rapat Ilegal",
      description: "Test",
      locationName: "Balai",
      eventAt: new Date(Date.now() + 86400000),
      qrToken: "TOKEN99999",
      qrActive: true,
      attendanceCount: 0,
      createdByUid: BENDA_UID,
      createdByName: "Bendahara Kas",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Anggota scans QR atomically using batch
  const batch = anggotaDb.batch();
  batch.set(anggotaDb.collection("agendas").doc("ag_1").collection("attendances").doc(ANGGOTA_UID), {
    uid: ANGGOTA_UID,
    memberName: "Anggota Aktif",
    username: "anggota08",
    status: "HADIR",
    method: "QR_SCAN",
    note: "",
    scannedAt: now,
    updatedAt: now,
  });
  batch.update(anggotaDb.collection("agendas").doc("ag_1"), {
    attendanceCount: 1,
    updatedAt: now,
  });
  await assertSucceeds(batch.commit());

  // Sekretaris manually marks Bendahara as IZIN (failed QR or absent)
  await assertSucceeds(
    sekreDb.collection("agendas").doc("ag_1").collection("attendances").doc(BENDA_UID).set({
      uid: BENDA_UID,
      memberName: "Bendahara Kas",
      username: "bendahara08",
      status: "IZIN",
      method: "MANUAL_ADMIN",
      note: "Kamera bermasalah",
      editedByUid: SEKRE_UID,
      editedByName: "Sekretaris Organisasi",
      scannedAt: now,
      updatedAt: now,
    })
  );

  // Anggota cannot manually edit another user's attendance
  await assertFails(
    anggotaDb.collection("agendas").doc("ag_1").collection("attendances").doc(BENDA_UID).update({
      status: "HADIR",
      method: "MANUAL_ADMIN",
      editedByUid: ANGGOTA_UID,
      updatedAt: now,
    })
  );
});

test("Open Polls: 1 vote per UID, visible voter names & comments", async () => {
  await seedRoles();
  const now = new Date(Date.now() - 2000);

  const sekreDb = testEnv.authenticatedContext(SEKRE_UID).firestore();
  const anggotaDb = testEnv.authenticatedContext(ANGGOTA_UID).firestore();
  const bendaDb = testEnv.authenticatedContext(BENDA_UID).firestore();

  await assertSucceeds(
    sekreDb.collection("polls").doc("poll_1").set({
      question: "Lokasi Bakti Sosial Bulan Ini?",
      description: "Pilih lokasi prioritas",
      options: [
        { id: "opt_1", label: "RW 08", voteCount: 0 },
        { id: "opt_2", label: "Panti Asuhan", voteCount: 0 },
      ],
      totalVotes: 0,
      active: true,
      allowComments: true,
      createdByUid: SEKRE_UID,
      createdByName: "Sekretaris Organisasi",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Anggota casts 1 vote with comment atomically
  const voteBatch = anggotaDb.batch();
  voteBatch.set(anggotaDb.collection("polls").doc("poll_1").collection("votes").doc(ANGGOTA_UID), {
    uid: ANGGOTA_UID,
    voterName: "Anggota Aktif",
    voterUsername: "anggota08",
    voterRole: "ANGGOTA",
    optionId: "opt_1",
    optionLabel: "RW 08",
    commentText: "Setuju di RW 08 agar warga ikut berpartisipasi",
    votedAt: now,
  });
  voteBatch.update(anggotaDb.collection("polls").doc("poll_1"), {
    options: [
      { id: "opt_1", label: "RW 08", voteCount: 1 },
      { id: "opt_2", label: "Panti Asuhan", voteCount: 0 },
    ],
    totalVotes: 1,
    updatedAt: now,
  });
  await assertSucceeds(voteBatch.commit());

  // Duplicate vote by same UID must fail
  await assertFails(
    anggotaDb.collection("polls").doc("poll_1").collection("votes").doc(ANGGOTA_UID).set({
      uid: ANGGOTA_UID,
      voterName: "Anggota Aktif",
      voterUsername: "anggota08",
      voterRole: "ANGGOTA",
      optionId: "opt_2",
      optionLabel: "Panti Asuhan",
      commentText: "Ubah pilihan",
      votedAt: now,
    })
  );

  // Other users can transparently read who voted and their comments
  await assertSucceeds(bendaDb.collection("polls").doc("poll_1").collection("votes").get());
});

test("Super Admin excluded from attendance & Ketua blocked from audit_logs", async () => {
  await seedRoles();
  const now = new Date(Date.now() - 2000);

  const superDb = testEnv.authenticatedContext(SUPER_UID).firestore();
  const ketuaDb = testEnv.authenticatedContext(KETUA_UID).firestore();
  const sekreDb = testEnv.authenticatedContext(SEKRE_UID).firestore();

  await assertSucceeds(
    sekreDb.collection("agendas").doc("ag_2").set({
      title: "Rapat Pleno",
      description: "Koordinasi",
      locationName: "Sekretariat",
      eventAt: new Date(Date.now() + 86400000),
      qrToken: "ABC987654",
      qrActive: true,
      attendanceCount: 0,
      createdByUid: SEKRE_UID,
      createdByName: "Sekretaris Organisasi",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Super Admin cannot self-scan QR attendance
  const superScanBatch = superDb.batch();
  superScanBatch.set(superDb.collection("agendas").doc("ag_2").collection("attendances").doc(SUPER_UID), {
    uid: SUPER_UID,
    memberName: "Super Admin BAMPER",
    username: "superadmin",
    status: "HADIR",
    method: "QR_SCAN",
    note: "",
    scannedAt: now,
    updatedAt: now,
  });
  superScanBatch.update(superDb.collection("agendas").doc("ag_2"), {
    attendanceCount: 1,
    updatedAt: now,
  });
  await assertFails(superScanBatch.commit());

  // Sekretaris cannot mark Super Admin manually in attendance
  await assertFails(
    sekreDb.collection("agendas").doc("ag_2").collection("attendances").doc(SUPER_UID).set({
      uid: SUPER_UID,
      memberName: "Super Admin BAMPER",
      username: "superadmin",
      status: "HADIR",
      method: "MANUAL_ADMIN",
      note: "Coba absen superadmin",
      editedByUid: SEKRE_UID,
      editedByName: "Sekretaris Organisasi",
      scannedAt: now,
      updatedAt: now,
    })
  );

  // Ketua cannot list audit_logs; Super Admin can
  await assertFails(ketuaDb.collection("audit_logs").get());
  await assertSucceeds(superDb.collection("audit_logs").get());
});

test("Announcements RBAC: Super Admin, Ketua, Sekretaris, Bendahara can broadcast; Anggota reads only", async () => {
  await seedRoles();
  const now = new Date(Date.now() - 2000);

  const superDb = testEnv.authenticatedContext(SUPER_UID).firestore();
  const ketuaDb = testEnv.authenticatedContext(KETUA_UID).firestore();
  const sekreDb = testEnv.authenticatedContext(SEKRE_UID).firestore();
  const bendaDb = testEnv.authenticatedContext(BENDA_UID).firestore();
  const anggotaDb = testEnv.authenticatedContext(ANGGOTA_UID).firestore();

  const makePayload = (uid, name, role, title) => ({
    title,
    body: "Harap seluruh anggota hadir tepat waktu dengan atribut lengkap.",
    pinned: true,
    authorUid: uid,
    authorName: name,
    authorRole: role,
    createdAt: now,
    updatedAt: now,
  });

  await assertSucceeds(superDb.collection("announcements").doc("ann_1").set(makePayload(SUPER_UID, "Super Admin BAMPER", "SUPER_ADMIN", "Info Super Admin")));
  await assertSucceeds(ketuaDb.collection("announcements").doc("ann_2").set(makePayload(KETUA_UID, "Ketua Umum", "KETUA", "Arahan Ketua")));
  await assertSucceeds(sekreDb.collection("announcements").doc("ann_3").set(makePayload(SEKRE_UID, "Sekretaris Organisasi", "SEKRETARIS", "Info Sekretaris")));
  await assertSucceeds(bendaDb.collection("announcements").doc("ann_4").set(makePayload(BENDA_UID, "Bendahara Kas", "BENDAHARA", "Info Iuran Kas")));

  // Anggota reads announcements cleanly
  await assertSucceeds(anggotaDb.collection("announcements").get());

  // Anggota cannot create or delete announcements
  await assertFails(anggotaDb.collection("announcements").doc("ann_5").set(makePayload(ANGGOTA_UID, "Anggota Aktif", "ANGGOTA", "Ilegal")));
  await assertFails(anggotaDb.collection("announcements").doc("ann_1").delete());
});

test("Super Admin user deletion: only non-SUPER_ADMIN users & their records can be deleted by Super Admin", async () => {
  await seedRoles();
  const now = new Date(Date.now() - 2000);

  const superDb = testEnv.authenticatedContext(SUPER_UID).firestore();
  const ketuaDb = testEnv.authenticatedContext(KETUA_UID).firestore();
  const anggotaDb = testEnv.authenticatedContext(ANGGOTA_UID).firestore();

  // Seed another Super Admin plus sample attendance, vote, transaction, announcement, notification for ANGGOTA_UID
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc("super_uid_2").set({
      username: "superadmin2",
      fullName: "Super Admin Cadangan",
      role: "SUPER_ADMIN",
      mustChangePassword: false,
      active: true,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("agendas").doc("ag_del").set({
      title: "Rapat Evaluasi",
      description: "Pembahasan",
      locationName: "Sekretariat",
      eventAt: new Date(Date.now() + 86400000),
      qrToken: "DELTOKEN12",
      qrActive: true,
      attendanceCount: 1,
      createdByUid: KETUA_UID,
      createdByName: "Ketua Umum",
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("agendas").doc("ag_del").collection("attendances").doc(ANGGOTA_UID).set({
      uid: ANGGOTA_UID,
      memberName: "Anggota Aktif",
      username: "anggota08",
      status: "HADIR",
      method: "QR_SCAN",
      note: "",
      scannedAt: now,
      updatedAt: now,
    });
    await db.collection("polls").doc("poll_del").set({
      question: "Pilih jadwal rapat?",
      description: "",
      options: [
        { id: "opt_1", label: "Sabtu", voteCount: 1 },
        { id: "opt_2", label: "Minggu", voteCount: 0 },
      ],
      totalVotes: 1,
      active: true,
      allowComments: true,
      createdByUid: KETUA_UID,
      createdByName: "Ketua Umum",
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("polls").doc("poll_del").collection("votes").doc(ANGGOTA_UID).set({
      uid: ANGGOTA_UID,
      voterName: "Anggota Aktif",
      voterUsername: "anggota08",
      voterRole: "ANGGOTA",
      optionId: "opt_1",
      optionLabel: "Sabtu",
      commentText: "Siap",
      votedAt: now,
    });
  });

  // Non-Super Admin cannot delete users, attendances, or votes
  await assertFails(ketuaDb.collection("users").doc(ANGGOTA_UID).delete());
  await assertFails(anggotaDb.collection("agendas").doc("ag_del").collection("attendances").doc(ANGGOTA_UID).delete());
  await assertFails(ketuaDb.collection("polls").doc("poll_del").collection("votes").doc(ANGGOTA_UID).delete());

  // Super Admin cannot delete self, while stale secondary Super Admin docs can be cleaned during reset
  await assertFails(superDb.collection("users").doc(SUPER_UID).delete());
  await assertSucceeds(superDb.collection("users").doc("super_uid_2").delete());

  // Super Admin can delete non-SUPER_ADMIN user's attendance, vote, username mapping, and profile
  await assertSucceeds(superDb.collection("agendas").doc("ag_del").collection("attendances").doc(ANGGOTA_UID).delete());
  await assertSucceeds(superDb.collection("polls").doc("poll_del").collection("votes").doc(ANGGOTA_UID).delete());
  await assertSucceeds(superDb.collection("usernames").doc("anggota08").delete());
  await assertSucceeds(superDb.collection("users").doc(ANGGOTA_UID).delete());
});

test("Notifications, Polls, and Agendas deletion: Super Admin only; others denied", async () => {
  await seedRoles();
  const now = new Date(Date.now() - 2000);

  const superDb = testEnv.authenticatedContext(SUPER_UID).firestore();
  const sekreDb = testEnv.authenticatedContext(SEKRE_UID).firestore();
  const ketuaDb = testEnv.authenticatedContext(KETUA_UID).firestore();
  const anggotaDb = testEnv.authenticatedContext(ANGGOTA_UID).firestore();

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("notifications").doc("notif_1").set({
      title: "Agenda Baru",
      body: "Rapat besok malam",
      category: "AGENDA",
      referenceId: "ag_x",
      createdByUid: SEKRE_UID,
      createdAt: now,
    });
    await db.collection("agendas").doc("ag_x").set({
      title: "Rapat Bulanan",
      description: "Pembahasan rutin",
      locationName: "Sekretariat",
      eventAt: new Date(Date.now() + 86400000),
      qrToken: "QRTST12345",
      qrActive: true,
      attendanceCount: 1,
      createdByUid: SEKRE_UID,
      createdByName: "Sekretaris Organisasi",
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("agendas").doc("ag_x").collection("attendances").doc(ANGGOTA_UID).set({
      uid: ANGGOTA_UID,
      memberName: "Anggota Aktif",
      username: "anggota08",
      status: "HADIR",
      method: "QR_SCAN",
      note: "",
      scannedAt: now,
      updatedAt: now,
    });
    await db.collection("polls").doc("poll_x").set({
      question: "Pilih tanggal kegiatan?",
      description: "",
      options: [
        { id: "opt_1", label: "Sabtu", voteCount: 1 },
        { id: "opt_2", label: "Minggu", voteCount: 0 },
      ],
      totalVotes: 1,
      active: true,
      allowComments: true,
      createdByUid: KETUA_UID,
      createdByName: "Ketua Umum",
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("polls").doc("poll_x").collection("votes").doc(ANGGOTA_UID).set({
      uid: ANGGOTA_UID,
      voterName: "Anggota Aktif",
      voterUsername: "anggota08",
      voterRole: "ANGGOTA",
      optionId: "opt_1",
      optionLabel: "Sabtu",
      commentText: "Sabtu cocok",
      votedAt: now,
    });
  });

  // Non-Super Admin cannot delete notifications, agendas, or polls
  await assertFails(anggotaDb.collection("notifications").doc("notif_1").delete());
  await assertFails(sekreDb.collection("notifications").doc("notif_1").delete());
  await assertFails(sekreDb.collection("agendas").doc("ag_x").delete());
  await assertFails(ketuaDb.collection("agendas").doc("ag_x").delete());
  await assertFails(sekreDb.collection("polls").doc("poll_x").delete());
  await assertFails(ketuaDb.collection("polls").doc("poll_x").delete());

  // Super Admin can delete notification, subcollections, agenda, and poll
  await assertSucceeds(superDb.collection("notifications").doc("notif_1").delete());
  await assertSucceeds(superDb.collection("agendas").doc("ag_x").collection("attendances").doc(ANGGOTA_UID).delete());
  await assertSucceeds(superDb.collection("agendas").doc("ag_x").delete());
  await assertSucceeds(superDb.collection("polls").doc("poll_x").collection("votes").doc(ANGGOTA_UID).delete());
  await assertSucceeds(superDb.collection("polls").doc("poll_x").delete());
});

test("Password Reset Requests: unauthenticated PENDING create allowed; reads/resolve/delete restricted to Super Admin", async () => {
  await seedRoles();
  const now = new Date(Date.now() - 2000);

  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const anggotaDb = testEnv.authenticatedContext(ANGGOTA_UID).firestore();
  const ketuaDb = testEnv.authenticatedContext(KETUA_UID).firestore();
  const superDb = testEnv.authenticatedContext(SUPER_UID).firestore();

  // Unauthenticated user can submit a valid PENDING reset request
  await assertSucceeds(
    unauthDb.collection("password_reset_requests").doc("req_1").set({
      username: "anggota08",
      requesterName: "Anggota Aktif",
      contactOrNote: "WA 08123456789 lupa password",
      status: "PENDING",
      createdAt: now,
    })
  );

  // Unauthenticated user cannot forge RESOLVED status or resolved fields on create
  await assertFails(
    unauthDb.collection("password_reset_requests").doc("req_bad").set({
      username: "anggota08",
      requesterName: "Anggota Aktif",
      contactOrNote: "",
      status: "RESOLVED",
      createdAt: now,
    })
  );

  // Non-Super Admin (including unauthenticated, Anggota, Ketua) cannot read, update, or delete requests
  await assertFails(unauthDb.collection("password_reset_requests").get());
  await assertFails(anggotaDb.collection("password_reset_requests").get());
  await assertFails(ketuaDb.collection("password_reset_requests").get());
  await assertFails(
    ketuaDb.collection("password_reset_requests").doc("req_1").update({
      status: "RESOLVED",
      resolvedByUid: KETUA_UID,
      resolvedByName: "Ketua Umum",
      resolvedAt: now,
    })
  );
  await assertFails(ketuaDb.collection("password_reset_requests").doc("req_1").delete());

  // Super Admin can list, resolve, and delete requests
  await assertSucceeds(superDb.collection("password_reset_requests").get());
  await assertSucceeds(
    superDb.collection("password_reset_requests").doc("req_1").update({
      status: "RESOLVED",
      resolvedByUid: SUPER_UID,
      resolvedByName: "Super Admin BAMPER",
      resolvedAt: now,
    })
  );
  await assertSucceeds(superDb.collection("password_reset_requests").doc("req_1").delete());
});

test("In-app password reset migration & Audit Log deletion: Super Admin only; others denied", async () => {
  await seedRoles();
  const now = new Date(Date.now() - 2000);

  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const anggotaDb = testEnv.authenticatedContext(ANGGOTA_UID).firestore();
  const ketuaDb = testEnv.authenticatedContext(KETUA_UID).firestore();
  const superDb = testEnv.authenticatedContext(SUPER_UID).firestore();

  // Pre-login exact username lookup allowed; listing all usernames denied
  await assertSucceeds(unauthDb.collection("usernames").doc("anggota08").get());
  await assertFails(unauthDb.collection("usernames").get());

  // Seed sample attendance, poll vote, and audit log
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("agendas").doc("ag_mig").set({
      title: "Rapat Migrasi",
      description: "Test",
      locationName: "Sekretariat",
      eventAt: new Date(Date.now() + 86400000),
      qrToken: "MIGTOKEN12",
      qrActive: false,
      attendanceCount: 1,
      createdByUid: KETUA_UID,
      createdByName: "Ketua Umum",
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("agendas").doc("ag_mig").collection("attendances").doc(ANGGOTA_UID).set({
      uid: ANGGOTA_UID,
      memberName: "Anggota Aktif",
      username: "anggota08",
      status: "HADIR",
      method: "QR_SCAN",
      note: "",
      scannedAt: now,
      updatedAt: now,
    });
    await db.collection("polls").doc("poll_mig").set({
      question: "Polling tertutup?",
      description: "",
      options: [
        { id: "opt_1", label: "Ya", voteCount: 1 },
        { id: "opt_2", label: "Tidak", voteCount: 0 },
      ],
      totalVotes: 1,
      active: false,
      allowComments: true,
      createdByUid: KETUA_UID,
      createdByName: "Ketua Umum",
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("polls").doc("poll_mig").collection("votes").doc(ANGGOTA_UID).set({
      uid: ANGGOTA_UID,
      voterName: "Anggota Aktif",
      voterUsername: "anggota08",
      voterRole: "ANGGOTA",
      optionId: "opt_1",
      optionLabel: "Ya",
      commentText: "Setuju",
      votedAt: now,
    });
    await db.collection("audit_logs").doc("log_1").set({
      actorUid: SUPER_UID,
      actorName: "Super Admin BAMPER",
      actorRole: "SUPER_ADMIN",
      action: "CREATE_USER",
      targetSummary: "Buat akun @anggota08",
      createdAt: now,
    });
  });

  // Super Admin migrates anggota08 to new UID and authEmail
  const NEW_UID = "anggota_uid_new";
  await assertSucceeds(
    superDb.collection("users").doc(NEW_UID).set({
      username: "anggota08",
      fullName: "Anggota Aktif",
      role: "ANGGOTA",
      mustChangePassword: true,
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    superDb.collection("agendas").doc("ag_mig").collection("attendances").doc(NEW_UID).set({
      uid: NEW_UID,
      memberName: "Anggota Aktif",
      username: "anggota08",
      status: "HADIR",
      method: "QR_SCAN",
      note: "",
      scannedAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    superDb.collection("polls").doc("poll_mig").collection("votes").doc(NEW_UID).set({
      uid: NEW_UID,
      voterName: "Anggota Aktif",
      voterUsername: "anggota08",
      voterRole: "ANGGOTA",
      optionId: "opt_1",
      optionLabel: "Ya",
      commentText: "Setuju",
      votedAt: now,
    })
  );
  await assertSucceeds(
    superDb.collection("usernames").doc("anggota08").update({
      uid: NEW_UID,
      authEmail: "anggota08.r123456@bamper08.internal",
      active: true,
    })
  );
  await assertSucceeds(superDb.collection("users").doc(ANGGOTA_UID).delete());

  // Non-Super Admin cannot delete audit logs; Super Admin can
  await assertFails(anggotaDb.collection("audit_logs").doc("log_1").delete());
  await assertFails(ketuaDb.collection("audit_logs").doc("log_1").delete());
  await assertSucceeds(superDb.collection("audit_logs").doc("log_1").delete());
});

test("Profile self-name edit & Poll vote/comment update or Super Admin vote delete", async () => {
  await seedRoles();
  const now = new Date(Date.now() - 2000);

  const superDb = testEnv.authenticatedContext(SUPER_UID).firestore();
  const sekreDb = testEnv.authenticatedContext(SEKRE_UID).firestore();
  const anggotaDb = testEnv.authenticatedContext(ANGGOTA_UID).firestore();
  const bendaDb = testEnv.authenticatedContext(BENDA_UID).firestore();

  // Anggota can update own fullName, but cannot alter username or role
  await assertSucceeds(
    anggotaDb.collection("users").doc(ANGGOTA_UID).update({
      fullName: "Anggota Teladan 08",
      updatedAt: now,
    })
  );
  await assertFails(
    anggotaDb.collection("users").doc(ANGGOTA_UID).update({
      username: "anggota_baru",
      updatedAt: now,
    })
  );

  // Seed active poll
  await assertSucceeds(
    sekreDb.collection("polls").doc("poll_edit").set({
      question: "Jadwal Kerja Bakti?",
      description: "Pilih hari yang paling sesuai",
      options: [
        { id: "opt_1", label: "Sabtu Pagi", voteCount: 0 },
        { id: "opt_2", label: "Minggu Pagi", voteCount: 0 },
      ],
      totalVotes: 0,
      active: true,
      allowComments: true,
      createdByUid: SEKRE_UID,
      createdByName: "Sekretaris Organisasi",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Anggota casts initial vote on opt_1
  const vote1 = anggotaDb.batch();
  vote1.set(anggotaDb.collection("polls").doc("poll_edit").collection("votes").doc(ANGGOTA_UID), {
    uid: ANGGOTA_UID,
    voterName: "Anggota Teladan 08",
    voterUsername: "anggota08",
    voterRole: "ANGGOTA",
    optionId: "opt_1",
    optionLabel: "Sabtu Pagi",
    commentText: "Sabtu senggang",
    votedAt: now,
  });
  vote1.update(anggotaDb.collection("polls").doc("poll_edit"), {
    options: [
      { id: "opt_1", label: "Sabtu Pagi", voteCount: 1 },
      { id: "opt_2", label: "Minggu Pagi", voteCount: 0 },
    ],
    totalVotes: 1,
    updatedAt: now,
  });
  await assertSucceeds(vote1.commit());

  // Anggota updates choice (opt_1 -> opt_2) & comment while poll is active
  const editVote = anggotaDb.batch();
  editVote.update(anggotaDb.collection("polls").doc("poll_edit").collection("votes").doc(ANGGOTA_UID), {
    voterName: "Anggota Teladan 08",
    voterRole: "ANGGOTA",
    optionId: "opt_2",
    optionLabel: "Minggu Pagi",
    commentText: "Pindah Minggu pagi agar lebih ramai",
    votedAt: now,
  });
  editVote.update(anggotaDb.collection("polls").doc("poll_edit"), {
    options: [
      { id: "opt_1", label: "Sabtu Pagi", voteCount: 0 },
      { id: "opt_2", label: "Minggu Pagi", voteCount: 1 },
    ],
    updatedAt: now,
  });
  await assertSucceeds(editVote.commit());

  // Cross-user vote edit fails; vote inflation during edit fails
  await assertFails(
    bendaDb.collection("polls").doc("poll_edit").collection("votes").doc(ANGGOTA_UID).update({
      optionId: "opt_1",
      optionLabel: "Sabtu Pagi",
      commentText: "Diubah orang lain",
      votedAt: now,
    })
  );
  await assertFails(
    anggotaDb.collection("polls").doc("poll_edit").update({
      options: [
        { id: "opt_1", label: "Sabtu Pagi", voteCount: 0 },
        { id: "opt_2", label: "Minggu Pagi", voteCount: 2 },
      ],
      totalVotes: 2,
      updatedAt: now,
    })
  );

  // Non-Super Admin cannot delete another user's vote; Super Admin can delete vote + decrement totalVotes atomically
  await assertFails(
    sekreDb.collection("polls").doc("poll_edit").collection("votes").doc(ANGGOTA_UID).delete()
  );
  const adminDelete = superDb.batch();
  adminDelete.delete(superDb.collection("polls").doc("poll_edit").collection("votes").doc(ANGGOTA_UID));
  adminDelete.update(superDb.collection("polls").doc("poll_edit"), {
    options: [
      { id: "opt_1", label: "Sabtu Pagi", voteCount: 0 },
      { id: "opt_2", label: "Minggu Pagi", voteCount: 0 },
    ],
    totalVotes: 0,
    updatedAt: now,
  });
  await assertSucceeds(adminDelete.commit());

  // Closing poll blocks subsequent vote updates
  await assertSucceeds(
    sekreDb.collection("polls").doc("poll_edit").update({
      active: false,
      updatedAt: now,
    })
  );
  await assertFails(
    anggotaDb.collection("polls").doc("poll_edit").update({
      options: [
        { id: "opt_1", label: "Sabtu Pagi", voteCount: 0 },
        { id: "opt_2", label: "Minggu Pagi", voteCount: 0 },
      ],
      updatedAt: now,
    })
  );
});

test("Bendahara RT RBAC: can record new finance & announcements, blocked from editing/deleting transactions, agendas, polls, or audit_logs", async () => {
  await seedRoles();
  const now = new Date(Date.now() - 2000);

  const bendaRtDb = testEnv.authenticatedContext(BENDA_RT_UID).firestore();
  const bendaDb = testEnv.authenticatedContext(BENDA_UID).firestore();

  // Bendahara RT can record a new transaction + update finance_summary + create notification & audit_log atomically
  const batch = bendaRtDb.batch();
  batch.set(bendaRtDb.collection("transactions").doc("tx_rt_1"), {
    type: "INCOME",
    amount: 75000,
    category: "Iuran RT",
    title: "Iuran Warga RT 01",
    notes: "Setoran warga minggu pertama",
    transactionDate: now,
    monthKey: "2026-12",
    recordedByUid: BENDA_RT_UID,
    recordedByName: "Bendahara RT 01",
    createdAt: now,
    updatedAt: now,
  });
  batch.set(bendaRtDb.collection("finance_summary").doc("overview"), {
    totalIncome: 75000,
    totalExpense: 0,
    balance: 75000,
    transactionCount: 1,
    updatedByUid: BENDA_RT_UID,
    updatedByName: "Bendahara RT 01",
    updatedAt: now,
  });
  batch.set(bendaRtDb.collection("notifications").doc("notif_rt_1"), {
    title: "Laporan Kas: Pemasukan Baru",
    body: "Iuran Warga RT 01 • Rp75.000",
    category: "FINANCE",
    referenceId: "tx_rt_1",
    createdByUid: BENDA_RT_UID,
    createdAt: now,
  });
  batch.set(bendaRtDb.collection("audit_logs").doc("log_rt_1"), {
    actorUid: BENDA_RT_UID,
    actorName: "Bendahara RT 01",
    actorRole: "BENDAHARA_RT",
    action: "CREATE_TRANSACTION",
    targetSummary: "Pemasukan: Iuran Warga RT 01 (Rp75000)",
    createdAt: now,
  });
  await assertSucceeds(batch.commit());

  // Bendahara RT cannot edit or delete transactions (even own transaction)
  await assertFails(
    bendaRtDb.collection("transactions").doc("tx_rt_1").update({
      amount: 90000,
      updatedAt: now,
    })
  );
  await assertFails(bendaRtDb.collection("transactions").doc("tx_rt_1").delete());

  // Bendahara (main) CAN edit and delete transactions recorded by Bendahara RT
  await assertSucceeds(
    bendaDb.collection("transactions").doc("tx_rt_1").update({
      type: "INCOME",
      amount: 80000,
      category: "Iuran RT",
      title: "Iuran Warga RT 01 (Koreksi)",
      notes: "Dikoreksi Bendahara",
      transactionDate: now,
      monthKey: "2026-12",
      recordedByUid: BENDA_UID,
      recordedByName: "Bendahara Kas",
      updatedAt: now,
    })
  );
  await assertSucceeds(bendaDb.collection("transactions").doc("tx_rt_1").delete());

  // Bendahara RT CAN create & manage own announcement
  await assertSucceeds(
    bendaRtDb.collection("announcements").doc("ann_rt_1").set({
      title: "Info Iuran RT 01",
      body: "Penarikan iuran kas bulan ini dimulai minggu depan.",
      pinned: false,
      authorUid: BENDA_RT_UID,
      authorName: "Bendahara RT 01",
      authorRole: "BENDAHARA_RT",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bendahara RT CANNOT create agendas, polls, or list audit_logs
  await assertFails(
    bendaRtDb.collection("agendas").doc("ag_rt_illegal").set({
      title: "Rapat Ilegal",
      description: "Test",
      locationName: "Balai",
      eventAt: new Date(Date.now() + 86400000),
      qrToken: "RTILLEGAL1",
      qrActive: true,
      attendanceCount: 0,
      createdByUid: BENDA_RT_UID,
      createdByName: "Bendahara RT 01",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(bendaRtDb.collection("audit_logs").get());
});

test("Super Admin database cleanup wipes all operational data, resets cash to 0, clears audit_logs, and preserves Super Admin login", async () => {
  await seedRoles();
  const now = new Date(Date.now() - 2000);

  const superDb = testEnv.authenticatedContext(SUPER_UID).firestore();
  const ketuaDb = testEnv.authenticatedContext(KETUA_UID).firestore();

  // Seed rich operational records across all collections
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("agendas").doc("ag_clean_1").set({
      title: "Rapat Kerja Tahunan",
      description: "Pembahasan program kerja",
      locationName: "Balai Warga",
      eventAt: now,
      qrToken: "CLEANQR1",
      qrActive: true,
      attendanceCount: 1,
      createdByUid: KETUA_UID,
      createdByName: "Ketua Umum",
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("agendas").doc("ag_clean_1").collection("attendances").doc(ANGGOTA_UID).set({
      uid: ANGGOTA_UID,
      memberName: "Anggota Aktif",
      username: "anggota08",
      status: "HADIR",
      method: "QR_SCAN",
      scannedAt: now,
      updatedAt: now,
    });
    await db.collection("polls").doc("poll_clean_1").set({
      question: "Pilih tanggal kerja bakti?",
      description: "Voting anggota",
      options: [
        { id: "opt_1", label: "Minggu Pagi", voteCount: 1 },
        { id: "opt_2", label: "Sabtu Sore", voteCount: 0 },
      ],
      totalVotes: 1,
      active: true,
      allowComments: true,
      createdByUid: SEKRE_UID,
      createdByName: "Sekretaris Organisasi",
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("polls").doc("poll_clean_1").collection("votes").doc(ANGGOTA_UID).set({
      uid: ANGGOTA_UID,
      voterName: "Anggota Aktif",
      voterUsername: "anggota08",
      voterRole: "ANGGOTA",
      optionId: "opt_1",
      optionLabel: "Minggu Pagi",
      commentText: "Siap hadir",
      votedAt: now,
    });
    await db.collection("transactions").doc("tx_clean_1").set({
      type: "INCOME",
      amount: 250000,
      category: "Iuran Anggota",
      title: "Setoran Awal",
      notes: "Catatan uji",
      transactionDate: now,
      monthKey: "2026-12",
      recordedByUid: BENDA_UID,
      recordedByName: "Bendahara Kas",
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("finance_summary").doc("overview").set({
      totalIncome: 250000,
      totalExpense: 0,
      balance: 250000,
      transactionCount: 1,
      updatedByUid: BENDA_UID,
      updatedByName: "Bendahara Kas",
      updatedAt: now,
    });
    await db.collection("announcements").doc("ann_clean_1").set({
      title: "Pengumuman Uji",
      body: "Isi pengumuman uji coba.",
      pinned: true,
      authorUid: KETUA_UID,
      authorName: "Ketua Umum",
      authorRole: "KETUA",
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("notifications").doc("notif_clean_1").set({
      title: "Notifikasi Uji",
      body: "Isi notifikasi",
      category: "ANNOUNCEMENT",
      referenceId: "ann_clean_1",
      createdByUid: KETUA_UID,
      createdAt: now,
    });
    await db.collection("password_reset_requests").doc("reset_clean_1").set({
      username: "anggota08",
      requesterName: "Anggota Aktif",
      contactOrNote: "08123456789",
      status: "PENDING",
      createdAt: now,
    });
    await db.collection("users").doc("super_uid_old").set({
      username: "super_lama",
      fullName: "Super Admin Lama",
      role: "SUPER_ADMIN",
      mustChangePassword: false,
      active: true,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("usernames").doc("super_lama").set({
      uid: "super_uid_old",
      authEmail: "super_lama@bamper08.internal",
      active: true,
      createdAt: now,
    });
    await db.collection("usernames").doc("akun_yatim_lama").set({
      uid: "uid_hilang_lama",
      authEmail: "akun_yatim_lama@bamper08.internal",
      active: true,
      createdAt: now,
    });
    await db.collection("audit_logs").doc("log_clean_1").set({
      actorUid: SUPER_UID,
      actorName: "Super Admin BAMPER",
      actorRole: "SUPER_ADMIN",
      action: "CREATE_USER",
      targetSummary: "Buat akun @anggota08",
      createdAt: now,
    });
  });

  // Non-Super Admin cannot wipe data, list usernames, or delete audit logs/users
  await assertFails(ketuaDb.collection("agendas").doc("ag_clean_1").delete());
  await assertFails(ketuaDb.collection("audit_logs").doc("log_clean_1").delete());
  await assertFails(ketuaDb.collection("users").doc(ANGGOTA_UID).delete());
  await assertFails(ketuaDb.collection("usernames").get());

  // 1. Delete subcollections before parents
  await assertSucceeds(
    superDb.collection("agendas").doc("ag_clean_1").collection("attendances").doc(ANGGOTA_UID).delete()
  );
  await assertSucceeds(superDb.collection("agendas").doc("ag_clean_1").delete());

  await assertSucceeds(
    superDb.collection("polls").doc("poll_clean_1").collection("votes").doc(ANGGOTA_UID).delete()
  );
  await assertSucceeds(superDb.collection("polls").doc("poll_clean_1").delete());

  // 2. Delete transactions & reset finance_summary/overview to zero
  await assertSucceeds(superDb.collection("transactions").doc("tx_clean_1").delete());
  await assertSucceeds(
    superDb.collection("finance_summary").doc("overview").set({
      totalIncome: 0,
      totalExpense: 0,
      balance: 0,
      transactionCount: 0,
      updatedByUid: SUPER_UID,
      updatedByName: "Super Admin BAMPER",
      updatedAt: now,
    })
  );

  // 3. Delete announcements, notifications, reset requests
  await assertSucceeds(superDb.collection("announcements").doc("ann_clean_1").delete());
  await assertSucceeds(superDb.collection("notifications").doc("notif_clean_1").delete());
  await assertSucceeds(superDb.collection("password_reset_requests").doc("reset_clean_1").delete());

  // 4. List all usernames (including orphans) & delete every user/mapping except active logged-in Super Admin
  const allUsernamesSnap = await assertSucceeds(superDb.collection("usernames").get());
  for (const doc of allUsernamesSnap.docs) {
    if (doc.id !== "superadmin") {
      await assertSucceeds(doc.ref.delete());
    }
  }
  const allUsersSnap = await assertSucceeds(superDb.collection("users").get());
  for (const doc of allUsersSnap.docs) {
    if (doc.id !== SUPER_UID) {
      await assertSucceeds(doc.ref.delete());
    }
  }
  await assertFails(superDb.collection("users").doc(SUPER_UID).delete());

  // 5. Delete all audit_logs last
  await assertSucceeds(superDb.collection("audit_logs").doc("log_clean_1").delete());

  // Verify database state: empty operational collections & ONLY logged-in Super Admin + its username + bootstrap preserved
  const usersAfter = await superDb.collection("users").get();
  assert.equal(usersAfter.size, 1);
  assert.equal(usersAfter.docs[0].id, SUPER_UID);
  assert.equal(usersAfter.docs[0].data().role, "SUPER_ADMIN");

  const usernamesAfter = await superDb.collection("usernames").get();
  assert.equal(usernamesAfter.size, 1);
  assert.equal(usernamesAfter.docs[0].id, "superadmin");
  assert.equal(usernamesAfter.docs[0].data().uid, SUPER_UID);

  const bootstrapSnap = await superDb.collection("system_meta").doc("bootstrap").get();
  assert.equal(bootstrapSnap.exists, true);

  const summaryAfter = await superDb.collection("finance_summary").doc("overview").get();
  assert.equal(summaryAfter.data().balance, 0);
  assert.equal(summaryAfter.data().transactionCount, 0);

  for (const emptyCol of ["agendas", "polls", "transactions", "announcements", "notifications", "password_reset_requests", "audit_logs"]) {
    const snap = await superDb.collection(emptyCol).get();
    assert.equal(snap.size, 0, `${emptyCol} should be empty after cleanup`);
  }
});

test("Wakil Ketua RBAC: matches Ketua permissions (Agenda, QR, Poll, Announcement, self QR) & blocked from Finance/Audit/Delete", async () => {
  await seedRoles();
  const now = new Date(Date.now() - 2000);

  const wakilDb = testEnv.authenticatedContext(WAKIL_UID).firestore();

  // Wakil Ketua creates agenda & toggles QR
  await assertSucceeds(
    wakilDb.collection("agendas").doc("ag_wakil_1").set({
      title: "Rapat Koordinasi Wakil Ketua",
      description: "Pembahasan acara kampung",
      locationName: "Pendopo RW 08",
      eventAt: new Date(Date.now() + 86400000),
      qrToken: "WAKILQR12",
      qrActive: true,
      attendanceCount: 0,
      createdByUid: WAKIL_UID,
      createdByName: "Wakil Ketua",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Wakil Ketua self-scans QR attendance atomically
  const scanBatch = wakilDb.batch();
  scanBatch.set(wakilDb.collection("agendas").doc("ag_wakil_1").collection("attendances").doc(WAKIL_UID), {
    uid: WAKIL_UID,
    memberName: "Wakil Ketua",
    username: "wakilketua08",
    status: "HADIR",
    method: "QR_SCAN",
    note: "",
    scannedAt: now,
    updatedAt: now,
  });
  scanBatch.update(wakilDb.collection("agendas").doc("ag_wakil_1"), {
    attendanceCount: 1,
    updatedAt: now,
  });
  await assertSucceeds(scanBatch.commit());

  // Wakil Ketua edits manual attendance for Anggota
  await assertSucceeds(
    wakilDb.collection("agendas").doc("ag_wakil_1").collection("attendances").doc(ANGGOTA_UID).set({
      uid: ANGGOTA_UID,
      memberName: "Anggota Aktif",
      username: "anggota08",
      status: "IZIN",
      method: "MANUAL_ADMIN",
      note: "Izin kerja lembur",
      editedByUid: WAKIL_UID,
      editedByName: "Wakil Ketua",
      scannedAt: now,
      updatedAt: now,
    })
  );

  // Wakil Ketua creates poll & announcement
  await assertSucceeds(
    wakilDb.collection("polls").doc("poll_wakil_1").set({
      question: "Tema Acara HUT RI?",
      description: "Pilih konsep utama",
      options: [
        { id: "opt_1", label: "Karnaval", voteCount: 0 },
        { id: "opt_2", label: "Pentas Seni", voteCount: 0 },
      ],
      totalVotes: 0,
      active: true,
      allowComments: true,
      createdByUid: WAKIL_UID,
      createdByName: "Wakil Ketua",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    wakilDb.collection("announcements").doc("ann_wakil_1").set({
      title: "Undangan Rapat Wakil Ketua",
      body: "Seluruh koordinator seksi diharap hadir tepat waktu.",
      pinned: false,
      authorUid: WAKIL_UID,
      authorName: "Wakil Ketua",
      authorRole: "WAKIL_KETUA",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Wakil Ketua CANNOT write finance, list audit_logs, or delete agendas/polls/users
  await assertFails(
    wakilDb.collection("transactions").doc("tx_wakil_illegal").set({
      type: "INCOME",
      amount: 50000,
      category: "Kas",
      title: "Ilegal",
      notes: "",
      transactionDate: now,
      monthKey: "2026-12",
      recordedByUid: WAKIL_UID,
      recordedByName: "Wakil Ketua",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(wakilDb.collection("audit_logs").get());
  await assertFails(wakilDb.collection("agendas").doc("ag_wakil_1").delete());
  await assertFails(wakilDb.collection("polls").doc("poll_wakil_1").delete());
  await assertFails(wakilDb.collection("users").doc(ANGGOTA_UID).delete());
});

test("Username Change: only Super Admin can change usernames & migrate username mappings", async () => {
  await seedRoles();
  const now = new Date(Date.now() - 2000);

  const superDb = testEnv.authenticatedContext(SUPER_UID).firestore();
  const wakilDb = testEnv.authenticatedContext(WAKIL_UID).firestore();
  const ketuaDb = testEnv.authenticatedContext(KETUA_UID).firestore();
  const anggotaDb = testEnv.authenticatedContext(ANGGOTA_UID).firestore();

  // Non-Super Admin cannot change own or anyone else's username
  await assertFails(
    anggotaDb.collection("users").doc(ANGGOTA_UID).update({
      username: "anggota08_baru",
      updatedAt: now,
    })
  );
  await assertFails(
    wakilDb.collection("users").doc(WAKIL_UID).update({
      username: "wakil_baru",
      updatedAt: now,
    })
  );
  await assertFails(
    ketuaDb.collection("users").doc(ANGGOTA_UID).update({
      username: "anggota08_ketua",
      updatedAt: now,
    })
  );
  await assertFails(
    ketuaDb.collection("usernames").doc("anggota08_ketua").set({
      uid: ANGGOTA_UID,
      authEmail: "anggota08@bamper08.internal",
      active: true,
      createdAt: now,
    })
  );

  // Super Admin atomically updates anggota08 -> anggota08_baru & migrates usernames mapping
  const batchMember = superDb.batch();
  batchMember.update(superDb.collection("users").doc(ANGGOTA_UID), {
    username: "anggota08_baru",
    updatedAt: now,
  });
  batchMember.set(superDb.collection("usernames").doc("anggota08_baru"), {
    uid: ANGGOTA_UID,
    authEmail: "anggota08@bamper08.internal",
    active: true,
    createdAt: now,
  });
  batchMember.delete(superDb.collection("usernames").doc("anggota08"));
  await assertSucceeds(batchMember.commit());

  const oldMap = await superDb.collection("usernames").doc("anggota08").get();
  const newMap = await superDb.collection("usernames").doc("anggota08_baru").get();
  assert.equal(oldMap.exists, false);
  assert.equal(newMap.exists, true);
  assert.equal(newMap.data().authEmail, "anggota08@bamper08.internal");

  // Super Admin can also update own username while keeping role=SUPER_ADMIN & active=true
  const batchSelf = superDb.batch();
  batchSelf.update(superDb.collection("users").doc(SUPER_UID), {
    username: "superadmin_baru",
    fullName: "Super Admin Utama",
    updatedAt: now,
  });
  batchSelf.set(superDb.collection("usernames").doc("superadmin_baru"), {
    uid: SUPER_UID,
    authEmail: "superadmin@bamper08.internal",
    active: true,
    createdAt: now,
  });
  batchSelf.delete(superDb.collection("usernames").doc("superadmin"));
  await assertSucceeds(batchSelf.commit());
});

test("App Update Config (/system_meta/app_update): Super Admin writes Drive link; active users read; others denied write", async () => {
  await seedRoles();
  const now = new Date(Date.now() - 2000);

  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const superDb = testEnv.authenticatedContext(SUPER_UID).firestore();
  const wakilDb = testEnv.authenticatedContext(WAKIL_UID).firestore();
  const anggotaDb = testEnv.authenticatedContext(ANGGOTA_UID).firestore();

  const validUpdatePayload = {
    latestVersionCode: 2,
    latestVersionName: "1.1.0",
    driveUrl: "https://drive.google.com/file/d/bamper08-v110/view?usp=sharing",
    releaseNotes: "Menambahkan peran Wakil Ketua dan fitur cek update.",
    updatedByUid: SUPER_UID,
    updatedByName: "Super Admin BAMPER",
    updatedAt: now,
  };

  // Non-Super Admin cannot create or update /system_meta/app_update
  await assertFails(
    wakilDb.collection("system_meta").doc("app_update").set({
      ...validUpdatePayload,
      updatedByUid: WAKIL_UID,
      updatedByName: "Wakil Ketua",
    })
  );
  await assertFails(
    anggotaDb.collection("system_meta").doc("app_update").set({
      ...validUpdatePayload,
      updatedByUid: ANGGOTA_UID,
      updatedByName: "Anggota Aktif",
    })
  );

  // Invalid Drive URL rejected even for Super Admin
  await assertFails(
    superDb.collection("system_meta").doc("app_update").set({
      ...validUpdatePayload,
      driveUrl: "ftp://invalid-url",
    })
  );

  // Super Admin publishes valid update config
  await assertSucceeds(
    superDb.collection("system_meta").doc("app_update").set(validUpdatePayload)
  );

  // Active users can read update config; unauthenticated cannot read or list system_meta
  await assertSucceeds(anggotaDb.collection("system_meta").doc("app_update").get());
  await assertSucceeds(wakilDb.collection("system_meta").doc("app_update").get());
  await assertFails(unauthDb.collection("system_meta").doc("app_update").get());
  await assertFails(anggotaDb.collection("system_meta").get());

  // Non-Super Admin cannot delete update config; Super Admin can
  await assertFails(wakilDb.collection("system_meta").doc("app_update").delete());
  await assertSucceeds(superDb.collection("system_meta").doc("app_update").delete());
});

test("Member Directory RBAC: Ketua, Wakil Ketua, Sekretaris, Bendahara can list users; Bendahara RT & Anggota denied; writes restricted to Super Admin", async () => {
  await seedRoles();

  const ketuaDb = testEnv.authenticatedContext(KETUA_UID).firestore();
  const wakilDb = testEnv.authenticatedContext(WAKIL_UID).firestore();
  const sekreDb = testEnv.authenticatedContext(SEKRE_UID).firestore();
  const bendaDb = testEnv.authenticatedContext(BENDA_UID).firestore();
  const bendaRtDb = testEnv.authenticatedContext(BENDA_RT_UID).firestore();
  const anggotaDb = testEnv.authenticatedContext(ANGGOTA_UID).firestore();

  // Ketua, Wakil Ketua, Sekretaris, Bendahara can list & get /users directory
  await assertSucceeds(ketuaDb.collection("users").get());
  await assertSucceeds(wakilDb.collection("users").get());
  await assertSucceeds(sekreDb.collection("users").get());
  await assertSucceeds(bendaDb.collection("users").get());
  await assertSucceeds(bendaDb.collection("users").doc(ANGGOTA_UID).get());

  // Bendahara remains read-only on /users and blocked from reset requests / audit logs
  await assertFails(
    bendaDb.collection("users").doc(ANGGOTA_UID).update({
      role: "BENDAHARA",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(bendaDb.collection("users").doc(ANGGOTA_UID).delete());
  await assertFails(bendaDb.collection("password_reset_requests").get());
  await assertFails(bendaDb.collection("audit_logs").get());

  // Bendahara RT & Anggota cannot list /users or get another user's profile
  await assertFails(bendaRtDb.collection("users").get());
  await assertFails(bendaRtDb.collection("users").doc(ANGGOTA_UID).get());
  await assertFails(anggotaDb.collection("users").get());
  await assertFails(anggotaDb.collection("users").doc(KETUA_UID).get());

  // Both can still read their own profile
  await assertSucceeds(bendaRtDb.collection("users").doc(BENDA_RT_UID).get());
  await assertSucceeds(anggotaDb.collection("users").doc(ANGGOTA_UID).get());
});

test("App Update Cleanup RBAC: only Super Admin can delete /system_meta/app_update + app_update notifications and log CLEAR_APP_UPDATE", async () => {
  await seedRoles();
  const now = new Date(Date.now() - 2000);

  const superDb = testEnv.authenticatedContext(SUPER_UID).firestore();
  const ketuaDb = testEnv.authenticatedContext(KETUA_UID).firestore();
  const anggotaDb = testEnv.authenticatedContext(ANGGOTA_UID).firestore();

  // Super Admin publishes app_update + SYSTEM notification with referenceId=app_update
  const pubBatch = superDb.batch();
  pubBatch.set(superDb.collection("system_meta").doc("app_update"), {
    latestVersionCode: 2,
    latestVersionName: "1.1.0",
    driveUrl: "https://drive.google.com/file/d/bamper08-v110/view?usp=sharing",
    releaseNotes: "Rilis pembaruan",
    updatedByUid: SUPER_UID,
    updatedByName: "Super Admin BAMPER",
    updatedAt: now,
  });
  pubBatch.set(superDb.collection("notifications").doc("notif_app_update_1"), {
    title: "Pembaruan Aplikasi v1.1.0 Tersedia",
    body: "Versi terbaru BAMPER Connect 1.1.0 tersedia di Google Drive.",
    category: "SYSTEM",
    referenceId: "app_update",
    createdByUid: SUPER_UID,
    createdAt: now,
  });
  await assertSucceeds(pubBatch.commit());

  // Non-Super Admin cannot delete update config or the update notification
  await assertFails(ketuaDb.collection("system_meta").doc("app_update").delete());
  await assertFails(ketuaDb.collection("notifications").doc("notif_app_update_1").delete());
  await assertFails(anggotaDb.collection("notifications").doc("notif_app_update_1").delete());

  // Super Admin clears both app_update config and notifications, then records CLEAR_APP_UPDATE audit log
  const clearBatch = superDb.batch();
  clearBatch.delete(superDb.collection("system_meta").doc("app_update"));
  clearBatch.delete(superDb.collection("notifications").doc("notif_app_update_1"));
  await assertSucceeds(clearBatch.commit());

  await assertSucceeds(
    superDb.collection("audit_logs").doc("audit_clear_update_1").set({
      actorUid: SUPER_UID,
      actorName: "Super Admin BAMPER",
      actorRole: "SUPER_ADMIN",
      action: "CLEAR_APP_UPDATE",
      targetSummary: "Hapus info update (v1.1.0 (code=2)) & 1 notifikasi lonceng",
      createdAt: now,
    })
  );

  const afterConfig = await superDb.collection("system_meta").doc("app_update").get();
  const afterNotif = await superDb.collection("notifications").doc("notif_app_update_1").get();
  assert.equal(afterConfig.exists, false);
  assert.equal(afterNotif.exists, false);
});
