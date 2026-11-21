package com.planpareja.app

import android.app.Application
import com.planpareja.app.data.repository.PlanParejaRepository

class PlanParejaApplication : Application() {

    lateinit var repository: PlanParejaRepository
        private set

    override fun onCreate() {
        super.onCreate()
        repository = PlanParejaRepository(this)
    }
}

