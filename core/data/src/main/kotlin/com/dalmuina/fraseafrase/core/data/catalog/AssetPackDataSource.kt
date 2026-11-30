package com.dalmuina.fraseafrase.core.data.catalog

import android.annotation.SuppressLint
import android.content.Context
import com.dalmuina.fraseafrase.core.data.di.IoDispatcher
import com.dalmuina.fraseafrase.core.domain.purchases.Pack
import com.dalmuina.fraseafrase.core.domain.purchases.PackId
import com.dalmuina.fraseafrase.core.domain.purchases.PackRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import javax.inject.Inject

/**
 * Packs of the registry packaged in the assets, read the same way as the catalog seeding does. It is the only pack
 * source, so it implements the port directly. [resolveName] returns the string of a name key, or `null` if there is
 * none, in which case the pack id is used as its name.
 */
class AssetPackDataSource internal constructor(
    private val read: (path: String) -> String?,
    private val resolveName: (nameKey: String) -> String?,
    private val dispatcher: CoroutineDispatcher,
) : PackRepository {

    @Inject
    constructor(
        @ApplicationContext context: Context,
        @IoDispatcher dispatcher: CoroutineDispatcher,
    ) : this(
        read = context::readAssetOrNull,
        resolveName = { nameKey -> context.stringNamed(nameKey) },
        dispatcher = dispatcher,
    )

    override suspend fun packs(): List<Pack> = withContext(dispatcher) {
        PackRegistryJson.packaged(read).map { entry ->
            Pack(id = PackId(entry.id), name = resolveName(entry.nameKey) ?: entry.id)
        }
    }
}

// The keys come from an asset, not from R, so they can only be resolved by name.
@SuppressLint("DiscouragedApi")
private fun Context.stringNamed(name: String): String? {
    val resourceId = resources.getIdentifier(name, "string", packageName)
    return if (resourceId == 0) null else getString(resourceId)
}
