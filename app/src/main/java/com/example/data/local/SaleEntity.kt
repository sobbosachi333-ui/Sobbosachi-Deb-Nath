package com.example.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(tableName = "sales")
data class SaleRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val receiptNumber: String,
    val customerNote: String = "",
    val totalBuyingCost: Double,
    val totalSellingAmount: Double,
    val totalProfit: Double,
    val itemCountSummary: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "sale_line_items",
    foreignKeys = [
        ForeignKey(
            entity = SaleRecordEntity::class,
            parentColumns = ["id"],
            childColumns = ["saleId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("saleId")]
)
data class SaleLineItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val saleId: Long = 0L,
    val medicineId: Long,
    val medicineName: String,
    val boxesSold: Int,
    val tabletsSold: Int,
    val tabletsPerBoxSnapshot: Int,
    val buyingBoxPriceSnapshot: Double,
    val buyingTabletPriceSnapshot: Double,
    val sellingBoxPriceSnapshot: Double,
    val sellingTabletPriceSnapshot: Double,
    val lineBuyingTotal: Double,
    val lineSellingTotal: Double,
    val lineProfit: Double
)

data class SaleWithItems(
    @Embedded val sale: SaleRecordEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "saleId"
    )
    val items: List<SaleLineItemEntity>
)
