package com.aimfirststudios.walkrpg.wear.contract

/**
 * Canonical Wearable Data Layer paths and keys shared between `:composeApp` and `:wearApp`.
 */
object WearSyncPaths {
    const val STATUS_DATA_PATH: String = "/kinhearth/status"
    const val STATUS_JSON_KEY: String = "snapshot_json"
    const val STATUS_TIMESTAMP_KEY: String = "updated_at_epoch_millis"
    const val SYNC_REQUEST_MESSAGE_PATH: String = "/kinhearth/sync_request"
    const val TRIGGER_AUTO_MARCH_MESSAGE_PATH: String = "/kinhearth/trigger_auto_march"
    const val OPEN_PHONE_APP_MESSAGE_PATH: String = "/kinhearth/open_phone_app"
}
