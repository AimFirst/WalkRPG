package com.aimfirststudios.walkrpg.config

actual fun getPlatformAppConfig(): PlatformAppConfig = PlatformAppConfig(
    supabaseUrl = WasmAppSecrets.SUPABASE_URL,
    supabaseAnonKey = WasmAppSecrets.SUPABASE_ANON_KEY,
)
