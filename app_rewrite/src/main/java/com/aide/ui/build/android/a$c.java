//
// Decompiled by Jadx - 772ms
//
package com.aide.ui.build.android;

import abcd.hy;
import com.aide.engine.SyntaxError;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;

class a$c extends FutureTask<Map<String, List<SyntaxError>>> {

    private static boolean jw;

    private static boolean mb;

    @hy
    final a WB;


    /* JADX WARN: 'super' call moved to the top of the method (can break code semantics) */
    public a$c(a aVar, a$a aVar2) {
        super(aVar2);
        try {
            this.WB = aVar;
        } catch (Throwable th) {
            if( th instanceof Error) throw (Error) th;
			throw new Error(th);
        }
    }

    @Override
    protected void done() {
        try {
            if (isCancelled()) {
                return;
            }
            try {
                Map<String, List<SyntaxError>> map = get();
                if (map == null) {
                    a.j6(this.WB);
                } else {
                    a.DW(this.WB, map);
                }
            } catch (InterruptedException unused) {
                a.FH(this.WB);
            } catch (ExecutionException e) {
                a.Hw(this.WB, e.getCause());
            }
        } catch (Throwable th) {
            
            if( th instanceof Error) throw (Error) th;             throw new Error(th);
        }
    }
}

