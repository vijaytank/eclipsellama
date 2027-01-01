package com.eclipsellama.plugin.git;

import static org.junit.Assert.assertTrue;

import org.junit.Test;

/**
 * Unit tests for {@link CommitMessageGenerator}.
 */
public class CommitMessageGeneratorTest {

	@Test
	public void testSummarizeDiffIncludesAllChangedFilesWhenTruncated() {
		String file1 = "diff --git a/src/A.java b/src/A.java\n--- a/src/A.java\n+++ b/src/A.java\n+" + "x".repeat(400) + "\n";
		String file2 = "diff --git a/src/B.java b/src/B.java\n--- a/src/B.java\n+++ b/src/B.java\n+" + "y".repeat(400) + "\n";
		String file3 = "diff --git a/src/C.java b/src/C.java\n--- a/src/C.java\n+++ b/src/C.java\n+" + "z".repeat(400) + "\n";

		String summary = CommitMessageGenerator.summarizeDiff(file1 + file2 + file3, 900);

		assertTrue(summary.contains("Changed files (3): src/A.java, src/B.java, src/C.java"));
		assertTrue(summary.contains("src/A.java"));
		assertTrue(summary.contains("src/B.java"));
		assertTrue(summary.contains("src/C.java"));
	}
}
