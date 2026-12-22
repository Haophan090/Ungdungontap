package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.chess.ChessScreen
import com.example.chess.ChessViewModel
import com.example.data.FriendshipRecord
import com.example.util.TapSoundManager

@Composable
fun GameHubScreen(
    chessViewModel: ChessViewModel,
    friends: List<FriendshipRecord>,
    isGuest: Boolean,
    onOpenFriendsCenter: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Cờ Vua Online & AI",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Luyện tập tư duy cùng bạn bè hoặc đấu trí AI",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            FilledTonalButton(
                onClick = {
                    TapSoundManager.playCurrent()
                    onOpenFriendsCenter()
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("game_hub_friends_button")
            ) {
                Icon(Icons.Rounded.Group, contentDescription = "Bạn bè", modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Bạn bè (${friends.size})", maxLines = 1)
            }
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            ChessScreen(viewModel = chessViewModel)
        }
    }
}
