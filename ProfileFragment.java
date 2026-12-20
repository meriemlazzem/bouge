package com.bouge.app;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;

import java.io.File;
import java.io.FileOutputStream;

public class ProfileFragment extends Fragment {

    private ImageView ivPhoto;
    private SharedPreferences prefs;

    // Caméra : prise de photo (miniature) pour la photo de profil
    private final ActivityResultLauncher<Void> camera = registerForActivityResult(
            new ActivityResultContracts.TakePicturePreview(), bmp -> {
                if (bmp == null) return;
                ivPhoto.setImageBitmap(bmp);
                try (FileOutputStream out = new FileOutputStream(photoFile())) {
                    bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
                } catch (Exception ignored) {
                }
            });

    private File photoFile() {
        return new File(requireContext().getFilesDir(), "profile.png");
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle b) {
        return inflater.inflate(R.layout.fragment_profile, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(v, savedInstanceState);
        Context ctx = requireContext();
        prefs = ctx.getSharedPreferences("bouge", Context.MODE_PRIVATE);
        FirebaseUser u = FirebaseAuth.getInstance().getCurrentUser();

        ivPhoto = v.findViewById(R.id.ivPhoto);
        TextView tvPseudo = v.findViewById(R.id.tvPseudo);
        TextView tvEmail = v.findViewById(R.id.tvEmail);
        TextView tvRole = v.findViewById(R.id.tvRole);
        TextView tvLevel = v.findViewById(R.id.tvLevel);
        ProgressBar pbLevel = v.findViewById(R.id.pbLevel);
        Button btnPhoto = v.findViewById(R.id.btnPhoto);
        Button btnRanking = v.findViewById(R.id.btnRanking);
        Button btnAdmin = v.findViewById(R.id.btnAdmin);
        Button btnLogout = v.findViewById(R.id.btnLogout);

        String role = prefs.getString("role", "JOUEUR");
        int xp = prefs.getInt("xp", 0);
        tvPseudo.setText(prefs.getString("pseudo", ""));
        tvEmail.setText(u != null ? u.getEmail() : "");
        tvRole.setText("Rôle : " + role);
        tvLevel.setText("Niveau " + (xp / 100 + 1) + "  ·  " + xp + " XP");
        pbLevel.setProgress(xp % 100);

        if (photoFile().exists()) {
            ivPhoto.setImageBitmap(BitmapFactory.decodeFile(photoFile().getAbsolutePath()));
        }

        btnPhoto.setOnClickListener(x -> camera.launch(null));

        btnRanking.setOnClickListener(x -> showUsers("Classement (top 10)", true));

        btnAdmin.setVisibility("ADMIN".equals(role) ? View.VISIBLE : View.GONE);
        btnAdmin.setOnClickListener(x -> showUsers("Tous les utilisateurs", false));

        btnLogout.setOnClickListener(x -> {
            FirebaseAuth.getInstance().signOut();
            prefs.edit().clear().apply();
            Intent i = new Intent(ctx, LoginActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(i);
        });
    }

    private void showUsers(String title, boolean top10) {
        Query q = FirebaseFirestore.getInstance().collection("users").orderBy("xp", Query.Direction.DESCENDING);
        if (top10) q = q.limit(10);
        q.get().addOnSuccessListener(snap -> {
            StringBuilder sb = new StringBuilder();
            int rank = 1;
            for (DocumentSnapshot d : snap.getDocuments()) {
                Long xp = d.getLong("xp");
                sb.append(rank++).append(". ").append(d.getString("pseudo"));
                if (!top10) sb.append("  [").append(d.getString("role")).append("]");
                sb.append("  —  ").append(xp == null ? 0 : xp).append(" XP\n");
            }
            if (!isAdded()) return;
            new AlertDialog.Builder(requireContext())
                    .setTitle(title)
                    .setMessage(sb.length() == 0 ? "Personne pour le moment" : sb.toString())
                    .setPositiveButton("OK", null)
                    .show();
        }).addOnFailureListener(e -> {
            if (isAdded()) Toast.makeText(requireContext(), "Impossible de charger (hors ligne ?)", Toast.LENGTH_SHORT).show();
        });
    }
}
