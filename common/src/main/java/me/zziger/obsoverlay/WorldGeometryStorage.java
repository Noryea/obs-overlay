package me.zziger.obsoverlay;

import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.rendertype.RenderType;

import java.util.List;
import java.util.Map;

/** Gives the camera's two collectors identical batch positions without sharing their vertices. */
public interface WorldGeometryStorage {
    /** Dynamic buffers can choose a different draw order from the submission order. */
    interface BatchOrder {
        int obs_overlay$priority(RenderType type);
    }

    Map<RenderType, List<SubmitNodeStorage.CustomGeometrySubmit>> obs_overlay$groups();

    void obs_overlay$pair(Map<RenderType, List<SubmitNodeStorage.CustomGeometrySubmit>> shared);
}
