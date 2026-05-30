package com.example.myitems.data

import androidx.compose.ui.graphics.Color
import com.example.myitems.theme.LimeGreen
import com.example.myitems.theme.OrangeAlert
import com.example.myitems.theme.TextSecondary
import org.json.JSONObject
import java.util.UUID

enum class ItemStatus(val displayName: String, val color: Color) {
  ACTIVE("服役中", LimeGreen),
  RETIRED("已退役", OrangeAlert),
  SOLD("已卖出", TextSecondary);

  companion object {
    fun fromString(value: String): ItemStatus {
      return entries.firstOrNull { it.name == value || it.displayName == value } ?: ACTIVE
    }
  }
}

data class Item(
  val id: String = UUID.randomUUID().toString(),
  val name: String,
  val price: Double,
  val purchaseDate: Long, // timestamp in ms
  val category: String, // e.g. "代步车辆", "衣服", "保值小件", "数码潮玩", "运动装备", "其它"
  val status: ItemStatus = ItemStatus.ACTIVE,
  val targetLifespanDays: Int = 1097, // 3 years default
  val retiredDate: Long? = null,
  val soldPrice: Double? = null,
  val imageName: String? = null // e.g., "iphone17", "cherry_keyboard", etc.
) {
  fun usedDays(currentTimestamp: Long = System.currentTimeMillis()): Long {
    val endDate = if (status == ItemStatus.ACTIVE) currentTimestamp else (retiredDate ?: currentTimestamp)
    val diffMs = endDate - purchaseDate
    val days = diffMs / (1000 * 60 * 60 * 24)
    return maxOf(1L, days + 1)
  }

  fun dailyCost(currentTimestamp: Long = System.currentTimeMillis()): Double {
    val days = usedDays(currentTimestamp).toDouble()
    val cost = if (status == ItemStatus.SOLD) {
      price - (soldPrice ?: 0.0)
    } else {
      price
    }
    return cost / days
  }

  fun remainingDays(currentTimestamp: Long = System.currentTimeMillis()): Long {
    if (status != ItemStatus.ACTIVE) return 0L
    val days = usedDays(currentTimestamp)
    return maxOf(0L, targetLifespanDays.toLong() - days)
  }

  fun progress(currentTimestamp: Long = System.currentTimeMillis()): Float {
    val days = usedDays(currentTimestamp).toFloat()
    return (days / targetLifespanDays.toFloat()).coerceIn(0f, 1f)
  }

  fun toJSONObject(): JSONObject {
    val json = JSONObject()
    json.put("id", id)
    json.put("name", name)
    json.put("price", price)
    json.put("purchaseDate", purchaseDate)
    json.put("category", category)
    json.put("status", status.name)
    json.put("targetLifespanDays", targetLifespanDays)
    json.put("retiredDate", retiredDate ?: JSONObject.NULL)
    json.put("soldPrice", soldPrice ?: JSONObject.NULL)
    json.put("imageName", imageName ?: JSONObject.NULL)
    return json
  }

  companion object {
    fun fromJSONObject(json: JSONObject): Item {
      val retiredDateVal = if (json.isNull("retiredDate")) null else json.getLong("retiredDate")
      val soldPriceVal = if (json.isNull("soldPrice")) null else json.getDouble("soldPrice")
      val imageNameVal = if (json.isNull("imageName")) null else json.getString("imageName")

      return Item(
        id = json.getString("id"),
        name = json.getString("name"),
        price = json.getDouble("price"),
        purchaseDate = json.getLong("purchaseDate"),
        category = json.getString("category"),
        status = ItemStatus.fromString(json.getString("status")),
        targetLifespanDays = json.optInt("targetLifespanDays", 1097),
        retiredDate = retiredDateVal,
        soldPrice = soldPriceVal,
        imageName = imageNameVal
      )
    }
  }
}

data class WishItem(
  val id: String = UUID.randomUUID().toString(),
  val name: String,
  val price: Double,
  val category: String,
  val note: String = "",
  val imageName: String? = null,
  val isFulfilled: Boolean = false
) {
  fun toJSONObject(): JSONObject {
    val json = JSONObject()
    json.put("id", id)
    json.put("name", name)
    json.put("price", price)
    json.put("category", category)
    json.put("note", note)
    json.put("imageName", imageName ?: JSONObject.NULL)
    json.put("isFulfilled", isFulfilled)
    return json
  }

  companion object {
    fun fromJSONObject(json: JSONObject): WishItem {
      val imageNameVal = if (json.isNull("imageName")) null else json.getString("imageName")
      return WishItem(
        id = json.getString("id"),
        name = json.getString("name"),
        price = json.getDouble("price"),
        category = json.getString("category"),
        note = json.optString("note", ""),
        imageName = imageNameVal,
        isFulfilled = json.optBoolean("isFulfilled", false)
      )
    }
  }
}

object Loc {
  private val zh = mapOf(
    "app_title" to "有数",
    "asset_overview" to "资产总览",
    "asset_total" to "资产合计",
    "daily_average" to "日均",
    "in_service" to "服役中",
    "retired" to "已退役",
    "sold" to "已卖出",
    "days" to "天",
    "days_left" to "还剩",
    "days_exceeded" to "已超期",
    "days_used" to "已使用",
    "cost_per_day" to "天",
    "all" to "全部",
    "other" to "其它",
    "no_items" to "没有记录的物品",
    "no_wishes" to "没有记录的心愿",
    "add_item" to "添加物品",
    "edit_item" to "编辑物品",
    "add_wish" to "添加心愿",
    "edit_wish" to "编辑心愿",
    "name" to "名称",
    "price" to "购买金额 (元)",
    "wish_price" to "预算金额 (元)",
    "purchase_date" to "购买日期 (YYYY-MM-DD)",
    "category" to "分类",
    "status" to "状态",
    "expected_life" to "预期服役寿命 (天)",
    "sticker_icon" to "贴纸图标",
    "cancel" to "取消",
    "save" to "保存",
    "delete" to "删除",
    "sort_default" to "默认",
    "sort_price" to "价格",
    "sort_daily" to "日均",
    "sort_days" to "天数",
    "wishlist_title" to "心愿单",
    "wish_budget" to "心愿预算",
    "expected_spending" to "预计花费",
    "fulfilled_wishes" to "已实现",
    "fulfill" to "去实现",
    "fulfill_wish_success" to "恭喜！已转入服役资产",
    "trends_title" to "趋势分析",
    "trends_overview" to "资产分析",
    "avg_age" to "平均拥有时长",
    "total_depreciation" to "累计损耗",
    "top_category" to "最值支出品类",
    "efficiency_title" to "性价比排行榜",
    "best_value" to "超值排行 (日均成本最低)",
    "worst_value" to "烧钱排行 (日均成本最高)",
    "settings_title" to "设置",
    "lang_option" to "语言 (Language)",
    "theme_option" to "外观主题 (Theme)",
    "backup_option" to "数据备份与恢复 (Backup & Restore)",
    "clear_option" to "清除所有数据 (Clear Data)",
    "about_option" to "关于有数 (About)",
    "dark_theme" to "深色模式",
    "light_theme" to "浅色模式",
    "lang_zh" to "简体中文",
    "lang_en" to "English",
    "gdrive_backup" to "备份数据到 Google 网盘",
    "gdrive_restore" to "从 Google 网盘恢复数据",
    "backup_local" to "复制/粘贴 JSON 文本备份",
    "clear_confirm" to "确定要清除所有数据吗？此操作无法撤销！",
    "confirm" to "确定",
    "about_desc" to "有数 v1.0\n记录物之价值，量化每日损耗。"
  )

  private val en = mapOf(
    "app_title" to "Counted",
    "asset_overview" to "Asset Overview",
    "asset_total" to "Total Assets",
    "daily_average" to "Daily Avg",
    "in_service" to "Active",
    "retired" to "Retired",
    "sold" to "Sold",
    "days" to "days",
    "days_left" to "left",
    "days_exceeded" to "exceeded",
    "days_used" to "used",
    "cost_per_day" to "/day",
    "all" to "All",
    "other" to "Others",
    "no_items" to "No items recorded",
    "no_wishes" to "No wishes recorded",
    "add_item" to "Add Item",
    "edit_item" to "Edit Item",
    "add_wish" to "Add Wish",
    "edit_wish" to "Edit Wish",
    "name" to "Name",
    "price" to "Price (¥)",
    "wish_price" to "Budget (¥)",
    "purchase_date" to "Purchase Date (YYYY-MM-DD)",
    "category" to "Category",
    "status" to "Status",
    "expected_life" to "Lifespan (days)",
    "sticker_icon" to "Sticker Icon",
    "cancel" to "Cancel",
    "save" to "Save",
    "delete" to "Delete",
    "sort_default" to "Default",
    "sort_price" to "Price",
    "sort_daily" to "Daily",
    "sort_days" to "Days",
    "wishlist_title" to "Wishlist",
    "wish_budget" to "Wish Budget",
    "expected_spending" to "Est. Spending",
    "fulfilled_wishes" to "Fulfilled",
    "fulfill" to "Fulfill",
    "fulfill_wish_success" to "Congrats! Added to Active Assets",
    "trends_title" to "Trends",
    "trends_overview" to "Asset Analysis",
    "avg_age" to "Avg. Owned Time",
    "total_depreciation" to "Total Loss",
    "top_category" to "Top Category Cost",
    "efficiency_title" to "Value Leaderboard",
    "best_value" to "Best Value (Lowest Daily Cost)",
    "worst_value" to "High Burn (Highest Daily Cost)",
    "settings_title" to "Settings",
    "lang_option" to "Language (语言)",
    "theme_option" to "Theme (主题外观)",
    "backup_option" to "Backup & Restore (备份恢复)",
    "clear_option" to "Clear All Data (清空数据)",
    "about_option" to "About Counted (关于)",
    "dark_theme" to "Dark Mode",
    "light_theme" to "Light Mode",
    "lang_zh" to "简体中文",
    "lang_en" to "English",
    "gdrive_backup" to "Backup to Google Drive",
    "gdrive_restore" to "Restore from Google Drive",
    "backup_local" to "Copy/Paste JSON Backup",
    "clear_confirm" to "Are you sure you want to clear all data? This cannot be undone!",
    "confirm" to "Confirm",
    "about_desc" to "Counted v1.0\nTrack item value. Quantify daily burn rate."
  )

  fun t(key: String, isEnglish: Boolean): String {
    return if (isEnglish) en[key] ?: key else zh[key] ?: key
  }
}
