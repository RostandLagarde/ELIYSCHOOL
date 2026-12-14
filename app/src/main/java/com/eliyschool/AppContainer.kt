package com.eliyschool

import android.content.Context
import com.eliyschool.data.local.AppDatabase
import com.eliyschool.data.preferences.UserPreferencesRepository
import com.eliyschool.data.remote.ApiClient
import com.eliyschool.data.remote.GroupsRepository
import com.eliyschool.data.repository.CurriculumRepository
import com.eliyschool.data.seed.CurriculumSeeder

class AppContainer(context: Context) {
    private val appContext: Context = context.applicationContext
    val database: AppDatabase = AppDatabase.getInstance(context)
    val prefsRepository: UserPreferencesRepository = UserPreferencesRepository(context)
    private val api = ApiClient()
    val curriculumRepository: CurriculumRepository = CurriculumRepository(database, prefsRepository, api)
    val groupsRepository: GroupsRepository = GroupsRepository(appContext, database, api)

    suspend fun initializeOfflineData() {
        prefsRepository.ensurePeerId()
        CurriculumSeeder.ensureSeeded(appContext, database, prefsRepository)
    }
}
