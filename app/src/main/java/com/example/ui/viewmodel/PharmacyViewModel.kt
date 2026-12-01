package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.MedicineEntity
import com.example.data.local.PharmacySettings
import com.example.data.local.SaleWithItems
import com.example.data.repository.CartLineCalculation
import com.example.data.repository.PharmacyRepository
import com.example.data.repository.PricingCalculator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppTab {
    OVERVIEW,
    INVENTORY,
    DISPENSE,
    PRICING
}

enum class InventoryFilter(val label: String) {
    ALL("All"),
    LOW_STOCK("Low Stock"),
    HIGH_MARGIN("Margin ≥ 25%")
}

enum class InventorySort(val label: String) {
    NAME_ASC("Name (A–Z)"),
    MARGIN_DESC("Highest Margin"),
    STOCK_ASC("Lowest Stock"),
    SELL_PRICE_DESC("Highest Box Price")
}

data class MedicineDraft(
    val id: Long = 0L,
    val name: String = "",
    val genericName: String = "",
    val category: String = "Antibiotic",
    val manufacturer: String = "",
    val batchNumber: String = "",
    val expiryDate: String = "",
    val tabletsPerBox: String = "20",
    val buyingBoxPrice: String = "",
    val buyingTabletPrice: String = "",
    val sellingBoxPrice: String = "",
    val sellingTabletPrice: String = "",
    val stockBoxes: String = "5",
    val stockLooseTablets: String = "0",
    val minStockBoxes: String = "2",
    val notes: String = ""
) {
    companion object {
        fun fromEntity(entity: MedicineEntity): MedicineDraft {
            return MedicineDraft(
                id = entity.id,
                name = entity.name,
                genericName = entity.genericName,
                category = entity.category,
                manufacturer = entity.manufacturer,
                batchNumber = entity.batchNumber,
                expiryDate = entity.expiryDate,
                tabletsPerBox = entity.safeTabletsPerBox.toString(),
                buyingBoxPrice = formatEditableNumber(entity.buyingBoxPrice),
                buyingTabletPrice = formatEditableNumber(entity.buyingTabletPrice, allowSubCent = true),
                sellingBoxPrice = formatEditableNumber(entity.sellingBoxPrice),
                sellingTabletPrice = formatEditableNumber(entity.sellingTabletPrice, allowSubCent = true),
                stockBoxes = entity.fullBoxes.toString(),
                stockLooseTablets = entity.looseTablets.toString(),
                minStockBoxes = entity.minStockBoxes.toString(),
                notes = entity.notes
            )
        }

        private fun formatEditableNumber(value: Double, allowSubCent: Boolean = false): String {
            if (value == 0.0) return "0.00"
            return if (allowSubCent && value < 1.0) {
                val three = kotlin.math.round(value * 1000.0) / 1000.0
                val two = kotlin.math.round(value * 100.0) / 100.0
                if (kotlin.math.abs(three - two) > 0.0001) {
                    String.format(java.util.Locale.US, "%.3f", three)
                } else {
                    String.format(java.util.Locale.US, "%.2f", two)
                }
            } else {
                String.format(java.util.Locale.US, "%.2f", value)
            }
        }
    }
}

data class PharmacyUiState(
    val activeTab: AppTab = AppTab.OVERVIEW,
    val medicines: List<MedicineEntity> = emptyList(),
    val filteredMedicines: List<MedicineEntity> = emptyList(),
    val categories: List<String> = emptyList(),
    val sales: List<SaleWithItems> = emptyList(),
    val settings: PharmacySettings = PharmacySettings(),
    val searchQuery: String = "",
    val selectedCategory: String? = null,
    val inventoryFilter: InventoryFilter = InventoryFilter.ALL,
    val inventorySort: InventorySort = InventorySort.NAME_ASC,
    val selectedMedicineId: Long? = null,
    val editorDraft: MedicineDraft? = null,
    val cartLines: List<CartLineCalculation> = emptyList(),
    val customerNote: String = "",
    val snackbarMessage: String? = null,
    val isLoaded: Boolean = false
) {
    val selectedMedicine: MedicineEntity?
        get() = selectedMedicineId?.let { id -> medicines.firstOrNull { it.id == id } }

    val totalBuyingInventoryValue: Double
        get() = medicines.sumOf { it.totalBuyingValue }

    val totalSellingInventoryValue: Double
        get() = medicines.sumOf { it.totalSellingValue }

    val totalPotentialProfit: Double
        get() = totalSellingInventoryValue - totalBuyingInventoryValue

    val lowStockMedicines: List<MedicineEntity>
        get() = medicines.filter { it.isLowStock }

    val totalSalesRevenue: Double
        get() = sales.sumOf { it.sale.totalSellingAmount }

    val totalSalesCost: Double
        get() = sales.sumOf { it.sale.totalBuyingCost }

    val totalRealizedProfit: Double
        get() = sales.sumOf { it.sale.totalProfit }

    val cartTotalBuying: Double
        get() = cartLines.sumOf { it.lineBuyingCost }

    val cartTotalSelling: Double
        get() = cartLines.sumOf { it.lineSellingTotal }

    val cartTotalProfit: Double
        get() = cartTotalSelling - cartTotalBuying
}

private data class LocalUiFilterState(
    val activeTab: AppTab = AppTab.OVERVIEW,
    val searchQuery: String = "",
    val selectedCategory: String? = null,
    val inventoryFilter: InventoryFilter = InventoryFilter.ALL,
    val inventorySort: InventorySort = InventorySort.NAME_ASC,
    val selectedMedicineId: Long? = null,
    val editorDraft: MedicineDraft? = null,
    val cartQuantities: Map<Long, Pair<Int, Int>> = emptyMap(),
    val customerNote: String = "",
    val snackbarMessage: String? = null
)

class PharmacyViewModel(
    private val repository: PharmacyRepository
) : ViewModel() {

    private val localState = MutableStateFlow(LocalUiFilterState())

    val uiState: StateFlow<PharmacyUiState> = combine(
        repository.medicinesFlow,
        repository.salesFlow,
        repository.settingsFlow,
        localState
    ) { medicines, sales, settings, local ->
        val query = local.searchQuery.trim().lowercase()
        val categories = medicines.map { it.category }.filter { it.isNotBlank() }.distinct().sorted()

        val filtered = medicines.filter { med ->
            val matchesQuery = query.isEmpty() ||
                med.name.lowercase().contains(query) ||
                med.genericName.lowercase().contains(query) ||
                med.batchNumber.lowercase().contains(query) ||
                med.manufacturer.lowercase().contains(query) ||
                med.category.lowercase().contains(query)
            val matchesCategory = local.selectedCategory == null || med.category == local.selectedCategory
            val matchesFilter = when (local.inventoryFilter) {
                InventoryFilter.ALL -> true
                InventoryFilter.LOW_STOCK -> med.isLowStock
                InventoryFilter.HIGH_MARGIN -> med.boxMarginPercent >= 25.0 || med.tabletMarginPercent >= 25.0
            }
            matchesQuery && matchesCategory && matchesFilter
        }.let { list ->
            when (local.inventorySort) {
                InventorySort.NAME_ASC -> list.sortedBy { it.name.lowercase() }
                InventorySort.MARGIN_DESC -> list.sortedByDescending { it.boxMarginPercent }
                InventorySort.STOCK_ASC -> list.sortedBy { it.stockTablets }
                InventorySort.SELL_PRICE_DESC -> list.sortedByDescending { it.sellingBoxPrice }
            }
        }

        val medicineMap = medicines.associateBy { it.id }
        val cartLines = local.cartQuantities.mapNotNull { (medId, qty) ->
            val med = medicineMap[medId] ?: return@mapNotNull null
            val (boxes, tablets) = qty
            if (boxes <= 0 && tablets <= 0) null else CartLineCalculation(med, boxes, tablets)
        }

        PharmacyUiState(
            activeTab = local.activeTab,
            medicines = medicines,
            filteredMedicines = filtered,
            categories = categories,
            sales = sales,
            settings = settings,
            searchQuery = local.searchQuery,
            selectedCategory = local.selectedCategory,
            inventoryFilter = local.inventoryFilter,
            inventorySort = local.inventorySort,
            selectedMedicineId = local.selectedMedicineId,
            editorDraft = local.editorDraft,
            cartLines = cartLines,
            customerNote = local.customerNote,
            snackbarMessage = local.snackbarMessage,
            isLoaded = true
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = PharmacyUiState()
    )

    fun selectTab(tab: AppTab) {
        localState.update { it.copy(activeTab = tab, selectedMedicineId = null) }
    }

    fun updateSearchQuery(query: String) {
        localState.update { it.copy(searchQuery = query) }
    }

    fun selectCategory(category: String?) {
        localState.update { it.copy(selectedCategory = if (it.selectedCategory == category) null else category) }
    }

    fun selectInventoryFilter(filter: InventoryFilter) {
        localState.update { it.copy(inventoryFilter = filter) }
    }

    fun selectInventorySort(sort: InventorySort) {
        localState.update { it.copy(inventorySort = sort) }
    }

    fun openMedicineDetail(id: Long) {
        localState.update { it.copy(selectedMedicineId = id) }
    }

    fun closeMedicineDetail() {
        localState.update { it.copy(selectedMedicineId = null) }
    }

    fun openNewMedicineEditor(prefill: MedicineDraft? = null) {
        localState.update { it.copy(editorDraft = prefill ?: MedicineDraft()) }
    }

    fun openEditMedicineEditor(medicine: MedicineEntity) {
        localState.update { it.copy(editorDraft = MedicineDraft.fromEntity(medicine)) }
    }

    fun dismissEditor() {
        localState.update { it.copy(editorDraft = null) }
    }

    fun saveMedicine(draft: MedicineDraft) {
        val tabletsPerBox = (draft.tabletsPerBox.toIntOrNull() ?: 1).coerceAtLeast(1)
        val buyingBox = draft.buyingBoxPrice.toDoubleOrNull() ?: 0.0
        val buyingTab = draft.buyingTabletPrice.toDoubleOrNull()
            ?: PricingCalculator.perTabletFromBox(buyingBox, tabletsPerBox)
        val sellingBox = draft.sellingBoxPrice.toDoubleOrNull() ?: 0.0
        val sellingTab = draft.sellingTabletPrice.toDoubleOrNull()
            ?: PricingCalculator.perTabletFromBox(sellingBox, tabletsPerBox)
        val stockBoxes = (draft.stockBoxes.toIntOrNull() ?: 0).coerceAtLeast(0)
        val stockLoose = (draft.stockLooseTablets.toIntOrNull() ?: 0).coerceAtLeast(0)
        val totalStockTablets = (stockBoxes * tabletsPerBox) + stockLoose
        val minBoxes = (draft.minStockBoxes.toIntOrNull() ?: 2).coerceAtLeast(0)

        val entity = MedicineEntity(
            id = draft.id,
            name = draft.name,
            genericName = draft.genericName,
            category = draft.category,
            manufacturer = draft.manufacturer,
            batchNumber = draft.batchNumber,
            expiryDate = draft.expiryDate,
            tabletsPerBox = tabletsPerBox,
            buyingBoxPrice = buyingBox,
            buyingTabletPrice = buyingTab,
            sellingBoxPrice = sellingBox,
            sellingTabletPrice = sellingTab,
            stockTablets = totalStockTablets,
            minStockBoxes = minBoxes,
            notes = draft.notes
        )

        viewModelScope.launch {
            repository.saveMedicine(entity)
                .onSuccess {
                    localState.update {
                        it.copy(
                            editorDraft = null,
                            snackbarMessage = if (draft.id == 0L) "Added ${entity.name}" else "Updated ${entity.name}"
                        )
                    }
                }
                .onFailure { err ->
                    localState.update { it.copy(snackbarMessage = err.message ?: "Unable to save medicine") }
                }
        }
    }

    fun deleteMedicine(id: Long, name: String) {
        viewModelScope.launch {
            repository.deleteMedicine(id)
                .onSuccess {
                    localState.update { state ->
                        val updatedCart = state.cartQuantities - id
                        state.copy(
                            selectedMedicineId = if (state.selectedMedicineId == id) null else state.selectedMedicineId,
                            cartQuantities = updatedCart,
                            snackbarMessage = "Removed $name"
                        )
                    }
                }
                .onFailure { err ->
                    localState.update { it.copy(snackbarMessage = err.message ?: "Delete failed") }
                }
        }
    }

    fun adjustStock(id: Long, deltaTablets: Int, label: String) {
        viewModelScope.launch {
            repository.adjustStock(id, deltaTablets)
                .onSuccess {
                    localState.update { it.copy(snackbarMessage = "Stock updated ($label)") }
                }
        }
    }

    fun addToCart(medicine: MedicineEntity, addBoxes: Int = 0, addTablets: Int = 1, navigateToDispense: Boolean = false) {
        if (medicine.stockTablets <= 0) {
            localState.update { it.copy(snackbarMessage = "${medicine.name} is out of stock") }
            return
        }
        localState.update { state ->
            val current = state.cartQuantities[medicine.id] ?: (0 to 0)
            var nextBoxes = (current.first + addBoxes).coerceAtLeast(0)
            var nextTablets = (current.second + addTablets).coerceAtLeast(0)
            val needed = (nextBoxes * medicine.safeTabletsPerBox) + nextTablets
            if (needed > medicine.stockTablets) {
                // Clamp to available stock
                if (addBoxes > 0 && current.first * medicine.safeTabletsPerBox + current.second + addBoxes * medicine.safeTabletsPerBox > medicine.stockTablets) {
                    nextBoxes = current.first
                }
                val rem = (medicine.stockTablets - nextBoxes * medicine.safeTabletsPerBox).coerceAtLeast(0)
                nextTablets = nextTablets.coerceAtMost(rem)
                return@update state.copy(
                    cartQuantities = state.cartQuantities + (medicine.id to (nextBoxes to nextTablets)),
                    activeTab = if (navigateToDispense) AppTab.DISPENSE else state.activeTab,
                    selectedMedicineId = if (navigateToDispense) null else state.selectedMedicineId,
                    snackbarMessage = "Reached max available stock for ${medicine.name}"
                )
            }
            state.copy(
                cartQuantities = state.cartQuantities + (medicine.id to (nextBoxes to nextTablets)),
                activeTab = if (navigateToDispense) AppTab.DISPENSE else state.activeTab,
                selectedMedicineId = if (navigateToDispense) null else state.selectedMedicineId,
                snackbarMessage = "Added ${medicine.name} to dispense cart"
            )
        }
    }

    fun updateCartQuantity(medicine: MedicineEntity, boxes: Int, tablets: Int) {
        val safeBoxes = boxes.coerceAtLeast(0)
        val safeTablets = tablets.coerceAtLeast(0)
        val totalRequested = (safeBoxes * medicine.safeTabletsPerBox) + safeTablets
        if (totalRequested > medicine.stockTablets) {
            localState.update {
                it.copy(snackbarMessage = "Only ${medicine.stockTablets} tablets available for ${medicine.name}")
            }
            return
        }
        localState.update { state ->
            val updated = if (safeBoxes == 0 && safeTablets == 0) {
                state.cartQuantities - medicine.id
            } else {
                state.cartQuantities + (medicine.id to (safeBoxes to safeTablets))
            }
            state.copy(cartQuantities = updated)
        }
    }

    fun removeFromCart(medicineId: Long) {
        localState.update { it.copy(cartQuantities = it.cartQuantities - medicineId) }
    }

    fun clearCart() {
        localState.update { it.copy(cartQuantities = emptyMap(), customerNote = "") }
    }

    fun updateCustomerNote(note: String) {
        localState.update { it.copy(customerNote = note) }
    }

    fun completeSale() {
        val currentState = uiState.value
        val lines = currentState.cartLines
        if (lines.isEmpty()) return

        viewModelScope.launch {
            repository.completeSale(lines, currentState.customerNote)
                .onSuccess { receipt ->
                    localState.update {
                        it.copy(
                            cartQuantities = emptyMap(),
                            customerNote = "",
                            snackbarMessage = "Dispensed $receipt successfully"
                        )
                    }
                }
                .onFailure { err ->
                    localState.update { it.copy(snackbarMessage = err.message ?: "Sale failed") }
                }
        }
    }

    fun loadSampleFormulary() {
        viewModelScope.launch {
            repository.loadSampleFormulary()
                .onSuccess {
                    localState.update { it.copy(snackbarMessage = "Sample formulary loaded (5 medicines)") }
                }
        }
    }

    fun updateCurrency(symbol: String) {
        viewModelScope.launch { repository.updateCurrency(symbol) }
    }

    fun updatePharmacyName(name: String) {
        viewModelScope.launch { repository.updatePharmacyName(name) }
    }

    fun updateDefaultMarkup(markup: Double) {
        viewModelScope.launch { repository.updateDefaultMarkup(markup) }
    }

    fun consumeMessage() {
        localState.update { it.copy(snackbarMessage = null) }
    }

    class Factory(private val repository: PharmacyRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return PharmacyViewModel(repository) as T
        }
    }
}
