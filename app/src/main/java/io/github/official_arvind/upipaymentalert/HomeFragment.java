package io.github.official_arvind.upipaymentalert;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import java.util.Calendar;
import java.util.List;

public class HomeFragment extends Fragment {

    private boolean isBalanceVisible = false;
    private double availableBalance = 0.0;
    private TransactionAdapter adapter;
    private TextView tvBalance, tvTodayHeader;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_home, container, false);

        TextView tvGreeting = v.findViewById(R.id.tv_greeting);
        tvBalance = v.findViewById(R.id.tv_balance_amount);
        tvTodayHeader = v.findViewById(R.id.tv_today_header);
        TextView btnToggle = v.findViewById(R.id.btn_toggle_balance);
        TextView btnViewAll = v.findViewById(R.id.btn_view_all);
        RecyclerView rvToday = v.findViewById(R.id.rv_today_transactions);

        tvGreeting.setText(getGreeting());

        adapter = new TransactionAdapter();
        rvToday.setLayoutManager(new LinearLayoutManager(getContext()));
        rvToday.setAdapter(adapter);

        btnToggle.setOnClickListener(view -> {
            isBalanceVisible = !isBalanceVisible;
            if (isBalanceVisible) {
                tvBalance.setText(String.format("₹%,.0f", availableBalance));
            } else {
                tvBalance.setText("••••");
            }
        });

        btnViewAll.setOnClickListener(view ->
            startActivity(new Intent(requireContext(), AllTransactionsActivity.class))
        );

        return v;
    }

    @Override
    public void onResume() {
        super.onResume();
        AppDatabase.dbExecutor.execute(() -> {
            TransactionDao dao = AppDatabase.getInstance(requireContext()).transactionDao();

            Calendar cal = Calendar.getInstance();
            cal.set(Calendar.HOUR_OF_DAY, 0);
            cal.set(Calendar.MINUTE, 0);
            cal.set(Calendar.SECOND, 0);
            long startOfToday = cal.getTimeInMillis();

            double netBalance = dao.getNetBalance();
            List<Transaction> todayList = dao.getTodayTransactions(startOfToday);

            if (getActivity() != null) {
                getActivity().runOnUiThread(() -> {
                    availableBalance = netBalance;
                    if (isBalanceVisible) {
                        tvBalance.setText(String.format("₹%,.0f", availableBalance));
                    }
                    tvTodayHeader.setText("Today (" + todayList.size() + ")");
                    adapter.setItems(todayList);
                });
            }
        });
    }

    private String getGreeting() {
        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        if (hour < 12) return "Good morning";
        if (hour < 17) return "Good afternoon";
        return "Good evening";
    }
}
