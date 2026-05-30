package com.example.myitems.ui.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myitems.data.DataRepository
import com.example.myitems.data.Item
import com.example.myitems.data.ItemStatus
import com.example.myitems.data.WishItem
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class SortOption(val displayName: String) {
  DEFAULT("默认"),
  PRICE("价格"),
  DAILY_COST("日均"),
  DAYS_USED("天数")
}

enum class SyncState {
  IDLE,
  CONNECTING,
  AUTHENTICATING,
  SYNCING,
  SUCCESS,
  ERROR
}

sealed interface MainScreenUiState {
  object Loading : MainScreenUiState
  data class Error(val throwable: Throwable) : MainScreenUiState
  data class Success(
    val items: List<Item>,
    val totalAssets: Double,
    val dailyAverage: Double,
    val activeCount: Int,
    val retiredCount: Int,
    val soldCount: Int,
    val wishes: List<WishItem>,
    val wishBudgetSum: Double,
    val wishFulfilledCount: Int,
    val activeCategory: String,
    val activeStatusFilter: String,
    val sortBy: SortOption,
    val isEnglish: Boolean,
    val isDarkTheme: Boolean,
    val syncState: SyncState
  ) : MainScreenUiState
}

class MainScreenViewModel(private val dataRepository: DataRepository) : ViewModel() {

  private val _activeCategory = MutableStateFlow("全部")
  val activeCategory = _activeCategory.asStateFlow()

  private val _activeStatusFilter = MutableStateFlow("全部")
  val activeStatusFilter = _activeStatusFilter.asStateFlow()

  private val _sortBy = MutableStateFlow(SortOption.DEFAULT)
  val sortBy = _sortBy.asStateFlow()

  private val _isEnglish = MutableStateFlow(dataRepository.isEnglish())
  val isEnglish = _isEnglish.asStateFlow()

  private val _isDarkTheme = MutableStateFlow(dataRepository.isDarkTheme())
  val isDarkTheme = _isDarkTheme.asStateFlow()

  private val _syncState = MutableStateFlow(SyncState.IDLE)
  val syncState = _syncState.asStateFlow()

  val uiState: StateFlow<MainScreenUiState> = combine(
    dataRepository.items,
    dataRepository.wishes,
    _activeCategory,
    _activeStatusFilter,
    _sortBy,
    _isEnglish,
    _isDarkTheme,
    _syncState
  ) { flows ->
    val itemsList = flows[0] as List<Item>
    val wishesList = flows[1] as List<WishItem>
    val category = flows[2] as String
    val statusFilter = flows[3] as String
    val sortOpt = flows[4] as SortOption
    val english = flows[5] as Boolean
    val dark = flows[6] as Boolean
    val sync = flows[7] as SyncState
    try {
      // 1. Calculate overall stats based on the total list
      val activeItems = itemsList.filter { it.status == ItemStatus.ACTIVE }
      val retiredItems = itemsList.filter { it.status == ItemStatus.RETIRED }
      val soldItems = itemsList.filter { it.status == ItemStatus.SOLD }

      val totalAssets = itemsList.sumOf { it.price }
      val dailyAverage = activeItems.sumOf { it.dailyCost() }

      val activeCount = activeItems.size
      val retiredCount = retiredItems.size
      val soldCount = soldItems.size

      // 2. Wishlist Stats
      val wishBudgetSum = wishesList.sumOf { it.price }
      val wishFulfilledCount = wishesList.count { it.isFulfilled }

      // 3. Filter items
      var filteredItems = itemsList
      if (category != "全部") {
        filteredItems = filteredItems.filter { it.category == category }
      }
      if (statusFilter != "全部") {
        val statusEnum = when (statusFilter) {
          "服役中" -> ItemStatus.ACTIVE
          "已退役" -> ItemStatus.RETIRED
          "已卖出" -> ItemStatus.SOLD
          else -> null
        }
        if (statusEnum != null) {
          filteredItems = filteredItems.filter { it.status == statusEnum }
        }
      }

      // 4. Sort items
      val sortedItems = when (sortOpt) {
        SortOption.DEFAULT -> filteredItems.sortedByDescending { it.purchaseDate }
        SortOption.PRICE -> filteredItems.sortedByDescending { it.price }
        SortOption.DAILY_COST -> filteredItems.sortedByDescending { it.dailyCost() }
        SortOption.DAYS_USED -> filteredItems.sortedByDescending { it.usedDays() }
      }

      MainScreenUiState.Success(
        items = sortedItems,
        totalAssets = totalAssets,
        dailyAverage = dailyAverage,
        activeCount = activeCount,
        retiredCount = retiredCount,
        soldCount = soldCount,
        wishes = wishesList,
        wishBudgetSum = wishBudgetSum,
        wishFulfilledCount = wishFulfilledCount,
        activeCategory = category,
        activeStatusFilter = statusFilter,
        sortBy = sortOpt,
        isEnglish = english,
        isDarkTheme = dark,
        syncState = sync
      )
    } catch (e: Exception) {
      android.util.Log.e("MyItems", "Exception in combine uiState", e)
      MainScreenUiState.Error(e)
    }
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), MainScreenUiState.Loading)

  fun selectCategory(category: String) {
    _activeCategory.value = category
  }

  fun selectStatusFilter(filter: String) {
    _activeStatusFilter.value = filter
  }

  fun selectSortOption(sortOption: SortOption) {
    _sortBy.value = sortOption
  }

  // Language Preference Switcher
  fun setLanguage(isEnglish: Boolean) {
    dataRepository.setEnglish(isEnglish)
    _isEnglish.value = isEnglish
  }

  // Theme Preference Switcher
  fun setTheme(isDarkTheme: Boolean) {
    dataRepository.setDarkTheme(isDarkTheme)
    _isDarkTheme.value = isDarkTheme
  }

  // Items CRUD
  fun addItem(item: Item) {
    viewModelScope.launch {
      dataRepository.addItem(item)
    }
  }

  fun updateItem(item: Item) {
    viewModelScope.launch {
      dataRepository.updateItem(item)
    }
  }

  fun deleteItem(id: String) {
    viewModelScope.launch {
      dataRepository.deleteItem(id)
    }
  }

  // Wishes CRUD
  fun addWish(wish: WishItem) {
    viewModelScope.launch {
      dataRepository.addWish(wish)
    }
  }

  fun updateWish(wish: WishItem) {
    viewModelScope.launch {
      dataRepository.updateWish(wish)
    }
  }

  fun deleteWish(id: String) {
    viewModelScope.launch {
      dataRepository.deleteWish(id)
    }
  }

  fun clearAllData() {
    viewModelScope.launch {
      dataRepository.clearAllData()
    }
  }

  // Local copy/paste helpers
  fun exportData(): String = dataRepository.exportDataAsJsonString()

  fun importData(jsonStr: String) {
    viewModelScope.launch {
      dataRepository.importDataFromJsonString(jsonStr)
    }
  }

  // Google Drive Simulation Flow
  fun backupToGoogleDrive() {
    viewModelScope.launch {
      _syncState.value = SyncState.CONNECTING
      delay(800)
      _syncState.value = SyncState.AUTHENTICATING
      delay(800)
      _syncState.value = SyncState.SYNCING
      delay(800)
      val result = dataRepository.backupToGoogleDrive()
      _syncState.value = if (result) SyncState.SUCCESS else SyncState.ERROR
      delay(1200)
      _syncState.value = SyncState.IDLE
    }
  }

  fun restoreFromGoogleDrive() {
    viewModelScope.launch {
      _syncState.value = SyncState.CONNECTING
      delay(800)
      _syncState.value = SyncState.AUTHENTICATING
      delay(800)
      _syncState.value = SyncState.SYNCING
      delay(800)
      val result = dataRepository.restoreFromGoogleDrive()
      _syncState.value = if (result) SyncState.SUCCESS else SyncState.ERROR
      delay(1200)
      _syncState.value = SyncState.IDLE
    }
  }
}
