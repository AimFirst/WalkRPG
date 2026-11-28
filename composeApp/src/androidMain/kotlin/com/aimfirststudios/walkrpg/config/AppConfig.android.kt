package com.aimfirststudios.walkrpg.config

import com.aimfirststudios.walkrpg.BuildConfig

actual fun getPlatformAppConfig(): PlatformAppConfig = PlatformAppConfig(
    supabaseUrl = BuildConfig.SUPABASE_URL,
    supabaseAnonKey = BuildConfig.SUPABASE_ANON_KEY,
)
