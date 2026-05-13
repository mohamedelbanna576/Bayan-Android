package com.bayan.app.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bayan.app.ui.theme.Accent
import com.bayan.app.ui.theme.MutedFg
import com.bayan.app.ui.theme.Primary
import com.bayan.app.ui.theme.PrimaryForeground
import com.bayan.app.ui.theme.TajawalFamily

/**
 * A slim mini-player bar shown globally above the bottom navigation whenever
 * anything (radio station or Quran ayah) is currently being played through
 * [com.bayan.app.service.RadioService]. Reusable across all screens.
 */
@Composable
fun PersistentMiniPlayer(
    modifier: Modifier = Modifier,
    viewModel: PlaybackViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val station = state.station ?: return

    Row(
        modifier
            .fillMaxWidth()
            .background(Primary)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(Accent))
        Column(Modifier.weight(1f)) {
            Text("يتم التشغيل", fontFamily = TajawalFamily, fontSize = 10.sp, color = Accent)
            Text(
                station.name,
                fontFamily = TajawalFamily,
                fontWeight = FontWeight.Bold,
                fontSize   = 13.sp,
                color      = PrimaryForeground,
                maxLines   = 1,
            )
        }
        if (state.isLoading) {
            CircularProgressIndicator(Modifier.size(22.dp), color = Accent, strokeWidth = 2.dp)
        } else {
            IconButton(onClick = viewModel::pauseOrResume, modifier = Modifier.size(36.dp)) {
                Icon(
                    if (state.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = if (state.isPlaying) "إيقاف مؤقت" else "تشغيل",
                    tint     = Accent,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
        IconButton(onClick = viewModel::stop, modifier = Modifier.size(36.dp)) {
            Icon(
                Icons.Default.StopCircle,
                contentDescription = "إيقاف",
                tint     = MutedFg.copy(alpha = 0.7f),
                modifier = Modifier.size(22.dp),
            )
        }
    }
}
