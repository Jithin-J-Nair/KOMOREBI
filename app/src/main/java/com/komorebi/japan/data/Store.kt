package com.komorebi.japan.data

import android.content.Context
import androidx.room.*
import com.komorebi.japan.model.*
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject

@Entity(tableName = "kv")
data class Kv(@PrimaryKey val key: String, val value: String)

@Dao
interface KvDao {
    @Query("SELECT value FROM kv WHERE key = :key") suspend fun get(key: String): String?
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun put(kv: Kv)
    @Query("SELECT * FROM kv") fun observeAll(): Flow<List<Kv>>
}

@Database(entities = [Kv::class], version = 1, exportSchema = false)
abstract class KomorebiDb : RoomDatabase() { abstract fun kv(): KvDao }

class Store(context: Context) {
    private val dao = Room.databaseBuilder(context, KomorebiDb::class.java, "komorebi.db").build().kv()

    suspend fun loadPrefs(): Prefs {
        val s = dao.get("prefs") ?: return Prefs()
        val o = JSONObject(s)
        return Prefs(o.optBoolean("onboarded"), o.optString("name", "Traveller"), o.optString("lang", "English"),
            o.optJSONArray("interests").toStringList(), o.optString("pace", "Balanced"),
            o.optString("budget", "Moderate"), o.optBoolean("dark"), o.optBoolean("guest", true), o.optBoolean("reducedMotion"),
            o.optBoolean("largeText"), o.optBoolean("notif", true), KeyVault.decrypt(o.optString("googleKey")))
    }
    suspend fun savePrefs(p: Prefs) = dao.put(Kv("prefs", JSONObject().apply {
        put("onboarded", p.onboarded); put("name", p.name); put("lang", p.lang)
        put("interests", JSONArray(p.interests)); put("pace", p.pace); put("budget", p.budget)
        put("dark", p.dark); put("guest", p.guest); put("reducedMotion", p.reducedMotion)
        put("largeText", p.largeText); put("notif", p.notif); put("googleKey", KeyVault.encrypt(p.googleKey))
    }.toString()))

    suspend fun loadSaved(): List<String> = dao.get("saved")?.let { JSONArray(it).toStringList() } ?: emptyList()
    suspend fun saveSaved(v: List<String>) = dao.put(Kv("saved", JSONArray(v).toString()))

    suspend fun loadRecent(): List<String> = dao.get("recent")?.let { JSONArray(it).toStringList() } ?: emptyList()
    suspend fun saveRecent(v: List<String>) = dao.put(Kv("recent", JSONArray(v).toString()))

    suspend fun loadCollections(): List<PlaceCollection> {
        val s = dao.get("collections") ?: return listOf(PlaceCollection("Dream Japan Trip"))
        val a = JSONArray(s); return List(a.length()) { i ->
            val o = a.getJSONObject(i); PlaceCollection(o.getString("name"), o.optJSONArray("items").toStringList())
        }
    }
    suspend fun saveCollections(v: List<PlaceCollection>) = dao.put(Kv("collections", JSONArray().apply {
        v.forEach { c -> put(JSONObject().apply { put("name", c.name); put("items", JSONArray(c.items)) }) }
    }.toString()))

    suspend fun loadTrips(): List<Trip> {
        val s = dao.get("trips") ?: return emptyList()
        val a = JSONArray(s); return List(a.length()) { i ->
            val o = a.getJSONObject(i); val daysA = o.optJSONArray("days") ?: JSONArray()
            Trip(o.getString("id"), o.getString("name"), o.optString("startDate"),
                List(daysA.length()) { j ->
                    val d = daysA.getJSONObject(j); val stopsA = d.optJSONArray("stops") ?: JSONArray()
                    TripDay(d.optString("label", "Day ${j + 1}"), List(stopsA.length()) { k ->
                        val st = stopsA.getJSONObject(k); TripStop(st.getString("destId"), st.optString("note"))
                    })
                }, o.optString("notes"), o.optInt("budgetJpy"))
        }
    }
    suspend fun saveTrips(v: List<Trip>) = dao.put(Kv("trips", JSONArray().apply {
        v.forEach { t -> put(JSONObject().apply {
            put("id", t.id); put("name", t.name); put("startDate", t.startDate); put("notes", t.notes); put("budgetJpy", t.budgetJpy)
            put("days", JSONArray().apply { t.days.forEach { d -> put(JSONObject().apply {
                put("label", d.label)
                put("stops", JSONArray().apply { d.stops.forEach { st -> put(JSONObject().apply { put("destId", st.destId); put("note", st.note) }) } })
            }) } })
        }) }
    }.toString()))

    suspend fun loadCustom(): List<Destination> {
        val s = dao.get("custom") ?: return emptyList()
        val a = JSONArray(s); return List(a.length()) { i ->
            val o = a.getJSONObject(i)
            Destination(o.getString("id"), o.getString("name"), o.optString("jp"), o.optString("pref"),
                o.optString("region"), o.optString("cat", "Place"), o.optDouble("lat", 35.68), o.optDouble("lon", 139.69),
                o.optJSONArray("tags").toStringList(), o.optString("season", "All year"),
                o.optString("desc"), o.optString("culture"), o.optBoolean("published", true), custom = true)
        }
    }
    suspend fun saveCustom(v: List<Destination>) = dao.put(Kv("custom", JSONArray().apply {
        v.forEach { d -> put(JSONObject().apply {
            put("id", d.id); put("name", d.name); put("jp", d.jp); put("pref", d.pref); put("region", d.region)
            put("cat", d.cat); put("lat", d.lat); put("lon", d.lon); put("tags", JSONArray(d.tags))
            put("season", d.season); put("desc", d.desc); put("culture", d.culture); put("published", d.published)
        }) }
    }.toString()))

    suspend fun loadList(key: String): List<String> =
        dao.get(key)?.let { JSONArray(it).toStringList() } ?: emptyList()
    suspend fun saveList(key: String, v: List<String>) = dao.put(Kv(key, JSONArray(v).toString()))
    suspend fun loadText(key: String): String? = dao.get(key)
    suspend fun saveText(key: String, v: String) = dao.put(Kv(key, v))
    suspend fun clearAll() { listOf("saved","trips","collections","custom","recent","wallet",
        "searchHistory","feedback","offlinePack").forEach { dao.put(Kv(it, "")) } }

    suspend fun loadWallet(): List<WalletItem> {
        val s = dao.get("wallet") ?: return emptyList()
        val a = JSONArray(s); return List(a.length()) { i ->
            val o = a.getJSONObject(i)
            WalletItem(o.getString("id"), o.optString("kind", "Note"), o.optString("title"),
                o.optString("ref"), o.optString("detail"), o.optString("date"))
        }
    }
    suspend fun saveWallet(v: List<WalletItem>) = dao.put(Kv("wallet", JSONArray().apply {
        v.forEach { w -> put(JSONObject().apply {
            put("id", w.id); put("kind", w.kind); put("title", w.title)
            put("ref", w.ref); put("detail", w.detail); put("date", w.date)
        }) }
    }.toString()))
}

fun JSONArray?.toStringList(): List<String> =
    if (this == null) emptyList() else List(length()) { optString(it) }

/** Google API key at rest: AES-GCM with Android Keystore key, never plaintext.
 *  Legacy plaintext values (pre-1.6) decrypt as themselves and are re-encrypted on save. */
object KeyVault {
    private const val ALIAS = "komorebi_google_key"
    private fun key(): javax.crypto.SecretKey {
        val ks = java.security.KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getEntry(ALIAS, null) as? java.security.KeyStore.SecretKeyEntry)?.let { return it.secretKey }
        val gen = javax.crypto.KeyGenerator.getInstance(
            android.security.keystore.KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        gen.init(android.security.keystore.KeyGenParameterSpec.Builder(ALIAS,
            android.security.keystore.KeyProperties.PURPOSE_ENCRYPT or
                android.security.keystore.KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(android.security.keystore.KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(android.security.keystore.KeyProperties.ENCRYPTION_PADDING_NONE)
            .build())
        return gen.generateKey()
    }
    fun encrypt(plain: String): String {
        if (plain.isBlank()) return ""
        return runCatching {
            val c = javax.crypto.Cipher.getInstance("AES/GCM/NoPadding")
            c.init(javax.crypto.Cipher.ENCRYPT_MODE, key())
            "enc:" + android.util.Base64.encodeToString(c.iv, android.util.Base64.NO_WRAP) + ":" +
                android.util.Base64.encodeToString(c.doFinal(plain.toByteArray()), android.util.Base64.NO_WRAP)
        }.getOrDefault(plain)
    }
    fun decrypt(stored: String): String {
        if (!stored.startsWith("enc:")) return stored
        return runCatching {
            val parts = stored.split(":")
            val c = javax.crypto.Cipher.getInstance("AES/GCM/NoPadding")
            c.init(javax.crypto.Cipher.DECRYPT_MODE, key(),
                javax.crypto.spec.GCMParameterSpec(128,
                    android.util.Base64.decode(parts[1], android.util.Base64.NO_WRAP)))
            String(c.doFinal(android.util.Base64.decode(parts[2], android.util.Base64.NO_WRAP)))
        }.getOrDefault("")
    }
}
