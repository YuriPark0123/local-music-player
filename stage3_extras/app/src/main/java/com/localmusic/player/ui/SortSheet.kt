package com.localmusic.player.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.localmusic.player.data.SortKey

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SortSheet(
    initialKey: SortKey,
    initialAscending: Boolean,
    onApply: (SortKey, Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    var key by remember { mutableStateOf(initialKey) }
    var asc by remember { mutableStateOf(initialAscending) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Surface1,
    ) {
        Column(Modifier.padding(start = 20.dp, end = 20.dp, bottom = 24.dp)) {
            Text("정렬", fontSize = 18.sp, fontWeight = FontWeight.Bold)

            Spacer(Modifier.height(12.dp))
            Text("기준", fontSize = 13.sp, color = TextSub, fontWeight = FontWeight.Medium)
            Column(Modifier.selectableGroup()) {
                SortKey.entries.forEach { k ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .selectable(selected = k == key, onClick = { key = k }, role = Role.RadioButton),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = k == key, onClick = null,
                            colors = RadioButtonDefaults.colors(selectedColor = Accent),
                        )
                        Spacer(Modifier.width(14.dp))
                        Column {
                            Text(k.label, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                            Text(k.desc, fontSize = 12.sp, color = TextSub)
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            Text("순서", fontSize = 13.sp, color = TextSub, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(8.dp))
            Surface(shape = RoundedCornerShape(12.dp), color = Surface2) {
                Row(
                    Modifier.padding(4.dp).selectableGroup(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    DirButton("오름차순", key.ascHint, asc, Modifier.weight(1f)) { asc = true }
                    DirButton("내림차순", key.descHint, !asc, Modifier.weight(1f)) { asc = false }
                }
            }

            Spacer(Modifier.height(20.dp))
            Button(
                onClick = { onApply(key, asc) },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(14.dp),
            ) {
                Text("적용", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun DirButton(label: String, hint: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Surface(
        modifier = modifier
            .height(52.dp)
            .selectable(selected = selected, onClick = onClick, role = Role.RadioButton),
        shape = RoundedCornerShape(9.dp),
        color = if (selected) Color(0xFF3A4046) else Color.Transparent,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(label, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = if (selected) TextMain else TextSub)
            Text(hint, fontSize = 11.sp, color = if (selected) TextMain else TextSub)
        }
    }
}
