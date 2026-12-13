@file:OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalFoundationApi::class)

package com.sosauce.chocola.feature.lyrics.presentation

import android.app.SearchManager
import android.content.ClipData
import android.content.Intent
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ripple
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sosauce.chocola.R
import com.sosauce.chocola.core.domain.player.MusicState
import com.sosauce.chocola.core.domain.player.PlayerActions
import com.sosauce.chocola.core.presentation.navigation.Screen
import com.sosauce.chocola.core.presentation.preferences.rememberLyricsAlignment
import com.sosauce.chocola.core.presentation.preferences.rememberLyricsFontSize
import com.sosauce.chocola.core.presentation.util.toLyricsAlignment
import com.sosauce.nekobites.animations.bouncySpec
import com.sosauce.nekobites.components.NoXFound
import com.sosauce.nekobites.helpers.rememberInteractionSource
import com.sosauce.nekobites.components.Spacer
import kotlinx.coroutines.launch

@Composable
fun LyricsList(
    modifier: Modifier = Modifier,
    musicState: MusicState,
    position: () -> Long,
    onHandlePlayerActions: (PlayerActions) -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    textShadow: Boolean = false,
    emptyLyrics: @Composable () -> Unit
) {
    val clipboardManager = LocalClipboard.current
    val activity = LocalActivity.current
    val scope = rememberCoroutineScope()
    val lyricsAlignment by rememberLyricsAlignment()
    val lyricsFontSize by rememberLyricsFontSize()
    val lyrics = musicState.lyrics
    val isSynced = remember(lyrics) { lyrics.any { it.timestamp > 0 } }
    val currentLyricIndex by remember(lyrics) {
        derivedStateOf {
            lyrics.indexOfLast { position() >= it.timestamp }
        }
    }
    val lazyListState = rememberLazyListState(
        initialFirstVisibleItemIndex = if (isSynced && currentLyricIndex != -1) currentLyricIndex else 0
    )
    val textAlign = lyricsAlignment.toLyricsAlignment()
    val transformOrigin = when (textAlign) {
        TextAlign.Center -> TransformOrigin.Center
        TextAlign.End -> TransformOrigin(1f, 0.5f)
        else -> TransformOrigin(0f, 0.5f)
    }

    LaunchedEffect(currentLyricIndex, isSynced) {
        if (isSynced && currentLyricIndex != -1) {
            lazyListState.animateScrollToItem(currentLyricIndex)
        }
    }

    DisposableEffect(Unit) {
        val window = activity?.window

        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
        state = lazyListState,
        contentPadding = contentPadding
    ) {
        if (lyrics.isEmpty()) {
            item { emptyLyrics() }
        } else {
            itemsIndexed(
                items = lyrics,
                key = { _, lyric -> lyric.id }
            ) { index, lyric ->

                val isCurrentLyric = !isSynced || index == currentLyricIndex
                val isPastLyric = isSynced && index < currentLyricIndex
                val interactionSource = rememberInteractionSource()
                val isPressed by interactionSource.collectIsPressedAsState()

                val color by animateColorAsState(
                    if (isCurrentLyric) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                )
                val alpha by animateFloatAsState(
                    when {
                        isCurrentLyric -> 1f
                        isPastLyric -> 0.25f
                        else -> 0.5f
                    }
                )
                val scale by animateFloatAsState(
                    targetValue = when {
                        isPressed -> 0.95f
                        isCurrentLyric -> 1f
                        else -> 0.85f
                    },
                    animationSpec = bouncySpec()
                )

                Text(
                    text = lyric.lineLyrics,
                    style = MaterialTheme.typography.displaySmallEmphasized.copy(
                        color = color,
                        fontSize = lyricsFontSize.sp,
                        lineHeight = (lyricsFontSize * 1.2f).sp,
                        textAlign = textAlign,
                        shadow = if (textShadow) Shadow(
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            offset = Offset(10f, 5f),
                            blurRadius = 10f
                        ) else null
                    ),
                    modifier = Modifier
                        .animateItem()
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                        .graphicsLayer {
                            this.alpha = alpha
                            scaleX = scale
                            scaleY = scale
                            this.transformOrigin = transformOrigin
                        }
                        .clip(RoundedCornerShape(24.dp))
                        .combinedClickable(
                            interactionSource = interactionSource,
                            indication = ripple(),
                            onClick = {
                                onHandlePlayerActions(
                                    PlayerActions.SeekToSlider(
                                        lyric.timestamp.toLong()
                                    )
                                )
                            },
                            onLongClick = {
                                scope.launch {
                                    clipboardManager.setClipEntry(
                                        ClipEntry(
                                            ClipData.newPlainText(
                                                "Lyrics",
                                                lyric.lineLyrics
                                            )
                                        )
                                    )
                                }
                            }
                        )
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                )
            }
        }
    }
}

@Composable
fun DefaultEmptyLyricsScreen(
    modifier: Modifier = Modifier,
    musicState: MusicState,
    onNavigate: (Screen) -> Unit,
    onHandlePlayerActions: (PlayerActions) -> Unit
) {
    val context = LocalContext.current
    val resources = LocalResources.current

    val lyricFilePicker =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->

            if (uri == null) return@rememberLauncherForActivityResult

            if (!uri.toString().endsWith(".lrc")) {
                Toast.makeText(
                    context,
                    resources.getString(R.string.not_a_lyric_file),
                    Toast.LENGTH_LONG
                ).show()
            } else {
                onHandlePlayerActions(PlayerActions.LoadLyrics(uri))
            }
        }


    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        NoXFound(
            headlineText = R.string.no_lyrics_note,
            bodyText = R.string.no_lyrics_desc,
            icon = R.drawable.lyrics_filled
        )
        Spacer(10.dp)
        Row(
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            FilledIconButton(
                onClick = {
                    val query =
                        "${musicState.track.title} ${musicState.track.artist} lyrics"
                    val intent = Intent(Intent.ACTION_WEB_SEARCH).apply {
                        putExtra(SearchManager.QUERY, query)
                    }
                    context.startActivity(intent)
                },
                shapes = IconButtonDefaults.shapes(),
                modifier = Modifier.size(IconButtonDefaults.mediumContainerSize(IconButtonDefaults.IconButtonWidthOption.Wide))
            ) {
                Icon(
                    painter = painterResource(R.drawable.search),
                    contentDescription = null
                )
            }
            FilledIconButton(
                onClick = {
                    onNavigate(
                        Screen.MetadataEditor(
                            trackPath = musicState.track.path,
                            trackUri = musicState.track.uri.toString()
                        )
                    )
                },
                shapes = IconButtonDefaults.shapes(),
                modifier = Modifier.size(IconButtonDefaults.mediumContainerSize(IconButtonDefaults.IconButtonWidthOption.Wide))
            ) {
                Icon(
                    painter = painterResource(R.drawable.edit_filled),
                    contentDescription = null
                )
            }
            FilledIconButton(
                onClick = { lyricFilePicker.launch(arrayOf("*/*")) },
                shapes = IconButtonDefaults.shapes(),
                modifier = Modifier.size(IconButtonDefaults.mediumContainerSize(IconButtonDefaults.IconButtonWidthOption.Wide))
            ) {
                Icon(
                    painter = painterResource(R.drawable.resource_import),
                    contentDescription = null
                )
            }
        }
    }
}