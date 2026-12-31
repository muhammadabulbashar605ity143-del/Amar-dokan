package com.example.ui.print

import android.content.Context
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebView
import android.webkit.WebViewClient
import com.example.data.AppLang
import com.example.data.DailySummaryMetrics
import com.example.data.LedgerEntry
import com.example.data.MfsCustomer
import com.example.data.MfsEntry
import com.example.data.PurchaseEntry
import com.example.data.SalesMemo
import com.example.data.Shop
import com.example.data.formatDhakaDateOnly
import com.example.data.formatDhakaDateTime
import com.example.data.formatQty
import com.example.data.formatTaka
import com.example.ui.i18n.AppStrings

object HtmlPrintHelper {
    private fun escapeHtml(raw: String): String =
        raw.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&#39;")

    private fun shopMetaHtml(shop: Shop): String {
        val parts = buildList {
            if (!shop.shopAddress.isNullOrBlank()) add(escapeHtml(shop.shopAddress))
            if (!shop.shopPhone.isNullOrBlank()) add(escapeHtml(shop.shopPhone))
        }
        return if (parts.isEmpty()) "" else """<div class="meta">${parts.joinToString(" • ")}</div>"""
    }

    private fun baseCss(): String = """
        @font-face {
            font-family: 'HindSiliguriLocal';
            src: url('file:///android_res/font/hind_siliguri.ttf');
        }
        @page { margin: 14mm; }
        body {
            font-family: 'HindSiliguriLocal', 'Noto Sans Bengali', sans-serif;
            color: #1A1A1A;
            margin: 0;
            padding: 16px;
            font-size: 13px;
            line-height: 1.45;
        }
        .header {
            border-bottom: 3px solid #E20201;
            padding-bottom: 10px;
            margin-bottom: 14px;
            display: flex;
            justify-content: space-between;
            align-items: flex-end;
        }
        .shop-name { font-size: 22px; font-weight: bold; color: #E20201; margin: 0; }
        .doc-title { font-size: 15px; font-weight: bold; color: #1A1A1A; margin: 2px 0 0 0; }
        .meta { font-size: 12px; color: #555; }
        .meta-box {
            background: #FFF6F6;
            border: 1px solid #F2CCCC;
            border-radius: 6px;
            padding: 10px 12px;
            margin-bottom: 14px;
            display: flex;
            justify-content: space-between;
            flex-wrap: wrap;
            gap: 8px;
        }
        table {
            width: 100%;
            border-collapse: collapse;
            margin-top: 8px;
            margin-bottom: 14px;
        }
        th {
            background: #E20201;
            color: #FFFFFF;
            text-align: left;
            padding: 8px 6px;
            font-size: 12px;
        }
        td {
            border-bottom: 1px solid #E5E5E5;
            padding: 7px 6px;
            font-size: 12px;
            vertical-align: top;
        }
        tr:nth-child(even) td { background: #FAFAFA; }
        .num { text-align: right; white-space: nowrap; }
        .summary {
            margin-left: auto;
            width: 280px;
            border: 1px solid #E5E5E5;
            border-radius: 6px;
            overflow: hidden;
        }
        .summary-row {
            display: flex;
            justify-content: space-between;
            padding: 6px 10px;
            border-bottom: 1px solid #EFEFEF;
        }
        .summary-row:last-child { border-bottom: none; }
        .summary-total {
            background: #FFF0F0;
            color: #E20201;
            font-weight: bold;
            font-size: 14px;
        }
        .kpi-grid {
            display: flex;
            gap: 8px;
            margin-bottom: 14px;
        }
        .kpi-card {
            flex: 1;
            border: 1px solid #F0D0D0;
            background: #FFF8F8;
            border-radius: 6px;
            padding: 8px 10px;
        }
        .kpi-label { font-size: 11px; color: #555; }
        .kpi-value { font-size: 15px; font-weight: bold; color: #E20201; }
        .footer {
            margin-top: 24px;
            padding-top: 8px;
            border-top: 1px dashed #CCC;
            font-size: 11px;
            color: #666;
            text-align: center;
        }
    """.trimIndent()

    private fun launchPrint(context: Context, jobName: String, html: String) {
        val webView = WebView(context).apply {
            settings.javaScriptEnabled = false
            settings.allowFileAccess = true
        }
        webView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
                val adapter = webView.createPrintDocumentAdapter(jobName)
                printManager.print(
                    jobName,
                    adapter,
                    PrintAttributes.Builder()
                        .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                        .build()
                )
            }
        }
        webView.loadDataWithBaseURL("file:///android_res/", html, "text/html", "UTF-8", null)
    }

    fun printMemoReceipt(context: Context, shop: Shop, memo: SalesMemo, lang: AppLang) {
        val strings = AppStrings(lang)
        val bn = lang == AppLang.BN
        val rows = memo.items.mapIndexed { idx, item ->
            """
            <tr>
                <td>${idx + 1}</td>
                <td>${escapeHtml(item.name)}</td>
                <td class="num">${escapeHtml(formatQty(item.quantity, lang))} ${escapeHtml(item.unit)}</td>
                <td class="num">${escapeHtml(formatTaka(item.unitPricePaisa, lang, false))}</td>
                <td class="num">${escapeHtml(formatTaka(item.lineTotalPaisa, lang, false))}</td>
            </tr>
            """.trimIndent()
        }.joinToString("\n")

        val grandWithPrev = memo.totalPaisa + memo.previousDuePaisa
        val totalRemaining = (grandWithPrev - memo.paidPaisa).coerceAtLeast(0L)

        val html = """
            <!DOCTYPE html>
            <html><head><meta charset="UTF-8"><style>${baseCss()}</style></head>
            <body>
                <div class="header">
                    <div>
                        <p class="shop-name">${escapeHtml(shop.shopName)}</p>
                        ${shopMetaHtml(shop)}
                        <p class="doc-title">${if (bn) "বিক্রয় মেমো / ক্যাশ রসিদ" else "Sales Memo / Receipt"}</p>
                    </div>
                    <div class="meta">
                        <div><strong>#${escapeHtml(memo.memoNumber)}</strong></div>
                        <div>${escapeHtml(formatDhakaDateTime(memo.createdAt, lang))}</div>
                    </div>
                </div>
                <div class="meta-box">
                    <div>
                        <strong>${if (bn) "কাস্টমার:" else "Customer:"}</strong> ${escapeHtml(memo.customerName)}<br/>
                        ${if (!memo.customerPhone.isNullOrBlank()) "<strong>${if (bn) "ফোন:" else "Phone:"}</strong> ${escapeHtml(memo.customerPhone)}" else ""}
                    </div>
                    <div>
                        <strong>${if (bn) "ধরন:" else "Category:"}</strong> ${escapeHtml(shop.businessCategoryName)}
                    </div>
                </div>
                <table>
                    <thead>
                        <tr>
                            <th>#</th>
                            <th>${if (bn) "পণ্যের নাম" else "Product"}</th>
                            <th class="num">${if (bn) "পরিমাণ" else "Qty"}</th>
                            <th class="num">${if (bn) "দর" else "Rate"}</th>
                            <th class="num">${if (bn) "মোট" else "Total"}</th>
                        </tr>
                    </thead>
                    <tbody>$rows</tbody>
                </table>
                <div class="summary">
                    <div class="summary-row"><span>${strings.memoSubtotal}</span><span>${escapeHtml(formatTaka(memo.subtotalPaisa, lang, false))}</span></div>
                    ${if (memo.discountPaisa > 0L) "<div class=\"summary-row\"><span>${if (bn) "ছাড়" else "Discount"}</span><span>-${escapeHtml(formatTaka(memo.discountPaisa, lang, false))}</span></div>" else ""}
                    <div class="summary-row"><strong>${strings.memoNetTotal}</strong><strong>${escapeHtml(formatTaka(memo.totalPaisa, lang, false))}</strong></div>
                    ${if (memo.previousDuePaisa > 0L) "<div class=\"summary-row\"><span>${if (bn) "পূর্বের বাকি" else "Previous Due"}</span><span>${escapeHtml(formatTaka(memo.previousDuePaisa, lang, false))}</span></div>" else ""}
                    <div class="summary-row"><span>${if (bn) "জমা" else "Paid"}</span><span>${escapeHtml(formatTaka(memo.paidPaisa, lang, false))}</span></div>
                    <div class="summary-row summary-total"><span>${if (bn) "মোট বাকি" else "Total Due"}</span><span>${escapeHtml(formatTaka(totalRemaining, lang, false))}</span></div>
                </div>
                ${if (!memo.note.isNullOrBlank()) "<p class=\"meta\"><strong>${if (bn) "নোট:" else "Note:"}</strong> ${escapeHtml(memo.note)}</p>" else ""}
                <div class="footer">${if (bn) "আমাদের দোকান থেকে কেনাকাটার জন্য ধন্যবাদ • আমার দোকান" else "Thank you for shopping with us • Amar Dokan"}</div>
            </body></html>
        """.trimIndent()
        launchPrint(context, "Memo_${memo.memoNumber}", html)
    }

    fun printCustomerLedger(
        context: Context,
        shop: Shop,
        customer: MfsCustomer,
        entries: List<MfsEntry>,
        lang: AppLang,
    ) {
        val strings = AppStrings(lang)
        val bn = lang == AppLang.BN
        val chronological = entries.sortedBy { it.createdAt?.toDate()?.time ?: 0L }
        var runningBalance = 0L
        val rows = chronological.joinToString("\n") { e ->
            val deltaDue: Long
            val debit: Long
            val credit: Long
            if (e.entryType == "due_payment") {
                debit = 0L
                credit = e.amountPaisa
                deltaDue = -e.amountPaisa
            } else {
                debit = e.duePaisa
                credit = e.paidPaisa
                deltaDue = e.duePaisa
            }
            runningBalance = (runningBalance + deltaDue).coerceAtLeast(0L)
            val label = buildString {
                append(strings.mfsServiceLabel(e.service))
                append(" - ")
                append(strings.mfsEntryTypeLabel(e.entryType))
                if (!e.trxId.isNullOrBlank()) append(" (${e.trxId})")
                if (!e.note.isNullOrBlank()) append(" • ${e.note}")
            }
            """
            <tr>
                <td>${escapeHtml(formatDhakaDateOnly(e.createdAt, lang))}</td>
                <td>${escapeHtml(label)}</td>
                <td class="num">${if (debit > 0L) escapeHtml(formatTaka(debit, lang, false)) else "—"}</td>
                <td class="num">${if (credit > 0L) escapeHtml(formatTaka(credit, lang, false)) else "—"}</td>
                <td class="num"><strong>${escapeHtml(formatTaka(runningBalance, lang, false))}</strong></td>
            </tr>
            """.trimIndent()
        }

        val html = """
            <!DOCTYPE html>
            <html><head><meta charset="UTF-8"><style>${baseCss()}</style></head>
            <body>
                <div class="header">
                    <div>
                        <p class="shop-name">${escapeHtml(shop.shopName)}</p>
                        ${shopMetaHtml(shop)}
                        <p class="doc-title">${strings.ledgerTitle}</p>
                    </div>
                    <div class="meta">${escapeHtml(formatDhakaDateTime(null, lang))}</div>
                </div>
                <div class="meta-box">
                    <div>
                        <strong>${if (bn) "কাস্টমার:" else "Customer:"}</strong> ${escapeHtml(customer.name)}<br/>
                        <strong>${if (bn) "ফোন:" else "Phone:"}</strong> ${escapeHtml(customer.phone ?: "—")}
                    </div>
                    <div>
                        <strong>${strings.mfsKpiTotalDue}:</strong> <span style="color:#E20201;font-size:15px;">${escapeHtml(formatTaka(customer.totalDuePaisa, lang, false))}</span>
                    </div>
                </div>
                <table>
                    <thead>
                        <tr>
                            <th>${if (bn) "তারিখ" else "Date"}</th>
                            <th>${if (bn) "বিবরণ" else "Description"}</th>
                            <th class="num">${if (bn) "বাকি (+)" else "Due (+)"}</th>
                            <th class="num">${if (bn) "জমা (-)" else "Paid (-)"}</th>
                            <th class="num">${strings.runningBalanceLabel}</th>
                        </tr>
                    </thead>
                    <tbody>${rows.ifEmpty { "<tr><td colspan=\"5\" style=\"text-align:center;\">${escapeHtml(strings.noLedgerEntries)}</td></tr>" }}</tbody>
                </table>
                <div class="footer">${if (bn) "আমার দোকান — ডিজিটাল বাকি লেজার" else "Amar Dokan — Digital Due Ledger"}</div>
            </body></html>
        """.trimIndent()
        launchPrint(context, "Ledger_${customer.name.take(20)}", html)
    }

    fun printIncomeExpenseReport(
        context: Context,
        shop: Shop,
        entries: List<LedgerEntry>,
        summary: DailySummaryMetrics,
        lang: AppLang,
        titleOverride: String? = null,
    ) {
        val strings = AppStrings(lang)
        val bn = lang == AppLang.BN
        val docTitle = titleOverride ?: strings.folderIncomeExpenseTitle
        val rows = entries.joinToString("\n") { e ->
            val typeLabel = if (e.type == "income") strings.ieFilterIncome else strings.ieFilterExpense
            val sign = if (e.type == "income") "+" else "-"
            """
            <tr>
                <td>${escapeHtml(formatDhakaDateTime(e.createdAt, lang))}</td>
                <td>${escapeHtml(typeLabel)}</td>
                <td>${escapeHtml(e.head)}${if (!e.note.isNullOrBlank()) " • ${escapeHtml(e.note)}" else ""}</td>
                <td class="num"><strong>$sign${escapeHtml(formatTaka(e.amountPaisa, lang, false))}</strong></td>
            </tr>
            """.trimIndent()
        }

        val html = """
            <!DOCTYPE html>
            <html><head><meta charset="UTF-8"><style>${baseCss()}</style></head>
            <body>
                <div class="header">
                    <div>
                        <p class="shop-name">${escapeHtml(shop.shopName)}</p>
                        ${shopMetaHtml(shop)}
                        <p class="doc-title">${escapeHtml(docTitle)}</p>
                    </div>
                    <div class="meta">${escapeHtml(formatDhakaDateOnly(null, lang))}</div>
                </div>
                <div class="kpi-grid">
                    <div class="kpi-card"><div class="kpi-label">${strings.ieTodayIncome}</div><div class="kpi-value">${escapeHtml(formatTaka(summary.todayIncomePaisa, lang, false))}</div></div>
                    <div class="kpi-card"><div class="kpi-label">${strings.ieTodayExpense}</div><div class="kpi-value">${escapeHtml(formatTaka(summary.todayExpensePaisa, lang, false))}</div></div>
                    <div class="kpi-card"><div class="kpi-label">${strings.ieTodayProfit}</div><div class="kpi-value">${escapeHtml(formatTaka(summary.todayProfitPaisa, lang, false))}</div></div>
                </div>
                <table>
                    <thead>
                        <tr>
                            <th>${if (bn) "তারিখ ও সময়" else "Date & Time"}</th>
                            <th>${if (bn) "ধরন" else "Type"}</th>
                            <th>${if (bn) "খাত / নোট" else "Head / Note"}</th>
                            <th class="num">${if (bn) "পরিমাণ" else "Amount"}</th>
                        </tr>
                    </thead>
                    <tbody>${rows.ifEmpty { "<tr><td colspan=\"4\" style=\"text-align:center;\">${escapeHtml(strings.ieEmpty)}</td></tr>" }}</tbody>
                </table>
                <div class="footer">${if (bn) "আমার দোকান — আয়-ব্যয় রিপোর্ট" else "Amar Dokan — Income & Expense Report"}</div>
            </body></html>
        """.trimIndent()
        launchPrint(context, "IncomeExpense_${shop.shopName.take(15)}", html)
    }

    fun printSalesPurchaseReport(
        context: Context,
        shop: Shop,
        memos: List<SalesMemo>,
        purchases: List<PurchaseEntry>,
        salesTotalPaisa: Long,
        purchasesTotalPaisa: Long,
        profitPaisa: Long,
        lang: AppLang,
        titleOverride: String? = null,
        periodLabel: String? = null,
        salesLabel: String? = null,
        purchasesLabel: String? = null,
        profitLabel: String? = null,
        sectionOnly: String? = null, // null = both, "sales" = sales only, "purchases" = purchases only
    ) {
        val strings = AppStrings(lang)
        val bn = lang == AppLang.BN
        val docTitle = titleOverride ?: strings.folderSalesPurchasesTitle
        val metaDate = periodLabel ?: formatDhakaDateOnly(null, lang)
        val showSales = sectionOnly == null || sectionOnly == "sales"
        val showPurchases = sectionOnly == null || sectionOnly == "purchases"

        val salesRows = memos.take(120).joinToString("\n") { m ->
            """
            <tr>
                <td>${escapeHtml(m.memoNumber)}</td>
                <td>${escapeHtml(m.customerName)}</td>
                <td>${escapeHtml(formatDhakaDateOnly(m.createdAt, lang))}</td>
                <td class="num">${escapeHtml(formatTaka(m.totalPaisa, lang, false))}</td>
                <td class="num">${escapeHtml(formatTaka(m.duePaisa, lang, false))}</td>
            </tr>
            """.trimIndent()
        }
        val purchaseRows = purchases.take(120).joinToString("\n") { p ->
            """
            <tr>
                <td>${escapeHtml(p.productName)}</td>
                <td>${escapeHtml(formatDhakaDateOnly(p.createdAt, lang))}</td>
                <td class="num">${escapeHtml(formatQty(p.quantity, lang))} ${escapeHtml(p.unit)}</td>
                <td class="num">${escapeHtml(formatTaka(p.totalCostPaisa, lang, false))}</td>
                <td class="num">${escapeHtml(formatTaka(p.duePaisa, lang, false))}</td>
            </tr>
            """.trimIndent()
        }

        val kpiHtml = buildString {
            if (showSales) {
                append("""<div class="kpi-card"><div class="kpi-label">${escapeHtml(salesLabel ?: strings.spPeriodSales)}</div><div class="kpi-value">${escapeHtml(formatTaka(salesTotalPaisa, lang, false))}</div></div>""")
            }
            if (showPurchases) {
                append("""<div class="kpi-card"><div class="kpi-label">${escapeHtml(purchasesLabel ?: strings.spPeriodPurchases)}</div><div class="kpi-value">${escapeHtml(formatTaka(purchasesTotalPaisa, lang, false))}</div></div>""")
            }
            if (showSales) {
                append("""<div class="kpi-card"><div class="kpi-label">${escapeHtml(profitLabel ?: strings.spPeriodProfit)}</div><div class="kpi-value">${escapeHtml(formatTaka(profitPaisa, lang, false))}</div></div>""")
            }
            if (sectionOnly == "purchases") {
                val totalDue = purchases.sumOf { it.duePaisa }
                append("""<div class="kpi-card"><div class="kpi-label">${escapeHtml(strings.spSupplierDue)}</div><div class="kpi-value">${escapeHtml(formatTaka(totalDue, lang, false))}</div></div>""")
            }
        }

        val tablesHtml = buildString {
            if (showSales) {
                append("""
                    <h3>${strings.spSalesTab}</h3>
                    <table>
                        <thead><tr><th>#</th><th>${if (bn) "কাস্টমার" else "Customer"}</th><th>${if (bn) "তারিখ" else "Date"}</th><th class="num">${if (bn) "মোট" else "Total"}</th><th class="num">${if (bn) "বাকি" else "Due"}</th></tr></thead>
                        <tbody>${salesRows.ifEmpty { "<tr><td colspan=\"5\" style=\"text-align:center;\">—</td></tr>" }}</tbody>
                    </table>
                """.trimIndent())
            }
            if (showPurchases) {
                append("""
                    <h3>${strings.spPurchasesTab}</h3>
                    <table>
                        <thead><tr><th>${if (bn) "পণ্য" else "Product"}</th><th>${if (bn) "তারিখ" else "Date"}</th><th class="num">${if (bn) "পরিমাণ" else "Qty"}</th><th class="num">${if (bn) "মোট ক্রয়" else "Total"}</th><th class="num">${if (bn) "বাকি" else "Due"}</th></tr></thead>
                        <tbody>${purchaseRows.ifEmpty { "<tr><td colspan=\"5\" style=\"text-align:center;\">—</td></tr>" }}</tbody>
                    </table>
                """.trimIndent())
            }
        }

        val html = """
            <!DOCTYPE html>
            <html><head><meta charset="UTF-8"><style>${baseCss()}</style></head>
            <body>
                <div class="header">
                    <div>
                        <p class="shop-name">${escapeHtml(shop.shopName)}</p>
                        ${shopMetaHtml(shop)}
                        <p class="doc-title">${escapeHtml(docTitle)}</p>
                    </div>
                    <div class="meta">${escapeHtml(metaDate)}</div>
                </div>
                <div class="kpi-grid">$kpiHtml</div>
                $tablesHtml
                <div class="footer">${if (bn) "আমার দোকান — ক্রয়-বিক্রয় রিপোর্ট" else "Amar Dokan — Sales & Purchase Report"}</div>
            </body></html>
        """.trimIndent()
        launchPrint(context, "SalesPurchase_${shop.shopName.take(15)}", html)
    }
}
