package com.jb.voyageur.core.ui.composable

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.jb.voyageur.R
import com.jb.voyageur.core.ui.theme.NotoSerif
import com.jb.voyageur.core.ui.theme.VoyageurColors

@Composable
fun SaisieNumerique(
    titre: String,
    valeurInitiale: Int,
    min: Int,
    max: Int,
    autoriserSigne: Boolean = false,
    onValider: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    var textFieldValue by remember {
        val text = valeurInitiale.toString()
        mutableStateOf(TextFieldValue(text = text, selection = TextRange(0, text.length)))
    }
    val focusRequester = remember { FocusRequester() }

    val valider = {
        val valeurSaisie = textFieldValue.text.toIntOrNull()
        if (valeurSaisie != null) {
            onValider(valeurSaisie.coerceIn(min, max))
        } else {
            onValider(valeurInitiale)
        }
    }

    val inverserSigne = {
        val currentText = textFieldValue.text
        val newText = if (currentText.startsWith("-")) {
            currentText.removePrefix("-")
        } else if (currentText.isNotEmpty() && currentText != "0") {
            "-$currentText"
        } else {
            currentText
        }
        textFieldValue = TextFieldValue(text = newText, selection = TextRange(newText.length))
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = VoyageurColors.DialogBackground,
        titleContentColor = VoyageurColors.DialogText,
        textContentColor = VoyageurColors.DialogText,
        title = { Text(titre) },
        text = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TextField(
                    value = textFieldValue,
                    onValueChange = { newValue ->
                        val isValid = if (autoriserSigne) {
                            newValue.text.all { it.isDigit() || it == '-' || it == '+' }
                        } else {
                            newValue.text.all { it.isDigit() }
                        }
                        if (isValid) {
                            textFieldValue = newValue
                        }
                    },
                    textStyle = TextStyle(fontFamily = NotoSerif),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = VoyageurColors.DialogBackground,
                        unfocusedContainerColor = VoyageurColors.DialogBackground,
                        disabledContainerColor = VoyageurColors.DialogBackground,
                        focusedIndicatorColor = VoyageurColors.DialogText,
                        unfocusedIndicatorColor = VoyageurColors.DialogText,
                        focusedLabelColor = VoyageurColors.DialogText,
                        unfocusedLabelColor = VoyageurColors.DialogText,
                        cursorColor = VoyageurColors.DialogText,
                        focusedTextColor = VoyageurColors.DialogText,
                        unfocusedTextColor = VoyageurColors.DialogText
                    ),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { valider() }),
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(focusRequester)
                )
                if (autoriserSigne) {
                    Button(
                        onClick = { inverserSigne() },
                        colors = ButtonDefaults.buttonColors(containerColor = VoyageurColors.DialogText)
                    ) {
                        Text("+/-", color = Color.White)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { valider() },
                colors = ButtonDefaults.textButtonColors(contentColor = VoyageurColors.DialogText)
            ) {
                Text(stringResource(R.string.valider))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                colors = ButtonDefaults.textButtonColors(contentColor = VoyageurColors.DialogText)
            ) {
                Text(stringResource(R.string.annuler))
            }
        }
    )

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }
}
