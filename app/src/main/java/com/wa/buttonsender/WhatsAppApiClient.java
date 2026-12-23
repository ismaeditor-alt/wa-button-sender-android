package com.wa.buttonsender;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Client rasmi untuk menghantar mesej interaktif & templat melalui Meta WhatsApp Cloud API.
 */
public class WhatsAppApiClient {

    public static class ApiResult {
        public final boolean success;
        public final int httpCode;
        public final String summary;
        public final String rawResponse;

        public ApiResult(boolean success, int httpCode, String summary, String rawResponse) {
            this.success = success;
            this.httpCode = httpCode;
            this.summary = summary;
            this.rawResponse = rawResponse;
        }
    }

    public static JSONObject buildReplyButtonsPayload(
            String to,
            String headerText,
            String bodyText,
            String footerText,
            List<String> buttonLabels
    ) throws JSONException {
        JSONObject interactive = new JSONObject();
        interactive.put("type", "button");

        if (headerText != null && !headerText.trim().isEmpty()) {
            JSONObject header = new JSONObject();
            header.put("type", "text");
            header.put("text", headerText.trim());
            interactive.put("header", header);
        }

        JSONObject body = new JSONObject();
        body.put("text", bodyText.trim());
        interactive.put("body", body);

        if (footerText != null && !footerText.trim().isEmpty()) {
            JSONObject footer = new JSONObject();
            footer.put("text", footerText.trim());
            interactive.put("footer", footer);
        }

        JSONArray buttons = new JSONArray();
        int index = 1;
        for (String label : buttonLabels) {
            if (label == null || label.trim().isEmpty()) continue;
            JSONObject reply = new JSONObject();
            reply.put("id", "btn_" + index);
            reply.put("title", truncate(label.trim(), 20));

            JSONObject btnObj = new JSONObject();
            btnObj.put("type", "reply");
            btnObj.put("reply", reply);
            buttons.put(btnObj);
            index++;
            if (index > 3) break;
        }

        JSONObject action = new JSONObject();
        action.put("buttons", buttons);
        interactive.put("action", action);

        return wrapInteractive(to, interactive);
    }

    public static JSONObject buildListMenuPayload(
            String to,
            String headerText,
            String bodyText,
            String footerText,
            String menuButtonText,
            List<String> items
    ) throws JSONException {
        JSONObject interactive = new JSONObject();
        interactive.put("type", "list");

        if (headerText != null && !headerText.trim().isEmpty()) {
            JSONObject header = new JSONObject();
            header.put("type", "text");
            header.put("text", headerText.trim());
            interactive.put("header", header);
        }

        JSONObject body = new JSONObject();
        body.put("text", bodyText.trim());
        interactive.put("body", body);

        if (footerText != null && !footerText.trim().isEmpty()) {
            JSONObject footer = new JSONObject();
            footer.put("text", footerText.trim());
            interactive.put("footer", footer);
        }

        JSONArray rows = new JSONArray();
        int index = 1;
        for (String item : items) {
            if (item == null || item.trim().isEmpty()) continue;
            JSONObject row = new JSONObject();
            row.put("id", "row_" + index);
            row.put("title", truncate(item.trim(), 24));
            rows.put(row);
            index++;
            if (index > 10) break;
        }

        JSONObject section = new JSONObject();
        section.put("title", "Pilihan");
        section.put("rows", rows);

        JSONArray sections = new JSONArray();
        sections.put(section);

        JSONObject action = new JSONObject();
        action.put("button", truncate(menuButtonText.trim().isEmpty() ? "Pilih" : menuButtonText.trim(), 20));
        action.put("sections", sections);
        interactive.put("action", action);

        return wrapInteractive(to, interactive);
    }

    public static JSONObject buildCtaUrlPayload(
            String to,
            String headerText,
            String bodyText,
            String footerText,
            String ctaDisplayText,
            String url
    ) throws JSONException {
        JSONObject interactive = new JSONObject();
        interactive.put("type", "cta_url");

        if (headerText != null && !headerText.trim().isEmpty()) {
            JSONObject header = new JSONObject();
            header.put("type", "text");
            header.put("text", headerText.trim());
            interactive.put("header", header);
        }

        JSONObject body = new JSONObject();
        body.put("text", bodyText.trim());
        interactive.put("body", body);

        if (footerText != null && !footerText.trim().isEmpty()) {
            JSONObject footer = new JSONObject();
            footer.put("text", footerText.trim());
            interactive.put("footer", footer);
        }

        JSONObject parameters = new JSONObject();
        parameters.put("display_text", truncate(ctaDisplayText.trim(), 20));
        parameters.put("url", url.trim());

        JSONObject action = new JSONObject();
        action.put("name", "cta_url");
        action.put("parameters", parameters);
        interactive.put("action", action);

        return wrapInteractive(to, interactive);
    }

    public static JSONObject buildTemplatePayload(
            String to,
            String templateName,
            String languageCode
    ) throws JSONException {
        JSONObject lang = new JSONObject();
        lang.put("code", languageCode.trim().isEmpty() ? "en_US" : languageCode.trim());

        JSONObject template = new JSONObject();
        template.put("name", templateName.trim());
        template.put("language", lang);

        JSONObject payload = new JSONObject();
        payload.put("messaging_product", "whatsapp");
        payload.put("to", to);
        payload.put("type", "template");
        payload.put("template", template);
        return payload;
    }

    private static JSONObject wrapInteractive(String to, JSONObject interactive) throws JSONException {
        JSONObject payload = new JSONObject();
        payload.put("messaging_product", "whatsapp");
        payload.put("recipient_type", "individual");
        payload.put("to", to);
        payload.put("type", "interactive");
        payload.put("interactive", interactive);
        return payload;
    }

    private static String truncate(String s, int maxLen) {
        return s.length() <= maxLen ? s : s.substring(0, maxLen);
    }

    public static ApiResult sendMessage(
            String apiVersion,
            String phoneNumberId,
            String accessToken,
            JSONObject payload
    ) {
        String version = (apiVersion == null || apiVersion.trim().isEmpty()) ? "v21.0" : apiVersion.trim();
        String endpoint = "https://graph.facebook.com/" + version + "/" + phoneNumberId.trim() + "/messages";

        HttpURLConnection conn = null;
        try {
            URL url = new URL(endpoint);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setConnectTimeout(15000);
            conn.setReadTimeout(20000);
            conn.setDoOutput(true);
            conn.setRequestProperty("Authorization", "Bearer " + accessToken.trim());
            conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");

            byte[] input = payload.toString().getBytes(StandardCharsets.UTF_8);
            try (OutputStream os = conn.getOutputStream()) {
                os.write(input);
            }

            int code = conn.getResponseCode();
            InputStream stream = (code >= 200 && code < 300) ? conn.getInputStream() : conn.getErrorStream();
            String responseBody = readStream(stream);

            if (code >= 200 && code < 300) {
                String msgId = "";
                try {
                    JSONObject json = new JSONObject(responseBody);
                    JSONArray messages = json.optJSONArray("messages");
                    if (messages != null && messages.length() > 0) {
                        msgId = messages.getJSONObject(0).optString("id", "");
                    }
                } catch (Exception ignored) {
                }
                String summary = "Mesej berjaya dihantar!" + (msgId.isEmpty() ? "" : "\nID Mesej: " + msgId);
                return new ApiResult(true, code, summary, responseBody);
            } else {
                String hint = explainMetaError(responseBody);
                return new ApiResult(false, code, hint, responseBody);
            }
        } catch (IOException e) {
            return new ApiResult(false, 0,
                    "Gagal menyambung ke server Meta: " + e.getMessage() + "\nPastikan internet telefon aktif.",
                    e.toString());
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    private static String explainMetaError(String responseBody) {
        try {
            JSONObject json = new JSONObject(responseBody);
            JSONObject error = json.optJSONObject("error");
            if (error != null) {
                int errCode = error.optInt("code", -1);
                String errMsg = error.optString("message", "Ralat tidak diketahui");
                if (errCode == 190) {
                    return "Token API tidak sah atau sudah tamat tempoh (Kod 190). Sila jana Access Token baru di Meta Developer.";
                } else if (errCode == 131030) {
                    return "Nombor penerima tiada dalam senarai Test Number (Kod 131030). Tambah nombor ini di Meta Developer > WhatsApp > API Setup.";
                } else if (errCode == 131047) {
                    return "Tetingkap 24 jam tamat (Kod 131047). Penerima mesti hantar mesej dahulu, atau hantar 'Templat Rasmi' dahulu.";
                } else if (errCode == 100) {
                    return "Parameter tidak sah (Kod 100): " + errMsg;
                }
                return "Ralat Meta (Kod " + errCode + "): " + errMsg;
            }
        } catch (Exception ignored) {
        }
        return "Penghantaran gagal. Sila semak Phone Number ID, Access Token, dan nombor penerima.";
    }

    private static String readStream(InputStream is) throws IOException {
        if (is == null) return "";
        StringBuilder sb = new StringBuilder();
        try (BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) {
                sb.append(line).append('\n');
            }
        }
        return sb.toString().trim();
    }
}
