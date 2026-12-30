package com.example.ui.i18n

import com.example.data.AppLang

data class AppStrings(
    val lang: AppLang,
) {
    private val bn: Boolean get() = lang == AppLang.BN

    val appName get() = if (bn) "আমার দোকান" else "Amar Dokan"
    val appTagline get() = if (bn) "আপনার ব্যবসার সহজ ডিজিটাল হিসাব ও স্টক খাতা" else "Simple digital inventory & shop ledger for Bangladesh"
    val langToggleLabel get() = if (bn) "English" else "বাংলা"

    // Auth
    val authWelcomeTitle get() = if (bn) "ব্যবসা পরিচালনা হোক আরও সহজ" else "Run your shop effortlessly"
    val authWelcomeSubtitle get() = if (bn) "পণ্য, স্টক, ক্রয়মূল্য সুরক্ষা এবং বাংলা/ইংরেজি হিসাব — সব এক জায়গায়, অফলাইনেও কাজ করে।" else "Products, stock control, protected cost prices, and Bangla/English UI — synced and offline-ready."
    val authBullet1 get() = if (bn) "৩২টি বাংলাদেশি ব্যবসার জন্য প্রস্তুত ক্যাটাগরি" else "32 tailored Bangladesh business categories"
    val authBullet2 get() = if (bn) "মালিকের ক্রয়মূল্য সেলসম্যান থেকে সম্পূর্ণ সুরক্ষিত" else "Owner cost prices strictly hidden from staff"
    val authBullet3 get() = if (bn) "১৪ দিনের ফ্রি ট্রায়াল • কোনো কার্ড লাগবে না" else "14-day free trial • No card required"
    val signInWithGoogle get() = if (bn) "Google দিয়ে শুরু করুন" else "Sign in with Google"
    val signingIn get() = if (bn) "প্রবেশ করা হচ্ছে..." else "Signing in..."
    val authNote get() = if (bn) "আপনার দোকানের তথ্য কেবল আপনার অ্যাকাউন্টেই সুরক্ষিত থাকবে।" else "Your shop data stays isolated and private to your account."

    // Tabs
    val tabProducts get() = if (bn) "পণ্য" else "Products"
    val tabStock get() = if (bn) "স্টক" else "Stock"
    val tabCategories get() = if (bn) "ফোল্ডার" else "Folders"
    val tabSettings get() = if (bn) "সেটিংস" else "Settings"

    // Onboarding
    val onboardingTitle get() = if (bn) "দোকানের অ্যাকাউন্ট তৈরি করুন" else "Set up your shop"
    val onboardingSubtitle get() = if (bn) "আপনার দোকানের নাম ও ধরন নির্বাচন করে আইডি খুলুন।" else "Enter your shop name and pick your shop category from the dropdown."
    val shopCategoryDropdownLabel get() = if (bn) "দোকান ক্যাটাগরি *" else "Shop Category *"
    val searchCategoryHint get() = if (bn) "ক্যাটাগরি খুঁজুন..." else "Search category..."
    val noCategoryMatch get() = if (bn) "কোনো ক্যাটাগরি পাওয়া যায়নি" else "No matching categories found"
    val shopSetupTitle get() = if (bn) "দোকানের তথ্য দিন" else "Set up your shop"
    val shopNameLabel get() = if (bn) "দোকানের নাম *" else "Shop Name *"
    val shopNameHint get() = if (bn) "যেমন: রহমান স্টোর" else "e.g. Rahman Store"
    val shopNameRequired get() = if (bn) "দোকানের নাম লিখুন" else "Please enter your shop name"
    val includedUnitsLabel get() = if (bn) "প্রস্তুত এককসমূহ" else "Included Units"
    val includedSubCatsLabel get() = if (bn) "সাব-ক্যাটাগরি" else "Default Sub-categories"
    val specialFieldsLabel get() = if (bn) "বিশেষ তথ্য ঘর" else "Tailored Fields"
    val startTrialButton get() = if (bn) "দোকান তৈরি করুন (১৪ দিন ফ্রি)" else "Create Shop (14-Day Free Trial)"
    val mfsIncludedNotice get() = if (bn) "প্রতিটি দোকানেই বিকাশ, নগদ, রিচার্জ ও বাকি কাস্টমার হিসাব ফোল্ডার স্বয়ংক্রিয়ভাবে থাকবে।" else "Every shop includes a bKash, Nagad, Recharge & Due Customer ledger folder."

    // Trial & Role Banners
    fun trialCountdown(days: Int) = if (bn) "ফ্রি ট্রায়াল: আর $days দিন বাকি" else "Free trial: $days days left"
    val trialExpiredTitle get() = if (bn) "ট্রায়ালের মেয়াদ শেষ • শুধুমাত্র দেখার মোড" else "Trial expired • Read-only mode"
    val trialExpiredSubtitle get() = if (bn) "আপনার কোনো ডেটা মুছে যাবে না। নতুন পরিবর্তনের জন্য সাবস্ক্রিপশন নবায়ন করুন।" else "Your data is safe and never deleted. Renew subscription to make changes."
    val subscriptionActive get() = if (bn) "সাবস্ক্রিপশন চালু" else "Subscription Active"
    val salesmanPreviewBanner get() = if (bn) "সেলসম্যান প্রিভিউ মোড চালু • ক্রয়মূল্য ও এডিট লুকানো আছে" else "Salesman Preview active • Cost prices & edit controls hidden"
    val exitPreview get() = if (bn) "মালিক মোডে ফিরুন" else "Exit Preview"

    // First-time guide
    val guideTitle get() = if (bn) "সহজ শুরু গাইড" else "Quick Start Guide"
    val guideStep1 get() = if (bn) "১) '+ পণ্য যোগ' বাটনে চাপ দিয়ে নাম, বিক্রয়মূল্য, ক্রয়মূল্য ও স্টক লিখুন।" else "1) Tap '+ Add Product' to enter name, prices, and opening stock."
    val guideStep2 get() = if (bn) "২) 'স্টক' ট্যাব থেকে দ্রুত স্টক বাড়ান বা কমান — প্রতিটি হিসাব অটো সেভ হয়।" else "2) Adjust stock quickly from the Stock tab — every change is logged."
    val guideStep3 get() = if (bn) "৩) 'ফোল্ডার' ট্যাবে বিকাশ, নগদ, রিচার্জ ও বাকি কাস্টমারের হিসাব রাখুন।" else "3) Manage bKash, Nagad, Recharge & due customers inside Folders."
    val guideDismiss get() = if (bn) "বুঝেছি" else "Got it"

    // KPIs
    val kpiTotalProducts get() = if (bn) "মোট পণ্য" else "Products"
    val kpiLowStock get() = if (bn) "স্টক কম" else "Low Stock"
    val kpiOutOfStock get() = if (bn) "স্টক শেষ" else "Out of Stock"
    val kpiStockCostValue get() = if (bn) "স্টক মূল্য (ক্রয়)" else "Stock Cost"
    val kpiStockSaleValue get() = if (bn) "স্টক মূল্য (বিক্রয়)" else "Retail Value"

    // Products
    val addProduct get() = if (bn) "পণ্য যোগ" else "Add Product"
    val editProduct get() = if (bn) "পণ্য সম্পাদনা" else "Edit Product"
    val deleteProduct get() = if (bn) "পণ্য মুছুন" else "Delete Product"
    val deleteProductConfirmTitle get() = if (bn) "পণ্যটি মুছে ফেলবেন?" else "Delete this product?"
    fun deleteProductConfirmBody(name: String) = if (bn) "“$name” এবং এর ক্রয়মূল্যের তথ্য স্থায়ীভাবে মুছে যাবে।" else "“$name” and its cost record will be permanently removed."
    val searchProductHint get() = if (bn) "পণ্যের নাম, বারকোড বা সরবরাহকারী খুঁজুন" else "Search name, barcode, or supplier"
    val filterAll get() = if (bn) "সব" else "All"
    val filterLow get() = if (bn) "স্টক কম" else "Low Stock"
    val filterOut get() = if (bn) "স্টক শেষ" else "Out of Stock"
    val filterWell get() = if (bn) "পর্যাপ্ত" else "Well Stocked"
    val emptyProductsTitle get() = if (bn) "এখনো কোনো পণ্য নেই" else "No products yet"
    val emptyProductsSubtitle get() = if (bn) "আপনার দোকানের প্রথম পণ্য যোগ করে স্টক হিসাব শুরু করুন।" else "Add your first product to start tracking prices and stock."
    val emptyFilterTitle get() = if (bn) "এই ফিল্টারে কোনো পণ্য পাওয়া যায়নি" else "No matching products"
    val purchasePriceShort get() = if (bn) "ক্রয়" else "Cost"
    val sellingPriceShort get() = if (bn) "বিক্রয়" else "Price"
    val marginLabel get() = if (bn) "প্রতি এককে লাভ" else "Profit / unit"
    val skuLabel get() = if (bn) "বারকোড / SKU" else "Barcode / SKU"
    val autoGenerateSku get() = if (bn) "কোড বানান" else "Generate"
    val productNameLabel get() = if (bn) "পণ্যের নাম *" else "Product Name *"
    val categoryLabel get() = if (bn) "ক্যাটাগরি *" else "Category *"
    val subCategoryLabel get() = if (bn) "সাব-ক্যাটাগরি" else "Sub-category"
    val unitLabel get() = if (bn) "একক *" else "Unit *"
    val purchasePriceLabel get() = if (bn) "ক্রয়মূল্য (৳) — শুধু মালিক দেখবেন" else "Purchase Price (৳) — Owner only"
    val sellingPriceLabel get() = if (bn) "বিক্রয়মূল্য (৳) *" else "Selling Price (৳) *"
    val quantityLabel get() = if (bn) "বর্তমান স্টক *" else "Quantity *"
    val lowStockLimitLabel get() = if (bn) "কম স্টক সতর্কতা সীমা" else "Low Stock Alert Limit"
    val supplierLabel get() = if (bn) "সরবরাহকারী (ঐচ্ছিক)" else "Supplier (Optional)"
    val pickPhotoLabel get() = if (bn) "ছবি যোগ করুন" else "Add Photo"
    val changePhotoLabel get() = if (bn) "ছবি বদলান" else "Change Photo"
    val removePhotoLabel get() = if (bn) "ছবি সরান" else "Remove"
    val photoLocalNote get() = if (bn) "ছবিটি এই ফোনে সংরক্ষিত থাকবে।" else "Photo is stored privately on this device."
    val hiddenForSalesman get() = if (bn) "মালিক-সংরক্ষিত" else "Owner only"
    val save get() = if (bn) "সংরক্ষণ করুন" else "Save"
    val cancel get() = if (bn) "বাতিল" else "Cancel"
    val delete get() = if (bn) "মুছুন" else "Delete"
    val edit get() = if (bn) "সম্পাদনা" else "Edit"
    val adjustStock get() = if (bn) "স্টক পরিবর্তন" else "Adjust Stock"

    // Table Headers
    val colProduct get() = if (bn) "পণ্য" else "Product"
    val colCategory get() = if (bn) "ক্যাটাগরি" else "Category"
    val colStock get() = if (bn) "স্টক" else "Stock"
    val colCost get() = if (bn) "ক্রয়মূল্য" else "Cost"
    val colPrice get() = if (bn) "বিক্রয়মূল্য" else "Price"
    val colActions get() = if (bn) "কাজ" else "Actions"

    // Stock
    val stockHealthTitle get() = if (bn) "স্টকের অবস্থা" else "Inventory Health"
    val restock get() = if (bn) "স্টক যোগ (+)" else "Restock (+)"
    val reduceStock get() = if (bn) "কমান (-)" else "Reduce (-)"
    val setExactStock get() = if (bn) "সঠিক সংখ্যা" else "Set Exact"
    val adjustAmountLabel get() = if (bn) "পরিমাণ" else "Amount"
    val adjustNoteLabel get() = if (bn) "কারণ / নোট (ঐচ্ছিক)" else "Note / Reason (Optional)"
    val recentLogsTitle get() = if (bn) "সাম্প্রতিক স্টক ইতিহাস" else "Recent Stock History"
    val noLogsYet get() = if (bn) "এখনো কোনো স্টক পরিবর্তনের রেকর্ড নেই।" else "No stock movement history yet."
    val ownerOnlyHistory get() = if (bn) "স্টক ইতিহাস ও ক্রয়মূল্য শুধু মালিক দেখতে পারবেন।" else "Stock history and cost values are restricted to the owner."

    fun logTypeLabel(type: String): String = when (type) {
        "initial" -> if (bn) "নতুন পণ্য" else "Initial"
        "restock" -> if (bn) "স্টক যোগ" else "Restock"
        "adjust_out" -> if (bn) "স্টক কমানো" else "Reduced"
        "set_exact" -> if (bn) "সমন্বয়" else "Adjusted"
        "sale" -> if (bn) "বিক্রয় (মেমো)" else "Sale (Memo)"
        "sale_cancel" -> if (bn) "মেমো বাতিল" else "Sale Cancelled"
        "purchase" -> if (bn) "ক্রয় এন্ট্রি" else "Purchase"
        "purchase_cancel" -> if (bn) "ক্রয় বাতিল" else "Purchase Cancelled"
        else -> if (bn) "সম্পাদনা" else "Edited"
    }

    // Categories & Businesses
    val activeCategoriesTitle get() = if (bn) "চালু ক্যাটাগরি" else "Active Categories"
    val extraBusinessesTitle get() = if (bn) "অতিরিক্ত ব্যবসা / শাখা" else "Extra Businesses / Units"
    val addCustomCategory get() = if (bn) "কাস্টম ক্যাটাগরি" else "Custom Category"
    val addBusiness get() = if (bn) "নতুন ব্যবসা যোগ" else "Add Business"
    val browseTemplatesTitle get() = if (bn) "৩২টি তৈরি ক্যাটাগরি" else "32 Business Templates"
    val customCatNameBnLabel get() = if (bn) "ক্যাটাগরির বাংলা নাম *" else "Bangla Name *"
    val customCatNameEnLabel get() = if (bn) "ইংরেজি নাম (ঐচ্ছিক)" else "English Name (Optional)"
    val customCatUnitsLabel get() = if (bn) "এককসমূহ (কমা দিয়ে লিখুন)" else "Units (comma separated)"
    val customCatSubsLabel get() = if (bn) "সাব-ক্যাটাগরি (কমা দিয়ে লিখুন)" else "Sub-categories (comma separated)"
    val businessNameLabel get() = if (bn) "ব্যবসা / শাখার নাম *" else "Business Name *"
    val alreadyAdded get() = if (bn) "চালু আছে" else "Added"
    val addToShop get() = if (bn) "যোগ করুন" else "Add"
    val noExtraBusiness get() = if (bn) "একই দোকানে একাধিক ব্যবসা (যেমন: মুদি + মোবাইল রিচার্জ) যোগ করতে পারেন।" else "Add additional businesses inside the same shop (e.g., Grocery + Recharge)."

    // Settings & Salesman
    val shopInfoTitle get() = if (bn) "দোকানের তথ্য" else "Shop Information"
    val appearanceTitle get() = if (bn) "ভাষা ও থিম" else "Language & Theme"
    val languageLabel get() = if (bn) "অ্যাপের ভাষা" else "App Language"
    val themeLabel get() = if (bn) "থিম" else "Theme"
    val themeSystem get() = if (bn) "সিস্টেম" else "System"
    val themeLight get() = if (bn) "হালকা" else "Light"
    val themeDark get() = if (bn) "ডার্ক" else "Dark"
    val roleSecurityTitle get() = if (bn) "সেলসম্যান ও নিরাপত্তা" else "Salesman & Security"
    val roleSecurityNote get() = if (bn) "সেলসম্যান অ্যাকাউন্ট তৈরি করলে মালিক লগ-আউট হবেন না। ক্রয়মূল্য আলাদা মালিক-সংরক্ষিত কালেকশনে এনক্রিপ্টেড/সুরক্ষিত থাকে।" else "Adding a salesman never signs the owner out. Cost prices live in an owner-only Firestore collection enforced by security rules."
    val emailAuthNotice get() = if (bn) "দ্রষ্টব্য: এই পরিবেশে Google Sign-In অটো-সেটআপ আছে। ইমেইল/পাসওয়ার্ড লগইনের জন্য Firebase Console থেকে Email/Password প্রোভাইডার চালু করতে হবে।" else "Note: Google Sign-In is auto-configured here. Enable Email/Password in Firebase Console if you want username/password sign-in."
    val addSalesman get() = if (bn) "সেলসম্যান যোগ" else "Add Salesman"
    val salesmanUsernameLabel get() = if (bn) "ইউজারনেম *" else "Username *"
    val salesmanNameLabel get() = if (bn) "পুরো নাম *" else "Full Name *"
    val salesmanEmailLabel get() = if (bn) "Google ইমেইল (ঐচ্ছিক)" else "Google Email (Optional)"
    val salesmanNotesLabel get() = if (bn) "মন্তব্য (ঐচ্ছিক)" else "Notes (Optional)"
    val noSalesmenYet get() = if (bn) "এখনো কোনো সেলসম্যান যোগ করা হয়নি।" else "No salesman accounts added yet."
    val previewAsSalesman get() = if (bn) "সেলসম্যান ভিউ প্রিভিউ" else "Preview Salesman View"
    val previewAsSalesmanSub get() = if (bn) "ক্রয়মূল্য ও এডিট বাটন লুকিয়ে দেখতে চালু করুন" else "Verify how cost prices and edit controls are hidden"
    val activeLabel get() = if (bn) "চালু" else "Active"
    val disabledLabel get() = if (bn) "বন্ধ" else "Disabled"
    val signOut get() = if (bn) "লগ-আউট" else "Sign Out"
    val showGuide get() = if (bn) "ব্যবহার গাইড দেখুন" else "View Quick Guide"
    val editShopName get() = if (bn) "দোকানের নাম বদলান" else "Rename Shop"
    val phaseNote get() = if (bn) "ফেজ ১: লগইন • ক্যাটাগরি • পণ্য • স্টক • সুরক্ষা রুলস" else "Phase 1: Login • Categories • Products • Stock • Security Rules"

    // Errors / Validation
    val errNameRequired get() = if (bn) "নাম লিখুন" else "Name is required"
    val errPriceInvalid get() = if (bn) "সঠিক মূল্য দিন (০ বা তার বেশি)" else "Enter a valid price (0 or higher)"
    val errQtyInvalid get() = if (bn) "সঠিক পরিমাণ দিন" else "Enter a valid quantity"
    val errUnitRequired get() = if (bn) "একটি একক নির্বাচন করুন" else "Please choose a unit"
    val errCategoryRequired get() = if (bn) "একটি ক্যাটাগরি নির্বাচন করুন" else "Please choose a category"
    val errUsernameInvalid get() = if (bn) "ইউজারনেম কমপক্ষে ২ অক্ষরের হতে হবে" else "Username must be at least 2 characters"
    val errGenericSave get() = if (bn) "সংরক্ষণ করা যায়নি। পুনরায় চেষ্টা করুন।" else "Could not save. Please try again."
    val retry get() = if (bn) "পুনরায় চেষ্টা" else "Retry"
    val savedSuccess get() = if (bn) "সফলভাবে সংরক্ষিত হয়েছে" else "Saved successfully"
    val deletedSuccess get() = if (bn) "মুছে ফেলা হয়েছে" else "Deleted"
    val offlineReadyLabel get() = if (bn) "অফলাইন সাপোর্ট চালু" else "Offline-ready"

    // bKash, Nagad, Rocket, Recharge & Due Customers Folder
    val mfsFolderTitle get() = if (bn) "বিকাশ • নগদ • রিচার্জ" else "bKash • Nagad • Recharge"
    val mfsFolderSubtitle get() = if (bn) "লেনদেন, কমিশন ও বাকি কাস্টমারের সম্পূর্ণ হিসাব ফোল্ডার" else "Transactions, commissions & customer due ledger"
    val mfsOpenFolder get() = if (bn) "ফোল্ডার খুলুন" else "Open Folder"
    val mfsAddEntry get() = if (bn) "নতুন হিসাব" else "New Entry"
    val mfsTransactionsTab get() = if (bn) "লেনদেন" else "Transactions"
    val mfsDueCustomersTab get() = if (bn) "বাকি কাস্টমার" else "Due Customers"
    val mfsKpiTotalDue get() = if (bn) "মোট বাকি" else "Total Due"
    val mfsKpiDueCustomers get() = if (bn) "বাকি কাস্টমার" else "Due Customers"
    val mfsKpiVolume get() = if (bn) "মোট লেনদেন" else "Total Volume"
    val mfsKpiCommission get() = if (bn) "মোট কমিশন" else "Commission"
    val mfsKpiCollected get() = if (bn) "বাকি আদায়" else "Collected"
    val mfsServiceBkash get() = if (bn) "বিকাশ" else "bKash"
    val mfsServiceNagad get() = if (bn) "নগদ" else "Nagad"
    val mfsServiceRocket get() = if (bn) "রকেট" else "Rocket"
    val mfsServiceRecharge get() = if (bn) "রিচার্জ" else "Recharge"
    val mfsServiceCollection get() = if (bn) "বাকি জমা" else "Due Paid"
    val mfsTypeCashIn get() = if (bn) "ক্যাশ ইন" else "Cash In"
    val mfsTypeCashOut get() = if (bn) "ক্যাশ আউট" else "Cash Out"
    val mfsTypeSendMoney get() = if (bn) "সেন্ড মানি" else "Send Money"
    val mfsTypeRecharge get() = if (bn) "মোবাইল রিচার্জ" else "Recharge"
    val mfsTypeBillPay get() = if (bn) "বিল পে" else "Bill Pay"
    val mfsTypeDuePayment get() = if (bn) "বাকি পরিশোধ" else "Due Payment"
    val mfsPayCash get() = if (bn) "নগদ" else "Cash"
    val mfsPayDue get() = if (bn) "বাকি" else "Due"
    val mfsPayPartial get() = if (bn) "আংশিক" else "Partial"
    val mfsCustomerNameLabel get() = if (bn) "কাস্টমারের নাম *" else "Customer Name *"
    val mfsCustomerPhoneLabel get() = if (bn) "মোবাইল নম্বর" else "Mobile Number"
    val mfsAmountLabel get() = if (bn) "টাকার পরিমাণ (৳) *" else "Amount (৳) *"
    val mfsCommissionLabel get() = if (bn) "কমিশন / চার্জ (৳)" else "Commission / Charge (৳)"
    val mfsPaidNowLabel get() = if (bn) "এখন জমা (৳)" else "Paid Now (৳)"
    val mfsTrxIdLabel get() = if (bn) "TrxID (ঐচ্ছিক)" else "TrxID (Optional)"
    val mfsNoteLabel get() = if (bn) "নোট (ঐচ্ছিক)" else "Note (Optional)"
    val mfsCollectDueButton get() = if (bn) "জমা নিন" else "Collect"
    val mfsCollectDueTitle get() = if (bn) "বাকি জমা নিন" else "Collect Due Payment"
    val mfsSmsReminder get() = if (bn) "SMS" else "SMS"
    val mfsWhatsAppReminder get() = if (bn) "WhatsApp" else "WhatsApp"
    val mfsEmptyEntries get() = if (bn) "এখনো কোনো লেনদেন নেই। '+ নতুন হিসাব' চাপুন।" else "No transactions yet. Tap '+ New Entry' to add one."
    val mfsEmptyCustomers get() = if (bn) "কোনো বাকি কাস্টমার নেই।" else "No customers with due balance."
    val mfsDeleteEntryConfirm get() = if (bn) "এই হিসাবটি মুছে দিলে কাস্টমারের বাকিও স্বয়ংক্রিয়ভাবে আপডেট হবে।" else "Deleting this entry will automatically reverse its effect on customer due."
    val mfsSearchCustomerHint get() = if (bn) "কাস্টমারের নাম বা নম্বর খুঁজুন" else "Search customer name or phone"
    val mfsOwnerOnlyNote get() = if (bn) "বিকাশ, নগদ, রিচার্জ ও বাকি হিসাব কেবল মালিক দেখতে পারবেন।" else "bKash, Nagad, Recharge & due accounts are restricted to the owner."
    val mfsErrPaidExceeds get() = if (bn) "জমার পরিমাণ মোট টাকার চেয়ে বেশি হতে পারবে না" else "Paid amount cannot exceed total amount"

    fun mfsServiceLabel(service: String): String = when (service) {
        "bkash" -> mfsServiceBkash
        "nagad" -> mfsServiceNagad
        "rocket" -> mfsServiceRocket
        "recharge" -> mfsServiceRecharge
        "collection" -> mfsServiceCollection
        "memo" -> if (bn) "মেমো" else "Memo"
        "opening" -> if (bn) "পূর্বের বাকি" else "Opening Due"
        else -> service
    }

    fun mfsEntryTypeLabel(type: String): String = when (type) {
        "cash_in" -> mfsTypeCashIn
        "cash_out" -> mfsTypeCashOut
        "send_money" -> mfsTypeSendMoney
        "recharge" -> mfsTypeRecharge
        "bill_pay" -> mfsTypeBillPay
        "due_payment" -> mfsTypeDuePayment
        "opening_due" -> if (bn) "পূর্বের বাকি" else "Previous Due"
        "memo_sale" -> if (bn) "মেমো বিক্রয়" else "Memo Sale"
        else -> type
    }

    fun dueReminderText(shopName: String, customerName: String, dueFormatted: String): String =
        if (bn) {
            "আসসালামু আলাইকুম $customerName, \"$shopName\" দোকানে আপনার মোট বাকি $dueFormatted। সুবিধামতো পরিশোধ করার অনুরোধ রইল। ধন্যবাদ।"
        } else {
            "Assalamu Alaikum $customerName, you have a pending due of $dueFormatted at \"$shopName\". Please clear it at your convenience. Thank you."
        }

    // Home Quick-Access Folders
    val foldersSectionTitle get() = if (bn) "হিসাব ও ফোল্ডার" else "Folders & Daily Accounts"
    val folderMemoTitle get() = if (bn) "মেমো (রসিদ)" else "Memo (Receipt)"
    val folderIncomeExpenseTitle get() = if (bn) "আয় ও ব্যয়" else "Income & Expense"
    val folderSalesPurchasesTitle get() = if (bn) "আজকের ক্রয়-বিক্রয়" else "Sales & Purchases"
    val folderMfsShortTitle get() = if (bn) "বিকাশ • নগদ ও বাকি" else "MFS & Due"

    // Customer Ledger & Previous Due
    val addCustomerBtn get() = if (bn) "+ কাস্টমার যোগ" else "+ Add Customer"
    val addCustomerDialogTitle get() = if (bn) "নতুন বাকি কাস্টমার যোগ করুন" else "Add Due Customer"
    val previousDueLabel get() = if (bn) "পূর্বের বাকি (৳)" else "Previous Due (৳)"
    val ledgerBtn get() = if (bn) "লেজার" else "Ledger"
    val ledgerTitle get() = if (bn) "কাস্টমার লেজার" else "Customer Ledger"
    val printLedgerBtn get() = if (bn) "প্রিন্ট লেজার" else "Print Ledger"
    val runningBalanceLabel get() = if (bn) "ব্যালেন্স" else "Balance"
    val noLedgerEntries get() = if (bn) "এই কাস্টমারের এখনো কোনো লেনদেন নেই।" else "No ledger entries for this customer yet."
    val autoTotalDueLabel get() = if (bn) "সর্বমোট বাকি (অটো)" else "Total Due (Auto)"

    // Memo / POS Receipt & Barcode Scanner
    val memoNewTab get() = if (bn) "নতুন মেমো" else "New Memo"
    val memoHistoryTab get() = if (bn) "মেমো ইতিহাস" else "History"
    val memoScanBarcodeBtn get() = if (bn) "বারকোড স্ক্যান" else "Scan Barcode"
    val memoAddManualBtn get() = if (bn) "পণ্য যোগ (ম্যানুয়াল)" else "Add Item (Manual)"
    val memoCustomItemTab get() = if (bn) "কাস্টম পণ্য" else "Custom Item"
    val memoPickProductTab get() = if (bn) "তালিকা থেকে" else "From List"
    val memoSubtotal get() = if (bn) "মোট মূল্য" else "Subtotal"
    val memoDiscountLabel get() = if (bn) "ছাড় (৳)" else "Discount (৳)"
    val memoNetTotal get() = if (bn) "বিল মোট" else "Net Bill"
    val memoGrandTotalWithPrev get() = if (bn) "পূর্বের বাকিসহ মোট" else "Grand Total (incl. prev)"
    val memoSaveAndPrintBtn get() = if (bn) "সেভ ও প্রিন্ট মেমো" else "Save & Print Memo"
    val memoSaveOnlyBtn get() = if (bn) "শুধু সেভ" else "Save Only"
    val memoPrintBtn get() = if (bn) "প্রিন্ট রসিদ" else "Print Receipt"
    val memoEmptyCart get() = if (bn) "বারকোড স্ক্যান করুন অথবা ম্যানুয়ালি পণ্য যোগ করে মেমো তৈরি করুন।" else "Scan a barcode or manually add products to build a memo."
    val memoEmptyHistory get() = if (bn) "এখনো কোনো মেমো তৈরি হয়নি।" else "No memos created yet."
    val memoCancelConfirm get() = if (bn) "এই মেমোটি বাতিল করলে পণ্যের স্টক এবং কাস্টমারের বাকি আগের অবস্থায় ফিরে যাবে।" else "Cancelling this memo restores product stock and reverses customer due."
    val memoCustomerOptionalHint get() = if (bn) "কাস্টমারের নাম (যেমন: সাধারণ ক্রেতা)" else "Customer name (e.g. Walk-in)"
    val memoWalkInDefault get() = if (bn) "নগদ ক্রেতা" else "Walk-in Customer"
    val scanTitle get() = if (bn) "বারকোড / QR স্ক্যান করুন" else "Scan Barcode / QR"
    val scanInstruction get() = if (bn) "পণ্যের বারকোডের ওপর ক্যামেরা ধরুন — অটোমেটিক মেমোতে যোগ হবে।" else "Point camera at a product barcode — it adds automatically."
    val scanPermissionNeeded get() = if (bn) "বারকোড স্ক্যান করতে ক্যামেরার অনুমতি দিন।" else "Camera permission is required to scan barcodes."
    val scanAllowCamera get() = if (bn) "ক্যামেরা চালু করুন" else "Allow Camera"
    fun scanAddedToast(name: String) = if (bn) "যোগ হয়েছে: $name" else "Added: $name"
    fun scanUnknownTitle(code: String) = if (bn) "অজানা বারকোড: $code" else "Unknown Barcode: $code"
    val scanUnknownSubtitle get() = if (bn) "এই কোডের পণ্য তালিকায় নেই। ম্যানুয়ালি মেমোতে যোগ করবেন?" else "Not found in your catalog. Add it manually to this memo?"
    val scanAddManually get() = if (bn) "ম্যানুয়ালি যোগ করুন" else "Add Manually"
    val itemNameLabel get() = if (bn) "পণ্যের নাম *" else "Item Name *"
    val unitPriceLabel get() = if (bn) "দাম (৳) *" else "Unit Price (৳) *"
    val qtyShortLabel get() = if (bn) "পরিমাণ" else "Qty"
    val printReportBtn get() = if (bn) "প্রিন্ট রিপোর্ট" else "Print Report"

    // Income & Expense Folder
    val ieTodayIncome get() = if (bn) "আজকের আয়" else "Today's Income"
    val ieTodayExpense get() = if (bn) "আজকের ব্যয়" else "Today's Expense"
    val ieTodayProfit get() = if (bn) "আজকের নিট লাভ" else "Today's Net Profit"
    val ieFilterToday get() = if (bn) "আজ" else "Today"
    val ieFilterAll get() = if (bn) "সব" else "All"
    val ieFilterIncome get() = if (bn) "আয়" else "Income"
    val ieFilterExpense get() = if (bn) "ব্যয়" else "Expense"
    val ieAddEntry get() = if (bn) "আয়/ব্যয় যোগ" else "Add Entry"
    val ieHeadLabel get() = if (bn) "খাত / বিবরণ *" else "Category / Head *"
    val ieEmpty get() = if (bn) "কোনো আয় বা ব্যয়ের হিসাব নেই।" else "No income or expense records yet."
    val ieDeleteConfirm get() = if (bn) "এই আয়/ব্যয়ের হিসাবটি মুছে ফেলবেন?" else "Delete this income/expense record?"
    val ieExpenseHeads get() = if (bn) listOf("শ্রমিকের বেতন", "দোকান ভাড়া", "বিদ্যুৎ বিল", "পরিবহন", "নাস্তা/আপ্যায়ন", "অন্যান্য ব্যয়") else listOf("Wages", "Shop Rent", "Electricity", "Transport", "Snacks", "Other Expense")
    val ieIncomeHeads get() = if (bn) listOf("কমিশন আয়", "ভাড়া আয়", "পুরাতন মালামাল বিক্রি", "অন্যান্য আয়") else listOf("Commission", "Rental Income", "Scrap Sale", "Other Income")

    // Today's Sales & Purchases Folder
    val spTodaySales get() = if (bn) "আজকের বিক্রয়" else "Today's Sales"
    val spTodayPurchases get() = if (bn) "আজকের ক্রয়" else "Today's Purchases"
    val spSalesTab get() = if (bn) "বিক্রয় (মেমো)" else "Sales (Memos)"
    val spPurchasesTab get() = if (bn) "ক্রয় এন্ট্রি" else "Purchases"
    val spAddPurchase get() = if (bn) "ক্রয় এন্ট্রি" else "Add Purchase"
    val spSelectProduct get() = if (bn) "পণ্য নির্বাচন করুন *" else "Select Product *"
    val spUnitCostLabel get() = if (bn) "ক্রয় দর (প্রতি একক ৳) *" else "Unit Cost (৳) *"
    val spEmptyPurchases get() = if (bn) "এখনো কোনো ক্রয় এন্ট্রি নেই।" else "No purchase entries yet."
    val spDeletePurchaseConfirm get() = if (bn) "এই ক্রয় এন্ট্রি মুছলে স্টক কমে যাবে।" else "Deleting this purchase reduces product stock."
    val spNoProductsForPurchase get() = if (bn) "ক্রয় এন্ট্রি করার আগে প্রথমে পণ্য যোগ করুন।" else "Add a product first before logging a purchase."
    val spSupplierDue get() = if (bn) "মহাজন বাকি" else "Supplier Due"
}
