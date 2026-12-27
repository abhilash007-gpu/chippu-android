package app.chippu.timer.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog

@Composable
fun BuddyPickerDialog(
    selectedAvatarId: String,
    logLabel: String,
    onSelectAvatar: (String) -> Unit,
    onPickFolder: () -> Unit,
    onPickFile: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(ChippuColors.White)
                .border(3.dp, ChippuColors.Navy)
                .padding(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "BUDDY",
                    color = ChippuColors.Navy,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
                PixelButton(label = "×", fill = ChippuColors.Flesh, onClick = onDismiss)
            }

            Spacer(Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(ChippuColors.Navy)
            )
            Spacer(Modifier.height(10.dp))

            LazyVerticalGrid(
                columns = GridCells.Fixed(5),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(228.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(BuddyCatalog.all, key = { it.id }) { buddy ->
                    val selected = buddy.id == selectedAvatarId
                    Box(
                        modifier = Modifier
                            .aspectRatio(1f)
                            .background(if (selected) ChippuColors.Flesh else ChippuColors.White)
                            .border(2.dp, ChippuColors.Navy)
                            .clickable { onSelectAvatar(buddy.id) }
                            .padding(4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (buddy.drawableRes == null) {
                            PixelAvocado(modifier = Modifier.size(34.dp))
                        } else {
                            Image(
                                bitmap = ImageBitmap.imageResource(buddy.drawableRes),
                                contentDescription = buddy.label,
                                filterQuality = FilterQuality.None,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(ChippuColors.Navy)
            )
            Spacer(Modifier.height(8.dp))

            Text(
                text = "LOG: $logLabel",
                color = ChippuColors.Navy,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PixelButton(
                    label = "VAULT / FOLDER",
                    fill = ChippuColors.Flesh,
                    onClick = onPickFolder,
                    modifier = Modifier.weight(1f)
                )
                PixelButton(
                    label = "MD FILE",
                    fill = ChippuColors.White,
                    onClick = onPickFile,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
