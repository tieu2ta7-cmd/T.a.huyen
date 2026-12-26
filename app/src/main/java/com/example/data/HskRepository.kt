package com.example.data

import android.content.Context
import com.example.model.HskLevel
import com.example.model.LessonData
import com.example.model.QuizMode
import com.example.model.ReviewItem
import com.example.model.VocabItem
import org.json.JSONArray
import org.json.JSONObject

class HskRepository(context: Context) {

    private val prefs = context.getSharedPreferences("hsk_danhmay_prefs", Context.MODE_PRIVATE)
    private val appContext = context.applicationContext

    private val allData: MutableMap<HskLevel, LinkedHashMap<String, MutableLessonData>> =
        mutableMapOf()
    private val allCustomData: MutableMap<HskLevel, MutableMap<String, MutableCustomLesson>> =
        mutableMapOf()
    private val allEditsData: MutableMap<HskLevel, MutableMap<String, MutableEditsLesson>> =
        mutableMapOf()
    private val allReviewBanks: MutableMap<HskLevel, MutableMap<String, MutableList<ReviewItem>>> =
        mutableMapOf()

    val pinyinGenerator: PinyinGenerator

    init {
        val rawDataJson = readAssetText("hsk_data.json")
        val wordPyJson = readAssetText("word_py_map.json")
        val charPyJson = readAssetText("char_py_map.json")

        val baseWordMap = parseStringMap(wordPyJson).toMutableMap()
        val baseCharMap = parseStringMap(charPyJson)

        parseAllData(rawDataJson)

        // Enrich word map slightly with built-in HSK1/HSK2 vocabulary for even better offline pinyin
        allData.values.forEach { levelLessons ->
            levelLessons.values.forEach { ld ->
                ld.words.forEach { item ->
                    val zhKey = item.zh.trim()
                    if (zhKey.isNotEmpty() && !baseWordMap.containsKey(zhKey) && !zhKey.contains("(") && !zhKey.contains("/")) {
                        baseWordMap[zhKey] = item.py
                    }
                }
            }
        }

        pinyinGenerator = PinyinGenerator(baseWordMap, baseCharMap)

        HskLevel.entries.forEach { level ->
            allCustomData[level] = loadCustomData(level)
            allEditsData[level] = loadEditsData(level)
            allReviewBanks[level] = loadReviewBank(level)
            mergeCustomAndEdits(level)
        }
    }

    private data class MutableLessonData(
        val words: MutableList<VocabItem>,
        val sentences: MutableList<VocabItem>
    )

    private data class MutableCustomLesson(
        val words: MutableList<VocabItem> = mutableListOf(),
        val sentences: MutableList<VocabItem> = mutableListOf()
    )

    private data class MutableEditsLesson(
        val words: MutableMap<Int, VocabItem> = mutableMapOf(),
        val sentences: MutableMap<Int, VocabItem> = mutableMapOf()
    )

    fun getActiveLevel(): HskLevel =
        HskLevel.fromCode(prefs.getString(ACTIVE_LEVEL_KEY, HskLevel.HSK1.code))

    fun saveActiveLevel(level: HskLevel) {
        prefs.edit().putString(ACTIVE_LEVEL_KEY, level.code).apply()
    }

    fun getLessonNames(level: HskLevel): List<String> =
        allData[level]?.keys?.toList().orEmpty()

    fun getLessonData(level: HskLevel, lesson: String): LessonData? {
        val ld = allData[level]?.get(lesson) ?: return null
        return LessonData(
            words = ld.words.toList(),
            sentences = ld.sentences.toList()
        )
    }

    fun getItems(level: HskLevel, lesson: String, mode: QuizMode): List<VocabItem> {
        val ld = allData[level]?.get(lesson) ?: return emptyList()
        return if (mode == QuizMode.WORDS) ld.words.toList() else ld.sentences.toList()
    }

    fun getReviewBank(level: HskLevel): Map<String, List<ReviewItem>> =
        allReviewBanks[level]?.mapValues { it.value.toList() }.orEmpty()

    fun getReviewItems(level: HskLevel, lesson: String): List<ReviewItem> =
        allReviewBanks[level]?.get(lesson)?.toList().orEmpty()

    fun getTotalReviewCount(level: HskLevel): Int =
        allReviewBanks[level]?.values?.sumOf { it.size } ?: 0

    fun getUnmasteredCount(level: HskLevel, lesson: String, mode: QuizMode): Int =
        allReviewBanks[level]?.get(lesson)?.count { it.mode == mode } ?: 0

    fun addToReview(level: HskLevel, lesson: String, item: ReviewItem) {
        val bank = allReviewBanks.getOrPut(level) { mutableMapOf() }
        val list = bank.getOrPut(lesson) { mutableListOf() }
        val exists = list.any { it.zh == item.zh && it.vi == item.vi && it.mode == item.mode }
        if (!exists) {
            list.add(item)
            saveReviewBank(level)
        }
    }

    fun removeFromReview(level: HskLevel, lesson: String, item: ReviewItem) {
        val list = allReviewBanks[level]?.get(lesson) ?: return
        val idx = list.indexOfFirst { it.zh == item.zh && it.vi == item.vi && it.mode == item.mode }
        if (idx != -1) {
            list.removeAt(idx)
            saveReviewBank(level)
        }
    }

    fun addCustomItem(level: HskLevel, lesson: String, mode: QuizMode, item: VocabItem): Int {
        val ld = allData[level]?.get(lesson) ?: return 0
        val targetList = if (mode == QuizMode.WORDS) ld.words else ld.sentences
        targetList.add(item)

        val levelCustom = allCustomData.getOrPut(level) { mutableMapOf() }
        val customLesson = levelCustom.getOrPut(lesson) { MutableCustomLesson() }
        val customList = if (mode == QuizMode.WORDS) customLesson.words else customLesson.sentences
        customList.add(item)
        saveCustomData(level)
        return targetList.size
    }

    fun editItem(
        level: HskLevel,
        lesson: String,
        mode: QuizMode,
        index: Int,
        newItem: VocabItem
    ): Pair<VocabItem, VocabItem>? {
        val ld = allData[level]?.get(lesson) ?: return null
        val targetList = if (mode == QuizMode.WORDS) ld.words else ld.sentences
        if (index !in targetList.indices) return null

        val oldItem = targetList[index]
        targetList[index] = newItem

        val levelEdits = allEditsData.getOrPut(level) { mutableMapOf() }
        val editsLesson = levelEdits.getOrPut(lesson) { MutableEditsLesson() }
        val editsMap = if (mode == QuizMode.WORDS) editsLesson.words else editsLesson.sentences
        editsMap[index] = newItem
        saveEditsData(level)

        // Sync matching review items
        val reviewList = allReviewBanks[level]?.get(lesson)
        if (reviewList != null) {
            var changed = false
            for (i in reviewList.indices) {
                val r = reviewList[i]
                if (r.mode == mode && r.zh == oldItem.zh && r.vi == oldItem.vi) {
                    reviewList[i] = r.copy(vi = newItem.vi, zh = newItem.zh, py = newItem.py)
                    changed = true
                }
            }
            if (changed) saveReviewBank(level)
        }

        return oldItem to newItem
    }

    private fun readAssetText(name: String): String =
        appContext.assets.open(name).bufferedReader(Charsets.UTF_8).use { it.readText() }

    private fun parseStringMap(jsonText: String): Map<String, String> {
        val obj = JSONObject(jsonText)
        val out = LinkedHashMap<String, String>(obj.length())
        val keys = obj.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            out[k] = obj.optString(k, "")
        }
        return out
    }

    private fun parseAllData(jsonText: String) {
        val root = JSONObject(jsonText)
        HskLevel.entries.forEach { level ->
            val levelObj = root.optJSONObject(level.code) ?: JSONObject()
            val lessonsMap = LinkedHashMap<String, MutableLessonData>()
            val keys = levelObj.keys()
            while (keys.hasNext()) {
                val lessonName = keys.next()
                val lObj = levelObj.getJSONObject(lessonName)
                val words = parseVocabList(lObj.optJSONArray("words"))
                val sentences = parseVocabList(lObj.optJSONArray("sentences"))
                lessonsMap[lessonName] = MutableLessonData(words, sentences)
            }
            allData[level] = lessonsMap
        }
    }

    private fun parseVocabList(arr: JSONArray?): MutableList<VocabItem> {
        val list = mutableListOf<VocabItem>()
        if (arr == null) return list
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            list.add(
                VocabItem(
                    vi = obj.optString("vi", ""),
                    zh = obj.optString("zh", ""),
                    py = obj.optString("py", "")
                )
            )
        }
        return list
    }

    private fun mergeCustomAndEdits(level: HskLevel) {
        val targetData = allData[level] ?: return
        val custom = allCustomData[level].orEmpty()
        custom.forEach { (lesson, cLesson) ->
            val ld = targetData[lesson] ?: return@forEach
            cLesson.words.forEach { item ->
                if (ld.words.none { it.zh == item.zh && it.vi == item.vi }) {
                    ld.words.add(item)
                }
            }
            cLesson.sentences.forEach { item ->
                if (ld.sentences.none { it.zh == item.zh && it.vi == item.vi }) {
                    ld.sentences.add(item)
                }
            }
        }

        val edits = allEditsData[level].orEmpty()
        edits.forEach { (lesson, eLesson) ->
            val ld = targetData[lesson] ?: return@forEach
            eLesson.words.forEach { (idx, patch) ->
                if (idx in ld.words.indices) ld.words[idx] = patch
            }
            eLesson.sentences.forEach { (idx, patch) ->
                if (idx in ld.sentences.indices) ld.sentences[idx] = patch
            }
        }
    }

    private fun loadReviewBank(level: HskLevel): MutableMap<String, MutableList<ReviewItem>> {
        val result = mutableMapOf<String, MutableList<ReviewItem>>()
        val saved = prefs.getString(level.reviewKey, null) ?: return result
        try {
            val root = JSONObject(saved)
            val keys = root.keys()
            while (keys.hasNext()) {
                val lesson = keys.next()
                val arr = root.optJSONArray(lesson) ?: continue
                val list = mutableListOf<ReviewItem>()
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val mode = if (obj.optString("mode") == QuizMode.SENTENCES.key) {
                        QuizMode.SENTENCES
                    } else {
                        QuizMode.WORDS
                    }
                    list.add(
                        ReviewItem(
                            vi = obj.optString("vi", ""),
                            zh = obj.optString("zh", ""),
                            py = obj.optString("py", ""),
                            mode = mode
                        )
                    )
                }
                result[lesson] = list
            }
        } catch (_: Exception) {
        }
        return result
    }

    private fun saveReviewBank(level: HskLevel) {
        val bank = allReviewBanks[level].orEmpty()
        val root = JSONObject()
        bank.forEach { (lesson, list) ->
            val arr = JSONArray()
            list.forEach { item ->
                arr.put(
                    JSONObject().apply {
                        put("vi", item.vi)
                        put("zh", item.zh)
                        put("py", item.py)
                        put("mode", item.mode.key)
                    }
                )
            }
            root.put(lesson, arr)
        }
        prefs.edit().putString(level.reviewKey, root.toString()).apply()
    }

    private fun loadCustomData(level: HskLevel): MutableMap<String, MutableCustomLesson> {
        val result = mutableMapOf<String, MutableCustomLesson>()
        val saved = prefs.getString(level.customKey, null) ?: return result
        try {
            val root = JSONObject(saved)
            val keys = root.keys()
            while (keys.hasNext()) {
                val lesson = keys.next()
                val lObj = root.optJSONObject(lesson) ?: continue
                result[lesson] = MutableCustomLesson(
                    words = parseVocabList(lObj.optJSONArray("words")),
                    sentences = parseVocabList(lObj.optJSONArray("sentences"))
                )
            }
        } catch (_: Exception) {
        }
        return result
    }

    private fun saveCustomData(level: HskLevel) {
        val custom = allCustomData[level].orEmpty()
        val root = JSONObject()
        custom.forEach { (lesson, cLesson) ->
            val lObj = JSONObject()
            lObj.put("words", vocabListToJson(cLesson.words))
            lObj.put("sentences", vocabListToJson(cLesson.sentences))
            root.put(lesson, lObj)
        }
        prefs.edit().putString(level.customKey, root.toString()).apply()
    }

    private fun loadEditsData(level: HskLevel): MutableMap<String, MutableEditsLesson> {
        val result = mutableMapOf<String, MutableEditsLesson>()
        val saved = prefs.getString(level.editsKey, null) ?: return result
        try {
            val root = JSONObject(saved)
            val keys = root.keys()
            while (keys.hasNext()) {
                val lesson = keys.next()
                val lObj = root.optJSONObject(lesson) ?: continue
                result[lesson] = MutableEditsLesson(
                    words = parseEditsMap(lObj.optJSONObject("words")),
                    sentences = parseEditsMap(lObj.optJSONObject("sentences"))
                )
            }
        } catch (_: Exception) {
        }
        return result
    }

    private fun parseEditsMap(obj: JSONObject?): MutableMap<Int, VocabItem> {
        val out = mutableMapOf<Int, VocabItem>()
        if (obj == null) return out
        val keys = obj.keys()
        while (keys.hasNext()) {
            val idxStr = keys.next()
            val idx = idxStr.toIntOrNull() ?: continue
            val itemObj = obj.optJSONObject(idxStr) ?: continue
            out[idx] = VocabItem(
                vi = itemObj.optString("vi", ""),
                zh = itemObj.optString("zh", ""),
                py = itemObj.optString("py", "")
            )
        }
        return out
    }

    private fun saveEditsData(level: HskLevel) {
        val edits = allEditsData[level].orEmpty()
        val root = JSONObject()
        edits.forEach { (lesson, eLesson) ->
            val lObj = JSONObject()
            lObj.put("words", editsMapToJson(eLesson.words))
            lObj.put("sentences", editsMapToJson(eLesson.sentences))
            root.put(lesson, lObj)
        }
        prefs.edit().putString(level.editsKey, root.toString()).apply()
    }

    private fun vocabListToJson(list: List<VocabItem>): JSONArray {
        val arr = JSONArray()
        list.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("vi", item.vi)
                    put("zh", item.zh)
                    put("py", item.py)
                }
            )
        }
        return arr
    }

    private fun editsMapToJson(map: Map<Int, VocabItem>): JSONObject {
        val obj = JSONObject()
        map.forEach { (idx, item) ->
            obj.put(
                idx.toString(),
                JSONObject().apply {
                    put("vi", item.vi)
                    put("zh", item.zh)
                    put("py", item.py)
                }
            )
        }
        return obj
    }

    companion object {
        private const val ACTIVE_LEVEL_KEY = "luyengo_hsk_active_level_v1"
    }
}
