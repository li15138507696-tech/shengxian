package net.guzhenren.shengxian.client;

import net.guzhenren.shengxian.ShengxianMod;
import net.guzhenren.shengxian.ShengxianVisualConfig;
import net.guzhenren.shengxian.core.AscensionVisuals;
import net.guzhenren.shengxian.core.Phase;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;

/** One explicit local visual preview. Never enters the authoritative source/session map. */
@EventBusSubscriber(modid=ShengxianMod.MOD_ID,value=Dist.CLIENT)
public final class RitualPreview {
    public record View(Vec3 position, AscensionVisuals.Frame frame, float age, float alpha, float yaw) {}
    private static ClientLevel world;
    private static Vec3 position;
    private static Phase phase;
    private static long began;
    private static float yaw;
    private RitualPreview() {}

    @SubscribeEvent
    public static void commands(RegisterClientCommandsEvent event) {
        var root=Commands.literal("shengxianvfx");
        String[] names={"prepare","shatter","absorb","opening","forming","success","fail"};
        Phase[] phases={Phase.PREPARING,Phase.BREAKING,Phase.ABSORBING,Phase.OPENING,
                Phase.FORMING,Phase.IMMORTAL,Phase.FAILED};
        for(int i=0;i<names.length;i++) {
            Phase selected=phases[i];
            root.then(Commands.literal(names[i]).executes(context->{
                var mc=Minecraft.getInstance();
                if(mc.level==null || mc.player==null) return 0;
                clear();
                world=mc.level; phase=selected; began=world.getGameTime();
                position=mc.player.position().add(Vec3.directionFromRotation(0,mc.player.getYRot()).scale(8));
                yaw=mc.player.getYRot()+180;
                context.getSource().sendSuccess(()->Component.literal(
                        "本地阶段特效预览：前方8格，持续20秒；/shengxianvfx clear 清除。不会执行升仙或修改存档。"),false);
                return 1;
            }));
        }
        root.then(Commands.literal("clear").executes(context->{clear();return 1;}));
        event.getDispatcher().register(root);
    }

    public static View view(float partial) {
        var mc=Minecraft.getInstance();
        if(position==null || mc.level==null || mc.level!=world || !ShengxianVisualConfig.enabled()) return null;
        // A real local ritual always takes priority over the preview.
        if(mc.player!=null && ClientAscensionEffects.has(mc.player.getUUID())) return null;
        float elapsed=world.getGameTime()-began+partial;
        if(elapsed<0 || elapsed>=400) {clear();return null;}
        float age=elapsed+(phase==Phase.ABSORBING?200:phase==Phase.IMMORTAL?40:0);
        float alpha=AscensionVisuals.unit(Math.min((elapsed+1)/8,(400-elapsed)/20));
        var frame=new AscensionVisuals.Frame(phase,0,.8f,.8f,1,1,1,0,false,0,phase==Phase.IMMORTAL);
        return new View(position,frame,age,alpha,yaw);
    }

    public static void clear() {world=null;position=null;phase=null;}
}
