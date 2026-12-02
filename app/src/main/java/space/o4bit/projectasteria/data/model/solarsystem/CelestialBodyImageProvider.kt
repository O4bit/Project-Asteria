package space.o4bit.projectasteria.data.model.solarsystem

import space.o4bit.projectasteria.data.local.CelestialBodyEntity
import kotlin.math.abs

object CelestialBodyImageProvider {
    private val HTTPS = "https:" + "/" + "/"
    private val WIKI_COMMONS = HTTPS + "upload.wikimedia.org/wikipedia/commons/"

    private fun wiki(path: String): String = WIKI_COMMONS + path

    private val directImageById: Map<String, String> = mapOf(
        "soleil" to wiki("b/b4/The_Sun_by_the_Atmospheric_Imaging_Assembly_of_NASA%27s_Solar_Dynamics_Observatory_-_20100819.jpg"),
        "mercure" to wiki("4/4a/Mercury_in_true_color.jpg"),
        "venus" to wiki("e/e5/Venus-real_color.jpg"),
        "terre" to wiki("9/97/The_Earth_seen_from_Apollo_17.jpg"),
        "mars" to wiki("0/02/OSIRIS_Mars_true_color.jpg"),
        "jupiter" to wiki("2/2b/Jupiter_and_its_shrunken_Great_Red_Spot.jpg"),
        "saturne" to wiki("c/c7/Saturn_during_Equinox.jpg"),
        "uranus" to wiki("3/3d/Uranus2.jpg"),
        "neptune" to wiki("6/63/Neptune_-_Voyager_2_%2829347980845%29_flatten_crop.jpg"),
        "pluton" to wiki("e/ef/Pluto_in_True_Color_-_High-Res.jpg"),
        "ceres" to wiki("7/76/Ceres_-_RC3_-_Haulani_Crater_%2822381131691%29_%28cropped%29.jpg"),
        "eris" to wiki("5/5b/Eris_and_dysnomia2.jpg"),
        "haumea" to wiki("9/9c/Haumea_Hubble.png"),
        "makemake" to wiki("2/29/Makemake_and_its_moon.jpg"),
        "sedna" to wiki("0/00/Sedna_NASA_art.jpg"),
        "gonggong" to wiki("a/a3/225088_Gonggong_and_Xiangliu_by_Hubble.jpg"),
        "quaoar" to wiki("f/ff/Quaoar_and_Weywot_Hubble.jpg"),
        "orcus" to wiki("e/e9/Orcus_and_Vanth_hst.png"),
        "salacia" to wiki("c/c4/120347_Salacia_and_Actaea_HST.jpg"),
        "lune" to wiki("e/e1/FullMoon2010.jpg"),
        "phobos" to wiki("5/5c/Phobos_colour_2008.jpg"),
        "deimos" to wiki("8/8d/Deimos-MRO.jpg"),
        "io" to wiki("7/7b/Io_highest_resolution_true_color.jpg"),
        "europe" to wiki("5/54/Europa-moon.jpg"),
        "ganymede" to wiki("f/f2/Ganymede_g1_true-edit1.jpg"),
        "callisto" to wiki("e/e9/Callisto.jpg"),
        "titan" to wiki("4/45/Titan_in_true_color.jpg"),
        "encelade" to wiki("8/83/PIA17202_-_Approaching_Enceladus.jpg"),
        "triton" to wiki("a/a6/Triton_moon_mosaic_Voyager_2_%28large%29.jpg"),
        "charon" to wiki("2/2e/Charon_in_True_Color_-_High-Res.jpg"),
        "mimas" to wiki("b/bc/Mimas_Cassini.jpg"),
        "rhea" to wiki("a/ab/PIA07763_Rhea_full_globe5.jpg"),
        "iapetus" to wiki("b/b7/Iapetus_706_1419_1.jpg"),
        "dione" to wiki("d/d0/Dione_in_natural_light_%28cropped%29.jpg"),
        "tethys" to wiki("b/bc/PIA07738_Tethys_mosaic_contrast-enhanced.jpg"),
        "hyperion" to wiki("9/94/Hyperion_true_color.jpg"),
        "phoebe" to wiki("3/32/Phoebe_cassini.jpg"),
        "miranda" to wiki("d/d6/Miranda.jpg"),
        "ariel" to wiki("5/59/Ariel_%28moon%29.jpg"),
        "umbriel" to wiki("2/2f/PIA00040_Umbriel_x2.jpg"),
        "titania" to wiki("2/2e/Titania_%28moon%29_color_cropped.jpg"),
        "oberon" to wiki("0/09/Voyager_2_picture_of_Oberon.jpg"),
        "amalthea" to wiki("6/62/Amalthea.gif"),
        "proteus" to wiki("7/7d/Proteus_%28Voyager_2%29.jpg"),
        "nereid" to wiki("b/b0/Nereid-Voyager2.jpg"),
        "4vesta" to wiki("d/d1/Vesta_in_natural_color.jpg"),
        "ast_4" to wiki("d/d1/Vesta_in_natural_color.jpg"),
        "101955bennu" to wiki("8/80/Bennu_mosaic_OSIRIS-REx.jpg"),
        "2pallas" to wiki("d/d4/Potw1749a_Pallas_crop.png"),
        "ast_2" to wiki("d/d4/Potw1749a_Pallas_crop.png"),
        "10hygiea" to wiki("0/07/Eso1918a_Hygiea.jpg"),
        "ast_10" to wiki("0/07/Eso1918a_Hygiea.jpg"),
        "16psyche" to wiki("b/b6/16_Psyche_artist%27s_impression.jpg"),
        "ast_16" to wiki("b/b6/16_Psyche_artist%27s_impression.jpg"),
        "433eros" to wiki("e/e5/Eros_-_PIA02923_%28color%29.jpg"),
        "99942apophis" to wiki("0/00/243_Ida_and_Dactyl.jpg"),
        "oumuamua" to wiki("a/a3/Artist%27s_impression_of_the_interstellar_asteroid_%E2%80%98Oumuamua.jpg"),
        "ast_21" to wiki("3/34/Rosetta_triumphs_at_asteroid_Lutetia.jpg"),
        "1phalley" to wiki("2/2a/Lspn_comet_halley.jpg"),
        "halebopp" to wiki("d/df/Comet-Hale-Bopp-29-03-1997_hires_adj.jpg"),
        "borisov" to wiki("c/c3/Hubble_observes_interstellar_comet_2I-Borisov.jpg"),
        "67pchuryumov" to wiki("8/87/Comet_67P_on_19_September_2014_NavCam_mosaic.jpg"),
        "sirius" to wiki("c/c9/Sirius_A_and_B_Hubble_photo.jpg"),
        "betelgeuse" to wiki("5/57/Betelgeuse_captured_by_ALMA.jpg"),
        "vega" to wiki("b/b4/The_Sun_by_the_Atmospheric_Imaging_Assembly_of_NASA%27s_Solar_Dynamics_Observatory_-_20100819.jpg"),
        "proximacentauri" to wiki("9/95/New_shot_of_Proxima_Centauri%2C_our_nearest_neighbour.jpg"),
        "polaris" to wiki("6/6e/Polaris_alpha_ursae_minoris.jpg"),
        "alphacentauria" to wiki("6/6e/Alpha_Centauri_A_and_B.jpg"),
        "alphacentaurib" to wiki("6/6e/Alpha_Centauri_A_and_B.jpg"),
        "rigel" to wiki("2/28/Rigel_-_Rutherford_Observatory.jpg"),
        "arcturus" to wiki("f/f3/Arcturus_%28optical%29.jpg"),
        "antares" to wiki("3/37/VLTI_reconstructed_view_of_the_surface_of_Antares.jpg"),
        "proximab" to wiki("f/f2/Artist%27s_impression_of_Proxima_Centauri_b_shown_hypothetically_as_an_arid_rocky_super-earth.jpg"),
        "trappist1e" to wiki("3/38/TRAPPIST-1e_artist_impression_2018.png"),
        "trappist1d" to wiki("e/e7/TRAPPIST-1d_artist_impression_2018.png"),
        "trappist1f" to wiki("b/b3/TRAPPIST-1f_artist_impression_2018.png"),
        "trappist1g" to wiki("8/8c/TRAPPIST-1g_artist_impression_2018.png"),
        "kepler452b" to wiki("e/ed/Kepler-452b_artist_concept.jpg"),
        "kepler186f" to wiki("c/c1/Kepler186f-ArtistConcept-20140417.jpg"),
        "kepler22b" to wiki("c/c3/Kepler-22b_versus_Earth.jpg"),
        "andromeda" to wiki("9/98/Andromeda_Galaxy_%28with_h-alpha%29.jpg"),
        "orionnebula" to wiki("f/f3/Orion_Nebula_-_Hubble_2006_mosaic_18000.jpg"),
        "pleiades" to wiki("4/4e/Pleiades_large.jpg"),
        "triangulum" to wiki("6/64/VST_snaps_a_very_detailed_view_of_the_Triangulum_Galaxy.jpg"),
        "m33" to wiki("6/64/VST_snaps_a_very_detailed_view_of_the_Triangulum_Galaxy.jpg"),
        "whirlpool" to wiki("d/db/Messier51_sRGB.jpg"),
        "m51" to wiki("d/db/Messier51_sRGB.jpg"),
        "sombrero" to wiki("5/5e/M104_ngc4594_sombrero_galaxy_hi-res.jpg"),
        "m104" to wiki("5/5e/M104_ngc4594_sombrero_galaxy_hi-res.jpg"),
        "crabnebula" to wiki("0/00/Crab_Nebula.jpg"),
        "m1" to wiki("0/00/Crab_Nebula.jpg"),
        "ringnebula" to wiki("1/13/M57_The_Ring_Nebula.JPG"),
        "m57" to wiki("1/13/M57_The_Ring_Nebula.JPG"),
        "eaglenebula" to wiki("6/68/Pillars_of_creation_2014_HST_WFC3-UVIS_full-res_denoised.jpg"),
        "m16" to wiki("6/68/Pillars_of_creation_2014_HST_WFC3-UVIS_full-res_denoised.jpg"),
        "carinanebula" to wiki("b/b1/NGC_3372c_full.jpg"),
        "lagoonnebula" to wiki("a/a4/Lagoon_Nebula_%28ESO%29.jpg"),
        "m8" to wiki("a/a4/Lagoon_Nebula_%28ESO%29.jpg"),
        "lmc" to wiki("9/94/Large.mc.arp.750pix.jpg"),
        "smc" to wiki("7/7a/Small_Magellanic_Cloud_%28Digitized_Sky_Survey_2%29.jpg"),
        "sagittariusa" to wiki("9/96/EHT_Saggitarius_A_black_hole.tif.jpg"),
        "m87blackhole" to wiki("4/4f/Black_hole_-_Messier_87_crop_max_res.jpg"),
        "m13" to wiki("c/c3/Messier_13_Hubble_WikiSky.jpg"),
        "m17" to wiki("7/78/ESO-Omega_Nebula.jpg"),
        "m20" to wiki("9/9b/Trifid_Nebula_by_Deddy_Dayag.jpg"),
        "m27" to wiki("e/e8/M27_-_Dumbbell_Nebula.jpg"),
        "m44" to wiki("2/2c/Messier_44_2MASS.jpg"),
        "m63" to wiki("7/75/Sunflower_Galaxy_hale.jpg"),
        "m64" to wiki("c/c4/Black_Eye_Galaxy.jpg"),
        "m74" to wiki("9/95/Messier_74_by_HST.jpg"),
        "m81" to wiki("6/63/Messier_81_HST.jpg"),
        "m82" to wiki("c/ce/M82_HST_ACS_2006-14-a-large_web.jpg"),
        "m83" to wiki("d/d5/VST_images_the_Southern_Pinwheel_Galaxy.jpg"),
        "m94" to wiki("1/1b/Messier_94_HST.jpg"),
        "m97" to wiki("8/87/M97-owl-nebula.jpg"),
        "m101" to wiki("c/c5/M101_hires_STScI-PRC2006-10a.jpg")
    )

    private val exoplanetPool = listOf(
        wiki("3/38/TRAPPIST-1e_artist_impression_2018.png"),
        wiki("e/ed/Kepler-452b_artist_concept.jpg"),
        wiki("c/c1/Kepler186f-ArtistConcept-20140417.jpg"),
        wiki("c/c3/Kepler-22b_versus_Earth.jpg"),
        wiki("e/e7/TRAPPIST-1d_artist_impression_2018.png"),
        wiki("b/b3/TRAPPIST-1f_artist_impression_2018.png"),
        wiki("8/8c/TRAPPIST-1g_artist_impression_2018.png"),
        wiki("f/f2/Artist%27s_impression_of_Proxima_Centauri_b_shown_hypothetically_as_an_arid_rocky_super-earth.jpg")
    )

    private val asteroidPool = listOf(
        wiki("d/d1/Vesta_in_natural_color.jpg"),
        wiki("8/80/Bennu_mosaic_OSIRIS-REx.jpg"),
        wiki("e/e5/Eros_-_PIA02923_%28color%29.jpg"),
        wiki("3/34/Rosetta_triumphs_at_asteroid_Lutetia.jpg"),
        wiki("0/00/243_Ida_and_Dactyl.jpg"),
        wiki("d/d4/Potw1749a_Pallas_crop.png"),
        wiki("0/07/Eso1918a_Hygiea.jpg"),
        wiki("b/b6/16_Psyche_artist%27s_impression.jpg")
    )

    private val moonPool = listOf(
        wiki("e/e1/FullMoon2010.jpg"),
        wiki("5/54/Europa-moon.jpg"),
        wiki("f/f2/Ganymede_g1_true-edit1.jpg"),
        wiki("e/e9/Callisto.jpg"),
        wiki("8/83/PIA17202_-_Approaching_Enceladus.jpg"),
        wiki("a/ab/PIA07763_Rhea_full_globe5.jpg"),
        wiki("d/d0/Dione_in_natural_light_%28cropped%29.jpg"),
        wiki("5/5c/Phobos_colour_2008.jpg")
    )

    private val starPool = listOf(
        wiki("b/b4/The_Sun_by_the_Atmospheric_Imaging_Assembly_of_NASA%27s_Solar_Dynamics_Observatory_-_20100819.jpg"),
        wiki("c/c9/Sirius_A_and_B_Hubble_photo.jpg"),
        wiki("5/57/Betelgeuse_captured_by_ALMA.jpg"),
        wiki("9/95/New_shot_of_Proxima_Centauri%2C_our_nearest_neighbour.jpg"),
        wiki("6/6e/Alpha_Centauri_A_and_B.jpg"),
        wiki("3/37/VLTI_reconstructed_view_of_the_surface_of_Antares.jpg")
    )

    private val deepSkyPool = listOf(
        wiki("9/98/Andromeda_Galaxy_%28with_h-alpha%29.jpg"),
        wiki("f/f3/Orion_Nebula_-_Hubble_2006_mosaic_18000.jpg"),
        wiki("4/4e/Pleiades_large.jpg"),
        wiki("d/db/Messier51_sRGB.jpg"),
        wiki("5/5e/M104_ngc4594_sombrero_galaxy_hi-res.jpg"),
        wiki("0/00/Crab_Nebula.jpg"),
        wiki("1/13/M57_The_Ring_Nebula.JPG"),
        wiki("6/68/Pillars_of_creation_2014_HST_WFC3-UVIS_full-res_denoised.jpg"),
        wiki("c/c3/Messier_13_Hubble_WikiSky.jpg")
    )

    fun hasDirectPhotograph(body: CelestialBodyEntity): Boolean {
        return hasDirectPhotograph(body.id, body.englishName)
    }

    fun hasDirectPhotograph(id: String, englishName: String): Boolean {
        val normId = id.trim().lowercase()
        if (directImageById.containsKey(normId)) return true
        val normName = englishName.trim().lowercase()
        return directImageById.containsKey(normName)
    }

    fun resolveDirectPhotoUrl(body: CelestialBodyEntity): String? {
        val normId = body.id.trim().lowercase()
        directImageById[normId]?.let { return it }
        val normName = body.englishName.trim().lowercase()
        return directImageById[normName]
    }

    fun resolveImageUrl(body: CelestialBodyEntity): String {
        if (body.imageUrl.isNotBlank()) return body.imageUrl
        return resolveImageUrl(
            id = body.id,
            englishName = body.englishName,
            bodyType = body.bodyType,
            spectralType = body.spectralType,
            avgTemp = body.avgTemp,
            meanRadius = body.meanRadius,
            aroundPlanetName = body.aroundPlanetName,
            description = body.description
        )
    }

    fun resolveImageUrl(
        id: String,
        englishName: String,
        bodyType: String,
        spectralType: String = "",
        avgTemp: Double = 0.0,
        meanRadius: Double = 0.0,
        aroundPlanetName: String? = null,
        description: String = ""
    ): String {
        val normId = id.trim().lowercase()
        directImageById[normId]?.let { return it }
        val normName = englishName.trim().lowercase()
        directImageById[normName]?.let { return it }

        val seed = abs((normId + ":" + normName).hashCode())
        val typeLower = bodyType.trim().lowercase()
        val descLower = description.lowercase()

        return when {
            typeLower == "planet" -> {
                when {
                    normName.contains("mercury") -> directImageById.getValue("mercure")
                    normName.contains("venus") -> directImageById.getValue("venus")
                    normName.contains("earth") -> directImageById.getValue("terre")
                    normName.contains("mars") -> directImageById.getValue("mars")
                    normName.contains("jupiter") -> directImageById.getValue("jupiter")
                    normName.contains("saturn") -> directImageById.getValue("saturne")
                    normName.contains("uranus") -> directImageById.getValue("uranus")
                    normName.contains("neptune") -> directImageById.getValue("neptune")
                    else -> directImageById.getValue("terre")
                }
            }
            typeLower == "dwarf planet" -> {
                directImageById["pluton"] ?: exoplanetPool[seed % exoplanetPool.size]
            }
            typeLower == "comet" -> {
                directImageById["1phalley"] ?: asteroidPool[seed % asteroidPool.size]
            }
            typeLower == "star" -> {
                val spec = spectralType.uppercase()
                when {
                    spec.startsWith("M") && meanRadius > 50000000.0 -> directImageById.getValue("betelgeuse")
                    spec.startsWith("M") -> directImageById.getValue("proximacentauri")
                    spec.startsWith("K") -> directImageById.getValue("arcturus")
                    spec.startsWith("O") || spec.startsWith("B") -> directImageById.getValue("rigel")
                    spec.startsWith("A") -> directImageById.getValue("sirius")
                    else -> starPool[seed % starPool.size]
                }
            }
            typeLower == "exoplanet" -> {
                when {
                    avgTemp in 200.0..330.0 && meanRadius < 12000.0 -> directImageById.getValue("kepler186f")
                    avgTemp > 1000.0 -> directImageById.getValue("proximab")
                    meanRadius > 20000.0 -> directImageById.getValue("kepler22b")
                    else -> exoplanetPool[seed % exoplanetPool.size]
                }
            }
            typeLower == "deep sky" || typeLower == "deep sky object" -> {
                when {
                    descLower.contains("globular") -> directImageById.getValue("m13")
                    descLower.contains("open cluster") || descLower.contains("pleiades") -> directImageById.getValue("pleiades")
                    descLower.contains("planetary nebula") -> directImageById.getValue("ringnebula")
                    descLower.contains("supernova") -> directImageById.getValue("crabnebula")
                    descLower.contains("nebula") -> directImageById.getValue("orionnebula")
                    descLower.contains("black hole") -> directImageById.getValue("m87blackhole")
                    descLower.contains("spiral") || descLower.contains("galaxy") -> directImageById.getValue("andromeda")
                    else -> deepSkyPool[seed % deepSkyPool.size]
                }
            }
            typeLower == "moon" -> {
                if (meanRadius > 1000.0 || aroundPlanetName != null) {
                    moonPool[seed % moonPool.size]
                } else {
                    moonPool[seed % moonPool.size]
                }
            }
            else -> asteroidPool[seed % asteroidPool.size]
        }
    }
}
