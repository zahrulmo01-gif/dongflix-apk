package com.dongflix

import android.content.Intent
import android.graphics.Color as AndroidColor
import android.graphics.Typeface
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import coil.compose.AsyncImage
import com.google.firebase.database.*
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.launch
import java.util.*

class CatalogActivity : ComponentActivity() {

    companion object {
        private const val FIREBASE_DB_URL =
            "https://donghu-91808-default-rtdb.asia-southeast1.firebasedatabase.app"
        private const val CATALOG_URL = "https://dongflix-api1.zahrulmo01.workers.dev/"

        private const val FILTER_SEMUA = 0
        private const val FILTER_DONGHUA = 1

        private const val STATUS_ALL = 0
        private const val STATUS_ONGOING = 1
        private const val STATUS_COMPLETED = 2

        private const val SORT_DEFAULT = 0
        private const val SORT_TITLE_ASC = 1
        private const val SORT_TITLE_DESC = 2
        private const val SORT_POPULAR = 3

        private const val PAGE_SIZE = 18

        private val BASE_CATEGORIES = arrayOf(
            "Action", "Adventure", "Comedy", "Cultivation", "Demons",
            "Drama", "Fantasy", "Game", "Historical", "Isekai",
            "Martial Arts", "Mystery", "Reincarnation", "Romance",
            "Sci-Fi", "Slice of Life", "Super Power", "Supernatural",
            "Suspense", "Thriller", "Time Travel", "Urban Fantasy"
        )
    }

    private var viewsTotalRef: DatabaseReference? = null
    private var viewsTotalListener: ValueEventListener? = null
    private val paginationHandler = Handler(Looper.getMainLooper())

    private var allDataList by mutableStateOf<List<HashMap<String, Any>>>(emptyList())
    private val availableCategories = mutableStateListOf("Semua Kategori", *BASE_CATEGORIES)
    private val viewsTotalMap = mutableStateMapOf<String, Long>()

    private var activeFilter by mutableIntStateOf(FILTER_SEMUA)
    private var activeStatusFilter by mutableIntStateOf(STATUS_ALL)
    private var activeSortMode by mutableIntStateOf(SORT_DEFAULT)
    private var selectedCategory by mutableStateOf("Semua Kategori")
    private var incomingFilterType by mutableStateOf("all")
    private var baseHeaderTitle by mutableStateOf("Katalog Donghua")

    private var currentLimit by mutableIntStateOf(PAGE_SIZE)
    private var isCatalogLoading by mutableStateOf(true)
    private var isLoadingMore by mutableStateOf(false)
    private var isMiniActive by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        WindowCompat.setDecorFitsSystemWindows(window, false)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            window.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS)
            window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility =
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
            window.statusBarColor = AndroidColor.TRANSPARENT
            window.navigationBarColor = AndroidColor.parseColor("#0B0C10")
        }

        applyIncomingMainSectionPreset()
        updateMiniPlayerState()
        val outfitFamily = FontFamily(loadOutfitTypeface())

        val cachedJson = DongflixPlayerManager.getInstance().cachedAllCatalogJson
        if (cachedJson.isNotBlank()) {
            val cachedList = parseCatalogJson(cachedJson)
            if (cachedList.isNotEmpty()) {
                isCatalogLoading = false
                allDataList = cachedList
                rebuildCategoriesFromCatalog(allDataList)
            }
        }

        setContent {
            CatalogScreen(
                headerTitle = baseHeaderTitle,
                allData = allDataList,
                availableCategories = availableCategories,
                viewsTotalMap = viewsTotalMap,
                activeFilter = activeFilter,
                activeStatusFilter = activeStatusFilter,
                activeSortMode = activeSortMode,
                selectedCategory = selectedCategory,
                incomingFilterType = incomingFilterType,
                currentLimit = currentLimit,
                isLoading = isCatalogLoading,
                isLoadingMore = isLoadingMore,
                isMiniActive = isMiniActive,
                fontFamily = outfitFamily,
                onBackClick = { finish() },
                onSelectFilter = { f ->
                    if (activeFilter != f) {
                        activeFilter = f
                        currentLimit = PAGE_SIZE
                    }
                },
                onApplyFilterSheet = { st, sort, cat ->
                    if ("movie" != incomingFilterType) incomingFilterType = "all"
                    activeStatusFilter = st
                    activeSortMode = sort
                    selectedCategory = cat
                    currentLimit = PAGE_SIZE
                },
                onResetFilterSheet = {
                    incomingFilterType = "all"
                    activeStatusFilter = STATUS_ALL
                    activeSortMode = SORT_DEFAULT
                    selectedCategory = "Semua Kategori"
                    baseHeaderTitle = "Katalog Donghua"
                    currentLimit = PAGE_SIZE
                },
                onLoadMore = { filteredSize ->
                    if (!isLoadingMore && currentLimit < filteredSize) {
                        isLoadingMore = true
                        paginationHandler.postDelayed({
                            currentLimit += PAGE_SIZE
                            isLoadingMore = false
                        }, 250)
                    }
                },
                onItemClick = { item ->
                    val slug = safeStr(item, "slug", "")
                    if (slug.isNotEmpty()) {
                        startActivity(Intent(this, WatchActivity::class.java).apply {
                            putExtra("slug", slug)
                        })
                        overridePendingTransition(R.anim.slide_up_enter, R.anim.no_anim)
                    } else {
                        startActivity(Intent(this, DetailActivity::class.java).apply {
                            putExtra("url", safeStr(item, "url", ""))
                            putExtra("title", safeStr(item, "title", ""))
                            putExtra("image", safeStr(item, "cover", ""))
                        })
                    }
                }
            )
        }

        attachFirebaseViewsListener()

        val req = RequestNetwork(this)
        req.startRequestNetwork("GET", CATALOG_URL, "", object : RequestNetwork.RequestListener {
            override fun onResponse(tag: String, response: String, responseHeaders: HashMap<String, Any>) {
                if (isFinishing || isDestroyed) return
                isCatalogLoading = false
                DongflixPlayerManager.getInstance().cachedAllCatalogJson = response
                val parsed = parseCatalogJson(response)
                if (parsed.isNotEmpty()) {
                    allDataList = parsed
                    rebuildCategoriesFromCatalog(allDataList)
                }
            }

            override fun onErrorResponse(tag: String, message: String) {
                if (isFinishing || isDestroyed) return
                isCatalogLoading = false
            }
        })
    }

    override fun onResume() {
        super.onResume()
        updateMiniPlayerState()
    }

    private fun updateMiniPlayerState() {
        val mgr = DongflixPlayerManager.getInstance()
        isMiniActive = mgr.isMiniPlayerActive && mgr.sharedMediaPlayer != null
    }

    private fun applyIncomingMainSectionPreset() {
        val extraTitle = intent.getStringExtra("section_title")
        val extraFilter = intent.getStringExtra("filter_type")

        if (!extraTitle.isNullOrBlank()) {
            baseHeaderTitle = extraTitle.trim()
        }
        if (extraFilter.isNullOrBlank()) {
            incomingFilterType = "all"
            return
        }
        incomingFilterType = extraFilter.trim().lowercase(Locale.US)
        when (incomingFilterType) {
            "popular_dongflix" -> activeSortMode = SORT_POPULAR
            "romance" -> selectedCategory = "Romance"
            "cultivation" -> selectedCategory = "Cultivation"
            "completed" -> activeStatusFilter = STATUS_COMPLETED
            "comedy" -> selectedCategory = "Comedy"
            "mystery" -> selectedCategory = "Mystery"
            "movie" -> {}
            else -> incomingFilterType = "all"
        }
    }

    private fun parseCatalogJson(json: String): ArrayList<HashMap<String, Any>> {
        return try {
            val type = object : TypeToken<ArrayList<HashMap<String, Any>>>() {}.type
            Gson().fromJson<ArrayList<HashMap<String, Any>>>(json, type) ?: ArrayList()
        } catch (_: Exception) {
            ArrayList()
        }
    }

    private fun attachFirebaseViewsListener() {
        val ref = FirebaseDatabase.getInstance(FIREBASE_DB_URL).getReference("views_total")
        viewsTotalRef = ref
        val listener = object : ValueEventListener {
            override fun onDataChange(snap: DataSnapshot) {
                if (isFinishing || isDestroyed) return
                viewsTotalMap.clear()
                if (snap.exists()) {
                    for (child in snap.children) {
                        val k = child.key ?: continue
                        viewsTotalMap[k] = parseLongSafe(child.value)
                    }
                }
            }

            override fun onCancelled(error: DatabaseError) {}
        }
        viewsTotalListener = listener
        ref.addValueEventListener(listener)
    }

    private fun rebuildCategoriesFromCatalog(items: List<HashMap<String, Any>>) {
        val unique = LinkedHashSet<String>()
        Collections.addAll(unique, *BASE_CATEGORIES)

        for (item in items) {
            val genresObj = item["genres"]
            if (genresObj is List<*>) {
                for (g in genresObj) {
                    val clean = g?.toString()?.trim().orEmpty()
                    if (clean.isNotEmpty()) unique.add(clean)
                }
            } else if (genresObj != null) {
                val raw = genresObj.toString().replace("[", "").replace("]", "")
                for (part in raw.split(",")) {
                    val clean = part.trim()
                    if (clean.isNotEmpty()) unique.add(clean)
                }
            }
        }

        val sorted = ArrayList(unique)
        sorted.sortWith(String.CASE_INSENSITIVE_ORDER)
        availableCategories.clear()
        availableCategories.add("Semua Kategori")
        availableCategories.addAll(sorted)
    }

    private fun loadOutfitTypeface(): Typeface {
        val candidates = arrayOf(
            "fonts/outfit_regular.ttf",
            "fonts/outfit_medium.ttf",
            "fonts/outfit.ttf",
            "fonts/Outfit-Regular.ttf",
            "fonts/productsans_reg.ttf"
        )
        for (path in candidates) {
            try {
                return Typeface.createFromAsset(assets, path)
            } catch (_: Exception) {
            }
        }
        return Typeface.DEFAULT
    }

    override fun onDestroy() {
        paginationHandler.removeCallbacksAndMessages(null)
        val ref = viewsTotalRef
        val listener = viewsTotalListener
        if (ref != null && listener != null) {
            ref.removeEventListener(listener)
        }
        super.onDestroy()
    }
}

private fun safeStr(map: Map<String, Any>?, key: String, fallback: String): String {
    if (map == null) return fallback
    return map[key]?.toString() ?: fallback
}

private fun parseLongSafe(o: Any?): Long {
    if (o == null) return 0L
    if (o is Number) return o.toLong()
    return o.toString().trim().toLongOrNull() ?: 0L
}

private fun cleanCatalogText(input: String): String {
    return input
        .replace("â€™", "'")
        .replace("â€œ", "\"")
        .replace("â€ ", "\"")
        .replace("â€“", "-")
        .replace(Regex("\\[[^\\x20-\\x7E]+\\]"), "")
        .replace(Regex("[^\\x20-\\x7E\\n]"), "")
        .trim()
}

private fun matchesCatalogFilter(
    item: HashMap<String, Any>,
    activeFilter: Int,
    incomingFilterType: String,
    selectedCategory: String,
    activeStatusFilter: Int
): Boolean {
    val statusStr = safeStr(item, "status", "").lowercase(Locale.US)
    val typeStr = safeStr(item, "type", "").lowercase(Locale.US)
    val categoryStr = safeStr(item, "category", "").lowercase(Locale.US)
    val genresStr = safeStr(item, "genres", "").lowercase(Locale.US)
    val titleStr = safeStr(item, "title", "").lowercase(Locale.US)
    val synopsisStr = safeStr(item, "synopsis", "").lowercase(Locale.US)
    val episodeStr = safeStr(item, "episode", "").lowercase(Locale.US)
    val urlStr = safeStr(item, "url", "").lowercase(Locale.US)
    val slugStr = safeStr(item, "slug", "").lowercase(Locale.US)
    val combined = "$typeStr $categoryStr $genresStr $titleStr $synopsisStr $episodeStr $urlStr $slugStr"

    if (activeFilter == 1) {
        val isAnime = combined.contains("anime") || combined.contains("samehadaku")
        val isDonghua = combined.contains("donghua") || combined.contains("anichin") || combined.contains("3d")
        if (!isDonghua && isAnime) return false
    }
    if ("movie" == incomingFilterType) {
        if (!combined.contains("movie") && !combined.contains("film")) return false
    }
    if (!"Semua Kategori".equals(selectedCategory, ignoreCase = true)) {
        val targetCat = selectedCategory.lowercase(Locale.US)
        when (targetCat) {
            "romance" -> if (!genresStr.contains("romance") && !genresStr.contains("romantis") &&
                !genresStr.contains("romansa") && !combined.contains("romance") && !combined.contains("romantis")
            ) return false
            "cultivation" -> if (!combined.contains("kultivasi") && !combined.contains("cultivation") &&
                !combined.contains("abadi") && !combined.contains("immortal")
            ) return false
            "comedy" -> if (!combined.contains("comedy") && !combined.contains("komedi") &&
                !combined.contains("slice of life")
            ) return false
            "mystery" -> if (!combined.contains("mystery") && !combined.contains("misteri") &&
                !combined.contains("teki") && !combined.contains("thriller") &&
                !combined.contains("suspense") && !combined.contains("detective")
            ) return false
            else -> if (!genresStr.contains(targetCat) && !categoryStr.contains(targetCat)) return false
        }
    }
    if (activeStatusFilter != 0) {
        if (activeStatusFilter == 1 && !statusStr.contains("ongoing")) return false
        if (activeStatusFilter == 2 && !statusStr.contains("completed") && !statusStr.contains("tamat")) return false
    }
    return true
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CatalogScreen(
    headerTitle: String,
    allData: List<HashMap<String, Any>>,
    availableCategories: List<String>,
    viewsTotalMap: Map<String, Long>,
    activeFilter: Int,
    activeStatusFilter: Int,
    activeSortMode: Int,
    selectedCategory: String,
    incomingFilterType: String,
    currentLimit: Int,
    isLoading: Boolean,
    isLoadingMore: Boolean,
    isMiniActive: Boolean,
    fontFamily: FontFamily,
    onBackClick: () -> Unit,
    onSelectFilter: (Int) -> Unit,
    onApplyFilterSheet: (Int, Int, String) -> Unit,
    onResetFilterSheet: () -> Unit,
    onLoadMore: (Int) -> Unit,
    onItemClick: (HashMap<String, Any>) -> Unit
) {
    val gridState = rememberLazyGridState()
    val coroutineScope = rememberCoroutineScope()
    var showFilterSheet by remember { mutableStateOf(false) }

    val filteredList = remember(
        allData, activeFilter, activeStatusFilter, activeSortMode,
        selectedCategory, incomingFilterType, viewsTotalMap.size
    ) {
        val base = allData.filter {
            matchesCatalogFilter(it, activeFilter, incomingFilterType, selectedCategory, activeStatusFilter)
        }.let { if (it.isEmpty() && allData.isNotEmpty() && incomingFilterType != "all") allData else it }

        when (activeSortMode) {
            3 -> base.sortedByDescending { viewsTotalMap[safeStr(it, "slug", "")] ?: 0L }
            1 -> base.sortedWith { a, b ->
                cleanCatalogText(safeStr(a, "title", ""))
                    .compareTo(cleanCatalogText(safeStr(b, "title", "")), ignoreCase = true)
            }
            2 -> base.sortedWith { a, b ->
                cleanCatalogText(safeStr(b, "title", ""))
                    .compareTo(cleanCatalogText(safeStr(a, "title", "")), ignoreCase = true)
            }
            else -> base
        }
    }

    val displayedList = remember(filteredList, currentLimit) {
        filteredList.take(minOf(currentLimit, filteredList.size))
    }

    LaunchedEffect(activeFilter, activeStatusFilter, activeSortMode, selectedCategory) {
        gridState.scrollToItem(0)
    }

    val shouldLoadMore by remember(displayedList.size, filteredList.size) {
        derivedStateOf {
            val lastVisible = gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            !isLoading && displayedList.size < filteredList.size && lastVisible >= displayedList.size - 6
        }
    }
    LaunchedEffect(shouldLoadMore) {
        if (shouldLoadMore) onLoadMore(filteredList.size)
    }

    val showScrollTop by remember {
        derivedStateOf { gridState.firstVisibleItemIndex > 2 || gridState.firstVisibleItemScrollOffset > 320 }
    }

    val hasExtraFilter = activeStatusFilter != 0 || activeSortMode != 0 ||
        !"Semua Kategori".equals(selectedCategory, ignoreCase = true) || incomingFilterType == "movie"

    val subtitleText = buildString {
        append(
            when (activeSortMode) {
                3 -> "Populer"
                1 -> "Judul A - Z"
                2 -> "Judul Z - A"
                else -> "Terbaru"
            }
        )
        if (incomingFilterType == "movie") append(" • Movie")
        else if (!"Semua Kategori".equals(selectedCategory, ignoreCase = true)) append(" • $selectedCategory")
        if (activeStatusFilter == 1) append(" • Ongoing")
        else if (activeStatusFilter == 2) append(" • Completed")
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0B0C10))
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0B0C10))
                    .statusBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF12141A))
                        .border(1.dp, Color(0xFF1E2433), CircleShape)
                        .clickable(onClick = onBackClick),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_back_arrow),
                        contentDescription = "Kembali",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = headerTitle,
                        color = Color.White,
                        fontSize = 17.sp,
                        fontFamily = fontFamily,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitleText,
                        color = Color(0xFF94A3B8),
                        fontSize = 11.5.sp,
                        fontFamily = fontFamily,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Filter Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (hasExtraFilter) Color(0xFF1E3A8A) else Color(0xFF111318))
                        .border(
                            1.dp,
                            if (hasExtraFilter) Color(0xFF38BDF8) else Color(0x24FFFFFF),
                            CircleShape
                        )
                        .clickable { showFilterSheet = true }
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_sort),
                        contentDescription = null,
                        tint = if (hasExtraFilter) Color.White else Color(0xFFCBD5E1),
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Filter",
                        color = if (hasExtraFilter) Color.White else Color(0xFFCBD5E1),
                        fontSize = 12.5.sp,
                        fontFamily = fontFamily
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                listOf("Semua", "Donghua").forEachIndexed { idx, label ->
                    val selected = idx == activeFilter
                    Box(
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .clip(CircleShape)
                            .background(if (selected) Color(0xFF2563EB) else Color(0xFF141822))
                            .then(
                                if (!selected) Modifier.border(1.dp, Color(0x24FFFFFF), CircleShape)
                                else Modifier
                            )
                            .clickable { onSelectFilter(idx) }
                            .padding(horizontal = 14.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = label,
                            color = if (selected) Color.White else Color(0xFFCBD5E1),
                            fontSize = 12.5.sp,
                            fontFamily = fontFamily
                        )
                    }
                }
            }

            // Grid
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                state = gridState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 8.dp,
                    bottom = if (isMiniActive) 124.dp else 40.dp
                ),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (isLoading) {
                    items(18) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(0.72f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFF111318))
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(12.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0xFF111318))
                            )
                        }
                    }
                } else {
                    items(displayedList) { item ->
                        CatalogGridCard(
                            item = item,
                            fontFamily = fontFamily,
                            onClick = { onItemClick(item) }
                        )
                    }
                    if (isLoadingMore) {
                        item(span = { GridItemSpan(3) }) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(
                                    color = Color(0xFF3B82F6),
                                    modifier = Modifier.size(22.dp),
                                    strokeWidth = 2.dp
                                )
                            }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = showScrollTop,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 18.dp, bottom = if (isMiniActive) 108.dp else 28.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF111318))
                    .border(1.dp, Color(0xFF1E2433), CircleShape)
                    .clickable { coroutineScope.launch { gridState.animateScrollToItem(0) } },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_chevron_down),
                    contentDescription = "Ke Atas",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }

    if (showFilterSheet) {
        var tempStatus by remember { mutableIntStateOf(activeStatusFilter) }
        var tempSort by remember { mutableIntStateOf(activeSortMode) }
        var tempCat by remember { mutableStateOf(selectedCategory) }
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

        ModalBottomSheet(
            onDismissRequest = { showFilterSheet = false },
            sheetState = sheetState,
            containerColor = Color(0xFF111318),
            dragHandle = null
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 14.dp)
                    .navigationBarsPadding()
            ) {
                Box(
                    modifier = Modifier
                        .width(42.dp)
                        .height(4.dp)
                        .align(Alignment.CenterHorizontally)
                        .clip(CircleShape)
                        .background(Color(0x38FFFFFF))
                )
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Filter & Kategori",
                    color = Color.White,
                    fontSize = 17.sp,
                    fontFamily = fontFamily
                )
                Spacer(modifier = Modifier.height(16.dp))

                Text("Status Tayang", color = Color(0xFF94A3B8), fontSize = 12.sp, fontFamily = fontFamily)
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    listOf("Semua Status", "Ongoing", "Completed").forEachIndexed { idx, label ->
                        SheetChip(label, idx == tempStatus, fontFamily) { tempStatus = idx }
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))

                Text("Urutkan", color = Color(0xFF94A3B8), fontSize = 12.sp, fontFamily = fontFamily)
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    listOf("Terbaru", "Judul A - Z", "Judul Z - A", "Populer").forEachIndexed { idx, label ->
                        SheetChip(label, idx == tempSort, fontFamily) { tempSort = idx }
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))

                Text("Kategori Lengkap", color = Color(0xFF94A3B8), fontSize = 12.sp, fontFamily = fontFamily)
                Spacer(modifier = Modifier.height(8.dp))

                val rows = availableCategories.chunked(3)
                rows.forEach { rowCats ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowCats.forEach { cat ->
                            val sel = cat.equals(tempCat, ignoreCase = true)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(36.dp)
                                    .clip(CircleShape)
                                    .background(if (sel) Color(0xFF2563EB) else Color(0xFF141926))
                                    .then(if (!sel) Modifier.border(1.dp, Color(0x22FFFFFF), CircleShape) else Modifier)
                                    .clickable { tempCat = cat }
                                    .padding(horizontal = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = cat,
                                    color = if (sel) Color.White else Color(0xFFCBD5E1),
                                    fontSize = 12.sp,
                                    fontFamily = fontFamily,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        repeat(3 - rowCats.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF181E2C))
                            .border(1.dp, Color(0x24FFFFFF), CircleShape)
                            .clickable {
                                onResetFilterSheet()
                                showFilterSheet = false
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Reset", color = Color(0xFFCBD5E1), fontSize = 13.5.sp, fontFamily = fontFamily)
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF2563EB))
                            .clickable {
                                onApplyFilterSheet(tempStatus, tempSort, tempCat)
                                showFilterSheet = false
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Terapkan", color = Color.White, fontSize = 13.5.sp, fontFamily = fontFamily)
                    }
                }
            }
        }
    }
}

@Composable
private fun SheetChip(
    label: String,
    selected: Boolean,
    fontFamily: FontFamily,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .height(34.dp)
            .clip(CircleShape)
            .background(if (selected) Color(0xFF2563EB) else Color(0xFF141926))
            .then(if (!selected) Modifier.border(1.dp, Color(0x22FFFFFF), CircleShape) else Modifier)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) Color.White else Color(0xFFCBD5E1),
            fontSize = 12.5.sp,
            fontFamily = fontFamily
        )
    }
}

@Composable
private fun CatalogGridCard(
    item: HashMap<String, Any>,
    fontFamily: FontFamily,
    onClick: () -> Unit
) {
    var cover = safeStr(item, "cover", "").trim()
    if (cover.contains("i.ibb.co.com")) cover = cover.replace("i.ibb.co.com", "i.ibb.co")
    if (cover.startsWith("http://")) cover = cover.replace("http://", "https://")
    val status = safeStr(item, "status", "")
    val episode = safeStr(item, "episode", "")
    val title = cleanCatalogText(safeStr(item, "title", ""))

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.72f)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF111318))
        ) {
            if (cover.isNotEmpty()) {
                AsyncImage(
                    model = cover,
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color(0x80000000), Color(0xF2000000))
                        )
                    )
            )
            if (status.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                        .clip(CircleShape)
                        .background(Color(0xD93B82F6))
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = status,
                        color = Color.White,
                        fontSize = 9.5.sp,
                        fontFamily = fontFamily
                    )
                }
            }
            if (episode.isNotEmpty()) {
                Text(
                    text = episode,
                    color = Color.White,
                    fontSize = 10.sp,
                    fontFamily = fontFamily,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 7.dp, vertical = 5.dp),
                    maxLines = 1
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = title,
            color = Color.White,
            fontSize = 12.sp,
            fontFamily = fontFamily,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            lineHeight = 15.sp
        )
    }
}
