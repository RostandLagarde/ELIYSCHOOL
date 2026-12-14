package com.eliyschool

import android.content.Context
import com.eliyschool.data.local.AppDatabase
import com.eliyschool.data.preferences.UserPreferencesRepository
import com.eliyschool.data.repository.CurriculumRepository
import com.eliyschool.data.seed.CurriculumSeeder
import com.eliyschool.p2p.P2pStudyGroupManager

class AppContainer(context: Context) {
    private val appContext: Context = context.applicationContext
    val database: AppDatabase = AppDatabase.getInstance(context)
    val prefsRepository: UserPreferencesRepository = UserPreferencesRepository(context)
    val curriculumRepository: CurriculumRepository = CurriculumRepository(database, prefsRepository)
    val p2pManager: P2pStudyGroupManager = P2pStudyGroupManager(curriculumRepository)

    suspend fun initializeOfflineData() {
        prefsRepository.ensurePeerId()
        CurriculumSeeder.ensureSeeded(appContext, database, prefsRepository)
    }
}
