package com.example.domain.engine

import com.example.domain.model.*
import kotlin.random.Random

data class ChildhoodChoiceEffect(
    val health: Int = 0,
    val happiness: Int = 0,
    val smarts: Int = 0,
    val strength: Int = 0,
    val charisma: Int = 0,
    val karma: Int = 0,
    val discipline: Int = 0,
    val coding: Int = 0,
    val finance: Int = 0,
    val athletics: Int = 0,
    val arts: Int = 0,
    val persuasion: Int = 0,
    val streetSmarts: Int = 0,
    val fame: Int = 0,
    val familyCloseness: Int = 0,
    val pocketMoneyUsd: Double = 0.0
)

data class ChildhoodChoice(
    val id: String,
    val label: String,
    val hint: String,
    val riskTag: String,
    val outcomeText: String,
    val effect: ChildhoodChoiceEffect
)

data class ChildhoodChapter(
    val index: Int,
    val minAgeYears: Int,
    val title: String,
    val prompt: String,
    val choices: List<ChildhoodChoice>
)

data class ChildhoodStory(
    val id: String,
    val title: String,
    val keepsakeId: String,
    val chapters: List<ChildhoodChapter>
)

data class ChildhoodResolution(
    val stats: RpgStats,
    val skills: SkillSet,
    val money: Double,
    val fame: Int,
    val relationships: List<RelationshipPerson>,
    val title: String,
    val outcomeText: String,
    val deltaSummary: String,
    val storyCompleted: Boolean,
    val unlockedKeepsakeId: String?
)

object ChildhoodStories {
    const val DECISION_PREFIX = "childhood_story:"
    const val MAX_CHILDHOOD_AGE_YEARS = 12

    val all: List<ChildhoodStory> = listOf(
        ChildhoodStory(
            id = "tin_can_radio",
            title = "The Tin Can Radio",
            keepsakeId = MemoryKeepsakeIds.BRASS_CRYSTAL_RADIO,
            chapters = listOf(
                ChildhoodChapter(
                    index = 0,
                    minAgeYears = 5,
                    title = "The Broken Dial",
                    prompt = "You find a cracked transistor radio in the back of a closet. It only whistles static.",
                    choices = listOf(
                        ChildhoodChoice(
                            id = "pry_open",
                            label = "Pry it open carefully",
                            hint = "+2 Smarts, +2 Coding",
                            riskTag = "Tinker",
                            outcomeText = "Inside sits a copper coil and dusty switches. You trace every wire with your fingertip.",
                            effect = ChildhoodChoiceEffect(smarts = 2, coding = 2)
                        ),
                        ChildhoodChoice(
                            id = "ask_parent",
                            label = "Ask a parent how radios work",
                            hint = "+2 Smarts, +4 Family closeness",
                            riskTag = "Curious",
                            outcomeText = "You sit together at the kitchen table sketching waves and dials on scrap paper.",
                            effect = ChildhoodChoiceEffect(smarts = 2, familyCloseness = 4)
                        )
                    )
                ),
                ChildhoodChapter(
                    index = 1,
                    minAgeYears = 8,
                    title = "Midnight Signal",
                    prompt = "After replacing a loose wire with foil, a faint numbers broadcast crackles through your bedroom.",
                    choices = listOf(
                        ChildhoodChoice(
                            id = "log_patterns",
                            label = "Log the patterns in a notebook",
                            hint = "+3 Smarts, +3 Coding, +2 Discipline",
                            riskTag = "Focus",
                            outcomeText = "You map out repeating tones night after night until the intervals make sense.",
                            effect = ChildhoodChoiceEffect(smarts = 3, coding = 3, discipline = 2)
                        ),
                        ChildhoodChoice(
                            id = "test_antenna",
                            label = "Test antenna angles on the window",
                            hint = "+4 Coding, +2 Happiness",
                            riskTag = "Experiment",
                            outcomeText = "Balancing a bent hanger by the curtain pulls in three distant stations clear as glass.",
                            effect = ChildhoodChoiceEffect(coding = 4, happiness = 2)
                        )
                    )
                ),
                ChildhoodChapter(
                    index = 2,
                    minAgeYears = 11,
                    title = "The Science Table",
                    prompt = "A school display day is coming up. Your radio works, barely, and a classmate laughs at the taped casing.",
                    choices = listOf(
                        ChildhoodChoice(
                            id = "explain_circuit",
                            label = "Explain the circuit out loud anyway",
                            hint = "+4 Smarts, +4 Coding, +3 Charisma",
                            riskTag = "Confident",
                            outcomeText = "By the time you walk through the crystal detector, the whole table leans in listening.",
                            effect = ChildhoodChoiceEffect(smarts = 4, coding = 4, charisma = 3)
                        ),
                        ChildhoodChoice(
                            id = "tune_live",
                            label = "Tune it live to a weather beacon",
                            hint = "+5 Coding, +4 Happiness",
                            riskTag = "Live Demo",
                            outcomeText = "The room goes quiet as the beacon chimes on cue through your homemade speaker.",
                            effect = ChildhoodChoiceEffect(coding = 5, happiness = 4)
                        )
                    )
                )
            )
        ),
        ChildhoodStory(
            id = "corner_store_ledger",
            title = "The Corner Store Ledger",
            keepsakeId = MemoryKeepsakeIds.RED_PENCIL_LEDGER,
            chapters = listOf(
                ChildhoodChapter(
                    index = 0,
                    minAgeYears = 5,
                    title = "Sticky Coins",
                    prompt = "A local shopkeeper pays you a few small coins for stacking empty crates and hands you a torn tally sheet.",
                    choices = listOf(
                        ChildhoodChoice(
                            id = "count_twice",
                            label = "Count every coin twice",
                            hint = "+2 Finance, +2 Discipline",
                            riskTag = "Careful",
                            outcomeText = "You line them up in neat stacks by size before tucking them into a tin.",
                            effect = ChildhoodChoiceEffect(finance = 2, discipline = 2)
                        ),
                        ChildhoodChoice(
                            id = "split_evenly",
                            label = "Split it with family or a friend",
                            hint = "+2 Karma, +4 Happiness",
                            riskTag = "Generous",
                            outcomeText = "Sharing the reward makes the afternoon snacks taste twice as sweet.",
                            effect = ChildhoodChoiceEffect(karma = 2, happiness = 4)
                        )
                    )
                ),
                ChildhoodChapter(
                    index = 1,
                    minAgeYears = 8,
                    title = "The Discount Bin",
                    prompt = "You spot a crate of dented notebooks sold cheap because the covers are scuffed.",
                    choices = listOf(
                        ChildhoodChoice(
                            id = "resell_school",
                            label = "Buy low and resell to classmates",
                            hint = "+4 Finance, +2 Persuasion, pocket cash",
                            riskTag = "Hustle",
                            outcomeText = "You wrap the corners in tape and turn a tidy little profit before Friday.",
                            effect = ChildhoodChoiceEffect(finance = 4, persuasion = 2, pocketMoneyUsd = 25.0)
                        ),
                        ChildhoodChoice(
                            id = "track_prices",
                            label = "Track weekly prices in a ledger",
                            hint = "+5 Finance, +2 Smarts",
                            riskTag = "Analyst",
                            outcomeText = "Watching margins rise and fall in red ink feels like reading a secret map.",
                            effect = ChildhoodChoiceEffect(finance = 5, smarts = 2)
                        )
                    )
                ),
                ChildhoodChapter(
                    index = 2,
                    minAgeYears = 11,
                    title = "Short by One Note",
                    prompt = "At closing time, the shop's tally is off. You notice a supplier double-billed two boxes of tea.",
                    choices = listOf(
                        ChildhoodChoice(
                            id = "point_out",
                            label = "Point out the error honestly",
                            hint = "+6 Karma, +4 Finance",
                            riskTag = "Integrity",
                            outcomeText = "The shopkeeper nods slowly and gifts you the worn red pencil ledger you kept using.",
                            effect = ChildhoodChoiceEffect(karma = 6, finance = 4)
                        ),
                        ChildhoodChoice(
                            id = "bulk_deal",
                            label = "Suggest a bulk discount to recover it",
                            hint = "+5 Finance, +4 Persuasion",
                            riskTag = "Deal",
                            outcomeText = "The supplier agrees to shave next week's invoice, and the shopkeeper hands you the ledger.",
                            effect = ChildhoodChoiceEffect(finance = 5, persuasion = 4)
                        )
                    )
                )
            )
        ),
        ChildhoodStory(
            id = "stray_at_station",
            title = "The Stray at the Station",
            keepsakeId = MemoryKeepsakeIds.WOVEN_COLLAR_BELL,
            chapters = listOf(
                ChildhoodChapter(
                    index = 0,
                    minAgeYears = 5,
                    title = "Rain Under the Bench",
                    prompt = "A shivering stray dog hides beneath the transit awning while everyone walks past.",
                    choices = listOf(
                        ChildhoodChoice(
                            id = "share_lunch",
                            label = "Share half your lunch crust",
                            hint = "+4 Karma, +3 Happiness",
                            riskTag = "Kind",
                            outcomeText = "The dog sniffs once, eats gently from your palm, and thumps its tail against the tile.",
                            effect = ChildhoodChoiceEffect(karma = 4, happiness = 3)
                        ),
                        ChildhoodChoice(
                            id = "sit_beside",
                            label = "Sit quietly until the rain stops",
                            hint = "+3 Happiness, +3 Discipline",
                            riskTag = "Patient",
                            outcomeText = "You wait out the downpour together without saying a word.",
                            effect = ChildhoodChoiceEffect(happiness = 3, discipline = 3)
                        )
                    )
                ),
                ChildhoodChapter(
                    index = 1,
                    minAgeYears = 8,
                    title = "Missing Collar",
                    prompt = "The dog follows you home for weeks, now wearing a frayed ribbon someone tied around its neck.",
                    choices = listOf(
                        ChildhoodChoice(
                            id = "draw_notices",
                            label = "Put up hand-drawn notices",
                            hint = "+4 Karma, +2 Charisma",
                            riskTag = "Helpful",
                            outcomeText = "Neighbors stop to read your crayon flyers and smile at how carefully you drew the ears.",
                            effect = ChildhoodChoiceEffect(karma = 4, charisma = 2)
                        ),
                        ChildhoodChoice(
                            id = "build_shelter",
                            label = "Build a cardboard shelter",
                            hint = "+4 Happiness, +3 Discipline",
                            riskTag = "Care",
                            outcomeText = "Tucked behind the stairwell with an old towel, it finally sleeps soundly.",
                            effect = ChildhoodChoiceEffect(happiness = 4, discipline = 3)
                        )
                    )
                ),
                ChildhoodChapter(
                    index = 2,
                    minAgeYears = 11,
                    title = "Farewell on the Platform",
                    prompt = "Its original owner finally returns to take it away, leaving its tiny brass bell in your palm.",
                    choices = listOf(
                        ChildhoodChoice(
                            id = "wish_well",
                            label = "Wish them well and remember",
                            hint = "+6 Karma, +4 Happiness",
                            riskTag = "Heartfelt",
                            outcomeText = "The bell still chimes faintly in your pocket whenever you walk past the awning.",
                            effect = ChildhoodChoiceEffect(karma = 6, happiness = 4)
                        ),
                        ChildhoodChoice(
                            id = "ask_visit",
                            label = "Ask to visit on weekends",
                            hint = "+4 Charisma, +5 Happiness",
                            riskTag = "Bond",
                            outcomeText = "The owner laughs and writes down their address, letting you keep the woven bell.",
                            effect = ChildhoodChoiceEffect(charisma = 4, happiness = 5)
                        )
                    )
                )
            )
        ),
        ChildhoodStory(
            id = "back_alley_bicycle",
            title = "The Back-Alley Bicycle",
            keepsakeId = MemoryKeepsakeIds.SCUFFED_CHROME_PEDAL,
            chapters = listOf(
                ChildhoodChapter(
                    index = 0,
                    minAgeYears = 5,
                    title = "Wobbly Wheels",
                    prompt = "You inherit a rusted kid's bike with mismatched tires and a bent fender.",
                    choices = listOf(
                        ChildhoodChoice(
                            id = "push_off",
                            label = "Push off without training wheels",
                            hint = "+3 Athletics, +2 Strength, -2 Health",
                            riskTag = "Bold",
                            outcomeText = "You scrape a knee on the curb, blink back tears, and roll ten feet straight on the next try.",
                            effect = ChildhoodChoiceEffect(athletics = 3, strength = 2, health = -2)
                        ),
                        ChildhoodChoice(
                            id = "learn_brakes",
                            label = "Walk it uphill to learn the brakes",
                            hint = "+2 Athletics, +3 Discipline",
                            riskTag = "Steady",
                            outcomeText = "By dusk you trust both levers and glide cleanly to the corner lamppost.",
                            effect = ChildhoodChoiceEffect(athletics = 2, discipline = 3)
                        )
                    )
                ),
                ChildhoodChapter(
                    index = 1,
                    minAgeYears = 8,
                    title = "The Rainy Turn",
                    prompt = "Your chain snaps mid-sprint down a slick alley, sending you skidding across gravel.",
                    choices = listOf(
                        ChildhoodChoice(
                            id = "walk_home",
                            label = "Rinse the scrape and walk home",
                            hint = "+3 Strength, +3 Discipline, +2 Health",
                            riskTag = "Grit",
                            outcomeText = "Pushing dead weight uphill teaches you to shrug off stings and keep moving.",
                            effect = ChildhoodChoiceEffect(strength = 3, discipline = 3, health = 2)
                        ),
                        ChildhoodChoice(
                            id = "fix_chain",
                            label = "Fix the chain with rusty pliers",
                            hint = "+3 Smarts, +3 Athletics",
                            riskTag = "Repair",
                            outcomeText = "Your knuckles end up black with grease, but the rear wheel spins freely again.",
                            effect = ChildhoodChoiceEffect(smarts = 3, athletics = 3)
                        )
                    )
                ),
                ChildhoodChapter(
                    index = 2,
                    minAgeYears = 11,
                    title = "Sunset Loop",
                    prompt = "The older kids challenge you to race around the park perimeter before the streetlamps blink on.",
                    choices = listOf(
                        ChildhoodChoice(
                            id = "kick_hard",
                            label = "Pace and kick on the final straight",
                            hint = "+5 Athletics, +4 Strength",
                            riskTag = "Sprint",
                            outcomeText = "You cross the painted line first, unbolting the worn chrome pedal later as a trophy.",
                            effect = ChildhoodChoiceEffect(athletics = 5, strength = 4)
                        ),
                        ChildhoodChoice(
                            id = "inside_line",
                            label = "Hold the steady inside line",
                            hint = "+3 Health, +4 Discipline",
                            riskTag = "Control",
                            outcomeText = "Others skid wide while you glide cleanly through and save the scuffed chrome pedal.",
                            effect = ChildhoodChoiceEffect(health = 3, discipline = 4)
                        )
                    )
                )
            )
        ),
        ChildhoodStory(
            id = "paper_crane_promise",
            title = "The Paper Crane Promise",
            keepsakeId = MemoryKeepsakeIds.FADED_ORIGAMI_CRANE,
            chapters = listOf(
                ChildhoodChapter(
                    index = 0,
                    minAgeYears = 5,
                    title = "Folded in Half",
                    prompt = "During a long rainy afternoon indoors, an elder teaches you to fold paper cranes when you feel restless.",
                    choices = listOf(
                        ChildhoodChoice(
                            id = "clean_creases",
                            label = "Match every crease cleanly",
                            hint = "+3 Discipline, +2 Happiness",
                            riskTag = "Calm",
                            outcomeText = "The rhythm of folding corner to corner slows your breathing right down.",
                            effect = ChildhoodChoiceEffect(discipline = 3, happiness = 2)
                        ),
                        ChildhoodChoice(
                            id = "messy_fast",
                            label = "Fold a crooked one and laugh",
                            hint = "+4 Happiness, +1 Arts",
                            riskTag = "Playful",
                            outcomeText = "It looks more like a duck than a crane, and the whole room laughs with you.",
                            effect = ChildhoodChoiceEffect(happiness = 4, arts = 1)
                        )
                    )
                ),
                ChildhoodChapter(
                    index = 1,
                    minAgeYears = 8,
                    title = "The Heavy Week",
                    prompt = "Money is tight at home and tempers flare over dinner. Your room feels too loud.",
                    choices = listOf(
                        ChildhoodChoice(
                            id = "fold_twenty",
                            label = "Fold twenty cranes at your desk",
                            hint = "+4 Discipline, +3 Happiness",
                            riskTag = "Stillness",
                            outcomeText = "By the twentieth wing, the tight knot in your chest finally loosens.",
                            effect = ChildhoodChoiceEffect(discipline = 4, happiness = 3)
                        ),
                        ChildhoodChoice(
                            id = "leave_by_cup",
                            label = "Leave one beside a parent's teacup",
                            hint = "+5 Karma, +4 Family closeness",
                            riskTag = "Gentle",
                            outcomeText = "The next morning it still sits on the saucer, neatly straightened.",
                            effect = ChildhoodChoiceEffect(karma = 5, familyCloseness = 4)
                        )
                    )
                ),
                ChildhoodChapter(
                    index = 2,
                    minAgeYears = 11,
                    title = "Window String",
                    prompt = "The last square of foil paper is frayed. You have one chance to fold it before the string goes up.",
                    choices = listOf(
                        ChildhoodChoice(
                            id = "smooth_tears",
                            label = "Smooth the tears and finish slowly",
                            hint = "+5 Discipline, +4 Happiness",
                            riskTag = "Poise",
                            outcomeText = "Its wings tilt slightly, catching the sun like a promise you plan to keep.",
                            effect = ChildhoodChoiceEffect(discipline = 5, happiness = 4)
                        ),
                        ChildhoodChoice(
                            id = "write_promise",
                            label = "Write a quiet promise inside",
                            hint = "+4 Discipline, +3 Smarts, +2 Karma",
                            riskTag = "Vow",
                            outcomeText = "You seal a single steady sentence inside the folds before slipping it into your keepsake box.",
                            effect = ChildhoodChoiceEffect(discipline = 4, smarts = 3, karma = 2)
                        )
                    )
                )
            )
        ),
        ChildhoodStory(
            id = "stage_behind_curtain",
            title = "The Stage Behind the Curtain",
            keepsakeId = MemoryKeepsakeIds.CHIPPED_STAGE_TICKET,
            chapters = listOf(
                ChildhoodChapter(
                    index = 0,
                    minAgeYears = 5,
                    title = "Wrong Line",
                    prompt = "You forget your one sentence in the school play and freeze under a bright warm lamp.",
                    choices = listOf(
                        ChildhoodChoice(
                            id = "improv_line",
                            label = "Make up a funny line on the spot",
                            hint = "+4 Charisma, +2 Arts, +3 Happiness",
                            riskTag = "Improv",
                            outcomeText = "The back row bursts out laughing, and the stage lights suddenly feel friendly.",
                            effect = ChildhoodChoiceEffect(charisma = 4, arts = 2, happiness = 3)
                        ),
                        ChildhoodChoice(
                            id = "awkward_wave",
                            label = "Wave until the crowd smiles",
                            hint = "+3 Charisma, +2 Persuasion",
                            riskTag = "Charm",
                            outcomeText = "Parents clap twice as loud for the honesty of it.",
                            effect = ChildhoodChoiceEffect(charisma = 3, persuasion = 2)
                        )
                    )
                ),
                ChildhoodChapter(
                    index = 1,
                    minAgeYears = 8,
                    title = "Backstage Volunteer",
                    prompt = "Instead of leading, the teacher puts you in charge of handing props to nervous classmates.",
                    choices = listOf(
                        ChildhoodChoice(
                            id = "calm_jokes",
                            label = "Keep everyone calm with jokes",
                            hint = "+4 Persuasion, +3 Charisma",
                            riskTag = "Lead",
                            outcomeText = "Nobody forgets a cue when they walk out grinning.",
                            effect = ChildhoodChoiceEffect(persuasion = 4, charisma = 3)
                        ),
                        ChildhoodChoice(
                            id = "paint_backdrop",
                            label = "Paint the cardboard backdrop",
                            hint = "+5 Arts, +2 Discipline",
                            riskTag = "Craft",
                            outcomeText = "You layer blues and golds across the board until the gym looks like a coastline.",
                            effect = ChildhoodChoiceEffect(arts = 5, discipline = 2)
                        )
                    )
                ),
                ChildhoodChapter(
                    index = 2,
                    minAgeYears = 11,
                    title = "The Open Mic Slot",
                    prompt = "The town hall show runs short by three minutes. The host points backstage right at you.",
                    choices = listOf(
                        ChildhoodChoice(
                            id = "tell_story",
                            label = "Step out and tell a story",
                            hint = "+5 Charisma, +4 Persuasion, +2 Fame",
                            riskTag = "Spotlight",
                            outcomeText = "They clap you offstage and hand you a chipped stub from the opening night roll.",
                            effect = ChildhoodChoiceEffect(charisma = 5, persuasion = 4, fame = 2)
                        ),
                        ChildhoodChoice(
                            id = "rhythm_piece",
                            label = "Perform a quick rhythm piece",
                            hint = "+5 Arts, +3 Charisma, +2 Fame",
                            riskTag = "Encore",
                            outcomeText = "Half the hall taps along, and you pocket the chipped stage ticket afterward.",
                            effect = ChildhoodChoiceEffect(arts = 5, charisma = 3, fame = 2)
                        )
                    )
                )
            )
        ),
        ChildhoodStory(
            id = "midnight_shortcut",
            title = "The Midnight Shortcut",
            keepsakeId = MemoryKeepsakeIds.BENT_BRASS_KEY,
            chapters = listOf(
                ChildhoodChapter(
                    index = 0,
                    minAgeYears = 5,
                    title = "The Locked Gate",
                    prompt = "Your ball bounces over a rusted side fence behind an empty warehouse.",
                    choices = listOf(
                        ChildhoodChoice(
                            id = "slip_plank",
                            label = "Slip through the loose plank",
                            hint = "+3 Street Smarts, -2 Karma",
                            riskTag = "Sneaky",
                            outcomeText = "You retrieve the ball quietly and spot every squeaky board on the way back.",
                            effect = ChildhoodChoiceEffect(streetSmarts = 3, karma = -2)
                        ),
                        ChildhoodChoice(
                            id = "ask_guard",
                            label = "Wait and ask the night guard",
                            hint = "+2 Street Smarts, +3 Karma, +2 Persuasion",
                            riskTag = "Smart",
                            outcomeText = "He tosses it back with a nod and tips you off about the broken streetlight ahead.",
                            effect = ChildhoodChoiceEffect(streetSmarts = 2, karma = 3, persuasion = 2)
                        )
                    )
                ),
                ChildhoodChapter(
                    index = 1,
                    minAgeYears = 8,
                    title = "Fake Watch",
                    prompt = "An older kid tries to trade you a shiny plastic watch for your bus fare.",
                    choices = listOf(
                        ChildhoodChoice(
                            id = "call_bluff",
                            label = "Spot the bluff and call it out",
                            hint = "+4 Street Smarts, +2 Persuasion",
                            riskTag = "Sharp",
                            outcomeText = "His smile drops the second you point out the hollow ticking sound.",
                            effect = ChildhoodChoiceEffect(streetSmarts = 4, persuasion = 2)
                        ),
                        ChildhoodChoice(
                            id = "walk_away",
                            label = "Walk away and memorize the route",
                            hint = "+3 Street Smarts, +3 Discipline",
                            riskTag = "Wary",
                            outcomeText = "You keep your fare and learn every lit shopfront between school and home.",
                            effect = ChildhoodChoiceEffect(streetSmarts = 3, discipline = 3)
                        )
                    )
                ),
                ChildhoodChapter(
                    index = 2,
                    minAgeYears = 11,
                    title = "The Back Door Key",
                    prompt = "You find a bent brass key near a vending shed after dark. The door sits cracked open.",
                    choices = listOf(
                        ChildhoodChoice(
                            id = "peek_leave",
                            label = "Peek inside, take nothing, leave clean",
                            hint = "+5 Street Smarts, +2 Discipline",
                            riskTag = "Cautious",
                            outcomeText = "Knowing when not to push your luck is the real lesson. You keep the bent key.",
                            effect = ChildhoodChoiceEffect(streetSmarts = 5, discipline = 2)
                        ),
                        ChildhoodChoice(
                            id = "lock_up",
                            label = "Lock the latch back up and go",
                            hint = "+4 Street Smarts, +4 Karma",
                            riskTag = "Street Code",
                            outcomeText = "The door clicks shut safely. The bent brass key stays in your pocket as a reminder.",
                            effect = ChildhoodChoiceEffect(streetSmarts = 4, karma = 4)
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
        if (state.completedStories.isNotEmpty()) return null
        if (newAgeYears > MAX_CHILDHOOD_AGE_YEARS) return null
        val story = storyById(state.activeStoryId) ?: return null
        val chapter = story.chapters.getOrNull(state.storyChapter) ?: return null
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
