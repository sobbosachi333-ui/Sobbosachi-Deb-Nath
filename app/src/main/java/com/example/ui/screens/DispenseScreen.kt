package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.PointOfSale
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.MedicineEntity
import com.example.data.local.SaleWithItems
import com.example.data.repository.CartLineCalculation
import com.example.data.repository.PricingCalculator
import com.example.ui.theme.MonoPriceLarge
import com.example.ui.theme.MonoPriceMedium
import com.example.ui.theme.MonoPriceSmall
import com.example.ui.theme.ProfitEmerald
import com.example.ui.theme.ProfitEmeraldContainer
import com.example.ui.viewmodel.PharmacyUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DispenseScreen(
    uiState: PharmacyUiState,
    onAddToCart: (MedicineEntity, Int, Int) -> Unit,
    onUpdateCartQuantity: (MedicineEntity, Int, Int) -> Unit,
    onRemoveFromCart: (Long) -> Unit,
    onClearCart: () -> Unit,
    onUpdateCustomerNote: (String) -> Unit,
    onCompleteSale: () -> Unit,
    modifier: Modifier = Modifier
) {
    var modeIndex by remember { mutableIntStateOf(0) } // 0 = New Bill, 1 = Sales Ledger
    val currency = uiState.settings.currencySymbol

    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            SegmentedButton(
                selected = modeIndex == 0,
                onClick = { modeIndex = 0 },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                modifier = Modifier.testTag("dispense_tab_pos")
            ) {
                Text("New Bill (${uiState.cartLines.size})")
            }
            SegmentedButton(
                selected = modeIndex == 1,
                onClick = { modeIndex = 1 },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                modifier = Modifier.testTag("dispense_tab_history")
            ) {
                Text("Sales Ledger (${uiState.sales.size})")
            }
        }

        if (modeIndex == 0) {
            PosBillingContent(
                uiState = uiState,
                currency = currency,
                onAddToCart = onAddToCart,
                onUpdateCartQuantity = onUpdateCartQuantity,
                onRemoveFromCart = onRemoveFromCart,
                onClearCart = onClearCart,
                onUpdateCustomerNote = onUpdateCustomerNote,
                onCompleteSale = onCompleteSale
            )
        } else {
            SalesLedgerContent(
                sales = uiState.sales,
                totalRevenue = uiState.totalSalesRevenue,
                totalCost = uiState.totalSalesCost,
                totalProfit = uiState.totalRealizedProfit,
                currency = currency
            )
        }
    }
}

@Composable
private fun PosBillingContent(
    uiState: PharmacyUiState,
    currency: String,
    onAddToCart: (MedicineEntity, Int, Int) -> Unit,
    onUpdateCartQuantity: (MedicineEntity, Int, Int) -> Unit,
    onRemoveFromCart: (Long) -> Unit,
    onClearCart: () -> Unit,
    onUpdateCustomerNote: (String) -> Unit,
    onCompleteSale: () -> Unit
) {
    val inStockMedicines = uiState.medicines.filter { it.stockTablets > 0 }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Quick Pick Strip
        item {
            Column(
                modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Quick Add from Stock",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (inStockMedicines.isEmpty()) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Text(
                            text = "No medicines in stock. Add inventory first to dispense boxes or tablets.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.fillMaxWidth().padding(16.dp)
                        )
                    }
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(inStockMedicines, key = { it.id }) { med ->
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.width(210.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = med.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${PricingCalculator.formatMoney(med.sellingBoxPrice, currency)}/box · ${PricingCalculator.formatMoney(med.sellingTabletPrice, currency, allowSubCent = true)}/tab",
                                        style = MonoPriceSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = PricingCalculator.formatStockBreakdown(med.stockTablets, med.safeTabletsPerBox),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        OutlinedButton(
                                            onClick = { onAddToCart(med, 1, 0) },
                                            enabled = med.stockTablets >= med.safeTabletsPerBox,
                                            contentPadding = PaddingValues(horizontal = 8.dp),
                                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                                        ) {
                                            Text("+Box", maxLines = 1)
                                        }
                                        FilledTonalButton(
                                            onClick = { onAddToCart(med, 0, 1) },
                                            contentPadding = PaddingValues(horizontal = 8.dp),
                                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                                        ) {
                                            Text("+Tab", maxLines = 1)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Cart Items
        if (uiState.cartLines.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PointOfSale,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = "Dispense bill is empty",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Tap +Box or +Tab above to bill by full boxes, loose tablets, or both.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            item {
                Row(
                    modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Active Bill Items",
                        style = MaterialTheme.typography.titleMedium
                    )
                    TextButton(onClick = onClearCart) {
                        Text(stringResource(R.string.action_clear_cart))
                    }
                }
            }

            items(uiState.cartLines, key = { it.medicine.id }) { line ->
                CartLineCard(
                    line = line,
                    currency = currency,
                    onUpdateQuantity = { boxes, tabs ->
                        onUpdateCartQuantity(line.medicine, boxes, tabs)
                    },
                    onRemove = { onRemoveFromCart(line.medicine.id) },
                    modifier = Modifier.widthIn(max = 720.dp)
                )
            }

            // Bill Summary & Checkout
            item {
                Surface(
                    modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = uiState.customerNote,
                            onValueChange = onUpdateCustomerNote,
                            label = { Text("Patient / Prescription Note (Optional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Cost (Buying Total)", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.tertiary)
                            Text(
                                text = PricingCalculator.formatMoney(uiState.cartTotalBuying, currency),
                                style = MonoPriceMedium,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Net Profit", style = MaterialTheme.typography.bodyMedium, color = ProfitEmerald)
                            Text(
                                text = PricingCalculator.formatMoney(uiState.cartTotalProfit, currency),
                                style = MonoPriceMedium,
                                color = ProfitEmerald
                            )
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Customer Total", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = PricingCalculator.formatMoney(uiState.cartTotalSelling, currency),
                                style = MonoPriceLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Button(
                            onClick = onCompleteSale,
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("complete_sale_button")
                        ) {
                            Text(stringResource(R.string.action_complete_sale))
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(72.dp)) }
    }
}

@Composable
private fun CartLineCard(
    line: CartLineCalculation,
    currency: String,
    onUpdateQuantity: (Int, Int) -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    val med = line.medicine
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = med.name,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Stock: ${med.stockTablets} tabs (${med.safeTabletsPerBox}/box)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onRemove,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        Icons.Outlined.DeleteOutline,
                        contentDescription = stringResource(R.string.cd_remove_item),
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                UnitStepper(
                    label = "Boxes (${PricingCalculator.formatMoney(med.sellingBoxPrice, currency)})",
                    count = line.boxes,
                    onDecrement = { onUpdateQuantity((line.boxes - 1).coerceAtLeast(0), line.tablets) },
                    onIncrement = { onUpdateQuantity(line.boxes + 1, line.tablets) },
                    canIncrement = ((line.boxes + 1) * med.safeTabletsPerBox + line.tablets) <= med.stockTablets,
                    modifier = Modifier.weight(1f)
                )
                UnitStepper(
                    label = "Tablets (${PricingCalculator.formatMoney(med.sellingTabletPrice, currency, allowSubCent = true)})",
                    count = line.tablets,
                    onDecrement = { onUpdateQuantity(line.boxes, (line.tablets - 1).coerceAtLeast(0)) },
                    onIncrement = { onUpdateQuantity(line.boxes, line.tablets + 1) },
                    canIncrement = (line.boxes * med.safeTabletsPerBox + line.tablets + 1) <= med.stockTablets,
                    modifier = Modifier.weight(1f)
                )
            }

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Cost ${PricingCalculator.formatMoney(line.lineBuyingCost, currency)} · Profit ${PricingCalculator.formatMoney(line.lineProfit, currency)}",
                        style = MonoPriceSmall,
                        color = ProfitEmerald
                    )
                    Text(
                        text = PricingCalculator.formatMoney(line.lineSellingTotal, currency),
                        style = MonoPriceMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun UnitStepper(
    label: String,
    count: Int,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    canIncrement: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(
                    onClick = onDecrement,
                    enabled = count > 0,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Outlined.Remove, contentDescription = "Decrease")
                }
                Text(
                    text = count.toString(),
                    style = MonoPriceMedium.copy(fontWeight = FontWeight.Bold)
                )
                IconButton(
                    onClick = onIncrement,
                    enabled = canIncrement,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = "Increase")
                }
            }
        }
    }
}

@Composable
private fun SalesLedgerContent(
    sales: List<SaleWithItems>,
    totalRevenue: Double,
    totalCost: Double,
    totalProfit: Double,
    currency: String
) {
    val dateFormat = remember { SimpleDateFormat("MMM d, HH:mm", Locale.US) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    LedgerMetric("Revenue", PricingCalculator.formatMoney(totalRevenue, currency), MaterialTheme.colorScheme.primary)
                    LedgerMetric("Buying Cost", PricingCalculator.formatMoney(totalCost, currency), MaterialTheme.colorScheme.tertiary)
                    LedgerMetric("Net Profit", PricingCalculator.formatMoney(totalProfit, currency), ProfitEmerald)
                }
            }
        }

        if (sales.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ReceiptLong,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(36.dp)
                        )
                        Text("No sales recorded yet", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Completed box and tablet bills will appear here with exact buying cost and profit.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(sales, key = { it.sale.id }) { saleWithItems ->
                val sale = saleWithItems.sale
                Surface(
                    modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = sale.receiptNumber,
                                style = MonoPriceMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = dateFormat.format(Date(sale.timestamp)),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = sale.itemCountSummary,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (sale.customerNote.isNotBlank()) {
                            Text(
                                text = "Note: ${sale.customerNote}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Cost ${PricingCalculator.formatMoney(sale.totalBuyingCost, currency)} · Bill ${PricingCalculator.formatMoney(sale.totalSellingAmount, currency)}",
                                style = MonoPriceSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = ProfitEmeraldContainer
                            ) {
                                Text(
                                    text = "+${PricingCalculator.formatMoney(sale.totalProfit, currency)}",
                                    style = MonoPriceSmall.copy(fontWeight = FontWeight.Bold),
                                    color = ProfitEmerald,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(72.dp)) }
    }
}

@Composable
private fun LedgerMetric(label: String, value: String, color: androidx.compose.ui.graphics.Color) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MonoPriceMedium.copy(fontWeight = FontWeight.Bold),
            color = color
        )
    }
}
