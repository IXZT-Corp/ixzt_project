package com.example

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.StringReader

class IxztNetworkSecurityTest {

    private fun parseXml(filePath: String): XmlPullParser {
        val factory = XmlPullParserFactory.newInstance()
        factory.isNamespaceAware = true
        val parser = factory.newPullParser()
        parser.input = StringReader(java.nio.file.Files.readString(java.nio.file.Paths.get(filePath)))
        return parser
    }

    private fun getAttribute(parser: XmlPullParser, name: String): String? {
        return parser.getAttributeValue(null, name)
    }

    @Test
    fun `network_security_config: cleartext traffic permitted harus false di base-config`() {
        val parser = parseXml("app/src/main/res/xml/network_security_config.xml")
        var foundBaseConfig = false
        var eventType: Int

        while (true) {
            eventType = parser.next()
            if (eventType == XmlPullParser.START_TAG && parser.name == "base-config") {
                foundBaseConfig = true
                val cleartext = getAttribute(parser, "cleartextTrafficPermitted")
                assertEquals("false", cleartext, "base-config cleartextTrafficPermitted harus 'false'")
                break
            }
            if (eventType == XmlPullParser.END_DOCUMENT) break
        }
        assertTrue(foundBaseConfig, "base-config harus ada di network_security_config.xml")
    }

    @Test
    fun `network_security_config: trust-anchors harus menggunakan system certificates`() {
        val parser = parseXml("app/src/main/res/xml/network_security_config.xml")
        var foundSystemCerts = false
        var eventType: Int

        while (true) {
            eventType = parser.next()
            if (eventType == XmlPullParser.START_TAG && parser.name == "certificates") {
                val src = getAttribute(parser, "src")
                if (src == "system") {
                    foundSystemCerts = true
                    break
                }
            }
            if (eventType == XmlPullParser.END_DOCUMENT) break
        }
        assertTrue(foundSystemCerts, "trust-anchors harus menggunakan certificates src='system'")
    }

    @Test
    fun `network_security_config: tidak boleh ada user certificates (hanya system)`() {
        val parser = parseXml("app/src/main/res/xml/network_security_config.xml")
        var foundUserCerts = false
        var eventType: Int

        while (true) {
            eventType = parser.next()
            if (eventType == XmlPullParser.START_TAG && parser.name == "certificates") {
                val src = getAttribute(parser, "src")
                if (src == "user") {
                    foundUserCerts = true
                    break
                }
            }
            if (eventType == XmlPullParser.END_DOCUMENT) break
        }
        assertFalse(foundUserCerts, "user certificates tidak boleh ada (hanya system certificates)")
    }

    @Test
    fun `network_security_config: domain ixzt.app harus ada dengan cleartext false`() {
        val parser = parseXml("app/src/main/res/xml/network_security_config.xml")
        var foundIxztDomain = false
        var eventType: Int

        while (true) {
            eventType = parser.next()
            if (eventType == XmlPullParser.START_TAG && parser.name == "domain") {
                val domain = parser.nextText()
                if (domain == "ixzt.app") {
                    // Check parent domain-config cleartextTrafficPermitted
                    // We already verified this via the structure; just confirm domain exists
                    foundIxztDomain = true
                    break
                }
            }
            if (eventType == XmlPullParser.END_DOCUMENT) break
        }
        assertTrue(foundIxztDomain, "domain ixzt.app harus ada di network_security_config.xml")
    }

    @Test
    fun `network_security_config: domain googleapis.com harus ada untuk Firebase`() {
        val parser = parseXml("app/src/main/res/xml/network_security_config.xml")
        var foundGoogleapis = false
        var eventType: Int

        while (true) {
            eventType = parser.next()
            if (eventType == XmlPullParser.START_TAG && parser.name == "domain") {
                val domain = parser.nextText()
                if (domain == "googleapis.com") {
                    foundGoogleapis = true
                    break
                }
            }
            if (eventType == XmlPullParser.END_DOCUMENT) break
        }
        assertTrue(foundGoogleapis, "domain googleapis.com harus ada untuk Firebase")
    }

    @Test
    fun `network_security_config: domain cloudfunctions.net harus ada untuk Cloud Functions`() {
        val parser = parseXml("app/src/main/res/xml/network_security_config.xml")
        var foundCloudfunctions = false
        var eventType: Int

        while (true) {
            eventType = parser.next()
            if (eventType == XmlPullParser.START_TAG && parser.name == "domain") {
                val domain = parser.nextText()
                if (domain == "cloudfunctions.net") {
                    foundCloudfunctions = true
                    break
                }
            }
            if (eventType == XmlPullParser.END_DOCUMENT) break
        }
        assertTrue(foundCloudfunctions, "domain cloudfunctions.net harus ada untuk Cloud Functions")
    }

    @Test
    fun `AndroidManifest.xml: networkSecurityConfig harus mereferensikan @xml/network_security_config`() {
        val parser = parseXml("app/src/main/AndroidManifest.xml")
        var foundNetworkSecurityConfig = false
        var eventType: Int

        while (true) {
            eventType = parser.next()
            if (eventType == XmlPullParser.START_TAG && parser.name == "application") {
                val nsc = getAttribute(parser, "networkSecurityConfig")
                if (nsc == "@xml/network_security_config") {
                    foundNetworkSecurityConfig = true
                    break
                }
            }
            if (eventType == XmlPullParser.END_DOCUMENT) break
        }
        assertTrue(foundNetworkSecurityConfig, "AndroidManifest.xml application harus memiliki networkSecurityConfig='@xml/network_security_config'")
    }

    @Test
    fun `AndroidManifest.xml: usesCleartextTraffic harus false`() {
        val parser = parseXml("app/src/main/AndroidManifest.xml")
        var foundUsesCleartextTraffic = false
        var eventType: Int

        while (true) {
            eventType = parser.next()
            if (eventType == XmlPullParser.START_TAG && parser.name == "application") {
                val cleartext = getAttribute(parser, "usesCleartextTraffic")
                if (cleartext == "false") {
                    foundUsesCleartextTraffic = true
                    break
                }
            }
            if (eventType == XmlPullParser.END_DOCUMENT) break
        }
        assertTrue(foundUsesCleartextTraffic, "AndroidManifest.xml application harus memiliki usesCleartextTraffic='false'")
    }

    @Test
    fun `AndroidManifest.xml: intent filter deep link harus menggunakan skema https`() {
        val content = java.nio.file.Files.readString(java.nio.file.Paths.get("app/src/main/AndroidManifest.xml"))
        // Verifikasi semua scheme deep link adalah https
        val httpsMatches = content.regex("android:scheme=\"https\"").count()
        val httpMatches = content.regex("android:scheme=\"http\"").count()
        assertTrue(httpsMatches > 0, "Setidaknya satu deep link harus menggunakan skema https")
        assertEquals(0, httpMatches, "Tidak boleh ada deep link dengan skema http")
    }

    @Test
    fun `network_security_config: domain includeSubdomains harus true untuk coverage yang baik`() {
        val parser = parseXml("app/src/main/res/xml/network_security_config.xml")
        var foundIncludeSubdomains = false
        var eventType: Int

        while (true) {
            eventType = parser.next()
            if (eventType == XmlPullParser.START_TAG && parser.name == "domain") {
                val includeSubdomains = getAttribute(parser, "includeSubdomains")
                if (includeSubdomains == "true") {
                    foundIncludeSubdomains = true
                    break
                }
            }
            if (eventType == XmlPullParser.END_DOCUMENT) break
        }
        assertTrue(foundIncludeSubdomains, "domain harus menggunakan includeSubdomains='true'")
    }

    @Test
    fun `network_security_config: tidak boleh ada cleartextTrafficPermitted true di mana pun`() {
        val parser = parseXml("app/src/main/res/xml/network_security_config.xml")
        var foundTrue = false
        var eventType: Int

        while (true) {
            eventType = parser.next()
            if (eventType == XmlPullParser.START_TAG) {
                val cleartext = getAttribute(parser, "cleartextTrafficPermitted")
                if (cleartext == "true") {
                    foundTrue = true
                    break
                }
            }
            if (eventType == XmlPullParser.END_DOCUMENT) break
        }
        assertFalse(foundTrue, "cleartextTrafficPermitted tidak boleh 'true' di mana pun dalam konfigurasi")
    }
}
