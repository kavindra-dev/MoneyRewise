package com.developer.yunay.moneyrewise

import com.developer.yunay.moneyrewise.reminders.Reminders
import android.app.Application
import com.developer.yunay.moneyrewise.data.remote.ApiClient
import com.developer.yunay.moneyrewise.util.OtpNotifier

/** Sets up the API client (and its saved sign-in token) before any screen opens. */
class MoneyRewiseApp : Application() {
    override fun onCreate() {
        super.onCreate()
        ApiClient.init(this)
        OtpNotifier.init(this)
        Reminders.init(this)
    }
}
