package com.memory.app.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.memory.app.data.EventEntity
import com.memory.app.data.MemoryEntity
import kotlinx.coroutines.launch

/** Bảng trượt đang mở. */
sealed interface Sheet {
    data class EventDetail(val id: Long) : Sheet
    data class MemoryDetail(val id: Long) : Sheet
    data class EventForm(val event: EventEntity?) : Sheet
    data object MemoryForm : Sheet
}

private data class Tab(val label: String, val icon: ImageVector)

private val TABS = listOf(
    Tab("Mốc", Icons.Outlined.CalendarMonth),
    Tab("Kỷ niệm", Icons.Outlined.PhotoLibrary),
    Tab("Hôm nay", Icons.Outlined.WbSunny),
    Tab("Widget", Icons.Outlined.Widgets),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppScreen(vm: MainViewModel, openEventId: Long, onOpened: () -> Unit) {
    val st by vm.state.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableStateOf(0) }
    var sheet by remember { mutableStateOf<Sheet?>(null) }
    val snack = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(openEventId, st.loaded) {
        if (openEventId != 0L && st.loaded) {
            if (st.events.any { it.id == openEventId }) sheet = Sheet.EventDetail(openEventId)
            onOpened()
        }
    }

    fun undoable(msg: String, undo: () -> Unit) = scope.launch {
        // Có nút hoàn tác nhưng vẫn tự tắt sau vài giây
        if (snack.showSnackbar(msg, "Hoàn tác", duration = SnackbarDuration.Short) == SnackbarResult.ActionPerformed) undo()
    }

    val actions = Actions(
        openEvent = { sheet = Sheet.EventDetail(it) },
        openMemory = { sheet = Sheet.MemoryDetail(it) },
        addEvent = { sheet = Sheet.EventForm(null) },
        addMemory = { sheet = Sheet.MemoryForm },
    )

    Scaffold(
        snackbarHost = { SnackbarHost(snack) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { sheet = if (tab == 1) Sheet.MemoryForm else Sheet.EventForm(null) },
                containerColor = MaterialTheme.colorScheme.primary, contentColor = Color.White,
            ) { Icon(Icons.Filled.Add, "Thêm") }
        },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                TABS.forEachIndexed { i, t ->
                    NavigationBarItem(
                        selected = tab == i, onClick = { tab = i },
                        icon = { Icon(t.icon, null) }, label = { Text(t.label) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.surfaceVariant,
                        ),
                    )
                }
            }
        },
    ) { pad ->
        val m = Modifier.padding(pad)
        when (tab) {
            0 -> EventsScreen(st, actions, m)
            1 -> MemoriesScreen(st, actions, m)
            2 -> TodayScreen(st, actions, m)
            else -> WidgetScreen(st, vm, m)
        }
    }

    val current = sheet
    if (current != null) {
        val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val close: () -> Unit = { scope.launch { state.hide() }.invokeOnCompletion { sheet = null } }
        ModalBottomSheet(onDismissRequest = { sheet = null }, sheetState = state, containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
            when (current) {
                is Sheet.EventDetail -> {
                    val e = st.events.firstOrNull { it.id == current.id }
                    if (e == null) LaunchedEffect(Unit) { sheet = null } else EventDetail(
                        e, st.memories.filter { it.eventId == e.id },
                        onEdit = { sheet = Sheet.EventForm(e) },
                        onDelete = {
                            vm.deleteEvent(e); close()
                            undoable("Đã xoá ${e.title}") { vm.saveEvent(e) }
                        },
                        onMemory = { sheet = Sheet.MemoryDetail(it) },
                    )
                }
                is Sheet.MemoryDetail -> {
                    val mem = st.memories.firstOrNull { it.id == current.id }
                    if (mem == null) LaunchedEffect(Unit) { sheet = null } else MemoryDetail(
                        mem, st.events.firstOrNull { it.id == mem.eventId },
                        onEvent = { sheet = Sheet.EventDetail(it) },
                        onDelete = {
                            vm.deleteMemory(mem); close()
                            undoable("Đã xoá kỷ niệm") { vm.saveMemory(mem) }
                        },
                    )
                }
                is Sheet.EventForm -> EventForm(
                    current.event, vm,
                    onSwitch = { sheet = Sheet.MemoryForm },
                ) { e: EventEntity ->
                    vm.saveEvent(e); close(); tab = 0
                    scope.launch { snack.showSnackbar(if (current.event == null) "Đã thêm ${e.title}" else "Đã lưu thay đổi") }
                }
                Sheet.MemoryForm -> MemoryForm(
                    st.events, vm,
                    onSwitch = { sheet = Sheet.EventForm(null) },
                ) { m: MemoryEntity ->
                    vm.saveMemory(m); close(); tab = 1
                    scope.launch { snack.showSnackbar("Đã lưu kỷ niệm") }
                }
            }
        }
    }
}

class Actions(
    val openEvent: (Long) -> Unit,
    val openMemory: (Long) -> Unit,
    val addEvent: () -> Unit,
    val addMemory: () -> Unit,
)
