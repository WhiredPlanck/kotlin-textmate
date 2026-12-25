package dev.textmate.registry

import dev.textmate.grammar.Grammar
import dev.textmate.grammar.TokenMetadataConfig
import dev.textmate.grammar.raw.RawGrammar
import dev.textmate.grammar.tokenize.ScopeStack
import dev.textmate.regex.IOnigLib
import dev.textmate.regex.JoniOnigLib
import dev.textmate.theme.NO_THEME_DEFAULTS
import dev.textmate.theme.StyleAttributes
import dev.textmate.theme.Theme
import dev.textmate.theme.ThemeProvider

/**
 * Registry for loading and caching TextMate grammars with cross-grammar include resolution.
 * Not thread-safe.
 */
public class Registry(
    private val grammarSource: GrammarSource,
    private val onigLib: IOnigLib = JoniOnigLib(),
    theme: Theme? = null
) : ThemeProvider {
    private val rawGrammars = mutableMapOf<String, RawGrammar>()
    private val grammars = mutableMapOf<GrammarCacheKey, Grammar>()
    private var currentTheme: Theme? = theme

    public fun setTheme(theme: Theme) {
        currentTheme = theme
    }

    public fun getColorMap(): List<String> = currentTheme?.getColorMap() ?: emptyList()

    override fun themeMatch(scopePath: ScopeStack): StyleAttributes? =
        currentTheme?.themeMatch(scopePath)

    override fun getDefaults(): StyleAttributes =
        currentTheme?.getDefaults() ?: NO_THEME_DEFAULTS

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
                metadataConfig = metadataConfig,
                themeProvider = this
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
