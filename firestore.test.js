const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const OWNER_UID = "owner_uid_123";
const SALESMAN_UID = "salesman_uid_456";
const STRANGER_UID = "stranger_uid_789";
const SHOP_ID = "shop_owner_123";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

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

function pastDate(msAgo = 2000) {
  return new Date(Date.now() - msAgo);
}

function futureDays(days = 14) {
  return new Date(Date.now() + days * 24 * 60 * 60 * 1000);
}

async function seedOwnerShop({
  subscriptionStatus = "trial",
  trialEndsAt = futureDays(14),
  staffUids = [],
} = {}) {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("shops").doc(SHOP_ID).set({
      ownerId: OWNER_UID,
      shopName: "রহমান স্টোর",
      businessCategoryId: "grocery",
      businessCategoryName: "মুদি দোকান",
      staffUids,
      trialEndsAt,
      subscriptionStatus,
      language: "bn",
      createdAt: pastDate(10000),
      updatedAt: pastDate(10000),
    });
  });
}

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(OWNER_UID).get());
  await assertFails(unauthDb.collection("shops").doc(SHOP_ID).get());
  await assertFails(
    unauthDb.collection("shops").doc(SHOP_ID).collection("products").get()
  );
  await assertFails(
    unauthDb.collection("shops").doc(SHOP_ID).collection("product_costs").get()
  );
});

test("UserProfile create, update, and role immutability enforced", async () => {
  const ownerDb = testEnv.authenticatedContext(OWNER_UID).firestore();
  const strangerDb = testEnv.authenticatedContext(STRANGER_UID).firestore();
  const ts = pastDate(5000);

  await assertSucceeds(
    ownerDb.collection("users").doc(OWNER_UID).set({
      userId: OWNER_UID,
      displayName: "Abdul Rahman",
      email: "owner@example.com",
      role: "owner",
      preferredLang: "bn",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Stranger cannot read owner profile
  await assertFails(strangerDb.collection("users").doc(OWNER_UID).get());

  // Cannot mutate role or createdAt
  await assertFails(
    ownerDb.collection("users").doc(OWNER_UID).update({
      role: "salesman",
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    ownerDb.collection("users").doc(OWNER_UID).update({
      createdAt: pastDate(1000),
      updatedAt: pastDate(1000),
    })
  );

  // Valid partial update succeeds
  await assertSucceeds(
    ownerDb.collection("users").doc(OWNER_UID).update({
      shopId: SHOP_ID,
      preferredLang: "en",
      updatedAt: pastDate(1000),
    })
  );
});

test("Shop creation enforces trial status and blocks self-activation", async () => {
  const ownerDb = testEnv.authenticatedContext(OWNER_UID).firestore();
  const ts = pastDate(5000);

  // Cannot create shop already active
  await assertFails(
    ownerDb.collection("shops").doc(SHOP_ID).set({
      ownerId: OWNER_UID,
      shopName: "Fraud Shop",
      businessCategoryId: "grocery",
      businessCategoryName: "Grocery",
      staffUids: [],
      trialEndsAt: futureDays(14),
      subscriptionStatus: "active",
      language: "bn",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Cannot create shop with 365-day trial
  await assertFails(
    ownerDb.collection("shops").doc(SHOP_ID).set({
      ownerId: OWNER_UID,
      shopName: "Long Trial Shop",
      businessCategoryId: "grocery",
      businessCategoryName: "Grocery",
      staffUids: [],
      trialEndsAt: futureDays(365),
      subscriptionStatus: "trial",
      language: "bn",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Valid 14-day trial shop creation succeeds
  await assertSucceeds(
    ownerDb.collection("shops").doc(SHOP_ID).set({
      ownerId: OWNER_UID,
      shopName: "আমার মুদি দোকান",
      businessCategoryId: "grocery",
      businessCategoryName: "মুদি দোকান",
      staffUids: [],
      trialEndsAt: futureDays(14),
      subscriptionStatus: "trial",
      language: "bn",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Owner cannot extend trialEndsAt or change subscriptionStatus
  await assertFails(
    ownerDb.collection("shops").doc(SHOP_ID).update({
      subscriptionStatus: "active",
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    ownerDb.collection("shops").doc(SHOP_ID).update({
      trialEndsAt: futureDays(90),
      updatedAt: pastDate(1000),
    })
  );

  // Owner can update shop profile fields (phone, address, local photo path)
  await assertSucceeds(
    ownerDb.collection("shops").doc(SHOP_ID).update({
      shopName: "রহমান সুপার শপ",
      shopPhone: "01712345678",
      shopAddress: "বাজার রোড, ঢাকা",
      shopPhotoUri: "/data/user/0/app/files/shop_photos/shop_1.jpg",
      updatedAt: pastDate(1000),
    })
  );

  // Owner can clear optional profile fields to null
  await assertSucceeds(
    ownerDb.collection("shops").doc(SHOP_ID).update({
      shopPhone: null,
      shopAddress: null,
      shopPhotoUri: null,
      updatedAt: pastDate(500),
    })
  );

  // Oversized shopPhone rejected
  await assertFails(
    ownerDb.collection("shops").doc(SHOP_ID).update({
      shopPhone: "017".repeat(15),
      updatedAt: pastDate(500),
    })
  );
});

test("RBAC: Salesman can view products but CANNOT read cost prices or edit products", async () => {
  await seedOwnerShop({ staffUids: [SALESMAN_UID] });
  const ownerDb = testEnv.authenticatedContext(OWNER_UID).firestore();
  const salesmanDb = testEnv.authenticatedContext(SALESMAN_UID).firestore();
  const strangerDb = testEnv.authenticatedContext(STRANGER_UID).firestore();
  const ts = pastDate(5000);

  // Owner creates product (no cost price inside products!)
  await assertSucceeds(
    ownerDb
      .collection("shops")
      .doc(SHOP_ID)
      .collection("products")
      .doc("prod_1")
      .set({
        ownerId: OWNER_UID,
        shopId: SHOP_ID,
        name: "মিনিকেট চাল",
        categoryId: "cat_grocery",
        categoryKey: "grocery",
        subCategory: "চাল ও ডাল",
        skuOrBarcode: "AD-1001",
        unit: "কেজি",
        sellingPricePaisa: 7500,
        quantity: 50,
        lowStockLimit: 10,
        supplierName: "ঢাকা রাইস মিল",
        extraAttributes: { origin: "Dinajpur" },
        lowStock: false,
        outOfStock: false,
        active: true,
        staffUids: [SALESMAN_UID],
        createdAt: ts,
        updatedAt: ts,
      })
  );

  // Owner creates owner-only ProductCost
  await assertSucceeds(
    ownerDb
      .collection("shops")
      .doc(SHOP_ID)
      .collection("product_costs")
      .doc("prod_1")
      .set({
        ownerId: OWNER_UID,
        shopId: SHOP_ID,
        productId: "prod_1",
        purchasePricePaisa: 6200,
        weightedAvgCostPaisa: 6200,
        createdAt: ts,
        updatedAt: ts,
      })
  );

  // Reject @DocumentId 'id' shadow field in create payload
  await assertFails(
    ownerDb
      .collection("shops")
      .doc(SHOP_ID)
      .collection("products")
      .doc("prod_bad_id")
      .set({
        id: "prod_bad_id",
        ownerId: OWNER_UID,
        shopId: SHOP_ID,
        name: "Bad",
        categoryId: "cat_grocery",
        categoryKey: "grocery",
        unit: "পিস",
        sellingPricePaisa: 1000,
        quantity: 5,
        lowStockLimit: 2,
        lowStock: false,
        outOfStock: false,
        active: true,
        staffUids: [],
        createdAt: ts,
        updatedAt: ts,
      })
  );

  // Salesman CAN read & list products using matching staffUids filter
  await assertSucceeds(
    salesmanDb
      .collection("shops")
      .doc(SHOP_ID)
      .collection("products")
      .doc("prod_1")
      .get()
  );
  await assertSucceeds(
    salesmanDb
      .collection("shops")
      .doc(SHOP_ID)
      .collection("products")
      .where("staffUids", "array-contains", SALESMAN_UID)
      .get()
  );

  // Salesman CANNOT read, list, or write owner-only product_costs
  await assertFails(
    salesmanDb
      .collection("shops")
      .doc(SHOP_ID)
      .collection("product_costs")
      .doc("prod_1")
      .get()
  );
  await assertFails(
    salesmanDb
      .collection("shops")
      .doc(SHOP_ID)
      .collection("product_costs")
      .where("ownerId", "==", OWNER_UID)
      .get()
  );

  // Salesman CANNOT modify or delete products
  await assertFails(
    salesmanDb
      .collection("shops")
      .doc(SHOP_ID)
      .collection("products")
      .doc("prod_1")
      .update({
        sellingPricePaisa: 100,
        updatedAt: pastDate(1000),
      })
  );
  await assertFails(
    salesmanDb
      .collection("shops")
      .doc(SHOP_ID)
      .collection("products")
      .doc("prod_1")
      .delete()
  );

  // Stranger CANNOT read products or costs
  await assertFails(
    strangerDb
      .collection("shops")
      .doc(SHOP_ID)
      .collection("products")
      .doc("prod_1")
      .get()
  );
  await assertFails(
    strangerDb
      .collection("shops")
      .doc(SHOP_ID)
      .collection("product_costs")
      .doc("prod_1")
      .get()
  );

  // Owner unfiltered list query must fail (rules are not filters)
  await assertFails(
    ownerDb.collection("shops").doc(SHOP_ID).collection("products").get()
  );
  // Filtered owner list query succeeds
  await assertSucceeds(
    ownerDb
      .collection("shops")
      .doc(SHOP_ID)
      .collection("products")
      .where("ownerId", "==", OWNER_UID)
      .get()
  );
});

test("Expired trial makes shop read-only on server", async () => {
  await seedOwnerShop({
    subscriptionStatus: "trial",
    trialEndsAt: pastDate(86400000), // expired yesterday
  });
  const ownerDb = testEnv.authenticatedContext(OWNER_UID).firestore();
  const ts = pastDate(5000);

  await assertFails(
    ownerDb
      .collection("shops")
      .doc(SHOP_ID)
      .collection("products")
      .doc("prod_exp")
      .set({
        ownerId: OWNER_UID,
        shopId: SHOP_ID,
        name: "Blocked Item",
        categoryId: "cat_grocery",
        categoryKey: "grocery",
        unit: "পিস",
        sellingPricePaisa: 5000,
        quantity: 10,
        lowStockLimit: 2,
        lowStock: false,
        outOfStock: false,
        active: true,
        staffUids: [],
        createdAt: ts,
        updatedAt: ts,
      })
  );
});

test("Stock logs are append-only and reject future timestamps", async () => {
  await seedOwnerShop();
  const ownerDb = testEnv.authenticatedContext(OWNER_UID).firestore();
  const logRef = ownerDb
    .collection("shops")
    .doc(SHOP_ID)
    .collection("stock_logs")
    .doc("log_1");

  // Reject future timestamp
  await assertFails(
    logRef.set({
      ownerId: OWNER_UID,
      shopId: SHOP_ID,
      productId: "prod_1",
      productName: "মিনিকেট চাল",
      changeType: "restock",
      deltaQty: 10,
      previousQty: 5,
      newQty: 15,
      note: "New batch",
      actorUid: OWNER_UID,
      actorName: "Owner",
      createdAt: new Date(Date.now() + 60000),
    })
  );

  // Valid create succeeds
  await assertSucceeds(
    logRef.set({
      ownerId: OWNER_UID,
      shopId: SHOP_ID,
      productId: "prod_1",
      productName: "মিনিকেট চাল",
      changeType: "restock",
      deltaQty: 10,
      previousQty: 5,
      newQty: 15,
      note: "New batch",
      actorUid: OWNER_UID,
      actorName: "Owner",
      createdAt: pastDate(1000),
    })
  );

  // Immutable: cannot update or delete
  await assertFails(logRef.update({ note: "Tampered" }));
  await assertFails(logRef.delete());
});

test("Members and Categories CRUD scoped strictly to owner", async () => {
  await seedOwnerShop({ staffUids: [SALESMAN_UID] });
  const ownerDb = testEnv.authenticatedContext(OWNER_UID).firestore();
  const salesmanDb = testEnv.authenticatedContext(SALESMAN_UID).firestore();
  const ts = pastDate(3000);

  await assertSucceeds(
    ownerDb
      .collection("shops")
      .doc(SHOP_ID)
      .collection("categories")
      .doc("cat_pharmacy")
      .set({
        ownerId: OWNER_UID,
        shopId: SHOP_ID,
        nameBn: "ফার্মেসি",
        nameEn: "Pharmacy",
        baseCategoryKey: "pharmacy",
        iconKey: "pharmacy",
        defaultUnits: ["পাতা", "বক্স", "পিস"],
        subCategories: ["ট্যাবলেট", "সিরাপ"],
        customFields: ["batchNumber", "expiryDate"],
        active: true,
        staffUids: [SALESMAN_UID],
        createdAt: ts,
        updatedAt: ts,
      })
  );

  await assertSucceeds(
    ownerDb
      .collection("shops")
      .doc(SHOP_ID)
      .collection("members")
      .doc("mem_1")
      .set({
        ownerId: OWNER_UID,
        shopId: SHOP_ID,
        username: "rahim01",
        displayName: "রহিম উদ্দিন",
        role: "salesman",
        active: true,
        createdAt: ts,
        updatedAt: ts,
      })
  );

  // Salesman cannot add another salesman
  await assertFails(
    salesmanDb
      .collection("shops")
      .doc(SHOP_ID)
      .collection("members")
      .doc("mem_evil")
      .set({
        ownerId: SALESMAN_UID,
        shopId: SHOP_ID,
        username: "evil",
        displayName: "Evil",
        role: "salesman",
        active: true,
        createdAt: ts,
        updatedAt: ts,
      })
  );
});

test("MFS accounts and customer due ledger strictly owner-only", async () => {
  await seedOwnerShop({ staffUids: [SALESMAN_UID] });
  const ownerDb = testEnv.authenticatedContext(OWNER_UID).firestore();
  const salesmanDb = testEnv.authenticatedContext(SALESMAN_UID).firestore();
  const strangerDb = testEnv.authenticatedContext(STRANGER_UID).firestore();
  const ts = pastDate(3000);

  const custRef = ownerDb
    .collection("shops")
    .doc(SHOP_ID)
    .collection("mfs_customers")
    .doc("cust_01711223344");

  await assertSucceeds(
    custRef.set({
      ownerId: OWNER_UID,
      shopId: SHOP_ID,
      name: "করিম মিয়া",
      phone: "01711223344",
      totalDuePaisa: 50000,
      totalVolumePaisa: 100000,
      transactionCount: 1,
      lastTransactionAt: ts,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  const entryRef = ownerDb
    .collection("shops")
    .doc(SHOP_ID)
    .collection("mfs_entries")
    .doc("mfs_1");

  await assertSucceeds(
    entryRef.set({
      ownerId: OWNER_UID,
      shopId: SHOP_ID,
      customerId: "cust_01711223344",
      customerName: "করিম মিয়া",
      customerPhone: "01711223344",
      service: "bkash",
      entryType: "cash_in",
      amountPaisa: 100000,
      commissionPaisa: 1000,
      paidPaisa: 50000,
      duePaisa: 50000,
      trxId: "TRX9988",
      note: "বিকাশ ক্যাশ ইন বাকি",
      actorUid: OWNER_UID,
      actorName: "Owner",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Salesman and stranger cannot read or write MFS customer due ledger
  await assertFails(
    salesmanDb
      .collection("shops")
      .doc(SHOP_ID)
      .collection("mfs_customers")
      .doc("cust_01711223344")
      .get()
  );
  await assertFails(
    salesmanDb
      .collection("shops")
      .doc(SHOP_ID)
      .collection("mfs_entries")
      .doc("mfs_1")
      .get()
  );
  await assertFails(
    strangerDb
      .collection("shops")
      .doc(SHOP_ID)
      .collection("mfs_entries")
      .where("ownerId", "==", OWNER_UID)
      .get()
  );

  // Entries are immutable (cannot update), only delete/reverse by owner
  await assertFails(entryRef.update({ amountPaisa: 100, updatedAt: pastDate(1000) }));
  await assertSucceeds(
    custRef.update({
      totalDuePaisa: 0,
      updatedAt: pastDate(1000),
    })
  );
  // Owner can record an electricity_bill entry
  const billRef = ownerDb
    .collection("shops")
    .doc(SHOP_ID)
    .collection("mfs_entries")
    .doc("mfs_bill_1");
  await assertSucceeds(
    billRef.set({
      ownerId: OWNER_UID,
      shopId: SHOP_ID,
      customerId: "cust_01711223344",
      customerName: "করিম মিয়া",
      customerPhone: "01711223344",
      service: "electricity_bill",
      entryType: "bill_pay",
      amountPaisa: 85000,
      commissionPaisa: 1000,
      paidPaisa: 85000,
      duePaisa: 0,
      trxId: "BILL123",
      note: "পল্লী বিদ্যুৎ • মিটার: 445566",
      actorUid: OWNER_UID,
      actorName: "Owner",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(billRef.delete());

  await assertSucceeds(entryRef.delete());
});

test("Income/Expense ledger, Memos, Purchases, opening_due, and memo_sale are owner-only", async () => {
  await seedOwnerShop({ staffUids: [SALESMAN_UID] });
  const ownerDb = testEnv.authenticatedContext(OWNER_UID).firestore();
  const salesmanDb = testEnv.authenticatedContext(SALESMAN_UID).firestore();
  const strangerDb = testEnv.authenticatedContext(STRANGER_UID).firestore();
  const ts = pastDate(3000);

  // opening_due and memo_sale entries in mfs_entries
  await assertSucceeds(
    ownerDb.collection("shops").doc(SHOP_ID).collection("mfs_entries").doc("open_1").set({
      ownerId: OWNER_UID,
      shopId: SHOP_ID,
      customerId: "cust_1",
      customerName: "রফিকুল ইসলাম",
      customerPhone: "01811223344",
      service: "opening",
      entryType: "opening_due",
      amountPaisa: 50000,
      commissionPaisa: 0,
      paidPaisa: 0,
      duePaisa: 50000,
      note: "পূর্বের বাকি",
      actorUid: OWNER_UID,
      actorName: "Owner",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    ownerDb.collection("shops").doc(SHOP_ID).collection("mfs_entries").doc("msale_1").set({
      ownerId: OWNER_UID,
      shopId: SHOP_ID,
      customerId: "cust_1",
      customerName: "রফিকুল ইসলাম",
      customerPhone: "01811223344",
      service: "memo",
      entryType: "memo_sale",
      amountPaisa: 120000,
      commissionPaisa: 0,
      paidPaisa: 70000,
      duePaisa: 50000,
      trxId: "M-1001",
      note: "মেমো #M-1001",
      actorUid: OWNER_UID,
      actorName: "Owner",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Income / Expense ledger entry
  const ledRef = ownerDb.collection("shops").doc(SHOP_ID).collection("ledger_entries").doc("led_1");
  await assertSucceeds(
    ledRef.set({
      ownerId: OWNER_UID,
      shopId: SHOP_ID,
      type: "expense",
      head: "দোকান ভাড়া",
      amountPaisa: 500000,
      note: "ডিসেম্বর মাসের ভাড়া",
      actorUid: OWNER_UID,
      actorName: "Owner",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  // Reject invalid ledger type
  await assertFails(
    ownerDb.collection("shops").doc(SHOP_ID).collection("ledger_entries").doc("led_bad").set({
      ownerId: OWNER_UID,
      shopId: SHOP_ID,
      type: "invalid",
      head: "Test",
      amountPaisa: 1000,
      actorUid: OWNER_UID,
      actorName: "Owner",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  // Salesman and stranger denied
  await assertFails(salesmanDb.collection("shops").doc(SHOP_ID).collection("ledger_entries").doc("led_1").get());
  await assertFails(strangerDb.collection("shops").doc(SHOP_ID).collection("ledger_entries").where("ownerId", "==", OWNER_UID).get());
  await assertFails(ledRef.update({ amountPaisa: 100, updatedAt: pastDate(1000) }));

  // Sales Memo
  const memoRef = ownerDb.collection("shops").doc(SHOP_ID).collection("memos").doc("memo_1");
  await assertSucceeds(
    memoRef.set({
      ownerId: OWNER_UID,
      shopId: SHOP_ID,
      memoNumber: "M-1001",
      customerId: "cust_1",
      customerName: "রফিকুল ইসলাম",
      customerPhone: "01811223344",
      items: [
        {
          productId: "prod_1",
          name: "মিনিকেট চাল",
          unit: "কেজি",
          quantity: 10,
          unitPricePaisa: 7500,
          costPricePaisa: 6200,
          lineTotalPaisa: 75000,
        },
      ],
      subtotalPaisa: 75000,
      discountPaisa: 5000,
      totalPaisa: 70000,
      previousDuePaisa: 50000,
      paidPaisa: 50000,
      duePaisa: 20000,
      totalCostPaisa: 62000,
      note: "ক্যাশ ও বাকি",
      actorUid: OWNER_UID,
      actorName: "Owner",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(salesmanDb.collection("shops").doc(SHOP_ID).collection("memos").doc("memo_1").get());
  await assertFails(memoRef.update({ paidPaisa: 0, updatedAt: pastDate(1000) }));

  // Purchase Entry
  const purRef = ownerDb.collection("shops").doc(SHOP_ID).collection("purchases").doc("pur_1");
  await assertSucceeds(
    purRef.set({
      ownerId: OWNER_UID,
      shopId: SHOP_ID,
      productId: "prod_1",
      productName: "মিনিকেট চাল",
      supplierName: "ঢাকা রাইস মিল",
      unit: "কেজি",
      quantity: 20,
      unitCostPaisa: 6400,
      totalCostPaisa: 128000,
      paidPaisa: 100000,
      duePaisa: 28000,
      note: "নতুন চাল",
      actorUid: OWNER_UID,
      actorName: "Owner",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(salesmanDb.collection("shops").doc(SHOP_ID).collection("purchases").doc("pur_1").get());
  await assertFails(purRef.update({ quantity: 50, updatedAt: pastDate(1000) }));

  // Extended stock_logs changeType allowed
  await assertSucceeds(
    ownerDb.collection("shops").doc(SHOP_ID).collection("stock_logs").doc("log_sale").set({
      ownerId: OWNER_UID,
      shopId: SHOP_ID,
      productId: "prod_1",
      productName: "মিনিকেট চাল",
      changeType: "sale",
      deltaQty: -10,
      previousQty: 50,
      newQty: 40,
      note: "মেমো #M-1001",
      actorUid: OWNER_UID,
      actorName: "Owner",
      createdAt: ts,
    })
  );

  await assertSucceeds(ledRef.delete());
  await assertSucceeds(memoRef.delete());
  await assertSucceeds(purRef.delete());
});

test("Subscription bKash config, payment_requests, notices, admin control, and blocked shops enforced", async () => {
  await seedOwnerShop();
  const ADMIN_UID = "admin_uid_001";
  const ADMIN_EMAIL = "muhammadabulbashar605ity143@gmail.com";
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const ownerDb = testEnv.authenticatedContext(OWNER_UID, { email: "owner@example.com", email_verified: true }).firestore();
  const strangerDb = testEnv.authenticatedContext(STRANGER_UID, { email: "stranger@example.com", email_verified: true }).firestore();
  const ts = pastDate(5000);

  // Only admin can update app_config/subscription; any signed-in user can read
  await assertFails(
    ownerDb.collection("app_config").doc("subscription").set({
      bkashNumber: "01711111111",
      bkashType: "personal",
      monthlyPriceTaka: 199,
      halfYearlyPriceTaka: 999,
      yearlyPriceTaka: 1799,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    adminDb.collection("app_config").doc("subscription").set({
      bkashNumber: "01711111111",
      bkashType: "personal",
      monthlyPriceTaka: 199,
      halfYearlyPriceTaka: 999,
      yearlyPriceTaka: 1799,
      instructions: "সেন্ড মানি করুন",
      updatedAt: ts,
    })
  );
  await assertSucceeds(ownerDb.collection("app_config").doc("subscription").get());

  // Owner submits a pending payment request; cannot spoof approved or read stranger's
  const reqRef = ownerDb.collection("payment_requests").doc("pay_1");
  await assertFails(
    ownerDb.collection("payment_requests").doc("pay_fake").set({
      ownerId: OWNER_UID,
      shopId: SHOP_ID,
      shopName: "রহমান স্টোর",
      planId: "monthly",
      planLabel: "মাসিক",
      durationDays: 30,
      amountPaisa: 19900,
      bkashSenderNumber: "01811223344",
      trxId: "BL123456",
      status: "approved",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    reqRef.set({
      ownerId: OWNER_UID,
      shopId: SHOP_ID,
      shopName: "রহমান স্টোর",
      userEmail: "owner@example.com",
      planId: "monthly",
      planLabel: "মাসিক",
      durationDays: 30,
      amountPaisa: 19900,
      bkashSenderNumber: "01811223344",
      trxId: "BL123456",
      status: "pending",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(strangerDb.collection("payment_requests").doc("pay_1").get());
  await assertFails(reqRef.update({ status: "approved", updatedAt: pastDate(1000) }));

  // Admin can list all shops and payment requests, and approve the request
  await assertSucceeds(adminDb.collection("shops").get());
  await assertSucceeds(adminDb.collection("payment_requests").get());
  await assertSucceeds(
    adminDb.collection("payment_requests").doc("pay_1").update({
      status: "approved",
      adminNote: "Verified",
      updatedAt: pastDate(1000),
    })
  );

  // Admin can activate shop with subscriptionEndsAt
  await assertSucceeds(
    adminDb.collection("shops").doc(SHOP_ID).update({
      subscriptionStatus: "active",
      subscriptionEndsAt: futureDays(30),
      trialEndsAt: futureDays(30),
      updatedAt: pastDate(1000),
    })
  );

  // Admin creates broadcast and targeted notices
  await assertFails(
    ownerDb.collection("notices").doc("n_bad").set({
      title: "Fake",
      message: "Nope",
      priority: "info",
      targetType: "all",
      active: true,
      createdByUid: OWNER_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    adminDb.collection("notices").doc("n_all").set({
      title: "আপডেট",
      message: "নতুন ফিচার চালু হয়েছে!",
      priority: "info",
      targetType: "all",
      active: true,
      createdByUid: ADMIN_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    adminDb.collection("notices").doc("n_shop").set({
      title: "বিশেষ বার্তা",
      message: "আপনার পেমেন্ট সফল হয়েছে।",
      priority: "warning",
      targetType: "shop",
      targetShopId: SHOP_ID,
      targetShopName: "রহমান স্টোর",
      targetOwnerId: OWNER_UID,
      active: true,
      createdByUid: ADMIN_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Owner can read broadcast and own targeted notice, stranger cannot read owner's targeted notice
  await assertSucceeds(ownerDb.collection("notices").doc("n_all").get());
  await assertSucceeds(ownerDb.collection("notices").doc("n_shop").get());
  await assertFails(strangerDb.collection("notices").doc("n_shop").get());
  await assertSucceeds(ownerDb.collection("notices").where("active", "==", true).where("targetType", "==", "all").get());
  await assertSucceeds(ownerDb.collection("notices").where("active", "==", true).where("targetOwnerId", "==", OWNER_UID).get());

  // Blocked shop cannot create products
  await assertSucceeds(
    adminDb.collection("shops").doc(SHOP_ID).update({
      subscriptionStatus: "blocked",
      adminNote: "Suspended",
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    ownerDb.collection("shops").doc(SHOP_ID).collection("products").doc("p_blocked").set({
      ownerId: OWNER_UID,
      shopId: SHOP_ID,
      name: "Blocked Item",
      categoryId: "cat_grocery",
      categoryKey: "grocery",
      unit: "pcs",
      sellingPricePaisa: 1000,
      quantity: 5,
      lowStockLimit: 2,
      lowStock: false,
      outOfStock: false,
      active: true,
      staffUids: [],
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Mobile & Accessories marketplace posts, orders, and tamper protection", async () => {
  await seedOwnerShop({ subscriptionStatus: "trial", trialEndsAt: futureDays(14) });
  const sellerDb = testEnv.authenticatedContext(OWNER_UID).firestore();
  const buyerDb = testEnv.authenticatedContext(STRANGER_UID).firestore();
  const otherDb = testEnv.authenticatedContext(SALESMAN_UID).firestore();
  const ts = pastDate(5000);

  // Seller updates shop marketRole to 'seller'
  await assertSucceeds(
    sellerDb.collection("shops").doc(SHOP_ID).update({
      marketRole: "seller",
      updatedAt: pastDate(2000),
    })
  );

  // Seller publishes a Mobile & Accessories post
  await assertSucceeds(
    sellerDb.collection("marketplace_posts").doc("post_1").set({
      sellerId: OWNER_UID,
      sellerShopId: SHOP_ID,
      sellerShopName: "রহমান টেলিকম",
      sellerPhone: "01711112222",
      title: "Samsung 45W Original Charger",
      description: "Brand new sealed box",
      categoryTag: "charger",
      condition: "new",
      brand: "Samsung",
      pricePaisa: 120000,
      stockQty: 10,
      active: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Buyer cannot spoof sellerId or edit seller post
  await assertFails(
    buyerDb.collection("marketplace_posts").doc("post_1").update({
      pricePaisa: 100,
      updatedAt: pastDate(1000),
    })
  );

  // Buyer can browse active posts
  await assertSucceeds(
    buyerDb.collection("marketplace_posts").where("active", "==", true).get()
  );

  // Buyer CANNOT tamper with unitPricePaisa or totalPaisa
  await assertFails(
    buyerDb.collection("marketplace_orders").doc("ord_tampered").set({
      postId: "post_1",
      postTitle: "Samsung 45W Original Charger",
      postCategoryTag: "charger",
      sellerId: OWNER_UID,
      sellerShopId: SHOP_ID,
      sellerShopName: "রহমান টেলিকম",
      buyerId: STRANGER_UID,
      buyerName: "Karim",
      buyerPhone: "01812345678",
      buyerAddress: "Mirpur 10, Dhaka",
      quantity: 2,
      unitPricePaisa: 50000, // tampered!
      totalPaisa: 100000,
      paymentMethod: "cod",
      status: "pending",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Buyer places valid order
  await assertSucceeds(
    buyerDb.collection("marketplace_orders").doc("ord_1").set({
      postId: "post_1",
      postTitle: "Samsung 45W Original Charger",
      postCategoryTag: "charger",
      sellerId: OWNER_UID,
      sellerShopId: SHOP_ID,
      sellerShopName: "রহমান টেলিকম",
      sellerPhone: "01711112222",
      buyerId: STRANGER_UID,
      buyerName: "Karim",
      buyerPhone: "01812345678",
      buyerAddress: "Mirpur 10, Dhaka",
      quantity: 2,
      unitPricePaisa: 120000,
      totalPaisa: 240000,
      paymentMethod: "cod",
      status: "pending",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Unrelated user cannot read order
  await assertFails(otherDb.collection("marketplace_orders").doc("ord_1").get());

  // Seller and buyer can read order via scoped queries
  await assertSucceeds(
    sellerDb.collection("marketplace_orders").where("sellerId", "==", OWNER_UID).get()
  );
  await assertSucceeds(
    buyerDb.collection("marketplace_orders").where("buyerId", "==", STRANGER_UID).get()
  );

  // Buyer cannot mark order as delivered
  await assertFails(
    buyerDb.collection("marketplace_orders").doc("ord_1").update({
      status: "delivered",
      updatedAt: pastDate(500),
    })
  );

  // Seller can confirm order
  await assertSucceeds(
    sellerDb.collection("marketplace_orders").doc("ord_1").update({
      status: "confirmed",
      sellerNote: "Dispatched via courier",
      updatedAt: pastDate(500),
    })
  );

  // Once confirmed, buyer cannot cancel
  await assertFails(
    buyerDb.collection("marketplace_orders").doc("ord_1").update({
      status: "cancelled",
      updatedAt: pastDate(200),
    })
  );

  // Create another pending order and confirm buyer CAN cancel it while pending
  await assertSucceeds(
    buyerDb.collection("marketplace_orders").doc("ord_2").set({
      postId: "post_1",
      postTitle: "Samsung 45W Original Charger",
      postCategoryTag: "charger",
      sellerId: OWNER_UID,
      sellerShopId: SHOP_ID,
      sellerShopName: "রহমান টেলিকম",
      buyerId: STRANGER_UID,
      buyerName: "Karim",
      buyerPhone: "01812345678",
      buyerAddress: "Mirpur 10, Dhaka",
      quantity: 1,
      unitPricePaisa: 120000,
      totalPaisa: 120000,
      paymentMethod: "bkash",
      trxId: "TRX9988",
      status: "pending",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    buyerDb.collection("marketplace_orders").doc("ord_2").update({
      status: "cancelled",
      updatedAt: pastDate(200),
    })
  );
});

test("Custom ledger folders and entries are strictly owner-only and validated", async () => {
  await seedOwnerShop({ staffUids: [SALESMAN_UID] });
  const ownerDb = testEnv.authenticatedContext(OWNER_UID).firestore();
  const salesmanDb = testEnv.authenticatedContext(SALESMAN_UID).firestore();
  const strangerDb = testEnv.authenticatedContext(STRANGER_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = pastDate(3000);

  const folderRef = ownerDb.collection("shops").doc(SHOP_ID).collection("custom_folders").doc("cf_family");
  await assertSucceeds(
    folderRef.set({
      ownerId: OWNER_UID,
      shopId: SHOP_ID,
      name: "পারিবারিক খরচ",
      description: "বাসার বাজার ও বিল",
      iconKey: "home",
      totalIncomePaisa: 0,
      totalExpensePaisa: 0,
      entryCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Reject invalid iconKey
  await assertFails(
    ownerDb.collection("shops").doc(SHOP_ID).collection("custom_folders").doc("cf_bad").set({
      ownerId: OWNER_UID,
      shopId: SHOP_ID,
      name: "Bad Icon",
      iconKey: "spaceship",
      totalIncomePaisa: 0,
      totalExpensePaisa: 0,
      entryCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Owner adds an expense entry
  const entryRef = ownerDb.collection("shops").doc(SHOP_ID).collection("custom_folder_entries").doc("cfe_1");
  await assertSucceeds(
    entryRef.set({
      ownerId: OWNER_UID,
      shopId: SHOP_ID,
      folderId: "cf_family",
      type: "expense",
      head: "বাজার খরচ",
      amountPaisa: 125000,
      note: "সাপ্তাহিক বাজার",
      actorUid: OWNER_UID,
      actorName: "Owner",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Reject zero amount or invalid type
  await assertFails(
    ownerDb.collection("shops").doc(SHOP_ID).collection("custom_folder_entries").doc("cfe_bad1").set({
      ownerId: OWNER_UID,
      shopId: SHOP_ID,
      folderId: "cf_family",
      type: "expense",
      head: "Zero",
      amountPaisa: 0,
      actorUid: OWNER_UID,
      actorName: "Owner",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    ownerDb.collection("shops").doc(SHOP_ID).collection("custom_folder_entries").doc("cfe_bad2").set({
      ownerId: OWNER_UID,
      shopId: SHOP_ID,
      folderId: "cf_family",
      type: "transfer",
      head: "Wrong Type",
      amountPaisa: 5000,
      actorUid: OWNER_UID,
      actorName: "Owner",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Owner updates folder totals
  await assertSucceeds(
    folderRef.update({
      totalExpensePaisa: 125000,
      entryCount: 1,
      updatedAt: pastDate(1000),
    })
  );

  // Owner can list own custom folders and entries
  await assertSucceeds(ownerDb.collection("shops").doc(SHOP_ID).collection("custom_folders").where("ownerId", "==", OWNER_UID).get());
  await assertSucceeds(ownerDb.collection("shops").doc(SHOP_ID).collection("custom_folder_entries").where("ownerId", "==", OWNER_UID).get());

  // Salesman, stranger, and unauthenticated denied
  await assertFails(salesmanDb.collection("shops").doc(SHOP_ID).collection("custom_folders").doc("cf_family").get());
  await assertFails(salesmanDb.collection("shops").doc(SHOP_ID).collection("custom_folder_entries").doc("cfe_1").get());
  await assertFails(strangerDb.collection("shops").doc(SHOP_ID).collection("custom_folders").where("ownerId", "==", OWNER_UID).get());
  await assertFails(unauthDb.collection("shops").doc(SHOP_ID).collection("custom_folders").doc("cf_family").get());

  // Entries are immutable (cannot update), only delete
  await assertFails(entryRef.update({ amountPaisa: 500, updatedAt: pastDate(500) }));
  await assertSucceeds(entryRef.delete());
  await assertSucceeds(folderRef.delete());
});

