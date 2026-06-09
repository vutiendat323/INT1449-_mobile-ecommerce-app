package com.example.app.Fragment.Account;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.bumptech.glide.Glide;
import com.example.app.Domain.Model.Cart;
import com.example.app.Domain.Model.Order;
import com.example.app.Domain.Model.Product;
import com.example.app.Domain.Model.Status;
import com.example.app.R;
import com.example.app.databinding.FragmentOrderTrackingBinding;
import com.example.app.databinding.ViewholderTrackingProductItemBinding;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class OrderTrackingFragment extends Fragment {

    private FragmentOrderTrackingBinding binding;
    private Order order;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        binding = FragmentOrderTrackingBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        if (getArguments() != null) {
            order = OrderTrackingFragmentArgs.fromBundle(getArguments()).getOrder();
        }

        binding.btnBack.setOnClickListener(v ->
                NavHostFragment.findNavController(this).popBackStack());

        if (order == null) return;

        bindProduct();
        bindOrderDetails();
        applyTimeline();
    }

    // ── Product Cards ─────────────────────────────────────────────

    private void bindProduct() {
        List<Cart> products = order.getProducts();
        if (products == null || products.isEmpty()) return;

        binding.tvProductsHeader.setText("Products (" + products.size() + ")");
        binding.llProductsContainer.removeAllViews();

        for (int i = 0; i < products.size(); i++) {
            Cart cart = products.get(i);
            Product p = cart.getProduct();
            if (p == null) continue;

            ViewholderTrackingProductItemBinding item = ViewholderTrackingProductItemBinding.inflate(
                    LayoutInflater.from(requireContext()), binding.llProductsContainer, false);

            item.tvProductName.setText(p.getTitle() != null ? p.getTitle() : "—");

            String size = cart.getSize();
            if (size != null && !size.isEmpty()) {
                item.tvProductSize.setText("Size: " + size);
                item.tvProductSize.setVisibility(View.VISIBLE);
            } else {
                item.tvProductSize.setVisibility(View.GONE);
            }

            bindColorDot(cart.getColor(), item.tvProductColor, item.vColorDot);
            item.tvProductPrice.setText(com.example.app.Util.PriceUtils.format(p.getPrice()));

            List<String> pics = p.getPicUrl();
            if (pics != null && !pics.isEmpty()) {
                Glide.with(this)
                        .load(pics.get(0))
                        .placeholder(R.drawable.profile)
                        .error(R.drawable.profile)
                        .centerCrop()
                        .into(item.ivProductImage);
            }

            if (i > 0) {
                LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) item.getRoot().getLayoutParams();
                if (lp == null) lp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT);
                lp.topMargin = (int) (8 * getResources().getDisplayMetrics().density);
                item.getRoot().setLayoutParams(lp);
            }

            // Tap a product card → open its Detail Product screen
            item.getRoot().setOnClickListener(v ->
                    NavHostFragment.findNavController(this).navigate(
                            OrderTrackingFragmentDirections
                                    .actionOrderTrackingFragmentToProductDetailFragment(p)));

            binding.llProductsContainer.addView(item.getRoot());
        }
    }

    private void bindColorDot(String color, TextView tvColor, View vDot) {
        if (color == null || color.isEmpty()) {
            tvColor.setText("Color : —");
            vDot.setVisibility(View.GONE);
            return;
        }
        String hex = color.startsWith("#") ? color : "#" + color;
        try {
            int parsed = Color.parseColor(hex);
            tvColor.setText("Color :");
            GradientDrawable dot = new GradientDrawable();
            dot.setShape(GradientDrawable.OVAL);
            dot.setColor(parsed);
            dot.setStroke(2, Color.parseColor("#E0E0E0"));
            vDot.setBackground(dot);
            vDot.setVisibility(View.VISIBLE);
        } catch (IllegalArgumentException e) {
            tvColor.setText("Color : " + color);
            vDot.setVisibility(View.GONE);
        }
    }

    // ── Order Details ─────────────────────────────────────────────

    private void bindOrderDetails() {
        binding.tvOrderId.setText(String.format("#%08X", order.getOrderId() & 0xFFFFFFFFL));

        // Payment method badge — "COD · Pending" or "COD · Paid"
        String payBadge = order.getPaymentMethod() + " · " + order.getPaymentStatus();
        binding.tvPaymentBadge.setText(payBadge);
        boolean isPaid = "Paid".equalsIgnoreCase(order.getPaymentStatus());
        binding.tvPaymentBadge.setTextColor(isPaid
                ? android.graphics.Color.parseColor("#4CAF50")
                : android.graphics.Color.parseColor("#FF8C00"));

        Date orderDate = parseOrderDate(order.getDate());
        if (orderDate == null) {
            binding.tvDeliveryDate.setText("—");
            return;
        }

        Calendar cal = Calendar.getInstance();
        cal.setTime(orderDate);
        cal.add(Calendar.DAY_OF_MONTH, 5);

        binding.tvDeliveryDate.setText(formatOrdinalDate(cal));
    }

    // ── Timeline ──────────────────────────────────────────────────

    private void applyTimeline() {
        Date orderDate = parseOrderDate(order.getDate());
        if (orderDate == null) orderDate = new Date();

        int completed = stepsCompleted(order.getOrderStatus());

        FrameLayout[] frames = {
                binding.framStep1, binding.framStep2, binding.framStep3,
                binding.framStep4, binding.framStep5
        };
        ImageView[] icons = {
                binding.ivStep1, binding.ivStep2, binding.ivStep3,
                binding.ivStep4, binding.ivStep5
        };
        View[] lines = {binding.vLine1, binding.vLine2, binding.vLine3, binding.vLine4};
        TextView[] titles = {
                binding.tvStep1Title, binding.tvStep2Title, binding.tvStep3Title,
                binding.tvStep4Title, binding.tvStep5Title
        };
        TextView[] times = {
                binding.tvStep1Time, binding.tvStep2Time, binding.tvStep3Time,
                binding.tvStep4Time, binding.tvStep5Time
        };
        // Days offset from order date for each step
        int[] offsets = {0, 1, 2, 4, 5};

        for (int i = 0; i < 5; i++) {
            boolean done = i < completed;

            // Circle background — completed steps use dark (black) here per Track Order design,
            // not the primary violet used elsewhere in the app.
            frames[i].setBackgroundResource(
                    done ? R.drawable.bg_circle_dark : R.drawable.bg_circle_light_grey);

            // Check icon tint (hidden in XML, colorFilter kept for safety)
            icons[i].setColorFilter(
                    done ? Color.WHITE : Color.parseColor("#BDBDBD"));

            // Connector line: dashed drawable (active = black, inactive = gray)
            if (i < 4) {
                lines[i].setBackground(ContextCompat.getDrawable(requireContext(),
                        done ? R.drawable.ic_line_dashed_active
                             : R.drawable.ic_line_dashed_inactive));
            }

            // Title text color
            titles[i].setTextColor(done ? Color.parseColor("#1A1A1A") : Color.parseColor("#9E9E9E"));

            // Timestamp
            Calendar cal = Calendar.getInstance();
            cal.setTime(orderDate);
            cal.add(Calendar.DAY_OF_MONTH, offsets[i]);

            if (done) {
                times[i].setText(formatStepDate(cal.getTime()));
                times[i].setTextColor(Color.parseColor("#8A8A8A"));
            } else {
                times[i].setText("Expected By " + formatStepDateShort(cal.getTime()));
                times[i].setTextColor(Color.parseColor("#BDBDBD"));
            }
        }
    }

    // ── Helpers ───────────────────────────────────────────────────

    private int stepsCompleted(String statusStr) {
        Status s = Status.fromString(statusStr);
        switch (s) {
            case Ordered:   return 1;
            case Confirmed: return 2;
            case Shipped:   return 3;
            case Delivered: return 5;
            default:        return 0;
        }
    }

    private Date parseOrderDate(String dateStr) {
        if (dateStr == null || dateStr.isEmpty()) return null;
        try {
            return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).parse(dateStr);
        } catch (ParseException e) {
            return null;
        }
    }

    /** "9th April, 2025" */
    private String formatOrdinalDate(Calendar cal) {
        int day = cal.get(Calendar.DAY_OF_MONTH);
        String monthYear = new SimpleDateFormat("MMMM, yyyy", Locale.ENGLISH).format(cal.getTime());
        return ordinal(day) + " " + monthYear;
    }

    /** "04 Apr 2025, 6:25 PM" */
    private String formatStepDate(Date date) {
        return new SimpleDateFormat("dd MMM yyyy, h:mm a", Locale.ENGLISH).format(date);
    }

    /** "04 Apr 2025" */
    private String formatStepDateShort(Date date) {
        return new SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH).format(date);
    }

    private String ordinal(int n) {
        if (n >= 11 && n <= 13) return n + "th";
        switch (n % 10) {
            case 1: return n + "st";
            case 2: return n + "nd";
            case 3: return n + "rd";
            default: return n + "th";
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
