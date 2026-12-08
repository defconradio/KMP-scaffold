package com.example.shared.domain.usecase

import com.example.shared.domain.model.GitPush

/**
 * Parses a shell command line for a `git push` invocation (GH-600 Domain 6).
 *
 * Only the part of the line after `git push` is considered, and parsing stops at the next shell
 * operator, so a chained command (`./gradlew build && git push origin master`) is attributed to the
 * push rather than to the first command. Returns `null` when the line contains no push at all.
 */
class ExtractGitPushUseCase {

    operator fun invoke(command: String): GitPush? {
        val tokens = command.split(Regex("\\s+")).filter { it.isNotEmpty() }
        val start = tokens.indexOfFirst { it == "git" }
            .takeIf { it != -1 && tokens.getOrNull(it + 1) == "push" }
            ?: return null

        val operators = setOf("&&", "||", ";", "|", ">", "<")
        val stop = (start + 2 until tokens.size).firstOrNull { tokens[it] in operators } ?: tokens.size
        val args = tokens.subList(start + 2, stop).map { it.trim('\'', '"') }

        val forced = args.any {
            it == "--force" || it == "--force-with-lease" || (it.startsWith("-") && !it.startsWith("--") && 'f' in it)
        }
        val positional = args.filterNot { it.startsWith("-") }

        // Positional order is [remote, refspec...]; without a refspec the target is unprovable.
        val refspecs = positional.drop(1)
        val targets = refspecs.map { spec ->
            val ref = spec.substringAfterLast(':')
            ref.removePrefix("refs/heads/")
        }

        return GitPush(targets = targets, refspecs = refspecs, forced = forced)
    }
}
