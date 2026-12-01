package com.aimfirststudios.kinhearth.wear.data

import android.content.Context
import com.aimfirststudios.walkrpg.wear.contract.WearSnapshotCodec
import com.aimfirststudios.walkrpg.wear.contract.WearStateSnapshot
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicBoolean

object WearStateStore {
    private const val PREFS_NAME = "kinhearth_wear_state"
    private const val KEY_SNAPSHOT_JSON = "snapshot_json"

    private val initialized = AtomicBoolean(false)
    private val _snapshotFlow = MutableStateFlow(WearStateSnapshot())

    fun observe(context: Context): StateFlow<WearStateSnapshot> {
        if (initialized.compareAndSet(false, true)) {
            load(context)
        }
        return _snapshotFlow.asStateFlow()
    }

    fun load(context: Context): WearStateSnapshot {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_SNAPSHOT_JSON, null).orEmpty()
        val parsed = WearSnapshotCodec.decode(raw) ?: WearStateSnapshot()
        initialized.set(true)
        _snapshotFlow.value = parsed
        return parsed
    }

    fun save(context: Context, snapshot: WearStateSnapshot) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_SNAPSHOT_JSON, WearSnapshotCodec.encode(snapshot)).apply()
        initialized.set(true)
        _snapshotFlow.value = snapshot
    }
}
