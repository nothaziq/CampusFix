package com.campusfix.entity;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import org.junit.Test;
public class CommentVisibilityTest {
    private Student student() {
        return new Student("Ayesha Khan", "ayesha@example.edu", "hash",
                "242001", "BSSE", 5);
    }
    private Staff staff() {
        return new Staff("Bilal Ahmed", "bilal@example.edu", "hash",
                "E-101", "Plumbing");
    }
    private Admin admin() {
        return new Admin("Sara Malik", "sara@example.edu", "hash", 1);
    }
    @Test
    public void isVisibleTo_publicComment_visibleToStudent() {
        Comment comment = new Comment(staff(), "We are on it", false);
        assertTrue(comment.isVisibleTo(student()));
    }
    @Test
    public void isVisibleTo_internalComment_hiddenFromStudent() {
        Comment comment = new Comment(staff(), "Needs a new valve", true);
        assertFalse(comment.isVisibleTo(student()));
    }
    @Test
    public void isVisibleTo_internalComment_visibleToStaff() {
        Comment comment = new Comment(staff(), "Needs a new valve", true);
        assertTrue(comment.isVisibleTo(staff()));
    }
    @Test
    public void isVisibleTo_internalComment_visibleToAdmin() {
        Comment comment = new Comment(staff(), "Needs a new valve", true);
        assertTrue(comment.isVisibleTo(admin()));
    }
}
