package com.tnelection.app;

import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class PartyResultAdapter extends RecyclerView.Adapter<PartyResultAdapter.ViewHolder> {

    private List<PartyResult> results;
    private int maxTotal;

    public PartyResultAdapter(List<PartyResult> results) {
        this.results = results;
        updateMax();
    }

    public void updateData(List<PartyResult> newResults) {
        this.results = newResults;
        updateMax();
        notifyDataSetChanged();
    }

    private void updateMax() {
        maxTotal = 1;
        for (PartyResult r : results) {
            if (r.total > maxTotal) maxTotal = r.total;
        }
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_party_result, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        PartyResult r = results.get(position);
        holder.tvRank.setText(String.valueOf(position + 1));
        holder.tvPartyName.setText(r.partyShortName);
        holder.tvPartyFull.setText(r.partyName);
        holder.tvWon.setText(String.valueOf(r.won));
        holder.tvLeading.setText(String.valueOf(r.leading));
        holder.tvTotal.setText(String.valueOf(r.total));

        // Set bar width proportionally
        float fraction = (float) r.total / maxTotal;
        ViewGroup.LayoutParams barParams = holder.viewBar.getLayoutParams();
        // We use a post to get parent width
        holder.viewBar.setTag(fraction);
        holder.viewBar.setBackgroundColor(r.color);

        // Update bar width after layout
        holder.viewBarContainer.post(() -> {
            int containerWidth = holder.viewBarContainer.getWidth();
            if (containerWidth > 0) {
                Object tag = holder.viewBar.getTag();
                float frac = tag instanceof Float ? (Float) tag : fraction;
                ViewGroup.LayoutParams lp = holder.viewBar.getLayoutParams();
                lp.width = Math.max(4, (int) (containerWidth * frac));
                holder.viewBar.setLayoutParams(lp);
            }
        });

        // Color the party name chip
        holder.tvPartyName.setBackgroundColor(r.color);
        holder.tvPartyName.setTextColor(Color.WHITE);
    }

    @Override
    public int getItemCount() {
        return results.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvRank, tvPartyName, tvPartyFull, tvWon, tvLeading, tvTotal;
        View viewBar, viewBarContainer;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvRank = itemView.findViewById(R.id.tvRank);
            tvPartyName = itemView.findViewById(R.id.tvPartyName);
            tvPartyFull = itemView.findViewById(R.id.tvPartyFull);
            tvWon = itemView.findViewById(R.id.tvWon);
            tvLeading = itemView.findViewById(R.id.tvLeading);
            tvTotal = itemView.findViewById(R.id.tvTotal);
            viewBar = itemView.findViewById(R.id.viewBar);
            viewBarContainer = itemView.findViewById(R.id.viewBarContainer);
        }
    }
}
