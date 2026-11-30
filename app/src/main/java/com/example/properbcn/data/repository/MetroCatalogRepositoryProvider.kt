package com.example.properbcn.data.repository

import android.content.Context
import com.example.properbcn.BuildConfig
import com.example.properbcn.data.local.ProperBcnDatabase
import com.example.properbcn.data.remote.TmbCatalogApiService
import okhttp3.OkHttpClient

object MetroCatalogRepositoryProvider {
    fun create(context: Context): MetroCatalogRepository =
        MetroCatalogRepositoryImpl(
            dao = ProperBcnDatabase.getInstance(context).metroCatalogDao(),
            dataSource = TmbCatalogApiService(
                client = OkHttpClient(),
                appId = BuildConfig.TMB_APP_ID,
                appKey = BuildConfig.TMB_APP_KEY
            )
        )
}
