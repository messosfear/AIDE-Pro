package abcd;

import com.aide.ui.ServiceContainer;
import com.aide.ui.build.BuildService;
import io.github.zeroaicy.aide.ui.BuildCanceller;

public class dd extends hd implements BuildService.BuildListener {

    @Override
    public void FH() {
        I();
    }

    @Override
    public void Mz() {
        ServiceContainer.getBuildService().we(this);
    }

    @Override
    public String Sf() {
        return ServiceContainer.getBuildService().v5();
    }

    @Override
    public boolean ca() {
        return ServiceContainer.getBuildService().tp();
    }

    @Override
    public void cn() {
        BuildCanceller.cancel();
    }

    @Override
    public int dx() {
        return ServiceContainer.getBuildService().Zo();
    }

    @Override
    public int ef() {
        return ServiceContainer.getBuildService().VH();
    }

    @Override
    public void g3() {
        BuildService buildService = ServiceContainer.getBuildService();
        buildService.Ws(false);
        buildService.FH(this);
    }

    @Override
    public boolean ro() {
        return true;
    }

    @Override
    public String vJ() {
        return "Building " + ServiceContainer.getBuildService().Hw() + "...";
    }
}
