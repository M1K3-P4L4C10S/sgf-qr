package com.example.app_gestionlotefarmaceutico.ui.nav

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.example.app_gestionlotefarmaceutico.ui.home.HomeScreen
import com.example.app_gestionlotefarmaceutico.ui.scan.GenerateQrScreen
import com.example.app_gestionlotefarmaceutico.ui.scan.QrScannerScreen
import com.example.app_gestionlotefarmaceutico.ui.consulta.ConsultaInventarioScreen
import com.example.app_gestionlotefarmaceutico.ui.operator.MovimientosScreen
import com.example.app_gestionlotefarmaceutico.ui.admin.UsersScreen
import com.example.app_gestionlotefarmaceutico.ui.login.LoginScreen

@Composable
fun Nav(navController: NavHostController) {
    NavHost(
        navController = navController,
        startDestination = Routes.LOGIN // 👈 Inicia en LOGIN
    ) {
        composable(Routes.HOME) { HomeScreen(navController) }
        composable(Routes.SCAN) { QrScannerScreen { /* onQrDetected */ } }
        composable(Routes.CONSULTA) { ConsultaInventarioScreen() }
        composable(Routes.GENERATE_QR) { GenerateQrScreen(navController) }
        composable(Routes.MOVS) { MovimientosScreen() }
        composable(Routes.USERS) { UsersScreen() }

        composable(Routes.LOGIN) {
            LoginScreen(
                onLoginSuccess = {
                    navController.navigate(Routes.HOME) {
                        popUpTo(Routes.LOGIN) { inclusive = true }
                    }
                }
            )
        }
    }
}
