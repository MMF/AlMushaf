package com.mfouad.almushaf.core.data

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {
    /** Plain client: content downloads only. No analytics, no identifying headers. */
    @Provides
    @Singleton
    fun okHttp(): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    @Provides
    fun libraryPinSource(source: AssetLibraryPinSource): LibraryPinSource = source

    @Provides
    fun videoCatalogSource(source: com.mfouad.almushaf.core.data.video.DefaultVideoCatalogSource): com.mfouad.almushaf.core.data.video.VideoCatalogSource = source

    @Provides
    @Singleton
    fun youTubeConfig(@dagger.hilt.android.qualifiers.ApplicationContext context: android.content.Context): com.mfouad.almushaf.core.data.video.YouTubeConfig =
        com.mfouad.almushaf.core.data.video.YouTubeApi.defaultConfig(context)

    @Provides
    fun fontCatalogSource(source: AssetFontCatalogSource): FontCatalogSource = source
}
