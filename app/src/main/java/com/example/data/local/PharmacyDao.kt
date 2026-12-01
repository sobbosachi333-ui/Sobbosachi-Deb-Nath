package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface PharmacyDao {
    @Query("SELECT * FROM medicines ORDER BY name COLLATE NOCASE ASC")
    fun observeAllMedicines(): Flow<List<MedicineEntity>>

    @Query("SELECT * FROM medicines WHERE id = :id LIMIT 1")
    suspend fun getMedicineById(id: Long): MedicineEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMedicine(medicine: MedicineEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMedicines(medicines: List<MedicineEntity>)

    @Update
    suspend fun updateMedicine(medicine: MedicineEntity)

    @Query("DELETE FROM medicines WHERE id = :id")
    suspend fun deleteMedicineById(id: Long)

    @Query("UPDATE medicines SET stockTablets = MAX(0, stockTablets + :deltaTablets), updatedAt = :updatedAt WHERE id = :id")
    suspend fun adjustStockTablets(id: Long, deltaTablets: Int, updatedAt: Long)

    @Transaction
    @Query("SELECT * FROM sales ORDER BY timestamp DESC")
    fun observeAllSales(): Flow<List<SaleWithItems>>

    @Insert
    suspend fun insertSaleRecord(sale: SaleRecordEntity): Long

    @Insert
    suspend fun insertSaleLineItems(items: List<SaleLineItemEntity>)

    @Transaction
    suspend fun completeSaleTransaction(
        sale: SaleRecordEntity,
        items: List<SaleLineItemEntity>,
        stockDeductions: Map<Long, Int>
    ): Long {
        val now = System.currentTimeMillis()
        for ((medicineId, deductTablets) in stockDeductions) {
            val current = getMedicineById(medicineId)
                ?: throw IllegalStateException("Medicine #$medicineId not found")
            if (current.stockTablets < deductTablets) {
                throw IllegalStateException("Insufficient stock for ${current.name}")
            }
        }
        val saleId = insertSaleRecord(sale)
        val itemsWithSaleId = items.map { it.copy(saleId = saleId) }
        insertSaleLineItems(itemsWithSaleId)
        for ((medicineId, deductTablets) in stockDeductions) {
            adjustStockTablets(medicineId, -deductTablets, now)
        }
        return saleId
    }
}
