package com.igoroliveiradev.consumo.data

import kotlin.random.Random

/** Geração de id no formato do original (`createEntryId`): `timestamp-random8`. */
object EntryIds {
    private const val ALPHABET = "0123456789abcdefghijklmnopqrstuvwxyz"
    private const val RANDOM_LENGTH = 8

    /** Ex.: `1764950400000-k3j9x0ab` — milissegundos + 8 caracteres base 36. */
    fun create(
        nowMillis: Long = System.currentTimeMillis(),
        random: Random = Random.Default,
    ): String {
        val suffix = CharArray(RANDOM_LENGTH) { ALPHABET[random.nextInt(ALPHABET.length)] }
        return "$nowMillis-${String(suffix)}"
    }
}
