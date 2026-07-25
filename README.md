# BCS-Guru 🚀

> **Master Your Competitive Exams with Smart, Gamified Learning**

Preparing for BCS, NTRCA, Bank, and competitive recruitment exams doesn't have to feel overwhelming. **BCS-Guru** turns intense study routines into an engaging, goal-driven journey designed to keep you motivated, focused, and exam-ready.

---

🚧 **Source code will be available soon!** 🚧

Thank you for your interest in **BCS-Guru**. The codebase is currently being finalized, cleaned, and documented before the official public release.

---

## 🌟 Features at a Glance

* 🎮 **Gamified Learning Experience:** Earn XP, track daily streaks, and level up as you complete problem sets.
* ⚡ **Smart Weakness Recovery (দুর্বলতা নিরাময়):** Automatically identifies low-accuracy topics and generates targeted **Sprint (10)** drills and **Mastery** modules to fix gaps fast.
* 📊 **Deep Performance Analytics:** Track overall accuracy, subject-wise progression, daily reading goals, and a 7-day activity visualizer.
* 📚 **Extensive Question Bank:** Access thousands of categorised questions with instant answer verification and detailed explanations (*ব্যাখ্যা*).
* 🔍 **Integrated Context Search:** Built-in web search helper to look up background details without leaving the exam workflow.

---

## 📅 Roadmap & What's Coming

* [ ] Full mobile application source code
* [ ] Detailed installation & environment setup guide
* [ ] Database schema & API endpoint documentation
* [ ] Contribution guidelines and issue templates

**Full Changelog**: https://github.com/isr-offline/BCS-Guru/commits/bcsguru

---

## 🔍 BCS Guru — সম্পূর্ণ স্বচ্ছতা ও গোপনীয়তা রিপোর্ট

**অ্যাপ:** BCS Guru v1.0  
**প্যাকেজ:** `isr.offlineproject.bcsguru`  
**লাইসেন্স:** GNU General Public License v3.0  
**সোর্স:** [github.com/isr-offline/BCS-Guru](https://github.com/isr-offline/BCS-Guru)

---

### 1. ইন্টারনেট ব্যবহারের সম্পূর্ণ তালিকা

| ফাইল | কী করে | কখন চালু হয় |
|---|---|---|
| `AppUpdateChecker.kt` | `version.json` চেক করে (GitHub raw URL) | শুধুমাত্র ব্যবহারকারী **Settings → আপডেট চেক করুন** ক্লিক করলে |
| `AppUpdateChecker.kt` | নতুন APK ডাউনলোড করে | শুধুমাত্র ব্যবহারকারী **ডাউনলোড ও ইন্সটল** বাটনে ক্লিক করলে |
| `MultiplayerManager.kt` | লোকাল Wi-Fi Direct মাল্টিপ্লেয়ার | শুধুমাত্র ব্যবহারকারী মাল্টিপ্লেয়ার মোড চালু করলে |
| `DeviceBroadcaster.kt` | UDP লোকাল ব্রডকাস্ট (পেয়ারিং) | শুধুমাত্র অ্যাডমিন প্যানেলে পেয়ারিং কোড ব্রডকাস্ট করলে |

**➡ অ্যাপ স্বয়ংক্রিয়ভাবে কোনো ইন্টারনেট সংযোগ তৈরি করে না।**  
সব নেটওয়ার্ক অ্যাক্সেস ব্যবহারকারীর **স্পষ্ট অনুমতি ও ক্লিক** ছাড়া ঘটে না।

---

### 2. তৃতীয়-পক্ষ SDK ও নির্ভরতা

| লাইব্রেরি | সংস্করণ | নেটওয়ার্ক অ্যাক্সেস? | টেলিমেট্রি? |
|---|---|---|---|
| **AndroidX Compose** (UI framework) | 2024.06.00 | ❌ না | ❌ না |
| **AndroidX Lifecycle** | 2.6.1 | ❌ না | ❌ না |
| **AndroidX Navigation** | 2.8.5 | ❌ না | ❌ না |
| **AndroidX WorkManager** | 2.9.0 | ❌ না | ❌ না |
| **AndroidX Camera** | 1.3.4 | ❌ না | ❌ না |
| **MLKit Barcode Scanning** | 17.2.0 | ❌ না | ❌ না (অফলাইন অন-ডিভাইস প্রসেসিং) |
| **ZXing Core** | 3.5.3 | ❌ না | ❌ না |
| **Gson** (JSON parsing) | 2.10.1 | ❌ না | ❌ না |
| **LaTeX Renderer** | 1.0.3 | ❌ না | ❌ না |

**➡ কোনো Firebase, Crashlytics, Analytics, Sentry, বা অন্য টেলিমেট্রি SDK নেই।**  
**➡ কোনো Ads SDK (AdMob, Facebook Audience Network) নেই।**  
**➡ জিরো থার্ড-পার্টি নেটওয়ার্ক লাইব্রেরি (OkHttp, Retrofit, Ktor) নেই।**

---

### 3. ডিক্লেয়ারড পারমিশনের বিশ্লেষণ

| পারমিশন | কী জন্য | প্রয়োজনীয়? |
|---|---|---|
| `INTERNET` | অ্যাপ আপডেট চেক (অপ্ট-ইন) | ✅ হ্যাঁ (শুধুমাত্র ইউজার ক্লিকে) |
| `ACCESS_NETWORK_STATE` | মাল্টিপ্লেয়ারের জন্য লোকাল নেটওয়ার্ক চেক | ✅ হ্যাঁ |
| `ACCESS_WIFI_STATE` | লোকাল IP ঠিকানা বের করা | ✅ মাল্টিপ্লেয়ারের জন্য |
| `CHANGE_WIFI_STATE` | Wi-Fi Direct-এর জন্য | ✅ মাল্টিপ্লেয়ারের জন্য |
| `CHANGE_WIFI_MULTICAST_STATE` | UDP ব্রডকাস্টের জন্য | ✅ মাল্টিপ্লেয়ারের জন্য |
| `ACCESS_FINE_LOCATION` | Wi-Fi স্ক্যানিং-এর জন্য (Android 12-এ প্রয়োজন) | ❌ **বর্তমানে ব্যবহার হচ্ছে না। অপসারণযোগ্য।** |
| `ACCESS_COARSE_LOCATION` | Wi-Fi স্ক্যানিং-এর জন্য | ❌ **বর্তমানে ব্যবহার হচ্ছে না। অপসারণযোগ্য।** |
| `NEARBY_WIFI_DEVICES` | Android 13+ এ Wi-Fi পিয়ার ডিসকভারি | ✅ মাল্টিপ্লেয়ারের জন্য |
| `CAMERA` | QR কোড স্ক্যান + প্রোফাইল ছবি তোলা | ✅ ইউজার স্পষ্ট অনুমতি দিলেই |
| `WAKE_LOCK` | নোটিফিকেশন রুটিন | ✅ |
| `POST_NOTIFICATIONS` | Android 13+ নোটিফিকেশন | ✅ |
| `RECEIVE_BOOT_COMPLETED` | রিবুটের পর নোটিফিকেশন পুনরায় চালু | ✅ |
| `SCHEDULE_EXACT_ALARM` | নির্দিষ্ট সময়ে নোটিফিকেশন | ✅ |

**➡ `ACCESS_FINE_LOCATION` ও `ACCESS_COARSE_LOCATION` — এগুলো বর্তমানে কোথাও ব্যবহার হচ্ছে না।**
এগুলো শুধুমাত্র ডিক্লেয়ার করা আছে কারণ Android 12-এর পূর্বে Wi-Fi স্ক্যানিং-এর জন্য লোকেশন পারমিশন প্রয়োজন ছিল। **নিরাপদে সরানো যাবে** — নতুন Android 13+ এ `NEARBY_WIFI_DEVICES` পারমিশন যথেষ্ট।

---

### 4. ইউজার ডেটা স্টোরেজ

সমস্ত ডেটা **শুধুমাত্র ডিভাইসের লোকাল স্টোরেজে** সংরক্ষিত। কোনো সার্ভার বা ক্লাউডে ডেটা পাঠানো হয় না।

| ফাইল/স্টোরেজ | কি সংরক্ষণ করে | ম্যানুয়ালি ডিলিট করা যায়? |
|---|---|---|
| `results.json` | পরীক্ষার ইতিহাস (স্কোর, সঠিক/ভুল সংখ্যা) | ✅ Settings → ডেটাবেজ কন্ট্রোল |
| `profile.json` | ব্যবহারকারীর নাম, শিরোনাম, XP, অবতার | ✅ প্রোফাইল এডিট |
| `settings.json` | রিমাইন্ডার সময়, ডার্ক মোড, ভাষা | ✅ Settings |
| `saved_questions.json` | বুকমার্ক করা প্রশ্নের আইডি | ✅ |
| `completed_syllabus.json` | সম্পন্ন সিলেবাস টপিক | ✅ |
| `bcs_guru_seeded.db` | সমস্ত প্রশ্ন (SQLite) | ✅ রি-মাইগ্রেট করলে |
| SharedPreferences | ট্যুর স্টেট, মাইগ্রেশন স্টেট, র্যাঙ্ক | ❌ শুধুমাত্র অ্যাপ ডেটা ক্লিয়ার |

**➡ ❌ কোনো ইউজার ডেটা ইন্টারনেটে পাঠানো হয় না।**  
**➡ ❌ কোনো শনাক্তকারী (IMEI, Android ID, MAC ঠিকানা) সংগ্রহ বা প্রেরণ করা হয় না।**  
**➡ ❌ কোনো কুকি, ট্র্যাকার, বা ফিঙ্গারপ্রিন্টিং নেই।**

---

### 5. ক্যামেরা ব্যবহার

| কোথায় | কী জন্য | 
|---|---|
| `MultiplayerSetupScreen.kt` | QR কোড স্ক্যান করে প্রতিপক্ষের সাথে সংযোগ স্থাপন |
| `ProfileScreen.kt` | প্রোফাইল ছবি তোলার জন্য (অপ্ট-ইন) |
| `Components.kt` (OfflineImage) | গ্যালারি থেকে ছবি পড়ার জন্য (ContentResolver) |

ক্যামেরা শুধুমাত্র ব্যবহারকারীর স্পষ্ট ক্লিক/অনুমতি ছাড়া চালু হয় না।

---

### 6. মাল্টিপ্লেয়ার নেটওয়ার্কিং

মাল্টিপ্লেয়ার মোড **শুধুমাত্র লোকাল Wi-Fi নেটওয়ার্কে** কাজ করে:

```
Device A (Host)  ←→  লোকাল Wi-Fi ←→  Device B (Client)
```

- `ServerSocket` (TCP) → শুধুমাত্র লোকাল পোর্টে শোনে
- `NsdManager` → শুধুমাত্র লোকাল Wi-Fi তে DNS-SD ডিসকভারি
- `DatagramSocket` → শুধুমাত্র লোকাল নেটওয়ার্কে UDP ব্রডকাস্ট
- **❌ কোনো ডেটা ইন্টারনেটে বা তৃতীয়-পক্ষ সার্ভারে যায় না**

---

### 7. অ্যাপ আপডেট মেকানিজম

`AppUpdateChecker.kt` GitHub-এ হোস্ট করা `version.json` ফাইল চেক করে:

```json
{
  "versionCode": 2,
  "versionName": "1.1.0",
  "downloadUrl": "https://github.com/.../app-release.apk",
  "releaseNotes": "..."
}
```

- ✅ ব্যবহারকারীর **স্পষ্ট ক্লিক** ছাড়া কোনো HTTP রিকোয়েস্ট হয় না
- ✅ ডিফল্ট URL সম্পূর্ণ ওপেন সোর্স (GitHub)
- ✅ ইন্টারনেট না থাকলে শুধু "No internet connection" দেখায় — কোনো ক্র্যাশ নয়
- ✅ ডাউনলোড করা APK শুধুমাত্র `cacheDir`-এ সংরক্ষিত হয় (Android স্বয়ংক্রিয়ভাবে মুছে দেয়)

---

### 📋 সারসংক্ষেপ (Executive Summary)

| বিষয় | স্ট্যাটাস |
|---|---|
| **ইন্টারনেট সংযোগ** | 🟢 শুধুমাত্র ইউজার অনুমতিতে (অপ্ট-ইন আপডেট চেক) |
| **টেলিমেট্রি/অ্যানালিটিক্স** | 🟢 **শূন্য** — কোনো Firebase, Crashlytics, বা অন্য SDK নেই |
| **তৃতীয়-পক্ষ ট্র্যাকিং** | 🟢 **শূন্য** — কোনো বিজ্ঞাপন, ট্র্যাকার, বা আইডি কালেকশন নেই |
| **ব্যক্তিগত ডেটা সংগ্রহ** | 🟢 **শূন্য** — সব ডেটা লোকাল, কোনো সার্ভারে যায় না |
| **লোকেশন অ্যাক্সেস** | 🟡 `ACCESS_FINE_LOCATION` ডিক্লেয়ার করা থাকলেও ব্যবহার হচ্ছে না (নিরাপদে সরানো যাবে) |
| **Wi-Fi/নেটওয়ার্ক পারমিশন** | 🟢 শুধুমাত্র লোকাল মাল্টিপ্লেয়ারের জন্য প্রয়োজনীয় |
| **ওপেন সোর্স** | 🟢 GPLv3 — সম্পূর্ণ সোর্স কোড পাবলিক |
| **অ্যাপ রিভিউ/ইন-অ্যাপ পারচেজ** | 🟢 **শূন্য** — কোনো IAP, সাবস্ক্রিপশন, বা মাইক্রোট্রানজেকশন নেই |

**➡ এই অ্যাপটি ৯৯.৯৯% অফলাইন, টেলিমেট্রি-মুক্ত, এবং সম্পূর্ণ ওপেন সোর্স।**  
**➡ ব্যবহারকারীর স্পষ্ট অনুমতি ছাড়া কোনো ডেটা ডিভাইসের বাইরে যায় না।**

---

## ⭐️ Stay Updated

Please **star this repository** to receive notifications when the initial release drops! If you have suggestions or feedback, feel free to open an issue.

---

**Status:** Under Active Development 🛠️
