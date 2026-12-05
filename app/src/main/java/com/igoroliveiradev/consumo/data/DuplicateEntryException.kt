package com.igoroliveiradev.consumo.data

import com.igoroliveiradev.consumo.domain.model.UtilityType

/**
 * Já existe um lançamento do mesmo tipo para o mesmo mês/ano (índice único `type, month, year`).
 * A UI deve mostrar "Já existe um lançamento deste tipo para este mês.".
 */
class DuplicateEntryException(
    val type: UtilityType,
    val month: Int,
    val year: Int,
    cause: Throwable? = null,
) : Exception("Já existe um lançamento deste tipo para este mês.", cause)
