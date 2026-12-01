package com.example.data.repository

import com.example.data.local.MedicineEntity
import com.example.data.local.PharmacyDao
import com.example.data.local.PharmacySettings
import com.example.data.local.SaleLineItemEntity
import com.example.data.local.SaleRecordEntity
import com.example.data.local.SaleWithItems
import com.example.data.local.SettingsDataStore
import kotlinx.coroutines.flow.Flow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.round

data class CartLineCalculation(
    val medicine: MedicineEntity,
    val boxes: Int,
    val tablets: Int
) {
    val totalTabletsToDeduct: Int
        get() = (boxes * medicine.safeTabletsPerBox) + tablets

    val lineBuyingCost: Double
        get() = (boxes * medicine.buyingBoxPrice) + (tablets * medicine.buyingTabletPrice)

    val lineSellingTotal: Double
        get() = (boxes * medicine.sellingBoxPrice) + (tablets * medicine.sellingTabletPrice)

    val lineProfit: Double
        get() = lineSellingTotal - lineBuyingCost
}

object PricingCalculator {
    fun roundCurrency(value: Double, decimals: Int = 2): Double {
        if (value.isNaN() || value.isInfinite()) return 0.0
        val factor = when (decimals) {
            3 -> 1000.0
            4 -> 10000.0
            else -> 100.0
        }
        return round(value * factor) / factor
    }

    fun perTabletFromBox(boxPrice: Double, tabletsPerBox: Int): Double {
        val safeCount = max(1, tabletsPerBox)
        return roundCurrency(boxPrice / safeCount, decimals = 4)
    }

    fun boxFromPerTablet(tabletPrice: Double, tabletsPerBox: Int): Double {
        val safeCount = max(1, tabletsPerBox)
        return roundCurrency(tabletPrice * safeCount, decimals = 2)
    }

    fun sellingFromBuyingAndMarkup(buyingPrice: Double, markupPercent: Double): Double {
        return roundCurrency(buyingPrice * (1.0 + (markupPercent / 100.0)), decimals = 2)
    }

    fun markupPercentFromPrices(buyingPrice: Double, sellingPrice: Double): Double {
        if (buyingPrice <= 0.0) return 0.0
        return roundCurrency(((sellingPrice - buyingPrice) / buyingPrice) * 100.0, decimals = 1)
    }

    fun formatMoney(amount: Double, currencySymbol: String, allowSubCent: Boolean = false): String {
        val safe = if (amount.isNaN() || amount.isInfinite()) 0.0 else amount
        val sign = if (safe < 0) "-" else ""
        val absVal = kotlin.math.abs(safe)
        if (allowSubCent && absVal > 0.0 && absVal < 1.0) {
            val threeDecimals = round(absVal * 1000.0) / 1000.0
            val twoDecimals = round(absVal * 100.0) / 100.0
            if (kotlin.math.abs(threeDecimals - twoDecimals) > 0.0001) {
                return String.format(Locale.US, "%s%s%.3f", sign, currencySymbol, threeDecimals)
            }
        }
        return String.format(Locale.US, "%s%s%.2f", sign, currencySymbol, absVal)
    }

    fun formatStockBreakdown(stockTablets: Int, tabletsPerBox: Int): String {
        val safeCount = max(1, tabletsPerBox)
        val boxes = max(0, stockTablets) / safeCount
        val tabs = max(0, stockTablets) % safeCount
        return when {
            boxes > 0 && tabs > 0 -> "$boxes box${if (boxes == 1) "" else "es"} + $tabs tab${if (tabs == 1) "" else "s"}"
            boxes > 0 -> "$boxes box${if (boxes == 1) "" else "es"} ($stockTablets tabs)"
            else -> "$tabs tab${if (tabs == 1) "" else "s"}"
        }
    }
}

class PharmacyRepository(
    private val dao: PharmacyDao,
    private val settingsDataStore: SettingsDataStore
) {
    val medicinesFlow: Flow<List<MedicineEntity>> = dao.observeAllMedicines()
    val salesFlow: Flow<List<SaleWithItems>> = dao.observeAllSales()
    val settingsFlow: Flow<PharmacySettings> = settingsDataStore.settingsFlow

    suspend fun saveMedicine(medicine: MedicineEntity): Result<Long> = runCatching {
        val normalized = medicine.copy(
            name = medicine.name.trim(),
            genericName = medicine.genericName.trim(),
            category = medicine.category.trim().ifEmpty { "General" },
            manufacturer = medicine.manufacturer.trim(),
            batchNumber = medicine.batchNumber.trim(),
            expiryDate = medicine.expiryDate.trim(),
            tabletsPerBox = max(1, medicine.tabletsPerBox),
            buyingBoxPrice = max(0.0, medicine.buyingBoxPrice),
            buyingTabletPrice = max(0.0, medicine.buyingTabletPrice),
            sellingBoxPrice = max(0.0, medicine.sellingBoxPrice),
            sellingTabletPrice = max(0.0, medicine.sellingTabletPrice),
            stockTablets = max(0, medicine.stockTablets),
            minStockBoxes = max(0, medicine.minStockBoxes),
            updatedAt = System.currentTimeMillis()
        )
        require(normalized.name.isNotBlank()) { "Medicine name is required" }
        dao.insertMedicine(normalized)
    }

    suspend fun deleteMedicine(id: Long): Result<Unit> = runCatching {
        dao.deleteMedicineById(id)
    }

    suspend fun adjustStock(id: Long, deltaTablets: Int): Result<Unit> = runCatching {
        dao.adjustStockTablets(id, deltaTablets, System.currentTimeMillis())
    }

    suspend fun completeSale(
        lines: List<CartLineCalculation>,
        customerNote: String
    ): Result<String> = runCatching {
        require(lines.isNotEmpty()) { "Add at least one medicine to dispense" }
        val totalBuying = lines.sumOf { it.lineBuyingCost }
        val totalSelling = lines.sumOf { it.lineSellingTotal }
        val totalProfit = totalSelling - totalBuying
        val receipt = "RX-" + SimpleDateFormat("yyMMdd-HHmmss", Locale.US).format(Date())
        val summary = lines.joinToString(", ") { line ->
            val parts = buildList {
                if (line.boxes > 0) add("${line.boxes} box${if (line.boxes == 1) "" else "es"}")
                if (line.tablets > 0) add("${line.tablets} tab${if (line.tablets == 1) "" else "s"}")
            }.joinToString(" + ")
            "${line.medicine.name} ($parts)"
        }

        val sale = SaleRecordEntity(
            receiptNumber = receipt,
            customerNote = customerNote.trim(),
            totalBuyingCost = PricingCalculator.roundCurrency(totalBuying),
            totalSellingAmount = PricingCalculator.roundCurrency(totalSelling),
            totalProfit = PricingCalculator.roundCurrency(totalProfit),
            itemCountSummary = summary
        )
        val lineEntities = lines.map { line ->
            SaleLineItemEntity(
                medicineId = line.medicine.id,
                medicineName = line.medicine.name,
                boxesSold = line.boxes,
                tabletsSold = line.tablets,
                tabletsPerBoxSnapshot = line.medicine.safeTabletsPerBox,
                buyingBoxPriceSnapshot = line.medicine.buyingBoxPrice,
                buyingTabletPriceSnapshot = line.medicine.buyingTabletPrice,
                sellingBoxPriceSnapshot = line.medicine.sellingBoxPrice,
                sellingTabletPriceSnapshot = line.medicine.sellingTabletPrice,
                lineBuyingTotal = PricingCalculator.roundCurrency(line.lineBuyingCost),
                lineSellingTotal = PricingCalculator.roundCurrency(line.lineSellingTotal),
                lineProfit = PricingCalculator.roundCurrency(line.lineProfit)
            )
        }
        val deductions = lines.associate { it.medicine.id to it.totalTabletsToDeduct }
        dao.completeSaleTransaction(sale, lineEntities, deductions)
        receipt
    }

    suspend fun updateCurrency(symbol: String) = settingsDataStore.updateCurrency(symbol)
    suspend fun updatePharmacyName(name: String) = settingsDataStore.updatePharmacyName(name)
    suspend fun updateDefaultMarkup(markup: Double) = settingsDataStore.updateDefaultMarkup(markup)

    suspend fun loadSampleFormulary(): Result<Unit> = runCatching {
        val now = System.currentTimeMillis()
        val samples = listOf(
            MedicineEntity(
                name = "Napa 500mg",
                genericName = "Paracetamol",
                category = "Analgesic",
                manufacturer = "Beximco Pharma",
                batchNumber = "NAP-2611",
                expiryDate = "2028-10",
                tabletsPerBox = 100,
                buyingBoxPrice = 96.00,
                buyingTabletPrice = 0.96,
                sellingBoxPrice = 120.00,
                sellingTabletPrice = 1.20,
                stockTablets = 450, // 4 boxes + 50 tabs
                minStockBoxes = 2,
                notes = "Fever & mild pain relief.",
                updatedAt = now
            ),
            MedicineEntity(
                name = "Seclo 20mg",
                genericName = "Omeprazole",
                category = "Gastrointestinal",
                manufacturer = "Square Pharma",
                batchNumber = "SEC-2605",
                expiryDate = "2028-02",
                tabletsPerBox = 30,
                buyingBoxPrice = 144.00,
                buyingTabletPrice = 4.80,
                sellingBoxPrice = 180.00,
                sellingTabletPrice = 6.00,
                stockTablets = 56, // 1 box + 26 tabs (low stock)
                minStockBoxes = 2,
                notes = "Take before breakfast.",
                updatedAt = now
            ),
            MedicineEntity(
                name = "Moxacil 500mg",
                genericName = "Amoxicillin Trihydrate",
                category = "Antibiotic",
                manufacturer = "Square Pharma",
                batchNumber = "MOX-2609",
                expiryDate = "2028-04",
                tabletsPerBox = 20,
                buyingBoxPrice = 112.00,
                buyingTabletPrice = 5.60,
                sellingBoxPrice = 140.00,
                sellingTabletPrice = 7.00,
                stockTablets = 172, // 8 boxes + 12 tabs
                minStockBoxes = 3,
                notes = "Complete full antibiotic course.",
                updatedAt = now
            ),
            MedicineEntity(
                name = "Alatrol 10mg",
                genericName = "Cetirizine Hydrochloride",
                category = "Antihistamine",
                manufacturer = "Square Pharma",
                batchNumber = "ALA-2607",
                expiryDate = "2029-01",
                tabletsPerBox = 30,
                buyingBoxPrice = 72.00,
                buyingTabletPrice = 2.40,
                sellingBoxPrice = 90.00,
                sellingTabletPrice = 3.00,
                stockTablets = 210, // 7 boxes
                minStockBoxes = 2,
                notes = "Allergy & cold symptom relief.",
                updatedAt = now
            ),
            MedicineEntity(
                name = "Sergel 20mg",
                genericName = "Esomeprazole",
                category = "Gastrointestinal",
                manufacturer = "Healthcare Pharma",
                batchNumber = "SRG-2603",
                expiryDate = "2027-12",
                tabletsPerBox = 30,
                buyingBoxPrice = 168.00,
                buyingTabletPrice = 5.60,
                sellingBoxPrice = 210.00,
                sellingTabletPrice = 7.00,
                stockTablets = 45, // 1 box + 15 tabs (low stock)
                minStockBoxes = 2,
                notes = "Acidity & reflux management.",
                updatedAt = now
            )
        )
        dao.insertMedicines(samples)
    }
}
