package com.aimfirststudios.walkrpg.config

actual fun getPlatformAppConfig(): PlatformAppConfig = PlatformAppConfig(
    supabaseUrl = System.getProperty("SUPABASE_URL")
        ?: System.getenv("SUPABASE_URL")
        ?: "https://your-project-ref.supabase.co",
    supabaseAnonKey = System.getProperty("SUPABASE_ANON_KEY")
        ?: System.getenv("SUPABASE_ANON_KEY")
        ?: "your-supabase-anon-key",
)
