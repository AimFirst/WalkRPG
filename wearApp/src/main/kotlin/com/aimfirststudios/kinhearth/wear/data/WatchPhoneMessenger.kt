package com.aimfirststudios.kinhearth.wear.data

import android.content.Context
import android.net.Uri
import com.aimfirststudios.walkrpg.wear.contract.WearSnapshotCodec
import com.aimfirststudios.walkrpg.wear.contract.WearStateSnapshot
import com.aimfirststudios.walkrpg.wear.contract.WearSyncPaths
import com.google.android.gms.wearable.DataMapItem
import com.google.android.gms.wearable.Wearable
import kotlinx.coroutines.tasks.await

object WatchPhoneMessenger {

    suspend fun triggerAutoMarch(context: Context): Boolean =
        sendMessageToConnectedNodes(context, WearSyncPaths.TRIGGER_AUTO_MARCH_MESSAGE_PATH)

    suspend fun requestPhoneSync(context: Context): Boolean =
        sendMessageToConnectedNodes(context, WearSyncPaths.SYNC_REQUEST_MESSAGE_PATH)

    suspend fun openPhoneApp(context: Context): Boolean =
        sendMessageToConnectedNodes(context, WearSyncPaths.OPEN_PHONE_APP_MESSAGE_PATH)

    suspend fun fetchLatestSnapshotFromDataClient(context: Context): WearStateSnapshot? {
        return runCatching {
            val appContext = context.applicationContext
            val uri = Uri.Builder()
                .scheme("wear")
                .path(WearSyncPaths.STATUS_DATA_PATH)
                .build()
            val buffer = Wearable.getDataClient(appContext).getDataItems(uri).await()
            try {
                val item = buffer.firstOrNull() ?: return null
                val rawJson = DataMapItem.fromDataItem(item).dataMap
                    .getString(WearSyncPaths.STATUS_JSON_KEY)
                    .orEmpty()
                WearSnapshotCodec.decode(rawJson)?.also { snapshot ->
                    WearStateStore.save(appContext, snapshot)
                }
            } finally {
                buffer.release()
            }
        }.getOrNull()
    }

    private suspend fun sendMessageToConnectedNodes(context: Context, path: String): Boolean {
        return runCatching {
            val appContext = context.applicationContext
            val nodes = Wearable.getNodeClient(appContext).connectedNodes.await()
            if (nodes.isEmpty()) return false

            val messageClient = Wearable.getMessageClient(appContext)
            var sent = false
            for (node in nodes) {
                messageClient.sendMessage(node.id, path, ByteArray(0)).await()
                sent = true
            }
            sent
        }.getOrDefault(false)
    }
}
