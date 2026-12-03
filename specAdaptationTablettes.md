# Adaptation Tablette : Densité Locale et Marges Dynamiques

Pour préserver l'affichage original de type "fiche papier" sans réordonner les éléments ni altérer les règles du jeu, l'application applique un zoom homothétique sur tablette. Cette approche repose sur la modification de la densité locale de Jetpack Compose (`LocalDensity`) associée à l'ajustement des marges globales.

## Configuration des Seuils

Le basculement entre les profils s'appuie sur la largeur disponible (`WindowWidthSizeClass`) de Material 3 :

| Classe de taille | Largeur (dp) | Facteur d'échelle (`Density`) | Marges de l'écran (`Padding`) |
| :--- | :--- | :--- | :--- |
| **Compact** (Téléphone) | < 600 dp | `1.0f` (Défaut) | Gauche/Droite: `16.dp`, Haut/Bas: `16.dp` |
| **Medium** (Petite tablette) | 600 à 839 dp | `1.25f` | Gauche/Droite: `32.dp`, Haut/Bas: `24.dp` |
| **Expanded** (Grande tablette) | >= 840 dp | `1.45f` | Gauche/Droite: `48.dp`, Haut/Bas: `32.dp` |

## Architecture d'injection (`:core:ui`)

La configuration est centralisée et injectée à la racine du thème pour impacter l'ensemble des composants (textes en `sp` et dimensions en `dp`) sans modification manuelle des écrans.

### 1. Structure des marges
```kotlin
data class VoyageurMargins(
    val horizontal: Dp,
    val vertical: Dp
)

val LocalVoyageurMargins = staticCompositionLocalOf {
    VoyageurMargins(horizontal = 16.dp, vertical = 16.dp)
}
```

### 2. Thème adaptatif
```kotlin
@Composable
fun VoyageurTheme(
    windowSizeClass: WindowWidthSizeClass,
    content: @Composable () -> Unit
) {
    val (scaleFactor, margins) = when (windowSizeClass) {
        WindowWidthSizeClass.Expanded -> 1.45f to VoyageurMargins(horizontal = 48.dp, vertical = 32.dp)
        WindowWidthSizeClass.Medium -> 1.25f to VoyageurMargins(horizontal = 32.dp, vertical = 24.dp)
        else -> 1.0f to VoyageurMargins(horizontal = 16.dp, vertical = 16.dp)
    }

    val currentDensity = LocalDensity.current
    val customDensity = Density(
        density = currentDensity.density * scaleFactor,
        fontScale = currentDensity.fontScale * scaleFactor
    )

    CompositionLocalProvider(
        LocalDensity provides customDensity,
        LocalVoyageurMargins provides margins
    ) {
        MaterialTheme(content = content)
    }
}
```

## Intégration dans les Écrans (`:feature:sheet` / `:feature:character`)

Le conteneur principal de chaque écran consomme les marges dynamiques. Le reste du code de l'écran demeure inchangé.

```kotlin
@Composable
fun CharacterSheetContent(
    modifier: Modifier = Modifier,
    viewModel: CharacterSheetViewModel
) {
    val margins = LocalVoyageurMargins.current

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = margins.horizontal, vertical = margins.vertical)
    ) {
        // Le contenu de la feuille se met à l'échelle automatiquement
    }
}
```

## Points de vigilance techniques

* **Débordement et Défilement :** Le zoom global peut provoquer un dépassement vertical sur les tablettes au format 4:3 ou en mode paysage court. Il est indispensable d'ajouter le modificateur `.verticalScroll(rememberScrollState())` sur le conteneur principal de la feuille.
* **Résolution des Assets :** L'image de fond (parchemin) doit être disponible dans une résolution suffisante (ex: dossier `drawable-xxhdpi` ou format vectoriel) pour éviter toute pixellisation lors de l'application du facteur d'échelle.
```