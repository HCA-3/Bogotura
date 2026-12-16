package com.example.bogoruta.core.platform

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform
