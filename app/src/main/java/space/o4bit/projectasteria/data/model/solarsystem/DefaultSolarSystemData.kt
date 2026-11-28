package space.o4bit.projectasteria.data.model.solarsystem

import space.o4bit.projectasteria.data.local.CelestialBodyEntity
import space.o4bit.projectasteria.data.model.solarsystem.catalog.SolarSystemCatalog1
import space.o4bit.projectasteria.data.model.solarsystem.catalog.SolarSystemCatalog2
import space.o4bit.projectasteria.data.model.solarsystem.catalog.SolarSystemCatalog3
import space.o4bit.projectasteria.data.model.solarsystem.catalog.SolarSystemCatalog4
import space.o4bit.projectasteria.data.model.solarsystem.catalog.SolarSystemCatalog5
import space.o4bit.projectasteria.data.model.solarsystem.catalog.SolarSystemCatalog6
import space.o4bit.projectasteria.data.model.solarsystem.catalog.SolarSystemCatalog7
import space.o4bit.projectasteria.data.model.solarsystem.catalog.SolarSystemCatalog8
import space.o4bit.projectasteria.data.model.solarsystem.catalog.SolarSystemCatalog9
import space.o4bit.projectasteria.data.model.solarsystem.catalog.SolarSystemCatalog10

object DefaultSolarSystemData {
    val initialBodies: List<CelestialBodyEntity> by lazy {
        buildList(1500) {
            addAll(SolarSystemCatalog1.bodies)
            addAll(SolarSystemCatalog2.bodies)
            addAll(SolarSystemCatalog3.bodies)
            addAll(SolarSystemCatalog4.bodies)
            addAll(SolarSystemCatalog5.bodies)
            addAll(SolarSystemCatalog6.bodies)
            addAll(SolarSystemCatalog7.bodies)
            addAll(SolarSystemCatalog8.bodies)
            addAll(SolarSystemCatalog9.bodies)
            addAll(SolarSystemCatalog10.bodies)
        }
    }
}
