# Report des nouveautés de VoyageurWin vers l'app Android Voyageur

Ce document liste les nouveautés fonctionnelles ajoutées dans la version desktop (dépôt `exochrone/VoyageurWin`), à reproduire dans l'app Android (dépôt `exochrone/Voyageur`, Kotlin / Jetpack Compose).

## Règles générales

- Le code d'exemple vient de la version desktop (Compose Multiplatform). Adapte-le à Android :
  - `stringResource(Res.string.xxx)` devient `stringResource(R.string.xxx)` ;
  - `getString(Res.string.xxx)` (Compose Resources) devient `context.getString(R.string.xxx)` ;
  - l'enregistrement de fichier passe par le Storage Access Framework, comme l'export PDF existant (`ActivityResultContracts.CreateDocument`).
- **Apostrophes** : dans les `strings.xml` Android, garde l'échappement `\'` (obligatoire sous Android). Ne reporte PAS la suppression des `\'` faite côté desktop.
- Si un élément cité n'existe pas sous le même nom dans l'app Android, adapte au code existant sans changer le comportement attendu.
- Ne modifie rien d'autre que ce qui est décrit ici.

## Ce qu'il ne faut PAS reporter (spécifique au desktop)

Barre de menu latérale, taille et mémorisation de la fenêtre, barres de défilement, molette de la souris, largeur maximale du contenu (`AvecMargeContenu`), boîtes de dialogue de fichiers (`JFileChooser` / `FileDialog`), passage forcé en mode `Expanded`, suppression de `MainScreen.kt` et du support Android.

---

## 1. Domaine : calculs centralisés (et correctif de l'écran Sorts)

Les calculs des points restants étaient dupliqués dans les ViewModels. L'écran **Sorts** avait sa propre version, qui **ignorait les compétences personnalisées** (clés `CUSTOM:...`) et affichait donc un nombre de points restants faux. Centralise ces calculs dans le domaine.

Dans `core/domain/model/Voyageur.kt`, ajoute :

```kotlin
val Voyageur.pointsRestantsCaracteristiques: Int get() {
    val pointsBeaute = (beaute - 10).coerceAtLeast(0)
    return 160 - caracteristiques.pointsTotal - pointsBeaute
}

fun Voyageur.calculerPointsRestantsCompetences(): Int {
    val pointsDraconic = draconic.pointsTotal()
    val pointsCompetences = competences.entries.sumOf { (key, niveau) ->
        val famille = if (key.startsWith("CUSTOM:")) {
            val familleName = key.split(":")[1]
            try { FamilleCompetence.valueOf(familleName) } catch (e: Exception) { return@sumOf 0 }
        } else {
            CatalogueCompetences.toutes.find { it.nom == key }?.famille ?: return@sumOf 0
        }
        CoutCompetence.coutCumule(famille.base, niveau)
    }
    val pointsTroncs = troncCorps.coutTotal() + troncArmes.coutTotal()
    val pointsSorts = sorts.sumOf { it.coutPaye }
    return 3000 - pointsDraconic - pointsCompetences - pointsTroncs - pointsSorts
}
```

Dans `core/domain/model/Archetype.kt`, ajoute dans la classe `Archetype` :

```kotlin
fun calculerQuantitesRestantes(): Map<Int, Int> {
    val utilises = niveaux.values.groupingBy { it }.eachCount()
    return NIVEAUX_DISPONIBLES
        .filterKeys { it > 0 }
        .mapValues { (niveau, total) -> (total - (utilises[niveau] ?: 0)).coerceAtLeast(0) }
}
```

Puis :
- `CaracteristiquesViewModel` : remplace `160 - caracteristiques.pointsTotal - pointsBeaute` par `pointsRestantsCaracteristiques`.
- `CompetencesViewModel` : supprime la fonction privée `calculPointsRestants` et utilise `voyageur.calculerPointsRestantsCompetences()` partout.
- `SortsViewModel` : supprime sa fonction privée `calculPointsRestants` et utilise `voyageur.calculerPointsRestantsCompetences()`.
- `ArchetypeViewModel` : supprime `calcQuantitesRestantes(...)` et utilise `archetype.calculerQuantitesRestantes()`.

Le résultat affiché ne doit pas changer, sauf sur l'écran Sorts quand le personnage a des compétences personnalisées (il devient correct).

## 2. Export PDF : Vie et Endurance

Dans `ExportVoyageurPdfUseCase`, après le champ `"42"` (Dérobée), ajoute :

```kotlin
form.setField("43", caracs.pointsDeVie.toString())
form.setField("44", caracs.endurance.toString())
```

## 3. Écran Sauvegarde

### 3.1 Libellés des boutons (`strings.xml`)

```xml
<string name="sauvegarde_bouton_json">Enregistrer la fiche de personnage</string>
<string name="sauvegarde_bouton_pdf">Exporter la fiche en PDF\n(caractéristiques et compétences)</string>
<string name="sauvegarde_bouton_txt">Exporter la fiche dans un fichier texte\n(export complet)</string>
```

### 3.2 Troisième bouton : export TXT

Ajoute un 3e bouton sous le bouton PDF, identique aux deux autres. Il enregistre le texte produit par le cas d'usage de la section 4, avec le type MIME `text/plain` et le nom de fichier `<nom du personnage>.txt` (ou `voyageur.txt` si le nom est vide).

### 3.3 Style des 3 boutons

- Colonne principale : `padding(horizontal = 24.dp, vertical = 24.dp)`, boutons centrés horizontalement et verticalement.
- Chaque `Button` : `fillMaxWidth()`, hauteur `96.dp`, `contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)`, `containerColor = VoyageurColors.DialogText`.
- Chaque `Text` : `fontFamily = FontFamily.Serif`, `fontSize = 17.sp`, `fontWeight = FontWeight.Normal`, couleur blanche, `textAlign = TextAlign.Center`, `Modifier.fillMaxWidth()`.
- Si `VoyageurColors.DialogText` n'existe pas, ajoute-le : `val DialogText = Color(0xFF6A5244)`.

### 3.4 Titre de la barre

Sur l'écran Sauvegarde, la barre de titre affiche **le nom du personnage** (comme sur les écrans de la fiche) au lieu de « Sauvegarde », et reste cliquable pour le renommer. Seul l'écran Aide garde son propre titre.

## 4. Export TXT (nouveau cas d'usage)

Crée `core/domain/usecase/ExportVoyageurTxtUseCase.kt`, enregistre-le dans le module Koin des cas d'usage (`factory { ExportVoyageurTxtUseCase(get(), ...) }`), injecte-le dans `MainViewModel` et ajoute :

```kotlin
suspend fun getExportTxt(): String? = exportVoyageurTxtUseCase(voyageurId)
```

Le cas d'usage a besoin des adjectifs de Beauté (`beaute_3` à `beaute_16` dans `strings.xml`). Côté Android, injecte le `Context` (Koin `androidContext()`) ou une fonction `(Int) -> String?` qui renvoie l'adjectif, plutôt que `getString(Res.string...)`.

### 4.1 Contenu attendu (dans cet ordre)

1. `FICHE DE VOYAGEUR : <nom>` (ou « Voyageur sans nom »).
2. **CARACTÉRISTIQUES** (titre souligné de `=`) :
   - Sexe, **Haut-rêvant (Oui / Non) juste après Sexe**, Âge, Taille, Poids, Cheveux, Yeux, Beauté avec son adjectif en minuscules entre parenthèses (ex : `10 (commun)`), Latéralité, Heure de naissance, Signes particuliers, puis une ligne vide ;
   - les caractéristiques de Taille à Chance, une ligne vide, puis Mêlée, Tir, Lancer, Dérobée ;
   - `Points restants` seulement s'il en reste (> 0), puis une ligne vide ;
   - Vie, Endurance, SUST, SC, Encombrement (virgule décimale), `+Dom`.
   - Pas de « : » entre libellé et valeur, valeurs alignées en colonnes.
3. **COMPÉTENCES**, par famille entre crochets (`[Générales]`, `[Particulières]`, `[Combat Mêlée]`, `[Tir & Lancer]`, `[Spécialisées]`, `[Connaissances]`, `[Draconic]`) :
   - niveau au-dessus de la base : avec son signe (`+2`, `-3`) ; niveau égal à la base : seulement la base (`-4`, `-8`, `-11`), sans « Base » ni « Non pratiqué » ;
   - `[Combat Mêlée]` et `[Tir & Lancer]` : seulement les compétences au-dessus de la base (troncs Corps / Armes et compétences personnalisées compris) ; famille masquée si vide ;
   - `[Draconic]` seulement pour un haut-rêvant ;
   - compétences personnalisées : `<nom> (Personnalisée)` ;
   - `Points restants` après la dernière compétence, seulement s'il en reste.
4. **SORTS** (haut-rêvant seulement) : sorts groupés par voie, avec élision : `Voie d'Oniros`, `Voie d'Hypnos`, `Voie de Narcos`, `Voie de Thanatos`.
5. **ÉQUIPEMENT** : tableau Objet / Quantité / Prix / Encombrement, prix suivis de ` d.` (ex : `60 d.`), puis :
   - `Fortune : 18 d. (Total dépensé : 4982 d.)`
   - `Encombrement : 9,5 / 12` (porté / maximum du personnage, virgule décimale).
6. **ARCHÉTYPE** : une ligne par compétence attribuée, triées par niveau décroissant, sans « : » (pour une clé `CUSTOM:...`, n'affiche que le nom après le dernier `:`), puis s'il reste des niveaux à attribuer :
   `Reste : 2 niveaux +1, 1 niveau +5, 2 niveaux +8.` (niveaux croissants, « niveau » au singulier si 1).

### 4.2 Code de référence (version desktop, à adapter)

```kotlin
class ExportVoyageurTxtUseCase(
    private val voyageurRepository: VoyageurRepository,
    private val adjectifBeaute: (Int) -> String?   // à fournir côté Android (beaute_3..beaute_16)
) {
    suspend operator fun invoke(voyageurId: Long): String? {
        val voyageur = voyageurRepository.charger(voyageurId) ?: return null
        return generateTxt(voyageur)
    }

    private fun formatVoieLabel(voieName: String): String {
        val name = voieName.lowercase().replaceFirstChar { it.uppercase() }
        val firstChar = name.firstOrNull()?.lowercaseChar() ?: ' '
        val prefix = if (firstChar in listOf('a', 'e', 'i', 'o', 'u', 'y', 'h')) "Voie d'" else "Voie de "
        return "$prefix$name"
    }

    private fun generateTxt(v: Voyageur): String {
        val sb = StringBuilder()
        val vide = "\u2014"

        fun section(title: String) {
            sb.append("\n\n").append(title).append("\n")
            sb.append("=".repeat(title.length)).append("\n")
        }

        val nom = v.nom.ifBlank { "Voyageur sans nom" }
        sb.append("FICHE DE VOYAGEUR : ").append(nom).append("\n")

        // CARACTÉRISTIQUES
        section("CARACTÉRISTIQUES")
        sb.append(String.format("%-25s  %s\n", "Sexe", if (v.sexe == Sexe.HOMME) "Homme" else "Femme"))
        sb.append(String.format("%-25s  %s\n", "Haut-rêvant", if (v.hautRevant) "Oui" else "Non"))
        sb.append(String.format("%-25s  %s\n", "Âge", v.age?.toString() ?: vide))
        sb.append(String.format("%-25s  %s\n", "Taille", v.tailleCm?.let { FormatPhysique.formatTailleCm(it) } ?: vide))
        sb.append(String.format("%-25s  %s\n", "Poids", v.poidsKg?.let { FormatPhysique.formatPoids(it) } ?: vide))
        sb.append(String.format("%-25s  %s\n", "Cheveux", v.cheveux.ifBlank { vide }))
        sb.append(String.format("%-25s  %s\n", "Yeux", v.yeux.ifBlank { vide }))
        val adj = adjectifBeaute(v.beaute)?.lowercase()
        sb.append(String.format("%-25s  %s\n", "Beauté", if (adj != null) "${v.beaute} ($adj)" else v.beaute.toString()))
        sb.append(String.format("%-25s  %s\n", "Latéralité", if (v.lateralite == Lateralite.DROITIER) "Droitier" else "Gaucher"))
        sb.append(String.format("%-25s  %s\n", "Heure de naissance", v.heureNaissance.label))
        sb.append(String.format("%-25s  %s\n\n", "Signes particuliers", v.signeParticulier.ifBlank { vide }))

        val caracs = v.caracteristiques
        listOf(
            "Taille" to caracs.taille, "Apparence" to caracs.apparence, "Constitution" to caracs.constitution,
            "Force" to caracs.force, "Agilité" to caracs.agilite, "Dextérité" to caracs.dexterite,
            "Vue" to caracs.vue, "Ouïe" to caracs.ouie, "Odo-Goût" to caracs.odoGout,
            "Volonté" to caracs.volonte, "Intellect" to caracs.intellect, "Empathie" to caracs.empathie,
            "Rêve" to caracs.reve, "Chance" to caracs.chance,
            "Mêlée" to caracs.melee, "Tir" to caracs.tir, "Lancer" to caracs.lancer, "Dérobée" to caracs.derobee
        ).forEach { (k, valeur) ->
            sb.append(String.format("%-25s  %d\n", k, valeur))
            if (k == "Chance") sb.append("\n")
        }

        val ptsRestantsCarac = v.pointsRestantsCaracteristiques
        if (ptsRestantsCarac > 0) sb.append(String.format("%-25s  %d\n\n", "Points restants", ptsRestantsCarac))
        else sb.append("\n")

        val bonusDomStr = if (caracs.bonusDommages > 0) "+${caracs.bonusDommages}" else caracs.bonusDommages.toString()
        listOf(
            "Vie" to caracs.pointsDeVie.toString(),
            "Endurance" to caracs.endurance.toString(),
            "SUST" to caracs.sustentation.toString(),
            "SC" to caracs.seuilConstitution.toString(),
            "Encombrement" to "%.1f".format(caracs.encombrement).replace('.', ','),
            "+Dom" to bonusDomStr
        ).forEach { (k, valeur) -> sb.append(String.format("%-25s  %s\n", k, valeur)) }

        // COMPÉTENCES
        section("COMPÉTENCES")
        FamilleCompetence.entries.forEach { famille ->
            if (famille == FamilleCompetence.DRACONIC && !v.hautRevant) return@forEach

            val compList = CatalogueCompetences.parFamille[famille] ?: emptyList()
            val isCombatOrTir = famille == FamilleCompetence.COMBAT_MELEE || famille == FamilleCompetence.TIR_LANCER
            val lignes = mutableListOf<Pair<String, String>>()

            if (famille == FamilleCompetence.COMBAT_MELEE) {
                listOf(v.troncCorps, v.troncArmes).forEach { tronc ->
                    tronc.membres.forEach { membre ->
                        val n = tronc.niveauPour(membre)
                        if (n > tronc.niveauBase) lignes.add(membre to (if (n > 0) "+$n" else n.toString()))
                    }
                }
            }

            if (famille == FamilleCompetence.DRACONIC) {
                VoieDraconic.entries.forEach { voie ->
                    val n = v.draconic.niveau(voie)
                    val nivStr = if (n > famille.base) (if (n > 0) "+$n" else n.toString()) else famille.base.toString()
                    lignes.add(voie.name.lowercase().replaceFirstChar { it.uppercase() } to nivStr)
                }
            } else {
                compList.forEach { comp ->
                    val niveau = v.competences[comp.nom] ?: comp.niveauBase
                    if (!isCombatOrTir || niveau > comp.niveauBase) {
                        val nivStr = if (niveau > comp.niveauBase) (if (niveau > 0) "+$niveau" else niveau.toString())
                                     else comp.niveauBase.toString()
                        lignes.add(comp.nom to nivStr)
                    }
                }
            }

            v.competences.filterKeys { it.startsWith("CUSTOM:${famille.name}:") }.forEach { (key, niveau) ->
                val nomCustom = key.split(":").last()
                if (!isCombatOrTir || niveau > famille.base) {
                    val nivStr = if (niveau > famille.base) (if (niveau > 0) "+$niveau" else niveau.toString())
                                 else famille.base.toString()
                    lignes.add("$nomCustom (Personnalisée)" to nivStr)
                }
            }

            if (!isCombatOrTir || lignes.isNotEmpty()) {
                val familleNom = when (famille) {
                    FamilleCompetence.GENERALE -> "Générales"
                    FamilleCompetence.PARTICULIERE -> "Particulières"
                    FamilleCompetence.COMBAT_MELEE -> "Combat Mêlée"
                    FamilleCompetence.TIR_LANCER -> "Tir & Lancer"
                    FamilleCompetence.SPECIALISEE -> "Spécialisées"
                    FamilleCompetence.CONNAISSANCE -> "Connaissances"
                    FamilleCompetence.DRACONIC -> "Draconic"
                }
                sb.append("\n[$familleNom]\n")
                lignes.forEach { (n, niv) -> sb.append(String.format("  %-30s  %s\n", n, niv)) }
            }
        }

        val ptsRestantsComp = v.calculerPointsRestantsCompetences()
        if (ptsRestantsComp > 0) sb.append(String.format("%-30s  %d\n", "Points restants", ptsRestantsComp))

        // SORTS
        if (v.hautRevant) {
            section("SORTS")
            if (v.sorts.isEmpty()) {
                sb.append("Aucun sort connu.\n")
            } else {
                val sortsParVoie = v.sorts.groupBy { it.voie }
                VoieDraconic.entries.forEach { voie ->
                    val sortsVoie = sortsParVoie[voie] ?: emptyList()
                    if (sortsVoie.isNotEmpty()) {
                        sb.append("\n${formatVoieLabel(voie.name)} :\n")
                        sortsVoie.forEach { sort ->
                            sb.append(String.format("  - %s (Coût : %d pts)\n", sort.nom, sort.coutPaye))
                        }
                    }
                }
            }
        }

        // ÉQUIPEMENT
        section("ÉQUIPEMENT")
        if (v.equipement.isEmpty()) {
            sb.append("Aucun objet possédé.\n")
        } else {
            sb.append(String.format("  %-35s  %-8s  %-12s  %-12s\n", "Objet", "Quantité", "Prix", "Encombrement"))
            sb.append("  " + "-".repeat(75) + "\n")
            var totalPrix = 0
            var totalEnc = 0f
            v.equipement.forEach { obj ->
                totalPrix += obj.prixTotal
                totalEnc += obj.encombrementTotal
                sb.append(String.format("  %-35s  %-8d  %-12s  %.1f\n", obj.nom, obj.quantite, "${obj.prixTotal} d.", obj.encombrementTotal))
            }
            sb.append("  " + "-".repeat(75) + "\n")
            sb.append(String.format("Fortune : %d d. (Total dépensé : %d d.)\n", v.fortune, totalPrix))
            val encPorte = "%.1f".format(totalEnc).replace('.', ',')
            val encMax = "%.1f".format(caracs.encombrement).replace('.', ',')
            sb.append(String.format("Encombrement : %s / %s\n", encPorte, encMax))
        }

        // ARCHÉTYPE
        section("ARCHÉTYPE")
        if (v.archetype.niveaux.isEmpty()) {
            sb.append("Aucun niveau d'archétype attribué.\n")
        } else {
            v.archetype.niveaux.entries.sortedByDescending { it.value }.forEach { (cle, niv) ->
                val nomAffiche = if (cle.startsWith("CUSTOM:")) cle.substringAfterLast(":") else cle
                sb.append(String.format("%-30s  +%d\n", nomAffiche, niv))
            }
        }
        val restants = v.archetype.calculerQuantitesRestantes().filter { it.value > 0 }.toSortedMap()
        if (restants.isNotEmpty()) {
            val parts = restants.map { (niveau, count) ->
                "$count ${if (count == 1) "niveau" else "niveaux"} ${if (niveau > 0) "+$niveau" else niveau.toString()}"
            }
            sb.append("Reste : ").append(parts.joinToString(", ")).append(".\n")
        }

        return sb.toString()
    }
}
```

## 5. Écran Compétences

### 5.1 Niveaux : astérisque d'archétype et alignement

Dans `CompetenceRow` :
- ajoute un paramètre `niveauArchetypeAtteint: Boolean = false` ;
- affiche le niveau en **deux textes** pour aligner les signes et les chiffres, y compris pour `0` qui n'a pas de signe :

```kotlin
val signe = when { niveauActuel > 0 -> "+"; niveauActuel < 0 -> "-"; else -> "" }
val nombre = kotlin.math.abs(niveauActuel).toString() + if (niveauArchetypeAtteint) "*" else ""
val couleurNiveau = when {
    isVerrouille -> Color.DarkGray
    atBorne || isForceRed -> Color.Red
    niveauActuel == niveauBase -> Color.Black
    else -> VoyageurColors.ValeurCaracteristique
}

Box(modifier = Modifier.weight(0.15f), contentAlignment = Alignment.CenterStart) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.wrapContentWidth()
            /* + les modificateurs de clic actuels du niveau */
    ) {
        Text(text = signe, modifier = Modifier.width(12.dp), textAlign = TextAlign.Center,
             fontFamily = FontFamily.Serif, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = couleurNiveau)
        Text(text = nombre, textAlign = TextAlign.Start,
             fontFamily = FontFamily.Serif, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = couleurNiveau)
    }
}
```

- La boîte de saisie du niveau garde la valeur numérique, sans astérisque.
- Dans `CompetencesScreen`, à l'appel de `CompetenceRow` :
  `niveauArchetypeAtteint = uiState.niveauxArchetype[item.customKey ?: item.competence.nom]?.let { it == item.niveauActuel } == true`

### 5.2 Aide contextuelle : mentions en gras

- Dans `AideComposables.kt`, ajoute `mentions: List<String> = emptyList()` à `InfoAideContent` et à `AideBottomSheet` (qui le transmet). Sous la description, affiche chaque mention dans un `Text` séparé, même style que la description (SansSerif, 13.sp, lineHeight 18.sp, noir) mais en `FontWeight.Bold`, sans espace supplémentaire.
- Dans `CompetencesScreen` (zone d'aide fixe **et** `AideBottomSheet`), n'ajoute plus de texte à la description. Construis une liste de mentions, selon les mêmes conditions qu'aujourd'hui :
  - `"* Niveau d'archétype atteint"` si le niveau actuel égale le niveau d'archétype ;
  - `stringResource(R.string.sorts_voie_verrouillee)` si la voie de Draconic est verrouillée par des sorts.
- Il n'y a plus de ligne vide entre la description et les mentions.

### 5.3 Bas de l'écran (zone d'aide et zone d'info)

- Le bandeau des points (« Points de sorts / Points restants ») ne doit plus être superposé à la liste (`align(Alignment.BottomEnd)` + `padding(bottom = 40.dp)`). Structure : `Column` avec les onglets, puis le `HorizontalPager` en `Modifier.weight(1f).clipToBounds()`, puis le bandeau en dernier élément.
- Le bandeau garde un fond semi-transparent `VoyageurColors.ParcheminBase.copy(alpha = 0.3f)`. Grâce au `clipToBounds()`, les éléments de la liste disparaissent à sa limite au lieu de passer derrière.
- Zone d'aide fixe en bas de l'onglet (mode large) : hauteur `125.dp` au lieu de `120.dp`, contenu défilable (`verticalScroll`), `padding(end = 12.dp)`.
- Applique la même structure (bandeau non superposé, `clipToBounds()`, fond semi-transparent) aux écrans **Sorts** et **Équipement**.

## 6. Écran Archétype

### 6.1 Tableau Niveau / Nombre resserré, avec une colonne pour la flèche

- La colonne de gauche n'a plus de largeur fixe (elle prend la largeur de son contenu), avec `padding(top = 8.dp, start = 8.dp, end = 4.dp)`.
- En-tête et lignes utilisent les mêmes 3 colonnes de largeur fixe (`Row` sans `fillMaxWidth` ni `SpaceBetween`) :
  1. flèche : `Box(Modifier.width(18.dp), contentAlignment = Alignment.CenterStart)`, vide dans l'en-tête ; dans une ligne sélectionnée : `Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = Color.Red, modifier = Modifier.size(16.dp))` ; la place reste réservée sinon ;
  2. niveau : `Box(Modifier.width(48.dp), contentAlignment = Alignment.Center)` avec « Niveau » ou `"+${item.niveau}"` ;
  3. nombre : `Box(Modifier.width(54.dp), contentAlignment = Alignment.Center)` avec « Nombre » ou `item.restant`.
- En-têtes : 13.sp, gras, `maxLines = 1`, `softWrap = false`. Lignes : 14.sp, gras et rouge si sélectionnées, estompées si épuisées.
- Supprime l'ancien `append("▶ ")` dans le texte du niveau.
- Trait sous l'en-tête : `HorizontalDivider(modifier = Modifier.width(120.dp))`.
- Séparateur vertical entre les deux tableaux : `padding(horizontal = 12.dp, vertical = 16.dp)`. La liste de droite garde `weight(1f)` et récupère la place libérée.

### 6.2 Niveau actuel entre parenthèses après le nom

Dans `CompetenceArchetypeRow`, remplace le `Text` du nom par :

```kotlin
Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
    Text(
        text = comp.nom,
        /* police, taille, couleur et gras inchangés */
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f, fill = false)
    )
    if (comp.niveauActuel != comp.niveauBase) {
        val niv = if (comp.niveauActuel > 0) "+${comp.niveauActuel}" else comp.niveauActuel.toString()
        Text(
            text = "($niv)",
            modifier = Modifier.padding(start = 6.dp),
            fontFamily = FontFamily.Serif,
            fontSize = 13.sp,
            fontWeight = FontWeight.Normal,   // jamais en gras
            color = if (comp.estGrise) VoyageurColors.CompetenceGrisee else VoyageurColors.NomCaracteristique
        )
    }
}
```

Le niveau entre parenthèses se décale naturellement quand le nom passe en gras. La colonne de droite (niveau d'archétype) ne change pas.

## 7. Boîtes de dialogue de saisie

### 7.1 « OK » devient « Valider »

Partout, remplace `stringResource(R.string.ok)` par `stringResource(R.string.valider)` (crée `<string name="valider">Valider</string>` si besoin), puis supprime la chaîne `ok` si elle n'est plus utilisée.

### 7.2 Validation au clavier

Pour chaque champ de saisie dans une boîte de dialogue (valeur d'une caractéristique, niveau d'une compétence, nom du personnage, âge, taille, poids, cheveux, yeux, signes particuliers, nom de compétence personnalisée, à l'ajout et au renommage) :
- `singleLine = true` ;
- extrais l'action du bouton « Valider » dans une `val valider = { ... }` appelée par le bouton et par le clavier ;
- `keyboardOptions = KeyboardOptions(..., imeAction = ImeAction.Done)` en gardant le `keyboardType` et la `capitalization` existants, et `keyboardActions = KeyboardActions(onDone = { valider() })`.

### 7.3 Filtre de saisie numérique

- `SaisieNumerique` reçoit un paramètre `autoriserSigne: Boolean = false`. Dans `onValueChange`, n'accepte la nouvelle valeur que si tous ses caractères sont des chiffres, ou des chiffres, `+` et `-` si `autoriserSigne = true`. Sinon, la frappe est ignorée.
- Compétences (`CompetenceRow`) : `autoriserSigne = true`. Caractéristiques : chiffres seulement. Âge, taille et poids (`SectionDescription`) : chiffres seulement. Champs texte : aucun filtre.
- **Clavier Android** : avec `KeyboardType.Number`, beaucoup de claviers n'affichent pas le signe `-`. Pour les compétences (niveaux négatifs), utilise un type de clavier qui propose `+` et `-` (par exemple `KeyboardType.Phone`, ou `KeyboardType.Text`), en gardant le filtre ci-dessus.

### 7.4 Couleur des champs

Les champs de saisie (cadre, libellé, curseur) prennent la couleur du titre des dialogues, `VoyageurColors.DialogText` (`#6A5244`), au lieu du blanc :
- `OutlinedTextField` : `focusedBorderColor`, `unfocusedBorderColor`, `focusedLabelColor`, `unfocusedLabelColor`, `cursorColor` ;
- `TextField` : `focusedIndicatorColor`, `unfocusedIndicatorColor`, `cursorColor` ;
- texte saisi en noir, fond transparent ;
- retire les `color = Color.White` forcés sur les libellés des champs (dialogues des compétences personnalisées).

---

## Vérifications finales

1. Le projet compile et l'app démarre.
2. Écran Sorts avec une compétence personnalisée : les points restants sont identiques à ceux de l'écran Compétences.
3. Export PDF : Vie et Endurance sont remplies.
4. Écran Sauvegarde : 3 boutons couleur `#6A5244`, libellés sur deux lignes et centrés, titre = nom du personnage ; l'export TXT produit un fichier conforme à la section 4.
5. Compétences : `+2*` quand le niveau égale le niveau d'archétype, signes et chiffres alignés (y compris `0`), mentions en gras dans l'aide, rien ne passe derrière le bandeau.
6. Archétype : tableau resserré avec la flèche rouge dans sa propre colonne, niveaux actuels entre parenthèses.
7. Dialogues : bouton « Valider », la touche Entrée / OK du clavier valide, filtres de saisie respectés, champs couleur `#6A5244`.
