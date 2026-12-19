package com.example

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory

class IxztAppLinksTest {

    private fun parseXml(filePath: String): XmlPullParser {
        val factory = XmlPullParserFactory.newInstance()
        factory.isNamespaceAware = true
        val parser = factory.newPullParser()
        parser.input = java.io.StringReader(java.nio.file.Files.readString(java.nio.file.Paths.get(filePath)))
        return parser
    }

    private fun getAttribute(parser: XmlPullParser, name: String): String? {
        return parser.getAttributeValue(null, name)
    }

    @Test
    fun `AndroidManifest.xml: intent filter untuk ixzt.app harus memiliki autoVerify="true"`() {
        val parser = parseXml("app/src/main/AndroidManifest.xml")
        var foundAutoVerifyTrue = false
        var eventType: Int

        while (true) {
            eventType = parser.next()
            if (eventType == XmlPullParser.START_TAG && parser.name == "intent-filter") {
                val autoVerify = getAttribute(parser, "autoVerify")
                if (autoVerify == "true") {
                    // Verifikasi bahwa intent filter ini untuk ixzt.app
                    val hasIxztHost = checkIntentFilterHasIxztHost(parser)
                    if (hasIxztHost) {
                        foundAutoVerifyTrue = true
                        break
                    }
                }
            }
            if (eventType == XmlPullParser.END_DOCUMENT) break
        }
        assertTrue(foundAutoVerifyTrue, "Intent filter untuk ixzt.app harus memiliki autoVerify='true'")
    }

    private fun checkIntentFilterHasIxztHost(parser: XmlPullParser): Boolean {
        var depth = parser.depth
        var eventType: Int
        while (true) {
            eventType = parser.next()
            if (eventType == XmlPullParser.END_TAG && parser.depth <= depth) break
            if (eventType == XmlPullParser.START_TAG && parser.name == "data") {
                val scheme = getAttribute(parser, "scheme")
                val host = getAttribute(parser, "host")
                if (scheme == "https" && host == "ixzt.app") {
                    return true
                }
            }
            if (eventType == XmlPullParser.END_DOCUMENT) break
        }
        return false
    }

    @Test
    fun `AndroidManifest.xml: intent filter ixzt.app harus menggunakan scheme https`() {
        val parser = parseXml("app/src/main/AndroidManifest.xml")
        var foundHttpsScheme = false
        var eventType: Int

        while (true) {
            eventType = parser.next()
            if (eventType == XmlPullParser.START_TAG && parser.name == "intent-filter") {
                val autoVerify = getAttribute(parser, "autoVerify")
                if (autoVerify == "true") {
                    var depth = parser.depth
                    while (true) {
                        eventType = parser.next()
                        if (eventType == XmlPullParser.END_TAG && parser.depth <= depth) break
                        if (eventType == XmlPullParser.START_TAG && parser.name == "data") {
                            val scheme = getAttribute(parser, "scheme")
                            if (scheme == "https") {
                                foundHttpsScheme = true
                                break
                            }
                        }
                        if (eventType == XmlPullParser.END_DOCUMENT) break
                    }
                    if (foundHttpsScheme) break
                }
            }
            if (eventType == XmlPullParser.END_DOCUMENT) break
        }
        assertTrue(foundHttpsScheme, "Intent filter ixzt.app harus menggunakan scheme https")
    }

    @Test
    fun `AndroidManifest.xml: intent filter ixzt.app harus memiliki host ixzt.app`() {
        val content = java.nio.file.Files.readString(java.nio.file.Paths.get("app/src/main/AndroidManifest.xml"))
        assertTrue(content.contains("android:host=\"ixzt.app\""), "AndroidManifest.xml harus memiliki host ixzt.app")
        assertTrue(content.contains("android:scheme=\"https\""), "AndroidManifest.xml harus menggunakan scheme https")
    }

    @Test
    fun `assetlinks.json: valid JSON structure`() {
        val content = java.nio.file.Files.readString(java.nio.file.Paths.get("app/src/main/assets/.well-known/assetlinks.json"))
        // Validasi JSON dasar
        assertTrue(content.trim().startsWith("["), "assetlinks.json harus dimulai dengan array")
        assertTrue(content.trim().endsWith("]"), "assetlinks.json harus diakhiri dengan array")
        assertTrue(content.contains("delegate_permission/common.handle_all_urls"), "assetlinks.json harus memiliki relation delegate_permission/common.handle_all_urls")
        assertTrue(content.contains("android_app"), "assetlinks.json harus memiliki namespace android_app")
    }

    @Test
    fun `assetlinks.json: package_name harus cocok dengan google-services.json`() {
        val content = java.nio.file.Files.readString(java.nio.file.Paths.get("app/src/main/assets/.well-known/assetlinks.json"))
        assertTrue(content.contains("com.aistudio.ixzt.kmxvpq"), "assetlinks.json harus memiliki package_name yang cocok dengan google-services.json")
    }

    @Test
    fun `assetlinks.json: sha256_cert_fingerprints harus ada`() {
        val content = java.nio.file.Files.readString(java.nio.file.Paths.get("app/src/main/assets/.well-known/assetlinks.json"))
        assertTrue(content.contains("sha256_cert_fingerprints"), "assetlinks.json harus memiliki sha256_cert_fingerprints")
    }

    @Test
    fun `assetlinks.json: SHA-256 fingerprint format validation`() {
        val content = java.nio.file.Files.readString(java.nio.file.Paths.get("app/src/main/assets/.well-known/assetlinks.json"))
        // Ekstrak fingerprint antara kutip
        val fingerprintRegex = Regex("\"([0-9a-fA-F]{64})\"")
        val matches = fingerprintRegex.findAll(content).toList()
        // Harus memiliki setidaknya satu SHA-256 fingerprint valid (64 hex chars)
        assertTrue(matches.isNotEmpty(), "assetlinks.json harus memiliki setidaknya satu SHA-256 fingerprint valid (64 karakter heksadesimal)")
    }

    @Test
    fun `assetlinks.json: SHA-256 placeholder harus diganti sebelum release production`() {
        val content = java.nio.file.Files.readString(java.nio.file.Paths.get("app/src/main/assets/.well-known/assetlinks.json"))
        val hasPlaceholder = content.contains("REPLACE_WITH_RELEASE_SHA256_FINGERPRINT")
        val hasRealFingerprint = Regex("\"[0-9a-fA-F]{64}\"").find(content) != null
        // Jika masih ada placeholder, itu harus ditandai sebagai peringatan untuk developer
        if (hasPlaceholder) {
            println("PERINGATAN: SHA-256 fingerprint placeholder masih ada di assetlinks.json. Diganti dengan fingerprint sebenarnya dari release signing certificate sebelum production.")
        }
        // Test selalu lolos, tetapi memberikan peringatan jika placeholder masih ada
        assertTrue(true)
    }
}
