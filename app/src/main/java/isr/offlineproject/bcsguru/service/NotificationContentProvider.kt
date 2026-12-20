package isr.offlineproject.bcsguru.service

import kotlin.random.Random

object NotificationContentProvider {

    data class NotificationMessage(
        val title: String,
        val content: String,
        val type: MessageType = MessageType.GENERAL
    )

    enum class MessageType {
        MOTIVATIONAL, 
        PROGRESS, 
        URGENT, 
        GENERAL,
        QUESTION_OF_DAY
    }

    private val motivationalMessages = listOf(
        NotificationMessage("বিসিএস? 😏", "আজকের দিনটাও কি পড়া ছাড়া কাটবে? অ্যাপটা খোলো, ১০টা প্রশ্নের উত্তর দাও — ম্যাজিক শুরু!"),
        NotificationMessage("ড্রিম বলতে কিছু নেই", "সেটা যারা অলস তাদের জন্য। তুমি তো ক্যাডার হবে, তাই না? তাহলে উঠে পড়ো! 🚀"),
        NotificationMessage("চা খেতে খেতে?", "চায়ের কাপ হাতে নিয়ে ৫ মিনিট, ৫টা প্রশ্ন। কঠিন কিছু না! শুরু করো 🫖📚"),
        NotificationMessage("ক্যাডার হওয়া", "একদিনে হয় না, কিন্তু না পড়াটা একদিনেই অভ্যাস হয়ে যায়। আজকের পড়াটা শুরু করো! 🔥"),
        NotificationMessage("অলসতা ভাইরাস! 🦠", "একমাত্র ভ্যাকসিন হলো পড়া। ২ মিনিট সময় নাও, ২টা প্রশ্নের উত্তর দাও। শুরু! 🎯"),
        NotificationMessage("আচ্ছা সত্যি বলো", "গতকাল পড়েছো? যদি না, তাহলে আজকে দিয়ে শুরু করো। কালকের অপেক্ষা কেন? ⏰"),
        NotificationMessage("পড়তে ইচ্ছা করে না?", "ঠিক আছে, ইচ্ছা না করলে করবে না। কিন্তু অ্যাপটা খুলে দেখো তো — হয়তো ১ মিনিটে ১০০০ XP উঠে যাবে! 😱"),
        NotificationMessage("BCS PREPARATION", "এই শব্দটাই শুনলে গায়ে কাঁটা দেয়, না? সেই কাঁটাটাই তোমার পাওয়ার! চালিয়ে যাও ⚡"),
        NotificationMessage("টেবিলে বসো বন্ধু 📖", "পড়ার টেবিলে না বসলে চাকরি তো দূর, বইয়ের গন্ধও নাকে লাগবে না। উঠো, শুরু করো!"),
        NotificationMessage("১০ মিনিট", "মাত্র ১০ মিনিট। টাইমার সেট করো, ১০টা প্রশ্ন। দেখো কেমন লাগে! চ্যালেঞ্জ নেবে? ⏳")
    )

    private val progressMessages = listOf(
        NotificationMessage("ওহো! প্রগ্রেস দেখছি! 🔥", "তুমি যে নিয়মিত পড়ছো, সেটা কিন্তু সিস্টেম নজর রাখছে! এই ধারা বজায় রাখো 💪"),
        NotificationMessage("দুর্বলতা? 🤔", "তোমার কিছু জায়গায় কাঁচা পাক। সেগুলো নিয়ে কাজ করো আজ। রাত ১২টার আগেই সেরে ফেলো!"),
        NotificationMessage("রেকর্ড ব্রেক করো! 🏆", "তোমার আগের সর্বোচ্চ স্কোর ভেঙে ফেলার সময় এসেছে। এইবার নেমে পড়ো, এনে দাও ১০০%!"),
        NotificationMessage("খুব ভালো যাচ্ছে!", "এভাবে পড়তে থাকো। তোমার প্রতিযোগী কিন্তু এক সেকেন্ডও নষ্ট করছে না। তুমি কী করছো? 🏃"),
        NotificationMessage("লেভেল আপ!", "XP জমছে দেখছি। এই গতি বজায় রাখলে কবে 'ক্যাডার' লেভেলে পৌঁছাবে জানো? ✨"),
        NotificationMessage("ঢং ঢং! ঘণ্টা বাজলো🔔", "পড়ার সময় হয়েছে। তুমি কি প্রস্তুত? ৫টা প্রশ্ন এর উত্তর দাও, দেখি কেমন যাচ্ছে 📊"),
        NotificationMessage("আজকের প্ল্যান?", "আজ কী পড়বে? ঠিক করো আর শুরু করে দাও। এলোমেলো না পড়ে একটা টপিক ফিক্স করো 🎯")
    )

    private val urgentMessages = listOf(
        NotificationMessage("স্ট্রাইক বাঁচাও! 🔥", "আজ পড়া না হলে তোমার স্ট্রাইক চলে যাবে! ১ মিনিট, ১টা প্রশ্ন — প্লিজ শুরু করো! 😰"),
        NotificationMessage("সাবধান! ⚠️", "অন্যরা এগিয়ে যাচ্ছে! তুমি কি বসে বসে দেখবে? এখনই উঠে পড়ো, ব্যবধান কমাও 🏁"),
        NotificationMessage("সময় কিন্তু ফুরাচ্ছে!", "বিসিএসের তারিখ কাছাকাছি। এখনো কি বসে বসে রিলস দেখছো? অ্যাপ খোলো, শুরু করো! 🚨"),
        NotificationMessage("অহ! কেমন আছো?", "ভালো থাকলে একটা কথা — পড়তে বসো। খারাপ থাকলেও একটা কথা — পড়া ছাড়া মন ভালো হবে না। শুরু করো! 💙"),
        NotificationMessage("বিছানায় শুয়ে?", "হাতের মোবাইলটাই এখন তোমার অস্ত্র। অ্যাপ খুলে ১০টা ম্যাথ করে ফেলো, তারপর ঘুমাও 🛌📱"),
        NotificationMessage("পড়েনি আজ?", "জানি, ক্লান্তি লাগে। কিন্তু জানো তো, বিসিএস যারা পাস করে তারা প্রতিদিন অন্তত ১ ঘণ্টা পড়ে। তুমি আজ ৫ মিনিট পারবে না? 🤨")
    )

    private val funnyMessages = listOf(
        NotificationMessage("ক্যাডার হওয়ার মন্ত্র 🧘", "ওম... ওম... বিসিএস... ওম... পড়বো... ওম... এখনই... ওম! (চোখ খুলে ফেলো, পড়া শুরু করো!)"),
        NotificationMessage("খাওয়া-দাওয়া করো?", "ভাত খাওয়ার সময় কী পড়ছো? ইতিহাস না ভূগোল? আরে পড়ার বই না — প্রশ্ন দেখো মোবাইলে! 😂📱"),
        NotificationMessage("ফ্রেন্ডস সার্কেল 👥", "তোমার বন্ধুরা কী করছে জানো? কেউ ক্যাডার হচ্ছে, আর তুমি? অ্যাপ খোলো, পড়া শুরু করো! 🎯"),
        NotificationMessage("আপনি কী খান?", "সকালে কী খান? পরোটা? আর বিসিএস প্রস্তুতি? ওটা তো খানই না! চলুন আজ থেকে শুরু করি 🍽️📚"),
        NotificationMessage("ঘুম ভাঙলো?", "ঘুম থেকে উঠে কী করলেন? সোশ্যাল মিডিয়া? ইনস্টা? আর পড়া? ওহ... ভুলেই গেছেন! মনে করিয়ে দেওয়া হলো, এখন পড়ুন 😜"),
        NotificationMessage("এক্সাম হলে কেমন হবে?", "ভেবে দেখো, এক্সাম হলে ঢুকে প্রশ্ন দেখে যদি কিছুই না পারো? সেটা যাতে না হয়, এখনই পড়া শুরু করো! 😱"),
        NotificationMessage("গণিত প্র্যাকটিস?", "গণিত মাথায় ঢোকে না? একদম ঠিক আছে। শুধু ১টা অঙ্ক করে দেখো। ১টাই! তারপর দেখবে বাকিগুলো নিজেই হবে ✨🧮"),
        NotificationMessage("ইংরেজি টেনশন?", "ভোকাবুলারি মুখস্থ হয় না? কোন সমস্যা নেই। আজকে ৫টা নতুন শব্দ শিখো। আগামীকাল আরও ৫টা। ব্যাস! 📝"),
        NotificationMessage("হঠাৎ মনে পড়লো!", "ওহ! BCS Guru আছে না! তাহলে টেনশন কীসের? অ্যাপ খোলো, প্র্যাকটিস করো, আর ক্যাডার হওয়ার পথে এগিয়ে যাও 🚀")
    )

    fun getMotivationalMessage(): NotificationMessage = motivationalMessages[Random.nextInt(motivationalMessages.size)]
    
    fun getUrgentMessage(): NotificationMessage = urgentMessages[Random.nextInt(urgentMessages.size)]

    fun getProgressMessage(): NotificationMessage = progressMessages[Random.nextInt(progressMessages.size)]

    fun getFunnyMessage(): NotificationMessage = funnyMessages[Random.nextInt(funnyMessages.size)]

    fun getQuietMessage(): NotificationMessage {
        val quietMessages = listOf(
            NotificationMessage("শেষ করার সময়? 🌙", "রাত হয়ে গেছে। একটু হালকা পড়া করে ঘুমিয়ে পড়ুন। ৫টা প্রশ্ন — তারপর বিশ্রাম 🛌"),
            NotificationMessage("ঘুমানোর আগে 📖", "আজকের শেষ পড়াটুকু করে ফেলুন। ৩টা প্রশ্ন — সহজ হবে 💤"),
            NotificationMessage("দিনশেষে রিভিশন 📝", "আজ কী কী পড়েছেন? মনে করার চেষ্টা করুন। যে টপিকগুলো ভুলেছেন, সেগুলো নোট করুন ✍️"),
            NotificationMessage("আজকের সেরা মুহূর্ত 🏆", "আজকের সেরা অর্জন কী? একটা ভালো দিক মনে করুন, কাল আরও ভালো করবেন 💪"),
            NotificationMessage("শান্ত রাত, তীক্ষ্ণ মগজ 🧠", "রাতের নীরবতা পড়ার জন্য দারুণ। এই সময়টা কাজে লাগান। ১০টা ম্যাথ — মজা হবে! 🔢"),
            NotificationMessage("গভীর রাতের টিপ्स 🌜", "ভারী পড়া না করে হালকা রিভিশন দিন। ফ্ল্যাশকার্ড দেখুন বা ৫টা শব্দার্থ শিখুন 🎯"),
            NotificationMessage("কালকের প্ল্যান তৈরি করুন 📋", "আগামীকাল কী পড়বেন? একটা ছোট প্ল্যান করে রাখুন। সকালে ঝামেলা ছাড়া শুরু করতে পারবেন ✅"),
            NotificationMessage("পড়া শেষ? 🎉", "যদি আজ পড়া শেষ করে থাকেন, তাহলে দারুণ! আর যদি না করেন, ২ মিনিট — ১টা প্রশ্ন। তারপর ঘুমান 😊"),
            NotificationMessage("চোখ বন্ধ করুন 👁️", "একটু চোখ বন্ধ করে ভাবুন — বিসিএস পাস করে কী করবেন? সেই স্বপ্নটাই আজকের পড়ার শক্তি ✨"),
            NotificationMessage("অভ্যাস গড়ে তোলা 🌱", "প্রতিদিন অল্প অল্প পড়ার অভ্যাসই বড় পরিবর্তন আনে। আজকের ছোট পদক্ষেপই আগামীর বড় সাফল্য 🌟")
        )
        return quietMessages[Random.nextInt(quietMessages.size)]
    }
}
