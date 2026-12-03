package com.jb.voyageur.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.graphics.vector.ImageVector
import com.jb.voyageur.R

sealed class NavItem(val route: String, val icon: ImageVector, val labelRes: Int) {
    object Caracteristiques : NavItem("caracteristiques", Icons.Default.Person, R.string.menu_caracteristiques)
    object Competences : NavItem("competences", Icons.AutoMirrored.Filled.List, R.string.menu_competences)
    object Sorts : NavItem("sorts", Icons.Default.AutoFixHigh, R.string.menu_sorts)
    object Equipement : NavItem("equipement", Icons.Default.Inventory, R.string.menu_equipement)
    object Archetype : NavItem("archetype", Icons.Default.Psychology, R.string.menu_archetype)
    object Aide : NavItem("aide", Icons.Default.Help, R.string.menu_aide)
    object Sauvegarde : NavItem("sauvegarde", Icons.Default.Save, R.string.menu_sauvegarde)
    object Options : NavItem("options", Icons.Default.Settings, R.string.menu_options)
}
