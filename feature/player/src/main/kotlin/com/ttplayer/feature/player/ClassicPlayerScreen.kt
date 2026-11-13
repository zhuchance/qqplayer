package com.ttplayer.feature.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Composable
fun ClassicPlayerScreen(viewModel: PlayerViewModel) {
    val isPlaying by viewModel.isPlaying.collectAsState()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.DarkGray),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text = \"TTPlayer Classic UI\", color = Color.White)
            Spacer(modifier = Modifier.height(16.dp))
            
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { viewModel.prev() }) { Text(\"Prev\") }
                Button(onClick = { 
                    if (isPlaying) viewModel.pause() else viewModel.play() 
                }) { 
                    Text(if (isPlaying) \"Pause\" else \"Play\") 
                }
                Button(onClick = { viewModel.next() }) { Text(\"Next\") }
            }
        }
    }
}
