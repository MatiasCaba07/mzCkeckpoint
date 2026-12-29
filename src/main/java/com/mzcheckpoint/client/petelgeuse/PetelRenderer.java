package com.mzcheckpoint.client.petelgeuse;

import com.mzcheckpoint.petelgeuse.Petelgeuse;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import software.bernie.geckolib.constant.dataticket.DataTicket;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.base.GeoRenderState;

/** Un solo jefe, dos modelos independientes (humano y aracnido). Para el modelo definitivo basta cambiar los archivos. */
public final class PetelRenderer<R extends LivingEntityRenderState & GeoRenderState> extends GeoEntityRenderer<Petelgeuse, R> {
    public PetelRenderer(EntityRendererProvider.Context context) {
        super(context, new Model());
        shadowRadius = 0.6f;
    }

    /** La forma aracnida es mucho mas ancha que su caja de golpe: no se recorta por ella. */
    @Override
    public boolean shouldRender(Petelgeuse boss, Frustum frustum, double x, double y, double z) {
        return boss.distanceToSqr(x, y, z) < 128 * 128;
    }

    /**
     * La forma aracnida usa las mismas manos como patas: el cubo invertido del contorno necesita descarte de caras
     * traseras, si no envuelve cada pata en violeta. El modelo humano sigue igual (capas de piel con transparencia).
     */
    @Override
    public RenderType getRenderType(R state, Identifier texture) {
        return Model.spider(state) ? RenderTypes.entitySolid(texture) : super.getRenderType(state, texture);
    }

    private static final class Model extends GeoModel<Petelgeuse> {
        private static final DataTicket<Boolean> SPIDER = DataTicket.create("mzcheckpoint_petel_spider", Boolean.class);

        private static Identifier id(String path) { return Identifier.fromNamespaceAndPath("mzcheckpoint", path); }
        private static String name(boolean spider) { return spider ? "petelgeuse_spider" : "petelgeuse"; }
        private static boolean spider(GeoRenderState s) { return Boolean.TRUE.equals(s.getGeckolibData(SPIDER)); }

        @Override public void addAdditionalStateData(Petelgeuse boss, Object related, GeoRenderState state) { state.addGeckolibData(SPIDER, boss.isSpider()); }
        @Override public Identifier getModelResource(GeoRenderState state) { return id("entity/" + name(spider(state))); }
        @Override public Identifier getTextureResource(GeoRenderState state) { return id("textures/entity/" + name(spider(state)) + ".png"); }
        @Override public Identifier getAnimationResource(Petelgeuse boss) { return id("entity/" + name(boss.isSpider())); }
    }
}
