package com.example.tasknest

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

// Navigation destinations
sealed class Screen {
    data object Login : Screen()
    data object Register : Screen()
    data object TaskList : Screen()
    data object AddTask : Screen()
    data class EditTask(val task: TaskItem) : Screen()
    data object Profile : Screen()
}

// Extended task model for Add/Edit screens
data class TaskItem(
    val id: String = "",
    val title: String = "",
    val description: String = "",
    val category: String = "",
    val dueDate: String = "",
    val priority: String = "Medium",
    val completed: Boolean = false
)

@Composable
fun TaskNestApp(auth: FirebaseAuth, firestore: FirebaseFirestore) {
    var currentScreen by remember { mutableStateOf<Screen>(Screen.Login) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var userName by remember { mutableStateOf<String?>(null) }

    fun fetchUserName(uid: String) {
        firestore.collection("users")
            .document(uid)
            .get()
            .addOnSuccessListener { doc ->
                userName = doc.getString("name")
            }
    }

    fun handleLogin(email: String, password: String) {
        if (email.isBlank() || password.isBlank()) {
            errorMessage = "Email and password cannot be empty"
            return
        }
        isLoading = true
        errorMessage = null

        auth.signInWithEmailAndPassword(email, password)
            .addOnCompleteListener { task ->
                isLoading = false
                if (task.isSuccessful) {
                    val uid = auth.currentUser?.uid
                    if (uid != null) {
                        fetchUserName(uid)
                    }
                    currentScreen = Screen.TaskList
                } else {
                    errorMessage = task.exception?.localizedMessage ?: "Login failed"
                }
            }
    }

    fun handleRegister(name: String, email: String, password: String, confirmPassword: String) {
        if (name.isBlank() || email.isBlank() || password.isBlank() || confirmPassword.isBlank()) {
            errorMessage = "All fields are required"
            return
        }
        if (password.length < 6) {
            errorMessage = "Password must be at least 6 characters"
            return
        }
        if (password != confirmPassword) {
            errorMessage = "Passwords do not match"
            return
        }

        isLoading = true
        errorMessage = null

        auth.createUserWithEmailAndPassword(email, password)
            .addOnCompleteListener { task ->
                if (!task.isSuccessful) {
                    isLoading = false
                    errorMessage = task.exception?.localizedMessage ?: "Registration failed"
                    return@addOnCompleteListener
                }

                val uid = auth.currentUser?.uid
                if (uid != null) {
                    val profile = hashMapOf(
                        "name" to name.trim(),
                        "email" to email.trim()
                    )

                    firestore.collection("users")
                        .document(uid)
                        .set(profile)
                        .addOnSuccessListener {
                            userName = name.trim()
                            isLoading = false
                            currentScreen = Screen.TaskList
                        }
                        .addOnFailureListener { e ->
                            isLoading = false
                            errorMessage = e.localizedMessage ?: "Could not save profile"
                        }
                } else {
                    isLoading = false
                    errorMessage = "No user id found after registration"
                }
            }
    }

    fun handleLogout() {
        auth.signOut()
        userName = null
        currentScreen = Screen.Login
    }

    val userId = auth.currentUser?.uid ?: ""
    val email = auth.currentUser?.email

    when (val screen = currentScreen) {
        is Screen.Login -> LoginScreen(
            isLoading = isLoading,
            errorMessage = errorMessage,
            onLogin = { emailInput, password ->
                handleLogin(emailInput, password)
            },
            onGoToRegister = { currentScreen = Screen.Register }
        )

        is Screen.Register -> RegisterScreen(
            isLoading = isLoading,
            errorMessage = errorMessage,
            onRegister = { name, emailInput, password, confirm ->
                handleRegister(name, emailInput, password, confirm)
            },
            onGoToLogin = { currentScreen = Screen.Login }
        )

        is Screen.TaskList -> TaskListScreen(
            firestore = firestore,
            userId = userId,
            userName = userName,
            onLogout = { handleLogout() },
            onAddTask = { currentScreen = Screen.AddTask },
            onEditTask = { task -> currentScreen = Screen.EditTask(task) },
            onProfile = { currentScreen = Screen.Profile }
        )

        is Screen.AddTask -> AddTaskScreen(
            firestore = firestore,
            userId = userId,
            onBack = { currentScreen = Screen.TaskList }
        )

        is Screen.EditTask -> EditTaskScreen(
            firestore = firestore,
            userId = userId,
            originalTask = screen.task,
            onBack = { currentScreen = Screen.TaskList }
        )

        is Screen.Profile -> ProfileScreen(
            firestore = firestore,
            userId = userId,
            currentName = userName,
            currentEmail = email,
            onBack = { currentScreen = Screen.TaskList },
            onNameUpdated = { updated -> userName = updated }
        )
    }
}

@Composable
fun LoginScreen(
    isLoading: Boolean,
    errorMessage: String?,
    onLogin: (String, String) -> Unit,
    onGoToRegister: () -> Unit
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    Surface(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "TaskNest",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Stay organized and on top of your day",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(Modifier.height(24.dp))

                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Email") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(12.dp))

                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Password") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(16.dp))

                    if (errorMessage != null) {
                        Text(
                            text = errorMessage,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                        Spacer(Modifier.height(8.dp))
                    }

                    Button(
                        onClick = { onLogin(email.trim(), password.trim()) },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !isLoading
                    ) {
                        Text(if (isLoading) "Logging in..." else "Login")
                    }

                    Spacer(Modifier.height(12.dp))

                    TextButton(onClick = onGoToRegister) {
                        Text("Don’t have an account? Register")
                    }
                }
            }
        }
    }
}

@Composable
fun RegisterScreen(
    isLoading: Boolean,
    errorMessage: String?,
    onRegister: (String, String, String, String) -> Unit,
    onGoToLogin: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }

    Surface(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Create Account",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Sign up to start organizing your tasks",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(Modifier.height(20.dp))

                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Name") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(12.dp))

                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Email") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(12.dp))

                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Password") },
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(12.dp))

                    OutlinedTextField(
                        value = confirmPassword,
                        onValueChange = { confirmPassword = it },
                        label = { Text("Confirm Password") },
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(16.dp))

                    if (errorMessage != null) {
                        Text(
                            text = errorMessage,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                        Spacer(Modifier.height(8.dp))
                    }

                    Button(
                        onClick = {
                            onRegister(
                                name.trim(),
                                email.trim(),
                                password.trim(),
                                confirmPassword.trim()
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !isLoading
                    ) {
                        Text(if (isLoading) "Creating account..." else "Register")
                    }
                    Spacer(Modifier.height(12.dp))

                    TextButton(onClick = onGoToLogin) {
                        Text("Already have an account? Login")
                    }
                }
            }
        }
    }
}

@Composable
fun TaskListScreen(
    firestore: FirebaseFirestore,
    userId: String,
    userName: String?,
    onLogout: () -> Unit,
    onAddTask: () -> Unit,
    onEditTask: (TaskItem) -> Unit,
    onProfile: () -> Unit
) {
    var tasks by remember { mutableStateOf<List<TaskItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    fun loadTasks() {
        if (userId.isEmpty()) return
        isLoading = true
        errorMessage = null

        firestore.collection("users")
            .document(userId)
            .collection("tasks")
            .get()
            .addOnSuccessListener { result ->
                val loaded = result.documents.map { doc ->
                    TaskItem(
                        id = doc.id,
                        title = doc.getString("title") ?: "",
                        description = doc.getString("description") ?: "",
                        category = doc.getString("category") ?: "",
                        dueDate = doc.getString("dueDate") ?: "",
                        priority = doc.getString("priority") ?: "Medium",
                        completed = doc.getBoolean("completed") ?: false
                    )
                }
                tasks = loaded
                isLoading = false
            }
            .addOnFailureListener { e ->
                errorMessage = e.localizedMessage ?: "Failed to load tasks"
                isLoading = false
            }
    }

    LaunchedEffect(userId) {
        if (userId.isNotEmpty()) {
            loadTasks()
        }
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = onAddTask) {
                Text("+")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Hi, ${userName ?: "there"}",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        "Your daily tasks in one place",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    TextButton(onClick = onProfile) {
                        Text("Profile")
                    }
                    TextButton(onClick = onLogout) {
                        Text("Logout")
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            if (errorMessage != null) {
                Text(
                    text = errorMessage!!,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(Modifier.height(8.dp))
            }

            Text(
                "Your tasks",
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(Modifier.height(8.dp))

            if (isLoading && tasks.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(tasks) { task ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp)
                                .clickable { /* toggle handled in Edit screen, keep tap for edit if you want */ },
                            shape = RoundedCornerShape(12.dp),
                            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (task.completed)
                                    MaterialTheme.colorScheme.surfaceVariant
                                else
                                    MaterialTheme.colorScheme.surface
                            )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = task.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            textDecoration = if (task.completed)
                                                TextDecoration.LineThrough else TextDecoration.None
                                        )
                                        if (task.description.isNotBlank()) {
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                text = task.description,
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                        }
                                    }
                                    Text(
                                        text = task.priority,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = when (task.priority) {
                                            "High" -> Color(0xFFD32F2F)
                                            "Low" -> Color(0xFF388E3C)
                                            else -> MaterialTheme.colorScheme.primary
                                        }
                                    )
                                }

                                Spacer(Modifier.height(4.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        if (task.category.isNotBlank()) {
                                            Text(
                                                text = "Category: ${task.category}",
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        }
                                        if (task.dueDate.isNotBlank()) {
                                            Text(
                                                text = "Due: ${task.dueDate}",
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        }
                                        if (task.completed) {
                                            Text(
                                                text = "Completed",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color(0xFF4CAF50)
                                            )
                                        }
                                    }
                                    TextButton(onClick = { onEditTask(task) }) {
                                        Text("Edit")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AddTaskScreen(
    firestore: FirebaseFirestore,
    userId: String,
    onBack: () -> Unit
) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("") }
    var dueDate by remember { mutableStateOf("") }
    var priority by remember { mutableStateOf("Medium") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isSaving by remember { mutableStateOf(false) }

    fun saveTask() {
        if (userId.isEmpty()) {
            errorMessage = "User not logged in"
            return
        }
        if (title.isBlank()) {
            errorMessage = "Title cannot be empty"
            return
        }

        isSaving = true
        errorMessage = null

        val taskMap = hashMapOf(
            "title" to title.trim(),
            "description" to description.trim(),
            "category" to category.trim(),
            "dueDate" to dueDate.trim(),
            "priority" to priority,
            "completed" to false
        )

        firestore.collection("users")
            .document(userId)
            .collection("tasks")
            .add(taskMap)
            .addOnSuccessListener {
                isSaving = false
                onBack()
            }
            .addOnFailureListener { e ->
                isSaving = false
                errorMessage = e.localizedMessage ?: "Failed to save task"
            }
    }

    Scaffold { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(24.dp)
        ) {
            Text(
                text = "Add Task",
                style = MaterialTheme.typography.headlineMedium
            )
            Spacer(Modifier.height(16.dp))

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Title") },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Description") },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))

            OutlinedTextField(
                value = category,
                onValueChange = { category = it },
                label = { Text("Category") },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))

            OutlinedTextField(
                value = dueDate,
                onValueChange = { dueDate = it },
                label = { Text("Due Date (YYYY-MM-DD)") },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))

            Text("Priority", style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(4.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                PriorityOption("High", priority) { priority = it }
                Spacer(Modifier.width(8.dp))
                PriorityOption("Medium", priority) { priority = it }
                Spacer(Modifier.width(8.dp))
                PriorityOption("Low", priority) { priority = it }
            }

            Spacer(Modifier.height(16.dp))

            if (errorMessage != null) {
                Text(
                    text = errorMessage!!,
                    color = MaterialTheme.colorScheme.error
                )
                Spacer(Modifier.height(8.dp))
            }

            Button(
                onClick = { saveTask() },
                modifier = Modifier.fillMaxWidth(),
                enabled = !isSaving
            ) {
                Text(if (isSaving) "Saving..." else "Save Task")
            }

            Spacer(Modifier.height(8.dp))
            TextButton(onClick = onBack) {
                Text("Cancel")
            }
        }
    }
}

@Composable
fun EditTaskScreen(
    firestore: FirebaseFirestore,
    userId: String,
    originalTask: TaskItem,
    onBack: () -> Unit
) {
    var title by remember { mutableStateOf(originalTask.title) }
    var description by remember { mutableStateOf(originalTask.description) }
    var category by remember { mutableStateOf(originalTask.category) }
    var dueDate by remember { mutableStateOf(originalTask.dueDate) }
    var priority by remember { mutableStateOf(originalTask.priority) }
    var completed by remember { mutableStateOf(originalTask.completed) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isSaving by remember { mutableStateOf(false) }

    fun updateTask() {
        if (userId.isEmpty() || originalTask.id.isEmpty()) {
            errorMessage = "Missing task information"
            return
        }
        if (title.isBlank()) {
            errorMessage = "Title cannot be empty"
            return
        }

        isSaving = true
        errorMessage = null

        val updates = mapOf(
            "title" to title.trim(),
            "description" to description.trim(),
            "category" to category.trim(),
            "dueDate" to dueDate.trim(),
            "priority" to priority,
            "completed" to completed
        )

        firestore.collection("users")
            .document(userId)
            .collection("tasks")
            .document(originalTask.id)
            .update(updates)
            .addOnSuccessListener {
                isSaving = false
                onBack()
            }
            .addOnFailureListener { e ->
                isSaving = false
                errorMessage = e.localizedMessage ?: "Failed to update task"
            }
    }

    Scaffold { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(24.dp)
        ) {
            Text(
                text = "Edit Task",
                style = MaterialTheme.typography.headlineMedium
            )
            Spacer(Modifier.height(16.dp))

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Title") },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Description") },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))

            OutlinedTextField(
                value = category,
                onValueChange = { category = it },
                label = { Text("Category") },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))

            OutlinedTextField(
                value = dueDate,
                onValueChange = { dueDate = it },
                label = { Text("Due Date (YYYY-MM-DD)") },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))

            Text("Priority", style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(4.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                PriorityOption("High", priority) { priority = it }
                Spacer(Modifier.width(8.dp))
                PriorityOption("Medium", priority) { priority = it }
                Spacer(Modifier.width(8.dp))
                PriorityOption("Low", priority) { priority = it }
            }

            Spacer(Modifier.height(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = completed,
                    onCheckedChange = { completed = it }
                )
                Text("Mark as completed")
            }

            Spacer(Modifier.height(16.dp))

            if (errorMessage != null) {
                Text(
                    text = errorMessage!!,
                    color = MaterialTheme.colorScheme.error
                )
                Spacer(Modifier.height(8.dp))
            }

            Button(
                onClick = { updateTask() },
                modifier = Modifier.fillMaxWidth(),
                enabled = !isSaving
            ) {
                Text(if (isSaving) "Saving..." else "Save Changes")
            }

            Spacer(Modifier.height(8.dp))
            TextButton(onClick = onBack) {
                Text("Cancel")
            }
        }
    }
}

@Composable
fun PriorityOption(
    label: String,
    current: String,
    onSelect: (String) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(
            selected = current == label,
            onClick = { onSelect(label) }
        )
        Text(label)
    }
}

@Composable
fun ProfileScreen(
    firestore: FirebaseFirestore,
    userId: String,
    currentName: String?,
    currentEmail: String?,
    onBack: () -> Unit,
    onNameUpdated: (String) -> Unit
) {
    var name by remember { mutableStateOf(currentName ?: "") }
    var isSaving by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }

    fun saveProfile() {
        if (userId.isEmpty()) {
            message = "User not logged in"
            return
        }
        isSaving = true
        message = null

        val updates = hashMapOf(
            "name" to name.trim(),
            "email" to (currentEmail ?: "")
        )

        firestore.collection("users")
            .document(userId)
            .set(updates)
            .addOnSuccessListener {
                isSaving = false
                onNameUpdated(name.trim())
                message = "Profile updated"
            }
            .addOnFailureListener { e ->
                isSaving = false
                message = e.localizedMessage ?: "Failed to update profile"
            }
    }

    Scaffold { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(24.dp)
        ) {
            Text(
                text = "Profile",
                style = MaterialTheme.typography.headlineMedium
            )
            Spacer(Modifier.height(16.dp))

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Name") },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))

            OutlinedTextField(
                value = currentEmail ?: "",
                onValueChange = { },
                label = { Text("Email") },
                enabled = false,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(16.dp))

            if (message != null) {
                Text(
                    text = message!!,
                    color = if (message == "Profile updated")
                        Color(0xFF4CAF50)
                    else
                        MaterialTheme.colorScheme.error
                )
                Spacer(Modifier.height(8.dp))
            }

            Button(
                onClick = { saveProfile() },
                modifier = Modifier.fillMaxWidth(),
                enabled = !isSaving
            ) {
                Text(if (isSaving) "Saving..." else "Save Profile")
            }

            Spacer(Modifier.height(8.dp))
            TextButton(onClick = onBack) {
                Text("Back")
            }
        }
    }
}
