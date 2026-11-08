package net.guzhenren.shengxian.client;

import java.util.Locale;
import net.guzhenren.shengxian.network.AscensionActionPayload;
import net.guzhenren.shengxian.network.AscensionSnapshotPayload;
import net.guzhenren.shengxian.network.AscensionSnapshotRequestPayload;
import net.guzhenren.shengxian.server.AscensionLifecycleService;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Read-only view of the module's own aperture ledger, plus the two actions that need it.
 *
 * <p>The upstream mod has no aperture or immortal-essence player field, so these values live in this
 * module's world-side ledger. The panel never computes state locally: it renders the last server
 * snapshot and asks the server to refresh, enter or leave.</p>
 */
public final class AperturePanelScreen extends Screen {
    public AperturePanelScreen() { super(Component.literal("仙窍")); }

    @Override
    protected void init() {
        int center = this.width / 2;
        int row = this.height - 46;
        addRenderableWidget(Button.builder(Component.literal("刷新"), button -> refresh())
                .bounds(center - 154, row, 100, 20).build());
        addRenderableWidget(Button.builder(Component.literal("进入仙窍"),
                button -> act(AscensionLifecycleService.ACTION_ENTER_APERTURE))
                .bounds(center - 50, row, 100, 20).build());
        addRenderableWidget(Button.builder(Component.literal("离开仙窍"),
                button -> act(AscensionLifecycleService.ACTION_LEAVE_APERTURE))
                .bounds(center + 54, row, 100, 20).build());
        refresh();
    }

    private void refresh() {
        PacketDistributor.sendToServer(new AscensionSnapshotRequestPayload(true));
    }

    private void act(int action) {
        PacketDistributor.sendToServer(new AscensionActionPayload(action));
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partial) {
        AscensionSnapshotPayload snapshot = AscensionClientState.latest();
        // Manual fill, not renderBackground: the latter applies Minecraft menu background blur and
        // smears the text. The other two screens in this mod paint their own ink backdrop too.
        graphics.fill(0, 0, this.width, this.height, 0xB9080605);
        int left = this.width / 2 - 150;
        int y = 42;
        graphics.drawCenteredString(this.font, Component.literal("仙窍 · 仙元（本模组账本）"),
                this.width / 2, 22, 0xFFE8D9A0);
        if (!snapshot.exists()) {
            graphics.drawString(this.font, "尚无升仙会话；先完成升仙", left, y, 0xFFC8C8C8, false);
            line(graphics, left, y + 14, "本命蛊："
                    + (snapshot.vitalGuBound() ? snapshot.vitalGuName() : "未绑定"), 0xFFD8D8D8);
            super.render(graphics, mouseX, mouseY, partial);
            return;
        }
        y = line(graphics, left, y, "仙窍：" + gradeName(snapshot.areaMu()), 0xFFFFFFFF);
        y = line(graphics, left, y, fmt("面积：%.0f 亩", snapshot.areaMu()), 0xFFD8D8D8);
        y = line(graphics, left, y, fmt("时间倍率：1:%.1f", snapshot.timeRatio()), 0xFFD8D8D8);
        y = line(graphics, left, y, fmt("仙元：%.2f", snapshot.essence()), 0xFF8FD8FF);
        y = line(graphics, left, y, fmt("运转成本/内部刻：%.4f", snapshot.apertureUpkeep()), 0xFFD8D8D8);
        y = line(graphics, left, y, "本命蛊：" + (snapshot.vitalGuBound() ? snapshot.vitalGuName() : "未绑定"),
                0xFFD8D8D8);
        y = line(graphics, left, y, fmt("三气：天%.1f 地%.1f 人%.1f",
                snapshot.heaven(), snapshot.earth(), snapshot.human()), 0xFFD8D8D8);
        y = line(graphics, left, y, fmt("灾劫：%d  ·  最高风险 %.2f",
                snapshot.tribulationCount(), snapshot.maximumRisk()), 0xFFD8D8D8);
        if (snapshot.failurePending()) {
            line(graphics, left, y, "失败结算：" + snapshot.failureSummary(), 0xFFFF9090);
        }
        super.render(graphics, mouseX, mouseY, partial);
    }

    private int line(GuiGraphics graphics, int x, int y, String text, int color) {
        graphics.drawString(this.font, text, x, y, color, false);
        return y + 14;
    }

    private static String fmt(String pattern, double a, double b, double c) {
        return String.format(Locale.ROOT, pattern, a, b, c);
    }

    private static String fmt(String pattern, double value) {
        return String.format(Locale.ROOT, pattern, value);
    }

    private static String fmt(String pattern, int a, double b) {
        return String.format(Locale.ROOT, pattern, a, b);
    }

    /** Mirrors the server's area bands so the label matches the stored grade. */
    private static String gradeName(double areaMu) {
        if (areaMu > 0 && areaMu <= 3_000_000) return "小福地";
        if (areaMu >= 4_000_000 && areaMu < 7_000_000) return "中等福地";
        if (areaMu >= 7_000_000 && areaMu < 9_000_000) return "上等福地";
        if (areaMu >= 9_000_000) return "极品福地";
        return "品级未定";
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
