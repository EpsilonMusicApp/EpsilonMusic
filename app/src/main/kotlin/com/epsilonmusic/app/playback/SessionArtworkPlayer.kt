package com.epsilonmusic.app.playback

import android.content.Context
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.media3.common.C
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import com.epsilonmusic.app.utils.AutomotiveArtwork.withAutomotiveArtworkUri

/**
 * The player exposed through the [androidx.media3.session.MediaSession].
 *
 * Android Auto and the instrument cluster read the now-playing cover from the
 * legacy session metadata (album-art / display-icon URI plus an optional
 * bitmap), which Media3 builds from [getMediaMetadata]. The items carry
 * `https://` cover URLs, which those surfaces do not load, so the cover showed
 * up only where the bitmap happened to be used. This swaps the URI for the
 * local [com.epsilonmusic.app.utils.AutomotiveArtworkProvider] one at the
 * session boundary only: the app UI keeps using the ExoPlayer directly and is
 * unaffected.
 *
 * It also adds the current song's synced lyrics as `lyricInfo` for ColorOS /
 * OxygenOS lock-screen and AOD lyrics (see [OplusLyricInfo]).
 */
class SessionArtworkPlayer(
    private val context: Context,
    player: Player,
    private val lyricInfo: SessionLyricInfo? = null,
    /** Wraps notification/lock-screen/headset skips so they can fade (see MusicService). */
    private val skipWithFade: ((Boolean, () -> Unit) -> Unit)? = null,
    /** Runs a skip still waiting on its fade-out right away (see MusicService.settlePendingSkip). */
    private val settlePendingSkip: (() -> Unit)? = null,
) : ForwardingPlayer(player) {

    private val listeners = mutableSetOf<Player.Listener>()

    override fun getMediaMetadata(): MediaMetadata =
        withLyricInfo(super.getMediaMetadata().withAutomotiveArtworkUri(context))

    /**
     * Media3 copies String extras into the platform session metadata, where
     * ColorOS SystemUI reads `lyricInfo`. [MediaMetadata.equals] ignores extras,
     * so the session would not republish an extras-only change (lyrics usually
     * arrive after the track started); the station field takes part in equals,
     * is not exported to the platform session and gets an invisible suffix
     * (appended to any existing station) that alternates with every new payload.
     */
    private fun withLyricInfo(metadata: MediaMetadata): MediaMetadata {
        val info = lyricInfo?.current(super.getCurrentMediaItem()?.mediaId) ?: return metadata
        val extras = Bundle(metadata.extras ?: Bundle()).apply { putString(OplusLyricInfo.METADATA_KEY, info.json) }
        return metadata.buildUpon()
            .setExtras(extras)
            .setStation("${metadata.station ?: ""}${info.stamp}")
            .build()
    }

    /** Republishes the session metadata after [SessionLyricInfo] changed. */
    fun onLyricInfoChanged() {
        val dispatch = Runnable {
            val metadata = getMediaMetadata()
            listeners.toList().forEach { it.onMediaMetadataChanged(metadata) }
        }
        if (Looper.myLooper() == applicationLooper) dispatch.run() else Handler(applicationLooper).post(dispatch)
    }

    override fun addListener(listener: Player.Listener) {
        listeners.add(listener)
        super.addListener(listener)
    }

    override fun removeListener(listener: Player.Listener) {
        listeners.remove(listener)
        super.removeListener(listener)
    }

    override fun getCurrentMediaItem(): MediaItem? =
        super.getCurrentMediaItem()?.withAutomotiveArtworkUri(context)

    override fun seekToNext() = withSkipFade(towardNext = true) { super.seekToNext() }

    override fun seekToNextMediaItem() =
        withSkipFade(towardNext = true) { super.seekToNextMediaItem() }

    override fun seekToPrevious() {
        settlePendingSkip?.invoke()
        // Decide now, as the player would, between the previous song and restarting this one: the
        // fade-out's short wait must not change the answer (the position passing the restart
        // point, or the song ending on its own and moving the queue on).
        val unseekableLive = isCurrentMediaItemLive && !isCurrentMediaItemSeekable
        val toPreviousItem =
            hasPreviousMediaItem() && (unseekableLive || currentPosition <= maxSeekToPreviousPosition)
        when {
            // The player ignores these; nothing to fade.
            currentTimeline.isEmpty || isPlayingAd || (unseekableLive && !toPreviousItem) ->
                super.seekToPrevious()
            toPreviousItem -> fadeToPreviousItem()
            else -> {
                // Restart this queue entry, found again after the wait in case the queue was
                // reordered. If it was removed meanwhile, playback has already moved on to
                // another song: leave that.
                val current = currentMediaItemIndex
                val currentUid = wrappedPlayer.windowUidAt(current)
                withSkipFade(towardNext = false) {
                    val index = wrappedPlayer.queueIndexOf(currentUid, current)
                    if (index != C.INDEX_UNSET) super.seekTo(index, 0L)
                }
            }
        }
    }

    override fun seekToPreviousMediaItem() {
        settlePendingSkip?.invoke()
        fadeToPreviousItem()
    }

    /**
     * Fades to the previous song, picked now so the wait (the song ending on its own, the queue
     * being edited) can't change where it lands.
     */
    private fun fadeToPreviousItem() {
        val target = previousMediaItemIndex
        // No previous song, or it is this one again (repeat): keep the player's own handling.
        if (target == C.INDEX_UNSET || target == currentMediaItemIndex) {
            withSkipFade(towardNext = false) { super.seekToPreviousMediaItem() }
            return
        }
        val targetUid = wrappedPlayer.windowUidAt(target)
        withSkipFade(towardNext = false) {
            val index = wrappedPlayer.queueIndexOf(targetUid, target)
            when {
                index != C.INDEX_UNSET -> super.seekToDefaultPosition(index)
                // That song was removed meanwhile: go to whatever is before the current song now.
                hasPreviousMediaItem() -> super.seekToPreviousMediaItem()
            }
        }
    }

    private fun withSkipFade(towardNext: Boolean, skip: () -> Unit) {
        val wrapper = skipWithFade
        if (wrapper != null) wrapper(towardNext, skip) else skip()
    }
}

/**
 * Where the queue entry [windowUid] is now: [expectedIndex] if it is still there, else wherever
 * it was moved, or [C.INDEX_UNSET] if it was removed. Matching the entry rather than the song
 * keeps the right copy when the same song is in the queue more than once.
 */
internal fun Player.queueIndexOf(windowUid: Any, expectedIndex: Int): Int {
    val timeline = currentTimeline
    val window = Timeline.Window()
    if (
        expectedIndex in 0 until timeline.windowCount &&
            timeline.getWindow(expectedIndex, window).uid == windowUid
    ) {
        return expectedIndex
    }
    for (i in 0 until timeline.windowCount) {
        if (timeline.getWindow(i, window).uid == windowUid) return i
    }
    return C.INDEX_UNSET
}

/** The identity of the queue entry at [index], stable while the queue is reordered. */
internal fun Player.windowUidAt(index: Int): Any =
    currentTimeline.getWindow(index, Timeline.Window()).uid
