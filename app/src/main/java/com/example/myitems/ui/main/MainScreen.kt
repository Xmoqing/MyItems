package com.example.myitems.ui.main

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.NavKey
import com.example.myitems.R
import com.example.myitems.data.DefaultDataRepository
import com.example.myitems.data.Item
import com.example.myitems.data.ItemStatus
import com.example.myitems.data.Loc
import com.example.myitems.data.WishItem
import com.example.myitems.theme.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun MainScreen(
  onItemClick: (NavKey) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current.applicationContext
  val viewModel: MainScreenViewModel = viewModel {
    MainScreenViewModel(DefaultDataRepository(context))
  }
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  
  var showAddDialog by remember { mutableStateOf(false) }
  var selectedItemForEdit by remember { mutableStateOf<Item?>(null) }
  var selectedWishForEdit by remember { mutableStateOf<WishItem?>(null) }
  var currentTab by remember { mutableStateOf("有数") }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
  ) {
    when (state) {
      MainScreenUiState.Loading -> {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          CircularProgressIndicator(color = LimeGreen)
        }
      }
      is MainScreenUiState.Success -> {
        val successState = state as MainScreenUiState.Success
        val isEng = successState.isEnglish

        Column(
          modifier = modifier
            .fillMaxSize()
            .padding(bottom = 76.dp) // Space for bottom capsule
        ) {
          // 1. App Header
          HeaderRow(isEnglish = isEng, currentTab = currentTab)

          // 2. Tab Content Layouts
          when (currentTab) {
            "有数" -> {
              AssetOverviewCard(
                isEnglish = isEng,
                totalAssets = successState.totalAssets,
                dailyAverage = successState.dailyAverage,
                activeCount = successState.activeCount,
                retiredCount = successState.retiredCount,
                soldCount = successState.soldCount
              )
              Spacer(modifier = Modifier.height(16.dp))
              CategoryTabs(
                isEnglish = isEng,
                selectedCategory = successState.activeCategory,
                onCategorySelected = { viewModel.selectCategory(it) }
              )
              Spacer(modifier = Modifier.height(12.dp))
              FilterSortRow(
                isEnglish = isEng,
                selectedFilter = successState.activeStatusFilter,
                onFilterSelected = { viewModel.selectStatusFilter(it) },
                selectedSort = successState.sortBy,
                onSortSelected = { viewModel.selectSortOption(it) }
              )
              Spacer(modifier = Modifier.height(12.dp))
              if (successState.items.isEmpty()) {
                EmptyState(isEnglish = isEng, isWish = false)
              } else {
                ItemsGrid(
                  items = successState.items,
                  onItemClick = { selectedItemForEdit = it }
                )
              }
            }
            "心愿" -> {
              WishlistOverviewCard(
                isEnglish = isEng,
                budgetSum = successState.wishBudgetSum,
                fulfilledCount = successState.wishFulfilledCount,
                totalCount = successState.wishes.size
              )
              Spacer(modifier = Modifier.height(16.dp))
              if (successState.wishes.isEmpty()) {
                EmptyState(isEnglish = isEng, isWish = true)
              } else {
                WishesGrid(
                  wishes = successState.wishes,
                  isEnglish = isEng,
                  onItemClick = { selectedWishForEdit = it },
                  onFulfill = { wish ->
                    viewModel.addItem(
                      Item(
                        name = wish.name,
                        price = wish.price,
                        purchaseDate = System.currentTimeMillis(),
                        category = wish.category,
                        status = ItemStatus.ACTIVE,
                        targetLifespanDays = 1097,
                        imageName = wish.imageName
                      )
                    )
                    viewModel.updateWish(wish.copy(isFulfilled = true))
                  }
                )
              }
            }
            "趋势" -> {
              TrendsTabContent(
                isEnglish = isEng,
                items = successState.items,
                activeItems = successState.items.filter { it.status == ItemStatus.ACTIVE }
              )
            }
            "设置" -> {
              SettingsTabContent(
                isEnglish = isEng,
                isDarkTheme = successState.isDarkTheme,
                viewModel = viewModel
              )
            }
          }
        }

        // 3. Floating Bottom capsule
        BottomNavBarCapsule(
          isEnglish = isEng,
          currentTab = currentTab,
          onTabSelected = { currentTab = it },
          onAddClick = { showAddDialog = true },
          modifier = Modifier
            .align(Alignment.BottomCenter)
            .padding(bottom = 16.dp)
        )

        // 4. Overlays & Dialogs
        if (showAddDialog) {
          if (currentTab == "心愿") {
            AddWishDialog(
              isEnglish = isEng,
              onDismiss = { showAddDialog = false },
              onSave = { newWish ->
                viewModel.addWish(newWish)
                showAddDialog = false
              }
            )
          } else {
            AddItemDialog(
              isEnglish = isEng,
              onDismiss = { showAddDialog = false },
              onSave = { newItem ->
                viewModel.addItem(newItem)
                showAddDialog = false
              }
            )
          }
        }

        selectedItemForEdit?.let { item ->
          EditItemDialog(
            isEnglish = isEng,
            item = item,
            onDismiss = { selectedItemForEdit = null },
            onSave = { updatedItem ->
              viewModel.updateItem(updatedItem)
              selectedItemForEdit = null
            },
            onDelete = {
              viewModel.deleteItem(item.id)
              selectedItemForEdit = null
            }
          )
        }

        selectedWishForEdit?.let { wish ->
          EditWishDialog(
            isEnglish = isEng,
            wish = wish,
            onDismiss = { selectedWishForEdit = null },
            onSave = { updatedWish ->
              viewModel.updateWish(updatedWish)
              selectedWishForEdit = null
            },
            onDelete = {
              viewModel.deleteWish(wish.id)
              selectedWishForEdit = null
            }
          )
        }

        // Google Drive Simulated Progress Overlay
        if (successState.syncState != SyncState.IDLE) {
          SyncProgressOverlay(
            isEnglish = isEng,
            syncState = successState.syncState
          )
        }
      }
      is MainScreenUiState.Error -> {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          Text(
            text = "Error: ${(state as MainScreenUiState.Error).throwable.message}",
            color = Color.Red
          )
        }
      }
    }
  }
}

// --- Header ---
@Composable
fun HeaderRow(isEnglish: Boolean, currentTab: String) {
  val title = when (currentTab) {
    "心愿" -> Loc.t("wishlist_title", isEnglish)
    "趋势" -> Loc.t("trends_title", isEnglish)
    "设置" -> Loc.t("settings_title", isEnglish)
    else -> Loc.t("app_title", isEnglish)
  }
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(vertical = 8.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically
  ) {
    Text(
      text = title,
      color = MaterialTheme.colorScheme.onBackground,
      fontSize = 24.sp,
      fontWeight = FontWeight.Bold
    )
    IconButton(onClick = {}) {
      Icon(
        imageVector = Icons.Default.Search,
        contentDescription = "Search",
        tint = MaterialTheme.colorScheme.onBackground
      )
    }
  }
}

// --- Asset Overview ---
@Composable
fun AssetOverviewCard(
  isEnglish: Boolean,
  totalAssets: Double,
  dailyAverage: Double,
  activeCount: Int,
  retiredCount: Int,
  soldCount: Int
) {
  val totalCount = activeCount + retiredCount + soldCount

  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp)
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
      ) {
        Text(
          text = Loc.t("asset_overview", isEnglish),
          color = MaterialTheme.colorScheme.onBackground,
          fontSize = 14.sp,
          fontWeight = FontWeight.Medium
        )
        Box(
          modifier = Modifier
            .background(Color(0xFF2C2C2C), RoundedCornerShape(10.dp))
            .padding(horizontal = 8.dp, vertical = 2.dp)
        ) {
          Text(
            text = "$totalCount/$totalCount",
            color = TextSecondary,
            fontSize = 11.sp
          )
        }
      }

      Spacer(modifier = Modifier.height(16.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Column {
          Text(text = Loc.t("asset_total", isEnglish), color = TextSecondary, fontSize = 12.sp)
          Text(
            text = String.format("¥%.2f", totalAssets),
            color = MaterialTheme.colorScheme.onBackground,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold
          )
        }
        Column(horizontalAlignment = Alignment.End) {
          Text(text = Loc.t("daily_average", isEnglish), color = TextSecondary, fontSize = 12.sp)
          Text(
            text = String.format("¥%.2f", dailyAverage),
            color = MaterialTheme.colorScheme.onBackground,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold
          )
        }
      }

      Spacer(modifier = Modifier.height(16.dp))
      SegmentedProgressBar(activeCount = activeCount, retiredCount = retiredCount, soldCount = soldCount)
      Spacer(modifier = Modifier.height(8.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        StatusLegendItem(label = Loc.t("in_service", isEnglish), count = activeCount, color = LimeGreen)
        StatusLegendItem(label = Loc.t("retired", isEnglish), count = retiredCount, color = OrangeAlert)
        StatusLegendItem(label = Loc.t("sold", isEnglish), count = soldCount, color = TextSecondary)
      }
    }
  }
}

// --- Wishlist UI ---
@Composable
fun WishlistOverviewCard(
  isEnglish: Boolean,
  budgetSum: Double,
  fulfilledCount: Int,
  totalCount: Int
) {
  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp)
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
      ) {
        Text(
          text = Loc.t("wishlist_title", isEnglish) + " " + Loc.t("asset_overview", isEnglish),
          color = MaterialTheme.colorScheme.onBackground,
          fontSize = 14.sp,
          fontWeight = FontWeight.Medium
        )
        Box(
          modifier = Modifier
            .background(Color(0xFF2C2C2C), RoundedCornerShape(10.dp))
            .padding(horizontal = 8.dp, vertical = 2.dp)
        ) {
          Text(
            text = "$fulfilledCount/$totalCount",
            color = TextSecondary,
            fontSize = 11.sp
          )
        }
      }

      Spacer(modifier = Modifier.height(16.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Column {
          Text(text = Loc.t("expected_spending", isEnglish), color = TextSecondary, fontSize = 12.sp)
          Text(
            text = String.format("¥%.2f", budgetSum),
            color = MaterialTheme.colorScheme.onBackground,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold
          )
        }
        Column(horizontalAlignment = Alignment.End) {
          Text(text = Loc.t("fulfilled_wishes", isEnglish), color = TextSecondary, fontSize = 12.sp)
          Text(
            text = "$fulfilledCount",
            color = LimeGreen,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold
          )
        }
      }
    }
  }
}

@Composable
fun WishesGrid(
  wishes: List<WishItem>,
  isEnglish: Boolean,
  onItemClick: (WishItem) -> Unit,
  onFulfill: (WishItem) -> Unit
) {
  LazyVerticalGrid(
    columns = GridCells.Fixed(2),
    horizontalArrangement = Arrangement.spacedBy(12.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
    modifier = Modifier.fillMaxSize()
  ) {
    items(wishes) { wish ->
      WishCard(wish = wish, isEnglish = isEnglish, onClick = { onItemClick(wish) }, onFulfill = { onFulfill(wish) })
    }
  }
}

@Composable
fun WishCard(
  wish: WishItem,
  isEnglish: Boolean,
  onClick: () -> Unit,
  onFulfill: () -> Unit
) {
  Card(
    modifier = Modifier
      .fillMaxWidth()
      .clickable { onClick() },
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, Color(0xFF2C2C2C))
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(12.dp)
    ) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(90.dp),
        contentAlignment = Alignment.Center
      ) {
        // Status tag
        Box(
          modifier = Modifier
            .align(Alignment.TopEnd)
            .background(
              color = (if (wish.isFulfilled) LimeGreen else Color.Gray).copy(alpha = 0.2f),
              shape = RoundedCornerShape(8.dp)
            )
            .padding(horizontal = 6.dp, vertical = 2.dp)
        ) {
          Text(
            text = if (wish.isFulfilled) Loc.t("fulfilled_wishes", isEnglish) else "未购入",
            color = if (wish.isFulfilled) LimeGreen else TextSecondary,
            fontSize = 8.sp,
            fontWeight = FontWeight.Bold
          )
        }

        val drawableId = getDrawableId(wish.imageName)
        Image(
          painter = painterResource(id = drawableId),
          contentDescription = wish.name,
          modifier = Modifier.size(70.dp),
          contentScale = ContentScale.Fit
        )
      }

      Spacer(modifier = Modifier.height(4.dp))

      Text(
        text = wish.name,
        color = MaterialTheme.colorScheme.onBackground,
        fontSize = 13.sp,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )

      Text(
        text = String.format("¥%.2f", wish.price),
        color = MaterialTheme.colorScheme.onBackground,
        fontSize = 15.sp,
        fontWeight = FontWeight.Bold
      )

      if (wish.note.isNotEmpty()) {
        Text(
          text = wish.note,
          color = TextSecondary,
          fontSize = 10.sp,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.padding(top = 2.dp)
        )
      }

      Spacer(modifier = Modifier.height(8.dp))

      if (!wish.isFulfilled) {
        Button(
          onClick = { onFulfill() },
          modifier = Modifier
            .fillMaxWidth()
            .height(28.dp),
          contentPadding = PaddingValues(0.dp),
          colors = ButtonDefaults.buttonColors(containerColor = LimeGreen)
        ) {
          Text(
            text = Loc.t("fulfill", isEnglish),
            color = Color.Black,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
          )
        }
      } else {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(28.dp)
            .background(Color(0xFF2C2C2C), RoundedCornerShape(14.dp)),
          contentAlignment = Alignment.Center
        ) {
          Text(
            text = Loc.t("fulfilled_wishes", isEnglish),
            color = TextSecondary,
            fontSize = 11.sp
          )
        }
      }
    }
  }
}

// --- Trends Content ---
@Composable
fun TrendsTabContent(
  isEnglish: Boolean,
  items: List<Item>,
  activeItems: List<Item>
) {
  Column(
    modifier = Modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
  ) {
    // 1. Overall Metrics
    Card(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(16.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
      Column(modifier = Modifier.padding(16.dp)) {
        Text(
          text = Loc.t("trends_overview", isEnglish),
          color = MaterialTheme.colorScheme.onBackground,
          fontSize = 14.sp,
          fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(12.dp))

        val avgAgeDays = if (items.isEmpty()) 0L else items.map { it.usedDays() }.average().toLong()
        val totalDepreciation = items.filter { it.status == ItemStatus.SOLD }.sumOf { it.price - (it.soldPrice ?: 0.0) }
        val categorySpends = items.groupBy { it.category }.mapValues { entry -> entry.value.sumOf { it.price } }
        val topCategory = categorySpends.maxByOrNull { it.value }?.key ?: "-"

        TrendRowMetric(label = Loc.t("avg_age", isEnglish), value = "$avgAgeDays ${Loc.t("days", isEnglish)}")
        Divider(color = Color(0xFF2C2C2C), thickness = 0.5.dp, modifier = Modifier.padding(vertical = 8.dp))
        TrendRowMetric(label = Loc.t("total_depreciation", isEnglish), value = String.format("¥%.2f", totalDepreciation))
        Divider(color = Color(0xFF2C2C2C), thickness = 0.5.dp, modifier = Modifier.padding(vertical = 8.dp))
        TrendRowMetric(label = Loc.t("top_category", isEnglish), value = topCategory)
      }
    }

    Spacer(modifier = Modifier.height(16.dp))

    // 2. Spending Categories Chart
    Card(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(16.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
      Column(modifier = Modifier.padding(16.dp)) {
        Text(
          text = Loc.t("category", isEnglish) + Loc.t("trends_overview", isEnglish),
          color = MaterialTheme.colorScheme.onBackground,
          fontSize = 14.sp,
          fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(16.dp))

        val categorySpends = items.groupBy { it.category }.mapValues { it.value.sumOf { it.price } }
        val maxSpend = categorySpends.values.maxOrNull() ?: 1.0
        val categories = listOf("衣服", "代步车辆", "保值小件", "数码潮玩", "运动装备", "其它")

        categories.forEach { cat ->
          val spend = categorySpends[cat] ?: 0.0
          val ratio = if (maxSpend > 0) (spend / maxSpend).toFloat() else 0f
          Column(modifier = Modifier.padding(vertical = 4.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Text(text = cat, color = MaterialTheme.colorScheme.onBackground, fontSize = 12.sp)
              Text(text = String.format("¥%.2f", spend), color = TextSecondary, fontSize = 11.sp)
            }
            Spacer(modifier = Modifier.height(4.dp))
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Color(0xFF2C2C2C))
            ) {
              Box(
                modifier = Modifier
                  .fillMaxHeight()
                  .fillMaxWidth(ratio.coerceIn(0f, 1f))
                  .background(LimeGreen)
              )
            }
          }
        }
      }
    }

    Spacer(modifier = Modifier.height(16.dp))

    // 3. Efficiency Leaderboard
    Card(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(16.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
      Column(modifier = Modifier.padding(16.dp)) {
        Text(
          text = Loc.t("efficiency_title", isEnglish),
          color = MaterialTheme.colorScheme.onBackground,
          fontSize = 14.sp,
          fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(16.dp))

        // Best values
        Text(
          text = Loc.t("best_value", isEnglish),
          color = LimeGreen,
          fontSize = 11.sp,
          fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(4.dp))
        val bestValueItems = activeItems.sortedBy { it.dailyCost() }.take(3)
        if (bestValueItems.isEmpty()) {
          Text(text = "-", color = TextSecondary, fontSize = 12.sp)
        } else {
          bestValueItems.forEachIndexed { idx, it ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Text(
                text = "${idx + 1}. ${it.name}",
                color = MaterialTheme.colorScheme.onBackground,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
              )
              Text(
                text = String.format("¥%.2f/天", it.dailyCost()),
                color = MaterialTheme.colorScheme.onBackground,
                fontSize = 12.sp
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Worst values
        Text(
          text = Loc.t("worst_value", isEnglish),
          color = OrangeAlert,
          fontSize = 11.sp,
          fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(4.dp))
        val worstValueItems = activeItems.sortedByDescending { it.dailyCost() }.take(3)
        if (worstValueItems.isEmpty()) {
          Text(text = "-", color = TextSecondary, fontSize = 12.sp)
        } else {
          worstValueItems.forEachIndexed { idx, it ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Text(
                text = "${idx + 1}. ${it.name}",
                color = MaterialTheme.colorScheme.onBackground,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
              )
              Text(
                text = String.format("¥%.2f/天", it.dailyCost()),
                color = MaterialTheme.colorScheme.onBackground,
                fontSize = 12.sp
              )
            }
          }
        }
      }
    }
  }
}

@Composable
fun TrendRowMetric(label: String, value: String) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically
  ) {
    Text(text = label, color = TextSecondary, fontSize = 12.sp)
    Text(text = value, color = MaterialTheme.colorScheme.onBackground, fontSize = 14.sp, fontWeight = FontWeight.Bold)
  }
}

// --- Settings Content ---
@Composable
fun SettingsTabContent(
  isEnglish: Boolean,
  isDarkTheme: Boolean,
  viewModel: MainScreenViewModel
) {
  var showBackupLocalDialog by remember { mutableStateOf(false) }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
  ) {
    // Profile banner
    Card(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(16.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        Box(
          modifier = Modifier
            .size(54.dp)
            .clip(CircleShape)
            .background(Color(0xFF2C2C2C)),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = Icons.Default.Person,
            contentDescription = "User",
            tint = LimeGreen,
            modifier = Modifier.size(32.dp)
          )
        }
        Spacer(modifier = Modifier.width(16.dp))
        Column {
          Text(
            text = Loc.t("app_title", isEnglish),
            color = MaterialTheme.colorScheme.onBackground,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
          )
          Text(
            text = Loc.t("about_desc", isEnglish).substringBefore("\n"),
            color = TextSecondary,
            fontSize = 11.sp
          )
        }
      }
    }

    Spacer(modifier = Modifier.height(16.dp))

    // Options List
    Card(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(16.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
      Column(modifier = Modifier.padding(12.dp)) {
        // Theme switch row
        SettingRowOption(
          label = Loc.t("theme_option", isEnglish),
          value = if (isDarkTheme) Loc.t("dark_theme", isEnglish) else Loc.t("light_theme", isEnglish),
          onClick = { viewModel.setTheme(!isDarkTheme) }
        )
        Divider(color = Color(0xFF2C2C2C), thickness = 0.5.dp, modifier = Modifier.padding(vertical = 4.dp))

        // Language switch row
        SettingRowOption(
          label = Loc.t("lang_option", isEnglish),
          value = if (isEnglish) "English" else "简体中文",
          onClick = { viewModel.setLanguage(!isEnglish) }
        )
        Divider(color = Color(0xFF2C2C2C), thickness = 0.5.dp, modifier = Modifier.padding(vertical = 4.dp))

        // Google drive backup
        SettingRowOption(
          label = Loc.t("gdrive_backup", isEnglish),
          value = "",
          onClick = { viewModel.backupToGoogleDrive() }
        )
        Divider(color = Color(0xFF2C2C2C), thickness = 0.5.dp, modifier = Modifier.padding(vertical = 4.dp))

        // Google drive restore
        SettingRowOption(
          label = Loc.t("gdrive_restore", isEnglish),
          value = "",
          onClick = { viewModel.restoreFromGoogleDrive() }
        )
        Divider(color = Color(0xFF2C2C2C), thickness = 0.5.dp, modifier = Modifier.padding(vertical = 4.dp))

        // Copy/paste JSON backup
        SettingRowOption(
          label = Loc.t("backup_local", isEnglish),
          value = "",
          onClick = { showBackupLocalDialog = true }
        )
        Divider(color = Color(0xFF2C2C2C), thickness = 0.5.dp, modifier = Modifier.padding(vertical = 4.dp))

        // Clear all data
        SettingRowOption(
          label = Loc.t("clear_option", isEnglish),
          value = "",
          tintColor = Color.Red,
          onClick = { viewModel.clearAllData() }
        )
      }
    }

    Spacer(modifier = Modifier.height(16.dp))

    // About box
    Card(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(16.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
      ) {
        Text(
          text = Loc.t("about_desc", isEnglish),
          color = TextSecondary,
          fontSize = 12.sp,
          textAlign = TextAlign.Center,
          lineHeight = 18.sp
        )
      }
    }
  }

  if (showBackupLocalDialog) {
    LocalBackupDialog(
      isEnglish = isEnglish,
      viewModel = viewModel,
      onDismiss = { showBackupLocalDialog = false }
    )
  }
}

@Composable
fun SettingRowOption(
  label: String,
  value: String,
  tintColor: Color = MaterialTheme.colorScheme.onBackground,
  onClick: () -> Unit
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clickable { onClick() }
      .padding(horizontal = 8.dp, vertical = 12.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically
  ) {
    Text(text = label, color = tintColor, fontSize = 14.sp)
    Row(verticalAlignment = Alignment.CenterVertically) {
      if (value.isNotEmpty()) {
        Text(text = value, color = TextSecondary, fontSize = 12.sp, modifier = Modifier.padding(end = 4.dp))
      }
      Icon(
        imageVector = Icons.Default.KeyboardArrowRight,
        contentDescription = "Arrow",
        tint = TextSecondary,
        modifier = Modifier.size(16.dp)
      )
    }
  }
}

// --- Local Backup Dialog ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LocalBackupDialog(
  isEnglish: Boolean,
  viewModel: MainScreenViewModel,
  onDismiss: () -> Unit
) {
  val dataJson = remember { viewModel.exportData() }
  var importText by remember { mutableStateOf("") }
  val clipboardManager = LocalClipboardManager.current

  Dialog(onDismissRequest = onDismiss) {
    Card(
      modifier = Modifier
        .fillMaxWidth()
        .wrapContentHeight()
        .padding(16.dp),
      shape = RoundedCornerShape(16.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
      Column(
        modifier = Modifier
          .padding(16.dp)
          .verticalScroll(rememberScrollState())
      ) {
        Text(
          text = Loc.t("backup_local", isEnglish),
          color = MaterialTheme.colorScheme.onBackground,
          fontSize = 16.sp,
          fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Export section
        Text(text = "导出数据备份 (点击复制):", color = TextSecondary, fontSize = 11.sp)
        Spacer(modifier = Modifier.height(4.dp))
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(100.dp)
            .background(Color(0xFF2C2C2C), RoundedCornerShape(8.dp))
            .clickable {
              clipboardManager.setText(AnnotatedString(dataJson))
            }
            .padding(8.dp)
        ) {
          Text(
            text = dataJson,
            color = Color.LightGray,
            fontSize = 9.sp,
            maxLines = 6,
            overflow = TextOverflow.Ellipsis
          )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Import section
        Text(text = "导入数据备份 (粘贴JSON):", color = TextSecondary, fontSize = 11.sp)
        Spacer(modifier = Modifier.height(4.dp))
        OutlinedTextField(
          value = importText,
          onValueChange = { importText = it },
          colors = TextFieldDefaults.colors(
            focusedTextColor = MaterialTheme.colorScheme.onBackground,
            unfocusedTextColor = MaterialTheme.colorScheme.onBackground,
            focusedContainerColor = Color.Transparent,
            unfocusedContainerColor = Color.Transparent
          ),
          modifier = Modifier
            .fillMaxWidth()
            .height(100.dp),
          placeholder = { Text("粘贴备份的 JSON...", color = TextSecondary, fontSize = 11.sp) }
        )

        Spacer(modifier = Modifier.height(16.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.End
        ) {
          TextButton(onClick = onDismiss) {
            Text(Loc.t("cancel", isEnglish), color = TextSecondary)
          }
          Spacer(modifier = Modifier.width(8.dp))
          Button(
            onClick = {
              if (importText.isNotEmpty()) {
                viewModel.importData(importText)
              }
              onDismiss()
            },
            colors = ButtonDefaults.buttonColors(containerColor = LimeGreen)
          ) {
            Text(Loc.t("confirm", isEnglish), color = Color.Black)
          }
        }
      }
    }
  }
}

// --- Google Drive Simulated Progress Overlay ---
@Composable
fun SyncProgressOverlay(isEnglish: Boolean, syncState: SyncState) {
  val statusText = when (syncState) {
    SyncState.CONNECTING -> if (isEnglish) "Connecting to Google Drive..." else "正在连接 Google 网盘服务..."
    SyncState.AUTHENTICATING -> if (isEnglish) "Authenticating OAuth2 account..." else "正在进行 OAuth2 安全授权..."
    SyncState.SYNCING -> if (isEnglish) "Transmitting and encrypting data..." else "正在加密并传输数据文件..."
    SyncState.SUCCESS -> if (isEnglish) "Sync Completed Successfully!" else "云盘同步备份成功！"
    SyncState.ERROR -> if (isEnglish) "Sync Failed! Please try again." else "同步失败，请检查网络后重试！"
    else -> ""
  }

  Dialog(onDismissRequest = {}) {
    Box(
      modifier = Modifier
        .size(240.dp)
        .clip(RoundedCornerShape(24.dp))
        .background(Color(0xE61E1E1E)),
      contentAlignment = Alignment.Center
    ) {
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.padding(16.dp)
      ) {
        when (syncState) {
          SyncState.CONNECTING, SyncState.AUTHENTICATING, SyncState.SYNCING -> {
            CircularProgressIndicator(color = LimeGreen, modifier = Modifier.size(48.dp))
          }
          SyncState.SUCCESS -> {
            Icon(
              imageVector = Icons.Default.CheckCircle,
              contentDescription = "Success",
              tint = LimeGreen,
              modifier = Modifier.size(54.dp)
            )
          }
          SyncState.ERROR -> {
            Icon(
              imageVector = Icons.Default.Warning,
              contentDescription = "Error",
              tint = Color.Red,
              modifier = Modifier.size(54.dp)
            )
          }
          else -> {}
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
          text = statusText,
          color = Color.White,
          fontSize = 12.sp,
          fontWeight = FontWeight.Medium,
          textAlign = TextAlign.Center
        )
      }
    }
  }
}

// --- Base Grid components ---

@Composable
fun CategoryTabs(
  isEnglish: Boolean,
  selectedCategory: String,
  onCategorySelected: (String) -> Unit
) {
  val categories = listOf("全部", "衣服", "代步车辆", "保值小件", "数码潮玩", "运动装备", "其它")
  LazyRow(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(16.dp)
  ) {
    items(categories) { category ->
      val displayName = if (isEnglish) {
        when (category) {
          "衣服" -> "Clothing"
          "代步车辆" -> "Vehicles"
          "保值小件" -> "Valuables"
          "数码潮玩" -> "Digital/Toys"
          "运动装备" -> "Sports"
          "其它" -> "Others"
          else -> Loc.t("all", true)
        }
      } else {
        category
      }

      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable { onCategorySelected(category) }
      ) {
        val isSelected = category == selectedCategory
        Text(
          text = displayName,
          color = if (isSelected) LimeGreen else TextSecondary,
          fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
          fontSize = 14.sp,
          modifier = Modifier.padding(vertical = 4.dp)
        )
        AnimatedVisibility(visible = isSelected) {
          Box(
            modifier = Modifier
              .width(16.dp)
              .height(3.dp)
              .clip(RoundedCornerShape(1.5.dp))
              .background(LimeGreen)
          )
        }
      }
    }
  }
}

@Composable
fun FilterSortRow(
  isEnglish: Boolean,
  selectedFilter: String,
  onFilterSelected: (String) -> Unit,
  selectedSort: SortOption,
  onSortSelected: (SortOption) -> Unit
) {
  val filters = listOf("全部", "服役中", "已退役", "已卖出")
  var showSortMenu by remember { mutableStateOf(false) }

  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically
  ) {
    LazyRow(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      modifier = Modifier.weight(1f)
    ) {
      items(filters) { filter ->
        val isSelected = filter == selectedFilter
        val displayName = if (isEnglish) {
          when (filter) {
            "服役中" -> Loc.t("in_service", true)
            "已退役" -> Loc.t("retired", true)
            "已卖出" -> Loc.t("sold", true)
            else -> Loc.t("all", true)
          }
        } else {
          filter
        }
        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (isSelected) MaterialTheme.colorScheme.onBackground else Color(0xFF2C2C2C))
            .clickable { onFilterSelected(filter) }
            .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
          Text(
            text = displayName,
            color = if (isSelected) MaterialTheme.colorScheme.background else TextSecondary,
            fontSize = 12.sp,
            fontWeight = if (isSelected) FontWeight.Medium else FontWeight.Normal
          )
        }
      }
    }

    Spacer(modifier = Modifier.width(8.dp))

    Box {
      val sortDisplay = if (isEnglish) {
        when (selectedSort) {
          SortOption.PRICE -> Loc.t("sort_price", true)
          SortOption.DAILY_COST -> Loc.t("sort_daily", true)
          SortOption.DAYS_USED -> Loc.t("sort_days", true)
          else -> Loc.t("sort_default", true)
        }
      } else {
        selectedSort.displayName
      }

      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
          .clickable { showSortMenu = true }
          .padding(vertical = 6.dp)
      ) {
        Icon(
          imageVector = SortCustom,
          contentDescription = "Sort",
          tint = TextSecondary,
          modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
          text = sortDisplay,
          color = TextSecondary,
          fontSize = 12.sp
        )
        Icon(
          imageVector = Icons.Default.ArrowDropDown,
          contentDescription = "Dropdown",
          tint = TextSecondary,
          modifier = Modifier.size(16.dp)
        )
      }

      DropdownMenu(
        expanded = showSortMenu,
        onDismissRequest = { showSortMenu = false },
        modifier = Modifier.background(MaterialTheme.colorScheme.surface)
      ) {
        SortOption.entries.forEach { option ->
          val display = if (isEnglish) {
            when (option) {
              SortOption.PRICE -> Loc.t("sort_price", true)
              SortOption.DAILY_COST -> Loc.t("sort_daily", true)
              SortOption.DAYS_USED -> Loc.t("sort_days", true)
              else -> Loc.t("sort_default", true)
            }
          } else {
            option.displayName
          }
          DropdownMenuItem(
            text = { Text(display, color = MaterialTheme.colorScheme.onBackground) },
            onClick = {
              onSortSelected(option)
              showSortMenu = false
            }
          )
        }
      }
    }
  }
}

@Composable
fun ItemsGrid(items: List<Item>, onItemClick: (Item) -> Unit) {
  LazyVerticalGrid(
    columns = GridCells.Fixed(2),
    horizontalArrangement = Arrangement.spacedBy(12.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
    modifier = Modifier.fillMaxSize()
  ) {
    items(items) { item ->
      ItemCard(item = item, onClick = { onItemClick(item) })
    }
  }
}

@Composable
fun ItemCard(item: Item, onClick: () -> Unit) {
  Card(
    modifier = Modifier
      .fillMaxWidth()
      .clickable { onClick() },
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, Color(0xFF2C2C2C))
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(12.dp)
    ) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(100.dp),
        contentAlignment = Alignment.Center
      ) {
        Box(
          modifier = Modifier
            .align(Alignment.TopEnd)
            .background(
              color = item.status.color.copy(alpha = 0.2f),
              shape = RoundedCornerShape(8.dp)
            )
            .padding(horizontal = 6.dp, vertical = 2.dp)
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
              modifier = Modifier
                .size(4.dp)
                .clip(CircleShape)
                .background(item.status.color)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = item.status.displayName,
              color = item.status.color,
              fontSize = 9.sp,
              fontWeight = FontWeight.Bold
            )
          }
        }

        val drawableId = getDrawableId(item.imageName)
        Image(
          painter = painterResource(id = drawableId),
          contentDescription = item.name,
          modifier = Modifier
            .size(80.dp)
            .clip(RoundedCornerShape(8.dp)),
          contentScale = ContentScale.Fit
        )
      }

      Spacer(modifier = Modifier.height(8.dp))

      Text(
        text = item.name,
        color = MaterialTheme.colorScheme.onBackground,
        fontSize = 13.sp,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )

      Spacer(modifier = Modifier.height(2.dp))

      Text(
        text = String.format("¥%.2f | 已使用 %d天", item.price, item.usedDays()),
        color = TextSecondary,
        fontSize = 10.sp,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )

      Spacer(modifier = Modifier.height(8.dp))

      Text(
        text = String.format("¥%.2f/天", item.dailyCost()),
        color = MaterialTheme.colorScheme.onBackground,
        fontSize = 16.sp,
        fontWeight = FontWeight.Bold
      )

      Spacer(modifier = Modifier.height(8.dp))

      if (item.status == ItemStatus.ACTIVE) {
        val progress = item.progress()
        Column(modifier = Modifier.fillMaxWidth()) {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .height(4.dp)
              .clip(RoundedCornerShape(2.dp))
              .background(Color(0xFF2C2C2C))
          ) {
            Box(
              modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(progress)
                .background(LimeGreen)
            )
          }
          Spacer(modifier = Modifier.height(2.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            val remaining = item.remainingDays()
            Text(
              text = if (remaining > 0) "还剩 ${remaining}天" else "已达预期",
              color = TextSecondary,
              fontSize = 9.sp
            )
            Icon(
              imageVector = Icons.Default.PlayArrow,
              contentDescription = "Progress",
              tint = LimeGreen,
              modifier = Modifier.size(10.dp)
            )
          }
        }
      } else {
        Text(
          text = if (item.status == ItemStatus.SOLD) "已累计卖出" else "已服役结束",
          color = TextSecondary,
          fontSize = 10.sp
        )
      }
    }
  }
}

@Composable
fun EmptyState(isEnglish: Boolean, isWish: Boolean) {
  Box(
    modifier = Modifier
      .fillMaxWidth()
      .height(260.dp),
    contentAlignment = Alignment.Center
  ) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
      Icon(
        imageVector = Icons.Default.Info,
        contentDescription = "Empty",
        tint = TextSecondary,
        modifier = Modifier.size(44.dp)
      )
      Spacer(modifier = Modifier.height(8.dp))
      Text(
        text = Loc.t(if (isWish) "no_wishes" else "no_items", isEnglish),
        color = TextSecondary,
        fontSize = 13.sp
      )
    }
  }
}

// --- Bottom Navigation Capsule ---
@Composable
fun BottomNavBarCapsule(
  isEnglish: Boolean,
  currentTab: String,
  onTabSelected: (String) -> Unit,
  onAddClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  Box(
    modifier = modifier
      .fillMaxWidth(0.92f)
      .height(60.dp)
      .clip(RoundedCornerShape(30.dp))
      .background(Color(0xE61E1E1E))
      .padding(horizontal = 16.dp),
    contentAlignment = Alignment.Center
  ) {
    Row(
      modifier = Modifier.fillMaxSize(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Row(
        modifier = Modifier.weight(1f),
        horizontalArrangement = Arrangement.SpaceEvenly
      ) {
        NavBarItem(
          label = Loc.t("app_title", isEnglish),
          icon = Icons.Default.Home,
          isSelected = currentTab == "有数",
          onClick = { onTabSelected("有数") }
        )
        NavBarItem(
          label = Loc.t("wishlist_title", isEnglish),
          icon = Icons.Default.FavoriteBorder,
          isSelected = currentTab == "心愿",
          onClick = { onTabSelected("心愿") }
        )
      }

      Box(
        modifier = Modifier
          .size(42.dp)
          .clip(CircleShape)
          .background(Color.White)
          .clickable { onAddClick() },
        contentAlignment = Alignment.Center
      ) {
        Icon(
          imageVector = Icons.Default.Add,
          contentDescription = "Add",
          tint = Color.Black,
          modifier = Modifier.size(22.dp)
        )
      }

      Row(
        modifier = Modifier.weight(1f),
        horizontalArrangement = Arrangement.SpaceEvenly
      ) {
        NavBarItem(
          label = Loc.t("trends_title", isEnglish),
          icon = Icons.ShowChartCustom,
          isSelected = currentTab == "趋势",
          onClick = { onTabSelected("趋势") }
        )
        NavBarItem(
          label = Loc.t("settings_title", isEnglish),
          icon = Icons.Default.Settings,
          isSelected = currentTab == "设置",
          onClick = { onTabSelected("设置") }
        )
      }
    }
  }
}

// --- Forms & Dialogs Implementation ---

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddItemDialog(isEnglish: Boolean, onDismiss: () -> Unit, onSave: (Item) -> Unit) {
  var name by remember { mutableStateOf("") }
  var priceStr by remember { mutableStateOf("") }
  var purchaseDateStr by remember {
    mutableStateOf(SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date()))
  }
  var category by remember { mutableStateOf("数码潮玩") }
  var lifespanStr by remember { mutableStateOf("1097") }
  var imageName by remember { mutableStateOf("default_bag") }

  var showCategoryDropdown by remember { mutableStateOf(false) }
  var showImageDropdown by remember { mutableStateOf(false) }

  val categories = listOf("衣服", "代步车辆", "保值小件", "数码潮玩", "运动装备", "其它")
  val imagePresets = mapOf(
    "iphone17" to "iPhone 17 Pro Max",
    "cherry_keyboard" to "Cherry键盘",
    "tesla_car" to "Tesla轿车",
    "sony_camera" to "Sony相机",
    "clothing_jacket" to "衣服外套",
    "default_bag" to "默认包装"
  )

  Dialog(onDismissRequest = onDismiss) {
    Card(
      modifier = Modifier
        .fillMaxWidth()
        .wrapContentHeight()
        .padding(16.dp),
      shape = RoundedCornerShape(16.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
      Column(
        modifier = Modifier
          .padding(16.dp)
          .verticalScroll(rememberScrollState())
      ) {
        Text(
          text = Loc.t("add_item", isEnglish),
          color = MaterialTheme.colorScheme.onBackground,
          fontSize = 18.sp,
          fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text(Loc.t("name", isEnglish), color = TextSecondary) },
          colors = TextFieldDefaults.colors(
            focusedTextColor = MaterialTheme.colorScheme.onBackground,
            unfocusedTextColor = MaterialTheme.colorScheme.onBackground,
            focusedContainerColor = Color.Transparent,
            unfocusedContainerColor = Color.Transparent
          ),
          modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
          value = priceStr,
          onValueChange = { priceStr = it },
          label = { Text(Loc.t("price", isEnglish), color = TextSecondary) },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          colors = TextFieldDefaults.colors(
            focusedTextColor = MaterialTheme.colorScheme.onBackground,
            unfocusedTextColor = MaterialTheme.colorScheme.onBackground,
            focusedContainerColor = Color.Transparent,
            unfocusedContainerColor = Color.Transparent
          ),
          modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
          value = purchaseDateStr,
          onValueChange = { purchaseDateStr = it },
          label = { Text(Loc.t("purchase_date", isEnglish), color = TextSecondary) },
          colors = TextFieldDefaults.colors(
            focusedTextColor = MaterialTheme.colorScheme.onBackground,
            unfocusedTextColor = MaterialTheme.colorScheme.onBackground,
            focusedContainerColor = Color.Transparent,
            unfocusedContainerColor = Color.Transparent
          ),
          modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))

        Box(modifier = Modifier.fillMaxWidth()) {
          OutlinedTextField(
            value = category,
            onValueChange = {},
            readOnly = true,
            label = { Text(Loc.t("category", isEnglish), color = TextSecondary) },
            colors = TextFieldDefaults.colors(
              focusedTextColor = MaterialTheme.colorScheme.onBackground,
              unfocusedTextColor = MaterialTheme.colorScheme.onBackground,
              focusedContainerColor = Color.Transparent,
              unfocusedContainerColor = Color.Transparent
            ),
            modifier = Modifier.fillMaxWidth(),
            trailingIcon = {
              IconButton(onClick = { showCategoryDropdown = true }) {
                Icon(imageVector = Icons.Default.ArrowDropDown, contentDescription = "Dropdown", tint = TextSecondary)
              }
            }
          )
          DropdownMenu(
            expanded = showCategoryDropdown,
            onDismissRequest = { showCategoryDropdown = false },
            modifier = Modifier.background(MaterialTheme.colorScheme.surface)
          ) {
            categories.forEach { cat ->
              DropdownMenuItem(
                text = { Text(cat, color = MaterialTheme.colorScheme.onBackground) },
                onClick = {
                  category = cat
                  showCategoryDropdown = false
                }
              )
            }
          }
        }
        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
          value = lifespanStr,
          onValueChange = { lifespanStr = it },
          label = { Text(Loc.t("expected_life", isEnglish), color = TextSecondary) },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          colors = TextFieldDefaults.colors(
            focusedTextColor = MaterialTheme.colorScheme.onBackground,
            unfocusedTextColor = MaterialTheme.colorScheme.onBackground,
            focusedContainerColor = Color.Transparent,
            unfocusedContainerColor = Color.Transparent
          ),
          modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))

        Box(modifier = Modifier.fillMaxWidth()) {
          OutlinedTextField(
            value = imagePresets[imageName] ?: "默认",
            onValueChange = {},
            readOnly = true,
            label = { Text(Loc.t("sticker_icon", isEnglish), color = TextSecondary) },
            colors = TextFieldDefaults.colors(
              focusedTextColor = MaterialTheme.colorScheme.onBackground,
              unfocusedTextColor = MaterialTheme.colorScheme.onBackground,
              focusedContainerColor = Color.Transparent,
              unfocusedContainerColor = Color.Transparent
            ),
            modifier = Modifier.fillMaxWidth(),
            trailingIcon = {
              IconButton(onClick = { showImageDropdown = true }) {
                Icon(imageVector = Icons.Default.ArrowDropDown, contentDescription = "Dropdown", tint = TextSecondary)
              }
            }
          )
          DropdownMenu(
            expanded = showImageDropdown,
            onDismissRequest = { showImageDropdown = false },
            modifier = Modifier.background(MaterialTheme.colorScheme.surface)
          ) {
            imagePresets.forEach { (key, display) ->
              DropdownMenuItem(
                text = { Text(display, color = MaterialTheme.colorScheme.onBackground) },
                onClick = {
                  imageName = key
                  showImageDropdown = false
                }
              )
            }
          }
        }
        Spacer(modifier = Modifier.height(16.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.End
        ) {
          TextButton(onClick = onDismiss) {
            Text(Loc.t("cancel", isEnglish), color = TextSecondary)
          }
          Spacer(modifier = Modifier.width(8.dp))
          Button(
            onClick = {
              val price = priceStr.toDoubleOrNull() ?: 0.0
              val lifespan = lifespanStr.toIntOrNull() ?: 1097
              val dateMs = parseDate(purchaseDateStr)
              val item = Item(
                name = name.ifEmpty { "未命名物品" },
                price = price,
                purchaseDate = dateMs,
                category = category,
                status = ItemStatus.ACTIVE,
                targetLifespanDays = lifespan,
                imageName = imageName
              )
              onSave(item)
            },
            colors = ButtonDefaults.buttonColors(containerColor = LimeGreen)
          ) {
            Text(Loc.t("save", isEnglish), color = Color.Black)
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddWishDialog(isEnglish: Boolean, onDismiss: () -> Unit, onSave: (WishItem) -> Unit) {
  var name by remember { mutableStateOf("") }
  var priceStr by remember { mutableStateOf("") }
  var category by remember { mutableStateOf("数码潮玩") }
  var note by remember { mutableStateOf("") }
  var imageName by remember { mutableStateOf("default_bag") }

  var showCategoryDropdown by remember { mutableStateOf(false) }
  var showImageDropdown by remember { mutableStateOf(false) }

  val categories = listOf("衣服", "代步车辆", "保值小件", "数码潮玩", "运动装备", "其它")
  val imagePresets = mapOf(
    "iphone17" to "iPhone 17 Pro Max",
    "cherry_keyboard" to "Cherry键盘",
    "tesla_car" to "Tesla轿车",
    "sony_camera" to "Sony相机",
    "clothing_jacket" to "衣服外套",
    "default_bag" to "默认包装"
  )

  Dialog(onDismissRequest = onDismiss) {
    Card(
      modifier = Modifier
        .fillMaxWidth()
        .wrapContentHeight()
        .padding(16.dp),
      shape = RoundedCornerShape(16.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
      Column(
        modifier = Modifier
          .padding(16.dp)
          .verticalScroll(rememberScrollState())
      ) {
        Text(
          text = Loc.t("add_wish", isEnglish),
          color = MaterialTheme.colorScheme.onBackground,
          fontSize = 18.sp,
          fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text(Loc.t("name", isEnglish), color = TextSecondary) },
          colors = TextFieldDefaults.colors(
            focusedTextColor = MaterialTheme.colorScheme.onBackground,
            unfocusedTextColor = MaterialTheme.colorScheme.onBackground,
            focusedContainerColor = Color.Transparent,
            unfocusedContainerColor = Color.Transparent
          ),
          modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
          value = priceStr,
          onValueChange = { priceStr = it },
          label = { Text(Loc.t("wish_price", isEnglish), color = TextSecondary) },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          colors = TextFieldDefaults.colors(
            focusedTextColor = MaterialTheme.colorScheme.onBackground,
            unfocusedTextColor = MaterialTheme.colorScheme.onBackground,
            focusedContainerColor = Color.Transparent,
            unfocusedContainerColor = Color.Transparent
          ),
          modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
          value = note,
          onValueChange = { note = it },
          label = { Text("备注 / 心愿描述", color = TextSecondary) },
          colors = TextFieldDefaults.colors(
            focusedTextColor = MaterialTheme.colorScheme.onBackground,
            unfocusedTextColor = MaterialTheme.colorScheme.onBackground,
            focusedContainerColor = Color.Transparent,
            unfocusedContainerColor = Color.Transparent
          ),
          modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))

        Box(modifier = Modifier.fillMaxWidth()) {
          OutlinedTextField(
            value = category,
            onValueChange = {},
            readOnly = true,
            label = { Text(Loc.t("category", isEnglish), color = TextSecondary) },
            colors = TextFieldDefaults.colors(
              focusedTextColor = MaterialTheme.colorScheme.onBackground,
              unfocusedTextColor = MaterialTheme.colorScheme.onBackground,
              focusedContainerColor = Color.Transparent,
              unfocusedContainerColor = Color.Transparent
            ),
            modifier = Modifier.fillMaxWidth(),
            trailingIcon = {
              IconButton(onClick = { showCategoryDropdown = true }) {
                Icon(imageVector = Icons.Default.ArrowDropDown, contentDescription = "Dropdown", tint = TextSecondary)
              }
            }
          )
          DropdownMenu(
            expanded = showCategoryDropdown,
            onDismissRequest = { showCategoryDropdown = false },
            modifier = Modifier.background(MaterialTheme.colorScheme.surface)
          ) {
            categories.forEach { cat ->
              DropdownMenuItem(
                text = { Text(cat, color = MaterialTheme.colorScheme.onBackground) },
                onClick = {
                  category = cat
                  showCategoryDropdown = false
                }
              )
            }
          }
        }
        Spacer(modifier = Modifier.height(8.dp))

        Box(modifier = Modifier.fillMaxWidth()) {
          OutlinedTextField(
            value = imagePresets[imageName] ?: "默认",
            onValueChange = {},
            readOnly = true,
            label = { Text(Loc.t("sticker_icon", isEnglish), color = TextSecondary) },
            colors = TextFieldDefaults.colors(
              focusedTextColor = MaterialTheme.colorScheme.onBackground,
              unfocusedTextColor = MaterialTheme.colorScheme.onBackground,
              focusedContainerColor = Color.Transparent,
              unfocusedContainerColor = Color.Transparent
            ),
            modifier = Modifier.fillMaxWidth(),
            trailingIcon = {
              IconButton(onClick = { showImageDropdown = true }) {
                Icon(imageVector = Icons.Default.ArrowDropDown, contentDescription = "Dropdown", tint = TextSecondary)
              }
            }
          )
          DropdownMenu(
            expanded = showImageDropdown,
            onDismissRequest = { showImageDropdown = false },
            modifier = Modifier.background(MaterialTheme.colorScheme.surface)
          ) {
            imagePresets.forEach { (key, display) ->
              DropdownMenuItem(
                text = { Text(display, color = MaterialTheme.colorScheme.onBackground) },
                onClick = {
                  imageName = key
                  showImageDropdown = false
                }
              )
            }
          }
        }
        Spacer(modifier = Modifier.height(16.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.End
        ) {
          TextButton(onClick = onDismiss) {
            Text(Loc.t("cancel", isEnglish), color = TextSecondary)
          }
          Spacer(modifier = Modifier.width(8.dp))
          Button(
            onClick = {
              val price = priceStr.toDoubleOrNull() ?: 0.0
              val wish = WishItem(
                name = name.ifEmpty { "未命名心愿" },
                price = price,
                category = category,
                note = note,
                imageName = imageName
              )
              onSave(wish)
            },
            colors = ButtonDefaults.buttonColors(containerColor = LimeGreen)
          ) {
            Text(Loc.t("save", isEnglish), color = Color.Black)
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditWishDialog(
  isEnglish: Boolean,
  wish: WishItem,
  onDismiss: () -> Unit,
  onSave: (WishItem) -> Unit,
  onDelete: () -> Unit
) {
  var name by remember { mutableStateOf(wish.name) }
  var priceStr by remember { mutableStateOf(wish.price.toString()) }
  var category by remember { mutableStateOf(wish.category) }
  var note by remember { mutableStateOf(wish.note) }
  var imageName by remember { mutableStateOf(wish.imageName ?: "default_bag") }

  var showCategoryDropdown by remember { mutableStateOf(false) }
  var showImageDropdown by remember { mutableStateOf(false) }

  val categories = listOf("衣服", "代步车辆", "保值小件", "数码潮玩", "运动装备", "其它")
  val imagePresets = mapOf(
    "iphone17" to "iPhone 17 Pro Max",
    "cherry_keyboard" to "Cherry键盘",
    "tesla_car" to "Tesla轿车",
    "sony_camera" to "Sony相机",
    "clothing_jacket" to "衣服外套",
    "default_bag" to "默认包装"
  )

  Dialog(onDismissRequest = onDismiss) {
    Card(
      modifier = Modifier
        .fillMaxWidth()
        .wrapContentHeight()
        .padding(16.dp),
      shape = RoundedCornerShape(16.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
      Column(
        modifier = Modifier
          .padding(16.dp)
          .verticalScroll(rememberScrollState())
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = Loc.t("edit_wish", isEnglish),
            color = MaterialTheme.colorScheme.onBackground,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
          )
          IconButton(onClick = onDelete) {
            Icon(imageVector = Icons.Default.Delete, contentDescription = "Delete", tint = Color.Red)
          }
        }
        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text(Loc.t("name", isEnglish), color = TextSecondary) },
          colors = TextFieldDefaults.colors(
            focusedTextColor = MaterialTheme.colorScheme.onBackground,
            unfocusedTextColor = MaterialTheme.colorScheme.onBackground,
            focusedContainerColor = Color.Transparent,
            unfocusedContainerColor = Color.Transparent
          ),
          modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
          value = priceStr,
          onValueChange = { priceStr = it },
          label = { Text(Loc.t("wish_price", isEnglish), color = TextSecondary) },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          colors = TextFieldDefaults.colors(
            focusedTextColor = MaterialTheme.colorScheme.onBackground,
            unfocusedTextColor = MaterialTheme.colorScheme.onBackground,
            focusedContainerColor = Color.Transparent,
            unfocusedContainerColor = Color.Transparent
          ),
          modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
          value = note,
          onValueChange = { note = it },
          label = { Text("备注 / 心愿描述", color = TextSecondary) },
          colors = TextFieldDefaults.colors(
            focusedTextColor = MaterialTheme.colorScheme.onBackground,
            unfocusedTextColor = MaterialTheme.colorScheme.onBackground,
            focusedContainerColor = Color.Transparent,
            unfocusedContainerColor = Color.Transparent
          ),
          modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))

        Box(modifier = Modifier.fillMaxWidth()) {
          OutlinedTextField(
            value = category,
            onValueChange = {},
            readOnly = true,
            label = { Text(Loc.t("category", isEnglish), color = TextSecondary) },
            colors = TextFieldDefaults.colors(
              focusedTextColor = MaterialTheme.colorScheme.onBackground,
              unfocusedTextColor = MaterialTheme.colorScheme.onBackground,
              focusedContainerColor = Color.Transparent,
              unfocusedContainerColor = Color.Transparent
            ),
            modifier = Modifier.fillMaxWidth(),
            trailingIcon = {
              IconButton(onClick = { showCategoryDropdown = true }) {
                Icon(imageVector = Icons.Default.ArrowDropDown, contentDescription = "Dropdown", tint = TextSecondary)
              }
            }
          )
          DropdownMenu(
            expanded = showCategoryDropdown,
            onDismissRequest = { showCategoryDropdown = false },
            modifier = Modifier.background(MaterialTheme.colorScheme.surface)
          ) {
            categories.forEach { cat ->
              DropdownMenuItem(
                text = { Text(cat, color = MaterialTheme.colorScheme.onBackground) },
                onClick = {
                  category = cat
                  showCategoryDropdown = false
                }
              )
            }
          }
        }
        Spacer(modifier = Modifier.height(8.dp))

        Box(modifier = Modifier.fillMaxWidth()) {
          OutlinedTextField(
            value = imagePresets[imageName] ?: "默认",
            onValueChange = {},
            readOnly = true,
            label = { Text(Loc.t("sticker_icon", isEnglish), color = TextSecondary) },
            colors = TextFieldDefaults.colors(
              focusedTextColor = MaterialTheme.colorScheme.onBackground,
              unfocusedTextColor = MaterialTheme.colorScheme.onBackground,
              focusedContainerColor = Color.Transparent,
              unfocusedContainerColor = Color.Transparent
            ),
            modifier = Modifier.fillMaxWidth(),
            trailingIcon = {
              IconButton(onClick = { showImageDropdown = true }) {
                Icon(imageVector = Icons.Default.ArrowDropDown, contentDescription = "Dropdown", tint = TextSecondary)
              }
            }
          )
          DropdownMenu(
            expanded = showImageDropdown,
            onDismissRequest = { showImageDropdown = false },
            modifier = Modifier.background(MaterialTheme.colorScheme.surface)
          ) {
            imagePresets.forEach { (key, display) ->
              DropdownMenuItem(
                text = { Text(display, color = MaterialTheme.colorScheme.onBackground) },
                onClick = {
                  imageName = key
                  showImageDropdown = false
                }
              )
            }
          }
        }
        Spacer(modifier = Modifier.height(16.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.End
        ) {
          TextButton(onClick = onDismiss) {
            Text(Loc.t("cancel", isEnglish), color = TextSecondary)
          }
          Spacer(modifier = Modifier.width(8.dp))
          Button(
            onClick = {
              val price = priceStr.toDoubleOrNull() ?: wish.price
              val updatedWish = wish.copy(
                name = name.ifEmpty { wish.name },
                price = price,
                category = category,
                note = note,
                imageName = imageName
              )
              onSave(updatedWish)
            },
            colors = ButtonDefaults.buttonColors(containerColor = LimeGreen)
          ) {
            Text(Loc.t("save", isEnglish), color = Color.Black)
          }
        }
      }
    }
  }
}

// --- Utility and Custom Composable Helpers ---

fun getDrawableId(imageName: String?): Int {
  return when (imageName) {
    "iphone17" -> R.drawable.iphone17
    "cherry_keyboard" -> R.drawable.cherry_keyboard
    "tesla_car" -> R.drawable.tesla_car
    "sony_camera" -> R.drawable.sony_camera
    "clothing_jacket" -> R.drawable.clothing_jacket
    "default_bag" -> R.drawable.default_bag
    else -> R.drawable.default_bag
  }
}

fun parseDate(dateStr: String): Long {
  return try {
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    sdf.parse(dateStr)?.time ?: System.currentTimeMillis()
  } catch (e: Exception) {
    System.currentTimeMillis()
  }
}

@Composable
fun SegmentedProgressBar(activeCount: Int, retiredCount: Int, soldCount: Int) {
  val total = activeCount + retiredCount + soldCount
  if (total == 0) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(8.dp)
        .clip(RoundedCornerShape(4.dp))
        .background(Color(0xFF2C2C2C))
    )
    return
  }

  val activeWeight = activeCount.toFloat() / total
  val retiredWeight = retiredCount.toFloat() / total
  val soldWeight = soldCount.toFloat() / total

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .height(8.dp)
      .clip(RoundedCornerShape(4.dp))
  ) {
    if (activeCount > 0) {
      Box(
        modifier = Modifier
          .fillMaxHeight()
          .weight(activeWeight)
          .background(LimeGreen)
      )
    }
    if (retiredCount > 0) {
      Box(
        modifier = Modifier
          .fillMaxHeight()
          .weight(retiredWeight)
          .background(OrangeAlert)
      )
    }
    if (soldCount > 0) {
      Box(
        modifier = Modifier
          .fillMaxHeight()
          .weight(soldWeight)
          .background(TextSecondary)
      )
    }
  }
}

@Composable
fun StatusLegendItem(label: String, count: Int, color: Color) {
  Row(verticalAlignment = Alignment.CenterVertically) {
    Box(
      modifier = Modifier
        .size(8.dp)
        .clip(CircleShape)
        .background(color)
    )
    Spacer(modifier = Modifier.width(6.dp))
    Text(
      text = "$label: $count",
      color = TextSecondary,
      fontSize = 11.sp
    )
  }
}

@Composable
fun NavBarItem(
  label: String,
  icon: ImageVector,
  isSelected: Boolean,
  onClick: () -> Unit
) {
  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    modifier = Modifier
      .clickable(
        onClick = onClick,
        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
        indication = null
      )
      .padding(4.dp)
  ) {
    Icon(
      imageVector = icon,
      contentDescription = label,
      tint = if (isSelected) LimeGreen else TextSecondary,
      modifier = Modifier.size(20.dp)
    )
    Spacer(modifier = Modifier.height(2.dp))
    Text(
      text = label,
      color = if (isSelected) LimeGreen else TextSecondary,
      fontSize = 9.sp,
      fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
    )
  }
}

val SortCustom: ImageVector
  get() = ImageVector.Builder(
    name = "SortCustom",
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f
  ).apply {
    path(
      stroke = SolidColor(Color.White),
      strokeLineWidth = 2f
    ) {
      moveTo(4f, 6f)
      lineTo(20f, 6f)
      moveTo(4f, 12f)
      lineTo(16f, 12f)
      moveTo(4f, 18f)
      lineTo(12f, 18f)
    }
  }.build()

val Icons.ShowChartCustom: ImageVector
  get() = ImageVector.Builder(
    name = "ShowChartCustom",
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f
  ).apply {
    path(
      stroke = SolidColor(Color.White),
      strokeLineWidth = 2f
    ) {
      moveTo(3.5f, 18.5f)
      lineTo(9.5f, 12.5f)
      lineTo(13.5f, 15.5f)
      lineTo(20.5f, 6.5f)
    }
  }.build()

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditItemDialog(
  isEnglish: Boolean,
  item: Item,
  onDismiss: () -> Unit,
  onSave: (Item) -> Unit,
  onDelete: () -> Unit
) {
  var name by remember { mutableStateOf(item.name) }
  var priceStr by remember { mutableStateOf(item.price.toString()) }
  var purchaseDateStr by remember {
    mutableStateOf(SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(item.purchaseDate)))
  }
  var category by remember { mutableStateOf(item.category) }
  var lifespanStr by remember { mutableStateOf(item.targetLifespanDays.toString()) }
  var imageName by remember { mutableStateOf(item.imageName ?: "default_bag") }
  var status by remember { mutableStateOf(item.status) }
  var soldPriceStr by remember { mutableStateOf(item.soldPrice?.toString() ?: "") }
  var retiredDateStr by remember {
    mutableStateOf(
      item.retiredDate?.let {
        SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(it))
      } ?: SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
    )
  }

  var showCategoryDropdown by remember { mutableStateOf(false) }
  var showImageDropdown by remember { mutableStateOf(false) }
  var showStatusDropdown by remember { mutableStateOf(false) }

  val categories = listOf("衣服", "代步车辆", "保值小件", "数码潮玩", "运动装备", "其它")
  val imagePresets = mapOf(
    "iphone17" to "iPhone 17 Pro Max",
    "cherry_keyboard" to "Cherry键盘",
    "tesla_car" to "Tesla轿车",
    "sony_camera" to "Sony相机",
    "clothing_jacket" to "衣服外套",
    "default_bag" to "默认包装"
  )

  Dialog(onDismissRequest = onDismiss) {
    Card(
      modifier = Modifier
        .fillMaxWidth()
        .wrapContentHeight()
        .padding(16.dp),
      shape = RoundedCornerShape(16.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
      Column(
        modifier = Modifier
          .padding(16.dp)
          .verticalScroll(rememberScrollState())
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = Loc.t("edit_item", isEnglish),
            color = MaterialTheme.colorScheme.onBackground,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
          )
          IconButton(onClick = onDelete) {
            Icon(imageVector = Icons.Default.Delete, contentDescription = "Delete", tint = Color.Red)
          }
        }
        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text(Loc.t("name", isEnglish), color = TextSecondary) },
          colors = TextFieldDefaults.colors(
            focusedTextColor = MaterialTheme.colorScheme.onBackground,
            unfocusedTextColor = MaterialTheme.colorScheme.onBackground,
            focusedContainerColor = Color.Transparent,
            unfocusedContainerColor = Color.Transparent
          ),
          modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
          value = priceStr,
          onValueChange = { priceStr = it },
          label = { Text(Loc.t("price", isEnglish), color = TextSecondary) },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          colors = TextFieldDefaults.colors(
            focusedTextColor = MaterialTheme.colorScheme.onBackground,
            unfocusedTextColor = MaterialTheme.colorScheme.onBackground,
            focusedContainerColor = Color.Transparent,
            unfocusedContainerColor = Color.Transparent
          ),
          modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
          value = purchaseDateStr,
          onValueChange = { purchaseDateStr = it },
          label = { Text(Loc.t("purchase_date", isEnglish), color = TextSecondary) },
          colors = TextFieldDefaults.colors(
            focusedTextColor = MaterialTheme.colorScheme.onBackground,
            unfocusedTextColor = MaterialTheme.colorScheme.onBackground,
            focusedContainerColor = Color.Transparent,
            unfocusedContainerColor = Color.Transparent
          ),
          modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))

        // Status field
        Box(modifier = Modifier.fillMaxWidth()) {
          OutlinedTextField(
            value = when (status) {
              ItemStatus.ACTIVE -> Loc.t("in_service", isEnglish)
              ItemStatus.RETIRED -> Loc.t("retired", isEnglish)
              ItemStatus.SOLD -> Loc.t("sold", isEnglish)
            },
            onValueChange = {},
            readOnly = true,
            label = { Text(Loc.t("status", isEnglish), color = TextSecondary) },
            colors = TextFieldDefaults.colors(
              focusedTextColor = MaterialTheme.colorScheme.onBackground,
              unfocusedTextColor = MaterialTheme.colorScheme.onBackground,
              focusedContainerColor = Color.Transparent,
              unfocusedContainerColor = Color.Transparent
            ),
            modifier = Modifier.fillMaxWidth(),
            trailingIcon = {
              IconButton(onClick = { showStatusDropdown = true }) {
                Icon(imageVector = Icons.Default.ArrowDropDown, contentDescription = "Dropdown", tint = TextSecondary)
              }
            }
          )
          DropdownMenu(
            expanded = showStatusDropdown,
            onDismissRequest = { showStatusDropdown = false },
            modifier = Modifier.background(MaterialTheme.colorScheme.surface)
          ) {
            ItemStatus.entries.forEach { statusEnum ->
              DropdownMenuItem(
                text = {
                  Text(
                    text = when (statusEnum) {
                      ItemStatus.ACTIVE -> Loc.t("in_service", isEnglish)
                      ItemStatus.RETIRED -> Loc.t("retired", isEnglish)
                      ItemStatus.SOLD -> Loc.t("sold", isEnglish)
                    },
                    color = MaterialTheme.colorScheme.onBackground
                  )
                },
                onClick = {
                  status = statusEnum
                  showStatusDropdown = false
                }
              )
            }
          }
        }
        Spacer(modifier = Modifier.height(8.dp))

        // Optional sold price / retired date fields
        if (status == ItemStatus.SOLD) {
          OutlinedTextField(
            value = soldPriceStr,
            onValueChange = { soldPriceStr = it },
            label = { Text("变卖金额 (元)", color = TextSecondary) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            colors = TextFieldDefaults.colors(
              focusedTextColor = MaterialTheme.colorScheme.onBackground,
              unfocusedTextColor = MaterialTheme.colorScheme.onBackground,
              focusedContainerColor = Color.Transparent,
              unfocusedContainerColor = Color.Transparent
            ),
            modifier = Modifier.fillMaxWidth()
          )
          Spacer(modifier = Modifier.height(8.dp))
        }

        if (status == ItemStatus.RETIRED || status == ItemStatus.SOLD) {
          OutlinedTextField(
            value = retiredDateStr,
            onValueChange = { retiredDateStr = it },
            label = { Text("退役/售出日期 (YYYY-MM-DD)", color = TextSecondary) },
            colors = TextFieldDefaults.colors(
              focusedTextColor = MaterialTheme.colorScheme.onBackground,
              unfocusedTextColor = MaterialTheme.colorScheme.onBackground,
              focusedContainerColor = Color.Transparent,
              unfocusedContainerColor = Color.Transparent
            ),
            modifier = Modifier.fillMaxWidth()
          )
          Spacer(modifier = Modifier.height(8.dp))
        }

        OutlinedTextField(
          value = lifespanStr,
          onValueChange = { lifespanStr = it },
          label = { Text(Loc.t("expected_life", isEnglish), color = TextSecondary) },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          colors = TextFieldDefaults.colors(
            focusedTextColor = MaterialTheme.colorScheme.onBackground,
            unfocusedTextColor = MaterialTheme.colorScheme.onBackground,
            focusedContainerColor = Color.Transparent,
            unfocusedContainerColor = Color.Transparent
          ),
          modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))

        Box(modifier = Modifier.fillMaxWidth()) {
          OutlinedTextField(
            value = category,
            onValueChange = {},
            readOnly = true,
            label = { Text(Loc.t("category", isEnglish), color = TextSecondary) },
            colors = TextFieldDefaults.colors(
              focusedTextColor = MaterialTheme.colorScheme.onBackground,
              unfocusedTextColor = MaterialTheme.colorScheme.onBackground,
              focusedContainerColor = Color.Transparent,
              unfocusedContainerColor = Color.Transparent
            ),
            modifier = Modifier.fillMaxWidth(),
            trailingIcon = {
              IconButton(onClick = { showCategoryDropdown = true }) {
                Icon(imageVector = Icons.Default.ArrowDropDown, contentDescription = "Dropdown", tint = TextSecondary)
              }
            }
          )
          DropdownMenu(
            expanded = showCategoryDropdown,
            onDismissRequest = { showCategoryDropdown = false },
            modifier = Modifier.background(MaterialTheme.colorScheme.surface)
          ) {
            categories.forEach { cat ->
              DropdownMenuItem(
                text = { Text(cat, color = MaterialTheme.colorScheme.onBackground) },
                onClick = {
                  category = cat
                  showCategoryDropdown = false
                }
              )
            }
          }
        }
        Spacer(modifier = Modifier.height(8.dp))

        Box(modifier = Modifier.fillMaxWidth()) {
          OutlinedTextField(
            value = imagePresets[imageName] ?: "默认",
            onValueChange = {},
            readOnly = true,
            label = { Text(Loc.t("sticker_icon", isEnglish), color = TextSecondary) },
            colors = TextFieldDefaults.colors(
              focusedTextColor = MaterialTheme.colorScheme.onBackground,
              unfocusedTextColor = MaterialTheme.colorScheme.onBackground,
              focusedContainerColor = Color.Transparent,
              unfocusedContainerColor = Color.Transparent
            ),
            modifier = Modifier.fillMaxWidth(),
            trailingIcon = {
              IconButton(onClick = { showImageDropdown = true }) {
                Icon(imageVector = Icons.Default.ArrowDropDown, contentDescription = "Dropdown", tint = TextSecondary)
              }
            }
          )
          DropdownMenu(
            expanded = showImageDropdown,
            onDismissRequest = { showImageDropdown = false },
            modifier = Modifier.background(MaterialTheme.colorScheme.surface)
          ) {
            imagePresets.forEach { (key, display) ->
              DropdownMenuItem(
                text = { Text(display, color = MaterialTheme.colorScheme.onBackground) },
                onClick = {
                  imageName = key
                  showImageDropdown = false
                }
              )
            }
          }
        }
        Spacer(modifier = Modifier.height(16.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.End
        ) {
          TextButton(onClick = onDismiss) {
            Text(Loc.t("cancel", isEnglish), color = TextSecondary)
          }
          Spacer(modifier = Modifier.width(8.dp))
          Button(
            onClick = {
              val price = priceStr.toDoubleOrNull() ?: item.price
              val lifespan = lifespanStr.toIntOrNull() ?: item.targetLifespanDays
              val dateMs = parseDate(purchaseDateStr)
              val soldPrice = if (status == ItemStatus.SOLD) soldPriceStr.toDoubleOrNull() else null
              val retiredDate = if (status == ItemStatus.RETIRED || status == ItemStatus.SOLD) parseDate(retiredDateStr) else null
              val updatedItem = item.copy(
                name = name.ifEmpty { item.name },
                price = price,
                purchaseDate = dateMs,
                category = category,
                status = status,
                targetLifespanDays = lifespan,
                retiredDate = retiredDate,
                soldPrice = soldPrice,
                imageName = imageName
              )
              onSave(updatedItem)
            },
            colors = ButtonDefaults.buttonColors(containerColor = LimeGreen)
          ) {
            Text(Loc.t("save", isEnglish), color = Color.Black)
          }
        }
      }
    }
  }
}
