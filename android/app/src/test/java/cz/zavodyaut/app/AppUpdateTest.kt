package cz.zavodyaut.app

import cz.zavodyaut.app.model.AndroidRelease
import cz.zavodyaut.app.model.ApiJson
import cz.zavodyaut.app.model.updateNotice
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AppUpdateTest {
    private val web = AndroidRelease(version = "1.1", versionCode = 11, page = "/android")

    @Test
    fun readsTheWebsiteAnswer() {
        val r = ApiJson.decodeFromString(AndroidRelease.serializer(), """{"version":"1.1","version_code":11,"page":"/android","new_field":1}""")
        assertEquals(web, r)
    }

    @Test
    fun noticeOnlyForANewerVersionFromTheWebsite() {
        assertEquals(web, updateNotice(web, installed = 10, dismissed = 0, fromPlay = false))
        assertNull(updateNotice(web, installed = 11, dismissed = 0, fromPlay = false)) // up to date
        assertNull(updateNotice(web, installed = 12, dismissed = 0, fromPlay = false)) // newer build than the web
        assertNull(updateNotice(web, installed = 10, dismissed = 11, fromPlay = false)) // closed for this version
        assertEquals(web, updateNotice(web, installed = 10, dismissed = 10, fromPlay = false)) // closed an older one
        assertNull(updateNotice(web, installed = 10, dismissed = 0, fromPlay = true)) // Google Play updates it
        assertNull(updateNotice(null, installed = 10, dismissed = 0, fromPlay = false))
    }
}
