package io.github.official_arvind.upipaymentalert.activities;
import io.github.official_arvind.upipaymentalert.R;
import io.github.official_arvind.upipaymentalert.adapter.TransactionAdapter;
import io.github.official_arvind.upipaymentalert.db.AppDatabase;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class TransactionDetailActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_transaction_detail);

        findViewById(R.id.btn_back).setOnClickListener(v -> finish());

        // Read real data passed from TransactionAdapter
        double amount = getIntent().getDoubleExtra("amount", 0.0);
        String type = getIntent().getStringExtra("type");
        String sender = getIntent().getStringExtra("senderOrPayee");
        String sourceApp = getIntent().getStringExtra("sourceApp");
        String pkg = getIntent().getStringExtra("packageName");
        String utr = getIntent().getStringExtra("utrId");
        String rawMsg = getIntent().getStringExtra("rawMessage");
        long timestamp = getIntent().getLongExtra("timestamp", System.currentTimeMillis());

        boolean isCredit = "CREDIT".equalsIgnoreCase(type);

        TextView tvSender = findViewById(R.id.tv_detail_sender);
        TextView tvDirection = findViewById(R.id.tv_detail_direction);
        TextView tvAmount = findViewById(R.id.tv_detail_amount);
        TextView tvMetaType = findViewById(R.id.tv_meta_type);
        TextView tvMetaWhen = findViewById(R.id.tv_meta_when);
        TextView tvMetaApp = findViewById(R.id.tv_meta_app);
        TextView tvMetaAccount = findViewById(R.id.tv_meta_account);
        TextView tvMetaUtr = findViewById(R.id.tv_meta_utr);
        TextView tvRawBox = findViewById(R.id.tv_raw_alert_box);
        TextView tvViewAlert = findViewById(R.id.tv_view_alert);

        tvSender.setText(sender != null && !sender.isEmpty() ? sender : (isCredit ? "Received" : "UPI"));
        tvDirection.setText(isCredit ? "Money in" : "Money out");

        if (isCredit) {
            tvAmount.setText(String.format(Locale.getDefault(), "+₹%,.2f", amount));
            tvAmount.setTextColor(ContextCompat.getColor(this, R.color.credit_green));
            tvMetaType.setText("● Received (credit)");
            tvMetaType.setTextColor(ContextCompat.getColor(this, R.color.credit_green));
        } else {
            tvAmount.setText(String.format(Locale.getDefault(), "-₹%,.2f", amount));
            tvAmount.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
            tvMetaType.setText("● Spent (debit)");
            tvMetaType.setTextColor(ContextCompat.getColor(this, R.color.debit_red));
        }

        SimpleDateFormat sdf = new SimpleDateFormat("EEE, dd MMM yyyy · hh:mm a", Locale.getDefault());
        tvMetaWhen.setText(sdf.format(new Date(timestamp)));
        tvMetaApp.setText(sourceApp != null && !sourceApp.isEmpty() ? sourceApp : "Manual");
        tvMetaAccount.setText(pkg != null && !pkg.isEmpty() ? pkg : "Main Account");
        tvMetaUtr.setText(utr != null && !utr.isEmpty() ? utr : "—");
        tvRawBox.setText(rawMsg != null && !rawMsg.isEmpty() ? rawMsg : "No original notification recorded.");

        findViewById(R.id.row_original_msg).setOnClickListener(v -> {
            if (tvRawBox.getVisibility() == View.GONE) {
                tvRawBox.setVisibility(View.VISIBLE);
                tvViewAlert.setText("Hide alert  ⌃");
            } else {
                tvRawBox.setVisibility(View.GONE);
                tvViewAlert.setText("View alert  ⌄");
            }
        });

        findViewById(R.id.btn_remove_payment).setOnClickListener(v ->
            new AlertDialog.Builder(this)
                .setTitle("Remove payment?")
                .setMessage("This transaction will be deleted from your history.")
                .setPositiveButton("Remove", (d, w) -> {
                    int txId = getIntent().getIntExtra("id", -1);
                    if (txId != -1) {
                        AppDatabase.dbExecutor.execute(() -> {
                            AppDatabase.getInstance(this).transactionDao().deleteById(txId);
                            runOnUiThread(() -> {
                                Toast.makeText(this, "Payment removed", Toast.LENGTH_SHORT).show();
                                finish();
                            });
                        });
                    } else {
                        finish();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show()
        );
    }
}