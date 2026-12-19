package id.laukpauk.ui.home;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import java.util.Objects;

import id.laukpauk.data.model.home.ProductCategory;
import id.laukpauk.databinding.ItemHomeCategoryRoundBinding;
import id.laukpauk.ui.common.Images;

/** The home screen's row of categories: a round photo over each name. */
public class CategoryRowAdapter extends ListAdapter<ProductCategory, CategoryRowAdapter.Holder> {
    private final CategoryAdapter.OnClick onClick;

    public CategoryRowAdapter(CategoryAdapter.OnClick onClick) {
        super(new DiffUtil.ItemCallback<ProductCategory>() {
            @Override
            public boolean areItemsTheSame(@NonNull ProductCategory a, @NonNull ProductCategory b) {
                return Objects.equals(a.id, b.id);
            }

            @Override
            public boolean areContentsTheSame(@NonNull ProductCategory a, @NonNull ProductCategory b) {
                return Objects.equals(a.name, b.name) && Objects.equals(a.photo, b.photo);
            }
        });
        this.onClick = onClick;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(ItemHomeCategoryRoundBinding.inflate(LayoutInflater.from(parent.getContext()), parent,
                false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder h, int position) {
        ProductCategory k = getItem(position);
        Images.small(h.binding.image, Images.productCategory(k.photo));
        h.binding.name.setText(k.name);
        h.binding.root.setOnClickListener(v -> onClick.onClick(k));
    }

    static final class Holder extends RecyclerView.ViewHolder {
        final ItemHomeCategoryRoundBinding binding;

        Holder(ItemHomeCategoryRoundBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
