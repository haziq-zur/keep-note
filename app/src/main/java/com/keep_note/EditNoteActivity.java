package com.keep_note;

import android.os.Bundle;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.keep_note.databinding.ActivityEditNoteBinding;

public class EditNoteActivity extends AppCompatActivity {
    private ActivityEditNoteBinding binding;
    private NoteManager noteManager;
    private Note currentNote;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityEditNoteBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        noteManager = new NoteManager(this);
        currentNote = (Note) getIntent().getSerializableExtra("note");

        if (currentNote != null) {
            binding.editTextTitle.setText(currentNote.getTitle());
            binding.editTextContent.setText(currentNote.getContent());
        }

        binding.buttonSave.setOnClickListener(v -> saveNote());
    }

    private void saveNote() {
        String title = binding.editTextTitle.getText().toString().trim();
        String content = binding.editTextContent.getText().toString().trim();

        if (title.isEmpty()) {
            Toast.makeText(this, "Title cannot be empty", Toast.LENGTH_SHORT).show();
            return;
        }

        boolean didSave;
        if (currentNote == null) {
            didSave = noteManager.createNote(title, content);
        } else {
            didSave = noteManager.updateNote(currentNote, title, content);
        }

        if (!didSave) {
            Toast.makeText(this, "Unable to save note", Toast.LENGTH_SHORT).show();
            return;
        }

        finish();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        binding = null;
    }
}
