# Spec technique — Export PDF fiche Voyageur
## Remplissage complet des champs `fiche.pdf`

**Version** : 1.0
**Projet** : Voyageur — Fiche de personnage Rêve de Dragon

---

## Contexte

Le Use Case `ExportVoyageurPdfUseCase` utilise iText pour remplir les champs du formulaire `fiche.pdf` (assets). Cette spec décrit le mapping complet entre les données du modèle `Voyageur` et les champs PDF, ainsi que les règles de transformation spécifiques.

---

## Mapping complet

### Description personnelle

| Info | Champ PDF | Source | Transformation |
|------|-----------|--------|----------------|
| Nom du voyageur | `Text16` | `voyageur.nom` | Aucune |
| Âge | `1` | `voyageur.age` | `.toString()` ou vide si null |
| Sexe | `2` | `voyageur.sexe` | `"Homme"` / `"Femme"` |
| Taille physique | `3` | `voyageur.tailleCm` | `FormatPhysique.formatTailleCm(it)` ex. `"1,75 m"` |
| Poids | `4` | `voyageur.poidsKg` | `FormatPhysique.formatPoids(it)` ex. `"75 kg"` |
| Couleur cheveux | `5` | `voyageur.cheveux` | Aucune |
| Couleur yeux | `6` | `voyageur.yeux` | Aucune |
| Heure de naissance (label) | `8` | `voyageur.heureNaissance.label` | ex. `"Le Vaisseau"` |
| Heure de naissance (n°) | `9` | `voyageur.heureNaissance.symbole` | ex. `"a"` |
| Signes particuliers (1) | `10` | `voyageur.signeParticulier` | Voir règle de découpage ci-dessous |
| Signes particuliers (2) | `11` | `voyageur.signeParticulier` | Suite du texte si trop long |
| Beauté | `7` | `voyageur.beaute` | `.toString()` |

### Règle de découpage des signes particuliers

Le texte est découpé au niveau du dernier espace avant le caractère 60 (limite estimée par ligne). Si le texte fait 60 caractères ou moins, tout va dans le champ 10, le champ 11 est vide. Sinon, chercher le dernier espace avant la position 60 et couper là.

```kotlin
private fun decouperSignesParticuliers(texte: String): Pair<String, String> {
    if (texte.length <= 60) return texte to ""
    val coupure = texte.lastIndexOf(' ', 60).takeIf { it > 0 } ?: 60
    return texte.substring(0, coupure).trim() to texte.substring(coupure).trim()
}
```

---

### Caractéristiques principales

| Caractéristique | Champ PDF | Source |
|----------------|-----------|--------|
| TAILLE | `12` | `caracs.taille` |
| APPARENCE | `13` | `caracs.apparence` |
| CONSTITUTION | `15` | `caracs.constitution` |
| FORCE | `17` | `caracs.force` |
| AGILITÉ | `19` | `caracs.agilite` |
| DEXTÉRITÉ | `21` | `caracs.dexterite` |
| VUE | `23` | `caracs.vue` |
| OUÏE | `25` | `caracs.ouie` |
| ODO-GOÛT | `27` | `caracs.odoGout` |
| VOLONTÉ | `29` | `caracs.volonte` |
| INTELLECT | `31` | `caracs.intellect` |
| EMPATHIE | `33` | `caracs.empathie` |
| RÊVE | `35` | `caracs.reve` |
| CHANCE | `37` | `caracs.chance` |

### Caractéristiques dérivées

| Dérivée | Champ PDF | Calcul |
|---------|-----------|--------|
| Mêlée | `39` | `caracs.melee` (extension existante) |
| Tir | `40` | `caracs.tir` |
| Lancer | `41` | `caracs.lancer` |
| Dérobée | `42` | `caracs.derobee` |

### Points et seuils

| Seuil | Champ PDF | Calcul |
|-------|-----------|--------|
| Sustentation | `145` | `caracs.sust` |
| Seuil Constitution | `146` | `caracs.sc` |
| Encombrement | `147` | `caracs.encombrement` (format `"%.1f"`) |
| Bonus Dommages | `148` | `caracs.bonusDom` (avec signe : `"+1"` ou `"-1"`) |

---

### Compétences générales

| Compétence | Champ PDF |
|-----------|-----------|
| Bricolage | `45` |
| Chant | `49` |
| Course | `53` |
| Cuisine | `57` |
| Danse | `61` |
| Dessin | `65` |
| Discrétion | `69` |
| Escalade | `73` |
| Saut | `77` |
| Séduction | `81` |
| Vigilance | `85` |

### Compétences particulières

| Compétence | Champ PDF |
|-----------|-----------|
| Charpenterie | `47` |
| Comédie | `51` |
| Commerce | `55` |
| Équitation | `59` |
| Maçonnerie | `63` |
| Musique | `67` |
| Pickpocket | `71` |
| Survie en Cité | `75` |
| Survie en Extérieur | `79` |
| Survie en Désert | `83` |
| Survie en Forêt | `87` |
| Survie en Glaces | `89` |
| Survie en Marais | `91` |
| Survie en Montagne | `93` |
| Survie en Sous-sol | `95` |
| Travestissement | `97` |

### Compétences spécialisées

| Compétence | Champ PDF |
|-----------|-----------|
| Acrobatie | `99` |
| Chirurgie | `101` |
| Jeu | `103` |
| Jonglerie | `105` |
| Maroquinerie | `107` |
| Métallurgie | `109` |
| Natation | `111` |
| Navigation | `113` |
| Orfèvrerie | `115` |
| Serrurerie | `117` |

### Connaissances

| Compétence | Champ PDF |
|-----------|-----------|
| Alchimie | `119` |
| Astrologie | `121` |
| Botanique | `123` |
| Écriture | `125` |
| Légendes | `127` |
| Médecine | `129` |
| Zoologie | `131` |

### Draconic

| Voie | Champ PDF | Source |
|------|-----------|--------|
| Oniros | `133` | `voyageur.draconic.oniros` |
| Hypnos | `139` | `voyageur.draconic.hypnos` |
| Narcos | `136` | `voyageur.draconic.narcos` |
| Thanatos | `142` | `voyageur.draconic.thanatos` |

### Combat mêlée — Troncs

| Compétence | Champ PDF | Source |
|-----------|-----------|--------|
| Corps à corps | `178` | `voyageur.troncCorps.niveauPour("Corps à corps")` |
| Dague de mêlée | `182` | `voyageur.troncCorps.niveauPour("Dague de mêlée")` |
| Esquive | `186` | `voyageur.troncCorps.niveauPour("Esquive")` |

### Autres compétences de combat (4 meilleures)

Voir règle ci-dessous.

| Champ | PDF |
|-------|-----|
| Nom comp 1 | `174` |
| Niveau comp 1 | `190` |
| Nom comp 2 | `175` |
| Niveau comp 2 | `194` |
| Nom comp 3 | `176` |
| Niveau comp 3 | `198` |
| Nom comp 4 | `177` |
| Niveau comp 4 | `202` |

---

## Règle — Autres compétences de combat

Sélectionner les **4 meilleures** compétences parmi :
- Les membres de `TroncArmes` (Épée à une main, Épée à deux mains, Hache à une main, Hache à deux mains, Masse à une main, Masse à deux mains, Lance)
- Les compétences de mêlée indépendantes (Bouclier, Fléau, Arme d'hast)
- Les compétences Tir et Lancer (Arbalète, Arc, Fronde, Dague de jet, Javelot, Fouet)

**Exclues** : Corps à corps, Dague de mêlée, Esquive (déjà dans les champs dédiés).

Le tri est par niveau décroissant. En cas d'égalité, l'ordre alphabétique départage.

Si moins de 4 compétences ont un niveau supérieur à la base (-6 ou -8), les champs restants sont laissés vides.

```kotlin
private fun meilleuresCompetencesCombat(voyageur: Voyageur): List<Pair<String, Int>> {
    val exclues = setOf("Corps à corps", "Dague de mêlée", "Esquive")

    // Membres TroncArmes
    val troncArmes = voyageur.troncArmes.membres.mapNotNull { nom ->
        val niveau = voyageur.troncArmes.niveauPour(nom)
        if (nom !in exclues) nom to niveau else null
    }

    // Indépendantes mêlée
    val independantes = CatalogueCompetences.parFamille[FamilleCompetence.COMBAT_MELEE]
        ?.filter { it.appartientAuTronc == null && it.nom !in exclues }
        ?.map { it.nom to (voyageur.competences[it.nom] ?: it.niveauBase) }
        ?: emptyList()

    // Tir et Lancer
    val tirLancer = CatalogueCompetences.parFamille[FamilleCompetence.TIR_LANCER]
        ?.map { it.nom to (voyageur.competences[it.nom] ?: it.niveauBase) }
        ?: emptyList()

    return (troncArmes + independantes + tirLancer)
        .sortedWith(compareByDescending<Pair<String, Int>> { it.second }.thenBy { it.first })
        .take(4)
}
```

---

## Valeur des compétences dans le PDF

Pour toutes les compétences (générales, particulières, spécialisées, connaissances) :

```kotlin
private fun niveauCompetence(nom: String, voyageur: Voyageur): String {
    val comp = CatalogueCompetences.toutes.find { it.nom == nom } ?: return ""
    val niveau = voyageur.competences[nom] ?: comp.niveauBase
    return if (niveau >= 0) "+$niveau" else niveau.toString()
}
```

Les niveaux négatifs s'affichent avec leur signe (`-4`, `-8`). Les niveaux positifs avec `+` (`+1`, `+3`).

---

## Implémentation complète du Use Case

```kotlin
class ExportVoyageurPdfUseCase @Inject constructor(
    private val voyageurRepository: VoyageurRepository,
    @ApplicationContext private val context: Context
) {
    suspend operator fun invoke(voyageurId: Long): ByteArray? {
        val voyageur = voyageurRepository.charger(voyageurId) ?: return null
        val caracs   = voyageur.caracteristiques

        return try {
            val reader  = PdfReader(context.assets.open("fiche.pdf"))
            val output  = ByteArrayOutputStream()
            val stamper = PdfStamper(reader, output)
            val form    = stamper.acroFields

            // ── Description ─────────────────────────────────────────
            form.setField("Text16", voyageur.nom)
            form.setField("1", voyageur.age?.toString() ?: "")
            form.setField("2", if (voyageur.sexe == Sexe.HOMME) "Homme" else "Femme")
            form.setField("3", voyageur.tailleCm?.let { FormatPhysique.formatTailleCm(it) } ?: "")
            form.setField("4", voyageur.poidsKg?.let { FormatPhysique.formatPoids(it) } ?: "")
            form.setField("5", voyageur.cheveux)
            form.setField("6", voyageur.yeux)
            form.setField("7", voyageur.beaute.toString())
            form.setField("8", voyageur.heureNaissance.label)
            form.setField("9", voyageur.heureNaissance.symbole.toString())

            val (signes1, signes2) = decouperSignesParticuliers(voyageur.signeParticulier)
            form.setField("10", signes1)
            form.setField("11", signes2)

            // ── Caractéristiques principales ─────────────────────────
            form.setField("12", caracs.taille.toString())
            form.setField("13", caracs.apparence.toString())
            form.setField("15", caracs.constitution.toString())
            form.setField("17", caracs.force.toString())
            form.setField("19", caracs.agilite.toString())
            form.setField("21", caracs.dexterite.toString())
            form.setField("23", caracs.vue.toString())
            form.setField("25", caracs.ouie.toString())
            form.setField("27", caracs.odoGout.toString())
            form.setField("29", caracs.volonte.toString())
            form.setField("31", caracs.intellect.toString())
            form.setField("33", caracs.empathie.toString())
            form.setField("35", caracs.reve.toString())
            form.setField("37", caracs.chance.toString())

            // ── Caractéristiques dérivées ────────────────────────────
            form.setField("39", caracs.melee.toString())
            form.setField("40", caracs.tir.toString())
            form.setField("41", caracs.lancer.toString())
            form.setField("42", caracs.derobee.toString())

            // ── Points et seuils ─────────────────────────────────────
            form.setField("145", caracs.sust.toString())
            form.setField("146", caracs.sc.toString())
            form.setField("147", "%.1f".format(caracs.encombrement))
            val bonusDom = caracs.bonusDom
            form.setField("148", if (bonusDom >= 0) "+$bonusDom" else bonusDom.toString())

            // ── Compétences — helper ─────────────────────────────────
            fun comp(nom: String) = niveauCompetence(nom, voyageur)

            // Générales
            form.setField("45", comp("Bricolage"))
            form.setField("49", comp("Chant"))
            form.setField("53", comp("Course"))
            form.setField("57", comp("Cuisine"))
            form.setField("61", comp("Danse"))
            form.setField("65", comp("Dessin"))
            form.setField("69", comp("Discrétion"))
            form.setField("73", comp("Escalade"))
            form.setField("77", comp("Saut"))
            form.setField("81", comp("Séduction"))
            form.setField("85", comp("Vigilance"))

            // Particulières
            form.setField("47", comp("Charpenterie"))
            form.setField("51", comp("Comédie"))
            form.setField("55", comp("Commerce"))
            form.setField("59", comp("Équitation"))
            form.setField("63", comp("Maçonnerie"))
            form.setField("67", comp("Musique"))
            form.setField("71", comp("Pickpocket"))
            form.setField("75", comp("Survie en Cité"))
            form.setField("79", comp("Survie en extérieur"))
            form.setField("83", comp("Survie en désert"))
            form.setField("87", comp("Survie en forêt"))
            form.setField("89", comp("Survie en glaces"))
            form.setField("91", comp("Survie en marais"))
            form.setField("93", comp("Survie en montagne"))
            form.setField("95", comp("Survie en sous-sol"))
            form.setField("97", comp("Travestissement"))

            // Spécialisées
            form.setField("99",  comp("Acrobatie"))
            form.setField("101", comp("Chirurgie"))
            form.setField("103", comp("Jeu"))
            form.setField("105", comp("Jonglerie"))
            form.setField("107", comp("Maroquinerie"))
            form.setField("109", comp("Métallurgie"))
            form.setField("111", comp("Natation"))
            form.setField("113", comp("Navigation"))
            form.setField("115", comp("Orfèvrerie"))
            form.setField("117", comp("Serrurerie"))

            // Connaissances
            form.setField("119", comp("Alchimie"))
            form.setField("121", comp("Astrologie"))
            form.setField("123", comp("Botanique"))
            form.setField("125", comp("Écriture"))
            form.setField("127", comp("Légendes"))
            form.setField("129", comp("Médecine"))
            form.setField("131", comp("Zoologie"))

            // ── Draconic ─────────────────────────────────────────────
            fun draconic(niveau: Int) = if (niveau >= 0) "+$niveau" else niveau.toString()
            form.setField("133", draconic(voyageur.draconic.oniros))
            form.setField("139", draconic(voyageur.draconic.hypnos))
            form.setField("136", draconic(voyageur.draconic.narcos))
            form.setField("142", draconic(voyageur.draconic.thanatos))

            // ── Tronc Corps ──────────────────────────────────────────
            fun troncNiveau(tronc: Tronc, nom: String) =
                tronc.niveauPour(nom).let { if (it >= 0) "+$it" else it.toString() }

            form.setField("178", troncNiveau(voyageur.troncCorps, "Corps à corps"))
            form.setField("182", troncNiveau(voyageur.troncCorps, "Dague de mêlée"))
            form.setField("186", troncNiveau(voyageur.troncCorps, "Esquive"))

            // ── 4 meilleures autres compétences de combat ────────────
            val meilleures = meilleuresCompetencesCombat(voyageur)
            val champNoms   = listOf("174", "175", "176", "177")
            val champNiveaux = listOf("190", "194", "198", "202")
            meilleures.forEachIndexed { index, (nom, niveau) ->
                form.setField(champNoms[index], nom)
                form.setField(champNiveaux[index],
                    if (niveau >= 0) "+$niveau" else niveau.toString())
            }

            stamper.setFormFlattening(true)
            stamper.close()
            reader.close()

            output.toByteArray()
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    private fun niveauCompetence(nom: String, voyageur: Voyageur): String {
        val comp   = CatalogueCompetences.toutes.find { it.nom == nom } ?: return ""
        val niveau = voyageur.competences[nom] ?: comp.niveauBase
        return if (niveau >= 0) "+$niveau" else niveau.toString()
    }

    private fun decouperSignesParticuliers(texte: String): Pair<String, String> {
        if (texte.length <= 60) return texte to ""
        val coupure = texte.lastIndexOf(' ', 60).takeIf { it > 0 } ?: 60
        return texte.substring(0, coupure).trim() to texte.substring(coupure).trim()
    }

    private fun meilleuresCompetencesCombat(voyageur: Voyageur): List<Pair<String, Int>> {
        val exclues = setOf("Corps à corps", "Dague de mêlée", "Esquive")

        val troncArmes = voyageur.troncArmes.membres
            .filter { it !in exclues }
            .map { it to voyageur.troncArmes.niveauPour(it) }

        val independantes = CatalogueCompetences.parFamille[FamilleCompetence.COMBAT_MELEE]
            ?.filter { it.appartientAuTronc == null && it.nom !in exclues }
            ?.map { it.nom to (voyageur.competences[it.nom] ?: it.niveauBase) }
            ?: emptyList()

        val tirLancer = CatalogueCompetences.parFamille[FamilleCompetence.TIR_LANCER]
            ?.map { it.nom to (voyageur.competences[it.nom] ?: it.niveauBase) }
            ?: emptyList()

        return (troncArmes + independantes + tirLancer)
            .sortedWith(compareByDescending<Pair<String, Int>> { it.second }.thenBy { it.first })
            .take(4)
    }
}
```

---

## Fichiers à modifier

| Action | Fichier | Notes |
|--------|---------|-------|
| Modifier | `ExportVoyageurPdfUseCase.kt` | Remplacer les 5 champs par l'implémentation complète |
| Modifier | `CatalogueCompetences.kt` | Ajouter "Survie en Cité" dans PARTICULIERE |
| Remplacer | `app/src/main/assets/fiche.pdf` | Nouveau fichier fourni par le développeur |
