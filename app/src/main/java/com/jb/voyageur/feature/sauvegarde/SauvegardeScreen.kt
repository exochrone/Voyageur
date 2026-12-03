package com.jb.voyageur.feature.sauvegarde

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jb.voyageur.R
import com.jb.voyageur.core.ui.composable.ParcheminBackground
import com.jb.voyageur.core.ui.theme.VoyageurColors
import com.jb.voyageur.feature.main.MainViewModel
import com.jb.voyageur.feature.main.PdfExportState
import com.jb.voyageur.feature.main.TxtExportState

@Composable
fun SauvegardeScreen(
    viewModel: MainViewModel
) {
    val context = LocalContext.current
    val voyageurNom by viewModel.voyageurNom.collectAsStateWithLifecycle()
    val pdfExportState by viewModel.pdfExportState.collectAsStateWithLifecycle()
    val txtExportState by viewModel.txtExportState.collectAsStateWithLifecycle()

    // Launcher pour l'export JSON (.rdd)
    val createJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        if (uri != null) {
            viewModel.onSaveJson(context, uri)
        }
    }

    // Launcher pour l'export TXT (.txt)
    val createTxtLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        if (uri != null && txtExportState is TxtExportState.Success) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { os ->
                    os.write((txtExportState as TxtExportState.Success).data.toByteArray(Charsets.UTF_8))
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
            viewModel.onTxtExportConsumed()
        }
    }

    LaunchedEffect(txtExportState) {
        if (txtExportState is TxtExportState.Success) {
            createTxtLauncher.launch((txtExportState as TxtExportState.Success).fileName)
        }
    }

    ParcheminBackground(modifier = Modifier.fillMaxSize(), scrollable = true) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Button(
                onClick = { 
                    val fileName = if (voyageurNom.isBlank()) "voyageur.rdd" else "$voyageurNom.rdd"
                    createJsonLauncher.launch(fileName)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(96.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = VoyageurColors.DialogText
                ),
                shape = MaterialTheme.shapes.small
            ) {
                Text(
                    text = stringResource(R.string.sauvegarde_bouton_json),
                    fontFamily = FontFamily.Serif,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Normal,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = { viewModel.onExportPdf() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(96.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = VoyageurColors.DialogText
                ),
                shape = MaterialTheme.shapes.small
            ) {
                Text(
                    text = stringResource(R.string.sauvegarde_bouton_pdf),
                    fontFamily = FontFamily.Serif,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Normal,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = { viewModel.onExportTxt() },
                enabled = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(96.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = VoyageurColors.DialogText
                ),
                shape = MaterialTheme.shapes.small
            ) {
                Text(
                    text = stringResource(R.string.sauvegarde_bouton_txt),
                    fontFamily = FontFamily.Serif,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Normal,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (pdfExportState is PdfExportState.Loading || txtExportState is TxtExportState.Loading) {
                Spacer(modifier = Modifier.height(24.dp))
                CircularProgressIndicator(color = Color.Black)
            }
        }
    }
}
