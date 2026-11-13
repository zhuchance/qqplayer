package com.ttplayer.feature.playlist

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ttplayer.core.database.SongEntity

@Composable
fun PlaylistScreen(
    songs: List<SongEntity>,
    onSongClick: (Int) -> Unit
) {
    LazyColumn(modifier = Modifier.fillMaxWidth()) {
        itemsIndexed(songs) { index, song ->
            Text(
                text = song.title + \" - \" + song.artist,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSongClick(index) }
                    .padding(16.dp)
            )
        }
    }
}
