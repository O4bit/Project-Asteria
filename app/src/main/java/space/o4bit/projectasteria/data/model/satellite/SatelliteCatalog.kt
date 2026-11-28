package space.o4bit.projectasteria.data.model.satellite

import space.o4bit.projectasteria.data.local.SatelliteElementEntity
import java.time.Instant

object SatelliteCatalog {
    private val curatedEntries: Map<Int, SatelliteMetadata> = listOf(
        SatelliteMetadata(
            noradId = 25544,
            displayName = "ISS (Zarya)",
            category = SatelliteCategory.STATIONS_AND_TELESCOPES,
            agency = "NASA / Roscosmos / ESA / JAXA / CSA",
            launchYear = "1998",
            description = "Modular orbital research laboratory in low Earth orbit hosting continuous international human spaceflight crews.",
            imageUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/5/59/The_station_pictured_from_the_SpaceX_Crew_Dragon_5.jpg/640px-The_station_pictured_from_the_SpaceX_Crew_Dragon_5.jpg"
        ),
        SatelliteMetadata(
            noradId = 48274,
            displayName = "Tiangong Space Station",
            category = SatelliteCategory.STATIONS_AND_TELESCOPES,
            agency = "CMSA",
            launchYear = "2021",
            description = "Modular Chinese space station in low Earth orbit centered on the Tianhe core module with Wentian and Mengtian laboratories.",
            imageUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/2/25/Chinese_Tiangong_Space_Station.jpg/640px-Chinese_Tiangong_Space_Station.jpg"
        ),
        SatelliteMetadata(
            noradId = 20580,
            displayName = "Hubble Space Telescope",
            category = SatelliteCategory.STATIONS_AND_TELESCOPES,
            agency = "NASA / ESA",
            launchYear = "1990",
            description = "Flagship optical and ultraviolet space observatory orbiting above Earth's atmosphere for deep-space astrophysics.",
            imageUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/4/4a/Hubble_2009_close-up_2.jpg/640px-Hubble_2009_close-up_2.jpg"
        ),
        SatelliteMetadata(
            noradId = 25867,
            displayName = "Chandra X-ray Observatory",
            category = SatelliteCategory.STATIONS_AND_TELESCOPES,
            agency = "NASA",
            launchYear = "1999",
            description = "High-energy X-ray space telescope in a highly elliptical orbit studying supernovae, quasars, and black holes.",
            imageUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/f/fd/Chandra_artist_illustration.jpg/640px-Chandra_artist_illustration.jpg"
        ),
        SatelliteMetadata(
            noradId = 33053,
            displayName = "Fermi Gamma-ray Telescope",
            category = SatelliteCategory.STATIONS_AND_TELESCOPES,
            agency = "NASA",
            launchYear = "2008",
            description = "All-sky gamma-ray space observatory probing pulsars, active galactic nuclei, and gamma-ray bursts.",
            imageUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/b/b7/Fermi_Gamma-ray_Space_Telescope_spacecraft_model.png/640px-Fermi_Gamma-ray_Space_Telescope_spacecraft_model.png"
        ),
        SatelliteMetadata(
            noradId = 28485,
            displayName = "Neil Gehrels Swift Observatory",
            category = SatelliteCategory.STATIONS_AND_TELESCOPES,
            agency = "NASA / ASI / UKSA",
            launchYear = "2004",
            description = "Rapid-slewing multi-wavelength space observatory designed to detect and localize gamma-ray bursts.",
            imageUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/c/c2/Swift_Observatory_spacecraft_model.png/640px-Swift_Observatory_spacecraft_model.png"
        ),
        SatelliteMetadata(
            noradId = 38358,
            displayName = "NuSTAR",
            category = SatelliteCategory.STATIONS_AND_TELESCOPES,
            agency = "NASA / Caltech",
            launchYear = "2012",
            description = "Focusing high-energy X-ray telescope imaging collapsed stars, supermassive black holes, and supernova remnants.",
            imageUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/6/6e/NuSTAR_spacecraft_model.png/640px-NuSTAR_spacecraft_model.png"
        ),
        SatelliteMetadata(
            noradId = 43435,
            displayName = "TESS",
            category = SatelliteCategory.STATIONS_AND_TELESCOPES,
            agency = "NASA / MIT",
            launchYear = "2018",
            description = "Transiting Exoplanet Survey Satellite scanning bright nearby stars for transiting exoplanets.",
            imageUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/4/4d/TESS_alone_high_res.jpg/640px-TESS_alone_high_res.jpg"
        ),
        SatelliteMetadata(
            noradId = 25989,
            displayName = "XMM-Newton",
            category = SatelliteCategory.STATIONS_AND_TELESCOPES,
            agency = "ESA",
            launchYear = "1999",
            description = "European Space Agency X-ray multi-mirror observatory investigating extreme cosmic phenomena.",
            imageUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/4/46/ESA_XMM-Newton.svg/640px-ESA_XMM-Newton.svg.png"
        ),
        SatelliteMetadata(
            noradId = 27540,
            displayName = "INTEGRAL",
            category = SatelliteCategory.STATIONS_AND_TELESCOPES,
            agency = "ESA",
            launchYear = "2002",
            description = "International Gamma-Ray Astrophysics Laboratory capturing simultaneous gamma, X-ray, and optical observations.",
            imageUrl = "https://upload.wikimedia.org/wikipedia/en/1/10/INTEGRAL_insignia.png"
        ),
        SatelliteMetadata(
            noradId = 25994,
            displayName = "Terra (EOS AM-1)",
            category = SatelliteCategory.SCIENCE_AND_WEATHER,
            agency = "NASA",
            launchYear = "1999",
            description = "Flagship Earth Observing System satellite monitoring global climate, aerosols, cloud cover, and land-surface energy.",
            imageUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/9/92/Terra_spacecraft_model.png/640px-Terra_spacecraft_model.png"
        ),
        SatelliteMetadata(
            noradId = 27424,
            displayName = "Aqua (EOS PM-1)",
            category = SatelliteCategory.SCIENCE_AND_WEATHER,
            agency = "NASA",
            launchYear = "2002",
            description = "Earth science spacecraft focused on Earth's water cycle, ocean temperatures, sea ice, and precipitation.",
            imageUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/7/7b/Aqua_spacecraft_model.png/640px-Aqua_spacecraft_model.png"
        ),
        SatelliteMetadata(
            noradId = 28376,
            displayName = "Aura (EOS Chem-1)",
            category = SatelliteCategory.SCIENCE_AND_WEATHER,
            agency = "NASA",
            launchYear = "2004",
            description = "Atmospheric chemistry mission measuring stratospheric ozone, air quality, and climate-forcing gases.",
            imageUrl = "https://upload.wikimedia.org/wikipedia/commons/8/88/Aura_spacecraft.png"
        ),
        SatelliteMetadata(
            noradId = 37849,
            displayName = "Suomi NPP",
            category = SatelliteCategory.SCIENCE_AND_WEATHER,
            agency = "NASA / NOAA",
            launchYear = "2011",
            description = "Polar-orbiting weather and climate observatory bridging legacy Earth sensors with modern JPSS forecasts.",
            imageUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/5/55/Suomi_NPP_satellite.jpg/640px-Suomi_NPP_satellite.jpg"
        ),
        SatelliteMetadata(
            noradId = 43013,
            displayName = "NOAA-20 (JPSS-1)",
            category = SatelliteCategory.SCIENCE_AND_WEATHER,
            agency = "NOAA / NASA",
            launchYear = "2017",
            description = "Operational polar-orbiting weather satellite delivering global atmospheric profiles and VIIRS imagery.",
            imageUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/6/6a/JPSS-1.jpg/640px-JPSS-1.jpg"
        ),
        SatelliteMetadata(
            noradId = 54234,
            displayName = "NOAA-21 (JPSS-2)",
            category = SatelliteCategory.SCIENCE_AND_WEATHER,
            agency = "NOAA / NASA",
            launchYear = "2022",
            description = "Next-generation polar environmental satellite providing storm tracking, SST, and radiative energy data.",
            imageUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/9/9a/Artist%27s_rendering_of_NOAA-21.png/640px-Artist%27s_rendering_of_NOAA-21.png"
        ),
        SatelliteMetadata(
            noradId = 39084,
            displayName = "Landsat 8",
            category = SatelliteCategory.SCIENCE_AND_WEATHER,
            agency = "USGS / NASA",
            launchYear = "2013",
            description = "Earth imaging mission capturing calibrated multispectral and thermal observations of land and coasts.",
            imageUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/9/97/Landsat_Data_Continuity_Mission_Observatory_testing.jpg/640px-Landsat_Data_Continuity_Mission_Observatory_testing.jpg"
        ),
        SatelliteMetadata(
            noradId = 49260,
            displayName = "Landsat 9",
            category = SatelliteCategory.SCIENCE_AND_WEATHER,
            agency = "USGS / NASA",
            launchYear = "2021",
            description = "Paired with Landsat 8 to map forests, agriculture, glaciers, and water resources every 8 days.",
            imageUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/4/43/LANDSAT-9.jpg/640px-LANDSAT-9.jpg"
        ),
        SatelliteMetadata(
            noradId = 39634,
            displayName = "Sentinel-1A",
            category = SatelliteCategory.SCIENCE_AND_WEATHER,
            agency = "ESA / Copernicus",
            launchYear = "2014",
            description = "C-band synthetic aperture radar mission delivering all-weather, day-and-night imaging of land and oceans.",
            imageUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/b/bc/Sentinel_1-IMG_5874-white.jpg/640px-Sentinel_1-IMG_5874-white.jpg"
        ),
        SatelliteMetadata(
            noradId = 40697,
            displayName = "Sentinel-2A",
            category = SatelliteCategory.SCIENCE_AND_WEATHER,
            agency = "ESA / Copernicus",
            launchYear = "2015",
            description = "High-resolution multispectral optical Earth observation satellite monitoring vegetation, soil, and coastal waters.",
            imageUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/3/3d/Sentinel_2-IMG_5873-white_%28crop%29.jpg/640px-Sentinel_2-IMG_5873-white_%28crop%29.jpg"
        ),
        SatelliteMetadata(
            noradId = 42063,
            displayName = "Sentinel-2B",
            category = SatelliteCategory.SCIENCE_AND_WEATHER,
            agency = "ESA / Copernicus",
            launchYear = "2017",
            description = "Twin optical Earth imaging spacecraft orbiting 180 degrees opposite Sentinel-2A for 5-day global revisit.",
            imageUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/3/3d/Sentinel_2-IMG_5873-white_%28crop%29.jpg/640px-Sentinel_2-IMG_5873-white_%28crop%29.jpg"
        ),
        SatelliteMetadata(
            noradId = 41335,
            displayName = "Sentinel-3A",
            category = SatelliteCategory.SCIENCE_AND_WEATHER,
            agency = "ESA / EUMETSAT",
            launchYear = "2016",
            description = "Oceanography and land monitoring mission measuring sea-surface topography, ocean color, and surface temperatures.",
            imageUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/f/f7/Sentinel-3_spacecraft_model.svg/640px-Sentinel-3_spacecraft_model.svg.png"
        ),
        SatelliteMetadata(
            noradId = 41866,
            displayName = "GOES-16 (GOES-East)",
            category = SatelliteCategory.SCIENCE_AND_WEATHER,
            agency = "NOAA / NASA",
            launchYear = "2016",
            description = "Geostationary operational weather satellite continuously watching storms, lightning, and space weather over the Americas.",
            imageUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/6/63/GOES-R_SPACECRAFT.jpg/640px-GOES-R_SPACECRAFT.jpg"
        ),
        SatelliteMetadata(
            noradId = 51850,
            displayName = "GOES-18 (GOES-West)",
            category = SatelliteCategory.SCIENCE_AND_WEATHER,
            agency = "NOAA / NASA",
            launchYear = "2022",
            description = "Geostationary weather observatory covering the Pacific Ocean, western Americas, and atmospheric rivers.",
            imageUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/f/fd/GOES-T_Satellite_at_Processing_Facility_%2851854351059%29.jpg/640px-GOES-T_Satellite_at_Processing_Facility_%2851854351059%29.jpg"
        ),
        SatelliteMetadata(
            noradId = 38771,
            displayName = "MetOp-B",
            category = SatelliteCategory.SCIENCE_AND_WEATHER,
            agency = "EUMETSAT / ESA",
            launchYear = "2012",
            description = "European polar-orbiting meteorological satellite feeding numerical weather prediction models worldwide.",
            imageUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/a/ae/MetOp_Second_Generation_A-type_satellite_ESA511182.jpg/640px-MetOp_Second_Generation_A-type_satellite_ESA511182.jpg"
        ),
        SatelliteMetadata(
            noradId = 43689,
            displayName = "MetOp-C",
            category = SatelliteCategory.SCIENCE_AND_WEATHER,
            agency = "EUMETSAT / ESA",
            launchYear = "2018",
            description = "Third MetOp polar weather satellite delivering infrared atmospheric sounding and global scatterometer winds.",
            imageUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/a/ae/MetOp_Second_Generation_A-type_satellite_ESA511182.jpg/640px-MetOp_Second_Generation_A-type_satellite_ESA511182.jpg"
        ),
        SatelliteMetadata(
            noradId = 46984,
            displayName = "Sentinel-6 Michael Freilich",
            category = SatelliteCategory.SCIENCE_AND_WEATHER,
            agency = "NASA / ESA / EUMETSAT",
            launchYear = "2020",
            description = "Reference radar altimetry mission measuring global sea level rise and ocean circulation with millimeter precision.",
            imageUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/6/65/Sentinel-6_Michael_Freilich_%282%29.jpg/640px-Sentinel-6_Michael_Freilich_%282%29.jpg"
        ),
        SatelliteMetadata(
            noradId = 54754,
            displayName = "SWOT",
            category = SatelliteCategory.SCIENCE_AND_WEATHER,
            agency = "NASA / CNES",
            launchYear = "2022",
            description = "Surface Water and Ocean Topography mission surveying nearly all rivers, lakes, reservoirs, and ocean eddies on Earth.",
            imageUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/8/89/SWOT_spacecraft_model.png/640px-SWOT_spacecraft_model.png"
        )
    ).associateBy { it.noradId }

    val curatedNoradIds: Set<Int> = curatedEntries.keys

    fun categoryOverride(noradId: Int): SatelliteCategory? =
        curatedEntries[noradId]?.category

    fun metadataFor(
        noradId: Int,
        rawName: String,
        defaultCategory: SatelliteCategory
    ): SatelliteMetadata {
        return curatedEntries[noradId] ?: SatelliteMetadata(
            noradId = noradId,
            displayName = rawName,
            category = defaultCategory,
            agency = if (defaultCategory == SatelliteCategory.STATIONS_AND_TELESCOPES) "Orbital Mission" else "Earth Observation",
            launchYear = "-",
            description = if (defaultCategory == SatelliteCategory.STATIONS_AND_TELESCOPES) {
                "Active orbital station or space observatory tracked via public NORAD orbital elements."
            } else {
                "Active Earth science or meteorological satellite tracked via public NORAD orbital elements."
            },
            imageUrl = null
        )
    }

    fun fallbackElements(nowMillis: Long = System.currentTimeMillis()): List<SatelliteElementEntity> {
        val epochIso = "2026-11-28T12:00:00Z"
        val epochMillis = Instant.parse(epochIso).toEpochMilli()
        return listOf(
            SatelliteElementEntity(
                noradId = 25544,
                name = "ISS (ZARYA)",
                category = SatelliteCategory.STATIONS_AND_TELESCOPES.id,
                epoch = epochIso,
                epochMillis = epochMillis,
                meanMotion = 15.4981,
                eccentricity = 0.00067,
                inclination = 51.6416,
                raan = 247.4627,
                argPerigee = 130.5360,
                meanAnomaly = 325.0288,
                cachedAtMillis = nowMillis
            ),
            SatelliteElementEntity(
                noradId = 48274,
                name = "CSS (TIANHE)",
                category = SatelliteCategory.STATIONS_AND_TELESCOPES.id,
                epoch = epochIso,
                epochMillis = epochMillis,
                meanMotion = 15.6054,
                eccentricity = 0.00052,
                inclination = 41.4742,
                raan = 112.8310,
                argPerigee = 78.2100,
                meanAnomaly = 142.1900,
                cachedAtMillis = nowMillis
            ),
            SatelliteElementEntity(
                noradId = 20580,
                name = "HST",
                category = SatelliteCategory.STATIONS_AND_TELESCOPES.id,
                epoch = epochIso,
                epochMillis = epochMillis,
                meanMotion = 15.1642,
                eccentricity = 0.00028,
                inclination = 28.4698,
                raan = 178.2512,
                argPerigee = 214.1120,
                meanAnomaly = 64.8120,
                cachedAtMillis = nowMillis
            ),
            SatelliteElementEntity(
                noradId = 33053,
                name = "FERMI",
                category = SatelliteCategory.STATIONS_AND_TELESCOPES.id,
                epoch = epochIso,
                epochMillis = epochMillis,
                meanMotion = 15.1924,
                eccentricity = 0.00112,
                inclination = 25.5812,
                raan = 42.1940,
                argPerigee = 94.3820,
                meanAnomaly = 215.4000,
                cachedAtMillis = nowMillis
            ),
            SatelliteElementEntity(
                noradId = 25994,
                name = "TERRA",
                category = SatelliteCategory.SCIENCE_AND_WEATHER.id,
                epoch = epochIso,
                epochMillis = epochMillis,
                meanMotion = 14.5711,
                eccentricity = 0.00014,
                inclination = 98.1842,
                raan = 290.1450,
                argPerigee = 88.2110,
                meanAnomaly = 271.9020,
                cachedAtMillis = nowMillis
            ),
            SatelliteElementEntity(
                noradId = 27424,
                name = "AQUA",
                category = SatelliteCategory.SCIENCE_AND_WEATHER.id,
                epoch = epochIso,
                epochMillis = epochMillis,
                meanMotion = 14.5715,
                eccentricity = 0.00018,
                inclination = 98.2954,
                raan = 355.4120,
                argPerigee = 92.4100,
                meanAnomaly = 112.6400,
                cachedAtMillis = nowMillis
            ),
            SatelliteElementEntity(
                noradId = 43013,
                name = "NOAA 20",
                category = SatelliteCategory.SCIENCE_AND_WEATHER.id,
                epoch = epochIso,
                epochMillis = epochMillis,
                meanMotion = 14.1965,
                eccentricity = 0.00015,
                inclination = 98.7421,
                raan = 196.3200,
                argPerigee = 85.1400,
                meanAnomaly = 198.2200,
                cachedAtMillis = nowMillis
            ),
            SatelliteElementEntity(
                noradId = 40697,
                name = "SENTINEL-2A",
                category = SatelliteCategory.SCIENCE_AND_WEATHER.id,
                epoch = epochIso,
                epochMillis = epochMillis,
                meanMotion = 14.3082,
                eccentricity = 0.00012,
                inclination = 98.5692,
                raan = 74.5100,
                argPerigee = 90.0200,
                meanAnomaly = 48.1100,
                cachedAtMillis = nowMillis
            ),
            SatelliteElementEntity(
                noradId = 39084,
                name = "LANDSAT 8",
                category = SatelliteCategory.SCIENCE_AND_WEATHER.id,
                epoch = epochIso,
                epochMillis = epochMillis,
                meanMotion = 14.5712,
                eccentricity = 0.00013,
                inclination = 98.2104,
                raan = 128.4300,
                argPerigee = 86.1200,
                meanAnomaly = 302.1800,
                cachedAtMillis = nowMillis
            ),
            SatelliteElementEntity(
                noradId = 41866,
                name = "GOES 16",
                category = SatelliteCategory.SCIENCE_AND_WEATHER.id,
                epoch = epochIso,
                epochMillis = epochMillis,
                meanMotion = 1.0027,
                eccentricity = 0.00016,
                inclination = 0.0450,
                raan = 95.1200,
                argPerigee = 180.4200,
                meanAnomaly = 285.1000,
                cachedAtMillis = nowMillis
            )
        )
    }
}
