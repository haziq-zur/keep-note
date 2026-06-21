package com.example.keep_note;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

import org.junit.Test;

public class NoteTest {

    @Test
    public void testCreateNote() {
        String title = "Test Title";
        String content = "Test Content";
        Note note = new Note(title, content);

        assertNotNull(note.getId());
        assertEquals(title, note.getTitle());
        assertEquals(content, note.getContent());
    }

    @Test
    public void testEditNote() {
        Note note = new Note("Original Title", "Original Content");

        String newTitle = "Updated Title";
        String newContent = "Updated Content";

        note.setTitle(newTitle);
        note.setContent(newContent);

        assertEquals(newTitle, note.getTitle());
        assertEquals(newContent, note.getContent());
    }
}
