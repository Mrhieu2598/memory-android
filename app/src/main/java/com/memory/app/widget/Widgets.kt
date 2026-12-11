package com.memory.app.widget

import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.provideContent
import androidx.glance.layout.Box
import androidx.glance.layout.ContentScale
import androidx.glance.layout.fillMaxSize
import com.memory.app.MainActivity

val EventKey = ActionParameters.Key<Long>(MainActivity.EXTRA_EVENT)

/** Mỗi widget là một ảnh do WidgetRenderer vẽ đúng kích thước thật của ô widget. */
abstract class RenderedWidget(private val type: WType) : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snap = Snapshot.load(context)
        provideContent {
            val size = LocalSize.current
            val r = WidgetRenderer.render(LocalContext.current, type, snap, size.width.value, size.height.value)
            Box(
                GlanceModifier.fillMaxSize().appWidgetBackground()
                    .clickable(actionStartActivity<MainActivity>(actionParametersOf(EventKey to r.eventId))),
            ) {
                Image(ImageProvider(r.bitmap), r.description, GlanceModifier.fillMaxSize(), contentScale = ContentScale.FillBounds)
            }
        }
    }
}

class CountdownWidget : RenderedWidget(WType.COUNTDOWN)
class RingWidget : RenderedWidget(WType.RING)
class PhotoWidget : RenderedWidget(WType.PHOTO)
class UpcomingWidget : RenderedWidget(WType.UPCOMING)
class MonthWidget : RenderedWidget(WType.MONTH)
class TogetherWidget : RenderedWidget(WType.TOGETHER)
class OnThisDayWidget : RenderedWidget(WType.OTD)

class CountdownReceiver : GlanceAppWidgetReceiver() { override val glanceAppWidget: GlanceAppWidget = CountdownWidget() }
class RingReceiver : GlanceAppWidgetReceiver() { override val glanceAppWidget: GlanceAppWidget = RingWidget() }
class PhotoReceiver : GlanceAppWidgetReceiver() { override val glanceAppWidget: GlanceAppWidget = PhotoWidget() }
class UpcomingReceiver : GlanceAppWidgetReceiver() { override val glanceAppWidget: GlanceAppWidget = UpcomingWidget() }
class MonthReceiver : GlanceAppWidgetReceiver() { override val glanceAppWidget: GlanceAppWidget = MonthWidget() }
class TogetherReceiver : GlanceAppWidgetReceiver() { override val glanceAppWidget: GlanceAppWidget = TogetherWidget() }
class OnThisDayReceiver : GlanceAppWidgetReceiver() { override val glanceAppWidget: GlanceAppWidget = OnThisDayWidget() }
