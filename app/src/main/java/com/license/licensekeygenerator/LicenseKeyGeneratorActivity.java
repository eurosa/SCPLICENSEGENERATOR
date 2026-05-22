package com.license.licensekeygenerator;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.snackbar.Snackbar;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public class LicenseKeyGeneratorActivity extends AppCompatActivity {

    private EditText etDeviceId, etCustomerName, etEmail;
    private Spinner spinnerLicenseType, spinnerValidity;
    private TextView tvGeneratedKey;
    private Button btnGenerate, btnCopyKey, btnShareKey, btnPasteDeviceId;
    private RecyclerView rvHistory;
    private TextView tvEmptyHistory;

    private HistoryAdapter historyAdapter;
    private List<LicenseHistory> historyList;
    private SharedPreferences sharedPreferences;

    // CRITICAL: This MUST be IDENTICAL to the one in the main app
    private static final String SECRET_KEY = "YOUR_SECRET_SALT_2024_ULTRA_SECURE";
    private static final String MASTER_KEY = "MASTER-2024-UNLOCK-ALL";

    public interface OnItemClickListener {
        void onItemClick(LicenseHistory history);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        initializeViews();
        setupSpinners();
        setupClickListeners();
        loadHistory();

        // Show master key info
        Toast.makeText(this, "Master Key: " + MASTER_KEY, Toast.LENGTH_LONG).show();
    }

    private void initializeViews() {
        etDeviceId = findViewById(R.id.etDeviceId);
        etCustomerName = findViewById(R.id.etCustomerName);
        etEmail = findViewById(R.id.etEmail);
        spinnerLicenseType = findViewById(R.id.spinnerLicenseType);
        spinnerValidity = findViewById(R.id.spinnerValidity);
        tvGeneratedKey = findViewById(R.id.tvGeneratedKey);
        btnGenerate = findViewById(R.id.btnGenerate);
        btnCopyKey = findViewById(R.id.btnCopyKey);
        btnShareKey = findViewById(R.id.btnShareKey);
        btnPasteDeviceId = findViewById(R.id.btnPasteDeviceId);
        rvHistory = findViewById(R.id.rvHistory);
        tvEmptyHistory = findViewById(R.id.tvEmptyHistory);

        sharedPreferences = getSharedPreferences("license_history", MODE_PRIVATE);
        historyList = new ArrayList<>();
        historyAdapter = new HistoryAdapter(historyList, this::reuseLicense);

        rvHistory.setLayoutManager(new LinearLayoutManager(this));
        rvHistory.setAdapter(historyAdapter);
    }

    private void setupSpinners() {
        String[] licenseTypes = {"Full License", "Trial License", "Enterprise License", "Educational License"};
        ArrayAdapter<String> licenseAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, licenseTypes);
        licenseAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerLicenseType.setAdapter(licenseAdapter);

        String[] validities = {"Lifetime", "1 Year", "2 Years", "3 Years", "5 Years", "6 Months", "3 Months"};
        ArrayAdapter<String> validityAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, validities);
        validityAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerValidity.setAdapter(validityAdapter);
    }

    private void setupClickListeners() {
        btnGenerate.setOnClickListener(v -> generateLicenseKey());
        btnCopyKey.setOnClickListener(v -> copyToClipboard());
        btnShareKey.setOnClickListener(v -> shareLicenseKey());
        btnPasteDeviceId.setOnClickListener(v -> pasteFromClipboard());
    }

    private void generateLicenseKey() {
        String deviceId = etDeviceId.getText().toString().trim();

        if (TextUtils.isEmpty(deviceId)) {
            showError("Please enter Device ID");
            return;
        }

        if (!isValidDeviceId(deviceId)) {
            showError("Invalid Device ID format.\nExpected format: XXXXXXXX-XXXX-XXXX-XXXX-XXXXXXXXXXXX");
            return;
        }

        // Generate license key using the SAME algorithm as the main app
        String licenseKey = generateKey(deviceId);
        tvGeneratedKey.setText(licenseKey);

        // Save to history
        saveToHistory(deviceId, licenseKey);

        animateKeyDisplay();

        Snackbar.make(findViewById(android.R.id.content),
                "License key generated successfully!\nMaster Key: " + MASTER_KEY, Snackbar.LENGTH_LONG).show();
    }

    // CRITICAL: This method MUST match the main app's generateKey method EXACTLY
    public static String generateKey(String deviceId) {
        try {
            String cleanId = deviceId.replace("-", "").toUpperCase();
            String salted = cleanId + SECRET_KEY;

            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(salted.getBytes());

            StringBuilder license = new StringBuilder();
            for (int i = 0; i < 16; i++) {
                license.append(String.format("%01X", hash[i] & 0x0F));
                if ((i + 1) % 4 == 0 && i < 15) {
                    license.append("-");
                }
            }
            return license.toString();

        } catch (NoSuchAlgorithmException e) {
            e.printStackTrace();
            return "0000-0000-0000-0000";
        }
    }

    private boolean isValidDeviceId(String deviceId) {
        String uuidPattern = "^[A-F0-9]{8}-[A-F0-9]{4}-[A-F0-9]{4}-[A-F0-9]{4}-[A-F0-9]{12}$";
        return deviceId.toUpperCase().matches(uuidPattern);
    }

    private void copyToClipboard() {
        String licenseKey = tvGeneratedKey.getText().toString();
        if (licenseKey.isEmpty() || licenseKey.equals("Click 'Generate Key' to create license")) {
            showError("No license key to copy");
            return;
        }

        ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        ClipData clip = ClipData.newPlainText("License Key", licenseKey);
        clipboard.setPrimaryClip(clip);

        Toast.makeText(this, "License key copied to clipboard!", Toast.LENGTH_SHORT).show();
    }

    private void shareLicenseKey() {
        String licenseKey = tvGeneratedKey.getText().toString();
        if (licenseKey.isEmpty() || licenseKey.equals("Click 'Generate Key' to create license")) {
            showError("No license key to share");
            return;
        }

        String deviceId = etDeviceId.getText().toString().trim();
        String customerName = etCustomerName.getText().toString().trim();
        String email = etEmail.getText().toString().trim();
        String licenseType = spinnerLicenseType.getSelectedItem().toString();
        String validity = spinnerValidity.getSelectedItem().toString();

        StringBuilder shareMessage = new StringBuilder();
        shareMessage.append("🔑 LICENSE KEY GENERATED\n\n");
        shareMessage.append("Device ID: ").append(deviceId).append("\n");
        shareMessage.append("License Key: ").append(licenseKey).append("\n");
        shareMessage.append("License Type: ").append(licenseType).append("\n");
        shareMessage.append("Validity: ").append(validity).append("\n");
        shareMessage.append("Master Key: ").append(MASTER_KEY).append("\n\n");

        if (!TextUtils.isEmpty(customerName)) {
            shareMessage.append("Customer: ").append(customerName).append("\n");
        }
        if (!TextUtils.isEmpty(email)) {
            shareMessage.append("Email: ").append(email).append("\n");
        }

        shareMessage.append("\n--- Generated by License Key Generator ---");

        Intent shareIntent = new Intent(Intent.ACTION_SEND);
        shareIntent.setType("text/plain");
        shareIntent.putExtra(Intent.EXTRA_TEXT, shareMessage.toString());
        startActivity(Intent.createChooser(shareIntent, "Share License Key via"));
    }

    private void pasteFromClipboard() {
        ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (clipboard.hasPrimaryClip()) {
            ClipData.Item item = clipboard.getPrimaryClip().getItemAt(0);
            String pasteData = item.getText().toString();
            etDeviceId.setText(pasteData);
            Toast.makeText(this, "Device ID pasted", Toast.LENGTH_SHORT).show();
        } else {
            showError("Clipboard is empty");
        }
    }

    private void saveToHistory(String deviceId, String licenseKey) {
        String customerName = etCustomerName.getText().toString().trim();
        String email = etEmail.getText().toString().trim();
        String licenseType = spinnerLicenseType.getSelectedItem().toString();
        String validity = spinnerValidity.getSelectedItem().toString();
        String timestamp = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(new Date());

        LicenseHistory history = new LicenseHistory(deviceId, licenseKey, customerName,
                email, licenseType, validity, timestamp);

        historyList.add(0, history);

        if (historyList.size() > 50) {
            historyList.remove(historyList.size() - 1);
        }

        historyAdapter.notifyDataSetChanged();
        updateHistoryVisibility();
        saveHistoryToPreferences();
    }

    private void loadHistory() {
        String historyJson = sharedPreferences.getString("history", "");
        if (!TextUtils.isEmpty(historyJson)) {
            String[] entries = historyJson.split("\\|\\|");
            for (String entry : entries) {
                if (!TextUtils.isEmpty(entry)) {
                    String[] parts = entry.split("\\|\\|\\|");
                    if (parts.length >= 7) {
                        LicenseHistory history = new LicenseHistory(
                                parts[0], parts[1], parts[2], parts[3], parts[4], parts[5], parts[6]
                        );
                        historyList.add(history);
                    }
                }
            }
            historyAdapter.notifyDataSetChanged();
            updateHistoryVisibility();
        }
    }

    private void saveHistoryToPreferences() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < Math.min(historyList.size(), 50); i++) {
            LicenseHistory h = historyList.get(i);
            if (sb.length() > 0) sb.append("||");
            sb.append(h.deviceId).append("|||")
                    .append(h.licenseKey).append("|||")
                    .append(h.customerName).append("|||")
                    .append(h.email).append("|||")
                    .append(h.licenseType).append("|||")
                    .append(h.validity).append("|||")
                    .append(h.timestamp);
        }
        sharedPreferences.edit().putString("history", sb.toString()).apply();
    }

    private void reuseLicense(LicenseHistory history) {
        etDeviceId.setText(history.deviceId);
        etCustomerName.setText(history.customerName);
        etEmail.setText(history.email);
        tvGeneratedKey.setText(history.licenseKey);

        String[] licenseTypes = {"Full License", "Trial License", "Enterprise License", "Educational License"};
        for (int i = 0; i < licenseTypes.length; i++) {
            if (licenseTypes[i].equals(history.licenseType)) {
                spinnerLicenseType.setSelection(i);
                break;
            }
        }

        String[] validities = {"Lifetime", "1 Year", "2 Years", "3 Years", "5 Years", "6 Months", "3 Months"};
        for (int i = 0; i < validities.length; i++) {
            if (validities[i].equals(history.validity)) {
                spinnerValidity.setSelection(i);
                break;
            }
        }

        Snackbar.make(findViewById(android.R.id.content),
                "License loaded from history", Snackbar.LENGTH_SHORT).show();
    }

    private void updateHistoryVisibility() {
        if (historyList.isEmpty()) {
            rvHistory.setVisibility(View.GONE);
            tvEmptyHistory.setVisibility(View.VISIBLE);
        } else {
            rvHistory.setVisibility(View.VISIBLE);
            tvEmptyHistory.setVisibility(View.GONE);
        }
    }

    private void animateKeyDisplay() {
        tvGeneratedKey.animate()
                .scaleX(1.05f)
                .scaleY(1.05f)
                .setDuration(200)
                .withEndAction(() -> {
                    tvGeneratedKey.animate()
                            .scaleX(1f)
                            .scaleY(1f)
                            .setDuration(200)
                            .start();
                })
                .start();
    }

    private void showError(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    private static class LicenseHistory {
        String deviceId;
        String licenseKey;
        String customerName;
        String email;
        String licenseType;
        String validity;
        String timestamp;

        LicenseHistory(String deviceId, String licenseKey, String customerName,
                       String email, String licenseType, String validity, String timestamp) {
            this.deviceId = deviceId;
            this.licenseKey = licenseKey;
            this.customerName = customerName;
            this.email = email;
            this.licenseType = licenseType;
            this.validity = validity;
            this.timestamp = timestamp;
        }
    }

    private static class HistoryAdapter extends RecyclerView.Adapter<HistoryAdapter.ViewHolder> {
        private List<LicenseHistory> historyList;
        private OnItemClickListener listener;

        HistoryAdapter(List<LicenseHistory> historyList, OnItemClickListener listener) {
            this.historyList = historyList;
            this.listener = listener;
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_history, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            LicenseHistory history = historyList.get(position);
            String deviceIdShort = history.deviceId.length() > 20 ?
                    history.deviceId.substring(0, 20) + "..." : history.deviceId;
            holder.tvDeviceId.setText("Device: " + deviceIdShort);
            holder.tvLicenseKey.setText("Key: " + history.licenseKey);
            holder.tvCustomer.setText(TextUtils.isEmpty(history.customerName) ? "No customer" : history.customerName);
            holder.tvTimestamp.setText(history.timestamp);

            holder.itemView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onItemClick(history);
                }
            });
        }

        @Override
        public int getItemCount() {
            return historyList.size();
        }

        static class ViewHolder extends RecyclerView.ViewHolder {
            TextView tvDeviceId, tvLicenseKey, tvCustomer, tvTimestamp;

            ViewHolder(@NonNull View itemView) {
                super(itemView);
                tvDeviceId = itemView.findViewById(R.id.tvDeviceId);
                tvLicenseKey = itemView.findViewById(R.id.tvLicenseKey);
                tvCustomer = itemView.findViewById(R.id.tvCustomer);
                tvTimestamp = itemView.findViewById(R.id.tvTimestamp);
            }
        }
    }
}