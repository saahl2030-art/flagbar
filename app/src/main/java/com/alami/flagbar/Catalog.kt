package com.alami.flagbar

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Handler
import android.os.Looper
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/** A sticker published from the admin panel (Supabase). */
data class CatSticker(
    val id: String,
    val nameAr: String,
    val category: String,
    val imageUrl: String,
    val imageLow: String?,
    val imageMid: String?,
    val animation: String,
    val defaultSize: Int,
    val packId: String?
) {
    /** Key used for this sticker's own settings. */
    val key: String get() = "c_$id"
}

data class CatPack(val id: String, val nameAr: String, val isFree: Boolean)

private fun JSONObject.str(k: String): String? =
    if (!has(k) || isNull(k)) null else optString(k).takeIf { it.isNotBlank() }

/**
 * Reads the sticker catalog from Supabase, keeps a copy on the phone (works offline),
 * and downloads each picture once.
 */
object Catalog {
    private const val BASE = "https://doykbydxzvbzyvkkblli.supabase.co/rest/v1"
    private const val KEY = "sb_publishable_aS2FMag99DbOZNzMxEr53w_eRPqpksO"
    private const val MAX_BYTES = 2 * 1024 * 1024

    @Volatile var stickers: List<CatSticker> = emptyList()
        private set
    @Volatile var packs: List<CatPack> = emptyList()
        private set

    private val bitmaps = HashMap<String, Bitmap>()
    private var loaded = false
    @Volatile private var refreshing = false
    private var lastFetch = 0L

    fun ensureLoaded(ctx: Context) {
        if (loaded) return
        loaded = true
        try {
            val st = File(ctx.filesDir, "catalog_stickers.json")
            val pk = File(ctx.filesDir, "catalog_packs.json")
            if (st.exists() && pk.exists()) parse(st.readText(), pk.readText())
        } catch (e: Exception) {
        }
    }

    private fun parse(stickersJson: String, packsJson: String) {
        val pArr = JSONArray(packsJson)
        val ps = mutableListOf<CatPack>()
        for (i in 0 until pArr.length()) {
            val o = pArr.getJSONObject(i)
            ps.add(CatPack(o.getString("id"), o.str("name_ar") ?: "", o.optBoolean("is_free", true)))
        }
        val visiblePacks = ps.map { it.id }.toSet()
        val sArr = JSONArray(stickersJson)
        val ss = mutableListOf<CatSticker>()
        for (i in 0 until sArr.length()) {
            val o = sArr.getJSONObject(i)
            val pack = o.str("pack_id")
            if (pack != null && pack !in visiblePacks) continue
            val url = o.str("image_url") ?: continue
            ss.add(
                CatSticker(
                    id = o.getString("id"),
                    nameAr = o.str("name_ar") ?: "",
                    category = o.str("category") ?: "other",
                    imageUrl = url,
                    imageLow = o.str("image_low"),
                    imageMid = o.str("image_mid"),
                    animation = o.str("animation") ?: "none",
                    defaultSize = o.optInt("default_size", 24),
                    packId = pack
                )
            )
        }
        packs = ps
        stickers = ss
    }

    /** Fetch the latest catalog in the background (at most every 5 minutes unless forced). */
    fun refresh(ctx: Context, force: Boolean = false, done: (Boolean) -> Unit) {
        val now = System.currentTimeMillis()
        if (refreshing || (!force && now - lastFetch < 5 * 60 * 1000)) return
        refreshing = true
        val app = ctx.applicationContext
        val main = Handler(Looper.getMainLooper())
        Thread {
            var ok = false
            try {
                val st = get("$BASE/stickers?select=*&active=eq.true&order=sort.asc,created_at.desc")
                val pk = get("$BASE/packs?select=id,name_ar,is_free&order=sort.asc")
                parse(st, pk)
                File(app.filesDir, "catalog_stickers.json").writeText(st)
                File(app.filesDir, "catalog_packs.json").writeText(pk)
                for (s in stickers) {
                    download(app, s.imageUrl)
                    s.imageLow?.let { download(app, it) }
                    s.imageMid?.let { download(app, it) }
                }
                lastFetch = System.currentTimeMillis()
                ok = true
            } catch (e: Exception) {
                ok = false
            } finally {
                refreshing = false
            }
            main.post { done(ok) }
        }.start()
    }

    private fun get(url: String): String {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 10000
        c.readTimeout = 15000
        c.setRequestProperty("apikey", KEY)
        c.setRequestProperty("Accept", "application/json")
        try {
            if (c.responseCode !in 200..299) throw RuntimeException("HTTP ${c.responseCode}")
            return c.inputStream.bufferedReader().use { it.readText() }
        } finally {
            c.disconnect()
        }
    }

    private fun fileFor(ctx: Context, url: String): File {
        val md = MessageDigest.getInstance("SHA-1").digest(url.toByteArray())
        val name = md.joinToString("") { "%02x".format(it) }
        val dir = File(ctx.filesDir, "cat")
        if (!dir.exists()) dir.mkdirs()
        return File(dir, "$name.img")
    }

    private fun download(ctx: Context, url: String) {
        if (!url.startsWith("https://")) return
        val f = fileFor(ctx, url)
        if (f.exists() && f.length() > 0) return
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 10000
        c.readTimeout = 20000
        try {
            if (c.responseCode !in 200..299) return
            val tmp = File(f.path + ".part")
            c.inputStream.use { input ->
                tmp.outputStream().use { out ->
                    val buf = ByteArray(16 * 1024)
                    var total = 0
                    while (true) {
                        val n = input.read(buf)
                        if (n < 0) break
                        total += n
                        if (total > MAX_BYTES) throw RuntimeException("too big")
                        out.write(buf, 0, n)
                    }
                }
            }
            tmp.renameTo(f)
        } finally {
            c.disconnect()
        }
    }

    /** The cached picture for a url, or null if it isn't downloaded yet. */
    fun bitmap(ctx: Context, url: String?): Bitmap? {
        if (url == null) return null
        synchronized(bitmaps) {
            bitmaps[url]?.let { return it }
            val f = fileFor(ctx, url)
            if (!f.exists()) return null
            val b = BitmapFactory.decodeFile(f.path) ?: return null
            bitmaps[url] = b
            return b
        }
    }
}
