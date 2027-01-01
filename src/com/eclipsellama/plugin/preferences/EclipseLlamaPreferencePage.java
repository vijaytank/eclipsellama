package com.eclipsellama.plugin.preferences;

import java.util.LinkedHashMap;
import java.util.Map;

import org.eclipse.jface.preference.PreferencePage;
import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.ScrolledComposite;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Combo;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Group;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Text;
import org.eclipse.ui.IWorkbench;
import org.eclipse.ui.IWorkbenchPreferencePage;

import com.eclipsellama.plugin.context.ModelRouter;
import com.eclipsellama.plugin.core.ClientProvider;

/**
 * Preferences page for EclipseLlama settings with modern layout, live latency
 * test feedback, and organized configuration sections.
 */
public class EclipseLlamaPreferencePage extends PreferencePage implements IWorkbenchPreferencePage {

	public EclipseLlamaPreferencePage() {
	}

	private Text endpointText;
	private Text apiKeyText;
	private Combo modelCombo;
	private Text commitPromptText;
	private Text timeoutText;
	private Text retryText;
	private Label statusLabel;
	private Combo searchProviderCombo;
	private Combo searchModeCombo;
	private Text searchMaxResultsText;
	private Text searchApiKeyText;
	private Text searchSearxngEndpointText;
	private Button searchFallbackButton;
	private Button tlsEnforceButton;
	private Text tlsTruststorePathText;

	// Advanced settings (collapsed by default)
	private Composite advancedPanel;
	private Text maxTokensText;
	private Text temperatureText;
	private Text connectTimeoutMsText;
	private Text retryBackoffMsText;
	private Text maxContextMessagesText;
	private Text maxContextCharsText;
	private Text maxEditorContextCharsText;
	private Text maxDiffCharsText;
	private Text historyMaxMessagesText;
	private Text completionMinPrefixText;
	private Text completionCacheSizeText;
	private Text completionDebounceMsText;
	private final Map<ModelRouter.Task, Combo> taskModelCombos = new LinkedHashMap<>();
	private static final String DEFAULT_TASK_MODEL_LABEL = "(Use Default Model)";

	@Override
	public void init(IWorkbench workbench) {
		setDescription("Configure EclipseLlama AI Coding Assistant settings, providers, and search.");
	}

	@Override
	protected Control createContents(Composite parent) {
		ScrolledComposite sc = new ScrolledComposite(parent, SWT.V_SCROLL | SWT.H_SCROLL);
		sc.setExpandHorizontal(true);
		sc.setExpandVertical(true);
		sc.setLayoutData(new GridData(SWT.FILL, SWT.FILL, true, true));

		Composite container = new Composite(sc, SWT.NONE);
		GridLayout layout = new GridLayout(1, false);
		layout.verticalSpacing = 12;
		container.setLayout(layout);

		createConnectionGroup(container);
		createRetryGroup(container);
		createTlsGroup(container);
		createModelGroup(container);
		createSearchGroup(container);
		createPromptsGroup(container);
		createAdvancedSection(sc, container);

		sc.setContent(container);
		sc.setMinSize(container.computeSize(SWT.DEFAULT, SWT.DEFAULT));

		loadPreferences();
		return sc;
	}

	private void createConnectionGroup(Composite parent) {
		Group group = new Group(parent, SWT.NONE);
		group.setText("LLM Connection & Credentials");
		group.setLayout(new GridLayout(3, false));
		group.setLayoutData(new GridData(SWT.FILL, SWT.TOP, true, false));

		Label endpointLabel = new Label(group, SWT.NONE);
		endpointLabel.setText("Endpoint URL:");

		endpointText = new Text(group, SWT.BORDER);
		endpointText.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false, 2, 1));
		endpointText.setMessage("e.g. http://localhost:11434 or https://api.openai.com/v1");

		Label apiKeyLabel = new Label(group, SWT.NONE);
		apiKeyLabel.setText("API Key (OpenAI):");

		apiKeyText = new Text(group, SWT.BORDER | SWT.PASSWORD);
		apiKeyText.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false, 2, 1));
		apiKeyText.setMessage("Optional for local Ollama; required for OpenAI");

		Button testBtn = new Button(group, SWT.PUSH);
		testBtn.setText("⚡ Test Connection");
		testBtn.addListener(SWT.Selection, e -> testConnection());

		statusLabel = new Label(group, SWT.NONE);
		statusLabel.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false, 2, 1));
		statusLabel.setText("Click 'Test Connection' to verify reachability.");
	}

	private void createRetryGroup(Composite parent) {
		Group group = new Group(parent, SWT.NONE);
		group.setText("Timeout & Retry Settings");
		group.setLayout(new GridLayout(2, false));
		group.setLayoutData(new GridData(SWT.FILL, SWT.TOP, true, false));

		new Label(group, SWT.NONE).setText("Timeout (seconds, 10-300):");
		timeoutText = new Text(group, SWT.BORDER);
		timeoutText.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));

		new Label(group, SWT.NONE).setText("Retry attempts (1-5):");
		retryText = new Text(group, SWT.BORDER);
		retryText.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
	}

	private void createTlsGroup(Composite parent) {
		Group group = new Group(parent, SWT.NONE);
		group.setText("HTTPS / TLS (Enterprise)");
		group.setLayout(new GridLayout(2, false));
		group.setLayoutData(new GridData(SWT.FILL, SWT.TOP, true, false));

		new Label(group, SWT.NONE).setText("Enforce TLS:");
		tlsEnforceButton = new Button(group, SWT.CHECK);
		tlsEnforceButton.setText("Reject non-HTTPS remote endpoints (localhost/LAN still allowed)");
		tlsEnforceButton.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));

		new Label(group, SWT.NONE).setText("Custom truststore path:");
		tlsTruststorePathText = new Text(group, SWT.BORDER);
		tlsTruststorePathText.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
		tlsTruststorePathText.setMessage("Path to JKS/PKCS12 truststore (optional)");
	}

	private void createModelGroup(Composite parent) {
		Group group = new Group(parent, SWT.NONE);
		group.setText("Model Selection");
		group.setLayout(new GridLayout(3, false));
		group.setLayoutData(new GridData(SWT.FILL, SWT.TOP, true, false));

		Label modelLabel = new Label(group, SWT.NONE);
		modelLabel.setText("Default Model:");

		modelCombo = new Combo(group, SWT.DROP_DOWN);
		modelCombo.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));

		Button refreshBtn = new Button(group, SWT.PUSH);
		refreshBtn.setText("🔄 Refresh");
		refreshBtn.addListener(SWT.Selection, e -> refreshModels());

		Label infoLabel = new Label(group, SWT.NONE);
		infoLabel.setText("Recommended models: codellama, deepseek-coder, qwen2.5-coder, llama3.2");
		infoLabel.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false, 3, 1));
	}

	private void createSearchGroup(Composite parent) {
		Group group = new Group(parent, SWT.NONE);
		group.setText("Web Search & RAG Context");
		group.setLayout(new GridLayout(2, false));
		group.setLayoutData(new GridData(SWT.FILL, SWT.TOP, true, false));

		new Label(group, SWT.NONE).setText("Provider:");
		searchProviderCombo = new Combo(group, SWT.DROP_DOWN | SWT.READ_ONLY);
		searchProviderCombo.setItems(new String[] { "builtin", "searxng", "brave", "disabled" });
		searchProviderCombo.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));

		new Label(group, SWT.NONE).setText("Search Mode:");
		searchModeCombo = new Combo(group, SWT.DROP_DOWN | SWT.READ_ONLY);
		searchModeCombo.setItems(new String[] { "off", "smart", "ask", "always" });
		searchModeCombo.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));

		new Label(group, SWT.NONE).setText("Max results (1-10):");
		searchMaxResultsText = new Text(group, SWT.BORDER);
		searchMaxResultsText.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));

		new Label(group, SWT.NONE).setText("SearXNG instance URL:");
		searchSearxngEndpointText = new Text(group, SWT.BORDER);
		searchSearxngEndpointText.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
		searchSearxngEndpointText.setMessage("e.g. http://localhost:8080/search");

		new Label(group, SWT.NONE).setText("Brave Search API Key:");
		searchApiKeyText = new Text(group, SWT.BORDER | SWT.PASSWORD);
		searchApiKeyText.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));

		new Label(group, SWT.NONE).setText("Fallback:");
		searchFallbackButton = new Button(group, SWT.CHECK);
		searchFallbackButton.setText("Use built-in search if selected provider is unavailable");
		searchFallbackButton.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
	}

	private void createPromptsGroup(Composite parent) {
		Group group = new Group(parent, SWT.NONE);
		group.setText("Commit Message Prompt Template");
		group.setLayout(new GridLayout(1, false));
		group.setLayoutData(new GridData(SWT.FILL, SWT.FILL, true, true));

		Label promptLabel = new Label(group, SWT.NONE);
		promptLabel.setText("Template for generating Git commit messages:");

		commitPromptText = new Text(group, SWT.BORDER | SWT.MULTI | SWT.WRAP | SWT.V_SCROLL);
		GridData promptData = new GridData(SWT.FILL, SWT.FILL, true, true);
		promptData.heightHint = 80;
		commitPromptText.setLayoutData(promptData);
	}

	private void createAdvancedSection(ScrolledComposite sc, Composite parent) {
		Button toggle = new Button(parent, SWT.CHECK);
		toggle.setText("⚙️ Advanced Settings (Generation, Context, Completion & Per-Task Models)");
		toggle.setSelection(false);

		advancedPanel = new Composite(parent, SWT.NONE);
		advancedPanel.setLayout(new GridLayout(1, false));
		GridData panelData = new GridData(SWT.FILL, SWT.TOP, true, false);
		panelData.exclude = true;
		advancedPanel.setLayoutData(panelData);
		advancedPanel.setVisible(false);

		Group genGroup = new Group(advancedPanel, SWT.NONE);
		genGroup.setText("Generation & Network Tuning");
		genGroup.setLayout(new GridLayout(2, false));
		genGroup.setLayoutData(new GridData(SWT.FILL, SWT.TOP, true, false));

		maxTokensText = addLabeledText(genGroup, "Max Tokens (0 = model default):",
				"0 lets the model/server use its native limit");
		temperatureText = addLabeledText(genGroup, "Temperature (0.0 - 2.0):", "e.g. 0.7");
		connectTimeoutMsText = addLabeledText(genGroup, "Connect Timeout (ms):", "1000 - 60000");
		retryBackoffMsText = addLabeledText(genGroup, "Retry Initial Backoff (ms):", "100 - 5000");

		Group ctxGroup = new Group(advancedPanel, SWT.NONE);
		ctxGroup.setText("Context, Diff & History Limits");
		ctxGroup.setLayout(new GridLayout(2, false));
		ctxGroup.setLayoutData(new GridData(SWT.FILL, SWT.TOP, true, false));

		maxContextMessagesText = addLabeledText(ctxGroup, "Max Chat Context Messages:", "1 - 100");
		maxContextCharsText = addLabeledText(ctxGroup, "Max Chat Context Chars:", "1000 - 200000");
		maxEditorContextCharsText = addLabeledText(ctxGroup, "Max Editor Context Chars:", "500 - 100000");
		maxDiffCharsText = addLabeledText(ctxGroup, "Max Git Diff Chars:", "1000 - 200000");
		historyMaxMessagesText = addLabeledText(ctxGroup, "Max Saved History Messages:", "10 - 2000");

		Group compGroup = new Group(advancedPanel, SWT.NONE);
		compGroup.setText("Autocomplete Tuning (Non-Blocking)");
		compGroup.setLayout(new GridLayout(2, false));
		compGroup.setLayoutData(new GridData(SWT.FILL, SWT.TOP, true, false));

		completionMinPrefixText = addLabeledText(compGroup, "Min Prefix Length:", "1 - 20");
		completionCacheSizeText = addLabeledText(compGroup, "Cache Size (entries):", "8 - 512");
		completionDebounceMsText = addLabeledText(compGroup, "Prefetch Debounce (ms):", "100 - 10000");

		Group routerGroup = new Group(advancedPanel, SWT.NONE);
		routerGroup.setText("Per-Task Model Overrides (Optional — blank uses default model)");
		routerGroup.setLayout(new GridLayout(2, false));
		routerGroup.setLayoutData(new GridData(SWT.FILL, SWT.TOP, true, false));

		for (ModelRouter.Task task : ModelRouter.Task.values()) {
			String label = task.name().charAt(0) + task.name().substring(1).toLowerCase() + " Model:";
			new Label(routerGroup, SWT.NONE).setText(label);
			Combo combo = new Combo(routerGroup, SWT.DROP_DOWN);
			combo.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
			taskModelCombos.put(task, combo);
		}

		toggle.addListener(SWT.Selection, e -> {
			boolean show = toggle.getSelection();
			advancedPanel.setVisible(show);
			((GridData) advancedPanel.getLayoutData()).exclude = !show;
			parent.layout(true, true);
			sc.setMinSize(parent.computeSize(SWT.DEFAULT, SWT.DEFAULT));
		});
	}

	private Text addLabeledText(Composite parent, String label, String placeholder) {
		new Label(parent, SWT.NONE).setText(label);
		Text t = new Text(parent, SWT.BORDER);
		t.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
		if (placeholder != null) {
			t.setMessage(placeholder);
		}
		return t;
	}

	private void loadPreferences() {
		endpointText.setText(EclipseLlamaPreferences.getEndpoint());
		apiKeyText.setText(EclipseLlamaPreferences.getApiKey());
		timeoutText.setText(String.valueOf(EclipseLlamaPreferences.getTimeoutSeconds()));
		retryText.setText(String.valueOf(EclipseLlamaPreferences.getRetryAttempts()));
		searchProviderCombo
				.select(indexOf(searchProviderCombo.getItems(), EclipseLlamaPreferences.getSearchProvider()));
		searchModeCombo.select(indexOf(searchModeCombo.getItems(), EclipseLlamaPreferences.getSearchMode()));
		searchMaxResultsText.setText(String.valueOf(EclipseLlamaPreferences.getSearchMaxResults()));
		searchApiKeyText.setText(EclipseLlamaPreferences.getSearchApiKey());
		searchSearxngEndpointText.setText(EclipseLlamaPreferences.getSearchSearxngEndpoint());
		searchFallbackButton.setSelection(EclipseLlamaPreferences.getSearchFallbackToBuiltin());
		tlsEnforceButton.setSelection(EclipseLlamaPreferences.getTlsEnforce());
		tlsTruststorePathText.setText(EclipseLlamaPreferences.getTlsTruststorePath());
		commitPromptText.setText(EclipseLlamaPreferences.getCommitPrompt());

		maxTokensText.setText(String.valueOf(EclipseLlamaPreferences.getMaxTokens()));
		temperatureText.setText(String.valueOf(EclipseLlamaPreferences.getTemperature()));
		connectTimeoutMsText.setText(String.valueOf(EclipseLlamaPreferences.getConnectTimeoutMs()));
		retryBackoffMsText.setText(String.valueOf(EclipseLlamaPreferences.getRetryBackoffMs()));
		maxContextMessagesText.setText(String.valueOf(EclipseLlamaPreferences.getMaxContextMessages()));
		maxContextCharsText.setText(String.valueOf(EclipseLlamaPreferences.getMaxContextChars()));
		maxEditorContextCharsText.setText(String.valueOf(EclipseLlamaPreferences.getMaxEditorContextChars()));
		maxDiffCharsText.setText(String.valueOf(EclipseLlamaPreferences.getMaxDiffChars()));
		historyMaxMessagesText.setText(String.valueOf(EclipseLlamaPreferences.getHistoryMaxMessages()));
		completionMinPrefixText.setText(String.valueOf(EclipseLlamaPreferences.getCompletionMinPrefixLength()));
		completionCacheSizeText.setText(String.valueOf(EclipseLlamaPreferences.getCompletionCacheSize()));
		completionDebounceMsText.setText(String.valueOf(EclipseLlamaPreferences.getCompletionDebounceMs()));
		// Load recommended models first, then refresh live models from endpoint
		String[] recommended = EclipseLlamaPreferences.getRecommendedCodeModels();
		for (String model : recommended) {
			modelCombo.add(model);
		}

		String currentModel = EclipseLlamaPreferences.getModel();
		int index = modelCombo.indexOf(currentModel);
		if (index >= 0) {
			modelCombo.select(index);
		} else {
			modelCombo.setText(currentModel);
		}

		populateTaskModelCombos(recommended);
		for (Map.Entry<ModelRouter.Task, Combo> entry : taskModelCombos.entrySet()) {
			String saved = EclipseLlamaPreferences.getRawProperty(entry.getKey().preferenceKey());
			if (saved == null || saved.isBlank()) {
				entry.getValue().select(0);
			} else {
				int idx = entry.getValue().indexOf(saved);
				if (idx >= 0) {
					entry.getValue().select(idx);
				} else {
					entry.getValue().setText(saved);
				}
			}
		}
		refreshModelsAsync();
	}

	private void populateTaskModelCombos(String[] models) {
		for (Combo combo : taskModelCombos.values()) {
			if (combo == null || combo.isDisposed()) {
				continue;
			}
			String current = combo.getText();
			combo.removeAll();
			combo.add(DEFAULT_TASK_MODEL_LABEL);
			if (models != null) {
				for (String m : models) {
					combo.add(m);
				}
			}
			if (current == null || current.isBlank() || DEFAULT_TASK_MODEL_LABEL.equals(current)) {
				combo.select(0);
			} else {
				int idx = combo.indexOf(current);
				if (idx >= 0) {
					combo.select(idx);
				} else {
					combo.setText(current);
				}
			}
		}
	}

	private void testConnection() {
		savePreferences();
		statusLabel.setText("🟡 Testing connection to " + endpointText.getText() + "...");

		long start = System.currentTimeMillis();
		new Thread(() -> {
			boolean ok = ClientProvider.getClient().isServerReachable();
			long duration = System.currentTimeMillis() - start;
			Display.getDefault().asyncExec(() -> {
				if (!statusLabel.isDisposed()) {
					if (ok) {
						statusLabel.setText("🟢 Connected successfully (" + duration + " ms latency)");
						refreshModels();
					} else {
						statusLabel.setText("🔴 Connection failed. Verify endpoint URL and network reachability.");
					}
				}
			});
		}).start();
	}

	private void refreshModels() {
		savePreferences();
		refreshModelsAsync();
	}

	private void refreshModelsAsync() {
		new Thread(() -> {
			String[] models = ClientProvider.getClient().getAvailableModels();
			Display.getDefault().asyncExec(() -> {
				if (models != null && models.length > 0 && modelCombo != null && !modelCombo.isDisposed()) {
					String current = modelCombo.getText();
					modelCombo.removeAll();
					for (String model : models) {
						modelCombo.add(model);
					}
					int idx = modelCombo.indexOf(current);
					if (idx >= 0) {
						modelCombo.select(idx);
					} else if (modelCombo.getItemCount() > 0) {
						modelCombo.select(0);
					}
					populateTaskModelCombos(models);
				}
			});
		}).start();
	}

	@Override
	public boolean performOk() {
		savePreferences();
		return super.performOk();
	}

	@Override
	protected void performApply() {
		savePreferences();
		super.performApply();
	}

	private void savePreferences() {
		EclipseLlamaPreferences.setEndpoint(endpointText.getText());
		EclipseLlamaPreferences.setApiKey(apiKeyText.getText());
		EclipseLlamaPreferences.setModel(modelCombo.getText());
		EclipseLlamaPreferences.setCommitPrompt(commitPromptText.getText());
		EclipseLlamaPreferences.setTimeoutSeconds(parseInt(timeoutText.getText(), 60));
		EclipseLlamaPreferences.setRetryAttempts(parseInt(retryText.getText(), 3));
		EclipseLlamaPreferences.setSearchProvider(selectedItem(searchProviderCombo));
		EclipseLlamaPreferences.setSearchMode(selectedItem(searchModeCombo));
		EclipseLlamaPreferences.setSearchMaxResults(parseInt(searchMaxResultsText.getText(), 5));
		EclipseLlamaPreferences.setSearchApiKey(searchApiKeyText.getText());
		EclipseLlamaPreferences.setSearchSearxngEndpoint(searchSearxngEndpointText.getText());
		EclipseLlamaPreferences.setSearchFallbackToBuiltin(searchFallbackButton.getSelection());
		EclipseLlamaPreferences.setTlsEnforce(tlsEnforceButton.getSelection());
		EclipseLlamaPreferences.setTlsTruststorePath(tlsTruststorePathText.getText());
		EclipseLlamaPreferences.setMaxTokens(
				parseInt(maxTokensText.getText(), EclipseLlamaPreferences.DEFAULT_MAX_TOKENS));
		EclipseLlamaPreferences.setTemperature(
				parseFloat(temperatureText.getText(), EclipseLlamaPreferences.DEFAULT_TEMPERATURE));
		EclipseLlamaPreferences.setConnectTimeoutMs(
				parseInt(connectTimeoutMsText.getText(), EclipseLlamaPreferences.DEFAULT_CONNECT_TIMEOUT_MS));
		EclipseLlamaPreferences.setRetryBackoffMs(
				parseInt(retryBackoffMsText.getText(), EclipseLlamaPreferences.DEFAULT_RETRY_BACKOFF_MS));
		EclipseLlamaPreferences.setMaxContextMessages(
				parseInt(maxContextMessagesText.getText(), EclipseLlamaPreferences.DEFAULT_MAX_CONTEXT_MESSAGES));
		EclipseLlamaPreferences.setMaxContextChars(
				parseInt(maxContextCharsText.getText(), EclipseLlamaPreferences.DEFAULT_MAX_CONTEXT_CHARS));
		EclipseLlamaPreferences.setMaxEditorContextChars(
				parseInt(maxEditorContextCharsText.getText(), EclipseLlamaPreferences.DEFAULT_MAX_EDITOR_CONTEXT_CHARS));
		EclipseLlamaPreferences.setMaxDiffChars(
				parseInt(maxDiffCharsText.getText(), EclipseLlamaPreferences.DEFAULT_MAX_DIFF_CHARS));
		EclipseLlamaPreferences.setHistoryMaxMessages(
				parseInt(historyMaxMessagesText.getText(), EclipseLlamaPreferences.DEFAULT_HISTORY_MAX_MESSAGES));
		EclipseLlamaPreferences.setCompletionMinPrefixLength(
				parseInt(completionMinPrefixText.getText(), EclipseLlamaPreferences.DEFAULT_COMPLETION_MIN_PREFIX));
		EclipseLlamaPreferences.setCompletionCacheSize(
				parseInt(completionCacheSizeText.getText(), EclipseLlamaPreferences.DEFAULT_COMPLETION_CACHE_SIZE));
		EclipseLlamaPreferences.setCompletionDebounceMs(
				parseInt(completionDebounceMsText.getText(), EclipseLlamaPreferences.DEFAULT_COMPLETION_DEBOUNCE_MS));
		for (Map.Entry<ModelRouter.Task, Combo> entry : taskModelCombos.entrySet()) {
			String val = entry.getValue().getText();
			String normalized = (val == null || val.isBlank() || DEFAULT_TASK_MODEL_LABEL.equals(val.trim())) ? "" : val;
			EclipseLlamaPreferences.setRawProperty(entry.getKey().preferenceKey(), normalized);
		}
		EclipseLlamaPreferences.save();
	}

	private float parseFloat(String value, float fallback) {
		try {
			return Float.parseFloat(value.trim());
		} catch (Exception e) {
			return fallback;
		}
	}

	private int parseInt(String value, int fallback) {
		try {
			return Integer.parseInt(value.trim());
		} catch (Exception e) {
			return fallback;
		}
	}

	private int indexOf(String[] items, String value) {
		for (int i = 0; i < items.length; i++) {
			if (items[i].equalsIgnoreCase(value)) {
				return i;
			}
		}
		return 0;
	}

	private String selectedItem(Combo combo) {
		int sel = combo.getSelectionIndex();
		return sel >= 0 ? combo.getItem(sel) : combo.getText();
	}

	@Override
	protected void performDefaults() {
		endpointText.setText(EclipseLlamaPreferences.DEFAULT_ENDPOINT);
		modelCombo.setText(EclipseLlamaPreferences.DEFAULT_MODEL);
		timeoutText.setText(String.valueOf(EclipseLlamaPreferences.DEFAULT_TIMEOUT_SECONDS));
		retryText.setText(String.valueOf(EclipseLlamaPreferences.DEFAULT_RETRY_ATTEMPTS));
		searchProviderCombo.select(indexOf(searchProviderCombo.getItems(), EclipseLlamaPreferences.DEFAULT_SEARCH_PROVIDER));
		searchModeCombo.select(indexOf(searchModeCombo.getItems(), EclipseLlamaPreferences.DEFAULT_SEARCH_MODE));
		searchMaxResultsText.setText(String.valueOf(EclipseLlamaPreferences.DEFAULT_SEARCH_MAX_RESULTS));
		searchApiKeyText.setText("");
		searchSearxngEndpointText.setText(EclipseLlamaPreferences.DEFAULT_SEARXNG_ENDPOINT);
		searchFallbackButton.setSelection(EclipseLlamaPreferences.DEFAULT_SEARCH_FALLBACK_TO_BUILTIN);
		tlsEnforceButton.setSelection(false);
		tlsTruststorePathText.setText("");
		commitPromptText.setText(EclipseLlamaPreferences.DEFAULT_COMMIT_PROMPT);

		maxTokensText.setText(String.valueOf(EclipseLlamaPreferences.DEFAULT_MAX_TOKENS));
		temperatureText.setText(String.valueOf(EclipseLlamaPreferences.DEFAULT_TEMPERATURE));
		connectTimeoutMsText.setText(String.valueOf(EclipseLlamaPreferences.DEFAULT_CONNECT_TIMEOUT_MS));
		retryBackoffMsText.setText(String.valueOf(EclipseLlamaPreferences.DEFAULT_RETRY_BACKOFF_MS));
		maxContextMessagesText.setText(String.valueOf(EclipseLlamaPreferences.DEFAULT_MAX_CONTEXT_MESSAGES));
		maxContextCharsText.setText(String.valueOf(EclipseLlamaPreferences.DEFAULT_MAX_CONTEXT_CHARS));
		maxEditorContextCharsText.setText(String.valueOf(EclipseLlamaPreferences.DEFAULT_MAX_EDITOR_CONTEXT_CHARS));
		maxDiffCharsText.setText(String.valueOf(EclipseLlamaPreferences.DEFAULT_MAX_DIFF_CHARS));
		historyMaxMessagesText.setText(String.valueOf(EclipseLlamaPreferences.DEFAULT_HISTORY_MAX_MESSAGES));
		completionMinPrefixText.setText(String.valueOf(EclipseLlamaPreferences.DEFAULT_COMPLETION_MIN_PREFIX));
		completionCacheSizeText.setText(String.valueOf(EclipseLlamaPreferences.DEFAULT_COMPLETION_CACHE_SIZE));
		completionDebounceMsText.setText(String.valueOf(EclipseLlamaPreferences.DEFAULT_COMPLETION_DEBOUNCE_MS));
		for (Combo c : taskModelCombos.values()) {
			c.select(0);
		}
		super.performDefaults();
	}
}
