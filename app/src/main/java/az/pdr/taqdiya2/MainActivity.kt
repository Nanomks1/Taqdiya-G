package az.pdr.taqdiya2

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Scale
import androidx.compose.material.icons.outlined.FactCheck
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Scale
import androidx.compose.material3.Badge
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import az.pdr.taqdiya2.data.local.AppDatabase
import az.pdr.taqdiya2.data.local.AppSettingsEntity
import az.pdr.taqdiya2.data.local.ShoppingItemEntity
import az.pdr.taqdiya2.data.repository.TaqdiyaRepository
import az.pdr.taqdiya2.ui.components.AllItemsPriceTrackerDialog
import az.pdr.taqdiya2.ui.components.AppSettingsSheet
import az.pdr.taqdiya2.ui.components.BackupRestoreDialog
import az.pdr.taqdiya2.ui.components.DictionaryDialog
import az.pdr.taqdiya2.ui.components.EditShoppingItemDialog
import az.pdr.taqdiya2.ui.components.GlobalTactileSnackbarHost
import az.pdr.taqdiya2.ui.components.ItemPriceHistorySheet
import az.pdr.taqdiya2.ui.components.PassingExpenseSheet
import az.pdr.taqdiya2.ui.components.PinLockScreen
import az.pdr.taqdiya2.ui.components.PocketBudgetDialog
import az.pdr.taqdiya2.ui.components.QuickAddPadSheet
import az.pdr.taqdiya2.ui.components.ShareDialogTab
import az.pdr.taqdiya2.ui.components.ShareListDialog
import az.pdr.taqdiya2.ui.components.ToolsMenuDialog
import az.pdr.taqdiya2.ui.components.TopPocketBar
import az.pdr.taqdiya2.ui.components.TrashBinDialog
import az.pdr.taqdiya2.ui.components.VendorManagerDialog
import az.pdr.taqdiya2.ui.components.settings.SettingsHubCallbacks
import az.pdr.taqdiya2.ui.components.settings.SettingsSection
import az.pdr.taqdiya2.ui.screens.AtVendorScreen
import az.pdr.taqdiya2.ui.screens.HomePrepScreen
import az.pdr.taqdiya2.ui.screens.PocketAuditScreen
import az.pdr.taqdiya2.ui.theme.LocalReduceMotion
import az.pdr.taqdiya2.ui.theme.TaqdiyaTheme
import az.pdr.taqdiya2.ui.viewmodel.HomePrepViewModel
import az.pdr.taqdiya2.quickcapture.QuickCaptureNotificationHelper
import az.pdr.taqdiya2.util.AppThemeCatalog
import az.pdr.taqdiya2.util.CurrencyFormatter
import android.content.Intent
import az.pdr.taqdiya2.widget.WidgetContracts
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val pendingWidgetNavigation = mutableStateOf<Pair<String, Long>?>(null)

    private fun handleIncomingWidgetIntent(intent: Intent?) {
        val dest = intent?.getStringExtra(WidgetContracts.EXTRA_WIDGET_DESTINATION) ?: return
        val vendorId = intent.getLongExtra(WidgetContracts.EXTRA_VENDOR_ID, -1L)
        pendingWidgetNavigation.value = dest to vendorId
        intent.removeExtra(WidgetContracts.EXTRA_WIDGET_DESTINATION)
        intent.removeExtra(WidgetContracts.EXTRA_VENDOR_ID)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingWidgetIntent(intent)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val bootPrefs = getSharedPreferences("taqdiya_boot_prefs", MODE_PRIVATE)
        val isSystemDark = (resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
            android.content.res.Configuration.UI_MODE_NIGHT_YES
        val defaultTheme = if (isSystemDark) "DARK" else "LIGHT"
        val cachedThemeMode = bootPrefs.getString("themeMode", defaultTheme) ?: defaultTheme
        val cachedUiScaleMode = bootPrefs.getString("uiScaleMode", "NORMAL") ?: "NORMAL"
        val cachedShowRial = bootPrefs.getBoolean("showRial", true)
        val cachedPrivacyMask = bootPrefs.getBoolean("privacyMaskAmounts", false)
        val cachedPrivacyPocketOnly = bootPrefs.getBoolean("privacyMaskPocketOnly", false)

        val rawCachedPalette = bootPrefs.getString("colorPalette", AppThemeCatalog.PALETTE_TERRACOTTA)
            ?: AppThemeCatalog.PALETTE_TERRACOTTA
        val cachedColorPalette = AppThemeCatalog.normalizePalette(rawCachedPalette)
        val rawCachedAnim = bootPrefs.getString("animationMode", "LIGHT") ?: "LIGHT"
        val cachedAnimationMode = if (rawCachedAnim == "OFF") "OFF" else "LIGHT"
        val rawCachedFontKey = bootPrefs.getString("fontFamilyKey", "IBM_PLEX") ?: "IBM_PLEX"
        val cachedFontFamilyKey = when (rawCachedFontKey) {
            "CAIRO", "TAJAWAL", "CUSTOM", "" -> "IBM_PLEX"
            else -> rawCachedFontKey
        }

        val cachedStartupTabMode = bootPrefs.getString("startupTabMode", "PREP") ?: "PREP"
        val cachedLastOpenedTabIndex = bootPrefs.getInt("lastOpenedTabIndex", 0).coerceIn(0, 2)
        val cachedHapticEnabled = bootPrefs.getBoolean("hapticFeedbackEnabled", true)

        val initialDark = when (cachedThemeMode) {
            "DARK" -> true
            "SYSTEM" -> isSystemDark
            else -> false
        }
        val initialScheme = az.pdr.taqdiya2.ui.theme.resolveColorScheme(cachedColorPalette, initialDark)
        window.decorView.setBackgroundColor(
            android.graphics.Color.argb(
                255,
                (initialScheme.background.red * 255).toInt(),
                (initialScheme.background.green * 255).toInt(),
                (initialScheme.background.blue * 255).toInt()
            )
        )

        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIncomingWidgetIntent(intent)

        val initialStartTab = when {
            pendingWidgetNavigation.value != null -> 0
            cachedStartupTabMode == "MARKET" -> 1
            cachedStartupTabMode == "REMEMBER_LAST" -> cachedLastOpenedTabIndex
            else -> 0
        }

        val initialSettings = AppSettingsEntity(
            id = 1,
            themeMode = cachedThemeMode,
            showRial = cachedShowRial,
            uiScaleMode = cachedUiScaleMode,
            privacyMaskAmounts = cachedPrivacyMask,
            privacyMaskPocketOnly = cachedPrivacyPocketOnly,
            colorPalette = cachedColorPalette,
            animationMode = cachedAnimationMode,
            fontFamilyKey = cachedFontFamilyKey,
            startupTabMode = cachedStartupTabMode,
            hapticFeedbackEnabled = cachedHapticEnabled
        )
        CurrencyFormatter.showRialState = cachedShowRial
        CurrencyFormatter.privacyMaskState = cachedPrivacyMask
        CurrencyFormatter.privacyMaskPocketOnlyState = cachedPrivacyPocketOnly

        val database = AppDatabase.getInstance(applicationContext)
        val repository = TaqdiyaRepository(
            dao = database.taqdiyaDao(),
            onAutoBackupSnapshot = { json ->
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    az.pdr.taqdiya2.util.BackupManager.saveAutoBackup(applicationContext, json)
                }
            }
        )

        setContent {
            val viewModel: HomePrepViewModel = viewModel(
                factory = HomePrepViewModel.Factory(repository, initialSettings)
            )
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            LaunchedEffect(uiState.isLoading, uiState.appSettings) {
                if (!uiState.isLoading) {
                    bootPrefs.edit()
                        .putString("themeMode", uiState.appSettings.themeMode)
                        .putString("uiScaleMode", uiState.appSettings.uiScaleMode)
                        .putBoolean("showRial", uiState.appSettings.showRial)
                        .putBoolean("privacyMaskAmounts", uiState.appSettings.privacyMaskAmounts)
                        .putBoolean("privacyMaskPocketOnly", uiState.appSettings.privacyMaskPocketOnly)
                        .putString("colorPalette", uiState.appSettings.colorPalette)
                        .putString("animationMode", uiState.appSettings.animationMode)
                        .putString("fontFamilyKey", uiState.appSettings.fontFamilyKey)
                        .putString("startupTabMode", uiState.appSettings.startupTabMode)
                        .putBoolean("hapticFeedbackEnabled", uiState.appSettings.hapticFeedbackEnabled)
                        .apply()
                }
            }

            val baseHaptic = LocalHapticFeedback.current
            val activeHaptic = remember(baseHaptic, uiState.appSettings.hapticFeedbackEnabled) {
                if (uiState.appSettings.hapticFeedbackEnabled) {
                    baseHaptic
                } else {
                    object : HapticFeedback {
                        override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) = Unit
                    }
                }
            }

            TaqdiyaTheme(
                themeMode = uiState.appSettings.themeMode,
                uiScaleMode = uiState.appSettings.uiScaleMode,
                colorPalette = uiState.appSettings.colorPalette,
                fontFamilyKey = uiState.appSettings.fontFamilyKey,
                animationMode = uiState.appSettings.animationMode
            ) {
                CompositionLocalProvider(LocalHapticFeedback provides activeHaptic) {
                    TaqdiyaApp(
                        viewModel = viewModel,
                        initialTab = initialStartTab,
                        onTabChanged = { tab ->
                            bootPrefs.edit().putInt("lastOpenedTabIndex", tab).apply()
                        },
                        pendingWidgetNavigation = pendingWidgetNavigation.value,
                        onConsumeWidgetNavigation = { pendingWidgetNavigation.value = null },
                        onExitApp = { finish() }
                    )
                }
            }
        }
    }
}

@Composable
fun TaqdiyaApp(
    viewModel: HomePrepViewModel,
    initialTab: Int = 0,
    onTabChanged: (Int) -> Unit = {},
    pendingWidgetNavigation: Pair<String, Long>? = null,
    onConsumeWidgetNavigation: () -> Unit = {},
    onExitApp: () -> Unit
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    var selectedTab by rememberSaveable { mutableIntStateOf(initialTab) }
    var showQuickAddPad by rememberSaveable { mutableStateOf(false) }
    var showPassingExpenseSheet by rememberSaveable { mutableStateOf(false) }
    var showToolsMenuDialog by rememberSaveable { mutableStateOf(false) }
    var showBudgetDialog by rememberSaveable { mutableStateOf(false) }
    var showDictionaryDialog by rememberSaveable { mutableStateOf(false) }
    var showPriceTrackerDialog by rememberSaveable { mutableStateOf(false) }
    var showVendorManagerDialog by rememberSaveable { mutableStateOf(false) }
    var showShareDialog by rememberSaveable { mutableStateOf(false) }
    var shareDialogStartsOnImport by rememberSaveable { mutableStateOf(false) }
    var showSettingsSheet by rememberSaveable { mutableStateOf(false) }
    var settingsInitialSection by rememberSaveable { mutableStateOf(SettingsSection.APPEARANCE) }
    var showTrashBinDialog by rememberSaveable { mutableStateOf(false) }
    var showBackupRestoreDialog by rememberSaveable { mutableStateOf(false) }
    var editingShoppingItem by remember { mutableStateOf<ShoppingItemEntity?>(null) }
    var priceHistoryTarget by remember { mutableStateOf<Triple<String, Long, Double>?>(null) }

    // Parent menu stack tracking so pressing Back or Close inside a nested tool/setting returns to its parent menu
    var returnMenuAfterSubDialog by rememberSaveable { mutableStateOf<String?>(null) }
    var didOpenSettingsFromTools by rememberSaveable { mutableStateOf(false) }

    fun closeSubDialogAndRestoreParent(closeAction: () -> Unit) {
        closeAction()
        when (returnMenuAfterSubDialog) {
            "SETTINGS" -> {
                returnMenuAfterSubDialog = null
                showSettingsSheet = true
            }
            "TOOLS" -> {
                returnMenuAfterSubDialog = null
                showToolsMenuDialog = true
            }
        }
    }

    fun closeSettingsAndRestoreParent() {
        showSettingsSheet = false
        if (didOpenSettingsFromTools) {
            didOpenSettingsFromTools = false
            showToolsMenuDialog = true
        }
    }

    var lastBackPressTime by remember { mutableLongStateOf(0L) }

    LaunchedEffect(selectedTab) {
        onTabChanged(selectedTab)
        if (selectedTab == 1) {
            viewModel.onEnterMarketTab()
        }
    }

    // Handle deep-link actions from any Home Screen Widget once loaded & unlocked
    LaunchedEffect(pendingWidgetNavigation, uiState.isLoading, uiState.isPinLocked) {
        val nav = pendingWidgetNavigation ?: return@LaunchedEffect
        if (uiState.isLoading || uiState.isPinLocked) return@LaunchedEffect
        val (dest, vendorId) = nav
        showToolsMenuDialog = false
        showSettingsSheet = false
        showBackupRestoreDialog = false
        showShareDialog = false
        showVendorManagerDialog = false
        showDictionaryDialog = false
        showPriceTrackerDialog = false
        showTrashBinDialog = false
        showQuickAddPad = false
        showPassingExpenseSheet = false
        showBudgetDialog = false
        editingShoppingItem = null
        priceHistoryTarget = null
        returnMenuAfterSubDialog = null
        didOpenSettingsFromTools = false

        when (dest) {
            WidgetContracts.DEST_QUICK_ADD -> {
                selectedTab = 0
                viewModel.clearLastTouchedItem()
                showQuickAddPad = true
            }
            WidgetContracts.DEST_PASSING_EXPENSE -> {
                showPassingExpenseSheet = true
            }
            WidgetContracts.DEST_POCKET_BUDGET -> {
                showBudgetDialog = true
            }
            WidgetContracts.DEST_AT_VENDOR -> {
                selectedTab = 1
                if (vendorId > 0L) {
                    viewModel.onSelectMarketVendor(vendorId)
                }
            }
            WidgetContracts.DEST_POCKET_AUDIT -> {
                selectedTab = 2
            }
            else -> {
                selectedTab = 0
            }
        }
        onConsumeWidgetNavigation()
    }

    // Keep all Home Screen AppWidgets synchronized with live pocket, missing items, vendors, dictionary, palette, and theme
    LaunchedEffect(
        uiState.remainingPocketDirhams,
        uiState.initialPocketDirhams,
        uiState.shoppingItems,
        uiState.vendors,
        uiState.dictionaryItems,
        uiState.passingExpenses,
        uiState.vendorPayments,
        uiState.appSettings.showRial,
        uiState.appSettings.privacyMaskAmounts,
        uiState.appSettings.privacyMaskPocketOnly,
        uiState.appSettings.themeMode,
        uiState.appSettings.colorPalette,
        uiState.appSettings.widgetBackgroundOpacity,
        uiState.appSettings.widgetSortMode
    ) {
        if (!uiState.isLoading) {
            WidgetContracts.requestAllWidgetsUpdate(context)
        }
    }

    LaunchedEffect(uiState.isLoading, uiState.appSettings.quickCaptureNotificationEnabled) {
        if (!uiState.isLoading) {
            QuickCaptureNotificationHelper.syncNotification(
                context = context,
                enabled = uiState.appSettings.quickCaptureNotificationEnabled
            )
        }
    }

    // Listen to Global Undo Events (Deletions & Critical Actions)
    LaunchedEffect(viewModel) {
        var activeSnackbarJob: Job? = null
        viewModel.undoEvents.collect { undoAction ->
            activeSnackbarJob?.cancel()
            snackbarHostState.currentSnackbarData?.dismiss()
            activeSnackbarJob = launch {
                val result = snackbarHostState.showSnackbar(
                    message = undoAction.message,
                    actionLabel = "تراجع الآن",
                    duration = SnackbarDuration.Long
                )
                if (result == SnackbarResult.ActionPerformed) {
                    viewModel.performUndo(undoAction)
                } else if (result == SnackbarResult.Dismissed) {
                    viewModel.dismissActiveUndo()
                }
            }
        }
    }

    // Listen to Status Messages (Confirmations & Undo Restore Notices)
    LaunchedEffect(viewModel) {
        viewModel.statusMessages.collect { message ->
            snackbarHostState.currentSnackbarData?.dismiss()
            launch {
                snackbarHostState.showSnackbar(
                    message = message,
                    duration = SnackbarDuration.Short
                )
            }
        }
    }

    // Double-Back to Exit & Hierarchical Sub-Menu Back Navigation
    BackHandler {
        when {
            uiState.isPinLocked -> onExitApp()
            priceHistoryTarget != null -> priceHistoryTarget = null
            editingShoppingItem != null -> editingShoppingItem = null
            showBackupRestoreDialog -> closeSubDialogAndRestoreParent { showBackupRestoreDialog = false }
            showTrashBinDialog -> closeSubDialogAndRestoreParent { showTrashBinDialog = false }
            showPassingExpenseSheet -> closeSubDialogAndRestoreParent { showPassingExpenseSheet = false }
            showPriceTrackerDialog -> closeSubDialogAndRestoreParent { showPriceTrackerDialog = false }
            showDictionaryDialog -> closeSubDialogAndRestoreParent { showDictionaryDialog = false }
            showVendorManagerDialog -> closeSubDialogAndRestoreParent { showVendorManagerDialog = false }
            showShareDialog -> closeSubDialogAndRestoreParent { showShareDialog = false }
            showSettingsSheet -> closeSettingsAndRestoreParent()
            showQuickAddPad -> showQuickAddPad = false
            showBudgetDialog -> showBudgetDialog = false
            showToolsMenuDialog -> showToolsMenuDialog = false
            selectedTab != 0 -> selectedTab = 0
            else -> {
                val now = System.currentTimeMillis()
                if (now - lastBackPressTime < 2000L) {
                    onExitApp()
                } else {
                    lastBackPressTime = now
                    coroutineScope.launch {
                        snackbarHostState.currentSnackbarData?.dismiss()
                        snackbarHostState.showSnackbar(
                            message = "اضغط رجوع مرة أخرى للخروج من التطبيق",
                            duration = SnackbarDuration.Short
                        )
                    }
                }
            }
        }
    }

    if (uiState.isPinLocked) {
        PinLockScreen(
            onTryUnlockPin = viewModel::unlockWithPin
        )
        return
    }

    val activeMissingItems = remember(uiState.shoppingItems) {
        uiState.shoppingItems.filter { !it.isDeleted && !it.isPurchased }
    }
    val activePurchasedItemsCount = remember(uiState.shoppingItems) {
        uiState.shoppingItems.count { !it.isDeleted && it.isPurchased }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopPocketBar(
                remainingPocketDirhams = uiState.remainingPocketDirhams,
                initialPocketDirhams = uiState.initialPocketDirhams,
                totalActualSpentDirhams = uiState.totalActualSpentDirhams,
                totalMissingItemsCount = activeMissingItems.size,
                purchasedItemsCount = activePurchasedItemsCount,
                privacyMaskAmounts = uiState.appSettings.privacyMaskAmounts,
                showRial = uiState.appSettings.showRial,
                onTogglePrivacyMask = viewModel::togglePrivacyMask,
                onOpenSettingsClick = {
                    settingsInitialSection = SettingsSection.APPEARANCE
                    didOpenSettingsFromTools = false
                    showSettingsSheet = true
                },
                onEditBudgetClick = { showBudgetDialog = true },
                onOpenToolsSheetClick = { showToolsMenuDialog = true },
                onShareListClick = {
                    shareDialogStartsOnImport = false
                    returnMenuAfterSubDialog = null
                    showShareDialog = true
                }
            )
        },
        snackbarHost = {
            GlobalTactileSnackbarHost(hostState = snackbarHostState)
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                shadowElevation = 6.dp
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                        thickness = 0.6.dp
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                            .height(56.dp)
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val navItems = listOf(
                            Triple(0, "التحضير", Pair(Icons.Filled.Home, Icons.Outlined.Home)),
                            Triple(1, "عند البائع", Pair(Icons.Filled.Scale, Icons.Outlined.Scale)),
                            Triple(2, "جرد الجيب", Pair(Icons.Filled.FactCheck, Icons.Outlined.FactCheck))
                        )
                        navItems.forEach { (index, label, icons) ->
                            val isSelected = selectedTab == index
                            val itemTag = when (index) {
                                0 -> "nav_tab_home_prep"
                                1 -> "nav_tab_at_vendor"
                                else -> "nav_tab_pocket_audit"
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { selectedTab = index }
                                    .testTag(itemTag),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Surface(
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.primaryContainer
                                        } else {
                                            androidx.compose.ui.graphics.Color.Transparent
                                        },
                                        shape = RoundedCornerShape(50),
                                        modifier = Modifier
                                            .widthIn(min = 48.dp)
                                            .height(26.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            val iconTint = if (isSelected) {
                                                MaterialTheme.colorScheme.onPrimaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            }
                                            if (index == 1 && activeMissingItems.isNotEmpty()) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 8.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = if (isSelected) icons.first else icons.second,
                                                        contentDescription = label,
                                                        tint = iconTint,
                                                        modifier = Modifier.size(19.dp)
                                                    )
                                                    Badge(
                                                        containerColor = MaterialTheme.colorScheme.secondary,
                                                        contentColor = MaterialTheme.colorScheme.onSecondary
                                                    ) {
                                                        Text(activeMissingItems.size.toString())
                                                    }
                                                }
                                            } else {
                                                Icon(
                                                    imageVector = if (isSelected) icons.first else icons.second,
                                                    contentDescription = label,
                                                    tint = iconTint,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        val reduceMotion = LocalReduceMotion.current
        val renderTabContent: @Composable (Int) -> Unit = { tabIndex ->
            when (tabIndex) {
                0 -> {
                    HomePrepScreen(
                        uiState = uiState,
                        onOpenQuickPadForVendor = { vendorId ->
                            viewModel.clearLastTouchedItem()
                            if (vendorId != null) {
                                viewModel.onVendorSelectedForInput(vendorId)
                            }
                            showQuickAddPad = true
                        },
                        onQuickAddDictionaryItem = viewModel::quickAddFromDictionary,
                        onSearchQueryChanged = viewModel::onSearchQueryChanged,
                        onFilterVendorChanged = viewModel::onFilterVendorChanged,
                        onEditItemClick = { editingShoppingItem = it },
                        onDeleteItemClick = viewModel::deleteShoppingItem,
                        onOpenDictionaryClick = {
                            returnMenuAfterSubDialog = null
                            showDictionaryDialog = true
                        },
                        onOpenPriceTrackerClick = {
                            returnMenuAfterSubDialog = null
                            showPriceTrackerDialog = true
                        },
                        onOpenVendorsClick = {
                            returnMenuAfterSubDialog = null
                            showVendorManagerDialog = true
                        },
                        onOpenWhatsAppImportClick = {
                            shareDialogStartsOnImport = true
                            returnMenuAfterSubDialog = null
                            showShareDialog = true
                        },
                        modifier = Modifier.padding(innerPadding)
                    )
                }

                1 -> {
                    AtVendorScreen(
                        uiState = uiState,
                        onSelectMarketVendor = viewModel::onSelectMarketVendor,
                        onToggleKeepScreenAwake = viewModel::toggleKeepScreenAwake,
                        onConfirmItemPurchase = viewModel::confirmItemPurchase,
                        onUnmarkItemPurchased = viewModel::unmarkItemPurchased,
                        onDeleteItemClick = viewModel::deleteShoppingItem,
                        onEditItemClick = { editingShoppingItem = it },
                        onConfirmVendorPayment = viewModel::confirmVendorPayment,
                        onResetVendorPaymentAndBasket = viewModel::resetVendorPaymentAndBasket,
                        onUpdateVendorPendingBalance = viewModel::updateVendorPendingBalance,
                        onOpenPassingExpenseClick = {
                            returnMenuAfterSubDialog = null
                            showPassingExpenseSheet = true
                        },
                        onOpenItemPriceHistory = { itemName, vendorId, fallbackDh ->
                            priceHistoryTarget = Triple(itemName, vendorId, fallbackDh)
                        },
                        onOpenQuickPadForVendor = { vendorId ->
                            viewModel.clearLastTouchedItem()
                            if (vendorId != null) {
                                viewModel.onVendorSelectedForInput(vendorId)
                            }
                            showQuickAddPad = true
                        },
                        onOpenMarketCalculatorSettings = {
                            settingsInitialSection = SettingsSection.MARKET_CALC
                            didOpenSettingsFromTools = false
                            returnMenuAfterSubDialog = null
                            showSettingsSheet = true
                        },
                        onMoveMarketVendorOrder = viewModel::moveVendorOrder,
                        onMoveShoppingItemToVendor = viewModel::moveShoppingItemToVendor,
                        onReturnToHomePrep = { selectedTab = 0 },
                        modifier = Modifier.padding(innerPadding)
                    )
                }

                2 -> {
                    PocketAuditScreen(
                        uiState = uiState,
                        onOpenPassingExpenseClick = {
                            returnMenuAfterSubDialog = null
                            showPassingExpenseSheet = true
                        },
                        onDeletePassingExpense = viewModel::deletePassingExpense,
                        onConfirmVendorPayment = viewModel::confirmVendorPayment,
                        onResetVendorPaymentAndBasket = viewModel::resetVendorPaymentAndBasket,
                        onUpdateVendorPendingBalance = viewModel::updateVendorPendingBalance,
                        onFinishAndArchiveRound = viewModel::finishAndArchiveCurrentRound,
                        onLoadArchivedRoundItems = viewModel::loadArchivedRoundItems,
                        onDeleteArchivedRound = viewModel::deleteArchivedRound,
                        onImportArchivedRound = viewModel::importFromArchivedRound,
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }

        if (reduceMotion) {
            renderTabContent(selectedTab)
        } else {
            androidx.compose.animation.Crossfade(
                targetState = selectedTab,
                animationSpec = androidx.compose.animation.core.tween(durationMillis = 140),
                label = "light_tab_crossfade"
            ) { targetTab ->
                renderTabContent(targetTab)
            }
        }
    }

    if (showQuickAddPad) {
        QuickAddPadSheet(
            vendors = uiState.vendors,
            dictionaryItems = uiState.dictionaryItems,
            shoppingItems = uiState.shoppingItems,
            selectedVendorId = uiState.selectedVendorIdForInput,
            lastTouchedItemId = uiState.lastTouchedItemId,
            itemNameInput = uiState.itemNameInput,
            itemNoteInput = uiState.itemNoteInput,
            autoMatchedVendorName = uiState.autoMatchedVendorName,
            activeUndo = uiState.activeUndo,
            onPerformUndo = { undoAction ->
                snackbarHostState.currentSnackbarData?.dismiss()
                viewModel.performUndo(undoAction)
            },
            onDismissUndo = {
                snackbarHostState.currentSnackbarData?.dismiss()
                viewModel.dismissActiveUndo()
            },
            onSelectVendor = viewModel::onVendorSelectedForInput,
            onToggleTile = viewModel::toggleQuickDictionaryTile,
            onApplyQuickNote = viewModel::applyQuickNoteToActiveItem,
            onClearTargetItem = viewModel::clearLastTouchedItem,
            onAddCustomUnit = viewModel::addCustomUnitForItem,
            onRemoveCustomUnit = viewModel::removeCustomUnitForItem,
            onItemNameChanged = viewModel::onItemNameChanged,
            onItemNoteChanged = viewModel::onItemNoteChanged,
            onSubmitCustomItem = viewModel::addItemFromInput,
            onDismiss = { showQuickAddPad = false }
        )
    }

    if (showPassingExpenseSheet) {
        PassingExpenseSheet(
            onAddExpense = viewModel::addPassingExpense,
            onDismiss = { closeSubDialogAndRestoreParent { showPassingExpenseSheet = false } }
        )
    }

    if (showToolsMenuDialog) {
        ToolsMenuDialog(
            totalTrashCount = uiState.totalTrashCount,
            trashRetentionDays = uiState.appSettings.trashRetentionDays,
            onDismiss = { showToolsMenuDialog = false },
            onOpenPriceTracker = {
                showToolsMenuDialog = false
                returnMenuAfterSubDialog = "TOOLS"
                showPriceTrackerDialog = true
            },
            onOpenMarketCalculatorSettings = {
                showToolsMenuDialog = false
                settingsInitialSection = SettingsSection.MARKET_CALC
                didOpenSettingsFromTools = true
                showSettingsSheet = true
            },
            onOpenPassingExpense = {
                showToolsMenuDialog = false
                returnMenuAfterSubDialog = "TOOLS"
                showPassingExpenseSheet = true
            },
            onOpenDictionary = {
                showToolsMenuDialog = false
                returnMenuAfterSubDialog = "TOOLS"
                showDictionaryDialog = true
            },
            onOpenVendors = {
                showToolsMenuDialog = false
                returnMenuAfterSubDialog = "TOOLS"
                showVendorManagerDialog = true
            },
            onOpenShare = {
                showToolsMenuDialog = false
                shareDialogStartsOnImport = false
                returnMenuAfterSubDialog = "TOOLS"
                showShareDialog = true
            },
            onOpenTrashBin = {
                showToolsMenuDialog = false
                returnMenuAfterSubDialog = "TOOLS"
                showTrashBinDialog = true
            },
            onOpenSettings = {
                showToolsMenuDialog = false
                settingsInitialSection = SettingsSection.APPEARANCE
                didOpenSettingsFromTools = true
                showSettingsSheet = true
            },
            onOpenBackupRestore = {
                showToolsMenuDialog = false
                returnMenuAfterSubDialog = "TOOLS"
                showBackupRestoreDialog = true
            }
        )
    }

    if (showBudgetDialog) {
        val budgetPresets = remember(uiState.appSettings.pocketBudgetPresetsCsv) {
            CurrencyFormatter.parseMoneyPresetsCsv(
                uiState.appSettings.pocketBudgetPresetsCsv,
                listOf(50.0, 100.0, 150.0, 200.0, 300.0, 500.0)
            )
        }
        PocketBudgetDialog(
            currentBudgetDirhams = uiState.initialPocketDirhams,
            presetsDirhams = budgetPresets,
            onDismiss = { showBudgetDialog = false },
            onSaveDirhams = viewModel::updateInitialPocket
        )
    }

    if (showPriceTrackerDialog) {
        AllItemsPriceTrackerDialog(
            dictionaryItems = uiState.dictionaryItems,
            priceHistory = uiState.priceHistory,
            thresholdPercent = uiState.appSettings.priceTrendThresholdPercent,
            useLastAsBaseline = uiState.appSettings.priceTrendUseLastAsBaseline,
            onSelectItemForHistory = { dictItem ->
                priceHistoryTarget = Triple(
                    dictItem.name,
                    dictItem.defaultVendorId,
                    dictItem.lastPriceDirhams
                )
            },
            onDismiss = { closeSubDialogAndRestoreParent { showPriceTrackerDialog = false } }
        )
    }

    if (showDictionaryDialog) {
        DictionaryDialog(
            dictionaryItems = uiState.dictionaryItems,
            vendors = uiState.vendors,
            activeUndo = uiState.activeUndo,
            onPerformUndo = { undoAction ->
                snackbarHostState.currentSnackbarData?.dismiss()
                viewModel.performUndo(undoAction)
            },
            onDismissUndo = {
                snackbarHostState.currentSnackbarData?.dismiss()
                viewModel.dismissActiveUndo()
            },
            onAddEntry = viewModel::addDictionaryEntry,
            onRenameEntry = viewModel::renameDictionaryEntry,
            onMergeEntries = viewModel::mergeDictionaryEntries,
            onDeleteEntry = viewModel::deleteDictionaryEntry,
            onDismiss = { closeSubDialogAndRestoreParent { showDictionaryDialog = false } }
        )
    }

    if (showVendorManagerDialog) {
        VendorManagerDialog(
            vendors = uiState.vendors,
            activeUndo = uiState.activeUndo,
            onPerformUndo = { undoAction ->
                snackbarHostState.currentSnackbarData?.dismiss()
                viewModel.performUndo(undoAction)
            },
            onDismissUndo = {
                snackbarHostState.currentSnackbarData?.dismiss()
                viewModel.dismissActiveUndo()
            },
            onAddVendor = viewModel::addVendor,
            onUpdateVendor = viewModel::updateVendor,
            onMoveVendor = viewModel::moveVendorOrder,
            onDeleteVendor = viewModel::deleteVendor,
            onDismiss = { closeSubDialogAndRestoreParent { showVendorManagerDialog = false } }
        )
    }

    if (showShareDialog) {
        ShareListDialog(
            vendors = uiState.vendors,
            shoppingItems = uiState.shoppingItems,
            dictionaryItems = uiState.dictionaryItems,
            priceHistory = uiState.priceHistory,
            appSettings = uiState.appSettings,
            initialTab = if (shareDialogStartsOnImport) ShareDialogTab.IMPORT else ShareDialogTab.EXPORT,
            onDismiss = { closeSubDialogAndRestoreParent { showShareDialog = false } },
            onMessageCopied = { msg ->
                coroutineScope.launch {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
                }
            },
            onImportCandidates = viewModel::importWhatsAppCandidates
        )
    }

    if (showSettingsSheet) {
        val settingsCallbacks = remember(viewModel) {
            SettingsHubCallbacks(
                onUpdateThemeMode = viewModel::updateThemeMode,
                onUpdateUiScaleMode = viewModel::updateUiScaleMode,
                onUpdateColorPalette = viewModel::updateColorPalette,
                onUpdateAnimationMode = viewModel::updateAnimationMode,
                onUpdateFontFamilyKey = viewModel::updateFontFamilyKey,
                onToggleHapticFeedbackEnabled = viewModel::toggleHapticFeedbackEnabled,
                onToggleAutoLinkMoneyToFixed = viewModel::toggleAutoLinkMoneyToFixed,
                onToggleAutoLinkCountToCount = viewModel::toggleAutoLinkCountToCount,
                onToggleAutoLinkWeightToWeight = viewModel::toggleAutoLinkWeightToWeight,
                onUpdateDefaultPricingTab = viewModel::updateDefaultPricingTab,
                onUpdateDefaultPricingCurrencyInRials = viewModel::updateDefaultPricingCurrencyInRials,
                onAddUnitToPricingTab = viewModel::addUnitToPricingTab,
                onRemoveUnitFromPricingTab = viewModel::removeUnitFromPricingTab,
                onResetPricingTabUnitsToDefaults = viewModel::resetPricingTabUnitsToDefaults,
                onToggleEnableQuickFixedBuyButton = viewModel::toggleEnableQuickFixedBuyButton,
                onToggleAutoKeepScreenAwakeInMarket = viewModel::toggleAutoKeepScreenAwakeInMarket,
                onToggleShowCleaningFeeOption = viewModel::toggleShowCleaningFeeOption,
                onToggleAutoSettleVendorPendingBalance = viewModel::toggleAutoSettleVendorPendingBalance,
                onToggleShowPriceTrendBadges = viewModel::toggleShowPriceTrendBadges,
                onUpdatePriceTrendThresholdPercent = viewModel::updatePriceTrendThresholdPercent,
                onUpdatePriceTrendUseLastAsBaseline = viewModel::updatePriceTrendUseLastAsBaseline,
                onAddMoneyPreset = viewModel::addMoneyPreset,
                onRemoveMoneyPreset = viewModel::removeMoneyPreset,
                onResetMoneyPresetsToDefault = viewModel::resetMoneyPresetsToDefault,
                onToggleShowRial = viewModel::toggleShowRial,
                onUpdateFrequentChipsLimit = viewModel::updateFrequentChipsLimit,
                onToggleShowPreDepartureEstimateStrip = viewModel::toggleShowPreDepartureEstimateStrip,
                onSetQuickCaptureNotificationEnabled = viewModel::setQuickCaptureNotificationEnabled,
                onUpdateStartupTabMode = viewModel::updateStartupTabMode,
                onUpdateDefaultRoundTitle = viewModel::updateDefaultRoundTitle,
                onToggleAutoDateRoundTitle = viewModel::toggleAutoDateRoundTitle,
                onToggleDefaultRolloverUnpurchased = viewModel::toggleDefaultRolloverUnpurchased,
                onToggleAutoCarryoverLeftoverPocket = viewModel::toggleAutoCarryoverLeftoverPocket,
                onUpdateTrashRetentionDays = viewModel::updateTrashRetentionDays,
                onToggleShareIncludeEstimatedPrices = viewModel::toggleShareIncludeEstimatedPrices,
                onUpdateShareBulletStyle = viewModel::updateShareBulletStyle,
                onTogglePrivacyMask = viewModel::togglePrivacyMask,
                onUpdatePrivacyMaskPocketOnly = viewModel::updatePrivacyMaskPocketOnly,
                onSetPinCode = viewModel::setOrUpdatePinCode,
                onRemovePinCode = viewModel::removePinCode,
                onLockAppNow = viewModel::lockAppNow,
                onOpenBackupRestore = {
                    showSettingsSheet = false
                    returnMenuAfterSubDialog = "SETTINGS"
                    showBackupRestoreDialog = true
                }
            )
        }
        AppSettingsSheet(
            settings = uiState.appSettings,
            callbacks = settingsCallbacks,
            initialExpandedSection = settingsInitialSection,
            onDismiss = { closeSettingsAndRestoreParent() }
        )
    }

    if (showTrashBinDialog) {
        TrashBinDialog(
            deletedItems = uiState.deletedShoppingItems,
            deletedExpenses = uiState.deletedPassingExpenses,
            deletedVendors = uiState.deletedVendors,
            vendors = uiState.vendors,
            retentionDays = uiState.appSettings.trashRetentionDays,
            onRestoreShoppingItem = viewModel::restoreFromTrashShoppingItem,
            onRestorePassingExpense = viewModel::restoreFromTrashPassingExpense,
            onRestoreVendor = viewModel::restoreFromTrashVendor,
            onPermanentDeleteShoppingItem = viewModel::permanentlyDeleteFromTrashShoppingItem,
            onPermanentDeletePassingExpense = viewModel::permanentlyDeleteFromTrashPassingExpense,
            onPermanentDeleteVendor = viewModel::permanentlyDeleteFromTrashVendor,
            onEmptyAllTrash = viewModel::emptyAllTrash,
            onDismiss = { closeSubDialogAndRestoreParent { showTrashBinDialog = false } }
        )
    }

    if (showBackupRestoreDialog) {
        BackupRestoreDialog(
            uiState = uiState,
            onExportBackupJson = viewModel::exportBackupJson,
            onImportBackupJson = viewModel::importBackupJson,
            onNotifyMessage = viewModel::notifyStatusMessage,
            onUpdateWidgetBackgroundOpacity = viewModel::updateWidgetBackgroundOpacity,
            onDismiss = { closeSubDialogAndRestoreParent { showBackupRestoreDialog = false } }
        )
    }

    val itemToEdit = editingShoppingItem
    if (itemToEdit != null) {
        EditShoppingItemDialog(
            item = itemToEdit,
            vendors = uiState.vendors,
            dictionaryItems = uiState.dictionaryItems,
            onAddCustomUnit = viewModel::addCustomUnitForItem,
            onRemoveCustomUnit = viewModel::removeCustomUnitForItem,
            onDismiss = { editingShoppingItem = null },
            onSave = { newName, newNote, newVendorId, newIsPinned, newRecurrenceRule ->
                viewModel.updateShoppingItem(
                    itemToEdit,
                    newName,
                    newNote,
                    newVendorId,
                    newIsPinned,
                    newRecurrenceRule
                )
            }
        )
    }

    val targetHistory = priceHistoryTarget
    if (targetHistory != null) {
        ItemPriceHistorySheet(
            itemName = targetHistory.first,
            defaultVendorId = targetHistory.second,
            vendors = uiState.vendors,
            allPriceHistory = uiState.priceHistory,
            fallbackLastPriceDirhams = targetHistory.third,
            thresholdPercent = uiState.appSettings.priceTrendThresholdPercent,
            useLastAsBaseline = uiState.appSettings.priceTrendUseLastAsBaseline,
            activeUndo = uiState.activeUndo,
            onPerformUndo = { undoAction ->
                snackbarHostState.currentSnackbarData?.dismiss()
                viewModel.performUndo(undoAction)
            },
            onDismissUndo = {
                snackbarHostState.currentSnackbarData?.dismiss()
                viewModel.dismissActiveUndo()
            },
            onAddManualPriceRecord = viewModel::addManualPriceRecord,
            onDeletePriceRecord = viewModel::deletePriceHistoryRecord,
            onDismiss = { priceHistoryTarget = null }
        )
    }
}

