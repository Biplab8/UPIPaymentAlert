package io.github.official_arvind.upipaymentalert;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

public class TransactionDetailActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_transaction_detail);

        findViewById(R.id.btn_back).setOnClickListener(v -> finish());

        TextView tvRawBox = findViewById(R.id.tv_raw_alert_box);
        TextView tvViewAlert = findViewById(R.id.tv_view_alert);
        View rowOriginal = findViewById(R.id.row_original_msg);

        String rawMsg = getIntent().getStringExtra("rawMessage");
        tvRawBox.setText(rawMsg != null && !rawMsg.isEmpty() ? rawMsg : "No original notification recorded.");

        rowOriginal.setOnClickListener(v -> {
            if (tvRawBox.getVisibility() == View.GONE) {
                tvRawBox.setVisibility(View.VISIBLE);
                tvViewAlert.setText("Hide alert  ⌃");
            } else {
                tvRawBox.setVisibility(View.GONE);
                tvViewAlert.setText("View alert  ⌄");
            }
        });

        findViewById(R.id.btn_remove_payment).setOnClickListener(v -> {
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
                    .show();
        });
    }
}
