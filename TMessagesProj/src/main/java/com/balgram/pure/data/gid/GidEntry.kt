package com.balgram.pure.data.gid

/**
 * Single record stored in the local GiD ScamBase cache.
 */
data class GidEntry(
    val userId: Long,
    val reason: String? = null
)
