package com.personaldiscipline.assistant

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.room.Room
import com.personaldiscipline.assistant.data.AppDatabase
import com.personaldiscipline.assistant.data.DisciplineRepository
import com.personaldiscipline.assistant.data.UserPreferencesRepository
import com.personaldiscipline.assistant.ui.DisciplineApp
import com.personaldiscipline.assistant.ui.DisciplineViewModel

class MainActivity : ComponentActivity() {
    private val database by lazy {
        Room.databaseBuilder(applicationContext, AppDatabase::class.java, "personal-discipline.db")
            .build()
    }

    @Suppress("UNCHECKED_CAST")
    private val viewModelFactory by lazy {
        val repository = DisciplineRepository(database)
        val preferences = UserPreferencesRepository(applicationContext)
        object : ViewModelProvider.Factory {
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(DisciplineViewModel::class.java)) {
                    return DisciplineViewModel(repository, preferences) as T
                }
                throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DisciplineApp(viewModelFactory)
        }
    }
}
