package com.aimfirststudios.walkrpg.config

data class PlatformAppConfig(
    val supabaseUrl: String,
    val supabaseAnonKey: String,
) {
    val isConfigured: Boolean
        get() = supabaseUrl.isNotBlank() &&
            supabaseAnonKey.isNotBlank() &&
            !supabaseUrl.contains("your-project-ref") &&
            supabaseAnonKey != "your-supabase-anon-key"
}

expect fun getPlatformAppConfig(): PlatformAppConfig
