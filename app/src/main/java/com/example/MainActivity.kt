package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider
import androidx.room.Room
import com.example.data.AppDatabase
import com.example.data.AuroraRepository
import com.example.ui.screens.AuroraDashboardScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.AuroraViewModel
import com.example.ui.viewmodel.AuroraViewModelFactory

class MainActivity : ComponentActivity() {
    private lateinit var database: AppDatabase
    private lateinit var repository: AuroraRepository
    private lateinit var viewModel: AuroraViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Initialize Room Database
        database = Room.databaseBuilder(
            applicationContext,
            AppDatabase::class.java,
            "aurora_guardian_db"
        )
        .fallbackToDestructiveMigration()
        .build()

        val dao = database.auroraDao()
        repository = AuroraRepository(dao)

        // Initialize ViewModel with Custom Factory
        val factory = AuroraViewModelFactory(application, repository)
        viewModel = ViewModelProvider(this, factory)[AuroraViewModel::class.java]

        setContent {
            MyApplicationTheme {
                AuroraDashboardScreen(viewModel = viewModel)
            }
        }
    }
}
