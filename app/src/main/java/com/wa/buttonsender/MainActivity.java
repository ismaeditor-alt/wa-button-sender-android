package com.wa.buttonsender;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {

    private static final String PREFS_NAME = "wa_button_sender_prefs";
    private static final String KEY_PHONE_ID = "phone_number_id";
    private static final String KEY_ACCESS_TOKEN = "access_token";
    private static final String KEY_API_VERSION = "api_version";

    private EditText etPhoneNumberId, etAccessToken, etApiVersion;
    private EditText etRecipient, etHeader, etBody, etFooter;
    private EditText etBtn1, etBtn2, etBtn3;
    private EditText etListButtonText, etListItems;
    private EditText etCtaText, etCtaUrl;
    private EditText etTemplateName, etTemplateLang;

    private LinearLayout layoutApiBody, layoutInteractiveCommon;
    private LinearLayout layoutReplyButtons, layoutListMenu, layoutCtaUrl, layoutTemplate;
    private LinearLayout layoutPreviewButtons, cardStatus;
    private TextView tvApiToggle, tvPreviewHeader, tvPreviewBody, tvPreviewFooter;
    private TextView tvStatusTitle, tvStatusDetail;
    private RadioGroup rgMessageType;
    private Button btnSendApi;

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private boolean apiExpanded = true;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        bindViews();
        loadSavedConfig();
        setupListeners();
        updateModeVisibility();
        updateLivePreview();
    }

    private void bindViews() {
        etPhoneNumberId = findViewById(R.id.etPhoneNumberId);
        etAccessToken = findViewById(R.id.etAccessToken);
        etApiVersion = findViewById(R.id.etApiVersion);

        etRecipient = findViewById(R.id.etRecipient);
        etHeader = findViewById(R.id.etHeader);
        etBody = findViewById(R.id.etBody);
        etFooter = findViewById(R.id.etFooter);

        etBtn1 = findViewById(R.id.etBtn1);
        etBtn2 = findViewById(R.id.etBtn2);
        etBtn3 = findViewById(R.id.etBtn3);

        etListButtonText = findViewById(R.id.etListButtonText);
        etListItems = findViewById(R.id.etListItems);

        etCtaText = findViewById(R.id.etCtaText);
        etCtaUrl = findViewById(R.id.etCtaUrl);

        etTemplateName = findViewById(R.id.etTemplateName);
        etTemplateLang = findViewById(R.id.etTemplateLang);

        layoutApiBody = findViewById(R.id.layoutApiBody);
        layoutInteractiveCommon = findViewById(R.id.layoutInteractiveCommon);
        layoutReplyButtons = findViewById(R.id.layoutReplyButtons);
        layoutListMenu = findViewById(R.id.layoutListMenu);
        layoutCtaUrl = findViewById(R.id.layoutCtaUrl);
        layoutTemplate = findViewById(R.id.layoutTemplate);
        layoutPreviewButtons = findViewById(R.id.layoutPreviewButtons);

        tvApiToggle = findViewById(R.id.tvApiToggle);
        tvPreviewHeader = findViewById(R.id.tvPreviewHeader);
        tvPreviewBody = findViewById(R.id.tvPreviewBody);
        tvPreviewFooter = findViewById(R.id.tvPreviewFooter);
        tvStatusTitle = findViewById(R.id.tvStatusTitle);
        tvStatusDetail = findViewById(R.id.tvStatusDetail);
        cardStatus = findViewById(R.id.cardStatus);
        rgMessageType = findViewById(R.id.rgMessageType);
        btnSendApi = findViewById(R.id.btnSendApi);
    }

    private void loadSavedConfig() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        String phoneId = prefs.getString(KEY_PHONE_ID, "");
        String token = prefs.getString(KEY_ACCESS_TOKEN, "");
        String version = prefs.getString(KEY_API_VERSION, "v21.0");

        etPhoneNumberId.setText(phoneId);
        etAccessToken.setText(token);
        etApiVersion.setText(version);

        if (!phoneId.isEmpty() && !token.isEmpty()) {
            apiExpanded = false;
            layoutApiBody.setVisibility(View.GONE);
            tvApiToggle.setText("Buka ▼");
        }
    }

    private void setupListeners() {
        findViewById(R.id.layoutApiHeader).setOnClickListener(v -> {
            apiExpanded = !apiExpanded;
            layoutApiBody.setVisibility(apiExpanded ? View.VISIBLE : View.GONE);
            tvApiToggle.setText(apiExpanded ? "Sembunyi ▲" : "Buka ▼");
        });

        findViewById(R.id.btnSaveConfig).setOnClickListener(v -> {
            SharedPreferences.Editor editor = getSharedPreferences(PREFS_NAME, MODE_PRIVATE).edit();
            editor.putString(KEY_PHONE_ID, etPhoneNumberId.getText().toString().trim());
            editor.putString(KEY_ACCESS_TOKEN, etAccessToken.getText().toString().trim());
            editor.putString(KEY_API_VERSION, etApiVersion.getText().toString().trim());
            editor.apply();
            Toast.makeText(this, "Tetapan API berjaya disimpan!", Toast.LENGTH_SHORT).show();
        });

        findViewById(R.id.btnGuide).setOnClickListener(v -> showGuideDialog());

        rgMessageType.setOnCheckedChangeListener((group, checkedId) -> {
            updateModeVisibility();
            updateLivePreview();
        });

        TextWatcher previewWatcher = new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override
            public void afterTextChanged(Editable s) {
                updateLivePreview();
            }
        };

        EditText[] watchedFields = {
                etHeader, etBody, etFooter,
                etBtn1, etBtn2, etBtn3,
                etListButtonText, etListItems,
                etCtaText, etCtaUrl,
                etTemplateName, etTemplateLang
        };
        for (EditText et : watchedFields) {
            et.addTextChangedListener(previewWatcher);
        }

        btnSendApi.setOnClickListener(v -> sendViaCloudApi());
        findViewById(R.id.btnSendWaMe).setOnClickListener(v -> openInStandardWhatsApp());
    }

    private void updateModeVisibility() {
        int checked = rgMessageType.getCheckedRadioButtonId();
        boolean isTemplate = (checked == R.id.rbTemplate);

        layoutInteractiveCommon.setVisibility(isTemplate ? View.GONE : View.VISIBLE);
        layoutReplyButtons.setVisibility(checked == R.id.rbReplyButtons ? View.VISIBLE : View.GONE);
        layoutListMenu.setVisibility(checked == R.id.rbListMenu ? View.VISIBLE : View.GONE);
        layoutCtaUrl.setVisibility(checked == R.id.rbCtaUrl ? View.VISIBLE : View.GONE);
        layoutTemplate.setVisibility(isTemplate ? View.VISIBLE : View.GONE);
    }

    private void updateLivePreview() {
        int checked = rgMessageType.getCheckedRadioButtonId();
        layoutPreviewButtons.removeAllViews();

        if (checked == R.id.rbTemplate) {
            tvPreviewHeader.setVisibility(View.VISIBLE);
            tvPreviewHeader.setText("Templat Rasmi Meta");
            String name = etTemplateName.getText().toString().trim();
            String lang = etTemplateLang.getText().toString().trim();
            tvPreviewBody.setText("Nama templat: " + (name.isEmpty() ? "(belum diisi)" : name)
                    + "\nBahasa: " + (lang.isEmpty() ? "en_US" : lang));
            tvPreviewFooter.setVisibility(View.VISIBLE);
            tvPreviewFooter.setText("Digunakan untuk memulakan perbualan baru");
            return;
        }

        String header = etHeader.getText().toString().trim();
        String body = etBody.getText().toString().trim();
        String footer = etFooter.getText().toString().trim();

        if (header.isEmpty()) {
            tvPreviewHeader.setVisibility(View.GONE);
        } else {
            tvPreviewHeader.setVisibility(View.VISIBLE);
            tvPreviewHeader.setText(header);
        }

        tvPreviewBody.setText(body.isEmpty() ? "(Tulis soalan anda di atas)" : body);

        if (footer.isEmpty()) {
            tvPreviewFooter.setVisibility(View.GONE);
        } else {
            tvPreviewFooter.setVisibility(View.VISIBLE);
            tvPreviewFooter.setText(footer);
        }

        if (checked == R.id.rbReplyButtons) {
            addPreviewButtonIfNotEmpty("↩  " + etBtn1.getText().toString().trim(), etBtn1.getText().toString().trim());
            addPreviewButtonIfNotEmpty("↩  " + etBtn2.getText().toString().trim(), etBtn2.getText().toString().trim());
            addPreviewButtonIfNotEmpty("↩  " + etBtn3.getText().toString().trim(), etBtn3.getText().toString().trim());
        } else if (checked == R.id.rbListMenu) {
            String btnText = etListButtonText.getText().toString().trim();
            addPreviewButtonIfNotEmpty("☰  " + (btnText.isEmpty() ? "Pilih" : btnText), "ok");
        } else if (checked == R.id.rbCtaUrl) {
            String ctaText = etCtaText.getText().toString().trim();
            addPreviewButtonIfNotEmpty("↗  " + (ctaText.isEmpty() ? "Buka Pautan" : ctaText), "ok");
        }
    }

    private void addPreviewButtonIfNotEmpty(String displayText, String rawCheck) {
        if (rawCheck.isEmpty()) return;
        TextView btn = new TextView(this);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        lp.topMargin = dpToPx(5);
        btn.setLayoutParams(lp);
        btn.setBackgroundResource(R.drawable.bg_whatsapp_button);
        btn.setGravity(Gravity.CENTER);
        btn.setPadding(dpToPx(12), dpToPx(10), dpToPx(12), dpToPx(10));
        btn.setText(displayText);
        btn.setTextColor(getColor(R.color.wa_button_text));
        btn.setTextSize(14f);
        btn.setTypeface(null, Typeface.BOLD);
        layoutPreviewButtons.addView(btn);
    }

    private int dpToPx(int dp) {
        return Math.round(dp * getResources().getDisplayMetrics().density);
    }

    private String cleanPhoneNumber(String raw) {
        String digits = raw.replaceAll("[^0-9]", "");
        if (digits.startsWith("0")) {
            digits = "6" + digits;
        }
        return digits;
    }

    private void sendViaCloudApi() {
        String phoneId = etPhoneNumberId.getText().toString().trim();
        String token = etAccessToken.getText().toString().trim();
        String version = etApiVersion.getText().toString().trim();
        String recipient = cleanPhoneNumber(etRecipient.getText().toString());

        if (phoneId.isEmpty() || token.isEmpty()) {
            showStatus(false, "Tetapan API belum lengkap",
                    "Sila masukkan Phone Number ID dan Access Token daripada Meta for Developers di bahagian 1.");
            if (!apiExpanded) {
                apiExpanded = true;
                layoutApiBody.setVisibility(View.VISIBLE);
                tvApiToggle.setText("Sembunyi ▲");
            }
            return;
        }

        if (recipient.length() < 9) {
            Toast.makeText(this, "Sila masukkan nombor WhatsApp penerima yang sah (cth: 60123456789).", Toast.LENGTH_LONG).show();
            return;
        }

        JSONObject payload;
        try {
            int checked = rgMessageType.getCheckedRadioButtonId();
            if (checked == R.id.rbTemplate) {
                String tplName = etTemplateName.getText().toString().trim();
                String tplLang = etTemplateLang.getText().toString().trim();
                if (tplName.isEmpty()) {
                    Toast.makeText(this, "Sila masukkan nama templat.", Toast.LENGTH_SHORT).show();
                    return;
                }
                payload = WhatsAppApiClient.buildTemplatePayload(recipient, tplName, tplLang);
            } else {
                String header = etHeader.getText().toString();
                String body = etBody.getText().toString().trim();
                String footer = etFooter.getText().toString();

                if (body.isEmpty()) {
                    Toast.makeText(this, "Sila tulis soalan / mesej utama.", Toast.LENGTH_SHORT).show();
                    return;
                }

                if (checked == R.id.rbReplyButtons) {
                    List<String> btns = new ArrayList<>();
                    btns.add(etBtn1.getText().toString());
                    btns.add(etBtn2.getText().toString());
                    btns.add(etBtn3.getText().toString());
                    if (etBtn1.getText().toString().trim().isEmpty()) {
                        Toast.makeText(this, "Sekurang-kurangnya Butang 1 mesti diisi.", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    payload = WhatsAppApiClient.buildReplyButtonsPayload(recipient, header, body, footer, btns);
                } else if (checked == R.id.rbListMenu) {
                    String[] lines = etListItems.getText().toString().split("\\r?\\n");
                    List<String> items = new ArrayList<>();
                    for (String line : lines) {
                        if (!line.trim().isEmpty()) items.add(line.trim());
                    }
                    if (items.isEmpty()) {
                        Toast.makeText(this, "Sila masukkan sekurang-kurangnya 1 pilihan senarai.", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    payload = WhatsAppApiClient.buildListMenuPayload(
                            recipient, header, body, footer,
                            etListButtonText.getText().toString(), items
                    );
                } else {
                    String ctaText = etCtaText.getText().toString().trim();
                    String ctaUrl = etCtaUrl.getText().toString().trim();
                    if (ctaText.isEmpty() || !ctaUrl.startsWith("http")) {
                        Toast.makeText(this, "Sila isi teks butang dan URL bermula dengan https://", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    payload = WhatsAppApiClient.buildCtaUrlPayload(recipient, header, body, footer, ctaText, ctaUrl);
                }
            }
        } catch (Exception e) {
            showStatus(false, "Ralat membina mesej JSON", e.getMessage());
            return;
        }

        btnSendApi.setEnabled(false);
        btnSendApi.setText("Sedang menghantar...");

        executor.execute(() -> {
            WhatsAppApiClient.ApiResult result = WhatsAppApiClient.sendMessage(version, phoneId, token, payload);
            runOnUiThread(() -> {
                btnSendApi.setEnabled(true);
                btnSendApi.setText("Hantar Mesej & Butang (Cloud API)");
                String title = result.success
                        ? "Berjaya Dihantar (HTTP " + result.httpCode + ")"
                        : "Gagal Dihantar (HTTP " + result.httpCode + ")";
                showStatus(result.success, title, result.summary + "\n\nRespons API:\n" + result.rawResponse);
            });
        });
    }

    private void openInStandardWhatsApp() {
        String recipient = cleanPhoneNumber(etRecipient.getText().toString());
        if (recipient.length() < 9) {
            Toast.makeText(this, "Sila masukkan nombor WhatsApp penerima dahulu.", Toast.LENGTH_SHORT).show();
            return;
        }

        StringBuilder msg = new StringBuilder();
        String header = etHeader.getText().toString().trim();
        String body = etBody.getText().toString().trim();
        String footer = etFooter.getText().toString().trim();

        if (!header.isEmpty()) msg.append("*").append(header).append("*\n\n");
        msg.append(body).append("\n\n");

        int checked = rgMessageType.getCheckedRadioButtonId();
        if (checked == R.id.rbReplyButtons) {
            msg.append("Pilihan jawapan:\n");
            int n = 1;
            String[] btns = {etBtn1.getText().toString().trim(), etBtn2.getText().toString().trim(), etBtn3.getText().toString().trim()};
            for (String b : btns) {
                if (!b.isEmpty()) msg.append(n++).append(". ").append(b).append("\n");
            }
        } else if (checked == R.id.rbListMenu) {
            msg.append("Pilihan:\n");
            int n = 1;
            for (String line : etListItems.getText().toString().split("\\r?\\n")) {
                if (!line.trim().isEmpty()) msg.append(n++).append(". ").append(line.trim()).append("\n");
            }
        } else if (checked == R.id.rbCtaUrl) {
            msg.append(etCtaText.getText().toString().trim()).append(": ").append(etCtaUrl.getText().toString().trim()).append("\n");
        }

        if (!footer.isEmpty()) msg.append("\n_").append(footer).append("_");

        try {
            String url = "https://wa.me/" + recipient + "?text=" + URLEncoder.encode(msg.toString(), StandardCharsets.UTF_8.name());
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(this, "Tidak dapat membuka WhatsApp: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void showStatus(boolean success, String title, String detail) {
        cardStatus.setVisibility(View.VISIBLE);
        tvStatusTitle.setText(title);
        tvStatusTitle.setTextColor(getColor(success ? R.color.success_green : R.color.error_red));
        tvStatusDetail.setText(detail);
    }

    private void showGuideDialog() {
        String guide =
                "Cara Dapatkan Phone Number ID & Access Token (PERCUMA untuk ujian):\n\n" +
                "1. Layari developers.facebook.com dan log masuk akaun Meta/Facebook anda.\n" +
                "2. Klik 'My Apps' > 'Create App' > pilih 'Other' > 'Business'.\n" +
                "3. Dalam dashboard app, tambah produk 'WhatsApp'.\n" +
                "4. Pergi ke WhatsApp > API Setup:\n" +
                "   • Salin 'Phone number ID'\n" +
                "   • Salin 'Temporary access token' (atau jana Permanent Token melalui System User di Meta Business Settings)\n" +
                "   • Di bahagian 'To', tambah & sahkan nombor WhatsApp penerima ujian anda.\n" +
                "5. PENTING (Polisi Meta 24-Jam):\n" +
                "   • Untuk mesej pertama, hantar 'Templat Rasmi' (hello_world) dahulu atau minta penerima hantar 'Hi' ke nombor ujian anda.\n" +
                "   • Selepas penerima membalas, anda boleh hantar mesej soalan dengan Butang Jawapan, Senarai Menu, atau Butang Pautan secara bebas dalam tetingkap 24 jam!";

        new AlertDialog.Builder(this)
                .setTitle("Panduan Setup WhatsApp Cloud API")
                .setMessage(guide)
                .setPositiveButton("Faham", null)
                .show();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdownNow();
    }
}
