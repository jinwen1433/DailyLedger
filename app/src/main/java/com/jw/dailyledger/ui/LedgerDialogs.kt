package com.jw.dailyledger.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.jw.dailyledger.data.LedgerCurrency
import com.jw.dailyledger.data.SaleEntry
import com.jw.dailyledger.domain.Money
import com.jw.dailyledger.domain.MoneyError
import com.jw.dailyledger.domain.MoneyParseResult

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun EditSaleDialog(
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
    var amountError by remember(entry.id) { mutableStateOf<MoneyError?>(null) }
    var profitError by remember(entry.id) { mutableStateOf<MoneyError?>(null) }
    val keyboardType = if (showDecimals) KeyboardType.Decimal else KeyboardType.Number
    val roundingWarning = !showDecimals && entry.hasFractionalAmount
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val profitFocusRequester = remember { FocusRequester() }

    LedgerSheet(
        title = "编辑销售记录",
        sheetTag = "edit_sheet",
        cancelTag = "edit_cancel",
        actionLabel = if (roundingWarning) "取整并保存" else "保存更改",
        actionTag = "edit_save",
        onDismiss = onDismiss,
        onAction = {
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
                focusManager.clearFocus()
                keyboardController?.hide()
                onSave(
                    (parsedAmount as MoneyParseResult.Success).minor,
                    (parsedProfit as MoneyParseResult.Success).minor,
                )
            }
        },
    ) {
        Text(
            text = "修改金额和利润后，当天汇总会同步更新。",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(16.dp))
        EditMoneyGroup(
            amount = amount,
            profit = profit,
            currency = currency,
            keyboardType = keyboardType,
            amountError = amountError,
            profitError = profitError,
            profitFocusRequester = profitFocusRequester,
            onAmountChange = {
                amount = Money.sanitizeInput(
                    it,
                    allowNegative = false,
                    allowDecimals = showDecimals,
                )
                amountError = null
            },
            onProfitChange = {
                profit = Money.sanitizeInput(
                    it,
                    allowNegative = true,
                    allowDecimals = showDecimals,
                )
                profitError = null
            },
            onDone = {
                focusManager.clearFocus()
                keyboardController?.hide()
            },
        )

        if (roundingWarning) {
            Spacer(Modifier.height(14.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.errorContainer,
            ) {
                Text(
                    text = "原记录包含小数。保存后会永久取整，重新开启小数也无法恢复这部分金额。",
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LedgerSheet(
    title: String,
    sheetTag: String,
    cancelTag: String,
    actionLabel: String? = null,
    actionTag: String? = null,
    onDismiss: () -> Unit,
    onAction: (() -> Unit)? = null,
    destructive: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val useStackedHeader = LocalDensity.current.fontScale >= 1.6f
    val dismiss = {
        focusManager.clearFocus()
        keyboardController?.hide()
        onDismiss()
    }

    ModalBottomSheet(
        onDismissRequest = dismiss,
        sheetState = sheetState,
        sheetMaxWidth = 620.dp,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = 0.dp,
        scrimColor = Color.Black.copy(alpha = 0.32f),
        dragHandle = null,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .testTag(sheetTag),
        ) {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp)
                    .size(width = 36.dp, height = 5.dp)
                    .background(
                        color = MaterialTheme.colorScheme.outlineVariant,
                        shape = RoundedCornerShape(percent = 50),
                    )
                    .align(Alignment.CenterHorizontally),
            )

            SheetHeader(
                title = title,
                cancelTag = cancelTag,
                useStackedHeader = useStackedHeader,
                onDismiss = dismiss,
            )

            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
                content = content,
            )
            Spacer(Modifier.height(20.dp))

            if (actionLabel != null && actionTag != null && onAction != null) {
                Button(
                    onClick = onAction,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .height(54.dp)
                        .testTag(actionTag),
                    shape = RoundedCornerShape(16.dp),
                    colors = if (destructive) {
                        ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError,
                        )
                    } else {
                        ButtonDefaults.buttonColors()
                    },
                ) {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun SheetHeader(
    title: String,
    cancelTag: String,
    useStackedHeader: Boolean,
    onDismiss: () -> Unit,
) {
    if (useStackedHeader) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag(cancelTag),
            ) {
                Text("取消")
            }
            Text(
                text = title,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 8.dp),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
        }
    } else {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(horizontal = 8.dp),
        ) {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .heightIn(min = 48.dp)
                    .testTag(cancelTag),
            ) {
                Text("取消")
            }
            Text(
                text = title,
                modifier = Modifier.align(Alignment.Center),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun EditMoneyGroup(
    amount: String,
    profit: String,
    currency: LedgerCurrency,
    keyboardType: KeyboardType,
    amountError: MoneyError?,
    profitError: MoneyError?,
    profitFocusRequester: FocusRequester,
    onAmountChange: (String) -> Unit,
    onProfitChange: (String) -> Unit,
    onDone: () -> Unit,
) {
    val focusManager = LocalFocusManager.current
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val inputStyle = MaterialTheme.typography.titleMedium.copy(
        color = MaterialTheme.colorScheme.onSurface,
        textAlign = TextAlign.End,
        fontFeatureSettings = "tnum",
    )
    val valueColumnWidth = with(density) {
        maxOf(
            textMeasurer.measure(AnnotatedString(amount.ifEmpty { "0" }), inputStyle).size.width,
            textMeasurer.measure(AnnotatedString(profit.ifEmpty { "0" }), inputStyle).size.width,
        ).toDp()
    }.plus(4.dp).coerceIn(48.dp, 160.dp)
    var amountFocused by remember { mutableStateOf(false) }
    var profitFocused by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column {
            Column(
                modifier = Modifier.background(
                    if (amountFocused) {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.06f)
                    } else {
                        Color.Transparent
                    },
                ),
            ) {
                EditMoneyField(
                    label = "总金额",
                    value = amount,
                    currencySymbol = currency.symbol,
                    keyboardType = keyboardType,
                    imeAction = ImeAction.Next,
                    focused = amountFocused,
                    error = amountError,
                    onValueChange = onAmountChange,
                    onFocusChanged = { amountFocused = it },
                    keyboardActions = KeyboardActions(
                        onNext = { profitFocusRequester.requestFocus() },
                    ),
                    valueColumnWidth = valueColumnWidth,
                    inputStyle = inputStyle,
                    fieldModifier = Modifier.testTag("edit_total_input"),
                )
                EditFieldError(amountError)
            }
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 16.dp),
                color = MaterialTheme.colorScheme.outlineVariant,
            )
            Column(
                modifier = Modifier.background(
                    if (profitFocused) {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.06f)
                    } else {
                        Color.Transparent
                    },
                ),
            ) {
                EditMoneyField(
                    label = "利润",
                    value = profit,
                    currencySymbol = currency.symbol,
                    keyboardType = keyboardType,
                    imeAction = ImeAction.Done,
                    focused = profitFocused,
                    error = profitError,
                    onValueChange = onProfitChange,
                    onFocusChanged = { profitFocused = it },
                    keyboardActions = KeyboardActions(
                        onDone = {
                            focusManager.clearFocus()
                            onDone()
                        },
                    ),
                    valueColumnWidth = valueColumnWidth,
                    inputStyle = inputStyle,
                    fieldModifier = Modifier
                        .focusRequester(profitFocusRequester)
                        .testTag("edit_profit_input"),
                )
                EditFieldError(profitError)
            }
        }
    }
}

@Composable
private fun EditMoneyField(
    label: String,
    value: String,
    currencySymbol: String,
    keyboardType: KeyboardType,
    imeAction: ImeAction,
    focused: Boolean,
    error: MoneyError?,
    onValueChange: (String) -> Unit,
    onFocusChanged: (Boolean) -> Unit,
    keyboardActions: KeyboardActions,
    valueColumnWidth: androidx.compose.ui.unit.Dp,
    inputStyle: androidx.compose.ui.text.TextStyle,
    fieldModifier: Modifier = Modifier,
) {
    val errorMessage = editErrorText(error)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = currencySymbol,
                style = MaterialTheme.typography.bodyLarge,
                color = if (focused) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier
                    .width(valueColumnWidth)
                    .then(fieldModifier)
                    .onFocusChanged { onFocusChanged(it.isFocused) }
                    .semantics {
                        contentDescription = label
                        if (errorMessage != null) error(errorMessage)
                    },
                singleLine = true,
                textStyle = inputStyle,
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                keyboardOptions = KeyboardOptions(
                    keyboardType = keyboardType,
                    imeAction = imeAction,
                ),
                keyboardActions = keyboardActions,
            )
        }
    }
}

@Composable
private fun EditFieldError(error: MoneyError?) {
    val message = editErrorText(error) ?: return
    Text(
        text = message,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.error,
        textAlign = TextAlign.End,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DeleteSaleDialog(
    entry: SaleEntry,
    currency: LedgerCurrency,
    showDecimals: Boolean,
    onDismiss: () -> Unit,
    onDelete: () -> Unit,
) {
    LedgerSheet(
        title = "删除销售记录",
        sheetTag = "delete_sheet",
        cancelTag = "delete_cancel",
        actionLabel = "删除记录",
        actionTag = "delete_confirm",
        onDismiss = onDismiss,
        onAction = onDelete,
        destructive = true,
    ) {
        Text(
            text = "删除后无法恢复，并从当天汇总中移除。",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(16.dp))
        ReadOnlyMoneyGroup(
            entry = entry,
            currency = currency,
            showDecimals = showDecimals,
        )
    }
}

@Composable
private fun ReadOnlyMoneyGroup(
    entry: SaleEntry,
    currency: LedgerCurrency,
    showDecimals: Boolean,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("delete_summary"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column {
            ReadOnlyMoneyRow(
                label = "总金额",
                value = Money.formatDisplay(entry.totalMinor, currency, showDecimals),
                valueTag = "delete_total_value",
            )
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 16.dp),
                color = MaterialTheme.colorScheme.outlineVariant,
            )
            ReadOnlyMoneyRow(
                label = "利润",
                value = Money.formatDisplay(entry.profitMinor, currency, showDecimals),
                valueTag = "delete_profit_value",
            )
        }
    }
}

@Composable
private fun ReadOnlyMoneyRow(
    label: String,
    value: String,
    valueTag: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            modifier = Modifier.testTag(valueTag),
            style = MaterialTheme.typography.titleMedium.copy(
                fontFeatureSettings = "tnum",
            ),
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.End,
        )
    }
}

private fun editErrorText(error: MoneyError?): String? = when (error) {
    null -> null
    MoneyError.REQUIRED -> "请填写金额"
    MoneyError.INVALID -> "金额格式不正确"
    MoneyError.NEGATIVE_NOT_ALLOWED -> "总金额不能为负数"
    MoneyError.DECIMALS_NOT_ALLOWED -> "当前设置不允许小数"
    MoneyError.TOO_MANY_DECIMALS -> "最多保留两位小数"
    MoneyError.TOO_LARGE -> "金额超出可记录范围"
}
