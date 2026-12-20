package com.bouge.app;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class RegisterActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        EditText etPseudo = findViewById(R.id.etPseudo);
        EditText etEmail = findViewById(R.id.etEmail);
        EditText etPassword = findViewById(R.id.etPassword);
        RadioButton rbOrganizer = findViewById(R.id.rbOrganizer);
        Button btn = findViewById(R.id.btnRegister);

        btn.setOnClickListener(v -> {
            String pseudo = etPseudo.getText().toString().trim();
            String email = etEmail.getText().toString().trim();
            String pass = etPassword.getText().toString();
            if (pseudo.isEmpty() || email.isEmpty() || pass.length() < 6) {
                Toast.makeText(this, "Pseudo, email et mot de passe (6+) obligatoires", Toast.LENGTH_SHORT).show();
                return;
            }
            String role = rbOrganizer.isChecked() ? "ORGANISATEUR" : "JOUEUR";
            btn.setEnabled(false);
            FirebaseAuth.getInstance().createUserWithEmailAndPassword(email, pass)
                    .addOnCompleteListener(t -> {
                        if (!t.isSuccessful()) {
                            btn.setEnabled(true);
                            Toast.makeText(this, "Inscription échouée : " + (t.getException() != null
                                    ? t.getException().getMessage() : ""), Toast.LENGTH_LONG).show();
                            return;
                        }
                        FirebaseUser u = FirebaseAuth.getInstance().getCurrentUser();
                        Map<String, Object> doc = new HashMap<>();
                        doc.put("pseudo", pseudo);
                        doc.put("email", email);
                        doc.put("role", role);
                        doc.put("xp", 0L);
                        FirebaseFirestore.getInstance().collection("users").document(u.getUid()).set(doc);

                        getSharedPreferences("bouge", Context.MODE_PRIVATE).edit()
                                .putString("pseudo", pseudo).putString("role", role).putInt("xp", 0).apply();

                        Intent i = new Intent(this, MainActivity.class);
                        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                        startActivity(i);
                    });
        });
    }
}
