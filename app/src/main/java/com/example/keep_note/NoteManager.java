package com.example.keep_note;

import android.content.Context;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;

public class NoteManager {
    private static final String FILE_NAME = "notes_metadata.json";
    private final Context context;
    private final Gson gson;

    public NoteManager(Context context) {
        this.context = context;
        this.gson = new Gson();
    }

    public List<Note> loadNotes() {
        File file = new File(context.getFilesDir(), FILE_NAME);
        if (!file.exists()) {
            return new ArrayList<>();
        }
        try (FileReader reader = new FileReader(file)) {
            Type listType = new TypeToken<ArrayList<Note>>() {}.getType();
            List<Note> notes = gson.fromJson(reader, listType);
            return notes != null ? notes : new ArrayList<>();
        } catch (IOException e) {
            e.printStackTrace();
            return new ArrayList<>();
        }
    }

    public void saveNotes(List<Note> notes) {
        File file = new File(context.getFilesDir(), FILE_NAME);
        try (FileWriter writer = new FileWriter(file)) {
            gson.toJson(notes, writer);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public File getNotesFile() {
        return new File(context.getFilesDir(), FILE_NAME);
    }
}
