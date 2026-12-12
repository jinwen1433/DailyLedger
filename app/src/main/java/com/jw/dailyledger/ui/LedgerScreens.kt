package com.jw.dailyledger.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.jw.dailyledger.data.DailyLedger
import com.jw.dailyledger.data.LedgerCurrency
import com.jw.dailyledger.data.LedgerWindow
import com.jw.dailyledger.data.SaleEntry
import com.jw.dailyledger.domain.Money
import com.jw.dailyledger.domain.MoneyError
import com.jw.dailyledger.domain.MoneyParseResult
import com.jw.dailyledger.ui.theme.AmountTextStyle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun LedgerPage(
    state: LedgerUiState,
    isHistory: Boolean,
    contentBottomPadding: androidx.compose.ui.unit.Dp,
    onAmountChange: (String) -> Unit,
    onProfitChange: (String) -> Unit,
    onEdit: (Long, Long, Long) -> Unit,
    onDelete: (Long) -> Unit,
    onHistoryDateChange: (LocalDate) -> Unit,
) {
    val ledger = if (isHistory) state.historyLedger else state.homeLedger
    val draft = if (isHistory) state.historyDraft else state.homeDraft
    val errors = if (isHistory) state.historyErrors else state.homeErrors
    val date = if (isHistory) state.historyDate else state.today
    var editingEntry by remember { mutableStateOf<SaleEntry?>(null) }
    var deletingEntry by remember { mutableStateOf<SaleEntry?>(null) }
    var managingEntry by remember { mutableStateOf<SaleEntry?>(null) }
    var revealedEntryId by remember { mutableStateOf<Long?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }

    LaunchedEffect(date, ledger.entries.size) {
        revealedEntryId = null
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(if (isHistory) "history_screen" else "home_screen"),
        contentPadding = PaddingValues(
            start = 20.dp,
            top = 18.dp,
            end = 20.dp,
            bottom = contentBottomPadding,
        ),
    ) {
        item {
            LedgerDateHeader(
                title = if (isHistory) "历史记录" else "每日账本",
                date = date,
                isHistory = isHistory,
                canGoPrevious = date.isAfter(LedgerWindow.firstDay(state.today)),
                canGoNext = date.isBefore(LedgerWindow.lastHistoryDay(state.today)),
                onPrevious = { onHistoryDateChange(date.minusDays(1)) },
                onNext = { onHistoryDateChange(date.plusDays(1)) },
                onDateClick = { showDatePicker = true },
            )
        }

        item {
            LedgerSummary(
                ledger = ledger,
                currency = state.settings.currency ?: LedgerCurrency.CNY,
                showDecimals = state.settings.showDecimals,
                modifier = Modifier.padding(top = 12.dp),
            )
        }

        item {
            EntrySection(
                currency = state.settings.currency ?: LedgerCurrency.CNY,
                showDecimals = state.settings.showDecimals,
                draft = draft,
                errors = errors,
                isBackfill = isHistory,
                onAmountChange = onAmountChange,
                onProfitChange = onProfitChange,
                modifier = Modifier.padding(top = 16.dp),
            )
        }

        item {
            SectionTitle(
                title = if (isHistory) "当日销售记录" else "今日销售记录",
                modifier = Modifier.padding(top = 24.dp, bottom = 8.dp),
                trailing = {
                    Text(
                        text = "${ledger.entries.size} 笔",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
            )
        }

        if (ledger.entries.isEmpty()) {
            item {
                EmptyRecords(
                    message = if (isHistory) {
                        "这一天还没有记录，可在上方补录。"
                    } else {
                        "还没有销售记录，填写金额后开始记账。"
                    },
                )
            }
        } else {
            itemsIndexed(
                items = ledger.entries,
                key = { _, entry -> entry.id },
            ) { index, entry ->
                SwipeableSaleRow(
                    entry = entry,
                    sequenceNumber = ledger.entries.size - index,
                    currency = state.settings.currency ?: LedgerCurrency.CNY,
                    showDecimals = state.settings.showDecimals,
                    shape = when {
                        ledger.entries.size == 1 -> RoundedCornerShape(16.dp)
                        index == 0 -> RoundedCornerShape(
                            topStart = 16.dp,
                            topEnd = 16.dp,
                        )
                        index == ledger.entries.lastIndex -> RoundedCornerShape(
                            bottomStart = 16.dp,
                            bottomEnd = 16.dp,
                        )
                        else -> RoundedCornerShape(0.dp)
                    },
                    showDivider = index < ledger.entries.lastIndex,
                    revealed = revealedEntryId == entry.id,
                    onReveal = { revealedEntryId = entry.id },
                    onClose = {
                        if (revealedEntryId == entry.id) revealedEntryId = null
                    },
                    onManage = {
                        revealedEntryId = null
                        managingEntry = entry
                    },
                    onEdit = {
                        revealedEntryId = null
                        editingEntry = entry
                    },
                    onDelete = {
                        revealedEntryId = null
                        deletingEntry = entry
                    },
                )
            }
        }
    }

    if (showDatePicker) {
        HistoryDatePicker(
            today = state.today,
            selectedDate = date,
            onDismiss = { showDatePicker = false },
            onSelect = { selected ->
                onHistoryDateChange(selected)
                showDatePicker = false
            },
        )
    }

    editingEntry?.let { entry ->
        EditSaleDialog(
            entry = entry,
            currency = state.settings.currency ?: LedgerCurrency.CNY,
            showDecimals = state.settings.showDecimals,
            onDismiss = { editingEntry = null },
            onSave = { totalMinor, profitMinor ->
                onEdit(entry.id, totalMinor, profitMinor)
                editingEntry = null
            },
        )
    }

    managingEntry?.let { entry ->
        AlertDialog(
            onDismissRequest = { managingEntry = null },
            title = { Text("管理这笔记录") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "总金额 ${Money.formatDisplay(entry.totalMinor, state.settings.currency ?: LedgerCurrency.CNY, state.settings.showDecimals)}",
                    )
                    Text(
                        "利润 ${Money.formatDisplay(entry.profitMinor, state.settings.currency ?: LedgerCurrency.CNY, state.settings.showDecimals)}",
                    )
                }
            },
            confirmButton = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = {
                            managingEntry = null
                            editingEntry = entry
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("编辑")
                    }
                    Button(
                        onClick = {
                            managingEntry = null
                            deletingEntry = entry
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError,
                        ),
                    ) {
                        Text("删除")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { managingEntry = null }) {
                    Text("取消")
                }
            },
        )
    }

    deletingEntry?.let { entry ->
        AlertDialog(
            onDismissRequest = { deletingEntry = null },
            title = { Text("删除这笔记录？") },
            text = {
                Text(
                    "删除后无法恢复，将立即从当天汇总中扣除。",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDelete(entry.id)
                        deletingEntry = null
                    },
                ) {
                    Text("删除", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingEntry = null }) {
                    Text("取消")
                }
            },
        )
    }
}

@Composable
private fun LedgerSummary(
    ledger: DailyLedger,
    currency: LedgerCurrency,
    showDecimals: Boolean,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "当天汇总",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.72f),
            )
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SummaryValue(
                    label = "总金额",
                    value = Money.formatDisplay(
                        minor = ledger.totalMinor,
                        currency = currency,
                        showDecimals = showDecimals,
                    ),
                    modifier = Modifier.weight(1f),
                )
                VerticalDivider(
                    modifier = Modifier.height(42.dp),
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.16f),
                )
                SummaryValue(
                    label = "总利润",
                    value = Money.formatDisplay(
                        minor = ledger.profitMinor,
                        currency = currency,
                        showDecimals = showDecimals,
                    ),
                    negative = ledger.profitMinor < 0,
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 16.dp),
                )
            }
        }
    }
}

@Composable
private fun SummaryValue(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    negative: Boolean = false,
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f),
        )
        Spacer(Modifier.height(5.dp))
        Text(
            text = value,
            style = AmountTextStyle,
            color = if (negative) {
                MaterialTheme.colorScheme.error
            } else {
                MaterialTheme.colorScheme.onPrimaryContainer
            },
            maxLines = 1,
        )
    }
}

@Composable
private fun EntrySection(
    currency: LedgerCurrency,
    showDecimals: Boolean,
    draft: EntryDraft,
    errors: EntryErrors,
    isBackfill: Boolean,
    onAmountChange: (String) -> Unit,
    onProfitChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusManager = LocalFocusManager.current
    val profitFocusRequester = remember { FocusRequester() }
    val keyboardType = if (showDecimals) KeyboardType.Decimal else KeyboardType.Number

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (isBackfill) "补录销售" else "录入销售",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = if (showDecimals) "两位小数" else "整数录入",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(12.dp))
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val stackFields = maxWidth < 260.dp || LocalDensity.current.fontScale >= 1.3f
                if (stackFields) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        AmountInputField(
                            value = draft.amount,
                            onValueChange = onAmountChange,
                            currency = currency,
                            keyboardType = keyboardType,
                            isError = errors.amount != null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("amount_input"),
                            imeAction = ImeAction.Next,
                            keyboardActions = KeyboardActions(
                                onNext = { profitFocusRequester.requestFocus() },
                            ),
                        )
                        ProfitInputField(
                            value = draft.profit,
                            onValueChange = onProfitChange,
                            currency = currency,
                            keyboardType = keyboardType,
                            isError = errors.profit != null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(profitFocusRequester)
                                .testTag("profit_input"),
                            imeAction = ImeAction.Done,
                            keyboardActions = KeyboardActions(
                                onDone = { focusManager.clearFocus() },
                            ),
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        AmountInputField(
                            value = draft.amount,
                            onValueChange = onAmountChange,
                            currency = currency,
                            keyboardType = keyboardType,
                            isError = errors.amount != null,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("amount_input"),
                            imeAction = ImeAction.Next,
                            keyboardActions = KeyboardActions(
                                onNext = { profitFocusRequester.requestFocus() },
                            ),
                        )
                        ProfitInputField(
                            value = draft.profit,
                            onValueChange = onProfitChange,
                            currency = currency,
                            keyboardType = keyboardType,
                            isError = errors.profit != null,
                            modifier = Modifier
                                .weight(1f)
                                .focusRequester(profitFocusRequester)
                                .testTag("profit_input"),
                            imeAction = ImeAction.Done,
                            keyboardActions = KeyboardActions(
                                onDone = { focusManager.clearFocus() },
                            ),
                        )
                    }
                }
            }
            val errorText = errorText(errors.amount) ?: errorText(errors.profit)
            if (errorText != null) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = errorText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

@Composable
private fun AmountInputField(
    value: String,
    onValueChange: (String) -> Unit,
    currency: LedgerCurrency,
    keyboardType: KeyboardType,
    isError: Boolean,
    modifier: Modifier,
    imeAction: ImeAction,
    keyboardActions: KeyboardActions,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.heightIn(min = 58.dp),
        label = { Text("总金额") },
        prefix = { Text(currency.symbol) },
        singleLine = true,
        isError = isError,
        shape = RoundedCornerShape(14.dp),
        textStyle = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
        keyboardOptions = KeyboardOptions(
            keyboardType = keyboardType,
            imeAction = imeAction,
        ),
        keyboardActions = keyboardActions,
    )
}

@Composable
private fun ProfitInputField(
    value: String,
    onValueChange: (String) -> Unit,
    currency: LedgerCurrency,
    keyboardType: KeyboardType,
    isError: Boolean,
    modifier: Modifier,
    imeAction: ImeAction,
    keyboardActions: KeyboardActions,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.heightIn(min = 58.dp),
        label = { Text("利润") },
        prefix = { Text(currency.symbol) },
        singleLine = true,
        isError = isError,
        shape = RoundedCornerShape(14.dp),
        textStyle = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
        keyboardOptions = KeyboardOptions(
            keyboardType = keyboardType,
            imeAction = imeAction,
        ),
        keyboardActions = keyboardActions,
    )
}

@Composable
private fun SwipeableSaleRow(
    entry: SaleEntry,
    sequenceNumber: Int,
    currency: LedgerCurrency,
    showDecimals: Boolean,
    shape: RoundedCornerShape,
    showDivider: Boolean,
    revealed: Boolean,
    onReveal: () -> Unit,
    onClose: () -> Unit,
    onManage: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val density = LocalDensity.current
    val actionWidth = 112.dp
    val actionWidthPx = with(density) { actionWidth.toPx() }
    val offsetX = remember(entry.id) { Animatable(0f) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(revealed, actionWidthPx) {
        offsetX.animateTo(
            targetValue = if (revealed) -actionWidthPx else 0f,
            animationSpec = tween(190),
        )
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .testTag("sale_row")
            .semantics {
                customActions = listOf(
                    CustomAccessibilityAction("编辑记录") {
                        onEdit()
                        true
                    },
                    CustomAccessibilityAction("删除记录") {
                        onDelete()
                        true
                    },
                )
            },
    ) {
        Row(
            modifier = Modifier
                .matchParentSize()
                .background(MaterialTheme.colorScheme.surfaceVariant),
            horizontalArrangement = Arrangement.End,
        ) {
            SwipeAction(
                label = "编辑",
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.primary,
                onClick = onEdit,
                modifier = Modifier
                    .width(56.dp)
                    .fillMaxHeight()
                    .testTag("swipe_edit"),
            )
            SwipeAction(
                label = "删除",
                color = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.error,
                onClick = onDelete,
                modifier = Modifier
                    .width(56.dp)
                    .fillMaxHeight()
                    .testTag("swipe_delete"),
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 68.dp)
                .offset { IntOffset(offsetX.value.roundToInt(), 0) }
                .background(MaterialTheme.colorScheme.surface)
                .pointerInput(actionWidthPx, revealed) {
                    detectHorizontalDragGestures(
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            scope.launch {
                                offsetX.snapTo(
                                    (offsetX.value + dragAmount).coerceIn(-actionWidthPx, 0f),
                                )
                            }
                        },
                        onDragEnd = {
                            val shouldReveal = offsetX.value < -actionWidthPx * 0.38f
                            if (shouldReveal) {
                                onReveal()
                            } else {
                                scope.launch { offsetX.animateTo(0f, tween(190)) }
                                onClose()
                            }
                        },
                        onDragCancel = {
                            scope.launch {
                                offsetX.animateTo(
                                    if (revealed) -actionWidthPx else 0f,
                                    tween(190),
                                )
                            }
                        },
                    )
                }
                .clickable {
                    if (revealed) onClose() else onManage()
                }
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                modifier = Modifier
                    .size(30.dp)
                    .testTag("sale_sequence_$sequenceNumber"),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = sequenceNumber.toString(),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            RowValue(
                label = "总金额",
                value = Money.formatDisplay(entry.totalMinor, currency, showDecimals),
                modifier = Modifier.weight(1f),
            )
            RowValue(
                label = "利润",
                value = Money.formatDisplay(entry.profitMinor, currency, showDecimals),
                color = when {
                    entry.profitMinor < 0 -> MaterialTheme.colorScheme.error
                    entry.profitMinor > 0 -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.weight(1f),
                alignEnd = true,
            )
        }

        if (showDivider) {
            HorizontalDivider(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(start = 16.dp, end = 16.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
            )
        }
    }
}

@Composable
private fun SwipeAction(
    label: String,
    color: androidx.compose.ui.graphics.Color,
    contentColor: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    Box(
        modifier = modifier
            .background(color)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = contentColor,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun RowValue(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    color: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface,
    alignEnd: Boolean = false,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(
                fontSize = 18.sp,
                fontFeatureSettings = "tnum",
            ),
            fontWeight = FontWeight.SemiBold,
            color = color,
            maxLines = 1,
        )
    }
}

@Composable
private fun EditSaleDialog(
    entry: SaleEntry,
    currency: LedgerCurrency,
    showDecimals: Boolean,
    onDismiss: () -> Unit,
    onSave: (totalMinor: Long, profitMinor: Long) -> Unit,
) {
    var amount by remember(entry.id, showDecimals) {
        mutableStateOf(Money.formatInput(entry.totalMinor, showDecimals))
    }
    var profit by remember(entry.id, showDecimals) {
        mutableStateOf(Money.formatInput(entry.profitMinor, showDecimals))
    }
    var amountError by remember { mutableStateOf<MoneyError?>(null) }
    var profitError by remember { mutableStateOf<MoneyError?>(null) }
    val keyboardType = if (showDecimals) KeyboardType.Decimal else KeyboardType.Number
    val roundingWarning = !showDecimals && entry.hasFractionalAmount

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("编辑销售记录") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = amount,
                        onValueChange = {
                            amount = Money.sanitizeInput(
                                it,
                                allowNegative = false,
                                allowDecimals = showDecimals,
                            )
                            amountError = null
                        },
                        modifier = Modifier.weight(1f),
                        label = { Text("总金额") },
                        prefix = { Text(currency.symbol) },
                        singleLine = true,
                        isError = amountError != null,
                        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                    )
                    OutlinedTextField(
                        value = profit,
                        onValueChange = {
                            profit = Money.sanitizeInput(
                                it,
                                allowNegative = true,
                                allowDecimals = showDecimals,
                            )
                            profitError = null
                        },
                        modifier = Modifier.weight(1f),
                        label = { Text("利润") },
                        prefix = { Text(currency.symbol) },
                        singleLine = true,
                        isError = profitError != null,
                        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                    )
                }
                val error = errorText(amountError) ?: errorText(profitError)
                if (error != null) {
                    Text(
                        text = error,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                if (roundingWarning) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                    ) {
                        Text(
                            text = "原记录包含小数。保存后会永久取整，重新开启小数也无法恢复这部分金额。",
                            modifier = Modifier.padding(12.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val parsedAmount = Money.parse(
                        amount,
                        allowNegative = false,
                        allowDecimals = showDecimals,
                    )
                    val parsedProfit = Money.parse(
                        profit,
                        allowNegative = true,
                        allowDecimals = showDecimals,
                    )
                    amountError = (parsedAmount as? MoneyParseResult.Failure)?.error
                    profitError = (parsedProfit as? MoneyParseResult.Failure)?.error
                    if (amountError == null && profitError == null) {
                        onSave(
                            (parsedAmount as MoneyParseResult.Success).minor,
                            (parsedProfit as MoneyParseResult.Success).minor,
                        )
                    }
                },
            ) {
                Text(if (roundingWarning) "取整并保存" else "保存")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        },
    )
}

@Composable
private fun LedgerDateHeader(
    title: String,
    date: LocalDate,
    isHistory: Boolean,
    canGoPrevious: Boolean,
    canGoNext: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onDateClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
        )
        Surface(
            modifier = Modifier
                .width(164.dp)
                .height(44.dp),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (isHistory) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .clickable(enabled = canGoPrevious, onClick = onPrevious)
                            .testTag("previous_date"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Rounded.ChevronLeft,
                            contentDescription = "前一天",
                            modifier = Modifier.size(20.dp),
                            tint = if (canGoPrevious) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.26f)
                            },
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(enabled = isHistory, onClick = onDateClick)
                        .testTag("date_picker_button"),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        Icons.Rounded.DateRange,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = shortChineseDate(date),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                    )
                }
                if (isHistory) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .clickable(enabled = canGoNext, onClick = onNext)
                            .testTag("next_date"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Rounded.ChevronRight,
                            contentDescription = "后一天",
                            modifier = Modifier.size(20.dp),
                            tint = if (canGoNext) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.26f)
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryDatePicker(
    today: LocalDate,
    selectedDate: LocalDate,
    onDismiss: () -> Unit,
    onSelect: (LocalDate) -> Unit,
) {
    val firstDate = LedgerWindow.firstDay(today)
    val lastHistoryDate = LedgerWindow.lastHistoryDay(today)
    val firstMonth = YearMonth.from(firstDate)
    val lastMonth = YearMonth.from(lastHistoryDate)
    var displayedMonth by remember(selectedDate) {
        mutableStateOf(YearMonth.from(selectedDate))
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.96f)
                .widthIn(max = 400.dp)
                .testTag("history_calendar"),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 10.dp,
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "选择补录日期",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = "仅可选择最近 14 天",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    TextButton(onClick = onDismiss) { Text("取消") }
                }

                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = { displayedMonth = displayedMonth.minusMonths(1) },
                        enabled = displayedMonth.isAfter(firstMonth),
                    ) {
                        Icon(Icons.Rounded.ChevronLeft, contentDescription = "上个月")
                    }
                    Text(
                        text = "${displayedMonth.year}年${displayedMonth.monthValue}月",
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    IconButton(
                        onClick = { displayedMonth = displayedMonth.plusMonths(1) },
                        enabled = displayedMonth.isBefore(lastMonth),
                    ) {
                        Icon(Icons.Rounded.ChevronRight, contentDescription = "下个月")
                    }
                }

                Row(modifier = Modifier.fillMaxWidth()) {
                    listOf("一", "二", "三", "四", "五", "六", "日").forEach { label ->
                        Text(
                            text = label,
                            modifier = Modifier
                                .weight(1f)
                                .padding(vertical = 6.dp),
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                val firstDayOffset = (
                    displayedMonth.atDay(1).dayOfWeek.value -
                        DayOfWeek.MONDAY.value +
                        7
                    ) % 7
                val daysInMonth = displayedMonth.lengthOfMonth()
                val rowCount = (firstDayOffset + daysInMonth + 6) / 7

                repeat(rowCount) { rowIndex ->
                    Row(modifier = Modifier.fillMaxWidth()) {
                        repeat(7) { columnIndex ->
                            val dayNumber = rowIndex * 7 + columnIndex - firstDayOffset + 1
                            if (dayNumber in 1..daysInMonth) {
                                val date = displayedMonth.atDay(dayNumber)
                                CalendarDayCell(
                                    date = date,
                                    isSelected = date == selectedDate,
                                    enabled = LedgerWindow.containsHistory(date, today),
                                    onClick = { onSelect(date) },
                                    modifier = Modifier.weight(1f),
                                )
                            } else {
                                Spacer(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp),
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "可选 ${shortChineseDate(firstDate)} 至 ${shortChineseDate(lastHistoryDate)}",
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    TextButton(onClick = { onSelect(lastHistoryDate) }) {
                        Text("最近可选")
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarDayCell(
    date: LocalDate,
    isSelected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .height(44.dp)
            .clickable(enabled = enabled, onClick = onClick)
            .semantics {
                contentDescription = "${date.year}年${date.monthValue}月${date.dayOfMonth}日"
                selected = isSelected
            },
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier.size(36.dp),
            shape = CircleShape,
            color = when {
                isSelected -> MaterialTheme.colorScheme.primary
                enabled -> Color.Transparent
                else -> Color.Transparent
            },
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = date.dayOfMonth.toString(),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                    color = when {
                        isSelected -> MaterialTheme.colorScheme.onPrimary
                        enabled -> MaterialTheme.colorScheme.onSurface
                        else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.28f)
                    },
                )
            }
        }
    }
}

@Composable
fun SettingsScreen(
    state: LedgerUiState,
    contentBottomPadding: androidx.compose.ui.unit.Dp,
    onShowDecimalsChange: (Boolean) -> Unit,
    onCurrencyChange: (LedgerCurrency) -> Unit,
    onExportClick: () -> Unit,
    onClearToday: () -> Unit,
) {
    val currency = state.settings.currency ?: LedgerCurrency.CNY
    var showCurrencyDialog by remember { mutableStateOf(false) }
    var clearTapCount by remember { mutableStateOf(0) }

    LaunchedEffect(clearTapCount) {
        if (clearTapCount in 1..2) {
            delay(2_500)
            clearTapCount = 0
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("settings_screen"),
        contentPadding = PaddingValues(
            start = 20.dp,
            top = 18.dp,
            end = 20.dp,
            bottom = contentBottomPadding,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            PageHeader(title = "设置")
        }
        item {
            SettingsCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "显示小数",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = "关闭时仅录入整数；历史小数仍按原精度保存。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = state.settings.showDecimals,
                        onCheckedChange = onShowDecimalsChange,
                        modifier = Modifier.testTag("show_decimals_switch"),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                            checkedTrackColor = MaterialTheme.colorScheme.primary,
                            checkedBorderColor = MaterialTheme.colorScheme.primary,
                            uncheckedThumbColor = MaterialTheme.colorScheme.onSurface,
                            uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                            uncheckedBorderColor = MaterialTheme.colorScheme.outline,
                        ),
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "当前货币",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = "切换只改变符号，金额不换算",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = "${currency.symbol} ${currency.code}",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(Modifier.width(8.dp))
                    TextButton(
                        onClick = { showCurrencyDialog = true },
                        modifier = Modifier.testTag("change_currency_button"),
                    ) {
                        Text("切换")
                    }
                }
            }
        }
        item {
            SettingsCard {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "数据导出",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "CSV 始终包含完整两位精度，不受小数显示开关影响。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(14.dp))
                    Button(
                        onClick = onExportClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("export_csv_button"),
                    ) {
                        Text("导出 CSV")
                    }
                }
            }
        }
        item {
            SettingsCard {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "清空当日数据",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.error,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "删除今天录入的 ${state.homeLedger.entries.size} 条销售记录，其他日期不受影响。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(14.dp))
                    Button(
                        onClick = {
                            if (clearTapCount >= 2) {
                                clearTapCount = 0
                                onClearToday()
                            } else {
                                clearTapCount++
                            }
                        },
                        enabled = state.homeLedger.entries.isNotEmpty(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("clear_today_button"),
                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError,
                        ),
                    ) {
                        Text(
                            when (clearTapCount) {
                                1 -> "再点击 2 次"
                                2 -> "最后点击 1 次"
                                else -> "连续点击 3 次清空"
                            },
                        )
                    }
                }
            }
        }
        item {
            SettingsCard {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "数据保留",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "自动保留最近 15 个自然日，包含今天。更早的记录会在打开、恢复应用或跨天时永久删除。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        item {
            Text(
                text = "所有记录仅保存在当前设备。",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    if (showCurrencyDialog) {
        AlertDialog(
            onDismissRequest = { showCurrencyDialog = false },
            title = { Text("切换货币") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "这里只更换金额前面的货币符号，不会换算或修改任何已有金额。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    LedgerCurrency.entries.forEach { option ->
                        Button(
                            onClick = {
                                onCurrencyChange(option)
                                showCurrencyDialog = false
                            },
                            enabled = option != currency,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("currency_option_${option.code}"),
                        ) {
                            Text("${option.symbol}  ${option.displayName} · ${option.code}")
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showCurrencyDialog = false }) {
                    Text("取消")
                }
            },
        )
    }

}

@Composable
private fun SettingsCard(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(content = content)
    }
}

@Composable
fun ExportScopeDialog(
    dialog: ExportDialogUiState,
    onDismiss: () -> Unit,
    onExport: (ExportScope) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("选择导出范围") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = { onExport(ExportScope.RANGE) },
                    enabled = dialog.allCount > 0,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("最近 15 天全部（${dialog.allCount} 条）")
                }
                Button(
                    onClick = { onExport(ExportScope.CURRENT_DATE) },
                    enabled = dialog.dateCount > 0,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        "${shortChineseDate(dialog.date)}（${dialog.dateCount} 条）",
                    )
                }
                if (dialog.allCount == 0) {
                    Text(
                        text = "当前没有可导出的记录。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        },
    )
}

private fun errorText(error: MoneyError?): String? = when (error) {
    null -> null
    MoneyError.REQUIRED -> "请填写金额"
    MoneyError.INVALID -> "金额格式不正确"
    MoneyError.NEGATIVE_NOT_ALLOWED -> "总金额不能为负数"
    MoneyError.DECIMALS_NOT_ALLOWED -> "当前设置不允许小数"
    MoneyError.TOO_MANY_DECIMALS -> "最多保留两位小数"
    MoneyError.TOO_LARGE -> "金额超出可记录范围"
}

private val shortDateFormatter = DateTimeFormatter.ofPattern(
    "M月d日",
    Locale.SIMPLIFIED_CHINESE,
)

fun shortChineseDate(date: LocalDate): String = date.format(shortDateFormatter)
