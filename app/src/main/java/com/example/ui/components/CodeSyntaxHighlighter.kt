package com.example.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight

/**
 * Lightweight, zero-dependency syntax highlighter for fenced code blocks.
 * Works safely on partial/streaming code without failing on unclosed strings or comments.
 */
object CodeSyntaxHighlighter {
    private val ColorKeyword = Color(0xFFC792EA)
    private val ColorString = Color(0xFF7BE8A8)
    private val ColorNumber = Color(0xFFFFCB6B)
    private val ColorComment = Color(0xFF7D7899)
    private val ColorType = Color(0xFF7EE7FA)
    private val ColorFunction = Color(0xFF82AAFF)
    private val ColorAnnotation = Color(0xFFFF9CAC)

    private val CommonKeywords = setOf(
        "fun", "val", "var", "class", "object", "interface", "enum", "sealed", "data",
        "override", "private", "public", "protected", "internal", "suspend", "return",
        "if", "else", "when", "for", "while", "do", "try", "catch", "finally", "throw",
        "import", "package", "companion", "init", "this", "super", "null", "true", "false",
        "def", "lambda", "from", "as", "with", "yield", "async", "await", "elif", "pass",
        "None", "True", "False", "and", "or", "not", "in", "is", "global", "nonlocal",
        "function", "const", "let", "export", "default", "new", "switch", "case", "break",
        "continue", "typeof", "instanceof", "undefined", "void", "static", "extends",
        "implements", "final", "abstract", "boolean", "int", "long", "float", "double",
        "String", "SELECT", "FROM", "WHERE", "INSERT", "INTO", "VALUES", "UPDATE", "SET",
        "DELETE", "CREATE", "TABLE", "JOIN", "ON", "ORDER", "BY", "GROUP", "LIMIT",
        "select", "where", "insert", "update", "delete", "create", "table", "join",
        "echo", "fi", "then", "done", "esac"
    )

    private val TokenRegex = Regex(
        """(//[^\n]*|/\*[\s\S]*?\*/|#[^\n]*|"(?:\\.|[^"\\])*"|'(?:\\.|[^'\\])*'|`(?:\\.|[^`\\])*`|@[A-Za-z_][A-Za-z0-9_]*|\b\d+(?:\.\d+)?[fFLl]?\b|\b[A-Za-z_][A-Za-z0-9_]*\b)"""
    )

    fun highlight(code: String, language: String, baseColor: Color, showCursor: Boolean): AnnotatedString {
        val lang = language.lowercase().trim()
        val isHashCommentLang = lang in setOf("py", "python", "sh", "bash", "shell", "yaml", "yml", "toml", "r")
        val isPlainText = lang in setOf("text", "txt", "plain", "md", "markdown")

        return buildAnnotatedString {
            append(code)
            addStyle(SpanStyle(color = baseColor), 0, code.length)

            if (!isPlainText && code.length <= 24_000) {
                TokenRegex.findAll(code).forEach { match ->
                    val token = match.value
                    val start = match.range.first
                    val end = match.range.last + 1

                    val style: SpanStyle? = when {
                        token.startsWith("//") || token.startsWith("/*") ->
                            SpanStyle(color = ColorComment, fontStyle = FontStyle.Italic)

                        token.startsWith("#") ->
                            if (isHashCommentLang || lang.isEmpty()) {
                                SpanStyle(color = ColorComment, fontStyle = FontStyle.Italic)
                            } else {
                                SpanStyle(color = ColorAnnotation)
                            }

                        token.startsWith("\"") || token.startsWith("'") || token.startsWith("`") ->
                            SpanStyle(color = ColorString)

                        token.startsWith("@") ->
                            SpanStyle(color = ColorAnnotation, fontWeight = FontWeight.Medium)

                        token.first().isDigit() ->
                            SpanStyle(color = ColorNumber)

                        token in CommonKeywords ->
                            SpanStyle(color = ColorKeyword, fontWeight = FontWeight.SemiBold)

                        token.first().isUpperCase() && token.any { it.isLowerCase() } ->
                            SpanStyle(color = ColorType)

                        end < code.length && code[end] == '(' ->
                            SpanStyle(color = ColorFunction)

                        else -> null
                    }

                    if (style != null) {
                        addStyle(style, start, end)
                    }
                }
            }

            if (showCursor) {
                append(" ▌")
            }
        }
    }
}
