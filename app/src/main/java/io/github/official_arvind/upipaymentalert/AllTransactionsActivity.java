package io.github.official_arvind.upipaymentalert;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.EditText;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import java.util.List;

public class AllTransactionsActivity extends AppCompatActivity {

    private TransactionAdapter adapter;
    private TextView tvTotalCount;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_all_transactions);

        findViewById(R.id.btn_back).setOnClickListener(v -> finish());
        tvTotalCount = findViewById(R.id.tv_total_count);
        EditText etSearch = findViewById(R.id.et_search);
        RecyclerView rvAll = findViewById(R.id.rv_all_transactions);

        adapter = new TransactionAdapter();
        rvAll.setLayoutManager(new LinearLayoutManager(this));
        rvAll.setAdapter(adapter);

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                loadTransactions(s.toString().trim());
            }
            @Override public void afterTextChanged(Editable s) {}
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadTransactions("");
    }

    private void loadTransactions(String query) {
        AppDatabase.dbExecutor.execute(() -> {
            TransactionDao dao = AppDatabase.getInstance(this).transactionDao();
            List<Transaction> list = query.isEmpty()
                    ? dao.getAllConfirmed()
                    : dao.searchTransactions(query);

            runOnUiThread(() -> {
                tvTotalCount.setText(list.size() + " payments");
                adapter.setItems(list);
            });
        });
    }
}
