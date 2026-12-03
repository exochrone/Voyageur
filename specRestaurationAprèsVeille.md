# Spécifications Techniques : Résilience au Process Death & Restauration d'État du Voyageur

## 1. User Story

### Titre : Restauration automatique du Voyageur actif après destruction du processus
**En tant que** Joueur de Rêve de Dragon  
**Je veux** que l'application retrouve automatiquement ma feuille de personnage là où je l'ai laissée, même après une longue période en arrière-plan  
**Afin de** ne pas perdre le fil de ma session de jeu et éviter un blocage sur un écran de chargement infini.

### Règles de Gestion (RG)
* **RG.1 - Persistance du cycle de vie :** L'identifiant (`characterId`) du Voyageur actif doit survivre à la destruction du processus par le système (Process Death).
* **RG.2 - Robustesse du chargement :** Si l'ID restauré est valide, l'application doit recharger immédiatement l'entité complète depuis la base de données Room.
* **RG.3 - Gestion de l'absence de données :** Si l'ID est manquant, invalide (ex: `0` ou `null`) ou si le personnage a été supprimé entre-temps, l'application doit rediriger l'utilisateur vers l'écran de sélection des personnages (Liste des personnages) au lieu de boucler sur un état de chargement.
* **RG.4 - UI State Unique :** L'état de l'interface doit être exposé via un `StateFlow` unique scellant les différents états possibles (`Loading`, `Success`, `Error`).

### Critères d'acceptation (Gherkin)

```gherkin
Scénario: Restauration réussie du Voyageur après un Process Death
  Étant donné que je consulte la feuille du personnage "Galdor" (ID: 42)
  Quand l'application passe en arrière-plan et que son processus est détruit par le système
  Et que je relance l'application depuis le menu des applications récentes
  Alors l'écran de chargement s'affiche brièvement
  Et la feuille de personnage de "Galdor" réapparaît avec l'ensemble de ses caractéristiques

Scénario: Redirection si le personnage restauré n'existe plus ou est invalide
  Étant donné que le processus de l'application est recréé avec un ID de personnage invalide ou inexistant
  Quand l'application initialise le ViewModel de la feuille de personnage
  Alors le chargement échoue
  Et l'application me redirige automatiquement vers l'écran de Liste des personnages
```

### Spécifications Techniques Détaillées

#### Impact Architecture
* **Module :** `:feature:sheet` (Feuille de personnage)
* **Composants modifiés/créés :**
  * `CharacterSheetViewModel` : Injection de `SavedStateHandle` pour la sauvegarde/restauration de l'ID.
  * `CharacterSheetUiState` : Définition d'un `Sealed Interface` propre pour typer l'état de l'UI.

#### Modèle de Données / Entités Room
Aucun impact sur le schéma de la base de données Room existante. L'identifiant utilisé correspond à la clé primaire `id` de `CharacterEntity` définie dans `spec_technique_voyageur.md`.

#### Logique de Code (Kotlin)

##### 1. Définition de l'état de l'interface (`CharacterSheetUiState.kt`)
```kotlin
package com.voyageur.feature.sheet

import com.voyageur.core.domain.model.Character // Représente l'agrégat ou l'entité complète

sealed interface CharacterSheetUiState {
    object Loading : CharacterSheetUiState
    data class Success(val character: Character) : CharacterSheetUiState
    object Error : CharacterSheetUiState
}
```

##### 2. Implémentation du ViewModel avec `SavedStateHandle` (`CharacterSheetViewModel.kt`)
```kotlin
package com.voyageur.feature.sheet

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.voyageur.core.domain.usecase.GetCharacterWithDetailsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.flow.SharingStarted
import kotlinx.flow.StateFlow
import kotlinx.flow.catch
import kotlinx.flow.flatMapLatest
import kotlinx.flow.map
import kotlinx.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class CharacterSheetViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val getCharacterWithDetailsUseCase: GetCharacterWithDetailsUseCase
) : ViewModel() {

    companion object {
        // Clé de sauvegarde dans le bundle, passée via les arguments de navigation ou sauvée lors du Process Death
        const val CHARACTER_ID_KEY = "characterId"
    }

    // Récupération de l'ID sous forme de StateFlow depuis le SavedStateHandle.
    // Si le processus meurt, SavedStateHandle restaure automatiquement la valeur associée à la clé.
    val characterIdFlow: StateFlow<Long?> = savedStateHandle.getStateFlow<Long?>(CHARACTER_ID_KEY, null)

    // Transformation réactive : dès que l'ID change ou est restauré, on déclenche le flux Room
    val uiState: StateFlow<CharacterSheetUiState> = characterIdFlow
        .flatMapLatest { id ->
            if (id == null || id <= 0L) {
                kotlinx.flow.flowOf(CharacterSheetUiState.Error)
            } else {
                getCharacterWithDetailsUseCase(id)
                    .map { character ->
                        if (character != null) {
                            CharacterSheetUiState.Success(character)
                        } else {
                            CharacterSheetUiState.Error
                        }
                    }
                    .catch { emit(CharacterSheetUiState.Error) }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = CharacterSheetUiState.Loading
        )
}
```

#### Gestion des Edge Cases
* **Rotation d'écran & Changement de configuration :** Le `SavedStateHandle` conserve les données en mémoire, évitant les rechargements inutiles si le ViewModel n'est pas détruit. Grâce à `SharingStarted.WhileSubscribed(5000)`, le Flow amont ne se coupe pas lors d'une rotation rapide de l'écran.
* **Process Death :** Le système Android sérialise la valeur de `characterId` présente dans le `SavedStateHandle`. Au redémarrage, Hilt fournit un nouveau `SavedStateHandle` contenant ce bundle restauré. Le `flatMapLatest` réagit instantanément à cette valeur restaurée pour relancer la requête Room.

---

## 2. Plan de Tests

### Tests Fonctionnels (QA / Intégration UI)
1. **Simulation de Process Death via ADB :**
   * Ouvrir la feuille d'un personnage existant dans l'application.
   * Mettre l'application en arrière-plan (Bouton Home).
   * Exécuter la commande de terminaison du processus : `adb shell am kill com.voyageur.app`.
   * Relancer l'application depuis le menu des applications récentes.
   * *Résultat attendu :* L'application affiche l'écran de chargement, puis affiche à nouveau la feuille du personnage initial, sans crash ni écran blanc.
2. **Id Invalide dans le Bundle :**
   * Simuler l'ouverture du composable `CharacterSheetScreen` avec un argument `characterId` égal à `0`.
   * *Résultat attendu :* L'UI passe en état `Error` et déclenche l'effet de bord de navigation vers l'écran d'accueil.

### Tests Unitaires (Techniques)

Les tests unitaires utiliseront `kotlinx-coroutines-test` pour la gestion des dispatchers et `MockK` pour le mock du Use Case.

```kotlin
package com.voyageur.feature.sheet

import androidx.lifecycle.SavedStateHandle
import com.voyageur.core.domain.usecase.GetCharacterWithDetailsUseCase
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CharacterSheetViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val getCharacterWithDetailsUseCase: GetCharacterWithDetailsUseCase = mockk()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `lorsque le ViewModel est initialise avec un ID restaure alors uiState emet Success`() = runTest {
        // Éntant donné que le processus est recréé avec l'ID 42 dans le SavedStateHandle
        val savedStateHandle = SavedStateHandle(mapOf(CharacterSheetViewModel.CHARACTER_ID_KEY to 42L))
        val fakeCharacter = mockk<com.voyageur.core.domain.model.Character>()
        
        every { getCharacterWithDetailsUseCase(42L) } returns flowOf(fakeCharacter)

        // Quand le ViewModel est instancié
        val viewModel = CharacterSheetViewModel(savedStateHandle, getCharacterWithDetailsUseCase)
        
        // Avancer les coroutines
        testDispatcher.scheduler.advanceUntilIdle()

        // Alors l'état est correctement restauré et chargé
        val currentState = viewModel.uiState.first()
        assert(currentState is CharacterSheetUiState.Success)
        assertEquals(fakeCharacter, (currentState as CharacterSheetUiState.Success).character)
    }

    @Test
    fun `lorsque le id restaure est absent ou invalide alors uiState emet Error`() = runTest {
        // Étant donné qu'aucun ID ou un ID invalide est présent dans le SavedStateHandle
        val savedStateHandle = SavedStateHandle(mapOf(CharacterSheetViewModel.CHARACTER_ID_KEY to 0L))

        // Quand le ViewModel est instancié
        val viewModel = CharacterSheetViewModel(savedStateHandle, getCharacterWithDetailsUseCase)
        testDispatcher.scheduler.advanceUntilIdle()

        // Alors l'état passe directement en erreur pour permettre la redirection
        val currentState = viewModel.uiState.first()
        assertEquals(CharacterSheetUiState.Error, currentState)
    }
}
```

````</CharacterSheetUiState></Long?></Long?>