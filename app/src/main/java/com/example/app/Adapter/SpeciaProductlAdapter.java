package com.example.app.Adapter;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.bitmap.CenterInside;
import com.bumptech.glide.request.RequestOptions;
import com.example.app.Domain.Model.Product;
import com.example.app.Fragment.Shop.ProductListener;
import com.example.app.Util.PriceUtils;
import com.example.app.databinding.ViewholderPopularBinding;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class SpeciaProductlAdapter extends ListAdapter<Product, SpeciaProductlAdapter.Viewholder> {

    public interface FavoriteListener {
        void onFavoriteToggle(Product product);
    }

    private static final DiffUtil.ItemCallback<Product> DIFF = new DiffUtil.ItemCallback<Product>() {
        @Override
        public boolean areItemsTheSame(@NonNull Product o, @NonNull Product n) {
            return o.getId() == n.getId();
        }

        @Override
        public boolean areContentsTheSame(@NonNull Product o, @NonNull Product n) {
            return o.getId() == n.getId()
                    && Double.compare(o.getPrice(), n.getPrice()) == 0
                    && strEq(o.getTitle(), n.getTitle())
                    && Double.compare(o.getRating(), n.getRating()) == 0;
        }

        private boolean strEq(String a, String b) {
            if (a == null && b == null) return true;
            if (a == null || b == null) return false;
            return a.equals(b);
        }
    };

    Context context;
    private ProductListener listener;
    private FavoriteListener favoriteListener;
    private Set<Long> favoriteIds = new HashSet<>();

    public SpeciaProductlAdapter() {
        super(DIFF);
    }

    public SpeciaProductlAdapter(List<Product> items) {
        super(DIFF);
        submitList(items);
    }

    public void setListener(ProductListener listener) {
        this.listener = listener;
    }

    public void setList(List<Product> newList) {
        submitList(newList);
    }

    public void setFavoriteListener(FavoriteListener listener) {
        this.favoriteListener = listener;
    }

    public void setFavoriteIds(Set<Long> ids) {
        this.favoriteIds = ids != null ? ids : new HashSet<>();
        // Re-submit same list to trigger areContentsTheSame → partial rebind via payload
        notifyItemRangeChanged(0, getItemCount());
    }

    @NonNull
    @Override
    public Viewholder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        context = parent.getContext();
        ViewholderPopularBinding binding = ViewholderPopularBinding.inflate(
                LayoutInflater.from(context), parent, false);
        return new Viewholder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull Viewholder holder, int position) {
        Product product = getItem(position);
        holder.binding.tvProductName.setText(product.getTitle());
        holder.binding.tvCurrentPrice.setText(PriceUtils.format(product.getPrice()));
        holder.binding.tvSeller.setText(product.getSeller());

        String off = product.getOffPercent();
        if (off != null && !off.isEmpty() && !off.equals("0")) {
            holder.binding.tvOffPercent.setVisibility(View.VISIBLE);
            holder.binding.tvOffPercent.setText(off + " Off");
        } else {
            holder.binding.tvOffPercent.setVisibility(View.GONE);
        }

        List<String> pics = product.getPicUrl();
        if (!pics.isEmpty()) {
            Glide.with(context)
                    .load(pics.get(0))
                    .apply(new RequestOptions().transform(new CenterInside()))
                    .into(holder.binding.sivProductImage);
        }

        holder.binding.getRoot().setOnClickListener(v -> {
            if (listener != null) listener.onClickToDetail(product);
        });

        boolean isFav = favoriteIds.contains(product.getId());
        holder.binding.ivFavorite.setActivated(isFav);
        holder.binding.ivFavorite.setImageTintList(
                isFav ? null : ColorStateList.valueOf(0xFFBDBDBD));
        holder.binding.ivFavorite.setOnClickListener(v -> {
            if (favoriteListener != null) favoriteListener.onFavoriteToggle(product);
        });
    }

    public class Viewholder extends RecyclerView.ViewHolder {
        ViewholderPopularBinding binding;

        public Viewholder(ViewholderPopularBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
