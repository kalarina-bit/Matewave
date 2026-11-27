package cc.skysparkle.matewave.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import cc.skysparkle.matewave.R
import cc.skysparkle.matewave.lessons.LessonProgress
import cc.skysparkle.matewave.lessons.Lessons
import cc.skysparkle.matewave.ui.components.GlassScaffold
import cc.skysparkle.matewave.ui.components.ListDivider
import cc.skysparkle.matewave.ui.components.ListGroup
import cc.skysparkle.matewave.ui.components.ListRow
import cc.skysparkle.matewave.ui.components.SectionCaption
import cc.skysparkle.matewave.ui.theme.ChessGreen
import cc.skysparkle.matewave.ui.theme.ink
import cc.skysparkle.matewave.viewmodel.OpeningStudyViewModel

/** Everything for learning in one place: the lessons for beginners and the opening trainer. */
@Composable
fun LearnScreen(
    studyViewModel: OpeningStudyViewModel,
    onBack: () -> Unit,
    onOpenLesson: (String) -> Unit,
    onOpenOpenings: () -> Unit
) {
    val context = LocalContext.current
    LaunchedEffect(Unit) { studyViewModel.init(context) }
    val overview by studyViewModel.overview.collectAsState()
    // Read again each time this screen is shown, so a lesson finished just now gets its check.
    val completed = remember { LessonProgress.completed(context) }

    GlassScaffold(title = stringResource(R.string.learn_title), onBack = onBack) {
        SectionCaption(stringResource(R.string.learn_section_lessons))
        ListGroup {
            Lessons.all.forEachIndexed { index, lesson ->
                if (index > 0) ListDivider()
                val done = lesson.id in completed
                ListRow(
                    title = stringResource(lesson.titleRes),
                    subtitle = stringResource(lesson.summaryRes),
                    icon = if (done) R.drawable.ic_approve else R.drawable.ic_study,
                    iconTint = if (done) ChessGreen else ink,
                    chevron = true,
                    onClick = { onOpenLesson(lesson.id) }
                )
            }
        }

        SectionCaption(stringResource(R.string.learn_section_openings))
        ListGroup {
            val due = overview.dueCards > 0
            ListRow(
                title = stringResource(if (due) R.string.study_review_title else R.string.study_title),
                subtitle = if (due) {
                    stringResource(R.string.study_review_summary, overview.dueCards, overview.dueCourses)
                } else {
                    stringResource(R.string.study_menu_subtitle)
                },
                icon = if (due) R.drawable.ic_review else R.drawable.ic_study,
                iconTint = if (due) ChessGreen else ink,
                chevron = true,
                onClick = onOpenOpenings
            )
        }
    }
}
