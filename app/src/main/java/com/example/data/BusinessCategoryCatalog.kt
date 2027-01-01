package com.example.data

data class CustomFieldSpec(
    val key: String,
    val labelBn: String,
    val labelEn: String,
    val placeholderBn: String,
    val placeholderEn: String,
) {
    fun label(lang: AppLang): String = if (lang == AppLang.BN) labelBn else labelEn
    fun placeholder(lang: AppLang): String = if (lang == AppLang.BN) placeholderBn else placeholderEn
}

data class BusinessCategoryTemplate(
    val key: String,
    val nameBn: String,
    val nameEn: String,
    val iconKey: String,
    val defaultUnitsBn: List<String>,
    val defaultUnitsEn: List<String>,
    val subCategoriesBn: List<String>,
    val subCategoriesEn: List<String>,
    val customFields: List<CustomFieldSpec> = emptyList(),
) {
    fun name(lang: AppLang): String = if (lang == AppLang.BN) nameBn else nameEn
    fun units(lang: AppLang): List<String> = if (lang == AppLang.BN) defaultUnitsBn else defaultUnitsEn
    fun subCategories(lang: AppLang): List<String> =
        if (lang == AppLang.BN) subCategoriesBn else subCategoriesEn
}

object BusinessCategoryCatalog {
    val FIELD_BATCH = CustomFieldSpec("batchNo", "ব্যাচ নম্বর", "Batch No", "B-2026-01", "B-2026-01")
    val FIELD_EXPIRY = CustomFieldSpec("expiryDate", "মেয়াদোত্তীর্ণের তারিখ", "Expiry Date", "১২/২০২৭", "12/2027")
    val FIELD_GENERIC = CustomFieldSpec("genericName", "জেনেরিক নাম", "Generic Name", "প্যারাসিটামল", "Paracetamol")
    val FIELD_SIZE = CustomFieldSpec("size", "সাইজ", "Size", "M / L / XL / 42", "M / L / XL / 42")
    val FIELD_COLOR = CustomFieldSpec("color", "রঙ", "Color", "কালো / সাদা", "Black / White")
    val FIELD_FABRIC = CustomFieldSpec("fabric", "কাপড় / ব্র্যান্ড", "Fabric / Brand", "সুতি", "Cotton")
    val FIELD_IMEI = CustomFieldSpec("imei", "IMEI / সিরিয়াল", "IMEI / Serial", "১৫ ডিজিট IMEI", "15-digit IMEI")
    val FIELD_WARRANTY = CustomFieldSpec("warranty", "ওয়ারেন্টি", "Warranty", "১২ মাস", "12 months")
    val FIELD_MODEL = CustomFieldSpec("model", "মডেল", "Model", "মডেল নম্বর", "Model number")
    val FIELD_BRAND = CustomFieldSpec("brand", "ব্র্যান্ড", "Brand", "ব্র্যান্ডের নাম", "Brand name")
    val FIELD_KARAT = CustomFieldSpec("karat", "ক্যারেট", "Karat", "২২ ক্যারেট", "22K")
    val FIELD_WEIGHT = CustomFieldSpec("weight", "ওজন (ভরি/আনা)", "Weight", "১ ভরি ৪ আনা", "11.66g")
    val FIELD_PART_NO = CustomFieldSpec("partNo", "পার্ট নম্বর", "Part Number", "OEM কোড", "OEM code")
    val FIELD_AUTHOR = CustomFieldSpec("author", "লেখক / প্রকাশনী", "Author / Publisher", "প্রকাশনীর নাম", "Publisher")
    val FIELD_SHADE = CustomFieldSpec("shade", "শেড / ভ্যারিয়েন্ট", "Shade / Variant", "ন্যাচারাল", "Natural")
    val FIELD_ORIGIN = CustomFieldSpec("origin", "উৎস / অঞ্চল", "Origin", "দিনাজপুর", "Dinajpur")
    val FIELD_MATERIAL = CustomFieldSpec("material", "উপাদান / কাঠ", "Material", "সেগুন কাঠ", "Teak wood")
    val FIELD_OPERATOR = CustomFieldSpec("operator", "অপারেটর", "Operator", "বিকাশ / নগদ / রবি", "bKash / Nagad / Robi")
    val FIELD_MRP = CustomFieldSpec("mrp", "MRP / গায়ের দাম", "MRP / Print Price", "৳১২০", "৳120")
    val FIELD_PACK_SIZE = CustomFieldSpec("packSize", "প্যাক সাইজ / ওজন", "Pack Size / Net Wt", "৫০০ গ্রাম / ১ লিটার", "500g / 1L")
    val FIELD_RACK_NO = CustomFieldSpec("rackNo", "র‍্যাক / সেলফ নম্বর", "Rack / Shelf No", "র‍্যাক-A2", "Rack-A2")
    val FIELD_FLAVOUR = CustomFieldSpec("flavour", "ফ্লেভার / ধরন", "Flavour / Variant", "মসলা / চকলেট", "Spicy / Chocolate")
    val FIELD_STRENGTH = CustomFieldSpec("strength", "পাওয়ার / মাত্রা", "Strength / Dosage", "৫০০ মি.গ্রা.", "500mg")
    val FIELD_DOSAGE_FORM = CustomFieldSpec("dosageForm", "ওষুধের ধরন", "Dosage Form", "ট্যাবলেট / সিরাপ", "Tablet / Syrup")
    val FIELD_RAM_ROM = CustomFieldSpec("ramRom", "RAM / স্টোরেজ", "RAM / Storage", "8GB / 128GB", "8GB / 128GB")
    val FIELD_BATTERY = CustomFieldSpec("battery", "ব্যাটারি / ক্যাপাসিটি", "Battery / Capacity", "5000mAh / 20W", "5000mAh / 20W")
    val FIELD_CONDITION = CustomFieldSpec("condition", "কন্ডিশন", "Condition", "নতুন / ব্যবহৃত", "New / Used")
    val FIELD_VOLTAGE = CustomFieldSpec("voltage", "ভোল্টেজ / ওয়াট", "Voltage / Watt", "220V / 18W", "220V / 18W")
    val FIELD_GENDER = CustomFieldSpec("gender", "ব্যবহারকারী", "For", "পুরুষ / মহিলা / শিশু", "Men / Women / Kids")
    val FIELD_SEASON = CustomFieldSpec("season", "সিজন", "Season", "গ্রীষ্ম / শীত", "Summer / Winter")
    val FIELD_SKIN_TYPE = CustomFieldSpec("skinType", "ত্বক / চুলের ধরন", "Skin / Hair Type", "অয়েলি / ড্রাই", "Oily / Dry")
    val FIELD_DIAMETER = CustomFieldSpec("diameter", "ব্যাস / থিকনেস", "Diameter / Gauge", "০.৫ ইঞ্চি / ২ এমএম", "0.5 inch / 2mm")
    val FIELD_COMPATIBILITY = CustomFieldSpec("compatibility", "সামঞ্জস্যপূর্ণ মডেল", "Compatible With", "হোন্ডা / বাজাজ / Samsung", "Honda / Bajaj / Samsung")

    val allCustomFields: Map<String, CustomFieldSpec> = listOf(
        FIELD_BATCH, FIELD_EXPIRY, FIELD_GENERIC, FIELD_SIZE, FIELD_COLOR, FIELD_FABRIC,
        FIELD_IMEI, FIELD_WARRANTY, FIELD_MODEL, FIELD_BRAND, FIELD_KARAT, FIELD_WEIGHT,
        FIELD_PART_NO, FIELD_AUTHOR, FIELD_SHADE, FIELD_ORIGIN, FIELD_MATERIAL, FIELD_OPERATOR,
        FIELD_MRP, FIELD_PACK_SIZE, FIELD_RACK_NO, FIELD_FLAVOUR, FIELD_STRENGTH, FIELD_DOSAGE_FORM,
        FIELD_RAM_ROM, FIELD_BATTERY, FIELD_CONDITION, FIELD_VOLTAGE, FIELD_GENDER, FIELD_SEASON,
        FIELD_SKIN_TYPE, FIELD_DIAMETER, FIELD_COMPATIBILITY,
    ).associateBy { it.key }

    val categories: List<BusinessCategoryTemplate> = listOf(
        BusinessCategoryTemplate(
            key = "grocery",
            nameBn = "মুদি দোকান",
            nameEn = "Grocery",
            iconKey = "grocery",
            defaultUnitsBn = listOf("কেজি", "লিটার", "পিস", "গ্রাম", "প্যাকেট", "ডজন", "বোতল", "বস্তা", "কার্টন"),
            defaultUnitsEn = listOf("kg", "litre", "piece", "gram", "packet", "dozen", "bottle", "sack", "carton"),
            subCategoriesBn = listOf("চাল ও ডাল", "তেল ও মশলা", "চিনি ও আটা", "দুধ ও চা", "বিস্কুট ও স্ন্যাকস", "নুডলস ও পাস্তা", "পানীয়", "সাবান ও ডিটারজেন্ট", "বেবি ফুড", "হিমায়িত খাবার"),
            subCategoriesEn = listOf("Rice & Lentils", "Oil & Spices", "Sugar & Flour", "Milk & Tea", "Snacks", "Noodles & Pasta", "Beverages", "Cleaning", "Baby Food", "Frozen"),
            customFields = listOf(FIELD_BRAND, FIELD_PACK_SIZE, FIELD_EXPIRY, FIELD_MRP, FIELD_FLAVOUR, FIELD_BATCH, FIELD_ORIGIN, FIELD_RACK_NO),
        ),
        BusinessCategoryTemplate(
            key = "pharmacy",
            nameBn = "ফার্মেসি",
            nameEn = "Pharmacy",
            iconKey = "pharmacy",
            defaultUnitsBn = listOf("পাতা", "বক্স", "পিস", "বোতল", "ভায়াল", "টিউব", "ক্যাপ", "ড্রপ"),
            defaultUnitsEn = listOf("strip", "box", "piece", "bottle", "vial", "tube", "cap", "drop"),
            subCategoriesBn = listOf("ট্যাবলেট", "ক্যাপসুল", "সিরাপ", "ইনজেকশন", "ড্রপ ও মলম", "স্যানিটারি ও ডায়াপার", "বেবি কেয়ার", "মেডিকেল ডিভাইস", "ভিটামিন ও সাপ্লিমেন্ট", "সার্জিক্যাল আইটেম"),
            subCategoriesEn = listOf("Tablets", "Capsules", "Syrups", "Injections", "Drops & Cream", "Sanitary & Diaper", "Baby Care", "Devices", "Vitamins", "Surgical"),
            customFields = listOf(FIELD_GENERIC, FIELD_STRENGTH, FIELD_DOSAGE_FORM, FIELD_BRAND, FIELD_BATCH, FIELD_EXPIRY, FIELD_MRP, FIELD_PACK_SIZE, FIELD_RACK_NO),
        ),
        BusinessCategoryTemplate(
            key = "clothing",
            nameBn = "কাপড়ের দোকান",
            nameEn = "Clothing",
            iconKey = "clothing",
            defaultUnitsBn = listOf("পিস", "সেট", "গজ", "জোড়া", "ডজন", "থান"),
            defaultUnitsEn = listOf("piece", "set", "yard", "pair", "dozen", "bundle"),
            subCategoriesBn = listOf("শার্ট ও টি-শার্ট", "প্যান্ট ও জিন্স", "পাঞ্জাবি ও পায়জামা", "শাড়ি", "থ্রি-পিস ও কুর্তি", "বোরকা ও হিজাব", "বাচ্চাদের পোশাক", "লুঙ্গি ও গামছা", "শীতের কাপড়", "অন্তর্বাস"),
            subCategoriesEn = listOf("Shirts & Tees", "Pants & Jeans", "Panjabi", "Saree", "Three-Piece", "Hijab & Borka", "Kids Wear", "Lungi", "Winter Wear", "Innerwear"),
            customFields = listOf(FIELD_BRAND, FIELD_SIZE, FIELD_COLOR, FIELD_FABRIC, FIELD_GENDER, FIELD_SEASON, FIELD_MODEL, FIELD_RACK_NO),
        ),
        BusinessCategoryTemplate(
            key = "shoes",
            nameBn = "জুতার দোকান",
            nameEn = "Shoes",
            iconKey = "shoes",
            defaultUnitsBn = listOf("জোড়া", "বক্স", "পিস", "ডজন"),
            defaultUnitsEn = listOf("pair", "box", "piece", "dozen"),
            subCategoriesBn = listOf("পুরুষদের জুতা", "মেয়েদের জুতা", "স্যান্ডেল ও চপ্পল", "স্কুল সু", "স্পোর্টস সু", "লোফার ও বুট", "বাচ্চাদের জুতা", "মোজা ও পলিশ"),
            subCategoriesEn = listOf("Men's Shoes", "Women's Shoes", "Sandals", "School Shoes", "Sports", "Loafers", "Kids Shoes", "Socks & Polish"),
            customFields = listOf(FIELD_BRAND, FIELD_SIZE, FIELD_COLOR, FIELD_MATERIAL, FIELD_GENDER, FIELD_MODEL, FIELD_WARRANTY, FIELD_RACK_NO),
        ),
        BusinessCategoryTemplate(
            key = "cosmetics",
            nameBn = "কসমেটিক্স",
            nameEn = "Cosmetics",
            iconKey = "cosmetics",
            defaultUnitsBn = listOf("পিস", "বোতল", "টিউব", "প্যাকেট", "সেট", "ডজন", "জার"),
            defaultUnitsEn = listOf("piece", "bottle", "tube", "packet", "set", "dozen", "jar"),
            subCategoriesBn = listOf("স্কিন কেয়ার", "হেয়ার কেয়ার", "পারফিউম ও বডি স্প্রে", "মেকআপ ও লিপস্টিক", "ফেইসওয়াশ ও ক্রিম", "ইমিটেশন গয়না", "ব্যাগ ও পার্স", "নেইল কেয়ার"),
            subCategoriesEn = listOf("Skin Care", "Hair Care", "Perfume", "Makeup", "Facewash & Cream", "Jewelry", "Bags", "Nail Care"),
            customFields = listOf(FIELD_BRAND, FIELD_SHADE, FIELD_SKIN_TYPE, FIELD_PACK_SIZE, FIELD_EXPIRY, FIELD_MRP, FIELD_ORIGIN, FIELD_BATCH),
        ),
        BusinessCategoryTemplate(
            key = "electronics",
            nameBn = "ইলেকট্রনিক্স",
            nameEn = "Electronics",
            iconKey = "electronics",
            defaultUnitsBn = listOf("পিস", "সেট", "বক্স", "গজ", "কয়েল", "ফুট"),
            defaultUnitsEn = listOf("piece", "set", "box", "yard", "coil", "ft"),
            subCategoriesBn = listOf("লাইট ও বাল্ব", "ফ্যান ও এসি", "টিভি ও ফ্রিজ", "ওয়্যারিং ও কেবল", "সুইচ ও সকেট", "আইপিএস ও ব্যাটারি", "মাল্টিপ্লাগ ও অ্যাডাপ্টার", "কিচেন অ্যাপ্লায়েন্স"),
            subCategoriesEn = listOf("Lights & Bulbs", "Fans & AC", "TV & Fridge", "Wiring", "Switches", "IPS & Battery", "Adapters", "Kitchen Appliances"),
            customFields = listOf(FIELD_BRAND, FIELD_MODEL, FIELD_VOLTAGE, FIELD_WARRANTY, FIELD_COLOR, FIELD_IMEI, FIELD_ORIGIN, FIELD_RACK_NO),
        ),
        BusinessCategoryTemplate(
            key = "mobile",
            nameBn = "মোবাইল ও এক্সেসরিজ",
            nameEn = "Mobile & Accessories",
            iconKey = "mobile",
            defaultUnitsBn = listOf("পিস", "বক্স", "সেট", "ডজন"),
            defaultUnitsEn = listOf("piece", "box", "set", "dozen"),
            subCategoriesBn = listOf("স্মার্টফোন", "বাটন ফোন", "চার্জার ও কেবল", "ইয়ারফোন ও এয়ারবাডস", "কভার ও ব্যাক কেস", "গ্লাস ও প্রটেক্টর", "পাওয়ারব্যাংক", "ব্যাটারি ও ডিসপ্লে", "মেমোরি ও পেনড্রাইভ", "সিম ও রিপেয়ারিং"),
            subCategoriesEn = listOf("Smartphones", "Feature Phones", "Chargers & Cables", "Audio & Earbuds", "Covers", "Screen Guards", "Powerbanks", "Battery & Display", "Storage", "SIM & Repair"),
            customFields = listOf(FIELD_BRAND, FIELD_MODEL, FIELD_IMEI, FIELD_RAM_ROM, FIELD_BATTERY, FIELD_COLOR, FIELD_CONDITION, FIELD_WARRANTY, FIELD_COMPATIBILITY),
        ),
        BusinessCategoryTemplate(
            key = "computer",
            nameBn = "কম্পিউটার",
            nameEn = "Computer",
            iconKey = "computer",
            defaultUnitsBn = listOf("পিস", "সেট", "বক্স", "প্যাকেট"),
            defaultUnitsEn = listOf("piece", "set", "box", "packet"),
            subCategoriesBn = listOf("ল্যাপটপ", "ডেস্কটপ ও মনিটর", "র‍্যাম ও এসএসডি", "কীবোর্ড ও মাউস", "প্রিন্টার ও টোনার", "রাউটার ও নেটওয়ার্ক", "সিসিটিভি ক্যামেরা", "কেবল ও হাব"),
            subCategoriesEn = listOf("Laptops", "Desktop & Monitor", "RAM & SSD", "Keyboard & Mouse", "Printers & Ink", "Networking", "CCTV", "Cables & Hubs"),
            customFields = listOf(FIELD_BRAND, FIELD_MODEL, FIELD_IMEI, FIELD_RAM_ROM, FIELD_WARRANTY, FIELD_CONDITION, FIELD_VOLTAGE, FIELD_COLOR),
        ),
        BusinessCategoryTemplate(
            key = "hardware",
            nameBn = "হার্ডওয়্যার",
            nameEn = "Hardware",
            iconKey = "hardware",
            defaultUnitsBn = listOf("পিস", "কেজি", "বক্স", "ফুট", "লিটার", "বস্তা", "ডজন", "গ্যালন"),
            defaultUnitsEn = listOf("piece", "kg", "box", "ft", "litre", "bag", "dozen", "gallon"),
            subCategoriesBn = listOf("রং ও বার্নিশ", "পেরেক ও স্ক্রু", "হ্যান্ড ও পাওয়ার টুলস", "তালা ও কব্জা", "সিমেন্ট, বালু ও রড", "টিন ও শীট", "গ্লু ও সিল্যান্ট"),
            subCategoriesEn = listOf("Paints", "Nails & Screws", "Tools", "Locks & Hinges", "Cement & Rod", "Sheets", "Adhesives"),
            customFields = listOf(FIELD_BRAND, FIELD_SIZE, FIELD_DIAMETER, FIELD_MATERIAL, FIELD_COLOR, FIELD_PACK_SIZE, FIELD_WEIGHT, FIELD_RACK_NO),
        ),
        BusinessCategoryTemplate(
            key = "sanitary",
            nameBn = "স্যানিটারি",
            nameEn = "Sanitary",
            iconKey = "sanitary",
            defaultUnitsBn = listOf("পিস", "ফুট", "সেট", "জোড়া", "বক্স", "বান্ডিল"),
            defaultUnitsEn = listOf("piece", "ft", "set", "pair", "box", "bundle"),
            subCategoriesBn = listOf("পাইপ ও ফিটিংস", "কল ও শাওয়ার", "বেসিন ও কমোড", "পানির ট্যাংক", "মোটর ও পাম্প", "টাইলস ও ফিটিংস"),
            subCategoriesEn = listOf("Pipes & Fittings", "Taps & Showers", "Basins & Commodes", "Tanks", "Motors", "Tiles"),
            customFields = listOf(FIELD_BRAND, FIELD_SIZE, FIELD_DIAMETER, FIELD_MATERIAL, FIELD_COLOR, FIELD_MODEL, FIELD_WARRANTY),
        ),
        BusinessCategoryTemplate(
            key = "furniture",
            nameBn = "ফার্নিচার",
            nameEn = "Furniture",
            iconKey = "furniture",
            defaultUnitsBn = listOf("পিস", "সেট", "জোড়া", "ফুট"),
            defaultUnitsEn = listOf("piece", "set", "pair", "ft"),
            subCategoriesBn = listOf("খাট ও আলমারি", "সোফা সেট", "ডাইনিং টেবিল", "পড়ার টেবিল ও চেয়ার", "ড্রেসিং টেবিল", "অফিস ফার্নিচার", "ম্যাট্রেস ও পর্দা"),
            subCategoriesEn = listOf("Beds & Wardrobes", "Sofas", "Dining", "Tables & Chairs", "Dressing", "Office", "Mattress"),
            customFields = listOf(FIELD_MATERIAL, FIELD_SIZE, FIELD_COLOR, FIELD_BRAND, FIELD_WARRANTY, FIELD_CONDITION),
        ),
        BusinessCategoryTemplate(
            key = "stationery",
            nameBn = "স্টেশনারি ও বই",
            nameEn = "Stationery & Books",
            iconKey = "stationery",
            defaultUnitsBn = listOf("পিস", "ডজন", "বক্স", "রিম", "সেট", "প্যাকেট"),
            defaultUnitsEn = listOf("piece", "dozen", "box", "ream", "set", "packet"),
            subCategoriesBn = listOf("পাঠ্যবই ও গাইড", "গল্প ও ইসলামিক বই", "খাতা ও ডায়েরি", "কলম ও পেন্সিল", "অফিস সামগ্রী", "আর্ট ও ক্রাফট", "ফটোকপি ও প্রিন্ট"),
            subCategoriesEn = listOf("Textbooks", "General Books", "Notebooks", "Pens & Pencils", "Office Supplies", "Art & Craft", "Copy Paper"),
            customFields = listOf(FIELD_AUTHOR, FIELD_BRAND, FIELD_SIZE, FIELD_COLOR, FIELD_MRP, FIELD_PACK_SIZE, FIELD_RACK_NO),
        ),
        BusinessCategoryTemplate(
            key = "restaurant",
            nameBn = "রেস্টুরেন্ট",
            nameEn = "Restaurant",
            iconKey = "restaurant",
            defaultUnitsBn = listOf("প্লেট", "বাটি", "পিস", "কাপ", "গ্লাস", "প্যাকেট", "বক্স"),
            defaultUnitsEn = listOf("plate", "bowl", "piece", "cup", "glass", "packet", "box"),
            subCategoriesBn = listOf("ভাত ও বিরিয়ানি", "মাছ ও মাংস", "ভর্তা ও সবজি", "সকালের নাস্তা", "ফাস্ট ফুড ও বার্গার", "কফি ও পানীয়", "ডেজার্ট"),
            subCategoriesEn = listOf("Rice & Biryani", "Curry", "Sides", "Breakfast", "Fast Food", "Drinks", "Desserts"),
            customFields = listOf(FIELD_SIZE, FIELD_FLAVOUR, FIELD_PACK_SIZE, FIELD_MRP),
        ),
        BusinessCategoryTemplate(
            key = "tea_stall",
            nameBn = "চায়ের দোকান",
            nameEn = "Tea Stall",
            iconKey = "tea",
            defaultUnitsBn = listOf("কাপ", "পিস", "প্যাকেট", "কেজি", "বক্স"),
            defaultUnitsEn = listOf("cup", "piece", "packet", "kg", "box"),
            subCategoriesBn = listOf("চা ও কফি", "বিস্কুট ও কেক", "পান ও সিগারেট", "কোল্ড ড্রিংকস", "নাস্তা ও চানাচুর"),
            subCategoriesEn = listOf("Tea & Coffee", "Biscuits & Cake", "Paan", "Cold Drinks", "Snacks"),
            customFields = listOf(FIELD_BRAND, FIELD_FLAVOUR, FIELD_MRP, FIELD_EXPIRY),
        ),
        BusinessCategoryTemplate(
            key = "bakery",
            nameBn = "বেকারি ও মিষ্টি",
            nameEn = "Bakery & Sweets",
            iconKey = "bakery",
            defaultUnitsBn = listOf("কেজি", "পিস", "বক্স", "পাউন্ড", "প্যাকেট", "গ্রাম"),
            defaultUnitsEn = listOf("kg", "piece", "box", "lb", "packet", "gram"),
            subCategoriesBn = listOf("মিষ্টি ও দই", "বার্থডে কেক", "পেস্ট্রি ও রোল", "রুটি ও বন", "বিস্কুট ও টোস্ট", "বেকারি কাঁচামাল"),
            subCategoriesEn = listOf("Sweets & Curd", "Cakes", "Pastry", "Bread & Buns", "Biscuits", "Ingredients"),
            customFields = listOf(FIELD_FLAVOUR, FIELD_WEIGHT, FIELD_EXPIRY, FIELD_BATCH, FIELD_MRP, FIELD_PACK_SIZE),
        ),
        BusinessCategoryTemplate(
            key = "fish",
            nameBn = "মাছের দোকান",
            nameEn = "Fish",
            iconKey = "fish",
            defaultUnitsBn = listOf("কেজি", "গ্রাম", "হালি", "পিস", "মণ"),
            defaultUnitsEn = listOf("kg", "gram", "hali", "piece", "maund"),
            subCategoriesBn = listOf("দেশি মাছ", "ইলিশ ও সামুদ্রিক", "চিংড়ি", "শুঁটকি", "চাষের মাছ"),
            subCategoriesEn = listOf("River Fish", "Hilsa & Sea Fish", "Shrimp", "Dry Fish", "Farmed"),
            customFields = listOf(FIELD_ORIGIN),
        ),
        BusinessCategoryTemplate(
            key = "meat",
            nameBn = "মাংসের দোকান",
            nameEn = "Meat",
            iconKey = "meat",
            defaultUnitsBn = listOf("কেজি", "গ্রাম", "পিস"),
            defaultUnitsEn = listOf("kg", "gram", "piece"),
            subCategoriesBn = listOf("গরুর মাংস", "খাসির মাংস", "ব্রয়লার মুরগি", "দেশি মুরগি", "সোনালি"),
            subCategoriesEn = listOf("Beef", "Mutton", "Broiler", "Deshi Chicken", "Sonali"),
            customFields = listOf(FIELD_ORIGIN),
        ),
        BusinessCategoryTemplate(
            key = "vegetables",
            nameBn = "শাকসবজি ও ফল",
            nameEn = "Vegetables & Fruit",
            iconKey = "vegetables",
            defaultUnitsBn = listOf("কেজি", "গ্রাম", "আঁটি", "হালি", "ডজন", "পিস"),
            defaultUnitsEn = listOf("kg", "gram", "bundle", "hali", "dozen", "piece"),
            subCategoriesBn = listOf("সবজি", "শাক", "দেশি ফল", "বিদেশি ফল", "আলু ও পেঁয়াজ"),
            subCategoriesEn = listOf("Vegetables", "Leafy Greens", "Local Fruits", "Imported", "Staples"),
            customFields = listOf(FIELD_ORIGIN),
        ),
        BusinessCategoryTemplate(
            key = "rice_wholesale",
            nameBn = "চাল ও পাইকারি",
            nameEn = "Rice & Wholesale",
            iconKey = "rice",
            defaultUnitsBn = listOf("বস্তা", "কেজি", "মণ", "কুইন্টাল", "কার্টন", "ডজন"),
            defaultUnitsEn = listOf("sack", "kg", "maund", "quintal", "carton", "dozen"),
            subCategoriesBn = listOf("মিনিকেট ও নাজিরশাইল", "মোটা চাল", "পোলাওয়ের চাল", "ডাল ও তেল", "চিনি ও আটা"),
            subCategoriesEn = listOf("Fine Rice", "Coarse Rice", "Polao Rice", "Pulses & Oil", "Sugar & Flour"),
            customFields = listOf(FIELD_ORIGIN, FIELD_BRAND),
        ),
        BusinessCategoryTemplate(
            key = "poultry",
            nameBn = "পোল্ট্রি ও ফিড",
            nameEn = "Poultry & Feed",
            iconKey = "poultry",
            defaultUnitsBn = listOf("বস্তা", "কেজি", "পিস", "বোতল", "ডোজ"),
            defaultUnitsEn = listOf("bag", "kg", "piece", "bottle", "dose"),
            subCategoriesBn = listOf("মুরগির বাচ্চা", "পোল্ট্রি ফিড", "মাছের খাবার", "গরুর খাবার", "ভ্যাকসিন ও ওষুধ"),
            subCategoriesEn = listOf("Chicks", "Poultry Feed", "Fish Feed", "Cattle Feed", "Vaccines"),
            customFields = listOf(FIELD_BRAND, FIELD_BATCH, FIELD_EXPIRY),
        ),
        BusinessCategoryTemplate(
            key = "fertilizer",
            nameBn = "সার ও বীজ",
            nameEn = "Fertilizer & Seeds",
            iconKey = "fertilizer",
            defaultUnitsBn = listOf("বস্তা", "কেজি", "প্যাকেট", "বোতল", "লিটার"),
            defaultUnitsEn = listOf("bag", "kg", "packet", "bottle", "litre"),
            subCategoriesBn = listOf("ইউরিয়া ও ডিএপি", "জৈব সার", "ধান ও সবজি বীজ", "কীটনাশক", "কৃষি যন্ত্র"),
            subCategoriesEn = listOf("Chemical Fertilizer", "Organic", "Seeds", "Pesticides", "Tools"),
            customFields = listOf(FIELD_BRAND, FIELD_BATCH, FIELD_EXPIRY),
        ),
        BusinessCategoryTemplate(
            key = "tailoring",
            nameBn = "দর্জি",
            nameEn = "Tailoring",
            iconKey = "tailoring",
            defaultUnitsBn = listOf("পিস", "গজ", "সেট", "ডজন"),
            defaultUnitsEn = listOf("piece", "yard", "set", "dozen"),
            subCategoriesBn = listOf("সেলাই চার্জ", "কাপড়", "বোতাম ও জিপার", "সুতা ও লেস", "বক্রাম"),
            subCategoriesEn = listOf("Stitching", "Fabric", "Buttons & Zip", "Thread & Lace", "Lining"),
            customFields = listOf(FIELD_SIZE, FIELD_COLOR),
        ),
        BusinessCategoryTemplate(
            key = "salon",
            nameBn = "সেলুন",
            nameEn = "Salon",
            iconKey = "salon",
            defaultUnitsBn = listOf("সার্ভিস", "পিস", "বোতল", "প্যাকেট"),
            defaultUnitsEn = listOf("service", "piece", "bottle", "packet"),
            subCategoriesBn = listOf("হেয়ার কাট ও শেভ", "ফেসিয়াল", "হেয়ার কালার", "জেল ও ক্রিম", "ব্লেড ও সামগ্রী"),
            subCategoriesEn = listOf("Haircut & Shave", "Facial", "Hair Color", "Gels & Creams", "Tools"),
            customFields = listOf(FIELD_BRAND),
        ),
        BusinessCategoryTemplate(
            key = "laundry",
            nameBn = "লন্ড্রি",
            nameEn = "Laundry",
            iconKey = "laundry",
            defaultUnitsBn = listOf("পিস", "কেজি", "সেট", "জোড়া"),
            defaultUnitsEn = listOf("piece", "kg", "set", "pair"),
            subCategoriesBn = listOf("ইস্ত্রি", "ওয়াশ ও আয়রন", "ড্রাই ওয়াশ", "কম্বল ও পর্দা", "ডিটারজেন্ট"),
            subCategoriesEn = listOf("Ironing", "Wash & Iron", "Dry Clean", "Blankets", "Detergents"),
            customFields = listOf(FIELD_FABRIC),
        ),
        BusinessCategoryTemplate(
            key = "auto_parts",
            nameBn = "অটো পার্টস",
            nameEn = "Auto Parts",
            iconKey = "auto_parts",
            defaultUnitsBn = listOf("পিস", "সেট", "লিটার", "জোড়া", "বক্স", "বোতল"),
            defaultUnitsEn = listOf("piece", "set", "litre", "pair", "box", "bottle"),
            subCategoriesBn = listOf("ইঞ্জিন অয়েল ও লুব", "বাইক পার্টস", "গাড়ির পার্টস", "টায়ার ও টিউব", "ব্যাটারি ও লাইট", "ব্রেক ও ফিল্টার", "হেলমেট ও এক্সেসরিজ"),
            subCategoriesEn = listOf("Engine Oil", "Bike Parts", "Car Parts", "Tyres", "Batteries", "Brakes & Filters", "Helmets"),
            customFields = listOf(FIELD_PART_NO, FIELD_COMPATIBILITY, FIELD_BRAND, FIELD_MODEL, FIELD_CONDITION, FIELD_WARRANTY, FIELD_RACK_NO),
        ),
        BusinessCategoryTemplate(
            key = "workshop",
            nameBn = "ওয়ার্কশপ",
            nameEn = "Workshop",
            iconKey = "workshop",
            defaultUnitsBn = listOf("পিস", "ফুট", "কেজি", "কাজ", "সেট"),
            defaultUnitsEn = listOf("piece", "ft", "kg", "job", "set"),
            subCategoriesBn = listOf("গ্রিল ও গেট", "ওয়েল্ডিং", "মেরামত কাজ", "লোহা ও স্টিল", "রড ও শিট"),
            subCategoriesEn = listOf("Grills & Gates", "Welding", "Repairs", "Steel", "Rods & Sheets"),
            customFields = listOf(FIELD_SIZE, FIELD_DIAMETER, FIELD_MATERIAL, FIELD_WEIGHT, FIELD_COLOR),
        ),
        BusinessCategoryTemplate(
            key = "mobile_banking",
            nameBn = "মোবাইল ব্যাংকিং ও রিচার্জ",
            nameEn = "Mobile Banking & Recharge",
            iconKey = "banking",
            defaultUnitsBn = listOf("টাকা", "পিস", "সার্ভিস"),
            defaultUnitsEn = listOf("BDT", "piece", "service"),
            subCategoriesBn = listOf("বিকাশ", "নগদ", "রকেট", "ফ্লেক্সিলোড", "সিম ও ইউটিলিটি বিল"),
            subCategoriesEn = listOf("bKash", "Nagad", "Rocket", "Recharge", "Bills & SIM"),
            customFields = listOf(FIELD_OPERATOR, FIELD_PACK_SIZE, FIELD_MRP),
        ),
        BusinessCategoryTemplate(
            key = "jewellery",
            nameBn = "জুয়েলারি",
            nameEn = "Jewellery",
            iconKey = "jewellery",
            defaultUnitsBn = listOf("পিস", "ভরি", "গ্রাম", "জোড়া", "সেট", "আনা"),
            defaultUnitsEn = listOf("piece", "vori", "gram", "pair", "set", "ana"),
            subCategoriesBn = listOf("সোনার গয়না", "রুপার গয়না", "ডায়মন্ড", "নাকফুল ও কানের দুল", "চুড়ি ও চেইন", "গিফট বক্স", "রিপেয়ারিং"),
            subCategoriesEn = listOf("Gold", "Silver", "Diamond", "Earrings", "Bangles & Chains", "Gift Boxes", "Repair"),
            customFields = listOf(FIELD_KARAT, FIELD_WEIGHT, FIELD_SIZE, FIELD_MATERIAL, FIELD_BRAND, FIELD_MODEL),
        ),
        BusinessCategoryTemplate(
            key = "crockery",
            nameBn = "ক্রোকারিজ",
            nameEn = "Crockery",
            iconKey = "crockery",
            defaultUnitsBn = listOf("পিস", "সেট", "ডজন", "বক্স", "জোড়া"),
            defaultUnitsEn = listOf("piece", "set", "dozen", "box", "pair"),
            subCategoriesBn = listOf("ডিনার সেট", "হাঁড়ি-পাতিল", "গ্লাস ও মগ", "ব্লেন্ডার ও কুকার", "থার্মোফ্লাস্ক ও বোতল", "প্লাস্টিক সামগ্রী"),
            subCategoriesEn = listOf("Dinner Sets", "Cookware", "Glassware", "Appliances", "Flasks & Bottles", "Plastic"),
            customFields = listOf(FIELD_BRAND, FIELD_MATERIAL, FIELD_SIZE, FIELD_COLOR, FIELD_WARRANTY, FIELD_MRP),
        ),
        BusinessCategoryTemplate(
            key = "decorator",
            nameBn = "ডেকোরেটর",
            nameEn = "Decorator",
            iconKey = "decorator",
            defaultUnitsBn = listOf("পিস", "সেট", "দিন", "ডেক", "ফুট"),
            defaultUnitsEn = listOf("piece", "set", "day", "pot", "ft"),
            subCategoriesBn = listOf("প্যান্ডেল ও ত্রিপল", "চেয়ার ও টেবিল", "লাইটিং", "সাউন্ড সিস্টেম", "বাসনকোসন"),
            subCategoriesEn = listOf("Pandal", "Chairs & Tables", "Lighting", "Sound", "Utensils"),
            customFields = listOf(FIELD_SIZE, FIELD_COLOR),
        ),
        BusinessCategoryTemplate(
            key = "printing",
            nameBn = "প্রিন্টিং",
            nameEn = "Printing",
            iconKey = "printing",
            defaultUnitsBn = listOf("পিস", "বক্স", "হাজার", "স্কয়ার ফুট", "রিম"),
            defaultUnitsEn = listOf("piece", "box", "thousand", "sq.ft", "ream"),
            subCategoriesBn = listOf("ভিজিটিং কার্ড", "ব্যানার ও ফেস্টুন", "বই ও ক্যাশমেমো", "বাইন্ডিং", "আইডি কার্ড"),
            subCategoriesEn = listOf("Cards", "Banners", "Memo Books", "Binding", "ID Cards"),
            customFields = listOf(FIELD_SIZE, FIELD_MATERIAL),
        ),
        BusinessCategoryTemplate(
            key = "other",
            nameBn = "অন্যান্য",
            nameEn = "Other",
            iconKey = "other",
            defaultUnitsBn = listOf("পিস", "কেজি", "লিটার", "বক্স", "প্যাকেট", "সেট", "ডজন"),
            defaultUnitsEn = listOf("piece", "kg", "litre", "box", "packet", "set", "dozen"),
            subCategoriesBn = listOf("সাধারণ পণ্য", "সার্ভিস", "স্পেশাল আইটেম"),
            subCategoriesEn = listOf("General", "Service", "Special"),
            customFields = listOf(FIELD_BRAND, FIELD_SIZE),
        ),
    )

    fun findByKey(key: String): BusinessCategoryTemplate {
        return categories.firstOrNull { it.key == key } ?: categories.last()
    }
}
