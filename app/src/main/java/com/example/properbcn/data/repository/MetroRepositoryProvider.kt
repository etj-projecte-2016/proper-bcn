package com.example.properbcn.data.repository

import com.example.properbcn.BuildConfig
import com.example.properbcn.data.remote.TmbApiService
import okhttp3.OkHttpClient

object MetroRepositoryProvider {
    fun create(): MetroRepository = MetroRepository(
        dataSource = TmbApiService(
            client = OkHttpClient(),
            appId = BuildConfig.TMB_APP_ID,
            appKey = BuildConfig.TMB_APP_KEY
        )
    )
}
