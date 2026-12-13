package com.jw.dailyledger.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.Numbers
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.jw.dailyledger.data.LedgerCurrency
import kotlinx.coroutines.delay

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
    val entryCount = state.homeLedger.entries.size
    var showCurrencyDialog by remember { mutableStateOf(false) }
    var clearTapCount by remember { mutableStateOf(0) }

    LaunchedEffect(clearTapCount) {
        if (clearTapCount in 1..2) {
            delay(2_500)
            clearTapCount = 0
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("settings_screen"),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxHeight()
                .widthIn(max = 680.dp)
                .fillMaxWidth(),
            contentPadding = PaddingValues(
                start = 20.dp,
                top = 18.dp,
                end = 20.dp,
                bottom = contentBottomPadding,
            ),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            item {
                PageHeader(title = "设置")
            }

            item {
                SettingsSection(
                    title = "显示",
                    footer = "关闭后仅录入整数；切换货币只改变符号，不换算金额。",
                ) {
                    SettingsRow(
                        title = "显示小数",
                        icon = Icons.Rounded.Numbers,
                        onClick = {
                            onShowDecimalsChange(!state.settings.showDecimals)
                        },
                    ) {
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
                    SettingsDivider()
                    SettingsRow(
                        title = "当前货币",
                        icon = Icons.Rounded.CurrencyExchange,
                        onClick = { showCurrencyDialog = true },
                        testTag = "change_currency_button",
                    ) {
                        SettingsValue("${currency.symbol} ${currency.code}")
                        SettingsChevron()
                    }
                }
            }

            item {
                SettingsSection(
                    title = "数据",
                    footer = "CSV 使用两位精度；记录在本机保留 15 天。",
                ) {
                    SettingsRow(
                        title = "导出 CSV",
                        icon = Icons.Rounded.IosShare,
                        onClick = onExportClick,
                        testTag = "export_csv_button",
                    ) {
                        SettingsChevron()
                    }
                    SettingsDivider()
                    SettingsRow(
                        title = "数据保留",
                        icon = Icons.Rounded.Schedule,
                    ) {
                        SettingsValue("15 天")
                    }
                }
            }

            item {
                SettingsSection(
                    footer = "只删除今天录入的 $entryCount 条销售记录，其他日期不受影响。",
                ) {
                    SettingsRow(
                        title = "清空当日数据",
                        icon = Icons.Rounded.DeleteOutline,
                        destructive = true,
                        enabled = entryCount > 0,
                        onClick = {
                            if (clearTapCount >= 2) {
                                clearTapCount = 0
                                onClearToday()
                            } else {
                                clearTapCount++
                            }
                        },
                        testTag = "clear_today_button",
                    ) {
                        SettingsValue(
                            value = when {
                                entryCount == 0 -> "暂无记录"
                                clearTapCount == 1 -> "再点击 2 次"
                                clearTapCount == 2 -> "最后点击 1 次"
                                else -> "连续点击 3 次"
                            },
                            color = if (entryCount > 0) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                            },
                        )
                    }
                }
            }

            item {
                Text(
                    text = "所有记录仅保存在当前设备。",
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }

    if (showCurrencyDialog) {
        CurrencyPickerSheet(
            currency = currency,
            onDismiss = { showCurrencyDialog = false },
            onSelect = { option ->
                onCurrencyChange(option)
                showCurrencyDialog = false
            },
        )
    }
}

@Composable
private fun CurrencyPickerSheet(
    currency: LedgerCurrency,
    onDismiss: () -> Unit,
    onSelect: (LedgerCurrency) -> Unit,
) {
    LedgerSheet(
        title = "切换货币",
        sheetTag = "currency_sheet",
        cancelTag = "currency_sheet_cancel",
        onDismiss = onDismiss,
    ) {
        SettingsChoiceGroup {
            LedgerCurrency.entries.forEachIndexed { index, option ->
                SettingsChoiceRow(
                    title = option.displayName,
                    detail = "${option.symbol} ${option.code}",
                    selected = option == currency,
                    enabled = option != currency,
                    testTag = "currency_option_${option.code}",
                    leading = {
                        Text(
                            text = option.symbol,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    },
                    onClick = { onSelect(option) },
                )
                if (index < LedgerCurrency.entries.lastIndex) {
                    SettingsDivider()
                }
            }
        }
    }
}

@Composable
fun ExportScopeDialog(
    dialog: ExportDialogUiState,
    onDismiss: () -> Unit,
    onExport: (ExportScope) -> Unit,
) {
    LedgerSheet(
        title = "导出 CSV",
        sheetTag = "export_scope_sheet",
        cancelTag = "export_scope_cancel",
        onDismiss = onDismiss,
    ) {
        SettingsChoiceGroup {
            SettingsChoiceRow(
                title = "最近 15 天",
                detail = "${dialog.allCount} 条",
                enabled = dialog.allCount > 0,
                testTag = "export_scope_range",
                leading = {
                    Icon(
                        imageVector = Icons.Rounded.DateRange,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                },
                onClick = { onExport(ExportScope.RANGE) },
            )
            SettingsDivider()
            SettingsChoiceRow(
                title = shortChineseDate(dialog.date),
                detail = "${dialog.dateCount} 条",
                enabled = dialog.dateCount > 0,
                testTag = "export_scope_date",
                leading = {
                    Icon(
                        imageVector = Icons.Rounded.Today,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                },
                onClick = { onExport(ExportScope.CURRENT_DATE) },
            )
        }
        if (dialog.allCount == 0) {
            Spacer(Modifier.height(12.dp))
            Text(
                text = "当前没有可导出的记录。",
                modifier = Modifier.padding(horizontal = 4.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SettingsChoiceGroup(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
        ),
    ) {
        Column(content = content)
    }
}

@Composable
private fun SettingsChoiceRow(
    title: String,
    detail: String,
    selected: Boolean = false,
    enabled: Boolean = true,
    testTag: String,
    leading: @Composable () -> Unit,
    onClick: () -> Unit,
) {
    val background = if (selected) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
    } else {
        Color.Transparent
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(background)
            .clickable(
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .heightIn(min = 56.dp)
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(28.dp),
            contentAlignment = Alignment.Center,
        ) {
            leading()
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = title,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            color = if (enabled) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
            },
        )
        SettingsValue(
            value = detail,
            color = if (enabled || selected) {
                MaterialTheme.colorScheme.onSurfaceVariant
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
            },
        )
        if (selected) {
            Spacer(Modifier.width(8.dp))
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = "已选择",
                modifier = Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun SettingsSection(
    footer: String,
    modifier: Modifier = Modifier,
    title: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        if (title != null) {
            Text(
                text = title,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(7.dp))
        }
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(
                1.dp,
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
            ),
        ) {
            Column(content = content)
        }
        Text(
            text = footer,
            modifier = Modifier.padding(start = 16.dp, top = 8.dp, end = 16.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun SettingsRow(
    title: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    destructive: Boolean = false,
    onClick: (() -> Unit)? = null,
    testTag: String? = null,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    val accent = if (destructive) {
        MaterialTheme.colorScheme.error
    } else {
        MaterialTheme.colorScheme.primary
    }
    val contentColor = if (destructive) {
        MaterialTheme.colorScheme.error
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val effectiveContentColor = contentColor.copy(alpha = if (enabled) 1f else 0.38f)
    val taggedModifier = if (testTag == null) modifier else modifier.testTag(testTag)
    val clickModifier = if (onClick != null) {
        Modifier.clickable(
            enabled = enabled,
            role = Role.Button,
            onClick = onClick,
        )
    } else {
        Modifier
    }

    Row(
        modifier = taggedModifier
            .fillMaxWidth()
            .then(clickModifier)
            .heightIn(min = 56.dp)
            .padding(horizontal = 16.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SettingsIcon(
            icon = icon,
            accent = accent,
            enabled = enabled,
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = title,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            color = effectiveContentColor,
        )
        Spacer(Modifier.width(8.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            content = trailing,
        )
    }
}

@Composable
private fun SettingsIcon(
    icon: ImageVector,
    accent: Color,
    enabled: Boolean,
) {
    Surface(
        modifier = Modifier.size(28.dp),
        shape = RoundedCornerShape(8.dp),
        color = accent.copy(alpha = if (enabled) 0.12f else 0.06f),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = accent.copy(alpha = if (enabled) 1f else 0.4f),
            )
        }
    }
}

@Composable
private fun SettingsValue(
    value: String,
    color: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    Text(
        text = value,
        style = MaterialTheme.typography.bodyMedium,
        color = color,
        maxLines = 1,
        textAlign = TextAlign.End,
    )
}

@Composable
private fun SettingsChevron() {
    Icon(
        imageVector = Icons.Rounded.ChevronRight,
        contentDescription = null,
        modifier = Modifier.size(18.dp),
        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.58f),
    )
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 56.dp),
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
    )
}
