package com.jb.voyageur.core.ui.composable

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jb.voyageur.core.ui.theme.NotoSerif
import com.jb.voyageur.core.ui.theme.VoyageurColors

@Composable
fun InfoAideContent(
    titre: String,
    description: String,
    mentions: List<String> = emptyList(),
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = VoyageurColors.DialogBackground
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(
                text = titre,
                fontFamily = NotoSerif,
                fontSize = 24.sp,
                color = VoyageurColors.DialogText
            )
            Spacer(Modifier.height(12.dp))
            mentions.forEach { mention ->
                val mentionColor = if (mention == "* Niveau d'archétype atteint") VoyageurColors.DialogText else Color.Black
                Text(
                    text = mention,
                    fontFamily = NotoSerif,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = mentionColor
                )
            }
            if (mentions.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
            }
            Text(
                text = description,
                fontFamily = NotoSerif,
                fontSize = 16.sp,
                lineHeight = 22.sp,
                color = Color.Black
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AideBottomSheet(
    titre: String,
    description: String,
    mentions: List<String> = emptyList(),
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState()
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = VoyageurColors.DialogBackground
    ) {
        InfoAideContent(titre = titre, description = description, mentions = mentions)
        Spacer(Modifier.height(32.dp))
    }
}
