package com.example.domain.engine

import com.example.domain.model.CareerInfo
import com.example.domain.model.EducationLevel
import com.example.domain.model.FreelanceGig
import com.example.domain.model.InterviewChoice
import com.example.domain.model.PartTimeJob
import com.example.domain.model.WorkArrangement

data class InterviewQuestionTemplate(
    val field: String,
    val prompt: String,
    val choices: List<InterviewChoice>
)

object CareerCatalog {
    val majors = listOf(
        "Computer Science",
        "Finance & Economics",
        "Biomedical Science",
        "Law & Policy",
        "Media & Design",
        "Mechanical Engineering",
        "Hospitality & Culinary",
        "Business & Management",
        "Education & Pedagogy",
        "Aviation & Aerospace",
        "Architecture & Urban Design"
    )

    val fullTimeRoles: List<CareerInfo> = listOf(
        // 1. Technology (strict: Computer Science)
        CareerInfo("tech_1", "Junior Software Engineer", "Technology", 1, 68000.0, minEducation = EducationLevel.UNIVERSITY, minSmarts = 58, minCharisma = 25, requiredMajor = "Computer Science", workArrangement = WorkArrangement.HYBRID),
        CareerInfo("tech_2", "Senior Systems Engineer", "Technology", 2, 118000.0, minEducation = EducationLevel.UNIVERSITY, minSmarts = 70, minCharisma = 35, requiredMajor = "Computer Science", workArrangement = WorkArrangement.REMOTE, minYearsExp = 2),
        CareerInfo("tech_3", "Principal Architect", "Technology", 3, 185000.0, minEducation = EducationLevel.UNIVERSITY, minSmarts = 80, minCharisma = 48, requiredMajor = "Computer Science", workArrangement = WorkArrangement.REMOTE, minYearsExp = 5),
        CareerInfo("tech_4", "Chief Technology Officer", "Technology", 4, 340000.0, minEducation = EducationLevel.UNIVERSITY, minSmarts = 86, minCharisma = 65, requiredMajor = "Computer Science", workArrangement = WorkArrangement.HYBRID, minYearsExp = 8),

        // 2. Finance (strict: Finance & Economics)
        CareerInfo("fin_1", "Financial Analyst", "Finance", 1, 72000.0, minEducation = EducationLevel.UNIVERSITY, minSmarts = 60, minCharisma = 42, requiredMajor = "Finance & Economics", workArrangement = WorkArrangement.HYBRID, requiresCleanRecord = true),
        CareerInfo("fin_2", "Portfolio Manager", "Finance", 2, 132000.0, minEducation = EducationLevel.UNIVERSITY, minSmarts = 72, minCharisma = 56, requiredMajor = "Finance & Economics", workArrangement = WorkArrangement.HYBRID, requiresCleanRecord = true, minYearsExp = 2),
        CareerInfo("fin_3", "Investment Director", "Finance", 3, 225000.0, minEducation = EducationLevel.GRAD_SCHOOL, minSmarts = 78, minCharisma = 68, requiredMajor = "Finance & Economics", workArrangement = WorkArrangement.ONSITE, requiresCleanRecord = true, minYearsExp = 5),
        CareerInfo("fin_4", "Managing Partner", "Finance", 4, 420000.0, minEducation = EducationLevel.GRAD_SCHOOL, minSmarts = 84, minCharisma = 78, requiredMajor = "Finance & Economics", workArrangement = WorkArrangement.ONSITE, requiresCleanRecord = true, minYearsExp = 8),

        // 3. Medicine (strict: Biomedical Science)
        CareerInfo("med_1", "Clinical Resident", "Medicine", 1, 64000.0, minEducation = EducationLevel.GRAD_SCHOOL, minSmarts = 72, minCharisma = 42, requiredMajor = "Biomedical Science", workArrangement = WorkArrangement.ONSITE, requiresCleanRecord = true),
        CareerInfo("med_2", "Attending Physician", "Medicine", 2, 168000.0, minEducation = EducationLevel.GRAD_SCHOOL, minSmarts = 80, minCharisma = 54, requiredMajor = "Biomedical Science", workArrangement = WorkArrangement.ONSITE, requiresCleanRecord = true, minYearsExp = 2),
        CareerInfo("med_3", "Lead Neurosurgeon", "Medicine", 3, 295000.0, minEducation = EducationLevel.GRAD_SCHOOL, minSmarts = 88, minCharisma = 58, requiredMajor = "Biomedical Science", workArrangement = WorkArrangement.ONSITE, requiresCleanRecord = true, minYearsExp = 5),
        CareerInfo("med_4", "Chief of Surgery", "Medicine", 4, 450000.0, minEducation = EducationLevel.GRAD_SCHOOL, minSmarts = 90, minCharisma = 70, requiredMajor = "Biomedical Science", workArrangement = WorkArrangement.ONSITE, requiresCleanRecord = true, minYearsExp = 8),

        // 4. Law (strict: Law & Policy)
        CareerInfo("law_1", "Public Defender", "Law", 1, 66000.0, minEducation = EducationLevel.GRAD_SCHOOL, minSmarts = 66, minCharisma = 58, requiredMajor = "Law & Policy", workArrangement = WorkArrangement.ONSITE, requiresCleanRecord = true),
        CareerInfo("law_2", "Corporate Counsel", "Law", 2, 145000.0, minEducation = EducationLevel.GRAD_SCHOOL, minSmarts = 76, minCharisma = 68, requiredMajor = "Law & Policy", workArrangement = WorkArrangement.HYBRID, requiresCleanRecord = true, minYearsExp = 2),
        CareerInfo("law_3", "Senior Litigator", "Law", 3, 245000.0, minEducation = EducationLevel.GRAD_SCHOOL, minSmarts = 82, minCharisma = 78, requiredMajor = "Law & Policy", workArrangement = WorkArrangement.ONSITE, requiresCleanRecord = true, minYearsExp = 5),
        CareerInfo("law_4", "Appellate Judge", "Law", 4, 320000.0, minEducation = EducationLevel.GRAD_SCHOOL, minSmarts = 88, minCharisma = 80, requiredMajor = "Law & Policy", workArrangement = WorkArrangement.ONSITE, requiresCleanRecord = true, minYearsExp = 8),

        // 5. Arts & Media (HS entry Tier 1; strict Media & Design Tiers 2..4)
        CareerInfo("art_1", "Indie Content Creator", "Arts & Media", 1, 34000.0, minEducation = EducationLevel.HIGH_SCHOOL, minSmarts = 32, minCharisma = 50, workArrangement = WorkArrangement.REMOTE),
        CareerInfo("art_2", "Creative Producer", "Arts & Media", 2, 86000.0, minEducation = EducationLevel.UNIVERSITY, minSmarts = 48, minCharisma = 66, requiredMajor = "Media & Design", workArrangement = WorkArrangement.HYBRID, minYearsExp = 1),
        CareerInfo("art_3", "Studio Showrunner", "Arts & Media", 3, 195000.0, minEducation = EducationLevel.UNIVERSITY, minSmarts = 60, minCharisma = 76, requiredMajor = "Media & Design", workArrangement = WorkArrangement.HYBRID, minYearsExp = 4),
        CareerInfo("art_4", "Global Icon", "Arts & Media", 4, 390000.0, minEducation = EducationLevel.UNIVERSITY, minSmarts = 64, minCharisma = 86, requiredMajor = "Media & Design", workArrangement = WorkArrangement.REMOTE, minYearsExp = 7),

        // 6. Corporate & Management (HS entry Tier 1; strict Business & Management Tiers 2..4)
        CareerInfo("junior_clerk", "Operations Clerk", "Corporate", 1, 42000.0, minEducation = EducationLevel.HIGH_SCHOOL, minSmarts = 38, minCharisma = 34, workArrangement = WorkArrangement.ONSITE),
        CareerInfo("corp_2", "Project Manager", "Corporate", 2, 92000.0, minEducation = EducationLevel.UNIVERSITY, minSmarts = 56, minCharisma = 58, requiredMajor = "Business & Management", workArrangement = WorkArrangement.HYBRID, minYearsExp = 2),
        CareerInfo("corp_3", "Operations Director", "Corporate", 3, 178000.0, minEducation = EducationLevel.UNIVERSITY, minSmarts = 70, minCharisma = 70, requiredMajor = "Business & Management", workArrangement = WorkArrangement.HYBRID, minYearsExp = 5),
        CareerInfo("corp_4", "Chief Executive Officer", "Corporate", 4, 410000.0, minEducation = EducationLevel.GRAD_SCHOOL, minSmarts = 82, minCharisma = 84, requiredMajor = "Business & Management", workArrangement = WorkArrangement.ONSITE, requiresCleanRecord = true, minYearsExp = 8),

        // 7. Trades & Engineering (HS entry Tiers 1..2; strict Mechanical Engineering Tiers 3..4)
        CareerInfo("apprentice_tech", "Field Technician", "Trades", 1, 38000.0, minEducation = EducationLevel.HIGH_SCHOOL, minSmarts = 35, minCharisma = 20, workArrangement = WorkArrangement.ONSITE),
        CareerInfo("trd_2", "Automation Specialist", "Trades", 2, 78000.0, minEducation = EducationLevel.HIGH_SCHOOL, minSmarts = 52, minCharisma = 32, workArrangement = WorkArrangement.ONSITE, minYearsExp = 2),
        CareerInfo("trd_3", "Plant Engineering Lead", "Trades", 3, 148000.0, minEducation = EducationLevel.UNIVERSITY, minSmarts = 72, minCharisma = 48, requiredMajor = "Mechanical Engineering", workArrangement = WorkArrangement.ONSITE, minYearsExp = 5),
        CareerInfo("trd_4", "VP of Manufacturing", "Trades", 4, 265000.0, minEducation = EducationLevel.UNIVERSITY, minSmarts = 80, minCharisma = 66, requiredMajor = "Mechanical Engineering", workArrangement = WorkArrangement.HYBRID, minYearsExp = 8),

        // 8. Hospitality & Culinary (HS entry Tiers 1..2; strict Hospitality & Culinary Tiers 3..4)
        CareerInfo("barista", "Specialty Barista", "Hospitality", 1, 28000.0, minEducation = EducationLevel.HIGH_SCHOOL, minSmarts = 20, minCharisma = 35, workArrangement = WorkArrangement.ONSITE),
        CareerInfo("hosp_2", "Sous Chef", "Hospitality", 2, 58000.0, minEducation = EducationLevel.HIGH_SCHOOL, minSmarts = 40, minCharisma = 50, workArrangement = WorkArrangement.ONSITE, minYearsExp = 2),
        CareerInfo("hosp_3", "Hotel General Manager", "Hospitality", 3, 128000.0, minEducation = EducationLevel.UNIVERSITY, minSmarts = 60, minCharisma = 72, requiredMajor = "Hospitality & Culinary", workArrangement = WorkArrangement.ONSITE, minYearsExp = 4),
        CareerInfo("hosp_4", "Executive Culinary Director", "Hospitality", 4, 240000.0, minEducation = EducationLevel.UNIVERSITY, minSmarts = 68, minCharisma = 80, requiredMajor = "Hospitality & Culinary", workArrangement = WorkArrangement.HYBRID, minYearsExp = 7),

        // 9. Education & Academia (strict: Education & Pedagogy)
        CareerInfo("edu_1", "Teaching Assistant", "Education", 1, 40000.0, minEducation = EducationLevel.UNIVERSITY, minSmarts = 54, minCharisma = 48, requiredMajor = "Education & Pedagogy", workArrangement = WorkArrangement.ONSITE, requiresCleanRecord = true),
        CareerInfo("edu_2", "Tenured Educator", "Education", 2, 74000.0, minEducation = EducationLevel.UNIVERSITY, minSmarts = 66, minCharisma = 60, requiredMajor = "Education & Pedagogy", workArrangement = WorkArrangement.ONSITE, requiresCleanRecord = true, minYearsExp = 2),
        CareerInfo("edu_3", "School Principal", "Education", 3, 126000.0, minEducation = EducationLevel.GRAD_SCHOOL, minSmarts = 74, minCharisma = 72, requiredMajor = "Education & Pedagogy", workArrangement = WorkArrangement.ONSITE, requiresCleanRecord = true, minYearsExp = 5),
        CareerInfo("edu_4", "University Dean", "Education", 4, 215000.0, minEducation = EducationLevel.GRAD_SCHOOL, minSmarts = 84, minCharisma = 78, requiredMajor = "Education & Pedagogy", workArrangement = WorkArrangement.HYBRID, requiresCleanRecord = true, minYearsExp = 8),

        // 10. Public Service & Safety (HS entry Tiers 1..2; strict Law & Policy Tiers 3..4)
        CareerInfo("pub_1", "Municipal Inspector", "Public Service", 1, 44000.0, minEducation = EducationLevel.HIGH_SCHOOL, minSmarts = 42, minCharisma = 38, workArrangement = WorkArrangement.ONSITE, requiresCleanRecord = true),
        CareerInfo("pub_2", "Senior Detective", "Public Service", 2, 84000.0, minEducation = EducationLevel.HIGH_SCHOOL, minSmarts = 62, minCharisma = 54, workArrangement = WorkArrangement.ONSITE, requiresCleanRecord = true, minYearsExp = 2),
        CareerInfo("pub_3", "Policy Commissioner", "Public Service", 3, 152000.0, minEducation = EducationLevel.UNIVERSITY, minSmarts = 74, minCharisma = 72, requiredMajor = "Law & Policy", workArrangement = WorkArrangement.HYBRID, requiresCleanRecord = true, minYearsExp = 5),
        CareerInfo("pub_4", "City Administrator", "Public Service", 4, 235000.0, minEducation = EducationLevel.GRAD_SCHOOL, minSmarts = 82, minCharisma = 80, requiredMajor = "Law & Policy", workArrangement = WorkArrangement.ONSITE, requiresCleanRecord = true, minYearsExp = 8),

        // 11. Aviation & Logistics (strict: Aviation & Aerospace)
        CareerInfo("avi_1", "Flight Dispatch Analyst", "Aviation", 1, 56000.0, minEducation = EducationLevel.UNIVERSITY, minSmarts = 60, minCharisma = 40, requiredMajor = "Aviation & Aerospace", workArrangement = WorkArrangement.ONSITE, requiresCleanRecord = true),
        CareerInfo("avi_2", "Commercial First Officer", "Aviation", 2, 118000.0, minEducation = EducationLevel.UNIVERSITY, minSmarts = 72, minCharisma = 52, requiredMajor = "Aviation & Aerospace", workArrangement = WorkArrangement.ONSITE, requiresCleanRecord = true, minYearsExp = 2),
        CareerInfo("avi_3", "Long-Haul Captain", "Aviation", 3, 215000.0, minEducation = EducationLevel.UNIVERSITY, minSmarts = 80, minCharisma = 64, requiredMajor = "Aviation & Aerospace", workArrangement = WorkArrangement.ONSITE, requiresCleanRecord = true, minYearsExp = 5),
        CareerInfo("avi_4", "Chief Fleet Officer", "Aviation", 4, 330000.0, minEducation = EducationLevel.GRAD_SCHOOL, minSmarts = 86, minCharisma = 74, requiredMajor = "Aviation & Aerospace", workArrangement = WorkArrangement.HYBRID, requiresCleanRecord = true, minYearsExp = 8),

        // 12. Architecture & Design (strict: Architecture & Urban Design)
        CareerInfo("arc_1", "Junior Drafter", "Architecture", 1, 52000.0, minEducation = EducationLevel.UNIVERSITY, minSmarts = 58, minCharisma = 38, requiredMajor = "Architecture & Urban Design", workArrangement = WorkArrangement.HYBRID),
        CareerInfo("arc_2", "Licensed Architect", "Architecture", 2, 98000.0, minEducation = EducationLevel.UNIVERSITY, minSmarts = 70, minCharisma = 52, requiredMajor = "Architecture & Urban Design", workArrangement = WorkArrangement.HYBRID, minYearsExp = 2),
        CareerInfo("arc_3", "Design Principal", "Architecture", 3, 172000.0, minEducation = EducationLevel.GRAD_SCHOOL, minSmarts = 78, minCharisma = 66, requiredMajor = "Architecture & Urban Design", workArrangement = WorkArrangement.HYBRID, minYearsExp = 5),
        CareerInfo("arc_4", "Founding Studio Director", "Architecture", 4, 290000.0, minEducation = EducationLevel.GRAD_SCHOOL, minSmarts = 84, minCharisma = 78, requiredMajor = "Architecture & Urban Design", workArrangement = WorkArrangement.HYBRID, minYearsExp = 8)
    )

    val allFields: List<String> = fullTimeRoles.map { it.field }.distinct()

    val partTimeTemplates: List<PartTimeJob> = listOf(
        PartTimeJob("pt_cafe", "Cafe Shift Barista", "Roast & Co.", 9_000.0, stressCost = 5, minAge = 14),
        PartTimeJob("pt_grocery", "Grocery Clerk", "FreshMart", 8_500.0, stressCost = 4, minAge = 14),
        PartTimeJob("pt_tutor", "Peer Tutor", "StudyBridge", 11_000.0, stressCost = 3, minAge = 15),
        PartTimeJob("pt_library", "Library Aide", "Civic Library", 8_200.0, stressCost = 2, minAge = 14),
        PartTimeJob("pt_dog", "Dog Walker", "PawTrail", 7_500.0, stressCost = 2, minAge = 14),
        PartTimeJob("pt_delivery", "Bike Delivery Rider", "QuickLoop", 12_500.0, stressCost = 6, minAge = 16),
        PartTimeJob("pt_security", "Evening Desk Guard", "SafeWatch", 14_000.0, stressCost = 5, minAge = 18),
        PartTimeJob("pt_intern", "Junior Lab Intern", "PulseWorks", 16_500.0, stressCost = 5, minAge = 16)
    )

    val freelanceGigs: List<FreelanceGig> = listOf(
        FreelanceGig("gig_web", "Web Build Sprint", "Technology", 2_800.0, stressCost = 7, minSmarts = 50, minCharisma = 25, requiredMajor = "Computer Science"),
        FreelanceGig("gig_photo", "Photo & Video Edit", "Arts & Media", 1_900.0, stressCost = 5, minSmarts = 38, minCharisma = 40),
        FreelanceGig("gig_books", "Bookkeeping Contract", "Finance", 2_400.0, stressCost = 6, minSmarts = 52, minCharisma = 30, requiredMajor = "Finance & Economics"),
        FreelanceGig("gig_brief", "Strategy & Legal Brief", "Law", 3_400.0, stressCost = 8, minSmarts = 62, minCharisma = 50, requiredMajor = "Law & Policy"),
        FreelanceGig("gig_ride", "Weekend Rideshare", "Trades", 1_200.0, stressCost = 6, minSmarts = 20, minCharisma = 20),
        FreelanceGig("gig_cater", "Private Catering Event", "Hospitality", 1_700.0, stressCost = 7, minSmarts = 30, minCharisma = 42)
    )

    val employersByField: Map<String, List<String>> = mapOf(
        "Technology" to listOf("KuroTech Systems", "Northstar Cloud", "ByteForge Labs", "VectorLine AI"),
        "Finance" to listOf("Vanguardia Capital", "Summit Meridian", "HarborStone Wealth", "Pacific Ledger"),
        "Medicine" to listOf("Aegis Medical Center", "St. Claire General", "Metro Health Group", "Aurora Clinic"),
        "Law" to listOf("Meridian Civic Law", "Hale & Takahashi", "Crown Legal Partners", "Civic Defender Office"),
        "Arts & Media" to listOf("Lumen Frame Studios", "EchoWave Media", "Mosaic Creative", "Bluebird Pictures"),
        "Corporate" to listOf("Atlas Operations", "Coreline Holdings", "NovaBridge Group", "Keystone Global"),
        "Trades" to listOf("Ironworks Industrial", "VoltGrid Automation", "Apex Fabrication", "Helios Systems"),
        "Hospitality" to listOf("Solstice Grand Hotel", "Bistro Verve", "Harborview Suites", "Kissa & Hearth"),
        "Education" to listOf("Oakridge Academy", "Metro Prep School", "Crestview College", "Civic University"),
        "Public Service" to listOf("City Planning Bureau", "Metro Civic Affairs", "Public Safety Dept.", "Municipal Transit"),
        "Aviation" to listOf("Skyward Airlines", "Pacific Cargo Air", "Meridian Jetways", "Horizon Air Group"),
        "Architecture" to listOf("Form & Timber Studio", "UrbanGrid Architects", "Monolith Design", "KiteLine Space")
    )

    val coworkerFirstNames = listOf("Kenji", "Hannah", "Mateo", "Priya", "Daniel", "Sora", "Claire", "Devon", "Mina", "Lucas", "Farah", "Owen")
    val coworkerLastNames = listOf("Sato", "Brooks", "Lim", "Patel", "Moreau", "Kim", "Reyes", "Weber", "Tan", "Silva", "Cho", "Grant")

    val interviewQuestions: List<InterviewQuestionTemplate> = listOf(
        InterviewQuestionTemplate(
            "Technology",
            "A production service slows down during peak traffic. What is your first move?",
            listOf(
                InterviewChoice("Profile bottlenecks & rollback risky deploys", 22),
                InterviewChoice("Restart the server and hope it holds", -8),
                InterviewChoice("Ask teammates in chat before checking logs", 6)
            )
        ),
        InterviewQuestionTemplate(
            "Finance",
            "A major client panics during a 12% market drop. How do you respond?",
            listOf(
                InterviewChoice("Review risk tolerance & rebalance calmly", 22),
                InterviewChoice("Panic-sell everything into cash", -10),
                InterviewChoice("Promise guaranteed rebounds next month", -12)
            )
        ),
        InterviewQuestionTemplate(
            "Medicine",
            "Two urgent cases arrive simultaneously with limited beds. What matters most?",
            listOf(
                InterviewChoice("Strict triage protocol & clear handoff", 24),
                InterviewChoice("Treat whoever arrived first regardless", -6),
                InterviewChoice("Wait for administration instructions", -4)
            )
        ),
        InterviewQuestionTemplate(
            "Law",
            "You discover a minor flaw in your client's own evidence before trial.",
            listOf(
                InterviewChoice("Disclose ethically & adjust strategy early", 22),
                InterviewChoice("Bury it and hope opposing counsel misses it", -18),
                InterviewChoice("Delay filing until next quarter", 2)
            )
        ),
        InterviewQuestionTemplate(
            "Default",
            "How do you handle a missed deadline caused by a teammate?",
            listOf(
                InterviewChoice("Align on a recovery plan & communicate clearly", 20),
                InterviewChoice("Escalate immediately and assign blame", -8),
                InterviewChoice("Pull an all-nighter silently without telling anyone", 4)
            )
        ),
        InterviewQuestionTemplate(
            "Default",
            "Why should our team choose you over other finalists?",
            listOf(
                InterviewChoice("Steady execution & measurable results", 20),
                InterviewChoice("I just need the paycheck right now", -10),
                InterviewChoice("I learn fast and work well under pressure", 14)
            )
        )
    )

    fun nextPromotion(current: CareerInfo): CareerInfo? =
        fullTimeRoles.firstOrNull { it.field == current.field && it.tier == current.tier + 1 }

    fun ladderForField(field: String): List<CareerInfo> =
        fullTimeRoles.filter { it.field == field }.sortedBy { it.tier }

    fun questionForField(field: String, r: kotlin.random.Random): InterviewQuestionTemplate {
        val exact = interviewQuestions.filter { it.field == field }
        val pool = if (exact.isNotEmpty()) exact + interviewQuestions.filter { it.field == "Default" } else interviewQuestions.filter { it.field == "Default" }
        return pool.random(r)
    }
}
