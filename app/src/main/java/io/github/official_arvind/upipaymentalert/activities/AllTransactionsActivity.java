package io.github.official_arvind.upipaymentalert.activities;
import io.github.official_arvind.upipaymentalert.R;
import io.github.official_arvind.upipaymentalert.adapter.TransactionAdapter;
import io.github.official_arvind.upipaymentalert.db.AppDatabase;
import io.github.official_arvind.upipaymentalert.db.Transaction;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.EditText;
import android.widget.PopupMenu;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class AllTransactionsActivity extends AppCompatActivity {

    private TransactionAdapter adapter;
    private TextView tvTotalCount, btnFilterType, btnFilterApp, btnFilterWhen;

    private List<Transaction> allTransactions = new ArrayList<>();
    private String searchQuery = "";
    private String selectedType = "ALL"; // ALL, CREDIT, DEBIT
    private String selectedApp = "ALL";
    private String selectedWhen = "ALL"; // ALL, TODAY, WEEK, MONTH

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_all_transactions);

        findViewById(R.id.btn_back).setOnClickListener(v -> finish());
        tvTotalCount = findViewById(R.id.tv_total_count);
        EditText etSearch = findViewById(R.id.et_search);
        RecyclerView rvAll = findViewById(R.id.rv_all_transactions);

        btnFilterType = findViewById(R.id.btn_filter_type);
        btnFilterApp = findViewById(R.id.btn_filter_app);
        btnFilterWhen = findViewById(R.id.btn_filter_when);

        adapter = new TransactionAdapter();
        rvAll.setLayoutManager(new LinearLayoutManager(this));
        rvAll.setAdapter(adapter);

        // Search
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                searchQuery = s.toString().trim().toLowerCase(Locale.getDefault());
                applyFilters();
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        // 1. Type Filter
        if (btnFilterType != null) {
            btnFilterType.setOnClickListener(v -> {
                PopupMenu menu = new PopupMenu(this, btnFilterType);
                menu.getMenu().add("All Types");
                menu.getMenu().add("Received (Credit)");
                menu.getMenu().add("Spent (Debit)");
                menu.setOnMenuItemClickListener(item -> {
                    String title = item.getTitle().toString();
                    if (title.startsWith("Received")) {
                        selectedType = "CREDIT";
                        btnFilterType.setText("Received  ⌄");
                    } else if (title.startsWith("Spent")) {
                        selectedType = "DEBIT";
                        btnFilterType.setText("Spent  ⌄");
                    } else {
                        selectedType = "ALL";
                        btnFilterType.setText("Type  ⌄");
                    }
                    applyFilters();
                    return true;
                });
                menu.show();
            });
        }

        // 2. UPI App Filter (dynamically lists apps from your history)
        if (btnFilterApp != null) {
            btnFilterApp.setOnClickListener(v -> {
                PopupMenu menu = new PopupMenu(this, btnFilterApp);
                menu.getMenu().add("All UPI Apps");

                Set<String> apps = new LinkedHashSet<>();
                for (Transaction tx : allTransactions) {
                    if (tx.sourceApp != null && !tx.sourceApp.trim().isEmpty()) {
                        apps.add(tx.sourceApp.trim());
                    }
                }
                for (String app : apps) {
                    menu.getMenu().add(app);
                }

                menu.setOnMenuItemClickListener(item -> {
                    String title = item.getTitle().toString();
                    if (title.equals("All UPI Apps")) {
                        selectedApp = "ALL";
                        btnFilterApp.setText("All UPI Apps  ⌄");
                    } else {
                        selectedApp = title;
                        btnFilterApp.setText(title + "  ⌄");
                    }
                    applyFilters();
                    return true;
                });
                menu.show();
            });
        }

        // 3. When Filter
        if (btnFilterWhen != null) {
            btnFilterWhen.setOnClickListener(v -> {
                PopupMenu menu = new PopupMenu(this, btnFilterWhen);
                menu.getMenu().add("All Time");
                menu.getMenu().add("Today");
                menu.getMenu().add("This Week");
                menu.getMenu().add("This Month");
                menu.setOnMenuItemClickListener(item -> {
                    String title = item.getTitle().toString();
                    if (title.equals("Today")) {
                        selectedWhen = "TODAY";
                        btnFilterWhen.setText("Today  ⌄");
                    } else if (title.equals("This Week")) {
                        selectedWhen = "WEEK";
                        btnFilterWhen.setText("This Week  ⌄");
                    } else if (title.equals("This Month")) {
                        selectedWhen = "MONTH";
                        btnFilterWhen.setText("This Month  ⌄");
                    } else {
                        selectedWhen = "ALL";
                        btnFilterWhen.setText("When  ⌄");
                    }
                    applyFilters();
                    return true;
                });
                menu.show();
            });
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        AppDatabase.dbExecutor.execute(() -> {
            List<Transaction> list = AppDatabase.getInstance(this).transactionDao().getAllConfirmed();
            runOnUiThread(() -> {
                allTransactions = list != null ? list : new ArrayList<>();
                applyFilters();
            });
        });
    }

    private long getCutoffTimestamp() {
        if (selectedWhen.equals("ALL")) return 0L;
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        if (selectedWhen.equals("TODAY")) return cal.getTimeInMillis();
        if (selectedWhen.equals("WEEK")) return cal.getTimeInMillis() - (6L * 24 * 60 * 60 * 1000);
        cal.set(Calendar.DAY_OF_MONTH, 1);
        return cal.getTimeInMillis();
    }

    private void applyFilters() {
        long cutoff = getCutoffTimestamp();
        List<Transaction> filtered = new ArrayList<>();

        for (Transaction tx : allTransactions) {
            if (!selectedType.equals("ALL") && !selectedType.equalsIgnoreCase(tx.type)) continue;
            if (!selectedApp.equals("ALL") && (tx.sourceApp == null || !selectedApp.equalsIgnoreCase(tx.sourceApp))) continue;
            if (cutoff > 0 && tx.timestamp < cutoff) continue;

            if (!searchQuery.isEmpty()) {
                String sender = tx.senderOrPayee != null ? tx.senderOrPayee.toLowerCase(Locale.getDefault()) : "";
                String app = tx.sourceApp != null ? tx.sourceApp.toLowerCase(Locale.getDefault()) : "";
                String amt = String.valueOf(tx.amount);
                if (!sender.contains(searchQuery) && !app.contains(searchQuery) && !amt.contains(searchQuery)) {
                    continue;
                }
            }
            filtered.add(tx);
        }

        tvTotalCount.setText(filtered.size() + (filtered.size() == 1 ? " payment" : " payments"));
        adapter.setItems(filtered);
    }
}
