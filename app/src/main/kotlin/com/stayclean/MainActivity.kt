package com.stayclean

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.rememberDrawerState as rememberM3DrawerState
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Alignment
import androidx.compose.ui.tooling.preview.Preview
import com.stayclean.app.ui.theme.StayCleanTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.PasswordVisualTransformation
import com.stayclean.shared.di.ServiceLocator
import com.stayclean.domain.model.User

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Inicializar ServiceLocator con contexto de aplicación para persistencia
        com.stayclean.shared.di.ServiceLocator.init(applicationContext)

        // Manejador global para capturar excepciones no controladas y escribirlas en logcat
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            Log.e("StayClean", "Uncaught exception on thread ${thread.name}", throwable)
        }

        enableEdgeToEdge()
        try {
            setContent {
                StayCleanTheme {
                    AppRoot()
                }
            }
        } catch (e: Throwable) {
            // Registro adicional por si algo falla sin llegar al manejador global
            Log.e("StayClean", "Error al inicializar UI", e)
            throw e
        }
    }
}

private enum class Screen { Inicio, Panel, Acciones, Puntos, Reportes, Perfil }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppRoot() {
    val drawerState = rememberM3DrawerState(DrawerValue.Closed)
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val currentScreen = remember { mutableStateOf(Screen.Inicio) }

    // Estado de autenticación local (temporal, en memoria)
    val loggedIn = remember { mutableStateOf(false) }
    // Estado para mostrar pantalla de registro (empresa)
    val showRegister = remember { mutableStateOf(false) }

    // Si no está autenticado, mostrar Login o Register en pantalla completa sin TopAppBar ni Drawer
    if (!loggedIn.value) {
        if (showRegister.value) {
            RegisterCompanyScreen(
                snackbarHostState = snackbarHostState,
                onRegisterComplete = {
                    // cerrar registro y mostrar login
                    showRegister.value = false
                    loggedIn.value = false
                    currentScreen.value = Screen.Inicio
                },
                onCancel = {
                    // cancelar registro y volver a login
                    showRegister.value = false
                }
            )
        } else {
            LoginScreen(
                snackbarHostState = snackbarHostState,
                onLoginSuccess = {
                    // Al autenticar, navegar a Inicio
                    loggedIn.value = true
                    currentScreen.value = Screen.Inicio
                },
                onOpenRegister = { showRegister.value = true }
            )
        }
        return
    }

    // Si llegó hasta aquí, el usuario está autenticado: mostramos drawer y topbar normalmente
    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            // Usar ModalDrawerSheet que provee el fondo y estilo del drawer en Material3
            ModalDrawerSheet {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(text = "Menú", modifier = Modifier.padding(vertical = 8.dp))
                    HorizontalDivider()
                    NavigationItem("Inicio", Screen.Inicio, currentScreen, drawerState, scope)
                    NavigationItem("Panel", Screen.Panel, currentScreen, drawerState, scope)
                    NavigationItem("Acciones", Screen.Acciones, currentScreen, drawerState, scope)
                    NavigationItem("Puntos", Screen.Puntos, currentScreen, drawerState, scope)
                    NavigationItem("Reportes", Screen.Reportes, currentScreen, drawerState, scope)
                    NavigationItem("Perfil", Screen.Perfil, currentScreen, drawerState, scope)
                    HorizontalDivider()
                    // Opción de logout: cierra sesión y muestra pantalla de login
                    TextButton(onClick = {
                        // marcar como no autenticado y regresar a Inicio
                        loggedIn.value = false
                        currentScreen.value = Screen.Inicio
                        scope.launch { drawerState.close() }
                    }) {
                        Text(text = "Cerrar sesión", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    ) {
        // TopAppBar: no transparente. Si el drawer está abierto, poner blanco.
        val topBarColor = if (drawerState.isOpen) Color.White else MaterialTheme.colorScheme.surface
        val topBarContentColor = if (drawerState.isOpen) Color.Black else MaterialTheme.colorScheme.onSurface

        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(text = currentScreen.value.name, color = topBarContentColor) },
                    navigationIcon = {
                        Icon(
                            imageVector = Icons.Default.Menu,
                            contentDescription = "Abrir menú",
                            tint = topBarContentColor,
                            modifier = Modifier
                                .clickable {
                                    scope.launch { drawerState.open() }
                                }
                                .padding(12.dp)
                        )
                    },
                    // usar colors compatibles disponibles en esta versión de material3
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = topBarColor)
                )
            },
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
        ) { innerPadding ->
            when (currentScreen.value) {
                Screen.Inicio -> InicioScreen(Modifier.padding(innerPadding))
                Screen.Panel -> PanelScreen(Modifier.padding(innerPadding))
                Screen.Acciones -> AccionesScreen(Modifier.padding(innerPadding))
                Screen.Puntos -> PuntosScreen(Modifier.padding(innerPadding))
                Screen.Reportes -> ReportesScreen(
                    modifier = Modifier.padding(innerPadding),
                    snackbarHostState = snackbarHostState
                )
                Screen.Perfil -> PerfilScreen(Modifier.padding(innerPadding))
            }
        }
    }
}

@Composable
private fun NavigationItem(
    label: String,
    screen: Screen,
    currentScreen: androidx.compose.runtime.MutableState<Screen>,
    drawerState: androidx.compose.material3.DrawerState,
    scope: CoroutineScope
) {
    NavigationDrawerItem(
        label = { Text(label) },
        selected = currentScreen.value == screen,
        onClick = {
            currentScreen.value = screen
            scope.launch { drawerState.close() }
        },
        modifier = Modifier.fillMaxWidth(),
        colors = NavigationDrawerItemDefaults.colors(
            selectedContainerColor = MaterialTheme.colorScheme.primary,
            selectedTextColor = MaterialTheme.colorScheme.onPrimary
        )
    )
}

@Composable
fun AppButton(onClick: () -> Unit, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Button(
        onClick = onClick,
        modifier = modifier,
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
    ) {
        // For accessibility let the content decide text color or fallback to onPrimary
        content()
    }
}

// Nueva pantalla de Login
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginScreen(
    snackbarHostState: SnackbarHostState,
    onLoginSuccess: () -> Unit,
    onOpenRegister: () -> Unit
) {
    val email = remember { mutableStateOf("") }
    val password = remember { mutableStateOf("") }
    val loading = remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(text = "Iniciar Sesión", style = MaterialTheme.typography.titleLarge)
        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = email.value,
            onValueChange = { email.value = it },
            label = { Text(text = "Correo electrónico") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(12.dp))
        OutlinedTextField(
            value = password.value,
            onValueChange = { password.value = it },
            label = { Text(text = "Contraseña") },
            visualTransformation = PasswordVisualTransformation(),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(8.dp))
        TextButton(onClick = { /* recuperar contraseña */ }) { Text(text = "¿Olvidaste tu contraseña?") }

        Spacer(modifier = Modifier.height(12.dp))
        Button(
            onClick = {
                if (email.value.isBlank() || password.value.isBlank()) return@Button
                scope.launch {
                    loading.value = true
                    try {
                        val existing = ServiceLocator.getUserUseCase.invoke(email.value)
                        if (existing == null) {
                            snackbarHostState.showSnackbar("Usuario no registrado")
                        } else if (existing.password != password.value) {
                            snackbarHostState.showSnackbar("Credenciales incorrectas")
                        } else {
                            onLoginSuccess()
                        }
                    } catch (t: Throwable) {
                        Log.e("Login", "Error al autenticar", t)
                    } finally {
                        loading.value = false
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32))
        ) {
            Text(text = "Iniciar sesión", color = Color.White)
        }

        Spacer(modifier = Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = { /* persona natural */ }) { Text(text = "Persona natural") }
            OutlinedButton(onClick = { onOpenRegister() }) { Text(text = "Empresa") }
        }

        Spacer(modifier = Modifier.height(16.dp))
        TextButton(onClick = { /* registrarse */ }) { Text(text = "¿No tienes cuenta? Regístrate") }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegisterCompanyScreen(snackbarHostState: SnackbarHostState, onRegisterComplete: () -> Unit, onCancel: () -> Unit) {
    val companyName = remember { mutableStateOf("") }
    val companyEmail = remember { mutableStateOf("") }
    val password = remember { mutableStateOf("") }
    val confirm = remember { mutableStateOf("") }
    val showDialog = remember { mutableStateOf(false) }
    val loading = remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Column(modifier = Modifier.fillMaxSize().padding(24.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { onCancel() }) {
                Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Volver")
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = "Regístrate", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(start = 8.dp))
        }
        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(value = companyName.value, onValueChange = { companyName.value = it }, label = { Text("Nombre de empresa") }, modifier = Modifier.fillMaxWidth())
        Spacer(modifier = Modifier.height(12.dp))
        OutlinedTextField(value = companyEmail.value, onValueChange = { companyEmail.value = it }, label = { Text("Correo de la empresa") }, modifier = Modifier.fillMaxWidth())
        Spacer(modifier = Modifier.height(12.dp))
        OutlinedTextField(value = password.value, onValueChange = { password.value = it }, label = { Text("Contraseña") }, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
        Spacer(modifier = Modifier.height(12.dp))
        OutlinedTextField(value = confirm.value, onValueChange = { confirm.value = it }, label = { Text("Confirmar contraseña") }, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())

        Spacer(modifier = Modifier.height(16.dp))
        Button(onClick = {
            if (companyName.value.isBlank() || companyEmail.value.isBlank() || password.value.isBlank() || confirm.value.isBlank()) {
                scope.launch { snackbarHostState.showSnackbar("Complete todos los campos") }
                return@Button
            }
            if (password.value != confirm.value) {
                scope.launch { snackbarHostState.showSnackbar("Las contraseñas no coinciden") }
                return@Button
            }
            scope.launch {
                loading.value = true
                try {
                    val existing = ServiceLocator.getUserUseCase.invoke(companyEmail.value)
                    if (existing != null) {
                        snackbarHostState.showSnackbar("Correo ya registrado")
                    } else {
                        val newUser = User(id = companyEmail.value, name = companyName.value, email = companyEmail.value, password = password.value)
                        ServiceLocator.userRepository.save(newUser)
                        showDialog.value = true
                    }
                } catch (t: Throwable) {
                    Log.e("Register", "Error al registrar", t)
                    snackbarHostState.showSnackbar("Error al registrar")
                } finally {
                    loading.value = false
                }
            }
        }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32))) {
            Text(text = "Registrarse", color = Color.White)
        }

        if (showDialog.value) {
            AlertDialog(onDismissRequest = { /* no-op */ }, title = { Text(text = "Registro") }, text = { Text(text = "Su registro se ha realizado satisfactoriamente") }, confirmButton = {
                Button(onClick = {
                    showDialog.value = false
                    onRegisterComplete()
                }) { Text("OK") }
            })
        }
    }
}

@Composable
fun InicioScreen(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.Top
    ) {
        Text(text = "Inicio - Resumen rápido")
        Spacer(modifier = Modifier.padding(8.dp))
        // KPI cards
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Card(modifier = Modifier.weight(1f).padding(end = 8.dp), shape = RoundedCornerShape(8.dp)) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(text = "StayPoints")
                    Text(text = "1,250")
                }
            }
            Card(modifier = Modifier.weight(1f), shape = RoundedCornerShape(8.dp)) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(text = "Kg reciclados")
                    Text(text = "35 kg")
                }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(text = "Puntos cercanos")
        LazyColumn(modifier = Modifier.fillMaxWidth()) {
            items(listOf("Ecopunto Central", "Reciclaje Norte", "Punto Este")) { p ->
                Card(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp), shape = RoundedCornerShape(6.dp)) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = p)
                            Text(text = "A 2.1 km")
                        }
                        AppButton(onClick = { /* abrir mapa */ }) { Text(text = "Ver", color = MaterialTheme.colorScheme.onPrimary) }
                    }
                }
            }
        }
    }
}

@Suppress("unused")
@Composable
fun PlaceholderScreen(name: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(text = "$name - pantalla en desarrollo")
    }
}

@Composable
fun PanelScreen(modifier: Modifier = Modifier) {
    // Mock KPI and simple bar chart
    val sampleZones = listOf("Centro" to 120, "Norte" to 80, "Sur" to 50, "Este" to 30)

    Column(modifier = modifier.fillMaxSize().padding(16.dp)) {
        Text(text = "Panel ambiental")
        Spacer(modifier = Modifier.height(8.dp))
        // KPIs row
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Card(modifier = Modifier.weight(1f).padding(end = 8.dp), shape = RoundedCornerShape(8.dp)) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(text = "Kg mes")
                    Text(text = "280 kg")
                }
            }
            Card(modifier = Modifier.weight(1f), shape = RoundedCornerShape(8.dp)) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(text = "Alertas activas")
                    Text(text = "2")
                }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(text = "Residuos por zona")
        Spacer(modifier = Modifier.height(8.dp))
        // Simple bars
        LazyColumn {
            items(sampleZones) { (zone, value) ->
                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(text = zone, modifier = Modifier.weight(0.3f))
                    Box(modifier = Modifier.weight(0.7f)) {
                        // bar background
                        Card(shape = RoundedCornerShape(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth().padding(6.dp)) {
                                val widthPercent = (value / 200f).coerceAtMost(1f)
                                Box(modifier = Modifier.fillMaxWidth(widthPercent)) {
                                    Text(text = "${value}kg")
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Text(text = "Mis zonas")
        MisZonasScreen()
    }
}

@Composable
fun MisZonasScreen() {
    val zonas = remember { mutableStateListOf("Centro", "Norte") }
    val showAdd = remember { mutableStateOf(false) }
    val newZone = remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxWidth()) {
        AppButton(onClick = { showAdd.value = true }) { Text(text = "Añadir zona", color = MaterialTheme.colorScheme.onPrimary) }
        Spacer(modifier = Modifier.height(8.dp))
        LazyColumn {
            items(zonas) { z ->
                Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), shape = RoundedCornerShape(6.dp)) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = z)
                            Text(text = "Sensores: 2")
                        }
                        AppButton(onClick = { /* ver sensores */ }) { Text(text = "Ver", color = MaterialTheme.colorScheme.onPrimary) }
                        Spacer(modifier = Modifier.padding(6.dp))
                        AppButton(onClick = { zonas.remove(z) }) { Text(text = "Borrar", color = MaterialTheme.colorScheme.onPrimary) }
                    }
                }
            }
        }

        if (showAdd.value) {
            AlertDialog(
                onDismissRequest = { showAdd.value = false },
                title = { Text(text = "Añadir zona") },
                text = {
                    Column {
                        Text(text = "Ingresa el nombre de la zona:")
                        Spacer(modifier = Modifier.height(8.dp))
                        androidx.compose.material3.TextField(value = newZone.value, onValueChange = { newZone.value = it })
                    }
                },
                confirmButton = {
                    AppButton(onClick = {
                        if (newZone.value.isNotBlank()) {
                            zonas.add(newZone.value.trim())
                            newZone.value = ""
                        }
                        showAdd.value = false
                    }) { Text(text = "Agregar", color = MaterialTheme.colorScheme.onPrimary) }
                },
                dismissButton = {
                    AppButton(onClick = { showAdd.value = false }) { Text(text = "Cancelar", color = MaterialTheme.colorScheme.onPrimary) }
                }
            )
        }
    }
}

@Composable
fun AccionesScreen(modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxSize().padding(16.dp)) {
        Text(text = "Acciones sostenibles")
        Spacer(modifier = Modifier.height(8.dp))
        LazyColumn {
            items(listOf("Compostaje doméstico", "Reducir uso de plástico", "Segregar en origen")) { a ->
                Card(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp), shape = RoundedCornerShape(6.dp)) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) { Text(text = a); Text(text = "Tip breve...") }
                        AppButton(onClick = { /* marcar completada */ }) { Text(text = "Ver", color = MaterialTheme.colorScheme.onPrimary) }
                    }
                }
            }
        }
    }
}

@Composable
fun PuntosScreen(modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxSize().padding(16.dp)) {
        Text(text = "Puntos de acopio")
        Spacer(modifier = Modifier.height(8.dp))
        LazyColumn {
            items(listOf("Ecopunto Central", "Reciclaje Norte", "Punto Este")) { p ->
                Card(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp), shape = RoundedCornerShape(6.dp)) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) { Text(text = p); Text(text = "Tipo: Plástico") }
                        AppButton(onClick = { /* ver ruta */ }) { Text(text = "Ruta", color = MaterialTheme.colorScheme.onPrimary) }
                    }
                }
            }
        }
    }
}

@Composable
fun PerfilScreen(modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxSize().padding(16.dp)) {
        Text(text = "Perfil de la empresa")
        Spacer(modifier = Modifier.height(8.dp))
        Card(modifier = Modifier.fillMaxWidth().padding(6.dp), shape = RoundedCornerShape(8.dp)) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(text = "Nombre: Empresa S.A.")
                Text(text = "RUT: 12345678-9")
                Text(text = "Contacto: contacto@empresa.com")
            }
        }
    }
}

data class Recojo(
    val zona: String,
    val tipo: String,
    val kg: Int,
    val fecha: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportesScreen(modifier: Modifier = Modifier, snackbarHostState: SnackbarHostState) {
    // Datos de ejemplo
    val sample = listOf(
        Recojo("Centro", "Plástico", 120, "2024-01-15"),
        Recojo("Norte", "Papel", 80, "2024-02-20"),
        Recojo("Sur", "Vidrio", 50, "2024-03-10"),
        Recojo("Este", "Metal", 30, "2024-04-05")
    )

    val showDialog = remember { mutableStateOf(false) }
    val exporting = remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Column(modifier = modifier.fillMaxSize().padding(16.dp)) {
        Text(text = "Reportes", style = MaterialTheme.typography.titleLarge)
        Spacer(modifier = Modifier.height(8.dp))
        Text(text = "Consulta información clave y exporta tus reportes para auditorías, normativas y toma de decisiones")
        Spacer(modifier = Modifier.height(12.dp))

        // Botones de exportación - estilo como en el mock
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { showDialog.value = true },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Text(text = "Exportar PDF", color = MaterialTheme.colorScheme.onPrimary)
            }

            Button(
                onClick = { showDialog.value = true },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Text(text = "Exportar Excel", color = MaterialTheme.colorScheme.onSurface)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(text = "Historial de Recojos", modifier = Modifier.padding(vertical = 8.dp))
        HorizontalDivider()

        // Encabezado de tabla
        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
            Text(text = "Zona", modifier = Modifier.weight(0.25f))
            Text(text = "Tipo de residuos", modifier = Modifier.weight(0.25f))
            Text(text = "Kg recolectado", modifier = Modifier.weight(0.2f))
            Text(text = "Última recolección", modifier = Modifier.weight(0.3f))
        }
        HorizontalDivider()

        LazyColumn(modifier = Modifier.fillMaxWidth()) {
            items(sample) { item ->
                Card(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp), shape = RoundedCornerShape(6.dp)) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(text = item.zona, modifier = Modifier.weight(0.25f))
                        Text(text = item.tipo, modifier = Modifier.weight(0.25f))
                        Text(text = "${item.kg} kg", modifier = Modifier.weight(0.2f))
                        Text(text = item.fecha, modifier = Modifier.weight(0.3f))
                    }
                }
            }
        }
    }

    if (showDialog.value) {
        AlertDialog(
            onDismissRequest = { showDialog.value = false },
            title = { Text(text = "¿Quiere exportar el siguiente documento?") },
            text = { Text(text = "Selecciona Exportar para iniciar la generación del documento.") },
            confirmButton = {
                AppButton(onClick = {
                    showDialog.value = false
                    exporting.value = true
                    scope.launch {
                        snackbarHostState.showSnackbar("Exportando...")
                        delay(1500)
                        val success = kotlin.random.Random.nextBoolean()
                        exporting.value = false
                        if (success) {
                            snackbarHostState.showSnackbar("Exportación finalizada")
                        } else {
                            snackbarHostState.showSnackbar("No se pudo exportar el documento")
                        }
                    }
                }) { Text(text = "Exportar", color = MaterialTheme.colorScheme.onPrimary) }
            },
            dismissButton = {
                AppButton(onClick = { showDialog.value = false }) { Text(text = "Cancelar", color = MaterialTheme.colorScheme.onPrimary) }
            }
        )
    }
}

@Preview(showBackground = true)
@Composable
fun ReportesPreview() {
    StayCleanTheme {
        ReportesScreen(snackbarHostState = remember { SnackbarHostState() })
    }
}

@Preview(showBackground = true)
@Composable
fun AppRootPreview() {
    StayCleanTheme {
        AppRoot()
    }
}
