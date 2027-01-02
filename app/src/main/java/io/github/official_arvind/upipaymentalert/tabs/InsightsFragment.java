package io.github.official_arvind.upipaymentalert.tabs;
import io.github.official_arvind.upipaymentalert.R;
import io.github.official_arvind.upipaymentalert.db.AppDatabase;
import io.github.official_arvind.upipaymentalert.db.Transaction;
import io.github.official_arvind.upipaymentalert.db.TransactionDao;

import android.content.Context;
import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.charts.PieChart;
import com.github.mikephil.charting.components.MarkerView;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;
import com.github.mikephil.charting.data.PieData;
import com.github.mikephil.charting.data.PieDataSet;
import com.github.mikephil.charting.data.PieEntry;
import com.github.mikephil.charting.highlight.Highlight;
import com.github.mikephil.charting.utils.MPPointF;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class InsightsFragment extends Fragment {

    private LineChart lineChart;
    private PieChart donutChart;
    private View containerLine, containerDonut;
    private TextView tvChartTotal, tvChartSubtitle, tvChartCount;
    private TextView tvCreditAmt, tvCreditPct, tvDebitAmt, tvDebitPct;
    private TextView pillDaily, pillWeekly, pillMonthly, pillYearly;
    private String selectedPeriod = "Monthly";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_insights, container, false);

        TextView tabChart = v.findViewById(R.id.tab_chart);
        TextView tabCreditDebit = v.findViewById(R.id.tab_credit_debit);
        containerLine = v.findViewById(R.id.container_line_chart);
        containerDonut = v.findViewById(R.id.container_donut_chart);
        lineChart = v.findViewById(R.id.line_chart);
        donutChart = v.findViewById(R.id.donut_chart);

        tvChartTotal = v.findViewById(R.id.tv_chart_total);
        tvChartSubtitle = v.findViewById(R.id.tv_chart_subtitle);
        tvChartCount = v.findViewById(R.id.tv_chart_count);
        tvCreditAmt = v.findViewById(R.id.tv_credit_amount);
        tvCreditPct = v.findViewById(R.id.tv_credit_pct);
        tvDebitAmt = v.findViewById(R.id.tv_debit_amount);
        tvDebitPct = v.findViewById(R.id.tv_debit_pct);

        pillDaily = v.findViewById(R.id.pill_daily);
        pillWeekly = v.findViewById(R.id.pill_weekly);
        pillMonthly = v.findViewById(R.id.pill_monthly);
        pillYearly = v.findViewById(R.id.pill_yearly);

        tabChart.setOnClickListener(view -> {
            tabChart.setBackgroundResource(R.drawable.bg_pill_active);
            tabChart.setTextColor(requireContext().getColor(R.color.text_primary));
            tabCreditDebit.setBackground(null);
            tabCreditDebit.setTextColor(requireContext().getColor(R.color.text_secondary));
            containerLine.setVisibility(View.VISIBLE);
            containerDonut.setVisibility(View.GONE);
        });

        tabCreditDebit.setOnClickListener(view -> {
            tabCreditDebit.setBackgroundResource(R.drawable.bg_pill_active);
            tabCreditDebit.setTextColor(requireContext().getColor(R.color.text_primary));
            tabChart.setBackground(null);
            tabChart.setTextColor(requireContext().getColor(R.color.text_secondary));
            containerLine.setVisibility(View.GONE);
            containerDonut.setVisibility(View.VISIBLE);
        });

        pillDaily.setOnClickListener(view -> selectPeriod("Daily", pillDaily));
        pillWeekly.setOnClickListener(view -> selectPeriod("Weekly", pillWeekly));
        pillMonthly.setOnClickListener(view -> selectPeriod("Monthly", pillMonthly));
        pillYearly.setOnClickListener(view -> selectPeriod("Yearly", pillYearly));

        return v;
    }

    @Override
    public void onResume() {
        super.onResume();
        loadInsightsData();
    }

    private void selectPeriod(String period, TextView activePill) {
        selectedPeriod = period;
        TextView[] all = {pillDaily, pillWeekly, pillMonthly, pillYearly};
        for (TextView p : all) {
            p.setBackgroundResource(R.drawable.bg_glass_card);
            p.setTextColor(requireContext().getColor(R.color.text_secondary));
        }
        activePill.setBackgroundResource(R.drawable.bg_pill_active);
        activePill.setTextColor(requireContext().getColor(R.color.text_primary));
        loadInsightsData();
    }

    private long getSinceTimestamp() {
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        if (selectedPeriod.equals("Daily")) return cal.getTimeInMillis();
        if (selectedPeriod.equals("Weekly")) return cal.getTimeInMillis() - (6L * 24 * 60 * 60 * 1000);
        if (selectedPeriod.equals("Yearly")) {
            cal.set(Calendar.DAY_OF_YEAR, 1);
            return cal.getTimeInMillis();
        }
        cal.set(Calendar.DAY_OF_MONTH, 1);
        return cal.getTimeInMillis();
    }

    private void loadInsightsData() {
        long since = getSinceTimestamp();
        AppDatabase.dbExecutor.execute(() -> {
            TransactionDao dao = AppDatabase.getInstance(requireContext()).transactionDao();
            double credit = dao.getTotalSince("CREDIT", since);
            double debit = dao.getTotalSince("DEBIT", since);
            int creditCount = dao.getCountSince("CREDIT", since);
            List<Transaction> allTx = dao.getAllConfirmed();

            List<Entry> entries = new ArrayList<>();
            int idx = 1;
            for (int i = allTx.size() - 1; i >= 0; i--) {
                Transaction tx = allTx.get(i);
                if (tx.timestamp >= since && "CREDIT".equalsIgnoreCase(tx.type)) {
                    entries.add(new Entry(idx++, (float) tx.amount));
                }
            }
            if (entries.isEmpty()) entries.add(new Entry(1, 0f));

            if (getActivity() != null) {
                getActivity().runOnUiThread(() -> {
                    tvChartTotal.setText(String.format(Locale.getDefault(), "₹%,.2f", credit));
                    tvChartSubtitle.setText("Total received · " + selectedPeriod);
                    tvChartCount.setText(creditCount + (creditCount == 1 ? " payment" : " payments"));

                    updateLineChart(entries);
                    updateDonutChart((float) credit, (float) debit);
                });
            }
        });
    }

    private void updateLineChart(List<Entry> entries) {
        LineDataSet dataSet = new LineDataSet(entries, "");
        dataSet.setMode(LineDataSet.Mode.HORIZONTAL_BEZIER);
        dataSet.setColor(Color.parseColor("#E028A8"));
        dataSet.setLineWidth(3f);
        dataSet.setDrawCircles(true);
        dataSet.setCircleColor(Color.WHITE);
        dataSet.setDrawValues(false);

        lineChart.setData(new LineData(dataSet));
        lineChart.getDescription().setEnabled(false);
        lineChart.getLegend().setEnabled(false);
        lineChart.getAxisRight().setEnabled(false);
        lineChart.getAxisLeft().setTextColor(Color.parseColor("#9E9AB8"));
        lineChart.getAxisLeft().setGridColor(Color.parseColor("#18FFFFFF"));
        lineChart.getAxisLeft().setDrawAxisLine(false);

        XAxis xAxis = lineChart.getXAxis();
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setTextColor(Color.parseColor("#9E9AB8"));
        xAxis.setDrawGridLines(false);
        xAxis.setDrawAxisLine(false);

        lineChart.setMarker(new CustomMarkerView(requireContext(), R.layout.view_chart_marker));
        lineChart.invalidate();
    }

    private void updateDonutChart(float credit, float debit) {
        float total = credit + debit;
        int creditPct = total > 0 ? Math.round((credit / total) * 100) : 0;
        int debitPct = total > 0 ? 100 - creditPct : 0;

        tvCreditAmt.setText(String.format(Locale.getDefault(), "₹%,.0f", credit));
        tvCreditPct.setText(creditPct + "%");
        tvDebitAmt.setText(String.format(Locale.getDefault(), "₹%,.0f", debit));
        tvDebitPct.setText(debitPct + "%");

        List<PieEntry> entries = new ArrayList<>();
        if (total == 0) {
            entries.add(new PieEntry(1f, "Empty"));
        } else {
            entries.add(new PieEntry(credit, "Credit"));
            entries.add(new PieEntry(debit, "Debit"));
        }

        PieDataSet dataSet = new PieDataSet(entries, "");
        if (total == 0) {
            dataSet.setColors(Color.parseColor("#33FFFFFF"));
        } else {
            dataSet.setColors(Color.parseColor("#2EE59D"), Color.parseColor("#FF6B6B"));
        }
        dataSet.setDrawValues(false);
        dataSet.setSliceSpace(3f);

        donutChart.setData(new PieData(dataSet));
        donutChart.setDrawEntryLabels(false);
        donutChart.getDescription().setEnabled(false);
        donutChart.getLegend().setEnabled(false);
        donutChart.setHoleColor(Color.TRANSPARENT);
        donutChart.setHoleRadius(76f);
        donutChart.setCenterText(String.format(Locale.getDefault(), "₹%,.0f\n%s", total, selectedPeriod.toUpperCase()));
        donutChart.setCenterTextColor(Color.WHITE);
        donutChart.setCenterTextSize(18f);
        donutChart.invalidate();
    }

    private static class CustomMarkerView extends MarkerView {
        private final TextView tvAmount, tvDate;

        public CustomMarkerView(Context context, int layoutResource) {
            super(context, layoutResource);
            tvAmount = findViewById(R.id.tv_marker_amount);
            tvDate = findViewById(R.id.tv_marker_date);
        }

        @Override
        public void refreshContent(Entry e, Highlight highlight) {
            tvAmount.setText(String.format(Locale.getDefault(), "₹%,.2f", e.getY()));
            tvDate.setText("#" + (int) e.getX());
            super.refreshContent(e, highlight);
        }

        @Override
        public MPPointF getOffset() {
            return new MPPointF(-(getWidth() / 2f), -getHeight() - 16);
        }
    }
}