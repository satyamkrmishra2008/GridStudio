package com.satyammishra.gridstudio.ui;

import android.widget.SeekBar;

/** No-op adapter so callers only override what they need. */
public abstract class SimpleSeekListener implements SeekBar.OnSeekBarChangeListener {

    @Override
    public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
    }

    @Override
    public void onStartTrackingTouch(SeekBar seekBar) {
    }

    @Override
    public void onStopTrackingTouch(SeekBar seekBar) {
    }
}
