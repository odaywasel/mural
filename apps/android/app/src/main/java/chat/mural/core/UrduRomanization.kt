package chat.mural.core

/** Offline Roman Urdu transliteration modeled on MandarinPinyin: phrases first, common words, then phonetic fallback. */
object UrduRomanization {
    /** True when text contains Arabic/Perso-Arabic script letters used for Urdu. */
    fun containsArabicScript(text: String): Boolean = text.codePoints().anyMatch(::isArabicLetter)

    /** Produces a separate Roman Urdu reading aid without modifying source text or evidence. */
    fun reading(text: String): String? {
        if (text.isBlank() || !containsArabicScript(text)) return null
        var normalized = text
        for ((phrase, roman) in PHRASES) {
            if (normalized.contains(phrase)) {
                normalized = normalized.replace(phrase, roman)
            }
        }
        val out = StringBuilder()
        val token = StringBuilder()
        fun flushToken() {
            if (token.isEmpty()) return
            val raw = token.toString()
            token.clear()
            out.append(WORD_READINGS[raw] ?: transliterateWord(raw))
        }
        for (ch in normalized) {
            if (isArabicLetter(ch.code) || isArabicMark(ch.code)) {
                token.append(ch)
            } else {
                flushToken()
                out.append(PUNCTUATION[ch] ?: ch)
            }
        }
        flushToken()
        return out.toString().trim().takeIf { it.isNotEmpty() && !containsArabicScript(it) }
    }

    private fun isArabicLetter(cp: Int): Boolean =
        cp in 0x0620..0x064A || cp in 0x066E..0x06D3 || cp == 0x06D5 || cp in 0xFB50..0xFDFF || cp in 0xFE70..0xFEFC

    private fun isArabicMark(cp: Int): Boolean =
        cp in 0x064B..0x065F || cp == 0x0670 || cp == 0x0654 || cp == 0x0655

    private fun transliterateWord(word: String): String {
        val sb = StringBuilder()
        var i = 0
        while (i < word.length) {
            val c = word[i]
            val next = word.getOrNull(i + 1)
            val isStart = i == 0
            val isEnd = i == word.lastIndex || word.substring(i + 1).all { isArabicMark(it.code) }

            // Handle aspirated consonants formed with do-chashmi he (ھ)
            if (next == 'ھ' && ASPIRATED.containsKey(c)) {
                sb.append(ASPIRATED[c])
                i += 2
                continue
            }

            when (c) {
                'آ' -> sb.append("aa")
                'أ', 'إ', 'ا' -> sb.append("a")
                'ب' -> sb.append("b")
                'پ' -> sb.append("p")
                'ت', 'ٹ', 'ۃ' -> sb.append("t")
                'ث', 'س', 'ص' -> sb.append("s")
                'ج' -> sb.append("j")
                'چ' -> sb.append("ch")
                'ح', 'ہ', 'ھ', 'ۂ' -> sb.append("h")
                'خ' -> sb.append("kh")
                'د', 'ڈ' -> sb.append("d")
                'ذ', 'ز', 'ض', 'ظ' -> sb.append("z")
                'ر', 'ڑ' -> sb.append("r")
                'ژ' -> sb.append("zh")
                'ش' -> sb.append("sh")
                'ط' -> sb.append("t")
                'ع', 'ء' -> if (!isStart && !isEnd) sb.append("a")
                'غ' -> sb.append("gh")
                'ف' -> sb.append("f")
                'ق' -> sb.append("q")
                'ک', 'ك' -> sb.append("k")
                'گ' -> sb.append("g")
                'ل' -> sb.append("l")
                'م' -> sb.append("m")
                'ن', 'ں' -> sb.append("n")
                'و', 'ؤ' -> sb.append(if (isStart) "w" else "o")
                'ی', 'ي', 'ئ' -> sb.append(if (isStart) "y" else "i")
                'ے' -> sb.append("e")
                // Optional short vowel marks (harakaat)
                '\u064E' -> sb.append("a") // zabar / fatha
                '\u0650' -> sb.append("i") // zer / kasra
                '\u064F' -> sb.append("u") // pesh / damma
                '\u0651' -> if (sb.isNotEmpty()) sb.append(sb.last()) // tashdid / shadda
                '\u0652', '\u064B', '\u064C', '\u064D', '\u0670', '\u0654', '\u0655' -> {}
                else -> if (!isArabicMark(c.code)) sb.append(c)
            }
            i++
        }
        return sb.toString()
    }

    private val ASPIRATED = mapOf(
        'ب' to "bh", 'پ' to "ph", 'ت' to "th", 'ٹ' to "th", 'ج' to "jh",
        'چ' to "chh", 'د' to "dh", 'ڈ' to "dh", 'ر' to "rh", 'ڑ' to "rh",
        'ک' to "kh", 'گ' to "gh", 'ل' to "lh", 'م' to "mh", 'ن' to "nh",
    )

    private val PUNCTUATION = mapOf(
        '۔' to '.', '؟' to '?', '،' to ',', '؛' to ';', '٫' to '.', '٬' to ',',
        '۰' to '0', '۱' to '1', '۲' to '2', '۳' to '3', '۴' to '4',
        '۵' to '5', '۶' to '6', '۷' to '7', '۸' to '8', '۹' to '9',
    )

    /** Multi-word everyday expressions matched before single-word lookup (longest first). */
    private val PHRASES = listOf(
        "وعلیکم السلام" to "wa-alaikum-assalam",
        "السلام علیکم" to "assalam-o-alaikum",
        "کوئی بات نہیں" to "koi baat nahin",
        "کیا حال ہے" to "kya haal hai",
        "آپ کیسے ہیں" to "aap kaise hain",
        "آپ کیسی ہیں" to "aap kaisi hain",
        "میں ٹھیک ہوں" to "main theek hoon",
        "اللہ حافظ" to "allah hafiz",
        "خدا حافظ" to "khuda hafiz",
        "ان شاء اللہ" to "insha'allah",
        "ماشاءاللہ" to "masha'allah",
        "ما شاء اللہ" to "masha'allah",
        "ویک اینڈ" to "weekend",
        "چائے یا کافی" to "chai ya coffee",
        "کھانے کی میز" to "khane ki mez",
        "اگلا اسٹاپ" to "agla stop",
        "بازار چلیں" to "bazaar chalein",
    )

    /** High-frequency everyday spoken Urdu words so unvoweled script reads naturally. */
    private val WORD_READINGS = mapOf(
        // Pronouns & address
        "میں" to "main", "ہم" to "hum", "تم" to "tum", "آپ" to "aap", "تو" to "to",
        "وہ" to "woh", "یہ" to "yeh", "اس" to "is", "ان" to "un", "مجھے" to "mujhe",
        "ہمیں" to "humein", "تمہیں" to "tumhein", "آپکو" to "aapko", "اسے" to "ise",
        "انہیں" to "unhein", "میرا" to "mera", "میری" to "meri", "میرے" to "mere",
        "ہمارا" to "hamara", "ہماری" to "hamari", "ہمارے" to "hamare",
        "تمہارا" to "tumhara", "تمہاری" to "tumhari", "تمہارے" to "tumhare",
        "آپکا" to "aapka", "آپکی" to "aapki", "آپکے" to "aapke",
        "اپنا" to "apna", "اپنی" to "apni", "اپنے" to "apne",
        "خود" to "khud", "سب" to "sab", "کچھ" to "kuch", "کوئی" to "koi",
        "کسی" to "kisi", "یہاں" to "yahan", "وہاں" to "wahan", "ادھر" to "idhar",
        "جدھر" to "jidhar",
        // Auxiliaries & common verb forms
        "ہے" to "hai", "ہیں" to "hain", "ہوں" to "hoon", "ہو" to "ho",
        "تھا" to "tha", "تھی" to "thi", "تھے" to "the", "تھیں" to "theen",
        "ہوتا" to "hota", "ہوتی" to "hoti", "ہوتے" to "hote", "ہونا" to "hona",
        "ہوگا" to "hoga", "ہوگی" to "hogi", "ہونگے" to "honge", "ہوئے" to "huye",
        "ہوا" to "hua", "ہوئی" to "hui", "گیا" to "gaya", "گئی" to "gayi", "گئے" to "gaye",
        "جانا" to "jana", "جاتا" to "jata", "جاتی" to "jati", "جاتے" to "jate",
        "جاؤ" to "jao", "جائیں" to "jayein", "چلیں" to "chalein", "چلو" to "chalo",
        "آنا" to "aana", "آتا" to "aata", "آتی" to "aati", "آتے" to "aate",
        "آیا" to "aaya", "آئی" to "aayi", "آئے" to "aaye", "آؤ" to "aao",
        "کرنا" to "karna", "کرتا" to "karta", "کرتی" to "karti", "کرتے" to "karte",
        "کیا" to "kya", "کر" to "kar", "کرو" to "karo", "کریں" to "karein",
        "دینا" to "dena", "دیا" to "diya", "دی" to "di", "دے" to "de",
        "لینا" to "lena", "لیا" to "liya", "لی" to "li", "لے" to "le",
        "کہنا" to "kehna", "کہا" to "kaha", "بولنا" to "bolna", "بولا" to "bola",
        "سننا" to "sunna", "سنا" to "suna", "دیکھنا" to "dekhna", "دیکھا" to "dekha",
        "کھانا" to "khana", "کھایا" to "khaya", "پینا" to "peena", "پیا" to "piya",
        "رہنا" to "rehna", "رہا" to "raha", "رہی" to "rahi", "رہے" to "rahe",
        "چاہنا" to "chahna", "چاہیے" to "chahiye", "چاہیں" to "chahein",
        "سکتا" to "sakta", "سکتی" to "sakti", "سکتے" to "sakte", "سکا" to "saka",
        "لگنا" to "lagna", "لگتا" to "lagta", "لگتی" to "lagti", "لگتے" to "lagte",
        "ملنا" to "milna", "ملا" to "mila", "ملی" to "mili", "پڑھنا" to "parhna",
        "لکھنا" to "likhna", "سمجھ" to "samajh", "سمجھنا" to "samajhna",
        "بتانا" to "batana", "بتائیں" to "batayein", "بتاؤ" to "batao",
        "پوچھنا" to "poochna", "پوچھیں" to "poochein", "سوچنا" to "sochna",
        "بنانا" to "banana", "پسند" to "pasand", "شروع" to "shuru",
        // Questions & connectors
        "کیسے" to "kaise", "کیسا" to "kaisa", "کیسی" to "kaisi",
        "کب" to "kab", "کہاں" to "kahan", "کیوں" to "kyun", "کون" to "kaun",
        "کتنا" to "kitna", "کتنی" to "kitni", "کتنے" to "kitne",
        "اور" to "aur", "یا" to "ya", "لیکن" to "lekin", "مگر" to "magar",
        "پر" to "par", "پھر" to "phir", "کیونکہ" to "kyunke", "اگر" to "agar",
        "اسلیے" to "isliye", "چونکہ" to "chunke", "جب" to "jab", "تب" to "tab",
        "اب" to "ab", "ابھی" to "abhi", "بھی" to "bhi", "صرف" to "sirf",
        "ویسے" to "waise", "بلکل" to "bilkul", "بالکل" to "bilkul",
        "شائد" to "shayad", "شاید" to "shayad", "ضرور" to "zaroor",
        "بس" to "bas", "پہلے" to "pehle", "بعد" to "baad", "ساتھ" to "saath",
        "کے" to "ke", "کی" to "ki", "کا" to "ka", "کو" to "ko", "سے" to "se",
        "نے" to "ne", "تک" to "tak", "لیے" to "liye", "بغیر" to "baghair",
        "بارے" to "baare", "اندر" to "andar", "باہر" to "bahar", "اوپر" to "oopar",
        "نیچے" to "neeche", "پاس" to "paas", "دور" to "door",
        // Affirmations, politeness, greetings
        "جی" to "ji", "ہاں" to "haan", "نہیں" to "nahin", "نہ" to "na", "مت" to "mat",
        "ٹھیک" to "theek", "اچھا" to "achha", "اچھی" to "achhi", "اچھے" to "achhe",
        "برا" to "bura", "بری" to "buri", "بڑے" to "bade", "بڑا" to "bada", "بڑی" to "badi",
        "چھوٹا" to "chhota", "چھوٹی" to "chhoti", "شکریہ" to "shukriya",
        "مہربانی" to "meherbani", "معاف" to "maaf", "سلام" to "salam",
        "خوش" to "khush", "بہت" to "bahut", "تھوڑا" to "thora", "تھوڑی" to "thori",
        "زیادہ" to "zyada", "کم" to "kam", "صحیح" to "sahi", "غلط" to "ghalat",
        "آسان" to "aasan", "مشکل" to "mushkil", "نیا" to "naya", "نئی" to "nayi",
        "پرانا" to "purana", "گرمی" to "garmi", "گرم" to "garam", "ٹھنڈا" to "thanda",
        "ٹھنڈی" to "thandi", "سردی" to "sardi", "موسم" to "mausam",
        // Everyday nouns
        "اردو" to "urdu", "انگریزی" to "angrezi", "زبان" to "zabaan",
        "نام" to "naam", "گھر" to "ghar", "کمرہ" to "kamra", "شہر" to "shehar",
        "ملک" to "mulk", "دوست" to "dost", "لوگ" to "log", "آدمی" to "aadmi",
        "عورت" to "aurat", "بچہ" to "bacha", "بچے" to "bache", "خاندان" to "khandan",
        "والد" to "walid", "امی" to "ammi", "ابو" to "abbu",
        "بھائی" to "bhai", "بہن" to "behen", "کام" to "kaam", "آفس" to "office",
        "وقت" to "waqt", "دن" to "din", "رات" to "raat", "صبح" to "subah",
        "شام" to "shaam", "آج" to "aaj", "کل" to "kal", "پرسوں" to "parson",
        "ہفتہ" to "hafta", "مہینہ" to "mahina", "سال" to "saal",
        "چائے" to "chai", "کافی" to "coffee", "پانی" to "paani", "دودھ" to "doodh",
        "روٹی" to "roti", "چاول" to "chawal", "پھل" to "phal", "سبزی" to "sabzi",
        "ناشتہ" to "nashta", "بازار" to "bazaar", "دکان" to "dukaan", "پیسے" to "paise",
        "قیمت" to "qeemat", "راستہ" to "rasta", "سفر" to "safar", "گاڑی" to "gaari",
        "ٹرین" to "train", "بس" to "bus", "فون" to "phone", "کتاب" to "kitab",
        "فلم" to "film", "گانا" to "gana", "بات" to "baat", "سوال" to "sawal",
        "جواب" to "jawab", "غلطی" to "ghalti", "مطلب" to "matlab", "لفظ" to "lafz",
        "جملہ" to "jumla", "موضوع" to "mauzoo", "مثال" to "misaal", "مدد" to "madad",
        "چیز" to "cheez", "جگہ" to "jagah", "طرح" to "tarah", "حال" to "haal",
        "بارش" to "baarish", "دھوپ" to "dhoop", "ہوا" to "hawa", "پہاڑ" to "pahaar",
        "سمندر" to "samandar", "پاکستان" to "pakistan", "بھارت" to "bharat",
        // Common numbers
        "ایک" to "ek", "دو" to "do", "تین" to "teen", "چار" to "chaar", "پانچ" to "paanch",
        "چھ" to "chhe", "سات" to "saat", "آٹھ" to "aath", "نو" to "nau", "دس" to "das",
        // Extra tutor prompt words
        "پلا" to "pila", "پلان" to "plan", "چیک" to "check", "عام" to "aam",
        "دعوت" to "daawat", "مختصر" to "mukhtasar", "کوشش" to "koshish",
        "فطری" to "fitri", "گفتگو" to "guftagu", "اصلاح" to "islaah", "آخری" to "aakhiri",
        "پہلی" to "pehli", "دوسری" to "doosri", "باری" to "baari", "میز" to "mez",
        "ہلکا" to "halka", "ہلکی" to "halki", "میٹھا" to "meetha", "نمکین" to "namkeen",
        "تیار" to "tayyar", "مصروف" to "masroof", "تھکا" to "thaka", "تھکی" to "thaki",
    )
}
