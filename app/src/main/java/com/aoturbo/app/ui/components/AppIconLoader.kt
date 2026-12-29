package com.aoturbo.app.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Loads launcher icons so that every app has the same shape, whatever the phone maker does with them:
 *
 * - Icons with a background layer are drawn without the maker's own mask, edge to edge.
 * - Old icons that already fill their square stay as they are.
 * - Old icons with see-through corners get a white tile, because some would vanish on a dark one.
 *
 * The rounded corners are cut where the icon is shown.
 */
internal object AppIconLoader {
    private const val SIZE_PX = 168
    private const val CACHE_SIZE = 160

    /** Adaptive icons are 108 wide, of which launchers show the middle 72. */
    private const val ADAPTIVE_ZOOM = 108f / 72f
    private const val LEGACY_SCALE = 0.76f
    private const val OPAQUE = 200

    private val cache = LruCache<String, ImageBitmap>(CACHE_SIZE)

    fun cached(packageName: String): ImageBitmap? = cache.get(packageName)

    suspend fun load(context: Context, packageName: String): ImageBitmap? =
        cached(packageName) ?: withContext(Dispatchers.IO) {
            runCatching { draw(context.packageManager.getApplicationIcon(packageName)) }
                .getOrNull()
                ?.also { cache.put(packageName, it) }
        }

    private fun draw(icon: Drawable): ImageBitmap {
        val bitmap = Bitmap.createBitmap(SIZE_PX, SIZE_PX, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        if (icon is AdaptiveIconDrawable) {
            canvas.drawColor(Color.WHITE)
            icon.background?.drawCentered(canvas, ADAPTIVE_ZOOM)
            icon.foreground?.drawCentered(canvas, ADAPTIVE_ZOOM)
        } else {
            icon.drawCentered(canvas, 1f)
            if (!bitmap.fillsItsSquare()) {
                bitmap.eraseColor(Color.WHITE)
                icon.drawCentered(canvas, LEGACY_SCALE)
            }
        }
        bitmap.prepareToDraw()
        return bitmap.asImageBitmap()
    }

    private fun Drawable.drawCentered(canvas: Canvas, scale: Float) {
        val size = (SIZE_PX * scale).toInt()
        val offset = (SIZE_PX - size) / 2
        setBounds(offset, offset, offset + size, offset + size)
        draw(canvas)
    }

    /** Looks just inside the middle of each edge. A round or cut-out icon is see-through at one of them. */
    private fun Bitmap.fillsItsSquare(): Boolean {
        val near = SIZE_PX * 2 / 100
        val far = SIZE_PX - 1 - near
        val quarter = SIZE_PX / 4
        val points = listOf(
            near to quarter, near to SIZE_PX - quarter,
            far to quarter, far to SIZE_PX - quarter,
            quarter to near, SIZE_PX - quarter to near,
            quarter to far, SIZE_PX - quarter to far
        )
        return points.all { (x, y) -> Color.alpha(getPixel(x, y)) > OPAQUE }
    }
}
