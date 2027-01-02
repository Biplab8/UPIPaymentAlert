package io.github.official_arvind.upipaymentalert.tabs;
import io.github.official_arvind.upipaymentalert.R;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

public class ReviewFragment extends Fragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_review, container, false);

        View emptyState = v.findViewById(R.id.layout_empty_review);
        RecyclerView rvPending = v.findViewById(R.id.rv_pending_review);
        rvPending.setLayoutManager(new LinearLayoutManager(getContext()));

        // Toggle visibility based on Room DB query: WHERE status = 'PENDING_REVIEW'
        boolean hasPending = false;
        emptyState.setVisibility(hasPending ? View.GONE : View.VISIBLE);
        rvPending.setVisibility(hasPending ? View.VISIBLE : View.GONE);

        return v;
    }
}
