package com.tnelection.app;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.github.mikephil.charting.charts.HorizontalBarChart;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.components.YAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;
import com.github.mikephil.charting.formatter.ValueFormatter;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private static final long REFRESH_INTERVAL_MS = 60_000L; // 1 minute

    private HorizontalBarChart barChart;
    private RecyclerView recyclerView;
    private PartyResultAdapter adapter;
    private SwipeRefreshLayout swipeRefresh;
    private TextView tvLastUpdated, tvTotalSeats, tvStatusMessage, tvMajorityNote, tvMajorityBanner;
    private View progressBar;
    private Spinner spinnerConstituency;
    private Button btnViewConstituency;
    private LinearLayout layoutTopParties;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private ElectionDataFetcher fetcher;
    private List<PartyResult> currentResults = new ArrayList<>();
    private List<Constituency> constituencies = new ArrayList<>();
    private int selectedConstituencyIndex = 0;

    private final Runnable refreshRunnable = new Runnable() {
        @Override
        public void run() {
            loadData(false);
            handler.postDelayed(this, REFRESH_INTERVAL_MS);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        fetcher = new ElectionDataFetcher(this);

        barChart = findViewById(R.id.barChart);
        recyclerView = findViewById(R.id.recyclerView);
        swipeRefresh = findViewById(R.id.swipeRefresh);
        tvLastUpdated = findViewById(R.id.tvLastUpdated);
        tvTotalSeats = findViewById(R.id.tvTotalSeats);
        tvStatusMessage = findViewById(R.id.tvStatusMessage);
        progressBar = findViewById(R.id.progressBar);
        tvMajorityNote = findViewById(R.id.tvMajorityNote);
        tvMajorityBanner = findViewById(R.id.tvMajorityBanner);
        layoutTopParties = findViewById(R.id.layoutTopParties);
        spinnerConstituency = findViewById(R.id.spinnerConstituency);
        btnViewConstituency = findViewById(R.id.btnViewConstituency);

        setupConstituencySpinner();
        setupBarChart();
        setupRecyclerView();

        swipeRefresh.setOnRefreshListener(() -> loadData(true));
        swipeRefresh.setColorSchemeColors(
                0xFFE52207, 0xFF00843D, 0xFF0066CC, 0xFFFF6600);

        // Initial load
        loadData(true);

        // Schedule auto-refresh
        handler.postDelayed(refreshRunnable, REFRESH_INTERVAL_MS);
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Re-render party cards when returning from ConstituencyActivity
        if (!currentResults.isEmpty()) {
            updateTopSixParties(currentResults);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacks(refreshRunnable);
    }

    private void setupConstituencySpinner() {
        constituencies = TnConstituencies.getAll();

        ArrayAdapter<Constituency> spinnerAdapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, constituencies);
        spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerConstituency.setAdapter(spinnerAdapter);

        spinnerConstituency.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                selectedConstituencyIndex = position;
            }
            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        btnViewConstituency.setOnClickListener(v -> {
            if (constituencies.isEmpty()) return;
            Constituency selected = constituencies.get(selectedConstituencyIndex);
            Intent intent = new Intent(MainActivity.this, ConstituencyActivity.class);
            intent.putExtra(ConstituencyActivity.EXTRA_AC_NUMBER, selected.number);
            intent.putExtra(ConstituencyActivity.EXTRA_AC_NAME, selected.name);
            intent.putExtra(ConstituencyActivity.EXTRA_DISTRICT, selected.district);
            startActivity(intent);
        });
    }

    private void updateTopSixParties(List<PartyResult> results) {
        layoutTopParties.removeAllViews();
        if (results.isEmpty()) return;

        int count = Math.min(6, results.size());
        LayoutInflater inflater = LayoutInflater.from(this);

        // Find the leader's total to compute majority progress
        int leaderTotal = results.get(0).total;

        for (int i = 0; i < count; i++) {
            PartyResult r = results.get(i);
            View card = inflater.inflate(R.layout.item_party_card, layoutTopParties, false);

            TextView tvName    = card.findViewById(R.id.tvCardPartyName);
            TextView tvSeats   = card.findViewById(R.id.tvCardSeats);
            TextView tvWon     = card.findViewById(R.id.tvCardWon);
            TextView tvLeading = card.findViewById(R.id.tvCardLeading);

            tvName.setText(r.partyShortName);
            tvName.setBackgroundColor(r.color);
            tvSeats.setText(String.valueOf(r.total));
            tvSeats.setTextColor(r.color);
            tvWon.setText("Won: " + r.won);
            tvLeading.setText("Lead: " + r.leading);

            layoutTopParties.addView(card);
        }

        // Show majority banner with leader status
        if (leaderTotal > 0) {
            PartyResult leader = results.get(0);
            if (leader.total >= 118) {
                tvMajorityBanner.setText(leader.partyShortName + " has crossed majority (118 seats)");
            } else {
                int needed = 118 - leader.total;
                tvMajorityBanner.setText(leader.partyShortName + " leads  |  needs " + needed + " more for majority");
            }
            tvMajorityBanner.setVisibility(View.VISIBLE);
        }
    }

    private void setupBarChart() {
        barChart.setDrawGridBackground(false);
        barChart.getDescription().setEnabled(false);
        barChart.setDrawBarShadow(false);
        barChart.setHighlightFullBarEnabled(false);
        barChart.getLegend().setEnabled(false);
        barChart.setDrawValueAboveBar(true);
        barChart.setFitBars(true);
        barChart.setExtraRightOffset(20f);

        XAxis xAxis = barChart.getXAxis();
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setDrawGridLines(false);
        xAxis.setGranularity(1f);
        xAxis.setTextSize(12f);

        YAxis left = barChart.getAxisLeft();
        left.setDrawGridLines(true);
        left.setAxisMinimum(0f);

        barChart.getAxisRight().setEnabled(false);
    }

    private void setupRecyclerView() {
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new PartyResultAdapter(currentResults);
        recyclerView.setAdapter(adapter);
    }

    private void loadData(boolean showProgress) {
        if (showProgress) {
            progressBar.setVisibility(View.VISIBLE);
            tvStatusMessage.setVisibility(View.GONE);
        }

        fetcher.fetchResults(new ElectionDataFetcher.Callback() {
            @Override
            public void onSuccess(List<PartyResult> results, int totalSeats, String lastUpdated) {
                runOnUiThread(() -> {
                    currentResults = results;
                    updateUI(results, totalSeats, lastUpdated);
                    progressBar.setVisibility(View.GONE);
                    swipeRefresh.setRefreshing(false);
                    tvStatusMessage.setVisibility(View.GONE);
                });
            }

            @Override
            public void onError(String error) {
                runOnUiThread(() -> {
                    progressBar.setVisibility(View.GONE);
                    swipeRefresh.setRefreshing(false);
                    tvStatusMessage.setText(error);
                    tvStatusMessage.setVisibility(View.VISIBLE);
                    tvLastUpdated.setText("Last attempt: " +
                            android.text.format.DateFormat.getTimeFormat(
                                    MainActivity.this).format(new java.util.Date()));
                    if (!currentResults.isEmpty()) {
                        Toast.makeText(MainActivity.this,
                                "Using cached data. " + error, Toast.LENGTH_LONG).show();
                    }
                });
            }
        });
    }

    private void updateUI(List<PartyResult> results, int totalSeats, String lastUpdated) {
        // Update summary header
        tvTotalSeats.setText("Total Seats Counted: " + totalSeats + " / 234");
        tvLastUpdated.setText("Updated: " + lastUpdated + "  •  Auto-refresh: 1 min");

        // Update bar chart
        updateBarChart(results);

        // Update top 6 party summary cards
        updateTopSixParties(results);

        // Show majority note once data is available
        tvMajorityNote.setVisibility(View.VISIBLE);

        // Update list
        adapter.updateData(results);
    }

    private void updateBarChart(List<PartyResult> results) {
        // Show top 8 parties in chart
        int maxParties = Math.min(results.size(), 8);
        List<BarEntry> entries = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        List<Integer> colors = new ArrayList<>();

        for (int i = 0; i < maxParties; i++) {
            PartyResult r = results.get(i);
            entries.add(new BarEntry(i, r.total));
            labels.add(r.partyShortName);
            colors.add(r.color);
        }

        if (entries.isEmpty()) {
            barChart.setVisibility(View.GONE);
            return;
        }
        barChart.setVisibility(View.VISIBLE);

        BarDataSet dataSet = new BarDataSet(entries, "Seats");
        dataSet.setColors(colors);
        dataSet.setValueTextSize(11f);
        dataSet.setValueFormatter(new ValueFormatter() {
            @Override
            public String getBarLabel(BarEntry barEntry) {
                return String.valueOf((int) barEntry.getY());
            }
        });

        BarData barData = new BarData(dataSet);
        barData.setBarWidth(0.6f);
        barChart.setData(barData);

        XAxis xAxis = barChart.getXAxis();
        xAxis.setValueFormatter(new IndexAxisValueFormatter(labels));
        xAxis.setLabelCount(maxParties);

        // Majority line at 118 (half of 234 + 1)
        com.github.mikephil.charting.components.LimitLine majorityLine =
                new com.github.mikephil.charting.components.LimitLine(118f, "Majority (118)");
        majorityLine.setLineColor(0xFFFF0000);
        majorityLine.setLineWidth(1.5f);
        majorityLine.setTextColor(0xFFFF0000);
        majorityLine.setTextSize(10f);
        barChart.getAxisLeft().removeAllLimitLines();
        barChart.getAxisLeft().addLimitLine(majorityLine);

        barChart.invalidate();
        barChart.animateY(500);
    }
}
