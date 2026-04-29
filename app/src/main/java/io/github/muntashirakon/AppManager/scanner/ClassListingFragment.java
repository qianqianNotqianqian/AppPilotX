// SPDX-License-Identifier: Apache-2.0 AND GPL-3.0-or-later

package io.github.muntashirakon.AppManager.scanner;

import static io.github.muntashirakon.AppManager.misc.AdvancedSearchView.SEARCH_TYPE_REGEX;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Filter;
import android.widget.Filterable;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.UiThread;
import androidx.core.view.MenuProvider;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.Lifecycle;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.AsyncListDiffer;
import androidx.recyclerview.widget.DiffUtil;

import com.google.android.material.card.MaterialCardView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

import io.github.muntashirakon.AppManager.ExtensionsKt;
import io.github.muntashirakon.AppManager.R;
import io.github.muntashirakon.AppManager.editor.CodeEditorActivity;
import io.github.muntashirakon.AppManager.logs.Log;
import io.github.muntashirakon.AppManager.misc.AdvancedSearchView;
import io.github.muntashirakon.AppManager.utils.UIUtils;
import io.github.muntashirakon.AppManager.utils.appearance.ColorCodes;
import io.github.muntashirakon.util.AdapterUtils;
import io.github.muntashirakon.util.UiUtils;
import io.github.muntashirakon.widget.RecyclerView;

public class ClassListingFragment extends Fragment implements AdvancedSearchView.OnQueryTextListener, MenuProvider {
    private TextView mEmptyView;
    private boolean mTrackerClassesOnly;
    private ClassListingAdapter mClassListingAdapter;
    private List<String> mAllClasses;
    private List<String> mTrackerClasses;
    private ScannerViewModel mViewModel;
    private ScannerActivity mActivity;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_class_lister, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        mViewModel = new ViewModelProvider(requireActivity()).get(ScannerViewModel.class);
        mActivity = (ScannerActivity) requireActivity();
        mAllClasses = mViewModel.getAllClasses();
        mTrackerClasses = mViewModel.getTrackerClasses();
        if (mAllClasses == null) {
            mActivity.getOnBackPressedDispatcher().onBackPressed();
            return;
        }
        if (mTrackerClasses == null) {
            mTrackerClasses = Collections.emptyList();
        }

        mTrackerClassesOnly = !mTrackerClasses.isEmpty();

        RecyclerView listView = view.findViewById(R.id.list_item);
        mEmptyView = view.findViewById(android.R.id.empty);
        listView.setEmptyView(mEmptyView);
        mClassListingAdapter = new ClassListingAdapter(mActivity, mViewModel);
        listView.setLayoutManager(UIUtils.getGridLayoutAt450Dp(mActivity));
        listView.setAdapter(mClassListingAdapter);
        mActivity.addMenuProvider(this, getViewLifecycleOwner(), Lifecycle.State.RESUMED);
        showProgress(true);
        ExtensionsKt.enableEdgeToEdgePaddingListener(listView, false, false, null);
        setAdapterList();
    }

    @UiThread
    private void setAdapterList() {
        if (mTrackerClassesOnly && !mTrackerClasses.isEmpty()) {
            mClassListingAdapter.setDefaultList(mTrackerClasses);
            mActivity.setSubtitle(getString(R.string.tracker_classes));
        } else {
            // 否则 → 显示全部类
            mClassListingAdapter.setDefaultList(mAllClasses);
            mActivity.setSubtitle(getString(R.string.all_classes));
        }
        showProgress(false);
    }

    @Override
    public void onResume() {
        super.onResume();
        if (mClassListingAdapter != null && !TextUtils.isEmpty(mClassListingAdapter.mConstraint)) {
            mClassListingAdapter.filter();
        }
    }


    @Override
    public boolean onQueryTextChange(String newText, @AdvancedSearchView.SearchType int type) {
        if (mClassListingAdapter != null) {
            mClassListingAdapter.filter(newText, type);
        }
        return true;
    }

    @Override
    public boolean onQueryTextSubmit(String query, int type) {
        return false;
    }

    @Override
    public void onCreateMenu(@NonNull Menu menu, @NonNull MenuInflater inflater) {
        inflater.inflate(R.menu.fragment_class_lister_actions, menu);
        AdvancedSearchView searchView = (AdvancedSearchView) menu.findItem(R.id.action_search).getActionView();
        Objects.requireNonNull(searchView).setOnQueryTextListener(this);
    }

    @Override
    public boolean onMenuItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.action_toggle_class_listing) {
            mTrackerClassesOnly = !mTrackerClassesOnly;
            setAdapterList();
        } else return false;
        return true;
    }

    private void showProgress(boolean willShow) {
        mActivity.showProgress(willShow);
        mEmptyView.setText(willShow ? R.string.loading : R.string.no_tracker_class);
    }

    static class ClassListingAdapter extends RecyclerView.Adapter<ClassListingAdapter.ViewHolder> implements Filterable {
        private final Activity mActivity;
        private final ScannerViewModel mViewModel;
        public String mConstraint;
        private int mFilterType = AdvancedSearchView.SEARCH_TYPE_CONTAINS;
        private List<String> mDefaultList = new ArrayList<>();

        // 异步 DiffUtil 核心（不卡主线程）
        private final AsyncListDiffer<String> mDiffer;

        private final int mCardColor0;
        private final int mCardColor1;
        private final int mQueryStringHighlightColor;

        private static final DiffUtil.ItemCallback<String> DIFF_CALLBACK = new DiffUtil.ItemCallback<String>() {
            @Override
            public boolean areItemsTheSame(@NonNull String oldItem, @NonNull String newItem) {
                return oldItem.equals(newItem);
            }

            @Override
            public boolean areContentsTheSame(@NonNull String oldItem, @NonNull String newItem) {
                return oldItem.equals(newItem);
            }
        };

        ClassListingAdapter(@NonNull Activity activity, @NonNull ScannerViewModel viewModel) {
            mActivity = activity;
            mViewModel = viewModel;
            mDiffer = new AsyncListDiffer<>(this, DIFF_CALLBACK);
            mCardColor0 = ColorCodes.getListItemColor0(activity);
            mCardColor1 = ColorCodes.getListItemColor1(activity);
            mQueryStringHighlightColor = ColorCodes.getQueryStringHighlightColor(activity);
        }

        @UiThread
        void setDefaultList(@NonNull List<String> list) {
            mDefaultList = new ArrayList<>(list);
            filter();
        }

        void filter() {
            if (!TextUtils.isEmpty(mConstraint)) {
                filter(mConstraint, mFilterType);
            } else {
                mDiffer.submitList(mDefaultList);
            }
        }

        void filter(String query, @AdvancedSearchView.SearchType int filterType) {
            mConstraint = query;
            mFilterType = filterType;
            getFilter().filter(mConstraint);
        }

        @Override
        public int getItemCount() {
            return mDiffer.getCurrentList().size();
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_class_list, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            String className = mDiffer.getCurrentList().get(position);
            TextView textView = holder.classNameView;
            textView.setTypeface(Typeface.MONOSPACE);

            if (mConstraint != null && className.toLowerCase(Locale.ROOT).contains(mConstraint)) {
                textView.setText(UIUtils.getHighlightedText(className, mConstraint, mQueryStringHighlightColor));
            } else {
                textView.setText(className);
            }

            holder.itemView.setCardBackgroundColor(position % 2 == 0 ? mCardColor1 : mCardColor0);
            holder.itemView.setOnClickListener(v -> {
                try {
                    Uri uri = mViewModel.getUriFromClassName(className);
                    Intent intent = CodeEditorActivity.getIntent(mActivity, uri, null, null, true)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    mActivity.startActivity(intent);
                } catch (Exception e) {
                    Log.e("ClassList", e.toString());
                }
            });
        }

        @Override
        public Filter getFilter() {
            return new Filter() {
                @Override
                protected FilterResults performFiltering(CharSequence charSequence) {
                    FilterResults results = new FilterResults();
                    List<String> resultList;

                    if (charSequence == null || charSequence.length() == 0) {
                        resultList = mDefaultList;
                    } else {
                        String constraint = mFilterType == SEARCH_TYPE_REGEX
                                ? charSequence.toString()
                                : charSequence.toString().toLowerCase(Locale.ROOT);

                        resultList = AdvancedSearchView.matches(
                                constraint,
                                mDefaultList,
                                (AdvancedSearchView.ChoiceGenerator<String>) o ->
                                        mFilterType == SEARCH_TYPE_REGEX ? o : o.toLowerCase(Locale.ROOT),
                                mFilterType
                        );
                    }

                    results.values = resultList;
                    results.count = resultList.size();
                    return results;
                }

                @Override
                protected void publishResults(CharSequence charSequence, FilterResults results) {
                    List<String> newList = (List<String>) results.values;
                    mDiffer.submitList(newList); // 异步提交，不卡主线程
                }
            };
        }

        public static class ViewHolder extends RecyclerView.ViewHolder {
            final MaterialCardView itemView;
            final TextView classNameView;

            public ViewHolder(@NonNull View itemView) {
                super(itemView);
                this.itemView = (MaterialCardView) itemView;
                classNameView = itemView.findViewById(R.id.summary);
            }
        }
    }
}
