package com.eclipsellama.plugin.completion;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Before;
import org.junit.Test;

/**
 * Unit tests for {@link EclipseLlamaProposalComputer} cache and sanitization.
 */
public class EclipseLlamaProposalComputerTest {

	@Before
	public void setUp() {
		EclipseLlamaProposalComputer.clearCache();
	}

	@Test
	public void testCacheStoresAndRetrievesByModelAndPrefix() {
		EclipseLlamaProposalComputer.putCachedSuggestion("model-a", "System.out.pri", "ntln(\"hi\");");
		assertEquals("ntln(\"hi\");", EclipseLlamaProposalComputer.getCachedSuggestion("model-a", "System.out.pri"));
		assertNull(EclipseLlamaProposalComputer.getCachedSuggestion("model-b", "System.out.pri"));
	}

	@Test
	public void testCleanSuggestionStripsPrefixAndTakesFirstLine() {
		String cleaned = EclipseLlamaProposalComputer.cleanSuggestion("int x = 42;\nint y = 0;", "int x = ");
		assertEquals("42;", cleaned);
	}
}
