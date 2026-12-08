package com.example.expensetracker.adapters;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.expensetracker.R;
import com.example.expensetracker.models.Transaction;
import com.example.expensetracker.utils.Formatter;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Affiche une liste de transactions dans un RecyclerView. */
public class TransactionAdapter extends RecyclerView.Adapter<TransactionAdapter.ViewHolder> {

    public interface Listener {
        void onClick(Transaction transaction);

        void onLongClick(Transaction transaction);
    }

    private final List<Transaction> items = new ArrayList<>();
    private final Listener listener;

    public TransactionAdapter(Listener listener) {
        this.listener = listener;
    }

    /** Remplace la liste affichée par de nouvelles données venant de SQLite. */
    public void setItems(List<Transaction> newItems) {
        items.clear();
        items.addAll(newItems);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_transaction, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Transaction t = items.get(position);
        Context context = holder.itemView.getContext();
        int color = ContextCompat.getColor(context, t.isIncome() ? R.color.income : R.color.expense);

        String category = t.getCategoryName() == null ? "?" : t.getCategoryName();
        holder.icon.setText(category.substring(0, 1).toUpperCase(Locale.FRENCH));
        holder.icon.setTextColor(color);
        holder.icon.setBackgroundTintList(ColorStateList.valueOf(
                ContextCompat.getColor(context, t.isIncome() ? R.color.income_soft : R.color.expense_soft)));

        holder.description.setText(t.getDescription());
        holder.details.setText(context.getString(R.string.transaction_details,
                category, Formatter.displayDate(t.getDate())));
        holder.amount.setText(Formatter.signedMoney(context, t.getAmount(), t.isIncome()));
        holder.amount.setTextColor(color);

        holder.itemView.setOnClickListener(v -> listener.onClick(t));
        holder.itemView.setOnLongClickListener(v -> {
            listener.onLongClick(t);
            return true;
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView icon;
        final TextView description;
        final TextView details;
        final TextView amount;

        ViewHolder(View view) {
            super(view);
            icon = view.findViewById(R.id.text_icon);
            description = view.findViewById(R.id.text_description);
            details = view.findViewById(R.id.text_details);
            amount = view.findViewById(R.id.text_amount);
        }
    }
}
