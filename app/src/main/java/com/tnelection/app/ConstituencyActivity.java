package com.tnelection.app;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.List;

public class ConstituencyActivity extends AppCompatActivity {

    public static final String EXTRA_AC_NUMBER = "ac_number";
    public static final String EXTRA_AC_NAME   = "ac_name";
    public static final String EXTRA_DISTRICT  = "district";

    private static final long REFRESH_INTERVAL_MS = 60_000L;

    private TextView tvConstName, tvDistrict, tvLastUpdated, tvStatus, tvLeadingCandidate;
    private View progressBar;

    // Card 1
    private LinearLayout card1, stripe1;
    private TextView tvName1, tvPartyFull1, tvPartyShort1, tvVotes1, tvWonBadge1;
    // Card 2
    private LinearLayout card2, stripe2;
    private TextView tvName2, tvPartyFull2, tvPartyShort2, tvVotes2, tvWonBadge2;
    // Card 3
    private LinearLayout card3, stripe3;
    private TextView tvName3, tvPartyFull3, tvPartyShort3, tvVotes3, tvWonBadge3;

    private Constituency constituency;
    private ElectionDataFetcher fetcher;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private List<CandidateResult> currentCandidates = new ArrayList<>();

    private final Runnable refreshRunnable = new Runnable() {
        @Override
        public void run() {
            loadData();
            handler.postDelayed(this, REFRESH_INTERVAL_MS);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_constituency);

        androidx.appcompat.widget.Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Constituency Results");
        }

        fetcher = new ElectionDataFetcher(this);

        tvConstName        = findViewById(R.id.tvConstName);
        tvDistrict         = findViewById(R.id.tvDistrict);
        tvLastUpdated      = findViewById(R.id.tvLastUpdated);
        tvStatus           = findViewById(R.id.tvStatus);
        tvLeadingCandidate = findViewById(R.id.tvLeadingCandidate);
        progressBar        = findViewById(R.id.progressBar);

        card1 = findViewById(R.id.card1);  stripe1 = findViewById(R.id.stripe1);
        tvName1 = findViewById(R.id.tvName1); tvPartyFull1 = findViewById(R.id.tvPartyFull1);
        tvPartyShort1 = findViewById(R.id.tvPartyShort1); tvVotes1 = findViewById(R.id.tvVotes1);
        tvWonBadge1 = findViewById(R.id.tvWonBadge1);

        card2 = findViewById(R.id.card2);  stripe2 = findViewById(R.id.stripe2);
        tvName2 = findViewById(R.id.tvName2); tvPartyFull2 = findViewById(R.id.tvPartyFull2);
        tvPartyShort2 = findViewById(R.id.tvPartyShort2); tvVotes2 = findViewById(R.id.tvVotes2);
        tvWonBadge2 = findViewById(R.id.tvWonBadge2);

        card3 = findViewById(R.id.card3);  stripe3 = findViewById(R.id.stripe3);
        tvName3 = findViewById(R.id.tvName3); tvPartyFull3 = findViewById(R.id.tvPartyFull3);
        tvPartyShort3 = findViewById(R.id.tvPartyShort3); tvVotes3 = findViewById(R.id.tvVotes3);
        tvWonBadge3 = findViewById(R.id.tvWonBadge3);

        int acNumber = getIntent().getIntExtra(EXTRA_AC_NUMBER, 1);
        String acName = getIntent().getStringExtra(EXTRA_AC_NAME);
        String district = getIntent().getStringExtra(EXTRA_DISTRICT);
        constituency = new Constituency(acNumber,
                acName != null ? acName : "",
                district != null ? district : "");

        tvConstName.setText(constituency.number + ". " + constituency.name);
        tvDistrict.setText(constituency.district + " District");

        loadData();
        handler.postDelayed(refreshRunnable, REFRESH_INTERVAL_MS);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacks(refreshRunnable);
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_constituency, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();
        if (id == android.R.id.home) {
            finish();
            return true;
        } else if (id == R.id.action_home) {
            Intent intent = new Intent(this, MainActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void loadData() {
        progressBar.setVisibility(View.VISIBLE);
        tvStatus.setVisibility(View.GONE);

        fetcher.fetchConstituencyResults(constituency, new ElectionDataFetcher.ConstituencyCallback() {
            @Override
            public void onSuccess(List<CandidateResult> topCandidates,
                                  String constituencyName, String lastUpdated) {
                runOnUiThread(() -> {
                    currentCandidates = topCandidates;
                    progressBar.setVisibility(View.GONE);
                    tvStatus.setVisibility(View.GONE);
                    tvLastUpdated.setText("Updated: " + lastUpdated + "  |  Auto-refresh: 1 min");
                    bindCandidateCards(topCandidates);
                });
            }

            @Override
            public void onError(String error) {
                runOnUiThread(() -> {
                    progressBar.setVisibility(View.GONE);
                    tvStatus.setText(error);
                    tvStatus.setVisibility(View.VISIBLE);
                    tvLastUpdated.setText("Last attempt: " +
                            android.text.format.DateFormat.getTimeFormat(
                                    ConstituencyActivity.this).format(new java.util.Date()));
                    if (!currentCandidates.isEmpty()) {
                        Toast.makeText(ConstituencyActivity.this,
                                "Showing last data.", Toast.LENGTH_SHORT).show();
                    }
                });
            }
        });
    }

    private void bindCandidateCards(List<CandidateResult> candidates) {
        if (!candidates.isEmpty()) {
            CandidateResult leader = candidates.get(0);
            String margin = candidates.size() > 1
                    ? "  |  Margin: " + String.format("%,d", leader.votes - candidates.get(1).votes)
                    : "";
            tvLeadingCandidate.setText("LEADING: " + leader.name
                    + " (" + leader.partyShortName + ")  "
                    + String.format("%,d", leader.votes) + " votes" + margin);
            tvLeadingCandidate.setBackgroundColor(leader.partyColor);
            tvLeadingCandidate.setVisibility(View.VISIBLE);
        } else {
            tvLeadingCandidate.setVisibility(View.GONE);
        }

        bindCard(candidates, 0, card1, stripe1, tvName1, tvPartyFull1, tvPartyShort1, tvVotes1, tvWonBadge1);
        bindCard(candidates, 1, card2, stripe2, tvName2, tvPartyFull2, tvPartyShort2, tvVotes2, tvWonBadge2);
        bindCard(candidates, 2, card3, stripe3, tvName3, tvPartyFull3, tvPartyShort3, tvVotes3, tvWonBadge3);
    }

    private void bindCard(List<CandidateResult> candidates, int index,
                          LinearLayout card, LinearLayout stripe,
                          TextView tvName, TextView tvPartyFull, TextView tvPartyShort,
                          TextView tvVotes, TextView tvWonBadge) {
        if (index >= candidates.size()) {
            card.setVisibility(View.GONE);
            return;
        }
        card.setVisibility(View.VISIBLE);
        CandidateResult c = candidates.get(index);

        stripe.setBackgroundColor(c.partyColor);
        tvName.setText(c.name);
        tvPartyFull.setText(c.party);
        tvPartyShort.setText(c.partyShortName);
        tvPartyShort.setBackgroundColor(c.partyColor);
        tvVotes.setText(String.format("%,d", c.votes));
        tvVotes.setTextColor(c.partyColor);
        tvWonBadge.setVisibility(c.isWinning ? View.VISIBLE : View.GONE);
    }
}
