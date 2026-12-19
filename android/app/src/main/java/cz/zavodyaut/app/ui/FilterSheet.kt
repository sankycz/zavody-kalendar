package cz.zavodyaut.app.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cz.zavodyaut.app.data.Api
import cz.zavodyaut.app.data.AppModel
import cz.zavodyaut.app.data.Handoff
import cz.zavodyaut.app.model.Discipline
import cz.zavodyaut.app.model.Filters
import cz.zavodyaut.app.model.Level
import cz.zavodyaut.app.model.color
import cz.zavodyaut.app.model.icon
import cz.zavodyaut.app.model.label

/** Discipline, level and region. Changes apply live; the list and the map share them. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FilterSheet(model: AppModel, onDismiss: () -> Unit) {
    val f = model.filters
    val context = LocalContext.current
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            verticalArrangement = Arrangement.spacedBy(22.dp),
            modifier = Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).navigationBarsPadding(),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Filtry", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                TextButton(
                    onClick = { model.updateFilters(Filters(myRegionOnly = f.myRegionOnly)) },
                    enabled = f.activeCount > 0,
                ) { Text("Zrušit filtry") }
                TextButton(onClick = onDismiss) { Text("Hotovo", fontWeight = FontWeight.Bold) }
            }
            Section("Disciplína") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (d in Discipline.entries) {
                        ToggleChip(d.label, d.icon, d.color, d in f.disciplines) {
                            model.updateFilters(f.copy(disciplines = if (d in f.disciplines) f.disciplines - d else f.disciplines + d))
                        }
                    }
                }
            }
            Section("Úroveň") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (l in Level.entries) {
                        ToggleChip(l.label, null, l.color, l in f.levels) {
                            model.updateFilters(f.copy(levels = if (l in f.levels) f.levels - l else f.levels + l))
                        }
                    }
                }
            }
            Section("Kraj") {
                RegionPicker(model.regions, f.region) { model.updateFilters(f.copy(region = it)) }
                val region = f.region
                if (region != null && region != model.homeRegion) {
                    TextButton(onClick = { model.updateHomeRegion(region) }) {
                        Icon(Icons.Filled.Home, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Uložit $region jako můj kraj")
                    }
                }
                model.homeRegion?.let { home ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Home, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Můj kraj: $home", color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                        TextButton(onClick = { model.updateHomeRegion(null) }) { Text("Zapomenout", color = Color(0xFFDC2626)) }
                    }
                }
            }
            TextButton(
                onClick = { Handoff.open(context, "${Api.BASE}/soukromi.html") },
                modifier = Modifier.align(Alignment.CenterHorizontally),
            ) { Text("Soukromí a podpora") }
            Spacer(Modifier.padding(bottom = 12.dp))
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(title.uppercase(), fontSize = 12.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        content()
    }
}

@Composable
private fun RegionPicker(regions: List<String>, selected: String?, onSelect: (String?) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(14.dp)
    Box {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().clip(shape)
                .border(1.dp, MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f), shape)
                .clickable { open = true }.padding(horizontal = 14.dp, vertical = 14.dp),
        ) {
            Text(selected ?: "Všechny kraje", modifier = Modifier.weight(1f))
            Icon(Icons.Filled.ArrowDropDown, null)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(text = { Text("Všechny kraje") }, onClick = { onSelect(null); open = false })
            for (r in regions) DropdownMenuItem(text = { Text(r) }, onClick = { onSelect(r); open = false })
        }
    }
}

@Composable
private fun ToggleChip(title: String, icon: ImageVector?, color: Color, on: Boolean, onClick: () -> Unit) {
    val haptics = LocalHapticFeedback.current
    val shape = RoundedCornerShape(14.dp)
    val bg by animateColorAsState(if (on) color else color.copy(alpha = 0.12f), label = "chip")
    val fg = if (on) Color.White else color
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .clip(shape)
            .background(bg)
            .border(1.dp, color.copy(alpha = if (on) 0f else 0.3f), shape)
            .clickable { haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove); onClick() }
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        if (icon != null) Icon(icon, null, tint = fg, modifier = Modifier.size(18.dp))
        Text(title, color = fg, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
        Icon(if (on) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked, null, tint = fg, modifier = Modifier.size(18.dp))
    }
}
