package com.lqanh.exhibitionboothlayoutdesigner.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.AddBusiness
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.MeetingRoom
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lqanh.exhibitionboothlayoutdesigner.domain.Booth
import com.lqanh.exhibitionboothlayoutdesigner.domain.EntranceSide
import com.lqanh.exhibitionboothlayoutdesigner.domain.boothInputErrors
import com.lqanh.exhibitionboothlayoutdesigner.domain.cols
import com.lqanh.exhibitionboothlayoutdesigner.domain.rows

val NewBoothDefaults = Booth(
    name = "Gian hàng mới", widthCm = 600, depthCm = 400, gridCm = 50,
    entranceSide = EntranceSide.BOTTOM, entranceOffset = 5, entranceWidth = 2, clearDepth = 2,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BoothSetupScreen(initial: Booth, isNew: Boolean, onBack: () -> Unit, onSave: (Booth) -> Unit) {
    var name by rememberSaveable { mutableStateOf(initial.name) }
    var width by rememberSaveable { mutableStateOf(initial.widthCm.toString()) }
    var depth by rememberSaveable { mutableStateOf(initial.depthCm.toString()) }
    var grid by rememberSaveable { mutableStateOf(initial.gridCm.toString()) }
    var side by rememberSaveable { mutableStateOf(initial.entranceSide) }
    var offset by rememberSaveable { mutableStateOf(initial.entranceOffset.toString()) }
    var entW by rememberSaveable { mutableStateOf(initial.entranceWidth.toString()) }
    var clear by rememberSaveable { mutableStateOf(initial.clearDepth.toString()) }
    var saving by rememberSaveable { mutableStateOf(false) }

    val booth = initial.copy(
        name = name.trim(), widthCm = width.toIntOrZero(), depthCm = depth.toIntOrZero(), gridCm = grid.toIntOrZero(),
        entranceSide = side, entranceOffset = offset.toIntOrZero(), entranceWidth = entW.toIntOrZero(),
        clearDepth = clear.toIntOrZero(),
    )
    val errors = boothInputErrors(booth) +
        (if (booth.name.isBlank()) listOf("Tên gian hàng không được để trống") else emptyList()) +
        (if (booth.gridCm in 1 until 10) listOf("Bước lưới tối thiểu 10 cm") else emptyList())

    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        topBar = { BackTopBar(if (isNew) "Gian hàng mới" else "Thiết lập gian hàng", onBack) },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).keyboardPadding().verticalScroll(rememberScrollState())
                .navigationBarsPadding().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(Modifier.widthIn(max = 720.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                HeroCard(Gradients.Violet) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(52.dp).background(androidx.compose.ui.graphics.Color.White.copy(alpha = 0.2f),
                            androidx.compose.foundation.shape.RoundedCornerShape(16.dp)), contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Storefront, null, tint = androidx.compose.ui.graphics.Color.White, modifier = Modifier.size(30.dp))
                        }
                        Column(Modifier.weight(1f).padding(start = 14.dp)) {
                            Text(name.ifBlank { "Chưa đặt tên" }, color = androidx.compose.ui.graphics.Color.White,
                                style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, maxLines = 1)
                            Text(if (isNew) "Nhập kích thước, lưới và vị trí lối vào" else "Chỉnh kích thước, lưới và lối vào",
                                color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Row(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HeroStat(metres(booth.widthCm), "Rộng", Modifier.weight(1f))
                        HeroStat(metres(booth.depthCm), "Sâu", Modifier.weight(1f))
                        HeroStat(if (booth.gridCm > 0) "${booth.cols}×${booth.rows}" else "—", "Ô lưới", Modifier.weight(1f))
                        HeroStat("${(booth.widthCm.toLong() * booth.depthCm / 10000)} m²", "Diện tích", Modifier.weight(1f))
                    }
                }
                SectionCard("Thông tin gian hàng", icon = Icons.Default.Straighten, color = Palette.Primary) {
                    OutlinedTextField(name, { name = it }, label = { Text("Tên gian hàng") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NumberField("Chiều rộng", width, { width = it }, Modifier.weight(1f), suffix = "cm")
                        NumberField("Chiều sâu", depth, { depth = it }, Modifier.weight(1f), suffix = "cm")
                        NumberField("Bước lưới", grid, { grid = it }, Modifier.weight(1f), suffix = "cm")
                    }
                }
                SectionCard("Lối vào (vùng phải để trống)", icon = Icons.Default.MeetingRoom, color = Palette.Purple) {
                    Text("Lối vào nằm ở cạnh nào?", style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        EntranceSide.entries.forEach { s -> SideTile(s, side == s, Modifier.weight(1f)) { side = s } }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NumberField("Bắt đầu từ ô", offset, { offset = it }, Modifier.weight(1f))
                        NumberField("Độ rộng", entW, { entW = it }, Modifier.weight(1f), suffix = "ô")
                        NumberField("Độ sâu", clear, { clear = it }, Modifier.weight(1f), suffix = "ô")
                    }
                    Text("Ô được đếm từ 0, tính từ góc trên bên trái.", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                SectionCard("Xem trước", icon = Icons.Default.Visibility, color = Palette.Teal) {
                    if (errors.isEmpty()) {
                        Text("${metres(booth.widthCm)} × ${metres(booth.depthCm)} · ${booth.cols} × ${booth.rows} ô",
                            style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            GridPreview(booth, Modifier.widthIn(max = 460.dp).fillMaxWidth())
                        }
                    } else {
                        errors.forEach {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.ErrorOutline, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                Text(it, Modifier.padding(start = 8.dp), color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
                Button(
                    onClick = { saving = true; onSave(booth) },
                    enabled = errors.isEmpty() && !saving,
                    modifier = Modifier.fillMaxWidth().height(54.dp),
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
                ) {
                    Icon(if (isNew) Icons.Default.AddBusiness else Icons.Default.Check, null, Modifier.size(20.dp))
                    Text("  " + (if (isNew) "Tạo gian hàng" else "Lưu thay đổi"), fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun SideTile(side: EntranceSide, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val icon = when (side) {
        EntranceSide.TOP -> Icons.Default.ArrowUpward
        EntranceSide.BOTTOM -> Icons.Default.ArrowDownward
        EntranceSide.LEFT -> Icons.AutoMirrored.Filled.ArrowBack
        EntranceSide.RIGHT -> Icons.AutoMirrored.Filled.ArrowForward
    }
    val shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp)
    Column(
        modifier.clip(shape)
            .then(if (selected) Modifier.background(Gradients.Violet) else Modifier.background(Palette.Purple.copy(alpha = 0.08f)))
            .clickable(onClick = onClick).padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val fg = if (selected) androidx.compose.ui.graphics.Color.White else Palette.Purple
        Icon(icon, null, tint = fg, modifier = Modifier.size(20.dp))
        Text(side.label(), color = fg, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
    }
}
