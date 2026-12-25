package com.argentum.tuner

import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class HugoDiscoveryTest {
    @Test fun requiresExplicitServiceMetadata() {
        val valid = JSONObject().put("origin","https://panel.example.org/")
        assertNull(HugoDiscovery.decode(valid))
        valid.put("service","argentum-hugo-1")
        assertEquals("https://panel.example.org",HugoDiscovery.decode(valid))
    }
    @Test fun acceptsOnlyPublicOriginsWithoutUserData() {
        for (invalid in listOf("", "http://example.org", "https://localhost", "https://10.0.0.1", "https://user@example.org", "https://example.org/path", "https://example.org?q=abc", "https://example.org:123", "https://preview.e2b.app")) {
            assertNull(HugoDiscovery.validOrigin(invalid))
        }
    }
}
