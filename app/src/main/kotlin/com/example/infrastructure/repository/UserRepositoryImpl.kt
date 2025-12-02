package com.stayclean.infrastructure.repository

import android.content.SharedPreferences
import com.stayclean.domain.model.User
import com.stayclean.domain.repository.UserRepository
import org.json.JSONException
import org.json.JSONObject

class UserRepositoryImpl(private val prefs: SharedPreferences?) : UserRepository {
    private val keyUsers = "users_json"
    private val storage: MutableMap<String, User> = mutableMapOf()

    init {
        // Cargar usuarios desde SharedPreferences si hay datos
        try {
            val json = prefs?.getString(keyUsers, null)
            if (!json.isNullOrEmpty()) {
                val root = JSONObject(json)
                val keys = root.keys()
                while (keys.hasNext()) {
                    val id = keys.next()
                    try {
                        val o = root.optJSONObject(id) ?: continue
                        val user = User(
                            id = o.optString("id", id),
                            name = o.optString("name", ""),
                            email = o.optString("email", ""),
                            password = o.optString("password", "")
                        )
                        storage[id] = user
                    } catch (_: JSONException) {
                        // skip malformed entry
                    }
                }
            }
        } catch (_: Throwable) {
            // ignore and continue with empty storage
        }
    }

    override suspend fun findById(id: String): User? = storage[id]

    override suspend fun save(user: User) {
        storage[user.id] = user
        try {
            val json = prefs?.getString(keyUsers, null)
            val root = if (!json.isNullOrEmpty()) JSONObject(json) else JSONObject()
            val u = JSONObject()
            u.put("id", user.id)
            u.put("name", user.name)
            u.put("email", user.email)
            u.put("password", user.password)
            root.put(user.id, u)
            // usar editor explícito para no depender de KTX
            val editor = prefs?.edit()
            editor?.putString(keyUsers, root.toString())
            editor?.apply()
        } catch (_: Throwable) {
            // ignore persistence errors
        }
    }
}
