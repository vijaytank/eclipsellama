package com.eclipsellama.plugin.handlers;

import org.eclipse.core.commands.ExecutionEvent;
import org.eclipse.core.commands.ExecutionException;

/**
 * Handler for the "Convert Code" action. Sends selected code to the chat with a
 * language-conversion instruction.
 */
public class ConvertCodeHandler extends ExplainCodeHandler {

	@Override
	public Object execute(ExecutionEvent event) throws ExecutionException {
		return executeAction(event, "convert");
	}
}
