package io.github.official_arvind.upipaymentalert;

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

public class HomeFragment extends Fragment {

    private boolean isBalanceVisible = false;
    private double availableBalance = 17314.0; // Connect to your Room DB sum

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_home, container, false);

        TextView tvGreeting = v.findViewById(R.id.tv_greeting);
        TextView tvBalance = v.findViewById(R.id.tv_balance_amount);
        TextView btnToggle = v.findViewById(R.id.btn_toggle_balance);
        RecyclerView rvToday = v.findViewById(R.id.rv_today_transactions);

        tvGreeting.setText(getGreeting());
        rvToday.setLayoutManager(new LinearLayoutManager(getContext()));

        btnToggle.setOnClickListener(view -> {
            isBalanceVisible = !isBalanceVisible;
            if (isBalanceVisible) {
                tvBalance.setText(String.format("₹%,.0f", availableBalance));
            } else {
                tvBalance.setText("••••");
            }
        });

        return v;
    }

    private String getGreeting() {
        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        if (hour < 12) return "Good morning";
        if (hour < 17) return "Good afternoon";
        return "Good evening";
    }
}
