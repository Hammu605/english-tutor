package com.hammu605.englishtutor.data

object OfflineContentPack {

    val extraScenarios = listOf(
        SpeakingScenario(
            id = "hotel_checkin",
            title = "Hotel Check-in",
            subtitle = "Book rooms, ask about Wi-Fi & breakfast",
            role = "Receptionist",
            difficulty = Difficulty.BEGINNER,
            emoji = "🏨",
            opener = "Welcome to Horizon Hotel! Do you have a reservation under your name?",
            goal = "Confirm booking details and ask about hotel facilities.",
            sampleReplies = listOf(
                "Yes, I have a booking under my name for two nights.",
                "Could you tell me the Wi-Fi password and breakfast timing?",
                "Is late check-out possible tomorrow?"
            ),
            tutorTurns = listOf(
                "Got it! May I see a photo ID to complete your check-in?",
                "Breakfast is served from 7 to 10 AM on the first floor. Here's your key card!",
                "The Wi-Fi network is HorizonGuest. Let me know if you need extra towels or room service.",
                "Great job! You handled the hotel check-in naturally."
            )
        ),
        SpeakingScenario(
            id = "bank_account",
            title = "Bank & Finance",
            subtitle = "Ask about cards, transfers & account issues",
            role = "Bank Officer",
            difficulty = Difficulty.INTERMEDIATE,
            emoji = "🏦",
            opener = "Hello! How can I assist you with your bank account today?",
            goal = "Explain financial issues clearly and politely.",
            sampleReplies = listOf(
                "I'd like to open a new savings account. What documents do I need?",
                "My debit card isn't working for online payments.",
                "Could you help me check the status of a failed transfer?"
            ),
            tutorTurns = listOf(
                "Sure, I can help with that. Could you share your account type or transaction date?",
                "Got it. Please bring a valid ID and address proof for verification.",
                "I've noted the issue—it should be resolved within two business days.",
                "Well spoken! Financial vocabulary can be tricky, and you did great."
            )
        ),
        SpeakingScenario(
            id = "college_campus",
            title = "College & Campus",
            subtitle = "Talk to professors, classmates & project teams",
            role = "Classmate",
            difficulty = Difficulty.BEGINNER,
            emoji = "🎓",
            opener = "Hey! Are you ready for next week's presentation? How is your part going?",
            goal = "Collaborate politely and ask for help with studies.",
            sampleReplies = listOf(
                "I've finished the slides, but I still need to practice speaking.",
                "Could we meet in the library tomorrow to review it together?",
                "I'm a bit confused about the third topic—can you explain it?"
            ),
            tutorTurns = listOf(
                "Sure! Let's practice for 15 minutes after class today.",
                "That sounds like a plan. Who should present the conclusion?",
                "Awesome teamwork! We're going to ace this presentation."
            )
        ),
        SpeakingScenario(
            id = "gym_fitness",
            title = "Gym & Fitness",
            subtitle = "Ask a trainer about workouts & diet",
            role = "Fitness Coach",
            difficulty = Difficulty.BEGINNER,
            emoji = "💪",
            opener = "Hey! Welcome to the gym. What's your main fitness goal right now?",
            goal = "Describe routines, goals, and ask for advice.",
            sampleReplies = listOf(
                "I want to lose weight and build stamina slowly.",
                "Could you show me the right form for this exercise?",
                "How many days a week should a beginner work out?"
            ),
            tutorTurns = listOf(
                "Great goal! Starting with 3 to 4 days a week is perfect for consistency.",
                "Make sure to warm up for 5 minutes and stay hydrated throughout.",
                "Keep up that energy—what do you usually eat after a workout?"
            )
        ),
        SpeakingScenario(
            id = "landlord_flat",
            title = "Renting an Apartment",
            subtitle = "Ask about rent, deposit & maintenance",
            role = "Landlord",
            difficulty = Difficulty.INTERMEDIATE,
            emoji = "🏠",
            opener = "Hi! Thanks for coming to see the apartment. What do you think of the place?",
            goal = "Negotiate clearly and ask important housing questions.",
            sampleReplies = listOf(
                "I like the natural light. Is the rent negotiable?",
                "How much is the security deposit and notice period?",
                "Who handles repairs if something like the AC breaks?"
            ),
            tutorTurns = listOf(
                "The deposit is two months' rent, and water charges are included.",
                "We can discuss a slight discount if you sign a 12-month lease.",
                "Great! Let me know by Friday if you'd like to move forward."
            )
        ),
        SpeakingScenario(
            id = "tech_support",
            title = "Customer Support",
            subtitle = "Explain an issue and request a refund or fix",
            role = "Support Agent",
            difficulty = Difficulty.INTERMEDIATE,
            emoji = "🎧",
            opener = "Thank you for contacting support! Can you tell me what issue you're experiencing?",
            goal = "Stay calm, describe problems step-by-step, ask for ETA.",
            sampleReplies = listOf(
                "I ordered an item three days ago, but the wrong product arrived.",
                "The app keeps crashing whenever I try to open my profile.",
                "How long will it take to process my refund?"
            ),
            tutorTurns = listOf(
                "I'm really sorry about that! Could you share your order ID or device model?",
                "I've escalated this to our technical team—you'll receive an update shortly.",
                "Is there anything else I can help you with today?"
            )
        ),
        SpeakingScenario(
            id = "movie_night",
            title = "Movies & Hobbies",
            subtitle = "Share opinions, favorites & recommendations",
            role = "Friend",
            difficulty = Difficulty.BEGINNER,
            emoji = "🎬",
            opener = "Hey! Have you watched any good movies or web series lately?",
            goal = "Express likes, dislikes, and give short reviews.",
            sampleReplies = listOf(
                "Yes, I recently watched a sci-fi thriller and really loved the twist!",
                "I usually prefer comedy shows because they help me relax.",
                "Could you recommend something inspiring to watch this weekend?"
            ),
            tutorTurns = listOf(
                "Ooh, that sounds awesome! What did you like most about it?",
                "I'll definitely add that to my watchlist! Do you like going to theaters or streaming at home?",
                "Talking about hobbies is such a great way to practice natural English!"
            )
        ),
        SpeakingScenario(
            id = "salary_negotiation",
            title = "Salary Negotiation",
            subtitle = "Negotiate compensation professionally",
            role = "HR Manager",
            difficulty = Difficulty.ADVANCED,
            emoji = "💰",
            opener = "We're really excited to offer you this role! Did you get a chance to review the package?",
            goal = "State your value politely using data and market standards.",
            sampleReplies = listOf(
                "Thank you for the offer! Based on my experience, I was hoping for a slightly higher base.",
                "I'm really enthusiastic about the team. Is there flexibility in the compensation?",
                "Could we also review the performance bonus and remote work policy?"
            ),
            tutorTurns = listOf(
                "I understand. Could you share the range you had in mind?",
                "Let me check with the hiring manager and get back to you with an updated offer.",
                "Great poise! You negotiated confidently without sounding pushy."
            )
        ),
        SpeakingScenario(
            id = "networking",
            title = "Networking Event",
            subtitle = "Break the ice & exchange contacts smoothly",
            role = "Industry Peer",
            difficulty = Difficulty.INTERMEDIATE,
            emoji = "🤝",
            opener = "Hi! Great event so far, isn't it? What kind of work brings you here today?",
            goal = "Introduce yourself memorably and keep the chat engaging.",
            sampleReplies = listOf(
                "I'm a developer interested in AI tools and mobile apps.",
                "Nice to meet you! How long have you been working in this field?",
                "Let's connect on LinkedIn so we can stay in touch."
            ),
            tutorTurns = listOf(
                "Oh cool! I've been hearing a lot about that lately. Are you working on any exciting projects?",
                "That sounds fascinating. Have you attended the keynote talk yet?",
                "Awesome chatting with you! I'll definitely send a message on LinkedIn."
            )
        ),
        SpeakingScenario(
            id = "immigration",
            title = "Visa & Immigration",
            subtitle = "Answer travel purpose & stay duration questions",
            role = "Immigration Officer",
            difficulty = Difficulty.ADVANCED,
            emoji = "🛂",
            opener = "Passport, please. What is the purpose of your visit, and how long will you be staying?",
            goal = "Give concise, calm, and factual answers.",
            sampleReplies = listOf(
                "I'm here for a 10-day vacation and sightseeing.",
                "I'm attending a business conference and returning next Friday.",
                "I'll be staying at the Downtown Marriott Hotel."
            ),
            tutorTurns = listOf(
                "Do you have a return ticket booked?",
                "Thank you. Is this your first time visiting?",
                "Everything looks good. Enjoy your stay!"
            )
        )
    )

    val extraCourses = listOf(
        CourseTrack(
            id = "travel",
            title = "Travel & Global Life",
            subtitle = "Airports, hotels, directions & emergencies",
            emoji = "🌍",
            lessons = listOf(
                Lesson(
                    id = "t1",
                    title = "Asking for Directions Clearly",
                    durationMin = 5,
                    summary = "Find your way around any city using simple landmark phrases.",
                    keyPhrases = listOf(
                        "Excuse me, could you tell me the way to...?" to "Polite opener",
                        "Go straight and turn left at the signal." to "Simple directions",
                        "Is it within walking distance?" to "Check distance",
                        "It's right across the street." to "Easy location phrase"
                    ),
                    speakingPrompt = "Ask a stranger how to get to the nearest metro station.",
                    quiz = QuizQuestion(
                        question = "Which is the most polite way to stop someone for directions?",
                        options = listOf("Hey, where is station?", "Excuse me, could you tell me where the station is?", "Tell me station path.", "Station is where?"),
                        correctIndex = 1,
                        explanation = "Starting with 'Excuse me, could you...' is polite and clear."
                    )
                ),
                Lesson(
                    id = "t2",
                    title = "Handling Travel Emergencies",
                    durationMin = 6,
                    summary = "Speak calmly when luggage is lost, flights are delayed, or you need help.",
                    keyPhrases = listOf(
                        "My flight has been delayed." to "Report schedule issue",
                        "I can't find my checked bag." to "Lost luggage phrase",
                        "Could you rebook me on the next flight?" to "Ask for solution",
                        "I need urgent medical assistance." to "Emergency phrase"
                    ),
                    speakingPrompt = "Explain politely that your suitcase did not arrive on the belt.",
                    quiz = QuizQuestion(
                        question = "If your flight is cancelled, what should you ask the desk?",
                        options = listOf("Give plane now.", "Could you please rebook me on the next available flight?", "I go home angry.", "Why no fly?"),
                        correctIndex = 1,
                        explanation = "'Rebook me on the next available flight' is clear and effective."
                    )
                )
            )
        ),
        CourseTrack(
            id = "real_life",
            title = "Real-Life Conversations",
            subtitle = "Sound natural with friends & family",
            emoji = "💬",
            lessons = listOf(
                Lesson(
                    id = "r1",
                    title = "Reacting & Showing Interest",
                    durationMin = 5,
                    summary = "Keep conversations alive with warm reactions instead of just saying 'ok' or 'nice'.",
                    keyPhrases = listOf(
                        "No way! That's amazing!" to "Excited reaction",
                        "Oh, I'm sorry to hear that." to "Empathetic reply",
                        "That makes total sense." to "Agreement",
                        "Tell me more about it!" to "Keep them talking"
                    ),
                    speakingPrompt = "React warmly to a friend who just got a new job.",
                    quiz = QuizQuestion(
                        question = "Your friend failed an exam. What's the best reaction?",
                        options = listOf("Oh nice.", "I'm really sorry to hear that. I'm here if you want to talk.", "That's funny.", "Whatever."),
                        correctIndex = 1,
                        explanation = "Empathy phrases build genuine rapport in English."
                    )
                ),
                Lesson(
                    id = "r2",
                    title = "Making & Declining Plans Politely",
                    durationMin = 6,
                    summary = "Say 'no' politely without sounding rude or making awkward excuses.",
                    keyPhrases = listOf(
                        "Are you free this weekend?" to "Invite someone",
                        "I'd love to, but I'm tied up today." to "Polite decline",
                        "Can we take a rain check?" to "Reschedule casually",
                        "Let's catch up next week!" to "Warm alternative"
                    ),
                    speakingPrompt = "Politely decline a dinner invite and suggest Sunday instead.",
                    quiz = QuizQuestion(
                        question = "What does 'take a rain check' mean?",
                        options = listOf("Check the weather", "Accept an offer for another time later", "Buy an umbrella", "Cancel forever"),
                        correctIndex = 1,
                        explanation = "'Take a rain check' means politely rescheduling for a later date."
                    )
                )
            )
        ),
        CourseTrack(
            id = "vocab_builder",
            title = "Power Vocabulary",
            subtitle = "Upgrade basic words to fluent English",
            emoji = "✨",
            lessons = listOf(
                Lesson(
                    id = "v1",
                    title = "Stop Overusing 'Very'",
                    durationMin = 5,
                    summary = "Swap weak 'very + adjective' pairs for strong, crisp single words.",
                    keyPhrases = listOf(
                        "Very tired → Exhausted" to "Stronger energy word",
                        "Very happy → Delighted / Thrilled" to "Expressive joy",
                        "Very big → Huge / Massive" to "Vivid size",
                        "Very good → Excellent / Outstanding" to "Confident praise"
                    ),
                    speakingPrompt = "Describe your busiest day using 'exhausted' instead of 'very tired'.",
                    quiz = QuizQuestion(
                        question = "Which single word replaces 'very cold'?",
                        options = listOf("Boiling", "Freezing", "Warmish", "Spicy"),
                        correctIndex = 1,
                        explanation = "'Freezing' means extremely cold."
                    )
                ),
                Lesson(
                    id = "v2",
                    title = "Connectors That Sound Smart",
                    durationMin = 6,
                    summary = "Link ideas smoothly like fluent speakers in interviews and essays.",
                    keyPhrases = listOf(
                        "However, ..." to "Polite contrast (better than 'but')",
                        "As a result, ..." to "Show effect clearly",
                        "For instance, ..." to "Natural way to give examples",
                        "Overall, ..." to "Summarize cleanly"
                    ),
                    speakingPrompt = "Make a sentence using 'for instance' to give an example.",
                    quiz = QuizQuestion(
                        question = "Which phrase introduces an example?",
                        options = listOf("However", "For instance", "Meanwhile", "Although"),
                        correctIndex = 1,
                        explanation = "'For instance' means 'for example'."
                    )
                )
            )
        ),
        CourseTrack(
            id = "public_speaking",
            title = "Presentations & Confidence",
            subtitle = "Speak clearly in front of a crowd",
            emoji = "🎤",
            lessons = listOf(
                Lesson(
                    id = "p1",
                    title = "Opening a Presentation Strongly",
                    durationMin = 6,
                    summary = "Hook your audience in the first 20 seconds without boring intros.",
                    keyPhrases = listOf(
                        "Good morning everyone, thanks for joining." to "Warm opening",
                        "Today, I'm going to walk you through..." to "Clear roadmap",
                        "Let's start with a quick question..." to "Engage audience",
                        "Please feel free to jump in with questions." to "Interactive tone"
                    ),
                    speakingPrompt = "Introduce a 2-minute talk about your favorite hobby.",
                    quiz = QuizQuestion(
                        question = "Which opening sounds most engaging?",
                        options = listOf("So um today I talk about app.", "Today, I'll show you how one small habit doubled my productivity.", "Please don't sleep.", "My name is X, bye."),
                        correctIndex = 1,
                        explanation = "A clear value promise instantly grabs attention."
                    )
                ),
                Lesson(
                    id = "p2",
                    title = "Handling Q&A Like a Pro",
                    durationMin = 5,
                    summary = "Stay calm when you don't immediately know the answer to a question.",
                    keyPhrases = listOf(
                        "That's a really thoughtful question." to "Buys time gracefully",
                        "Let me double-check and follow up." to "Honest & professional",
                        "Just to clarify, are you asking about...?" to "Confirm meaning"
                    ),
                    speakingPrompt = "Respond calmly when asked a tough question you need to verify.",
                    quiz = QuizQuestion(
                        question = "What's the best reply if you don't know a statistic during Q&A?",
                        options = listOf("Make up a number", "Say nothing", "That's a great question—I'll verify the exact figure and follow up.", "Change the topic rudely"),
                        correctIndex = 2,
                        explanation = "Honesty combined with a clear follow-up builds trust."
                    )
                )
            )
        )
    )

    val extraWorksheets = listOf(
        WorksheetItem("ws9", "Base Verb After Did", "Grammar", "Did you ____ the email I sent yesterday?", listOf("got", "get", "getting", "gotten"), 1, "After 'did', always use the base verb ('get')."),
        WorksheetItem("ws10", "Much vs Many", "Grammar", "How ____ books do you read in a year?", listOf("much", "many", "lot", "little"), 1, "'Books' is countable, so use 'many'."),
        WorksheetItem("ws11", "Less vs Fewer", "Grammar", "There are ____ mistakes in your essay today!", listOf("less", "fewer", "little", "much"), 1, "Use 'fewer' for countable nouns like 'mistakes'."),
        WorksheetItem("ws12", "Their / There / They're", "Grammar", "____ going to launch the new app tomorrow.", listOf("Their", "There", "They're", "Them"), 2, "'They're' is short for 'They are'."),
        WorksheetItem("ws13", "Say vs Tell", "Speaking", "Can you ____ me the truth?", listOf("say", "tell", "speak", "talk"), 1, "Use 'tell' when mentioning the listener ('tell me')."),
        WorksheetItem("ws14", "Borrow vs Lend", "Vocabulary", "Could you ____ me your charger for an hour?", listOf("borrow", "lend", "take", "keep"), 1, "'Lend' means to give temporarily; 'borrow' means to take temporarily."),
        WorksheetItem("ws15", "Make vs Do", "Speaking", "I need to ____ a quick phone call.", listOf("do", "make", "take", "get"), 1, "The natural collocation is 'make a call'."),
        WorksheetItem("ws16", "Make vs Do #2", "Speaking", "She always ____ her homework before dinner.", listOf("makes", "does", "do", "making"), 1, "The natural collocation is 'do homework'."),
        WorksheetItem("ws17", "Polite Interrupt", "Workplace", "How do you politely join a busy meeting conversation?", listOf("Shut up, listen.", "Sorry to jump in, could I add a quick point?", "Stop talking now.", "Wait for me."), 1, "'Sorry to jump in' is polite and professional."),
        WorksheetItem("ws18", "Indian-English Fix", "Speaking", "Which sentence is correct?", listOf("Please do the needful fast.", "Could you please take care of this?", "Revert back to me.", "I am having two brothers."), 1, "'Could you please take care of this?' is clear global English."),
        WorksheetItem("ws19", "Have vs Am Having", "Grammar", "I ____ two sisters and a dog.", listOf("am having", "have", "has", "having"), 1, "For possession/family, use simple present 'have'."),
        WorksheetItem("ws20", "Listen vs Hear", "Vocabulary", "I love to ____ to music while coding.", listOf("hear", "listen", "heard", "listening"), 1, "'Listen to' describes paying active attention."),
        WorksheetItem("ws21", "Idiom: Piece of Cake", "Idioms", "The test was a piece of cake!", listOf("Very sweet", "Very easy", "Very expensive", "Very long"), 1, "'A piece of cake' means something is super easy."),
        WorksheetItem("ws22", "Idiom: Once in a Blue Moon", "Idioms", "I eat fast food once in a blue moon.", listOf("Every night", "Very rarely", "At midnight", "Every Monday"), 1, "Means something happens very rarely."),
        WorksheetItem("ws23", "Idiom: Hit the Sack", "Idioms", "I'm exhausted, I'm going to hit the sack.", listOf("Go to sleep", "Go shopping", "Start working", "Exercise"), 0, "'Hit the sack' is a casual idiom for going to bed."),
        WorksheetItem("ws24", "Idiom: Under the Weather", "Idioms", "I'm feeling a bit under the weather today.", listOf("Wet in rain", "Slightly sick/unwell", "Very angry", "Excited"), 1, "Means feeling slightly ill or tired."),
        WorksheetItem("ws25", "Phrasal Verb: Give Up", "Vocabulary", "Never ____ on practicing English!", listOf("give in", "give up", "give away", "give out"), 1, "'Give up' means to quit or stop trying."),
        WorksheetItem("ws26", "Phrasal Verb: Figure Out", "Vocabulary", "We need to ____ this bug before release.", listOf("figure up", "figure out", "figure in", "figure off"), 1, "'Figure out' means to solve or understand."),
        WorksheetItem("ws27", "Stronger Word: Very Angry", "Vocabulary", "Pick the stronger word for 'very angry':", listOf("furious", "mild", "shy", "bored"), 0, "'Furious' means extremely angry."),
        WorksheetItem("ws28", "Stronger Word: Very Small", "Vocabulary", "Pick the stronger word for 'very small':", listOf("massive", "tiny", "tall", "broad"), 1, "'Tiny' means extremely small."),
        WorksheetItem("ws29", "Tag Question", "Grammar", "You're coming to the party, ____?", listOf("are you", "aren't you", "isn't it", "don't you"), 1, "Positive statement 'You're' takes negative tag 'aren't you?'."),
        WorksheetItem("ws30", "Used To", "Grammar", "I ____ play cricket every evening in school.", listOf("use to", "used to", "am used", "using to"), 1, "'Used to' expresses a past habit that stopped."),
        WorksheetItem("ws31", "Either / Neither", "Grammar", "Neither Ravi nor his friends ____ coming.", listOf("is", "are", "was", "be"), 1, "With 'neither...nor', verb agrees with the nearest subject ('friends' → 'are')."),
        WorksheetItem("ws32", "Modal: Should vs Must", "Grammar", "You ____ wear a seatbelt while driving—it's the law.", listOf("might", "must", "could", "would"), 1, "'Must' expresses strong obligation or law."),
        WorksheetItem("ws33", "Email Closing", "Workplace", "Which closing works best for a formal email?", listOf("Later bro,", "Best regards,", "Bye bye,", "Ok thx,"), 1, "'Best regards,' is clean and universally professional."),
        WorksheetItem("ws34", "Pronunciation: Silent Letter", "Speaking", "Which word has a silent 'k'?", listOf("Keep", "Kind", "Knowledge", "Key"), 2, "The 'k' in 'knowledge' (and 'knife', 'know') is silent."),
        WorksheetItem("ws35", "Silent 'b'", "Speaking", "Which word has a silent 'b'?", listOf("Table", "Doubt", "Bring", "Best"), 1, "'Doubt' is pronounced /daʊt/ — the 'b' is silent."),
        WorksheetItem("ws36", "Gerund after Enjoy", "Grammar", "I really enjoy ____ new languages.", listOf("learn", "to learn", "learning", "learned"), 2, "The verb 'enjoy' is always followed by verb-ing ('learning').")
    )

    val vocabularyBank = listOf(
        VocabWord("Confident", "Sure of your own abilities", "आत्मविश्वासी", "She sounded very confident in the interview.", "Mindset"),
        VocabWord("Fluent", "Able to speak smoothly and effortlessly", "धाराप्रवाह", "Daily practice makes you fluent faster.", "Speaking"),
        VocabWord("Eloquent", "Fluent and persuasive in speaking", "प्रभावशाली वक्ता", "He gave an eloquent speech at graduation.", "Speaking"),
        VocabWord("Articulate", "Expressing ideas clearly", "स्पष्ट बोलने वाला", "Try to be articulate during meetings.", "Workplace"),
        VocabWord("Consistent", "Doing something regularly without gaps", "निरंतर", "Consistent practice beats cramming.", "Mindset"),
        VocabWord("Resilient", "Able to recover quickly from difficulties", "मजबूत / लचीला", "Resilient learners turn mistakes into growth.", "Mindset"),
        VocabWord("Exhausted", "Extremely tired", "बेहद थका हुआ", "I was exhausted after the 10-hour shift.", "Daily"),
        VocabWord("Delighted", "Very pleased and happy", "बेहद खुश", "I'm delighted to hear about your promotion!", "Daily"),
        VocabWord("Fascinating", "Extremely interesting", "रोचक / आकर्षक", "That documentary was fascinating.", "Daily"),
        VocabWord("Essential", "Absolutely necessary", "अत्यंत आवश्यक", "Sleep is essential for good memory.", "Daily"),
        VocabWord("Postpone", "Delay to a later time", "टालना", "We had to postpone the meeting until Friday.", "Workplace"),
        VocabWord("Collaborate", "Work jointly on a project", "मिलकर काम करना", "Designers and engineers collaborate daily.", "Workplace"),
        VocabWord("Priority", "Something more important than others", "प्राथमिकता", "Finishing the client demo is our top priority.", "Workplace"),
        VocabWord("Acknowledge", "Accept or recognize the truth/point", "स्वीकार करना", "Always acknowledge a teammate's effort.", "Workplace"),
        VocabWord("Negotiate", "Discuss to reach an agreement", "बातचीत कर समझौता करना", "She negotiated a better deadline politely.", "Workplace"),
        VocabWord("Concise", "Short and clear without extra words", "संक्षिप्त और स्पष्ट", "Keep your standup update concise.", "Workplace"),
        VocabWord("Ambiguous", "Unclear or open to multiple meanings", "अस्पष्ट", "Avoid ambiguous instructions in emails.", "Advanced"),
        VocabWord("Pragmatic", "Practical and realistic", "व्यावहारिक", "We need a pragmatic solution right now.", "Advanced"),
        VocabWord("Meticulous", "Showing great attention to detail", "बारीकी से काम करने वाला", "He is meticulous when reviewing code.", "Advanced"),
        VocabWord("Spontaneous", "Done naturally without prior planning", "स्वाभाविक / अचानक", "We took a spontaneous road trip.", "Daily"),
        VocabWord("Itinerary", "Planned route or schedule for a trip", "यात्रा कार्यक्रम", "Here is our three-day travel itinerary.", "Travel"),
        VocabWord("Accommodate", "Provide space or adjust for someone", "जगह/सुविधा देना", "The hotel can accommodate late check-in.", "Travel"),
        VocabWord("Convenient", "Easy and suitable for your needs", "सुविधाजनक", "Is 4 PM convenient for a quick call?", "Daily"),
        VocabWord("Gratitude", "Feeling of thankfulness", "आभार", "Express gratitude for small wins every day.", "Mindset"),
        VocabWord("Perspective", "A particular way of viewing things", "दृष्टिकोण", "Thanks for sharing a fresh perspective.", "Workplace"),
        VocabWord("Momentum", "Forward energy that keeps growing", "गति", "A 7-day streak builds great momentum.", "Mindset"),
        VocabWord("Substantial", "Large in amount or importance", "काफी बड़ा / महत्वपूर्ण", "You made substantial progress this month.", "Advanced"),
        VocabWord("Inefficient", "Wasting time or energy", "अकुशल", "Manual copying is slow and inefficient.", "Workplace"),
        VocabWord("Versatile", "Able to adapt to many uses", "बहुमुखी", "English is a versatile global language.", "Speaking"),
        VocabWord("Clarify", "Make something easier to understand", "स्पष्ट करना", "Could you clarify the second point?", "Workplace")
    )

    val idiomsBank = listOf(
        IdiomItem("Break the ice", "Start a conversation in a relaxed way", "बातचीत की शुरुआत करना", "A quick joke helped break the ice."),
        IdiomItem("Piece of cake", "Something very easy", "बहुत आसान काम", "Ordering food in English is a piece of cake now!"),
        IdiomItem("Once in a blue moon", "Happens very rarely", "कभी-कभार", "I visit my hometown once in a blue moon."),
        IdiomItem("Hit the nail on the head", "Describe something with 100% accuracy", "सटीक बात कहना", "You hit the nail on the head with that idea."),
        IdiomItem("Under the weather", "Feeling slightly sick or tired", "तबीयत ठीक न लगना", "I'm a bit under the weather today."),
        IdiomItem("Bite the bullet", "Face a hard task bravely", "कठिन काम का सामना करना", "I bit the bullet and spoke in front of 50 people."),
        IdiomItem("Call it a day", "Stop working for the day", "आज का काम खत्म करना", "Let's call it a day and resume tomorrow."),
        IdiomItem("On the same page", "Agreeing and understanding similarly", "एक जैसी समझ होना", "Glad we're all on the same page."),
        IdiomItem("Cut corners", "Do something cheaply or poorly to save time", "शॉर्टकट मारना", "Never cut corners on audio quality."),
        IdiomItem("Better late than never", "Late is still better than not doing it", "देर आए दुरुस्त आए", "You finally joined the gym—better late than never!"),
        IdiomItem("Speak of the devil", "When someone appears right as you mention them", "शैतान का नाम लिया और हाजिर", "Speak of the devil, here comes Rahul!"),
        IdiomItem("Back to the drawing board", "Start over after a plan failed", "फिर से शुरुआत करना", "The test failed, so back to the drawing board."),
        IdiomItem("Get out of hand", "Become hard to control", "हाथ से निकल जाना", "The discussion got out of hand quickly."),
        IdiomItem("Time flies", "Time passes very quickly", "वक्त बहुत जल्दी बीतता है", "Time flies when you enjoy learning."),
        IdiomItem("Hang in there", "Don't give up; stay patient", "हिम्मत रखो, डटे रहो", "Hang in there—your fluency is improving fast!"),
        IdiomItem("Take a rain check", "Politely postpone an invite", "फिर कभी मिलेंगे", "I'm busy tonight, can I take a rain check?"),
        IdiomItem("Think outside the box", "Think creatively", "लीक से हटकर सोचना", "We need to think outside the box."),
        IdiomItem("Actions speak louder than words", "What you do matters more than what you say", "कहने से ज्यादा करना मायने रखता है", "Keep showing up—actions speak louder than words."),
        IdiomItem("Burn the midnight oil", "Work or study very late at night", "देर रात तक मेहनत करना", "She burned the midnight oil before her interview."),
        IdiomItem("Kill two birds with one stone", "Solve two problems with one action", "एक तीर से दो शिकार", "Listening to English podcasts kills two birds with one stone.")
    )
}
