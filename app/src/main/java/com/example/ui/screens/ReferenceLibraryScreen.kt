package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ElementCategory
import com.example.data.FormulaEntry
import com.example.data.PeriodicAndFormulaData
import com.example.data.PeriodicElement
import com.example.ui.components.AiryCard
import com.example.ui.components.MathText
import com.example.ui.components.SoftPillBadge
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.util.TapSoundManager

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ReferenceLibraryScreen(
    initialTab: Int = 0,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    var activeTab by remember(initialTab) { mutableIntStateOf(initialTab) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<ElementCategory?>(null) }
    var gridViewMode by remember { mutableStateOf(true) }
    var selectedElement by remember { mutableStateOf<PeriodicElement?>(null) }
    var selectedFormulaSubject by remember { mutableStateOf("Tất cả") }

    val filteredElements = remember(searchQuery, selectedCategory) {
        val q = searchQuery.trim().lowercase()
        PeriodicAndFormulaData.elements.filter { el ->
            val catOk = selectedCategory == null || el.category == selectedCategory
            val queryOk = q.isEmpty() ||
                el.symbol.lowercase().contains(q) ||
                el.name.lowercase().contains(q) ||
                el.atomicNumber.toString() == q
            catOk && queryOk
        }
    }

    val formulaSubjects = listOf("Tất cả", "Toán Học", "Vật Lý", "Hoá Học", "Sinh Học", "Hằng số")
    val filteredFormulas = remember(searchQuery, selectedFormulaSubject) {
        val q = searchQuery.trim().lowercase()
        PeriodicAndFormulaData.formulas.filter { item ->
            val subjOk = selectedFormulaSubject == "Tất cả" || item.subject == selectedFormulaSubject
            val queryOk = q.isEmpty() ||
                item.title.lowercase().contains(q) ||
                item.topic.lowercase().contains(q) ||
                item.formula.lowercase().contains(q) ||
                item.note.lowercase().contains(q)
            subjOk && queryOk
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 780.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(contentType = "header") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = {
                            TapSoundManager.playCurrent()
                            onBack()
                        },
                        modifier = Modifier.testTag("reference_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Quay lại")
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Bảng tuần hoàn & Công thức", style = MaterialTheme.typography.headlineSmall)
                        Text(
                            "Tra cứu 118 nguyên tố & công thức Offline",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item(contentType = "tabs") {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    listOf("Bảng tuần hoàn (118)", "Sổ tay công thức").forEachIndexed { idx, label ->
                        SegmentedButton(
                            selected = activeTab == idx,
                            onClick = {
                                TapSoundManager.playCurrent()
                                activeTab = idx
                                searchQuery = ""
                            },
                            shape = SegmentedButtonDefaults.itemShape(idx, 2),
                            icon = {
                                Icon(
                                    imageVector = if (idx == 0) Icons.Rounded.Science else Icons.Rounded.MenuBook,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            modifier = Modifier.testTag("reference_tab_$idx")
                        ) {
                            Text(label, maxLines = 1)
                        }
                    }
                }
            }

            item(contentType = "search") {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reference_search_input"),
                    placeholder = {
                        Text(
                            if (activeTab == 0) "Tìm số hiệu Z (11), ký hiệu (Na), tên nguyên tố..."
                            else "Tìm công thức, định luật, hằng số..."
                        )
                    },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Xoá từ khoá")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                    )
                )
            }

            if (activeTab == 0) {
                item(contentType = "filters") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Hiển thị: ${filteredElements.size}/118 nguyên tố",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                FilterChip(
                                    selected = gridViewMode,
                                    onClick = {
                                        TapSoundManager.playCurrent()
                                        gridViewMode = true
                                    },
                                    leadingIcon = { Icon(Icons.Rounded.GridView, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                    label = { Text("Bảng 18 cột") },
                                    modifier = Modifier.height(48.dp)
                                )
                                FilterChip(
                                    selected = !gridViewMode,
                                    onClick = {
                                        TapSoundManager.playCurrent()
                                        gridViewMode = false
                                    },
                                    leadingIcon = { Icon(Icons.Rounded.ViewList, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                    label = { Text("Danh sách") },
                                    modifier = Modifier.height(48.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = selectedCategory == null,
                                onClick = {
                                    TapSoundManager.playCurrent()
                                    selectedCategory = null
                                },
                                label = { Text("Tất cả") },
                                modifier = Modifier.height(48.dp)
                            )
                            listOf(
                                ElementCategory.ALKALI_METAL,
                                ElementCategory.ALKALINE_EARTH,
                                ElementCategory.TRANSITION_METAL,
                                ElementCategory.NONMETAL,
                                ElementCategory.HALOGEN,
                                ElementCategory.NOBLE_GAS,
                                ElementCategory.METALLOID
                            ).forEach { cat ->
                                FilterChip(
                                    selected = selectedCategory == cat,
                                    onClick = {
                                        TapSoundManager.playCurrent()
                                        selectedCategory = if (selectedCategory == cat) null else cat
                                    },
                                    label = { Text(cat.shortLabel) },
                                    modifier = Modifier.height(48.dp)
                                )
                            }
                        }
                    }
                }

                if (gridViewMode && searchQuery.isBlank() && selectedCategory == null) {
                    item(contentType = "periodic_grid") {
                        AiryCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    "Vuốt ngang để xem đủ 18 nhóm • Chạm vào ô để xem chi tiết nguyên tố",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                PeriodicTableGrid(
                                    elements = PeriodicAndFormulaData.elements,
                                    onSelect = { el ->
                                        TapSoundManager.playCurrent()
                                        selectedElement = el
                                    }
                                )
                            }
                        }
                    }
                } else {
                    items(
                        items = filteredElements,
                        key = { "el_${it.atomicNumber}" },
                        contentType = { "element_row" }
                    ) { el ->
                        ElementListCard(
                            element = el,
                            onClick = {
                                TapSoundManager.playCurrent()
                                selectedElement = el
                            }
                        )
                    }
                }
            } else {
                item(contentType = "formula_filters") {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        formulaSubjects.forEach { subj ->
                            FilterChip(
                                selected = selectedFormulaSubject == subj,
                                onClick = {
                                    TapSoundManager.playCurrent()
                                    selectedFormulaSubject = subj
                                },
                                label = { Text(subj) },
                                modifier = Modifier.height(48.dp)
                            )
                        }
                    }
                }

                items(
                    items = filteredFormulas,
                    key = { it.id },
                    contentType = { "formula_card" }
                ) { entry ->
                    FormulaCard(entry = entry)
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    val elementDetail = selectedElement
    if (elementDetail != null) {
        ModalBottomSheet(
            onDismissRequest = { selectedElement = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            val (bg, fg) = categoryColors(elementDetail.category)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = bg,
                        border = BorderStroke(1.5.dp, fg.copy(alpha = 0.4f)),
                        modifier = Modifier.size(72.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize().padding(6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "Z = ${elementDetail.atomicNumber}",
                                style = MaterialTheme.typography.labelSmall,
                                color = fg
                            )
                            Text(
                                text = elementDetail.symbol,
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = fg
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = elementDetail.name,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        SoftPillBadge(
                            text = elementDetail.category.label,
                            containerColor = bg,
                            contentColor = fg
                        )
                    }
                }

                AiryCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ElementDetailLine("Nguyên tử / phân tử khối (M)", "${elementDetail.atomicMass} g/mol")
                        ElementDetailLine("Chu kỳ / Nhóm", "Chu kỳ ${elementDetail.period} • Nhóm ${elementDetail.group}")
                        ElementDetailLine("Cấu hình electron", elementDetail.electronConfig)
                        ElementDetailLine("Số oxi hoá / Hoá trị", elementDetail.oxidationStates)
                    }
                }
            }
        }
    }
}

@Composable
private fun PeriodicTableGrid(
    elements: List<PeriodicElement>,
    onSelect: (PeriodicElement) -> Unit
) {
    val byPos = remember(elements) {
        elements.filterNot {
            (it.atomicNumber in 57..71) || (it.atomicNumber in 89..103)
        }.associateBy { it.period to it.group }
    }
    val lanthanides = remember(elements) { elements.filter { it.atomicNumber in 57..71 } }
    val actinides = remember(elements) { elements.filter { it.atomicNumber in 89..103 } }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // Group header numbers 1..18
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            for (g in 1..18) {
                Box(modifier = Modifier.width(64.dp), contentAlignment = Alignment.Center) {
                    Text(
                        text = g.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        for (period in 1..7) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                for (group in 1..18) {
                    val el = byPos[period to group]
                    if (el != null) {
                        ElementTile(element = el, onClick = { onSelect(el) })
                    } else if (period == 6 && group == 3) {
                        PlaceholderTile("57–71", "La–Lu")
                    } else if (period == 7 && group == 3) {
                        PlaceholderTile("89–103", "Ac–Lr")
                    } else {
                        Spacer(modifier = Modifier.size(width = 64.dp, height = 74.dp))
                    }
                }
            }
        }

        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            Spacer(Modifier.width(136.dp))
            lanthanides.forEach { el -> ElementTile(el) { onSelect(el) } }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            Spacer(Modifier.width(136.dp))
            actinides.forEach { el -> ElementTile(el) { onSelect(el) } }
        }
    }
}

@Composable
private fun ElementTile(
    element: PeriodicElement,
    onClick: () -> Unit
) {
    val (bg, fg) = categoryColors(element.category)
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = bg,
        border = BorderStroke(1.dp, fg.copy(alpha = 0.38f)),
        modifier = Modifier
            .size(width = 64.dp, height = 74.dp)
            .testTag("element_tile_${element.symbol}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 4.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = element.atomicNumber.toString(),
                    fontSize = 9.5.sp,
                    lineHeight = 11.sp,
                    color = fg,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "g/mol",
                    fontSize = 7.sp,
                    lineHeight = 9.sp,
                    color = fg.copy(alpha = 0.65f)
                )
            }
            Text(
                text = element.symbol,
                fontSize = 18.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                color = fg,
                maxLines = 1
            )
            Surface(
                shape = RoundedCornerShape(5.dp),
                color = fg.copy(alpha = 0.11f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "M=${element.atomicMass}",
                    fontSize = 8.5.sp,
                    lineHeight = 11.sp,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = fg,
                    maxLines = 1,
                    overflow = TextOverflow.Clip,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 1.dp)
                )
            }
        }
    }
}

@Composable
private fun PlaceholderTile(range: String, label: String) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        modifier = Modifier.size(width = 64.dp, height = 74.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(range, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(label, fontSize = 9.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun ElementListCard(
    element: PeriodicElement,
    onClick: () -> Unit
) {
    val (bg, fg) = categoryColors(element.category)
    AiryCard(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                modifier = Modifier
                    .size(width = 60.dp, height = 62.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(bg)
                    .padding(4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = element.atomicNumber.toString(),
                    fontSize = 9.sp,
                    lineHeight = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = fg,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Start
                )
                Text(
                    text = element.symbol,
                    fontSize = 17.sp,
                    lineHeight = 19.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = fg
                )
                Text(
                    text = element.atomicMass,
                    fontSize = 8.5.sp,
                    lineHeight = 10.sp,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = fg,
                    maxLines = 1
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "${element.atomicNumber}. ${element.name}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Phân tử khối (M): ${element.atomicMass} g/mol • ${element.electronConfig}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Hoá trị: ${element.oxidationStates}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            SoftPillBadge(
                text = element.category.shortLabel,
                containerColor = bg,
                contentColor = fg
            )
        }
    }
}

@Composable
private fun ElementDetailLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(12.dp))
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFontFamily),
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun FormulaCard(entry: FormulaEntry) {
    AiryCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SoftPillBadge(
                    text = entry.subject,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
                SoftPillBadge(
                    text = entry.topic,
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
            Text(entry.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                MathText(
                    text = entry.formula,
                    style = MaterialTheme.typography.bodyLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(12.dp)
                )
            }
            if (entry.note.isNotBlank()) {
                MathText(
                    text = entry.note,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun categoryColors(category: ElementCategory): Pair<Color, Color> = when (category) {
    ElementCategory.ALKALI_METAL -> Color(0xFFFFE5E0) to Color(0xFFB3261E)
    ElementCategory.ALKALINE_EARTH -> Color(0xFFFFF0D9) to Color(0xFF9A5200)
    ElementCategory.TRANSITION_METAL -> Color(0xFFE5EEFF) to Color(0xFF1D4ED8)
    ElementCategory.NONMETAL -> Color(0xFFE1F6EC) to Color(0xFF0E7A4B)
    ElementCategory.HALOGEN -> Color(0xFFE0F7FA) to Color(0xFF006874)
    ElementCategory.NOBLE_GAS -> Color(0xFFF1E8FF) to Color(0xFF6B21A8)
    ElementCategory.METALLOID -> Color(0xFFEFF4D8) to Color(0xFF4D6A00)
    ElementCategory.POST_TRANSITION -> Color(0xFFEAECEF) to Color(0xFF374151)
    ElementCategory.LANTHANIDE -> Color(0xFFFCE7F3) to Color(0xFF9D174D)
    ElementCategory.ACTINIDE -> Color(0xFFFFEDD5) to Color(0xFF9A3412)
}
