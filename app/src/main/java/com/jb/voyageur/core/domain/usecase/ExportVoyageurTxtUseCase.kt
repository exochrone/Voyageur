package com.jb.voyageur.core.domain.usecase

import android.content.Context
import com.jb.voyageur.R
import com.jb.voyageur.core.domain.model.*
import com.jb.voyageur.core.domain.repository.VoyageurRepository
import com.jb.voyageur.core.ui.util.FormatPhysique
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

class ExportVoyageurTxtUseCase @Inject constructor(
    private val voyageurRepository: VoyageurRepository,
    @ApplicationContext private val context: Context
) {
    suspend operator fun invoke(voyageurId: Long): String? {
        val voyageur = voyageurRepository.charger(voyageurId) ?: return null
        return generateTxt(voyageur)
    }

    private fun adjectifBeaute(beaute: Int): String? {
        val resId = when (beaute) {
            3 -> R.string.beaute_3
            4 -> R.string.beaute_4
            5 -> R.string.beaute_5
            6 -> R.string.beaute_6
            7 -> R.string.beaute_7
            8 -> R.string.beaute_8
            9 -> R.string.beaute_9
            10 -> R.string.beaute_10
            11 -> R.string.beaute_11
            12 -> R.string.beaute_12
            13 -> R.string.beaute_13
            14 -> R.string.beaute_14
            15 -> R.string.beaute_15
            16 -> R.string.beaute_16
            else -> return null
        }
        return try { context.getString(resId) } catch (e: Exception) { null }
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
