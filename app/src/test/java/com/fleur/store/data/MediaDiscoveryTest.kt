package com.fleur.store.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaDiscoveryTest {
    private fun repo(name: String) = Repo(
        id = 1,
        owner = "fleurdeur",
        name = name,
        description = "",
        topics = emptyList(),
        language = "Kotlin",
        license = "MIT",
        sizeKb = 1,
        updatedAt = "",
        pushedAt = "",
        stars = 1,
        forks = 0,
        watchers = 0,
        openIssues = 0,
        archived = false,
        fork = false,
        htmlUrl = "",
        defaultBranch = "main",
        homepage = null,
        avatarUrl = "",
    )

    @Test
    fun `readme icon wins and screenshots are ignored`() {
        val readme = """
            <div align="center">
              <img src="docs/schnitt-icon.png" alt="Schnitt app icon" width="190" />
              <img src="docs/schnitt-banner.png" alt="Schnitt banner" />
            </div>
            <img src="docs/screenshots/home.png" alt="Home screen" />
            <img src="https://img.shields.io/github/v/release/fleurdeur/Schnitt" alt="Latest release" />
        """.trimIndent()
        val media = MediaDiscovery.discover(
            repo("Schnitt"),
            readme,
            listOf(
                "docs/schnitt-icon.png",
                "docs/schnitt-banner.png",
                "docs/screenshots/home.png",
                "docs/ICON_SOURCES.md",
            ),
        )
        assertTrue(media.iconUrl.orEmpty().endsWith("/docs/schnitt-icon.png"))
        assertTrue(media.featureUrl.orEmpty().endsWith("/docs/schnitt-banner.png"))
        assertEquals(1, media.screenshots.size)
        assertTrue(media.screenshots.first().endsWith("/docs/screenshots/home.png"))
    }

    @Test
    fun `source tree finds an app icon and launcher icon`() {
        val media = MediaDiscovery.discover(
            repo("Rift"),
            null,
            listOf(
                "assets/icon.png",
                "android/res/mipmap-xxxhdpi/ic_launcher.png",
                "docs/screenshots/player.png",
            ),
        )
        assertTrue(media.iconUrl.orEmpty().endsWith("/ic_launcher.png"))
        assertEquals(1, media.screenshots.size)
    }

    @Test
    fun `svg icon from docs is supported`() {
        val readme = """<img src="docs/library-icon.svg" alt="The Great Library of Arts icon" />"""
        val media = MediaDiscovery.discover(repo("The-Library-Of-Arts"), readme, listOf("docs/library-icon.svg"))
        assertTrue(media.iconUrl.orEmpty().endsWith("/docs/library-icon.svg"))
    }

    @Test
    fun `reference style README icon is resolved`() {
        val readme = """
            ![Sonata icon][logo]

            [logo]: docs/sonata-logo.png
        """.trimIndent()
        val media = MediaDiscovery.discover(repo("Sonata"), readme, listOf("docs/sonata-logo.png"))
        assertTrue(media.iconUrl.orEmpty().endsWith("/docs/sonata-logo.png"))
    }

    @Test
    fun `banner is not used as an icon`() {
        val readme = """
            <img src="docs/banner.png" alt="VANTA — Android tuning console" />
            <img src="docs/screenshots/01-console.png" alt="Console screen" />
        """.trimIndent()
        val media = MediaDiscovery.discover(repo("Vanta"), readme, listOf("docs/banner.png", "docs/screenshots/01-console.png"))
        assertNull(media.iconUrl)
        assertTrue(media.featureUrl.orEmpty().endsWith("/docs/banner.png"))
    }
}