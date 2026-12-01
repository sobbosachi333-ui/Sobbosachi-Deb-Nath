package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.PharmacySettings
import com.example.data.repository.PricingCalculator
import com.example.ui.theme.MonoPriceLarge
import com.example.ui.theme.MonoPriceMedium
import com.example.ui.theme.MonoPriceSmall
import com.example.ui.theme.ProfitEmerald
import com.example.ui.theme.ProfitEmeraldContainer
import com.example.ui.viewmodel.MedicineDraft
import java.util.Locale

private val CURRENCY_OPTIONS = listOf("৳", "$", "₹", "€", "£", "₦", "₱", "AED")

@Composable
fun PricingToolsScreen(
    settings: PharmacySettings,
    onUpdateCurrency: (String) -> Unit,
    onUpdatePharmacyName: (String) -> Unit,
    onUpdateDefaultMarkup: (Double) -> Unit,
    onSaveCalculatorToInventory: (MedicineDraft) -> Unit,
    modifier: Modifier = Modifier
) {
    val currency = settings.currencySymbol

    var tabletsPerBoxText by remember { mutableStateOf("20") }
    var buyingBoxText by remember { mutableStateOf("160.00") }
    var markupPercentText by remember { mutableStateOf("25") }
    var sellingBoxText by remember { mutableStateOf("200.00") }
    var customLooseTablet by remember { mutableStateOf(false) }
    var sellingTabletText by remember { mutableStateOf("10.00") }

    var pharmacyNameInput by remember(settings.pharmacyName) { mutableStateOf(settings.pharmacyName) }

    fun safeTabs(): Int = (tabletsPerBoxText.toIntOrNull() ?: 1).coerceAtLeast(1)

    val buyingBox = buyingBoxText.toDoubleOrNull() ?: 0.0
    val buyingTab = PricingCalculator.perTabletFromBox(buyingBox, safeTabs())
    val sellingBox = sellingBoxText.toDoubleOrNull() ?: 0.0
    val sellingTab = if (customLooseTablet) {
        sellingTabletText.toDoubleOrNull() ?: PricingCalculator.perTabletFromBox(sellingBox, safeTabs())
    } else {
        PricingCalculator.perTabletFromBox(sellingBox, safeTabs())
    }

    val boxProfit = sellingBox - buyingBox
    val tabProfit = sellingTab - buyingTab
    val boxMargin = PricingCalculator.markupPercentFromPrices(buyingBox, sellingBox)
    val tabMargin = PricingCalculator.markupPercentFromPrices(buyingTab, sellingTab)

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Interactive Box & Per-Tablet Calculator Card
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Calculate,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column {
                            Text(
                                text = "Box & Per-Tablet Price Calculator",
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                text = "Simulate buying cost, markup, box price & loose tablet price",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = buyingBoxText,
                            onValueChange = { input ->
                                buyingBoxText = input
                                val bb = input.toDoubleOrNull() ?: 0.0
                                val m = markupPercentText.toDoubleOrNull() ?: 0.0
                                val sb = PricingCalculator.sellingFromBuyingAndMarkup(bb, m)
                                sellingBoxText = String.format(Locale.US, "%.2f", sb)
                                if (!customLooseTablet) {
                                    sellingTabletText = String.format(Locale.US, "%.3f", PricingCalculator.perTabletFromBox(sb, safeTabs()))
                                }
                            },
                            label = { Text("Buying / Box ($currency)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("calc_buying_box_input")
                        )
                        OutlinedTextField(
                            value = tabletsPerBoxText,
                            onValueChange = { input ->
                                val cleaned = input.filter { it.isDigit() }
                                tabletsPerBoxText = cleaned
                                val tabs = (cleaned.toIntOrNull() ?: 1).coerceAtLeast(1)
                                if (!customLooseTablet) {
                                    sellingTabletText = String.format(Locale.US, "%.3f", PricingCalculator.perTabletFromBox(sellingBox, tabs))
                                }
                            },
                            label = { Text("Tablets / Box") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("calc_tablets_per_box_input")
                        )
                    }

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(15, 20, 25, 35, 50).forEach { pct ->
                            SuggestionChip(
                                onClick = {
                                    markupPercentText = pct.toString()
                                    val sb = PricingCalculator.sellingFromBuyingAndMarkup(buyingBox, pct.toDouble())
                                    sellingBoxText = String.format(Locale.US, "%.2f", sb)
                                    if (!customLooseTablet) {
                                        sellingTabletText = String.format(Locale.US, "%.3f", PricingCalculator.perTabletFromBox(sb, safeTabs()))
                                    }
                                },
                                label = { Text("+$pct% Markup") }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = markupPercentText,
                            onValueChange = { input ->
                                markupPercentText = input
                                val m = input.toDoubleOrNull() ?: 0.0
                                val sb = PricingCalculator.sellingFromBuyingAndMarkup(buyingBox, m)
                                sellingBoxText = String.format(Locale.US, "%.2f", sb)
                                if (!customLooseTablet) {
                                    sellingTabletText = String.format(Locale.US, "%.3f", PricingCalculator.perTabletFromBox(sb, safeTabs()))
                                }
                            },
                            label = { Text("Target Markup (%)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = sellingBoxText,
                            onValueChange = { input ->
                                sellingBoxText = input
                                val sb = input.toDoubleOrNull() ?: 0.0
                                markupPercentText = String.format(Locale.US, "%.1f", PricingCalculator.markupPercentFromPrices(buyingBox, sb))
                                if (!customLooseTablet) {
                                    sellingTabletText = String.format(Locale.US, "%.3f", PricingCalculator.perTabletFromBox(sb, safeTabs()))
                                }
                            },
                            label = { Text("Selling / Box ($currency)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("calc_selling_box_input")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Custom Loose Tablet Selling Price",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Switch(
                            checked = customLooseTablet,
                            onCheckedChange = { checked ->
                                customLooseTablet = checked
                                if (!checked) {
                                    sellingTabletText = String.format(Locale.US, "%.3f", PricingCalculator.perTabletFromBox(sellingBox, safeTabs()))
                                }
                            }
                        )
                    }

                    if (customLooseTablet) {
                        OutlinedTextField(
                            value = sellingTabletText,
                            onValueChange = { sellingTabletText = it },
                            label = { Text("Custom Selling / Tablet ($currency)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    // Output Breakdown Grid
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CalcResultCell(
                                    label = "Buying / Box",
                                    value = PricingCalculator.formatMoney(buyingBox, currency),
                                    accent = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.weight(1f)
                                )
                                CalcResultCell(
                                    label = "Buying / Tablet",
                                    value = PricingCalculator.formatMoney(buyingTab, currency, allowSubCent = true),
                                    accent = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CalcResultCell(
                                    label = "Selling / Box",
                                    value = PricingCalculator.formatMoney(sellingBox, currency),
                                    accent = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.weight(1f)
                                )
                                CalcResultCell(
                                    label = "Selling / Tablet",
                                    value = PricingCalculator.formatMoney(sellingTab, currency, allowSubCent = true),
                                    accent = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "Profit / Box: ${PricingCalculator.formatMoney(boxProfit, currency)} (${String.format(Locale.US, "%+.1f%%", boxMargin)})",
                                        style = MonoPriceSmall,
                                        color = ProfitEmerald
                                    )
                                    Text(
                                        text = "Profit / Tab: ${PricingCalculator.formatMoney(tabProfit, currency, allowSubCent = true)} (${String.format(Locale.US, "%+.1f%%", tabMargin)})",
                                        style = MonoPriceSmall,
                                        color = ProfitEmerald
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = ProfitEmeraldContainer
                                ) {
                                    Text(
                                        text = String.format(Locale.US, "%+.1f%%", boxMargin),
                                        style = MonoPriceLarge,
                                        color = ProfitEmerald,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }

                    Button(
                        onClick = {
                            onSaveCalculatorToInventory(
                                MedicineDraft(
                                    tabletsPerBox = safeTabs().toString(),
                                    buyingBoxPrice = String.format(Locale.US, "%.2f", buyingBox),
                                    buyingTabletPrice = String.format(Locale.US, "%.3f", buyingTab),
                                    sellingBoxPrice = String.format(Locale.US, "%.2f", sellingBox),
                                    sellingTabletPrice = String.format(Locale.US, "%.3f", sellingTab)
                                )
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("calc_save_to_inventory_button")
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Create Medicine from Calculation")
                    }
                }
            }

            // Dispensary Settings Card
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Storefront,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Dispensary Preferences",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }

                    OutlinedTextField(
                        value = pharmacyNameInput,
                        onValueChange = {
                            pharmacyNameInput = it
                            if (it.isNotBlank()) onUpdatePharmacyName(it)
                        },
                        label = { Text("Pharmacy Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Currency Symbol",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CURRENCY_OPTIONS.forEach { symbol ->
                                FilterChip(
                                    selected = settings.currencySymbol == symbol,
                                    onClick = { onUpdateCurrency(symbol) },
                                    label = { Text(symbol, style = MonoPriceMedium) },
                                    modifier = Modifier.testTag("currency_chip_$symbol")
                                )
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Default Markup Preset (${settings.defaultMarkupPercent.toInt()}%)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(15.0, 20.0, 25.0, 30.0, 40.0).forEach { pct ->
                                FilterChip(
                                    selected = settings.defaultMarkupPercent == pct,
                                    onClick = { onUpdateDefaultMarkup(pct) },
                                    label = { Text("+${pct.toInt()}%") }
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(72.dp))
        }
    }
}

@Composable
private fun CalcResultCell(
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MonoPriceMedium.copy(fontWeight = FontWeight.Bold),
                color = accent
            )
        }
    }
}
