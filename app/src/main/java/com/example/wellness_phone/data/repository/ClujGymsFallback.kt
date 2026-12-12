package com.example.wellness_phone.data.repository

import com.example.wellness_phone.data.model.Quest

/**
 * Câteva săli 18 GYM reale din Cluj-Napoca (date preluate din Azure Maps Search), folosite doar când
 * Azure Maps nu răspunde sau nu găsește nimic. ID-urile sunt cele de la Azure, ca o sală să rămână
 * aceeași indiferent de sursă.
 */
object ClujGymsFallback {
    val gyms: List<Quest> = listOf(
        Quest(
            id = "AO23H0gToBuR6gMkokCXSg",
            title = "18 Gym Gheorgheni",
            address = "Aleea Detunata 1, Cluj-Napoca",
            latitude = 46.7671,
            longitude = 23.6252,
        ),
        Quest(
            id = "5Qg-7xv0-pV-6oEoXqPOaw",
            title = "18 Gym Dorobanti",
            address = "Calea Dorobanților 105, Cluj-Napoca",
            latitude = 46.776506,
            longitude = 23.612094,
        ),
        Quest(
            id = "oyieBVX0P0DCxibWDLJt4Q",
            title = "18 Gym · Aurel Vlaicu",
            address = "Strada Aurel Vlaicu 25, Cluj-Napoca",
            latitude = 46.780767,
            longitude = 23.625387,
        ),
        Quest(
            id = "NlMwb9MW7jImexwked6IdA",
            title = "18 Gym · Calea Turzii",
            address = "Calea Turzii 178, Cluj-Napoca",
            latitude = 46.745412,
            longitude = 23.591164,
        ),
    )
}
