package com.example.campusfix.ui.common;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.content.res.Configuration;

import org.junit.Test;

public class SystemBarsTest {

    @Test
    public void isNight_nightBitSet_returnsTrue() {
        int uiMode = Configuration.UI_MODE_TYPE_NORMAL | Configuration.UI_MODE_NIGHT_YES;

        assertTrue(SystemBars.isNight(uiMode));
    }

    @Test
    public void isNight_nightBitNotSet_returnsFalse() {
        int uiMode = Configuration.UI_MODE_TYPE_NORMAL | Configuration.UI_MODE_NIGHT_NO;

        assertFalse(SystemBars.isNight(uiMode));
    }
}