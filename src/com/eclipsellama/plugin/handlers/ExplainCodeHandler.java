package com.eclipsellama.plugin.handlers;

import org.eclipse.core.commands.AbstractHandler;
import org.eclipse.core.commands.ExecutionEvent;
import org.eclipse.core.commands.ExecutionException;
import org.eclipse.jface.dialogs.MessageDialog;
import org.eclipse.jface.text.ITextSelection;
import org.eclipse.jface.viewers.ISelection;
import org.eclipse.jface.viewers.ISelectionProvider;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.ui.IEditorPart;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.IWorkbenchWindow;
import org.eclipse.ui.PartInitException;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.handlers.HandlerUtil;
import org.eclipse.ui.texteditor.ITextEditor;

import com.eclipsellama.plugin.ui.chat.ChatView;

/**
 * Handler for "Explain Code" action, and shared base for editor code-action
 * handlers.
 */
public class ExplainCodeHandler extends AbstractHandler {

	@Override
	public Object execute(ExecutionEvent event) throws ExecutionException {
		return executeAction(event, "explain");
	}

	protected Object executeAction(ExecutionEvent event, String action) throws ExecutionException {
		String selectedText = getSelectedText(event);
		if (selectedText == null || selectedText.isBlank()) {
			Shell shell = HandlerUtil.getActiveShell(event);
			if (shell != null) {
				MessageDialog.openWarning(shell, "EclipseLlama", "Please select some code in the editor first.");
			}
			return null;
		}

		try {
			IWorkbenchWindow window = HandlerUtil.getActiveWorkbenchWindow(event);
			if (window == null) {
				window = PlatformUI.getWorkbench().getActiveWorkbenchWindow();
			}
			if (window == null) {
				return null;
			}
			IWorkbenchPage page = window.getActivePage();
			if (page == null) {
				return null;
			}

			ChatView chatView = (ChatView) page.showView(ChatView.ID);
			chatView.setContext(selectedText, action);
		} catch (PartInitException e) {
			throw new ExecutionException("Failed to open chat view", e);
		}

		return null;
	}

	protected String getSelectedText(ExecutionEvent event) {
		IEditorPart editor = HandlerUtil.getActiveEditor(event);
		ITextEditor textEditor = null;
		if (editor instanceof ITextEditor te) {
			textEditor = te;
		} else if (editor != null) {
			textEditor = editor.getAdapter(ITextEditor.class);
		}
		if (textEditor != null) {
			ISelectionProvider provider = textEditor.getSelectionProvider();
			if (provider != null) {
				ISelection selection = provider.getSelection();
				if (selection instanceof ITextSelection textSelection) {
					return textSelection.getText();
				}
			}
		}
		return null;
	}
}
