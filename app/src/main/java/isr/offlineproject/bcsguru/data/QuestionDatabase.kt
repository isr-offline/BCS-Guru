package isr.offlineproject.bcsguru.data

import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import isr.offlineproject.bcsguru.model.Question
import java.io.File

/**
 * SQLite-backed persistent storage for questions.
 * Uses Android SDK's built-in SQLiteOpenHelper — no annotation processing needed.
 * A pre-seeded database is shipped in assets and copied on first launch.
 */
class QuestionDatabase private constructor(private val appContext: Context) :
    SQLiteOpenHelper(appContext, DB_NAME, null, DB_VERSION) {

    companion object {
        /**
         * Parse a JSON array string like ["A","B","C","D"] to a Kotlin list.
         * Uses Android's built-in org.json.JSONArray — no Gson/reflection needed.
         * ~5x faster than Gson for this pattern.
         */
        private fun parseOptionsJson(json: String): List<String> {
            return try {
                val arr = org.json.JSONArray(json)
                (0 until arr.length()).map { arr.optString(it, "") }
            } catch (e: Exception) {
                emptyList()
            }
        }

        /**
         * Serialize a Kotlin list to a JSON array string.
         * Uses Android's built-in org.json.JSONArray — no Gson/reflection needed.
         */
        private fun optionsToJson(options: List<String>): String {
            val arr = org.json.JSONArray()
            for (opt in options) {
                arr.put(opt)
            }
            return arr.toString()
        }
        private const val DB_NAME = "bcs_guru_questions.db"
        private const val DB_VERSION = 8
        private const val MIGRATION_V5_ASSET = "migration_v5.sql"
        private const val MIGRATION_V6_ASSET = "migration_v6.sql"
        private const val PREFS_NAME = "bcs_guru_prefs"
        private const val PREF_SEED_VERSION = "bcs_guru_seeded_version"
        private const val CURRENT_SEED_VERSION = 13
    private const val TABLE = "questions"
    private const val USER_TABLE = "user_questions"
    private const val FTS_TABLE = "questions_fts"
    private const val METADATA_TABLE = "db_metadata"
    private const val ASSET_DB_NAME = "bcs_guru_seeded.db"
    private const val ASSET_DB_GZ_NAME = "bcs_guru_seeded.db.gz"

        @Volatile
        private var INSTANCE: QuestionDatabase? = null

        /**
         * Close and release the database instance so it can be re-created from scratch.
         * Used by fullDatabaseReset() to ensure the pre-seeded DB is re-copied from assets.
         */
        fun closeInstance() {
            INSTANCE?.close()
            INSTANCE = null
        }

        /**
         * Rebuild the database from the pre-seeded asset.
         * 1. Closes the existing instance
         * 2. Deletes the old DB files
         * 3. Re-copies the pre-seeded DB from assets
         * FTS table will be rebuilt on next getInstance() call via ensureFtsReady().
         */
        fun rebuildFromAssets(context: Context) {
            closeInstance()
            val dbFile = context.getDatabasePath(DB_NAME)
            if (dbFile.exists()) dbFile.delete()
            File(dbFile.absolutePath + "-wal").delete()
            File(dbFile.absolutePath + "-shm").delete()
            // Re-copy the pre-seeded DB from assets
            ensureDatabaseReady(context)
        }

        fun getInstance(context: Context): QuestionDatabase {
            return INSTANCE ?: synchronized(this) {
                // Copy the pre-seeded DB from assets on first launch
                ensureDatabaseReady(context)
                val instance = QuestionDatabase(context.applicationContext)
                // Ensure FTS table exists (pre-seeded DB doesn't include it)
                instance.ensureFtsReady()
                INSTANCE = instance
                instance
            }
        }

        private fun ensureDatabaseReady(context: Context) {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val currentSeed = prefs.getInt(PREF_SEED_VERSION, 0)
            val dbFile = context.getDatabasePath(DB_NAME)
            if (!dbFile.exists() || currentSeed < CURRENT_SEED_VERSION) {
                dbFile.parentFile?.mkdirs()
                if (dbFile.exists()) dbFile.delete()
                File(dbFile.absolutePath + "-wal").delete()
                File(dbFile.absolutePath + "-shm").delete()
                File(dbFile.absolutePath + "-journal").delete()
                try {
                    val bufSize = 64 * 1024
                    val copiedFromGz = try {
                        context.assets.open(ASSET_DB_GZ_NAME).use { raw ->
                            java.util.zip.GZIPInputStream(java.io.BufferedInputStream(raw, bufSize), bufSize).use { gzIn ->
                                java.io.BufferedOutputStream(dbFile.outputStream(), bufSize).use { out ->
                                    gzIn.copyTo(out, bufSize)
                                }
                            }
                        }
                        true
                    } catch (_: java.io.FileNotFoundException) {
                        false
                    }
                    if (!copiedFromGz) {
                        context.assets.open(ASSET_DB_NAME).use { input ->
                            java.io.BufferedOutputStream(dbFile.outputStream(), bufSize).use { output ->
                                input.copyTo(output, bufSize)
                            }
                        }
                    }
                    prefs.edit().putInt(PREF_SEED_VERSION, CURRENT_SEED_VERSION).apply()
                } catch (e: Exception) {
                    // Fallback: the database will be created from scratch
                    e.printStackTrace()
                }
            }
        }
    }

    /**
     * Execute a semicolon-terminated SQL script bundled in assets, statement by statement.
     * Used by one-time data migrations whose statements are idempotent/guarded so they
     * only take effect on databases that still carry the pre-fix data.
     *
     * The splitter is quote-aware: question texts contain semicolons (e.g. "Pamela; or,
     * Virtue Rewarded"), so ';' inside single-quoted strings must not end a statement.
     */
    private fun applyMigrationSql(db: SQLiteDatabase, assetName: String) {
        try {
            val script = appContext.assets.open(assetName).use { it.bufferedReader().readText() }
            val sb = StringBuilder()
            var inString = false
            var i = 0
            while (i < script.length) {
                val c = script[i]
                sb.append(c)
                if (c == '\'') {
                    if (inString && i + 1 < script.length && script[i + 1] == '\'') {
                        sb.append('\'') // escaped quote ('') inside a string literal
                        i++
                    } else {
                        inString = !inString
                    }
                } else if (c == ';' && !inString) {
                    val stmt = sb.toString().trim()
                    if (stmt.length > 1) {
                        try {
                            db.execSQL(stmt)
                        } catch (e: Exception) {
                            // A guarded statement that matches nothing is fine; keep going.
                            e.printStackTrace()
                        }
                    }
                    sb.setLength(0)
                }
                i++
            }
        } catch (e: Exception) {
            // Migration asset missing: log and continue so the app never hard-fails.
            e.printStackTrace()
        }
    }

    private fun ensureFtsReady() {
        val db = writableDatabase
        // Ensure user_questions table exists even on pre-seeded databases
        createUserQuestionsTable(db)
        // Check if FTS table exists
        val cursor = db.rawQuery(
            "SELECT name FROM sqlite_master WHERE type='table' AND name=?",
            arrayOf(FTS_TABLE)
        )
        val exists = cursor.use { it.moveToFirst() }
        if (!exists) {
            createFtsTable(db)
            rebuildFtsIndex(db)
        }
    }

    override fun onCreate(db: SQLiteDatabase) {
        // Fallback: only called if the pre-seeded DB couldn't be copied
        db.execSQL("""
            CREATE TABLE $TABLE (
                id TEXT PRIMARY KEY,
                question TEXT NOT NULL,
                options_json TEXT NOT NULL,
                correct_answer INTEGER NOT NULL,
                explanation TEXT,
                subject TEXT NOT NULL,
                difficulty TEXT NOT NULL,
                category TEXT,
                subcategory TEXT,
                topic TEXT,
                importance TEXT,
                exam_name TEXT,
                exam_date TEXT,
                question_img TEXT,
                opt1_img TEXT,
                opt2_img TEXT,
                opt3_img TEXT,
                opt4_img TEXT,
                explanation_img TEXT
            )
        """)
        db.execSQL("CREATE INDEX idx_subject ON $TABLE(subject)")
        db.execSQL("CREATE INDEX idx_category_exam ON $TABLE(category, exam_name)")
        db.execSQL("CREATE INDEX idx_subject_topic ON $TABLE(subject, topic)")
        db.execSQL("CREATE INDEX idx_topic ON $TABLE(topic)")
        createUserQuestionsTable(db)
        createFtsTable(db)
        createAndSeedMetadataTable(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            // v1 → v2: Add FTS4 table (keep existing data)
            createFtsTable(db)
            // Re-populate FTS index from existing questions
            rebuildFtsIndex(db)
        }
        if (oldVersion < 3) {
            // v2 → v3: Migrate .png image paths to .webp (files were bulk-converted)
            db.execSQL("UPDATE $TABLE SET question_img = REPLACE(question_img, '.png', '.webp') WHERE question_img LIKE '%.png'")
            db.execSQL("UPDATE $TABLE SET opt1_img = REPLACE(opt1_img, '.png', '.webp') WHERE opt1_img LIKE '%.png'")
            db.execSQL("UPDATE $TABLE SET opt2_img = REPLACE(opt2_img, '.png', '.webp') WHERE opt2_img LIKE '%.png'")
            db.execSQL("UPDATE $TABLE SET opt3_img = REPLACE(opt3_img, '.png', '.webp') WHERE opt3_img LIKE '%.png'")
        }
        // Ensure user_questions table exists after upgrade
        if (oldVersion < 4) {
            createUserQuestionsTable(db)
        }
        if (oldVersion < 5) {
            // v4 → v5: Fix misplaced English Literature writer topics.
            // The seeded DB shipped with whole author packs under the wrong writer
            // topic (e.g. Ted Hughes questions under 'Charlotte Brontë'), duplicated
            // packs, and Bengali 2G tech questions under 'G.B. Shaw'/'H.G. Wells'.
            // The guarded SQL replays the exact same relabels/deletes that were
            // applied to the bundled bcs_guru_seeded.db so existing installs
            // converge to the fixed dataset without a full reseed.
            applyMigrationSql(db, MIGRATION_V5_ASSET)
            // Delete statements above invalidate FTS docids — rebuild the index.
            try {
                createFtsTable(db)
            } catch (e: Exception) {
                // Table already exists (v2+ installs) — safe to ignore.
            }
            rebuildFtsIndex(db)
        }
        if (oldVersion < 6) {
            // v5 → v6: Full reseed with updated Bangla and Bangladesh Affairs questions
            try {
                createFtsTable(db)
            } catch (e: Exception) {
                // Table already exists
            }
            rebuildFtsIndex(db)
        }
        if (oldVersion < 7) {
            // v6 → v7: 50th BCS q95 stored its square as a plain following digit
            // (option "x2", explanation "x2=(0.5)2=0.25"), so it rendered as the
            // literal text "x2" instead of x². The guarded SQL rewrites the row as
            // LaTeX; on databases that already carry the fixed data (fresh installs
            // copy the fixed bundled asset) the guard matches nothing. The FTS
            // index only covers the question column, which this fix leaves alone,
            // so no rebuild is needed.
            applyMigrationSql(db, MIGRATION_V6_ASSET)
        }
        if (oldVersion < 8) {
            createAndSeedMetadataTable(db)
        }
    }

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.setForeignKeyConstraintsEnabled(true)
    }

    /**
     * Create the user_questions table for CSV-imported questions.
     * Separate from the main questions table — user data never modifies the original DB.
     */
    private fun createUserQuestionsTable(db: SQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS $USER_TABLE (
                id TEXT PRIMARY KEY,
                question TEXT NOT NULL,
                options_json TEXT NOT NULL,
                correct_answer INTEGER NOT NULL,
                explanation TEXT,
                subject TEXT NOT NULL DEFAULT 'ব্যবহারকারীর প্রশ্ন',
                difficulty TEXT NOT NULL DEFAULT 'Medium',
                category TEXT DEFAULT 'ব্যবহারকারী',
                subcategory TEXT,
                topic TEXT,
                importance TEXT,
                exam_name TEXT,
                exam_date TEXT,
                question_img TEXT,
                opt1_img TEXT,
                opt2_img TEXT,
                opt3_img TEXT,
                opt4_img TEXT,
                explanation_img TEXT,
                imported_at TEXT NOT NULL DEFAULT (datetime('now','localtime'))
            )
        """)
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_user_subject ON $USER_TABLE(subject)")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_user_topic ON $USER_TABLE(topic)")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_user_category ON $USER_TABLE(category)")
    }

    /**
     * Create and populate the [METADATA_TABLE] table with database copyright and
     * licensing metadata (© isroffline).
     */
    private fun createAndSeedMetadataTable(db: SQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS $METADATA_TABLE (
                key TEXT PRIMARY KEY,
                value TEXT NOT NULL
            )
        """)
        val entries = listOf(
            "copyright" to "Copyright © isroffline. All rights reserved.",
            "copyright_owner" to "isroffline",
            "database_license" to "Personal in-app study only; full or bulk database distribution prohibited; specific questions, notes, or study excerpts may be shared separately for non-commercial educational discussion.",
            "app_license" to "GNU GPL v3.0",
            "contact_email" to "isroffline@proton.me",
            "repository" to "https://github.com/isr-offline/BCS-Guru",
            "ai_reuse_allowed" to "false",
            "ai_tdm_reservation" to "reserved",
            "ai_robots_directive" to "noai, noimageai, noarchive, noindex, nosnippet",
            "spawning_ai_opt_out" to "true",
            "embedding_indexing_allowed" to "false",
            "llm_distillation_allowed" to "false",
            "rag_indexing_allowed" to "false",
            "eu_tdm_opt_out" to "Article 4(3) Directive (EU) 2019/790 — Text and Data Mining Rights Reserved by isroffline",
            "prohibited_agents" to "GPTBot, CCBot, ClaudeBot, Anthropic-AI, Google-Extended, Bytespider, Amazonbot, Meta-ExternalAgent, PerplexityBot, OAI-SearchBot, Applebot-Extended",
            "ai_resistive_notice" to "NOAI / NOIMAGEAI / TDM RESERVED — Copyright © isroffline. Automated scraping, LLM training, RAG indexing, embedding extraction, and synthetic distillation are strictly prohibited.",
            "ai_training_policy" to "noai, noimageai — Use of this database, questions, explanations, or dictionary entries for AI/LLM training, fine-tuning, RAG indexing, synthetic dataset generation, or automated reuse is strictly prohibited without prior written permission from isroffline."
        )
        val stmt = db.compileStatement("INSERT OR REPLACE INTO $METADATA_TABLE (key, value) VALUES (?, ?)")
        for ((k, v) in entries) {
            stmt.clearBindings()
            stmt.bindString(1, k)
            stmt.bindString(2, v)
            stmt.executeInsert()
        }
    }

    fun getDatabaseMetadata(): Map<String, String> {
        val result = linkedMapOf<String, String>()
        try {
            readableDatabase.rawQuery("SELECT key, value FROM $METADATA_TABLE ORDER BY key", null).use { cursor ->
                while (cursor.moveToNext()) {
                    result[cursor.getString(0)] = cursor.getString(1)
                }
            }
        } catch (_: Throwable) {}
        return result
    }

    // ── User Questions (CSV Import) ──

    /**
     * Insert imported CSV questions into the user_questions table.
     * Uses INSERT OR REPLACE to handle duplicates by ID.
     */
    fun insertUserQuestions(questions: List<Question>) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            val stmt = db.compileStatement("""
                INSERT OR REPLACE INTO $USER_TABLE (
                    id, question, options_json, correct_answer, explanation,
                    subject, difficulty, category, subcategory, topic, importance,
                    exam_name, exam_date, question_img, opt1_img, opt2_img, opt3_img, opt4_img, explanation_img
                ) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)
            """)
            for (q in questions) {
                stmt.clearBindings()
                stmt.bindString(1, q.id)
                stmt.bindString(2, q.question)
                stmt.bindString(3, optionsToJson(q.options))
                stmt.bindLong(4, q.correctAnswer.toLong())
                bindStringOrNull(stmt, 5, q.explanation)
                stmt.bindString(6, q.subject)
                stmt.bindString(7, q.difficulty)
                bindStringOrNull(stmt, 8, q.category)
                bindStringOrNull(stmt, 9, q.subcategory)
                bindStringOrNull(stmt, 10, q.topic)
                bindStringOrNull(stmt, 11, q.importance)
                bindStringOrNull(stmt, 12, q.examName)
                bindStringOrNull(stmt, 13, q.examDate)
                bindStringOrNull(stmt, 14, q.questionImg)
                bindStringOrNull(stmt, 15, q.opt1Img)
                bindStringOrNull(stmt, 16, q.opt2Img)
                bindStringOrNull(stmt, 17, q.opt3Img)
                bindStringOrNull(stmt, 18, q.opt4Img)
                bindStringOrNull(stmt, 19, q.explanationImg)
                stmt.executeInsert()
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    /**
     * Get all user-imported questions.
     */
    fun getUserQuestions(): List<Question> {
        val db = readableDatabase
        val cursor = db.rawQuery("SELECT * FROM $USER_TABLE ORDER BY imported_at DESC", null)
        return cursorToQuestions(cursor)
    }

    /**
     * Count user questions.
     */
    fun countUserQuestions(): Int {
        val db = readableDatabase
        return db.rawQuery("SELECT COUNT(*) FROM $USER_TABLE", null).use { cursor ->
            cursor.moveToFirst()
            cursor.getInt(0)
        }
    }

    /**
     * Get user questions by subject (for syllabus/question-bank integration).
     */
    fun getUserQuestionsBySubject(subject: String): List<Question> {
        val db = readableDatabase
        val cursor = db.rawQuery("SELECT * FROM $USER_TABLE WHERE subject = ? ORDER BY imported_at DESC", arrayOf(subject))
        return cursorToQuestions(cursor)
    }

    /**
     * Delete a user question by ID.
     */
    fun deleteUserQuestion(id: String) {
        val db = writableDatabase
        db.execSQL("DELETE FROM $USER_TABLE WHERE id = ?", arrayOf(id))
    }

    /**
     * Delete all user-imported questions from the user_questions table.
     */
    fun deleteAllUserQuestions() {
        val db = writableDatabase
        db.execSQL("DELETE FROM $USER_TABLE")
    }

    /**
     * Get distinct subjects from user questions (for category browsing).
     */
    fun getUserQuestionSubjects(): List<String> {
        val db = readableDatabase
        return db.rawQuery("SELECT DISTINCT subject FROM $USER_TABLE ORDER BY subject", null).use { cursor ->
            val result = mutableListOf<String>()
            while (cursor.moveToNext()) { result.add(cursor.getString(0)) }
            result
        }
    }

    private fun createFtsTable(db: SQLiteDatabase) {
        db.execSQL("""
            CREATE VIRTUAL TABLE $FTS_TABLE USING fts4(
                question,
                search_text,
                tokenize=unicode61 'remove_diacritics=1'
            )
        """)
    }

    /**
     * Normalize Bangla text for FTS search_text column.
     * Converts dirgho vowels to hrossho, handles compound letters.
     */
    private fun normalizeForFts(text: String): String {
        return text
            .replace("\u09af\u09bc", "\u09df") // য + nuqta -> য়
            .replace("\u09b0\u09bc", "\u09dc") // র + nuqta -> ড়
            .replace("\u09a2\u09bc", "\u09dd") // ঢ + nuqta -> ঢ়
            .replace("\u09ac\u09bc", "\u09df") // ব + nuqta -> য়
            .replace("ী", "ি") // Dirgho-I -> Hrossho-I
            .replace("ূ", "ু") // Dirgho-U -> Hrossho-U
            .replace("ৗ", "ও") // Dirgho-O -> O
            .trim()
    }

    fun hasData(): Boolean {
        val db = readableDatabase
        return db.rawQuery("SELECT 1 FROM $TABLE LIMIT 1", null).use { cursor ->
            cursor.moveToFirst()
        }
    }

    /**
     * Query PRAGMA user_version to get the schema version stored in the DB file.
     * This reflects what version the database file actually is (set by SQLiteOpenHelper's onUpgrade).
     */
    fun getUserVersion(): Int {
        val db = readableDatabase
        return db.rawQuery("PRAGMA user_version", null).use { cursor ->
            cursor.moveToFirst()
            cursor.getInt(0)
        }
    }

    fun count(): Int {
        val db = readableDatabase
        val mainCount = db.rawQuery("SELECT COUNT(*) FROM $TABLE", null).use { cursor ->
            cursor.moveToFirst()
            cursor.getInt(0)
        }
        val userCount = countUserQuestions()
        return mainCount + userCount
    }

    // ── Basic Queries ──

    fun getAllQuestions(): List<Question> {
        val db = readableDatabase
        val cursor1 = db.rawQuery("SELECT * FROM $TABLE", null)
        val list1 = cursorToQuestions(cursor1)
        val userList = getUserQuestions()
        return if (userList.isEmpty()) list1 else (list1 + userList).distinctBy { it.id }
    }

    fun getQuestionById(id: String): Question? {
        val db = readableDatabase
        val cursor1 = db.rawQuery("SELECT * FROM $TABLE WHERE id = ?", arrayOf(id))
        val mainQ = cursorToQuestions(cursor1).firstOrNull()
        if (mainQ != null) return mainQ
        val cursor2 = db.rawQuery("SELECT * FROM $USER_TABLE WHERE id = ?", arrayOf(id))
        return cursorToQuestions(cursor2).firstOrNull()
    }

    fun getQuestionsByIds(ids: Collection<String>): List<Question> {
        if (ids.isEmpty()) return emptyList()
        val placeholders = ids.joinToString(",") { "?" }
        val db = readableDatabase
        val cursor1 = db.rawQuery("SELECT * FROM $TABLE WHERE id IN ($placeholders)", ids.toTypedArray())
        val list1 = cursorToQuestions(cursor1)
        val cursor2 = db.rawQuery("SELECT * FROM $USER_TABLE WHERE id IN ($placeholders)", ids.toTypedArray())
        val list2 = cursorToQuestions(cursor2)
        return (list1 + list2).distinctBy { it.id }
    }

    // ── Count Queries ──

    fun countBySubject(subject: String): Int {
        val db = readableDatabase
        val count1 = db.rawQuery("SELECT COUNT(*) FROM $TABLE WHERE subject = ?", arrayOf(subject)).use { cursor ->
            cursor.moveToFirst()
            cursor.getInt(0)
        }
        val count2 = db.rawQuery("SELECT COUNT(*) FROM $USER_TABLE WHERE subject = ?", arrayOf(subject)).use { cursor ->
            cursor.moveToFirst()
            cursor.getInt(0)
        }
        return count1 + count2
    }

    fun countBySubjectAndTopic(subject: String, topic: String): Int {
        val db = readableDatabase
        val count1 = db.rawQuery("SELECT COUNT(*) FROM $TABLE WHERE subject = ? AND topic = ?", arrayOf(subject, topic)).use { cursor ->
            cursor.moveToFirst()
            cursor.getInt(0)
        }
        val count2 = db.rawQuery("SELECT COUNT(*) FROM $USER_TABLE WHERE subject = ? AND topic = ?", arrayOf(subject, topic)).use { cursor ->
            cursor.moveToFirst()
            cursor.getInt(0)
        }
        return count1 + count2
    }

    fun countByCategoryAndExamName(category: String, examName: String): Int {
        val db = readableDatabase
        val count1 = db.rawQuery("SELECT COUNT(*) FROM $TABLE WHERE category = ? AND exam_name = ?", arrayOf(category, examName)).use { cursor ->
            cursor.moveToFirst()
            cursor.getInt(0)
        }
        val count2 = db.rawQuery("SELECT COUNT(*) FROM $USER_TABLE WHERE category = ? AND exam_name = ?", arrayOf(category, examName)).use { cursor ->
            cursor.moveToFirst()
            cursor.getInt(0)
        }
        return count1 + count2
    }

    /** Total questions in a category (bank), e.g. "BCS" / "প্রাইমারি" / "এনটিআরসিএ". */
    fun countByCategory(category: String): Int {
        val db = readableDatabase
        val count1 = db.rawQuery("SELECT COUNT(*) FROM $TABLE WHERE category = ?", arrayOf(category)).use { cursor ->
            cursor.moveToFirst()
            cursor.getInt(0)
        }
        val count2 = db.rawQuery("SELECT COUNT(*) FROM $USER_TABLE WHERE category = ?", arrayOf(category)).use { cursor ->
            cursor.moveToFirst()
            cursor.getInt(0)
        }
        return count1 + count2
    }

    /**
     * Lightweight ID-only query for a category + exam set (no full Question
     * rows) — lets the planner count read questions per bank exam set against
     * the read-id set. Covers both the main and user tables.
     */
    fun getQuestionIdsByCategoryAndExamName(category: String, examName: String): List<String> {
        val db = readableDatabase
        val mainIds = db.rawQuery("SELECT id FROM $TABLE WHERE category = ? AND exam_name = ?", arrayOf(category, examName)).use { cursor ->
            val ids = mutableListOf<String>()
            while (cursor.moveToNext()) { ids.add(cursor.getString(0)) }
            ids
        }
        val userIds = db.rawQuery("SELECT id FROM $USER_TABLE WHERE category = ? AND exam_name = ?", arrayOf(category, examName)).use { cursor ->
            val ids = mutableListOf<String>()
            while (cursor.moveToNext()) { ids.add(cursor.getString(0)) }
            ids
        }
        return (mainIds + userIds).distinct()
    }

    fun countByTopic(topic: String): Int {
        val db = readableDatabase
        val count1 = db.rawQuery("SELECT COUNT(*) FROM $TABLE WHERE topic = ?", arrayOf(topic)).use { cursor ->
            cursor.moveToFirst()
            cursor.getInt(0)
        }
        val count2 = db.rawQuery("SELECT COUNT(*) FROM $USER_TABLE WHERE topic = ?", arrayOf(topic)).use { cursor ->
            cursor.moveToFirst()
            cursor.getInt(0)
        }
        return count1 + count2
    }

    fun countByExamName(examName: String): Int {
        val db = readableDatabase
        val count1 = db.rawQuery("SELECT COUNT(*) FROM $TABLE WHERE exam_name = ?", arrayOf(examName)).use { cursor ->
            cursor.moveToFirst()
            cursor.getInt(0)
        }
        val count2 = db.rawQuery("SELECT COUNT(*) FROM $USER_TABLE WHERE exam_name = ?", arrayOf(examName)).use { cursor ->
            cursor.moveToFirst()
            cursor.getInt(0)
        }
        return count1 + count2
    }

    fun countDistinctTopics(): Int {
        val db = readableDatabase
        val topics1 = db.rawQuery("SELECT DISTINCT topic FROM $TABLE WHERE topic IS NOT NULL", null).use { cursor ->
            val result = mutableListOf<String>()
            while (cursor.moveToNext()) { result.add(cursor.getString(0)) }
            result
        }
        val topics2 = db.rawQuery("SELECT DISTINCT topic FROM $USER_TABLE WHERE topic IS NOT NULL", null).use { cursor ->
            val result = mutableListOf<String>()
            while (cursor.moveToNext()) { result.add(cursor.getString(0)) }
            result
        }
        return (topics1 + topics2).distinct().size
    }

    // ── Distinct Value Queries ──

    fun getDistinctSubjects(): List<String> {
        val db = readableDatabase
        val mainSubjects = db.rawQuery("SELECT DISTINCT subject FROM $TABLE ORDER BY subject", null).use { cursor ->
            val result = mutableListOf<String>()
            while (cursor.moveToNext()) { result.add(cursor.getString(0)) }
            result
        }
        val userSubjects = getUserQuestionSubjects()
        return (mainSubjects + userSubjects).distinct().sorted()
    }

    fun getDistinctExamNames(): List<String> {
        val db = readableDatabase
        val mainExams = db.rawQuery("SELECT DISTINCT exam_name FROM $TABLE WHERE exam_name IS NOT NULL ORDER BY exam_name DESC", null).use { cursor ->
            val result = mutableListOf<String>()
            while (cursor.moveToNext()) { result.add(cursor.getString(0)) }
            result
        }
        val userExams = db.rawQuery("SELECT DISTINCT exam_name FROM $USER_TABLE WHERE exam_name IS NOT NULL ORDER BY exam_name DESC", null).use { cursor ->
            val result = mutableListOf<String>()
            while (cursor.moveToNext()) { result.add(cursor.getString(0)) }
            result
        }
        return (mainExams + userExams).distinct().sortedDescending()
    }

    fun getExamNamesByCategory(category: String): List<String> {
        val db = readableDatabase
        val mainExams = db.rawQuery("SELECT DISTINCT exam_name FROM $TABLE WHERE category = ? AND exam_name IS NOT NULL ORDER BY exam_name DESC", arrayOf(category)).use { cursor ->
            val result = mutableListOf<String>()
            while (cursor.moveToNext()) { result.add(cursor.getString(0)) }
            result
        }
        val userExams = db.rawQuery("SELECT DISTINCT exam_name FROM $USER_TABLE WHERE category = ? AND exam_name IS NOT NULL ORDER BY exam_name DESC", arrayOf(category)).use { cursor ->
            val result = mutableListOf<String>()
            while (cursor.moveToNext()) { result.add(cursor.getString(0)) }
            result
        }
        return (mainExams + userExams).distinct().sortedDescending()
    }

    fun getDistinctCategories(): List<String> {
        val db = readableDatabase
        val mainCats = db.rawQuery("SELECT DISTINCT category FROM $TABLE WHERE category IS NOT NULL ORDER BY category", null).use { cursor ->
            val result = mutableListOf<String>()
            while (cursor.moveToNext()) { result.add(cursor.getString(0)) }
            result
        }
        val userCats = db.rawQuery("SELECT DISTINCT category FROM $USER_TABLE WHERE category IS NOT NULL ORDER BY category", null).use { cursor ->
            val result = mutableListOf<String>()
            while (cursor.moveToNext()) { result.add(cursor.getString(0)) }
            result
        }
        return (mainCats + userCats).distinct().sorted()
    }

    fun getDistinctSubcategoriesOfCategory(category: String): List<String> {
        val db = readableDatabase
        val list1 = db.rawQuery("SELECT DISTINCT subcategory FROM $TABLE WHERE category = ? AND subcategory IS NOT NULL ORDER BY subcategory", arrayOf(category)).use { cursor ->
            val result = mutableListOf<String>()
            while (cursor.moveToNext()) { result.add(cursor.getString(0)) }
            result
        }
        val list2 = db.rawQuery("SELECT DISTINCT subcategory FROM $USER_TABLE WHERE category = ? AND subcategory IS NOT NULL ORDER BY subcategory", arrayOf(category)).use { cursor ->
            val result = mutableListOf<String>()
            while (cursor.moveToNext()) { result.add(cursor.getString(0)) }
            result
        }
        return (list1 + list2).distinct().sorted()
    }

    fun getDistinctTopicsOfSubcategory(subcategory: String): List<String> {
        val db = readableDatabase
        val list1 = db.rawQuery("SELECT DISTINCT topic FROM $TABLE WHERE subcategory = ? AND topic IS NOT NULL ORDER BY topic", arrayOf(subcategory)).use { cursor ->
            val result = mutableListOf<String>()
            while (cursor.moveToNext()) { result.add(cursor.getString(0)) }
            result
        }
        val list2 = db.rawQuery("SELECT DISTINCT topic FROM $USER_TABLE WHERE subcategory = ? AND topic IS NOT NULL ORDER BY topic", arrayOf(subcategory)).use { cursor ->
            val result = mutableListOf<String>()
            while (cursor.moveToNext()) { result.add(cursor.getString(0)) }
            result
        }
        return (list1 + list2).distinct().sorted()
    }

    fun getDistinctTopics(): List<String> {
        val db = readableDatabase
        val list1 = db.rawQuery("SELECT DISTINCT topic FROM $TABLE WHERE topic IS NOT NULL ORDER BY topic", null).use { cursor ->
            val result = mutableListOf<String>()
            while (cursor.moveToNext()) { result.add(cursor.getString(0)) }
            result
        }
        val list2 = db.rawQuery("SELECT DISTINCT topic FROM $USER_TABLE WHERE topic IS NOT NULL ORDER BY topic", null).use { cursor ->
            val result = mutableListOf<String>()
            while (cursor.moveToNext()) { result.add(cursor.getString(0)) }
            result
        }
        return (list1 + list2).distinct().sorted()
    }

    // ── Filtered Question Queries ──

    fun getQuestionsBySubject(subject: String): List<Question> {
        val db = readableDatabase
        val cursor1 = db.rawQuery("SELECT * FROM $TABLE WHERE subject = ?", arrayOf(subject))
        val list1 = cursorToQuestions(cursor1)
        val cursor2 = db.rawQuery("SELECT * FROM $USER_TABLE WHERE subject = ?", arrayOf(subject))
        val list2 = cursorToQuestions(cursor2)
        return (list1 + list2).distinctBy { it.id }
    }

    fun getQuestionsBySubjectAndTopic(subject: String, topic: String): List<Question> {
        val db = readableDatabase
        val cursor1 = db.rawQuery("SELECT * FROM $TABLE WHERE subject = ? AND topic = ?", arrayOf(subject, topic))
        val list1 = cursorToQuestions(cursor1)
        val cursor2 = db.rawQuery("SELECT * FROM $USER_TABLE WHERE subject = ? AND topic = ?", arrayOf(subject, topic))
        val list2 = cursorToQuestions(cursor2)
        return (list1 + list2).distinctBy { it.id }
    }

    fun getQuestionsByTopic(topic: String): List<Question> {
        val db = readableDatabase
        val cursor1 = db.rawQuery("SELECT * FROM $TABLE WHERE topic = ?", arrayOf(topic))
        val list1 = cursorToQuestions(cursor1)
        val cursor2 = db.rawQuery("SELECT * FROM $USER_TABLE WHERE topic = ?", arrayOf(topic))
        val list2 = cursorToQuestions(cursor2)
        return (list1 + list2).distinctBy { it.id }
    }

    fun getQuestionsByCategoryAndExamName(category: String, examName: String): List<Question> {
        val db = readableDatabase
        val cursor1 = db.rawQuery("SELECT * FROM $TABLE WHERE category = ? AND exam_name = ?", arrayOf(category, examName))
        val list1 = cursorToQuestions(cursor1)
        val cursor2 = db.rawQuery("SELECT * FROM $USER_TABLE WHERE category = ? AND exam_name = ?", arrayOf(category, examName))
        val list2 = cursorToQuestions(cursor2)
        return (list1 + list2).distinctBy { it.id }
    }

    fun getQuestionsByCategory(category: String): List<Question> {
        val db = readableDatabase
        val cursor1 = db.rawQuery("SELECT * FROM $TABLE WHERE category = ?", arrayOf(category))
        val list1 = cursorToQuestions(cursor1)
        val cursor2 = db.rawQuery("SELECT * FROM $USER_TABLE WHERE category = ?", arrayOf(category))
        val list2 = cursorToQuestions(cursor2)
        return (list1 + list2).distinctBy { it.id }
    }

    fun getQuestionsByExamName(examName: String): List<Question> {
        val db = readableDatabase
        val cursor1 = db.rawQuery("SELECT * FROM $TABLE WHERE exam_name = ?", arrayOf(examName))
        val list1 = cursorToQuestions(cursor1)
        val cursor2 = db.rawQuery("SELECT * FROM $USER_TABLE WHERE exam_name = ?", arrayOf(examName))
        val list2 = cursorToQuestions(cursor2)
        return (list1 + list2).distinctBy { it.id }
    }

    /**
     * Look up matching Question Bank / Job Solution entries for syllabus topic questions
     * that don't carry their own exam_name, returning `questionText -> Pair(sourceLabel, examDate)`.
     */
    fun findQuestionBankSources(questionTexts: List<String>): Map<String, Pair<String, String?>> {
        if (questionTexts.isEmpty()) return emptyMap()
        val db = readableDatabase
        val out = HashMap<String, Pair<String, String?>>(questionTexts.size)
        val distinctTexts = questionTexts.distinct()
        val tables = listOf(TABLE, USER_TABLE)
        for (chunk in distinctTexts.chunked(400)) {
            val placeholders = chunk.joinToString(",") { "?" }
            val args = chunk.toTypedArray()
            for (tbl in tables) {
                try {
                    db.rawQuery(
                        "SELECT question, category, exam_name, exam_date FROM $tbl " +
                            "WHERE exam_name IS NOT NULL AND exam_name != '' " +
                            "AND category IN ('বিসিএস', 'প্রাইমারি', 'এনটিআরসিএ', 'জব সলিউশন') " +
                            "AND question IN ($placeholders)",
                        args
                    ).use { cursor ->
                        while (cursor.moveToNext()) {
                            val qText = cursor.getString(0) ?: continue
                            if (out.containsKey(qText)) continue
                            val cat = cursor.getString(1)?.trim().orEmpty()
                            val exam = cursor.getString(2)?.trim().orEmpty()
                            val date = cursor.getString(3)?.trim()?.takeIf { it.isNotEmpty() }
                            if (exam.isNotEmpty()) {
                                val label = if (cat.isNotEmpty() && !exam.contains(cat, ignoreCase = true)) {
                                    "$cat · $exam"
                                } else {
                                    exam
                                }
                                out[qText] = label to date
                            }
                        }
                    }
                } catch (_: Exception) {
                }
            }
        }
        return out
    }

    fun getQuestionsByMetadata(
        subject: String? = null,
        category: String? = null,
        subcategory: String? = null,
        topic: String? = null,
        examName: String? = null
    ): List<Question> {
        val conditions = mutableListOf<String>()
        val args = mutableListOf<String>()

        if (subject != null) { conditions.add("subject = ?"); args.add(subject) }
        if (category != null) { conditions.add("category = ?"); args.add(category) }
        if (subcategory != null) { conditions.add("subcategory = ?"); args.add(subcategory) }
        if (topic != null) { conditions.add("topic = ?"); args.add(topic) }
        if (examName != null) { conditions.add("exam_name = ?"); args.add(examName) }

        if (conditions.isEmpty()) return getAllQuestions()

        val where = conditions.joinToString(" AND ")
        val db = readableDatabase
        val cursor1 = db.rawQuery("SELECT * FROM $TABLE WHERE $where", args.toTypedArray())
        val list1 = cursorToQuestions(cursor1)
        val cursor2 = db.rawQuery("SELECT * FROM $USER_TABLE WHERE $where", args.toTypedArray())
        val list2 = cursorToQuestions(cursor2)
        return (list1 + list2).distinctBy { it.id }
    }

    /**
     * Search questions by text keyword matching using FTS4 full-text search.
     * Normalizes Bangla text for matching, returns up to 200 results.
     * Falls back to LIKE if FTS returns an empty result for short/partial keywords.
     */
    fun searchByKeywords(
        keywords: List<String>,
        subject: String? = null,
        difficulty: String? = null,
        importance: String? = null
    ): List<Question> {
        if (keywords.isEmpty()) return emptyList()

        val db = readableDatabase

        // Build FTS4 MATCH query: space-separated keyword prefixes (AND by default)
        // Each keyword gets a * suffix for prefix matching (e.g., "বাংলা*" matches "বাংলা", "বাংলাদেশ")
        val ftsQuery = keywords.joinToString(" ") { kw ->
            val normalized = normalizeForFts(kw)
            "$normalized*"
        }

        // Build metadata filter conditions (applied via WHERE on the main table)
        val metadataClauses = mutableListOf<String>()
        val metadataArgs = mutableListOf<String>()
        if (subject != null) { metadataClauses.add("q.subject = ?"); metadataArgs.add(subject) }
        if (difficulty != null) { metadataClauses.add("q.difficulty = ?"); metadataArgs.add(difficulty) }
        if (importance != null) { metadataClauses.add("q.importance = ?"); metadataArgs.add(importance) }

        val metadataWhere = if (metadataClauses.isNotEmpty()) {
            " AND ${metadataClauses.joinToString(" AND ")}"
        } else ""

        // FTS4 MATCH JOIN: find matching rowids in FTS, JOIN to main table for full data
        val sql = """
            SELECT q.* FROM $TABLE q
            INNER JOIN $FTS_TABLE fts ON q.rowid = fts.docid
            WHERE $FTS_TABLE MATCH ?$metadataWhere
            LIMIT 200
        """.trimIndent()

        val allArgs = arrayOf(ftsQuery) + metadataArgs.toTypedArray()
        val cursor = db.rawQuery(sql, allArgs)
        val results = cursorToQuestions(cursor)

        // If FTS returned results, use them
        if (results.isNotEmpty()) return results

        // Fallback: use LIKE for short keywords that FTS might not handle well
        val likeConditions = mutableListOf<String>()
        val likeArgs = mutableListOf<String>()
        for (kw in keywords) {
            likeConditions.add("question LIKE ?")
            likeArgs.add("%$kw%")
        }
        if (subject != null) { likeConditions.add("subject = ?"); likeArgs.add(subject) }
        if (difficulty != null) { likeConditions.add("difficulty = ?"); likeArgs.add(difficulty) }
        if (importance != null) { likeConditions.add("importance = ?"); likeArgs.add(importance) }

        val likeWhere = likeConditions.joinToString(" AND ")
        val likeCursor = db.rawQuery("SELECT * FROM $TABLE WHERE $likeWhere LIMIT 200", likeArgs.toTypedArray())
        return cursorToQuestions(likeCursor)
    }

    fun getRandomQuestions(count: Int): List<Question> {
        if (count <= 0) return emptyList()
        val db = readableDatabase
        val cursor = db.rawQuery("SELECT * FROM $TABLE ORDER BY RANDOM() LIMIT ?", arrayOf(count.toString()))
        return cursorToQuestions(cursor)
    }

    fun getRandomQuestionsBySubject(subject: String, count: Int): List<Question> {
        if (count <= 0) return emptyList()
        val db = readableDatabase
        val cursor = db.rawQuery("SELECT * FROM $TABLE WHERE subject = ? ORDER BY RANDOM() LIMIT ?", arrayOf(subject, count.toString()))
        return cursorToQuestions(cursor)
    }

    fun getRandomQuestionsByTopic(topic: String, count: Int): List<Question> {
        if (count <= 0) return emptyList()
        val db = readableDatabase
        val cursor = db.rawQuery("SELECT * FROM $TABLE WHERE topic = ? ORDER BY RANDOM() LIMIT ?", arrayOf(topic, count.toString()))
        return cursorToQuestions(cursor)
    }

    fun getRandomQuestionsBySubjectAndTopic(subject: String, topic: String, count: Int): List<Question> {
        if (count <= 0) return emptyList()
        val db = readableDatabase
        val cursor = db.rawQuery("SELECT * FROM $TABLE WHERE subject = ? AND topic = ? ORDER BY RANDOM() LIMIT ?", arrayOf(subject, topic, count.toString()))
        return cursorToQuestions(cursor)
    }

    fun getRandomQuestionsByCategoryAndExamName(category: String, examName: String, count: Int): List<Question> {
        if (count <= 0) return emptyList()
        val db = readableDatabase
        val cursor = db.rawQuery("SELECT * FROM $TABLE WHERE category = ? AND exam_name = ? ORDER BY RANDOM() LIMIT ?", arrayOf(category, examName, count.toString()))
        return cursorToQuestions(cursor)
    }

    fun getRandomQuestionIdsBySubject(subject: String, count: Int): List<String> {
        if (count <= 0) return emptyList()
        val db = readableDatabase
        return db.rawQuery("SELECT id FROM $TABLE WHERE subject = ? ORDER BY RANDOM() LIMIT ?", arrayOf(subject, count.toString())).use { cursor ->
            val ids = mutableListOf<String>()
            while (cursor.moveToNext()) { ids.add(cursor.getString(0)) }
            ids
        }
    }

    /**
     * Lightweight ID-only query for a topic (no full Question rows) — lets the
     * planner count read questions per topic against the read-id set without
     * loading entire question objects. Covers both the main and user tables.
     */
    fun getQuestionIdsByTopic(topic: String): List<String> {
        val db = readableDatabase
        val mainIds = db.rawQuery("SELECT id FROM $TABLE WHERE topic = ?", arrayOf(topic)).use { cursor ->
            val ids = mutableListOf<String>()
            while (cursor.moveToNext()) { ids.add(cursor.getString(0)) }
            ids
        }
        val userIds = db.rawQuery("SELECT id FROM $USER_TABLE WHERE topic = ?", arrayOf(topic)).use { cursor ->
            val ids = mutableListOf<String>()
            while (cursor.moveToNext()) { ids.add(cursor.getString(0)) }
            ids
        }
        return (mainIds + userIds).distinct()
    }

    fun getQuestionIdsBySubjectAndTopic(subject: String, topic: String): List<String> {
        val db = readableDatabase
        val mainIds = db.rawQuery("SELECT id FROM $TABLE WHERE subject = ? AND topic = ?", arrayOf(subject, topic)).use { cursor ->
            val ids = mutableListOf<String>()
            while (cursor.moveToNext()) { ids.add(cursor.getString(0)) }
            ids
        }
        val userIds = db.rawQuery("SELECT id FROM $USER_TABLE WHERE subject = ? AND topic = ?", arrayOf(subject, topic)).use { cursor ->
            val ids = mutableListOf<String>()
            while (cursor.moveToNext()) { ids.add(cursor.getString(0)) }
            ids
        }
        return (mainIds + userIds).distinct()
    }

    /**
     * Lightweight ID-only query for a subject (no full Question rows) — used
     * by the planner's per-topic read counters when a path can't be resolved
     * through the syllabus tree and falls back to subject-level filtering.
     * Covers both the main and user tables.
     */
    fun getQuestionIdsBySubject(subject: String): List<String> {
        val db = readableDatabase
        val mainIds = db.rawQuery("SELECT id FROM $TABLE WHERE subject = ?", arrayOf(subject)).use { cursor ->
            val ids = mutableListOf<String>()
            while (cursor.moveToNext()) { ids.add(cursor.getString(0)) }
            ids
        }
        val userIds = db.rawQuery("SELECT id FROM $USER_TABLE WHERE subject = ?", arrayOf(subject)).use { cursor ->
            val ids = mutableListOf<String>()
            while (cursor.moveToNext()) { ids.add(cursor.getString(0)) }
            ids
        }
        return (mainIds + userIds).distinct()
    }

    // ── Batch Insert ──

    fun insertAll(questions: List<Question>) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            val stmt = db.compileStatement("""
                INSERT OR REPLACE INTO $TABLE (
                    id, question, options_json, correct_answer, explanation,
                    subject, difficulty, category, subcategory, topic, importance,
                    exam_name, exam_date, question_img, opt1_img, opt2_img, opt3_img, opt4_img, explanation_img
                ) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)
            """)
            val ftsStmt = db.compileStatement("""
                INSERT INTO $FTS_TABLE (docid, question, search_text) VALUES (?, ?, ?)
            """)
            for (q in questions) {
                stmt.clearBindings()
                stmt.bindString(1, q.id)
                stmt.bindString(2, q.question)
                stmt.bindString(3, optionsToJson(q.options))
                stmt.bindLong(4, q.correctAnswer.toLong())
                bindStringOrNull(stmt, 5, q.explanation)
                stmt.bindString(6, q.subject)
                stmt.bindString(7, q.difficulty)
                bindStringOrNull(stmt, 8, q.category)
                bindStringOrNull(stmt, 9, q.subcategory)
                bindStringOrNull(stmt, 10, q.topic)
                bindStringOrNull(stmt, 11, q.importance)
                bindStringOrNull(stmt, 12, q.examName)
                bindStringOrNull(stmt, 13, q.examDate)
                bindStringOrNull(stmt, 14, q.questionImg)
                bindStringOrNull(stmt, 15, q.opt1Img)
                bindStringOrNull(stmt, 16, q.opt2Img)
                bindStringOrNull(stmt, 17, q.opt3Img)
                bindStringOrNull(stmt, 18, q.opt4Img)
                bindStringOrNull(stmt, 19, q.explanationImg)
                val rowId = stmt.executeInsert()
                // Populate FTS index for this question
                if (rowId >= 0) {
                    // Remove any stale FTS entry for this docid (safety guard)
                    db.execSQL("DELETE FROM $FTS_TABLE WHERE docid = ?", arrayOf(rowId.toString()))
                    ftsStmt.clearBindings()
                    ftsStmt.bindLong(1, rowId)
                    ftsStmt.bindString(2, q.question)
                    ftsStmt.bindString(3, normalizeForFts(q.question))
                    ftsStmt.executeInsert()
                }
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun deleteAll() {
        val db = writableDatabase
        db.execSQL("DELETE FROM $TABLE")
        db.execSQL("DELETE FROM $FTS_TABLE")
    }

    /**
     * Delete questions by their exact IDs (e.g., user question IDs from user_questions.json).
     * Deletes from both the main table and the FTS index.
     */
    fun deleteQuestionsByIds(ids: Collection<String>) {
        if (ids.isEmpty()) return
        val db = writableDatabase
        db.beginTransaction()
        try {
            val placeholders = ids.joinToString(",") { "?" }
            // Delete from FTS first (foreign rowid relationship)
            // Join FTS docid with main table rowid via id lookup
            db.execSQL(
                "DELETE FROM $FTS_TABLE WHERE docid IN (SELECT rowid FROM $TABLE WHERE id IN ($placeholders))",
                ids.toTypedArray()
            )
            // Delete from main table
            db.execSQL("DELETE FROM $TABLE WHERE id IN ($placeholders)", ids.toTypedArray())
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    /**
     * Query questions by a specific path component (normalized matching).
     * Falls back to LIKE for normalized comparison when exact match is insufficient.
     */
    fun getQuestionsBySubjectLike(subjectPattern: String): List<Question> {
        val db = readableDatabase
        val cursor = db.rawQuery("SELECT * FROM $TABLE WHERE subject LIKE ?", arrayOf("%$subjectPattern%"))
        return cursorToQuestions(cursor)
    }

    /**
     * Merge new questions from an external (downloaded) SQLite database into the current DB.
     * Uses SQL ATTACH + INSERT OR REPLACE so the merge happens live without closing
     * the existing database connection — no app restart needed.
     *
     * This only modifies the `questions` table. User data (bookmarks, history, settings)
     * are stored in separate JSON files and are never touched.
     *
     * @param externalDbPath Absolute path to the downloaded .db file
     * @return The number of new questions added (not total merged)
     */
    fun mergeFromDownloadedDb(externalDbPath: String): Int {
        val db = writableDatabase
        val countBefore = count()
        try {
            // ATTACH the downloaded database as an alias
            db.execSQL("ATTACH DATABASE ? AS newdb", arrayOf(externalDbPath))

            // Verify the external DB has a questions table
            val checkCursor = db.rawQuery(
                "SELECT name FROM newdb.sqlite_master WHERE type='table' AND name=?",
                arrayOf(TABLE)
            )
            val hasTable = checkCursor.use { it.moveToFirst() }
            if (!hasTable) {
                db.execSQL("DETACH DATABASE newdb")
                return 0
            }

            // Phase 2: Merge questions — INSERT OR REPLACE keeps existing rows
            val externalCountCursor = db.rawQuery("SELECT COUNT(*) FROM newdb.$TABLE", null)
            val externalCount = externalCountCursor.use { c ->
                if (c.moveToFirst()) c.getInt(0) else 0
            }
            // (by PRIMARY KEY id), adds new questions, and updates changed content.
            db.beginTransaction()
            try {
                db.execSQL("""
                    INSERT OR REPLACE INTO $TABLE
                    SELECT * FROM newdb.$TABLE
                """.trimIndent())
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }

            // Phase 3: FTS update — only re-index questions whose content CHANGED.
            // Uses a SQL LEFT JOIN + `!=` comparison on the `question` TEXT column
            // to find: (a) brand-new questions (not in current DB) and
            // (b) existing questions whose question text was updated/corrected.
            //
            // For a typical full snapshot where only ~200 questions changed out of
            // 54K, this avoids re-indexing 53,800 unchanged rows (~99.6% savings).
            val changedIds = mutableListOf<String>()
            val diffCursor = db.rawQuery("""
                SELECT new.id FROM newdb.$TABLE new
                LEFT JOIN $TABLE old ON old.id = new.id
                WHERE old.id IS NULL
                   OR old.question != new.question
            """.trimIndent(), null)
            diffCursor.use { c ->
                while (c.moveToNext()) {
                    changedIds.add(c.getString(0))
                }
            }

            if (changedIds.isEmpty()) {
                // No questions changed — FTS index is already correct
                android.util.Log.i("DB_MERGE", "Snapshot merged, no questions changed — FTS index untouched")
            } else if (changedIds.size * 2 >= externalCount.coerceAtLeast(countBefore)) {
                // If >50% of questions changed, a full rebuild is cheaper than
                // generating a giant WHERE clause with 27K+ placeholders
                rebuildFtsIndex(db)
                android.util.Log.i("DB_MERGE", "Snapshot merged, ${changedIds.size}/${externalCount} changed — FTS fully rebuilt")
            } else {
                // Only a subset changed — incremental is faster
                incrementalFtsUpdate(db, changedIds)
                android.util.Log.i("DB_MERGE", "Snapshot merged, ${changedIds.size}/${externalCount} changed — FTS updated incrementally")
            }

            // DETACH the external database
            db.execSQL("DETACH DATABASE newdb")

            val added = count() - countBefore
            return added
        } catch (e: Exception) {
            android.util.Log.e("DB_MERGE", "Merge failed: ${e.message}")
            // Make sure to DETACH even on failure
            try { db.execSQL("DETACH DATABASE newdb") } catch (_: Exception) {}
            return -1
        }
    }

    /**
     * Incremental FTS update — only delete and re-insert entries for the
     * given set of question IDs, instead of rebuilding the entire index.
     *
     * This is ~100x faster than a full rebuild for incremental merges:
     *   - Full rebuild: ~54K deletes + ~54K inserts (seconds)
     *   - Incremental: ~N deletes + ~N inserts for N affected rows (milliseconds)
     *
     * @param db The writable database connection
     * @param questionIds The IDs of questions whose FTS entries should be refreshed
     */
    private fun incrementalFtsUpdate(db: SQLiteDatabase, questionIds: List<String>) {
        if (questionIds.isEmpty()) return

        val placeholders = questionIds.joinToString(",") { "?" }

        // Delete stale FTS entries for the affected questions
        db.execSQL(
            "DELETE FROM $FTS_TABLE WHERE docid IN (SELECT rowid FROM $TABLE WHERE id IN ($placeholders))",
            questionIds.toTypedArray()
        )

        // Insert fresh FTS entries by reading the current (merged) question text
        val cursor = db.rawQuery(
            "SELECT rowid, question FROM $TABLE WHERE id IN ($placeholders)",
            questionIds.toTypedArray()
        )
        cursor.use { c ->
            db.beginTransaction()
            try {
                val stmt = db.compileStatement(
                    "INSERT INTO $FTS_TABLE (docid, question, search_text) VALUES (?, ?, ?)"
                )
                while (c.moveToNext()) {
                    val rowId = c.getLong(0)
                    val question = c.getString(1)
                    stmt.clearBindings()
                    stmt.bindLong(1, rowId)
                    stmt.bindString(2, question)
                    stmt.bindString(3, normalizeForFts(question))
                    stmt.executeInsert()
                }
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        }
    }

    /**
     * Rebuild the entire FTS4 index from the questions table.
     * Called during DB migration (v1→v2) to populate the FTS table.
     */
    private fun rebuildFtsIndex(db: SQLiteDatabase) {
        db.execSQL("DELETE FROM $FTS_TABLE")
        val cursor = db.rawQuery("SELECT rowid, question FROM $TABLE", null)
        cursor.use { c ->
            db.beginTransaction()
            try {
                val stmt = db.compileStatement("""
                    INSERT INTO $FTS_TABLE (docid, question, search_text) VALUES (?, ?, ?)
                """)
                while (c.moveToNext()) {
                    val rowId = c.getLong(0)
                    val question = c.getString(1)
                    stmt.clearBindings()
                    stmt.bindLong(1, rowId)
                    stmt.bindString(2, question)
                    stmt.bindString(3, normalizeForFts(question))
                    stmt.executeInsert()
                }
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        }
    }

    // ── Export / Import User Database ──

    /**
     * Export the user_questions table to a portable standalone SQLite database file.
     * The exported file contains only the user_questions table (same schema),
     * making it shareable and importable on other devices.
     *
     * @param exportPath Absolute path where the portable .db file should be written
     * @return Number of questions exported, or -1 on failure
     */
    fun exportUserDb(exportPath: String): Int {
        try {
            // Open or create the export database
            val exportDb = SQLiteDatabase.openOrCreateDatabase(exportPath, null)

            // Create user_questions table in the export DB with same schema
            exportDb.execSQL("""
                CREATE TABLE IF NOT EXISTS $USER_TABLE (
                    id TEXT PRIMARY KEY,
                    question TEXT NOT NULL,
                    options_json TEXT NOT NULL,
                    correct_answer INTEGER NOT NULL,
                    explanation TEXT,
                    subject TEXT NOT NULL DEFAULT 'ব্যবহারকারীর প্রশ্ন',
                    difficulty TEXT NOT NULL DEFAULT 'Medium',
                    category TEXT DEFAULT 'ব্যবহারকারী',
                    subcategory TEXT,
                    topic TEXT,
                    importance TEXT,
                    exam_name TEXT,
                    exam_date TEXT,
                    question_img TEXT,
                    opt1_img TEXT,
                    opt2_img TEXT,
                    opt3_img TEXT,
                    opt4_img TEXT,
                    explanation_img TEXT,
                    imported_at TEXT NOT NULL DEFAULT (datetime('now','localtime'))
                )
            """)

            // Copy data from the app's user_questions table
            val db = readableDatabase
            val cursor = db.rawQuery("SELECT * FROM $USER_TABLE", null)
            var count = 0
            cursor.use { c ->
                exportDb.beginTransaction()
                try {
                    val stmt = exportDb.compileStatement(
                        "INSERT OR REPLACE INTO $USER_TABLE VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)"
                    )
                    while (c.moveToNext()) {
                        stmt.clearBindings()
                        for (col in 0 until c.columnCount) {
                            when (c.getType(col)) {
                                Cursor.FIELD_TYPE_NULL -> stmt.bindNull(col + 1)
                                Cursor.FIELD_TYPE_INTEGER -> stmt.bindLong(col + 1, c.getLong(col))
                                Cursor.FIELD_TYPE_FLOAT -> stmt.bindDouble(col + 1, c.getDouble(col))
                                else -> stmt.bindString(col + 1, c.getString(col))
                            }
                        }
                        stmt.executeInsert()
                        count++
                    }
                    exportDb.setTransactionSuccessful()
                } finally {
                    exportDb.endTransaction()
                }
            }

            exportDb.close()
            android.util.Log.i("DB_EXPORT", "Exported $count user questions to $exportPath")
            return count
        } catch (e: Exception) {
            android.util.Log.e("DB_EXPORT", "Export failed: ${e.message}", e)
            return -1
        }
    }

    /**
     * Import user questions from a portable SQLite database file into the app's
     * user_questions table. Uses INSERT OR REPLACE — existing questions with the
     * same ID will be updated, new questions will be added.
     *
     * The imported file must contain a `user_questions` table with the same schema.
     *
     * @param importDbPath Absolute path to the .db file to import
     * @return Number of questions imported, or -1 on failure
     */
    fun importUserDb(importDbPath: String): Int {
        val db = writableDatabase
        try {
            // ATTACH the imported database
            db.execSQL("ATTACH DATABASE ? AS importdb", arrayOf(importDbPath))

            // Verify the import DB has a user_questions table
            val checkCursor = db.rawQuery(
                "SELECT name FROM importdb.sqlite_master WHERE type='table' AND name=?",
                arrayOf(USER_TABLE)
            )
            val hasTable = checkCursor.use { it.moveToFirst() }
            if (!hasTable) {
                db.execSQL("DETACH DATABASE importdb")
                android.util.Log.w("DB_IMPORT", "Imported DB has no user_questions table")
                return -1
            }

            // Count rows in the import DB
            val importCountCursor = db.rawQuery("SELECT COUNT(*) FROM importdb.$USER_TABLE", null)
            val importCount = importCountCursor.use { c ->
                if (c.moveToFirst()) c.getInt(0) else 0
            }

            // Count before merge
            val countBefore = db.rawQuery("SELECT COUNT(*) FROM $USER_TABLE", null).use { c ->
                if (c.moveToFirst()) c.getInt(0) else 0
            }

            // Merge: INSERT OR REPLACE into user_questions
            db.beginTransaction()
            try {
                db.execSQL("""
                    INSERT OR REPLACE INTO $USER_TABLE
                    SELECT * FROM importdb.$USER_TABLE
                """.trimIndent())
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }

            db.execSQL("DETACH DATABASE importdb")

            val countAfter = db.rawQuery("SELECT COUNT(*) FROM $USER_TABLE", null).use { c ->
                if (c.moveToFirst()) c.getInt(0) else 0
            }
            val added = countAfter - countBefore

            android.util.Log.i("DB_IMPORT", "Imported $added new questions from $importDbPath (total: $countAfter)")
            return added
        } catch (e: Exception) {
            android.util.Log.e("DB_IMPORT", "Import failed: ${e.message}", e)
            try { db.execSQL("DETACH DATABASE importdb") } catch (_: Exception) {}
            return -1
        }
    }

    // ── Private Helpers ──

    private fun bindStringOrNull(stmt: android.database.sqlite.SQLiteStatement, index: Int, value: String?) {
        if (value != null) stmt.bindString(index, value) else stmt.bindNull(index)
    }

    private fun cursorToQuestions(cursor: Cursor): List<Question> {
        val questions = mutableListOf<Question>()
        cursor.use { c ->
            while (c.moveToNext()) {
                val options = parseOptionsJson(c.getString(c.getColumnIndexOrThrow("options_json")))
                questions.add(Question(
                    id = c.getString(c.getColumnIndexOrThrow("id")),
                    question = c.getString(c.getColumnIndexOrThrow("question")),
                    options = options,
                    correctAnswer = c.getInt(c.getColumnIndexOrThrow("correct_answer")),
                    explanation = getStringOrNull(c, "explanation"),
                    subject = c.getString(c.getColumnIndexOrThrow("subject")),
                    difficulty = c.getString(c.getColumnIndexOrThrow("difficulty")),
                    category = getStringOrNull(c, "category"),
                    subcategory = getStringOrNull(c, "subcategory"),
                    topic = getStringOrNull(c, "topic"),
                    importance = getStringOrNull(c, "importance"),
                    examName = getStringOrNull(c, "exam_name"),
                    examDate = getStringOrNull(c, "exam_date"),
                    questionImg = getStringOrNull(c, "question_img"),
                    opt1Img = getStringOrNull(c, "opt1_img"),
                    opt2Img = getStringOrNull(c, "opt2_img"),
                    opt3Img = getStringOrNull(c, "opt3_img"),
                    opt4Img = getStringOrNull(c, "opt4_img"),
                    explanationImg = getStringOrNull(c, "explanation_img")
                ))
            }
        }
        return questions
    }

    private fun getStringOrNull(cursor: Cursor, column: String): String? {
        val index = cursor.getColumnIndex(column)
        return if (index >= 0 && !cursor.isNull(index)) cursor.getString(index) else null
    }
}
