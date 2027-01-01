package com.eclipsellama.plugin.handlers;

import org.eclipse.core.commands.ExecutionEvent;
import org.eclipse.core.commands.ExecutionException;

/**
 * Handler for the "Review Code" action. Sends selected code to the chat with a
 * code review instruction.
 */
public class ReviewCodeHandler extends ExplainCodeHandler {

	@Override
	public Object execute(ExecutionEvent event) throws ExecutionException {
		return executeAction(event, "review");
	}
}
