package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.PointOfSale
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.MedicineEntity
import com.example.data.repository.PricingCalculator
import com.example.ui.components.EmptyFormularyCard
import com.example.ui.components.KpiMetricTile
import com.example.ui.components.PriceMatrixGrid
import com.example.ui.theme.MonoPriceMedium
import com.example.ui.theme.MonoPriceSmall
import com.example.ui.theme.ProfitEmerald
import com.example.ui.theme.ProfitEmeraldContainer
import com.example.ui.viewmodel.PharmacyUiState

@Composable
fun OverviewScreen(
    uiState: PharmacyUiState,
    onAddMedicine: () -> Unit,
    onOpenDispense: () -> Unit,
    onOpenCalculator: () -> Unit,
    onOpenInventory: () -> Unit,
    onLoadSample: () -> Unit,
    onSelectMedicine: (Long) -> Unit,
    onRestockOneBox: (MedicineEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val currency = uiState.settings.currencySymbol

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(
                modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Hero Pharmacy Banner
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(152.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_pharmacy_banner),
                                contentDescription = stringResource(R.string.overview_banner_desc),
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                Color.Transparent,
                                                Color(0xCC063936)
                                            )
                                        )
                                    )
                            )
                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = uiState.settings.pharmacyName,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${uiState.medicines.size} active medicines · ${uiState.medicines.sumOf { it.stockTablets }} total tablets in stock",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.9f)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onAddMedicine,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("overview_add_medicine_button"),
                                shape = MaterialTheme.shapes.small
                            ) {
                                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Add SKU", maxLines = 1)
                            }
                            FilledTonalButton(
                                onClick = onOpenDispense,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("overview_dispense_button"),
                                shape = MaterialTheme.shapes.small
                            ) {
                                Icon(Icons.Outlined.PointOfSale, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Dispense", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = onOpenCalculator,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("overview_calculator_button"),
                                shape = MaterialTheme.shapes.small
                            ) {
                                Icon(Icons.Outlined.Calculate, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Calc", maxLines = 1)
                            }
                        }
                    }
                }

                // 2x2 KPI Bento Grid
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    KpiMetricTile(
                        title = stringResource(R.string.kpi_cost_value),
                        value = PricingCalculator.formatMoney(uiState.totalBuyingInventoryValue, currency),
                        subtitle = "At buying cost",
                        icon = Icons.Outlined.ShoppingBag,
                        accentColor = MaterialTheme.colorScheme.tertiary,
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        modifier = Modifier.weight(1f)
                    )
                    KpiMetricTile(
                        title = stringResource(R.string.kpi_retail_value),
                        value = PricingCalculator.formatMoney(uiState.totalSellingInventoryValue, currency),
                        subtitle = "At retail price",
                        icon = Icons.Outlined.Payments,
                        accentColor = MaterialTheme.colorScheme.primary,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    KpiMetricTile(
                        title = stringResource(R.string.kpi_potential_profit),
                        value = PricingCalculator.formatMoney(uiState.totalPotentialProfit, currency),
                        subtitle = "On-shelf margin",
                        icon = Icons.Outlined.TrendingUp,
                        accentColor = ProfitEmerald,
                        containerColor = ProfitEmeraldContainer,
                        modifier = Modifier.weight(1f)
                    )
                    KpiMetricTile(
                        title = stringResource(R.string.kpi_realized_profit),
                        value = PricingCalculator.formatMoney(uiState.totalRealizedProfit, currency),
                        subtitle = "${uiState.sales.size} sales logged",
                        icon = Icons.Outlined.Inventory2,
                        accentColor = MaterialTheme.colorScheme.secondary,
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        if (uiState.medicines.isEmpty()) {
            item {
                Column(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                    EmptyFormularyCard(
                        onAddMedicine = onAddMedicine,
                        onLoadSample = onLoadSample
                    )
                }
            }
        } else {
            // Low Stock Queue
            val lowStock = uiState.lowStockMedicines
            if (lowStock.isNotEmpty()) {
                item {
                    Column(
                        modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.WarningAmber,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Restock Queue (${lowStock.size})",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                            }
                            TextButton(onClick = onOpenInventory) {
                                Text("View All")
                            }
                        }

                        lowStock.take(3).forEach { med ->
                            Surface(
                                onClick = { onSelectMedicine(med.id) },
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = med.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${PricingCalculator.formatStockBreakdown(med.stockTablets, med.safeTabletsPerBox)} · Buy ${PricingCalculator.formatMoney(med.buyingBoxPrice, currency)}/box",
                                            style = MonoPriceSmall,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    FilledTonalButton(
                                        onClick = { onRestockOneBox(med) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Text("+1 Box")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Top Margin Formulary Snapshot
            item {
                Column(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Price Matrix Spotlight",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        TextButton(onClick = onOpenInventory) {
                            Text("Full Ledger")
                        }
                    }
                }
            }

            val topMedicines = uiState.medicines.sortedByDescending { it.boxMarginPercent }.take(4)
            items(topMedicines, key = { it.id }) { med ->
                Surface(
                    onClick = { onSelectMedicine(med.id) },
                    modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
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
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${med.safeTabletsPerBox} tablets/box · ${PricingCalculator.formatStockBreakdown(med.stockTablets, med.safeTabletsPerBox)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = med.category,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                        PriceMatrixGrid(medicine = med, currencySymbol = currency)
                    }
                }
            }
        }

        item { Spacer(Modifier.height(72.dp)) }
    }
}
