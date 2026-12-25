package com.example

import android.app.PictureInPictureParams
import android.content.res.Configuration
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.util.Rational
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.ui.FloatingMode
import com.example.ui.SonometroApp
import com.example.ui.SonometerViewModel
import com.example.ui.theme.SonometroTheme

class MainActivity : ComponentActivity() {
    private val viewModel: SonometerViewModel by viewModels()
    private var isInPipMode by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.parseColor("#090D14")),
            navigationBarStyle = SystemBarStyle.dark(Color.parseColor("#090D14"))
        )

        setContent {
            SonometroTheme {
                SonometroApp(
                    viewModel = viewModel,
                    isInPipMode = isInPipMode,
                    onRequestPipToggle = { toggleFloatingOrPip() },
                    onKeepScreenAwakeChanged = { keepAwake ->
                        if (keepAwake) {
                            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                        } else {
                            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                        }
                    }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshPermissions()
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        isInPipMode = isInPictureInPictureMode
        viewModel.setFloatingMode(
            if (isInPictureInPictureMode) FloatingMode.PIP else FloatingMode.NONE
        )
    }

    private fun toggleFloatingOrPip() {
        val current = viewModel.uiState.value.floatingMode
        if (current == FloatingMode.INLINE) {
            viewModel.setFloatingMode(FloatingMode.NONE)
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val params = PictureInPictureParams.Builder()
                .setAspectRatio(Rational(16, 7))
                .build()
            val entered = runCatching { enterPictureInPictureMode(params) }.getOrDefault(false)
            if (!entered) {
                viewModel.setFloatingMode(FloatingMode.INLINE)
            }
        } else {
            viewModel.setFloatingMode(FloatingMode.INLINE)
        }
    }
}
