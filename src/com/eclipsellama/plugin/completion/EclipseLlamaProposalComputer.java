package com.eclipsellama.plugin.completion;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.jdt.ui.text.java.ContentAssistInvocationContext;
import org.eclipse.jdt.ui.text.java.IJavaCompletionProposalComputer;
import org.eclipse.jdt.ui.text.java.JavaContentAssistInvocationContext;
import org.eclipse.jface.text.IDocument;
import org.eclipse.jface.text.contentassist.CompletionProposal;
import org.eclipse.jface.text.contentassist.ICompletionProposal;
import org.eclipse.jface.text.contentassist.IContextInformation;

import com.eclipsellama.plugin.core.ClientProvider;
import com.eclipsellama.plugin.preferences.EclipseLlamaPreferences;

/**
 * Non-blocking AI code completion for the Java editor. Uses an in-memory LRU
 * cache with background prefetch so {@link #computeCompletionProposals} never
 * blocks the SWT UI thread (0 ms wait).
 */
public class EclipseLlamaProposalComputer implements IJavaCompletionProposalComputer {

	private static final Map<String, String> SUGGESTION_CACHE = Collections
			.synchronizedMap(new LinkedHashMap<>(64, 0.75f, true) {
				private static final long serialVersionUID = 1L;

				@Override
				protected boolean removeEldestEntry(Map.Entry<String, String> eldest) {
					return size() > EclipseLlamaPreferences.getCompletionCacheSize();
				}
			});

	private static final Set<String> IN_FLIGHT_KEYS = ConcurrentHashMap.newKeySet();
	private static final AtomicLong LAST_PREFETCH_MS = new AtomicLong(0);

	@Override
	public List<ICompletionProposal> computeCompletionProposals(ContentAssistInvocationContext context,
			IProgressMonitor monitor) {

		List<ICompletionProposal> proposals = new ArrayList<>();

		if (!(context instanceof JavaContentAssistInvocationContext javaContext)) {
			return proposals;
		}
		if (monitor != null && monitor.isCanceled()) {
			return proposals;
		}

		try {
			IDocument doc = javaContext.getDocument();
			int offset = javaContext.getInvocationOffset();
			if (doc == null || (offset > 0 && doc.getChar(offset - 1) == '.')) {
				return proposals;
			}
			String prefix = extractContext(doc, offset);

			if (prefix.length() < EclipseLlamaPreferences.getCompletionMinPrefixLength()) {
				return proposals;
			}

			String model = EclipseLlamaPreferences.getModel();
			String cacheKey = buildCacheKey(model, prefix);

			String cached = SUGGESTION_CACHE.get(cacheKey);
			if (cached != null && !cached.isEmpty()) {
				proposals.add(new CompletionProposal(cached, offset, 0, cached.length(), null,
						"🦙 " + truncate(cached, 50), null, "AI-generated completion"));
				return proposals;
			}

			triggerBackgroundPrefetch(cacheKey, prefix, model);
		} catch (Exception e) {
			// Never block or throw from content assist
		}

		return proposals;
	}

	private void triggerBackgroundPrefetch(String cacheKey, String prefix, String model) {
		long now = System.currentTimeMillis();
		long last = LAST_PREFETCH_MS.get();
		if (now - last < EclipseLlamaPreferences.getCompletionDebounceMs()
				|| !LAST_PREFETCH_MS.compareAndSet(last, now)) {
			return;
		}
		if (!IN_FLIGHT_KEYS.add(cacheKey)) {
			return;
		}

		String prompt = buildCompletionPrompt(prefix);
		ClientProvider.getClient().generateAsync(prompt, model).whenComplete((raw, err) -> {
			try {
				if (err == null && raw != null && !raw.isEmpty() && !raw.startsWith("Error:")
						&& !raw.equals(prefix)) {
					String cleaned = cleanSuggestion(raw, prefix);
					if (!cleaned.isEmpty() && !cleaned.startsWith("Error:")) {
						SUGGESTION_CACHE.put(cacheKey, cleaned);
					}
				}
			} finally {
				IN_FLIGHT_KEYS.remove(cacheKey);
			}
		});
	}

	static String buildCacheKey(String model, String prefix) {
		return (model == null ? "" : model) + "\n" + (prefix == null ? "" : prefix);
	}

	static void putCachedSuggestion(String model, String prefix, String suggestion) {
		SUGGESTION_CACHE.put(buildCacheKey(model, prefix), suggestion);
	}

	static String getCachedSuggestion(String model, String prefix) {
		return SUGGESTION_CACHE.get(buildCacheKey(model, prefix));
	}

	static void clearCache() {
		SUGGESTION_CACHE.clear();
		IN_FLIGHT_KEYS.clear();
		LAST_PREFETCH_MS.set(0);
	}

	private String extractContext(IDocument doc, int offset) {
		try {
			int line = doc.getLineOfOffset(offset);
			int startLine = Math.max(0, line - 5);
			int startOffset = doc.getLineOffset(startLine);
			return doc.get(startOffset, offset - startOffset);
		} catch (Exception e) {
			return "";
		}
	}

	private String buildCompletionPrompt(String context) {
		return "Complete the following Java code. Only provide the completion, no explanation:\n\n" + context;
	}

	static String cleanSuggestion(String suggestion, String prefix) {
		if (suggestion == null) {
			return "";
		}
		if (prefix != null && suggestion.startsWith(prefix)) {
			suggestion = suggestion.substring(prefix.length());
		}

		String[] lines = suggestion.split("\n");
		if (lines.length > 0) {
			return lines[0].trim();
		}

		return suggestion.trim();
	}

	private String truncate(String text, int maxLength) {
		if (text.length() <= maxLength) {
			return text;
		}
		return text.substring(0, maxLength) + "...";
	}

	@Override
	public List<IContextInformation> computeContextInformation(ContentAssistInvocationContext context,
			IProgressMonitor monitor) {
		return new ArrayList<>();
	}

	@Override
	public String getErrorMessage() {
		return null;
	}

	@Override
	public void sessionStarted() {
		// No-op
	}

	@Override
	public void sessionEnded() {
		// No-op
	}
}
