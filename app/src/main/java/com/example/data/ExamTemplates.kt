package com.example.data

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class TemplateSubject(
    val name: String,
    val colorIndex: Int,
    val chapters: List<Pair<String, String>> // title to difficulty
)

object ExamTemplates {
    val examTracks = listOf(
        "JEE Main",
        "JEE Advanced",
        "NEET UG",
        "MHT-CET (PCM)",
        "MHT-CET (PCB)",
        "CA Foundation",
        "CA Inter",
        "CA Final",
        "UPSC CSE",
        "GATE",
        "CAT",
        "SSC CGL",
        "Board Exams",
        "Custom Exam"
    )

    val academicLevels = listOf(
        "Class 11",
        "Class 12",
        "Dropper",
        "Undergraduate",
        "Articleship / PG",
        "Working Aspirant"
    )

    fun starterSubjectsFor(examTrack: String): List<TemplateSubject> = when (examTrack) {
               "MHT-CET (PCM)" -> listOf(
            TemplateSubject(
                name = "Physics",
                colorIndex = 1,
                chapters = listOf(
                    "Rotational Dynamics" to "HARD",
                    "Mechanical Properties of Fluids" to "MEDIUM",
                    "Kinetic Theory of Gases & Radiation" to "MEDIUM",
                    "Thermodynamics" to "HARD",
                    "Oscillations" to "MEDIUM",
                    "Superposition of Waves" to "MEDIUM",
                    "Wave Optics" to "HARD",
                    "Electrostatics" to "HARD",
                    "Current Electricity" to "MEDIUM",
                    "Magnetic Fields due to Electric Current" to "HARD",
                    "Magnetic Materials" to "EASY",
                    "Electromagnetic Induction" to "HARD",
                    "AC Circuits" to "MEDIUM",
                    "Dual Nature of Radiation & Matter" to "EASY",
                    "Structure of Atoms & Nuclei" to "EASY",
                    "Semiconductor Devices" to "EASY",
                    "Class 11: Motion, Gravitation & Optics" to "MEDIUM"
                )
            ),
            TemplateSubject(
                name = "Chemistry",
                colorIndex = 3,
                chapters = listOf(
                    "Solid State" to "EASY",
                    "Solutions" to "MEDIUM",
                    "Ionic Equilibria" to "HARD",
                    "Chemical Thermodynamics" to "HARD",
                    "Electrochemistry" to "HARD",
                    "Chemical Kinetics" to "MEDIUM",
                    "Elements of Groups 16, 17 & 18" to "MEDIUM",
                    "Transition & Inner Transition Elements" to "MEDIUM",
                    "Coordination Compounds" to "MEDIUM",
                    "Halogen Derivatives" to "MEDIUM",
                    "Alcohols, Phenols & Ethers" to "MEDIUM",
                    "Aldehydes, Ketones & Carboxylic Acids" to "HARD",
                    "Amines" to "MEDIUM",
                    "Biomolecules" to "EASY",
                    "Polymers & Green Chemistry" to "EASY",
                    "Class 11: Basic Concepts, Bonding & Hydrocarbons" to "MEDIUM"
                )
            ),
            TemplateSubject(
                name = "Mathematics",
                colorIndex = 2,
                chapters = listOf(
                    "Mathematical Logic" to "EASY",
                    "Matrices" to "EASY",
                    "Trigonometric Functions" to "MEDIUM",
                    "Pair of Straight Lines" to "MEDIUM",
                    "Vectors" to "HARD",
                    "Line and Plane" to "HARD",
                    "Linear Programming" to "EASY",
                    "Differentiation" to "MEDIUM",
                    "Applications of Derivatives" to "HARD",
                    "Indefinite Integration" to "HARD",
                    "Definite Integration & Applications" to "HARD",
                    "Differential Equations" to "HARD",
                    "Probability & Binomial Distribution" to "MEDIUM",
                    "Class 11: Trigonometry, Straight Line & Limits" to "MEDIUM"
                )
            )
        )
        "MHT-CET (PCB)" -> listOf(
            TemplateSubject(
                name = "Physics",
                colorIndex = 1,
                chapters = listOf(
                    "Rotational Dynamics" to "HARD",
                    "Mechanical Properties of Fluids" to "MEDIUM",
                    "Kinetic Theory of Gases & Radiation" to "MEDIUM",
                    "Thermodynamics" to "HARD",
                    "Oscillations & Superposition of Waves" to "MEDIUM",
                    "Wave Optics" to "HARD",
                    "Electrostatics & Current Electricity" to "HARD",
                    "Magnetic Effects, EMI & AC Circuits" to "HARD",
                    "Modern Physics & Semiconductors" to "EASY",
                    "Class 11: Motion, Gravitation & Optics" to "MEDIUM"
                )
            ),
            TemplateSubject(
                name = "Chemistry",
                colorIndex = 3,
                chapters = listOf(
                    "Solid State & Solutions" to "MEDIUM",
                    "Ionic Equilibria & Chemical Thermodynamics" to "HARD",
                    "Electrochemistry & Chemical Kinetics" to "HARD",
                    "p, d & f Block Elements" to "MEDIUM",
                    "Coordination Compounds" to "MEDIUM",
                    "Halogen Derivatives, Alcohols & Phenols" to "MEDIUM",
                    "Aldehydes, Ketones, Acids & Amines" to "HARD",
                    "Biomolecules, Polymers & Green Chemistry" to "EASY",
                    "Class 11: Basic Concepts, Bonding & Hydrocarbons" to "MEDIUM"
                )
            ),
            TemplateSubject(
                name = "Biology",
                colorIndex = 4,
                chapters = listOf(
                    "Reproduction in Lower & Higher Plants" to "MEDIUM",
                    "Reproduction in Lower & Higher Animals" to "MEDIUM",
                    "Inheritance and Variation" to "HARD",
                    "Molecular Basis of Inheritance" to "HARD",
                    "Origin and Evolution of Life" to "EASY",
                    "Plant Water Relation & Plant Growth" to "MEDIUM",
                    "Respiration and Circulation" to "HARD",
                    "Control and Co-ordination" to "HARD",
                    "Human Health and Diseases" to "MEDIUM",
                    "Enhancement of Food Production" to "EASY",
                    "Biotechnology" to "MEDIUM",
                    "Organisms, Ecosystems & Biodiversity" to "EASY",
                    "Class 11: Cell, Biomolecules & Human Physiology" to "MEDIUM"
                )
            )
        )
        
        "JEE Main", "JEE Advanced" -> listOf(
            TemplateSubject(
                name = "Physics",
                colorIndex = 1,
                chapters = listOf(
                    "Kinematics" to "EASY",
                    "Laws of Motion" to "MEDIUM",
                    "Work, Energy & Power" to "HIGH_WEIGHT",
                    "Rotational Motion" to "HARD",
                    "Electrostatics" to "HIGH_WEIGHT",
                    "Current Electricity" to "HIGH_WEIGHT",
                    "Ray & Wave Optics" to "HIGH_WEIGHT",
                    "Modern Physics" to "HIGH_WEIGHT"
                )
            ),
            TemplateSubject(
                name = "Chemistry",
                colorIndex = 3,
                chapters = listOf(
                    "Atomic Structure" to "EASY",
                    "Chemical Bonding" to "HIGH_WEIGHT",
                    "Thermodynamics" to "MEDIUM",
                    "Chemical Equilibrium" to "MEDIUM",
                    "GOC & Isomerism" to "HIGH_WEIGHT",
                    "Coordination Compounds" to "HIGH_WEIGHT",
                    "Aldehydes & Ketones" to "HARD",
                    "Electrochemistry" to "HIGH_WEIGHT"
                )
            ),
            TemplateSubject(
                name = "Mathematics",
                colorIndex = 0,
                chapters = listOf(
                    "Quadratic Equations" to "MEDIUM",
                    "Sequences & Series" to "HIGH_WEIGHT",
                    "Matrices & Determinants" to "HIGH_WEIGHT",
                    "Limits & Continuity" to "MEDIUM",
                    "Indefinite & Definite Integration" to "HARD",
                    "Differential Equations" to "MEDIUM",
                    "Vectors & 3D Geometry" to "HIGH_WEIGHT",
                    "Probability" to "MEDIUM"
                )
            )
        )
        "NEET UG" -> listOf(
            TemplateSubject(
                name = "Biology",
                colorIndex = 3,
                chapters = listOf(
                    "Cell: The Unit of Life" to "HIGH_WEIGHT",
                    "Biomolecules" to "HIGH_WEIGHT",
                    "Human Physiology" to "HIGH_WEIGHT",
                    "Genetics & Molecular Basis" to "HIGH_WEIGHT",
                    "Biotechnology Principles" to "HIGH_WEIGHT",
                    "Plant Physiology" to "MEDIUM",
                    "Ecology & Biodiversity" to "EASY"
                )
            ),
            TemplateSubject(
                name = "Physics",
                colorIndex = 1,
                chapters = listOf(
                    "Units & Kinematics" to "EASY",
                    "Laws of Motion" to "MEDIUM",
                    "Electrostatics & Capacitance" to "HIGH_WEIGHT",
                    "Current Electricity" to "HIGH_WEIGHT",
                    "Magnetic Effects" to "MEDIUM",
                    "Ray Optics" to "HIGH_WEIGHT",
                    "Semiconductors" to "EASY"
                )
            ),
            TemplateSubject(
                name = "Chemistry",
                colorIndex = 2,
                chapters = listOf(
                    "Mole Concept" to "EASY",
                    "Chemical Bonding" to "HIGH_WEIGHT",
                    "Chemical Kinetics" to "MEDIUM",
                    "Coordination Compounds" to "HIGH_WEIGHT",
                    "GOC & Hydrocarbons" to "HIGH_WEIGHT",
                    "p-Block & d-Block" to "MEDIUM"
                )
            )
        )
        "CA Foundation", "CA Inter", "CA Final" -> listOf(
            TemplateSubject(
                name = "Accounting & FR",
                colorIndex = 0,
                chapters = listOf(
                    "Theoretical Framework" to "EASY",
                    "Ind AS / AS Standards" to "HIGH_WEIGHT",
                    "Final Accounts & BRS" to "MEDIUM",
                    "Company Accounts & Shares" to "HIGH_WEIGHT",
                    "Partnership / Amalgamation" to "HARD",
                    "Cash Flow Statements" to "HIGH_WEIGHT"
                )
            ),
            TemplateSubject(
                name = "Law & Audit",
                colorIndex = 2,
                chapters = listOf(
                    "Indian Contract Act" to "HIGH_WEIGHT",
                    "Companies Act Essentials" to "HIGH_WEIGHT",
                    "Negotiable Instruments" to "MEDIUM",
                    "Audit Planning & Risk" to "MEDIUM",
                    "CARO & Reporting" to "HIGH_WEIGHT"
                )
            ),
            TemplateSubject(
                name = "Taxation & Costing",
                colorIndex = 3,
                chapters = listOf(
                    "Income Tax: Heads of Income" to "HIGH_WEIGHT",
                    "GST Input Tax Credit" to "HIGH_WEIGHT",
                    "Standard & Marginal Costing" to "HIGH_WEIGHT",
                    "Capital Budgeting" to "MEDIUM",
                    "Time Value of Money" to "EASY"
                )
            )
        )
        "UPSC CSE" -> listOf(
            TemplateSubject(
                name = "Polity & Governance",
                colorIndex = 0,
                chapters = listOf(
                    "Historical Background" to "EASY",
                    "Fundamental Rights & DPSP" to "HIGH_WEIGHT",
                    "Parliament & Judiciary" to "HIGH_WEIGHT",
                    "Federalism & Amendments" to "MEDIUM"
                )
            ),
            TemplateSubject(
                name = "History & Culture",
                colorIndex = 4,
                chapters = listOf(
                    "Indus Valley to Gupta Age" to "MEDIUM",
                    "Modern Freedom Struggle" to "HIGH_WEIGHT",
                    "Art & Architecture" to "MEDIUM"
                )
            ),
            TemplateSubject(
                name = "Economy & Geography",
                colorIndex = 3,
                chapters = listOf(
                    "Monetary Policy & Banking" to "HIGH_WEIGHT",
                    "Fiscal Policy & Budget" to "HIGH_WEIGHT",
                    "Indian Monsoon & Drainage" to "MEDIUM"
                )
            )
        )
        "GATE" -> listOf(
            TemplateSubject(
                name = "Core Foundations",
                colorIndex = 1,
                chapters = listOf(
                    "Engineering Mathematics" to "HIGH_WEIGHT",
                    "General Aptitude" to "EASY",
                    "Probability & Linear Algebra" to "HIGH_WEIGHT"
                )
            ),
            TemplateSubject(
                name = "Core Subjects",
                colorIndex = 2,
                chapters = listOf(
                    "Algorithms & Complexity" to "HIGH_WEIGHT",
                    "Operating Systems" to "HIGH_WEIGHT",
                    "DBMS & Transactions" to "MEDIUM",
                    "Computer Networks" to "HIGH_WEIGHT"
                )
            )
        )
        "CAT" -> listOf(
            TemplateSubject(
                name = "VARC",
                colorIndex = 2,
                chapters = listOf(
                    "Reading Comprehension" to "HIGH_WEIGHT",
                    "Para Jumbles & Summary" to "HIGH_WEIGHT"
                )
            ),
            TemplateSubject(
                name = "DILR",
                colorIndex = 1,
                chapters = listOf(
                    "Seating & Arrangements" to "HIGH_WEIGHT",
                    "Games & Tournaments" to "HARD",
                    "Data Interpretation Sets" to "HIGH_WEIGHT"
                )
            ),
            TemplateSubject(
                name = "Quantitative Ability",
                colorIndex = 0,
                chapters = listOf(
                    "Arithmetic (Pct, TSD, Time)" to "HIGH_WEIGHT",
                    "Algebra & Functions" to "HIGH_WEIGHT",
                    "Geometry & Mensuration" to "MEDIUM"
                )
            )
        )
        else -> listOf(
            TemplateSubject(
                name = "Quantitative & Reasoning",
                colorIndex = 0,
                chapters = listOf(
                    "Percentages & Ratios" to "HIGH_WEIGHT",
                    "Profit, Loss & Interest" to "MEDIUM",
                    "Logical Puzzles" to "MEDIUM"
                )
            ),
            TemplateSubject(
                name = "General Awareness",
                colorIndex = 1,
                chapters = listOf(
                    "Current Affairs Notes" to "HIGH_WEIGHT",
                    "Static GK & Revision" to "MEDIUM"
                )
            )
        )
    }

    fun computeMilestones(
        chapters: List<Chapter>,
        profile: UserProfile,
        goalsCompletedCount: Int
    ): List<MilestoneItem> {
        val totalStages = chapters.sumOf { it.completedStages }
        val masteredChapters = chapters.count { it.fullyMastered }
        val pyqsDone = chapters.count { it.pyqsDone }
        val streak = maxOf(profile.streakDays, profile.longestStreak).toInt()
        val focusHours = (profile.totalFocusMinutes / 60L).toInt()

        return listOf(
            MilestoneItem(
                key = "first_stage",
                title = "First Arrow Fired",
                description = "Complete your first chapter section",
                current = totalStages,
                target = 1
            ),
            MilestoneItem(
                key = "first_chapter",
                title = "Chapter Master",
                description = "Finish all 4 stages in 1 chapter",
                current = masteredChapters,
                target = 1
            ),
            MilestoneItem(
                key = "streak_7",
                title = "7-Day Focus Flame",
                description = "Maintain a 7-day study streak",
                current = streak,
                target = 7
            ),
            MilestoneItem(
                key = "stages_25",
                title = "Quarter Century",
                description = "Complete 25 stage checkpoints",
                current = totalStages,
                target = 25
            ),
            MilestoneItem(
                key = "pyq_10",
                title = "PYQ Warrior",
                description = "Complete PYQs for 10 chapters",
                current = pyqsDone,
                target = 10
            ),
            MilestoneItem(
                key = "focus_10h",
                title = "10-Hour Deep Work",
                description = "Log 10 hours of focused study",
                current = focusHours,
                target = 10
            ),
            MilestoneItem(
                key = "master_10",
                title = "Lakshya Elite",
                description = "Master 10 full chapters (all 4 stages)",
                current = masteredChapters,
                target = 10
            ),
            MilestoneItem(
                key = "goals_5",
                title = "Goal Crusher",
                description = "Check off 5 daily target goals",
                current = goalsCompletedCount,
                target = 5
            )
        )
    }
}

object DateUtils {
    private val keyFormat get() = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    fun todayKey(): String = keyFormat.format(Date())

    fun yesterdayKey(): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -1)
        return keyFormat.format(cal.time)
    }

    fun last7DayKeys(): List<Pair<String, String>> {
        val dayLabel = SimpleDateFormat("EEE", Locale.US)
        val result = mutableListOf<Pair<String, String>>()
        for (i in 6 downTo 0) {
            val cal = Calendar.getInstance()
            cal.add(Calendar.DAY_OF_YEAR, -i)
            result.add(keyFormat.format(cal.time) to dayLabel.format(cal.time).take(2))
        }
        return result
    }

    fun daysUntil(targetDateText: String): Long? {
        return try {
            val parsed = keyFormat.parse(targetDateText.trim()) ?: return null
            val diff = parsed.time - System.currentTimeMillis()
            (diff / (24L * 60L * 60L * 1000L)).coerceAtLeast(0L)
        } catch (_: Exception) {
            null
        }
    }

    fun formatTimer(millis: Long): String {
        val safe = millis.coerceAtLeast(0L)
        val totalSeconds = safe / 1000L
        val mins = totalSeconds / 60L
        val secs = totalSeconds % 60L
        return String.format(Locale.US, "%02d:%02d", mins, secs)
    }

    fun generateCode(prefix: String = "LK"): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val randomPart = (1..5).map { chars.random() }.joinToString("")
        return "$prefix$randomPart"
    }
}
