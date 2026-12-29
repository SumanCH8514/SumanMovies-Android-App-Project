package com.sumanonline.sumanmovies.ui.screens.mangadex

import android.app.Application
import com.sumanonline.sumanmovies.data.remote.baetoon.BaeToonOffline
import com.sumanonline.sumanmovies.data.remote.baetoon.BaeToonReadingStore
import com.sumanonline.sumanmovies.data.remote.mangadex.MangaDexMobileClient
import com.sumanonline.sumanmovies.ui.screens.baetoon.BaeToonViewModel

class MangaDexViewModel(application: Application) : BaeToonViewModel(
    application = application,
    client = MangaDexMobileClient(),
    store = BaeToonReadingStore(
        context = application,
        prefsName = "mangadex_reader_prefs",
        providerId = "mangadex"
    ),
    offline = BaeToonOffline(
        context = application,
        folderName = "mangadex",
        providerDomainKey = "MangaDex"
    ),
    providerName = "MangaDex"
)
