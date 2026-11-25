package com.alaa.legacyrouteropener

import com.alaa.legacyrouteropener.domain.model.BannerMessage
import com.alaa.legacyrouteropener.domain.model.ValidationError
import com.alaa.legacyrouteropener.domain.repository.GatewayProvider
import com.alaa.legacyrouteropener.fakes.FakeGatewayProvider
import com.alaa.legacyrouteropener.fakes.FakeProxyServiceController
import com.alaa.legacyrouteropener.fakes.FakeProxySessionFactory
import com.alaa.legacyrouteropener.fakes.FakeSessionCookieCleaner
import com.alaa.legacyrouteropener.fakes.createTestProxyController
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

class ProxyControllerTest {
    @Test fun validationMapsToTypedErrorsWithoutStartingSession() {
        val factory = FakeProxySessionFactory()
        val ctrl = createTestProxyController(sessionFactory = factory)

        ctrl.changeAddress("   ")
        assertNull(ctrl.open())
        assertEquals(ValidationError.ADDRESS_REQUIRED, ctrl.state.value.validationError)

        ctrl.changeAddress("192.168.1.1 80")
        assertNull(ctrl.open())
        assertEquals(ValidationError.ADDRESS_SPACES, ctrl.state.value.validationError)

        ctrl.changeAddress("sub.localhost:8080")
        assertNull(ctrl.open())
        assertEquals(ValidationError.ADDRESS_SELF_BLOCKED, ctrl.state.value.validationError)

        assertTrue(factory.created.isEmpty())
    }

    @Test fun openReusesMatchingSessionAndRetiresOnChangeOrReset() {
        val service = FakeProxyServiceController()
        val cookies = FakeSessionCookieCleaner()
        val factory = FakeProxySessionFactory()
        val ctrl = createTestProxyController(
            serviceController = service,
            cookieCleaner = cookies,
            sessionFactory = factory
        )

        val firstUrl = ctrl.open()
        assertEquals("http://session1.localhost:8080/", firstUrl)
        assertTrue(factory.created[0].started)
        assertEquals(listOf("192.168.1.1"), service.started)

        // Calling open again with unchanged target and preset reuses the active session.
        assertEquals(firstUrl, ctrl.open())
        assertEquals(1, factory.created.size)

        // Resetting login creates a new session and retires the previous one.
        ctrl.resetLogin()
        assertEquals(BannerMessage.LOGIN_FIXED, ctrl.state.value.banner)
        assertEquals("http://session2.localhost:8080/", ctrl.state.value.activeUrl)
        assertTrue(factory.created[0].closed)
        assertEquals(1, cookies.cleared.size)
        assertEquals(firstUrl, cookies.cleared[0].first)

        // Stopping retires the active session and stops the service.
        ctrl.stop()
        assertFalse(ctrl.state.value.isRunning)
        assertTrue(factory.created[1].closed)
        assertEquals(1, service.stops)
        assertEquals(2, cookies.cleared.size)
    }

    @Test fun refreshGatewayUpdatesUneditedTargetButPreservesUserEdit() {
        val gateway = FakeGatewayProvider("192.168.0.1")
        val ctrl = createTestProxyController(gatewayProvider = gateway)

        ctrl.refreshGateway()
        assertEquals("192.168.0.1", ctrl.state.value.detectedGateway)
        assertEquals("192.168.0.1", ctrl.state.value.routerIp)

        ctrl.changeAddress("10.0.0.1")
        gateway.gateway = "192.168.100.1"
        ctrl.refreshGateway()
        assertEquals("192.168.100.1", ctrl.state.value.detectedGateway)
        assertEquals("10.0.0.1", ctrl.state.value.routerIp)

        ctrl.useDetected()
        assertEquals("192.168.100.1", ctrl.state.value.routerIp)
        assertEquals(BannerMessage.DETECTED_SAVED, ctrl.state.value.banner)
    }

    @Test fun logsUpdateIndependentlyFromProxyState() {
        val factory = FakeProxySessionFactory()
        val ctrl = createTestProxyController(sessionFactory = factory)
        ctrl.open()
        val stateBefore = ctrl.state.value

        factory.created[0].emitLog("[GET] /status")
        assertSame(stateBefore, ctrl.state.value)
        assertEquals(listOf("[PROXY] 192.168.1.1", "[GET] /status"), ctrl.logs.value)

        ctrl.clearLogs()
        assertTrue(ctrl.logs.value.isEmpty())
    }

    @Test fun refreshGatewayInFlightDoesNotOverwriteConcurrentUserEdit() {
        val started = CountDownLatch(1)
        val proceed = CountDownLatch(1)
        val slowGateway = object : GatewayProvider {
            override fun detectGatewayIp(): String {
                started.countDown()
                assertTrue(proceed.await(3, TimeUnit.SECONDS))
                return "192.168.0.1"
            }
        }
        val ctrl = createTestProxyController(gatewayProvider = slowGateway)
        val refreshThread = thread { ctrl.refreshGateway() }
        assertTrue(started.await(3, TimeUnit.SECONDS))

        ctrl.changeAddress("10.0.0.5")
        proceed.countDown()
        refreshThread.join(3000)

        assertEquals("192.168.0.1", ctrl.state.value.detectedGateway)
        assertEquals("10.0.0.5", ctrl.state.value.routerIp)
    }
}
