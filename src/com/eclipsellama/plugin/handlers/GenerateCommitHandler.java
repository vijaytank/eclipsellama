package com.eclipsellama.plugin.handlers;

import java.io.BufferedReader;
import java.io.InputStreamReader;

import org.eclipse.core.commands.AbstractHandler;
import org.eclipse.core.commands.ExecutionEvent;
import org.eclipse.core.commands.ExecutionException;
import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.IResource;
import org.eclipse.core.runtime.IAdaptable;
import org.eclipse.core.runtime.IPath;
import org.eclipse.jface.dialogs.MessageDialog;
import org.eclipse.jface.viewers.ISelection;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.swt.dnd.Clipboard;
import org.eclipse.swt.dnd.TextTransfer;
import org.eclipse.swt.dnd.Transfer;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.ui.IEditorInput;
import org.eclipse.ui.handlers.HandlerUtil;

import com.eclipsellama.plugin.git.CommitMessageGenerator;

/**
 * Handler for generating AI-powered commit messages from git diff.
 */
public class GenerateCommitHandler extends AbstractHandler {

	// Debug dialog - set to true for development only
	private static final boolean SHOW_DEBUG_DIALOG = false;

	@Override
	public Object execute(ExecutionEvent event) throws ExecutionException {
		Shell shell = HandlerUtil.getActiveShell(event);
		IProject project = getSelectedProject(event);

		if (project == null) {
			MessageDialog.openWarning(shell, "EclipseLlama",
					"Please select a project in Package Explorer or open a project file in the editor.");
			return null;
		}

		IPath location = project.getLocation();
		if (location == null) {
			MessageDialog.openWarning(shell, "EclipseLlama",
					"Cannot determine local filesystem path for project: " + project.getName());
			return null;
		}
		String projectPath = location.toOSString();

		// Run in background thread
		new Thread(() -> {
			try {
				// Get git diff
				GitDiffResult diffResult = getGitDiff(projectPath);

				if (diffResult.error != null) {
					Display.getDefault().asyncExec(() -> {
						MessageDialog.openError(shell, "EclipseLlama Error", diffResult.error);
					});
					return;
				}

				String diff = diffResult.diff;
				if (diff == null || diff.trim().isEmpty()) {
					Display.getDefault().asyncExec(() -> {
						MessageDialog.openInformation(shell, "EclipseLlama",
								"No uncommitted changes found.\n\n" + "Project: " + projectPath);
					});
					return;
				}

				int diffLines = diff.split("\n").length;

				// Generate commit message
				String commitMessage = CommitMessageGenerator.generate(diff);

				Display.getDefault().asyncExec(() -> {
					// TODO: Remove debug dialog before publishing!
					if (SHOW_DEBUG_DIALOG) {
						String debugInfo = CommitMessageGenerator.getDebugInfo();
						if (debugInfo != null) {
							MessageDialog.openInformation(shell, "🔧 DEBUG INFO",
									"Diff lines: " + diffLines + "\n\n" + debugInfo);
						}
					}

					if (commitMessage == null || commitMessage.isEmpty() || commitMessage.startsWith("Error:")) {
						String detail = (commitMessage != null && commitMessage.startsWith("Error:"))
								? commitMessage
								: "Please check your LLM endpoint settings and API key.";
						MessageDialog.openError(shell, "EclipseLlama Error",
								"Failed to generate commit message.\n\n" + detail);
						return;
					}

					// Show result with copy option
					boolean copy = MessageDialog.openQuestion(shell, "🦙 Generated Commit Message",
							commitMessage + "\n\n─────────────────────────────\n" + "Copy to clipboard?");

					if (copy) {
						copyToClipboard(commitMessage);
						MessageDialog.openInformation(shell, "EclipseLlama", "✅ Copied to clipboard!");
					}
				});

			} catch (Exception e) {
				e.printStackTrace();
				Display.getDefault().asyncExec(() -> {
					MessageDialog.openError(shell, "EclipseLlama Error", "Failed: " + e.getMessage());
				});
			}
		}, "EclipseLlama-CommitGen").start();

		return null;
	}

	/**
	 * Get the selected project from Package Explorer, or fall back to the active
	 * editor's file.
	 */
	private IProject getSelectedProject(ExecutionEvent event) {
		ISelection selection = HandlerUtil.getCurrentSelection(event);

		if (selection instanceof IStructuredSelection structuredSelection) {
			Object element = structuredSelection.getFirstElement();

			if (element instanceof IProject project) {
				return project;
			}

			if (element instanceof IResource resource) {
				return resource.getProject();
			}

			if (element instanceof IAdaptable adaptable) {
				IResource resource = adaptable.getAdapter(IResource.class);
				if (resource != null) {
					return resource.getProject();
				}
			}
		}

		IEditorInput editorInput = HandlerUtil.getActiveEditorInput(event);
		if (editorInput != null) {
			IResource resource = editorInput.getAdapter(IResource.class);
			if (resource != null) {
				return resource.getProject();
			}
		}

		return null;
	}

	private static final class GitDiffResult {
		final String diff;
		final String error;

		GitDiffResult(String diff, String error) {
			this.diff = diff;
			this.error = error;
		}
	}

	/**
	 * Get git diff for the project directory.
	 */
	private GitDiffResult getGitDiff(String projectPath) {
		try {
			GitDiffResult staged = runGitDiff(projectPath, true);
			if (staged.error != null || (staged.diff != null && !staged.diff.trim().isEmpty())) {
				return staged;
			}
			return runGitDiff(projectPath, false);
		} catch (Exception e) {
			return new GitDiffResult(null, "Failed to run git diff: " + e.getMessage());
		}
	}

	private GitDiffResult runGitDiff(String projectPath, boolean cached) throws Exception {
		ProcessBuilder pb = cached ? new ProcessBuilder("git", "diff", "--cached") : new ProcessBuilder("git", "diff");
		pb.directory(new java.io.File(projectPath));
		pb.redirectErrorStream(false);

		Process process = pb.start();
		String stdout = readStream(process.getInputStream());
		String stderr = readStream(process.getErrorStream());
		int exitCode = process.waitFor();

		if (exitCode != 0) {
			String msg = stderr.isBlank() ? ("git diff exited with code " + exitCode) : stderr.trim();
			return new GitDiffResult(null, msg);
		}
		return new GitDiffResult(stdout, null);
	}

	private String readStream(java.io.InputStream stream) throws Exception {
		StringBuilder output = new StringBuilder();
		try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream))) {
			String line;
			while ((line = reader.readLine()) != null) {
				output.append(line).append("\n");
			}
		}
		return output.toString();
	}

	/**
	 * Copy text to system clipboard.
	 */
	private void copyToClipboard(String text) {
		Clipboard clipboard = new Clipboard(Display.getDefault());
		try {
			TextTransfer textTransfer = TextTransfer.getInstance();
			clipboard.setContents(new Object[] { text }, new Transfer[] { textTransfer });
		} finally {
			clipboard.dispose();
		}
	}
}
