package me.zziger.obsoverlay.modules;

import com.sun.jna.Pointer;
import com.sun.jna.ptr.PointerByReference;
import com.sun.jna.win32.StdCallLibrary;

public interface MinHook extends StdCallLibrary {
    int MH_OK = 0;
    int MH_ERROR_ALREADY_INITIALIZED = 1;

    interface wglSwapBuffers extends StdCallCallback {
        boolean callback(Pointer hDc);
    }

    int MH_Initialize();
    int MH_CreateHook(Pointer method, wglSwapBuffers hook, PointerByReference origMethod);
    int MH_EnableHook(Pointer method);
    int MH_RemoveHook(Pointer method);
}
