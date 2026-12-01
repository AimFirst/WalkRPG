package com.aimfirststudios.kinhearth.wear.sync

import androidx.wear.tiles.TileService
import com.aimfirststudios.kinhearth.wear.data.WearStateStore
import com.aimfirststudios.kinhearth.wear.tile.KinhearthTileService
import com.google.android.gms.wearable.DataEvent
import com.google.android.gms.wearable.DataEventBuffer
import com.google.android.gms.wearable.DataMapItem
import com.google.android.gms.wearable.WearableListenerService
import com.aimfirststudios.walkrpg.wear.contract.WearSnapshotCodec
import com.aimfirststudios.walkrpg.wear.contract.WearSyncPaths

class KinhearthDataListenerService : WearableListenerService() {

    override fun onDataChanged(dataEvents: DataEventBuffer) {
        var updated = false
        for (event in dataEvents) {
            if (event.type == DataEvent.TYPE_CHANGED &&
                event.dataItem.uri.path == WearSyncPaths.STATUS_DATA_PATH
            ) {
                val rawJson = DataMapItem.fromDataItem(event.dataItem).dataMap
                    .getString(WearSyncPaths.STATUS_JSON_KEY)
                    .orEmpty()
                val snapshot = WearSnapshotCodec.decode(rawJson)
                if (snapshot != null) {
                    WearStateStore.save(applicationContext, snapshot)
                    updated = true
                }
            }
        }
        if (updated) {
            TileService.getUpdater(applicationContext)
                .requestUpdate(KinhearthTileService::class.java)
        }
    }
}
