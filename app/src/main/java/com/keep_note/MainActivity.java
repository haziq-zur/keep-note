package com.keep_note;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.keep_note.databinding.ActivityMainBinding;
import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.android.gms.auth.api.signin.GoogleSignInClient;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;
import com.google.android.gms.common.api.Scope;
import com.google.api.client.googleapis.extensions.android.gms.auth.GoogleAccountCredential;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import com.google.api.services.drive.Drive;
import com.google.api.services.drive.DriveScopes;
import java.util.Collections;

public class MainActivity extends AppCompatActivity {
    private static final int RC_SIGN_IN = 400;
    private ActivityMainBinding binding;
    private NoteAdapter adapter;
    private NoteManager noteManager;
    private DriveServiceHelper driveServiceHelper;
    private String currentQuery = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        noteManager = new NoteManager(this);
        setupRecyclerView();
        setupSearch();

        binding.fabAdd.setOnClickListener(v -> {
            startActivity(new Intent(this, EditNoteActivity.class));
        });

        binding.fabUpload.setOnClickListener(v -> {
            requestSignIn();
        });
    }

    private void setupRecyclerView() {
        adapter = new NoteAdapter(
                noteManager.loadNotes(),
                (note, position) -> {
                    Intent intent = new Intent(this, EditNoteActivity.class);
                    intent.putExtra("note", note);
                    intent.putExtra("position", position);
                    startActivity(intent);
                },
                (note, position) -> showDeleteDialog(note));
        binding.recyclerView.setLayoutManager(new LinearLayoutManager(this));
        binding.recyclerView.setAdapter(adapter);
    }

    private void setupSearch() {
        binding.searchView.setOnQueryTextListener(new androidx.appcompat.widget.SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                currentQuery = query != null ? query : "";
                applySearch();
                return true;
            }

            @Override
            public boolean onQueryTextChange(String newText) {
                currentQuery = newText != null ? newText : "";
                applySearch();
                return true;
            }
        });
    }

    private void applySearch() {
        adapter.updateNotes(noteManager.searchNotes(currentQuery));
    }

    private void showDeleteDialog(Note note) {
        if (note == null) {
            return;
        }

        String title = note.getTitle() != null && !note.getTitle().isEmpty() ? note.getTitle() : "this note";
        new AlertDialog.Builder(this)
                .setTitle("Delete note")
                .setMessage("Delete \"" + title + "\"?")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete", (dialog, which) -> {
                    boolean deleted = noteManager.deleteNote(note.getId());
                    if (!deleted) {
                        Toast.makeText(this, "Unable to delete note", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    applySearch();
                })
                .show();
    }

    @Override
    protected void onResume() {
        super.onResume();
        applySearch();
    }

    private void requestSignIn() {
        GoogleSignInOptions gso = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestEmail()
                .requestScopes(new Scope(DriveScopes.DRIVE_FILE))
                .build();
        GoogleSignInClient client = GoogleSignIn.getClient(this, gso);
        startActivityForResult(client.getSignInIntent(), RC_SIGN_IN);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == RC_SIGN_IN) {
            handleSignInResult(data);
        }
    }

    private void handleSignInResult(Intent data) {
        GoogleSignIn.getSignedInAccountFromIntent(data)
                .addOnSuccessListener(this, googleAccount -> {
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }
                    initializeDriveClient(googleAccount);
                    uploadNotesToDrive();
                })
                .addOnFailureListener(this, e -> {
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }
                    Toast.makeText(this, "Sign in failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    private void initializeDriveClient(GoogleSignInAccount account) {
        GoogleAccountCredential credential = GoogleAccountCredential.usingOAuth2(
                this, Collections.singleton(DriveScopes.DRIVE_FILE));
        credential.setSelectedAccount(account.getAccount());

        Drive googleDriveService = new Drive.Builder(
                new NetHttpTransport(),
                new GsonFactory(),
                credential)
                .setApplicationName("Keep Note")
                .build();

        driveServiceHelper = new DriveServiceHelper(googleDriveService);
    }

    private void uploadNotesToDrive() {
        if (driveServiceHelper == null) return;

        driveServiceHelper.uploadFile(noteManager.getNotesFile())
                .addOnSuccessListener(this, fileId -> {
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }
                    Toast.makeText(this, "Uploaded to Drive! File ID: " + fileId, Toast.LENGTH_LONG).show();
                })
                .addOnFailureListener(this, e -> {
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }
                    Toast.makeText(this, "Upload failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (driveServiceHelper != null) {
            driveServiceHelper.shutdown();
        }
        binding = null;
    }
}
