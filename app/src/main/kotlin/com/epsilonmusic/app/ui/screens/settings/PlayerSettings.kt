

package com.epsilonmusic.app.ui.screens.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.epsilonmusic.app.BuildConfig
import com.epsilonmusic.app.LocalPlayerAwareWindowInsets
import com.epsilonmusic.app.R
import com.epsilonmusic.app.constants.AudioLoudnessPreset
import com.epsilonmusic.app.constants.AudioLoudnessPresetKey
import com.epsilonmusic.app.constants.AudioNormalizationKey
import com.epsilonmusic.app.constants.AudioOffload
import com.epsilonmusic.app.constants.AudioQuality
import com.epsilonmusic.app.constants.AudioQualityKey
import com.epsilonmusic.app.constants.AudioQualityWifiKey
import com.epsilonmusic.app.constants.AudioQualityCellularKey
import com.epsilonmusic.app.constants.ShowBestPartKey
import com.epsilonmusic.app.constants.ShowSeekButtonsKey
import com.epsilonmusic.app.constants.AutoDownloadOnLikeKey
import com.epsilonmusic.app.constants.DownloadWithMetadataKey
import com.epsilonmusic.app.constants.AutomixCrossfadeKey
import com.epsilonmusic.app.constants.AutomixDebugOverlayKey
import com.epsilonmusic.app.constants.CrossfadeDurationKey
import com.epsilonmusic.app.constants.CrossfadeEnabledKey
import com.epsilonmusic.app.constants.CrossfadeGaplessKey
import com.epsilonmusic.app.constants.CrossfadeManualSkipKey
import com.epsilonmusic.app.constants.CrossmixLengthKey
import com.epsilonmusic.app.constants.CrossmixStuntsKey
import com.epsilonmusic.app.constants.CrossmixStyleKey
import com.epsilonmusic.app.constants.MonochromeSourceEnabledKey
import com.epsilonmusic.app.playback.smart.CrossmixLength
import com.epsilonmusic.app.playback.smart.CrossmixStyle
import com.epsilonmusic.app.constants.AutoLoadMoreKey
import com.epsilonmusic.app.constants.AutoSkipNextOnErrorKey
import com.epsilonmusic.app.constants.DisableLoadMoreWhenRepeatAllKey
import com.epsilonmusic.app.constants.EnableGoogleCastKey
import com.epsilonmusic.app.constants.HistoryDuration
import com.epsilonmusic.app.constants.KeepScreenOn
import com.epsilonmusic.app.constants.PauseOnMute
import com.epsilonmusic.app.constants.PersistentQueueKey
import com.epsilonmusic.app.constants.PersistentShuffleAcrossQueuesKey
import com.epsilonmusic.app.constants.PreventDuplicateTracksInQueueKey
import com.epsilonmusic.app.constants.RememberShuffleAndRepeatKey
import com.epsilonmusic.app.constants.ResumeOnBluetoothConnectKey
import com.epsilonmusic.app.constants.AutoplayOnAutomotiveConnectKey
import com.epsilonmusic.app.constants.ScreenOffVolumeKeyControlsKey
import com.epsilonmusic.app.constants.SeekExtraSeconds
import com.epsilonmusic.app.constants.ShufflePlaylistFirstKey
import com.epsilonmusic.app.constants.SimilarContent

import com.epsilonmusic.app.constants.SkipSilenceInstantKey
import com.epsilonmusic.app.constants.SkipSilenceKey
import com.epsilonmusic.app.constants.StopMusicOnTaskClearKey
import com.epsilonmusic.app.constants.EnableExportAsMp3Key

import com.epsilonmusic.app.constants.PreloadNextSongEnabledKey
import com.epsilonmusic.app.constants.PreloadNextSongLimitKey
import com.epsilonmusic.app.constants.PreloadLyricsEnabledKey

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.epsilonmusic.app.ui.component.DefaultDialog
import com.epsilonmusic.app.ui.component.EnumDialog
import com.epsilonmusic.app.ui.component.IconButton
import com.epsilonmusic.app.ui.component.Material3SettingsGroup
import com.epsilonmusic.app.ui.component.Material3SettingsItem
import com.epsilonmusic.app.ui.utils.backToMain
import com.epsilonmusic.app.utils.rememberEnumPreference
import com.epsilonmusic.app.utils.rememberPreference
import kotlin.math.roundToInt
import android.content.Intent
import android.net.Uri

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerSettings(
    navController: NavController,
    scrollBehavior: TopAppBarScrollBehavior,
highlightKey: String? = null) {
    val scrollState = androidx.compose.foundation.rememberScrollState()

    val (audioQuality, onAudioQualityChange) = rememberEnumPreference(
        AudioQualityKey,
        defaultValue = AudioQuality.OPUS
    )
    val (audioQualityWifi, onAudioQualityWifiChange) = rememberEnumPreference(
        AudioQualityWifiKey,
        defaultValue = AudioQuality.LOSSLESS
    )
    val (audioQualityCellular, onAudioQualityCellularChange) = rememberEnumPreference(
        AudioQualityCellularKey,
        defaultValue = AudioQuality.MEDIUM
    )

    val (crossfadeEnabled, onCrossfadeEnabledChange) = rememberPreference(
        CrossfadeEnabledKey,
        defaultValue = false
    )
    val (crossfadeDuration, onCrossfadeDurationChange) = rememberPreference(
        CrossfadeDurationKey,
        defaultValue = 5f
    )
    val (automixCrossfade, onAutomixCrossfadeChange) = rememberPreference(
        AutomixCrossfadeKey,
        defaultValue = false
    )
    val (automixDebugOverlay, onAutomixDebugOverlayChange) = rememberPreference(
        AutomixDebugOverlayKey,
        defaultValue = false
    )
    val (crossfadeGapless, onCrossfadeGaplessChange) = rememberPreference(
        CrossfadeGaplessKey,
        defaultValue = true
    )
    val (crossfadeManualSkip, onCrossfadeManualSkipChange) = rememberPreference(
        CrossfadeManualSkipKey,
        defaultValue = false
    )
    val (showBestPart, onShowBestPartChange) = rememberPreference(
        ShowBestPartKey,
        defaultValue = true
    )
    val (crossmixStyleName, onCrossmixStyleChange) = rememberPreference(
        CrossmixStyleKey,
        defaultValue = CrossmixStyle.AUTO.name
    )
    val (crossmixLengthName, onCrossmixLengthChange) = rememberPreference(
        CrossmixLengthKey,
        defaultValue = CrossmixLength.MEDIUM.name
    )
    val (crossmixStunts, onCrossmixStuntsChange) = rememberPreference(
        CrossmixStuntsKey,
        defaultValue = true
    )
    val crossmixStyle =
        runCatching { CrossmixStyle.valueOf(crossmixStyleName) }.getOrDefault(CrossmixStyle.AUTO)
    val crossmixLength =
        runCatching { CrossmixLength.valueOf(crossmixLengthName) }.getOrDefault(CrossmixLength.MEDIUM)
    val (monochromeSourceEnabled, onMonochromeSourceEnabledChange) = rememberPreference(
        MonochromeSourceEnabledKey,
        defaultValue = false
    )
    val (persistentQueue, onPersistentQueueChange) = rememberPreference(
        PersistentQueueKey,
        defaultValue = true
    )
    val (skipSilence, onSkipSilenceChange) = rememberPreference(
        SkipSilenceKey,
        defaultValue = false
    )
    val (skipSilenceInstant, onSkipSilenceInstantChange) = rememberPreference(
        SkipSilenceInstantKey,
        defaultValue = false
    )
    val (audioNormalization, onAudioNormalizationChange) = rememberPreference(
        AudioNormalizationKey,
        defaultValue = true
    )
    val (audioLoudnessPreset, onAudioLoudnessPresetChange) = rememberEnumPreference(
        AudioLoudnessPresetKey,
        defaultValue = AudioLoudnessPreset.NORMAL
    )
    var showLoudnessPresetDialog by remember { mutableStateOf(false) }
    var showCrossmixStyleDialog by remember { mutableStateOf(false) }
    var showCrossmixLengthDialog by remember { mutableStateOf(false) }

    val (audioOffload, onAudioOffloadChange) = rememberPreference(
        key = AudioOffload,
        defaultValue = false
    )


    val (preloadNextSongEnabled, onPreloadNextSongEnabledChange) = rememberPreference(
        key = PreloadNextSongEnabledKey,
        defaultValue = true
    )

    val (preloadNextSongLimit, onPreloadNextSongLimitChange) = rememberPreference(
        key = PreloadNextSongLimitKey,
        defaultValue = 10
    )

    val (preloadLyricsEnabled, onPreloadLyricsEnabledChange) = rememberPreference(
        key = PreloadLyricsEnabledKey,
        defaultValue = true
    )

    val (dataSaverEnabled, onDataSaverEnabledChange) = rememberPreference(
        key = com.epsilonmusic.app.constants.DataSaverEnabledKey,
        defaultValue = false
    )

    val (enableExportAsMp3, onEnableExportAsMp3Change) = rememberPreference(
        key = EnableExportAsMp3Key,
        defaultValue = false
    )

    val context = androidx.compose.ui.platform.LocalContext.current

    val (enableGoogleCast, onEnableGoogleCastChange) = rememberPreference(
        key = EnableGoogleCastKey,
        defaultValue = true
    )

    val (showSeekButtons, onShowSeekButtonsChange) = rememberPreference(
        ShowSeekButtonsKey,
        defaultValue = false
    )

    val (seekExtraSeconds, onSeekExtraSeconds) = rememberPreference(
        SeekExtraSeconds,
        defaultValue = false
    )

    val (autoLoadMore, onAutoLoadMoreChange) = rememberPreference(
        AutoLoadMoreKey,
        defaultValue = true
    )
    val (disableLoadMoreWhenRepeatAll, onDisableLoadMoreWhenRepeatAllChange) = rememberPreference(
        DisableLoadMoreWhenRepeatAllKey,
        defaultValue = false
    )
    val (autoDownloadOnLike, onAutoDownloadOnLikeChange) = rememberPreference(
        AutoDownloadOnLikeKey,
        defaultValue = false
    )
    val (downloadWithMetadata, onDownloadWithMetadataChange) = rememberPreference(
        DownloadWithMetadataKey,
        defaultValue = true
    )
    val (similarContentEnabled, similarContentEnabledChange) = rememberPreference(
        key = SimilarContent,
        defaultValue = true
    )
    val (autoSkipNextOnError, onAutoSkipNextOnErrorChange) = rememberPreference(
        AutoSkipNextOnErrorKey,
        defaultValue = false
    )
    val (persistentShuffleAcrossQueues, onPersistentShuffleAcrossQueuesChange) = rememberPreference(
        PersistentShuffleAcrossQueuesKey,
        defaultValue = false
    )
    val (rememberShuffleAndRepeat, onRememberShuffleAndRepeatChange) = rememberPreference(
        RememberShuffleAndRepeatKey,
        defaultValue = true
    )
    val (shufflePlaylistFirst, onShufflePlaylistFirstChange) = rememberPreference(
        ShufflePlaylistFirstKey,
        defaultValue = false
    )
    val (preventDuplicateTracksInQueue, onPreventDuplicateTracksInQueueChange) = rememberPreference(
        PreventDuplicateTracksInQueueKey,
        defaultValue = false
    )
    val (stopMusicOnTaskClear, onStopMusicOnTaskClearChange) = rememberPreference(
        StopMusicOnTaskClearKey,
        // Keep in sync with MainActivity.kt — default is enabled so music stops
        // when the app is removed from recents unless the user opts out
        defaultValue = true
    )
    val (pauseOnMute, onPauseOnMuteChange) = rememberPreference(
        PauseOnMute,
        defaultValue = false
    )
    val (screenOffVolumeKeyControls, onScreenOffVolumeKeyControlsChange) = rememberPreference(
        ScreenOffVolumeKeyControlsKey,
        defaultValue = true
    )
    val (resumeOnBluetoothConnect, onResumeOnBluetoothConnectChange) = rememberPreference(
        ResumeOnBluetoothConnectKey,
        defaultValue = false
    )
    val (autoplayOnAutomotiveConnect, onAutoplayOnAutomotiveConnectChange) = rememberPreference(
        AutoplayOnAutomotiveConnectKey,
        defaultValue = false
    )
    val (keepScreenOn, onKeepScreenOnChange) = rememberPreference(
        KeepScreenOn,
        defaultValue = false
    )
    val (historyDuration, onHistoryDurationChange) = rememberPreference(
        HistoryDuration,
        defaultValue = 1f
    )

    var showAudioQualityWifiDialog by remember { mutableStateOf(false) }
    var showAudioQualityCellularDialog by remember { mutableStateOf(false) }
    var showDownloadQualityDialog by remember { mutableStateOf(false) }
    var showPlaybackEngineDialog by remember { mutableStateOf(false) }

    val (playbackEngine, onPlaybackEngineChange) = rememberEnumPreference(
        com.epsilonmusic.app.constants.PlaybackEngineKey,
        defaultValue = com.epsilonmusic.app.constants.PlaybackEngine.AUTO
    )

    val (downloadQuality, onDownloadQualityChange) = rememberEnumPreference(
        com.epsilonmusic.app.constants.DownloadQualityKey,
        defaultValue = com.epsilonmusic.app.constants.DownloadQuality.YOUTUBE
    )

    if (showLoudnessPresetDialog) {
        EnumDialog(
            onDismiss = { showLoudnessPresetDialog = false },
            onSelect = {
                onAudioLoudnessPresetChange(it)
                showLoudnessPresetDialog = false
            },
            title = stringResource(R.string.audio_loudness_preset),
            current = audioLoudnessPreset,
            values = listOf(
                AudioLoudnessPreset.QUIET,
                AudioLoudnessPreset.NORMAL,
                AudioLoudnessPreset.LOUD,
                AudioLoudnessPreset.AGGRESSIVE,
            ),
            valueText = {
                when (it) {
                    AudioLoudnessPreset.QUIET -> stringResource(R.string.loudness_preset_quiet)
                    AudioLoudnessPreset.NORMAL -> stringResource(R.string.loudness_preset_normal)
                    AudioLoudnessPreset.LOUD -> stringResource(R.string.loudness_preset_loud)
                    AudioLoudnessPreset.AGGRESSIVE -> stringResource(R.string.loudness_preset_aggressive)
                }
            },
        )
    }

    if (showCrossmixStyleDialog) {
        EnumDialog(
            onDismiss = { showCrossmixStyleDialog = false },
            onSelect = {
                onCrossmixStyleChange(it.name)
                showCrossmixStyleDialog = false
            },
            title = stringResource(R.string.crossmix_style),
            current = crossmixStyle,
            values = CrossmixStyle.entries.toList(),
            valueText = { "${it.title} — ${it.subtitle}" },
        )
    }

    if (showCrossmixLengthDialog) {
        EnumDialog(
            onDismiss = { showCrossmixLengthDialog = false },
            onSelect = {
                onCrossmixLengthChange(it.name)
                showCrossmixLengthDialog = false
            },
            title = stringResource(R.string.crossmix_length),
            current = crossmixLength,
            values = CrossmixLength.entries.toList(),
            valueText = { "${it.label} (${it.defaultSeconds.toInt()}s base)" },
        )
    }

    if (showAudioQualityWifiDialog) {
        EnumDialog(
            onDismiss = { showAudioQualityWifiDialog = false },
            onSelect = {
                onAudioQualityWifiChange(it)
                showAudioQualityWifiDialog = false
            },
            title = stringResource(R.string.audio_quality_wifi),
            current = audioQualityWifi,
            values = listOf(
                AudioQuality.LOSSLESS,
                AudioQuality.HIGH,
                AudioQuality.MEDIUM,
                AudioQuality.LOW,
            ),
            valueText = { it.label },
            valueDescription = { "${it.detail} (${it.hourly})" }
        )
    }

    if (showAudioQualityCellularDialog) {
        EnumDialog(
            onDismiss = { showAudioQualityCellularDialog = false },
            onSelect = {
                onAudioQualityCellularChange(it)
                showAudioQualityCellularDialog = false
            },
            title = stringResource(R.string.audio_quality_cellular),
            current = audioQualityCellular,
            values = listOf(
                AudioQuality.MEDIUM,
                AudioQuality.LOW,
                AudioQuality.HIGH,
                AudioQuality.LOSSLESS,
            ),
            valueText = { it.label },
            valueDescription = { "${it.detail} (${it.hourly})" }
        )
    }

    if (showDownloadQualityDialog) {
        EnumDialog(
            onDismiss = { showDownloadQualityDialog = false },
            onSelect = {
                onDownloadQualityChange(it)
                showDownloadQualityDialog = false
            },
            title = stringResource(R.string.download_quality_title),
            current = downloadQuality,
            values = listOf(com.epsilonmusic.app.constants.DownloadQuality.YOUTUBE),
            valueText = {
                when (it) {
                    com.epsilonmusic.app.constants.DownloadQuality.YOUTUBE -> "YouTube Music (AAC/Default)"
                    else -> ""
                }
            }
        )
    }

    if (showPlaybackEngineDialog) {
        EnumDialog(
            onDismiss = { showPlaybackEngineDialog = false },
            onSelect = {
                onPlaybackEngineChange(it)
                com.epsilonmusic.app.utils.YTPlayerUtils.playbackEngine = it
                showPlaybackEngineDialog = false
            },
            title = "Playback Engine",
            current = playbackEngine,
            values = listOf(
                com.epsilonmusic.app.constants.PlaybackEngine.POTOKEN,
                com.epsilonmusic.app.constants.PlaybackEngine.BRAVEPIPE,
                com.epsilonmusic.app.constants.PlaybackEngine.AUTO,
            ),
            valueText = {
                when (it) {
                    com.epsilonmusic.app.constants.PlaybackEngine.POTOKEN -> "PoToken (Recommended)"
                    com.epsilonmusic.app.constants.PlaybackEngine.BRAVEPIPE -> "BravePipe (NewPipe)"
                    com.epsilonmusic.app.constants.PlaybackEngine.AUTO -> "Auto (Try Both)"
                }
            },
            valueDescription = {
                when (it) {
                    com.epsilonmusic.app.constants.PlaybackEngine.POTOKEN -> "Uses WebView PoToken + CipherDeobfuscator. Most reliable and future-proof."
                    com.epsilonmusic.app.constants.PlaybackEngine.BRAVEPIPE -> "Uses NewPipe extractor for stream resolution. Lightweight but may break with YouTube updates."
                    com.epsilonmusic.app.constants.PlaybackEngine.AUTO -> "Tries PoToken first, falls back to BravePipe if it fails."
                }
            }
        )
    }

    Column(
        Modifier
            .windowInsetsPadding(
                LocalPlayerAwareWindowInsets.current.only(
                    WindowInsetsSides.Horizontal
                )
            )
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp)
    ) {
        var showCrossfadeBetaDialog by remember { mutableStateOf(false) }

        if (showCrossfadeBetaDialog) {
            DefaultDialog(
                onDismiss = { showCrossfadeBetaDialog = false },
                title = { Text(stringResource(R.string.crossfade_beta_title)) },
                buttons = {
                    TextButton(onClick = { showCrossfadeBetaDialog = false }) {
                        Text(stringResource(R.string.cancel))
                    }
                    TextButton(onClick = {
                        showCrossfadeBetaDialog = false
                        onCrossfadeEnabledChange(true)
                    }) {
                        Text(stringResource(R.string.enable))
                    }
                }
            ) {
                Text(stringResource(R.string.crossfade_beta_message))
            }
        }





        Spacer(
            Modifier.windowInsetsPadding(
                LocalPlayerAwareWindowInsets.current.only(
                    WindowInsetsSides.Top
                )
            )
        )

        Spacer(modifier = Modifier.height(16.dp))

        Material3SettingsGroup(
            scrollState = scrollState,
            title = "Data Saver",
            items = buildList {
                add(Material3SettingsItem(
                    isHighlighted = (highlightKey == "Data Saver Mode (Beta)"),
                    icon = painterResource(R.drawable.offline),
                    title = { Text("Data Saver Mode (Beta)") },
                    description = { Text("Disable lyrics, videos, preloading, background syncs, and force Opus audio to save data.") },
                    trailingContent = {
                        Switch(
                            checked = dataSaverEnabled,
                            onCheckedChange = onDataSaverEnabledChange,
                            thumbContent = {
                                Icon(
                                    painter = painterResource(
                                        id = if (dataSaverEnabled) R.drawable.check else R.drawable.close
                                    ),
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize)
                                )
                            }
                        )
                    },
                    onClick = { onDataSaverEnabledChange(!dataSaverEnabled) }
                ))
            }
        )

        Spacer(modifier = Modifier.height(16.dp))

        Material3SettingsGroup(scrollState = scrollState, 
            title = stringResource(R.string.player),
            items = buildList {
                add(Material3SettingsItem(
    isHighlighted = (highlightKey == stringResource(R.string.show_seek_buttons)),
                    icon = painterResource(R.drawable.fast_forward),
                    title = { Text(stringResource(R.string.show_seek_buttons)) },
                    description = { Text(stringResource(R.string.show_seek_buttons_desc)) },
                    trailingContent = {
                        Switch(checked = showSeekButtons, onCheckedChange = onShowSeekButtonsChange)
                    },
                    onClick = { onShowSeekButtonsChange(!showSeekButtons) }
                ))

                add(Material3SettingsItem(
    isHighlighted = (highlightKey == stringResource(R.string.audio_quality_wifi)),
                    icon = painterResource(R.drawable.wifi_proxy),
                    title = { Text(stringResource(R.string.audio_quality_wifi)) },
                    description = {
                        Text("${audioQualityWifi.label} · ${audioQualityWifi.detail}")
                    },
                    onClick = { showAudioQualityWifiDialog = true }
                ))

                add(Material3SettingsItem(
    isHighlighted = (highlightKey == stringResource(R.string.audio_quality_cellular)),
                    icon = painterResource(R.drawable.network_node),
                    title = { Text(stringResource(R.string.audio_quality_cellular)) },
                    description = {
                        Text("${audioQualityCellular.label} · ${audioQualityCellular.detail} (${audioQualityCellular.hourly})")
                    },
                    onClick = { showAudioQualityCellularDialog = true }
                ))
                
                add(Material3SettingsItem(
    isHighlighted = (highlightKey == stringResource(R.string.download_quality_title)),
                    icon = painterResource(R.drawable.download),
                    title = { Text(stringResource(R.string.download_quality_title)) },
                    description = {
                        Text(
                            when (downloadQuality) {
                                com.epsilonmusic.app.constants.DownloadQuality.YOUTUBE -> "YouTube Music (AAC/Default)"
                                else -> "YouTube Music (AAC/Default)"
                            }
                        )
                    },
                    onClick = { showDownloadQualityDialog = true }
                ))

                add(Material3SettingsItem(
    isHighlighted = (highlightKey == stringResource(R.string.monochrome_source)),
                    icon = painterResource(R.drawable.music_note),
                    title = { Text(stringResource(R.string.monochrome_source)) },
                    description = { Text(stringResource(R.string.monochrome_source_desc)) },
                    trailingContent = {
                        Switch(
                            checked = monochromeSourceEnabled,
                            onCheckedChange = onMonochromeSourceEnabledChange,
                            thumbContent = {
                                Icon(
                                    painter = painterResource(
                                        id = if (monochromeSourceEnabled) R.drawable.check else R.drawable.close
                                    ),
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize)
                                )
                            }
                        )
                    },
                    onClick = { onMonochromeSourceEnabledChange(!monochromeSourceEnabled) }
                ))

                add(Material3SettingsItem(
    isHighlighted = false,
                    icon = painterResource(R.drawable.tune),
                    title = { Text("Playback Engine") },
                    description = {
                        Text(
                            when (playbackEngine) {
                                com.epsilonmusic.app.constants.PlaybackEngine.POTOKEN -> "PoToken (Recommended)"
                                com.epsilonmusic.app.constants.PlaybackEngine.BRAVEPIPE -> "BravePipe (NewPipe)"
                                com.epsilonmusic.app.constants.PlaybackEngine.AUTO -> "Auto (Try Both)"
                            }
                        )
                    },
                    onClick = { showPlaybackEngineDialog = true }
                ))


                add(Material3SettingsItem(
    isHighlighted = (highlightKey == stringResource(R.string.crossfade)),
                    icon = painterResource(R.drawable.linear_scale),
                    title = { Text(stringResource(R.string.crossfade)) },
                    description = { 
                        Text(stringResource(R.string.crossfade_desc)) 
                    },
                    showBadge = true,
                    trailingContent = {
                        Switch(
                            checked = crossfadeEnabled,
                            onCheckedChange = {
                                if (!crossfadeEnabled) {
                                    showCrossfadeBetaDialog = true
                                } else {
                                    onCrossfadeEnabledChange(false)
                                }
                            },
                            thumbContent = {
                                Icon(
                                    painter = painterResource(
                                        id = if (crossfadeEnabled) R.drawable.check else R.drawable.close
                                    ),
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize)
                                )
                            }
                        )
                    },
                    onClick = {
                        if (!crossfadeEnabled) {
                            showCrossfadeBetaDialog = true
                        } else {
                            onCrossfadeEnabledChange(false)
                        }
                    }
                ))
                if (crossfadeEnabled) {
                    add(Material3SettingsItem(
    isHighlighted = (highlightKey == stringResource(R.string.crossfade_duration)),
                        icon = painterResource(R.drawable.timer),
                        title = { Text(stringResource(R.string.crossfade_duration)) },
                        description = {
                            Column {
                                Text(pluralStringResource(R.plurals.seconds, crossfadeDuration.toInt(), crossfadeDuration.toInt()))
                                Slider(
                                    value = crossfadeDuration,
                                    onValueChange = onCrossfadeDurationChange,
                                    valueRange = 1f..15f,
                                    steps = 14
                                )
                            }
                        }
                    ))
                    add(Material3SettingsItem(
    isHighlighted = (highlightKey == stringResource(R.string.crossfade_gapless)),
                        icon = painterResource(R.drawable.album),
                        title = { Text(stringResource(R.string.crossfade_gapless)) },
                        description = { Text(stringResource(R.string.crossfade_gapless_desc)) },
                        trailingContent = {
                            Switch(
                                checked = crossfadeGapless,
                                onCheckedChange = onCrossfadeGaplessChange,
                                thumbContent = {
                                    Icon(
                                        painter = painterResource(
                                            id = if (crossfadeGapless) R.drawable.check else R.drawable.close
                                        ),
                                        contentDescription = null,
                                        modifier = Modifier.size(SwitchDefaults.IconSize)
                                    )
                                }
                            )
                        },
                        onClick = { onCrossfadeGaplessChange(!crossfadeGapless) }
                    ))
                    add(Material3SettingsItem(
                        isHighlighted = highlightKey == stringResource(R.string.automix),
                        icon = painterResource(R.drawable.graphic_eq),
                        title = { Text(stringResource(R.string.automix)) },
                        description = { Text(stringResource(R.string.automix_desc)) },
                        trailingContent = {
                            Switch(
                                checked = automixCrossfade,
                                onCheckedChange = {
                                    onAutomixCrossfadeChange(it)
                                    // Automix is implemented as crossfade-driven blending —
                                    // enabling it without crossfade left it silently inert,
                                    // so keep the two toggles in sync.
                                    onCrossfadeEnabledChange(it)
                                },
                                thumbContent = {
                                    Icon(
                                        painter = painterResource(
                                            id = if (automixCrossfade) R.drawable.check else R.drawable.close
                                        ),
                                        contentDescription = null,
                                        modifier = Modifier.size(SwitchDefaults.IconSize)
                                    )
                                }
                            )
                        },
                        onClick = {
                            val newValue = !automixCrossfade
                            onAutomixCrossfadeChange(newValue)
                            onCrossfadeEnabledChange(newValue)
                        }
                    ))
                    add(Material3SettingsItem(
    isHighlighted = (highlightKey == stringResource(R.string.crossmix_style)),
                        icon = painterResource(R.drawable.graphic_eq),
                        title = { Text(stringResource(R.string.crossmix_style)) },
                        description = { Text("${crossmixStyle.title} — ${crossmixStyle.subtitle}") },
                        onClick = { showCrossmixStyleDialog = true }
                    ))
                    add(Material3SettingsItem(
    isHighlighted = (highlightKey == stringResource(R.string.crossmix_length)),
                        icon = painterResource(R.drawable.timer),
                        title = { Text(stringResource(R.string.crossmix_length)) },
                        description = { Text("${crossmixLength.label} (${crossmixLength.defaultSeconds.toInt()}s base)") },
                        onClick = { showCrossmixLengthDialog = true }
                    ))
                    add(Material3SettingsItem(
    isHighlighted = (highlightKey == stringResource(R.string.crossmix_stunts)),
                        icon = painterResource(R.drawable.sparks),
                        title = { Text(stringResource(R.string.crossmix_stunts)) },
                        description = { Text(stringResource(R.string.crossmix_stunts_desc)) },
                        trailingContent = {
                            Switch(
                                checked = crossmixStunts,
                                onCheckedChange = onCrossmixStuntsChange,
                                thumbContent = {
                                    Icon(
                                        painter = painterResource(
                                            id = if (crossmixStunts) R.drawable.check else R.drawable.close
                                        ),
                                        contentDescription = null,
                                        modifier = Modifier.size(SwitchDefaults.IconSize)
                                    )
                                }
                            )
                        },
                        onClick = { onCrossmixStuntsChange(!crossmixStunts) }
                    ))
                    if (automixCrossfade) {
                        add(Material3SettingsItem(
                            isHighlighted = highlightKey == stringResource(R.string.automix_debug),
                            icon = painterResource(R.drawable.bug_report),
                            title = { Text(stringResource(R.string.automix_debug)) },
                            description = { Text(stringResource(R.string.automix_debug_desc)) },
                            trailingContent = {
                                Switch(
                                    checked = automixDebugOverlay,
                                    onCheckedChange = onAutomixDebugOverlayChange,
                                    thumbContent = {
                                        Icon(
                                            painter = painterResource(
                                                id = if (automixDebugOverlay) R.drawable.check else R.drawable.close
                                            ),
                                            contentDescription = null,
                                            modifier = Modifier.size(SwitchDefaults.IconSize)
                                        )
                                    }
                                )
                            },
                            onClick = { onAutomixDebugOverlayChange(!automixDebugOverlay) }
                        ))
                    }
                }
                // Shown (disabled) even with crossfade off so its settings-search result has a
                // row to land on.
                add(Material3SettingsItem(
                    isHighlighted = (highlightKey == stringResource(R.string.crossfade_manual_skip)),
                    icon = painterResource(R.drawable.skip_next),
                    title = { Text(stringResource(R.string.crossfade_manual_skip)) },
                    description = {
                        Text(
                            stringResource(
                                if (crossfadeEnabled) R.string.crossfade_manual_skip_desc
                                else R.string.crossfade_manual_skip_requires_crossfade
                            )
                        )
                    },
                    trailingContent = {
                        Switch(
                            checked = crossfadeEnabled && crossfadeManualSkip,
                            onCheckedChange = onCrossfadeManualSkipChange,
                            enabled = crossfadeEnabled,
                            thumbContent = {
                                Icon(
                                    painter = painterResource(
                                        id = if (crossfadeEnabled && crossfadeManualSkip) {
                                            R.drawable.check
                                        } else {
                                            R.drawable.close
                                        }
                                    ),
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize)
                                )
                            }
                        )
                    },
                    onClick = {
                        if (crossfadeEnabled) onCrossfadeManualSkipChange(!crossfadeManualSkip)
                    }
                ))
                add(Material3SettingsItem(
                    isHighlighted = (highlightKey == stringResource(R.string.show_best_part)),
                    icon = painterResource(R.drawable.music_note),
                    title = { Text(stringResource(R.string.show_best_part)) },
                    description = { Text(stringResource(R.string.show_best_part_subtitle)) },
                    trailingContent = {
                        Switch(
                            checked = showBestPart,
                            onCheckedChange = onShowBestPartChange,
                            thumbContent = {
                                Icon(
                                    painter = painterResource(
                                        id = if (showBestPart) R.drawable.check else R.drawable.close
                                    ),
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize)
                                )
                            }
                        )
                    },
                    onClick = { onShowBestPartChange(!showBestPart) }
                ))
                add(Material3SettingsItem(
    isHighlighted = (highlightKey == stringResource(R.string.history_duration)),
                    icon = painterResource(R.drawable.history),
                    title = { Text(stringResource(R.string.history_duration)) },
                    description = {
                        Slider(
                            value = historyDuration,
                            onValueChange = { onHistoryDurationChange(it.roundToInt().toFloat()) },
                            valueRange = 1f..100f,
                            steps = 9
                        )
                    },
                    trailingContent = {
                        Text(text = historyDuration.roundToInt().toString())
                    }
                ))
                add(Material3SettingsItem(
    isHighlighted = (highlightKey == stringResource(R.string.skip_silence)),
                    icon = painterResource(R.drawable.fast_forward),
                    title = { Text(stringResource(R.string.skip_silence)) },
                    description = { Text(stringResource(R.string.skip_silence_desc)) },
                    trailingContent = {
                        Switch(
                            checked = skipSilence,
                            onCheckedChange = onSkipSilenceChange,
                            thumbContent = {
                                Icon(
                                    painter = painterResource(
                                        id = if (skipSilence) R.drawable.check else R.drawable.close
                                    ),
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize)
                                )
                            }
                        )
                    },
                    onClick = { onSkipSilenceChange(!skipSilence) }
                ))
                add(Material3SettingsItem(
    isHighlighted = (highlightKey == stringResource(R.string.skip_silence_instant)),
                    icon = painterResource(R.drawable.skip_next),
                    title = { Text(stringResource(R.string.skip_silence_instant)) },
                    description = { Text(stringResource(R.string.skip_silence_instant_desc)) },
                    trailingContent = {
                        Switch(
                            checked = skipSilenceInstant,
                            onCheckedChange = { onSkipSilenceInstantChange(it) },
                            enabled = skipSilence,
                            thumbContent = {
                                Icon(
                                    painter = painterResource(
                                        id = if (skipSilenceInstant) R.drawable.check else R.drawable.close
                                    ),
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize)
                                )
                            }
                        )
                    },
                    onClick = { if (skipSilence) onSkipSilenceInstantChange(!skipSilenceInstant) }
                ))
                add(Material3SettingsItem(
    isHighlighted = (highlightKey == stringResource(R.string.audio_normalization)),
                    icon = painterResource(R.drawable.volume_up),
                    title = { Text(stringResource(R.string.audio_normalization)) },
                    description = { Text(stringResource(R.string.audio_normalization_desc)) },
                    trailingContent = {
                        Switch(
                            checked = audioNormalization,
                            onCheckedChange = onAudioNormalizationChange,
                            thumbContent = {
                                Icon(
                                    painter = painterResource(
                                        id = if (audioNormalization) R.drawable.check else R.drawable.close
                                    ),
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize)
                                )
                            }
                        )
                    },
                    onClick = { onAudioNormalizationChange(!audioNormalization) }
                ))
                add(Material3SettingsItem(
    isHighlighted = (highlightKey == stringResource(R.string.audio_loudness_preset)),
                    icon = painterResource(R.drawable.volume_up),
                    title = { Text(stringResource(R.string.audio_loudness_preset)) },
                    description = {
                        Text(
                            when (audioLoudnessPreset) {
                                AudioLoudnessPreset.QUIET -> stringResource(R.string.loudness_preset_quiet)
                                AudioLoudnessPreset.NORMAL -> stringResource(R.string.loudness_preset_normal)
                                AudioLoudnessPreset.LOUD -> stringResource(R.string.loudness_preset_loud)
                                AudioLoudnessPreset.AGGRESSIVE -> stringResource(R.string.loudness_preset_aggressive)
                            }
                        )
                    },
                    onClick = { showLoudnessPresetDialog = true }
                ))
                add(Material3SettingsItem(
    isHighlighted = (highlightKey == stringResource(R.string.audio_offload)),
                    icon = painterResource(R.drawable.graphic_eq),
                    title = { Text(stringResource(R.string.audio_offload)) },
                    description = {
                        Text(
                            if (crossfadeEnabled) stringResource(R.string.audio_offload_disabled_by_crossfade)
                            else stringResource(R.string.audio_offload_description)
                        )
                    },
                    trailingContent = {
                        Switch(
                            checked = if (crossfadeEnabled) false else audioOffload,
                            onCheckedChange = onAudioOffloadChange,
                            enabled = !crossfadeEnabled,
                            thumbContent = {
                                Icon(
                                    painter = painterResource(
                                        id = if (!crossfadeEnabled && audioOffload) R.drawable.check else R.drawable.close
                                    ),
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize)
                                )
                            }
                        )
                    },
                    onClick = { if (!crossfadeEnabled) onAudioOffloadChange(!audioOffload) }
                ))
                

                add(Material3SettingsItem(
    isHighlighted = (highlightKey == "Preload Next Song"),
                    icon = painterResource(R.drawable.skip_next),
                    title = { Text("Preload Next Song") },
                    description = { Text("Cache the next song for gapless playback") },
                    trailingContent = {
                        Switch(
                            checked = preloadNextSongEnabled,
                            onCheckedChange = onPreloadNextSongEnabledChange,
                            thumbContent = {
                                Icon(
                                    painter = painterResource(
                                        id = if (preloadNextSongEnabled) R.drawable.check else R.drawable.close
                                    ),
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize)
                                )
                            }
                        )
                    },
                    onClick = { onPreloadNextSongEnabledChange(!preloadNextSongEnabled) }
                ))

                if (preloadNextSongEnabled) {
                    add(Material3SettingsItem(
    isHighlighted = (highlightKey == "Preload Limit"),
                        icon = painterResource(R.drawable.library_music),
                        title = { Text("Preload Limit") },
                        description = {
                            Slider(
                                value = preloadNextSongLimit.toFloat(),
                                onValueChange = { onPreloadNextSongLimitChange(it.roundToInt()) },
                                valueRange = 1f..10f,
                                steps = 9
                            )
                        },
                        trailingContent = {
                            Text(text = preloadNextSongLimit.toString())
                        }
                    ))
                    
                    add(Material3SettingsItem(
    isHighlighted = (highlightKey == "Preload Lyrics"),
                        icon = painterResource(R.drawable.queue_music),
                        title = { Text("Preload Lyrics") },
                        description = { Text("Also cache lyrics for the preloaded songs") },
                        trailingContent = {
                            Switch(
                                checked = preloadLyricsEnabled,
                                onCheckedChange = onPreloadLyricsEnabledChange,
                                thumbContent = {
                                    Icon(
                                        painter = painterResource(
                                            id = if (preloadLyricsEnabled) R.drawable.check else R.drawable.close
                                        ),
                                        contentDescription = null,
                                        modifier = Modifier.size(SwitchDefaults.IconSize)
                                    )
                                }
                            )
                        },
                        onClick = { onPreloadLyricsEnabledChange(!preloadLyricsEnabled) }
                    ))
                }
                
                if (BuildConfig.CAST_AVAILABLE) {
                    add(Material3SettingsItem(
    isHighlighted = (highlightKey == stringResource(R.string.google_cast)),
                        icon = painterResource(R.drawable.cast),
                        title = { Text(stringResource(R.string.google_cast)) },
                        description = { Text(stringResource(R.string.google_cast_description)) },
                        trailingContent = {
                            Switch(
                                checked = enableGoogleCast,
                                onCheckedChange = onEnableGoogleCastChange,
                                thumbContent = {
                                    Icon(
                                        painter = painterResource(
                                            id = if (enableGoogleCast) R.drawable.check else R.drawable.close
                                        ),
                                        contentDescription = null,
                                        modifier = Modifier.size(SwitchDefaults.IconSize)
                                    )
                                }
                            )
                        },
                        onClick = { onEnableGoogleCastChange(!enableGoogleCast) }
                    ))
                }
                add(Material3SettingsItem(
    isHighlighted = (highlightKey == stringResource(R.string.seek_seconds_addup)),
                    icon = painterResource(R.drawable.arrow_forward),
                    title = { Text(stringResource(R.string.seek_seconds_addup)) },
                    description = { Text(stringResource(R.string.seek_seconds_addup_description)) },
                    trailingContent = {
                        Switch(
                            checked = seekExtraSeconds,
                            onCheckedChange = onSeekExtraSeconds,
                            thumbContent = {
                                Icon(
                                    painter = painterResource(
                                        id = if (seekExtraSeconds) R.drawable.check else R.drawable.close
                                    ),
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize)
                                )
                            }
                        )
                    },
                    onClick = { onSeekExtraSeconds(!seekExtraSeconds) }
                ))
                add(Material3SettingsItem(
    isHighlighted = (highlightKey == stringResource(R.string.echo_equalizer)),
                    icon = painterResource(R.drawable.epsilon_equalizer),
                    title = { Text(stringResource(R.string.echo_equalizer)) },
                    description = { Text(stringResource(R.string.echo_equalizer_desc)) },
                    onClick = { navController.navigate("settings/equalizer") }
                ))
            }
        )

        

        Spacer(modifier = Modifier.height(16.dp))

        Material3SettingsGroup(scrollState = scrollState, 
            title = stringResource(R.string.queue),
            items = listOf(
                Material3SettingsItem(
    isHighlighted = (highlightKey == stringResource(R.string.persistent_queue)),
                    icon = painterResource(R.drawable.queue_music),
                    title = { Text(stringResource(R.string.persistent_queue)) },
                    description = { Text(stringResource(R.string.persistent_queue_desc)) },
                    trailingContent = {
                        Switch(
                            checked = persistentQueue,
                            onCheckedChange = onPersistentQueueChange,
                            thumbContent = {
                                Icon(
                                    painter = painterResource(
                                        id = if (persistentQueue) R.drawable.check else R.drawable.close
                                    ),
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize)
                                )
                            }
                        )
                    },
                    onClick = { onPersistentQueueChange(!persistentQueue) }
                ),
                Material3SettingsItem(
    isHighlighted = (highlightKey == stringResource(R.string.auto_load_more)),
                    icon = painterResource(R.drawable.playlist_add),
                    title = { Text(stringResource(R.string.auto_load_more)) },
                    description = { Text(stringResource(R.string.auto_load_more_desc)) },
                    trailingContent = {
                        Switch(
                            checked = autoLoadMore,
                            onCheckedChange = onAutoLoadMoreChange,
                            thumbContent = {
                                Icon(
                                    painter = painterResource(
                                        id = if (autoLoadMore) R.drawable.check else R.drawable.close
                                    ),
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize)
                                )
                            }
                        )
                    },
                    onClick = { onAutoLoadMoreChange(!autoLoadMore) }
                ),
                Material3SettingsItem(
    isHighlighted = (highlightKey == stringResource(R.string.disable_load_more_when_repeat_all)),
                    icon = painterResource(R.drawable.repeat),
                    title = { Text(stringResource(R.string.disable_load_more_when_repeat_all)) },
                    description = { Text(stringResource(R.string.disable_load_more_when_repeat_all_desc)) },
                    trailingContent = {
                        Switch(
                            checked = disableLoadMoreWhenRepeatAll,
                            onCheckedChange = onDisableLoadMoreWhenRepeatAllChange,
                            thumbContent = {
                                Icon(
                                    painter = painterResource(
                                        id = if (disableLoadMoreWhenRepeatAll) R.drawable.check else R.drawable.close
                                    ),
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize)
                                )
                            }
                        )
                    },
                    onClick = { onDisableLoadMoreWhenRepeatAllChange(!disableLoadMoreWhenRepeatAll) }
                ),
                Material3SettingsItem(
    isHighlighted = (highlightKey == stringResource(R.string.auto_download_on_like)),
                    icon = painterResource(R.drawable.download),
                    title = { Text(stringResource(R.string.auto_download_on_like)) },
                    description = { Text(stringResource(R.string.auto_download_on_like_desc)) },
                    trailingContent = {
                        Switch(
                            checked = autoDownloadOnLike,
                            onCheckedChange = onAutoDownloadOnLikeChange,
                            thumbContent = {
                                Icon(
                                    painter = painterResource(
                                        id = if (autoDownloadOnLike) R.drawable.check else R.drawable.close
                                    ),
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize)
                                )
                            }
                        )
                    },
                    onClick = { onAutoDownloadOnLikeChange(!autoDownloadOnLike) }
                ),
                Material3SettingsItem(
                    isHighlighted = (highlightKey == "Download with metadata"),
                    icon = painterResource(R.drawable.download),
                    title = { Text("Download with metadata") },
                    description = { Text("Also downloads lyrics when downloading a song") },
                    trailingContent = {
                        Switch(
                            checked = downloadWithMetadata,
                            onCheckedChange = onDownloadWithMetadataChange,
                            thumbContent = {
                                Icon(
                                    painter = painterResource(
                                        id = if (downloadWithMetadata) R.drawable.check else R.drawable.close
                                    ),
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize)
                                )
                            }
                        )
                    },
                    onClick = { onDownloadWithMetadataChange(!downloadWithMetadata) }
                ),
                Material3SettingsItem(
    isHighlighted = (highlightKey == stringResource(R.string.enable_similar_content)),
                    icon = painterResource(R.drawable.similar),
                    title = { Text(stringResource(R.string.enable_similar_content)) },
                    description = { Text(stringResource(R.string.similar_content_desc)) },
                    trailingContent = {
                        Switch(
                            checked = similarContentEnabled,
                            onCheckedChange = similarContentEnabledChange,
                            thumbContent = {
                                Icon(
                                    painter = painterResource(
                                        id = if (similarContentEnabled) R.drawable.check else R.drawable.close
                                    ),
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize)
                                )
                            }
                        )
                    },
                    onClick = { similarContentEnabledChange(!similarContentEnabled) }
                ),
                Material3SettingsItem(
    isHighlighted = (highlightKey == stringResource(R.string.persistent_shuffle_title)),
                    icon = painterResource(R.drawable.shuffle),
                    title = { Text(stringResource(R.string.persistent_shuffle_title)) },
                    description = { Text(stringResource(R.string.persistent_shuffle_desc)) },
                    trailingContent = {
                        Switch(
                            checked = persistentShuffleAcrossQueues,
                            onCheckedChange = onPersistentShuffleAcrossQueuesChange,
                            thumbContent = {
                                Icon(
                                    painter = painterResource(
                                        id = if (persistentShuffleAcrossQueues) R.drawable.check else R.drawable.close
                                    ),
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize)
                                )
                            }
                        )
                    },
                    onClick = { onPersistentShuffleAcrossQueuesChange(!persistentShuffleAcrossQueues) }
                ),
                Material3SettingsItem(
    isHighlighted = (highlightKey == stringResource(R.string.remember_shuffle_and_repeat)),
                    icon = painterResource(R.drawable.shuffle),
                    title = { Text(stringResource(R.string.remember_shuffle_and_repeat)) },
                    description = { Text(stringResource(R.string.remember_shuffle_and_repeat_desc)) },
                    trailingContent = {
                        Switch(
                            checked = rememberShuffleAndRepeat,
                            onCheckedChange = onRememberShuffleAndRepeatChange,
                            thumbContent = {
                                Icon(
                                    painter = painterResource(
                                        id = if (rememberShuffleAndRepeat) R.drawable.check else R.drawable.close
                                    ),
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize)
                                )
                            }
                        )
                    },
                    onClick = { onRememberShuffleAndRepeatChange(!rememberShuffleAndRepeat) }
                ),
                Material3SettingsItem(
    isHighlighted = (highlightKey == stringResource(R.string.shuffle_playlist_first)),
                    icon = painterResource(R.drawable.shuffle),
                    title = { Text(stringResource(R.string.shuffle_playlist_first)) },
                    description = { Text(stringResource(R.string.shuffle_playlist_first_desc)) },
                    trailingContent = {
                        Switch(
                            checked = shufflePlaylistFirst,
                            onCheckedChange = onShufflePlaylistFirstChange,
                            thumbContent = {
                                Icon(
                                    painter = painterResource(
                                        id = if (shufflePlaylistFirst) R.drawable.check else R.drawable.close
                                    ),
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize)
                                )
                            }
                        )
                    },
                    onClick = { onShufflePlaylistFirstChange(!shufflePlaylistFirst) }
                ),
                Material3SettingsItem(
    isHighlighted = (highlightKey == stringResource(R.string.prevent_duplicate_tracks_in_queue)),
                    icon = painterResource(R.drawable.queue_music),
                    title = { Text(stringResource(R.string.prevent_duplicate_tracks_in_queue)) },
                    description = { Text(stringResource(R.string.prevent_duplicate_tracks_in_queue_desc)) },
                    trailingContent = {
                        Switch(
                            checked = preventDuplicateTracksInQueue,
                            onCheckedChange = onPreventDuplicateTracksInQueueChange,
                            thumbContent = {
                                Icon(
                                    painter = painterResource(
                                        id = if (preventDuplicateTracksInQueue) R.drawable.check else R.drawable.close
                                    ),
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize)
                                )
                            }
                        )
                    },
                    onClick = { onPreventDuplicateTracksInQueueChange(!preventDuplicateTracksInQueue) }
                ),
                Material3SettingsItem(
    isHighlighted = (highlightKey == stringResource(R.string.auto_skip_next_on_error)),
                    icon = painterResource(R.drawable.skip_next),
                    title = { Text(stringResource(R.string.auto_skip_next_on_error)) },
                    description = { Text(stringResource(R.string.auto_skip_next_on_error_desc)) },
                    trailingContent = {
                        Switch(
                            checked = autoSkipNextOnError,
                            onCheckedChange = onAutoSkipNextOnErrorChange,
                            thumbContent = {
                                Icon(
                                    painter = painterResource(
                                        id = if (autoSkipNextOnError) R.drawable.check else R.drawable.close
                                    ),
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize)
                                )
                            }
                        )
                    },
                    onClick = { onAutoSkipNextOnErrorChange(!autoSkipNextOnError) }
                )
            )
        )

        

        Spacer(modifier = Modifier.height(16.dp))

        Material3SettingsGroup(scrollState = scrollState, 
            title = stringResource(R.string.misc),
            items = listOf(
                Material3SettingsItem(
    isHighlighted = (highlightKey == stringResource(R.string.stop_music_on_task_clear)),
                    icon = painterResource(R.drawable.clear_all),
                    title = { Text(stringResource(R.string.stop_music_on_task_clear)) },
                    description = { Text(stringResource(R.string.stop_music_on_task_clear_desc)) },
                    trailingContent = {
                        Switch(
                            checked = stopMusicOnTaskClear,
                            onCheckedChange = onStopMusicOnTaskClearChange,
                            thumbContent = {
                                Icon(
                                    painter = painterResource(
                                        id = if (stopMusicOnTaskClear) R.drawable.check else R.drawable.close
                                    ),
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize)
                                )
                            }
                        )
                    },
                    onClick = { onStopMusicOnTaskClearChange(!stopMusicOnTaskClear) }
                ),
                Material3SettingsItem(
    isHighlighted = (highlightKey == stringResource(R.string.pause_music_when_media_is_muted)),
                    icon = painterResource(R.drawable.volume_off_pause),
                    title = { Text(stringResource(R.string.pause_music_when_media_is_muted)) },
                    description = { Text(stringResource(R.string.pause_music_when_media_is_muted_desc)) },
                    trailingContent = {
                        Switch(
                            checked = pauseOnMute,
                            onCheckedChange = onPauseOnMuteChange,
                            thumbContent = {
                                Icon(
                                    painter = painterResource(
                                        id = if (pauseOnMute) R.drawable.check else R.drawable.close
                                    ),
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize)
                                )
                            }
                        )
                    },
                    onClick = { onPauseOnMuteChange(!pauseOnMute) }
                ),
                Material3SettingsItem(
    isHighlighted = (highlightKey == stringResource(R.string.screen_off_volume_key_controls)),
                    icon = painterResource(R.drawable.volume_up),
                    title = { Text(stringResource(R.string.screen_off_volume_key_controls)) },
                    description = { Text(stringResource(R.string.screen_off_volume_key_controls_desc)) },
                    trailingContent = {
                        Switch(
                            checked = screenOffVolumeKeyControls,
                            onCheckedChange = onScreenOffVolumeKeyControlsChange,
                            thumbContent = {
                                Icon(
                                    painter = painterResource(
                                        id = if (screenOffVolumeKeyControls) R.drawable.check else R.drawable.close
                                    ),
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize)
                                )
                            }
                        )
                    },
                    onClick = { onScreenOffVolumeKeyControlsChange(!screenOffVolumeKeyControls) }
                ),
                Material3SettingsItem(
    isHighlighted = (highlightKey == stringResource(R.string.resume_on_bluetooth_connect)),
                    icon = painterResource(R.drawable.bluetooth),
                    title = { Text(stringResource(R.string.resume_on_bluetooth_connect)) },
                    description = { Text(stringResource(R.string.resume_on_bluetooth_connect_desc)) },
                    trailingContent = {
                        Switch(
                            checked = resumeOnBluetoothConnect,
                            onCheckedChange = onResumeOnBluetoothConnectChange,
                            thumbContent = {
                                Icon(
                                    painter = painterResource(
                                        id = if (resumeOnBluetoothConnect) R.drawable.check else R.drawable.close
                                    ),
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize)
                                )
                            }
                        )
                    },
                    onClick = { onResumeOnBluetoothConnectChange(!resumeOnBluetoothConnect) }
                ),
                Material3SettingsItem(
    isHighlighted = (highlightKey == stringResource(R.string.autoplay_on_automotive_connect)),
                    icon = painterResource(R.drawable.auto_play),
                    title = { Text(stringResource(R.string.autoplay_on_automotive_connect)) },
                    description = { Text(stringResource(R.string.autoplay_on_automotive_connect_desc)) },
                    trailingContent = {
                        Switch(
                            checked = autoplayOnAutomotiveConnect,
                            onCheckedChange = onAutoplayOnAutomotiveConnectChange,
                            thumbContent = {
                                Icon(
                                    painter = painterResource(
                                        id = if (autoplayOnAutomotiveConnect) R.drawable.check else R.drawable.close
                                    ),
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize)
                                )
                            }
                        )
                    },
                    onClick = { onAutoplayOnAutomotiveConnectChange(!autoplayOnAutomotiveConnect) }
                ),
                Material3SettingsItem(
    isHighlighted = (highlightKey == stringResource(R.string.keep_screen_on_when_player_is_expanded)),
                    icon = painterResource(R.drawable.screenshot),
                    title = { Text(stringResource(R.string.keep_screen_on_when_player_is_expanded)) },
                    description = { Text(stringResource(R.string.keep_screen_on_when_player_is_expanded_desc)) },
                    trailingContent = {
                        Switch(
                            checked = keepScreenOn,
                            onCheckedChange = onKeepScreenOnChange,
                            thumbContent = {
                                Icon(
                                    painter = painterResource(
                                        id = if (keepScreenOn) R.drawable.check else R.drawable.close
                                    ),
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize)
                                )
                            }
                        )
                    },
                    onClick = { onKeepScreenOnChange(!keepScreenOn) }
                ),
                Material3SettingsItem(
    isHighlighted = (highlightKey == stringResource(R.string.export_desc)),
                    icon = painterResource(R.drawable.file_export),
                    title = { Text(stringResource(R.string.export_desc)) },
                    description = { Text("Show 'Export as MP3' in menus") },
                    trailingContent = {
                        Switch(
                            checked = enableExportAsMp3,
                            onCheckedChange = onEnableExportAsMp3Change,
                            thumbContent = {
                                Icon(
                                    painter = painterResource(
                                        id = if (enableExportAsMp3) R.drawable.check else R.drawable.close
                                    ),
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize)
                                )
                            }
                        )
                    },
                    onClick = { onEnableExportAsMp3Change(!enableExportAsMp3) }
                ),
            )
        )
        Spacer(modifier = Modifier.height(16.dp))
    
        Spacer(Modifier.windowInsetsPadding(LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Bottom)))
    }

    TopAppBar(
        title = { Text(stringResource(R.string.player_and_audio)) },
        navigationIcon = {
            IconButton(
                onClick = navController::navigateUp,
                onLongClick = navController::backToMain
            ) {
                Icon(
                    painterResource(R.drawable.arrow_back),
                    contentDescription = null
                )
            }
        }
    )
}
