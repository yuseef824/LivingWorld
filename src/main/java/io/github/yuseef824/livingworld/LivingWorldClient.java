package io.github.yuseef824.livingworld;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.render.entity.model.EntityModelLayers;
import net.minecraft.client.render.entity.model.ZombieEntityModel;
import net.minecraft.client.render.entity.MobEntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.state.ZombieEntityRenderState;
import net.minecraft.util.Identifier;

public class LivingWorldClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        EntityRendererRegistry.register(LivingWorldEntities.BOT, LivingWorldBotRenderer::new);
    }

    private static class LivingWorldBotRenderer extends MobEntityRenderer<LivingWorldBotEntity, ZombieEntityRenderState, ZombieEntityModel<ZombieEntityRenderState>> {
        private static final Identifier TEXTURE = Identifier.ofVanilla("textures/entity/zombie/zombie.png");

        LivingWorldBotRenderer(EntityRendererFactory.Context context) {
            super(context, new ZombieEntityModel<>(context.getPart(EntityModelLayers.ZOMBIE)), 0.5F);
        }

        @Override
        public ZombieEntityRenderState createRenderState() {
            return new ZombieEntityRenderState();
        }

        @Override
        public Identifier getTexture(ZombieEntityRenderState state) {
            return TEXTURE;
        }
    }
}