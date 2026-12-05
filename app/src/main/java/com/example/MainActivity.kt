package com.example

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ads.AdMobManager
import com.example.core.locale.LocaleStorage
import com.example.core.locale.LocalizedAppWrapper
import com.example.core.locale.applyLocale
import com.example.ui.navigation.MetalDetectorAppRoot
import com.example.ui.theme.MetalDetectorProTheme
import com.example.ui.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {

    private val mainViewModel: MainViewModel by viewModels()
    private lateinit var adMobManager: AdMobManager
    private var attachedLanguage: String = "en"

    override fun attachBaseContext(newBase: Context) {
        attachedLanguage = LocaleStorage.getSavedLanguage(newBase)
        super.attachBaseContext(applyLocale(newBase, attachedLanguage))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        adMobManager = AdMobManager(this)

        setContent {
            val prefs by mainViewModel.preferences.collectAsStateWithLifecycle()
            var hasSyncedInitialPref by remember { mutableStateOf(false) }

            LaunchedEffect(Unit) {
                // Defer AdMob/UMP consent initialization until after first frame composition
                adMobManager.initializeWithConsent(this@MainActivity)
            }

            LaunchedEffect(prefs.languageCode) {
                if (!hasSyncedInitialPref) {
                    hasSyncedInitialPref = true
                    LocaleStorage.saveLanguage(this@MainActivity, prefs.languageCode)
                } else if (prefs.languageCode != attachedLanguage) {
                    LocaleStorage.saveLanguage(this@MainActivity, prefs.languageCode)
                    recreate()
                }
            }

            LocalizedAppWrapper(languageCode = prefs.languageCode) {
                MetalDetectorProTheme {
                    MetalDetectorAppRoot(
                        viewModel = mainViewModel,
                        adMobManager = adMobManager
                    )
                }
            }
        }
    }
}
