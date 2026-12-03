# Spec technique — Écran Équipement
## Achat et gestion de l'équipement

**Version** : 1.0
**Projet** : Voyageur — Fiche de personnage Rêve de Dragon

---

## Format du fichier `ListeEquipement.txt`

Situé dans `app/src/main/assets/`.

### Règles de parsing

- Lignes commençant par `;` : commentaires → ignorer
- Lignes commençant par `#` : titre de catégorie → nouvelle colonne
- Lignes vides → ignorer
- Lignes items : format `Nom\encombrement\prix`
  - Encombrement : décimal avec virgule (`0,3` = 0.3)
  - Prix : entier en deniers

### Exemple

```
#Cuirs et Bagages          → catégorie
Sac à dos\0,4\100         → nom="Sac à dos", enc=0.4, prix=100
Besace\0,2\50             → nom="Besace", enc=0.2, prix=50
```

### Catégories dans le fichier (20 au total)

Cuirs et Bagages, Jute Fil & Corde, Laine & Lin, Velours et Soies, Feux,
Poterie & Cuisine, Outillage, Soins, Ecriture, Musique & Jeux, Locomotion,
Sustentation, Herbes de soin, Herbes diverses, Remèdes et Antidotes,
Sels Alchimiques, Armes de Mêlée, Armes de Tir, Armes de Lancer, Armures.

---

## Modèle domaine

### `ObjetEquipement`

```kotlin
// core/domain/model/Equipement.kt

data class ObjetEquipement(
    val nom: String,
    val encombrement: Float,  // 0.0 à N
    val prix: Int             // en deniers
)
```

### `CatalogueEquipement`

```kotlin
// core/domain/model/CatalogueEquipement.kt

data class CategorieEquipement(
    val nom: String,
    val objets: List<ObjetEquipement>
)

object CatalogueEquipement {

    private var _categories: List<CategorieEquipement>? = null

    fun charger(assets: AssetManager): List<CategorieEquipement> {
        return _categories ?: parse(assets).also { _categories = it }
    }

    private fun parse(assets: AssetManager): List<CategorieEquipement> {
        val lignes = assets.open("ListeEquipement.txt")
            .bufferedReader()
            .readLines()

        val categories = mutableListOf<CategorieEquipement>()
        var categorieEnCours: String? = null
        val objetsEnCours = mutableListOf<ObjetEquipement>()

        for (ligne in lignes) {
            when {
                ligne.isBlank() || ligne.startsWith(";") -> continue

                ligne.startsWith("#") -> {
                    // Sauvegarder la catégorie précédente
                    categorieEnCours?.let {
                        categories.add(CategorieEquipement(it, objetsEnCours.toList()))
                    }
                    categorieEnCours = ligne.removePrefix("#").trim()
                    objetsEnCours.clear()
                }

                else -> {
                    val parts = ligne.split("\\")
                    if (parts.size >= 3) {
                        val nom  = parts[0].trim()
                        val enc  = parts[1].trim().replace(",", ".").toFloatOrNull() ?: 0f
                        val prix = parts[2].trim().toIntOrNull() ?: 0
                        objetsEnCours.add(ObjetEquipement(nom, enc, prix))
                    }
                }
            }
        }
        // Dernière catégorie
        categorieEnCours?.let {
            categories.add(CategorieEquipement(it, objetsEnCours.toList()))
        }

        return categories
    }
}
```

### Mise à jour de `ObjetPossede` dans `Voyageur.kt`

```kotlin
// Remplace l'actuel data class ObjetPossede(val nom: String)

data class ObjetPossede(
    val nom: String,
    val quantite: Int = 1,
    val prixUnitaire: Int,
    val encombrementUnitaire: Float
) {
    val prixTotal: Int get() = prixUnitaire * quantite
    val encombrementTotal: Float get() = encombrementUnitaire * quantite
}
```

La `fortune` est déjà dans `Voyageur` (initialisée à 5000). Elle est déduite à chaque achat et restituée au remboursement.

---

## Use Cases

### `AcheterObjetUseCase`

```kotlin
// core/domain/usecase/AcheterObjetUseCase.kt

class AcheterObjetUseCase @Inject constructor(
    private val voyageurRepository: VoyageurRepository
) {
    sealed interface Resultat {
        data object Succes : Resultat
        data object FortuneInsuffisante : Resultat
    }

    suspend operator fun invoke(
        voyageurId: Long,
        objet: ObjetEquipement
    ): Resultat {
        val voyageur = voyageurRepository.charger(voyageurId) ?: return Resultat.FortuneInsuffisante

        if (voyageur.fortune < objet.prix) {
            return Resultat.FortuneInsuffisante
        }

        val equipementMaj = voyageur.equipement.toMutableList()
        val existant = equipementMaj.indexOfFirst { it.nom == objet.nom }

        if (existant >= 0) {
            // Incrémenter la quantité
            val obj = equipementMaj[existant]
            equipementMaj[existant] = obj.copy(quantite = obj.quantite + 1)
        } else {
            // Nouvel objet
            equipementMaj.add(
                ObjetPossede(
                    nom                   = objet.nom,
                    quantite              = 1,
                    prixUnitaire          = objet.prix,
                    encombrementUnitaire  = objet.encombrement
                )
            )
        }

        voyageurRepository.sauvegarder(
            voyageur.copy(
                equipement = equipementMaj,
                fortune    = voyageur.fortune - objet.prix
            )
        )
        return Resultat.Succes
    }
}
```

### `RembourserObjetUseCase`

```kotlin
// core/domain/usecase/RembourserObjetUseCase.kt

class RembourserObjetUseCase @Inject constructor(
    private val voyageurRepository: VoyageurRepository
) {
    suspend operator fun invoke(voyageurId: Long, nomObjet: String) {
        val voyageur = voyageurRepository.charger(voyageurId) ?: return

        val equipementMaj = voyageur.equipement.toMutableList()
        val index = equipementMaj.indexOfFirst { it.nom == nomObjet }
        if (index < 0) return

        val objet = equipementMaj[index]
        val remboursement = objet.prixUnitaire

        if (objet.quantite > 1) {
            equipementMaj[index] = objet.copy(quantite = objet.quantite - 1)
        } else {
            equipementMaj.removeAt(index)
        }

        voyageurRepository.sauvegarder(
            voyageur.copy(
                equipement = equipementMaj,
                fortune    = voyageur.fortune + remboursement
            )
        )
    }
}
```

---

## ViewModel

```kotlin
// feature/equipement/EquipementViewModel.kt

@HiltViewModel
class EquipementViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val voyageurRepository: VoyageurRepository,
    private val acheterObjetUseCase: AcheterObjetUseCase,
    private val rembourserObjetUseCase: RembourserObjetUseCase,
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val voyageurId: Long = savedStateHandle["voyageurId"] ?: 0L

    private val catalogue: List<CategorieEquipement> by lazy {
        CatalogueEquipement.charger(context.assets)
    }

    val uiState: StateFlow<EquipementUiState> = voyageurRepository
        .observerVoyageur(voyageurId)
        .filterNotNull()
        .map { voyageur -> voyageur.toEquipementUiState() }
        .stateIn(
            scope        = viewModelScope,
            started      = SharingStarted.WhileSubscribed(5_000),
            initialValue = EquipementUiState.Loading
        )

    private val _messageErreur = MutableStateFlow<Int?>(null)
    val messageErreur: StateFlow<Int?> = _messageErreur.asStateFlow()

    fun onAcheter(objet: ObjetEquipement) {
        viewModelScope.launch {
            when (acheterObjetUseCase(voyageurId, objet)) {
                AcheterObjetUseCase.Resultat.Succes             -> { /* Flow met à jour l'UI */ }
                AcheterObjetUseCase.Resultat.FortuneInsuffisante ->
                    _messageErreur.value = R.string.equipement_fortune_insuffisante
            }
        }
    }

    fun onRembourser(nomObjet: String) {
        viewModelScope.launch {
            rembourserObjetUseCase(voyageurId, nomObjet)
        }
    }

    fun effacerErreur() { _messageErreur.value = null }

    private fun Voyageur.toEquipementUiState(): EquipementUiState.Success {
        val possedes = equipement.sortedBy { it.nom }

        // Colonne "Équipement possédé" — groupée par catégorie pour l'affichage
        val possedésParCategorie = possedes
            .groupBy { objet ->
                catalogue.firstOrNull { cat ->
                    cat.objets.any { it.nom == objet.nom }
                }?.nom ?: "Divers"
            }
            .entries
            .sortedBy { (cat, _) -> catalogue.indexOfFirst { it.nom == cat } }
            .map { (cat, objets) -> cat to objets }

        val colonnesPossedes = ColonneEquipement.Possedes(
            groupes  = possedésParCategorie,
            fortune  = fortune,
            encTotal = possedes.sumOf { it.encombrementTotal.toDouble() }.toFloat()
        )

        val colonnesCatalogue = catalogue.map { categorie ->
            ColonneEquipement.Catalogue(
                categorie   = categorie,
                nomsAchetes = possedes.map { it.nom }.toSet()
            )
        }

        return EquipementUiState.Success(
            colonnePossedes  = colonnesPossedes,
            colonnesCatalogue = colonnesCatalogue,
            fortune          = fortune,
            hautRevant       = hautRevant
        )
    }
}
```

---

## UiState

```kotlin
// feature/equipement/EquipementViewModel.kt (suite)

sealed interface EquipementUiState {
    data object Loading : EquipementUiState
    data class Success(
        val colonnePossedes:   ColonneEquipement.Possedes,
        val colonnesCatalogue: List<ColonneEquipement.Catalogue>,
        val fortune:           Int,
        val hautRevant:        Boolean
    ) : EquipementUiState
}

sealed interface ColonneEquipement {
    data class Possedes(
        val groupes: List<Pair<String, List<ObjetPossede>>>,
        val fortune: Int,
        val encTotal: Float
    ) : ColonneEquipement

    data class Catalogue(
        val categorie:   CategorieEquipement,
        val nomsAchetes: Set<String>
    ) : ColonneEquipement
}
```

---

## Composables

### `EquipementScreen`

```kotlin
// feature/equipement/EquipementScreen.kt

@Composable
fun EquipementScreen(
    voyageurId: Long,
    onNaviguerVers: (EcranCreation) -> Unit,
    viewModel: EquipementViewModel = hiltViewModel()
) {
    val uiState     by viewModel.uiState.collectAsStateWithLifecycle()
    val messageErreur by viewModel.messageErreur.collectAsStateWithLifecycle()

    ParcheminBackground {
        when (val state = uiState) {
            EquipementUiState.Loading -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = VoyageurColors.NomCaracteristique)
                }
            }
            is EquipementUiState.Success -> {
                EquipementContent(
                    uiState        = state,
                    onNaviguerVers = onNaviguerVers,
                    onAcheter      = viewModel::onAcheter,
                    onRembourser   = viewModel::onRembourser
                )
            }
        }
    }

    messageErreur?.let { resId ->
        AlertDialog(
            onDismissRequest = viewModel::effacerErreur,
            title = { Text(stringResource(R.string.equipement_achat_impossible_titre)) },
            text  = { Text(stringResource(resId)) },
            confirmButton = {
                TextButton(onClick = viewModel::effacerErreur) {
                    Text(stringResource(R.string.ok))
                }
            }
        )
    }
}
```

### `EquipementContent`

```kotlin
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun EquipementContent(
    uiState: EquipementUiState.Success,
    onNaviguerVers: (EcranCreation) -> Unit,
    onAcheter: (ObjetEquipement) -> Unit,
    onRembourser: (String) -> Unit
) {
    // Colonne 0 = Possédés, colonnes 1..N = catalogue
    val nbColonnes = 1 + uiState.colonnesCatalogue.size
    val pagerState = rememberPagerState { nbColonnes }
    val scope      = rememberCoroutineScope()

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {

            BarreNavigationEcran(
                titre          = stringResource(R.string.menu_equipement),
                ecranCourant   = EcranCreation.EQUIPEMENT,
                hautRevant     = uiState.hautRevant,
                onNaviguerVers = onNaviguerVers
            )

            // Tabs
            ScrollableTabRow(
                selectedTabIndex = pagerState.currentPage,
                containerColor   = Color.Transparent,
                edgePadding      = 8.dp,
                divider          = {},
                indicator = { tabPositions ->
                    if (pagerState.currentPage < tabPositions.size) {
                        TabRowDefaults.SecondaryIndicator(
                            Modifier.tabIndicatorOffset(tabPositions[pagerState.currentPage]),
                            color = VoyageurColors.NomCaracteristique
                        )
                    }
                }
            ) {
                // Tab "Équipement possédé"
                Tab(
                    selected = pagerState.currentPage == 0,
                    onClick  = { scope.launch { pagerState.animateScrollToPage(0) } },
                    text = {
                        Text(
                            text       = stringResource(R.string.equipement_possede_titre),
                            fontFamily = GoudyAcc,
                            fontSize   = 18.sp,
                            color      = Color.Black  // libellé noir
                        )
                    }
                )
                // Tabs catégories
                uiState.colonnesCatalogue.forEachIndexed { index, col ->
                    Tab(
                        selected = pagerState.currentPage == index + 1,
                        onClick  = { scope.launch { pagerState.animateScrollToPage(index + 1) } },
                        text = {
                            Text(
                                text       = col.categorie.nom,
                                fontFamily = GoudyAcc,
                                fontSize   = 18.sp,
                                color      = VoyageurColors.NomCaracteristique  // libellé bleu
                            )
                        }
                    )
                }
            }

            // Pager
            HorizontalPager(
                state             = pagerState,
                modifier          = Modifier
                    .weight(1f)
                    .padding(top = 8.dp, bottom = 56.dp),
                verticalAlignment = Alignment.Top
            ) { page ->
                if (page == 0) {
                    ColonnePossedes(
                        colonne      = uiState.colonnePossedes,
                        onRembourser = onRembourser
                    )
                } else {
                    ColonneCatalogue(
                        colonne   = uiState.colonnesCatalogue[page - 1],
                        onAcheter = onAcheter
                    )
                }
            }
        }

        // Sticky bas — Fortune + Encombrement total
        Surface(
            color           = VoyageurColors.ParcheminBase.copy(alpha = 0.95f),
            shadowElevation = 4.dp,
            modifier        = Modifier
                .align(Alignment.BottomEnd)
                .fillMaxWidth()
        ) {
            Column(
                modifier             = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalAlignment  = Alignment.End
            ) {
                Text(
                    text       = stringResource(
                        R.string.equipement_fortune,
                        uiState.fortune
                    ),
                    fontFamily = FontFamily.Serif,
                    fontSize   = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color      = if (uiState.fortune < 0)
                        VoyageurColors.ValeurCaracteristique
                    else
                        VoyageurColors.NomCaracteristique,
                    textAlign  = TextAlign.End
                )
                Text(
                    text       = stringResource(
                        R.string.equipement_enc_total,
                        uiState.colonnePossedes.encTotal
                    ),
                    fontFamily = FontFamily.Serif,
                    fontSize   = 13.sp,
                    color      = VoyageurColors.NomCaracteristique,
                    textAlign  = TextAlign.End
                )
            }
        }
    }
}
```

### `ColonnePossedes`

```kotlin
@Composable
fun ColonnePossedes(
    colonne: ColonneEquipement.Possedes,
    onRembourser: (String) -> Unit
) {
    if (colonne.groupes.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text      = stringResource(R.string.equipement_aucun_objet),
                fontFamily = FontFamily.Serif,
                color     = VoyageurColors.NomCaracteristique.copy(alpha = 0.5f)
            )
        }
        return
    }

    LazyColumn(
        modifier       = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = 4.dp)
    ) {
        colonne.groupes.forEach { (categorie, objets) ->
            // Sous-titre de catégorie
            item(key = "header_$categorie") {
                Surface(
                    color    = VoyageurColors.NomCaracteristique.copy(alpha = 0.05f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text       = categorie,
                        fontFamily = GoudyAcc,
                        fontSize   = 16.sp,
                        color      = Color.Black,
                        modifier   = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                    )
                }
            }
            // Objets de la catégorie
            items(objets, key = { it.nom }) { objet ->
                ObjetPossedeRow(
                    objet        = objet,
                    onRembourser = { onRembourser(objet.nom) }
                )
                HorizontalDivider(
                    color = VoyageurColors.NomCaracteristique.copy(alpha = 0.06f)
                )
            }
        }
    }
}
```

### `ObjetPossedeRow`

```kotlin
@Composable
fun ObjetPossedeRow(
    objet: ObjetPossede,
    onRembourser: () -> Unit
) {
    // Tap → rembourser 1 unité
    val label = buildString {
        if (objet.quantite > 1) append("${objet.quantite} ")
        append(objet.nom)
        append(", Enc : ")
        append(formatEnc(objet.encombrementTotal))
        append(", prix : ${objet.prixTotal}d")
    }

    Text(
        text       = label,
        fontFamily = FontFamily.Serif,
        fontSize   = 14.sp,
        color      = VoyageurColors.NomCaracteristique,
        modifier   = Modifier
            .fillMaxWidth()
            .clickable(onClick = onRembourser)
            .padding(horizontal = 16.dp, vertical = 8.dp)
    )
}
```

### `ColonneCatalogue`

```kotlin
@Composable
fun ColonneCatalogue(
    colonne: ColonneEquipement.Catalogue,
    onAcheter: (ObjetEquipement) -> Unit
) {
    LazyColumn(
        modifier       = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = 4.dp)
    ) {
        items(colonne.categorie.objets, key = { it.nom }) { objet ->
            val estPossede = objet.nom in colonne.nomsAchetes
            ObjetCatalogueRow(
                objet      = objet,
                estPossede = estPossede,
                onAcheter  = { onAcheter(objet) }
            )
            HorizontalDivider(
                color = VoyageurColors.NomCaracteristique.copy(alpha = 0.06f)
            )
        }
    }
}
```

### `ObjetCatalogueRow`

```kotlin
@Composable
fun ObjetCatalogueRow(
    objet: ObjetEquipement,
    estPossede: Boolean,
    onAcheter: () -> Unit
) {
    // Format : "Nom de l'objet, Enc : X, prix : Yd"
    val label = "${objet.nom}, Enc : ${formatEnc(objet.encombrement)}, prix : ${objet.prix}d"

    Text(
        text       = label,
        fontFamily = FontFamily.Serif,
        fontSize   = 14.sp,
        // Vert si déjà possédé, couleur normale sinon
        color      = if (estPossede)
            Color(0xFF007700)
        else
            VoyageurColors.NomCaracteristique,
        modifier   = Modifier
            .fillMaxWidth()
            .clickable(onClick = onAcheter)
            .padding(horizontal = 16.dp, vertical = 8.dp)
    )
}
```

### Fonction utilitaire `formatEnc`

```kotlin
// Affiche 0 si encombrement nul, sinon le float sans zéro inutile
// Exemples : 0.0 → "0", 0.4 → "0,4", 1.0 → "1", 0.3 → "0,3"
fun formatEnc(enc: Float): String {
    return if (enc == 0f) "0"
    else "%.1f".format(enc).replace(".", ",").trimEnd('0').trimEnd(',')
}
```

---

## Dialogue de remboursement

Le tap sur un objet dans "Équipement possédé" rembourse **directement** 1 unité sans confirmation (symétrique avec l'achat qui est aussi direct). Si un dialogue de confirmation est souhaité à l'avenir, il pourra être ajouté sans changer l'architecture.

---

## Strings à ajouter

```xml
<string name="equipement_possede_titre">Équipement possédé</string>
<string name="equipement_aucun_objet">Aucun objet acheté</string>
<string name="equipement_fortune">Fortune : %1$d d</string>
<string name="equipement_enc_total">Encombrement total : %1$.1f</string>
<string name="equipement_achat_impossible_titre">Achat impossible</string>
<string name="equipement_fortune_insuffisante">Votre fortune est insuffisante pour cet achat.</string>
```

---

## Fichiers à créer / modifier

| Action | Fichier | Notes |
|--------|---------|-------|
| Créer | `core/domain/model/Equipement.kt` | `ObjetEquipement` + `CatalogueEquipement` |
| Modifier | `core/domain/model/Voyageur.kt` | `ObjetPossede` enrichi |
| Créer | `core/domain/usecase/AcheterObjetUseCase.kt` | |
| Créer | `core/domain/usecase/RembourserObjetUseCase.kt` | |
| Créer | `feature/equipement/EquipementViewModel.kt` | |
| Créer | `feature/equipement/EquipementScreen.kt` | |
| Modifier | `feature/main/MainScreen.kt` | Remplacer `PlaceholderScreen` Équipement |
| Modifier | `res/values/strings.xml` | 6 nouvelles entrées |

---

## Tests unitaires

```kotlin
// CatalogueEquipementTest.kt

@Test
fun `parsing categorie correcte`() {
    // Ligne "#Cuirs et Bagages" → CategorieEquipement(nom="Cuirs et Bagages", ...)
}

@Test
fun `parsing objet avec virgule decimale`() {
    // "Sac à dos\0,4\100" → ObjetEquipement("Sac à dos", 0.4f, 100)
}

@Test
fun `parsing objet encombrement zero`() {
    // "Bourse\0\10" → ObjetEquipement("Bourse", 0f, 10)
}

@Test
fun `lignes commentaires ignorees`() {
    // "; NE PAS UTILISER DE VIRGULE" → ignorée
}

// AcheterObjetUseCaseTest.kt

@Test
fun `achat diminue la fortune`() = runTest {
    // Fortune 5000, objet 100d → fortune 4900
}

@Test
fun `achat double incremente la quantite`() = runTest {
    // Acheter "Sac à dos" deux fois → quantite=2
}

@Test
fun `achat trop cher retourne FortuneInsuffisante`() = runTest {
    // Fortune 50, objet 100d → FortuneInsuffisante
}

// RembourserObjetUseCaseTest.kt

@Test
fun `remboursement restitue la fortune`() = runTest {
    // Objet 100d acheté → rembourser → fortune + 100
}

@Test
fun `remboursement decremente la quantite`() = runTest {
    // Quantite 2 → rembourser 1 → quantite 1
}

@Test
fun `remboursement supprime si quantite 1`() = runTest {
    // Quantite 1 → rembourser → objet absent de la liste
}
```
