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
    val tabCategories get() = if (bn) "ক্যাটাগরি" else "Categories"
    val tabSettings get() = if (bn) "সেটিংস" else "Settings"

    // Onboarding
    val onboardingTitle get() = if (bn) "আপনার ব্যবসার ধরন বেছে নিন" else "Choose your business category"
    val onboardingSubtitle get() = if (bn) "ক্যাটাগরি অনুযায়ী উপযুক্ত একক, সাব-ক্যাটাগরি ও পণ্যের ঘর তৈরি হবে।" else "Units, sub-categories, and special product fields adapt automatically."
    val searchCategoryHint get() = if (bn) "ব্যবসার ধরন খুঁজুন (যেমন: মুদি, ফার্মেসি, কাপড়)" else "Search category (e.g. Grocery, Pharmacy, Clothing)"
    val noCategoryMatch get() = if (bn) "কোনো ক্যাটাগরি পাওয়া যায়নি" else "No matching categories found"
    val shopSetupTitle get() = if (bn) "দোকানের তথ্য দিন" else "Set up your shop"
    val shopNameLabel get() = if (bn) "দোকানের নাম *" else "Shop Name *"
    val shopNameHint get() = if (bn) "যেমন: রহমান স্টোর" else "e.g. Rahman Store"
    val shopNameRequired get() = if (bn) "দোকানের নাম লিখুন" else "Please enter your shop name"
    val includedUnitsLabel get() = if (bn) "প্রস্তুত এককসমূহ" else "Included Units"
    val includedSubCatsLabel get() = if (bn) "সাব-ক্যাটাগরি" else "Default Sub-categories"
    val specialFieldsLabel get() = if (bn) "বিশেষ তথ্য ঘর" else "Tailored Fields"
    val startTrialButton get() = if (bn) "দোকান তৈরি করুন (১৪ দিন ফ্রি)" else "Create Shop (14-Day Free Trial)"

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
    val guideStep3 get() = if (bn) "৩) 'ক্যাটাগরি' ট্যাবে নতুন ব্যবসা বা সাব-ক্যাটাগরি যোগ করুন।" else "3) Add extra businesses or custom folders in Categories."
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
}
