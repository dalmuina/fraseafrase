package com.dalmuina.fraseafrase

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.dalmuina.fraseafrase.core.designsystem.theme.AppTheme
import com.dalmuina.fraseafrase.ui.FraseAFraseApp
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject
    lateinit var refreshEntitlementsOnStart: RefreshEntitlementsOnStart

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(newBase.withTranslatedLocale())
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        lifecycle.addObserver(refreshEntitlementsOnStart)
        enableEdgeToEdge()
        setContent {
            AppTheme {
                FraseAFraseApp()
            }
        }
    }
}
