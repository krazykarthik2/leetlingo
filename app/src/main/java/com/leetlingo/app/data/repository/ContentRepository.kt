package com.leetlingo.app.data.repository

import android.content.Context
import com.leetlingo.app.data.model.*
import com.leetlingo.app.network.BackendSyncClient
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject

/**
 * ContentRepository loads decoupled JSON content from backend with bundled asset fallback.
 * Content can be refreshed, added or ingested dynamically via AI agents.
 */
class ContentRepository(private val context: Context) {

    fun loadReels(): List<ReelProblem> {
        val jsonString = runBlocking { BackendSyncClient.fetchReels() }
            ?.takeIf { it.isNotBlank() && it.trim() != "[]" }
            ?: readAsset("content/reels/reels.json")
            ?: return emptyList()

        val jsonArray = JSONArray(jsonString)
        val list = mutableListOf<ReelProblem>()

        for (i in 0 until jsonArray.length()) {
            val obj = jsonArray.getJSONObject(i)
            val optionsArray = obj.optJSONArray("options") ?: JSONArray()
            val options = mutableListOf<Option>()
            for (j in 0 until optionsArray.length()) {
                val opt = optionsArray.getJSONObject(j)
                options.add(
                    Option(
                        id = opt.optString("id", "opt_${j + 1}"),
                        title = opt.optString("title", ""),
                        description = opt.optString("description", ""),
                        isCorrect = opt.optBoolean("isCorrect", false),
                        explanation = opt.optString("explanation", "")
                    )
                )
            }

            val kwArray = obj.optJSONArray("pseudoKeywords") ?: JSONArray()
            val keywords = (0 until kwArray.length()).map { kwArray.getString(it) }

            list.add(
                ReelProblem(
                    id = obj.getString("id"),
                    title = obj.getString("title"),
                    category = obj.optString("category", "algorithmic"),
                    difficulty = obj.optString("difficulty", "Medium"),
                    topic = obj.optString("topic", "Algorithms"),
                    statement = obj.getString("statement"),
                    inputSample = obj.optString("inputSample", ""),
                    outputSample = obj.optString("outputSample", ""),
                    patternTag = obj.optString("patternTag", ""),
                    options = options,
                    pseudoKeywords = keywords,
                    pseudoHint = obj.optString("pseudoHint", ""),
                    pythonSolution = obj.optString("pythonSolution", ""),
                    leetCodeSlug = obj.optString("leetCodeSlug", ""),
                    problemVisual = parseVisualSpec(obj.optJSONObject("problemVisual")),
                    solutionVisual = parseVisualSpec(obj.optJSONObject("solutionVisual"))
                )
            )
        }
        return list
    }

    private fun parseVisualSpec(visualObj: JSONObject?): ReelVisualSpec? {
        if (visualObj == null) return null
        val blockTypeRaw = visualObj.optString("blockType", "").uppercase()
        val blockType = VisualBlockType.entries.firstOrNull { it.name == blockTypeRaw } ?: return null
        val stepsArray = visualObj.optJSONArray("steps") ?: return null
        if (stepsArray.length() == 0) return null

        val steps = mutableListOf<VisualStep>()
        for (i in 0 until stepsArray.length()) {
            val s = stepsArray.optJSONObject(i) ?: continue
            val caption = s.optString("caption", "").trim()
            if (caption.isEmpty()) continue

            val arrayVals = parseStringList(s.optJSONArray("array"))
            val nodesVals = parseStringList(s.optJSONArray("nodes"))
            val stackVals = parseStringList(s.optJSONArray("stackItems"))
            val dpVals = parseStringList(s.optJSONArray("dpValues"))
            val activeArr = s.optJSONArray("activeIndices")
            val activeSet = if (activeArr != null) {
                (0 until activeArr.length()).mapNotNull { idx ->
                    activeArr.optInt(idx, -1).takeIf { it >= 0 }
                }.toSet()
            } else {
                emptySet()
            }
            val midIdx = if (s.has("midIdx") && !s.isNull("midIdx")) s.optInt("midIdx") else null
            val badge = if (s.has("badge") && !s.isNull("badge")) s.optString("badge").takeIf { it.isNotBlank() } else null

            steps.add(
                VisualStep(
                    caption = caption,
                    badge = badge,
                    array = arrayVals,
                    leftIdx = s.optInt("leftIdx", 0).coerceAtLeast(0),
                    rightIdx = s.optInt("rightIdx", (arrayVals.size - 1).coerceAtLeast(0)).coerceAtLeast(0),
                    midIdx = midIdx?.takeIf { it >= 0 },
                    nodes = nodesVals,
                    activeIndices = activeSet,
                    stackItems = stackVals,
                    stackLabel = s.optString("stackLabel", "Stack").ifBlank { "Stack" },
                    dpValues = dpVals,
                    activeIndex = s.optInt("activeIndex", 0).coerceAtLeast(0)
                )
            )
        }

        if (steps.isEmpty()) return null
        return ReelVisualSpec(
            title = visualObj.optString("title", "").ifBlank { "Interactive Trace" },
            blockType = blockType,
            interactivePrompt = visualObj.optString("interactivePrompt", "Tap cells or step through to explore."),
            steps = steps
        )
    }

    private fun parseStringList(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).map { idx ->
            val v = arr.get(idx)
            v.toString()
        }
    }

    fun loadConcepts(): List<Concept> {
        val jsonString = runBlocking { BackendSyncClient.fetchConcepts() }
            ?.takeIf { it.isNotBlank() && it.trim() != "[]" }
            ?: readAsset("content/concepts/concepts.json")
            ?: return emptyList()
        val array = JSONArray(jsonString)
        val list = mutableListOf<Concept>()
        for (i in 0 until array.length()) {
            val obj = array.getJSONObject(i)
            val whenArray = obj.getJSONArray("whenToUse")
            val whenList = (0 until whenArray.length()).map { whenArray.getString(it) }
            val prereqArray = obj.getJSONArray("prerequisites")
            val prereqList = (0 until prereqArray.length()).map { prereqArray.getString(it) }
            val pReelArray = obj.getJSONArray("practiceReelIds")
            val pReelList = (0 until pReelArray.length()).map { pReelArray.getString(it) }

            list.add(
                Concept(
                    id = obj.getString("id"),
                    name = obj.getString("name"),
                    topic = obj.getString("topic"),
                    tagline = obj.getString("tagline"),
                    coreIdea = obj.getString("coreIdea"),
                    whenToUse = whenList,
                    prerequisites = prereqList,
                    practiceReelIds = pReelList
                )
            )
        }
        return list
    }

    fun loadWeaknessProfile(userId: String = "karthik"): WeaknessProfile {
        val jsonString = runBlocking { BackendSyncClient.fetchWeaknesses(userId) }
            ?: return WeaknessProfile(emptyList(), "Tap 'I don't know yet' on any Reel to track weak topics here.")
        val obj = JSONObject(jsonString)
        val topicsArray = obj.getJSONArray("topics")
        val topics = mutableListOf<WeaknessTopic>()
        for (i in 0 until topicsArray.length()) {
            val t = topicsArray.getJSONObject(i)
            topics.add(
                WeaknessTopic(
                    name = t.getString("name"),
                    masteryScore = t.getInt("masteryScore"),
                    attempted = t.getInt("attempted"),
                    won = t.getInt("won"),
                    isBiggestBleed = t.getBoolean("isBiggestBleed")
                )
            )
        }
        return WeaknessProfile(topics, obj.getString("summary"))
    }

    private fun readAsset(path: String): String? {
        return try {
            context.assets.open(path).bufferedReader().use { it.readText() }
        } catch (e: Exception) {
            null
        }
    }
}
