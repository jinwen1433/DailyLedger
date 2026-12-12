package com.jw.dailyledger.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.jw.dailyledger.AppContainer
import com.jw.dailyledger.data.AppSettings
import com.jw.dailyledger.data.DailyLedger
import com.jw.dailyledger.data.LedgerCurrency
import com.jw.dailyledger.data.LedgerStore
import com.jw.dailyledger.data.LedgerWindow
import com.jw.dailyledger.data.SettingsStore
import com.jw.dailyledger.domain.Money
import com.jw.dailyledger.domain.MoneyError
import com.jw.dailyledger.domain.MoneyParseResult
import com.jw.dailyledger.export.CsvExport
import com.jw.dailyledger.export.CsvExportFile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.Duration
import java.time.LocalDate

enum class MainTab {
    HOME,
    HISTORY,
    SETTINGS,
}

enum class ExportScope {
    RANGE,
    CURRENT_DATE,
}

sealed interface LedgerUiEvent {
    data object EntrySaved : LedgerUiEvent
}

data class EntryDraft(
    val amount: String = "",
    val profit: String = "",
)

data class EntryErrors(
    val amount: MoneyError? = null,
    val profit: MoneyError? = null,
) {
    val hasErrors: Boolean
        get() = amount != null || profit != null
}

data class ExportDialogUiState(
    val allCount: Int,
    val dateCount: Int,
    val date: LocalDate,
)

data class LedgerUiState(
    val settingsLoaded: Boolean = false,
    val settings: AppSettings = AppSettings(),
    val activeTab: MainTab = MainTab.HOME,
    val today: LocalDate,
    val historyDate: LocalDate,
    val homeLedger: DailyLedger,
    val historyLedger: DailyLedger,
    val homeDraft: EntryDraft = EntryDraft(),
    val historyDraft: EntryDraft = EntryDraft(),
    val homeErrors: EntryErrors = EntryErrors(),
    val historyErrors: EntryErrors = EntryErrors(),
    val isSaving: Boolean = false,
    val exportDialog: ExportDialogUiState? = null,
    val message: String? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
class LedgerViewModel(
    private val ledgerStore: LedgerStore,
    private val settingsStore: SettingsStore,
    private val clock: Clock,
) : ViewModel() {
    private val initialDate = LocalDate.now(clock)
    private val initialHistoryDate = initialDate.minusDays(1)
    private val todayFlow = MutableStateFlow(initialDate)
    private val historyDateFlow = MutableStateFlow(initialHistoryDate)

    private val _uiState = MutableStateFlow(
        LedgerUiState(
            today = initialDate,
            historyDate = initialHistoryDate,
            homeLedger = DailyLedger(initialDate, emptyList()),
            historyLedger = DailyLedger(initialHistoryDate, emptyList()),
        ),
    )
    val uiState: StateFlow<LedgerUiState> = _uiState.asStateFlow()
    private val _events = MutableSharedFlow<LedgerUiEvent>(extraBufferCapacity = 1)
    val events: SharedFlow<LedgerUiEvent> = _events.asSharedFlow()

    init {
        viewModelScope.launch {
            settingsStore.settings.collect { newSettings ->
                _uiState.update { state ->
                    val oldSettings = state.settings
                    val drafts = if (
                        state.settingsLoaded &&
                        oldSettings.showDecimals &&
                        !newSettings.showDecimals
                    ) {
                        state.copy(
                            homeDraft = EntryDraft(
                                amount = Money.roundDraftToInteger(
                                    state.homeDraft.amount,
                                    allowNegative = false,
                                ),
                                profit = Money.roundDraftToInteger(
                                    state.homeDraft.profit,
                                    allowNegative = true,
                                ),
                            ),
                            historyDraft = EntryDraft(
                                amount = Money.roundDraftToInteger(
                                    state.historyDraft.amount,
                                    allowNegative = false,
                                ),
                                profit = Money.roundDraftToInteger(
                                    state.historyDraft.profit,
                                    allowNegative = true,
                                ),
                            ),
                        )
                    } else {
                        state
                    }
                    drafts.copy(settingsLoaded = true, settings = newSettings)
                }
            }
        }
        viewModelScope.launch {
            todayFlow.flatMapLatest(ledgerStore::observeDay).collect { ledger ->
                _uiState.update { it.copy(homeLedger = ledger) }
            }
        }
        viewModelScope.launch {
            historyDateFlow.flatMapLatest(ledgerStore::observeDay).collect { ledger ->
                _uiState.update { it.copy(historyLedger = ledger) }
            }
        }
        refreshToday()
    }

    fun refreshToday() {
        val newToday = LocalDate.now(clock)
        val state = _uiState.value
        val clampedHistoryDate = when {
            !state.historyDate.isBefore(newToday) -> newToday.minusDays(1)
            state.historyDate.isBefore(LedgerWindow.firstDay(newToday)) ->
                LedgerWindow.firstDay(newToday)
            else -> state.historyDate
        }
        todayFlow.value = newToday
        historyDateFlow.value = clampedHistoryDate
        _uiState.update {
            it.copy(today = newToday, historyDate = clampedHistoryDate)
        }
        viewModelScope.launch { ledgerStore.purgeExpired(newToday) }
    }

    fun millisUntilNextMidnight(): Long {
        val now = clock.instant()
        val nextMidnight = LocalDate.now(clock)
            .plusDays(1)
            .atStartOfDay(clock.zone)
            .toInstant()
        return Duration.between(now, nextMidnight).toMillis().coerceAtLeast(1_000L)
    }

    fun selectTab(tab: MainTab) {
        _uiState.update { it.copy(activeTab = tab, exportDialog = null) }
    }

    fun setCurrency(currency: LedgerCurrency) {
        viewModelScope.launch { settingsStore.setCurrency(currency) }
    }

    fun setShowDecimals(showDecimals: Boolean) {
        _uiState.update { state ->
            val homeDraft = if (!showDecimals) {
                EntryDraft(
                    amount = Money.roundDraftToInteger(
                        state.homeDraft.amount,
                        allowNegative = false,
                    ),
                    profit = Money.roundDraftToInteger(
                        state.homeDraft.profit,
                        allowNegative = true,
                    ),
                )
            } else {
                state.homeDraft
            }
            val historyDraft = if (!showDecimals) {
                EntryDraft(
                    amount = Money.roundDraftToInteger(
                        state.historyDraft.amount,
                        allowNegative = false,
                    ),
                    profit = Money.roundDraftToInteger(
                        state.historyDraft.profit,
                        allowNegative = true,
                    ),
                )
            } else {
                state.historyDraft
            }
            state.copy(
                settings = state.settings.copy(showDecimals = showDecimals),
                homeDraft = homeDraft,
                historyDraft = historyDraft,
            )
        }
        viewModelScope.launch { settingsStore.setShowDecimals(showDecimals) }
    }

    fun setHistoryDate(date: LocalDate) {
        val state = _uiState.value
        if (!LedgerWindow.containsHistory(date, state.today)) return
        historyDateFlow.value = date
        _uiState.update { it.copy(historyDate = date, historyErrors = EntryErrors()) }
    }

    fun onHomeAmountChange(value: String) {
        val showDecimals = _uiState.value.settings.showDecimals
        _uiState.update {
            it.copy(
                homeDraft = it.homeDraft.copy(
                    amount = Money.sanitizeInput(
                        value,
                        allowNegative = false,
                        allowDecimals = showDecimals,
                    ),
                ),
                homeErrors = it.homeErrors.copy(amount = null),
            )
        }
    }

    fun onHomeProfitChange(value: String) {
        val showDecimals = _uiState.value.settings.showDecimals
        _uiState.update {
            it.copy(
                homeDraft = it.homeDraft.copy(
                    profit = Money.sanitizeInput(
                        value,
                        allowNegative = true,
                        allowDecimals = showDecimals,
                    ),
                ),
                homeErrors = it.homeErrors.copy(profit = null),
            )
        }
    }

    fun onHistoryAmountChange(value: String) {
        val showDecimals = _uiState.value.settings.showDecimals
        _uiState.update {
            it.copy(
                historyDraft = it.historyDraft.copy(
                    amount = Money.sanitizeInput(
                        value,
                        allowNegative = false,
                        allowDecimals = showDecimals,
                    ),
                ),
                historyErrors = it.historyErrors.copy(amount = null),
            )
        }
    }

    fun onHistoryProfitChange(value: String) {
        val showDecimals = _uiState.value.settings.showDecimals
        _uiState.update {
            it.copy(
                historyDraft = it.historyDraft.copy(
                    profit = Money.sanitizeInput(
                        value,
                        allowNegative = true,
                        allowDecimals = showDecimals,
                    ),
                ),
                historyErrors = it.historyErrors.copy(profit = null),
            )
        }
    }

    fun addHomeRecord() {
        val state = _uiState.value
        addRecord(
            date = state.today,
            draft = state.homeDraft,
            showDecimals = state.settings.showDecimals,
            onErrors = { errors ->
                _uiState.update { it.copy(homeErrors = errors) }
            },
            onSuccess = { savedDraft ->
                _uiState.update {
                    it.copy(
                        homeDraft = if (it.homeDraft == savedDraft) EntryDraft() else it.homeDraft,
                        homeErrors = EntryErrors(),
                    )
                }
            },
        )
    }

    fun addHistoryRecord() {
        val state = _uiState.value
        addRecord(
            date = state.historyDate,
            draft = state.historyDraft,
            showDecimals = state.settings.showDecimals,
            onErrors = { errors ->
                _uiState.update { it.copy(historyErrors = errors) }
            },
            onSuccess = { savedDraft ->
                _uiState.update {
                    it.copy(
                        historyDraft = if (it.historyDraft == savedDraft) {
                            EntryDraft()
                        } else {
                            it.historyDraft
                        },
                        historyErrors = EntryErrors(),
                    )
                }
            },
        )
    }

    private fun addRecord(
        date: LocalDate,
        draft: EntryDraft,
        showDecimals: Boolean,
        onErrors: (EntryErrors) -> Unit,
        onSuccess: (EntryDraft) -> Unit,
    ) {
        if (_uiState.value.isSaving) return
        val totalResult = Money.parse(
            draft.amount,
            allowNegative = false,
            allowDecimals = showDecimals,
        )
        val profitResult = Money.parse(
            draft.profit,
            allowNegative = true,
            allowDecimals = showDecimals,
        )
        val errors = EntryErrors(
            amount = (totalResult as? MoneyParseResult.Failure)?.error,
            profit = (profitResult as? MoneyParseResult.Failure)?.error,
        )
        if (errors.hasErrors) {
            onErrors(errors)
            return
        }

        val total = (totalResult as MoneyParseResult.Success).minor
        val profit = (profitResult as MoneyParseResult.Success).minor
        _uiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            runCatching {
                ledgerStore.addRecord(date, total, profit)
            }.onSuccess {
                onSuccess(draft)
                _events.tryEmit(LedgerUiEvent.EntrySaved)
            }.onFailure {
                _uiState.update { state -> state.copy(message = "保存失败，请重试") }
            }
            _uiState.update { it.copy(isSaving = false) }
        }
    }

    fun updateRecord(id: Long, totalMinor: Long, profitMinor: Long) {
        viewModelScope.launch {
            runCatching {
                ledgerStore.updateRecord(id, totalMinor, profitMinor)
            }.onFailure {
                _uiState.update { state -> state.copy(message = "修改失败，请重试") }
            }
        }
    }

    fun deleteRecord(id: Long) {
        viewModelScope.launch {
            runCatching {
                ledgerStore.deleteRecord(id)
            }.onFailure {
                _uiState.update { state -> state.copy(message = "删除失败，请重试") }
            }
        }
    }

    fun clearTodayRecords() {
        val today = _uiState.value.today
        viewModelScope.launch {
            runCatching {
                ledgerStore.clearDay(today)
            }.onSuccess { deletedCount ->
                _uiState.update {
                    it.copy(
                        homeDraft = EntryDraft(),
                        homeErrors = EntryErrors(),
                        message = if (deletedCount > 0) {
                            "已清空今日 $deletedCount 条记录"
                        } else {
                            "今天没有可清空的记录"
                        },
                    )
                }
            }.onFailure {
                _uiState.update { state ->
                    state.copy(message = "清空失败，请重试")
                }
            }
        }
    }

    fun openExportDialog() {
        val state = _uiState.value
        viewModelScope.launch {
            val allCount = runCatching {
                ledgerStore.snapshot(LedgerWindow.firstDay(state.today), state.today).size
            }.getOrDefault(0)
            val dateCount = runCatching {
                ledgerStore.snapshot(state.historyDate, state.historyDate).size
            }.getOrDefault(0)
            _uiState.update {
                it.copy(
                    exportDialog = ExportDialogUiState(
                        allCount = allCount,
                        dateCount = dateCount,
                        date = state.historyDate,
                    ),
                )
            }
        }
    }

    fun dismissExportDialog() {
        _uiState.update { it.copy(exportDialog = null) }
    }

    suspend fun buildExport(scope: ExportScope): CsvExportFile? {
        val state = _uiState.value
        val currency = state.settings.currency ?: return null
        val (firstDate, lastDate) = when (scope) {
            ExportScope.RANGE -> LedgerWindow.firstDay(state.today) to state.today
            ExportScope.CURRENT_DATE -> state.historyDate to state.historyDate
        }
        val entries = ledgerStore.snapshot(firstDate, lastDate)
        return CsvExport.build(entries, currency, firstDate, lastDate)
    }

    fun consumeMessage() {
        _uiState.update { it.copy(message = null) }
    }

    class Factory(
        private val container: AppContainer,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            LedgerViewModel(
                ledgerStore = container.ledgerStore,
                settingsStore = container.settingsStore,
                clock = container.appClock,
            ) as T
    }
}
