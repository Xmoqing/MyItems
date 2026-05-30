package com.example.myitems.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.File

interface DataRepository {
  val items: Flow<List<Item>>
  val wishes: Flow<List<WishItem>>
  
  // Theme & Language Settings Preferences
  fun isEnglish(): Boolean
  fun setEnglish(value: Boolean)
  fun isDarkTheme(): Boolean
  fun setDarkTheme(value: Boolean)

  suspend fun addItem(item: Item)
  suspend fun updateItem(item: Item)
  suspend fun deleteItem(id: String)

  suspend fun addWish(wish: WishItem)
  suspend fun updateWish(wish: WishItem)
  suspend fun deleteWish(id: String)

  suspend fun clearAllData()
  
  // Google Drive Simulation
  suspend fun backupToGoogleDrive(): Boolean
  suspend fun restoreFromGoogleDrive(): Boolean
  
  // Local Backup Helpers (JSON strings)
  fun exportDataAsJsonString(): String
  suspend fun importDataFromJsonString(jsonStr: String): Boolean
}

class DefaultDataRepository(private val context: Context) : DataRepository {
  private val prefs = context.getSharedPreferences("settings_prefs", Context.MODE_PRIVATE)
  private val itemsFile = File(context.filesDir, "items.json")
  private val wishesFile = File(context.filesDir, "wishes.json")

  // Backup files simulation
  private val gdriveItemsFile = File(context.filesDir, "gdrive_items_backup.json")
  private val gdriveWishesFile = File(context.filesDir, "gdrive_wishes_backup.json")

  private val _items = MutableStateFlow<List<Item>>(emptyList())
  override val items: Flow<List<Item>> = _items.asStateFlow()

  private val _wishes = MutableStateFlow<List<WishItem>>(emptyList())
  override val wishes: Flow<List<WishItem>> = _wishes.asStateFlow()

  init {
    loadItems()
    loadWishes()
  }

  // Preferences Implementation
  override fun isEnglish(): Boolean = prefs.getBoolean("is_english", false)
  override fun setEnglish(value: Boolean) {
    prefs.edit().putBoolean("is_english", value).apply()
  }

  override fun isDarkTheme(): Boolean = prefs.getBoolean("is_dark_theme", true)
  override fun setDarkTheme(value: Boolean) {
    prefs.edit().putBoolean("is_dark_theme", value).apply()
  }

  private fun loadItems() {
    try {
      if (!itemsFile.exists()) {
        // Initialize with default mock data containing a single iPhone 17 Pro Max
        val initialItems = listOf(
          Item(
            name = "iPhone17 Pro Max 512",
            price = 10499.00,
            purchaseDate = System.currentTimeMillis() - 31L * 24 * 60 * 60 * 1000, // 31 days ago
            category = "数码潮玩",
            status = ItemStatus.ACTIVE,
            targetLifespanDays = 1097,
            imageName = "iphone17"
          )
        )
        saveItemsToFile(initialItems)
        _items.value = initialItems
      } else {
        val jsonString = itemsFile.readText()
        val jsonArray = JSONArray(jsonString)
        val list = mutableListOf<Item>()
        for (i in 0 until jsonArray.length()) {
          val obj = jsonArray.getJSONObject(i)
          list.add(Item.fromJSONObject(obj))
        }
        _items.value = list
      }
    } catch (e: Exception) {
      e.printStackTrace()
      _items.value = emptyList()
    }
  }

  private fun loadWishes() {
    try {
      if (!wishesFile.exists()) {
        // Initialize with default mock wish data containing a Sony camera
        val initialWishes = listOf(
          WishItem(
            name = "索尼 A7C2 A7C 相机",
            price = 13599.00,
            category = "数码潮玩",
            note = "想要带去旅游拍照，机身轻便画质好",
            imageName = "sony_camera",
            isFulfilled = false
          )
        )
        saveWishesToFile(initialWishes)
        _wishes.value = initialWishes
      } else {
        val jsonString = wishesFile.readText()
        val jsonArray = JSONArray(jsonString)
        val list = mutableListOf<WishItem>()
        for (i in 0 until jsonArray.length()) {
          val obj = jsonArray.getJSONObject(i)
          list.add(WishItem.fromJSONObject(obj))
        }
        _wishes.value = list
      }
    } catch (e: Exception) {
      e.printStackTrace()
      _wishes.value = emptyList()
    }
  }

  private fun saveItemsToFile(list: List<Item>) {
    try {
      val jsonArray = JSONArray()
      for (item in list) {
        jsonArray.put(item.toJSONObject())
      }
      itemsFile.writeText(jsonArray.toString(2))
    } catch (e: Exception) {
      e.printStackTrace()
    }
  }

  private fun saveWishesToFile(list: List<WishItem>) {
    try {
      val jsonArray = JSONArray()
      for (wish in list) {
        jsonArray.put(wish.toJSONObject())
      }
      wishesFile.writeText(jsonArray.toString(2))
    } catch (e: Exception) {
      e.printStackTrace()
    }
  }

  override suspend fun addItem(item: Item) {
    withContext(Dispatchers.IO) {
      val currentList = _items.value.toMutableList()
      currentList.add(0, item) // Add new item at the top
      saveItemsToFile(currentList)
      _items.value = currentList
    }
  }

  override suspend fun updateItem(item: Item) {
    withContext(Dispatchers.IO) {
      val currentList = _items.value.map { if (it.id == item.id) item else it }
      saveItemsToFile(currentList)
      _items.value = currentList
    }
  }

  override suspend fun deleteItem(id: String) {
    withContext(Dispatchers.IO) {
      val currentList = _items.value.filter { it.id != id }
      saveItemsToFile(currentList)
      _items.value = currentList
    }
  }

  override suspend fun addWish(wish: WishItem) {
    withContext(Dispatchers.IO) {
      val currentList = _wishes.value.toMutableList()
      currentList.add(0, wish)
      saveWishesToFile(currentList)
      _wishes.value = currentList
    }
  }

  override suspend fun updateWish(wish: WishItem) {
    withContext(Dispatchers.IO) {
      val currentList = _wishes.value.map { if (it.id == wish.id) wish else it }
      saveWishesToFile(currentList)
      _wishes.value = currentList
    }
  }

  override suspend fun deleteWish(id: String) {
    withContext(Dispatchers.IO) {
      val currentList = _wishes.value.filter { it.id != id }
      saveWishesToFile(currentList)
      _wishes.value = currentList
    }
  }

  override suspend fun clearAllData() {
    withContext(Dispatchers.IO) {
      itemsFile.delete()
      wishesFile.delete()
      _items.value = emptyList()
      _wishes.value = emptyList()
      saveItemsToFile(emptyList())
      saveWishesToFile(emptyList())
    }
  }

  // Google Drive simulation files copy/restore
  override suspend fun backupToGoogleDrive(): Boolean {
    return withContext(Dispatchers.IO) {
      try {
        if (itemsFile.exists()) {
          itemsFile.copyTo(gdriveItemsFile, overwrite = true)
        }
        if (wishesFile.exists()) {
          wishesFile.copyTo(gdriveWishesFile, overwrite = true)
        }
        true
      } catch (e: Exception) {
        e.printStackTrace()
        false
      }
    }
  }

  override suspend fun restoreFromGoogleDrive(): Boolean {
    return withContext(Dispatchers.IO) {
      try {
        var restored = false
        if (gdriveItemsFile.exists()) {
          gdriveItemsFile.copyTo(itemsFile, overwrite = true)
          restored = true
        }
        if (gdriveWishesFile.exists()) {
          gdriveWishesFile.copyTo(wishesFile, overwrite = true)
          restored = true
        }
        if (restored) {
          loadItems()
          loadWishes()
        }
        restored
      } catch (e: Exception) {
        e.printStackTrace()
        false
      }
    }
  }

  // local copy/paste backup
  override fun exportDataAsJsonString(): String {
    return try {
      val masterObj = org.json.JSONObject()
      val itemsArr = JSONArray()
      for (item in _items.value) {
        itemsArr.put(item.toJSONObject())
      }
      val wishesArr = JSONArray()
      for (wish in _wishes.value) {
        wishesArr.put(wish.toJSONObject())
      }
      masterObj.put("items", itemsArr)
      masterObj.put("wishes", wishesArr)
      masterObj.toString(2)
    } catch (e: Exception) {
      ""
    }
  }

  override suspend fun importDataFromJsonString(jsonStr: String): Boolean {
    return withContext(Dispatchers.IO) {
      try {
        val masterObj = org.json.JSONObject(jsonStr)
        if (masterObj.has("items")) {
          val itemsArr = masterObj.getJSONArray("items")
          val list = mutableListOf<Item>()
          for (i in 0 until itemsArr.length()) {
            list.add(Item.fromJSONObject(itemsArr.getJSONObject(i)))
          }
          saveItemsToFile(list)
          _items.value = list
        }
        if (masterObj.has("wishes")) {
          val wishesArr = masterObj.getJSONArray("wishes")
          val list = mutableListOf<WishItem>()
          for (i in 0 until wishesArr.length()) {
            list.add(WishItem.fromJSONObject(wishesArr.getJSONObject(i)))
          }
          saveWishesToFile(list)
          _wishes.value = list
        }
        true
      } catch (e: Exception) {
        e.printStackTrace()
        false
      }
    }
  }
}
