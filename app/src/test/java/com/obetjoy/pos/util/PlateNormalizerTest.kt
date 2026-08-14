package com.obetjoy.pos.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlateNormalizerTest {

    @Test
    fun `uppercase dan strip spasi serta strip`() {
        assertEquals("B1234XYZ", PlateNormalizer.normalize("b 1234 xyz"))
        assertEquals("B1234XYZ", PlateNormalizer.normalize("B-1234-XYZ"))
    }

    @Test
    fun `null atau blank menghasilkan null`() {
        assertNull(PlateNormalizer.normalize(null))
        assertNull(PlateNormalizer.normalize(""))
        assertNull(PlateNormalizer.normalize("   "))
    }
}
