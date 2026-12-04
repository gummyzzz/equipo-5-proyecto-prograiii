package com.example.equipo5cuidados.ui.agenda

import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.equipo5cuidados.model.EventoAgenda
import kotlinx.coroutines.launch
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
internal fun LecturaRecordatorios(eventos: List<EventoAgenda>, avisos: SnackbarHostState) {
    val contexto = LocalContext.current.applicationContext
    val ciclo = LocalLifecycleOwner.current.lifecycle
    val scope = rememberCoroutineScope()
    var motor by remember { mutableStateOf<TextToSpeech?>(null) }
    var disponible by remember { mutableStateOf(false) }

    DisposableEffect(contexto, ciclo) {
        val principal = Handler(Looper.getMainLooper())
        var liberado = false
        val lector = TextToSpeech(contexto) { resultado ->
            principal.post {
                if (!liberado && resultado == TextToSpeech.SUCCESS) {
                    disponible = (motor?.setLanguage(Locale.forLanguageTag("es-BO"))
                        ?: TextToSpeech.LANG_NOT_SUPPORTED) >= TextToSpeech.LANG_AVAILABLE
                }
            }
        }
        motor = lector
        val observador = LifecycleEventObserver { _, evento ->
            if (evento == Lifecycle.Event.ON_STOP) lector.stop()
        }
        ciclo.addObserver(observador)
        onDispose {
            liberado = true
            ciclo.removeObserver(observador)
            lector.stop()
            lector.shutdown()
            motor = null
            disponible = false
        }
    }

    val pendientes = eventos.filter { it.registro == null }
    TextButton(
        enabled = pendientes.isNotEmpty(),
        modifier = Modifier.heightIn(min = 48.dp)
            .semantics { contentDescription = "Leer recordatorios pendientes" },
        onClick = {
            val lector = motor
            if (!disponible || lector == null) {
                scope.launch { avisos.showSnackbar("La voz en español aún no está disponible.") }
            } else {
                val formato = DateTimeFormatter.ofPattern("HH:mm")
                lector.stop()
                for (evento in pendientes) {
                    val frase = "A las ${evento.horaVigente().format(formato)}. ${evento.habito.titulo}"
                    val resultado = lector.speak(frase.take(TextToSpeech.getMaxSpeechInputLength()),
                        TextToSpeech.QUEUE_ADD, null, evento.clave)
                    if (resultado == TextToSpeech.ERROR) {
                        scope.launch { avisos.showSnackbar("No se pudo leer el recordatorio.") }
                        break
                    }
                }
            }
        }
    ) { Text("Leer") }
}
