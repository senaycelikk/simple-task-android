package com.senaycelik.simpletask
import Task
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Checkbox
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.text.style.TextDecoration
import androidx.room.Room
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import java.time.LocalDate
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val database = Room.databaseBuilder(
            applicationContext,
            TaskDatabase::class.java,
            "task_database"
        ).build()
        val prefs = getSharedPreferences("simple_task_prefs", MODE_PRIVATE)
        val currentStreak = prefs.getInt("streak_count", 0)
        val today = LocalDate.now().toString()
        val savedDate = prefs.getString("last_opened_date", null)
        if (savedDate != today) {

            lifecycleScope.launch(Dispatchers.IO) {
                database.taskDao().deleteAllTasks()
            }

            prefs.edit()
                .putString("last_opened_date", today)
                .putBoolean("streak_updated_today", false)
                .apply()
        }

        setContent {
            SimpleTaskApp(database, prefs)
        }
        }
    }


@Composable
fun SimpleTaskApp(database: TaskDatabase, prefs: android.content.SharedPreferences) {

    val tasks = remember {
        mutableStateListOf<Task>()
    }
    var taskText by remember {
        mutableStateOf("")
    }
    var streakCount by remember {
        mutableStateOf(prefs.getInt("streak_count", 0))
    }

    val dao = database.taskDao()
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) {
        val savedTasks = withContext(Dispatchers.IO) {
            dao.getAllTasks()
        }

        tasks.clear()
        tasks.addAll(
            savedTasks.map {
                Task(
                    id = it.id,
                    text = it.text,
                    completed = it.completed
                )
            }
        )
    }
    val activeTaskCount = tasks.count { !it.completed }

    MaterialTheme {
        Surface {

            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                Text(
                    text = "Simple Task",
                    style = MaterialTheme.typography.headlineMedium
                )
                Text(
                    text = "Small progress. Every day.",
                    modifier = Modifier.padding(top = 4.dp, bottom = 16.dp)
                )
                Text(
                    text = "Streak: $streakCount days",
                    modifier = Modifier.padding(bottom = 16.dp)
                )
                OutlinedTextField(
                    value = taskText,
                    onValueChange = { taskText = it },
                    label = { Text("New Task") },
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {

                            if (taskText.isNotBlank() && activeTaskCount < 3) {

                                val newTask = TaskEntity(
                                    text = taskText,
                                    completed = false
                                )

                                scope.launch {
                                    withContext(Dispatchers.IO) {
                                        dao.insertTask(newTask)
                                    }

                                    val updatedTasks = withContext(Dispatchers.IO) {
                                        dao.getAllTasks()
                                    }

                                    tasks.clear()
                                    tasks.addAll(
                                        updatedTasks.map {
                                            Task(
                                                id = it.id,
                                                text = it.text,
                                                completed = it.completed
                                            )
                                        }
                                    )

                                    taskText = ""
                                }
                            }
                    },
                    enabled = taskText.isNotBlank() && activeTaskCount < 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                ) {
                    Text("Add Task")
                }

                Text(
                    text = "$activeTaskCount/3 active tasks",
                    modifier = Modifier.padding(top = 8.dp)
                )
                if (activeTaskCount >= 3) {
                    Text(
                        text = "You can only focus on 3 tasks at a time.",
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }

                LazyColumn(
                    modifier = Modifier
                        .padding(top = 16.dp)
                        .fillMaxWidth()
                ) {
                    items(tasks) { task ->

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp)
                                .background(
                                    color = Color(0xFFE8F0FE),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .padding(12.dp)
                        ) {

                            Checkbox(
                                checked = task.completed,
                                onCheckedChange = { isChecked ->
                                    scope.launch {
                                        val updatedTask = TaskEntity(
                                            id = task.id,
                                            text = task.text,
                                            completed = isChecked
                                        )

                                        withContext(Dispatchers.IO) {
                                            dao.updateTask(updatedTask)
                                        }
                                        if (isChecked) {

                                            val streakUpdatedToday = prefs.getBoolean("streak_updated_today", false)

                                            if (!streakUpdatedToday) {

                                                val currentStreak = prefs.getInt("streak_count", 0)
                                                streakCount = currentStreak + 1

                                                prefs.edit()
                                                    .putInt("streak_count", currentStreak + 1)
                                                    .putBoolean("streak_updated_today", true)
                                                    .apply()
                                            }

                                        }

                                        val updatedTasks = withContext(Dispatchers.IO) {
                                            dao.getAllTasks()
                                        }

                                        tasks.clear()
                                        tasks.addAll(
                                            updatedTasks.map {
                                                Task(
                                                    id = it.id,
                                                    text = it.text,
                                                    completed = it.completed
                                                )
                                            }
                                        )
                                    }
                                }
                            )

                            Text(
                                text = task.text,
                                textDecoration = if (task.completed) TextDecoration.LineThrough else null,
                                modifier = Modifier.padding(start = 8.dp, top = 12.dp)
                            )
                            IconButton(
                                onClick = {
                                    scope.launch {
                                        val taskToDelete = TaskEntity(
                                            id = task.id,
                                            text = task.text,
                                            completed = task.completed
                                        )

                                        withContext(Dispatchers.IO) {
                                            dao.deleteTask(taskToDelete)
                                        }

                                        val updatedTasks = withContext(Dispatchers.IO) {
                                            dao.getAllTasks()
                                        }

                                        tasks.clear()
                                        tasks.addAll(
                                            updatedTasks.map {
                                                Task(
                                                    id = it.id,
                                                    text = it.text,
                                                    completed = it.completed
                                                )
                                            }
                                        )
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Delete Task"
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}