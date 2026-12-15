package io.github.shaoxianshi.health.core.data.cache

import android.content.Context
import io.github.shaoxianshi.health.core.model.HealthSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** 应用私有的离线快照。只缓存规范化后的健康摘要，不缓存 API Key / Token。 */
class SnapshotCache(context: Context) {
    private val file = File(context.applicationContext.filesDir, "health_snapshot.json")

    suspend fun read(): HealthSnapshot? = withContext(Dispatchers.IO) {
        if (!file.exists()) return@withContext null
        runCatching { SnapshotCodec.decode(file.readText(Charsets.UTF_8)) }.getOrNull()
    }

    suspend fun write(snapshot: HealthSnapshot) = withContext(Dispatchers.IO) {
        val target = file
        val temp = File(target.parentFile, "${target.name}.tmp")
        runCatching {
            temp.writeText(SnapshotCodec.encode(snapshot), Charsets.UTF_8)
            if (target.exists()) target.delete()
            if (!temp.renameTo(target)) {
                temp.copyTo(target, overwrite = true)
                temp.delete()
            }
        }.onFailure {
            runCatching { temp.delete() }
        }
    }

    suspend fun clear() = withContext(Dispatchers.IO) {
        runCatching { file.delete() }
    }
}
