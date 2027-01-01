package io.github.official_arvind.upipaymentalert;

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
import java.util.List;

public class InsightsFragment extends Fragment {

    private LineChart lineChart;
    private PieChart donutChart;
    private View containerLine, containerDonut;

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

        setupLineChart();
        setupDonutChart(32234f, 5000f); // Replace with Room DB sums

        return v;
    }

    private void setupLineChart() {
        List<Entry> entries = new ArrayList<>();
        entries.add(new Entry(1, 0));
        entries.add(new Entry(14, 0));
        entries.add(new Entry(19, 26500));
        entries.add(new Entry(21, 0));
        entries.add(new Entry(28, 4757));
        entries.add(new Entry(30, 0));

        LineDataSet dataSet = new LineDataSet(entries, "");
        dataSet.setMode(LineDataSet.Mode.HORIZONTAL_BEZIER);
        dataSet.setColor(Color.parseColor("#E028A8"));
        dataSet.setLineWidth(3f);
        dataSet.setDrawCircles(false);
        dataSet.setDrawValues(false);
        dataSet.setHighLightColor(Color.parseColor("#55FFFFFF"));
        dataSet.setDrawHorizontalHighlightIndicator(false);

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

    private void setupDonutChart(float credit, float debit) {
        List<PieEntry> entries = new ArrayList<>();
        entries.add(new PieEntry(credit, "Credit"));
        entries.add(new PieEntry(debit, "Debit"));

        PieDataSet dataSet = new PieDataSet(entries, "");
        dataSet.setColors(Color.parseColor("#2EE59D"), Color.parseColor("#FF6B6B"));
        dataSet.setDrawValues(false);
        dataSet.setSliceSpace(3f);

        donutChart.setData(new PieData(dataSet));
        donutChart.setUsePercentValues(true);
        donutChart.setDrawEntryLabels(false);
        donutChart.getDescription().setEnabled(false);
        donutChart.getLegend().setEnabled(false);
        donutChart.setHoleColor(Color.TRANSPARENT);
        donutChart.setHoleRadius(76f);
        donutChart.setTransparentCircleRadius(0f);

        float total = credit + debit;
        donutChart.setCenterText(String.format("₹%,.0f\nNOVEMBER 2026", total));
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
            tvAmount.setText(String.format("₹%,.2f", e.getY()));
            tvDate.setText(String.format("%02d Nov", (int) e.getX()));
            super.refreshContent(e, highlight);
        }

        @Override
        public MPPointF getOffset() {
            return new MPPointF(-(getWidth() / 2f), -getHeight() - 16);
        }
    }
}
