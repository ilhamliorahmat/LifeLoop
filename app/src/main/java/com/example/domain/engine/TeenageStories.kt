package com.example.domain.engine

import com.example.domain.model.*
import kotlin.random.Random

object TeenageStories {
    const val DECISION_PREFIX = "teenage_story:"
    const val MIN_TEEN_AGE_YEARS = 13
    const val MAX_TEEN_AGE_YEARS = 17

    val all: List<ChildhoodStory> = listOf(
        ChildhoodStory(
            id = "first_paycheck",
            title = "The First Paycheck",
            keepsakeId = MemoryKeepsakeIds.STAMPED_TIMECARD,
            chapters = listOf(
                ChildhoodChapter(
                    index = 0,
                    minAgeYears = 13,
                    title = "Under-the-Table Flyer Run",
                    prompt = "A neighborhood bakery offers small weekend pay to fold boxes and deliver leaflets before sunrise.",
                    choices = listOf(
                        ChildhoodChoice(
                            id = "early_shift",
                            label = "Take the early shift for steady pay",
                            hint = "+3 Discipline, +2 Finance, pocket cash",
                            riskTag = "Steady",
                            outcomeText = "Your fingers smell like flour and cardboard, and your first earned bills feel heavier than allowance.",
                            effect = ChildhoodChoiceEffect(discipline = 3, finance = 2, pocketMoneyUsd = 35.0)
                        ),
                        ChildhoodChoice(
                            id = "negotiate_bonus",
                            label = "Negotiate a bonus per box folded",
                            hint = "+3 Persuasion, +2 Finance",
                            riskTag = "Pitch",
                            outcomeText = "The baker raises an eyebrow, laughs, and agrees to pay extra past fifty boxes.",
                            effect = ChildhoodChoiceEffect(persuasion = 3, finance = 2)
                        )
                    )
                ),
                ChildhoodChapter(
                    index = 1,
                    minAgeYears = 15,
                    title = "The Double Shift",
                    prompt = "A coworker calls out sick right before the weekend rush. Your manager eyes you nervously.",
                    choices = listOf(
                        ChildhoodChoice(
                            id = "cover_counter",
                            label = "Cover the counter and keep the line moving",
                            hint = "+4 Discipline, +3 Charisma, pocket cash",
                            riskTag = "Grit",
                            outcomeText = "You juggle orders with a grin for six straight hours and leave exhausted but proud.",
                            effect = ChildhoodChoiceEffect(discipline = 4, charisma = 3, pocketMoneyUsd = 55.0)
                        ),
                        ChildhoodChoice(
                            id = "faster_prep",
                            label = "Set up a faster prep system in back",
                            hint = "+4 Smarts, +3 Discipline",
                            riskTag = "Process",
                            outcomeText = "Stacking trays by size cuts wait times in half and saves the whole evening rush.",
                            effect = ChildhoodChoiceEffect(smarts = 4, discipline = 3)
                        )
                    )
                ),
                ChildhoodChapter(
                    index = 2,
                    minAgeYears = 17,
                    title = "The Recommendation Letter",
                    prompt = "Your final shift before senior exams closes out. The old wall punch clock ticks quietly behind you.",
                    choices = listOf(
                        ChildhoodChoice(
                            id = "ask_reference",
                            label = "Ask for a signed reference",
                            hint = "+4 Persuasion, +3 Discipline",
                            riskTag = "Career",
                            outcomeText = "Your manager signs a crisp note and lets you keep your final stamped timecard.",
                            effect = ChildhoodChoiceEffect(persuasion = 4, discipline = 3)
                        ),
                        ChildhoodChoice(
                            id = "train_rookie",
                            label = "Train the new hire properly first",
                            hint = "+5 Karma, +3 Charisma",
                            riskTag = "Mentor",
                            outcomeText = "Showing the rookie every shortcut earns you a grateful hug and your keepsake timecard.",
                            effect = ChildhoodChoiceEffect(karma = 5, charisma = 3)
                        )
                    )
                )
            )
        ),
        ChildhoodStory(
            id = "cram_school_exam",
            title = "The Cram School Exam",
            keepsakeId = MemoryKeepsakeIds.LUCKY_EXAM_PENCIL,
            chapters = listOf(
                ChildhoodChapter(
                    index = 0,
                    minAgeYears = 13,
                    title = "The Mock Ranking",
                    prompt = "Midterm scores go up on the hallway board. You landed right in the middle of the pack.",
                    choices = listOf(
                        ChildhoodChoice(
                            id = "strict_schedule",
                            label = "Build a strict evening study schedule",
                            hint = "+4 Discipline, +3 Smarts",
                            riskTag = "Focus",
                            outcomeText = "You tape a color-coded grid above your desk and stick to every block.",
                            effect = ChildhoodChoiceEffect(discipline = 4, smarts = 3)
                        ),
                        ChildhoodChoice(
                            id = "study_group",
                            label = "Join a study group with top students",
                            hint = "+3 Smarts, +3 Charisma",
                            riskTag = "Team",
                            outcomeText = "Debating tough problems over cheap tea makes the chapters finally click.",
                            effect = ChildhoodChoiceEffect(smarts = 3, charisma = 3)
                        )
                    )
                ),
                ChildhoodChapter(
                    index = 1,
                    minAgeYears = 15,
                    title = "Sleepless Week",
                    prompt = "Two major exams fall on the same morning. Everyone is swapping sketchy answer sheets.",
                    choices = listOf(
                        ChildhoodChoice(
                            id = "grind_clean",
                            label = "Ignore shortcuts and grind weak chapters",
                            hint = "+5 Karma, +4 Smarts, -2 Health",
                            riskTag = "Honest",
                            outcomeText = "Your eyes burn from reading till dawn, yet every answer you write is genuinely yours.",
                            effect = ChildhoodChoiceEffect(karma = 5, smarts = 4, health = -2)
                        ),
                        ChildhoodChoice(
                            id = "trade_notes",
                            label = "Trade clean summaries with classmates",
                            hint = "+4 Smarts, +3 Persuasion",
                            riskTag = "Smart",
                            outcomeText = "Splitting up review notes legally doubles what everyone remembers on test day.",
                            effect = ChildhoodChoiceEffect(smarts = 4, persuasion = 3)
                        )
                    )
                ),
                ChildhoodChapter(
                    index = 2,
                    minAgeYears = 17,
                    title = "Envelope Day",
                    prompt = "Pre-college qualifying results sit on the kitchen table beside your stubby wooden exam pencil.",
                    choices = listOf(
                        ChildhoodChoice(
                            id = "read_calmly",
                            label = "Read calmly and plan your next move",
                            hint = "+5 Discipline, +4 Happiness",
                            riskTag = "Poised",
                            outcomeText = "Whether top seat or waitlist, you know how to prepare. You pocket the lucky exam pencil.",
                            effect = ChildhoodChoiceEffect(discipline = 5, happiness = 4)
                        ),
                        ChildhoodChoice(
                            id = "tell_family",
                            label = "Open it together with your family",
                            hint = "+4 Happiness, +5 Family closeness",
                            riskTag = "Warmth",
                            outcomeText = "The table erupts in cheers and relief, and you tuck the worn exam pencil away safely.",
                            effect = ChildhoodChoiceEffect(happiness = 4, familyCloseness = 5)
                        )
                    )
                )
            )
        ),
        ChildhoodStory(
            id = "locker_room_bench",
            title = "The Locker Room Bench",
            keepsakeId = MemoryKeepsakeIds.FRAYED_SWEATBAND,
            chapters = listOf(
                ChildhoodChapter(
                    index = 0,
                    minAgeYears = 13,
                    title = "Cut From Varsity",
                    prompt = "Your name is not on the starting roster. The coach leaves a backup clipboard on the bench.",
                    choices = listOf(
                        ChildhoodChoice(
                            id = "extra_laps",
                            label = "Run extra laps alone after school",
                            hint = "+4 Athletics, +3 Strength, +2 Discipline",
                            riskTag = "Drive",
                            outcomeText = "You time yourself against the setting sun until your lungs stop protesting.",
                            effect = ChildhoodChoiceEffect(athletics = 4, strength = 3, discipline = 2)
                        ),
                        ChildhoodChoice(
                            id = "study_plays",
                            label = "Help manage drills and study plays",
                            hint = "+3 Smarts, +3 Athletics",
                            riskTag = "Tactics",
                            outcomeText = "Watching from the sideline reveals spacing patterns nobody notices at full speed.",
                            effect = ChildhoodChoiceEffect(smarts = 3, athletics = 3)
                        )
                    )
                ),
                ChildhoodChapter(
                    index = 1,
                    minAgeYears = 15,
                    title = "Cramped Up at Half",
                    prompt = "Your legs lock up during the biggest match of the season while your rival sprints past.",
                    choices = listOf(
                        ChildhoodChoice(
                            id = "stretch_smart",
                            label = "Sub out smartly and stretch properly",
                            hint = "+3 Health, +4 Discipline",
                            riskTag = "Smart",
                            outcomeText = "Protecting your body keeps you sharp for the rematch instead of sidelined for months.",
                            effect = ChildhoodChoiceEffect(health = 3, discipline = 4)
                        ),
                        ChildhoodChoice(
                            id = "push_through",
                            label = "Push through the final five minutes",
                            hint = "+5 Strength, +3 Athletics, -3 Health",
                            riskTag = "All-In",
                            outcomeText = "Every stride burns, yet your last hustle play brings the whole bench to its feet.",
                            effect = ChildhoodChoiceEffect(strength = 5, athletics = 3, health = -3)
                        )
                    )
                ),
                ChildhoodChapter(
                    index = 2,
                    minAgeYears = 17,
                    title = "The Last Whistle",
                    prompt = "The final home game ends under bright stadium lights. The coach tosses you a worn sweatband.",
                    choices = listOf(
                        ChildhoodChoice(
                            id = "thank_rookies",
                            label = "Lead the cool-down and thank the rookies",
                            hint = "+4 Charisma, +4 Happiness, +3 Athletics",
                            riskTag = "Captain",
                            outcomeText = "The younger squad chants your name as you knot the frayed sweatband around your wrist.",
                            effect = ChildhoodChoiceEffect(charisma = 4, happiness = 4, athletics = 3)
                        ),
                        ChildhoodChoice(
                            id = "last_sprint",
                            label = "Lock in one final personal-best sprint",
                            hint = "+5 Strength, +4 Athletics",
                            riskTag = "Peak",
                            outcomeText = "You shave a full second off your mark and save the frayed sweatband as proof.",
                            effect = ChildhoodChoiceEffect(strength = 5, athletics = 4)
                        )
                    )
                )
            )
        ),
        ChildhoodStory(
            id = "secondhand_passport_stamp",
            title = "The Secondhand Passport Stamp",
            keepsakeId = MemoryKeepsakeIds.TORN_BOARDING_STUB,
            chapters = listOf(
                ChildhoodChapter(
                    index = 0,
                    minAgeYears = 13,
                    title = "The Pin Map",
                    prompt = "An older cousin leaves a battered atlas full of ferry stubs and cafe doodles on your desk.",
                    choices = listOf(
                        ChildhoodChoice(
                            id = "trace_routes",
                            label = "Trace routes and compare currency rates",
                            hint = "+3 Smarts, +3 Finance",
                            riskTag = "Planner",
                            outcomeText = "You start realizing how far a single day of savings can stretch across a border.",
                            effect = ChildhoodChoiceEffect(smarts = 3, finance = 3)
                        ),
                        ChildhoodChoice(
                            id = "practice_greetings",
                            label = "Practice foreign greetings out loud",
                            hint = "+4 Charisma, +2 Persuasion",
                            riskTag = "Social",
                            outcomeText = "Your accent stumbles at first, then turns surprisingly confident by page twenty.",
                            effect = ChildhoodChoiceEffect(charisma = 4, persuasion = 2)
                        )
                    )
                ),
                ChildhoodChapter(
                    index = 1,
                    minAgeYears = 15,
                    title = "The Missed Bus",
                    prompt = "On a school exchange day trip, your group splits up and you get stranded across town.",
                    choices = listOf(
                        ChildhoodChoice(
                            id = "ask_locals",
                            label = "Ask locals directions back to the depot",
                            hint = "+4 Persuasion, +3 Street Smarts",
                            riskTag = "Bold",
                            outcomeText = "A smiling baker sketches the backstreet shortcut on a napkin and waves you onward.",
                            effect = ChildhoodChoiceEffect(persuasion = 4, streetSmarts = 3)
                        ),
                        ChildhoodChoice(
                            id = "read_map",
                            label = "Read the transit map calmly and walk",
                            hint = "+4 Smarts, +3 Discipline",
                            riskTag = "Calm",
                            outcomeText = "You arrive back five minutes before departure without breaking a sweat.",
                            effect = ChildhoodChoiceEffect(smarts = 4, discipline = 3)
                        )
                    )
                ),
                ChildhoodChapter(
                    index = 2,
                    minAgeYears = 17,
                    title = "One-Way Horizon",
                    prompt = "Before college begins, you tuck a folded, torn boarding stub inside the cover of the atlas.",
                    choices = listOf(
                        ChildhoodChoice(
                            id = "promise_abroad",
                            label = "Promise to build life abroad someday",
                            hint = "+4 Happiness, +3 Discipline",
                            riskTag = "Dream",
                            outcomeText = "The torn boarding stub stays flat in your pocket, making the world feel reachable.",
                            effect = ChildhoodChoiceEffect(happiness = 4, discipline = 3)
                        ),
                        ChildhoodChoice(
                            id = "research_markets",
                            label = "Research housing and job markets early",
                            hint = "+4 Finance, +3 Smarts",
                            riskTag = "Ready",
                            outcomeText = "You know the real relocation costs long before packing a bag, keeping the torn stub.",
                            effect = ChildhoodChoiceEffect(finance = 4, smarts = 3)
                        )
                    )
                )
            )
        ),
        ChildhoodStory(
            id = "garage_repair_project",
            title = "The Garage Repair Project",
            keepsakeId = MemoryKeepsakeIds.OILED_SOCKET_WRENCH,
            chapters = listOf(
                ChildhoodChapter(
                    index = 0,
                    minAgeYears = 13,
                    title = "Dead Starter",
                    prompt = "A relative lets you poke around an old hatchback that has not turned over in two winters.",
                    choices = listOf(
                        ChildhoodChoice(
                            id = "check_cables",
                            label = "Check battery cables and rust first",
                            hint = "+4 Smarts, +2 Discipline",
                            riskTag = "Inspect",
                            outcomeText = "Cleaning a stubborn white crust off one terminal brings the dashboard lights back to life.",
                            effect = ChildhoodChoiceEffect(smarts = 4, discipline = 2)
                        ),
                        ChildhoodChoice(
                            id = "catalog_parts",
                            label = "Clean out and catalog missing parts",
                            hint = "+3 Discipline, +2 Finance",
                            riskTag = "Order",
                            outcomeText = "Every bolt sits in its own labeled jar, saving hours of guesswork later.",
                            effect = ChildhoodChoiceEffect(discipline = 3, finance = 2)
                        )
                    )
                ),
                ChildhoodChapter(
                    index = 1,
                    minAgeYears = 15,
                    title = "Junkyard Hunt",
                    prompt = "A mechanic quotes triple what you saved for a single alternator bracket.",
                    choices = listOf(
                        ChildhoodChoice(
                            id = "haggle_scrapyard",
                            label = "Haggle at the scrapyard for a used part",
                            hint = "+4 Persuasion, +3 Finance, +2 Street Smarts",
                            riskTag = "Barter",
                            outcomeText = "After digging through three dusty rows, you score a solid bracket for pocket change.",
                            effect = ChildhoodChoiceEffect(persuasion = 4, finance = 3, streetSmarts = 2)
                        ),
                        ChildhoodChoice(
                            id = "save_sealed",
                            label = "Save up for the reliable sealed unit",
                            hint = "+4 Discipline, +3 Finance",
                            riskTag = "Quality",
                            outcomeText = "Buying once and doing it right keeps your wallet calmer in the long run.",
                            effect = ChildhoodChoiceEffect(discipline = 4, finance = 3)
                        )
                    )
                ),
                ChildhoodChapter(
                    index = 2,
                    minAgeYears = 17,
                    title = "First Ignition",
                    prompt = "You twist the key on a quiet Sunday evening. The engine coughs twice, then hums steady.",
                    choices = listOf(
                        ChildhoodChoice(
                            id = "calm_loop",
                            label = "Take a calm loop around the block",
                            hint = "+5 Happiness, +3 Discipline",
                            riskTag = "Cruise",
                            outcomeText = "Nothing rattles. You wipe down the oiled socket wrench and slip it into your keepsakes.",
                            effect = ChildhoodChoiceEffect(happiness = 5, discipline = 3)
                        ),
                        ChildhoodChoice(
                            id = "sell_spares",
                            label = "Detail the paint and sell spare parts",
                            hint = "+4 Finance, pocket cash",
                            riskTag = "Profit",
                            outcomeText = "Leftover spares cover your oil change twice over, and the oiled wrench stays yours.",
                            effect = ChildhoodChoiceEffect(finance = 4, pocketMoneyUsd = 60.0)
                        )
                    )
                )
            )
        ),
        ChildhoodStory(
            id = "rooftop_mixtape",
            title = "The Rooftop Mixtape",
            keepsakeId = MemoryKeepsakeIds.SCRATCHED_CASSETTE,
            chapters = listOf(
                ChildhoodChapter(
                    index = 0,
                    minAgeYears = 13,
                    title = "Borrowed Headphones",
                    prompt = "Someone passes you one earbud on the bus ride home every morning for a month.",
                    choices = listOf(
                        ChildhoodChoice(
                            id = "swap_songs",
                            label = "Swap songs back and learn their taste",
                            hint = "+4 Charisma, +3 Happiness",
                            riskTag = "Spark",
                            outcomeText = "The commute suddenly feels ten minutes shorter whenever you sit near the window.",
                            effect = ChildhoodChoiceEffect(charisma = 4, happiness = 3)
                        ),
                        ChildhoodChoice(
                            id = "write_lyrics",
                            label = "Write down lyrics on the quiet ride",
                            hint = "+4 Arts, +2 Happiness",
                            riskTag = "Lyric",
                            outcomeText = "Your notebook fills with honest lines you never expected to show anyone.",
                            effect = ChildhoodChoiceEffect(arts = 4, happiness = 2)
                        )
                    )
                ),
                ChildhoodChapter(
                    index = 1,
                    minAgeYears = 15,
                    title = "The Awkward Silence",
                    prompt = "A rumor spreads after lunch, and the two of you stop sitting at the same table.",
                    choices = listOf(
                        ChildhoodChoice(
                            id = "clear_air",
                            label = "Clear the air honestly face to face",
                            hint = "+5 Persuasion, +4 Karma, +3 Happiness",
                            riskTag = "Honest",
                            outcomeText = "It feels terrifying for thirty seconds, then the whole misunderstanding melts away.",
                            effect = ChildhoodChoiceEffect(persuasion = 5, karma = 4, happiness = 3)
                        ),
                        ChildhoodChoice(
                            id = "give_space",
                            label = "Give them space and keep your dignity",
                            hint = "+4 Discipline, +3 Smarts",
                            riskTag = "Mature",
                            outcomeText = "Stepping back calmly teaches you how much quiet self-respect matters.",
                            effect = ChildhoodChoiceEffect(discipline = 4, smarts = 3)
                        )
                    )
                ),
                ChildhoodChapter(
                    index = 2,
                    minAgeYears = 17,
                    title = "Graduation Eve",
                    prompt = "Before everyone scatters to different cities, you hand back the scratched cassette case.",
                    choices = listOf(
                        ChildhoodChoice(
                            id = "leave_note",
                            label = "Leave a genuine note thanking them",
                            hint = "+5 Happiness, +4 Karma",
                            riskTag = "Warm",
                            outcomeText = "They press the scratched cassette right back into your hand with a smile.",
                            effect = ChildhoodChoiceEffect(happiness = 5, karma = 4)
                        ),
                        ChildhoodChoice(
                            id = "promise_friends",
                            label = "Promise to stay real friends anyway",
                            hint = "+4 Charisma, +4 Happiness",
                            riskTag = "Bond",
                            outcomeText = "You trade laughs on the rooftop until sunset and keep the scratched cassette forever.",
                            effect = ChildhoodChoiceEffect(charisma = 4, happiness = 4)
                        )
                    )
                )
            )
        ),
        ChildhoodStory(
            id = "arcade_token_jar",
            title = "The Arcade Token Jar",
            keepsakeId = MemoryKeepsakeIds.FADED_ARCADE_TOKEN,
            chapters = listOf(
                ChildhoodChapter(
                    index = 0,
                    minAgeYears = 13,
                    title = "Last Credit",
                    prompt = "You have one coin left at the corner arcade while everyone watches the claw machine.",
                    choices = listOf(
                        ChildhoodChoice(
                            id = "line_angle",
                            label = "Line up the angle patiently",
                            hint = "+3 Discipline, +2 Smarts",
                            riskTag = "Aim",
                            outcomeText = "You miss by half an inch, yet notice the exact spring tension for next time.",
                            effect = ChildhoodChoiceEffect(discipline = 3, smarts = 2)
                        ),
                        ChildhoodChoice(
                            id = "rhythm_score",
                            label = "Chase the rhythm game high score",
                            hint = "+4 Happiness, +2 Arts",
                            riskTag = "Flow",
                            outcomeText = "Half the aisle cheers as your initials lock into the top five.",
                            effect = ChildhoodChoiceEffect(happiness = 4, arts = 2)
                        )
                    )
                ),
                ChildhoodChapter(
                    index = 1,
                    minAgeYears = 15,
                    title = "The Side Bet",
                    prompt = "Older teens start wagering lunch money on table football behind the bleachers.",
                    choices = listOf(
                        ChildhoodChoice(
                            id = "track_odds",
                            label = "Track patterns before one small play",
                            hint = "+4 Street Smarts, +3 Finance",
                            riskTag = "Odds",
                            outcomeText = "Spotting who rushes the midfield wins your lunch back cleanly with no ego.",
                            effect = ChildhoodChoiceEffect(streetSmarts = 4, finance = 3)
                        ),
                        ChildhoodChoice(
                            id = "walk_away",
                            label = "Walk away and laugh off the teasing",
                            hint = "+5 Discipline, +3 Karma",
                            riskTag = "Fold",
                            outcomeText = "Keeping your cash beats feeding a bad streak any afternoon.",
                            effect = ChildhoodChoiceEffect(discipline = 5, karma = 3)
                        )
                    )
                ),
                ChildhoodChapter(
                    index = 2,
                    minAgeYears = 17,
                    title = "House Rules",
                    prompt = "Closing night at the arcade: the manager lets you keep the faded lucky token from the jar.",
                    choices = listOf(
                        ChildhoodChoice(
                            id = "respect_odds",
                            label = "Keep it to remind you to respect odds",
                            hint = "+4 Discipline, +3 Finance",
                            riskTag = "Wise",
                            outcomeText = "Knowing when to play and when to cash out is worth more than a jackpot.",
                            effect = ChildhoodChoiceEffect(discipline = 4, finance = 3)
                        ),
                        ChildhoodChoice(
                            id = "toss_laugh",
                            label = "Toss it once for luck and step out",
                            hint = "+5 Happiness, +3 Charisma",
                            riskTag = "Lucky",
                            outcomeText = "Heads on the sidewalk under the neon glow. You pocket the faded arcade token.",
                            effect = ChildhoodChoiceEffect(happiness = 5, charisma = 3)
                        )
                    )
                )
            )
        )
    )

    private val byIdMap: Map<String, ChildhoodStory> = all.associateBy { it.id }

    fun storyById(id: String?): ChildhoodStory? = if (id == null) null else byIdMap[id]

    fun pickRandomStoryId(r: Random): String = all[r.nextInt(all.size)].id

    fun isDecisionId(decisionId: String): Boolean = decisionId.startsWith(DECISION_PREFIX)

    fun dueChapter(state: LifeState, newAgeYears: Int): Pair<ChildhoodStory, ChildhoodChapter>? {
        if (state.completedTeenStories.isNotEmpty()) return null
        if (newAgeYears < MIN_TEEN_AGE_YEARS || newAgeYears > MAX_TEEN_AGE_YEARS) return null
        val story = storyById(state.activeTeenStoryId) ?: return null
        val chapter = story.chapters.getOrNull(state.teenStoryChapter) ?: return null
        return if (newAgeYears >= chapter.minAgeYears) story to chapter else null
    }

    fun toPendingDecision(story: ChildhoodStory, chapter: ChildhoodChapter): PendingDecision =
        PendingDecision(
            id = "$DECISION_PREFIX${story.id}:${chapter.index}",
            category = EventCategory.MILESTONE,
            title = "${story.title}: ${chapter.title}",
            prompt = chapter.prompt,
            choices = chapter.choices.map { c ->
                DecisionChoice(
                    id = c.id,
                    label = c.label,
                    hint = c.hint,
                    riskTag = c.riskTag
                )
            }
        )

    fun resolveChoice(
        state: LifeState,
        decisionId: String,
        choiceId: String,
        knownKeepsakeIds: Set<String>
    ): ChildhoodResolution? {
        if (!isDecisionId(decisionId)) return null
        val parts = decisionId.removePrefix(DECISION_PREFIX).split(":")
        val storyId = parts.getOrNull(0) ?: return null
        val chapterIdx = parts.getOrNull(1)?.toIntOrNull() ?: return null
        val story = storyById(storyId) ?: return null
        val chapter = story.chapters.getOrNull(chapterIdx) ?: return null
        val choice = chapter.choices.firstOrNull { it.id == choiceId } ?: chapter.choices.first()
        val eff = choice.effect

        val stats = state.stats.copy(
            health = state.stats.health + eff.health,
            happiness = state.stats.happiness + eff.happiness,
            smarts = state.stats.smarts + eff.smarts,
            strength = state.stats.strength + eff.strength,
            charisma = state.stats.charisma + eff.charisma,
            karma = state.stats.karma + eff.karma,
            discipline = state.stats.discipline + eff.discipline
        ).clamped()

        val skills = state.skills.copy(
            coding = state.skills.coding + eff.coding,
            finance = state.skills.finance + eff.finance,
            athletics = state.skills.athletics + eff.athletics,
            arts = state.skills.arts + eff.arts,
            persuasion = state.skills.persuasion + eff.persuasion,
            streetSmarts = state.skills.streetSmarts + eff.streetSmarts
        ).clamped()

        val addedCash = if (eff.pocketMoneyUsd > 0.0) {
            SimulationEngine.localFxFromUsd(eff.pocketMoneyUsd, state.country)
        } else {
            0.0
        }
        val money = state.money + addedCash
        val fame = (state.fame + eff.fame).coerceIn(0, 100)
        val relationships = if (eff.familyCloseness != 0) {
            state.relationships.map { rel ->
                if (rel.isAlive && (rel.role == RelationRole.MOTHER || rel.role == RelationRole.FATHER || rel.role == RelationRole.SIBLING)) {
                    rel.copy(closeness = (rel.closeness + eff.familyCloseness).coerceIn(0, 100))
                } else {
                    rel
                }
            }
        } else {
            state.relationships
        }

        val deltas = buildList {
            if (eff.health != 0) add("${signed(eff.health)} Health")
            if (eff.happiness != 0) add("${signed(eff.happiness)} Happiness")
            if (eff.smarts != 0) add("${signed(eff.smarts)} Smarts")
            if (eff.strength != 0) add("${signed(eff.strength)} Strength")
            if (eff.charisma != 0) add("${signed(eff.charisma)} Charisma")
            if (eff.karma != 0) add("${signed(eff.karma)} Karma")
            if (eff.discipline != 0) add("${signed(eff.discipline)} Discipline")
            if (eff.coding != 0) add("${signed(eff.coding)} Coding")
            if (eff.finance != 0) add("${signed(eff.finance)} Finance")
            if (eff.athletics != 0) add("${signed(eff.athletics)} Athletics")
            if (eff.arts != 0) add("${signed(eff.arts)} Arts")
            if (eff.persuasion != 0) add("${signed(eff.persuasion)} Persuasion")
            if (eff.streetSmarts != 0) add("${signed(eff.streetSmarts)} Street Smarts")
            if (eff.fame != 0) add("${signed(eff.fame)} Fame")
            if (eff.familyCloseness != 0) add("${signed(eff.familyCloseness)} Family closeness")
            if (addedCash > 0.0) add("+${SimulationEngine.formatMoney(addedCash, state.country.currencySymbol)}")
        }

        val isFinalChapter = chapterIdx >= story.chapters.lastIndex
        val keepsake = if (isFinalChapter) MemoryKeepsakeCatalog.byId(story.keepsakeId) else null
        val alreadyOwned = keepsake != null &&
            (knownKeepsakeIds.contains(keepsake.id) || state.inheritedKeepsakes.contains(keepsake.id))

        val finalOutcome = if (keepsake != null) {
            if (alreadyOwned) {
                "${choice.outcomeText} Familiar Memory: ${keepsake.name} is already in your Collectibles."
            } else {
                "${choice.outcomeText} Memory Earned: ${keepsake.name} (saved to Collectibles, 0% inheritance tax)."
            }
        } else {
            choice.outcomeText
        }

        val finalDelta = buildList {
            addAll(deltas)
            if (keepsake != null && !alreadyOwned) {
                add("Keepsake: ${keepsake.name}")
            }
        }.joinToString(", ")

        return ChildhoodResolution(
            stats = stats,
            skills = skills,
            money = money,
            fame = fame,
            relationships = relationships,
            title = "${story.title}: ${chapter.title}",
            outcomeText = finalOutcome,
            deltaSummary = finalDelta,
            storyCompleted = isFinalChapter,
            unlockedKeepsakeId = if (isFinalChapter && !alreadyOwned) story.keepsakeId else null
        )
    }

    private fun signed(value: Int): String = if (value > 0) "+$value" else "$value"
}
