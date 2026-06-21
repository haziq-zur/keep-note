package com.example.keep_note;

import android.os.Bundle;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.example.keep_note.databinding.ActivityEditNoteBinding;
import java.util.List;

public class EditNoteActivity extends AppCompatActivity {
    private ActivityEditNoteBinding binding;
    private NoteManager noteManager;
    private Note currentNote;
    private int notePosition = -1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityEditNoteBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        noteManager = new NoteManager(this);
        currentNote = (Note) getIntent().getSerializableExtra("note");
        notePosition = getIntent().getIntExtra("position", -1);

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

        List<Note> notes = noteManager.loadNotes();
        if (currentNote == null) {
            notes.add(new Note(title, content));
        } else {
            currentNote.setTitle(title);
            currentNote.setContent(content);
            currentNote.setTimestamp(System.currentTimeMillis());
            if (notePosition != -1) {
                notes.set(notePosition, currentNote);
            }
        }

        noteManager.saveNotes(notes);
        finish();
    }
}
