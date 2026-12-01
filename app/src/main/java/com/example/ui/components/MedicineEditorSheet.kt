package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.repository.PricingCalculator
import com.example.ui.theme.MonoPriceMedium
import com.example.ui.theme.MonoPriceSmall
import com.example.ui.theme.ProfitEmerald
import com.example.ui.theme.ProfitEmeraldContainer
import com.example.ui.viewmodel.MedicineDraft
import java.util.Locale

private val PHARMACY_CATEGORIES = listOf(
    "Antibiotic",
    "Analgesic",
    "Cardiovascular",
    "Antihistamine",
    "Gastrointestinal",
    "Vitamin",
    "Dermatology",
    "General"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MedicineEditorSheet(
    initialDraft: MedicineDraft,
    currencySymbol: String,
    defaultMarkupPercent: Double,
    onDismiss: () -> Unit,
    onSave: (MedicineDraft) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var name by remember(initialDraft) { mutableStateOf(initialDraft.name) }
    var genericName by remember(initialDraft) { mutableStateOf(initialDraft.genericName) }
    var category by remember(initialDraft) { mutableStateOf(initialDraft.category.ifBlank { "Antibiotic" }) }
    var manufacturer by remember(initialDraft) { mutableStateOf(initialDraft.manufacturer) }
    var batchNumber by remember(initialDraft) { mutableStateOf(initialDraft.batchNumber) }
    var expiryDate by remember(initialDraft) { mutableStateOf(initialDraft.expiryDate) }

    var tabletsPerBox by remember(initialDraft) { mutableStateOf(initialDraft.tabletsPerBox) }
    var buyingBoxPrice by remember(initialDraft) { mutableStateOf(initialDraft.buyingBoxPrice) }
    var buyingTabletPrice by remember(initialDraft) { mutableStateOf(initialDraft.buyingTabletPrice) }
    var sellingBoxPrice by remember(initialDraft) { mutableStateOf(initialDraft.sellingBoxPrice) }
    var sellingTabletPrice by remember(initialDraft) { mutableStateOf(initialDraft.sellingTabletPrice) }
    var syncTabletWithBox by remember(initialDraft) {
        val tabs = initialDraft.tabletsPerBox.toIntOrNull()?.coerceAtLeast(1) ?: 20
        val sellBox = initialDraft.sellingBoxPrice.toDoubleOrNull() ?: 0.0
        val sellTab = initialDraft.sellingTabletPrice.toDoubleOrNull() ?: 0.0
        val syncedTab = PricingCalculator.perTabletFromBox(sellBox, tabs)
        mutableStateOf(sellBox == 0.0 || kotlin.math.abs(sellTab - syncedTab) < 0.005)
    }

    var stockBoxes by remember(initialDraft) { mutableStateOf(initialDraft.stockBoxes) }
    var stockLooseTablets by remember(initialDraft) { mutableStateOf(initialDraft.stockLooseTablets) }
    var minStockBoxes by remember(initialDraft) { mutableStateOf(initialDraft.minStockBoxes) }
    var notes by remember(initialDraft) { mutableStateOf(initialDraft.notes) }
    var showValidationError by remember { mutableStateOf(false) }

    fun safeTabs(): Int = (tabletsPerBox.toIntOrNull() ?: 1).coerceAtLeast(1)

    fun fmtInput(v: Double, allowSubCent: Boolean = false): String {
        if (v <= 0.0) return "0.00"
        return if (allowSubCent && v < 1.0) {
            val three = kotlin.math.round(v * 1000.0) / 1000.0
            val two = kotlin.math.round(v * 100.0) / 100.0
            if (kotlin.math.abs(three - two) > 0.0001) String.format(Locale.US, "%.3f", three)
            else String.format(Locale.US, "%.2f", two)
        } else {
            String.format(Locale.US, "%.2f", v)
        }
    }

    val buyingBoxVal = buyingBoxPrice.toDoubleOrNull() ?: 0.0
    val buyingTabVal = buyingTabletPrice.toDoubleOrNull() ?: PricingCalculator.perTabletFromBox(buyingBoxVal, safeTabs())
    val sellingBoxVal = sellingBoxPrice.toDoubleOrNull() ?: 0.0
    val sellingTabVal = sellingTabletPrice.toDoubleOrNull() ?: PricingCalculator.perTabletFromBox(sellingBoxVal, safeTabs())

    val boxProfit = sellingBoxVal - buyingBoxVal
    val tabProfit = sellingTabVal - buyingTabVal
    val boxMargin = PricingCalculator.markupPercentFromPrices(buyingBoxVal, sellingBoxVal)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = if (initialDraft.id == 0L) "Add Pharmacy Medicine" else "Edit Medicine & Pricing",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it
                    showValidationError = false
                },
                label = { Text("Medicine Brand Name *") },
                placeholder = { Text("e.g., Amoxicillin 500mg") },
                isError = showValidationError && name.isBlank(),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("editor_name_input")
            )

            OutlinedTextField(
                value = genericName,
                onValueChange = { genericName = it },
                label = { Text("Generic / Active Ingredient") },
                placeholder = { Text("e.g., Amoxicillin Trihydrate") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("editor_generic_input")
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Therapeutic Category",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PHARMACY_CATEGORIES.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat) }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = manufacturer,
                    onValueChange = { manufacturer = it },
                    label = { Text("Manufacturer") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = batchNumber,
                    onValueChange = { batchNumber = it },
                    label = { Text("Batch #") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = expiryDate,
                    onValueChange = { expiryDate = it },
                    label = { Text("Expiry (YYYY-MM)") },
                    placeholder = { Text("2028-06") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = tabletsPerBox,
                    onValueChange = { input ->
                        val cleaned = input.filter { it.isDigit() }
                        tabletsPerBox = cleaned
                        val tabs = (cleaned.toIntOrNull() ?: 1).coerceAtLeast(1)
                        buyingBoxPrice.toDoubleOrNull()?.let { bb ->
                            buyingTabletPrice = fmtInput(PricingCalculator.perTabletFromBox(bb, tabs), allowSubCent = true)
                        }
                        if (syncTabletWithBox) {
                            sellingBoxPrice.toDoubleOrNull()?.let { sb ->
                                sellingTabletPrice = fmtInput(PricingCalculator.perTabletFromBox(sb, tabs), allowSubCent = true)
                            }
                        }
                    },
                    label = { Text(stringResource(R.string.label_tablets_per_box)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("editor_tablets_per_box_input")
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Buying Price Section (Box + Per Tablet)
            Text(
                text = "Buying Price (Wholesale Cost)",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.tertiary
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = buyingBoxPrice,
                    onValueChange = { input ->
                        buyingBoxPrice = input
                        input.toDoubleOrNull()?.let { bb ->
                            buyingTabletPrice = fmtInput(PricingCalculator.perTabletFromBox(bb, safeTabs()), allowSubCent = true)
                        }
                    },
                    label = { Text("Buying / Box ($currencySymbol)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("editor_buying_box_input")
                )
                OutlinedTextField(
                    value = buyingTabletPrice,
                    onValueChange = { input ->
                        buyingTabletPrice = input
                        input.toDoubleOrNull()?.let { bt ->
                            buyingBoxPrice = fmtInput(PricingCalculator.boxFromPerTablet(bt, safeTabs()))
                        }
                    },
                    label = { Text("Buying / Tab ($currencySymbol)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("editor_buying_tablet_input")
                )
            }

            // Quick Markup Helper Chips
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Quick Retail Markup from Buying Price",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val markups = listOf(15.0, 20.0, defaultMarkupPercent, 35.0, 50.0).distinct().sorted()
                    markups.forEach { pct ->
                        SuggestionChip(
                            onClick = {
                                val sb = PricingCalculator.sellingFromBuyingAndMarkup(buyingBoxVal, pct)
                                sellingBoxPrice = fmtInput(sb)
                                sellingTabletPrice = fmtInput(PricingCalculator.perTabletFromBox(sb, safeTabs()), allowSubCent = true)
                            },
                            label = { Text("+${pct.toInt()}%") }
                        )
                    }
                }
            }

            // Selling Price Section (Box + Per Tablet)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Selling Price (Retail)",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Sync Tab to Box",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.width(6.dp))
                    Switch(
                        checked = syncTabletWithBox,
                        onCheckedChange = { checked ->
                            syncTabletWithBox = checked
                            if (checked) {
                                sellingTabletPrice = fmtInput(PricingCalculator.perTabletFromBox(sellingBoxVal, safeTabs()), allowSubCent = true)
                            }
                        }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = sellingBoxPrice,
                    onValueChange = { input ->
                        sellingBoxPrice = input
                        if (syncTabletWithBox) {
                            input.toDoubleOrNull()?.let { sb ->
                                sellingTabletPrice = fmtInput(PricingCalculator.perTabletFromBox(sb, safeTabs()), allowSubCent = true)
                            }
                        }
                    },
                    label = { Text("Selling / Box ($currencySymbol)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("editor_selling_box_input")
                )
                OutlinedTextField(
                    value = sellingTabletPrice,
                    onValueChange = { input ->
                        sellingTabletPrice = input
                        if (syncTabletWithBox) {
                            input.toDoubleOrNull()?.let { st ->
                                sellingBoxPrice = fmtInput(PricingCalculator.boxFromPerTablet(st, safeTabs()))
                            }
                        }
                    },
                    label = { Text("Selling / Tab ($currencySymbol)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("editor_selling_tablet_input")
                )
            }

            // Live Profit Banner
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.small,
                color = if (boxProfit >= 0) ProfitEmeraldContainer else MaterialTheme.colorScheme.errorContainer,
                border = BorderStroke(
                    1.dp,
                    if (boxProfit >= 0) ProfitEmerald.copy(alpha = 0.25f) else MaterialTheme.colorScheme.error.copy(alpha = 0.25f)
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Unit Profit Summary",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (boxProfit >= 0) ProfitEmerald else MaterialTheme.colorScheme.error
                        )
                        Text(
                            text = "Box: ${PricingCalculator.formatMoney(boxProfit, currencySymbol)} · Tab: ${PricingCalculator.formatMoney(tabProfit, currencySymbol, allowSubCent = true)}",
                            style = MonoPriceSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = String.format(Locale.US, "%+.1f%%", boxMargin),
                        style = MonoPriceMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (boxProfit >= 0) ProfitEmerald else MaterialTheme.colorScheme.error
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Text(
                text = "Inventory Stock",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = stockBoxes,
                    onValueChange = { stockBoxes = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Full Boxes") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("editor_stock_boxes_input")
                )
                OutlinedTextField(
                    value = stockLooseTablets,
                    onValueChange = { stockLooseTablets = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Loose Tabs") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("editor_stock_tablets_input")
                )
                OutlinedTextField(
                    value = minStockBoxes,
                    onValueChange = { minStockBoxes = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Min Boxes") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Pharmacist Notes") },
                maxLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("editor_cancel_button")
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
                Button(
                    onClick = {
                        if (name.isBlank()) {
                            showValidationError = true
                            return@Button
                        }
                        onSave(
                            initialDraft.copy(
                                name = name,
                                genericName = genericName,
                                category = category,
                                manufacturer = manufacturer,
                                batchNumber = batchNumber,
                                expiryDate = expiryDate,
                                tabletsPerBox = tabletsPerBox.ifBlank { "1" },
                                buyingBoxPrice = buyingBoxPrice.ifBlank { "0" },
                                buyingTabletPrice = buyingTabletPrice.ifBlank {
                                    fmtInput(PricingCalculator.perTabletFromBox(buyingBoxVal, safeTabs()), allowSubCent = true)
                                },
                                sellingBoxPrice = sellingBoxPrice.ifBlank { "0" },
                                sellingTabletPrice = sellingTabletPrice.ifBlank {
                                    fmtInput(PricingCalculator.perTabletFromBox(sellingBoxVal, safeTabs()), allowSubCent = true)
                                },
                                stockBoxes = stockBoxes.ifBlank { "0" },
                                stockLooseTablets = stockLooseTablets.ifBlank { "0" },
                                minStockBoxes = minStockBoxes.ifBlank { "2" },
                                notes = notes
                            )
                        )
                    },
                    modifier = Modifier
                        .weight(1.4f)
                        .minimumInteractiveComponentSize()
                        .testTag("editor_save_button")
                ) {
                    Text(stringResource(R.string.action_save))
                }
            }
        }
    }
}
