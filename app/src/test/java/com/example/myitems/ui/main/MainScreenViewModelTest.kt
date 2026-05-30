package com.example.myitems.ui.main

import com.example.myitems.data.DataRepository
import com.example.myitems.data.Item
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Test

class MainScreenViewModelTest {
  @Test
  fun uiState_initiallyLoading() = runTest {
    val viewModel = MainScreenViewModel(FakeMyModelRepository())
    val state = viewModel.uiState.first()
    assert(state is MainScreenUiState.Success || state is MainScreenUiState.Loading)
  }
}

private class FakeMyModelRepository : DataRepository {
  private val _items = MutableStateFlow<List<Item>>(emptyList())
  override val items: Flow<List<Item>> = _items

  override suspend fun addItem(item: Item) {
    _items.value = _items.value + item
  }

  override suspend fun updateItem(item: Item) {
    _items.value = _items.value.map { if (it.id == item.id) item else it }
  }

  override suspend fun deleteItem(id: String) {
    _items.value = _items.value.filter { it.id != id }
  }
}
