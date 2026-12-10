package com.truthscan.ai

import android.app.Application
import com.truthscan.ai.data.local.AppPreferences
import com.truthscan.ai.data.local.TruthScanDatabase
import com.truthscan.ai.data.network.HttpClientProvider
import com.truthscan.ai.data.network.UrlArticleExtractor
import com.truthscan.ai.domain.VerificationEngine

class TruthScanApp : Application() {
    lateinit var database: TruthScanDatabase
        private set
    lateinit var preferences: AppPreferences
        private set
    lateinit var httpClient: HttpClientProvider
        private set
    lateinit var urlExtractor: UrlArticleExtractor
        private set
    lateinit var verificationEngine: VerificationEngine
        private set

    override fun onCreate() {
        super.onCreate()
        database = TruthScanDatabase(this)
        database.purgeExpiredCache()
        preferences = AppPreferences(this)
        httpClient = HttpClientProvider(database)
        urlExtractor = UrlArticleExtractor(httpClient)
        verificationEngine = VerificationEngine(httpClient, preferences)
    }
}
