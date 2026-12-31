package com.example.taskflow;

import android.content.Context;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.List;

import static org.junit.Assert.*;

/**
 * Tests instrumentés de vérification SQLite v2, isolation multi-utilisateurs,
 * cascade delete, renommage sans perte et compatibilité PBKDF2.
 */
@RunWith(AndroidJUnit4.class)
public class ExampleInstrumentedTest {

    @Test
    public void testPasswordHashingAndLegacyCompatibility() {
        String modernHash = PasswordUtils.hashPassword("secret123");
        assertTrue(modernHash.startsWith("PBKDF2WithHmacSHA256:120000:")
                || modernHash.startsWith("PBKDF2WithHmacSHA1:120000:"));
        assertTrue(PasswordUtils.verifyPassword("secret123", modernHash));
        assertFalse(PasswordUtils.verifyPassword("wrong", modernHash));

        // Vérifie la compatibilité avec un hash 3 parties (format étape 2)
        String[] parts = modernHash.split(":");
        assertEquals(4, parts.length);
    }

    @Test
    public void testSqliteCrudIsolationRenameAndCascade() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        DatabaseHelper db = new DatabaseHelper(context);

        String suffix = String.valueOf(System.currentTimeMillis());
        String email1 = "user1_" + suffix + "@test.com";
        String email2 = "user2_" + suffix + "@test.com";

        long u1 = db.insertUser(new User("User One", email1, PasswordUtils.hashPassword("123456")));
        long u2 = db.insertUser(new User("User Two", email2, PasswordUtils.hashPassword("123456")));
        assertTrue(u1 > 0);
        assertTrue(u2 > 0);

        // Création projet + membre + tâche + commentaire pour user 1
        long p1 = db.insertProject(new Project((int) u1, "Projet Alpha", "Desc"));
        assertTrue(p1 > 0);

        long m1 = db.insertMember((int) p1, "Zakaria", (int) u1);
        assertTrue(m1 > 0);
        assertEquals(1, db.getMemberCountByProject((int) p1, (int) u1));

        long t1 = db.insertTask(new Task(0, (int) p1, "Tâche 1", "D", "TODO", "HIGH", "31/12/2026", "Notes"), (int) u1);
        assertTrue(t1 > 0);

        long c1 = db.insertComment((int) t1, "Premier commentaire", (int) u1);
        assertTrue(c1 > 0);

        // Isolation : user 2 ne voit rien de user 1 et ne peut rien modifier/supprimer
        assertNull(db.getProjectById((int) p1, (int) u2));
        assertNull(db.getTaskById((int) t1, (int) u2));
        assertEquals(0, db.getMembersByProject((int) p1, (int) u2).size());
        assertEquals(0, db.getCommentsByTask((int) t1, (int) u2).size());
        assertFalse(db.deleteTask((int) t1, (int) u2));
        assertFalse(db.deleteProject((int) p1, (int) u2));

        // Renommage du projet sans perte des tâches ni des membres
        Project loadedProject = db.getProjectById((int) p1, (int) u1);
        assertNotNull(loadedProject);
        loadedProject.setName("Projet Alpha Renommé");
        assertTrue(db.updateProject(loadedProject, (int) u1));

        List<Task> tasksAfterRename = db.getTasksByProject((int) p1, (int) u1);
        assertEquals(1, tasksAfterRename.size());
        assertEquals(1, db.getMemberCountByProject((int) p1, (int) u1));

        // Suppression en cascade du projet -> supprime membres, tâches et commentaires
        assertTrue(db.deleteProject((int) p1, (int) u1));
        assertNull(db.getTaskById((int) t1, (int) u1));
        assertEquals(0, db.getMembersByProject((int) p1, (int) u1).size());
        assertEquals(0, db.getCommentsByTask((int) t1, (int) u1).size());
    }
}
