package com.example.a31daysofandroidai

import com.example.a31daysofandroidai.data.router.AiRequest
import com.example.a31daysofandroidai.data.router.CloudPolicy
import com.example.a31daysofandroidai.data.router.Conditions
import com.example.a31daysofandroidai.data.router.Kind
import com.example.a31daysofandroidai.data.router.Route
import com.example.a31daysofandroidai.data.router.RoutingRules
import com.example.a31daysofandroidai.data.router.route
import org.junit.Assert.assertTrue
import org.junit.Test

class RouterTest {
    private val rules = RoutingRules()
    private val good = Conditions(
        deviceReady = true,
        online = true,
        metered = false,
        powerSave = false,
        thermal = 0,
        cloudPolicy = CloudPolicy.ALLOWED,
    )

    @Test
    fun privateNeverGoesToCloud() {
        val longText = "x".repeat(10_000) // too long for device
        val r = route(AiRequest(Kind.SUMMARY, longText, private = true), good, rules)
        assertTrue(r is Route.Blocked)
    }

    @Test
    fun offlineUsesDevice() {
        val r = route(AiRequest(Kind.SUMMARY, "hello"), good.copy(online = false), rules)
        assertTrue(r is Route.Device)
    }

    @Test
    fun notDownloadedUsesCloud() {
        val r = route(AiRequest(Kind.SHORT, "hello"), good.copy(deviceReady = false), rules)
        assertTrue(r is Route.Cloud)
    }

    @Test
    fun wifiOnlyOnMobileDataUsesDevice() {
        val c = good.copy(metered = true, cloudPolicy = CloudPolicy.WIFI_ONLY)
        assertTrue(route(AiRequest(Kind.SUMMARY, "hello"), c, rules) is Route.Device)
    }
}
