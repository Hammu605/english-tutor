package com.hammu605.englishtutor.data

object ContentRepository {

    private val baseScenarios = listOf(
        SpeakingScenario(
            id = "daily_talk",
            title = "Daily Small Talk",
            subtitle = "Chat casually about your day & hobbies",
            role = "Friendly Partner",
            difficulty = Difficulty.BEGINNER,
            emoji = "💬",
            opener = "Hey! How is your day going so far? Anything interesting happen today?",
            goal = "Reply naturally using full sentences.",
            sampleReplies = listOf(
                "My day is going well, thanks for asking!",
                "I was a bit busy today, but now I'm relaxing.",
                "Not much, just catching up on some work."
            ),
            tutorTurns = listOf(
                "That sounds nice! What do you usually like to do in your free time?",
                "Awesome! Do you prefer staying indoors or going out with friends?",
                "I totally get that. Speaking English every day really helps build confidence—tell me one plan for tomorrow!",
                "Great job keeping the conversation flowing! You can practice one more sentence or switch scenarios anytime."
            )
        ),
        SpeakingScenario(
            id = "job_interview",
            title = "Job Interview",
            subtitle = "Answer HR & technical interview questions",
            role = "Hiring Manager",
            difficulty = Difficulty.INTERMEDIATE,
            emoji = "💼",
            opener = "Welcome! Thanks for joining today. To start, could you tell me a little about yourself?",
            goal = "Introduce your skills clearly and confidently.",
            sampleReplies = listOf(
                "I have experience working on team projects and solving problems quickly.",
                "I am a fast learner who enjoys building useful software.",
                "I graduated recently and I'm eager to grow in this role."
            ),
            tutorTurns = listOf(
                "Great introduction! What would you say is your biggest strength?",
                "Impressive. Can you share a challenging situation you handled at work or college?",
                "Very well put! Lastly, why do you want to join our company?",
                "Excellent practice! Your answers were structured and confident."
            )
        ),
        SpeakingScenario(
            id = "restaurant",
            title = "At a Restaurant",
            subtitle = "Order food, ask questions, pay the bill",
            role = "Waiter",
            difficulty = Difficulty.BEGINNER,
            emoji = "🍽️",
            opener = "Good evening! Welcome to Bistro Nova. Can I get you started with something to drink?",
            goal = "Use polite phrases like 'Could I have...' or 'I would like...'.",
            sampleReplies = listOf(
                "Could I have a glass of lemon water, please?",
                "I would like to see the menu first, please.",
                "Just regular water for now, thank you."
            ),
            tutorTurns = listOf(
                "Sure thing! Are you ready to order your main course, or do you need a few more minutes?",
                "Wonderful choice! Would you like anything spicy or mild?",
                "Perfect, I'll bring that right out. Is there anything else I can get for you?",
                "Enjoy your meal! When you're ready, you can ask for the bill."
            )
        ),
        SpeakingScenario(
            id = "airport",
            title = "Airport & Travel",
            subtitle = "Check-in, boarding gates & immigration",
            role = "Check-in Officer",
            difficulty = Difficulty.INTERMEDIATE,
            emoji = "✈️",
            opener = "Good morning! May I see your passport and flight ticket, please?",
            goal = "Ask clear questions about seats, luggage, and gates.",
            sampleReplies = listOf(
                "Here you go. Could I get a window seat if available?",
                "Yes, I have one checked bag and a carry-on.",
                "Sure, could you tell me which gate my flight leaves from?"
            ),
            tutorTurns = listOf(
                "Thank you. Are you checking in any luggage today?",
                "Got it. Your flight boards at Gate B12 in about 45 minutes.",
                "Here is your boarding pass. Have a safe and pleasant flight!",
                "Nice work! You handled the airport check-in smoothly."
            )
        ),
        SpeakingScenario(
            id = "doctor",
            title = "Doctor Visit",
            subtitle = "Explain symptoms & understand advice",
            role = "Doctor",
            difficulty = Difficulty.INTERMEDIATE,
            emoji = "🩺",
            opener = "Hello, please have a seat. What brings you in today?",
            goal = "Describe how you feel clearly and ask about medication.",
            sampleReplies = listOf(
                "I've had a headache and a mild fever since yesterday.",
                "My throat hurts when I swallow.",
                "I've been feeling very tired for the past three days."
            ),
            tutorTurns = listOf(
                "I see. Have you taken any medicine for it so far?",
                "Okay, make sure you drink plenty of water and get enough rest.",
                "I'm going to prescribe something light. Do you have any allergies?",
                "Great! You explained your symptoms very clearly."
            )
        ),
        SpeakingScenario(
            id = "tech_meeting",
            title = "Office Standup",
            subtitle = "Share project updates & blockers concisely",
            role = "Team Lead",
            difficulty = Difficulty.ADVANCED,
            emoji = "🧑‍💻",
            opener = "Morning everyone! Could you share a quick update on what you worked on yesterday and what's next?",
            goal = "Keep updates short, structured, and professional.",
            sampleReplies = listOf(
                "Yesterday I completed the login flow; today I'm testing the API.",
                "I'm currently blocked waiting for design feedback on the dashboard.",
                "Everything is on track for Friday's release."
            ),
            tutorTurns = listOf(
                "Thanks for the clear update. Are there any blockers we should discuss offline?",
                "Got it. Do you need any support from QA or design to hit the deadline?",
                "Sounds solid. Let's sync again tomorrow morning!",
                "Well done—your standup update sounded concise and executive-ready."
            ),
            isLockedByGems = true,
            gemCost = 40
        ),
        SpeakingScenario(
            id = "phone_call",
            title = "Business Phone Call",
            subtitle = "Schedule meetings & handle polite follow-ups",
            role = "Client",
            difficulty = Difficulty.ADVANCED,
            emoji = "📞",
            opener = "Hi, thanks for calling back! I wanted to check if we can move our meeting to Thursday.",
            goal = "Confirm timing politely and summarize next steps.",
            sampleReplies = listOf(
                "Thursday afternoon works well for me. Does 3 PM suit you?",
                "Let me check my calendar and get back to you within an hour.",
                "Sure, I'll send an updated calendar invite right away."
            ),
            tutorTurns = listOf(
                "3 PM works great! Should we include anyone else from your team?",
                "Perfect. Could you also share the agenda beforehand?",
                "Wonderful, talk to you on Thursday. Have a great day!",
                "Spot-on business etiquette! That sounded very natural."
            ),
            isLockedByGems = true,
            gemCost = 50
        ),
        SpeakingScenario(
            id = "shopping",
            title = "Shopping & Bargaining",
            subtitle = "Ask for sizes, prices, discounts & returns",
            role = "Store Associate",
            difficulty = Difficulty.BEGINNER,
            emoji = "🛍️",
            opener = "Hi there! Let me know if you're looking for anything specific today.",
            goal = "Practice polite requests about size, price, and return policy.",
            sampleReplies = listOf(
                "Do you have this jacket in a medium size?",
                "Is there any discount on this item?",
                "What is your return policy if it doesn't fit?"
            ),
            tutorTurns = listOf(
                "Yes, we do! Let me check the rack for you. Would you like to try it on?",
                "The fitting rooms are just on your left. How does it look?",
                "We also offer a 14-day exchange policy with the receipt.",
                "Great shopping practice! Short, clear, and polite."
            )
        )
    )

    private val baseCourses = listOf(
        CourseTrack(
            id = "basics",
            title = "Spoken Basics",
            subtitle = "Confident everyday English",
            emoji = "🌱",
            lessons = listOf(
                Lesson(
                    id = "b1",
                    title = "Natural Greetings & Small Talk",
                    durationMin = 5,
                    summary = "Move beyond 'I am fine, thank you.' Learn natural ways native speakers greet and respond.",
                    keyPhrases = listOf(
                        "How's it going?" to "Natural alternative to 'How are you?'",
                        "Pretty good, thanks!" to "Friendly everyday reply",
                        "Long time no see!" to "Greeting someone after a while",
                        "Catch you later." to "Casual goodbye"
                    ),
                    speakingPrompt = "Say a friendly greeting and tell me how your day is going.",
                    quiz = QuizQuestion(
                        question = "Which reply sounds most natural to 'How's it going?'",
                        options = listOf("I am going to market.", "Pretty good, how about you?", "Yes, it goes.", "Fine thank you sir."),
                        correctIndex = 1,
                        explanation = "'How's it going?' asks how you are doing, so 'Pretty good, how about you?' is natural and friendly."
                    )
                ),
                Lesson(
                    id = "b2",
                    title = "Polite Requests at Cafes & Shops",
                    durationMin = 6,
                    summary = "Replace direct commands like 'Give me water' with polite English structures.",
                    keyPhrases = listOf(
                        "Could I have...?" to "Polite way to ask for something",
                        "Would you mind...?" to "Very polite request",
                        "I'd like to order..." to "Restaurant & cafe standard",
                        "How much does this cost?" to "Asking for price cleanly"
                    ),
                    speakingPrompt = "Politely order a cup of coffee and ask for the price.",
                    quiz = QuizQuestion(
                        question = "Choose the most polite way to ask for water:",
                        options = listOf("Give me water.", "I want water now.", "Could I have some water, please?", "Water please give."),
                        correctIndex = 2,
                        explanation = "'Could I have..., please?' sounds warm and respectful everywhere."
                    )
                ),
                Lesson(
                    id = "b3",
                    title = "Talking About Your Daily Routine",
                    durationMin = 7,
                    summary = "Use simple present tense and time connectors to describe your day smoothly.",
                    keyPhrases = listOf(
                        "I usually wake up at..." to "Describe habits",
                        "After that, I..." to "Connect actions smoothly",
                        "In the evening, I unwind by..." to "Sound fluent about relaxation",
                        "I try to wrap up work by..." to "Modern natural phrase"
                    ),
                    speakingPrompt = "Describe three things you usually do in the morning.",
                    quiz = QuizQuestion(
                        question = "Complete: 'She usually ____ to work by metro.'",
                        options = listOf("go", "goes", "going", "gone"),
                        correctIndex = 1,
                        explanation = "With 'he/she/it' in simple present tense, add -s/-es: 'goes'."
                    )
                )
            )
        ),
        CourseTrack(
            id = "workplace",
            title = "Workplace & Career",
            subtitle = "Interviews, meetings & clarity",
            emoji = "🚀",
            lessons = listOf(
                Lesson(
                    id = "w1",
                    title = "Answering 'Tell Me About Yourself'",
                    durationMin = 8,
                    summary = "Use the Present → Past → Future formula to give a crisp 45-second interview intro.",
                    keyPhrases = listOf(
                        "Currently, I work on..." to "Start with your present role/skills",
                        "Previously, I built..." to "Highlight one key achievement",
                        "I'm excited about this role because..." to "Connect to the future"
                    ),
                    speakingPrompt = "Introduce yourself in 2–3 sentences for a job interview.",
                    quiz = QuizQuestion(
                        question = "What is the best structure for 'Tell me about yourself'?",
                        options = listOf("Childhood → School → Hobbies", "Present → Past → Future", "Weaknesses → Salary → Leave", "Reading your resume word for word"),
                        correctIndex = 1,
                        explanation = "Present → Past → Future keeps your answer relevant and concise."
                    )
                ),
                Lesson(
                    id = "w2",
                    title = "Disagreeing Politely in Meetings",
                    durationMin = 6,
                    summary = "Share a different opinion without sounding rude or defensive.",
                    keyPhrases = listOf(
                        "I see your point, however..." to "Acknowledge then contrast",
                        "That's a great idea. One concern is..." to "Constructive pushback",
                        "Could we also consider...?" to "Suggest an alternative"
                    ),
                    speakingPrompt = "Politely disagree with a deadline that feels too short.",
                    quiz = QuizQuestion(
                        question = "Which phrase disagrees most professionally?",
                        options = listOf("You are wrong.", "That will never work.", "I see your point, however we might need more time.", "No, I don't like it."),
                        correctIndex = 2,
                        explanation = "Acknowledging the other person first keeps discussions collaborative."
                    )
                ),
                Lesson(
                    id = "w3",
                    title = "Crisp Status Updates",
                    durationMin = 5,
                    summary = "Communicate progress, next steps, and blockers clearly.",
                    keyPhrases = listOf(
                        "We're on track for..." to "Positive progress update",
                        "I'm currently blocked by..." to "Flag a dependency clearly",
                        "I'll follow up by EOD." to "Set a clear expectation"
                    ),
                    speakingPrompt = "Give a short update on something you finished this week.",
                    quiz = QuizQuestion(
                        question = "What does 'EOD' mean in office English?",
                        options = listOf("Every Other Day", "End of Day", "Extra Office Duty", "End of December"),
                        correctIndex = 1,
                        explanation = "'EOD' stands for 'End of Day'."
                    )
                )
            )
        ),
        CourseTrack(
            id = "grammar",
            title = "Grammar Mastery",
            subtitle = "Fix the most common mistakes",
            emoji = "📘",
            lessons = listOf(
                Lesson(
                    id = "g1",
                    title = "Common Indian-English Fixes",
                    durationMin = 6,
                    summary = "Replace direct Hindi translations with natural global English.",
                    keyPhrases = listOf(
                        "I didn't understand" to "Not: 'I didn't understood'",
                        "Revert / Reply back → Reply" to "'Reply' already means back",
                        "Cousin → Not 'cousin brother'" to "Use 'my cousin'",
                        "I am good at... → Not 'in'" to "Preposition tip"
                    ),
                    speakingPrompt = "Say a sentence about something you are good at.",
                    quiz = QuizQuestion(
                        question = "Which sentence is grammatically correct?",
                        options = listOf("I didn't went there.", "I didn't go there.", "I don't went there.", "I am not went there."),
                        correctIndex = 1,
                        explanation = "After 'didn't', always use the base verb: 'go'."
                    )
                ),
                Lesson(
                    id = "g2",
                    title = "In, On, At (Time & Place)",
                    durationMin = 5,
                    summary = "Simple triangle rule: IN (months/years/cities), ON (days/dates), AT (exact time).",
                    keyPhrases = listOf(
                        "IN 2026 / IN India / IN the morning" to "Bigger periods & places",
                        "ON Monday / ON 15th August" to "Specific days & dates",
                        "AT 7 PM / AT the office" to "Exact times & points"
                    ),
                    speakingPrompt = "Say what day and exact time you usually wake up.",
                    quiz = QuizQuestion(
                        question = "Choose the right preposition: 'The meeting is ___ Monday ___ 10 AM.'",
                        options = listOf("in, at", "on, at", "at, on", "on, in"),
                        correctIndex = 1,
                        explanation = "Use 'on' for days (Monday) and 'at' for exact times (10 AM)."
                    )
                )
            )
        ),
        CourseTrack(
            id = "fluency",
            title = "Fluency & Pronunciation",
            subtitle = "Sound smooth, clear & confident",
            emoji = "🎙️",
            lessons = listOf(
                Lesson(
                    id = "f1",
                    title = "Stop Using Filler Words",
                    durationMin = 5,
                    summary = "Replace 'um, uh, like, actually' with confident pauses and bridge phrases.",
                    keyPhrases = listOf(
                        "That's a great question..." to "Buys thinking time",
                        "Let me think for a second." to "Sounds calm and smart",
                        "In other words..." to "Clarify smoothly"
                    ),
                    speakingPrompt = "Answer 'What makes you happy?' without saying 'um' or 'like'.",
                    quiz = QuizQuestion(
                        question = "What should you do when you need 2 seconds to think while speaking?",
                        options = listOf("Say 'um uh uh'", "Pause silently for a moment", "Talk faster", "Stop speaking completely"),
                        correctIndex = 1,
                        explanation = "A short silent pause sounds far more confident than filler words."
                    )
                ),
                Lesson(
                    id = "f2",
                    title = "Word Stress & Intonation",
                    durationMin = 6,
                    summary = "English is stress-timed. Stress content words (nouns, verbs) and soften tiny words.",
                    keyPhrases = listOf(
                        "I WANT to GO to the STORE." to "Stress key meaning words",
                        "PRE-sent (noun) vs pre-SENT (verb)" to "Stress changes meaning",
                        "Rising pitch at end = Yes/No question" to "Natural question melody"
                    ),
                    speakingPrompt = "Read aloud clearly: 'I really want to improve my spoken English.'",
                    quiz = QuizQuestion(
                        question = "In 'She didn't STEAL the money', stressing 'STEAL' implies:",
                        options = listOf("Someone else took it", "Maybe she borrowed it instead", "She took something else", "Nothing special"),
                        correctIndex = 1,
                        explanation = "Stressing the verb highlights the action—implying she didn't steal it, maybe she borrowed it."
                    )
                )
            )
        )
    )

    private val baseWorksheets = listOf(
        WorksheetItem(
            id = "ws1",
            title = "Past Tense Fix",
            category = "Grammar",
            prompt = "Yesterday, I ____ a really interesting documentary.",
            options = listOf("watch", "watched", "watching", "have watch"),
            correctIndex = 1,
            explanation = "'Yesterday' refers to a completed past time, so use simple past: 'watched'."
        ),
        WorksheetItem(
            id = "ws2",
            title = "Since vs For",
            category = "Grammar",
            prompt = "I have been learning English ____ six months.",
            options = listOf("since", "from", "for", "during"),
            correctIndex = 2,
            explanation = "Use 'for' with a duration (six months) and 'since' with a starting point (January)."
        ),
        WorksheetItem(
            id = "ws3",
            title = "Professional Phrasing",
            category = "Workplace",
            prompt = "Which sentence sounds most professional in an email?",
            options = listOf(
                "Send me the file fast.",
                "Could you please share the updated file?",
                "I need file asap pls.",
                "Revert back with file."
            ),
            correctIndex = 1,
            explanation = "'Could you please share...' is polite, clear, and globally professional."
        ),
        WorksheetItem(
            id = "ws4",
            title = "Preposition Check",
            category = "Grammar",
            prompt = "He is very good ____ explaining complex topics.",
            options = listOf("in", "at", "on", "for"),
            correctIndex = 1,
            explanation = "The correct collocation is always 'good at' + verb-ing/noun."
        ),
        WorksheetItem(
            id = "ws5",
            title = "Everyday Vocabulary",
            category = "Vocabulary",
            prompt = "Pick the better word for 'very tired':",
            options = listOf("exhausted", "sleepy-big", "low", "broken"),
            correctIndex = 0,
            explanation = "'Exhausted' means extremely tired and makes your vocabulary sound richer."
        ),
        WorksheetItem(
            id = "ws6",
            title = "Conditional Logic",
            category = "Fluency",
            prompt = "If I ____ more free time, I would practice speaking every hour.",
            options = listOf("have", "had", "has", "will have"),
            correctIndex = 1,
            explanation = "Second conditional (imaginary present): If + past simple ('had'), would + base verb."
        ),
        WorksheetItem(
            id = "ws7",
            title = "Articles (a / an / the)",
            category = "Grammar",
            prompt = "She is ____ honest leader who listens to everyone.",
            options = listOf("a", "an", "the", "no article"),
            correctIndex = 1,
            explanation = "'Honest' starts with a silent 'h' (vowel sound), so use 'an'."
        ),
        WorksheetItem(
            id = "ws8",
            title = "Natural Idioms",
            category = "Speaking",
            prompt = "What does 'break a leg' mean?",
            options = listOf("Be careful", "Good luck!", "Take a rest", "Stop talking"),
            correctIndex = 1,
            explanation = "'Break a leg' is a friendly idiom meaning 'Good luck!'."
        )
    )

    val levelTestQuestions = listOf(
        QuizQuestion(
            question = "1. She ____ to the gym every morning.",
            options = listOf("go", "goes", "going", "is go"),
            correctIndex = 1,
            explanation = "Third-person singular uses 'goes'."
        ),
        QuizQuestion(
            question = "2. We've lived in Delhi ____ 2021.",
            options = listOf("for", "from", "since", "at"),
            correctIndex = 2,
            explanation = "Use 'since' with a specific year."
        ),
        QuizQuestion(
            question = "3. Would you mind ____ the window?",
            options = listOf("to close", "close", "closing", "closed"),
            correctIndex = 2,
            explanation = "'Would you mind' is followed by a gerund (-ing)."
        ),
        QuizQuestion(
            question = "4. By the time we arrived, the movie ____.",
            options = listOf("already started", "had already started", "starts", "has start"),
            correctIndex = 1,
            explanation = "Past perfect shows an action completed before another past action."
        ),
        QuizQuestion(
            question = "5. Choose the closest synonym for 'meticulous':",
            options = listOf("Careless", "Very detail-oriented", "Extremely fast", "Hesitant"),
            correctIndex = 1,
            explanation = "'Meticulous' means showing great attention to detail."
        )
    )

    val gemStoreItems = listOf(
        GemStoreItem(
            id = "streak_freeze",
            title = "Streak Freeze",
            description = "Protects your daily streak if you miss one day.",
            emoji = "🧊",
            cost = 30
        ),
        GemStoreItem(
            id = "tech_meeting",
            title = "Office Standup Pack",
            description = "Unlock the advanced Tech Meeting speaking scenario.",
            emoji = "🧑‍💻",
            cost = 40
        ),
        GemStoreItem(
            id = "phone_call",
            title = "Business Call Pack",
            description = "Unlock the advanced Business Phone Call scenario.",
            emoji = "📞",
            cost = 50
        ),
        GemStoreItem(
            id = "golden_badge",
            title = "Fluent Speaker Badge",
            description = "Show off a shiny badge on your progress report.",
            emoji = "🏆",
            cost = 80
        )
    )

    val scenarios = baseScenarios + OfflineContentPack.extraScenarios
    val courses = baseCourses + OfflineContentPack.extraCourses
    val worksheets = baseWorksheets + OfflineContentPack.extraWorksheets
    val vocabularyBank = OfflineContentPack.vocabularyBank
    val idiomsBank = OfflineContentPack.idiomsBank
}
