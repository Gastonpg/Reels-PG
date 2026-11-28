package com.pg.reelspg

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView

/** Punto de entrada de Reels PG, preparado para reproducción con Media3. */
class MainActivity : AppCompatActivity() {
    private var exoPlayer: ExoPlayer? = null
    private lateinit var playerView: PlayerView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        playerView = findViewById(R.id.player_view)
        exoPlayer = ExoPlayer.Builder(this).build().also { player ->
            playerView.player = player
        }
    }

    override fun onStop() {
        playerView.player = null
        exoPlayer?.release()
        exoPlayer = null
        super.onStop()
    }
}
