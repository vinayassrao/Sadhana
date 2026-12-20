package com.vinay.routine.weekly_routine_widget

import android.content.Context

object SadhanaStoreFactory
{
    fun prefsStore(context: Context): KeyValueStore
    {
        return SharedPrefsKeyValueStore(context.applicationContext, SchemaKeys.PREFS_NAME)
    }

    fun routineRepository(context: Context): RoutineRepository
    {
        return RoutineRepository(prefsStore(context))
    }

    fun templateStore(context: Context): RoutineTemplateStore
    {
        return RoutineTemplateStore(prefsStore(context))
    }

    fun motivationStore(context: Context): MotivationNoteStore
    {
        return MotivationNoteStore(prefsStore(context), context.applicationContext.filesDir)
    }
}
