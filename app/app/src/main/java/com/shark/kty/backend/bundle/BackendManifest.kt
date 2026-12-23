package com.shark.kty.backend.bundle

import com.shark.kty.backend.manager.ManagerPolicy
import com.shark.kty.backend.model.BackendDescriptor
import com.shark.kty.backend.model.BackendId
import com.shark.kty.backend.model.BackendProfile
import com.shark.kty.backend.model.BackendStatus
import com.shark.kty.backend.model.ExecutionContext
import com.shark.kty.backend.model.FieldMatcher
import com.shark.kty.backend.model.MatchSpec
import com.shark.kty.backend.verify.VerifySpec
import org.json.JSONArray
import org.json.JSONObject

object BackendManifest {
    private val PROFILE_ID = Regex("^[a-z0-9_]+$")
    private val CASE_INSENSITIVE = setOf("manufacturer", "brand", "arch")

    fun parse(raw: JSONObject): BackendDescriptor {
        val schema = raw.optInt("schema", 1)
        require(schema == 1) { "unsupported backend schema: $schema" }
        val id = BackendId.parse(raw.getString("id"))
        val displayName = raw.getString("displayName")
        val status = BackendStatus.parse(raw.getString("status"))
            ?: error("invalid backend status")
        val entry = raw.getString("entry")
        val profilesJson = raw.getJSONArray("profiles")
        require(profilesJson.length() > 0) { "backend $id has no profiles" }
        val profiles = (0 until profilesJson.length()).map { i ->
            parseProfile(profilesJson.getJSONObject(i))
        }
        return BackendDescriptor(
            schema = schema,
            id = id,
            displayName = displayName,
            status = status,
            entry = entry,
            adapter = raw.optString("adapter").takeIf { it.isNotBlank() },
            profiles = profiles,
            source = raw.optString("source").takeIf { it.isNotBlank() },
            license = raw.optString("license").takeIf { it.isNotBlank() },
        )
    }

    private fun parseProfile(obj: JSONObject): BackendProfile {
        val id = obj.getString("id")
        require(PROFILE_ID.matches(id)) { "invalid profile id: $id" }
        val context = ExecutionContext.parse(obj.getString("context"))
            ?: error("invalid context for profile $id")
        val match = parseMatch(obj.getJSONObject("match"))
        val args = obj.optJSONArray("args")?.let { array ->
            (0 until array.length()).map { array.getString(it) }
        } ?: emptyList()
        val env = obj.optJSONObject("env")?.let { objectToMap(it) } ?: emptyMap()
        val managerPolicy = obj.optJSONObject("managerPolicy")?.let { parseManagerPolicy(it) }
        val loadPolicy = obj.optString("loadPolicy").takeIf { it.isNotBlank() }
        if (loadPolicy != null) {
            require(loadPolicy in setOf("ksu_late_load", "legacy_prebound")) {
                "unsupported loadPolicy: $loadPolicy"
            }
        }
        val verify = parseVerify(obj.getJSONObject("verify"))
        val timeoutMs = obj.optLong("timeoutMs", 180_000L)
        require(timeoutMs > 0) { "timeoutMs must be positive" }
        return BackendProfile(
            id = id,
            context = context,
            match = match,
            args = args,
            env = env,
            managerPolicy = managerPolicy,
            loadPolicy = loadPolicy,
            verify = verify,
            timeoutMs = timeoutMs,
            entry = obj.optString("entry").takeIf { it.isNotBlank() },
            notes = obj.optString("notes").takeIf { it.isNotBlank() },
            capabilities = obj.optJSONArray("capabilities")?.let { array ->
                (0 until array.length()).map { array.getString(it) }.toSet()
            } ?: emptySet(),
        )
    }

    private fun parseMatch(obj: JSONObject): MatchSpec {
        require(obj.length() > 0) { "match must not be empty" }
        val fields = linkedMapOf<String, FieldMatcher>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            require(key in MATCH_FIELDS) { "unknown match field: $key" }
            val value = obj.get(key)
            fields[key] = parseMatcher(value, key in CASE_INSENSITIVE)
        }
        return MatchSpec(fields)
    }

    private fun parseMatcher(value: Any?, ignoreCase: Boolean): FieldMatcher = when (value) {
        is String -> {
            if (value.startsWith("regex:")) FieldMatcher.RegexMatcher(Regex(value.removePrefix("regex:")))
            else FieldMatcher.Exact(setOf(value), ignoreCase)
        }
        is Number, is Boolean -> FieldMatcher.Exact(setOf(value.toString()), ignoreCase)
        is JSONArray -> FieldMatcher.Exact(
            (0 until value.length()).map { value.get(it).toString() }.toSet(),
            ignoreCase,
        )
        is JSONObject -> {
            when {
                value.has("regex") -> FieldMatcher.RegexMatcher(Regex(value.getString("regex")))
                value.has("exact") -> {
                    val exact = value.get("exact")
                    val values = if (exact is JSONArray) {
                        (0 until exact.length()).map { exact.get(it).toString() }.toSet()
                    } else {
                        setOf(exact.toString())
                    }
                    FieldMatcher.Exact(values, ignoreCase)
                }
                else -> error("unsupported matcher object")
            }
        }
        else -> error("unsupported matcher value: $value")
    }

    private fun parseManagerPolicy(obj: JSONObject): ManagerPolicy = ManagerPolicy(
        required = obj.optBoolean("required", true),
        supported = obj.optJSONArray("supported")?.let { array ->
            (0 until array.length()).map { array.getString(it) }
        } ?: emptyList(),
        default = obj.optString("default").takeIf { it.isNotBlank() },
    )

    private fun parseVerify(obj: JSONObject): VerifySpec {
        val type = obj.getString("type")
        require(type in setOf("uid0", "managerLive", "kernelMarker", "custom")) {
            "unsupported verify type: $type"
        }
        val command = obj.optJSONArray("command")?.let { array ->
            (0 until array.length()).map { array.getString(it) }
        }
        return VerifySpec(
            type = type,
            manager = obj.optString("manager").takeIf { it.isNotBlank() },
            marker = obj.optString("marker").takeIf { it.isNotBlank() },
            command = command,
            requireUid0 = obj.optBoolean("requireUid0", false),
            timeoutMs = obj.optLong("timeoutMs", 20_000L),
        )
    }

    private fun objectToMap(obj: JSONObject): Map<String, String> {
        val out = linkedMapOf<String, String>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            out[key] = obj.get(key).toString()
        }
        return out
    }

    private val MATCH_FIELDS = setOf(
        "kernelRelease",
        "kernelSeries",
        "arch",
        "sdk",
        "manufacturer",
        "brand",
        "model",
        "fingerprint",
    )
}
