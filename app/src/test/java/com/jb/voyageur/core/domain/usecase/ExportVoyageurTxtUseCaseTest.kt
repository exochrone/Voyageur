package com.jb.voyageur.core.domain.usecase

import android.content.Context
import com.google.common.truth.Truth.assertThat
import com.jb.voyageur.core.domain.model.*
import com.jb.voyageur.core.domain.repository.VoyageurRepository
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Test

class ExportVoyageurTxtUseCaseTest {

    private val repository = mockk<VoyageurRepository>()
    private val context = mockk<Context>(relaxed = true)
    private val useCase = ExportVoyageurTxtUseCase(repository, context)

    @Test
    fun `invoke returns null when voyageur not found`() = runTest {
        coEvery { repository.charger(1L) } returns null
        val result = useCase(1L)
        assertThat(result).isNull()
    }

    @Test
    fun `invoke generates correct text export with elision for haut-revant`() = runTest {
        val voyageur = Voyageur(
            id = 1L,
            nom = "Hax",
            hautRevant = true,
            sorts = listOf(
                SortAchete("Sommeil", VoieDraconic.ONIROS, 10),
                SortAchete("Lévitation", VoieDraconic.NARCOS, 15)
            )
        )
        coEvery { repository.charger(1L) } returns voyageur
        every { context.getString(any()) } returns "commun"

        val result = useCase(1L)
        assertThat(result).isNotNull()
        assertThat(result).contains("FICHE DE VOYAGEUR : Hax")
        assertThat(result).contains("CARACTÉRISTIQUES")
        assertThat(result).contains("COMPÉTENCES")
        assertThat(result).contains("SORTS")
        assertThat(result).contains("Voie d'Oniros")
        assertThat(result).contains("Voie de Narcos")
    }
}
