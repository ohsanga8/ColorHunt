package com.example.colorhunt

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.colorhunt.repository.AssetCatalogRepository
import com.example.colorhunt.repository.FirestoreCatalogRepository
import com.example.colorhunt.repository.FirestoreFindRepository
import com.example.colorhunt.repository.LocalFindStore
import com.example.colorhunt.ui.ColorHuntApp
import com.example.colorhunt.ui.HuntViewModel
import com.example.colorhunt.ui.theme.HuntTheme

class MainActivity : ComponentActivity() {
    private val vm: HuntViewModel by viewModels {
        viewModelFactory {
            initializer {
                val catalog = FirestoreCatalogRepository(AssetCatalogRepository(application))
                val findStore = FirestoreFindRepository(application, LocalFindStore(application))
                HuntViewModel(application, catalog, findStore)
            }
        }
    }

    private val dateChanges = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = vm.refreshDate()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { HuntTheme(vm.screenMode) { ColorHuntApp(vm) } }
    }

    override fun onStart() {
        super.onStart()
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_DATE_CHANGED)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
        }
        ContextCompat.registerReceiver(this, dateChanges, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        vm.refreshDate()
    }

    override fun onStop() {
        unregisterReceiver(dateChanges)
        super.onStop()
    }
}