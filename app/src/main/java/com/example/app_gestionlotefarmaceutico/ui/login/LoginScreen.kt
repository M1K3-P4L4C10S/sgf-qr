package com.example.app_gestionlotefarmaceutico.ui.login

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.app_gestionlotefarmaceutico.R
import com.example.app_gestionlotefarmaceutico.data.auth.AuthDataStore
import com.example.app_gestionlotefarmaceutico.auth.AuthRepository
import kotlinx.coroutines.launch
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.saveable.rememberSaveable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginScreen(onLoginSuccess: () -> Unit) {
    val ctx = LocalContext.current
    val store = remember { AuthDataStore(ctx) }
    val repo = remember { AuthRepository() }

    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val canSubmit = email.isNotBlank() && password.isNotBlank() && !loading

    fun doLogin() {
        if (!canSubmit) return
        scope.launch {
            error = null
            loading = true

            // Timeout de 12s. Si se vence, mostramos error claro.
            val result = withTimeoutOrNull(12_000) {
                withContext(Dispatchers.IO) { repo.signIn(email.trim(), password.trim()) }
            }

            loading = false

            if (result == null) {
                error = "Tiempo de espera agotado. Revisa tu conexión e inténtalo de nuevo."
                return@launch
            }

            if (result.isSuccess) {
                // Calcula nombre/rol rápido
                val nombre = email.substringBefore("@").ifBlank { "Usuario" }
                val rol = when {
                    email.contains("admin", true) -> "admin"
                    email.contains("almacen", true) -> "almacenista"
                    email.contains("super", true) -> "supervisor"
                    else -> "consulta"
                }

                // ⚡ Navega primero…
                onLoginSuccess()

                // …y guarda en DataStore en paralelo (no bloquea la navegación)
                scope.launch(Dispatchers.IO) {
                    runCatching {
                        val a = async { store.setNombre(nombre) }
                        val b = async { store.setUserRole(rol) }
                        a.await(); b.await()
                    }
                }
            } else {
                error = result.exceptionOrNull()?.message ?: "Credenciales incorrectas"
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF7F8FA))
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header con logo (derecha) y título (izquierda) a la misma altura
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(230.dp)
                    .background(
                        color = Color(0xFF7DB6F6),
                        shape = RoundedCornerShape(bottomStart = 40.dp, bottomEnd = 40.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "SGF-QR",
                            fontSize = 50.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.White,
                            modifier = Modifier.weight(1f)
                        )
                        Image(
                            painter = painterResource(R.drawable.logo_farmacia),
                            contentDescription = "Logo",
                            modifier = Modifier.size(150.dp),
                            contentScale = ContentScale.Fit
                        )
                    }
                }
            }

            Spacer(Modifier.height(45.dp))

            // Subtítulo centrado
            Text(
                "Iniciar Sesión",
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Black
            )
            Spacer(Modifier.height(30.dp))

            // Usuario
            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                leadingIcon = { Image(painterResource(R.drawable.ic_user), null, Modifier.size(30.dp)) },
                label = { Text("Usuario") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Email,
                    imeAction = ImeAction.Next
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 32.dp),
                shape = RoundedCornerShape(28.dp)
            )

            Spacer(Modifier.height(18.dp))

            // Contraseña
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                leadingIcon = { Image(painterResource(R.drawable.ic_key), null, Modifier.size(22.dp)) },
                label = { Text("Contraseña") },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { doLogin() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 32.dp),
                shape = RoundedCornerShape(28.dp)
            )

            Spacer(Modifier.height(22.dp))

            // Botón acceder
            Button(
                onClick = { doLogin() },
                enabled = canSubmit,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF497BC9)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 80.dp)
                    .height(52.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(
                    if (loading) "Accediendo..." else "Acceder",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            error?.let {
                Spacer(Modifier.height(12.dp))
                Text(it, color = MaterialTheme.colorScheme.error)
            }

            Spacer(Modifier.height(16.dp))
            Text(
                "Este es un sistema cerrado. Para registrarse, contacte a su administrador.",
                fontSize = 12.sp,
                color = Color.Gray,
                modifier = Modifier.padding(horizontal = 32.dp),
                lineHeight = 16.sp
            )
        }

        // Overlay de carga
        if (loading) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    color = Color(0xFF497BC9),
                    strokeWidth = 4.dp
                )
            }
        }
    }
}
