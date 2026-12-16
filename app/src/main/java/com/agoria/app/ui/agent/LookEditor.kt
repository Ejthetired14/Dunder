package com.agoria.app.ui.agent

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.agoria.app.data.AgentEntity
import com.agoria.app.ui.office.world.AgentLook
import com.agoria.app.ui.office.world.AgentLooks
import com.agoria.app.ui.office.world.Dir
import com.agoria.app.ui.office.world.OfficeSound
import com.agoria.app.ui.office.world.Pal
import com.agoria.app.ui.office.world.PixelButton
import com.agoria.app.ui.office.world.PixelDialog
import com.agoria.app.ui.office.world.PixelLabel

/**
 * Lets the owner change an agent's hair, skin, clothes and extras. [onSave] gets the encoded look
 * (see [AgentLook.encode]); an empty string puts the agent back on its classic sprite.
 */
@Composable
fun AgentLookDialog(
    agent: AgentEntity,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    val isClassic = agent.look.isEmpty()
    var look by remember(agent.id) {
        mutableStateOf(AgentLook.parse(agent.look) ?: AgentLook.preset(agent.avatarIndex))
    }

    PixelDialog(onDismiss = onDismiss, title = "Customize look") {
        if (isClassic) {
            Text(
                text = "This agent uses a classic sprite. Saving gives it a custom look you can change any time.",
                style = MaterialTheme.typography.bodySmall,
                color = Pal.navy,
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            for (dir in intArrayOf(Dir.DOWN, Dir.LEFT, Dir.RIGHT, Dir.UP)) {
                LookSprite(look = look, dir = dir, boxSize = 64.dp)
            }
        }
        Column(
            modifier = Modifier
                .heightIn(max = 320.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SectionLabel("Skin")
            Swatches("Skin", AgentLook.SKIN, look.skin) { look = look.copy(skin = it) }

            SectionLabel("Hair style")
            Stepper(AgentLook.HAIR_STYLES, look.hairStyle) { look = look.copy(hairStyle = it) }
            if (look.hairStyle != 7) {
                SectionLabel("Hair color")
                Swatches("Hair", AgentLook.HAIR, look.hairColor) { look = look.copy(hairColor = it) }
            }

            SectionLabel("Outfit")
            Stepper(AgentLook.TOP_STYLES, look.top) { look = look.copy(top = it) }
            SectionLabel("Outfit color")
            Swatches("Outfit", AgentLook.TOP, look.topColor) { look = look.copy(topColor = it) }
            SectionLabel("Accent (tie, stripe, trim)")
            Swatches("Accent", AgentLook.ACCENT, look.accent) { look = look.copy(accent = it) }

            if (!look.isDress) {
                SectionLabel("Bottoms")
                Stepper(AgentLook.BOTTOM_STYLES, look.bottom) { look = look.copy(bottom = it) }
                SectionLabel("Bottoms color")
                Swatches("Bottoms", AgentLook.BOTTOM, look.bottomColor) { look = look.copy(bottomColor = it) }
            }

            SectionLabel("Shoes")
            Swatches("Shoes", AgentLook.SHOES, look.shoes) { look = look.copy(shoes = it) }

            SectionLabel("Facial hair")
            Stepper(AgentLook.FACIAL_STYLES, look.facial) { look = look.copy(facial = it) }
            SectionLabel("Glasses")
            Stepper(AgentLook.GLASSES_STYLES, look.glasses) { look = look.copy(glasses = it) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PixelButton(text = "Save", onClick = { onSave(look.encode()) }, small = true)
            PixelButton(
                text = "Random",
                onClick = { look = AgentLook.random() },
                small = true,
                fill = Pal.teal,
            )
            PixelButton(text = "Cancel", onClick = onDismiss, small = true, fill = Pal.tan)
        }
        if (isClassic == false) {
            PixelButton(
                text = "Use classic sprite",
                onClick = { onSave("") },
                modifier = Modifier.fillMaxWidth(),
                small = true,
                fill = Pal.tan,
            )
        }
    }
}

/** One facing of a look, drawn crisp on the same navy as the agent avatars. */
@Composable
fun LookSprite(look: AgentLook, dir: Int, boxSize: Dp, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val sheet = AgentLooks.sheet(context, look.encode())
    Box(
        modifier = modifier
            .size(boxSize)
            .background(Color(0xFF2C3254))
            .border(2.dp, Pal.ink),
    ) {
        Canvas(Modifier.fillMaxSize()) {
            if (sheet != null) {
                drawImage(
                    image = sheet,
                    srcOffset = AgentLooks.srcOffset(dir, 1),
                    srcSize = IntSize(AgentLooks.CELL, AgentLooks.CELL),
                    dstOffset = IntOffset.Zero,
                    dstSize = IntSize(this.size.width.toInt(), this.size.height.toInt()),
                    filterQuality = FilterQuality.None,
                )
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(text.uppercase(), style = PixelLabel.copy(fontSize = 10.sp, color = Pal.navy))
}

/** Tappable colour squares, six to a row. The picked one gets an amber border. */
@Composable
private fun Swatches(label: String, colors: IntArray, selected: Int, onPick: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        colors.toList().chunked(6).forEachIndexed { rowIndex, row ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEachIndexed { i, argb ->
                    val index = rowIndex * 6 + i
                    val on = index == selected
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .background(Color(argb))
                            .border(if (on) 4.dp else 2.dp, if (on) Pal.amber else Pal.ink)
                            .clickable {
                                OfficeSound.play(OfficeSound.Fx.CLICK)
                                onPick(index)
                            }
                            .semantics {
                                contentDescription = "$label color ${index + 1}${if (on) ", selected" else ""}"
                                role = Role.Button
                            },
                    )
                }
            }
        }
    }
}

/** Previous / next buttons around the current style name; wraps around at both ends. */
@Composable
private fun Stepper(names: List<String>, index: Int, onChange: (Int) -> Unit) {
    val safe = index.coerceIn(0, names.size - 1)
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        PixelButton(
            text = "<",
            onClick = { onChange((safe - 1 + names.size) % names.size) },
            small = true,
            fill = Pal.tan,
        )
        Text(
            text = names[safe].uppercase(),
            style = PixelLabel.copy(fontSize = 11.sp, color = Pal.ink),
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f),
        )
        PixelButton(
            text = ">",
            onClick = { onChange((safe + 1) % names.size) },
            small = true,
            fill = Pal.tan,
        )
    }
}
