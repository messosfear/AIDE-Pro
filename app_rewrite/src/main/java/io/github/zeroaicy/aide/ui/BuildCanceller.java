package io.github.zeroaicy.aide.ui;

import android.content.Context;
import android.widget.Toast;
import com.aide.ui.ServiceContainer;
import com.aide.ui.build.BuildService;
import com.aide.ui.build.packagingservice.IExternalPackagingService;
import java.lang.reflect.Field;

public final class BuildCanceller {

    private BuildCanceller() {}

    public static void cancel() {
        BuildService buildService = ServiceContainer.getBuildService();

        // The packaging service reports cancellation as a build error; suppress that
        // report until the next build resets the flag in the progress dialog.
        buildService.Ws(true);
        cancelPackaging(buildService);

        try {
            buildService.QX();
        } catch (Throwable ignored) {
        }
        try {
            ServiceContainer.getEngineService().yO();
        } catch (Throwable ignored) {
        }

        try {
            buildService.J0(null, null, 0, 0);
        } catch (Throwable ignored) {
        }

        Context context = ServiceContainer.getMainActivity();
        if (context == null) {
            context = ServiceContainer.getContext();
        }
        if (context != null) {
            Toast.makeText(context, "Build cancelled", Toast.LENGTH_SHORT).show();
        }
    }

    private static void cancelPackaging(BuildService buildService) {
        try {
            Object currentBuildService = getField(buildService, "DW");
            if (currentBuildService == null) {
                return;
            }
            Object packagingWrapper = findPackagingWrapper(currentBuildService);
            if (packagingWrapper == null) {
                return;
            }
            Object packagingService = getField(packagingWrapper, "DW");
            if (packagingService instanceof IExternalPackagingService) {
                ((IExternalPackagingService) packagingService).Hl();
            }
        } catch (Throwable ignored) {
        }
    }

    private static Object findPackagingWrapper(Object target) {
        for (String name : new String[] { "packagingService", "Hw", "j6", "FH" }) {
            Object value = getField(target, name);
            if (value != null && "com.aide.ui.build.android.n".equals(value.getClass().getName())) {
                return value;
            }
        }
        return null;
    }

    private static Object getField(Object target, String name) {
        Class<?> type = target.getClass();
        while (type != null) {
            try {
                Field field = type.getDeclaredField(name);
                field.setAccessible(true);
                return field.get(target);
            } catch (NoSuchFieldException e) {
                type = type.getSuperclass();
            } catch (Throwable ignored) {
                return null;
            }
        }
        return null;
    }
}
