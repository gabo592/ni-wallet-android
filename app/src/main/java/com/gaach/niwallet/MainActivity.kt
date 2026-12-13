package com.gaach.niwallet

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.gaach.niwallet.app.NiwalletApp
import com.gaach.niwallet.app.NiwalletApplication
import com.gaach.niwallet.core.designsystem.theme.NiwalletTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as NiwalletApplication).container
        setContent { NiwalletTheme { NiwalletApp(container) } }
    }
}
