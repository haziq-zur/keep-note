package com.keep_note;

import android.content.Context;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.io.File;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;

public class NoteManager {
    private static final String FILE_NAME = "notes_metadata.json";
    private static final boolean NATIVE_BACKEND_AVAILABLE;
    private static final Type NOTE_LIST_TYPE = new TypeToken<ArrayList<Note>>() {}.getType();

    static {
        boolean loaded;
        try {
            System.loadLibrary("keep_note");
            loaded = true;
        } catch (UnsatisfiedLinkError e) {
            loaded = false;
        }
        NATIVE_BACKEND_AVAILABLE = loaded;
    }

    private static native String nativeLoadSerializedNotes(String filePath);
    private static native boolean nativeSaveSerializedNotes(String filePath, String payload);
    private static native boolean nativeCreateNote(String filePath, String id, String title, String content, long timestamp);
    private static native boolean nativeUpdateNote(String filePath, String id, String title, String content, long timestamp);
    private static native boolean nativeDeleteNote(String filePath, String id);
    private static native String nativeSearchNotes(String filePath, String query);
    private static native String nativeLoadNotesJson(String filePath);
    private static native String nativeSearchNotesJson(String filePath, String query);

    private final Context context;
    private final Gson gson;

    public NoteManager(Context context) {
        this.context = context;
        this.gson = new Gson();
    }

    public List<Note> loadNotes() {
        if (!NATIVE_BACKEND_AVAILABLE) {
            return new ArrayList<>();
        }

        return parseNotesJson(nativeLoadNotesJson(getNotesFile().getAbsolutePath()));
    }

    public void saveNotes(List<Note> notes) {
        if (!NATIVE_BACKEND_AVAILABLE) {
            return;
        }

        List<Note> safeNotes = notes != null ? notes : new ArrayList<>();
        nativeSaveSerializedNotes(getNotesFile().getAbsolutePath(), serializeNativePayload(safeNotes));
    }

    public boolean createNote(String title, String content) {
        Note note = new Note(title, content);
        if (NATIVE_BACKEND_AVAILABLE) {
            return nativeCreateNote(
                    getNotesFile().getAbsolutePath(),
                    note.getId(),
                    note.getTitle(),
                    note.getContent(),
                    note.getTimestamp());
        }
        return false;
    }

    public boolean updateNote(Note existingNote, String newTitle, String newContent) {
        if (existingNote == null || existingNote.getId() == null || existingNote.getId().isEmpty()) {
            return false;
        }

        long updatedTimestamp = System.currentTimeMillis();
        if (NATIVE_BACKEND_AVAILABLE) {
            return nativeUpdateNote(
                    getNotesFile().getAbsolutePath(),
                    existingNote.getId(),
                    newTitle,
                    newContent,
                    updatedTimestamp);
        }
        return false;
    }

    public boolean deleteNote(String noteId) {
        if (noteId == null || noteId.isEmpty()) {
            return false;
        }

        if (NATIVE_BACKEND_AVAILABLE) {
            return nativeDeleteNote(getNotesFile().getAbsolutePath(), noteId);
        }
        return false;
    }

    public List<Note> searchNotes(String query) {
        String safeQuery = query != null ? query : "";
        if (NATIVE_BACKEND_AVAILABLE) {
            String payload = nativeSearchNotesJson(getNotesFile().getAbsolutePath(), safeQuery);
            return parseNotesJson(payload);
        }

        return new ArrayList<>();
    }

    private List<Note> parseNotesJson(String payload) {
        if (payload == null || payload.trim().isEmpty()) {
            return new ArrayList<>();
        }

        try {
            List<Note> notes = gson.fromJson(payload, NOTE_LIST_TYPE);
            return notes != null ? notes : new ArrayList<>();
        } catch (Exception e) {
            e.printStackTrace();
            return new ArrayList<>();
        }
    }

    public File getNotesFile() {
        return new File(context.getFilesDir(), FILE_NAME);
    }

    public boolean isNativeBackendAvailable() {
        return NATIVE_BACKEND_AVAILABLE;
    }

    public String loadNativeSerializedNotes() {
        if (!NATIVE_BACKEND_AVAILABLE) {
            return "";
        }
        return nativeLoadSerializedNotes(getNotesFile().getAbsolutePath());
    }

    public boolean saveNativeSerializedNotes(String serializedNotes) {
        if (!NATIVE_BACKEND_AVAILABLE) {
            return false;
        }
        return nativeSaveSerializedNotes(getNotesFile().getAbsolutePath(), serializedNotes != null ? serializedNotes : "");
    }

    private String serializeNativePayload(List<Note> notes) {
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < notes.size(); i++) {
            Note note = notes.get(i);
            if (note == null) {
                continue;
            }

            builder.append(escapeField(note.getId() != null ? note.getId() : ""))
                    .append('\t')
                    .append(escapeField(note.getTitle() != null ? note.getTitle() : ""))
                    .append('\t')
                    .append(escapeField(note.getContent() != null ? note.getContent() : ""))
                    .append('\t')
                    .append(note.getTimestamp());

            if (i + 1 < notes.size()) {
                builder.append('\n');
            }
        }

        return builder.toString();
    }

    private String escapeField(String value) {
        StringBuilder escaped = new StringBuilder(value.length());
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c == '\\') {
                escaped.append("\\\\");
            } else if (c == '\t') {
                escaped.append("\\t");
            } else if (c == '\n') {
                escaped.append("\\n");
            } else {
                escaped.append(c);
            }
        }
        return escaped.toString();
    }

}
