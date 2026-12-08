package com.example.expensetracker.adapters;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.expensetracker.R;
import com.example.expensetracker.models.Budget;
import com.example.expensetracker.utils.Formatter;
import com.example.expensetracker.utils.Prefs;

import java.util.ArrayList;
import java.util.List;

/** Affiche les budgets du mois avec une barre de progression et une alerte. */
public class BudgetAdapter extends RecyclerView.Adapter<BudgetAdapter.ViewHolder> {

    public interface Listener {
        void onEdit(Budget budget);

        void onDelete(Budget budget);
    }

    private final List<Budget> items = new ArrayList<>();
    private final Listener listener;

    public BudgetAdapter(Listener listener) {
        this.listener = listener;
    }

    public void setItems(List<Budget> newItems) {
        items.clear();
        items.addAll(newItems);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_budget, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Budget b = items.get(position);
        Context context = holder.itemView.getContext();

        holder.name.setText(b.isGeneral()
                ? context.getString(R.string.budget_general) : b.getCategoryName());
        holder.spent.setText(context.getString(R.string.budget_spent_of,
                Formatter.money(context, b.getSpent()), Formatter.money(context, b.getAmount())));

        int percent = b.getPercentUsed();
        holder.percent.setText(context.getString(R.string.percent_value, percent));
        holder.progress.setProgress(Math.min(percent, 100));

        // Couleur et message selon le niveau de consommation.
        int alertPercent = Prefs.getAlertPercent(context);
        int colorRes;
        if (percent >= 100) {
            colorRes = R.color.expense;
            holder.warning.setVisibility(View.VISIBLE);
            holder.warning.setText(R.string.budget_warning_exceeded);
        } else if (percent >= alertPercent) {
            colorRes = R.color.warning;
            holder.warning.setVisibility(View.VISIBLE);
            holder.warning.setText(context.getString(R.string.budget_warning_near, alertPercent));
        } else {
            colorRes = R.color.income;
            holder.warning.setVisibility(View.GONE);
        }
        int color = ContextCompat.getColor(context, colorRes);
        holder.progress.setProgressTintList(ColorStateList.valueOf(color));
        holder.warning.setTextColor(color);
        holder.percent.setTextColor(color);

        double remaining = b.getRemaining();
        if (remaining >= 0) {
            holder.remaining.setText(context.getString(R.string.budget_remaining,
                    Formatter.money(context, remaining)));
        } else {
            holder.remaining.setText(context.getString(R.string.budget_over,
                    Formatter.money(context, -remaining)));
        }

        holder.edit.setOnClickListener(v -> listener.onEdit(b));
        holder.delete.setOnClickListener(v -> listener.onDelete(b));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView name;
        final TextView spent;
        final TextView percent;
        final TextView remaining;
        final TextView warning;
        final ProgressBar progress;
        final ImageButton edit;
        final ImageButton delete;

        ViewHolder(View view) {
            super(view);
            name = view.findViewById(R.id.text_budget_name);
            spent = view.findViewById(R.id.text_budget_spent);
            percent = view.findViewById(R.id.text_budget_percent);
            remaining = view.findViewById(R.id.text_budget_remaining);
            warning = view.findViewById(R.id.text_budget_warning);
            progress = view.findViewById(R.id.progress_budget);
            edit = view.findViewById(R.id.button_edit_budget);
            delete = view.findViewById(R.id.button_delete_budget);
        }
    }
}
