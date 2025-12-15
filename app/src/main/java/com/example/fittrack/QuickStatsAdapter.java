package com.example.fittrack;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.util.List;

public class QuickStatsAdapter extends RecyclerView.Adapter<QuickStatsAdapter.ViewHolder> {

    private List<QuickStat> stats;

    public QuickStatsAdapter(List<QuickStat> stats) {
        this.stats = stats;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_quick_stat, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        QuickStat stat = stats.get(position);
        holder.tvLabel.setText(stat.getLabel());
        holder.tvValue.setText(stat.getValue());
    }

    @Override
    public int getItemCount() {
        return stats.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvLabel, tvValue;
        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvLabel = itemView.findViewById(R.id.tv_stat_label);
            tvValue = itemView.findViewById(R.id.tv_stat_value);
        }
    }
}
