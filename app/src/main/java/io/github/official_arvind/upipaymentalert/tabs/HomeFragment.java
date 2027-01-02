package io.github.official_arvind.upipaymentalert.tabs;
import io.github.official_arvind.upipaymentalert.R;
import io.github.official_arvind.upipaymentalert.activities.AllTransactionsActivity;
import io.github.official_arvind.upipaymentalert.adapter.TransactionAdapter;
import io.github.official_arvind.upipaymentalert.db.AppDatabase;
import io.github.official_arvind.upipaymentalert.db.Transaction;
import io.github.official_arvind.upipaymentalert.db.TransactionDao;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.PopupMenu;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class HomeFragment extends Fragment {

    private boolean isBalanceVisible = false;
    private double availableBalance = 0.0;
    private String currentFilter = "ALL"; // ALL, CREDIT, DEBIT
    private List<Transaction> allTodayList = new ArrayList<>();

    private TransactionAdapter adapter;
    private TextView tvUserName, tvBalance, tvWeekTotal, tvWeekCount, tvMonthTotal, tvMonthCount, tvTodayHeader, btnFilterAll;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_home, container, false);

        TextView tvGreeting = v.findViewById(R.id.tv_greeting);
        tvUserName = v.findViewById(R.id.tv_user_name);
        btnFilterAll = v.findViewById(R.id.btn_filter_all);
        tvBalance = v.findViewById(R.id.tv_balance_amount);
        tvWeekTotal = v.findViewById(R.id.tv_week_total);
        tvWeekCount = v.findViewById(R.id.tv_week_count);
        tvMonthTotal = v.findViewById(R.id.tv_month_total);
        tvMonthCount = v.findViewById(R.id.tv_month_count);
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
            tvBalance.setText(isBalanceVisible ? String.format(Locale.getDefault(), "₹%,.0f", availableBalance) : "••••");
        });

        btnFilterAll.setOnClickListener(view -> {
            PopupMenu menu = new PopupMenu(requireContext(), btnFilterAll);
            menu.getMenu().add("All");
            menu.getMenu().add("Received");
            menu.getMenu().add("Spent");
            menu.setOnMenuItemClickListener(item -> {
                String title = item.getTitle().toString();
                btnFilterAll.setText(title + "  ⌄");
                if (title.equals("Received")) currentFilter = "CREDIT";
                else if (title.equals("Spent")) currentFilter = "DEBIT";
                else currentFilter = "ALL";
                applyFilter();
                return true;
            });
            menu.show();
        });

        btnViewAll.setOnClickListener(view ->
            startActivity(new Intent(requireContext(), AllTransactionsActivity.class))
        );

        return v;
    }

    @Override
    public void onResume() {
        super.onResume();
        String savedName = requireContext().getSharedPreferences("upi_prefs", Context.MODE_PRIVATE)
                .getString("merchant_name", "Bikram");
        tvUserName.setText(savedName);

        AppDatabase.dbExecutor.execute(() -> {
            TransactionDao dao = AppDatabase.getInstance(requireContext()).transactionDao();

            Calendar cal = Calendar.getInstance();
            cal.set(Calendar.HOUR_OF_DAY, 0);
            cal.set(Calendar.MINUTE, 0);
            cal.set(Calendar.SECOND, 0);
            cal.set(Calendar.MILLISECOND, 0);
            long startOfToday = cal.getTimeInMillis();

            long startOfWeek = startOfToday - (6L * 24 * 60 * 60 * 1000);

            Calendar monthCal = Calendar.getInstance();
            monthCal.set(Calendar.DAY_OF_MONTH, 1);
            monthCal.set(Calendar.HOUR_OF_DAY, 0);
            monthCal.set(Calendar.MINUTE, 0);
            monthCal.set(Calendar.SECOND, 0);
            long startOfMonth = monthCal.getTimeInMillis();

            double netBalance = dao.getNetBalance();
            double weekTotal = dao.getTotalSince("CREDIT", startOfWeek);
            int weekCount = dao.getCountSince("CREDIT", startOfWeek);
            double monthTotal = dao.getTotalSince("CREDIT", startOfMonth);
            int monthCount = dao.getCountSince("CREDIT", startOfMonth);
            List<Transaction> todayList = dao.getTodayTransactions(startOfToday);

            if (getActivity() != null) {
                getActivity().runOnUiThread(() -> {
                    availableBalance = netBalance;
                    if (isBalanceVisible) {
                        tvBalance.setText(String.format(Locale.getDefault(), "₹%,.0f", availableBalance));
                    }
                    tvWeekTotal.setText(String.format(Locale.getDefault(), "₹%,.0f", weekTotal));
                    tvWeekCount.setText(weekCount + (weekCount == 1 ? " payment" : " payments"));
                    tvMonthTotal.setText(String.format(Locale.getDefault(), "₹%,.0f", monthTotal));
                    tvMonthCount.setText(monthCount + (monthCount == 1 ? " payment" : " payments"));

                    allTodayList = todayList;
                    applyFilter();
                });
            }
        });
    }

    private void applyFilter() {
        List<Transaction> filtered = new ArrayList<>();
        for (Transaction tx : allTodayList) {
            if (currentFilter.equals("ALL") || currentFilter.equalsIgnoreCase(tx.type)) {
                filtered.add(tx);
            }
        }
        tvTodayHeader.setText("Today (" + filtered.size() + ")");
        adapter.setItems(filtered);
    }

    private String getGreeting() {
        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        if (hour < 12) return "Good morning";
        if (hour < 17) return "Good afternoon";
        return "Good evening";
    }
}