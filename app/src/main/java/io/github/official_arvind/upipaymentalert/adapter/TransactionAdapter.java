package io.github.official_arvind.upipaymentalert.adapter;
import io.github.official_arvind.upipaymentalert.R;
import io.github.official_arvind.upipaymentalert.activities.TransactionDetailActivity;
import io.github.official_arvind.upipaymentalert.db.Transaction;

import android.content.Context;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;
import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class TransactionAdapter extends RecyclerView.Adapter<TransactionAdapter.ViewHolder> {

    private final List<Transaction> items = new ArrayList<>();
    private final SimpleDateFormat timeFormat = new SimpleDateFormat("hh:mm a", Locale.getDefault());
    private final DecimalFormat wholeFormat = new DecimalFormat("#,##0");
    private final DecimalFormat decimalFormat = new DecimalFormat("#,##0.00");

    public void setItems(List<Transaction> newItems) {
        items.clear();
        if (newItems != null) {
            items.addAll(newItems);
        }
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
        Transaction tx = items.get(position);
        Context ctx = holder.itemView.getContext();

        boolean isCredit = "CREDIT".equalsIgnoreCase(tx.type);
        holder.tvSender.setText(tx.senderOrPayee != null && !tx.senderOrPayee.isEmpty()
                ? tx.senderOrPayee : (isCredit ? "Received" : "UPI"));
        holder.tvSubtitle.setText(isCredit ? "Received" : "UPI");
        holder.tvTime.setText(timeFormat.format(new Date(tx.timestamp)).toLowerCase(Locale.getDefault()));

        // Clean formatting: +₹1,000 for whole numbers, +₹1,000.50 if paise exist
        String formattedAmt = (tx.amount == Math.floor(tx.amount))
                ? wholeFormat.format(tx.amount)
                : decimalFormat.format(tx.amount);

        if (isCredit) {
            holder.tvAmount.setText("+₹" + formattedAmt);
            holder.tvAmount.setTextColor(ContextCompat.getColor(ctx, R.color.credit_green));
        } else {
            holder.tvAmount.setText("-₹" + formattedAmt);
            holder.tvAmount.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
        }

        holder.itemView.setOnClickListener(v -> {
            Intent intent = new Intent(ctx, TransactionDetailActivity.class);
            intent.putExtra("id", tx.id);
            intent.putExtra("amount", tx.amount);
            intent.putExtra("type", tx.type);
            intent.putExtra("senderOrPayee", tx.senderOrPayee);
            intent.putExtra("sourceApp", tx.sourceApp);
            intent.putExtra("packageName", tx.packageName);
            intent.putExtra("utrId", tx.utrId);
            intent.putExtra("rawMessage", tx.rawMessage);
            intent.putExtra("timestamp", tx.timestamp);
            ctx.startActivity(intent);
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvSender, tvSubtitle, tvAmount, tvTime;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvSender = itemView.findViewById(R.id.tv_sender);
            tvSubtitle = itemView.findViewById(R.id.tv_subtitle);
            tvAmount = itemView.findViewById(R.id.tv_amount);
            tvTime = itemView.findViewById(R.id.tv_time);
        }
    }
}
