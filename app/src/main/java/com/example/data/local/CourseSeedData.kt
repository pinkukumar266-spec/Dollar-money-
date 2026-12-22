package com.example.data.local

import com.example.data.local.entity.CourseEntity
import com.example.data.local.entity.LessonEntity

object CourseSeedData {
    const val COURSE_DIGITAL_MARKETING = "digital_marketing"
    const val COURSE_SHARE_MARKET = "share_market"
    const val COURSE_TEAM_WORK = "team_work"
    const val COURSE_SAVE_MONEY = "save_money"
    const val COURSE_ADV_WEALTH = "adv_wealth"
    const val COURSE_CRYPTO_FINTECH = "crypto_fintech"
    const val COURSE_REAL_ESTATE = "real_estate"
    const val COURSE_GLOBAL_SCALING = "global_scaling"
    const val COURSE_AI_BUSINESS = "ai_business"
    const val COURSE_STARTUP_VENTURE = "startup_venture"
    const val COURSE_HNI_PORTFOLIO = "hni_portfolio"
    const val COURSE_BILLIONAIRE_BLUEPRINT = "billionaire_blueprint"
    const val COURSE_ENTERPRISE_CAPITAL = "enterprise_capital"
    const val COURSE_APEX_SYNDICATE = "apex_syndicate"

    fun dailyIncentiveForCourse(courseId: String, amountPaidInr: Int): Int {
        return when {
            amountPaidInr >= 49999 -> 1650
            amountPaidInr >= 39999 -> 1300
            amountPaidInr >= 29999 -> 1000
            amountPaidInr >= 24999 -> 800
            amountPaidInr >= 19999 -> 650
            amountPaidInr >= 17999 -> 550
            amountPaidInr >= 15999 -> 500
            amountPaidInr >= 12999 -> 400
            amountPaidInr >= 9999 -> 300
            amountPaidInr >= 7999 -> 240
            amountPaidInr >= 5999 -> 180
            amountPaidInr >= 4999 -> 150
            amountPaidInr >= 3999 -> 120
            amountPaidInr >= 2999 -> 100
            amountPaidInr >= 2099 -> 60
            amountPaidInr >= 1099 -> 30
            else -> when (courseId) {
                COURSE_DIGITAL_MARKETING -> 30
                COURSE_SHARE_MARKET -> 60
                COURSE_TEAM_WORK -> 100
                COURSE_SAVE_MONEY -> 120
                else -> (amountPaidInr * 0.03).toInt().coerceAtLeast(10)
            }
        }
    }

    val courses: List<CourseEntity> = listOf(
        CourseEntity(
            id = COURSE_DIGITAL_MARKETING,
            orderIndex = 1,
            titleHindi = "डिजिटल मार्केटिंग मास्टरी",
            titleEnglish = "Digital Marketing",
            subtitleHindi = "सोशल मीडिया, SEO, Meta Ads और ऑनलाइन कमाई की संपूर्ण हिंदी ट्रेनिंग",
            descriptionHindi = "यह कोर्स आपको बिल्कुल बेसिक से लेकर एडवांस डिजिटल मार्केटिंग तक सिखाता है। इसमें आप सीखेंगे कि किसी भी बिजनेस या खुद के ब्रांड को ऑनलाइन कैसे बढ़ाया जाए, लीड्स कैसे जनरेट करें और फ्रीलांसिंग से नियमित आय कैसे कमाएं।",
            priceInr = 1099,
            durationHindi = "6 मॉड्यूल • 4.5 घंटे",
            levelHindi = "बेसिक से प्रो",
            instructorName = "राहुल शर्मा (डिजिटल ग्रोथ कोच)",
            highlightsHindi = "Instagram और YouTube ग्रोथ फॉर्मूला|Google व Meta Ads प्रैक्टिकल गाइड|SEO रैंकिंग और वेबसाइट ट्रैफिक|क्लाइंट और फ्रीलांसिंग से कमाई के तरीके",
            dailyIncentiveInr = 30
        ),
        CourseEntity(
            id = COURSE_SHARE_MARKET,
            orderIndex = 2,
            titleHindi = "शेयर मार्केट प्रो कोर्स",
            titleEnglish = "Share Market",
            subtitleHindi = "फंडामेंटल, चार्ट पैटर्न, रिस्क मैनेजमेंट और वेल्थ क्रिएशन हिंदी में",
            descriptionHindi = "शेयर बाजार में समझदारी से निवेश और ट्रेडिंग सीखने के लिए बनाया गया संपूर्ण हिंदी कोर्स। इसमें NSE/BSE की कार्यप्रणाली, कंपनी की बैलेंस शीट पढ़ना, कैंडलस्टिक चार्ट एनालिसिस और पूंजी सुरक्षा के नियम विस्तार से सिखाए गए हैं।",
            priceInr = 2099,
            durationHindi = "6 मॉड्यूल • 6 घंटे",
            levelHindi = "इंटरमीडिएट से एडवांस",
            instructorName = "अमित वर्मा (मार्केट एनालिस्ट)",
            highlightsHindi = "NSE, BSE और Demat की सही समझ|कंपनी फंडामेंटल और P/E, ROE एनालिसिस|कैंडलस्टिक और सपोर्ट-रेसिस्टेंस चार्ट|स्टॉप-लॉस और रिस्क मैनेजमेंट के नियम",
            dailyIncentiveInr = 60
        ),
        CourseEntity(
            id = COURSE_TEAM_WORK,
            orderIndex = 3,
            titleHindi = "टीम वर्क और लीडरशिप",
            titleEnglish = "Team Work",
            subtitleHindi = "हाई-परफॉर्मेंस टीम निर्माण, कम्युनिकेशन और बिजनेस स्केलिंग मास्टरी",
            descriptionHindi = "एक मजबूत टीम किसी भी बिजनेस या नेटवर्क की असली ताकत होती है। यह कोर्स आपको प्रभावी लीडरशिप, टीम के सदस्यों में तालमेल, लक्ष्य विभाजन, विवाद समाधान और बड़े पैमाने पर टीम को लीड करने की व्यावहारिक कला सिखाता है।",
            priceInr = 2999,
            durationHindi = "6 मॉड्यूल • 7 घंटे",
            levelHindi = "लीडरशिप मास्टरी",
            instructorName = "नेहा गुप्ता (लीडरशिप मेंटर)",
            highlightsHindi = "सिनर्जी और टीम बिल्डिंग की रणनीति|प्रभावी कम्युनिकेशन और ट्रस्ट निर्माण|स्मार्ट लक्ष्य निर्धारण व डेलीगेशन|विवाद समाधान और नेटवर्क स्केलिंग",
            dailyIncentiveInr = 100
        ),
        CourseEntity(
            id = COURSE_SAVE_MONEY,
            orderIndex = 4,
            titleHindi = "सेव मनी और पर्सनल फाइनेंस",
            titleEnglish = "Save Money",
            subtitleHindi = "स्मार्ट बचत, बजटिंग, इमरजेंसी फंड और कर्ज-मुक्त जीवन की संपूर्ण हिंदी गाइड",
            descriptionHindi = "यह कोर्स आपको अपनी कमाई को सही ढंग से संभालने, अनावश्यक खर्च कम करने, मजबूत इमरजेंसी फंड बनाने, कर्ज से बाहर निकलने और भविष्य के लिए सुरक्षित वित्तीय योजना बनाने की पूरी प्रैक्टिकल समझ हिंदी में देता है।",
            priceInr = 3999,
            durationHindi = "6 मॉड्यूल • 6.5 घंटे",
            levelHindi = "संपूर्ण फाइनेंस मास्टरी",
            instructorName = "विवेक जोशी (पर्सनल फाइनेंस कोच)",
            highlightsHindi = "50-30-20 बजटिंग और स्मार्ट बचत नियम|इमरजेंसी फंड और परिवार सुरक्षा योजना|कर्ज (EMI/Loan) से जल्दी मुक्ति की रणनीति|टैक्स सेविंग और आर्थिक आज़ादी रोडमैप",
            dailyIncentiveInr = 120
        ),
        CourseEntity(
            id = COURSE_ADV_WEALTH,
            orderIndex = 5,
            titleHindi = "एडवांस वेल्थ क्रिएशन",
            titleEnglish = "Advanced Wealth",
            subtitleHindi = "दीर्घकालिक संपत्ति निर्माण और बहु-आयामी निवेश रणनीतियाँ",
            descriptionHindi = "उन्नत धन प्रबंधन और पोर्टफोलियो विविधीकरण के माध्यम से भारी संपत्ति बनाने की संपूर्ण मार्गदर्शिका।",
            priceInr = 4999,
            durationHindi = "6 मॉड्यूल • 5 घंटे",
            levelHindi = "एडवांस",
            instructorName = "राजेश मल्होत्रा",
            highlightsHindi = "पोर्टफोलियो डायवर्सिफिकेशन|एसेट एलोकेशन|कंपाउंडिंग मास्टरक्लास",
            dailyIncentiveInr = 150
        ),
        CourseEntity(
            id = COURSE_CRYPTO_FINTECH,
            orderIndex = 6,
            titleHindi = "क्रिप्टो और फिनटेक मास्टरी",
            titleEnglish = "Crypto & Fintech",
            subtitleHindi = "ब्लॉकचेन, डिजिटल एसेट्स और आधुनिक फिनटेक इकोसिस्टम",
            descriptionHindi = "डिजिटल मुद्राओं और ब्लॉकचेन तकनीक की गहरी समझ के साथ भविष्य के वित्त में निवेश करना सीखें।",
            priceInr = 5999,
            durationHindi = "6 मॉड्यूल • 5.5 घंटे",
            levelHindi = "एडवांस",
            instructorName = "विक्रम सिंह",
            highlightsHindi = "ब्लॉकचेन फंडामेंटल्स|रिस्क मैनेजमेंट|डिफ़ाई टूल्स",
            dailyIncentiveInr = 180
        ),
        CourseEntity(
            id = COURSE_REAL_ESTATE,
            orderIndex = 7,
            titleHindi = "रियल एस्टेट और एसेट मास्टरी",
            titleEnglish = "Real Estate Mastery",
            subtitleHindi = "प्रॉपर्टी निवेश, कमर्शियल एसेट्स और पैसिव रेंटल इनकम",
            descriptionHindi = "रियल एस्टेट बाजार में सही संपत्ति चुनकर उच्च रिटर्न और पैसिव इनकम जनरेट करने की मास्टरक्लास।",
            priceInr = 7999,
            durationHindi = "6 मॉड्यूल • 6 घंटे",
            levelHindi = "एक्सपर्ट",
            instructorName = "सुनील कपूर",
            highlightsHindi = "प्रॉपर्टी वैल्यूएशन|लीगल ड्यू डिलिजेंस|रेंटल यील्ड ऑप्टिमाइज़ेशन",
            dailyIncentiveInr = 240
        ),
        CourseEntity(
            id = COURSE_GLOBAL_SCALING,
            orderIndex = 8,
            titleHindi = "ग्लोबल बिजनेस स्केलिंग प्रो",
            titleEnglish = "Global Scaling Pro",
            subtitleHindi = "अंतरराष्ट्रीय बाजारों में विस्तार और ब्रांड ग्लोबल पोजीशनिंग",
            descriptionHindi = "अपने व्यवसाय को सीमाओं से परे ले जाकर वैश्विक स्तर पर स्केल करने की रणनीतिक ट्रेनिंग।",
            priceInr = 9999,
            durationHindi = "6 मॉड्यूल • 7 घंटे",
            levelHindi = "एक्सपर्ट",
            instructorName = "अनिल अंबानी",
            highlightsHindi = "ग्लोबल मार्केट एंट्री|क्रॉस-बॉर्डर ऑपरेशंस|ब्रांड ग्लोबलाइजेशन",
            dailyIncentiveInr = 300
        ),
        CourseEntity(
            id = COURSE_AI_BUSINESS,
            orderIndex = 9,
            titleHindi = "AI और ऑटोमेशन बिजनेस",
            titleEnglish = "AI Automation Biz",
            subtitleHindi = "आर्टिफिशियल इंटेलिजेंस से बिजनेस ऑटोमेशन और सुपर ग्रोथ",
            descriptionHindi = "AI टूल्स और ऑटोमेशन सिस्टम का उपयोग करके अपने व्यापार को 10x गति से बढ़ाने की मास्टरक्लास।",
            priceInr = 12999,
            durationHindi = "6 मॉड्यूल • 7.5 घंटे",
            levelHindi = "एक्सपर्ट",
            instructorName = "डॉ. करण मेहरा",
            highlightsHindi = "जेनेरेटिव AI इंटीग्रेशन|वर्कफ्लो ऑटोमेशन|डेटा ड्रिवन डिसीजन मेकिंग",
            dailyIncentiveInr = 400
        ),
        CourseEntity(
            id = COURSE_STARTUP_VENTURE,
            orderIndex = 10,
            titleHindi = "स्टार्टअप फंडिंग और वेंचर ग्रोथ",
            titleEnglish = "Startup Funding",
            subtitleHindi = "एंजेल इन्वेस्टर्स, वीसी फंडिंग और बिजनेस पिचिंग मास्टरी",
            descriptionHindi = "अपने स्टार्टअप के लिए फंडिंग जुटाने, इन्वेस्टर पिच तैयार करने और वेंचर को तेजी से बढ़ाने की ट्रेनिंग।",
            priceInr = 15999,
            durationHindi = "6 मॉड्यूल • 8 घंटे",
            levelHindi = "एलीट",
            instructorName = "रोहित खन्ना",
            highlightsHindi = "पिच deck मास्टरी|वैल्यूएशन नेगोशिएशन|वेंचर कैपिटल नेटवर्क",
            dailyIncentiveInr = 500
        ),
        CourseEntity(
            id = COURSE_HNI_PORTFOLIO,
            orderIndex = 11,
            titleHindi = "HNI पोर्टफोलियो मैनेजमेंट",
            titleEnglish = "HNI Portfolio",
            subtitleHindi = "अल्ट्रा-वेल्थ इंडिविजुअल पोर्टफोलियो और टैक्स आर्बिट्रेज",
            descriptionHindi = "बड़े निवेशकों के लिए बनाई जाने वाली संपत्ति सुरक्षा और टैक्स अनुकूलन रणनीतियाँ।",
            priceInr = 17999,
            durationHindi = "6 मॉड्यूल • 8.5 घंटे",
            levelHindi = "एलीट",
            instructorName = "सandeep बंसल",
            highlightsHindi = "अल्ट्रा-वेल्थ स्ट्रैटेजी|टैक्स आर्बिट्रेज|कैपिटल प्रिजर्वेशन",
            dailyIncentiveInr = 550
        ),
        CourseEntity(
            id = COURSE_BILLIONAIRE_BLUEPRINT,
            orderIndex = 12,
            titleHindi = "अल्टीमेट बिलेनियर ब्लूप्रिंट",
            titleEnglish = "Billionaire Blueprint",
            subtitleHindi = "दिग्गज उद्योगपतियों की सोच, रणनीति और साम्राज्य निर्माण",
            descriptionHindi = "दुनिया के शीर्ष उद्यमियों और बिलेनियरों द्वारा अपनाए जाने वाले साम्राज्य निर्माण के गुप्त सिद्धांत।",
            priceInr = 19999,
            durationHindi = "6 मॉड्यूल • 9 घंटे",
            levelHindi = "एलीट",
            instructorName = "विवेक बिंद्रा",
            highlightsHindi = "एम्पायर बिल्डिंग|स्ट्रैटेजिक विजन|एक्जीक्यूशन एक्सीलेंस",
            dailyIncentiveInr = 650
        ),
        CourseEntity(
            id = COURSE_ENTERPRISE_CAPITAL,
            orderIndex = 13,
            titleHindi = "एलीट एंटरप्राइज कैपिटल",
            titleEnglish = "Enterprise Capital",
            subtitleHindi = "बड़े पैमाने पर कॉर्पोरेट संरचना और पूंजी प्रबंधन",
            descriptionHindi = "विशाल कॉर्पोरेट संरचनाओं, होल्डिंग कंपनियों और वैश्विक पूंजी का प्रबंधन करने की मास्टरक्लास।",
            priceInr = 24999,
            durationHindi = "6 मॉड्यूल • 10 घंटे",
            levelHindi = "सुप्रीम एलीट",
            instructorName = "गौतम सिंघानिया",
            highlightsHindi = "कॉर्पोरेट स्ट्रक्चरिंग|कैपिटल डिप्लॉयमेंट|मर्जर एंड एक्विजिशन",
            dailyIncentiveInr = 800
        ),
        CourseEntity(
            id = COURSE_APEX_SYNDICATE,
            orderIndex = 14,
            titleHindi = "एपिक्स वेल्थ सिंडिकेट",
            titleEnglish = "Apex Syndicate",
            subtitleHindi = "सर्वोच्च स्तर का निवेश सिंडिकेट और लाइफटाइम वेल्थ किंगडम",
            descriptionHindi = "Dollar Money का सबसे उच्चतम और प्रतिष्ठित वित्तीय साम्राज्य निर्माण पाठ्यक्रम। सर्वोच्च दैनिक रिटर्न और वीआईपी प्राथमिकता।",
            priceInr = 49999,
            durationHindi = "12 मॉड्यूल • 15 घंटे",
            levelHindi = "सुप्रीम सुप्रीम",
            instructorName = "पिंकू कुमार (चेयरमैन)",
            highlightsHindi = "सुप्रीम डेली रिटर्न|VIP सिंडिकेट एक्सेस|लाइफटाइम किंगडम रॉयल्टी",
            dailyIncentiveInr = 1650
        )
    )

    val lessons: List<LessonEntity> = listOf(
        // Course 1: Digital Marketing (₹1,020)
        LessonEntity(
            courseId = COURSE_DIGITAL_MARKETING,
            lessonNumber = 1,
            titleHindi = "डिजिटल मार्केटिंग की शुरुआत और अवसर",
            durationMinutes = 35,
            isFreePreview = true,
            summaryHindi = "आज के डिजिटल युग में पारंपरिक मार्केटिंग से आगे निकलकर ऑनलाइन मार्केटिंग क्यों जरूरी है।",
            contentHindi = """
                1. डिजिटल मार्केटिंग क्या है?
                इंटरनेट, स्मार्टफोन, सोशल मीडिया, सर्च इंजन और ईमेल के माध्यम से किसी उत्पाद या सेवा को सही ग्राहकों तक पहुँचाना ही डिजिटल मार्केटिंग है।

                2. इसके मुख्य स्तंभ:
                • Search Engine Optimization (SEO): Google पर बिना विज्ञापन दिए ऊपर रैंक करना।
                • Social Media Marketing: Instagram, Facebook, YouTube और LinkedIn पर ब्रांड बनाना।
                • Performance Ads: कम बजट में सटीक ग्राहकों तक विज्ञापन पहुँचाना।
                • Content & Email Marketing: ग्राहकों का भरोसा जीतना और बार-बार बिक्री बढ़ाना।

                3. करियर और कमाई के अवसर:
                भारत में छोटे व्यापारियों से लेकर बड़ी कंपनियों तक सभी को डिजिटल मार्केटर की जरूरत है। आप जॉब, फ्रीलांसिंग या खुद का ऑनलाइन बिजनेस शुरू कर सकते हैं।
            """.trimIndent(),
            actionTaskHindi = "आज का कार्य: किसी एक निच (जैसे फिटनेस, एजुकेशन या लोकल दुकान) को चुनें और लिखें कि उनके ग्राहक किस सोशल मीडिया प्लेटफॉर्म पर सबसे ज्यादा समय बिताते हैं।"
        ),
        LessonEntity(
            courseId = COURSE_DIGITAL_MARKETING,
            lessonNumber = 2,
            titleHindi = "सोशल मीडिया मार्केटिंग: Instagram व YouTube ग्रोथ",
            durationMinutes = 45,
            isFreePreview = false,
            summaryHindi = "Reels, Shorts और कंटेंट हुक्स की मदद से ऑर्गेनिक फॉलोअर्स और एंगेजमेंट कैसे बढ़ाएं।",
            contentHindi = """
                1. प्रोफाइल ऑप्टिमाइजेशन:
                • साफ प्रोफाइल फोटो और स्पष्ट बायो लिखें: आप किसकी मदद करते हैं और क्या समाधान देते हैं।
                • कॉल-टू-एक्शन (CTA) लिंक हमेशा सक्रिय रखें।

                2. 3-सेकंड हुक फॉर्मूला:
                पहले 3 सेकंड में दर्शक का ध्यान पकड़ना सबसे जरूरी है। सवाल पूछें, चौंकाने वाला तथ्य बताएं या समस्या को सीधे दिखाएं।

                3. 80-20 कंटेंट नियम:
                80% कंटेंट लोगों को सिखाने, प्रेरित करने या समस्या सुलझाने वाला होना चाहिए और केवल 20% कंटेंट में अपने कोर्स या उत्पाद की बात करें।
            """.trimIndent(),
            actionTaskHindi = "आज का कार्य: अपनी निच के लिए 3 दमदार वीडियो हुक्स (पहले 3 सेकंड की लाइन) हिंदी में तैयार करें।"
        ),
        LessonEntity(
            courseId = COURSE_DIGITAL_MARKETING,
            lessonNumber = 3,
            titleHindi = "SEO और वेबसाइट ट्रैफिक बढ़ाने के नियम",
            durationMinutes = 50,
            isFreePreview = false,
            summaryHindi = "कीवर्ड रिसर्च, ऑन-पेज SEO और लोकल SEO से Google सर्च में पहले पेज पर आने की तकनीक।",
            contentHindi = """
                1. कीवर्ड रिसर्च की कला:
                ग्राहक Google पर क्या सर्च कर रहे हैं? जैसे "Best digital course in Hindi" या "घर बैठे बिजनेस कैसे करें"। कम कॉम्पिटिशन और ज्यादा सर्च वाले कीवर्ड चुनें।

                2. ऑन-पेज SEO चेकलिस्ट:
                • Title Tag में मुख्य कीवर्ड शुरुआत में रखें।
                • URL छोटा और साफ रखें।
                • इमेज में Alt Text और आर्टिकल में H1, H2 हेडिंग्स का सही उपयोग करें।

                3. Google Business Profile (लोकल SEO):
                स्थानीय ग्राहकों के लिए अपनी प्रोफाइल वेरीफाई करें और नियमित कस्टमर रिव्यू प्राप्त करें।
            """.trimIndent(),
            actionTaskHindi = "आज का कार्य: अपने विषय से जुड़े 10 ऐसे कीवर्ड लिखें जिन्हें लोग हिंदी या हिंग्लिश में सर्च करते हैं।"
        ),
        LessonEntity(
            courseId = COURSE_DIGITAL_MARKETING,
            lessonNumber = 4,
            titleHindi = "Meta Ads और Google Ads से लीड जनरेशन",
            durationMinutes = 55,
            isFreePreview = false,
            summaryHindi = "कम बजट में सही ऑडियंस टारगेटिंग करके क्वालिटी लीड्स और सेल्स निकालना सीखें।",
            contentHindi = """
                1. सही कैंपेन ऑब्जेक्टिव चुनना:
                यदि आपको ग्राहकों के नंबर या ईमेल चाहिए तो 'Leads' या 'Sales' ऑब्जेक्टिव चुनें, केवल 'Boost Post' पर पैसा न लगाएं।

                2. ऑडियंस टारगेटिंग के 3 स्तर:
                • Location & Age: आपका असली खरीदार किस शहर और उम्र का है।
                • Interests & Behavior: उनकी रुचियां क्या हैं।
                • Lookalike Audience: पुराने ग्राहकों जैसे नए लोग।

                3. ROI और CPL ट्रैक करना:
                Cost Per Lead (CPL) और Return on Ad Spend (ROAS) को रोज जांचें और जो क्रिएटिव अच्छा प्रदर्शन न करे उसे बंद कर दें।
            """.trimIndent(),
            actionTaskHindi = "आज का कार्य: ₹500 प्रतिदिन के बजट में एक आदर्श ग्राहक का प्रोफाइल (उम्र, शहर, रुचि) कागज पर तैयार करें।"
        ),
        LessonEntity(
            courseId = COURSE_DIGITAL_MARKETING,
            lessonNumber = 5,
            titleHindi = "कंटेंट क्रिएशन, कॉपीराइटिंग और पर्सनल ब्रांडिंग",
            durationMinutes = 40,
            isFreePreview = false,
            summaryHindi = "AIDA फॉर्मूला से ऐसी पोस्ट और स्क्रिप्ट लिखना जो पाठकों को ग्राहक में बदल दे।",
            contentHindi = """
                1. AIDA कॉपीराइटिंग फ्रेमवर्क:
                • Attention: आकर्षक हेडलाइन से ध्यान खींचें।
                • Interest: कहानी या डेटा से रुचि जगाएं।
                • Desire: बताएं कि आपका समाधान उनकी जिंदगी कैसे आसान बनाएगा।
                • Action: स्पष्ट अगला कदम बताएं (जैसे "अभी रजिस्टर करें")।

                2. पर्सनल ब्रांडिंग का महत्व:
                लोग कंपनियों से ज्यादा इंसानों पर भरोसा करते हैं। अपने अनुभव, केस स्टडी और वास्तविक परिणाम साझा करें।
            """.trimIndent(),
            actionTaskHindi = "आज का कार्य: AIDA फॉर्मूला का उपयोग करके किसी भी एक प्रोडक्ट के लिए 5 लाइन का विज्ञापन टेक्स्ट लिखें।"
        ),
        LessonEntity(
            courseId = COURSE_DIGITAL_MARKETING,
            lessonNumber = 6,
            titleHindi = "फ्रीलांसिंग और क्लाइंट से कमाई का रोडमैप",
            durationMinutes = 45,
            isFreePreview = false,
            summaryHindi = "अपना पोर्टफोलियो बनाकर पहले क्लाइंट को कैसे पिच करें और मासिक रिटेनर कमाई शुरू करें।",
            contentHindi = """
                1. पोर्टफोलियो तैयार करना:
                शुरुआत में 2-3 सैंपल प्रोजेक्ट्स या खुद के पेज की ग्रोथ का केस स्टडी बनाएं।

                2. क्लाइंट पिचिंग के 3 रास्ते:
                • LinkedIn और Instagram पर लोकल बिजनेस मालिकों को कस्टम ऑडिट वीडियो भेजें।
                • फ्रीलांस प्लेटफॉर्म और रेफरल नेटवर्क का उपयोग करें।
                • पहले 15 दिनों का छोटा ट्रायल पैकेज ऑफर करें।

                3. प्राइसिंग मॉडल:
                वन-टाइम फीस की जगह मासिक रिटेनर (Monthly Retainer) मॉडल पर काम करें ताकि हर महीने स्थिर आय हो।
            """.trimIndent(),
            actionTaskHindi = "आज का कार्य: अपने आसपास के 5 बिजनेस की सूची बनाएं जिन्हें आप सोशल मीडिया या वेबसाइट सुधारने का प्रस्ताव भेज सकते हैं।"
        ),

        // Course 2: Share Market (₹2,099)
        LessonEntity(
            courseId = COURSE_SHARE_MARKET,
            lessonNumber = 1,
            titleHindi = "शेयर मार्केट की बुनियादी समझ: NSE, BSE और Demat",
            durationMinutes = 45,
            isFreePreview = true,
            summaryHindi = "शेयर क्या होता है, बाजार कैसे काम करता है और सुरक्षित शुरुआत के लिए क्या-क्या जरूरी है।",
            contentHindi = """
                1. शेयर (Stock) का असली अर्थ:
                जब आप किसी कंपनी का शेयर खरीदते हैं, तो आप उस कंपनी के एक छोटे हिस्से के मालिक (Shareholder) बनते हैं। कंपनी के मुनाफे और विकास के साथ आपके शेयर की कीमत बढ़ती है।

                2. NSE और BSE क्या हैं?
                • BSE (Bombay Stock Exchange): एशिया का सबसे पुराना स्टॉक एक्सचेंज, जिसका इंडेक्स Sensex है।
                • NSE (National Stock Exchange): भारत का सबसे बड़ा एक्सचेंज, जिसका मुख्य इंडेक्स Nifty 50 है।

                3. Demat और Trading Account:
                शेयर डिजिटल रूप में Demat Account में सुरक्षित रहते हैं, और खरीद-बिक्री SEBI-रजिस्टर्ड ब्रोकर के Trading Account से होती है।
            """.trimIndent(),
            actionTaskHindi = "आज का कार्य: Nifty 50 की शीर्ष 10 कंपनियों के नाम और उनके मुख्य बिजनेस लिखें।"
        ),
        LessonEntity(
            courseId = COURSE_SHARE_MARKET,
            lessonNumber = 2,
            titleHindi = "फंडामेंटल एनालिसिस: मजबूत कंपनी कैसे चुनें?",
            durationMinutes = 65,
            isFreePreview = false,
            summaryHindi = "P/E Ratio, ROE, कर्ज (Debt-to-Equity) और लगातार मुनाफे के आधार पर गुणवत्ता वाली कंपनी पहचानें।",
            contentHindi = """
                1. बिजनेस मॉडल और Moat समझें:
                ऐसी कंपनी चुनें जिसका उत्पाद लोग बार-बार खरीदते हों और जिसके पास प्रतिस्पर्धियों से मजबूत बढ़त (Moat) हो।

                2. 4 मुख्य वित्तीय अनुपात (Ratios):
                • ROE (Return on Equity): कम से कम 15%+ होना मजबूत संकेत है।
                • Debt-to-Equity: 1 से कम (या शून्य कर्ज) वाली कंपनियां संकट में सुरक्षित रहती हैं।
                • P/E Ratio: इंडस्ट्री के औसत से तुलना करें ताकि आप महंगा शेयर न खरीदें।
                • Revenue & Profit Growth: पिछले 3-5 वर्षों में बिक्री और शुद्ध लाभ लगातार बढ़ रहा हो।
            """.trimIndent(),
            actionTaskHindi = "आज का कार्य: किसी 1 पसंदीदा कंपनी का ROE, P/E और कर्ज स्तर जांचकर नोट्स बनाएं।"
        ),
        LessonEntity(
            courseId = COURSE_SHARE_MARKET,
            lessonNumber = 3,
            titleHindi = "टेक्निकल एनालिसिस और कैंडलस्टिक पैटर्न",
            durationMinutes = 65,
            isFreePreview = false,
            summaryHindi = "प्राइस एक्शन, सपोर्ट-रेसिस्टेंस, वॉल्यूम और मुख्य कैंडलस्टिक पैटर्न पढ़ना सीखें।",
            contentHindi = """
                1. कैंडलस्टिक चार्ट की भाषा:
                • हरी (Bullish) कैंडल बताती है कि क्लोजिंग प्राइस ओपनिंग से ऊपर है (खरीदार हावी)।
                • लाल (Bearish) कैंडल बताती है कि क्लोजिंग प्राइस ओपनिंग से नीचे है (विक्रेता हावी)।

                2. Support और Resistance:
                • Support वह स्तर है जहाँ कीमत गिरने के बाद बार-बार रुककर ऊपर जाती है।
                • Resistance वह छत है जहाँ कीमत बढ़ने के बाद दबाव महसूस करती है।

                3. ट्रेंड की पहचान:
                "Trend is your friend" — Uptrend में Higher High और Higher Low बनते हैं।
            """.trimIndent(),
            actionTaskHindi = "आज का कार्य: किसी भी बड़े शेयर के डेली चार्ट पर पिछले 3 महीनों का Support और Resistance स्तर मार्क करें।"
        ),
        LessonEntity(
            courseId = COURSE_SHARE_MARKET,
            lessonNumber = 4,
            titleHindi = "रिस्क मैनेजमेंट और स्टॉप-लॉस के सुनहरे नियम",
            durationMinutes = 60,
            isFreePreview = false,
            summaryHindi = "बाजार में पैसा कमाने से पहले अपनी पूंजी को बड़े नुकसान से बचाना कैसे सीखें।",
            contentHindi = """
                1. 1% से 2% रिस्क नियम:
                किसी भी एक ट्रेड में अपनी कुल पूंजी का 1%–2% से ज्यादा जोखिम कभी न लें।

                2. Stop-Loss (SL) क्यों अनिवार्य है?
                स्टॉप-लॉस आपका सुरक्षा कवच है। ट्रेड लेने से पहले ही तय करें कि गलत साबित होने पर आप कहाँ बाहर निकलेंगे।

                3. Risk-to-Reward Ratio (1:2 या 1:3):
                यदि आपका संभावित नुकसान ₹1,000 है, तो लक्ष्य कम से कम ₹2,000 से ₹3,000 का होना चाहिए।
            """.trimIndent(),
            actionTaskHindi = "आज का कार्य: ₹50,000 की काल्पनिक पूंजी के लिए अपना अधिकतम प्रति-ट्रेड जोखिम (2%) और पोजिशन साइज निकालें।"
        ),
        LessonEntity(
            courseId = COURSE_SHARE_MARKET,
            lessonNumber = 5,
            titleHindi = "लॉन्ग-टर्म वेल्थ क्रिएशन, SIP और कंपाउंडिंग",
            durationMinutes = 55,
            isFreePreview = false,
            summaryHindi = "समय और अनुशासन की शक्ति से नियमित निवेश को बड़े फंड में कैसे बदलें।",
            contentHindi = """
                1. कंपाउंडिंग का आठवां अजूबा:
                नियमित समय तक निवेशित रहने पर मुनाफे पर भी मुनाफा मिलता है। समय सबसे बड़ा गुणक है।

                2. डायवर्सिफिकेशन (विविधीकरण):
                सारा पैसा एक ही सेक्टर में न लगाएं। बैंकिंग, IT, FMCG और हेल्थकेयर जैसे मजबूत क्षेत्रों में संतुलन रखें।

                3. SIP अनुशासन:
                बाजार के उतार-चढ़ाव की चिंता किए बिना हर महीने निश्चित तारीख पर निवेश करने से औसत कीमत संतुलित रहती है।
            """.trimIndent(),
            actionTaskHindi = "आज का कार्य: अगले 10 वर्षों के लिए अपने मासिक निवेश बजट का एक यथार्थवादी लक्ष्य तय करें।"
        ),
        LessonEntity(
            courseId = COURSE_SHARE_MARKET,
            lessonNumber = 6,
            titleHindi = "ट्रेडिंग साइकोलॉजी और आम गलतियों से बचाव",
            durationMinutes = 60,
            isFreePreview = false,
            summaryHindi = "डर (Fear), लालच (Greed) और FOMO पर नियंत्रण रखकर अनुशासित निवेशक बनें।",
            contentHindi = """
                1. भावनात्मक जाल से बचें:
                • FOMO: दूसरों को मुनाफा कमाते देख बिना रिसर्च के शेयर न खरीदें।
                • Revenge Trading: नुकसान की भरपाई के लिए तुरंत बड़ा और जल्दबाजी वाला ट्रेड न लें।

                2. ट्रेडिंग जर्नल बनाएँ:
                हर निवेश या ट्रेड का कारण, एंट्री प्राइस, स्टॉप-लॉस और सीख लिखें। महीने में एक बार अपनी गलतियों की समीक्षा करें।
            """.trimIndent(),
            actionTaskHindi = "आज का कार्य: अपनी 3 नियम वाली 'पर्सनल ट्रेडिंग नियम सूची' तैयार करें जिसे आप कभी नहीं तोड़ेंगे।"
        ),

        // Course 3: Team Work (₹2,999)
        LessonEntity(
            courseId = COURSE_TEAM_WORK,
            lessonNumber = 1,
            titleHindi = "प्रभावी टीम वर्क की शक्ति और सिनर्जी सिद्धांत",
            durationMinutes = 55,
            isFreePreview = true,
            summaryHindi = "अकेले काम करने और एकजुट टीम के साथ बड़े लक्ष्य हासिल करने में क्या अंतर है।",
            contentHindi = """
                1. सिनर्जी (1 + 1 = 11) क्या है?
                जब अलग-अलग कौशल वाले लोग एक साझा विजन के लिए साथ आते हैं, तो उनकी सामूहिक क्षमता व्यक्तिगत प्रयास से कई गुना बढ़ जाती है।

                2. महान टीम के 4 आधार:
                • स्पष्ट साझा लक्ष्य (Shared Vision)
                • पारस्परिक सम्मान और भरोसा
                • जवाबदेही (Accountability)
                • निरंतर सीखने की संस्कृति

                3. टीम लीडर की भूमिका:
                लीडर केवल आदेश नहीं देता, बल्कि हर सदस्य की ताकत पहचानकर उसे सही स्थान पर काम करने का अवसर देता है।
            """.trimIndent(),
            actionTaskHindi = "आज का कार्य: अपनी टीम या परिवार के 3 लोगों की सबसे बड़ी ताकत लिखें और सोचें कि वे किस काम में श्रेष्ठ हैं।"
        ),
        LessonEntity(
            courseId = COURSE_TEAM_WORK,
            lessonNumber = 2,
            titleHindi = "कम्युनिकेशन स्किल्स और टीम में विश्वास निर्माण",
            durationMinutes = 70,
            isFreePreview = false,
            summaryHindi = "सक्रिय श्रवण (Active Listening), स्पष्ट संवाद और पारदर्शिता से टीम में भरोसा कैसे जगाएं।",
            contentHindi = """
                1. Active Listening का नियम:
                जवाब देने के लिए नहीं, बल्कि सामने वाले की बात को पूरी तरह समझने के लिए सुनें।

                2. रचनात्मक फीडबैक (SBI मॉडल):
                • Situation: किस स्थिति की बात हो रही है।
                • Behavior: क्या व्यवहार दिखा।
                • Impact: उसका क्या प्रभाव पड़ा।
                प्रशंसा सबके सामने करें और सुधार की सलाह अकेले में दें।

                3. पारदर्शिता से भरोसा:
                लक्ष्य, समय-सीमा और अपेक्षाएँ पहले से स्पष्ट रखने से गलतफहमियाँ खत्म होती हैं।
            """.trimIndent(),
            actionTaskHindi = "आज का कार्य: किसी एक सहकर्मी या टीम सदस्य के अच्छे काम की खुलकर और सटीक शब्दों में सराहना करें।"
        ),
        LessonEntity(
            courseId = COURSE_TEAM_WORK,
            lessonNumber = 3,
            titleHindi = "SMART लक्ष्य निर्धारण और कार्य विभाजन",
            durationMinutes = 75,
            isFreePreview = false,
            summaryHindi = "बड़े प्रोजेक्ट्स को छोटे कार्यों में बाँटना और सही व्यक्ति को सही जिम्मेदारी सौंपना सीखें।",
            contentHindi = """
                1. SMART गोल फ्रेमवर्क:
                लक्ष्य Specific (स्पष्ट), Measurable (मापने योग्य), Achievable (प्राप्त करने योग्य), Relevant और Time-bound (समयबद्ध) होना चाहिए।

                2. स्मार्ट डेलीगेशन के 5 कदम:
                • काम का स्पष्ट परिणाम बताएं।
                • जरूरी संसाधन और अधिकार दें।
                • चेक-इन की तारीख तय करें।
                • माइक्रो-मैनेजमेंट से बचें और टीम पर भरोसा दिखाएं।
            """.trimIndent(),
            actionTaskHindi = "आज का कार्य: अपने अगले सप्ताह के 1 बड़े लक्ष्य को SMART फॉर्मेट में लिखकर 3 छोटे स्टेप्स में बाँटें।"
        ),
        LessonEntity(
            courseId = COURSE_TEAM_WORK,
            lessonNumber = 4,
            titleHindi = "लीडरशिप क्वालिटी और टीम मोटिवेशन",
            durationMinutes = 70,
            isFreePreview = false,
            summaryHindi = "मुश्किल समय में टीम का मनोबल ऊँचा रखना और उदाहरण पेश करके नेतृत्व करना।",
            contentHindi = """
                1. Lead by Example:
                जो समयबद्धता, अनुशासन और सकारात्मकता आप टीम से चाहते हैं, सबसे पहले उसे अपने व्यवहार में दिखाएं।

                2. मोटिवेशन के आंतरिक कारण:
                केवल पैसे से ज्यादा लोगों को सम्मान, सीखने का अवसर और अपने काम के महत्व का एहसास प्रेरित करता है।

                3. छोटे-छोटे मील के पत्थर मनाना:
                हर छोटी सफलता को पहचानें; इससे लंबी यात्रा में भी टीम की ऊर्जा बनी रहती है।
            """.trimIndent(),
            actionTaskHindi = "आज का कार्य: इस सप्ताह अपनी टीम के लिए एक छोटा उत्साहवर्धक चेक-इन या सराहना सत्र आयोजित करें।"
        ),
        LessonEntity(
            courseId = COURSE_TEAM_WORK,
            lessonNumber = 5,
            titleHindi = "विवाद समाधान और समस्या निवारण",
            durationMinutes = 75,
            isFreePreview = false,
            summaryHindi = "टीम के भीतर मतभेदों को सकारात्मक ऊर्जा में बदलकर त्वरित समाधान निकालना सीखें।",
            contentHindi = """
                1. समस्या पर ध्यान दें, व्यक्ति पर नहीं:
                मतभेद होना स्वाभाविक है। लीडर का काम दोष ढूँढना नहीं, बल्कि प्रक्रिया को बेहतर बनाना है।

                2. Win-Win समाधान प्रक्रिया:
                • दोनों पक्षों की बात शांति से सुनें।
                • साझा लक्ष्य की याद दिलाएं।
                • 2-3 व्यावहारिक विकल्प निकालकर सहमति बनाएं।
            """.trimIndent(),
            actionTaskHindi = "आज का कार्य: किसी पुरानी असहमति के बारे में सोचें और लिखें कि वहाँ Win-Win समाधान क्या हो सकता था।"
        ),
        LessonEntity(
            courseId = COURSE_TEAM_WORK,
            lessonNumber = 6,
            titleHindi = "हाई-परफॉर्मेंस नेटवर्क और बिजनेस स्केलिंग",
            durationMinutes = 75,
            isFreePreview = false,
            summaryHindi = "प्रक्रियाएँ (SOP), लीडर डेवलपमेंट और सिस्टम बनाकर अपने संगठन को स्केल करना।",
            contentHindi = """
                1. लीडर्स तैयार करें, फॉलोअर्स नहीं:
                असली लीडर अपने जैसे और सक्षम लीडर तैयार करता है ताकि काम किसी एक व्यक्ति पर निर्भर न रहे।

                2. SOP (Standard Operating Procedures):
                बार-बार होने वाले कामों की लिखित प्रक्रिया बनाएं ताकि हर नया सदस्य तेजी से काम सीख सके।

                3. साप्ताहिक रिव्यू सिस्टम:
                हर सप्ताह 20 मिनट की बैठक में KPI, चुनौतियाँ और अगले सप्ताह की प्राथमिकताएँ तय करें।
            """.trimIndent(),
            actionTaskHindi = "आज का कार्य: अपने किसी एक नियमित कार्य के लिए 5-बिंदु की सरल SOP तैयार करें।"
        ),

        // Course 4: Save Money (₹3,999)
        LessonEntity(
            courseId = COURSE_SAVE_MONEY,
            lessonNumber = 1,
            titleHindi = "पैसे बचाने का मनोविज्ञान और 50-30-20 बजट नियम",
            durationMinutes = 50,
            isFreePreview = true,
            summaryHindi = "अपनी आमदनी को तीन स्मार्ट हिस्सों में बाँटकर हर महीने निश्चित बचत कैसे सुनिश्चित करें।",
            contentHindi = """
                1. बचत पहले, खर्च बाद में:
                अधिकांश लोग खर्च करने के बाद जो बचता है उसे बचाते हैं। सफल नियम है: पहले अपनी बचत अलग करें, फिर बचे हुए पैसे से खर्च करें।

                2. 50-30-20 गोल्डन बजट फॉर्मूला:
                • 50% जरूरतें (Needs): किराया, राशन, बिजली बिल, स्कूल फीस।
                • 30% इच्छाएं (Wants): घूमना, बाहर खाना, नए गैजेट्स।
                • 20% बचत व निवेश (Savings): इमरजेंसी फंड और भविष्य निर्माण।

                3. खर्च ट्रैकिंग की आदत:
                हर छोटे-बड़े खर्च को 30 दिन तक नोट करने से 15% से 25% तक छिपी हुई फिजूलखर्ची तुरंत दिखने लगती है।
            """.trimIndent(),
            actionTaskHindi = "आज का कार्य: अपनी मासिक आय लिखें और 50-30-20 नियम से हर श्रेणी का सटीक ₹ बजट तय करें।"
        ),
        LessonEntity(
            courseId = COURSE_SAVE_MONEY,
            lessonNumber = 2,
            titleHindi = "इमरजेंसी फंड और परिवार की वित्तीय सुरक्षा",
            durationMinutes = 60,
            isFreePreview = false,
            summaryHindi = "अचानक आने वाले संकट से बचने के लिए 6 महीने का सुरक्षा फंड और सही बीमा कवच बनाना।",
            contentHindi = """
                1. इमरजेंसी फंड क्या है?
                आपके मासिक जरूरी खर्चों के कम से कम 6 महीने के बराबर राशि अलग बैंक खाते या लिक्विड फंड में सुरक्षित होनी चाहिए ताकि नौकरी या स्वास्थ्य संकट में कर्ज न लेना पड़े।

                2. सुरक्षा कवच (Insurance First):
                • Health Insurance: अस्पताल के बड़े खर्चों से आपकी बचत को बचाता है।
                • Term Life Insurance: कमाने वाले सदस्य के परिवार को आर्थिक सुरक्षा देता है।

                3. बीमा और निवेश को अलग रखें:
                बचत के लिए शुद्ध निवेश और सुरक्षा के लिए शुद्ध टर्म व हेल्थ प्लान अधिक प्रभावी होते हैं।
            """.trimIndent(),
            actionTaskHindi = "आज का कार्य: अपने मासिक जरूरी खर्चों को जोड़कर उसे 6 से गुणा करें — यही आपका इमरजेंसी फंड लक्ष्य है।"
        ),
        LessonEntity(
            courseId = COURSE_SAVE_MONEY,
            lessonNumber = 3,
            titleHindi = "फिजूलखर्ची रोकने और मासिक बचत बढ़ाने के स्मार्ट तरीके",
            durationMinutes = 65,
            isFreePreview = false,
            summaryHindi = "इम्पल्स शॉपिंग, सब्सक्रिप्शन लीकेज और दैनिक छोटे खर्चों को नियंत्रित करने के प्रैक्टिकल नियम।",
            contentHindi = """
                1. 72-घंटे का खरीदारी नियम:
                कोई भी गैर-जरूरी महंगी वस्तु खरीदने से पहले 72 घंटे इंतजार करें। 80% मामलों में खरीदने की तात्कालिक इच्छा समाप्त हो जाती है।

                2. सब्सक्रिप्शन और UPI लीकेज ऑडिट:
                अनचाहे ऐप सब्सक्रिप्शन, बार-बार ऑनलाइन फूड ऑर्डर और बिना योजना की सेल शॉपिंग की हर महीने समीक्षा करें।

                3. वैल्यू-पर-यूज सिद्धांत:
                किसी भी वस्तु को ब्रांड देखकर नहीं, बल्कि उसके वास्तविक उपयोग के आधार पर खरीदें।
            """.trimIndent(),
            actionTaskHindi = "आज का कार्य: पिछले 30 दिनों के UPI व बैंक स्टेटमेंट से 3 ऐसे खर्च पहचानें जिन्हें अगले महीने रोका जा सकता है।"
        ),
        LessonEntity(
            courseId = COURSE_SAVE_MONEY,
            lessonNumber = 4,
            titleHindi = "कर्ज (Debt/EMI) से मुक्ति की Snowball व Avalanche रणनीति",
            durationMinutes = 70,
            isFreePreview = false,
            summaryHindi = "क्रेडिट कार्ड और महंगे लोन के जाल से बाहर निकलने का चरणबद्ध गणितीय प्लान।",
            contentHindi = """
                1. अच्छा कर्ज बनाम बुरा कर्ज:
                ऊँचे ब्याज वाले क्रेडिट कार्ड बकाया और अनावश्यक उपभोक्ता EMI आपकी बचत को तेजी से खत्म करते हैं।

                2. दो सिद्ध तरीके:
                • Debt Avalanche: सबसे ज्यादा ब्याज वाले कर्ज को सबसे पहले चुकाएं (सबसे ज्यादा पैसा बचता है)।
                • Debt Snowball: सबसे छोटे कर्ज को पहले खत्म करके मानसिक जीत और गति हासिल करें।

                3. नो-न्यू-डेट संकल्प:
                जब तक पुराना महँगा कर्ज खत्म न हो जाए, कोई नई अनावश्यक EMI शुरू न करें।
            """.trimIndent(),
            actionTaskHindi = "आज का कार्य: अपने सभी बकाया कर्जों की सूची उनकी ब्याज दर के साथ बनाएं और पहले किसे खत्म करना है यह तय करें।"
        ),
        LessonEntity(
            courseId = COURSE_SAVE_MONEY,
            lessonNumber = 5,
            titleHindi = "ऑटोमैटिक सेविंग्स, गोल-बेस्ड फंड और टैक्स बचत",
            durationMinutes = 65,
            isFreePreview = false,
            summaryHindi = "सैलरी या कमाई आते ही ऑटो-सेविंग्स सेट करना और कानूनी तरीकों से टैक्स बचाना।",
            contentHindi = """
                1. Pay Yourself First ऑटोमेशन:
                महीने की शुरुआत में ही अलग सेविंग्स खाते या ऑटो-ट्रांसफर द्वारा बचत की राशि अलग कर दें ताकि खर्च होने से पहले ही पैसा सुरक्षित रहे।

                2. गोल-बेस्ड बकेट्स:
                • शॉर्ट-टर्म (1–2 वर्ष): ट्रैवल, गैजेट या त्यौहार फंड।
                • मिड-टर्म (3–5 वर्ष): घर, वाहन या बिजनेस फंड।
                • लॉन्ग-टर्म (10+ वर्ष): बच्चों की शिक्षा और रिटायरमेंट।

                3. टैक्स प्लानिंग अनुशासन:
                वित्तीय वर्ष के आखिरी महीने में जल्दबाजी करने के बजाय अप्रैल से ही सही टैक्स-सेविंग विकल्पों की योजना बनाएं।
            """.trimIndent(),
            actionTaskHindi = "आज का कार्य: अपने बैंक में एक अलग 'Savings Bucket' बनाएं और हर महीने की 1–5 तारीख के बीच ऑटो-ट्रांसफर तय करें।"
        ),
        LessonEntity(
            courseId = COURSE_SAVE_MONEY,
            lessonNumber = 6,
            titleHindi = "आर्थिक आज़ादी (Financial Freedom) का 10-वर्षीय रोडमैप",
            durationMinutes = 75,
            isFreePreview = false,
            summaryHindi = "बचत की आदत को स्थायी संपत्ति और निष्क्रिय आय के मजबूत आधार में बदलना।",
            contentHindi = """
                1. बचत दर (Savings Rate) बढ़ाना:
                जब भी आपकी आमदनी बढ़े, अपने खर्च उसी अनुपात में न बढ़ाएं — बढ़ी हुई आय का कम से कम 50% सीधे बचत व संपत्ति निर्माण में लगाएं।

                2. नेट वर्थ (Net Worth) ट्रैकिंग:
                हर 3 महीने में अपनी कुल संपत्ति (Assets) में से कुल देनदारियां (Liabilities) घटाकर अपनी प्रगति मापें।

                3. फाइनेंशियल फ्रीडम की परिभाषा:
                जब आपकी बचत और संपत्तियों से आने वाला रिटर्न आपके जीवनयापन के खर्च संभालने लगे, तब आप सच्ची आर्थिक आज़ादी प्राप्त करते हैं।
            """.trimIndent(),
            actionTaskHindi = "आज का कार्य: अपनी वर्तमान नेट वर्थ की गणना करें और अगले 12 महीनों के लिए एक स्पष्ट बचत लक्ष्य लिखें।"
        )
    )
}
