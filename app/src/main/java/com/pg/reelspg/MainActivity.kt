package com.pg.reelspg

import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Actividad principal de Reels PG para Android TV.
 *
 * Toda la interfaz es nativa. Media3/ExoPlayer se utiliza para reproducir
 * los elementos que se incorporen a la lista real de reels.
 *
 * No se configura una URL ficticia: hasta conectar el catálogo de videos,
 * el reproductor permanece listo pero sin contenido.
 */
class MainActivity : AppCompatActivity() {

    private lateinit var playerView: PlayerView
    private lateinit var player: ExoPlayer

    private lateinit var clockText: TextView
    private lateinit var networkText: TextView
    private lateinit var batteryText: TextView
    private lateinit var likeButton: TextView
    private lateinit var autoAdvanceButton: TextView
    private lateinit var reelAuthor: TextView
    private lateinit var reelCaption: TextView

    private var isLiked = false
    private var autoAdvanceEnabled = false

    private val clockHandler = Handler(Looper.getMainLooper())
    private val clockRunnable = object : Runnable {
        override fun run() {
            if (!isFinishing) {
                clockText.text = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
                clockHandler.postDelayed(this, CLOCK_REFRESH_MS)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.systemUiVisibility =
            View.SYSTEM_UI_FLAG_FULLSCREEN or
                View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE
        window.statusBarColor = android.graphics.Color.BLACK
        window.navigationBarColor = android.graphics.Color.BLACK

        setContentView(R.layout.activity_main)

        bindViews()
        configurePlayer()
        configureActions()
        refreshSystemStatus()
        updateLikeButton()
        updateAutoAdvanceButton()

        findViewById<View>(R.id.nav_home).requestFocus()
    }

    private fun bindViews() {
        playerView = findViewById(R.id.player_view)
        clockText = findViewById(R.id.header_clock)
        networkText = findViewById(R.id.header_network)
        batteryText = findViewById(R.id.header_battery)
        likeButton = findViewById(R.id.action_like)
        autoAdvanceButton = findViewById(R.id.action_auto_advance)
        reelAuthor = findViewById(R.id.reel_author)
        reelCaption = findViewById(R.id.reel_caption)
    }

    private fun configurePlayer() {
        player = ExoPlayer.Builder(this).build()
        playerView.player = player
        playerView.useController = false
        player.repeatMode = Player.REPEAT_MODE_OFF
        player.playWhenReady = false
    }

    private fun configureActions() {
        findViewById<View>(R.id.nav_home).setOnClickListener {
            setActiveNavigation(R.id.nav_home)
            showMessage("Inicio")
        }
        findViewById<View>(R.id.nav_explore).setOnClickListener {
            setActiveNavigation(R.id.nav_explore)
            showMessage("Explorar: catálogo todavía no conectado")
        }
        findViewById<View>(R.id.nav_search).setOnClickListener {
            setActiveNavigation(R.id.nav_search)
            showMessage("Buscar: función todavía no conectada")
        }

        playerView.setOnClickListener {
            togglePlayback()
        }

        likeButton.setOnClickListener {
            isLiked = !isLiked
            updateLikeButton()
        }

        findViewById<View>(R.id.action_comments).setOnClickListener {
            showMessage("Los comentarios estarán disponibles al conectar el servicio.")
        }

        findViewById<View>(R.id.action_share).setOnClickListener {
            shareCurrentReel()
        }

        findViewById<View>(R.id.action_next).setOnClickListener {
            showMessage("Todavía no hay una lista de reels cargada.")
        }

        autoAdvanceButton.setOnClickListener {
            autoAdvanceEnabled = !autoAdvanceEnabled
            updateAutoAdvanceButton()
        }
    }

    private fun refreshSystemStatus() {
        val connectivityManager = getSystemService(CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = connectivityManager.activeNetwork
        val capabilities = connectivityManager.getNetworkCapabilities(network)
        val connected = capabilities?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
        networkText.text = if (connected) "◉ Wi-Fi" else "○ Sin conexión"

        val batteryIntent = registerReceiver(
            null,
            android.content.IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        )
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val percentage = if (level >= 0 && scale > 0) level * 100 / scale else null
        batteryText.text = percentage?.let { "▰ $it%" } ?: "▰ --%"
    }

    private fun setActiveNavigation(activeId: Int) {
        val navigationIds = listOf(R.id.nav_home, R.id.nav_explore, R.id.nav_search)
        navigationIds.forEach { id ->
            findViewById<View>(id).isSelected = id == activeId
        }
    }

    private fun updateLikeButton() {
        likeButton.text = if (isLiked) "♥\nMe Gusta" else "♡\nMe Gusta"
        likeButton.isSelected = isLiked
    }

    private fun updateAutoAdvanceButton() {
        autoAdvanceButton.text =
            if (autoAdvanceEnabled) "↻\nAuto-avance: ON" else "↻\nAuto-avance"
        autoAdvanceButton.isSelected = autoAdvanceEnabled
    }

    private fun togglePlayback() {
        if (player.mediaItemCount == 0) {
            showMessage("No hay videos cargados todavía.")
            return
        }
        if (player.isPlaying) player.pause() else player.play()
    }

    private fun shareCurrentReel() {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, "${reelAuthor.text} — ${reelCaption.text}")
        }
        startActivity(Intent.createChooser(shareIntent, "Compartir reel"))
    }

    private fun showMessage(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    override fun onResume() {
        super.onResume()
        clockHandler.removeCallbacks(clockRunnable)
        clockRunnable.run()
        refreshSystemStatus()
    }

    override fun onPause() {
        clockHandler.removeCallbacks(clockRunnable)
        if (::player.isInitialized) player.pause()
        super.onPause()
    }

    override fun onDestroy() {
        clockHandler.removeCallbacks(clockRunnable)
        if (::playerView.isInitialized) playerView.player = null
        if (::player.isInitialized) player.release()
        super.onDestroy()
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (keyCode == KeyEvent.KEYCODE_DPAD_CENTER || keyCode == KeyEvent.KEYCODE_ENTER) {
            val focused = currentFocus
            if (focused?.id == R.id.player_view) {
                togglePlayback()
                return true
            }
        }
        return super.onKeyDown(keyCode, event)
    }

    companion object {
        private const val CLOCK_REFRESH_MS = 30_000L
    }
}
