package com.example.receipt_to_invoice.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.example.receipt_to_invoice.R;
import com.example.receipt_to_invoice.data.model.InvoiceSummary;

public class InvoiceListAdapter extends ListAdapter<InvoiceSummary, InvoiceListAdapter.InvoiceViewHolder> {

    public interface RowListener{
        void onLongClick(InvoiceSummary invoiceSummary, int position);
    }

    private RowListener rowListener;
    public InvoiceListAdapter(RowListener rowListener){
        super(DIFF_CALLBACK);
        this.rowListener = rowListener;
    }

    public static DiffUtil.ItemCallback<InvoiceSummary> DIFF_CALLBACK = new DiffUtil.ItemCallback<InvoiceSummary>() {
        @Override
        public boolean areItemsTheSame(@NonNull InvoiceSummary oldItem, @NonNull InvoiceSummary newItem) {
            return oldItem.id == newItem.id;
        }

        @Override
        public boolean areContentsTheSame(@NonNull InvoiceSummary oldItem, @NonNull InvoiceSummary newItem) {
            return oldItem.equals(newItem);
        }
    };

    @NonNull
    @Override
    public InvoiceViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.row_invoice, parent, false);
        return new InvoiceViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull InvoiceViewHolder holder, int position) {

        InvoiceSummary invoice = getItem(position);

        holder.tvTitle.setText(invoice.number + "  ·  " + invoice.clientCui);
        holder.tvSubtitle.setText(invoice.date + "  ·  " + invoice.total + " RON");
    }

    public class InvoiceViewHolder extends RecyclerView.ViewHolder {

        private TextView tvTitle;
        private TextView tvSubtitle;

        public InvoiceViewHolder(@NonNull View itemView) {

            super(itemView);

            tvTitle = itemView.findViewById(R.id.tvTitle);
            tvSubtitle = itemView.findViewById(R.id.tvSubtitle);

            int position = getBindingAdapterPosition();
            if(position != RecyclerView.NO_POSITION){
                InvoiceSummary invoiceSummary = getItem(position);
                itemView.setOnLongClickListener(v -> {
                    rowListener.onLongClick(invoiceSummary, position);
                    return true;
                });
            }
        }
    }
}
