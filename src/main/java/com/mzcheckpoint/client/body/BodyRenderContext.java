package com.mzcheckpoint.client.body;

/** Lost-parts mask of the model that is being posed right now (render thread only). Mixins cannot see each other, so the later one (PlayerModel) reads it from here. */
public final class BodyRenderContext {
    private BodyRenderContext() {}
    public static int mask;
}
