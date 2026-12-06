package com.fleur.store.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ApiBudgetTest {
    private var now = 1_000_000L
    private fun budget() = ApiBudget(FakePrefs(), { now })

    @Test
    fun `anonymous sessions keep a reserve for navigation`() {
        val budget = budget()
        budget.observe(remaining = 60, reset = 0L, authenticated = false, limit = 60)
        val granted = (1..80).count { budget.spend(authenticated = false) }
        assertEquals(55, granted)
        assertEquals(5, budget.remaining())
    }

    @Test
    fun `token sessions spend the larger bucket`() {
        val budget = budget()
        budget.observe(remaining = 5_000, reset = 0L, authenticated = true, limit = 5_000)
        val granted = (1..1_000).count { budget.spend(authenticated = true) }
        assertEquals(1_000, granted)
        assertEquals(4_000, budget.remaining())
    }

    @Test
    fun `a sixty call server limit is anonymous even with a token`() {
        val budget = budget()
        budget.observe(remaining = 60, reset = 0L, authenticated = true, limit = 60)
        assertFalse(budget.isAuthenticated())
    }

    @Test
    fun `blocking stops spending until the window passes`() {
        val budget = budget()
        budget.observe(remaining = 40, reset = 0L, authenticated = false, limit = 60)
        budget.block(seconds = 90, remaining = 40, reset = now + 90)
        assertFalse(budget.spend(authenticated = false))
        now += 91
        assertTrue(budget.spend(authenticated = false))
    }

    @Test
    fun `a stale window resets and allows requests again`() {
        val budget = budget()
        budget.observe(remaining = 0, reset = now + 600, authenticated = false, limit = 60)
        assertFalse(budget.spend(authenticated = false))
        now += 601
        assertTrue(budget.spend(authenticated = false))
    }
}
