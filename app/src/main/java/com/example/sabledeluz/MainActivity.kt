package com.example.sabledeluz

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.MediaPlayer
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.random.Random

// ==================================================
// ENUMS Y CLASES DE DATOS
// ==================================================

enum class AppScreen { ColorSelection, Saber }

enum class SaberColor(val colorName: String, val composeColor: Color) {
    GREEN("Verde", Color(0xFF00FF00)),
    BLUE("Azul", Color(0xFF0000FF)),
    RED("Rojo", Color(0xFFFF0000)),
    PURPLE("Morado", Color(0xFF830cc4))
}

// ==================================================
// SOUND MANAGER - Maneja los sonidos
// ==================================================

class SoundManager(private val context: Context) {
    private var mediaPlayer: MediaPlayer? = null

    private fun getSoundResourceId(soundName: String): Int {
        return context.resources.getIdentifier(soundName, "raw", context.packageName)
    }

    private fun safePlaySound(soundName: String) {
        try {
            val soundId = getSoundResourceId(soundName)
            if (soundId != 0) {
                mediaPlayer?.release()
                mediaPlayer = MediaPlayer.create(context, soundId)
                mediaPlayer?.setOnCompletionListener { it?.release() }
                mediaPlayer?.start()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun playSaberOn() = safePlaySound("saber_on")
    fun playSaberOff() = safePlaySound("saber_off")

    fun playSwingSound() {
        val swingSounds = listOf("saber_swing1", "saber_swing2", "saber_swing3")
        val randomSound = swingSounds.random()
        safePlaySound(randomSound)
    }

    fun release() {
        mediaPlayer?.release()
        mediaPlayer = null
    }
}

// ==================================================
// ACCELEROMETER MANAGER - Maneja el sensor de movimiento
// ==================================================

class AccelerometerManager(
    private val context: Context,
    private val onMovementDetected: () -> Unit
) : SensorEventListener {

    private var sensorManager: SensorManager? = null
    private var accelerometer: Sensor? = null
    private var lastUpdate: Long = 0
    private var lastX = 0f; private var lastY = 0f; private var lastZ = 0f
    private val shakeThreshold = 600f

    fun start() {
        sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        sensorManager?.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_NORMAL)
        lastUpdate = System.currentTimeMillis()
    }

    fun stop() {
        sensorManager?.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent?) {
        event?.let {
            val currentTime = System.currentTimeMillis()
            if ((currentTime - lastUpdate) > 100) {
                val x = event.values[0]; val y = event.values[1]; val z = event.values[2]
                val speed = Math.abs(x + y + z - lastX - lastY - lastZ) / (currentTime - lastUpdate) * 10000

                if (speed > shakeThreshold) {
                    onMovementDetected()
                }

                lastX = x; lastY = y; lastZ = z; lastUpdate = currentTime
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
}

// ==================================================
// PANTALLAS DE LA UI
// ==================================================

@Composable
fun ColorSelectionScreen(
    selectedColor: SaberColor,
    onColorSelected: (SaberColor) -> Unit,
    onNavigateToSaber: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly
    ) {
        Text(
            text = "ELIGE EL COLOR DE TU SABLE",
            color = Color.White,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )

        SelectedSaberPreview(selectedColor)

        Text(
            text = "TOCA UN COLOR",
            color = Color.White,
            fontSize = 16.sp,
            modifier = Modifier.padding(vertical = 16.dp)
        )

        ColorSelector(
            selectedColor = selectedColor,
            onColorSelected = onColorSelected
        )

        Button(
            onClick = onNavigateToSaber,
            modifier = Modifier.fillMaxWidth().height(60.dp),
            colors = ButtonDefaults.buttonColors(containerColor = selectedColor.composeColor),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text(
                text = "USAR ESTE SABLE",
                color = Color.Black,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun SelectedSaberPreview(selectedColor: SaberColor) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .width(20.dp)
                .height(150.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            selectedColor.composeColor,
                            selectedColor.composeColor.copy(alpha = 0.3f),
                            Color.Transparent
                        )
                    )
                )
                .clip(RoundedCornerShape(50))
        )
        Box(
            modifier = Modifier
                .width(30.dp)
                .height(80.dp)
                .background(Color.DarkGray)
        )
        Text(
            text = selectedColor.colorName,
            color = selectedColor.composeColor,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = 16.dp)
        )
    }
}

@Composable
fun ColorSelector(selectedColor: SaberColor, onColorSelected: (SaberColor) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        SaberColor.entries.forEach { color ->
            Box(
                modifier = Modifier
                    .size(60.dp)
                    .clip(CircleShape)
                    .background(color.composeColor)
                    .clickable { onColorSelected(color) }
            )
        }
    }
}

@Composable
fun SaberScreen(
    isSaberOn: Boolean,
    selectedColor: SaberColor,
    onBackToColorSelection: () -> Unit,
    onSaberToggle: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable { onSaberToggle() },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (!isSaberOn) {
            IconButton(
                onClick = onBackToColorSelection,
                modifier = Modifier.align(Alignment.Start).padding(16.dp)
            ) {
                Icon(
                    painter = painterResource(id = android.R.drawable.ic_menu_revert),
                    contentDescription = "Volver",
                    tint = Color.White,
                    modifier = Modifier.size(32.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        Box(modifier = Modifier.width(35.dp).height(100.dp).background(Color.DarkGray))

        if (isSaberOn) {
            Box(
                modifier = Modifier
                    .width(25.dp)
                    .height(300.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                selectedColor.composeColor,
                                selectedColor.composeColor.copy(alpha = 0.5f),
                                Color.Transparent
                            )
                        )
                    )
            )
        } else {
            Spacer(modifier = Modifier.height(300.dp))
        }

        Spacer(modifier = Modifier.height(32.dp))

        Text(
            text = if (isSaberOn) "SABLE ACTIVADO" else "TOCA PARA ENCENDER",
            color = if (isSaberOn) selectedColor.composeColor else Color.Gray,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold
        )

        if (isSaberOn) {
            Text(
                text = "Mueve el celular para atacar",
                color = Color.White,
                fontSize = 14.sp,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }
}

// ==================================================
// ACTIVIDAD PRINCIPAL
// ==================================================

class MainActivity : ComponentActivity() {

    private lateinit var soundManager: SoundManager
    private lateinit var accelerometerManager: AccelerometerManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        soundManager = SoundManager(this)

        setContent {
            // Estados locales para la UI
            val currentScreen = remember { mutableStateOf(AppScreen.ColorSelection) }
            val isSaberOn = remember { mutableStateOf(false) }
            val selectedColor = remember { mutableStateOf(SaberColor.GREEN) }

            accelerometerManager = AccelerometerManager(
                context = this,
                onMovementDetected = {
                    soundManager.playSwingSound()
                }
            )

            val onSaberToggle = {
                isSaberOn.value = !isSaberOn.value
                if (isSaberOn.value) {
                    soundManager.playSaberOn()
                    accelerometerManager.start()
                } else {
                    soundManager.playSaberOff()
                    accelerometerManager.stop()
                }
            }

            AppTheme {
                when (currentScreen.value) {
                    AppScreen.ColorSelection -> {
                        ColorSelectionScreen(
                            selectedColor = selectedColor.value,
                            onColorSelected = { newColor ->
                                selectedColor.value = newColor
                            },
                            onNavigateToSaber = {
                                currentScreen.value = AppScreen.Saber
                            }
                        )
                    }
                    AppScreen.Saber -> {
                        SaberScreen(
                            isSaberOn = isSaberOn.value,
                            selectedColor = selectedColor.value,
                            onBackToColorSelection = {
                                currentScreen.value = AppScreen.ColorSelection
                                isSaberOn.value = false
                                accelerometerManager.stop()
                            },
                            onSaberToggle = onSaberToggle
                        )
                    }
                }
            }
        }
    }

    override fun onPause() {
        super.onPause()
        accelerometerManager.stop()
    }

    override fun onDestroy() {
        super.onDestroy()
        accelerometerManager.stop()
        soundManager.release()
    }
}

// ==================================================
// APP PRINCIPAL
// ==================================================

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    content()
}