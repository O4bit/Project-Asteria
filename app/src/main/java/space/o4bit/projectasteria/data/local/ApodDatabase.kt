package space.o4bit.projectasteria.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        ApodEntity::class,
        LaunchEntity::class,
        AsteroidEntity::class,
        CelestialBodyEntity::class,
        NewsArticleEntity::class,
        SatelliteElementEntity::class
    ],
    version = 10,
    exportSchema = true
)
abstract class ApodDatabase : RoomDatabase() {
    abstract fun apodDao(): ApodDao
    abstract fun launchDao(): LaunchDao
    abstract fun asteroidDao(): AsteroidDao
    abstract fun celestialBodyDao(): CelestialBodyDao
    abstract fun newsArticleDao(): NewsArticleDao
    abstract fun satelliteElementDao(): SatelliteElementDao

    companion object {
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE apods ADD COLUMN isFavorite INTEGER NOT NULL DEFAULT 0")
            }
        }
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS celestial_bodies (id TEXT NOT NULL, name TEXT NOT NULL, englishName TEXT NOT NULL, isPlanet INTEGER NOT NULL, bodyType TEXT NOT NULL, semimajorAxis REAL NOT NULL, perihelion REAL NOT NULL, aphelion REAL NOT NULL, eccentricity REAL NOT NULL, inclination REAL NOT NULL, massValue REAL, massExponent INTEGER, volValue REAL, volExponent INTEGER, density REAL NOT NULL, gravity REAL NOT NULL, escape REAL NOT NULL, meanRadius REAL NOT NULL, equaRadius REAL NOT NULL, polarRadius REAL NOT NULL, flattening REAL NOT NULL, dimension TEXT NOT NULL, sideralOrbit REAL NOT NULL, sideralRotation REAL NOT NULL, aroundPlanetName TEXT, discoveredBy TEXT NOT NULL, discoveryDate TEXT NOT NULL, alternativeName TEXT NOT NULL, axialTilt REAL NOT NULL, avgTemp REAL NOT NULL, moonCount INTEGER NOT NULL, moonsSummary TEXT NOT NULL, PRIMARY KEY(id))")
            }
        }
        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE celestial_bodies ADD COLUMN constellation TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE celestial_bodies ADD COLUMN description TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE celestial_bodies ADD COLUMN spectralType TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE celestial_bodies ADD COLUMN distanceLightYears REAL NOT NULL DEFAULT 0.0")
            }
        }
        val MIGRATION_5_7 = object : Migration(5, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE celestial_bodies ADD COLUMN imageUrl TEXT NOT NULL DEFAULT ''")
            }
        }
        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE celestial_bodies ADD COLUMN imageUrl TEXT NOT NULL DEFAULT ''")
            }
        }
        val MIGRATION_4_7 = object : Migration(4, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE celestial_bodies ADD COLUMN constellation TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE celestial_bodies ADD COLUMN description TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE celestial_bodies ADD COLUMN spectralType TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE celestial_bodies ADD COLUMN distanceLightYears REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE celestial_bodies ADD COLUMN imageUrl TEXT NOT NULL DEFAULT ''")
            }
        }
        val MIGRATION_3_7 = object : Migration(3, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS celestial_bodies (id TEXT NOT NULL, name TEXT NOT NULL, englishName TEXT NOT NULL, isPlanet INTEGER NOT NULL, bodyType TEXT NOT NULL, semimajorAxis REAL NOT NULL, perihelion REAL NOT NULL, aphelion REAL NOT NULL, eccentricity REAL NOT NULL, inclination REAL NOT NULL, massValue REAL, massExponent INTEGER, volValue REAL, volExponent INTEGER, density REAL NOT NULL, gravity REAL NOT NULL, escape REAL NOT NULL, meanRadius REAL NOT NULL, equaRadius REAL NOT NULL, polarRadius REAL NOT NULL, flattening REAL NOT NULL, dimension TEXT NOT NULL, sideralOrbit REAL NOT NULL, sideralRotation REAL NOT NULL, aroundPlanetName TEXT, discoveredBy TEXT NOT NULL, discoveryDate TEXT NOT NULL, alternativeName TEXT NOT NULL, axialTilt REAL NOT NULL, avgTemp REAL NOT NULL, moonCount INTEGER NOT NULL, moonsSummary TEXT NOT NULL, constellation TEXT NOT NULL DEFAULT '', description TEXT NOT NULL DEFAULT '', spectralType TEXT NOT NULL DEFAULT '', distanceLightYears REAL NOT NULL DEFAULT 0.0, imageUrl TEXT NOT NULL DEFAULT '', PRIMARY KEY(id))")
            }
        }
        val MIGRATION_2_7 = object : Migration(2, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE apods ADD COLUMN isFavorite INTEGER NOT NULL DEFAULT 0")
                db.execSQL("CREATE TABLE IF NOT EXISTS celestial_bodies (id TEXT NOT NULL, name TEXT NOT NULL, englishName TEXT NOT NULL, isPlanet INTEGER NOT NULL, bodyType TEXT NOT NULL, semimajorAxis REAL NOT NULL, perihelion REAL NOT NULL, aphelion REAL NOT NULL, eccentricity REAL NOT NULL, inclination REAL NOT NULL, massValue REAL, massExponent INTEGER, volValue REAL, volExponent INTEGER, density REAL NOT NULL, gravity REAL NOT NULL, escape REAL NOT NULL, meanRadius REAL NOT NULL, equaRadius REAL NOT NULL, polarRadius REAL NOT NULL, flattening REAL NOT NULL, dimension TEXT NOT NULL, sideralOrbit REAL NOT NULL, sideralRotation REAL NOT NULL, aroundPlanetName TEXT, discoveredBy TEXT NOT NULL, discoveryDate TEXT NOT NULL, alternativeName TEXT NOT NULL, axialTilt REAL NOT NULL, avgTemp REAL NOT NULL, moonCount INTEGER NOT NULL, moonsSummary TEXT NOT NULL, constellation TEXT NOT NULL DEFAULT '', description TEXT NOT NULL DEFAULT '', spectralType TEXT NOT NULL DEFAULT '', distanceLightYears REAL NOT NULL DEFAULT 0.0, imageUrl TEXT NOT NULL DEFAULT '', PRIMARY KEY(id))")
            }
        }
        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                var hasImageUrl = false
                db.query("PRAGMA table_info(celestial_bodies)").use { cursor ->
                    val nameIndex = cursor.getColumnIndex("name")
                    while (cursor.moveToNext()) {
                        if (nameIndex >= 0 && cursor.getString(nameIndex).equals("imageUrl", ignoreCase = true)) {
                            hasImageUrl = true
                            break
                        }
                    }
                }
                if (!hasImageUrl) {
                    db.execSQL("ALTER TABLE celestial_bodies ADD COLUMN imageUrl TEXT NOT NULL DEFAULT ''")
                    db.execSQL("DELETE FROM celestial_bodies")
                }
            }
        }
        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `news_articles` (`cacheKey` TEXT NOT NULL, `articleId` INTEGER NOT NULL, `contentType` TEXT NOT NULL, `title` TEXT NOT NULL, `url` TEXT NOT NULL, `imageUrl` TEXT, `newsSite` TEXT NOT NULL, `summary` TEXT NOT NULL, `publishedAt` TEXT NOT NULL, `publishedAtMillis` INTEGER NOT NULL, `updatedAt` TEXT, `featured` INTEGER NOT NULL, `authorsSummary` TEXT NOT NULL, `relatedLaunchId` TEXT, `isBookmarked` INTEGER NOT NULL, `cachedAtMillis` INTEGER NOT NULL, PRIMARY KEY(`cacheKey`))"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_news_articles_contentType_publishedAtMillis` ON `news_articles` (`contentType`, `publishedAtMillis`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_news_articles_isBookmarked` ON `news_articles` (`isBookmarked`)"
                )
            }
        }
        val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `satellite_elements` (`noradId` INTEGER NOT NULL, `name` TEXT NOT NULL, `category` TEXT NOT NULL, `epoch` TEXT NOT NULL, `epochMillis` INTEGER NOT NULL, `meanMotion` REAL NOT NULL, `eccentricity` REAL NOT NULL, `inclination` REAL NOT NULL, `raan` REAL NOT NULL, `argPerigee` REAL NOT NULL, `meanAnomaly` REAL NOT NULL, `cachedAtMillis` INTEGER NOT NULL, PRIMARY KEY(`noradId`))"
                )
            }
        }
        val ALL_MIGRATIONS = arrayOf(
            MIGRATION_2_3,
            MIGRATION_3_4,
            MIGRATION_4_5,
            MIGRATION_5_7,
            MIGRATION_6_7,
            MIGRATION_2_7,
            MIGRATION_3_7,
            MIGRATION_4_7,
            MIGRATION_7_8,
            MIGRATION_8_9,
            MIGRATION_9_10
        )
    }
}