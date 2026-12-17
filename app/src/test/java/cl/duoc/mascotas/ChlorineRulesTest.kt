package cl.duoc.mascotas

import cl.duoc.mascotas.data.*
import cl.duoc.mascotas.model.*
import org.junit.Assert.*
import org.junit.Test

class ChlorineRulesTest {
    private val r = ChlorineRanges(0.1, 0.3, 0.8, 1.2)

    @Test
    fun boundariesAreInclusive() {
        assertTrue(r.valid())
        for (x in listOf(0.3, 0.8, 0.5)) assertEquals("NORMAL", r.status(x))
        for (x in listOf(0.1, 1.2, 0.9)) assertEquals("ADVERTENCIA", r.status(x))
        for (x in listOf(0.0, 1.21)) assertEquals("CRÍTICO", r.status(x))
    }

    @Test
    fun invalidThresholdsAndLevels() {
        assertFalse(r.copy(criticalLow = -0.1).valid())
        assertFalse(r.copy(normalLow = 0.8).valid())
        assertFalse(r.copy(criticalHigh = Double.POSITIVE_INFINITY).valid())
        assertThrows(IllegalArgumentException::class.java) { r.status(Double.NaN) }
        assertThrows(IllegalArgumentException::class.java) { r.status(-1.0) }
        assertEquals(0.5, ChlorineRules.number(" 0,5 ")!!, 0.0)
        listOf("", "-1", "NaN", "abc", "Infinity").forEach { assertNull(ChlorineRules.number(it)) }
    }

    @Test
    fun validationReportsAllFields() {
        assertEquals(
            setOf("point", "value", "date", "ranges"),
            ChlorineRules.validate(-1, 0, "", "2025-02-29 25:00", null).keys,
        )
        assertTrue("date" in ChlorineRules.validate(1, 2, "0", "2999-05-10 12:00", r))
        assertTrue(ChlorineRules.validate(0, 1, "0,5", "2024-02-29 12:00", r).isEmpty())
    }

    @Test
    fun accountForms() {
        val form = Credentials("a@b.test", "abcdefgh", "Ana", "a".repeat(24))
        Mode.entries.forEach {
            assertNull(AccountRules.validate(it, form))
            assertTrue(it.label.isNotBlank())
        }
        assertNotNull(AccountRules.validate(Mode.LOGIN, form.copy(email = "a")))
        assertNotNull(AccountRules.validate(Mode.LOGIN, form.copy(password = "123")))
        assertNotNull(AccountRules.validate(Mode.REGISTER, form.copy(name = " ")))
        assertNotNull(AccountRules.validate(Mode.RECOVER, form.copy(code = "1")))
    }

    @Test
    fun roles() {
        val op = Session("a", "b", "OPERARIO", "")
        assertTrue(op.canRecord && !op.canEdit)
        assertFalse(op.copy(role = "JEFATURA").canRecord)
        assertTrue(op.copy(role = "SUPERVISOR").canEdit)
        assertFalse(op.copy(role = "SUPERVISOR").canDelete)
        assertTrue(op.copy(role = "ADMINISTRADOR").canDelete)
    }
}
