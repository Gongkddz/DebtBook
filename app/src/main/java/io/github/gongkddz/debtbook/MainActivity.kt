package io.github.gongkddz.debtbook

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import io.github.gongkddz.debtbook.data.Store
import io.github.gongkddz.debtbook.ui.DebtBookApp
import io.github.gongkddz.debtbook.ui.theme.DebtBookTheme

class MainActivity : ComponentActivity() {

    private lateinit var store: Store

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = Store(applicationContext)
        enableEdgeToEdge()
        setContent {
            DebtBookTheme { DebtBookApp(store) }
        }
    }
}
