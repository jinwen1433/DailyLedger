package com.jw.dailyledger.ui

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jw.dailyledger.data.LedgerCurrency
import com.jw.dailyledger.export.CsvExportFile
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun DailyLedgerApp(viewModel: LedgerViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshToday()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(state.today) {
        delay(viewModel.millisUntilNextMidnight())
        viewModel.refreshToday()
    }

    BackHandler(enabled = state.activeTab != MainTab.HOME) {
        viewModel.selectTab(MainTab.HOME)
    }

    when {
        !state.settingsLoaded -> LoadingScreen()
        state.settings.currency == null -> CurrencyOnboarding(
            onSelect = viewModel::setCurrency,
        )

        else -> MainLedgerShell(state = state, viewModel = viewModel)
    }
}

@Composable
private fun LoadingScreen() {
    Surface(
        modifier = Modifier
            .fillMaxSize()
            .testTag("loading_screen"),
        color = MaterialTheme.colorScheme.background,
    ) {
        Box(contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
    }
}

@Composable
private fun CurrencyOnboarding(
    onSelect: (LedgerCurrency) -> Unit,
) {
    val hazeState = rememberHazeState()
    val background = MaterialTheme.colorScheme.background
    val primary = MaterialTheme.colorScheme.primary
    val primaryContainer = MaterialTheme.colorScheme.primaryContainer
    val surface = MaterialTheme.colorScheme.surface
    val onboardingHazeStyle = HazeStyle(
        backgroundColor = surface.copy(alpha = 0.12f),
        tint = HazeTint(surface.copy(alpha = 0.18f)),
        blurRadius = 24.dp,
        noiseFactor = 0.008f,
        fallbackTint = HazeTint(surface.copy(alpha = 0.9f)),
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("onboarding_screen"),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    drawRect(
                        Brush.verticalGradient(
                            listOf(
                                background,
                                primaryContainer.copy(alpha = 0.62f),
                                Color(0xFFF1E4F3).copy(alpha = 0.72f),
                            ),
                        ),
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(
                                primary.copy(alpha = 0.28f),
                                Color.Transparent,
                            ),
                            center = Offset(size.width * 0.08f, size.height * 0.38f),
                            radius = size.width * 0.75f,
                        ),
                        radius = size.width * 0.75f,
                        center = Offset(size.width * 0.08f, size.height * 0.38f),
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(
                                Color(0xFFE493C6).copy(alpha = 0.18f),
                                Color.Transparent,
                            ),
                            center = Offset(size.width * 0.95f, size.height * 0.78f),
                            radius = size.width * 0.62f,
                        ),
                        radius = size.width * 0.62f,
                        center = Offset(size.width * 0.95f, size.height * 0.78f),
                    )
                }
                .hazeSource(hazeState),
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = WindowInsets.safeDrawing.asPaddingValues(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 24.dp, top = 44.dp, end = 24.dp, bottom = 18.dp),
                ) {
                    Text(
                        text = "每日账本",
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "先选择一种货币。金额只在这台设备上保存，之后可在设置中切换显示符号。",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            items(LedgerCurrency.entries, key = { it.code }) { currency ->
                CurrencyCard(
                    currency = currency,
                    onClick = { onSelect(currency) },
                    hazeState = hazeState,
                    hazeStyle = onboardingHazeStyle,
                    modifier = Modifier.padding(horizontal = 24.dp),
                )
            }
            item { Spacer(Modifier.height(28.dp)) }
        }
    }
}

@Composable
private fun CurrencyCard(
    currency: LedgerCurrency,
    onClick: () -> Unit,
    hazeState: HazeState,
    hazeStyle: HazeStyle,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(28.dp)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .hazeEffect(
                state = hazeState,
                style = hazeStyle,
            )
            .clickable(onClick = onClick)
            .testTag("currency_${currency.code}"),
        shape = shape,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.2f),
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.5f)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .padding(horizontal = 20.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "${currency.symbol}  ${currency.displayName} · ${currency.code}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
@OptIn(ExperimentalLayoutApi::class)
private fun MainLedgerShell(
    state: LedgerUiState,
    viewModel: LedgerViewModel,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val hazeState = rememberHazeState()
    val hazeStyle = HazeStyle(
        backgroundColor = Color.Transparent,
        tint = HazeTint(MaterialTheme.colorScheme.surface.copy(alpha = 0.22f)),
        blurRadius = 20.dp,
        noiseFactor = 0f,
        fallbackTint = HazeTint(MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)),
    )
    var pendingExport by remember { mutableStateOf<CsvExportFile?>(null) }
    val keyboardVisible = WindowInsets.isImeVisible
    val createCsv = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv"),
    ) { uri ->
        val file = pendingExport
        pendingExport = null
        if (uri != null && file != null) {
            scope.launch {
                val result = runCatching {
                    writeExport(context, uri, file)
                }
                snackbarHostState.showSnackbar(
                    if (result.isSuccess) "CSV 已保存" else "CSV 保存失败，请重试",
                )
            }
        }
    }

    LaunchedEffect(state.message) {
        state.message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.consumeMessage()
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            if (event is LedgerUiEvent.EntrySaved) {
                focusManager.clearFocus()
                keyboardController?.hide()
            }
        }
    }

    BackHandler(enabled = keyboardVisible) {
        focusManager.clearFocus()
        keyboardController?.hide()
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing.only(
            WindowInsetsSides.Horizontal + WindowInsetsSides.Top,
        ),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            BottomControls(
                activeTab = state.activeTab,
                showRecordButton = state.activeTab != MainTab.SETTINGS,
                navigationVisible = !keyboardVisible,
                isSaving = state.isSaving,
                recordLabel = if (state.activeTab == MainTab.HISTORY) "补录" else "记录",
                onRecord = {
                    when (state.activeTab) {
                        MainTab.HOME -> viewModel.addHomeRecord()
                        MainTab.HISTORY -> viewModel.addHistoryRecord()
                        MainTab.SETTINGS -> Unit
                    }
                },
                onTabSelected = { tab ->
                    focusManager.clearFocus()
                    keyboardController?.hide()
                    viewModel.selectTab(tab)
                },
                hazeState = hazeState,
                hazeStyle = hazeStyle,
                modifier = if (keyboardVisible) {
                    Modifier.imePadding()
                } else {
                    Modifier.navigationBarsPadding()
                },
            )
        },
    ) { innerPadding ->
        val bottomContentPadding = innerPadding.calculateBottomPadding() + 24.dp
        val ambientBackground = MaterialTheme.colorScheme.background
        val ambientPrimary = MaterialTheme.colorScheme.primary
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = innerPadding.calculateStartPadding(
                        androidx.compose.ui.platform.LocalLayoutDirection.current,
                    ),
                    top = innerPadding.calculateTopPadding(),
                    end = innerPadding.calculateEndPadding(
                        androidx.compose.ui.platform.LocalLayoutDirection.current,
                    ),
                )
                .drawBehind {
                    drawRect(ambientBackground)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                ambientPrimary.copy(alpha = 0.5f),
                                Color.Transparent,
                            ),
                            center = Offset(size.width * 0.2f, size.height * 0.9f),
                            radius = size.width * 0.72f,
                        ),
                        radius = size.width * 0.72f,
                        center = Offset(size.width * 0.2f, size.height * 0.9f),
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFF7C6DFF).copy(alpha = 0.42f),
                                Color.Transparent,
                            ),
                            center = Offset(size.width * 0.72f, size.height * 0.84f),
                            radius = size.width * 0.66f,
                        ),
                        radius = size.width * 0.66f,
                        center = Offset(size.width * 0.72f, size.height * 0.84f),
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFFE78AC7).copy(alpha = 0.32f),
                                Color.Transparent,
                            ),
                            center = Offset(size.width * 0.9f, size.height * 0.92f),
                            radius = size.width * 0.48f,
                        ),
                        radius = size.width * 0.48f,
                        center = Offset(size.width * 0.9f, size.height * 0.92f),
                    )
                }
                .hazeSource(hazeState),
        ) {
            when (state.activeTab) {
                MainTab.HOME -> LedgerPage(
                    state = state,
                    isHistory = false,
                    contentBottomPadding = bottomContentPadding,
                    onAmountChange = viewModel::onHomeAmountChange,
                    onProfitChange = viewModel::onHomeProfitChange,
                    onEdit = viewModel::updateRecord,
                    onDelete = viewModel::deleteRecord,
                    onHistoryDateChange = {},
                )

                MainTab.HISTORY -> LedgerPage(
                    state = state,
                    isHistory = true,
                    contentBottomPadding = bottomContentPadding,
                    onAmountChange = viewModel::onHistoryAmountChange,
                    onProfitChange = viewModel::onHistoryProfitChange,
                    onEdit = viewModel::updateRecord,
                    onDelete = viewModel::deleteRecord,
                    onHistoryDateChange = viewModel::setHistoryDate,
                )

                MainTab.SETTINGS -> SettingsScreen(
                    state = state,
                    contentBottomPadding = bottomContentPadding,
                    onShowDecimalsChange = viewModel::setShowDecimals,
                    onCurrencyChange = viewModel::setCurrency,
                    onExportClick = viewModel::openExportDialog,
                    onClearToday = viewModel::clearTodayRecords,
                )
            }
        }
    }

    state.exportDialog?.let { dialog ->
        ExportScopeDialog(
            dialog = dialog,
            onDismiss = viewModel::dismissExportDialog,
            onExport = { exportScope ->
                viewModel.dismissExportDialog()
                viewModel.selectTab(MainTab.SETTINGS)
                scope.launch {
                    val file = viewModel.buildExport(exportScope)
                    if (file == null) {
                        snackbarHostState.showSnackbar("没有可导出的数据")
                    } else {
                        pendingExport = file
                        createCsv.launch(file.fileName)
                    }
                }
            },
        )
    }
}

private suspend fun writeExport(
    context: Context,
    uri: android.net.Uri,
    file: CsvExportFile,
) {
    withContext(Dispatchers.IO) {
        val stream = context.contentResolver.openOutputStream(uri)
            ?: error("Unable to open export destination")
        stream.use { it.write(file.bytes) }
    }
}

@Composable
private fun BottomControls(
    activeTab: MainTab,
    showRecordButton: Boolean,
    navigationVisible: Boolean,
    isSaving: Boolean,
    recordLabel: String,
    onRecord: () -> Unit,
    onTabSelected: (MainTab) -> Unit,
    hazeState: HazeState,
    hazeStyle: HazeStyle,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (showRecordButton) {
            Button(
                onClick = onRecord,
                enabled = !isSaving,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("record_button"),
                shape = RoundedCornerShape(16.dp),
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp,
                    )
                    Spacer(Modifier.width(10.dp))
                }
                Text(
                    text = if (isSaving) "保存中…" else recordLabel,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Spacer(Modifier.height(8.dp))
        }

        AnimatedVisibility(
            visible = navigationVisible,
            enter = fadeIn(spring(dampingRatio = 1f, stiffness = 420f)) +
                slideInVertically(spring(dampingRatio = 1f, stiffness = 420f)) { it / 2 },
            exit = fadeOut(spring(dampingRatio = 1f, stiffness = 500f)) +
                slideOutVertically(spring(dampingRatio = 1f, stiffness = 500f)) { it / 2 },
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (showRecordButton) Spacer(Modifier.height(8.dp))
                FloatingNavigationBar(
                    activeTab = activeTab,
                    onTabSelected = onTabSelected,
                    hazeState = hazeState,
                    hazeStyle = hazeStyle,
                )
            }
        }
    }
}

private data class BottomTab(
    val tab: MainTab,
    val label: String,
    val icon: ImageVector,
)

private val bottomTabs = listOf(
    BottomTab(MainTab.HOME, "首页", Icons.Outlined.Home),
    BottomTab(MainTab.HISTORY, "历史", Icons.Outlined.History),
    BottomTab(MainTab.SETTINGS, "设置", Icons.Outlined.Settings),
)

@Composable
private fun FloatingNavigationBar(
    activeTab: MainTab,
    onTabSelected: (MainTab) -> Unit,
    hazeState: HazeState,
    hazeStyle: HazeStyle,
) {
    val density = LocalDensity.current
    val selectedIndex by animateFloatAsState(
        targetValue = activeTab.ordinal.toFloat(),
        animationSpec = spring(dampingRatio = 1f, stiffness = 420f),
        label = "bottom-bar-selection",
    )
    Surface(
        modifier = Modifier
            .fillMaxWidth(0.72f)
            .height(64.dp)
            .clip(CircleShape)
            .hazeEffect(
                state = hazeState,
                style = hazeStyle,
            )
            .testTag("floating_bottom_bar"),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.28f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.38f)),
        shadowElevation = 3.dp,
        tonalElevation = 0.dp,
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        listOf(
                            MaterialTheme.colorScheme.surface.copy(alpha = 0.56f),
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.34f),
                            MaterialTheme.colorScheme.surface.copy(alpha = 0.44f),
                        ),
                    ),
                )
                .padding(horizontal = 4.dp, vertical = 2.dp),
        ) {
            val tabWidth = maxWidth / bottomTabs.size
            val indicatorWidth = tabWidth - 2.dp
            val indicatorOffset = tabWidth * selectedIndex + 1.dp
            val indicatorOffsetPx = with(density) { indicatorOffset.toPx() }
            Surface(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .graphicsLayer { translationX = indicatorOffsetPx }
                    .width(indicatorWidth)
                    .height(60.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.62f),
            ) {}
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                bottomTabs.forEach { item ->
                    val selected = activeTab == item.tab
                    val iconScale by animateFloatAsState(
                        targetValue = if (selected) 1.06f else 1f,
                        animationSpec = spring(dampingRatio = 1f, stiffness = 500f),
                        label = "tab-icon-scale",
                    )
                    val iconColor by animateColorAsState(
                        targetValue = if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        animationSpec = spring(dampingRatio = 1f, stiffness = 500f),
                        label = "tab-icon-color",
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                            ) {
                                onTabSelected(item.tab)
                            }
                            .testTag("tab_${item.tab.name.lowercase()}"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.label,
                            modifier = Modifier.size(27.dp * iconScale),
                            tint = iconColor,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SectionTitle(
    title: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
        )
        trailing?.invoke()
    }
}

@Composable
fun EmptyRecords(message: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
fun PageHeader(
    title: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = title,
        modifier = modifier.fillMaxWidth(),
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.SemiBold,
    )
}
