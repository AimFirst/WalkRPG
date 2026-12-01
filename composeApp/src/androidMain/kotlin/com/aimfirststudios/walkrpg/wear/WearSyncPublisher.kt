package com.aimfirststudios.walkrpg.wear

import android.content.Context
import com.aimfirststudios.walkrpg.domain.wear.WearSyncBridge
import com.aimfirststudios.walkrpg.wear.contract.WearSnapshotCodec
import com.aimfirststudios.walkrpg.wear.contract.WearStateSnapshot
import com.aimfirststudios.walkrpg.wear.contract.WearSyncPaths
import com.google.android.gms.wearable.PutDataMapRequest
import com.google.android.gms.wearable.Wearable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

/**
 * Pushes compact JSON [WearStateSnapshot] updates to the paired Wear OS watch via `/kinhearth/status`.
 */
class WearSyncPublisher(
    private val context: Context,
) : WearSyncBridge {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val prefs by lazy {
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    override fun pushStateSnapshot(snapshot: WearStateSnapshot) {
        val encoded = WearSnapshotCodec.encode(snapshot)
        prefs.edit().putString(KEY_LAST_SNAPSHOT, encoded).apply()

        scope.launch {
            runCatching {
                val request = PutDataMapRequest.create(WearSyncPaths.STATUS_DATA_PATH).apply {
                    dataMap.putString(WearSyncPaths.STATUS_JSON_KEY, encoded)
                    dataMap.putLong(WearSyncPaths.STATUS_TIMESTAMP_KEY, snapshot.updatedAtEpochMillis)
                }.asPutDataRequest().setUrgent()

                Wearable.getDataClient(appContext).putDataItem(request).await()
            }
        }
    }

    fun lastCachedSnapshot(): WearStateSnapshot {
        val raw = prefs.getString(KEY_LAST_SNAPSHOT, null).orEmpty()
        return WearSnapshotCodec.decode(raw) ?: WearStateSnapshot()
    }

    companion object {
        private const val PREFS_NAME = "kinhearth_phone_wear_cache"
        private const val KEY_LAST_SNAPSHOT = "last_snapshot_json"
    }
}
