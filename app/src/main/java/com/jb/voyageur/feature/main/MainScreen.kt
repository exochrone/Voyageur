package com.jb.voyageur.feature.main

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.*
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import com.jb.voyageur.core.ui.theme.NotoSerif
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.jb.voyageur.R
import com.jb.voyageur.core.ui.composable.BarreNavigationEcran
import com.jb.voyageur.core.ui.navigation.EcranCreation
import com.jb.voyageur.core.ui.theme.LocalWindowWidthSizeClass
import com.jb.voyageur.core.ui.theme.Luminari
import com.jb.voyageur.core.ui.theme.VoyageurColors
import com.jb.voyageur.feature.aide.AideScreen
import com.jb.voyageur.feature.sauvegarde.SauvegardeScreen
import com.jb.voyageur.feature.archetype.ArchetypeScreen
import com.jb.voyageur.feature.caracteristiques.CaracteristiquesScreen
import com.jb.voyageur.feature.competences.CompetencesScreen
import com.jb.voyageur.feature.equipement.EquipementScreen
import com.jb.voyageur.feature.options.OptionsScreen
import com.jb.voyageur.feature.sorts.SortsScreen
import com.jb.voyageur.ui.navigation.NavItem
import kotlinx.coroutines.launch

fun EcranCreation.toRoute(): String = when (this) {
    EcranCreation.CARACTERISTIQUES -> NavItem.Caracteristiques.route
    EcranCreation.COMPETENCES      -> NavItem.Competences.route
    EcranCreation.SORTS            -> NavItem.Sorts.route
    EcranCreation.EQUIPEMENT       -> NavItem.Equipement.route
    EcranCreation.ARCHETYPE        -> NavItem.Archetype.route
}

fun String.toEcranCreation(): EcranCreation? = when (this) {
    NavItem.Caracteristiques.route -> EcranCreation.CARACTERISTIQUES
    NavItem.Competences.route      -> EcranCreation.COMPETENCES
    NavItem.Sorts.route            -> EcranCreation.SORTS
    NavItem.Equipement.route       -> EcranCreation.EQUIPEMENT
    NavItem.Archetype.route        -> EcranCreation.ARCHETYPE
    else                           -> null
}

private fun isNavigationForward(from: EcranCreation, to: EcranCreation): Boolean {
    val fromIdx = from.ordinal
    val toIdx = to.ordinal
    return when {
        fromIdx == EcranCreation.entries.lastIndex && toIdx == 0 -> true
        fromIdx == 0 && toIdx == EcranCreation.entries.lastIndex -> false
        else -> toIdx > fromIdx
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    voyageurId: Long,
    onBackToAccueil: () -> Unit,
    viewModel: MainViewModel = hiltViewModel()
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val currentRoute = currentDestination?.route

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val voyageurNom by viewModel.voyageurNom.collectAsStateWithLifecycle()
    val isVoyageurValide by viewModel.isVoyageurValide.collectAsStateWithLifecycle()
    val isSpellMenuEnabled by viewModel.isSpellMenuEnabled.collectAsStateWithLifecycle()
    val pdfExportState by viewModel.pdfExportState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val widthSizeClass = LocalWindowWidthSizeClass.current

    val drawerWidth = when (widthSizeClass) {
        WindowWidthSizeClass.Expanded -> 320.dp
        WindowWidthSizeClass.Medium -> 300.dp
        else -> 250.dp
    }

    LaunchedEffect(isVoyageurValide) {
        if (isVoyageurValide == false) {
            onBackToAccueil()
        }
    }

    var showRetourConfirmation by remember { mutableStateOf(false) }

    val createDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null && pdfExportState is PdfExportState.Success) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { os ->
                    os.write((pdfExportState as PdfExportState.Success).data)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
            viewModel.onPdfExportConsumed()
        }
    }

    LaunchedEffect(pdfExportState) {
        if (pdfExportState is PdfExportState.Success) {
            createDocumentLauncher.launch((pdfExportState as PdfExportState.Success).fileName)
        }
    }

    if (pdfExportState is PdfExportState.Error) {
        AlertDialog(
            onDismissRequest = viewModel::onPdfExportConsumed,
            containerColor = VoyageurColors.DialogBackground,
            titleContentColor = VoyageurColors.DialogText,
            textContentColor = VoyageurColors.DialogText,
            title = { Text(stringResource(R.string.pdf_export_erreur_titre)) },
            text = { Text((pdfExportState as PdfExportState.Error).message) },
            confirmButton = {
                TextButton(
                    onClick = viewModel::onPdfExportConsumed,
                    colors = ButtonDefaults.textButtonColors(contentColor = VoyageurColors.DialogText)
                ) {
                    Text(stringResource(R.string.valider))
                }
            }
        )
    }

    val onNaviguerVers: (EcranCreation) -> Unit = { ecran ->
        navController.navigate(ecran.toRoute()) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    var showRenameDialog by remember { mutableStateOf(false) }

    val characterSheets = listOf(
        NavItem.Caracteristiques,
        NavItem.Competences,
        NavItem.Sorts,
        NavItem.Equipement,
        NavItem.Archetype
    )

    val drawerColors = NavigationDrawerItemDefaults.colors(
        selectedContainerColor = VoyageurColors.DialogText,
        unselectedContainerColor = Color.Transparent,
        selectedTextColor = VoyageurColors.DialogBackground,
        unselectedTextColor = VoyageurColors.DialogText,
        selectedIconColor = VoyageurColors.DialogBackground,
        unselectedIconColor = VoyageurColors.DialogText
    )

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                modifier = Modifier.width(drawerWidth),
                drawerContainerColor = Color(0xFFE6E0D6)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .padding(16.dp)
                ) {
                    Text(
                        text = stringResource(R.string.app_name),
                        fontFamily = Luminari,
                        fontSize = 40.sp,
                        fontWeight = FontWeight.Bold,
                        color = VoyageurColors.DialogText,
                        modifier = Modifier.padding(bottom = 24.dp)
                    )

                    // Feuilles de personnage
                    characterSheets.forEach { item ->
                        val isEnabled = item != NavItem.Sorts || isSpellMenuEnabled
                        val isSelected = currentDestination?.hierarchy?.any { it.route == item.route } == true
                        NavigationDrawerItem(
                            label = { 
                                Text(
                                    text = stringResource(item.labelRes), 
                                    fontFamily = NotoSerif, 
                                    fontSize = 18.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                ) 
                            },
                            selected = isSelected,
                            onClick = {
                                if (isEnabled) {
                                    scope.launch { drawerState.close() }
                                    navController.navigate(item.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            },
                            colors = if (isEnabled) drawerColors else NavigationDrawerItemDefaults.colors(
                                unselectedContainerColor = Color.Transparent,
                                unselectedTextColor = Color.Gray,
                                unselectedIconColor = Color.Gray,
                                selectedContainerColor = Color.Transparent,
                                selectedTextColor = Color.Gray,
                                selectedIconColor = Color.Gray
                            ),
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 8.dp),
                        color = Color.Black.copy(alpha = 0.12f)
                    )

                    // Sauvegarde
                    val isSauvegardeSelected = currentRoute == NavItem.Sauvegarde.route
                    NavigationDrawerItem(
                        label = { Text(stringResource(NavItem.Sauvegarde.labelRes), fontFamily = NotoSerif, fontSize = 18.sp, fontWeight = if (isSauvegardeSelected) FontWeight.Bold else FontWeight.Normal) },
                        selected = isSauvegardeSelected,
                        onClick = {
                            scope.launch { drawerState.close() }
                            navController.navigate(NavItem.Sauvegarde.route) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        colors = drawerColors,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )

                    Spacer(modifier = Modifier.weight(1f))

                    // Aide
                    val isAideSelected = currentRoute == NavItem.Aide.route
                    NavigationDrawerItem(
                        label = { Text(stringResource(NavItem.Aide.labelRes), fontFamily = NotoSerif, fontSize = 18.sp, fontWeight = if (isAideSelected) FontWeight.Bold else FontWeight.Normal) },
                        selected = isAideSelected,
                        onClick = {
                            scope.launch { drawerState.close() }
                            navController.navigate(NavItem.Aide.route) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        colors = drawerColors,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )

                    // Retour
                    NavigationDrawerItem(
                        label = { Text(stringResource(R.string.menu_retour), fontFamily = NotoSerif, fontSize = 18.sp) },
                        selected = false,
                        onClick = {
                            scope.launch { drawerState.close() }
                            showRetourConfirmation = true
                        },
                        colors = drawerColors,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                }
            }
        }
    ) {
        Scaffold(
            topBar = {
                val isSpecialScreen = currentRoute == NavItem.Aide.route || 
                                    currentRoute == NavItem.Options.route
                val titleText = if (isSpecialScreen) {
                    when (currentRoute) {
                        NavItem.Aide.route -> stringResource(R.string.menu_aide)
                        NavItem.Options.route -> stringResource(R.string.menu_options)
                        else -> ""
                    }
                } else {
                    voyageurNom.ifBlank { stringResource(R.string.app_name) }
                }

                CenterAlignedTopAppBar(
                    modifier = Modifier.statusBarsPadding().height(48.dp),
                    windowInsets = WindowInsets(0),
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    ),
                    navigationIcon = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Default.Menu, contentDescription = null)
                        }
                    },
                    title = {
                        Text(
                            text = titleText,
                            fontFamily = NotoSerif,
                            fontSize = 26.sp,
                            modifier = Modifier.clickable(enabled = !isSpecialScreen) { showRenameDialog = true }
                        )
                    }
                )
            }
        ) { innerPadding ->
            // Le BackHandler placé ici interceptera le retour système
            // et empêchera la navigation arrière dans le NavHost interne.
            BackHandler(enabled = currentRoute != NavItem.Options.route && currentRoute != NavItem.Aide.route && currentRoute != NavItem.Sauvegarde.route) {
                // Bloque le retour (consomme l'événement)
            }

            NavHost(
                navController = navController,
                startDestination = NavItem.Caracteristiques.route,
                modifier = Modifier.padding(innerPadding),
                enterTransition = {
                    val from = initialState.destination.route?.toEcranCreation()
                    val to = targetState.destination.route?.toEcranCreation()
                    if (from != null && to != null) {
                        val dir = if (isNavigationForward(from, to))
                            AnimatedContentTransitionScope.SlideDirection.Left
                        else
                            AnimatedContentTransitionScope.SlideDirection.Right
                        slideIntoContainer(dir, animationSpec = tween(400))
                    } else fadeIn(animationSpec = tween(400))
                },
                exitTransition = {
                    val from = initialState.destination.route?.toEcranCreation()
                    val to = targetState.destination.route?.toEcranCreation()
                    if (from != null && to != null) {
                        val dir = if (isNavigationForward(from, to))
                            AnimatedContentTransitionScope.SlideDirection.Left
                        else
                            AnimatedContentTransitionScope.SlideDirection.Right
                        slideOutOfContainer(dir, animationSpec = tween(400))
                    } else fadeOut(animationSpec = tween(400))
                }
            ) {
                composable(
                    route = NavItem.Caracteristiques.route,
                    arguments = listOf(navArgument("voyageurId") {
                        type = NavType.LongType
                        defaultValue = voyageurId
                    })
                ) {
                    CaracteristiquesScreen(
                        voyageurId = voyageurId,
                        onNaviguerVers = onNaviguerVers
                    )
                }
                composable(
                    route = NavItem.Competences.route,
                    arguments = listOf(navArgument("voyageurId") {
                        type = NavType.LongType
                        defaultValue = voyageurId
                    })
                ) {
                    CompetencesScreen(
                        voyageurId = voyageurId,
                        onNaviguerVers = onNaviguerVers
                    )
                }
                composable(
                    route = NavItem.Sorts.route,
                    arguments = listOf(navArgument("voyageurId") {
                        type = NavType.LongType
                        defaultValue = voyageurId
                    })
                ) {
                    SortsScreen(
                        voyageurId = voyageurId,
                        onNaviguerVers = onNaviguerVers
                    )
                }
                composable(
                    route = NavItem.Equipement.route,
                    arguments = listOf(navArgument("voyageurId") {
                        type = NavType.LongType
                        defaultValue = voyageurId
                    })
                ) {
                    EquipementScreen(
                        voyageurId = voyageurId,
                        onNaviguerVers = onNaviguerVers
                    )
                }
                composable(
                    route = NavItem.Archetype.route,
                    arguments = listOf(navArgument("voyageurId") {
                        type = NavType.LongType
                        defaultValue = voyageurId
                    })
                ) {
                    ArchetypeScreen(
                        voyageurId = voyageurId,
                        onNaviguerVers = onNaviguerVers
                    )
                }
                composable(NavItem.Aide.route) {
                    AideScreen()
                }
                composable(NavItem.Sauvegarde.route) {
                    SauvegardeScreen(viewModel = viewModel)
                }
                composable(NavItem.Options.route) {
                    OptionsScreen()
                }
            }
        }

        if (showRenameDialog) {
            var tempName by remember {
                mutableStateOf(TextFieldValue(text = voyageurNom, selection = TextRange(0, voyageurNom.length)))
            }
            val focusRequester = remember { FocusRequester() }
            val valider = {
                viewModel.onRename(tempName.text)
                showRenameDialog = false
            }
            AlertDialog(
                onDismissRequest = { showRenameDialog = false },
                containerColor = VoyageurColors.DialogBackground,
                titleContentColor = VoyageurColors.DialogText,
                textContentColor = VoyageurColors.DialogText,
                title = { Text(stringResource(R.string.description_nom_voyageur)) },
                text = {
                    OutlinedTextField(
                        value = tempName,
                        onValueChange = { tempName = it },
                        textStyle = TextStyle(fontFamily = NotoSerif),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = VoyageurColors.DialogBackground,
                            unfocusedContainerColor = VoyageurColors.DialogBackground,
                            disabledContainerColor = VoyageurColors.DialogBackground,
                            focusedBorderColor = VoyageurColors.DialogText,
                            unfocusedBorderColor = VoyageurColors.DialogText,
                            focusedLabelColor = VoyageurColors.DialogText,
                            unfocusedLabelColor = VoyageurColors.DialogText,
                            cursorColor = VoyageurColors.DialogText,
                            focusedTextColor = VoyageurColors.DialogText,
                            unfocusedTextColor = VoyageurColors.DialogText
                        ),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { valider() }),
                        modifier = Modifier.fillMaxWidth().focusRequester(focusRequester)
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = { valider() },
                        colors = ButtonDefaults.textButtonColors(contentColor = VoyageurColors.DialogText)
                    ) { Text(stringResource(R.string.valider)) }
                },
                dismissButton = {
                    TextButton(
                        onClick = { showRenameDialog = false },
                        colors = ButtonDefaults.textButtonColors(contentColor = VoyageurColors.DialogText)
                    ) { Text(stringResource(R.string.annuler)) }
                }
            )
            LaunchedEffect(Unit) {
                focusRequester.requestFocus()
            }
        }

        if (showRetourConfirmation) {
            AlertDialog(
                onDismissRequest = { showRetourConfirmation = false },
                containerColor = VoyageurColors.DialogBackground,
                titleContentColor = VoyageurColors.DialogText,
                textContentColor = VoyageurColors.DialogText,
                title = { Text(stringResource(R.string.retour_confirmation_titre)) },
                text = { Text(stringResource(R.string.retour_confirmation_message)) },
                confirmButton = {
                    TextButton(
                        onClick = {
                            showRetourConfirmation = false
                            onBackToAccueil()
                        },
                        colors = ButtonDefaults.textButtonColors(contentColor = VoyageurColors.DialogText)
                    ) {
                        Text(stringResource(R.string.confirmer))
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { showRetourConfirmation = false },
                        colors = ButtonDefaults.textButtonColors(contentColor = VoyageurColors.DialogText)
                    ) {
                        Text(stringResource(R.string.annuler))
                    }
                }
            )
        }
    }
}

@Composable
fun PlaceholderScreen(
    name: String,
    ecranCourant: EcranCreation? = null,
    afficherSorts: Boolean = false,
    onNaviguerVers: ((EcranCreation) -> Unit)? = null
) {
    BackHandler(enabled = true) {
        // Bloquer le retour système
    }
    Column(modifier = Modifier.fillMaxSize()) {
        if (ecranCourant != null && onNaviguerVers != null) {
            BarreNavigationEcran(
                titre = name,
                ecranCourant = ecranCourant,
                afficherSorts = afficherSorts,
                onNaviguerVers = onNaviguerVers
            )
        }
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
            Text(text = name, fontSize = 24.sp)
        }
    }
}
