package com.example

import android.app.PictureInPictureParams
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.example.ui.CoreExecViewModel
import com.example.ui.CoreExecViewModelFactory
import com.example.ui.screens.HomeScreen
import com.example.ui.theme.CoreExecTheme
import com.example.ui.theme.TerminalBackground
import rikka.shizuku.Shizuku

class MainActivity : ComponentActivity() {

    companion object {
        private var instance: MainActivity? = null

        fun enterPiPMode() {
            instance?.enterPiP()
        }
    }

    private val viewModel: CoreExecViewModel by viewModels {
        val app = application as CoreExecApplication
        CoreExecViewModelFactory(app.repository)
    }

    private val shizukuPermissionListener = Shizuku.OnRequestPermissionResultListener { _, _ ->
        viewModel.checkPrivileges()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        instance = this
        enableEdgeToEdge()

        try {
            Shizuku.addRequestPermissionResultListener(shizukuPermissionListener)
        } catch (ignored: Throwable) {}

        setContent {
            CoreExecTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = TerminalBackground
                ) {
                    HomeScreen(viewModel = viewModel)
                }
            }
        }
    }

    fun enterPiP() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            try {
                val params = PictureInPictureParams.Builder()
                    .setAspectRatio(Rational(1, 1))
                    .build()
                enterPictureInPictureMode(params)
            } catch (e: Exception) {
                Log.w("MainActivity", "Erro ao entrar em PiP: ${e.message}")
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.checkPrivileges()
    }

    override fun onDestroy() {
        super.onDestroy()
        if (instance == this) instance = null
        try {
            Shizuku.removeRequestPermissionResultListener(shizukuPermissionListener)
        } catch (ignored: Throwable) {}
    }
}
