package com.developer.yunay.moneyrewise

import com.developer.yunay.moneyrewise.data.remote.SendOtpDto
import com.developer.yunay.moneyrewise.ui.screens.auth.OtpSession
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** The code is shown as a notification; only when that is impossible does the OTP screen show it. */
class OtpDeliveryTest {
    @After fun reset() = OtpSession.clear()

    @Test fun codeThatCannotBeNotified_isKeptForTheScreen() {
        // No Android context in a unit test, so the notification can't be posted.
        OtpSession.deliver(SendOtpDto(debugOtp = "286395", expiresIn = 600))
        assertEquals("286395", OtpSession.undeliveredCode)
    }

    @Test fun serverWithoutDebugCode_showsNothing() {
        OtpSession.deliver(SendOtpDto(debugOtp = null))
        assertNull(OtpSession.undeliveredCode)
    }

    @Test fun clear_forgetsTheCode() {
        OtpSession.deliver(SendOtpDto(debugOtp = "111111"))
        OtpSession.clear()
        assertNull(OtpSession.undeliveredCode)
        assertNull(OtpSession.lastSend)
    }
}
