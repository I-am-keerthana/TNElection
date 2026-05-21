package com.tnelection.app;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class CandidateAdapter extends RecyclerView.Adapter<CandidateAdapter.ViewHolder> {

    private List<CandidateResult> candidates;

    public CandidateAdapter(List<CandidateResult> candidates) {
        this.candidates = candidates;
    }

    public void updateData(List<CandidateResult> newData) {
        this.candidates = newData;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_candidate, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder h, int pos) {
        CandidateResult c = candidates.get(pos);
        h.tvRank.setText(String.valueOf(pos + 1));
        h.tvName.setText(c.name);
        h.tvParty.setText(c.partyShortName);
        h.tvPartyFull.setText(c.party);
        h.tvVotes.setText(String.format("%,d", c.votes));
        h.tvParty.setBackgroundColor(c.partyColor);
        h.tvParty.setTextColor(Color.WHITE);

        if (c.isWinning) {
            h.tvStatus.setText("Won");
            h.tvStatus.setTextColor(Color.parseColor("#006600"));
            h.tvStatus.setVisibility(View.VISIBLE);
        } else {
            h.tvStatus.setVisibility(View.GONE);
        }

        // Rank labels
        switch (pos) {
            case 0: h.tvRank.setText("#1"); break;
            case 1: h.tvRank.setText("#2"); break;
            case 2: h.tvRank.setText("#3"); break;
            default: h.tvRank.setText(String.valueOf(pos + 1));
        }
    }

    @Override
    public int getItemCount() {
        return candidates.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvRank, tvName, tvParty, tvPartyFull, tvVotes, tvStatus;

        ViewHolder(@NonNull View v) {
            super(v);
            tvRank     = v.findViewById(R.id.tvRank);
            tvName     = v.findViewById(R.id.tvName);
            tvParty    = v.findViewById(R.id.tvParty);
            tvPartyFull= v.findViewById(R.id.tvPartyFull);
            tvVotes    = v.findViewById(R.id.tvVotes);
            tvStatus   = v.findViewById(R.id.tvStatus);
        }
    }
}
