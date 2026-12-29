package com.sumanonline.sumanmovies.ui.screens.comicland

import android.app.Application
import com.sumanonline.sumanmovies.data.remote.baetoon.BaeToonOffline
import com.sumanonline.sumanmovies.data.remote.baetoon.BaeToonReadingStore
import com.sumanonline.sumanmovies.data.remote.comicland.ComicLandMobileClient
import com.sumanonline.sumanmovies.ui.screens.baetoon.BaeToonViewModel

class ComicLandViewModel(application: Application) : BaeToonViewModel(
    application = application,
    client = ComicLandMobileClient(),
    store = BaeToonReadingStore(
        context = application,
        prefsName = "comicland_reader_prefs",
        providerId = "comicland"
    ),
    offline = BaeToonOffline(
        context = application,
        folderName = "comicland",
        providerDomainKey = "ComicLand"
    ),
    providerName = "ComicLand"
)
