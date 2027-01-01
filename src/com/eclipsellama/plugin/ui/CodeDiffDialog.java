package com.eclipsellama.plugin.ui;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import org.eclipse.compare.CompareConfiguration;
import org.eclipse.compare.CompareEditorInput;
import org.eclipse.compare.IEncodedStreamContentAccessor;
import org.eclipse.compare.IStreamContentAccessor;
import org.eclipse.compare.ITypedElement;
import org.eclipse.compare.structuremergeviewer.DiffNode;
import org.eclipse.compare.structuremergeviewer.Differencer;
import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.core.runtime.NullProgressMonitor;
import org.eclipse.jface.dialogs.Dialog;
import org.eclipse.jface.dialogs.IDialogConstants;
import org.eclipse.swt.SWT;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.graphics.Point;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Shell;

/**
 * Shows a code change as an inline diff using Eclipse's compare framework. Left
 * pane is the original code, right pane is the LLM's suggested fix.
 */
public final class CodeDiffDialog {

	private CodeDiffDialog() {
	}

	/**
	 * Opens a compare dialog for the original vs. fixed code.
	 */
	public static void show(String title, String original, String fixed) {
		show(title, original, fixed, null);
	}

	/**
	 * Opens a compare dialog for the original vs. fixed code with an optional
	 * callback invoked when the user clicks "Apply Fix to Editor". Safe to call
	 * from any thread (automatically dispatches to the SWT UI thread).
	 *
	 * @param title    the dialog title.
	 * @param original the original code.
	 * @param fixed    the suggested replacement code.
	 * @param onApply  optional callback receiving {@code fixed} when applied.
	 */
	public static void show(String title, String original, String fixed, Consumer<String> onApply) {
		Display display = Display.getDefault();
		if (display == null || display.isDisposed()) {
			return;
		}

		String safeOriginal = original == null ? "" : original;
		String safeFixed = fixed == null ? "" : fixed;

		Runnable openTask = () -> {
			CompareConfiguration config = new CompareConfiguration();
			config.setLeftLabel("Original");
			config.setRightLabel("Suggested Fix");

			DiffNode diffNode = new DiffNode(null, Differencer.CHANGE, null,
					new StringElement("Original", safeOriginal), new StringElement("Suggested Fix", safeFixed));

			CompareEditorInput input = new CompareEditorInput(config) {
				@Override
				protected Object prepareInput(IProgressMonitor monitor) {
					return diffNode;
				}
			};
			if (title != null && !title.isEmpty()) {
				input.setTitle(title);
			}
			try {
				input.run(new NullProgressMonitor());
			} catch (Exception ignored) {
			}

			Shell parentShell = display.getActiveShell();
			Dialog dialog = new Dialog(parentShell) {
				@Override
				protected void configureShell(Shell newShell) {
					super.configureShell(newShell);
					newShell.setText(title != null && !title.isEmpty() ? title : "Code Fix Suggestion");
				}

				@Override
				protected boolean isResizable() {
					return true;
				}

				@Override
				protected Point getInitialSize() {
					return new Point(920, 620);
				}

				@Override
				protected Control createDialogArea(Composite parent) {
					Composite area = (Composite) super.createDialogArea(parent);
					Control compareContents = input.createContents(area);
					compareContents.setLayoutData(new GridData(SWT.FILL, SWT.FILL, true, true));
					return area;
				}

				@Override
				protected void createButtonsForButtonBar(Composite parent) {
					if (onApply != null) {
						createButton(parent, IDialogConstants.OK_ID, "Apply Fix to Editor", true);
						createButton(parent, IDialogConstants.CANCEL_ID, IDialogConstants.CANCEL_LABEL, false);
					} else {
						createButton(parent, IDialogConstants.OK_ID, IDialogConstants.CLOSE_LABEL, true);
					}
				}

				@Override
				protected void okPressed() {
					if (onApply != null) {
						onApply.accept(safeFixed);
					}
					super.okPressed();
				}
			};
			dialog.open();
		};

		if (Display.getCurrent() != null) {
			openTask.run();
		} else {
			display.asyncExec(openTask);
		}
	}

	/**
	 * Computes a lightweight line diff between the two texts for unit-testing.
	 *
	 * @return a list of lines prefixed with ' ' (unchanged), '-' (removed) or '+'
	 *         (added).
	 */
	public static List<String> computeSimpleDiff(String original, String fixed) {
		List<String> result = new ArrayList<>();
		String[] oldLines = original == null ? new String[0] : original.split("\\R", -1);
		String[] newLines = fixed == null ? new String[0] : fixed.split("\\R", -1);
		int max = Math.max(oldLines.length, newLines.length);
		for (int i = 0; i < max; i++) {
			String o = i < oldLines.length ? oldLines[i] : "";
			String n = i < newLines.length ? newLines[i] : "";
			if (o.equals(n)) {
				result.add(" " + o);
			} else {
				if (!o.isEmpty()) {
					result.add("-" + o);
				}
				if (!n.isEmpty()) {
					result.add("+" + n);
				}
			}
		}
		return result;
	}

	/** ITypedElement + IStreamContentAccessor for a raw text chunk. */
	private static final class StringElement
			implements ITypedElement, IStreamContentAccessor, IEncodedStreamContentAccessor {
		private final String name;
		private final String content;

		StringElement(String name, String content) {
			this.name = name;
			this.content = content == null ? "" : content;
		}

		@Override
		public String getName() {
			return name;
		}

		@Override
		public Image getImage() {
			return null;
		}

		@Override
		public String getType() {
			return "java";
		}

		@Override
		public InputStream getContents() {
			return new ByteArrayInputStream(content.getBytes(StandardCharsets.UTF_8));
		}

		@Override
		public String getCharset() {
			return StandardCharsets.UTF_8.name();
		}
	}
}
