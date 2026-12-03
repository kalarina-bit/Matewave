package cc.skysparkle.matewave.lessons

import android.content.Context

/** Which lessons the learner has finished, kept on the device like the other statistics. */
object LessonProgress {
    private const val PREFS = "matewave_lessons"
    private const val KEY_DONE = "completed"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun completed(context: Context): Set<String> =
        prefs(context).getStringSet(KEY_DONE, emptySet())?.toSet() ?: emptySet()

    fun markCompleted(context: Context, lessonId: String) {
        // A copy: the set returned by SharedPreferences must not be modified.
        val updated = completed(context) + lessonId
        prefs(context).edit().putStringSet(KEY_DONE, updated).apply()
    }
}
