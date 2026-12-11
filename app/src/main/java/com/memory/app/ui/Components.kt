package com.memory.app.ui

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.memory.app.art.ArtPainter
import com.memory.app.art.Photos
import com.memory.app.data.MemoryEntity
import com.memory.app.domain.Dates
import com.memory.app.domain.EventInfo
import com.memory.app.domain.KindStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Ảnh thật nếu có, không thì tranh minh hoạ của mốc hoặc kỷ niệm. */
@Composable
fun ArtImage(art: String, photoPath: String?, modifier: Modifier = Modifier) {
    val photo by produceState<Bitmap?>(null, photoPath) {
        value = photoPath?.let { withContext(Dispatchers.IO) { Photos.load(it, 1200) } }
    }
    val bmp = photo ?: remember(art) { ArtPainter.bitmap(art, 600, 400) }
    Image(bmp.asImageBitmap(), null, modifier, contentScale = ContentScale.Crop)
}

@Composable
fun KindTile(kind: KindStyle, size: Int = 44) {
    Box(
        Modifier.size(size.dp).clip(RoundedCornerShape((size * 0.32f).dp)).background(Color(kind.color)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(painterResource(kind.icon), null, tint = Color.White, modifier = Modifier.size((size / 2).dp))
    }
}

@Composable
fun LunarBadge() {
    Text(
        "Âm", color = DeepRose, fontSize = 10.sp, fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(start = 6.dp).clip(RoundedCornerShape(6.dp)).background(Color(0xFFFDE3E2)).padding(horizontal = 5.dp),
    )
}

@Composable
fun EventRow(x: EventInfo, onClick: () -> Unit) {
    Column {
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).tappable(onClick).padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            KindTile(x.kind)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(x.event.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                    if (x.event.lunar) LunarBadge()
                }
                val sub = listOfNotNull(
                    Dates.short(x.date), x.countText.ifEmpty { null }, if (x.event.lunar) Dates.lunarText(x.event) else null,
                ).joinToString(" · ")
                Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(if (x.days == 0) "Nay" else "${x.days}", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, fontFamily = Vietnam)
                Text(if (x.days == 0) "hôm nay" else "ngày", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}

@Composable
fun Polaroid(m: MemoryEntity, sub: String, tilt: Float = -2f, modifier: Modifier = Modifier) {
    Column(
        modifier.rotate(tilt).shadow(10.dp, RoundedCornerShape(4.dp)).background(Color.White, RoundedCornerShape(4.dp))
            .padding(start = 10.dp, end = 10.dp, top = 10.dp),
    ) {
        ArtImage(m.art, m.photoPath, Modifier.fillMaxWidth().aspectRatio(4f / 3f))
        Text(m.title, fontFamily = Hand, fontSize = 22.sp, color = Color(0xFF2A1B1F), modifier = Modifier.padding(top = 8.dp), maxLines = 2)
        Text(sub, fontSize = 12.sp, color = Color(0xFF8B7378), fontFamily = Vietnam, modifier = Modifier.padding(bottom = 12.dp))
    }
}

@Composable
fun SectionLabel(s: String) = Text(
    s, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant,
    modifier = Modifier.padding(top = 18.dp, bottom = 4.dp),
)

@Composable
fun ScreenHeader(title: String, sub: String) {
    Column(Modifier.padding(top = 8.dp, bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, style = MaterialTheme.typography.headlineLarge)
        Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
