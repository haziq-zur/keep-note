package com.keep_note;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import java.io.File;
import java.util.List;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class NoteManagerInstrumentedTest {
    private Context appContext;
    private File notesFile;

    @Before
    public void setUp() {
        appContext = InstrumentationRegistry.getInstrumentation().getTargetContext();
        notesFile = new File(appContext.getFilesDir(), "notes_metadata.json");
        if (notesFile.exists()) {
            assertTrue(notesFile.delete());
        }
    }

    @After
    public void tearDown() {
        if (notesFile.exists()) {
            assertTrue(notesFile.delete());
        }
    }

    @Test
    public void createUpdateDeleteSearchAndPersistence_workThroughNativeBackend() {
        NoteManager manager = new NoteManager(appContext);
        assertTrue(manager.isNativeBackendAvailable());

        assertTrue(manager.createNote("Alpha", "First body"));
        assertTrue(manager.createNote("Beta", "Second body"));

        List<Note> initial = manager.loadNotes();
        assertEquals(2, initial.size());

        Note alpha = findByTitle(initial, "Alpha");
        assertNotNull(alpha);

        assertTrue(manager.updateNote(alpha, "Alpha Updated", "Body Changed"));

        List<Note> searchUpdated = manager.searchNotes("updated");
        assertEquals(1, searchUpdated.size());
        assertEquals("Alpha Updated", searchUpdated.get(0).getTitle());

        String deleteId = searchUpdated.get(0).getId();
        assertTrue(manager.deleteNote(deleteId));

        List<Note> afterDelete = manager.loadNotes();
        assertEquals(1, afterDelete.size());
        assertEquals("Beta", afterDelete.get(0).getTitle());

        NoteManager reloaded = new NoteManager(appContext);
        List<Note> persisted = reloaded.loadNotes();
        assertEquals(1, persisted.size());
        assertEquals("Beta", persisted.get(0).getTitle());
    }

    @Test
    public void malformedSerializedPayload_doesNotCrashAndLoadsAsEmpty() {
        NoteManager manager = new NoteManager(appContext);
        assertTrue(manager.isNativeBackendAvailable());

        assertTrue(manager.saveNativeSerializedNotes("invalid\tpayload\nmalformed"));

        List<Note> notes = manager.loadNotes();
        assertTrue(notes.isEmpty());
    }

    @Test
    public void specialCharacters_roundTripCorrectly() {
        NoteManager manager = new NoteManager(appContext);
        assertTrue(manager.isNativeBackendAvailable());

        String title = "Tab\tSlash\\Title";
        String content = "Line1\nLine2 \"quoted\"";

        assertTrue(manager.createNote(title, content));

        List<Note> notes = manager.loadNotes();
        assertEquals(1, notes.size());
        assertEquals(title, notes.get(0).getTitle());
        assertEquals(content, notes.get(0).getContent());
    }

    @Test
    public void saveNotes_andLoadNativeSerializedNotes_roundTrip() {
        NoteManager manager = new NoteManager(appContext);
        assertTrue(manager.isNativeBackendAvailable());

        List<Note> notes = java.util.Arrays.asList(
                new Note("id-1", "Title One", "Body One", 1L),
                new Note("id-2", "Title Two", "Body Two", 2L));

        manager.saveNotes(notes);

        String serialized = manager.loadNativeSerializedNotes();
        assertNotNull(serialized);
        assertTrue(serialized.contains("id-1"));
        assertTrue(serialized.contains("Title Two"));

        List<Note> loaded = manager.loadNotes();
        assertEquals(2, loaded.size());
    }

    @Test
    public void saveNativeSerializedNotes_validPayload_loadsExpectedNotes() {
        NoteManager manager = new NoteManager(appContext);
        assertTrue(manager.isNativeBackendAvailable());

        String payload = "id-a\tTitle A\tContent A\t100\n" +
                "id-b\tTitle B\tContent B\t200";
        assertTrue(manager.saveNativeSerializedNotes(payload));

        List<Note> loaded = manager.loadNotes();
        assertEquals(2, loaded.size());
    }

    @Test
    public void updateAndDelete_invalidInput_returnsFalse() {
        NoteManager manager = new NoteManager(appContext);
        assertTrue(manager.isNativeBackendAvailable());

        assertFalse(manager.updateNote(null, "x", "y"));
        assertFalse(manager.deleteNote(null));
        assertFalse(manager.deleteNote(""));
        assertFalse(manager.deleteNote("missing-id"));
    }

    @Test
    public void searchNotes_emptyQuery_returnsAll() {
        NoteManager manager = new NoteManager(appContext);
        assertTrue(manager.isNativeBackendAvailable());

        assertTrue(manager.createNote("Alpha", "One"));
        assertTrue(manager.createNote("Beta", "Two"));

        List<Note> all = manager.searchNotes("");
        assertEquals(2, all.size());
    }

    @Test
    public void getNotesFile_pointsToInternalStorage() {
        NoteManager manager = new NoteManager(appContext);
        File file = manager.getNotesFile();
        assertNotNull(file);
        assertTrue(file.getAbsolutePath().contains(appContext.getFilesDir().getAbsolutePath()));
    }

    private Note findByTitle(List<Note> notes, String title) {
        for (Note note : notes) {
            if (title.equals(note.getTitle())) {
                return note;
            }
        }
        return null;
    }
}
