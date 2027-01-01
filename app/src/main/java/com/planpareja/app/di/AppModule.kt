package com.planpareja.app.di

import com.planpareja.app.core.network.SupabaseProvider
import com.planpareja.app.data.remote.StorageMediaDataSource
import com.planpareja.app.data.repository.AuthRepositoryImpl
import com.planpareja.app.data.repository.DibujosRepositoryImpl
import com.planpareja.app.data.repository.EventosRepositoryImpl
import com.planpareja.app.data.repository.LatidosRepositoryImpl
import com.planpareja.app.data.repository.ParejaRepositoryImpl
import com.planpareja.app.data.repository.PeliculasRepositoryImpl
import com.planpareja.app.data.repository.SessionStore
import com.planpareja.app.data.repository.SessionSyncManager
import com.planpareja.app.domain.repository.AuthRepository
import com.planpareja.app.domain.repository.DibujosRepository
import com.planpareja.app.domain.repository.EventosRepository
import com.planpareja.app.domain.repository.LatidosRepository
import com.planpareja.app.domain.repository.ParejaRepository
import com.planpareja.app.domain.repository.PeliculasRepository
import com.planpareja.app.ui.PlanParejaViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val appModule = module {
    single { SessionStore(client = SupabaseProvider.clientOrNull) }
    single { StorageMediaDataSource(client = SupabaseProvider.clientOrNull) }

    single { EventosRepositoryImpl(sessionStore = get(), storageMedia = get()) }
    single { PeliculasRepositoryImpl(sessionStore = get(), storageMedia = get()) }
    single { LatidosRepositoryImpl(context = androidContext(), sessionStore = get()) }
    single { DibujosRepositoryImpl(context = androidContext(), sessionStore = get(), storageMedia = get()) }

    single {
        SessionSyncManager(
            sessionStore = get(),
            eventosRepo = get(),
            peliculasRepo = get(),
            latidosRepo = get(),
            dibujosRepo = get()
        )
    }

    single<AuthRepository> { AuthRepositoryImpl(sessionStore = get(), syncManager = get()) }
    single<ParejaRepository> {
        ParejaRepositoryImpl(
            sessionStore = get(),
            syncManager = get(),
            storageMedia = get(),
            eventosRepo = get()
        )
    }
    single<EventosRepository> { get<EventosRepositoryImpl>() }
    single<PeliculasRepository> { get<PeliculasRepositoryImpl>() }
    single<LatidosRepository> { get<LatidosRepositoryImpl>() }
    single<DibujosRepository> { get<DibujosRepositoryImpl>() }

    viewModel {
        PlanParejaViewModel(
            authRepository = get(),
            parejaRepository = get(),
            eventosRepository = get(),
            peliculasRepository = get(),
            latidosRepository = get(),
            dibujosRepository = get()
        )
    }
}
