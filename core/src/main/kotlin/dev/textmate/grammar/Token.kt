package dev.textmate.grammar

import dev.textmate.grammar.tokenize.StateStack

public data class Token(
    public val startIndex: Int,
    public val endIndex: Int,
    public val scopes: List<String>,
    public val metadata: EncodedTokenAttributes = EncodedTokenAttributes.EMPTY
)

public data class TokenizeLineResult(
    public val tokens: List<Token>,
    public val ruleStack: StateStack
)

/**
 * Result of binary tokenization.
 *
 * [tokens] stores pairs of `(startIndex, encoded metadata)` using the layout of
 * [EncodedTokenAttributes]. The array always has an even length. Token ends are
 * implicit: each token ends at the next token's start index, or at the original
 * line length for the last token.
 *
 * This is a plain class rather than a data class because [IntArray] equality
 * compares references, not contents.
 */
public class TokenizeLineResult2(
    public val tokens: IntArray,
    public val ruleStack: StateStack
)
