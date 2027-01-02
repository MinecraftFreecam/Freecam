package net.xolt.freecam.features

import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import net.xolt.freecam.config.ConfigView
import net.xolt.freecam.minecraft.LocalPlayerView
import kotlin.test.Test

class DisableOnDamageTest {

    private class FakePlayer(
        initialHealth: Float,
        initialCreative: Boolean = false,
    ) : LocalPlayerView {
        var currentHealth: Float = initialHealth
        var creativeMode: Boolean = initialCreative

        override fun `freecam$getHealth`(): Float = currentHealth
        override fun `freecam$isCreative`(): Boolean = creativeMode
    }

    private var disableOnDamage = true
    private val config = mockk<ConfigView> {
        every { shouldDisableOnDamage() } answers { disableOnDamage }
    }

    private fun feature(player: () -> LocalPlayerView?): DisableOnDamage =
        DisableOnDamage({ config }, { player() })

    // A player change clears the remembered health; the first tick establishes the baseline.
    private fun DisableOnDamage.prime() {
        tick() shouldBe false
    }

    @Test
    fun `first tick with a player establishes a health baseline without reporting damage`() {
        val player = FakePlayer(20f)
        val feature = feature { player }

        feature.tick() shouldBe false
        verify(exactly = 0) { config.shouldDisableOnDamage() }

        player.currentHealth = 10f
        feature.tick() shouldBe true
    }

    @Test
    fun `reports damage when health decreases`() {
        val player = FakePlayer(20f)
        val feature = feature { player }
        feature.prime()

        player.currentHealth = 15f
        feature.tick() shouldBe true

        player.currentHealth = 10f
        feature.tick() shouldBe true
    }

    @Test
    fun `ignores equal or increased health and tracks the new health`() {
        val player = FakePlayer(20f)
        val feature = feature { player }
        feature.prime()

        feature.tick() shouldBe false
        player.currentHealth = 25f
        feature.tick() shouldBe false

        player.currentHealth = 20f
        feature.tick() shouldBe true
    }

    @Test
    fun `still tracks health while the config disables the feature`() {
        val player = FakePlayer(20f)
        val feature = feature { player }
        disableOnDamage = false
        feature.prime()

        player.currentHealth = 10f
        feature.tick() shouldBe false

        disableOnDamage = true
        feature.tick() shouldBe false
        player.currentHealth = 5f
        feature.tick() shouldBe true
    }

    @Test
    fun `ignores damage in creative mode and tracks health`() {
        val player = FakePlayer(20f, initialCreative = true)
        val feature = feature { player }
        feature.prime()

        player.currentHealth = 10f
        feature.tick() shouldBe false

        player.creativeMode = false
        feature.tick() shouldBe false
        player.currentHealth = 5f
        feature.tick() shouldBe true
    }

    @Test
    fun `null player is inert`() {
        var player: LocalPlayerView? = null
        val feature = feature { player }

        feature.tick() shouldBe false
        feature.tick() shouldBe false
        verify(exactly = 0) { config.shouldDisableOnDamage() }

        val joined = FakePlayer(20f)
        player = joined
        feature.prime()
        joined.currentHealth = 10f
        feature.tick() shouldBe true
    }

    @Test
    fun `leaving and rejoining the world resets the health baseline`() {
        val player = FakePlayer(20f)
        var currentPlayer: LocalPlayerView? = player
        val feature = feature { currentPlayer }
        feature.prime()

        player.currentHealth = 10f
        feature.tick() shouldBe true

        currentPlayer = null
        feature.tick() shouldBe false

        player.currentHealth = 5f
        currentPlayer = player
        feature.prime()
        player.currentHealth = 4f
        feature.tick() shouldBe true
    }

    @Test
    fun `switching players resets the health baseline`() {
        val first = FakePlayer(20f)
        val second = FakePlayer(5f)
        var currentPlayer: LocalPlayerView = first
        val feature = feature { currentPlayer }
        feature.prime()

        first.currentHealth = 10f
        feature.tick() shouldBe true

        currentPlayer = second
        feature.prime()
        second.currentHealth = 4f
        feature.tick() shouldBe true
    }
}
