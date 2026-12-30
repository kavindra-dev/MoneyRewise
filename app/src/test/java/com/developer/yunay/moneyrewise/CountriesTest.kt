package com.developer.yunay.moneyrewise

import com.developer.yunay.moneyrewise.ui.screens.auth.Countries
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CountriesTest {
    private fun c(iso: String) = Countries.byIso(iso)!!

    @Test fun flagIsBuiltFromIso() = assertEquals("\uD83C\uDDEE\uD83C\uDDF3", c("IN").flag)

    @Test fun indiaNeedsTenDigits() {
        assertTrue(c("IN").isValid("9876543210"))
        assertFalse(c("IN").isValid("987654321"))
        assertEquals("98765 43210", c("IN").format("9876543210"))
    }

    @Test fun leadingZeroIsDropped() {
        // UK numbers are often typed as 07…
        assertEquals("7911123456", c("GB").national("07911 123456"))
        assertTrue(c("GB").isValid("07911123456"))
        // Italy keeps it
        assertEquals("0612345678", c("IT").national("0612345678"))
    }

    @Test fun northAmericaFormat() = assertEquals("(555) 123-4567", c("US").format("5551234567"))

    @Test fun sharedCodesPickTheMainCountry() {
        assertEquals("US", Countries.byDialCode("+1")!!.iso)
        assertEquals("RU", Countries.byDialCode("+7")!!.iso)
        assertEquals("GB", Countries.byDialCode("+44")!!.iso)
    }

    @Test fun searchByNameOrCode() {
        val all = Countries.sorted(java.util.Locale.ENGLISH)
        assertTrue(Countries.search(all, "+91", java.util.Locale.ENGLISH).any { it.iso == "IN" })
        assertTrue(Countries.search(all, "germ", java.util.Locale.ENGLISH).any { it.iso == "DE" })
    }

    @Test fun everyIsoIsUnique() = assertEquals(Countries.all.size, Countries.all.map { it.iso }.toSet().size)
}
