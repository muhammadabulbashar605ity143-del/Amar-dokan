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
