package com.mfouad.almushaf.feature.index

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.mfouad.almushaf.core.designsystem.localizedNumber
import com.mfouad.almushaf.core.model.AyahKey
import com.mfouad.almushaf.core.designsystem.R as DesignR

/** Quick jump to a page number or to a surah:ayah reference. */
@Composable
internal fun JumpDialog(
    pageCount: Int,
    surahCount: Int,
    resolve: (surah: Int, ayah: Int) -> AyahKey?,
    onDismiss: () -> Unit,
    onPage: (Int) -> Unit,
    onAyah: (AyahKey) -> Unit,
) {
    var mode by rememberSaveable { mutableIntStateOf(0) }
    var page by rememberSaveable { mutableStateOf("") }
    var surah by rememberSaveable { mutableStateOf("") }
    var ayah by rememberSaveable { mutableStateOf("") }

    val pageNumber = page.toIntOrNull()?.takeIf { it in 1..pageCount }
    val key = surah.toIntOrNull()?.let { s -> resolve(s, ayah.toIntOrNull() ?: 1) }
    val valid = if (mode == 0) pageNumber != null else key != null
    val go = {
        if (mode == 0) pageNumber?.let(onPage) else key?.let(onAyah)
        Unit
    }
    val digits: (String) -> String = { input -> input.filter { it.isDigit() }.take(3) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.index_jump)) },
        text = {
            Column {
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = mode == 0, onClick = { mode = 0 },
                        shape = SegmentedButtonDefaults.itemShape(0, 2),
                        modifier = Modifier.testTag("jump_mode_page"),
                    ) { Text(stringResource(R.string.index_jump_page)) }
                    SegmentedButton(
                        selected = mode == 1, onClick = { mode = 1 },
                        shape = SegmentedButtonDefaults.itemShape(1, 2),
                        modifier = Modifier.testTag("jump_mode_ayah"),
                    ) { Text(stringResource(R.string.index_jump_ayah)) }
                }
                Spacer(Modifier.height(16.dp))
                val number = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Go)
                val actions = KeyboardActions(onGo = { if (valid) go() })
                if (mode == 0) {
                    OutlinedTextField(
                        value = page,
                        onValueChange = { page = digits(it) },
                        label = { Text(stringResource(R.string.index_jump_page_hint, localizedNumber(pageCount))) },
                        singleLine = true,
                        isError = page.isNotEmpty() && pageNumber == null,
                        keyboardOptions = number,
                        keyboardActions = actions,
                        modifier = Modifier.fillMaxWidth().testTag("jump_page"),
                    )
                } else {
                    Row {
                        OutlinedTextField(
                            value = surah,
                            onValueChange = { surah = digits(it) },
                            label = { Text(stringResource(R.string.index_jump_surah_hint, localizedNumber(surahCount))) },
                            singleLine = true,
                            isError = surah.isNotEmpty() && (surah.toIntOrNull() ?: 0) !in 1..surahCount,
                            keyboardOptions = number.copy(imeAction = ImeAction.Next),
                            modifier = Modifier.weight(1f).testTag("jump_surah"),
                        )
                        Spacer(Modifier.width(12.dp))
                        OutlinedTextField(
                            value = ayah,
                            onValueChange = { ayah = digits(it) },
                            label = { Text(stringResource(R.string.index_jump_ayah_hint)) },
                            singleLine = true,
                            isError = surah.isNotEmpty() && ayah.isNotEmpty() && key == null,
                            keyboardOptions = number,
                            keyboardActions = actions,
                            modifier = Modifier.weight(1f).testTag("jump_ayah"),
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = go, enabled = valid, modifier = Modifier.testTag("jump_go")) {
                Text(stringResource(R.string.index_jump_go))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(DesignR.string.common_cancel)) } },
    )
}
