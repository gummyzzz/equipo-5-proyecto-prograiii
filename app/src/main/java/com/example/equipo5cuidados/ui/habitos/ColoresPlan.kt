package com.example.equipo5cuidados.ui.habitos

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.example.equipo5cuidados.model.TipoHabito
import com.example.equipo5cuidados.ui.theme.AzulCuidado
import com.example.equipo5cuidados.ui.theme.AzulCuidadoClaro
import com.example.equipo5cuidados.ui.theme.AzulCuidadoOscuro
import com.example.equipo5cuidados.ui.theme.TextoPrincipal
import com.example.equipo5cuidados.ui.theme.TextoSecundario

/*
 * Paleta propia de la pantalla Plan (área 2). No cambia el tema del equipo (ui/theme):
 * solo define colores para las tarjetas de esta pantalla, con una versión para tema claro
 * y otra para tema oscuro. En cada par fondo/texto el contraste es de al menos 4,5:1.
 *
 * - Tema claro: fondos pastel con texto oscuro y círculos de color fuerte con ícono blanco.
 * - Tema oscuro: fondos oscuros teñidos con texto claro y círculos de color suave con ícono oscuro.
 */

/**
 * Colores de una tarjeta de color.
 *
 * @property fondo color de fondo de la tarjeta.
 * @property texto color del texto principal sobre [fondo].
 * @property textoSecundario color del texto de apoyo sobre [fondo].
 * @property acento color del círculo del ícono.
 * @property icono color del ícono dentro del círculo [acento].
 */
data class ColoresTarjeta(
    val fondo: Color,
    val texto: Color,
    val textoSecundario: Color,
    val acento: Color,
    val icono: Color
)

// Verdes (rutina)
private val VerdeFondoClaro = Color(0xFFDDF2D6)
private val VerdeAcentoClaro = Color(0xFF2E7D32)
private val VerdeFondoOscuro = Color(0xFF1C3A22)
private val VerdeAcentoOscuro = Color(0xFF8FD694)

// Naranjas (seguimiento y recomendaciones)
private val NaranjaFondoClaro = Color(0xFFFFE3C7)
private val NaranjaAcentoClaro = Color(0xFFB54E0A)
private val NaranjaFondoOscuro = Color(0xFF47290F)
private val NaranjaAcentoOscuro = Color(0xFFFFB870)

// Azules (medición), tema oscuro
private val AzulFondoOscuro = Color(0xFF16324A)
private val AzulAcentoOscuro = Color(0xFF9CCBE8)

// Textos fijos
private val TextoClaro = Color(0xFFF3F6F8)
private val TextoClaroSecundario = Color(0xFFD5DDE2)
private val IconoOscuro = Color(0xFF10202B)

/** true si el tema actual es oscuro (se mira el fondo, así funciona con cualquier esquema). */
@Composable
@ReadOnlyComposable
fun esTemaOscuro(): Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f

/** Colores de la tarjeta de un hábito según su [tipo] y el tema actual. */
@Composable
@ReadOnlyComposable
fun coloresTipo(tipo: TipoHabito): ColoresTarjeta {
    val oscuro = esTemaOscuro()
    return when (tipo) {
        TipoHabito.RUTINA -> if (oscuro) {
            ColoresTarjeta(VerdeFondoOscuro, TextoClaro, TextoClaroSecundario, VerdeAcentoOscuro, IconoOscuro)
        } else {
            ColoresTarjeta(VerdeFondoClaro, TextoPrincipal, TextoSecundario, VerdeAcentoClaro, Color.White)
        }
        TipoHabito.MEDICION -> if (oscuro) {
            ColoresTarjeta(AzulFondoOscuro, TextoClaro, TextoClaroSecundario, AzulAcentoOscuro, IconoOscuro)
        } else {
            ColoresTarjeta(AzulCuidadoClaro, TextoPrincipal, TextoSecundario, AzulCuidado, Color.White)
        }
        TipoHabito.SEGUIMIENTO -> coloresNaranja()
        // Los medicamentos tienen su propia pestaña; aquí usan los colores neutros del tema.
        TipoHabito.MEDICAMENTO -> coloresNeutros()
    }
}

/** Colores naranjas (seguimiento y "Recomendación del día") según el tema actual. */
@Composable
@ReadOnlyComposable
fun coloresNaranja(): ColoresTarjeta = if (esTemaOscuro()) {
    ColoresTarjeta(NaranjaFondoOscuro, TextoClaro, TextoClaroSecundario, NaranjaAcentoOscuro, IconoOscuro)
} else {
    ColoresTarjeta(NaranjaFondoClaro, TextoPrincipal, TextoSecundario, NaranjaAcentoClaro, Color.White)
}

/** Colores neutros del tema (para hábitos desactivados y tarjetas sin tipo). */
@Composable
@ReadOnlyComposable
fun coloresNeutros(): ColoresTarjeta {
    val esquema = MaterialTheme.colorScheme
    return ColoresTarjeta(
        fondo = esquema.surfaceVariant,
        texto = esquema.onSurface,
        textoSecundario = esquema.onSurfaceVariant,
        acento = esquema.outline,
        icono = esquema.surface
    )
}

/**
 * Colores del degradado del encabezado (siempre con texto blanco).
 * En tema oscuro va de un azul profundo a AzulCuidado, para no encandilar.
 */
@Composable
@ReadOnlyComposable
fun degradadoEncabezado(): List<Color> = if (esTemaOscuro()) {
    listOf(AzulCuidadoOscuro, AzulCuidado)
} else {
    listOf(AzulCuidado, Color(0xFF1F5878))
}
