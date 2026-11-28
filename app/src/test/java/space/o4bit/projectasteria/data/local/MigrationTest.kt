package space.o4bit.projectasteria.data.local

import android.database.Cursor
import androidx.sqlite.db.SupportSQLiteDatabase
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.Assert.assertEquals
import org.junit.Test

class MigrationTest {

    @Test
    fun migration2To3_addsIsFavoriteColumn() {
        val db = mockk<SupportSQLiteDatabase>(relaxed = true)
        assertEquals(2, ApodDatabase.MIGRATION_2_3.startVersion)
        assertEquals(3, ApodDatabase.MIGRATION_2_3.endVersion)
        ApodDatabase.MIGRATION_2_3.migrate(db)
        verify(exactly = 1) {
            db.execSQL("ALTER TABLE apods ADD COLUMN isFavorite INTEGER NOT NULL DEFAULT 0")
        }
    }

    @Test
    fun migration3To4_createsCelestialBodiesTable() {
        val db = mockk<SupportSQLiteDatabase>(relaxed = true)
        assertEquals(3, ApodDatabase.MIGRATION_3_4.startVersion)
        assertEquals(4, ApodDatabase.MIGRATION_3_4.endVersion)
        ApodDatabase.MIGRATION_3_4.migrate(db)
        verify(exactly = 1) {
            db.execSQL(match { it.startsWith("CREATE TABLE IF NOT EXISTS celestial_bodies") })
        }
    }

    @Test
    fun migration4To5_addsCelestialBodyColumns() {
        val db = mockk<SupportSQLiteDatabase>(relaxed = true)
        assertEquals(4, ApodDatabase.MIGRATION_4_5.startVersion)
        assertEquals(5, ApodDatabase.MIGRATION_4_5.endVersion)
        ApodDatabase.MIGRATION_4_5.migrate(db)
        verify(exactly = 1) {
            db.execSQL("ALTER TABLE celestial_bodies ADD COLUMN constellation TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE celestial_bodies ADD COLUMN description TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE celestial_bodies ADD COLUMN spectralType TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE celestial_bodies ADD COLUMN distanceLightYears REAL NOT NULL DEFAULT 0.0")
        }
    }

    @Test
    fun migration5To7_addsImageUrlColumn() {
        val db = mockk<SupportSQLiteDatabase>(relaxed = true)
        assertEquals(5, ApodDatabase.MIGRATION_5_7.startVersion)
        assertEquals(7, ApodDatabase.MIGRATION_5_7.endVersion)
        ApodDatabase.MIGRATION_5_7.migrate(db)
        verify(exactly = 1) {
            db.execSQL("ALTER TABLE celestial_bodies ADD COLUMN imageUrl TEXT NOT NULL DEFAULT ''")
        }
    }

    @Test
    fun migration6To7_addsImageUrlColumn() {
        val db = mockk<SupportSQLiteDatabase>(relaxed = true)
        assertEquals(6, ApodDatabase.MIGRATION_6_7.startVersion)
        assertEquals(7, ApodDatabase.MIGRATION_6_7.endVersion)
        ApodDatabase.MIGRATION_6_7.migrate(db)
        verify(exactly = 1) {
            db.execSQL("ALTER TABLE celestial_bodies ADD COLUMN imageUrl TEXT NOT NULL DEFAULT ''")
        }
    }

    @Test
    fun migration3To7_createsFullCelestialBodiesTable() {
        val db = mockk<SupportSQLiteDatabase>(relaxed = true)
        assertEquals(3, ApodDatabase.MIGRATION_3_7.startVersion)
        assertEquals(7, ApodDatabase.MIGRATION_3_7.endVersion)
        ApodDatabase.MIGRATION_3_7.migrate(db)
        verify(exactly = 1) {
            db.execSQL(match { it.startsWith("CREATE TABLE IF NOT EXISTS celestial_bodies") && it.contains("imageUrl") })
        }
    }

    @Test
    fun migration4To7_addsAllNewColumns() {
        val db = mockk<SupportSQLiteDatabase>(relaxed = true)
        assertEquals(4, ApodDatabase.MIGRATION_4_7.startVersion)
        assertEquals(7, ApodDatabase.MIGRATION_4_7.endVersion)
        ApodDatabase.MIGRATION_4_7.migrate(db)
        verify(exactly = 1) {
            db.execSQL("ALTER TABLE celestial_bodies ADD COLUMN constellation TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE celestial_bodies ADD COLUMN description TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE celestial_bodies ADD COLUMN spectralType TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE celestial_bodies ADD COLUMN distanceLightYears REAL NOT NULL DEFAULT 0.0")
            db.execSQL("ALTER TABLE celestial_bodies ADD COLUMN imageUrl TEXT NOT NULL DEFAULT ''")
        }
    }

    @Test
    fun migration2To7_addsIsFavoriteAndCreatesTable() {
        val db = mockk<SupportSQLiteDatabase>(relaxed = true)
        assertEquals(2, ApodDatabase.MIGRATION_2_7.startVersion)
        assertEquals(7, ApodDatabase.MIGRATION_2_7.endVersion)
        ApodDatabase.MIGRATION_2_7.migrate(db)
        verify(exactly = 1) {
            db.execSQL("ALTER TABLE apods ADD COLUMN isFavorite INTEGER NOT NULL DEFAULT 0")
            db.execSQL(match { it.startsWith("CREATE TABLE IF NOT EXISTS celestial_bodies") && it.contains("imageUrl") })
        }
    }

    @Test
    fun migration7To8_addsImageUrlAndResetsCache_whenColumnMissing() {
        val cursor = mockk<Cursor>(relaxed = true)
        every { cursor.getColumnIndex("name") } returns 1
        every { cursor.moveToNext() } returnsMany listOf(true, true, false)
        every { cursor.getString(1) } returnsMany listOf("id", "distanceLightYears")

        val db = mockk<SupportSQLiteDatabase>(relaxed = true)
        every { db.query("PRAGMA table_info(celestial_bodies)") } returns cursor

        assertEquals(7, ApodDatabase.MIGRATION_7_8.startVersion)
        assertEquals(8, ApodDatabase.MIGRATION_7_8.endVersion)
        ApodDatabase.MIGRATION_7_8.migrate(db)

        verify(exactly = 1) {
            db.execSQL("ALTER TABLE celestial_bodies ADD COLUMN imageUrl TEXT NOT NULL DEFAULT ''")
            db.execSQL("DELETE FROM celestial_bodies")
        }
    }

    @Test
    fun migration7To8_isNoOp_whenImageUrlColumnAlreadyExists() {
        val cursor = mockk<Cursor>(relaxed = true)
        every { cursor.getColumnIndex("name") } returns 1
        every { cursor.moveToNext() } returnsMany listOf(true, true, false)
        every { cursor.getString(1) } returnsMany listOf("id", "imageUrl")

        val db = mockk<SupportSQLiteDatabase>(relaxed = true)
        every { db.query("PRAGMA table_info(celestial_bodies)") } returns cursor

        ApodDatabase.MIGRATION_7_8.migrate(db)

        verify(exactly = 0) {
            db.execSQL(any())
        }
    }

    @Test
    fun migration8To9_createsNewsArticlesTableAndIndices() {
        val db = mockk<SupportSQLiteDatabase>(relaxed = true)
        assertEquals(8, ApodDatabase.MIGRATION_8_9.startVersion)
        assertEquals(9, ApodDatabase.MIGRATION_8_9.endVersion)
        ApodDatabase.MIGRATION_8_9.migrate(db)
        verify(exactly = 1) {
            db.execSQL(match { it.startsWith("CREATE TABLE IF NOT EXISTS `news_articles`") && it.contains("`cacheKey` TEXT NOT NULL") })
            db.execSQL(match { it.contains("index_news_articles_contentType_publishedAtMillis") })
            db.execSQL(match { it.contains("index_news_articles_isBookmarked") })
        }
    }

    @Test
    fun migration9To10_createsSatelliteElementsTable() {
        val db = mockk<SupportSQLiteDatabase>(relaxed = true)
        assertEquals(9, ApodDatabase.MIGRATION_9_10.startVersion)
        assertEquals(10, ApodDatabase.MIGRATION_9_10.endVersion)
        ApodDatabase.MIGRATION_9_10.migrate(db)
        verify(exactly = 1) {
            db.execSQL(match { it.startsWith("CREATE TABLE IF NOT EXISTS `satellite_elements`") && it.contains("`noradId` INTEGER NOT NULL") })
        }
    }

    @Test
    fun allMigrations_hasExpectedCount() {
        assertEquals(11, ApodDatabase.ALL_MIGRATIONS.size)
    }
}
