package io.github.zeroaicy.aide.ui;

import android.content.Context;
import android.widget.Toast;
import com.aide.ui.ServiceContainer;
import com.aide.ui.build.BuildService;
import com.aide.ui.build.packagingservice.IExternalPackagingService;
import java.lang.reflect.Field;
import java.util.Collection;
import java.util.concurrent.Future;

public final class BuildCanceller {

    private BuildCanceller() {}

    public static void cancel() {
        BuildService buildService = ServiceContainer.getBuildService();

        // The packaging service reports cancellation as a build error; suppress that
        // report until the next build resets the flag in the progress dialog.
        buildService.Ws(true);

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

    public static void cancelPackaging(Object currentBuildService) {
        try {
            Object packagingWrapper = findPackagingWrapper(currentBuildService);
            if (packagingWrapper == null) {
                return;
            }
            try {
                Object pending = getField(packagingWrapper, "FH");
                if (pending instanceof Collection) {
                    ((Collection<?>) pending).clear();
                }
            } catch (Throwable ignored) {
            }
            Object packagingService = getField(packagingWrapper, "DW");
            if (packagingService instanceof IExternalPackagingService) {
                ((IExternalPackagingService) packagingService).Hl();
            }
        } catch (Throwable ignored) {
        }
    }

    public static void cancelAndroidTasks(Object service) {
        cancelFuture(getField(service, "j6"), "curFutureTask");
        cancelFuture(getField(service, "DW"), "DW");
        cancelFuture(getField(service, "FH"), "DW");
    }

    private static void cancelFuture(Object target, String fieldName) {
        if (target == null) {
            return;
        }
        Object value = getField(target, fieldName);
        if (value instanceof Future) {
            ((Future<?>) value).cancel(true);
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
