package com.videow

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import org.videolan.libvlc.LibVLC
import org.videolan.libvlc.Media
import org.videolan.libvlc.MediaPlayer
import org.videolan.libvlc.util.VLCVideoLayout
import androidx.activity.result.contract.ActivityResultContracts

class MainActivity : Activity() {
    private lateinit var videoSurface: VLCVideoLayout
    private lateinit var libVlc: LibVLC
    private lateinit var mediaPlayer: MediaPlayer
    private lateinit var playButton: Button
    private lateinit var playerMessage: TextView
    private val videoUris = mutableListOf<Uri>()
    private var currentVideo = 0
    private var isPrepared = false
    private var isPlaying = false

    private val importVideos = registerForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { selected ->
        if (selected.isNullOrEmpty()) return@registerForActivityResult
        videoUris.clear()
        videoUris.addAll(selected)
        currentVideo = 0
        selected.forEach { uri ->
            try {
                contentResolver.takePersistableUriPermission(
                    uri, Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {
                // Some document providers do not offer persistable permissions.
            }
        }
        loadCurrentVideo()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(20, 28, 43)
        window.navigationBarColor = Color.BLACK
        window.decorView.systemUiVisibility = 0
        libVlc = LibVLC(this, arrayListOf("--no-video-title-show"))
        mediaPlayer = MediaPlayer(libVlc)
        mediaPlayer.setEventListener { event ->
            when (event.type) {
                MediaPlayer.Event.Playing -> runOnUiThread {
                    isPrepared = true
                    isPlaying = true
                    playButton.text = "Pause"
                    playerMessage.visibility = View.GONE
                }
                MediaPlayer.Event.Paused, MediaPlayer.Event.Stopped -> runOnUiThread {
                    isPlaying = false
                    playButton.text = "Play"
                }
                MediaPlayer.Event.EndReached -> runOnUiThread {
                    if (currentVideo < videoUris.lastIndex) {
                        currentVideo++
                        loadCurrentVideo(autoPlay = true)
                    } else {
                        isPlaying = false
                        playButton.text = "Play"
                    }
                }
                MediaPlayer.Event.EncounteredError -> runOnUiThread {
                    isPrepared = false
                    isPlaying = false
                    if (currentVideo < videoUris.lastIndex) {
                        currentVideo++
                        loadCurrentVideo(autoPlay = true)
                    } else {
                        playButton.text = "Play"
                        playerMessage.visibility = View.VISIBLE
                        playerMessage.text = "This file could not be decoded by VLC on this device"
                    }
                }
            }
        }
        buildScreen()
    }

    private fun buildScreen() {
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(8, 14, 27))
            layoutParams = LinearLayout.LayoutParams(-1, -1)
        }

        // Top toolbar mirrors the supplied reference image. Only Import is active.
        val top = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(Color.rgb(215, 215, 215))
        }
        val topLabels = listOf(
            "Import\n.Videos", "Export\n.Videos", "Delete",
            "On Video\n.Text\n.Videos", "Make By\n.Noise\n.Blur\n.Sharpen",
            "Edit\n.Color\n.Light", "ReDo\nUnDo", "Traks\n.Videos\nVoices\nSubtitles",
            ".Crop\n.Resize\n.Ratio", ".Merge\n.Join"
        )
        topLabels.forEachIndexed { index, label ->
            val button = makeButton(label, 12f, Color.rgb(245, 242, 232), Color.rgb(181, 105, 37))
            button.isEnabled = true
            button.isClickable = index == 0
            button.isFocusable = index == 0
            if (index == 0) {
                button.setOnClickListener { importVideos.launch(arrayOf("*/*")) }
            } else if (index == 2) {
                button.setBackgroundColor(Color.rgb(220, 65, 65))
                button.setTextColor(Color.YELLOW)
            }
            top.addView(button, LinearLayout.LayoutParams(0, dp(58), 1f).apply {
                setMargins(dp(1), dp(1), dp(1), dp(1))
            })
        }
        page.addView(top)

        // Main work area: left placeholder controls, video player, right controls.
        val workArea = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(Color.BLACK)
            layoutParams = LinearLayout.LayoutParams(-1, 0, 2.55f)
        }

        val left = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, -1, 1.05f)
        }
        val leftRows = listOf(
            listOf("REST", "Forward\nPlay"),
            listOf("Repeat\nA To B", "Back\nPlay"),
            listOf("Next\nVideo", "Next\nSlide"),
            listOf("Cover\nFrame", "Video\nInfo")
        )
        leftRows.forEach { row ->
            val line = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            row.forEach { label ->
                val b = makeButton(label, 12f)
                b.isEnabled = true
                b.isClickable = false
                b.isFocusable = false
                line.addView(b, LinearLayout.LayoutParams(0, 0, 1f).apply {
                    height = 0
                    weight = 1f
                    setMargins(dp(1), dp(1), dp(1), dp(1))
                })
            }
            left.addView(line, LinearLayout.LayoutParams(-1, 0, 1f))
        }
        workArea.addView(left)

        val playerFrame = FrameLayout(this).apply {
            setBackgroundColor(Color.BLACK)
            layoutParams = LinearLayout.LayoutParams(0, -1, 4.0f)
        }
        videoSurface = VLCVideoLayout(this).apply {
            setBackgroundColor(Color.BLACK)
            layoutParams = FrameLayout.LayoutParams(-1, -1)
        }
        playerFrame.addView(videoSurface)
        playerMessage = TextView(this).apply {
            text = "Import Videos"
            textSize = 18f
            gravity = Gravity.CENTER
            setTextColor(Color.LTGRAY)
            setBackgroundColor(Color.TRANSPARENT)
            layoutParams = FrameLayout.LayoutParams(-1, -1)
        }
        playerFrame.addView(playerMessage)
        workArea.addView(playerFrame)

        val right = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, -1, 1.08f)
        }
        val rightLabels = listOf("Play\nPause", "Speed", "Delete\nOutside Frames", "Frame\nDelete")
        rightLabels.forEachIndexed { index, label ->
            val b = makeButton(label, if (index == 0) 19f else 13f)
            b.isEnabled = true
            b.isClickable = index == 0
            b.isFocusable = index == 0
            if (index == 0) {
                playButton = b
                b.setOnClickListener { togglePlayback() }
            }
            right.addView(b, LinearLayout.LayoutParams(-1, 0, 1f).apply {
                setMargins(dp(1), dp(1), dp(1), dp(1))
            })
        }
        workArea.addView(right)
        page.addView(workArea)

        // Secondary toolbar; all controls are deliberately inactive in v1.
        val second = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(Color.rgb(220, 220, 220))
        }
        listOf(
            ".Up\n.Between\n.Down", "Search 🔍\nBy Photo", "Lines\nNumbers",
            "Time\nLines", "Select\nAll", "Inverse\nSelected",
            "Unselect\nAll", "All\nVideos", "All\nView"
        ).forEach { label ->
            val b = makeButton(label, 11.5f)
            b.isEnabled = true
            b.isClickable = false
            b.isFocusable = false
            second.addView(b, LinearLayout.LayoutParams(0, dp(40), 1f).apply {
                setMargins(dp(1), dp(1), dp(1), dp(1))
            })
        }
        page.addView(second)

        // Scrollable storyboard placeholder, five columns like the reference.
        val storyboardScroll = ScrollView(this).apply {
            isFillViewport = true
            overScrollMode = View.OVER_SCROLL_NEVER
            setBackgroundColor(Color.rgb(7, 17, 37))
            layoutParams = LinearLayout.LayoutParams(-1, 0, 4.6f)
        }
        val grid = GridLayout(this).apply {
            columnCount = 5
            setBackgroundColor(Color.rgb(12, 25, 51))
        }
        for (i in 1..120) {
            val tile = FrameLayout(this).apply {
                setBackgroundColor(Color.rgb(17, 35, 68))
                val border = View(this@MainActivity).apply {
                    setBackgroundColor(Color.rgb(64, 91, 130))
                    layoutParams = FrameLayout.LayoutParams(-1, dp(1), Gravity.BOTTOM)
                }
                addView(border)
                val triangle = TextView(this@MainActivity).apply {
                    text = "▶"
                    textSize = 34f
                    gravity = Gravity.CENTER
                    setTextColor(Color.rgb(126, 166, 215))
                    layoutParams = FrameLayout.LayoutParams(-1, -1)
                }
                addView(triangle)
                val number = TextView(this@MainActivity).apply {
                    text = i.toString()
                    textSize = 9f
                    setTextColor(Color.WHITE)
                    setPadding(dp(2), 0, 0, 0)
                    layoutParams = FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM or Gravity.START)
                }
                addView(number)
            }
            val width = resources.displayMetrics.widthPixels / 5
            val height = dp(96)
            val params = GridLayout.LayoutParams().apply {
                width = width
                height = height
                setMargins(0, 0, dp(1), dp(1))
            }
            grid.addView(tile, params)
        }
        storyboardScroll.addView(grid)
        page.addView(storyboardScroll)

        setContentView(page)
        mediaPlayer.vlcVout.setVideoView(videoSurface)
        mediaPlayer.vlcVout.attachViews()
    }

    private fun loadCurrentVideo(autoPlay: Boolean = false) {
        if (videoUris.isEmpty()) return
        isPrepared = true
        isPlaying = false
        playButton.text = "Play"
        playerMessage.visibility = View.VISIBLE
        playerMessage.text = "Ready: video ${currentVideo + 1} / ${videoUris.size}"

        try {
            mediaPlayer.stop()
        } catch (_: Exception) {
        }
        val media = Media(libVlc, videoUris[currentVideo])
        media.setHWDecoderEnabled(true, false)
        mediaPlayer.media = media
        media.release()
        if (autoPlay) {
            mediaPlayer.play()
        }
    }

    private fun togglePlayback() {
        if (videoUris.isEmpty()) {
            playerMessage.visibility = View.VISIBLE
            playerMessage.text = "Import one or more video files first"
            return
        }
        if (!isPrepared) return
        if (mediaPlayer.isPlaying) {
            mediaPlayer.pause()
            isPlaying = false
            playButton.text = "Play"
        } else {
            mediaPlayer.play()
            isPlaying = true
            playButton.text = "Pause"
            playerMessage.visibility = View.GONE
        }
    }

    private fun makeButton(
        label: String,
        size: Float = 14f,
        background: Int = Color.rgb(246, 244, 236),
        foreground: Int = Color.rgb(173, 104, 43)
    ): Button = Button(this).apply {
        text = label
        textSize = size
        isAllCaps = false
        setTextColor(foreground)
        setBackgroundColor(background)
        minWidth = 0
        minimumWidth = 0
        minHeight = 0
        minimumHeight = 0
        setPadding(dp(1), dp(1), dp(1), dp(1))
        stateListAnimator = null
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density + 0.5f).toInt()

    override fun onPause() {
        super.onPause()
        if (::mediaPlayer.isInitialized && mediaPlayer.isPlaying) {
            mediaPlayer.pause()
            isPlaying = false
            if (::playButton.isInitialized) playButton.text = "Play"
        }
    }

    override fun onDestroy() {
        if (::mediaPlayer.isInitialized) {
            mediaPlayer.stop()
            mediaPlayer.vlcVout.detachViews()
            mediaPlayer.release()
        }
        if (::libVlc.isInitialized) libVlc.release()
        super.onDestroy()
    }
}
