package com.keelson.app.store;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.io.FilenameFilter;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class StoreTest {
    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    @Test
    public void savedProgressLoadsBack() throws Exception {
        File dir = tmp.getRoot();
        Progress p = new Progress();
        p.goal = 90;
        Store.write(dir, ProgressCodec.encode(p));
        assertEquals(90, Store.load(dir).goal);
        assertTrue(Store.canSave());
    }

    @Test
    public void unreadableFileIsMovedAsideNotOverwritten() throws Exception {
        File dir = tmp.getRoot();
        File bad = new File(dir, "progress.txt");
        assertTrue(bad.mkdir());
        assertTrue(new File(bad, "inside").createNewFile());
        Progress p = Store.load(dir);
        assertEquals(new Progress().goal, p.goal);
        assertFalse(bad.exists());
        String[] aside = dir.list(new FilenameFilter() {
            @Override
            public boolean accept(File d, String n) {
                return n.startsWith("progress.unreadable");
            }
        });
        assertEquals(1, aside.length);
        assertTrue(new File(dir, aside[0] + "/inside").exists());
        assertTrue(Store.canSave());
    }
}
