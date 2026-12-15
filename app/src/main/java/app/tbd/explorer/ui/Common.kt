package app.tbd.explorer.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import app.tbd.explorer.TbdImages
import coil.compose.AsyncImage
import coil.request.ImageRequest

/** A poster with a neutral box underneath, so the layout stays stable while loading. */
@Composable
fun PosterImage(
    url: String,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
) {
    Box(modifier.background(MaterialTheme.colorScheme.surfaceVariant)) {
        if (url.isNotBlank()) {
            val context = LocalContext.current
            AsyncImage(
                model = ImageRequest.Builder(context).data(url).crossfade(true).build(),
                imageLoader = TbdImages.loader(context),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
fun Badge(
    text: String,
    container: Color,
    content: Color = MaterialTheme.colorScheme.onSurface,
) {
    Surface(color = container, shape = RoundedCornerShape(4.dp)) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            style = MaterialTheme.typography.labelSmall,
            color = content,
        )
    }
}

@Composable
fun NoticeBanner(error: String?, info: String?, onDismiss: () -> Unit) {
    if (error == null && info == null) return
    val isError = error != null
    Surface(
        color = if (isError) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = error ?: info.orEmpty(),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodySmall,
                color = if (isError) MaterialTheme.colorScheme.onErrorContainer
                else MaterialTheme.colorScheme.onSecondaryContainer,
            )
            TextButton(onClick = onDismiss) { Text("OK") }
        }
    }
}
