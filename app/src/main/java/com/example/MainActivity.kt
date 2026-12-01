package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.PointOfSale
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.local.PharmacyDatabase
import com.example.data.local.SettingsDataStore
import com.example.data.repository.PharmacyRepository
import com.example.ui.components.MedicineDetailScreen
import com.example.ui.components.MedicineEditorSheet
import com.example.ui.screens.DispenseScreen
import com.example.ui.screens.InventoryScreen
import com.example.ui.screens.OverviewScreen
import com.example.ui.screens.PricingToolsScreen
import com.example.ui.theme.MonoPriceSmall
import com.example.ui.theme.RxLedgerTheme
import com.example.ui.viewmodel.AppTab
import com.example.ui.viewmodel.PharmacyUiState
import com.example.ui.viewmodel.PharmacyViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            RxLedgerTheme {
                RxLedgerApp()
            }
        }
    }
}

private data class NavDestination(
    val tab: AppTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val DESTINATIONS = listOf(
    NavDestination(
        tab = AppTab.OVERVIEW,
        labelRes = R.string.nav_overview,
        selectedIcon = Icons.Filled.Dashboard,
        unselectedIcon = Icons.Outlined.Dashboard,
        testTag = "nav_tab_overview"
    ),
    NavDestination(
        tab = AppTab.INVENTORY,
        labelRes = R.string.nav_inventory,
        selectedIcon = Icons.Filled.Inventory2,
        unselectedIcon = Icons.Outlined.Inventory2,
        testTag = "nav_tab_inventory"
    ),
    NavDestination(
        tab = AppTab.DISPENSE,
        labelRes = R.string.nav_dispense,
        selectedIcon = Icons.Filled.PointOfSale,
        unselectedIcon = Icons.Outlined.PointOfSale,
        testTag = "nav_tab_dispense"
    ),
    NavDestination(
        tab = AppTab.PRICING,
        labelRes = R.string.nav_pricing,
        selectedIcon = Icons.Filled.Calculate,
        unselectedIcon = Icons.Outlined.Calculate,
        testTag = "nav_tab_pricing"
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RxLedgerApp() {
    val context = LocalContext.current
    val viewModel: PharmacyViewModel = viewModel(
        factory = remember(context) {
            val appCtx = context.applicationContext
            val db = PharmacyDatabase.getInstance(appCtx)
            val settings = SettingsDataStore(appCtx)
            PharmacyViewModel.Factory(PharmacyRepository(db.pharmacyDao(), settings))
        }
    )

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.snackbarMessage) {
        val message = uiState.snackbarMessage
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            viewModel.consumeMessage()
        }
    }

    val selectedMedicine = uiState.selectedMedicine
    if (selectedMedicine != null) {
        MedicineDetailScreen(
            medicine = selectedMedicine,
            currencySymbol = uiState.settings.currencySymbol,
            onBack = viewModel::closeMedicineDetail,
            onEdit = { viewModel.openEditMedicineEditor(selectedMedicine) },
            onDelete = { viewModel.deleteMedicine(selectedMedicine.id, selectedMedicine.name) },
            onAdjustStock = { delta, label -> viewModel.adjustStock(selectedMedicine.id, delta, label) },
            onDispense = { viewModel.addToCart(selectedMedicine, addBoxes = 0, addTablets = 1, navigateToDispense = true) }
        )
    } else {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavRail = maxWidth >= 600.dp

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                topBar = {
                    TopAppBar(
                        title = {
                            Text(
                                text = when (uiState.activeTab) {
                                    AppTab.OVERVIEW -> stringResource(R.string.overview_title)
                                    AppTab.INVENTORY -> "Medicine Inventory"
                                    AppTab.DISPENSE -> "Dispense & Sales"
                                    AppTab.PRICING -> "Pricing & Settings"
                                },
                                style = MaterialTheme.typography.titleLarge
                            )
                        },
                        actions = {
                            if (uiState.lowStockMedicines.isNotEmpty()) {
                                Surface(
                                    onClick = {
                                        viewModel.selectInventoryFilter(com.example.ui.viewmodel.InventoryFilter.LOW_STOCK)
                                        viewModel.selectTab(AppTab.INVENTORY)
                                    },
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    modifier = Modifier.padding(end = 6.dp)
                                ) {
                                    Text(
                                        text = "${uiState.lowStockMedicines.size} Low",
                                        style = MonoPriceSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                            Surface(
                                onClick = { viewModel.selectTab(AppTab.PRICING) },
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.padding(end = 12.dp)
                            ) {
                                Text(
                                    text = uiState.settings.currencySymbol,
                                    style = MonoPriceSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background
                        )
                    )
                },
                bottomBar = {
                    if (!useNavRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 2.dp
                        ) {
                            DESTINATIONS.forEach { dest ->
                                val selected = uiState.activeTab == dest.tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(dest.tab) },
                                    icon = {
                                        NavIconWithBadge(dest, selected, uiState)
                                    },
                                    label = { Text(stringResource(dest.labelRes), maxLines = 1) },
                                    modifier = Modifier.testTag(dest.testTag)
                                )
                            }
                        }
                    }
                },
                floatingActionButton = {
                    if (uiState.activeTab == AppTab.OVERVIEW || uiState.activeTab == AppTab.INVENTORY) {
                        ExtendedFloatingActionButton(
                            onClick = { viewModel.openNewMedicineEditor() },
                            icon = { Icon(Icons.Outlined.Add, contentDescription = stringResource(R.string.cd_add_medicine)) },
                            text = { Text(stringResource(R.string.action_add_medicine)) },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.testTag("fab_add_medicine")
                        )
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useNavRail) {
                        NavigationRail(
                            modifier = Modifier.fillMaxHeight(),
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            Spacer(Modifier.width(4.dp))
                            DESTINATIONS.forEach { dest ->
                                val selected = uiState.activeTab == dest.tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(dest.tab) },
                                    icon = { NavIconWithBadge(dest, selected, uiState) },
                                    label = { Text(stringResource(dest.labelRes)) },
                                    modifier = Modifier.testTag(dest.testTag)
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                        when (uiState.activeTab) {
                            AppTab.OVERVIEW -> OverviewScreen(
                                uiState = uiState,
                                onAddMedicine = { viewModel.openNewMedicineEditor() },
                                onOpenDispense = { viewModel.selectTab(AppTab.DISPENSE) },
                                onOpenCalculator = { viewModel.selectTab(AppTab.PRICING) },
                                onOpenInventory = { viewModel.selectTab(AppTab.INVENTORY) },
                                onLoadSample = viewModel::loadSampleFormulary,
                                onSelectMedicine = viewModel::openMedicineDetail,
                                onRestockOneBox = { med ->
                                    viewModel.adjustStock(med.id, med.safeTabletsPerBox, "+1 Box ${med.name}")
                                }
                            )
                            AppTab.INVENTORY -> InventoryScreen(
                                uiState = uiState,
                                onSearchChange = viewModel::updateSearchQuery,
                                onSelectCategory = viewModel::selectCategory,
                                onSelectFilter = viewModel::selectInventoryFilter,
                                onSelectSort = viewModel::selectInventorySort,
                                onSelectMedicine = viewModel::openMedicineDetail,
                                onRestockOneBox = { med ->
                                    viewModel.adjustStock(med.id, med.safeTabletsPerBox, "+1 Box ${med.name}")
                                },
                                onDispenseMedicine = { med ->
                                    viewModel.addToCart(med, addBoxes = 0, addTablets = 1, navigateToDispense = true)
                                },
                                onAddMedicine = { viewModel.openNewMedicineEditor() },
                                onLoadSample = viewModel::loadSampleFormulary
                            )
                            AppTab.DISPENSE -> DispenseScreen(
                                uiState = uiState,
                                onAddToCart = { med, boxes, tabs ->
                                    viewModel.addToCart(med, addBoxes = boxes, addTablets = tabs)
                                },
                                onUpdateCartQuantity = viewModel::updateCartQuantity,
                                onRemoveFromCart = viewModel::removeFromCart,
                                onClearCart = viewModel::clearCart,
                                onUpdateCustomerNote = viewModel::updateCustomerNote,
                                onCompleteSale = viewModel::completeSale
                            )
                            AppTab.PRICING -> PricingToolsScreen(
                                settings = uiState.settings,
                                onUpdateCurrency = viewModel::updateCurrency,
                                onUpdatePharmacyName = viewModel::updatePharmacyName,
                                onUpdateDefaultMarkup = viewModel::updateDefaultMarkup,
                                onSaveCalculatorToInventory = { draft ->
                                    viewModel.openNewMedicineEditor(draft)
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    val editorDraft = uiState.editorDraft
    if (editorDraft != null) {
        MedicineEditorSheet(
            initialDraft = editorDraft,
            currencySymbol = uiState.settings.currencySymbol,
            defaultMarkupPercent = uiState.settings.defaultMarkupPercent,
            onDismiss = viewModel::dismissEditor,
            onSave = viewModel::saveMedicine
        )
    }
}

@Composable
private fun NavIconWithBadge(
    dest: NavDestination,
    selected: Boolean,
    uiState: PharmacyUiState
) {
    val icon = if (selected) dest.selectedIcon else dest.unselectedIcon
    val badgeCount = when (dest.tab) {
        AppTab.DISPENSE -> uiState.cartLines.size
        AppTab.INVENTORY -> uiState.lowStockMedicines.size
        else -> 0
    }
    if (badgeCount > 0) {
        BadgedBox(
            badge = {
                Badge { Text(badgeCount.toString()) }
            }
        ) {
            Icon(imageVector = icon, contentDescription = stringResource(dest.labelRes))
        }
    } else {
        Icon(imageVector = icon, contentDescription = stringResource(dest.labelRes))
    }
}
