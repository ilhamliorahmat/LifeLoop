package com.example.domain.engine

import com.example.domain.engine.GeneralEvents.choice
import com.example.domain.model.EventCategory

object EarlyGeneralEvents {
    val all: List<GeneralEventTemplate> by lazy { infantsAndToddlers + earlyChildhood + kids + teens }

    // 12 Infant & Toddler events (Ages 0 to 3) — strictly home/sensory, zero money or errands
    private val infantsAndToddlers = listOf(
        GeneralEventTemplate(
            id = "inf_first_steps", minAgeYears = 0, maxAgeYears = 3, category = EventCategory.MILESTONE,
            title = "Wobbly First Steps",
            prompt = "A soft rug stretches between the sofa and your guardian's open arms.",
            choices = listOf(
                choice("dash", "Reach forward and stumble across", "Builds balance early", "Active", "You tumble straight into a warm hug and laugh.", strength = 2, happiness = 4, athletics = 1),
                choice("crawl", "Crawl over safely instead", "Calm and steady", "Safe", "You take the cozy route and smile proudly.", health = 2, happiness = 2)
            )
        ),
        GeneralEventTemplate(
            id = "inf_thunder", minAgeYears = 0, maxAgeYears = 3, category = EventCategory.HEALTH,
            title = "Loud Thunderstorm",
            prompt = "Rain rattles the window and a sudden clap of thunder shakes the room.",
            choices = listOf(
                choice("listen", "Peek at the bright flashes", "Curious response", "Brave", "The flashing sky catches your eye more than the noise.", smarts = 2, discipline = 1),
                choice("hide", "Cry for a comforting cuddle", "Safe comfort", "Comfort", "A soft blanket helps you settle back down quickly.", happiness = 3, rel = 2)
            )
        ),
        GeneralEventTemplate(
            id = "inf_mashed_peas", minAgeYears = 0, maxAgeYears = 3, category = EventCategory.HEALTH,
            title = "Green Mashed Peas",
            prompt = "A tiny spoonful of bright green mashed peas wobbles toward your face.",
            choices = listOf(
                choice("eat", "Take a brave bite", "Good for health", "Healthy", "It tastes surprisingly sweet after the first try.", health = 3, discipline = 1),
                choice("spit", "Blow a giant raspberry", "Playful chaos", "Messy", "Peas splatter across the high chair while everyone groans and laughs.", happiness = 3, charisma = 1)
            )
        ),
        GeneralEventTemplate(
            id = "inf_stack_blocks", minAgeYears = 0, maxAgeYears = 3, category = EventCategory.MILESTONE,
            title = "Wooden Block Tower",
            prompt = "Four painted wooden blocks sit scattered on the living room mat.",
            choices = listOf(
                choice("build", "Stack them carefully one by one", "Focus and logic", "Smart", "You balance three high before clapping happily.", smarts = 2, discipline = 2),
                choice("knock", "Sweep the whole tower down", "Pure joy", "Playful", "The clatter echoes nicely and you giggle nonstop.", happiness = 4, strength = 1)
            )
        ),
        GeneralEventTemplate(
            id = "inf_bath_splash", minAgeYears = 0, maxAgeYears = 3, category = EventCategory.HEALTH,
            title = "Bubble Bath Splash",
            prompt = "A floating rubber duck bobs past your chin in a warm bubbly tub.",
            choices = listOf(
                choice("splash", "Slap the water with both hands", "Energetic fun", "Splashy", "Soap bubbles rain across the floor and make bath time unforgettable.", happiness = 4, strength = 1),
                choice("pour", "Pour bubbles back and forth in a cup", "Calm focus", "Curious", "You discover how water disappears down the rim.", smarts = 2, happiness = 2)
            )
        ),
        GeneralEventTemplate(
            id = "inf_mirror_face", minAgeYears = 0, maxAgeYears = 3, category = EventCategory.RELATIONSHIP,
            title = "The Baby in the Mirror",
            prompt = "A very familiar small human stares back from the hallway mirror.",
            choices = listOf(
                choice("wave", "Wave and pull a goofy grin", "Social spark", "Playful", "Your mirror twin copies every funny face instantly.", charisma = 2, happiness = 3),
                choice("touch", "Tap the glass curiously", "Observant", "Curious", "You tap the cold reflection trying to figure out where they went.", smarts = 2)
            )
        ),
        GeneralEventTemplate(
            id = "inf_shiny_keys", minAgeYears = 0, maxAgeYears = 3, category = EventCategory.MILESTONE,
            title = "Jingly Brass Keys",
            prompt = "A set of bright jingling keys rests right near your playmat.",
            choices = listOf(
                choice("shake", "Shake them like a tambourine", "Rhythm play", "Musical", "You keep a cheerful bouncing beat for five whole minutes.", arts = 2, happiness = 3),
                choice("hand_back", "Hand them back when asked", "Sweet habit", "Kind", "You get a huge smile and extra playtime.", karma = 2, rel = 2)
            )
        ),
        GeneralEventTemplate(
            id = "inf_lullaby", minAgeYears = 0, maxAgeYears = 3, category = EventCategory.HEALTH,
            title = "Bedtime Lullaby",
            prompt = "The room dims and a soft humming melody floats over your crib.",
            choices = listOf(
                choice("sleep", "Drift right off to sleep", "Restful night", "Calm", "You sleep deeply and wake up beaming.", health = 3, happiness = 2),
                choice("hum", "Babble along with the tune", "Early voice", "Arts", "Your squeaky notes turn the lullaby into a duet.", arts = 2, charisma = 1)
            )
        ),
        GeneralEventTemplate(
            id = "inf_puppy_lick", minAgeYears = 0, maxAgeYears = 3, category = EventCategory.RELATIONSHIP,
            title = "Friendly Dog Kiss",
            prompt = "A gentle fluffy dog sniffs your tiny sneakers and wags wildly.",
            choices = listOf(
                choice("pet", "Reach out with a gentle pat", "Warm bond", "Sweet", "The dog leans happily against your lap.", happiness = 4, karma = 2),
                choice("lean_back", "Scrunch up and wiggle away", "Cautious", "Safe", "You watch the tail wag from a safe cozy distance.", discipline = 1, health = 1)
            )
        ),
        GeneralEventTemplate(
            id = "inf_rolling_ball", minAgeYears = 0, maxAgeYears = 3, category = EventCategory.MILESTONE,
            title = "Bright Red Ball",
            prompt = "A soft foam ball rolls across the hallway and bumps into your foot.",
            choices = listOf(
                choice("kick", "Push it back hard", "Early coordination", "Active", "The ball bounces off the doorway and everyone cheers.", athletics = 2, strength = 1, happiness = 2),
                choice("hug", "Hug the ball like a pillow", "Quiet comfort", "Cozy", "You decide the ball is yours for the afternoon.", happiness = 3)
            )
        ),
        GeneralEventTemplate(
            id = "inf_picture_book", minAgeYears = 0, maxAgeYears = 3, category = EventCategory.MILESTONE,
            title = "Animal Picture Book",
            prompt = "Colorful cardboard pages flip open to a giant yellow giraffe.",
            choices = listOf(
                choice("point", "Point at every animal noise", "Early words", "Smart", "You repeat the lion roar louder than anyone expected.", smarts = 2, charisma = 1),
                choice("chew", "Test the corner of the page", "Toddler science", "Goofy", "Cardboard tastes bland, though it makes a funny crunch.", happiness = 2, health = -1)
            )
        ),
        GeneralEventTemplate(
            id = "inf_peekaboo", minAgeYears = 0, maxAgeYears = 3, category = EventCategory.RELATIONSHIP,
            title = "Peekaboo Champion",
            prompt = "Hands vanish behind a towel, then pop right back out.",
            choices = listOf(
                choice("laugh", "Burst into unstoppable giggles", "Bonding joy", "Happy", "Round after round turns the living room loud with laughter.", happiness = 4, rel = 2),
                choice("pull", "Tug the towel away yourself", "Problem solver", "Smart", "You beat the game immediately with a triumphant grin.", smarts = 2, happiness = 2)
            )
        )
    )

    // 12 Early Childhood events (Ages 4 to 6) — preschool & home
    private val earlyChildhood = listOf(
        GeneralEventTemplate(
            id = "ec_crayons", minAgeYears = 4, maxAgeYears = 6, category = EventCategory.RELATIONSHIP,
            title = "The Broken Crayon Box",
            prompt = "A classmate stares sadly at a snapped red crayon right before drawing time.",
            choices = listOf(
                choice("share", "Share half your crayon pack", "Builds empathy", "Kind", "Both of you paint a giant dragon together.", karma = 4, happiness = 3, rel = 2),
                choice("keep", "Keep the shiny intact box", "Self-focused", "Solo", "Your picture looks crisp, though nobody sits nearby.", arts = 2, karma = -2)
            )
        ),
        GeneralEventTemplate(
            id = "ec_tidy_toys", minAgeYears = 4, maxAgeYears = 6, category = EventCategory.MILESTONE,
            title = "Playroom Cleanup Song",
            prompt = "The cleanup song starts playing while plastic dinosaurs cover every rug tile.",
            choices = listOf(
                choice("help", "Race to put the toys away first", "Builds discipline", "Helpful", "You clear the whole blue bin before the song ends.", discipline = 3, karma = 2, happiness = 2),
                choice("hide", "Pretend to be a sleepy dinosaur", "Playful delay", "Silly", "You dodge chores for a minute before getting gently guided back.", happiness = 2, charisma = 1)
            )
        ),
        GeneralEventTemplate(
            id = "ec_shy_kid", minAgeYears = 4, maxAgeYears = 6, category = EventCategory.RELATIONSHIP,
            title = "Shy New Classmate",
            prompt = "A quiet kid stands alone near the slide hugging their backpack.",
            choices = listOf(
                choice("invite", "Wave them over to play tag", "Social boost", "Friendly", "Five minutes later you are both laughing on the swings.", charisma = 3, karma = 3, happiness = 3),
                choice("ignore", "Keep running with your group", "No risk", "Neutral", "Recess flies by as usual.", athletics = 1)
            )
        ),
        GeneralEventTemplate(
            id = "ec_puddle", minAgeYears = 4, maxAgeYears = 6, category = EventCategory.HEALTH,
            title = "Giant Rain Puddle",
            prompt = "A wide glossy puddle blocks half the walkway after a spring shower.",
            choices = listOf(
                choice("jump", "Jump right into the middle", "Big splash", "Wild", "Water arcs sky-high and leaves your socks soaked and happy.", happiness = 4, strength = 1, health = -1),
                choice("hop", "Step carefully along the dry edge", "Clean shoes", "Careful", "You keep your boots spotless and feel very clever.", discipline = 2, smarts = 1)
            )
        ),
        GeneralEventTemplate(
            id = "ec_finger_paint", minAgeYears = 4, maxAgeYears = 6, category = EventCategory.MINIGAME,
            title = "Finger Painting Mural",
            prompt = "A long sheet of white paper stretches across three preschool tables.",
            choices = listOf(
                choice("galaxy", "Swirl blues and yellows into a sky", "Creative push", "Arts", "Your teacher pins your corner right above the chalkboard.", arts = 4, happiness = 3),
                choice("handprints", "Stamp neat handprints in a row", "Pattern play", "Neat", "Everyone admires how clean your border looks.", discipline = 2, arts = 2)
            )
        ),
        GeneralEventTemplate(
            id = "ec_caterpillar", minAgeYears = 4, maxAgeYears = 6, category = EventCategory.MILESTONE,
            title = "Garden Caterpillar",
            prompt = "A fuzzy green caterpillar inches across a leaf beside the sandbox.",
            choices = listOf(
                choice("watch", "Watch it quietly with a magnifying lens", "Nature curiosity", "Smart", "You notice every tiny leg move in waves.", smarts = 3, karma = 2),
                choice("move", "Carry it gently to the flower bed", "Kind heart", "Gentle", "It munches safely away from running shoes.", karma = 4, happiness = 2)
            )
        ),
        GeneralEventTemplate(
            id = "ec_bedtime_story", minAgeYears = 4, maxAgeYears = 6, category = EventCategory.MILESTONE,
            title = "Pick the Bedtime Book",
            prompt = "You can pick one book before the hallway light goes dim.",
            choices = listOf(
                choice("space", "Stars and rocket ships", "Sparks curiosity", "Smart", "You fall asleep dreaming of shiny rings around Saturn.", smarts = 3, happiness = 2),
                choice("knights", "Silly dragons and knights", "Boosts imagination", "Story", "You act out half the dialogue under your blanket.", arts = 2, charisma = 1, happiness = 3)
            )
        ),
        GeneralEventTemplate(
            id = "ec_lost_mitten", minAgeYears = 4, maxAgeYears = 6, category = EventCategory.RELATIONSHIP,
            title = "Missing Blue Mitten",
            prompt = "A stray knitted mitten sits forgotten beside the cubby bench.",
            choices = listOf(
                choice("cubby", "Give it to the teacher's lost bin", "Honest choice", "Good", "Its owner grins widely when they find it before recess.", karma = 3, rel = 1),
                choice("puppet", "Turn it into a goofy hand puppet", "Quick humor", "Playful", "You make two kids laugh before putting it back anyway.", charisma = 2, happiness = 2)
            )
        ),
        GeneralEventTemplate(
            id = "ec_trike_race", minAgeYears = 4, maxAgeYears = 6, category = EventCategory.HEALTH,
            title = "Playground Tricycle Dash",
            prompt = "Two plastic tricycles line up at the chalk starting stripe.",
            choices = listOf(
                choice("pedal", "Pedal hard down the straightaway", "Athletic spark", "Active", "You zoom across the chalk line cheering loudly.", athletics = 3, strength = 2, happiness = 2),
                choice("cruise", "Ring the bell and cruise slowly", "Relaxed pace", "Safe", "You dodge every bump and wave to passersby.", happiness = 2, charisma = 1)
            )
        ),
        GeneralEventTemplate(
            id = "ec_helper_badge", minAgeYears = 4, maxAgeYears = 6, category = EventCategory.MILESTONE,
            title = "Gold Star Helper Badge",
            prompt = "Someone has to pass out napkin stacks before afternoon snack.",
            choices = listOf(
                choice("volunteer", "Raise your hand right away", "Earns trust", "Good", "You get a shiny gold sticker and hand out every napkin cleanly.", discipline = 3, karma = 2, happiness = 2),
                choice("nap", "Rest your head quietly until snack", "Calm energy", "Rest", "You save your energy for outdoor play.", health = 2, happiness = 1)
            )
        ),
        GeneralEventTemplate(
            id = "ec_veggie_plate", minAgeYears = 4, maxAgeYears = 6, category = EventCategory.HEALTH,
            title = "Broccoli Trees",
            prompt = "Four steamed broccoli spears sit beside your favorite noodles.",
            choices = listOf(
                choice("crunch", "Chomp them like a giant", "Healthy habit", "Healthy", "Making crunch sounds actually makes dinner fun.", health = 3, discipline = 2),
                choice("trade", "Focus only on the noodles", "Pickier pick", "Mild", "You finish the bowl fast and stay hungry later.", happiness = 1, health = -1)
            )
        ),
        GeneralEventTemplate(
            id = "ec_show_tell", minAgeYears = 4, maxAgeYears = 6, category = EventCategory.MILESTONE,
            title = "First Show and Tell",
            prompt = "Your turn arrives at the front rug with a smooth striped pebble.",
            choices = listOf(
                choice("story", "Tell a big story about finding it", "Confidence builder", "Bold", "Everyone claps and passes the pebble carefully around.", charisma = 3, persuasion = 2, happiness = 3),
                choice("quiet", "Say two quick words and sit down", "Low pressure", "Safe", "You survive the spotlight cleanly and smile with relief.", discipline = 1, happiness = 1)
            )
        )
    )

    // 16 Kid events (Ages 7 to 12) — elementary & neighborhood
    private val kids = listOf(
        GeneralEventTemplate(
            id = "school_contest", minAgeYears = 7, maxAgeYears = 12, category = EventCategory.MILESTONE,
            title = "Regional Logic Olympiad",
            prompt = "Your teacher nominated you for a weekend puzzle and math challenge.",
            choices = listOf(
                choice("enter", "Practice hard and compete", "Boosts Smarts & Coding", "Challenge", "You nail the speed round and take home a gleaming ribbon.", smarts = 5, coding = 3, gpa = 4, happiness = 4, cashUsd = 150.0),
                choice("skip", "Skip it and rest", "Relaxed weekend", "Safe", "You keep your weekend easy and recharge.", happiness = 3)
            ),
            requiresSchool = true
        ),
        GeneralEventTemplate(
            id = "kid_science_partner", minAgeYears = 7, maxAgeYears = 12, category = EventCategory.MILESTONE,
            title = "Science Fair Volcano",
            prompt = "Your lab partner forgot the vinegar right before judging starts.",
            choices = listOf(
                choice("improv", "Present the cross-section model clearly", "Saves the grade", "Smart", "The judges praise your calm explanation and clean labels.", smarts = 3, persuasion = 2, gpa = 3),
                choice("blame", "Tell the judge your partner slipped up", "Risky honesty", "Tense", "You get partial credit, though your partner stops talking to you.", karma = -3, gpa = 1)
            ),
            requiresSchool = true
        ),
        GeneralEventTemplate(
            id = "kid_card_swap", minAgeYears = 7, maxAgeYears = 12, category = EventCategory.FINANCE,
            title = "Rare Trading Card Offer",
            prompt = "An older kid offers two common cards for your shiny holo monster.",
            choices = listOf(
                choice("decline", "Hold onto the rare card", "Smart valuation", "Savvy", "You recognize the value and keep your prized card safe.", finance = 3, streetSmarts = 2),
                choice("trade", "Swap so you have more to play", "Fun now", "Casual", "You get more deck variety, though you miss the holo later.", happiness = 2, finance = -1)
            )
        ),
        GeneralEventTemplate(
            id = "kid_snack_stand", minAgeYears = 7, maxAgeYears = 12, category = EventCategory.FINANCE,
            title = "Saturday Lemonade Table",
            prompt = "The sidewalk is sunny and neighbors keep strolling past your porch.",
            choices = listOf(
                choice("run", "Sell chilled cups with hand-drawn signs", "Early hustle", "Business", "Neighbors love the mint twist and tip generously.", cashUsd = 65.0, finance = 3, charisma = 2, happiness = 3),
                choice("share", "Hand out free cups to friends", "Neighborhood joy", "Kind", "Everyone hangs out in your yard all afternoon.", karma = 4, happiness = 4, rel = 2)
            )
        ),
        GeneralEventTemplate(
            id = "kid_library_book", minAgeYears = 7, maxAgeYears = 12, category = EventCategory.MILESTONE,
            title = "Overdue Adventure Novel",
            prompt = "You find a library book tucked deep under your bed two weeks past due.",
            choices = listOf(
                choice("return", "Return it honestly right away", "Builds integrity", "Honest", "The librarian waves off the note and recommends a sequel.", karma = 3, discipline = 2, smarts = 1),
                choice("stash", "Wait even longer out of nerves", "Stress grows", "Avoid", "You worry about it all week before slipping it into the drop box.", karma = -2, happiness = -2)
            )
        ),
        GeneralEventTemplate(
            id = "kid_stray_kitten", minAgeYears = 7, maxAgeYears = 12, category = EventCategory.RELATIONSHIP,
            title = "Rainy Alley Kitten",
            prompt = "A tiny shivering kitten meows beside your school gate after class.",
            choices = listOf(
                choice("shelter", "Bring it to a nearby animal rescue", "Warm karma", "Kind", "The shelter staff wrap it up safely and thank you warmly.", karma = 5, happiness = 4),
                choice("walk_on", "Leave a dry biscuit and hurry home", "Cautious", "Safe", "You check the next morning and hope it found warmth.", karma = 1)
            )
        ),
        GeneralEventTemplate(
            id = "kid_penalty_kick", minAgeYears = 7, maxAgeYears = 12, category = EventCategory.HEALTH,
            title = "Tie-Breaker Penalty Kick",
            prompt = "Your recess soccer match is tied and everyone points at you to shoot.",
            choices = listOf(
                choice("corner", "Aim low to the far corner", "Skill shot", "Bold", "The ball grazes the post and goes in to loud cheers.", athletics = 4, strength = 2, happiness = 4, charisma = 1),
                choice("pass", "Let your eager teammate take it", "Team spirit", "Support", "They sky the shot, yet thank you for trusting them.", karma = 2, rel = 2, happiness = 1)
            )
        ),
        GeneralEventTemplate(
            id = "kid_spelling_bee", minAgeYears = 7, maxAgeYears = 12, category = EventCategory.MILESTONE,
            title = "Auditorium Spelling Bee",
            prompt = "You reach the final round and face the word 'bureaucracy'.",
            choices = listOf(
                choice("sound_out", "Pause and trace every syllable", "Sharp focus", "Smart", "The bell stays silent. You win the school spelling medal.", smarts = 4, gpa = 3, discipline = 2, happiness = 3),
                choice("rush", "Guess fast to get off stage", "Risky", "Hasty", "You drop one letter, though the crowd still applauds.", charisma = 1, happiness = 1)
            ),
            requiresSchool = true
        ),
        GeneralEventTemplate(
            id = "kid_tree_fort", minAgeYears = 7, maxAgeYears = 12, category = EventCategory.MINIGAME,
            title = "Cardboard Fort Blueprint",
            prompt = "Three giant appliance boxes arrive on the sidewalk next door.",
            choices = listOf(
                choice("engineer", "Design tunnels and lookout flaps", "Creative build", "Build", "Neighborhood kids line up all afternoon to tour your fort.", arts = 3, smarts = 2, happiness = 4),
                choice("club", "Turn it into a secret hangout", "Social boost", "Social", "You invent a silly knock code and laugh for hours.", charisma = 3, happiness = 3)
            )
        ),
        GeneralEventTemplate(
            id = "kid_homework_slip", minAgeYears = 7, maxAgeYears = 12, category = EventCategory.MILESTONE,
            title = "Forgotten Math Sheet",
            prompt = "A classmate offers to let you copy their worksheet before the bell.",
            choices = listOf(
                choice("honest", "Admit it and turn it in late", "Builds character", "Honest", "Your teacher notices your honesty and gives partial credit.", karma = 4, discipline = 3, gpa = -1),
                choice("copy", "Copy the answers quickly", "Short-term win", "Shady", "You skate by today, though the quiz next week feels harder.", karma = -4, smarts = -1, gpa = 1)
            ),
            requiresSchool = true
        ),
        GeneralEventTemplate(
            id = "kid_recess_cleanup", minAgeYears = 7, maxAgeYears = 12, category = EventCategory.RELATIONSHIP,
            title = "Littered Soccer Field",
            prompt = "Wind blew snack wrappers all over the grass before PE starts.",
            choices = listOf(
                choice("clean", "Grab a bag and gather wrappers", "Big karma boost", "Kind", "Other kids pitch in and the coach gives you a thumbs-up.", karma = 4, health = 1, discipline = 2),
                choice("play", "Kick the ball around them", "Ignore mess", "Easy", "Practice goes on without slowing down.", athletics = 1)
            )
        ),
        GeneralEventTemplate(
            id = "kid_talent_show", minAgeYears = 7, maxAgeYears = 12, category = EventCategory.MINIGAME,
            title = "School Talent Show",
            prompt = "Sign-up sheets for Friday night's auditorium show close at noon.",
            choices = listOf(
                choice("perform", "Perform a magic trick routine", "Stage confidence", "Bold", "The scarf vanish lands cleanly and earns a huge gasp.", charisma = 4, arts = 3, persuasion = 2, happiness = 3),
                choice("stagehand", "Run the spotlight backstage", "Quiet support", "Safe", "You learn how the light board cues every scene.", smarts = 2, discipline = 2)
            ),
            requiresSchool = true
        ),
        GeneralEventTemplate(
            id = "kid_flat_tire", minAgeYears = 7, maxAgeYears = 12, category = EventCategory.MILESTONE,
            title = "Flat Bicycle Tire",
            prompt = "Your bike tire goes soft three blocks from home on a warm afternoon.",
            choices = listOf(
                choice("patch", "Ask for a pump and learn to patch it", "Handy skill", "DIY", "You figure out how valve stems work and ride home proud.", smarts = 2, streetSmarts = 3, discipline = 2),
                choice("walk", "Walk the bike slowly home", "Patient", "Safe", "The stroll gives you fresh air and zero grease on your hands.", health = 2, happiness = 1)
            )
        ),
        GeneralEventTemplate(
            id = "kid_comic_club", minAgeYears = 7, maxAgeYears = 12, category = EventCategory.MINIGAME,
            title = "Homemade Comic Issue",
            prompt = "Your best friend suggests stapling together a four-page comic book.",
            choices = listOf(
                choice("draw", "Illustrate the main villain", "Art boost", "Arts", "Kids trade snacks just to borrow issue #1.", arts = 4, happiness = 3, charisma = 1),
                choice("write", "Script the punchlines and plot", "Sharp wit", "Write", "Everyone cracks up at the cliffhanger ending.", smarts = 3, charisma = 2)
            )
        ),
        GeneralEventTemplate(
            id = "kid_class_pet", minAgeYears = 7, maxAgeYears = 12, category = EventCategory.RELATIONSHIP,
            title = "Weekend Hamster Duty",
            prompt = "The teacher asks who wants to look after the classroom hamster.",
            choices = listOf(
                choice("take", "Care for the tiny escape artist", "Responsibility", "Kind", "You keep its wheel oiled and build a cardboard maze.", discipline = 3, karma = 3, happiness = 3),
                choice("pass", "Let another classmate try", "Less stress", "Safe", "You stick to reading comics on Saturday.", happiness = 1)
            ),
            requiresSchool = true
        ),
        GeneralEventTemplate(
            id = "kid_allowance_choice", minAgeYears = 7, maxAgeYears = 12, category = EventCategory.FINANCE,
            title = "Birthday Cash Envelope",
            prompt = "A crisp folded bill sits inside your birthday card from relatives.",
            choices = listOf(
                choice("save", "Tuck it inside a jar for later", "Financial habit", "Smart", "Watching the jar slowly grow feels surprisingly exciting.", cashUsd = 80.0, finance = 3, discipline = 2),
                choice("spend", "Splurge on arcade tickets and candy", "Instant fun", "Fun", "You win a tiny neon keychain and smile all weekend.", happiness = 5)
            )
        )
    )

    // 16 Teen events (Ages 13 to 17) — high school & teen hustle
    private val teens = listOf(
        GeneralEventTemplate(
            id = "teen_study_swap", minAgeYears = 13, maxAgeYears = 17, category = EventCategory.MILESTONE,
            title = "Midterm Note Swap",
            prompt = "Two classmates invite you to pool study guides before finals week.",
            choices = listOf(
                choice("lead", "Organize the flashcards and quiz everyone", "Big GPA lift", "Study", "You master the syllabus twice as fast by teaching it.", gpa = 5, smarts = 4, discipline = 2),
                choice("solo", "Review quietly with headphones", "Steady focus", "Safe", "No distractions, steady progress through every chapter.", gpa = 2, smarts = 2)
            ),
            requiresSchool = true
        ),
        GeneralEventTemplate(
            id = "teen_debate", minAgeYears = 13, maxAgeYears = 17, category = EventCategory.MILESTONE,
            title = "Debate Team Tryouts",
            prompt = "The captain needs one more speaker to argue against curfew rules.",
            choices = listOf(
                choice("join", "Deliver a fiery impromptu rebuttal", "Boosts Persuasion", "Bold", "The coach puts you straight onto the varsity bench.", persuasion = 4, charisma = 3, gpa = 2),
                choice("watch", "Stay in the audience and take notes", "Low risk", "Safe", "You pick up a few clever framing tricks.", smarts = 2)
            ),
            requiresSchool = true
        ),
        GeneralEventTemplate(
            id = "teen_cafe_shift", minAgeYears = 13, maxAgeYears = 17, category = EventCategory.FINANCE,
            title = "Weekend Bakery Shift",
            prompt = "The corner bakery needs an extra pair of hands for Saturday morning rush.",
            choices = listOf(
                choice("work", "Take the early apron shift", "Cash + Discipline", "Work", "You survive the espresso line and pocket your first crisp tips.", cashUsd = 220.0, discipline = 3, streetSmarts = 2),
                choice("sleep", "Keep your weekend free", "Rest up", "Rest", "You sleep past ten and feel refreshed for Monday.", health = 2, happiness = 3)
            )
        ),
        GeneralEventTemplate(
            id = "teen_garage_band", minAgeYears = 13, maxAgeYears = 17, category = EventCategory.MINIGAME,
            title = "Garage Band Audition",
            prompt = "A friend's band lost their rhythm guitarist two weeks before a block party.",
            choices = listOf(
                choice("jam", "Plug in and power through three chords", "Arts + Fame", "Cool", "Your riff steals the bridge and neighbors open their windows to listen.", arts = 4, charisma = 3, fame = 2, happiness = 4),
                choice("mix", "Handle the speaker knobs instead", "Tech ear", "Safe", "You cut the feedback screech right before the chorus.", coding = 2, arts = 2)
            )
        ),
        GeneralEventTemplate(
            id = "teen_thrift_flip", minAgeYears = 13, maxAgeYears = 17, category = EventCategory.FINANCE,
            title = "Vintage Jacket Flip",
            prompt = "You spot a mint retro windbreaker buried in a bargain bin.",
            choices = listOf(
                choice("flip", "Clean it up and resell it online", "Side hustle", "Hustle", "A collector snaps it up the same evening.", cashUsd = 180.0, finance = 4, streetSmarts = 3),
                choice("wear", "Keep it for yourself", "Style boost", "Style", "Three classmates ask where you found it.", looks = 3, charisma = 2, happiness = 3)
            )
        ),
        GeneralEventTemplate(
            id = "teen_shelter", minAgeYears = 13, maxAgeYears = 17, category = EventCategory.RELATIONSHIP,
            title = "Animal Shelter Morning",
            prompt = "A local shelter needs volunteers to walk rescue dogs before noon.",
            choices = listOf(
                choice("help", "Walk four energetic dogs in the park", "Karma + Health", "Kind", "You log community service hours and leave covered in paw prints.", karma = 5, health = 2, happiness = 4, athletics = 1),
                choice("donate", "Share their adoption flyer online", "Quick support", "Easy", "Two puppies get adopted before sunset.", karma = 2, charisma = 1)
            )
        ),
        GeneralEventTemplate(
            id = "teen_lost_phone", minAgeYears = 13, maxAgeYears = 17, category = EventCategory.RELATIONSHIP,
            title = "Phone on the Back Bus Seat",
            prompt = "A glowing unlocked phone buzzes on the empty seat beside you.",
            choices = listOf(
                choice("driver", "Hand it directly to the bus driver", "Right thing", "Good", "The relieved owner texts a thank-you through your school page.", karma = 5, happiness = 2),
                choice("pocket", "Hold it hoping for a reward", "Shady risk", "Risk", "You feel uneasy until dropping it off anonymously.", karma = -4, streetSmarts = 1)
            )
        ),
        GeneralEventTemplate(
            id = "teen_photo_contest", minAgeYears = 13, maxAgeYears = 17, category = EventCategory.MINIGAME,
            title = "City Sunset Photo Prize",
            prompt = "A teen photography contest closes tonight and you have one moody shot.",
            choices = listOf(
                choice("submit", "Edit the lighting and submit", "Creative shot", "Arts", "Your skyline shot makes the runner-up gallery wall.", arts = 4, fame = 2, cashUsd = 140.0, happiness = 3),
                choice("keep", "Post it casually for friends", "Low pressure", "Casual", "Friends flood the comments with fire emojis.", followers = 450, happiness = 2)
            )
        ),
        GeneralEventTemplate(
            id = "teen_festival_booth", minAgeYears = 13, maxAgeYears = 17, category = EventCategory.MILESTONE,
            title = "School Festival Booth",
            prompt = "Your homeroom argues over running a haunted maze or a ramen stall.",
            choices = listOf(
                choice("ramen", "Manage the ramen ticket line", "Finance skill", "Practical", "Your booth breaks the class fundraising record.", finance = 3, persuasion = 2, cashUsd = 90.0),
                choice("maze", "Build the scare props", "Creative hit", "Fun", "You make the principal jump out of their shoes.", arts = 3, charisma = 2, happiness = 4)
            ),
            requiresSchool = true
        ),
        GeneralEventTemplate(
            id = "teen_skip_dare", minAgeYears = 13, maxAgeYears = 17, category = EventCategory.MILESTONE,
            title = "Last Period Skip Dare",
            prompt = "Friends want to sneak out early to grab fries across town.",
            choices = listOf(
                choice("stay", "Stay for the review lecture", "Protects GPA", "Smart", "The teacher leaks two exact hints for Friday's test.", gpa = 4, discipline = 3, smarts = 2),
                choice("skip", "Bolt out the side gate", "Fun vs trouble", "Rebel", "You get crispy fries, though attendance calls home.", happiness = 4, streetSmarts = 2, gpa = -4, karma = -3)
            ),
            requiresSchool = true
        ),
        GeneralEventTemplate(
            id = "teen_robotics", minAgeYears = 13, maxAgeYears = 17, category = EventCategory.MILESTONE,
            title = "Robotics Sensor Glitch",
            prompt = "The club rover keeps spinning left an hour before regional trials.",
            choices = listOf(
                choice("debug", "Rewrite the steering loop", "Coding boost", "Tech", "The rover glides straight down the track and earns cheering.", coding = 5, smarts = 3, gpa = 3),
                choice("tape", "Shim the wheel with duct tape", "Street fix", "Scrappy", "Somehow it holds long enough to clear round one.", streetSmarts = 3, happiness = 2)
            ),
            requiresSchool = true
        ),
        GeneralEventTemplate(
            id = "teen_tutoring", minAgeYears = 13, maxAgeYears = 17, category = EventCategory.FINANCE,
            title = "Neighbor Algebra Tutoring",
            prompt = "A middle-school parent offers cash for twice-a-week homework help.",
            choices = listOf(
                choice("tutor", "Take the tutoring gig", "Money + Smarts", "Earn", "Explaining equations sharpens your own test speed too.", cashUsd = 260.0, smarts = 3, persuasion = 2, discipline = 2),
                choice("decline", "Focus on your own classes", "Less load", "Safe", "You protect your evening downtime.", happiness = 2, health = 1)
            )
        ),
        GeneralEventTemplate(
            id = "teen_curfew", minAgeYears = 13, maxAgeYears = 17, category = EventCategory.RELATIONSHIP,
            title = "Running Late for Curfew",
            prompt = "The hangout runs past sunset and your battery shows 4%.",
            choices = listOf(
                choice("call", "Borrow a charger and send an honest update", "Builds trust", "Respect", "You get home safely with trust intact.", rel = 4, karma = 2, discipline = 2),
                choice("sneak", "Sneak in quietly through the back door", "Risky", "Tense", "The squeaky hinge wakes the whole house.", rel = -4, streetSmarts = 2)
            )
        ),
        GeneralEventTemplate(
            id = "teen_track_relay", minAgeYears = 13, maxAgeYears = 17, category = EventCategory.HEALTH,
            title = "Anchor Leg Relay",
            prompt = "The track coach asks you to run the final lap at an inter-school meet.",
            choices = listOf(
                choice("sprint", "Empty the tank on the final curve", "Peak stamina", "Active", "You overtake two runners at the tape.", athletics = 5, strength = 3, health = 2, happiness = 3),
                choice("pace", "Run clean and hand off steady", "Safe finish", "Steady", "No dropped baton, solid team medal.", athletics = 2, discipline = 2)
            )
        ),
        GeneralEventTemplate(
            id = "teen_indie_zine", minAgeYears = 13, maxAgeYears = 17, category = EventCategory.MINIGAME,
            title = "Late-Night Indie Zine",
            prompt = "A local bookshop offers to display ten photocopied pages you write.",
            choices = listOf(
                choice("publish", "Photocopy 25 copies and drop them off", "Arts + Followers", "Creative", "Three strangers message praising your sharp layout.", arts = 4, followers = 600, happiness = 3),
                choice("blog", "Post it digitally instead", "Wider reach", "Digital", "Your post quietly travels through student forums.", coding = 2, followers = 900)
            )
        ),
        GeneralEventTemplate(
            id = "teen_summer_camp", minAgeYears = 13, maxAgeYears = 17, category = EventCategory.HEALTH,
            title = "Mountain Trail Retreat",
            prompt = "A weekend outdoor trip opens one last bus seat.",
            choices = listOf(
                choice("hike", "Take the ridge hike to the lookout", "Health + Calm", "Outdoors", "Crisp pine air clears months of exam fog.", health = 4, strength = 2, happiness = 4),
                choice("camp", "Stay back and learn knot tying by the fire", "New friends", "Chill", "You swap campfire stories under clear stars.", charisma = 2, streetSmarts = 2, happiness = 3)
            )
        )
    )
}
