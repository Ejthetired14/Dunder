package com.agoria.app.ui.office.world

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LightingColorFilter
import android.graphics.Paint
import android.graphics.Rect
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.IntOffset
import com.agoria.app.R

/**
 * Builds custom agent sprites. `agent_parts.png` holds the pieces (skin, hair, outfits...) as
 * grayscale shading; [sheet] stacks them, tinting each with the colour the [AgentLook] picked, into
 * one 96 x 128 sheet with the same layout as one character block of `office_sprites.png`:
 * 3 columns (left step, stand, right step) x 4 rows (down, left, right, up) of 32 px cells.
 *
 * Results are cached by the encoded look, so drawing an agent every frame is one map lookup.
 * Composing one look is about eleven small draws, cheap enough to do on the main thread the first time.
 *
 * The sheet order below must match `tools/sprite_gen/gen_agent_parts.py`.
 */
object AgentLooks {
    const val CELL = 32
    private const val SHEET_W = 96
    private const val SHEET_H = 128
    private const val ATLAS_COLS = 8

    private const val SKIN = 0
    private const val FACE = 1
    private const val SHOES = 2
    private const val GLASSES = 3
    private const val PANTS = 4 // + bottom style 0..2
    private const val FACIAL = 6 // + facial style 1..2
    private const val TOP = 9 // + 3 * top style: top, under, trim
    private const val HAIR = 27 // + 2 * hair style: back, front

    @Volatile
    private var atlas: Bitmap? = null
    private val cache = LruCache<String, ImageBitmap>(48)

    /** Where a frame sits in a composed sheet. [frame]: 0 left step, 1 stand, 2 right step. [dir] is a [Dir]. */
    fun srcOffset(dir: Int, frame: Int): IntOffset =
        IntOffset(frame.coerceIn(0, 2) * CELL, dir.coerceIn(0, 3) * CELL)

    /** The composed sheet for an encoded look, or null if it is empty, invalid, or the parts failed to load. */
    fun sheet(context: Context, encoded: String): ImageBitmap? {
        if (encoded.isEmpty()) return null
        cache.get(encoded)?.let { return it }
        val look = AgentLook.parse(encoded) ?: return null
        val parts = atlas ?: loadAtlas(context) ?: return null
        val image = compose(parts, look).asImageBitmap()
        cache.put(encoded, image)
        return image
    }

    private fun loadAtlas(context: Context): Bitmap? = try {
        val options = BitmapFactory.Options().apply {
            inScaled = false
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        BitmapFactory.decodeResource(context.applicationContext.resources, R.drawable.agent_parts, options)
            .also { atlas = it }
    } catch (e: Exception) {
        null
    } catch (e: OutOfMemoryError) {
        null
    }

    private fun compose(parts: Bitmap, look: AgentLook): Bitmap {
        val out = Bitmap.createBitmap(SHEET_W, SHEET_H, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val dst = Rect(0, 0, SHEET_W, SHEET_H)
        val paint = Paint().apply {
            isFilterBitmap = false
            isAntiAlias = false
            isDither = false
        }

        fun layer(index: Int, color: Int? = null) {
            val sx = (index % ATLAS_COLS) * SHEET_W
            val sy = (index / ATLAS_COLS) * SHEET_H
            paint.colorFilter = if (color == null) null else LightingColorFilter(color, 0)
            canvas.drawBitmap(parts, Rect(sx, sy, sx + SHEET_W, sy + SHEET_H), dst, paint)
        }

        val hair = AgentLook.HAIR[look.hairColor.coerceIn(0, AgentLook.HAIR.size - 1)]
        val topBase = TOP + 3 * look.top.coerceIn(0, 5)
        val hairBase = HAIR + 2 * look.hairStyle.coerceIn(0, 7)

        layer(hairBase, hair) // hair behind the body
        layer(SKIN, AgentLook.SKIN[look.skin.coerceIn(0, AgentLook.SKIN.size - 1)])
        layer(FACE)
        layer(SHOES, AgentLook.SHOES[look.shoes.coerceIn(0, AgentLook.SHOES.size - 1)])
        if (!look.isDress) {
            layer(PANTS + look.bottom.coerceIn(0, 2), AgentLook.BOTTOM[look.bottomColor.coerceIn(0, AgentLook.BOTTOM.size - 1)])
        }
        layer(topBase + 1) // shirt under a jacket or cardigan (fixed colour)
        layer(topBase, AgentLook.TOP[look.topColor.coerceIn(0, AgentLook.TOP.size - 1)])
        layer(topBase + 2, AgentLook.ACCENT[look.accent.coerceIn(0, AgentLook.ACCENT.size - 1)])
        if (look.facial in 1..2) layer(FACIAL + look.facial, hair)
        layer(hairBase + 1, hair) // hair in front of the body
        if (look.glasses > 0) layer(GLASSES)
        return out
    }
}
