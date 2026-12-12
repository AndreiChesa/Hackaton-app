package com.example.wellness_phone.data.repository

import com.example.wellness_phone.data.model.PlaceCategory
import com.example.wellness_phone.data.model.Quest

/**
 * Bundled places in central Cluj-Napoca (Azure Maps POI category search, 12 Dec 2026), used when there is
 * no network and nothing cached. IDs match Azure Maps so a place added as a task stays the same place.
 */
object ClujPlacesFallback {
    val places: List<Quest> = listOf(
        Quest(
            id = "fnh3KzE5b0JsN9AWIz4Pyw",
            title = "Bianco Milano",
            address = "Piața Unirii 16, Cluj-Napoca",
            latitude = 46.770019,
            longitude = 23.588536,
            category = PlaceCategory.CAFE,
        ),
        Quest(
            id = "3T0_GEZ3T0jk_tNelO8wxw",
            title = "Planetarium Café",
            address = "Piața Unirii 10, Cluj-Napoca",
            latitude = 46.7689,
            longitude = 23.5892,
            category = PlaceCategory.CAFE,
        ),
        Quest(
            id = "_2LWo9UuyGaB7okegPTRjA",
            title = "MUD Specialty Coffee",
            address = "Strada Regele Ferdinand 3, Cluj-Napoca",
            latitude = 46.771351,
            longitude = 23.589612,
            category = PlaceCategory.CAFE,
        ),
        Quest(
            id = "3s-PQfikU66ntXLu39haKg",
            title = "Central Park Șimion Bărnuțiu",
            address = "Parcul Central, Cluj-Napoca",
            latitude = 46.771683,
            longitude = 23.583306,
            category = PlaceCategory.PARK,
        ),
        Quest(
            id = "VPJ4pBnd-38X7P4CUvYffA",
            title = "Parcul Ion Luca Caragiale",
            address = "Strada Gheorghe Barițiu 25, Cluj-Napoca",
            latitude = 46.772458,
            longitude = 23.586451,
            category = PlaceCategory.PARK,
        ),
        Quest(
            id = "epJno2_aK_dQSTJBwjBeVQ",
            title = "Parcul Horea",
            address = "Strada Nicolaus Copernicus & Strada General Dragalina, Cluj-Napoca",
            latitude = 46.7742,
            longitude = 23.5868,
            category = PlaceCategory.PARK,
        ),
        Quest(
            id = "beMz1qKiisHKjD_FCgEzqg",
            title = "Biblioteca de Istorie Modernă",
            address = "Strada Napoca 11, Cluj-Napoca",
            latitude = 46.768029,
            longitude = 23.588576,
            category = PlaceCategory.LIBRARY,
        ),
        Quest(
            id = "Qx2CdYBmqe1CHYYO-wkfMg",
            title = "Biblioteca Universității de Artă și Design UAD",
            address = "Strada Sextil Pușcariu 1, Cluj-Napoca",
            latitude = 46.771078,
            longitude = 23.587511,
            category = PlaceCategory.LIBRARY,
        ),
        Quest(
            id = "kSZqaLsX3P_4XjhqOGqA1g",
            title = "Biblioteca de Filosofie",
            address = "Strada Mihail Kogălniceanu 1, Cluj-Napoca",
            latitude = 46.767541,
            longitude = 23.591452,
            category = PlaceCategory.LIBRARY,
        ),
        Quest(
            id = "HOAPfFveN90wECF6V6xWvA",
            title = "Muzeul de Artă",
            address = "Piața Unirii 30, Cluj-Napoca",
            latitude = 46.770599,
            longitude = 23.590341,
            category = PlaceCategory.MUSEUM,
        ),
        Quest(
            id = "Dq4n0T0nc0TExHymIIRdWw",
            title = "Ethnographical Museum of Transylvania",
            address = "Strada Memorandumului 21, Cluj-Napoca",
            latitude = 46.76924,
            longitude = 23.58668,
            category = PlaceCategory.MUSEUM,
        ),
        Quest(
            id = "xYgy4-hXR6kWKE19jR5nmA",
            title = "Muzeul Național de Istorie a Transilvaniei",
            address = "Strada Constantin Daicoviciu 2, Cluj-Napoca",
            latitude = 46.771574,
            longitude = 23.58629,
            category = PlaceCategory.MUSEUM,
        ),
        Quest(
            id = "WxTLi_gAKUt1-MxlRJtH3g",
            title = "Cinema Victoria",
            address = "Bulevardul Eroilor 51, Cluj-Napoca",
            latitude = 46.77071,
            longitude = 23.59609,
            category = PlaceCategory.CINEMA,
        ),
        Quest(
            id = "9fcO5IKDqDNCDvkghs8fDg",
            title = "Cinema Arta",
            address = "Strada Universităii 3, Cluj-Napoca",
            latitude = 46.768091,
            longitude = 23.59049,
            category = PlaceCategory.CINEMA,
        ),
        Quest(
            id = "4YnftXyyXXOGnE1nVTNKpw",
            title = "'Florin Piersic' Cinema",
            address = "Piața Mihai Viteazu 11-13, Cluj-Napoca",
            latitude = 46.77467,
            longitude = 23.590279,
            category = PlaceCategory.CINEMA,
        ),
        Quest(
            id = "JAcdZKRugy3J7-oDPzGJRA",
            title = "Stay Fit Gym",
            address = "Strada Regele Ferdinand 22-26 22, Cluj-Napoca",
            latitude = 46.772964,
            longitude = 23.589911,
            category = PlaceCategory.SPORT,
        ),
        Quest(
            id = "yN-OlkF-ecl3KKCSK0RouQ",
            title = "White Yoga Studio",
            address = "Strada Georges Clemenceau 6, Cluj-Napoca",
            latitude = 46.77097,
            longitude = 23.586325,
            category = PlaceCategory.SPORT,
        ),
        Quest(
            id = "XOIztlZXqWPjjpzh7tetwA",
            title = "Sport Brassai",
            address = "Strada Cotită 2, Cluj-Napoca",
            latitude = 46.771989,
            longitude = 23.591254,
            category = PlaceCategory.SPORT,
        ),
    )
}
