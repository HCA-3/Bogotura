package com.example.bogoruta

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform
