package com.eclipsellama.plugin.handlers;

import org.eclipse.core.commands.ExecutionEvent;
import org.eclipse.core.commands.ExecutionException;

/**
 * Handler for "Generate Tests" action.
 */
public class GenerateTestsHandler extends ExplainCodeHandler {

	@Override
	public Object execute(ExecutionEvent event) throws ExecutionException {
		return executeAction(event, "test");
	}
}
