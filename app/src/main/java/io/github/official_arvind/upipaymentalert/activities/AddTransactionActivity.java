package io.github.official_arvind.upipaymentalert.activities;
import io.github.official_arvind.upipaymentalert.R;
import io.github.official_arvind.upipaymentalert.db.AppDatabase;
import io.github.official_arvind.upipaymentalert.db.Transaction;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

public class AddTransactionActivity extends AppCompatActivity {

    private String selectedType = "DEBIT";
    private long selectedTimestamp = System.currentTimeMillis();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_transaction);

        TextView btnBack = findViewById(R.id.btn_back);
        TextView tabSpent = findViewById(R.id.tab_spent);
        TextView tabReceived = findViewById(R.id.tab_received);
        TextView tvPartyLabel = findViewById(R.id.tv_party_label);
        EditText etAmount = findViewById(R.id.et_amount);
        EditText etParty = findViewById(R.id.et_party);
        TextView btnPickDate = findViewById(R.id.btn_pick_date);
        TextView btnSubmit = findViewById(R.id.btn_submit_transaction);

        btnBack.setOnClickListener(v -> finish());

        tabSpent.setOnClickListener(v -> {
            selectedType = "DEBIT";
            tabSpent.setBackgroundResource(R.drawable.bg_pill_active);
            tabSpent.setTextColor(getColor(R.color.text_primary));
            tabReceived.setBackground(null);
            tabReceived.setTextColor(getColor(R.color.text_secondary));
            tvPartyLabel.setText("Paid to");
            etParty.setHint("e.g. Swiggy");
        });

        tabReceived.setOnClickListener(v -> {
            selectedType = "CREDIT";
            tabReceived.setBackgroundResource(R.drawable.bg_pill_active);
            tabReceived.setTextColor(getColor(R.color.text_primary));
            tabSpent.setBackground(null);
            tabSpent.setTextColor(getColor(R.color.text_secondary));
            tvPartyLabel.setText("Received from");
            etParty.setHint("e.g. Rahul");
        });

        btnPickDate.setOnClickListener(v -> {
            Calendar cal = Calendar.getInstance();
            new DatePickerDialog(this, (view, y, m, d) -> {
                cal.set(y, m, d);
                selectedTimestamp = cal.getTimeInMillis();
                String formatted = new SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(cal.getTime());
                btnPickDate.setText(formatted);
            }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show();
        });

        btnSubmit.setOnClickListener(v -> {
            String amtText = etAmount.getText().toString().trim();
            if (amtText.isEmpty()) {
                Toast.makeText(this, "Enter an amount", Toast.LENGTH_SHORT).show();
                return;
            }
            double amount = Double.parseDouble(amtText);
            String party = etParty.getText().toString().trim();
            if (party.isEmpty()) party = selectedType.equals("CREDIT") ? "Received" : "UPI";

            Transaction tx = new Transaction();
            tx.amount = amount;
            tx.type = selectedType;
            tx.senderOrPayee = party;
            tx.sourceApp = "Manual";
            tx.accountName = "Main Account";
            tx.status = "CONFIRMED";
            tx.timestamp = selectedTimestamp;

            AppDatabase.dbExecutor.execute(() -> {
                AppDatabase.getInstance(this).transactionDao().insert(tx);
                runOnUiThread(() -> {
                    Toast.makeText(this, "Transaction added", Toast.LENGTH_SHORT).show();
                    finish();
                });
            });
        });
    }
}
