package com.whutsapp

object AppState {
    @Volatile
    var isProxyActivityVisible = false



    @Volatile
    var navigatingStartTime: Long = 0L
    @Volatile
    var isNavigatingForSetup: Boolean = false

}