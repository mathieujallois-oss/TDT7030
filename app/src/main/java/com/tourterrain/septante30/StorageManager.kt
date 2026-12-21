package com.tourterrain.septante30

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

object StorageManager {
    private const val PREFS_NAME = "tour_terrain_7030_prefs"
    private const val KEY_ITEMS = "catalog_items_v1"
    private const val KEY_META = "sheet_meta_v1"
    private const val KEY_WEEK_PREFIX = "week_data_"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadItems(context: Context): MutableList<MeasureItem> {
        val raw = prefs(context).getString(KEY_ITEMS, null) ?: return DefaultCatalog.createDefaultItems()
        return try {
            val arr = JSONArray(raw)
            val list = mutableListOf<MeasureItem>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                list.add(
                    MeasureItem(
                        id = o.optString("id", "item_${i + 1}"),
                        number = o.optInt("number", i + 1),
                        category = o.optString("category", DefaultCatalog.CATEGORIES[0]),
                        pillar = o.optString("pillar", "S"),
                        title = o.optString("title", ""),
                        orangeThreshold = o.optString("orange", ""),
                        redThreshold = o.optString("red", "")
                    )
                )
            }
            if (list.isEmpty()) DefaultCatalog.createDefaultItems() else list
        } catch (_: Exception) {
            DefaultCatalog.createDefaultItems()
        }
    }

    fun saveItems(context: Context, items: List<MeasureItem>) {
        val arr = JSONArray()
        for (it in items) {
            val o = JSONObject()
            o.put("id", it.id)
            o.put("number", it.number)
            o.put("category", it.category)
            o.put("pillar", it.pillar)
            o.put("title", it.title)
            o.put("orange", it.orangeThreshold)
            o.put("red", it.redThreshold)
            arr.put(o)
        }
        prefs(context).edit().putString(KEY_ITEMS, arr.toString()).apply()
    }

    fun loadMeta(context: Context): SheetMeta {
        val raw = prefs(context).getString(KEY_META, null) ?: return SheetMeta()
        return try {
            val o = JSONObject(raw)
            SheetMeta(
                poste = o.optString("poste", ""),
                nom = o.optString("nom", ""),
                defaultEmail = o.optString("email", ""),
                parcours = o.optString("parcours", "")
            )
        } catch (_: Exception) {
            SheetMeta()
        }
    }

    fun saveMeta(context: Context, meta: SheetMeta) {
        val o = JSONObject()
        o.put("poste", meta.poste)
        o.put("nom", meta.nom)
        o.put("email", meta.defaultEmail)
        o.put("parcours", meta.parcours)
        prefs(context).edit().putString(KEY_META, o.toString()).apply()
    }

    fun loadWeek(context: Context, weekKey: String): WeekData {
        val wd = WeekData(weekKey)
        val raw = prefs(context).getString(KEY_WEEK_PREFIX + weekKey, null) ?: return wd
        return try {
            val root = JSONObject(raw)
            val durs = root.optJSONArray("durations")
            if (durs != null) {
                for (d in 0 until minOf(5, durs.length())) {
                    wd.durationsMin[d] = durs.optInt(d, 0)
                }
            }
            val daysArr = root.optJSONArray("days")
            if (daysArr != null) {
                for (d in 0 until minOf(5, daysArr.length())) {
                    val dayObj = daysArr.optJSONObject(d) ?: continue
                    val keys = dayObj.keys()
                    while (keys.hasNext()) {
                        val id = keys.next()
                        val eObj = dayObj.optJSONObject(id) ?: continue
                        wd.days[d][id] = DayEntry(
                            actions = eObj.optInt("a", 0),
                            constats = eObj.optInt("c", 0),
                            manualStatus = eObj.optString("s", "AUTO")
                        )
                    }
                }
            }
            val commArr = root.optJSONArray("comments")
            if (commArr != null) {
                for (d in 0 until minOf(5, commArr.length())) {
                    val dayComm = commArr.optJSONArray(d) ?: continue
                    for (i in 0 until dayComm.length()) {
                        val cObj = dayComm.optJSONObject(i) ?: continue
                        wd.comments[d].add(
                            CommentNote(
                                id = cObj.optString("id", "c_$i"),
                                color = cObj.optString("color", "GREEN"),
                                text = cObj.optString("text", ""),
                                time = cObj.optString("time", "")
                            )
                        )
                    }
                }
            }
            wd
        } catch (_: Exception) {
            wd
        }
    }

    fun saveWeek(context: Context, weekData: WeekData) {
        val root = JSONObject()
        val durs = JSONArray()
        for (d in 0 until 5) durs.put(weekData.durationsMin[d])
        root.put("durations", durs)

        val daysArr = JSONArray()
        for (d in 0 until 5) {
            val dayObj = JSONObject()
            for ((id, entry) in weekData.days[d]) {
                if (entry.actions == 0 && entry.constats == 0 && entry.manualStatus == "AUTO") continue
                val eObj = JSONObject()
                eObj.put("a", entry.actions)
                eObj.put("c", entry.constats)
                eObj.put("s", entry.manualStatus)
                dayObj.put(id, eObj)
            }
            daysArr.put(dayObj)
        }
        root.put("days", daysArr)

        val commArr = JSONArray()
        for (d in 0 until 5) {
            val dayComm = JSONArray()
            for (note in weekData.comments[d]) {
                val cObj = JSONObject()
                cObj.put("id", note.id)
                cObj.put("color", note.color)
                cObj.put("text", note.text)
                cObj.put("time", note.time)
                dayComm.put(cObj)
            }
            commArr.put(dayComm)
        }
        root.put("comments", commArr)

        prefs(context).edit().putString(KEY_WEEK_PREFIX + weekData.weekKey, root.toString()).apply()
    }
}
