# Spec technique — Écran Archétype
## Répartition des niveaux d'archétype
**Version** : 1.0
**Projet** : Voyageur — Fiche de personnage Rêve de Dragon

---
Note : Ces spécifications décrivent l'écran **Archétype** et ne s'appliquent que dans cet écran.

---

## Règle métier

La feuille d'archétype attribue un niveau à **chaque compétence sans exception**. Ces niveaux représentent l'expérience accumulée du personnage sur toutes ses "vies" précédentes. Aucune compétence ne peut être inférieure à 0.

### Table de répartition

| Niveau | Quantité disponible |
|--------|-------------------|
| +11 | 1 |
| +10 | 1 |
| +9 | 2 |
| +8 | 3 |
| +7 | 4 |
| +6 | 5 |
| +5 | 6 |
| +4 | 7 |
| +3 | 8 |
| +2 | 9 |
| +1 | 10 |
| 0 | le reste |

Total distribué de +11 à +1 : 56 niveaux. Toutes les compétences restantes reçoivent automatiquement 0.

### Compétences concernées

Toutes les entrées de `CatalogueCompetences.toutes`. Les voies draconiques sont incluses pour tous les personnages (Vrai-rêvant et Haut-rêvant).

Liste résultante :
- **Générales** (11) : Bricolage, Chant, Course, Cuisine, Danse, Dessin, Discrétion, Escalade, Saut, Séduction, Vigilance
- **Particulières** (16) : Charpenterie, Comédie, Commerce, Équitation, Maçonnerie, Musique, Pickpocket, Survie en cité, Survie en extérieur, Survie en désert, Survie en forêt, Survie en glaces, Survie en marais, Survie en montagne, Survie en sous-sol, Travestissement
- **Combat mêlée** (13) : Corps à corps, Dague de mêlée, Esquive, Épée à une main, Épée à deux mains, Hache à une main, Hache à deux mains, Masse à une main, Masse à deux mains, Lance, Bouclier, Fléau, Arme d'hast
- **Tir et Lancer** (6) : Arbalète, Arc, Fronde, Dague de jet, Javelot, Fouet
- **Spécialisées** (10) : Acrobatie, Chirurgie, Jeu, Jonglerie, Maroquinerie, Métallurgie, Natation, Navigation, Orfèvrerie, Serrurerie
- **Connaissances** (7) : Alchimie, Astrologie, Botanique, Écriture, Légendes, Médecine, Zoologie
- **Draconic** (4) : Oniros, Hypnos, Narcos, Thanatos

**Total : 67 compétences.** Après attribution des 56 niveaux de +11 à +1, il reste **11 compétences à 0**.

Note : les membres des troncs (Corps à corps, Épée à une main, etc.) apparaissent bien dans la liste et reçoivent un niveau d'archétype. Ce niveau n'a aucun impact mécanique dans le jeu — il est purement archétypal.

---

## Layout

```
┌──────────────────────────────────────────────────────┐
│  BarreNavigationEcran                                │
├──────────────────┬───────────────────────────────────┤
│ Colonne gauche   │ Colonne droite                    │
│ 33% — FIXE       │ 67% — SCROLLABLE                  │
│                  │                                   │
│  +11   1         │  Comp. générales                  │
│  +10   1         │    Bricolage              -        │
│ ▶+9    2         │    Chant                  -        │
│  +8    3         │    ...                             │
│  +7    4         │  Comp. particulières               │
│  +6    5         │    Charpenterie           -        │
│  +5    6         │    ...                             │
│  +4    7         │  Combat mêlée                     │
│  +3    8         │    Bouclier               -        │
│  +2    9         │    ...                             │
│  +1   10         │  Tir & Lancer                     │
│   0  reste       │    ...                             │
│                  │  Spécialisées                     │
│                  │    ...                             │
│                  │  Connaissances                    │
│                  │    ...                             │
│                  │  Draconic                         │
│                  │    Oniros                 -        │
│                  │    ...                             │
└──────────────────┴───────────────────────────────────┘
```

La colonne gauche ne scrolle jamais. La colonne droite scrolle indépendamment.

**Implémentation du layout** : `Row` avec deux `Box`. La colonne droite contient un `LazyColumn`. La colonne gauche est un `Column` simple dans une `Box` avec `fillMaxHeight()`.

```kotlin
Row(modifier = Modifier.fillMaxSize()) {
    // Colonne gauche fixe
    Box(
        modifier = Modifier
            .fillMaxHeight()
            .weight(0.33f)
    ) {
        ColonneNiveaux(/* ... */)
    }

    // Colonne droite scrollable
    Box(modifier = Modifier.weight(0.67f)) {
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            // catégories + compétences
        }
    }
}
```

---

## Modèle domaine

### `ArchetypeCompetence`

```kotlin
// core/domain/model/Archetype.kt

data class ArchetypeCompetence(
    val nomCompetence: String,
    val niveau: Int?             // null = non attribué ("-"), 0..11 = attribué
)

data class Archetype(
    val niveaux: Map<String, Int> = emptyMap()   // nom → niveau attribué
    // Compétences absentes de la map = non attribuées ("-")
) {
    fun estComplet(): Boolean {
        val totalAttribue = NIVEAUX_DISPONIBLES
            .filterKeys { it > 0 }
            .values.sum()  // = 56
        return niveaux.size >= totalAttribue
    }

    companion object {
        // Table de répartition immuable
        val NIVEAUX_DISPONIBLES: Map<Int, Int> = mapOf(
            11 to 1, 10 to 1, 9 to 2, 8 to 3,
            7 to 4, 6 to 5, 5 to 6, 4 to 7,
            3 to 8, 2 to 9, 1 to 10, 0 to Int.MAX_VALUE
        )
    }
}
```

`Archetype` est ajouté dans `Voyageur` :

```kotlin
// Voyageur.kt
data class Voyageur(
    // ...
    val archetype: Archetype = Archetype()
)
```

---

## Use Case

```kotlin
// core/domain/usecase/ModifierArchetypeUseCase.kt

class ModifierArchetypeUseCase @Inject constructor(
    private val voyageurRepository: VoyageurRepository
) {
    /**
     * Attribue ou retire le niveau sélectionné d'une compétence.
     *
     * - Si la compétence n'a pas de niveau → attribue [niveauSelectionne]
     * - Si la compétence a déjà [niveauSelectionne] → retire le niveau (retour à null)
     * - Si la compétence a un niveau différent → remplace par [niveauSelectionne]
     */
    suspend operator fun invoke(
        voyageurId: Long,
        nomCompetence: String,
        niveauSelectionne: Int
    ) {
        val voyageur = voyageurRepository.charger(voyageurId) ?: return
        val niveauxMaj = voyageur.archetype.niveaux.toMutableMap()

        if (niveauxMaj[nomCompetence] == niveauSelectionne) {
            // Retrait : retour à "-"
            niveauxMaj.remove(nomCompetence)
        } else {
            // Attribution ou remplacement
            niveauxMaj[nomCompetence] = niveauSelectionne
        }

        voyageurRepository.sauvegarder(
            voyageur.copy(archetype = Archetype(niveauxMaj))
        )
    }
}
```

---

## ViewModel

```kotlin
// feature/archetype/ArchetypeViewModel.kt

@HiltViewModel
class ArchetypeViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val voyageurRepository: VoyageurRepository,
    private val modifierArchetypeUseCase: ModifierArchetypeUseCase
) : ViewModel() {

    private val voyageurId: Long = savedStateHandle["voyageurId"] ?: 0L

    // Niveau sélectionné dans la colonne gauche — initialisé à 11
    private val _niveauSelectionne = MutableStateFlow(11)
    val niveauSelectionne: StateFlow<Int> = _niveauSelectionne.asStateFlow()

    val uiState: StateFlow<ArchetypeUiState> = combine(
        voyageurRepository.observerVoyageur(voyageurId).filterNotNull(),
        _niveauSelectionne
    ) { voyageur, niveauSelectionne ->
        voyageur.toArchetypeUiState(niveauSelectionne)
    }.stateIn(
        scope        = viewModelScope,
        started      = SharingStarted.WhileSubscribed(5_000),
        initialValue = ArchetypeUiState.Loading
    )

    fun onNiveauSelectionne(niveau: Int) {
        _niveauSelectionne.value = niveau
    }

    fun onCompetenceTappee(nomCompetence: String) {
        val niveauCourant = _niveauSelectionne.value
        viewModelScope.launch {
            modifierArchetypeUseCase(voyageurId, nomCompetence, niveauCourant)

            // Après attribution : si le niveau est épuisé, avancer automatiquement
            // 1. Chercher le plus haut niveau inférieur disponible
            // 2. Sinon chercher le plus bas niveau supérieur disponible
            val voyageur = voyageurRepository.charger(voyageurId) ?: return@launch
            val restants = calcQuantitesRestantes(voyageur.archetype)
            if ((restants[niveauCourant] ?: 0) <= 0) {
                val plusBas = restants.entries
                    .filter { it.key < niveauCourant && it.value > 0 }
                    .maxByOrNull { it.key }?.key
                val plusHaut = restants.entries
                    .filter { it.key > niveauCourant && it.value > 0 }
                    .minByOrNull { it.key }?.key
                val prochain = plusBas ?: plusHaut
                if (prochain != null) _niveauSelectionne.value = prochain
            }
        }
    }

    private fun Voyageur.toArchetypeUiState(niveauSelectionne: Int): ArchetypeUiState.Success {
        val quantitesRestantes = calcQuantitesRestantes(archetype)
        val estComplet         = archetype.estComplet()

        val colonneGauche = Archetype.NIVEAUX_DISPONIBLES
            .filterKeys { it > 0 }  // On n'affiche pas "0" dans la colonne gauche
            .map { (niveau, total) ->
                NiveauItem(
                    niveau      = niveau,
                    restant     = quantitesRestantes[niveau] ?: 0,
                    selectionne = niveau == niveauSelectionne
                )
            }

        val colonneDroite = CATEGORIES_ARCHETYPE.map { categorie ->
            CategorieArchetype(
                titre = categorie.titreRes,
                competences = categorie.competences.map { nom ->
                    val niveauAttribue = archetype.niveaux[nom]
                    val affichage = when {
                        niveauAttribue != null -> niveauAttribue
                        estComplet             -> 0     // tous attribués → reste = 0
                        else                   -> null  // non attribué → "-"
                    }
                    CompetenceArchetype(
                        nom     = nom,
                        niveau  = affichage
                    )
                }
            )
        }

        return ArchetypeUiState.Success(
            colonneGauche      = colonneGauche,
            colonneDroite      = colonneDroite,
            niveauSelectionne  = niveauSelectionne,
            estComplet         = estComplet,
            hautRevant         = hautRevant
        )
    }
}

/** Calcule pour chaque niveau le nombre d'attributions restantes. */
private fun calcQuantitesRestantes(archetype: Archetype): Map<Int, Int> {
    val utilises = archetype.niveaux.values
        .groupingBy { it }
        .eachCount()

    return Archetype.NIVEAUX_DISPONIBLES
        .filterKeys { it > 0 }
        .mapValues { (niveau, total) ->
            (total - (utilises[niveau] ?: 0)).coerceAtLeast(0)
        }
}
```

---

## Données statiques des catégories

```kotlin
// feature/archetype/ArchetypeCategories.kt

data class CategorieConfig(val titreRes: Int, val competences: List<String>)

val CATEGORIES_ARCHETYPE: List<CategorieConfig> = listOf(
    CategorieConfig(
        titreRes    = R.string.col_generales,
        competences = listOf(
            "Bricolage", "Chant", "Course", "Cuisine", "Danse",
            "Dessin", "Discrétion", "Escalade", "Saut", "Séduction", "Vigilance"
        )
    ),
    CategorieConfig(
        titreRes    = R.string.col_particulieres,
        competences = listOf(
            "Charpenterie", "Comédie", "Commerce", "Équitation", "Maçonnerie",
            "Musique", "Pickpocket", "Survie en cité", "Survie en extérieur",
            "Survie en désert", "Survie en forêt", "Survie en glaces",
            "Survie en marais", "Survie en montagne", "Survie en sous-sol",
            "Travestissement"
        )
    ),
    CategorieConfig(
        titreRes    = R.string.col_combat,
        competences = listOf(
            // TroncCorps
            "Corps à corps", "Dague de mêlée", "Esquive",
            // TroncArmes
            "Épée à une main", "Épée à deux mains",
            "Hache à une main", "Hache à deux mains",
            "Masse à une main", "Masse à deux mains",
            "Lance",
            // Indépendantes
            "Bouclier", "Fléau", "Arme d'hast"
        )
    ),
    CategorieConfig(
        titreRes    = R.string.col_tir,
        competences = listOf("Arbalète", "Arc", "Fronde", "Dague de jet", "Javelot", "Fouet")
    ),
    CategorieConfig(
        titreRes    = R.string.col_specialisees,
        competences = listOf(
            "Acrobatie", "Chirurgie", "Jeu", "Jonglerie", "Maroquinerie",
            "Métallurgie", "Natation", "Navigation", "Orfèvrerie", "Serrurerie"
        )
    ),
    CategorieConfig(
        titreRes    = R.string.col_connaissances,
        competences = listOf(
            "Alchimie", "Astrologie", "Botanique", "Écriture",
            "Légendes", "Médecine", "Zoologie"
        )
    ),
    CategorieConfig(
        titreRes    = R.string.col_draconic,
        competences = listOf("Oniros", "Hypnos", "Narcos", "Thanatos")
    )
)
```

---

## UiState

```kotlin
sealed interface ArchetypeUiState {
    data object Loading : ArchetypeUiState
    data class Success(
        val colonneGauche:     List<NiveauItem>,
        val colonneDroite:     List<CategorieArchetype>,
        val niveauSelectionne: Int,
        val estComplet:        Boolean,
        val hautRevant:        Boolean
    ) : ArchetypeUiState
}

data class NiveauItem(
    val niveau:      Int,
    val restant:     Int,     // combien peuvent encore être attribués
    val selectionne: Boolean
)

data class CategorieArchetype(
    val titre:        Int,               // stringRes
    val competences:  List<CompetenceArchetype>
)

data class CompetenceArchetype(
    val nom:    String,
    val niveau: Int?     // null = "-", 0..11 = attribué
)
```

---

## Composables

### `ArchetypeScreen`

```kotlin
@Composable
fun ArchetypeScreen(
    voyageurId: Long,
    onNaviguerVers: (EcranCreation) -> Unit,
    viewModel: ArchetypeViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    ParcheminBackground {
        when (val state = uiState) {
            ArchetypeUiState.Loading -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = VoyageurColors.NomCaracteristique)
                }
            }
            is ArchetypeUiState.Success -> {
                ArchetypeContent(
                    uiState             = state,
                    onNaviguerVers      = onNaviguerVers,
                    onNiveauSelectionne = viewModel::onNiveauSelectionne,
                    onCompetenceTappee  = viewModel::onCompetenceTappee
                )
            }
        }
    }
}
```

### `ArchetypeContent`

```kotlin
@Composable
fun ArchetypeContent(
    uiState: ArchetypeUiState.Success,
    onNaviguerVers: (EcranCreation) -> Unit,
    onNiveauSelectionne: (Int) -> Unit,
    onCompetenceTappee: (String) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {

        BarreNavigationEcran(
            titre          = stringResource(R.string.menu_archetype),
            ecranCourant   = EcranCreation.ARCHETYPE,
            hautRevant     = uiState.hautRevant,
            onNaviguerVers = onNaviguerVers
        )

        Row(modifier = Modifier.fillMaxSize()) {

            // ── Colonne gauche fixe 33% ──────────────────────────────
            Column(
                modifier = Modifier
                    .weight(0.33f)
                    .fillMaxHeight()
                    .padding(top = 8.dp, start = 8.dp, end = 4.dp)
            ) {
                // En-têtes
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text       = stringResource(R.string.archetype_niveau),
                        fontFamily = FontFamily.Serif,
                        fontSize   = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color      = VoyageurColors.NomCaracteristique
                    )
                    Text(
                        text       = stringResource(R.string.archetype_nb),
                        fontFamily = FontFamily.Serif,
                        fontSize   = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color      = VoyageurColors.NomCaracteristique
                    )
                }
                HorizontalDivider(color = VoyageurColors.NomCaracteristique.copy(alpha = 0.3f))

                // Lignes de niveaux +11 à +1
                uiState.colonneGauche.forEach { item ->
                    NiveauRow(
                        item    = item,
                        onClick = {
                            if (item.restant > 0) onNiveauSelectionne(item.niveau)
                        }
                    )
                }
            }

            // Séparateur vertical
            VerticalDivider(
                color = VoyageurColors.NomCaracteristique.copy(alpha = 0.2f)
            )

            // ── Colonne droite scrollable 67% ────────────────────────
            LazyColumn(
                modifier       = Modifier
                    .weight(0.67f)
                    .fillMaxHeight(),
                contentPadding = PaddingValues(
                    start = 8.dp, end = 8.dp,
                    top = 8.dp, bottom = 16.dp
                )
            ) {
                uiState.colonneDroite.forEach { categorie ->
                    // Titre de catégorie
                    item(key = "titre_${categorie.titre}") {
                        Text(
                            text       = stringResource(categorie.titre),
                            fontFamily = Luminari,
                            fontSize   = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color      = VoyageurColors.NomCaracteristique,
                            modifier   = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp, bottom = 2.dp)
                        )
                        HorizontalDivider(
                            color = VoyageurColors.NomCaracteristique.copy(alpha = 0.2f)
                        )
                    }

                    // Compétences
                    items(
                        items = categorie.competences,
                        key   = { it.nom }
                    ) { comp ->
                        CompetenceArchetypeRow(
                            comp    = comp,
                            onClick = { onCompetenceTappee(comp.nom) }
                        )
                    }
                }
            }
        }
    }
}
```

### `NiveauRow`

```kotlin
@Composable
fun NiveauRow(item: NiveauItem, onClick: () -> Unit) {
    val epuise = item.restant == 0

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !epuise, onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment     = Alignment.CenterVertically
    ) {
        Text(
            // Chevron ▶ devant le niveau sélectionné
            text = buildString {
                if (item.selectionne) append("▶ ")
                append("+${item.niveau}")
            },
            fontFamily = FontFamily.Serif,
            fontSize   = 14.sp,
            fontWeight = if (item.selectionne) FontWeight.Bold else FontWeight.Normal,
            color      = when {
                item.selectionne -> Color(0xFFFF0000)  // rouge vif
                epuise           -> VoyageurColors.NomCaracteristique.copy(alpha = 0.3f)
                else             -> VoyageurColors.NomCaracteristique
            }
        )
        Text(
            text       = item.restant.toString(),
            fontFamily = FontFamily.Serif,
            fontSize   = 14.sp,
            fontWeight = if (item.selectionne) FontWeight.Bold else FontWeight.Normal,
            color      = when {
                item.selectionne -> Color(0xFFFF0000)
                epuise           -> VoyageurColors.NomCaracteristique.copy(alpha = 0.3f)
                else             -> VoyageurColors.NomCaracteristique
            }
        )
    }
}
```

### `CompetenceArchetypeRow`

```kotlin
@Composable
fun CompetenceArchetypeRow(comp: CompetenceArchetype, onClick: () -> Unit) {
    val niveauStr = when (comp.niveau) {
        null -> "-"
        0    -> "0"
        else -> "+${comp.niveau}"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment     = Alignment.CenterVertically
    ) {
        Text(
            text       = comp.nom,
            fontFamily = FontFamily.Serif,
            fontSize   = 13.sp,
            color      = VoyageurColors.NomCaracteristique,
            modifier   = Modifier.weight(1f)
        )
        Text(
            text       = niveauStr,
            fontFamily = FontFamily.Serif,
            fontSize   = 13.sp,
            fontWeight = if (comp.niveau != null && comp.niveau > 0) FontWeight.Bold else FontWeight.Normal,
            color      = when {
                comp.niveau == null -> VoyageurColors.NomCaracteristique.copy(alpha = 0.4f)
                comp.niveau == 0    -> VoyageurColors.NomCaracteristique.copy(alpha = 0.4f)
                else                -> VoyageurColors.ValeurCaracteristique
            },
            modifier   = Modifier.padding(start = 8.dp)
        )
    }
}
```

---

## Logique d'affichage des "0"

La règle : les "0" apparaissent **si et seulement si** `archetype.estComplet()` est vrai, c'est-à-dire si les 56 niveaux de +11 à +1 ont tous été attribués.

Dès qu'un niveau est retiré (la map `niveaux` a moins de 56 entrées pour les niveaux > 0), `estComplet()` retourne `false` et tous les `null` s'affichent à nouveau comme `"-"`.

Ce calcul est fait dans `toArchetypeUiState()` via :
```kotlin
val affichage = when {
    niveauAttribue != null -> niveauAttribue
    estComplet             -> 0
    else                   -> null
}
```

---

## Avancement automatique du niveau sélectionné

Après chaque attribution qui épuise un niveau, le ViewModel cherche le prochain niveau dans cet ordre :

1. Le plus haut niveau **inférieur** encore disponible (progression naturelle vers le bas)
2. À défaut, le plus bas niveau **supérieur** encore disponible (rebond vers le haut si tout en dessous est épuisé)
3. Si aucun niveau n'est disponible : archétype complet, la sélection ne change pas

Ce comportement est déjà intégré dans `onCompetenceTappee` dans le ViewModel.

Note : un retrait de niveau ne déclenche jamais l'avancement automatique.

---

## Strings à ajouter

```xml
<string name="menu_archetype">Archétype</string>
<string name="archetype_niveau">Niveau</string>
<string name="archetype_nb">Nb</string>
```

---

## Fichiers à créer / modifier

| Action | Fichier | Notes |
|--------|---------|-------|
| Créer | `core/domain/model/Archetype.kt` | `Archetype`, `ArchetypeCompetence`, `NIVEAUX_DISPONIBLES` |
| Modifier | `core/domain/model/Voyageur.kt` | Ajouter `val archetype: Archetype = Archetype()` |
| Créer | `core/domain/usecase/ModifierArchetypeUseCase.kt` | |
| Créer | `feature/archetype/ArchetypeCategories.kt` | Liste statique des catégories |
| Créer | `feature/archetype/ArchetypeViewModel.kt` | |
| Créer | `feature/archetype/ArchetypeScreen.kt` | |
| Modifier | `feature/main/MainScreen.kt` | Remplacer `PlaceholderScreen` Archétype |
| Modifier | `res/values/strings.xml` | 3 nouvelles entrées |
