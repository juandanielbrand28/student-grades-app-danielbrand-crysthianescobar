package com.estudiante.studentgradesapp

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.google.firebase.Firebase
import com.google.firebase.firestore.firestore
import com.google.firebase.firestore.ktx.firestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            StudentFormScreen()
        }
    }
}

@Composable
fun StudentFormScreen() {
    var studentName by remember { mutableStateOf("") }
    var studentGrade by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var firebaseStatus by remember { mutableStateOf("Probando conexión...") }

    // Inicialización segura de Firebase
    val firestore = try {
        Firebase.firestore
    } catch (e: Exception) {
        Log.e("FIREBASE", "Error inicializando Firestore: ${e.message}")
        null
    }

    // Verificar estado de Firebase
    LaunchedEffect(Unit) {
        if (firestore != null) {
            firebaseStatus = "✅ Firebase conectado"
            Log.d("FIREBASE", "Firestore inicializado correctamente")
        } else {
            firebaseStatus = "❌ Error en Firebase"
            Log.e("FIREBASE", "No se pudo inicializar Firestore")
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Student Grades App",
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        // Estado de Firebase
        Text(
            text = firebaseStatus,
            style = MaterialTheme.typography.bodySmall,
            color = if (firebaseStatus.contains("✅")) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.error,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        OutlinedTextField(
            value = studentName,
            onValueChange = {
                studentName = it
                message = ""
            },
            label = { Text("Student Name") },
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            singleLine = true
        )

        OutlinedTextField(
            value = studentGrade,
            onValueChange = {
                if (it.isEmpty() || it.matches(Regex("^[0-9]*(\\.[0-9]{0,2})?\$"))) {
                    studentGrade = it
                    message = ""
                }
            },
            label = { Text("Grade (0-100)") },
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 32.dp),
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
        )

        Button(
            onClick = {
                if (firestore == null) {
                    message = "❌ Error: Firebase no disponible"
                    return@Button
                }

                if (studentName.isEmpty() || studentGrade.isEmpty()) {
                    message = "❌ Por favor llena todos los campos"
                    return@Button
                }

                val gradeValue = studentGrade.toDoubleOrNull()
                if (gradeValue == null || gradeValue < 0 || gradeValue > 100) {
                    message = "❌ La nota debe ser un número entre 0 y 100"
                    return@Button
                }

                isLoading = true
                message = "⏳ Enviando datos..."

                val student = hashMapOf(
                    "name" to studentName,
                    "grade" to gradeValue,
                    "timestamp" to System.currentTimeMillis(),
                    "app" to "StudentGradesCD"
                )

                Log.d("FIREBASE", "Intentando guardar: $student")

                firestore.collection("students")
                    .add(student)
                    .addOnSuccessListener { documentReference ->
                        Log.d("FIREBASE", "✅ ÉXITO: ID: ${documentReference.id}")
                        message = "✅ Estudiante '$studentName' guardado!"
                        studentName = ""
                        studentGrade = ""
                        isLoading = false
                    }
                    .addOnFailureListener { e ->
                        Log.e("FIREBASE", "❌ ERROR: ${e.message}")
                        message = "❌ Error al guardar: ${e.localizedMessage}"
                        isLoading = false
                    }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            enabled = !isLoading && firestore != null
        ) {
            if (isLoading) {
                Text("Enviando...")
            } else {
                Text("Submit")
            }
        }

        if (message.isNotEmpty()) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = if (message.contains("❌")) MaterialTheme.colorScheme.error
                else MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .padding(top = 16.dp)
                    .fillMaxWidth()
            )
        }

        // Información de ayuda
        Text(
            text = "Si hay errores, verifica:\n1. Conexión a internet\n2. google-services.json",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 32.dp)
        )
    }
}