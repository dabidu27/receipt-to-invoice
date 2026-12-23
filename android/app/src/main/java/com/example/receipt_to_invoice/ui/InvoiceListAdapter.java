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
import com.example.receipt_to_invoice.data.model.InvoiceSummaryDto;

public class InvoiceListAdapter extends ListAdapter<InvoiceSummaryDto, InvoiceListAdapter.InvoiceViewHolder> {

    public interface RowListener{
        void onLongClick(InvoiceSummaryDto invoiceSummaryDto, int position);
        void onClick(InvoiceSummaryDto invoiceSummaryDto, int position);
    }

    private RowListener rowListener;
    public InvoiceListAdapter(RowListener rowListener){
        super(DIFF_CALLBACK);
        this.rowListener = rowListener;
    }

    public static DiffUtil.ItemCallback<InvoiceSummaryDto> DIFF_CALLBACK = new DiffUtil.ItemCallback<InvoiceSummaryDto>() {
        @Override
        public boolean areItemsTheSame(@NonNull InvoiceSummaryDto oldItem, @NonNull InvoiceSummaryDto newItem) {
            return oldItem.id == newItem.id;
        }

        @Override
        public boolean areContentsTheSame(@NonNull InvoiceSummaryDto oldItem, @NonNull InvoiceSummaryDto newItem) {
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

        InvoiceSummaryDto invoice = getItem(position);

        holder.tvTitle.setText(holder.itemView.getContext().getString(
                R.string.invoice_row_title_format, invoice.getFormattedNumber(), invoice.clientName)); //formatted number also includes the series
        if (invoice.issuedBy != null && !invoice.issuedBy.trim().isEmpty()) {
            holder.tvSubtitle.setText(holder.itemView.getContext().getString(
                    R.string.invoice_row_subtitle_with_issuer_format,
                    invoice.getFormattedDate(), invoice.total, invoice.issuedBy.trim()));
        } else {
            holder.tvSubtitle.setText(holder.itemView.getContext().getString(
                    R.string.invoice_row_subtitle_format,
                    invoice.getFormattedDate(), invoice.total));
        }
    }

    public class InvoiceViewHolder extends RecyclerView.ViewHolder {

        private TextView tvTitle;
        private TextView tvSubtitle;

        public InvoiceViewHolder(@NonNull View itemView) {

            super(itemView);

            tvTitle = itemView.findViewById(R.id.tvTitle);
            tvSubtitle = itemView.findViewById(R.id.tvSubtitle);

            itemView.setOnLongClickListener(v -> {

                int position = getBindingAdapterPosition();
                if(position != RecyclerView.NO_POSITION)
                    rowListener.onLongClick(getItem(position), position);
                return true;
            });

            itemView.setOnClickListener(v -> {
                int position = getBindingAdapterPosition();
                if(position != RecyclerView.NO_POSITION)
                    rowListener.onClick(getItem(position), position);
            });
        }
    }
}
