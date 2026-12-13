package com.jw.dailyledger

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.jw.dailyledger.data.LedgerCurrency
import com.jw.dailyledger.data.SaleEntry
import com.jw.dailyledger.ui.DeleteSaleDialog
import com.jw.dailyledger.ui.EditSaleDialog
import com.jw.dailyledger.ui.theme.DailyLedgerTheme
import java.time.Instant
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LedgerDialogTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val entry = SaleEntry(
        id = 7L,
        businessDate = LocalDate.of(2026, 12, 13),
        totalMinor = 11_100L,
        profitMinor = 5_000L,
        createdAt = Instant.parse("2026-12-13T12:00:00Z"),
    )

    @Test
    fun editSheetPrefillsAndSavesValidatedValues() {
        var savedTotal: Long? = null
        var savedProfit: Long? = null

        composeRule.setContent {
            DailyLedgerTheme {
                EditSaleDialog(
                    entry = entry,
                    currency = LedgerCurrency.BRL,
                    showDecimals = false,
                    onDismiss = {},
                    onSave = { total, profit ->
                        savedTotal = total
                        savedProfit = profit
                    },
                )
            }
        }

        composeRule.onNodeWithTag("edit_sheet").assertIsDisplayed()
        composeRule.onNodeWithText("编辑销售记录").assertIsDisplayed()
        composeRule.onNodeWithTag("edit_total_input").performTextClearance()
        composeRule.onNodeWithTag("edit_total_input").performTextInput("250")
        composeRule.onNodeWithTag("edit_profit_input").performTextClearance()
        composeRule.onNodeWithTag("edit_profit_input").performTextInput("75")
        composeRule.onNodeWithTag("edit_save").performClick()

        composeRule.runOnIdle {
            assertEquals(25_000L, savedTotal)
            assertEquals(7_500L, savedProfit)
        }
    }

    @Test
    fun editSheetKeepsInvalidValueOpenAndShowsInlineError() {
        var savedTotal: Long? = null

        composeRule.setContent {
            DailyLedgerTheme {
                EditSaleDialog(
                    entry = entry,
                    currency = LedgerCurrency.BRL,
                    showDecimals = false,
                    onDismiss = {},
                    onSave = { total, _ -> savedTotal = total },
                )
            }
        }

        composeRule.onNodeWithTag("edit_total_input").performTextClearance()
        composeRule.onNodeWithTag("edit_save").performClick()

        composeRule.onNodeWithText("请填写金额").assertIsDisplayed()
        composeRule.onNodeWithTag("edit_sheet").assertIsDisplayed()
        composeRule.runOnIdle { assertNull(savedTotal) }
    }

    @Test
    fun editSheetShowsRoundingWarningForFractionalRecord() {
        val fractionalEntry = entry.copy(totalMinor = 11_167L)

        composeRule.setContent {
            DailyLedgerTheme {
                EditSaleDialog(
                    entry = fractionalEntry,
                    currency = LedgerCurrency.BRL,
                    showDecimals = false,
                    onDismiss = {},
                    onSave = { _, _ -> },
                )
            }
        }

        composeRule.onNodeWithText(
            "原记录包含小数。保存后会永久取整，重新开启小数也无法恢复这部分金额。",
        ).assertIsDisplayed()
        composeRule.onNodeWithText("取整并保存").assertIsDisplayed()
    }

    @Test
    fun deleteAlertMakesAmountProminentAndCancelDoesNotDelete() {
        var dismissed = false
        var deleted = false

        composeRule.setContent {
            DailyLedgerTheme {
                DeleteSaleDialog(
                    entry = entry,
                    currency = LedgerCurrency.BRL,
                    showDecimals = false,
                    onDismiss = { dismissed = true },
                    onDelete = { deleted = true },
                )
            }
        }

        composeRule.onNodeWithTag("delete_sheet").assertIsDisplayed()
        composeRule.onNodeWithText("R$111").assertIsDisplayed()
        composeRule.onNodeWithText("R$50").assertIsDisplayed()
        composeRule.onNodeWithTag("delete_cancel").performClick()

        composeRule.runOnIdle {
            assertTrue(dismissed)
            assertFalse(deleted)
        }
    }

    @Test
    fun deleteAlertConfirmsDestructiveAction() {
        var deleted = false

        composeRule.setContent {
            DailyLedgerTheme {
                DeleteSaleDialog(
                    entry = entry,
                    currency = LedgerCurrency.BRL,
                    showDecimals = false,
                    onDismiss = {},
                    onDelete = { deleted = true },
                )
            }
        }

        composeRule.onNodeWithTag("delete_confirm").performClick()
        composeRule.runOnIdle { assertTrue(deleted) }
    }
}
