package com.dalmuina.fraseafrase.core.data.catalog

import android.annotation.SuppressLint
import android.content.Context
import com.dalmuina.fraseafrase.core.data.di.IoDispatcher
import com.dalmuina.fraseafrase.core.domain.purchases.Pack
import com.dalmuina.fraseafrase.core.domain.purchases.PackId
import com.dalmuina.fraseafrase.core.domain.purchases.PackRepository
import com.dalmuina.fraseafrase.core.domain.spacedrepetition.PhraseId
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import javax.inject.Inject

/**
 * Packs of the registry packaged in the assets, read the same way as the catalog seeding does. It is the only pack
 * source, so it implements the port directly. [resolveText] returns the string of a text key, or `null` if there is
 * none, in which case the pack id is used as its name and its description is empty.
 */
class AssetPackDataSource internal constructor(
    private val read: (path: String) -> String?,
    private val resolveText: (key: String) -> String?,
    private val dispatcher: CoroutineDispatcher,
) : PackRepository {

    @Inject
    constructor(
        @ApplicationContext context: Context,
        @IoDispatcher dispatcher: CoroutineDispatcher,
    ) : this(
        read = context::readAssetOrNull,
        resolveText = { key -> context.stringNamed(key) },
        dispatcher = dispatcher,
    )

    override suspend fun packs(): List<Pack> = withContext(dispatcher) {
        PackRegistryJson.packaged(read).map { entry ->
            Pack(
                id = PackId(entry.id),
                name = resolveText(entry.nameKey) ?: entry.id,
                description = resolveText(entry.descriptionKey).orEmpty(),
                sampleIds = entry.sampleIds.map(::PhraseId),
            )
        }
    }

    /** Play product of each pack of the registry; a pack outside the registry has none. */
    suspend fun productIds(): Map<PackId, String> = withContext(dispatcher) {
        PackRegistryJson.packaged(read).associate { entry -> PackId(entry.id) to entry.productId }
    }
}

// The keys come from an asset, not from R, so they can only be resolved by name.
@SuppressLint("DiscouragedApi")
private fun Context.stringNamed(name: String): String? {
    val resourceId = resources.getIdentifier(name, "string", packageName)
    return if (resourceId == 0) null else getString(resourceId)
}
