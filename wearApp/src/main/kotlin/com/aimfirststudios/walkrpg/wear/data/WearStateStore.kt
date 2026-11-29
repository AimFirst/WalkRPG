package com.aimfirststudios.walkrpg.wear.data

import android.content.Context
import com.aimfirststudios.walkrpg.wear.contract.WearSnapshotCodec
import com.aimfirststudios.walkrpg.wear.contract.WearStateSnapshot
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object WearStateStore {
    private const val PREFS_NAME = "kinhearth_wear_state"
    private const val KEY_SNAPSHOT_JSON = "snapshot_json"

    private val _snapshotFlow = MutableStateFlow<WearStateSnapshot?>(null)

    fun observe(context: Context): StateFlow<WearStateSnapshot?> {
        if (_snapshotFlow.value == null) {
            _snapshotFlow.value = load(context)
        }
        return _snapshotFlow.asStateFlow()
    }

    fun load(context: Context): WearStateSnapshot {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_SNAPSHOT_JSON, null).orEmpty()
        val parsed = WearSnapshotCodec.decode(raw) ?: WearStateSnapshot()
        _snapshotFlow.value = parsed
        return parsed
    }

    fun save(context: Context, snapshot: WearStateSnapshot) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_SNAPSHOT_JSON, WearSnapshotCodec.encode(snapshot)).apply()
        _snapshotFlow.value = snapshot
    }
}
