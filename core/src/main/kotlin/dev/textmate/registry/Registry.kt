package dev.textmate.registry

import dev.textmate.grammar.Grammar
import dev.textmate.grammar.TokenMetadataConfig
import dev.textmate.grammar.raw.RawGrammar
import dev.textmate.regex.IOnigLib
import dev.textmate.regex.JoniOnigLib

/**
 * Registry for loading and caching TextMate grammars with cross-grammar include resolution.
 * Not thread-safe.
 */
public class Registry(
    private val grammarSource: GrammarSource,
    private val onigLib: IOnigLib = JoniOnigLib()
) {
    private val rawGrammars = mutableMapOf<String, RawGrammar>()
    private val grammars = mutableMapOf<GrammarCacheKey, Grammar>()

    public fun addGrammar(rawGrammar: RawGrammar) {
        rawGrammars[rawGrammar.scopeName] = rawGrammar
        grammars.keys.removeAll { it.scopeName == rawGrammar.scopeName }
    }

    public fun loadGrammar(
        scopeName: String,
        metadataConfig: TokenMetadataConfig = TokenMetadataConfig()
    ): Grammar? {
        val cacheKey = GrammarCacheKey(scopeName, metadataConfig)
        grammars[cacheKey]?.let { return it }

        val raw = resolveRawGrammar(scopeName)
        return raw?.let {
            Grammar(
                rootScopeName = it.scopeName,
                rawGrammar = it,
                onigLib = onigLib,
                grammarLookup = { lookupScope -> resolveRawGrammar(lookupScope) },
                injectionLookup = { rawGrammars.values.filter { injector -> injector.injectionSelector != null } },
                metadataConfig = metadataConfig
            ).also { grammar -> grammars[cacheKey] = grammar }
        }
    }

    private data class GrammarCacheKey(
        val scopeName: String,
        val metadataConfig: TokenMetadataConfig
    )

    private fun resolveRawGrammar(scopeName: String): RawGrammar? {
        rawGrammars[scopeName]?.let { return it }

        val loaded = grammarSource.loadRawGrammar(scopeName) ?: return null
        rawGrammars[scopeName] = loaded

        return loaded
    }
}
