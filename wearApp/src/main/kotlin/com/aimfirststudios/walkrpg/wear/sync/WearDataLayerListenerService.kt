package com.aimfirststudios.walkrpg.wear.sync

import androidx.wear.tiles.TileService
import com.aimfirststudios.walkrpg.wear.contract.WearSnapshotCodec
import com.aimfirststudios.walkrpg.wear.contract.WearSyncPaths
import com.aimfirststudios.walkrpg.wear.data.WearStateStore
import com.aimfirststudios.walkrpg.wear.tile.KinhearthTileService
import com.google.android.gms.wearable.DataEvent
import com.google.android.gms.wearable.DataEventBuffer
import com.google.android.gms.wearable.DataMapItem
import com.google.android.gms.wearable.WearableListenerService

class WearDataLayerListenerService : WearableListenerService() {

    override fun onDataChanged(dataEvents: DataEventBuffer) {
        var updated = false
        for (event in dataEvents) {
            if (event.type == DataEvent.TYPE_CHANGED &&
                event.dataItem.uri.path == WearSyncPaths.STATE_DATA_PATH
            ) {
                val rawJson = DataMapItem.fromDataItem(event.dataItem).dataMap
                    .getString(WearSyncPaths.STATE_JSON_KEY)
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
