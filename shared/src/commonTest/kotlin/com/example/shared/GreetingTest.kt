package com.example.shared

import kotlin.test.Test
import kotlin.test.assertTrue

class GreetingTest {
    @Test
    fun testGreeting() {
        assertTrue(Greeting.MESSAGE.contains("Hello"))
    }
}
