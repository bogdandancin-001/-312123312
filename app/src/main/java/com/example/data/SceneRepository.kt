package com.example.data

import android.content.Context
import com.example.model.EchosphereScene
import com.example.model.GravityMode
import com.example.model.GravityWell
import com.example.model.HarmonicString
import com.example.model.InitialOrbSpec
import com.example.model.MusicalScale
import com.example.model.ResonatorNode
import com.example.model.VoiceType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class SceneRepository(private val context: Context) {

    private val scenesFile: File
        get() = File(context.filesDir, "echosphere_saved_scenes.json")

    suspend fun loadSavedScenes(): List<EchosphereScene> = withContext(Dispatchers.IO) {
        if (!scenesFile.exists()) return@withContext emptyList()
        try {
            val raw = scenesFile.readText()
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    decodeScene(arr.getJSONObject(i))?.let(::add)
                }
            }.sortedByDescending { it.createdAtMillis }
        } catch (_: Throwable) {
            emptyList()
        }
    }

    suspend fun saveScene(scene: EchosphereScene): List<EchosphereScene> = withContext(Dispatchers.IO) {
        val existing = loadSavedScenes().filterNot { it.id == scene.id }
        val updated = listOf(scene) + existing
        writeScenes(updated)
        updated
    }

    suspend fun deleteScene(sceneId: String): List<EchosphereScene> = withContext(Dispatchers.IO) {
        val updated = loadSavedScenes().filterNot { it.id == sceneId }
        writeScenes(updated)
        updated
    }

    private fun writeScenes(scenes: List<EchosphereScene>) {
        try {
            val arr = JSONArray()
            scenes.forEach { arr.put(encodeScene(it)) }
            scenesFile.writeText(arr.toString())
        } catch (_: Throwable) {
            // Ignore write errors on constrained environments
        }
    }

    private fun encodeScene(scene: EchosphereScene): JSONObject = JSONObject().apply {
        put("id", scene.id)
        put("name", scene.name)
        put("description", scene.description)
        put("gravityMode", scene.gravityMode.name)
        put("scale", scene.scale.name)
        put("gravityStrength", scene.gravityStrength.toDouble())
        put("echoMix", scene.echoMix.toDouble())
        put("speedScale", scene.speedScale.toDouble())
        put("createdAtMillis", scene.createdAtMillis)

        put("nodes", JSONArray().apply {
            scene.nodes.forEach { n ->
                put(JSONObject().apply {
                    put("id", n.id)
                    put("x", n.x.toDouble())
                    put("y", n.y.toDouble())
                    put("radius", n.radius.toDouble())
                    put("noteIndex", n.noteIndex)
                    put("voice", n.voice.name)
                })
            }
        })

        put("strings", JSONArray().apply {
            scene.strings.forEach { s ->
                put(JSONObject().apply {
                    put("id", s.id)
                    put("x1", s.x1.toDouble())
                    put("y1", s.y1.toDouble())
                    put("x2", s.x2.toDouble())
                    put("y2", s.y2.toDouble())
                    put("noteIndex", s.noteIndex)
                })
            }
        })

        put("wells", JSONArray().apply {
            scene.wells.forEach { w ->
                put(JSONObject().apply {
                    put("id", w.id)
                    put("x", w.x.toDouble())
                    put("y", w.y.toDouble())
                    put("strength", w.strength.toDouble())
                    put("isRepulsor", w.isRepulsor)
                })
            }
        })

        put("orbs", JSONArray().apply {
            scene.initialOrbs.forEach { o ->
                put(JSONObject().apply {
                    put("x", o.x.toDouble())
                    put("y", o.y.toDouble())
                    put("vx", o.vx.toDouble())
                    put("vy", o.vy.toDouble())
                    put("colorIndex", o.colorIndex)
                })
            }
        })
    }

    private fun decodeScene(obj: JSONObject): EchosphereScene? = try {
        val nodesArr = obj.optJSONArray("nodes") ?: JSONArray()
        val nodes = buildList {
            for (i in 0 until nodesArr.length()) {
                val o = nodesArr.getJSONObject(i)
                add(
                    ResonatorNode(
                        id = o.getLong("id"),
                        x = o.getDouble("x").toFloat(),
                        y = o.getDouble("y").toFloat(),
                        radius = o.optDouble("radius", 0.044).toFloat(),
                        noteIndex = o.optInt("noteIndex", 0),
                        voice = VoiceType.entries.firstOrNull { it.name == o.optString("voice") }
                            ?: VoiceType.BELL
                    )
                )
            }
        }

        val stringsArr = obj.optJSONArray("strings") ?: JSONArray()
        val strings = buildList {
            for (i in 0 until stringsArr.length()) {
                val o = stringsArr.getJSONObject(i)
                add(
                    HarmonicString(
                        id = o.getLong("id"),
                        x1 = o.getDouble("x1").toFloat(),
                        y1 = o.getDouble("y1").toFloat(),
                        x2 = o.getDouble("x2").toFloat(),
                        y2 = o.getDouble("y2").toFloat(),
                        noteIndex = o.optInt("noteIndex", 2)
                    )
                )
            }
        }

        val wellsArr = obj.optJSONArray("wells") ?: JSONArray()
        val wells = buildList {
            for (i in 0 until wellsArr.length()) {
                val o = wellsArr.getJSONObject(i)
                add(
                    GravityWell(
                        id = o.getLong("id"),
                        x = o.getDouble("x").toFloat(),
                        y = o.getDouble("y").toFloat(),
                        strength = o.optDouble("strength", 1.0).toFloat(),
                        isRepulsor = o.optBoolean("isRepulsor", false)
                    )
                )
            }
        }

        val orbsArr = obj.optJSONArray("orbs") ?: JSONArray()
        val orbs = buildList {
            for (i in 0 until orbsArr.length()) {
                val o = orbsArr.getJSONObject(i)
                add(
                    InitialOrbSpec(
                        x = o.getDouble("x").toFloat(),
                        y = o.getDouble("y").toFloat(),
                        vx = o.getDouble("vx").toFloat(),
                        vy = o.getDouble("vy").toFloat(),
                        colorIndex = o.optInt("colorIndex", i)
                    )
                )
            }
        }

        EchosphereScene(
            id = obj.getString("id"),
            name = obj.getString("name"),
            description = obj.optString("description", ""),
            isBuiltIn = false,
            gravityMode = GravityMode.entries.firstOrNull { it.name == obj.optString("gravityMode") }
                ?: GravityMode.ORBIT,
            scale = MusicalScale.entries.firstOrNull { it.name == obj.optString("scale") }
                ?: MusicalScale.PENTATONIC,
            gravityStrength = obj.optDouble("gravityStrength", 0.7).toFloat(),
            echoMix = obj.optDouble("echoMix", 0.56).toFloat(),
            speedScale = obj.optDouble("speedScale", 1.0).toFloat(),
            nodes = nodes,
            strings = strings,
            wells = wells,
            initialOrbs = orbs,
            createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis())
        )
    } catch (_: Throwable) {
        null
    }
}
