package org.avventomedia.app.telefyna.modal

import com.google.gson.Gson
import org.avventomedia.app.telefyna.audit.ReportBranding
import org.avventomedia.app.telefyna.listen.mail.EmailText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BrandingTest {

    @Test
    fun configWithoutBrandingKeepsTodaysWording() {
        val config = Gson().fromJson("""{"name": "Hill TV"}""", Config::class.java)
        assertNull(config.slateMessage)
        assertEquals(
            "Dear admin,<br><br> It works <br><br><br>This is a Hill TV system notification, please don't respond to it.<br><br>TelefynaBot",
            EmailText.body("admin", "It works", config)
        )
        assertEquals("Telefyna 4.0.0 · config 7", ReportBranding("Hill TV", appVersion = "4.0.0", configVersion = "7").credit)
    }

    @Test
    fun brandingFromConfigReplacesTheProductName() {
        val config = Gson().fromJson(
            """{"name": "Hill TV", "slateMessage": "Back soon", "emailSignature": "Hill TV\nR&D <desk>", "reportFooter": "Hill TV Ltd"}""",
            Config::class.java
        )
        assertEquals("Back soon", config.slateMessage)
        val body = EmailText.body("broadcaster", "It works", config)
        assertTrue(body.endsWith("Hill TV<br>R&amp;D &lt;desk&gt;"))
        assertFalse(body.contains("Telefyna"))
        assertEquals("Hill TV Ltd · config 7",
            ReportBranding("Hill TV", appVersion = "4.0.0", configVersion = "7", footer = config.reportFooter).credit)
    }

    @Test
    fun blankSettingsAndMissingNameFallBack() {
        val config = Config(name = null, emailSignature = "  ", reportFooter = " ")
        assertEquals("Telefyna", EmailText.station(config))
        assertEquals("TelefynaBot", EmailText.signature(config))
        assertEquals("Telefyna", ReportBranding("x", footer = config.reportFooter).credit)
    }
}
