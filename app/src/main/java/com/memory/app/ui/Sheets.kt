package com.memory.app.ui

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.memory.app.art.ArtPainter
import com.memory.app.data.EventEntity
import com.memory.app.data.MemoryEntity
import com.memory.app.domain.Dates
import com.memory.app.domain.Kind
import com.memory.app.domain.Kinds
import com.memory.app.domain.Occurrences
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime

private val sheetPad = Modifier.padding(horizontal = 20.dp)

@Composable
private fun Label(s: String) = Text(
    s, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant,
    modifier = Modifier.padding(top = 14.dp, bottom = 6.dp),
)

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun ModeSwitch(isEvent: Boolean, onSwitch: () -> Unit) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(bottom = 6.dp)) {
        SegmentedButton(isEvent, { if (!isEvent) onSwitch() }, SegmentedButtonDefaults.itemShape(0, 2)) { Text("Mốc sự kiện") }
        SegmentedButton(!isEvent, { if (isEvent) onSwitch() }, SegmentedButtonDefaults.itemShape(1, 2)) { Text("Kỷ niệm") }
    }
}

/** Chọn ảnh minh hoạ có sẵn hoặc ảnh từ máy. */
@Composable
private fun PicturePicker(art: String, photo: String?, vm: MainViewModel, onArt: (String) -> Unit, onPhoto: (String?) -> Unit) {
    val scope = rememberCoroutineScope()
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch { vm.importPhoto(uri)?.let(onPhoto) }
    }
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            Modifier.size(56.dp).clip(RoundedCornerShape(14.dp))
                .border(2.dp, if (photo != null) Rose else MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
                .tappable { pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
            contentAlignment = Alignment.Center,
        ) {
            if (photo != null) ArtImage(art, photo, Modifier.fillMaxSize())
            else Icon(Icons.Outlined.AddPhotoAlternate, "Chọn ảnh từ máy")
        }
        ArtPainter.KEYS.forEach { k ->
            val on = photo == null && k == art
            ArtImage(
                k, null,
                Modifier.size(56.dp).clip(RoundedCornerShape(14.dp))
                    .border(if (on) 3.dp else 0.dp, if (on) Rose else Color.Transparent, RoundedCornerShape(14.dp))
                    .tappable { onArt(k); onPhoto(null) },
            )
        }
    }
}

/* ---------------- Thêm / sửa mốc ---------------- */

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EventForm(initial: EventEntity?, vm: MainViewModel, onSwitch: () -> Unit, onSave: (EventEntity) -> Unit) {
    val ctx = LocalContext.current
    val today = LocalDate.now()
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var kind by remember { mutableStateOf(initial?.kind ?: "bday") }
    var lunar by remember { mutableStateOf(initial?.lunar ?: false) }
    var solar by remember { mutableStateOf(if (initial != null && !initial.lunar) Dates.safe(initial.year, initial.month, initial.day) else today) }
    var lDay by remember { mutableStateOf(if (initial?.lunar == true) initial.day.toString() else "1") }
    var lMonth by remember { mutableStateOf(if (initial?.lunar == true) initial.month.toString() else "1") }
    var lYear by remember { mutableStateOf(if (initial?.lunar == true) initial.year.toString() else today.year.toString()) }
    var repeat by remember { mutableStateOf(initial?.repeat ?: "Y") }
    // Mặc định chỉ nhắc đúng ngày; muốn nhắc sớm hơn thì tự chọn thêm
    val rem = remember { mutableStateListOf<Int>().apply { addAll(initial?.reminderDays ?: listOf(0)) } }
    val customKinds = remember { vm.state.value.events.map { it.kind }.filter { !Kinds.isBuiltIn(it) }.distinct() }
    var typingKind by remember { mutableStateOf(false) }
    var newKind by remember { mutableStateOf("") }
    var hour by remember { mutableStateOf(initial?.remindHour ?: 8) }
    var minute by remember { mutableStateOf(initial?.remindMinute ?: 0) }
    var art by remember { mutableStateOf(initial?.art ?: "banh") }
    var photo by remember { mutableStateOf(initial?.photoPath) }
    var note by remember { mutableStateOf(initial?.note ?: "") }

    val ld = lDay.toIntOrNull()?.takeIf { it in 1..30 }
    val lm = lMonth.toIntOrNull()?.takeIf { it in 1..12 }
    val ly = lYear.toIntOrNull()?.takeIf { it in 1900..2100 }
    val valid = title.isNotBlank() && (!lunar || (ld != null && lm != null && ly != null))

    Column(sheetPad.verticalScroll(rememberScrollState()).navigationBarsPadding()) {
        Text(if (initial == null) "Thêm mới" else "Sửa mốc", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(bottom = 10.dp))
        if (initial == null) ModeSwitch(true, onSwitch)
        Label("Tên mốc")
        OutlinedTextField(title, { title = it }, Modifier.fillMaxWidth(), placeholder = { Text("Ví dụ: Sinh nhật Bố") }, singleLine = true)
        Label("Loại")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Kind.entries.forEach { k -> Chip(k.label, kind == k.key) { kind = k.key; typingKind = false } }
            (customKinds + listOfNotNull(kind.takeIf { !Kinds.isBuiltIn(it) && it !in customKinds })).forEach { k ->
                Chip(k, kind == k) { kind = k; typingKind = false }
            }
            Chip("+ Loại khác", typingKind) { typingKind = !typingKind }
        }
        if (typingKind) {
            Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    newKind, { newKind = it.take(24) }, Modifier.weight(1f),
                    placeholder = { Text("Ví dụ: Ngày ra trường") }, singleLine = true,
                )
                Spacer(Modifier.size(8.dp))
                Button({ if (newKind.isNotBlank()) { kind = newKind.trim(); newKind = ""; typingKind = false } }, enabled = newKind.isNotBlank()) { Text("Thêm") }
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Tính theo âm lịch", style = MaterialTheme.typography.titleSmall)
                Text("Dùng cho ngày giỗ, Tết, rằm, sinh nhật âm", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(lunar, { lunar = it })
        }
        if (!lunar) {
            Label("Ngày")
            OutlinedButton({
                DatePickerDialog(ctx, { _, y, m, d -> solar = LocalDate.of(y, m + 1, d) }, solar.year, solar.monthValue - 1, solar.dayOfMonth).show()
            }, Modifier.fillMaxWidth()) { Text(Dates.long(solar)) }
        } else {
            Label("Ngày âm lịch: ngày, tháng, năm gốc")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val num = KeyboardOptions(keyboardType = KeyboardType.Number)
                OutlinedTextField(lDay, { lDay = it.take(2) }, Modifier.weight(1f), label = { Text("Ngày") }, keyboardOptions = num, singleLine = true, isError = ld == null)
                OutlinedTextField(lMonth, { lMonth = it.take(2) }, Modifier.weight(1f), label = { Text("Tháng") }, keyboardOptions = num, singleLine = true, isError = lm == null)
                OutlinedTextField(lYear, { lYear = it.take(4) }, Modifier.weight(1.3f), label = { Text("Năm") }, keyboardOptions = num, singleLine = true, isError = ly == null)
            }
            if (ld != null && lm != null && ly != null && repeat != "N" && repeat != "D") {
                val preview = Occurrences.info(EventEntity(title = "", kind = kind, year = ly, month = lm, day = ld, lunar = true, repeat = repeat))
                Text("Lần tới: ${Dates.long(preview.date)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
            }
        }
        Label("Lặp lại")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Dates.REPEATS.forEach { (k, n) -> Chip(n, repeat == k) { repeat = k } }
        }
        Label("Nhắc trước")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Dates.REMIND_OPTIONS.forEach { r ->
                Chip(if (r == 0) "Đúng ngày" else "$r ngày", r in rem) { if (r in rem) rem.remove(r) else rem.add(r) }
            }
        }
        Label("Giờ nhắc")
        OutlinedButton({ TimePickerDialog(ctx, { _, h, m -> hour = h; minute = m }, hour, minute, true).show() }) {
            Text("%02d:%02d".format(hour, minute))
        }
        Label("Ảnh nền")
        PicturePicker(art, photo, vm, { art = it }, { photo = it })
        Label("Ghi chú")
        OutlinedTextField(note, { note = it }, Modifier.fillMaxWidth(), minLines = 2)
        Button(
            {
                val (y, m, d) = if (lunar) Triple(ly!!, lm!!, ld!!) else Triple(solar.year, solar.monthValue, solar.dayOfMonth)
                onSave(
                    (initial ?: EventEntity(title = "", kind = kind, year = y, month = m, day = d)).copy(
                        title = title.trim(), kind = kind, year = y, month = m, day = d, lunar = lunar, repeat = repeat,
                        reminders = rem.sortedDescending().joinToString(","), remindHour = hour, remindMinute = minute,
                        art = art, photoPath = photo, note = note.trim(),
                    ),
                )
            },
            Modifier.fillMaxWidth().padding(vertical = 18.dp).height(52.dp), enabled = valid,
            shape = RoundedCornerShape(14.dp),
        ) { Text(if (initial == null) "Lưu mốc" else "Lưu thay đổi") }
    }
}

/* ---------------- Thêm kỷ niệm ---------------- */

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MemoryForm(events: List<EventEntity>, vm: MainViewModel, onSwitch: () -> Unit, onSave: (MemoryEntity) -> Unit) {
    val ctx = LocalContext.current
    var title by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(LocalDate.now()) }
    var art by remember { mutableStateOf("bien") }
    var photo by remember { mutableStateOf<String?>(null) }
    var note by remember { mutableStateOf("") }
    var tags by remember { mutableStateOf("") }
    var eventId by remember { mutableStateOf<Long?>(null) }

    Column(sheetPad.verticalScroll(rememberScrollState()).navigationBarsPadding()) {
        Text("Thêm mới", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(bottom = 10.dp))
        ModeSwitch(false, onSwitch)
        Label("Tiêu đề")
        OutlinedTextField(title, { title = it }, Modifier.fillMaxWidth(), placeholder = { Text("Ví dụ: Chuyến đi Sa Pa") }, singleLine = true)
        Label("Ngày")
        OutlinedButton({
            DatePickerDialog(ctx, { _, y, m, d -> date = LocalDate.of(y, m + 1, d) }, date.year, date.monthValue - 1, date.dayOfMonth).show()
        }, Modifier.fillMaxWidth()) { Text(Dates.long(date)) }
        Label("Ảnh")
        PicturePicker(art, photo, vm, { art = it }, { photo = it })
        Label("Ghi chú")
        OutlinedTextField(note, { note = it }, Modifier.fillMaxWidth(), minLines = 3, placeholder = { Text("Điều gì làm ngày này đáng nhớ?") })
        Label("Thẻ, cách nhau bằng dấu phẩy")
        OutlinedTextField(tags, { tags = it }, Modifier.fillMaxWidth(), placeholder = { Text("gia đình, du lịch") }, singleLine = true)
        if (events.isNotEmpty()) {
            Label("Gắn với mốc")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Chip("Không", eventId == null) { eventId = null }
                events.forEach { e -> Chip(e.title, eventId == e.id) { eventId = e.id } }
            }
        }
        Button(
            {
                onSave(
                    MemoryEntity(
                        title = title.trim(), date = date.toString(), note = note.trim(),
                        tags = tags.split(',').map { it.trim() }.filter { it.isNotEmpty() }.joinToString(","),
                        art = art, photoPath = photo, eventId = eventId,
                    ),
                )
            },
            Modifier.fillMaxWidth().padding(vertical = 18.dp).height(52.dp), enabled = title.isNotBlank(),
            shape = RoundedCornerShape(14.dp),
        ) { Text("Lưu kỷ niệm") }
    }
}

/* ---------------- Chi tiết mốc ---------------- */

@Composable
fun EventDetail(e: EventEntity, memories: List<MemoryEntity>, onEdit: () -> Unit, onDelete: () -> Unit, onMemory: (Long) -> Unit) {
    val i = Occurrences.info(e)
    val now = LocalDateTime.now()
    Column(sheetPad.verticalScroll(rememberScrollState()).navigationBarsPadding()) {
        ArtImage(e.art, e.photoPath, Modifier.fillMaxWidth().height(160.dp).clip(RoundedCornerShape(18.dp)))
        Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.Bottom) {
            Column(Modifier.weight(1f)) {
                Text(e.title, style = MaterialTheme.typography.titleLarge)
                Text(
                    listOfNotNull(i.kind.label, if (e.lunar) Dates.lunarText(e) else null, Dates.repeatText(e)).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(if (i.days == 0) "Nay" else "${i.days}", style = MaterialTheme.typography.displayLarge)
                Text(if (i.days == 0) "hôm nay" else "ngày nữa", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Text(Dates.long(i.date), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 10.dp))
        if (i.countText.isNotEmpty()) Text(i.countText.replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.bodyMedium)
        if (e.note.isNotEmpty()) Text(e.note, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp))
        SectionLabel("Lời nhắc")
        val rs = Occurrences.reminders(e)
        if (rs.isEmpty()) Text("Không đặt nhắc.", style = MaterialTheme.typography.bodyMedium)
        rs.forEach { r ->
            val past = !r.at.isAfter(now)
            val color = if (past) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = .6f) else MaterialTheme.colorScheme.onSurface
            val deco = if (past) TextDecoration.LineThrough else null
            Row(Modifier.fillMaxWidth().padding(vertical = 9.dp)) {
                Text(if (r.daysBefore == 0) "Đúng ngày" else "Trước ${r.daysBefore} ngày", Modifier.weight(1f), color = color, textDecoration = deco)
                Text("${Dates.short(r.at.toLocalDate())}, %02d:%02d".format(r.at.hour, r.at.minute), color = color, textDecoration = deco)
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
        if (memories.isNotEmpty()) {
            SectionLabel("Kỷ niệm của mốc này")
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                memories.forEach { m ->
                    Column(Modifier.tappable { onMemory(m.id) }) {
                        ArtImage(m.art, m.photoPath, Modifier.size(110.dp, 82.dp).clip(RoundedCornerShape(12.dp)))
                        Text(m.date.take(4), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(vertical = 18.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(onEdit, Modifier.weight(1f).height(48.dp)) { Text("Sửa") }
            OutlinedButton(onDelete, Modifier.weight(1f).height(48.dp), colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFC0283B))) { Text("Xoá") }
        }
    }
}

/* ---------------- Chi tiết kỷ niệm ---------------- */

@Composable
fun MemoryDetail(m: MemoryEntity, event: EventEntity?, onEvent: (Long) -> Unit, onDelete: () -> Unit) {
    Column(sheetPad.verticalScroll(rememberScrollState()).navigationBarsPadding()) {
        Polaroid(m, Dates.long(Dates.parse(m.date)), tilt = 0f, modifier = Modifier.padding(bottom = 12.dp))
        if (m.note.isNotEmpty()) Text(m.note, style = MaterialTheme.typography.bodyLarge)
        if (m.tagList.isNotEmpty()) Text(m.tagList.joinToString("  ") { "#$it" }, color = DeepRose, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
        if (event != null) {
            SectionLabel("Gắn với mốc")
            EventRow(Occurrences.info(event)) { onEvent(event.id) }
        }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onDelete, Modifier.fillMaxWidth().padding(vertical = 14.dp).height(48.dp), colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFC0283B))) {
            Text("Xoá kỷ niệm")
        }
    }
}
