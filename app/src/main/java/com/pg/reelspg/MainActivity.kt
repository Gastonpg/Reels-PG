package com.pg.reelspg

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Reels PG — interfaz Android TV basada en el diseño HTML final.
 * El reproductor Media3 queda integrado en la tarjeta vertical central.
 */
class MainActivity : AppCompatActivity() {
    private var exoPlayer: ExoPlayer? = null
    private lateinit var playerView: PlayerView
    private lateinit var reelFrame: FrameLayout
    private lateinit var reelCaption: TextView
    private lateinit var reelAuthor: TextView
    private lateinit var clockView: TextView
    private lateinit var toastView: TextView
    private lateinit var navButtons: List<TextView>
    private lateinit var actionButtons: List<TextView>
    private var focusZone = 1 // 0 navegación, 1 reproductor, 2 acciones
    private var focusIndex = 0
    private var reelIndex = 0
    private var liked = true
    private var autoAdvance = false
    private var playing = true

    private val reels = listOf(
        Reel("@Chef_Gaston_ARG", "¡Probando la receta de hoy!  #ReelsPG #Cocina"),
        Reel("@PG_Cocina_TV", "Vuelta rápida en sartén bien caliente  #ReelsPG #Cocina"),
        Reel("@Chef_Gaston_ARG", "Dorado parejo sin que se pegue  #ReelsPG #Cocina")
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.systemUiVisibility =
            View.SYSTEM_UI_FLAG_FULLSCREEN or
            View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
            View.SYSTEM_UI_FLAG_LAYOUT_STABLE
        window.statusBarColor = Color.BLACK
        window.navigationBarColor = Color.BLACK
        buildInterface()
        exoPlayer = ExoPlayer.Builder(this).build().also { player ->
            playerView.player = player
        }
        renderReel()
        updateFocus()
    }

    private fun buildInterface() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.BLACK)
            setPadding(dp(22), dp(10), dp(22), dp(8))
            isFocusable = true
            isFocusableInTouchMode = true
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(4), dp(4), dp(8), dp(8))
        }
        val brand = TextView(this).apply {
            text = "ℙG"
            textSize = 27f
            setTextColor(RED_BRIGHT)
            typeface = Typeface.create("sans-serif-black", Typeface.BOLD)
        }
        header.addView(brand, LinearLayout.LayoutParams(dp(54), dp(44)))
        header.addView(TextView(this).apply {
            text = "Reels PG"
            textSize = 24f
            setTextColor(Color.WHITE)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        }, LinearLayout.LayoutParams(0, dp(44), 1f))
        clockView = TextView(this).apply {
            textSize = 13f
            setTextColor(MUTED)
            gravity = Gravity.CENTER_VERTICAL
        }
        header.addView(clockView)
        root.addView(header, LinearLayout.LayoutParams(-1, dp(58)))

        val body = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val navColumn = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(0, 0, dp(8), 0)
        }
        val navLabels = listOf("⌂\nInicio", "◎\nExplorar", "⌕\nBuscar")
        navButtons = navLabels.mapIndexed { index, label ->
            makeNavButton(label).also { button ->
                button.setOnClickListener {
                    focusZone = 0; focusIndex = index; updateFocus()
                    toast(listOf("Inicio", "Explorar", "Buscar")[index])
                }
                navColumn.addView(button, LinearLayout.LayoutParams(-1, dp(76)))
            }
        }
        body.addView(navColumn, LinearLayout.LayoutParams(dp(88), -1))

        val centerColumn = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
        }
        reelFrame = FrameLayout(this).apply {
            background = rounded(Color.rgb(9, 9, 12), dp(22), RED)
            isFocusable = true
            isClickable = true
            setOnClickListener { focusZone = 1; focusIndex = 0; togglePlayback(); updateFocus() }
        }
        playerView = PlayerView(this).apply {
            useController = false
            useTextureView = true
            setShutterBackgroundColor(Color.rgb(9, 9, 12))
            setBackgroundColor(Color.rgb(9, 9, 12))
        }
        reelFrame.addView(playerView, FrameLayout.LayoutParams(-1, -1))
        val shade = View(this).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(Color.TRANSPARENT, 0x99000000.toInt(), Color.BLACK)
            )
        }
        reelFrame.addView(shade, FrameLayout.LayoutParams(-1, dp(190), Gravity.BOTTOM))
        val info = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.BOTTOM
            setPadding(dp(14), 0, dp(48), dp(15))
        }
        reelAuthor = TextView(this).apply {
            textSize = 14f; setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
        }
        reelCaption = TextView(this).apply {
            textSize = 12f; setTextColor(Color.WHITE)
        }
        info.addView(reelAuthor)
        info.addView(reelCaption)
        reelFrame.addView(info, FrameLayout.LayoutParams(-1, -1))
        val quick = TextView(this).apply {
            text = "♡\n\n▢\n\n➦\n\n•••"
            textSize = 18f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(dp(5), dp(8), dp(5), dp(8))
            setOnClickListener { nextReel() }
        }
        reelFrame.addView(quick, FrameLayout.LayoutParams(dp(42), -1, Gravity.RIGHT or Gravity.BOTTOM))
        centerColumn.addView(reelFrame, LinearLayout.LayoutParams(dp(330), 0, 1f))
        centerColumn.addView(TextView(this).apply {
            text = "⌄\nDeslizar para más\n⌄"
            gravity = Gravity.CENTER
            textSize = 13f
            setTextColor(Color.WHITE)
            setPadding(0, dp(4), 0, 0)
        }, LinearLayout.LayoutParams(-1, dp(54)))
        body.addView(centerColumn, LinearLayout.LayoutParams(0, -1, 1f))

        val actionColumn = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(6), 0, 0, 0)
        }
        actionColumn.addView(TextView(this).apply {
            text = "ℙG"
            textSize = 25f
            typeface = Typeface.create("sans-serif-black", Typeface.BOLD)
            setTextColor(RED_BRIGHT)
            gravity = Gravity.CENTER
            background = rounded(Color.rgb(15, 8, 9), dp(40), RED)
        }, LinearLayout.LayoutParams(dp(54), dp(54)).apply { bottomMargin = dp(10) })
        val labels = listOf("♥\nMe Gusta", "▢\nComentarios", "➦\nCompartir", "≫\nSiguiente", "↻\nAuto-avance")
        actionButtons = labels.mapIndexed { index, label ->
            makeActionButton(label, index == 0).also { button ->
                button.setOnClickListener {
                    focusZone = 2; focusIndex = index; updateFocus()
                    activateAction(index)
                }
                actionColumn.addView(button, LinearLayout.LayoutParams(dp(94), dp(68)).apply {
                    bottomMargin = dp(3)
                })
            }
        }
        body.addView(actionColumn, LinearLayout.LayoutParams(dp(104), -1))
        root.addView(body, LinearLayout.LayoutParams(-1, 0, 1f))

        toastView = TextView(this).apply {
            textSize = 12f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(dp(14), dp(7), dp(14), dp(7))
            background = rounded(Color.rgb(25, 20, 23), dp(30), RED)
            visibility = View.GONE
        }
        root.addView(toastView, LinearLayout.LayoutParams(-2, dp(34)).apply {
            gravity = Gravity.CENTER_HORIZONTAL
        })
        setContentView(root)
        updateClock()
    }

    private fun makeNavButton(label: String) = TextView(this).apply {
        text = label
        gravity = Gravity.CENTER
        textSize = 13f
        setTextColor(Color.WHITE)
        isFocusable = true
        isClickable = true
        background = rounded(Color.TRANSPARENT, dp(12), Color.TRANSPARENT)
    }

    private fun makeActionButton(label: String, active: Boolean) = TextView(this).apply {
        text = label
        gravity = Gravity.CENTER
        textSize = 12f
        setTextColor(if (active) RED_BRIGHT else Color.WHITE)
        isFocusable = true
        isClickable = true
        background = rounded(if (active) 0x66520E13 else 0xE6222227.toInt(), dp(24), 0x33FFFFFF)
    }

    private fun rounded(fill: Int, radius: Int, stroke: Int): GradientDrawable =
        GradientDrawable().apply {
            setColor(fill)
            cornerRadius = radius.toFloat()
            setStroke(dp(1), stroke)
        }

    private fun updateFocus() {
        navButtons.forEachIndexed { i, view ->
            view.background = rounded(if (focusZone == 0 && focusIndex == i) 0x332B0B0E else Color.TRANSPARENT,
                dp(12), if (focusZone == 0 && focusIndex == i) RED_BRIGHT else Color.TRANSPARENT)
            view.scaleX = if (focusZone == 0 && focusIndex == i) 1.06f else 1f
            view.scaleY = view.scaleX
        }
        actionButtons.forEachIndexed { i, view ->
            val focused = focusZone == 2 && focusIndex == i
            view.background = rounded(if (focused) 0x66520E13 else if (i == 0) 0x66520E13 else 0xE6222227.toInt(),
                dp(24), if (focused) RED_BRIGHT else 0x33FFFFFF)
            view.scaleX = if (focused) 1.08f else 1f
            view.scaleY = view.scaleX
        }
        reelFrame.background = rounded(Color.rgb(9, 9, 12), dp(22),
            if (focusZone == 1) RED_BRIGHT else RED)
    }

    private fun renderReel() {
        val reel = reels[reelIndex]
        reelAuthor.text = reel.author
        reelCaption.text = reel.caption
    }

    private fun updateClock() {
        clockView.text = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date()) + "   ◉ Wi-Fi   85%"
        clockView.postDelayed({ updateClock() }, 30_000)
    }

    private fun activateAction(index: Int) {
        when (index) {
            0 -> { liked = !liked; toast(if (liked) "Me Gusta activado" else "Me Gusta quitado") }
            1 -> toast("Comentarios del reel")
            2 -> toast("Compartir reel")
            3 -> nextReel()
            4 -> { autoAdvance = !autoAdvance; toast(if (autoAdvance) "Auto-avance activado" else "Auto-avance desactivado") }
        }
    }

    private fun togglePlayback() {
        playing = !playing
        if (playing) exoPlayer?.play() else exoPlayer?.pause()
        toast(if (playing) "Reproduciendo" else "Pausado")
    }

    private fun nextReel() {
        reelIndex = (reelIndex + 1) % reels.size
        renderReel()
        playing = true
        toast("Reel ${reelIndex + 1} de ${reels.size}")
    }

    private fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        when (keyCode) {
            KeyEvent.KEYCODE_DPAD_LEFT -> {
                if (focusZone == 2) { focusZone = 1 }
                else if (focusZone == 1) { focusZone = 0; focusIndex = 0 }
            }
            KeyEvent.KEYCODE_DPAD_RIGHT -> {
                if (focusZone == 0) focusZone = 1
                else if (focusZone == 1) { focusZone = 2; focusIndex = 0 }
            }
            KeyEvent.KEYCODE_DPAD_UP -> {
                if (focusZone == 0) focusIndex = (focusIndex - 1).coerceAtLeast(0)
                else if (focusZone == 2) focusIndex = (focusIndex - 1).coerceAtLeast(0)
                else { reelIndex = (reelIndex - 1 + reels.size) % reels.size; renderReel() }
            }
            KeyEvent.KEYCODE_DPAD_DOWN -> {
                if (focusZone == 0) focusIndex = (focusIndex + 1).coerceAtMost(navButtons.lastIndex)
                else if (focusZone == 2) focusIndex = (focusIndex + 1).coerceAtMost(actionButtons.lastIndex)
                else nextReel()
            }
            KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> {
                when (focusZone) {
                    0 -> toast(listOf("Inicio", "Explorar", "Buscar")[focusIndex])
                    1 -> togglePlayback()
                    2 -> activateAction(focusIndex)
                }
            }
            KeyEvent.KEYCODE_BACK -> return super.onKeyDown(keyCode, event)
            else -> return super.onKeyDown(keyCode, event)
        }
        updateFocus()
        return true
    }

    override fun onStop() {
        exoPlayer?.pause()
        super.onStop()
    }

    override fun onDestroy() {
        if (::playerView.isInitialized) playerView.player = null
        exoPlayer?.release()
        exoPlayer = null
        super.onDestroy()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private data class Reel(val author: String, val caption: String)

    companion object {
        private const val RED = 0xFFE50914.toInt()
        private const val RED_BRIGHT = 0xFFFF1E2D.toInt()
        private const val MUTED = 0xFFA6A6B0.toInt()
    }
}
