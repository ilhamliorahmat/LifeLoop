package com.example.domain.engine

import com.example.domain.engine.GeneralEvents.choice
import com.example.domain.model.EventCategory

object AdultGeneralEvents {
    val all: List<GeneralEventTemplate> by lazy { adults + careerSpecific + seniors }

    // 20 General Adult events (Ages 18 to 59)
    private val adults = listOf(
        GeneralEventTemplate(
            id = "stranger_wallet", minAgeYears = 18, maxAgeYears = 85, category = EventCategory.RELATIONSHIP,
            title = "Dropped Leather Wallet",
            prompt = "Outside a coffee shop, you spot a thick leather wallet resting beside a bench.",
            choices = listOf(
                choice("return", "Track down the owner", "+Karma and likely reward", "Good", "The grateful owner insists on thanking you with cash.", karma = 12, happiness = 6, cashUsd = 250.0),
                choice("keep", "Pocket the cash inside", "Quick money, karma hit", "Shady", "You pocket the bills, though guilt lingers all week.", cashUsd = 900.0, karma = -12)
            )
        ),
        GeneralEventTemplate(
            id = "viral_collab", minAgeYears = 18, maxAgeYears = 70, category = EventCategory.MINIGAME,
            title = "Creator Spotlight Offer",
            prompt = "A rising media host invites you onto a live evening roundtable.",
            choices = listOf(
                choice("accept", "Join the broadcast", "Fame & followers", "Bold", "Clips from your segment circulate widely overnight.", fame = 8, followers = 12000, salaryCashUsd = 1800.0, charisma = 2),
                choice("decline", "Politely decline", "Keep your privacy", "Safe", "You enjoy a quiet night without comment sections.", happiness = 3, discipline = 1)
            )
        ),
        GeneralEventTemplate(
            id = "ad_friend_loan", minAgeYears = 18, maxAgeYears = 65, category = EventCategory.FINANCE,
            title = "Old Friend Needs a Loan",
            prompt = "An old friend asks to borrow cash to cover a sudden car repair.",
            choices = listOf(
                choice("lend", "Lend the money gracefully", "Strengthens bond", "Kind", "They pay half back fast and never forget the gesture.", cashUsd = -650.0, karma = 6, rel = 5, happiness = 2),
                choice("decline", "Say money is tight right now", "Protects budget", "Safe", "It feels awkward briefly, though your savings stay intact.", finance = 2, rel = -3)
            )
        ),
        GeneralEventTemplate(
            id = "ad_side_project", minAgeYears = 18, maxAgeYears = 59, category = EventCategory.FINANCE,
            title = "Weekend Micro-Business",
            prompt = "A buddy wants to split startup costs on a pop-up coffee cart.",
            choices = listOf(
                choice("pitch", "Invest time and run Saturday mornings", "Income + Skill", "Hustle", "Commuters love the cold brew and orders double by Sunday.", salaryCashUsd = 1400.0, finance = 3, persuasion = 2, happiness = 2),
                choice("pass", "Stay focused on your main lane", "Low risk", "Safe", "You protect your energy and sleep in peacefully.", health = 2, happiness = 2)
            )
        ),
        GeneralEventTemplate(
            id = "ad_lease_hike", minAgeYears = 18, maxAgeYears = 59, category = EventCategory.FINANCE,
            title = "Lease Renewal Notice",
            prompt = "Your landlord sends a renewal letter with an unexpected rent bump.",
            choices = listOf(
                choice("negotiate", "Counter with local market comps", "Saves cash", "Smart", "They trim the hike in half to keep a reliable tenant.", persuasion = 4, finance = 3, cashUsd = 420.0),
                choice("accept", "Sign quickly to avoid hassle", "Zero friction", "Costly", "Moving stress is avoided, though monthly cash drops slightly.", cashUsd = -450.0, happiness = 1)
            )
        ),
        GeneralEventTemplate(
            id = "ad_mentor_intern", minAgeYears = 24, maxAgeYears = 65, category = EventCategory.CAREER,
            title = "New Hire Shadowing",
            prompt = "A sharp newcomer asks for an hour of advice over lunch.",
            choices = listOf(
                choice("mentor", "Share honest playbook tips", "Karma + Leadership", "Good", "They thrive quickly and speak highly of you everywhere.", karma = 5, charisma = 3, persuasion = 2, happiness = 3),
                choice("busy", "Send a link to the wiki instead", "Saves time", "Solo", "You finish your inbox early and leave on time.", discipline = 2)
            )
        ),
        GeneralEventTemplate(
            id = "ad_fundraiser", minAgeYears = 18, maxAgeYears = 75, category = EventCategory.RELATIONSHIP,
            title = "Neighborhood Charity Drive",
            prompt = "Volunteers are collecting coats and groceries for a local winter drive.",
            choices = listOf(
                choice("donate", "Contribute money and pack boxes", "Big Karma lift", "Kind", "Dozens of families leave warm and grateful.", cashUsd = -250.0, karma = 9, happiness = 5, rel = 2),
                choice("organize", "Run the social promo page", "No cash needed", "Helpful", "Your post doubles drop-offs by sunset.", karma = 5, followers = 1800, persuasion = 2)
            )
        ),
        GeneralEventTemplate(
            id = "ad_hot_tip", minAgeYears = 18, maxAgeYears = 65, category = EventCategory.FINANCE,
            title = "Overheard Market Tip",
            prompt = "A loud guy at the bar insists a tiny token is about to skyrocket.",
            choices = listOf(
                choice("research", "Check fundamentals and skip the hype", "Smart move", "Safe", "Two weeks later the coin drops 70%. Dodged cleanly.", finance = 5, smarts = 2),
                choice("gamble", "Throw a quick wager at it", "High volatility", "Risk", "You lose half before pulling out, earning a hard lesson.", cashUsd = -700.0, streetSmarts = 3)
            )
        ),
        GeneralEventTemplate(
            id = "ad_road_trip", minAgeYears = 18, maxAgeYears = 59, category = EventCategory.HEALTH,
            title = "Last-Minute Coastal Road Trip",
            prompt = "Friends rent a van for a 48-hour coastal drive this Friday.",
            choices = listOf(
                choice("go", "Pack a bag and grab the front seat", "Big Happiness", "Fun", "Cliffside sunsets and terrible karaoke cure months of burnout.", cashUsd = -320.0, happiness = 9, rel = 4, health = 2),
                choice("skip", "Catch up on chores and savings", "Practical", "Safe", "You cross off every lingering errand and stack cash.", discipline = 3, cashUsd = 120.0)
            )
        ),
        GeneralEventTemplate(
            id = "ad_tax_refund", minAgeYears = 18, maxAgeYears = 75, category = EventCategory.FINANCE,
            title = "Unexpected Tax Adjustment",
            prompt = "An automated review flags an overpayment on last year's filing.",
            choices = listOf(
                choice("save", "Move the refund straight to reserves", "Disciplined", "Smart", "Your emergency cushion grows nicely overnight.", cashUsd = 850.0, finance = 3, discipline = 2),
                choice("treat", "Upgrade your mattress and shoes", "Health + Joy", "Treat", "Better sleep immediately improves your mornings.", cashUsd = 350.0, health = 4, happiness = 5)
            )
        ),
        GeneralEventTemplate(
            id = "ad_roommate_clash", minAgeYears = 18, maxAgeYears = 45, category = EventCategory.RELATIONSHIP,
            title = "Unwashed Sink Standoff",
            prompt = "Dishes pile up in the kitchen for the fourth night in a row.",
            choices = listOf(
                choice("talk", "Set up a calm rotating chart", "Mature fix", "Calm", "The kitchen stays clean and tension melts away.", discipline = 3, persuasion = 2, happiness = 3),
                choice("vent", "Leave a sarcastic sticky note", "Short catharsis", "Petty", "Everyone gets passive-aggressive for a week.", karma = -3, happiness = -2)
            )
        ),
        GeneralEventTemplate(
            id = "ad_mixer", minAgeYears = 18, maxAgeYears = 59, category = EventCategory.CAREER,
            title = "Evening Networking Mixer",
            prompt = "A local industry group hosts drinks on a rooftop downtown.",
            choices = listOf(
                choice("mingle", "Introduce yourself to five strangers", "Charisma + Leads", "Social", "You trade contacts with two founders and a recruiter.", charisma = 4, persuasion = 3, happiness = 2),
                choice("early", "Drop by for one drink and slip out", "Energy saved", "Safe", "You make an appearance and still catch early sleep.", health = 2)
            )
        ),
        GeneralEventTemplate(
            id = "ad_repair_swap", minAgeYears = 18, maxAgeYears = 70, category = EventCategory.MILESTONE,
            title = "Broken Kitchen Appliance",
            prompt = "Your blender sputters smoke right before breakfast.",
            choices = listOf(
                choice("fix", "Open the base and replace the fuse", "Saves cash", "DIY", "It roars back to life for the cost of a coin.", smarts = 3, streetSmarts = 2, cashUsd = 140.0),
                choice("replace", "Order a shiny new model", "Fast convenience", "Buy", "Smooth mornings resume without a screwdriver in sight.", cashUsd = -180.0, happiness = 2)
            )
        ),
        GeneralEventTemplate(
            id = "ad_scam_call", minAgeYears = 18, maxAgeYears = 90, category = EventCategory.CRIME,
            title = "Urgent Bank Verification Call",
            prompt = "A tense caller claims your account will freeze unless you read back a code.",
            choices = listOf(
                choice("hangup", "Hang up and call the official number", "Zero loss", "Smart", "The real bank confirms it was a spoofed phishing attempt.", streetSmarts = 4, smarts = 2, karma = 2),
                choice("hesitate", "Argue until they disconnect", "Close call", "Tense", "You keep your cash safe, though the call rattles you.", streetSmarts = 2, happiness = -2)
            )
        ),
        GeneralEventTemplate(
            id = "ad_half_marathon", minAgeYears = 18, maxAgeYears = 62, category = EventCategory.HEALTH,
            title = "City 10K Sign-Up",
            prompt = "Coworkers rally a group to run the autumn charity race.",
            choices = listOf(
                choice("run", "Train steadily and cross the finish", "Major Health", "Active", "You smash your target pace and collect a shiny finisher medal.", health = 5, strength = 3, athletics = 5, happiness = 4, karma = 2),
                choice("cheer", "Hold cardboard signs at mile five", "Fun support", "Safe", "You lose your voice cheering and still get brunch.", happiness = 3, charisma = 2)
            )
        ),
        GeneralEventTemplate(
            id = "ad_language_app", minAgeYears = 18, maxAgeYears = 75, category = EventCategory.MILESTONE,
            title = "Night Language Class",
            prompt = "A neighborhood center offers a ten-week conversational language course.",
            choices = listOf(
                choice("enroll", "Attend twice a week and practice", "Smarts + Charisma", "Study", "You order dinner fluently and impress a whole table.", smarts = 4, charisma = 3, discipline = 2, cashUsd = -160.0),
                choice("self", "Watch foreign films with subtitles", "Free option", "Chill", "Your ear sharpens steadily on zero budget.", smarts = 2, arts = 2, happiness = 2)
            )
        ),
        GeneralEventTemplate(
            id = "ad_jury_duty", minAgeYears = 18, maxAgeYears = 75, category = EventCategory.MILESTONE,
            title = "Civic Jury Summons",
            prompt = "A crisp postcard assigns you to three days of local jury duty.",
            choices = listOf(
                choice("serve", "Listen carefully and deliberate fairly", "High Karma", "Civic", "You walk out with new respect for the legal process.", karma = 6, smarts = 2, discipline = 3),
                choice("skim", "Rush through notes to finish faster", "Low effort", "Meh", "The verdict wraps quickly, though you learn less.", discipline = -1)
            )
        ),
        GeneralEventTemplate(
            id = "ad_wedding_speech", minAgeYears = 20, maxAgeYears = 70, category = EventCategory.RELATIONSHIP,
            title = "Best Friend's Toast",
            prompt = "You are tapped to deliver the toast in front of 120 dinner guests.",
            choices = listOf(
                choice("heartfelt", "Tell a warm story with one clean joke", "Big Charisma", "Bold", "The whole hall raises their glasses with misty smiles.", charisma = 5, persuasion = 3, rel = 5, happiness = 5),
                choice("short", "Keep it sweet at thirty seconds", "Safe toast", "Safe", "Clean applause and zero stage fright.", charisma = 2, rel = 2)
            )
        ),
        GeneralEventTemplate(
            id = "ad_power_outage", minAgeYears = 18, maxAgeYears = 85, category = EventCategory.HEALTH,
            title = "District Blackout Night",
            prompt = "Streetlights blink dark across the entire block at 8 PM.",
            choices = listOf(
                choice("candles", "Play cards by candlelight with neighbors", "Warm bond", "Cozy", "Everyone laughs sharing snacks before the grid returns.", happiness = 5, rel = 3, karma = 2),
                choice("read", "Use a flashlight to finish a book", "Calm night", "Solo", "You fly through four chapters without phone pings.", smarts = 3, discipline = 2)
            )
        ),
        GeneralEventTemplate(
            id = "ad_old_diary", minAgeYears = 22, maxAgeYears = 85, category = EventCategory.MILESTONE,
            title = "Box of Old Photos",
            prompt = "Moving a closet shelf reveals a dusty binder of faded photos.",
            choices = listOf(
                choice("digitize", "Scan and share them with family", "Bond boost", "Warm", "Everyone lights up the group chat with old memories.", rel = 5, happiness = 5, karma = 2),
                choice("reflect", "Flip through quietly over tea", "Peaceful", "Calm", "You appreciate how far you have come.", happiness = 4, discipline = 1)
            )
        )
    )

    // 12 Career-Field-Specific events (Ages 18+, requiresCareer = true)
    private val careerSpecific = listOf(
        GeneralEventTemplate(
            id = "work_dilemma", minAgeYears = 18, maxAgeYears = 75, category = EventCategory.CAREER,
            title = "Quarterly Ledger Shortcut",
            prompt = "A colleague suggests booking next quarter's deal early to inflate bonuses.",
            choices = listOf(
                choice("whistleblow", "Report to compliance", "High Karma & Discipline", "Ethical", "Leadership commends your integrity and tightens audit controls.", karma = 12, discipline = 5, happiness = 3),
                choice("profit", "Take the aggressive bonus", "Cash vs Karma", "Risk", "You pocket a steep bonus, though whispers follow you in the hall.", salaryCashUsd = 3200.0, karma = -10, finance = 2)
            ),
            requiresCareer = true
        ),
        GeneralEventTemplate(
            id = "car_tech_outage", minAgeYears = 18, maxAgeYears = 75, category = EventCategory.CAREER,
            title = "Midnight Server Outage",
            prompt = "Alerts buzz nonstop after a bad push stalls checkout traffic.",
            choices = listOf(
                choice("rollback", "Coordinate a clean rollback and post-mortem", "Big Coding win", "Tech", "Traffic recovers in eleven minutes and your team salutes you.", coding = 5, discipline = 4, salaryCashUsd = 1600.0),
                choice("patch", "Push a fast hotfix alone", "Stressful", "Risk", "It stops the bleeding, though you lose half a night of sleep.", coding = 3, health = -2)
            ),
            requiresCareer = true, careerFields = setOf("Technology")
        ),
        GeneralEventTemplate(
            id = "car_tech_hack", minAgeYears = 18, maxAgeYears = 75, category = EventCategory.CAREER,
            title = "Internal Hackathon Pitch",
            prompt = "Your company opens a 24-hour sprint for wild new product ideas.",
            choices = listOf(
                choice("demo", "Build a snappy working prototype", "Visibility + Bonus", "Bold", "Executives greenlight a pilot squad around your tool.", coding = 4, charisma = 3, salaryCashUsd = 2200.0, fame = 2),
                choice("judge", "Help review teammate demos", "Calm support", "Safe", "You sharpen your eye for crisp architecture.", smarts = 3, persuasion = 2)
            ),
            requiresCareer = true, careerFields = setOf("Technology")
        ),
        GeneralEventTemplate(
            id = "car_fin_client", minAgeYears = 18, maxAgeYears = 75, category = EventCategory.CAREER,
            title = "Nervous Whale Client",
            prompt = "A major client wants to dump every asset during a brief dip.",
            choices = listOf(
                choice("steady", "Walk them through long-term math", "Persuasion + Bonus", "Steady", "They stay invested and send two referrals next quarter.", persuasion = 4, finance = 4, salaryCashUsd = 2600.0),
                choice("agree", "Execute the sell order fast", "Low friction", "Safe", "They thank you for speed, missing the rebound later.", finance = 1, karma = -1)
            ),
            requiresCareer = true, careerFields = setOf("Finance")
        ),
        GeneralEventTemplate(
            id = "car_fin_model", minAgeYears = 18, maxAgeYears = 75, category = EventCategory.CAREER,
            title = "Spreadsheet Formula Catch",
            prompt = "You spot a subtle tax-rate typo inside a board presentation.",
            choices = listOf(
                choice("flag", "Verify and correct before the meeting", "Reputation boost", "Sharp", "The CFO thanks you personally for saving the room.", finance = 5, discipline = 3, salaryCashUsd = 1900.0),
                choice("quiet", "Let the deck author catch it", "Avoids extra work", "Risk", "The typo slips into Q&A and slows everyone down.", karma = -2)
            ),
            requiresCareer = true, careerFields = setOf("Finance")
        ),
        GeneralEventTemplate(
            id = "car_med_shift", minAgeYears = 18, maxAgeYears = 75, category = EventCategory.CAREER,
            title = "Double-Booked ER Evening",
            prompt = "A flu surge stretches the clinic floor thin just as your shift ends.",
            choices = listOf(
                choice("cover", "Stay two extra hours to triage patients", "Big Karma", "Heroic", "Families leave relieved and the head nurse praises your stamina.", karma = 10, salaryCashUsd = 1500.0, discipline = 3, health = -2),
                choice("handoff", "Do a crisp handoff and rest", "Protects Health", "Safe", "You arrive sharp for tomorrow morning's rounds.", health = 3, discipline = 2)
            ),
            requiresCareer = true, careerFields = setOf("Medicine")
        ),
        GeneralEventTemplate(
            id = "car_med_paper", minAgeYears = 18, maxAgeYears = 75, category = EventCategory.CAREER,
            title = "Case Study Publication",
            prompt = "A senior attending invites you to co-author a rare clinical case note.",
            choices = listOf(
                choice("write", "Spend weekends polishing the draft", "Smarts + Fame", "Study", "The paper gets cited at two regional conferences.", smarts = 5, fame = 4, discipline = 3),
                choice("pass", "Keep weekends strictly off the clock", "Balanced", "Safe", "Your energy stays high for bedside care.", happiness = 4, health = 2)
            ),
            requiresCareer = true, careerFields = setOf("Medicine")
        ),
        GeneralEventTemplate(
            id = "car_law_probono", minAgeYears = 18, maxAgeYears = 75, category = EventCategory.CAREER,
            title = "Pro Bono Tenant Case",
            prompt = "A small family facing an unfair eviction asks your firm for help.",
            choices = listOf(
                choice("take", "Argue their notice defect pro bono", "Huge Karma", "Noble", "The judge tosses the notice and local press notes your win.", karma = 12, persuasion = 4, fame = 3, happiness = 4),
                choice("refer", "Point them to a legal aid hotline", "Measured", "Safe", "You protect your billable week while staying polite.", karma = 2, finance = 1)
            ),
            requiresCareer = true, careerFields = setOf("Law")
        ),
        GeneralEventTemplate(
            id = "car_law_settle", minAgeYears = 18, maxAgeYears = 75, category = EventCategory.CAREER,
            title = "Last-Minute Settlement Offer",
            prompt = "Opposing counsel floats a surprise settlement before jury selection.",
            choices = listOf(
                choice("negotiate", "Push for stronger terms overnight", "Bonus payoff", "Bold", "You secure a cleaner payout for your client.", persuasion = 5, salaryCashUsd = 2800.0),
                choice("accept", "Take the safe deal on the table", "Guaranteed win", "Safe", "Everyone shakes hands and closes the file early.", discipline = 2, happiness = 3)
            ),
            requiresCareer = true, careerFields = setOf("Law")
        ),
        GeneralEventTemplate(
            id = "car_art_deadline", minAgeYears = 18, maxAgeYears = 75, category = EventCategory.CAREER,
            title = "Sponsor Creative Note",
            prompt = "A brand asks you to soften your sharpest joke right before launch.",
            choices = listOf(
                choice("compromise", "Keep the punchline with cleaner framing", "Cash + Respect", "Smart", "Audiences laugh hard and the sponsor renews.", arts = 4, persuasion = 3, salaryCashUsd = 2100.0),
                choice("hold", "Stick strictly to your raw cut", "Fame boost", "Bold", "Fans love the authenticity and share it wildly.", fame = 6, followers = 8000, arts = 3)
            ),
            requiresCareer = true, careerFields = setOf("Arts & Media")
        ),
        GeneralEventTemplate(
            id = "car_hosp_rush", minAgeYears = 18, maxAgeYears = 75, category = EventCategory.CAREER,
            title = "Tour Bus Espresso Rush",
            prompt = "Thirty travelers walk through the door five minutes before close.",
            choices = listOf(
                choice("rally", "Greet them warmly and pull crisp shots", "Big Tips", "Hustle", "They leave glowing five-star reviews and hefty tips.", salaryCashUsd = 950.0, charisma = 3, discipline = 3),
                choice("limit", "Offer brewed drip only for speed", "Low stress", "Safe", "You still close right on time.", discipline = 1, health = 1)
            ),
            requiresCareer = true, careerFields = setOf("Hospitality", "Trades")
        ),
        GeneralEventTemplate(
            id = "car_trade_tip", minAgeYears = 18, maxAgeYears = 75, category = EventCategory.CAREER,
            title = "Emergency Pipe Callout",
            prompt = "A homeowner offers extra for a Sunday afternoon repair visit.",
            choices = listOf(
                choice("fix", "Pack the wrench kit and solve it cleanly", "Great Pay", "Earn", "Fixed in forty minutes with a glowing referral.", salaryCashUsd = 1400.0, streetSmarts = 3, karma = 3),
                choice("monday", "Schedule it for Monday morning", "Rest kept", "Safe", "You keep Sunday strictly for family and rest.", happiness = 3, health = 2)
            ),
            requiresCareer = true, careerFields = setOf("Hospitality", "Trades")
        )
    )

    // 12 Senior events (Ages 60+)
    private val seniors = listOf(
        GeneralEventTemplate(
            id = "sen_garden", minAgeYears = 60, maxAgeYears = 120, category = EventCategory.HEALTH,
            title = "Community Garden Plot",
            prompt = "A sunny raised bed opens up down the street for spring tomatoes.",
            choices = listOf(
                choice("plant", "Grow heirloom tomatoes and basil", "Health + Joy", "Cozy", "Neighbors stop daily to trade recipes and fresh herbs.", health = 4, happiness = 5, karma = 3),
                choice("advise", "Drop by once a week to share tips", "Light pace", "Easy", "Young gardeners love your pruning shortcuts.", charisma = 2, happiness = 3)
            )
        ),
        GeneralEventTemplate(
            id = "sen_chess", minAgeYears = 60, maxAgeYears = 120, category = EventCategory.RELATIONSHIP,
            title = "Park Chess Challenge",
            prompt = "A sharp teenager invites you to a best-of-three at the stone table.",
            choices = listOf(
                choice("play", "Pull out your favorite knight opening", "Smarts + Bond", "Fun", "You drop game one, win two, and promise a rematch next week.", smarts = 3, happiness = 5, charisma = 2),
                choice("teach", "Walk them through endgame traps", "Mentorship", "Kind", "They beam proudly after spotting their first fork.", karma = 5, rel = 3, happiness = 3)
            )
        ),
        GeneralEventTemplate(
            id = "sen_memoir", minAgeYears = 60, maxAgeYears = 120, category = EventCategory.MILESTONE,
            title = "Drafting Your Memoirs",
            prompt = "Family keeps asking you to write down the wildest stories from your youth.",
            choices = listOf(
                choice("write", "Type up twenty short chapters", "Arts + Legacy", "Creative", "Printed copies become treasured bedside reads.", arts = 5, happiness = 5, fame = 2, tokens = 1),
                choice("record", "Record casual voice notes over coffee", "Easy pace", "Warm", "Your laughter makes the recordings priceless.", rel = 4, happiness = 4)
            )
        ),
        GeneralEventTemplate(
            id = "sen_choir", minAgeYears = 60, maxAgeYears = 120, category = EventCategory.MINIGAME,
            title = "Local Community Choir",
            prompt = "The town choir seeks rich harmony voices for its winter concert.",
            choices = listOf(
                choice("sing", "Join Thursday rehearsals", "Joy + Health", "Social", "Standing ovations echo through the hall on opening night.", happiness = 5, arts = 3, charisma = 3, health = 2),
                choice("attend", "Enjoy the front row with friends", "Relaxed", "Safe", "You hum along comfortably with hot cider.", happiness = 3)
            )
        ),
        GeneralEventTemplate(
            id = "sen_radio", minAgeYears = 60, maxAgeYears = 120, category = EventCategory.MILESTONE,
            title = "Restoring an Old Radio",
            prompt = "A mahogany tabletop radio awaits fresh wiring on your workbench.",
            choices = listOf(
                choice("solder", "Restore every dial carefully", "Sharp mind", "DIY", "Clear jazz drifts out across the porch on the first click.", smarts = 4, coding = 2, happiness = 5),
                choice("gift", "Pass it to a young hobbyist", "Kindness", "Warm", "They send back a joyful photo of it working.", karma = 5, happiness = 3)
            )
        ),
        GeneralEventTemplate(
            id = "sen_watch", minAgeYears = 60, maxAgeYears = 120, category = EventCategory.RELATIONSHIP,
            title = "Block Welcome Captain",
            prompt = "New families keep moving in and nobody remembers who brings welcome tea.",
            choices = listOf(
                choice("lead", "Host a breezy Sunday porch hello", "Karma + Bond", "Warm", "Half the block trades phone numbers and homemade cake.", karma = 6, charisma = 3, rel = 3, happiness = 4),
                choice("wave", "Greet passersby warmly from your gate", "Gentle pace", "Easy", "You keep the neighborhood feeling friendly and calm.", happiness = 3, karma = 2)
            )
        ),
        GeneralEventTemplate(
            id = "sen_charity", minAgeYears = 60, maxAgeYears = 120, category = EventCategory.FINANCE,
            title = "Local Library Endowment",
            prompt = "The town library raises funds to replace its children's reading corner.",
            choices = listOf(
                choice("sponsor", "Fund a shelf of illustrated books", "Karma + Legacy", "Noble", "A small brass plate honors your family by the window.", cashUsd = -800.0, karma = 12, fame = 3, happiness = 6),
                choice("read", "Volunteer for Saturday story hour", "Zero cost", "Warm", "Kids crowd around wide-eyed every weekend.", karma = 7, charisma = 2, happiness = 5)
            )
        ),
        GeneralEventTemplate(
            id = "sen_walk_club", minAgeYears = 60, maxAgeYears = 120, category = EventCategory.HEALTH,
            title = "Sunrise Walking Club",
            prompt = "Neighbors invite you to brisk morning loops around the lake path.",
            choices = listOf(
                choice("join", "Lace up three mornings a week", "Big Health", "Active", "Your knees loosen up and energy feels ten years lighter.", health = 6, athletics = 3, happiness = 4),
                choice("stroll", "Take easy evening walks solo", "Calm pace", "Gentle", "Golden hour sunsets keep your mind clear.", health = 3, happiness = 3)
            )
        ),
        GeneralEventTemplate(
            id = "sen_reunion", minAgeYears = 60, maxAgeYears = 120, category = EventCategory.RELATIONSHIP,
            title = "Reunion Keynote Speech",
            prompt = "Old classmates invite you to kick off the decade reunion dinner.",
            choices = listOf(
                choice("speak", "Celebrate the blunders and friendships", "Warm cheers", "Bold", "Laughter shakes the banquet room from start to finish.", charisma = 4, persuasion = 3, fame = 2, happiness = 5),
                choice("toast", "Raise a brief glass from your table", "Relaxed", "Safe", "Short, warm, and straight back to catching up.", rel = 3, happiness = 3)
            )
        ),
        GeneralEventTemplate(
            id = "sen_keepsakes", minAgeYears = 60, maxAgeYears = 120, category = EventCategory.RELATIONSHIP,
            title = "Sorting Attic Heirlooms",
            prompt = "Trunks of handwritten recipes and vintage tools fill the hallway.",
            choices = listOf(
                choice("label", "Label every piece with its story", "Thoughtful", "Warm", "Younger relatives treasure the history attached to each item.", rel = 5, karma = 4, happiness = 4),
                choice("donate", "Send duplicates to a community thrift", "Clean home", "Simple", "The lighter house feels open and refreshing.", karma = 4, happiness = 3)
            )
        ),
        GeneralEventTemplate(
            id = "sen_cooking", minAgeYears = 60, maxAgeYears = 120, category = EventCategory.HEALTH,
            title = "Secret Soup Recipe",
            prompt = "Someone asks how you always get the winter broth so rich.",
            choices = listOf(
                choice("share", "Write out every single pinch and simmer", "Big Karma", "Kind", "Three households cook it the very same weekend.", karma = 6, rel = 3, happiness = 4),
                choice("cook", "Host a giant pot dinner instead", "Shared joy", "Warm", "Empty bowls and full laughter last late into the night.", health = 2, happiness = 6, rel = 4)
            )
        ),
        GeneralEventTemplate(
            id = "sen_tech_class", minAgeYears = 60, maxAgeYears = 120, category = EventCategory.MILESTONE,
            title = "Digital Photo Editing Club",
            prompt = "The rec center hosts a relaxed workshop on restoring faded prints.",
            choices = listOf(
                choice("learn", "Master cropping and color balance", "Modern skill", "Smart", "Old sepia portraits suddenly glow crisp and bright.", smarts = 3, coding = 3, happiness = 4),
                choice("social", "Chat over tea with fellow attendees", "Good company", "Cozy", "You leave with two new coffee buddies.", charisma = 2, happiness = 3)
            )
        )
    )
}
