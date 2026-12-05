package cc.skysparkle.matewave.lessons

import cc.skysparkle.matewave.openings.CourseInfo
import cc.skysparkle.matewave.openings.CourseStatus

enum class NodeState { DONE, CURRENT, OPEN, LOCKED }

/** One tile on the learning path: a lesson or an opening. */
sealed interface PathNode {
    val section: LearnSection
    val state: NodeState
}

data class LessonNode(
    val lesson: Lesson,
    override val section: LearnSection,
    override val state: NodeState
) : PathNode

data class OpeningNode(
    val info: CourseInfo,
    override val section: LearnSection,
    override val state: NodeState
) : PathNode

/**
 * Builds the single learning path: "Learn to play" holds the lessons for beginners, then every
 * section mixes openings with lessons and puzzle practice. Sections before the starting one count as done.
 */
object LearnPath {

    /** Which section an opening belongs to, by its ECO code. Unknown openings go to Intermediate. */
    fun sectionOf(eco: String): LearnSection = when (eco) {
        "C50", "C44", "A48", "C29", "B01", "B12", "C02", "B08" -> LearnSection.BEGINNER
        "C84", "D26", "D60", "A20", "C39", "B18", "C42", "D17" -> LearnSection.INTERMEDIATE
        "E01", "B90", "B70", "E91", "E32", "D85", "A86", "D32" -> LearnSection.ADVANCED
        else -> LearnSection.INTERMEDIATE
    }

    /** The section a player starts in, from the level chosen for the account (800/1200/1800/2200). */
    fun startSection(elo: Int, levelChosen: Boolean): LearnSection = when {
        !levelChosen -> LearnSection.PLAY
        elo >= 2200 -> LearnSection.ADVANCED
        elo >= 1800 -> LearnSection.INTERMEDIATE
        elo >= 1200 -> LearnSection.BEGINNER
        else -> LearnSection.PLAY
    }

    fun build(completed: Set<String>, courses: List<CourseInfo>, start: LearnSection): List<PathNode> {
        data class Raw(val section: LearnSection, val lesson: Lesson?, val info: CourseInfo?)

        val raw = ArrayList<Raw>()
        for (section in LearnSection.entries) {
            val lessons = Lessons.all.filter { it.section == section }
            val openings = courses.filter { sectionOf(it.course.eco) == section && section != LearnSection.PLAY }
            // Lessons and practice are spread evenly between the openings, so the path keeps changing.
            val gap = if (lessons.isEmpty()) 0 else (openings.size + lessons.size) / (lessons.size + 1)
            var nextLesson = 0
            openings.forEachIndexed { i, info ->
                raw.add(Raw(section, null, info))
                if (nextLesson < lessons.size && gap > 0 && (i + 1) % gap == 0) {
                    raw.add(Raw(section, lessons[nextLesson++], null))
                }
            }
            while (nextLesson < lessons.size) raw.add(Raw(section, lessons[nextLesson++], null))
        }

        var currentTaken = false
        return raw.map { r ->
            val skipped = r.section.ordinal < start.ordinal
            val done = skipped ||
                (r.lesson != null && r.lesson.id in completed) ||
                (r.info != null && r.info.total > 0 && r.info.learned == r.info.total)
            val state = when {
                done -> NodeState.DONE
                r.info != null && r.info.status == CourseStatus.LOCKED -> NodeState.LOCKED
                !currentTaken -> { currentTaken = true; NodeState.CURRENT }
                else -> NodeState.OPEN
            }
            if (r.lesson != null) LessonNode(r.lesson, r.section, state) else OpeningNode(r.info!!, r.section, state)
        }
    }

    /** The lesson the big button leads to: the first one not done yet. */
    fun nextLesson(nodes: List<PathNode>): Lesson? =
        nodes.firstNotNullOfOrNull { (it as? LessonNode)?.takeIf { n -> n.state != NodeState.DONE }?.lesson }
}
