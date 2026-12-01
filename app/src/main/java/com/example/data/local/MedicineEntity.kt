package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlin.math.max

@Entity(tableName = "medicines")
data class MedicineEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val genericName: String = "",
    val category: String = "General",
    val manufacturer: String = "",
    val batchNumber: String = "",
    val expiryDate: String = "",
    val tabletsPerBox: Int = 10,
    val buyingBoxPrice: Double,
    val buyingTabletPrice: Double,
    val sellingBoxPrice: Double,
    val sellingTabletPrice: Double,
    val stockTablets: Int = 0,
    val minStockBoxes: Int = 2,
    val notes: String = "",
    val updatedAt: Long = System.currentTimeMillis()
) {
    val safeTabletsPerBox: Int
        get() = max(1, tabletsPerBox)

    val fullBoxes: Int
        get() = max(0, stockTablets) / safeTabletsPerBox

    val looseTablets: Int
        get() = max(0, stockTablets) % safeTabletsPerBox

    val boxProfit: Double
        get() = sellingBoxPrice - buyingBoxPrice

    val boxMarginPercent: Double
        get() = if (buyingBoxPrice > 0.0) ((sellingBoxPrice - buyingBoxPrice) / buyingBoxPrice) * 100.0 else 0.0

    val tabletProfit: Double
        get() = sellingTabletPrice - buyingTabletPrice

    val tabletMarginPercent: Double
        get() = if (buyingTabletPrice > 0.0) ((sellingTabletPrice - buyingTabletPrice) / buyingTabletPrice) * 100.0 else 0.0

    val totalBuyingValue: Double
        get() = max(0, stockTablets) * buyingTabletPrice

    val totalSellingValue: Double
        get() = max(0, stockTablets) * sellingTabletPrice

    val totalPotentialProfit: Double
        get() = totalSellingValue - totalBuyingValue

    val isLowStock: Boolean
        get() = stockTablets <= (minStockBoxes * safeTabletsPerBox)
}
