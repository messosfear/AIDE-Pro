package com.aide.ui.build.android;

import com.aide.ui.ServiceContainer;
import io.github.zeroaicy.aide.ui.BuildCanceller;

public class CancellableAndroidProjectBuildService extends AndroidProjectBuildService {

    private volatile boolean cancelled;

    public void cancel() {
        this.cancelled = true;
        BuildCanceller.cancelAndroidTasks(this);
        BuildCanceller.cancelPackaging(this);
    }

    @Override
    public void DW() {
        this.cancelled = false;
        super.DW();
    }

    @Override
    public void Zo() {
        cancel();
        super.Zo();
    }

    @Override
    public void gn() {
        cancel();
        super.gn();
    }

    @Override
    public void FH(boolean z) {
        if (this.cancelled) {
            return;
        }
        super.FH(z);
    }

    @Override
    public void Hw(String message) {
        if (this.cancelled) {
            return;
        }
        super.Hw(message);
    }

    @Override
    public void startCompile() {
        if (this.cancelled && !ServiceContainer.getBuildService().tp()) {
            return;
        }
        this.cancelled = false;
        super.startCompile();
    }
}
