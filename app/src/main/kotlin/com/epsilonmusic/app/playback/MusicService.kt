

@file:Suppress("DEPRECATION")

package com.epsilonmusic.app.playback

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.database.SQLException
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.audiofx.AudioEffect
import android.media.audiofx.LoudnessEnhancer
import android.net.ConnectivityManager
import android.os.Binder
import android.os.Build
import androidx.core.content.getSystemService
import androidx.core.net.toUri
import androidx.datastore.preferences.core.edit
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.Player.EVENT_POSITION_DISCONTINUITY
import androidx.media3.common.Player.EVENT_TIMELINE_CHANGED
import androidx.media3.common.Player.REPEAT_MODE_ALL
import androidx.media3.common.Player.REPEAT_MODE_OFF
import androidx.media3.common.Player.REPEAT_MODE_ONE
import androidx.media3.common.Player.STATE_IDLE
import androidx.media3.common.Timeline
import androidx.media3.common.audio.SonicAudioProcessor
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.HttpDataSource
import androidx.media3.datasource.ResolvingDataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.analytics.AnalyticsListener
import androidx.media3.exoplayer.analytics.PlaybackStats
import androidx.media3.exoplayer.analytics.PlaybackStatsListener
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.audio.SilenceSkippingAudioProcessor
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.source.ShuffleOrder.DefaultShuffleOrder
import androidx.media3.extractor.ExtractorsFactory
import androidx.media3.extractor.mkv.MatroskaExtractor
import androidx.media3.extractor.mp4.FragmentedMp4Extractor
import androidx.media3.session.CommandButton
import androidx.media3.session.MediaController
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.MediaSession
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.MoreExecutors
import com.music.innertube.YouTube
import com.music.innertube.models.SongItem
import com.music.innertube.models.WatchEndpoint
import com.epsilonmusic.app.MainActivity
import com.epsilonmusic.app.R
import com.epsilonmusic.app.constants.AudioLoudnessPreset
import com.epsilonmusic.app.constants.AudioLoudnessPresetKey
import com.epsilonmusic.app.constants.AudioNormalizationKey
import com.epsilonmusic.app.constants.AudioOffload
import com.epsilonmusic.app.constants.AutoDownloadOnLikeKey
import com.epsilonmusic.app.constants.AutoLoadMoreKey
import com.epsilonmusic.app.constants.AutoSkipNextOnErrorKey
import com.epsilonmusic.app.constants.AutomixCrossfadeKey
import com.epsilonmusic.app.constants.CrossfadeDurationKey
import com.epsilonmusic.app.constants.CrossfadeEnabledKey
import com.epsilonmusic.app.constants.CrossfadeManualSkipKey
import com.epsilonmusic.app.constants.CrossfadeGaplessKey
import com.epsilonmusic.app.constants.CrossmixLengthKey
import com.epsilonmusic.app.constants.MonochromeSourceEnabledKey
import com.epsilonmusic.app.constants.DisableLoadMoreWhenRepeatAllKey
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import com.epsilonmusic.app.constants.DiscordActivityNameKey
import com.epsilonmusic.app.constants.DiscordActivityTypeKey
import com.epsilonmusic.app.constants.DiscordTokenKey
import com.epsilonmusic.app.constants.EnableDiscordRPCKey
import com.epsilonmusic.app.constants.EnableLastFMScrobblingKey
import com.epsilonmusic.app.constants.HideExplicitKey
import com.epsilonmusic.app.constants.HideVideoSongsKey
import com.epsilonmusic.app.constants.HistoryDuration
import com.epsilonmusic.app.constants.LastFMSessionKey
import com.epsilonmusic.app.constants.LastFMUseNowPlaying
import com.epsilonmusic.app.constants.LastFMUseSendLikes
import com.epsilonmusic.app.constants.MediaSessionConstants.CommandToggleLike
import com.epsilonmusic.app.constants.MediaSessionConstants.CommandToggleRepeatMode
import com.epsilonmusic.app.constants.MediaSessionConstants.CommandToggleShuffle
import com.epsilonmusic.app.constants.MediaSessionConstants.CommandToggleStartRadio
import com.epsilonmusic.app.constants.PauseListenHistoryKey
import com.epsilonmusic.app.constants.PauseOnMute
import com.epsilonmusic.app.constants.PersistentQueueKey
import com.epsilonmusic.app.constants.PersistentShuffleAcrossQueuesKey
import com.epsilonmusic.app.constants.PlayerVolumeKey
import com.epsilonmusic.app.constants.PreferExtensionAudioKey
import com.epsilonmusic.app.constants.PreferredAudioAddonIdKey

import com.epsilonmusic.app.constants.RememberShuffleAndRepeatKey
import com.epsilonmusic.app.constants.RepeatModeKey
import com.epsilonmusic.app.constants.ResumeOnBluetoothConnectKey
import com.epsilonmusic.app.constants.ScrobbleDelayPercentKey
import com.epsilonmusic.app.constants.ScrobbleDelaySecondsKey
import com.epsilonmusic.app.constants.ScrobbleMinSongDurationKey
import com.epsilonmusic.app.constants.ScreenOffVolumeKeyControlsKey
import com.epsilonmusic.app.constants.ShowLyricsKey
import com.epsilonmusic.app.constants.ShuffleModeKey
import com.epsilonmusic.app.constants.ShufflePlaylistFirstKey
import com.epsilonmusic.app.constants.PreloadLyricsEnabledKey
import com.epsilonmusic.app.constants.PreloadNextSongEnabledKey
import com.epsilonmusic.app.constants.PreloadNextSongLimitKey
import com.epsilonmusic.app.constants.PreventDuplicateTracksInQueueKey
import com.epsilonmusic.app.constants.SimilarContent
import com.epsilonmusic.app.constants.SkipSilenceInstantKey
import com.epsilonmusic.app.constants.SkipSilenceKey
import com.epsilonmusic.app.constants.IpVersionKey
import com.music.innertube.models.IpVersion
import com.music.innertube.models.response.PlayerResponse
import okhttp3.Dns
import java.net.InetAddress
import java.net.Inet4Address
import java.net.Inet6Address
import com.epsilonmusic.app.data.sources.extra.ExtraAudioSources
import com.epsilonmusic.app.db.MusicDatabase
import com.epsilonmusic.app.db.entities.Event
import com.epsilonmusic.app.db.entities.FormatEntity
import com.epsilonmusic.app.db.entities.LyricsEntity
import com.epsilonmusic.app.db.entities.RelatedSongMap
import com.epsilonmusic.app.db.entities.Song
import com.epsilonmusic.app.di.DownloadCache
import com.epsilonmusic.app.di.PlayerCache
import com.epsilonmusic.app.eq.EqualizerService
import com.epsilonmusic.app.eq.audio.AutomixDuckAudioProcessor
import com.epsilonmusic.app.eq.audio.CustomEqualizerAudioProcessor
import com.epsilonmusic.app.eq.data.EQProfileRepository
import com.epsilonmusic.app.extensions.AddonStreamResponse
import com.epsilonmusic.app.extensions.ExtensionManager
import com.epsilonmusic.app.extensions.SilentHandler
import com.epsilonmusic.app.extensions.collect
import com.epsilonmusic.app.extensions.collectLatest
import com.epsilonmusic.app.extensions.currentMetadata
import com.epsilonmusic.app.extensions.findNextMediaItemById
import com.epsilonmusic.app.extensions.mediaItems
import com.epsilonmusic.app.extensions.metadata
import com.epsilonmusic.app.extensions.setOffloadEnabled
import com.epsilonmusic.app.extensions.toEnum
import com.epsilonmusic.app.extensions.toMediaItem
import com.epsilonmusic.app.playback.toPersistQueue
import com.epsilonmusic.app.playback.toQueue
import com.epsilonmusic.app.epsilonmusic.updater.downloadmanager.EpsilonNotificationProvider
import com.epsilonmusic.app.lyrics.LyricsHelper
import com.epsilonmusic.app.models.PersistPlayerState
import com.epsilonmusic.app.models.PersistQueue
import com.epsilonmusic.app.models.toMediaMetadata
import com.epsilonmusic.app.db.entities.BeatInfoEntity
import com.epsilonmusic.app.playback.audio.BeatAnalyzer
import com.epsilonmusic.app.playback.audio.SilenceDetectorAudioProcessor
import com.epsilonmusic.app.playback.queues.EmptyQueue
import com.epsilonmusic.app.playback.queues.ListQueue
import com.epsilonmusic.app.playback.queues.Queue
import com.epsilonmusic.app.playback.queues.YouTubeQueue
import com.epsilonmusic.app.playback.queues.filterExplicit
import com.epsilonmusic.app.playback.queues.filterVideoSongs
import com.epsilonmusic.app.playback.smart.CrossmixLength
import com.epsilonmusic.app.playback.smart.CrossmixPlanner
import com.epsilonmusic.app.utils.CoilBitmapLoader
import com.epsilonmusic.app.ui.screens.settings.DiscordPresenceManager
import com.epsilonmusic.app.utils.NetworkConnectivityObserver
import com.epsilonmusic.app.utils.ScrobbleManager

import com.epsilonmusic.app.utils.YTPlayerUtils
import com.epsilonmusic.app.utils.YTPlayerUtils.PlaybackData
import com.epsilonmusic.app.utils.dataStore
import com.epsilonmusic.app.utils.get
import com.epsilonmusic.app.utils.reportException
import com.epsilonmusic.app.widget.EpsilonMusicWidgetManager
import com.epsilonmusic.app.widget.WidgetQueueItem
import com.epsilonmusic.app.widget.resolveWidgetTrackDisplay
import com.epsilonmusic.app.widget.MusicWidgetReceiver
import dagger.hilt.android.AndroidEntryPoint
import com.epsilonmusic.app.utils.isLocalMediaId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.guava.await
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.plus
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import timber.log.Timber
import java.io.ObjectInputStream
import java.io.ObjectOutputStream
import java.time.LocalDateTime
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import kotlin.coroutines.coroutineContext
import kotlin.time.Duration.Companion.seconds

private const val INSTANT_SILENCE_SKIP_STEP_MS = 15_000L
private const val INSTANT_SILENCE_SKIP_SETTLE_MS = 350L

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
@androidx.annotation.OptIn(UnstableApi::class)
@AndroidEntryPoint
class MusicService :
    MediaLibraryService(),
    Player.Listener,
    PlaybackStatsListener.Callback {
    @Inject
    lateinit var database: MusicDatabase

    @Inject
    lateinit var lyricsHelper: com.epsilonmusic.app.lyrics.LyricsHelper

    @Inject
    lateinit var syncUtils: com.epsilonmusic.app.utils.SyncUtils

    @Inject
    lateinit var mediaLibrarySessionCallback: MediaLibrarySessionCallback

    @Inject
    lateinit var extensionManager: ExtensionManager

    /** Resolves and embeds the current cover; cancelled when the track changes. */
    private val sessionBitmapLoader by lazy { CoilBitmapLoader(this, scope) }

    @Inject
    lateinit var equalizerService: EqualizerService

    @Inject
    lateinit var eqProfileRepository: EQProfileRepository

    @Inject
    lateinit var widgetManager: com.epsilonmusic.app.widget.EpsilonMusicWidgetManager

    @Inject
    lateinit var listenTogetherManager: com.epsilonmusic.app.listentogether.ListenTogetherManager
    

    private lateinit var audioManager: AudioManager
    // Wi-Fi Lock: Prevents modern Wi-Fi 6/7 routers from putting the Wi-Fi chip into
    // low-power sleep mode while music is actively streaming in the background.
    // Without this, the router's power-saving protocol (Target Wake Time) causes
    // packet delays, leading to audio buffering or playback stopping after the screen turns off.
    private var wifiLock: android.net.wifi.WifiManager.WifiLock? = null
    private var audioFocusRequest: AudioFocusRequest? = null
    private var lastAudioFocusState = AudioManager.AUDIOFOCUS_NONE
    private var wasPlayingBeforeAudioFocusLoss = false
    private var hasAudioFocus = false
    private var reentrantFocusGain = false
    private var wasPlayingBeforeVolumeMute = false
    private var isPausedByVolumeMute = false
    var preferredDeviceId: Int? = null 
        private set

    private var crossfadeEnabled = false

    /** "Smooth transition on manual skip": only effective while crossfade itself is on. */
    private var crossfadeManualSkip = false
    private var skipFadeJob: Job? = null

    /** The skip waiting on a running fade-out; null once it ran or was dropped. */
    private var pendingSkip: (() -> Unit)? = null

    /** Whether the pending skip goes forward, and the song it is expected to land on. */
    private var skipFadePendingNext = false
    private var skipFadePendingTarget = C.INDEX_UNSET

    /** True while one of our own Next/Previous skips runs, so its transition isn't a queue pick. */
    private var inOwnSkip = false
    private var crossfadeDuration = 5000f
    private var crossfadeGapless = true
    private var crossfadeTriggerJob: Job? = null

    private var automixEnabled = false
    private var activeAutomixPlan: AutomixPlan? = null

    /** A secondary player buffered ahead of the trigger so the blend doesn't cold-start. */
    private data class PrebufferedTransition(
        val player: ExoPlayer,
        val plan: AutomixPlan?,
        val targetMediaId: String,
    )
    private var prebuffered: PrebufferedTransition? = null
    private val analysisDataSourceFactory by lazy { createDataSourceFactory() }
    private val beatAnalysisJobs = java.util.Collections.synchronizedMap(mutableMapOf<String, BeatAnalysisHandle>())
    private val immediateBeatAnalysisMutex = kotlinx.coroutines.sync.Mutex()
    private val lookaheadBeatAnalysisMutex = kotlinx.coroutines.sync.Mutex()

    private enum class BeatAnalysisPriority {
        IMMEDIATE,
        LOOKAHEAD,
    }

    private data class BeatAnalysisHandle(
        val priority: BeatAnalysisPriority,
        val job: Job,
    )

    // Single generous budget for both priorities: a lookahead fetch can be promoted to
    // immediate mid-download (see maybeAnalyzeBeat), so it must not have been started on a
    // shorter deadline that expires right when the track finally needs its beat data.
    private fun beatAnalysisTimeoutMs(priority: BeatAnalysisPriority): Long = 45_000L

    private data class AutomixPair(
        val currentId: String,
        val nextId: String,
    )

    /** Beat-aligned transition computed from cached BeatInfoEntity of both tracks. */
    private data class AutomixPlan(
        val currentId: String,
        val nextId: String,
        val triggerTimeMs: Long,
        val incomingStartMs: Long,
        val tempoRatio: Float,
        /** Harmonic correction on the incoming track's pitch, capped at ±3 semitones. */
        val pitchRatio: Float = 1f,
        /** DJ blend length: 16 beats of the outgoing track, clamped to sane bounds. */
        val overlapMs: Long,
    )

    private data class AutomixPlanResult(
        val plan: AutomixPlan?,
        val pairAnalyzed: Boolean,
    )

    /** Live state of the automix engine, surfaced in the player debug overlay. */
    data class AutomixDebugInfo(
        val status: String,
        val outBpm: Float? = null,
        val outConfidence: Float? = null,
        val outMixOutMs: Long? = null,
        val inBpm: Float? = null,
        val inConfidence: Float? = null,
        val inMixInMs: Long? = null,
        val triggerTimeMs: Long? = null,
        val incomingStartMs: Long? = null,
        val tempoRatio: Float? = null,
    )

    val automixDebugInfo = MutableStateFlow<AutomixDebugInfo?>(null)

    private val secondaryPlayerListener = object : Player.Listener {
        override fun onPlayerError(error: PlaybackException) {
            Timber.tag(TAG).e(error, "Secondary player error")
            secondaryPlayer?.stop()
            secondaryPlayer?.clearMediaItems()
            secondaryPlayer = null
        }
    }

    private var scope = CoroutineScope(Dispatchers.Main) + Job()

    private val binder = MusicBinder()

    inner class MusicBinder : Binder() {
        val service: MusicService
            get() = this@MusicService
    }

    private lateinit var connectivityManager: ConnectivityManager
    lateinit var connectivityObserver: NetworkConnectivityObserver
    val waitingForNetworkConnection = MutableStateFlow(false)
    private val isNetworkConnected = MutableStateFlow(false)

    private lateinit var audioQuality: com.epsilonmusic.app.constants.AudioQuality
    private lateinit var ipVersion: IpVersion

    fun getEffectiveAudioQuality(): com.epsilonmusic.app.constants.AudioQuality {
        val dataSaver =
            runCatching { dataStore.get(com.epsilonmusic.app.constants.DataSaverEnabledKey, false) }
                .getOrDefault(false)
        if (dataSaver) return com.epsilonmusic.app.constants.AudioQuality.LOW

        val isMetered = runCatching { connectivityManager.isActiveNetworkMetered }.getOrDefault(false)
        val wifiQuality =
            dataStore.get(com.epsilonmusic.app.constants.AudioQualityWifiKey)
                .toEnum(com.epsilonmusic.app.constants.AudioQuality.LOSSLESS)
        val cellularQuality =
            dataStore.get(com.epsilonmusic.app.constants.AudioQualityCellularKey)
                .toEnum(com.epsilonmusic.app.constants.AudioQuality.MEDIUM)

        return if (isMetered) cellularQuality else wifiQuality
    }

    private val activeQueueState = MutableStateFlow<Queue>(EmptyQueue)
    val activeQueue: StateFlow<Queue> = activeQueueState.asStateFlow()
    private var pauseAtEndOwner: Queue? = null
    private var currentQueue: Queue
        get() = activeQueueState.value
        set(value) {
            if (pauseAtEndOwner != null && value !== pauseAtEndOwner) {
                pauseAtEndOwner = null
                player.pauseAtEndOfMediaItems = false
            }
            activeQueueState.value = value
        }
    var queueTitle: String? = null

    val currentMediaMetadata = MutableStateFlow<com.epsilonmusic.app.models.MediaMetadata?>(null)
    private val currentSong =
        currentMediaMetadata
            .flatMapLatest { mediaMetadata ->
                database.song(mediaMetadata?.id)
            }.stateIn(scope, SharingStarted.Lazily, null)
    private val currentFormat =
        currentMediaMetadata.flatMapLatest { mediaMetadata ->
            database.format(mediaMetadata?.id)
        }

    lateinit var playerVolume: MutableStateFlow<Float>
    val isMuted = MutableStateFlow(false)

    private fun restorePlayerVolume(volume: Float): Float =
        if (volume.isNaN() || volume <= 0f) 1f else volume.coerceAtMost(1f)

    fun toggleMute() {
        val newMutedState = !isMuted.value
        isMuted.value = newMutedState
        
        player.volume = if (newMutedState) 0f else playerVolume.value
    }

    fun setMuted(muted: Boolean) {
        isMuted.value = muted
        
        
        player.volume = if (muted) 0f else playerVolume.value
    }

    fun setPreferredAudioDevice(deviceId: Int?) { 
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val devices = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
            val deviceInfo = devices.find { it.id == deviceId }
            player.setPreferredAudioDevice(deviceInfo)
            preferredDeviceId = deviceId
        }
    }


    lateinit var sleepTimer: SleepTimer

    @Inject
    @PlayerCache
    lateinit var playerCache: SimpleCache

    @Inject
    @DownloadCache
    lateinit var downloadCache: SimpleCache

    lateinit var player: ExoPlayer
        private set
    private var secondaryPlayer: ExoPlayer? = null
    private var fadingPlayer: ExoPlayer? = null
    val isCrossfading = MutableStateFlow(false)
    val isAutomixing = MutableStateFlow(false)
    private var crossfadeJob: Job? = null

    private lateinit var mediaSession: MediaLibrarySession
    private val sessionLyricInfo = SessionLyricInfo()
    private var screenOffVolumeKeyController: ScreenOffVolumeKeyController? = null

    
    private val playerInitialized = MutableStateFlow(false)
    private var queueRestored = false

    /** Set once a controller replaced the queue, so a late restore does not undo it. */
    @Volatile
    private var queueTakenOver = false

    /** The queue restored at startup. */
    private var restoredQueue: Queue? = null
    val isPlayerReady: kotlinx.coroutines.flow.StateFlow<Boolean> = playerInitialized.asStateFlow()

    
    private val _playerFlow = MutableStateFlow<ExoPlayer?>(null)
    val playerFlow = _playerFlow.asStateFlow()

    private val playerSilenceProcessors = HashMap<Player, SilenceDetectorAudioProcessor>()
    private val playerDuckProcessors = HashMap<Player, AutomixDuckAudioProcessor>()


    private val instantSilenceSkipEnabled = MutableStateFlow(false)

    private var isAudioEffectSessionOpened = false
    private var loudnessEnhancer: LoudnessEnhancer? = null
    // Holds the outgoing track's enhancer alive through the crossfade so its normalization
    // isn't stripped mid-fade (which would make a heavily-cut track jump louder as it fades).
    private var fadingLoudnessEnhancer: LoudnessEnhancer? = null
    private var lastPresenceToken: String? = null


    private var lastPlaybackSpeed = 1.0f
    private var discordUpdateJob: kotlinx.coroutines.Job? = null

    private var scrobbleManager: ScrobbleManager? = null

    private var listenBrainzEnabled = false
    private var listenBrainzToken = ""
    private var listenBrainzCurrentStartTs: Long = 0L
    private var listenBrainzCurrentMediaId: String? = null

    // Cached playback preferences kept in sync with DataStore.
    private var cachedRepeatMode: Int = REPEAT_MODE_OFF
    private var cachedShuffleEnabled: Boolean = false
    @Volatile
    private var cachedShufflePlaylistFirst: Boolean = false
    private var cachedPreloadEnabled: Boolean = true
    private var cachedPreloadLimit: Int = 1
    private var cachedPreloadLyrics: Boolean = true

    val automixItems = MutableStateFlow<List<MediaItem>>(emptyList())

    
    private var originalQueueSize: Int = 0

    private var consecutivePlaybackErr = 0
    private var retryJob: Job? = null
    private var retryCount = 0
    private var silenceSkipJob: Job? = null

    
    private val songUrlCache = ConcurrentHashMap<String, ResolvedStream>()

    private val preferredAddonCacheLock = Any()
    private val preferredAddonGeneration = java.util.concurrent.atomic.AtomicLong(0L)

    private fun isPreferredAddonGenerationCurrent(generation: Long): Boolean =
        synchronized(preferredAddonCacheLock) { preferredAddonGeneration.get() == generation }

    private fun cacheStreamIfCurrentPreferredAddonGeneration(
        generation: Long,
        cacheKey: String,
        stream: ResolvedStream,
    ): Boolean =
        synchronized(preferredAddonCacheLock) {
            if (preferredAddonGeneration.get() != generation) {
                false
            } else {
                songUrlCache[cacheKey] = stream
                true
            }
        }

    
    private val bypassCacheForQualityChange = mutableSetOf<String>()

    
    /** Throughput the player measured; before any load, an estimate for the network type. */
    private val bandwidthMeter by lazy {
        androidx.media3.exoplayer.upstream.DefaultBandwidthMeter.getSingletonInstance(this)
    }

    /** When playback last stalled on an addon stream: lossless pauses for a while after it. */
    @Volatile private var lastAddonStallAtMs = 0L
    /**
     * When the stream host last answered 429/503. Those mean "too many requests right now", not
     * "this song is broken": the audio is fine and the resolved URL keeps working, so playback
     * waits instead of dropping its cached bytes, and prefetching pauses so it does not keep the
     * host pacing us.
     */
    @Volatile private var lastAddonRateLimitAtMs = 0L
    /** Per-song 429/503 attempts: server pacing must not count as a broken song. */
    private val rateLimitRetryCount = mutableMapOf<String, Int>()
    /** Seeks and track changes rebuffer by design; only stalls after them count. */
    @Volatile private var lastPlaybackJumpAtMs = 0L
    /** Whether the current song has played since it started or was seeked. */
    @Volatile private var readySinceJump = false

    /**
     * Whether the connection can carry an addon's lossless stream now. "Lossless" chosen in the
     * settings always gets it; every other quality, "Auto" included, gets it only while the
     * measured throughput allows it and playback has not stalled on it lately. Otherwise the song
     * plays from YouTube, which needs a fraction of the data.
     */
    /** Songs whose addon stream failed: they play from YouTube for a while. */
    private val addonFallbackUntil = java.util.concurrent.ConcurrentHashMap<String, Long>()

    /**
     * Whether [mediaId] may use the addon at all: not while its host is pacing requests (a 429
     * made the next songs fail too), and not for a song whose addon stream just failed.
     */
    private fun addonAllowedFor(mediaId: String): Boolean {
        if (isRateLimitedRecently()) return false
        val until = addonFallbackUntil[mediaId] ?: return true
        if (until > System.currentTimeMillis()) return false
        addonFallbackUntil.remove(mediaId)
        return true
    }

    private fun isPlayingFromAddon(mediaId: String): Boolean =
        songUrlCache.entries.any { it.key.startsWith("${mediaId}_") && it.value.isFromExtension }

    /**
     * An addon stream failed: play the same song from YouTube, where it was, instead of retrying
     * the addon or giving up. The car showed a source error and stopped here before.
     */
    private fun fallBackToYouTube(mediaId: String, paced: Boolean) {
        android.util.Log.i("ExtensionManager", "Addon stream of $mediaId failed (paced=$paced): playing it from YouTube")
        addonFallbackUntil[mediaId] = System.currentTimeMillis() + ADDON_FALLBACK_MS
        if (paced) lastAddonRateLimitAtMs = System.currentTimeMillis()
        songUrlCache.keys.filter { it.startsWith("${mediaId}_") }.forEach { songUrlCache.remove(it) }
        runCatching { playerCache.removeResource(mediaId) }
        retryJob?.cancel()
        retryJob =
            scope.launch {
                if (!playerInitialized.value) return@launch
                val index = player.currentMediaItemIndex
                if (index == C.INDEX_UNSET || player.currentMediaItem?.mediaId != mediaId) return@launch
                player.seekTo(index, player.currentPosition)
                player.prepare()
                if (player.playWhenReady) player.play()
            }
    }

    private fun losslessFitsNetwork(quality: com.epsilonmusic.app.constants.AudioQuality): Boolean {
        if (quality == com.epsilonmusic.app.constants.AudioQuality.LOSSLESS) return true
        if (System.currentTimeMillis() - lastAddonStallAtMs < ADDON_STALL_COOLDOWN_MS) return false
        return bandwidthMeter.bitrateEstimate >= LOSSLESS_MIN_BITRATE
    }

    /** YouTube's quality for [quality] on the current connection: "Auto" drops on a slow one. */
    private fun youtubeQualityFor(
        quality: com.epsilonmusic.app.constants.AudioQuality
    ): com.epsilonmusic.app.constants.AudioQuality =
        if (
            quality == com.epsilonmusic.app.constants.AudioQuality.AUTO &&
                bandwidthMeter.bitrateEstimate < YOUTUBE_HIGH_MIN_BITRATE
        ) {
            com.epsilonmusic.app.constants.AudioQuality.LOW
        } else {
            quality
        }

    /**
     * The player cache keeps a song's bytes under its media id whichever source they came from.
     * Lossless and YouTube bytes of one song must not mix: cached YouTube bytes kept playing in
     * place of the lossless stream, and a mix of both cannot be decoded. The cache records which
     * source its bytes came from, and they are dropped when the song now plays from the other.
     * Entries older than the record are judged by the format saved for the song. YouTube bytes are
     * also tagged with the quality tier they were fetched at, so a changed quality setting does
     * not keep replaying the old bitrate.
     */
    private fun claimPlayerCache(
        mediaId: String,
        fromAddon: Boolean,
        savedCodec: String?,
        quality: com.epsilonmusic.app.constants.AudioQuality? = null,
    ) {
        val wanted = if (fromAddon) CACHE_SOURCE_ADDON else CACHE_SOURCE_YOUTUBE
        runCatching {
            val tier = if (!fromAddon) quality?.name else null
            val recordedTier =
                if (tier != null) {
                    playerCache.getContentMetadata(mediaId).get(CACHE_QUALITY_KEY, null as String?)
                } else {
                    null
                }
            if (
                tier != null &&
                    isYoutubeCacheStale(recordedTier, tier) &&
                    playerCache.getCachedSpans(mediaId).isNotEmpty()
            ) {
                Timber.tag(TAG).i("Dropping $recordedTier cache of $mediaId: quality is now $tier")
                playerCache.removeResource(mediaId)
            }
            // Bytes cached before the tier was recorded stay untagged: their tier is unknown, so
            // the record must not claim the requested one for them. This runs after the source
            // check, which can empty the cache, so bytes fetched next are tagged.
            fun recordTier() {
                if (tier != null && (recordedTier != null || playerCache.getCachedSpans(mediaId).isEmpty())) {
                    playerCache.applyContentMetadataMutations(
                        mediaId,
                        androidx.media3.datasource.cache.ContentMetadataMutations().set(CACHE_QUALITY_KEY, tier),
                    )
                }
            }
            val recorded =
                playerCache.getContentMetadata(mediaId).get(CACHE_SOURCE_KEY, null as String?)
            val cached = playerCache.getCachedSpans(mediaId).isNotEmpty()
            // A FLAC without a seek table can only be seeked when its length is known: cached bytes
            // stored without it made every seek restart the song.
            if (
                fromAddon &&
                    cached &&
                    androidx.media3.datasource.cache.ContentMetadata.getContentLength(
                        playerCache.getContentMetadata(mediaId)
                    ) == C.LENGTH_UNSET.toLong()
            ) {
                Timber.tag(TAG).i("Dropping cached head of $mediaId: its length is unknown")
                playerCache.removeResource(mediaId)
            } else if (recorded == wanted) {
                recordTier()
                return
            }
            val previous =
                recorded
                    ?: savedCodec?.let {
                        if (it.equals("flac", true) || it.equals("alac", true)) CACHE_SOURCE_ADDON
                        else CACHE_SOURCE_YOUTUBE
                    }
            if (cached && previous != wanted && playerCache.getCachedSpans(mediaId).isNotEmpty()) {
                Timber.tag(TAG).i("Dropping $previous cache of $mediaId: it now plays from $wanted")
                playerCache.removeResource(mediaId)
            }
            playerCache.applyContentMetadataMutations(
                mediaId,
                androidx.media3.datasource.cache.ContentMetadataMutations().set(CACHE_SOURCE_KEY, wanted),
            )
            recordTier()
        }.onFailure { Timber.tag(TAG).w(it, "Could not mark the cache source of $mediaId") }
    }

    private var currentMediaIdRetryCount = mutableMapOf<String, Int>()
    private val MAX_RETRY_PER_SONG = 3
    private val RETRY_DELAY_MS = 1000L

    
    private val recentlyFailedSongs = mutableSetOf<String>()
    private var failedSongsClearJob: Job? = null

    
    var castConnectionHandler: CastConnectionHandler? = null
        private set

    private val screenStateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    screenOffVolumeKeyController?.update(
                        playWhenReady = player.playWhenReady,
                        playbackState = player.playbackState,
                    )
                    if (!player.isPlaying) {
                        scope.launch(Dispatchers.IO) {
                            DiscordPresenceManager.stop()
                        }
                    }
                }
                Intent.ACTION_SCREEN_ON -> {
                    screenOffVolumeKeyController?.update(
                        playWhenReady = player.playWhenReady,
                        playbackState = player.playbackState,
                    )
                    if (player.isPlaying) {
                        scope.launch {
                            currentSong.value?.let { song ->
                                ensurePresenceManager()
                            }
                        }
                    }
                }
            }
        }
    }

    private val audioDeviceCallback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
            super.onAudioDevicesAdded(addedDevices)
            val hasBluetooth = addedDevices?.any {
                it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                it.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO
            } == true

            if (hasBluetooth) {
                if (dataStore.get(ResumeOnBluetoothConnectKey, false)) {
                    if (player.playbackState == Player.STATE_READY && !player.isPlaying) {
                        player.play()
                    }
                }
            }
        }
    }

    override fun startForegroundService(service: Intent): android.content.ComponentName? {
        return try {
            super.startForegroundService(service)
        } catch (e: Exception) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && e is android.app.ForegroundServiceStartNotAllowedException) {
                Timber.e(e, "Suppressed ForegroundServiceStartNotAllowedException in MusicService")
                null
            } else {
                throw e
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        isRunning = true
        instanceRef = java.lang.ref.WeakReference(this)

        
        // Workaround for ForegroundServiceStartNotAllowedException
        setListener(object : Listener {
            override fun onForegroundServiceStartNotAllowedException() {
                Timber.tag(TAG).e("ForegroundServiceStartNotAllowedException caught by MediaSessionService listener")
                reportException(Exception("ForegroundServiceStartNotAllowedException caught by MediaSessionService listener"))
            }
        })
        
        playerInitialized.value = false

        scrobbleManager = ScrobbleManager(scope)

        scope.launch {
            dataStore.data.map { (try { it[EnableLastFMScrobblingKey] } catch(e: Exception) { null }) ?: false }.distinctUntilChanged().collect {
                scrobbleManager?.enableScrobbling = it
            }
        }
        scope.launch {
            dataStore.data.map { (try { it[LastFMUseNowPlaying] } catch(e: Exception) { null }) ?: false }.distinctUntilChanged().collect {
                scrobbleManager?.useNowPlaying = it
            }
        }
        scope.launch {
            dataStore.data.map { (try { it[LastFMUseSendLikes] } catch(e: Exception) { null }) ?: false }.distinctUntilChanged().collect {
                scrobbleManager?.useSendLikes = it
            }
        }
        scope.launch {
            dataStore.data.map { (try { it[LastFMSessionKey] } catch(e: Exception) { null }) }.distinctUntilChanged().collect { sessionKey ->
                com.epsilonmusic.app.utils.lastfm.LastFM.sessionKey = sessionKey
            }
        }        
        

        try {
            val nm = getSystemService(NotificationManager::class.java)
            nm?.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    getString(R.string.music_player),
                    NotificationManager.IMPORTANCE_LOW
                )
            )
        } catch (e: Exception) {
            Timber.tag(TAG).e(e, "Failed to create notification channel")
            reportException(e)
        }

        setMediaNotificationProvider(
            EpsilonNotificationProvider(
                this,
                { NOTIFICATION_ID },
                CHANNEL_ID,
                R.string.music_player
            )
                .apply {
                    setSmallIcon(R.drawable.ic_launcher_nobg)
                },
        )
        player = createExoPlayer()
        player.addListener(this@MusicService)
        sleepTimer = SleepTimer(scope, player)
        player.addListener(sleepTimer)
        playerInitialized.value = true
        Timber.tag(TAG).d("Player successfully initialized")

        audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        abandonAudioFocus()
        setupAudioFocusRequest()

        mediaLibrarySessionCallback.apply {
            toggleLike = ::toggleLike
            toggleStartRadio = ::toggleStartRadio
            toggleLibrary = ::toggleLibrary
            onAutomotiveConnected = { prefetchQueueArtwork() }
        }
        mediaSession =
            MediaLibrarySession
                .Builder(
                this,
                SessionArtworkPlayer(
                    this,
                    player,
                    sessionLyricInfo,
                    ::runWithSkipFade,
                    ::settlePendingSkip,
                ),
                mediaLibrarySessionCallback,
            )
                .setSessionActivity(
                    PendingIntent.getActivity(
                        this,
                        0,
                        Intent(this, MainActivity::class.java),
                        PendingIntent.FLAG_IMMUTABLE,
                    ),
                ).setBitmapLoader(sessionBitmapLoader)
                .build()
        screenOffVolumeKeyController =
            ScreenOffVolumeKeyController(
                context = this,
                audioManager = audioManager,
                isPlaybackRequested = { player.playWhenReady },
                onPlayRequested = { player.play() },
                onPauseRequested = { player.pause() },
                onNextTrack = { player.seekToNext() },
                onPreviousTrack = { player.seekToPrevious() },
                onLongPressPreviousTrack = { player.seekToPreviousMediaItem() },
                onFastForwardRequested = { player.seekForward() },
                onRewindRequested = { player.seekBack() },
                onStopRequested = { player.stop() },
            )
        scope.launch {
            dataStore.data
                .map { it[ScreenOffVolumeKeyControlsKey] ?: true }
                .distinctUntilChanged()
                .collect { screenOffVolumeKeyController?.setUserEnabled(it) }
        }
        player.repeatMode = dataStore.get(RepeatModeKey, REPEAT_MODE_OFF)

        
        if (dataStore.get(RememberShuffleAndRepeatKey, true)) {
            player.shuffleModeEnabled = dataStore.get(ShuffleModeKey, false)
        }

        
        val sessionToken = SessionToken(this, ComponentName(this, MusicService::class.java))
        val controllerFuture = MediaController.Builder(this, sessionToken).buildAsync()
        controllerFuture.addListener({ controllerFuture.get() }, MoreExecutors.directExecutor())

        connectivityManager = getSystemService()!!
        connectivityObserver = NetworkConnectivityObserver(this)

        val screenStateFilter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
        }
        registerReceiver(screenStateReceiver, screenStateFilter)

        audioManager.registerAudioDeviceCallback(audioDeviceCallback, null)

        audioQuality = getEffectiveAudioQuality()
        ipVersion = dataStore.get(IpVersionKey).toEnum(IpVersion.AUTO)
        playerVolume = MutableStateFlow(restorePlayerVolume(dataStore.get(PlayerVolumeKey, 1f)))

        
        initializeCast()

        
        scope.launch {
            eqProfileRepository.activeProfile.collect { profile ->
                if (profile != null) {
                    val result = equalizerService.applyProfile(profile)
                    if (result.isSuccess && player.playbackState == Player.STATE_READY && player.isPlaying) {
                        
                        
                        
                        player.seekTo(player.currentPosition)
                    }
                } else {
                    equalizerService.disable()
                    if (player.playbackState == Player.STATE_READY && player.isPlaying) {
                        player.seekTo(player.currentPosition)
                    }
                }
            }
        }

        scope.launch {
            connectivityObserver.networkStatus.collect { isConnected ->
                isNetworkConnected.value = isConnected
                if (isConnected && waitingForNetworkConnection.value) {
                    triggerRetry()
                }
                
                if (isConnected && player.isPlaying) {
                    val mediaId = player.currentMetadata?.id
                    if (mediaId != null) {
                        database.song(mediaId).first()?.let { song ->
                            ensurePresenceManager()
                        }
                    }
                }
            }
        }

        
        scope.launch {
            dataStore.data
                .map { 
                    val listenBrainz = it[com.epsilonmusic.app.constants.ListenBrainzEnabledKey] ?: false
                    val dataSaver = it[com.epsilonmusic.app.constants.DataSaverEnabledKey] ?: false
                    if (dataSaver) false else listenBrainz
                }
                .distinctUntilChanged()
                .collect { listenBrainzEnabled = it }
        }

        scope.launch {
            dataStore.data
                .map { it[com.epsilonmusic.app.constants.ListenBrainzTokenKey] ?: "" }
                .distinctUntilChanged()
                .collect { listenBrainzToken = it }
        }

        var isFirstPreferredAddonEmit = true
    scope.launch {
        dataStore.data
            .map { (try { it[PreferredAudioAddonIdKey] } catch(e: Exception) { null }).orEmpty() }
            .distinctUntilChanged()
            .collect {
                if (isFirstPreferredAddonEmit) {
                    isFirstPreferredAddonEmit = false
                    return@collect
                }

                // Invalidate resolutions started with the previous audio source.
                // Include every queued item because player-cache bytes can outlive URL entries.
                preloadJob?.cancel()
                val mediaItem = player.currentMediaItem
                val cachedMediaIds = synchronized(preferredAddonCacheLock) {
                    val ids = songUrlCache.keys
                        .map { it.substringBeforeLast("_") }
                        .toMutableSet()
                    preferredAddonGeneration.incrementAndGet()
                    songUrlCache.clear()
                    ids
                }
                (0 until player.mediaItemCount).mapTo(cachedMediaIds) {
                    player.getMediaItemAt(it).mediaId
                }
                mediaItem?.mediaId?.let(cachedMediaIds::add)
                cachedMediaIds.forEach { cachedMediaId ->
                    runCatching { playerCache.removeResource(cachedMediaId) }
                        .onFailure {
                            Timber.tag(TAG).w(it, "Could not clear cached audio for %s", cachedMediaId)
                        }
                }

                val currentIndex = player.currentMediaItemIndex
                if (mediaItem != null && currentIndex != C.INDEX_UNSET) {
                    val currentPosition = player.currentPosition
                    val wasPlaying = player.playWhenReady
                    player.stop()
                    player.seekTo(currentIndex, currentPosition)
                    player.prepare()
                    player.playWhenReady = wasPlaying
                }

                preloadUpcomingItems()
            }
    }

    var isFirstQualityEmit = true
        scope.launch {
            dataStore.data
                .map { getEffectiveAudioQuality() }
                .distinctUntilChanged()
                .collect { newQuality ->
                    val oldQuality = audioQuality
                    audioQuality = newQuality

                    
                    if (isFirstQualityEmit) {
                        isFirstQualityEmit = false
                        Timber.tag("MusicService").i("QUALITY INIT: $newQuality")
                        return@collect
                    }

                    Timber.tag("MusicService").i("QUALITY CHANGED: $oldQuality -> $newQuality")

                    Timber.tag("MusicService").i("QUALITY CHANGED: $oldQuality -> $newQuality. Will take effect starting from the next song.")

                    // Clear cache for upcoming songs so they fetch the new quality, keeping the currently playing track's URL cache entry intact.
                    synchronized(preferredAddonCacheLock) {
                        val currentMediaId = player.currentMediaItem?.mediaId
                        val currentCachedEntry = currentMediaId?.let { mediaId ->
                            songUrlCache.filter { it.key.startsWith("${mediaId}_") }
                        }
                        songUrlCache.clear()
                        if (currentCachedEntry != null) {
                            songUrlCache.putAll(currentCachedEntry)
                        }
                    }

                    // Re-trigger prefetch to fetch the next songs in the new quality
                    preloadUpcomingItems()
                }
        }

        
        scope.launch {
            dataStore.data
                .map { (try { it[IpVersionKey] } catch(e: Exception) { null })?.toEnum(IpVersion.AUTO) ?: IpVersion.AUTO }
                .distinctUntilChanged()
                .collect { newIpVersion ->
                    val oldIpVersion = ipVersion
                    ipVersion = newIpVersion

                    if (isFirstQualityEmit) return@collect

                    Timber.tag("MusicService").i("IP VERSION CHANGED: $oldIpVersion -> $newIpVersion")

                    
                    val mediaId = player.currentMediaItem?.mediaId ?: return@collect
                    val currentPosition = player.currentPosition
                    val currentIndex = player.currentMediaItemIndex
                    val wasPlaying = player.isPlaying

                    
                    songUrlCache.remove("${mediaId}_${audioQuality.name}")

                    
                    player.stop()
                    player.seekTo(currentIndex, currentPosition)
                    player.prepare()
                    if (wasPlaying) {
                        player.play()
                    }
                }
        }

        combine(playerVolume, isMuted) { volume, muted ->
            if (muted) 0f else volume
        }.collectLatest(scope) {
            player.volume = it
        }

        dataStore.data
            .map { (try { it[CrossfadeManualSkipKey] } catch (e: Exception) { null }) ?: false }
            .distinctUntilChanged()
            .collect(scope) { crossfadeManualSkip = it }



        currentSong.debounce(1000).collect(scope) { song ->
            updateNotification()
            updateWidgetUI(player.isPlaying)
        }

        combine(
            currentMediaMetadata.distinctUntilChangedBy { it?.id },
            dataStore.data.map { 
                val showLyrics = (try { it[ShowLyricsKey] } catch(e: Exception) { null }) ?: false
                val dataSaver = it[com.epsilonmusic.app.constants.DataSaverEnabledKey] ?: false
                if (dataSaver) false else showLyrics
            }.distinctUntilChanged(),
        ) { mediaMetadata, showLyrics ->
            mediaMetadata to showLyrics
        }.collectLatest(scope) { (mediaMetadata, showLyrics) ->
            if (showLyrics && mediaMetadata != null && database.lyrics(mediaMetadata.id)
                    .first() == null
            ) {
                val lyricsWithProvider = lyricsHelper.getLyrics(mediaMetadata)
                database.query {
                    upsert(
                        LyricsEntity(
                            id = mediaMetadata.id,
                            lyrics = lyricsWithProvider.lyrics ?: "",
                            provider = lyricsWithProvider.providerName,
                        ),
                    )
                }
            }
        }

        // ColorOS / OxygenOS lock-screen and AOD lyrics: publish the current song's synced
        // lyrics as MediaMetadata["lyricInfo"] on the session. Other systems ignore it.
        currentMediaMetadata
            .distinctUntilChangedBy { it?.id }
            .flatMapLatest { metadata ->
                if (metadata == null) {
                    flowOf<Pair<com.epsilonmusic.app.models.MediaMetadata?, String?>>(null to null)
                } else {
                    database.lyrics(metadata.id).map { metadata to it?.lyrics }.distinctUntilChanged()
                }
            }
            .collectLatest(scope) { (metadata, lyrics) ->
                if (metadata == null) return@collectLatest
                val generation = sessionLyricInfo.generationFor(metadata.id)
                val json =
                    withContext(Dispatchers.Default) {
                        OplusLyricInfo.build(
                            packageName = packageName,
                            songId = metadata.id,
                            title = metadata.title,
                            artist = metadata.artists.joinToString { it.name },
                            durationSec = metadata.duration,
                            lyrics = lyrics,
                            generation = generation,
                        )
                    }
                if (sessionLyricInfo.set(metadata.id, json) && ::mediaSession.isInitialized) {
                    (mediaSession.player as? SessionArtworkPlayer)?.onLyricInfoChanged()
                }
            }

        dataStore.data
            .map { ((try { it[SkipSilenceKey] } catch(e: Exception) { null }) ?: false) to ((try { it[SkipSilenceInstantKey] } catch(e: Exception) { null }) ?: false) }
            .distinctUntilChanged()
            .collectLatest(scope) { (skipSilence, instantSkip) ->
                player.skipSilenceEnabled = skipSilence
                secondaryPlayer?.skipSilenceEnabled = skipSilence

                val enableInstant = skipSilence && instantSkip
                instantSilenceSkipEnabled.value = enableInstant

                playerSilenceProcessors.values.forEach { processor ->
                    processor.instantModeEnabled = enableInstant
                    if (!enableInstant) {
                        processor.resetTracking()
                    }
                }

                if (!enableInstant) {
                    silenceSkipJob?.cancel()
                }
            }

        combine(
            currentFormat,
            dataStore.data
                .map { (try { it[AudioNormalizationKey] } catch(e: Exception) { null }) ?: true }
                .distinctUntilChanged(),
            dataStore.data
                .map { (try { it[AudioLoudnessPresetKey] } catch(e: Exception) { null }) }
                .distinctUntilChanged(),
        ) { format, normalizeAudio, loudnessPreset ->
            Triple(format, normalizeAudio, loudnessPreset)
        }.collectLatest(scope) { _ -> setupLoudnessEnhancer()}

        combine(
            dataStore.data.map { (try { it[AudioOffload] } catch(e: Exception) { null }) ?: false },
            dataStore.data.map { (try { it[CrossfadeEnabledKey] } catch(e: Exception) { null }) ?: false }
        ) { offloadPref, crossfadeEnabled ->
             
             if (crossfadeEnabled) false else offloadPref
        }.distinctUntilChanged()
        .collectLatest(scope) { useOffload ->
             player.setOffloadEnabled(useOffload)
             secondaryPlayer?.setOffloadEnabled(useOffload)
        }



        combine(
            dataStore.data.map { prefs ->
                val baseDuration = prefs[CrossfadeDurationKey] ?: 5f
                val lengthName = prefs[CrossmixLengthKey] ?: CrossmixLength.MEDIUM.name
                val length =
                    runCatching { CrossmixLength.valueOf(lengthName) }.getOrDefault(CrossmixLength.MEDIUM)
                Triple(
                    prefs[CrossfadeEnabledKey] ?: false,
                    CrossmixPlanner.effectiveDurationMs(baseDuration, length) / 1000f,
                    prefs[CrossfadeGaplessKey] ?: true
                )
            },
            listenTogetherManager.roomState
        ) { (enabled, duration, gapless), roomState ->
            
            Triple(enabled && roomState == null, duration, gapless)
        }
            .distinctUntilChanged()
            .collect(scope) { (enabled, duration, gapless) ->
                crossfadeEnabled = enabled
                crossfadeDuration = duration * 1000f
                crossfadeGapless = gapless
                if (enabled) {
                    prepareAutomixForCurrentPair()
                    scheduleCrossfade()
                } else {
                    crossfadeTriggerJob?.cancel()
                    crossfadeTriggerJob = null
                    automixDebugInfo.value = null
                }
            }

        dataStore.data
            .map { (try { it[AutomixCrossfadeKey] } catch(e: Exception) { null }) ?: false }
            .distinctUntilChanged()
            .collect(scope) {
                automixEnabled = it
                if (it) {
                    prepareAutomixForCurrentPair()
                    scheduleCrossfade()
                } else {
                    crossfadeTriggerJob?.cancel()
                    crossfadeTriggerJob = null
                    activeAutomixPlan = null
                    automixDebugInfo.value = null
                    scheduleCrossfade()
                }
            }

        // Keep cached preferences in sync so Player.Listener callbacks can read
        // them without blocking the main thread.
        dataStore.data
            .map { (try { it[RepeatModeKey] } catch(e: Exception) { null }) ?: REPEAT_MODE_OFF }
            .distinctUntilChanged()
            .collect(scope) { cachedRepeatMode = it }

        dataStore.data
            .map { (try { it[ShuffleModeKey] } catch(e: Exception) { null }) ?: false }
            .distinctUntilChanged()
            .collect(scope) { cachedShuffleEnabled = it }

        // Cache ShufflePlaylistFirstKey so that the 7+ sites that need this value
        // (applyShuffleOrder calls in startCrossfade, prepareNext, automix lookahead, etc.)
        // can read it without `runBlocking { dataStore.get(...) }` on the Main thread.
        dataStore.data
            .map { (try { it[ShufflePlaylistFirstKey] } catch(e: Exception) { null }) ?: false }
            .distinctUntilChanged()
            .collect(scope) { cachedShufflePlaylistFirst = it }

        dataStore.data
            .map { 
                val preload = (try { it[PreloadNextSongEnabledKey] } catch(e: Exception) { null }) ?: true
                val dataSaver = it[com.epsilonmusic.app.constants.DataSaverEnabledKey] ?: false
                if (dataSaver) false else preload
            }
            .distinctUntilChanged()
            .collect(scope) { cachedPreloadEnabled = it }

        dataStore.data
            .map { (try { it[PreloadNextSongLimitKey] } catch(e: Exception) { null }) ?: 1 }
            .distinctUntilChanged()
            .collect(scope) { cachedPreloadLimit = it }

        dataStore.data
            .map { (try { it[PreloadLyricsEnabledKey] } catch(e: Exception) { null }) ?: true }
            .distinctUntilChanged()
            .collect(scope) { cachedPreloadLyrics = it }


        if (dataStore.get(PersistentQueueKey, true)) {
            val queueFile = filesDir.resolve(PERSISTENT_QUEUE_FILE)
            if (queueFile.exists()) {
                runCatching {
                    queueFile.inputStream().use { fis ->
                        ObjectInputStream(fis).use { oos ->
                            oos.readObject() as PersistQueue
                        }
                    }
                }.onSuccess { queue ->
                    runCatching {
                        
                        val restoredQueue = queue.toQueue()
                        this@MusicService.restoredQueue = restoredQueue

                        scope.launch {
                            playerInitialized.first { it }
                            if (isActive && !queueTakenOver) {
                                playQueue(
                                    queue = restoredQueue,
                                    playWhenReady = false,
                                    restoredShuffledIndices = queue.shuffledIndices,
                                )
                            }
                            queueRestored = true
                        }
                    }.onFailure { error ->
                        Timber.tag(TAG).w(error, "Failed to restore persisted queue, clearing data")
                        clearPersistedQueueFiles()
                        queueRestored = true
                    }
                }.onFailure { error ->
                    Timber.tag(TAG).w(error, "Failed to read persisted queue, clearing data")
                    clearPersistedQueueFiles()
                    queueRestored = true
                }
            } else {
                queueRestored = true
            }

            val automixFile = filesDir.resolve(PERSISTENT_AUTOMIX_FILE)
            if (automixFile.exists()) {
                runCatching {
                    automixFile.inputStream().use { fis ->
                        ObjectInputStream(fis).use { oos ->
                            oos.readObject() as PersistQueue
                        }
                    }
                }.onSuccess { queue ->
                    runCatching {
                        automixItems.value = queue.items.map { it.toMediaItem() }
                    }.onFailure { error ->
                        Timber.tag(TAG).w(error, "Failed to restore automix queue, clearing data")
                        clearPersistedQueueFiles()
                    }
                }.onFailure { error ->
                    Timber.tag(TAG).w(error, "Failed to read automix queue, clearing data")
                    clearPersistedQueueFiles()
                }
            }

            
            val playerStateFile = filesDir.resolve(PERSISTENT_PLAYER_STATE_FILE)
            if (playerStateFile.exists()) {
                runCatching {
                    playerStateFile.inputStream().use { fis ->
                        ObjectInputStream(fis).use { oos ->
                            oos.readObject() as PersistPlayerState
                        }
                    }
                }.onSuccess { playerState ->
                    
                    scope.launch {
                        delay(1000) 
                        
                        
                        
                        playerVolume.value = restorePlayerVolume(playerState.volume)

                        
                        if (playerState.currentMediaItemIndex < player.mediaItemCount) {
                            player.seekTo(playerState.currentMediaItemIndex, playerState.currentPosition)
                        }
                    }
                }.onFailure { error ->
                    Timber.tag(TAG).w(error, "Failed to read player state, clearing data")
                    clearPersistedQueueFiles()
                }
            }
        } else {
            queueRestored = true
        }

        
        scope.launch {
            while (isActive) {
                delay(30.seconds)
                if (dataStore.get(PersistentQueueKey, true)) {
                    saveQueueToDisk()
                }
            }
        }

        
        scope.launch {
            while (isActive) {
                delay(10.seconds)
                if (dataStore.get(PersistentQueueKey, true) && player.isPlaying) {
                    saveQueueToDisk()
                }
            }
        }
    }

    /** Waits for the saved queue to be back in the player, within a bound. */
    internal suspend fun awaitQueueRestored() {
        withTimeoutOrNull(QUEUE_RESTORE_WAIT_MS) { while (!queueRestored) delay(100) }
    }

    /**
     * A controller (Android Auto, a voice request) is about to set its own items: the app's queue
     * no longer owns the player, so it must not append its next pages to them.
     */
    internal fun releaseQueueToSession() {
        queueTakenOver = true
        // Songs picked to follow the previous queue: kept, one of them landed right after a song
        // just searched for, before its own radio.
        automixItems.value = emptyList()
        currentQueue = EmptyQueue
    }

    /**
     * The queue a controller's items came from, such as a mix started from Android Auto: its next
     * pages then follow those items, as they do for a queue started in the app. Called after
     * [releaseQueueToSession].
     */
    internal fun adoptSessionQueue(queue: Queue) {
        currentQueue = queue
    }

    internal suspend fun warmArtwork(artworkUri: android.net.Uri?) {
        if (artworkUri == null) return
        withTimeoutOrNull(ARTWORK_WARM_TIMEOUT_MS) {
            runCatching { sessionBitmapLoader.loadBitmap(artworkUri).await() }
        }
    }

    private fun createExoPlayer(): ExoPlayer {
        val eqProcessor = CustomEqualizerAudioProcessor()
        equalizerService.addAudioProcessor(eqProcessor)

        val duckProcessor = AutomixDuckAudioProcessor()

        val silenceProcessor = SilenceDetectorAudioProcessor { handleLongSilenceDetected() }

        
        runBlocking {
            val skipSilence = dataStore.get(SkipSilenceKey, false)
            val instantSkip = dataStore.get(SkipSilenceInstantKey, false)
            silenceProcessor.instantModeEnabled = skipSilence && instantSkip
        }

        val player = ExoPlayer.Builder(this)
            .setMediaSourceFactory(createMediaSourceFactory())
            .setRenderersFactory(createRenderersFactory(eqProcessor, silenceProcessor, duckProcessor))
            .setLoadControl(
                DefaultLoadControl.Builder()
                    .setBufferDurationsMs(50_000, 50_000, 500, 1_000)
                    .build()
            )
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .build(),
                // handleAudioFocus = false
                //
                // IMPORTANT: keep this `false`. The app has its own manual
                // AudioFocusRequest management (see setupAudioFocusRequest(),
                // requestAudioFocus(), handleAudioFocusChange() below) which
                // predates this Builder call and does the same job — but with
                // extra logic for ducking, wifi-lock, EQ session, etc.
                //
                // A previous commit (906c2da) changed this to `true` to fix
                // the volume-key routing issue. That fixed the volume keys but
                // caused songs to auto-pause: when both ExoPlayer's internal
                // focus listener AND the manual handleAudioFocusChange() fire
                // for the same transient focus event (e.g. a notification sound,
                // a brief audio device change, or a BT reconnection), they
                // race each other — ExoPlayer pauses the player, the manual
                // callback sets wasPlayingBeforeAudioFocusLoss=true, and on
                // focus gain the 300 ms-delayed player.play() races with
                // ExoPlayer's own resume, causing a pause/play loop.
                //
                // The volume-key routing is now handled by the
                // `volumeControlStream = STREAM_MUSIC` set in
                // MainActivity.onCreate() (see commit 906c2da), which routes
                // volume-key presses to STREAM_MUSIC without needing
                // ExoPlayer's audio focus to be engaged.
                false,
            )
            .setSeekBackIncrementMs(5000)
            .setSeekForwardIncrementMs(5000)
            .setDeviceVolumeControlEnabled(true)
            .build()

        playerSilenceProcessors[player] = silenceProcessor
        playerDuckProcessors[player] = duckProcessor

        player.apply {
                runBlocking {
                    val offload = dataStore.get(AudioOffload, false)
                    val crossfade = dataStore.get(CrossfadeEnabledKey, false)
                    setOffloadEnabled(if (crossfade) false else offload)
                    skipSilenceEnabled = dataStore.get(SkipSilenceKey, false)
                }
                addAnalyticsListener(PlaybackStatsListener(false, this@MusicService))

                
            }
        _playerFlow.value = player
        return player
    }

    private fun setupAudioFocusRequest() {
        audioFocusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(
                android.media.AudioAttributes.Builder()
                    .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                    .setContentType(android.media.AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            .setOnAudioFocusChangeListener { focusChange ->
                handleAudioFocusChange(focusChange)
            }
            .setAcceptsDelayedFocusGain(true)
            .build()
    }

    private fun handleAudioFocusChange(focusChange: Int) {
        when (focusChange) {

            AudioManager.AUDIOFOCUS_GAIN,
            AudioManager.AUDIOFOCUS_GAIN_TRANSIENT -> {
                hasAudioFocus = true

                if (wasPlayingBeforeAudioFocusLoss && !player.isPlaying && !reentrantFocusGain) {
                    reentrantFocusGain = true
                    scope.launch {
                        delay(300)
                        if (hasAudioFocus && wasPlayingBeforeAudioFocusLoss && !player.isPlaying) {
                            
                            if (castConnectionHandler?.isCasting?.value != true) {
                                player.play()
                            }
                            wasPlayingBeforeAudioFocusLoss = false
                        }
                        reentrantFocusGain = false
                    }
                }

                player.volume = if (isMuted.value) 0f else playerVolume.value
                lastAudioFocusState = focusChange
            }

            AudioManager.AUDIOFOCUS_LOSS -> {
                hasAudioFocus = false
                wasPlayingBeforeAudioFocusLoss = player.isPlaying
                if (player.isPlaying) {
                    player.pause()
                }
                abandonAudioFocus()
                lastAudioFocusState = focusChange
            }

            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                hasAudioFocus = false
                wasPlayingBeforeAudioFocusLoss = player.isPlaying
                if (player.isPlaying) {
                    player.pause()
                }
                lastAudioFocusState = focusChange
            }

            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                // Duck-only: lower volume but DO NOT pause. Previously this called
                // player.pause() via wasPlayingBeforeAudioFocusLoss path, which caused
                // the user-reported "songs automatically pause" issue whenever a brief
                // duck-eligible event fired (e.g., a notification sound playing, a
                // brief system audio event). Ducking is the correct Android behavior
                // here — pause is reserved for genuine LOSS_TRANSIENT.
                hasAudioFocus = false
                wasPlayingBeforeAudioFocusLoss = false  // do NOT auto-resume from a duck
                if (player.isPlaying) {
                    player.volume = if (isMuted.value) 0f else (playerVolume.value * 0.2f)
                }
                lastAudioFocusState = focusChange
            }

            AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK -> {
                hasAudioFocus = true
                player.volume = if (isMuted.value) 0f else playerVolume.value
                lastAudioFocusState = focusChange
            }
        }
    }

    private fun requestAudioFocus(): Boolean {
        if (hasAudioFocus) return true

        audioFocusRequest?.let { request ->
            val result = audioManager.requestAudioFocus(request)
            hasAudioFocus = result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
            return hasAudioFocus
        }
        return false
    }

    private fun abandonAudioFocus() {
        if (hasAudioFocus) {
            audioFocusRequest?.let { request ->
                audioManager.abandonAudioFocusRequest(request)
                hasAudioFocus = false
            }
        }
    }

    /**
     * Acquires a high-performance Wi-Fi lock when playback starts.
     *
     * WIFI_MODE_FULL_HIGH_PERF tells the system to keep the Wi-Fi chip fully
     * active with minimal latency — disabling power-saving sleep cycles.
     * This is called every time [player.isPlaying] becomes true.
     */
    private fun acquireWifiLock() {
        if (wifiLock == null) {
            val wifiManager = applicationContext.getSystemService(android.net.wifi.WifiManager::class.java)
            wifiLock = wifiManager?.createWifiLock(
                android.net.wifi.WifiManager.WIFI_MODE_FULL_HIGH_PERF,
                "epsilon_music:wifi_lock"
            )
        }
        if (wifiLock?.isHeld == false) {
            wifiLock?.acquire()
            Timber.tag(TAG).d("Wi-Fi lock acquired")
        }
    }

    /**
     * Releases the Wi-Fi lock when playback is paused, stopped, or the service is destroyed.
     *
     * Releasing the lock allows the device to return to normal Wi-Fi power-saving
     * behaviour, preserving battery when music is not playing.
     */
    private fun releaseWifiLock() {
        if (wifiLock?.isHeld == true) {
            wifiLock?.release()
            Timber.tag(TAG).d("Wi-Fi lock released")
        }
    }

    private fun clearPersistedQueueFiles() {
        runCatching { filesDir.resolve(PERSISTENT_QUEUE_FILE).delete() }
        runCatching { filesDir.resolve(PERSISTENT_AUTOMIX_FILE).delete() }
        runCatching { filesDir.resolve(PERSISTENT_PLAYER_STATE_FILE).delete() }
    }

    fun hasAudioFocusForPlayback(): Boolean {
        return hasAudioFocus
    }

    private fun waitOnNetworkError() {
        if (waitingForNetworkConnection.value) return

        
        if (retryCount >= MAX_RETRY_COUNT) {
            Timber.tag(TAG).w("Max retry count ($MAX_RETRY_COUNT) reached, stopping playback")
            stopOnError()
            retryCount = 0
            return
        }

        waitingForNetworkConnection.value = true

        
        retryJob?.cancel()
        retryJob = scope.launch {
            
            val delayMs = minOf(3000L * (1 shl retryCount), 30000L)
            Timber.tag(TAG).d("Waiting ${delayMs}ms before retry attempt ${retryCount + 1}/$MAX_RETRY_COUNT")
            delay(delayMs)

            if (isNetworkConnected.value && waitingForNetworkConnection.value) {
                retryCount++
                triggerRetry()
            }
        }
    }

    private fun triggerRetry() {
        waitingForNetworkConnection.value = false
        retryJob?.cancel()

        if (player.currentMediaItem != null) {
            
            
            if (retryCount > 3) {
                Timber.tag(TAG).d("Retry count > 3, attempting to refresh stream URL")
                val currentPosition = player.currentPosition
                player.seekTo(player.currentMediaItemIndex, currentPosition)
            }
            player.prepare()
            
            
        }
    }

    private fun skipOnError() {
        
        consecutivePlaybackErr += 2
        val nextWindowIndex = player.nextMediaItemIndex

        if (consecutivePlaybackErr <= MAX_CONSECUTIVE_ERR && nextWindowIndex != C.INDEX_UNSET) {
            player.seekTo(nextWindowIndex, C.TIME_UNSET)
            player.prepare()
            
            if (castConnectionHandler?.isCasting?.value != true) {
                player.play()
            }
            return
        }

        player.pause()
        consecutivePlaybackErr = 0
    }

    private fun stopOnError() {
        player.pause()
    }

    private fun updateNotification() {
        mediaSession.setCustomLayout(
            listOf(
                CommandButton
                    .Builder()
                    .setDisplayName(
                        getString(
                            if (currentSong.value?.song?.liked ==
                                true
                            ) {
                                R.string.action_remove_like
                            } else {
                                R.string.action_like
                            },
                        ),
                    )
                    .setIconResId(if (currentSong.value?.song?.liked == true) R.drawable.ic_heart else R.drawable.ic_heart_outline)
                    .setSessionCommand(CommandToggleLike)
                    .setEnabled(currentSong.value != null)
                    .build(),
                CommandButton
                    .Builder()
                    .setDisplayName(
                        getString(
                            when (player.repeatMode) {
                                REPEAT_MODE_OFF -> R.string.repeat_mode_off
                                REPEAT_MODE_ONE -> R.string.repeat_mode_one
                                REPEAT_MODE_ALL -> R.string.repeat_mode_all
                                else -> throw IllegalStateException()
                            },
                        ),
                    ).setIconResId(
                        when (player.repeatMode) {
                            REPEAT_MODE_OFF -> R.drawable.repeat
                            REPEAT_MODE_ONE -> R.drawable.repeat_one_on
                            REPEAT_MODE_ALL -> R.drawable.repeat_on
                            else -> throw IllegalStateException()
                        },
                    ).setSessionCommand(CommandToggleRepeatMode)
                    .build(),
                CommandButton
                    .Builder()
                    .setDisplayName(getString(if (player.shuffleModeEnabled) R.string.action_shuffle_off else R.string.action_shuffle_on))
                    .setIconResId(if (player.shuffleModeEnabled) R.drawable.shuffle_on else R.drawable.shuffle)
                    .setSessionCommand(CommandToggleShuffle)
                    .build(),
                CommandButton.Builder()
                    .setDisplayName(getString(R.string.start_radio))
                    .setIconResId(R.drawable.radio)
                    .setSessionCommand(CommandToggleStartRadio)
                    .setEnabled(currentSong.value != null)
                    .build(),
            ),
        )
    }

    private suspend fun recoverSong(
        mediaId: String,
        playbackData: YTPlayerUtils.PlaybackData? = null,
        isOfflinePlayback: Boolean = false
    ) {
        val song = database.song(mediaId).first()
        val mediaMetadata = withContext(Dispatchers.Main) {
            player.findNextMediaItemById(mediaId)?.metadata
        } ?: return
        val duration = song?.song?.duration?.takeIf { it != -1 }
            ?: mediaMetadata.duration.takeIf { it != -1 }
            ?: if (isOfflinePlayback) -1 else (playbackData?.videoDetails ?: YTPlayerUtils.playerResponseForMetadata(mediaId, null)
                .getOrNull()?.videoDetails)?.lengthSeconds?.toInt()
            ?: -1
        database.query {
            if (song == null) insert(mediaMetadata.copy(duration = duration))
            else {
                var updatedSong = song.song
                if (song.song.duration == -1) {
                    updatedSong = updatedSong.copy(duration = duration)
                }
                
                if (song.song.isVideo != mediaMetadata.isVideoSong) {
                    updatedSong = updatedSong.copy(isVideo = mediaMetadata.isVideoSong)
                }
                if (updatedSong != song.song) {
                    update(updatedSong)
                }
            }
        }
        if (!isOfflinePlayback && !database.hasRelatedSongs(mediaId)) {
            val relatedEndpoint =
                YouTube.next(WatchEndpoint(videoId = mediaId)).getOrNull()?.relatedEndpoint
                    ?: return
            val relatedPage = YouTube.related(relatedEndpoint).getOrNull() ?: return
            database.query {
                relatedPage.songs
                    .map(SongItem::toMediaMetadata)
                    .onEach(::insert)
                    .map {
                        RelatedSongMap(
                            songId = mediaId,
                            relatedSongId = it.id
                        )
                    }
                    .forEach(::insert)
            }
        }
    }

    fun playQueue(
        queue: Queue,
        playWhenReady: Boolean = true,
        restoredShuffledIndices: List<Int>? = null,
    ) {
        if (!scope.isActive) scope = CoroutineScope(Dispatchers.Main) + Job()

        
        if (!playerInitialized.value) {
            Timber.tag(TAG).w("playQueue called before player initialization, queuing request")
            scope.launch {
                playerInitialized.first { it }
                playQueue(queue, playWhenReady, restoredShuffledIndices)
            }
            return
        }

        currentQueue = queue
        queueTitle = null
        // Songs picked to follow the previous queue: kept, one of them landed right after a song
        // just searched for, before its own radio.
        automixItems.value = emptyList()
        val persistShuffleAcrossQueues = dataStore.get(PersistentShuffleAcrossQueuesKey, false)
        val previousShuffleEnabled = player.shuffleModeEnabled
        if (!persistShuffleAcrossQueues) {
            player.shuffleModeEnabled = false
        }
        
        originalQueueSize = 0
        if (queue.preloadItem != null) {
            player.setMediaItem(queue.preloadItem!!.toMediaItem())
            player.prepare()
            player.playWhenReady = playWhenReady
        }
        scope.launch(SilentHandler) {
            val initialStatus =
                withContext(Dispatchers.IO) {
                    queue.getInitialStatus()
                        .filterExplicit(dataStore.get(HideExplicitKey, false))
                        .filterVideoSongs(dataStore.get(HideVideoSongsKey, false) || dataStore.get(com.epsilonmusic.app.constants.DataSaverEnabledKey, false))
                }
            if (queue.preloadItem != null && player.playbackState == STATE_IDLE) return@launch
            if (initialStatus.title != null) {
                queueTitle = initialStatus.title
            }
            if (initialStatus.items.isEmpty()) return@launch
            
            originalQueueSize = initialStatus.items.size
            val preloadItem = queue.preloadItem
            if (preloadItem != null) {
                // Check if the preloadItem is actually in the queue.
                // If it is, skip it (it's already playing). If not, insert all items.
                val preloadMediaId = preloadItem.id
                val preloadInQueue = initialStatus.items.any { it.mediaId == preloadMediaId }
                if (preloadInQueue) {
                    val safeIndex = initialStatus.mediaItemIndex.coerceIn(0, (initialStatus.items.size - 1).coerceAtLeast(0))
                    player.addMediaItems(
                        0,
                        initialStatus.items.subList(0, safeIndex)
                    )
                    player.addMediaItems(
                        initialStatus.items.subList(
                            (safeIndex + 1).coerceAtMost(initialStatus.items.size),
                            initialStatus.items.size
                        )
                    )
                } else {
                    // Preload item is not in the queue — add all items after the preload
                    player.addMediaItems(initialStatus.items)
                }
                resyncCastQueueIfCasting()
            } else {
                val safeIndex = initialStatus.mediaItemIndex.coerceIn(0, (initialStatus.items.size - 1).coerceAtLeast(0))
                player.setMediaItems(
                    initialStatus.items,
                    safeIndex,
                    initialStatus.position,
                )
                player.prepare()
                player.playWhenReady = playWhenReady
            }

            
            if (player.shuffleModeEnabled) {
                if (restoredShuffledIndices != null && restoredShuffledIndices.size == player.mediaItemCount) {
                    // Restore the exact persisted shuffle sequence instead of re-shuffling,
                    // so restarting the app doesn't lose the user's shuffle queue state.
                    player.setShuffleOrder(androidx.media3.exoplayer.source.ShuffleOrder.DefaultShuffleOrder(restoredShuffledIndices.toIntArray(), System.currentTimeMillis()))
                } else {
                    val shufflePlaylistFirst = cachedShufflePlaylistFirst
                    applyShuffleOrder(player.currentMediaItemIndex, player.mediaItemCount, shufflePlaylistFirst)
                }
            }
        }
    }

    /**
     * Re-load the Cast queue from the local player when casting.
     * Called after the full radio queue has been loaded into the player.
     */
    private fun resyncCastQueueIfCasting() {
        if (castConnectionHandler?.isCasting?.value == true) {
            castConnectionHandler?.loadCurrentMedia()
        }
    }

    fun startRadioSeamlessly() {
        
        if (!playerInitialized.value) {
            Timber.tag(TAG).w("startRadioSeamlessly called before player initialization")
            return
        }

        val currentMediaMetadata = player.currentMetadata ?: return

        val currentIndex = player.currentMediaItemIndex
        val currentMediaId = currentMediaMetadata.id

        scope.launch(SilentHandler) {
            
            val radioQueue = YouTubeQueue(
                endpoint = WatchEndpoint(
                    videoId = currentMediaId
                )
            )

            try {
                val initialStatus = withContext(Dispatchers.IO) {
                    radioQueue.getInitialStatus()
                        .filterExplicit(dataStore.get(HideExplicitKey, false))
                        .filterVideoSongs(dataStore.get(HideVideoSongsKey, false) || dataStore.get(com.epsilonmusic.app.constants.DataSaverEnabledKey, false))
                }

                if (initialStatus.title != null) {
                    queueTitle = initialStatus.title
                }

                
                val radioItems = initialStatus.items.filter { item ->
                    item.mediaId != currentMediaId
                }

                if (radioItems.isNotEmpty()) {
                    val itemCount = player.mediaItemCount

                    if (itemCount > currentIndex + 1) {
                        player.removeMediaItems(currentIndex + 1, itemCount)
                    }

                    player.addMediaItems(currentIndex + 1, radioItems)
                    if (player.shuffleModeEnabled) {
                        val shufflePlaylistFirst = cachedShufflePlaylistFirst
                        applyShuffleOrder(player.currentMediaItemIndex, player.mediaItemCount, shufflePlaylistFirst)
                    }
                }

                currentQueue = radioQueue
            } catch (e: Exception) {
                
                try {
                    val nextResult = withContext(Dispatchers.IO) {
                        YouTube.next(WatchEndpoint(videoId = currentMediaId)).getOrNull()
                    }
                    nextResult?.relatedEndpoint?.let { relatedEndpoint ->
                        val relatedPage = withContext(Dispatchers.IO) {
                            YouTube.related(relatedEndpoint).getOrNull()
                        }
                        relatedPage?.songs?.let { songs ->
                            val radioItems = songs
                                .filter { it.id != currentMediaId }
                                .map { it.toMediaItem() }
                                .filterExplicit(dataStore.get(HideExplicitKey, false))
                                .filterVideoSongs(dataStore.get(HideVideoSongsKey, false) || dataStore.get(com.epsilonmusic.app.constants.DataSaverEnabledKey, false))

                            if (radioItems.isNotEmpty()) {
                                val itemCount = player.mediaItemCount
                                if (itemCount > currentIndex + 1) {
                                    player.removeMediaItems(currentIndex + 1, itemCount)
                                }
                                player.addMediaItems(currentIndex + 1, radioItems)
                                if (player.shuffleModeEnabled) {
                                    val shufflePlaylistFirst = cachedShufflePlaylistFirst
                                    applyShuffleOrder(player.currentMediaItemIndex, player.mediaItemCount, shufflePlaylistFirst)
                                }
                            }
                        }
                    }
                } catch (_: Exception) {
                    
                }
            }
        }
    }

    fun getAutomixAlbum(albumId: String) {
        scope.launch(SilentHandler) {
            YouTube
                .album(albumId)
                .onSuccess {
                    getAutomix(it.album.playlistId)
                }
        }
    }

    fun getAutomix(playlistId: String) {
        if (dataStore.get(SimilarContent, true) &&
            !(dataStore.get(DisableLoadMoreWhenRepeatAllKey, false) && player.repeatMode == REPEAT_MODE_ALL)) {
            scope.launch(SilentHandler) {
                try {
                    
                    YouTube.next(WatchEndpoint(playlistId = playlistId))
                        .onSuccess { firstResult ->
                            YouTube.next(WatchEndpoint(playlistId = firstResult.endpoint.playlistId))
                                .onSuccess { secondResult ->
                                    automixItems.value = secondResult.items.map { song ->
                                        song.toMediaItem()
                                    }
                                }
                                .onFailure {
                                    
                                    if (firstResult.items.isNotEmpty()) {
                                        automixItems.value = firstResult.items.map { song ->
                                            song.toMediaItem()
                                        }
                                    }
                                }
                        }
                        .onFailure {
                            
                            val currentSong = player.currentMetadata
                            if (currentSong != null) {
                                
                                YouTube.next(WatchEndpoint(
                                    videoId = currentSong.id
                                )).onSuccess { radioResult ->
                                    val filteredItems = radioResult.items
                                        .filter { it.id != currentSong.id }
                                        .map { it.toMediaItem() }
                                    if (filteredItems.isNotEmpty()) {
                                        automixItems.value = filteredItems
                                    }
                                }.onFailure {
                                    
                                    YouTube.next(WatchEndpoint(videoId = currentSong.id)).getOrNull()?.relatedEndpoint?.let { relatedEndpoint ->
                                        YouTube.related(relatedEndpoint).onSuccess { relatedPage ->
                                            val relatedItems = relatedPage.songs
                                                .filter { it.id != currentSong.id }
                                                .map { it.toMediaItem() }
                                            if (relatedItems.isNotEmpty()) {
                                                automixItems.value = relatedItems

                                            }
                                        }
                                    }
                                }
                            }
                        }
                } catch (_: Exception) {
                    
                }
            }
        }
    }

    fun addToQueueAutomix(
        item: MediaItem,
        position: Int,
    ) {
        automixItems.value =
            automixItems.value.toMutableList().apply {
                removeAt(position)
            }
        addToQueue(listOf(item))
    }

    fun playNextAutomix(
        item: MediaItem,
        position: Int,
    ) {
        automixItems.value =
            automixItems.value.toMutableList().apply {
                removeAt(position)
            }
        playNext(listOf(item))
    }

    fun clearAutomix() {
        automixItems.value = emptyList()
    }

    data class QueueSnapshot(
        val items: List<MediaItem>,
        val mediaItemIndex: Int,
        val positionMs: Long,
        val queue: Queue,
        val title: String?,
    )

    fun snapshotQueue(): QueueSnapshot? {
        if (!playerInitialized.value || player.mediaItemCount == 0) return null
        return QueueSnapshot(
            items = List(player.mediaItemCount) { player.getMediaItemAt(it) },
            mediaItemIndex = player.currentMediaItemIndex.coerceAtLeast(0),
            positionMs = player.currentPosition.coerceAtLeast(0L),
            queue = currentQueue,
            title = queueTitle,
        )
    }

    fun restoreQueueSnapshot(snapshot: QueueSnapshot, playWhenReady: Boolean) {
        if (!playerInitialized.value) {
            if (!scope.isActive) scope = CoroutineScope(Dispatchers.Main + SupervisorJob())
            scope.launch {
                playerInitialized.first { it }
                restoreQueueSnapshot(snapshot, playWhenReady)
            }
            return
        }
        playQueue(
            ListQueue(snapshot.title, snapshot.items, snapshot.mediaItemIndex, snapshot.positionMs),
            playWhenReady,
        )
        // Re-attach the original queue so its continuation keeps paging after the restore.
        currentQueue = snapshot.queue
    }

    fun setPauseAtEndOfItems(queue: Queue, pause: Boolean) {
        if (!playerInitialized.value || currentQueue !== queue) return
        pauseAtEndOwner = if (pause) queue else null
        player.pauseAtEndOfMediaItems = pause
    }

    fun playNext(items: List<MediaItem>) {
        val isCasting = castConnectionHandler?.isCasting?.value == true
        Timber.d("CastFlow.playNext: items=${items.size}, isCasting=$isCasting, playerItemCount=${player.mediaItemCount}")
        
        if ((player.mediaItemCount == 0 || player.playbackState == STATE_IDLE) && !isCasting) {
            Timber.d("CastFlow.playNext: empty queue, setting items directly")
            player.setMediaItems(items)
            player.prepare()
            player.play()
            return
        }

        
        if (dataStore.get(PreventDuplicateTracksInQueueKey, false)) {
            val itemIds = items.map { it.mediaId }.toSet()
            val indicesToRemove = mutableListOf<Int>()
            val currentIndex = player.currentMediaItemIndex

            for (i in 0 until player.mediaItemCount) {
                if (i != currentIndex && player.getMediaItemAt(i).mediaId in itemIds) {
                    indicesToRemove.add(i)
                }
            }

            
            indicesToRemove.sortedDescending().forEach { index ->
                player.removeMediaItem(index)
            }
        }

        val insertIndex = player.currentMediaItemIndex + 1
        val shuffleEnabled = player.shuffleModeEnabled

        player.addMediaItems(insertIndex, items)
        player.prepare()

        // Sync new items to Cast queue after current item
        if (isCasting) {
            Timber.d("CastFlow.playNext: dispatching insertItemsAfterCurrent to Cast")
            scope.launch {
                castConnectionHandler?.insertItemsAfterCurrent(items)
            }
        }

        if (shuffleEnabled) {
            
            val timeline = player.currentTimeline
            if (!timeline.isEmpty) {
                val size = timeline.windowCount
                val currentIndex = player.currentMediaItemIndex

                
                val newIndices = (insertIndex until (insertIndex + items.size)).toSet()

                
                val orderAfter = mutableListOf<Int>()
                var idx = currentIndex
                while (true) {
                    idx = timeline.getNextWindowIndex(idx, Player.REPEAT_MODE_OFF, true)
                    if (idx == C.INDEX_UNSET) break
                    if (idx != currentIndex) orderAfter.add(idx)
                }

                val prevList = mutableListOf<Int>()
                var pIdx = currentIndex
                while (true) {
                    pIdx = timeline.getPreviousWindowIndex(pIdx, Player.REPEAT_MODE_OFF, true)
                    if (pIdx == C.INDEX_UNSET) break
                    if (pIdx != currentIndex) prevList.add(pIdx)
                }
                prevList.reverse() 

                val existingOrder = (prevList + orderAfter).filter { it != currentIndex && it !in newIndices }

                
                val nextBlock = (insertIndex until (insertIndex + items.size)).toList()
                val finalOrder = IntArray(size)
                var pos = 0
                finalOrder[pos++] = currentIndex
                nextBlock.forEach { if (it in 0 until size) finalOrder[pos++] = it }
                existingOrder.forEach { if (pos < size) finalOrder[pos++] = it }

                
                if (pos < size) {
                    for (i in 0 until size) {
                        if (!finalOrder.contains(i)) {
                            finalOrder[pos++] = i
                            if (pos == size) break
                        }
                    }
                }

                player.setShuffleOrder(DefaultShuffleOrder(finalOrder, System.currentTimeMillis()))
            }
        }
    }

    fun addToQueue(items: List<MediaItem>) {
        val isCasting = castConnectionHandler?.isCasting?.value == true
        Timber.d("CastFlow.addToQueue: items=${items.size}, isCasting=$isCasting, playerItemCount=${player.mediaItemCount}")
        
        if (dataStore.get(PreventDuplicateTracksInQueueKey, false)) {
            val itemIds = items.map { it.mediaId }.toSet()
            val indicesToRemove = mutableListOf<Int>()
            val currentIndex = player.currentMediaItemIndex

            for (i in 0 until player.mediaItemCount) {
                if (i != currentIndex && player.getMediaItemAt(i).mediaId in itemIds) {
                    indicesToRemove.add(i)
                }
            }

            
            indicesToRemove.sortedDescending().forEach { index ->
                player.removeMediaItem(index)
            }
        }

        // Suppress onTimelineChanged Cast sync — we handle it directly below
        player.addMediaItems(items)

        // Sync new items to end of Cast queue
        if (isCasting) {
            Timber.d("CastFlow.addToQueue: dispatching appendItemsToCastQueue to Cast")
            scope.launch {
                castConnectionHandler?.appendItemsToCastQueue(items)
            }
        }

        if (player.shuffleModeEnabled) {
            val shufflePlaylistFirst = cachedShufflePlaylistFirst
            applyShuffleOrder(player.currentMediaItemIndex, player.mediaItemCount, shufflePlaylistFirst)
        }
        player.prepare()
    }

    fun toggleLibrary() {
        scope.launch {
            val songToToggle = currentSong.first()
            songToToggle?.let {
                val isInLibrary = it.song.inLibrary != null
                val token = if (isInLibrary) it.song.libraryRemoveToken else it.song.libraryAddToken

                
                token?.let { feedbackToken ->
                    YouTube.feedback(listOf(feedbackToken))
                }

                
                database.query {
                    update(it.song.toggleLibrary())
                }
                currentMediaMetadata.value = player.currentMetadata
            }
        }
    }

    fun toggleLike() {
        scope.launch {
            val songToToggle = currentSong.first()
            songToToggle?.let {
                val song = it.song.toggleLike()
                database.query {
                    update(song)
                    syncUtils.likeSong(song)

                    
                    if (dataStore.get(AutoDownloadOnLikeKey, false) && song.liked) {
                        
                        val downloadRequest =
                            androidx.media3.exoplayer.offline.DownloadRequest
                                .Builder(song.id, song.id.toUri())
                                .setCustomCacheKey(song.id)
                                .setData(song.title.toByteArray())
                                .build()
                        androidx.media3.exoplayer.offline.DownloadService.sendAddDownload(
                            this@MusicService,
                            ExoDownloadService::class.java,
                            downloadRequest,
                            false
                        )
                    }
                }
                currentMediaMetadata.value = player.currentMetadata
            }
        }
    }

    fun toggleStartRadio() {
        startRadioSeamlessly()
    }

    private fun setupLoudnessEnhancer() {
        val audioSessionId = player.audioSessionId

        if (audioSessionId == C.AUDIO_SESSION_ID_UNSET || audioSessionId <= 0) {
            Timber.tag(TAG).w("setupLoudnessEnhancer: invalid audioSessionId ($audioSessionId), cannot create effect yet")
            return
        }

        scope.launch {
            try {
                val currentMediaId = withContext(Dispatchers.Main) {
                    player.currentMediaItem?.mediaId
                }

                val normalizeAudio = withContext(Dispatchers.IO) {
                    dataStore.data.map { (try { it[AudioNormalizationKey] } catch(e: Exception) { null }) ?: true }.first()
                }
                val loudnessPreset = withContext(Dispatchers.IO) {
                    dataStore.data.map {
                        (try { it[AudioLoudnessPresetKey] } catch (e: Exception) { null })
                            .toEnum(AudioLoudnessPreset.NORMAL)
                    }.first()
                }
                val presetOffsetMb = loudnessPreset.gainOffsetMb

                if (currentMediaId != null) {
                    val format = if (normalizeAudio) {
                        withContext(Dispatchers.IO) { database.format(currentMediaId).first() }
                    } else null

                    Timber.tag(TAG).d("Audio normalization enabled: $normalizeAudio, preset: $loudnessPreset")
                    Timber.tag(TAG).d("Format loudnessDb: ${format?.loudnessDb}, perceptualLoudnessDb: ${format?.perceptualLoudnessDb}")

                    val loudness = format?.loudnessDb ?: format?.perceptualLoudnessDb

                    withContext(Dispatchers.Main) {
                        // Normalization gain (0 when off or no metadata) plus the user's flat
                        // preset offset — Quiet/Loud/Aggressive apply even without metadata.
                        val normalizationGain = loudness?.let { (-it.toFloat() * 100).toInt() } ?: 0
                        val targetGain = normalizationGain + presetOffsetMb
                        val clampedGain = targetGain.coerceIn(MIN_GAIN_MB, MAX_GAIN_MB)

                        if (clampedGain != 0) {
                            Timber.tag(TAG).d("Calculated gain: $targetGain mB (normalization: $normalizationGain, preset: $presetOffsetMb)")
                            // Create the effect lazily, only when a non-zero gain is
                            // actually going to be applied — an attached-but-disabled
                            // LoudnessEnhancer still clips audio on some devices.
                            if (loudnessEnhancer == null) {
                                try {
                                    loudnessEnhancer = LoudnessEnhancer(audioSessionId)
                                    Timber.tag(TAG).d("LoudnessEnhancer created for sessionId=$audioSessionId")
                                } catch (e: Exception) {
                                    reportException(e)
                                    loudnessEnhancer = null
                                }
                            }
                            try {
                                loudnessEnhancer?.setTargetGain(clampedGain)
                                loudnessEnhancer?.enabled = true
                                Timber.tag(TAG).i("LoudnessEnhancer gain applied: $clampedGain mB")
                            } catch (e: Exception) {
                                Timber.tag(TAG).e(e, "Failed to apply loudness enhancement")
                                reportException(e)
                                releaseLoudnessEnhancer()
                            }
                        } else {
                            Timber.tag(TAG).d("Target gain is 0 mB, releasing LoudnessEnhancer completely")
                            releaseLoudnessEnhancer()
                        }
                    }
                } else {
                    withContext(Dispatchers.Main) {
                        Timber.tag(TAG).d("setupLoudnessEnhancer: mediaId unavailable, releasing LoudnessEnhancer")
                        releaseLoudnessEnhancer()
                    }
                }
            } catch (e: Exception) {
                reportException(e)
                releaseLoudnessEnhancer()
            }
        }
    }

    private fun releaseLoudnessEnhancer() {
        try {
            loudnessEnhancer?.release()
            Timber.tag(TAG).d("LoudnessEnhancer released")
        } catch (e: Exception) {
            reportException(e)
            Timber.tag(TAG).e(e, "Error releasing LoudnessEnhancer: ${e.message}")
        } finally {
            loudnessEnhancer = null
        }
    }

    private fun openAudioEffectSession() {
        if (isAudioEffectSessionOpened) return
        isAudioEffectSessionOpened = true
        setupLoudnessEnhancer()
        sendBroadcast(
            Intent(AudioEffect.ACTION_OPEN_AUDIO_EFFECT_CONTROL_SESSION).apply {
                putExtra(AudioEffect.EXTRA_AUDIO_SESSION, player.audioSessionId)
                putExtra(AudioEffect.EXTRA_PACKAGE_NAME, packageName)
                putExtra(AudioEffect.EXTRA_CONTENT_TYPE, AudioEffect.CONTENT_TYPE_MUSIC)
            },
        )
    }

    private fun closeAudioEffectSession() {
        if (!isAudioEffectSessionOpened) return
        isAudioEffectSessionOpened = false
        releaseLoudnessEnhancer()
        sendBroadcast(
            Intent(AudioEffect.ACTION_CLOSE_AUDIO_EFFECT_CONTROL_SESSION).apply {
                putExtra(AudioEffect.EXTRA_AUDIO_SESSION, player.audioSessionId)
                putExtra(AudioEffect.EXTRA_PACKAGE_NAME, packageName)
            },
        )
    }

    private var previousMediaItemIndex = C.INDEX_UNSET

    override fun onMediaItemTransition(
        mediaItem: MediaItem?,
        reason: Int,
    ) {
        // Our own Next/Previous skips (runWithSkipFade) handle their fade themselves.
        if (!inOwnSkip) {
            val skipPending = pendingSkip != null && skipFadeJob?.isActive == true
            when (reason) {
                Player.MEDIA_ITEM_TRANSITION_REASON_SEEK,
                Player.MEDIA_ITEM_TRANSITION_REASON_PLAYLIST_CHANGED -> {
                    if (skipPending) {
                        // The user picked another song while a skip was fading out: drop that
                        // pending skip so the chosen song plays instead of being skipped past.
                        pendingSkip = null
                        fadeInAfterSkip()
                    } else if (
                        reason == Player.MEDIA_ITEM_TRANSITION_REASON_SEEK && isManualSkipFadeEnabled()
                    ) {
                        // A manual jump (e.g. tapping a song in the queue) gets its own wait and
                        // full fade-in, even if an earlier fade-in is still running.
                        fadeInAfterSkip()
                    }
                }
                else -> {
                    if (
                        skipPending &&
                            skipFadePendingNext &&
                            player.currentMediaItemIndex == skipFadePendingTarget
                    ) {
                        // The song ended on its own during the fade-out and already reached the
                        // song Next was heading to: running the pending Next now would skip one more.
                        pendingSkip = null
                        fadeInAfterSkip()
                    }
                }
            }
        }
        resetInstantSilenceSkip()
        // Stale plan belongs to the previous track; planner re-arms when the new one is READY.
        if (!isCrossfading.value) automixDebugInfo.value = null
        prepareAutomixForCurrentPair()

        if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) {
            if (cachedRepeatMode == REPEAT_MODE_ONE &&
                previousMediaItemIndex != C.INDEX_UNSET &&
                previousMediaItemIndex != player.currentMediaItemIndex) {

                player.seekTo(previousMediaItemIndex, 0)
            }
        }
        previousMediaItemIndex = player.currentMediaItemIndex

        lastPlaybackSpeed = -1.0f 

        preloadUpcomingItems()
        setupLoudnessEnhancer()

        discordUpdateJob?.cancel()

        scrobbleManager?.onSongStop()
        checkAndSubmitListenBrainzFinished()

        // Song-play analytics (no PII: only playback-technical flags). The queue title
        // is deliberately excluded; Firebase events should not carry media titles.
        player.currentMetadata?.let { md ->
            com.epsilonmusic.app.utils.analytics.Analytics.logEvent(
                "song_play",
                mapOf(
                    "reason" to when (reason) {
                        Player.MEDIA_ITEM_TRANSITION_REASON_AUTO -> "auto"
                        Player.MEDIA_ITEM_TRANSITION_REASON_SEEK -> "seek"
                        Player.MEDIA_ITEM_TRANSITION_REASON_PLAYLIST_CHANGED -> "playlist_changed"
                        Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT -> "repeat"
                        else -> "other"
                    },
                    "is_video" to md.isVideoSong,
                    "explicit" to md.explicit,
                    "duration_bucket" to when {
                        md.duration <= 0 -> "unknown"
                        md.duration < 120 -> "lt2m"
                        md.duration < 300 -> "lt5m"
                        md.duration < 600 -> "lt10m"
                        else -> "ge10m"
                    },
                ),
            )
        }

        if (player.playWhenReady && player.playbackState == Player.STATE_READY) {
            scrobbleManager?.onSongStart(player.currentMetadata, duration = player.duration)
            player.currentMediaItem?.mediaId?.let { mediaId ->
                if (listenBrainzCurrentMediaId != mediaId) {
                    listenBrainzCurrentMediaId = mediaId
                    listenBrainzCurrentStartTs = System.currentTimeMillis()
                }
                checkAndSubmitListenBrainzPlayingNow(mediaId)
            }
        }

        
        
        if (castConnectionHandler?.isCasting?.value == true &&
            castConnectionHandler?.isSyncingFromCast != true &&
            mediaItem != null) {
            val metadata = mediaItem.metadata
            if (metadata != null) {
                Timber.d("CastFlow.onMediaItemTransition: mediaId=${metadata.id}, reason=$reason")
                val navigated = castConnectionHandler?.navigateToMediaIfInQueue(metadata.id) ?: false
                Timber.d("CastFlow.onMediaItemTransition: navigated=$navigated")
                if (!navigated) {
                    Timber.d("CastFlow.onMediaItemTransition: item not in Cast queue, calling loadMedia")
                    castConnectionHandler?.loadMedia(metadata)
                }
            }
        }

        
        if (dataStore.get(AutoLoadMoreKey, true) &&
            reason != Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT &&
            player.mediaItemCount - player.currentMediaItemIndex <= 5 &&
            currentQueue.hasNextPage() &&
            !(dataStore.get(DisableLoadMoreWhenRepeatAllKey, false) && player.repeatMode == REPEAT_MODE_ALL)
        ) {
            scope.launch(SilentHandler) {
                val mediaItems = withContext(Dispatchers.IO) {
                    currentQueue.nextPage()
                        .filterExplicit(dataStore.get(HideExplicitKey, false))
                        .filterVideoSongs(dataStore.get(HideVideoSongsKey, false) || dataStore.get(com.epsilonmusic.app.constants.DataSaverEnabledKey, false))
                }
                if (player.playbackState != STATE_IDLE && mediaItems.isNotEmpty()) {
                    player.addMediaItems(mediaItems)
                    if (player.shuffleModeEnabled) {
                        val shufflePlaylistFirst = cachedShufflePlaylistFirst
                        applyShuffleOrder(player.currentMediaItemIndex, player.mediaItemCount, shufflePlaylistFirst)
                    }
                }
            }
        }

        
        if (dataStore.get(PersistentQueueKey, true)) {
            saveQueueToDisk()
        }

        prefetchQueueArtwork()
    }

    /**
     * Warms the session artwork cache for the current item and the next ones.
     *
     * Media3 sends the car the metadata of a new track immediately; the cover is
     * part of that first update only if [sessionBitmapLoader] can return it
     * synchronously. The instrument cluster often ignores the follow-up update
     * that adds the cover, so having it ready before the transition is what makes
     * it appear there consistently.
     */
    private fun prefetchQueueArtwork() {
        if (!::player.isInitialized) return
        val timeline = player.currentTimeline
        var index = player.currentMediaItemIndex
        if (timeline.isEmpty || index == C.INDEX_UNSET) return
        repeat(ARTWORK_PREFETCH_COUNT + 1) {
            if (index == C.INDEX_UNSET || index >= player.mediaItemCount) return
            sessionBitmapLoader.prefetch(player.getMediaItemAt(index).mediaMetadata.artworkUri)
            index = timeline.getNextWindowIndex(index, player.repeatMode, player.shuffleModeEnabled)
        }
    }

    override fun onPlaybackStateChanged(
        @Player.State playbackState: Int,
    ) {
        noteAddonStall(playbackState)

        if (playbackState == Player.STATE_ENDED) {
            if (cachedRepeatMode == REPEAT_MODE_ALL && player.mediaItemCount > 0) {
                player.seekTo(0, 0)
                player.prepare()
                player.play()
            }
        }

        
        if (dataStore.get(PersistentQueueKey, true) && !isSilenceSkipping) {
            saveQueueToDisk()
        }

        if (playbackState == Player.STATE_READY) {
            consecutivePlaybackErr = 0
            retryCount = 0
            waitingForNetworkConnection.value = false
            retryJob?.cancel()

            
            player.currentMediaItem?.mediaId?.let { mediaId ->
                resetRetryCount(mediaId)
                Timber.tag(TAG).d("Playback successful for $mediaId, reset retry count")
            }
            scheduleCrossfade()
            prepareAutomixForCurrentPair()
        }

        if (playbackState == Player.STATE_IDLE || playbackState == Player.STATE_ENDED) {
            scrobbleManager?.onSongStop()
            checkAndSubmitListenBrainzFinished()
        }
    }

    override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
        
        if (playWhenReady && castConnectionHandler?.isCasting?.value == true) {
            player.pause()
            return
        }

        if (reason == Player.PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST) {
            if (playWhenReady) {
                isPausedByVolumeMute = false
            }

            if (!playWhenReady && !isPausedByVolumeMute) {
                wasPlayingBeforeVolumeMute = false
                // Clear the audio-focus auto-resume flag too. Previously, if the user
                // pressed pause DURING a transient focus loss, the flag stayed true
                // and the player would auto-resume on focus GAIN — overriding the
                // user's explicit pause. Now: if the user pressed pause, stay paused
                // regardless of focus state.
                wasPlayingBeforeAudioFocusLoss = false
            }
        }

        if (playWhenReady) {
            setupLoudnessEnhancer()
        }
    }

    override fun onEvents(
        player: Player,
        events: Player.Events,
    ) {
        screenOffVolumeKeyController?.update(
            playWhenReady = player.playWhenReady,
            playbackState = player.playbackState,
            refreshPriority = events.contains(Player.EVENT_MEDIA_ITEM_TRANSITION),
        )
        if (events.containsAny(
                Player.EVENT_PLAYBACK_STATE_CHANGED,
                Player.EVENT_PLAY_WHEN_READY_CHANGED,
                Player.EVENT_MEDIA_ITEM_TRANSITION,
                EVENT_TIMELINE_CHANGED,
                EVENT_POSITION_DISCONTINUITY
            )
        ) {
            prepareAutomixForCurrentPair()
            scheduleCrossfade()
            val isBufferingOrReady =
                player.playbackState == Player.STATE_BUFFERING || player.playbackState == Player.STATE_READY
            if (isBufferingOrReady && player.playWhenReady) {
                val focusGranted = requestAudioFocus()
                if (focusGranted) {
                    openAudioEffectSession()
                }
            } else {
                closeAudioEffectSession()
            }
        }
        if (events.containsAny(EVENT_TIMELINE_CHANGED, EVENT_POSITION_DISCONTINUITY)) {
            currentMediaMetadata.value = player.currentMetadata
        }

        if (events.containsAny(Player.EVENT_MEDIA_ITEM_TRANSITION)) {
            updateWidgetUI(player.isPlaying)
        }

        
        if (events.containsAny(Player.EVENT_IS_PLAYING_CHANGED)) {
            updateWidgetUI(player.isPlaying)
            if (player.isPlaying) {
                startWidgetUpdates()
                acquireWifiLock()
            } else {
                stopWidgetUpdates()
                releaseWifiLock()
            }
            if (!player.isPlaying && !events.containsAny(Player.EVENT_POSITION_DISCONTINUITY, Player.EVENT_MEDIA_ITEM_TRANSITION)) {
                scope.launch {
                    DiscordPresenceManager.stop()
                }
            }
        }

        
        if (events.containsAny(Player.EVENT_MEDIA_ITEM_TRANSITION, Player.EVENT_IS_PLAYING_CHANGED) && player.isPlaying) {
            val mediaId = player.currentMetadata?.id
            if (mediaId != null) {
                scope.launch {
                    
                    database.song(mediaId).first()?.let { song ->
                        ensurePresenceManager()
                    }
                }
            }
        }

        
        if (
            events.containsAny(
                Player.EVENT_IS_PLAYING_CHANGED,
                Player.EVENT_PLAYBACK_STATE_CHANGED,
                Player.EVENT_MEDIA_ITEM_TRANSITION
            )
        ) {
            scrobbleManager?.onPlayerStateChanged(player.isPlaying, player.currentMetadata, duration = player.duration)
            
            if (player.isPlaying) {
                player.currentMediaItem?.mediaId?.let { mediaId ->
                    if (listenBrainzCurrentMediaId != mediaId) {
                        checkAndSubmitListenBrainzFinished()
                        listenBrainzCurrentMediaId = mediaId
                        listenBrainzCurrentStartTs = System.currentTimeMillis()
                        scrobbleManager?.onSongStart(player.currentMetadata, duration = player.duration)
                    }
                    checkAndSubmitListenBrainzPlayingNow(mediaId)
                }
            }
        }

    }

    override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
        updateNotification()
        if (shuffleModeEnabled) {
            
            if (player.mediaItemCount == 0) return

            val shufflePlaylistFirst = cachedShufflePlaylistFirst
            val currentIndex = player.currentMediaItemIndex
            val totalCount = player.mediaItemCount

            applyShuffleOrder(currentIndex, totalCount, shufflePlaylistFirst)
        }

        
        if (dataStore.get(RememberShuffleAndRepeatKey, true)) {
            scope.launch {
                dataStore.edit { settings ->
                    settings[ShuffleModeKey] = shuffleModeEnabled
                }
            }
        }

        
        if (dataStore.get(PersistentQueueKey, true)) {
            saveQueueToDisk()
        }
    }

    override fun onRepeatModeChanged(repeatMode: Int) {
        updateNotification()
        scope.launch {
            dataStore.edit { settings ->
                settings[RepeatModeKey] = repeatMode
            }
        }

        
        if (dataStore.get(PersistentQueueKey, true)) {
            saveQueueToDisk()
        }
    }

    
    private fun applyShuffleOrder(
        currentIndex: Int,
        totalCount: Int,
        shufflePlaylistFirst: Boolean
    ) {
        if (totalCount == 0) return

        if (shufflePlaylistFirst && originalQueueSize > 0 && originalQueueSize < totalCount) {
            
            val originalIndices = (0 until originalQueueSize).filter { it != currentIndex }.toMutableList()
            val addedIndices = (originalQueueSize until totalCount).filter { it != currentIndex }.toMutableList()

            originalIndices.shuffle()
            addedIndices.shuffle()

            val shuffledIndices = IntArray(totalCount)
            var pos = 0
            shuffledIndices[pos++] = currentIndex

            if (currentIndex < originalQueueSize) {
                originalIndices.forEach { shuffledIndices[pos++] = it }
                addedIndices.forEach { shuffledIndices[pos++] = it }
            } else {
                (0 until originalQueueSize).shuffled().forEach { shuffledIndices[pos++] = it }
                addedIndices.forEach { shuffledIndices[pos++] = it }
            }
            player.setShuffleOrder(DefaultShuffleOrder(shuffledIndices, System.currentTimeMillis()))
        } else {
            val shuffledIndices = IntArray(totalCount) { it }
            shuffledIndices.shuffle()
            
            val currentItemIndexInShuffled = shuffledIndices.indexOf(currentIndex)
            if (currentItemIndexInShuffled != -1) { 
                val temp = shuffledIndices[0]
                shuffledIndices[0] = shuffledIndices[currentItemIndexInShuffled]
                shuffledIndices[currentItemIndexInShuffled] = temp
            }
            player.setShuffleOrder(DefaultShuffleOrder(shuffledIndices, System.currentTimeMillis()))
        }
    }

    override fun onPlaybackParametersChanged(playbackParameters: PlaybackParameters) {
        super.onPlaybackParametersChanged(playbackParameters)
        if (playbackParameters.speed != lastPlaybackSpeed) {
            lastPlaybackSpeed = playbackParameters.speed
            discordUpdateJob?.cancel()

            
            discordUpdateJob = scope.launch {
                delay(1000)
                if (player.playWhenReady && player.playbackState == Player.STATE_READY) {
                    currentSong.value?.let { song ->
                        ensurePresenceManager()
                    }
                }
            }
        }
    }

    
    private fun getHttpResponseCode(error: PlaybackException): Int? {
        var cause: Throwable? = error.cause
        while (cause != null) {
            if (cause is HttpDataSource.InvalidResponseCodeException) {
                return cause.responseCode
            }
            cause = cause.cause
        }
        return null
    }

    
    private fun isExpiredUrlError(error: PlaybackException): Boolean {
        val responseCode = getHttpResponseCode(error)
        return responseCode == 403
    }

    
    private fun isRangeNotSatisfiableError(error: PlaybackException): Boolean {
        val responseCode = getHttpResponseCode(error)
        return responseCode == 416
    }

    /**
     * Flow control from the streaming host, not a broken stream: 429 Too Many Requests is what a
     * lossless CDN answers when several files are pulled at once, and 503 is a cold or busy edge.
     * Treated as a retryable condition, never as an unplayable track.
     */
    private fun isRateLimitedError(error: PlaybackException): Boolean {
        val responseCode = getHttpResponseCode(error)
        return responseCode == 429 || responseCode == 503
    }

    /** True while the stream host is still pacing us after a 429/503. */
    private fun isRateLimitedRecently(): Boolean =
        System.currentTimeMillis() - lastAddonRateLimitAtMs < RATE_LIMIT_COOLDOWN_MS

    
    private fun isPageReloadError(error: PlaybackException): Boolean {
        val errorMessage = error.message?.lowercase() ?: ""
        val causeMessage = error.cause?.message?.lowercase() ?: ""
        val innerCauseMessage = error.cause?.cause?.message?.lowercase() ?: ""

        val reloadKeywords = listOf(
            "page needs to be reloaded",
            "pagina deve essere ricaricata",
            "la pagina deve essere ricaricata",
            "page must be reloaded",
            "reload",
            "ricaricata"
        )

        return reloadKeywords.any { keyword ->
            errorMessage.contains(keyword) ||
            causeMessage.contains(keyword) ||
            innerCauseMessage.contains(keyword)
        }
    }

    private fun isNetworkRelatedError(error: PlaybackException): Boolean {
        
        if (isExpiredUrlError(error) || isRangeNotSatisfiableError(error) || isPageReloadError(error)) {
            return false
        }
        return error.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED ||
                error.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT ||
                error.errorCode == PlaybackException.ERROR_CODE_IO_INVALID_HTTP_CONTENT_TYPE ||
                error.cause is java.net.ConnectException ||
                error.cause is java.net.UnknownHostException ||
                (error.cause as? PlaybackException)?.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED
    }

    
    private fun isAudioRendererError(error: PlaybackException): Boolean {
        return error.errorCode == PlaybackException.ERROR_CODE_AUDIO_TRACK_WRITE_FAILED ||
                error.errorCode == PlaybackException.ERROR_CODE_AUDIO_TRACK_INIT_FAILED ||
                (error.cause as? PlaybackException)?.errorCode == PlaybackException.ERROR_CODE_AUDIO_TRACK_WRITE_FAILED ||
                (error.cause as? PlaybackException)?.errorCode == PlaybackException.ERROR_CODE_AUDIO_TRACK_INIT_FAILED ||
                error.errorCode == PlaybackException.ERROR_CODE_FAILED_RUNTIME_CHECK
    }

    private fun isCacheOrStreamCorruptionError(error: PlaybackException): Boolean {
        return error.errorCode == PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED ||
                error.errorCode == PlaybackException.ERROR_CODE_IO_READ_POSITION_OUT_OF_RANGE ||
                error.errorCode == PlaybackException.ERROR_CODE_IO_UNSPECIFIED
    }

    /**
     * Cache file vanished mid-playback (ENOENT): a cached range we already
     * committed to reading no longer exists on disk. The fix is not a cache
     * clear but a plain seek+prepare so the resolver picks a fresh source.
     */
    private fun isFileNotFoundError(error: PlaybackException): Boolean {
        return error.errorCode == PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND ||
                (error.cause as? PlaybackException)?.errorCode == PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND
    }

    /**
     * Remote (cast/transfer) session went away mid-stream: the cached URL is
     * stale, refresh it exactly like an expired URL.
     */
    private fun isRemotePlaybackError(error: PlaybackException): Boolean {
        return error.errorCode == PlaybackException.ERROR_CODE_REMOTE_ERROR
    }

    override fun onAudioSessionIdChanged(audioSessionId: Int) {
        super.onAudioSessionIdChanged(audioSessionId)
        Timber.tag(TAG).d("onAudioSessionIdChanged: $audioSessionId")
        // player.prepare() creates a new AudioTrack with a new audio session id (e.g.
        // after network-error recovery). Rebind the LoudnessEnhancer to the fresh
        // session, otherwise the recovered stream plays at a much lower volume.
        if (isAudioEffectSessionOpened) {
            releaseLoudnessEnhancer()
            setupLoudnessEnhancer()
            sendBroadcast(
                Intent(AudioEffect.ACTION_OPEN_AUDIO_EFFECT_CONTROL_SESSION).apply {
                    putExtra(AudioEffect.EXTRA_AUDIO_SESSION, audioSessionId)
                    putExtra(AudioEffect.EXTRA_PACKAGE_NAME, packageName)
                    putExtra(AudioEffect.EXTRA_CONTENT_TYPE, AudioEffect.CONTENT_TYPE_MUSIC)
                },
            )
        }
    }

    override fun onPlayerError(error: PlaybackException) {
        super.onPlayerError(error)

        
        if (!playerInitialized.value) {
            Timber.tag(TAG).e(error, "Player error occurred but player not initialized")
            return
        }

        val mediaId = player.currentMediaItem?.mediaId
        Timber.tag(TAG).w(error, "Player error occurred for $mediaId: errorCode=${error.errorCode}, message=${error.message}")
        val isFallbackError = error.message?.contains("fallback", ignoreCase = true) == true
        if (!isFallbackError) {
            reportException(error)
        }

        // Playback-error analytics: error code + recovery class, no media id. This is
        // the primary signal for diagnosing "some songs don't play" reports remotely —
        // the error taxonomy (renderer / 416 / cache / 403 / network / other) maps
        // directly onto the recovery branches below.
        com.epsilonmusic.app.utils.analytics.Analytics.logEvent(
            "player_error",
            mapOf(
                "error_code" to error.errorCode,
                "error_class" to when {
                    isAudioRendererError(error) -> "audio_renderer"
                    isRangeNotSatisfiableError(error) -> "range_416"
                    isCacheOrStreamCorruptionError(error) -> "cache_corruption"
                    isPageReloadError(error) -> "page_reload"
                    isExpiredUrlError(error) -> "expired_url_403"
                    !isNetworkConnected.value -> "offline"
                    isNetworkRelatedError(error) -> "network"
                    else -> "other"
                },
                "is_fallback" to isFallbackError,
            ),
        )

        // An addon stream that fails plays from YouTube instead: retrying the addon kept failing on
        // a pacing host and left the car on a source error with nothing playing.
        if (
            mediaId != null &&
                isNetworkConnected.value &&
                isPlayingFromAddon(mediaId) &&
                !isAudioRendererError(error)
        ) {
            fallBackToYouTube(mediaId, paced = isRateLimitedError(error))
            return
        }

        // Host pacing (429/503) comes before every other recovery path: it is neither a broken song
        // nor a bad cache entry, so it must not consume the song's retry budget nor clear cached
        // bytes. This is the error that used to surface as "unplayable or age-restricted" on a track
        // that played fine a minute later.
        if (isRateLimitedError(error)) {
            handleRateLimitedError(mediaId)
            return
        }

        if (mediaId != null && hasExceededRetryLimit(mediaId)) {
            Timber.tag(TAG).w("Song $mediaId has exceeded retry limit, skipping")
            markSongAsFailed(mediaId)
            handleFinalFailure()
            return
        }

        
        if (mediaId != null) {
            performAggressiveCacheClear(mediaId)
        }

        
        when {
            isAudioRendererError(error) -> {
                Timber.tag(TAG).d("AudioTrack error detected (${error.errorCode}), performing safe recovery")
                handleAudioRendererError(mediaId)
                return
            }
            isRangeNotSatisfiableError(error) -> {
                Timber.tag(TAG).d("Range Not Satisfiable (416) detected, performing strict recovery")
                handleRangeNotSatisfiableError(mediaId)
                return
            }
            isCacheOrStreamCorruptionError(error) -> {
                Timber.tag(TAG).d("Cache or stream corruption detected, clearing cache and refreshing URL")
                handleExpiredUrlError(mediaId)
                return
            }
            isPageReloadError(error) -> {
                Timber.tag(TAG).d("Page reload error detected, performing strict recovery")
                handlePageReloadError(mediaId)
                return
            }
            isExpiredUrlError(error) -> {
                Timber.tag(TAG).d("Expired URL (403) detected, refreshing stream URL")
                handleExpiredUrlError(mediaId)
                return
            }

            isFileNotFoundError(error) -> {
                Timber.tag(TAG).d("Cache file missing (ENOENT) detected, re-preparing stream")
                handleFileNotFoundError(mediaId)
                return
            }

            isRemotePlaybackError(error) -> {
                Timber.tag(TAG).d("Remote playback error detected, refreshing stream URL")
                handleExpiredUrlError(mediaId)
                return
            }

            !isNetworkConnected.value -> {
                Timber.tag(TAG).d("Network disconnected, waiting for connection")
                waitOnNetworkError()
                return
            }
            isNetworkRelatedError(error) -> {
                Timber.tag(TAG).d("Network-related error detected, handling as generic IO error")
                handleGenericIOError(mediaId)
                return
            }
        }

        
        if (error.errorCode == PlaybackException.ERROR_CODE_IO_UNSPECIFIED ||
            error.errorCode == PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS) {
            Timber.tag(TAG).d("IO error detected (${error.errorCode}), attempting recovery")
            handleGenericIOError(mediaId)
            return
        }

        
        if (dataStore.get(AutoSkipNextOnErrorKey, false)) {
            Timber.tag(TAG).d("Auto-skipping to next track due to unrecoverable error")
            skipOnError()
        } else {
            Timber.tag(TAG).d("Stopping playback due to unrecoverable error")
            stopOnError()
        }
    }

    
    private fun performAggressiveCacheClear(mediaId: String) {
        Timber.tag(TAG).d("Performing aggressive cache clear for $mediaId")

        invalidateSongUrls(mediaId)

        
        try {
            playerCache.removeResource(mediaId)
            Timber.tag(TAG).d("Cleared player cache for $mediaId")
        } catch (e: Exception) {
            Timber.tag(TAG).e(e, "Failed to clear player cache for $mediaId")
        }

        
        try {
            YTPlayerUtils.forceRefreshForVideo(mediaId)
            Timber.tag(TAG).d("Cleared decryption caches for $mediaId")
        } catch (e: Exception) {
            Timber.tag(TAG).e(e, "Failed to clear decryption caches for $mediaId")
        }
    }

    
    /** Drops every cached stream URL of [mediaId], whatever quality it was cached under. */
    private fun invalidateSongUrls(mediaId: String) {
        songUrlCache.keys.filter { it.startsWith("${mediaId}_") }.forEach { songUrlCache.remove(it) }
    }

    private fun hasExceededRetryLimit(mediaId: String): Boolean {
        val currentRetries = currentMediaIdRetryCount[mediaId] ?: 0
        return currentRetries >= MAX_RETRY_PER_SONG
    }

    
    private fun incrementRetryCount(mediaId: String) {
        val currentRetries = currentMediaIdRetryCount[mediaId] ?: 0
        currentMediaIdRetryCount[mediaId] = currentRetries + 1
        Timber.tag(TAG).d("Retry count for $mediaId: ${currentRetries + 1}/$MAX_RETRY_PER_SONG")
    }

    
    private fun resetRetryCount(mediaId: String) {
        currentMediaIdRetryCount.remove(mediaId)
        recentlyFailedSongs.remove(mediaId)
        rateLimitRetryCount.remove(mediaId)
    }

    
    private fun markSongAsFailed(mediaId: String) {
        recentlyFailedSongs.add(mediaId)
        currentMediaIdRetryCount.remove(mediaId)

        
        failedSongsClearJob?.cancel()
        failedSongsClearJob = scope.launch {
            delay(5 * 60 * 1000L) 
            recentlyFailedSongs.clear()
            Timber.tag(TAG).d("Cleared recently failed songs list")
        }
    }

    
    private fun handleAudioRendererError(mediaId: String?) {
        if (mediaId == null) {
            handleFinalFailure()
            return
        }

        incrementRetryCount(mediaId)

        retryJob?.cancel()
        retryJob = scope.launch {
            try {
                
                val wasPlaying = player.playWhenReady
                player.pause()
                Timber.tag(TAG).d("Paused playback due to AudioTrack error")

                
                
                delay(RETRY_DELAY_MS * 3) 

                
                if (!playerInitialized.value) {
                    Timber.tag(TAG).w("Player no longer initialized, aborting AudioTrack recovery")
                    return@launch
                }

                val currentIndex = player.currentMediaItemIndex
                if (currentIndex != C.INDEX_UNSET) {
                    
                    val currentPosition = player.currentPosition
                    player.seekTo(currentIndex, currentPosition)
                    player.prepare()

                    Timber.tag(TAG).d("Retrying playback for $mediaId after AudioTrack error")

                    
                    if (wasPlaying) {
                        delay(500) 
                        if (hasAudioFocus && playerInitialized.value) {
                            if (castConnectionHandler?.isCasting?.value != true) {
                                player.play()
                            }
                        }
                    }
                } else {
                    Timber.tag(TAG).w("Invalid media item index during AudioTrack recovery")
                    handleFinalFailure()
                }
            } catch (e: Exception) {
                Timber.tag(TAG).e(e, "Error during AudioTrack error recovery")
                handleFinalFailure()
            }
        }
    }

    
    private fun handleRangeNotSatisfiableError(mediaId: String?) {
        if (mediaId == null) {
            handleFinalFailure()
            return
        }

        incrementRetryCount(mediaId)

        retryJob?.cancel()
        retryJob = scope.launch {
            
            performAggressiveCacheClear(mediaId)

            delay(RETRY_DELAY_MS)

            
            if (player.currentMediaItem?.mediaId != mediaId) {
                Timber.tag(TAG).d("Skipping stale 416 retry for $mediaId")
                return@launch
            }

            val currentIndex = player.currentMediaItemIndex
            player.seekTo(currentIndex, 0)
            player.prepare()

            Timber.tag(TAG).d("Retrying playback for $mediaId after 416 error (from position 0)")
        }
    }

    
    private fun handlePageReloadError(mediaId: String?) {
        if (mediaId == null) {
            handleFinalFailure()
            return
        }

        incrementRetryCount(mediaId)

        retryJob?.cancel()
        retryJob = scope.launch {
            Timber.tag(TAG).d("Handling page reload error for $mediaId")

            
            performAggressiveCacheClear(mediaId)

            val retryPosition = player.currentPosition
            val retryIndex = player.currentMediaItemIndex
            delay(RETRY_DELAY_MS)

            
            if (player.currentMediaItem?.mediaId != mediaId ||
                player.currentMediaItemIndex != retryIndex
            ) {
                Timber.tag(TAG).d("Skipping stale page-reload retry for $mediaId")
                return@launch
            }

            player.seekTo(retryIndex, retryPosition)
            player.prepare()

            Timber.tag(TAG).d("Retrying playback for $mediaId after page reload error")
        }
    }

    
    private fun handleExpiredUrlError(mediaId: String?) {
        if (mediaId == null) {
            handleFinalFailure()
            return
        }

        incrementRetryCount(mediaId)

        invalidateSongUrls(mediaId)
        Timber.tag(TAG).d("Cleared cached URL for $mediaId")

        
        try {
            YTPlayerUtils.forceRefreshForVideo(mediaId)
        } catch (e: Exception) {
            Timber.tag(TAG).e(e, "Failed to clear decryption caches")
        }

        retryJob?.cancel()
        retryJob = scope.launch {
            // Give the network a beat before retrying: an instant prepare() on a
            // flaky connection fails straight back and burns the retry budget,
            // which is how playback ends up dead after a couple of seconds.
            val retryPosition = player.currentPosition
            val retryIndex = player.currentMediaItemIndex
            val retryPlayWhenReady = player.playWhenReady
            delay(RETRY_DELAY_MS)

            // Stale-retry guard: if the user already skipped/seeked/paused while we
            // were waiting, do NOT yank the player back to the old position.
            if (player.currentMediaItem?.mediaId != mediaId ||
                player.currentMediaItemIndex != retryIndex ||
                player.currentPosition != retryPosition ||
                player.playWhenReady != retryPlayWhenReady
            ) {
                Timber.tag(TAG).d("Skipping stale 403 retry for $mediaId")
                return@launch
            }

            player.seekTo(retryIndex, retryPosition)
            player.prepare()

            Timber.tag(TAG).d("Retrying playback for $mediaId after 403 error")
        }
    }

    /**
     * Cache file vanished mid-playback (ENOENT). Keep the current item and
     * position; a plain re-prepare makes the resolver fetch a fresh source.
     */
    private fun handleFileNotFoundError(mediaId: String?) {
        if (mediaId == null) {
            handleFinalFailure()
            return
        }

        incrementRetryCount(mediaId)

        retryJob?.cancel()
        retryJob = scope.launch {
            val retryPosition = player.currentPosition
            val retryIndex = player.currentMediaItemIndex
            if (retryIndex == C.INDEX_UNSET) {
                Timber.tag(TAG).w("Invalid media item index during file-not-found recovery")
                handleFinalFailure()
                return@launch
            }
            delay(RETRY_DELAY_MS)

            if (player.currentMediaItem?.mediaId != mediaId ||
                player.currentMediaItemIndex != retryIndex
            ) {
                Timber.tag(TAG).d("Skipping stale ENOENT retry for $mediaId")
                return@launch
            }

            player.seekTo(retryIndex, retryPosition)
            player.prepare()

            Timber.tag(TAG).d("Retrying playback for $mediaId after IO_FILE_NOT_FOUND")
        }
    }

    
    /**
     * The host answered 429/503: waiting is the fix, because the same URL starts working again once
     * the pacing window passes. The song keeps its cached bytes and its resolved URL; only the
     * retry delay grows (3s, 6s, 12s, 24s) and finally gives up, so a permanently refusing host
     * still ends up skipping instead of retrying forever.
     */
    private fun handleRateLimitedError(mediaId: String?) {
        if (mediaId == null) {
            handleFinalFailure()
            return
        }

        lastAddonRateLimitAtMs = System.currentTimeMillis()
        val attempts = (rateLimitRetryCount[mediaId] ?: 0) + 1
        rateLimitRetryCount[mediaId] = attempts

        if (attempts > MAX_RATE_LIMIT_RETRIES) {
            Timber.tag(TAG).w("Stream host still pacing $mediaId after $attempts attempts, giving up")
            rateLimitRetryCount.remove(mediaId)
            markSongAsFailed(mediaId)
            handleFinalFailure()
            return
        }

        val waitMs = RATE_LIMIT_BACKOFF_MS * attempts
        retryJob?.cancel()
        retryJob =
            scope.launch {
                delay(waitMs)
                if (!playerInitialized.value) return@launch
                val currentIndex = player.currentMediaItemIndex
                if (currentIndex == C.INDEX_UNSET) {
                    handleFinalFailure()
                    return@launch
                }
                val currentPosition = player.currentPosition
                player.seekTo(currentIndex, currentPosition)
                player.prepare()
                if (player.playWhenReady) {
                    player.play()
                }

                Timber.tag(TAG)
                    .i("Retrying $mediaId after ${waitMs}ms: the stream host paced us (attempt $attempts)")
            }
    }

    private fun handleGenericIOError(mediaId: String?) {
        if (mediaId == null) {
            handleFinalFailure()
            return
        }

        incrementRetryCount(mediaId)

        retryJob?.cancel()
        retryJob = scope.launch {
            performAggressiveCacheClear(mediaId)

            val retryPosition = player.currentPosition
            val retryIndex = player.currentMediaItemIndex
            val retryPlayWhenReady = player.playWhenReady
            delay(RETRY_DELAY_MS)

            if (player.currentMediaItem?.mediaId != mediaId ||
                player.currentMediaItemIndex != retryIndex ||
                player.currentPosition != retryPosition ||
                player.playWhenReady != retryPlayWhenReady
            ) {
                Timber.tag(TAG).d("Skipping stale generic-IO retry for $mediaId")
                return@launch
            }

            player.seekTo(retryIndex, retryPosition)
            player.prepare()
            // prepare() alone can leave the player stuck paused after a network
            // error; explicitly resume when playback was requested.
            if (player.playWhenReady) {
                player.play()
            }

            Timber.tag(TAG).d("Retrying playback for $mediaId after generic IO error")
        }
    }

    
    private fun handleFinalFailure() {
        if (dataStore.get(AutoSkipNextOnErrorKey, false)) {
            Timber.tag(TAG).d("All recovery attempts exhausted, auto-skipping to next track")
            skipOnError()
        } else if (player.nextMediaItemIndex != C.INDEX_UNSET) {
            // Previously this branch paused the player outright, so ONE unplayable song
            // froze the entire queue ("some songs in the playlist don't play" — the rest
            // never started either). Advance past the dead track instead; skipOnError()'s
            // consecutivePlaybackErr guard (MAX_CONSECUTIVE_ERR) still stops a fully
            // broken queue from cycling forever.
            Timber.tag(TAG).w("All recovery attempts exhausted, advancing past failed track")
            skipOnError()
        } else {
            Timber.tag(TAG).d("All recovery attempts exhausted, stopping playback (end of queue)")
            stopOnError()
        }
    }

    override fun onDeviceVolumeChanged(volume: Int, muted: Boolean) {
        super.onDeviceVolumeChanged(volume, muted)
        val pauseOnMute = dataStore.get(PauseOnMute, false)

        if ((volume == 0 || muted) && pauseOnMute) {
            if (player.isPlaying) {
                wasPlayingBeforeVolumeMute = true
                isPausedByVolumeMute = true
                player.pause()
            }
        } else if (volume > 0 && !muted && pauseOnMute) {
            if (wasPlayingBeforeVolumeMute && !player.isPlaying && castConnectionHandler?.isCasting?.value != true) {
                wasPlayingBeforeVolumeMute = false
                isPausedByVolumeMute = false
                player.play()
            }
        }
    }

    private fun createCacheDataSource(): CacheDataSource.Factory =
        CacheDataSource
            .Factory()
            .setCache(downloadCache)
            .setUpstreamDataSourceFactory(
                CacheDataSource
                    .Factory()
                    .setCache(playerCache)
                    .setUpstreamDataSourceFactory(
                        // Ranged requests keep googlevideo from pacing the stream
                        // down to playback speed: bounded ranges are served at line
                        // rate, which is what lets the buffer actually build.
                        com.epsilonmusic.app.playback.ChunkedDataSource.Factory(
                            OkHttpDataSource.Factory(
                            OkHttpClient
                                    .Builder()
                                    .connectTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
                                    .readTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
                                    .retryOnConnectionFailure(true)
                                    .dns(object : Dns {
                                        override fun lookup(hostname: String): List<InetAddress> {
                                            val addresses = Dns.SYSTEM.lookup(hostname)
                                            return when (this@MusicService.ipVersion) {
                                                IpVersion.IPV4 -> addresses.filter { it is Inet4Address }.ifEmpty { addresses }
                                                IpVersion.IPV6 -> addresses.filter { it is Inet6Address }.ifEmpty { addresses }
                                                IpVersion.AUTO -> addresses
                                            }
                                        }
                                    })
                                    .proxy(YouTube.proxy)
                                    .proxyAuthenticator { _, response ->
                                        YouTube.proxyAuth?.let { auth ->
                                            response.request.newBuilder()
                                                .header("Proxy-Authorization", auth)
                                                .build()
                                        } ?: response.request
                                    }
                                    .build()
                            ),
                            1024L * 1024
                        )
                    )
            ).setCacheWriteDataSinkFactory(null)
            .setFlags(FLAG_IGNORE_CACHE_ON_ERROR)

    
    private var isSilenceSkipping = false

    private fun resetInstantSilenceSkip() {
        silenceSkipJob?.cancel()
        silenceSkipJob = null
        playerSilenceProcessors.values.forEach { it.resetTracking() }
    }

    private fun handleLongSilenceDetected() {
        if (!instantSilenceSkipEnabled.value) return
        if (silenceSkipJob?.isActive == true) return

        silenceSkipJob = scope.launch {
            
            delay(200)
            performInstantSilenceSkip()
        }
    }

    private suspend fun performInstantSilenceSkip() {
        val targetMediaId = player.currentMediaItem?.mediaId ?: return
        val duration = player.duration.takeIf { it != C.TIME_UNSET && it > 0 } ?: return
        if (duration <= INSTANT_SILENCE_SKIP_STEP_MS) return

        isSilenceSkipping = true
        try {
            var hops = 0
            val silenceProcessor = playerSilenceProcessors[player] ?: return
            while (
                coroutineContext.isActive &&
                    instantSilenceSkipEnabled.value &&
                    player.currentMediaItem?.mediaId == targetMediaId &&
                    silenceProcessor.isCurrentlySilent()
            ) {
                val current = player.currentPosition
                val target = (current + INSTANT_SILENCE_SKIP_STEP_MS).coerceAtMost(duration - 500)

                if (target <= current) break

                
                silenceProcessor.resetTracking()
                player.seekTo(target)
                hops++

                if (hops >= 80 || target >= duration - 500) break

                delay(INSTANT_SILENCE_SKIP_SETTLE_MS)
            }
            if (hops > 0) {
                Timber.tag(TAG).d("Silence skip: jumped $hops times")
            }
        } finally {
            isSilenceSkipping = false
        }
    }

    private fun updateListenBrainz(title: String, artistNames: String, releaseName: String, durationMs: Long, isFinished: Boolean, startMs: Long = 0, endMs: Long = 0, positionMs: Long = 0) {
        val cleanToken = listenBrainzToken.trim()
        if (!listenBrainzEnabled || cleanToken.isBlank()) return
        scope.launch {
            if (isFinished) {
                com.epsilonmusic.app.ui.screens.settings.ListenBrainzManager.submitFinished(
                    context = this@MusicService,
                    token = cleanToken,
                    title = title,
                    artistNames = artistNames,
                    releaseName = releaseName,
                    durationMs = durationMs,
                    startMs = startMs,
                    endMs = endMs
                )
            } else {
                com.epsilonmusic.app.ui.screens.settings.ListenBrainzManager.submitPlayingNow(
                    context = this@MusicService,
                    token = cleanToken,
                    title = title,
                    artistNames = artistNames,
                    releaseName = releaseName,
                    durationMs = durationMs,
                    positionMs = positionMs
                )
            }
        }
    }

    private fun currentPresenceSong(): Song? {
        val mediaId = player.currentMediaItem?.mediaId ?: return null
        return runBlocking(Dispatchers.IO) { database.song(mediaId).firstOrNull() }
    }

    private fun ensurePresenceManager() {
        if (DiscordPresenceManager.lastRpcStartTime != null && lastPresenceToken != null) {
            if (dataStore.get(EnableDiscordRPCKey, true) && dataStore.get(DiscordTokenKey, "").isNotBlank()) {
                DiscordPresenceManager.restart()
            }
            return
        }

        scope.launch {
            if (!dataStore.get(EnableDiscordRPCKey, true)) {
                if (DiscordPresenceManager.lastRpcStartTime != null) {
                    try { DiscordPresenceManager.stop() } catch (_: Exception) {}
                    lastPresenceToken = null
                }
                return@launch
            }

            val key = dataStore.get(DiscordTokenKey, "")
            if (key.isBlank()) {
                if (DiscordPresenceManager.lastRpcStartTime != null) {
                    try { DiscordPresenceManager.stop() } catch (_: Exception) {}
                    lastPresenceToken = null
                }
                return@launch
            }

            if (DiscordPresenceManager.lastRpcStartTime != null && lastPresenceToken == key) {
                return@launch
            }

            try {
                DiscordPresenceManager.stop()
                DiscordPresenceManager.start(
                    context = this@MusicService,
                    token = key,
                    songProvider = { currentPresenceSong() },
                    positionProvider = { player.currentPosition },
                    isPausedProvider = { !player.isPlaying }
                )
                lastPresenceToken = key
            } catch (ex: Exception) {
                Timber.tag(TAG).e(ex, "Failed to start presence manager")
            }
        }
    }

    private fun createDataSourceFactory(): DataSource.Factory {
        return ResolvingDataSource.Factory(
            DefaultDataSource.Factory(this, createCacheDataSource())
        ) { dataSpec ->
            val mediaId = dataSpec.key ?: error("No media id")
            val resolutionGeneration = preferredAddonGeneration.get()
            if (mediaId.isLocalMediaId()) {
                val localUri = android.net.Uri.parse(mediaId)
                try {
                    contentResolver.openFileDescriptor(localUri, "r")?.close()
                } catch (e: java.io.FileNotFoundException) {
                    throw androidx.media3.common.PlaybackException("Local file deleted", e, androidx.media3.common.PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND)
                }
                return@Factory dataSpec
            }


            
            var shouldBypassCache = bypassCacheForQualityChange.contains(mediaId)

            val dbFormat = runBlocking(Dispatchers.IO) { database.format(mediaId).firstOrNull() }
            val dbSong = runBlocking(Dispatchers.IO) { database.song(mediaId).firstOrNull() }

            val cachedLength = androidx.media3.datasource.cache.ContentMetadata.getContentLength(downloadCache.getContentMetadata(mediaId))
                .takeIf { it != androidx.media3.common.C.LENGTH_UNSET.toLong() } ?: dbFormat?.contentLength ?: -1L
            val isFullyDownloaded =
                (cachedLength > 0 && downloadCache.isCached(mediaId, 0, cachedLength)) ||
                    (dbSong?.song?.isDownloaded == true && downloadCache.getCachedSpans(mediaId).isNotEmpty()) ||
                    (downloadCache.getCachedSpans(mediaId).isNotEmpty() && (!isNetworkConnected.value || cachedLength <= 0))

            val activeQualityInCache = songUrlCache.keys.find { it.startsWith("${mediaId}_") }
                ?.substringAfterLast("_")
                ?.let {
                    runCatching { com.epsilonmusic.app.constants.AudioQuality.valueOf(it) }.getOrNull()
                }
            val lockedQuality = activeQualityInCache ?: getEffectiveAudioQuality()

            val preferExtensionAudio = runCatching { dataStore.get(PreferExtensionAudioKey, true) }.getOrDefault(true)
            val isDataSaver = runCatching { dataStore.get(com.epsilonmusic.app.constants.DataSaverEnabledKey, false) }.getOrDefault(false)
            val canUseAddon =
                !isDataSaver &&
                    (preferExtensionAudio || lockedQuality.permitsAddons()) &&
                    addonAllowedFor(mediaId) &&
                    losslessFitsNetwork(lockedQuality)
            val hasEnabledAddons = runBlocking(Dispatchers.IO) { extensionManager.hasEnabledAddons() }
            val canBypassForAddon = canUseAddon && hasEnabledAddons
            if (hasEnabledAddons && !canUseAddon) {
                // Logged in release builds too: why a song plays from YouTube is otherwise invisible.
                val reason =
                    when {
                        isDataSaver -> "data saver"
                        !(preferExtensionAudio || lockedQuality.permitsAddons()) -> "quality $lockedQuality"
                        isRateLimitedRecently() -> "host paced us (429/503) less than 2 min ago"
                        addonFallbackUntil.containsKey(mediaId) -> "its addon stream failed recently"
                        System.currentTimeMillis() - lastAddonStallAtMs < ADDON_STALL_COOLDOWN_MS ->
                            "playback stalled on lossless recently"
                        else ->
                            "throughput ${bandwidthMeter.bitrateEstimate / 1000} kbit/s below lossless " +
                                "(quality $lockedQuality)"
                    }
                android.util.Log.i("ExtensionManager", "Not using the addon for $mediaId: $reason")
            }

            val cachedStream =
                songUrlCache["${mediaId}_${lockedQuality.name}"]
                    ?.takeIf { it.expiresAtMs > System.currentTimeMillis() }

            if (!shouldBypassCache) {
                if (isFullyDownloaded) {
                    if (hasEnabledAddons) {
                        android.util.Log.i("ExtensionManager", "Not using the addon for $mediaId: it is downloaded")
                    }
                    scope.launch(Dispatchers.IO) { recoverSong(mediaId, isOfflinePlayback = true) }
                    return@Factory dataSpec
                }

                // A cached link is used only when it is from the source this song should play from now.
                if (
                    cachedStream != null &&
                        cachedStream.isFromExtension == canBypassForAddon &&
                        (!mediaId.startsWith("addon_") || cachedStream.isFromExtension) &&
                        isPreferredAddonGenerationCurrent(resolutionGeneration)
                ) {
                    if (downloadCache.isCached(
                            mediaId,
                            dataSpec.position,
                            if (dataSpec.length >= 0) dataSpec.length else 1
                        )
                    ) {
                        scope.launch(Dispatchers.IO) { recoverSong(mediaId, isOfflinePlayback = true) }
                        return@Factory cachedStream.resolve(dataSpec)
                    }

                    if (playerCache.isCached(mediaId, dataSpec.position, CHUNK_LENGTH)) {
                        scope.launch(Dispatchers.IO) { recoverSong(mediaId, isOfflinePlayback = true) }
                        return@Factory cachedStream.resolve(dataSpec)
                    }

                    scope.launch(Dispatchers.IO) { recoverSong(mediaId, isOfflinePlayback = true) }
                    return@Factory cachedStream.resolve(dataSpec)
                }
            } else {
                Timber.tag("MusicService").i("BYPASSING CACHE for $mediaId due to quality change")
            }

            Timber.tag("MusicService").i("FETCHING STREAM: $mediaId | quality=$lockedQuality")
            var isAddonStream = false
            val playbackData = runBlocking(Dispatchers.IO) {
                // Use metadata of the item actually being resolved, not the
                // currently playing item: ExoPlayer resolves N+1 while the current
                // item is still N, which used to search/addon-resolve the wrong
                // song and cache its URL under N+1 (same audio repeated, metadata
                // correct). Player getters must run on the application (main) thread.
                val (queueItem, currentMeta) = runCatching {
                    kotlinx.coroutines.withContext(Dispatchers.Main) {
                        val item = player.findNextMediaItemById(mediaId)
                            ?: player.mediaItems.find { it.mediaId == mediaId }
                        // Last resort only when it really is the same track.
                        val current = player.currentMediaItem?.takeIf { it.mediaId == mediaId }?.mediaMetadata
                        item to current
                    }
                }.getOrNull() ?: (null to null)
                val queueMeta = queueItem?.metadata
                val queueMediaMetadata = queueItem?.mediaMetadata
                val knownTitle = dbSong?.song?.title
                    ?: queueMeta?.title?.takeIf { it.isNotBlank() }
                    ?: queueMediaMetadata?.title?.toString()?.takeIf { it.isNotBlank() }
                    ?: currentMeta?.title?.toString()
                val knownArtist = dbSong?.artists?.joinToString { it.name }?.replace(" - Topic", "")
                    ?: queueMeta?.artists?.joinToString(", ") { it.name }?.takeIf { it.isNotBlank() }
                    ?: queueMediaMetadata?.artist?.toString()?.takeIf { it.isNotBlank() }
                    ?: currentMeta?.artist?.toString()
                val knownDuration = dbSong?.song?.duration?.let { if (it > 0) it * 1000L else null }
                    ?: queueMeta?.duration?.takeIf { it > 0 }?.times(1000L)

                val extStream =
                    if (canUseAddon && hasEnabledAddons) {
                        extensionManager.resolveStream(
                            knownTitle,
                            knownArtist,
                            knownDuration,
                            mediaId,
                            runCatching { dataStore.get(PreferredAudioAddonIdKey, "") }.getOrDefault("").takeIf { it.isNotBlank() },
                        )
                    } else null
                Timber.tag("MusicService").e("ADDON STREAM RESULT: url=${extStream?.url} format=${extStream?.format} quality=${extStream?.quality} audioQuality=${extStream?.audioQuality}")
                if (extStream != null) {
                    isAddonStream = true
                    val flac = extStream.format.contains("flac", ignoreCase = true)
                    Result.success(PlaybackData(
                        audioConfig = null,
                        videoDetails = null,
                        playbackTracking = null,
                        format = PlayerResponse.StreamingData.Format(
                            itag = 0,
                            url = extStream.url,
                            mimeType = if (flac) "audio/flac" else "audio/mpeg",
                            bitrate = if (flac) 1411000 else 320000,
                            width = null,
                            height = null,
                            contentLength = null,
                            quality = extStream.quality,
                            fps = null,
                            qualityLabel = null,
                            averageBitrate = if (flac) 1411000 else 320000,
                            audioQuality = "AUDIO_QUALITY_LOSSLESS",
                            approxDurationMs = null,
                            audioSampleRate = if (flac) 44100 else 48000,
                            audioChannels = 2,
                            loudnessDb = null,
                            lastModified = null,
                            signatureCipher = null,
                            cipher = null,
                            audioTrack = null
                        ),
                        streamUrl = extStream.url,
                        streamExpiresInSeconds = 3600
                    ))
                } else if (mediaId.startsWith("addon_")) {
                    throw PlaybackException(
                        "This add-on track could not be resolved. Enable its audio extension or choose another source.",
                        null,
                        PlaybackException.ERROR_CODE_REMOTE_ERROR
                    )
                } else if (cachedStream != null) {
                    // Extension didn't have this song or failed, but we already have a valid cached YouTube stream!
                    // Use it directly with zero network delay
                    Result.success(PlaybackData(
                        audioConfig = null,
                        videoDetails = null,
                        playbackTracking = null,
                        format = PlayerResponse.StreamingData.Format(
                            itag = 0,
                            url = cachedStream.url,
                            mimeType = "audio/webm",
                            bitrate = 160000,
                            width = null,
                            height = null,
                            contentLength = null,
                            quality = lockedQuality.name,
                            fps = null,
                            qualityLabel = null,
                            averageBitrate = 160000,
                            audioQuality = "AUDIO_QUALITY_MEDIUM",
                            approxDurationMs = null,
                            audioSampleRate = 48000,
                            audioChannels = 2,
                            loudnessDb = null,
                            lastModified = null,
                            signatureCipher = null,
                            cipher = null,
                            audioTrack = null
                        ),
                        streamUrl = cachedStream.url,
                        streamExpiresInSeconds = ((cachedStream.expiresAtMs - System.currentTimeMillis()) / 1000L).coerceAtLeast(60L).toInt()
                    ))
                } else {
                    YTPlayerUtils.playerResponseForPlayback(
                        videoId = mediaId,
                        audioQuality = youtubeQualityFor(lockedQuality),
                        connectivityManager = connectivityManager
                    )
                }
            }.getOrElse { throwable ->
                // If YouTube Music failed to resolve a stream, fall back to the enabled
                // built-in extra source (Monochrome) before giving up.
                val extra = runBlocking(Dispatchers.IO) {
                    val dbSong = database.song(mediaId).firstOrNull()
                    val knownArtist = dbSong?.artists?.joinToString { it.name }?.replace(" - Topic", "")
                    val knownTitle = dbSong?.song?.title
                    ExtraAudioSources.resolveStream(
                        title = knownTitle.orEmpty(),
                        artist = knownArtist.orEmpty(),
                        durationMs = dbSong?.song?.duration?.takeIf { it > 0 }?.times(1000L),
                        enableMonochrome = dataStore.get(MonochromeSourceEnabledKey, false),
                    )
                }
                if (extra != null) {
                    val stream = ResolvedStream(
                        url = extra.url,
                        expiresAtMs = System.currentTimeMillis() + 60 * 60 * 1000L,
                        headers = com.epsilonmusic.app.utils.PlayerClient.forStreamUrl(extra.url).mediaHeaders(),
                        isFromExtension = false,
                    )
                    if (
                        !cacheStreamIfCurrentPreferredAddonGeneration(
                            resolutionGeneration,
                            "${mediaId}_${lockedQuality.name}",
                            stream
                        )
                    ) {
                        throw PlaybackException(
                            "Audio source changed while resolving the stream.",
                            null,
                            PlaybackException.ERROR_CODE_REMOTE_ERROR
                        )
                    }
                    return@Factory stream.resolve(dataSpec.buildUpon().setKey(mediaId).build())
                }
                when (throwable) {
                    is PlaybackException -> throw throwable

                    is java.net.ConnectException, is java.net.UnknownHostException -> {
                        throw PlaybackException(
                            getString(R.string.error_no_internet),
                            throwable,
                            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED
                        )
                    }

                    is java.net.SocketTimeoutException -> {
                        throw PlaybackException(
                            getString(R.string.error_timeout),
                            throwable,
                            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT
                        )
                    }

                    else -> throw PlaybackException(
                        getString(R.string.error_unknown),
                        throwable,
                        PlaybackException.ERROR_CODE_REMOTE_ERROR
                    )
                }
            }

            if (!isPreferredAddonGenerationCurrent(resolutionGeneration)) {
                throw PlaybackException(
                    "Audio source changed while resolving the stream.",
                    null,
                    PlaybackException.ERROR_CODE_REMOTE_ERROR
                )
            }
            val nonNullPlayback = requireNotNull(playbackData) {
                getString(R.string.error_unknown)
            }
            run {
                val format = nonNullPlayback.format
                
                var targetCacheKey = mediaId
                
                if (dbFormat != null && shouldBypassCache) {
                    Timber.tag(TAG).i("Bypassed cache. Using custom cache key to prevent intercept.")
                    targetCacheKey = "${mediaId}_diff"
                }

                val loudnessDb = nonNullPlayback.audioConfig?.loudnessDb
                val perceptualLoudnessDb = nonNullPlayback.audioConfig?.perceptualLoudnessDb

                Timber.tag(TAG).d("Storing format for $mediaId with loudnessDb: $loudnessDb, perceptualLoudnessDb: $perceptualLoudnessDb")
                if (loudnessDb == null && perceptualLoudnessDb == null) {
                    Timber.tag(TAG).w("No loudness data available from YouTube for video: $mediaId")
                }

                if (!isFullyDownloaded || targetCacheKey == mediaId) {
                    database.query {
                        upsert(
                            FormatEntity(
                                id = mediaId,
                                itag = format.itag,
                                mimeType = format.mimeType.split(";")[0],
                                codecs = if (format.mimeType.contains("flac", ignoreCase = true)) "flac"
                                    else format.mimeType.substringAfter("codecs=", "\"\"").substringBefore(";").removeSurrounding("\"").takeIf { it.isNotEmpty() } ?: "unknown",
                                bitrate = format.bitrate,
                                sampleRate = format.audioSampleRate,
                                contentLength = format.contentLength ?: 0L,
                                loudnessDb = loudnessDb,
                                perceptualLoudnessDb = perceptualLoudnessDb,
                                playbackUrl = nonNullPlayback.playbackTracking?.videostatsPlaybackUrl?.baseUrl
                            )
                        )
                    }
                }
                scope.launch(Dispatchers.IO) { recoverSong(mediaId, nonNullPlayback) }

                
                if (bypassCacheForQualityChange.remove(mediaId)) {
                    Timber.tag("MusicService").d("Cleared bypass cache flag for $mediaId after fresh fetch")
                }

                val stream = ResolvedStream.from(nonNullPlayback, isFromExtension = isAddonStream)
                if (
                    !cacheStreamIfCurrentPreferredAddonGeneration(
                        resolutionGeneration,
                        "${mediaId}_${lockedQuality.name}",
                        stream
                    )
                ) {
                    throw PlaybackException(
                        "Audio source changed while resolving the stream.",
                        null,
                        PlaybackException.ERROR_CODE_REMOTE_ERROR
                    )
                }
                if (targetCacheKey == mediaId && !isFullyDownloaded) {
                    claimPlayerCache(mediaId, isAddonStream, dbFormat?.codecs, lockedQuality)
                }
                return@Factory stream.resolve(dataSpec.buildUpon().setKey(targetCacheKey).build())
            }
        }
    }

    private fun createMediaSourceFactory() =
        DefaultMediaSourceFactory(
            createDataSourceFactory(),
            androidx.media3.extractor.DefaultExtractorsFactory()
        )

    private fun createRenderersFactory(
        eqProcessor: CustomEqualizerAudioProcessor,
        silenceProcessor: SilenceDetectorAudioProcessor,
        duckProcessor: AutomixDuckAudioProcessor,
    ) =
        object : DefaultRenderersFactory(this) {
            override fun buildAudioSink(
                context: Context,
                enableFloatOutput: Boolean,
                enableAudioTrackPlaybackParams: Boolean,
            ) = DefaultAudioSink
                .Builder(this@MusicService)
                .setEnableFloatOutput(enableFloatOutput)
                .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
                .setAudioProcessorChain(
                    DefaultAudioSink.DefaultAudioProcessorChain(

                        arrayOf(
                            eqProcessor,
                            duckProcessor,
                            silenceProcessor,
                        ),
                        SilenceSkippingAudioProcessor(2_000_000, 20_000, 256),
                        SonicAudioProcessor(),
                    ),
                ).build()
        }

    override fun onPlaybackStatsReady(
        eventTime: AnalyticsListener.EventTime,
        playbackStats: PlaybackStats,
    ) {
        val mediaItem = eventTime.timeline.getWindow(eventTime.windowIndex, Timeline.Window()).mediaItem
        val historyDurationMs = dataStore[HistoryDuration]?.times(1000f) ?: 30000f

        if (playbackStats.totalPlayTimeMs >= historyDurationMs &&
            !dataStore.get(PauseListenHistoryKey, false)
        ) {
            database.query {
                incrementTotalPlayTime(mediaItem.mediaId, playbackStats.totalPlayTimeMs)
                try {
                    insert(
                        Event(
                            songId = mediaItem.mediaId,
                            timestamp = LocalDateTime.now(),
                            playTime = playbackStats.totalPlayTimeMs,
                        ),
                    )
                } catch (_: SQLException) {
                }
            }
        }

        if (playbackStats.totalPlayTimeMs >= historyDurationMs &&
            !dataStore.get(PauseListenHistoryKey, false) &&
            !YouTube.cookie.isNullOrEmpty()
        ) {
            CoroutineScope(Dispatchers.IO).launch {
                val playbackUrl = database.format(mediaItem.mediaId).first()?.playbackUrl
                    ?: YTPlayerUtils.playerResponseForMetadata(mediaItem.mediaId, null)
                        .getOrNull()?.playbackTracking?.videostatsPlaybackUrl?.baseUrl
                playbackUrl?.let {
                    YouTube.registerPlayback(null, playbackUrl)
                        .onFailure {
                            reportException(it)
                        }
                }
            }
        }
    }

    private fun saveQueueToDisk() {
        if (player.mediaItemCount == 0) {
            Timber.tag(TAG).d("Skipping queue save - no media items")
            return
        }

        try {
            
            val timeline = player.currentTimeline
            val shuffledIndicesList = if (!timeline.isEmpty && player.shuffleModeEnabled) {
                val indices = mutableListOf<Int>()
                var index = timeline.getFirstWindowIndex(true)
                while (index != androidx.media3.common.C.INDEX_UNSET) {
                    indices.add(index)
                    index = timeline.getNextWindowIndex(index, androidx.media3.common.Player.REPEAT_MODE_OFF, true)
                }
                indices
            } else null

            val persistQueue = currentQueue.toPersistQueue(
                title = queueTitle,
                items = player.mediaItems.mapNotNull { it.metadata },
                mediaItemIndex = player.currentMediaItemIndex,
                position = player.currentPosition
            ).copy(shuffledIndices = shuffledIndicesList)

            val persistAutomix =
                PersistQueue(
                    title = "automix",
                    items = automixItems.value.mapNotNull { it.metadata },
                    mediaItemIndex = 0,
                    position = 0,
                )

            
            val persistPlayerState = PersistPlayerState(
                playWhenReady = player.playWhenReady,
                repeatMode = player.repeatMode,
                shuffleModeEnabled = player.shuffleModeEnabled,
                volume = restorePlayerVolume(playerVolume.value),
                currentPosition = player.currentPosition,
                currentMediaItemIndex = player.currentMediaItemIndex,
                playbackState = player.playbackState
            )

            runCatching {
                filesDir.resolve(PERSISTENT_QUEUE_FILE).outputStream().use { fos ->
                    ObjectOutputStream(fos).use { oos ->
                        oos.writeObject(persistQueue)
                    }
                }
                Timber.tag(TAG).d("Queue saved successfully")
            }.onFailure {
                Timber.tag(TAG).e(it, "Failed to save queue")
                reportException(it)
            }

            runCatching {
            filesDir.resolve(PERSISTENT_AUTOMIX_FILE).outputStream().use { fos ->
                ObjectOutputStream(fos).use { oos ->
                        oos.writeObject(persistAutomix)
                    }
                }
                Timber.tag(TAG).d("Automix saved successfully")
            }.onFailure {
                Timber.tag(TAG).e(it, "Failed to save automix")
                reportException(it)
            }

            runCatching {
                filesDir.resolve(PERSISTENT_PLAYER_STATE_FILE).outputStream().use { fos ->
                    ObjectOutputStream(fos).use { oos ->
                        oos.writeObject(persistPlayerState)
                    }
                }
                Timber.tag(TAG).d("Player state saved successfully")
            }.onFailure {
                Timber.tag(TAG).e(it, "Failed to save player state")
                reportException(it)
            }
        } catch (e: Exception) {
            Timber.tag(TAG).e(e, "Error during queue save operation")
            reportException(e)
        }
    }

    override fun onDestroy() {
        isRunning = false
        instanceRef = null
        releasePrebuffered()

        try {
            unregisterReceiver(screenStateReceiver)
        } catch (e: Exception) {
            
        }
        audioManager.unregisterAudioDeviceCallback(audioDeviceCallback)
        castConnectionHandler?.release()
        if (dataStore.get(PersistentQueueKey, true)) {
            saveQueueToDisk()
        }
        DiscordPresenceManager.stop()
        connectivityObserver.unregister()
        releaseWifiLock()
        abandonAudioFocus()
        releaseLoudnessEnhancer()
        try {
            fadingLoudnessEnhancer?.release()
        } catch (e: Exception) {
            Timber.tag(TAG).d(e, "Failed releasing fading enhancer on destroy")
        } finally {
            fadingLoudnessEnhancer = null
        }
        screenOffVolumeKeyController?.release()
        screenOffVolumeKeyController = null
        mediaSession.release()
        player.removeListener(this)
        player.removeListener(sleepTimer)
        playerSilenceProcessors.remove(player)
        
        
        
        player.release()
        discordUpdateJob?.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?) = super.onBind(intent) ?: binder

    override fun onTaskRemoved(rootIntent: Intent?) {
        super.onTaskRemoved(rootIntent)

        // Keep background playback alive when the user dismisses the UI while a song is
        // actually playing. If playback is paused/stopped, however, there is no reason to
        // retain the foreground service or its MediaSession notification.
        if (::player.isInitialized && !player.isPlaying) {
            Timber.tag(TAG).d("App task removed while playback is inactive; stopping service")

            // Stop the playback engine first so Media3 cannot promote the service again and
            // recreate the notification after it has been dismissed.
            player.stop()

            // Remove both the foreground-service notification and any notification last
            // published by Media3's notification provider.
            stopForeground(STOP_FOREGROUND_REMOVE)
            getSystemService(NotificationManager::class.java)?.cancel(NOTIFICATION_ID)

            // onDestroy() releases the MediaLibrarySession, player, audio focus and other
            // resources. Releasing the session there also removes Android's media controls.
            stopSelf()
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo) = mediaSession

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            MusicWidgetReceiver.ACTION_PLAY_PAUSE -> {
                if (player.isPlaying) player.pause() else player.play()
                updateWidgetUI(player.isPlaying)
            }
            MusicWidgetReceiver.ACTION_LIKE -> {
                toggleLike()
            }
            MusicWidgetReceiver.ACTION_NEXT -> {
                player.seekToNext()
                updateWidgetUI(player.isPlaying)
            }
            MusicWidgetReceiver.ACTION_PREVIOUS -> {
                player.seekToPrevious()
                updateWidgetUI(player.isPlaying)
            }
            MusicWidgetReceiver.ACTION_SHUFFLE -> {
                player.shuffleModeEnabled = !player.shuffleModeEnabled
                updateWidgetUI(player.isPlaying)
            }
            MusicWidgetReceiver.ACTION_REPEAT -> {
                val nextRepeat = when (player.repeatMode) {
                    Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                    Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                    else -> Player.REPEAT_MODE_OFF
                }
                player.repeatMode = nextRepeat
                updateWidgetUI(player.isPlaying)
            }
            MusicWidgetReceiver.ACTION_SKIP_TO_QUEUE_ITEM -> {
                val targetIndex = intent.getIntExtra(MusicWidgetReceiver.EXTRA_QUEUE_INDEX, -1)
                if (targetIndex in 0 until player.mediaItemCount) {
                    player.seekToDefaultPosition(targetIndex)
                    if (!player.isPlaying) player.play()
                    updateWidgetUI(true)
                }
            }
            MusicWidgetReceiver.ACTION_UPDATE_WIDGET -> {
                updateWidgetUI(player.isPlaying)
            }
            "com.epsilonmusic.app.ACTION_CLEAR_SONG_CACHE" -> {
                val songId = intent.getStringExtra("songId")
                if (songId != null) {
                    songUrlCache.keys.filter { it.startsWith("${songId}_") }.forEach {
                        songUrlCache.remove(it)
                    }
                }
            }
        }

        return super.onStartCommand(intent, flags, startId)
    }

    
    private fun updateWidgetUI(
        isPlaying: Boolean,
        skipUnchangedAdaptive: Boolean = false,
    ) {
        scope.launch {
            try {
                val activeMeta =
                    (if (::player.isInitialized) player.currentMetadata else null)
                        ?: currentMediaMetadata.value
                val songData =
                    currentSong.value?.takeIf { activeMeta == null || it.song.id == activeMeta.id }
                val display =
                    resolveWidgetTrackDisplay(
                        songTitle = songData?.song?.title,
                        songArtist = songData?.artists?.joinToString(", ") { it.name },
                        songThumbnailUrl = songData?.song?.thumbnailUrl,
                        metadataTitle = activeMeta?.title,
                        metadataArtist = activeMeta?.artists?.joinToString(", ") { it.name },
                        metadataThumbnailUrl = activeMeta?.thumbnailUrl,
                        fallbackTitle = getString(R.string.no_song_playing),
                        fallbackArtist = getString(R.string.tap_to_open),
                    )
                val songTitle = display.title
                val artistName = display.artist
                val artworkUri = display.artworkUri
                val isLiked = songData?.song?.liked == true

                // Upcoming queue for the adaptive widget (next 50 items in play order)
                val queueItems = mutableListOf<WidgetQueueItem>()
                try {
                    val currentIndex = player.currentMediaItemIndex
                    val timeline = player.currentTimeline
                    val visited = mutableSetOf<Int>()
                    if (!timeline.isEmpty) {
                        val repeatForQueue =
                            if (player.repeatMode == Player.REPEAT_MODE_ALL) Player.REPEAT_MODE_ALL
                            else Player.REPEAT_MODE_OFF
                        var nextIdx = timeline.getNextWindowIndex(currentIndex, repeatForQueue, player.shuffleModeEnabled)
                        while (nextIdx != C.INDEX_UNSET && nextIdx != currentIndex && nextIdx !in visited && queueItems.size < 50) {
                            visited.add(nextIdx)
                            val mediaItem = player.getMediaItemAt(nextIdx)
                            val title = mediaItem.mediaMetadata.title?.toString() ?: "Track ${nextIdx + 1}"
                            val artist = mediaItem.mediaMetadata.artist?.toString() ?: ""
                            queueItems.add(WidgetQueueItem(nextIdx, title, artist, false))
                            nextIdx = timeline.getNextWindowIndex(nextIdx, repeatForQueue, player.shuffleModeEnabled)
                        }
                    }
                    if (queueItems.isEmpty() && player.mediaItemCount > 1) {
                        val count = player.mediaItemCount
                        val upcomingCount = minOf(50, count - 1)
                        for (i in 1..upcomingCount) {
                            val itemIndex = (currentIndex + i) % count
                            val mediaItem = player.getMediaItemAt(itemIndex)
                            val title = mediaItem.mediaMetadata.title?.toString() ?: "Track ${itemIndex + 1}"
                            val artist = mediaItem.mediaMetadata.artist?.toString() ?: ""
                            queueItems.add(WidgetQueueItem(itemIndex, title, artist, false))
                        }
                    }
                } catch (e: Exception) {
                    // Queue is best-effort; widgets still update without it
                }

                widgetManager.updateWidgets(
                    title = songTitle,
                    artist = artistName,
                    artworkUri = artworkUri,
                    isPlaying = isPlaying,
                    isLiked = isLiked,
                    duration = if (player.duration != C.TIME_UNSET) player.duration else 0,
                    currentPosition = player.currentPosition,
                    isShuffle = player.shuffleModeEnabled,
                    repeatMode = player.repeatMode,
                    queueItems = queueItems,
                    skipUnchangedAdaptive = skipUnchangedAdaptive,
                )
            } catch (e: Exception) {
                Timber.tag(TAG).w(e, "Failed to update home screen widgets")
            }
        }
    }

    private var widgetUpdateJob: Job? = null

    private fun startWidgetUpdates() {
        widgetUpdateJob?.cancel()
        widgetUpdateJob = scope.launch {
            while (isActive) {
                if (player.isPlaying) {
                    updateWidgetUI(true, skipUnchangedAdaptive = true)
                }
                delay(200)
            }
        }
    }

    private fun stopWidgetUpdates() {
        widgetUpdateJob?.cancel()
        widgetUpdateJob = null
    }

    private fun shareSong() {
        val songData = currentSong.value
        val songId = songData?.song?.id ?: return

        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, "https://epsilonmusic.ct.ws/watch?v=$songId")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        startActivity(Intent.createChooser(shareIntent, null).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        })
    }

    
    suspend fun getStreamUrl(
        mediaId: String,
        title: String? = null,
        artist: String? = null,
    ): String? = withContext(Dispatchers.IO) {
        val resolutionGeneration = preferredAddonGeneration.get()
        try {
            val dbSong = database.song(mediaId).firstOrNull()
            val knownTitle = title?.takeIf { it.isNotBlank() } ?: dbSong?.song?.title
            val knownArtist =
                artist?.takeIf { it.isNotBlank() }
                    ?: dbSong?.artists?.joinToString(", ") { it.name }?.replace(" - Topic", "")
            val knownDuration = dbSong?.song?.duration?.takeIf { it > 0 }?.times(1000L)
            val preferExtensionAudio = runCatching {
                dataStore.get(PreferExtensionAudioKey, true)
            }.getOrDefault(true)
            val isDataSaver = runCatching {
                dataStore.get(com.epsilonmusic.app.constants.DataSaverEnabledKey, false)
            }.getOrDefault(false)
            val canUseAddon = !isDataSaver && (preferExtensionAudio || audioQuality.permitsAddons())

            if (canUseAddon && extensionManager.hasEnabledAddons()) {
                val extensionStream =
                    extensionManager.resolveStream(
                        knownTitle,
                        knownArtist,
                        knownDuration,
                        mediaId,
                        runCatching { dataStore.get(PreferredAudioAddonIdKey, "") }.getOrDefault("").takeIf { it.isNotBlank() },
                    )
                if (!isPreferredAddonGenerationCurrent(resolutionGeneration)) return@withContext null
                if (extensionStream != null) return@withContext extensionStream.url
            }

            // Add-on IDs are provider-specific synthetic IDs, not YouTube video IDs.
            if (mediaId.startsWith("addon_")) return@withContext null
            if (!isPreferredAddonGenerationCurrent(resolutionGeneration)) return@withContext null

            YTPlayerUtils.playerResponseForPlayback(
                videoId = mediaId,
                audioQuality = audioQuality,
                connectivityManager = connectivityManager,
            )
                .getOrNull()
                ?.streamUrl
                ?.takeIf { isPreferredAddonGenerationCurrent(resolutionGeneration) }
        } catch (e: Exception) {
            timber.log.Timber.e(e, "Failed to get stream URL for Cast")
            null
        }
    }

    
    private fun initializeCast() {
        if (dataStore.get(com.epsilonmusic.app.constants.EnableGoogleCastKey, true)) {
            try {
                castConnectionHandler = CastConnectionHandler(this, scope, this)
                if (castConnectionHandler?.initialize() != true) {
                    castConnectionHandler?.release()
                    castConnectionHandler = null
                    timber.log.Timber.w("Google Cast not available on this device")
                } else {
                    timber.log.Timber.d("Google Cast initialized")
                }
            } catch (e: RuntimeException) {
                timber.log.Timber.e(e, "Google Play Services not available for Cast")
                castConnectionHandler?.release()
                castConnectionHandler = null
            } catch (e: Exception) {
                timber.log.Timber.e(e, "Failed to initialize Google Cast")
                castConnectionHandler?.release()
                castConnectionHandler = null
            }
        }
    }


    override fun onPositionDiscontinuity(
        oldPosition: Player.PositionInfo,
        newPosition: Player.PositionInfo,
        reason: Int
    ) {
        if (reason == Player.DISCONTINUITY_REASON_SEEK) {
            lastPlaybackJumpAtMs = System.currentTimeMillis()
            readySinceJump = false
            prepareAutomixForCurrentPair()
            scheduleCrossfade()
        }
    }

    /**
     * Playback waiting for data in the middle of an addon stream means the connection cannot
     * keep up with it: the next songs then come from YouTube until [ADDON_STALL_COOLDOWN_MS] has
     * passed. Waits right after a seek or a track change are expected and do not count.
     */
    private fun noteAddonStall(@Player.State playbackState: Int) {
        if (playbackState == Player.STATE_READY) {
            readySinceJump = true
            return
        }
        if (playbackState != Player.STATE_BUFFERING || !player.playWhenReady) return
        // A song still loading has not stalled: the addon lookup and the first bytes of a FLAC can
        // take longer than the grace below, and counting that turned lossless off for every song.
        if (!readySinceJump) return
        if (System.currentTimeMillis() - lastPlaybackJumpAtMs < STALL_GRACE_MS) return
        val mediaId = player.currentMediaItem?.mediaId ?: return
        val fromAddon = songUrlCache.entries.any { it.key.startsWith("${mediaId}_") && it.value.isFromExtension }
        if (!fromAddon) return
        android.util.Log.i("ExtensionManager", "Lossless stream stalled on $mediaId: next songs from YouTube for a while")
        lastAddonStallAtMs = System.currentTimeMillis()
    }

    private fun currentAutomixPair(): AutomixPair? {
        val currentId = player.currentMediaItem?.mediaId ?: return null
        val repeatOne = cachedRepeatMode == REPEAT_MODE_ONE
        val nextId = if (repeatOne) {
            currentId
        } else {
            val nextIndex = player.nextMediaItemIndex
            if (nextIndex == C.INDEX_UNSET) return null
            player.getMediaItemAt(nextIndex).mediaId
        }
        return AutomixPair(currentId, nextId)
    }

    private fun prepareAutomixForCurrentPair() {
        if (!automixEnabled || !crossfadeEnabled || isCrossfading.value) return
        val pair = currentAutomixPair() ?: return
        maybeAnalyzeBeat(pair.currentId, BeatAnalysisPriority.IMMEDIATE)
        if (pair.nextId != pair.currentId) {
            maybeAnalyzeBeat(pair.nextId, BeatAnalysisPriority.IMMEDIATE)
        }
    }

    private fun isAutomixPlanCurrent(plan: AutomixPlan): Boolean {
        val pair = currentAutomixPair() ?: return false
        return pair.currentId == plan.currentId && pair.nextId == plan.nextId
    }

    private fun isManualSkipFadeEnabled(): Boolean =
        crossfadeEnabled &&
            crossfadeManualSkip &&
            !isCrossfading.value &&
            castConnectionHandler?.isCasting?.value != true

    /** The volume the player should be at right now (mute and focus ducking included). */
    private fun skipFadeTargetVolume(): Float =
        when {
            isMuted.value -> 0f
            lastAudioFocusState == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK ->
                playerVolume.value * 0.2f
            else -> playerVolume.value
        }

    /**
     * Runs a manual skip (Next/Previous) with a short fade: the current song fades out quickly,
     * then [skip] runs and the next song fades in once it is actually playing. Unlike the
     * end-of-song crossfade there is no overlap, so the skip still responds immediately. Skips
     * right away (no fade-out) when the option is off, nothing is playing, or a fade is already
     * in progress, so repeated presses still skip every time; with the option on, the new song
     * still fades in.
     */
    fun runWithSkipFade(towardNext: Boolean, skip: () -> Unit) {
        // A skip still waiting on its fade-out goes first, so this one starts from where it lands.
        settlePendingSkip()
        if (!isManualSkipFadeEnabled() || !player.isPlaying || skipFadeJob?.isActive == true) {
            runOwnSkip(skip)
            // Restarts a running fade-in too, so this song gets its own wait and full ramp.
            if (isManualSkipFadeEnabled()) fadeInAfterSkip()
            return
        }
        pendingSkip = skip
        skipFadePendingNext = towardNext
        skipFadePendingTarget = if (towardNext) player.nextMediaItemIndex else C.INDEX_UNSET
        skipFadeJob = scope.launch {
            val start = player.volume
            try {
                for (step in 1..SKIP_FADE_STEPS) {
                    // `start` shapes the fade; the cap keeps a mute or focus duck effective mid-fade.
                    player.volume =
                        minOf(start * (1f - step.toFloat() / SKIP_FADE_STEPS), skipFadeTargetVolume())
                    delay(SKIP_FADE_OUT_MS / SKIP_FADE_STEPS)
                }
            } finally {
                // Never leave the old song silent if this was cancelled before the skip.
                if (!isActive) {
                    if (pendingSkip === skip) pendingSkip = null
                    player.volume = skipFadeTargetVolume()
                }
            }
            pendingSkip = null
            runOwnSkip(skip)
            // Crossfade was held off during the fade; re-arm it for whatever is playing now (track
            // changes re-arm it too, this covers a skip that had nowhere to go).
            scheduleCrossfade()
            awaitPlayingThenFadeIn()
        }
    }

    /**
     * Runs a skip still waiting on its fade-out right now, so a command that follows (Previous
     * deciding whether to restart, another skip) sees where it lands and isn't undone by it later.
     */
    fun settlePendingSkip() {
        val skip = pendingSkip ?: return
        pendingSkip = null
        if (skipFadeJob?.isActive != true) return
        skipFadeJob?.cancel()
        runOwnSkip(skip)
        scheduleCrossfade()
        fadeInAfterSkip()
    }

    /** Runs [skip] marked as ours, so the transition it causes isn't taken for a queue pick. */
    private fun runOwnSkip(skip: () -> Unit) {
        inOwnSkip = true
        try {
            skip()
        } finally {
            inOwnSkip = false
        }
    }

    private fun fadeInAfterSkip() {
        // Cancel right away so a pending fade-out can't still run its skip before this starts.
        val previous = skipFadeJob?.also { it.cancel() }
        skipFadeJob = scope.launch {
            // Let the cancelled job finish its cleanup before this fade-in takes over the volume.
            previous?.join()
            awaitPlayingThenFadeIn()
        }
    }

    /** Holds the new song silent until it really plays, then ramps up; always restores volume. */
    private suspend fun awaitPlayingThenFadeIn() {
        try {
            player.volume = 0f
            var waited = 0L
            while (
                !(player.isPlaying && player.playbackState == Player.STATE_READY) &&
                    waited < SKIP_FADE_MAX_WAIT_MS
            ) {
                delay(50L)
                waited += 50L
            }
            for (step in 1..SKIP_FADE_STEPS) {
                player.volume = skipFadeTargetVolume() * step / SKIP_FADE_STEPS
                delay(SKIP_FADE_IN_MS / SKIP_FADE_STEPS)
            }
        } finally {
            player.volume = skipFadeTargetVolume()
        }
    }

    private fun scheduleCrossfade() {
        crossfadeTriggerJob?.cancel()
        crossfadeTriggerJob = null
        releasePrebuffered()
        if (!crossfadeEnabled || player.duration == C.TIME_UNSET || player.duration <= crossfadeDuration) return
        if (crossfadeGapless && isNextItemGapless()) return
        if (!player.hasNextMediaItem() && player.repeatMode != REPEAT_MODE_ONE) return

        val baseTriggerTime = player.duration - crossfadeDuration.toLong()
        if (baseTriggerTime - player.currentPosition <= 0) return

        val targetMediaId = player.currentMediaItem?.mediaId
        val trackDuration = player.duration

        crossfadeTriggerJob = scope.launch {
            if (!automixEnabled) automixDebugInfo.value = null
            // Plan first: it enqueues analysis for current+next, which must not wait
            // behind slower far-queue lookahead fetches.
            val planResult = if (automixEnabled) {
                computeAutomixPlan(baseTriggerTime, trackDuration)
            } else {
                AutomixPlanResult(plan = null, pairAnalyzed = false)
            }
            val plan = planResult.plan
            if (automixEnabled && planResult.pairAnalyzed) analyzeUpcomingTracks()
            val triggerTime = plan?.triggerTimeMs ?: baseTriggerTime
            if (triggerTime - player.currentPosition <= 0) return@launch

            // Poll playback position instead of a wall-clock delay: position freezes on
            // pause, so the trigger can't misfire while paused and get lost.
            var prebufferStarted = false
            while (isActive) {
                if (player.currentMediaItem?.mediaId != targetMediaId) return@launch
                val remaining = triggerTime - player.currentPosition
                if (remaining <= 0) break
                if (!prebufferStarted && remaining <= PREBUFFER_LEAD_MS) {
                    prebufferStarted = true
                    prebufferSecondaryPlayer(plan)
                }
                delay(minOf(remaining, 250L))
            }
            // A manual skip fade owns the volume right now: wait for it to finish instead of
            // dropping the trigger, then recheck below that the same song is still playing.
            while (isActive) {
                val fade = skipFadeJob?.takeIf { it.isActive } ?: break
                fade.join()
            }
            if (
                isActive &&
                    crossfadeEnabled &&
                    player.isPlaying &&
                    player.currentMediaItem?.mediaId == targetMediaId &&
                    !sleepTimer.pauseWhenSongEnd
            ) {
                if (plan != null && !isAutomixPlanCurrent(plan)) {
                    scheduleCrossfade()
                    return@launch
                }
                startCrossfade(plan)
            }
        }
    }

    /**
     * Builds a beat-aligned transition from cached beat analysis of the outgoing and
     * incoming tracks. Returns null (plain crossfade fallback) when either track lacks
     * usable analysis; kicks off lazy analysis in that case so a later transition can align.
     */
    private suspend fun computeAutomixPlan(baseTriggerTime: Long, trackDuration: Long): AutomixPlanResult {
        val pair = currentAutomixPair() ?: return AutomixPlanResult(plan = null, pairAnalyzed = false)
        val currentId = pair.currentId
        val nextId = pair.nextId

        val (outBeat, inBeat) = withContext(Dispatchers.IO) {
            database.beatInfo(currentId) to database.beatInfo(nextId)
        }
        if (outBeat == null) maybeAnalyzeBeat(currentId, BeatAnalysisPriority.IMMEDIATE)
        if (inBeat == null && nextId != currentId) maybeAnalyzeBeat(nextId, BeatAnalysisPriority.IMMEDIATE)
        val partialDebug = AutomixDebugInfo(
            status = "",
            outBpm = outBeat?.bpm, outConfidence = outBeat?.confidence, outMixOutMs = outBeat?.mixOutPointMs,
            inBpm = inBeat?.bpm, inConfidence = inBeat?.confidence, inMixInMs = inBeat?.mixInPointMs,
        )
        if (outBeat == null || inBeat == null) {
            Timber.tag(TAG).d(
                "Automix fallback: beat info missing (current=%s next=%s)",
                outBeat != null, inBeat != null
            )
            automixDebugInfo.value = partialDebug.copy(
                status = "fallback: analysis pending (" +
                    (if (outBeat == null) "current" else "") +
                    (if (outBeat == null && inBeat == null) "+" else "") +
                    (if (inBeat == null) "next" else "") + ")"
            )
            return AutomixPlanResult(plan = null, pairAnalyzed = false)
        }
        if (outBeat.confidence < 0.3f || inBeat.confidence < 0.3f || outBeat.bpm <= 0f || inBeat.bpm <= 0f) {
            Timber.tag(TAG).d(
                "Automix fallback: low confidence (out=%.2f/%.0fbpm in=%.2f/%.0fbpm)",
                outBeat.confidence, outBeat.bpm, inBeat.confidence, inBeat.bpm
            )
            automixDebugInfo.value = partialDebug.copy(status = "fallback: low confidence")
            return AutomixPlanResult(plan = null, pairAnalyzed = true)
        }

        val periodMs = (60_000f / outBeat.bpm).toDouble()

        // DJ blend: 16 beats of the outgoing track (4 bars), 6-16s bounds.
        val overlapMs = (16 * periodMs).toLong().coerceIn(6_000L, 16_000L)

        // Dynamic mix-out: start the transition where the song's body ends (outro begins)
        // rather than a fixed distance from the end. Sentinel <= 0 means "no outro found".
        val latestTrigger = trackDuration - overlapMs
        val mixOut = outBeat.mixOutPointMs?.takeIf { it > 0 }
        val effectiveTrigger = mixOut?.coerceAtMost(latestTrigger) ?: latestTrigger

        // Snap the fade start onto an 8-beat phrase boundary of the outgoing track's grid.
        // Anchor past the current position so re-planning late (pause/seek near the end)
        // still lands on the next musical boundary instead of giving up.
        val phraseMs = periodMs * 8
        val anchor = maxOf(effectiveTrigger, player.currentPosition + 1000)
        val k = ((anchor - outBeat.firstBeatOffsetMs) / phraseMs).toLong()
        var triggerTime = (outBeat.firstBeatOffsetMs + k * phraseMs).toLong()
        if (triggerTime < anchor) triggerTime = (outBeat.firstBeatOffsetMs + (k + 1) * phraseMs).toLong()
        // Phrase-snapping can push triggerTime past latestTrigger by up to ~1 phrase.
        // The outgoing player keeps its own playlist and keeps advancing in real time
        // during the fade, so the full overlap must fit before its natural end or it
        // auto-advances on its own mid-fade — playing the next track a second time (or
        // wrapping to track 1 on repeat-all). Rather than discarding the whole plan for
        // a few seconds of overshoot, shrink the overlap to whatever room is actually
        // left; only fall back if that leaves too little room to blend at all.
        val roomMs = trackDuration - 500 - triggerTime
        val effectiveOverlapMs = overlapMs.coerceAtMost(roomMs)
        if (effectiveOverlapMs < 3000L || triggerTime >= trackDuration - 3000) {
            Timber.tag(TAG).d("Automix fallback: trigger %d out of range (pos=%d dur=%d overlap=%d)", triggerTime, player.currentPosition, trackDuration, overlapMs)
            automixDebugInfo.value = partialDebug.copy(status = "fallback: trigger out of range")
            return AutomixPlanResult(plan = null, pairAnalyzed = true)
        }

        // Fold octave errors, then cap pitch-preserving stretch at ±8%.
        var tempoRatio = outBeat.bpm / inBeat.bpm
        while (tempoRatio > 1.5f) tempoRatio /= 2f
        while (tempoRatio < 0.667f) tempoRatio *= 2f
        if (tempoRatio !in 0.92f..1.08f) tempoRatio = 1f

        // Harmonic correction: compare keys via their relative-major pitch class (a minor
        // key's relative major sits 3 semitones up), then pitch-shift the incoming track
        // the minimal circular distance to align. Skip when either key is unknown, when
        // they already match, or when the shift would be large enough to sound worse than
        // the clash it's fixing (>3 semitones).
        var pitchRatio = 1f
        val outKeyClass = outBeat.keyPitchClass
        val inKeyClass = inBeat.keyPitchClass
        if (outKeyClass != null && inKeyClass != null) {
            val outEffective = if (outBeat.keyIsMinor == true) (outKeyClass + 3) % 12 else outKeyClass
            val inEffective = if (inBeat.keyIsMinor == true) (inKeyClass + 3) % 12 else inKeyClass
            var semitoneShift = (outEffective - inEffective) % 12
            if (semitoneShift > 6) semitoneShift -= 12
            if (semitoneShift < -6) semitoneShift += 12
            if (semitoneShift != 0 && kotlin.math.abs(semitoneShift) <= 3) {
                pitchRatio = Math.pow(2.0, semitoneShift / 12.0).toFloat()
            }
        }

        // Dynamic mix-in: skip the incoming track's intro, snapped onto its own 8-beat grid.
        val inPeriodMs = (60_000f / inBeat.bpm).toDouble()
        val rawStart = inBeat.mixInPointMs?.takeIf { it > 0 } ?: inBeat.firstBeatOffsetMs
        val inPhraseMs = inPeriodMs * 8
        val inK = kotlin.math.ceil((rawStart - inBeat.firstBeatOffsetMs) / inPhraseMs).toLong().coerceAtLeast(0)
        val incomingStart = (inBeat.firstBeatOffsetMs + inK * inPhraseMs).toLong()

        val plan = AutomixPlan(
            currentId = currentId,
            nextId = nextId,
            triggerTimeMs = triggerTime,
            incomingStartMs = incomingStart,
            tempoRatio = tempoRatio,
            pitchRatio = pitchRatio,
            overlapMs = effectiveOverlapMs,
        )
        Timber.tag(TAG).d(
            "Automix plan: trigger=%dms incomingStart=%dms tempoRatio=%.3f pitchRatio=%.3f overlap=%dms",
            plan.triggerTimeMs, plan.incomingStartMs, plan.tempoRatio, plan.pitchRatio, plan.overlapMs
        )
        automixDebugInfo.value = partialDebug.copy(
            status = "plan ready",
            triggerTimeMs = plan.triggerTimeMs,
            incomingStartMs = plan.incomingStartMs,
            tempoRatio = plan.tempoRatio,
        )
        return AutomixPlanResult(plan = plan, pairAnalyzed = true)
    }

    /**
     * Queue lookahead: analyze the next few upcoming tracks while the current one plays,
     * so beat data is ready by the time their transition is planned.
     */
    private fun analyzeUpcomingTracks() {
        val timeline = player.currentTimeline
        if (timeline.isEmpty) return
        // Skip the immediate next item: the transition planner already enqueues it
        // (with priority over this far-queue lookahead).
        var index = timeline.getNextWindowIndex(
            player.currentMediaItemIndex, REPEAT_MODE_OFF, player.shuffleModeEnabled
        )
        if (index == C.INDEX_UNSET) return
        repeat(2) {
            index = timeline.getNextWindowIndex(index, REPEAT_MODE_OFF, player.shuffleModeEnabled)
            if (index == C.INDEX_UNSET) return
            maybeAnalyzeBeat(player.getMediaItemAt(index).mediaId, BeatAnalysisPriority.LOOKAHEAD)
        }
    }

    /**
     * Lazy per-track beat analysis; fetches audio through the playback data-source chain
     * (cache-first, network otherwise) and stores the result permanently. Serialized so
     * lookahead doesn't stack up parallel downloads.
     */
    private fun maybeAnalyzeBeat(
        mediaId: String,
        priority: BeatAnalysisPriority = BeatAnalysisPriority.IMMEDIATE,
    ) {
        synchronized(beatAnalysisJobs) {
            val existing = beatAnalysisJobs[mediaId]
            if (existing != null) {
                // A fetch is already running for this track. Never cancel-and-restart it:
                // that throws away the bytes already downloaded (often megabytes) right when
                // the track is about to be needed. Promote its priority in place instead so
                // the in-flight download finishes and its result is reused.
                if (priority == BeatAnalysisPriority.IMMEDIATE &&
                    existing.priority == BeatAnalysisPriority.LOOKAHEAD
                ) {
                    Timber.tag(TAG).d("Beat analysis priority promoted in place for %s", mediaId)
                    beatAnalysisJobs[mediaId] = existing.copy(priority = BeatAnalysisPriority.IMMEDIATE)
                }
                return
            }

            val job = scope.launch(Dispatchers.IO) {
                val mutex = when (priority) {
                    BeatAnalysisPriority.IMMEDIATE -> immediateBeatAnalysisMutex
                    BeatAnalysisPriority.LOOKAHEAD -> lookaheadBeatAnalysisMutex
                }
                mutex.withLock {
                    try {
                        runBeatAnalysis(mediaId, priority)
                    } catch (e: kotlinx.coroutines.CancellationException) {
                        Timber.tag(TAG).d("Beat analysis cancelled for %s (%s)", mediaId, priority)
                        throw e
                    } catch (e: Exception) {
                        Timber.tag(TAG).w(e, "Beat analysis failed for $mediaId")
                    } finally {
                        synchronized(beatAnalysisJobs) {
                            val current = beatAnalysisJobs[mediaId]
                            if (current?.job == coroutineContext[Job]) {
                                beatAnalysisJobs.remove(mediaId)
                            }
                        }
                    }
                }
            }
            beatAnalysisJobs[mediaId] = BeatAnalysisHandle(priority, job)
        }
    }

    private suspend fun runBeatAnalysis(mediaId: String, priority: BeatAnalysisPriority) {
        val existing = database.beatInfo(mediaId)
        // Skip when analyzed with mix points (null mixOut = pre-mix-point row, rescan once).
        if (existing != null && !(existing.bpm > 0f && existing.mixOutPointMs == null)) return
        Timber.tag(TAG).d("Beat analysis starting for %s (%s)", mediaId, priority)

        val result: BeatAnalyzer.Result?
        val dataComplete: Boolean
        val startedAt = android.os.SystemClock.elapsedRealtime()
        val analysisContext = coroutineContext
        fun timedOutOrCancelled(): Boolean =
            !analysisContext.isActive ||
                android.os.SystemClock.elapsedRealtime() - startedAt > beatAnalysisTimeoutMs(priority)
        if (mediaId.isLocalMediaId()) {
            result = BeatAnalyzer.analyzeUri(
                this@MusicService,
                android.net.Uri.parse(mediaId),
                shouldCancel = ::timedOutOrCancelled,
            )
            dataComplete = true
        } else {
            val fetched = BeatAnalyzer.analyzeStream(
                analysisDataSourceFactory,
                mediaId,
                cacheDir,
                shouldCancel = { !analysisContext.isActive || timedOutOrCancelled() },
            )
                ?: run {
                    Timber.tag(TAG).d("Beat analysis skipped for %s: fetch failed", mediaId)
                    return // retry on a later transition
                }
            result = fetched.result
            dataComplete = fetched.complete
        }
        Timber.tag(TAG).d(
            "Beat analysis done for %s: %s", mediaId,
            result?.let { "bpm=%.1f conf=%.2f mixIn=%s mixOut=%s".format(it.bpm, it.confidence, it.mixInPointMs, it.mixOutPointMs) } ?: "failed (complete=$dataComplete)"
        )
        if (result == null && !dataComplete) return // partial data; retry when fully cached

        val entity = result?.let {
            BeatInfoEntity(
                mediaId, it.bpm, it.firstBeatOffsetMs, it.confidence,
                mixInPointMs = it.mixInPointMs ?: -1L, // -1 sentinel: scanned, none found
                mixOutPointMs = it.mixOutPointMs ?: -1L,
                keyPitchClass = it.keyPitchClass,
                keyIsMinor = it.keyIsMinor,
            )
        } ?: BeatInfoEntity(mediaId, 0f, 0L, 0f, mixInPointMs = -1L, mixOutPointMs = -1L)
        withContext(Dispatchers.IO) { database.upsert(entity) }

        // Fresh data may unlock a beat-aligned plan for the ongoing transition:
        // re-arm the scheduler if this track is the current or next item.
        withContext(Dispatchers.Main) {
            val currentId = player.currentMediaItem?.mediaId
            val nextIndex = player.nextMediaItemIndex
            val nextId = if (nextIndex != C.INDEX_UNSET) player.getMediaItemAt(nextIndex).mediaId else null
            if (mediaId == currentId || mediaId == nextId) scheduleCrossfade()
        }
    }

    private fun isNextItemGapless(): Boolean {
        val current = player.currentMediaItem?.mediaMetadata ?: return false
        val nextIndex = player.nextMediaItemIndex
        if (nextIndex == C.INDEX_UNSET) return false
        val next = player.getMediaItemAt(nextIndex).mediaMetadata
        return current.albumTitle != null && current.albumTitle == next.albumTitle
    }

    private fun releasePrebuffered() {
        val pb = prebuffered ?: return
        prebuffered = null
        playerDuckProcessors.remove(pb.player)
        playerSilenceProcessors.remove(pb.player)
        try {
            pb.player.removeListener(secondaryPlayerListener)
            pb.player.stop()
            pb.player.clearMediaItems()
            pb.player.release()
        } catch (e: Exception) {
            Timber.tag(TAG).d(e, "Failed to release prebuffered crossfade player")
        }
    }

    /**
     * Builds and prepares the secondary player ahead of the actual trigger, muted and not
     * yet playing, so the blend doesn't have to cold-start a fresh decode/buffer right when
     * it needs to be audible. Adopted by [startCrossfade] if it's still valid by then.
     */
    private fun prebufferSecondaryPlayer(plan: AutomixPlan?) {
        if (isCrossfading.value || secondaryPlayer != null || prebuffered != null) return

        val savedRepeatMode = cachedRepeatMode
        val savedShuffleEnabled = cachedShuffleEnabled
        val targetIndex = if (savedRepeatMode == REPEAT_MODE_ONE) {
            player.currentMediaItemIndex
        } else {
            player.nextMediaItemIndex
        }
        if (targetIndex == C.INDEX_UNSET) return
        val targetMediaId = player.getMediaItemAt(targetIndex).mediaId

        val secPlayer = createExoPlayer()
        secPlayer.addListener(secondaryPlayerListener)

        val itemCount = player.mediaItemCount
        val items = mutableListOf<MediaItem>()
        for (i in 0 until itemCount) items.add(player.getMediaItemAt(i))
        secPlayer.setMediaItems(items)

        secPlayer.seekTo(targetIndex, plan?.incomingStartMs ?: 0)
        if (plan != null) {
            val base = try { player.playbackParameters } catch (e: Exception) { PlaybackParameters.DEFAULT }
            if (base != PlaybackParameters.DEFAULT) secPlayer.playbackParameters = base
        }
        secPlayer.volume = 0f
        secPlayer.repeatMode = savedRepeatMode
        secPlayer.shuffleModeEnabled = savedShuffleEnabled
        secPlayer.prepare() // playWhenReady left false: buffers ahead without playing.

        prebuffered = PrebufferedTransition(secPlayer, plan, targetMediaId)
    }

    private fun startCrossfade(plan: AutomixPlan? = null) {
        if (isCrossfading.value) return
        // Safety net only: the trigger above already waits for a manual skip fade to finish.
        if (skipFadeJob?.isActive == true) return

        // Read directly from the ExoPlayer instead of `runBlocking { dataStore.get(...) }`.
        // Previously this used `runBlocking` which blocks the Main thread (ExoPlayer runs
        // on Main by default) for 50-500 ms on a cold datastore read — causing audio
        // stutter and UI freezes during crossfades.
        // The player's `repeatMode` / `shuffleModeEnabled` are kept in sync with the
        // datastore by the player-setup code at line ~660 and the user's UI toggles.
        val savedRepeatMode = try { player.repeatMode } catch (e: Exception) { REPEAT_MODE_OFF }
        val savedShuffleEnabled = try { player.shuffleModeEnabled } catch (e: Exception) { false }

        val targetIndex = if (savedRepeatMode == REPEAT_MODE_ONE) {
            player.currentMediaItemIndex
        } else {
            player.nextMediaItemIndex
        }
        if (targetIndex == C.INDEX_UNSET) return
        val targetMediaId = player.getMediaItemAt(targetIndex).mediaId

        activeAutomixPlan = plan

        val pb = prebuffered
        val secPlayer: ExoPlayer
        if (pb != null && pb.targetMediaId == targetMediaId) {
            // Already buffered ahead of time — adopt it instead of cold-starting a new one.
            secPlayer = pb.player
            activeAutomixPlan = pb.plan
            prebuffered = null
        } else {
            releasePrebuffered() // stale — buffered for a track that's no longer next.

            secPlayer = createExoPlayer()
            secPlayer.addListener(secondaryPlayerListener)

            val itemCount = player.mediaItemCount
            val items = mutableListOf<MediaItem>()
            for (i in 0 until itemCount) items.add(player.getMediaItemAt(i))
            secPlayer.setMediaItems(items)

            // Beat-aligned: start the incoming track on its first downbeat.
            secPlayer.seekTo(targetIndex, plan?.incomingStartMs ?: 0)
            if (plan != null) {
                val base = try { player.playbackParameters } catch (e: Exception) { PlaybackParameters.DEFAULT }
                if (base != PlaybackParameters.DEFAULT) secPlayer.playbackParameters = base
            }
            secPlayer.volume = 0f
            secPlayer.repeatMode = savedRepeatMode
            secPlayer.shuffleModeEnabled = savedShuffleEnabled
            secPlayer.prepare()
        }

        secondaryPlayer = secPlayer
        secPlayer.playWhenReady = true

        performCrossfadeSwap()

        if (savedShuffleEnabled) {
            val shufflePlaylistFirst = cachedShufflePlaylistFirst
            applyShuffleOrder(player.currentMediaItemIndex, player.mediaItemCount, shufflePlaylistFirst)
        }
    }

    private fun performCrossfadeSwap() {
        isCrossfading.value = true
        isAutomixing.value = activeAutomixPlan != null
        if (activeAutomixPlan != null) {
            automixDebugInfo.value = automixDebugInfo.value?.copy(status = "automixing now")
        }
        val nextPlayer = secondaryPlayer ?: return
        val currentPlayer = player

        fadingPlayer = currentPlayer
        player = nextPlayer
        _playerFlow.value = player
        secondaryPlayer = null

        // The outgoing player keeps its full playlist and keeps advancing in real time
        // while it fades out. If it reaches its own natural end before cleanupCrossfade
        // stops it (trigger-time math off, or the fade loop lagging behind due to a
        // scheduling hiccup), it would auto-advance on its own — playing the next track
        // a second time, or wrapping to track 1 on repeat-all. Truncate its playlist so
        // it has nowhere to advance to; worst case it just stops.
        try {
            val idx = currentPlayer.currentMediaItemIndex
            if (idx != C.INDEX_UNSET && idx + 1 < currentPlayer.mediaItemCount) {
                currentPlayer.removeMediaItems(idx + 1, currentPlayer.mediaItemCount)
            }
            currentPlayer.repeatMode = REPEAT_MODE_OFF
        } catch (e: Exception) {
            Timber.tag(TAG).d(e, "Failed to truncate fading player's playlist")
        }

        fadingPlayer?.removeListener(this)
        fadingPlayer?.removeListener(sleepTimer)

        
        player.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (isCrossfading.value && fadingPlayer != null) {
                    try {
                        if (isPlaying) {
                            fadingPlayer?.play()
                        } else if (!player.playWhenReady || player.playbackSuppressionReason != androidx.media3.common.Player.PLAYBACK_SUPPRESSION_REASON_NONE) {
                            // Only pause the outgoing track when the incoming player is
                            // intentionally paused/suppressed — NOT while it is still
                            // buffering, which would gap the crossfade audibly.
                            fadingPlayer?.pause()
                        }
                    } catch (e: Exception) {
                        Timber.tag(TAG).e(e, "Error syncing fadingPlayer play state")
                    }
                } else {
                    player.removeListener(this)
                }
            }
        })

        nextPlayer.removeListener(secondaryPlayerListener)
        nextPlayer.addListener(this)
        nextPlayer.addListener(sleepTimer)

        sleepTimer.player = player

        try {
            (mediaSession as MediaSession).player =
                SessionArtworkPlayer(
                    this,
                    player,
                    sessionLyricInfo,
                    ::runWithSkipFade,
                    ::settlePendingSkip,
                )
        } catch (e: Exception) {
            timber.log.Timber.e(e, "Failed to swap player in MediaSession")
        }

        // The crossfade swap moves playback to a brand-new ExoPlayer with its own
        // audio session id, but this player's listener was attached after the
        // seek/prepare already happened, so no EVENT_MEDIA_ITEM_TRANSITION fires for
        // it. Without this, the LoudnessEnhancer and system-EQ session stay bound to
        // the outgoing (soon-to-be-released) session, so the incoming track plays
        // without normalization/EQ.
        currentMediaMetadata.value = player.currentMetadata
        resetInstantSilenceSkip()
        // Same reason: no transition fires for the incoming player, so warm the
        // covers of what follows it here.
        prefetchQueueArtwork()
        val oldSessionId = fadingPlayer?.audioSessionId
        // Keep the current enhancer (still bound to the outgoing session) alive and attached
        // through the fade instead of releasing it, so the outgoing track stays normalized
        // while it fades out. A fresh enhancer for the incoming session is created below.
        // cleanupCrossfade releases this once the fade is done.
        try {
            fadingLoudnessEnhancer?.release()
        } catch (e: Exception) {
            Timber.tag(TAG).d(e, "Failed releasing stale fading enhancer")
        }
        fadingLoudnessEnhancer = loudnessEnhancer
        loudnessEnhancer = null
        if (isAudioEffectSessionOpened) {
            if (oldSessionId != null && oldSessionId != C.AUDIO_SESSION_ID_UNSET && oldSessionId > 0) {
                sendBroadcast(
                    Intent(AudioEffect.ACTION_CLOSE_AUDIO_EFFECT_CONTROL_SESSION).apply {
                        putExtra(AudioEffect.EXTRA_AUDIO_SESSION, oldSessionId)
                        putExtra(AudioEffect.EXTRA_PACKAGE_NAME, packageName)
                    },
                )
            }
            isAudioEffectSessionOpened = false
            openAudioEffectSession()
        } else {
            setupLoudnessEnhancer()
        }

        crossfadeJob = scope.launch {
            val djPlan = activeAutomixPlan
            val duration = djPlan?.overlapMs ?: crossfadeDuration.toLong()
            // Fine-grained ramp: aim for ~15ms per volume step so each gain increment is
            // below the threshold of audibility. Coarse steps (the old 100ms) make the fade
            // a stepped "zipper"/click; at 15ms the ramp sounds continuous. Volume writes are
            // near-free, so the extra steps cost nothing meaningful.
            val steps = (duration / 15L).toInt().coerceIn(50, 800)
            val stepTime = duration / steps
            val startVolume = try { fadingPlayer?.volume ?: 1f } catch (e: Exception) { 1f }

            // Bass-swap ducking (DJ blend only): cut the outgoing track's low end as it
            // drops and hold the incoming track's low end back until it takes over, so
            // two full basslines don't sum into mud during the overlap.
            val outDuck = fadingPlayer?.let { playerDuckProcessors[it] }
            val inDuck = playerDuckProcessors[player]

            // Equal-power curve: sin/cos gains keep combined signal energy ~constant
            // through the blend, so linearly summing two tracks doesn't dip in
            // perceived loudness at the midpoint the way linear/smoothstep gain does.
            fun equalPowerIn(edge0: Float, edge1: Float, x: Float): Float {
                val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
                return kotlin.math.sin(t * (Math.PI / 2.0).toFloat())
            }
            fun equalPowerOut(edge0: Float, edge1: Float, x: Float): Float {
                val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
                return kotlin.math.cos(t * (Math.PI / 2.0).toFloat())
            }

            try {
                for (i in 0..steps) {
                    if (!isActive) break

                    while (!player.isPlaying && isActive) {
                        delay(100)
                    }

                    if (fadingPlayer?.playbackState == androidx.media3.common.Player.STATE_ENDED || fadingPlayer?.playbackState == androidx.media3.common.Player.STATE_IDLE) {
                        // The outgoing track already ended — skip the fade-in entirely
                        // instead of ramping the new track up from a wrong level.
                        player.volume = startVolume
                        break
                    }

                    val progress = i / steps.toFloat()
                    // Fade-out then fade-in with a gentle dip: the outgoing track drops away
                    // over the first ~60% of the blend, the incoming rises over the last ~60%,
                    // so they overlap only through the middle where both sit well below full.
                    // Old track leaves, new one arrives — no sudden level match, no boost.
                    // Both curves are cosine/sine eased, so the ramp stays click-free.
                    val fadeOut = equalPowerOut(0f, 0.6f, progress)
                    val fadeIn = equalPowerIn(0.4f, 1f, progress)

                    try {
                        player.volume = startVolume * fadeIn
                        fadingPlayer?.volume = startVolume * fadeOut
                    } catch (e: Exception) { break }

                    if (djPlan != null) {
                        // Outgoing bass cuts through the same 0.45-1.0 window it fades
                        // out in; incoming bass fills back in through 0-0.55.
                        outDuck?.setMix(equalPowerIn(0.45f, 1f, progress))
                        inDuck?.setMix(1f - equalPowerIn(0f, 0.55f, progress))
                    }

                    delay(stepTime)
                }
            } finally {
                try {
                    fadingPlayer?.volume = 0f
                    player.volume = startVolume
                } catch (e: Exception) {
                    Timber.tag(TAG).d(e, "Crossfade volume reset skipped, player likely released")
                }
                outDuck?.resetGain()
                inDuck?.resetGain()
                cleanupCrossfade()
                activeAutomixPlan = null
            }
        }
    }

    private fun cleanupCrossfade() {
        try {
            fadingLoudnessEnhancer?.release()
        } catch (e: Exception) {
            Timber.tag(TAG).d(e, "Failed releasing fading enhancer")
        } finally {
            fadingLoudnessEnhancer = null
        }
        fadingPlayer?.let { playerDuckProcessors.remove(it) }
        fadingPlayer?.stop()
        fadingPlayer?.clearMediaItems()
        fadingPlayer?.release()
        fadingPlayer = null
        isCrossfading.value = false
        isAutomixing.value = false
        sleepTimer.notifySongTransition()
    }

    companion object {
        /** Upcoming queue items whose covers are kept ready for the car. */
        private const val ARTWORK_PREFETCH_COUNT = 2
        const val ROOT = "root"
        const val SONG = "song"
        const val ARTIST = "artist"
        const val ALBUM = "album"
        const val PLAYLIST = "playlist"
        const val YOUTUBE_PLAYLIST = "youtube_playlist"
        const val YOUTUBE_ARTIST = "youtube_artist"
        const val HOME = "home"
        const val HOME_SECTION = "home_section"
        const val SEARCH = "search"
        const val SHUFFLE_ACTION = "__shuffle__"

        const val CHANNEL_ID = "music_channel_01"
        const val NOTIFICATION_ID = 888
        const val ERROR_CODE_NO_STREAM = 1000001
        const val CHUNK_LENGTH = 512 * 1024L
        const val PERSISTENT_QUEUE_FILE = "persistent_queue.data"
        const val PERSISTENT_AUTOMIX_FILE = "persistent_automix.data"
        /** How far ahead of the crossfade trigger to start buffering the incoming track. */
        const val PREBUFFER_LEAD_MS = 10000L
        private const val SKIP_FADE_OUT_MS = 250L
        private const val SKIP_FADE_IN_MS = 500L
        private const val SKIP_FADE_STEPS = 10
        private const val SKIP_FADE_MAX_WAIT_MS = 5_000L
        private const val QUEUE_RESTORE_WAIT_MS = 8_000L
        private const val ARTWORK_WARM_TIMEOUT_MS = 2_000L
        const val PERSISTENT_PLAYER_STATE_FILE = "persistent_player_state.data"
        const val MAX_CONSECUTIVE_ERR = 5
        const val MAX_RETRY_COUNT = 10

        /** Throughput from which an addon's lossless stream is used (FLAC averages ~1 Mbit/s). */
        private const val LOSSLESS_MIN_BITRATE = 3_000_000L
        /** Below this, "Auto" takes YouTube's low quality. */
        private const val YOUTUBE_HIGH_MIN_BITRATE = 400_000L
        /** How long lossless pauses after playback stalled on it. */
        private const val ADDON_STALL_COOLDOWN_MS = 5 * 60_000L
        /** How long a song whose addon stream failed plays from YouTube. */
        private const val ADDON_FALLBACK_MS = 30 * 60_000L
        /** 429/503 retries for one song before it counts as failed, and the base backoff. */
        private const val MAX_RATE_LIMIT_RETRIES = 4
        private const val RATE_LIMIT_BACKOFF_MS = 3_000L
        /** While the host paces us, prefetching stays off and playback waits instead of re-fetching. */
        private const val RATE_LIMIT_COOLDOWN_MS = 2 * 60_000L
        /**
         * How much of an upcoming lossless file is pulled ahead. A four-minute FLAC is ~40 MB, so
         * caching whole files for several upcoming songs was what got the host to answer 429; 8 MB
         * is roughly a minute of audio, enough for an instant start.
         */
        private const val ADDON_PREFETCH_MAX_BYTES = 8L * 1024L * 1024L
        /** Waiting for data this soon after a seek or a track change is not a stall. */
        private const val STALL_GRACE_MS = 3_000L
        private const val CACHE_SOURCE_KEY = "epsilon-source"
        private const val CACHE_SOURCE_ADDON = "addon"
        private const val CACHE_SOURCE_YOUTUBE = "youtube"
        
        private const val MAX_GAIN_MB = 1000
        private const val MIN_GAIN_MB = -1500 

        private const val TAG = "MusicService"

        @Volatile
        var isRunning = false
            private set

        private const val CACHE_QUALITY_KEY = "epsilon-quality"

        /**
         * Cached YouTube bytes are stale when they were stored at another quality tier. Bytes cached
         * before the tier was recorded (null) are kept, as their quality is unknown.
         */
        internal fun isYoutubeCacheStale(recordedTier: String?, wantedTier: String): Boolean =
            recordedTier != null && recordedTier != wantedTier

        /** The running service, held weakly so the companion can't leak it. */
        @Volatile private var instanceRef: java.lang.ref.WeakReference<MusicService>? = null

        /**
         * True when a media button can actually start playback: the service is running and has a
         * queue. Otherwise Media3 would start the service in the foreground and wait for playback
         * resumption, which Epsilon deliberately never provides outside Android Auto, so no
         * notification appears and Android raises an ANR ("did not then call
         * Service.startForeground()"). Must be called on the main thread (the player is
         * main-looper bound).
         */
        fun canHandleMediaButton(): Boolean {
            if (!isRunning) return false
            val service = instanceRef?.get() ?: return false
            return runCatching { service.player.mediaItemCount > 0 }.getOrDefault(false)
        }
    }

    private var preloadJob: kotlinx.coroutines.Job? = null

    /**
     * Pulls the head of [stream] into the player cache so the song starts without waiting, bounded
     * to [maxBytes]. The bound matters for lossless: a four-minute FLAC is ~40 MB, and caching whole
     * files for the next songs on every track change is what got the CDN to answer 429 — which then
     * failed playback of the song already playing. A 429/503 here marks the host as pacing, so
     * prefetching pauses instead of extending the window.
     */
    private suspend fun prefetchStreamBytes(stream: ResolvedStream, mediaId: String, maxBytes: Long) {
        try {
            // Unbounded, and stopped after [maxBytes]: a bounded request never tells the cache the
            // file's length, and without it a FLAC with no seek table cannot be seeked.
            val dataSpec =
                DataSpec.Builder()
                    .setUri(stream.url.toUri())
                    .setHttpRequestHeaders(stream.headers)
                    .setKey(mediaId)
                    .build()
            val source = createCacheDataSource().createDataSource()
            try {
                source.open(dataSpec)
                val buffer = ByteArray(64 * 1024)
                var read = 0L
                while (read < maxBytes) {
                    kotlinx.coroutines.yield()
                    val n = source.read(buffer, 0, buffer.size)
                    if (n == C.RESULT_END_OF_INPUT) break
                    read += n
                }
            } finally {
                runCatching { source.close() }
            }
            Timber.tag(TAG).d("Prefetched the first $maxBytes bytes of $mediaId")
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            val paced =
                e is androidx.media3.datasource.HttpDataSource.InvalidResponseCodeException &&
                    (e.responseCode == 429 || e.responseCode == 503)
            if (paced) {
                lastAddonRateLimitAtMs = System.currentTimeMillis()
                Timber.tag(TAG).i("Host paced the prefetch of $mediaId (429/503): pausing prefetch")
            } else {
                Timber.tag(TAG).e(e, "Prefetching bytes failed for $mediaId")
            }
        }
    }

    private fun preloadUpcomingItems() {
        val preloadEnabled = cachedPreloadEnabled
        if (!preloadEnabled) return

        val preloadLimit = cachedPreloadLimit
        val preloadLyrics = cachedPreloadLyrics

        val currentIndex = player.currentMediaItemIndex
        if (currentIndex == androidx.media3.common.C.INDEX_UNSET) return

        // The songs that play next, in play order: with shuffle on they are not the ones after
        // the current song in the list, and preloading those fetched songs that never played.
        val upcomingMediaIds = mutableListOf<String>()
        val timeline = player.currentTimeline
        var index = currentIndex
        while (upcomingMediaIds.size < preloadLimit && !timeline.isEmpty) {
            index = timeline.getNextWindowIndex(index, REPEAT_MODE_OFF, player.shuffleModeEnabled)
            if (index == C.INDEX_UNSET || index == currentIndex) break
            upcomingMediaIds.add(player.getMediaItemAt(index).mediaId)
        }
        if (upcomingMediaIds.isEmpty()) return

        preloadJob?.cancel()
        preloadJob = scope.launch(kotlinx.coroutines.Dispatchers.IO) {
            // Grace period before prefetching: lets the current track's reads
            // finish building their buffer first, so a prefetch never competes
            // with the audio the listener is hearing right now.
            kotlinx.coroutines.delay(8000L)
            for (mediaId in upcomingMediaIds) {
                if (isRateLimitedRecently()) {
                    // The host is pacing us: asking for more files now would only extend the window,
                    // and YouTube bytes fetched here would be dropped anyway if the song plays as FLAC.
                    Timber.tag(TAG).d("Skipping prefetch of $mediaId: the stream host is pacing requests")
                    continue
                }
                val isFullyDownloaded = downloadCache.getCachedSpans(mediaId).isNotEmpty()
                val effectivePreloadQuality = getEffectiveAudioQuality()
                val cachedPreload = songUrlCache["${mediaId}_${effectivePreloadQuality.name}"]

                if (!mediaId.isLocalMediaId() &&
                    (cachedPreload == null || !cachedPreload.isFromExtension) &&
                    !isFullyDownloaded
                ) {
                    Timber.tag(TAG).d("Preloading stream for $mediaId")
                    kotlin.runCatching {
                        val preferExtensionAudio = runCatching { dataStore.get(PreferExtensionAudioKey, true) }.getOrDefault(true)
                        val isDataSaver = runCatching { dataStore.get(com.epsilonmusic.app.constants.DataSaverEnabledKey, false) }.getOrDefault(false)
                        val canUseAddon =
                            !isDataSaver &&
                                (preferExtensionAudio || effectivePreloadQuality.permitsAddons()) &&
                                addonAllowedFor(mediaId) &&
                                losslessFitsNetwork(effectivePreloadQuality)
                        val hasEnabledAddons = extensionManager.hasEnabledAddons()

                        // Try extension first
                        var extStream: AddonStreamResponse? = null
                        if (canUseAddon && hasEnabledAddons) {
                            val queueItem = runCatching {
                                kotlinx.coroutines.withContext(Dispatchers.Main) {
                                    player.findNextMediaItemById(mediaId)
                                        ?: player.mediaItems.find { it.mediaId == mediaId }
                                }
                            }.getOrNull()
                            val queueMeta = queueItem?.metadata
                            val queueMediaMetadata = queueItem?.mediaMetadata
                            val dbSongForAddon = database.song(mediaId).firstOrNull()
                            val addonTitle = dbSongForAddon?.song?.title
                                ?: queueMeta?.title?.takeIf { it.isNotBlank() }
                                ?: queueMediaMetadata?.title?.toString()?.takeIf { it.isNotBlank() }
                            val addonArtist = dbSongForAddon?.artists?.joinToString(", ") { artist -> artist.name }?.replace(" - Topic", "")
                                ?: queueMeta?.artists?.joinToString(", ") { it.name }?.takeIf { it.isNotBlank() }
                                ?: queueMediaMetadata?.artist?.toString()?.takeIf { it.isNotBlank() }
                            val addonDuration = dbSongForAddon?.song?.duration?.let { if (it > 0) it * 1000L else null }
                                ?: queueMeta?.duration?.takeIf { it > 0 }?.times(1000L)

                            extStream = extensionManager.resolveStream(
                                addonTitle,
                                addonArtist,
                                addonDuration,
                                mediaId,
                                runCatching { dataStore.get(PreferredAudioAddonIdKey, "") }.getOrDefault("").takeIf { it.isNotBlank() },
                            )
                        }

                        if (extStream != null) {
                            val flac = extStream.format.contains("flac", ignoreCase = true)
                            val playback = PlaybackData(
                                audioConfig = null,
                                videoDetails = null,
                                playbackTracking = null,
                                format = PlayerResponse.StreamingData.Format(
                                    itag = 0,
                                    url = extStream.url,
                                    mimeType = if (flac) "audio/flac" else "audio/mpeg",
                                    bitrate = if (flac) 1411000 else 320000,
                                    width = null,
                                    height = null,
                                    contentLength = null,
                                    quality = extStream.quality,
                                    fps = null,
                                    qualityLabel = null,
                                    averageBitrate = if (flac) 1411000 else 320000,
                                    audioQuality = "AUDIO_QUALITY_LOSSLESS",
                                    approxDurationMs = null,
                                    audioSampleRate = if (flac) 44100 else 48000,
                                    audioChannels = 2,
                                    loudnessDb = null,
                                    lastModified = null,
                                    signatureCipher = null,
                                    cipher = null,
                                    audioTrack = null
                                ),
                                streamUrl = extStream.url,
                                streamExpiresInSeconds = 3600
                            )
                            val stream = ResolvedStream.from(playback, isFromExtension = true)
                            songUrlCache["${mediaId}_${effectivePreloadQuality.name}"] = stream
                            claimPlayerCache(mediaId, fromAddon = true, database.format(mediaId).firstOrNull()?.codecs)
                            Timber.tag(TAG).d("Preloaded addon stream for $mediaId")

                            prefetchStreamBytes(stream, mediaId, ADDON_PREFETCH_MAX_BYTES)
                            return@runCatching
                        }

                        if (mediaId.startsWith("addon_")) {
                            return@runCatching
                        }

                        // Fallback to YouTube Music prefetch
                        val playbackData =
                            YTPlayerUtils.playerResponseForPlayback(
                                videoId = mediaId,
                                audioQuality = youtubeQualityFor(effectivePreloadQuality),
                                connectivityManager = connectivityManager
                            )

                        playbackData.getOrNull()?.let { playback ->
                            val stream = ResolvedStream.from(playback, isFromExtension = false)
                            songUrlCache["${mediaId}_${effectivePreloadQuality.name}"] = stream
                            claimPlayerCache(mediaId, fromAddon = false, database.format(mediaId).firstOrNull()?.codecs)
                            Timber.tag(TAG).d("Preloaded stream for $mediaId")

                            // AOT prefetch: write the whole track into the player
                            // cache under the same key playback reads, so the
                            // transition to this track starts from disk instead of
                            // the network. Full-track (no byte cap) is affordable
                            // because the chunked upstream serves at line rate.
                            kotlin
                                .runCatching {
                                    Timber.tag(TAG).d("AOT Preloading bytes for $mediaId")
                                    val dataSpec =
                                        DataSpec.Builder()
                                            .setUri(stream.url.toUri())
                                            .setHttpRequestHeaders(stream.headers)
                                            .setKey(mediaId)
                                            .build()
                                    val cacheDataSource = createCacheDataSource().createDataSource()
                                    val cacheWriter =
                                        androidx.media3.datasource.cache.CacheWriter(
                                            cacheDataSource,
                                            dataSpec,
                                            null,
                                            null
                                        )
                                    cacheWriter.cache()
                                    Timber.tag(TAG).d("AOT Preloading bytes for $mediaId completed")
                                }
                                .onFailure { e ->
                                    if (e !is kotlinx.coroutines.CancellationException) {
                                        Timber.tag(TAG).e(e, "AOT Preloading bytes failed for $mediaId")
                                    }
                                }
                        }
                    }
                }

                if (preloadLyrics) {
                    val dbLyrics = database.lyrics(mediaId).firstOrNull()
                    if (dbLyrics == null) {
                        Timber.tag(TAG).d("Preloading lyrics for $mediaId")
                        val dbSong = database.song(mediaId).firstOrNull()
                        if (dbSong != null) {
                            kotlin.runCatching {
                                val metadata = com.epsilonmusic.app.models.MediaMetadata(
                                    id = dbSong.song.id,
                                    title = dbSong.song.title,
                                    artists = dbSong.artists.map { artist -> com.epsilonmusic.app.models.MediaMetadata.Artist(artist.id, artist.name) },
                                    duration = dbSong.song.duration,
                                    thumbnailUrl = dbSong.thumbnailUrl
                                )
                                val lyricsResult = lyricsHelper.getLyrics(metadata)
                                database.query {
                                    upsert(com.epsilonmusic.app.db.entities.LyricsEntity(id = mediaId, lyrics = lyricsResult.lyrics ?: ""))
                                }
                                Timber.tag(TAG).d("Preloaded lyrics for $mediaId")
                            }
                        }
                    }
                }
            }
        }
    }

    private fun checkAndSubmitListenBrainzFinished() {
        listenBrainzCurrentMediaId?.let { mediaId ->
            val startTs = listenBrainzCurrentStartTs
            if (startTs > 0) {
                scope.launch {
                    val mediaMetadata = player.mediaItems.find { it.mediaId == mediaId }?.metadata
                    val dbSong = if (mediaMetadata == null) database.song(mediaId).firstOrNull() else null
                    
                    val title = mediaMetadata?.title ?: dbSong?.song?.title ?: return@launch
                    val artistNames = mediaMetadata?.artists?.joinToString(" & ") { it.name } 
                        ?: dbSong?.artists?.joinToString(" & ") { it.name } ?: ""
                    val releaseName = mediaMetadata?.album?.title ?: dbSong?.album?.title ?: ""
                    val durationMs = mediaMetadata?.duration?.takeIf { it != -1 }?.times(1000L) 
                        ?: dbSong?.song?.duration?.takeIf { it != -1 }?.times(1000L) ?: 0L

                    updateListenBrainz(title, artistNames, releaseName, durationMs, isFinished = true, startMs = startTs, endMs = System.currentTimeMillis())
                }
            }
        }
        listenBrainzCurrentStartTs = 0L
        listenBrainzCurrentMediaId = null
    }

    private fun checkAndSubmitListenBrainzPlayingNow(mediaId: String) {
        scope.launch {
            val mediaMetadata = player.mediaItems.find { it.mediaId == mediaId }?.metadata
            val dbSong = if (mediaMetadata == null) database.song(mediaId).firstOrNull() else null
            
            val title = mediaMetadata?.title ?: dbSong?.song?.title ?: return@launch
            val artistNames = mediaMetadata?.artists?.joinToString(" & ") { it.name } 
                ?: dbSong?.artists?.joinToString(" & ") { it.name } ?: ""
            val releaseName = mediaMetadata?.album?.title ?: dbSong?.album?.title ?: ""
            val durationMs = mediaMetadata?.duration?.takeIf { it != -1 }?.times(1000L) 
                ?: dbSong?.song?.duration?.takeIf { it != -1 }?.times(1000L) ?: 0L

            updateListenBrainz(title, artistNames, releaseName, durationMs, isFinished = false)
        }
    }
}
