package com.lqanh.exhibitionboothlayoutdesigner.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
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
    var name by remember { mutableStateOf(initial.name) }
    var width by remember { mutableStateOf(initial.widthCm.toString()) }
    var depth by remember { mutableStateOf(initial.depthCm.toString()) }
    var grid by remember { mutableStateOf(initial.gridCm.toString()) }
    var side by remember { mutableStateOf(initial.entranceSide) }
    var offset by remember { mutableStateOf(initial.entranceOffset.toString()) }
    var entW by remember { mutableStateOf(initial.entranceWidth.toString()) }
    var clear by remember { mutableStateOf(initial.clearDepth.toString()) }

    val booth = initial.copy(
        name = name.trim(), widthCm = width.toIntOrZero(), depthCm = depth.toIntOrZero(), gridCm = grid.toIntOrZero(),
        entranceSide = side, entranceOffset = offset.toIntOrZero(), entranceWidth = entW.toIntOrZero(),
        clearDepth = clear.toIntOrZero(),
    )
    val errors = boothInputErrors(booth) + if (booth.name.isBlank()) listOf("Tên gian hàng không được để trống") else emptyList()

    Scaffold(topBar = { BackTopBar(if (isNew) "Gian hàng mới" else "Thiết lập gian hàng", onBack) }) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedTextField(name, { name = it }, label = { Text("Tên gian hàng") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumberField("Rộng (cm)", width, { width = it }, Modifier.weight(1f))
                NumberField("Sâu (cm)", depth, { depth = it }, Modifier.weight(1f))
                NumberField("Lưới (cm)", grid, { grid = it }, Modifier.weight(1f))
            }
            Text("Lối vào", style = MaterialTheme.typography.titleSmall)
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                EntranceSide.entries.forEachIndexed { i, s ->
                    SegmentedButton(
                        selected = side == s, onClick = { side = s },
                        shape = SegmentedButtonDefaults.itemShape(i, EntranceSide.entries.size),
                    ) { Text(s.label()) }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumberField("Bắt đầu từ ô", offset, { offset = it }, Modifier.weight(1f))
                NumberField("Rộng (ô)", entW, { entW = it }, Modifier.weight(1f))
                NumberField("Sâu cấm (ô)", clear, { clear = it }, Modifier.weight(1f))
            }
            if (booth.gridCm > 0) {
                Text("Lưới: ${booth.cols} × ${booth.rows} ô. Vùng sọc đỏ là lối vào phải để trống.",
                    style = MaterialTheme.typography.bodySmall)
            }
            if (errors.isEmpty()) {
                GridPreview(booth, Modifier.widthIn(max = 420.dp).fillMaxWidth())
            } else {
                errors.forEach { Text("• $it", color = MaterialTheme.colorScheme.error) }
            }
            Button(onClick = { onSave(booth) }, enabled = errors.isEmpty(), modifier = Modifier.fillMaxWidth()) {
                Text("Lưu")
            }
        }
    }
}
