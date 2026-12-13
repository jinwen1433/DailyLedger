package com.jw.dailyledger

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.jw.dailyledger.data.AppSettings
import com.jw.dailyledger.data.DailyLedger
import com.jw.dailyledger.data.LedgerCurrency
import com.jw.dailyledger.data.SaleEntry
import com.jw.dailyledger.ui.LedgerUiState
import com.jw.dailyledger.ui.ExportDialogUiState
import com.jw.dailyledger.ui.ExportScope
import com.jw.dailyledger.ui.ExportScopeDialog
import com.jw.dailyledger.ui.SettingsScreen
import com.jw.dailyledger.ui.theme.DailyLedgerTheme
import java.time.Instant
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SettingsScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun settingsShowsGroupedRowsAndCurrentValues() {
        setSettingsContent()

        composeRule.onNodeWithText("显示").assertIsDisplayed()
        composeRule.onNodeWithText("数据").assertIsDisplayed()
        composeRule.onNodeWithText("显示小数").assertIsDisplayed()
        composeRule.onNodeWithText("当前货币").assertIsDisplayed()
        composeRule.onNodeWithText("导出 CSV").assertIsDisplayed()
        composeRule.onNodeWithText("数据保留").assertIsDisplayed()
        composeRule.onNodeWithText("15 天").assertIsDisplayed()
        composeRule.onNodeWithText("¥ CNY").assertIsDisplayed()
    }

    @Test
    fun settingsActionsOpenOrDispatchTheirCallbacks() {
        var toggled: Boolean? = null
        var exported = false

        setSettingsContent(
            onShowDecimalsChange = { toggled = it },
            onExportClick = { exported = true },
        )

        composeRule.onNodeWithTag("show_decimals_switch").performClick()
        composeRule.onNodeWithTag("export_csv_button").performClick()

        composeRule.runOnIdle {
            assertEquals(true, toggled)
            assertTrue(exported)
        }
    }

    @Test
    fun currencyRowOpensPickerAndDispatchesSelection() {
        var selectedCurrency: LedgerCurrency? = null

        setSettingsContent(onCurrencyChange = { selectedCurrency = it })

        composeRule.onNodeWithTag("change_currency_button").performClick()
        composeRule.onNodeWithText("切换货币").assertIsDisplayed()
        composeRule.onNodeWithTag("currency_option_USD").performClick()

        composeRule.runOnIdle {
            assertEquals(LedgerCurrency.USD, selectedCurrency)
        }
    }

    @Test
    fun clearTodayRequiresThreeTaps() {
        var cleared = false
        setSettingsContent(
            entries = listOf(testEntry),
            onClearToday = { cleared = true },
        )

        composeRule.onNodeWithTag("clear_today_button").performClick()
        composeRule.onNodeWithText("再点击 2 次").assertIsDisplayed()
        composeRule.runOnIdle { assertFalse(cleared) }

        composeRule.onNodeWithTag("clear_today_button").performClick()
        composeRule.onNodeWithText("最后点击 1 次").assertIsDisplayed()
        composeRule.runOnIdle { assertFalse(cleared) }

        composeRule.onNodeWithTag("clear_today_button").performClick()
        composeRule.runOnIdle { assertTrue(cleared) }
    }

    @Test
    fun clearTodayIsDisabledWithoutEntries() {
        setSettingsContent()

        composeRule.onNodeWithTag("clear_today_button").assertIsNotEnabled()
        composeRule.onNodeWithText("暂无记录").assertIsDisplayed()
    }

    @Test
    fun exportScopeSheetDispatchesSelectedScope() {
        var selectedScope: ExportScope? = null
        composeRule.setContent {
            DailyLedgerTheme {
                ExportScopeDialog(
                    dialog = ExportDialogUiState(
                        allCount = 3,
                        dateCount = 1,
                        date = LocalDate.of(2026, 12, 12),
                    ),
                    onDismiss = {},
                    onExport = { selectedScope = it },
                )
            }
        }

        composeRule.onNodeWithTag("export_scope_range").assertIsDisplayed()
        composeRule.onNodeWithTag("export_scope_date").assertIsDisplayed()
        composeRule.onNodeWithTag("export_scope_range").performClick()

        composeRule.runOnIdle {
            assertEquals(ExportScope.RANGE, selectedScope)
        }
    }

    private fun setSettingsContent(
        entries: List<SaleEntry> = emptyList(),
        onShowDecimalsChange: (Boolean) -> Unit = {},
        onCurrencyChange: (LedgerCurrency) -> Unit = {},
        onExportClick: () -> Unit = {},
        onClearToday: () -> Unit = {},
    ) {
        val today = LocalDate.of(2026, 12, 13)
        val state = LedgerUiState(
            settingsLoaded = true,
            settings = AppSettings(
                currency = LedgerCurrency.CNY,
                showDecimals = false,
            ),
            today = today,
            historyDate = today.minusDays(1),
            homeLedger = DailyLedger(today, entries),
            historyLedger = DailyLedger(today.minusDays(1), emptyList()),
        )

        composeRule.setContent {
            DailyLedgerTheme {
                SettingsScreen(
                    state = state,
                    contentBottomPadding = 96.dp,
                    onShowDecimalsChange = onShowDecimalsChange,
                    onCurrencyChange = onCurrencyChange,
                    onExportClick = onExportClick,
                    onClearToday = onClearToday,
                )
            }
        }
    }

    private val testEntry = SaleEntry(
        id = 1L,
        businessDate = LocalDate.of(2026, 12, 13),
        totalMinor = 1_000L,
        profitMinor = 200L,
        createdAt = Instant.parse("2026-12-13T12:00:00Z"),
    )
}
