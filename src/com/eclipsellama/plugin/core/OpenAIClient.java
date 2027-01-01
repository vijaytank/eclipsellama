package com.eclipsellama.plugin.core;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

import org.eclipse.swt.widgets.Display;
import org.json.JSONArray;

import com.eclipsellama.plugin.api.LlmException;
import com.eclipsellama.plugin.api.RetryPolicy;
import com.eclipsellama.plugin.preferences.EclipseLlamaPreferences;
import com.eclipsellama.plugin.security.TlsPolicy;

public class OpenAIClient implements LLMClient {

	public OpenAIClient() {
		// Constructor
	}

	private int getConnectTimeoutMs() {
		return EclipseLlamaPreferences.getConnectTimeoutMs();
	}

	private int getReadTimeoutMs() {
		return EclipseLlamaPreferences.getTimeoutSeconds() * 1000;
	}

	private int getQuickReadTimeoutMs() {
		return EclipseLlamaPreferences.getConnectTimeoutMs();
	}

	private RetryPolicy retryPolicy() {
		return new RetryPolicy(EclipseLlamaPreferences.getRetryAttempts(),
				EclipseLlamaPreferences.getRetryBackoffMs());
	}

	private String getEndpoint() {
		return EclipseLlamaPreferences.getEndpoint();
	}

	private String getApiKey() {
		return EclipseLlamaPreferences.getApiKey();
	}

	private void applyAuthHeader(HttpURLConnection conn, URL url) throws IOException {
		String key = getApiKey();
		if (key != null && !key.isBlank()) {
			conn.setRequestProperty("Authorization", "Bearer " + key);
			return;
		}
		if (!TlsPolicy.isLocalHostOrPrivate(url.getHost())) {
			throw new IOException("API key is required for remote endpoint: " + url.getHost());
		}
	}

	@Override
	public boolean isServerReachable() {
		try {
			URL url = java.net.URI.create(getEndpoint() + "/models").toURL();
			HttpURLConnection conn = (HttpURLConnection) url.openConnection();
			conn.setRequestMethod("GET");
			applyAuthHeader(conn, url);
			conn.setConnectTimeout(getConnectTimeoutMs());
			conn.setReadTimeout(getQuickReadTimeoutMs());
			try {
				conn.connect();
				return conn.getResponseCode() == 200;
			} finally {
				conn.disconnect();
			}
		} catch (Exception e) {
			return false;
		}
	}

	@Override
	public String[] getAvailableModels() {
		try {
			return retryPolicy().execute(attempt -> {
				try {
					return doGetModels();
				} catch (Exception e) {
					throw new RuntimeException(e);
				}
			});
		} catch (Exception e) {
			return new String[0];
		}
	}

	private String[] doGetModels() throws IOException {
		URL url = java.net.URI.create(getEndpoint() + "/models").toURL();
		HttpURLConnection conn = (HttpURLConnection) url.openConnection();
		conn.setRequestMethod("GET");
		applyAuthHeader(conn, url);
		conn.setConnectTimeout(getConnectTimeoutMs());
		conn.setReadTimeout(getQuickReadTimeoutMs());
		try {
			conn.connect();
			if (conn.getResponseCode() != 200) {
				throw new IOException("OpenAI /models returned HTTP " + conn.getResponseCode());
			}
			String response = readResponse(conn.getInputStream());
			return OpenAIJsonHelper.parseOpenAIModelList(response);
		} finally {
			conn.disconnect();
		}
	}

	@Override
	public String chat(String prompt, String model) {
		return chat(prompt, model, EclipseLlamaPreferences.getTemperature(), EclipseLlamaPreferences.getMaxTokens());
	}

	@Override
	public String chat(String prompt, String model, float temperature, int maxTokens) {
		try {
			JSONArray messages = new JSONArray();
			messages.put(OpenAIJsonHelper.buildChatMessage("user", prompt));
			String payload = OpenAIJsonHelper.buildOpenAIChatRequest(model, messages, false, temperature, maxTokens);
			String response = sendPost(getEndpoint() + "/chat/completions", payload);
			return OpenAIJsonHelper.parseOpenAIChatResponse(response);
		} catch (Exception e) {
			return "Error: " + e.getMessage();
		}
	}

	@Override
	public void streamChat(List<ChatMessage> messages, String model, Consumer<String> onChunk,
			Consumer<String> onComplete, Consumer<String> onError) {
		streamChat(messages, model, EclipseLlamaPreferences.getTemperature(), EclipseLlamaPreferences.getMaxTokens(),
				onChunk, onComplete, onError);
	}

	@Override
	public void streamChat(List<ChatMessage> messages, String model, float temperature, int maxTokens,
			Consumer<String> onChunk, Consumer<String> onComplete, Consumer<String> onError) {
		CompletableFuture.runAsync(() -> {
			StringBuilder fullResponse = new StringBuilder();
			HttpURLConnection conn = null;

			try {
				JSONArray jsonMessages = new JSONArray();
				for (ChatMessage msg : messages) {
					jsonMessages.put(OpenAIJsonHelper.buildChatMessage(msg.getRole(), msg.getContent()));
				}

				String payload = OpenAIJsonHelper.buildOpenAIChatRequest(model, jsonMessages, true, temperature,
						maxTokens);

				URL url = java.net.URI.create(getEndpoint() + "/chat/completions").toURL();
				conn = (HttpURLConnection) url.openConnection();
				conn.setRequestMethod("POST");
				applyAuthHeader(conn, url);
				conn.setRequestProperty("Content-Type", "application/json");
				conn.setRequestProperty("Accept", "application/json");
				conn.setConnectTimeout(getConnectTimeoutMs());
				conn.setReadTimeout(getReadTimeoutMs());
				conn.setDoOutput(true);

				try (OutputStream os = conn.getOutputStream()) {
					os.write(payload.getBytes(StandardCharsets.UTF_8));
					os.flush();
				}

				int status = conn.getResponseCode();
				if (status >= 400) {
					String errBody = readResponse(conn.getErrorStream());
					final String error = "HTTP " + status + (errBody.isBlank() ? "" : ": " + errBody);
					Display.getDefault().asyncExec(() -> onError.accept(error));
					return;
				}

				StringBuilder reasoningFallback = new StringBuilder();
				try (BufferedReader reader = new BufferedReader(
						new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
					String line;
					while ((line = reader.readLine()) != null) {
						String chunk = OpenAIJsonHelper.parseOpenAIChatChunk(line);
						if (chunk != null && !chunk.isEmpty()) {
							fullResponse.append(chunk);
							final String c = chunk;
							Display.getDefault().asyncExec(() -> onChunk.accept(c));
						} else if (OpenAIJsonHelper.isOpenAIDone(line)) {
							break;
						} else {
							String reasoning = OpenAIJsonHelper.parseOpenAIReasoningChunk(line);
							if (reasoning != null && !reasoning.isEmpty()) {
								reasoningFallback.append(reasoning);
							}
						}
					}
				}

				final String result = fullResponse.length() > 0 ? fullResponse.toString()
						: reasoningFallback.toString();
				Display.getDefault().asyncExec(() -> onComplete.accept(result));

			} catch (Exception e) {
				final String error = e.getMessage();
				Display.getDefault().asyncExec(() -> onError.accept(error));
			} finally {
				if (conn != null) {
					conn.disconnect();
				}
			}
		});
	}

	@Override
	public String generate(String prompt, String model) {
		// Map generate to chat with single user message for OpenAI
		return chat(prompt, model, EclipseLlamaPreferences.getTemperature(), EclipseLlamaPreferences.getMaxTokens());
	}

	@Override
	public CompletableFuture<String> generateAsync(String prompt, String model) {
		return CompletableFuture.supplyAsync(() -> generate(prompt, model));
	}

	// --- Helper Methods ---

	private String sendPost(String endpoint, String payload) throws IOException {
		try {
			return retryPolicy().execute(attempt -> {
				try {
					return doPost(endpoint, payload);
				} catch (IOException e) {
					throw new RuntimeException(e);
				}
			});
		} catch (LlmException e) {
			Throwable cause = e.getCause();
			if (cause instanceof IOException) {
				throw (IOException) cause;
			}
			throw new IOException(e.getMessage(), cause);
		}
	}

	private String doPost(String endpoint, String payload) throws IOException {
		URL url = java.net.URI.create(endpoint).toURL();
		HttpURLConnection conn = (HttpURLConnection) url.openConnection();
		conn.setRequestMethod("POST");
		applyAuthHeader(conn, url);
		conn.setRequestProperty("Content-Type", "application/json");
		conn.setRequestProperty("Accept", "application/json");
		conn.setConnectTimeout(getConnectTimeoutMs());
		conn.setReadTimeout(getReadTimeoutMs());
		conn.setDoOutput(true);

		try {
			try (OutputStream os = conn.getOutputStream()) {
				os.write(payload.getBytes(StandardCharsets.UTF_8));
				os.flush();
			}
			int status = conn.getResponseCode();
			if (status >= 400) {
				String errBody = readResponse(conn.getErrorStream());
				throw new IOException("HTTP " + status + (errBody.isBlank() ? "" : ": " + errBody));
			}
			return readResponse(conn.getInputStream());
		} finally {
			conn.disconnect();
		}
	}

	private String readResponse(InputStream stream) throws IOException {
		if (stream == null) {
			return "";
		}
		StringBuilder response = new StringBuilder();
		try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
			char[] buffer = new char[8192];
			int len;
			while ((len = reader.read(buffer)) != -1) {
				response.append(buffer, 0, len);
			}
		}
		return response.toString();
	}
}