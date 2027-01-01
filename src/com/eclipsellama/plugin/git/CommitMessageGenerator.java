package com.eclipsellama.plugin.git;

import com.eclipsellama.plugin.core.ClientProvider;
import com.eclipsellama.plugin.preferences.EclipseLlamaPreferences;
import com.eclipsellama.plugin.security.PromptSanitizer;

/**
 * Generates commit messages from git diff using AI.
 */
public class CommitMessageGenerator {

	// Debug mode - set to true for development only
	private static final boolean DEBUG_MODE = false;

	// Stores debug info for display
	private static String lastRawResponse = "";
	private static String lastModel = "";

	/**
	 * Generate a commit message from the diff.
	 */
	public static String generate(String diff) {
		if (diff == null || diff.trim().isEmpty()) {
			lastRawResponse = "(no diff provided)";
			return "chore: update files";
		}

		// Summarize multi-file diffs fairly within budget so later files aren't dropped
		String truncatedDiff = summarizeDiff(diff, EclipseLlamaPreferences.getMaxDiffChars());

		// Sanitize user-controlled diff content before it reaches the LLM prompt
		// while preserving line structure for diff hunks.
		String sanitizedDiff = PromptSanitizer.sanitizeMultilineInput(truncatedDiff);

		String promptTemplate = EclipseLlamaPreferences.getCommitPrompt();
		String prompt = promptTemplate + "\n\n" + sanitizedDiff + "\n\nCommit message:";

		try {
			lastModel = EclipseLlamaPreferences.getModel();
			String result = ClientProvider.getClient().generate(prompt, lastModel);
			lastRawResponse = result;

			if (result != null && result.startsWith("Error:")) {
				return result;
			}

			// Clean up the response
			result = cleanResponse(result);

			return result.isEmpty() ? "chore: update files" : result;

		} catch (Exception e) {
			lastRawResponse = "ERROR: " + e.getMessage();
			return "Error: " + e.getMessage();
		}
	}

	/**
	 * Summarizes a git diff within {@code maxChars}, preserving a list of all
	 * changed files and allocating a balanced budget across every file section.
	 */
	public static String summarizeDiff(String diff, int maxChars) {
		if (diff == null || diff.length() <= maxChars) {
			return diff;
		}
		String[] rawSections = diff.split("(?m)^(?=diff --git )");
		java.util.List<String> sections = new java.util.ArrayList<>();
		java.util.List<String> files = new java.util.ArrayList<>();
		for (String s : rawSections) {
			if (s.isBlank()) {
				continue;
			}
			sections.add(s);
			files.add(extractFileName(s));
		}
		if (sections.size() <= 1) {
			return diff.substring(0, maxChars) + "\n... (truncated)";
		}

		StringBuilder sb = new StringBuilder();
		sb.append("Changed files (").append(files.size()).append("): ").append(String.join(", ", files))
				.append("\n\n");

		int remaining = Math.max(500, maxChars - sb.length());
		int perFileBudget = Math.max(200, remaining / sections.size());
		for (String section : sections) {
			if (sb.length() >= maxChars) {
				break;
			}
			int allowed = Math.min(perFileBudget, maxChars - sb.length());
			if (section.length() <= allowed) {
				sb.append(section);
				if (!section.endsWith("\n")) {
					sb.append('\n');
				}
			} else {
				sb.append(section, 0, allowed).append("\n... (truncated)\n");
			}
		}
		return sb.toString();
	}

	private static String extractFileName(String section) {
		int nl = section.indexOf('\n');
		String firstLine = (nl > 0 ? section.substring(0, nl) : section).trim();
		int bIdx = firstLine.lastIndexOf(" b/");
		if (bIdx >= 0) {
			return firstLine.substring(bIdx + 3).trim();
		}
		return firstLine;
	}

	/**
	 * Get debug info for display. TODO: Remove before publishing!
	 */
	public static String getDebugInfo() {
		if (!DEBUG_MODE) {
			return null;
		}
		return "Model: " + lastModel + "\n\n" + "Raw Response:\n" + lastRawResponse;
	}

	/**
	 * Clean the AI response to extract just the commit message.
	 */
	private static String cleanResponse(String response) {
		if (response == null || response.isEmpty()) {
			return "";
		}

		String result = response.trim();

		// Take first line only
		int newline = result.indexOf('\n');
		if (newline > 0) {
			result = result.substring(0, newline).trim();
		}

		// Remove common prefixes (case insensitive)
		String lower = result.toLowerCase();
		String[] prefixes = { "commit:", "message:", "commit message:", "git commit:", "```", "sure,", "here's" };
		for (String prefix : prefixes) {
			if (lower.startsWith(prefix)) {
				result = result.substring(prefix.length()).trim();
				lower = result.toLowerCase();
			}
		}

		// Remove quotes and backticks
		result = result.replace("`", "").replace("\"", "").replace("'", "");

		// Fix "type: actual content" where type is literally "type"
		if (lower.startsWith("type:")) {
			result = "chore:" + result.substring(5);
		}

		// Remove parenthetical explanations like "(because...)" or "(since...)"
		int parenStart = result.indexOf(" (");
		if (parenStart > 5) {
			result = result.substring(0, parenStart).trim();
		}

		// If still invalid, search for valid line in response
		if (!isValidFormat(result)) {
			String[] lines = response.split("\n");
			for (String line : lines) {
				line = line.trim().replace("`", "");
				if (isValidFormat(line)) {
					int paren = line.indexOf(" (");
					if (paren > 5) {
						line = line.substring(0, paren).trim();
					}
					return line;
				}
			}
			return "chore: update files";
		}

		return result;
	}

	/**
	 * Check if message has valid conventional commit format.
	 */
	private static boolean isValidFormat(String msg) {
		if (msg == null || msg.length() < 8 || msg.length() > 100) {
			return false;
		}

		String lower = msg.toLowerCase();
		String[] types = { "feat:", "fix:", "docs:", "style:", "refactor:", "test:", "chore:", "build:", "ci:",
				"perf:" };

		for (String type : types) {
			if (lower.startsWith(type)) {
				return true;
			}
		}

		// Also check with scope: feat(scope):
		if (lower.matches("^(feat|fix|docs|style|refactor|test|chore|build|ci|perf)\\([^)]+\\):.*")) {
			return true;
		}

		return false;
	}

	/**
	 * Generate async and call the callback with result.
	 */
	public static void generateAsync(String diff, java.util.function.Consumer<String> callback) {
		new Thread(() -> {
			String message = generate(diff);
			callback.accept(message);
		}, "EclipseLlama-CommitGen").start();
	}
}
