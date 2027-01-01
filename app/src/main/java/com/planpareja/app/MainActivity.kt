package com.planpareja.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.planpareja.app.ui.PlanParejaViewModel
import com.planpareja.app.ui.navigation.PlanParejaAppRoot
import com.planpareja.app.ui.theme.PlanParejaTheme
import com.planpareja.app.ui.widget.DibujosGlanceWidget
import org.koin.androidx.compose.koinViewModel

class MainActivity : ComponentActivity() {

    private var abrirLienzoDesdeIntent by mutableStateOf(false)

    private val solicitarPermisoNotificaciones = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* Si el usuario lo otorga, FCM ya puede mostrar notificaciones push */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        solicitarPermisoNotificacionesSiFalta()
        procesarIntentWidget(intent)

        setContent {
            PlanParejaTheme {
                val vm: PlanParejaViewModel = koinViewModel()
                val lifecycleOwner = LocalLifecycleOwner.current
                DisposableEffect(lifecycleOwner, vm) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_RESUME) {
                            vm.refrescarDibujosEnPrimerPlano()
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
                }
                PlanParejaAppRoot(
                    vm = vm,
                    abrirLienzoSolicitado = abrirLienzoDesdeIntent,
                    onConsumirAbrirLienzo = { abrirLienzoDesdeIntent = false }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        procesarIntentWidget(intent)
    }

    private fun procesarIntentWidget(intent: Intent?) {
        if (intent?.getBooleanExtra(DibujosGlanceWidget.EXTRA_ABRIR_LIENZO, false) == true) {
            abrirLienzoDesdeIntent = true
            intent.removeExtra(DibujosGlanceWidget.EXTRA_ABRIR_LIENZO)
        }
    }

    private fun solicitarPermisoNotificacionesSiFalta() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val yaOtorgado = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!yaOtorgado) {
                solicitarPermisoNotificaciones.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}
