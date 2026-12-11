package com.memory.app

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.mutableLongStateOf
import com.memory.app.ui.AppScreen
import com.memory.app.ui.MainViewModel
import com.memory.app.ui.MemoryTheme

class MainActivity : ComponentActivity() {
    companion object { const val EXTRA_EVENT = "event" }

    private val vm: MainViewModel by viewModels()
    /** Mốc cần mở khi người dùng chạm vào widget hoặc thông báo. */
    private val openEvent = mutableLongStateOf(0L)

    private val askNotif = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        readIntent(intent)
        if (Build.VERSION.SDK_INT >= 33) askNotif.launch(Manifest.permission.POST_NOTIFICATIONS)
        setContent {
            MemoryTheme {
                AppScreen(vm, openEvent.longValue) { openEvent.longValue = 0L }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        readIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        vm.refresh() // quay lại app sau khi cấp quyền nhắc chính xác hoặc qua ngày mới
    }

    private fun readIntent(i: Intent?) {
        val id = i?.getLongExtra(EXTRA_EVENT, 0L) ?: 0L
        if (id != 0L) openEvent.longValue = id
    }
}
