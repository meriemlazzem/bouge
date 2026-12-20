package com.bouge.app;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

public class DefiFragment extends Fragment {

    // nom, durée (secondes), xp gagnés
    private static final Object[][] DEFIS = {
            {"Plank 60 s", 60, 30},
            {"Squats 90 s", 90, 40},
            {"Gainage 2 min", 120, 50},
            {"Corde à sauter 3 min", 180, 60},
            {"Course sur place 5 min", 300, 80}
    };

    private DBHelper db;
    private SharedPreferences prefs;
    private Spinner spDefi;
    private TextView tvTimer, tvXp, tvStreak;
    private ProgressBar pbTimer, pbDaily;
    private Button btnStart;
    private CountDownTimer timer;
    private boolean running = false;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle b) {
        return inflater.inflate(R.layout.fragment_defi, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(v, savedInstanceState);
        Context ctx = requireContext();
        db = new DBHelper(ctx);
        prefs = ctx.getSharedPreferences("bouge", Context.MODE_PRIVATE);

        spDefi = v.findViewById(R.id.spDefi);
        tvTimer = v.findViewById(R.id.tvTimer);
        tvXp = v.findViewById(R.id.tvXp);
        tvStreak = v.findViewById(R.id.tvStreak);
        pbTimer = v.findViewById(R.id.pbTimer);
        pbDaily = v.findViewById(R.id.pbDaily);
        btnStart = v.findViewById(R.id.btnStart);

        String[] names = new String[DEFIS.length];
        for (int i = 0; i < DEFIS.length; i++) names[i] = DEFIS[i][0] + "  (+" + DEFIS[i][2] + " XP)";
        spDefi.setAdapter(new ArrayAdapter<>(ctx, android.R.layout.simple_spinner_dropdown_item, names));
        spDefi.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(android.widget.AdapterView<?> p, View view, int pos, long id) {
                if (!running) showDuration((int) DEFIS[pos][1]);
            }

            @Override
            public void onNothingSelected(android.widget.AdapterView<?> p) {
            }
        });

        btnStart.setOnClickListener(x -> {
            if (running) stopTimer(); else startTimer();
        });
        refreshStats();
    }

    private void showDuration(int sec) {
        tvTimer.setText(format(sec));
        pbTimer.setMax(sec);
        pbTimer.setProgress(0);
    }

    private String format(int sec) {
        return String.format(Locale.US, "%02d:%02d", sec / 60, sec % 60);
    }

    private void startTimer() {
        int idx = spDefi.getSelectedItemPosition();
        final int total = (int) DEFIS[idx][1];
        final String name = (String) DEFIS[idx][0];
        final int xp = (int) DEFIS[idx][2];
        running = true;
        spDefi.setEnabled(false);
        btnStart.setText("Abandonner");
        pbTimer.setMax(total);
        pbTimer.setProgress(0);

        timer = new CountDownTimer(total * 1000L, 1000) {
            @Override
            public void onTick(long ms) {
                int left = (int) Math.round(ms / 1000.0);
                tvTimer.setText(format(left));
                pbTimer.setProgress(total - left);
            }

            @Override
            public void onFinish() {
                tvTimer.setText("00:00");
                pbTimer.setProgress(total);
                finishDefi(name, xp);
            }
        }.start();
    }

    private void stopTimer() {
        if (timer != null) timer.cancel();
        running = false;
        spDefi.setEnabled(true);
        btnStart.setText("C'est parti !");
        showDuration((int) DEFIS[spDefi.getSelectedItemPosition()][1]);
    }

    private void finishDefi(String name, int gain) {
        running = false;
        spDefi.setEnabled(true);
        btnStart.setText("C'est parti !");

        db.addDefi(name, gain);
        prefs.edit().putInt("xp", prefs.getInt("xp", 0) + gain).apply();
        updateStreak();

        String uid = FirebaseAuth.getInstance().getCurrentUser().getUid();
        FirebaseFirestore.getInstance().collection("users").document(uid)
                .update("xp", FieldValue.increment(gain));

        NotificationHelper.show(requireContext(), "Défi terminé 🔥", name + " : +" + gain + " XP");
        Toast.makeText(requireContext(), "Bravo ! +" + gain + " XP", Toast.LENGTH_LONG).show();
        refreshStats();
    }

    private void updateStreak() {
        SimpleDateFormat f = new SimpleDateFormat("yyyyMMdd", Locale.US);
        Calendar c = Calendar.getInstance();
        String today = f.format(c.getTime());
        c.add(Calendar.DAY_OF_YEAR, -1);
        String yesterday = f.format(c.getTime());
        String last = prefs.getString("lastDay", "");
        int streak = prefs.getInt("streak", 0);
        if (!today.equals(last)) {
            streak = yesterday.equals(last) ? streak + 1 : 1;
            prefs.edit().putString("lastDay", today).putInt("streak", streak).apply();
        }
    }

    private void refreshStats() {
        int today = Math.min(db.countToday(), 3);
        pbDaily.setProgress(today);
        int xp = prefs.getInt("xp", 0);
        tvXp.setText("XP total : " + xp + "  ·  Niveau " + (xp / 100 + 1));
        tvStreak.setText("🔥 Série : " + prefs.getInt("streak", 0) + " jour(s)  ·  Aujourd'hui : " + today + "/3");
        if (!running) showDuration((int) DEFIS[spDefi.getSelectedItemPosition()][1]);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (timer != null) timer.cancel();
    }
}
