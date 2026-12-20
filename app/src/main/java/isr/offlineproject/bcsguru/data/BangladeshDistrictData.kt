package isr.offlineproject.bcsguru.data

/**
 * Comprehensive district-wise data for all 64 districts of Bangladesh.
 * Organized by division with metadata for population, geography, education,
 * economy, culture, agriculture, tourism, infrastructure, and more.
 */
object BangladeshDistrictData {

    /** Returns metadata for a given district ID, or empty list if not found. */
    fun getMetadata(districtId: String): List<RegionMetadata> {
        return allDistrictData[districtId] ?: emptyList()
    }


    /** Returns the Bengali name for a given district ID. */
    fun getBengaliName(districtId: String): String {
        return districtNameBengali[districtId] ?: districtId.replaceFirstChar { it.uppercase() }
    }

    private val districtNameBengali = mapOf(
        "bagerhat" to "বাগেরহাট",
        "bandarban" to "বান্দরবান",
        "barguna" to "বরগুনা",
        "barisal" to "বরিশাল",
        "bhola" to "ভোলা",
        "bogra" to "বগুড়া",
        "brahmanbaria" to "ব্রাহ্মণবাড়িয়া",
        "chandpur" to "চাঁদপুর",
        "chapai nawabganj" to "চাঁপাই নওয়াবগঞ্জ",
        "chittagong" to "চট্টগ্রাম",
        "chuadanga" to "চুয়াডাঙ্গা",
        "comilla" to "কুমিল্লা",
        "cox's bazar" to "কক্সবাজার",
        "dhaka" to "ঢাকা",
        "dinajpur" to "দিনাজপুর",
        "faridpur" to "ফরিদপুর",
        "feni" to "ফেনী",
        "gaibandha" to "গাইবান্ধা",
        "gazipur" to "গাজীপুর",
        "gopalganj" to "গোপালগঞ্জ",
        "habiganj" to "হবিগঞ্জ",
        "jamalpur" to "জামালপুর",
        "jessore" to "যশোর",
        "jhalokati" to "ঝালকাঠি",
        "jhenaidah" to "ঝিনাইদহ",
        "joypurhat" to "জয়পুরহাট",
        "khagrachari" to "খাগড়াছড়ি",
        "khulna" to "খুলনা",
        "kishoreganj" to "কিশোরগঞ্জ",
        "kurigram" to "কুড়িগ্রাম",
        "kushtia" to "কুষ্টিয়া",
        "lakshmipur" to "লক্ষ্মীপুর",
        "lalmonirhat" to "লালমনিরহাট",
        "madaripur" to "মাদারীপুর",
        "magura" to "মাগুরা",
        "manikganj" to "মানিকগঞ্জ",
        "meherpur" to "মেহেরপুর",
        "moulvibazar" to "মৌলভীবাজার",
        "munshiganj" to "মুন্সীগঞ্জ",
        "mymensingh" to "ময়মনসিংহ",
        "naogaon" to "নওগাঁ",
        "narail" to "নড়াইল",
        "narayanganj" to "নারায়ণগঞ্জ",
        "narsingdi" to "নরসিংদী",
        "natore" to "নাটোর",
        "netrokona" to "নেত্রকোনা",
        "nilphamari" to "নীলফামারী",
        "noakhali" to "নোয়াখালী",
        "pabna" to "পাবনা",
        "panchagarh" to "পঞ্চগড়",
        "patuakhali" to "পটুয়াখালী",
        "pirojpur" to "পিরোজপুর",
        "rajbari" to "রাজবাড়ী",
        "rajshahi" to "রাজশাহী",
        "rangamati" to "রাঙ্গামাটি",
        "rangpur" to "রংপুর",
        "satkhira" to "সাতক্ষীরা",
        "shariatpur" to "শরীয়তপুর",
        "sherpur" to "শেরপুর",
        "sirajganj" to "সিরাজগঞ্জ",
        "sunamganj" to "সুনামগঞ্জ",
        "sylhet" to "সিলেট",
        "tangail" to "টাঙ্গাইল",
        "thakurgaon" to "ঠাকুরগাঁও"
    )

    /** Returns a description for a given district ID. */
    fun getDescription(districtId: String): String {
        return descriptions[districtId] ?: ""
    }

    /** Returns a color for a given district ID. */
    fun getColor(districtId: String): String? {
        return divisionColors[getDivision(districtId)]
    }

    /** Returns the division name for a given district ID. */
    fun getDivision(districtId: String): String {
        return districtDivisions[districtId] ?: "Default"
    }

    private val descriptions = mapOf(
        "bagerhat" to "খুলনা বিভাগের একটি ঐতিহাসিক জেলা। বিশ্ব ঐতিহ্য ষাট গম্বুজ মসজিদ এখানে অবস্থিত। সুন্দরবনের কিছু অংশ এই জেলায় রয়েছে।",
        "bandarban" to "পার্বত্য চট্টগ্রামের একটি জেলা, যা প্রাকৃতিক সৌন্দর্যে ভরপুর। চিম্বুক পাহাড়, বগালেক ও নীলগিরি এখানকার প্রধান পর্যটন কেন্দ্র।",
        "barguna" to "বরিশাল বিভাগের একটি উপকূলীয় জেলা। মৎস্য সম্পদ ও কৃষি প্রধান অর্থনৈতিক কর্মকাণ্ড।",
        "barisal" to "বরিশাল বিভাগের সদর দপ্তর। নদীমাতৃক এই জেলা ধান, পাট ও মৎস্য উৎপাদনের জন্য বিখ্যাত। 'নদী ও খালের শহর' নামে পরিচিত।",
        "bhola" to "বাংলাদেশের সর্ববৃহৎ দ্বীপ জেলা। মেঘনা নদীর মোহনায় অবস্থিত। প্রাকৃতিক গ্যাস ও মৎস্য সম্পদে সমৃদ্ধ।",
        "bogra" to "রাজশাহী বিভাগের একটি প্রাচীন জেলা। মহাস্থানগড় এখানকার প্রধান প্রত্নতাত্ত্বিক নিদর্শন। কৃষি ও শিল্প উভয় দিক থেকেই গুরুত্বপূর্ণ।",
        "brahmanbaria" to "চট্টগ্রাম বিভাগের একটি জেলা। শিক্ষা ও সংস্কৃতির জন্য বিখ্যাত। তিতাস গ্যাস এখান থেকে উত্তোলিত হয়।",
        "chandpur" to "চট্টগ্রাম বিভাগের একটি জেলা। পদ্মা-মেঘনার সঙ্গমস্থলে অবস্থিত। মৎস্য উৎপাদনে দেশের শীর্ষ জেলাগুলির একটি।",
        "chapai nawabganj" to "রাজশাহী বিভাগের একটি জেলা। আমের জন্য বিখ্যাত, বিশেষ করে 'হিমসাগর' ও 'ল্যাংড়া' আম। শিল্প ও কৃষি উভয়ই সমৃদ্ধ।",
        "chittagong" to "বাংলাদেশের দ্বিতীয় বৃহত্তম শহর ও প্রধান বন্দর। অর্থনীতি, বাণিজ্য ও শিল্পের গুরুত্বপূর্ণ কেন্দ্র। পাহাড়ি এলাকা ও সমুদ্র সৈকতের জন্য বিখ্যাত।",
        "chuadanga" to "খুলনা বিভাগের একটি জেলা। কৃষি প্রধান এলাকা, পাট ও ধান উৎপাদনের জন্য পরিচিত।",
        "comilla" to "চট্টগ্রাম বিভাগের একটি প্রাচীন জেলা। শিক্ষা ও সংস্কৃতির জন্য বিখ্যাত। কুমিল্লা ভিক্টোরিয়া কলেজ ও ময়নামতি এই জেলার ঐতিহ্য।",
        "cox's bazar" to "বাংলাদেশের সর্ববৃহৎ সমুদ্র সৈকতের জন্য বিখ্যাত। বিশ্বের দীর্ঘতম প্রাকৃতিক সমুদ্র সৈকত এখানে অবস্থিত। পর্যটন শিল্পের প্রধান কেন্দ্র।",
        "dhaka" to "বাংলাদেশের রাজধানী ও বৃহত্তম শহর। দেশের রাজনৈতিক, অর্থনৈতিক ও সাংস্কৃতিক কেন্দ্র। তথ্যপ্রযুক্তি, তৈরি পোশাক শিল্প ও বাণিজ্যের প্রধান কেন্দ্র।",
        "dinajpur" to "রংপুর বিভাগের একটি জেলা। কৃষি সমৃদ্ধ এলাকা, ধান ও চা উৎপাদনের জন্য বিখ্যাত। নকশি কাঁথার জন্যও পরিচিত।",
        "faridpur" to "ঢাকা বিভাগের একটি জেলা। পদ্মা নদীর তীরে অবস্থিত। কৃষি প্রধান এলাকা, পাট ও ধানের জন্য বিখ্যাত।",
        "feni" to "চট্টগ্রাম বিভাগের একটি জেলা। শিক্ষিত জনগোষ্ঠীর জন্য বিখ্যাত। গ্যাস সম্পদ ও বাণিজ্যের জন্য গুরুত্বপূর্ণ।",
        "gaibandha" to "রংপুর বিভাগের একটি জেলা। ব্রহ্মপুত্র নদের তীরে অবস্থিত। কৃষি ও নদীর মৎস্য সম্পদের জন্য পরিচিত।",
        "gazipur" to "ঢাকা বিভাগের একটি জেলা। শহরতলী শিল্পাঞ্চল হিসেবে পরিচিত। পোশাক শিল্প, সিরামিক ও ফার্মাসিউটিক্যাল শিল্পের গুরুত্বপূর্ণ কেন্দ্র।",
        "gopalganj" to "ঢাকা বিভাগের একটি জেলা। বঙ্গবন্ধু শেখ মুজিবুর রহমানের জন্মস্থান। কৃষি ও মৎস্য উৎপাদনের জন্য বিখ্যাত।",
        "habiganj" to "সিলেট বিভাগের একটি জেলা। চা বাগান ও প্রাকৃতিক গ্যাসের জন্য বিখ্যাত। সুরমা ও কুশিয়ারা নদী এই জেলার প্রধান নদী।",
        "jamalpur" to "ময়মনসিংহ বিভাগের একটি জেলা। ব্রহ্মপুত্র নদের তীরে অবস্থিত। কৃষি ও মৎস্য সম্পদে সমৃদ্ধ।",
        "jessore" to "খুলনা বিভাগের একটি জেলা। খেজুর গুড় ও পাটের জন্য বিখ্যাত। বাণিজ্যিক ও কৃষি উভয় দিক থেকেই গুরুত্বপূর্ণ।",
        "jhalokati" to "বরিশাল বিভাগের একটি ছোট জেলা। নদীবেষ্টিত এই জেলা মৎস্য ও ধান উৎপাদনের জন্য পরিচিত।",
        "jhenaidah" to "খুলনা বিভাগের একটি জেলা। কৃষি প্রধান এলাকা। পাট ও ধান উৎপাদনের জন্য বিখ্যাত।",
        "joypurhat" to "রাজশাহী বিভাগের একটি জেলা। কৃষি ও শিল্পের জন্য পরিচিত। চিনি কল ও কৃষি প্রক্রিয়াজাতকরণ শিল্প উল্লেখযোগ্য।",
        "khagrachari" to "পার্বত্য চট্টগ্রামের একটি জেলা। পাহাড়ি এলাকা ও উপজাতীয় সংস্কৃতির জন্য বিখ্যাত। পর্যটনের সম্ভাবনাময় স্থান।",
        "khulna" to "খুলনা বিভাগের সদর দপ্তর। দেশের তৃতীয় বৃহত্তম শহর। সুন্দরবনের প্রবেশদ্বার। চিংড়ি চাষ ও শিল্পের জন্য বিখ্যাত।",
        "kishoreganj" to "ঢাকা বিভাগের একটি জেলা। হাওর অঞ্চলের জন্য বিখ্যাত। মাছ ও ধান উৎপাদনে গুরুত্বপূর্ণ ভূমিকা রাখে।",
        "kurigram" to "রংপুর বিভাগের একটি জেলা। ব্রহ্মপুত্র নদের তীরবর্তী এলাকা। কৃষি ও নদীর মৎস্য সম্পদ প্রধান অর্থনৈতিক উৎস।",
        "kushtia" to "খুলনা বিভাগের একটি জেলা। লালন শাহের স্মৃতিবিজড়িত স্থান। সাংস্কৃতিক ঐতিহ্য ও কৃষির জন্য বিখ্যাত।",
        "lakshmipur" to "চট্টগ্রাম বিভাগের একটি জেলা। কৃষি ও মৎস্য উৎপাদনের জন্য পরিচিত। মেঘনা নদীর তীরে অবস্থিত।",
        "lalmonirhat" to "রংপুর বিভাগের একটি জেলা। নদীবেষ্টিত এলাকা। কৃষি প্রধান অর্থনীতি, বিশেষ করে তামাক ও ধান উৎপাদনের জন্য পরিচিত।",
        "madaripur" to "ঢাকা বিভাগের একটি জেলা। পদ্মা নদীর তীরবর্তী। কৃষি প্রধান এলাকা, পাট ও ধানের জন্য বিখ্যাত।",
        "magura" to "খুলনা বিভাগের একটি জেলা। কৃষি ও সংস্কৃতির জন্য পরিচিত। পাট ও ধান উৎপাদনে গুরুত্বপূর্ণ।",
        "manikganj" to "ঢাকা বিভাগের একটি জেলা। পদ্মা নদীর তীরে অবস্থিত। কৃষি ও মৃৎশিল্পের জন্য বিখ্যাত।",
        "meherpur" to "খুলনা বিভাগের একটি জেলা। বাংলাদেশের সবচেয়ে ছোট জেলাগুলির একটি। কৃষি প্রধান এলাকা।",
        "moulvibazar" to "সিলেট বিভাগের একটি জেলা। চা বাগানের জন্য বিখ্যাত। হাকালুকি হাওর ও মাধবকুন্ড জলপ্রপাত এখানকার পর্যটন আকর্ষণ।",
        "munshiganj" to "ঢাকা বিভাগের একটি জেলা। পদ্মা ও মেঘনা নদীর সঙ্গমস্থল। ঐতিহাসিক ও শিক্ষা কেন্দ্র হিসেবে পরিচিত।",
        "mymensingh" to "ময়মনসিংহ বিভাগের সদর দপ্তর। কৃষি ও শিক্ষার জন্য বিখ্যাত। ব্রহ্মপুত্র নদের তীরবর্তী শহর।",
        "naogaon" to "রাজশাহী বিভাগের একটি জেলা। কৃষি প্রধান এলাকা, ধান ও পাটের জন্য বিখ্যাত। প্রত্নতাত্ত্বিক নিদর্শনের জন্যও পরিচিত।",
        "narail" to "খুলনা বিভাগের একটি জেলা। কৃষি ও সংস্কৃতির জন্য পরিচিত। খাল-বিলের দেশ নামে পরিচিত।",
        "narayanganj" to "ঢাকা বিভাগের একটি জেলা। শিল্প ও বাণিজ্যের গুরুত্বপূর্ণ কেন্দ্র। পোশাক শিল্প ও জাহাজ নির্মাণের জন্য বিখ্যাত।",
        "narsingdi" to "ঢাকা বিভাগের একটি জেলা। শিল্প ও কৃষি উভয় দিক থেকেই গুরুত্বপূর্ণ। টেক্সটাইল ও পোশাক শিল্পের জন্য বিখ্যাত।",
        "natore" to "রাজশাহী বিভাগের একটি জেলা। কৃষি ও ঐতিহাসিক নিদর্শনের জন্য বিখ্যাত। উত্তরা গণভবন এখানে অবস্থিত।",
        "netrokona" to "ময়মনসিংহ বিভাগের একটি জেলা। হাওর অঞ্চলের জন্য বিখ্যাত। মাছ, ধান ও পর্যটনের সম্ভাবনাময় এলাকা।",
        "nilphamari" to "রংপুর বিভাগের একটি জেলা। কৃষি প্রধান অর্থনীতি। তামাক ও ধান উৎপাদনের জন্য পরিচিত।",
        "noakhali" to "চট্টগ্রাম বিভাগের একটি জেলা। নদীভাঙ্গন ও ভূমি পুনরুদ্ধারের জন্য বিখ্যাত। কৃষি ও মৎস্য সম্পদের গুরুত্বপূর্ণ উৎস।",
        "pabna" to "রাজশাহী বিভাগের একটি জেলা। কৃষি ও শিল্পের জন্য পরিচিত। পাবনা মানসিক হাসপাতাল দেশের প্রাচীনতম।",
        "panchagarh" to "রংপুর বিভাগের একটি জেলা। বাংলাদেশের সর্বউত্তরে অবস্থিত। চা বাগান ও কৃষির জন্য বিখ্যাত। শীতকালে তাপমাত্রা সর্বনিম্ন হয়।",
        "patuakhali" to "বরিশাল বিভাগের একটি উপকূলীয় জেলা। মৎস্য সম্পদ ও কৃষি প্রধান অর্থনীতি। পায়রা বন্দর এখানে অবস্থিত।",
        "pirojpur" to "বরিশাল বিভাগের একটি জেলা। নদীবেষ্টিত কৃষি প্রধান এলাকা। মৎস্য ও ধান উৎপাদনের জন্য পরিচিত।",
        "rajbari" to "ঢাকা বিভাগের একটি জেলা। পদ্মা নদীর তীরে অবস্থিত। কৃষি ও মৎস্য উৎপাদনের জন্য বিখ্যাত।",
        "rajshahi" to "রাজশাহী বিভাগের সদর দপ্তর। দেশের চতুর্থ বৃহত্তম শহর। আম, রেশম ও শিক্ষার জন্য বিখ্যাত। পদ্মা নদীর তীরবর্তী শহর।",
        "rangamati" to "পার্বত্য চট্টগ্রামের একটি জেলা। কাপ্তাই হ্রদ ও পাহাড়ি এলাকার জন্য বিখ্যাত। উপজাতীয় সংস্কৃতি ও পর্যটনের প্রধান কেন্দ্র।",
        "rangpur" to "রংপুর বিভাগের সদর দপ্তর। কৃষি ও শিক্ষার জন্য বিখ্যাত। তামাক ও ধান উৎপাদনে গুরুত্বপূর্ণ ভূমিকা রাখে।",
        "satkhira" to "খুলনা বিভাগের একটি জেলা। সুন্দরবনের কিছু অংশ এখানে অবস্থিত। চিংড়ি চাষ ও কৃষির জন্য বিখ্যাত। উপকূলীয় এলাকা।",
        "shariatpur" to "ঢাকা বিভাগের একটি জেলা। পদ্মা-মেঘনার সঙ্গমে অবস্থিত। কৃষি ও মৎস্য সম্পদে সমৃদ্ধ।",
        "sherpur" to "ময়মনসিংহ বিভাগের একটি জেলা। গারো পাহাড়ের কাছে অবস্থিত। কৃষি ও বনজ সম্পদের জন্য পরিচিত।",
        "sirajganj" to "রাজশাহী বিভাগের একটি জেলা। যমুনা নদীর তীরে অবস্থিত। কৃষি ও বস্ত্র শিল্পের জন্য বিখ্যাত। যমুনা সেতু এখানে অবস্থিত।",
        "sunamganj" to "সিলেট বিভাগের একটি জেলা। হাওর অঞ্চলের জন্য বিখ্যাত। টাঙ্গুয়ার হাওর ও মৎস্য সম্পদের গুরুত্বপূর্ণ উৎস।",
        "sylhet" to "সিলেট বিভাগের সদর দপ্তর। চা বাগান, প্রাকৃতিক গ্যাস ও পর্যটনের জন্য বিখ্যাত। দেশের দ্বিতীয় বৃহত্তম প্রাকৃতিক গ্যাসের মজুদ এখানে।",
        "tangail" to "ঢাকা বিভাগের একটি জেলা। তাঁত শিল্প ও কৃষির জন্য বিখ্যাত। টাঙ্গাইল শাড়ি দেশজুড়ে জনপ্রিয়। যমুনা নদীর তীরবর্তী।",
        "thakurgaon" to "রংপুর বিভাগের একটি জেলা। কৃষি প্রধান অর্থনীতি। ধান, পাট ও আখ উৎপাদনের জন্য পরিচিত।"
    )

    private val districtDivisions = mapOf(
        "bagerhat" to "খুলনা", "bandarban" to "চট্টগ্রাম", "barguna" to "বরিশাল", "barisal" to "বরিশাল",
        "bhola" to "বরিশাল", "bogra" to "রাজশাহী", "brahmanbaria" to "চট্টগ্রাম", "chandpur" to "চট্টগ্রাম",
        "chapai nawabganj" to "রাজশাহী", "chittagong" to "চট্টগ্রাম", "chuadanga" to "খুলনা", "comilla" to "চট্টগ্রাম",
        "cox's bazar" to "চট্টগ্রাম", "dhaka" to "ঢাকা", "dinajpur" to "রংপুর", "faridpur" to "ঢাকা",
        "feni" to "চট্টগ্রাম", "gaibandha" to "রংপুর", "gazipur" to "ঢাকা", "gopalganj" to "ঢাকা",
        "habiganj" to "সিলেট", "jamalpur" to "ময়মনসিংহ", "jessore" to "খুলনা", "jhalokati" to "বরিশাল",
        "jhenaidah" to "খুলনা", "joypurhat" to "রাজশাহী", "khagrachari" to "চট্টগ্রাম", "khulna" to "খুলনা",
        "kishoreganj" to "ঢাকা", "kurigram" to "রংপুর", "kushtia" to "খুলনা", "lakshmipur" to "চট্টগ্রাম",
        "lalmonirhat" to "রংপুর", "madaripur" to "ঢাকা", "magura" to "খুলনা", "manikganj" to "ঢাকা",
        "meherpur" to "খুলনা", "moulvibazar" to "সিলেট", "munshiganj" to "ঢাকা", "mymensingh" to "ময়মনসিংহ",
        "naogaon" to "রাজশাহী", "narail" to "খুলনা", "narayanganj" to "ঢাকা", "narsingdi" to "ঢাকা",
        "natore" to "রাজশাহী", "netrokona" to "ময়মনসিংহ", "nilphamari" to "রংপুর", "noakhali" to "চট্টগ্রাম",
        "pabna" to "রাজশাহী", "panchagarh" to "রংপুর", "patuakhali" to "বরিশাল", "pirojpur" to "বরিশাল",
        "rajbari" to "ঢাকা", "rajshahi" to "রাজশাহী", "rangamati" to "চট্টগ্রাম", "rangpur" to "রংপুর",
        "satkhira" to "খুলনা", "shariatpur" to "ঢাকা", "sherpur" to "ময়মনসিংহ", "sirajganj" to "রাজশাহী",
        "sunamganj" to "সিলেট", "sylhet" to "সিলেট", "tangail" to "ঢাকা", "thakurgaon" to "রংপুর"
    )

    private val divisionColors = mapOf(
        "ঢাকা" to "#2563EB",
        "চট্টগ্রাম" to "#059669",
        "রাজশাহী" to "#DC2626",
        "খুলনা" to "#D97706",
        "বরিশাল" to "#7C3AED",
        "সিলেট" to "#0891B2",
        "রংপুর" to "#DB2777",
        "ময়মনসিংহ" to "#65A30D"
    )

    // Complete district-wise metadata
    private val allDistrictData: Map<String, List<RegionMetadata>> = run {
        val data = mutableMapOf<String, MutableList<RegionMetadata>>()

        // ===================== BARISAL DIVISION =====================
        
        // BARGUNA
        data.getOrPut("barguna") { mutableListOf() }.apply {
            add(RegionMetadata.PopulationInfo("জনসংখ্যা", 0.49f, 26, 15))
            add(RegionMetadata.Geography("ভূগোল", listOf("পায়রা", "বিশখালী", "আন্ধারমানিক"), 0.08f))
            add(RegionMetadata.EducationStats("শিক্ষা প্রতিষ্ঠান", 4, 38, 312))
            add(RegionMetadata.AgriData("কৃষি", listOf("ধান", "পাট", "গম", "আলু"), "গরু, ছাগল, মহিষ", "নলকূপ, খাল"))
            add(RegionMetadata.Culture("সংস্কৃতি", listOf("নৌকাবাইচ", "সারি গান", "ভাটিয়ালি"), listOf("ইলিশ ভাজা", "চিংড়ি মালাই", "পান্তা ভাত")))
            add(RegionMetadata.DangerZone("দুর্যোগ ঝুঁকি", "উচ্চ", "মাঝারি", "নিম্ন"))
            add(RegionMetadata.Infrastructure("অবকাঠামো", false, "মাঝারি", false))
            add(RegionMetadata.Weather("জলবায়ু", 32, 18, "3200mm"))
            add(RegionMetadata.Tourism("পর্যটন", listOf(
                SpotItem("পায়রা বন্দর", "শিল্প"),
                SpotItem("বঙ্গোপসাগর সৈকত", "প্রাকৃতিক")
            )))
            add(RegionMetadata.Economy("অর্থনীতি", listOf(
                EconomicSector("মৎস্য", "৪০%"),
                EconomicSector("কৃষি", "৩৫%"),
                EconomicSector("পরিষেবা", "২৫%")
            )))
            add(RegionMetadata.Quantity("আয়তন", 1831.0, "বর্গ কিমি"))
        }

        // BARISAL
        data.getOrPut("barisal") { mutableListOf() }.apply {
            add(RegionMetadata.PopulationInfo("জনসংখ্যা", 0.50f, 27, 28))
            add(RegionMetadata.Geography("ভূগোল", listOf("কীর্তনখোলা", "আড়িয়াল খাঁ", "তেতুলিয়া"), 0.06f))
            add(RegionMetadata.EducationStats("শিক্ষা প্রতিষ্ঠান", 8, 72, 589))
            add(RegionMetadata.AgriData("কৃষি", listOf("ধান", "পাট", "গম", "ডাল"), "গরু, ছাগল, হাঁস", "নলকূপ, খাল"))
            add(RegionMetadata.Culture("সংস্কৃতি", listOf("নৌকাবাইচ", "ভাটিয়ালি গান", "সারি গান", "ঢাক"), listOf("ইলিশ পোলাও", "চিংড়ি মালাই", "মোরগ পোলাও")))
            add(RegionMetadata.DangerZone("দুর্যোগ ঝুঁকি", "উচ্চ", "মাঝারি", "নিম্ন"))
            add(RegionMetadata.Infrastructure("অবকাঠামো", false, "ভাল", false))
            add(RegionMetadata.Weather("জলবায়ু", 33, 17, "3100mm"))
            add(RegionMetadata.Tourism("পর্যটন", listOf(
                SpotItem("কীর্তনখোলা নদীর তীর", "প্রাকৃতিক"),
                SpotItem("বেলস পার্ক", "বিনোদন"),
                SpotItem("আমতলা স্মৃতিসৌধ", "ঐতিহাসিক")
            )))
            add(RegionMetadata.Quantity("আয়তন", 2785.0, "বর্গ কিমি"))
        }

        // BHOLA
        data.getOrPut("bhola") { mutableListOf() }.apply {
            add(RegionMetadata.PopulationInfo("জনসংখ্যা", 0.48f, 25, 12))
            add(RegionMetadata.Geography("ভূগোল", listOf("মেঘনা", "তেতুলিয়া"), 0.04f))
            add(RegionMetadata.EducationStats("শিক্ষা প্রতিষ্ঠান", 3, 42, 428))
            add(RegionMetadata.AgriData("কৃষি", listOf("ধান", "নারিকেল", "সুপারি"), "গরু, ছাগল, মহিষ", "বৃষ্টিনির্ভর"))
            add(RegionMetadata.NatureResources("প্রাকৃতিক সম্পদ", listOf("প্রাকৃতিক গ্যাস", "খনিজ বালি"), listOf("গ্যাস তাপবিদ্যুৎ")))
            add(RegionMetadata.Infrastructure("অবকাঠামো", false, "মাঝারি", false))
            add(RegionMetadata.Weather("জলবায়ু", 32, 18, "3300mm"))
            add(RegionMetadata.Quantity("আয়তন", 3444.0, "বর্গ কিমি"))
        }

        // JHALOKATI
        data.getOrPut("jhalokati") { mutableListOf() }.apply {
            add(RegionMetadata.PopulationInfo("জনসংখ্যা", 0.48f, 28, 18))
            add(RegionMetadata.Geography("ভূগোল", listOf("বিশখালী", "সুগন্ধা", "তেতুলিয়া"), 0.10f))
            add(RegionMetadata.EducationStats("শিক্ষা প্রতিষ্ঠান", 2, 22, 184))
            add(RegionMetadata.AgriData("কৃষি", listOf("ধান", "পাট", "আলু"), "গরু, ছাগল, হাঁস", "নলকূপ"))
            add(RegionMetadata.Infrastructure("অবকাঠামো", false, "মাঝারি", false))
            add(RegionMetadata.Weather("জলবায়ু", 32, 18, "2900mm"))
            add(RegionMetadata.Quantity("আয়তন", 758.0, "বর্গ কিমি"))
        }

        // PATUAKHALI
        data.getOrPut("patuakhali") { mutableListOf() }.apply {
            add(RegionMetadata.PopulationInfo("জনসংখ্যা", 0.49f, 26, 16))
            add(RegionMetadata.Geography("ভূগোল", listOf("পায়রা", "লোহালিয়া", "আন্ধারমানিক"), 0.07f))
            add(RegionMetadata.EducationStats("শিক্ষা প্রতিষ্ঠান", 5, 45, 381))
            add(RegionMetadata.AgriData("কৃষি", listOf("ধান", "পাট", "নারিকেল"), "গরু, ছাগল, মহিষ", "নলকূপ, খাল"))
            add(RegionMetadata.Infrastructure("অবকাঠামো", true, "ভাল", false))
            add(RegionMetadata.Weather("জলবায়ু", 32, 17, "3400mm"))
            add(RegionMetadata.Tourism("পর্যটন", listOf(
                SpotItem("পায়রা বন্দর", "শিল্প"),
                SpotItem("কাকড়ী সমুদ্র সৈকত", "প্রাকৃতিক"),
                SpotItem("ফাতরার বন", "প্রাকৃতিক")
            )))
            add(RegionMetadata.Quantity("আয়তন", 3221.0, "বর্গ কিমি"))
        }

        // PIROJPUR
        data.getOrPut("pirojpur") { mutableListOf() }.apply {
            add(RegionMetadata.PopulationInfo("জনসংখ্যা", 0.48f, 27, 20))
            add(RegionMetadata.Geography("ভূগোল", listOf("বালেশ্বর", "পায়রা", "কচা"), 0.09f))
            add(RegionMetadata.EducationStats("শিক্ষা প্রতিষ্ঠান", 3, 28, 243))
            add(RegionMetadata.AgriData("কৃষি", listOf("ধান", "পাট", "নারিকেল", "সুপারি"), "গরু, ছাগল, হাঁস", "নলকূপ"))
            add(RegionMetadata.Infrastructure("অবকাঠামো", false, "মাঝারি", false))
            add(RegionMetadata.Weather("জলবায়ু", 32, 18, "3000mm"))
            add(RegionMetadata.Quantity("আয়তন", 1308.0, "বর্গ কিমি"))
        }

        // ===================== CHITTAGONG DIVISION =====================

        // BANDARBAN
        data.getOrPut("bandarban") { mutableListOf() }.apply {
            add(RegionMetadata.PopulationInfo("জনসংখ্যা", 0.51f, 24, 12))
            add(RegionMetadata.Geography("ভূগোল", listOf("সাঙ্গু", "মাতামুহুরী"), 0.65f))
            add(RegionMetadata.EducationStats("শিক্ষা প্রতিষ্ঠান", 2, 25, 195))
            add(RegionMetadata.Culture("সংস্কৃতি", listOf("বৌদ্ধ উৎসব", "বিজু", "সাংগ্রাই"), listOf("বাঁশের কোড়া", "ভাপা পিঠা", "মুরগি ঝোল")))
            add(RegionMetadata.Tourism("পর্যটন", listOf(
                SpotItem("চিম্বুক পাহাড়", "প্রাকৃতিক"),
                SpotItem("বগালেক", "প্রাকৃতিক"),
                SpotItem("নীলগিরি", "প্রাকৃতিক"),
                SpotItem("নীলাচল", "প্রাকৃতিক"),
                SpotItem("রিজাং ঝর্ণা", "প্রাকৃতিক")
            )))
            add(RegionMetadata.Infrastructure("অবকাঠামো", false, "মাঝারি", false))
            add(RegionMetadata.Weather("জলবায়ু", 30, 15, "2800mm"))
            add(RegionMetadata.Quantity("আয়তন", 4479.0, "বর্গ কিমি"))
        }

        // BRAHMANBARIA
        data.getOrPut("brahmanbaria") { mutableListOf() }.apply {
            add(RegionMetadata.PopulationInfo("জনসংখ্যা", 0.49f, 26, 22))
            add(RegionMetadata.Geography("ভূগোল", listOf("তিতাস", "মেঘনা"), 0.12f))
            add(RegionMetadata.EducationStats("শিক্ষা প্রতিষ্ঠান", 7, 68, 512))
            add(RegionMetadata.NatureResources("প্রাকৃতিক সম্পদ", listOf("প্রাকৃতিক গ্যাস"), listOf("গ্যাস তাপবিদ্যুৎ")))
            add(RegionMetadata.Culture("সংস্কৃতি", listOf("মিজানুর রহমানের গান", "কবিগান"), listOf("কাচ্চি বিরিয়ানি", "মিষ্টি দই", "খিচুড়ি")))
            add(RegionMetadata.Weather("জলবায়ু", 33, 16, "2500mm"))
            add(RegionMetadata.Quantity("আয়তন", 1927.0, "বর্গ কিমি"))
        }

        // CHANDPUR
        data.getOrPut("chandpur") { mutableListOf() }.apply {
            add(RegionMetadata.PopulationInfo("জনসংখ্যা", 0.48f, 27, 24))
            add(RegionMetadata.Geography("ভূগোল", listOf("পদ্মা", "মেঘনা", "ডাকাতিয়া"), 0.08f))
            add(RegionMetadata.EducationStats("শিক্ষা প্রতিষ্ঠান", 5, 55, 398))
            add(RegionMetadata.AgriData("কৃষি", listOf("ধান", "পাট", "নারিকেল"), "গরু, ছাগল", "নলকূপ"))
            add(RegionMetadata.Culture("সংস্কৃতি", listOf("নৌকাবাইচ", "যাত্রা পালা"), listOf("ইলিশ", "চিংড়ি", "দই")))
            add(RegionMetadata.Weather("জলবায়ু", 33, 17, "3200mm"))
            add(RegionMetadata.Quantity("আয়তন", 1705.0, "বর্গ কিমি"))
        }

        // CHITTAGONG
        data.getOrPut("chittagong") { mutableListOf() }.apply {
            add(RegionMetadata.PopulationInfo("জনসংখ্যা", 0.51f, 28, 55))
            add(RegionMetadata.Geography("ভূগোল", listOf("কর্ণফুলী", "হালদা", "সাঙ্গু", "মাতামুহুরী"), 0.30f))
            add(RegionMetadata.EducationStats("শিক্ষা প্রতিষ্ঠান", 16, 118, 890))
            add(RegionMetadata.Economy("অর্থনীতি", listOf(
                EconomicSector("শিল্প", "৪৫%"),
                EconomicSector("বাণিজ্য", "৩০%"),
                EconomicSector("পরিষেবা", "২৫%")
            )))
            add(RegionMetadata.Culture("সংস্কৃতি", listOf("বৌদ্ধ উৎসব", "নববর্ষ", "পহেলা বৈশাখ"), listOf("কাচ্চি বিরিয়ানি", "মেজবান", "দুরুস চন্দ্র")))
            add(RegionMetadata.Infrastructure("অবকাঠামো", true, "চমৎকার", true))
            add(RegionMetadata.Weather("জলবায়ু", 33, 16, "3000mm"))
            add(RegionMetadata.Tourism("পর্যটন", listOf(
                SpotItem("পতেঙ্গা সমুদ্র সৈকত", "প্রাকৃতিক"),
                SpotItem("ফয়েজ লেক", "প্রাকৃতিক"),
                SpotItem("বাটালি পাহাড়", "প্রাকৃতিক"),
                SpotItem("চন্দ্রনাথ মন্দির", "ধর্মীয়")
            )))
            add(RegionMetadata.Quantity("আয়তন", 3119.0, "বর্গ কিমি"))
        }

        // COMILLA
        data.getOrPut("comilla") { mutableListOf() }.apply {
            add(RegionMetadata.PopulationInfo("জনসংখ্যা", 0.49f, 26, 25))
            add(RegionMetadata.Geography("ভূগোল", listOf("গোমতী", "মেঘনা"), 0.10f))
            add(RegionMetadata.EducationStats("শিক্ষা প্রতিষ্ঠান", 12, 82, 648))
            add(RegionMetadata.Culture("সংস্কৃতি", listOf("কবিগান", "যাত্রাপালা", "মনিপুরী নৃত্য"), listOf("রসমালাই", "রসগোলা", "খাদি দই")))
            add(RegionMetadata.Tourism("পর্যটন", listOf(
                SpotItem("ময়নামতি", "ঐতিহাসিক"),
                SpotItem("শালবন বিহার", "ঐতিহাসিক"),
                SpotItem("কোটবাড়ী", "ঐতিহাসিক")
            )))
            add(RegionMetadata.Infrastructure("অবকাঠামো", false, "ভাল", true))
            add(RegionMetadata.Weather("জলবায়ু", 33, 16, "2800mm"))
            add(RegionMetadata.Quantity("আয়তন", 3085.0, "বর্গ কিমি"))
        }

        // COX'S BAZAR
        data.getOrPut("cox's bazar") { mutableListOf() }.apply {
            add(RegionMetadata.PopulationInfo("জনসংখ্যা", 0.50f, 25, 20))
            add(RegionMetadata.Geography("ভূগোল", listOf("মাতামুহুরী", "বাকখালী"), 0.55f))
            add(RegionMetadata.EducationStats("শিক্ষা প্রতিষ্ঠান", 4, 58, 432))
            add(RegionMetadata.Economy("অর্থনীতি", listOf(
                EconomicSector("পর্যটন", "৪০%"),
                EconomicSector("মৎস্য", "৩০%"),
                EconomicSector("পরিষেবা", "৩০%")
            )))
            add(RegionMetadata.Infrastructure("অবকাঠামো", true, "ভাল", false))
            add(RegionMetadata.Weather("জলবায়ু", 32, 17, "3800mm"))
            add(RegionMetadata.Tourism("পর্যটন", listOf(
                SpotItem("কক্সবাজার সমুদ্র সৈকত", "প্রাকৃতিক"),
                SpotItem("ইনানী সৈকত", "প্রাকৃতিক"),
                SpotItem("হিমছড়ি জলপ্রপাত", "প্রাকৃতিক"),
                SpotItem("মহেশখালী দ্বীপ", "প্রাকৃতিক"),
                SpotItem("সেন্ট মার্টিন দ্বীপ", "প্রাকৃতিক")
            )))
            add(RegionMetadata.Quantity("আয়তন", 2492.0, "বর্গ কিমি"))
        }

        // FENI
        data.getOrPut("feni") { mutableListOf() }.apply {
            add(RegionMetadata.PopulationInfo("জনসংখ্যা", 0.49f, 27, 35))
            add(RegionMetadata.Geography("ভূগোল", listOf("ফেনী", "মুহুরী"), 0.08f))
            add(RegionMetadata.EducationStats("শিক্ষা প্রতিষ্ঠান", 4, 38, 320))
            add(RegionMetadata.NatureResources("প্রাকৃতিক সম্পদ", listOf("প্রাকৃতিক গ্যাস"), listOf("গ্যাস বিদ্যুৎ")))
            add(RegionMetadata.Culture("সংস্কৃতি", listOf("কবিগান", "যাত্রা পালা"), listOf("মিষ্টি দই", "মুরগি ঝোল")))
            add(RegionMetadata.Weather("জলবায়ু", 33, 16, "2600mm"))
            add(RegionMetadata.Quantity("আয়তন", 978.0, "বর্গ কিমি"))
        }

        // KHAGRACHARI
        data.getOrPut("khagrachari") { mutableListOf() }.apply {
            add(RegionMetadata.PopulationInfo("জনসংখ্যা", 0.50f, 24, 10))
            add(RegionMetadata.Geography("ভূগোল", listOf("চেঙ্গী", "মাইনী", "মহামায়া"), 0.60f))
            add(RegionMetadata.EducationStats("শিক্ষা প্রতিষ্ঠান", 2, 20, 168))
            add(RegionMetadata.Tourism("পর্যটন", listOf(
                SpotItem("আলুটিলা গুহা", "প্রাকৃতিক"),
                SpotItem("রিচাং ঝর্ণা", "প্রাকৃতিক"),
                SpotItem("দেবতা কোণা", "প্রাকৃতিক")
            )))
            add(RegionMetadata.Weather("জলবায়ু", 31, 14, "2800mm"))
            add(RegionMetadata.Quantity("আয়তন", 2700.0, "বর্গ কিমি"))
        }

        // LAKSHMIPUR
        data.getOrPut("lakshmipur") { mutableListOf() }.apply {
            add(RegionMetadata.PopulationInfo("জনসংখ্যা", 0.48f, 26, 18))
            add(RegionMetadata.Geography("ভূগোল", listOf("মেঘনা", "ডাকাতিয়া"), 0.05f))
            add(RegionMetadata.EducationStats("শিক্ষা প্রতিষ্ঠান", 3, 32, 298))
            add(RegionMetadata.AgriData("কৃষি", listOf("ধান", "পাট", "নারিকেল"), "গরু, ছাগল, হাঁস", "নলকূপ"))
            add(RegionMetadata.Weather("জলবায়ু", 33, 17, "3000mm"))
            add(RegionMetadata.Quantity("আয়তন", 1441.0, "বর্গ কিমি"))
        }

        // NOAKHALI
        data.getOrPut("noakhali") { mutableListOf() }.apply {
            add(RegionMetadata.PopulationInfo("জনসংখ্যা", 0.48f, 25, 22))
            add(RegionMetadata.Geography("ভূগোল", listOf("মেঘনা", "ফেনী"), 0.06f))
            add(RegionMetadata.EducationStats("শিক্ষা প্রতিষ্ঠান", 5, 48, 380))
            add(RegionMetadata.AgriData("কৃষি", listOf("ধান", "পাট", "নারিকেল", "সুপারি"), "গরু, ছাগল, মহিষ", "নলকূপ"))
            add(RegionMetadata.Culture("সংস্কৃতি", listOf("বুলবুলি উৎসব", "নৌকাবাইচ"), listOf("ইলিশ", "নারিকেলের পায়েস", "পিঠা")))
            add(RegionMetadata.Infrastructure("অবকাঠামো", false, "মাঝারি", false))
            add(RegionMetadata.Weather("জলবায়ু", 32, 17, "3500mm"))
            add(RegionMetadata.Quantity("আয়তন", 3601.0, "বর্গ কিমি"))
        }

        // RANGAMATI
        data.getOrPut("rangamati") { mutableListOf() }.apply {
            add(RegionMetadata.PopulationInfo("জনসংখ্যা", 0.50f, 25, 20))
            add(RegionMetadata.Geography("ভূগোল", listOf("কর্ণফুলী", "কাপ্তাই হ্রদ"), 0.70f))
            add(RegionMetadata.EducationStats("শিক্ষা প্রতিষ্ঠান", 3, 30, 210))
            add(RegionMetadata.Tourism("পর্যটন", listOf(
                SpotItem("কাপ্তাই হ্রদ", "প্রাকৃতিক"),
                SpotItem("পার্বতীপুর", "প্রাকৃতিক"),
                SpotItem("ঝুলন্ত ব্রীজ", "নির্মিত"),
                SpotItem("পেড়েং টঙ", "প্রাকৃতিক")
            )))
            add(RegionMetadata.Infrastructure("অবকাঠামো", false, "মাঝারি", false))
            add(RegionMetadata.Weather("জলবায়ু", 31, 14, "2800mm"))
            add(RegionMetadata.Quantity("আয়তন", 4116.0, "বর্গ কিমি"))
        }

        // ===================== DHAKA DIVISION =====================

        // DHAKA
        data.getOrPut("dhaka") { mutableListOf() }.apply {
            add(RegionMetadata.PopulationInfo("জনসংখ্যা", 0.52f, 29, 70))
            add(RegionMetadata.Geography("ভূগোল", listOf("বুড়িগঙ্গা", "তুরাগ", "বালু"), 0.08f))
            add(RegionMetadata.EducationStats("শিক্ষা প্রতিষ্ঠান", 45, 210, 1250))
            add(RegionMetadata.Economy("অর্থনীতি", listOf(
                EconomicSector("শিল্প", "৩৫%"),
                EconomicSector("পরিষেবা", "৪০%"),
                EconomicSector("বাণিজ্য", "২৫%")
            )))
            add(RegionMetadata.Culture("সংস্কৃতি", listOf("পহেলা বৈশাখ", "একুশের বইমেলা", "নববর্ষের অনুষ্ঠান"), listOf("বিরিয়ানি", "ফুচকা", "ছটপটি", "বাকরখানি")))
            add(RegionMetadata.Infrastructure("অবকাঠামো", true, "চমৎকার", true))
            add(RegionMetadata.Weather("জলবায়ু", 33, 15, "2500mm"))
            add(RegionMetadata.Tourism("পর্যটন", listOf(
                SpotItem("লালবাগ কেল্লা", "ঐতিহাসিক"),
                SpotItem("জাতীয় স্মৃতিসৌধ", "ঐতিহাসিক"),
                SpotItem("আহসান মঞ্জিল", "ঐতিহাসিক"),
                SpotItem("ঢাকা বিশ্ববিদ্যালয়", "শিক্ষা"),
                SpotItem("সোনারগাঁও", "ঐতিহাসিক")
            )))
            add(RegionMetadata.RankPosition("আয়তনে অবস্থান", 60, 64, "ঘনবসতিপূর্ণ"))
            add(RegionMetadata.Quantity("আয়তন", 1461.0, "বর্গ কিমি"))
            add(RegionMetadata.AdminPolitics("প্রশাসন", "ঢাকা-১ থেকে ঢাকা-২০", "আওয়ামী লীগ", "শেখ ফজলে নূর তাপস"))
        }

        // FARIDPUR
        data.getOrPut("faridpur") { mutableListOf() }.apply {
            add(RegionMetadata.PopulationInfo("জনসংখ্যা", 0.49f, 27, 25))
            add(RegionMetadata.Geography("ভূগোল", listOf("পদ্মা", "কুমার", "আড়িয়াল"), 0.07f))
            add(RegionMetadata.EducationStats("শিক্ষা প্রতিষ্ঠান", 6, 55, 425))
            add(RegionMetadata.AgriData("কৃষি", listOf("ধান", "পাট", "গম", "আলু"), "গরু, ছাগল, মহিষ", "নলকূপ"))
            add(RegionMetadata.Weather("জলবায়ু", 33, 16, "2400mm"))
            add(RegionMetadata.Quantity("আয়তন", 2053.0, "বর্গ কিমি"))
        }

        // GAZIPUR
        data.getOrPut("gazipur") { mutableListOf() }.apply {
            add(RegionMetadata.PopulationInfo("জনসংখ্যা", 0.52f, 28, 45))
            add(RegionMetadata.Geography("ভূগোল", listOf("শীতলক্ষ্যা", "তুরাগ", "বালু"), 0.15f))
            add(RegionMetadata.EducationStats("শিক্ষা প্রতিষ্ঠান", 10, 65, 480))
            add(RegionMetadata.Economy("অর্থনীতি", listOf(
                EconomicSector("শিল্প", "৫০%"),
                EconomicSector("পরিষেবা", "৩০%"),
                EconomicSector("কৃষি", "২০%")
            )))
            add(RegionMetadata.Infrastructure("অবকাঠামো", false, "ভাল", true))
            add(RegionMetadata.Weather("জলবায়ু", 33, 15, "2400mm"))
            add(RegionMetadata.Quantity("আয়তন", 1741.0, "বর্গ কিমি"))
        }

        // GOPALGANJ
        data.getOrPut("gopalganj") { mutableListOf() }.apply {
            add(RegionMetadata.PopulationInfo("জনসংখ্যা", 0.48f, 27, 22))
            add(RegionMetadata.Geography("ভূগোল", listOf("পদ্মা", "গড়াই", "মধুমতি"), 0.10f))
            add(RegionMetadata.EducationStats("শিক্ষা প্রতিষ্ঠান", 5, 42, 310))
            add(RegionMetadata.Culture("সংস্কৃতি", listOf("যাত্রাপালা", "নৌকাবাইচ"), listOf("ইলিশ ভাজা", "দই", "মিষ্টি")))
            add(RegionMetadata.Weather("জলবায়ু", 33, 16, "2600mm"))
            add(RegionMetadata.Quantity("আয়তন", 1490.0, "বর্গ কিমি"))
        }

        // KISHOREGANJ
        data.getOrPut("kishoreganj") { mutableListOf() }.apply {
            add(RegionMetadata.PopulationInfo("জনসংখ্যা", 0.49f, 26, 20))
            add(RegionMetadata.Geography("ভূগোল", listOf("ব্রহ্মপুত্র", "মেঘনা", "ঘোড়াউত্রা"), 0.12f))
            add(RegionMetadata.EducationStats("শিক্ষা প্রতিষ্ঠান", 6, 52, 420))
            add(RegionMetadata.AgriData("কৃষি", listOf("ধান", "পাট", "মাছ"), "গরু, ছাগল, মহিষ", "খাল, নলকূপ"))
            add(RegionMetadata.Weather("জলবায়ু", 33, 16, "2800mm"))
            add(RegionMetadata.Quantity("আয়তন", 2689.0, "বর্গ কিমি"))
        }

        // MADARIPUR
        data.getOrPut("madaripur") { mutableListOf() }.apply {
            add(RegionMetadata.PopulationInfo("জনসংখ্যা", 0.48f, 27, 20))
            add(RegionMetadata.Geography("ভূগোল", listOf("পদ্মা", "আড়িয়াল খাঁ"), 0.06f))
            add(RegionMetadata.EducationStats("শিক্ষা প্রতিষ্ঠান", 3, 32, 265))
            add(RegionMetadata.AgriData("কৃষি", listOf("ধান", "পাট", "গম"), "গরু, ছাগল", "নলকূপ"))
            add(RegionMetadata.Weather("জলবায়ু", 33, 16, "2500mm"))
            add(RegionMetadata.Quantity("আয়তন", 1145.0, "বর্গ কিমি"))
        }

        // MANIKGANJ
        data.getOrPut("manikganj") { mutableListOf() }.apply {
            add(RegionMetadata.PopulationInfo("জনসংখ্যা", 0.49f, 27, 22))
            add(RegionMetadata.Geography("ভূগোল", listOf("পদ্মা", "যমুনা", "ধলেশ্বরী"), 0.08f))
            add(RegionMetadata.EducationStats("শিক্ষা প্রতিষ্ঠান", 4, 35, 290))
            add(RegionMetadata.Culture("সংস্কৃতি", listOf("মৃৎশিল্প", "যাত্রা পালা"), listOf("দই", "মিষ্টি", "পিঠা")))
            add(RegionMetadata.Weather("জলবায়ু", 33, 16, "2400mm"))
            add(RegionMetadata.Quantity("আয়তন", 1379.0, "বর্গ কিমি"))
        }

        // MUNSHIGANJ
        data.getOrPut("munshiganj") { mutableListOf() }.apply {
            add(RegionMetadata.PopulationInfo("জনসংখ্যা", 0.49f, 27, 35))
            add(RegionMetadata.Geography("ভূগোল", listOf("পদ্মা", "মেঘনা", "ধলেশ্বরী"), 0.06f))
            add(RegionMetadata.EducationStats("শিক্ষা প্রতিষ্ঠান", 5, 38, 310))
            add(RegionMetadata.Culture("সংস্কৃতি", listOf("জাজালিয়া গান", "যাত্রা"), listOf("মিষ্টি দই", "পিঠা")))
            add(RegionMetadata.Weather("জলবায়ু", 33, 16, "2500mm"))
            add(RegionMetadata.Quantity("আয়তন", 955.0, "বর্গ কিমি"))
        }

        // NARAYANGANJ
        data.getOrPut("narayanganj") { mutableListOf() }.apply {
            add(RegionMetadata.PopulationInfo("জনসংখ্যা", 0.51f, 28, 60))
            add(RegionMetadata.Geography("ভূগোল", listOf("শীতলক্ষ্যা", "বুড়িগঙ্গা", "ধলেশ্বরী"), 0.05f))
            add(RegionMetadata.EducationStats("শিক্ষা প্রতিষ্ঠান", 8, 55, 420))
            add(RegionMetadata.Economy("অর্থনীতি", listOf(
                EconomicSector("শিল্প", "৫৫%"),
                EconomicSector("পরিষেবা", "২৫%"),
                EconomicSector("বাণিজ্য", "২০%")
            )))
            add(RegionMetadata.Infrastructure("অবকাঠামো", false, "ভাল", true))
            add(RegionMetadata.Weather("জলবায়ু", 33, 15, "2500mm"))
            add(RegionMetadata.Quantity("আয়তন", 684.0, "বর্গ কিমি"))
        }

        // NARSINGDI
        data.getOrPut("narsingdi") { mutableListOf() }.apply {
            add(RegionMetadata.PopulationInfo("জনসংখ্যা", 0.49f, 27, 28))
            add(RegionMetadata.Geography("ভূগোল", listOf("মেঘনা", "ব্রহ্মপুত্র", "আড়িয়াল"), 0.07f))
            add(RegionMetadata.EducationStats("শিক্ষা প্রতিষ্ঠান", 6, 45, 350))
            add(RegionMetadata.Infrastructure("অবকাঠামো", false, "ভাল", true))
            add(RegionMetadata.Weather("জলবায়ু", 33, 16, "2500mm"))
            add(RegionMetadata.Quantity("আয়তন", 1141.0, "বর্গ কিমি"))
        }

        // RAJBARI
        data.getOrPut("rajbari") { mutableListOf() }.apply {
            add(RegionMetadata.PopulationInfo("জনসংখ্যা", 0.49f, 27, 18))
            add(RegionMetadata.Geography("ভূগোল", listOf("পদ্মা", "যমুনা"), 0.06f))
            add(RegionMetadata.EducationStats("শিক্ষা প্রতিষ্ঠান", 3, 28, 230))
            add(RegionMetadata.AgriData("কৃষি", listOf("ধান", "পাট", "গম", "আলু"), "গরু, ছাগল", "নলকূপ"))
            add(RegionMetadata.Weather("জলবায়ু", 33, 16, "2300mm"))
            add(RegionMetadata.Quantity("আয়তন", 1095.0, "বর্গ কিমি"))
        }

        // SHARIATPUR
        data.getOrPut("shariatpur") { mutableListOf() }.apply {
            add(RegionMetadata.PopulationInfo("জনসংখ্যা", 0.48f, 26, 16))
            add(RegionMetadata.Geography("ভূগোল", listOf("পদ্মা", "মেঘনা"), 0.05f))
            add(RegionMetadata.EducationStats("শিক্ষা প্রতিষ্ঠান", 3, 25, 220))
            add(RegionMetadata.AgriData("কৃষি", listOf("ধান", "পাট", "নারিকেল"), "গরু, ছাগল, হাঁস", "নলকূপ"))
            add(RegionMetadata.Weather("জলবায়ু", 33, 17, "2800mm"))
            add(RegionMetadata.Quantity("আয়তন", 1174.0, "বর্গ কিমি"))
        }

        // TANGAIL
        data.getOrPut("tangail") { mutableListOf() }.apply {
            add(RegionMetadata.PopulationInfo("জনসংখ্যা", 0.49f, 27, 24))
            add(RegionMetadata.Geography("ভূগোল", listOf("যমুনা", "ধলেশ্বরী", "লৌহজং"), 0.10f))
            add(RegionMetadata.EducationStats("শিক্ষা প্রতিষ্ঠান", 7, 58, 450))
            add(RegionMetadata.Culture("সংস্কৃতি", listOf("তাঁত শিল্প", "যাত্রা পালা", "কবিগান"), listOf("টাঙ্গাইল শাড়ি", "দই", "মিষ্টি")))
            add(RegionMetadata.AgriData("কৃষি", listOf("ধান", "পাট", "গম", "আখ"), "গরু, ছাগল, মহিষ", "নলকূপ, খাল"))
            add(RegionMetadata.Infrastructure("অবকাঠামো", false, "ভাল", true))
            add(RegionMetadata.Weather("জলবায়ু", 33, 15, "2400mm"))
            add(RegionMetadata.Quantity("আয়তন", 3414.0, "বর্গ কিমি"))
        }

        // ===================== KHULNA DIVISION =====================

        // BAGERHAT
        data.getOrPut("bagerhat") { mutableListOf() }.apply {
            add(RegionMetadata.PopulationInfo("জনসংখ্যা", 0.49f, 27, 22))
            add(RegionMetadata.Geography("ভূগোল", listOf("পশুর", "ভৈরব", "মোংলা"), 0.40f))
            add(RegionMetadata.EducationStats("শিক্ষা প্রতিষ্ঠান", 3, 35, 298))
            add(RegionMetadata.Tourism("পর্যটন", listOf(
                SpotItem("ষাট গম্বুজ মসজিদ", "ঐতিহাসিক"),
                SpotItem("মোংলা বন্দর", "শিল্প"),
                SpotItem("সুন্দরবন", "প্রাকৃতিক")
            )))
            add(RegionMetadata.Infrastructure("অবকাঠামো", false, "ভাল", false))
            add(RegionMetadata.Weather("জলবায়ু", 33, 17, "2800mm"))
            add(RegionMetadata.Quantity("আয়তন", 3959.0, "বর্গ কিমি"))
        }

        // CHUADANGA
        data.getOrPut("chuadanga") { mutableListOf() }.apply {
            add(RegionMetadata.PopulationInfo("জনসংখ্যা", 0.49f, 27, 20))
            add(RegionMetadata.Geography("ভূগোল", listOf("মাথাভাঙ্গা", "চিত্রা"), 0.06f))
            add(RegionMetadata.EducationStats("শিক্ষা প্রতিষ্ঠান", 3, 28, 235))
            add(RegionMetadata.Weather("জলবায়ু", 34, 16, "2200mm"))
            add(RegionMetadata.Quantity("আয়তন", 1157.0, "বর্গ কিমি"))
        }

        // JESSORE
        data.getOrPut("jessore") { mutableListOf() }.apply {
            add(RegionMetadata.PopulationInfo("জনসংখ্যা", 0.50f, 27, 28))
            add(RegionMetadata.Geography("ভূগোল", listOf("ভৈরব", "কপোতাক্ষ"), 0.08f))
            add(RegionMetadata.EducationStats("শিক্ষা প্রতিষ্ঠান", 7, 55, 420))
            add(RegionMetadata.Culture("সংস্কৃতি", listOf("খেজুর গুড়", "যাত্রা পালা"), listOf("খেজুরের গুড়", "মিষ্টি দই", "মুরগি ঝোল")))
            add(RegionMetadata.Infrastructure("অবকাঠামো", true, "ভাল", true))
            add(RegionMetadata.Weather("জলবায়ু", 34, 16, "2400mm"))
            add(RegionMetadata.Quantity("আয়তন", 2567.0, "বর্গ কিমি"))
        }

        // JHENAIDAH
        data.getOrPut("jhenaidah") { mutableListOf() }.apply {
            add(RegionMetadata.PopulationInfo("জনসংখ্যা", 0.49f, 27, 20))
            add(RegionMetadata.Geography("ভূগোল", listOf("কপোতাক্ষ", "নবগঙ্গা"), 0.07f))
            add(RegionMetadata.EducationStats("শিক্ষা প্রতিষ্ঠান", 4, 38, 310))
            add(RegionMetadata.Weather("জলবায়ু", 34, 16, "2300mm"))
            add(RegionMetadata.Quantity("আয়তন", 1965.0, "বর্গ কিমি"))
        }

        // KHULNA
        data.getOrPut("khulna") { mutableListOf() }.apply {
            add(RegionMetadata.PopulationInfo("জনসংখ্যা", 0.50f, 28, 40))
            add(RegionMetadata.Geography("ভূগোল", listOf("ভৈরব", "রূপসা", "পশুর", "কপোতাক্ষ"), 0.45f))
            add(RegionMetadata.EducationStats("শিক্ষা প্রতিষ্ঠান", 10, 72, 520))
            add(RegionMetadata.Economy("অর্থনীতি", listOf(
                EconomicSector("শিল্প", "৪০%"),
                EconomicSector("মৎস্য", "৩০%"),
                EconomicSector("পরিষেবা", "৩০%")
            )))
            add(RegionMetadata.Culture("সংস্কৃতি", listOf("সুন্দরবন উৎসব", "নৌকাবাইচ", "যাত্রা পালা"), listOf("চিংড়ি মালাই", "ইলিশ ভাজা", "সিদল ভর্তা")))
            add(RegionMetadata.Infrastructure("অবকাঠামো", true, "ভাল", true))
            add(RegionMetadata.Weather("জলবায়ু", 33, 16, "2900mm"))
            add(RegionMetadata.Tourism("পর্যটন", listOf(
                SpotItem("সুন্দরবন", "প্রাকৃতিক"),
                SpotItem("সোনাডাঙ্গা", "শহুরে"),
                SpotItem("শেখপাড়া বিচ", "প্রাকৃতিক")
            )))
            add(RegionMetadata.Quantity("আয়তন", 4394.0, "বর্গ কিমি"))
        }

        // KUSHTIA
        data.getOrPut("kushtia") { mutableListOf() }.apply {
            add(RegionMetadata.PopulationInfo("জনসংখ্যা", 0.49f, 27, 25))
            add(RegionMetadata.Geography("ভূগোল", listOf("পদ্মা", "গড়াই", "মাথাভাঙ্গা"), 0.06f))
            add(RegionMetadata.EducationStats("শিক্ষা প্রতিষ্ঠান", 5, 42, 340))
            add(RegionMetadata.Culture("সংস্কৃতি", listOf("লালন সঙ্গীত", "যাত্রা পালা", "কবিগান"), listOf("তিলের খাজা", "দই", "মিষ্টি")))
            add(RegionMetadata.Weather("জলবায়ু", 34, 15, "2200mm"))
            add(RegionMetadata.Quantity("আয়তন", 1621.0, "বর্গ কিমি"))
        }

        // MAGURA
        data.getOrPut("magura") { mutableListOf() }.apply {
            add(RegionMetadata.PopulationInfo("জনসংখ্যা", 0.49f, 27, 18))
            add(RegionMetadata.Geography("ভূগোল", listOf("মধুমতি", "বন্যার নদী"), 0.05f))
            add(RegionMetadata.EducationStats("শিক্ষা প্রতিষ্ঠান", 3, 28, 220))
            add(RegionMetadata.Weather("জলবায়ু", 34, 16, "2200mm"))
            add(RegionMetadata.Quantity("আয়তন", 1049.0, "বর্গ কিমি"))
        }

        // MEHERPUR
        data.getOrPut("meherpur") { mutableListOf() }.apply {
            add(RegionMetadata.PopulationInfo("জনসংখ্যা", 0.49f, 27, 20))
            add(RegionMetadata.Geography("ভূগোল", listOf("পদ্মা", "মাথাভাঙ্গা"), 0.05f))
            add(RegionMetadata.EducationStats("শিক্ষা প্রতিষ্ঠান", 2, 18, 155))
            add(RegionMetadata.Weather("জলবায়ু", 34, 16, "2100mm"))
            add(RegionMetadata.Quantity("আয়তন", 716.0, "বর্গ কিমি"))
        }

        // NARAIL
        data.getOrPut("narail") { mutableListOf() }.apply {
            add(RegionMetadata.PopulationInfo("জনসংখ্যা", 0.48f, 27, 20))
            add(RegionMetadata.Geography("ভূগোল", listOf("মধুমতি", "চিত্রা"), 0.08f))
            add(RegionMetadata.EducationStats("শিক্ষা প্রতিষ্ঠান", 2, 22, 185))
            add(RegionMetadata.Weather("জলবায়ু", 34, 16, "2300mm"))
            add(RegionMetadata.Quantity("আয়তন", 990.0, "বর্গ কিমি"))
        }

        // SATKHIRA
        data.getOrPut("satkhira") { mutableListOf() }.apply {
            add(RegionMetadata.PopulationInfo("জনসংখ্যা", 0.49f, 27, 22))
            add(RegionMetadata.Geography("ভূগোল", listOf("কপোতাক্ষ", "বেতনা", "কোবাদক"), 0.50f))
            add(RegionMetadata.EducationStats("শিক্ষা প্রতিষ্ঠান", 4, 42, 350))
            add(RegionMetadata.AgriData("কৃষি", listOf("ধান", "চিংড়ি", "নারিকেল"), "গরু, ছাগল", "নলকূপ, খাল"))
            add(RegionMetadata.DangerZone("দুর্যোগ ঝুঁকি", "উচ্চ", "উচ্চ", "নিম্ন"))
            add(RegionMetadata.Infrastructure("অবকাঠামো", false, "মাঝারি", false))
            add(RegionMetadata.Weather("জলবায়ু", 33, 16, "2900mm"))
            add(RegionMetadata.Quantity("আয়তন", 3817.0, "বর্গ কিমি"))
        }

        // ===================== MYMENSINGH DIVISION =====================

        // JAMALPUR
        data.getOrPut("jamalpur") { mutableListOf() }.apply {
            add(RegionMetadata.PopulationInfo("জনসংখ্যা", 0.49f, 26, 18))
            add(RegionMetadata.Geography("ভূগোল", listOf("ব্রহ্মপুত্র", "যমুনা"), 0.08f))
            add(RegionMetadata.EducationStats("শিক্ষা প্রতিষ্ঠান", 4, 38, 320))
            add(RegionMetadata.Weather("জলবায়ু", 32, 15, "2500mm"))
            add(RegionMetadata.Quantity("আয়তন", 2031.0, "বর্গ কিমি"))
        }

        // MYMENSINGH
        data.getOrPut("mymensingh") { mutableListOf() }.apply {
            add(RegionMetadata.PopulationInfo("জনসংখ্যা", 0.49f, 27, 25))
            add(RegionMetadata.Geography("ভূগোল", listOf("ব্রহ্মপুত্র", "পুরাতন ব্রহ্মপুত্র"), 0.12f))
            add(RegionMetadata.EducationStats("শিক্ষা প্রতিষ্ঠান", 12, 85, 580))
            add(RegionMetadata.Culture("সংস্কৃতি", listOf("নবান্ন উৎসব", "যাত্রা পালা"), listOf("মিষ্টি দই", "পিঠা", "মুরগি ঝোল")))
            add(RegionMetadata.Infrastructure("অবকাঠামো", false, "ভাল", true))
            add(RegionMetadata.Weather("জলবায়ু", 33, 14, "2500mm"))
            add(RegionMetadata.Quantity("আয়তন", 4362.0, "বর্গ কিমি"))
        }

        // NETROKONA
        data.getOrPut("netrokona") { mutableListOf() }.apply {
            add(RegionMetadata.PopulationInfo("জনসংখ্যা", 0.49f, 26, 15))
            add(RegionMetadata.Geography("ভূগোল", listOf("সোমেশ্বরী", "কংশ", "মগড়া"), 0.35f))
            add(RegionMetadata.EducationStats("শিক্ষা প্রতিষ্ঠান", 3, 32, 280))
            add(RegionMetadata.Tourism("পর্যটন", listOf(
                SpotItem("বিরিশিরি", "প্রাকৃতিক"),
                SpotItem("সোমেশ্বরী নদী", "প্রাকৃতিক")
            )))
            add(RegionMetadata.Weather("জলবায়ু", 32, 14, "2900mm"))
            add(RegionMetadata.Quantity("আয়তন", 2795.0, "বর্গ কিমি"))
        }

        // SHERPUR
        data.getOrPut("sherpur") { mutableListOf() }.apply {
            add(RegionMetadata.PopulationInfo("জনসংখ্যা", 0.48f, 26, 15))
            add(RegionMetadata.Geography("ভূগোল", listOf("চেলা", "নয়াভাঙা"), 0.30f))
            add(RegionMetadata.EducationStats("শিক্ষা প্রতিষ্ঠান", 2, 22, 185))
            add(RegionMetadata.Weather("জলবায়ু", 32, 15, "2600mm"))
            add(RegionMetadata.Quantity("আয়তন", 1364.0, "বর্গ কিমি"))
        }

        // ===================== RAJSHAHI DIVISION =====================

        // BOGRA
        data.getOrPut("bogra") { mutableListOf() }.apply {
            add(RegionMetadata.PopulationInfo("জনসংখ্যা", 0.50f, 27, 22))
            add(RegionMetadata.Geography("ভূগোল", listOf("করতোয়া", "নাগর", "বাঙালি"), 0.10f))
            add(RegionMetadata.EducationStats("শিক্ষা প্রতিষ্ঠান", 6, 55, 420))
            add(RegionMetadata.Tourism("পর্যটন", listOf(
                SpotItem("মহাস্থানগড়", "ঐতিহাসিক"),
                SpotItem("শেরপুর উপজেলা", "ঐতিহাসিক")
            )))
            add(RegionMetadata.Infrastructure("অবকাঠামো", false, "ভাল", true))
            add(RegionMetadata.Weather("জলবায়ু", 34, 14, "2200mm"))
            add(RegionMetadata.Quantity("আয়তন", 2910.0, "বর্গ কিমি"))
        }

        // CHAPAI NAWABGANJ
        data.getOrPut("chapai nawabganj") { mutableListOf() }.apply {
            add(RegionMetadata.PopulationInfo("জনসংখ্যা", 0.49f, 27, 18))
            add(RegionMetadata.Geography("ভূগোল", listOf("পদ্মা", "মহানন্দা"), 0.06f))
            add(RegionMetadata.EducationStats("শিক্ষা প্রতিষ্ঠান", 3, 32, 250))
            add(RegionMetadata.AgriData("কৃষি", listOf("আম", "ধান", "পাট", "গম"), "গরু, ছাগল, মহিষ", "নলকূপ"))
            add(RegionMetadata.Weather("জলবায়ু", 35, 14, "2100mm"))
            add(RegionMetadata.Quantity("আয়তন", 1729.0, "বর্গ কিমি"))
        }

        // JOYPURHAT
        data.getOrPut("joypurhat") { mutableListOf() }.apply {
            add(RegionMetadata.PopulationInfo("জনসংখ্যা", 0.49f, 27, 20))
            add(RegionMetadata.Geography("ভূগোল", listOf("ছোট যমুনা", "তুলসীগঙ্গা"), 0.10f))
            add(RegionMetadata.EducationStats("শিক্ষা প্রতিষ্ঠান", 3, 25, 210))
            add(RegionMetadata.Weather("জলবায়ু", 34, 14, "2300mm"))
            add(RegionMetadata.Quantity("আয়তন", 1013.0, "বর্গ কিমি"))
        }

        // NAOGAON
        data.getOrPut("naogaon") { mutableListOf() }.apply {
            add(RegionMetadata.PopulationInfo("জনসংখ্যা", 0.49f, 27, 18))
            add(RegionMetadata.Geography("ভূগোল", listOf("আত্রাই", "ছোট যমুনা", "নাগর"), 0.12f))
            add(RegionMetadata.EducationStats("শিক্ষা প্রতিষ্ঠান", 4, 42, 350))
            add(RegionMetadata.Weather("জলবায়ু", 34, 14, "2200mm"))
            add(RegionMetadata.Quantity("আয়তন", 3436.0, "বর্গ কিমি"))
        }

        // NATORE
        data.getOrPut("natore") { mutableListOf() }.apply {
            add(RegionMetadata.PopulationInfo("জনসংখ্যা", 0.50f, 27, 22))
            add(RegionMetadata.Geography("ভূগোল", listOf("পদ্মা", "বড়াল"), 0.08f))
            add(RegionMetadata.EducationStats("শিক্ষা প্রতিষ্ঠান", 4, 32, 260))
            add(RegionMetadata.Tourism("পর্যটন", listOf(
                SpotItem("উত্তরা গণভবন", "ঐতিহাসিক"),
                SpotItem("নাটোর রাজবাড়ী", "ঐতিহাসিক")
            )))
            add(RegionMetadata.Weather("জলবায়ু", 34, 14, "2200mm"))
            add(RegionMetadata.Quantity("আয়তন", 1906.0, "বর্গ কিমি"))
        }

        // PABNA
        data.getOrPut("pabna") { mutableListOf() }.apply {
            add(RegionMetadata.PopulationInfo("জনসংখ্যা", 0.49f, 27, 25))
            add(RegionMetadata.Geography("ভূগোল", listOf("পদ্মা", "যমুনা", "ইছামতি"), 0.07f))
            add(RegionMetadata.EducationStats("শিক্ষা প্রতিষ্ঠান", 6, 48, 380))
            add(RegionMetadata.Infrastructure("অবকাঠামো", false, "ভাল", true))
            add(RegionMetadata.Weather("জলবায়ু", 34, 14, "2200mm"))
            add(RegionMetadata.Quantity("আয়তন", 2371.0, "বর্গ কিমি"))
        }

        // RAJSHAHI
        data.getOrPut("rajshahi") { mutableListOf() }.apply {
            add(RegionMetadata.PopulationInfo("জনসংখ্যা", 0.50f, 28, 32))
            add(RegionMetadata.Geography("ভূগোল", listOf("পদ্মা", "মহানন্দা"), 0.06f))
            add(RegionMetadata.EducationStats("শিক্ষা প্রতিষ্ঠান", 10, 62, 450))
            add(RegionMetadata.Economy("অর্থনীতি", listOf(
                EconomicSector("কৃষি", "৩৫%"),
                EconomicSector("শিল্প", "৩৫%"),
                EconomicSector("পরিষেবা", "৩০%")
            )))
            add(RegionMetadata.Culture("সংস্কৃতি", listOf("আম উৎসব", "রেশম", "যাত্রা পালা"), listOf("আম", "রেশম", "মিষ্টি দই")))
            add(RegionMetadata.Infrastructure("অবকাঠামো", false, "ভাল", true))
            add(RegionMetadata.Weather("জলবায়ু", 35, 13, "2100mm"))
            add(RegionMetadata.Quantity("আয়তন", 2407.0, "বর্গ কিমি"))
        }

        // SIRAJGANJ
        data.getOrPut("sirajganj") { mutableListOf() }.apply {
            add(RegionMetadata.PopulationInfo("জনসংখ্যা", 0.49f, 27, 22))
            add(RegionMetadata.Geography("ভূগোল", listOf("যমুনা", "করতোয়া"), 0.06f))
            add(RegionMetadata.EducationStats("শিক্ষা প্রতিষ্ঠান", 5, 45, 360))
            add(RegionMetadata.Infrastructure("অবকাঠামো", false, "ভাল", true))
            add(RegionMetadata.Weather("জলবায়ু", 33, 14, "2300mm"))
            add(RegionMetadata.Quantity("আয়তন", 2498.0, "বর্গ কিমি"))
        }

        // ===================== RANGPUR DIVISION =====================

        // DINAJPUR
        data.getOrPut("dinajpur") { mutableListOf() }.apply {
            add(RegionMetadata.PopulationInfo("জনসংখ্যা", 0.50f, 27, 22))
            add(RegionMetadata.Geography("ভূগোল", listOf("আত্রাই", "পুনর্ভবা", "টাঙ্গন"), 0.12f))
            add(RegionMetadata.EducationStats("শিক্ষা প্রতিষ্ঠান", 6, 48, 380))
            add(RegionMetadata.AgriData("কৃষি", listOf("ধান", "চা", "আলু", "গম"), "গরু, ছাগল, মহিষ", "নলকূপ, খাল"))
            add(RegionMetadata.Weather("জলবায়ু", 32, 12, "2400mm"))
            add(RegionMetadata.Quantity("আয়তন", 3437.0, "বর্গ কিমি"))
        }

        // GAIBANDHA
        data.getOrPut("gaibandha") { mutableListOf() }.apply {
            add(RegionMetadata.PopulationInfo("জনসংখ্যা", 0.49f, 26, 16))
            add(RegionMetadata.Geography("ভূগোল", listOf("ব্রহ্মপুত্র", "ঘাঘট"), 0.06f))
            add(RegionMetadata.EducationStats("শিক্ষা প্রতিষ্ঠান", 3, 32, 280))
            add(RegionMetadata.Weather("জলবায়ু", 32, 13, "2500mm"))
            add(RegionMetadata.Quantity("আয়তন", 2179.0, "বর্গ কিমি"))
        }

        // KURIGRAM
        data.getOrPut("kurigram") { mutableListOf() }.apply {
            add(RegionMetadata.PopulationInfo("জনসংখ্যা", 0.49f, 25, 14))
            add(RegionMetadata.Geography("ভূগোল", listOf("ব্রহ্মপুত্র", "ধরলা", "তিস্তা"), 0.07f))
            add(RegionMetadata.EducationStats("শিক্ষা প্রতিষ্ঠান", 3, 30, 260))
            add(RegionMetadata.AgriData("কৃষি", listOf("ধান", "পাট", "তামাক"), "গরু, ছাগল, মহিষ", "নলকূপ"))
            add(RegionMetadata.Weather("জলবায়ু", 32, 12, "2800mm"))
            add(RegionMetadata.Quantity("আয়তন", 2245.0, "বর্গ কিমি"))
        }

        // LALMONIRHAT
        data.getOrPut("lalmonirhat") { mutableListOf() }.apply {
            add(RegionMetadata.PopulationInfo("জনসংখ্যা", 0.49f, 26, 15))
            add(RegionMetadata.Geography("ভূগোল", listOf("তিস্তা", "ধরলা", "সানিয়াজান"), 0.06f))
            add(RegionMetadata.EducationStats("শিক্ষা প্রতিষ্ঠান", 2, 22, 195))
            add(RegionMetadata.Weather("জলবায়ু", 32, 12, "2600mm"))
            add(RegionMetadata.Quantity("আয়তন", 1241.0, "বর্গ কিমি"))
        }

        // NILPHAMARI
        data.getOrPut("nilphamari") { mutableListOf() }.apply {
            add(RegionMetadata.PopulationInfo("জনসংখ্যা", 0.49f, 26, 18))
            add(RegionMetadata.Geography("ভূগোল", listOf("তিস্তা", "সাতরা"), 0.08f))
            add(RegionMetadata.EducationStats("শিক্ষা প্রতিষ্ঠান", 3, 28, 230))
            add(RegionMetadata.Weather("জলবায়ু", 32, 12, "2500mm"))
            add(RegionMetadata.Quantity("আয়তন", 1581.0, "বর্গ কিমি"))
        }

        // PANCHAGARH
        data.getOrPut("panchagarh") { mutableListOf() }.apply {
            add(RegionMetadata.PopulationInfo("জনসংখ্যা", 0.49f, 26, 15))
            add(RegionMetadata.Geography("ভূগোল", listOf("তিস্তা", "করতোয়া", "মহানন্দা"), 0.15f))
            add(RegionMetadata.EducationStats("শিক্ষা প্রতিষ্ঠান", 2, 20, 175))
            add(RegionMetadata.AgriData("কৃষি", listOf("ধান", "চা", "আলু", "ভুট্টা"), "গরু, ছাগল", "নলকূপ"))
            add(RegionMetadata.Weather("জলবায়ু", 31, 11, "2600mm"))
            add(RegionMetadata.Quantity("আয়তন", 1405.0, "বর্গ কিমি"))
        }

        // RANGPUR
        data.getOrPut("rangpur") { mutableListOf() }.apply {
            add(RegionMetadata.PopulationInfo("জনসংখ্যা", 0.50f, 27, 22))
            add(RegionMetadata.Geography("ভূগোল", listOf("তিস্তা", "ঘাঘট"), 0.08f))
            add(RegionMetadata.EducationStats("শিক্ষা প্রতিষ্ঠান", 5, 48, 380))
            add(RegionMetadata.Culture("সংস্কৃতি", listOf("নবান্ন উৎসব", "যাত্রা পালা"), listOf("দই", "পিঠা", "মুরগি ঝোল")))
            add(RegionMetadata.Infrastructure("অবকাঠামো", false, "ভাল", true))
            add(RegionMetadata.Weather("জলবায়ু", 32, 12, "2500mm"))
            add(RegionMetadata.Quantity("আয়তন", 2408.0, "বর্গ কিমি"))
        }

        // THAKURGAON
        data.getOrPut("thakurgaon") { mutableListOf() }.apply {
            add(RegionMetadata.PopulationInfo("জনসংখ্যা", 0.49f, 26, 16))
            add(RegionMetadata.Geography("ভূগোল", listOf("তাঙ্গন", "পুনর্ভবা"), 0.08f))
            add(RegionMetadata.EducationStats("শিক্ষা প্রতিষ্ঠান", 2, 25, 210))
            add(RegionMetadata.Weather("জলবায়ু", 32, 12, "2500mm"))
            add(RegionMetadata.Quantity("আয়তন", 1809.0, "বর্গ কিমি"))
        }

        // ===================== SYLHET DIVISION =====================

        // HABIGANJ
        data.getOrPut("habiganj") { mutableListOf() }.apply {
            add(RegionMetadata.PopulationInfo("জনসংখ্যা", 0.49f, 26, 18))
            add(RegionMetadata.Geography("ভূগোল", listOf("কুশিয়ারা", "সুরমা", "বরাক"), 0.30f))
            add(RegionMetadata.EducationStats("শিক্ষা প্রতিষ্ঠান", 4, 35, 290))
            add(RegionMetadata.NatureResources("প্রাকৃতিক সম্পদ", listOf("প্রাকৃতিক গ্যাস", "খনিজ তেল"), listOf("গ্যাস তাপবিদ্যুৎ")))
            add(RegionMetadata.AgriData("কৃষি", listOf("চা", "ধান", "পাট", "আনারস"), "গরু, ছাগল", "নলকূপ, খাল"))
            add(RegionMetadata.Weather("জলবায়ু", 33, 14, "3200mm"))
            add(RegionMetadata.Quantity("আয়তন", 2636.0, "বর্গ কিমি"))
        }

        // MOULVIBAZAR
        data.getOrPut("moulvibazar") { mutableListOf() }.apply {
            add(RegionMetadata.PopulationInfo("জনসংখ্যা", 0.49f, 26, 22))
            add(RegionMetadata.Geography("ভূগোল", listOf("সুরমা", "কুশিয়ারা", "মাধবকুন্ড"), 0.40f))
            add(RegionMetadata.EducationStats("শিক্ষা প্রতিষ্ঠান", 3, 32, 260))
            add(RegionMetadata.Tourism("পর্যটন", listOf(
                SpotItem("মাধবকুন্ড জলপ্রপাত", "প্রাকৃতিক"),
                SpotItem("হাকালুকি হাওর", "প্রাকৃতিক"),
                SpotItem("লাউয়াছড়া জাতীয় উদ্যান", "প্রাকৃতিক"),
                SpotItem("হাম হাম জলপ্রপাত", "প্রাকৃতিক")
            )))
            add(RegionMetadata.Weather("জলবায়ু", 33, 13, "3400mm"))
            add(RegionMetadata.Quantity("আয়তন", 2799.0, "বর্গ কিমি"))
        }

        // SUNAMGANJ
        data.getOrPut("sunamganj") { mutableListOf() }.apply {
            add(RegionMetadata.PopulationInfo("জনসংখ্যা", 0.48f, 25, 14))
            add(RegionMetadata.Geography("ভূগোল", listOf("সুরমা", "কুশিয়ারা", "ধলাই"), 0.45f))
            add(RegionMetadata.EducationStats("শিক্ষা প্রতিষ্ঠান", 3, 30, 260))
            add(RegionMetadata.Tourism("পর্যটন", listOf(
                SpotItem("টাঙ্গুয়ার হাওর", "প্রাকৃতিক"),
                SpotItem("ছোট যমুনা নদী", "প্রাকৃতিক")
            )))
            add(RegionMetadata.Weather("জলবায়ু", 32, 14, "3600mm"))
            add(RegionMetadata.Quantity("আয়তন", 3747.0, "বর্গ কিমি"))
        }

        // SYLHET
        data.getOrPut("sylhet") { mutableListOf() }.apply {
            add(RegionMetadata.PopulationInfo("জনসংখ্যা", 0.50f, 27, 30))
            add(RegionMetadata.Geography("ভূগোল", listOf("সুরমা", "কুশিয়ারা", "পিয়াইন"), 0.35f))
            add(RegionMetadata.EducationStats("শিক্ষা প্রতিষ্ঠান", 8, 58, 420))
            add(RegionMetadata.Economy("অর্থনীতি", listOf(
                EconomicSector("চা শিল্প", "৩৫%"),
                EconomicSector("গ্যাস ও খনিজ", "৩০%"),
                EconomicSector("পর্যটন ও পরিষেবা", "৩৫%")
            )))
            add(RegionMetadata.Culture("সংস্কৃতি", listOf("চা উৎসব", "নববর্ষ"), listOf("সাতকরা", "চা", "হাঁসের মাংস", "পিঠা")))
            add(RegionMetadata.NatureResources("প্রাকৃতিক সম্পদ", listOf("প্রাকৃতিক গ্যাস", "খনিজ তেল"), listOf("গ্যাস তাপবিদ্যুৎ")))
            add(RegionMetadata.Infrastructure("অবকাঠামো", true, "ভাল", true))
            add(RegionMetadata.Weather("জলবায়ু", 33, 13, "3800mm"))
            add(RegionMetadata.Tourism("পর্যটন", listOf(
                SpotItem("শাহজালাল মাজার", "ধর্মীয়"),
                SpotItem("জাফলং", "প্রাকৃতিক"),
                SpotItem("বিশ্ব চা যাদুঘর", "শিল্প"),
                SpotItem("রাতারগুল সোয়াম্প ফরেস্ট", "প্রাকৃতিক"),
                SpotItem("লালাখাল", "প্রাকৃতিক")
            )))
            add(RegionMetadata.Quantity("আয়তন", 3490.0, "বর্গ কিমি"))
        }

        data
    }

    /** Build the DSL string for all districts with their metadata. */
    fun buildDslString(): String {
        val sb = StringBuilder()
        sb.appendLine("<map{")
        
        for ((districtId, metadataList) in allDistrictData) {
            sb.appendLine("  <path=$districtId>//")
            sb.appendLine("    <stats (name=\"তথ্য উপস্থিতি\") value(percentage=100%)>")
            
            for (meta in metadataList) {
                when (meta) {
                    is RegionMetadata.Stat -> sb.appendLine("    <stats (name=\"${meta.name}\") value(percentage=${(meta.percentage * 100).toInt()}%)>")
                    is RegionMetadata.Quantity -> sb.appendLine("    <number (name=\"${meta.name}\") value(quantity=${meta.value}, unit=\"${meta.unit}\")>")
                    is RegionMetadata.PopulationInfo -> sb.appendLine("    <pop (name=\"${meta.name}\") value(male=${meta.maleRatio}, age=${meta.medianAge}, urban=${meta.urbanPercent}%)>")
                    is RegionMetadata.Geography -> sb.appendLine("    <geo (name=\"${meta.name}\") value(rivers=\"${meta.rivers.joinToString(", ")}\", forest=${(meta.forestPercent * 100).toInt()}%)>")
                    is RegionMetadata.EducationStats -> sb.appendLine("    <education (name=\"${meta.name}\") value(unis=${meta.universities}, colleges=${meta.colleges}, schools=${meta.schools})>")
                    is RegionMetadata.AgriData -> sb.appendLine("    <agri (name=\"${meta.name}\") value(crops=\"${meta.crops.joinToString(", ")}\", livestock=\"${meta.livestock}\", irrigation=\"${meta.irrigation}\")>")
                    is RegionMetadata.Culture -> sb.appendLine("    <culture (name=\"${meta.name}\") value(traditions=\"${meta.traditions.joinToString(", ")}\", foods=\"${meta.foods.joinToString(", ")}\")>")
                    is RegionMetadata.Economy -> {
                        val sectorsStr = meta.sectors.joinToString(", ") { "Sector(name=\"${it.name}\", contribution=\"${it.contribution}\")" }
                        sb.appendLine("    <economy (name=\"${meta.name}\") value(list_sectors=$sectorsStr)>")
                    }
                    is RegionMetadata.DangerZone -> sb.appendLine("    <danger (name=\"${meta.name}\") value(flood=\"${meta.floodRisk}\", cyclone=\"${meta.cycloneRisk}\", drought=\"${meta.droughtRisk}\")>")
                    is RegionMetadata.Infrastructure -> sb.appendLine("    <infra (name=\"${meta.name}\") value(airport=${meta.hasAirport}, roads=\"${meta.roadQuality}\", rail=${meta.railways})>")
                    is RegionMetadata.Weather -> sb.appendLine("    <weather (name=\"${meta.name}\") value(max=${meta.maxC}, min=${meta.minC}, rain=\"${meta.rainMM}\")>")
                    is RegionMetadata.Tourism -> {
                        val spotsStr = meta.spots.joinToString(", ") { "Spot(name=\"${it.name}\", category=\"${it.category}\")" }
                        sb.appendLine("    <places (name=\"${meta.name}\") value(list_spots=$spotsStr)>")
                    }
                    else -> {}
                }
            }
            
            sb.appendLine("  </path=$districtId>//")
        }
        
        sb.appendLine("}map>")
        return sb.toString()
    }
}
