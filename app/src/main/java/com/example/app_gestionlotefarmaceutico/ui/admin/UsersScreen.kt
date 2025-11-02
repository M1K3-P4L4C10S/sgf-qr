@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.example.app_gestionlotefarmaceutico.ui.admin

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.app_gestionlotefarmaceutico.data.firebase.AppUser
import com.example.app_gestionlotefarmaceutico.data.firebase.UsersRepository
import kotlinx.coroutines.launch

@Composable
fun UsersScreen() {
    val repo = remember { UsersRepository() }
    val snack = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val users by repo.observe().collectAsState(initial = emptyList())

    var showAdd by remember { mutableStateOf(false) }
    var editUser: AppUser? by remember { mutableStateOf(null) }
    var toDelete: AppUser? by remember { mutableStateOf(null) }
    var deleting by remember { mutableStateOf(false) }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Usuarios y Roles") }) },
        floatingActionButton = {
            FilledTonalIconButton(onClick = { showAdd = true }) {
                Icon(Icons.Filled.PersonAdd, contentDescription = "Agregar usuario")
            }
        },
        snackbarHost = { SnackbarHost(snack) }
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .background(Color(0xFFF5F7FB))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Surface(shape = RoundedCornerShape(22.dp), tonalElevation = 6.dp) {
                val headerGradient = Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.primary.copy(alpha = .95f),
                        MaterialTheme.colorScheme.primary
                    )
                )
                Row(
                    Modifier
                        .fillMaxWidth()
                        .background(headerGradient, RoundedCornerShape(22.dp))
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Group, null, tint = Color.White)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            "Administración de usuarios",
                            style = MaterialTheme.typography.titleLarge.copy(
                                color = Color.White, fontWeight = FontWeight.SemiBold
                            )
                        )
                        Text(
                            "Roles: admin, almacenista, supervisor, consulta",
                            color = Color.White
                        )
                    }
                }
            }

            if (users.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Sin usuarios", color = Color.Gray)
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(users, key = { it.id }) { u ->
                        UserRow(
                            user = u,
                            onEdit = { editUser = u },
                            onDelete = { toDelete = u }
                        )
                    }
                }
            }
        }

        // Agregar
        if (showAdd) {
            AddUserDialog(
                title = "Agregar usuario",
                initial = null,
                onDismiss = { showAdd = false },
                onSave = { nuevo ->
                    scope.launch {
                        val id = nuevo.email.lowercase()
                        runCatching {
                            repo.addUser(id, nuevo.nombre, nuevo.email, nuevo.rol)
                        }.onSuccess {
                            snack.showSnackbar("Usuario agregado ✅")
                            showAdd = false
                        }.onFailure {
                            snack.showSnackbar("Error: ${it.message}")
                        }
                    }
                }
            )
        }

        // Editar
        editUser?.let { current ->
            AddUserDialog(
                title = "Editar usuario",
                initial = current,
                onDismiss = { editUser = null },
                onSave = { mod ->
                    scope.launch {
                        runCatching {
                            repo.updateUser(current.id, mod.nombre, mod.email, mod.rol)
                        }.onSuccess {
                            snack.showSnackbar("Usuario actualizado ✅")
                            editUser = null
                        }.onFailure {
                            snack.showSnackbar("Error: ${it.message}")
                        }
                    }
                }
            )
        }

        // Eliminar
        toDelete?.let { u ->
            AlertDialog(
                onDismissRequest = { if (!deleting) toDelete = null },
                title = { Text("Eliminar usuario") },
                text = { Text("¿Seguro que deseas eliminar a \"${u.nombre}\"?") },
                confirmButton = {
                    TextButton(
                        enabled = !deleting,
                        onClick = {
                            deleting = true
                            scope.launch {
                                runCatching { repo.deleteUser(u.id) }
                                    .onSuccess { snack.showSnackbar("Usuario eliminado ✅") }
                                    .onFailure { snack.showSnackbar("Error: ${it.message}") }
                                deleting = false
                                toDelete = null
                            }
                        }
                    ) { Text(if (deleting) "Eliminando..." else "Eliminar", color = MaterialTheme.colorScheme.error) }
                },
                dismissButton = { TextButton(enabled = !deleting, onClick = { toDelete = null }) { Text("Cancelar") } }
            )
        }
    }
}

/* ------- UI helpers ------- */

@Composable
private fun UserRow(
    user: AppUser,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    ElevatedCard(shape = RoundedCornerShape(18.dp)) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    user.nombre.ifBlank { "(Sin nombre)" },
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    user.email,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF6F7A88),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    "Rol: ${user.rol}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(onClick = onEdit) {
                    Icon(Icons.Filled.Edit, contentDescription = "Editar")
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Filled.Delete, contentDescription = "Eliminar", tint = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@Composable
private fun AddUserDialog(
    title: String,
    initial: AppUser?,
    onDismiss: () -> Unit,
    onSave: (AppUser) -> Unit
) {
    var nombre by remember { mutableStateOf(initial?.nombre ?: "") }
    var email by remember { mutableStateOf(initial?.email ?: "") }
    var rol by remember { mutableStateOf(initial?.rol ?: "consulta") }

    val roles = listOf("admin", "almacenista", "supervisor", "consulta")
    var rolesOpen by remember { mutableStateOf(false) }

    val canSave = nombre.isNotBlank() && email.isNotBlank()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = nombre,
                    onValueChange = { nombre = it },
                    label = { Text("Nombre") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                ExposedDropdownMenuBox(
                    expanded = rolesOpen,
                    onExpandedChange = { rolesOpen = !rolesOpen }
                ) {
                    OutlinedTextField(
                        value = rol,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Rol") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = rolesOpen) },
                        modifier = Modifier
                            .menuAnchor()
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = rolesOpen,
                        onDismissRequest = { rolesOpen = false }
                    ) {
                        roles.forEach { r ->
                            DropdownMenuItem(
                                text = { Text(r.replaceFirstChar { it.titlecase() }) },
                                onClick = {
                                    rol = r
                                    rolesOpen = false
                                }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = canSave,
                onClick = {
                    val id = initial?.id ?: email.trim().lowercase()
                    onSave(
                        AppUser(
                            id = id,
                            nombre = nombre.trim(),
                            email = email.trim(),
                            rol = rol.trim()
                        )
                    )
                }
            ) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}
