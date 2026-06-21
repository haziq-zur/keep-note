package com.keep_note;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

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

    @Test
    public void testFullConstructorPreservesValues() {
        long timestamp = 1700000000000L;
        Note note = new Note("fixed-id", "Title", "Body", timestamp);

        assertEquals("fixed-id", note.getId());
        assertEquals("Title", note.getTitle());
        assertEquals("Body", note.getContent());
        assertEquals(timestamp, note.getTimestamp());
    }

    @Test
    public void testFullConstructorGeneratesIdWhenMissing() {
        Note emptyId = new Note("", "Title", "Body", 1L);
        Note nullId = new Note(null, "Title", "Body", 1L);

        assertNotNull(emptyId.getId());
        assertNotNull(nullId.getId());
        assertTrue(!emptyId.getId().isEmpty());
        assertTrue(!nullId.getId().isEmpty());
    }

    @Test
    public void testSetIdAndTimestamp() {
        Note note = new Note("Title", "Body");
        note.setId("manual-id");
        note.setTimestamp(12345L);

        assertEquals("manual-id", note.getId());
        assertEquals(12345L, note.getTimestamp());
    }
}
